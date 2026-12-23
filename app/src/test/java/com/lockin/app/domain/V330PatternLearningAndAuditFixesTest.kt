package com.lockin.app.domain

import com.lockin.app.data.local.MasteryNodeEntity
import com.lockin.app.data.local.PracticeAttemptEntity
import com.lockin.app.data.local.ScholarshipEntity
import com.lockin.app.data.preferences.LockInSettings
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V330PatternLearningAndAuditFixesTest {

    @Test
    fun all31PatternBlueprintsValidWithZeroEmDashes() {
        assertEquals(12, PatternLearningEngine.writingChunks.size)
        assertEquals(15, PatternLearningEngine.speakingChunks.size)
        assertEquals(4, PatternLearningEngine.stemStageBlueprints.size)
        assertEquals(31, PatternLearningEngine.allBlueprints.size)
        PatternLearningEngine.allBlueprints.forEach { bp ->
            assertTrue(bp.formulaSteps.isNotEmpty())
            assertTrue(bp.sentenceStems.isNotEmpty())
            assertTrue(bp.exampleGood.isNotBlank())
            assertFalse("Em-dash in ${bp.chunkId}", bp.whyThisPatternWorks.contains('\u2014'))
            assertFalse("En-dash in ${bp.chunkId}", bp.whyThisPatternWorks.contains('\u2013'))
        }
    }

    @Test
    fun writingChunkEvaluatorDetectsPromptCopyingAndPassesStrongParaphrase() {
        val prompt = AcademicWritingEvaluator.promptsForTrack("IELTS_TASK2").first()
        val p1 = PatternLearningEngine.blueprintById("wr_t2_p1_intro")!!

        val copiedDraft = prompt.prompt + " This is very good and bad."
        val badEval = PatternLearningEngine.evaluateWritingChunk(prompt, p1, copiedDraft)
        assertFalse("Verbatim prompt copy should fail P1 Intro", badEval.passed)

        val strongDraft = "As intelligent robotics increasingly handle routine industrial operations, public debate has intensified over their net societal value. While short-term workforce shifts deserve attention, I argue that the benefits strongly outweigh the drawbacks primarily due to safer workplaces and accelerated engineering innovation."
        val goodEval = PatternLearningEngine.evaluateWritingChunk(prompt, p1, strongDraft)
        assertTrue("Strong paraphrased P1 with thesis + roadmap should pass, got ${goodEval.scorePercent}%: ${goodEval.weakestSlot}", goodEval.passed)
        assertTrue(goodEval.telemetryTag.contains("PAT_ID=wr_t2_p1_intro"))
    }

    @Test
    fun speakingChunkEvaluatorScoresPart2CueCardSlotsAndPinpointsWeakChunk() {
        val objChunk = PatternLearningEngine.blueprintById("sp_p2_c1_object")!!
        val whyChunk = PatternLearningEngine.blueprintById("sp_p2_c3_why")!!

        val goodObj = PatternLearningEngine.evaluateSpeakingChunk(
            chunk = objChunk,
            promptText = "Describe a technical project you enjoyed",
            transcript = "I would like to talk about an autonomous drone simulator I built in Python, which is essentially a real-time physics system for testing control loops."
        )
        assertTrue("Good Part 2 object intro should pass, got ${goodObj.scorePercent}%", goodObj.passed)

        val weakWhy = PatternLearningEngine.evaluateSpeakingChunk(
            chunk = whyChunk,
            promptText = "Describe a technical project you enjoyed",
            transcript = "Um hmm I think it is nice and interesting."
        )
        assertFalse("Shallow filler-heavy Part 2 why chunk must fail", weakWhy.passed)

        val now = System.currentTimeMillis()
        val profile = PatternLearningEngine.computeAdaptiveProfile(
            attempts = listOf(
                PracticeAttemptEntity("p1", "eng_interview_academic", "Obj", "IELTS_PART2_CHUNK", true, 20, "PAT_SOLID", 95, 0, 4, goodObj.telemetryTag, "", now - 1000),
                PracticeAttemptEntity("p2", "eng_interview_academic", "Why", "IELTS_PART2_CHUNK", false, 18, "P2_TWO_ANGLES", 25, 0, 1, weakWhy.telemetryTag, "", now),
                PracticeAttemptEntity("p3", "eng_interview_academic", "Why2", "IELTS_PART2_CHUNK", false, 18, "P2_TWO_ANGLES", 25, 0, 1, weakWhy.telemetryTag, "", now + 1000)
            ),
            oralRecordings = emptyList()
        )
        assertEquals("sp_p2_c3_why", profile.weakestSpeakingChunk?.chunkId)
        assertEquals("STUCK", profile.weakestSpeakingChunk?.status)
        assertEquals(0, profile.chunkStates.first { it.chunkId == "wr_t2_p1_intro" }.masteryPercent)
    }

    @Test
    fun stemMicroCheckpointsTailoredPerArchetype() {
        val logicProb = PracticeAndPromptGenerator.generateMathOrPhysicsProblem("math_b8_logic", seed = 7L, forcedLevel = 1)
        val logicCps = PatternLearningEngine.buildStemMicroCheckpoints(logicProb)
        assertEquals(2, logicCps.size)
        assertTrue(logicCps.first().title.contains("Logika"))

        val algPed = FirstPrinciplesPedagogyEngine.enrich(
            PracticeAndPromptGenerator.generateMathOrPhysicsProblem("math_b1_algebra", seed = 1L, forcedLevel = 1)
        )
        assertFalse("Day-1 Algebra must NEVER get Physics hints", algPed.surgicalHints.any { it.contains("satuan SI") })

        val logPed = FirstPrinciplesPedagogyEngine.enrich(logicProb)
        assertFalse("Blok 8 Logic must NEVER get Logarithm hints", logPed.firstPrincipleIntro.contains("logaritma", ignoreCase = true))
        assertTrue("Blok 8 Logic must get Logic intro", logPed.firstPrincipleIntro.contains("Logika", ignoreCase = true))
    }

    @Test
    fun answerEvaluatorFixesDecimalsUnitsLogicAndMultiRoots() {
        assertEquals(0.999, AnswerEvaluator.parseMathNumber("0,999")!!, 1e-6)
        assertEquals(0.125, AnswerEvaluator.parseMathNumber("0,125")!!, 1e-6)
        assertEquals(1000.0, AnswerEvaluator.parseMathNumber("1,000")!!, 1e-6)
        assertNull("Multi-root list must not become 2.5", AnswerEvaluator.parseMathNumber("2, 5"))
        assertNull("Wrong equation must not extract RHS", AnswerEvaluator.parseMathNumber("2x + 3 = 7"))
        assertEquals(16.0, AnswerEvaluator.parseMathNumber("16 nm")!!, 1e-6)
        assertEquals(5.0, AnswerEvaluator.parseMathNumber("5 ms")!!, 1e-6)
        assertEquals(10.0, AnswerEvaluator.parseMathNumber("10 N*m")!!, 1e-6)
        assertEquals(100.0, AnswerEvaluator.parseMathNumber("100 uJ")!!, 1e-6)
        assertEquals(5.0, AnswerEvaluator.parseMathNumber("5 meter")!!, 1e-6)
        assertEquals(4.0, AnswerEvaluator.parseMathNumber("4 detik")!!, 1e-6)

        // Strict probability tolerance: 1.01 must NOT pass expected 0.999
        val probProblem = PracticeProblem("t_tmr", "mastery_sensor_fusion_edge", "TMR", "Hitung reliabilitas", 0.999, emptyList(), emptyList(), "")
        assertFalse("Probability 1.01 must be rejected for 0.999", AnswerEvaluator.evaluate(probProblem, "1.01", 20).isCorrect)
        assertTrue("0,999 must pass for 0.999", AnswerEvaluator.evaluate(probProblem, "0,999", 20).isCorrect)

        // Logic proposition fixes
        val contraProb = PracticeProblem("log1_contra", "math_b8_logic", "Logika", "Kontraposisi", null, listOf("~Q -> ~P"), emptyList(), "")
        assertTrue(AnswerEvaluator.evaluate(contraProb, "If not Q, then not P", 20).isCorrect)

        val quantProb = PracticeProblem("log2_quant", "math_b8_logic", "Logika", "Negasi kuantor", null, listOf("terdapat x sehingga f(x) <= 0"), emptyList(), "")
        assertFalse("Logical opposite 'tidak semua x, f(x) <= 0' must be rejected", AnswerEvaluator.evaluate(quantProb, "tidak semua x, f(x) <= 0", 20).isCorrect)
        assertTrue("Equivalent 'tidak semua x, f(x) > 0' must be accepted", AnswerEvaluator.evaluate(quantProb, "tidak semua x, f(x) > 0", 20).isCorrect)
    }

    @Test
    fun wibConverterMathFormatterJapaneseMextAndRomaniaCountryCodeFixed() {
        // WibTimeConverter: English March, CEST DST, multi-clock
        val mar = WibTimeConverter.convertWindowToWib("15 March 2027, 14:00 CET (Wave 1)")
        assertTrue("March must not become Jan: $mar", mar.contains("Mar"))
        assertTrue("Suffix preserved: $mar", mar.contains("(Wave 1)"))
        val cest = WibTimeConverter.convertWindowToWib("14:00 CEST")
        assertTrue("14:00 CEST (UTC+2) must be 19:00 WIB, got $cest", cest.contains("19:00 WIB"))
        val multi = WibTimeConverter.convertWindowToWib("09:00 CET - 14:00 CET")
        assertTrue("Multi clock must convert both: $multi", multi.contains("15:00 WIB") && multi.contains("20:00 WIB"))

        // MathSymbolFormatter: Greek, transpose, nested sqrt, prose safe
        assertEquals("for all x in R", MathSymbolFormatter.format("for all x in R", true))
        assertEquals("~Band 7", MathSymbolFormatter.format("~Band 7", true))
        assertEquals("√(A(x))", MathSymbolFormatter.format("sqrt(A(x))", true))
        assertTrue(MathSymbolFormatter.format("det(A - lambda*I) = 0", true).contains("λ"))
        assertTrue(MathSymbolFormatter.format("U * Sigma * V^T", true).contains("Σ") && MathSymbolFormatter.format("U * Sigma * V^T", true).contains("Vᵀ"))
        assertEquals("2^10000", MathSymbolFormatter.format("2^10000", true))

        // Japanese MEXT block no longer orphaned
        val jp = PracticeAndPromptGenerator.generateMathOrPhysicsProblem("jp_mext_n5_n4", seed = 11L, forcedLevel = 1)
        assertEquals("jp_mext_n5_n4", jp.nodeId)
        assertEquals("jp_mext_n5_n4", BlockSummaryRepository.guideFor("jp_mext_n5_n4").nodeId)

        // Romania country code is RO, never RU!
        val sch = ScholarshipEntity(
            id = "romania_gov", name = "Romania Gov", program = "CS", country = "Rumania",
            priorityRank = 5, fitRank = 5, status = "OPEN", openDateEpoch = 0L,
            deadlineEpoch = System.currentTimeMillis() + 86_400_000L * 50,
            deadlineApprox = "Mar 2027", portalUrl = "", infoUrl = "", guidelinePdfUrl = "",
            feeText = "", fitSummary = "", stagesJson = "[]", notes = ""
        )
        val wData = WidgetDataAggregator.buildScholarshipCountdown(
            nowEpoch = System.currentTimeMillis(),
            scholarships = listOf(sch),
            documents = emptyList(),
            achievements = emptyList(),
            masteryNodes = listOf(MasteryNodeEntity("math_b1_algebra", "MATH", "SCHOLARSHIP", 1, "Aljabar", "", 20, 0, 120, 0, "UNSTARTED", "", "[]")),
            settings = LockInSettings(),
            adaptiveReadinessPercent = 0,
            json = Json { ignoreUnknownKeys = true }
        )
        assertEquals("RO", wData.primary?.countryCode)
    }
}
