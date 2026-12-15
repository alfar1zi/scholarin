package com.lockin.app.domain

data class ProjectTutorialStep(
    val stepNumber: Int,
    val title: String,
    val objective: String,
    val mathIntuition: String,
    val codeBlueprint: String,
    val verificationMetric: String,
    val commonBugFix: String
)

data class ProjectTutorialGuide(
    val projectId: String,
    val title: String,
    val targetOrgBadge: String,
    val techStack: String,
    val prerequisites: List<String>,
    val architectureSummary: String,
    val steps: List<ProjectTutorialStep>
)

/**
 * Step-by-Step Guided Engineering & Research Project Tutorials
 * targeting Waymo, NVIDIA Research, ASML, Anduril, and top robotics labs (ETH ASL / MIT CSAIL).
 */
object ProjectTutorialRepository {

    fun guideFor(projectId: String, fallbackTitle: String = ""): ProjectTutorialGuide {
        return guides[projectId] ?: ProjectTutorialGuide(
            projectId = projectId,
            title = fallbackTitle.ifBlank { projectId },
            targetOrgBadge = "Research Portfolio",
            techStack = "Python / C++ / Git",
            prerequisites = listOf("Riset 1: Linear Algebra & ODE", "Riset 8: Modern C++"),
            architectureSummary = "Bangun proyek ini secara bertahap: mulai dari model matematis, implementasi baseline bersih, verifikasi metrik objektif, lalu publikasi dokumentasi teknis di GitHub.",
            steps = listOf(
                ProjectTutorialStep(
                    stepNumber = 1,
                    title = "Desain Arsitektur & Kontrak Input/Output",
                    objective = "Tetapkan format data input, laju frekuensi loop, dan metrik evaluasi utama (RMSE / latency / accuracy).",
                    mathIntuition = "Tulis persamaan model sistem sebelum menulis 1 baris kode pun agar bug matematika terpisah dari bug bahasa.",
                    codeBlueprint = "src/\n  model.py        # persamaan state / algoritma inti\n  eval_metrics.py # hitung RMSE & P95 latency\n  main.py         # pipeline end-to-end",
                    verificationMetric = "Pipeline berjalan end-to-end pada 1 data sintetis tanpa error.",
                    commonBugFix = "Jangan langsung pakai data sensor asli yang berisik sebelum lulus uji data sintetis bebas-noise!"
                )
            )
        )
    }

    val guides: Map<String, ProjectTutorialGuide> = mapOf(
        "proj_imu_kalman" to ProjectTutorialGuide(
            projectId = "proj_imu_kalman",
            title = "IMU + Encoder 1D/3D State Estimator (Kalman Filter)",
            targetOrgBadge = "Waymo · ASML · Robotics Core",
            techStack = "Python (NumPy/Matplotlib) -> C++17 (Eigen)",
            prerequisites = listOf("Riset 1: Linear Algebra", "Riset 3: Probability & Gaussian", "Riset 9: Kalman Filter"),
            architectureSummary = "Membangun estimator orientasi & posisi yang memfusikan akselerometer (akurat jangka panjang, berisik frekuensi tinggi) dengan gyroscope (halus jangka pendek, drift jangka panjang) menggunakan Complementary Filter lalu Extended Kalman Filter.",
            steps = listOf(
                ProjectTutorialStep(
                    stepNumber = 1,
                    title = "Generator Data Sintetis & Kalibrasi Bias IMU",
                    objective = "Simulasikan sinyal sudut asli theta(t) + noise Gaussian akselerometer + bias konstan gyroscope sebelum menyentuh hardware.",
                    mathIntuition = "gyro_meas = omega_true + b_g + noise_g  |  accel_angle = atan2(a_y, a_z) + noise_a. Estimasi bias awal dengan merata-ratakan 500 sampel saat diam.",
                    codeBlueprint = "dt = 0.01  # 100 Hz\nt = np.arange(0, 60, dt)\ntheta_true = 0.4 * np.sin(0.8 * t)\ngyro = 0.4 * 0.8 * np.cos(0.8 * t) + 0.03 + np.random.normal(0, 0.02, len(t))\naccel = theta_true + np.random.normal(0, 0.12, len(t))",
                    verificationMetric = "Integrasi gyro murni menunjukkan drift >1.5 rad di t = 60s (membuktikan perlunya fusi!).",
                    commonBugFix = "Pastikan satuan sudut konsisten radian (jangan mencampur derajat/detik dari datasheet MPU6050 dengan radian!)."
                ),
                ProjectTutorialStep(
                    stepNumber = 2,
                    title = "Baseline Complementary Filter",
                    objective = "Implementasi filter pelengkap 2-baris sebagai baseline pembanding EKF.",
                    mathIntuition = "theta[k] = alpha * (theta[k-1] + gyro[k]*dt) + (1 - alpha) * accel[k], dengan alpha = 0.98 (high-pass gyro + low-pass accel).",
                    codeBlueprint = "alpha = 0.98\ntheta_comp = np.zeros_like(t)\nfor k in range(1, len(t)):\n    theta_comp[k] = alpha * (theta_comp[k-1] + gyro[k]*dt) + (1 - alpha) * accel[k]",
                    verificationMetric = "RMSE turun drastis dibanding gyro-only dan accel-only (< 0.06 rad).",
                    commonBugFix = "Jangan set alpha = 0.9999 saat bias gyro belum dikalibrasi, karena drift tetap lolos."
                ),
                ProjectTutorialStep(
                    stepNumber = 3,
                    title = "2-State Kalman Filter (Estimasi Sudut + Bias Gyro Sekaligus!)",
                    objective = "Naikkan state menjadi x = [theta, bias_g]^T agar filter secara otomatis MEMPELAJARI dan mengoreksi drift gyroscope secara real-time.",
                    mathIntuition = "F = [[1, -dt], [0, 1]], B = [[dt], [0]], H = [1, 0].\nPredict: x = F*x + B*u, P = F*P*F^T + Q.\nUpdate: K = P*H^T * (H*P*H^T + R)^(-1), x = x + K*(z - H*x), P = (I - K*H)*P.",
                    codeBlueprint = "F = np.array([[1.0, -dt], [0.0, 1.0]])\nB = np.array([[dt], [0.0]])\nH = np.array([[1.0, 0.0]])\n# Di loop:\nx = F @ x + B * gyro[k]\nP = F @ P @ F.T + Q\ny = accel[k] - (H @ x)[0, 0]\nS = (H @ P @ H.T)[0, 0] + R\nK = (P @ H.T) / S\nx = x + K * y\nP = (np.eye(2) - K @ H) @ P",
                    verificationMetric = "Estimasi x[1] (bias_g) konvergen mendekati 0.03 rad/s dalam <5 detik dan RMSE sudut < 0.025 rad!",
                    commonBugFix = "Gunakan Joseph Form P = (I-KH)P(I-KH)^T + KRK^T di C++ agar matriks P selalu simetris positive-definite."
                ),
                ProjectTutorialStep(
                    stepNumber = 4,
                    title = "Benchmark, Grafik Ablation & Repo GitHub",
                    objective = "Plot 3 kurva (Raw Gyro, Complementary, 2-State Kalman) + tabel RMSE + port ke C++17 Eigen.",
                    mathIntuition = "RMSE = sqrt(mean((theta_est - theta_true)^2)). Laporkan juga waktu eksekusi per step (mikrodetik).",
                    codeBlueprint = "rmse_kf = np.sqrt(np.mean((theta_kf - theta_true)**2))\nprint(f'RMSE Gyro={rmse_g:.3f} | Comp={rmse_c:.3f} | KF={rmse_kf:.3f}')",
                    verificationMetric = "README memuat grafik jelas, persamaan matriks, instruksi run 1 perintah, dan video demo 60 detik.",
                    commonBugFix = "Selalu simpan random seed tetap (np.random.seed(42)) agar hasil eksperimen 100% reproducible."
                )
            )
        ),
        "proj_cv_tracking" to ProjectTutorialGuide(
            projectId = "proj_cv_tracking",
            title = "Real-Time Camera Calibration, Stereo Depth & Visual Tracker",
            targetOrgBadge = "Waymo Perception · SH Debrecen · CV",
            techStack = "Python / C++ · OpenCV · NumPy",
            prerequisites = listOf("Riset 1: Linear Algebra (SVD)", "Riset 11: Computer Vision & Multi-View Geometry"),
            architectureSummary = "Membangun pipeline kalibrasi kamera presisi (Zhang's method -> matriks intrinsik K & koefisien distorsi), estimasi pose 3D target, dan pelacakan visual real-time >30 FPS.",
            steps = listOf(
                ProjectTutorialStep(
                    stepNumber = 1,
                    title = "Kalibrasi Kamera Chessboard & Reprojection Error",
                    objective = "Ekstrak sudut papan catur dari 15-20 foto berbagai sudut untuk mendapatkan matriks intrinsik K (f_x, f_y, c_x, c_y) dan distorsi lensa.",
                    mathIntuition = "Proyeksi Pinhole: s * [u, v, 1]^T = K * [R | t] * [X, Y, Z, 1]^T. Kualitas kalibrasi diukur dari Mean Reprojection Error (target < 0.5 piksel).",
                    codeBlueprint = "ret, corners = cv2.findChessboardCorners(gray, (9, 6), None)\nif ret:\n    corners2 = cv2.cornerSubPix(gray, corners, (11,11), (-1,-1), criteria)\nret, K, dist, rvecs, tvecs = cv2.calibrateCamera(objpts, imgpts, gray.shape[::-1], None, None)",
                    verificationMetric = "Reprojection error < 0.50 piksel dan garis lurus tepi ruangan tidak lagi melengkung setelah cv2.undistort().",
                    commonBugFix = "Jangan foto papan catur dari sudut datar yang sama semua; miringkan 30-45 deg agar f_x, f_y terobservasi baik (condition number kecil)."
                ),
                ProjectTutorialStep(
                    stepNumber = 2,
                    title = "Deteksi Fitur ORB & Lucas-Kanade Optical Flow Tracker",
                    objective = "Lacak objek real-time antar-frame menggunakan fitur ORB + pencocokan Lowe's Ratio Test atau Lucas-Kanade Optical Flow.",
                    mathIntuition = "Optical Flow memecahkan I_x*u + I_y*v + I_t = 0 pada jendela lokal dengan Least Squares.",
                    codeBlueprint = "orb = cv2.ORB_create(nfeatures=1000)\nkp1, des1 = orb.detectAndCompute(frame_prev, None)\nkp2, des2 = orb.detectAndCompute(frame_curr, None)\nmatches = bf.knnMatch(des1, des2, k=2)\ngood = [m for m, n in matches if m.distance < 0.75 * n.distance]",
                    verificationMetric = "Tracking stabil >= 30 FPS dengan FPS counter tampil real-time di layar.",
                    commonBugFix = "Pasang RANSAC (cv2.findHomography(..., cv2.RANSAC, 5.0)) untuk membuang false matches!"
                ),
                ProjectTutorialStep(
                    stepNumber = 3,
                    title = "Estimasi Jarak & Posisi 3D (SolvePnP / Stereo)",
                    objective = "Ubah koordinat piksel target menjadi posisi metrik (dx, dy, Z meter) terhadap kamera menggunakan cv2.solvePnP.",
                    mathIntuition = "Z = f * H_real / h_pixel (monocular ukuran dikenal) atau Z = f * B / d (stereo). SolvePnP menyelesaikan 6-DOF (R, t) dari >= 4 titik 3D-2D.",
                    codeBlueprint = "ok, rvec, tvec = cv2.solvePnP(model_3d_pts, image_2d_pts, K, dist)\ndist_m = float(np.linalg.norm(tvec))",
                    verificationMetric = "Error estimasi jarak < 5% pada rentang 0.5m - 3.0m dibanding meteran fisik.",
                    commonBugFix = "Urutan titik 3D pada model_3d_pts harus 100% sama dengan urutan titik 2D pada image_2d_pts."
                )
            )
        ),
        "proj_webots_autonomy" to ProjectTutorialGuide(
            projectId = "proj_webots_autonomy",
            title = "Autonomous Obstacle Avoidance Robot (ROS2 / Webots)",
            targetOrgBadge = "ROS2 · ETH ASL · Autonomy",
            techStack = "ROS2 Humble/Jazzy · Webots · Python/C++",
            prerequisites = listOf("Riset 8: Embedded/C++", "Riset 9: PID Control", "Riset 12: ROS2 & A* Planning"),
            architectureSummary = "Membangun loop persepsi -> perencanaan -> kontrol utuh pada rover differential-drive di simulator fisika Webots/ROS2.",
            steps = listOf(
                ProjectTutorialStep(
                    stepNumber = 1,
                    title = "Setup World Webots + Topik ROS2 (/scan, /odom, /cmd_vel)",
                    objective = "Konfigurasi robot differential-drive dengan LiDAR 2D dan verifikasi pohon transformasi TF2 (odom -> base_link -> lidar_link).",
                    mathIntuition = "Kecepatan roda kiri/kanan: v_R = (2v + omega*L)/(2r), v_L = (2v - omega*L)/(2r).",
                    codeBlueprint = "ros2 launch webots_ros2_turtlebot robot_launch.py\nros2 topic echo /scan --once\nros2 run tf2_tools view_frames",
                    verificationMetric = "TF2 tree terhubung penuh tanpa broken link dan /cmd_vel menggerakkan rover mulus.",
                    commonBugFix = "Pastikan use_sim_time:=true aktif di SEMUA node ROS2 agar TF2 tidak menolak timestamp."
                ),
                ProjectTutorialStep(
                    stepNumber = 2,
                    title = "Path Planner A* + Pure Pursuit / PID Heading Controller",
                    objective = "Rencanakan jalur bebas tabrakan pada occupancy grid memakai A* (heuristik Manhattan/Euclidean) lalu ikuti waypoint dengan PID sudut hadap.",
                    mathIntuition = "e_theta = wrap_to_pi(theta_goal - theta_now)  |  omega = K_p*e_theta + K_d*(de_theta/dt).",
                    codeBlueprint = "err = math.atan2(math.sin(goal_yaw - yaw), math.cos(goal_yaw - yaw))\nomega = kp * err + kd * (err - prev_err) / dt\ncmd.angular.z = max(-1.5, min(1.5, omega))",
                    verificationMetric = "Robot menyelesaikan >= 9/10 skenario arena berintangan tanpa tabrakan (0 collisions).",
                    commonBugFix = "WAJIB bungkus selisih sudut ke [-pi, +pi] memakai atan2(sin, cos), kalau tidak robot akan berputar 350 derajat saat melewati +/-180 deg!"
                )
            )
        ),
        "proj_asml_wafer_control" to ProjectTutorialGuide(
            projectId = "proj_asml_wafer_control",
            title = "ASML-Style Nanometer Wafer Stage: PID vs LQR/MPC & Interferometry",
            targetOrgBadge = "ASML R&D · Precision Mechatronics",
            techStack = "Python (SciPy/Control/CVXPY) · Bode / State-Space",
            prerequisites = listOf("Riset 1: ODE", "Riset 4: Convex QP", "Riset 6: Metrology Optics", "Riset 9: State-Space LQR/MPC"),
            architectureSummary = "Simulasi meja wafer semikonduktor kelas ASML: pemodelan plant fleksibel dengan mode resonansi, penindasan getaran lewat Notch Filter, lalu adu performa PID vs Feedforward + LQR/MPC diskret di bawah noise interferometri laser.",
            steps = listOf(
                ProjectTutorialStep(
                    stepNumber = 1,
                    title = "Model State-Space 2-Massa Fleksibel (Resonansi Meja Wafer)",
                    objective = "Modelkan motor + meja wafer yang terhubung pegas fleksibel (memunculkan puncak resonansi mekanis persis seperti mesin ASML nyata!).",
                    mathIntuition = "State x = [x_1, v_1, x_2, v_2]^T. m_1*x_1'' = F - k(x_1 - x_2) - c(v_1 - v_2); m_2*x_2'' = k(x_1 - x_2) + c(v_1 - v_2).",
                    codeBlueprint = "A = np.array([[0,1,0,0], [-k/m1,-c/m1,k/m1,c/m1], [0,0,0,1], [k/m2,c/m2,-k/m2,-c/m2]])\nB = np.array([[0], [1/m1], [0], [0]])\nC = np.array([[0, 0, 1, 0]])  # sensor laser di massa wafer x_2!",
                    verificationMetric = "Plot Bode magnitude menunjukkan puncak resonansi tajam pada omega_res = sqrt(k*(1/m_1 + 1/m_2)).",
                    commonBugFix = "Perhatikan: aktuator di massa 1, sensor di massa 2 (non-collocated control) -> mudah tidak stabil jika gain PID terlalu tinggi!"
                ),
                ProjectTutorialStep(
                    stepNumber = 2,
                    title = "Baseline PID + Notch Filter & Uji Phase Margin",
                    objective = "Pasang Notch Filter tepat di frekuensi resonansi agar bandwidth kontrol bisa dinaikkan tanpa osilasi.",
                    mathIntuition = "Phase Margin (PM) wajib >= 45 deg dan Gain Margin >= 6 dB agar tahan variasi massa/suhu.",
                    codeBlueprint = "# Profil lintasan S-curve (jerk-limited) agar tidak memicu resonansi\n# Ukur settling time hingga error < 10 nm setelah akselerasi 4G!",
                    verificationMetric = "Settling time terukur bersih, PM >= 45 deg, overshoot < 5%.",
                    commonBugFix = "Jangan pakai input step kasar (akselerasi tak hingga); pakai profil lintasan jerk-limited (4th-order trajectory)."
                ),
                ProjectTutorialStep(
                    stepNumber = 3,
                    title = "Acceleration Feedforward + Discrete LQR / MPC (CVXPY)",
                    objective = "Tambahkan feedforward F_ff = (m_1 + m_2)*a_ref lalu selesaikan Riccati LQR / QP MPC dengan kendala batas gaya aktuator |F| <= F_max.",
                    mathIntuition = "Minimize Sum (x_k^T Q x_k + u_k^T R u_k) s.t. x_(k+1) = A_d x_k + B_d u_k, |u_k| <= u_max.",
                    codeBlueprint = "P = scipy.linalg.solve_discrete_are(Ad, Bd, Q, R)\nK_lqr = np.linalg.inv(R + Bd.T @ P @ Bd) @ (Bd.T @ P @ Ad)\nu = u_ff - K_lqr @ (x_hat - x_ref)",
                    verificationMetric = "Tracking RMSE turun >= 60% dibanding PID-only dan mematuhi batas gaya aktuator 100% waktu.",
                    commonBugFix = "Diskretisasi (Ad, Bd) wajib memakai Zero-Order Hold (scipy.signal.cont2discrete), bukan Euler kasar untuk sistem resonan."
                )
            )
        ),
        "proj_cuda_bev" to ProjectTutorialGuide(
            projectId = "proj_cuda_bev",
            title = "Real-Time 3D LiDAR Point Cloud Voxelizer & BEV Perception (CUDA/PyTorch)",
            targetOrgBadge = "Waymo · NVIDIA Research · 3D AI",
            techStack = "Python · PyTorch · CUDA C++ / Triton · ONNX/TensorRT",
            prerequisites = listOf("Riset 10: CUDA & Roofline", "Riset 11: 3D Geometry", "Riset 13: Deep Learning & BEV"),
            architectureSummary = "Membangun pipeline persepsi 3D kendaraan otonom: pembersihan ground plane RANSAC, proyeksi Bird's-Eye View (BEV) terakselerasi GPU, dan benchmarking latensi TensorRT FP16 < 15 ms.",
            steps = listOf(
                ProjectTutorialStep(
                    stepNumber = 1,
                    title = "Loader Point Cloud (KITTI/nuScenes) & Ground Removal RANSAC",
                    objective = "Baca array titik (N, 4) [x, y, z, intensity] lalu pisahkan bidang aspal jalan dengan RANSAC agar hanya objek (mobil, pejalan kaki) yang tersisa.",
                    mathIntuition = "Persamaan bidang 3D: ax + by + cz + d = 0. Jarak titik ke bidang = |ax + by + cz + d| / sqrt(a^2 + b^2 + c^2).",
                    codeBlueprint = "pts = np.fromfile('000000.bin', dtype=np.float32).reshape(-1, 4)\nmask = (pts[:,0] > 0) & (pts[:,0] < 60) & (np.abs(pts[:,1]) < 30)\npts_roi = pts[mask]",
                    verificationMetric = ">95% titik jalan tersaring bersih sambil mempertahankan seluruh titik kendaraan/pejalan kaki.",
                    commonBugFix = "Filter dulu batas ROI (x, y, z) sebelum menjalankan RANSAC agar 5x lebih cepat."
                ),
                ProjectTutorialStep(
                    stepNumber = 2,
                    title = "GPU Voxelization / Pillar Encoding ke Grid BEV",
                    objective = "Petakan jutaan titik LiDAR tak terstruktur ke grid BEV 2D (mis. 400x400 sel, resolusi 0.2m) memakai operasi scatter terakselerasi GPU.",
                    mathIntuition = "ix = floor((x - x_min) / res), iy = floor((y - y_min) / res). Total sel = (Range_X / res) * (Range_Y / res).",
                    codeBlueprint = "ix = ((pts[:, 0] - x_min) / res).long()\niy = ((pts[:, 1] - y_min) / res).long()\nflat_idx = ix * W + iy\n# Gunakan torch.scatter_reduce_('amax') untuk max height & intensity per pillar!",
                    verificationMetric = "Latensi voxelization < 3 ms di GPU untuk 120.000 titik LiDAR (bandingkan vs CPU!).",
                    commonBugFix = "Jangan memakai Python for-loop per titik! Selalu vektorisasi penuh di PyTorch/CUDA."
                ),
                ProjectTutorialStep(
                    stepNumber = 3,
                    title = "Backbone BEV + Ekspor ONNX/TensorRT FP16 & Ablation Study",
                    objective = "Uji deteksi 3D + ekspor ke TensorRT FP16, lalu ukur tabel perbandingan FP32 vs FP16 (mAP, VRAM, P50/P95 latency).",
                    mathIntuition = "Ukur speedup nyata & cek apakah mAP turun < 0.3% saat pindah dari FP32 ke FP16.",
                    codeBlueprint = "torch.cuda.synchronize()\nt0 = time.perf_counter()\nout = model(bev_tensor)\ntorch.cuda.synchronize()\nlat_ms = (time.perf_counter() - t0) * 1000.0",
                    verificationMetric = "End-to-end P95 latency < 15 ms (>65 FPS) dan laporan ablation rapi ala CVPR.",
                    commonBugFix = "WAJIB panggil torch.cuda.synchronize() sebelum & sesudah timer! Tanpa sync, timer CPU hanya mengukur waktu launch kernel (angka palsu!)."
                )
            )
        ),
        "proj_gps_denied_vio" to ProjectTutorialGuide(
            projectId = "proj_gps_denied_vio",
            title = "GPS-Denied Visual-Inertial Odometry (VIO) & Fault Detector",
            targetOrgBadge = "Anduril · ETH ASL · Field Autonomy",
            techStack = "C++ / Python · OpenCV · Eigen · EuRoC MAV Dataset",
            prerequisites = listOf("Riset 9: EKF", "Riset 11: Epipolar Geometry", "Riset 12: SLAM", "Riset 15: Sensor Fusion & Gating"),
            architectureSummary = "Membangun navigasi otonom tanpa GPS: memadukan Optical Flow visual dengan IMU pre-integration serta detektor anomali Mahalanobis untuk menolak sensor rusak atau spoofing.",
            steps = listOf(
                ProjectTutorialStep(
                    stepNumber = 1,
                    title = "Sinkronisasi Timestamp EuRoC (Kamera 20Hz + IMU 200Hz)",
                    objective = "Muat dataset EuRoC MAV MH_01_easy dan selaraskan setiap frame kamera dengan 10 sampel IMU di antara t_(k-1) dan t_k.",
                    mathIntuition = "Kesalahan sinkronisasi dt pada kecepatan v menimbulkan error spasial langsung Delta x = v * dt.",
                    codeBlueprint = "# Untuk tiap frame kamera pada timestamp t_cam:\nimu_slice = imu_df[(imu_df.t > t_prev) & (imu_df.t <= t_cam)]",
                    verificationMetric = "100% frame kamera memiliki potongan IMU kontinu tanpa gap > 15 ms.",
                    commonBugFix = "Perhatikan konversi nanodetik ke detik (1e-9) pada timestamp EuRoC!"
                ),
                ProjectTutorialStep(
                    stepNumber = 2,
                    title = "Visual Odometry (Optical Flow + Essential Matrix RANSAC)",
                    objective = "Lacak 200 sudut Shi-Tomasi memakai Lucas-Kanade Optical Flow dan estimasi rotasi/translasi relatif dari Essential Matrix.",
                    mathIntuition = "Kendala Epipolar: x_2^T * E * x_1 = 0, dengan E = [t]_x * R (5 DOF).",
                    codeBlueprint = "p2, st, _ = cv2.calcOpticalFlowPyrLK(img1, img2, p1, None)\nE, mask = cv2.findEssentialMat(p1[st==1], p2[st==1], K, cv2.RANSAC, 0.999, 1.0)\n_, R, t, _ = cv2.recoverPose(E, p1[st==1], p2[st==1], K)",
                    verificationMetric = "Inlier ratio RANSAC > 65% dan lintasan visual mengikuti belokan drone dengan benar.",
                    commonBugFix = "Monocular VO tidak bisa melihat skala absolut tanpa IMU atau stereo, fusi IMU memulihkan skala metrik!"
                ),
                ProjectTutorialStep(
                    stepNumber = 3,
                    title = "Detektor Anomali Mahalanobis (Anti-Spoofing & Sensor Fail)",
                    objective = "Suntikkan gangguan buatan (lompatan GPS/visual palsu 5 meter) dan pastikan gerbang Chi-Square menolaknya otomatis.",
                    mathIntuition = "d^2 = y^T * S^(-1) * y. Untuk 3-DOF posisi, ambang 99% Chi-Square adalah 11.34; jika d^2 > 11.34 -> TOLAK pengukuran dan nyalakan bendera fault!",
                    codeBlueprint = "d2 = float(y.T @ np.linalg.inv(S) @ y)\nif d2 > 11.34:\n    fault_flags.append(t_now)  # Reject spoofed measurement!\nelse:\n    x = x + K @ y",
                    verificationMetric = "100% serangan spoofing 5m ditolak tanpa merusak lintasan ATE, dan failure modes terdokumentasi di README.",
                    commonBugFix = "Jangan lupa tetap membiarkan matriks P tumbuh saat sensor ditolak agar sistem tahu ketidakpastiannya meningkat selama outage."
                )
            )
        )
    )
}
