package com.lockin.app.domain

/**
 * Complete First-Principles Engineering & Global Research Handbooks for all 16 Frontier Mastery blocks
 * (Waymo, NVIDIA Research, ASML, Anduril, CERN, MIT / ETH Zurich standard).
 * Seamlessly merged into BlockSummaryRepository.allGuides so Quick Search Stabilo, Symbol/Text toggle,
 * and Personal Block Notes work identically across all 28 blocks!
 */
object FrontierBlockSummaryCatalog {

    val guides: Map<String, BlockSummaryGuide> = mapOf(
        "mastery_linalg_ode" to BlockSummaryGuide(
            nodeId = "mastery_linalg_ode",
            blockTitle = "Riset 1: Linear Algebra, SVD & ODE (MIT 18.06 / 18.03)",
            overviewWhyItMatters = "Bahasa universal seluruh riset robotika, Computer Vision, dan kontrol presisi ASML/Waymo. SVD menyelesaikan Least Squares & Kalibrasi Kamera, sedangkan Eigenvalue & ODE mengatur stabilitas seluruh sistem dinamis.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f1_eigen_svd",
                    title = "Eigenvalues, Trace/Determinant & Singular Value Decomposition (SVD)",
                    examTags = "MIT 18.06 · ASML · Waymo",
                    firstPrincipleWhy = "Perkalian matriks A*v memutar dan meregangkan ruang. Eigenvector adalah arah khusus yang TIDAK berputar (hanya memanjang sebesar lambda). Untuk matriks persegi panjang m x n apa pun, SVD (A = U Sigma V^T) memecahnya menjadi rotasi -> peregangan sumbu -> rotasi, dan rasio sigma_max / sigma_min (Condition Number) mengukur sensitivitas numerik terhadap noise sensor.",
                    keyFormulas = listOf(
                        "Persamaan karakteristik: det(A - lambda*I) = 0",
                        "Invarian basis: Trace(A) = Sum lambda_i  |  det(A) = Prod lambda_i",
                        "SVD: A = U * Sigma * V^T  |  Condition Number kappa_2(A) = sigma_max / sigma_min >= 1",
                        "Pseudoinverse (Least Squares): x* = (A^T A)^(-1) A^T b = V Sigma^+ U^T b"
                    ),
                    classicTraps = listOf(
                        "Menghitung (A^T A)^(-1) secara langsung saat condition number besar (mengkuadratkan kappa -> pakai QR atau SVD!).",
                        "Menukar Trace (penjumlahan eigenvalue) dengan Determinan (perkalian eigenvalue)."
                    ),
                    workedExampleQuestion = "Matriks Jacobian kalibrasi punya sigma_1 = 24, sigma_2 = 3. Hitung condition number dan artinya.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Hitung kappa_2 = sigma_max / sigma_min = 24 / 3 = 8.",
                        "Langkah 2: Artinya noise pengukuran dapat teramplifikasi hingga 8x pada estimasi parameter."
                    )
                ),
                SummarySubTopic(
                    id = "f1_ode",
                    title = "ODE Orde-1/Orde-2, Konstanta Waktu & Critical Damping",
                    examTags = "MIT 18.03 · ASML Wafer Stage",
                    firstPrincipleWhy = "Hampir semua sistem fisik (motor, suspensi, meja wafer ASML, sirkuit RLC) mengikuti m*x'' + c*x' + k*x = F. Redaman kritis (zeta = 1, D = c^2 - 4mk = 0) mengembalikan sistem ke target SECEPAT mungkin tanpa overshoot.",
                    keyFormulas = listOf(
                        "ODE orde-1: dx/dt + (1/tau)x = 0 => x(t) = x_0 * e^(-t/tau)",
                        "Frekuensi natural: omega_n = sqrt(k / m)  |  Rasio redaman: zeta = c / (2*sqrt(m*k))",
                        "Redaman kritis (zeta = 1): c_crit = 2*sqrt(m*k)"
                    ),
                    classicTraps = listOf("Lupa faktor 2 pada c_crit = 2*sqrt(m*k), atau tertukar antara laju k dan konstanta waktu tau = 1/k."),
                    workedExampleQuestion = "Sistem m = 4 kg, k = 9 N/m. Cari redaman kritis c_crit.",
                    workedExampleSteps = listOf(
                        "Langkah 1: Set diskriminan karakteristik c^2 - 4mk = 0 => c_crit = 2*sqrt(4*9) = 2*6 = 12 N*s/m."
                    )
                )
            )
        ),
        "mastery_multivar_vector_calc" to BlockSummaryGuide(
            nodeId = "mastery_multivar_vector_calc",
            blockTitle = "Riset 2: Multivariable & Vector Calculus (MIT 18.02)",
            overviewWhyItMatters = "Mesin di balik Backpropagation Neural Networks, linearisasi Extended Kalman Filter (Jacobian), optimasi orde-2 (Hessian), dan Hukum Maxwell (Divergensi & Curl).",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f2_grad_jac",
                    title = "Gradien, Turunan Berarah, Matriks Jacobian & Hessian",
                    examTags = "MIT 18.02 · EKF · Deep Learning",
                    firstPrincipleWhy = "Gradien grad f menunjuk ke arah tanjakan tercuram; matriks Jacobian J adalah turunan total dari fungsi vektor R^n -> R^m yang melokalisasi sistem non-linear menjadi matriks linear di sekitar titik operasi (inti EKF & Gauss-Newton).",
                    keyFormulas = listOf(
                        "Turunan berarah: D_u f = grad f · u (WAJIB normalisasi |u| = 1!)",
                        "Jacobian 2x2: J = [[du/dx, du/dy], [dv/dx, dv/dy]]",
                        "Hessian H_ij = d^2 f / (dx_i dx_j) (cek kurvatur & konveksitas)",
                        "Divergensi: div(F) = dF_x/dx + dF_y/dy + dF_z/dz (skalar)"
                    ),
                    classicTraps = listOf("Lupa menormalisasi vektor arah v menjadi vektor satuan u = v/|v| saat menghitung D_u f."),
                    workedExampleQuestion = "grad f = (10, 15). Hitung turunan berarah ke v = (3, 4).",
                    workedExampleSteps = listOf(
                        "Langkah 1: Normalisasi v: |v| = 5 => u = (3/5, 4/5).",
                        "Langkah 2: D_u f = 10(3/5) + 15(4/5) = 6 + 12 = 18."
                    )
                )
            )
        ),
        "mastery_prob_stochastic" to BlockSummaryGuide(
            nodeId = "mastery_prob_stochastic",
            blockTitle = "Riset 3: Probability, Bayesian Inference & Stochastic Processes",
            overviewWhyItMatters = "Robot di dunia nyata tidak pernah tahu posisinya 100% pasti; seluruh persepsi Waymo, SLAM, dan ML modern berjalan di atas distribusi probabilitas, Teorema Bayes, dan fusi Gaussian.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f3_bayes_gauss",
                    title = "Teorema Bayes, Propagasi Variansi & Fusi Gaussian",
                    examTags = "MIT 6.041 · Probabilistic Robotics",
                    firstPrincipleWhy = "Noise independen bertambah dalam VARIANSI (sigma^2), bukan simpangan baku. Sebaliknya, saat memfusikan 2 sensor Gaussian independen, informasi/presisi (1/sigma^2) saling bertambah sehingga ketidakpastian akhir selalu lebih kecil dari sensor terbaik!",
                    keyFormulas = listOf(
                        "Teorema Bayes: P(H|E) = P(E|H)*P(H) / (P(E|H)*P(H) + P(E|~H)*P(~H))",
                        "Penjumlahan noise independen: sigma_total = sqrt(sigma_1^2 + sigma_2^2)",
                        "Fusi 2 Gaussian: 1/var_fused = 1/var_1 + 1/var_2  |  Entropi seragam: H = log_2(N) bit"
                    ),
                    classicTraps = listOf("Base-Rate Fallacy: mengabaikan prior rendah saat menilai akurasi detektor positif."),
                    workedExampleQuestion = "LiDAR var = 6 dan Radar var = 3. Hitung variansi fusi Bayesian.",
                    workedExampleSteps = listOf(
                        "Langkah 1: 1/var_fused = 1/6 + 1/3 = 3/6 = 1/2 => var_fused = 2."
                    )
                )
            )
        ),
        "mastery_convex_opt" to BlockSummaryGuide(
            nodeId = "mastery_convex_opt",
            blockTitle = "Riset 4: Convex & Numerical Optimization (Stanford EE364A)",
            overviewWhyItMatters = "Fondasi Model Predictive Control (MPC) di Waymo/ASML, Bundle Adjustment di SLAM, dan training optimizer modern (SGD/Adam/L-BFGS).",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f4_gd_kkt",
                    title = "Konveksitas, Batas Learning Rate (2/L) & Syarat KKT",
                    examTags = "Boyd EE364A · Waymo MPC",
                    firstPrincipleWhy = "Pada fungsi konveks, setiap minimum lokal adalah minimum global. Stabilitas Gradient Descent mensyaratkan step size alpha < 2/L agar iterasi tidak memantul divergen. Jika ada batas aktuator (x <= u_max), syarat KKT memproyeksikan solusi tepat ke perbatasan kendala aktif.",
                    keyFormulas = listOf(
                        "Update Gradient Descent: x_(t+1) = x_t - alpha * grad f(x_t)",
                        "Syarat konvergensi L-smooth: 0 < alpha < 2 / L (optimal 1-step kuadratik: alpha = 1/L)",
                        "Newton-Raphson: x_(t+1) = x_t - H^(-1) * grad f(x_t)",
                        "KKT Complementary Slackness: mu_i * g_i(x*) = 0"
                    ),
                    classicTraps = listOf("Memakai alpha >= 2/L yang menyebabkan loss meledak ke tak hingga."),
                    workedExampleQuestion = "f(x) = 4x^2 (L = 8). Tentukan batas atas learning rate alpha_max.",
                    workedExampleSteps = listOf("Langkah 1: alpha_max = 2 / L = 2 / 8 = 0.25.")
                )
            )
        ),
        "mastery_classical_lagrangian" to BlockSummaryGuide(
            nodeId = "mastery_classical_lagrangian",
            blockTitle = "Riset 5: Analytical Mechanics (Lagrangian & Robot Dynamics)",
            overviewWhyItMatters = "Memodelkan lengan robot multi-sendi, drone, dan quadruped (MIT 6.832 / ETH) dengan bersih menggunakan energi skalar L = T - V tanpa pusing gaya reaksi engsel.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f5_lagrange",
                    title = "Persamaan Euler-Lagrange & Dinamika Manipulator",
                    examTags = "MIT 6.832 · Modern Robotics",
                    firstPrincipleWhy = "Lagrangian L = T - V menyandikan seluruh dinamika benda tegar. Menerapkan d/dt(dL/dq') - dL/dq = tau otomatis menurunkan persamaan manipulator standar M(q)q'' + C(q,q')q' + G(q) = tau!",
                    keyFormulas = listOf(
                        "Euler-Lagrange: d/dt (dL / dq') - (dL / dq) = tau",
                        "Energi kinetik rotasi: T = 1/2 * I * omega^2",
                        "Dinamika 1-DOF: tau = I*alpha + b*omega + m*g*L*sin(theta)"
                    ),
                    classicTraps = listOf("Lupa suku kompensasi gravitasi G(q) sehingga lengan robot merosot (steady-state droop)."),
                    workedExampleQuestion = "Hitung torsi kompensasi gravitasi lengan m = 2 kg, L = 1 m, sudut 30 deg (g = 10).",
                    workedExampleSteps = listOf("Langkah 1: tau_g = m*g*L*sin(30 deg) = 2 * 10 * 1 * 0.5 = 10 N*m.")
                )
            )
        ),
        "mastery_em_optics_asml" to BlockSummaryGuide(
            nodeId = "mastery_em_optics_asml",
            blockTitle = "Riset 6: Electromagnetism, Fourier Optics & Metrology (ASML/CERN)",
            overviewWhyItMatters = "Inti fisika di balik mesin litografi EUV ASML, laser interferometry, LiDAR Time-of-Flight, dan akselerator partikel CERN.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f6_rayleigh_tof",
                    title = "Batas Resolusi Rayleigh EUV (ASML), Depth of Focus & LiDAR ToF",
                    examTags = "ASML EUV · Photonics · CERN",
                    firstPrincipleWhy = "Cahaya bersifat gelombang sehingga mengalami difraksi. Untuk mencetak fitur nanometer lebih kecil (CD = k_1 * lambda / NA), kita harus memperkecil lambda (EUV 13.5 nm) atau memperbesar NA (0.33 -> 0.55) sambil mengorbankan Depth of Focus yang menyusut kuadratik (1/NA^2)!",
                    keyFormulas = listOf(
                        "Resolusi Litografi ASML: CD = k_1 * lambda / NA",
                        "Depth of Focus: DOF = k_2 * lambda / NA^2",
                        "LiDAR Time-of-Flight: d = c * dt / 2 (c = 0.3 m/ns)",
                        "Radius Siklotron CERN: r = m*v / (q*B)"
                    ),
                    classicTraps = listOf("Lupa membagi 2 pada LiDAR Time-of-Flight (bolak-balik) atau lupa kuadrat NA pada DOF."),
                    workedExampleQuestion = "EUV lambda = 13.2 nm, NA = 0.33, k_1 = 0.4. Hitung CD minimum (nm).",
                    workedExampleSteps = listOf("Langkah 1: CD = 0.4 * (13.2 / 0.33) = 0.4 * 40 = 16 nm.")
                )
            )
        ),
        "mastery_dsp_signals" to BlockSummaryGuide(
            nodeId = "mastery_dsp_signals",
            blockTitle = "Riset 7: Signals, Systems, FFT & Digital Filtering (MIT 6.003)",
            overviewWhyItMatters = "Setiap sensor nyata (IMU, Radar, LiDAR, interferometri ASML) penuh noise frekuensi tinggi dan getaran resonansi. DSP adalah alat bedah untuk membersihkan sinyal tanpa merusak fasa kontrol.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f7_nyq_fft",
                    title = "Teorema Nyquist, Aliasing, Resolusi FFT & Digital Low-Pass Filter",
                    examTags = "MIT 6.003 · DSP · Radar/IMU",
                    firstPrincipleWhy = "Menyampel di bawah 2*f_max melipat frekuensi tinggi menjadi sinyal rendah palsu (aliasing) yang TIDAK bisa dihapus lagi oleh software! Selalu pasang anti-aliasing filter analog sebelum ADC.",
                    keyFormulas = listOf(
                        "Nyquist-Shannon: f_s >= 2 * f_max  |  Aliasing: f_alias = |f_sig - k*f_s|",
                        "Resolusi bin FFT: delta_f = f_s / N = 1 / T_window",
                        "Digital EMA Low-Pass: y[n] = alpha*x[n] + (1 - alpha)*y[n-1], alpha = dt / (RC + dt)"
                    ),
                    classicTraps = listOf("Menurunkan alpha terlalu kecil sehingga phase lag membuat loop PID berosilasi tak stabil."),
                    workedExampleQuestion = "Sinyal 70 Hz disampel pada 100 Hz. Frekuensi aliasing yang muncul?",
                    workedExampleSteps = listOf("Langkah 1: f_Nyquist = 50 Hz < 70 Hz -> f_alias = |70 - 100| = 30 Hz.")
                )
            )
        ),
        "mastery_embedded_cpp" to BlockSummaryGuide(
            nodeId = "mastery_embedded_cpp",
            blockTitle = "Riset 8: Modern C++20, Embedded Firmware & RTOS",
            overviewWhyItMatters = "Kode produksi Waymo, Anduril, dan ASML berjalan di C++ deterministik bebas garbage-collection pause, sadar cache L1/L2, dan memenuhi deadline real-time ketat.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f8_rtos_mem",
                    title = "Real-Time Loop Budget, PWM, ADC & C++ Struct Alignment",
                    examTags = "Modern C++20 · STM32 · RTOS",
                    firstPrincipleWhy = "Di sistem hard real-time, kecepatan rata-rata tidak cukup, worst-case execution time (WCET) wajib di bawah periode loop T = 1000/f ms, dengan zero heap allocation (no malloc/new) di hot loop!",
                    keyFormulas = listOf(
                        "Budget RTOS: T_max = 1000 / f (ms)  |  PWM: V_avg = Duty * V_cc",
                        "Kuantisasi ADC N-bit: 2^N level, resolusi V_ref / (2^N - 1)",
                        "Struct Alignment: urutkan member dari ukuran terbesar (double/float -> int -> uint8) agar hemat padding!"
                    ),
                    classicTraps = listOf("Menaruh std::vector::push_back atau malloc di dalam interrupt/control loop real-time."),
                    workedExampleQuestion = "Control loop 200 Hz punya budget waktu berapa ms?",
                    workedExampleSteps = listOf("Langkah 1: T = 1000 / 200 = 5 ms per iterasi.")
                )
            )
        ),
        "mastery_control_kalman" to BlockSummaryGuide(
            nodeId = "mastery_control_kalman",
            blockTitle = "Riset 9: Modern Control (State-Space, LQR, MPC) & Kalman Filters",
            overviewWhyItMatters = "Jantung presisi nanometer ASML dan kelancaran kemudi mobil otonom Waymo: memperkirakan state tersembunyi (EKF/UKF) dan menghitung kontrol optimal (LQR/MPC).",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f9_kf_lqr",
                    title = "1D/Extended Kalman Filter & State-Feedback Pole Placement",
                    examTags = "ASML · Waymo · Control Theory",
                    firstPrincipleWhy = "Kalman Filter adalah estimator linear optimal (minimum MSE) yang bergantian melakukan 2 langkah: Predict (maju pakai fisika -> ketidakpastian membesar + Q) dan Update (koreksi pakai sensor lewat Gain K = P/(P+R) -> ketidakpastian menyusut (1-K)P).",
                    keyFormulas = listOf(
                        "Kalman Gain 1D: K = P / (P + R)",
                        "State Update: x_post = x_prior + K * (z - x_prior)",
                        "Covariance Update: P_post = (1 - K) * P",
                        "Closed-loop State Feedback (u = -Kx): x[k+1] = (A - B*K) * x[k]"
                    ),
                    classicTraps = listOf("Memakai P_post = K*P (terbalik!) atau lupa menambahkan process noise Q saat predict sehingga filter menjadi 'overconfident' dan mengabaikan sensor baru."),
                    workedExampleQuestion = "P = 6, R = 4, x_prior = 10, z = 15. Hitung K, x_post, dan P_post.",
                    workedExampleSteps = listOf(
                        "Langkah 1: K = 6 / (6 + 4) = 0.6.",
                        "Langkah 2: x_post = 10 + 0.6*(15 - 10) = 13.",
                        "Langkah 3: P_post = (1 - 0.6)*6 = 2.4."
                    )
                )
            )
        ),
        "mastery_cuda_parallel" to BlockSummaryGuide(
            nodeId = "mastery_cuda_parallel",
            blockTitle = "Riset 10: GPU Architecture, CUDA & TensorRT (NVIDIA Research)",
            overviewWhyItMatters = "Peneliti dan engineer AI papan atas tidak hanya melatih model di Python, tetapi memahami hardware GPU (Warp SIMT, Shared Memory, Roofline, TensorRT INT8) agar model jalan 60 FPS di edge!",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f10_cuda_roof",
                    title = "Warp SIMT (32 Thread), Roofline Model, TensorRT INT8 & Amdahl",
                    examTags = "NVIDIA Research · CUDA · TensorRT",
                    firstPrincipleWhy = "GPU mengeksekusi 32 thread serentak per Warp dan sering terhambat oleh bandwidth DRAM (Memory-Bound), bukan kecepatan perkalian! Operator fusion, coalesced memory access, dan kuantisasi FP16/INT8 langsung melipatgandakan FPS.",
                    keyFormulas = listOf(
                        "Jumlah Warp: ceil(threads_per_block / 32)",
                        "Arithmetic Intensity (Roofline): AI = FLOPs / Bytes_DRAM",
                        "Ukuran bobot: FP32 = 4B | FP16/BF16 = 2B | INT8 = 1B",
                        "Hukum Amdahl: Speedup = 1 / ((1 - p) + p / N)"
                    ),
                    classicTraps = listOf("Warp divergence (if/else berbeda dalam 1 warp 32 thread) dan uncoalesced global memory read."),
                    workedExampleQuestion = "80% pipeline diparalelkan 4x di GPU. Berapa total speedup menurut Hukum Amdahl?",
                    workedExampleSteps = listOf("Langkah 1: S = 1 / ((1 - 0.8) + 0.8/4) = 1 / (0.2 + 0.2) = 2.5x.")
                )
            )
        ),
        "mastery_cv_opencv" to BlockSummaryGuide(
            nodeId = "mastery_cv_opencv",
            blockTitle = "Riset 11: Computer Vision & Multi-View Geometry",
            overviewWhyItMatters = "Mengubah piksel 2D kamera menjadi geometri metrik 3D nyata (Pinhole, Stereo Depth, Homography, Epipolar Geometry, IoU) untuk mobil otonom, drone, dan inspeksi semikonduktor.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f11_pinhole_stereo",
                    title = "Model Pinhole, Triangulasi Stereo, Homography & IoU",
                    examTags = "Multi-View Geometry · OpenCV · Waymo",
                    firstPrincipleWhy = "Satu kamera kehilangan informasi skala kedalaman Z (proyeksi u = f*X/Z). Dengan dua kamera berjarak baseline B, pergeseran piksel (disparitas d) memulihkan kedalaman metrik tepat Z = f*B/d!",
                    keyFormulas = listOf(
                        "Pinhole: u = f * X / Z + c_x  |  v = f * Y / Z + c_y",
                        "Stereo Depth: Z = f * B / d (error kedalaman proporsional terhadap Z^2!)",
                        "Homography 3x3: 8 DOF -> butuh minimal 4 pasang titik (2 persamaan/titik)",
                        "IoU = Intersection / (AreaA + AreaB - Intersection)"
                    ),
                    classicTraps = listOf("Lupa mengurangi Intersection saat menghitung Union pada IoU."),
                    workedExampleQuestion = "Stereo f = 600 px, B = 0.2 m, disparitas d = 20 px. Hitung jarak Z.",
                    workedExampleSteps = listOf("Langkah 1: Z = (600 * 0.2) / 20 = 120 / 20 = 6 meter.")
                )
            )
        ),
        "mastery_ros2_autonomy" to BlockSummaryGuide(
            nodeId = "mastery_ros2_autonomy",
            blockTitle = "Riset 12: ROS2, Visual-Inertial SLAM & Motion Planning",
            overviewWhyItMatters = "Arsitektur perangkat lunak penuh robot otonom: komunikasi middleware ROS2, pohon transformasi TF2 (SE(2)/SE(3)), Factor Graph SLAM (GTSAM), dan path planning A*/RRT*.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f12_slam_astar",
                    title = "Transformasi SE(2)/SE(3), Odometri, A* & Pose-Graph SLAM",
                    examTags = "ROS2 · ETH ASL · GTSAM",
                    firstPrincipleWhy = "Transformasi rigid p_world = R*p_local + t tidak komutatif (rotasi dulu, baru translasi!). Dalam 3D SLAM, setiap pose keyframe punya 6 DOF (3 translasi + 3 rotasi), dan optimasi factor graph menutup loop drift.",
                    keyFormulas = listOf(
                        "Odometri Diff-Drive: d_center = (d_L + d_R)/2  |  d_theta = (d_R - d_L)/L",
                        "A* Priority: f(n) = g(n) + h(n) (optimal bila h(n) admissible)",
                        "Transformasi Rigid: p_world = R * p_local + t  |  6 DOF per pose SE(3)"
                    ),
                    classicTraps = listOf("Memakai heuristik h(n) yang melebih-lebihkan jarak nyata sehingga A* kehilangan jaminan jalur terpendek."),
                    workedExampleQuestion = "g(N) = 7, jarak grid (dx=3, dy=4). Hitung skor A* f(N) dengan Manhattan.",
                    workedExampleSteps = listOf("Langkah 1: h(N) = 3 + 4 = 7 => f(N) = 7 + 7 = 14.")
                )
            )
        ),
        "mastery_deep_learning_3d" to BlockSummaryGuide(
            nodeId = "mastery_deep_learning_3d",
            blockTitle = "Riset 13: Deep Learning, Transformers & 3D Perception (Waymo/NVIDIA)",
            overviewWhyItMatters = "Stack AI persepsi modern di Waymo & NVIDIA Research: dari Conv2D dan Scaled Attention hingga Vision Transformers (ViT), BEVFormer, 3D Occupancy Networks, dan 3D Gaussian Splatting.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f13_attn_bev",
                    title = "Shape Arithmetic Conv2D, Scaled Attention, ViT Tokens & Grid BEV",
                    examTags = "Stanford CS231n · Waymo · NVIDIA",
                    firstPrincipleWhy = "Attention membagi Q*K^T dengan sqrt(d_k) agar variansi tetap 1 sebelum masuk Softmax (mencegah saturasi gradien). Pada persepsi 3D BEV, semua kamera & LiDAR diproyeksikan ke grid atas 2D terpadu.",
                    keyFormulas = listOf(
                        "Conv2D Output: floor((W - K + 2P) / S) + 1",
                        "Attention(Q, K, V) = softmax((Q K^T) / sqrt(d_k)) V",
                        "ViT Tokens: (H/P) * (W/P) + 1 [CLS]",
                        "BEV Grid Cells: (Range_X / res) * (Range_Y / res)"
                    ),
                    classicTraps = listOf("Lupa +1 pada rumus output Conv2D atau lupa [CLS] token pada ViT."),
                    workedExampleQuestion = "d_k = 64 pada Attention. Mengapa dibagi 8?",
                    workedExampleSteps = listOf("Langkah 1: sqrt(64) = 8 menormalisasi variansi dot product kembali ke 1.")
                )
            )
        ),
        "mastery_rl_sim2real" to BlockSummaryGuide(
            nodeId = "mastery_rl_sim2real",
            blockTitle = "Riset 14: Reinforcement Learning & Sim-to-Real (Isaac Lab)",
            overviewWhyItMatters = "Melatih kebijakan kontrol robotika (humanoid, quadruped, drone agile) di ribuan simulator paralel GPU lalu mentransfernya mulus ke dunia nyata dengan Domain Randomization.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f14_bellman_ppo",
                    title = "MDP, Discounted Return, Bellman TD & PPO Clipping",
                    examTags = "NVIDIA Isaac Lab · Deep RL",
                    firstPrincipleWhy = "Persamaan Bellman memecah optimasi jangka panjang menjadi 1 langkah (r + gamma*V(s')). PPO membatasi perubahan rasio kebijakan di [1 - eps, 1 + eps] agar proses training tetap stabil tanpa kolaps.",
                    keyFormulas = listOf(
                        "Return konstan tak hingga: G = r / (1 - gamma)",
                        "TD(0) Target: y = r + gamma * V(s')",
                        "PPO Clipped Ratio: clip(pi_new / pi_old, 1 - eps, 1 + eps)"
                    ),
                    classicTraps = listOf("Reward hacking di simulator tanpa Domain Randomization (friksi, massa, delay aktuator) -> gagal total saat pindah ke robot nyata."),
                    workedExampleQuestion = "Reward konstan r = 3, gamma = 0.75. Hitung total return G.",
                    workedExampleSteps = listOf("Langkah 1: G = 3 / (1 - 0.75) = 3 / 0.25 = 12.")
                )
            )
        ),
        "mastery_sensor_fusion_edge" to BlockSummaryGuide(
            nodeId = "mastery_sensor_fusion_edge",
            blockTitle = "Riset 15: Multi-Sensor Fusion & Field Autonomy (Anduril / Waymo)",
            overviewWhyItMatters = "Di lapangan nyata (GPS-denied, cuaca buruk, sensor spoofing), ketangguhan sistem ditentukan oleh sinkronisasi waktu, penolakan outlier Mahalanobis, dan redundansi fail-safe.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f15_sync_maha",
                    title = "Sinkronisasi Waktu, Mahalanobis Gating, Drift IMU & Redundansi",
                    examTags = "Anduril · Waymo Safety · ASIL-D",
                    firstPrincipleWhy = "Bias kecil akselerometer IMU tumbuh kuadratik (1/2 * b_a * t^2) tanpa koreksi eksternal, dan selisih jam sensor dt di kecepatan v menciptakan error spasial v*dt. Gating Chi-Square (Mahalanobis d^2) menolak sensor rusak/spoofing secara matematis.",
                    keyFormulas = listOf(
                        "Error sinkronisasi waktu: Delta x = v * dt",
                        "Mahalanobis 1D: d^2 = (z - x_pred)^2 / S (tolak jika melewati ambang Chi-Square)",
                        "Drift IMU tanpa koreksi: d_err = 1/2 * b_a * t^2",
                        "Redundansi 3 jalur independen: P(aman) = 1 - p^3"
                    ),
                    classicTraps = listOf("Menggabungkan sensor spoofing langsung ke Kalman Filter tanpa outlier gating -> menarik seluruh state ke lokasi palsu."),
                    workedExampleQuestion = "Drone v = 20 m/s dengan skew timestamp 50 ms. Berapa meter error posisinya?",
                    workedExampleSteps = listOf("Langkah 1: Delta x = 20 * 0.05 = 1.0 meter!")
                )
            )
        ),
        "mastery_research_paper_craft" to BlockSummaryGuide(
            nodeId = "mastery_research_paper_craft",
            blockTitle = "Riset 16: Research Paper Reading, Reproducibility & Publication",
            overviewWhyItMatters = "Yang membedakan engineer biasa dari peneliti kelas dunia (CVPR, ICRA, RSS, NeurIPS) adalah disiplin eksperimen terkontrol, ablation study jujur, evaluasi statistik multi-seed, dan penulisan ilmiah tajam.",
            subTopics = listOf(
                SummarySubTopic(
                    id = "f16_paper_craft",
                    title = "Ablation Study, F1 Harmonic Mean, Multi-Seed SEM & Latensi P95",
                    examTags = "CVPR · ICRA · NeurIPS",
                    firstPrincipleWhy = "Klaim riset hanya valid bila dibandingkan dengan baseline kuat di bawah metrik yang tepat (F1 bukan rata-rata biasa, error bar SEM = sigma/sqrt(N) lintas seed, serta tabel ablation yang membuktikan setiap komponen benar-benar berkontribusi).",
                    keyFormulas = listOf(
                        "Penurunan error relatif: (Baseline - Baru) / Baseline * 100%",
                        "F1-Score (Harmonic Mean): 2*P*R / (P + R)",
                        "Standard Error lintas N seed: SEM = sigma / sqrt(N)",
                        "Latensi per frame: 1000 / FPS (ms)"
                    ),
                    classicTraps = listOf("Cherry-picking 1 random seed terbaik atau hanya melaporkan FPS rata-rata batch besar tanpa latensi per-frame P95."),
                    workedExampleQuestion = "Precision = 0.6, Recall = 0.3. Hitung F1-Score.",
                    workedExampleSteps = listOf("Langkah 1: F1 = 2(0.6)(0.3) / (0.6 + 0.3) = 0.36 / 0.9 = 0.40.")
                )
            )
        )
    )
}
