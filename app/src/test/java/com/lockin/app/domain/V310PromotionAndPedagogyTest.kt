package com.lockin.app.domain

import com.lockin.app.data.local.MasteryNodeEntity
import com.lockin.app.data.local.MockExamSessionEntity
import com.lockin.app.data.local.PracticeAttemptEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V310PromotionAndPedagogyTest {

    @Test
    fun mandatoryPromotionExamBlocksLevelAndBlockAdvanceUntilPassedAt80To90Percent() {
        val now = 1_780_000_000_000L
        val nodes = listOf(
            MasteryNodeEntity("math_b1_algebra", "MATH", "SCHOLARSHIP", 1, "Blok 1: Aljabar", "", 20, 0, 60, 0, "UNSTARTED", "", "[]"),
            MasteryNodeEntity("math_b2_functions", "MATH", "SCHOLARSHIP", 2, "Blok 2: Fungsi", "", 20, 0, 60, 0, "UNSTARTED", "", "[]")
        )
        val lv1Attempts = listOf(
            PracticeAttemptEntity("a1", "math_b1_algebra", "Lv1", "FOUNDATION", true, 22, "LANCAR", createdAtEpoch = now - 300_000),
            PracticeAttemptEntity("a2", "math_b1_algebra", "Lv1", "FOUNDATION", true, 22, "LANCAR", createdAtEpoch = now - 200_000),
            PracticeAttemptEntity("a3", "math_b1_algebra", "Lv1", "FOUNDATION", true, 22, "LANCAR", createdAtEpoch = now - 100_000)
        )

        // 1. After 3 clean Lv 1 solves with 0 promotion exams -> readyForPromotionExam=true, still locked at Lv 1!
        val planBeforeExam = AdaptiveLearningEngine.computePlan(now, nodes, lv1Attempts, emptyList(), mockExamSessions = emptyList())
        val alg0 = planBeforeExam.skillStates.first { it.nodeId == "math_b1_algebra" }
        assertEquals(1, alg0.unlockedLevel)
        assertTrue(alg0.readyForPromotionExam)
        assertEquals(2, alg0.pendingExamTargetLevel)
        assertEquals("promo_math_b1_algebra_L2", alg0.pendingExamBlueprintId)
        assertEquals(80, alg0.pendingExamPassPercent)

        // 2. Failing Promotion Exam Lv 2 with 70% (< 80%) still blocks Lv 2!
        val failedL2 = MockExamSessionEntity("m1", "promo_math_b1_algebra_L2", "math_b1_algebra", "Ujian Lv 2", 10, 7, 70, 500, "BELUM_LULUS", createdAtEpoch = now - 50_000)
        val planAfterFail = AdaptiveLearningEngine.computePlan(now, nodes, lv1Attempts, emptyList(), mockExamSessions = listOf(failedL2))
        assertEquals(1, planAfterFail.skillStates.first { it.nodeId == "math_b1_algebra" }.unlockedLevel)

        // 3. Passing Promotion Exam Lv 2 with 80% unlocks Lv 2!
        val passedL2 = failedL2.copy(id = "m2", correctCount = 8, scorePercent = 80, verdict = "LULUS_PERBATASAN")
        val planAfterL2 = AdaptiveLearningEngine.computePlan(now, nodes, lv1Attempts, emptyList(), mockExamSessions = listOf(failedL2, passedL2))
        assertEquals(2, planAfterL2.skillStates.first { it.nodeId == "math_b1_algebra" }.unlockedLevel)
        assertFalse(planAfterL2.skillStates.first { it.nodeId == "math_b2_functions" }.prerequisitesMet)

        // 4. Passing Promotion Exam Blok/Lv 3 with 83% unlocks Lv 3 AND unlocks Blok 2!
        val passedL3 = MockExamSessionEntity("m3", "promo_math_b1_algebra_L3", "math_b1_algebra", "Ujian Blok", 12, 10, 83, 800, "LULUS_PERBATASAN", createdAtEpoch = now - 10_000)
        val planAfterL3 = AdaptiveLearningEngine.computePlan(now, nodes, lv1Attempts, emptyList(), mockExamSessions = listOf(passedL2, passedL3))
        val algL3 = planAfterL3.skillStates.first { it.nodeId == "math_b1_algebra" }
        assertEquals(3, algL3.unlockedLevel)
        assertTrue(algL3.blockClearedForNext)
        assertTrue(planAfterL3.skillStates.first { it.nodeId == "math_b2_functions" }.prerequisitesMet)

        // 5. Passing Promotion Exam Master Lv 4 with 92% (>= 90%) unlocks Lv 4!
        val passedL4 = MockExamSessionEntity("m4", "promo_math_b1_algebra_L4", "math_b1_algebra", "Ujian Lv 4", 12, 11, 92, 900, "LULUS_KOMPETITIF", createdAtEpoch = now)
        val planAfterL4 = AdaptiveLearningEngine.computePlan(now, nodes, lv1Attempts, emptyList(), mockExamSessions = listOf(passedL2, passedL3, passedL4))
        assertEquals(4, planAfterL4.skillStates.first { it.nodeId == "math_b1_algebra" }.unlockedLevel)
    }

    @Test
    fun promotionExamGenerates10To12VariedMixedDifficultyQuestions() {
        for (tgt in 2..4) {
            val bp = PromotionExamEngine.buildBlueprint("math_b1_algebra", "Blok 1: Aljabar", tgt)
            val items = PromotionExamEngine.generatePromotionQuestions("math_b1_algebra", tgt, seed = 777L + tgt)
            assertEquals(bp.questionCount, items.size)
            assertTrue(bp.passPercent in 80..90)
            // Verify mixed difficulty spread across levels
            assertTrue(items.map { it.targetLevel }.distinct().size >= 2)
            // Verify distinct questions (no trivial duplicate cloning)
            assertTrue(items.map { it.problem.question }.distinct().size >= items.size - 1)
        }
    }

    @Test
    fun firstPrinciplesPedagogyEnrichesSolutionsAndSurgicalHintsAcrossAllBlocks() {
        val blocks = listOf(
            "math_b1_algebra", "math_b2_functions", "math_b3_trig", "math_b4_calculus",
            "math_b5_sequences", "math_b6_combinatorics", "math_b7_matrices_vectors",
            "math_b8_logic", "phys_mext_core"
        )
        for (b in blocks) {
            for (lvl in 1..4) {
                val p = PracticeAndPromptGenerator.generateMathOrPhysicsProblem(b, seed = 31L + lvl, forcedLevel = lvl)
                assertTrue("Missing firstPrincipleIntro for $b Lv$lvl", p.firstPrincipleIntro.length >= 40)
                assertEquals("Must have exactly 3 surgical hints for $b Lv$lvl", 3, p.hints.size)
                assertTrue("Solution must follow Langkah 1..N structure for $b Lv$lvl", p.solutionSteps.first().startsWith("Langkah 1:"))
                assertFalse("No em-dash in intro", p.firstPrincipleIntro.contains('\u2014'))
                assertFalse("No em-dash in hints", p.hints.any { it.contains('\u2014') })
            }
        }
    }

    @Test
    fun mathSymbolFormatterTogglesCleanlyBetweenSymbolAndTextModes() {
        val raw = "sqrt(x + 18) = x - 2 => x^2 - 5x - 14 = 0, x_1 >= 2, log_2(8) != 0"
        val sym = MathSymbolFormatter.format(raw, symbolMode = true)
        assertTrue(sym.contains("√(x + 18)"))
        assertTrue(sym.contains("⇒"))
        assertTrue(sym.contains("x²"))
        assertTrue(sym.contains("x₁"))
        assertTrue(sym.contains("≥"))
        assertTrue(sym.contains("log₂(8)"))
        assertTrue(sym.contains("≠"))
        assertEquals(raw, MathSymbolFormatter.format(raw, symbolMode = false))
    }

    @Test
    fun blockSummaryRepositoryCoversAll12BlocksCleanlyWithNoEmDash() {
        assertEquals(12, BlockSummaryRepository.allGuides.size)
        val b1 = BlockSummaryRepository.guideFor("math_b1_algebra")
        assertTrue("Blok 1 must cover at least 7 subtopics (SPLDV, Kuadrat, Akar, Mutlak, Eksponensial, Log, Polinomial)", b1.subTopics.size >= 7)
        val titlesJoined = b1.subTopics.joinToString(" ") { it.title.lowercase() }
        assertTrue(titlesJoined.contains("spldv"))
        assertTrue(titlesJoined.contains("eksponensial"))
        assertTrue(titlesJoined.contains("logaritma"))
        assertTrue(titlesJoined.contains("akar"))
        assertTrue(titlesJoined.contains("mutlak"))
        BlockSummaryRepository.allGuides.values.forEach { guide ->
            assertFalse("Em-dash found in ${guide.nodeId}", guide.overviewWhyItMatters.contains('\u2014'))
            guide.subTopics.forEach { sub ->
                assertTrue(sub.firstPrincipleWhy.isNotBlank())
                assertTrue(sub.keyFormulas.isNotEmpty())
                assertTrue(sub.workedExampleSteps.isNotEmpty())
                assertFalse("Em-dash found in ${sub.id}", sub.firstPrincipleWhy.contains('\u2014'))
            }
        }
    }
}
