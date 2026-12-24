package com.lockin.app.domain

import kotlinx.serialization.Serializable
import kotlin.math.abs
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
    CLOSE,   // Orange/Amber + Soft Pulse -> almost right (phonetic/ending near-miss)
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
    val stepTag: String,
    val patternStructure: String,
    val patternExplainId: String,
    val displayFormula: String? = null,
    val cefrLevel: String = "B2",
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
    val isSentenceFinished: Boolean
)

data class PronunciationSentenceResult(
    val sentenceId: String,
    val track: PronunciationTrack,
    val wordAccuracyPercent: Int,
    val vocabMathScorePercent: Int,
    val flowScorePercent: Int,
    val overallScore: Int,
    val passed: Boolean,
    val greenCount: Int,
    val orangeCount: Int,
    val redCount: Int,
    val maxGreenStreak: Int,
    val detectedFillers: List<String>,
    val weakPhonemes: List<PhonemeCategory>,
    val troubleWords: List<AlignedWordState>,
    val summaryFeedback: String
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
    val bestAccuracyPercent: Int = 0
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
 * Pure offline Pronunciation, Pattern & Academic Vocab Studio Engine.
 * Powers:
 * 1) Real-time word-by-word karaoke alignment (Gray -> Green / Orange / Red)
 * 2) Indonesian-to-English phonetic confusion detection (/th/, /v/-/f/, final -s/-ed, word stress)
 * 3) Math & number spoken normalization (e.g. "2" == "two", "x^2" == "x squared")
 * 4) Persistent Pronunciation DNA & Trouble Words Bank for adaptive spaced review
 */
object PronunciationStudioEngine {

    private val fillerTokens = setOf(
        "uh", "uhh", "uhm", "um", "umm", "hmm", "hmmm", "erm", "er", "ee", "eee", "eh", "ehh"
    )

    private val numberCanonical = mapOf(
        "0" to "zero", "1" to "one", "2" to "two", "3" to "three", "4" to "four",
        "5" to "five", "6" to "six", "7" to "seven", "8" to "eight", "9" to "nine",
        "10" to "ten", "12" to "twelve", "14" to "fourteen", "16" to "sixteen",
        "18" to "eighteen", "20" to "twenty", "25" to "twenty five", "30" to "thirty",
        "34" to "thirty four", "38" to "thirty eight", "40" to "forty", "50" to "fifty",
        "90" to "ninety", "100" to "hundred"
    )

    // Curated IPA, Indonesia-friendly stress guides & tongue/lip coaching for high-value academic & STEM words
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
        // Math & Physics Terms
        "equation" to VocabMeta("ih-KWAY-zhuhn", "/ɪˈkweɪ.ʒən/", WordRole.MATH_TERM, "persamaan", "Tekan suku kedua 'KWAY', akhir '-zhuhn' halus.", PhonemeCategory.WORD_STRESS),
        "radical" to VocabMeta("RAD-ih-kuhl", "/ˈræd.ɪ.kəl/", WordRole.MATH_TERM, "bentuk akar", "Tekan suku pertama 'RAD', bukan 'ra-di-KAL'.", PhonemeCategory.WORD_STRESS),
        "square" to VocabMeta("skwair", "/skweər/", WordRole.MATH_TERM, "kuadrat / akar kuadrat", "Mulai dengan klaster 'skw-' yang rapat.", PhonemeCategory.MATH_PHRASING),
        "squared" to VocabMeta("skwaird", "/skweərd/", WordRole.MATH_TERM, "pangkat dua (x^2)", "Wajib bunyikan akhiran '-d' agar jelas berbeda dari 'square'.", PhonemeCategory.FINAL_CLUSTER),
        "root" to VocabMeta("root", "/ruːt/", WordRole.MATH_TERM, "akar", "Vokal 'oo' panjang dan akhiran 't' jelas.", PhonemeCategory.VOWEL_TENSE),
        "roots" to VocabMeta("roots", "/ruːts/", WordRole.MATH_TERM, "akar-akar", "Bunyikan klaster akhir '-ts' dengan jelas.", PhonemeCategory.FINAL_CLUSTER),
        "extraneous" to VocabMeta("ik-STRAY-nee-uhs", "/ɪkˈstreɪ.ni.əs/", WordRole.MATH_TERM, "akar palsu / tidak memenuhi", "4 suku kata: ik-STRAY-nee-uhs (tekan STRAY).", PhonemeCategory.WORD_STRESS),
        "constraint" to VocabMeta("kuhn-STRAYNT", "/kənˈstreɪnt/", WordRole.MATH_TERM, "syarat batas", "Akhiri dengan '-nt' jelas, tekan STRAYNT.", PhonemeCategory.FINAL_CLUSTER),
        "domain" to VocabMeta("doh-MAYN", "/doʊˈmeɪn/", WordRole.MATH_TERM, "daerah asal / domain", "Tekan suku kedua 'MAYN', bukan 'DO-main'.", PhonemeCategory.WORD_STRESS),
        "derivative" to VocabMeta("dih-RIV-uh-tiv", "/dɪˈrɪv.ə.tɪv/", WordRole.MATH_TERM, "turunan", "Dua bunyi /v/ bergetar (bibir bawah di gigi atas), tekan RIV.", PhonemeCategory.V_F_CONTRAST),
        "integral" to VocabMeta("IN-tih-gruhl", "/ˈɪn.tɪ.ɡrəl/", WordRole.MATH_TERM, "integral", "Tekan suku PERTAMA 'IN-tih-gruhl' (bukan in-TE-gral).", PhonemeCategory.WORD_STRESS),
        "quadratic" to VocabMeta("kwod-RAT-ik", "/kwɒdˈræt.ɪk/", WordRole.MATH_TERM, "kuadratik", "Tekan 'RAT', awalan 'kwod-' bukan 'ku-ad-ra-tik'.", PhonemeCategory.WORD_STRESS),
        "discriminant" to VocabMeta("dih-SKRIM-ih-nuhnt", "/dɪˈskrɪm.ɪ.nənt/", WordRole.MATH_TERM, "diskriminan (b^2-4ac)", "Tekan 'SKRIM', jaga akhiran '-nt'.", PhonemeCategory.WORD_STRESS),
        "coefficient" to VocabMeta("koh-ih-FISH-uhnt", "/ˌkoʊ.ɪˈfɪʃ.ənt/", WordRole.MATH_TERM, "koefisien", "Tekan 'FISH' (bunyi 'sy'), akhiran '-nt'.", PhonemeCategory.WORD_STRESS),
        "theorem" to VocabMeta("THEE-uh-ruhm", "/ˈθɪə.rəm/", WordRole.MATH_TERM, "teorema", "Mulai dengan /θ/ (lidah di gigi atas), bukan 'teorem'.", PhonemeCategory.TH_SOUND),
        "inverse" to VocabMeta("IN-vurs", "/ˈɪn.vɜːrs/", WordRole.MATH_TERM, "kebalikan / invers", "Getarkan bunyi /v/ dan akhiran '-rs'.", PhonemeCategory.V_F_CONTRAST),
        "variable" to VocabMeta("VAIR-ee-uh-buhl", "/ˈveə.ri.ə.bəl/", WordRole.MATH_TERM, "variabel", "Awali dengan /v/ bergetar (bukan 'fariabel').", PhonemeCategory.V_F_CONTRAST),
        "equals" to VocabMeta("EE-kwuhlz", "/ˈiː.kwəlz/", WordRole.MATH_TERM, "sama dengan (=)", "Vokal 'EE' panjang + akhiran '-z' jelas.", PhonemeCategory.FINAL_CLUSTER, listOf("=")),
        "greater" to VocabMeta("GRAY-ter", "/ˈɡreɪ.tər/", WordRole.MATH_TERM, "lebih besar (>)", "Vokal 'AY' seperti 'great'.", PhonemeCategory.MATH_PHRASING, listOf(">")),
        "negative" to VocabMeta("NEG-uh-tiv", "/ˈneɡ.ə.tɪv/", WordRole.MATH_TERM, "negatif (-)", "Tekan NEG, akhiri dengan /v/ bergetar.", PhonemeCategory.V_F_CONTRAST, listOf("minus", "-")),
        "non-negative" to VocabMeta("non-NEG-uh-tiv", "/ˌnɒnˈneɡ.ə.tɪv/", WordRole.MATH_TERM, "tak negatif (>= 0)", "Ucapkan penuh 'non-NEG-uh-tiv'.", PhonemeCategory.V_F_CONTRAST, listOf("nonnegative")),
        "substitute" to VocabMeta("SUB-stih-tyoot", "/ˈsʌb.stɪ.tjuːt/", WordRole.MATH_TERM, "substitusikan", "Tekan suku pertama 'SUB'.", PhonemeCategory.WORD_STRESS),
        "substituting" to VocabMeta("SUB-stih-tyoo-ting", "/ˈsʌb.stɪ.tjuː.tɪŋ/", WordRole.MATH_TERM, "mensubstitusikan", "Jaga ritme SUB-stih-tyoo-ting tanpa terputus.", PhonemeCategory.WORD_STRESS),
        "expanding" to VocabMeta("ik-SPAN-ding", "/ɪkˈspæn.dɪŋ/", WordRole.MATH_TERM, "menjabarkan", "Tekan SPAN dengan vokal 'a' terbuka.", PhonemeCategory.WORD_STRESS),
        "factors" to VocabMeta("FAK-terz", "/ˈfæk.tərz/", WordRole.MATH_TERM, "memfaktorkan / faktor", "Mulai /f/ (bukan 'p'), akhiri '-z'.", PhonemeCategory.FINAL_CLUSTER),
        "eigenvalues" to VocabMeta("EYE-guhn-val-yooz", "/ˈaɪ.ɡən.væl.juːz/", WordRole.MATH_TERM, "nilai eigen", "Awali 'EYE' (seperti 'eye'), bukan 'ei-gen', lalu /v/ pada 'val'.", PhonemeCategory.MATH_PHRASING),
        "matrix" to VocabMeta("MAY-triks", "/ˈmeɪ.trɪks/", WordRole.MATH_TERM, "matriks", "Vokal 'MAY' (bukan 'ma-triks'), akhiran '-ks'.", PhonemeCategory.FINAL_CLUSTER),
        "variance" to VocabMeta("VAIR-ee-uhns", "/ˈveə.ri.əns/", WordRole.MATH_TERM, "variansi", "Awali /v/ bergetar, akhiri '-ns'.", PhonemeCategory.V_F_CONTRAST),
        "posterior" to VocabMeta("po-STEER-ee-er", "/pɒˈstɪə.ri.ər/", WordRole.MATH_TERM, "probabilitas posterior", "Tekan STEER dengan jelas.", PhonemeCategory.WORD_STRESS),
        "velocity" to VocabMeta("vuh-LOS-ih-tee", "/vəˈlɒs.ə.ti/", WordRole.MATH_TERM, "kecepatan (vektor)", "Awali /v/ bergetar, tekan LOS.", PhonemeCategory.V_F_CONTRAST),
        "equilibrium" to VocabMeta("ee-kwih-LIB-ree-uhm", "/ˌiː.kwɪˈlɪb.ri.əm/", WordRole.MATH_TERM, "kesetimbangan", "Tekan LIB di tengah.", PhonemeCategory.WORD_STRESS),
        "momentum" to VocabMeta("moh-MEN-tuhm", "/moʊˈmen.təm/", WordRole.MATH_TERM, "momentum", "Tekan MEN di suku kedua.", PhonemeCategory.WORD_STRESS),
        "trajectory" to VocabMeta("truh-JEK-tuh-ree", "/trəˈdʒek.tər.i/", WordRole.MATH_TERM, "lintasan", "Tekan JEK, jangan terlalu lambat di suku akhir.", PhonemeCategory.WORD_STRESS),
        "autonomous" to VocabMeta("aw-TON-uh-muhs", "/ɔːˈtɒn.ə.məs/", WordRole.MATH_TERM, "otonom", "Tekan TON ('aw-TON-uh-muhs'), bukan 'au-to-no-mus'.", PhonemeCategory.WORD_STRESS),
        "perception" to VocabMeta("per-SEP-shuhn", "/pərˈsep.ʃən/", WordRole.MATH_TERM, "persepsi (robotika/CV)", "Tekan SEP, akhiran '-shuhn'.", PhonemeCategory.WORD_STRESS),
        "calibration" to VocabMeta("kal-ih-BRAY-shuhn", "/ˌkæl.ɪˈbreɪ.ʃən/", WordRole.MATH_TERM, "kalibrasi", "Tekan BRAY sebelum '-shuhn'.", PhonemeCategory.WORD_STRESS),
        "latency" to VocabMeta("LAY-tuhn-see", "/ˈleɪ.tən.si/", WordRole.MATH_TERM, "latensi / jeda komputasi", "Mulai 'LAY', bukan 'la-ten-si'.", PhonemeCategory.WORD_STRESS),
        "algorithm" to VocabMeta("AL-guh-rih-thuhm", "/ˈæl.ɡə.rɪ.ðəm/", WordRole.MATH_TERM, "algoritma", "Tekan AL, bunyikan /ð/ halus di '-thuhm'.", PhonemeCategory.TH_SOUND),

        // Connectors & Discourse Markers (B2/C1)
        "first" to VocabMeta("furst", "/fɜːrst/", WordRole.CONNECTOR, "pertama-tama", "Bunyikan akhiran '-st' jelas, awalan /f/.", PhonemeCategory.FINAL_CLUSTER, listOf("firstly", "1st")),
        "therefore" to VocabMeta("THAIR-for", "/ˈðeə.fɔːr/", WordRole.CONNECTOR, "oleh karena itu", "Awali dengan /ð/ bergetar (lidah di gigi atas), bukan 'derefor'.", PhonemeCategory.TH_SOUND),
        "consequently" to VocabMeta("KON-sih-kwuhnt-lee", "/ˈkɒn.sɪ.kwənt.li/", WordRole.CONNECTOR, "akibatnya (Band 7.5+)", "Tekan KON, ucapkan '-kwuhnt-' rapi.", PhonemeCategory.WORD_STRESS),
        "however" to VocabMeta("how-EV-er", "/haʊˈev.ər/", WordRole.CONNECTOR, "namun demikian", "Bunyikan /v/ bergetar di tengah, tekan EV.", PhonemeCategory.V_F_CONTRAST),
        "although" to VocabMeta("awl-THOH", "/ɔːlˈðoʊ/", WordRole.CONNECTOR, "meskipun", "Bunyi /ð/ bergetar di tengah, akhiri 'oh' bulat (jangan bunyikan 'gh').", PhonemeCategory.TH_SOUND),
        "whereas" to VocabMeta("wair-AZ", "/weəˈræz/", WordRole.CONNECTOR, "sedangkan (kontras)", "Tekan AZ dengan akhir '-z' bergetar.", PhonemeCategory.FINAL_CLUSTER),
        "nevertheless" to VocabMeta("nev-er-thuh-LES", "/ˌnev.ər.ðəˈles/", WordRole.CONNECTOR, "meskipun begitu (C1)", "Gabungkan /v/ pada 'nev' + /ð/ pada 'thuh' + tekan LES.", PhonemeCategory.TH_SOUND),
        "primarily" to VocabMeta("pry-MAIR-ih-lee", "/praɪˈmeə.rɪ.li/", WordRole.CONNECTOR, "terutama", "Mulai 'pry-', tekan MAIR.", PhonemeCategory.WORD_STRESS),
        "moreover" to VocabMeta("mor-OH-ver", "/mɔːrˈoʊ.vər/", WordRole.CONNECTOR, "selain itu", "Bunyikan /v/ bergetar di suku akhir.", PhonemeCategory.V_F_CONTRAST),
        "specifically" to VocabMeta("spuh-SIF-ik-lee", "/spəˈsɪf.ɪk.li/", WordRole.CONNECTOR, "secara spesifik", "Tekan SIF, cukup 4 suku kata (spuh-SIF-ik-lee).", PhonemeCategory.WORD_STRESS),
        "initially" to VocabMeta("ih-NISH-uh-lee", "/ɪˈnɪʃ.əl.i/", WordRole.CONNECTOR, "pada awalnya", "Tekan NISH dengan bunyi 'sy'.", PhonemeCategory.WORD_STRESS),
        "ultimately" to VocabMeta("UL-tih-muht-lee", "/ˈʌl.tɪ.mət.li/", WordRole.CONNECTOR, "pada akhirnya", "Tekan UL di suku pertama.", PhonemeCategory.WORD_STRESS),

        // High-Value B2/C1 Academic & IELTS Vocab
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
        "three" to VocabMeta("three", "/θriː/", WordRole.MATH_TERM, "tiga (3)", "Awali /θ/ (lidah di gigi atas) + r, jangan jadi 'tree'.", PhonemeCategory.TH_SOUND, listOf("3")),
        "both" to VocabMeta("bohth", "/boʊθ/", WordRole.VOCAB_KEY, "keduanya", "Akhiri dengan hembusan /θ/ di gigi atas, jangan jadi 'boat'.", PhonemeCategory.TH_SOUND),
        "through" to VocabMeta("throo", "/θruː/", WordRole.VOCAB_KEY, "melalui", "Mulai /θ/ + r, akhiri 'oo' panjang.", PhonemeCategory.TH_SOUND),
        "method" to VocabMeta("METH-uhd", "/ˈmeθ.əd/", WordRole.VOCAB_KEY, "metode", "Bunyikan /θ/ di tengah, akhiri '-d'.", PhonemeCategory.TH_SOUND),
        "two" to VocabMeta("too", "/tuː/", WordRole.MATH_TERM, "dua (2)", "Vokal panjang 'oo'.", PhonemeCategory.MATH_PHRASING, listOf("2", "to", "too")),
        "four" to VocabMeta("for", "/fɔːr/", WordRole.MATH_TERM, "empat (4)", "Bunyikan /f/ jelas.", PhonemeCategory.MATH_PHRASING, listOf("4", "for")),
        "five" to VocabMeta("fyv", "/faɪv/", WordRole.MATH_TERM, "lima (5)", "Mulai /f/, akhiri /v/ bergetar.", PhonemeCategory.V_F_CONTRAST, listOf("5")),
        "seven" to VocabMeta("SEV-uhn", "/ˈsev.ən/", WordRole.MATH_TERM, "tujuh (7)", "Bunyikan /v/ bergetar di tengah.", PhonemeCategory.V_F_CONTRAST, listOf("7")),
        "eighteen" to VocabMeta("ay-TEEN", "/ˌeɪˈtiːn/", WordRole.MATH_TERM, "delapan belas (18)", "Tekan TEEN dengan vokal panjang.", PhonemeCategory.VOWEL_TENSE, listOf("18")),
        "zero" to VocabMeta("ZEER-oh", "/ˈzɪə.roʊ/", WordRole.MATH_TERM, "nol (0)", "Awali /z/ bergetar.", PhonemeCategory.MATH_PHRASING, listOf("0")),
        "thirty" to VocabMeta("THUR-tee", "/ˈθɜːr.ti/", WordRole.MATH_TERM, "tiga puluh (30)", "Awali /θ/ (lidah di gigi atas), bukan 'tirty'.", PhonemeCategory.TH_SOUND, listOf("30")),
        "percent" to VocabMeta("per-SENT", "/pərˈsent/", WordRole.MATH_TERM, "persen (%)", "Tekan SENT, akhiri '-nt'.", PhonemeCategory.FINAL_CLUSTER, listOf("%"))
    )

    private fun buildSentence(
        id: String,
        track: PronunciationTrack,
        stepTag: String,
        patternStructure: String,
        patternExplainId: String,
        text: String,
        displayFormula: String? = null,
        cefrLevel: String = "B2"
    ): PronunciationSentence {
        val rawTokens = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val specs = rawTokens.map { raw ->
            val norm = normalizeWord(raw)
            val meta = vocabDictionary[norm]
            val autoCat = meta?.cat ?: inferPhonemeCategory(norm)
            val autoTip = meta?.tip?.ifBlank { autoCat.quickTip } ?: autoCat.quickTip
            val numVariant = numberCanonical.entries.firstOrNull { it.value == norm }?.key
            val variants = buildList {
                if (meta != null) addAll(meta.variants)
                if (numVariant != null) add(numVariant)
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
            stepTag = stepTag,
            patternStructure = patternStructure,
            patternExplainId = patternExplainId,
            displayFormula = displayFormula,
            cefrLevel = cefrLevel,
            words = specs
        )
    }

    val allSentences: List<PronunciationSentence> = listOf(
        // ==================== TRACK 1: ORAL MATH & PHYSICS (10 SENTENCES) ====================
        buildSentence(
            id = "om_s1_domain",
            track = PronunciationTrack.ORAL_MATH,
            stepTag = "Step 1 · Framing & Domain",
            patternStructure = "[First] + [First-Principle Rule] + [Domain Constraint]",
            patternExplainId = "Pola wajib pembuka Oral Math: sebut syarat batas sebelum menghitung agar pewawancara melihat ketelitianmu.",
            displayFormula = "sqrt(x + 18) = x - 2  =>  x >= 2",
            cefrLevel = "B2",
            text = "First, because a square root is always non-negative, we must lock the domain constraint x greater than or equal to two."
        ),
        buildSentence(
            id = "om_s2_law",
            track = PronunciationTrack.ORAL_MATH,
            stepTag = "Step 2 · Memilih Hukum / Metode",
            patternStructure = "[Next] + [Action Verb] + [Because + Inverse Principle]",
            patternExplainId = "Jelaskan MENGAPA kamu memilih metode tersebut menggunakan 'because' (first-principles), bukan cuma bilang 'we square it'.",
            displayFormula = "(sqrt(x + 18))^2 = (x - 2)^2",
            cefrLevel = "B2",
            text = "Next, I square both sides of the equation because squaring is the inverse method to remove a radical."
        ),
        buildSentence(
            id = "om_s3_algebra",
            track = PronunciationTrack.ORAL_MATH,
            stepTag = "Step 3 · Eksekusi Aljabar",
            patternStructure = "[Expanding...] + [yields + Quadratic] + [which factors into]",
            patternExplainId = "Gunakan kata kerja akademik 'expanding', 'yields', dan 'factors' supaya langkah hitunganmu mengalir mulus.",
            displayFormula = "x^2 - 5x - 14 = (x - 7)(x + 2) = 0",
            cefrLevel = "B2",
            text = "Expanding the right side yields x squared minus five x minus fourteen equals zero, which factors into two candidate roots."
        ),
        buildSentence(
            id = "om_s4_verify",
            track = PronunciationTrack.ORAL_MATH,
            stepTag = "Step 4 · Uji Akar Palsu & Simpul",
            patternStructure = "[Substituting back] + [Reject Extraneous] + [Therefore + Final]",
            patternExplainId = "Tutup setiap soal matematika dengan uji balik dan kata 'therefore' agar terdengar tegas dan meyakinkan.",
            displayFormula = "x = -2 (extraneous),  x = 7 (valid)",
            cefrLevel = "B2+",
            text = "Substituting negative two back reveals an extraneous root; therefore, the only valid solution is seven."
        ),
        buildSentence(
            id = "om_s5_calc",
            track = PronunciationTrack.ORAL_MATH,
            stepTag = "Kalkulus · Turunan & Optimasi",
            patternStructure = "[To find...] + [Take Derivative] + [Set Equals Zero]",
            patternExplainId = "Pola standar menjelaskan soal turunan/maksimum-minimum di tes lisan universitas luar negeri.",
            displayFormula = "f'(x) = 0  =>  critical point",
            cefrLevel = "B2+",
            text = "To find the local minimum, I compute the first derivative with respect to x and verify where it equals zero."
        ),
        buildSentence(
            id = "om_s6_discriminant",
            track = PronunciationTrack.ORAL_MATH,
            stepTag = "Aljabar · Diskriminan Kuadrat",
            patternStructure = "[By checking] + [Discriminant Rule] + [Conclusion]",
            patternExplainId = "Latih pengucapan 3 kata berat sekaligus: 'quadratic', 'discriminant', dan 'coefficient'.",
            displayFormula = "D = b^2 - 4ac > 0",
            cefrLevel = "B2+",
            text = "By checking the discriminant of this quadratic equation, each coefficient confirms there are two distinct real roots."
        ),
        buildSentence(
            id = "om_s7_linalg",
            track = PronunciationTrack.ORAL_MATH,
            stepTag = "Aljabar Linear · Eigenvalues",
            patternStructure = "[For any Matrix] + [Theorem Property] + [Verification]",
            patternExplainId = "Pola menjelaskan sifat matriks untuk interview jurusan Robotics / Perception / CS.",
            displayFormula = "tr(A) = lambda_1 + lambda_2",
            cefrLevel = "C1",
            text = "For any square matrix, the sum of its eigenvalues equals the trace, which provides a reliable sanity check."
        ),
        buildSentence(
            id = "om_s8_physics",
            track = PronunciationTrack.ORAL_MATH,
            stepTag = "Fisika · Kekekalan & Satuan SI",
            patternStructure = "[Before computing] + [Conservation Law] + [Consequently]",
            patternExplainId = "Tunjukkan kebiasaan insinyur: kunci satuan SI dan hukum kekekalan sebelum substitusi angka.",
            displayFormula = "p_initial = p_final  (kg*m/s)",
            cefrLevel = "B2+",
            text = "Before substituting numbers, I convert every variable into SI units; consequently, conservation of momentum yields the final velocity."
        ),
        buildSentence(
            id = "om_s9_bayes",
            track = PronunciationTrack.ORAL_MATH,
            stepTag = "Probabilitas · Bayes & Sensor",
            patternStructure = "[Applying Bayes Theorem] + [Because] + [Posterior Result]",
            patternExplainId = "Latih pengucapan 'theorem', 'posterior', dan 'variance' dengan ritme tenang.",
            displayFormula = "P(R|+) = TP / (TP + FP)",
            cefrLevel = "C1",
            text = "Applying Bayes theorem adjusts the posterior probability because combining two sensors significantly reduces total variance."
        ),
        buildSentence(
            id = "om_s10_integral",
            track = PronunciationTrack.ORAL_MATH,
            stepTag = "Kalkulus · Integral & Luas",
            patternStructure = "[Evaluating] + [Definite Integral] + [Gives Exact Area]",
            patternExplainId = "Latih tekanan suku kata pertama pada 'IN-te-gral' dan akhiran '-s' pada 'equals'.",
            displayFormula = "Integral_0^3 f(x) dx",
            cefrLevel = "B2",
            text = "Evaluating the definite integral from zero to three gives the exact area beneath the curve."
        ),

        // ==================== TRACK 2: IELTS SPEAKING PART 1 (6 SENTENCES) ====================
        buildSentence(
            id = "p1_s1_direct",
            track = PronunciationTrack.IELTS_P1,
            stepTag = "Part 1 · Bagian 1: Jawaban Langsung",
            patternStructure = "[Adverb Opener] + [Direct Stance] + [Specific Habit]",
            patternExplainId = "Hindari menjawab cuma 'Yes, I like it'. Buka dengan adverb alami seperti 'genuinely' untuk langsung naik ke Band 7.",
            cefrLevel = "B2",
            text = "Actually, I genuinely enjoy studying mathematics in the morning when my mind feels fresh and focused."
        ),
        buildSentence(
            id = "p1_s2_reason",
            track = PronunciationTrack.IELTS_P1,
            stepTag = "Part 1 · Bagian 2: Alasan Spesifik",
            patternStructure = "[Primarily because] + [Mechanism] + [Rather than]",
            patternExplainId = "Sambungkan alasan dengan 'primarily because' lalu kontras 'rather than' untuk menunjukkan struktur kalimat kompleks.",
            cefrLevel = "B2",
            text = "That is primarily because solving equations builds logical intuition rather than forcing me to memorize formulas."
        ),
        buildSentence(
            id = "p1_s3_example",
            track = PronunciationTrack.IELTS_P1,
            stepTag = "Part 1 · Bagian 3: Contoh Konkret",
            patternStructure = "[Specifically] + [Recent Action] + [Outcome]",
            patternExplainId = "Beri 1 bukti nyata singkat supaya jawaban Part 1 tidak terasa klise atau terlalu pendek.",
            cefrLevel = "B2",
            text = "Specifically, last week I wrote a small Python script to verify how a sensor filter responds to noise."
        ),
        buildSentence(
            id = "p1_s4_contrast",
            track = PronunciationTrack.IELTS_P1,
            stepTag = "Part 1 · Kontras Dulu vs Sekarang",
            patternStructure = "[Although + Past] + [Nowadays + Present]",
            patternExplainId = "Menggabungkan Past & Present dalam 1 kalimat dengan 'although' langsung mengangkat nilai Grammar IELTS.",
            cefrLevel = "B2+",
            text = "Although I initially struggled with speaking fluently, nowadays I practice academic patterns every single day."
        ),
        buildSentence(
            id = "p1_s5_tech",
            track = PronunciationTrack.IELTS_P1,
            stepTag = "Part 1 · Teknologi & Kebiasaan",
            patternStructure = "[Balance Claim] + [However + Discipline]",
            patternExplainId = "Latih pengucapan 'however' (/v/ jelas) dan 'mitigate' (B2/C1 vocab).",
            cefrLevel = "B2+",
            text = "Digital tools are incredibly helpful for research; however, strict habits are essential to mitigate social media distractions."
        ),
        buildSentence(
            id = "p1_s6_study",
            track = PronunciationTrack.IELTS_P1,
            stepTag = "Part 1 · Lingkungan Belajar",
            patternStructure = "[Preference] + [Whereas + Contrast]",
            patternExplainId = "Gunakan 'whereas' untuk membandingkan dua situasi secara natural di IELTS Part 1.",
            cefrLevel = "B2",
            text = "I prefer working in a quiet library, whereas noisy cafes usually break my concentration during complex proofs."
        ),

        // ==================== TRACK 3: IELTS SPEAKING PART 2 CUE CARD (5 SENTENCES) ====================
        buildSentence(
            id = "p2_s1_object",
            track = PronunciationTrack.IELTS_P2,
            stepTag = "Part 2 · Bagian 1: Hook Objek",
            patternStructure = "[I would like to talk about] + [Concrete Object] + [Which is]",
            patternExplainId = "Pembuka 10 detik pertama Cue Card: langsung sebut objek spesifik tanpa berputar-putar.",
            cefrLevel = "B2",
            text = "I would like to talk about a lightweight trajectory simulator I built, which models an autonomous drone in real time."
        ),
        buildSentence(
            id = "p2_s2_origin",
            track = PronunciationTrack.IELTS_P2,
            stepTag = "Part 2 · Bagian 2: Awal Mula (Past)",
            patternStructure = "[Initially] + [Time Anchor] + [Past Trigger]",
            patternExplainId = "Gunakan Past Tense konsisten + penanda waktu untuk menceritakan kapan kamu mulai tertarik.",
            cefrLevel = "B2",
            text = "Initially, I started working on this project about a year ago when I noticed how sensor drift affects navigation."
        ),
        buildSentence(
            id = "p2_s3_why1",
            track = PronunciationTrack.IELTS_P2,
            stepTag = "Part 2 · Bagian 3A: Alasan Pertama",
            patternStructure = "[What fascinates me most is] + [Core Reason]",
            patternExplainId = "Struktur 'What fascinates me most is...' (cleft sentence) adalah ciri khas pembicara Band 7.5-8.0.",
            cefrLevel = "B2+",
            text = "What fascinates me most is how abstract linear algebra suddenly turns into reliable physical motion on screen."
        ),
        buildSentence(
            id = "p2_s4_why2",
            track = PronunciationTrack.IELTS_P2,
            stepTag = "Part 2 · Bagian 3B: Alasan Kedua",
            patternStructure = "[Moreover] + [Second Angle] + [Skill Gained]",
            patternExplainId = "Punya 2 sudut alasan membuatmu mudah bicara 2 menit penuh di Part 2 tanpa kehabisan ide.",
            cefrLevel = "B2+",
            text = "Moreover, debugging the calibration equations taught me to test every assumption systematically through clear metrics."
        ),
        buildSentence(
            id = "p2_s5_impact",
            track = PronunciationTrack.IELTS_P2,
            stepTag = "Part 2 · Bagian 4: Dampak & Masa Depan",
            patternStructure = "[Ultimately] + [Present Impact] + [Future Goal]",
            patternExplainId = "Penutup reflektif menyatukan Past -> Present -> Future dalam satu pidato utuh.",
            cefrLevel = "C1",
            text = "Ultimately, this experience shaped my academic direction, and I hope to contribute to perception robotics during my undergraduate degree."
        ),

        // ==================== TRACK 4: IELTS PART 3 & SCHOLARSHIP INTERVIEW (6 SENTENCES) ====================
        buildSentence(
            id = "int_s1_stance",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            stepTag = "Interview · Bagian 1: Posisi Teknis",
            patternStructure = "[From an engineering perspective] + [Thesis Claim]",
            patternExplainId = "Pembuka tegas untuk pertanyaan abstrak Part 3 maupun wawancara profesor beasiswa.",
            cefrLevel = "C1",
            text = "From an engineering perspective, the long-term benefits of autonomous perception strongly outweigh the initial development costs."
        ),
        buildSentence(
            id = "int_s2_bottleneck",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            stepTag = "Interview · Bagian 2: Bottleneck & Tradeoff",
            patternStructure = "[The main bottleneck] + [Whereas + Tradeoff]",
            patternExplainId = "Menyebutkan tradeoff secara jujur menunjukkan kematangan berpikir level peneliti.",
            cefrLevel = "C1",
            text = "The main bottleneck is real-time latency under noisy lighting, whereas heavier deep learning models exceed embedded memory limits."
        ),
        buildSentence(
            id = "int_s3_action",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            stepTag = "Interview · Bagian 3: Aksi & Metrik",
            patternStructure = "[Consequently] + [Method Implemented] + [Quantified Gain]",
            patternExplainId = "Pola STAR-Engineering: sebutkan metode + angka persen/ms terukur.",
            cefrLevel = "C1",
            text = "Consequently, we redesigned the fusion algorithm and reduced trajectory error by thirty percent without increasing latency."
        ),
        buildSentence(
            id = "int_s4_concession",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            stepTag = "Part 3 · Concession + Rebuttal",
            patternStructure = "[Although + Counterpoint] + [Nevertheless + Rebuttal]",
            patternExplainId = "Pola argumen tertinggi di IELTS Part 3: akui sisi lawan dulu, lalu balikkan dengan 'nevertheless'.",
            cefrLevel = "C1",
            text = "Although strict safety validation slows early deployment, nevertheless rigorous testing is essential to guarantee public trust."
        ),
        buildSentence(
            id = "int_s5_feasibility",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            stepTag = "Interview · Kelayakan & Evaluasi",
            patternStructure = "[To verify feasibility] + [Controlled Test] + [Evidence]",
            patternExplainId = "Latih pengucapan 3 kata akademik penting: 'verify', 'feasibility', dan 'equilibrium'.",
            cefrLevel = "C1",
            text = "To verify practical feasibility, we simulated three extreme scenarios until the control loop reached stable equilibrium."
        ),
        buildSentence(
            id = "int_s6_fit",
            track = PronunciationTrack.IELTS_P3_INTERVIEW,
            stepTag = "Interview · Bagian 4: Visi & Lab Fit",
            patternStructure = "[Combining A and B] + [Prepared me to contribute]",
            patternExplainId = "Kalimat penutup pamungkas untuk pertanyaan 'Why this university / scholarship?'.",
            cefrLevel = "C1",
            text = "Combining strong mathematical foundations with hands-on sensor projects has prepared me to contribute directly to your research laboratory."
        )
    )

    fun sentencesForTrack(track: PronunciationTrack, dna: PronunciationDnaState = PronunciationDnaState()): List<PronunciationSentence> {
        if (track != PronunciationTrack.TROUBLE_REVIEW) {
            return allSentences.filter { it.track == track }
        }
        val activeTrouble = dna.activeTroubleWords().map { it.word }.toSet()
        if (activeTrouble.isEmpty()) {
            // Default starter set for Indonesian speakers: high-impact /th/, /v/, and Oral Math terms
            return listOf(allSentences[0], allSentences[3], allSentences[10], allSentences[21])
        }
        val matched = allSentences
            .map { s -> s to s.words.count { it.normalizedTarget in activeTrouble } }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
        return matched.ifEmpty { listOf(allSentences[0], allSentences[3], allSentences[10]) }
    }

    fun normalizeWord(raw: String): String {
        val cleaned = raw.lowercase()
            .replace("’", "'")
            .replace(Regex("^[^a-z0-9%>=<+-]+|[^a-z0-9%]+$"), "")
            .trim()
        return numberCanonical[cleaned] ?: cleaned
    }

    /**
     * Expands spoken ASR text into normalized tokens while stripping fillers (uh/um/hmm)
     * and recording them separately so thinking fillers never break word alignment.
     */
    fun tokenizeSpokenText(rawText: String): Pair<List<String>, List<String>> {
        val expanded = rawText.lowercase()
            .replace("’", "'")
            .replace("x^2", "x squared")
            .replace("x²", "x squared")
            .replace(">=", "greater than or equal to")
            .replace("≥", "greater than or equal to")
            .replace("=", " equals ")
            .replace("%", " percent ")
            .replace("-", " ")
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
     * Windowed Monotonic Aligner + 3-Tier Indonesian-English Phonetic Grader.
     * - Preserves `lockedPrefixStates` (already green words before a SpeechRecognizer pause/rearm).
     * - Supports `strictWordByWord = false` ("Alir Terus" with +1..+3 lookahead) and `true` ("Ketat per Kata").
     */
    fun alignLiveTranscript(
        sentence: PronunciationSentence,
        primarySpokenText: String,
        nBestHypotheses: List<String> = emptyList(),
        finalConfidence: Float? = null,
        strictWordByWord: Boolean = false,
        lockedStates: Map<Int, AlignedWordState> = emptyMap(),
        skippedIndices: Set<Int> = emptySet(),
        isFinalPass: Boolean = false
    ): LiveAlignmentResult {
        val targets = sentence.words
        if (targets.isEmpty()) {
            return LiveAlignmentResult(emptyList(), 0, 0, 0, 0, 0, 0, emptyList(), true)
        }

        val (spokenTokens, fillers) = tokenizeSpokenText(primarySpokenText)
        val nBestTokenSets: List<Set<String>> = nBestHypotheses.drop(1).map { hyp ->
            tokenizeSpokenText(hyp).first.toSet()
        }

        val states = Array(targets.size) { idx ->
            lockedStates[idx] ?: if (idx in skippedIndices) {
                AlignedWordState(idx, targets[idx], WordMatchStatus.WRONG, "", "Dilewati")
            } else {
                AlignedWordState(idx, targets[idx], WordMatchStatus.PENDING)
            }
        }

        // Helper to match a single token OR a 2-token spoken split for hyphenated targets (e.g. "non-negative" <-> "non" + "negative")
        fun gradeAt(target: PronunciationWordSpec, tokenIdx: Int): Triple<WordMatchStatus, String, Int> {
            val single = spokenTokens[tokenIdx]
            if (target.normalizedTarget.contains("-") && tokenIdx + 1 < spokenTokens.size) {
                val joinedHyphen = "$single-${spokenTokens[tokenIdx + 1]}"
                val joinedGrade = gradeSingleWord(target, joinedHyphen, nBestTokenSets, finalConfidence)
                if (joinedGrade.first == WordMatchStatus.CORRECT || joinedGrade.first == WordMatchStatus.CLOSE) {
                    return Triple(joinedGrade.first, joinedGrade.second, 2)
                }
            }
            val singleGrade = gradeSingleWord(target, single, nBestTokenSets, finalConfidence)
            return Triple(singleGrade.first, singleGrade.second, 1)
        }

        // Start matching from the first unlocked, non-skipped word
        var tIdx = states.indexOfFirst { it.status == WordMatchStatus.PENDING || it.status == WordMatchStatus.ACTIVE }
        if (tIdx < 0) tIdx = targets.size

        // Skip spoken tokens that already matched locked prefix words so re-emitted partial text doesn't misalign
        var sIdx = 0
        if (tIdx > 0 && spokenTokens.isNotEmpty()) {
            var lockedCursor = 0
            while (lockedCursor < tIdx && sIdx < spokenTokens.size) {
                val (st, _, consumed) = gradeAt(targets[lockedCursor], sIdx)
                if (st == WordMatchStatus.CORRECT || st == WordMatchStatus.CLOSE) {
                    lockedCursor++
                    sIdx += consumed
                } else {
                    break
                }
            }
        }

        while (tIdx < targets.size && sIdx < spokenTokens.size) {
            if (tIdx in skippedIndices) {
                tIdx++
                continue
            }
            if (lockedStates[tIdx]?.status == WordMatchStatus.CORRECT) {
                val (lockedMatch, _, consumed) = gradeAt(targets[tIdx], sIdx)
                if (lockedMatch == WordMatchStatus.CORRECT || lockedMatch == WordMatchStatus.CLOSE) {
                    sIdx += consumed
                }
                tIdx++
                continue
            }
            val target = targets[tIdx]
            val (status, note, consumed) = gradeAt(target, sIdx)
            val spoken = if (consumed == 2) "${spokenTokens[sIdx]}-${spokenTokens[sIdx + 1]}" else spokenTokens[sIdx]

            if (status == WordMatchStatus.CORRECT || status == WordMatchStatus.CLOSE) {
                states[tIdx] = AlignedWordState(tIdx, target, status, spoken, note)
                tIdx++
                sIdx += consumed
                continue
            }

            if (strictWordByWord) {
                // Hold cursor on current word so user sees red shake and can retry right away!
                states[tIdx] = AlignedWordState(tIdx, target, WordMatchStatus.WRONG, spoken, note)
                sIdx++
                continue
            }

            // "Alir Terus" mode: look ahead 1..3 target words to see if user skipped a word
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
                val jSpoken = if (jumpedGrade.third == 2) "${spokenTokens[sIdx]}-${spokenTokens[sIdx + 1]}" else spokenTokens[sIdx]
                states[jumpedTo] = AlignedWordState(jumpedTo, targets[jumpedTo], jumpedGrade.first, jSpoken, jumpedGrade.second)
                tIdx = jumpedTo + 1
                sIdx += jumpedGrade.third
            } else {
                // Check if user inserted an extra stray word (next spoken word matches current target)
                val nextSpokenMatchesCurrent = (sIdx + 1 < spokenTokens.size) &&
                    gradeAt(target, sIdx + 1).first != WordMatchStatus.WRONG
                if (nextSpokenMatchesCurrent) {
                    sIdx++
                } else {
                    states[tIdx] = AlignedWordState(tIdx, target, WordMatchStatus.WRONG, spoken, note)
                    tIdx++
                    sIdx++
                }
            }
        }

        // On final pass (user pressed Selesai), mark any untouched remaining words as missed if user spoke at least 1 word
        if (isFinalPass && spokenTokens.isNotEmpty() && !strictWordByWord) {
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
            return if (finalConfidence != null && finalConfidence in 0.42f..0.70f && target.length >= 5) {
                WordMatchStatus.CLOSE to "Hampir tepat (pengucapan kurang tegas): tekankan '${spec.phoneticGuide}'."
            } else {
                WordMatchStatus.CORRECT to "Tepat"
            }
        }

        // Check if target appeared in ASR N-Best hypotheses #2..#5 (strong signal of close pronunciation!)
        val inNBest = nBestSets.any { set -> target in set || spec.acceptedVariants.any { it in set } }
        if (inNBest) {
            return WordMatchStatus.CLOSE to "Hampir tepat (ASR sempat ragu dengan '$spoken'). ${spec.indonesianTip}"
        }

        // Indonesian L1 -> English L2 specific near-miss checks -> ORANGE (CLOSE) with targeted phonetic tip
        val indonesianIssue = detectIndonesianNearMiss(target, spoken)
        if (indonesianIssue != null) {
            return WordMatchStatus.CLOSE to indonesianIssue
        }

        // Phonetic skeleton + normalized Levenshtein similarity
        val sim = phoneticSimilarity(target, spoken)
        if (sim >= 0.62) {
            return WordMatchStatus.CLOSE to "Kurang tepat (terbaca '$spoken'). Coba ikuti: ${spec.phoneticGuide}."
        }

        return WordMatchStatus.WRONG to "Terbaca '$spoken', seharusnya '${spec.displayText}' (${spec.phoneticGuide})."
    }

    internal fun detectIndonesianNearMiss(target: String, spoken: String): String? {
        if (target.length < 3 || spoken.length < 2) return null

        // 1. Dropped final -s / -es / -ed / -d / -t (classic Indonesian cluster drop: equals->equal, squared->square, roots->root)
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

        // 2. /th/ -> t / d / s / z confusion (three->tree, theorem->teorem, therefore->derefore, both->boat)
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

        // 3. /v/ <-> /f/ or /p/ confusion (variable->fariable, derivative->derifative, valid->falid, verify->ferify)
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

        // 4. Same phonetic skeleton (e.g. tense/lax vowel shift or mild accent shift)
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
        val passed = wordAcc >= 75 && overall >= 72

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
            overall >= 90 -> "Lancar & presisi ($overall%)! Pengucapan istilah akademik & alur kalimatmu sangat bersih."
            passed -> "Lulus ($overall%)! Fokus poles ${trouble.take(2).joinToString(", ") { "'${it.spec.displayText}'" }} agar makin natural."
            trouble.isNotEmpty() -> {
                val top = trouble.first()
                "Belum lulus ($overall%). Ketuk kata merah/oranye seperti '${top.spec.displayText}' (${top.spec.phoneticGuide}), dengar 0.75x, lalu ulangi!"
            }
            else -> "Ucapkan kalimat dengan suara jelas dan ritme stabil."
        }

        return PronunciationSentenceResult(
            sentenceId = sentence.id,
            track = sentence.track,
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
     * Updates persistent Pronunciation DNA & Personal Trouble Words Bank after a drill attempt.
     */
    fun mergeAttemptIntoDna(
        current: PronunciationDnaState,
        sentence: PronunciationSentence,
        alignment: LiveAlignmentResult,
        result: PronunciationSentenceResult,
        nowEpoch: Long = System.currentTimeMillis()
    ): PronunciationDnaState {
        val nextCompleted = if (result.passed) current.completedSentenceIds + sentence.id else current.completedSentenceIds
        val nextTrackCounts = current.passedCountByTrack.toMutableMap()
        if (result.passed && sentence.id !in current.completedSentenceIds && sentence.track != PronunciationTrack.TROUBLE_REVIEW) {
            nextTrackCounts[sentence.track.key] = (nextTrackCounts[sentence.track.key] ?: 0) + 1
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

        return current.copy(
            completedSentenceIds = nextCompleted,
            passedCountByTrack = nextTrackCounts,
            phonemeMissCounts = nextPhonemes,
            troubleWords = troubleMap.values.sortedByDescending { it.lastSeenEpoch }.take(40),
            totalDrillsCompleted = current.totalDrillsCompleted + 1,
            bestAccuracyPercent = max(current.bestAccuracyPercent, result.wordAccuracyPercent)
        )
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
            .replace("tion", "-shuhn")
            .replace("sion", "-zhuhn")
            .replace("th", "TH")
            .replace("ee", "EE")
    }
}
