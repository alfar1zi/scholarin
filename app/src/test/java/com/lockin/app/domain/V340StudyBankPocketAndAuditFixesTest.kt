package com.lockin.app.domain

import android.app.usage.UsageEvents
import com.lockin.app.data.local.MasteryNodeEntity
import com.lockin.app.data.local.PracticeAttemptEntity
import com.lockin.app.data.preferences.LockInSettings
import com.lockin.app.service.UsageEventSample
import com.lockin.app.service.UsageStatsQuotaTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.sin

class V340StudyBankPocketAndAuditFixesTest {

    // 1. Study Bank: earn 5:1, earn quick quiz +2m, spend, daily cap, WIB rollover, emergency 1x/day
    @Test
    fun studyBankEarnSpendCapAndDailyRolloverWorkAccurately() {
        val today = "2026-12-24"
        val base = LockInSettings(
            studyBankEnabled = true,
            studyBankDailyCapMinutes = 25,
            studyBankMinutesPerReward = 5,
            studyBankQuizRewardMinutes = 2,
            mindfulPauseSeconds = 8,
            studyBankDateKey = today
        )

        // 15 min study (900s) at 5:1 -> +180s (3m)
        val afterStudy = StudyBankEngine.earnFromStudySeconds(base, 15 * 60, today)
        assertEquals(180, afterStudy.actualDeltaSeconds)
        assertEquals(180, afterStudy.balanceSeconds)

        val s1 = base.copy(
            studyBankDateKey = afterStudy.dateKeyWib,
            studyBankBalanceSeconds = afterStudy.balanceSeconds,
            studyBankEarnedTodaySeconds = afterStudy.earnedTodaySeconds,
            studyBankSpentTodaySeconds = afterStudy.spentTodaySeconds
        )

        // 1 Pocket Quick Quiz -> +120s (2m) -> total 300s (5m)
        val afterQuiz = StudyBankEngine.earnFromQuickQuiz(s1, today)
        assertEquals(120, afterQuiz.actualDeltaSeconds)
        assertEquals(300, afterQuiz.balanceSeconds)

        // Spend 120s -> 180s left, 120s spent
        val s2 = s1.copy(
            studyBankBalanceSeconds = afterQuiz.balanceSeconds,
            studyBankEarnedTodaySeconds = afterQuiz.earnedTodaySeconds
        )
        val afterSpend = StudyBankEngine.spendSeconds(s2, 120, today)
        assertEquals(180, afterSpend.balanceSeconds)
        assertEquals(120, afterSpend.spentTodaySeconds)

        // Hard Cap test: attempting to earn 5000s must clamp strictly to 25m (1500s) daily cap
        val capped = StudyBankEngine.earnDirectSeconds(s2, 5000, today)
        assertEquals(1500, capped.earnedTodaySeconds)

        // Next WIB day resets balance/earned/spent cleanly to 0
        val nextDaySnap = StudyBankEngine.snapshotForToday(
            s2.copy(studyBankSpentTodaySeconds = 1500),
            todayWibIso = "2026-12-25"
        )
        assertEquals(0, nextDaySnap.balanceSeconds)
        assertEquals(0, nextDaySnap.spentTodaySeconds)
        assertFalse(nextDaySnap.isDailyCapReached)

        // Emergency unlock limit: 1x/day
        assertEquals(1, StudyBankEngine.emergencyUnlocksRemainingToday(base, today))
        val usedEmergency = base.copy(emergencyUnlockDateKey = today, emergencyUnlockCountToday = 1)
        assertEquals(0, StudyBankEngine.emergencyUnlocksRemainingToday(usedEmergency, today))
        assertEquals(1, StudyBankEngine.emergencyUnlocksRemainingToday(usedEmergency, "2026-12-25"))
    }

    // 2. Blocker Loopholes: Chrome social URLs, YouTube Shorts, Mindful Pause, Study Bank Empty/Cap, Claude whitelist
    @Test
    fun blockerCatchesBrowserSocialUrlsYoutubeShortsAndAppliesStudyBankFlow() {
        assertEquals("TikTok (Browser)", AppBlockerRuleEvaluator.detectBlockedSocialUrlLabel("https://www.tiktok.com/@creator/video/123"))
        assertEquals("Instagram (Browser)", AppBlockerRuleEvaluator.detectBlockedSocialUrlLabel("m.instagram.com/reels/abc"))
        assertEquals("Threads (Browser)", AppBlockerRuleEvaluator.detectBlockedSocialUrlLabel("threads.net/@user"))
        assertEquals("YouTube Shorts (Browser)", AppBlockerRuleEvaluator.detectBlockedSocialUrlLabel("https://m.youtube.com/shorts/xyz"))
        // Academic/search URLs MUST NOT be blocked
        assertNull(AppBlockerRuleEvaluator.detectBlockedSocialUrlLabel("https://arxiv.org/abs/2305.12345"))
        assertNull(AppBlockerRuleEvaluator.detectBlockedSocialUrlLabel("https://www.google.com/search?q=tiktok+recommendation+algorithm"))
        assertNull(AppBlockerRuleEvaluator.detectBlockedSocialUrlLabel("https://www.youtube.com/watch?v=mit1806"))
        assertTrue("com.anthropic.claude" in AppBlockerRuleEvaluator.PERMANENT_WHITELIST)

        val nowWib = ZonedDateTime.of(2026, 12, 24, 15, 0, 0, 0, WibTimeConverter.WIB_ZONE)
        val todayIso = nowWib.toLocalDate().toString()

        // Outside schedule with 0 Study Bank balance -> STUDY_BANK_EMPTY on TikTok, YouTube Shorts, and Chrome Instagram
        val emptyBankSettings = LockInSettings(studyBankEnabled = true, studyBankDateKey = todayIso, studyBankBalanceSeconds = 0)
        val tiktokRes = AppBlockerRuleEvaluator.evaluateTarget(
            packageName = "com.ss.android.ugc.trill",
            settings = emptyBankSettings,
            rulesByPackage = emptyMap(),
            schedules = emptyList(),
            now = nowWib
        )
        assertTrue(tiktokRes.shouldBlock)
        assertEquals(BlockDecisionReason.STUDY_BANK_EMPTY, tiktokRes.reason)

        val shortsRes = AppBlockerRuleEvaluator.evaluateTarget(
            packageName = "com.google.android.youtube",
            settings = emptyBankSettings,
            rulesByPackage = emptyMap(),
            schedules = emptyList(),
            now = nowWib,
            isYoutubeShorts = true
        )
        assertTrue(shortsRes.shouldBlock)
        assertEquals(BlockDecisionReason.STUDY_BANK_EMPTY, shortsRes.reason)

        // Normal YouTube lecture (isYoutubeShorts = false) remains 100% FREE
        val normalYt = AppBlockerRuleEvaluator.evaluateTarget(
            packageName = "com.google.android.youtube",
            settings = emptyBankSettings,
            rulesByPackage = emptyMap(),
            schedules = emptyList(),
            now = nowWib,
            isYoutubeShorts = false
        )
        assertFalse(normalYt.shouldBlock)

        // With positive balance & mindfulPausePassed = false -> MINDFUL_PAUSE first
        val positiveSettings = emptyBankSettings.copy(studyBankBalanceSeconds = 300)
        val pauseRes = AppBlockerRuleEvaluator.evaluateTarget(
            packageName = "com.instagram.barcelona",
            settings = positiveSettings,
            rulesByPackage = emptyMap(),
            schedules = emptyList(),
            now = nowWib,
            mindfulPausePassed = false
        )
        assertTrue(pauseRes.shouldBlock)
        assertEquals(BlockDecisionReason.MINDFUL_PAUSE, pauseRes.reason)

        // After completing Mindful Pause -> allowed with shouldDrainStudyBank = true
        val drainRes = AppBlockerRuleEvaluator.evaluateTarget(
            packageName = "com.instagram.barcelona",
            settings = positiveSettings,
            rulesByPackage = emptyMap(),
            schedules = emptyList(),
            now = nowWib,
            mindfulPausePassed = true
        )
        assertFalse(drainRes.shouldBlock)
        assertTrue(drainRes.shouldDrainStudyBank)
    }

    // 3. UsageStatsQuotaTracker: screen-off & midnight bugs fixed + External Study Summary
    @Test
    fun usageStatsIgnoresScreenOffAndHandlesMidnightRolloverCleanly() {
        val midnight = LocalDate.of(2026, 12, 24).atStartOfDay(WibTimeConverter.WIB_ZONE).toInstant().toEpochMilli()
        val now = midnight + 120 * 60_000L // 02:00 WIB

        val events = listOf(
            // Gemini already open 20 min before midnight, paused 10 min after midnight -> should count 10 min today!
            UsageEventSample("com.google.android.apps.bard", "Main", UsageEvents.Event.ACTIVITY_RESUMED, midnight - 20 * 60_000L),
            UsageEventSample("com.google.android.apps.bard", "Main", UsageEvents.Event.ACTIVITY_PAUSED, midnight + 10 * 60_000L),
            // Claude opened at 00:20, screen turned OFF at 00:35 (missing PAUSED event!) -> must count ONLY 15 min, NOT 100 min!
            UsageEventSample("com.anthropic.claude", "Chat", UsageEvents.Event.ACTIVITY_RESUMED, midnight + 20 * 60_000L),
            UsageEventSample(null, null, UsageEvents.Event.SCREEN_NON_INTERACTIVE, midnight + 35 * 60_000L)
        )
        val mins = UsageStatsQuotaTracker.aggregateForegroundMinutes(events, midnight, now, screenCurrentlyInteractive = false)
        assertEquals(10, mins["com.google.android.apps.bard"])
        assertEquals(15, mins["com.anthropic.claude"])

        val extSummary = StudyBankEngine.computeExternalStudySummary(mins)
        assertEquals(25, extSummary.totalCreditedMinutes)
        assertTrue(extSummary.summaryText.contains("Claude 15m"))
        assertTrue(extSummary.summaryText.contains("Gemini 10m"))
    }

    // 4. PatternLearningEngine fixes: non-A distribution, classical_lagrangian node ID, placeholder guard, overlap fix, chunk isolation
    @Test
    fun patternEngineCheckpointsPermuteCorrectIndexAndIsolateChunksFromBkt() {
        val lagrangianProb = ResearchEngineeringProblemGenerator.generate(
            nodeId = "mastery_classical_lagrangian",
            level = 1,
            rng = kotlin.random.Random(1234L)
        )
        val lagCps = PatternLearningEngine.buildStemMicroCheckpoints(lagrangianProb)
        assertTrue(lagCps.first().title.contains("Fisika", ignoreCase = true) || lagCps.first().title.contains("SI", ignoreCase = true))

        // Across 20 distinct problems, correctIndex MUST NOT always be 0!
        val correctIndices = (1..20).flatMap { i ->
            val p = PracticeAndPromptGenerator.generateMathOrPhysicsProblem("math_b1_algebra", forcedLevel = 1, seed = i * 97L)
            PatternLearningEngine.buildStemMicroCheckpoints(p).map { it.correctIndex }
        }.toSet()
        assertTrue("Expected correctIndex to span multiple options, got $correctIndices", correctIndices.size >= 2)

        // Placeholder guard in Writing chunk
        val prompt = AcademicWritingEvaluator.promptsForTrack("IELTS_TASK2").first()
        val introChunk = PatternLearningEngine.writingChunksForTrack("IELTS_TASK2").first()
        val withPlaceholder = PatternLearningEngine.evaluateWritingChunk(
            prompt,
            introChunk,
            "While some people argue that [paraphrase topik], I argue that the benefits strongly outweigh the drawbacks because of efficiency and safety."
        )
        assertFalse(withPlaceholder.passed)
        assertTrue(withPlaceholder.slotChecks.first().detail.contains("placeholder", ignoreCase = true))

        // Chunk attempts (PAT_STAGE, wrchk_, spchk_) must NOT inflate STEM BKT or unlock full-essay Writing Lv 2
        val nodes = listOf(
            MasteryNodeEntity(
                id = "math_b1_algebra", pillar = "MATH", trackType = "SCHOLARSHIP", orderIndex = 1,
                title = "Blok 1: Aljabar", description = "", targetProblems = 20, targetMinutes = 300, resourcesJson = "[]"
            ),
            MasteryNodeEntity(
                id = "eng_academic_writing", pillar = "ENGLISH", trackType = "SCHOLARSHIP", orderIndex = 11,
                title = "Academic Writing", description = "", targetProblems = 20, targetMinutes = 300, resourcesJson = "[]"
            )
        )
        val chunkOnlyAttempts = listOf(
            PracticeAttemptEntity("stchk_1", "math_b1_algebra", "Stage 1", "PAT_STAGE", true, 5, "PAT_SOLID", 0, 0, 0, "PAT_ID=stem_s1_pattern_trap;PAT_SCORE=95", "", 1000L),
            PracticeAttemptEntity("stchk_2", "math_b1_algebra", "Stage 2", "PAT_STAGE", true, 5, "PAT_SOLID", 0, 0, 0, "PAT_ID=stem_s2_setup_law;PAT_SCORE=95", "", 2000L),
            PracticeAttemptEntity("wrchk_1", "eng_academic_writing", "P1", "IELTS_TASK2_CHUNK", true, 40, "PAT_SOLID", 90, 0, 4, "PAT_ID=wr_t2_p1_intro;PAT_SCORE=90", "", 3000L),
            PracticeAttemptEntity("wrchk_2", "eng_academic_writing", "P2", "IELTS_TASK2_CHUNK", true, 40, "PAT_SOLID", 90, 0, 4, "PAT_ID=wr_t2_p2_body1;PAT_SCORE=90", "", 4000L)
        )
        val plan = AdaptiveLearningEngine.computePlan(5000L, nodes, chunkOnlyAttempts, emptyList())
        val mathSkill = plan.skillStates.first { it.nodeId == "math_b1_algebra" }
        val wrSkill = plan.skillStates.first { it.nodeId == "eng_academic_writing" }
        assertEquals(0, mathSkill.attemptsCount)
        assertEquals(1, wrSkill.unlockedLevel)
    }

    // 5. AcademicWritingEvaluator % regex & complex consistency
    @Test
    fun writingEvaluatorMatchesPercentagesAndKeepsComplexCountConsistent() {
        val prompt = AcademicWritingEvaluator.promptsForTrack("RESEARCH").first()
        val essay = "Although autonomous drones require reliable localization, standard inertial sensors suffer from rapid drift under vibration. " +
            "We propose a tightly coupled visual-inertial estimator that reduced trajectory error by 34% across benchmarks. " +
            "Consequently, real-time perception remains stable when visual features degrade."
        val eval = AcademicWritingEvaluator.evaluate(prompt, essay, isZeroStart = false)
        val dissectedComplex = eval.sentenceAudits.count { it.clauseType == "COMPLEX" || it.clauseType == "COMPOUND_COMPLEX" }
        val reportedComplexRatio = dissectedComplex.toDouble() / eval.sentenceAudits.size.coerceAtLeast(1)
        assertEquals(reportedComplexRatio, eval.complexSentenceRatio, 0.05)
    }

    // 6. OralDspAnalyzer: quiet speech syllable rate & normal inter-word gaps don't falsely stumble
    @Test
    fun oralDspHandlesQuietSpeechWithoutCollapsingSps() {
        val sr = 16000
        val durSec = 4
        val total = sr * durSec
        val pcm = ShortArray(total)
        // Generate quiet (~ -35 dB, amplitude ~580) modulated harmonic voice at 150 Hz with 3 Hz syllable envelope
        for (i in 0 until total) {
            val t = i.toDouble() / sr
            val env = 0.35 + 0.65 * (0.5 * (1.0 + sin(2.0 * PI * 3.0 * t)))
            val wave = 0.7 * sin(2.0 * PI * 150.0 * t) + 0.3 * sin(2.0 * PI * 300.0 * t)
            pcm[i] = (650.0 * env * wave).toInt().coerceIn(-32767, 32767).toShort()
        }
        val metrics = OralDspAnalyzer.analyzePcmSamples(pcm, sr)
        assertTrue("Quiet speech should be detected", metrics.speechDetected)
        assertTrue("Quiet speech sps should not collapse to 0.6 (was ${metrics.speechRateSps})", metrics.speechRateSps >= 1.5f)
    }

    // 7. All 16 Frontier blocks produce 100% distinct questions across Lv 2, Lv 3, and Lv 4 Promotion Exams!
    @Test
    fun allSixteenFrontierBlocksProduceUniquePromotionExamQuestions() {
        val frontierIds = listOf(
            "mastery_linalg_ode", "mastery_multivar_vector_calc", "mastery_prob_stochastic", "mastery_convex_opt",
            "mastery_classical_lagrangian", "mastery_em_optics_asml", "mastery_dsp_signals", "mastery_embedded_cpp",
            "mastery_control_kalman", "mastery_cuda_parallel", "mastery_cv_opencv", "mastery_ros2_autonomy",
            "mastery_deep_learning_3d", "mastery_rl_sim2real", "mastery_sensor_fusion_edge", "mastery_research_paper_craft"
        )
        for (nodeId in frontierIds) {
            for (targetLevel in 2..4) {
                val qs = PromotionExamEngine.generatePromotionQuestions(nodeId, targetLevel, seed = 2026L + targetLevel)
                val distinctIds = qs.map { it.problem.id }.toSet()
                assertEquals(
                    "Duplicate questions detected in Promotion Exam for $nodeId Lv $targetLevel: ${qs.map { it.problem.id }}",
                    qs.size,
                    distinctIds.size
                )
            }
        }
    }
}
