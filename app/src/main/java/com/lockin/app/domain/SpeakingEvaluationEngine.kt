package com.lockin.app.domain

import kotlin.math.roundToInt

data class SpeakingSubSkillDiagnosis(
    val code: String,
    val title: String,
    val status: String,      // "KUAT", "CUKUP", "KURANG"
    val metricLabel: String,
    val diagnosis: String,
    val howToFix: String
)

data class OralMathStepCheck(
    val stepName: String,
    val detected: Boolean,
    val evidence: String
)

data class IeltsSpeakingBands(
    val fluencyCoherence: Double,
    val lexicalResource: Double,
    val grammaticalRange: Double,
    val pronunciationDelivery: Double
)

data class SpeakingFullAudit(
    val overallScore: Int,
    val estimatedBand: Double,
    val signalQuality: String,
    val transcriptWordCount: Int,
    val detectedSpokenFillers: List<String>,
    val detectedTransitions: List<String>,
    val matchedTopicKeywords: List<String>,
    val subSkills: List<SpeakingSubSkillDiagnosis>,
    val primaryWeaknessTag: String,
    val summaryAdvice: String,
    val microInefficiencies: List<String> = emptyList(),
    val targetBandRoadmap: List<String> = emptyList(),
    val ieltsBands: IeltsSpeakingBands? = null,
    val oralMathStepChecks: List<OralMathStepCheck> = emptyList(),
    val spokenGrammarIssues: List<String> = emptyList(),
    val crossModalFindings: List<String> = emptyList()
)

/**
 * 8-Factor Speaking Audit combining raw PCM Acoustic DSP (OralDspMetrics)
 * with optional English spoken transcript analysis (from Android SpeechRecognizer or notes):
 * 1) Kejernihan & Level Mikrofon (SNR / Clipping)
 * 2) Kelancaran & Anti-Jeda Panjang (>3d / >5d)
 * 3) Anti-Filler & Anti-Terbata-bata (Akustik hmm/eee + Stumble + Transkrip um/uh/like)
 * 4) Intonasi & Penekanan Vokal (F0 Variance)
 * 5) Tempo Artikulasi (Syllables/sec & WPM)
 * 6) Struktur 3 Bagian (Pembuka -> Inti -> Penutup)
 * 7) Respons Mulai Bicara (Start Delay)
 * 8) Isi, Relevansi & Penanda Transisi Inggris (Diskursus)
 */
object SpeakingEvaluationEngine {

    private val spokenFillerPatterns = listOf(
        "uh", "uhh", "uhm", "uhmm", "um", "umm", "hmm", "hmmm", "erm", "ee", "eee", "eh", "ehh",
        "basically", "actually", "you know", "i mean", "sort of", "kind of"
    )

    private val spokenTransitions = listOf(
        "first", "firstly", "second", "secondly", "next", "then", "because", "since",
        "however", "although", "whereas", "for example", "for instance",
        "therefore", "consequently", "so that", "finally", "to conclude", "overall"
    )

    fun evaluate(
        dsp: OralDspMetrics,
        promptText: String = "",
        transcript: String = "",
        durationSeconds: Int = dsp.activeSpeechSeconds.roundToInt().coerceAtLeast(1),
        expectedNumericAnswer: Double? = null,
        solutionSteps: List<String> = emptyList()
    ): SpeakingFullAudit {
        val cleanTx = transcript.trim()
        val lowerTx = cleanTx.lowercase()
        val txWords = if (cleanTx.isBlank()) emptyList() else Regex("[a-zA-Z0-9']+").findAll(lowerTx).map { it.value }.toList()
        val txWordCount = txWords.size

        val foundFillers = if (txWordCount == 0) emptyList() else {
            spokenFillerPatterns.mapNotNull { pat ->
                val count = Regex("\\b${Regex.escape(pat)}\\b").findAll(lowerTx).count()
                if (count > 0) "$pat (${count}x)" else null
            }
        }
        val totalTxFillers = if (txWordCount == 0) 0 else {
            spokenFillerPatterns.sumOf { pat -> Regex("\\b${Regex.escape(pat)}\\b").findAll(lowerTx).count() }
        }

        val foundTransitions = if (txWordCount == 0) emptyList() else {
            spokenTransitions.filter { tr -> Regex("\\b${Regex.escape(tr)}\\b").containsMatchIn(lowerTx) }
        }

        val promptKeywords = Regex("[a-zA-Z]{4,}").findAll(promptText.lowercase())
            .map { it.value }
            .filter { it !in setOf("that", "this", "with", "from", "what", "your", "have", "about", "into", "explain", "describe", "should", "solve", "find", "calculate", "compute", "determine", "untuk", "dengan", "yang", "dari", "pada", "hitung", "tentukan", "jelaskan") }
            .distinct()
            .take(10)
            .toList()
        val matchedKeywords = if (txWordCount == 0) emptyList() else {
            promptKeywords.filter { kw -> Regex("\\b${Regex.escape(kw)}\\w*\\b").containsMatchIn(lowerTx) }
        }

        val isTooShort = !dsp.speechDetected || durationSeconds < 6 || dsp.activeSpeechSeconds < 4.5 || dsp.suggestedRating == "TOO_SHORT"

        // Verify Oral Math final answer strictly when transcript & expectedNumericAnswer are provided.
        // Require the value to appear in the final half or right after a conclusion cue (never falsely credit prompt echoes or wrong numbers).
        val oralMathAnswerChecked = expectedNumericAnswer != null && txWordCount > 0
        val oralMathAnswerMatched = if (expectedNumericAnswer != null && txWordCount > 0) {
            val normalizedTx = AnswerEvaluator.spokenMathToSymbolic(cleanTx)
            val tol = maxOf(0.05, kotlin.math.abs(expectedNumericAnswer) * 0.02)
            val parsedTail = AnswerEvaluator.parseMathNumber(cleanTx)
            val tailMatches = parsedTail != null && kotlin.math.abs(parsedTail - expectedNumericAnswer) <= tol
            val exprTokenRegex = Regex("(?:sqrt|sin|cos|tan|ln|log|abs)\\([^)]+\\)|\\(-?\\d+(?:\\.\\d+)?\\)\\^\\d+|-?\\d*(?:\\.\\d+)?\\*?pi(?:/\\d+)?|-?\\d+(?:\\.\\d+)?(?:/\\d+)?")
            val tailHalf = normalizedTx.substring((normalizedTx.length / 2).coerceAtMost(normalizedTx.length))
            val tailNumberMatches = exprTokenRegex.findAll(tailHalf).any { m ->
                val v = AnswerEvaluator.parseMathNumber(m.value)
                v != null && kotlin.math.abs(v - expectedNumericAnswer) <= tol
            }
            val cueFollowedRegex = Regex("(?i)\\b(?:answer|result|therefore|thus|so|final|solution|equals)\\b[^.\\n]{0,28}")
            val cueMatches = cueFollowedRegex.findAll(normalizedTx).toList()
            val cueNumberMatches = cueMatches.lastOrNull()?.let { seg ->
                exprTokenRegex.findAll(seg.value).any { m ->
                    val v = AnswerEvaluator.parseMathNumber(m.value)
                    v != null && kotlin.math.abs(v - expectedNumericAnswer) <= tol
                }
            } == true
            tailMatches || tailNumberMatches || cueNumberMatches
        } else true

        val snrDb = (dsp.peakRmsDb - dsp.noiseFloorDb).coerceAtLeast(0.0)
        val totalFillersAndStumbles = dsp.fillerStretchCount + dsp.stumbleCount + totalTxFillers

        val subSkills = buildList {
            // 1. Signal & Mic Clarity
            val micStatus = when {
                !dsp.speechDetected || dsp.signalQuality == "TIDAK TERDETEKSI" -> "KURANG"
                dsp.signalQuality == "CLIPPING" || dsp.signalQuality == "PELAN" || snrDb < 10.0 -> "KURANG"
                snrDb >= 16.0 -> "KUAT"
                else -> "CUKUP"
            }
            add(
                SpeakingSubSkillDiagnosis(
                    code = "SPK_SIGNAL",
                    title = "Kejernihan & Level Mikrofon",
                    status = micStatus,
                    metricLabel = "${dsp.signalQuality} · SNR ${snrDb.roundToInt()} dB",
                    diagnosis = when {
                        dsp.signalQuality == "CLIPPING" -> "Suara pecah/clipping (terlalu dekat mikrofon)."
                        dsp.signalQuality == "PELAN" -> "Volume suara pelan (puncak ${dsp.peakRmsDb.roundToInt()} dB); pewawancara daring bisa kesulitan mendengar."
                        snrDb < 12.0 -> "Suara latar ruangan cukup keras dibanding vokal (SNR ${snrDb.roundToInt()} dB)."
                        else -> "Sinyal vokal bersih (SNR ${snrDb.roundToInt()} dB), aman untuk wawancara online."
                    },
                    howToFix = if (dsp.signalQuality == "CLIPPING") "Jauhkan ponsel 15-20 cm dan bicara sedikit miring dari lubang mikrofon."
                    else "Posisikan mikrofon 12-18 cm di depan mulut dengan proyeksi suara seperti berbicara ke ruang kelas."
                )
            )

            // 2. Fluency & Long Pauses
            val pauseStatus = when {
                dsp.pausesOver5Sec > 0 -> "KURANG"
                dsp.pausesOver3Sec >= 2 -> "CUKUP"
                else -> "KUAT"
            }
            add(
                SpeakingSubSkillDiagnosis(
                    code = "SPK_LONG_PAUSE",
                    title = "Kelancaran & Anti-Jeda Panjang",
                    status = pauseStatus,
                    metricLabel = ">5d: ${dsp.pausesOver5Sec}x · maks ${"%.1f".format(dsp.longestPauseSec)}d",
                    diagnosis = when {
                        dsp.pausesOver5Sec > 0 -> "Terjadi ${dsp.pausesOver5Sec}x hening >5 detik di tengah penjelasan (maks ${"%.1f".format(dsp.longestPauseSec)}d)."
                        dsp.pausesOver3Sec > 0 -> "Ada ${dsp.pausesOver3Sec}x jeda berpikir 3-5 detik; cukup wajar tapi masih bisa diperhalus."
                        else -> "Aliran bicara lancar tanpa jeda mati panjang di tengah kalimat."
                    },
                    howToFix = "Saat butuh waktu berpikir, ucapkan jembatan aktif: 'Let me check the given constraint first...' daripada diam membeku >3 detik."
                )
            )

            // 3. Anti-Filler & Anti-Stumble
            val fillerStatus = when {
                dsp.fillerStretchCount >= 2 || dsp.stumbleCount >= 3 || totalTxFillers >= 3 -> "KURANG"
                dsp.fillerStretchCount == 1 || dsp.stumbleCount in 1..2 || totalTxFillers in 1..2 -> "CUKUP"
                else -> "KUAT"
            }
            val fillerDetail = buildList {
                if (dsp.fillerStretchCount > 0) add("gumaman datar ${dsp.fillerStretchCount}x")
                if (dsp.stumbleCount > 0) add("terbata ${dsp.stumbleCount}x")
                if (foundFillers.isNotEmpty()) add("kata filler: ${foundFillers.take(3).joinToString()}")
            }.joinToString(" · ").ifBlank { "Bersih" }
            add(
                SpeakingSubSkillDiagnosis(
                    code = "SPK_FILLER_STUMBLE",
                    title = "Anti-Filler (Hmm/Eee) & Anti-Terbata",
                    status = fillerStatus,
                    metricLabel = fillerDetail,
                    diagnosis = if (fillerStatus == "KURANG") {
                        "Terdeteksi pola filler/tersendat ($fillerDetail) yang menurunkan skor Fluency IELTS & kesan percaya diri."
                    } else if (fillerStatus == "CUKUP") {
                        "Masih ada sedikit keraguan ringan ($fillerDetail), tetapi alur tetap dapat diikuti."
                    } else {
                        "Minim gumaman panjang dan tidak terputus-putus."
                    },
                    howToFix = "Latih 'Silent Breath Reset': begitu terasa mau bilang 'hmm/eee', tutup mulut 0.5 detik, ambil napas, lalu mulai klausa baru dengan 'Next,' atau 'Because of this,'."
                )
            )

            // 4. Vocal Intonation (F0 Pitch Dynamics)
            val pitchUnmeasured = dsp.pitchVarianceHz <= 0.01
            val pitchStatus = when {
                pitchUnmeasured -> "CUKUP"
                dsp.pitchVarianceHz in 15.0..45.0 -> "KUAT"
                dsp.pitchVarianceHz in 11.5..15.0 || dsp.pitchVarianceHz > 45.0 -> "CUKUP"
                else -> "KURANG"
            }
            add(
                SpeakingSubSkillDiagnosis(
                    code = "SPK_MONOTONE",
                    title = "Intonasi & Dinamika Nada (F0)",
                    status = pitchStatus,
                    metricLabel = if (pitchUnmeasured) "Belum terukur" else "Variasi ${dsp.pitchVarianceHz.roundToInt()} Hz",
                    diagnosis = when {
                        pitchUnmeasured -> "Belum cukup frame vokal harmonik untuk mengukur variasi nada; bicara sedikit lebih dekat ke mikrofon."
                        pitchStatus == "KURANG" -> "Intonasi cenderung datar/monoton (${dsp.pitchVarianceHz.roundToInt()} Hz; ideal 16-38 Hz) sehingga kata kunci tidak menonjol."
                        else -> "Dinamika nada vokal hidup (${dsp.pitchVarianceHz.roundToInt()} Hz), terdengar yakin dan komunikatif."
                    },
                    howToFix = "Naikkan nada sedikit pada kata transisi ('First', 'However', 'Because') lalu turunkan mantap pada angka/kesimpulan akhir."
                )
            )

            // 5. Articulation Pace (SPS & WPM)
            val wpm = if (txWordCount > 0 && durationSeconds > 0) ((txWordCount * 60.0) / durationSeconds).roundToInt() else 0
            val paceStatus = when {
                dsp.speechRateSps in 2.2f..4.2f -> "KUAT"
                dsp.speechRateSps in 1.7f..2.2f || dsp.speechRateSps in 4.2f..5.0f -> "CUKUP"
                else -> "KURANG"
            }
            add(
                SpeakingSubSkillDiagnosis(
                    code = "SPK_PACE",
                    title = "Tempo Artikulasi Inggris",
                    status = paceStatus,
                    metricLabel = if (wpm > 0) "${"%.1f".format(dsp.speechRateSps)} sps · $wpm WPM" else "${"%.1f".format(dsp.speechRateSps)} suku kata/dtk",
                    diagnosis = when {
                        dsp.speechRateSps < 1.8f -> "Tempo terlalu lambat (${"%.1f".format(dsp.speechRateSps)} sps; ideal 2.3-4.0 sps), terkesan menerjemahkan kata per kata."
                        dsp.speechRateSps > 4.9f -> "Tempo terlalu cepat (${"%.1f".format(dsp.speechRateSps)} sps); angka dan istilah teknis rawan tertelan."
                        else -> "Kecepatan bicara nyaman dan jelas untuk ujian lisan / IELTS Speaking."
                    },
                    howToFix = if (dsp.speechRateSps < 2.2f) "Latih membaca 3 frasa jembatan berulang-ulang sampai otomatis tanpa menerjemahkan dari bahasa Indonesia."
                    else "Beri jeda mikro 0.3 detik sebelum menyebut angka hasil atau istilah teknis utama."
                )
            )

            // 6. 3-Part Structure (Opening -> Body -> Closing)
            val structStatus = when {
                isTooShort -> "KURANG"
                dsp.structureScore >= 74 -> "KUAT"
                dsp.structureScore >= 58 -> "CUKUP"
                else -> "KURANG"
            }
            add(
                SpeakingSubSkillDiagnosis(
                    code = "SPK_STRUCTURE",
                    title = "Struktur 3 Bagian (Buka-Inti-Tutup)",
                    status = structStatus,
                    metricLabel = if (isTooShort) "Terlalu singkat (${durationSeconds}d)" else "Skor ${dsp.structureScore}/100",
                    diagnosis = when {
                        isTooShort -> "Rekaman terlalu singkat (${durationSeconds}d, bicara aktif ${"%.1f".format(dsp.activeSpeechSeconds)}d). Target minimal 15-45 detik agar alur Pembuka-Inti-Penutup terbaca."
                        structStatus == "KURANG" -> "Struktur penjelasan belum seimbang (${dsp.structureScore}/100); bagian penutup melemah atau berhenti mendadak."
                        else -> "Proporsi pembuka, langkah isi, dan penutup terjaga dengan volume konsisten."
                    },
                    howToFix = "Wajib tutup setiap rekaman (>=15 detik) dengan 1 kalimat verifikasi tegas: 'Therefore, this confirms the final result is...'."
                )
            )

            // 7. Start Latency (Pre-Speech Delay)
            val startStatus = when {
                dsp.startDelaySec <= 2.5 -> "KUAT"
                dsp.startDelaySec <= 4.5 -> "CUKUP"
                else -> "KURANG"
            }
            add(
                SpeakingSubSkillDiagnosis(
                    code = "SPK_START_DELAY",
                    title = "Respons Mulai Bicara",
                    status = startStatus,
                    metricLabel = "Mulai di ${"%.1f".format(dsp.startDelaySec)}d",
                    diagnosis = if (startStatus == "KURANG") {
                        "Menunggu ${"%.1f".format(dsp.startDelaySec)} detik sebelum kata pertama (jeda awal tidak dihitung PAUSED_5S, tapi terlalu lama untuk wawancara)."
                    } else {
                        "Langsung masuk ke kalimat pembuka dengan sigap (${"%.1f".format(dsp.startDelaySec)}d)."
                    },
                    howToFix = "Dalam 2 detik pertama langsung ucapkan: 'To answer this, let me first outline...' sambil pikiranmu menyusun langkah."
                )
            )

            // 8. Discourse Content, Topic Relevance & Oral Math Verification
            val discourseStatus = when {
                txWordCount == 0 -> "CUKUP"
                oralMathAnswerChecked && !oralMathAnswerMatched -> "KURANG"
                foundTransitions.size >= 2 && ((oralMathAnswerChecked && oralMathAnswerMatched) || promptKeywords.isEmpty() || matchedKeywords.isNotEmpty()) -> "KUAT"
                foundTransitions.isEmpty() || txWordCount < 18 || (!oralMathAnswerChecked && promptKeywords.isNotEmpty() && matchedKeywords.isEmpty()) -> "KURANG"
                else -> "CUKUP"
            }
            add(
                SpeakingSubSkillDiagnosis(
                    code = "SPK_DISCOURSE",
                    title = "Isi, Relevansi & Penanda Transisi",
                    status = discourseStatus,
                    metricLabel = if (txWordCount == 0) "Audio saja (ASR opsional)" else "$txWordCount kata · ${foundTransitions.size} transisi",
                    diagnosis = when {
                        txWordCount == 0 -> "Dinilai dari akustik WAV. Aktifkan 'Uji Transkrip Inggris (ASR)' untuk audit isi kata, filler verbal, dan relevansi topik."
                        oralMathAnswerChecked && !oralMathAnswerMatched -> "Hasil akhir atau langkah kunci matematika belum terdengar cocok di transkrip lisan ($txWordCount kata)."
                        foundTransitions.isEmpty() -> "Belum terdeteksi penanda struktur Inggris (First, Because, However, Therefore) dalam ucapanmu."
                        matchedKeywords.isEmpty() && promptKeywords.isNotEmpty() -> "Kata kunci inti soal belum terdengar jelas di transkrip ($txWordCount kata)."
                        else -> "Transkrip memuat ${foundTransitions.size} transisi (${foundTransitions.take(3).joinToString()}) dan isi relevan dengan soal."
                    },
                    howToFix = if (oralMathAnswerChecked && !oralMathAnswerMatched) {
                        "Sebutkan langkah substitusi dan hasil akhir angka dengan jelas dalam bahasa Inggris (mis. 'Therefore, the final value is...')."
                    } else {
                        "Masukkan minimal 2 penanda arah: 'Firstly... Because... Therefore...' serta sebutkan istilah teknis inti soal."
                    }
                )
            )
        }

        // Compute overall score (0-100) and realistic IELTS Speaking Band estimate (4.0..8.0)
        // Exclude unmeasured SPK_DISCOURSE when txWordCount == 0 so enabling strong ASR can reach Band 8.0,
        // while ultra-short clips (<6s or TOO_SHORT) are strictly capped at 42 / Band 4.5 (un-cheesable).
        val scoredSkills = if (txWordCount == 0) subSkills.filter { it.code != "SPK_DISCOURSE" } else subSkills
        val strongPoints = if (txWordCount > 0) 97.0 else 92.0
        val dimPoints = scoredSkills.map {
            when (it.status) {
                "KUAT" -> strongPoints
                "CUKUP" -> 68.0
                else -> 36.0
            }
        }
        val rawOverall = dimPoints.average().roundToInt().coerceIn(20, 98)
        val overall = when {
            isTooShort -> minOf(rawOverall, 42)
            oralMathAnswerChecked && !oralMathAnswerMatched -> minOf(rawOverall, 62)
            else -> rawOverall
        }
        val rawBand = 3.5 + (overall / 100.0) * 4.5
        val band = when {
            isTooShort -> ((rawBand * 2.0).roundToInt() / 2.0).coerceIn(4.0, 4.5)
            oralMathAnswerChecked && !oralMathAnswerMatched -> ((rawBand * 2.0).roundToInt() / 2.0).coerceIn(4.0, 6.0)
            else -> ((rawBand * 2.0).roundToInt() / 2.0).coerceIn(4.0, 8.0)
        }

        val primaryWeak = subSkills.firstOrNull { it.status == "KURANG" }
        val microIneffs = buildList {
            // Catch micro-flaws EVEN when speaking is broadly solid ("benar/lancar tapi masih ada detail kurang efektif")
            subSkills.filter { it.status == "CUKUP" }.forEach { s ->
                add("${s.title} (${s.metricLabel}): ${s.diagnosis}")
            }
            if (dsp.pausesOver3Sec > 0 && dsp.pausesOver5Sec == 0) {
                add("Tidak ada jeda mati >5d, tapi masih ada ${dsp.pausesOver3Sec}x jeda ragu 3-5d; isi dengan frasa jembatan.")
            }
            if (dsp.startDelaySec in 2.6..4.5) {
                add("Mulai bicara agak lambat (${"%.1f".format(dsp.startDelaySec)}d); biasakan buka kalimat dalam <=2 detik.")
            }
            if (dsp.pitchVarianceHz in 12.0..17.0) {
                add("Nada cukup aman (${dsp.pitchVarianceHz.roundToInt()} Hz), tapi naikkan aksen ke >20 Hz pada angka & kesimpulan agar terdengar lebih yakin.")
            }
        }.distinct().take(4)

        val roadmap = buildList {
            if (band < 6.5) {
                add("Untuk naik ke Band 6.5 (Lolos Kampus): nol jeda mati >5d, mulai bicara <=3d, dan wajib pakai 2 penanda arah ('First... Therefore...').")
            } else {
                add("Band 6.5 sudah terlampaui (~Band $band). Jaga konsistensi tanpa panduan kerangka.")
            }
            if (band < 7.5) {
                val blockers = subSkills.filter { it.status != "KUAT" }.take(2).joinToString(" & ") { it.title }
                    .ifBlank { "variasi intonasi F0 >22 Hz & 0 filler panjang" }
                add("Untuk tembus Band 7.0-7.5 (Kompetitif Beasiswa): naikkan $blockers + jelaskan contoh teknis tanpa terbata.")
            } else {
                add("Level Band 7.5+ tercapai! Tantang dirimu di pertanyaan jebakan wawancara (Part 3 / Debrecen Oral) dengan durasi 60-90 detik penuh.")
            }
        }

        val advice = primaryWeak?.let { "${it.title}: ${it.howToFix}" }
            ?: microIneffs.firstOrNull()?.let { "Sudah solid (~Band $band), tetapi masih bisa dipoles: $it" }
            ?: "Performa Speaking sangat kuat (~Band $band). Tantang dirimu menjawab tanpa membuka panduan."

        // Spoken grammar & discourse dissection on transcript (catches Indonesian-English calques, chaining, and tense/SVA slips)
        val spokenGrammarIssues = if (txWordCount > 0) buildList {
            if (Regex("\\band\\s+then\\b.*\\band\\s+then\\b").containsMatchIn(lowerTx)) {
                add("Pengulangan 'and then ... and then' -> ganti dengan transisi akademik ('Next,', 'Subsequently,', 'Therefore,').")
            }
            if (Regex("\\b(discuss|explain)\\s+about\\b").containsMatchIn(lowerTx)) {
                add("Kalque 'discuss/explain about' -> langsung 'discuss/explain [topik]' tanpa 'about'.")
            }
            if (Regex("\\b(more\\s+better|more\\s+easier|will\\s+can)\\b").containsMatchIn(lowerTx)) {
                add("Kesalahan struktur lisan ('more better / will can') -> pakai 'better' atau 'will be able to'.")
            }
            if (Regex("\\b(informations|equipments|researches|evidences)\\b").containsMatchIn(lowerTx)) {
                add("Kata uncountable diberi '-s' -> ucapkan bentuk tunggal ('information / research / equipment').")
            }
            if (Regex("\\b(robots|sensors|systems|numbers|values|solutions)\\s+is\\b").containsMatchIn(lowerTx)) {
                add("Subject-verb lisan: subjek jamak memakai 'are', bukan 'is'.")
            }
            if (Regex("\\b(it|this|the\\s+answer|the\\s+result|the\\s+value)\\s+are\\b").containsMatchIn(lowerTx)) {
                add("Subject-verb lisan: subjek tunggal memakai 'is', bukan 'are'.")
            }
            val complexSpokenCount = Regex("\\b(because|although|whereas|which|since|if|while|therefore)\\b").findAll(lowerTx).count()
            if (txWordCount >= 24 && complexSpokenCount == 0) {
                add("Ucapan masih didominasi kalimat tunggal pendek -> sisipkan 1 klausa sebab/kontras ('because...', 'although...').")
            }
        }.distinct().take(5) else emptyList()

        // 5-Link Oral Math Defense Chain audit (Debrecen / POSTECH webcam oral defense rubric)
        val oralMathStepChecks = if (expectedNumericAnswer != null || solutionSteps.isNotEmpty()) {
            val hasGiven = txWordCount > 0 && Regex("\\b(given|known|we have|start with|problem|equation|function|mass|velocity|matrix|domain|let)\\b").containsMatchIn(lowerTx)
            val hasFormula = txWordCount > 0 && Regex("\\b(formula|rule|theorem|identity|law|derivative|integral|quadratic|discriminant|vieta|pythagorean|sine|cosine|conservation|ohm|kirchhoff|factor|substitute|apply|divide|multiply|differentiate)\\b").containsMatchIn(lowerTx)
            val hasStep = txWordCount > 0 && (Regex("\\b(substitut\\w*|simplif\\w*|cancel\\w*|step|first|next|then|get|becomes|gives|equals|so we)\\b").containsMatchIn(lowerTx) && Regex("\\d").containsMatchIn(AnswerEvaluator.spokenMathToSymbolic(cleanTx)))
            val hasCheck = txWordCount > 0 && Regex("\\b(check|verify|confirm|unit|positive|negative|domain|valid|reasonable|meter|second|joule|radian|degree|therefore|conclude)\\b").containsMatchIn(lowerTx)
            listOf(
                OralMathStepCheck("1. Data Diketahui / Syarat", hasGiven, if (hasGiven) "Menyebutkan premis/nilai awal soal." else "Belum membuka dengan data/syarat yang diketahui ('Given that...')."),
                OralMathStepCheck("2. Rumus / Teorema Inti", hasFormula, if (hasFormula) "Menyebutkan metode/teorema secara eksplisit." else "Belum menamai aturan/rumus yang dipakai (mis. 'By the chain rule / quadratic formula...')."),
                OralMathStepCheck("3. Langkah Substitusi", hasStep, if (hasStep) "Menunjukkan proses hitung perantara." else "Langsung melompat tanpa menjelaskan substitusi langkah perantara."),
                OralMathStepCheck("4. Hasil Akhir Cocok", oralMathAnswerChecked && oralMathAnswerMatched, if (!oralMathAnswerChecked) "Aktifkan ASR/transkrip agar angka hasil akhir bisa diverifikasi." else if (oralMathAnswerMatched) "Nilai akhir di penutup sesuai target." else "Angka hasil akhir belum cocok atau belum disebut di bagian kesimpulan."),
                OralMathStepCheck("5. Cek Satuan / Tanda / Verifikasi", hasCheck, if (hasCheck) "Menutup dengan verifikasi hasil/satuan." else "Tambahkan 1 kalimat cek akhir ('Checking the sign/units, therefore the answer is...').")
            )
        } else emptyList()

        // Cross-Modal Contradiction Detection (Acoustic DSP vs Spoken Transcript Content)
        val crossModalFindings = buildList {
            if (txWordCount > 0) {
                val soundsConfident = dsp.speechRateSps >= 2.3f && dsp.pausesOver5Sec == 0 && dsp.signalQuality == "BAIK"
                val contentWeak = (oralMathAnswerChecked && !oralMathAnswerMatched) || (promptKeywords.isNotEmpty() && matchedKeywords.isEmpty())
                if (soundsConfident && contentWeak) {
                    add("CROSS-CHECK (Ilusi Lancar): Suara terdengar cepat & lantang, tetapi isi/hasil belum cocok dengan soal. Pewawancara Debrecen/POSTECH akan langsung meminta bukti langkah.")
                }
                val contentStrong = (!oralMathAnswerChecked || oralMathAnswerMatched) && foundTransitions.size >= 2 && (promptKeywords.isEmpty() || matchedKeywords.isNotEmpty())
                val deliveryWeak = dsp.signalQuality == "PELAN" || dsp.speechRateSps < 1.9f || dsp.fillerStretchCount >= 2 || dsp.pausesOver5Sec >= 1
                if (contentStrong && deliveryWeak) {
                    add("CROSS-CHECK (Hambatan Percaya Diri): Konsep dan struktur di transkrip sudah bagus, tetapi pengiriman suara masih pelan/terjeda. Latih proyeksi suara tanpa menghafal kata.")
                }
                if (spokenGrammarIssues.size >= 2 && soundsConfident) {
                    add("CROSS-CHECK (Lancar tapi Grammar Meleset): Tempo bicara bagus, namun ditemukan ${spokenGrammarIssues.size} pola grammar lisan yang menahan skor IELTS di bawah Band 7.0.")
                }
            }
            if (durationSeconds in 6..13 && !isTooShort) {
                add("CROSS-CHECK (Durasi Rentan Follow-Up): Durasi ${durationSeconds}d terlalu pendek untuk wawancara beasiswa; targetkan 25-60 detik dengan contoh/verifikasi.")
            }
        }

        // Official IELTS Speaking 4-Criterion Sub-Bands (rounded to nearest 0.5)
        fun toHalfBand(raw: Double): Double {
            val capped = if (isTooShort) raw.coerceIn(4.0, 4.5) else raw.coerceIn(4.0, 8.5)
            return (capped * 2.0).roundToInt() / 2.0
        }
        val fcScore = listOf(
            if (dsp.pausesOver5Sec == 0) 7.5 else 5.0,
            if (dsp.fillerStretchCount == 0 && totalTxFillers <= 1) 7.5 else if (totalFillersAndStumbles <= 3) 6.0 else 4.5,
            if (dsp.structureScore >= 74) 7.5 else if (dsp.structureScore >= 58) 6.5 else 5.0,
            if (foundTransitions.size >= 2) 7.5 else if (txWordCount == 0) 6.5 else 5.5
        ).average()
        val volumeScale = (txWordCount.toDouble() / 18.0).coerceIn(0.25, 1.0)
        val lrScore = if (txWordCount == 0) {
            minOf(band, 5.5)
        } else {
            val uniqueRatio = txWords.distinct().size.toDouble() / txWordCount.coerceAtLeast(1)
            val kwBonus = (matchedKeywords.size * 0.45).coerceAtMost(1.8)
            val rawLr = 4.2 + (uniqueRatio * 2.4 * volumeScale) + (kwBonus * volumeScale) - (totalTxFillers * 0.25)
            if (txWordCount < 10) rawLr.coerceAtMost(5.5) else rawLr
        }
        val graScore = if (txWordCount == 0) {
            minOf(band, 5.5)
        } else {
            val complexHits = Regex("\\b(because|although|whereas|which|since|if|while|therefore)\\b").findAll(lowerTx).count()
            val rawGra = (4.8 + 1.2 * volumeScale) + (complexHits * 0.45 * volumeScale).coerceAtMost(1.8) - (spokenGrammarIssues.size * 0.55)
            if (txWordCount < 10) rawGra.coerceAtMost(5.5) else rawGra
        }
        val prScore = listOf(
            if (dsp.signalQuality == "BAIK") 7.5 else 5.5,
            if (dsp.pitchVarianceHz in 15.0..45.0) 7.5 else if (dsp.pitchVarianceHz >= 11.5) 6.5 else 5.0,
            if (dsp.speechRateSps in 2.2f..4.2f) 7.5 else 5.5
        ).average()
        val ieltsBands = IeltsSpeakingBands(
            fluencyCoherence = toHalfBand(fcScore),
            lexicalResource = toHalfBand(lrScore),
            grammaticalRange = toHalfBand(graScore),
            pronunciationDelivery = toHalfBand(prScore)
        )

        return SpeakingFullAudit(
            overallScore = overall,
            estimatedBand = band,
            signalQuality = dsp.signalQuality,
            transcriptWordCount = txWordCount,
            detectedSpokenFillers = foundFillers,
            detectedTransitions = foundTransitions,
            matchedTopicKeywords = matchedKeywords,
            subSkills = subSkills,
            primaryWeaknessTag = primaryWeak?.code ?: "SPK_SOLID",
            summaryAdvice = advice,
            microInefficiencies = microIneffs,
            targetBandRoadmap = roadmap,
            ieltsBands = ieltsBands,
            oralMathStepChecks = oralMathStepChecks,
            spokenGrammarIssues = spokenGrammarIssues,
            crossModalFindings = crossModalFindings
        )
    }
}
