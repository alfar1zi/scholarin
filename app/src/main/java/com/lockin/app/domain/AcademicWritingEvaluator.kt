package com.lockin.app.domain

import kotlin.math.roundToInt
import kotlin.math.sqrt

data class WritingPrompt(
    val id: String,
    val track: String, // "IELTS_TASK2", "IELTS_TASK1", "RESEARCH"
    val label: String,
    val prompt: String,
    val targetWords: Int,
    val starterWords: Int,
    val topicKeywords: List<String>,
    val structureSlots: List<String>,
    val phraseBank: List<String>,
    val modelOpening: String
)

data class WritingSubSkillDiagnosis(
    val code: String,          // e.g. WR_COMPLEX_SENTENCES
    val title: String,         // e.g. "Complex Sentences & Klausa"
    val status: String,        // "KURANG", "CUKUP", "KUAT"
    val metricLabel: String,   // e.g. "1/5 kalimat (20%)"
    val diagnosis: String,     // Exact problem or strength observed in the user's text
    val howToFix: String       // Concrete rewrite / before -> after coaching
)

data class SentenceForensicAudit(
    val index: Int,
    val text: String,
    val wordCount: Int,
    val clauseType: String,     // "FRAGMENT", "SIMPLE", "COMPOUND", "COMPLEX", "COMPOUND_COMPLEX", "RUN_ON"
    val role: String,           // "THESIS_OVERVIEW", "EVIDENCE_DATA", "CONCESSION", "CAUSE_EFFECT", "CONCLUSION", "SUPPORTING"
    val qualityTag: String,     // "KUAT", "POLES", "PERBAIKI"
    val issues: List<String> = emptyList(),
    val upgradeHint: String = ""
)

data class PromptChecklistItem(
    val label: String,
    val passed: Boolean,
    val detail: String
)

data class AcademicWritingEvaluation(
    val wordCount: Int,
    val sentenceCount: Int,
    val paragraphCount: Int,
    val taskScore: Int,
    val cohesionScore: Int,
    val lexicalScore: Int,
    val grammarScore: Int,
    val overallScore: Int,
    val estimatedBand: Double,
    val complexSentenceRatio: Double = 0.0,
    val repeatedWords: List<String> = emptyList(),
    val connectorsUsed: List<String>,
    val academicTermsUsed: List<String>,
    val informalFlags: List<String>,
    val subSkills: List<WritingSubSkillDiagnosis> = emptyList(),
    val primaryWeaknessTag: String = "",
    val weakTagCodes: List<String> = emptyList(),
    val grammarErrorFlags: List<String> = emptyList(),
    val strengths: List<String>,
    val revisionActions: List<String>,
    val passedTarget: Boolean,
    val microInefficiencies: List<String> = emptyList(),
    val targetBandRoadmap: List<String> = emptyList(),
    val sentenceAudits: List<SentenceForensicAudit> = emptyList(),
    val promptChecklist: List<PromptChecklistItem> = emptyList(),
    val weakWordReplacements: List<String> = emptyList()
)

/**
 * Deterministic, offline IELTS Academic Writing & Research Writing evaluator.
 * Produces 4 IELTS band scores PLUS an 8-factor granular diagnostic breakdown:
 * 1) Complex Sentences & Subordination
 * 2) Sentence Rhythm & Length Variety
 * 3) Paragraph & Thesis/Conclusion Architecture
 * 4) Logical Connector Axes (Contrast, Cause, Addition, Example)
 * 5) Lexical Diversity & Exact Over-Repeated Word Detection
 * 6) Academic Register & Formality
 * 7) Evidence, Specificity & Academic Hedging
 * 8) Mechanics & Capitalization/Punctuation
 */
object AcademicWritingEvaluator {

    private val contrastLinks = listOf(
        "however", "although", "whereas", "nevertheless", "nonetheless",
        "in contrast", "on the other hand", "despite", "conversely", "while"
    )
    private val causeLinks = listOf(
        "therefore", "consequently", "as a result", "thus", "hence",
        "due to", "because", "leads to", "results in"
    )
    private val additionLinks = listOf(
        "furthermore", "moreover", "in addition", "additionally",
        "firstly", "secondly", "finally", "subsequently"
    )
    private val exampleLinks = listOf(
        "for example", "for instance", "specifically", "such as",
        "notably", "in particular", "demonstrates", "indicates"
    )

    private val hedgingTerms = listOf(
        "may", "might", "could", "likely", "tends to", "suggests", "suggest",
        "indicates", "indicate", "appears", "generally", "often", "potentially", "largely"
    )

    private val absoluteOverclaims = listOf(
        "always", "never", "everyone", "all people", "100%", "definitely prove", "impossible"
    )

    private val thesisConclusionMarkers = listOf(
        "i believe", "i argue", "this essay", "this project", "this study", "this curriculum",
        "we propose", "my motivation", "my interest", "my goal", "my objective",
        "overall", "in conclusion", "to conclude", "ultimately", "in summary", "therefore", "consequently"
    )

    private val stopWords = setOf(
        "the", "and", "for", "that", "this", "with", "from", "are", "was", "were", "have",
        "has", "had", "not", "but", "can", "will", "into", "their", "they", "them", "its",
        "than", "then", "also", "more", "most", "very", "only", "when", "what", "which",
        "while", "where", "there", "these", "those", "about", "over", "under", "between",
        "through", "such", "many", "much", "some", "been", "being", "should", "would", "could"
    )

    private val academicVocab = setOf(
        "analyze", "analysis", "approach", "architecture", "assess", "autonomous", "autonomy",
        "calibration", "challenge", "compare", "component", "conclude", "constraint", "contribute",
        "correlation", "criteria", "critical", "data", "demonstrate", "derive", "design",
        "determine", "distribution", "drift", "efficiency", "empirical", "enable", "enhance",
        "environment", "error", "estimate", "evaluate", "evidence", "factor", "feedback",
        "framework", "fundamental", "fusion", "hypothesis", "identify", "impact", "implement",
        "implementation", "improve", "indicate", "infrastructure", "integrate", "latency",
        "limitation", "maintain", "mechanism", "method", "methodology", "metric", "mitigate",
        "model", "navigation", "objective", "observe", "optimal", "optimize", "parameter",
        "perception", "performance", "precision", "primary", "principle", "process", "propose",
        "reliable", "reliability", "require", "research", "result", "robust", "scale", "sensor",
        "significant", "significantly", "simulation", "stability", "strategy", "structure",
        "substantial", "suggest", "system", "systematic", "technique", "technology", "trend",
        "validate", "validation", "variable", "variance", "verify", "vision"
    )

    private val informalPatterns = listOf(
        "don't" to "Ganti kontraksi 'don't' -> 'do not'",
        "can't" to "Ganti kontraksi 'can't' -> 'cannot'",
        "won't" to "Ganti kontraksi 'won't' -> 'will not'",
        "isn't" to "Ganti kontraksi 'isn't' -> 'is not'",
        "it's" to "Ganti kontraksi 'it's' -> 'it is'",
        "gonna" to "Hindari slang 'gonna' -> 'likely to / going to'",
        "wanna" to "Hindari slang 'wanna' -> 'aim to / intend to'",
        "a lot of" to "Ganti 'a lot of' -> 'numerous / substantial / a significant number of'",
        "stuff" to "Ganti 'stuff' -> istilah spesifik ('components / factors')",
        "very good" to "Ganti 'very good' -> 'effective / robust / beneficial'",
        "very bad" to "Ganti 'very bad' -> 'detrimental / severe / ineffective'",
        "big problem" to "Ganti 'big problem' -> 'major challenge / critical limitation'"
    )

    private val functionWords = setOf(
        "the", "a", "an", "is", "are", "was", "were", "be", "been", "being", "to", "of", "in",
        "on", "for", "with", "as", "by", "at", "from", "that", "this", "it", "they", "we", "i",
        "and", "or", "but", "not", "can", "will", "would", "should", "may", "might", "could",
        "have", "has", "had", "do", "does", "did", "their", "its", "these", "those", "which",
        "who", "than", "into", "over", "under", "between", "through", "such", "more", "most"
    )

    private val subordinateMarkers = setOf(
        "which", "although", "whereas", "while", "because", "since",
        "unless", "whereby", "whose", "whenever", "that", "if", "even"
    )

    val promptBank: List<WritingPrompt> = listOf(
        WritingPrompt(
            id = "wr_ielts2_1",
            track = "IELTS_TASK2",
            label = "IELTS Task 2 · Autonomy & Society",
            prompt = "Autonomous systems and robotics are increasingly replacing repetitive human labor. Do the advantages of this development outweigh the disadvantages?",
            targetWords = 250,
            starterWords = 110,
            topicKeywords = listOf("autonomous", "robot", "labor", "work", "advantage", "disadvantage", "safety", "economy", "automation"),
            structureSlots = listOf(
                "1. Intro: Paraphrase topik + nyatakan posisi jelas (thesis).",
                "2. Body 1 (Keuntungan): Klaim utama -> mekanisme -> contoh nyata (presisi/keselamatan).",
                "3. Body 2 (Tantangan + Kontras): Akui risiko (transisi kerja) -> jelaskan mitigasi/reskilling.",
                "4. Conclusion: Ringkas argumen inti tanpa menambah ide baru."
            ),
            phraseBank = listOf(
                "While automation raises valid concerns regarding...",
                "A primary advantage of autonomous systems is that...",
                "Consequently, industries can achieve higher precision...",
                "In contrast, critics argue that...",
                "To conclude, although challenges remain, the benefits outweigh..."
            ),
            modelOpening = "The rapid deployment of autonomous robotics across manufacturing and logistics has transformed modern labor. Although this transition creates short-term employment disruption, I believe its long-term gains in safety and precision clearly outweigh the drawbacks."
        ),
        WritingPrompt(
            id = "wr_ielts2_2",
            track = "IELTS_TASK2",
            label = "IELTS Task 2 · STEM Funding",
            prompt = "Some people believe governments should prioritize funding practical engineering and technology research over pure theoretical science. Discuss both views and give your own opinion.",
            targetWords = 250,
            starterWords = 110,
            topicKeywords = listOf("government", "funding", "engineering", "technology", "science", "theoretical", "research", "practical", "innovation"),
            structureSlots = listOf(
                "1. Intro: Konteks perdebatan + nyatakan pendapat seimbangmu.",
                "2. Body 1 (Applied Engineering): Dampak cepat ke industri, kesehatan, infrastruktur.",
                "3. Body 2 (Pure Science): Fondasi matematika/fisika melahirkan teknologi masa depan.",
                "4. Conclusion: Mengapa pendanaan berimbang paling berkelanjutan."
            ),
            phraseBank = listOf(
                "Proponents of applied research contend that...",
                "Nevertheless, theoretical breakthroughs often serve as...",
                "For instance, modern computer vision relies directly on...",
                "Therefore, an optimal allocation requires..."
            ),
            modelOpening = "Public research budgets are always finite, prompting debate over whether applied engineering or foundational science deserves greater investment. While practical engineering yields immediate societal value, neglecting pure theory undermines future innovation."
        ),
        WritingPrompt(
            id = "wr_ielts1_1",
            track = "IELTS_TASK1",
            label = "IELTS Task 1 · Sensor Drift Data",
            prompt = "Summarize the key trends from an experiment comparing position error over 60 seconds: Standalone IMU error rose sharply from 0.2m at 10s to 8.4m at 60s, while IMU + Camera Kalman Fusion stayed stable between 0.15m and 0.42m.",
            targetWords = 150,
            starterWords = 85,
            topicKeywords = listOf("error", "imu", "camera", "fusion", "kalman", "second", "stable", "increase", "rose", "drift"),
            structureSlots = listOf(
                "1. Paraphrase: Jelaskan apa yang dibandingkan data (dua metode estimasi posisi selama 60 detik).",
                "2. Overview (Wajib IELTS Band 7): Sorot tren paling mencolok tanpa detail angka dulu.",
                "3. Detail 1: Angka IMU tunggal (0.2m -> 8.4m, akumulasi drift).",
                "4. Detail 2: Perbandingan kontras dengan Sensor Fusion (tetap 0.15m sampai 0.42m)."
            ),
            phraseBank = listOf(
                "The dataset compares the localization accuracy of...",
                "Overall, it is evident that standalone IMU suffers from...",
                "In stark contrast, the fused system remained consistently below...",
                "Over the 60-second interval, the gap widened significantly..."
            ),
            modelOpening = "The data illustrates the localization error of two navigation approaches measured across a 60-second trial. Overall, whereas standalone IMU drift escalated dramatically over time, combining IMU measurements with camera fusion maintained stable accuracy."
        ),
        WritingPrompt(
            id = "wr_ielts1_2",
            track = "IELTS_TASK1",
            label = "IELTS Task 1 · PID Control Response",
            prompt = "Summarize the key trends comparing three drone altitude controllers after a 2.0m step input: P-only oscillated with 28.5% overshoot and 4.8s settling time, PD reduced overshoot to 9.2% (2.1s settling), while tuned PID reached 3.4% overshoot and 1.4s settling with 0.02m steady-state error.",
            targetWords = 150,
            starterWords = 85,
            topicKeywords = listOf("controller", "overshoot", "settling", "pid", "error", "altitude", "drone", "reduced", "stable", "comparison"),
            structureSlots = listOf(
                "1. Paraphrase: Jelaskan ketiga konfigurasi kontroler (P, PD, PID) pada respons ketinggian drone.",
                "2. Overview: Sorot penurunan overshoot dan waktu stabilisasi secara drastis pada PID.",
                "3. Detail 1: Angka P-only (28.5% overshoot, 4.8s) dibanding PD (9.2%, 2.1s).",
                "4. Detail 2: Kinerja PID tertala (3.4% overshoot, 1.4s, error steady-state 0.02m)."
            ),
            phraseBank = listOf(
                "The experimental data compares the transient response of...",
                "Overall, adding derivative and integral terms substantially lowered...",
                "Specifically, the proportional-only controller exhibited...",
                "By comparison, the tuned PID configuration converged in..."
            ),
            modelOpening = "The experimental results compare the step-response performance of three altitude controllers tested on a quadrotor platform. Overall, introducing derivative and integral feedback markedly reduced both overshoot and settling time."
        ),
        WritingPrompt(
            id = "wr_ielts1_3",
            track = "IELTS_TASK1",
            label = "IELTS Task 1 · Robot Payload & Endurance",
            prompt = "Describe the relationship between sensor payload and flight endurance across four autonomous quadrotor setups: 0.2kg payload yielded 34.5 minutes, 0.5kg yielded 27.2 minutes, 1.0kg dropped to 18.6 minutes, and 1.5kg dropped sharply to 11.4 minutes.",
            targetWords = 145,
            starterWords = 80,
            topicKeywords = listOf("payload", "endurance", "flight", "minutes", "dropped", "quadrotor", "sensor", "weight", "decrease", "trend"),
            structureSlots = listOf(
                "1. Paraphrase: Hubungan beban sensor (kg) terhadap durasi terbang (menit) di 4 konfigurasi.",
                "2. Overview: Tren penurunan non-linear yang makin tajam saat beban melewati 1.0kg.",
                "3. Detail 1: Rentang beban ringan (0.2kg -> 34.5 mnt; 0.5kg -> 27.2 mnt).",
                "4. Detail 2: Penurunan curam pada beban berat (1.0kg -> 18.6 mnt; 1.5kg -> 11.4 mnt)."
            ),
            phraseBank = listOf(
                "The figures illustrate how increasing onboard payload affects...",
                "Overall, flight endurance declined consistently as mass increased...",
                "Between 0.2kg and 0.5kg, endurance fell moderately from...",
                "However, once payload reached 1.5kg, flight time contracted sharply to..."
            ),
            modelOpening = "The data outlines how onboard sensor payload influences the flight endurance of an autonomous quadrotor across four weight configurations. Overall, flight duration fell steadily with additional mass, with the steepest decline occurring above 1.0kg."
        ),
        WritingPrompt(
            id = "wr_research_1",
            track = "RESEARCH",
            label = "Research Abstract · Perception & Control",
            prompt = "Write a concise academic research abstract (Problem -> Method -> Expected Result) for a student project building a low-cost autonomous mobile robot using IMU + Camera sensor fusion and a PID controller.",
            targetWords = 130,
            starterWords = 80,
            topicKeywords = listOf("robot", "imu", "camera", "sensor", "fusion", "pid", "control", "drift", "navigation", "accuracy"),
            structureSlots = listOf(
                "1. Problem: Mengapa robot murah gagal navigasi akurat (drift IMU / noise visual).",
                "2. Method: Bagaimana Kalman/Complementary filter + kontrol PID menyelesaikannya.",
                "3. Evaluation: Metrik yang diuji (RMSE posisi, waktu konvergensi, stabilitas).",
                "4. Contribution: Dampak praktis pada platform edukasi/drone otonom terjangkau."
            ),
            phraseBank = listOf(
                "Accurate state estimation remains a critical challenge for...",
                "To address this limitation, we propose a lightweight...",
                "Experimental evaluation in simulation demonstrates that...",
                "These findings suggest that reliable autonomy is achievable..."
            ),
            modelOpening = "Reliable state estimation on low-cost mobile robots is frequently degraded by gyroscope drift and noisy visual features. To mitigate this limitation, this project integrates IMU measurements with monocular camera odometry through a lightweight complementary filter coupled with a tuned PID trajectory controller."
        ),
        WritingPrompt(
            id = "wr_research_2",
            track = "RESEARCH",
            label = "Motivation Statement · Scholarship Fit",
            prompt = "Write one focused academic motivation paragraph explaining why you want to study Perception & Autonomy Engineering abroad and how your math/physics foundation connects to real-world robotics.",
            targetWords = 140,
            starterWords = 85,
            topicKeywords = listOf("perception", "autonomy", "engineering", "robotics", "math", "physics", "control", "vision", "study", "research"),
            structureSlots = listOf(
                "1. Hook Akademik: Masalah teknis nyata yang menarik minatmu (bukan klise sejak kecil).",
                "2. Bukti Fondasi: Hubungkan Matematika/Fisika/proyek nyata yang sedang dibangun.",
                "3. Kecocokan Kurikulum: Mengapa program CS/EE/Robotics tujuan jadi jembatan paling pas.",
                "4. Tujuan Jelas: Kontribusi riset/R&D setelah lulus."
            ),
            phraseBank = listOf(
                "My interest in Perception and Autonomy stems from...",
                "Through building embedded control and computer vision prototypes, I observed that...",
                "This curriculum directly aligns with my goal to...",
                "Ultimately, I aim to apply rigorous control theory to..."
            ),
            modelOpening = "My motivation to pursue Perception and Autonomy Engineering stems from a concrete engineering challenge: enabling resource-constrained machines to interpret noisy physical environments reliably. Strengthening my foundation in calculus, linear algebra, and classical mechanics has shown me how mathematical models directly govern robotic stability."
        ),
        WritingPrompt(
            id = "wr_gks_ps",
            track = "RESEARCH",
            label = "GKS-U Personal Statement · STEM Journey",
            prompt = "Write a focused two-paragraph GKS-U Personal Statement section describing one concrete technical obstacle you faced in math, coding, or robotics, how you solved it methodically, and how it prepared you for POSTECH or UNIST.",
            targetWords = 180,
            starterWords = 100,
            topicKeywords = listOf("challenge", "robotics", "math", "code", "system", "research", "postech", "unist", "engineering", "solution"),
            structureSlots = listOf(
                "1. Paragraf 1 (Masalah & Proses): Ceritakan 1 hambatan teknis nyata + eksperimen perbaikanmu dengan angka/hasil.",
                "2. Paragraf 2 (Refleksi & Kecocokan Kampus): Hubungkan pelajaran itu dengan kurikulum riset S1 Korea (POSTECH/UNIST)."
            ),
            phraseBank = listOf(
                "While developing an embedded control prototype, I encountered...",
                "To isolate the root cause systematically, I measured...",
                "Consequently, this experience shaped my readiness for...",
                "At POSTECH/UNIST, I hope to build upon this foundation by..."
            ),
            modelOpening = "While implementing a real-time sensor fusion filter for a low-cost rover, I confronted severe orientation drift that rendered basic proportional control unstable. Rather than tuning gains blindly, I analyzed the gyroscope noise variance and paired it with accelerometer tilt correction."
        ),
        WritingPrompt(
            id = "wr_gks_plan",
            track = "RESEARCH",
            label = "GKS-U Study Plan · Year 1-4 Roadmap",
            prompt = "Write a structured GKS-U Study Plan (2-3 short paragraphs) outlining your undergraduate coursework priorities (Years 1-2 math/physics/programming, Years 3-4 control/vision lab research) and post-graduation R&D goal.",
            targetWords = 190,
            starterWords = 105,
            topicKeywords = listOf("study", "plan", "year", "math", "control", "vision", "laboratory", "research", "robotics", "graduation"),
            structureSlots = listOf(
                "1. Tahun 1-2: Fondasi matematika rekayasa, fisika, sirkuit/embedded, dan pemrograman C++/Python.",
                "2. Tahun 3-4: Mata kuliah Computer Vision, Control Theory, Sensor Fusion, dan proyek riset lab.",
                "3. Pasca Lulus: Rencana S2 / R&D autonomi dan kontribusi nyata."
            ),
            phraseBank = listOf(
                "During my first two undergraduate years, I plan to consolidate...",
                "In my junior and senior years, I intend to join a laboratory focused on...",
                "Specifically, I aim to investigate how lightweight perception models...",
                "After graduation, my long-term objective is to..."
            ),
            modelOpening = "My undergraduate study plan is structured to bridge rigorous mathematical fundamentals with hands-on autonomous systems research. During the first two years, I will focus on linear algebra, multivariable calculus, differential equations, and embedded systems programming."
        ),
        WritingPrompt(
            id = "wr_gks_korean_bridge",
            track = "RESEARCH",
            label = "GKS-U Study Plan · Korean Year & Lab Bridge",
            prompt = "Write a concise two-paragraph GKS-U plan explaining how you will achieve TOPIK Level 4-5 during the mandatory 1-year Korean language program while maintaining your Calculus/Physics readiness for English-medium STEM courses at POSTECH or UNIST.",
            targetWords = 175,
            starterWords = 95,
            topicKeywords = listOf("korean", "topik", "language", "year", "calculus", "physics", "postech", "unist", "study", "schedule"),
            structureSlots = listOf(
                "1. Strategi 1 Tahun Bahasa Korea: Rutinitas harian, target TOPIK, dan integrasi budaya lokal.",
                "2. Menjaga Tajamnya STEM: Bagaimana kamu merawat latihan Kalkulus/Fisika & riset sambil belajar bahasa Korea."
            ),
            phraseBank = listOf(
                "To maximize the mandatory one-year Korean language program, I will...",
                "Simultaneously, to prevent technical skill decay before entering university lectures...",
                "By allocating dedicated weekly intervals to mathematical review...",
                "This dual-track strategy ensures a smooth transition into..."
            ),
            modelOpening = "To maximize the mandatory one-year Korean language program, I plan to combine daily intensive classroom immersion with structured academic vocabulary building aimed at TOPIK Level 4 or higher. Simultaneously, I will maintain weekly calculus and physics problem-solving sessions so my STEM readiness remains sharp for university lectures."
        ),
        WritingPrompt(
            id = "wr_ielts2_3",
            track = "IELTS_TASK2",
            label = "IELTS Task 2 · AI Safety vs Speed",
            prompt = "Some engineers argue that strict safety regulations slow down the progress of artificial intelligence and autonomous vehicles, while others contend that regulation is essential before public deployment. Discuss both views and give your own opinion.",
            targetWords = 250,
            starterWords = 110,
            topicKeywords = listOf("safety", "regulation", "artificial", "intelligence", "autonomous", "vehicle", "innovation", "deployment", "risk", "public"),
            structureSlots = listOf(
                "1. Intro: Paraphrase dilema kecepatan inovasi vs regulasi keselamatan + posisi jelas.",
                "2. Body 1 (Sisi Inovasi): Mengapa aturan terlalu kaku memperlambat iterasi riset & biaya pengujian.",
                "3. Body 2 (Sisi Keselamatan): Mengapa verifikasi formal & standar ketat mencegah kegagalan fatal di jalan raya.",
                "4. Conclusion: Usulkan regulasi berbasis risiko (sandbox pengujian bertahap)."
            ),
            phraseBank = listOf(
                "Critics of stringent oversight argue that excessive compliance...",
                "Conversely, safety researchers emphasize that deploying unverified...",
                "A pragmatic middle ground involves staged testing frameworks...",
                "Ultimately, sustainable technological adoption depends on..."
            ),
            modelOpening = "The rapid expansion of autonomous vehicles and AI-driven systems has intensified debate over how strictly these technologies should be regulated prior to public release. Although overly rigid rules can delay prototyping, I argue that staged safety verification is indispensable for earning public trust."
        )
    )

    fun promptsForTrack(track: String): List<WritingPrompt> =
        promptBank.filter { it.track == track }.ifEmpty { promptBank }

    fun evaluate(
        prompt: WritingPrompt,
        rawText: String,
        isZeroStart: Boolean = false
    ): AcademicWritingEvaluation {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) {
            return AcademicWritingEvaluation(
                wordCount = 0,
                sentenceCount = 0,
                paragraphCount = 0,
                taskScore = 0,
                cohesionScore = 0,
                lexicalScore = 0,
                grammarScore = 0,
                overallScore = 0,
                estimatedBand = 0.0,
                connectorsUsed = emptyList(),
                academicTermsUsed = emptyList(),
                informalFlags = emptyList(),
                strengths = emptyList(),
                revisionActions = listOf("Mulai dengan 1 kalimat pembuka memakai kerangka struktur di atas, lalu tambahkan 1 alasan dan 1 contoh."),
                passedTarget = false
            )
        }

        val paragraphs = trimmed.split(Regex("\\n\\s*\\n+")).map { it.trim() }.filter { it.isNotBlank() }
        val paragraphCount = paragraphs.size.coerceAtLeast(1)

        val rawSentences = splitSentencesSafely(trimmed)
        val sentenceCount = rawSentences.size.coerceAtLeast(1)

        val wordTokens = Regex("[a-zA-Z0-9']+(?:\\.[0-9]+)?").findAll(trimmed.lowercase()).map { it.value }.toList()
        val wordCount = wordTokens.size
        val lower = trimmed.lowercase()

        val effectiveTarget = if (isZeroStart) prompt.starterWords else prompt.targetWords

        // Sentence-level analysis (Complex Sentences, Rhythm, Grammar & Mechanics)
        val sentLengths = rawSentences.map { s -> Regex("[a-zA-Z0-9']+(?:\\.[0-9]+)?").findAll(s).count() }.filter { it > 0 }
        val avgSentLen = if (sentLengths.isEmpty()) 0.0 else sentLengths.average()
        val sentStd = if (sentLengths.size < 2) 0.0 else {
            val v = sentLengths.map { (it - avgSentLen) * (it - avgSentLen) }.average()
            sqrt(v)
        }
        val complexSentences = rawSentences.count { isUnifiedComplexSentence(it) }
        val complexRatio = complexSentences.toDouble() / sentenceCount.toDouble()
        val runOnCount = sentLengths.count { it > 38 }
        val shortChoppyCount = sentLengths.count { it < 9 }
        val uncapitalizedStarts = rawSentences.count { s ->
            val firstNonWs = s.firstOrNull { !it.isWhitespace() && it != '"' && it != '(' && it != '\'' }
            firstNonWs != null && firstNonWs.isLetter() && firstNonWs.isLowerCase()
        }
        val grammarErrors = detectGrammarIssues(rawSentences, lower)

        // Connector axes
        val usedContrast = contrastLinks.filter { containsPhrase(lower, it) }
        val usedCause = causeLinks.filter { containsPhrase(lower, it) }
        val usedAddition = additionLinks.filter { containsPhrase(lower, it) }
        val usedExample = exampleLinks.filter { containsPhrase(lower, it) }
        val allConnectors = (usedContrast + usedCause + usedAddition + usedExample).distinct()
        val categoriesCovered = listOf(usedContrast, usedCause, usedAddition, usedExample).count { it.isNotEmpty() }

        // Lexical variety (Guiraud index corrects Heaps' law bias on longer 250-word essays)
        val contentWords = wordTokens.filter { it.length >= 4 && it !in stopWords && !it.first().isDigit() }
        val uniqueContent = contentWords.toSet()
        val ttr = if (contentWords.isEmpty()) 0.0 else uniqueContent.size.toDouble() / contentWords.size.toDouble()
        val guiraud = if (contentWords.isEmpty()) 0.0 else uniqueContent.size.toDouble() / sqrt(contentWords.size.toDouble())
        val promptTopicSet = prompt.topicKeywords.map { it.lowercase() }.toSet()
        val freqMap = contentWords.groupingBy { it }.eachCount()
        val repeatedWords = freqMap.entries
            .filter { (w, cnt) ->
                val isCoreTopic = w in promptTopicSet || promptTopicSet.any { w.startsWith(it) && it.length >= 4 }
                if (wordCount >= 120 && isCoreTopic) cnt >= 8
                else cnt >= 4 || (wordCount >= 60 && cnt.toDouble() / contentWords.size.coerceAtLeast(1) > 0.09 && cnt >= 3)
            }
            .sortedByDescending { it.value }
            .take(3)
            .map { "${it.key} (${it.value}x)" }

        val awlHits = academicVocab.filter { term -> Regex("\\b${Regex.escape(term)}\\w*\\b").containsMatchIn(lower) }
        val informalHits = informalPatterns.filter { (pat, _) -> containsPhrase(lower, pat) }
        val hedgingHits = hedgingTerms.filter { containsPhrase(lower, it) }
        val overclaimHits = absoluteOverclaims.filter { containsPhrase(lower, it) }
        val hasNumericOrConcreteExample = Regex("\\b\\d+(?:\\.\\d+)?(?:%|\\s*(?:m|s|kg|hz|ms|km|cm|mm|db|v|w)\\b)").containsMatchIn(lower) ||
            Regex("\\b(?!19\\d\\d\\b|20\\d\\d\\b)\\d+\\.\\d+\\b").containsMatchIn(lower) ||
            usedExample.isNotEmpty()
        val hasThesisOrSummary = thesisConclusionMarkers.any { containsPhrase(lower, it) }

        // Anti-cheese integrity checks: detect verbatim prompt copy-paste and keyword/connector word-salad
        val promptTokens = Regex("[a-zA-Z0-9']+").findAll(prompt.prompt.lowercase()).map { it.value }.toList()
        val promptTrigrams = if (promptTokens.size >= 3) {
            (0..promptTokens.size - 3).map { "${promptTokens[it]} ${promptTokens[it + 1]} ${promptTokens[it + 2]}" }.toSet()
        } else emptySet()
        val userTrigrams = if (wordTokens.size >= 3) {
            (0..wordTokens.size - 3).map { "${wordTokens[it]} ${wordTokens[it + 1]} ${wordTokens[it + 2]}" }
        } else emptyList()
        val promptOverlapRatio = if (userTrigrams.isEmpty() || promptTrigrams.isEmpty()) 0.0 else {
            userTrigrams.count { it in promptTrigrams }.toDouble() / userTrigrams.size.toDouble()
        }
        val isPromptCopyPaste = wordCount >= 20 && promptOverlapRatio > 0.52

        val functionWordCount = wordTokens.count { it in functionWords }
        val functionWordRatio = if (wordCount == 0) 0.0 else functionWordCount.toDouble() / wordCount.toDouble()
        val isWordSalad = wordCount >= 20 && functionWordRatio < 0.16

        // 4 Core IELTS Band Scores (0-100)
        val lengthRatio = (wordCount.toDouble() / effectiveTarget.coerceAtLeast(50)).coerceIn(0.0, 1.15)
        val topicHits = prompt.topicKeywords.count { kw -> Regex("\\b${Regex.escape(kw.lowercase())}\\w*\\b").containsMatchIn(lower) }
        val topicRatio = (topicHits.toDouble() / 4.0).coerceIn(0.0, 1.0)
        val isSingleParaPrompt = prompt.id in setOf("wr_research_1", "wr_research_2", "diag_writing") ||
            prompt.prompt.contains("one focused", ignoreCase = true)
        val minParas = when {
            isSingleParaPrompt -> 1
            prompt.track == "IELTS_TASK2" && !isZeroStart -> 3
            else -> 2
        }
        val paraBonus = if (paragraphCount >= minParas) 1.0 else if (paragraphCount == 1 && wordCount >= 90) 0.55 else 0.75
        val copyPenalty = if (isPromptCopyPaste) 35.0 else 0.0
        val saladPenalty = if (isWordSalad) 40.0 else 0.0
        val taskScore = ((minOf(lengthRatio, 1.0) * 48.0) + (topicRatio * 30.0) + (paraBonus * 14.0) + (if (hasThesisOrSummary) 8.0 else 0.0) - copyPenalty - saladPenalty)
            .roundToInt().coerceIn(10, 98)

        val paraCohesionAdj = when {
            isSingleParaPrompt -> 4.0
            paragraphCount >= 2 -> 6.0
            else -> -8.0
        }
        val cohesionRaw = 28.0 + (allConnectors.size.coerceAtMost(7) * 7.0) + (categoriesCovered * 8.0) + paraCohesionAdj - saladPenalty
        val cohesionScore = cohesionRaw.roundToInt().coerceIn(15, 96)

        val richnessScore = (((guiraud - 3.2) / 3.0).coerceIn(0.0, 1.0) * 18.0) + (((ttr - 0.35) / 0.35).coerceIn(0.0, 1.0) * 12.0)
        val awlScore = (awlHits.size.coerceAtMost(10) / 10.0) * 44.0
        val lexPenalty = (informalHits.size * 8.0) + (repeatedWords.size * 5.0) + (if (isPromptCopyPaste) 20.0 else 0.0)
        val lexicalScore = (24.0 + richnessScore + awlScore - lexPenalty).roundToInt().coerceIn(15, 96)

        val lenSweetScore = when {
            avgSentLen in 13.0..24.0 -> 30.0
            avgSentLen in 10.0..13.0 || avgSentLen in 24.0..30.0 -> 22.0
            else -> 12.0
        }
        val complexScore = (complexRatio / 0.55).coerceIn(0.0, 1.0) * 36.0
        val varietyScore = (sentStd / 6.0).coerceIn(0.0, 1.0) * 20.0
        val mechPenalty = (runOnCount * 8.0) + (uncapitalizedStarts * 4.0) + (grammarErrors.size * 6.0) + saladPenalty
        val grammarScore = (14.0 + lenSweetScore + complexScore + varietyScore - mechPenalty)
            .roundToInt().coerceIn(15, 96)

        val rawOverall = ((taskScore + cohesionScore + lexicalScore + grammarScore) / 4.0).roundToInt()
        // Prevent 3-word fragments, verbatim prompt copy-paste, or keyword word-salad from inflating Band scores
        val overall = when {
            wordCount < 15 -> minOf(rawOverall, 22)
            isWordSalad -> minOf(rawOverall, 36)
            isPromptCopyPaste -> minOf(rawOverall, 42)
            wordCount < 35 -> minOf(rawOverall, 42)
            else -> rawOverall
        }
        val rawBand = 3.5 + (overall / 100.0) * 4.5
        val estimatedBand = when {
            wordCount < 15 -> ((rawBand * 2.0).roundToInt() / 2.0).coerceIn(2.5, 3.5)
            isWordSalad || isPromptCopyPaste -> ((rawBand * 2.0).roundToInt() / 2.0).coerceIn(3.5, 4.5)
            wordCount < 35 -> ((rawBand * 2.0).roundToInt() / 2.0).coerceIn(3.5, 4.5)
            else -> ((rawBand * 2.0).roundToInt() / 2.0).coerceIn(4.0, 8.0)
        }

        // Build 8-Factor Granular Sub-Skill Diagnostics (every gap visible + concrete Before -> After fix)
        val subSkills = buildList {
            if (isPromptCopyPaste) {
                add(
                    WritingSubSkillDiagnosis(
                        code = "WR_PROMPT_COPY",
                        title = "Parafrasa & Orisinalitas Prompt",
                        status = "KURANG",
                        metricLabel = "${(promptOverlapRatio * 100).roundToInt()}% salinan soal",
                        diagnosis = "Terlalu banyak frasa yang disalin langsung dari instruksi soal (${(promptOverlapRatio * 100).roundToInt()}%). Penguji IELTS memotong kata yang disalin dari total word count.",
                        howToFix = "Tulis ulang topik di kalimat pembuka memakai sinonim dan struktur klausa milikmu sendiri sebelum masuk ke argumen."
                    )
                )
            }
            if (isWordSalad) {
                add(
                    WritingSubSkillDiagnosis(
                        code = "WR_COHERENCE_SALAD",
                        title = "Struktur Sintaksis Utuh",
                        status = "KURANG",
                        metricLabel = "Rasio kata fungsi ${(functionWordRatio * 100).roundToInt()}%",
                        diagnosis = "Teks terbaca seperti rangkaian kata kunci atau konektor tanpa struktur kalimat Inggris yang utuh (Subjek + Verba + Objek).",
                        howToFix = "Susun setiap kalimat lengkap dengan subjek, kata kerja aktif/pasif, dan objek yang saling terhubung secara logis."
                    )
                )
            }
            // 1. Complex Sentences
            val complexPct = (complexRatio * 100).roundToInt()
            add(
                WritingSubSkillDiagnosis(
                    code = "WR_LOW_COMPLEX_SENTENCE",
                    title = "Complex Sentences & Klausa",
                    status = when {
                        complexPct >= 50 -> "KUAT"
                        complexPct >= 25 -> "CUKUP"
                        else -> "KURANG"
                    },
                    metricLabel = "$complexSentences/$sentenceCount kalimat ($complexPct%)",
                    diagnosis = if (complexPct < 45) {
                        "Kalimat kompleks masih rendah ($complexPct%, target IELTS Band 7 minimal >=50%). Terlalu banyak kalimat tunggal sederhana."
                    } else {
                        "Proporsi kalimat majemuk bertingkat sudah baik ($complexPct%) dengan klausa subordinatif."
                    },
                    howToFix = "Gabungkan 2 kalimat pendek memakai 'Although...', 'Whereas...', atau ', which...'. Contoh: 'IMU drifts. Camera helps.' -> 'Although an IMU drifts over time, integrating camera features corrects the error.'"
                )
            )

            // 2. Sentence Rhythm & Variety
            add(
                WritingSubSkillDiagnosis(
                    code = "WR_SENTENCE_RHYTHM",
                    title = "Ritme & Variasi Panjang Kalimat",
                    status = when {
                        avgSentLen in 13.0..24.0 && runOnCount == 0 && (sentenceCount < 3 || sentStd >= 3.0) -> "KUAT"
                        runOnCount > 0 || avgSentLen < 9.5 || avgSentLen > 30.0 -> "KURANG"
                        else -> "CUKUP"
                    },
                    metricLabel = "Rata ${avgSentLen.roundToInt()} kata/kalimat",
                    diagnosis = when {
                        runOnCount > 0 -> "Ada $runOnCount kalimat terlalu panjang (>38 kata) yang berisiko membingungkan pembaca."
                        avgSentLen < 10.0 -> "Kalimat terlalu pendek & terpotong-potong ($shortChoppyCount kalimat <9 kata)."
                        sentenceCount >= 3 && sentStd < 2.5 -> "Panjang semua kalimat terlalu seragam sehingga ritme terasa monoton."
                        else -> "Ritme kalimat seimbang antara kalimat topik ringkas dan kalimat penjelasan."
                    },
                    howToFix = "Pola ideal: mulai paragraf dengan kalimat klaim 10-14 kata, lalu ikuti kalimat mekanisme 18-24 kata."
                )
            )

            // 3. Cohesion & Missing Connector Axes
            val missingAxes = buildList {
                if (usedContrast.isEmpty()) add("Kontras (However / Although / Whereas)")
                if (usedCause.isEmpty()) add("Sebab-Akibat (Therefore / Consequently)")
                if (usedExample.isEmpty()) add("Bukti/Contoh (For instance / Specifically)")
            }
            add(
                WritingSubSkillDiagnosis(
                    code = if (usedContrast.isEmpty()) "WR_NO_CONTRAST_LINK" else "WR_COHESION",
                    title = "Kohesi & Konektor Logika",
                    status = when {
                        categoriesCovered >= 3 -> "KUAT"
                        categoriesCovered == 2 -> "CUKUP"
                        else -> "KURANG"
                    },
                    metricLabel = "$categoriesCovered/4 jenis konektor",
                    diagnosis = if (missingAxes.isNotEmpty()) {
                        "Belum memakai konektor: ${missingAxes.joinToString(", ")}."
                    } else {
                        "Alur antar-kalimat terhubung jelas (${allConnectors.take(4).joinToString()})."
                    },
                    howToFix = "Sisipkan minimal 1 kontras ('However, ...') dan 1 konsekuensi ('Consequently, ...') agar argumen terasa 2 sisi."
                )
            )

            // 4. Lexical Diversity & Repetition
            add(
                WritingSubSkillDiagnosis(
                    code = "WR_WORD_REPETITION",
                    title = "Variasi Kosakata & Pengulangan",
                    status = when {
                        repeatedWords.isEmpty() && awlHits.size >= 4 -> "KUAT"
                        repeatedWords.isNotEmpty() || awlHits.size < 2 -> "KURANG"
                        else -> "CUKUP"
                    },
                    metricLabel = "${awlHits.size} istilah akademik · TTR ${(ttr * 100).roundToInt()}%",
                    diagnosis = when {
                        repeatedWords.isNotEmpty() -> "Kata diulang terlalu sering: ${repeatedWords.joinToString(", ")}. Mengurangi skor Lexical Resource."
                        awlHits.size < 3 -> "Kosakata akademik/STEM masih minim (${awlHits.size} kata)."
                        else -> "Kosakata presisi tinggi (${awlHits.take(4).joinToString()}) tanpa pengulangan mengganggu."
                    },
                    howToFix = if (repeatedWords.isNotEmpty()) {
                        "Parafrasa kata yang berulang (${repeatedWords.first()}) memakai sinonim akademik atau rujukan ('this approach', 'such systems', 'the former')."
                    } else {
                        "Tambahkan istilah presisi akademik (mis. 'mitigate', 'substantial', 'demonstrate', 'architecture') agar skor Lexical Resource naik ke Band 7."
                    }
                )
            )

            // 5. Academic Register & Formality
            add(
                WritingSubSkillDiagnosis(
                    code = "WR_INFORMAL_REGISTER",
                    title = "Register Akademik & Formalitas",
                    status = if (informalHits.isEmpty()) "KUAT" else "KURANG",
                    metricLabel = if (informalHits.isEmpty()) "Formal penuh" else "${informalHits.size} frasa informal",
                    diagnosis = if (informalHits.isNotEmpty()) {
                        "Terdeteksi gaya percakapan non-akademik: ${informalHits.joinToString { "'${it.first}'" }}."
                    } else {
                        "Nada tulisan formal, bersih dari kontraksi dan slang."
                    },
                    howToFix = if (informalHits.isNotEmpty()) informalHits.first().second
                    else "Pertahankan gaya bebas kontraksi ('do not', 'cannot') dan istilah teknis presisi."
                )
            )

            // 6. Paragraph & Thesis Architecture
            val minStructWords = if (isSingleParaPrompt) 40 else (effectiveTarget * 0.65).toInt()
            add(
                WritingSubSkillDiagnosis(
                    code = "WR_PARAGRAPH_STRUCTURE",
                    title = "Arsitektur Paragraf & Thesis",
                    status = when {
                        wordCount >= minStructWords && paragraphCount >= minParas && hasThesisOrSummary -> "KUAT"
                        paragraphCount >= minParas && hasThesisOrSummary -> "CUKUP"
                        else -> "KURANG"
                    },
                    metricLabel = "$paragraphCount paragraf · $wordCount/$effectiveTarget kata",
                    diagnosis = when {
                        wordCount < effectiveTarget -> "Panjang tulisan baru $wordCount kata (target $effectiveTarget kata) dan $paragraphCount paragraf."
                        paragraphCount < minParas -> "Semua ide masih menumpuk di $paragraphCount paragraf (target minimal $minParas paragraf)."
                        !hasThesisOrSummary -> "Belum tampak kalimat posisi/overview atau penutup tegas ('Overall', 'I argue', 'Therefore')."
                        else -> "Pembagian paragraf dan penanda argumen utama terstruktur rapi."
                    },
                    howToFix = "Pisahkan 1 ide utama per paragraf dengan baris kosong, dan akhiri dengan 1 kalimat sintesis ('To conclude, ...')."
                )
            )

            // 7. Evidence & Academic Hedging (IELTS Task 1 is factual data reporting, so do not penalize missing speculative hedging!)
            val isFactualDataReport = prompt.track == "IELTS_TASK1"
            add(
                WritingSubSkillDiagnosis(
                    code = "WR_NO_HEDGING",
                    title = if (isFactualDataReport) "Presisi Data & Angka Pembanding" else "Bukti Konkret & Hedging Akademik",
                    status = when {
                        isFactualDataReport -> if (hasNumericOrConcreteExample && overclaimHits.isEmpty()) "KUAT" else "KURANG"
                        hasNumericOrConcreteExample && hedgingHits.isNotEmpty() && overclaimHits.isEmpty() -> "KUAT"
                        overclaimHits.isNotEmpty() || (!hasNumericOrConcreteExample && hedgingHits.isEmpty()) -> "KURANG"
                        else -> "CUKUP"
                    },
                    metricLabel = if (isFactualDataReport) {
                        if (hasNumericOrConcreteExample) "Data angka tercantum" else "Tanpa angka data"
                    } else {
                        "${hedgingHits.size} hedging · ${if (hasNumericOrConcreteExample) "ada bukti" else "tanpa contoh"}"
                    },
                    diagnosis = when {
                        overclaimHits.isNotEmpty() -> "Ada klaim mutlak berlebihan (${overclaimHits.joinToString()}) yang dihindari dalam tulisan ilmiah/IELTS."
                        isFactualDataReport && !hasNumericOrConcreteExample -> "Laporan Task 1 belum mencantumkan angka pembanding spesifik dari data soal."
                        isFactualDataReport -> "Laporan data sudah mencantumkan metrik angka yang objektif."
                        hedgingHits.isEmpty() -> "Belum memakai bahasa kehati-hatian akademik (hedging) seperti 'suggests', 'likely', atau 'tends to'."
                        !hasNumericOrConcreteExample -> "Argumen masih abstrak tanpa contoh konkret atau angka pembanding."
                        else -> "Tulisan objektif dengan dukungan bukti dan hedging ilmiah yang tepat."
                    },
                    howToFix = when {
                        overclaimHits.isNotEmpty() -> "Ganti klaim absolut ('${overclaimHits.first()}') dengan hedging akademik ('tends to', 'generally', 'suggests that') + dukung dengan 1 data/contoh."
                        isFactualDataReport -> "Sebutkan angka awal, angka akhir, dan selisih perbandingannya secara eksplisit (mis. 'rose from 0.2m to 8.4m')."
                        else -> "Tambahkan 1 hedging akademik ('may', 'likely', 'suggests') dan 1 contoh atau angka pembanding yang spesifik."
                    }
                )
            )

            // 8. Grammar & Mechanics (Article, SVA, Modals, Capitalization, Punctuation)
            val mechOk = uncapitalizedStarts == 0 && grammarErrors.isEmpty() && trimmed.last() in setOf('.', '!', '?')
            add(
                WritingSubSkillDiagnosis(
                    code = "WR_MECHANICS",
                    title = "Tata Bahasa & Mekanik Kalimat",
                    status = if (mechOk) "KUAT" else if (grammarErrors.size >= 2 || uncapitalizedStarts >= 2) "KURANG" else "CUKUP",
                    metricLabel = when {
                        grammarErrors.isNotEmpty() -> "${grammarErrors.size} koreksi grammar"
                        uncapitalizedStarts > 0 -> "$uncapitalizedStarts huruf awal kecil"
                        else -> "Rapi"
                    },
                    diagnosis = when {
                        grammarErrors.isNotEmpty() -> "Terdeteksi potensi salah grammar: ${grammarErrors.take(2).joinToString("; ")}."
                        uncapitalizedStarts > 0 -> "Ditemukan $uncapitalizedStarts kalimat diawali huruf kecil setelah titik."
                        trimmed.last() !in setOf('.', '!', '?') -> "Kalimat terakhir belum ditutup tanda titik."
                        else -> "Kapitalisasi, tanda baca, artikel a/an, dan kesesuaian subjek-verba sudah rapi."
                    },
                    howToFix = if (grammarErrors.isNotEmpty()) {
                        "Perbaiki langsung: ${grammarErrors.first()}. Cek ulang kesesuaian singular/plural dan artikel a/an."
                    } else {
                        "Selalu periksa ulang huruf kapital di awal kalimat dan akhiri setiap paragraf dengan tanda titik."
                    }
                )
            )
        }

        // Prioritize weak sub-skills to surface exact actionable coaching
        val weakSubSkills = subSkills.filter { it.status == "KURANG" }
        val primaryTag = weakSubSkills.firstOrNull()?.code ?: "WR_SOLID"
        val allWeakCodes = weakSubSkills.map { it.code }

        val strengths = subSkills
            .filter { it.status == "KUAT" }
            .map { "${it.title}: ${it.metricLabel}" }
            .take(3)

        val actions = if (weakSubSkills.isNotEmpty()) {
            weakSubSkills.take(4).map { "${it.title} (${it.metricLabel}): ${it.howToFix}" }
        } else {
            listOf("Ke-8 indikator penulisan akademik sudah solid (~Band $estimatedBand). Tantang dirimu menulis tanpa membuka kerangka dalam 20 menit.")
        }

        val passed = !isPromptCopyPaste && !isWordSalad && wordCount >= (effectiveTarget * 0.85).toInt() && overall >= 65
        val microIneffs = buildList {
            subSkills.filter { it.status == "CUKUP" }.forEach { s ->
                add("${s.title} (${s.metricLabel}): ${s.diagnosis}")
            }
            val longestSentText = rawSentences.maxByOrNull { s -> Regex("[a-zA-Z0-9']+").findAll(s).count() }
            val longestSent = sentLengths.maxOrNull() ?: 0
            if (longestSent >= 32 && longestSentText != null) {
                add("Kalimat terpanjang ($longestSent kata): \"${longestSentText.take(64)}...\" -> pecah menjadi 2 kalimat agar lebih jernih dan bebas run-on.")
            }
            if (complexRatio in 0.25..0.39) {
                add("Rasio complex sentences ${(complexRatio * 100).roundToInt()}% sudah lumayan, tapi untuk Band 7.0+ dorong ke >=40%.")
            }
            if (repeatedWords.isEmpty() && awlHits.size in 2..3) {
                add("Kosakata akademik baru ${awlHits.size} istilah; tambah 2-3 istilah presisi ('mitigate', 'empirical', 'consequently').")
            }
        }.distinct().take(4)

        val roadmap = buildList {
            if (estimatedBand < 6.5) {
                val urgent = subSkills.filter { it.status == "KURANG" }.take(2).joinToString(" & ") { it.title }
                    .ifBlank { "panjang kata >=$effectiveTarget & 0 kontraksi informal" }
                add("Untuk naik ke Band 6.5: bereskan $urgent dan pisahkan paragraf dengan struktur jelas.")
            } else {
                add("Target minimal Band 6.5 sudah aman (~Band $estimatedBand).")
            }
            if (estimatedBand < 7.5) {
                val polish = subSkills.filter { it.status != "KUAT" }.take(2).joinToString(" & ") { it.title }
                    .ifBlank { "complex sentences >=40%, 3/4 jenis konektor, dan hedging akademik" }
                add("Untuk tembus Band 7.0-7.5 (IELTS / Paper Riset): optimalkan $polish tanpa pengulangan kata.")
            } else {
                add("Kualitas tulisan setara Band 7.5+! Latih menulis di bawah tekanan waktu 20-35 menit tanpa phrasebank.")
            }
        }

        val sentenceAudits = dissectSentences(rawSentences, prompt)
        val promptChecklist = buildPromptChecklist(
            prompt = prompt,
            trimmed = trimmed,
            paragraphs = paragraphs,
            rawSentences = rawSentences,
            hasNumericOrConcreteExample = hasNumericOrConcreteExample,
            hasThesisOrSummary = hasThesisOrSummary,
            contrastHitsCount = usedContrast.size,
            awlHitsCount = awlHits.size
        )
        val weakWordReplacements = detectWeakAcademicLexis(lower)

        return AcademicWritingEvaluation(
            wordCount = wordCount,
            sentenceCount = sentenceCount,
            paragraphCount = paragraphCount,
            taskScore = taskScore,
            cohesionScore = cohesionScore,
            lexicalScore = lexicalScore,
            grammarScore = grammarScore,
            overallScore = overall,
            estimatedBand = estimatedBand,
            complexSentenceRatio = complexRatio,
            repeatedWords = repeatedWords,
            connectorsUsed = allConnectors,
            academicTermsUsed = awlHits.take(8),
            informalFlags = informalHits.map { it.first },
            subSkills = subSkills,
            primaryWeaknessTag = primaryTag,
            weakTagCodes = allWeakCodes,
            grammarErrorFlags = grammarErrors,
            strengths = strengths,
            revisionActions = actions,
            passedTarget = passed,
            microInefficiencies = microIneffs,
            targetBandRoadmap = roadmap,
            sentenceAudits = sentenceAudits,
            promptChecklist = promptChecklist,
            weakWordReplacements = weakWordReplacements
        )
    }

    private val indonesianTransferTraps = listOf(
        Regex("\\b(informations|equipments|researches|evidences|advices|softwares|hardwares|knowledges)\\b") to
            "Kata benda uncountable tidak memakai '-s' (pakai bentuk tunggal: information/equipment/research/evidence/software).",
        Regex("\\bdiscuss\\s+about\\b") to "'discuss about' -> langsung 'discuss [topic]' (tanpa 'about').",
        Regex("\\bexplain\\s+about\\b") to "'explain about' -> langsung 'explain [concept]' (tanpa 'about').",
        Regex("\\bconsist\\s+from\\b") to "'consist from' -> gunakan 'consist of'.",
        Regex("\\bdepend\\s+to\\b") to "'depend to' -> gunakan 'depend on'.",
        Regex("\\bin\\s+the\\s+other\\s+hand\\b") to "'in the other hand' -> gunakan 'on the other hand'.",
        Regex("\\baccording\\s+to\\s+my\\s+opinion\\b") to "'according to my opinion' -> gunakan 'in my opinion' atau 'I argue that'.",
        Regex("\\bmore\\s+(better|easier|faster|higher|lower|stronger|weaker)\\b") to "Komparatif ganda ('more better/easier') -> cukup 'better/easier' atau 'significantly better'.",
        Regex("\\bwill\\s+can\\b") to "'will can' tidak gramatikal -> gunakan 'will be able to'."
    )

    private val weakAcademicUpgrades = listOf(
        "very good" to "very good -> effective / robust / substantial",
        "very bad" to "very bad -> detrimental / severe / inadequate",
        "very big" to "very big -> substantial / considerable / major",
        "very important" to "very important -> crucial / essential / pivotal",
        "a lot of" to "a lot of -> numerous / a substantial number of",
        "many things" to "many things -> multiple factors / diverse components",
        "get" to "get -> obtain / achieve / acquire",
        "make" to "make -> generate / produce / establish",
        "stuff" to "stuff -> components / elements / materials"
    )

    private fun detectWeakAcademicLexis(lower: String): List<String> {
        return weakAcademicUpgrades.mapNotNull { (weak, upgrade) ->
            if (containsPhrase(lower, weak)) upgrade else null
        }.take(6)
    }

    private val unifiedStrongSubordinators = setOf(
        "although", "whereas", "while", "because", "unless", "whenever",
        "even though", "provided that", "so that", "which", "whose", "whereby", "since"
    )

    private fun isUnifiedComplexSentence(sent: String): Boolean {
        val sLow = sent.lowercase().trim()
        val toks = Regex("[a-zA-Z']+").findAll(sLow).map { it.value }.toList()
        if (toks.size < 9) return false
        val startsWithSub = unifiedStrongSubordinators.any { sLow.startsWith("$it ") }
        val hasSecondClause = sent.contains(",") || toks.size >= 13
        val hasStrongSub = unifiedStrongSubordinators.any { containsPhrase(sLow, it) } && (!startsWithSub || hasSecondClause)
        val hasIfClause = containsPhrase(sLow, "if") && (sent.contains(",") || containsPhrase(sLow, "then") || toks.size >= 11)
        return hasStrongSub || hasIfClause
    }

    private fun dissectSentences(
        rawSentences: List<String>,
        prompt: WritingPrompt
    ): List<SentenceForensicAudit> {
        val coordRegex = Regex(",\\s*(?:and|but|so|yet|or)\\b")
        return rawSentences.mapIndexed { idx, sent ->
            val sl = sent.lowercase().trim()
            val words = Regex("[a-zA-Z0-9']+").findAll(sl).map { it.value }.toList()
            val wc = words.size
            val hasSub = isUnifiedComplexSentence(sent)
            val hasCoord = coordRegex.containsMatchIn(sl)
            val hasSemi = sent.contains(";")
            val startsSub = sl.startsWith("because ") || sl.startsWith("although ") || sl.startsWith("whereas ") || sl.startsWith("while ")
            val isFrag = wc < 5 || (startsSub && !sent.contains(",") && wc < 13)
            val isRunOn = wc >= 32 && !hasSub && !hasSemi
            val clauseType = when {
                isFrag -> "FRAGMENT"
                isRunOn -> "RUN_ON"
                hasSub && (hasCoord || hasSemi) -> "COMPOUND_COMPLEX"
                hasSub -> "COMPLEX"
                hasCoord || hasSemi -> "COMPOUND"
                else -> "SIMPLE"
            }
            val role = when {
                idx == 0 || thesisConclusionMarkers.any { containsPhrase(sl, it) } ->
                    if (idx == rawSentences.lastIndex && rawSentences.size >= 3) "CONCLUSION" else "THESIS_OVERVIEW"
                Regex("\\d").containsMatchIn(sent) || exampleLinks.any { containsPhrase(sl, it) } -> "EVIDENCE_DATA"
                contrastLinks.any { containsPhrase(sl, it) } -> "CONCESSION"
                causeLinks.any { containsPhrase(sl, it) } -> "CAUSE_EFFECT"
                idx == rawSentences.lastIndex && rawSentences.size >= 3 -> "CONCLUSION"
                else -> "SUPPORTING"
            }

            val issues = mutableListOf<String>()
            val firstAlpha = sent.firstOrNull { it.isLetter() }
            if (firstAlpha != null && firstAlpha.isLowerCase()) {
                issues.add("Diawali huruf kecil ('${sent.take(18)}...').")
            }
            issues.addAll(detectGrammarIssues(listOf(sent), sl))
            indonesianTransferTraps.forEach { (rgx, msg) ->
                if (rgx.containsMatchIn(sl)) issues.add(msg)
            }
            informalPatterns.forEach { (pat, tip) ->
                if (containsPhrase(sl, pat)) issues.add(tip)
            }
            absoluteOverclaims.firstOrNull { containsPhrase(sl, it) }?.let { claim ->
                issues.add("Klaim absolut '$claim' -> lembutkan dengan hedging ('generally', 'tends to', 'likely').")
            }
            if (isFrag) issues.add("Fragmen kalimat ($wc kata) belum lengkap; sambungkan dengan klausa utama.")
            if (isRunOn) issues.add("Terlalu panjang & datar ($wc kata) tanpa subordinasi/titik koma -> rawan run-on.")
            val weakHit = weakAcademicUpgrades.firstOrNull { (w, _) -> containsPhrase(sl, w) }
            if (weakHit != null) issues.add("Diksi lemah: ${weakHit.second}.")

            val distinctIssues = issues.distinct().take(4)
            val qualityTag = when {
                distinctIssues.size >= 2 || isFrag || isRunOn -> "PERBAIKI"
                distinctIssues.isNotEmpty() || (clauseType == "SIMPLE" && wc < 11) -> "POLES"
                else -> "KUAT"
            }
            val upgradeHint = when {
                distinctIssues.isNotEmpty() -> distinctIssues.first()
                clauseType == "SIMPLE" && wc < 11 ->
                    "Kalimat tunggal pendek ($wc kata). Gabungkan dengan sebab/kontras ('..., which enables...' atau 'Although..., ...') untuk Band 7.0+."
                clauseType == "SIMPLE" ->
                    "Tata bahasa bersih; pertimbangkan variasi klausa kompleks pada kalimat sekitar agar ritme akademik naik."
                else -> "Struktur $clauseType ($role) solid dan tepat sasaran untuk ${prompt.track}."
            }
            SentenceForensicAudit(
                index = idx + 1,
                text = sent,
                wordCount = wc,
                clauseType = clauseType,
                role = role,
                qualityTag = qualityTag,
                issues = distinctIssues,
                upgradeHint = upgradeHint
            )
        }
    }

    private fun buildPromptChecklist(
        prompt: WritingPrompt,
        trimmed: String,
        paragraphs: List<String>,
        rawSentences: List<String>,
        hasNumericOrConcreteExample: Boolean,
        hasThesisOrSummary: Boolean,
        contrastHitsCount: Int,
        awlHitsCount: Int
    ): List<PromptChecklistItem> {
        val lower = trimmed.lowercase()
        return when (prompt.track) {
            "IELTS_TASK1" -> listOf(
                PromptChecklistItem(
                    label = "Overview Utama (Wajib Band 7+)",
                    passed = containsPhrase(lower, "overall") || containsPhrase(lower, "in summary") || containsPhrase(lower, "generally"),
                    detail = "Ringkas tren paling mencolok tanpa detail angka terlebih dulu."
                ),
                PromptChecklistItem(
                    label = "Angka Pembanding Spesifik",
                    passed = hasNumericOrConcreteExample,
                    detail = "Cantumkan nilai awal, puncak/akhir, dan selisih dari data."
                ),
                PromptChecklistItem(
                    label = "Bahasa Kontras / Tren Data",
                    passed = contrastHitsCount >= 1 || Regex("\\b(rose|increased|declined|dropped|remained|stable|compared|whereas|contrast)\\b").containsMatchIn(lower),
                    detail = "Gunakan verba tren presisi ('rose sharply', 'remained stable', 'in stark contrast')."
                ),
                PromptChecklistItem(
                    label = "Objektif Tanpa Opini Pribadi",
                    passed = !containsPhrase(lower, "i think") && !containsPhrase(lower, "i believe") && !containsPhrase(lower, "in my opinion"),
                    detail = "Task 1 melaporkan data secara faktual tanpa 'I think/believe'."
                )
            )
            "IELTS_TASK2" -> listOf(
                PromptChecklistItem(
                    label = "Posisi / Thesis Jelas",
                    passed = hasThesisOrSummary,
                    detail = "Nyatakan posisi argumenmu secara eksplisit di pembuka/penutup."
                ),
                PromptChecklistItem(
                    label = "Minimal 3 Paragraf Terpisah",
                    passed = paragraphs.size >= 3,
                    detail = "Intro -> Body 1 -> Body 2 -> Conclusion agar koheren."
                ),
                PromptChecklistItem(
                    label = "Bukti Konkret / Contoh",
                    passed = hasNumericOrConcreteExample,
                    detail = "Dukung klaim dengan contoh nyata atau metrik kuantitatif."
                ),
                PromptChecklistItem(
                    label = "Kontras / Counter-Argument",
                    passed = contrastHitsCount >= 1,
                    detail = "Akui sudut pandang lawan ('Although...', 'However...') sebelum membantah."
                )
            )
            else -> listOf(
                PromptChecklistItem(
                    label = "Masalah Teknis & Tujuan Jelas",
                    passed = hasThesisOrSummary && rawSentences.size >= 3,
                    detail = "Buka langsung dengan problem rekayasa/riset nyata, bukan klise umum."
                ),
                PromptChecklistItem(
                    label = "Bukti Kuantitatif / Proyek Nyata",
                    passed = hasNumericOrConcreteExample,
                    detail = "Sebutkan metrik, metode (Kalman/PID/C++), atau hasil uji spesifik."
                ),
                PromptChecklistItem(
                    label = "Register Akademik & Istilah STEM",
                    passed = awlHitsCount >= 4,
                    detail = "Gunakan kosakata riset presisi (target >=4 istilah AWL/STEM)."
                ),
                PromptChecklistItem(
                    label = "Koneksi ke Kurikulum / Lab Tujuan",
                    passed = Regex("\\b(curriculum|laboratory|lab|research|postech|unist|debrecen|undergraduate|coursework|topik|graduate)\\b").containsMatchIn(lower),
                    detail = "Tautkan latar belakangmu langsung ke target kampus/lab/rencana pasca-lulus."
                )
            )
        }
    }

    fun splitSentencesForExternal(text: String): List<String> = splitSentencesSafely(text)

    private fun splitSentencesSafely(text: String): List<String> {
        // Protect multi-dot numbers (1.2.3), decimals (0.2m, 8.4), and common academic/date abbreviations
        val abbrevProtected = text
            .replace(Regex("(?i)\\b(e\\.g|i\\.e|vs|etc|fig|eq|sec|dr|prof|mr|mrs|ms|no|approx|et al|ph\\.d|b\\.sc|m\\.sc|u\\.s|st|inc|jan|feb|mar|apr|aug|sep|oct|nov|dec)\\."), "$1<DOT>")
            .replace(Regex("(\\d)\\.(\\d)"), "$1<DOT>$2")
            .replace(Regex("(\\d)\\.(\\d)"), "$1<DOT>$2")
        return abbrevProtected
            .split(Regex("[.!?]+[\"'\\)\\]]*(?:\\s+|$)"))
            .map { it.replace("<DOT>", ".").trim() }
            .filter { it.isNotBlank() }
    }

    private fun detectGrammarIssues(sentences: List<String>, lower: String): List<String> {
        val issues = mutableListOf<String>()
        // Article a/an mismatch (check ALL occurrences, not just first match!)
        val yooSoundWords = setOf("usb", "uart", "url", "unix", "uav", "ukulele")
        for (m in Regex("\\ba\\s+([aeiou][a-z]{2,})\\b").findAll(lower)) {
            val w = m.groupValues[1]
            if (!w.startsWith("uni") && !w.startsWith("use") && !w.startsWith("util") &&
                !w.startsWith("ubiq") && !w.startsWith("eu") && !w.startsWith("one") &&
                !w.startsWith("once") && !w.startsWith("unan") && w !in yooSoundWords
            ) {
                issues.add("'a $w' -> gunakan 'an $w'")
                break
            }
        }
        val vowelSoundAcronyms = setOf(
            "rgb", "led", "llm", "nlp", "fpga", "mcu", "mpu", "ssd", "slm", "snr", "sql",
            "rpm", "rtos", "xml", "html", "http", "lqr", "lcd", "svm", "fsm", "fft", "fsk",
            "spi", "sram", "msp", "msc", "npu", "mems", "mri", "xray", "x-ray"
        )
        for (m in Regex("\\ban\\s+([bcdfghjklmnpqrstvwxyz][a-z]{2,})\\b").findAll(lower)) {
            val w = m.groupValues[1]
            if (!w.startsWith("hour") && !w.startsWith("honest") && !w.startsWith("honor") &&
                !w.startsWith("heir") && w !in vowelSoundAcronyms
            ) {
                issues.add("'an $w' -> gunakan 'a $w'")
                break
            }
        }
        // Clause-level double conjunction error common for Indonesian learners ("Although ..., but ...", "Because ..., so ...")
        // Avoid false positives on "not only ... but" or "because it is so small"
        val doubleConj = sentences.firstOrNull { s ->
            val sl = s.lowercase()
            (Regex("\\balthough\\b[^.;!?]*,\\s*but\\b").containsMatchIn(sl) ||
                Regex("\\bbecause\\b[^.;!?]*,\\s*so\\b(?!\\s+(?:small|large|high|low|fast|slow|much|many|few|far|that))").containsMatchIn(sl))
        }
        if (doubleConj != null) {
            issues.add("Konjungsi ganda pada '${doubleConj.take(48)}...' -> pakai 'Although' ATAU 'but' (jangan keduanya), 'Because' ATAU 'so'.")
        }
        // Repeated sentence starters (3+ sentences starting with the exact same word)
        val starterFreq = sentences.mapNotNull { s ->
            Regex("[a-zA-Z]+").find(s.lowercase())?.value
        }.groupingBy { it }.eachCount()
        val overusedStarter = starterFreq.entries.firstOrNull { it.value >= 3 && sentences.size >= 4 }
        if (overusedStarter != null) {
            issues.add("${overusedStarter.value} kalimat diawali kata '${overusedStarter.key}' berulang; variasikan subjek atau buka dengan klausa transisi.")
        }
        // Basic subject-verb agreement mistakes (check ALL occurrences, skip gerund/prepositional phrases)
        for (pluralIs in Regex("\\b(robots|sensors|systems|students|governments|researchers|methods|results|data points)\\s+is\\b").findAll(lower)) {
            val prefix = lower.substring(0, pluralIs.range.first).trimEnd()
            val precededByGerundOrPrep = Regex("\\b(?:[a-z]+ing|of|for|with|from|between|through|among)(?:\\s+(?:multiple|several|the|these|those|many|various|two|three|both|all|low-cost|autonomous|noisy|modern|different|cameras|and)){0,5}$")
                .containsMatchIn(prefix)
            if (!precededByGerundOrPrep) {
                issues.add("'${pluralIs.value}' -> subjek jamak memakai 'are'")
                break
            }
        }
        for (singularAre in Regex("\\b(it|this system|this method|this approach|the robot|the sensor)\\s+are\\b").findAll(lower)) {
            val prefix = lower.substring(0, singularAre.range.first).trimEnd()
            if (!prefix.endsWith(" and")) {
                issues.add("'${singularAre.value}' -> subjek tunggal memakai 'is'")
                break
            }
        }
        // Modal verb followed by past/gerund form
        val badModal = Regex("\\b(can|could|may|might|must|should|will|would)\\s+(worked|helped|reduced|increased|improved|growing|using|making)\\b").find(lower)
        if (badModal != null) {
            issues.add("'${badModal.value}' -> setelah modal verb gunakan bentuk dasar (infinitive tanpa -ed/-ing)")
        }
        // Subordinator fragment without main clause
        val frag = sentences.firstOrNull { s ->
            val sl = s.lowercase().trim()
            val startsSub = sl.startsWith("because ") || sl.startsWith("although ") || sl.startsWith("whereas ")
            val wc = Regex("[a-zA-Z']+").findAll(sl).count()
            startsSub && !s.contains(",") && wc < 13
        }
        if (frag != null) {
            issues.add("Fragmen klausa ('${frag.take(36)}...') belum punya klausa utama setelah koma")
        }
        // Indonesian-to-English academic transfer errors (uncountable plurals, preposition calques, double comparatives)
        indonesianTransferTraps.forEach { (rgx, msg) ->
            if (rgx.containsMatchIn(lower)) {
                issues.add(msg)
            }
        }
        return issues.distinct().take(6)
    }

    private fun containsPhrase(lowerText: String, phrase: String): Boolean {
        return Regex("\\b${Regex.escape(phrase)}\\b").containsMatchIn(lowerText)
    }
}
