package com.lockin.app.domain

import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class PronunciationTrack(val key: String, val label: String) {
    ORAL_MATH("ORAL_MATH", "Oral Math"),
    IELTS_P1("IELTS_P1", "IELTS P1"),
    IELTS_P2("IELTS_P2", "IELTS P2"),
    IELTS_P3_INTERVIEW("IELTS_P3_INTERVIEW", "P3 / Interview"),
    TROUBLE_REVIEW("TROUBLE_REVIEW", "Kata Sulitku")
}

enum class PronunciationBandLevel(
    val level: Int,
    val shortLabel: String,
    val cefrLabel: String,
    val bandRange: String,
    val targetBand: Double,
    val subtitleId: String,
    val requiredPassesToPromote: Int
) {
    LEVEL_1(
        level = 1,
        shortLabel = "Lv 1 · B1",
        cefrLabel = "B1",
        bandRange = "Band 5.5",
        targetBand = 5.5,
        subtitleId = "Pondasi kalimat pendek (7-11 kata), konektor dasar & istilah inti.",
        requiredPassesToPromote = 2
    ),
    LEVEL_2(
        level = 2,
        shortLabel = "Lv 2 · B1+",
        cefrLabel = "B1+",
        bandRange = "Band 6.0",
        targetBand = 6.0,
        subtitleId = "Sebab-akibat, kontras, persamaan akar/kuadrat & perluasan Part 1-2.",
        requiredPassesToPromote = 3
    ),
    LEVEL_3(
        level = 3,
        shortLabel = "Lv 3 · B2",
        cefrLabel = "B2",
        bandRange = "Band 6.5-7.0",
        targetBand = 6.75,
        subtitleId = "Struktur akademik, cleft sentence, kalkulus/fisika & Cue Card penuh.",
        requiredPassesToPromote = 3
    ),
    LEVEL_4(
        level = 4,
        shortLabel = "Lv 4 · C1",
        cefrLabel = "C1",
        bandRange = "Band 7.5",
        targetBand = 7.5,
        subtitleId = "Concession-rebuttal, tradeoff engineering, Bayes & interview STAR-E.",
        requiredPassesToPromote = 3
    ),
    LEVEL_5(
        level = 5,
        shortLabel = "Lv 5 · C2",
        cefrLabel = "C1+/C2",
        bandRange = "Band 8.0-8.5",
        targetBand = 8.25,
        subtitleId = "Pertahanan riset lab Waymo/NVIDIA/ASML/MIT: SLAM, Jacobian & ablasi.",
        requiredPassesToPromote = 3
    );

    companion object {
        fun fromInt(lvl: Int): PronunciationBandLevel =
            entries.firstOrNull { it.level == lvl } ?: LEVEL_1

        fun recommendedForIelts(ielts: Double): PronunciationBandLevel = when {
            ielts < 5.75 -> LEVEL_1
            ielts < 6.25 -> LEVEL_2
            ielts < 7.0 -> LEVEL_3
            ielts < 7.75 -> LEVEL_4
            else -> LEVEL_5
        }
    }
}

enum class WordRole { NORMAL, CONNECTOR, VOCAB_KEY, MATH_TERM }

enum class PhonemeCategory(val code: String, val label: String, val quickTip: String) {
    TH_SOUND("TH_SOUND", "Bunyi /th/ (theta & eth)", "Tempelkan ujung lidah ringan di antara gigi atas-bawah, hembuskan udara, jangan jadi 't' atau 'd'."),
    V_F_CONTRAST("V_F_CONTRAST", "Bunyi /v/ vs /f/", "Untuk /v/, sentuh bibir bawah ke gigi atas lalu getarkan pita suara (bukan 'f' atau 'p')."),
    FINAL_CLUSTER("FINAL_CLUSTER", "Akhiran -s / -ed / Konsonan Akhir", "Jangan telan bunyi ujung kata (-s, -ts, -ks, -ed) karena itu menandai jamak/tense di IELTS."),
    WORD_STRESS("WORD_STRESS", "Tekanan Suku Kata Akademik", "Ikuti suku kata KAPITAL pada panduan baca agar intonasi terdengar natural B2/C1."),
    MATH_PHRASING("MATH_PHRASING", "Istilah & Simbol Matematika", "Ucapkan operator & istilah matematika penuh tanpa memotong suku kata tengah."),
    VOWEL_TENSE("VOWEL_TENSE", "Vokal Panjang vs Pendek", "Bedakan bunyi panjang /i:/ (leave, equal) vs pendek /I/ (live, limit)."),
    GENERAL("GENERAL", "Artikulasi Umum", "Buka rahang lebih jelas dan beri jeda mikro antar-klausa.")
}

enum class WordMatchStatus {
    PENDING, // Default: Muted Gray
    ACTIVE,  // Current cursor focus
    CORRECT, // Green + Spring Pop -> advance
    CLOSE,   // Orange/Amber + Soft Pulse -> near-miss (phonetic/ending)
    WRONG    // Red + Micro Shake -> mispronounced or skipped
}

data class PronunciationWordSpec(
    val displayText: String,
    val normalizedTarget: String,
    val acceptedVariants: List<String> = emptyList(),
    val phoneticGuide: String = "",
    val ipa: String = "",
    val role: WordRole = WordRole.NORMAL,
    val meaningId: String = "",
    val indonesianTip: String = "",
    val phonemeCategory: PhonemeCategory = PhonemeCategory.GENERAL
)

data class PronunciationSentence(
    val id: String,
    val track: PronunciationTrack,
    val level: PronunciationBandLevel = PronunciationBandLevel.LEVEL_2,
    val stepTag: String,
    val patternStructure: String,
    val patternExplainId: String,
    val displayFormula: String? = null,
    val cefrLevel: String = level.cefrLabel,
    val isProcedural: Boolean = false,
    val words: List<PronunciationWordSpec>
) {
    val fullText: String get() = words.joinToString(" ") { it.displayText }
    val keyVocabWords: List<PronunciationWordSpec>
        get() = words.filter { it.role != WordRole.NORMAL }.distinctBy { it.normalizedTarget }
    val biasingKeywords: List<String>
        get() = words.filter { it.normalizedTarget.length >= 4 || it.role != WordRole.NORMAL }
            .map { it.normalizedTarget }
            .distinct()
}

data class AlignedWordState(
    val index: Int,
    val spec: PronunciationWordSpec,
    val status: WordMatchStatus,
    val heardWord: String = "",
    val feedbackNote: String = ""
)

data class LiveAlignmentResult(
    val wordStates: List<AlignedWordState>,
    val activeWordIndex: Int,
    val completedCount: Int,
    val greenCount: Int,
    val orangeCount: Int,
    val redCount: Int,
    val maxGreenStreak: Int,
    val detectedFillers: List<String>,
    val spokenTokenCount: Int,
    val isSentenceFinished: Boolean
)

data class PronunciationSentenceResult(
    val sentenceId: String,
    val track: PronunciationTrack,
    val level: PronunciationBandLevel,
    val wordAccuracyPercent: Int,
    val vocabMathScorePercent: Int,
    val flowScorePercent: Int,
    val overallScore: Int,
    val passed: Boolean,
    val promotedToLevel: PronunciationBandLevel? = null,
    val greenCount: Int,
    val orangeCount: Int,
    val redCount: Int,
    val maxGreenStreak: Int,
    val detectedFillers: List<String>,
    val weakPhonemes: List<PhonemeCategory>,
    val troubleWords: List<AlignedWordState>,
    val summaryFeedback: String
)

data class PronunciationBandReport(
    val estimatedBand: Double,
    val pronunciationSubBand: Double,
    val fluencySubBand: Double,
    val lexicalSubBand: Double,
    val currentLevel: PronunciationBandLevel,
    val unlockedLevel: PronunciationBandLevel,
    val passesAtUnlockedLevel: Int,
    val requiredPassesForNext: Int,
    val nextLevel: PronunciationBandLevel?,
    val needsRemedialStepDown: Boolean,
    val statusLine: String
)

@Serializable
data class TroubleWordEntry(
    val word: String,
    val phoneticGuide: String = "",
    val ipa: String = "",
    val meaningId: String = "",
    val tip: String = "",
    val categoryCode: String = "GENERAL",
    val missCount: Int = 1,
    val masterCount: Int = 0,
    val lastSeenEpoch: Long = 0L
)

@Serializable
data class PronunciationDnaState(
    val completedSentenceIds: Set<String> = emptySet(),
    val passedCountByTrack: Map<String, Int> = emptyMap(),
    val phonemeMissCounts: Map<String, Int> = emptyMap(),
    val troubleWords: List<TroubleWordEntry> = emptyList(),
    val totalDrillsCompleted: Int = 0,
    val bestAccuracyPercent: Int = 0,
    // v3.6.0 backwards-compatible level & band tracking fields
    val unlockedLevel: Int = 1,
    val recommendedLevel: Int = 1,
    val passedCountByLevel: Map<Int, Int> = emptyMap(),
    val recentOverallScores: List<Int> = emptyList(),
    val recentAccuracyScores: List<Int> = emptyList(),
    val recentVocabScores: List<Int> = emptyList(),
    val recentFlowScores: List<Int> = emptyList(),
    val recentFillerCounts: List<Int> = emptyList(),
    val estimatedBand: Double = 5.5,
    val lastPassedEpochBySentence: Map<String, Long> = emptyMap()
) {
    fun topWeakPhonemes(limit: Int = 3): List<Pair<PhonemeCategory, Int>> =
        phonemeMissCounts.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .take(limit)
            .mapNotNull { (code, count) ->
                PhonemeCategory.entries.firstOrNull { it.code == code }?.let { it to count }
            }

    fun activeTroubleWords(limit: Int = 12): List<TroubleWordEntry> =
        troubleWords
            .filter { it.missCount > it.masterCount }
            .sortedWith(compareByDescending<TroubleWordEntry> { it.missCount - it.masterCount }.thenByDescending { it.lastSeenEpoch })
            .take(limit)

    fun isReadyForDirectSpeaking(track: PronunciationTrack): Boolean =
        (passedCountByTrack[track.key] ?: 0) >= 2
}

/**
 * Pronunciation Studio 2.0 Engine (Offline, Band-Calibrated, Infinite Procedural Variation).
 *
 * Features:
 * 1) 5 CEFR/IELTS Band Levels (Lv 1 B1 / Band 5.5 -> Lv 5 C2 / Band 8.0-8.5) across all 4 tracks.
 * 2) Curated core bank + seeded procedural pattern-slot generator for virtually unlimited fresh variations.
 * 3) Full-transcript monotonic aligner (immune to locked-prefix desync, stutter jumps, contractions,
 *    negative numbers, algebraic products like "5x", acronyms like "S.I.", and hyphenated compounds).
 * 4) Positional N-Best & 3-tier Indonesian-English phonetic confusion grader.
 * 5) Automatic IELTS Band calibration (5.0 -> 8.5), adaptive level promotion, and anti-farming cooldown.
 */
object PronunciationStudioEngine {

    private val fillerTokens = setOf(
        "uh", "uhh", "uhm", "um", "umm", "hmm", "hmmm", "erm", "er", "ee", "eee", "eh", "ehh"
    )

    private val contractionMap = mapOf(
        "i'd" to "i would",
        "that's" to "that is",
        "it's" to "it is",
        "don't" to "do not",
        "doesn't" to "does not",
        "can't" to "cannot",
        "won't" to "will not",
        "we're" to "we are",
        "they're" to "they are",
        "i'm" to "i am",
        "isn't" to "is not",
        "aren't" to "are not",
        "we've" to "we have",
        "i've" to "i have"
    )

    private val numberCanonical = mapOf(
        "0" to "zero", "1" to "one", "2" to "two", "3" to "three", "4" to "four",
        "5" to "five", "6" to "six", "7" to "seven", "8" to "eight", "9" to "nine",
        "10" to "ten", "11" to "eleven", "12" to "twelve", "14" to "fourteen",
        "15" to "fifteen", "16" to "sixteen", "18" to "eighteen", "20" to "twenty",
        "24" to "twenty four", "25" to "twenty five", "30" to "thirty",
        "35" to "thirty five", "40" to "forty", "45" to "forty five",
        "50" to "fifty", "60" to "sixty", "80" to "eighty", "90" to "ninety", "100" to "hundred"
    )

    private data class VocabMeta(
        val guide: String,
        val ipa: String,
        val role: WordRole,
        val meaningId: String,
        val tip: String,
        val cat: PhonemeCategory,
        val variants: List<String> = emptyList()
    )

    private val vocabDictionary: Map<String, VocabMeta> = mapOf(
        // Math, Physics & Frontier Engineering Terms
        "equation" to VocabMeta("ih-KWAY-zhuhn", "/ɪˈkweɪ.ʒən/", WordRole.MATH_TERM, "persamaan", "Tekan suku kedua 'KWAY', akhir '-zhuhn' halus.", PhonemeCategory.WORD_STRESS),
        "equations" to VocabMeta("ih-KWAY-zhuhnz", "/ɪˈkweɪ.ʒənz/", WordRole.MATH_TERM, "persamaan-persamaan", "Tekan 'KWAY' dan bunyikan akhiran '-z' jelas.", PhonemeCategory.FINAL_CLUSTER),
        "radical" to VocabMeta("RAD-ih-kuhl", "/ˈræd.ɪ.kəl/", WordRole.MATH_TERM, "bentuk akar", "Tekan suku pertama 'RAD', bukan 'ra-di-KAL'.", PhonemeCategory.WORD_STRESS),
        "square" to VocabMeta("skwair", "/skweər/", WordRole.MATH_TERM, "kuadrat / akar kuadrat", "Mulai dengan klaster 'skw-' yang rapat.", PhonemeCategory.MATH_PHRASING),
        "squared" to VocabMeta("skwaird", "/skweərd/", WordRole.MATH_TERM, "pangkat dua (x^2)", "Wajib bunyikan akhiran '-d' agar jelas berbeda dari 'square'.", PhonemeCategory.FINAL_CLUSTER),
        "root" to VocabMeta("root", "/ruːt/", WordRole.MATH_TERM, "akar", "Vokal 'oo' panjang dan akhiran 't' jelas.", PhonemeCategory.VOWEL_TENSE),
        "roots" to VocabMeta("roots", "/ruːts/", WordRole.MATH_TERM, "akar-akar", "Bunyikan klaster akhir '-ts' dengan jelas.", PhonemeCategory.FINAL_CLUSTER),
        "extraneous" to VocabMeta("ik-STRAY-nee-uhs", "/ɪkˈstreɪ.ni.əs/", WordRole.MATH_TERM, "akar palsu / tidak memenuhi", "4 suku kata: ik-STRAY-nee-uhs (tekan STRAY).", PhonemeCategory.WORD_STRESS),
        "constraint" to VocabMeta("kuhn-STRAYNT", "/kənˈstreɪnt/", WordRole.MATH_TERM, "syarat batas", "Akhiri dengan '-nt' jelas, tekan STRAYNT.", PhonemeCategory.FINAL_CLUSTER),
        "constraints" to VocabMeta("kuhn-STRAYNTS", "/kənˈstreɪnts/", WordRole.MATH_TERM, "batasan-batasan", "Jaga klaster akhir '-nts' agar tidak tertelan.", PhonemeCategory.FINAL_CLUSTER),
        "domain" to VocabMeta("doh-MAYN", "/doʊˈmeɪn/", WordRole.MATH_TERM, "daerah asal / domain", "Tekan suku kedua 'MAYN', bukan 'DO-main'.", PhonemeCategory.WORD_STRESS),
        "derivative" to VocabMeta("dih-RIV-uh-tiv", "/dɪˈrɪv.ə.tɪv/", WordRole.MATH_TERM, "turunan", "Dua bunyi /v/ bergetar (bibir bawah di gigi atas), tekan RIV.", PhonemeCategory.V_F_CONTRAST),
        "integral" to VocabMeta("IN-tih-gruhl", "/ˈɪn.tɪ.ɡrəl/", WordRole.MATH_TERM, "integral", "Tekan suku PERTAMA 'IN-tih-gruhl' (bukan in-TE-gral).", PhonemeCategory.WORD_STRESS),
        "quadratic" to VocabMeta("kwod-RAT-ik", "/kwɒdˈræt.ɪk/", WordRole.MATH_TERM, "kuadratik", "Tekan 'RAT', awalan 'kwod-' bukan 'ku-ad-ra-tik'.", PhonemeCategory.WORD_STRESS),
        "discriminant" to VocabMeta("dih-SKRIM-ih-nuhnt", "/dɪˈskrɪm.ɪ.nənt/", WordRole.MATH_TERM, "diskriminan (b^2-4ac)", "Tekan 'SKRIM', jaga akhiran '-nt'.", PhonemeCategory.WORD_STRESS),
        "coefficient" to VocabMeta("koh-ih-FISH-uhnt", "/ˌkoʊ.ɪˈfɪʃ.ənt/", WordRole.MATH_TERM, "koefisien", "Tekan 'FISH' (bunyi 'sy'), akhiran '-nt'.", PhonemeCategory.WORD_STRESS),
        "theorem" to VocabMeta("THEE-uh-ruhm", "/ˈθɪə.rəm/", WordRole.MATH_TERM, "teorema", "Mulai dengan /θ/ (lidah di gigi atas), bukan 'teorem'.", PhonemeCategory.TH_SOUND),
        "inverse" to VocabMeta("IN-vurs", "/ˈɪn.vɜːrs/", WordRole.MATH_TERM, "kebalikan / invers", "Getarkan bunyi /v/ dan akhiran '-rs'.", PhonemeCategory.V_F_CONTRAST),
        "variable" to VocabMeta("VAIR-ee-uh-buhl", "/ˈveə.ri.ə.bəl/", WordRole.MATH_TERM, "variabel", "Awali dengan /v/ bergetar (bukan 'fariabel').", PhonemeCategory.V_F_CONTRAST),
        "variables" to VocabMeta("VAIR-ee-uh-buhlz", "/ˈveə.ri.ə.bəlz/", WordRole.MATH_TERM, "variabel-variabel", "Awali /v/ bergetar dan akhiri '-z'.", PhonemeCategory.V_F_CONTRAST),
        "equals" to VocabMeta("EE-kwuhlz", "/ˈiː.kwəlz/", WordRole.MATH_TERM, "sama dengan (=)", "Vokal 'EE' panjang + akhiran '-z' jelas.", PhonemeCategory.FINAL_CLUSTER, listOf("=")),
        "equal" to VocabMeta("EE-kwuhl", "/ˈiː.kwəl/", WordRole.MATH_TERM, "sama dengan", "Vokal 'EE' panjang di awal.", PhonemeCategory.VOWEL_TENSE, listOf("=")),
        "greater" to VocabMeta("GRAY-ter", "/ˈɡreɪ.tər/", WordRole.MATH_TERM, "lebih besar (>)", "Vokal 'AY' seperti 'great'.", PhonemeCategory.MATH_PHRASING, listOf(">")),
        "negative" to VocabMeta("NEG-uh-tiv", "/ˈneɡ.ə.tɪv/", WordRole.MATH_TERM, "negatif (-)", "Tekan NEG, akhiri dengan /v/ bergetar.", PhonemeCategory.V_F_CONTRAST, listOf("minus", "-")),
        "positive" to VocabMeta("POZ-ih-tiv", "/ˈpɒz.ɪ.tɪv/", WordRole.MATH_TERM, "positif (+)", "Tekan POZ, akhiri dengan /v/ bergetar.", PhonemeCategory.V_F_CONTRAST),
        "non-negative" to VocabMeta("non-NEG-uh-tiv", "/ˌnɒnˈneɡ.ə.tɪv/", WordRole.MATH_TERM, "tak negatif (>= 0)", "Ucapkan penuh 'non-NEG-uh-tiv'.", PhonemeCategory.V_F_CONTRAST, listOf("nonnegative")),
        "substitute" to VocabMeta("SUB-stih-tyoot", "/ˈsʌb.stɪ.tjuːt/", WordRole.MATH_TERM, "substitusikan", "Tekan suku pertama 'SUB'.", PhonemeCategory.WORD_STRESS),
        "substituting" to VocabMeta("SUB-stih-tyoo-ting", "/ˈsʌb.stɪ.tjuː.tɪŋ/", WordRole.MATH_TERM, "mensubstitusikan", "Jaga ritme SUB-stih-tyoo-ting tanpa terputus.", PhonemeCategory.WORD_STRESS),
        "expanding" to VocabMeta("ik-SPAN-ding", "/ɪkˈspæn.dɪŋ/", WordRole.MATH_TERM, "menjabarkan", "Tekan SPAN dengan vokal 'a' terbuka.", PhonemeCategory.WORD_STRESS),
        "factors" to VocabMeta("FAK-terz", "/ˈfæk.tərz/", WordRole.MATH_TERM, "memfaktorkan / faktor", "Mulai /f/ (bukan 'p'), akhiri '-z'.", PhonemeCategory.FINAL_CLUSTER),
        "eigenvalues" to VocabMeta("EYE-guhn-val-yooz", "/ˈaɪ.ɡən.væl.juːz/", WordRole.MATH_TERM, "nilai eigen", "Awali 'EYE' (seperti 'eye'), bukan 'ei-gen', lalu /v/ pada 'val'.", PhonemeCategory.MATH_PHRASING),
        "matrix" to VocabMeta("MAY-triks", "/ˈmeɪ.trɪks/", WordRole.MATH_TERM, "matriks", "Vokal 'MAY' (bukan 'ma-triks'), akhiran '-ks'.", PhonemeCategory.FINAL_CLUSTER),
        "determinant" to VocabMeta("dih-TUR-mih-nuhnt", "/dɪˈtɜːr.mɪ.nənt/", WordRole.MATH_TERM, "determinan", "Tekan TUR di suku kedua, akhiri '-nt'.", PhonemeCategory.WORD_STRESS),
        "orthogonal" to VocabMeta("or-THOG-uh-nuhl", "/ɔːrˈθɒɡ.ə.nəl/", WordRole.MATH_TERM, "ortogonal (tegak lurus)", "Bunyikan /θ/ pada THOG dengan lidah di gigi atas.", PhonemeCategory.TH_SOUND),
        "jacobian" to VocabMeta("juh-KOH-bee-uhn", "/dʒəˈkoʊ.bi.ən/", WordRole.MATH_TERM, "matriks Jacobian", "Tekan KOH, mulai 'juh-' halus.", PhonemeCategory.WORD_STRESS),
        "covariance" to VocabMeta("koh-VAIR-ee-uhns", "/koʊˈveə.ri.əns/", WordRole.MATH_TERM, "kovariansi", "Getarkan /v/ pada VAIR, akhiri '-ns'.", PhonemeCategory.V_F_CONTRAST),
        "variance" to VocabMeta("VAIR-ee-uhns", "/ˈveə.ri.əns/", WordRole.MATH_TERM, "variansi", "Awali /v/ bergetar, akhiri '-ns'.", PhonemeCategory.V_F_CONTRAST),
        "bayes" to VocabMeta("bayz", "/beɪz/", WordRole.MATH_TERM, "Bayes (teorema probabilitas)", "Vokal 'AY' seperti 'day' + akhir '-z'.", PhonemeCategory.FINAL_CLUSTER, listOf("base", "bays")),
        "probability" to VocabMeta("prob-uh-BIL-ih-tee", "/ˌprɒb.əˈbɪl.ə.ti/", WordRole.MATH_TERM, "probabilitas / peluang", "Tekan BIL di tengah, jangan buru-buru.", PhonemeCategory.WORD_STRESS),
        "posterior" to VocabMeta("po-STEER-ee-er", "/pɒˈstɪə.ri.ər/", WordRole.MATH_TERM, "probabilitas posterior", "Tekan STEER dengan jelas.", PhonemeCategory.WORD_STRESS),
        "velocity" to VocabMeta("vuh-LOS-ih-tee", "/vəˈlɒs.ə.ti/", WordRole.MATH_TERM, "kecepatan (vektor)", "Awali /v/ bergetar, tekan LOS.", PhonemeCategory.V_F_CONTRAST),
        "acceleration" to VocabMeta("ak-sel-uh-RAY-shuhn", "/əkˌsel.əˈreɪ.ʃən/", WordRole.MATH_TERM, "percepatan", "Tekan RAY sebelum '-shuhn'.", PhonemeCategory.WORD_STRESS),
        "equilibrium" to VocabMeta("ee-kwih-LIB-ree-uhm", "/ˌiː.kwɪˈlɪb.ri.əm/", WordRole.MATH_TERM, "kesetimbangan", "Tekan LIB di tengah.", PhonemeCategory.WORD_STRESS),
        "momentum" to VocabMeta("moh-MEN-tuhm", "/moʊˈmen.təm/", WordRole.MATH_TERM, "momentum", "Tekan MEN di suku kedua.", PhonemeCategory.WORD_STRESS),
        "conservation" to VocabMeta("kon-ser-VAY-shuhn", "/ˌkɒn.sərˈveɪ.ʃən/", WordRole.MATH_TERM, "hukum kekekalan", "Getarkan /v/ pada VAY sebelum '-shuhn'.", PhonemeCategory.V_F_CONTRAST),
        "trajectory" to VocabMeta("truh-JEK-tuh-ree", "/trəˈdʒek.tər.i/", WordRole.MATH_TERM, "lintasan", "Tekan JEK, jangan terlalu lambat di suku akhir.", PhonemeCategory.WORD_STRESS),
        "autonomous" to VocabMeta("aw-TON-uh-muhs", "/ɔːˈtɒn.ə.məs/", WordRole.MATH_TERM, "otonom", "Tekan TON ('aw-TON-uh-muhs'), bukan 'au-to-no-mus'.", PhonemeCategory.WORD_STRESS),
        "perception" to VocabMeta("per-SEP-shuhn", "/pərˈsep.ʃən/", WordRole.MATH_TERM, "persepsi (robotika/CV)", "Tekan SEP, akhiran '-shuhn'.", PhonemeCategory.WORD_STRESS),
        "calibration" to VocabMeta("kal-ih-BRAY-shuhn", "/ˌkæl.ɪˈbreɪ.ʃən/", WordRole.MATH_TERM, "kalibrasi", "Tekan BRAY sebelum '-shuhn'.", PhonemeCategory.WORD_STRESS),
        "latency" to VocabMeta("LAY-tuhn-see", "/ˈleɪ.tən.si/", WordRole.MATH_TERM, "latensi / jeda komputasi", "Mulai 'LAY', bukan 'la-ten-si'.", PhonemeCategory.WORD_STRESS),
        "algorithm" to VocabMeta("AL-guh-rih-thuhm", "/ˈæl.ɡə.rɪ.ðəm/", WordRole.MATH_TERM, "algoritma", "Tekan AL, bunyikan /ð/ halus di '-thuhm'.", PhonemeCategory.TH_SOUND),
        "algorithms" to VocabMeta("AL-guh-rih-thuhmz", "/ˈæl.ɡə.rɪ.ðəmz/", WordRole.MATH_TERM, "algoritma-algoritma", "Jaga /ð/ lalu tutup dengan '-z'.", PhonemeCategory.TH_SOUND),
        "convergence" to VocabMeta("kuhn-VUR-juhns", "/kənˈvɜːr.dʒəns/", WordRole.MATH_TERM, "konvergensi", "Getarkan /v/ pada VUR, akhiri '-ns'.", PhonemeCategory.V_F_CONTRAST),
        "stochastic" to VocabMeta("stoh-KAS-tik", "/stəˈkæs.tɪk/", WordRole.MATH_TERM, "stokastik / acak berpola", "Tekan KAS, awalan 'stoh-' bukan 'sto-ca-stik'.", PhonemeCategory.WORD_STRESS),
        "nonlinear" to VocabMeta("non-LIN-ee-er", "/ˌnɒnˈlɪn.i.ər/", WordRole.MATH_TERM, "non-linear", "Tekan LIN, 4 suku kata jelas.", PhonemeCategory.WORD_STRESS, listOf("non-linear")),
        "ablation" to VocabMeta("uh-BLAY-shuhn", "/əˈbleɪ.ʃən/", WordRole.MATH_TERM, "uji ablasi (riset ML/robotika)", "Tekan BLAY sebelum '-shuhn'.", PhonemeCategory.WORD_STRESS),
        "kinematics" to VocabMeta("kin-uh-MAT-iks", "/ˌkɪn.əˈmæt.ɪks/", WordRole.MATH_TERM, "kinematika", "Tekan MAT, akhiri '-ks'.", PhonemeCategory.FINAL_CLUSTER),
        "robotics" to VocabMeta("roh-BOT-iks", "/roʊˈbɒt.ɪks/", WordRole.MATH_TERM, "robotika", "Tekan BOT, akhiri klaster '-ks'.", PhonemeCategory.FINAL_CLUSTER),
        "embedded" to VocabMeta("im-BED-id", "/ɪmˈbed.ɪd/", WordRole.MATH_TERM, "tertanam (embedded system)", "Tekan BED, ucapkan '-id' di akhir.", PhonemeCategory.FINAL_CLUSTER),
        "si" to VocabMeta("es-EYE", "/ˌesˈaɪ/", WordRole.MATH_TERM, "satuan internasional (SI)", "Ucapkan dua huruf jelas: 'es-EYE'.", PhonemeCategory.MATH_PHRASING, listOf("s.i.", "s.i")),
        "linear" to VocabMeta("LIN-ee-er", "/ˈlɪn.i.ər/", WordRole.MATH_TERM, "linear", "Tekan suku pertama LIN.", PhonemeCategory.WORD_STRESS),
        "algebra" to VocabMeta("AL-juh-bruh", "/ˈæl.dʒə.brə/", WordRole.MATH_TERM, "aljabar", "Tekan AL, huruf 'g' dibaca 'j'.", PhonemeCategory.WORD_STRESS),
        "function" to VocabMeta("FUNK-shuhn", "/ˈfʌŋk.ʃən/", WordRole.MATH_TERM, "fungsi", "Tekan FUNK, akhiran '-shuhn'.", PhonemeCategory.WORD_STRESS),
        "solution" to VocabMeta("suh-LOO-shuhn", "/səˈluː.ʃən/", WordRole.MATH_TERM, "solusi / penyelesaian", "Tekan LOO dengan vokal panjang.", PhonemeCategory.VOWEL_TENSE),
        "curve" to VocabMeta("kurv", "/kɜːrv/", WordRole.MATH_TERM, "kurva", "Akhiri dengan /v/ bergetar.", PhonemeCategory.V_F_CONTRAST),
        "area" to VocabMeta("AIR-ee-uh", "/ˈeə.ri.ə/", WordRole.MATH_TERM, "luas", "Tekan AIR di awal.", PhonemeCategory.WORD_STRESS),
        "sensor" to VocabMeta("SEN-ser", "/ˈsen.sər/", WordRole.MATH_TERM, "sensor", "Tekan SEN, akhir '-ser' ringan.", PhonemeCategory.WORD_STRESS),
        "sensors" to VocabMeta("SEN-serz", "/ˈsen.sərz/", WordRole.MATH_TERM, "sensor-sensor", "Bunyikan akhiran '-z' dengan jelas.", PhonemeCategory.FINAL_CLUSTER),
        "uncertainty" to VocabMeta("un-SUR-tuhn-tee", "/ʌnˈsɜːr.tən.ti/", WordRole.MATH_TERM, "ketidakpastian", "Tekan SUR di suku kedua.", PhonemeCategory.WORD_STRESS),
        "stability" to VocabMeta("stuh-BIL-ih-tee", "/stəˈbɪl.ə.ti/", WordRole.MATH_TERM, "kestabilan sistem", "Tekan BIL di tengah.", PhonemeCategory.WORD_STRESS),
        "optimization" to VocabMeta("op-tih-my-ZAY-shuhn", "/ˌɒp.tɪ.maɪˈzeɪ.ʃən/", WordRole.MATH_TERM, "optimasi", "Tekan ZAY sebelum '-shuhn'.", PhonemeCategory.WORD_STRESS),
        "precision" to VocabMeta("prih-SIZH-uhn", "/prɪˈsɪʒ.ən/", WordRole.MATH_TERM, "presisi", "Tekan SIZH dengan bunyi 'zh' lembut.", PhonemeCategory.WORD_STRESS),
        "threshold" to VocabMeta("THRESH-ohld", "/ˈθreʃ.hoʊld/", WordRole.MATH_TERM, "ambang batas", "Awali /θ/ (lidah di gigi atas) + akhiri '-ld'.", PhonemeCategory.TH_SOUND),
        "benchmark" to VocabMeta("BENCH-mark", "/ˈbentʃ.mɑːrk/", WordRole.MATH_TERM, "tolok ukur", "Tekan BENCH, jaga akhiran '-k'.", PhonemeCategory.WORD_STRESS),

        // Connectors & Discourse Markers (B1 -> C2)
        "first" to VocabMeta("furst", "/fɜːrst/", WordRole.CONNECTOR, "pertama-tama", "Bunyikan akhiran '-st' jelas, awalan /f/.", PhonemeCategory.FINAL_CLUSTER, listOf("firstly", "1st")),
        "because" to VocabMeta("bih-KUZ", "/bɪˈkɒz/", WordRole.CONNECTOR, "karena", "Tekan suku kedua, akhiri '-z' halus.", PhonemeCategory.FINAL_CLUSTER),
        "therefore" to VocabMeta("THAIR-for", "/ˈðeə.fɔːr/", WordRole.CONNECTOR, "oleh karena itu", "Awali dengan /ð/ bergetar (lidah di gigi atas), bukan 'derefor'.", PhonemeCategory.TH_SOUND),
        "consequently" to VocabMeta("KON-sih-kwuhnt-lee", "/ˈkɒn.sɪ.kwənt.li/", WordRole.CONNECTOR, "akibatnya (Band 7.5+)", "Tekan KON, ucapkan '-kwuhnt-' rapi.", PhonemeCategory.WORD_STRESS),
        "however" to VocabMeta("how-EV-er", "/haʊˈev.ər/", WordRole.CONNECTOR, "namun demikian", "Bunyikan /v/ bergetar di tengah, tekan EV.", PhonemeCategory.V_F_CONTRAST),
        "although" to VocabMeta("awl-THOH", "/ɔːlˈðoʊ/", WordRole.CONNECTOR, "meskipun", "Bunyi /ð/ bergetar di tengah, akhiri 'oh' bulat (jangan bunyikan 'gh').", PhonemeCategory.TH_SOUND),
        "whereas" to VocabMeta("wair-AZ", "/weəˈræz/", WordRole.CONNECTOR, "sedangkan (kontras)", "Tekan AZ dengan akhir '-z' bergetar.", PhonemeCategory.FINAL_CLUSTER),
        "nevertheless" to VocabMeta("nev-er-thuh-LES", "/ˌnev.ər.ðəˈles/", WordRole.CONNECTOR, "meskipun begitu (C1)", "Gabungkan /v/ pada 'nev' + /ð/ pada 'thuh' + tekan LES.", PhonemeCategory.TH_SOUND),
        "furthermore" to VocabMeta("FUR-ther-mor", "/ˌfɜːr.ðərˈmɔːr/", WordRole.CONNECTOR, "lebih jauh lagi", "Bunyikan /f/ di awal dan /ð/ di tengah.", PhonemeCategory.TH_SOUND),
        "primarily" to VocabMeta("pry-MAIR-ih-lee", "/praɪˈmeə.rɪ.li/", WordRole.CONNECTOR, "terutama", "Mulai 'pry-', tekan MAIR.", PhonemeCategory.WORD_STRESS),
        "moreover" to VocabMeta("mor-OH-ver", "/mɔːrˈoʊ.vər/", WordRole.CONNECTOR, "selain itu", "Bunyikan /v/ bergetar di suku akhir.", PhonemeCategory.V_F_CONTRAST),
        "specifically" to VocabMeta("spuh-SIF-ik-lee", "/spəˈsɪf.ɪk.li/", WordRole.CONNECTOR, "secara spesifik", "Tekan SIF, cukup 4 suku kata (spuh-SIF-ik-lee).", PhonemeCategory.WORD_STRESS),
        "initially" to VocabMeta("ih-NISH-uh-lee", "/ɪˈnɪʃ.əl.i/", WordRole.CONNECTOR, "pada awalnya", "Tekan NISH dengan bunyi 'sy'.", PhonemeCategory.WORD_STRESS),
        "ultimately" to VocabMeta("UL-tih-muht-lee", "/ˈʌl.tɪ.mət.li/", WordRole.CONNECTOR, "pada akhirnya", "Tekan UL di suku pertama.", PhonemeCategory.WORD_STRESS),
        "meanwhile" to VocabMeta("MEEN-wyl", "/ˈmiːn.waɪl/", WordRole.CONNECTOR, "sementara itu", "Vokal panjang 'MEEN' di awal.", PhonemeCategory.VOWEL_TENSE),
        "nonetheless" to VocabMeta("nun-thuh-LES", "/ˌnʌn.ðəˈles/", WordRole.CONNECTOR, "meski demikian (C1/C2)", "Bunyikan /ð/ halus pada 'thuh', tekan LES.", PhonemeCategory.TH_SOUND),

        // High-Value B1 -> C2 Academic & IELTS Vocab
        "genuinely" to VocabMeta("JEN-yoo-in-lee", "/ˈdʒen.ju.ɪn.li/", WordRole.VOCAB_KEY, "sungguh-sungguh", "Mulai 'JEN', bukan 'ge-nu-in'.", PhonemeCategory.WORD_STRESS),
        "fascinates" to VocabMeta("FAS-ih-nayts", "/ˈfæs.ɪ.neɪts/", WordRole.VOCAB_KEY, "sangat memukau", "Jaga akhiran '-ts' dan awalan /f/.", PhonemeCategory.FINAL_CLUSTER),
        "outweigh" to VocabMeta("owt-WAY", "/ˌaʊtˈweɪ/", WordRole.VOCAB_KEY, "lebih besar daripada", "Akhiri 'WAY', jangan bunyikan 'gh'.", PhonemeCategory.WORD_STRESS),
        "mitigate" to VocabMeta("MIT-ih-gayt", "/ˈmɪt.ɪ.ɡeɪt/", WordRole.VOCAB_KEY, "meminimalkan / mengurangi", "Tekan MIT, akhiri '-gayt' jelas.", PhonemeCategory.WORD_STRESS),
        "bottleneck" to VocabMeta("BOT-uhl-nek", "/ˈbɒt.əl.nek/", WordRole.VOCAB_KEY, "hambatan utama sistem", "Tekan BOT, akhiri '-k' tegas.", PhonemeCategory.WORD_STRESS),
        "reliable" to VocabMeta("rih-LY-uh-buhl", "/rɪˈlaɪ.ə.bəl/", WordRole.VOCAB_KEY, "andal / terpercaya", "Tekan LY ('lai'), bukan 're-li-a-bel'.", PhonemeCategory.WORD_STRESS),
        "significantly" to VocabMeta("sig-NIF-ih-kuhnt-lee", "/sɪɡˈnɪf.ɪ.kənt.li/", WordRole.VOCAB_KEY, "secara signifikan", "Tekan NIF, jaga bunyi /f/.", PhonemeCategory.WORD_STRESS),
        "perspective" to VocabMeta("per-SPEK-tiv", "/pərˈspek.tɪv/", WordRole.VOCAB_KEY, "sudut pandang", "Tekan SPEK, akhiri /v/ bergetar.", PhonemeCategory.V_F_CONTRAST),
        "contribute" to VocabMeta("kuhn-TRIB-yoot", "/kənˈtrɪb.juːt/", WordRole.VOCAB_KEY, "berkontribusi", "Tekan TRIB di tengah (bukan kon-tri-BYUT).", PhonemeCategory.WORD_STRESS),
        "feasibility" to VocabMeta("fee-zuh-BIL-ih-tee", "/ˌfiː.zəˈbɪl.ə.ti/", WordRole.VOCAB_KEY, "kelayakan teknis", "Mulai vokal panjang 'fee-', tekan BIL.", PhonemeCategory.VOWEL_TENSE),
        "valid" to VocabMeta("VAL-id", "/ˈvæl.ɪd/", WordRole.VOCAB_KEY, "sah / memenuhi", "Awali /v/ bergetar (bukan 'falid').", PhonemeCategory.V_F_CONTRAST),
        "verify" to VocabMeta("VAIR-ih-fy", "/ˈver.ɪ.faɪ/", WordRole.VOCAB_KEY, "memverifikasi", "Awali /v/ bergetar, akhiri 'fy'.", PhonemeCategory.V_F_CONTRAST),
        "yields" to VocabMeta("yeeldz", "/jiːldz/", WordRole.VOCAB_KEY, "menghasilkan", "Vokal panjang 'ee' + klaster akhir '-ldz'.", PhonemeCategory.FINAL_CLUSTER),
        "rigorous" to VocabMeta("RIG-er-uhs", "/ˈrɪɡ.ər.əs/", WordRole.VOCAB_KEY, "ketat / teliti secara ilmiah", "Tekan RIG di awal, bukan 'ri-go-rus'.", PhonemeCategory.WORD_STRESS),
        "guarantee" to VocabMeta("gar-uhn-TEE", "/ˌɡær.ənˈtiː/", WordRole.VOCAB_KEY, "menjamin", "Tekan TEE panjang di akhir.", PhonemeCategory.VOWEL_TENSE),
        "systematically" to VocabMeta("sis-tuh-MAT-ik-lee", "/ˌsɪs.təˈmæt.ɪk.li/", WordRole.VOCAB_KEY, "secara sistematis", "Tekan MAT di tengah.", PhonemeCategory.WORD_STRESS),
        "laboratory" to VocabMeta("LAB-ruh-tor-ee", "/ˈlæb.rə.tɔːr.i/", WordRole.VOCAB_KEY, "laboratorium", "Tekan LAB di awal (US: LAB-ruh-tor-ee).", PhonemeCategory.WORD_STRESS),
        "empirical" to VocabMeta("im-PEER-ih-kuhl", "/ɪmˈpɪə.rɪ.kəl/", WordRole.VOCAB_KEY, "empiris (berbasis eksperimen)", "Tekan PEER di suku kedua.", PhonemeCategory.WORD_STRESS),
        "reproducible" to VocabMeta("ree-pruh-DOO-sih-buhl", "/ˌriː.prəˈdjuː.sə.bəl/", WordRole.VOCAB_KEY, "dapat direplikasi ulang", "Tekan DOO dengan vokal panjang.", PhonemeCategory.WORD_STRESS),
        "deterministic" to VocabMeta("dih-tur-mih-NIS-tik", "/dɪˌtɜːr.mɪˈnɪs.tɪk/", WordRole.VOCAB_KEY, "deterministik / pasti", "Tekan NIS, akhiri '-k' tegas.", PhonemeCategory.WORD_STRESS),
        "scalable" to VocabMeta("SKAY-luh-buhl", "/ˈskeɪ.lə.bəl/", WordRole.VOCAB_KEY, "dapat diskalakan", "Awali SKAY (seperti 'scale').", PhonemeCategory.WORD_STRESS),
        "hypothesis" to VocabMeta("hy-POTH-uh-sis", "/haɪˈpɒθ.ə.sɪs/", WordRole.VOCAB_KEY, "hipotesis", "Tekan POTH dengan bunyi /θ/ di lidah.", PhonemeCategory.TH_SOUND),
        "methodology" to VocabMeta("meth-uh-DOL-uh-jee", "/ˌmeθ.əˈdɒl.ə.dʒi/", WordRole.VOCAB_KEY, "metodologi", "Awali /θ/ di 'meth', tekan DOL.", PhonemeCategory.TH_SOUND),
        "architecture" to VocabMeta("AR-kih-tek-cher", "/ˈɑːr.kɪ.tek.tʃər/", WordRole.VOCAB_KEY, "arsitektur sistem", "Tekan AR, 'ch' dibaca /k/ pada 'kih'.", PhonemeCategory.WORD_STRESS),
        "deployment" to VocabMeta("dih-PLOY-muhnt", "/dɪˈplɔɪ.mənt/", WordRole.VOCAB_KEY, "penerapan lapangan", "Tekan PLOY, akhiri '-nt'.", PhonemeCategory.FINAL_CLUSTER),
        "fundamental" to VocabMeta("fun-duh-MEN-tuhl", "/ˌfʌn.dəˈmen.təl/", WordRole.VOCAB_KEY, "mendasar", "Tekan MEN di suku ketiga.", PhonemeCategory.WORD_STRESS),
        "consistent" to VocabMeta("kuhn-SIS-tuhnt", "/kənˈsɪs.tənt/", WordRole.VOCAB_KEY, "konsisten", "Tekan SIS, akhiri '-nt'.", PhonemeCategory.FINAL_CLUSTER),
        "essential" to VocabMeta("ih-SEN-shuhl", "/ɪˈsen.ʃəl/", WordRole.VOCAB_KEY, "sangat penting", "Tekan SEN, akhir '-shuhl'.", PhonemeCategory.WORD_STRESS),
        "concentration" to VocabMeta("kon-suhn-TRAY-shuhn", "/ˌkɒn.sənˈtreɪ.ʃən/", WordRole.VOCAB_KEY, "konsentrasi", "Tekan TRAY sebelum '-shuhn'.", PhonemeCategory.WORD_STRESS),
        "intuition" to VocabMeta("in-too-ISH-uhn", "/ˌɪn.tuːˈɪʃ.ən/", WordRole.VOCAB_KEY, "intuisi", "Tekan ISH sebelum '-uhn'.", PhonemeCategory.WORD_STRESS),
        "mathematics" to VocabMeta("math-uh-MAT-iks", "/ˌmæθ.əˈmæt.ɪks/", WordRole.VOCAB_KEY, "matematika", "Bunyikan /θ/ pada 'math', tekan MAT, akhiri '-ks'.", PhonemeCategory.TH_SOUND),
        "foundations" to VocabMeta("fown-DAY-shuhnz", "/faʊnˈdeɪ.ʃənz/", WordRole.VOCAB_KEY, "fondasi / dasar kuat", "Tekan DAY dan akhiri '-z'.", PhonemeCategory.FINAL_CLUSTER),
        "efficiency" to VocabMeta("ih-FISH-uhn-see", "/ɪˈfɪʃ.ən.si/", WordRole.VOCAB_KEY, "efisiensi", "Tekan FISH (bunyi 'sy').", PhonemeCategory.WORD_STRESS),
        "beneath" to VocabMeta("bih-NEETH", "/bɪˈniːθ/", WordRole.VOCAB_KEY, "di bawah", "Vokal panjang EE + hembusan /θ/ di ujung.", PhonemeCategory.TH_SOUND),
        "three" to VocabMeta("three", "/θriː/", WordRole.MATH_TERM, "tiga (3)", "Awali /θ/ (lidah di gigi atas) + r, jangan jadi 'tree'.", PhonemeCategory.TH_SOUND, listOf("3")),
        "both" to VocabMeta("bohth", "/boʊθ/", WordRole.VOCAB_KEY, "keduanya", "Akhiri dengan hembusan /θ/ di gigi atas, jangan jadi 'boat'.", PhonemeCategory.TH_SOUND),
        "through" to VocabMeta("throo", "/θruː/", WordRole.VOCAB_KEY, "melalui", "Mulai /θ/ + r, akhiri 'oo' panjang.", PhonemeCategory.TH_SOUND),
        "method" to VocabMeta("METH-uhd", "/ˈmeθ.əd/", WordRole.VOCAB_KEY, "metode", "Bunyikan /θ/ di tengah, akhiri '-d'.", PhonemeCategory.TH_SOUND),
        "long-term" to VocabMeta("long-TURM", "/ˌlɒŋˈtɜːrm/", WordRole.VOCAB_KEY, "jangka panjang", "Tekan TURM dengan jelas.", PhonemeCategory.WORD_STRESS, listOf("longterm")),
        "real-time" to VocabMeta("REEL-tym", "/ˌrɪəlˈtaɪm/", WordRole.MATH_TERM, "waktu nyata (real-time)", "Vokal panjang REEL + akhiran '-m' tertutup.", PhonemeCategory.VOWEL_TENSE, listOf("realtime")),
        "hands-on" to VocabMeta("handz-ON", "/ˌhændzˈɒn/", WordRole.VOCAB_KEY, "praktik langsung", "Bunyikan '-dz' di tengah sebelum 'ON'.", PhonemeCategory.FINAL_CLUSTER, listOf("handson")),
        "two" to VocabMeta("too", "/tuː/", WordRole.MATH_TERM, "dua (2)", "Vokal panjang 'oo'.", PhonemeCategory.MATH_PHRASING, listOf("2", "to", "too")),
        "four" to VocabMeta("for", "/fɔːr/", WordRole.MATH_TERM, "empat (4)", "Bunyikan /f/ jelas.", PhonemeCategory.MATH_PHRASING, listOf("4", "for")),
        "five" to VocabMeta("fyv", "/faɪv/", WordRole.MATH_TERM, "lima (5)", "Mulai /f/, akhiri /v/ bergetar.", PhonemeCategory.V_F_CONTRAST, listOf("5")),
        "seven" to VocabMeta("SEV-uhn", "/ˈsev.ən/", WordRole.MATH_TERM, "tujuh (7)", "Bunyikan /v/ bergetar di tengah.", PhonemeCategory.V_F_CONTRAST, listOf("7")),
        "twelve" to VocabMeta("twelv", "/twelv/", WordRole.MATH_TERM, "dua belas (12)", "Akhiri klaster '-lv' dengan /v/ bergetar.", PhonemeCategory.V_F_CONTRAST, listOf("12")),
        "fourteen" to VocabMeta("for-TEEN", "/ˌfɔːrˈtiːn/", WordRole.MATH_TERM, "empat belas (14)", "Tekan TEEN dengan vokal panjang.", PhonemeCategory.VOWEL_TENSE, listOf("14")),
        "eighteen" to VocabMeta("ay-TEEN", "/ˌeɪˈtiːn/", WordRole.MATH_TERM, "delapan belas (18)", "Tekan TEEN dengan vokal panjang.", PhonemeCategory.VOWEL_TENSE, listOf("18")),
        "zero" to VocabMeta("ZEER-oh", "/ˈzɪə.roʊ/", WordRole.MATH_TERM, "nol (0)", "Awali /z/ bergetar.", PhonemeCategory.MATH_PHRASING, listOf("0")),
        "thirty" to VocabMeta("THUR-tee", "/ˈθɜːr.ti/", WordRole.MATH_TERM, "tiga puluh (30)", "Awali /θ/ (lidah di gigi atas), bukan 'tirty'.", PhonemeCategory.TH_SOUND, listOf("30")),
        "percent" to VocabMeta("per-SENT", "/pərˈsent/", WordRole.MATH_TERM, "persen (%)", "Tekan SENT, akhiri '-nt'.", PhonemeCategory.FINAL_CLUSTER, listOf("%")),
        "enjoy" to VocabMeta("in-JOY", "/ɪnˈdʒɔɪ/", WordRole.VOCAB_KEY, "menikmati", "Tekan JOY dengan vokal bulat.", PhonemeCategory.WORD_STRESS),
        "focused" to VocabMeta("FOH-kuhst", "/ˈfoʊ.kəst/", WordRole.VOCAB_KEY, "fokus", "Bunyikan akhiran '-st' tegas (bukan 'fokus' saja).", PhonemeCategory.FINAL_CLUSTER),
        "prefer" to VocabMeta("prih-FUR", "/prɪˈfɜːr/", WordRole.VOCAB_KEY, "lebih memilih", "Tekan FUR dengan /f/ jelas.", PhonemeCategory.V_F_CONTRAST),
        "noticed" to VocabMeta("NOH-tist", "/ˈnoʊ.tɪst/", WordRole.VOCAB_KEY, "menyadari", "Akhiri dengan '-st' jelas (Past Tense).", PhonemeCategory.FINAL_CLUSTER),
        "project" to VocabMeta("PROJ-ekt", "/ˈprɒdʒ.ekt/", WordRole.VOCAB_KEY, "proyek", "Tekan PROJ (kata benda), akhiri '-kt'.", PhonemeCategory.FINAL_CLUSTER),
        "navigation" to VocabMeta("nav-ih-GAY-shuhn", "/ˌnæv.ɪˈɡeɪ.ʃən/", WordRole.MATH_TERM, "navigasi", "Getarkan /v/ di awal, tekan GAY.", PhonemeCategory.V_F_CONTRAST),
        "research" to VocabMeta("REE-surch", "/ˈriː.sɜːrtʃ/", WordRole.VOCAB_KEY, "riset / penelitian", "Vokal panjang REE, akhir '-ch' jelas.", PhonemeCategory.WORD_STRESS)
    )

    private fun buildSentence(
        id: String,
        track: PronunciationTrack,
        level: PronunciationBandLevel,
        stepTag: String,
        patternStructure: String,
        patternExplainId: String,
        text: String,
        displayFormula: String? = null,
        isProcedural: Boolean = false
    ): PronunciationSentence {
        val rawTokens = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val specs = rawTokens.map { raw ->
            val norm = normalizeWord(raw)
            val meta = vocabDictionary[norm]
            val autoCat = meta?.cat ?: inferPhonemeCategory(norm)
            val autoTip = meta?.tip?.ifBlank { autoCat.quickTip } ?: autoCat.quickTip
            val numVariant = numberCanonical.entries.firstOrNull { it.value == norm }?.key
            val hyphenJoined = if (norm.contains("-")) norm.replace("-", "") else null
            val variants = buildList {
                if (meta != null) addAll(meta.variants)
                if (numVariant != null) add(numVariant)
                if (hyphenJoined != null) add(hyphenJoined)
            }.distinct()
            PronunciationWordSpec(
                displayText = raw,
                normalizedTarget = norm,
                acceptedVariants = variants,
                phoneticGuide = meta?.guide ?: buildFallbackPhoneticGuide(norm),
                ipa = meta?.ipa.orEmpty(),
                role = meta?.role ?: WordRole.NORMAL,
                meaningId = meta?.meaningId.orEmpty(),
                indonesianTip = autoTip,
                phonemeCategory = autoCat
            )
        }
        return PronunciationSentence(
            id = id,
            track = track,
            level = level,
            stepTag = stepTag,
            patternStructure = patternStructure,
            patternExplainId = patternExplainId,
            displayFormula = displayFormula,
            cefrLevel = level.cefrLabel,
            isProcedural = isProcedural,
            words = specs
        )
    }

    // ==================== CURATED MULTI-LEVEL CORE BANK (ALL 5 LEVELS x 4 TRACKS) ====================
    val allSentences: List<PronunciationSentence> = listOf(
        // ---------- ORAL MATH & PHYSICS: LEVEL 1 (B1 · Band 5.5) ----------
        buildSentence(
            id = "om_l1_domain_basic",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_1,
            stepTag = "Lv 1 · Step 1: Syarat Dasar",
            patternStructure = "[First] + [Simple Rule] + [Basic Bound]",
            patternExplainId = "Kalimat pendek B1 untuk membiasakan lidah membuka jawaban matematika tanpa ragu.",
            displayFormula = "sqrt(x) >= 0  =>  x >= 0",
            text = "First, a square root is always positive or zero, so x must be valid."
        ),
        buildSentence(
            id = "om_l1_solve_linear",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_1,
            stepTag = "Lv 1 · Step 2: Persamaan Linear",
            patternStructure = "[Next] + [Move Term] + [Therefore + Value]",
            patternExplainId = "Latih urutan aljabar dasar dengan pengucapan jelas pada 'equation', 'both', dan 'therefore'.",
            displayFormula = "2x + 4 = 12  =>  x = 4",
            text = "Next, we divide both sides of the equation by two; therefore, x equals four."
        ),
        buildSentence(
            id = "om_l1_check_answer",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_1,
            stepTag = "Lv 1 · Step 3: Uji Jawaban",
            patternStructure = "[Finally] + [Verify Value] + [Valid Solution]",
            patternExplainId = "Biasakan menutup jawaban lisan dengan verifikasi singkat memakai 'verify' (/v/ jelas).",
            displayFormula = "Check x = 5  (Valid)",
            text = "Finally, I substitute five back to verify that our final solution is valid."
        ),

        // ---------- ORAL MATH & PHYSICS: LEVEL 2 (B1+ · Band 6.0) ----------
        buildSentence(
            id = "om_s1_domain",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_2,
            stepTag = "Lv 2 · Step 1: Framing & Domain",
            patternStructure = "[First] + [First-Principle Rule] + [Domain Constraint]",
            patternExplainId = "Pola wajib pembuka Oral Math: sebut syarat batas sebelum menghitung agar pewawancara melihat ketelitianmu.",
            displayFormula = "sqrt(x + 18) = x - 2  =>  x >= 2",
            text = "First, because a square root is always non-negative, we must lock the domain constraint x greater than or equal to two."
        ),
        buildSentence(
            id = "om_s2_law",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_2,
            stepTag = "Lv 2 · Step 2: Memilih Metode",
            patternStructure = "[Next] + [Action Verb] + [Because + Inverse Principle]",
            patternExplainId = "Jelaskan MENGAPA kamu memilih metode tersebut menggunakan 'because' (first-principles).",
            displayFormula = "(sqrt(x + 18))^2 = (x - 2)^2",
            text = "Next, I square both sides of the equation because squaring is the inverse method to remove a radical."
        ),
        buildSentence(
            id = "om_s3_algebra",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_2,
            stepTag = "Lv 2 · Step 3: Eksekusi Aljabar",
            patternStructure = "[Expanding...] + [yields + Quadratic] + [which factors into]",
            patternExplainId = "Gunakan kata kerja akademik 'expanding', 'yields', dan 'factors' supaya hitunganmu mengalir mulus.",
            displayFormula = "x^2 - 5x - 14 = (x - 7)(x + 2) = 0",
            text = "Expanding the right side yields x squared minus five x minus fourteen equals zero, which factors into two candidate roots."
        ),
        buildSentence(
            id = "om_s4_verify",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_2,
            stepTag = "Lv 2 · Step 4: Uji Akar Palsu",
            patternStructure = "[Substituting back] + [Reject Extraneous] + [Therefore + Final]",
            patternExplainId = "Tutup setiap soal matematika dengan uji balik dan kata 'therefore' agar terdengar tegas.",
            displayFormula = "x = -2 (extraneous),  x = 7 (valid)",
            text = "Substituting negative two back reveals an extraneous root; therefore, the only valid solution is seven."
        ),

        // ---------- ORAL MATH & PHYSICS: LEVEL 3 (B2 · Band 6.5-7.0) ----------
        buildSentence(
            id = "om_s5_calc",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_3,
            stepTag = "Lv 3 · Kalkulus: Turunan & Optimasi",
            patternStructure = "[To find...] + [Take Derivative] + [Verify Equals Zero]",
            patternExplainId = "Pola standar menjelaskan soal turunan/maksimum-minimum di tes lisan universitas luar negeri.",
            displayFormula = "f'(x) = 0  =>  critical point",
            text = "To find the local minimum, I compute the first derivative with respect to x and verify where it equals zero."
        ),
        buildSentence(
            id = "om_s6_discriminant",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_3,
            stepTag = "Lv 3 · Aljabar: Diskriminan Kuadrat",
            patternStructure = "[By checking] + [Discriminant Rule] + [Conclusion]",
            patternExplainId = "Latih pengucapan 3 kata berat sekaligus: 'quadratic', 'discriminant', dan 'coefficient'.",
            displayFormula = "D = b^2 - 4ac > 0",
            text = "By checking the discriminant of this quadratic equation, each coefficient confirms there are two distinct real roots."
        ),
        buildSentence(
            id = "om_s10_integral",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_3,
            stepTag = "Lv 3 · Kalkulus: Integral Tentu",
            patternStructure = "[Evaluating] + [Definite Integral] + [Yields Exact Area]",
            patternExplainId = "Latih tekanan suku kata pertama pada 'IN-tih-gruhl', akhiran '-ldz' pada 'yields', dan /θ/ pada 'beneath'.",
            displayFormula = "Integral_0^3 f(x) dx",
            text = "Evaluating the definite integral from zero to three yields the exact positive area beneath the curve."
        ),

        // ---------- ORAL MATH & PHYSICS: LEVEL 4 (C1 · Band 7.5) ----------
        buildSentence(
            id = "om_s7_linalg",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_4,
            stepTag = "Lv 4 · Aljabar Linear: Eigenvalues",
            patternStructure = "[For any Matrix] + [Theorem Property] + [Sanity Check]",
            patternExplainId = "Pola menjelaskan sifat matriks untuk interview jurusan Robotics / Perception / CS.",
            displayFormula = "tr(A) = lambda_1 + lambda_2",
            text = "For any square matrix, the sum of its eigenvalues equals the trace, which provides a reliable sanity check."
        ),
        buildSentence(
            id = "om_s8_physics",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_4,
            stepTag = "Lv 4 · Fisika: Kekekalan & SI",
            patternStructure = "[Before substituting] + [SI Units] + [Consequently + Conservation]",
            patternExplainId = "Tunjukkan kebiasaan insinyur: kunci satuan SI dan hukum kekekalan sebelum substitusi angka.",
            displayFormula = "p_initial = p_final  (kg*m/s)",
            text = "Before substituting numbers, I convert every variable into SI units; consequently, conservation of momentum yields the final velocity."
        ),
        buildSentence(
            id = "om_s9_bayes",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_4,
            stepTag = "Lv 4 · Probabilitas: Bayes & Sensor",
            patternStructure = "[Applying Bayes Theorem] + [Because] + [Variance Reduction]",
            patternExplainId = "Latih pengucapan 'theorem', 'posterior', 'probability', dan 'variance' dengan ritme tenang.",
            displayFormula = "P(R|+) = TP / (TP + FP)",
            text = "Applying Bayes theorem adjusts the posterior probability because combining two sensors significantly reduces total variance."
        ),

        // ---------- ORAL MATH & PHYSICS: LEVEL 5 (C1+/C2 · Band 8.0-8.5) ----------
        buildSentence(
            id = "om_l5_jacobian",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_5,
            stepTag = "Lv 5 · Research: Linearisasi Jacobian",
            patternStructure = "[Although Nonlinear] + [Jacobian Linearization] + [Guarantees Convergence]",
            patternExplainId = "Level pertahanan riset lab robotika: gabungkan 'nonlinear', 'Jacobian', 'covariance', dan 'convergence'.",
            displayFormula = "J_f(x) = d f / d x,  P' = J P J^T + Q",
            text = "Although the kinematics equation is nonlinear, computing its analytical Jacobian propagates sensor covariance accurately and guarantees local convergence."
        ),
        buildSentence(
            id = "om_l5_orthogonal",
            track = PronunciationTrack.ORAL_MATH,
            level = PronunciationBandLevel.LEVEL_5,
            stepTag = "Lv 5 · Research: Stabilitas Numerik",
            patternStructure = "[Whereas Direct Inversion] + [Orthogonal Factorization] + [Preserves Precision]",
            patternExplainId = "Gaya presentasi paper MIT/ETH: bandingkan dua metode numerik dengan alasan kestabilan yang tajam.",
            displayFormula = "Q^T Q = I,  det(Q) = +/- 1",
            text = "Whereas direct matrix inversion amplifies stochastic noise, orthogonal factorization preserves numerical precision and stabilizes real-time trajectory optimization."
        ),

        // ---------- IELTS SPEAKING PART 1: LEVEL 1 -> LEVEL 5 ----------
        buildSentence(
            id = "p1_l1_morning",
            track = PronunciationTrack.IELTS_P1,
            level = PronunciationBandLevel.LEVEL_1,
            stepTag = "Lv 1 · Part 1: Jawaban Langsung",
            patternStructure = "[Direct Answer] + [Simple Reason]",
            patternExplainId = "Latihan fondasi B1: jawab lugas dengan pengucapan jelas pada 'enjoy', 'mathematics', dan 'focused'.",
            text = "I really enjoy studying mathematics in the morning because my mind stays focused."
        ),
        buildSentence(
            id = "p1_l1_place",
            track = PronunciationTrack.IELTS_P1,
            level = PronunciationBandLevel.LEVEL_1,
            stepTag = "Lv 1 · Part 1: Kebiasaan Belajar",
            patternStructure = "[Preference] + [Because + Result]",
            patternExplainId = "Latih konsistensi bunyi /v/ dan akhiran '-s' pada kalimat sehari-hari Part 1.",
            text = "I prefer a quiet library because steady habits improve my daily concentration."
        ),
        buildSentence(
            id = "p1_s1_direct",
            track = PronunciationTrack.IELTS_P1,
            level = PronunciationBandLevel.LEVEL_2,
            stepTag = "Lv 2 · Part 1: Pembuka Alami",
            patternStructure = "[Adverb Opener] + [Direct Stance] + [Specific Habit]",
            patternExplainId = "Buka dengan 'genuinely' dan akhiri 'focused' (-st jelas) agar langsung naik ke Band 6.0-6.5.",
            text = "Actually, I genuinely enjoy studying mathematics in the morning when my mind feels fresh and focused."
        ),
        buildSentence(
            id = "p1_s2_reason",
            track = PronunciationTrack.IELTS_P1,
            level = PronunciationBandLevel.LEVEL_2,
            stepTag = "Lv 2 · Part 1: Alasan Spesifik",
            patternStructure = "[Primarily because] + [Mechanism] + [Rather than]",
            patternExplainId = "Sambungkan alasan dengan 'primarily because' lalu kontras 'rather than' untuk kalimat majemuk.",
            text = "That is primarily because solving equations builds logical intuition rather than forcing me to memorize formulas."
        ),
        buildSentence(
            id = "p1_s3_example",
            track = PronunciationTrack.IELTS_P1,
            level = PronunciationBandLevel.LEVEL_3,
            stepTag = "Lv 3 · Part 1: Contoh Konkret",
            patternStructure = "[Specifically] + [Recent Action] + [Outcome]",
            patternExplainId = "Beri 1 bukti nyata singkat supaya jawaban Part 1 tidak klise dan langsung terasa Band 7.",
            text = "Specifically, last week I wrote a small script to verify how a sensor filter responds to noise."
        ),
        buildSentence(
            id = "p1_s4_contrast",
            track = PronunciationTrack.IELTS_P1,
            level = PronunciationBandLevel.LEVEL_3,
            stepTag = "Lv 3 · Part 1: Kontras Dulu vs Kini",
            patternStructure = "[Although + Past] + [Nowadays + Present]",
            patternExplainId = "Menggabungkan Past & Present dalam 1 kalimat dengan 'although' langsung mengangkat Grammar IELTS.",
            text = "Although I initially struggled with speaking fluently, nowadays I practice consistent academic patterns every single day."
        ),
        buildSentence(
            id = "p1_s5_tech",
            track = PronunciationTrack.IELTS_P1,
            level = PronunciationBandLevel.LEVEL_4,
            stepTag = "Lv 4 · Part 1: Teknologi & Disiplin",
            patternStructure = "[Balance Claim] + [However + Discipline]",
            patternExplainId = "Latih pengucapan 'research', 'however', 'essential', dan 'mitigate' (kosakata C1).",
            text = "Digital tools are essential for technical research; however, consistent habits are fundamental to mitigate social media distractions."
        ),
        buildSentence(
            id = "p1_s6_study",
            track = PronunciationTrack.IELTS_P1,
            level = PronunciationBandLevel.LEVEL_4,
            stepTag = "Lv 4 · Part 1: Kontras Tajam",
            patternStructure = "[Preference] + [Whereas + Contrast]",
            patternExplainId = "Gunakan 'whereas' dengan akhiran '-z' jelas untuk membandingkan dua situasi secara natural.",
            text = "I prefer working in a quiet laboratory, whereas noisy environments disrupt my concentration during rigorous mathematical proofs."
        ),
        buildSentence(
            id = "p1_l5_habit",
            track = PronunciationTrack.IELTS_P1,
            level = PronunciationBandLevel.LEVEL_5,
            stepTag = "Lv 5 · Part 1: Refleksi Band 8+",
            patternStructure = "[From a practical perspective] + [Habit] + [Consequently + Yield]",
            patternExplainId = "Jawaban Part 1 singkat namun padat presisi: diksi C2 tanpa terkesan menghafal kamus.",
            text = "From a practical perspective, scheduling deliberate problem-solving blocks eliminates decision fatigue; consequently, my long-term efficiency remains remarkably consistent."
        ),

        // ---------- IELTS SPEAKING PART 2 CUE CARD: LEVEL 1 -> LEVEL 5 ----------
        buildSentence(
            id = "p2_l1_hook",
            track = PronunciationTrack.IELTS_P2,
            level = PronunciationBandLevel.LEVEL_1,
            stepTag = "Lv 1 · Part 2: Hook Sederhana",
            patternStructure = "[I would like to talk about] + [Object] + [Reason]",
            patternExplainId = "Pembuka Cue Card level B1: fokus kelancaran dan kejelasan kata 'project', 'robotics', dan 'enjoy'.",
            text = "I would like to talk about a small robotics project that I genuinely enjoy building."
        ),
        buildSentence(
            id = "p2_s1_object",
            track = PronunciationTrack.IELTS_P2,
            level = PronunciationBandLevel.LEVEL_2,
            stepTag = "Lv 2 · Part 2: Hook Objek Spesifik",
            patternStructure = "[I would like to talk about] + [Concrete Object] + [Which models]",
            patternExplainId = "Pembuka 10 detik pertama Cue Card: langsung sebut objek spesifik tanpa berputar-putar.",
            text = "I would like to talk about a lightweight trajectory simulator I built, which models an autonomous drone in real-time."
        ),
        buildSentence(
            id = "p2_s2_origin",
            track = PronunciationTrack.IELTS_P2,
            level = PronunciationBandLevel.LEVEL_2,
            stepTag = "Lv 2 · Part 2: Awal Mula (Past)",
            patternStructure = "[Initially] + [Time Anchor] + [Past Trigger]",
            patternExplainId = "Gunakan Past Tense konsisten ('noticed') + penanda waktu untuk menceritakan awal mula.",
            text = "Initially, I started working on this project a year ago when I noticed how sensor drift affects navigation."
        ),
        buildSentence(
            id = "p2_s3_why1",
            track = PronunciationTrack.IELTS_P2,
            level = PronunciationBandLevel.LEVEL_3,
            stepTag = "Lv 3 · Part 2: Alasan Cleft Sentence",
            patternStructure = "[What fascinates me most is] + [Core Reason]",
            patternExplainId = "Struktur 'What fascinates me most is...' (cleft sentence) adalah ciri khas pembicara Band 7.5.",
            text = "What fascinates me most is how abstract linear algebra suddenly turns into reliable physical motion on screen."
        ),
        buildSentence(
            id = "p2_s4_why2",
            track = PronunciationTrack.IELTS_P2,
            level = PronunciationBandLevel.LEVEL_3,
            stepTag = "Lv 3 · Part 2: Alasan Kedua + Bukti",
            patternStructure = "[Moreover] + [Second Angle] + [Skill Gained]",
            patternExplainId = "Punya 2 sudut alasan membuatmu mudah bicara 2 menit penuh di Part 2 tanpa kehabisan ide.",
            text = "Moreover, debugging the calibration equations taught me to test every hypothesis systematically through reliable metrics."
        ),
        buildSentence(
            id = "p2_s5_impact",
            track = PronunciationTrack.IELTS_P2,
            level = PronunciationBandLevel.LEVEL_4,
            stepTag = "Lv 4 · Part 2: Dampak & Visi",
            patternStructure = "[Ultimately] + [Present Impact] + [Future Goal]",
            patternExplainId = "Penutup reflektif menyatukan Past -> Present -> Future dalam satu pidato utuh.",
            text = "Ultimately, this project shaped my academic direction, and I hope to contribute to perception robotics during my degree."
        ),
        buildSentence(
            id = "p2_l5_synthesis",
            track = PronunciationTrack.IELTS_P2,
            level = PronunciationBandLevel.LEVEL_5,
            stepTag = "Lv 5 · Part 2: Sintesis Band 8+",
            patternStructure = "[Looking back] + [Although + Challenge] + [Nevertheless + Mastery]",
            patternExplainId = "Penutup Cue Card C1+/C2 yang memadukan refleksi jujur, kosakata teknis, dan alur tanpa jeda.",
            text = "Although debugging the embedded sensor pipeline initially seemed overwhelming, nevertheless that hands-on methodology gave me reproducible empirical intuition for autonomous systems."
        ),

        // ---------- IELTS PART 3 & SCHOLARSHIP INTERVIEW: LEVEL 1 -> LEVEL 5 ----------
        buildSentence(
            id = "int_l1_goal",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            level = PronunciationBandLevel.LEVEL_1,
            stepTag = "Lv 1 · Interview: Motivasi Inti",
            patternStructure = "[I want to study] + [Field] + [Because + Contribution]",
            patternExplainId = "Pondasi wawancara beasiswa B1: ucapkan tegas 'mathematics', 'robotics', dan 'contribute'.",
            text = "I want to study robotics and mathematics because I hope to contribute to reliable technology."
        ),
        buildSentence(
            id = "int_l2_method",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            level = PronunciationBandLevel.LEVEL_2,
            stepTag = "Lv 2 · Interview: Cara Kerja",
            patternStructure = "[First] + [Verify Method] + [Therefore + Result]",
            patternExplainId = "Pola STAR singkat level B1+: sebutkan langkah verifikasi dan hasil terukurnya.",
            text = "First, I test each sensor method carefully; therefore, our team can verify reliable results faster."
        ),
        buildSentence(
            id = "int_s1_stance",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            level = PronunciationBandLevel.LEVEL_3,
            stepTag = "Lv 3 · Interview: Posisi Teknis",
            patternStructure = "[From an engineering perspective] + [Thesis Claim]",
            patternExplainId = "Pembuka tegas untuk pertanyaan abstrak Part 3 maupun wawancara profesor beasiswa.",
            text = "From an engineering perspective, the long-term benefits of autonomous perception strongly outweigh the initial development costs."
        ),
        buildSentence(
            id = "int_s2_bottleneck",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            level = PronunciationBandLevel.LEVEL_3,
            stepTag = "Lv 3 · Interview: Bottleneck & Tradeoff",
            patternStructure = "[The main bottleneck] + [Whereas + Tradeoff]",
            patternExplainId = "Menyebutkan tradeoff secara jujur menunjukkan kematangan berpikir level peneliti.",
            text = "The main bottleneck is real-time latency under noisy lighting, whereas heavier models exceed embedded memory limits."
        ),
        buildSentence(
            id = "int_s3_action",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            level = PronunciationBandLevel.LEVEL_4,
            stepTag = "Lv 4 · Interview: STAR-E Metrik",
            patternStructure = "[Consequently] + [Method Implemented] + [Quantified Gain]",
            patternExplainId = "Pola STAR-Engineering: sebutkan metode + angka persen terukur dengan vokal/konsonan bersih.",
            text = "Consequently, we redesigned the fusion algorithm and reduced trajectory error by thirty percent without increasing real-time latency."
        ),
        buildSentence(
            id = "int_s4_concession",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            level = PronunciationBandLevel.LEVEL_4,
            stepTag = "Lv 4 · Part 3: Concession + Rebuttal",
            patternStructure = "[Although + Counterpoint] + [Nevertheless + Rebuttal]",
            patternExplainId = "Pola argumen tertinggi di IELTS Part 3: akui sisi lawan dulu, lalu balikkan dengan 'nevertheless'.",
            text = "Although rigorous safety validation slows early deployment, nevertheless consistent testing is essential to guarantee public trust."
        ),
        buildSentence(
            id = "int_s5_feasibility",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            level = PronunciationBandLevel.LEVEL_4,
            stepTag = "Lv 4 · Interview: Kelayakan & Stabilitas",
            patternStructure = "[To verify feasibility] + [Controlled Test] + [Equilibrium]",
            patternExplainId = "Latih pengucapan 4 kata penting: 'verify', 'feasibility', 'three', dan 'equilibrium'.",
            text = "To verify practical feasibility, we simulated three extreme scenarios until the control loop reached stable equilibrium."
        ),
        buildSentence(
            id = "int_s6_fit",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            level = PronunciationBandLevel.LEVEL_4,
            stepTag = "Lv 4 · Interview: Visi & Lab Fit",
            patternStructure = "[Combining A and B] + [Prepared me to contribute]",
            patternExplainId = "Kalimat penutup pamungkas untuk pertanyaan 'Why this university / scholarship?'.",
            text = "Combining strong mathematical foundations with hands-on sensor projects has prepared me to contribute directly to your research laboratory."
        ),
        buildSentence(
            id = "int_l5_ablation",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            level = PronunciationBandLevel.LEVEL_5,
            stepTag = "Lv 5 · Research: Ablation & Reproducibility",
            patternStructure = "[Furthermore] + [Ablation Benchmark] + [Whereas + Bound]",
            patternExplainId = "Standar pertahanan wawancara lab riset top (Waymo/NVIDIA/ASML/ETH): terukur, reprodusibel, dan jujur soal batasan.",
            text = "Furthermore, our deterministic ablation benchmark confirms that probabilistic sensor fusion mitigates uncertainty significantly, whereas uncalibrated architectures fail under strict latency constraints."
        ),
        buildSentence(
            id = "int_l5_frontier",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            level = PronunciationBandLevel.LEVEL_5,
            stepTag = "Lv 5 · Research: Tradeoff Skala Global",
            patternStructure = "[Although + Theoretical Limit] + [Nonetheless + Scalable Architecture]",
            patternExplainId = "Pola argumen C2: akui batas teoritis lalu tawarkan arsitektur yang scalable dan terverifikasi empiris.",
            text = "Although theoretical precision often conflicts with embedded efficiency, nonetheless a modular perception architecture guarantees scalable deployment across reproducible real-time benchmarks."
        )
    )

    // ==================== INFINITE PROCEDURAL PATTERN-SLOT GENERATOR ====================

    private data class RadicalSpec(val insideAdd: Int, val shift: Int, val validRoot: Int, val badRoot: Int, val formula: String)
    private val radicalPool = listOf(
        RadicalSpec(18, 2, 7, -2, "sqrt(x + 18) = x - 2  =>  x = 7"),
        RadicalSpec(12, 4, 9, 1, "sqrt(x + 12) = x - 4  =>  x = 9"),
        RadicalSpec(7, 5, 9, 2, "sqrt(x + 7) = x - 5  =>  x = 9"),
        RadicalSpec(10, 2, 6, -1, "sqrt(x + 10) = x - 2  =>  x = 6"),
        RadicalSpec(14, 2, 7, -1, "sqrt(x + 14) = x - 2  =>  x = 7")
    )

    private fun numWord(n: Int): String = when {
        n < 0 -> "negative ${numWord(-n)}"
        else -> numberCanonical[n.toString()] ?: n.toString()
    }

    /**
     * Generates a fresh, grammatically valid, mathematically/academically accurate batch of sentences
     * for any (track, level, variationSeed). Incrementing variationSeed produces genuinely new variations.
     */
    fun generateProceduralBatch(
        track: PronunciationTrack,
        level: PronunciationBandLevel,
        variationSeed: Int
    ): List<PronunciationSentence> {
        val seed = variationSeed.coerceAtLeast(0)
        return when (track) {
            PronunciationTrack.ORAL_MATH -> generateOralMathVariations(level, seed)
            PronunciationTrack.IELTS_P1 -> generateIeltsP1Variations(level, seed)
            PronunciationTrack.IELTS_P2 -> generateIeltsP2Variations(level, seed)
            PronunciationTrack.IELTS_P3_INTERVIEW -> generateInterviewVariations(level, seed)
            PronunciationTrack.TROUBLE_REVIEW -> emptyList()
        }
    }

    private fun generateOralMathVariations(level: PronunciationBandLevel, seed: Int): List<PronunciationSentence> {
        val r = radicalPool[seed % radicalPool.size]
        val coeff = listOf(2, 3, 4, 5, 7)[(seed + 1) % 5]
        val rhs = coeff * listOf(3, 4, 5, 6, 7)[(seed + 2) % 5]
        val sol = rhs / coeff
        val upper = listOf(2, 3, 4, 5)[seed % 4]
        val pct = listOf(15, 20, 25, 30, 40)[seed % 5]
        val physTopic = listOf(
            Triple("conservation of momentum", "final velocity", "p_1 = p_2"),
            Triple("force equilibrium", "net acceleration", "sum(F) = m * a"),
            Triple("energy conservation", "maximum velocity", "E_k + E_p = const")
        )[seed % 3]

        return when (level) {
            PronunciationBandLevel.LEVEL_1 -> listOf(
                buildSentence(
                    id = "gen_om_l1_${seed}_a",
                    track = PronunciationTrack.ORAL_MATH,
                    level = level,
                    stepTag = "Lv 1 · Variasi #${seed + 1}: Linear",
                    patternStructure = "[First] + [Divide Both Sides] + [Therefore + Solution]",
                    patternExplainId = "Variasi aljabar dasar B1: latih kelancaran angka dan kata 'both', 'equation', 'therefore'.",
                    displayFormula = "${coeff}x = $rhs  =>  x = $sol",
                    isProcedural = true,
                    text = "First, we divide both sides of the equation by ${numWord(coeff)}; therefore, x equals ${numWord(sol)}."
                ),
                buildSentence(
                    id = "gen_om_l1_${seed}_b",
                    track = PronunciationTrack.ORAL_MATH,
                    level = level,
                    stepTag = "Lv 1 · Variasi #${seed + 1}: Verifikasi",
                    patternStructure = "[Next] + [Substitute] + [Verify Valid]",
                    patternExplainId = "Latih pengucapan /v/ pada 'verify' dan 'valid' dengan angka berbeda setiap variasi.",
                    displayFormula = "Verify x = $sol in ${coeff}x = $rhs",
                    isProcedural = true,
                    text = "Next, I substitute ${numWord(sol)} back into the equation to verify our valid solution."
                )
            )
            PronunciationBandLevel.LEVEL_2 -> listOf(
                buildSentence(
                    id = "gen_om_l2_${seed}_a",
                    track = PronunciationTrack.ORAL_MATH,
                    level = level,
                    stepTag = "Lv 2 · Variasi #${seed + 1}: Domain Akar",
                    patternStructure = "[First] + [Non-Negative Rule] + [Domain Constraint]",
                    patternExplainId = "Variasi soal bentuk akar dengan angka baru agar kamu tidak hanya menghafal satu soal.",
                    displayFormula = r.formula,
                    isProcedural = true,
                    text = "First, because a square root is always non-negative, we lock the domain constraint x greater than or equal to ${numWord(r.shift)}."
                ),
                buildSentence(
                    id = "gen_om_l2_${seed}_b",
                    track = PronunciationTrack.ORAL_MATH,
                    level = level,
                    stepTag = "Lv 2 · Variasi #${seed + 1}: Saring Akar Palsu",
                    patternStructure = "[Substituting back] + [Reject Extraneous] + [Therefore + Valid]",
                    patternExplainId = "Ubah kandidat akar palsu & valid tiap variasi untuk menguatkan refleks penutup Oral Math.",
                    displayFormula = "x = ${r.badRoot} (extraneous), x = ${r.validRoot} (valid)",
                    isProcedural = true,
                    text = "Substituting ${numWord(r.badRoot)} back reveals an extraneous root; therefore, the only valid solution equals ${numWord(r.validRoot)}."
                )
            )
            PronunciationBandLevel.LEVEL_3 -> listOf(
                buildSentence(
                    id = "gen_om_l3_${seed}_a",
                    track = PronunciationTrack.ORAL_MATH,
                    level = level,
                    stepTag = "Lv 3 · Variasi #${seed + 1}: Integral & Turunan",
                    patternStructure = "[Evaluating] + [Definite Integral] + [Verify Bounds]",
                    patternExplainId = "Variasi kalkulus B2: latih transisi 'integral', 'zero', 'beneath', dan 'verify'.",
                    displayFormula = "Integral_0^$upper f(x) dx",
                    isProcedural = true,
                    text = "Evaluating the definite integral from zero to ${numWord(upper)} yields the exact positive area beneath the curve."
                ),
                buildSentence(
                    id = "gen_om_l3_${seed}_b",
                    track = PronunciationTrack.ORAL_MATH,
                    level = level,
                    stepTag = "Lv 3 · Variasi #${seed + 1}: Diskriminan",
                    patternStructure = "[By checking] + [Quadratic Coefficient] + [Distinct Roots]",
                    patternExplainId = "Latih konsistensi 'quadratic', 'discriminant', 'coefficient', dan 'positive' di variasi berbeda.",
                    displayFormula = "D = b^2 - 4ac > 0  (a = $coeff)",
                    isProcedural = true,
                    text = "By checking the discriminant when the leading coefficient equals ${numWord(coeff)}, we verify two valid real roots."
                )
            )
            PronunciationBandLevel.LEVEL_4 -> listOf(
                buildSentence(
                    id = "gen_om_l4_${seed}_a",
                    track = PronunciationTrack.ORAL_MATH,
                    level = level,
                    stepTag = "Lv 4 · Variasi #${seed + 1}: Fisika SI",
                    patternStructure = "[Before substituting] + [SI Units] + [Consequently + Law]",
                    patternExplainId = "Variasi hukum fisika C1: ganti topik mekanika sambil menjaga struktur insinyur.",
                    displayFormula = physTopic.third,
                    isProcedural = true,
                    text = "Before substituting numbers, I convert every variable into SI units; consequently, ${physTopic.first} yields the ${physTopic.second}."
                ),
                buildSentence(
                    id = "gen_om_l4_${seed}_b",
                    track = PronunciationTrack.ORAL_MATH,
                    level = level,
                    stepTag = "Lv 4 · Variasi #${seed + 1}: Bayes & Variansi",
                    patternStructure = "[Applying Bayes Theorem] + [Because] + [Quantified Reduction]",
                    patternExplainId = "Latih pengucapan istilah probabilitas + angka persen terukur.",
                    displayFormula = "Var_fused <= (1 - ${pct}%) Var_single",
                    isProcedural = true,
                    text = "Applying Bayes theorem refines the posterior probability because fusing two sensors reduces variance by ${numWord(pct)} percent."
                )
            )
            PronunciationBandLevel.LEVEL_5 -> {
                val method = listOf(
                    Triple("analytical Jacobian", "nonlinear kinematics", "local convergence"),
                    Triple("orthogonal factorization", "stochastic sensor noise", "numerical stability"),
                    Triple("covariance propagation", "embedded uncertainty", "real-time precision")
                )[seed % 3]
                listOf(
                    buildSentence(
                        id = "gen_om_l5_${seed}_a",
                        track = PronunciationTrack.ORAL_MATH,
                        level = level,
                        stepTag = "Lv 5 · Variasi #${seed + 1}: Pertahanan Riset",
                        patternStructure = "[Although + Hard Regime] + [Method] + [Guarantees + Property]",
                        patternExplainId = "Latihan C2 level presentasi paper & wawancara lab Waymo/NVIDIA/ASML.",
                        displayFormula = "||e_k|| -> 0  (${pct}% lower error)",
                        isProcedural = true,
                        text = "Although ${method.second} complicates trajectory optimization, applying ${method.first} guarantees ${method.third} and reduces error by ${numWord(pct)} percent."
                    )
                )
            }
        }
    }

    private fun generateIeltsP1Variations(level: PronunciationBandLevel, seed: Int): List<PronunciationSentence> {
        val topic = listOf("mathematics", "robotics", "algorithms", "physics equations", "embedded sensors")[seed % 5]
        val place = listOf("quiet library", "clean laboratory", "calm study room")[seed % 3]
        val contrastPlace = listOf("noisy cafes", "crowded rooms", "busy lounges")[(seed + 1) % 3]
        val benefit = listOf("logical intuition", "consistent concentration", "reliable foundations")[(seed + 2) % 3]
        return when (level) {
            PronunciationBandLevel.LEVEL_1 -> listOf(
                buildSentence(
                    id = "gen_p1_l1_${seed}_a",
                    track = PronunciationTrack.IELTS_P1,
                    level = level,
                    stepTag = "Lv 1 · Variasi #${seed + 1}: Minat",
                    patternStructure = "[Direct Stance] + [Topic] + [Simple Reason]",
                    patternExplainId = "Variasi Part 1 B1 dengan topik baru agar refleks pembuka otomatis.",
                    isProcedural = true,
                    text = "Actually, I genuinely enjoy studying $topic because it builds strong $benefit."
                )
            )
            PronunciationBandLevel.LEVEL_2 -> listOf(
                buildSentence(
                    id = "gen_p1_l2_${seed}_a",
                    track = PronunciationTrack.IELTS_P1,
                    level = level,
                    stepTag = "Lv 2 · Variasi #${seed + 1}: Alasan & Kontras",
                    patternStructure = "[I prefer] + [Place] + [Whereas + Contrast]",
                    patternExplainId = "Variasi kontras lingkungan belajar dengan kata 'prefer', 'whereas', dan 'concentration'.",
                    isProcedural = true,
                    text = "I prefer studying $topic in a $place, whereas $contrastPlace usually break my concentration."
                )
            )
            PronunciationBandLevel.LEVEL_3 -> listOf(
                buildSentence(
                    id = "gen_p1_l3_${seed}_a",
                    track = PronunciationTrack.IELTS_P1,
                    level = level,
                    stepTag = "Lv 3 · Variasi #${seed + 1}: Dulu vs Kini",
                    patternStructure = "[Although + Past] + [Nowadays + Consistent Habit]",
                    patternExplainId = "Variasi kontras tense Past vs Present untuk mengangkat Grammar Band 6.5-7.0.",
                    isProcedural = true,
                    text = "Although I initially struggled with $topic, nowadays I verify every concept systematically to build $benefit."
                )
            )
            PronunciationBandLevel.LEVEL_4 -> listOf(
                buildSentence(
                    id = "gen_p1_l4_${seed}_a",
                    track = PronunciationTrack.IELTS_P1,
                    level = level,
                    stepTag = "Lv 4 · Variasi #${seed + 1}: Seimbang & Tajam",
                    patternStructure = "[Essential Claim] + [However + Mitigation]",
                    patternExplainId = "Variasi opini seimbang Band 7.5 memakai 'essential', 'however', dan 'mitigate'.",
                    isProcedural = true,
                    text = "Hands-on practice in $topic is essential for research; however, consistent schedules are fundamental to mitigate distractions."
                )
            )
            PronunciationBandLevel.LEVEL_5 -> listOf(
                buildSentence(
                    id = "gen_p1_l5_${seed}_a",
                    track = PronunciationTrack.IELTS_P1,
                    level = level,
                    stepTag = "Lv 5 · Variasi #${seed + 1}: Sintesis C2",
                    patternStructure = "[From a practical perspective] + [Mechanism] + [Consequently]",
                    patternExplainId = "Variasi Part 1 Band 8.0+ yang ringkas, alami, dan sarat presisi akademik.",
                    isProcedural = true,
                    text = "From a practical perspective, studying $topic inside a $place sharpens empirical precision; consequently, my long-term efficiency stays remarkably consistent."
                )
            )
        }
    }

    private fun generateIeltsP2Variations(level: PronunciationBandLevel, seed: Int): List<PronunciationSentence> {
        val project = listOf(
            Triple("autonomous drone simulator", "trajectory calibration", "perception robotics"),
            Triple("embedded sensor filter", "real-time variance", "autonomous navigation"),
            Triple("computer vision tracker", "camera calibration", "reliable perception")
        )[seed % 3]
        return when (level) {
            PronunciationBandLevel.LEVEL_1 -> listOf(
                buildSentence(
                    id = "gen_p2_l1_${seed}_a",
                    track = PronunciationTrack.IELTS_P2,
                    level = level,
                    stepTag = "Lv 1 · Variasi #${seed + 1}: Objek Cue Card",
                    patternStructure = "[I would like to talk about] + [Project] + [Goal]",
                    patternExplainId = "Latih hook pembuka Cue Card dengan 3 topik proyek teknik berbeda.",
                    isProcedural = true,
                    text = "I would like to talk about an ${project.first} that I built for ${project.third}."
                )
            )
            PronunciationBandLevel.LEVEL_2 -> listOf(
                buildSentence(
                    id = "gen_p2_l2_${seed}_a",
                    track = PronunciationTrack.IELTS_P2,
                    level = level,
                    stepTag = "Lv 2 · Variasi #${seed + 1}: Awal Mula",
                    patternStructure = "[Initially] + [Action] + [Because + Trigger]",
                    patternExplainId = "Latih Past Tense + alasan spesifik awal mula proyek di Part 2.",
                    isProcedural = true,
                    text = "Initially, I built this ${project.first} because I noticed how noisy data disrupts ${project.second}."
                )
            )
            PronunciationBandLevel.LEVEL_3 -> listOf(
                buildSentence(
                    id = "gen_p2_l3_${seed}_a",
                    track = PronunciationTrack.IELTS_P2,
                    level = level,
                    stepTag = "Lv 3 · Variasi #${seed + 1}: Cleft Sentence",
                    patternStructure = "[What fascinates me most is] + [Technical Bridge]",
                    patternExplainId = "Variasi cleft sentence Band 7.0-7.5 agar mengalir natural di Cue Card.",
                    isProcedural = true,
                    text = "What fascinates me most is how fundamental equations turn ${project.second} into reliable ${project.third}."
                )
            )
            PronunciationBandLevel.LEVEL_4 -> listOf(
                buildSentence(
                    id = "gen_p2_l4_${seed}_a",
                    track = PronunciationTrack.IELTS_P2,
                    level = level,
                    stepTag = "Lv 4 · Variasi #${seed + 1}: Dampak & Kontribusi",
                    patternStructure = "[Moreover] + [Systematic Method] + [Ultimately + Contribution]",
                    patternExplainId = "Gabungkan metodologi pengujian + dampak masa depan di akhir Cue Card.",
                    isProcedural = true,
                    text = "Moreover, verifying ${project.second} systematically taught me rigorous methodology, and ultimately I hope to contribute to ${project.third}."
                )
            )
            PronunciationBandLevel.LEVEL_5 -> listOf(
                buildSentence(
                    id = "gen_p2_l5_${seed}_a",
                    track = PronunciationTrack.IELTS_P2,
                    level = level,
                    stepTag = "Lv 5 · Variasi #${seed + 1}: Refleksi Peneliti",
                    patternStructure = "[Although + Initial Barrier] + [Nevertheless + Empirical Gain]",
                    patternExplainId = "Penutup Part 2 level C2 dengan konsesi, diksi presisi, dan alur mulus.",
                    isProcedural = true,
                    text = "Although tuning ${project.second} inside my ${project.first} initially proved complex, nevertheless that hands-on benchmark delivered reproducible empirical intuition."
                )
            )
        }
    }

    private fun generateInterviewVariations(level: PronunciationBandLevel, seed: Int): List<PronunciationSentence> {
        val pct = listOf(20, 25, 30, 35, 40)[seed % 5]
        val domain = listOf("autonomous perception", "embedded robotics", "sensor fusion", "trajectory control")[seed % 4]
        val bottleneck = listOf("real-time latency", "sensor uncertainty", "memory constraints")[(seed + 1) % 3]
        return when (level) {
            PronunciationBandLevel.LEVEL_1 -> listOf(
                buildSentence(
                    id = "gen_int_l1_${seed}_a",
                    track = PronunciationTrack.IELTS_P3_INTERVIEW,
                    level = level,
                    stepTag = "Lv 1 · Variasi #${seed + 1}: Tujuan Riset",
                    patternStructure = "[I want to research] + [Domain] + [Because + Value]",
                    patternExplainId = "Variasi jawaban lugas B1 untuk wawancara awal beasiswa.",
                    isProcedural = true,
                    text = "I want to study $domain because reliable engineering solves practical problems."
                )
            )
            PronunciationBandLevel.LEVEL_2 -> listOf(
                buildSentence(
                    id = "gen_int_l2_${seed}_a",
                    track = PronunciationTrack.IELTS_P3_INTERVIEW,
                    level = level,
                    stepTag = "Lv 2 · Variasi #${seed + 1}: Masalah & Solusi",
                    patternStructure = "[The main bottleneck] + [Therefore + Action]",
                    patternExplainId = "Variasi STAR sederhana: sebutkan hambatan utama lalu tindakan verifikasi.",
                    isProcedural = true,
                    text = "The main bottleneck in $domain is $bottleneck; therefore, we verify each method systematically."
                )
            )
            PronunciationBandLevel.LEVEL_3 -> listOf(
                buildSentence(
                    id = "gen_int_l3_${seed}_a",
                    track = PronunciationTrack.IELTS_P3_INTERVIEW,
                    level = level,
                    stepTag = "Lv 3 · Variasi #${seed + 1}: Tradeoff",
                    patternStructure = "[From an engineering perspective] + [Benefit] + [Whereas + Limit]",
                    patternExplainId = "Variasi Part 3/Interview B2 dengan kontras tradeoff yang objektif.",
                    isProcedural = true,
                    text = "From an engineering perspective, $domain improves long-term precision, whereas $bottleneck limits embedded deployment."
                )
            )
            PronunciationBandLevel.LEVEL_4 -> listOf(
                buildSentence(
                    id = "gen_int_l4_${seed}_a",
                    track = PronunciationTrack.IELTS_P3_INTERVIEW,
                    level = level,
                    stepTag = "Lv 4 · Variasi #${seed + 1}: Metrik STAR-E",
                    patternStructure = "[Consequently] + [Algorithm] + [Quantified Gain]",
                    patternExplainId = "Variasi angka persen & domain agar kamu terbiasa menyampaikan dampak riset secara kuantitatif.",
                    isProcedural = true,
                    text = "Consequently, redesigning our $domain algorithm reduced $bottleneck by ${numWord(pct)} percent while keeping consistent stability."
                )
            )
            PronunciationBandLevel.LEVEL_5 -> listOf(
                buildSentence(
                    id = "gen_int_l5_${seed}_a",
                    track = PronunciationTrack.IELTS_P3_INTERVIEW,
                    level = level,
                    stepTag = "Lv 5 · Variasi #${seed + 1}: Pertahanan Lab",
                    patternStructure = "[Although + Tradeoff] + [Nonetheless + Empirical Proof]",
                    patternExplainId = "Variasi pertahanan wawancara profesor/lab riset global Band 8.0-8.5.",
                    isProcedural = true,
                    text = "Although $bottleneck constrains $domain at scale, nonetheless our deterministic ablation methodology guarantees reproducible precision and mitigates error by ${numWord(pct)} percent."
                )
            )
        }
    }

    /**
     * Returns curated + procedural sentences for a specific track & level (or Trouble Review).
     */
    fun sentencesFor(
        track: PronunciationTrack,
        level: PronunciationBandLevel,
        variationSeed: Int = 0,
        dna: PronunciationDnaState = PronunciationDnaState()
    ): List<PronunciationSentence> {
        if (track == PronunciationTrack.TROUBLE_REVIEW) {
            return sentencesForTrack(track, dna)
        }
        val curated = allSentences.filter { it.track == track && it.level == level }
        val generated = generateProceduralBatch(track, level, variationSeed)
        return if (variationSeed == 0) {
            curated + generated
        } else {
            // Put fresh generated variations FIRST when user taps "Variasi Baru" so they immediately get a new sentence!
            generated + curated
        }
    }

    /**
     * Backwards-compatible accessor returning all curated sentences for a track (all levels combined)
     * or personalized Trouble Review sentences.
     */
    fun sentencesForTrack(track: PronunciationTrack, dna: PronunciationDnaState = PronunciationDnaState()): List<PronunciationSentence> {
        if (track != PronunciationTrack.TROUBLE_REVIEW) {
            return allSentences.filter { it.track == track }
        }
        val activeTrouble = dna.activeTroubleWords().map { it.word }.toSet()
        if (activeTrouble.isEmpty()) {
            return listOf(
                allSentences.first { it.id == "om_s1_domain" },
                allSentences.first { it.id == "om_s4_verify" },
                allSentences.first { it.id == "p1_s1_direct" },
                allSentences.first { it.id == "int_s1_stance" }
            )
        }
        val matched = allSentences
            .map { s -> s to s.words.count { it.normalizedTarget in activeTrouble } }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
        return matched.ifEmpty {
            listOf(
                allSentences.first { it.id == "om_s1_domain" },
                allSentences.first { it.id == "om_s4_verify" },
                allSentences.first { it.id == "p1_s1_direct" }
            )
        }
    }

    fun normalizeWord(raw: String): String {
        val cleaned = raw.lowercase()
            .replace("’", "'")
            .replace("s.i.", "si")
            .replace(Regex("^[^a-z0-9%>=<+-]+|[^a-z0-9%]+$"), "")
            .trim()
        return numberCanonical[cleaned] ?: cleaned
    }

    /**
     * Expands spoken ASR text into normalized tokens while stripping fillers (uh/um/hmm),
     * preserving negative numbers (-2 -> negative two), algebraic products (5x -> five x),
     * contractions (I'd -> i would), and acronyms (S.I. -> si).
     */
    fun tokenizeSpokenText(rawText: String): Pair<List<String>, List<String>> {
        var expanded = rawText.lowercase()
            .replace("’", "'")
            .replace("s.i.", " si ")
            .replace("s. i.", " si ")
            .replace("x^2", " x squared ")
            .replace("x²", " x squared ")
            .replace(">=", " greater than or equal to ")
            .replace("≥", " greater than or equal to ")
            .replace("=", " equals ")
            .replace("%", " percent ")
            .replace(Regex("(?<=^|\\s)-(\\d+)"), " negative $1 ")
            .replace(Regex("\\s-\\s"), " minus ")
            .replace(Regex("\\b(\\d+)([a-z])\\b"), "$1 $2")
            .replace("-", " ")

        for ((contr, full) in contractionMap) {
            expanded = expanded.replace(Regex("\\b${Regex.escape(contr)}\\b"), full)
        }

        val rawTokens = Regex("[a-z0-9']+").findAll(expanded).map { it.value }.toList()
        val cleanTokens = mutableListOf<String>()
        val fillers = mutableListOf<String>()
        for (tok in rawTokens) {
            if (tok in fillerTokens) {
                fillers.add(tok)
            } else {
                val mapped = numberCanonical[tok] ?: tok
                if (mapped.contains(" ")) {
                    cleanTokens.addAll(mapped.split(" "))
                } else if (mapped.isNotBlank()) {
                    cleanTokens.add(mapped)
                }
            }
        }
        return cleanTokens to fillers
    }

    /**
     * Full-transcript Monotonic Aligner + Positional N-Best + 3-Tier Indonesian-English Phonetic Grader.
     *
     * Key correctness guarantees (v3.6.0):
     * - Aligns from token 0 over the accumulated transcript when intact, then monotonically preserves
     *   locked GREEN words (eliminating the v3.5.0 locked-prefix desync explosion on stray words / partial revisions).
     * - If ASR cleared prior segments on rearm and only emits new suffix tokens, seamlessly anchors at first unlocked word.
     * - Supports `skipTokenFloor`: spoken tokens emitted BEFORE user pressed "Lewati Kata" in Ketat mode never bleed red
     *   onto the next unspoken word.
     * - Checks stutter/stray insertion BEFORE lookahead jump so repeated words don't falsely skip targets.
     * - Uses positional window N-Best checking (not global bag-of-words) to prevent false ORANGE upgrades.
     */
    fun alignLiveTranscript(
        sentence: PronunciationSentence,
        primarySpokenText: String,
        nBestHypotheses: List<String> = emptyList(),
        finalConfidence: Float? = null,
        strictWordByWord: Boolean = false,
        lockedStates: Map<Int, AlignedWordState> = emptyMap(),
        skippedIndices: Set<Int> = emptySet(),
        skipTokenFloor: Int = 0,
        isFinalPass: Boolean = false
    ): LiveAlignmentResult {
        val targets = sentence.words
        if (targets.isEmpty()) {
            return LiveAlignmentResult(emptyList(), 0, 0, 0, 0, 0, 0, emptyList(), 0, true)
        }

        val (spokenTokens, fillers) = tokenizeSpokenText(primarySpokenText)
        val nBestTokenLists: List<List<String>> = nBestHypotheses.drop(1).map { hyp ->
            tokenizeSpokenText(hyp).first
        }

        fun nBestWindowAt(tokenIdx: Int): List<Set<String>> {
            if (nBestTokenLists.isEmpty()) return emptyList()
            val lo = (tokenIdx - 2).coerceAtLeast(0)
            return nBestTokenLists.mapNotNull { list ->
                if (list.isEmpty()) null
                else {
                    val hi = (tokenIdx + 2).coerceAtMost(list.lastIndex)
                    if (lo <= hi) list.subList(lo, hi + 1).toSet() else null
                }
            }
        }

        // Only apply utterance-level low-confidence downgrade on final pass (never mid-stream stale float!)
        val effectiveConfidence = if (isFinalPass) finalConfidence else null

        fun gradeAt(target: PronunciationWordSpec, tokenIdx: Int): Triple<WordMatchStatus, String, Int> {
            val single = spokenTokens[tokenIdx]
            val localNBest = nBestWindowAt(tokenIdx)
            if (target.normalizedTarget.contains("-") && tokenIdx + 1 < spokenTokens.size) {
                val joinedHyphen = "$single-${spokenTokens[tokenIdx + 1]}"
                val joinedGrade = gradeSingleWord(target, joinedHyphen, localNBest, effectiveConfidence)
                if (joinedGrade.first == WordMatchStatus.CORRECT || joinedGrade.first == WordMatchStatus.CLOSE) {
                    return Triple(joinedGrade.first, joinedGrade.second, 2)
                }
            }
            val singleGrade = gradeSingleWord(target, single, localNBest, effectiveConfidence)
            return Triple(singleGrade.first, singleGrade.second, 1)
        }

        val states = Array(targets.size) { idx ->
            when {
                idx in skippedIndices -> AlignedWordState(idx, targets[idx], WordMatchStatus.WRONG, "", "Dilewati")
                lockedStates[idx]?.status == WordMatchStatus.CORRECT -> lockedStates[idx]!!
                else -> AlignedWordState(idx, targets[idx], WordMatchStatus.PENDING)
            }
        }

        val firstOpenIdx = states.indexOfFirst { it.status == WordMatchStatus.PENDING }.let { if (it < 0) targets.size else it }

        // Decide whether spokenTokens starts from the beginning of the sentence (normal accumulated transcript)
        // OR only contains suffix tokens after a hard recognizer reset (e.g. matches firstOpenIdx directly).
        val startFromOpen = firstOpenIdx > 0 && spokenTokens.isNotEmpty() && run {
            val matchesZero = gradeAt(targets[0], 0).first != WordMatchStatus.WRONG
            val matchesOpen = firstOpenIdx < targets.size && gradeAt(targets[firstOpenIdx], 0).first != WordMatchStatus.WRONG
            !matchesZero && matchesOpen
        }

        var tIdx = if (startFromOpen) firstOpenIdx else 0
        var sIdx = 0

        if (!startFromOpen && skipTokenFloor > 0 && strictWordByWord && firstOpenIdx > 0) {
            // In strict mode after "Lewati Kata", start directly at firstOpenIdx and ignore tokens spoken prior to skip
            tIdx = firstOpenIdx
            sIdx = skipTokenFloor.coerceAtMost(spokenTokens.size)
        }

        while (tIdx < targets.size && sIdx < spokenTokens.size) {
            if (tIdx in skippedIndices) {
                tIdx++
                continue
            }
            val target = targets[tIdx]
            val (status, note, consumed) = gradeAt(target, sIdx)
            val spoken = if (consumed == 2) "${spokenTokens[sIdx]}-${spokenTokens[sIdx + 1]}" else spokenTokens[sIdx]

            if (status == WordMatchStatus.CORRECT || status == WordMatchStatus.CLOSE) {
                // Never downgrade an already-locked GREEN word
                if (states[tIdx].status != WordMatchStatus.CORRECT) {
                    states[tIdx] = AlignedWordState(tIdx, target, status, spoken, note)
                }
                tIdx++
                sIdx += consumed
                continue
            }

            // If this target was ALREADY locked GREEN from an earlier clean partial, check if current spoken
            // token is a stray word (next spoken matches target or next target) without corrupting downstream words
            if (states[tIdx].status == WordMatchStatus.CORRECT) {
                val nextMatchesThis = (sIdx + 1 < spokenTokens.size) &&
                    gradeAt(target, sIdx + 1).first != WordMatchStatus.WRONG
                if (nextMatchesThis) {
                    sIdx++
                } else {
                    // ASR revised a previously-locked word -> consume it if next spoken matches tIdx+1, else advance tIdx
                    val nextMatchesNextTarget = (tIdx + 1 < targets.size && sIdx + 1 < spokenTokens.size) &&
                        gradeAt(targets[tIdx + 1], sIdx + 1).first != WordMatchStatus.WRONG
                    if (nextMatchesNextTarget) {
                        sIdx++
                    }
                    tIdx++
                }
                continue
            }

            if (strictWordByWord) {
                // Hold cursor on current word so user sees red shake and can retry immediately!
                states[tIdx] = AlignedWordState(tIdx, target, WordMatchStatus.WRONG, spoken, note)
                sIdx++
                continue
            }

            // "Alir Terus": check stray/stuttered insertion FIRST (prevents stutter false-jumps!)
            val nextSpokenMatchesCurrent = (sIdx + 1 < spokenTokens.size) &&
                gradeAt(target, sIdx + 1).first != WordMatchStatus.WRONG
            if (nextSpokenMatchesCurrent) {
                sIdx++
                continue
            }

            // Then look ahead 1..3 target words to recover gracefully if user skipped a word
            var jumpedTo = -1
            var jumpedGrade: Triple<WordMatchStatus, String, Int>? = null
            for (ahead in 1..3) {
                val candIdx = tIdx + ahead
                if (candIdx >= targets.size) break
                val g = gradeAt(targets[candIdx], sIdx)
                if (g.first == WordMatchStatus.CORRECT || g.first == WordMatchStatus.CLOSE) {
                    jumpedTo = candIdx
                    jumpedGrade = g
                    break
                }
            }

            if (jumpedTo > tIdx && jumpedGrade != null) {
                for (missed in tIdx until jumpedTo) {
                    if (states[missed].status == WordMatchStatus.PENDING) {
                        states[missed] = AlignedWordState(missed, targets[missed], WordMatchStatus.WRONG, "", "Terlewat saat mengucapkan")
                    }
                }
                if (states[jumpedTo].status != WordMatchStatus.CORRECT) {
                    val jSpoken = if (jumpedGrade.third == 2) "${spokenTokens[sIdx]}-${spokenTokens[sIdx + 1]}" else spokenTokens[sIdx]
                    states[jumpedTo] = AlignedWordState(jumpedTo, targets[jumpedTo], jumpedGrade.first, jSpoken, jumpedGrade.second)
                }
                tIdx = jumpedTo + 1
                sIdx += jumpedGrade.third
            } else {
                states[tIdx] = AlignedWordState(tIdx, target, WordMatchStatus.WRONG, spoken, note)
                tIdx++
                sIdx++
            }
        }

        // On final pass (user pressed Selesai), mark any untouched remaining words as missed if user spoke >= 1 word
        if (isFinalPass && (spokenTokens.isNotEmpty() || lockedStates.isNotEmpty()) && !strictWordByWord) {
            for (i in tIdx until targets.size) {
                if (states[i].status == WordMatchStatus.PENDING) {
                    states[i] = AlignedWordState(i, targets[i], WordMatchStatus.WRONG, "", "Belum sempat diucapkan")
                }
            }
        }

        val activeIdx = if (strictWordByWord) {
            states.indexOfFirst { st ->
                st.status == WordMatchStatus.PENDING ||
                    (st.status == WordMatchStatus.WRONG && st.index !in skippedIndices)
            }
        } else {
            states.indexOfFirst { it.status == WordMatchStatus.PENDING }
        }.let { if (it >= 0) it else targets.size }

        if (!isFinalPass && activeIdx in targets.indices && states[activeIdx].status == WordMatchStatus.PENDING) {
            states[activeIdx] = states[activeIdx].copy(status = WordMatchStatus.ACTIVE)
        }

        val list = states.toList()
        val green = list.count { it.status == WordMatchStatus.CORRECT }
        val orange = list.count { it.status == WordMatchStatus.CLOSE }
        val red = list.count { it.status == WordMatchStatus.WRONG }
        val completed = green + orange + red

        var curRun = 0
        var maxRun = 0
        for (st in list) {
            if (st.status == WordMatchStatus.CORRECT || st.status == WordMatchStatus.CLOSE) {
                curRun++
                if (curRun > maxRun) maxRun = curRun
            } else {
                curRun = 0
            }
        }
        val finished = completed >= targets.size && (!strictWordByWord || red == skippedIndices.size)

        return LiveAlignmentResult(
            wordStates = list,
            activeWordIndex = activeIdx.coerceIn(0, targets.lastIndex),
            completedCount = completed,
            greenCount = green,
            orangeCount = orange,
            redCount = red,
            maxGreenStreak = maxRun,
            detectedFillers = fillers,
            spokenTokenCount = spokenTokens.size,
            isSentenceFinished = finished
        )
    }

    /**
     * 3-Tier Phonetic & Confidence Word Grader tuned specifically for Indonesian L1 -> English L2 speakers.
     */
    internal fun gradeSingleWord(
        spec: PronunciationWordSpec,
        spokenWord: String,
        nBestSets: List<Set<String>>,
        finalConfidence: Float?
    ): Pair<WordMatchStatus, String> {
        val target = spec.normalizedTarget
        val spoken = normalizeWord(spokenWord)
        if (spoken.isBlank()) return WordMatchStatus.WRONG to "Tidak terdengar"

        val isExact = spoken == target || spoken in spec.acceptedVariants
        if (isExact) {
            return if (finalConfidence != null && finalConfidence in 0.35f..0.64f && target.length >= 6) {
                WordMatchStatus.CLOSE to "Hampir tepat (pengucapan kurang tegas): tekankan '${spec.phoneticGuide}'."
            } else {
                WordMatchStatus.CORRECT to "Tepat"
            }
        }

        // Positional local window N-Best match (ASR considered target in #2..#5 right around this position!)
        val inNBest = nBestSets.any { set -> target in set || spec.acceptedVariants.any { it in set } }
        if (inNBest) {
            return WordMatchStatus.CLOSE to "Hampir tepat (ASR sempat ragu dengan '$spoken'). ${spec.indonesianTip}"
        }

        // Indonesian L1 -> English L2 specific near-miss checks -> ORANGE (CLOSE) with targeted phonetic tip
        val indonesianIssue = detectIndonesianNearMiss(target, spoken)
        if (indonesianIssue != null) {
            return WordMatchStatus.CLOSE to indonesianIssue
        }

        val sim = phoneticSimilarity(target, spoken)
        if (sim >= 0.64) {
            return WordMatchStatus.CLOSE to "Kurang tepat (terbaca '$spoken'). Coba ikuti: ${spec.phoneticGuide}."
        }

        return WordMatchStatus.WRONG to "Terbaca '$spoken', seharusnya '${spec.displayText}' (${spec.phoneticGuide})."
    }

    internal fun detectIndonesianNearMiss(target: String, spoken: String): String? {
        if (target.length < 3 || spoken.length < 2) return null

        if ((target.endsWith("s") && spoken == target.dropLast(1)) ||
            (target.endsWith("es") && spoken == target.dropLast(2))
        ) {
            return "Akhiran '-s' pada '$target' hilang (terbaca '$spoken'). Bunyikan desis akhir dengan jelas."
        }
        if ((target.endsWith("ed") && (spoken == target.dropLast(2) || spoken == target.dropLast(1))) ||
            (target.endsWith("d") && spoken == target.dropLast(1))
        ) {
            return "Akhiran '-ed/-d' pada '$target' hilang (terbaca '$spoken'). Jaga bunyi penutup past/participle."
        }
        if (target.endsWith("t") && spoken == target.dropLast(1) && target.length >= 4) {
            return "Konsonan akhir '-t' pada '$target' tertelan (terbaca '$spoken')."
        }

        if (target.contains("th")) {
            val thVariants = listOf(
                target.replace("th", "t"),
                target.replace("th", "d"),
                target.replace("th", "s"),
                target.replace("th", "z")
            )
            if (thVariants.any { normalizedEditSim(it, spoken) >= 0.78 }) {
                return "Bunyi 'th' (/θ/ atau /ð/) pada '$target' terbaca '$spoken'. Sentuhkan ujung lidah ke gigi atas."
            }
        }

        if (target.contains("v") && (spoken.contains("f") || spoken.contains("p"))) {
            val vAsF = target.replace("v", "f")
            val vAsP = target.replace("v", "p")
            if (normalizedEditSim(vAsF, spoken) >= 0.78 || normalizedEditSim(vAsP, spoken) >= 0.78) {
                return "Bunyi /v/ pada '$target' terdengar seperti /f/ atau /p/ ('$spoken'). Getarkan bibir bawah di gigi atas."
            }
        }
        if (target.contains("f") && spoken.contains("p")) {
            if (normalizedEditSim(target.replace("f", "p"), spoken) >= 0.78) {
                return "Bunyi /f/ pada '$target' terdengar seperti /p/ ('$spoken')."
            }
        }

        val skTarget = indonesianPhoneticSkeleton(target)
        val skSpoken = indonesianPhoneticSkeleton(spoken)
        if (skTarget.length >= 3 && skTarget == skSpoken) {
            return "Vokal/tekanan pada '$target' sedikit meleset (terbaca '$spoken'). Perhatikan panjang vokal & tekanan."
        }
        return null
    }

    internal fun indonesianPhoneticSkeleton(word: String): String {
        val w = word.lowercase().replace(Regex("[^a-z]"), "")
        if (w.isEmpty()) return ""
        val sb = StringBuilder()
        val mapped = w
            .replace("ph", "f")
            .replace("gh", "")
            .replace("ck", "k")
            .replace("qu", "kw")
            .replace("th", "t")
            .replace("sh", "s")
            .replace("ch", "c")
            .replace("v", "f")
            .replace("z", "s")
            .replace("c", "k")
            .replace("x", "ks")
        var prev = '\u0000'
        for ((idx, ch) in mapped.withIndex()) {
            val isVowel = ch in "aeiouy"
            if (idx > 0 && isVowel) continue
            if (ch != prev) {
                sb.append(ch)
                prev = ch
            }
        }
        return sb.toString()
    }

    internal fun phoneticSimilarity(target: String, spoken: String): Double {
        val rawSim = normalizedEditSim(target, spoken)
        val skSim = normalizedEditSim(indonesianPhoneticSkeleton(target), indonesianPhoneticSkeleton(spoken))
        return max(rawSim, skSim * 0.92)
    }

    private fun normalizedEditSim(a: String, b: String): Double {
        if (a == b) return 1.0
        val maxLen = max(a.length, b.length)
        if (maxLen == 0) return 1.0
        val dist = levenshtein(a, b)
        return (1.0 - dist.toDouble() / maxLen.toDouble()).coerceIn(0.0, 1.0)
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[b.length]
    }

    fun evaluateSentenceAttempt(
        sentence: PronunciationSentence,
        alignment: LiveAlignmentResult
    ): PronunciationSentenceResult {
        val total = sentence.words.size.coerceAtLeast(1)
        val wordAcc = (((alignment.greenCount * 1.0 + alignment.orangeCount * 0.55) / total) * 100.0)
            .roundToInt().coerceIn(0, 100)

        val keyWords = alignment.wordStates.filter { it.spec.role != WordRole.NORMAL }
        val vocabScore = if (keyWords.isEmpty()) wordAcc else {
            val kg = keyWords.count { it.status == WordMatchStatus.CORRECT }
            val ko = keyWords.count { it.status == WordMatchStatus.CLOSE }
            (((kg * 1.0 + ko * 0.55) / keyWords.size) * 100.0).roundToInt().coerceIn(0, 100)
        }

        val streakRatio = (alignment.maxGreenStreak.toDouble() / total.toDouble()).coerceIn(0.0, 1.0)
        val fillerPenalty = (alignment.detectedFillers.size * 10).coerceAtMost(35)
        val flowScore = ((streakRatio * 100.0) - fillerPenalty).roundToInt().coerceIn(0, 100)

        val overall = (wordAcc * 0.50 + vocabScore * 0.30 + flowScore * 0.20).roundToInt().coerceIn(0, 100)
        val minAcc = if (sentence.level.level >= 4) 80 else 75
        val minOverall = if (sentence.level.level >= 4) 76 else 72
        val passed = wordAcc >= minAcc && vocabScore >= 70 && overall >= minOverall

        val trouble = alignment.wordStates.filter {
            it.status == WordMatchStatus.WRONG || it.status == WordMatchStatus.CLOSE
        }
        val weakPhonemes = trouble
            .map { it.spec.phonemeCategory }
            .filter { it != PhonemeCategory.GENERAL }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(3)

        val summary = when {
            overall >= 90 -> "Lancar & presisi ($overall%, ${sentence.level.bandRange})! Pengucapan istilah & alur kalimatmu bersih."
            passed -> "Lulus ${sentence.level.shortLabel} ($overall%)! Poles ${trouble.take(2).joinToString(", ") { "'${it.spec.displayText}'" }} agar makin natural."
            trouble.isNotEmpty() -> {
                val top = trouble.first()
                "Belum lulus ($overall%). Ketuk kata merah/oranye seperti '${top.spec.displayText}' (${top.spec.phoneticGuide}), dengar 0.75x, lalu ulangi!"
            }
            else -> "Ucapkan kalimat dengan suara jelas dan ritme stabil."
        }

        return PronunciationSentenceResult(
            sentenceId = sentence.id,
            track = sentence.track,
            level = sentence.level,
            wordAccuracyPercent = wordAcc,
            vocabMathScorePercent = vocabScore,
            flowScorePercent = flowScore,
            overallScore = overall,
            passed = passed,
            greenCount = alignment.greenCount,
            orangeCount = alignment.orangeCount,
            redCount = alignment.redCount,
            maxGreenStreak = alignment.maxGreenStreak,
            detectedFillers = alignment.detectedFillers,
            weakPhonemes = weakPhonemes,
            troubleWords = trouble,
            summaryFeedback = summary
        )
    }

    /**
     * Computes IELTS-calibrated Pronunciation/Speaking Band (5.0 -> 8.5) and level promotion status.
     */
    fun computeBandReport(
        dna: PronunciationDnaState,
        baselineIelts: Double = 5.5
    ): PronunciationBandReport {
        val baseRec = PronunciationBandLevel.recommendedForIelts(baselineIelts)
        val unlocked = PronunciationBandLevel.fromInt(max(dna.unlockedLevel, baseRec.level))
        val passesHere = dna.passedCountByLevel[unlocked.level] ?: 0
        val nextLvl = if (unlocked.level < 5) PronunciationBandLevel.fromInt(unlocked.level + 1) else null

        fun roundHalf(v: Double): Double = ((v * 2.0).roundToInt() / 2.0).coerceIn(5.0, 8.5)

        if (dna.recentOverallScores.isEmpty()) {
            val startBand = roundHalf(baselineIelts)
            return PronunciationBandReport(
                estimatedBand = startBand,
                pronunciationSubBand = startBand,
                fluencySubBand = startBand,
                lexicalSubBand = startBand,
                currentLevel = unlocked,
                unlockedLevel = unlocked,
                passesAtUnlockedLevel = passesHere,
                requiredPassesForNext = unlocked.requiredPassesToPromote,
                nextLevel = nextLvl,
                needsRemedialStepDown = false,
                statusLine = "Kalibrasi awal ${unlocked.shortLabel} (${unlocked.bandRange}). Lulus ${unlocked.requiredPassesToPromote} variasi untuk naik level."
            )
        }

        val avgAcc = dna.recentAccuracyScores.average()
        val avgVoc = dna.recentVocabScores.average()
        val avgFlow = dna.recentFlowScores.average()
        val avgFillers = dna.recentFillerCounts.average()

        // Band maps both the level ceiling reached and recent performance quality
        val levelBase = 4.75 + (unlocked.level * 0.65) // Lv1=5.4, Lv2=6.05, Lv3=6.7, Lv4=7.35, Lv5=8.0
        val pronSub = roundHalf(levelBase + ((avgAcc - 76.0) / 22.0))
        val lexSub = roundHalf(levelBase + ((avgVoc - 76.0) / 22.0))
        val fluSub = roundHalf(levelBase + ((avgFlow - 72.0) / 24.0) - (avgFillers * 0.12))
        val overallBand = roundHalf((pronSub * 0.40) + (lexSub * 0.30) + (fluSub * 0.30))

        val last3 = dna.recentOverallScores.takeLast(3)
        val needsRemedial = last3.size >= 3 && last3.average() < 64.0 && unlocked.level > 1
        val recommended = when {
            needsRemedial -> PronunciationBandLevel.fromInt(unlocked.level - 1)
            else -> unlocked
        }

        val status = when {
            needsRemedial -> "3 latihan terakhir < 64% -> disarankan turun sementara ke ${recommended.shortLabel} untuk perkuat artikulasi."
            nextLvl != null -> "Estimasi Band $overallBand · $passesHere/${unlocked.requiredPassesToPromote} variasi lulus menuju ${nextLvl.shortLabel} (${nextLvl.bandRange})."
            else -> "Estimasi Band $overallBand · Level Research Frontier (C1+/C2) terbuka!"
        }

        return PronunciationBandReport(
            estimatedBand = overallBand,
            pronunciationSubBand = pronSub,
            fluencySubBand = fluSub,
            lexicalSubBand = lexSub,
            currentLevel = recommended,
            unlockedLevel = unlocked,
            passesAtUnlockedLevel = passesHere,
            requiredPassesForNext = unlocked.requiredPassesToPromote,
            nextLevel = nextLvl,
            needsRemedialStepDown = needsRemedial,
            statusLine = status
        )
    }

    /**
     * Updates persistent Pronunciation DNA, Trouble Words Bank, Band Calibration, and Level Promotion.
     */
    fun mergeAttemptIntoDna(
        current: PronunciationDnaState,
        sentence: PronunciationSentence,
        alignment: LiveAlignmentResult,
        result: PronunciationSentenceResult,
        baselineIelts: Double = 5.5,
        nowEpoch: Long = System.currentTimeMillis()
    ): Pair<PronunciationDnaState, PronunciationBandLevel?> {
        val isNewPass = result.passed && sentence.id !in current.completedSentenceIds
        val nextCompleted = if (result.passed) current.completedSentenceIds + sentence.id else current.completedSentenceIds
        val nextTrackCounts = current.passedCountByTrack.toMutableMap()
        if (isNewPass && sentence.track != PronunciationTrack.TROUBLE_REVIEW) {
            nextTrackCounts[sentence.track.key] = (nextTrackCounts[sentence.track.key] ?: 0) + 1
        }

        val nextLevelCounts = current.passedCountByLevel.toMutableMap()
        val strongPassForPromotion = result.passed && result.wordAccuracyPercent >= 78 && result.vocabMathScorePercent >= 72
        if (isNewPass && strongPassForPromotion) {
            nextLevelCounts[sentence.level.level] = (nextLevelCounts[sentence.level.level] ?: 0) + 1
        }

        var nextUnlocked = max(current.unlockedLevel, PronunciationBandLevel.recommendedForIelts(baselineIelts).level)
        var promotedTo: PronunciationBandLevel? = null
        val curUnlockedObj = PronunciationBandLevel.fromInt(nextUnlocked)
        if (nextUnlocked < 5 && (nextLevelCounts[nextUnlocked] ?: 0) >= curUnlockedObj.requiredPassesToPromote) {
            nextUnlocked += 1
            promotedTo = PronunciationBandLevel.fromInt(nextUnlocked)
        }

        val nextPhonemes = current.phonemeMissCounts.toMutableMap()
        val troubleMap = current.troubleWords.associateBy { it.word }.toMutableMap()

        for (st in alignment.wordStates) {
            val w = st.spec.normalizedTarget
            if (w.length < 3) continue
            when (st.status) {
                WordMatchStatus.WRONG, WordMatchStatus.CLOSE -> {
                    val cat = st.spec.phonemeCategory
                    if (cat != PhonemeCategory.GENERAL) {
                        nextPhonemes[cat.code] = (nextPhonemes[cat.code] ?: 0) + 1
                    }
                    val existing = troubleMap[w]
                    troubleMap[w] = TroubleWordEntry(
                        word = w,
                        phoneticGuide = st.spec.phoneticGuide,
                        ipa = st.spec.ipa,
                        meaningId = st.spec.meaningId,
                        tip = st.feedbackNote.ifBlank { st.spec.indonesianTip },
                        categoryCode = cat.code,
                        missCount = (existing?.missCount ?: 0) + 1,
                        masterCount = existing?.masterCount ?: 0,
                        lastSeenEpoch = nowEpoch
                    )
                }
                WordMatchStatus.CORRECT -> {
                    val existing = troubleMap[w]
                    if (existing != null) {
                        troubleMap[w] = existing.copy(
                            masterCount = existing.masterCount + 1,
                            lastSeenEpoch = nowEpoch
                        )
                    }
                }
                else -> {}
            }
        }

        val nextRecentOverall = (current.recentOverallScores + result.overallScore).takeLast(12)
        val nextRecentAcc = (current.recentAccuracyScores + result.wordAccuracyPercent).takeLast(12)
        val nextRecentVoc = (current.recentVocabScores + result.vocabMathScorePercent).takeLast(12)
        val nextRecentFlow = (current.recentFlowScores + result.flowScorePercent).takeLast(12)
        val nextRecentFillers = (current.recentFillerCounts + result.detectedFillers.size).takeLast(12)
        val nextLastPassed = current.lastPassedEpochBySentence.toMutableMap().apply {
            if (result.passed) put(sentence.id, nowEpoch)
        }.entries.sortedByDescending { it.value }.take(60).associate { it.key to it.value }

        val draft = current.copy(
            completedSentenceIds = nextCompleted,
            passedCountByTrack = nextTrackCounts,
            phonemeMissCounts = nextPhonemes,
            troubleWords = troubleMap.values.sortedByDescending { it.lastSeenEpoch }.take(40),
            totalDrillsCompleted = current.totalDrillsCompleted + 1,
            bestAccuracyPercent = max(current.bestAccuracyPercent, result.wordAccuracyPercent),
            unlockedLevel = nextUnlocked,
            passedCountByLevel = nextLevelCounts,
            recentOverallScores = nextRecentOverall,
            recentAccuracyScores = nextRecentAcc,
            recentVocabScores = nextRecentVoc,
            recentFlowScores = nextRecentFlow,
            recentFillerCounts = nextRecentFillers,
            lastPassedEpochBySentence = nextLastPassed
        )
        val report = computeBandReport(draft, baselineIelts)
        return draft.copy(
            recommendedLevel = report.currentLevel.level,
            estimatedBand = report.estimatedBand
        ) to promotedTo
    }

    fun isRewardOnCooldown(dna: PronunciationDnaState, sentenceId: String, nowEpoch: Long = System.currentTimeMillis()): Boolean {
        val prev = dna.lastPassedEpochBySentence[sentenceId] ?: return false
        return (nowEpoch - prev) < 10 * 60 * 1000L
    }

    private fun inferPhonemeCategory(norm: String): PhonemeCategory = when {
        norm.contains("th") -> PhonemeCategory.TH_SOUND
        norm.contains("v") -> PhonemeCategory.V_F_CONTRAST
        norm.endsWith("ed") || norm.endsWith("ts") || norm.endsWith("ks") || (norm.endsWith("s") && norm.length >= 5) -> PhonemeCategory.FINAL_CLUSTER
        norm.length >= 8 -> PhonemeCategory.WORD_STRESS
        else -> PhonemeCategory.GENERAL
    }

    private fun buildFallbackPhoneticGuide(norm: String): String {
        if (norm.length <= 4) return norm
        return norm
            .replace("tions", "-shuhnz")
            .replace("sions", "-zhuhnz")
            .replace("tion", "-shuhn")
            .replace("sion", "-zhuhn")
            .replace("th", "TH")
            .replace("ee", "EE")
    }
}
