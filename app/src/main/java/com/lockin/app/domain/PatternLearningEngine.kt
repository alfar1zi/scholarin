package com.lockin.app.domain

import com.lockin.app.data.local.OralDrillRecordingEntity
import com.lockin.app.data.local.PracticeAttemptEntity
import kotlin.math.roundToInt

enum class PatternDomain { WRITING, SPEAKING, STEM }

enum class ScaffoldTier(val label: String) {
    GUIDED_CHUNK("Dipandu Pola (Per Bagian)"),
    PARTIAL_SCAFFOLD("Kerangka Ringkas"),
    FULL_INTEGRATION("Integrasi Penuh (Mandiri)")
}

data class PatternSlotCheck(
    val slotId: String,
    val label: String,
    val passed: Boolean,
    val detail: String,
    val tip: String
)

data class PatternChunkBlueprint(
    val chunkId: String,
    val domain: PatternDomain,
    val trackKey: String,
    val orderIndex: Int,
    val shortLabel: String,
    val title: String,
    val whyThisPatternWorks: String,
    val formulaSteps: List<String>,
    val sentenceStems: List<String>,
    val exampleGood: String,
    val classicTraps: List<String>,
    val targetWordRange: IntRange
)

data class PatternChunkEvaluation(
    val chunkId: String,
    val chunkTitle: String,
    val scorePercent: Int,
    val passed: Boolean,
    val wordCount: Int,
    val slotChecks: List<PatternSlotCheck>,
    val weakestSlot: PatternSlotCheck?,
    val specificRecommendation: String,
    val beforeAfterUpgrade: String,
    val telemetryTag: String
)

data class StemMicroCheckpoint(
    val stageNumber: Int,
    val chunkId: String,
    val title: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val whyCorrect: String,
    val whyTrapFails: String
)

data class SubPatternMasteryState(
    val chunkId: String,
    val domain: PatternDomain,
    val trackKey: String,
    val orderIndex: Int,
    val title: String,
    val shortLabel: String,
    val attempts: Int,
    val passes: Int,
    val masteryPercent: Int,
    val consecutiveFails: Int,
    val recommendedScaffold: ScaffoldTier,
    val lastWeakSlotNote: String,
    val status: String
)

data class PatternAdaptiveProfile(
    val chunkStates: List<SubPatternMasteryState>,
    val weakestWritingChunk: SubPatternMasteryState?,
    val weakestSpeakingChunk: SubPatternMasteryState?,
    val weakestStemStage: SubPatternMasteryState?,
    val readyForFullWritingTrack: Map<String, Boolean>,
    val readyForFullSpeakingTrack: Map<String, Boolean>,
    val readyForColdStem: Boolean,
    val headlineInsight: String
)

/**
 * Pattern-First Chunked Mastery & Sub-Pattern Adaptive Engine.
 *
 * Breaks Writing, Speaking (Oral STEM / IELTS P1-P3 / Interview), and STEM problem-solving
 * into explicit, teachable atomic patterns ("pecahan pola"), evaluates each slot forensically,
 * tracks granular per-chunk mastery, and pinpoints the exact stuck stage so practice adapts
 * surgically instead of repeating generic full tasks.
 */
object PatternLearningEngine {

    val writingChunks: List<PatternChunkBlueprint> = listOf(
        // ==================== IELTS WRITING TASK 2 (4 PARAGRAPHS) ====================
        PatternChunkBlueprint(
            chunkId = "wr_t2_p1_intro",
            domain = PatternDomain.WRITING,
            trackKey = "IELTS_TASK2",
            orderIndex = 1,
            shortLabel = "P1 · Intro",
            title = "Paragraf 1: Paraphrase + Thesis + Roadmap",
            whyThisPatternWorks = "Penguji IELTS menilai Task Response sejak 3 kalimat pertama. Jika kamu menjiplak kata soal secara mentah, skor Lexical jatuh ke Band 5; pola Paraphrase + Posisi Jelas + 2 Alasan langsung mengunci jalur Band 7+.",
            formulaSteps = listOf(
                "Kalimat 1 (Paraphrase): Ubah struktur kalimat & sinonim prompt (overlap kata isi < 50%).",
                "Kalimat 2 (Thesis/Posisi): Nyatakan sikapmu dengan tegas dan akademik tanpa ragu.",
                "Kalimat 3 (Roadmap): Sebutkan 2 pilar argumen yang akan dibahas di Body 1 dan Body 2."
            ),
            sentenceStems = listOf(
                "In recent decades, [paraphrase topik] has sparked considerable debate regarding [isu].",
                "While some contend that [sisi lawan], I argue that [posisimu] primarily due to [alasan 1] and [alasan 2].",
                "This essay will examine how [pilar 1] and [pilar 2] outweigh the potential drawbacks."
            ),
            exampleGood = "As autonomous systems increasingly assume routine industrial tasks, debate has intensified over their net societal value. While temporary job displacement is a valid concern, I argue that the benefits strongly outweigh the drawbacks because automation elevates workplace safety and accelerates technical innovation.",
            classicTraps = listOf(
                "Menyalin frasa panjang soal apa adanya tanpa mengganti kosakata & tata bahasa.",
                "Lupa menyatakan posisi jelas (menulis 'both sides have pros and cons' tanpa stance).",
                "Langsung menulis contoh detail di Intro (contoh seharusnya di Paragraf 2/3)."
            ),
            targetWordRange = 35..68
        ),
        PatternChunkBlueprint(
            chunkId = "wr_t2_p2_body1",
            domain = PatternDomain.WRITING,
            trackKey = "IELTS_TASK2",
            orderIndex = 2,
            shortLabel = "P2 · Body 1",
            title = "Paragraf 2: Claim + Mekanisme + Contoh Konkret",
            whyThisPatternWorks = "Paragraf isi yang lemah hanya melempar daftar ide dangkal. Pola PEEL (Point -> Explain Mechanism -> Example -> Link) memaksa satu argumen dikupas mendalam secara kausal.",
            formulaSteps = listOf(
                "Kalimat 1 (Topic Sentence): 1 klaim utama yang langsung mendukung Thesis.",
                "Kalimat 2 (Mekanisme Kausal): Jelaskan MENGAPA/BAGAIMANA pakai because / consequently / leads to.",
                "Kalimat 3 (Contoh Spesifik): Beri 1 bukti teknis/nyata (for instance / such as) dengan dampak jelas.",
                "Kalimat 4 (Mini-Link): Simpulkan bagaimana bukti itu membuktikan klaim paragraf ini."
            ),
            sentenceStems = listOf(
                "The primary reason supporting this view is that [klaim utama].",
                "This occurs because [mekanisme sebab-akibat], which consequently leads to [dampak].",
                "For instance, in [konteks nyata/teknis], [contoh spesifik] has demonstrated [hasil terukur].",
                "Therefore, [kaitkan kembali ke posisi esai]."
            ),
            exampleGood = "A primary advantage of robotic automation is the dramatic reduction of human exposure to hazardous environments. Because autonomous platforms execute repetitive inspection without fatigue, operational error rates decline substantially. For instance, vision-guided drones inspecting high-voltage grids prevent electrical accidents while cutting downtime. Consequently, delegating dangerous tasks directly protects human lives.",
            classicTraps = listOf(
                "Menumpuk 3 ide berbeda dalam satu paragraf tanpa menjelaskan mekanismenya.",
                "Contoh terlalu klise/umum ('for example, many people use robots').",
                "Semua kalimat pendek tanpa klausa kompleks (because / which / whereas)."
            ),
            targetWordRange = 60..105
        ),
        PatternChunkBlueprint(
            chunkId = "wr_t2_p3_body2",
            domain = PatternDomain.WRITING,
            trackKey = "IELTS_TASK2",
            orderIndex = 3,
            shortLabel = "P3 · Body 2",
            title = "Paragraf 3: Concession + Rebuttal / Sudut Kedua",
            whyThisPatternWorks = "Untuk menembus Band 7.0+, penguji mencari nuansa kritis. Pola Concession ('Admittedly/While...') -> Rebuttal ('However...') menunjukkan kematangan berpikir akademik sekaligus otomatis membangun kalimat kompleks.",
            formulaSteps = listOf(
                "Kalimat 1 (Concession): Akui argumen lawan/risiko secara objektif ('Admittedly, ...' / 'While ...').",
                "Kalimat 2 (Rebuttal Turn): Balikkan dengan 'However,' atau 'Nevertheless,' + alasan struktural.",
                "Kalimat 3 (Analisis/Solusi): Jelaskan mitigasi atau bukti bahwa sisi utamamu lebih kuat.",
                "Kalimat 4 (Impact): Tutup dengan implikasi jangka panjang yang terukur."
            ),
            sentenceStems = listOf(
                "Admittedly, critics raise a legitimate concern that [argumen lawan].",
                "However, this challenge can be mitigated when [solusi/mekanisme struktural].",
                "Although [risiko jangka pendek] may arise initially, [dampak jangka panjang] ultimately prevails."
            ),
            exampleGood = "Admittedly, widespread automation can displace workers in low-skill assembly roles in the short term. However, historical industrial transitions demonstrate that targeted reskilling programs redirect labor toward higher-value maintenance and engineering positions. Although adjustment policies require sustained investment, the long-term productivity gains expand rather than shrink economic opportunity.",
            classicTraps = listOf(
                "Mengkontradiksi posisi sendiri dari Paragraf 1 (berubah haluan tanpa rebuttal).",
                "Lupa memakai konektor kontras (however / although / whereas / nevertheless).",
                "Memakai klaim absolut ('always', 'never', '100% impossible') tanpa hedging ('may', 'tends to')."
            ),
            targetWordRange = 60..105
        ),
        PatternChunkBlueprint(
            chunkId = "wr_t2_p4_conclusion",
            domain = PatternDomain.WRITING,
            trackKey = "IELTS_TASK2",
            orderIndex = 4,
            shortLabel = "P4 · Penutup",
            title = "Paragraf 4: Sintesis Thesis + Implikasi (Tanpa Ide Baru)",
            whyThisPatternWorks = "Kesimpulan yang kuat ringkas (2-3 kalimat), merangkum ulang kedua pilar dengan kosakata baru, dan menutup dengan proyeksi ke depan tanpa membuka argumen baru yang menggantung.",
            formulaSteps = listOf(
                "Kalimat 1 (Sinyal + Re-Thesis): Mulai dengan 'In conclusion,' lalu parafrase ulang posisimu (jangan copy P1).",
                "Kalimat 2 (Sintesis 2 Pilar): Rangkum singkat argumen Body 1 dan Body 2 dalam 1 kalimat padat.",
                "Kalimat 3 (Implikasi): Beri rekomendasi atau proyeksi masa depan yang rasional."
            ),
            sentenceStems = listOf(
                "In conclusion, while [risiko singkat], the evidence indicates that [parafrase thesis].",
                "By balancing [pilar 1] with [pilar 2], societies can maximize long-term benefits.",
                "Moving forward, policymakers should prioritize [langkah konkret] to sustain these gains."
            ),
            exampleGood = "In conclusion, despite transitional labor disruptions, autonomous technologies deliver net societal progress through safer operations and higher productivity. Going forward, aligning technical education with emerging engineering roles will ensure that these advances benefit the broader workforce.",
            classicTraps = listOf(
                "Memasukkan argumen atau contoh baru ('For example, ...') di paragraf kesimpulan.",
                "Menyalin mentah kalimat thesis dari Paragraf 1.",
                "Terlalu panjang (>70 kata) atau hanya 1 kalimat pendek (<25 kata)."
            ),
            targetWordRange = 30..65
        ),

        // ==================== IELTS WRITING TASK 1 (4 PARAGRAPHS) ====================
        PatternChunkBlueprint(
            chunkId = "wr_t1_p1_intro",
            domain = PatternDomain.WRITING,
            trackKey = "IELTS_TASK1",
            orderIndex = 1,
            shortLabel = "P1 · Intro Data",
            title = "Paragraf 1: Paraphrase Grafik, Variabel & Periode",
            whyThisPatternWorks = "Task 1 adalah laporan objektif, bukan esai opini. Paragraf 1 cukup 1-2 kalimat yang memparafrase jenis visual, variabel yang diukur, satuan, dan rentang tahun.",
            formulaSteps = listOf(
                "Sebutkan jenis data yang diparafrase (the chart / table / graph illustrates / compares).",
                "Ubah kata variabel & sebutkan satuan (in percentage / milliseconds / USD) serta rentang waktu.",
                "LARANGAN KERAS: Jangan tulis 'I think / I believe' atau opini pribadi."
            ),
            sentenceStems = listOf(
                "The chart compares [variabel yang diparafrase] across [kategori] between [tahun awal] and [tahun akhir].",
                "The table illustrates changes in [metrik] measured in [satuan] over a [N]-year period."
            ),
            exampleGood = "The chart compares latency and accuracy trade-offs across four edge-AI perception architectures evaluated on embedded hardware between 2021 and 2025, measured in milliseconds and mAP percentage.",
            classicTraps = listOf(
                "Memasukkan opini pribadi ('I think model A is great') yang langsung memotong skor Task Achievement.",
                "Menyalin 100% kalimat soal tanpa mengganti kata kerja/frase.",
                "Lupa menyebutkan satuan atau rentang waktu data."
            ),
            targetWordRange = 24..55
        ),
        PatternChunkBlueprint(
            chunkId = "wr_t1_p2_overview",
            domain = PatternDomain.WRITING,
            trackKey = "IELTS_TASK1",
            orderIndex = 2,
            shortLabel = "P2 · Overview",
            title = "Paragraf 2: Overview Tren Makro (Tanpa Angka Detail)",
            whyThisPatternWorks = "Di rubrik resmi IELTS Task 1, TANPA Overview yang jelas skor Task Achievement mentok di Band 5.0! Polanya: 'Overall,' + 2 tren terbesar/ekstrem TANPA menjejali angka detail.",
            formulaSteps = listOf(
                "Mulai langsung dengan penanda jelas: 'Overall,' atau 'In general,'.",
                "Sebutkan tren makro paling dominan (naik tajam / turun stabil / selalu tertinggi).",
                "Tambahkan 1 kontras/ekstrem terbesar antar kategori tanpa mengutip deretan angka rinci."
            ),
            sentenceStems = listOf(
                "Overall, [kategori A] experienced the sharpest upward trend, whereas [kategori B] remained the lowest throughout the period.",
                "In general, while overall efficiency improved across all groups, a pronounced gap persisted between [kelompok 1] and [kelompok 2]."
            ),
            exampleGood = "Overall, all four architectures achieved higher accuracy over the period, while inference latency declined substantially. Notably, quantized transformer models recorded the steepest improvement, whereas legacy CNN baselines lagged behind in both speed and precision.",
            classicTraps = listOf(
                "Memasukkan banyak angka persentase/angka detail di Overview (taruh angka di Body 1 & Body 2!).",
                "Menulis spekulasi penyebab ('probably because engineers worked hard') yang tidak ada di grafik.",
                "Tidak memakai penanda 'Overall,'."
            ),
            targetWordRange = 32..65
        ),
        PatternChunkBlueprint(
            chunkId = "wr_t1_p3_detail1",
            domain = PatternDomain.WRITING,
            trackKey = "IELTS_TASK1",
            orderIndex = 3,
            shortLabel = "P3 · Detail 1",
            title = "Paragraf 3: Kelompok Data Utama + Angka & Perbandingan",
            whyThisPatternWorks = "Jangan laporkan angka secara mekanis satu-per-satu seperti daftar belanja. Kelompokkan kategori tertinggi/fase awal lalu bandingkan memakai rasio, selisih, dan kata kerja tren.",
            formulaSteps = listOf(
                "Buka dengan kelompok fokus ('Turning to the leading group,' / 'In terms of ...').",
                "Sertakan angka spesifik + satuan (mis. 42%, 18 ms, 3.2x) untuk titik awal & akhir.",
                "Pakai kata perbandingan ('roughly double', 'surpassed', 'rose sharply from X to Y')."
            ),
            sentenceStems = listOf(
                "Turning to [kelompok utama], [kategori A] began at [angka awal] before surging to [angka akhir] by [tahun].",
                "Similarly, [kategori B] rose steadily from [X] to [Y], remaining roughly [rasio] higher than [kategori C]."
            ),
            exampleGood = "Turning to the top-performing systems, Model A started at 62% accuracy in 2021 before climbing sharply to 89% in 2025, while its latency fell by nearly half from 44 ms to 21 ms. Model B followed a comparable trajectory, reaching 84% with a 15-millisecond reduction.",
            classicTraps = listOf(
                "Tidak menyertakan angka konkret sama sekali.",
                "Hanya memakai 'increased / went up' berulang tanpa variasi atau perbandingan antar item.",
                "Lupa satuan (%, ms, tahun)."
            ),
            targetWordRange = 45..85
        ),
        PatternChunkBlueprint(
            chunkId = "wr_t1_p4_detail2",
            domain = PatternDomain.WRITING,
            trackKey = "IELTS_TASK1",
            orderIndex = 4,
            shortLabel = "P4 · Detail 2",
            title = "Paragraf 4: Kontras Kelompok Kedua & Titik Balik",
            whyThisPatternWorks = "Paragraf detail kedua melengkapi data minor/kontras dengan konektor perbandingan ('By contrast,', 'Whereas') agar Cohesion & Coherence naik ke Band 7+.",
            formulaSteps = listOf(
                "Buka dengan transisi kontras ('By contrast,' / 'Conversely,' / 'On the other hand,').",
                "Laporkan angka kelompok kedua atau kategori terendah/stagnan secara presisi.",
                "Tutup dengan perbandingan selisih akhir atau titik perpotongan data."
            ),
            sentenceStems = listOf(
                "By contrast, [kelompok kedua] showed a far more modest shift, moving from [X] to [Y].",
                "Whereas [A] peaked at [angka], [B] plateaued at roughly [angka], leaving a gap of [selisih]."
            ),
            exampleGood = "By contrast, legacy architectures showed only marginal progress, edging up from 54% to 61% over the same five-year span. Whereas compact edge models cut latency below 25 ms, the baseline plateaued near 58 ms, widening the final efficiency gap to more than twofold.",
            classicTraps = listOf(
                "Menulis kesimpulan opini ('In conclusion, everyone should buy Model A').",
                "Tidak memakai konektor kontras antara Detail 1 dan Detail 2.",
                "Mengulang kalimat overview tanpa angka baru."
            ),
            targetWordRange = 40..80
        ),

        // ==================== RESEARCH ABSTRACT / ENGINEERING SOP (4 CHUNKS) ====================
        PatternChunkBlueprint(
            chunkId = "wr_res_p1_gap",
            domain = PatternDomain.WRITING,
            trackKey = "RESEARCH",
            orderIndex = 1,
            shortLabel = "C1 · Gap",
            title = "Bagian 1: Konteks Domain & Research Gap Spesifik",
            whyThisPatternWorks = "Reviewer paper IEEE/ICRA/CVPR dan komite beasiswa (GKS/MEXT/ETH) langsung mengecek apakah kamu bisa merumuskan masalah teknis nyata (failure mode), bukan jargon umum.",
            formulaSteps = listOf(
                "Kalimat 1: Konteks aplikasi (autonomous navigation / precision control / edge perception).",
                "Kalimat 2: Bottleneck / failure mode spesifik di metode eksisting (drift, latency, occlusion, noise).",
                "Kalimat 3: Mengapa solusi sebelumnya gagal di kondisi batas tersebut."
            ),
            sentenceStems = listOf(
                "Reliable [sistem] is critical for [aplikasi], yet existing [metode lama] degrade severely under [kondisi ekstrem].",
                "Specifically, prior approaches suffer from [bottleneck teknis] because [akar masalah matematis/fisik]."
            ),
            exampleGood = "Accurate state estimation is essential for GPS-denied autonomous drones, yet standard monocular visual odometry suffers severe scale drift under rapid yaw motion and low-texture scenes. Specifically, loosely coupled pipelines fail to bound gyroscope bias accumulation during motion blur.",
            classicTraps = listOf(
                "Terlalu bombastis dan umum ('AI is the future of humanity').",
                "Tidak menyebut akar masalah teknis/fisik yang terukur."
            ),
            targetWordRange = 35..70
        ),
        PatternChunkBlueprint(
            chunkId = "wr_res_p2_method",
            domain = PatternDomain.WRITING,
            trackKey = "RESEARCH",
            orderIndex = 2,
            shortLabel = "C2 · Metode",
            title = "Bagian 2: Pendekatan Inti & Intuisi Matematis",
            whyThisPatternWorks = "Menunjukkan keahlian engineering: sebutkan arsitektur/algoritma yang diusulkan DAN mekanisme matematisnya secara ringkas dan presisi.",
            formulaSteps = listOf(
                "Mulai dengan 'To address this limitation, we propose / implement ...'",
                "Sebutkan komponen kunci + prinsip matematis (Kalman fusion, convex QP, quantized attention, LQR).",
                "Jelaskan secara singkat bagaimana mekanisme ini memotong bottleneck dari C1."
            ),
            sentenceStems = listOf(
                "To address this gap, we propose [nama metode/arsitektur] that tightly couples [komponen 1] with [komponen 2].",
                "By formulating [masalah] as [formulasi matematis], the system suppresses [sumber error] in real time."
            ),
            exampleGood = "To address this limitation, we implement a tightly coupled Extended Kalman Filter fusing IMU pre-integration with optical-flow keypoints. By gating outlier tracks via Mahalanobis distance before state updates, the estimator suppresses visual blur divergence while preserving deterministic sub-millisecond updates.",
            classicTraps = listOf(
                "Hanya menyebut nama library ('we use PyTorch') tanpa intuisi matematis/algoritmik.",
                "Kalimat terlalu panjang (>40 kata) tanpa struktur sebab-akibat."
            ),
            targetWordRange = 40..75
        ),
        PatternChunkBlueprint(
            chunkId = "wr_res_p3_result",
            domain = PatternDomain.WRITING,
            trackKey = "RESEARCH",
            orderIndex = 3,
            shortLabel = "C3 · Hasil",
            title = "Bagian 3: Evaluasi Kuantitatif, Baseline & Ablation",
            whyThisPatternWorks = "Klaim tanpa angka & baseline ditolak di semua riset teknik. Pola Benchmark + Delta Kuantitatif + Ablation membuktikan validitas eksperimen.",
            formulaSteps = listOf(
                "Sebutkan dataset / hardware uji (EuRoC, KITTI, Jetson Orin, simulasi Monte Carlo).",
                "Tulis angka perbaikan dibanding baseline (RMSE turun X%, latensi Y ms, FPS Z).",
                "Tambahkan 1 hasil ablation (membuktikan komponen kuncimu yang memberi kontribusi nyata)."
            ),
            sentenceStems = listOf(
                "Evaluated on [benchmark/hardware], our method reduces [metrik error] by [X]% compared to [baseline] at [Y] Hz.",
                "Ablation experiments confirm that removing [komponen kunci] degrades accuracy by [Z]%."
            ),
            exampleGood = "Evaluated across 500 Monte Carlo trajectories and EuRoC sequences, the pipeline reduces translation RMSE by 34% compared to visual-only baselines while running at 120 Hz on an edge CPU. Ablation tests confirm that Mahalanobis gating alone eliminates 78% of divergence spikes.",
            classicTraps = listOf(
                "Menulis 'the results are very good and fast' tanpa satu pun angka atau baseline.",
                "Tidak menyebut di lingkungan/dataset apa pengujian dilakukan."
            ),
            targetWordRange = 35..70
        ),
        PatternChunkBlueprint(
            chunkId = "wr_res_p4_impact",
            domain = PatternDomain.WRITING,
            trackKey = "RESEARCH",
            orderIndex = 4,
            shortLabel = "C4 · Dampak",
            title = "Bagian 4: Implikasi Engineering, Batasan & Kecocokan Riset",
            whyThisPatternWorks = "Penutup akademik yang jujur terhadap batasan (limitation) + jelas mengaitkan arah riset masa depan membedakan kandidat peneliti sejati dari pelamar biasa.",
            formulaSteps = listOf(
                "Simpulkan implikasi praktis ke sistem dunia nyata.",
                "Akui 1 batasan jujur (mis. kondisi gelap ekstrem / beban komputasi) dengan nada ilmiah.",
                "Kaitkan langsung ke arah riset lanjutan atau program S1/lab tujuan."
            ),
            sentenceStems = listOf(
                "These findings demonstrate that [implikasi utama] is feasible within strict edge power budgets.",
                "Although extreme [batasan] remains challenging, future work will integrate [arah lanjut] to advance [tujuan riset]."
            ),
            exampleGood = "These findings demonstrate that drift-bounded autonomous navigation is achievable on low-power embedded processors. Although prolonged pitch-dark flights still degrade visual cues, future work will integrate event-camera streams to support resilient autonomy research during undergraduate training.",
            classicTraps = listOf(
                "Klaim sempurna tanpa mengakui batasan sistem.",
                "Berubah menjadi bahasa informal/emosional."
            ),
            targetWordRange = 30..65
        )
    )

    val speakingChunks: List<PatternChunkBlueprint> = listOf(
        // ==================== ORAL STEM / MATH DEFENSE (4 CHUNKS) ====================
        PatternChunkBlueprint(
            chunkId = "sp_oral_c1_frame",
            domain = PatternDomain.SPEAKING,
            trackKey = "ORAL_MATH",
            orderIndex = 1,
            shortLabel = "1 · Identifikasi",
            title = "Bagian 1: Kenali Soal, Diketahui & Syarat Domain",
            whyThisPatternWorks = "Saat gugup di wawancara teknis (Debrecen/GKS/MEXT), otak sering blank di 5 detik pertama dan keluar 'hmmmm/eeee'. Pola pembuka baku membuat mulut langsung jalan stabil sambil otak menyiapkan perhitungan.",
            formulaSteps = listOf(
                "Sebutkan tipe soal dalam 1 kalimat ('This is a radical / quadratic / mechanics problem...').",
                "Bacakan besaran/persamaan yang diketahui secara terstruktur.",
                "Kunci syarat domain atau satuan SI SEBELUM menghitung ('First, we must ensure x >= 2 / SI units')."
            ),
            sentenceStems = listOf(
                "First, let me identify the problem structure: we are given [persamaan/data] and asked to find [target].",
                "Before calculating, I lock the key constraint: [syarat domain / satuan SI]."
            ),
            exampleGood = "First, this is a radical equation where square root of x plus 18 equals x minus 2. Before squaring both sides, I lock the domain constraint: the right-hand side must be non-negative, so x must be greater than or equal to 2.",
            classicTraps = listOf(
                "Diam terlalu lama (>4 detik) atau langsung bergumam 'hmmm... eeee...' tanpa kalimat pembuka.",
                "Langsung melompat ke angka jawaban tanpa menyebut apa yang diketahui dan batas syaratnya."
            ),
            targetWordRange = 18..48
        ),
        PatternChunkBlueprint(
            chunkId = "sp_oral_c2_law",
            domain = PatternDomain.SPEAKING,
            trackKey = "ORAL_MATH",
            orderIndex = 2,
            shortLabel = "2 · Prinsip",
            title = "Bagian 2: Pilih Rumus / Hukum Inti & Alasannya",
            whyThisPatternWorks = "Pewawancara universitas riset menilai MENGAPA kamu memilih metode tersebut, bukan sekadar menghafal rumus.",
            formulaSteps = listOf(
                "Sebutkan hukum/teorema yang dipakai ('I will apply Vieta's theorem / Conservation of energy / Kalman update').",
                "Jelaskan 1 kalimat ALASAN memilihnya ('Because ... allows us to avoid ...')."
            ),
            sentenceStems = listOf(
                "To solve this cleanly, I will apply [hukum/metode] because [alasan first-principles].",
                "Instead of brute-forcing [cara lambat], using [prinsip inti] simplifies the expression directly."
            ),
            exampleGood = "To isolate x, I will square both sides to remove the square root, because squaring is the inverse operation of a square root. However, since squaring can introduce extraneous roots, I will keep my domain constraint ready for validation.",
            classicTraps = listOf(
                "Hanya menyebut 'I use formula' tanpa menyebut nama hukum atau alasannya.",
                "Memakai filler 'like / basically / you know' berulang."
            ),
            targetWordRange = 16..45
        ),
        PatternChunkBlueprint(
            chunkId = "sp_oral_c3_steps",
            domain = PatternDomain.SPEAKING,
            trackKey = "ORAL_MATH",
            orderIndex = 3,
            shortLabel = "3 · Langkah",
            title = "Bagian 3: Jelaskan Langkah Transformasi Berurutan",
            whyThisPatternWorks = "Penanda urutan ('Next', 'Then', 'Substituting', 'Simplifying') menjaga pendengar tetap ikut alurmu dan menghilangkan jeda gagap di tengah hitungan.",
            formulaSteps = listOf(
                "Gunakan minimal 2 penanda urutan ('Step one...', 'Next...', 'Then...').",
                "Sebutkan operasi aljabar/substitusi angka secara eksplisit.",
                "Nyatakan bentuk antara / kandidat nilai yang diperoleh."
            ),
            sentenceStems = listOf(
                "Next, expanding the right side gives [ekspresi], and moving all terms to one side yields [persamaan].",
                "Then, factoring / substituting [angka] gives us [hasil antara]."
            ),
            exampleGood = "Next, squaring gives x plus 18 equals x squared minus 4x plus 4. Moving all terms to the right side yields x squared minus 5x minus 14 equals zero. Factoring this into x plus 2 times x minus 7 gives two candidates: minus 2 and 7.",
            classicTraps = listOf(
                "Melompat dari soal langsung ke hasil tanpa menyebut langkah transformasi.",
                "Tidak memakai kata transisi sehingga terdengar terputus-putus."
            ),
            targetWordRange = 22..60
        ),
        PatternChunkBlueprint(
            chunkId = "sp_oral_c4_verify",
            domain = PatternDomain.SPEAKING,
            trackKey = "ORAL_MATH",
            orderIndex = 4,
            shortLabel = "4 · Verifikasi",
            title = "Bagian 4: Cek Batas / Satuan & Kesimpulan Tegas",
            whyThisPatternWorks = "Menutup penjelasan STEM dengan sanity check (domain, akar palsu, atau dimensi satuan) adalah ciri khas kandidat standar MIT/ETH/TU Delft.",
            formulaSteps = listOf(
                "Lakukan uji balik / cek syarat ('Checking against our constraint...', 'Substituting back...').",
                "Nyatakan jawaban final dengan tegas ('Therefore, the final valid answer is ...')."
            ),
            sentenceStems = listOf(
                "Finally, checking our domain constraint confirms that [kandidat ditolak] fails, while [kandidat valid] holds.",
                "Therefore, the final answer is [nilai akhir + satuan], which is physically/mathematically consistent."
            ),
            exampleGood = "Finally, testing both candidates shows minus 2 violates x greater than or equal to 2 and produces 4 equals minus 4, so it is extraneous. Testing 7 gives square root of 25 equals 5, which holds. Therefore, the only valid real solution is 7.",
            classicTraps = listOf(
                "Berhenti mendadak tanpa kalimat penutup ('Therefore...').",
                "Lupa memverifikasi tanda, satuan, atau akar palsu."
            ),
            targetWordRange = 16..50
        ),

        // ==================== IELTS SPEAKING PART 1 (AREA PATTERN - 3 CHUNKS) ====================
        PatternChunkBlueprint(
            chunkId = "sp_p1_c1_answer",
            domain = PatternDomain.SPEAKING,
            trackKey = "IELTS_PART1",
            orderIndex = 1,
            shortLabel = "1 · Jawab Langsung",
            title = "Part 1 · Bagian 1: Direct Answer (Tanpa Muter-Muter)",
            whyThisPatternWorks = "Pola AREA (Answer -> Reason -> Example -> Alternative/Wrap). Di Part 1 jangan jawab cuma 'Yes/No', tapi langsung jawab 1 kalimat penuh dengan memparafrase pertanyaan.",
            formulaSteps = listOf(
                "Jawab langsung (Definitely / Actually, I tend to / To be honest, ...).",
                "Parafrase kata kunci pertanyaan dalam 1 kalimat natural."
            ),
            sentenceStems = listOf(
                "Definitely, I spend quite a bit of time [aktivitas/topik] whenever I get the chance.",
                "To be honest, I'm much more of a [tipe/preferensi] person, especially when it comes to [topik]."
            ),
            exampleGood = "Definitely, I genuinely enjoy spending my evenings building small robotics simulations because it keeps my analytical thinking sharp.",
            classicTraps = listOf(
                "Hanya menjawab 2-3 kata ('Yes, I like it').",
                "Memulai dengan 'Hmmm... let me think... eeee...'."
            ),
            targetWordRange = 12..30
        ),
        PatternChunkBlueprint(
            chunkId = "sp_p1_c2_reason",
            domain = PatternDomain.SPEAKING,
            trackKey = "IELTS_PART1",
            orderIndex = 2,
            shortLabel = "2 · Alasan",
            title = "Part 1 · Bagian 2: Alasan Utama (Reason + Mekanisme)",
            whyThisPatternWorks = "Menambahkan kata sambung alasan ('Mainly because...', 'The biggest reason is...') langsung menaikkan Fluency & Grammatical Range tanpa perlu mikir lama.",
            formulaSteps = listOf(
                "Sambungkan dengan penanda alasan ('Mainly because...', 'The primary reason is that...').",
                "Jelaskan manfaat/rasa yang kamu dapat secara spesifik."
            ),
            sentenceStems = listOf(
                "The main reason is that it helps me [manfaat spesifik] rather than just [kebalikannya].",
                "Mainly because whenever I [aksi], I immediately notice [efek positif]."
            ),
            exampleGood = "The main reason is that seeing mathematical equations actually control a moving system makes abstract theory click much faster than just reading textbook formulas.",
            classicTraps = listOf(
                "Alasan terlalu generik ('because it is good and interesting').",
                "Berhenti tanpa memakai kata sambung sebab-akibat."
            ),
            targetWordRange = 15..38
        ),
        PatternChunkBlueprint(
            chunkId = "sp_p1_c3_example",
            domain = PatternDomain.SPEAKING,
            trackKey = "IELTS_PART1",
            orderIndex = 3,
            shortLabel = "3 · Contoh/Kontras",
            title = "Part 1 · Bagian 3: Contoh Spesifik / Kontras Waktu",
            whyThisPatternWorks = "Menambahkan 1 contoh konkret atau perbandingan dulu-vs-sekarang otomatis melengkapi jawaban Part 1 menjadi durasi ideal 20-30 detik dengan variasi tenses.",
            formulaSteps = listOf(
                "Beri 1 contoh konkret terbaru ('For instance, last week...') ATAU kontras dulu vs sekarang ('Used to... now...').",
                "Tutup dengan 1 frasa singkat natural."
            ),
            sentenceStems = listOf(
                "For instance, just last week I [contoh spesifik], which turned out to be really rewarding.",
                "Compared to a couple of years ago when I used to [dulu], nowadays I prefer [sekarang]."
            ),
            exampleGood = "For instance, just last weekend I tuned a simple PID controller in Python to stabilize a simulated pendulum, and watching the oscillation settle within two seconds felt genuinely rewarding.",
            classicTraps = listOf(
                "Terlalu abstrak tanpa waktu/tempat/contoh nyata.",
                "Lupa variasi tenses (past vs present)."
            ),
            targetWordRange = 15..42
        ),

        // ==================== IELTS SPEAKING PART 2 (CUE CARD 4-CHUNK PATTERN) ====================
        PatternChunkBlueprint(
            chunkId = "sp_p2_c1_object",
            domain = PatternDomain.SPEAKING,
            trackKey = "IELTS_PART2",
            orderIndex = 1,
            shortLabel = "1 · Objek",
            title = "Part 2 · Bagian 1: Perkenalkan Objek / Topik (Hook)",
            whyThisPatternWorks = "Cue Card 2 menit terasa menakutkan jika dipikirkan sekaligus. Pecah menjadi 4 blok berurutan: Objek -> Kapan/Asal Mula -> Kenapa Suka (2 sudut) -> Dampak/Masa Depan!",
            formulaSteps = listOf(
                "Buka tegas: 'I'd like to talk about [objek/proyek/teknologi spesifik].'",
                "Deskripsikan 1-2 ciri fisiknya/fungsinya secara konkret agar pendengar bisa membayangkan."
            ),
            sentenceStems = listOf(
                "I'd like to talk about [objek/topik], which is essentially [definisi singkat & konkret].",
                "What makes it stand out immediately is [ciri khas visual/teknis]."
            ),
            exampleGood = "I'd like to talk about an autonomous drone stabilization simulator I built in Python, which is a lightweight physics environment that tests how sensor fusion keeps a quadcopter level under wind gusts.",
            classicTraps = listOf(
                "Pembukaan kabur tanpa menyebut objek spesifik.",
                "Langsung melompat ke alasan sebelum mengenalkan apa objeknya."
            ),
            targetWordRange = 18..42
        ),
        PatternChunkBlueprint(
            chunkId = "sp_p2_c2_origin",
            domain = PatternDomain.SPEAKING,
            trackKey = "IELTS_PART2",
            orderIndex = 2,
            shortLabel = "2 · Kapan/Awal",
            title = "Part 2 · Bagian 2: Kapan & Bagaimana Awal Mulanya (Past Tense)",
            whyThisPatternWorks = "Slot Origin melatih narasi Past Tense (wajib untuk Grammatical Range IELTS!) dan memberi cerita kronologis yang mudah diingat tanpa hafalan.",
            formulaSteps = listOf(
                "Sebutkan waktu/momen spesifik ('I first came across it back in...', 'It started about a year ago when...').",
                "Ceritakan konteks awal atau kesulitan pertama yang membuatmu penasaran."
            ),
            sentenceStems = listOf(
                "I first got interested in it around [waktu], when I was [konteks/aktivitas].",
                "Initially, I struggled to understand [kesulitan awal], so I decided to [tindakan awal]."
            ),
            exampleGood = "I first came across this idea about a year ago when I watched a documentary on how self-driving cars fuse LiDAR and cameras. Initially, I struggled to grasp how noisy measurements become smooth trajectories, so I started coding a tiny 1D version from scratch.",
            classicTraps = listOf(
                "Lupa memakai penanda waktu lampau (past tense / when / initially).",
                "Cerita terlalu singkat (cuma 1 kalimat)."
            ),
            targetWordRange = 20..50
        ),
        PatternChunkBlueprint(
            chunkId = "sp_p2_c3_why",
            domain = PatternDomain.SPEAKING,
            trackKey = "IELTS_PART2",
            orderIndex = 3,
            shortLabel = "3 · Kenapa Suka",
            title = "Part 2 · Bagian 3: Kenapa Suka / Penting (2 Sudut Alasan)",
            whyThisPatternWorks = "Ini inti 45 detik dari Cue Card. Membagi alasan menjadi 2 sudut ('First/What fascinates me most...' + 'On top of that...') menjamin kamu tidak kehabisan kata di tengah 2 menit.",
            formulaSteps = listOf(
                "Sudut 1 (Intelektual/Teknis): 'What fascinates me most is that ...'",
                "Sudut 2 (Praktis/Personal): 'On top of that / Besides, ...'",
                "Selipkan 1 detail konkret agar bukan klise."
            ),
            sentenceStems = listOf(
                "What fascinates me most about it is [alasan 1], because [penjelasan].",
                "On top of that, it also [alasan 2], which makes the whole experience genuinely engaging."
            ),
            exampleGood = "What fascinates me most about it is how pure linear algebra turns raw noisy numbers into real-world stability. On top of that, whenever I tweak a parameter and watch the error curve converge, I get instant visual feedback that textbooks never provide.",
            classicTraps = listOf(
                "Hanya menyebut 1 alasan dangkal lalu macet diam.",
                "Mengulang kata 'good / nice / interesting' terus-menerus."
            ),
            targetWordRange = 24..58
        ),
        PatternChunkBlueprint(
            chunkId = "sp_p2_c4_impact",
            domain = PatternDomain.SPEAKING,
            trackKey = "IELTS_PART2",
            orderIndex = 4,
            shortLabel = "4 · Dampak",
            title = "Part 2 · Bagian 4: Dampak Nyata & Refleksi Masa Depan",
            whyThisPatternWorks = "Penutup reflektif ('Looking back...', 'In the future...') menyatukan Past -> Present -> Future tenses dalam satu pidato, sinyal kuat Band 7.0-8.0.",
            formulaSteps = listOf(
                "Buka penutup: 'Looking back,' atau 'Overall, this experience...'",
                "Sebutkan bagaimana objek/pengalaman ini mengubah caramu belajar atau tujuan masa depanmu."
            ),
            sentenceStems = listOf(
                "Looking back, this has completely shaped how I approach [bidang/kebiasaan].",
                "In the future, I hope to expand on this during my undergraduate studies in [tujuan]."
            ),
            exampleGood = "Looking back, building that small simulator completely changed how I study math; I no longer see matrices as dry symbols. In the future, I hope to scale these skills into real-time perception systems for autonomous robotics.",
            classicTraps = listOf(
                "Mengakhiri pidato dengan 'That's all, thank you' tanpa refleksi dampak.",
                "Tidak ada proyeksi masa depan (future frame)."
            ),
            targetWordRange = 18..48
        ),

        // ==================== TECHNICAL & SCHOLARSHIP INTERVIEW / PART 3 (4 CHUNKS) ====================
        PatternChunkBlueprint(
            chunkId = "sp_int_c1_stance",
            domain = PatternDomain.SPEAKING,
            trackKey = "INTERVIEW",
            orderIndex = 1,
            shortLabel = "1 · Konteks/Stance",
            title = "Interview · Bagian 1: Konteks Tajam / Posisi Analitis",
            whyThisPatternWorks = "Panel profesor (GKS/SH/MIT) menguji kejernihan berpikir sejak kalimat pertama. Langsung nyatakan konteks/posisi inti dalam 1-2 kalimat terstruktur.",
            formulaSteps = listOf(
                "Nyatakan posisi atau konteks proyek secara tegas dan ringkas.",
                "Sebutkan tujuan atau masalah utama yang sedang dibahas."
            ),
            sentenceStems = listOf(
                "From an engineering perspective, I believe [posisi utama] because [konteks].",
                "In my recent project on [topik], the core objective was to achieve [target spesifik]."
            ),
            exampleGood = "From an engineering perspective, I believe reliable sensor fusion matters more than raw model size on edge robots, because real-world deployment faces strict latency and power ceilings.",
            classicTraps = listOf(
                "Bertele-tele menceritakan biografi dari SD tanpa menjawab pertanyaan.",
                "Tidak menyatakan posisi/tujuan jelas."
            ),
            targetWordRange = 16..42
        ),
        PatternChunkBlueprint(
            chunkId = "sp_int_c2_mech",
            domain = PatternDomain.SPEAKING,
            trackKey = "INTERVIEW",
            orderIndex = 2,
            shortLabel = "2 · Bottleneck",
            title = "Interview · Bagian 2: Akar Masalah / Tradeoff Teknis",
            whyThisPatternWorks = "Menyebut tradeoff (akurasi vs latensi, bias vs variance, biaya vs reliabilitas) membuktikan kamu berpikir seperti engineer, bukan penghafal teori.",
            formulaSteps = listOf(
                "Jelaskan kendala/bottleneck utamanya ('The main bottleneck was...').",
                "Sebutkan tradeoff teknis ('However, increasing X caused Y...')."
            ),
            sentenceStems = listOf(
                "The main technical bottleneck was [masalah spesifik], where [kondisi] caused [kegagalan].",
                "There is a fundamental trade-off between [faktor A] and [faktor B]."
            ),
            exampleGood = "The main technical bottleneck was IMU drift during aggressive turns; relying solely on accelerometers amplified position error quadratically over time, whereas heavy camera processing exceeded our 20-millisecond loop budget.",
            classicTraps = listOf(
                "Tidak menyebut penyebab atau tradeoff teknis sama sekali."
            ),
            targetWordRange = 18..48
        ),
        PatternChunkBlueprint(
            chunkId = "sp_int_c3_action",
            domain = PatternDomain.SPEAKING,
            trackKey = "INTERVIEW",
            orderIndex = 3,
            shortLabel = "3 · Aksi & Angka",
            title = "Interview · Bagian 3: Keputusan Teknis & Bukti Terukur",
            whyThisPatternWorks = "Pola STAR-Engineering mewajibkan 1 aksi teknis konkret + 1 angka hasil (persentase, ms, RMSE, akurasi) agar kredibel di depan profesor.",
            formulaSteps = listOf(
                "Sebutkan metode/algoritma yang kamu bangun ('So I designed / implemented...').",
                "Sertakan minimal 1 bukti angka/metrik hasil ('reducing error by 30% / running at 60 FPS')."
            ),
            sentenceStems = listOf(
                "Therefore, I implemented [algoritma/solusi] using [alat], which reduced [metrik] by [angka]%.",
                "By validating with [eksperimen], we confirmed [hasil kuantitatif]."
            ),
            exampleGood = "Therefore, I implemented a discrete Kalman filter with outlier gating in Python, which cut heading RMSE by 38 percent while keeping loop latency under 4 milliseconds.",
            classicTraps = listOf(
                "Hanya bilang 'we fixed it and it worked well' tanpa menyebutkan metode dan angka."
            ),
            targetWordRange = 18..48
        ),
        PatternChunkBlueprint(
            chunkId = "sp_int_c4_fit",
            domain = PatternDomain.SPEAKING,
            trackKey = "INTERVIEW",
            orderIndex = 4,
            shortLabel = "4 · Fit & Visi",
            title = "Interview · Bagian 4: Counter-View / Refleksi & Fit Kampus",
            whyThisPatternWorks = "Menutup jawaban wawancara dengan mengaitkan pembelajaranmu ke kurikulum/lab universitas target langsung menjawab pertanyaan implisit pewawancara: 'Why us?'.",
            formulaSteps = listOf(
                "Tunjukkan kesadaran akan batasan atau sudut pandang lain ('While ... still requires work').",
                "Hubungkan ke program S1 / lab Perception & Autonomy targetmu."
            ),
            sentenceStems = listOf(
                "While [batasan/sudut lain] remains an open challenge, this experience prepared me to contribute to [kurikulum/lab].",
                "That is precisely why I am eager to pursue [program] and build real-time autonomy systems."
            ),
            exampleGood = "While multi-sensor calibration in extreme weather remains an open challenge, this foundation prepared me to dive into control theory and computer vision courses in your computer science program.",
            classicTraps = listOf(
                "Penutup generik ('I want to study abroad because it is a great country')."
            ),
            targetWordRange = 16..45
        )
    )

    val stemStageBlueprints: List<PatternChunkBlueprint> = listOf(
        PatternChunkBlueprint(
            chunkId = "stem_s1_pattern_trap",
            domain = PatternDomain.STEM,
            trackKey = "STEM_CORE",
            orderIndex = 1,
            shortLabel = "Tahap 1 · Pola",
            title = "Tahap 1: Kenali Pola Soal & Kunci Syarat/Jebakan",
            whyThisPatternWorks = "80% kesalahan ujian beasiswa & riset terjadi di 10 detik pertama sebelum menghitung: salah mengenali pola, lupa syarat domain akar/log, lupa kuadran, atau lupa satuan SI.",
            formulaSteps = listOf(
                "Identifikasi arketipe soal (Akar / Vieta / Diskriminan / Limit 0/0 / Hukum Kekekalan / Kalman / Rayleigh).",
                "Kunci syarat batas atau jebakan nomor 1 SEBELUM menulis angka."
            ),
            sentenceStems = listOf(
                "Pola soal ini adalah [...]; syarat batas yang wajib dikunci dulu adalah [...]."
            ),
            exampleGood = "Untuk sqrt(x + 18) = x - 2, kunci dulu x - 2 >= 0 -> x >= 2 sebelum menguadratkan.",
            classicTraps = listOf("Langsung menghitung secara refleks tanpa mengunci domain/satuan."),
            targetWordRange = 1..50
        ),
        PatternChunkBlueprint(
            chunkId = "stem_s2_setup_law",
            domain = PatternDomain.STEM,
            trackKey = "STEM_CORE",
            orderIndex = 2,
            shortLabel = "Tahap 2 · Rumus",
            title = "Tahap 2: Susun Hukum & Langkah Transformasi Pertama",
            whyThisPatternWorks = "Menulis bentuk simbolik dan langkah pertama yang benar mencegah kebuntuan total ('No Clue') dan memotong separuh risiko salah aljabar.",
            formulaSteps = listOf(
                "Tulis rumus/hukum inti secara simbolik dulu (sebelum substitusi angka).",
                "Lakukan transformasi langkah 1 dengan hati-hati pada ekspansi kuadrat, tanda kurung, dan pecahan."
            ),
            sentenceStems = listOf(
                "Hukum/transformasi pertama yang tepat adalah [...], bukan jebakan [...]."
            ),
            exampleGood = "Kuadratkan kedua ruas: x + 18 = (x - 2)^2 = x^2 - 4x + 4 (jangan lupa suku tengah -4x!).",
            classicTraps = listOf("Salah menjabarkan (a - b)^2 menjadi a^2 - b^2, atau menukar seri/paralel kapasitor."),
            targetWordRange = 1..50
        ),
        PatternChunkBlueprint(
            chunkId = "stem_s3_calc_precision",
            domain = PatternDomain.STEM,
            trackKey = "STEM_CORE",
            orderIndex = 3,
            shortLabel = "Tahap 3 · Hitung",
            title = "Tahap 3: Eksekusi Hitung & Anti-Salah Tanda/Salin",
            whyThisPatternWorks = "Banyak peserta paham konsep tapi gugur karena minus ganda, salah pindah ruas, atau salah menyalin hasil dari coretan ke kolom jawaban.",
            formulaSteps = listOf(
                "Tulis tiap baris manipulasi rapi di Canvas (1 langkah per baris).",
                "Cek ulang tanda minus ganda (-(-a) = +a) dan kecocokan angka coretan vs input akhir."
            ),
            sentenceStems = listOf("Sederhanakan bertahap per baris, lalu pastikan angka akhir cocok dengan coretan."),
            exampleGood = "x^2 - 5x - 14 = 0 -> (x + 2)(x - 7) = 0 -> kandidat x = -2 dan x = 7.",
            classicTraps = listOf("Salah tanda saat pindah ruas atau salah ketik hasil coretan."),
            targetWordRange = 1..50
        ),
        PatternChunkBlueprint(
            chunkId = "stem_s4_verify_guard",
            domain = PatternDomain.STEM,
            trackKey = "STEM_CORE",
            orderIndex = 4,
            shortLabel = "Tahap 4 · Validasi",
            title = "Tahap 4: Validasi Akar Palsu, Batas & Dimensi Satuan",
            whyThisPatternWorks = "Langkah validasi 10 detik menyaring akar palsu (extraneous root), probabilitas > 1, atau satuan salah sebelum menekan Periksa.",
            formulaSteps = listOf(
                "Substitusikan balik kandidat ke persamaan awal / syarat domain Tahap 1.",
                "Cek apakah soal meminta nilai x, jumlah akar, komplemen (1 - P), atau satuan tertentu."
            ),
            sentenceStems = listOf("Uji balik: kandidat yang melanggar domain/satuan dibuang."),
            exampleGood = "Uji x = -2: sqrt(16) = 4 != -4 (gugur). Uji x = 7: sqrt(25) = 5 == 5 (VALID).",
            classicTraps = listOf("Berhenti di langkah faktorisasi tanpa menguji balik akar palsu."),
            targetWordRange = 1..50
        )
    )

    val allBlueprints: List<PatternChunkBlueprint> = writingChunks + speakingChunks + stemStageBlueprints

    fun writingChunksForTrack(track: String): List<PatternChunkBlueprint> =
        writingChunks.filter { it.trackKey == track }.sortedBy { it.orderIndex }

    fun speakingChunksForTrack(trackKey: String): List<PatternChunkBlueprint> =
        speakingChunks.filter { it.trackKey == trackKey }.sortedBy { it.orderIndex }

    fun blueprintById(chunkId: String): PatternChunkBlueprint? =
        allBlueprints.firstOrNull { it.chunkId == chunkId }

    fun speakingTrackKeyForUi(oralMode: Int, ieltsPart: String? = null): String = when (oralMode) {
        0 -> "ORAL_MATH"
        1 -> when {
            ieltsPart?.contains("Part 2", ignoreCase = true) == true -> "IELTS_PART2"
            ieltsPart?.contains("Part 3", ignoreCase = true) == true -> "INTERVIEW"
            else -> "IELTS_PART1"
        }
        else -> "INTERVIEW"
    }

    // =========================================================================
    // 1. FORENSIC WRITING CHUNK EVALUATOR (1 PARAGRAPH = 1 SURGICAL PATTERN)
    // =========================================================================

    private val commonFunctionWords = setOf(
        "the", "and", "for", "that", "this", "with", "from", "are", "was", "were", "have", "has",
        "had", "not", "but", "can", "will", "into", "their", "they", "them", "its", "than", "then",
        "also", "more", "most", "very", "only", "when", "what", "which", "while", "where", "there",
        "these", "those", "about", "over", "under", "between", "through", "such", "many", "much",
        "some", "been", "being", "should", "would", "could", "does", "do", "did", "how", "why", "who",
        "to", "of", "in", "on", "at", "by", "as", "is", "be", "an", "a", "or", "if", "it", "we", "you"
    )

    private val indonesianLeakWords = setOf(
        "yang", "dan", "dengan", "untuk", "karena", "tetapi", "namun", "adalah", "tidak", "bisa",
        "sangat", "dalam", "pada", "juga", "atau", "sehingga", "menurut", "saya", "mereka", "ini", "itu"
    )

    fun isChunkOrStageAttempt(attempt: PracticeAttemptEntity): Boolean =
        attempt.difficulty == "PAT_STAGE" ||
            attempt.difficulty.endsWith("_CHUNK") ||
            attempt.id.startsWith("stchk_") ||
            attempt.id.startsWith("wrchk_") ||
            attempt.id.startsWith("spchk_")

    fun evaluateWritingChunk(
        prompt: WritingPrompt,
        chunk: PatternChunkBlueprint,
        draft: String
    ): PatternChunkEvaluation {
        val clean = draft.trim()
        val hasPlaceholder = Regex("\\[[^\\]]{2,45}\\]").containsMatchIn(clean) || Regex("_{2,}").containsMatchIn(clean)
        val cleanWithoutPlaceholders = clean.replace(Regex("\\[[^\\]]{1,45}\\]"), " ").replace(Regex("_{2,}"), " ")
        val lower = cleanWithoutPlaceholders.lowercase()
        val words = Regex("[a-zA-Z0-9']+(?:\\.[0-9]+)?").findAll(lower).map { it.value }.toList()
        val wc = words.size
        val sentences = AcademicWritingEvaluator.splitSentencesForExternal(cleanWithoutPlaceholders)
        val indoHits = words.count { it in indonesianLeakWords }
        val englishLikely = wc > 0 && (indoHits.toDouble() / wc.coerceAtLeast(1)) < 0.15

        val checks = mutableListOf<PatternSlotCheck>()

        // Common Guard 0: Language, placeholder cleanup, & minimum volume
        val minW = chunk.targetWordRange.first
        val maxW = chunk.targetWordRange.last
        val volumeOk = wc >= minW && englishLikely && !hasPlaceholder
        checks += PatternSlotCheck(
            slotId = "volume_lang",
            label = "Bahasa Inggris & Panjang Ideal ($minW-$maxW kata)",
            passed = volumeOk,
            detail = when {
                wc == 0 -> "Belum ada tulisan."
                hasPlaceholder -> "Masih ada tanda kurung placeholder [...] dari stem kalimat yang belum diganti ide aslimu."
                !englishLikely -> "Terdeteksi $indoHits kata Bahasa Indonesia. Wajib full Bahasa Inggris akademik."
                wc < minW -> "Baru $wc kata (target minimal $minW kata untuk ${chunk.shortLabel})."
                wc > maxW + 25 -> "$wc kata (agak terlalu panjang untuk 1 paragraf; target $minW-$maxW kata)."
                else -> "$wc kata dalam Bahasa Inggris bersih (pas rentang target)."
            },
            tip = when {
                hasPlaceholder -> "Ganti seluruh teks di dalam kurung [...] dengan argumen/data Bahasa Inggrismu sendiri."
                !englishLikely -> "Ganti kata Indonesia dengan stem Bahasa Inggris dari Kartu Pola di atas."
                else -> "Tulis ${minW}-${maxW} kata (2-4 kalimat tajam) agar struktur paragraf padat."
            }
        )

        // Chunk-specific forensic slot checks
        val promptContentWords = Regex("[a-zA-Z]{4,}").findAll(prompt.prompt.lowercase())
            .map { it.value }
            .filter { it !in commonFunctionWords }
            .toSet()
        val draftContentWords = words.filter { it.length >= 4 && it !in commonFunctionWords }.toSet()
        val copiedWords = promptContentWords.intersect(draftContentWords)
        // Measure copied share against the DRAFT's content words so short verbatim copies from long prompts cannot cheat
        val overlapRatio = if (draftContentWords.isEmpty()) 0.0 else copiedWords.size.toDouble() / draftContentWords.size

        val hasStance = Regex("\\b(i argue|i believe|i contend|i maintain|in my view|this essay argues|outweigh|agree|disagree|strongly support|essential)\\b").containsMatchIn(lower)
        val hasPersonalOpinion = Regex("\\b(i think|i believe|in my opinion|personally|i feel|we should)\\b").containsMatchIn(lower)
        val hasCausal = Regex("\\b(because|since|therefore|consequently|as a result|leads to|results in|due to|thus|hence|so that)\\b").containsMatchIn(lower)
        val hasExample = Regex("\\b(for example|for instance|such as|specifically|notably|in particular|demonstrates|case of)\\b").containsMatchIn(lower)
        val hasConcession = Regex("\\b(admittedly|although|though|while|despite|even though|granted|critics|some argue|some contend)\\b").containsMatchIn(lower)
        val hasRebuttal = Regex("\\b(however|nevertheless|nonetheless|yet|still|on the other hand|conversely|in contrast|by contrast|whereas)\\b").containsMatchIn(lower)
        val hasConclusionSig = Regex("\\b(in conclusion|to conclude|to summarize|in summary|ultimately|overall)\\b").containsMatchIn(lower)
        val hasOverviewSig = Regex("\\b(overall|in general|broadly speaking|it is clear that|most notably|a clear trend)\\b").containsMatchIn(lower)
        val hasTrendVerb = Regex("\\b(increas|decreas|ros|ris|clim|surg|declin|drop|fell|fall|peak|plateau|highest|lowest|dominant|outperform|narrow|widen|lag)\\w*\\b").containsMatchIn(lower)
        val numberMatches = Regex("\\b\\d+(?:\\.\\d+)?\\s*(?:%|ms|hz|fps|usd|km|m|cm|mm|x|fold|times|gb|mb|kb|year|years)?\\b").findAll(lower).toList()
        val hasTopicRelevance = prompt.topicKeywords.any { kw -> lower.contains(kw.lowercase()) } || copiedWords.isNotEmpty()
        val hasComplexClause = Regex("\\b(although|whereas|because|since|while|unless|even though|which|whose|whereby)\\b").containsMatchIn(lower)
        val hasInformal = Regex("\\b(gonna|wanna|kinda|sorta|lots of|a lot of|stuff|things|very good|very bad|super|don't|can't|won't|isn't|aren't|it's)\\b").containsMatchIn(lower)

        when (chunk.chunkId) {
            "wr_t2_p1_intro" -> {
                val paraphraseOk = wc >= 20 && overlapRatio <= 0.58 && hasTopicRelevance
                checks += PatternSlotCheck(
                    slotId = "paraphrase",
                    label = "Paraphrase Prompt (Sinonim & Struktur Baru)",
                    passed = paraphraseOk,
                    detail = when {
                        !hasTopicRelevance -> "Topik belum menyentuh kata kunci soal (${prompt.topicKeywords.take(3).joinToString(", ")})."
                        overlapRatio > 0.58 -> "Terlalu mirip soal (${(overlapRatio * 100).roundToInt()}% kata isi sama: ${copiedWords.take(4).joinToString(", ")})."
                        else -> "Paraphrase rapi (overlap kata soal ${(overlapRatio * 100).roundToInt()}% <= 58%)."
                    },
                    tip = "Ganti kata kerja/benda utama prompt dengan sinonim dan ubah urutan klausa (mis. aktif -> pasif atau 'As ...')."
                )
                checks += PatternSlotCheck(
                    slotId = "thesis_stance",
                    label = "Posisi / Thesis Tegas",
                    passed = hasStance,
                    detail = if (hasStance) "Posisi penulis terdeteksi tegas." else "Belum ada penanda thesis jelas ('I argue that...', 'outweigh...').",
                    tip = "Tambahkan 1 kalimat posisi eksplisit: 'I argue that the advantages strongly outweigh the drawbacks because...'."
                )
                val hasRoadmap = sentences.size >= 2 && (
                    Regex("\\b(this essay will|primarily due to|for two (?:main )?reasons|driven by both|both .{3,45} and |two (?:key|main|primary)|firstly|secondly|because .{4,50} and )\\b").containsMatchIn(lower) ||
                        (hasCausal && Regex("\\b(and|as well as|alongside)\\b").containsMatchIn(sentences.drop(1).joinToString(" ").lowercase()))
                    )
                checks += PatternSlotCheck(
                    slotId = "roadmap",
                    label = "Roadmap 2 Pilar Argumen",
                    passed = hasRoadmap,
                    detail = if (hasRoadmap) "Arah argumen untuk Body 1 & Body 2 sudah dipetakan." else "Belum memetakan 2 pilar alasan yang akan dibahas di Body.",
                    tip = "Sebutkan 2 alasan singkat di akhir Intro: '...primarily due to [alasan 1] and [alasan 2].'"
                )
            }
            "wr_t2_p2_body1" -> {
                val hasTopicSent = sentences.isNotEmpty() && sentences.first().split(Regex("\\s+")).size in 8..28
                checks += PatternSlotCheck(
                    slotId = "topic_sentence",
                    label = "Topic Sentence Fokus (1 Ide Inti)",
                    passed = hasTopicSent && hasTopicRelevance,
                    detail = if (hasTopicSent && hasTopicRelevance) "Kalimat pembuka langsung mengunci 1 klaim." else "Kalimat pertama terlalu pendek/kepanjangan atau belum mengunci klaim topik.",
                    tip = "Buka dengan 1 kalimat 12-22 kata: 'The primary advantage of ... is that ...'."
                )
                checks += PatternSlotCheck(
                    slotId = "mechanism",
                    label = "Mekanisme Sebab-Akibat (Why/How)",
                    passed = hasCausal,
                    detail = if (hasCausal) "Penjelasan mekanisme kausal terdeteksi." else "Belum ada penanda mekanisme sebab-akibat (because / consequently / leads to).",
                    tip = "Tambahkan 1 kalimat mekanisme: 'This occurs because ..., which consequently leads to ...'."
                )
                checks += PatternSlotCheck(
                    slotId = "example",
                    label = "Contoh Konkret / Bukti Spesifik",
                    passed = hasExample,
                    detail = if (hasExample) "Contoh/bukti spesifik terdeteksi." else "Belum ada penanda contoh konkret ('For instance,', 'Such as', 'Specifically,').",
                    tip = "Berikan 1 bukti nyata: 'For instance, in robotics/industry, ... demonstrates ...'."
                )
            }
            "wr_t2_p3_body2" -> {
                checks += PatternSlotCheck(
                    slotId = "concession",
                    label = "Concession (Akui Sisi Lawan Secara Objektif)",
                    passed = hasConcession,
                    detail = if (hasConcession) "Penanda concession ('Admittedly / While / Although') terdeteksi." else "Belum mengakui argumen lawan sebelum membantah.",
                    tip = "Mulai Body 2 dengan 'Admittedly, critics point out that ...' atau 'While ... may pose short-term risks,'."
                )
                checks += PatternSlotCheck(
                    slotId = "rebuttal",
                    label = "Rebuttal Pivot (Balikkan Argumen)",
                    passed = hasRebuttal,
                    detail = if (hasRebuttal) "Transisi bantahan ('However / Nevertheless / Yet') terdeteksi." else "Belum ada titik balik kontras ('However,', 'Nevertheless,').",
                    tip = "Segera ikuti concession dengan 'However, this limitation can be mitigated through ...'."
                )
                checks += PatternSlotCheck(
                    slotId = "complex_nuance",
                    label = "Klausa Kompleks & Register Akademik",
                    passed = hasComplexClause && !hasInformal,
                    detail = if (hasComplexClause && !hasInformal) "Struktur klausa kompleks & formal terjaga." else "Tambahkan subordinasi (although/whereas/which) dan hindari kontraksi/slang.",
                    tip = "Gabungkan dua klausa pendek dengan 'although / whereas / which' untuk menaikkan Grammar ke Band 7+."
                )
            }
            "wr_t2_p4_conclusion" -> {
                checks += PatternSlotCheck(
                    slotId = "closure_signal",
                    label = "Sinyal Penutup + Parafrase Thesis",
                    passed = hasConclusionSig && hasTopicRelevance,
                    detail = if (hasConclusionSig && hasTopicRelevance) "Sinyal kesimpulan dan ringkasan topik terdeteksi." else "Belum diawali 'In conclusion,' / 'To summarize,' atau melenceng dari topik.",
                    tip = "Buka dengan 'In conclusion, despite ..., the evidence demonstrates that ...'."
                )
                val noNewExample = !Regex("\\b(for example|for instance|such as)\\b").containsMatchIn(lower)
                checks += PatternSlotCheck(
                    slotId = "no_new_argument",
                    label = "Bebas Contoh/Argumen Baru (Aturan Emas Penutup)",
                    passed = noNewExample,
                    detail = if (noNewExample) "Tidak membuka contoh baru di kesimpulan." else "Terdeteksi 'for example/such as' di kesimpulan. Contoh baru wajib ditaruh di Body!",
                    tip = "Hapus contoh baru di P4; cukup sintesis ulang 2 pilar dan tutup dengan proyeksi ke depan."
                )
                val hasForward = Regex("\\b(future|moving forward|going forward|should|policy|policies|long-term|ensure|will|remain|sustain)\\b").containsMatchIn(lower)
                checks += PatternSlotCheck(
                    slotId = "forward_implication",
                    label = "Implikasi / Rekomendasi Ke Depan",
                    passed = hasForward,
                    detail = if (hasForward) "Kalimat proyeksi/implikasi penutup hadir." else "Belum ada kalimat proyeksi ke depan ('Going forward, ... will ensure ...').",
                    tip = "Tambahkan 1 kalimat akhir tentang langkah strategis atau dampak jangka panjang."
                )
            }
            "wr_t1_p1_intro" -> {
                val hasChartVerb = Regex("\\b(chart|graph|table|diagram|figure|data|illustrates|compares|depicts|presents|shows)\\b").containsMatchIn(lower)
                checks += PatternSlotCheck(
                    slotId = "t1_paraphrase",
                    label = "Paraphrase Jenis Visual & Variabel",
                    passed = hasChartVerb && overlapRatio <= 0.65,
                    detail = if (hasChartVerb && overlapRatio <= 0.65) "Pembuka visual & parafrase variabel rapi." else "Sebutkan kata kerja akademik ('compares / illustrates') dan parafrase variabel soal.",
                    tip = "Contoh: 'The chart compares [variabel] across [kategori] measured in [satuan]...'."
                )
                checks += PatternSlotCheck(
                    slotId = "t1_objective",
                    label = "100% Objektif (Nol Opini Pribadi)",
                    passed = !hasPersonalOpinion,
                    detail = if (!hasPersonalOpinion) "Nada objektif sesuai standar IELTS Task 1." else "Terdeteksi opini pribadi ('I think/believe/should'). Dilarang keras di Task 1!",
                    tip = "Hapus semua opini pribadi; laporkan murni apa yang tampak pada grafik/tabel."
                )
            }
            "wr_t1_p2_overview" -> {
                checks += PatternSlotCheck(
                    slotId = "t1_overall_sig",
                    label = "Sinyal Overview ('Overall,' / 'In general,')",
                    passed = hasOverviewSig,
                    detail = if (hasOverviewSig) "Penanda Overview jelas terbaca." else "Belum diawali 'Overall,' atau 'In general,'.",
                    tip = "Awali Paragraf 2 langsung dengan 'Overall,' agar penguji langsung memberi kredit Overview Band 7."
                )
                checks += PatternSlotCheck(
                    slotId = "t1_macro_trend",
                    label = "Tren Makro & Kontras Ekstrem",
                    passed = hasTrendVerb,
                    detail = if (hasTrendVerb) "Kata kerja tren makro terdeteksi." else "Belum merangkum arah tren utama (rose/declined/highest/lowest/outperformed).",
                    tip = "Sebutkan mana yang naik paling tajam dan mana yang selalu tertinggi/terendah."
                )
                val noDenseNumbers = numberMatches.size <= 2
                checks += PatternSlotCheck(
                    slotId = "t1_no_dense_numbers",
                    label = "Bebas Deretan Angka Detail (Simpan untuk P3/P4)",
                    passed = noDenseNumbers,
                    detail = if (noDenseNumbers) "Overview tetap fokus tren makro (tanpa banjir angka)." else "Terlalu banyak angka spesifik (${numberMatches.size} angka) di Overview. Pindahkan angka detail ke Body!",
                    tip = "Di Overview cukup pola besar ('rose sharply', 'widened the gap'); simpan angka tepat untuk Detail 1 & 2."
                )
            }
            "wr_t1_p3_detail1", "wr_t1_p4_detail2" -> {
                val hasFigures = numberMatches.size >= 2
                checks += PatternSlotCheck(
                    slotId = "t1_exact_figures",
                    label = "Minimal 2 Angka & Satuan Spesifik",
                    passed = hasFigures,
                    detail = if (hasFigures) "${numberMatches.size} angka data terdeteksi." else "Baru ${numberMatches.size} angka terdeteksi; paragraf detail wajib mengutip data akurat.",
                    tip = "Cantumkan angka awal -> angka akhir atau perbandingan persentase/rasio nyata."
                )
                checks += PatternSlotCheck(
                    slotId = "t1_comparison",
                    label = if (chunk.chunkId == "wr_t1_p4_detail2") "Transisi Kontras ('By contrast / Whereas')" else "Kata Kerja Tren & Perbandingan",
                    passed = if (chunk.chunkId == "wr_t1_p4_detail2") hasRebuttal else (hasTrendVerb || hasRebuttal),
                    detail = if (chunk.chunkId == "wr_t1_p4_detail2") {
                        if (hasRebuttal) "Konektor kontras terdeteksi." else "Buka Detail 2 dengan 'By contrast,' atau 'Whereas...'."
                    } else {
                        if (hasTrendVerb || hasRebuttal) "Bahasa tren/komparasi aktif." else "Tambahkan kata kerja tren/rasio ('surged from', 'double that of')."
                    },
                    tip = "Bandingkan antar kategori, jangan hanya mendaftar angka satu per satu."
                )
                checks += PatternSlotCheck(
                    slotId = "t1_obj_detail",
                    label = "Objektif & Formal",
                    passed = !hasPersonalOpinion && !hasInformal,
                    detail = if (!hasPersonalOpinion && !hasInformal) "Register laporan data bersih." else "Hapus opini pribadi atau bahasa informal.",
                    tip = "Gunakan struktur pasif/deskriptif tanpa kata 'I think' atau kontraksi."
                )
            }
            "wr_res_p1_gap" -> {
                val hasBottleneck = Regex("\\b(drift|latency|noise|occlusion|degrade|fail|failure|bottleneck|limitation|constraint|error|unstable|bias|overhead)\\w*\\b").containsMatchIn(lower)
                checks += PatternSlotCheck(
                    slotId = "res_bottleneck",
                    label = "Rumusan Failure Mode / Bottleneck Spesifik",
                    passed = hasBottleneck,
                    detail = if (hasBottleneck) "Bottleneck teknis spesifik teridentifikasi." else "Belum menyebut failure mode nyata (drift, latency, noise, bias, occlusion, error).",
                    tip = "Sebutkan secara eksak di kondisi apa metode lama gagal ('degrade under rapid motion / noise')."
                )
                checks += PatternSlotCheck(
                    slotId = "res_prior_contrast",
                    label = "Kontras terhadap Metode Sebelumnya",
                    passed = hasConcession || hasRebuttal || lower.contains("prior") || lower.contains("existing") || lower.contains("standard"),
                    detail = if (hasConcession || hasRebuttal || lower.contains("prior") || lower.contains("existing")) "Gap terhadap prior work jelas." else "Tambahkan kontras terhadap metode eksisting ('yet existing methods suffer from...').",
                    tip = "Pakai pola: '[Aplikasi] requires X, yet existing [metode] suffer from Y because Z.'"
                )
            }
            "wr_res_p2_method" -> {
                val hasProposal = Regex("\\b(propose|implement|design|formulate|develop|introduce|couple|fuse|filter|optimiz|quantiz|control)\\w*\\b").containsMatchIn(lower)
                checks += PatternSlotCheck(
                    slotId = "res_method_verb",
                    label = "Pernyataan Metode & Mekanisme Inti",
                    passed = hasProposal && hasTopicRelevance,
                    detail = if (hasProposal && hasTopicRelevance) "Usulan metode & istilah teknis jelas." else "Gunakan kata kerja riset ('we propose / formulate / tightly couple') + komponen teknis.",
                    tip = "Sebutkan metode spesifikmu lalu sambung dengan 'By formulating ... as ..., the system ...'."
                )
                checks += PatternSlotCheck(
                    slotId = "res_math_intuition",
                    label = "Alasan Matematis / Algoritmik",
                    passed = hasCausal || hasComplexClause || lower.contains("by "),
                    detail = if (hasCausal || hasComplexClause || lower.contains("by ")) "Mekanisme kerja metode dijelaskan." else "Jelaskan bagaimana metode itu menekan error ('By gating outliers via ...').",
                    tip = "Hindari cuma menyebut nama framework; jelaskan mekanisme matematisnya dalam 1 klausa."
                )
            }
            "wr_res_p3_result" -> {
                val hasQuant = numberMatches.size >= 2
                val hasBaseline = Regex("\\b(baseline|compared to|outperform|ablation|benchmark|dataset|monte carlo|simulation|hardware|jetson|cpu|gpu|euroc|kitti)\\w*\\b").containsMatchIn(lower)
                checks += PatternSlotCheck(
                    slotId = "res_quant",
                    label = "Minimal 2 Metrik Kuantitatif (%, ms, Hz, RMSE)",
                    passed = hasQuant,
                    detail = if (hasQuant) "${numberMatches.size} angka metrik hasil terdeteksi." else "Hasil riset wajib punya angka terukur (mis. '34% lower RMSE at 120 Hz').",
                    tip = "Tambahkan delta metrik dan kecepatan/akurasi numerik yang terukur."
                )
                checks += PatternSlotCheck(
                    slotId = "res_baseline_ablation",
                    label = "Perbandingan Baseline / Ablation",
                    passed = hasBaseline,
                    detail = if (hasBaseline) "Referensi benchmark/baseline/ablation hadir." else "Belum menyebut baseline pembanding atau hasil ablation.",
                    tip = "Tambahkan 'compared to [baseline]' dan 'Ablation confirms that ...'."
                )
            }
            else -> { // wr_res_p4_impact
                val hasLimitationOrFuture = Regex("\\b(although|however|limitation|challenge|challenging|future work|next step|remain|degrade)\\w*\\b").containsMatchIn(lower)
                val hasFit = Regex("\\b(demonstrate|feasible|impact|undergraduate|research|autonomy|robotics|perception|real-time|deploy)\\w*\\b").containsMatchIn(lower)
                checks += PatternSlotCheck(
                    slotId = "res_limitation_future",
                    label = "Batasan Jujur & Arah Riset Lanjut",
                    passed = hasLimitationOrFuture,
                    detail = if (hasLimitationOrFuture) "Batasan ilmiah dan arah lanjut terdeteksi." else "Akui 1 batasan sistem lalu kaitkan dengan 'future work will integrate...'.",
                    tip = "Peneliti kaliber tinggi selalu menulis 1 batasan jujur ('Although X remains challenging, future work...')."
                )
                checks += PatternSlotCheck(
                    slotId = "res_impact_fit",
                    label = "Implikasi Nyata & Kesesuaian Bidang",
                    passed = hasFit && !hasInformal,
                    detail = if (hasFit && !hasInformal) "Dampak engineering dan kesesuaian bidang kuat." else "Tutup dengan dampak praktis pada sistem nyata dan register akademik formal.",
                    tip = "Kaitkan hasil riset dengan arah studi Perception & Autonomy."
                )
            }
        }

        val passedCount = checks.count { it.passed }
        val rawPct = if (checks.isEmpty()) 0 else ((passedCount.toDouble() / checks.size) * 100.0).roundToInt()
        val scorePct = if (!englishLikely || wc < 8) rawPct.coerceAtMost(35) else rawPct.coerceIn(0, 100)
        val passed = scorePct >= 75 && volumeOk
        val weakest = checks.firstOrNull { !it.passed }

        val slotCompact = checks.joinToString(",") { "${it.slotId}:${if (it.passed) 1 else 0}" }
        val telemetry = "PAT_ID=${chunk.chunkId};PAT_MODE=CHUNK;PAT_SCORE=$scorePct;PAT_SLOTS=$slotCompact"

        val recommendation = weakest?.tip
            ?: "Pola ${chunk.shortLabel} sudah solid ($scorePct%)! Lanjut ke pecahan berikutnya atau coba Integrasi Esai Penuh."
        val upgrade = if (weakest != null) {
            "Pola yang perlu diperbaiki (${weakest.label}):\nContoh acuan: \"${chunk.exampleGood}\""
        } else {
            "Semua slot pola ${chunk.shortLabel} terpenuhi. Pertahankan kerangka ini saat menulis esai penuh tanpa bantuan."
        }

        return PatternChunkEvaluation(
            chunkId = chunk.chunkId,
            chunkTitle = chunk.title,
            scorePercent = scorePct,
            passed = passed,
            wordCount = wc,
            slotChecks = checks,
            weakestSlot = weakest,
            specificRecommendation = recommendation,
            beforeAfterUpgrade = upgrade,
            telemetryTag = telemetry
        )
    }

    /**
     * Evaluates a FULL multi-paragraph essay against its 4 atomic paragraph chunks so even
     * full-essay sessions update granular sub-pattern mastery and pinpoint the weakest paragraph.
     */
    fun evaluateFullEssayChunkBreakdown(
        prompt: WritingPrompt,
        fullDraft: String
    ): List<PatternChunkEvaluation> {
        val chunks = writingChunksForTrack(prompt.track)
        if (chunks.isEmpty()) return emptyList()
        val paras = fullDraft.trim()
            .split(Regex("\\n\\s*\\n+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        return chunks.mapIndexed { idx, chunk ->
            val paraText = when {
                paras.size >= chunks.size -> {
                    if (idx == chunks.lastIndex) paras.drop(idx).joinToString(" ") else paras[idx]
                }
                paras.size == 1 -> {
                    // Single block of text: slice sentences roughly into 4 positions to diagnose missing paragraphs
                    val sents = AcademicWritingEvaluator.splitSentencesForExternal(paras.first())
                    if (sents.size < chunks.size) {
                        if (idx == 0) paras.first() else ""
                    } else {
                        val start = (idx * sents.size) / chunks.size
                        val end = ((idx + 1) * sents.size) / chunks.size
                        sents.subList(start, end.coerceAtLeast(start)).joinToString(" ")
                    }
                }
                else -> paras.getOrNull(idx).orEmpty()
            }
            val ev = evaluateWritingChunk(prompt, chunk, paraText)
            ev.copy(telemetryTag = ev.telemetryTag.replace("PAT_MODE=CHUNK", "PAT_MODE=FULL"))
        }
    }

    // =========================================================================
    // 2. FORENSIC SPEAKING CHUNK EVALUATOR (1 SLOT = 1 PATTERN DRILL)
    // =========================================================================

    fun evaluateSpeakingChunk(
        chunk: PatternChunkBlueprint,
        promptText: String,
        transcript: String,
        dsp: OralDspMetrics? = null
    ): PatternChunkEvaluation {
        val clean = transcript.trim()
        val lower = clean.lowercase()
        val words = Regex("[a-zA-Z0-9']+").findAll(lower).map { it.value }.toList()
        val wc = words.size
        val fillerHits = listOf("uh", "uhh", "uhm", "um", "umm", "hmm", "hmmm", "erm", "eee", "eh", "ehh", "basically", "you know")
            .sumOf { f -> Regex("\\b${Regex.escape(f)}\\b").findAll(lower).count() }
        val acousticFillers = (dsp?.fillerStretchCount ?: 0) + (dsp?.stumbleCount ?: 0)

        val checks = mutableListOf<PatternSlotCheck>()
        val minW = chunk.targetWordRange.first

        // Slot 1: Spoken volume / clarity
        val hasAudioOrTx = wc >= minW || (dsp != null && dsp.speechDetected && dsp.activeSpeechSeconds >= 6.0 && wc == 0)
        checks += PatternSlotCheck(
            slotId = "sp_volume",
            label = "Kejelasan & Panjang Bagian (Min $minW kata / >=6d)",
            passed = hasAudioOrTx,
            detail = when {
                wc >= minW -> "$wc kata terekam jelas untuk ${chunk.shortLabel}."
                wc > 0 -> "Baru $wc kata (target minimal $minW kata agar struktur utuh)."
                dsp != null && dsp.speechDetected -> "Audio ${dsp.activeSpeechSeconds.roundToInt()}d terdeteksi; aktifkan Transkrip atau ketik ringkas agar isi pola teraudit."
                else -> "Belum ada transkrip/audio ucapan yang terdeteksi."
            },
            tip = "Gunakan 1-2 stem kalimat dari Kartu Pola di atas agar durasi stabil 15-30 detik tanpa blank."
        )

        // Slot 2: Anti-filler / anti-freeze fluency
        val fillerOk = fillerHits <= 1 && (dsp == null || (dsp.pausesOver5Sec == 0 && acousticFillers <= 2))
        checks += PatternSlotCheck(
            slotId = "sp_fluency",
            label = "Anti-Gumam (hmm/eee) & Anti-Blank >5d",
            passed = fillerOk && (wc > 0 || (dsp?.speechDetected == true)),
            detail = if (fillerOk) "Alur bicara stabil tanpa gumaman panjang." else "Terdeteksi $fillerHits filler teks / $acousticFillers gumaman-gagap akustik / ${dsp?.pausesOver5Sec ?: 0} jeda >5d.",
            tip = "Saat mikir, diam tenang 0.5 detik lalu ucapkan jembatan ('Let me clarify...', 'Next, ...') jangan 'hmmmm/eeee'."
        )

        // Slot 3 & 4: Chunk-specific structural pattern checks
        val checkSpec: List<PatternSlotCheck> = when (chunk.chunkId) {
            "sp_oral_c1_frame" -> {
                val idOk = Regex("\\b(given|problem|equation|function|find|solve|calculate|matrix|integral|limit|radical|quadratic|first)\\b").containsMatchIn(lower)
                val constOk = Regex("\\b(domain|constraint|condition|non-negative|positive|greater|unit|si|before|must be|check|quadrant|bound)\\b").containsMatchIn(lower)
                listOf(
                    PatternSlotCheck(
                        slotId = "oral_identify",
                        label = "Identifikasi Tipe / Diketahui",
                        passed = idOk,
                        detail = if (idOk) "Identifikasi awal soal jelas." else "Belum menyebut apa yang diketahui dan diminta soal.",
                        tip = "Buka dengan: 'First, we are given [persamaan] and asked to find [target].'"
                    ),
                    PatternSlotCheck(
                        slotId = "oral_constraint",
                        label = "Kunci Syarat Domain / Satuan SI",
                        passed = constOk,
                        detail = if (constOk) "Syarat batas/satuan dikunci sejak awal." else "Belum mengunci syarat batas/satuan sebelum menghitung.",
                        tip = "Tambahkan: 'Before computing, I lock the constraint / SI unit: ...'."
                    )
                )
            }
            "sp_oral_c2_law" -> {
                val lawOk = Regex("\\b(apply|use|using|theorem|law|formula|rule|method|square|factor|substitute|differentiate|integrate|conservation|vieta|kalman|bayes)\\w*\\b").containsMatchIn(lower)
                val whyOk = Regex("\\b(because|since|so that|in order to|instead of|allows|avoid|inverse)\\b").containsMatchIn(lower)
                listOf(
                    PatternSlotCheck(
                        slotId = "oral_law",
                        label = "Nama Hukum / Metode Inti",
                        passed = lawOk,
                        detail = if (lawOk) "Metode/hukum inti disebutkan eksplisit." else "Belum menyebut nama hukum/metode yang dipilih.",
                        tip = "Ucapkan: 'I will apply [nama hukum/teorema]...'."
                    ),
                    PatternSlotCheck(
                        slotId = "oral_why",
                        label = "Alasan First-Principles ('Because / Since')",
                        passed = whyOk,
                        detail = if (whyOk) "Alasan pemilihan metode terjelaskan." else "Belum menjelaskan MENGAPA metode itu dipilih.",
                        tip = "Sambungkan dengan 'because [alasan] instead of [cara panjang]'."
                    )
                )
            }
            "sp_oral_c3_steps" -> listOf(
                PatternSlotCheck(
                    slotId = "oral_sequence",
                    label = "Penanda Urutan Langkah (Min 2)",
                    passed = Regex("\\b(first|next|then|after|moving|substitut|simplif|expand|factor|divid|multipl|gives|yields)\\w*\\b").findAll(lower).count() >= 2,
                    detail = "Mengecek transisi langkah aljabar/fisika berurutan.",
                    tip = "Gunakan jembatan langkah: 'Next, expanding... Then, moving all terms gives...'."
                ),
                PatternSlotCheck(
                    slotId = "oral_operation",
                    label = "Operasi Numerik / Simbolik Eksplisit",
                    passed = Regex("\\b(equals|equal|plus|minus|times|divided|squared|root|\\d+)\\b").containsMatchIn(lower),
                    detail = "Mengecek apakah operasi/angka benar-benar dituturkan.",
                    tip = "Sebutkan operasi nyata ('x squared minus 5x equals zero'), bukan cuma 'we calculate it'."
                )
            )
            "sp_oral_c4_verify" -> listOf(
                PatternSlotCheck(
                    slotId = "oral_check_back",
                    label = "Uji Balik / Cek Akar Palsu / Satuan",
                    passed = Regex("\\b(check|verify|test|substitut|satisf|valid|extraneous|reject|violate|unit|dimension|consistent)\\w*\\b").containsMatchIn(lower),
                    detail = "Mengecek apakah ada verifikasi sebelum kesimpulan.",
                    tip = "Ucapkan: 'Testing the candidate back into the original equation confirms...'."
                ),
                PatternSlotCheck(
                    slotId = "oral_conclusion",
                    label = "Kesimpulan Final Tegas ('Therefore / Thus')",
                    passed = Regex("\\b(therefore|thus|so the final|hence|consequently|only valid|final answer)\\b").containsMatchIn(lower),
                    detail = "Mengecek kalimat penutup hasil akhir.",
                    tip = "Tutup tegas dengan: 'Therefore, the final valid answer is ...'."
                )
            )
            "sp_p1_c1_answer" -> listOf(
                PatternSlotCheck(
                    slotId = "p1_direct",
                    label = "Jawaban Langsung Penuh (Bukan 'Yes/No' Saja)",
                    passed = wc >= 10 && Regex("\\b(definitely|actually|honestly|certainly|enjoy|prefer|tend to|love|usually|really)\\b").containsMatchIn(lower),
                    detail = "Mengecek pembuka langsung natural Part 1.",
                    tip = "Buka dengan 'Definitely, I genuinely enjoy...' atau 'To be honest, I tend to...'."
                )
            )
            "sp_p1_c2_reason" -> listOf(
                PatternSlotCheck(
                    slotId = "p1_reason",
                    label = "Penanda Alasan + Penjelasan Spesifik",
                    passed = Regex("\\b(because|reason|since|helps me|allows me|makes|due to)\\b").containsMatchIn(lower),
                    detail = "Mengecek mekanisme alasan Part 1.",
                    tip = "Pakai: 'The main reason is that it helps me ... rather than ...'."
                )
            )
            "sp_p1_c3_example" -> listOf(
                PatternSlotCheck(
                    slotId = "p1_example",
                    label = "Contoh Nyata / Kontras Waktu",
                    passed = Regex("\\b(for instance|for example|last week|recently|yesterday|used to|compared to|nowadays|one time)\\b").containsMatchIn(lower),
                    detail = "Mengecek contoh spesifik atau perbandingan dulu-vs-sekarang.",
                    tip = "Tambahkan: 'For instance, just last week I ...' atau 'Compared to before, nowadays I ...'."
                )
            )
            "sp_p2_c1_object" -> listOf(
                PatternSlotCheck(
                    slotId = "p2_object_hook",
                    label = "Perkenalkan Objek Spesifik (Hook)",
                    passed = Regex("\\b(talk about|describe|like to share|called|which is|essentially|built|project|system|tool|book|device)\\b").containsMatchIn(lower),
                    detail = "Mengecek perkenalan objek Cue Card yang konkret.",
                    tip = "Mulai tegas: 'I'd like to talk about [objek], which is essentially [deskripsi konkret].'"
                )
            )
            "sp_p2_c2_origin" -> listOf(
                PatternSlotCheck(
                    slotId = "p2_origin_time",
                    label = "Penanda Waktu & Cerita Awal Mula (Past Tense)",
                    passed = Regex("\\b(first|ago|back in|when i|started|came across|discovered|initially|was|were|decided|watched|read)\\b").containsMatchIn(lower),
                    detail = "Mengecek kronologi kapan & awal mula tertarik.",
                    tip = "Gunakan Past Tense + penanda waktu: 'I first came across it about a year ago when I was...'."
                )
            )
            "sp_p2_c3_why" -> listOf(
                PatternSlotCheck(
                    slotId = "p2_two_angles",
                    label = "2 Sudut Alasan ('What fascinates me...' + 'On top of that...')",
                    passed = Regex("\\b(fascinat|love|like|enjoy|reason|because|important|amazing|exciting)\\w*\\b").containsMatchIn(lower) &&
                        Regex("\\b(on top of that|besides|moreover|also|secondly|another|additionally|furthermore)\\b").containsMatchIn(lower),
                    detail = "Mengecek apakah kamu memberi minimal 2 sudut alasan agar kuat bicara 45 detik.",
                    tip = "Pisahkan 2 sudut: 'What fascinates me most is ... On top of that, it also ...'."
                )
            )
            "sp_p2_c4_impact" -> listOf(
                PatternSlotCheck(
                    slotId = "p2_reflection_future",
                    label = "Dampak Nyata & Proyeksi Masa Depan",
                    passed = Regex("\\b(looking back|overall|shaped|changed|impact|taught me|future|hope to|plan to|goal|continue)\\b").containsMatchIn(lower),
                    detail = "Mengecek penutup reflektif & arah masa depan.",
                    tip = "Tutup dengan: 'Looking back, it shaped how I ... In the future, I hope to ...'."
                )
            )
            "sp_int_c1_stance" -> listOf(
                PatternSlotCheck(
                    slotId = "int_stance",
                    label = "Posisi / Tujuan Teknis Tajam",
                    passed = Regex("\\b(perspective|believe|argue|objective|goal|project|core|focus|crucial|essential)\\b").containsMatchIn(lower),
                    detail = "Mengecek kejelasan stance/konteks interview.",
                    tip = "Buka dengan: 'From an engineering perspective, I believe...' atau 'The core objective was...'."
                )
            )
            "sp_int_c2_mech" -> listOf(
                PatternSlotCheck(
                    slotId = "int_bottleneck",
                    label = "Bottleneck / Tradeoff Teknis",
                    passed = Regex("\\b(bottleneck|trade-off|tradeoff|challenge|limit|drift|latency|noise|error|whereas|however|constraint|fail)\\w*\\b").containsMatchIn(lower),
                    detail = "Mengecek pemahaman akar masalah & tradeoff.",
                    tip = "Sebutkan bottleneck + tradeoff: 'The main bottleneck was ..., whereas ...'."
                )
            )
            "sp_int_c3_action" -> listOf(
                PatternSlotCheck(
                    slotId = "int_metric_action",
                    label = "Aksi Teknis + Bukti Angka/Metrik",
                    passed = Regex("\\b(implement|design|built|wrote|tested|filter|model|algorithm|python|c\\+\\+|ros)\\w*\\b").containsMatchIn(lower) &&
                        Regex("\\b(\\d+|percent|%|ms|hz|fps|rmse|accuracy|twice|half)\\b").containsMatchIn(lower),
                    detail = "Mengecek aksi konkret + angka terukur (STAR-Engineering).",
                    tip = "Sertakan 1 metode + 1 angka hasil: 'So I implemented X, reducing error by 30% under 5 ms'."
                )
            )
            else -> listOf( // sp_int_c4_fit
                PatternSlotCheck(
                    slotId = "int_fit_vision",
                    label = "Refleksi & Kecocokan Lab / Program S1",
                    passed = Regex("\\b(while|although|challenge|prepared|contribute|program|university|lab|research|autonomy|robotics|vision|control)\\b").containsMatchIn(lower),
                    detail = "Mengecek kaitan ke studi S1 / riset target.",
                    tip = "Kaitkan dengan lab/kurikulum target: 'While X remains open, this prepared me to contribute to ...'."
                )
            )
        }
        checks += checkSpec

        val passedCount = checks.count { it.passed }
        val scorePct = if (checks.isEmpty()) 0 else ((passedCount.toDouble() / checks.size) * 100.0).roundToInt().coerceIn(0, 100)
        val passed = scorePct >= 75 && hasAudioOrTx
        val weakest = checks.firstOrNull { !it.passed }
        val slotCompact = checks.joinToString(",") { "${it.slotId}:${if (it.passed) 1 else 0}" }
        val telemetry = "PAT_ID=${chunk.chunkId};PAT_MODE=CHUNK;PAT_SCORE=$scorePct;PAT_SLOTS=$slotCompact"

        return PatternChunkEvaluation(
            chunkId = chunk.chunkId,
            chunkTitle = chunk.title,
            scorePercent = scorePct,
            passed = passed,
            wordCount = wc,
            slotChecks = checks,
            weakestSlot = weakest,
            specificRecommendation = weakest?.tip ?: "Bagian ${chunk.shortLabel} sudah mantap ($scorePct%)! Lanjut ke bagian berikutnya atau gabungkan di Full Speech.",
            beforeAfterUpgrade = "Contoh kalimat kuat (${chunk.shortLabel}):\n\"${chunk.exampleGood}\"",
            telemetryTag = telemetry
        )
    }

    // =========================================================================
    // 3. STEM MICRO-STAGE CHECKPOINTS (PECAHAN POLA MATEMATIKA, FISIKA & RISET)
    // =========================================================================

    fun buildStemMicroCheckpoints(problem: PracticeProblem): List<StemMicroCheckpoint> {
        val id = problem.id.lowercase()
        val q = problem.question.lowercase()
        val node = problem.nodeId

        val (s1, s2) = when {
            node == "math_b8_logic" -> Pair(
                StemMicroCheckpoint(
                    stageNumber = 1,
                    chunkId = "stem_s1_pattern_trap",
                    title = "Tahap 1 · Kenali Pola Logika / Algoritma",
                    question = "Apa jebakan utama soal Logika / Algoritma ini sebelum menghitung?",
                    options = listOf(
                        "Salah membalik arah implikasi / operator DAN-ATAU / off-by-one pada batas loop & negasi",
                        "Harus mengubah logaritma menjadi bentuk eksponen a^p = u terlebih dahulu",
                        "Semua besaran harus dikonversi ke satuan SI (meter & detik)"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Tepat! Di Logika & CST (Debrecen/TU Delft), kontraposisi membalik arah + negasi (~Q -> ~P), De Morgan membalik DAN <-> ATAU, dan trace loop wajib dicek batas iterasinya.",
                    whyTrapFails = "Jangan keliru mengira ini soal Logaritma atau Fisika. Fokus pada tabel kebenaran, batas inklusif/eksklusif, dan trace iterasi."
                ),
                StemMicroCheckpoint(
                    stageNumber = 2,
                    chunkId = "stem_s2_setup_law",
                    title = "Tahap 2 · Langkah Awal Terstruktur",
                    question = "Langkah awal paling aman agar tidak meleset 1 langkah adalah...",
                    options = listOf(
                        "Tulis aturan simbolik (~Q -> ~P / De Morgan) atau tabel kecil (i, acc) / base case f(1)",
                        "Langsung tebak pola dari angka terakhir di soal tanpa trace iterasi",
                        "Kuadratkan kedua ruas persamaan agar tanda negasi hilang"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Benar! Menulis tabel trace 3-5 baris atau bentuk simbolik mencegah kesalahan off-by-one dan kesalahan tanda negasi.",
                    whyTrapFails = "Menebak di kepala tanpa tabel trace hampir selalu menyebabkan off-by-one error."
                )
            )
            id.contains("rad") || (q.contains("sqrt(") && q.contains("= x")) -> Pair(
                StemMicroCheckpoint(
                    stageNumber = 1,
                    chunkId = "stem_s1_pattern_trap",
                    title = "Tahap 1 · Kunci Syarat Batas Akar",
                    question = "Sebelum menguadratkan kedua ruas persamaan bentuk akar, syarat apa yang WAJIB dikunci?",
                    options = listOf(
                        "Ruas kanan wajib tidak negatif (>= 0) agar akar palsu (extraneous root) tersaring",
                        "Ruas kanan boleh negatif asalkan hasil kuadratnya positif",
                        "Langsung faktorkan tanpa mengecek domain akar"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Tepat! Simbol akar kuadrat selalu >= 0, sedangkan menguadratkan menghapus info tanda (+/-) sehingga bisa memunculkan akar palsu.",
                    whyTrapFails = "Mengabaikan syarat ruas kanan >= 0 adalah jebakan #1 yang meloloskan akar palsu."
                ),
                StemMicroCheckpoint(
                    stageNumber = 2,
                    chunkId = "stem_s2_setup_law",
                    title = "Tahap 2 · Langkah Kuadrat yang Benar",
                    question = "Saat menguadratkan bentuk (x - b)^2 di ruas kanan, ekspansi yang benar adalah...",
                    options = listOf(
                        "x^2 - 2bx + b^2 (suku tengah -2bx wajib hadir)",
                        "x^2 - b^2 (cukup kuadratkan masing-masing suku)",
                        "x^2 + b^2 tanpa suku x"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Tepat! (a - b)^2 = a^2 - 2ab + b^2. Setelah itu pindahkan semua suku ke satu sisi menjadi ax^2 + bx + c = 0.",
                    whyTrapFails = "Kesalahan klasik (x - b)^2 = x^2 - b^2 menghapus suku tengah -2bx dan merusak akar kuadratnya."
                )
            )
            id.contains("vieta") || id.contains("alg1_quad") || id.contains("alg4_recip") || id.contains("alg4_cubes") -> Pair(
                StemMicroCheckpoint(
                    stageNumber = 1,
                    chunkId = "stem_s1_pattern_trap",
                    title = "Tahap 1 · Pola Simetri Akar (Vieta)",
                    question = "Strategi tercepat dan paling anti-error untuk ekspresi simetris akar kuadrat ax^2 + bx + c = 0 adalah...",
                    options = listOf(
                        "Ekstrak langsung x1 + x2 = -b/a dan x1 * x2 = c/a tanpa mencari x1, x2 satu per satu",
                        "Hitung akar irasional satu per satu memakai rumus ABC lalu pangkatkan",
                        "Ambil x1 + x2 = +b/a (tanda b tidak perlu dibalik)"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Tepat! Teorema Vieta menghilangkan akar irasional dan langsung memberi x1 + x2 = -b/a dan x1*x2 = c/a.",
                    whyTrapFails = "Hati-hati: tanda jumlah akar adalah MINUS b/a (bukan +b/a), dan rumus ABC rawan salah hitung saat akar irasional."
                ),
                StemMicroCheckpoint(
                    stageNumber = 2,
                    chunkId = "stem_s2_setup_law",
                    title = "Tahap 2 · Susun Identitas Aljabar",
                    question = "Identitas aljabar yang menjaga semua suku tetap utuh adalah...",
                    options = listOf(
                        "x1^2 + x2^2 = (x1 + x2)^2 - 2*x1*x2  |  1/x1 + 1/x2 = (x1 + x2)/(x1*x2)",
                        "x1^2 + x2^2 = (x1 + x2)^2",
                        "1/x1 + 1/x2 = 1 / (x1 + x2)"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Benar! Selalu kurangi suku silang 2*x1*x2 (atau samakan penyebut menjadi x1*x2).",
                    whyTrapFails = "Jangan pernah menganggap (x1 + x2)^2 = x1^2 + x2^2 atau menjumlahkan penyebut pecahan secara langsung."
                )
            )
            id.contains("abs") || (q.contains("|") && node == "math_b1_algebra") -> Pair(
                StemMicroCheckpoint(
                    stageNumber = 1,
                    chunkId = "stem_s1_pattern_trap",
                    title = "Tahap 1 · Pola Nilai Mutlak |u| = k",
                    question = "Secara prinsip jarak dari nol, persamaan |u| = k (dengan k >= 0) menghasilkan...",
                    options = listOf(
                        "DUA cabang terpisah: u = +k ATAU u = -k",
                        "Hanya SATU persamaan u = +k karena nilai mutlak selalu positif",
                        "Nilai u harus selalu positif sebelum diselesaikan"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Tepat! Isi di dalam mutlak bisa berada di jarak +k (kanan nol) atau -k (kiri nol).",
                    whyTrapFails = "Membuang cabang u = -k langsung menghilangkan separuh solusi valid."
                ),
                StemMicroCheckpoint(
                    stageNumber = 2,
                    chunkId = "stem_s2_setup_law",
                    title = "Tahap 2 · Fokus Permintaan Akhir",
                    question = "Setelah menemukan kedua cabang x1 dan x2, langkah kunci sebelum menjawab adalah...",
                    options = listOf(
                        "Uji balik ke persamaan awal lalu gabungkan tepat sesuai pertanyaan (jumlah / selisih / terbesar)",
                        "Langsung tulis solusi pertama yang positif saja",
                        "Kalikan kedua solusi secara otomatis"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Tepat! Banyak soal menanyakan JUMLAH atau SELISIH semua solusi real, bukan hanya satu nilai x.",
                    whyTrapFails = "Berhenti di satu nilai x membuat jawaban salah saat soal meminta jumlah kedua akar."
                )
            )
            node == "math_b4_calculus" -> Pair(
                StemMicroCheckpoint(
                    stageNumber = 1,
                    chunkId = "stem_s1_pattern_trap",
                    title = "Tahap 1 · Pola Kalkulus (Limit / Rantai / Integral)",
                    question = "Prinsip inti sebelum memasukkan angka pada soal Kalkulus adalah...",
                    options = listOf(
                        "Lakukan operasi simbolik dulu (faktorkan 0/0, turunan dalam Aturan Rantai, atau antiturunan F(x))",
                        "Jika limit menghasilkan 0/0 berarti jawabannya otomatis 0",
                        "Turunan f(g(x)) cukup turunkan fungsi luar f'(g(x)) tanpa mengali g'(x)"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Tepat! 0/0 adalah sinyal faktor pembuat nol harus dicoret; Aturan Rantai wajib mengali turunan dalam g'(x).",
                    whyTrapFails = "Mengira 0/0 = 0 atau melupakan g'(x) adalah 2 kesalahan paling fatal di kalkulus S1."
                ),
                StemMicroCheckpoint(
                    stageNumber = 2,
                    chunkId = "stem_s2_setup_law",
                    title = "Tahap 2 · Cek Batas & Koefisien Pangkat",
                    question = "Pada integral tentu atau evaluasi titik, jebakan tanda yang wajib dijaga adalah...",
                    options = listOf(
                        "Gunakan F(batas atas) - F(batas bawah) dengan kurung penuh, serta cek koefisien 1/(n+1)",
                        "Hitung F(batas bawah) - F(batas atas) agar hasilnya lebih kecil",
                        "Pangkat integral x^n menjadi n * x^(n-1)"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Benar! Selalu kurungi F(bawah) saat mengurangkan agar tanda minus tidak terbalik.",
                    whyTrapFails = "Tertukar aturan turunan dan integral atau lupa tanda kurung pada F(bawah) langsung membalik hasil."
                )
            )
            node == "math_b3_trig" -> Pair(
                StemMicroCheckpoint(
                    stageNumber = 1,
                    chunkId = "stem_s1_pattern_trap",
                    title = "Tahap 1 · Kunci Kuadran & Identitas Trigonometri",
                    question = "Jebakan nomor satu di soal Trigonometri ujian beasiswa adalah...",
                    options = listOf(
                        "Lupa menentukan tanda (+/-) sesuai kuadran sudut (ASTC) atau tertukar sin vs cos",
                        "sin^2(theta) + cos^2(theta) bernilai 0",
                        "Sudut di Kuadran II memiliki cos bernilai positif"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Tepat! Kuadran I semua +, Kuadran II hanya sin +, Kuadran III hanya tan +, Kuadran IV hanya cos +.",
                    whyTrapFails = "Mengabaikan kuadran membuat tanda +/- meleset walaupun magnitudonya sudah benar."
                ),
                StemMicroCheckpoint(
                    stageNumber = 2,
                    chunkId = "stem_s2_setup_law",
                    title = "Tahap 2 · Rumus Dasar & Satuan Sudut",
                    question = "Langkah penyiapan rumus yang tepat adalah...",
                    options = listOf(
                        "Tulis identitas inti (sin^2 + cos^2 = 1 / Aturan Kosinus / Sinus) lalu pastikan derajat vs radian cocok",
                        "Ganti cos(C) menjadi +2ab cos(C) pada Aturan Kosinus",
                        "Abaikan sudut negatif karena semua fungsi trig genap"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Benar! Aturan Kosinus memakai tanda MINUS (-2ab cos C), dan hanya cos yang fungsi genap.",
                    whyTrapFails = "Salah tanda pada -2ab cos C atau menganggap sin(-x) = sin(x) akan merusak hasil."
                )
            )
            node == "phys_mext_core" || node == "mastery_classical_lagrangian" || node == "mastery_em_optics_asml" -> Pair(
                StemMicroCheckpoint(
                    stageNumber = 1,
                    chunkId = "stem_s1_pattern_trap",
                    title = "Tahap 1 · Kunci Satuan SI / Dimensi & Hukum Fisika",
                    question = "Langkah pertama wajib sebelum substitusi angka pada soal Fisika / Optik adalah...",
                    options = listOf(
                        "Samakan semua satuan ke SI/konsisten (km/jam -> m/s, nm, uJ, rad) lalu pilih hukum kekekalan/inti",
                        "Masukkan angka mentah dari soal langsung tanpa menyamakan satuan",
                        "Asumsikan kapasitor seri dijumlahkan langsung seperti resistor seri"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Tepat! Konsistensi dimensi (SI / nm / ms) dan menulis persamaan simbolik dulu membuat variabel seperti massa sering saling meniadakan.",
                    whyTrapFails = "Tidak mengonversi satuan (km/jam vs m/s, mm vs m, nm vs um) atau menukar aturan seri/paralel adalah penyebab gagal #1."
                ),
                StemMicroCheckpoint(
                    stageNumber = 2,
                    chunkId = "stem_s2_setup_law",
                    title = "Tahap 2 · Cek Arah Vektor & Skala Kuadrat",
                    question = "Saat menurunkan nilai akhir, pengecekan fisis terpenting adalah...",
                    options = listOf(
                        "Perhatikan ketergantungan kuadrat (v^2, NA^2, t^2), arah gaya/Doppler, dan satuan jawaban akhir",
                        "Anggap semua besaran berhubungan linear agar cepat dihitung",
                        "Abaikan tanda arah gaya gesek atau gravitasi"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Benar! Energi kinetik ~ v^2, Depth of Focus EUV ~ 1/NA^2, drift IMU ~ t^2, jangan pernah anggap linear!",
                    whyTrapFails = "Mengabaikan pangkat kuadrat atau arah tanda menghasilkan jawaban meleset faktor 2x-4x."
                )
            )
            ResearchEngineeringProblemGenerator.isFrontierNode(node) -> Pair(
                StemMicroCheckpoint(
                    stageNumber = 1,
                    chunkId = "stem_s1_pattern_trap",
                    title = "Tahap 1 · Identifikasi Model & Asumsi Engineering",
                    question = "Untuk soal ${problem.topicLabel}, prinsip pertama yang wajib dikunci adalah...",
                    options = listOf(
                        "Identifikasi model matematis utamanya (matriks/probabilitas/kontrol/GPU/geometri) & skala satuan target",
                        "Gunakan aproksimasi kasar tanpa memperhatikan orde pangkat atau normalisasi",
                        "Abaikan kondisi stabilitas / batas domain (seperti probabilitas <= 1 atau Nyquist >= 2*f_max)"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Tepat! Di level riset (Waymo/NVIDIA/ASML/Anduril), setiap formula punya syarat batas ketat (Nyquist, stability pole |z|<1, probability [0,1], Roofline ceiling).",
                    whyTrapFails = "Mengabaikan syarat batas fisis atau normalisasi menghasilkan angka tidak valid secara engineering."
                ),
                StemMicroCheckpoint(
                    stageNumber = 2,
                    chunkId = "stem_s2_setup_law",
                    title = "Tahap 2 · Susun Persamaan & Validasi Orde Besar",
                    question = "Cara paling presisi mengeksekusi perhitungan engineering ini adalah...",
                    options = listOf(
                        "Tulis rumus simbolik di baris 1, hitung bertahap, lalu cek masuk-akal tidaknya orde besar & satuan akhir",
                        "Bulatkan angka terlalu cepat di langkah pertama menjadi bilangan bulat",
                        "Tukar pembilang dan penyebut karena hasil akhirnya mirip"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Benar! Menjaga presisi antara sebelum pembulatan akhir + sanity check dimensi adalah standar Principal Engineer.",
                    whyTrapFails = "Pembulatan dini (early rounding) atau salah rasio pembilang/penyebut membuat error melebihi toleransi."
                )
            )
            else -> Pair(
                StemMicroCheckpoint(
                    stageNumber = 1,
                    chunkId = "stem_s1_pattern_trap",
                    title = "Tahap 1 · Kenali Pola & Kunci Syarat Soal",
                    question = "Langkah pertama paling cerdas pada soal ${problem.topicLabel} sebelum menghitung adalah...",
                    options = listOf(
                        "Tentukan tipe rumus inti, cek tanda negatif/koefisien, dan pastikan apa yang diminta kalimat terakhir",
                        "Langsung operasikan angka pertama yang terlihat di soal tanpa membaca akhir pertanyaan",
                        "Abaikan tanda minus pada koefisien agar hitungan lebih mudah"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Tepat! Membaca target akhir dan mengunci tanda koefisien mencegah 70% kesalahan ceroboh.",
                    whyTrapFails = "Terburu-buru mengolah angka tanpa mengunci tanda dan target akhir sering menghasilkan jawaban yang menjawab hal berbeda."
                ),
                StemMicroCheckpoint(
                    stageNumber = 2,
                    chunkId = "stem_s2_setup_law",
                    title = "Tahap 2 · Tulis Persamaan Simbolik & Substitusi Rapi",
                    question = "Saat memindahkan suku atau menyederhanakan langkah aljabar, aturan wajibnya adalah...",
                    options = listOf(
                        "Lakukan operasi seimbang di kedua ruas, balik tanda saat pindah ruas, lalu uji balik ke soal awal",
                        "Pindahkan suku ke ruas lain tanpa mengubah tandanya",
                        "Berhenti begitu menemukan angka pertama tanpa verifikasi"
                    ),
                    correctIndex = 0,
                    whyCorrect = "Benar! Keseimbangan kedua ruas + substitusi balik menjamin nol kesalahan tanda.",
                    whyTrapFails = "Lupa membalik tanda saat pindah ruas adalah kesalahan aljabar yang paling sering terjadi."
                )
            )
        }
        return listOf(s1, s2).map { cp ->
            permuteCheckpointOptions(cp, seedKey = "${problem.id}|${problem.nodeId}|${cp.stageNumber}")
        }
    }

    /**
     * Deterministically permutes multiple-choice options per problem & stage so the correct
     * answer is evenly distributed across A, B, and C (never trivially always A).
     */
    private fun permuteCheckpointOptions(cp: StemMicroCheckpoint, seedKey: String): StemMicroCheckpoint {
        if (cp.options.size < 2) return cp
        val correctText = cp.options.getOrElse(cp.correctIndex) { cp.options.first() }
        val rng = kotlin.random.Random(seedKey.hashCode())
        val indexed = cp.options.indices.toMutableList()
        // Fisher-Yates deterministic shuffle
        for (i in indexed.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = indexed[i]
            indexed[i] = indexed[j]
            indexed[j] = tmp
        }
        val shuffled = indexed.map { cp.options[it] }
        val newCorrectIdx = shuffled.indexOf(correctText).coerceAtLeast(0)
        return cp.copy(options = shuffled, correctIndex = newCorrectIdx)
    }

    // =========================================================================
    // 4. GRANULAR SUB-PATTERN ADAPTIVE TELEMETRY & PINPOINTING
    // =========================================================================

    private data class PatternObs(
        val chunkId: String,
        val scorePercent: Int,
        val passed: Boolean,
        val weakSlotNote: String,
        val timestamp: Long
    )

    private val patIdRegex = Regex("PAT_ID=([a-z0-9_]+)")
    private val patScoreRegex = Regex("PAT_SCORE=(\\d+)")
    private val patSlotsRegex = Regex("PAT_SLOTS=([^;|\\s]+)")

    fun computeAdaptiveProfile(
        attempts: List<PracticeAttemptEntity>,
        oralRecordings: List<OralDrillRecordingEntity>
    ): PatternAdaptiveProfile {
        val obsByChunk = mutableMapOf<String, MutableList<PatternObs>>()
        fun addObs(obs: PatternObs) {
            obsByChunk.getOrPut(obs.chunkId) { mutableListOf() }.add(obs)
        }

        // 1) Parse explicit PAT_ID telemetry from practice_attempts (Writing chunks, Full Essay breakdowns, STEM stages)
        for (att in attempts.sortedBy { it.createdAtEpoch }) {
            if (att.difficulty == "DIAGNOSTIC" || att.id.startsWith("diag_")) continue
            val note = att.recognizedWorkflowNote
            val matches = patIdRegex.findAll(note).toList()
            if (matches.isNotEmpty()) {
                // Support multiple semicolon/pipe separated chunk records inside one full essay or STEM session
                val segments = note.split("||")
                for (seg in segments) {
                    val cid = patIdRegex.find(seg)?.groupValues?.get(1) ?: continue
                    val score = patScoreRegex.find(seg)?.groupValues?.get(1)?.toIntOrNull()
                        ?: if (att.isCorrect) 85 else 40
                    val slotsRaw = patSlotsRegex.find(seg)?.groupValues?.get(1).orEmpty()
                    val failedSlot = slotsRaw.split(",")
                        .firstOrNull { it.endsWith(":0") }
                        ?.substringBefore(":")
                        .orEmpty()
                    addObs(
                        PatternObs(
                            chunkId = cid,
                            scorePercent = score.coerceIn(0, 100),
                            passed = score >= 75,
                            weakSlotNote = failedSlot.ifBlank { att.errorTag },
                            timestamp = att.createdAtEpoch
                        )
                    )
                }
            } else if (att.nodeId != "eng_academic_writing" && att.nodeId != "eng_writing_academic") {
                // 2) Infer STEM stage mastery automatically from real STEM error tags!
                val tag = att.errorTag.uppercase()
                val stageId = when {
                    tag in setOf("BELUM_PERNAH", "BELUM_TAHU", "NO_CLUE", "KONSEP_DASAR", "KONSEP_ATURAN", "SALAH_DOMAIN") -> "stem_s1_pattern_trap"
                    tag in setOf("SALAH_RUMUS", "SALAH_METODE", "BENAR_PAKAI_HINT", "TERBURU_BURU") -> "stem_s2_setup_law"
                    tag in setOf("SALAH_TANDA", "SELISIH_HITUNG", "FAKTOR_DUA", "TERBALIK_RASIO", "SALAH_DESIMAL_10X", "SALAH_HITUNG", "SLIP_SALIN_CANVAS", "FORMAT_JAWABAN") -> "stem_s3_calc_precision"
                    tag in setOf("AKAR_PALSU", "JEBAKAN_KONSEP", "JEBAKAN_KLASIK", "SALAH_SATUAN", "SALAH_KUADRAN") -> "stem_s4_verify_guard"
                    att.isCorrect -> null
                    else -> "stem_s2_setup_law"
                }
                if (stageId != null) {
                    val score = if (att.isCorrect && tag == "BENAR_PAKAI_HINT") 62 else if (att.isCorrect) 90 else 30
                    addObs(PatternObs(stageId, score, score >= 75, tag, att.createdAtEpoch))
                } else if (att.isCorrect) {
                    // Clean independent solve strengthens all 4 STEM stages gently
                    listOf("stem_s1_pattern_trap", "stem_s2_setup_law", "stem_s3_calc_precision", "stem_s4_verify_guard").forEach { sid ->
                        addObs(PatternObs(sid, 90, true, "", att.createdAtEpoch))
                    }
                }
            }
        }

        // 3) Parse explicit PAT_ID telemetry from oral_recordings
        for (rec in oralRecordings.sortedBy { it.createdAtEpoch }) {
            if (rec.id.startsWith("diag_")) continue
            val note = rec.notes
            val cid = patIdRegex.find(note)?.groupValues?.get(1)
            if (cid != null) {
                val score = patScoreRegex.find(note)?.groupValues?.get(1)?.toIntOrNull() ?: rec.overallScore
                val failedSlot = patSlotsRegex.find(note)?.groupValues?.get(1)
                    ?.split(",")?.firstOrNull { it.endsWith(":0") }?.substringBefore(":").orEmpty()
                addObs(PatternObs(cid, score.coerceIn(0, 100), score >= 75, failedSlot.ifBlank { rec.primaryWeaknessTag }, rec.createdAtEpoch))
            }
        }

        val states = allBlueprints.map { bp ->
            val hist = obsByChunk[bp.chunkId].orEmpty().sortedBy { it.timestamp }
            val attemptsCount = hist.size
            val passesCount = hist.count { it.passed }
            val recent = hist.takeLast(4)
            // Recency-weighted mastery: 0% when unattempted (strictly zero until actually practiced)
            val masteryPct = if (attemptsCount == 0) {
                0
            } else {
                var wSum = 0.0
                var vSum = 0.0
                recent.forEachIndexed { idx, o ->
                    val w = (idx + 1).toDouble()
                    wSum += w
                    vSum += w * o.scorePercent
                }
                (vSum / wSum).roundToInt().coerceIn(0, 100)
            }
            var consecFails = 0
            for (o in hist.asReversed()) {
                if (!o.passed) consecFails++ else break
            }
            val status = when {
                attemptsCount == 0 -> "BELUM DILATIH"
                consecFails >= 2 || masteryPct < 55 -> "STUCK"
                masteryPct < 78 -> "BERKEMBANG"
                else -> "KUAT"
            }
            val scaffold = when {
                attemptsCount == 0 || status == "STUCK" -> ScaffoldTier.GUIDED_CHUNK
                status == "BERKEMBANG" -> ScaffoldTier.PARTIAL_SCAFFOLD
                else -> ScaffoldTier.FULL_INTEGRATION
            }
            val lastWeak = hist.lastOrNull { !it.passed }?.weakSlotNote.orEmpty()
            SubPatternMasteryState(
                chunkId = bp.chunkId,
                domain = bp.domain,
                trackKey = bp.trackKey,
                orderIndex = bp.orderIndex,
                title = bp.title,
                shortLabel = bp.shortLabel,
                attempts = attemptsCount,
                passes = passesCount,
                masteryPercent = masteryPct,
                consecutiveFails = consecFails,
                recommendedScaffold = scaffold,
                lastWeakSlotNote = lastWeak,
                status = status
            )
        }

        fun pickWeakest(domain: PatternDomain): SubPatternMasteryState? {
            val pool = states.filter { it.domain == domain }
            // Prioritize actively STUCK chunks first, then lowest attempted <78%, then first unattempted chunk
            return pool.filter { it.status == "STUCK" }.minByOrNull { it.masteryPercent }
                ?: pool.filter { it.attempts > 0 && it.masteryPercent < 78 }.minByOrNull { it.masteryPercent }
                ?: pool.firstOrNull { it.attempts == 0 }
                ?: pool.minByOrNull { it.masteryPercent }
        }

        val weakWr = pickWeakest(PatternDomain.WRITING)
        val weakSp = pickWeakest(PatternDomain.SPEAKING)
        val weakSt = pickWeakest(PatternDomain.STEM)

        val wrReadyMap = listOf("IELTS_TASK2", "IELTS_TASK1", "RESEARCH").associateWith { track ->
            val trackChunks = states.filter { it.domain == PatternDomain.WRITING && it.trackKey == track }
            trackChunks.isNotEmpty() && trackChunks.all { it.attempts >= 1 && it.masteryPercent >= 70 }
        }
        val spReadyMap = listOf("ORAL_MATH", "IELTS_PART1", "IELTS_PART2", "INTERVIEW").associateWith { track ->
            val trackChunks = states.filter { it.domain == PatternDomain.SPEAKING && it.trackKey == track }
            trackChunks.isNotEmpty() && trackChunks.all { it.attempts >= 1 && it.masteryPercent >= 70 }
        }
        val stemReadyCold = states.filter { it.domain == PatternDomain.STEM }
            .let { list -> list.isNotEmpty() && list.all { it.attempts >= 1 && it.masteryPercent >= 70 } }

        val stuckAny = states.filter { it.status == "STUCK" }.minByOrNull { it.masteryPercent }
        val headline = when {
            stuckAny != null -> "Titik macet terdeteksi di ${stuckAny.shortLabel} (${stuckAny.title}, ${stuckAny.masteryPercent}%). Latih pecahan pola ini dulu sebelum integrasi penuh."
            states.none { it.attempts > 0 } -> "Mode Belajar Bertahap siap: mulai pecah dari 1 paragraf Writing, 1 bagian Speaking, dan Tahap 1-2 Pola STEM."
            else -> "Adaptasi pola aktif: fokus berikutnya ${weakSt?.shortLabel ?: ""} · ${weakWr?.shortLabel ?: ""} · ${weakSp?.shortLabel ?: ""}."
        }

        return PatternAdaptiveProfile(
            chunkStates = states,
            weakestWritingChunk = weakWr,
            weakestSpeakingChunk = weakSp,
            weakestStemStage = weakSt,
            readyForFullWritingTrack = wrReadyMap,
            readyForFullSpeakingTrack = spReadyMap,
            readyForColdStem = stemReadyCold,
            headlineInsight = headline
        )
    }
}
