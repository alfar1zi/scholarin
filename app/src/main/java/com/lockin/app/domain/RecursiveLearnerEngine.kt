package com.lockin.app.domain

import com.lockin.app.data.local.MockExamSessionEntity
import com.lockin.app.data.local.OralDrillRecordingEntity
import com.lockin.app.data.local.PracticeAttemptEntity
import kotlin.math.roundToInt

data class ErrorDnaPattern(
    val code: String,
    val label: String,
    val domainsAffected: List<String>,
    val totalCount: Int,
    val recentCount: Int,
    val status: String, // "AKTIF_KRONIS", "KAMBUH", "MEMBAIK", "SEMBUH"
    val rootCause: String,
    val counterDrill: String
)

data class CrossModalConsistencyCheck(
    val title: String,
    val status: String, // "KONSISTEN", "PERHATIAN", "KONTRADIKSI", "BELUM_DATA"
    val finding: String,
    val action: String
)

data class ScholarshipQualificationAudit(
    val scholarshipId: String,
    val title: String,
    val verdict: String, // "BELUM_TERUKUR", "DI_BAWAH_STANDAR", "PERBATASAN_RISIKO", "KOMPETITIF", "SIAP_SELEKSI"
    val verdictBadge: String,
    val qualificationScore: Int,
    val syllabusCoverageSummary: String,
    val mockExamSummary: String,
    val englishSummary: String,
    val oralInterviewSummary: String,
    val dossierSummary: String,
    val blockers: List<String>,
    val nextMilestone: String,
    val recommendedMockId: String
)

data class RecursiveLearnerProfile(
    val evolutionStage: String, // "ZERO_START", "FONDASI_TERBENTUK", "UJI_TEKANAN", "KOMPETITIF_BEASISWA"
    val evolutionLabel: String,
    val scaffoldingTightness: String,
    val errorDna: List<ErrorDnaPattern>,
    val crossModalChecks: List<CrossModalConsistencyCheck>,
    val scholarshipAudits: List<ScholarshipQualificationAudit>,
    val recursiveActions: List<String>,
    val historicalErrorCounts: Map<String, Int>
)

/**
 * Recursive Pattern Recognition, Cross-Modal Consistency, and Brutally Honest
 * Scholarship Qualification Engine.
 *
 * Never inflates readiness after a handful of isolated problems: explicitly requires
 * syllabus breadth, zero-hint mastery, timed unlabeled Mock Exam passes, audited English
 * Writing/Speaking bands, Oral Defense, and verified dossier gates.
 */
object RecursiveLearnerEngine {

    private val errorMetadata: Map<String, Triple<String, String, String>> = mapOf(
        "SALAH_TANDA" to Triple(
            "Salah Tanda (+/-)",
            "Tergesa saat memindahkan suku lintas '=' atau perkalian negatif.",
            "Wajib cek tanda 5 detik di setiap baris Canvas sebelum submit."
        ),
        "FAKTOR_DUA" to Triple(
            "Meleset Faktor 2x / 1/2",
            "Lupa koefisien 1/2 (energi kinetik/integral) atau 2a pada rumus kuadrat.",
            "Tulis rumus simbolik lengkap di baris 1 sebelum memasukkan angka."
        ),
        "TERBALIK_RASIO" to Triple(
            "Rasio / Pecahan Terbalik",
            "Pembilang & penyebut tertukar (sin/cos, paralel resistor/seri kapasitor).",
            "Cek dimensi/besaran ekstrem: apakah hasil harus >1 atau <1?"
        ),
        "SALAH_SATUAN" to Triple(
            "Konversi Satuan SI Terlewat",
            "Menginput km/jam, cm, atau derajat saat soal meminta m/s, m, atau radian.",
            "Lingkari satuan target di kalimat akhir soal sebelum mulai menghitung."
        ),
        "SALAH_DESIMAL_10X" to Triple(
            "Meleset Orde 10x / Koma",
            "Salah geser desimal atau konversi persen/mikro/kilo.",
            "Tulis estimasi kasar (orde besaran) sebelum mengetik hasil akhir."
        ),
        "JEBAKAN_KONSEP" to Triple(
            "Terkena Jebakan Konsep Ujian",
            "Mengabaikan syarat domain, akar palsu, turunan dalam chain rule, atau kuadran.",
            "Tulis 1 syarat batasan (domain/kuadran/arah) di sudut atas Canvas."
        ),
        "SLIP_SALIN_CANVAS" to Triple(
            "Slip Salin Canvas ke Jawaban",
            "Coretan di Canvas sudah benar tetapi salah ketik saat memindahkan ke kolom jawaban.",
            "Pakai tombol 'Pakai hasil Canvas' atau baca ulang 2x sebelum Periksa."
        ),
        "RAGU_TAPI_BENAR" to Triple(
            "Confidence Gap (Tahu tapi Ga Pede)",
            "Konsep sebenarnya benar, namun kepercayaan diri & refleks validasi belum stabil.",
            "Kerjakan 2 soal mandiri 0-Hint lalu jelaskan langkahnya 15 detik di Speaking Lab."
        ),
        "BENAR_PAKAI_HINT" to Triple(
            "Ketergantungan Hint",
            "Masih perlu membuka >=2 Hint untuk memulai atau menyelesaikan langkah.",
            "Ulang pola yang sama 24 jam lagi dengan target 0 Hint."
        ),
        "WR_COMPLEX_SENTENCES" to Triple(
            "Minim Complex Sentences (Writing)",
            "Dominan kalimat tunggal pendek yang menahan Grammar IELTS di Band 5.5-6.0.",
            "Sisipkan minimal 40% klausa subordinatif ('Although...', '..., which enables...')."
        ),
        "WR_LOW_COMPLEX_SENTENCE" to Triple(
            "Minim Complex Sentences (Writing)",
            "Dominan kalimat tunggal pendek yang menahan Grammar IELTS di Band 5.5-6.0.",
            "Sisipkan minimal 40% klausa subordinatif ('Although...', 'Whereas...', '..., which enables...')."
        ),
        "WR_MECHANICS" to Triple(
            "Grammar & Transfer Indonesia-Inggris (Writing)",
            "Kesalahan artikel a/an, uncountable plural ('informations'), atau konjungsi ganda.",
            "Buka 'Bedah Kalimat per Kalimat' dan revisi tiap kalimat bertanda PERBAIKI."
        ),
        "WR_COHESION_WEAK" to Triple(
            "Kohesi & Konektor Logika Terbatas",
            "Kurang variasi konektor kontras, sebab-akibat, dan contoh.",
            "Gunakan minimal 3 jenis konektor berbeda (However, Consequently, For instance)."
        ),
        "WR_COHESION" to Triple(
            "Kohesi & Konektor Logika Terbatas (Writing)",
            "Kurang variasi konektor kontras, sebab-akibat, dan contoh antar-paragraf.",
            "Gunakan minimal 3 jenis konektor berbeda (However, Consequently, For instance)."
        ),
        "WR_NO_CONTRAST_LINK" to Triple(
            "Minim Konektor Kontras (Writing)",
            "Argumen masih searah tanpa penanda kontras atau perbandingan tajam.",
            "Tambahkan kontras eksplisit dengan 'However,', 'Whereas...', atau 'Conversely,'."
        ),
        "WR_WORD_REPETITION" to Triple(
            "Pengulangan Kata Berlebih (Writing)",
            "Kata non-topik diulang terlalu sering sehingga menurunkan skor Lexical Resource.",
            "Ganti pengulangan dengan sinonim akademik atau parafrase struktural."
        ),
        "WR_INFORMAL_REGISTER" to Triple(
            "Gaya Bahasa Informal (Writing)",
            "Terdapat kontraksi (don't/can't) atau diksi kasual yang memotong Band IELTS Academic.",
            "Ubah seluruh kontraksi menjadi bentuk penuh ('do not', 'cannot') dan hindari kata kasual."
        ),
        "WR_PARAGRAPH_STRUCTURE" to Triple(
            "Arsitektur Paragraf & Panjang Esai (Writing)",
            "Jumlah paragraf, penanda tesis/kesimpulan, atau panjang kata masih di bawah target.",
            "Pisahkan tiap ide utama ke paragraf terpisah dan tutup dengan kalimat sintesis tegas."
        ),
        "WR_NO_HEDGING" to Triple(
            "Klaim Terlalu Absolut / Minim Hedging (Writing)",
            "Argumen akademik memakai absolutisme ('always/proves') tanpa hedging terukur.",
            "Haluskan klaim dengan 'tends to', 'suggests that', atau 'can significantly reduce'."
        ),
        "SPK_LONG_PAUSE" to Triple(
            "Jeda Mati >5 Detik (Speaking)",
            "Diam terlalu lama saat berpikir di tengah jawaban lisan.",
            "Isi jeda dengan jembatan aktif: 'Let me check the key constraint first...'."
        ),
        "SPK_FILLER_STUMBLE" to Triple(
            "Filler Panjang & Terbata (Hmm/Eee)",
            "Gumaman datar dan kata 'um/uh/like' memotong alur kelancaran.",
            "Terapkan Silent Breath Reset 0.5 detik sebelum membuka klausa baru."
        ),
        "SPK_DISCOURSE" to Triple(
            "Isi / Hasil Lisan Belum Tepat",
            "Penjelasan lisan belum menyertakan kata kunci, transisi, atau angka akhir yang tepat.",
            "Ikuti rantai 5 langkah Oral Math (Diketahui -> Rumus -> Substitusi -> Hasil -> Cek)."
        )
    )

    fun analyze(
        plan: AdaptiveLearningPlan,
        evaluatedScholarships: List<EvaluatedScholarship>,
        practiceAttempts: List<PracticeAttemptEntity>,
        oralRecordings: List<OralDrillRecordingEntity>,
        mockExamSessions: List<MockExamSessionEntity>
    ): RecursiveLearnerProfile {
        val realAttempts = practiceAttempts
            .filter { it.difficulty != "DIAGNOSTIC" && !PatternLearningEngine.isChunkOrStageAttempt(it) }
            .sortedBy { it.createdAtEpoch }
        val writingNodeIds = setOf("eng_academic_writing", "eng_writing_academic")
        val realStemAttempts = realAttempts.filter {
            it.nodeId !in writingNodeIds && !ResearchEngineeringProblemGenerator.isFrontierNode(it.nodeId)
        }
        val realWritingAttempts = realAttempts.filter { it.nodeId in writingNodeIds }
        val realOralRecs = oralRecordings
            .filter { it.filePath.isNotBlank() || !it.id.startsWith("diag_") }
            .sortedBy { it.createdAtEpoch }

        // 1. Build Persistent Error DNA Registry across ALL domains (Math, Physics, Canvas, Writing, Speaking)
        data class ErrorEvent(val code: String, val domain: String, val epoch: Long)
        val events = mutableListOf<ErrorEvent>()
        val historicalCounts = mutableMapOf<String, Int>()

        realAttempts.forEach { att ->
            val domain = when {
                att.nodeId in writingNodeIds -> "Writing"
                att.nodeId.startsWith("phys_") -> "Fisika"
                else -> att.nodeId.removePrefix("math_")
            }
            if (!att.isCorrect && att.errorTag.isNotBlank() && att.errorTag !in setOf("BELUM_PERNAH", "BELUM_TAHU")) {
                events.add(ErrorEvent(att.errorTag, domain, att.createdAtEpoch))
                historicalCounts[att.errorTag] = (historicalCounts[att.errorTag] ?: 0) + 1
            } else if (att.errorTag in setOf("RAGU_TAPI_BENAR", "BENAR_PAKAI_HINT")) {
                events.add(ErrorEvent(att.errorTag, domain, att.createdAtEpoch))
                historicalCounts[att.errorTag] = (historicalCounts[att.errorTag] ?: 0) + 1
            }
            if (att.nodeId in writingNodeIds && att.recognizedWorkflowNote.isNotBlank()) {
                Regex("WR_[A-Z_]+").findAll(att.recognizedWorkflowNote).map { it.value }.distinct().forEach { wrCode ->
                    if (wrCode != "WR_SOLID") {
                        events.add(ErrorEvent(wrCode, "Writing", att.createdAtEpoch))
                        historicalCounts[wrCode] = (historicalCounts[wrCode] ?: 0) + 1
                    }
                }
            }
        }
        realOralRecs.forEach { rec ->
            if (rec.primaryWeaknessTag.isNotBlank() && rec.primaryWeaknessTag != "SPK_SOLID") {
                events.add(ErrorEvent(rec.primaryWeaknessTag, "Speaking", rec.createdAtEpoch))
                historicalCounts[rec.primaryWeaknessTag] = (historicalCounts[rec.primaryWeaknessTag] ?: 0) + 1
            }
        }

        val sortedEvents = events.sortedBy { it.epoch }
        val recentCutoffIdx = (sortedEvents.size - 8).coerceAtLeast(0)
        val recentSlice = sortedEvents.drop(recentCutoffIdx)

        val errorDna = sortedEvents.groupBy { it.code }.map { (code, list) ->
            val total = list.size
            val recent = recentSlice.count { it.code == code }
            val earlier = total - recent
            val latestEpoch = list.maxOf { it.epoch }
            val anyCleanAfter = when {
                code.startsWith("WR_") -> realWritingAttempts.count {
                    it.createdAtEpoch > latestEpoch && it.isCorrect && !it.recognizedWorkflowNote.contains(code)
                }
                code.startsWith("SPK_") -> realOralRecs.count {
                    it.createdAtEpoch > latestEpoch && it.overallScore >= 72 && it.primaryWeaknessTag != code
                }
                else -> realStemAttempts.count {
                    it.createdAtEpoch > latestEpoch && it.isCorrect && it.errorTag == "LANCAR"
                }
            }
            val status = when {
                earlier >= 2 && recent >= 1 && anyCleanAfter == 0 && total >= 3 -> "KAMBUH"
                recent >= 2 -> "AKTIF_KRONIS"
                total >= 2 && recent == 0 && anyCleanAfter >= 3 -> "SEMBUH"
                recent == 1 -> "MEMBAIK"
                else -> "MEMBAIK"
            }
            val meta = errorMetadata[code] ?: Triple(
                code.replace("_", " "),
                "Pola kesalahan terdeteksi berulang pada riwayat percobaanmu.",
                "Tinjau pembahasan & ulang 2 soal pola ini tanpa Hint."
            )
            ErrorDnaPattern(
                code = code,
                label = meta.first,
                domainsAffected = list.map { it.domain }.distinct(),
                totalCount = total,
                recentCount = recent,
                status = status,
                rootCause = meta.second,
                counterDrill = meta.third
            )
        }.sortedWith(
            compareBy<ErrorDnaPattern> {
                when (it.status) {
                    "KAMBUH" -> 0
                    "AKTIF_KRONIS" -> 1
                    "MEMBAIK" -> 2
                    else -> 3
                }
            }.thenByDescending { it.totalCount }
        ).take(8)

        // 2. Five Cross-Modal Consistency Checks
        val crossModalChecks = buildCrossModalChecks(
            plan = plan,
            realStemAttempts = realStemAttempts,
            realWritingAttempts = realWritingAttempts,
            realOralRecs = realOralRecs,
            mockExamSessions = mockExamSessions
        )

        // 3. Learner Evolution Stage (Adaptive Scaffolding Tightness)
        val scholarshipSkills = plan.skillStates.filter { !ResearchEngineeringProblemGenerator.isFrontierNode(it.nodeId) }
        val qualifiedStemCount = scholarshipSkills.count { (it.pillar == "MATH" || it.pillar == "PHYSICS") && it.isScholarshipQualified }
        val passedMocks = mockExamSessions.count { !PromotionExamEngine.isPromotionBlueprint(it.blueprintId) && it.scorePercent >= 65 }
        val competitiveMocks = mockExamSessions.count { !PromotionExamEngine.isPromotionBlueprint(it.blueprintId) && it.scorePercent >= 80 }
        val (evoStage, evoLabel, scaffolding) = when {
            realStemAttempts.size < 6 && realWritingAttempts.isEmpty() && realOralRecs.isEmpty() -> Triple(
                "ZERO_START",
                "Tahap 1 · Pemetaan & Pondasi Nol",
                "Scaffolding Penuh: Hint 1-3 aktif, fokus bangun konsep dasar tanpa tekanan waktu."
            )
            qualifiedStemCount >= 5 && competitiveMocks >= 2 -> Triple(
                "KOMPETITIF_BEASISWA",
                "Tahap 4 · Kompetitif Seleksi Beasiswa",
                "Mode Ujian Nyata: 0 Hint, batas waktu ketat, wajib Oral Defense & Mock Campuran."
            )
            passedMocks >= 1 || scholarshipSkills.count { it.unlockedLevel >= 3 } >= 3 -> Triple(
                "UJI_TEKANAN",
                "Tahap 3 · Uji Tekanan & Transfer Campuran",
                "Scaffolding Dikurangi: Hint dibatasi (tidak dihitung naik level), dorong Mock Campuran & Speaking."
            )
            else -> Triple(
                "FONDASI_TERBENTUK",
                "Tahap 2 · Pembentukan Pola & Kemandirian",
                "Scaffolding Sedang: latih akurasi 0-Hint di Lv 1-2 sebelum masuk soal jebakan Lv 3."
            )
        }

        // 4. Brutally Honest Per-Scholarship Qualification Audits
        val scholarshipAudits = evaluatedScholarships.map { evalSch ->
            auditScholarshipQualification(
                evalSch = evalSch,
                plan = plan,
                realWritingAttempts = realWritingAttempts,
                realOralRecs = realOralRecs,
                mockExamSessions = mockExamSessions
            )
        }

        // 5. Recursive Action Queue (Self-updating next steps)
        val recursiveActions = buildList {
            errorDna.firstOrNull { it.status == "KAMBUH" || it.status == "AKTIF_KRONIS" }?.let { dna ->
                add("Obati DNA Error '${dna.label}' (${dna.status}, ${dna.totalCount}x di ${dna.domainsAffected.joinToString()}): ${dna.counterDrill}")
            }
            crossModalChecks.firstOrNull { it.status == "KONTRADIKSI" }?.let { cm ->
                add("Selesaikan Kontradiksi '${cm.title}': ${cm.action}")
            }
            if (mockExamSessions.isEmpty() && realStemAttempts.size >= 8) {
                add("Kamu belum pernah ikut Simulasi Ujian Campuran (Mock). Ambil Mock SH Debrecen CS untuk menguji apakah skormu bertahan tanpa label topik.")
            }
            scholarshipAudits.firstOrNull { it.scholarshipId == "sh_debrecen" }?.let { deb ->
                add("Prioritas #1 Debrecen CS (${deb.verdictBadge}): ${deb.nextMilestone}")
            }
            if (isEmpty()) {
                add("Mulai bangun data nyata: selesaikan 5 soal Lv 1 Aljabar, 1 esai Writing, dan 1 rekaman Speaking >=15 detik agar profil DNA terbentuk.")
            }
        }.take(4)

        return RecursiveLearnerProfile(
            evolutionStage = evoStage,
            evolutionLabel = evoLabel,
            scaffoldingTightness = scaffolding,
            errorDna = errorDna,
            crossModalChecks = crossModalChecks,
            scholarshipAudits = scholarshipAudits,
            recursiveActions = recursiveActions,
            historicalErrorCounts = historicalCounts
        )
    }

    private fun buildCrossModalChecks(
        plan: AdaptiveLearningPlan,
        realStemAttempts: List<PracticeAttemptEntity>,
        realWritingAttempts: List<PracticeAttemptEntity>,
        realOralRecs: List<OralDrillRecordingEntity>,
        mockExamSessions: List<MockExamSessionEntity>
    ): List<CrossModalConsistencyCheck> {
        val checks = mutableListOf<CrossModalConsistencyCheck>()

        // 1. Written Math vs Oral STEM Transfer
        val mathScore = plan.pillarScores["MATH"] ?: 0
        val speakingScore = plan.pillarScores["SPEAKING"] ?: 0
        checks.add(
            when {
                realStemAttempts.size < 4 || realOralRecs.isEmpty() -> CrossModalConsistencyCheck(
                    "Transfer Matematika Tulis -> Oral Inggris",
                    "BELUM_DATA",
                    "Butuh >=4 latihan STEM & >=1 rekaman Oral agar keselarasan tulis vs lisan bisa diaudit.",
                    "Setelah menyelesaikan soal, klik 'Jelaskan di Speaking Lab' dan rekam 20-40 detik."
                )
                mathScore >= 65 && speakingScore < 55 -> CrossModalConsistencyCheck(
                    "Transfer Matematika Tulis -> Oral Inggris",
                    "KONTRADIKSI",
                    "Matematika tulismu $mathScore%, tetapi skor Speaking masih $speakingScore%. Rawan gugur di wawancara live Debrecen/POSTECH.",
                    "Setiap 3 soal benar, wajib jelaskan 1 soal secara lisan dalam bahasa Inggris dengan rantai 5 langkah."
                )
                else -> CrossModalConsistencyCheck(
                    "Transfer Matematika Tulis -> Oral Inggris",
                    "KONSISTEN",
                    "Matematika ($mathScore%) dan Speaking ($speakingScore%) bergerak selaras.",
                    "Pertahankan latihan Oral Defense pada soal Lv 3-4."
                )
            }
        )

        // 2. Isolated Practice vs Timed Mixed Mock (Illusion of Competence Detector!)
        val recentStemAcc = if (realStemAttempts.isEmpty()) 0 else {
            (realStemAttempts.takeLast(12).count { it.isCorrect } * 100) / realStemAttempts.takeLast(12).size
        }
        val latestMock = mockExamSessions.maxByOrNull { it.createdAtEpoch }
        checks.add(
            when {
                latestMock == null -> CrossModalConsistencyCheck(
                    "Latihan Per-Topik vs Simulasi Ujian Campuran",
                    "BELUM_DATA",
                    "Belum ada data Simulasi Ujian (Mock). Akurasi per-topik ($recentStemAcc%) belum membuktikan kamu bisa mengenali pola saat soal diacak tanpa label.",
                    "Ambil Simulasi Mock Debrecen CS / MEXT STEM di tab Latihan Soal."
                )
                recentStemAcc >= 75 && latestMock.scorePercent < recentStemAcc - 20 -> CrossModalConsistencyCheck(
                    "Latihan Per-Topik vs Simulasi Ujian Campuran",
                    "KONTRADIKSI",
                    "Ilusi Kompetensi terdeteksi: latihan per-topik $recentStemAcc%, tapi di Mock campuran turun drastis ke ${latestMock.scorePercent}%!",
                    "Kurangi latihan 1 topik berulang; lakukan review acak lintas blok dan patuhi timer."
                )
                else -> CrossModalConsistencyCheck(
                    "Latihan Per-Topik vs Simulasi Ujian Campuran",
                    "KONSISTEN",
                    "Performa latihan ($recentStemAcc%) bertahan saat uji simulasi campuran (${latestMock.scorePercent}%).",
                    "Naikkan target ke Mock MEXT / TU Delft CST untuk menguji ketahanan Lv 4."
                )
            }
        )

        // 3. Confidence Calibration vs Real Accuracy
        val recent10 = realStemAttempts.takeLast(10)
        val hiddenMisconCount = recent10.count { !it.isCorrect && it.recognizedWorkflowNote.contains("QUAD:YAKIN_TAPI_SALAH") }
        val confGapCount = recent10.count { it.isCorrect && (it.errorTag == "RAGU_TAPI_BENAR" || it.recognizedWorkflowNote.contains("QUAD:RAGU_TAPI_BENAR")) }
        checks.add(
            when {
                recent10.size < 3 -> CrossModalConsistencyCheck(
                    "Kalibrasi Percaya Diri vs Akurasi",
                    "BELUM_DATA",
                    "Butuh >=3 percobaan STEM dengan tombol Yakin/Ragu untuk membaca pola kalibrasi.",
                    "Pilih tingkat keyakinan jujur (Yakin / Ragu / No Clue) sebelum klik Periksa."
                )
                hiddenMisconCount >= 2 -> CrossModalConsistencyCheck(
                    "Kalibrasi Percaya Diri vs Akurasi",
                    "KONTRADIKSI",
                    "Overconfidence/Miskonsepsi: $hiddenMisconCount kali kamu merasa YAKIN padahal jawaban SALAH dalam 10 soal terakhir.",
                    "Wajib lakukan substitusi balik atau cek dimensi/satuan sebelum memilih 'Yakin'."
                )
                confGapCount >= 2 -> CrossModalConsistencyCheck(
                    "Kalibrasi Percaya Diri vs Akurasi",
                    "PERHATIAN",
                    "Underconfidence: $confGapCount kali kamu RAGU padahal jawabanmu BENAR.",
                    "Latih validasi diri cepat (cek substitusi 5 detik) lalu jelaskan jawabanmu dengan suara lantang."
                )
                else -> CrossModalConsistencyCheck(
                    "Kalibrasi Percaya Diri vs Akurasi",
                    "KONSISTEN",
                    "Perasaan yakin/ragumu selaras dengan ketepatan jawaban aktual.",
                    "Pertahankan kejujuran kalibrasi di level lebih tinggi."
                )
            }
        )

        // 4. Canvas Process vs Final Answer Integrity
        val canvasAttempts = recent10.filter { it.scratchpadStrokes > 0 }
        val copySlips = recent10.count { it.errorTag == "SLIP_SALIN_CANVAS" }
        val highErase = canvasAttempts.count { it.scratchpadErases >= 4 }
        checks.add(
            when {
                canvasAttempts.isEmpty() -> CrossModalConsistencyCheck(
                    "Integritas Coretan Canvas vs Jawaban",
                    "BELUM_DATA",
                    "Belum ada jejak coretan Canvas pada 10 soal terakhir.",
                    "Gunakan Canvas untuk menulis langkah baris-per-baris agar sumber error bisa diaudit otomatis."
                )
                copySlips > 0 -> CrossModalConsistencyCheck(
                    "Integritas Coretan Canvas vs Jawaban",
                    "KONTRADIKSI",
                    "Terdeteksi ${copySlips}x Slip Salin: coretan Canvas sudah benar tapi hasil diketik berbeda!",
                    "Gunakan tombol 'Pakai hasil Canvas' langsung setelah OCR membaca jawabanmu."
                )
                highErase >= 2 -> CrossModalConsistencyCheck(
                    "Integritas Coretan Canvas vs Jawaban",
                    "PERHATIAN",
                    "Sering menghapus coretan (>=4x hapus di $highErase soal), tanda rencana langkah awal belum matang.",
                    "Tulis rumus inti di baris 1 Canvas sebelum menghitung angka."
                )
                else -> CrossModalConsistencyCheck(
                    "Integritas Coretan Canvas vs Jawaban",
                    "KONSISTEN",
                    "Coretan Canvas rapi dan konsisten dengan jawaban yang disubmit.",
                    "Lanjutkan kebiasaan menuliskan verifikasi di baris terakhir."
                )
            }
        )

        // 5. Writing Grammar vs Speaking Grammar Alignment
        val wrGrammarIssues = realWritingAttempts.takeLast(3).count { it.recognizedWorkflowNote.contains("WR_MECHANICS") }
        val spkHasTranscript = realOralRecs.takeLast(3).any { it.transcript.isNotBlank() }
        checks.add(
            when {
                realWritingAttempts.isEmpty() || !spkHasTranscript -> CrossModalConsistencyCheck(
                    "Keselarasan Grammar Writing vs Speaking",
                    "BELUM_DATA",
                    "Butuh minimal 1 audit Writing & 1 rekaman Speaking dengan transkrip ASR.",
                    "Jalankan 'Uji Transkrip (ASR)' saat Speaking agar grammar lisan & tulisan bisa dicocokkan."
                )
                wrGrammarIssues >= 2 -> CrossModalConsistencyCheck(
                    "Keselarasan Grammar Writing vs Speaking",
                    "PERHATIAN",
                    "Pola error grammar muncul berulang di Writing ($wrGrammarIssues/3 esai terakhir) dan berisiko terbawa ke Speaking.",
                    "Latih mengucapkan kalimat hasil perbaikan dari 'Bedah Kalimat' dengan suara keras."
                )
                else -> CrossModalConsistencyCheck(
                    "Keselarasan Grammar Writing vs Speaking",
                    "KONSISTEN",
                    "Akurasi tata bahasa antara Writing & Speaking saling mendukung.",
                    "Dorong variasi klausa kompleks di keduanya untuk menembus IELTS Band 7.0+."
                )
            }
        )

        return checks
    }

    private fun auditScholarshipQualification(
        evalSch: EvaluatedScholarship,
        plan: AdaptiveLearningPlan,
        realWritingAttempts: List<PracticeAttemptEntity>,
        realOralRecs: List<OralDrillRecordingEntity>,
        mockExamSessions: List<MockExamSessionEntity>
    ): ScholarshipQualificationAudit {
        val sch = evalSch.scholarship
        val skillById = plan.skillStates.associateBy { it.nodeId }
        val blueprint = ScholarshipExamBlueprintEngine.blueprintForScholarship(sch.id)

        // Required STEM syllabus nodes for THIS specific scholarship
        val requiredNodes: List<String> = when (sch.id) {
            "mext_kosen", "mext_senshu" -> buildList {
                addAll(listOf("math_b1_algebra", "math_b2_functions", "math_b3_trig", "math_b4_calculus", "math_b5_sequences", "math_b7_matrices_vectors", "phys_mext_core"))
                if ("jp_mext_n5_n4" in skillById) add("jp_mext_n5_n4")
            }
            "tu_delft_cse", "eth_zurich_cs", "mit_eecs", "icl_eee_ai", "kaist_regular" -> listOf("math_b1_algebra", "math_b2_functions", "math_b4_calculus", "math_b6_combinatorics", "math_b7_matrices_vectors", "math_b8_logic", "phys_mext_core")
            "gks_embassy", "gks_uic_ajou" -> listOf("math_b1_algebra", "math_b2_functions", "math_b4_calculus", "math_b7_matrices_vectors", "phys_mext_core")
            else -> listOf("math_b1_algebra", "math_b2_functions", "math_b3_trig", "math_b4_calculus", "math_b5_sequences", "math_b6_combinatorics", "math_b7_matrices_vectors", "math_b8_logic")
        }
        val states = requiredNodes.mapNotNull { skillById[it] }
        val measuredNodes = states.count { it.hasRealPractice }
        val qualifiedNodes = states.count { it.isScholarshipQualified }
        val avgSyllabusBkt = if (states.isEmpty()) 0 else states.map { it.bktMasteryPercent }.average().roundToInt()

        val matchingMocks = mockExamSessions.filter { it.blueprintId == blueprint.id || it.scholarshipId == sch.id }
        val bestMock = matchingMocks.maxByOrNull { it.scorePercent }
        // Parse achieved Writing Band from recognizedWorkflowNote ("Band ~6.5"), never from target advice ("naik ke Band 7.")
        val latestWrBand = realWritingAttempts
            .asReversed()
            .firstNotNullOfOrNull { att ->
                Regex("Band\\s*~?\\s*(\\d+(?:\\.\\d+)?)").find(att.recognizedWorkflowNote)?.groupValues?.get(1)?.toDoubleOrNull()
                    ?: Regex("Estimasi\\s+Band\\s*~?\\s*(\\d+(?:\\.\\d+)?)").find(att.coachingTip)?.groupValues?.get(1)?.toDoubleOrNull()
            }
        val latestSpkBand = realOralRecs.lastOrNull()?.estimatedBand?.toDoubleOrNull()
        val substantiveOralCount = realOralRecs.count { it.durationSeconds >= 15 && it.overallScore >= 60 }

        val targetIelts = maxOf(sch.minIelts, if (sch.targetTier == "DREAM_REACH") 7.0 else 6.0)
        val blockers = mutableListOf<String>()
        if (!evalSch.isEligibleNow) blockers.add("Gate syarat belum terpenuhi: ${evalSch.dynamicGateMessage}")
        if (measuredNodes < (requiredNodes.size * 0.6).roundToInt()) {
            blockers.add("Baru $measuredNodes/${requiredNodes.size} topik silabus resmi yang terukur lewat latihan nyata.")
        }
        if (qualifiedNodes < (requiredNodes.size * 0.5).roundToInt()) {
            val weakNames = states.filter { !it.isScholarshipQualified }.take(2).joinToString { it.title.substringAfter(": ").take(18) }
            blockers.add("Baru $qualifiedNodes/${requiredNodes.size} topik lulus 5-Gate Kualifikasi (prioritas: $weakNames).")
        }
        if (bestMock == null) {
            blockers.add("BELUM UJI SIMULASI: belum ada skor Mock ${blueprint.shortBadge} berbatas waktu (syarat lulus >=${blueprint.passPercent}%).")
        } else if (bestMock.scorePercent < blueprint.passPercent) {
            blockers.add("Skor Mock terbaik ${bestMock.scorePercent}% masih di bawah batas lulus ${blueprint.passPercent}%.")
        }
        if (substantiveOralCount < 2) {
            blockers.add("Wawancara/Oral Defense baru $substantiveOralCount/2 rekaman substantif (>=15d, skor >=60).")
        }
        if (latestWrBand == null || latestWrBand < targetIelts) {
            blockers.add("Writing akademik ${latestWrBand?.let { "Band $it" } ?: "belum diuji"} (target >= Band $targetIelts).")
        }
        if (evalSch.docsReadyCount < evalSch.docsTotalCount) {
            blockers.add("Berkas Vault baru ${evalSch.docsReadyCount}/${evalSch.docsTotalCount} siap.")
        }

        val syllabusPart = ((qualifiedNodes.toDouble() / requiredNodes.size.coerceAtLeast(1)) * 30.0) + (avgSyllabusBkt * 0.10)
        val mockPart = when {
            bestMock == null -> 0.0
            bestMock.scorePercent >= blueprint.competitivePercent -> 25.0
            bestMock.scorePercent >= blueprint.passPercent -> 16.0
            else -> (bestMock.scorePercent / 100.0) * 12.0
        }
        val englishPart = listOfNotNull(latestWrBand, latestSpkBand).let { bands ->
            if (bands.isEmpty()) 0.0 else ((bands.average() / targetIelts.coerceAtLeast(6.0)).coerceIn(0.0, 1.0) * 20.0)
        }
        val dossierPart = if (evalSch.docsTotalCount == 0) 0.0 else (evalSch.docsReadyCount.toDouble() / evalSch.docsTotalCount) * 15.0
        val rawQualScore = (syllabusPart + mockPart + englishPart + dossierPart).roundToInt().coerceIn(0, 100)

        // Brutally honest cap: NEVER claim high qualification without real mock + eligibility!
        val cappedScore = when {
            measuredNodes < 2 && bestMock == null -> minOf(rawQualScore, 22)
            bestMock == null -> minOf(rawQualScore, 52)
            !evalSch.isEligibleNow -> minOf(rawQualScore, 45)
            else -> rawQualScore
        }

        val (verdict, badge) = when {
            measuredNodes < 2 && bestMock == null -> "BELUM_TERUKUR" to "BELUM TERUKUR"
            !evalSch.isEligibleNow || cappedScore < 45 || (bestMock != null && bestMock.scorePercent < blueprint.passPercent) ->
                "DI_BAWAH_STANDAR" to "DI BAWAH STANDAR"
            bestMock == null || cappedScore < 72 || qualifiedNodes < (requiredNodes.size * 0.6).roundToInt() ->
                "PERBATASAN_RISIKO" to "PERBATASAN · RISIKO"
            cappedScore >= 86 && blockers.isEmpty() -> "SIAP_SELEKSI" to "SIAP SELEKSI"
            else -> "KOMPETITIF" to "KOMPETITIF"
        }

        val nextMilestone = blockers.firstOrNull()
            ?: "Semua 5 pilar terpenuhi! Pertahankan ritme Mock mingguan & simulasi wawancara penuh."

        return ScholarshipQualificationAudit(
            scholarshipId = sch.id,
            title = sch.name,
            verdict = verdict,
            verdictBadge = badge,
            qualificationScore = cappedScore,
            syllabusCoverageSummary = "$qualifiedNodes/${requiredNodes.size} topik terkualifikasi (rata BKT $avgSyllabusBkt%)",
            mockExamSummary = bestMock?.let { "Terbaik ${it.scorePercent}% (${matchingMocks.size}x simulasi ${blueprint.shortBadge})" }
                ?: "Belum pernah ikut Mock ${blueprint.shortBadge}",
            englishSummary = "Writing ${latestWrBand?.let { "Band $it" } ?: "-"} · Speaking ${latestSpkBand?.let { "Band $it" } ?: "-"} (target >=$targetIelts)",
            oralInterviewSummary = "$substantiveOralCount rekaman substantif >=15d",
            dossierSummary = "${evalSch.docsReadyCount}/${evalSch.docsTotalCount} berkas · ${evalSch.stagesDoneCount}/${evalSch.stagesTotalCount} tahap",
            blockers = blockers,
            nextMilestone = nextMilestone,
            recommendedMockId = blueprint.id
        )
    }
}
