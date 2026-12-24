package com.lockin.app.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

enum class LearnerConfidence(val code: String, val label: String) {
    CONFIDENT("YAKIN", "Yakin"),
    UNSURE("RAGU", "Ragu / Ga Pede"),
    NO_CLUE("BELUM_PERNAH", "Belum Pernah / No Clue"),
    SKIPPED("KOSONG", "Lewati / Kosong")
}

data class AnswerEvaluation(
    val isCorrect: Boolean,
    val parsedValue: Double? = null,
    val errorTag: String,
    val diagnosticFeedback: String,
    val confidenceQuad: String = "",
    val processInefficiencies: List<String> = emptyList(),
    val nextTargetPrescription: String = "",
    val crossCheckAlerts: List<String> = emptyList(),
    val autopsyAngles: List<String> = emptyList()
)

/**
 * Evaluates user math/physics/logic answers safely across common formats:
 * "x = 5", "x=5.0", "3/2", "1,5", "12 J", "-4", arithmetic expressions ("1 + 2", "2^3", "sqrt(9)", "(4+6)/2"),
 * and semantic logic equivalences (contrapositive, quantifier negation).
 * Also classifies exact error types (SALAH_TANDA, TERBALIK_RASIO, FAKTOR_DUA, SELISIH_HITUNG)
 * so the weakness engine pinpoints HOW a mistake happened rather than just flagging right/wrong.
 */
object AnswerEvaluator {

    fun evaluate(
        problem: PracticeProblem,
        userAnswer: String,
        durationSeconds: Int,
        canvasErases: Int = 0,
        confidence: LearnerConfidence = LearnerConfidence.CONFIDENT,
        hintsUsed: Int = 0,
        canvasCandidateAnswer: String? = null,
        canvasStepsCount: Int = 0,
        workingNotes: String = "",
        historicalErrorCounts: Map<String, Int> = emptyMap(),
        problemLevel: Int = 1
    ): AnswerEvaluation {
        val base = evaluateCore(problem, userAnswer, durationSeconds, canvasErases, confidence, hintsUsed)
        return enrichWithCrossCheckAutopsy(
            base = base,
            problem = problem,
            userAnswer = userAnswer,
            durationSeconds = durationSeconds,
            canvasErases = canvasErases,
            confidence = confidence,
            hintsUsed = hintsUsed,
            canvasCandidateAnswer = canvasCandidateAnswer,
            canvasStepsCount = canvasStepsCount,
            workingNotes = workingNotes,
            historicalErrorCounts = historicalErrorCounts,
            problemLevel = problemLevel
        )
    }

    private fun enrichWithCrossCheckAutopsy(
        base: AnswerEvaluation,
        problem: PracticeProblem,
        userAnswer: String,
        durationSeconds: Int,
        canvasErases: Int,
        confidence: LearnerConfidence,
        hintsUsed: Int,
        canvasCandidateAnswer: String?,
        canvasStepsCount: Int,
        workingNotes: String,
        historicalErrorCounts: Map<String, Int>,
        problemLevel: Int
    ): AnswerEvaluation {
        val alerts = mutableListOf<String>()
        val extraIneffs = mutableListOf<String>()
        val expected = problem.expectedNumericAnswer
        val candNum = canvasCandidateAnswer?.let { parseMathNumber(it) }

        // 1. Cross-Check Canvas final line vs typed answer
        if (candNum != null && expected != null) {
            val tol = maxOf(0.02, abs(expected) * 0.015)
            val canvasRight = abs(candNum - expected) <= tol
            if (!base.isCorrect && canvasRight) {
                alerts.add("SLIP SALIN CANVAS: Coretan akhirmu ($canvasCandidateAnswer) sebenarnya sudah BENAR, tetapi jawaban yang diketik ('$userAnswer') meleset! Selalu verifikasi ulang angka sebelum submit.")
            } else if (base.parsedValue != null && abs(candNum - base.parsedValue) > tol) {
                alerts.add("DIVERGENSI PROSES: Hasil Canvas ($canvasCandidateAnswer) tidak cocok dengan jawaban yang diketik ('$userAnswer').")
            }
        }

        // 2. Process integrity check on Lv 3-4 (anti-guess / anti-skip-derivation)
        val hasWorking = canvasStepsCount >= 2 || workingNotes.trim().length >= 12
        if (base.isCorrect && problemLevel >= 3 && durationSeconds < 10 && !hasWorking) {
            extraIneffs.add("Selesai <10d di Lv $problemLevel tanpa jejak coretan/langkah: pastikan bukan tebakan dengan menjelaskan logikanya di Speaking Lab.")
        } else if (!base.isCorrect && problemLevel >= 2 && !hasWorking && confidence != LearnerConfidence.NO_CLUE && confidence != LearnerConfidence.SKIPPED) {
            extraIneffs.add("Tidak ada coretan/langkah tertulis: tulis rumus baris 1 di Canvas agar sumber salah hitung bisa dilokalisasi.")
        }

        // 3. Cross-Session Chronic Error DNA check
        val priorCount = historicalErrorCounts[base.errorTag] ?: 0
        if (!base.isCorrect && base.errorTag !in setOf("BELUM_PERNAH", "BELUM_TAHU") && priorCount >= 2) {
            alerts.add("POLA KRONIS TERDETEKSI: Kesalahan '${base.errorTag}' ini sudah terulang ${priorCount + 1}x di riwayatmu (bukan slip kebetulan). Wajib drill khusus anti-${base.errorTag} sebelum naik level!")
        } else if (base.errorTag == "RAGU_TAPI_BENAR" && priorCount >= 2) {
            alerts.add("POLA KURANG PEDE BERULANG: Kamu sudah ${priorCount + 1}x menjawab BENAR sambil ragu. Kemampuanmu lebih tinggi dari rasa percaya dirimu!")
        }

        // 4. 6-Angle Forensic Autopsy Summary
        val angles = listOf(
            "1. Ketepatan: ${if (base.isCorrect) "BENAR" else "BELUM TEPAT (${base.errorTag})"}${base.parsedValue?.let { " · terbaca $it" } ?: ""}",
            "2. Kalibrasi Diri: ${base.confidenceQuad.ifBlank { confidence.label }} (Hint: $hintsUsed · Tempo: ${durationSeconds}d)",
            "3. Proses & Coretan: ${if (canvasStepsCount > 0) "$canvasStepsCount langkah Canvas ($canvasErases hapus)" else if (workingNotes.isNotBlank()) "Catatan langkah tertulis" else "Tanpa jejak langkah"}",
            "4. Cross-Check Pola: ${alerts.firstOrNull() ?: "Tidak ada pola kronis/kontradiksi yang menonjol pada percobaan ini."}",
            "5. Arah Rekursif: ${base.nextTargetPrescription}"
        )

        val finalErrorTag = if (!base.isCorrect && candNum != null && expected != null &&
            abs(candNum - expected) <= maxOf(0.02, abs(expected) * 0.015)
        ) "SLIP_SALIN_CANVAS" else base.errorTag

        return base.copy(
            errorTag = finalErrorTag,
            processInefficiencies = (base.processInefficiencies + extraIneffs).distinct(),
            crossCheckAlerts = alerts,
            autopsyAngles = angles
        )
    }

    private fun evaluateCore(
        problem: PracticeProblem,
        userAnswer: String,
        durationSeconds: Int,
        canvasErases: Int = 0,
        confidence: LearnerConfidence = LearnerConfidence.CONFIDENT,
        hintsUsed: Int = 0
    ): AnswerEvaluation {
        val raw = userAnswer.trim()
        if (confidence == LearnerConfidence.NO_CLUE) {
            return AnswerEvaluation(
                isCorrect = false,
                errorTag = "BELUM_PERNAH",
                diagnosticFeedback = "Belum pernah dipelajari / no clue. Tidak apa-apa: sistem otomatis mengaktifkan mode Fondasi Nol (buka konsep dasar + Hint 1-3 dulu sebelum latihan mandiri).",
                confidenceQuad = "BELUM_PERNAH",
                processInefficiencies = listOf("Materi ini belum punya fondasi awal di memori."),
                nextTargetPrescription = "Pelajari 3 langkah solusi di bawah perlahan, lalu ulang 1 soal setara di Lv 1 dengan Hint 1 terbuka."
            )
        }
        if (raw.isBlank() || confidence == LearnerConfidence.SKIPPED) {
            return AnswerEvaluation(
                isCorrect = false,
                errorTag = "BELUM_TAHU",
                diagnosticFeedback = "Belum dijawab / lupa rumus. Sistem menandai celah dasar di bagian ini tanpa hukuman, agar soal berikutnya mulai dengan panduan langkah pertama.",
                confidenceQuad = "KOSONG",
                processInefficiencies = listOf("Belum mencoba langkah awal pada soal ini."),
                nextTargetPrescription = "Tulis rumus utama di baris pertama Canvas meski belum tahu angka akhirnya."
            )
        }

        val expected = problem.expectedNumericAnswer
        if (expected != null) {
            // Check explicit physical unit mismatch before numeric acceptance (e.g. "5 km/h" on an "m/s" problem)
            val unitConflict = detectPhysicalUnitConflict(problem.question, raw)
            if (unitConflict != null) {
                return AnswerEvaluation(
                    isCorrect = false,
                    parsedValue = parseMathNumber(raw),
                    errorTag = "SALAH_SATUAN",
                    diagnosticFeedback = "Satuan tidak sesuai ($unitConflict). Konversikan ke satuan yang diminta soal sebelum mengirim jawaban.",
                    confidenceQuad = if (confidence == LearnerConfidence.UNSURE) "RAGU_DAN_SALAH" else "YAKIN_TAPI_SALAH",
                    processInefficiencies = listOf("Konversi satuan SI terlewat ($unitConflict)."),
                    nextTargetPrescription = "Selalu periksa satuan target di akhir kalimat soal (mis. m/s, Joule, derajat, radian)."
                )
            }

            val parsedRaw = parseMathNumber(raw)
            // Interpret "50%", "1%", "0.5%" as probability/ratio when expected is in [0, 1]
            val parsed = if (parsedRaw != null && raw.trim().endsWith("%") && expected in 0.0..1.0 && parsedRaw > 0.0 && abs(parsedRaw - expected) > 0.005) {
                parsedRaw / 100.0
            } else {
                parsedRaw
            }
            if (parsed == null) {
                return AnswerEvaluation(
                    isCorrect = false,
                    errorTag = "FORMAT_JAWABAN",
                    diagnosticFeedback = "Format angka tidak terbaca ('$raw'). Tulis angka/ekspresi seperti '5', '3/2', 'sqrt(9)', atau '1.5'.",
                    confidenceQuad = if (confidence == LearnerConfidence.UNSURE) "RAGU_DAN_SALAH" else "YAKIN_TAPI_SALAH",
                    nextTargetPrescription = "Tulis hasil akhir dalam bentuk angka bersih, pecahan 'a/b', atau desimal."
                )
            }

            val tol = when {
                abs(expected) < 1e-9 -> 1e-4
                expected in 0.95..1.0 -> 0.0025
                abs(expected) < 0.5 -> maxOf(0.004, abs(expected) * 0.02)
                else -> maxOf(0.015, abs(expected) * 0.01)
            }
            if (abs(parsed - expected) <= tol) {
                val ineffs = buildList {
                    if (confidence == LearnerConfidence.UNSURE) {
                        add("Tahu tapi kurang pede: jawabanmu BENAR, namun kamu merasa ragu saat mengirim.")
                    }
                    if (hintsUsed >= 2) {
                        add("Ketergantungan Hint: masih membuka $hintsUsed Hint sebelum ketemu hasil akhir.")
                    } else if (hintsUsed == 1) {
                        add("Masih membuka 1 Hint konsep; uji 1 soal serupa tanpa Hint agar rumus menempel penuh.")
                    }
                    if (durationSeconds > 55) {
                        add("Tempo masih lambat (${durationSeconds}d vs target ujian <=45d).")
                    }
                    if (canvasErases >= 3) {
                        add("Banyak coret/hapus ulang di Canvas (${canvasErases}x): rencana langkah awal belum rapi.")
                    }
                    val strippedUnitsRaw = raw.replace(
                        Regex("(?i)(?<=\\d|\\)|\\s)(m/s\\^?2|m/s|km/jam|km/h|ksteps/s|rad/s|rev/s|bit/s|b/s)\\s*$"),
                        ""
                    ).trim()
                    val isUnsimplified = (strippedUnitsRaw.contains("+") || strippedUnitsRaw.contains("*") || strippedUnitsRaw.contains("/") || strippedUnitsRaw.contains("^")) &&
                        abs(expected - kotlin.math.round(expected)) <= 1e-6
                    if (isUnsimplified) {
                        add("Bentuk akhir belum disederhanakan ('$raw' bisa ditulis bersih sebagai '${kotlin.math.round(expected).toInt()}').")
                    }
                }
                val tag = when {
                    confidence == LearnerConfidence.UNSURE -> "RAGU_TAPI_BENAR"
                    hintsUsed >= 2 -> "BENAR_PAKAI_HINT"
                    durationSeconds > 65 -> "LAMBAT_TAPI_BENAR"
                    canvasErases >= 4 -> "BENAR_BANYAK_HAPUS"
                    else -> "LANCAR"
                }
                val quad = if (confidence == LearnerConfidence.UNSURE) "RAGU_TAPI_BENAR" else "YAKIN_BENAR"
                val note = when (tag) {
                    "RAGU_TAPI_BENAR" -> "Jawabanmu BENAR, tapi kamu masih kurang pede! Konsepnya sebenarnya sudah ada di kepalamu; yang kurang hanya refleks & validasi diri."
                    "BENAR_PAKAI_HINT" -> "Benar, tetapi masih terbantu $hintsUsed Hint. Coba soal setara berikutnya tanpa membuka Hint untuk menguji memori aktif."
                    "LAMBAT_TAPI_BENAR" -> "Benar (${durationSeconds}d), tetapi masih di atas target 45 detik. Biasakan potong langkah hitung yang berulang."
                    "BENAR_BANYAK_HAPUS" -> "Benar, namun ada ${canvasErases}x hapus ulang di Canvas. Susun rumus inti di baris 1 sebelum mulai menghitung."
                    else -> if (ineffs.isEmpty()) "Tepat, yakin, dan efisien (${durationSeconds}d)." else "Benar (${durationSeconds}d), dengan ${ineffs.size} catatan efisiensi proses."
                }
                val targetNext = when {
                    confidence == LearnerConfidence.UNSURE -> "Untuk menghilangkan ragu: kerjakan 2 soal setara tanpa Hint lalu jelaskan langkahnya 15 detik di Speaking Lab."
                    hintsUsed >= 2 -> "Untuk siap naik level: tuntaskan minimal 2 soal beruntun dengan 0 Hint."
                    durationSeconds > 55 -> "Untuk tembus >75% Debrecen / MEXT: turunkan waktu pengerjaan ke <=45 detik pada pola ini."
                    else -> "Pertahankan ritme <45 detik & coba jelaskan solusinya dalam bahasa Inggris di Speaking Lab."
                }
                return AnswerEvaluation(true, parsed, tag, note, quad, ineffs, targetNext)
            }

            // Classify exact mathematical mistake signature (check problem-specific trapDiagnostics FIRST!)
            val matchedTrap = problem.trapDiagnostics.firstOrNull { (trapVal, _) ->
                val trapTol = maxOf(0.02, abs(trapVal) * 0.015)
                abs(parsed - trapVal) <= trapTol
            }
            val rawErrTag: String
            val diag: String
            when {
                matchedTrap != null -> {
                    rawErrTag = "JEBAKAN_KONSEP"
                    diag = matchedTrap.second
                }
                abs(expected) > 0.01 && abs(parsed + expected) <= tol -> {
                    rawErrTag = "SALAH_TANDA"
                    diag = "Nilai magnitudo tepat tetapi tanda terbalik (terbaca $parsed, seharusnya $expected). Periksa minus pada pemindahan ruas."
                }
                abs(parsed) > 0.01 && abs(expected) > 0.01 && abs(parsed - (1.0 / expected)) <= 0.03 -> {
                    rawErrTag = "TERBALIK_RASIO"
                    diag = "Rasio terbalik (1/nilai target: terbaca $parsed vs $expected). Cek pembilang/penyebut atau sin/cos."
                }
                abs(expected) > 0.01 && (abs(parsed - expected * 2.0) <= tol || abs(parsed - expected / 2.0) <= tol) -> {
                    rawErrTag = "FAKTOR_DUA"
                    diag = "Meleset faktor 2x / 1/2 (terbaca $parsed vs $expected). Cek koefisien 2a atau rumus 1/2."
                }
                abs(expected) > 0.01 && (abs(parsed - expected * 10.0) <= tol * 10.0 || abs(parsed - expected / 10.0) <= tol) -> {
                    rawErrTag = "SALAH_DESIMAL_10X"
                    diag = "Meleset faktor 10x / letak koma desimal (terbaca $parsed vs $expected). Periksa konversi satuan atau pangkat 10."
                }
                abs(parsed - expected) <= maxOf(1.5, abs(expected) * 0.15) -> {
                    rawErrTag = "SELISIH_HITUNG"
                    diag = "Pendekatan hampir benar (terbaca $parsed, target $expected). Terjadi salah hitung aritmetika di langkah akhir."
                }
                durationSeconds < 12 -> {
                    rawErrTag = "TERBURU_BURU"
                    diag = "Terjawab dalam ${durationSeconds}d tetapi belum tepat. Cek ulang rumus sebelum submit."
                }
                else -> {
                    rawErrTag = "KONSEP_ATURAN"
                    diag = "Belum tepat ($parsed vs $expected). Tinjau rumus inti dan tulis langkah per baris di Canvas."
                }
            }
            val isHiddenMisconception = confidence == LearnerConfidence.CONFIDENT &&
                rawErrTag in setOf("SALAH_TANDA", "TERBALIK_RASIO", "FAKTOR_DUA", "KONSEP_ATURAN")
            val quad = if (confidence == LearnerConfidence.CONFIDENT) "YAKIN_TAPI_SALAH" else "RAGU_DAN_SALAH"
            val finalDiag = if (isHiddenMisconception) {
                "MISKONSEPSI TERSEMBUNYI (Yakin tapi Salah): $diag"
            } else diag
            val ineffs = buildList {
                if (isHiddenMisconception) add("Miskonsepsi tingkat tinggi: terasa yakin saat menjawab padahal meleset pada $rawErrTag.")
                if (durationSeconds < 12) add("Menjawab terlalu cepat (${durationSeconds}d) tanpa cek substitusi balik.")
                if (canvasErases >= 3) add("Terjadi ${canvasErases}x hapus ulang di Canvas sebelum menyerah.")
            }
            val targetNext = when (rawErrTag) {
                "SALAH_TANDA" -> "Biasakan 5 detik cek tanda (+/-) di setiap perpindahan suku sebelum klik Periksa."
                "TERBALIK_RASIO", "FAKTOR_DUA" -> "Tulis rumus lengkap dengan variabel (bukan langsung angka) di baris 1 Canvas."
                else -> "Baca langkah 1-2 di bawah, klik 'Ulang Pola', lalu selesaikan 1 soal setara sampai tuntas."
            }
            return AnswerEvaluation(false, parsed, rawErrTag, finalDiag, quad, ineffs, targetNext)
        }

        // Non-numeric / logic propositions evaluated semantically (not naive substring matching)
        val matched = evaluateLogicProposition(problem, raw)
        val ineffs = buildList {
            if (matched && confidence == LearnerConfidence.UNSURE) add("Tahu tapi kurang pede: logika benar, tapi kamu masih ragu.")
            if (matched && hintsUsed >= 2) add("Benar dengan bantuan $hintsUsed Hint; latih 1 soal lagi tanpa Hint.")
            if (matched && durationSeconds > 55) add("Benar, tapi masih butuh ${durationSeconds}d (target <=45d).")
        }
        val tag = when {
            matched && confidence == LearnerConfidence.UNSURE -> "RAGU_TAPI_BENAR"
            matched && hintsUsed >= 2 -> "BENAR_PAKAI_HINT"
            matched && durationSeconds > 65 -> "LAMBAT_TAPI_BENAR"
            matched -> "LANCAR"
            durationSeconds < 12 -> "TERBURU_BURU"
            else -> "KONSEP_LOGIKA"
        }
        val quad = when {
            matched && confidence == LearnerConfidence.UNSURE -> "RAGU_TAPI_BENAR"
            matched -> "YAKIN_BENAR"
            confidence == LearnerConfidence.CONFIDENT -> "YAKIN_TAPI_SALAH"
            else -> "RAGU_DAN_SALAH"
        }
        val msg = when {
            matched && confidence == LearnerConfidence.UNSURE -> "Pernyataan logika BENAR, meski kamu sempat ragu. Percayai aturan ekuivalensinya!"
            matched -> "Pernyataan logika tepat."
            confidence == LearnerConfidence.CONFIDENT -> "MISKONSEPSI TERSEMBUNYI (Yakin tapi Salah): ekuivalensi/negasi logika belum tepat. Cek arah (~Q -> ~P), De Morgan (~P atau ~Q), atau syarat cukup vs perlu."
            else -> "Ekuivalensi atau negasi logika belum tepat. Cek arah implikasi (~Q -> ~P), Hukum De Morgan (~P atau ~Q), dan negasi kuantor (<= 0)."
        }
        val targetNext = if (matched) {
            "Coba ucapkan pernyataan logika ini dalam bahasa Inggris ('If not Q, then not P') di Speaking Lab."
        } else {
            "Tulis tabel kebenaran P dan Q singkat (2x2) agar tidak tertukar antara kontraposisi, konvers, dan invers."
        }
        return AnswerEvaluation(matched, null, tag, msg, quad, ineffs, targetNext)
    }

    /**
     * Semantic logic evaluator handling contrapositive (~Q -> ~P) and quantifier negation
     * (universal -> existential + negated predicate), accepting symbols (!, ~, ¬, ->, →, <=, ≤)
     * while rejecting wrong predicates such as "terdapat x sehingga f(x) > 0".
     */
    private fun evaluateLogicProposition(problem: PracticeProblem, raw: String): Boolean {
        val canonical = canonicalizeLogic(raw)
        val acceptedCanonical = problem.acceptedTextAnswers.map { canonicalizeLogic(it) }.filter { it.isNotBlank() }

        // Direct exact canonical match
        if (acceptedCanonical.any { canonical == it }) return true

        val isContrapositive = acceptedCanonical.any { it.contains("~q -> ~p") }
        if (isContrapositive) {
            // Symbolic form: ~q -> ~p (already canonicalized from !Q -> !P, ¬Q → ¬P, not q implies not p)
            if (Regex("(^|\\s)~q\\s*->\\s*~p(\\s|$)").containsMatchIn(canonical)) return true
            // Reject conjunctions or disjunctions ("jika error != 0 DAN sistem tidak stabil", "... atau ...")
            val usesWrongConnective = Regex("\\b(dan|and|atau|or)\\b").containsMatchIn(canonical) && !canonical.contains("->")
            if (usesWrongConnective) return false
            // Prose form (Indonesian & English): "jika error tidak menuju nol maka sistem tidak stabil" / "if error does not approach zero, then the system is not stable"
            val hasNegatedError = canonical.contains("error") &&
                (canonical.contains("tidak menuju nol") || canonical.contains("~ menuju nol") ||
                    canonical.contains("does not approach zero") || canonical.contains("not approach zero") ||
                    canonical.contains("tidak menuju 0") || canonical.contains("tidak 0") ||
                    canonical.contains("!= 0") || canonical.contains("~= 0") || canonical.contains("tidak nol"))
            val hasNegatedStable = (canonical.contains("tidak stabil") || canonical.contains("~ stabil") ||
                canonical.contains("tak stabil") || canonical.contains("not stable") || canonical.contains("unstable"))
            if (hasNegatedError && hasNegatedStable) {
                val errPos = canonical.indexOf("error")
                val stabPos = maxOf(canonical.indexOf("stabil"), canonical.indexOf("stable"))
                if (errPos in 0 until stabPos) return true
            }
            return false
        }

        val isQuantifierNegation = acceptedCanonical.any { it.contains("<= 0") || it.contains("<=0") }
        if (isQuantifierNegation) {
            // Strictly reject universal non-existence ("tidak ada x", "no x", "tidak terdapat x")
            val negatesExistence = Regex("\\b(tidak ada|tak ada|tidak terdapat|tak terdapat|no|none)\\s+x\\b").containsMatchIn(canonical)
            if (negatesExistence) return false
            // Special case: "tidak semua x, f(x) > 0" === ~(forall x, f(x) > 0) === exists x, f(x) <= 0 (TRUE),
            // whereas "tidak semua x, f(x) <= 0" === exists x, f(x) > 0 (FALSE - logical opposite!)
            val usesNotAll = Regex("\\b(tidak semua|not all)\\s+x\\b").containsMatchIn(canonical)
            val hasNegatedPredicate = canonical.contains("<= 0") ||
                canonical.contains("<=0") ||
                canonical.contains("0 >= f(x)") ||
                canonical.contains("0>=f(x)") ||
                canonical.contains("kurang dari atau sama dengan 0") ||
                canonical.contains("kurang dari sama dengan 0") ||
                canonical.contains("tidak lebih besar dari 0") ||
                canonical.contains("tidak lebih dari 0") ||
                canonical.contains("tidak positif") ||
                canonical.contains("non-positif") ||
                canonical.contains("nonpositif") ||
                canonical.contains("tidak > 0") ||
                Regex("~\\s*\\(?f\\(x\\)\\s*>\\s*0\\)?").containsMatchIn(canonical) ||
                canonical.contains("not f(x) > 0")
            val hasPositivePredicate = !hasNegatedPredicate && (canonical.contains("> 0") || canonical.contains(">0"))
            if (usesNotAll) {
                return hasPositivePredicate
            }
            val hasExistential = Regex("(^|\\s)(ada|terdapat|beberapa|untuk suatu|suatu|exists|exist|there exists|some|\u2203)\\b.*?\\bx\\b").containsMatchIn(canonical) ||
                canonical.contains("exists x") || canonical.contains("ada x") || canonical.contains("terdapat x") || canonical.contains("untuk suatu x")
            return hasExistential && hasNegatedPredicate && !hasPositivePredicate
        }

        // De Morgan's law semantic check: ~(P and Q) <=> ~P or ~Q (accepts 'v', 'atau', 'or', '||', '∨')
        val isDeMorgan = acceptedCanonical.any { it.contains("~p or ~q") || it.contains("~p atau ~q") }
        if (isDeMorgan) {
            // Reject double-negation wrapper like ~(~p or ~q) or bukan (~p or ~q)
            if (Regex("(?:~|\\bbukan\\b)\\s*\\([^)]*~p[^)]*~q[^)]*\\)").containsMatchIn(canonical)) return false
            val hasOr = Regex("\\b(atau|or|v)\\b|\\|\\||\\u2228").containsMatchIn(canonical)
            val hasAndOnly = Regex("\\b(dan|and)\\b|&&|\\u2227").containsMatchIn(canonical) && !hasOr
            if (hasAndOnly) return false
            val symbolicMatch = hasOr && canonical.contains("~p") && canonical.contains("~q")
            val proseMatch = hasOr &&
                (canonical.contains("tidak aktif") || canonical.contains("mati") || canonical.contains("nonaktif") || canonical.contains("non-aktif") || canonical.contains("non aktif") || canonical.contains("inactive")) &&
                (canonical.contains("tidak penuh") || canonical.contains("kosong") || canonical.contains("belum penuh") || canonical.contains("not full"))
            if (symbolicMatch || proseMatch) return true
        }

        // Necessary vs Sufficient condition semantic check
        val isSufficient = acceptedCanonical.any { it == "cukup" || it == "sufficient" }
        if (isSufficient) {
            // Reject reversed role ("q adalah syarat cukup bagi p")
            if (Regex("\\bq\\s+(adalah\\s+|merupakan\\s+)?(syarat\\s+)?(cukup|sufficient)\\b").containsMatchIn(canonical)) return false
            val negatesSufficient = Regex("\\b(tidak|bukan|not)\\s+(syarat\\s+)?(cukup|sufficient)\\b").containsMatchIn(canonical)
            if (negatesSufficient) return false
            val saysSufficient = Regex("\\b(cukup|sufficient)\\b").containsMatchIn(canonical)
            // Strip parenthetical note about Q ("(q adalah syarat perlu)") or qualified "tidak selalu perlu" before checking positive necessary claim for P
            val cleanedForP = canonical
                .replace(Regex("\\([^)]*\\bq\\b[^)]*\\)"), " ")
                .replace(Regex("\\b(bukan|tidak|not)(\\s+selalu|\\s+harus)?\\s+(syarat\\s+)?(perlu|necessary)\\b"), " ")
            val saysNecessaryPositively = Regex("\\b(perlu|necessary)\\b").containsMatchIn(cleanedForP)
            if (saysSufficient && !saysNecessaryPositively) return true
        }

        // General non-logic text fallback: require exact normalized match or whole-clause containment when >= 12 chars
        val normUser = normalizeProse(raw)
        return problem.acceptedTextAnswers.any { accepted ->
            val normAcc = normalizeProse(accepted)
            normAcc.isNotBlank() && (normUser == normAcc || (normAcc.length >= 12 && normUser.contains(normAcc)))
        }
    }

    private fun canonicalizeLogic(text: String): String {
        var s = text.lowercase()
            .replace("\u00AC", "~")
            .replace("!", "~")
            .replace("\u2192", " -> ")
            .replace("=>", " -> ")
            .replace("->", " -> ")
            .replace("\u2264", " <= ")
            .replace("<=", " <= ")
            .replace("\u2265", " >= ")
            .replace(">=", " >= ")
            .replace("\u2203", " exists ")
            .replace("\u2200", " forall ")
            .replace(Regex("\\b(not|tidak|bukan)\\s*\\(\\s*([pq])\\s*\\)"), "~$2")
            .replace(Regex("\\b(not|tidak|bukan)\\s+([pq])\\b"), "~$2")
            .replace(Regex("\\b(implies|maka|then)\\b"), " -> ")
            .replace(Regex(",\\s*->"), " ->")
            .replace(Regex("~\\s+([pq])\\b"), "~$1")
            .replace(Regex("\\s+"), " ")
            .trim()
        // Normalize "f ( x )" -> "f(x)"
        s = s.replace(Regex("f\\s*\\(\\s*x\\s*\\)"), "f(x)")
        return s
    }

    private fun detectPhysicalUnitConflict(question: String, rawAnswer: String): String? {
        val q = question.lowercase()
        val a = rawAnswer.lowercase().trim()
        val userKmH = Regex("(?<=\\d|\\s)(km/h|km/jam)\\s*$").containsMatchIn(a)
        val userMs = Regex("(?<=\\d|\\s)m/s\\s*$").containsMatchIn(a)
        val userCm = Regex("(?<=\\d|\\s)cm\\s*$").containsMatchIn(a)
        val userRad = Regex("(?<=\\d|\\s)rad\\s*$").containsMatchIn(a)
        val userDeg = Regex("(?<=\\d|\\s)(deg|derajat|\u00B0)\\s*$").containsMatchIn(a)

        return when {
            userKmH && (q.contains("dalam m/s") || q.contains("(m/s)") || q.contains("ke m/s")) -> "km/h vs m/s"
            userMs && (q.contains("dalam km/h") || q.contains("dalam km/jam")) -> "m/s vs km/jam"
            userCm && (q.contains("dalam meter") || q.contains("(m)")) && !q.contains("cm") -> "cm vs m"
            userRad && (q.contains("derajat") || q.contains("degree")) -> "rad vs derajat"
            userDeg && q.contains("radian") && !q.contains("derajat") -> "derajat vs radian"
            else -> null
        }
    }

    /**
     * Parses numeric values & full arithmetic expressions like:
     * "-3/4", "x = 7.5", "1,5", "18 J", "det(A) = -2", "1 + 2", "2^3", "sqrt(9)", "(4+6)/2", "2(3+1)".
     */
    fun parseMathNumber(input: String): Double? {
        val rawLower = input.trim().lowercase()
        // Reject negated prose answers like "bukan 7", "tidak 5", "not 7"
        if (Regex("^(?:bukan|tidak|not|never)\\b").containsMatchIn(rawLower)) return null

        // Reject multi-root lists like "2, 5" or "x = 2, x = 5" from silently turning into "2.5" or "5"
        if (Regex("\\d\\s*,\\s+[+-]?\\d").containsMatchIn(input.trim()) ||
            Regex("=.*=\\s*").containsMatchIn(input.trim())) {
            return null
        }

        var s = input.trim()
            // Strip comma thousands separators ONLY for non-zero leading integers like "1,000" or "12,500"
            // Never corrupt Indonesian 3-digit decimals like "0,999" or "0,125"
            .replace(Regex("(?<=\\b[1-9]\\d{0,2}),(?=\\d{3}(?:,\\d{3})*(?:\\D|$))"), "")
            .replace(",", ".")
            .replace("\u2212", "-")
            .replace("\u2013", "-")
            .replace("\u2014", "-")
            .replace("\u00D7", "*")
            .replace("\u00F7", "/")
            .replace("\u221A", "sqrt")
            .replace("\u03C0", "pi")
            // Support scientific notation typed with 'x': "2.5 x 10^-3" -> "2.5*10^-3"
            .replace(Regex("(?<=\\d)\\s*[xX]\\s*(?=10\\^)"), "*")

        if (s.contains("=")) {
            val lhs = s.substringBeforeLast("=").trim()
            // Only accept simple assignment labels like "x = 7", "det(A) = -2", "v_max = 10",
            // NOT full arithmetic equations like "2x + 3 = 7"
            if (Regex("[+\\-*/^]").containsMatchIn(lhs) && !lhs.contains("(")) {
                return null
            }
            s = s.substringAfterLast("=").trim()
        }
        // Strip trailing physical & engineering unit tokens ONLY when preceded by a digit, ')', or whitespace (never strip algebraic variable 'x'!)
        s = s.replace(
            Regex("(?i)(?<=\\d|\\)|\\s)(m/s\\^?2|m/s|km/jam|km/h|ksteps/s|m\\^2|m2|n\\*m|n\\.m|ohm|\u03A9|joule|newton|watt|volt|ampere|derajat|deg|rad|meter|detik|piksel|pixel|px|bytes?|bits?|warps?|fps|atm|db|khz|mhz|ghz|hz|kg|mg|cm|mm|nm|ms|us|\u03BCs|uj|\u03BCj|kb|mb|gb|m|j|n|w|v|a|s|\u00B0|%)\\s*$"),
            ""
        ).trim()
        if (s.isBlank()) return null

        // 0. Normalize spoken English math phrases ("minus three halves", "one hundred forty four", "square root of 2")
        val spokenNormalized = spokenMathToSymbolic(s)

        // 1. Try full recursive-descent math expression parser first
        evalMathExpression(s)?.let { if (it.isFinite()) return it }
        if (spokenNormalized != s) {
            evalMathExpression(spokenNormalized)?.let { if (it.isFinite()) return it }
        }

        // 2. Fallback: extract trailing math expression after prose prefix like "jawabannya adalah 3/2" or "the answer is -3/2"
        for (cand in listOf(s, spokenNormalized).distinct()) {
            val match = Regex("(?:^|\\s)([+-]?(?:(?:sqrt|sin|cos|tan|ln|log|abs)\\([^)]+\\)|\\([^)]+\\)|\\d+(?:\\.\\d+)?(?:[eE][+-]?\\d+)?)(?:\\s*[+\\-*/^]\\s*(?:(?:sqrt|sin|cos|tan|ln|log|abs)\\([^)]+\\)|\\([^)]+\\)|[+-]?\\d+(?:\\.\\d+)?(?:[eE][+-]?\\d+)?))*)\\s*$")
                .find(cand)
            val afterProse = match?.groupValues?.get(1)?.trim()
            if (!afterProse.isNullOrBlank() && afterProse != cand) {
                val prefixBefore = cand.substring(0, match.range.first).lowercase()
                if (Regex("\\b(bukan|tidak|not|never)\\s*$").containsMatchIn(prefixBefore)) continue
                evalMathExpression(afterProse)?.let { if (it.isFinite()) return it }
            }
        }
        return null
    }

    /**
     * Converts spoken English math expressions from ASR into symbolic math expressions:
     * e.g. "minus three halves" -> "-3/2", "one hundred forty four" -> "144", "square root of two" -> "sqrt(2)".
     */
    fun spokenMathToSymbolic(input: String): String {
        var s = input.lowercase().trim()
        val ones = mapOf(
            "zero" to 0, "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5,
            "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10,
            "eleven" to 11, "twelve" to 12, "thirteen" to 13, "fourteen" to 14, "fifteen" to 15,
            "sixteen" to 16, "seventeen" to 17, "eighteen" to 18, "nineteen" to 19
        )
        val tens = mapOf(
            "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50,
            "sixty" to 60, "seventy" to 70, "eighty" to 80, "ninety" to 90
        )
        // Compound tens like "twenty five" -> "25"
        for ((tWord, tVal) in tens) {
            for ((oWord, oVal) in ones) {
                if (oVal in 1..9) {
                    s = s.replace(Regex("\\b$tWord[\\s-]+$oWord\\b"), "${tVal + oVal}")
                }
            }
            s = s.replace(Regex("\\b$tWord\\b"), "$tVal")
        }
        for ((oWord, oVal) in ones) {
            s = s.replace(Regex("\\b$oWord\\b"), "$oVal")
        }
        // Compose hundreds & thousands ("1 hundred 44" -> "144", "2 thousand 500" -> "2500")
        s = Regex("\\b(\\d+)\\s+hundred(?:\\s+and)?\\s+(\\d{1,2})\\b").replace(s) { m ->
            val h = m.groupValues[1].toIntOrNull() ?: 0
            val r = m.groupValues[2].toIntOrNull() ?: 0
            "${h * 100 + r}"
        }
        s = Regex("\\b(\\d+)\\s+hundred\\b").replace(s) { m ->
            val h = m.groupValues[1].toIntOrNull() ?: 0
            "${h * 100}"
        }
        s = Regex("\\b(\\d+)\\s+thousand(?:\\s+and)?\\s+(\\d{1,3})\\b").replace(s) { m ->
            val k = m.groupValues[1].toIntOrNull() ?: 0
            val r = m.groupValues[2].toIntOrNull() ?: 0
            "${k * 1000 + r}"
        }
        s = Regex("\\b(\\d+)\\s+thousand\\b").replace(s) { m ->
            val k = m.groupValues[1].toIntOrNull() ?: 0
            "${k * 1000}"
        }
        s = s.replace(Regex("\\b(negative|minus)\\s+"), "-")
            .replace(Regex("\\bplus\\b"), "+")
            .replace(Regex("\\s*\\b(times|multiplied by)\\b\\s*"), "*")
            .replace(Regex("\\s*\\b(divided by|over)\\b\\s*"), "/")
            .replace(Regex("\\s+\\bpoint\\s+(\\d+)"), ".$1")
            .replace(Regex("\\bpoint\\s+(\\d+)"), ".$1")
            .replace(Regex("(-?\\d+(?:\\.\\d+)?)\\s+halves\\b"), "($1/2)")
            .replace(Regex("\\ba\\s+half\\b|\\bone\\s+half\\b|\\b1\\s+half\\b"), "(1/2)")
            .replace(Regex("(-?\\d+(?:\\.\\d+)?)\\s+thirds?\\b"), "($1/3)")
            .replace(Regex("(-?\\d+(?:\\.\\d+)?)\\s+(quarters?|fourths?)\\b"), "($1/4)")
            .replace(Regex("(-?\\d+(?:\\.\\d+)?)\\s+squared\\b"), "($1)^2")
            .replace(Regex("(-?\\d+(?:\\.\\d+)?)\\s+cubed\\b"), "($1)^3")
            .replace(Regex("\\bsquare\\s+root\\s+of\\s+(-?\\d+(?:\\.\\d+)?)"), "sqrt($1)")
            .replace(Regex("\\bsine\\s+of\\s+(-?\\d+(?:\\.\\d+)?)"), "sin($1)")
            .replace(Regex("\\bcosine\\s+of\\s+(-?\\d+(?:\\.\\d+)?)"), "cos($1)")
            .replace(Regex("\\btangent\\s+of\\s+(-?\\d+(?:\\.\\d+)?)"), "tan($1)")
            .replace(Regex("\\s+"), " ")
            .trim()
        return s
    }

    /**
     * Recursive-descent arithmetic expression evaluator:
     * expr   := term (('+' | '-') term)*
     * term   := power (('*' | '/' | implicit-mult) power)*
     * power  := unary ('^' power)?
     * unary  := ('+' | '-') unary | primary
     * primary:= number | 'pi' | func '(' expr ')' | '(' expr ')'
     */
    private fun evalMathExpression(raw: String): Double? {
        val str = raw.replace(Regex("\\s+"), "").lowercase()
        if (str.isEmpty()) return null
        return ExprParser(str).parseAll()
    }

    private class ExprParser(private val str: String) {
        private var pos = 0

        private fun peek(): Char? = if (pos < str.length) str[pos] else null

        fun parseAll(): Double? {
            val value = parseExpr() ?: return null
            return if (pos == str.length && value.isFinite()) value else null
        }

        private fun parseExpr(): Double? {
            var left = parseTerm() ?: return null
            while (true) {
                when (peek()) {
                    '+' -> {
                        pos++
                        val right = parseTerm() ?: return null
                        left += right
                    }
                    '-' -> {
                        pos++
                        val right = parseTerm() ?: return null
                        left -= right
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseTerm(): Double? {
            var left = parseUnary() ?: return null
            while (true) {
                val ch = peek()
                when {
                    ch == '*' -> {
                        pos++
                        val right = parseUnary() ?: return null
                        left *= right
                    }
                    ch == '/' -> {
                        pos++
                        val right = parseUnary() ?: return null
                        if (abs(right) <= 1e-12) return null
                        left /= right
                    }
                    ch == '(' || (ch != null && ch.isLetter()) -> {
                        val right = parseUnary() ?: return null
                        left *= right
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseUnary(): Double? = when (peek()) {
            '+' -> {
                pos++
                parseUnary()
            }
            '-' -> {
                pos++
                parseUnary()?.let { -it }
            }
            else -> parsePower()
        }

        private fun parsePower(): Double? {
            val base = parsePrimary() ?: return null
            if (peek() == '^') {
                pos++
                val exp = parseUnary() ?: return null
                return base.pow(exp)
            }
            return base
        }

        private fun parsePrimary(): Double? {
            val ch = peek() ?: return null
            if (ch == '(') {
                pos++
                val v = parseExpr() ?: return null
                if (peek() != ')') return null
                pos++
                return v
            }
            if (str.startsWith("sqrt", pos)) {
                pos += 4
                val arg = if (peek() == '(') {
                    pos++
                    val inner = parseExpr() ?: return null
                    if (peek() != ')') return null
                    pos++
                    inner
                } else {
                    parsePrimary() ?: return null
                }
                return if (arg < 0.0) null else sqrt(arg)
            }
            if (str.startsWith("abs", pos)) {
                pos += 3
                if (peek() != '(') return null
                pos++
                val inner = parseExpr() ?: return null
                if (peek() != ')') return null
                pos++
                return abs(inner)
            }
            if (str.startsWith("sin", pos) || str.startsWith("cos", pos) || str.startsWith("tan", pos)) {
                val fn = str.substring(pos, pos + 3)
                pos += 3
                if (peek() != '(') return null
                pos++
                val argStart = pos
                val inner = parseExpr() ?: return null
                val argRaw = str.substring(argStart, pos)
                if (peek() != ')') return null
                pos++
                // If expression explicitly uses pi, keep radians (e.g., sin(3*pi)); otherwise treat common degree angles as degrees
                val usesPi = argRaw.contains("pi")
                val rad = if (!usesPi && (abs(inner) > 2.0 * PI || (abs(inner) >= 15.0 && abs(inner % 15.0) < 1e-6))) {
                    Math.toRadians(inner)
                } else inner
                return when (fn) {
                    "sin" -> kotlin.math.sin(rad)
                    "cos" -> kotlin.math.cos(rad)
                    else -> kotlin.math.tan(rad)
                }
            }
            if (str.startsWith("ln", pos)) {
                pos += 2
                if (peek() != '(') return null
                pos++
                val inner = parseExpr() ?: return null
                if (peek() != ')') return null
                pos++
                return if (inner <= 0.0) null else kotlin.math.ln(inner)
            }
            if (str.startsWith("log", pos)) {
                pos += 3
                if (peek() != '(') return null
                pos++
                val inner = parseExpr() ?: return null
                if (peek() != ')') return null
                pos++
                return if (inner <= 0.0) null else kotlin.math.log10(inner)
            }
            if (str.startsWith("pi", pos)) {
                pos += 2
                return PI
            }
            val start = pos
            var hasDot = false
            while (pos < str.length) {
                val c = str[pos]
                if (c.isDigit()) {
                    pos++
                } else if (c == '.' && !hasDot) {
                    hasDot = true
                    pos++
                } else {
                    break
                }
            }
            if (pos == start) return null
            // Support scientific notation like 1.5e-3 or 2e4
            if (pos < str.length && str[pos] == 'e') {
                val expStart = pos
                pos++
                if (pos < str.length && (str[pos] == '+' || str[pos] == '-')) pos++
                val digitStart = pos
                while (pos < str.length && str[pos].isDigit()) pos++
                if (pos == digitStart) {
                    pos = expStart
                }
            }
            return str.substring(start, pos).toDoubleOrNull()
        }
    }

    private fun normalizeProse(text: String): String =
        text.lowercase()
            .replace(Regex("[^a-z0-9~<>=-]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
}
