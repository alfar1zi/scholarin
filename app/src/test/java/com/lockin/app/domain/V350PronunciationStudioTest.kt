package com.lockin.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V350PronunciationStudioTest {

    @Test
    fun curriculumCoversAllFourTracksWithPhoneticGuidesAndBiasingKeywords() {
        val oralMath = PronunciationStudioEngine.sentencesForTrack(PronunciationTrack.ORAL_MATH)
        val ieltsP1 = PronunciationStudioEngine.sentencesForTrack(PronunciationTrack.IELTS_P1)
        val ieltsP2 = PronunciationStudioEngine.sentencesForTrack(PronunciationTrack.IELTS_P2)
        val p3Interview = PronunciationStudioEngine.sentencesForTrack(PronunciationTrack.IELTS_P3_INTERVIEW)

        assertTrue("Oral Math should have >= 10 sentences", oralMath.size >= 10)
        assertTrue("IELTS P1 should have >= 6 sentences", ieltsP1.size >= 6)
        assertTrue("IELTS P2 should have >= 5 sentences", ieltsP2.size >= 5)
        assertTrue("IELTS P3/Interview should have >= 6 sentences", p3Interview.size >= 6)

        PronunciationStudioEngine.allSentences.forEach { sentence ->
            assertTrue("Sentence ${sentence.id} must have words", sentence.words.isNotEmpty())
            assertTrue("Sentence ${sentence.id} must have biasing keywords", sentence.biasingKeywords.isNotEmpty())
            assertTrue("Sentence ${sentence.id} must have pattern structure", sentence.patternStructure.isNotBlank())
            sentence.words.forEach { word ->
                assertTrue("Word ${word.displayText} in ${sentence.id} must have phonetic guide", word.phoneticGuide.isNotBlank())
                assertTrue("Word ${word.displayText} in ${sentence.id} must have Indonesian tip", word.indonesianTip.isNotBlank())
            }
        }
    }

    @Test
    fun mathAndNumberNormalizationMatchesSpokenAndHyphenatedForms() {
        val (tokens, fillers) = PronunciationStudioEngine.tokenizeSpokenText("uh x^2 = 2 and >= 30%")
        assertEquals(listOf("uh"), fillers)
        assertTrue(tokens.contains("squared"))
        assertTrue(tokens.contains("equals"))
        assertTrue(tokens.contains("two"))
        assertTrue(tokens.contains("greater"))
        assertTrue(tokens.contains("thirty"))
        assertTrue(tokens.contains("percent"))

        // Full Oral Math Step 1 sentence including hyphenated "non-negative" spoken as "non negative" and "2" as numeral
        val s1 = PronunciationStudioEngine.allSentences.first { it.id == "om_s1_domain" }
        val res = PronunciationStudioEngine.alignLiveTranscript(
            sentence = s1,
            primarySpokenText = "uh First, because a square root is always non negative, hmm we must lock the domain constraint x >= 2",
            isFinalPass = true
        )
        assertEquals("All words including non-negative and >= 2 must turn green", s1.words.size, res.greenCount)
        assertEquals(0, res.redCount)
        assertEquals(2, res.detectedFillers.size)
        assertTrue(res.isSentenceFinished)
    }

    @Test
    fun alirTerusLookaheadPreventsCascadingRedWhenOneWordSkipped() {
        val s2 = PronunciationStudioEngine.allSentences.first { it.id == "om_s2_law" }
        // User skips "both" ("Next I square sides of the equation...")
        val res = PronunciationStudioEngine.alignLiveTranscript(
            sentence = s2,
            primarySpokenText = "Next I square sides of the equation because squaring is the inverse method to remove a radical",
            strictWordByWord = false,
            isFinalPass = true
        )
        val skippedWord = res.wordStates.first { it.spec.normalizedTarget == "both" }
        val followingWord = res.wordStates.first { it.spec.normalizedTarget == "sides" }
        val lastWord = res.wordStates.last()

        assertEquals(WordMatchStatus.WRONG, skippedWord.status)
        assertEquals("Following word must recover to GREEN", WordMatchStatus.CORRECT, followingWord.status)
        assertEquals("Last word must remain GREEN", WordMatchStatus.CORRECT, lastWord.status)
        assertEquals(1, res.redCount)
    }

    @Test
    fun strictWordByWordModeHoldsCursorOnWrongWordAndAdvancesWhenSkipped() {
        val s4 = PronunciationStudioEngine.allSentences.first { it.id == "om_s4_verify" }
        val hold = PronunciationStudioEngine.alignLiveTranscript(
            sentence = s4,
            primarySpokenText = "Substituting negative two back banana",
            strictWordByWord = true,
            isFinalPass = false
        )
        val revealsIdx = s4.words.indexOfFirst { it.normalizedTarget == "reveals" }
        assertEquals(WordMatchStatus.WRONG, hold.wordStates[revealsIdx].status)
        assertEquals("Cursor should stay on wrong word in Ketat mode", revealsIdx, hold.activeWordIndex)
        assertFalse(hold.isSentenceFinished)

        // When user explicitly skips that word, cursor advances cleanly
        val afterSkip = PronunciationStudioEngine.alignLiveTranscript(
            sentence = s4,
            primarySpokenText = "Substituting negative two back an extraneous",
            strictWordByWord = true,
            skippedIndices = setOf(revealsIdx),
            isFinalPass = false
        )
        assertEquals(WordMatchStatus.CORRECT, afterSkip.wordStates[revealsIdx + 1].status)
        assertEquals(WordMatchStatus.CORRECT, afterSkip.wordStates[revealsIdx + 2].status)
    }

    @Test
    fun lockedGreenWordsSurviveRearmAndMisalignedPreviousWords() {
        val s2 = PronunciationStudioEngine.allSentences.first { it.id == "om_s2_law" }
        val locked = mapOf(
            0 to AlignedWordState(0, s2.words[0], WordMatchStatus.CORRECT, "next", "Tepat"),
            2 to AlignedWordState(2, s2.words[2], WordMatchStatus.CORRECT, "square", "Tepat")
        )
        // Word 1 ("I") was missed ("bad"), word 2 ("square") was already locked green, then user continues "both sides"
        val aligned = PronunciationStudioEngine.alignLiveTranscript(
            sentence = s2,
            primarySpokenText = "next bad square both sides",
            lockedStates = locked,
            isFinalPass = false
        )
        assertEquals(WordMatchStatus.CORRECT, aligned.wordStates[0].status)
        assertEquals(WordMatchStatus.WRONG, aligned.wordStates[1].status)
        assertEquals(WordMatchStatus.CORRECT, aligned.wordStates[2].status)
        assertEquals("Word 3 ('both') must stay aligned after locked word 2", WordMatchStatus.CORRECT, aligned.wordStates[3].status)
        assertEquals("Word 4 ('sides') must stay aligned", WordMatchStatus.CORRECT, aligned.wordStates[4].status)
    }

    @Test
    fun indonesianPhoneticGraderFlagsThVfFinalClustersNBestAndLowConfidenceAsOrange() {
        val theoremSpec = PronunciationStudioEngine.allSentences
            .first { it.id == "om_s9_bayes" }.words.first { it.normalizedTarget == "theorem" }
        val derivativeSpec = PronunciationStudioEngine.allSentences
            .first { it.id == "om_s5_calc" }.words.first { it.normalizedTarget == "derivative" }
        val equalsSpec = PronunciationStudioEngine.allSentences
            .first { it.id == "om_s3_algebra" }.words.first { it.normalizedTarget == "equals" }
        val squaredSpec = PronunciationStudioEngine.allSentences
            .first { it.id == "om_s3_algebra" }.words.first { it.normalizedTarget == "squared" }

        // /th/ -> t
        val thGrade = PronunciationStudioEngine.gradeSingleWord(theoremSpec, "teorem", emptyList(), null)
        assertEquals(WordMatchStatus.CLOSE, thGrade.first)
        assertTrue(thGrade.second.contains("th", ignoreCase = true))

        // /v/ -> f
        val vfGrade = PronunciationStudioEngine.gradeSingleWord(derivativeSpec, "derifative", emptyList(), null)
        assertEquals(WordMatchStatus.CLOSE, vfGrade.first)
        assertTrue(vfGrade.second.contains("/v/", ignoreCase = true))

        // Dropped final -s and -ed
        val sGrade = PronunciationStudioEngine.gradeSingleWord(equalsSpec, "equal", emptyList(), null)
        assertEquals(WordMatchStatus.CLOSE, sGrade.first)
        val edGrade = PronunciationStudioEngine.gradeSingleWord(squaredSpec, "square", emptyList(), null)
        assertEquals(WordMatchStatus.CLOSE, edGrade.first)

        // N-Best #2 match -> ORANGE
        val nBestGrade = PronunciationStudioEngine.gradeSingleWord(
            spec = theoremSpec,
            spokenWord = "totally",
            nBestSets = listOf(setOf("bayes", "theorem")),
            finalConfidence = 0.85f
        )
        assertEquals(WordMatchStatus.CLOSE, nBestGrade.first)

        // Exact text but uncertain ASR confidence (0.55f) on long word -> ORANGE (on final pass)
        val lowConfGrade = PronunciationStudioEngine.gradeSingleWord(
            spec = derivativeSpec,
            spokenWord = "derivative",
            nBestSets = emptyList(),
            finalConfidence = 0.55f
        )
        assertEquals(WordMatchStatus.CLOSE, lowConfGrade.first)

        // Completely wrong word -> RED
        val wrongGrade = PronunciationStudioEngine.gradeSingleWord(theoremSpec, "banana", emptyList(), 0.90f)
        assertEquals(WordMatchStatus.WRONG, wrongGrade.first)
    }

    @Test
    fun evaluationAndDnaMergeTrackTroubleWordsAndGraduateThemAfterMastery() {
        val s9 = PronunciationStudioEngine.allSentences.first { it.id == "om_s9_bayes" }
        // First attempt: user says "teorem" (orange) and skips "variance" (red)
        val firstAlign = PronunciationStudioEngine.alignLiveTranscript(
            sentence = s9,
            primarySpokenText = "Applying Bayes teorem adjusts the posterior probability because combining two sensors significantly reduces total",
            isFinalPass = true
        )
        val firstRes = PronunciationStudioEngine.evaluateSentenceAttempt(s9, firstAlign)
        assertTrue(firstRes.troubleWords.any { it.spec.normalizedTarget == "theorem" })
        assertTrue(firstRes.troubleWords.any { it.spec.normalizedTarget == "variance" })

        val (dna1, _) = PronunciationStudioEngine.mergeAttemptIntoDna(
            current = PronunciationDnaState(),
            sentence = s9,
            alignment = firstAlign,
            result = firstRes,
            nowEpoch = 1000L
        )
        assertTrue(dna1.activeTroubleWords().any { it.word == "theorem" })
        assertTrue(dna1.activeTroubleWords().any { it.word == "variance" })
        assertTrue(dna1.topWeakPhonemes().any { it.first == PhonemeCategory.TH_SOUND })

        // Trouble review track prioritizes sentences containing user's active trouble words
        val reviewList = PronunciationStudioEngine.sentencesForTrack(PronunciationTrack.TROUBLE_REVIEW, dna1)
        assertEquals("om_s9_bayes", reviewList.first().id)

        // Second attempt: user pronounces EVERY word cleanly -> passes and graduates trouble words
        val secondAlign = PronunciationStudioEngine.alignLiveTranscript(
            sentence = s9,
            primarySpokenText = s9.fullText,
            isFinalPass = true
        )
        val secondRes = PronunciationStudioEngine.evaluateSentenceAttempt(s9, secondAlign)
        assertTrue("Clean reading must pass", secondRes.passed)
        assertEquals(100, secondRes.wordAccuracyPercent)

        val (dna2, _) = PronunciationStudioEngine.mergeAttemptIntoDna(
            current = dna1,
            sentence = s9,
            alignment = secondAlign,
            result = secondRes,
            nowEpoch = 2000L
        )
        assertTrue("om_s9_bayes" in dna2.completedSentenceIds)
        assertFalse("Graduated word (masterCount >= missCount) should leave active trouble list", dna2.activeTroubleWords().any { it.word == "theorem" })
        assertFalse(dna2.activeTroubleWords().any { it.word == "variance" })
    }
}
