package com.lockin.app.domain

import com.lockin.app.data.local.MasteryNodeEntity
import com.lockin.app.data.local.OralDrillRecordingEntity
import com.lockin.app.data.local.PracticeAttemptEntity
import com.lockin.app.data.preferences.LockInSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime

class V360FullAuditAndLeveledPronunciationTest {

    @Test
    fun pronunciationStudioCoversAllFiveLevelsAndInfiniteProceduralVariations() {
        val tracks = listOf(
            PronunciationTrack.ORAL_MATH,
            PronunciationTrack.IELTS_P1,
            PronunciationTrack.IELTS_P2,
            PronunciationTrack.IELTS_P3_INTERVIEW
        )
        for (track in tracks) {
            for (lvl in PronunciationBandLevel.entries) {
                val seed0 = PronunciationStudioEngine.sentencesFor(track, lvl, variationSeed = 0)
                val seed1 = PronunciationStudioEngine.sentencesFor(track, lvl, variationSeed = 1)
                val seed2 = PronunciationStudioEngine.sentencesFor(track, lvl, variationSeed = 2)
                assertTrue("$track $lvl must have >= 2 sentences", seed0.size >= 2)
                assertNotEquals(
                    "Incrementing variationSeed must yield fresh sentence text for $track $lvl",
                    seed1.first().fullText,
                    seed2.first().fullText
                )
                seed0.forEach { s ->
                    assertTrue("Every sentence (${s.id}) must have >= 2 key vocab/connector/math words", s.keyVocabWords.size >= 2)
                }
            }
        }
    }

    @Test
    fun pronunciationBandCalibrationAutoPromotesAndEnforcesCooldown() {
        val l1List = PronunciationStudioEngine.sentencesFor(PronunciationTrack.ORAL_MATH, PronunciationBandLevel.LEVEL_1, 0)
        val sA = l1List[0]
        val sB = l1List[1]

        val alignA = PronunciationStudioEngine.alignLiveTranscript(sA, sA.fullText, isFinalPass = true)
        val resA = PronunciationStudioEngine.evaluateSentenceAttempt(sA, alignA)
        assertTrue(resA.passed)
        val (dna1, promo1) = PronunciationStudioEngine.mergeAttemptIntoDna(
            current = PronunciationDnaState(unlockedLevel = 1),
            sentence = sA,
            alignment = alignA,
            result = resA,
            baselineIelts = 5.5,
            nowEpoch = 10_000L
        )
        assertEquals(null, promo1)
        assertTrue("Re-passing same sentence within 10m must be on cooldown", PronunciationStudioEngine.isRewardOnCooldown(dna1, sA.id, 10_000L + 60_000L))
        assertFalse("After 11m cooldown expires", PronunciationStudioEngine.isRewardOnCooldown(dna1, sA.id, 10_000L + 11 * 60_000L))

        val alignB = PronunciationStudioEngine.alignLiveTranscript(sB, sB.fullText, isFinalPass = true)
        val resB = PronunciationStudioEngine.evaluateSentenceAttempt(sB, alignB)
        val (dna2, promo2) = PronunciationStudioEngine.mergeAttemptIntoDna(
            current = dna1,
            sentence = sB,
            alignment = alignB,
            result = resB,
            baselineIelts = 5.5,
            nowEpoch = 20_000L
        )
        assertEquals("2 distinct Lv 1 passes must auto-promote to Lv 2", PronunciationBandLevel.LEVEL_2, promo2)
        assertEquals(2, dna2.unlockedLevel)

        val report = PronunciationStudioEngine.computeBandReport(dna2, baselineIelts = 5.5)
        assertTrue("Estimated band should rise >= 6.0 after clean passes", report.estimatedBand >= 6.0)
    }

    @Test
    fun lockedPrefixWithStrayWordAndKetatSkipNeverExplodesUnspokenWordsRed() {
        val s2 = PronunciationStudioEngine.allSentences.first { it.id == "om_s2_law" }
        // Pass 1: user says stray "well" before "I": "next well i square" -> words 0,1,2 green
        val p1 = PronunciationStudioEngine.alignLiveTranscript(s2, "next well i square", isFinalPass = false)
        val locked = p1.wordStates.filter { it.status == WordMatchStatus.CORRECT }.associateBy { it.index }
        assertTrue(0 in locked && 1 in locked && 2 in locked)

        // Pass 2: recomposition with locked={0,1,2} and exact same transcript -> unspoken word 3 ("both") MUST stay ACTIVE/PENDING, NOT RED!
        val p2 = PronunciationStudioEngine.alignLiveTranscript(s2, "next well i square", lockedStates = locked, isFinalPass = false)
        assertEquals(0, p2.redCount)
        assertEquals(WordMatchStatus.ACTIVE, p2.wordStates[3].status)
        assertEquals(WordMatchStatus.PENDING, p2.wordStates[4].status)

        // Ketat mode: user says "next banana", then taps "Lewati Kata" on word 1 ("I") with skipTokenFloor=2
        val strictBeforeSkip = PronunciationStudioEngine.alignLiveTranscript(s2, "next banana", strictWordByWord = true)
        assertEquals(WordMatchStatus.WRONG, strictBeforeSkip.wordStates[1].status)
        val strictAfterSkip = PronunciationStudioEngine.alignLiveTranscript(
            sentence = s2,
            primarySpokenText = "next banana",
            strictWordByWord = true,
            lockedStates = mapOf(0 to strictBeforeSkip.wordStates[0]),
            skippedIndices = setOf(1),
            skipTokenFloor = strictBeforeSkip.spokenTokenCount,
            isFinalPass = false
        )
        assertEquals("Word 2 ('square') must NOT inherit 'banana' as RED", WordMatchStatus.ACTIVE, strictAfterSkip.wordStates[2].status)
        assertEquals(1, strictAfterSkip.redCount)
    }

    @Test
    fun tokenizerHandlesNegativesProductsContractionsAcronymsAndStuttersCleanly() {
        val (toks, _) = PronunciationStudioEngine.tokenizeSpokenText("That's -2 and 5x in S.I. units, I'd check")
        assertTrue(toks.containsAll(listOf("that", "is", "negative", "two", "five", "x", "si", "i", "would")))

        // Stuttered "minus minus five x" should NOT jump ahead to second "minus" and mark "five x" red!
        val s3 = PronunciationStudioEngine.allSentences.first { it.id == "om_s3_algebra" }
        val res = PronunciationStudioEngine.alignLiveTranscript(
            sentence = s3,
            primarySpokenText = "Expanding the right side yields x squared minus minus five x minus fourteen equals zero",
            isFinalPass = false
        )
        assertEquals("Stutter must not cause cascading red", 0, res.redCount)
        val fiveState = res.wordStates.first { it.spec.normalizedTarget == "five" }
        assertEquals(WordMatchStatus.CORRECT, fiveState.status)
    }

    @Test
    fun positionalNBestDoesNotFalselyUpgradeDistantWords() {
        val s1 = PronunciationStudioEngine.allSentences.first { it.id == "om_s1_domain" }
        // User says "banana" at position 0 ("first"), while "first" appears only at index 18 of hypothesis #2
        val distantHyp = (1..17).joinToString(" ") { "other" } + " first"
        val res = PronunciationStudioEngine.alignLiveTranscript(
            sentence = s1,
            primarySpokenText = "banana",
            nBestHypotheses = listOf("banana", distantHyp),
            isFinalPass = false
        )
        assertEquals("Distant N-best token must NOT falsely upgrade index 0 to ORANGE", WordMatchStatus.WRONG, res.wordStates[0].status)
    }

    @Test
    fun youtubeShortsAndBrowserSocialsBlockEvenWhenStudyBankIsOff() {
        val settingsOff = LockInSettings(
            blockDuringSchedule = false,
            studyBankEnabled = false,
            enforceDailyQuota = false,
            blockYoutubeShorts = true,
            blockBrowserSocials = true
        )
        val now = ZonedDateTime.now(WibTimeConverter.WIB_ZONE)

        val shortsRes = AppBlockerRuleEvaluator.evaluateTarget(
            packageName = "com.google.android.youtube",
            settings = settingsOff,
            rulesByPackage = emptyMap(),
            schedules = emptyList(),
            now = now,
            isYoutubeShorts = true
        )
        assertTrue("YouTube Shorts must block when toggle ON even if Study Bank OFF", shortsRes.shouldBlock)
        assertEquals(BlockDecisionReason.YOUTUBE_SHORTS, shortsRes.reason)

        val browserRes = AppBlockerRuleEvaluator.evaluateTarget(
            packageName = "com.android.chrome",
            settings = settingsOff,
            rulesByPackage = emptyMap(),
            schedules = emptyList(),
            now = now,
            browserSocialLabel = "TikTok (Browser)"
        )
        assertTrue("Browser TikTok must block when toggle ON even if Study Bank OFF", browserRes.shouldBlock)
        assertEquals(BlockDecisionReason.BROWSER_SOCIAL, browserRes.reason)
    }

    @Test
    fun answerSpeakingWritingAndErrorDnaRegressionsAreFixed() {
        // 1. AnswerEvaluator: "2x" must NOT evaluate to 2.0, and "10 m/s" must NOT be flagged unsimplified!
        assertEquals(null, AnswerEvaluator.parseMathNumber("2x"))
        val physProblem = PracticeProblem(
            id = "p_vel",
            nodeId = "phys_mext_core",
            topicLabel = "Kinematika",
            level = 1,
            question = "Hitung kecepatan akhir (m/s).",
            expectedNumericAnswer = 10.0,
            oralEnglishHint = "Velocity equals displacement divided by time.",
            solutionSteps = listOf("v = 20 / 2 = 10 m/s")
        )
        val physEval = AnswerEvaluator.evaluate(physProblem, "10 m/s", 20, 0, LearnerConfidence.CONFIDENT, 0)
        assertTrue(physEval.isCorrect)
        assertFalse("10 m/s must not be flagged unsimplified", physEval.processInefficiencies.any { it.contains("disederhanakan", ignoreCase = true) })

        // 2. SpeakingEvaluationEngine: 2-word transcript cannot get Band 7.0 LR; wrong math answer capped <= 6.0; pitch=0 is CUKUP
        val strongDsp = OralDspMetrics(
            activeSpeechSeconds = 15.0,
            voicedRatio = 0.75f,
            speechRateSps = 2.8f,
            pitchVarianceHz = 0.0,
            avgRmsDb = -20.0,
            peakRmsDb = -8.0,
            noiseFloorDb = -50.0,
            structureScore = 82,
            signalQuality = "BAIK",
            speechDetected = true,
            suggestedRating = "SMOOTH"
        )
        val tinyTxAudit = SpeakingEvaluationEngine.evaluate(strongDsp, "Explain robot sensors", "hello world", 20)
        assertTrue("2-word transcript LR must be <= 5.5", (tinyTxAudit.ieltsBands?.lexicalResource ?: 0.0) <= 5.5)
        val pitchSkill = tinyTxAudit.subSkills.first { it.code == "SPK_MONOTONE" }
        assertEquals("Unmeasured pitchVarianceHz=0 must be CUKUP, not KURANG", "CUKUP", pitchSkill.status)

        val wrongMathAudit = SpeakingEvaluationEngine.evaluate(
            dsp = strongDsp.copy(pitchVarianceHz = 22.0),
            promptText = "Solve x + 2 = 9",
            transcript = "First we subtract two from both sides, therefore the final answer is ninety nine",
            durationSeconds = 20,
            expectedNumericAnswer = 7.0
        )
        assertTrue("Wrong Oral Math final answer must cap band <= 6.0", wrongMathAudit.estimatedBand <= 6.0)

        // 3. PatternLearningEngine: "___" unfilled stem rejected
        val wrPrompt = AcademicWritingEvaluator.promptsForTrack("IELTS_TASK2").first()
        val wrChunk = PatternLearningEngine.writingChunksForTrack("IELTS_TASK2").first()
        val unfilledEval = PatternLearningEngine.evaluateWritingChunk(
            prompt = wrPrompt,
            chunk = wrChunk,
            draft = "In recent decades, ___ has become widely debated. This essay argues that ___ because ___ and ___ in modern society today."
        )
        assertFalse("Unfilled ___ stem must fail volume_lang guard", unfilledEval.slotChecks.first { it.slotId == "volume_lang" }.passed)

        // 4. AcademicWritingEvaluator: compound subject "the camera and the sensor are" must NOT false-positive, "an house" caught
        val grammarCheck = AcademicWritingEvaluator.evaluate(
            prompt = wrPrompt,
            rawText = "Overall, the camera and the sensor are reliable inside an house for an hour.",
            isZeroStart = true
        )
        assertTrue("'an house' must be flagged", grammarCheck.grammarErrorFlags.any { it.contains("an house", ignoreCase = true) })
        assertFalse("'an hour' must NOT be flagged", grammarCheck.grammarErrorFlags.any { it.contains("an hour", ignoreCase = true) })
        assertFalse("Compound subject 'and the sensor are' must NOT false-positive", grammarCheck.grammarErrorFlags.any { it.contains("the sensor are", ignoreCase = true) })

        // 5. WidgetDataAggregator: externalStudyMinutesToday unifies streak across Heatmap and DailyVibe
        val now = System.currentTimeMillis()
        val todayIso = java.time.Instant.ofEpochMilli(now).atZone(WibTimeConverter.WIB_ZONE).toLocalDate().toString()
        val heatmap = WidgetDataAggregator.buildActivityHeatmap(now, emptyList(), emptyList(), emptyList(), 12, externalStudyMinutesToday = 20)
        val vibe = WidgetDataAggregator.buildDailyVibe(
            nowEpoch = now,
            sessions = emptyList(),
            attempts = emptyList(),
            oralRecordings = emptyList(),
            masteryNodes = emptyList(),
            schedules = emptyList(),
            settings = LockInSettings(externalStudyDateKey = todayIso, externalStudyTotalMinutes = 20)
        )
        assertEquals(1, heatmap.streakDays)
        assertEquals(1, vibe.streakDays)
        assertEquals(20, vibe.todayMinutes)

        // 6. AdaptiveLearningEngine: non-ORAL_MATH recording must NOT satisfy Math hasOralDefense gate
        val mathNode = MasteryNodeEntity(
            id = "math_b1_algebra",
            pillar = "MATH",
            trackType = "SCHOLARSHIP",
            orderIndex = 1,
            title = "Aljabar",
            description = "Fondasi",
            targetProblems = 10,
            completedProblems = 6,
            targetMinutes = 120,
            loggedMinutes = 120,
            stage = "PRACTICED",
            proofNote = "",
            resourcesJson = "[]"
        )
        val ieltsOnlyRec = OralDrillRecordingEntity(
            id = "rec_ielts_1",
            promptTitle = "Describe your morning routine",
            promptType = "IELTS_SPEAKING",
            filePath = "/tmp/fake.wav",
            durationSeconds = 25,
            pausesOver5Sec = 0,
            longestPauseSec = 1.0,
            selfRating = "SMOOTH",
            notes = "",
            overallScore = 85,
            structureScore = 80,
            createdAtEpoch = now - 1000L
        )
        val plan = AdaptiveLearningEngine.computePlan(
            nowEpoch = now,
            masteryNodes = listOf(mathNode),
            practiceAttempts = emptyList(),
            oralRecordings = listOf(ieltsOnlyRec),
            mextEnabled = false
        )
        val oralGate = plan.skillStates.first().gateChecks.firstOrNull { it.label.contains("Oral Defense") }
        assertNotNull(oralGate)
        assertFalse("IELTS hobby clip must NOT unlock STEM Oral Defense gate", oralGate!!.passed)
    }
}
