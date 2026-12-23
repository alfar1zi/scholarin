package com.lockin.app.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Parametric Problem Generator for all 16 Principal Engineering & Global Research Mastery blocks
 * (Waymo · NVIDIA Research · ASML · Anduril · CERN · MIT / ETH Zurich standard).
 *
 * Every problem includes:
 * - Mathematically exact parametric values & tolerances
 * - First-Principles opener (Archetype + Classic Engineering Trap + WHY)
 * - Numbered action steps (Langkah 1..N) with inline anti-mistake warnings & validation
 * - 3 surgical non-leaking hints + exact trapDiagnostics
 */
object ResearchEngineeringProblemGenerator {

    fun isFrontierNode(nodeId: String): Boolean = nodeId.startsWith("mastery_")

    fun generate(nodeId: String, level: Int, rng: Random): PracticeProblem {
        val lvl = level.coerceIn(1, 4)
        return when (nodeId) {
            "mastery_linalg_ode" -> genLinAlgOde(rng, nodeId, lvl)
            "mastery_multivar_vector_calc" -> genMultivarCalc(rng, nodeId, lvl)
            "mastery_prob_stochastic" -> genProbBayesian(rng, nodeId, lvl)
            "mastery_convex_opt" -> genConvexOpt(rng, nodeId, lvl)
            "mastery_classical_lagrangian" -> genLagrangianMechanics(rng, nodeId, lvl)
            "mastery_em_optics_asml" -> genEmOpticsAsml(rng, nodeId, lvl)
            "mastery_dsp_signals" -> genDspSignals(rng, nodeId, lvl)
            "mastery_embedded_cpp" -> genEmbeddedCpp(rng, nodeId, lvl)
            "mastery_control_kalman" -> genControlKalman(rng, nodeId, lvl)
            "mastery_cuda_parallel" -> genCudaGpu(rng, nodeId, lvl)
            "mastery_cv_opencv" -> genComputerVision(rng, nodeId, lvl)
            "mastery_ros2_autonomy" -> genRos2Slam(rng, nodeId, lvl)
            "mastery_deep_learning_3d" -> genDeepLearning3D(rng, nodeId, lvl)
            "mastery_rl_sim2real" -> genRlSim2Real(rng, nodeId, lvl)
            "mastery_sensor_fusion_edge" -> genSensorFusionEdge(rng, nodeId, lvl)
            "mastery_research_paper_craft" -> genResearchCraft(rng, nodeId, lvl)
            else -> genLinAlgOde(rng, nodeId, lvl)
        }
    }

    private fun round2(v: Double): Double = round(v * 100.0) / 100.0

    // 1. Linear Algebra, Eigenvalues, SVD & ODE (MIT 18.06 / 18.03)
    private fun genLinAlgOde(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                val l1 = rng.nextInt(2, 7)
                val l2 = rng.nextInt(-5, 6).let { if (it == 0) 3 else it }
                val trace = l1 + l2
                PracticeProblem(
                    id = "res_la1_tr_${l1}_$l2",
                    nodeId = nodeId,
                    topicLabel = "Riset 1 · Lv 1 Trace & Eigenvalue (MIT 18.06)",
                    question = "Matriks dinamika 2x2 memiliki eigenvalue lambda_1 = $l1 dan lambda_2 = $l2. Berapakah nilai Trace (jumlah diagonal utama) matriks tersebut?",
                    expectedNumericAnswer = trace.toDouble(),
                    firstPrincipleIntro = "Secara prinsip dasar aljabar linear (MIT 18.06), Trace matriks A adalah invarian terhadap perubahan basis (A = P D P^(-1)), sehingga Trace(A) SELALU sama dengan jumlah seluruh eigenvalue-nya, sedangkan det(A) sama dengan hasil kali seluruh eigenvalue.",
                    solutionSteps = listOf(
                        "Langkah 1: Terapkan Invarian Trace\nUntuk matriks persegi ukuran berapa pun, Trace(A) = lambda_1 + lambda_2.",
                        "Langkah 2: Jumlahkan Eigenvalue dengan Teliti\nTrace(A) = $l1 + ($l2) = $trace.",
                        "Langkah 3: Validasi Anti-Jebakan\nJangan tertukar dengan determinan! Determinan = $l1 * ($l2) = ${l1 * l2}, sedangkan Trace = $trace."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Trace matriks adalah invarian basis yang langsung terhubung ke jumlah eigenvalue.",
                        "Hint 2 (Langkah Pertama): Bedakan Trace (penjumlahan diagonal / eigenvalue) dari Determinan (perkalian eigenvalue).",
                        "Hint 3 (Validasi): Perhatikan tanda negatif pada eigenvalue kedua saat menjumlahkan."
                    ),
                    oralEnglishHint = "By basis invariance, the trace of a matrix equals the sum of its eigenvalues.",
                    examTag = "MIT 18.06 · ASML · Waymo",
                    trapDiagnostics = listOf((l1 * l2).toDouble() to "Kamu menghitung Determinan (hasil kali eigenvalue), bukan Trace (jumlah eigenvalue)!")
                )
            }
            2 -> {
                // First-order ODE decay x'(t) = -k*x(t): time constant tau = 1/k (8 clean values)
                val k = listOf(1, 2, 4, 5, 8, 10, 20, 25)[rng.nextInt(8)]
                val tau = 1.0 / k
                PracticeProblem(
                    id = "res_la2_ode_$k",
                    nodeId = nodeId,
                    topicLabel = "Riset 1 · Lv 2 Konstanta Waktu ODE (MIT 18.03)",
                    question = "Sistem termal/motor memenuhi ODE orde-1: dx/dt + ${k}x = 0. Berapa konstanta waktu (time constant tau, dalam detik) sistem tersebut?",
                    expectedNumericAnswer = tau,
                    firstPrincipleIntro = "Solusi ODE orde-1 dx/dt = -(1/tau)*x adalah x(t) = x_0 * e^(-t/tau). Konstanta waktu tau adalah waktu yang dibutuhkan respons untuk meluruh ke 1/e (~36.8%) nilai awalnya.",
                    solutionSteps = listOf(
                        "Langkah 1: Ubah ke Bentuk Standar ODE\nPindahkan suku: dx/dt = -${k}x = -(1/tau)x.",
                        "Langkah 2: Identifikasi 1/tau = $k\nMaka tau = 1 / $k = $tau detik.",
                        "Langkah 3: Validasi Fisis\nSemakin besar koefisien redaman k, semakin cepat sistem meluruh (tau makin kecil)."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Bentuk standar peluruhan orde-1 adalah x(t) = x_0 * e^(-t / tau).",
                        "Hint 2 (Langkah Pertama): Cocokkan koefisien di depan x dengan 1/tau.",
                        "Hint 3 (Validasi): tau = 1/k (satuan detik), bukan k itu sendiri."
                    ),
                    oralEnglishHint = "Match dx/dt = -k*x to the canonical form -(1/tau)*x, giving time constant tau = 1/k.",
                    examTag = "MIT 18.03 · ASML · Control",
                    trapDiagnostics = listOf(k.toDouble() to "Nilai $k adalah laju peluruhan (1/tau)! Konstanta waktu tau = 1/$k = $tau detik.")
                )
            }
            3 -> {
                // Condition number of a diagonal/SPD matrix kappa(A) = sigma_max / sigma_min (SVD stability)
                val sMin = listOf(2, 3, 4, 5)[rng.nextInt(4)]
                val mult = rng.nextInt(4, 12)
                val sMax = sMin * mult
                PracticeProblem(
                    id = "res_la3_svd_${sMax}_$sMin",
                    nodeId = nodeId,
                    topicLabel = "Riset 1 · Lv 3 SVD & Condition Number",
                    question = "Dekomposisi SVD matriks Jacobian kalibrasi kamera menghasilkan nilai singular sigma_1 = $sMax dan sigma_2 = $sMin. Berapa Condition Number kappa(A) matriks tersebut?",
                    expectedNumericAnswer = mult.toDouble(),
                    firstPrincipleIntro = "Di Computer Vision & Control (ASML/Waymo), Condition Number kappa(A) = sigma_max / sigma_min mengukur seberapa parah error sensor membesar saat menyelesaikan Ax = b. Nilai kappa besar artinya sistem ill-conditioned!",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Definisi Condition Number (Norm-2)\nkappa_2(A) = sigma_max / sigma_min.",
                        "Langkah 2: Substitusi Nilai Singular\nkappa_2(A) = $sMax / $sMin = $mult.",
                        "Langkah 3: Validasi Makna Engineering\nCondition number SELALU >= 1 (matriks ortogonal ideal punya kappa = 1)."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Condition number mengukur rasio peregangan maksimum terhadap peregangan minimum dari SVD.",
                        "Hint 2 (Langkah Pertama): Bagi nilai singular terbesar dengan nilai singular terkecil.",
                        "Hint 3 (Validasi): Hasil condition number tidak pernah lebih kecil dari 1."
                    ),
                    oralEnglishHint = "The 2-norm condition number equals the largest singular value divided by the smallest singular value.",
                    examTag = "MIT 18.06 · ASML Metrology · CV",
                    trapDiagnostics = listOf((sMin.toDouble() / sMax) to "Rasio terbalik! Condition number selalu >= 1, yaitu sigma_max / sigma_min.")
                )
            }
            else -> {
                // 2nd-order ODE natural frequency & critical damping c_crit = 2*sqrt(m*k)
                val m = listOf(1, 4, 9)[rng.nextInt(3)]
                val k = listOf(4, 9, 16, 25)[rng.nextInt(4)]
                val cCrit = 2.0 * sqrt((m * k).toDouble())
                PracticeProblem(
                    id = "res_la4_crit_${m}_$k",
                    nodeId = nodeId,
                    topicLabel = "Riset 1 · Lv 4 Master (Critical Damping ODE)",
                    question = "Meja presisi massa m = $m kg dengan pegas k = $k N/m memenuhi m*x'' + c*x' + k*x = 0. Tentukan koefisien redaman kritis c_crit agar sistem kembali tanpa overshoot (zeta = 1).",
                    expectedNumericAnswer = cCrit,
                    firstPrincipleIntro = "Di aktuator presisi ASML, redaman kritis (zeta = 1) adalah titik sweet-spot tercepat untuk berhenti TANPA berosilasi. Secara prinsip dasar ODE, ini terjadi tepat ketika diskriminan persamaan karakteristik m*r^2 + c*r + k = 0 bernilai D = 0.",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Persamaan Karakteristik ODE\nm*r^2 + c*r + k = 0 => ${m}r^2 + c*r + $k = 0.",
                        "Langkah 2: Terapkan Syarat Redaman Kritis (Akar Kembar, D = 0)\nc^2 - 4*m*k = 0 => c_crit = 2 * sqrt(m * k).",
                        "Langkah 3: Hitung Nilai Eksak\nc_crit = 2 * sqrt($m * $k) = 2 * ${sqrt((m * k).toDouble()).toInt()} = ${cCrit.toInt()} N*s/m.",
                        "Langkah 4: Validasi\nCek zeta = c / (2*sqrt(m*k)) = ${cCrit.toInt()} / ${cCrit.toInt()} = 1 (tepat critical damping!)."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Redaman kritis terjadi tepat saat persamaan karakteristik kuadrat ODE punya akar kembar (Diskriminan = 0).",
                        "Hint 2 (Langkah Pertama): Tulis c^2 - 4*m*k = 0 lalu isolasi c.",
                        "Hint 3 (Validasi): Jangan lupa faktor 2 di depan sqrt(m * k)!"
                    ),
                    oralEnglishHint = "Set the characteristic polynomial discriminant c^2 - 4mk = 0 to obtain critical damping c = 2*sqrt(m*k).",
                    examTag = "MIT 18.03 · ASML Wafer Stage",
                    trapDiagnostics = listOf(sqrt((m * k).toDouble()) to "Lupa faktor pengali 2! Dari c^2 = 4*m*k, akarnya adalah 2*sqrt(m*k).")
                )
            }
        }
    }

    // 2. Multivariable & Vector Calculus (MIT 18.02)
    private fun genMultivarCalc(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                val a = rng.nextInt(2, 6)
                val b = rng.nextInt(2, 6)
                val x0 = rng.nextInt(1, 5)
                val y0 = rng.nextInt(1, 5)
                val dfdx = 2 * a * x0 + b * y0
                PracticeProblem(
                    id = "res_mv1_pd_${a}_${b}_${x0}_$y0",
                    nodeId = nodeId,
                    topicLabel = "Riset 2 · Lv 1 Turunan Parsial (MIT 18.02)",
                    question = "Diberikan fungsi loss f(x, y) = ${a}x^2 + ${b}xy + 3y^2. Hitung turunan parsial df/dx pada titik (x, y) = ($x0, $y0).",
                    expectedNumericAnswer = dfdx.toDouble(),
                    firstPrincipleIntro = "Turunan parsial df/dx mengukur laju perubahan fungsi terhadap x sambil MEMBEKUKAN variabel lain (y) sebagai konstanta biasa. Ini adalah operasi atomik di balik seluruh algoritma Backpropagation.",
                    solutionSteps = listOf(
                        "Langkah 1: Perlakukan y sebagai Konstanta\nTurunan ${a}x^2 adalah ${2 * a}x; turunan ${b}xy terhadap x adalah ${b}y; turunan 3y^2 adalah 0.",
                        "Langkah 2: Tulis Ekspresi df/dx\ndf/dx = ${2 * a}x + ${b}y.",
                        "Langkah 3: Substitusi Titik ($x0, $y0)\ndf/dx = ${2 * a}($x0) + $b($y0) = ${2 * a * x0} + ${b * y0} = $dfdx."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Saat menurunkan terhadap x, anggap y seperti angka biasa (misalnya angka 5), sehingga turunan 3y^2 adalah 0.",
                        "Hint 2 (Langkah Pertama): Turunkan tiap suku satu per satu: d/dx(${a}x^2) + d/dx(${b}xy) + d/dx(3y^2).",
                        "Hint 3 (Validasi): Baru masukkan x = $x0 dan y = $y0 setelah fungsi turunan parsial selesai ditulis."
                    ),
                    oralEnglishHint = "Hold y constant while differentiating with respect to x, then evaluate at ($x0, $y0).",
                    examTag = "MIT 18.02 · Deep Learning Backprop"
                )
            }
            2 -> {
                // Directional derivative along unit vector u = (3/5, 4/5)
                val gx = rng.nextInt(1, 6) * 5
                val gy = rng.nextInt(1, 6) * 5
                val du = (gx * 3 + gy * 4) / 5.0
                PracticeProblem(
                    id = "res_mv2_dir_${gx}_$gy",
                    nodeId = nodeId,
                    topicLabel = "Riset 2 · Lv 2 Gradien & Turunan Berarah",
                    question = "Gradien fungsi potensial di suatu titik adalah grad f = ($gx, $gy). Hitung turunan berarah D_u f ke arah vektor v = (3, 4) (ingat wajib normalisasi menjadi vektor satuan u!).",
                    expectedNumericAnswer = du,
                    firstPrincipleIntro = "Gradien grad f menunjuk ke arah tanjakan tercuram. Turunan berarah D_u f = grad f · u mengukur kemiringan ke arah u, jebakan klasik adalah lupa membagi vektor arah v dengan panjangnya |v|!",
                    solutionSteps = listOf(
                        "Langkah 1: Normalisasi Vektor Arah v = (3, 4)\nPanjang |v| = sqrt(3^2 + 4^2) = 5 => vektor satuan u = (3/5, 4/5).",
                        "Langkah 2: Hitung Dot Product grad f · u\nD_u f = $gx*(3/5) + $gy*(4/5) = ${gx * 3 / 5} + ${gy * 4 / 5} = ${du.toInt()}.",
                        "Langkah 3: Validasi\nNilai D_u f tidak pernah melebihi panjang gradien |grad f|."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Turunan berarah selalu memakai vektor SATUAN u = v / |v|.",
                        "Hint 2 (Langkah Pertama): Hitung panjang |v| = sqrt(3^2 + 4^2) dulu sebelum dot product.",
                        "Hint 3 (Validasi): Jika kamu lupa membagi 5, hasilnya akan 5x terlalu besar!"
                    ),
                    oralEnglishHint = "Normalize direction vector v = (3,4) by its norm 5, then compute the dot product with the gradient.",
                    examTag = "MIT 18.02 · Optimization",
                    trapDiagnostics = listOf((gx * 3 + gy * 4).toDouble() to "Lupa menormalisasi vektor v = (3, 4)! Wajib dibagi |v| = 5 terlebih dahulu.")
                )
            }
            3 -> {
                // Jacobian determinant of 2D linear/nonlinear coordinate transform at (x0, y0)
                val a = rng.nextInt(2, 5)
                val b = rng.nextInt(1, 4)
                val x0 = rng.nextInt(2, 5)
                // u = a*x^2, v = b*y => du/dx = 2ax, du/dy = 0, dv/dx = 0, dv/dy = b => det J = 2*a*x0*b
                val detJ = 2 * a * x0 * b
                PracticeProblem(
                    id = "res_mv3_jac_${a}_${b}_$x0",
                    nodeId = nodeId,
                    topicLabel = "Riset 2 · Lv 3 Determinan Jacobian (EKF)",
                    question = "Transformasi sensor non-linear: u(x, y) = ${a}x^2 dan v(x, y) = ${b}y. Hitung determinan matriks Jacobian det(J) pada titik x = $x0.",
                    expectedNumericAnswer = detJ.toDouble(),
                    firstPrincipleIntro = "Matriks Jacobian J adalah linearisasi lokal terbaik dari fungsi vektor non-linear, dipakai di SETIAP iterasi Extended Kalman Filter (EKF) untuk mempropagasi ketidakpastian sensor!",
                    solutionSteps = listOf(
                        "Langkah 1: Bentuk Matriks Jacobian 2x2\nJ = [[du/dx, du/dy], [dv/dx, dv/dy]] = [[${2 * a}x, 0], [0, $b]].",
                        "Langkah 2: Evaluasi di x = $x0\nJ = [[${2 * a * x0}, 0], [0, $b]].",
                        "Langkah 3: Hitung Determinan\ndet(J) = (${2 * a * x0})($b) - 0 = $detJ."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Baris 1 Jacobian berisi turunan parsial u terhadap (x, y); baris 2 berisi turunan parsial v terhadap (x, y).",
                        "Hint 2 (Langkah Pertama): Hitung du/dx, du/dy, dv/dx, dv/dy lalu susun matriks 2x2.",
                        "Hint 3 (Validasi): Substitusikan x = $x0 lalu hitung determinan ad - bc."
                    ),
                    oralEnglishHint = "Assemble the 2x2 Jacobian of partial derivatives, substitute x = $x0, and take its determinant.",
                    examTag = "MIT 18.02 · EKF SLAM · Waymo"
                )
            }
            else -> {
                // Divergence of 3D vector field F = (a*x^2, b*y, c*z) at x = x0 -> div F = 2ax + b + c
                val a = rng.nextInt(2, 5)
                val b = rng.nextInt(2, 7)
                val c = rng.nextInt(1, 6)
                val x0 = rng.nextInt(2, 5)
                val divF = 2 * a * x0 + b + c
                PracticeProblem(
                    id = "res_mv4_div_${a}_${b}_${c}_$x0",
                    nodeId = nodeId,
                    topicLabel = "Riset 2 · Lv 4 Master (Divergensi Medan Vektor)",
                    question = "Diberikan medan vektor 3D F(x, y, z) = (${a}x^2, ${b}y, ${c}z). Hitung nilai divergensi div(F) = dF_x/dx + dF_y/dy + dF_z/dz pada x = $x0.",
                    expectedNumericAnswer = divF.toDouble(),
                    firstPrincipleIntro = "Divergensi mengukur seberapa kuat suatu titik bertindak sebagai 'sumber' (fluks keluar) atau 'penyerap' medan, ini adalah bentuk diferensial Hukum Gauss dalam Persamaan Maxwell.",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Turunan Parsial Masing-Masing Komponen\ndF_x/dx = ${2 * a}x, dF_y/dy = $b, dF_z/dz = $c.",
                        "Langkah 2: Jumlahkan Ketiganya (Hasil Skalar)\ndiv(F) = ${2 * a}x + $b + $c.",
                        "Langkah 3: Substitusi x = $x0\ndiv(F) = ${2 * a * x0} + $b + $c = $divF."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Divergensi menghasilkan SKALAR, yaitu jumlah dF_x/dx + dF_y/dy + dF_z/dz.",
                        "Hint 2 (Langkah Pertama): Turunkan komponen pertama terhadap x, kedua terhadap y, ketiga terhadap z.",
                        "Hint 3 (Validasi): Masukkan x = $x0 lalu jumlahkan ketiganya."
                    ),
                    oralEnglishHint = "Compute the scalar divergence by summing dFx/dx + dFy/dy + dFz/dz and evaluating at x = $x0.",
                    examTag = "MIT 18.02 · CERN · Maxwell EM"
                )
            }
        }
    }

    // 3. Probability, Bayesian Inference & Stochastic Processes (MIT 6.041)
    private fun genProbBayesian(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                // Independent Gaussian Variance Addition: Var(X + Y) = sigma_1^2 + sigma_2^2 (9 Pythagorean triples)
                val triples = listOf(
                    3 to 4, 6 to 8, 5 to 12, 8 to 15, 9 to 12,
                    12 to 16, 15 to 20, 7 to 24, 10 to 24
                )
                val (s1, s2) = triples[rng.nextInt(triples.size)]
                val sTotal = sqrt((s1 * s1 + s2 * s2).toDouble())
                PracticeProblem(
                    id = "res_pr1_var_${s1}_$s2",
                    nodeId = nodeId,
                    topicLabel = "Riset 3 · Lv 1 Propagasi Variansi Noise",
                    question = "Dua sumber error independen berdistribusi Gaussian memiliki simpangan baku sigma_1 = $s1 cm dan sigma_2 = $s2 cm. Berapakah simpangan baku total error gabungan (cm)?",
                    expectedNumericAnswer = sTotal,
                    firstPrincipleIntro = "Jebakan paling umum di analisis error sensor: menjumlahkan simpangan baku langsung (sigma_1 + sigma_2). Secara prinsip dasar probabilitas, yang dijumlahkan untuk variabel independen adalah VARIANSI-nya (sigma^2), lalu diakarkan!",
                    solutionSteps = listOf(
                        "Langkah 1: Jumlahkan Variansi (Bukan Simpangan Baku!)\nVar(X + Y) = sigma_1^2 + sigma_2^2 = $s1^2 + $s2^2 = ${s1 * s1} + ${s2 * s2} = ${s1 * s1 + s2 * s2}.",
                        "Langkah 2: Tarik Akar untuk Simpangan Baku Gabungan\nsigma_total = sqrt(${s1 * s1 + s2 * s2}) = ${sTotal.toInt()} cm.",
                        "Langkah 3: Validasi\nKarena error acak kadang saling meniadakan, sigma_total (${sTotal.toInt()}) selalu < sigma_1 + sigma_2 (${s1 + s2})."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Untuk noise independen, variansi (kuadrat simpangan baku) yang dijumlahkan, bukan simpangan baku langsung.",
                        "Hint 2 (Langkah Pertama): Hitung sigma_total = sqrt(sigma_1^2 + sigma_2^2).",
                        "Hint 3 (Validasi): Nilai akhir harus lebih kecil dari $s1 + $s2."
                    ),
                    oralEnglishHint = "Independent Gaussian noises add in variance (quadrature), so sigma_total = sqrt(sigma_1^2 + sigma_2^2).",
                    examTag = "MIT 6.041 · Sensor Metrology",
                    trapDiagnostics = listOf((s1 + s2).toDouble() to "Jebakan klasik! Jangan jumlahkan sigma_1 + sigma_2 langsung; jumlahkan variansinya lalu akarkan: sqrt(sigma_1^2 + sigma_2^2).")
                )
            }
            2 -> {
                // Gaussian Sensor Fusion Variance: 1/var_fused = 1/v1 + 1/v2 (8 clean integer harmonic pairs)
                val pairs = listOf(
                    6 to 3, 12 to 4, 15 to 10, 20 to 5,
                    12 to 6, 18 to 9, 24 to 8, 30 to 6
                )
                val (v1, v2) = pairs[rng.nextInt(pairs.size)]
                val vFused = (v1 * v2).toDouble() / (v1 + v2).toDouble()
                PracticeProblem(
                    id = "res_pr2_gfuse_${v1}_$v2",
                    nodeId = nodeId,
                    topicLabel = "Riset 3 · Lv 2 Fusi Gaussian (Bayesian)",
                    question = "LiDAR mengukur posisi dengan variansi sigma_1^2 = $v1 dan Radar mengukur objek sama dengan variansi sigma_2^2 = $v2. Berapakah variansi posterior hasil fusi Bayesian kedua sensor tersebut?",
                    expectedNumericAnswer = vFused,
                    firstPrincipleIntro = "Saat menggabungkan dua pengukuran Gaussian independen secara Bayesian, presisi (1/variansi) saling MENAMBAH! Akibatnya, variansi hasil fusi SELALU lebih kecil daripada sensor terbaik sekalipun.",
                    solutionSteps = listOf(
                        "Langkah 1: Terapkan Hukum Penjumlahan Presisi (Inverse Variance)\n1 / var_fused = 1/$v1 + 1/$v2.",
                        "Langkah 2: Hitung Variansi Fusi\nvar_fused = ($v1 * $v2) / ($v1 + $v2) = ${v1 * v2} / ${v1 + v2} = ${vFused.toInt()}.",
                        "Langkah 3: Validasi Fisis\nHasil (${vFused.toInt()}) lebih kecil dari min($v1, $v2) = $v2 -> menggabungkan 2 sensor mengurangi ketidakpastian!"
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Dalam fusi Bayesian Gaussian, informasi/presisi (1/variansi) dijumlahkan.",
                        "Hint 2 (Langkah Pertama): Gunakan rumus paralel var_fused = (v1 * v2) / (v1 + v2).",
                        "Hint 3 (Validasi): Variansi hasil fusi PASTI lebih kecil daripada kedua variansi awal."
                    ),
                    oralEnglishHint = "In Bayesian Gaussian fusion, precisions (inverse variances) add, yielding var_fused = (v1*v2)/(v1+v2).",
                    examTag = "Probabilistic Robotics · Waymo · Anduril"
                )
            }
            3 -> {
                // Shannon Information Entropy for uniform discrete distribution over 2^k states: H = log_2(2^k) = k bits (8 distinct values)
                val k = rng.nextInt(2, 10)
                val nStates = 1 shl k
                PracticeProblem(
                    id = "res_pr3_ent_$k",
                    nodeId = nodeId,
                    topicLabel = "Riset 3 · Lv 3 Entropi Informasi Shannon",
                    question = "Sebuah sensor diskret menghasilkan $nStates status berbeda dengan peluang seragam (masing-masing 1/$nStates). Berapa Entropi Shannon H(X) distribusi ini (dalam bit)?",
                    expectedNumericAnswer = k.toDouble(),
                    firstPrincipleIntro = "Entropi Shannon H(X) = -Sum p(x) log_2 p(x) mengukur rata-rata jumlah bit minimum untuk mengkodekan ketidakpastian. Distribusi seragam memiliki entropi MAKSIMUM tepat sebesar log_2(N) bit.",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Rumus Entropi Shannon\nH(X) = -Sum_{i=1..N} p_i * log_2(p_i).",
                        "Langkah 2: Sederhanakan untuk Peluang Seragam p_i = 1/$nStates\nH(X) = log_2($nStates) = log_2(2^$k) = $k bit.",
                        "Langkah 3: Validasi\nUntuk membedakan $nStates status unik secara biner memang dibutuhkan tepat $k bit."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Untuk N kemungkinan dengan peluang sama rata, entropi mencapai nilai maksimum log_2(N).",
                        "Hint 2 (Langkah Pertama): Ubah $nStates menjadi bentuk 2^k.",
                        "Hint 3 (Validasi): Jawabannya adalah pangkat k dalam satuan bit."
                    ),
                    oralEnglishHint = "A uniform distribution over N = 2^k equally likely states has maximum Shannon entropy H = log_2(N) = k bits.",
                    examTag = "MIT 6.041 · Information Theory · ML"
                )
            }
            else -> {
                // Exact Bayes' Theorem for Obstacle Detector (False Positive Trap!) - 6 clean distinct triples
                val cases = listOf(
                    Triple(0.20, 0.80, 0.20),
                    Triple(0.25, 0.80, 0.20),
                    Triple(0.10, 0.90, 0.10),
                    Triple(0.20, 0.90, 0.10),
                    Triple(0.30, 0.80, 0.15),
                    Triple(0.40, 0.75, 0.25)
                )
                val (prior, sens, fpr) = cases[rng.nextInt(cases.size)]
                val tp = prior * sens
                val fp = (1.0 - prior) * fpr
                val post = round2(tp / (tp + fp))
                PracticeProblem(
                    id = "res_pr4_bayes_${(prior * 100).toInt()}_${(sens * 100).toInt()}_${(fpr * 100).toInt()}",
                    nodeId = nodeId,
                    topicLabel = "Riset 3 · Lv 4 Master (Teorema Bayes Detektor)",
                    question = "Di jalan raya, peluang rintangan nyata P(R) = $prior. Detektor LiDAR punya akurasi deteksi P(+|R) = $sens dan false alarm P(+|~R) = $fpr. Jika alarm menyala (+), berapa peluang posterior P(R|+) bahwa rintangan benar-benar ada? (tulis desimal 2 angka, mis. 0.50)",
                    expectedNumericAnswer = post,
                    firstPrincipleIntro = "Base-Rate Fallacy adalah kesalahan terbesar insinyur persepsi! Meski detektor 80% akurat, bila rintangan jarang terjadi (prior rendah), banyak alarm berasal dari false positive pada kasus normal.",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung True Positive P(+ dan R)\nP(+ dan R) = P(R) * P(+|R) = $prior * $sens = ${round2(tp)}.",
                        "Langkah 2: Hitung False Positive P(+ dan ~R)\nP(+ dan ~R) = (1 - $prior) * $fpr = ${round2(1.0 - prior)} * $fpr = ${round2(fp)}.",
                        "Langkah 3: Terapkan Teorema Bayes\nP(R|+) = ${round2(tp)} / (${round2(tp)} + ${round2(fp)}) = ${round2(tp)} / ${round2(tp + fp)} = $post.",
                        "Langkah 4: Validasi\nNilai posterior ($post) jauh di bawah akurasi sensor ($sens) karena pengaruh prior rendah!"
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Gunakan Teorema Bayes: P(R|+) = TP / (TP + FP), bukan langsung P(+|R)!",
                        "Hint 2 (Langkah Pertama): Hitung dua cabang alarm: TP = P(R)*P(+|R) dan FP = (1 - P(R))*P(+|~R).",
                        "Hint 3 (Validasi): Bagi TP dengan (TP + FP)."
                    ),
                    oralEnglishHint = "Apply Bayes' rule: posterior equals true positive rate divided by total alarm probability (TP + FP).",
                    examTag = "MIT 6.041 · Waymo Perception · Anduril",
                    trapDiagnostics = listOf(sens to "Terjebak Base-Rate Fallacy! $sens adalah P(+|R), bukan P(R|+). Wajib masukkan faktor prior dan false alarm!")
                )
            }
        }
    }

    // 4. Convex & Numerical Optimization (Stanford EE364A - Boyd)
    private fun genConvexOpt(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                // Analytical minimizer of convex quadratic f(x) = 1/2 a x^2 - b x + c -> x* = b/a
                val a = rng.nextInt(2, 7) * 2
                val xStar = rng.nextInt(2, 9)
                val b = a * xStar
                PracticeProblem(
                    id = "res_opt1_quad_${a}_$xStar",
                    nodeId = nodeId,
                    topicLabel = "Riset 4 · Lv 1 Optimasi Kuadratik Konveks",
                    question = "Fungsi biaya QP f(x) = ${a / 2}x^2 - ${b}x + 12 bersifat strictly convex. Tentukan titik minimizer global x*.",
                    expectedNumericAnswer = xStar.toDouble(),
                    firstPrincipleIntro = "Keindahan fungsi konveks (Boyd EE364A): SETIAP titik stasioner (gradien = 0) otomatis adalah MINIMUM GLOBAL! Tidak ada jebakan minimum lokal.",
                    solutionSteps = listOf(
                        "Langkah 1: Cek Konveksitas (Turunan Kedua)\nf''(x) = $a > 0 -> strictly convex, pasti punya 1 minimum global unik.",
                        "Langkah 2: Set Gradien f'(x) = 0\n${a}x - $b = 0 => x* = $b / $a = $xStar."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Pada fungsi konveks diferensiabel, syarat cukup dan perlu minimum global adalah f'(x) = 0.",
                        "Hint 2 (Langkah Pertama): Turunkan f(x) terhadap x lalu samakan dengan 0.",
                        "Hint 3 (Validasi): Pastikan f''(x) > 0 untuk mengonfirmasi itu minimum, bukan maksimum."
                    ),
                    oralEnglishHint = "Since the quadratic is strictly convex (positive second derivative), setting f'(x) = 0 directly yields the unique global minimizer.",
                    examTag = "Stanford EE364A · MPC · Waymo"
                )
            }
            2 -> {
                // Single Gradient Descent step: x_1 = x_0 - alpha * f'(x_0)
                val a = rng.nextInt(2, 6)
                val x0 = rng.nextInt(4, 11)
                val alpha = 0.25
                // f(x) = (a/2) x^2 -> f'(x) = a*x -> x1 = x0 - 0.25 * a * x0
                val grad = a * x0
                val x1 = x0 - alpha * grad
                PracticeProblem(
                    id = "res_opt2_gd_${a}_$x0",
                    nodeId = nodeId,
                    topicLabel = "Riset 4 · Lv 2 Langkah Gradient Descent",
                    question = "Diberikan fungsi loss dengan gradien f'(x) = ${a}x. Mulai dari x_0 = $x0 dengan learning rate alpha = 0.25, hitung posisi x_1 setelah 1 langkah Gradient Descent.",
                    expectedNumericAnswer = x1,
                    firstPrincipleIntro = "Gradient Descent bergerak BERLAWANAN arah gradien (x_(t+1) = x_t - alpha * grad f(x_t)) karena gradien menunjuk ke arah naik tercuram, sedangkan kita ingin menuruni lembah loss.",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Gradien di x_0 = $x0\nf'($x0) = $a * $x0 = $grad.",
                        "Langkah 2: Terapkan Update Gradient Descent\nx_1 = x_0 - alpha * f'(x_0) = $x0 - 0.25 * $grad = $x0 - ${0.25 * grad} = $x1."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Untuk meminimalkan loss, kita KURANGI x_0 dengan alpha * f'(x_0).",
                        "Hint 2 (Langkah Pertama): Evaluasi f'($x0) dulu, lalu kalikan dengan 0.25.",
                        "Hint 3 (Validasi): Pastikan pakai tanda MINUS, bukan plus (plus = Gradient Ascent!)."
                    ),
                    oralEnglishHint = "Evaluate the gradient at x_0 and take one step in the negative gradient direction: x_1 = x_0 - alpha * f'(x_0).",
                    examTag = "Stanford EE364A · Deep Learning",
                    trapDiagnostics = listOf((x0 + alpha * grad) to "Arah terbalik! Gradient DESCENT mengurangi x dengan alpha*grad (bukan menambah).")
                )
            }
            3 -> {
                // Stability bound of Gradient Descent for L-smooth convex function: alpha_max = 2 / L (8 clean values)
                val L = listOf(2, 4, 5, 8, 10, 16, 20, 25)[rng.nextInt(8)]
                val alphaMax = 2.0 / L
                PracticeProblem(
                    id = "res_opt3_lip_$L",
                    nodeId = nodeId,
                    topicLabel = "Riset 4 · Lv 3 Batas Stabilitas Learning Rate (2/L)",
                    question = "Fungsi kuadratik f(x) = ${L / 2.0}x^2 memiliki konstanta kelancaran Lipschitz gradien L = $L (f''(x) = $L). Berapa batas atas learning rate alpha_max agar Gradient Descent tidak divergen (meledak)?",
                    expectedNumericAnswer = alphaMax,
                    firstPrincipleIntro = "Di training Neural Network & MPC solver, learning rate terlalu besar membuat iterasi memantul makin jauh (divergen). Untuk fungsi L-smooth, iterasi x_(t+1) = (1 - alpha*L)*x_t hanya konvergen jika |1 - alpha*L| < 1 => alpha < 2/L!",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Persamaan Iterasi\nx_(t+1) = x_t - alpha*(L*x_t) = (1 - alpha*L) * x_t.",
                        "Langkah 2: Syarat Konvergensi |1 - alpha*L| < 1\n-1 < 1 - alpha*L < 1 => 0 < alpha < 2 / L.",
                        "Langkah 3: Hitung Batas Atas\nalpha_max = 2 / $L = $alphaMax."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Faktor pengali error tiap iterasi adalah (1 - alpha * L), yang besarnya wajib < 1.",
                        "Hint 2 (Langkah Pertama): Selesaikan pertidaksamaan 1 - alpha * L > -1 untuk alpha.",
                        "Hint 3 (Validasi): Batas stabilitas teoretis adalah 2/L (bukan 1/L; 1/L adalah langkah optimal 1-step!)."
                    ),
                    oralEnglishHint = "For an L-smooth quadratic, gradient descent converges if and only if step size alpha < 2/L.",
                    examTag = "Stanford EE364A · NVIDIA Research",
                    trapDiagnostics = listOf((1.0 / L) to "Nilai 1/$L adalah step optimal 1 langkah! Batas atas sebelum DIVERGEN adalah 2/$L = $alphaMax.")
                )
            }
            else -> {
                // Constrained KKT projection: min (x - target)^2 subject to x <= cap
                val target = rng.nextInt(8, 16)
                val cap = rng.nextInt(3, 7)
                PracticeProblem(
                    id = "res_opt4_kkt_${target}_$cap",
                    nodeId = nodeId,
                    topicLabel = "Riset 4 · Lv 4 Master (KKT & Proyeksi Kendala)",
                    question = "Kendali torsi MPC meminimalkan f(x) = (x - $target)^2 dengan kendala batas aktuator x <= $cap. Menurut syarat KKT, berapa solusi optimal x*?",
                    expectedNumericAnswer = cap.toDouble(),
                    firstPrincipleIntro = "Di robotika nyata, aktuator selalu punya batas torsi (x <= u_max). Menurut syarat KKT (Complementary Slackness), jika solusi tanpa kendala melanggar batas, maka kendala menjadi AKTIF (mu > 0) dan solusi jatuh tepat di perbatasan!",
                    solutionSteps = listOf(
                        "Langkah 1: Cari Solusi Tanpa Kendala\nf'(x) = 2(x - $target) = 0 => x_unconstrained = $target.",
                        "Langkah 2: Cek Kelayakan terhadap Kendala x <= $cap\nKarena $target > $cap, solusi bebas tidak layak -> kendala aktif!",
                        "Langkah 3: Terapkan Syarat KKT (Proyeksi ke Batas)\nx* = $cap (dengan Lagrange multiplier mu = 2($target - $cap) = ${2 * (target - cap)} > 0)."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Cek dulu apakah titik minimum bebas berada di dalam atau di luar batas kendala.",
                        "Hint 2 (Langkah Pertama): Karena f(x) konveks dan menanjak ke kiri dari $target, titik terdekat yang masih <= $cap adalah batasnya.",
                        "Hint 3 (Validasi): Solusi tidak boleh melebihi batas aktuator $cap."
                    ),
                    oralEnglishHint = "The unconstrained optimum violates the actuator bound, so by KKT complementary slackness the constraint is active at x* = $cap.",
                    examTag = "Stanford EE364A · Waymo MPC · ASML"
                )
            }
        }
    }

    // 5. Analytical Mechanics (Lagrangian & Robot Dynamics)
    private fun genLagrangianMechanics(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                // Rotational kinetic energy T = 1/2 I omega^2
                val I = rng.nextInt(2, 7) * 2
                val w = rng.nextInt(2, 6)
                val T = 0.5 * I * w * w
                PracticeProblem(
                    id = "res_lag1_rot_${I}_$w",
                    nodeId = nodeId,
                    topicLabel = "Riset 5 · Lv 1 Energi Kinetik Rotasi Sendi",
                    question = "Lengan robot berputar dengan momen inersia I = $I kg*m^2 dan kecepatan sudut omega = $w rad/s. Hitung energi kinetik rotasinya T (Joule).",
                    expectedNumericAnswer = T,
                    firstPrincipleIntro = "Dalam mekanika analitik (Lagrangian L = T - V), kita tidak perlu menggambar panah gaya reaksi sendi yang rumit, cukup tulis energi kinetik T dan potensial V sebagai skalar!",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Energi Kinetik Rotasi\nT = 1/2 * I * omega^2.",
                        "Langkah 2: Substitusi\nT = 0.5 * $I * $w^2 = 0.5 * $I * ${w * w} = ${T.toInt()} Joule."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Analogi rotasi dari 1/2 m v^2 adalah 1/2 I omega^2.",
                        "Hint 2 (Langkah Pertama): Kuadratkan kecepatan sudut omega dulu sebelum dikali 1/2 * I.",
                        "Hint 3 (Validasi): Jangan lupa faktor 1/2."
                    ),
                    oralEnglishHint = "Rotational kinetic energy is T = 1/2 * I * omega^2.",
                    examTag = "MIT 6.832 · Robotics Dynamics"
                )
            }
            2 -> {
                // Torque required for angular acceleration: tau = I * alpha + damping * omega
                val I = rng.nextInt(2, 6)
                val alpha = rng.nextInt(2, 7)
                val b = rng.nextInt(1, 4)
                val w = rng.nextInt(2, 6)
                val tau = I * alpha + b * w
                PracticeProblem(
                    id = "res_lag2_tau_${I}_${alpha}_$w",
                    nodeId = nodeId,
                    topicLabel = "Riset 5 · Lv 2 Dinamika Torsi Manipulator",
                    question = "Sendi manipulator 1-DOF memiliki inersia I = $I kg*m^2 dan redaman viskos b = $b N*m*s/rad. Untuk menghasilkan percepatan sudut alpha = $alpha rad/s^2 saat omega = $w rad/s, berapa torsi motor tau yang dibutuhkan (N*m)?",
                    expectedNumericAnswer = tau.toDouble(),
                    firstPrincipleIntro = "Persamaan dinamika manipulator M(q)q'' + C(q,q')q' + G(q) = tau (atau 1-DOF: I*alpha + b*omega = tau) memberi tahu motor persis berapa torsi feedforward yang diperlukan untuk mengikuti lintasan.",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Persamaan Torsi Sendi\ntau = I * alpha + b * omega.",
                        "Langkah 2: Substitusi Nilai\ntau = ($I)($alpha) + ($b)($w) = ${I * alpha} + ${b * w} = $tau N*m."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Motor harus mengatasi inersia percepatan (I*alpha) SEKALIGUS gesekan viskos (b*omega).",
                        "Hint 2 (Langkah Pertama): Jumlahkan komponen inersia dan komponen redaman.",
                        "Hint 3 (Validasi): Satuan akhir N*m."
                    ),
                    oralEnglishHint = "Sum the inertial torque I*alpha and viscous damping torque b*omega.",
                    examTag = "MIT 6.832 · Modern Robotics"
                )
            }
            3 -> {
                // Gravity compensation torque for pendulum arm: tau_g = m * g * L * sin(30 deg)
                val m = rng.nextInt(2, 8)
                val L = rng.nextInt(2, 6)
                val ans = 5.0 * m * L
                PracticeProblem(
                    id = "res_lag3_grav_${m}_$L",
                    nodeId = nodeId,
                    topicLabel = "Riset 5 · Lv 3 Kompensasi Gravitasi Lengan Robot",
                    question = "Lengan robot bermassa titik m = $m kg berada di ujung batang panjang L = $L m membentuk sudut 30 deg dari vertikal bawah (g = 10 m/s^2). Hitung torsi kompensasi gravitasi tau_g = m*g*L*sin(30 deg) (N*m).",
                    expectedNumericAnswer = ans,
                    firstPrincipleIntro = "Dari potensial V(theta) = -m*g*L*cos(theta), turunan dV/dtheta langsung menghasilkan torsi gravitasi G(theta) = m*g*L*sin(theta) yang wajib dikompensasi agar lengan robot tidak melorot.",
                    solutionSteps = listOf(
                        "Langkah 1: Turunkan Potensial Gravitasi\nG(theta) = dV/dtheta = m * g * L * sin(theta).",
                        "Langkah 2: Substitusi (sin 30 deg = 0.5)\ntau_g = $m * 10 * $L * 0.5 = ${ans.toInt()} N*m."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Gaya gravitasi menghasilkan torsi proporsional terhadap lengan momen horizontal L * sin(theta).",
                        "Hint 2 (Langkah Pertama): Ingat sin(30 deg) = 1/2.",
                        "Hint 3 (Validasi): Cek bahwa saat theta = 0 deg (menggantung lurus ke bawah), torsi = 0."
                    ),
                    oralEnglishHint = "Differentiate potential energy V(theta) to get gravity torque m*g*L*sin(30 deg).",
                    examTag = "MIT 6.832 · Manipulator Control"
                )
            }
            else -> {
                // Atwood machine acceleration via Euler-Lagrange: a = g * (m2 - m1) / (m1 + m2)
                val pairs = listOf(2 to 3, 3 to 7, 1 to 4, 4 to 6, 3 to 5, 2 to 8, 1 to 9)
                val (a1, a2) = pairs[rng.nextInt(pairs.size)]
                val acc = 10.0 * (a2 - a1) / (a1 + a2).toDouble()
                PracticeProblem(
                    id = "res_lag4_atwood_${a1}_$a2",
                    nodeId = nodeId,
                    topicLabel = "Riset 5 · Lv 4 Master (Euler-Lagrange Atwood)",
                    question = "Dua massa m_1 = $a1 kg dan m_2 = $a2 kg dihubungkan tali tak bermassa melewati katrol ideal (g = 10 m/s^2). Menggunakan Lagrangian L = 1/2(m_1 + m_2)x'^2 + (m_2 - m_1)gx, hitung percepatan sistem a (m/s^2).",
                    expectedNumericAnswer = acc,
                    firstPrincipleIntro = "Kekuatan persamaan Euler-Lagrange d/dt(dL/dx') - dL/dx = 0: tegangan tali internal langsung LENYAP dari persamaan sehingga kita memperoleh percepatan dalam 2 baris!",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Turunan Euler-Lagrange\ndL/dx' = (m_1 + m_2)x' => d/dt(dL/dx') = (m_1 + m_2)a.\ndL/dx = (m_2 - m_1)g.",
                        "Langkah 2: Samakan & Isolasi a\n(m_1 + m_2)a = (m_2 - m_1)g => a = g * (m_2 - m_1) / (m_1 + m_2).",
                        "Langkah 3: Substitusi\na = 10 * ($a2 - $a1) / ($a1 + $a2) = ${10 * (a2 - a1)} / ${a1 + a2} = $acc m/s^2."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Terapkan d/dt(dL/dx') = dL/dx; tali tidak muncul karena kendala geometris sudah menyatu di koordinat x.",
                        "Hint 2 (Langkah Pertama): Massa inersia total adalah (m_1 + m_2), sedangkan gaya penggerak bersih adalah (m_2 - m_1)g.",
                        "Hint 3 (Validasi): Percepatan sistem selalu lebih kecil dari g = 10 m/s^2."
                    ),
                    oralEnglishHint = "Apply the Euler-Lagrange equation to eliminate rope tension, giving a = g*(m2 - m1)/(m1 + m2).",
                    examTag = "MIT 8.01 / 6.832 · Analytical Mechanics"
                )
            }
        }
    }

    // 6. Electromagnetism, Fourier Optics & Precision Metrology (ASML / CERN)
    private fun genEmOpticsAsml(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                // LiDAR Time-of-Flight distance d = c * dt / 2 (c = 0.3 m/ns!)
                val dtNs = rng.nextInt(4, 25) * 10 // e.g. 40..240 ns
                val distM = 0.3 * dtNs / 2.0
                PracticeProblem(
                    id = "res_em1_tof_$dtNs",
                    nodeId = nodeId,
                    topicLabel = "Riset 6 · Lv 1 Fisika LiDAR Time-of-Flight",
                    question = "Pulsa laser LiDAR menempuh perjalanan bolak-balik ke rintangan dalam waktu dt = $dtNs nanodetik (c = 0.3 m/ns). Hitung jarak rintangan dari sensor (meter).",
                    expectedNumericAnswer = distM,
                    firstPrincipleIntro = "LiDAR mengukur jarak dengan menghitung waktu tempuh foton. Jebakan klasik: pulsa cahaya menempuh jarak BOLAK-BALIK (2d), sehingga wajib dibagi 2!",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Rumus Time-of-Flight Bolak-Balik\n2d = c * dt => d = (c * dt) / 2.",
                        "Langkah 2: Substitusi (c = 0.3 m/ns)\nd = (0.3 * $dtNs) / 2 = ${0.3 * dtNs} / 2 = $distM meter."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Cahaya pergi ke target lalu memantul kembali ke sensor, jadi total lintasan = 2d.",
                        "Hint 2 (Langkah Pertama): Kalikan c = 0.3 m/ns dengan waktu dt lalu bagi 2.",
                        "Hint 3 (Validasi): Jika lupa membagi 2, jarakmu akan tepat 2x lipat lebih jauh."
                    ),
                    oralEnglishHint = "Divide round-trip light travel distance c*dt by 2 to obtain one-way LiDAR range.",
                    examTag = "Waymo LiDAR · Photonics · ASML",
                    trapDiagnostics = listOf((0.3 * dtNs) to "Lupa membagi 2! Waktu $dtNs ns adalah waktu tempuh BOLAK-BALIK (2d).")
                )
            }
            2 -> {
                // ASML EUV Lithography Rayleigh Resolution Limit: CD = k1 * lambda / NA
                val k1 = listOf(0.3, 0.4, 0.5)[rng.nextInt(3)]
                val na = listOf(0.33, 0.55)[rng.nextInt(2)]
                // Use lambda = 13.5 nm (real ASML EUV wavelength!) or clean 13.2 nm / 16.5 nm for exact division
                val lambda = if (na == 0.33) 13.2 else 16.5 // 13.2/0.33 = 40 nm, 16.5/0.55 = 30 nm!
                val cd = round2(k1 * lambda / na)
                PracticeProblem(
                    id = "res_em2_asml_${(k1 * 10).toInt()}_${(na * 100).toInt()}",
                    nodeId = nodeId,
                    topicLabel = "Riset 6 · Lv 2 Litografi EUV ASML (Batas Rayleigh)",
                    question = "Mesin litografi EUV memakai panjang gelombang lambda = $lambda nm, Numerical Aperture NA = $na, dan faktor proses k_1 = $k1. Hitung ukuran fitur minimum (Critical Dimension CD = k_1 * lambda / NA, dalam nm).",
                    expectedNumericAnswer = cd,
                    firstPrincipleIntro = "Ini adalah persamaan paling terkenal di ASML (Belanda): CD = k_1 * lambda / NA. Untuk mencetak transistor lebih kecil (2nm/1.4nm), ASML memperkecil lambda ke EUV 13.5 nm dan memperbesar lensa High-NA (0.33 -> 0.55)!",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Persamaan Rayleigh Litografi\nCD = (k_1 * lambda) / NA.",
                        "Langkah 2: Hitung Rasio lambda / NA dulu\n$lambda / $na = ${round2(lambda / na)} nm.",
                        "Langkah 3: Kalikan dengan k_1 = $k1\nCD = $k1 * ${round2(lambda / na)} = $cd nm."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Ukuran fitur minimum berbanding lurus dengan panjang gelombang lambda dan berbanding terbalik dengan Numerical Aperture (NA).",
                        "Hint 2 (Langkah Pertama): Hitung lambda / NA terlebih dahulu lalu kalikan k_1.",
                        "Hint 3 (Validasi): Semakin besar NA, hasil CD semakin KECIL (resolusi makin tajam)."
                    ),
                    oralEnglishHint = "Apply the Rayleigh resolution equation CD = k1 * lambda / NA directly in nanometers.",
                    examTag = "ASML EUV Metrology · Fourier Optics"
                )
            }
            3 -> {
                // Depth of Focus in Lithography: DOF = k2 * lambda / NA^2 (notice NA squared!) - 8 distinct values
                val k2 = 0.5
                val na = 0.5
                val lambda = listOf(12, 14, 16, 18, 20, 22, 24, 28)[rng.nextInt(8)]
                val dof = k2 * lambda / (na * na)
                PracticeProblem(
                    id = "res_em3_dof_$lambda",
                    nodeId = nodeId,
                    topicLabel = "Riset 6 · Lv 3 Trade-off Depth of Focus (ASML)",
                    question = "Pada sistem optik presisi dengan lambda = $lambda nm, NA = 0.5, dan k_2 = 0.5, hitung Depth of Focus (DOF = k_2 * lambda / NA^2, dalam nm).",
                    expectedNumericAnswer = dof,
                    firstPrincipleIntro = "Inilah dilema fisika optik ASML: memperbesar NA menajamkan resolusi (1/NA), TETAPI Depth of Focus menyusut secara KUADRATIK (1/NA^2), sehingga meja wafer harus rata dalam presisi sub-nanometer!",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung NA^2\nNA^2 = 0.5^2 = 0.25.",
                        "Langkah 2: Substitusi ke DOF = k_2 * lambda / NA^2\nDOF = (0.5 * $lambda) / 0.25 = ${dof.toInt()} nm."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Depth of Focus bergantung pada KUADRAT Numerical Aperture di penyebut (NA^2).",
                        "Hint 2 (Langkah Pertama): Hitung 0.5^2 = 0.25 dulu, lalu bagi (0.5 * lambda) dengan 0.25.",
                        "Hint 3 (Validasi): Membagi dengan 0.25 sama dengan mengalikan 4."
                    ),
                    oralEnglishHint = "Compute DOF = k2 * lambda / NA^2, noting the quadratic sensitivity to numerical aperture.",
                    examTag = "ASML High-NA EUV · Optics"
                )
            }
            else -> {
                // CERN Cyclotron / Lorentz radius r = m*v / (q*B)
                val m = rng.nextInt(2, 6)
                val v = rng.nextInt(3, 9) * 2
                val q = 2
                val B = rng.nextInt(1, 4)
                val r = (m * v).toDouble() / (q * B).toDouble()
                PracticeProblem(
                    id = "res_em4_cern_${m}_${v}_$B",
                    nodeId = nodeId,
                    topicLabel = "Riset 6 · Lv 4 Master (Radius Siklotron CERN)",
                    question = "Partikel bermassa m = $m satuan, muatan q = $q, bergerak tegak lurus medan magnet B = $B dengan kelajuan v = $v. Dari keseimbangan gaya Lorentz qvB = mv^2/r, hitung jari-jari lintasan melingkar r.",
                    expectedNumericAnswer = r,
                    firstPrincipleIntro = "Di akselerator partikel (CERN LHC), medan magnet superkonduktor membengkokkan berkas partikel bermuatan: gaya Lorentz qvB berperan tepat sebagai gaya sentripetal mv^2/r.",
                    solutionSteps = listOf(
                        "Langkah 1: Samakan Gaya Lorentz dan Sentripetal\nq*v*B = m*v^2 / r (coret satu faktor v).",
                        "Langkah 2: Isolasi Jari-Jari r\nr = (m * v) / (q * B).",
                        "Langkah 3: Substitusi\nr = ($m * $v) / ($q * $B) = ${m * v} / ${q * B} = $r."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Gaya Lorentz qvB menyediakan gaya sentripetal mv^2/r.",
                        "Hint 2 (Langkah Pertama): Coret satu pangkat v di kedua ruas lalu isolasi r.",
                        "Hint 3 (Validasi): Momentum (m*v) di pembilang, (q*B) di penyebut."
                    ),
                    oralEnglishHint = "Equate Lorentz force qvB to centripetal force mv^2/r and solve for radius r = mv/(qB).",
                    examTag = "CERN Accelerator Physics · MIT 8.02"
                )
            }
        }
    }

    // 7. Signals, Systems, FFT & Digital Filtering (MIT 6.003)
    private fun genDspSignals(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                val fMax = rng.nextInt(25, 120) * 5
                val fNyq = 2 * fMax
                PracticeProblem(
                    id = "res_dsp1_nyq_$fMax",
                    nodeId = nodeId,
                    topicLabel = "Riset 7 · Lv 1 Teorema Sampling Nyquist",
                    question = "Sinyal getaran IMU mengandung frekuensi maksimum f_max = $fMax Hz. Berapa laju sampling minimum Nyquist f_s (Hz) agar sinyal dapat direkonstruksi tanpa aliasing?",
                    expectedNumericAnswer = fNyq.toDouble(),
                    firstPrincipleIntro = "Teorema Nyquist-Shannon adalah hukum dasar seluruh sistem digital (radar, LiDAR, IMU, audio): kamu wajib menyampel minimal 2x frekuensi tertinggi sinyal (f_s >= 2*f_max), kalau tidak frekuensi tinggi akan menyamar (aliasing) jadi frekuensi rendah palsu!",
                    solutionSteps = listOf(
                        "Langkah 1: Terapkan Syarat Nyquist-Shannon\nf_s >= 2 * f_max.",
                        "Langkah 2: Hitung\nf_s = 2 * $fMax = $fNyq Hz."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Laju sampling Nyquist adalah tepat dua kali frekuensi tertinggi sinyal.",
                        "Hint 2 (Langkah Pertama): Kalikan f_max dengan 2.",
                        "Hint 3 (Validasi): Dalam praktik engineering biasanya dipakai 5x-10x f_max, tetapi batas teoretis Nyquist tepat 2*f_max."
                    ),
                    oralEnglishHint = "By the Nyquist-Shannon sampling theorem, minimum sampling rate is twice the maximum signal frequency.",
                    examTag = "MIT 6.003 · DSP · Embedded IMU"
                )
            }
            2 -> {
                // FFT Frequency Bin Resolution: df = f_s / N
                val df = listOf(2, 4, 5, 10)[rng.nextInt(4)]
                val n = listOf(256, 512, 1024)[rng.nextInt(3)]
                val fs = df * n
                PracticeProblem(
                    id = "res_dsp2_fft_${fs}_$n",
                    nodeId = nodeId,
                    topicLabel = "Riset 7 · Lv 2 Resolusi Frekuensi FFT",
                    question = "Radar mengambil N = $n sampel pada laju sampling f_s = $fs Hz lalu menjalankan FFT. Berapakah resolusi frekuensi antar-bin delta_f = f_s / N (Hz)?",
                    expectedNumericAnswer = df.toDouble(),
                    firstPrincipleIntro = "Resolusi frekuensi FFT hanya ditentukan oleh total durasi jendela pengamatan T = N / f_s (delta_f = 1/T = f_s / N). Menambah sampel N memperhalus resolusi frekuensi, tetapi menambah latensi!",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Rumus Resolusi Bin FFT\ndelta_f = f_s / N.",
                        "Langkah 2: Substitusi\ndelta_f = $fs / $n = $df Hz."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Rentang frekuensi f_s dibagi rata ke dalam N bin FFT.",
                        "Hint 2 (Langkah Pertama): Bagi f_s dengan N.",
                        "Hint 3 (Validasi): Satuan hasilnya Hz per bin."
                    ),
                    oralEnglishHint = "FFT frequency bin spacing equals sampling rate f_s divided by FFT length N.",
                    examTag = "MIT 6.003 · Radar / Vibration DSP"
                )
            }
            3 -> {
                // Aliasing folded frequency: f_sig > f_s/2 => f_alias = |f_sig - f_s|
                val fs = 100
                val fSig = rng.nextInt(60, 95)
                val fAlias = fs - fSig
                PracticeProblem(
                    id = "res_dsp3_alias_$fSig",
                    nodeId = nodeId,
                    topicLabel = "Riset 7 · Lv 3 Tricky (Frekuensi Aliasing)",
                    question = "Sinyal sinus murni f = $fSig Hz disampel terlalu lambat pada f_s = $fs Hz (di bawah batas Nyquist ${2 * fSig} Hz). Pada frekuensi palsu berapa (Hz) sinyal ini muncul akibat aliasing?",
                    expectedNumericAnswer = fAlias.toDouble(),
                    firstPrincipleIntro = "Saat f_sig melewati frekuensi Nyquist (f_s / 2), spektrumnya terlipat balik seperti cermin ke dalam rentang [0, f_s/2]: f_alias = |f_sig - k*f_s|.",
                    solutionSteps = listOf(
                        "Langkah 1: Cek Frekuensi Nyquist\nf_Nyquist = $fs / 2 = 50 Hz. Karena $fSig Hz > 50 Hz, terjadi aliasing!",
                        "Langkah 2: Hitung Frekuensi Lipatan\nf_alias = |f_sig - f_s| = |$fSig - $fs| = $fAlias Hz."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Frekuensi di atas f_s/2 terlipat balik terhadap kelipatan terdekat f_s.",
                        "Hint 2 (Langkah Pertama): Hitung selisih absolut |f_sig - f_s|.",
                        "Hint 3 (Validasi): Hasil aliasing wajib berada di rentang [0, 50] Hz."
                    ),
                    oralEnglishHint = "Because $fSig Hz exceeds the 50 Hz Nyquist limit, it folds back to |f_sig - f_s| = $fAlias Hz.",
                    examTag = "MIT 6.003 · ASML Sensor DSP"
                )
            }
            else -> {
                // 1st-order Low-Pass Filter cutoff frequency f_c = 1 / (2*pi*R*C) -> RC = 1 / (2*pi*f_c) or discrete alpha = dt / (RC + dt)
                val dt = listOf(1, 2, 5)[rng.nextInt(3)] // ms
                val rc = dt * listOf(3, 4, 9)[rng.nextInt(3)] // ms -> alpha = dt / (rc + dt) = 0.25, 0.2, 0.1
                val alpha = round2(dt.toDouble() / (rc + dt).toDouble())
                PracticeProblem(
                    id = "res_dsp4_lpf_${dt}_$rc",
                    nodeId = nodeId,
                    topicLabel = "Riset 7 · Lv 4 Master (Koefisien Digital Low-Pass Filter)",
                    question = "Filter digital orde-1 (EMA / Low-Pass) untuk menghaluskan IMU memiliki perioda sampling dt = $dt ms dan konstanta waktu RC = $rc ms. Hitung koefisien smoothing alpha = dt / (RC + dt) (tulis desimal).",
                    expectedNumericAnswer = alpha,
                    firstPrincipleIntro = "Filter digital y[n] = alpha*x[n] + (1 - alpha)*y[n-1] adalah diskretisasi Backward-Euler dari rangkaian RC! Semakin kecil alpha, sinyal makin halus namun phase lag (keterlambatan) makin besar.",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Rumus Koefisien alpha\nalpha = dt / (RC + dt).",
                        "Langkah 2: Substitusi (satuan ms saling coret)\nalpha = $dt / ($rc + $dt) = $dt / ${rc + dt} = $alpha."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Koefisien alpha adalah rasio dt terhadap (RC + dt) dan selalu bernilai antara 0 dan 1.",
                        "Hint 2 (Langkah Pertama): Jumlahkan RC + dt di penyebut dulu.",
                        "Hint 3 (Validasi): Pastikan alpha < 1."
                    ),
                    oralEnglishHint = "Compute the discrete low-pass coefficient alpha = dt / (RC + dt).",
                    examTag = "MIT 6.003 · Embedded Filter · ASML"
                )
            }
        }
    }

    // 8. Embedded Systems, Modern C++ & RTOS
    private fun genEmbeddedCpp(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                val freq = listOf(20, 25, 40, 50, 100, 200, 250, 500, 1000)[rng.nextInt(9)]
                val periodMs = 1000.0 / freq
                PracticeProblem(
                    id = "res_emb1_rtos_$freq",
                    nodeId = nodeId,
                    topicLabel = "Riset 8 · Lv 1 Budget Waktu Loop RTOS",
                    question = "Control loop drone di RTOS berjalan deterministik pada frekuensi $freq Hz. Berapa budget waktu maksimum per iterasi (dalam milidetik, ms) agar tidak terjadi deadline miss?",
                    expectedNumericAnswer = periodMs,
                    firstPrincipleIntro = "Di sistem real-time (Waymo/Anduril/STM32), terlambat 1 ms bisa membuat drone jatuh. Budget waktu per siklus selalu T = 1000 ms / f(Hz).",
                    solutionSteps = listOf(
                        "Langkah 1: Konversi Frekuensi ke Periode (ms)\nT = 1 / f detik = 1000 / f ms.",
                        "Langkah 2: Hitung\nT = 1000 / $freq = $periodMs ms."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Periode adalah kebalikan frekuensi; kalikan 1000 untuk mengubah detik ke milidetik.",
                        "Hint 2 (Langkah Pertama): Hitung 1000 / $freq.",
                        "Hint 3 (Validasi): Frekuensi lebih tinggi berarti budget waktu makin sempit."
                    ),
                    oralEnglishHint = "The real-time loop period in milliseconds is 1000 divided by the frequency in Hertz.",
                    examTag = "Embedded RTOS · Waymo · Anduril"
                )
            }
            2 -> {
                // PWM average voltage = duty * Vcc
                val vcc = listOf(5, 12, 24)[rng.nextInt(3)]
                val dutyPct = listOf(25, 50, 75)[rng.nextInt(3)]
                val vAvg = vcc * (dutyPct / 100.0)
                PracticeProblem(
                    id = "res_emb2_pwm_${vcc}_$dutyPct",
                    nodeId = nodeId,
                    topicLabel = "Riset 8 · Lv 2 PWM Motor Drive",
                    question = "Driver motor H-Bridge bertegangan suplai V_cc = $vcc V dikendalikan sinyal PWM dengan duty cycle $dutyPct%. Berapa tegangan efektif rata-rata yang diterima motor (Volt)?",
                    expectedNumericAnswer = vAvg,
                    firstPrincipleIntro = "PWM mengontrol daya motor secara efisien tanpa resistor pembuang panas: dengan menyalakan-mematikan sakelar MOSFET sangat cepat, motor merasakan rata-rata tegangan V_avg = Duty * V_cc.",
                    solutionSteps = listOf(
                        "Langkah 1: Ubah Duty Cycle ke Desimal\n$dutyPct% = ${dutyPct / 100.0}.",
                        "Langkah 2: Hitung Tegangan Rata-Rata\nV_avg = ${dutyPct / 100.0} * $vcc = $vAvg Volt."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Tegangan efektif PWM sebanding lurus dengan persentase duty cycle.",
                        "Hint 2 (Langkah Pertama): Kalikan V_cc dengan (duty / 100).",
                        "Hint 3 (Validasi): Hasil wajib berada antara 0 dan $vcc Volt."
                    ),
                    oralEnglishHint = "Average PWM voltage equals supply voltage multiplied by the fractional duty cycle.",
                    examTag = "STM32 / ESP32 · Embedded Control"
                )
            }
            3 -> {
                // N-bit ADC quantization levels (2^N) - 7 distinct resolutions
                val bits = listOf(6, 7, 8, 9, 10, 11, 12)[rng.nextInt(7)]
                val levels = 1 shl bits
                PracticeProblem(
                    id = "res_emb3_adc_$bits",
                    nodeId = nodeId,
                    topicLabel = "Riset 8 · Lv 3 Resolusi Kuantisasi ADC",
                    question = "Mikrokontroler STM32 memakai ADC $bits-bit untuk membaca sensor analog. Berapa jumlah total level kuantisasi diskret (2^N) yang dapat direpresentasikan ADC tersebut?",
                    expectedNumericAnswer = levels.toDouble(),
                    firstPrincipleIntro = "ADC mengubah tegangan analog kontinu menjadi bilangan bulat N-bit (0 sampai 2^N - 1), total tepat 2^N level diskret. Makin tinggi bit, makin kecil quantization noise.",
                    solutionSteps = listOf(
                        "Langkah 1: Terapkan Rumus Level Biner\nTotal level = 2^N = 2^$bits = $levels level (nilai 0 sampai ${levels - 1})."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Setiap bit menggandakan jumlah tingkat kuantisasi (2^N).",
                        "Hint 2 (Langkah Pertama): Hitung 2^$bits.",
                        "Hint 3 (Validasi): Ingat 2^8 = 256, 2^10 = 1024, 2^12 = 4096."
                    ),
                    oralEnglishHint = "An N-bit ADC provides 2^N discrete quantization levels.",
                    examTag = "Embedded C++ · Sensor Interfacing"
                )
            }
            else -> {
                // C++ Struct Memory Alignment / Padding (size of struct { char a; int b; char c; } = 12 bytes!)
                val count = rng.nextInt(2, 6)
                val bytes = count * 12 // each struct { uint8_t id; float val; uint8_t flag; } = 12 bytes with 4-byte alignment
                PracticeProblem(
                    id = "res_emb4_align_$count",
                    nodeId = nodeId,
                    topicLabel = "Riset 8 · Lv 4 Master (C++ Struct Padding & Cache)",
                    question = "Di C++ 64-bit, struct SensorPacket { uint8_t id; float val; uint8_t flag; }; memakan 12 byte (bukan 6 byte!) karena 4-byte alignment padding. Berapa total byte untuk array berisi $count buah SensorPacket berurutan di RAM?",
                    expectedNumericAnswer = bytes.toDouble(),
                    firstPrincipleIntro = "Di firmware robotika & CUDA, memahami struct alignment & padding sangat krusial untuk performa cache L1 dan DMA! Urutan {float, uint8_t, uint8_t} hanya butuh 8 byte, sedangkan {uint8_t, float, uint8_t} membengkak jadi 12 byte.",
                    solutionSteps = listOf(
                        "Langkah 1: Verifikasi Ukuran 1 Struct\nuint8_t (1B) + 3B padding + float (4B) + uint8_t (1B) + 3B tail padding = 12 byte.",
                        "Langkah 2: Hitung Total Array\n$count * 12 = $bytes byte."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Kompiler menyisipkan padding agar tipe 4-byte (float) berada di alamat kelipatan 4, dan total ukuran struct kelipatan 4.",
                        "Hint 2 (Langkah Pertama): Kalikan 12 byte dengan jumlah elemen array $count.",
                        "Hint 3 (Validasi): Jangan memakai 6 byte (itu ukuran tanpa alignment!)."
                    ),
                    oralEnglishHint = "With 4-byte alignment padding, each struct occupies 12 bytes, so $count elements occupy ${count * 12} bytes.",
                    examTag = "Modern C++20 · Waymo · NVIDIA",
                    trapDiagnostics = listOf((count * 6).toDouble() to "Kamu mengabaikan struct padding! Karena 4-byte alignment, tiap struct berukuran 12 byte, bukan 6 byte.")
                )
            }
        }
    }

    // 9. Modern Control (State-Space, LQR, MPC) & Kalman Filter (EKF/UKF)
    private fun genControlKalman(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                // 1D Kalman Gain K = P / (P + R) - 8 clean distinct (P, R) pairs
                val pairs = listOf(
                    3 to 1, 6 to 4, 8 to 2, 9 to 1,
                    1 to 3, 2 to 3, 4 to 1, 7 to 3
                )
                val (p, r) = pairs[rng.nextInt(pairs.size)]
                val k = round2(p.toDouble() / (p + r).toDouble())
                PracticeProblem(
                    id = "res_kf1_gain_${p}_$r",
                    nodeId = nodeId,
                    topicLabel = "Riset 9 · Lv 1 Kalman Gain (K = P / (P + R))",
                    question = "Pada 1D Kalman Filter, variansi prediksi model P = $p dan variansi noise sensor R = $r. Hitung nilai Kalman Gain K (tulis desimal, mis. 0.75).",
                    expectedNumericAnswer = k,
                    firstPrincipleIntro = "Kalman Gain K adalah bobot kepercayaan optimal antara prediksi fisika vs pengukuran sensor: jika sensor sangat bersih (R kecil), K mendekati 1 (percaya sensor); jika sensor bising (R besar), K mendekati 0 (percaya model).",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Rumus Kalman Gain 1D\nK = P / (P + R).",
                        "Langkah 2: Substitusi\nK = $p / ($p + $r) = $p / ${p + r} = $k.",
                        "Langkah 3: Validasi\nNilai K wajib di rentang [0, 1]. Karena R < P, K > 0.5 (lebih percaya sensor)."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Kalman Gain adalah rasio ketidakpastian prediksi (P) terhadap total ketidakpastian (P + R).",
                        "Hint 2 (Langkah Pertama): Hitung P / (P + R).",
                        "Hint 3 (Validasi): Nilai K selalu antara 0 dan 1."
                    ),
                    oralEnglishHint = "The 1D Kalman gain is K = P / (P + R), weighting prediction uncertainty against total uncertainty.",
                    examTag = "Kalman Filter · Waymo · ASML · Anduril"
                )
            }
            2 -> {
                // 1D Kalman State Update: x_post = x_prior + K * (z - x_prior)
                val xPrior = rng.nextInt(10, 21)
                val z = xPrior + listOf(4, 8, 10)[rng.nextInt(3)]
                val k = 0.5
                val xPost = xPrior + k * (z - xPrior)
                PracticeProblem(
                    id = "res_kf2_upd_${xPrior}_$z",
                    nodeId = nodeId,
                    topicLabel = "Riset 9 · Lv 2 Update State Kalman Filter",
                    question = "Prediksi posisi drone x_prior = $xPrior m, pengukuran sensor z = $z m, dan Kalman Gain K = 0.5. Hitung estimasi posisi posterior x_post (meter).",
                    expectedNumericAnswer = xPost,
                    firstPrincipleIntro = "Inti semua estimator state (Kalman, EKF, Particle): Estimasi Baru = Prediksi + Gain * Inovasi (selisih pengukuran terhadap prediksi: z - x_prior).",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Inovasi (Residual Sensor)\ny = z - x_prior = $z - $xPrior = ${z - xPrior} m.",
                        "Langkah 2: Update State Posterior\nx_post = x_prior + K * y = $xPrior + 0.5 * ${z - xPrior} = $xPost m."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Koreksi prediksi dengan menambahkan K dikali inovasi (z - x_prior).",
                        "Hint 2 (Langkah Pertama): Hitung selisih (z - x_prior) dulu.",
                        "Hint 3 (Validasi): Hasil posterior wajib berada di antara x_prior ($xPrior) dan z ($z)."
                    ),
                    oralEnglishHint = "Add the Kalman gain times the measurement innovation (z - x_prior) to the prior state.",
                    examTag = "Kalman Filter · Robotics Control"
                )
            }
            3 -> {
                // Posterior covariance update: P_post = (1 - K) * P
                val p = listOf(10, 20, 40)[rng.nextInt(3)]
                val k = listOf(0.25, 0.5, 0.75)[rng.nextInt(3)]
                val pPost = (1.0 - k) * p
                PracticeProblem(
                    id = "res_kf3_cov_${p}_${(k * 100).toInt()}",
                    nodeId = nodeId,
                    topicLabel = "Riset 9 · Lv 3 Update Kovariansi Kalman",
                    question = "Setelah menerima pengukuran baru dengan Kalman Gain K = $k dari variansi prior P = $p, berapakah variansi posterior P_post = (1 - K) * P?",
                    expectedNumericAnswer = pPost,
                    firstPrincipleIntro = "Setiap pengukuran baru menyusutkan ketidakpastian state sebesar faktor (1 - K): P_post = (1 - K)*P. Jika P_post dihitung salah (mis. K*P), filter akan salah mengira dirinya makin tidak yakin saat sensor makin akurat!",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Rumus Kovariansi Posterior\nP_post = (1 - K) * P.",
                        "Langkah 2: Substitusi\nP_post = (1 - $k) * $p = ${round2(1.0 - k)} * $p = $pPost."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Makin besar K (makin percaya sensor akurat), makin KECIL sisa ketidakpastian P_post.",
                        "Hint 2 (Langkah Pertama): Hitung (1 - $k) dulu lalu kalikan dengan $p.",
                        "Hint 3 (Validasi): P_post wajib lebih kecil dari P = $p."
                    ),
                    oralEnglishHint = "The posterior covariance shrinks by (1 - K), yielding P_post = (1 - K) * P.",
                    examTag = "Kalman Filter · ASML · Waymo",
                    trapDiagnostics = listOf((k * p) to "Kamu menghitung K*P! Rumus kovariansi posterior adalah (1 - K)*P.")
                )
            }
            else -> {
                // Discrete-time State-Space Stability: x[k+1] = (a - b*K)*x[k] -> pole |a - b*K| < 1
                // Given a = 1.4 (unstable open-loop!), b = 0.5, find minimum integer K such that closed-loop pole a - b*K = 0 (deadbeat!)
                val b = 0.5
                val targetK = rng.nextInt(2, 6)
                val a = round2(b * targetK) // deadbeat pole at 0 => K = a / b = targetK!
                PracticeProblem(
                    id = "res_kf4_deadbeat_$targetK",
                    nodeId = nodeId,
                    topicLabel = "Riset 9 · Lv 4 Master (State-Feedback Pole Placement)",
                    question = "Sistem diskret x[k+1] = ${a}*x[k] + ${b}*u[k] dikendalikan state feedback u[k] = -K*x[k]. Berapakah gain K untuk Deadbeat Control (menempatkan pole tertutup tepat di 0 agar error nol dalam 1 langkah)?",
                    expectedNumericAnswer = targetK.toDouble(),
                    firstPrincipleIntro = "Inilah prinsip inti State-Space & Pole Placement (LQR/MPC): dengan umpan balik u = -Kx, matriks dinamika berubah menjadi (A - BK), sehingga kita bisa memindahkan pole tak stabil (|a| > 1) tepat ke dalam lingkaran satuan!",
                    solutionSteps = listOf(
                        "Langkah 1: Substitusi u[k] = -K*x[k]\nx[k+1] = ($a - ${b}K) * x[k].",
                        "Langkah 2: Syarat Deadbeat Pole = 0\n$a - ${b}K = 0 => ${b}K = $a => K = $a / $b = $targetK.",
                        "Langkah 3: Validasi\nDengan K = $targetK, x[k+1] = 0*x[k] = 0 tepat dalam 1 siklus!"
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Masukkan u = -Kx ke persamaan state untuk mendapat pole tertutup (a - bK).",
                        "Hint 2 (Langkah Pertama): Set (a - bK) = 0 lalu isolasi K.",
                        "Hint 3 (Validasi): Cek apakah a - b*K tepat menghasilkan 0."
                    ),
                    oralEnglishHint = "Substitute u = -K*x and set the closed-loop eigenvalue (a - b*K) equal to 0 for deadbeat convergence.",
                    examTag = "State-Space Control · ASML · Waymo"
                )
            }
        }
    }

    // 10. GPU Architecture, CUDA & TensorRT (NVIDIA Research)
    private fun genCudaGpu(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                val threads = listOf(64, 96, 100, 128, 150, 192, 200, 256, 300, 384)[rng.nextInt(10)]
                val warps = ceil(threads / 32.0).toInt()
                PracticeProblem(
                    id = "res_cu1_warp_$threads",
                    nodeId = nodeId,
                    topicLabel = "Riset 10 · Lv 1 CUDA Warp Scheduling (NVIDIA)",
                    question = "Satu block CUDA meluncurkan $threads thread pada GPU NVIDIA (1 warp = 32 thread). Berapa jumlah warp penuh yang dialokasikan hardware SM untuk block tersebut?",
                    expectedNumericAnswer = warps.toDouble(),
                    firstPrincipleIntro = "Di arsitektur GPU NVIDIA (SIMT), thread tidak pernah dieksekusi satuan melainkan per grup 32 thread bernama Warp. Jika jumlah thread bukan kelipatan 32, warp terakhir tetap dialokasikan penuh (thread sisanya idle / buang performa!).",
                    solutionSteps = listOf(
                        "Langkah 1: Gunakan Pembulatan Ke Atas (Ceiling)\nJumlah warp = ceil($threads / 32).",
                        "Langkah 2: Hitung\n$threads / 32 = ${round2(threads / 32.0)} => dibulatkan ke atas menjadi $warps warp."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Hardware GPU selalu mengalokasikan kelipatan 32 thread (pembulatan ke atas / ceil).",
                        "Hint 2 (Langkah Pertama): Bagi $threads dengan 32 lalu bulatkan ke atas.",
                        "Hint 3 (Validasi): Pastikan warps * 32 >= $threads."
                    ),
                    oralEnglishHint = "NVIDIA GPUs schedule threads in warps of 32, so divide by 32 and take the ceiling.",
                    examTag = "NVIDIA CUDA · GPU Architecture"
                )
            }
            2 -> {
                // FP32 -> INT8 memory reduction (4 bytes -> 1 byte = 4x smaller)
                val paramsMillions = rng.nextInt(10, 60) * 2
                val mbInt8 = paramsMillions // 1M params * 1 byte = 1 MB
                PracticeProblem(
                    id = "res_cu2_int8_$paramsMillions",
                    nodeId = nodeId,
                    topicLabel = "Riset 10 · Lv 2 Kuantisasi TensorRT INT8",
                    question = "Model persepsi 3D memiliki $paramsMillions juta parameter (FP32 = 4 byte/param = ${paramsMillions * 4} MB). Setelah dikuantisasi ke TensorRT INT8 (1 byte/param), berapa ukuran bobotnya (MB)?",
                    expectedNumericAnswer = mbInt8.toDouble(),
                    firstPrincipleIntro = "Di mobil otonom & drone (Jetson Orin), bottleneck utama sering bukan komputasi melainkan bandwidth memori! Kuantisasi FP32 (4B) -> FP16 (2B) -> INT8 (1B) memangkas jejak memori hingga 4x lipat.",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Rasio Byte\nINT8 memakai 1 byte per parameter (1/4 dari FP32).",
                        "Langkah 2: Hitung Ukuran\n$paramsMillions juta * 1 byte = $mbInt8 MB."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): INT8 menggunakan tepat 8 bit = 1 byte per parameter.",
                        "Hint 2 (Langkah Pertama): Bagi ukuran FP32 dengan 4 (atau kalikan jumlah juta parameter dengan 1 byte).",
                        "Hint 3 (Validasi): Hasil harus tepat 1/4 dari ukuran FP32."
                    ),
                    oralEnglishHint = "INT8 uses 1 byte per parameter instead of 4 bytes for FP32, cutting model weight memory by 4x.",
                    examTag = "NVIDIA TensorRT · Edge AI"
                )
            }
            3 -> {
                // Roofline Arithmetic Intensity AI = FLOPs / Bytes
                val bytes = listOf(4, 8, 16)[rng.nextInt(3)]
                val ai = rng.nextInt(2, 12)
                val flops = bytes * ai
                PracticeProblem(
                    id = "res_cu3_roof_${flops}_$bytes",
                    nodeId = nodeId,
                    topicLabel = "Riset 10 · Lv 3 Roofline Arithmetic Intensity",
                    question = "Sebuah kernel CUDA melakukan $flops FLOP untuk setiap $bytes Byte data yang dipindahkan dari DRAM. Hitung Arithmetic Intensity (FLOP/Byte) kernel tersebut.",
                    expectedNumericAnswer = ai.toDouble(),
                    firstPrincipleIntro = "Model Roofline menentukan apakah kernel GPU kamu terbatas oleh memori (Memory-Bound, AI rendah -> optimasi shared memory/fusion!) atau terbatas oleh ALU (Compute-Bound, AI tinggi -> pakai Tensor Cores!).",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Definisi Arithmetic Intensity\nAI = Total FLOP / Total Bytes dipindahkan.",
                        "Langkah 2: Hitung\nAI = $flops / $bytes = $ai FLOP/Byte."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Arithmetic Intensity mengukur berapa operasi hitung yang dilakukan per 1 byte transfer memori.",
                        "Hint 2 (Langkah Pertama): Bagi $flops dengan $bytes.",
                        "Hint 3 (Validasi): Satuan adalah FLOP/Byte."
                    ),
                    oralEnglishHint = "Divide total FLOPs by total DRAM bytes transferred to get Roofline arithmetic intensity.",
                    examTag = "NVIDIA Research · HPC Roofline"
                )
            }
            else -> {
                // Amdahl's Law Speedup: S = 1 / ((1 - p) + p/N) -> pick p = 0.8, N = 4 => 1 / (0.2 + 0.2) = 2.5x!
                val (p, n, ans) = listOf(
                    Triple(0.8, 4, 2.5),
                    Triple(0.75, 3, 2.0),
                    Triple(0.9, 9, 5.0),
                    Triple(0.5, 2, 1.33)
                )[rng.nextInt(4)]
                PracticeProblem(
                    id = "res_cu4_amdahl_${(p * 100).toInt()}_$n",
                    nodeId = nodeId,
                    topicLabel = "Riset 10 · Lv 4 Master (Hukum Amdahl Paralelisasi)",
                    question = "Dalam pipeline persepsi, proporsi p = $p (${(p * 100).toInt()}%) dapat diparalelkan di GPU dengan akselerasi N = ${n}x, sedangkan sisanya (${((1 - p) * 100).toInt()}%) tetap serial di CPU. Hitung total speedup sistem menurut Hukum Amdahl (tulis desimal, mis. 2.5).",
                    expectedNumericAnswer = ans,
                    firstPrincipleIntro = "Hukum Amdahl adalah realita keras HPC: bagian serial kecil (1 - p) membatasi total speedup seberapa pun cepat GPU-mu! Karena itu engineer NVIDIA/Waymo menghilangkan bottleneck serial CPU.",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Hukum Amdahl\nSpeedup S = 1 / ((1 - p) + p / N).",
                        "Langkah 2: Substitusi p = $p dan N = $n\nPenyebut = ${round2(1.0 - p)} + ${round2(p / n)} = ${round2((1.0 - p) + p / n)}.",
                        "Langkah 3: Hitung Speedup\nS = 1 / ${round2((1.0 - p) + p / n)} = $ans kali."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Waktu baru adalah gabungan bagian serial (1 - p) ditambah bagian paralel yang dipercepat (p / N).",
                        "Hint 2 (Langkah Pertama): Hitung (1 - p) + p/N dulu, lalu ambil kebalikannya 1 / (...).",
                        "Hint 3 (Validasi): Total speedup SELALU lebih kecil dari N = $n."
                    ),
                    oralEnglishHint = "Apply Amdahl's law: total speedup equals 1 divided by ((1 - p) + p / N).",
                    examTag = "NVIDIA HPC · Systems Engineering"
                )
            }
        }
    }

    // 11. Computer Vision, Multi-View Geometry & Epipolar Algebra
    private fun genComputerVision(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                // Pinhole camera projection u = f * X / Z
                val f = listOf(400, 500, 600, 800)[rng.nextInt(4)]
                val Z = listOf(4, 5, 8, 10)[rng.nextInt(4)]
                val X = rng.nextInt(1, 5)
                val u = (f * X).toDouble() / Z.toDouble()
                PracticeProblem(
                    id = "res_cv1_pin_${f}_${X}_$Z",
                    nodeId = nodeId,
                    topicLabel = "Riset 11 · Lv 1 Proyeksi Pinhole Camera",
                    question = "Kamera dengan focal length f = $f piksel melihat objek pada posisi 3D (X = $X m, Z = $Z m) dari pusat kamera. Hitung proyeksi koordinat horizontal u = f * X / Z (dalam piksel dari pusat optik).",
                    expectedNumericAnswer = u,
                    firstPrincipleIntro = "Model Pinhole adalah fondasi seluruh 3D Computer Vision (SLAM, NeRF, kamera mobil otonom): segitiga sebangun antara dunia 3D (X, Z) dan bidang gambar (u, f) memberi u / f = X / Z.",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Persamaan Segitiga Sebangun Pinhole\nu = f * (X / Z).",
                        "Langkah 2: Substitusi (satuan meter X dan Z saling coret!)\nu = $f * ($X / $Z) = $u piksel."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Objek makin jauh (Z makin besar) tampak makin dekat ke pusat gambar.",
                        "Hint 2 (Langkah Pertama): Hitung u = (f * X) / Z.",
                        "Hint 3 (Validasi): Satuan meter di X dan Z saling meniadakan, menyisakan piksel."
                    ),
                    oralEnglishHint = "By similar triangles in the pinhole camera model, pixel offset u = f * X / Z.",
                    examTag = "Computer Vision · Waymo · OpenCV"
                )
            }
            2 -> {
                // Stereo Vision Depth Z = f * B / d
                val f = listOf(500, 600, 800)[rng.nextInt(3)]
                val B = listOf(0.2, 0.5)[rng.nextInt(2)]
                val d = listOf(10, 20, 25, 40)[rng.nextInt(4)]
                val Z = (f * B) / d.toDouble()
                PracticeProblem(
                    id = "res_cv2_stereo_${f}_${(B * 10).toInt()}_$d",
                    nodeId = nodeId,
                    topicLabel = "Riset 11 · Lv 2 Stereo Vision Depth (Z = fB/d)",
                    question = "Kamera stereo memiliki focal length f = $f px dan baseline jarak antar-kamera B = $B m. Jika sebuah objek terukur memiliki disparitas d = $d piksel, hitung kedalaman Z objek tersebut (meter).",
                    expectedNumericAnswer = Z,
                    firstPrincipleIntro = "Seperti dua mata manusia, kamera stereo menaksir kedalaman lewat pergeseran posisi (disparitas d): makin dekat objek, makin besar disparitasnya (Z = f*B / d). Error kedalaman tumbuh kuadratik terhadap jarak!",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Rumus Triangulasi Stereo\nZ = (f * B) / d.",
                        "Langkah 2: Substitusi (satuan px saling coret, tersisa meter!)\nZ = ($f * $B) / $d = ${f * B} / $d = $Z meter."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Kedalaman berbanding terbalik dengan disparitas piksel d.",
                        "Hint 2 (Langkah Pertama): Kalikan f dengan B lalu bagi dengan d.",
                        "Hint 3 (Validasi): Cek satuan: (px * m) / px = meter."
                    ),
                    oralEnglishHint = "Stereo triangulation gives depth Z = focal_length * baseline / disparity.",
                    examTag = "Multi-View Geometry · Waymo · Robotics"
                )
            }
            3 -> {
                // IoU (Intersection over Union) for Object Detection - 7 clean distinct values
                val cleanInter = listOf(20, 40, 50, 60, 75, 80, 90)[rng.nextInt(7)]
                val cleanUnion = 200 - cleanInter
                val iou = round2(cleanInter.toDouble() / cleanUnion.toDouble())
                PracticeProblem(
                    id = "res_cv3_iou_$cleanInter",
                    nodeId = nodeId,
                    topicLabel = "Riset 11 · Lv 3 Metrik IoU Object Detection",
                    question = "Bounding box prediksi dan ground-truth masing-masing seluas 100 px^2 dengan luas irisan (Intersection) = $cleanInter px^2. Hitung nilai IoU = Intersection / Union (tulis desimal 2 angka).",
                    expectedNumericAnswer = iou,
                    firstPrincipleIntro = "IoU adalah standar universal evaluasi deteksi objek (YOLO, Waymo 3D, COCO mAP). Jebakan umum: memakai Union = AreaA + AreaB (lupa mengurangi irisan yang terhitung dua kali!).",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Union dengan Inklusi-Eksklusi\nUnion = AreaA + AreaB - Intersection = 100 + 100 - $cleanInter = $cleanUnion.",
                        "Langkah 2: Hitung IoU\nIoU = $cleanInter / $cleanUnion = $iou."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Union = AreaA + AreaB - Intersection (jangan hitung irisan dua kali!).",
                        "Hint 2 (Langkah Pertama): Hitung Union = 200 - $cleanInter dulu.",
                        "Hint 3 (Validasi): IoU selalu berada di rentang [0, 1]."
                    ),
                    oralEnglishHint = "Compute union as AreaA + AreaB - Intersection, then divide Intersection by Union.",
                    examTag = "Computer Vision · COCO / Waymo mAP",
                    trapDiagnostics = listOf(round2(cleanInter / 200.0) to "Lupa mengurangi irisan pada Union! Union = AreaA + AreaB - Intersection = $cleanUnion, bukan 200.")
                )
            }
            else -> {
                // Minimum point correspondences for Homography (4) vs Fundamental Matrix (7/8) -> DOF check
                val pairs = rng.nextInt(4, 9)
                val eqs = pairs * 2 // each 2D point correspondence gives 2 linear equations for DLT Homography
                PracticeProblem(
                    id = "res_cv4_homog_$pairs",
                    nodeId = nodeId,
                    topicLabel = "Riset 11 · Lv 4 Master (Homography DLT DOF)",
                    question = "Matriks Homography 3x3 (skala bebas -> 8 DOF) diestimasi dengan algoritma DLT. Setiap 1 pasang titik korespondensi 2D menghasilkan 2 persamaan linear. Berapa jumlah persamaan linear yang didapat dari $pairs pasang titik fitur?",
                    expectedNumericAnswer = eqs.toDouble(),
                    firstPrincipleIntro = "Estimasi Homography (stitching, AR, proyeksi jalan BEV) punya 8 derajat kebebasan (9 elemen dikurangi 1 skala). Karena tiap titik memberi 2 persamaan (x dan y), minimal dibutuhkan 4 titik non-kolinear!",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Total Persamaan DLT\nTotal persamaan = jumlah pasang titik * 2 = $pairs * 2 = $eqs persamaan.",
                        "Langkah 2: Validasi Syarat Solusi\nKarena $eqs >= 8 (8 DOF Homography), sistem dapat diselesaikan via SVD (least squares)."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Setiap titik 2D (u, v) menyumbang 2 baris persamaan ke matriks DLT.",
                        "Hint 2 (Langkah Pertama): Kalikan jumlah pasang titik dengan 2.",
                        "Hint 3 (Validasi): Minimal 4 titik = 8 persamaan untuk 8 DOF."
                    ),
                    oralEnglishHint = "Each 2D point pair yields 2 linear DLT equations, giving 2 * $pairs equations total.",
                    examTag = "Multi-View Geometry · Hartley & Zisserman"
                )
            }
        }
    }

    // 12. ROS2, SLAM & Motion Planning
    private fun genRos2Slam(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                // Differential-drive wheel odometry: d = (d_L + d_R) / 2
                val dL = rng.nextInt(4, 15) * 2
                val dR = rng.nextInt(4, 15) * 2
                val dCenter = (dL + dR) / 2.0
                PracticeProblem(
                    id = "res_ros1_odom_${dL}_$dR",
                    nodeId = nodeId,
                    topicLabel = "Riset 12 · Lv 1 Odometri Differential Drive",
                    question = "Robot roda dua menempuh jarak roda kiri d_L = $dL cm dan roda kanan d_R = $dR cm. Berapa jarak tempuh pusat sumbu robot d_center (cm)?",
                    expectedNumericAnswer = dCenter,
                    firstPrincipleIntro = "Kinematika differential drive (TurtleBot, rover ROS2) adalah dasar navigasi: jarak pusat adalah rata-rata kedua roda (d_L + d_R)/2, sedangkan perubahan sudut hadap adalah (d_R - d_L)/L.",
                    solutionSteps = listOf(
                        "Langkah 1: Terapkan Persamaan Odometri Pusat\nd_center = (d_L + d_R) / 2.",
                        "Langkah 2: Hitung\nd_center = ($dL + $dR) / 2 = $dCenter cm."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Pusat robot berada tepat di tengah poros, sehingga perpindahannya adalah rata-rata roda kiri & kanan.",
                        "Hint 2 (Langkah Pertama): Jumlahkan d_L + d_R lalu bagi 2.",
                        "Hint 3 (Validasi): Nilai harus berada di antara d_L dan d_R."
                    ),
                    oralEnglishHint = "Center displacement of a differential drive robot equals the average of left and right wheel displacements.",
                    examTag = "ROS2 · Mobile Robotics"
                )
            }
            2 -> {
                // A* Search f(n) = g(n) + h(n) with Manhattan heuristic
                val gCost = rng.nextInt(5, 16)
                val dx = rng.nextInt(2, 9)
                val dy = rng.nextInt(2, 9)
                val fCost = gCost + dx + dy
                PracticeProblem(
                    id = "res_ros2_astar_${gCost}_${dx}_$dy",
                    nodeId = nodeId,
                    topicLabel = "Riset 12 · Lv 2 Algoritma Path Planning A*",
                    question = "Pada grid planning 4-arah, node N memiliki biaya tempuh dari start g(N) = $gCost dan berjarak (dx = $dx, dy = $dy) dari goal. Dengan heuristik Manhattan h(N) = |dx| + |dy|, hitung skor prioritas A* f(N) = g(N) + h(N).",
                    expectedNumericAnswer = fCost.toDouble(),
                    firstPrincipleIntro = "A* menjamin jalur TERPENDEK selama heuristik h(N) bersifat admissible (tidak pernah melebih-lebihkan jarak nyata). Di grid 4-arah, jarak Manhattan adalah heuristik admissible yang tepat.",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Heuristik Manhattan\nh(N) = $dx + $dy = ${dx + dy}.",
                        "Langkah 2: Jumlahkan Biaya Total A*\nf(N) = g(N) + h(N) = $gCost + ${dx + dy} = $fCost."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): A* menyeimbangkan jarak yang sudah ditempuh g(N) ditambah estimasi sisa jarak h(N).",
                        "Hint 2 (Langkah Pertama): Hitung h(N) = dx + dy dulu lalu tambahkan g(N).",
                        "Hint 3 (Validasi): f(N) selalu >= g(N)."
                    ),
                    oralEnglishHint = "Compute Manhattan heuristic dx + dy and add it to the path cost g(N) to get f(N).",
                    examTag = "ROS2 Nav2 · Motion Planning"
                )
            }
            3 -> {
                // 2D SE(2) Rigid Transform: rotate 90 deg CCW (x, y) -> (-y, x) then translate (tx, ty)
                val x = rng.nextInt(2, 8)
                val y = rng.nextInt(2, 8)
                val tx = rng.nextInt(1, 7)
                // After 90 deg CCW rotation: x' = -y + tx
                val xWorld = -y + tx
                PracticeProblem(
                    id = "res_ros3_se2_${x}_${y}_$tx",
                    nodeId = nodeId,
                    topicLabel = "Riset 12 · Lv 3 Transformasi TF2 / SE(2)",
                    question = "Sensor LiDAR mendeteksi titik lokal p = ($x, $y). Jika robot berotasi +90 deg berlawanan jarum jam (x_rot = -y, y_rot = x) lalu berada di posisi translasi t_x = $tx, berapakah koordinat global x_world titik tersebut?",
                    expectedNumericAnswer = xWorld.toDouble(),
                    firstPrincipleIntro = "Di ROS2 TF2 dan SLAM (SE(2)/SE(3)), urutan transformasi SANGAT penting: rotasi titik di frame lokal dulu (R*p), BARU tambahkan translasi posisi robot (+ t)! Membalik urutan memberi hasil salah.",
                    solutionSteps = listOf(
                        "Langkah 1: Rotasikan Titik Lokal +90 deg CCW\nx_rot = x*cos(90) - y*sin(90) = -$y.",
                        "Langkah 2: Tambahkan Translasi Robot t_x\nx_world = x_rot + t_x = -$y + $tx = $xWorld."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Transformasi rigid selalu p_world = R * p_local + t (rotasi dulu, baru translasi).",
                        "Hint 2 (Langkah Pertama): Rotasi +90 deg mengubah komponen x menjadi -y.",
                        "Hint 3 (Validasi): Hati-hati tanda minus pada -y!"
                    ),
                    oralEnglishHint = "Apply the 90-degree rotation first (x_rot = -y), then add the robot translation t_x.",
                    examTag = "ROS2 TF2 · Lie Group SE(2) · SLAM"
                )
            }
            else -> {
                // Loop Closure Pose-Graph: Degrees of freedom of 6-DOF SE(3) poses * N keyframes
                val nPoses = rng.nextInt(5, 16)
                val stateDim = nPoses * 6
                PracticeProblem(
                    id = "res_ros4_slam_$nPoses",
                    nodeId = nodeId,
                    topicLabel = "Riset 12 · Lv 4 Master (Dimensi Pose-Graph SLAM 3D)",
                    question = "Factor Graph 3D SLAM (GTSAM) mengoptimasi $nPoses keyframe pose robot dalam ruang SE(3) (masing-masing 3 translasi + 3 rotasi = 6 DOF). Berapa total dimensi vektor state yang dioptimasi solver Gauss-Newton?",
                    expectedNumericAnswer = stateDim.toDouble(),
                    firstPrincipleIntro = "Dalam Factor Graph SLAM modern (Waymo, ETH ASL, GTSAM), setiap keyframe 3D punya 6 derajat kebebasan di Lie algebra se(3). Ukuran matriks Hessian H adalah (6N x 6N), sparsity-lah yang membuatnya bisa jalan real-time!",
                    solutionSteps = listOf(
                        "Langkah 1: Identifikasi DOF per Keyframe SE(3)\n3 translasi (x, y, z) + 3 rotasi (roll, pitch, yaw) = 6 DOF.",
                        "Langkah 2: Hitung Total Dimensi State\nTotal = $nPoses * 6 = $stateDim variabel."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Satu pose benda tegar di ruang 3D (SE(3)) memiliki tepat 6 DOF.",
                        "Hint 2 (Langkah Pertama): Kalikan jumlah keyframe $nPoses dengan 6.",
                        "Hint 3 (Validasi): Total dimensi = 6N."
                    ),
                    oralEnglishHint = "Each 3D rigid pose in SE(3) has 6 degrees of freedom, so $nPoses keyframes yield ${nPoses * 6} state variables.",
                    examTag = "ETH ASL · GTSAM SLAM · Waymo"
                )
            }
        }
    }

    // 13. Deep Learning, Transformers & 3D Perception (Waymo / NVIDIA)
    private fun genDeepLearning3D(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                // Conv2D output size floor((W - K + 2P) / S) + 1 (10 distinct combinations)
                val W = listOf(16, 32, 48, 64, 128)[rng.nextInt(5)]
                val K = 3
                val P = 1
                val S = listOf(1, 2)[rng.nextInt(2)]
                val out = floor((W - K + 2 * P).toDouble() / S.toDouble()).toInt() + 1
                PracticeProblem(
                    id = "res_dl1_conv_${W}_$S",
                    nodeId = nodeId,
                    topicLabel = "Riset 13 · Lv 1 Dimensi Output Conv2D",
                    question = "Feature map berukuran W = $W melewati layer Conv2D dengan kernel K = $K, padding P = $P, dan stride S = $S. Berapakah dimensi spasial outputnya?",
                    expectedNumericAnswer = out.toDouble(),
                    firstPrincipleIntro = "Menghitung bentuk tensor (shape arithmetic) tanpa error adalah refleks harian peneliti Deep Learning: O = floor((W - K + 2P) / S) + 1.",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Rumus Dimensi Conv2D\nOut = floor((W - K + 2P) / S) + 1.",
                        "Langkah 2: Substitusi\nOut = floor(($W - $K + ${2 * P}) / $S) + 1 = floor(${W - K + 2 * P} / $S) + 1 = $out."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Padding P ditambahkan di KEDUA sisi (kiri & kanan -> +2P).",
                        "Hint 2 (Langkah Pertama): Hitung floor((W - K + 2P) / S) lalu jangan lupa + 1!",
                        "Hint 3 (Validasi): Dengan K=3, P=1, S=1 dimensi tetap W; dengan S=2 dimensi jadi W/2."
                    ),
                    oralEnglishHint = "Apply the Conv2D output formula floor((W - K + 2P) / S) + 1.",
                    examTag = "Stanford CS231n · Waymo Perception",
                    trapDiagnostics = listOf((out - 1).toDouble() to "Lupa menambahkan +1 di akhir rumus floor((W - K + 2P)/S) + 1!")
                )
            }
            2 -> {
                // Transformer Scaled Dot-Product Attention scaling factor sqrt(d_k) (8 distinct head dims)
                val sqrtDk = listOf(4, 5, 6, 8, 9, 10, 12, 16)[rng.nextInt(8)]
                val dk = sqrtDk * sqrtDk
                PracticeProblem(
                    id = "res_dl2_attn_$dk",
                    nodeId = nodeId,
                    topicLabel = "Riset 13 · Lv 2 Transformer Attention Scaling",
                    question = "Pada Multi-Head Attention (BEVFormer / ViT), dimensi per head adalah d_k = $dk. Berapakah faktor pembagi sqrt(d_k) yang digunakan sebelum Softmax agar gradien tidak vanish?",
                    expectedNumericAnswer = sqrtDk.toDouble(),
                    firstPrincipleIntro = "Kenapa Attention dibagi sqrt(d_k)? Jika komponen q dan k bervariansi 1, dot product q·k bervariansi d_k! Tanpa dibagi sqrt(d_k), nilai masuk Softmax meledak sehingga gradien mendekati 0 (vanishing gradient).",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Faktor Skala Attention\nAttention(Q, K, V) = softmax((Q K^T) / sqrt(d_k)) V.",
                        "Langkah 2: Hitung sqrt(d_k)\nsqrt($dk) = $sqrtDk."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Variansi dot product berdimensi d_k adalah d_k, sehingga simpangan bakunya adalah sqrt(d_k).",
                        "Hint 2 (Langkah Pertama): Ambil akar kuadrat dari d_k = $dk.",
                        "Hint 3 (Validasi): Cek bahwa $sqrtDk^2 = $dk."
                    ),
                    oralEnglishHint = "Divide dot-product logits by sqrt(d_k) to keep softmax input variance at unit scale.",
                    examTag = "Transformers · NVIDIA Research · Waymo"
                )
            }
            3 -> {
                // Vision Transformer (ViT) token count: (H/P) * (W/P) + 1 CLS token (7 distinct image sizes)
                val img = listOf(64, 96, 128, 160, 192, 224, 256)[rng.nextInt(7)]
                val patch = 16
                val patches = (img / patch) * (img / patch)
                val totalTokens = patches + 1
                PracticeProblem(
                    id = "res_dl3_vit_$img",
                    nodeId = nodeId,
                    topicLabel = "Riset 13 · Lv 3 Jumlah Token Vision Transformer (ViT)",
                    question = "Gambar persegi ${img}x${img} px dipecah Vision Transformer menjadi patch ukuran ${patch}x${patch} px lalu ditambah 1 [CLS] token. Berapa total token input ke Transformer Encoder?",
                    expectedNumericAnswer = totalTokens.toDouble(),
                    firstPrincipleIntro = "Kompleksitas self-attention adalah O(N^2) terhadap jumlah token N! Memahami hitungan token N = (H/P)*(W/P) + 1 langsung menentukan biaya VRAM dan latensi inferensi di mobil otonom.",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Jumlah Patch Spasial\n(${img}/${patch}) * (${img}/${patch}) = ${img / patch} * ${img / patch} = $patches patch.",
                        "Langkah 2: Tambahkan 1 [CLS] Token\nTotal token = $patches + 1 = $totalTokens."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Jumlah patch adalah kuadrat dari (ukuran gambar / ukuran patch).",
                        "Hint 2 (Langkah Pertama): Hitung (${img}/${patch})^2 dulu, lalu tambah 1 untuk token [CLS].",
                        "Hint 3 (Validasi): Jangan lupa token [CLS]!"
                    ),
                    oralEnglishHint = "Square (image_size / patch_size) to get patch tokens, then add 1 for the CLS token.",
                    examTag = "ViT / BEVFormer · NVIDIA Research",
                    trapDiagnostics = listOf(patches.toDouble() to "Lupa menambahkan 1 [CLS] token! Total token adalah $patches + 1 = $totalTokens.")
                )
            }
            else -> {
                // 3D BEV Voxel Grid size: (X_range / res) * (Y_range / res)
                val range = listOf(40, 60, 80, 100)[rng.nextInt(4)]
                val res = listOf(0.5, 1.0)[rng.nextInt(2)]
                val side = (range / res).toInt()
                val cells = side * side
                PracticeProblem(
                    id = "res_dl4_bev_${range}_${(res * 10).toInt()}",
                    nodeId = nodeId,
                    topicLabel = "Riset 13 · Lv 4 Master (Resolusi Grid BEV 3D)",
                    question = "Persepsi Bird's-Eye View (BEV) mencakup area ${range}m x ${range}m di sekitar kendaraan dengan resolusi grid $res meter/sel. Berapakah total jumlah sel grid BEV 2D yang diproses jaringan?",
                    expectedNumericAnswer = cells.toDouble(),
                    firstPrincipleIntro = "BEV Perception (Waymo, Tesla, NVIDIA) memproyeksikan multi-kamera dan LiDAR ke peta atas 2D terpadu. Memperkecil resolusi sel 2x melipatgandakan jumlah sel & memori sebesar 4x!",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Jumlah Sel per Sisi\nSisi = $range / $res = $side sel.",
                        "Langkah 2: Hitung Total Sel 2D\nTotal = $side * $side = $cells sel."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Jumlah sel per sumbu adalah panjang area dibagi resolusi, lalu dikuadratkan untuk 2D.",
                        "Hint 2 (Langkah Pertama): Hitung $range / $res dulu, lalu pangkatkan dua.",
                        "Hint 3 (Validasi): Membagi dengan 0.5 berarti mengalikan 2."
                    ),
                    oralEnglishHint = "Divide range by grid resolution along each axis and multiply to get total BEV cells.",
                    examTag = "Waymo BEV · NVIDIA Drive · 3D AI"
                )
            }
        }
    }

    // 14. Reinforcement Learning & Sim-to-Real Robotics (Isaac Lab)
    private fun genRlSim2Real(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                // Infinite discounted return G = r / (1 - gamma)
                val r = rng.nextInt(2, 10)
                val gChoice = listOf(0.5, 0.75, 0.8, 0.9)[rng.nextInt(4)]
                val G = round2(r / (1.0 - gChoice))
                PracticeProblem(
                    id = "res_rl1_ret_${r}_${(gChoice * 100).toInt()}",
                    nodeId = nodeId,
                    topicLabel = "Riset 14 · Lv 1 Discounted Return MDP",
                    question = "Robot mendapat reward konstan r = $r di setiap langkah hingga tak hingga dengan faktor diskon gamma = $gChoice. Hitung total return G = Sum gamma^t * r.",
                    expectedNumericAnswer = G,
                    firstPrincipleIntro = "Faktor diskon gamma (0 < gamma < 1) adalah aplikasi langsung deret geometri tak hingga di RL: reward di masa depan bernilai lebih kecil dan menjaga nilai V(s) tetap berhingga!",
                    solutionSteps = listOf(
                        "Langkah 1: Kenali Deret Geometri Tak Hingga\nG = r + gamma*r + gamma^2*r + ... = r / (1 - gamma).",
                        "Langkah 2: Substitusi\nG = $r / (1 - $gChoice) = $r / ${round2(1.0 - gChoice)} = $G."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Return diskon tak hingga dengan reward konstan r persis sama dengan deret geometri a_1 / (1 - r).",
                        "Hint 2 (Langkah Pertama): Hitung (1 - $gChoice) di penyebut dulu.",
                        "Hint 3 (Validasi): Nilai G selalu lebih besar dari reward 1 langkah ($r)."
                    ),
                    oralEnglishHint = "A constant infinite discounted reward sums as a geometric series: G = r / (1 - gamma).",
                    examTag = "Deep RL · NVIDIA Isaac Lab"
                )
            }
            2 -> {
                // 1-step Bellman TD Target: y = r + gamma * V(s')
                val r = rng.nextInt(2, 10)
                val vNext = rng.nextInt(10, 30) * 2
                val gamma = 0.5
                val target = r + gamma * vNext
                PracticeProblem(
                    id = "res_rl2_td_${r}_$vNext",
                    nodeId = nodeId,
                    topicLabel = "Riset 14 · Lv 2 Target Bellman TD(0)",
                    question = "Pada update Temporal Difference (PPO/DQN), agen menerima reward r = $r dan berpindah ke state berikutnya dengan estimasi V(s') = $vNext (gamma = 0.5). Hitung TD Target = r + gamma * V(s').",
                    expectedNumericAnswer = target,
                    firstPrincipleIntro = "Persamaan Bellman memecah masalah jangka panjang menjadi 1 langkah: nilai state sekarang sama dengan reward langsung ditambah nilai diskon dari state berikutnya (bootstrapping).",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Nilai Diskon State Berikutnya\ngamma * V(s') = 0.5 * $vNext = ${0.5 * vNext}.",
                        "Langkah 2: Tambahkan Reward Langsung\nTD Target = $r + ${0.5 * vNext} = $target."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): TD Target menggabungkan reward aktual saat ini + gamma * estimasi nilai state berikutnya.",
                        "Hint 2 (Langkah Pertama): Kalikan 0.5 dengan V(s') dulu lalu tambah r.",
                        "Hint 3 (Validasi): Jangan mendiskon reward langkah sekarang r!"
                    ),
                    oralEnglishHint = "Compute the 1-step Bellman target as immediate reward plus discounted next-state value.",
                    examTag = "Deep RL · PPO / SAC"
                )
            }
            3 -> {
                // PPO Clipped surrogate ratio r_t = pi_new / pi_old clipped to [1 - eps, 1 + eps]
                // 8 distinct cases covering lower-clip, unclipped interior, and upper-clip!
                val cases = listOf(
                    Triple(0.20, 0.30, 0.20), // raw=1.50 -> 1.20
                    Triple(0.20, 0.22, 0.20), // raw=1.10 -> 1.10
                    Triple(0.20, 0.18, 0.20), // raw=0.90 -> 0.90
                    Triple(0.20, 0.10, 0.20), // raw=0.50 -> 0.80
                    Triple(0.25, 0.40, 0.10), // raw=1.60 -> 1.10
                    Triple(0.25, 0.20, 0.10), // raw=0.80 -> 0.90
                    Triple(0.40, 0.50, 0.30), // raw=1.25 -> 1.25
                    Triple(0.40, 0.60, 0.25)  // raw=1.50 -> 1.25
                )
                val (pOld, pNew, eps) = cases[rng.nextInt(cases.size)]
                val rawRatio = round2(pNew / pOld)
                val lo = round2(1.0 - eps)
                val hi = round2(1.0 + eps)
                val clipped = rawRatio.coerceIn(lo, hi)
                PracticeProblem(
                    id = "res_rl3_ppo_${(pOld * 100).toInt()}_${(pNew * 100).toInt()}_${(eps * 100).toInt()}",
                    nodeId = nodeId,
                    topicLabel = "Riset 14 · Lv 3 PPO Trust-Region Clipping",
                    question = "Di PPO (standar NVIDIA Isaac Lab untuk robot berjalan), pi_old(a|s) = $pOld, pi_new(a|s) = $pNew, dan batas clip epsilon = $eps. Berapa nilai rasio terklip clip(pi_new/pi_old, 1 - eps, 1 + eps)?",
                    expectedNumericAnswer = clipped,
                    firstPrincipleIntro = "Kenapa PPO sangat stabil melatih robot humanoid? Karena rasio kebijakan r_t = pi_new / pi_old dipotong di [1 - eps, 1 + eps] = [$lo, $hi] sehingga update satu iterasi tidak pernah merusak kebijakan yang sudah bagus!",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Rasio Mentah\nr_t = $pNew / $pOld = $rawRatio.",
                        "Langkah 2: Potong ke Rentang [$lo, $hi]\nNilai clip($rawRatio, $lo, $hi) = $clipped."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): PPO membatasi rasio probabilitas agar tetap berada di dalam [$lo, $hi].",
                        "Hint 2 (Langkah Pertama): Hitung pi_new / pi_old lalu cek apakah di bawah $lo, di antara [$lo, $hi], atau di atas $hi.",
                        "Hint 3 (Validasi): Nilai akhir wajib berada pada rentang [$lo, $hi]."
                    ),
                    oralEnglishHint = "Compute pi_new / pi_old and clamp it into the PPO trust-region interval [1 - epsilon, 1 + epsilon].",
                    examTag = "PPO · NVIDIA Isaac Lab · Sim-to-Real"
                )
            }
            else -> {
                // GPU Parallel Simulation Throughput: envs * steps_per_sec
                val envs = listOf(1024, 2048, 4096)[rng.nextInt(3)]
                val hz = listOf(50, 100)[rng.nextInt(2)]
                val kStepsPerSec = (envs * hz) / 1000.0
                PracticeProblem(
                    id = "res_rl4_isaac_${envs}_$hz",
                    nodeId = nodeId,
                    topicLabel = "Riset 14 · Lv 4 Master (Simulasi Paralel Isaac Lab)",
                    question = "NVIDIA Isaac Lab menjalankan $envs robot secara paralel di 1 GPU pada laju kontrol $hz step/detik per robot. Berapa RIBU step simulasi per detik (kSteps/s) yang dihasilkan?",
                    expectedNumericAnswer = kStepsPerSec,
                    firstPrincipleIntro = "Alasan utama riset Sim-to-Real modern melejit: ribuan lingkungan fisika berjalan serentak di GPU, mengumpulkan pengalaman setara bertahun-tahun dunia nyata dalam hitungan menit!",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Total Step per Detik\nTotal = $envs * $hz = ${envs * hz} step/detik.",
                        "Langkah 2: Konversi ke Ribu (kSteps/s)\n${envs * hz} / 1000 = $kStepsPerSec kSteps/s."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Throughput total = jumlah environment paralel dikali langkah per detik.",
                        "Hint 2 (Langkah Pertama): Kalikan $envs dengan $hz lalu bagi 1000 (karena satuan yang diminta RIBU).",
                        "Hint 3 (Validasi): Cek satuan kSteps/s (ribu step per detik)."
                    ),
                    oralEnglishHint = "Multiply parallel environments by step rate and divide by 1000 for kSteps/s.",
                    examTag = "NVIDIA Isaac Lab · Sim-to-Real"
                )
            }
        }
    }

    // 15. Multi-Sensor Fusion & Field Autonomy (Anduril)
    private fun genSensorFusionEdge(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                // Timestamp sync drift distance = v * dt
                val v = listOf(10, 20, 30)[rng.nextInt(3)] // m/s
                val dtMs = listOf(20, 50, 100)[rng.nextInt(3)] // ms
                val errM = v * (dtMs / 1000.0)
                PracticeProblem(
                    id = "res_sf1_sync_${v}_$dtMs",
                    nodeId = nodeId,
                    topicLabel = "Riset 15 · Lv 1 Error Sinkronisasi Waktu Sensor",
                    question = "Kendaraan otonom melaju v = $v m/s. Jika timestamp Kamera dan LiDAR meleset dt = $dtMs ms, berapa meter pergeseran posisi spasial palsu yang muncul?",
                    expectedNumericAnswer = errM,
                    firstPrincipleIntro = "Di kecepatan tinggi (Waymo highway / drone Anduril), masalah tersering bukan akurasi model AI melainkan jam sensor tidak sinkron (PTP/PPS)! Selisih 50 ms di 20 m/s langsung menggeser objek 1 meter utuh!",
                    solutionSteps = listOf(
                        "Langkah 1: Konversi ms ke Detik\n$dtMs ms = ${dtMs / 1000.0} detik.",
                        "Langkah 2: Hitung Pergeseran Spasial\nDelta x = v * dt = $v * ${dtMs / 1000.0} = $errM meter."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Selisih waktu pada benda bergerak langsung berubah menjadi error posisi Delta x = v * dt.",
                        "Hint 2 (Langkah Pertama): Ubah $dtMs ms ke detik (bagi 1000) sebelum mengalikan dengan $v m/s.",
                        "Hint 3 (Validasi): Pastikan satuan hasil dalam meter."
                    ),
                    oralEnglishHint = "Convert timestamp skew from milliseconds to seconds and multiply by velocity to find spatial misalignment.",
                    examTag = "Waymo · Anduril · Sensor Calibration"
                )
            }
            2 -> {
                // Mahalanobis 1D Z-score / Chi-Square Gate for outlier rejection: d^2 = (z - x)^2 / S
                val residual = listOf(6, 9, 12)[rng.nextInt(3)]
                val S = listOf(4, 9)[rng.nextInt(2)]
                val d2 = (residual * residual).toDouble() / S.toDouble()
                PracticeProblem(
                    id = "res_sf2_maha_${residual}_$S",
                    nodeId = nodeId,
                    topicLabel = "Riset 15 · Lv 2 Mahalanobis Outlier Gating",
                    question = "Untuk menolak spoofing/outlier GPS, filter menghitung jarak Mahalanobis kuadrat d^2 = y^2 / S. Jika inovasi y = $residual m dan variansi inovasi S = $S m^2, hitung nilai d^2 (ambang tolak 1-DOF = 9.0).",
                    expectedNumericAnswer = d2,
                    firstPrincipleIntro = "Sistem otonom lapangan (Anduril/Waymo) tidak pernah langsung percaya bacaan sensor mentah! Jika jarak Mahalanobis kuadrat d^2 = y^T S^(-1) y melampaui ambang Chi-Square, data langsung ditolak sebagai outlier/spoofing.",
                    solutionSteps = listOf(
                        "Langkah 1: Kuadratkan Inovasi\ny^2 = $residual^2 = ${residual * residual}.",
                        "Langkah 2: Bagi dengan Variansi Inovasi S\nd^2 = ${residual * residual} / $S = $d2."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Jarak Mahalanobis kuadrat menormalisasi kuadrat residual oleh variansi S.",
                        "Hint 2 (Langkah Pertama): Hitung $residual^2 lalu bagi $S.",
                        "Hint 3 (Validasi): Nilai d^2 tak bersatuan (dimensionless)."
                    ),
                    oralEnglishHint = "Square the measurement residual and divide by innovation variance S to get the Mahalanobis chi-square statistic.",
                    examTag = "Anduril GPS-Denied · Fault Detection"
                )
            }
            3 -> {
                // IMU Dead-Reckoning Drift: d_err = 1/2 * b_a * t^2
                val ba = listOf(0.02, 0.04, 0.1)[rng.nextInt(3)] // m/s^2 accelerometer bias
                val t = listOf(10, 20)[rng.nextInt(2)] // seconds
                val drift = 0.5 * ba * t * t
                PracticeProblem(
                    id = "res_sf3_drift_${(ba * 100).toInt()}_$t",
                    nodeId = nodeId,
                    topicLabel = "Riset 15 · Lv 3 Drift Kuadratik IMU Tanpa GPS",
                    question = "Akselerometer IMU memiliki bias kecil b_a = $ba m/s^2. Jika drone terbang $t detik tanpa koreksi visual/GPS, berapa meter error posisi yang terakumulasi (d_err = 1/2 * b_a * t^2)?",
                    expectedNumericAnswer = drift,
                    firstPrincipleIntro = "Inilah alasan mengapa IMU saja MUSTAHIL dipakai untuk navigasi jarak jauh: percepatan diintegralkan DUA kali menjadi posisi, sehingga bias sekecil 0.02 m/s^2 meledak secara KUADRATIK terhadap waktu (t^2)!",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Integral Ganda Bias Akselerometer\nd_err = 1/2 * b_a * t^2.",
                        "Langkah 2: Substitusi\nd_err = 0.5 * $ba * ${t * t} = $drift meter."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Integral ganda percepatan konstan menghasilkan faktor 1/2 * a * t^2.",
                        "Hint 2 (Langkah Pertama): Kuadratkan t = $t detik dulu, kalikan b_a, lalu kalikan 0.5.",
                        "Hint 3 (Validasi): Cek apakah hasilmu dalam meter."
                    ),
                    oralEnglishHint = "Double-integrating constant accelerometer bias yields quadratic position drift: 1/2 * b_a * t^2.",
                    examTag = "GPS-Denied VIO · Anduril · ETH ASL"
                )
            }
            else -> {
                // Multi-sensor N-out-of-M redundancy: triple-modular sensor failure rate p^3 -> 1 - p^3 (5 clean values)
                val pFail = listOf(0.1, 0.2, 0.3, 0.4, 0.5)[rng.nextInt(5)]
                val allFail = round(pFail.pow(3) * 1000.0) / 1000.0
                val pSafe = round((1.0 - allFail) * 1000.0) / 1000.0
                PracticeProblem(
                    id = "res_sf4_tmr_${(pFail * 10).toInt()}",
                    nodeId = nodeId,
                    topicLabel = "Riset 15 · Lv 4 Master (Redundansi 3-Sensor Fail-Safe)",
                    question = "Pesawat otonom memakai 3 jalur persepsi independen (LiDAR, Radar, Kamera), masing-masing peluang gagal $pFail. Berapa peluang sistem tetap selamat (minimal 1 jalur bekerja, tulis 3 angka desimal mis. 0.999)?",
                    expectedNumericAnswer = pSafe,
                    firstPrincipleIntro = "Di penerbangan & mobil tanpa sopir (ISO 26262 / ASIL-D), keselamatan dicapai lewat redundansi paralel independen: peluang gagal total turun secara EKSPONENSIAL menjadi p^3!",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Peluang Ketiganya Gagal Bersamaan\nP(semua gagal) = ($pFail)^3 = $allFail.",
                        "Langkah 2: Ambil Komplemen\nP(minimal 1 aktif) = 1 - $allFail = $pSafe."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Gunakan komplemen: 1 dikurangi peluang ketiga sensor independen gagal bersamaan.",
                        "Hint 2 (Langkah Pertama): Hitung ($pFail)^3 dulu.",
                        "Hint 3 (Validasi): Kurangkan dari 1; hasil sangat dekat dengan 1."
                    ),
                    oralEnglishHint = "Compute 1 minus the cube of the single-sensor failure probability.",
                    examTag = "ASIL-D Safety · Waymo · Anduril"
                )
            }
        }
    }

    // 16. Research Paper Craft, Statistics & Reproducibility (CVPR / ICRA / NeurIPS)
    private fun genResearchCraft(rng: Random, nodeId: String, lvl: Int): PracticeProblem {
        return when (lvl) {
            1 -> {
                // Relative Error Reduction (%) in ablation table
                val baseErr = listOf(20, 25, 40, 50)[rng.nextInt(4)]
                val dropPct = listOf(20, 40, 50)[rng.nextInt(3)]
                val newErr = baseErr * (100 - dropPct) / 100
                PracticeProblem(
                    id = "res_rp1_abl_${baseErr}_$dropPct",
                    nodeId = nodeId,
                    topicLabel = "Riset 16 · Lv 1 Evaluasi Ablation Study",
                    question = "Baseline paper memiliki error ATE = $baseErr cm. Metode baru menurunkan error menjadi $newErr cm. Berapa PERSEN penurunan error relatifnya (%)?",
                    expectedNumericAnswer = dropPct.toDouble(),
                    firstPrincipleIntro = "Membaca & menulis tabel ablation paper CVPR/ICRA menuntut ketelitian membedakan selisih absolut (cm) vs penurunan relatif (%): Rel = (Baseline - Baru) / Baseline * 100%.",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung Penurunan Absolut\nDelta = $baseErr - $newErr = ${baseErr - newErr} cm.",
                        "Langkah 2: Bagi dengan Baseline lalu Kali 100%\n(${baseErr - newErr} / $baseErr) * 100% = $dropPct%."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Persentase penurunan selalu dibagi nilai BASELINE awal (bukan nilai akhir!).",
                        "Hint 2 (Langkah Pertama): Hitung (Baseline - Baru) / Baseline * 100.",
                        "Hint 3 (Validasi): Cek bahwa $newErr memang $dropPct% lebih kecil dari $baseErr."
                    ),
                    oralEnglishHint = "Divide the absolute error reduction by the baseline error and multiply by 100 percent.",
                    examTag = "CVPR / ICRA Ablation · Research Craft"
                )
            }
            2 -> {
                // Precision & Recall -> F1 Score = 2PR / (P + R) (8 clean distinct triples)
                val (p, r, f1) = listOf(
                    Triple(0.6, 0.6, 0.6),
                    Triple(0.8, 0.8, 0.8),
                    Triple(0.6, 0.3, 0.4),
                    Triple(0.9, 0.6, 0.72),
                    Triple(0.5, 0.5, 0.5),
                    Triple(0.7, 0.7, 0.7),
                    Triple(0.8, 0.2, 0.32),
                    Triple(0.9, 0.9, 0.9)
                )[rng.nextInt(8)]
                PracticeProblem(
                    id = "res_rp2_f1_${(p * 10).toInt()}_${(r * 10).toInt()}",
                    nodeId = nodeId,
                    topicLabel = "Riset 16 · Lv 2 Harmonic Mean F1-Score",
                    question = "Model deteksi anomali mencapai Precision P = $p dan Recall R = $r. Hitung F1-Score = 2PR / (P + R) (tulis desimal).",
                    expectedNumericAnswer = f1,
                    firstPrincipleIntro = "Kenapa peneliti memakai F1 (Harmonic Mean) dan BUKAN rata-rata biasa (P+R)/2? Karena Harmonic Mean menghukum keras model yang curang (mis. Precision 1.0 tapi Recall 0.1)!",
                    solutionSteps = listOf(
                        "Langkah 1: Tulis Rumus Harmonic Mean F1\nF1 = (2 * P * R) / (P + R).",
                        "Langkah 2: Substitusi\nF1 = (2 * $p * $r) / ($p + $r) = ${round2(2 * p * r)} / ${round2(p + r)} = $f1."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): F1 adalah rata-rata harmonik, bukan rata-rata aritmetika.",
                        "Hint 2 (Langkah Pertama): Hitung 2*P*R lalu bagi dengan (P + R).",
                        "Hint 3 (Validasi): F1 selalu lebih dekat ke nilai yang lebih kecil antara P dan R."
                    ),
                    oralEnglishHint = "Compute the harmonic mean of precision and recall: F1 = 2*P*R / (P + R).",
                    examTag = "NeurIPS / CVPR Evaluation",
                    trapDiagnostics = listOf(round2((p + r) / 2.0) to "Itu rata-rata aritmetika (P+R)/2! F1-Score adalah rata-rata harmonik 2PR/(P+R).")
                )
            }
            3 -> {
                // Standard Error of the Mean across N seeds: SEM = sigma / sqrt(N)
                val sqrtN = listOf(2, 3, 4, 5)[rng.nextInt(4)]
                val nSeeds = sqrtN * sqrtN
                val sem = rng.nextInt(2, 6)
                val sigma = sem * sqrtN
                PracticeProblem(
                    id = "res_rp3_sem_${sigma}_$nSeeds",
                    nodeId = nodeId,
                    topicLabel = "Riset 16 · Lv 3 Standard Error Lintas Seed (Reproducibility)",
                    question = "Eksperimen RL dijalankan pada N = $nSeeds random seed berbeda dengan simpangan baku skor sigma = $sigma. Berapa Standard Error of the Mean (SEM = sigma / sqrt(N)) untuk error bar paper?",
                    expectedNumericAnswer = sem.toDouble(),
                    firstPrincipleIntro = "Reviewer NeurIPS/ICRA langsung menolak paper RL yang hanya melaporkan 1 random seed! Untuk memperkecil error bar SEM sebesar 2x, kamu wajib menjalankan 4x lebih banyak seed (akar kuadrat N).",
                    solutionSteps = listOf(
                        "Langkah 1: Hitung sqrt(N)\nsqrt($nSeeds) = $sqrtN.",
                        "Langkah 2: Hitung SEM\nSEM = sigma / sqrt(N) = $sigma / $sqrtN = $sem."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): Standard Error mengecil sebanding dengan akar kuadrat jumlah pengulangan (1 / sqrt(N)).",
                        "Hint 2 (Langkah Pertama): Bagi sigma dengan sqrt($nSeeds).",
                        "Hint 3 (Validasi): Jangan membagi langsung dengan N (harus sqrt(N)!)."
                    ),
                    oralEnglishHint = "Divide standard deviation by the square root of the number of random seeds.",
                    examTag = "NeurIPS Reproducibility · Research"
                )
            }
            else -> {
                // FPS <-> Latency conversion: Target 60/50/25/20 FPS -> max pipeline latency in ms
                val fps = listOf(20, 25, 40, 50, 100)[rng.nextInt(5)]
                val maxMs = 1000.0 / fps
                PracticeProblem(
                    id = "res_rp4_fps_$fps",
                    nodeId = nodeId,
                    topicLabel = "Riset 16 · Lv 4 Master (Budget Latensi Real-Time)",
                    question = "Paper persepsi mengklaim performa real-time tepat $fps FPS pada NVIDIA Orin. Berapa latensi end-to-end maksimum per frame (dalam milidetik, ms) untuk mencapai laju tersebut?",
                    expectedNumericAnswer = maxMs,
                    firstPrincipleIntro = "Di paper sistem robotika (ICRA/RSS/Waymo), klaim 'real-time' wajib dibuktikan dengan latensi per frame (ms) beserta persentil P95/P99, bukan sekadar rata-rata throughput batch besar!",
                    solutionSteps = listOf(
                        "Langkah 1: Konversi FPS ke Latensi per Frame\nLatensi = 1000 ms / FPS.",
                        "Langkah 2: Hitung\n1000 / $fps = $maxMs ms per frame."
                    ),
                    hints = listOf(
                        "Hint 1 (Prinsip): 1 detik = 1000 ms dibagi rata untuk sejumlah FPS frame.",
                        "Hint 2 (Langkah Pertama): Hitung 1000 / $fps.",
                        "Hint 3 (Validasi): Pastikan satuan hasil dalam milidetik (ms)."
                    ),
                    oralEnglishHint = "Divide 1000 milliseconds by target FPS to obtain maximum per-frame latency.",
                    examTag = "ICRA / RSS Systems · Waymo / NVIDIA"
                )
            }
        }
    }
}
