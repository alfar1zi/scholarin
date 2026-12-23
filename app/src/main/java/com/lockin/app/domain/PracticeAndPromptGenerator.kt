package com.lockin.app.domain

import kotlin.math.pow
import kotlin.random.Random

data class PracticeProblem(
    val id: String,
    val nodeId: String,
    val topicLabel: String,
    val question: String,
    val expectedNumericAnswer: Double? = null,
    val acceptedTextAnswers: List<String> = emptyList(),
    val solutionSteps: List<String>,
    val oralEnglishHint: String,
    val hints: List<String> = emptyList(),
    val speakingFrame: List<String> = emptyList(),
    val difficulty: String = "STANDARD",
    val adaptiveTip: String = "",
    val level: Int = 1,
    val levelLabel: String = "Lv 1 · Fondasi",
    val examTag: String = "SH Debrecen · MEXT · GKS",
    val conceptSummary: String = "",
    val firstPrincipleIntro: String = "",
    val trapDiagnostics: List<Pair<Double, String>> = emptyList()
)

data class InterviewPrompt(
    val id: String,
    val category: String,
    val prompt: String,
    val keyPointsToHit: List<String>,
    val speakingFrame: List<String> = listOf(
        "1. Buka: Directly state your main point in one sentence.",
        "2. Bukti: Give one concrete project, metric, or technical example.",
        "3. Tutup: Connect back to your study goal in Perception & Autonomy."
    )
)

data class IeltsSpeakingPrompt(
    val id: String,
    val part: String, // "Part 1", "Part 2", "Part 3"
    val topic: String,
    val prompt: String,
    val prepOutline: List<String>,
    val bridgePhrases: List<String>
)

object PracticeAndPromptGenerator {

    fun generateAdaptiveProblem(
        report: WeaknessReport,
        preferredNodeId: String? = null,
        seed: Long = System.nanoTime(),
        forcedLevel: Int? = null
    ): PracticeProblem {
        val targetNode = preferredNodeId?.takeIf { it.isNotBlank() } ?: report.weakestNodeId
        val resolvedLevel = forcedLevel?.coerceIn(1, 4)
            ?: MasteryLevel.fromDifficultyCode(report.recommendedDifficulty).level
        val difficultyCode = if (forcedLevel != null) {
            MasteryLevel.fromLevel(resolvedLevel).code
        } else {
            report.recommendedDifficulty
        }
        val raw = generateMathOrPhysicsProblem(targetNode, seed, difficultyCode, resolvedLevel)
        val extraTip = report.coachingRules.firstOrNull() ?: report.adaptiveFocusNote
        return raw.copy(
            difficulty = difficultyCode,
            level = resolvedLevel,
            levelLabel = MasteryLevel.fromLevel(resolvedLevel).fullLabel,
            adaptiveTip = extraTip
        )
    }

    fun generateMathOrPhysicsProblem(
        nodeId: String,
        seed: Long = System.nanoTime(),
        difficulty: String = "STANDARD",
        forcedLevel: Int? = null
    ): PracticeProblem {
        val rng = Random(seed)
        val level = (forcedLevel ?: MasteryLevel.fromDifficultyCode(difficulty).level).coerceIn(1, 4)
        val levelEnum = MasteryLevel.fromLevel(level)
        val raw = when {
            ResearchEngineeringProblemGenerator.isFrontierNode(nodeId) ->
                ResearchEngineeringProblemGenerator.generate(nodeId, level, rng)
            nodeId == "math_b1_algebra" -> generateAlgebra(rng, nodeId, level)
            nodeId == "math_b2_functions" -> generateFunctions(rng, nodeId, level)
            nodeId == "math_b3_trig" -> generateTrig(rng, nodeId, level)
            nodeId == "math_b4_calculus" -> generateCalculus(rng, nodeId, level)
            nodeId == "math_b5_sequences" -> generateSequences(rng, nodeId, level)
            nodeId == "math_b6_combinatorics" -> generateCombinatorics(rng, nodeId, level)
            nodeId == "math_b7_matrices_vectors" -> generateMatrixVector(rng, nodeId, level)
            nodeId == "math_b8_logic" -> generateLogic(rng, nodeId, level)
            nodeId == "phys_mext_core" -> generatePhysics(rng, nodeId, level)
            nodeId == "jp_mext_n5_n4" -> generateJapaneseMext(rng, nodeId, level)
            else -> generateAlgebra(rng, "math_b1_algebra", level)
        }
        return enrichScaffolding(
            raw.copy(
                id = "${raw.id}_L${level}_${rng.nextInt(100000)}",
                difficulty = levelEnum.code,
                level = level,
                levelLabel = levelEnum.fullLabel
            )
        )
    }

    private fun enrichScaffolding(p: PracticeProblem): PracticeProblem {
        val concept = p.conceptSummary.ifBlank { defaultConceptSummary(p.nodeId, p.level) }
        val ped = FirstPrinciplesPedagogyEngine.enrich(p)
        val autoHints = if (p.hints.size >= 3) p.hints else ped.surgicalHints
        val autoFrame = if (p.speakingFrame.isNotEmpty()) p.speakingFrame else listOf(
            "1. Buka (Identifikasi): 'First, let me identify the given equation/values for ${p.topicLabel}.'",
            "2. Langkah (Metode): '${p.oralEnglishHint}'",
            "3. Tutup (Verifikasi): 'Therefore, substituting the values gives the final result, which satisfies the condition.'"
        )
        return p.copy(
            conceptSummary = concept,
            firstPrincipleIntro = p.firstPrincipleIntro.ifBlank { ped.firstPrincipleIntro },
            solutionSteps = ped.enrichedSolutionSteps,
            hints = autoHints,
            speakingFrame = autoFrame
        )
    }

    /**
     * Generates 3 strictly non-leaking, level-aware Indonesian hints for Written Practice.
     * NEVER leaks the final numeric/text answer and NEVER mixes Oral English hints into Written Practice.
     */
    private fun buildLevelAwareHints(p: PracticeProblem, concept: String): List<String> {
        val safeStep1 = sanitizeHintStep(p.solutionSteps.firstOrNull().orEmpty(), p.expectedNumericAnswer)
        val hint1 = when (p.level) {
            1 -> "Konsep Dasar (Lv 1): $concept"
            2 -> "Rumus & Pola (Lv 2): $concept"
            3 -> "Identifikasi Jebakan (Lv 3): $concept"
            else -> "Strategi Utama (Lv 4): $concept"
        }
        val hint2 = when {
            safeStep1.isNotBlank() && p.level <= 2 ->
                "Langkah Pertama: $safeStep1 Tulis di baris 1 Canvas lalu lanjutkan substitusi pelan-pelan."
            safeStep1.isNotBlank() ->
                "Arah Mulai: $safeStep1 Jangan terburu-buru; cek domain/tanda sebelum menyederhanakan."
            else ->
                "Langkah Pertama: Tuliskan dulu besaran yang diketahui dan ubah ke bentuk persamaan standar sebelum menghitung."
        }
        val hint3 = when (p.nodeId) {
            "math_b1_algebra" -> if (p.level >= 3) {
                "Cek Jebakan Akhir: Pastikan syarat domain terpenuhi (bukan akar palsu), cek tanda minus saat pindah ruas, dan substitusi ulang ke persamaan awal."
            } else {
                "Cek Langkah Akhir: Isolasi variabel di ruas kiri, periksa tanda (+/-) saat pindah ruas, lalu tes jawabanmu dengan substitusi balik."
            }
            "math_b2_functions" -> "Cek Langkah Akhir: Pastikan urutan fungsi luar-dalam tidak tertukar, cek apakah yang diminta x puncak atau nilai f(x), dan cek penyebut tidak nol."
            "math_b3_trig" -> "Cek Langkah Akhir: Pastikan tanda sin/cos/tan sesuai kuadran (Kuadran II: sin +, cos -, tan -) dan cek apakah ada faktor pengali di depan fungsi."
            "math_b4_calculus" -> "Cek Langkah Akhir: Untuk limit 0/0 faktorkan pembuat nol dulu; untuk turunan rantai jangan lupa kali turunan dalam; untuk integral masukkan batas atas dikurangi batas bawah."
            "math_b5_sequences" -> "Cek Langkah Akhir: Cek apakah indeks mulai dari 1, cek tanda negatif pada beda d atau rasio r (hati-hati 1 - (-r) = 1 + r)."
            "math_b6_combinatorics" -> "Cek Langkah Akhir: Pastikan apakah urutan berpengaruh (Permutasi vs Kombinasi) dan apakah lebih cepat memakai hitung komplemen (Total - Larangan)."
            "math_b7_matrices_vectors" -> "Cek Langkah Akhir: Determinan 2x2 adalah ad - bc (bukan +bc); untuk det(kA) matriks 2x2 skalanya k^2; vektor tegak lurus artinya dot product = 0."
            "math_b8_logic" -> "Cek Langkah Akhir: Cek arah panah implikasi (kontraposisi membalik DAN menegasi), De Morgan mengubah DAN menjadi ATAU, dan negasi 'semua > 0' adalah 'terdapat <= 0'."
            "phys_mext_core" -> "Cek Langkah Akhir: Samakan semua satuan ke SI (m, s, kg, N, Ohm) dulu (km/jam dibagi 3.6 = m/s), lalu cek apakah rumus butuh faktor 1/2 atau kuadrat."
            else -> "Cek Langkah Akhir: Periksa ulang operasi aritmetika, tanda negatif, dan satuan sebelum menekan Periksa."
        }
        return listOf(hint1, hint2, hint3)
    }

    private fun sanitizeHintStep(step: String, expectedAnswer: Double?): String {
        if (step.isBlank()) return ""
        var s = step.trim()
        // Never leak computed intermediate or final numeric answers in Hint 2:
        // keep only the conceptual setup clause before '->' or the first '=' that evaluates to a number.
        val arrowIdx = s.indexOf("->")
        if (arrowIdx > 8) {
            s = s.substring(0, arrowIdx).trim()
        }
        val eqIdx = s.indexOf("=")
        if (eqIdx > 0) {
            val rhs = s.substring(eqIdx + 1).trim()
            val hasSecondEq = rhs.contains("=")
            val rhsNum = AnswerEvaluator.parseMathNumber(rhs.substringBefore("(").substringBefore(",").trim())
            val spoilsExpected = expectedAnswer != null && rhsNum != null &&
                kotlin.math.abs(rhsNum - expectedAnswer) <= maxOf(0.05, kotlin.math.abs(expectedAnswer) * 0.02)
            if (spoilsExpected || hasSecondEq || rhsNum != null) {
                // Keep the descriptive label before ':' if available, otherwise keep the LHS setup cleanly
                val colonIdx = s.indexOf(":")
                s = if (colonIdx in 8 until eqIdx) {
                    s.substring(0, colonIdx).trim() + "."
                } else {
                    s.substring(0, eqIdx).trim().trimEnd('-', '>', ':', ',') + "."
                }
            }
        }
        // Final safety check: never allow exact expected integer/decimal token to appear at the tail of the hint
        if (expectedAnswer != null) {
            val expInt = expectedAnswer.toInt()
            if (kotlin.math.abs(expectedAnswer - expInt.toDouble()) < 1e-6 && kotlin.math.abs(expInt) >= 2) {
                if (Regex("\\b${kotlin.math.abs(expInt)}\\b\\s*[.,]?$").containsMatchIn(s)) {
                    return ""
                }
            }
        }
        return s.take(150)
    }

    private fun defaultConceptSummary(nodeId: String, level: Int): String = when (nodeId) {
        "math_b1_algebra" -> when (level) {
            1 -> "Isolasi variabel dengan operasi invers yang sama pada kedua ruas, atau pakai rumus Vieta (x1+x2 = -b/a, x1*x2 = c/a)."
            2 -> "Eliminasi satu variabel pada SPLDV, atau samakan basis pangkat/logaritma: a^m = a^n -> m = n dan log_a(b) = c -> a^c = b."
            3 -> "Gunakan identitas (x1+x2)^2 - 2x1x2, syarat domain sqrt(u) = v (wajib v >= 0), atau Teorema Sisa P(a)."
            else -> "Substitusi variabel baru (mis. u = 2^x > 0) atau ubah pecahan simetris ke bentuk (x1+x2) dan (x1*x2)."
        }
        "math_b2_functions" -> when (level) {
            1 -> "Untuk f^(-1)(y), cari x yang memenuhi f(x) = y; untuk domain akar sqrt(g(x)), syaratnya g(x) >= 0."
            2 -> "Pada bentuk kuadrat a(x - h)^2 + k, titik puncak di (h, k) memberi minimum (a > 0) atau maksimum (a < 0)."
            3 -> "Komposisi (f o g)(x) selalu dikerjakan dari DALAM ke LUAR: hitung g(x) dulu baru masukkan ke f."
            else -> "Untuk invers fungsi rasional di satu titik y0, langsung selesaikan persamaan f(x) = y0 lalu cek x tidak membuat penyebut 0."
        }
        "math_b3_trig" -> when (level) {
            1 -> "Hafalkan sudut istimewa: sin(30)=1/2, cos(60)=1/2, tan(45)=1, sin(60)=cos(30)=sqrt(3)/2."
            2 -> "Gunakan identitas Pythagoras sin^2(t) + cos^2(t) = 1 dan Aturan Kosinus c^2 = a^2 + b^2 - 2ab cos(C)."
            3 -> "Di Kuadran II (90-180 derajat), sin positif tetapi cos dan tan bernilai NEGATIF."
            else -> "Sudut rangkap: sin(2t) = 2*sin(t)*cos(t) dan cos(2t) = 1 - 2*sin^2(t); selalu cek tanda kuadran."
        }
        "math_b4_calculus" -> when (level) {
            1 -> "Limit 0/0 diselesaikan dengan memfaktorkan pembuat nol; turunan polinomial memakai aturan pangkat d/dx(x^n) = n*x^(n-1)."
            2 -> "Gradien garis singgung = f'(x0); integral tentu F(b) - F(a); limit x->tak hingga pecahan polinomial = rasio koefisien pangkat tertinggi."
            3 -> "Aturan rantai: d/dx[g(u)] = g'(u) * u'(x); integral fungsi ganjil pada [-a, a] selalu 0."
            else -> "Optimasi: nyatakan target dalam 1 variabel memakai kendala, cari titik stasioner f'(x) = 0, lalu pastikan maksimum/minimum."
        }
        "math_b5_sequences" -> when (level) {
            1 -> "Barisan aritmetika: a_n = a_1 + (n - 1)d; barisan geometri: a_n = a_1 * r^(n-1)."
            2 -> "Jumlah deret aritmetika: S_n = (n/2)(2a_1 + (n - 1)d)."
            3 -> "Jika diketahui a_p dan a_q, beda d = (a_q - a_p) / (q - p); perhatikan tanda negatif bila barisan menurun."
            else -> "Deret geometri tak hingga konvergen (|r| < 1): S_inf = a / (1 - r). Waspadai tanda ganda bila r negatif."
        }
        "math_b6_combinatorics" -> when (level) {
            1 -> "Jika urutan TIDAK penting pakai Kombinasi C(n, k) = n! / (k!(n-k)!)."
            2 -> "Jika posisi/jabatan BERBEDA, urutan penting -> pakai Permutasi P(n, k) = n! / (n-k)!."
            3 -> "Jika 1 orang wajib masuk, kurangi n dan k masing-masing 1 sebelum menghitung kombinasi sisa."
            else -> "Untuk 'minimal 1', pakai komplemen: Total semua cara dikurangi cara yang TIDAK memuat sama sekali."
        }
        "math_b7_matrices_vectors" -> when (level) {
            1 -> "Dot product: u . v = u1*v1 + u2*v2. Dua vektor tegak lurus jika dan hanya jika u . v = 0."
            2 -> "Determinan matriks 2x2: det([[a, b], [c, d]]) = ad - bc."
            3 -> "Matriks singular (tidak punya invers) terjadi tepat saat det(A) = 0."
            else -> "Sifat skala determinan matriks n x n: det(kA) = k^n * det(A)."
        }
        "math_b8_logic" -> when (level) {
            1 -> "Kontraposisi dari P -> Q adalah ~Q -> ~P (balik urutan lalu negasikan keduanya)."
            2 -> "Negasi 'Untuk semua x, P(x)' adalah 'Terdapat x sehingga ~P(x)' (ingat negasi '>' adalah '<=')."
            3 -> "Hukum De Morgan: ~(P DAN Q) ekuivalen dengan (~P ATAU ~Q)."
            else -> "Dalam P -> Q, P adalah syarat CUKUP bagi Q, sedangkan Q adalah syarat PERLU bagi P."
        }
        "phys_mext_core" -> when (level) {
            1 -> "GLBB: v = v0 + at; Energi Kinetik: Ek = 1/2 m v^2; Gelombang: v = f * lambda."
            2 -> "Hukum Newton II: a = F_net / m; Kontrol P: u_P = Kp * (setpoint - sensor); Daya listrik: P = V^2 / R."
            3 -> "Selalu konversi km/jam ke m/s (bagi 3.6); resistor paralel R_eq = (R1*R2)/(R1+R2)."
            else -> "Kekekalan momentum: m1*v1 = (m1+m2)*v'; Kekekalan energi mekanik: mgh = 1/2 m v^2 -> v = sqrt(2gh)."
        }
        else -> "Identifikasi besaran diketahui, tulis rumus utama di baris 1 Canvas, lalu substitusi bertahap."
    }

    private fun generateAlgebra(rng: Random, nodeId: String, level: Int): PracticeProblem {
        return when (level) {
            1 -> {
                when (rng.nextInt(3)) {
                    0 -> {
                        val a = rng.nextInt(2, 6)
                        val x = rng.nextInt(2, 9)
                        val b = rng.nextInt(3, 12)
                        val c = a * x + b
                        PracticeProblem(
                            id = "alg1_lin_${a}_${x}_$b",
                            nodeId = nodeId,
                            topicLabel = "Aljabar · Lv 1 Persamaan Linear",
                            question = "Selesaikan untuk x: ${a}x + $b = $c.",
                            expectedNumericAnswer = x.toDouble(),
                            solutionSteps = listOf(
                                "Kurangkan kedua ruas dengan $b: ${a}x = $c - $b = ${a * x}",
                                "Bagi kedua ruas dengan $a: x = ${a * x} / $a = $x"
                            ),
                            oralEnglishHint = "First subtract $b from both sides to isolate ${a}x, then divide both sides by $a."
                        )
                    }
                    1 -> {
                        val r1 = rng.nextInt(1, 5)
                        val r2 = rng.nextInt(r1 + 1, 8)
                        val b = -(r1 + r2)
                        val c = r1 * r2
                        PracticeProblem(
                            id = "alg1_quad_${r1}_$r2",
                            nodeId = nodeId,
                            topicLabel = "Aljabar · Lv 1 Akar Kuadrat",
                            question = "Tentukan jumlah dari semua akar real persamaan x^2 - ${-b}x + $c = 0.",
                            expectedNumericAnswer = (r1 + r2).toDouble(),
                            solutionSteps = listOf(
                                "Faktorkan: (x - $r1)(x - $r2) = 0 -> x1 = $r1, x2 = $r2",
                                "Cek diskriminan D = (${b})^2 - 4(1)($c) = ${b * b - 4 * c} > 0",
                                "Jumlah akar = -b/a = ${r1 + r2}"
                            ),
                            oralEnglishHint = "Since the discriminant D = b^2 - 4ac is positive, by Vieta's formulas the sum of roots is -b/a."
                        )
                    }
                    else -> {
                        // Absolute value equation |x - a| = b -> sum of both solutions is always 2a
                        val a = rng.nextInt(2, 11)
                        val b = rng.nextInt(2, 8)
                        val s1 = a + b
                        val s2 = a - b
                        PracticeProblem(
                            id = "alg1_abs_${a}_$b",
                            nodeId = nodeId,
                            topicLabel = "Aljabar · Lv 1 Nilai Mutlak",
                            question = "Tentukan JUMLAH dari semua solusi real x yang memenuhi |x - $a| = $b.",
                            expectedNumericAnswer = (2 * a).toDouble(),
                            solutionSteps = listOf(
                                "Persamaan nilai mutlak memiliki dua cabang: x - $a = $b atau x - $a = -$b.",
                                "Cabang 1: x1 = $a + $b = $s1; Cabang 2: x2 = $a - $b = $s2.",
                                "Jumlah kedua solusi: x1 + x2 = $s1 + ($s2) = ${2 * a}."
                            ),
                            oralEnglishHint = "Split the absolute value equation into positive and negative branches x - $a = +- $b, then add both roots.",
                            examTag = "SH Debrecen CS · MEXT Math B",
                            trapDiagnostics = listOf(
                                s1.toDouble() to "Nilai $s1 hanya salah satu cabang (positif)! Nilai mutlak punya 2 solusi ($s1 dan $s2) yang harus dijumlahkan."
                            )
                        )
                    }
                }
            }
            2 -> {
                when (rng.nextInt(3)) {
                    0 -> {
                        val a = rng.nextInt(2, 6)
                        val x = rng.nextInt(2, 9)
                        val b = rng.nextInt(3, 12)
                        PracticeProblem(
                            id = "alg2_sys_${a}_${x}_$b",
                            nodeId = nodeId,
                            topicLabel = "Aljabar · Lv 2 Sistem Linear",
                            question = "Jika ${a}x + y = ${a * x + b} dan x - y = ${x - b}, berapakah nilai x?",
                            expectedNumericAnswer = x.toDouble(),
                            solutionSteps = listOf(
                                "Jumlahkan kedua persamaan untuk mengeliminasi y: (${a + 1})x = ${(a + 1) * x}",
                                "Bagi dengan ${a + 1}: x = $x"
                            ),
                            oralEnglishHint = "Adding the two equations directly cancels y and yields ${(a + 1)}x = ${(a + 1) * x}.",
                            examTag = "SH Debrecen CS · MEXT Math B",
                            trapDiagnostics = listOf(
                                b.toDouble() to "Nilai $b adalah y, bukan x! Soal menanyakan nilai x."
                            )
                        )
                    }
                    1 -> {
                        val base = rng.nextInt(2, 5)
                        val p = rng.nextInt(2, 5)
                        val k = rng.nextInt(1, 5)
                        val target = base.toDouble().pow(p + 2).toInt()
                        PracticeProblem(
                            id = "alg2_exp_${base}_${p}_$k",
                            nodeId = nodeId,
                            topicLabel = "Aljabar · Lv 2 Eksponen",
                            question = "Selesaikan untuk x: $base^(2x - $k) = $target.",
                            expectedNumericAnswer = (p + 2 + k) / 2.0,
                            solutionSteps = listOf(
                                "Ubah ruas kanan ke basis $base: $target = $base^${p + 2}",
                                "Samakan pangkat: 2x - $k = ${p + 2} -> 2x = ${p + 2 + k}",
                                "x = ${(p + 2 + k) / 2.0}"
                            ),
                            oralEnglishHint = "Rewrite both sides with the same base $base, then equate the exponents.",
                            examTag = "SH Debrecen CS · MEXT Math B",
                            trapDiagnostics = listOf(
                                ((p + 2 - k) / 2.0) to "Tanda minus saat memindahkan -$k terbalik! Seharusnya ditambah $k menjadi ${p + 2 + k}."
                            )
                        )
                    }
                    else -> {
                        // Logarithm equation (classic SH Debrecen CS & MEXT Math B)
                        val p = rng.nextInt(3, 6)
                        val k = rng.nextInt(2, 9)
                        val rhs = 1 shl p
                        val x = (rhs + k) / 2.0
                        PracticeProblem(
                            id = "alg2_log_${p}_$k",
                            nodeId = nodeId,
                            topicLabel = "Aljabar · Lv 2 Persamaan Logaritma",
                            question = "Selesaikan untuk x: log_2(2x - $k) = $p. (Basis logaritma adalah 2)",
                            expectedNumericAnswer = x,
                            solutionSteps = listOf(
                                "Ubah bentuk logaritma ke eksponen: 2x - $k = 2^$p = $rhs.",
                                "Pindahkan -$k: 2x = $rhs + $k = ${rhs + k}.",
                                "Bagi 2: x = $x (cek domain: 2x - $k = $rhs > 0, valid)."
                            ),
                            oralEnglishHint = "Convert the base-2 logarithm to exponential form: 2x - $k = 2^$p = $rhs, then solve for x.",
                            examTag = "SH Debrecen CS · MEXT Math B",
                            trapDiagnostics = listOf(
                                ((2 * p + k) / 2.0) to "Hati-hati! log_2(u) = $p berarti u = 2^$p ($rhs), BUKAN 2 * $p (${2 * p})."
                            )
                        )
                    }
                }
            }
            3 -> {
                when (rng.nextInt(3)) {
                    0 -> {
                        // Tricky Vieta sum-of-squares trap: students often compute (x1+x2)^2 and forget -2*x1*x2!
                        val r1 = rng.nextInt(2, 6)
                        val r2 = rng.nextInt(r1 + 1, 9)
                        val s = r1 + r2
                        val p = r1 * r2
                        val ans = r1 * r1 + r2 * r2
                        PracticeProblem(
                            id = "alg3_vieta_sq_${r1}_$r2",
                            nodeId = nodeId,
                            topicLabel = "Aljabar · Lv 3 Tricky (Vieta Kuadrat)",
                            question = "Jika x1 dan x2 adalah akar-akar x^2 - ${s}x + $p = 0, hitung nilai x1^2 + x2^2.",
                            expectedNumericAnswer = ans.toDouble(),
                            solutionSteps = listOf(
                                "Dari Vieta: x1 + x2 = $s dan x1 * x2 = $p.",
                                "Gunakan identitas aljabar: x1^2 + x2^2 = (x1 + x2)^2 - 2(x1*x2).",
                                "Substitusi: ${s}^2 - 2($p) = ${s * s} - ${2 * p} = $ans."
                            ),
                            oralEnglishHint = "Apply the algebraic identity x1^2 + x2^2 = (x1 + x2)^2 - 2*x1*x2 using Vieta's formulas instead of solving each root.",
                            examTag = "SH Debrecen CS · GKS-U POSTECH",
                            trapDiagnostics = listOf(
                                (s * s).toDouble() to "Jebakan klasik! (x1 + x2)^2 = x1^2 + 2*x1*x2 + x2^2, jadi kamu lupa mengurangi 2*x1*x2 = ${2 * p}.",
                                (s * s - p).toDouble() to "Hampir tepat, tapi suku pengurang pada identitas adalah 2*x1*x2 (faktor 2), bukan 1*x1*x2."
                            )
                        )
                    }
                    1 -> {
                        // Tricky radical extraneous-root trap: sqrt(x + offset) = x - b -> valid root satisfies x >= b
                        val b = rng.nextInt(2, 6)
                        val k = rng.nextInt(2, 6)
                        val xValid = b + k
                        val offset = k * k - xValid
                        val xExtraneous = (2 * b + 1) - xValid
                        val offsetText = if (offset >= 0) "+ $offset" else "- ${-offset}"
                        val linCoeff = 2 * b + 1
                        val constTerm = b * b - offset
                        val constSignText = if (constTerm >= 0) "+ $constTerm" else "- ${-constTerm}"
                        val f1Sign = if (-xExtraneous >= 0) "+ ${-xExtraneous}" else "- $xExtraneous"
                        val f2Sign = if (-xValid >= 0) "+ ${-xValid}" else "- $xValid"
                        PracticeProblem(
                            id = "alg3_rad_${b}_$k",
                            nodeId = nodeId,
                            topicLabel = "Aljabar · Lv 3 Tricky (Akar Palsu)",
                            question = "Tentukan nilai x real yang memenuhi persamaan akar sqrt(x $offsetText) = x - $b.",
                            expectedNumericAnswer = xValid.toDouble(),
                            firstPrincipleIntro = "Ini adalah persamaan bentuk akar (radical equation) dengan satu jebakan klasik yang paling sering menggugurkan peserta tes: akar palsu (extraneous root). Secara prinsip dasar (first principles), simbol akar kuadrat sqrt(...) di matematika hanya menghasilkan bilangan tidak negatif (>= 0). Saat kamu menguadratkan kedua ruas, informasi tanda positif/negatif hilang karena (-$k)^2 dan ($k)^2 sama-sama menghasilkan ${k * k}.",
                            solutionSteps = listOf(
                                "Langkah 1: Kunci Syarat Batas (Domain Constraint)\nLihat ruas kanan persamaan: sqrt(x $offsetText) = x - $b. Karena hasil akar di ruas kiri tidak pernah minus (>= 0), maka ruas kanan juga wajib tidak minus:\nx - $b >= 0 => x >= $b.\nArtinya, nilai x yang sah nanti wajib >= $b. Kandidat di bawah $b otomatis gugur.",
                                "Langkah 2: Hilangkan Akar dengan Menguadratkan Kedua Ruas\nPangkatkan dua kedua sisi persamaan:\n(sqrt(x $offsetText))^2 = (x - $b)^2.\nRuas kiri: akar dan kuadrat saling meniadakan, tersisa x $offsetText.\nRuas kanan: hati-hati, (x - $b)^2 bukan x^2 - ${b * b}! Gunakan (a - b)^2 = a^2 - 2ab + b^2 sehingga hasilnya x^2 - ${2 * b}x + ${b * b}.\nPersamaan menjadi: x $offsetText = x^2 - ${2 * b}x + ${b * b}.",
                                "Langkah 3: Ubah ke Persamaan Kuadrat & Faktorkan\nPindahkan semua suku ruas kiri ke ruas kanan membentuk pola standar ax^2 + bx + c = 0:\nx^2 - ${linCoeff}x $constSignText = 0.\nFaktorkan menjadi (x $f1Sign)(x $f2Sign) = 0.\nDidapat dua kandidat nilai x: x_1 = $xExtraneous dan x_2 = $xValid.",
                                "Langkah 4: Validasi ke Persamaan Awal (Saring Akar Palsu)\nJangan pernah berhenti di Langkah 3! Substitusi kedua kandidat ke persamaan asli:\nUji x = $xExtraneous: sqrt($xExtraneous $offsetText) = $xExtraneous - $b => ${kotlin.math.abs(xExtraneous - b)} = ${xExtraneous - b} (Salah / Extraneous Root karena $xExtraneous < $b).\nUji x = $xValid: sqrt($xValid $offsetText) = $xValid - $b => $k = $k (Valid).\nJadi, satu-satunya nilai x real yang memenuhi adalah $xValid."
                            ),
                            oralEnglishHint = "Because a square root is non-negative, we must enforce x >= $b before squaring both sides to reject the extraneous root.",
                            examTag = "MEXT Math B · SH Debrecen CS",
                            trapDiagnostics = listOf(
                                xExtraneous.toDouble() to "Terjebak akar palsu! x = $xExtraneous membuat ruas kanan ($xExtraneous - $b = ${xExtraneous - b}) bernilai negatif, padahal hasil akar kuadrat selalu >= 0."
                            )
                        )
                    }
                    else -> {
                        // Polynomial Remainder Theorem (classic SH Debrecen & MEXT)
                        val a = rng.nextInt(1, 4)
                        val c2 = rng.nextInt(2, 5)
                        val c1 = rng.nextInt(2, 7)
                        val c0 = rng.nextInt(1, 9)
                        val rem = a * a * a - c2 * a * a + c1 * a + c0
                        val remNeg = (-a) * (-a) * (-a) - c2 * (-a) * (-a) + c1 * (-a) + c0
                        PracticeProblem(
                            id = "alg3_rem_${a}_${c2}_$c1",
                            nodeId = nodeId,
                            topicLabel = "Aljabar · Lv 3 Tricky (Teorema Sisa)",
                            question = "Berapakah sisa pembagian polinomial P(x) = x^3 - ${c2}x^2 + ${c1}x + $c0 oleh (x - $a)?",
                            expectedNumericAnswer = rem.toDouble(),
                            solutionSteps = listOf(
                                "Teorema Sisa: sisa pembagian P(x) oleh (x - $a) adalah P($a).",
                                "Substitusi x = $a: P($a) = ($a)^3 - $c2($a)^2 + $c1($a) + $c0 = ${a * a * a} - ${c2 * a * a} + ${c1 * a} + $c0.",
                                "Sisa = $rem."
                            ),
                            oralEnglishHint = "By the Polynomial Remainder Theorem, dividing P(x) by (x - $a) leaves remainder P($a).",
                            examTag = "MEXT Math B · SH Debrecen CS",
                            trapDiagnostics = listOf(
                                remNeg.toDouble() to "Tanda substitusi terbalik! Pembagi (x - $a) berakar di x = +$a (bukan -$a)."
                            )
                        )
                    }
                }
            }
            else -> {
                when (rng.nextInt(4)) {
                    0 -> {
                        // Master Lv 4: exponential quadratic substitution 4^x - (2^a + 2^b)*2^x + 2^(a+b) = 0
                        val a = rng.nextInt(1, 4)
                        val b = rng.nextInt(a + 1, 6)
                        val t1 = 1 shl a
                        val t2 = 1 shl b
                        PracticeProblem(
                            id = "alg4_expsub_${a}_$b",
                            nodeId = nodeId,
                            topicLabel = "Aljabar · Lv 4 Master (Substitusi Eksponen)",
                            question = "Tentukan jumlah semua solusi real x dari persamaan 4^x - ${t1 + t2} * 2^x + ${t1 * t2} = 0.",
                            expectedNumericAnswer = (a + b).toDouble(),
                            solutionSteps = listOf(
                                "Misalkan u = 2^x > 0, maka 4^x = u^2 -> u^2 - ${t1 + t2}u + ${t1 * t2} = 0.",
                                "Faktorkan: (u - $t1)(u - $t2) = 0 -> u1 = $t1 = 2^$a dan u2 = $t2 = 2^$b.",
                                "Maka x1 = $a dan x2 = $b -> x1 + x2 = ${a + b}."
                            ),
                            oralEnglishHint = "Substitute u = 2^x to reduce the exponential equation to a quadratic, then convert both positive u-roots back to exponents.",
                            examTag = "MIT · MEXT Math B · POSTECH"
                        )
                    }
                    1 -> {
                        // Master Lv 4: symmetric reciprocal roots 1/x1 + 1/x2
                        val r1 = rng.nextInt(1, 5)
                        val r2 = rng.nextInt(r1 + 1, 7)
                        val s = r1 + r2
                        val p = r1 * r2
                        PracticeProblem(
                            id = "alg4_recip_${r1}_$r2",
                            nodeId = nodeId,
                            topicLabel = "Aljabar · Lv 4 Master (Polinom Simetris)",
                            question = "Akar-akar persamaan x^2 - ${s}x + $p = 0 adalah x1 dan x2. Hitung nilai eksak (1/x1) + (1/x2) (boleh dalam pecahan).",
                            expectedNumericAnswer = s.toDouble() / p.toDouble(),
                            solutionSteps = listOf(
                                "Samakan penyebut: 1/x1 + 1/x2 = (x1 + x2) / (x1 * x2).",
                                "Dari Vieta: x1 + x2 = $s dan x1 * x2 = $p.",
                                "Hasil eksak = $s/$p = ${"%.4f".format(s.toDouble() / p.toDouble())}."
                            ),
                            oralEnglishHint = "Combine the reciprocals over a common denominator to get (x1 + x2)/(x1 * x2), then substitute Vieta's sum and product.",
                            examTag = "MIT · SH Debrecen CS"
                        )
                    }
                    2 -> {
                        // Master Lv 4: Vieta Sum of Cubes x1^3 + x2^3 = (x1+x2)^3 - 3*x1*x2*(x1+x2)
                        val r1 = rng.nextInt(1, 4)
                        val r2 = rng.nextInt(r1 + 1, 6)
                        val s = r1 + r2
                        val p = r1 * r2
                        val ans = r1 * r1 * r1 + r2 * r2 * r2
                        PracticeProblem(
                            id = "alg4_cubes_${r1}_$r2",
                            nodeId = nodeId,
                            topicLabel = "Aljabar · Lv 4 Master (Vieta Pangkat Tiga)",
                            question = "Diketahui x1 dan x2 adalah akar-akar x^2 - ${s}x + $p = 0. Tanpa mencari akar satu per satu, hitung x1^3 + x2^3.",
                            expectedNumericAnswer = ans.toDouble(),
                            solutionSteps = listOf(
                                "Gunakan identitas kubik: x1^3 + x2^3 = (x1 + x2)^3 - 3(x1*x2)(x1 + x2).",
                                "Substitusi Vieta (x1 + x2 = $s, x1*x2 = $p): ${s}^3 - 3($p)($s) = ${s * s * s} - ${3 * p * s}.",
                                "Hasil akhir = $ans."
                            ),
                            oralEnglishHint = "Expand (x1 + x2)^3 and subtract 3*x1*x2*(x1 + x2) using Vieta's formulas.",
                            examTag = "MIT · MEXT Math B · GKS-U POSTECH",
                            trapDiagnostics = listOf(
                                (s * s * s).toDouble() to "Jebakan kubik! (x1 + x2)^3 masih mengandung 3*x1*x2*(x1 + x2) yang wajib dikurangkan."
                            )
                        )
                    }
                    else -> {
                        // Master Lv 4: Discriminant tangency parameter k > 0 for double root
                        val halfK = rng.nextInt(3, 10)
                        val c = halfK * halfK
                        val k = 2 * halfK
                        PracticeProblem(
                            id = "alg4_disc_$halfK",
                            nodeId = nodeId,
                            topicLabel = "Aljabar · Lv 4 Master (Diskriminan Akar Kembar)",
                            question = "Tentukan nilai k > 0 agar persamaan kuadrat x^2 - kx + $c = 0 memiliki tepat SATU akar real (akar kembar).",
                            expectedNumericAnswer = k.toDouble(),
                            solutionSteps = listOf(
                                "Syarat tepat satu akar real adalah diskriminan D = b^2 - 4ac = 0.",
                                "(-k)^2 - 4(1)($c) = 0 -> k^2 = ${4 * c}.",
                                "Karena k > 0, maka k = sqrt(${4 * c}) = $k."
                            ),
                            oralEnglishHint = "A quadratic has a unique repeated real root precisely when its discriminant b^2 - 4ac equals zero.",
                            examTag = "MIT · ETH · SH Debrecen CS",
                            trapDiagnostics = listOf(
                                halfK.toDouble() to "Lupa faktor 4 pada diskriminan 4ac! Seharusnya k^2 = 4 * $c, sehingga k = 2 * $halfK = $k."
                            )
                        )
                    }
                }
            }
        }
    }

    private fun generateFunctions(rng: Random, nodeId: String, level: Int): PracticeProblem {
        return when (level) {
            1 -> {
                if (rng.nextInt(2) == 0) {
                    val m = rng.nextInt(2, 7)
                    val c = rng.nextInt(1, 12)
                    val x0 = rng.nextInt(2, 9)
                    val y = m * x0 + c
                    PracticeProblem(
                        id = "fn1_inv_${m}_${c}_$y",
                        nodeId = nodeId,
                        topicLabel = "Fungsi · Lv 1 Invers Linear",
                        question = "Diberikan f(x) = ${m}x + $c. Hitung nilai f^(-1)($y).",
                        expectedNumericAnswer = x0.toDouble(),
                        solutionSteps = listOf(
                            "Tukar x dan y: y = ${m}x + $c -> f^(-1)(y) = (y - $c) / $m.",
                            "f^(-1)($y) = ($y - $c) / $m = $x0."
                        ),
                        oralEnglishHint = "Since f(x) is strictly linear with non-zero slope, invert it by subtracting $c and dividing by $m."
                    )
                } else {
                    val a = rng.nextInt(2, 6)
                    val xMin = rng.nextInt(2, 9)
                    val b = a * xMin
                    PracticeProblem(
                        id = "fn1_dom_${a}_$b",
                        nodeId = nodeId,
                        topicLabel = "Fungsi · Lv 1 Domain Akar",
                        question = "Tentukan nilai x terkecil agar fungsi f(x) = sqrt(${a}x - $b) terdefinisi pada bilangan real.",
                        expectedNumericAnswer = xMin.toDouble(),
                        solutionSteps = listOf(
                            "Syarat domain akar real adalah ekspresi di dalam akar >= 0.",
                            "Tulis pertidaksamaan: ${a}x - $b >= 0 -> ${a}x >= $b.",
                            "Bagi kedua ruas dengan $a: x >= $xMin, sehingga nilai terkecil x = $xMin."
                        ),
                        oralEnglishHint = "The radicand inside a real square root must be non-negative: ${a}x - $b >= 0, which gives x >= $xMin.",
                        examTag = "SH Debrecen CS · MEXT Math B"
                    )
                }
            }
            2 -> {
                val h = rng.nextInt(1, 8)
                val k = rng.nextInt(2, 12)
                val a = rng.nextInt(2, 6)
                PracticeProblem(
                    id = "fn2_quad_${a}_${h}_$k",
                    nodeId = nodeId,
                    topicLabel = "Fungsi · Lv 2 Nilai Minimum Kuadrat",
                    question = "Diberikan f(x) = $a(x - $h)^2 + $k. Berapakah nilai minimum fungsi f(x) pada bilangan real?",
                    expectedNumericAnswer = k.toDouble(),
                    solutionSteps = listOf(
                        "Karena $a > 0 dan (x - $h)^2 >= 0 untuk semua x real, nilai minimum tercapai saat x = $h.",
                        "f($h) = $a(0)^2 + $k = $k."
                    ),
                    oralEnglishHint = "Because the squared term is non-negative and the leading coefficient is positive, the vertex at x = $h gives minimum $k."
                )
            }
            3 -> {
                if (rng.nextInt(2) == 0) {
                    // Tricky: non-commutative composition f(g(x)) vs g(f(x))
                    val c = rng.nextInt(1, 6)
                    val d = rng.nextInt(1, 6)
                    val x0 = rng.nextInt(2, 5)
                    val gx = x0 * x0 + d
                    val fgx = 2 * gx - c
                    val fx = 2 * x0 - c
                    val gfx = fx * fx + d
                    PracticeProblem(
                        id = "fn3_comp_${c}_${d}_$x0",
                        nodeId = nodeId,
                        topicLabel = "Fungsi · Lv 3 Tricky (Komposisi f(g(x)))",
                        question = "Diketahui f(x) = 2x - $c dan g(x) = x^2 + $d. Hitung nilai (f o g)($x0).",
                        expectedNumericAnswer = fgx.toDouble(),
                        solutionSteps = listOf(
                            "(f o g)($x0) berarti f(g($x0)), jadi hitung fungsi dalam g($x0) lebih dulu.",
                            "g($x0) = ${x0}^2 + $d = $gx.",
                            "f($gx) = 2($gx) - $c = $fgx."
                        ),
                        oralEnglishHint = "Evaluate composition from the inside out: compute g($x0) first, then plug that result into f.",
                        examTag = "SH Debrecen CS · MEXT Math B",
                        trapDiagnostics = listOf(
                            gfx.toDouble() to "Urutan komposisi terbalik! Kamu menghitung (g o f)($x0) = $gfx, padahal soal meminta (f o g)($x0) = f(g($x0))."
                        )
                    )
                } else {
                    // Tricky: downward parabola MAXIMUM with clean sign formatting and authentic substitution
                    val a = rng.nextInt(2, 5)
                    val h = rng.nextInt(2, 7)
                    val k = rng.nextInt(5, 16)
                    val cTerm = k - a * h * h
                    val cText = if (cTerm >= 0) "+ $cTerm" else "- ${-cTerm}"
                    PracticeProblem(
                        id = "fn3_max_${a}_${h}_$k",
                        nodeId = nodeId,
                        topicLabel = "Fungsi · Lv 3 Tricky (Parabola Terbalik)",
                        question = "Diketahui f(x) = -${a}x^2 + ${2 * a * h}x $cText. Tentukan nilai MAKSIMUM f(x) pada bilangan real.",
                        expectedNumericAnswer = k.toDouble(),
                        solutionSteps = listOf(
                            "Koefisien x^2 negatif (-$a < 0), jadi parabola terbuka ke bawah dan punya nilai maksimum di puncak.",
                            "Absis puncak x_p = -b / (2a) = -(${2 * a * h}) / (-${2 * a}) = $h.",
                            "Substitusi x = $h ke f(x): -$a(${h}^2) + ${2 * a * h}($h) $cText = -${a * h * h} + ${2 * a * h * h} $cText = $k."
                        ),
                        oralEnglishHint = "With a negative leading coefficient, find the vertex x = -b/(2a) = $h and substitute back into f(x) to get maximum $k.",
                        examTag = "SH Debrecen CS · GKS-U POSTECH",
                        trapDiagnostics = listOf(
                            h.toDouble() to "Nilai $h adalah absis puncak x_p! Soal meminta NILAI MAKSIMUM f(x_p), jadi masukkan x = $h kembali ke f(x)."
                        )
                    )
                }
            }
            else -> {
                if (rng.nextInt(2) == 0) {
                    // Master Lv 4: Inverse of rational function f(x) = (a*x + b)/(x - c) with exact integer result
                    val a = rng.nextInt(2, 5)
                    val c = rng.nextInt(1, 4)
                    val x0 = c + rng.nextInt(2, 5)
                    val y0 = a + rng.nextInt(2, 6)
                    val b = y0 * (x0 - c) - a * x0
                    val bText = if (b >= 0) "+ $b" else "- ${-b}"
                    PracticeProblem(
                        id = "fn4_ratinv_${a}_${c}_${x0}_$y0",
                        nodeId = nodeId,
                        topicLabel = "Fungsi · Lv 4 Master (Invers Rasional)",
                        question = "Diberikan fungsi rasional f(x) = (${a}x $bText) / (x - $c) untuk x != $c. Hitung nilai eksak f^(-1)($y0).",
                        expectedNumericAnswer = x0.toDouble(),
                        solutionSteps = listOf(
                            "f^(-1)($y0) = x artinya f(x) = $y0, sehingga (${a}x $bText) / (x - $c) = $y0.",
                            "Kalikan silang: ${a}x $bText = ${y0}x - ${y0 * c}.",
                            "(${y0 - a})x = ${b + y0 * c} -> x = $x0 (valid karena $x0 != $c)."
                        ),
                        oralEnglishHint = "Rather than computing the general inverse formula first, set f(x) = $y0, cross-multiply, and solve directly for x.",
                        examTag = "MIT · SH Debrecen CS · MEXT"
                    )
                } else {
                    // Master Lv 4: Functional equation substitution f(a*x + b) = c*x + d -> find f(target)
                    val a = rng.nextInt(2, 5)
                    val b = rng.nextInt(1, 6)
                    val xVal = rng.nextInt(2, 6)
                    val target = a * xVal + b
                    val c = rng.nextInt(2, 6)
                    val d = rng.nextInt(1, 9)
                    val ans = c * xVal + d
                    val directPlugTrap = c * target + d
                    PracticeProblem(
                        id = "fn4_feq_${a}_${b}_${c}_$xVal",
                        nodeId = nodeId,
                        topicLabel = "Fungsi · Lv 4 Master (Persamaan Fungsional)",
                        question = "Diketahui f(${a}x + $b) = ${c}x + $d untuk semua x real. Tentukan nilai f($target).",
                        expectedNumericAnswer = ans.toDouble(),
                        solutionSteps = listOf(
                            "Samakan argumen dalam kurung dengan $target: ${a}x + $b = $target.",
                            "Selesaikan untuk x: ${a}x = ${target - b} -> x = $xVal.",
                            "Substitusi x = $xVal ke ruas kanan: f($target) = $c($xVal) + $d = $ans."
                        ),
                        oralEnglishHint = "Match the inside expression ${a}x + $b = $target to solve for x = $xVal, then evaluate ${c}x + $d.",
                        examTag = "MIT · MEXT Math B · GKS-U POSTECH",
                        trapDiagnostics = listOf(
                            directPlugTrap.toDouble() to "Jebakan klasik! Jangan langsung memasukkan $target ke x; selesaikan dulu ${a}x + $b = $target untuk menemukan x."
                        )
                    )
                }
            }
        }
    }

    private fun generateTrig(rng: Random, nodeId: String, level: Int): PracticeProblem {
        return when (level) {
            1 -> {
                val angles = listOf(30, 60, 45)
                val pick = angles[rng.nextInt(angles.size)]
                val k = rng.nextInt(2, 7)
                val question = when (pick) {
                    30 -> "Hitung nilai eksak dari $k * sin(30°) + ${k * 2} * cos(60°)."
                    60 -> "Hitung nilai eksak dari $k * cos(60°) + $k * sin(30°)."
                    else -> "Hitung nilai eksak dari $k * tan(45°) + ${k * 2} * sin^2(30°)."
                }
                val ans = when (pick) {
                    30 -> k * 0.5 + (k * 2) * 0.5
                    60 -> k * 0.5 + k * 0.5
                    else -> k * 1.0 + (k * 2) * 0.25
                }
                PracticeProblem(
                    id = "trig1_${pick}_$k",
                    nodeId = nodeId,
                    topicLabel = "Trigonometri · Lv 1 Sudut Istimewa",
                    question = question,
                    expectedNumericAnswer = ans,
                    solutionSteps = listOf(
                        "Gunakan nilai lingkaran satuan: sin(30°)=1/2, cos(60°)=1/2, tan(45°)=1.",
                        "Substitusi langsung menghasilkan $ans."
                    ),
                    oralEnglishHint = "Use exact unit circle values at 30, 45, and 60 degrees and simplify term by term."
                )
            }
            2 -> {
                if (rng.nextInt(2) == 0) {
                    val k = rng.nextInt(3, 9)
                    val m = rng.nextInt(2, 8)
                    val ans = k + m * 0.5
                    PracticeProblem(
                        id = "trig2_pyth_${k}_$m",
                        nodeId = nodeId,
                        topicLabel = "Trigonometri · Lv 2 Identitas Pythagoras",
                        question = "Sederhanakan dan hitung nilai eksak: $k * sin^2(37°) + $k * cos^2(37°) + $m * cos(60°).",
                        expectedNumericAnswer = ans,
                        solutionSteps = listOf(
                            "Faktorkan $k: $k * (sin^2(37°) + cos^2(37°)) = $k * 1 = $k (identitas Pythagoras).",
                            "Tambahkan $m * cos(60°) = $m * 0.5 = ${m * 0.5}.",
                            "Total = $ans."
                        ),
                        oralEnglishHint = "Factor out $k and apply the Pythagorean identity sin^2(theta) + cos^2(theta) = 1 before adding $m * cos(60°).",
                        examTag = "SH Debrecen CS · MEXT Math B"
                    )
                } else {
                    // Law of Cosines at 60 deg: c^2 = a^2 + b^2 - 2ab*cos(60) = a^2 + b^2 - ab -> pick clean integer triples (3,8,7) or (5,8,7) or (7,8,7)
                    val triples = listOf(Triple(3, 8, 7), Triple(5, 8, 7), Triple(6, 16, 14), Triple(10, 16, 14))
                    val (a, b, c) = triples[rng.nextInt(triples.size)]
                    PracticeProblem(
                        id = "trig2_loc_${a}_$b",
                        nodeId = nodeId,
                        topicLabel = "Trigonometri · Lv 2 Aturan Kosinus",
                        question = "Pada segitiga dengan sisi a = $a, b = $b, dan sudut apit C = 60 derajat, hitung panjang sisi c di depan sudut C.",
                        expectedNumericAnswer = c.toDouble(),
                        solutionSteps = listOf(
                            "Aturan Kosinus: c^2 = a^2 + b^2 - 2*a*b*cos(60°).",
                            "Karena cos(60°) = 1/2: c^2 = ${a * a} + ${b * b} - ${a * b} = ${c * c}.",
                            "c = sqrt(${c * c}) = $c."
                        ),
                        oralEnglishHint = "Apply the Law of Cosines c^2 = a^2 + b^2 - 2ab cos(60°), then take the positive square root.",
                        examTag = "SH Debrecen CS · MEXT Math B",
                        trapDiagnostics = listOf(
                            (c * c).toDouble() to "Nilai ${c * c} masih berupa c^2! Jangan lupa menarik akar kuadrat untuk memperoleh c."
                        )
                    )
                }
            }
            3 -> {
                // Tricky Quadrant II/III negative sign traps!
                val k = rng.nextInt(2, 7)
                val m = rng.nextInt(2, 7)
                if (rng.nextInt(2) == 0) {
                    val ans = (m - k).toDouble()
                    PracticeProblem(
                        id = "trig3_q2_${k}_$m",
                        nodeId = nodeId,
                        topicLabel = "Trigonometri · Lv 3 Tricky (Tanda Kuadran II)",
                        question = "Hitung nilai eksak dari ${2 * k} * cos(120°) + ${2 * m} * sin(30°).",
                        expectedNumericAnswer = ans,
                        solutionSteps = listOf(
                            "120° berada di Kuadran II sehingga cos(120°) = -cos(60°) = -1/2 (bukan +1/2!).",
                            "${2 * k} * (-1/2) + ${2 * m} * (1/2) = -$k + $m = ${m - k}."
                        ),
                        oralEnglishHint = "Since 120 degrees lies in Quadrant II, cosine is negative: cos(120°) = -1/2.",
                        examTag = "MEXT Math B · SH Debrecen CS",
                        trapDiagnostics = listOf(
                            (k + m).toDouble() to "Terjebak tanda Kuadran II! Kamu memakai cos(120°) = +1/2, padahal di Kuadran II kosinus bernilai NEGATIF (-1/2)."
                        )
                    )
                } else {
                    val ans = (-k + m).toDouble()
                    PracticeProblem(
                        id = "trig3_tan135_${k}_$m",
                        nodeId = nodeId,
                        topicLabel = "Trigonometri · Lv 3 Tricky (Sudut Tumpul)",
                        question = "Hitung nilai eksak dari $k * tan(135°) + ${2 * m} * cos(60°).",
                        expectedNumericAnswer = ans,
                        solutionSteps = listOf(
                            "135° berada di Kuadran II -> tan(135°) = -tan(45°) = -1.",
                            "cos(60°) = 1/2 -> ${2 * m} * (1/2) = $m.",
                            "Total = -$k + $m = ${m - k}."
                        ),
                        oralEnglishHint = "In Quadrant II tangent is negative, so tan(135°) equals -1.",
                        examTag = "MEXT Math B · SH Debrecen CS",
                        trapDiagnostics = listOf(
                            (k + m).toDouble() to "Terjebak tanda tan(135°)! Di Kuadran II tangen bernilai NEGATIF (-1), bukan +1."
                        )
                    )
                }
            }
            else -> {
                // Master Lv 4: Parameterized Double-Angle & Quadrant II/III sign traps across Pythagorean triples (3-4-5, 5-12-13, 8-15-17)
                val triples = listOf(Triple(3, 4, 5), Triple(5, 12, 13), Triple(8, 15, 17))
                val (opp, adj, hyp) = triples[rng.nextInt(triples.size)]
                val hypSq = hyp * hyp
                when (rng.nextInt(3)) {
                    0 -> {
                        val ans = -(2 * opp * adj)
                        PracticeProblem(
                            id = "trig4_dbl_sin_${opp}_$hyp",
                            nodeId = nodeId,
                            topicLabel = "Trigonometri · Lv 4 Master (Sudut Rangkap + Kuadran II)",
                            question = "Diketahui sin(θ) = $opp/$hyp dengan θ di Kuadran II (90° < θ < 180°). Hitung nilai eksak $hypSq * sin(2θ).",
                            expectedNumericAnswer = ans.toDouble(),
                            solutionSteps = listOf(
                                "Karena θ di Kuadran II, cos(θ) bernilai NEGATIF: cos(θ) = -sqrt(1 - ($opp/$hyp)^2) = -$adj/$hyp.",
                                "Gunakan identitas sudut rangkap: sin(2θ) = 2 * sin(θ) * cos(θ) = 2 * ($opp/$hyp) * (-$adj/$hyp) = $ans/$hypSq.",
                                "Kalikan $hypSq -> hasil = $ans."
                            ),
                            oralEnglishHint = "Find cos(theta) = -$adj/$hyp using the Quadrant II sign, then apply sin(2*theta) = 2*sin(theta)*cos(theta).",
                            examTag = "MIT · MEXT Math B · POSTECH",
                            trapDiagnostics = listOf(
                                (-ans).toDouble() to "Terjebak tanda Kuadran II! Di Kuadran II cos(θ) bernilai NEGATIF (-$adj/$hyp), sehingga sin(2θ) negatif."
                            )
                        )
                    }
                    1 -> {
                        val ans = hypSq - 2 * opp * opp
                        PracticeProblem(
                            id = "trig4_dbl_cos_${opp}_$hyp",
                            nodeId = nodeId,
                            topicLabel = "Trigonometri · Lv 4 Master (Cos Sudut Rangkap)",
                            question = "Diketahui sin(θ) = $opp/$hyp. Hitung nilai eksak $hypSq * cos(2θ).",
                            expectedNumericAnswer = ans.toDouble(),
                            solutionSteps = listOf(
                                "Gunakan identitas cos(2θ) = 1 - 2*sin^2(θ) (tidak bergantung pada tanda cos).",
                                "cos(2θ) = 1 - 2*(${opp * opp}/$hypSq) = $ans/$hypSq.",
                                "$hypSq * ($ans/$hypSq) = $ans."
                            ),
                            oralEnglishHint = "Apply cos(2*theta) = 1 - 2*sin^2(theta) directly and multiply by $hypSq.",
                            examTag = "MEXT Math B · SH Debrecen CS"
                        )
                    }
                    else -> {
                        // Law of Sines + Circumradius R = a / (2 * sin A)
                        val aSide = rng.nextInt(4, 15) * 2
                        val rAns = aSide // since sin(30) = 1/2 -> 2R = a / (1/2) = 2a -> R = a
                        PracticeProblem(
                            id = "trig4_sines_r_$aSide",
                            nodeId = nodeId,
                            topicLabel = "Trigonometri · Lv 4 Master (Aturan Sinus & Lingkaran Luar)",
                            question = "Pada segitiga ABC diketahui panjang sisi a = $aSide dan sudut A = 30 derajat. Hitung jari-jari lingkaran luar (R) segitiga tersebut.",
                            expectedNumericAnswer = rAns.toDouble(),
                            solutionSteps = listOf(
                                "Gunakan Aturan Sinus diperluas: a / sin(A) = 2R.",
                                "Substitusi a = $aSide dan sin(30°) = 1/2: $aSide / (1/2) = 2R -> 2R = ${2 * aSide}.",
                                "Bagi 2: R = $rAns."
                            ),
                            oralEnglishHint = "Apply the extended Law of Sines a / sin(A) = 2R with sin(30 degrees) = 1/2 to solve for the circumradius R.",
                            examTag = "MEXT Math B · ETH · POSTECH",
                            trapDiagnostics = listOf(
                                (2 * aSide).toDouble() to "Nilai ${2 * aSide} adalah DIAMETER (2R), bukan jari-jari R! Bagi 2 untuk mendapatkan R."
                            )
                        )
                    }
                }
            }
        }
    }

    private fun generateCalculus(rng: Random, nodeId: String, level: Int): PracticeProblem {
        return when (level) {
            1 -> {
                if (rng.nextInt(2) == 0) {
                    // Authentic 0/0 Limit (matches Blok 4: Limit, Turunan & Integral!)
                    val a = rng.nextInt(2, 8)
                    val ans = 2 * a
                    PracticeProblem(
                        id = "calc1_lim00_$a",
                        nodeId = nodeId,
                        topicLabel = "Kalkulus · Lv 1 Limit Bentuk 0/0",
                        question = "Hitung nilai limit: lim(x -> $a) dari (x^2 - ${a * a}) / (x - $a).",
                        expectedNumericAnswer = ans.toDouble(),
                        solutionSteps = listOf(
                            "Substitusi langsung memberi 0/0 (bentuk tak tentu), jadi faktorkan pembilang: x^2 - ${a * a} = (x - $a)(x + $a).",
                            "Coret faktor pembuat nol (x - $a) sehingga tersisa (x + $a).",
                            "Substitusi x = $a: $a + $a = $ans."
                        ),
                        oralEnglishHint = "Factor the numerator as a difference of squares (x - $a)(x + $a), cancel (x - $a), then substitute x = $a.",
                        examTag = "SH Debrecen CS · MEXT Math B",
                        trapDiagnostics = listOf(
                            0.0 to "Bentuk 0/0 BUKAN berarti nilainya 0! Faktorkan pembilang untuk mencoret (x - $a) terlebih dahulu."
                        )
                    )
                } else {
                    val a = rng.nextInt(2, 6)
                    val b = rng.nextInt(1, 8)
                    val x0 = rng.nextInt(1, 5)
                    val ans = 2 * a * x0 + b
                    PracticeProblem(
                        id = "calc1_pow_${a}_${b}_$x0",
                        nodeId = nodeId,
                        topicLabel = "Kalkulus · Lv 1 Aturan Pangkat Turunan",
                        question = "Diberikan f(x) = ${a}x^2 + ${b}x. Hitung nilai turunan pertama f'($x0).",
                        expectedNumericAnswer = ans.toDouble(),
                        solutionSteps = listOf(
                            "Gunakan aturan pangkat: f'(x) = ${2 * a}x + $b.",
                            "Substitusi x = $x0: f'($x0) = ${2 * a}($x0) + $b = $ans."
                        ),
                        oralEnglishHint = "Differentiate term by term using the power rule to get ${2 * a}x + $b, then evaluate at x = $x0.",
                        examTag = "SH Debrecen CS · MEXT Math B"
                    )
                }
            }
            2 -> {
                when (rng.nextInt(3)) {
                    0 -> {
                        val a = rng.nextInt(2, 6)
                        val b = rng.nextInt(1, 8)
                        val x0 = rng.nextInt(1, 5)
                        val deriv = 3 * a * x0 * x0 + 2 * b * x0
                        PracticeProblem(
                            id = "calc2_tan_${a}_${b}_$x0",
                            nodeId = nodeId,
                            topicLabel = "Kalkulus · Lv 2 Garis Singgung",
                            question = "Tentukan gradien garis singgung kurva f(x) = ${a}x^3 + ${b}x^2 di x = $x0.",
                            expectedNumericAnswer = deriv.toDouble(),
                            solutionSteps = listOf(
                                "Turunkan terhadap x: f'(x) = ${3 * a}x^2 + ${2 * b}x.",
                                "Evaluasi di x = $x0: f'($x0) = ${3 * a}(${x0 * x0}) + ${2 * b}($x0) = $deriv."
                            ),
                            oralEnglishHint = "The tangent slope equals the first derivative evaluated at x = $x0.",
                            examTag = "SH Debrecen CS · MEXT Math B"
                        )
                    }
                    1 -> {
                        val a = rng.nextInt(2, 6)
                        val upper = rng.nextInt(2, 5)
                        val integralVal = a * upper * upper * upper
                        PracticeProblem(
                            id = "calc2_int_${a}_$upper",
                            nodeId = nodeId,
                            topicLabel = "Kalkulus · Lv 2 Integral Tentu",
                            question = "Hitung integral tentu dari 0 sampai $upper untuk fungsi f(x) = ${a * 3}x^2 dx.",
                            expectedNumericAnswer = integralVal.toDouble(),
                            solutionSteps = listOf(
                                "Antiturunan dari ${a * 3}x^2 adalah ${a}x^3.",
                                "Evaluasi batas [0, $upper]: ${a}($upper)^3 - 0 = $integralVal."
                            ),
                            oralEnglishHint = "By the Fundamental Theorem of Calculus, integrate ${a * 3}x^2 to ${a}x^3 and evaluate from 0 to $upper.",
                            examTag = "SH Debrecen CS · MEXT Math B"
                        )
                    }
                    else -> {
                        // Limit at infinity (SH Debrecen CS & MEXT Math B staple)
                        val c = rng.nextInt(2, 6)
                        val mult = rng.nextInt(2, 6)
                        val a = c * mult
                        val b = rng.nextInt(3, 11)
                        val d = rng.nextInt(1, 9)
                        PracticeProblem(
                            id = "calc2_liminf_${a}_$c",
                            nodeId = nodeId,
                            topicLabel = "Kalkulus · Lv 2 Limit Tak Hingga",
                            question = "Hitung nilai limit: lim(x -> tak hingga) dari (${a}x^2 + ${b}x) / (${c}x^2 + $d).",
                            expectedNumericAnswer = mult.toDouble(),
                            solutionSteps = listOf(
                                "Bagi pembilang dan penyebut dengan pangkat tertinggi x^2.",
                                "Diperoleh ($a + $b/x) / ($c + $d/x^2); saat x -> tak hingga, suku 1/x dan 1/x^2 menuju 0.",
                                "Hasil = $a / $c = $mult."
                            ),
                            oralEnglishHint = "Divide numerator and denominator by the highest power x^2; lower-order terms vanish, leaving the ratio of leading coefficients $a/$c.",
                            examTag = "SH Debrecen CS · MEXT Math B"
                        )
                    }
                }
            }
            3 -> {
                if (rng.nextInt(2) == 0) {
                    // Tricky: Chain rule inner derivative trap!
                    val a = rng.nextInt(2, 5)
                    val b = rng.nextInt(1, 5)
                    val x0 = rng.nextInt(1, 3)
                    val inner = a * x0 + b
                    val ans = 3 * a * inner * inner
                    val noChainTrap = 3 * inner * inner
                    PracticeProblem(
                        id = "calc3_chain_${a}_${b}_$x0",
                        nodeId = nodeId,
                        topicLabel = "Kalkulus · Lv 3 Tricky (Aturan Rantai)",
                        question = "Jika f(x) = (${a}x + $b)^3, hitung f'($x0).",
                        expectedNumericAnswer = ans.toDouble(),
                        solutionSteps = listOf(
                            "Aturan rantai: f'(x) = 3(${a}x + $b)^2 * d/dx(${a}x + $b) = ${3 * a}(${a}x + $b)^2.",
                            "Substitusi x = $x0: ${3 * a} * (${inner})^2 = ${3 * a} * ${inner * inner} = $ans."
                        ),
                        oralEnglishHint = "Apply the chain rule: differentiate the outer cube and multiply by the inner derivative $a.",
                        examTag = "MEXT Math B · GKS-U POSTECH",
                        trapDiagnostics = listOf(
                            noChainTrap.toDouble() to "Lupa Aturan Rantai! Kamu menurunkan pangkat luar 3(${a}x+$b)^2 = $noChainTrap tetapi lupa mengalikan turunan dalam d/dx(${a}x+$b) = $a."
                        )
                    )
                } else {
                    // Tricky: symmetric odd-function integral trap
                    val a = rng.nextInt(2, 5)
                    val k = rng.nextInt(3, 9)
                    val c = rng.nextInt(2, 6)
                    val ans = 2 * a * c
                    PracticeProblem(
                        id = "calc3_sym_${a}_${k}_$c",
                        nodeId = nodeId,
                        topicLabel = "Kalkulus · Lv 3 Tricky (Integral Fungsi Ganjil)",
                        question = "Hitung integral tentu dari -$a sampai $a untuk fungsi (${k}x^3 + $c) dx.",
                        expectedNumericAnswer = ans.toDouble(),
                        solutionSteps = listOf(
                            "Suku ${k}x^3 adalah fungsi GANJIL, sehingga integralnya pada batas simetris [-$a, $a] tepat bernilai 0.",
                            "Tersisa integral konstanta $c pada panjang interval ($a - (-$a)) = ${2 * a}.",
                            "Hasil = $c * ${2 * a} = $ans."
                        ),
                        oralEnglishHint = "Since ${k}x^3 is an odd function over a symmetric interval [-$a, $a], its integral vanishes, leaving only the constant term integrated over length ${2 * a}.",
                        examTag = "MEXT Math B · GKS-U UNIST",
                        trapDiagnostics = listOf(
                            (a * c).toDouble() to "Panjang interval dari -$a ke $a adalah ${2 * a} (bukan $a)! Kamu lupa menggandakan integral konstanta pada [-$a, $a]."
                        )
                    )
                }
            }
            else -> {
                when (rng.nextInt(3)) {
                    0 -> {
                        // Master Lv 4: Optimization / critical point synthesis
                        val s = rng.nextInt(5, 13)
                        val p = 4 * s
                        val maxArea = s * s
                        PracticeProblem(
                            id = "calc4_opt_$s",
                            nodeId = nodeId,
                            topicLabel = "Kalkulus · Lv 4 Master (Optimasi Turunan)",
                            question = "Sebuah lahan persegi panjang dipagari kawat sepanjang keliling $p meter. Dengan kalkulus turunan, berapakah LUAS MAKSIMUM yang dapat dicapai (m^2)?",
                            expectedNumericAnswer = maxArea.toDouble(),
                            solutionSteps = listOf(
                                "Keliling 2x + 2y = $p -> y = ${p / 2} - x.",
                                "Luas A(x) = x(${p / 2} - x) = ${p / 2}x - x^2.",
                                "Syarat stasioner A'(x) = ${p / 2} - 2x = 0 -> x = $s, y = $s (A''(x) = -2 < 0 -> maksimum).",
                                "Luas maksimum = $s * $s = $maxArea m^2."
                            ),
                            oralEnglishHint = "Express area A(x) in one variable using the perimeter constraint, set A'(x) = 0, and confirm A''(x) < 0 for a maximum.",
                            examTag = "MIT 18.01 · MEXT Math B · POSTECH"
                        )
                    }
                    1 -> {
                        // Master Lv 4: U-Substitution Definite Integral ∫_0^u 2x*(x^2 + k) dx = [(x^2+k)^2 / 2]_0^u
                        val u = rng.nextInt(2, 5)
                        val k = rng.nextInt(1, 5)
                        val upperTerm = u * u + k
                        val ans = (upperTerm * upperTerm - k * k) / 2.0
                        PracticeProblem(
                            id = "calc4_usub_${u}_$k",
                            nodeId = nodeId,
                            topicLabel = "Kalkulus · Lv 4 Master (Integral Substitusi u)",
                            question = "Hitung integral tentu dari 0 sampai $u untuk fungsi 2x * (x^2 + $k) dx.",
                            expectedNumericAnswer = ans,
                            solutionSteps = listOf(
                                "Misalkan u = x^2 + $k, maka du = 2x dx.",
                                "Batas baru: saat x = 0 -> u = $k; saat x = $u -> u = $upperTerm.",
                                "Integral menjadi [u^2 / 2] dari $k sampai $upperTerm = (${upperTerm * upperTerm} - ${k * k}) / 2 = $ans."
                            ),
                            oralEnglishHint = "Let u = x^2 + $k so du = 2x dx, convert limits to [$k, $upperTerm], and integrate u du.",
                            examTag = "MIT 18.01 · MEXT Math B · ETH"
                        )
                    }
                    else -> {
                        // Master Lv 4: Area bounded by y = k*x and y = x^2 -> ∫_0^k (kx - x^2) dx = k^3 / 6
                        val m = rng.nextInt(1, 4)
                        val k = 6 * m
                        val ans = (k * k * k) / 6
                        PracticeProblem(
                            id = "calc4_area_$k",
                            nodeId = nodeId,
                            topicLabel = "Kalkulus · Lv 4 Master (Luas Antara Dua Kurva)",
                            question = "Hitung luas daerah tertutup yang dibatasi oleh garis y = ${k}x dan parabola y = x^2.",
                            expectedNumericAnswer = ans.toDouble(),
                            solutionSteps = listOf(
                                "Cari titik potong kurva: x^2 = ${k}x -> x(x - $k) = 0 -> x = 0 dan x = $k.",
                                "Pada [0, $k], garis ${k}x berada di atas x^2, sehingga Luas = integral 0..$k dari (${k}x - x^2) dx.",
                                "Evaluasi [${k}/2 * x^2 - x^3/3] di $k = ${k * k * k / 2} - ${k * k * k / 3} = $k^3 / 6 = $ans."
                            ),
                            oralEnglishHint = "Find intersection points x = 0 and x = $k, then integrate (top minus bottom) = (${k}x - x^2) from 0 to $k.",
                            examTag = "MIT 18.01 · MEXT Math B · SH Debrecen"
                        )
                    }
                }
            }
        }
    }

    private fun generateSequences(rng: Random, nodeId: String, level: Int): PracticeProblem {
        return when (level) {
            1 -> {
                val a1 = rng.nextInt(2, 10)
                val d = rng.nextInt(2, 7)
                val n = rng.nextInt(6, 12)
                val an = a1 + (n - 1) * d
                PracticeProblem(
                    id = "seq1_${a1}_${d}_$n",
                    nodeId = nodeId,
                    topicLabel = "Barisan · Lv 1 Suku ke-n Aritmetika",
                    question = "Barisan aritmetika memiliki suku pertama a1 = $a1 dan beda d = $d. Tentukan suku ke-$n (a_$n).",
                    expectedNumericAnswer = an.toDouble(),
                    solutionSteps = listOf(
                        "a_n = a1 + (n - 1) * d.",
                        "a_$n = $a1 + (${n - 1}) * $d = $an."
                    ),
                    oralEnglishHint = "Use the arithmetic n-th term formula a_n = a_1 + (n - 1)d."
                )
            }
            2 -> {
                val a1 = rng.nextInt(2, 10)
                val d = rng.nextInt(2, 7)
                val n = rng.nextInt(6, 15)
                val sn = n * (2 * a1 + (n - 1) * d) / 2
                PracticeProblem(
                    id = "seq2_${a1}_${d}_$n",
                    nodeId = nodeId,
                    topicLabel = "Barisan · Lv 2 Jumlah Deret Aritmetika",
                    question = "Barisan aritmetika memiliki suku pertama a1 = $a1 dan beda d = $d. Hitung jumlah $n suku pertama (S_$n).",
                    expectedNumericAnswer = sn.toDouble(),
                    solutionSteps = listOf(
                        "S_n = (n/2) * (2*a1 + (n-1)*d).",
                        "S_$n = ($n/2) * (${2 * a1} + ${(n - 1) * d}) = $sn."
                    ),
                    oralEnglishHint = "Apply the arithmetic series sum formula S_n = n/2 * (2a_1 + (n-1)d)."
                )
            }
            3 -> {
                if (rng.nextInt(2) == 0) {
                    // Tricky: shifted index + negative common difference
                    val a1 = rng.nextInt(30, 55)
                    val d = -rng.nextInt(3, 7)
                    val a3 = a1 + 2 * d
                    val a7 = a1 + 6 * d
                    val a10 = a1 + 9 * d
                    PracticeProblem(
                        id = "seq3_shift_${a3}_$a7",
                        nodeId = nodeId,
                        topicLabel = "Barisan · Lv 3 Tricky (Indeks Geser & Beda Negatif)",
                        question = "Pada barisan aritmetika diketahui a_3 = $a3 dan a_7 = $a7. Tentukan nilai a_10.",
                        expectedNumericAnswer = a10.toDouble(),
                        solutionSteps = listOf(
                            "Selisih 4 langkah: a_7 - a_3 = 4d -> $a7 - $a3 = ${a7 - a3} -> d = $d (negatif!).",
                            "Dari a_7 ke a_10 maju 3 langkah: a_10 = a_7 + 3d = $a7 + 3($d) = $a10."
                        ),
                        oralEnglishHint = "Compute the negative common difference d = (a_7 - a_3)/4 = $d, then add 3d to a_7 to reach a_10."
                    )
                } else {
                    // Tricky MEXT Math B staple: Linear recurrence relation a_{n+1} = 2*a_n + q
                    val a1 = rng.nextInt(1, 5)
                    val q = rng.nextInt(1, 6)
                    val a2 = 2 * a1 + q
                    val a3 = 2 * a2 + q
                    val a4 = 2 * a3 + q
                    PracticeProblem(
                        id = "seq3_rec_${a1}_$q",
                        nodeId = nodeId,
                        topicLabel = "Barisan · Lv 3 Tricky (Relasi Rekurensi)",
                        question = "Barisan didefinisikan rekursif oleh a_1 = $a1 dan a_(n+1) = 2 * a_n + $q untuk n >= 1. Hitung nilai suku ke-4 (a_4).",
                        expectedNumericAnswer = a4.toDouble(),
                        solutionSteps = listOf(
                            "Terapkan aturan rekurensi bertahap dari n = 1.",
                            "a_2 = 2($a1) + $q = $a2; a_3 = 2($a2) + $q = $a3.",
                            "a_4 = 2($a3) + $q = $a4."
                        ),
                        oralEnglishHint = "Iterate the linear recurrence a_(n+1) = 2*a_n + $q step by step from a_1 to a_4.",
                        examTag = "MEXT Math B · MIT · SH Debrecen CS"
                    )
                }
            }
            else -> {
                if (rng.nextInt(2) == 0) {
                    // Master Lv 4: infinite alternating convergent geometric series S_inf = a / (1 - r) (no r leak in question!)
                    val k = rng.nextInt(3, 12)
                    val a = 6 * k
                    val ans = 4 * k
                    PracticeProblem(
                        id = "seq4_inf_$a",
                        nodeId = nodeId,
                        topicLabel = "Barisan · Lv 4 Master (Deret Geometri Tak Hingga)",
                        question = "Hitung jumlah deret geometri tak hingga konvergen: $a - ${a / 2} + ${a / 4.0} - ${a / 8.0} + ...",
                        expectedNumericAnswer = ans.toDouble(),
                        solutionSteps = listOf(
                            "Cari rasio r = (-${a / 2}) / $a = -1/2; cek konvergensi |r| = 0.5 < 1.",
                            "Penyebut adalah 1 - (-1/2) = 3/2, BUKAN 1 - 1/2.",
                            "S_inf = a / (1 - r) = $a / (3/2) = $ans."
                        ),
                        oralEnglishHint = "Identify the alternating ratio r = -1/2; since |r| < 1, apply a/(1 - r) watching the double negative 1 - (-1/2) = 3/2.",
                        examTag = "MIT · MEXT Math B · GKS-U POSTECH",
                        trapDiagnostics = listOf(
                            (2 * a).toDouble() to "Terjebak tanda ganda pada 1 - r! Karena r = -1/2, maka 1 - (-1/2) = 3/2 (bukan 1/2)."
                        )
                    )
                } else {
                    // Master Lv 4: Telescoping Series sum_{k=1}^{n} 1/(k*(k+1)) = n / (n+1)
                    val n = rng.nextInt(5, 16)
                    PracticeProblem(
                        id = "seq4_tele_$n",
                        nodeId = nodeId,
                        topicLabel = "Barisan · Lv 4 Master (Deret Teleskopik)",
                        question = "Hitung jumlah eksak (boleh dalam pecahan) deret: 1/(1*2) + 1/(2*3) + 1/(3*4) + ... + 1/($n*${n + 1}).",
                        expectedNumericAnswer = n.toDouble() / (n + 1).toDouble(),
                        solutionSteps = listOf(
                            "Pecah tiap suku dengan pecahan parsial: 1/(k(k+1)) = 1/k - 1/(k+1).",
                            "Semua suku tengah saling meniadakan (teleskopik), tersisa 1 - 1/${n + 1}.",
                            "Hasil eksak = $n/${n + 1}."
                        ),
                        oralEnglishHint = "Decompose 1/(k(k+1)) into 1/k - 1/(k+1) so intermediate terms telescope, leaving 1 - 1/${n + 1}.",
                        examTag = "MIT · MEXT Math B · ETH"
                    )
                }
            }
        }
    }

    private fun generateCombinatorics(rng: Random, nodeId: String, level: Int): PracticeProblem {
        return when (level) {
            1 -> {
                if (rng.nextInt(2) == 0) {
                    val n = rng.nextInt(5, 9)
                    val k = rng.nextInt(2, 4)
                    val comb = nCr(n, k)
                    PracticeProblem(
                        id = "comb1_${n}_$k",
                        nodeId = nodeId,
                        topicLabel = "Kombinatorika · Lv 1 Kombinasi Dasar",
                        question = "Dari $n kandidat teknik, berapa banyak cara memilih tim beranggotakan $k orang (urutan tidak diperhatikan)?",
                        expectedNumericAnswer = comb.toDouble(),
                        solutionSteps = listOf(
                            "Gunakan kombinasi C($n, $k) = $n! / ($k! * (${n - k})!).",
                            "C($n, $k) = $comb."
                        ),
                        oralEnglishHint = "Since selection order does not matter, compute the binomial coefficient $n choose $k.",
                        examTag = "SH Debrecen CS · mathematics_1_1"
                    )
                } else {
                    // SH Debrecen official mathematics_1_1.pdf staple: Descriptive Statistics (Mean & Median)
                    val base = rng.nextInt(4, 14)
                    val d = rng.nextInt(2, 5)
                    val data = listOf(base - 2 * d, base - d, base, base + d, base + 2 * d)
                    PracticeProblem(
                        id = "comb1_stat_${base}_$d",
                        nodeId = nodeId,
                        topicLabel = "Statistika · Lv 1 Rata-rata & Median",
                        question = "Lima pengukuran jarak sensor (cm) tercatat: ${data.joinToString(", ")}. Hitung nilai rata-rata (mean) dari kelima data tersebut.",
                        expectedNumericAnswer = base.toDouble(),
                        solutionSteps = listOf(
                            "Jumlahkan seluruh 5 data: ${data.sum()}.",
                            "Bagi dengan banyak data (5): ${data.sum()} / 5 = $base."
                        ),
                        oralEnglishHint = "Sum all five sensor readings and divide by five; because the sequence is symmetric, the mean equals the middle value $base.",
                        examTag = "SH Debrecen CS · mathematics_1_1"
                    )
                }
            }
            2 -> {
                if (rng.nextInt(2) == 0) {
                    val n = rng.nextInt(5, 11)
                    val perm = n * (n - 1) * (n - 2)
                    PracticeProblem(
                        id = "comb2_perm_$n",
                        nodeId = nodeId,
                        topicLabel = "Kombinatorika · Lv 2 Permutasi Peran",
                        question = "Dari $n anggota lab robotika, berapa cara memilih 1 Ketua, 1 Hardware Lead, dan 1 Vision Lead (semua posisi berbeda)?",
                        expectedNumericAnswer = perm.toDouble(),
                        solutionSteps = listOf(
                            "Karena jabatan berbeda, urutan DIPERHATIKAN -> gunakan permutasi P($n, 3).",
                            "P($n, 3) = $n * ${n - 1} * ${n - 2} = $perm."
                        ),
                        oralEnglishHint = "Because each role is distinct, order matters, so multiply $n by ${n - 1} by ${n - 2}.",
                        examTag = "SH Debrecen CS"
                    )
                } else {
                    // SH Debrecen official syllabus: Sets & Venn Diagram Inclusion-Exclusion |A u B| = |A| + |B| - |A n B|
                    val a = rng.nextInt(18, 32)
                    val b = rng.nextInt(15, 28)
                    val both = rng.nextInt(5, minOf(a, b) - 3)
                    val totalClass = a + b - both + rng.nextInt(4, 12)
                    val neither = totalClass - (a + b - both)
                    PracticeProblem(
                        id = "comb2_venn_${a}_${b}_$both",
                        nodeId = nodeId,
                        topicLabel = "Himpunan & Venn · Lv 2 Inklusi-Eksklusi",
                        question = "Di kelas CS berisi $totalClass mahasiswa, $a menguasai Python, $b menguasai C++, dan $both menguasai keduanya. Berapa mahasiswa yang TIDAK menguasai keduanya?",
                        expectedNumericAnswer = neither.toDouble(),
                        solutionSteps = listOf(
                            "Gunakan prinsip inklusi-eksklusi: |Python u C++| = $a + $b - $both = ${a + b - both}.",
                            "Mahasiswa yang tidak menguasai keduanya = $totalClass - ${a + b - both} = $neither."
                        ),
                        oralEnglishHint = "Apply inclusion-exclusion: union size is $a + $b - $both, then subtract from total $totalClass.",
                        examTag = "SH Debrecen CS · mathematics_1_1 · TU Delft CST",
                        trapDiagnostics = listOf(
                            (a + b - both).toDouble() to "Nilai ${a + b - both} adalah jumlah yang menguasai minimal satu bahasa! Pertanyaannya yang TIDAK menguasai keduanya (komplemen dari $totalClass)."
                        )
                    )
                }
            }
            3 -> {
                if (rng.nextInt(2) == 0) {
                    // Tricky: mandatory captain included -> choose remaining k-1 from n-1!
                    val n = rng.nextInt(6, 10)
                    val k = rng.nextInt(3, 5)
                    val ans = nCr(n - 1, k - 1)
                    PracticeProblem(
                        id = "comb3_must_${n}_$k",
                        nodeId = nodeId,
                        topicLabel = "Kombinatorika · Lv 3 Tricky (Syarat Wajib)",
                        question = "Dari $n insinyur, dipilih tim berisi $k orang dengan syarat 1 ketua tim tertentu WAJIB masuk. Berapa banyak susunan tim yang mungkin?",
                        expectedNumericAnswer = ans.toDouble(),
                        solutionSteps = listOf(
                            "Karena 1 orang wajib masuk, kurangi total kandidat dan kursi kosong masing-masing 1.",
                            "Kita hanya memilih ${k - 1} orang lagi dari ${n - 1} kandidat tersisa: C(${n - 1}, ${k - 1}).",
                            "C(${n - 1}, ${k - 1}) = $ans."
                        ),
                        oralEnglishHint = "Fix the mandatory member first, which reduces the problem to choosing ${k - 1} remaining members from ${n - 1} candidates."
                    )
                } else {
                    // Tricky: Binomial expansion coefficient of x^2 in (x + a)^n -> C(n, 2) * a^(n-2)
                    val n = rng.nextInt(4, 7)
                    val a = rng.nextInt(2, 4)
                    val coeff = nCr(n, 2) * a.toDouble().pow(n - 2).toLong()
                    PracticeProblem(
                        id = "comb3_binom_${n}_$a",
                        nodeId = nodeId,
                        topicLabel = "Kombinatorika · Lv 3 Tricky (Koefisien Binomial)",
                        question = "Tentukan koefisien suku x^2 pada penjabaran binomial (x + $a)^$n.",
                        expectedNumericAnswer = coeff.toDouble(),
                        solutionSteps = listOf(
                            "Teorema Binomial: suku ke-k berbentuk C($n, k) * x^k * $a^($n - k).",
                            "Untuk x^2, ambil k = 2: koefisien = C($n, 2) * $a^${n - 2}.",
                            "C($n, 2) = ${nCr(n, 2)} dan $a^${n - 2} = ${a.toDouble().pow(n - 2).toLong()}, sehingga hasil = $coeff."
                        ),
                        oralEnglishHint = "By the Binomial Theorem, the x^2 coefficient is ($n choose 2) multiplied by $a^${n - 2}.",
                        examTag = "MIT · SH Debrecen CS · MEXT",
                        trapDiagnostics = listOf(
                            nCr(n, 2).toDouble() to "Jangan lupa mengalikan konstanta $a^${n - 2} pada suku binomial, bukan hanya C($n, 2)!"
                        )
                    )
                }
            }
            else -> {
                if (rng.nextInt(2) == 0) {
                    // Master Lv 4: complement counting ("minimal 1 spesialis AI")
                    val aiCount = rng.nextInt(2, 4)
                    val mechCount = rng.nextInt(4, 6)
                    val total = aiCount + mechCount
                    val team = 3
                    val ans = nCr(total, team) - nCr(mechCount, team)
                    PracticeProblem(
                        id = "comb4_comp_${aiCount}_$mechCount",
                        nodeId = nodeId,
                        topicLabel = "Kombinatorika · Lv 4 Master (Hitung Komplemen)",
                        question = "Ada $aiCount insinyur AI dan $mechCount insinyur Mekanik. Berapa banyak cara membentuk tim 3 orang yang memuat MINIMAL 1 insinyur AI?",
                        expectedNumericAnswer = ans.toDouble(),
                        solutionSteps = listOf(
                            "Gunakan komplemen: (Minimal 1 AI) = (Semua tim 3 orang) - (Tim tanpa AI sama sekali).",
                            "Semua tim = C($total, 3) = ${nCr(total, 3)}; Tanpa AI = C($mechCount, 3) = ${nCr(mechCount, 3)}.",
                            "Hasil = ${nCr(total, 3)} - ${nCr(mechCount, 3)} = $ans."
                        ),
                        oralEnglishHint = "Use complementary counting: subtract the number of all-mechanical teams from the total number of 3-person teams.",
                        examTag = "MIT · SH Debrecen CS"
                    )
                } else {
                    // Master Lv 4: Independent Sensor Redundancy Probability P(at least 1 works) = 1 - p1*p2
                    val pFail1Pct = listOf(10, 20, 25)[rng.nextInt(3)]
                    val pFail2Pct = listOf(20, 40, 50)[rng.nextInt(3)]
                    val pBothFail = (pFail1Pct / 100.0) * (pFail2Pct / 100.0)
                    val pAtLeastOne = 1.0 - pBothFail
                    PracticeProblem(
                        id = "comb4_prob_${pFail1Pct}_$pFail2Pct",
                        nodeId = nodeId,
                        topicLabel = "Probabilitas · Lv 4 Master (Redundansi Sensor)",
                        question = "Drone memakai 2 sensor independen: peluang gagal LiDAR = $pFail1Pct% dan peluang gagal Kamera = $pFail2Pct%. Berapa peluang MINIMAL SATU sensor bekerja normal? (tulis desimal, mis. 0.96)",
                        expectedNumericAnswer = pAtLeastOne,
                        solutionSteps = listOf(
                            "Gunakan komplemen probabilitas: P(minimal 1 aktif) = 1 - P(keduanya gagal).",
                            "Karena saling independen: P(keduanya gagal) = ${pFail1Pct / 100.0} * ${pFail2Pct / 100.0} = $pBothFail.",
                            "P(minimal 1 aktif) = 1 - $pBothFail = $pAtLeastOne."
                        ),
                        oralEnglishHint = "Compute the complement probability: 1 minus the product of both independent failure probabilities.",
                        examTag = "MIT 6.041 · Robotics Autonomy · TU Delft",
                        trapDiagnostics = listOf(
                            pBothFail to "Nilai $pBothFail adalah peluang KEDUANYA gagal! Kurangkan dari 1 untuk mendapat peluang minimal 1 aktif."
                        )
                    )
                }
            }
        }
    }

    private fun nCr(n: Int, r: Int): Long {
        if (r < 0 || r > n) return 0L
        val k = minOf(r, n - r)
        var res = 1L
        for (i in 1..k) {
            res = res * (n - k + i) / i
        }
        return res
    }

    private fun generateMatrixVector(rng: Random, nodeId: String, level: Int): PracticeProblem {
        return when (level) {
            1 -> {
                val u1 = rng.nextInt(1, 6)
                val u2 = rng.nextInt(1, 6)
                val v1 = rng.nextInt(1, 6)
                val v2 = rng.nextInt(1, 6)
                val dot = u1 * v1 + u2 * v2
                PracticeProblem(
                    id = "mat1_dot_${u1}_${u2}_${v1}_$v2",
                    nodeId = nodeId,
                    topicLabel = "Vektor · Lv 1 Dot Product 2D",
                    question = "Hitung dot product (perkalian titik) vektor u = ($u1, $u2) dan v = ($v1, $v2).",
                    expectedNumericAnswer = dot.toDouble(),
                    solutionSteps = listOf(
                        "u · v = u1*v1 + u2*v2 = ($u1)($v1) + ($u2)($v2) = ${u1 * v1} + ${u2 * v2} = $dot."
                    ),
                    oralEnglishHint = "Multiply corresponding components and add them together: u1*v1 + u2*v2."
                )
            }
            2 -> {
                if (rng.nextInt(2) == 0) {
                    val a = rng.nextInt(1, 6)
                    val b = rng.nextInt(1, 5)
                    val c = rng.nextInt(1, 5)
                    val d = rng.nextInt(2, 7)
                    val det = a * d - b * c
                    PracticeProblem(
                        id = "mat2_det_${a}_${b}_${c}_$d",
                        nodeId = nodeId,
                        topicLabel = "Matriks · Lv 2 Determinan 2x2",
                        question = "Hitung determinan matriks A = [[$a, $b], [$c, $d]].",
                        expectedNumericAnswer = det.toDouble(),
                        solutionSteps = listOf(
                            "det(A) = ad - bc = ($a)($d) - ($b)($c) = $det.",
                            "Matriks punya invers jika dan hanya jika det(A) != 0."
                        ),
                        oralEnglishHint = "The determinant of a 2x2 matrix is ad - bc.",
                        examTag = "SH Debrecen CS · GKS-U UNIST",
                        trapDiagnostics = listOf(
                            (a * d + b * c).toDouble() to "Rumus determinan adalah ad - bc (DIKURANG, bukan ditambah +bc)."
                        )
                    )
                } else {
                    // Orthogonal vectors u . v = 0 (Robotics/CV staple)
                    val m = rng.nextInt(2, 5)
                    val u2 = rng.nextInt(2, 6)
                    val v1 = rng.nextInt(2, 5)
                    val u1 = m * v1
                    val kAns = -(u1 * v1) / u2.toDouble()
                    // Pick u2 dividing u1*v1 cleanly
                    val u1Clean = u2 * m
                    val kClean = -(u1Clean * v1) / u2
                    PracticeProblem(
                        id = "mat2_orth_${u1Clean}_${u2}_$v1",
                        nodeId = nodeId,
                        topicLabel = "Vektor · Lv 2 Vektor Tegak Lurus (Ortogonal)",
                        question = "Tentukan nilai k agar vektor u = ($u1Clean, $u2) dan v = ($v1, k) saling TEGAK LURUS (ortogonal).",
                        expectedNumericAnswer = kClean.toDouble(),
                        solutionSteps = listOf(
                            "Syarat dua vektor tegak lurus: dot product u . v = 0.",
                            "($u1Clean)($v1) + ($u2)(k) = 0 -> ${u2}k = -${u1Clean * v1}.",
                            "k = $kClean."
                        ),
                        oralEnglishHint = "Two vectors are orthogonal precisely when their dot product equals zero: u1*v1 + u2*k = 0.",
                        examTag = "SH Debrecen CS · Robotics CV",
                        trapDiagnostics = listOf(
                            (-kClean).toDouble() to "Tanda minus terbalik saat memindahkan ${u1Clean * v1} ke ruas kanan!"
                        )
                    )
                }
            }
            3 -> {
                if (rng.nextInt(2) == 0) {
                    // Tricky: Singular matrix parameter trap (det = 0)
                    val c = rng.nextInt(2, 5)
                    val m = rng.nextInt(2, 5)
                    val a = c * m
                    val d = rng.nextInt(2, 6)
                    val k = m * d
                    PracticeProblem(
                        id = "mat3_sing_${a}_${c}_$d",
                        nodeId = nodeId,
                        topicLabel = "Matriks · Lv 3 Tricky (Matriks Singular)",
                        question = "Tentukan nilai k agar matriks A = [[$a, k], [$c, $d]] TIDAK memiliki invers (singular).",
                        expectedNumericAnswer = k.toDouble(),
                        solutionSteps = listOf(
                            "Syarat matriks tidak punya invers adalah det(A) = 0.",
                            "det(A) = ($a)($d) - (k)($c) = 0 -> ${c}k = ${a * d}.",
                            "k = ${a * d} / $c = $k."
                        ),
                        oralEnglishHint = "A matrix is singular (non-invertible) precisely when its determinant equals zero: ad - kc = 0.",
                        examTag = "SH Debrecen CS · MEXT Math B"
                    )
                } else {
                    // Tricky: 3x3 Upper-Triangular Matrix Determinant (instant diagonal product!)
                    val d1 = rng.nextInt(2, 6)
                    val d2 = rng.nextInt(2, 6)
                    val d3 = rng.nextInt(2, 5)
                    val u12 = rng.nextInt(1, 9)
                    val u13 = rng.nextInt(1, 9)
                    val u23 = rng.nextInt(1, 9)
                    val det = d1 * d2 * d3
                    PracticeProblem(
                        id = "mat3_tri3_${d1}_${d2}_$d3",
                        nodeId = nodeId,
                        topicLabel = "Matriks · Lv 3 Tricky (Determinan Segitiga 3x3)",
                        question = "Hitung determinan matriks 3x3 segitiga atas A = [[$d1, $u12, $u13], [0, $d2, $u23], [0, 0, $d3]].",
                        expectedNumericAnswer = det.toDouble(),
                        solutionSteps = listOf(
                            "Kenali struktur matriks segitiga atas (semua entri di bawah diagonal utama adalah 0).",
                            "Determinan matriks segitiga adalah hasil kali diagonal utamanya: d1 * d2 * d3.",
                            "det(A) = $d1 * $d2 * $d3 = $det."
                        ),
                        oralEnglishHint = "Because the matrix is upper triangular, its determinant equals simply the product of its main diagonal entries.",
                        examTag = "MIT 18.06 · GKS-U POSTECH · SH Debrecen"
                    )
                }
            }
            else -> {
                if (rng.nextInt(2) == 0) {
                    // Master Lv 4: scaling determinant trap det(s * A) = s^2 * det(A) for 2x2!
                    val detA = rng.nextInt(2, 7)
                    val s = rng.nextInt(2, 5)
                    val ans = s * s * detA
                    PracticeProblem(
                        id = "mat4_scale_${s}_$detA",
                        nodeId = nodeId,
                        topicLabel = "Matriks · Lv 4 Master (Sifat det(cA))",
                        question = "Diketahui A adalah matriks 2x2 dengan det(A) = $detA. Berapakah nilai det(${s}A)?",
                        expectedNumericAnswer = ans.toDouble(),
                        solutionSteps = listOf(
                            "Untuk matriks n x n, setiap baris dikali skalar $s sehingga det(${s}A) = ${s}^n * det(A).",
                            "Karena matriks 2x2 (n = 2), faktor skalanya adalah ${s}^2 = ${s * s}.",
                            "det(${s}A) = ${s * s} * $detA = $ans."
                        ),
                        oralEnglishHint = "Scaling an n-by-n matrix by c multiplies its determinant by c^n, so for a 2x2 matrix det(${s}A) = ${s}^2 * det(A).",
                        examTag = "MIT 18.06 · MEXT Math B · GKS-U POSTECH",
                        trapDiagnostics = listOf(
                            (s * detA).toDouble() to "Jebakan dimensi matriks! Untuk matriks 2x2, det(${s}A) = ${s}^2 * det(A), BUKAN ${s} * det(A)."
                        )
                    )
                } else {
                    // Master Lv 4: MIT 18.06 Eigenvalue Trace property tr(A) = lambda1 + lambda2
                    val l1 = rng.nextInt(2, 7)
                    val l2 = rng.nextInt(l1 + 1, 11)
                    val a11 = rng.nextInt(1, l1 + l2 - 1)
                    val a22 = (l1 + l2) - a11
                    // Construct valid off-diagonals matching det = l1*l2 = a11*a22 - b*c -> b*c = a11*a22 - l1*l2
                    val prodBc = a11 * a22 - l1 * l2
                    PracticeProblem(
                        id = "mat4_eig_${l1}_${l2}_$a11",
                        nodeId = nodeId,
                        topicLabel = "Matriks · Lv 4 Master (Trace & Eigenvalue)",
                        question = "Matriks 2x2 A = [[$a11, 1], [$prodBc, $a22]] memiliki salah satu eigenvalue λ1 = $l1. Tanpa menghitung polinomial karakteristik penuh, tentukan eigenvalue kedua (λ2).",
                        expectedNumericAnswer = l2.toDouble(),
                        solutionSteps = listOf(
                            "Gunakan sifat invarian Trace: jumlah semua eigenvalue sama dengan jumlah diagonal utama (tr(A) = λ1 + λ2).",
                            "Hitung trace: tr(A) = $a11 + $a22 = ${a11 + a22}.",
                            "Maka λ2 = tr(A) - λ1 = ${a11 + a22} - $l1 = $l2."
                        ),
                        oralEnglishHint = "Use the trace identity: the sum of eigenvalues equals the sum of the main diagonal entries, so lambda_2 = tr(A) - lambda_1.",
                        examTag = "MIT 18.06 · Robotics Control · ETH"
                    )
                }
            }
        }
    }

    private fun generateLogic(rng: Random, nodeId: String, level: Int): PracticeProblem {
        // Parametric Discrete Logic & MIT 6.042J / SH Debrecen CS Problem Bank (zero single-question repetition!)
        when (level) {
            1 -> {
                if (rng.nextInt(2) == 0) {
                    val scenarios = listOf(
                        Triple(
                            "Pernyataan: 'Jika sistem stabil, maka error menuju nol' (P -> Q). Apa bentuk kontraposisinya?",
                            listOf("jika error tidak menuju nol maka sistem tidak stabil", "~q -> ~p", "not q implies not p"),
                            "Kontraposisi dari P -> Q membalik urutan dan menegasi kedua ruas: ~Q -> ~P (Jika error tidak menuju nol, maka sistem tidak stabil)."
                        ),
                        Triple(
                            "Pernyataan kontrol: 'Jika sensor terkalibrasi, maka drift bernilai kecil' (P -> Q). Tuliskan simbol kontraposisinya (dalam P dan Q).",
                            listOf("~q -> ~p", "not q implies not p"),
                            "Kontraposisi dari implikasi P -> Q selalu berbentuk ~Q -> ~P (ekuivalen secara logika)."
                        )
                    )
                    val pick = scenarios[rng.nextInt(scenarios.size)]
                    return PracticeProblem(
                        id = "log1_contra_${rng.nextInt(10000)}",
                        nodeId = nodeId,
                        topicLabel = "Logika · Lv 1 Kontraposisi",
                        question = pick.first,
                        expectedNumericAnswer = null,
                        acceptedTextAnswers = pick.second,
                        solutionSteps = listOf(pick.third),
                        oralEnglishHint = "The contrapositive of P implies Q flips and negates both parts: if not Q, then not P.",
                        hints = listOf(
                            "Konsep Kontraposisi: Implikasi P -> Q selalu ekuivalen dengan membalik posisi P dan Q sekaligus menegasi keduanya.",
                            "Identifikasi mana anteseden P dan mana konsekuen Q, lalu mulai dari negasi Q.",
                            "Cek jebakan: konvers (Q -> P) dan invers (~P -> ~Q) TIDAK ekuivalen dengan P -> Q."
                        ),
                        examTag = "SH Debrecen CS · Discrete Logic"
                    )
                } else {
                    // Truth Table rows for n boolean variables: 2^n
                    val n = rng.nextInt(3, 8)
                    val rows = 1 shl n
                    return PracticeProblem(
                        id = "log1_tt_$n",
                        nodeId = nodeId,
                        topicLabel = "Logika · Lv 1 Tabel Kebenaran",
                        question = "Sebuah proposisi logika memuat $n variabel boolean independen (P1, P2, ..., P$n). Berapa jumlah baris kombinasi pada tabel kebenarannya?",
                        expectedNumericAnswer = rows.toDouble(),
                        solutionSteps = listOf(
                            "Setiap variabel boolean memiliki 2 kemungkinan nilai (True atau False).",
                            "Dengan $n variabel independen, total baris kombinasi = 2^$n = $rows."
                        ),
                        oralEnglishHint = "Since each boolean variable has two states, $n independent variables produce 2^$n truth-table rows.",
                        examTag = "SH Debrecen CS · MIT 6.042J",
                        trapDiagnostics = listOf(
                            (2 * n).toDouble() to "Jumlah baris tabel kebenaran adalah 2^$n (eksponensial), BUKAN 2 * $n!"
                        )
                    )
                }
            }
            2 -> {
                if (rng.nextInt(2) == 0) {
                    return PracticeProblem(
                        id = "log2_quant_${rng.nextInt(10000)}",
                        nodeId = nodeId,
                        topicLabel = "Logika · Lv 2 Negasi Kuantor",
                        question = "Negasi dari pernyataan berkuantor 'Untuk semua x bilangan real, f(x) > 0' adalah...",
                        expectedNumericAnswer = null,
                        acceptedTextAnswers = listOf("ada x sehingga f(x) <= 0", "terdapat x sehingga f(x) <= 0", "exists x such that f(x) <= 0"),
                        solutionSteps = listOf("Negasi kuantor universal (untuk semua) menjadi kuantor eksistensial (terdapat) dengan predikat dinegasikan (f(x) <= 0)."),
                        oralEnglishHint = "To negate a universal statement 'for all x, f(x) > 0', switch to 'there exists x' and negate the inequality to f(x) <= 0.",
                        hints = listOf(
                            "Konsep Kuantor: Negasi dari 'Untuk semua' berubah menjadi 'Terdapat / Ada minimal satu'.",
                            "Selain mengganti kuantor, pertidaksamaan predikat juga wajib dinegasikan.",
                            "Cek jebakan: lawan dari '>' bukan '<', melainkan '<=' (tanda sama dengan wajib masuk)."
                        ),
                        examTag = "SH Debrecen CS · MIT 6.042J"
                    )
                } else {
                    // Power set cardinality |P(S)| = 2^n (or proper subsets = 2^n - 1)
                    val n = rng.nextInt(3, 7)
                    val proper = (1 shl n) - 1
                    return PracticeProblem(
                        id = "log2_pset_$n",
                        nodeId = nodeId,
                        topicLabel = "Logika · Lv 2 Himpunan Kuasa (Power Set)",
                        question = "Himpunan sensor S memiliki $n elemen berbeda. Berapa banyak himpunan bagian SEJATI (proper subsets, tidak termasuk S sendiri) dari S?",
                        expectedNumericAnswer = proper.toDouble(),
                        solutionSteps = listOf(
                            "Total seluruh himpunan bagian (termasuk himpunan kosong dan S sendiri) adalah 2^$n = ${1 shl n}.",
                            "Himpunan bagian sejati tidak menyertakan S sendiri, jadi kurangi 1: ${1 shl n} - 1 = $proper."
                        ),
                        oralEnglishHint = "A set of $n elements has 2^$n total subsets; subtracting the set itself leaves 2^$n - 1 proper subsets.",
                        examTag = "MIT 6.042J · SH Debrecen CS",
                        trapDiagnostics = listOf(
                            (1 shl n).toDouble() to "Nilai ${1 shl n} adalah TOTAL semua subset! Himpunan bagian sejati (proper subset) harus dikurangi 1 (himpunan S sendiri)."
                        )
                    )
                }
            }
            3 -> {
                if (rng.nextInt(2) == 1) {
                    return PracticeProblem(
                        id = "log3_demorgan_${rng.nextInt(10000)}",
                        nodeId = nodeId,
                        topicLabel = "Logika · Lv 3 Tricky (Hukum De Morgan)",
                        question = "Menurut Hukum De Morgan, negasi dari 'Sensor aktif DAN baterai penuh' (~(P and Q)) adalah...",
                        expectedNumericAnswer = null,
                        acceptedTextAnswers = listOf("sensor tidak aktif atau baterai tidak penuh", "~p atau ~q", "~p or ~q", "not p or not q"),
                        solutionSteps = listOf("Hukum De Morgan: ~(P dan Q) ekuivalen dengan (~P ATAU ~Q). Jebakan umum adalah tetap memakai kata DAN."),
                        oralEnglishHint = "By De Morgan's Law, the negation of 'P and Q' flips the conjunction into a disjunction: 'not P or not Q'.",
                        hints = listOf(
                            "Konsep De Morgan: Negasi menembus tanda kurung dan membalik operator logika di dalamnya.",
                            "Operator konjungsi ('DAN') berubah menjadi disjungsi ('ATAU'), dan kedua proposisi dinegasikan.",
                            "Cek jebakan: pastikan tidak lagi memakai kata penghubung 'DAN' pada jawabanmu."
                        ),
                        examTag = "SH Debrecen CS · Discrete Logic"
                    )
                } else if (rng.nextInt(2) == 0) {
                    // Modular Arithmetic / Discrete CS (MIT 6.042J staple): remainder of a^k mod m
                    val m = listOf(5, 7, 9)[rng.nextInt(3)]
                    val base = m + rng.nextInt(2, 4) // base === r (mod m)
                    val r = base - m
                    val remSq = (r * r) % m
                    return PracticeProblem(
                        id = "log3_mod_${base}_$m",
                        nodeId = nodeId,
                        topicLabel = "Logika · Lv 3 Tricky (Aritmetika Modulo)",
                        question = "Berapakah sisa pembagian (${base}^2 + $base) oleh $m? (Gunakan sifat kongruensi modulo)",
                        expectedNumericAnswer = ((remSq + r) % m).toDouble(),
                        solutionSteps = listOf(
                            "Reduksi basis terlebih dahulu: $base === $r (mod $m).",
                            "Substitusi residu: ${base}^2 + $base === ${r}^2 + $r = ${r * r + r} (mod $m).",
                            "Bagi ${r * r + r} dengan $m -> sisa = ${(remSq + r) % m}."
                        ),
                        oralEnglishHint = "Reduce $base modulo $m to $r first, then evaluate ($r^2 + $r) mod $m.",
                        examTag = "MIT 6.042J · SH Debrecen CS"
                    )
                } else {
                    // TU Delft CSE CST Algorithmic Thinking: Pseudocode Loop & Conditional State Tracing
                    val n = rng.nextInt(5, 9)
                    val addEven = rng.nextInt(2, 5)
                    val subOdd = rng.nextInt(1, 3)
                    var acc = 0
                    for (i in 1..n) {
                        acc = if (i % 2 == 0) acc + addEven else acc - subOdd
                    }
                    return PracticeProblem(
                        id = "log3_algo_loop_${n}_${addEven}_$subOdd",
                        nodeId = nodeId,
                        topicLabel = "Algoritma CST · Lv 3 Trace Pseudocode",
                        question = "Diberikan pseudocode: acc = 0; for i = 1 to $n: if (i genap) acc = acc + $addEven else acc = acc - $subOdd. Berapa nilai akhir acc?",
                        expectedNumericAnswer = acc.toDouble(),
                        solutionSteps = listOf(
                            "Hitung jumlah bilangan genap dan ganjil dari 1 sampai $n: genap = ${n / 2}, ganjil = ${(n + 1) / 2}.",
                            "Setiap iterasi genap menambah $addEven, setiap ganjil mengurangi $subOdd.",
                            "Nilai akhir acc = (${n / 2})*($addEven) - (${(n + 1) / 2})*($subOdd) = $acc."
                        ),
                        oralEnglishHint = "Count how many integers from 1 to $n are even versus odd, then compute even_count * $addEven minus odd_count * $subOdd.",
                        examTag = "TU Delft CSE CST · SH Debrecen CS · MIT"
                    )
                }
            }
            else -> {
                if (rng.nextInt(2) == 1) {
                    return PracticeProblem(
                        id = "log4_suff_${rng.nextInt(10000)}",
                        nodeId = nodeId,
                        topicLabel = "Logika · Lv 4 Master (Syarat Cukup vs Perlu)",
                        question = "Jika implikasi P -> Q bernilai benar, apakah P disebut syarat CUKUP atau syarat PERLU bagi Q?",
                        expectedNumericAnswer = null,
                        acceptedTextAnswers = listOf("cukup", "syarat cukup", "sufficient", "sufficient condition"),
                        solutionSteps = listOf("Dalam P -> Q, P adalah syarat CUKUP (sufficient) bagi Q, sedangkan Q adalah syarat PERLU (necessary) bagi P."),
                        oralEnglishHint = "In a true implication P implies Q, P is a sufficient condition for Q, while Q is a necessary condition for P.",
                        hints = listOf(
                            "Konsep Implikasi: Jika P -> Q benar, terjadinya P sudah menjamin Q pasti terjadi.",
                            "Bedakan dua arah: syarat yang menjamin akibat disebut 'syarat cukup', sedangkan syarat yang wajib ada disebut 'syarat perlu'.",
                            "Cek ulang posisi P pada panah P -> Q (P berada di ruas kiri panah)."
                        ),
                        examTag = "MIT 6.042J · SH Debrecen CS"
                    )
                } else if (rng.nextInt(2) == 0) {
                    // Master Lv 4: Pigeonhole Principle (MIT 6.042J / Olympiad CS)
                    val colors = rng.nextInt(3, 8)
                    val targetSame = rng.nextInt(2, 4)
                    val minDraws = colors * (targetSame - 1) + 1
                    return PracticeProblem(
                        id = "log4_php_${colors}_$targetSame",
                        nodeId = nodeId,
                        topicLabel = "Logika · Lv 4 Master (Prinsip Sarang Merpati)",
                        question = "Sebuah kotak berisi banyak kabel sensor dalam $colors warna berbeda. Berapa jumlah MINIMUM kabel yang harus diambil secara acak (tanpa melihat) untuk MENJAMIN terambil minimal $targetSame kabel berwarna sama?",
                        expectedNumericAnswer = minDraws.toDouble(),
                        solutionSteps = listOf(
                            "Prinsip Sarang Merpati (Pigeonhole Principle): cari skenario terburuk sebelum syarat terpenuhi.",
                            "Skenario terburuk: kita mengambil tepat ${targetSame - 1} kabel dari tiap $colors warna = ${colors * (targetSame - 1)} kabel.",
                            "Tambahkan 1 kabel lagi untuk menjamin pasti ada warna dengan $targetSame kabel: ${colors * (targetSame - 1)} + 1 = $minDraws."
                        ),
                        oralEnglishHint = "In the worst case, draw ${targetSame - 1} cables of each of the $colors colors, then add one more cable to guarantee $targetSame matching colors.",
                        examTag = "MIT 6.042J · ETH · SH Debrecen CS",
                        trapDiagnostics = listOf(
                            (colors * (targetSame - 1)).toDouble() to "Nilai ${colors * (targetSame - 1)} masih skenario terburuk! Tambahkan +1 agar kondisi PASTI terjamin."
                        )
                    )
                } else {
                    // Master Lv 4: TU Delft CSE CST Recursion Tracing f(n) = 2*f(n-1) + c
                    val baseVal = rng.nextInt(1, 4)
                    val c = rng.nextInt(1, 4)
                    val n = rng.nextInt(4, 6)
                    var cur = baseVal
                    val trace = mutableListOf("f(1) = $baseVal")
                    for (k in 2..n) {
                        cur = 2 * cur + c
                        trace.add("f($k) = 2*${(cur - c) / 2} + $c = $cur")
                    }
                    return PracticeProblem(
                        id = "log4_rec_${baseVal}_${c}_$n",
                        nodeId = nodeId,
                        topicLabel = "Algoritma CST · Lv 4 Trace Rekursi",
                        question = "Fungsi rekursif didefinisikan: f(1) = $baseVal dan f(n) = 2*f(n - 1) + $c untuk n >= 2. Hitung nilai f($n).",
                        expectedNumericAnswer = cur.toDouble(),
                        solutionSteps = trace,
                        oralEnglishHint = "Unroll the recursion bottom-up from the base case f(1) = $baseVal up to f($n).",
                        examTag = "TU Delft CSE CST · MIT 6.006 · SH Debrecen CS"
                    )
                }
            }
        }
    }

    private fun generateJapaneseMext(rng: Random, nodeId: String, level: Int): PracticeProblem {
        data class JpItem(
            val id: String,
            val sub: String,
            val q: String,
            val ans: List<String>,
            val steps: List<String>,
            val hints: List<String>
        )
        val pool = when (level) {
            1 -> listOf(
                JpItem("jp1_part_wo", "Partikel Objek", "Lengkapi partikel Bahasa Jepang (romaji): Watashi wa robotto [___] tsukurimasu. (Saya membuat robot.)", listOf("wo", "o"), listOf("Langkah 1: Identifikasi predikat 'tsukurimasu' (membuat) yang membutuhkan objek langsung.", "Langkah 2: Partikel penanda objek langsung adalah 'wo' (dibaca 'o')."), listOf("Hint 1 (Prinsip): Kata kerja transitif (membuat/membaca/makan) selalu memakai partikel objek langsung.", "Hint 2 (Langkah): Jangan pakai 'wa' (topik) atau 'de' (lokasi aksi).", "Hint 3 (Validasi): Tulis romaji partikel objek langsung ('wo' atau 'o').")),
                JpItem("jp1_part_de", "Partikel Lokasi Aksi", "Lengkapi partikel Bahasa Jepang (romaji): Kenkyuushitsu [___] benkyoushimasu. (Belajar di laboratorium.)", listOf("de"), listOf("Langkah 1: 'benkyoushimasu' (belajar) adalah kata kerja aksi aktif.", "Langkah 2: Lokasi tempat berlangsungnya aksi menggunakan partikel 'de' (bukan 'ni')."), listOf("Hint 1 (Prinsip): Bedakan lokasi keberadaan diam ('ni') dengan lokasi aksi aktif ('de').", "Hint 2 (Langkah): 'Belajar' adalah aksi aktif di laboratorium.", "Hint 3 (Validasi): Partikel yang tepat adalah 2 huruf romaji ('de').")),
                JpItem("jp1_part_ni", "Partikel Tujuan", "Lengkapi partikel Bahasa Jepang (romaji): Rainen Nihon [___] ikimasu. (Tahun depan pergi ke Jepang.)", listOf("ni", "e", "he"), listOf("Langkah 1: 'ikimasu' (pergi) adalah kata kerja perpindahan arah/tujuan.", "Langkah 2: Penanda tujuan perpindahan adalah partikel 'ni' (atau 'e')."), listOf("Hint 1 (Prinsip): Kata kerja gerak (ikimasu/kimasu/kaerimasu) memakai penanda tujuan.", "Hint 2 (Langkah): Jangan pakai 'de' atau 'wo'.", "Hint 3 (Validasi): Tulis 'ni' atau 'e'.")),
                JpItem("jp1_part_no", "Partikel Kepemilikan", "Lengkapi partikel Bahasa Jepang (romaji): Kore wa watashi [___] ronbun desu. (Ini adalah paper saya.)", listOf("no"), listOf("Langkah 1: Menghubungkan dua kata benda (watashi + ronbun = milik saya).", "Langkah 2: Partikel penghubung kepemilikan kata benda adalah 'no'."), listOf("Hint 1 (Prinsip): Pola [Kata Benda 1] + [partikel] + [Kata Benda 2] untuk kepemilikan.", "Hint 2 (Langkah): Mirip apostrof 's / of dalam bahasa Inggris.", "Hint 3 (Validasi): Tulis 'no'."))
            )
            2 -> listOf(
                JpItem("jp2_past", "Konjugasi Lampau", "Ubah kata kerja sopan 'benkyoushimasu' (belajar) menjadi bentuk lampau positif (romaji):", listOf("benkyoushimashita", "benkyoshimashita"), listOf("Langkah 1: Bentuk kamus sopan berakhiran '-masu'.", "Langkah 2: Bentuk lampau positif mengubah '-masu' menjadi '-mashita' -> 'benkyoushimashita'."), listOf("Hint 1 (Prinsip): Konjugasi sopan lampau selalu mengganti akhiran '-masu'.", "Hint 2 (Langkah): -masu -> -mashita (lampau positif), bukan -masen (negatif).", "Hint 3 (Validasi): Gabungkan stem 'benkyoushi' + 'mashita'.")),
                JpItem("jp2_kara", "Partikel Mulai-Sampai", "Lengkapi partikel 'dari' (romaji): Kuji [___] juuniji made benkyoushimasu. (Belajar dari jam 9 sampai 12.)", listOf("kara"), listOf("Langkah 1: 'made' berarti 'sampai'.", "Langkah 2: Pasangan baku 'dari ... sampai ...' dalam bahasa Jepang adalah 'kara ... made'."), listOf("Hint 1 (Prinsip): Ingat pasangan batas waktu/tempat: [awal] ___ [akhir] made.", "Hint 2 (Langkah): Kata 4 huruf romaji yang juga berarti 'karena'.", "Hint 3 (Validasi): Tulis 'kara'.")),
                JpItem("jp2_ga", "Partikel Kemampuan", "Lengkapi partikel (romaji): Watashi wa Nihongo [___] wakarimasu. (Saya mengerti bahasa Jepang.)", listOf("ga"), listOf("Langkah 1: 'wakarimasu' (mengerti) dan 'dekimasu' (bisa) tidak memakai partikel 'wo'.", "Langkah 2: Objek kemampuan/pemahaman selalu memakai partikel 'ga'."), listOf("Hint 1 (Prinsip): Jebakan klasik MEXT: 'wakarimasu' bukan kata kerja transitif biasa.", "Hint 2 (Langkah): Jangan pakai 'wo'; gunakan partikel subjek/potensi.", "Hint 3 (Validasi): Tulis 'ga'."))
            )
            else -> listOf(
                JpItem("jp3_te_kudasai", "Pola Permintaan", "Ubah 'kaku' (menulis) menjadi bentuk sambung -te (romaji) untuk 'tolong tulis' ([___] kudasai):", listOf("kaite"), listOf("Langkah 1: 'kaku' adalah kata kerja golongan 1 berakhiran '-ku'.", "Langkah 2: Aturan bentuk -te untuk akhiran '-ku' -> '-ite', jadi 'kaku' -> 'kaite'."), listOf("Hint 1 (Prinsip): Aturan -te golongan 1: ku -> ite, gu -> ide, u/tsu/ru -> tte.", "Hint 2 (Langkah): Hapus 'ku' dari 'kaku', lalu tambahkan 'ite'.", "Hint 3 (Validasi): Tulis 'kaite'.")),
                JpItem("jp3_tai", "Pola Keinginan", "Ubah 'tsukuru' (membuat) menjadi 'ingin membuat' bentuk dasar (romaji, akhiran -tai):", listOf("tsukuritai"), listOf("Langkah 1: Ambil stem -masu dari 'tsukurimasu' -> 'tsukuri'.", "Langkah 2: Tambahkan '-tai' untuk menyatakan keinginan -> 'tsukuritai'."), listOf("Hint 1 (Prinsip): Pola keinginan adalah [stem -masu] + tai.", "Hint 2 (Langkah): 'tsukuru' (golongan 1) -> 'tsukurimasu' -> stem 'tsukuri'.", "Hint 3 (Validasi): Gabungkan menjadi 'tsukuritai'.")),
                JpItem("jp3_nakereba", "Pola Kewajiban", "Apa arti pola tata bahasa N4 '~nakereba narimasen' (tulis 1 kata Indonesia: harus / boleh / tidak boleh)?", listOf("harus", "wajib"), listOf("Langkah 1: '~nakereba' = jika tidak ..., 'narimasen' = tidak jadi/tidak boleh.", "Langkah 2: Secara harfiah 'jika tidak dilakukan maka tidak sah' = HARUS / WAJIB."), listOf("Hint 1 (Prinsip): Negasi ganda ('jika tidak ... maka tidak baik').", "Hint 2 (Langkah): Dipakai untuk kewajiban di aturan ujian MEXT.", "Hint 3 (Validasi): Jawab 'harus' atau 'wajib'."))
            )
        }
        val pick = pool[rng.nextInt(pool.size)]
        return PracticeProblem(
            id = pick.id,
            nodeId = nodeId,
            topicLabel = "Jepang MEXT · Lv $level ${pick.sub}",
            question = pick.q,
            expectedNumericAnswer = null,
            acceptedTextAnswers = pick.ans,
            solutionSteps = pick.steps,
            oralEnglishHint = "Explain the Japanese particle or conjugation rule clearly.",
            hints = pick.hints,
            examTag = "MEXT Gakubu / KOSEN · JLPT N5-N4"
        )
    }

    private fun generatePhysics(rng: Random, nodeId: String, level: Int): PracticeProblem {
        return when (level) {
            1 -> {
                when (rng.nextInt(3)) {
                    0 -> {
                        val v0 = rng.nextInt(2, 10)
                        val a = rng.nextInt(2, 6)
                        val t = rng.nextInt(2, 7)
                        val v = v0 + a * t
                        PracticeProblem(
                            id = "phys1_vel_${v0}_${a}_$t",
                            nodeId = nodeId,
                            topicLabel = "Fisika · Lv 1 Kinematika Dasar",
                            question = "Sebuah rover melaju dari kecepatan awal v0 = $v0 m/s dengan percepatan konstan a = $a m/s^2 selama $t detik. Berapa kecepatan akhirnya (m/s)?",
                            expectedNumericAnswer = v.toDouble(),
                            solutionSteps = listOf(
                                "Gunakan rumus GLBB: v = v0 + a * t.",
                                "v = $v0 + ($a * $t) = $v m/s."
                            ),
                            oralEnglishHint = "Under constant acceleration, final velocity equals initial velocity plus acceleration times time."
                        )
                    }
                    1 -> {
                        val m = rng.nextInt(2, 8)
                        val v = rng.nextInt(4, 10)
                        val ke = 0.5 * m * v * v
                        PracticeProblem(
                            id = "phys1_ke_${m}_$v",
                            nodeId = nodeId,
                            topicLabel = "Fisika · Lv 1 Energi Kinetik",
                            question = "Sebuah drone bermassa $m kg bergerak dengan kecepatan $v m/s. Berapa energi kinetiknya (dalam Joule)?",
                            expectedNumericAnswer = ke,
                            solutionSteps = listOf(
                                "Rumus energi kinetik: Ek = 1/2 * m * v^2.",
                                "Ek = 0.5 * $m * ${v * v} = $ke J."
                            ),
                            oralEnglishHint = "Kinetic energy equals one-half mass times velocity squared."
                        )
                    }
                    else -> {
                        // Wave speed v = f * lambda (ultrasonic sensor / LiDAR physics)
                        val f = listOf(20, 40, 50, 80)[rng.nextInt(4)]
                        val lambda = listOf(2, 4, 5, 8)[rng.nextInt(4)]
                        val vWave = f * lambda
                        PracticeProblem(
                            id = "phys1_wave_${f}_$lambda",
                            nodeId = nodeId,
                            topicLabel = "Fisika · Lv 1 Gelombang & Sensor",
                            question = "Sebuah gelombang akustik memiliki frekuensi f = $f Hz dan panjang gelombang λ = $lambda meter. Hitung cepat rambat gelombangnya (m/s).",
                            expectedNumericAnswer = vWave.toDouble(),
                            solutionSteps = listOf(
                                "Gunakan hubungan cepat rambat gelombang: v = f * λ.",
                                "v = $f * $lambda = $vWave m/s."
                            ),
                            oralEnglishHint = "Wave propagation speed equals frequency times wavelength: v = f * lambda.",
                            examTag = "MEXT Physics · Sensor Acoustics"
                        )
                    }
                }
            }
            2 -> {
                when (rng.nextInt(3)) {
                    0 -> {
                        val m = rng.nextInt(2, 9)
                        val fDrive = rng.nextInt(20, 45)
                        val fFriction = rng.nextInt(4, 14)
                        val netF = fDrive - fFriction
                        val accel = netF.toDouble() / m.toDouble()
                        PracticeProblem(
                            id = "phys2_newt_${m}_${fDrive}_$fFriction",
                            nodeId = nodeId,
                            topicLabel = "Fisika · Lv 2 Hukum Newton II",
                            question = "Motor mendorong rover bermassa $m kg dengan gaya $fDrive N melawan gaya gesek $fFriction N. Hitung percepatan rover (m/s^2).",
                            expectedNumericAnswer = accel,
                            solutionSteps = listOf(
                                "Hitung gaya resultan: F_net = F_dorong - F_gesek = $fDrive - $fFriction = $netF N.",
                                "Terapkan Hukum Newton II: a = F_net / m = $netF / $m = ${"%.2f".format(accel)} m/s^2."
                            ),
                            oralEnglishHint = "Subtract friction from the driving force to find net force, then divide by mass.",
                            examTag = "MEXT Physics · GKS-U Engineering",
                            trapDiagnostics = listOf(
                                (fDrive.toDouble() / m.toDouble()) to "Kamu lupa mengurangi gaya gesek $fFriction N sebelum membagi dengan massa!"
                            )
                        )
                    }
                    1 -> {
                        val kp = rng.nextInt(2, 7)
                        val setpoint = rng.nextInt(15, 35)
                        val measured = rng.nextInt(5, setpoint - 2)
                        val err = setpoint - measured
                        val u = kp * err
                        PracticeProblem(
                            id = "phys2_pid_${kp}_${setpoint}_$measured",
                            nodeId = nodeId,
                            topicLabel = "Kontrol · Lv 2 Aksi Proporsional (PID)",
                            question = "Kontroler PID dengan gain Kp = $kp menjaga sudut drone di setpoint $setpoint derajat, sedangkan sensor IMU membaca $measured derajat. Berapakah sinyal kontrol proporsional u_P?",
                            expectedNumericAnswer = u.toDouble(),
                            solutionSteps = listOf(
                                "Hitung error sudut: e(t) = setpoint - measured = $setpoint - $measured = $err.",
                                "u_P = Kp * e(t) = $kp * $err = $u."
                            ),
                            oralEnglishHint = "Multiply the tracking error (setpoint minus measurement) by the proportional gain Kp.",
                            examTag = "Robotics Control · GKS-U UNIST"
                        )
                    }
                    else -> {
                        // Ohm's Law & Electrical Power P = V^2 / R (MEXT Physics / EE foundation)
                        val r = listOf(4, 6, 8, 12)[rng.nextInt(4)]
                        val iAmp = rng.nextInt(2, 5)
                        val vVolt = iAmp * r
                        val power = vVolt * iAmp
                        PracticeProblem(
                            id = "phys2_pwr_${vVolt}_$r",
                            nodeId = nodeId,
                            topicLabel = "Fisika Listrik · Lv 2 Daya & Hukum Ohm",
                            question = "Sebuah aktuator dengan hambatan R = $r Ohm dihubungkan ke sumber tegangan V = $vVolt Volt. Berapa daya listrik yang diserap (Watt)?",
                            expectedNumericAnswer = power.toDouble(),
                            solutionSteps = listOf(
                                "Arus listrik I = V / R = $vVolt / $r = $iAmp Ampere.",
                                "Daya listrik P = V * I = V^2 / R = $vVolt * $iAmp = $power Watt."
                            ),
                            oralEnglishHint = "Compute current I = V/R, then multiply by voltage using P = V*I (or directly V^2/R).",
                            examTag = "MEXT Physics · EE Robotics",
                            trapDiagnostics = listOf(
                                iAmp.toDouble() to "Nilai $iAmp adalah arus listrik I (Ampere), bukan daya P! Kalikan lagi dengan tegangan V = $vVolt."
                            )
                        )
                    }
                }
            }
            3 -> {
                when (rng.nextInt(4)) {
                    0 -> {
                        // Tricky: km/h -> m/s unit conversion trap!
                        val v0ms = listOf(5, 10, 15)[rng.nextInt(3)]
                        val deltaMs = listOf(10, 15, 20)[rng.nextInt(3)]
                        val v1ms = v0ms + deltaMs
                        val v0Kmh = (v0ms * 3.6).toInt()
                        val v1Kmh = (v1ms * 3.6).toInt()
                        val t = 5
                        val ans = deltaMs.toDouble() / t.toDouble()
                        val noConvTrap = (v1Kmh - v0Kmh).toDouble() / t.toDouble()
                        PracticeProblem(
                            id = "phys3_unit_${v0Kmh}_$v1Kmh",
                            nodeId = nodeId,
                            topicLabel = "Fisika · Lv 3 Tricky (Konversi Satuan SI)",
                            question = "Mobil otonom mempercepat dari $v0Kmh km/jam menjadi $v1Kmh km/jam dalam $t detik. Hitung percepatannya dalam m/s^2.",
                            expectedNumericAnswer = ans,
                            solutionSteps = listOf(
                                "Konversi kecepatan ke satuan SI (m/s) dengan membagi 3.6: v0 = $v0ms m/s, v1 = $v1ms m/s.",
                                "a = ($v1ms - $v0ms) / $t = $ans m/s^2."
                            ),
                            oralEnglishHint = "Convert both velocities from km/h to m/s by dividing by 3.6 before dividing the change in velocity by time.",
                            examTag = "MEXT Physics · GKS-U POSTECH",
                            trapDiagnostics = listOf(
                                noConvTrap to "Terjebak konversi satuan! Kamu membagi selisih km/jam langsung dengan detik tanpa mengubah km/jam -> m/s (bagi 3.6)."
                            )
                        )
                    }
                    1 -> {
                        // Tricky: Parallel resistors (1/R_eq = 1/R1 + 1/R2)
                        val pairs = listOf(Triple(6, 3, 2), Triple(12, 4, 3), Triple(15, 10, 6), Triple(20, 5, 4))
                        val (r1, r2, req) = pairs[rng.nextInt(pairs.size)]
                        PracticeProblem(
                            id = "phys3_par_${r1}_$r2",
                            nodeId = nodeId,
                            topicLabel = "Fisika Listrik · Lv 3 Tricky (Resistor Paralel)",
                            question = "Dua resistor $r1 Ohm dan $r2 Ohm dirangkai PARALEL pada papan sensor. Berapa hambatan pengganti totalnya (Ohm)?",
                            expectedNumericAnswer = req.toDouble(),
                            solutionSteps = listOf(
                                "Untuk rangkaian paralel: 1/R_eq = 1/R1 + 1/R2, atau R_eq = (R1 * R2) / (R1 + R2).",
                                "R_eq = (${r1 * r2}) / (${r1 + r2}) = $req Ohm."
                            ),
                            oralEnglishHint = "For two parallel resistors, compute the product divided by the sum: (R1 * R2)/(R1 + R2).",
                            examTag = "MEXT Physics · EE Robotics",
                            trapDiagnostics = listOf(
                                (r1 + r2).toDouble() to "Jebakan rangkaian seri! Menjumlahkan $r1 + $r2 adalah rumus SERI; untuk PARALEL pakai (R1*R2)/(R1+R2)."
                            )
                        )
                    }
                    2 -> {
                        // Tricky: 2D Projectile Max Height with 30 deg launch angle (sin 30 = 0.5)
                        val v0 = listOf(20, 40, 60)[rng.nextInt(3)]
                        val vy = v0 / 2
                        val hMax = (vy * vy) / 20.0 // g = 10
                        val fullVTrap = (v0 * v0) / 20.0
                        PracticeProblem(
                            id = "phys3_proj_$v0",
                            nodeId = nodeId,
                            topicLabel = "Fisika · Lv 3 Tricky (Gerak Parabola 2D)",
                            question = "Sebuah proyektil diluncurkan dengan kelajuan awal v0 = $v0 m/s pada sudut elevasi 30 derajat (g = 10 m/s^2). Hitung tinggi maksimum yang dicapai (meter).",
                            expectedNumericAnswer = hMax,
                            solutionSteps = listOf(
                                "Ambil komponen vertikal kecepatan awal: v0y = v0 * sin(30°) = $v0 * 0.5 = $vy m/s.",
                                "Pada titik tertinggi vy = 0, sehingga H_max = v0y^2 / (2g).",
                                "H_max = ${vy * vy} / 20 = $hMax meter."
                            ),
                            oralEnglishHint = "Extract the vertical velocity component v0*sin(30 degrees) = $vy m/s first, then compute v0y^2 / (2g).",
                            examTag = "MIT 8.01 · MEXT Physics",
                            trapDiagnostics = listOf(
                                fullVTrap to "Kamu memakai v0 penuh ($v0 m/s) bukannya komponen vertikal v0*sin(30°) = $vy m/s!"
                            )
                        )
                    }
                    else -> {
                        // Tricky: Ideal Gas Isothermal Boyle's Law P1*V1 = P2*V2
                        val p1 = rng.nextInt(2, 6)
                        val v1 = rng.nextInt(3, 9) * 2
                        val v2 = v1 / 2
                        val p2 = p1 * 2
                        PracticeProblem(
                            id = "phys3_gas_${p1}_$v1",
                            nodeId = nodeId,
                            topicLabel = "Termodinamika · Lv 3 Tricky (Gas Ideal Isotermal)",
                            question = "Gas ideal pada suhu konstan (isotermal) ditekan dari volume V1 = $v1 liter (tekanan P1 = $p1 atm) menjadi V2 = $v2 liter. Berapa tekanan akhirnya (atm)?",
                            expectedNumericAnswer = p2.toDouble(),
                            solutionSteps = listOf(
                                "Pada proses isotermal (suhu tetap), berlaku Hukum Boyle: P1 * V1 = P2 * V2.",
                                "P2 = (P1 * V1) / V2 = ($p1 * $v1) / $v2 = $p2 atm."
                            ),
                            oralEnglishHint = "At constant temperature, apply Boyle's Law P1*V1 = P2*V2: halving the volume doubles the pressure.",
                            examTag = "MEXT Physics · MIT 8.01",
                            trapDiagnostics = listOf(
                                (p1 / 2.0) to "Tekanan berbanding TERBALIK dengan volume! Volume mengecil setengahnya membuat tekanan NAIK 2x lipat."
                            )
                        )
                    }
                }
            }
            else -> {
                when (rng.nextInt(8)) {
                    0 -> {
                        // Master Lv 4: Inelastic collision momentum conservation
                        val m1 = rng.nextInt(2, 6)
                        val vf = rng.nextInt(2, 6)
                        val mult = rng.nextInt(1, 4)
                        val m2Clean = m1 * mult
                        val v1Clean = vf * (1 + mult)
                        PracticeProblem(
                            id = "phys4_mom_${m1}_${m2Clean}_$v1Clean",
                            nodeId = nodeId,
                            topicLabel = "Fisika · Lv 4 Master (Kekekalan Momentum)",
                            question = "Rover bermassa $m1 kg melaju $v1Clean m/s lalu menumbuk dan menempel pada muatan diam bermassa $m2Clean kg (tumbukan tidak lenting sama sekali). Berapa kecepatan gabungan setelah tumbukan (m/s)?",
                            expectedNumericAnswer = vf.toDouble(),
                            solutionSteps = listOf(
                                "Momentum kekal (meski energi kinetik berkurang): m1*v1 + 0 = (m1 + m2) * v'.",
                                "($m1)($v1Clean) = (${m1 + m2Clean}) * v' -> v' = ${m1 * v1Clean} / ${m1 + m2Clean} = $vf m/s."
                            ),
                            oralEnglishHint = "Apply conservation of linear momentum for a completely inelastic collision: m1*v1 = (m1 + m2)*v_final.",
                            examTag = "MIT 8.01 · MEXT Physics"
                        )
                    }
                    1 -> {
                        // Master Lv 4: Conservation of mechanical energy h -> v
                        val vTarget = listOf(10, 20, 30)[rng.nextInt(3)]
                        val h = (vTarget * vTarget) / 20 // since g = 10 -> v^2 = 2*10*h = 20*h
                        PracticeProblem(
                            id = "phys4_eng_$h",
                            nodeId = nodeId,
                            topicLabel = "Fisika · Lv 4 Master (Kekekalan Energi)",
                            question = "Sebuah sensor jatuh bebas tanpa kecepatan awal dari ketinggian $h meter (g = 10 m/s^2, abaikan gesekan udara). Berapa kelajuannya tepat saat menyentuh tanah (m/s)?",
                            expectedNumericAnswer = vTarget.toDouble(),
                            solutionSteps = listOf(
                                "Energi potensial berubah menjadi energi kinetik: m*g*h = 1/2 * m * v^2 (massa m saling meniadakan).",
                                "v = sqrt(2 * g * h) = sqrt(2 * 10 * $h) = sqrt(${vTarget * vTarget}) = $vTarget m/s."
                            ),
                            oralEnglishHint = "By conservation of mechanical energy, mass cancels out and v = sqrt(2*g*h).",
                            examTag = "MIT 8.01 · MEXT Physics"
                        )
                    }
                    2 -> {
                        // Master Lv 4: SHM Period Scaling T = 2*pi*sqrt(m/k) -> mass multiplied by s^2 multiplies T by s!
                        val t0 = rng.nextInt(2, 6)
                        val s = listOf(2, 3)[rng.nextInt(2)]
                        val massFactor = s * s
                        val tNew = t0 * s
                        PracticeProblem(
                            id = "phys4_shm_${t0}_$massFactor",
                            nodeId = nodeId,
                            topicLabel = "Fisika · Lv 4 Master (Osilasi Harmonik SHM)",
                            question = "Sistem pegas-massa berosilasi dengan periode awal T0 = $t0 detik. Jika massa beban diperbesar menjadi ${massFactor}x semula (konstanta pegas k tetap), berapa periode barunya (detik)?",
                            expectedNumericAnswer = tNew.toDouble(),
                            solutionSteps = listOf(
                                "Periode gerak harmonik sederhana pegas: T = 2*pi*sqrt(m / k), sehingga T sebanding dengan sqrt(m).",
                                "Jika massa menjadi ${massFactor}m, faktor skala periode adalah sqrt($massFactor) = $s.",
                                "T_baru = $s * $t0 = $tNew detik."
                            ),
                            oralEnglishHint = "Because spring oscillation period scales as the square root of mass, multiplying mass by $massFactor scales period by sqrt($massFactor) = $s.",
                            examTag = "MIT 8.01 · MEXT Physics · GKS-U POSTECH",
                            trapDiagnostics = listOf(
                                (t0 * massFactor).toDouble() to "Periode sebanding dengan AKAR kuadrat massa (sqrt($massFactor) = $s), BUKAN linear terhadap massa!"
                            )
                        )
                    }
                    3 -> {
                        // Master Lv 4: Work-Energy with Friction stopping distance d = v^2 / (2*mu*g)
                        val v0 = listOf(10, 20)[rng.nextInt(2)]
                        val muChoice = listOf(0.25, 0.5)[rng.nextInt(2)]
                        val dist = (v0 * v0) / (2.0 * muChoice * 10.0)
                        PracticeProblem(
                            id = "phys4_fric_${v0}_${(muChoice * 100).toInt()}",
                            nodeId = nodeId,
                            topicLabel = "Fisika · Lv 4 Master (Usaha-Energi & Gesekan)",
                            question = "Rover melaju dengan kecepatan awal $v0 m/s lalu mesin dimatikan hingga berhenti karena gesekan lantai dengan koefisien μ = $muChoice (g = 10 m/s^2). Hitung jarak pengereman hingga berhenti (meter).",
                            expectedNumericAnswer = dist,
                            solutionSteps = listOf(
                                "Teorema Usaha-Energi: seluruh energi kinetik diserap usaha gesekan -> 1/2 m v^2 = μ m g d.",
                                "Massa m saling meniadakan: d = v^2 / (2 * μ * g).",
                                "d = ${v0 * v0} / (2 * $muChoice * 10) = $dist meter."
                            ),
                            oralEnglishHint = "Equate initial kinetic energy 1/2*m*v^2 to friction work mu*m*g*d; mass cancels leaving d = v^2/(2*mu*g).",
                            examTag = "MIT 8.01 · MEXT Physics · Robotics"
                        )
                    }
                    4 -> {
                        // MEXT Physics Official Past-Paper Staple: Doppler Effect (source approaching stationary observer)
                        // v_sound = 340 m/s; vs in {20, 40}; choose f0 multiple of (340 - vs) / 20 so f' is exact integer!
                        val vs = listOf(20, 40)[rng.nextInt(2)]
                        val denom = 340 - vs // 320 or 300
                        val k = rng.nextInt(2, 5)
                        val f0 = (denom / 20) * 20 * k / 2 // clean integer
                        val fObs = (f0.toDouble() * 340.0) / denom.toDouble()
                        PracticeProblem(
                            id = "phys4_doppler_${f0}_$vs",
                            nodeId = nodeId,
                            topicLabel = "Gelombang · Lv 4 MEXT (Efek Doppler)",
                            question = "Sirine robot memancarkan bunyi f0 = $f0 Hz sambil bergerak MENDEKATI pengamat diam dengan kelajuan vs = $vs m/s (cepat rambat bunyi di udara v = 340 m/s). Hitung frekuensi yang didengar pengamat (Hz).",
                            expectedNumericAnswer = fObs,
                            solutionSteps = listOf(
                                "Rumus Efek Doppler (sumber mendekati pengamat diam): f' = f0 * v / (v - vs).",
                                "Substitusi: f' = $f0 * 340 / (340 - $vs) = $f0 * 340 / $denom = $fObs Hz."
                            ),
                            oralEnglishHint = "When a sound source approaches a stationary observer, observed frequency increases: f' = f0 * v / (v - vs).",
                            examTag = "MEXT Physics Official Past Paper · GKS-U",
                            trapDiagnostics = listOf(
                                (f0.toDouble() * 340.0 / (340.0 + vs)) to "Sumber MENDEKATI pengamat -> penyebut dikurangi (v - vs) agar frekuensi terdengar lebih TINGGI, bukan (v + vs)!"
                            )
                        )
                    }
                    5 -> {
                        // MEXT Physics Official Past-Paper Staple: Capacitors in Series & Stored Energy
                        val c1 = listOf(6, 12)[rng.nextInt(2)]
                        val c2 = if (c1 == 6) 3 else 4 // C_eq = 2 or 3 uF
                        val cEq = (c1 * c2) / (c1 + c2)
                        val volt = rng.nextInt(4, 11) * 2 // even voltage for clean 0.5*C*V^2
                        val energyMicroJ = 0.5 * cEq * volt * volt
                        PracticeProblem(
                            id = "phys4_cap_${c1}_${c2}_$volt",
                            nodeId = nodeId,
                            topicLabel = "Elektromagnetisme · Lv 4 MEXT (Kapasitor Seri)",
                            question = "Dua kapasitor C1 = $c1 uF dan C2 = $c2 uF dirangkai SERI lalu dihubungkan ke tegangan V = $volt Volt. Hitung energi total yang tersimpan dalam rangkaian (dalam mikroJoule, uJ).",
                            expectedNumericAnswer = energyMicroJ,
                            solutionSteps = listOf(
                                "Kapasitor SERI memakai rumus kebalikan (berlawanan dengan resistor!): 1/C_eq = 1/$c1 + 1/$c2 -> C_eq = $cEq uF.",
                                "Energi tersimpan: E = 1/2 * C_eq * V^2 = 0.5 * $cEq * ${volt * volt} = $energyMicroJ uJ."
                            ),
                            oralEnglishHint = "Series capacitors combine reciprocally to $cEq microfarads; then apply E = 1/2 * C_eq * V^2.",
                            examTag = "MEXT Physics Official Past Paper · MIT 8.02",
                            trapDiagnostics = listOf(
                                (0.5 * (c1 + c2) * volt * volt) to "Kamu menjumlahkan C1 + C2 (itu rumus kapasitor PARALEL)! Kapasitor SERI memakai 1/C_eq = 1/C1 + 1/C2."
                            )
                        )
                    }
                    6 -> {
                        // MEXT Physics Official Past-Paper Staple: First Law of Thermodynamics dU = Q - W
                        val q = rng.nextInt(40, 120) * 5
                        val w = rng.nextInt(15, 55) * 5
                        val du = q - w
                        PracticeProblem(
                            id = "phys4_thermo_${q}_$w",
                            nodeId = nodeId,
                            topicLabel = "Termodinamika · Lv 4 MEXT (Hukum I Termo)",
                            question = "Suatu gas ideal menyerap kalor Q = $q J sambil memuai dan melakukan usaha keluar W = $w J terhadap lingkungan. Hitung perubahan energi dalam gas (Delta U, dalam Joule).",
                            expectedNumericAnswer = du.toDouble(),
                            solutionSteps = listOf(
                                "Hukum I Termodinamika: Delta U = Q - W (Q positif saat menyerap kalor, W positif saat gas memuai melakukan usaha).",
                                "Delta U = $q - $w = $du J."
                            ),
                            oralEnglishHint = "By the First Law of Thermodynamics, Delta U = Q - W: heat absorbed minus work done by the expanding gas.",
                            examTag = "MEXT Physics Official Past Paper",
                            trapDiagnostics = listOf(
                                (q + w).toDouble() to "Saat gas MEMUAI melakukan usaha keluar, energi dalam BERKURANG oleh W: Delta U = Q - W, bukan Q + W!"
                            )
                        )
                    }
                    else -> {
                        // MEXT Physics Official Past-Paper Staple: Modern Physics - Radioactive Half-Life / Photoelectric Effect
                        val halfLives = rng.nextInt(2, 5)
                        val tHalf = rng.nextInt(2, 7)
                        val totalTime = halfLives * tHalf
                        val remaining = rng.nextInt(3, 10)
                        val n0 = remaining * (1 shl halfLives)
                        PracticeProblem(
                            id = "phys4_nuc_${n0}_${tHalf}_$totalTime",
                            nodeId = nodeId,
                            topicLabel = "Fisika Modern · Lv 4 MEXT (Waktu Paruh)",
                            question = "Sampel radioaktif bermassa awal $n0 mg memiliki waktu paruh T = $tHalf jam. Berapa massa zat yang tersisa setelah $totalTime jam (mg)?",
                            expectedNumericAnswer = remaining.toDouble(),
                            solutionSteps = listOf(
                                "Hitung jumlah siklus waktu paruh: n = t / T = $totalTime / $tHalf = $halfLives kali peluruhan.",
                                "Massa tersisa: N = N0 * (1/2)^n = $n0 * (1/2)^$halfLives = $n0 / ${1 shl halfLives} = $remaining mg."
                            ),
                            oralEnglishHint = "Divide elapsed time $totalTime by half-life $tHalf to get $halfLives half-lives, then divide $n0 by 2^$halfLives.",
                            examTag = "MEXT Physics Official Past Paper · Atomic Physics",
                            trapDiagnostics = listOf(
                                (n0.toDouble() / (2 * halfLives)) to "Peluruhan bersifat eksponensial (dibagi 2^$halfLives = ${1 shl halfLives}), BUKAN linear (dibagi 2*$halfLives)!"
                            )
                        )
                    }
                }
            }
        }
    }

    private val ieltsSpeakingBank = listOf(
        IeltsSpeakingPrompt(
            id = "ielts_p1_1",
            part = "Part 1",
            topic = "Study & Technology",
            prompt = "What subject do you find most challenging right now, and how are you improving in it?",
            prepOutline = listOf(
                "Point: Sebutkan 1 subjek (mis. calculus / physics) dengan jujur.",
                "Reason: Jelaskan bagian spesifik yang menantang (kecepatan / pembuktian).",
                "Example: Ceritakan rutinitas latihan harianmu (Canvas + menjelaskan lisan).",
                "Link: Tutup dengan progres kecil yang mulai terasa."
            ),
            bridgePhrases = listOf(
                "To be honest, the most challenging subject for me right now is...",
                "What makes it tricky is that...",
                "To overcome this, I have started practicing..."
            )
        ),
        IeltsSpeakingPrompt(
            id = "ielts_p1_2",
            part = "Part 1",
            topic = "Daily Routine & Focus",
            prompt = "How do you stay focused when studying for a difficult exam?",
            prepOutline = listOf(
                "Point: Sebut metode fokusmu (blok Pomodoro 50 menit + blokir distraksi).",
                "Reason: Mengapa cara ini cocok untuk otakmu (tenang, tidak multitasking).",
                "Example: Ceritakan 1 sesi belajar pagi/malam yang efektif."
            ),
            bridgePhrases = listOf(
                "I rely heavily on structured focus blocks because...",
                "For instance, before starting a math session, I...",
                "As a result, my retention is noticeably higher."
            )
        ),
        IeltsSpeakingPrompt(
            id = "ielts_p2_1",
            part = "Part 2",
            topic = "Cue Card · Engineering Project",
            prompt = "Describe a technical project or problem you solved that made you proud. You should say: what the problem was, what steps you took, what obstacle appeared, and why it mattered to you.",
            prepOutline = listOf(
                "1. Context (15s): Nama proyek/masalah (mis. IMU filter atau sistem kontrol).",
                "2. Steps (30s): Langkah teknis berurutan ('First... Then...').",
                "3. Obstacle & Fix (30s): Bug/hambatan terbesar dan cara mengatasinya.",
                "4. Reflection (20s): Pelajaran yang membuatmu makin mantap ke teknik."
            ),
            bridgePhrases = listOf(
                "I would like to talk about a technical challenge I worked on...",
                "At the beginning, the main obstacle was...",
                "After testing several approaches, I realized that...",
                "Looking back, this experience mattered because..."
            )
        ),
        IeltsSpeakingPrompt(
            id = "ielts_p2_2",
            part = "Part 2",
            topic = "Cue Card · Skill You Are Building",
            prompt = "Describe a skill you are currently working hard to master. You should say: what the skill is, why you need it, how you practice it every week, and what progress you expect in six months.",
            prepOutline = listOf(
                "1. Skill: Menjelaskan konsep matematika/robotika secara terstruktur dalam bahasa Inggris.",
                "2. Why: Syarat wawancara beasiswa dan kuliah teknik internasional.",
                "3. Routine: Latihan soal + rekam suara 15 menit + menulis akademik.",
                "4. 6-month target: Lancar tanpa jeda panjang & IELTS naik."
            ),
            bridgePhrases = listOf(
                "A skill I am deliberately building right now is...",
                "It is essential for my academic goal because...",
                "Every week, I dedicate focused blocks to..."
            )
        ),
        IeltsSpeakingPrompt(
            id = "ielts_p3_1",
            part = "Part 3",
            topic = "Academic Discussion · Robotics & AI",
            prompt = "In your view, why do autonomous robots still struggle in unpredictable real-world environments compared to controlled factories?",
            prepOutline = listOf(
                "Point: Lingkungan nyata penuh noise sensor & kondisi tak terduga.",
                "Mechanism: Di pabrik, pencahayaan & posisi objek konstan; di luar berubah cepat.",
                "Example: Drone/rover perlu sensor fusion (kamera + IMU) & kontrol real-time.",
                "Nuance: Namun kemajuan algoritma persepsi perlahan memperkecil celah ini."
            ),
            bridgePhrases = listOf(
                "That is an interesting question. I think the core difference lies in...",
                "In a controlled factory, variables are predictable, whereas in the real world...",
                "For example, an autonomous drone must handle..."
            )
        ),
        IeltsSpeakingPrompt(
            id = "ielts_p3_2",
            part = "Part 3",
            topic = "Academic Discussion · Studying Abroad",
            prompt = "What qualities help international students succeed in rigorous science and engineering degrees?",
            prepOutline = listOf(
                "Point: Kombinasi fondasi matematika kuat & ketahanan belajar mandiri.",
                "Reason: Kuliah teknik menuntut pemahaman konsep, bukan hafalan rumus.",
                "Example: Kemampuan mendiskusikan masalah di lab dalam bahasa Inggris.",
                "Link: Konsistensi harian jauh lebih menentukan daripada bakat sesaat."
            ),
            bridgePhrases = listOf(
                "From my perspective, two qualities stand out...",
                "Firstly, strong mathematical fundamentals allow students to...",
                "Equally important is the ability to communicate technical ideas clearly..."
            )
        )
    )

    fun nextIeltsSpeakingPrompt(seenIds: Set<String>, seed: Long = System.nanoTime()): IeltsSpeakingPrompt {
        val unseen = ieltsSpeakingBank.filter { it.id !in seenIds }
        val pool = if (unseen.isNotEmpty()) unseen else ieltsSpeakingBank
        return pool[Random(seed).nextInt(pool.size)]
    }

    private val interviewBank = listOf(
        InterviewPrompt("int_1", "Core", "Tell me about yourself in 60 seconds without repeating your CV.", listOf("Fokus minat Perception & Autonomy", "Satu proyek nyata", "Kenapa siap kuliah S1")),
        InterviewPrompt("int_2", "Domain", "Why Perception and Autonomy Engineering instead of general IT?", listOf("Jembatan fisika/kontrol ke AI/CV", "Contoh masalah dunia nyata seperti robot/drone")),
        InterviewPrompt("int_3", "Trap", "Why Hungary / Korea / Turkiye instead of studying in Singapore or Indonesia?", listOf("Alasan kurikulum spesifik (mis. Image Processing Debrecen)", "Bukan pujian kosong")),
        InterviewPrompt("int_4", "Consistency", "Why this university specifically, and how does it match your study plan?", listOf("Sebut nama mata kuliah nyata dari kurikulum kampus")),
        InterviewPrompt("int_5", "Technical", "Explain what Sensor Fusion is and why an IMU alone drifts over time.", listOf("Bias gyroscope/accelerometer terintegrasi", "Kalman/Complementary filter menggabungkan sensor")),
        InterviewPrompt("int_6", "Technical", "Explain Computer Vision vs generic Machine Learning in robotics.", listOf("Camera calibration, feature extraction, homography, SLAM", "Real-time constraint")),
        InterviewPrompt("int_7", "Technical", "What does a PID controller do? Explain P, I, and D intuitively.", listOf("P = error sekarang, I = akumulasi error, D = redaman laju error")),
        InterviewPrompt("int_8", "Portfolio", "Walk me through the hardest bug you fixed in your robotics/CV code.", listOf("Masalah konkret, metode debugging, metrik perbaikan")),
        InterviewPrompt("int_9", "Future", "What is your 5 to 10 year plan after graduating S1?", listOf("S2/R&D di control/vision, kontribusi lab/industri di Indonesia")),
        InterviewPrompt("int_10", "Resilience", "How do you handle failing a technical exam or scholarship cycle?", listOf("Evaluasi gate objektif, iterasi terukur, tetap membangun expertise")),
        InterviewPrompt("int_11", "Debrecen Oral Math", "Define a logarithmic function, state its exact domain, and explain how it relates to exponential functions.", listOf("Invers fungsi eksponen y = a^x", "Domain ketat x > 0 dengan basis a > 0, a != 1", "Contoh log_2(8) = 3")),
        InterviewPrompt("int_12", "Debrecen Oral Math", "What is the discriminant of a quadratic equation, and what does D < 0 mean geometrically for its parabola?", listOf("D = b^2 - 4ac", "D < 0 berarti tidak ada akar real", "Parabola tidak memotong sumbu-x")),
        InterviewPrompt("int_13", "GKS POSTECH/UNIST", "Your study plan mentions robotics and perception. Pick one math or physics theorem you mastered recently and teach it to me in 45 seconds.", listOf("Sebut nama teorema + asumsi", "Jelaskan intuisi + 1 aplikasi nyata di robot/kontrol")),
        InterviewPrompt("int_14", "GKS Language Bridge", "How will you manage the 1-year Korean language program while keeping your Calculus and Physics sharp for fast-paced English STEM lectures?", listOf("Target TOPIK harian + blok review STEM mingguan", "Bukti disiplin jadwal terukur"))
    )

    fun nextVariedInterviewPrompt(seenIds: Set<String>, seed: Long = System.nanoTime()): InterviewPrompt {
        val unseen = interviewBank.filter { it.id !in seenIds }
        val pool = if (unseen.isNotEmpty()) unseen else interviewBank
        return pool[Random(seed).nextInt(pool.size)]
    }
}
