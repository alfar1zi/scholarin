package com.lockin.app.domain

import com.lockin.app.data.local.MasteryNodeEntity
import com.lockin.app.data.local.MockExamSessionEntity
import com.lockin.app.data.local.OralDrillRecordingEntity
import com.lockin.app.data.local.PracticeAttemptEntity
import com.lockin.app.data.local.ScholarshipEntity
import com.lockin.app.data.preferences.LockInSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V300ForensicRecursiveTest {

    @Test
    fun writingSentenceBySentenceDissectionCatchesIndonesianTransferAndWeakLexis() {
        val prompt = AcademicWritingEvaluator.promptsForTrack("IELTS_TASK2").first()
        val essay = """
            In modern engineering, autonomous robots are very good for safety.
            We will discuss about many informations regarding automation.
            In the other hand, some workers can get worried about jobs.
            Although automation increases precision, but governments must invest in reskilling so that displaced workers can transition smoothly.
        """.trimIndent()

        val eval = AcademicWritingEvaluator.evaluate(prompt, essay, isZeroStart = false)
        assertEquals(4, eval.sentenceAudits.size)
        assertTrue(eval.sentenceAudits[0].issues.any { it.contains("very good", ignoreCase = true) })
        assertTrue(eval.sentenceAudits[1].issues.any { it.contains("discuss about", ignoreCase = true) })
        assertTrue(eval.sentenceAudits[1].issues.any { it.contains("uncountable", ignoreCase = true) })
        assertTrue(eval.sentenceAudits[2].issues.any { it.contains("on the other hand", ignoreCase = true) })
        assertTrue(eval.sentenceAudits[3].issues.any { it.contains("Konjungsi ganda", ignoreCase = true) })
        assertTrue(eval.weakWordReplacements.any { it.contains("very good") })
        assertEquals(4, eval.promptChecklist.size)
    }

    @Test
    fun speakingForensicDissectionCatchesOralMathChainAndFluencyIllusion() {
        val strongDsp = OralDspMetrics(
            activeSpeechSeconds = 21.0,
            startDelaySec = 1.2,
            pausesOver3Sec = 0,
            pausesOver5Sec = 0,
            longestPauseSec = 0.8,
            avgRmsDb = -19.0,
            peakRmsDb = -9.0,
            noiseFloorDb = -46.0,
            voicedRatio = 0.78f,
            speechRateSps = 3.1f,
            pitchVarianceHz = 24.0,
            structureScore = 84,
            signalQuality = "BAIK",
            speechDetected = true,
            suggestedRating = "SMOOTH"
        )

        // Fluency Illusion: confident audio, wrong numeric answer & spoken grammar traps
        val bluffTx = "First we discuss about the problem and then we move numbers and then we get the answer is ninety nine."
        val bluffAudit = SpeakingEvaluationEngine.evaluate(
            dsp = strongDsp,
            promptText = "Solve 2x + 6 = 10 for x",
            transcript = bluffTx,
            durationSeconds = 25,
            expectedNumericAnswer = 2.0,
            solutionSteps = listOf("2x = 4", "x = 2")
        )
        assertNotNull(bluffAudit.ieltsBands)
        assertEquals(5, bluffAudit.oralMathStepChecks.size)
        assertFalse(bluffAudit.oralMathStepChecks[3].detected) // Final result mismatch
        assertTrue(bluffAudit.crossModalFindings.any { it.contains("Ilusi Lancar") })
        assertTrue(bluffAudit.spokenGrammarIssues.any { it.contains("and then") })
        assertTrue(bluffAudit.spokenGrammarIssues.any { it.contains("discuss") })

        // Strong Oral Defense: all 5 links present & exact answer matches
        val goodTx = "Given the equation 2x plus 6 equals 10, we apply the linear isolation rule. Next, we subtract 6 to get 2x equals 4 and divide by 2. Checking the sign and substituting back, therefore the final result is 2."
        val goodAudit = SpeakingEvaluationEngine.evaluate(
            dsp = strongDsp,
            promptText = "Solve 2x + 6 = 10 for x",
            transcript = goodTx,
            durationSeconds = 25,
            expectedNumericAnswer = 2.0,
            solutionSteps = listOf("2x = 4", "x = 2")
        )
        assertTrue(goodAudit.oralMathStepChecks.all { it.detected })
        assertTrue(goodAudit.crossModalFindings.isEmpty())
    }

    @Test
    fun canvasLineAuditLocalizesSignFlipAndCopySlip() {
        val wrongSteps = listOf("2x + 6 = 10", "2x = 16", "x = 8")
        val stepAudit = ScratchpadAnalyzer.auditDerivationLines(
            lines = wrongSteps,
            expectedAnswer = "2",
            solutionSteps = listOf("2x = 4", "x = 2"),
            typedUserAnswer = "8"
        )
        assertEquals(2, stepAudit.firstErrorLine)
        assertEquals("FIRST_ERROR", stepAudit.lineAudits[1].status)

        val rightCanvasWrongTyped = ScratchpadAnalyzer.auditDerivationLines(
            lines = listOf("2x + 6 = 10", "2x = 4", "x = 2"),
            expectedAnswer = "2",
            solutionSteps = listOf("2x = 4", "x = 2"),
            typedUserAnswer = "-2"
        )
        assertNotNull(rightCanvasWrongTyped.canvasVsTypedCrossCheck)
        assertTrue(rightCanvasWrongTyped.canvasVsTypedCrossCheck!!.contains("SLIP SALIN CANVAS"))
    }

    @Test
    fun answerEvaluatorDetectsChronicErrorDnaCanvasCopySlipAndNoWorking() {
        val prob = PracticeAndPromptGenerator.generateMathOrPhysicsProblem("math_b1_algebra", seed = 42L, forcedLevel = 3)
        val exp = prob.expectedNumericAnswer ?: 5.0

        val slipEval = AnswerEvaluator.evaluate(
            problem = prob,
            userAnswer = (-exp).toString(),
            durationSeconds = 22,
            confidence = LearnerConfidence.CONFIDENT,
            canvasCandidateAnswer = exp.toString(),
            canvasStepsCount = 3,
            historicalErrorCounts = mapOf("SALAH_TANDA" to 3),
            problemLevel = 3
        )
        assertFalse(slipEval.isCorrect)
        assertEquals("SLIP_SALIN_CANVAS", slipEval.errorTag)
        assertTrue(slipEval.crossCheckAlerts.any { it.contains("SLIP SALIN CANVAS") })
        assertTrue(slipEval.crossCheckAlerts.any { it.contains("POLA KRONIS") })
        assertEquals(5, slipEval.autopsyAngles.size)

        val fastGuessEval = AnswerEvaluator.evaluate(
            problem = prob,
            userAnswer = exp.toString(),
            durationSeconds = 6,
            confidence = LearnerConfidence.CONFIDENT,
            canvasStepsCount = 0,
            workingNotes = "",
            problemLevel = 3
        )
        assertTrue(fastGuessEval.isCorrect)
        assertTrue(fastGuessEval.processInefficiencies.any { it.contains("tanpa jejak coretan") })
    }

    @Test
    fun strictMultiGatePromotionBlocksHintCheeseAndSingleSessionQualification() {
        val now = 1_780_000_000_000L
        val nodes = listOf(
            MasteryNodeEntity("math_b1_algebra", "MATH", "SCHOLARSHIP", 1, "Blok 1: Aljabar", "", 20, 0, 60, 0, "UNSTARTED", "", "[]"),
            MasteryNodeEntity("math_b2_functions", "MATH", "SCHOLARSHIP", 2, "Blok 2: Fungsi", "", 20, 0, 60, 0, "UNSTARTED", "", "[]")
        )
        // Clear Lv 1 cleanly, then try to cheese Lv 2 using 2+ hints on every solve ("BENAR_PAKAI_HINT")
        val attempts = listOf(
            PracticeAttemptEntity("a1", "math_b1_algebra", "Lv1", "FOUNDATION", true, 25, "LANCAR", createdAtEpoch = now - 500_000),
            PracticeAttemptEntity("a2", "math_b1_algebra", "Lv1", "FOUNDATION", true, 25, "LANCAR", createdAtEpoch = now - 400_000),
            PracticeAttemptEntity("a3", "math_b1_algebra", "Lv1", "FOUNDATION", true, 25, "LANCAR", createdAtEpoch = now - 300_000),
            PracticeAttemptEntity("a4", "math_b1_algebra", "Lv2", "STANDARD", true, 30, "BENAR_PAKAI_HINT", createdAtEpoch = now - 200_000),
            PracticeAttemptEntity("a5", "math_b1_algebra", "Lv2", "STANDARD", true, 30, "BENAR_PAKAI_HINT", createdAtEpoch = now - 100_000),
            PracticeAttemptEntity("a6", "math_b1_algebra", "Lv2", "STANDARD", true, 30, "BENAR_PAKAI_HINT", createdAtEpoch = now - 50_000)
        )
        val plan = AdaptiveLearningEngine.computePlan(now, nodes, attempts, emptyList())
        val alg = plan.skillStates.first { it.nodeId == "math_b1_algebra" }
        assertEquals(2, alg.unlockedLevel) // Lv 2 unlocked, Lv 3 BLOCKED because Lv 2 solves used heavy hints!
        assertFalse(alg.blockClearedForNext)
        assertFalse(alg.isScholarshipQualified)
        assertTrue(alg.gateChecks.size == 5)
    }

    @Test
    fun officialScholarshipExamBankAndMockExamsWorkAcross600Seeds() {
        val seenIds = mutableSetOf<String>()
        for (seed in 1L..150L) {
            for (nodeId in listOf("math_b6_combinatorics", "math_b8_logic", "phys_mext_core")) {
                for (lvl in 1..4) {
                    val p = PracticeAndPromptGenerator.generateMathOrPhysicsProblem(nodeId, seed = seed, forcedLevel = lvl)
                    seenIds.add(p.id.substringBefore("_") + "_" + p.id.split("_").getOrNull(1))
                    assertTrue(p.question.isNotBlank())
                    assertTrue(p.solutionSteps.isNotEmpty())
                }
            }
        }
        assertTrue("Expected Debrecen stats/venn templates", seenIds.any { it.contains("stat") } && seenIds.any { it.contains("venn") })
        assertTrue("Expected TU Delft CST algo loop/recursion", seenIds.any { it.contains("algo") } && seenIds.any { it.contains("rec") })
        assertTrue("Expected MEXT Doppler/Capacitor/Thermo/Nuclear", seenIds.any { it.contains("doppler") } && seenIds.any { it.contains("cap") } && seenIds.any { it.contains("thermo") } && seenIds.any { it.contains("nuc") })

        // Verify all 3 official Mock Exam blueprints generate & grade accurately
        ScholarshipExamBlueprintEngine.blueprints.forEach { bp ->
            val items = ScholarshipExamBlueprintEngine.generateMockExam(bp, seed = 12345L)
            assertEquals(bp.questionCount, items.size)
            val perfectAnswers = items.associate { item ->
                item.index to (item.problem.expectedNumericAnswer?.toString() ?: item.problem.acceptedTextAnswers.first())
            }
            val perfectRep = ScholarshipExamBlueprintEngine.gradeMockExam(bp, items, perfectAnswers, emptyMap(), totalElapsedSeconds = 600)
            assertEquals(100, perfectRep.scorePercent)
            assertEquals("LULUS_KOMPETITIF", perfectRep.verdict)

            val emptyRep = ScholarshipExamBlueprintEngine.gradeMockExam(bp, items, emptyMap(), emptyMap(), totalElapsedSeconds = 600)
            assertEquals(0, emptyRep.scorePercent)
            assertEquals("BELUM_LULUS", emptyRep.verdict)
        }
    }

    @Test
    fun recursiveLearnerEngineDetectsErrorDnaAndRefusesFakeScholarshipReadiness() {
        val now = 1_780_000_000_000L
        val nodes = listOf(
            MasteryNodeEntity("math_b1_algebra", "MATH", "SCHOLARSHIP", 1, "Blok 1: Aljabar", "", 20, 0, 60, 0, "UNSTARTED", "", "[]"),
            MasteryNodeEntity("math_b2_functions", "MATH", "SCHOLARSHIP", 2, "Blok 2: Fungsi", "", 20, 0, 60, 0, "UNSTARTED", "", "[]"),
            MasteryNodeEntity("math_b4_calculus", "MATH", "SCHOLARSHIP", 4, "Blok 4: Kalkulus", "", 20, 0, 60, 0, "UNSTARTED", "", "[]")
        )
        val sch = ScholarshipEntity(
            id = "sh_debrecen",
            name = "Stipendium Hungaricum · Debrecen",
            program = "BSc Computer Science",
            country = "Hungary",
            priorityRank = 1,
            fitRank = 1,
            status = "ELIGIBLE",
            openDateEpoch = now - 86_400_000L * 10,
            deadlineEpoch = now + 86_400_000L * 100,
            deadlineApprox = "15 Jan 2027",
            portalUrl = "",
            infoUrl = "",
            guidelinePdfUrl = "",
            feeText = "Free",
            minAvgScore = 80.0,
            minIelts = 6.0,
            minToeic = 0,
            requiresStandardizedTest = false,
            fitSummary = "CS + Robotics",
            targetTier = "REALISTIC",
            stagesJson = "[]",
            notes = ""
        )
        val attempts = listOf(
            PracticeAttemptEntity("e1", "math_b1_algebra", "Lv1", "FOUNDATION", false, 20, "SALAH_TANDA", recognizedWorkflowNote = "QUAD:YAKIN_TAPI_SALAH", createdAtEpoch = now - 50_000),
            PracticeAttemptEntity("e2", "math_b1_algebra", "Lv1", "FOUNDATION", false, 20, "SALAH_TANDA", recognizedWorkflowNote = "QUAD:YAKIN_TAPI_SALAH", createdAtEpoch = now - 40_000),
            PracticeAttemptEntity("e3", "math_b1_algebra", "Lv1", "FOUNDATION", true, 25, "LANCAR", createdAtEpoch = now - 30_000),
            PracticeAttemptEntity("e4", "math_b1_algebra", "Lv1", "FOUNDATION", true, 25, "LANCAR", createdAtEpoch = now - 20_000)
        )
        val plan = AdaptiveLearningEngine.computePlan(now, nodes, attempts, emptyList())
        val evalSch = DynamicProfileEvaluator.evaluateAll(now, listOf(sch), emptyList(), emptyList(), nodes, LockInSettings(), plan.overallReadinessPercent)
        val profile = RecursiveLearnerEngine.analyze(plan, evalSch, attempts, emptyList(), emptyList())

        // Chronic SALAH_TANDA DNA detected
        assertTrue(profile.errorDna.any { it.code == "SALAH_TANDA" && it.status == "AKTIF_KRONIS" })
        // Confidence calibration contradiction detected (2x YAKIN_TAPI_SALAH)
        assertTrue(profile.crossModalChecks.any { it.title.contains("Kalibrasi") && it.status == "KONTRADIKSI" })
        // Brutally honest: NEVER claims KOMPETITIF or SIAP_SELEKSI after 4 problems & 0 mocks!
        val debAudit = profile.scholarshipAudits.first { it.scholarshipId == "sh_debrecen" }
        assertTrue(debAudit.verdict in setOf("BELUM_TERUKUR", "DI_BAWAH_STANDAR"))
        assertTrue(debAudit.qualificationScore <= 45)
        assertTrue(debAudit.blockers.any { it.contains("BELUM UJI SIMULASI") })
    }
}
