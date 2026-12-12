package com.lockin.app.domain

import com.lockin.app.data.local.AchievementEntity
import com.lockin.app.data.local.MasteryNodeEntity
import com.lockin.app.data.local.OralDrillRecordingEntity
import com.lockin.app.data.local.PracticeAttemptEntity
import com.lockin.app.data.local.ScholarshipDocumentEntity
import com.lockin.app.data.local.ScholarshipEntity
import com.lockin.app.data.model.SeedBundle
import com.lockin.app.data.preferences.LockInSettings
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class V290CouncilHardeningTest {

    private val nowEpoch = 1798761600000L // 1 Jan 2027 00:00 UTC

    @Test
    fun bktUnlocksAreMonotonicAndNeverRelockEarnedBlocks() {
        val nodes = listOf(
            MasteryNodeEntity("math_b1_algebra", "MATH", "SCHOLARSHIP", 1, "Blok 1: Aljabar", "", 20, 10, 120, 40, "PRACTICED", "", "[]"),
            MasteryNodeEntity("math_b2_functions", "MATH", "SCHOLARSHIP", 2, "Blok 2: Fungsi", "", 20, 0, 120, 0, "UNSTARTED", "", "[]"),
            MasteryNodeEntity("phys_mext_core", "PHYSICS", "SCHOLARSHIP", 9, "Fisika Inti", "", 20, 0, 120, 0, "UNSTARTED", "", "[]")
        )
        val attempts = listOf(
            // Pass Lv 1 (3 correct)
            PracticeAttemptEntity("a1", "math_b1_algebra", "Aljabar", "FOUNDATION", true, 30, "LANCAR", 4, 0, 2, "", "", nowEpoch - 90_000),
            PracticeAttemptEntity("a2", "math_b1_algebra", "Aljabar", "FOUNDATION", true, 32, "LANCAR", 4, 0, 2, "", "", nowEpoch - 80_000),
            PracticeAttemptEntity("a3", "math_b1_algebra", "Aljabar", "FOUNDATION", true, 28, "LANCAR", 4, 0, 2, "", "", nowEpoch - 70_000),
            // Pass Lv 2 (3 correct -> unlocks Lv 3 & Blok 2!)
            PracticeAttemptEntity("a4", "math_b1_algebra", "Aljabar", "STANDARD", true, 35, "LANCAR", 5, 0, 2, "", "", nowEpoch - 60_000),
            PracticeAttemptEntity("a5", "math_b1_algebra", "Aljabar", "STANDARD", true, 34, "LANCAR", 5, 0, 2, "", "", nowEpoch - 50_000),
            PracticeAttemptEntity("a6", "math_b1_algebra", "Aljabar", "STANDARD", true, 36, "LANCAR", 5, 0, 2, "", "", nowEpoch - 40_000),
            // Now fail 2 tough Lv 3 questions confidently!
            PracticeAttemptEntity("a7", "math_b1_algebra", "Aljabar", "TRICKY", false, 50, "KONSEP_ATURAN", 5, 1, 2, "QUAD:YAKIN_TAPI_SALAH", "", nowEpoch - 20_000),
            PracticeAttemptEntity("a8", "math_b1_algebra", "Aljabar", "TRICKY", false, 52, "KONSEP_ATURAN", 5, 1, 2, "QUAD:YAKIN_TAPI_SALAH", "", nowEpoch - 10_000)
        )

        val plan = AdaptiveLearningEngine.computePlan(nowEpoch, nodes, attempts, emptyList())
        val b1 = plan.skillStates.first { it.nodeId == "math_b1_algebra" }
        val b2 = plan.skillStates.first { it.nodeId == "math_b2_functions" }
        val phys = plan.skillStates.first { it.nodeId == "phys_mext_core" }

        assertTrue("Earned Lv 3 unlock must stay monotonic (got Lv ${b1.unlockedLevel})", b1.unlockedLevel >= 3)
        assertTrue("Earned block clear must NOT re-lock", b1.blockClearedForNext)
        assertTrue("Blok 2 must remain unlocked when student struggles on Blok 1 Lv 3", b2.prerequisitesMet)
        assertTrue("Physics must remain unlocked", phys.prerequisitesMet)
        assertTrue("Remedial mode should activate gently without erasing unlocks", b1.remedialModeActive)
        assertEquals("Recommended level should step down by 1 in remedial", 2, b1.recommendedLevel)
    }

    @Test
    fun bktLv1ThreeStraightCorrectBreaksOutOfDeadlock() {
        val nodes = listOf(
            MasteryNodeEntity("math_b1_algebra", "MATH", "SCHOLARSHIP", 1, "Blok 1: Aljabar", "", 20, 3, 120, 10, "LEARNED", "", "[]")
        )
        // 3 early misses followed by 3 straight correct answers at Lv 1 (recent5 acc is 60% < 68%, but last 3 are 100% clean!)
        val attempts = listOf(
            PracticeAttemptEntity("w1", "math_b1_algebra", "Aljabar", "FOUNDATION", false, 40, "KONSEP_ATURAN", 2, 0, 1, "", "", nowEpoch - 60_000),
            PracticeAttemptEntity("w2", "math_b1_algebra", "Aljabar", "FOUNDATION", false, 40, "KONSEP_ATURAN", 2, 0, 1, "", "", nowEpoch - 50_000),
            PracticeAttemptEntity("w3", "math_b1_algebra", "Aljabar", "FOUNDATION", false, 40, "KONSEP_ATURAN", 2, 0, 1, "", "", nowEpoch - 40_000),
            PracticeAttemptEntity("c1", "math_b1_algebra", "Aljabar", "FOUNDATION", true, 30, "LANCAR", 4, 0, 2, "", "", nowEpoch - 30_000),
            PracticeAttemptEntity("c2", "math_b1_algebra", "Aljabar", "FOUNDATION", true, 28, "LANCAR", 4, 0, 2, "", "", nowEpoch - 20_000),
            PracticeAttemptEntity("c3", "math_b1_algebra", "Aljabar", "FOUNDATION", true, 25, "LANCAR", 4, 0, 2, "", "", nowEpoch - 10_000)
        )
        val plan = AdaptiveLearningEngine.computePlan(nowEpoch, nodes, attempts, emptyList())
        val b1 = plan.skillStates.first()
        assertEquals("3 straight clean Lv 1 solves must unlock Lv 2 without 3/3 deadlock", 2, b1.unlockedLevel)
    }

    @Test
    fun speakingShortClipCannotCheeseAndTrueMasteryReachesBand8() {
        val shortDsp = OralDspMetrics(
            speechDetected = true,
            avgRmsDb = -18.0,
            peakRmsDb = -8.0,
            noiseFloorDb = -46.0,
            voicedRatio = 0.72f,
            activeSpeechSeconds = 1.5,
            startDelaySec = 0.3,
            pausesOver3Sec = 0,
            pausesOver5Sec = 0,
            longestPauseSec = 0.2,
            speechRateSps = 3.0f,
            pitchVarianceHz = 25.0,
            structureScore = 88,
            fillerStretchCount = 0,
            stumbleCount = 0,
            signalQuality = "JERNIH",
            suggestedRating = "TOO_SHORT",
            weaknessTags = "Terlalu singkat",
            coachingAdvice = "Rekam minimal 15 detik."
        )
        val shortAudit = SpeakingEvaluationEngine.evaluate(
            dsp = shortDsp,
            promptText = "Explain PID control stability.",
            transcript = "",
            durationSeconds = 2
        )
        assertTrue("1.5s clip must be capped <= 42 (got ${shortAudit.overallScore})", shortAudit.overallScore <= 42)
        assertTrue("1.5s clip must be capped <= Band 4.5 (got ${shortAudit.estimatedBand})", shortAudit.estimatedBand <= 4.5)

        val masterDsp = shortDsp.copy(activeSpeechSeconds = 28.0, suggestedRating = "SMOOTH")
        val masterAudit = SpeakingEvaluationEngine.evaluate(
            dsp = masterDsp,
            promptText = "Solve for x: x^2 = 144 for x > 0.",
            transcript = "Firstly, we isolate the squared variable because the equation is x squared equals 144. Since x is positive, taking the square root gives twelve. Therefore, the final result is twelve.",
            durationSeconds = 30,
            expectedNumericAnswer = 12.0,
            solutionSteps = listOf("Take positive square root of 144 to get 12")
        )
        assertEquals("Strong audio + strong ASR discourse should reach Band 8.0", 8.0, masterAudit.estimatedBand, 0.01)

        val wrongOralMath = SpeakingEvaluationEngine.evaluate(
            dsp = masterDsp,
            promptText = "Solve for x: 2x + 3 = 13.",
            transcript = "Firstly, let me subtract three from thirteen to isolate the variable x, and therefore the final answer is 999.",
            durationSeconds = 22,
            expectedNumericAnswer = 5.0,
            solutionSteps = listOf("Subtract 3 from both sides", "Divide by 2 to isolate x")
        )
        val disc = wrongOralMath.subSkills.first { it.code == "SPK_DISCOURSE" }
        assertEquals("Wrong spoken final number 999 must fail SPK_DISCOURSE", "KURANG", disc.status)
    }

    @Test
    fun writingEvaluatorBlocksCopyPasteAndWordSaladWithZeroStemFalsePositives() {
        val prompt = AcademicWritingEvaluator.promptBank.first { it.id == "wr_ielts2_1" }

        val copied = "${prompt.prompt} ${prompt.prompt} ${prompt.prompt}"
        val copyEval = AcademicWritingEvaluator.evaluate(prompt, copied, isZeroStart = false)
        assertTrue("Prompt copy-paste must trigger WR_PROMPT_COPY", copyEval.subSkills.any { it.code == "WR_PROMPT_COPY" })
        assertTrue("Prompt copy-paste band must be capped <= 4.5", copyEval.estimatedBand <= 4.5)
        assertFalse(copyEval.passedTarget)

        val salad = "Although however whereas nevertheless consequently therefore furthermore moreover autonomous robotics sensor fusion perception autonomy calibration optimization variance efficiency stability precision implementation methodology."
        val saladEval = AcademicWritingEvaluator.evaluate(prompt, salad, isZeroStart = false)
        assertTrue("Word salad must trigger WR_COHERENCE_SALAD", saladEval.subSkills.any { it.code == "WR_COHERENCE_SALAD" })
        assertTrue("Word salad band must be capped <= 4.5", saladEval.estimatedBand <= 4.5)

        val validStemProse = "Using a USB interface and an LQR controller, integrating multiple sensors is not only fast but also highly reliable. Although calibration takes time, this system reduces drift significantly because the error is so small in practice, etc."
        val cleanEval = AcademicWritingEvaluator.evaluate(prompt, validStemProse, isZeroStart = true)
        assertTrue("Valid STEM English must produce zero false grammar flags (got ${cleanEval.grammarErrorFlags})", cleanEval.grammarErrorFlags.isEmpty())
    }

    @Test
    fun answerEvaluatorRejectsNegationsUnitConflictsAndBadLogic() {
        val numProb = PracticeProblem(
            id = "p_unit",
            nodeId = "phys_mext_core",
            topicLabel = "Fisika",
            question = "Hitung kecepatan akhirnya dalam m/s.",
            expectedNumericAnswer = 5.0,
            solutionSteps = listOf("v = 5 m/s"),
            oralEnglishHint = ""
        )
        assertFalse("Leading 'bukan 5' must be rejected", AnswerEvaluator.evaluate(numProb, "bukan 5", 20).isCorrect)
        val unitEval = AnswerEvaluator.evaluate(numProb, "5 km/h", 20)
        assertFalse("Unit mismatch km/h vs m/s must be rejected", unitEval.isCorrect)
        assertEquals("SALAH_SATUAN", unitEval.errorTag)

        val probProb = numProb.copy(question = "Berapa peluangnya?", expectedNumericAnswer = 0.5)
        assertTrue("50% should match 0.5 probability", AnswerEvaluator.evaluate(probProb, "50%", 20).isCorrect)

        assertEquals(144.0, AnswerEvaluator.parseMathNumber("one hundred forty four")!!, 0.01)
        assertEquals(2500.0, AnswerEvaluator.parseMathNumber("two thousand five hundred")!!, 0.01)

        val quantProb = PracticeProblem(
            id = "log_q",
            nodeId = "math_b8_logic",
            topicLabel = "Logika",
            question = "Negasi untuk semua x, f(x) > 0",
            expectedNumericAnswer = null,
            acceptedTextAnswers = listOf("ada x sehingga f(x) <= 0"),
            solutionSteps = listOf("ada x sehingga f(x) <= 0"),
            oralEnglishHint = ""
        )
        assertFalse("'tidak ada x sehingga f(x) <= 0' is WRONG negation", AnswerEvaluator.evaluate(quantProb, "tidak ada x sehingga f(x) <= 0", 20).isCorrect)
        assertTrue("'ada x sehingga 0 >= f(x)' is valid", AnswerEvaluator.evaluate(quantProb, "ada x sehingga 0 >= f(x)", 20).isCorrect)

        val suffProb = quantProb.copy(
            id = "log_s",
            acceptedTextAnswers = listOf("cukup", "sufficient")
        )
        assertFalse("'Q adalah syarat cukup bagi P' reverses roles", AnswerEvaluator.evaluate(suffProb, "Q adalah syarat cukup bagi P", 20).isCorrect)
        assertTrue("'syarat cukup (Q adalah syarat perlu)' is valid", AnswerEvaluator.evaluate(suffProb, "syarat cukup (Q adalah syarat perlu)", 20).isCorrect)
    }

    @Test
    fun uploadAndProfileEvaluatorsPreventFalseScoresAndCalendarBugs() {
        val scaleText = "IELTS 9-band scale ranges from 4.0 to 9.0 for academic applicants worldwide."
        assertFalse("Scale range text must NOT verify as IELTS 9.0", UploadVerificationEngine.verifyExtractedText("LANGUAGE_IELTS", scaleText, 2048L).accepted)

        val topikYearText = "TOPIK 2026 official registration schedule announcement for Korea."
        assertFalse("TOPIK 2026 must NOT parse '2' as Level 2", UploadVerificationEngine.verifyExtractedText("LANGUAGE_TOPIK", topikYearText, 2048L).accepted)

        // WIB calendar days: deadline 15 Jan 2027 20:00 WIB, now = 16 Jan 2027 01:00 WIB -> MUST be -1, NOT 0!
        val deadlineWib = 1800018000000L // 15 Jan 2027 20:00 WIB
        val nextDayWib = deadlineWib + 5 * 3_600_000L // 16 Jan 2027 01:00 WIB
        val sch = ScholarshipEntity(
            id = "sh_debrecen", name = "Debrecen", program = "BSc CS", country = "Hungaria",
            priorityRank = 1, fitRank = 1, status = "OPEN", openDateEpoch = 1L,
            deadlineEpoch = deadlineWib, deadlineApprox = "15 Jan 2027", portalUrl = "", infoUrl = "",
            guidelinePdfUrl = "", feeText = "Rp0", minIelts = 5.5, fitSummary = "", stagesJson = "[]", notes = ""
        )
        val ev = DynamicProfileEvaluator.evaluateAll(
            nowEpoch = nextDayWib,
            scholarships = listOf(sch),
            documents = emptyList(),
            achievements = emptyList(),
            masteryNodes = emptyList(),
            settings = LockInSettings()
        ).first()
        assertEquals("Expired deadline past midnight WIB must be -1 days, not 0", -1L, ev.daysRemaining)

        // Old 2025 IELTS uploaded in 2026 must STILL expire after 29 March 2027
        val afterExpiry = 1806500000000L // 31 Mar 2027
        val oldIeltsUploadedLate = AchievementEntity(
            id = "ach_ielts_old", category = "LANGUAGE_IELTS", title = "IELTS 2025 TRF",
            extractedScore = 5.5, verifiedPoints = 5, fileUri = "/tmp/ielts.pdf",
            fileHashSha256 = "h1", verificationSummary = "IELTS Band 5.5 terverifikasi (2025)",
            createdAtEpoch = 1790000000000L // uploaded in Sep 2026
        )
        val evExp = DynamicProfileEvaluator.evaluateAll(
            nowEpoch = afterExpiry,
            scholarships = listOf(sch),
            documents = emptyList(),
            achievements = listOf(oldIeltsUploadedLate),
            masteryNodes = emptyList(),
            settings = LockInSettings()
        ).first()
        assertFalse("Old 2025 IELTS uploaded in 2026 must expire after 29 Mar 2027", evExp.isEligibleNow)
    }

    @Test
    fun scratchpadOcrPreservesThousandsAndIgnoresInequalities() {
        val norm = ScratchpadAnalyzer.normalizeMathOcr(listOf("1,000 + 250 = 1,250"))
        assertEquals("1000 + 250 = 1250", norm.first())
        val audit = ScratchpadAnalyzer.auditDerivationLines(listOf("f(x) <= 0"))
        assertTrue("Inequality f(x) <= 0 must not produce spurious equation error", audit.issues.isEmpty())
    }

    @Test
    fun infiniteHighUniBankHasZeroFormattingBugsAndZeroHintLeaks() {
        val nodes = listOf(
            "math_b1_algebra", "math_b2_functions", "math_b3_trig", "math_b4_calculus",
            "math_b5_sequences", "math_b6_combinatorics", "math_b7_matrices_vectors",
            "math_b8_logic", "phys_mext_core"
        )
        val logicQuestions = mutableSetOf<String>()
        val physTopics = mutableSetOf<String>()
        for (node in nodes) {
            for (lvl in 1..4) {
                for (seed in 1L..16L) {
                    val p = PracticeAndPromptGenerator.generateMathOrPhysicsProblem(node, seed = seed * 31L + lvl, forcedLevel = lvl)
                    assertTrue("Blank question for $node L$lvl", p.question.isNotBlank())
                    assertFalse("Sign formatting bug '+ -' in ${p.id}: ${p.question}", p.question.contains("+ -"))
                    assertEquals("Expected 3 hints for ${p.id}", 3, p.hints.size)
                    assertTrue("Expected non-empty solution steps for ${p.id}", p.solutionSteps.isNotEmpty())
                    if (node == "math_b8_logic") logicQuestions.add(p.topicLabel)
                    if (node == "phys_mext_core") physTopics.add(p.topicLabel)
                }
            }
        }
        assertTrue("Logic bank should have >= 6 distinct topic variants (got ${logicQuestions.size})", logicQuestions.size >= 6)
        assertTrue("Physics bank should have >= 10 distinct topic variants (got ${physTopics.size})", physTopics.size >= 10)
    }

    @Test
    fun seedDataMatchesAgreedScholarshipPriorityAndFactualGates() {
        val mainDir = listOf(File("src/main"), File("app/src/main")).first { it.exists() }
        val json = Json { ignoreUnknownKeys = true }
        val bundle = json.decodeFromString<SeedBundle>(File(mainDir, "assets/seed_data.json").readText())
        val sorted = bundle.scholarships.sortedBy { it.priorityRank }

        val expectedTop9 = listOf(
            "sh_debrecen",
            "gks_embassy",
            "sh_nyiregyhaza",
            "gks_uic_ajou",
            "romania_gov",
            "mext_kosen",
            "turkiye_burslari",
            "sh_miskolc",
            "mext_senshu"
        )
        assertEquals(expectedTop9, sorted.take(9).map { it.id })

        val dreamIds = setOf("mit_eecs", "icl_eee_ai", "tu_delft_cse", "eth_zurich_cs", "kaist_regular", "asean_sg")
        for (id in dreamIds) {
            val sch = bundle.scholarships.first { it.id == id }
            assertEquals("$id must be LOCKED_CONDITIONAL", "LOCKED_CONDITIONAL", sch.status)
            assertEquals("$id must be DREAM_REACH", "DREAM_REACH", sch.targetTier)
        }
    }
}
