package com.lockin.app.domain

import com.lockin.app.data.local.MasteryNodeEntity
import com.lockin.app.data.local.MockExamSessionEntity
import com.lockin.app.data.local.OralDrillRecordingEntity
import com.lockin.app.data.local.PracticeAttemptEntity
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Progressive 4-tier mastery ladder earned sequentially per topic/skill.
 * Learners must pass Level L before unlocking Level L+1 (no skipping to Tricky/Master).
 */
enum class MasteryLevel(
    val level: Int,
    val code: String,
    val shortLabel: String,
    val fullLabel: String
) {
    LV1_FOUNDATION(1, "FOUNDATION", "Lv 1", "Lv 1 · Fondasi"),
    LV2_STANDARD(2, "STANDARD", "Lv 2", "Lv 2 · Terapan"),
    LV3_TRICKY(3, "TRICKY", "Lv 3", "Lv 3 · Tricky"),
    LV4_MASTER(4, "OLYMPIC_SPEED", "Lv 4", "Lv 4 · Master");

    companion object {
        fun fromLevel(level: Int): MasteryLevel =
            entries.firstOrNull { it.level == level.coerceIn(1, 4) } ?: LV1_FOUNDATION

        fun fromDifficultyCode(code: String): MasteryLevel = when (code.trim().uppercase()) {
            "ZERO_START", "FOUNDATION", "LV1", "LV1_FOUNDATION" -> LV1_FOUNDATION
            "STANDARD", "LV2", "LV2_STANDARD" -> LV2_STANDARD
            "TRICKY", "LV3", "LV3_TRICKY" -> LV3_TRICKY
            "OLYMPIC_SPEED", "MASTER", "LV4", "LV4_MASTER" -> LV4_MASTER
            else -> LV1_FOUNDATION
        }
    }
}

data class ProgressionGateCheck(
    val label: String,
    val passed: Boolean,
    val detail: String
)

data class SkillMasteryState(
    val nodeId: String,
    val title: String,
    val pillar: String,
    val bktMasteryPercent: Int,
    val retrievabilityPercent: Int,
    val effectiveMasteryPercent: Int,
    val attemptsCount: Int,
    val needsSpacedReview: Boolean,
    val prerequisitesMet: Boolean,
    val missingPrerequisiteTitle: String?,
    val status: String, // "BELUM DIUKUR", "PERLU PONDASI", "PERLU REVIEW", "SIAP PUSH", "KUAT", "TERKUNCI"
    val guidanceReason: String,
    val unlockedLevel: Int = 1,
    val recommendedLevel: Int = 1,
    val levelProgressCorrect: Int = 0,
    val levelTargetCorrect: Int = 3,
    val remedialModeActive: Boolean = false,
    val blockClearedForNext: Boolean = false,
    val nextLevelRequirementText: String = "",
    val missingPrerequisiteId: String? = null,
    val needsConceptIntro: Boolean = false,
    val confidenceGapDetected: Boolean = false,
    val hasHiddenMisconception: Boolean = false,
    val hasRealPractice: Boolean = false,
    val gateChecks: List<ProgressionGateCheck> = emptyList(),
    val isScholarshipQualified: Boolean = false,
    val qualificationLabel: String = "BELUM TERUKUR",
    val readyForPromotionExam: Boolean = false,
    val pendingExamTargetLevel: Int? = null,
    val pendingExamBlueprintId: String? = null,
    val pendingExamPassPercent: Int = 80,
    val passedPromotionExamsCount: Int = 0
)

data class AdaptiveLearningPlan(
    val skillStates: List<SkillMasteryState>,
    val topFocusNode: SkillMasteryState?,
    val reviewDueNodes: List<SkillMasteryState>,
    val pillarScores: Map<String, Int>, // MATH, PHYSICS, SPEAKING, WRITING
    val overallReadinessPercent: Int,
    val headlineGuidance: String,
    val frontierMasteryPercent: Int = 0
)

private data class PracticeTraceResult(
    val pL: Double,
    val retrievability: Double,
    val due: Boolean,
    val bktAfterRealAttempt: List<Int>
)

private data class OralTraceResult(
    val pL: Double,
    val retrievability: Double,
    val due: Boolean,
    val bktAfterRealRec: List<Int>
)

private data class LevelTraceSummary(
    val unlockedLevel: Int,
    val recommendedLevel: Int,
    val progressAtCurrent: Int,
    val targetForNext: Int,
    val remedialActive: Boolean,
    val blockCleared: Boolean,
    val requirementText: String,
    val readyForPromotionExam: Boolean = false,
    val pendingExamTargetLevel: Int? = null,
    val passedPromotionExamsCount: Int = 0
)

/**
 * On-device adaptive cognitive model combining:
 * 1. Bayesian Knowledge Tracing (BKT) for per-skill mastery probability P(L_n)
 * 2. FSRS / Ebbinghaus Exponential Retrievability R(dt) for spaced-repetition scheduling
 * 3. Strict Sequential Block Gating (Blok 1 -> Blok 8) + 4-Level Progressive Difficulty Ladder
 *    (Lv 1 Fondasi -> Lv 2 Terapan -> Lv 3 Tricky -> Lv 4 Master) with auto-remedial scaffolding.
 *
 * Designed specifically for 1-learner cold-start accuracy from attempt #1, with zero cloud dependency.
 */
object AdaptiveLearningEngine {

    /**
     * Strict sequential prerequisite curriculum graph.
     * Ordered with immediate predecessor first so the UI always points the learner to the exact block to clear next.
     */
    private val PREREQUISITES: Map<String, List<String>> = mapOf(
        "math_b1_algebra" to emptyList(),
        "math_b2_functions" to listOf("math_b1_algebra"),
        "math_b3_trig" to listOf("math_b2_functions", "math_b1_algebra"),
        "math_b4_calculus" to listOf("math_b3_trig", "math_b2_functions", "math_b1_algebra"),
        "math_b5_sequences" to listOf("math_b4_calculus", "math_b1_algebra"),
        "math_b6_combinatorics" to listOf("math_b5_sequences", "math_b1_algebra"),
        "math_b7_matrices_vectors" to listOf("math_b6_combinatorics", "math_b1_algebra"),
        "math_b8_logic" to listOf("math_b7_matrices_vectors", "math_b1_algebra"),
        "phys_mext_core" to listOf("math_b1_algebra"),
        "eng_oral_math" to emptyList(),
        "eng_interview_academic" to emptyList(),
        "eng_academic_writing" to emptyList(),
        // Frontier Research & Principal Engineering Roadmap (4 parallel Tier entry points, sequential depth inside each Tier)
        "mastery_linalg_ode" to emptyList(),
        "mastery_multivar_vector_calc" to listOf("mastery_linalg_ode"),
        "mastery_prob_stochastic" to listOf("mastery_multivar_vector_calc"),
        "mastery_convex_opt" to listOf("mastery_prob_stochastic"),
        "mastery_classical_lagrangian" to emptyList(),
        "mastery_em_optics_asml" to listOf("mastery_classical_lagrangian"),
        "mastery_dsp_signals" to listOf("mastery_em_optics_asml"),
        "mastery_embedded_cpp" to emptyList(),
        "mastery_control_kalman" to listOf("mastery_embedded_cpp"),
        "mastery_cuda_parallel" to listOf("mastery_control_kalman"),
        "mastery_cv_opencv" to emptyList(),
        "mastery_ros2_autonomy" to listOf("mastery_cv_opencv"),
        "mastery_deep_learning_3d" to listOf("mastery_ros2_autonomy"),
        "mastery_rl_sim2real" to listOf("mastery_deep_learning_3d"),
        "mastery_sensor_fusion_edge" to listOf("mastery_rl_sim2real"),
        "mastery_research_paper_craft" to emptyList()
    )

    fun canPracticeNode(plan: AdaptiveLearningPlan, nodeId: String): Boolean {
        val state = plan.skillStates.firstOrNull { it.nodeId == nodeId } ?: return true
        return state.prerequisitesMet
    }

    fun isLevelUnlocked(plan: AdaptiveLearningPlan, nodeId: String, requestedLevel: Int): Boolean {
        val state = plan.skillStates.firstOrNull { it.nodeId == nodeId } ?: return requestedLevel <= 1
        return state.prerequisitesMet && requestedLevel.coerceIn(1, 4) <= state.unlockedLevel
    }

    fun computePlan(
        nowEpoch: Long,
        masteryNodes: List<MasteryNodeEntity>,
        practiceAttempts: List<PracticeAttemptEntity>,
        oralRecordings: List<OralDrillRecordingEntity>,
        mextEnabled: Boolean = false,
        mockExamSessions: List<MockExamSessionEntity>? = null
    ): AdaptiveLearningPlan {
        val examNodes = masteryNodes
            .filter {
                (it.trackType == "SCHOLARSHIP" && (mextEnabled || it.pillar != "JAPANESE")) ||
                    it.trackType == "EVERGREEN_MASTERY"
            }
            .sortedBy { it.orderIndex }
        val scholarshipNodeIds = examNodes.filter { it.trackType == "SCHOLARSHIP" }.map { it.id }.toSet()
        val frontierNodeIds = examNodes.filter { it.trackType == "EVERGREEN_MASTERY" }.map { it.id }.toSet()

        if (examNodes.isEmpty()) {
            return AdaptiveLearningPlan(
                skillStates = emptyList(),
                topFocusNode = null,
                reviewDueNodes = emptyList(),
                pillarScores = mapOf("MATH" to 0, "PHYSICS" to 0, "SPEAKING" to 0, "WRITING" to 0),
                overallReadinessPercent = 0,
                headlineGuidance = "Selesaikan Tes Pemetaan Awal agar jalur belajar adaptif terbentuk."
            )
        }

        val nodeIdSet = examNodes.map { it.id }.toSet()
        val attemptsByNode = practiceAttempts.groupBy {
            if (it.nodeId == "eng_writing_academic") "eng_academic_writing" else it.nodeId
        }
        val oralMathRecs = oralRecordings.filter { it.promptType == "ORAL_MATH" }.sortedBy { it.createdAtEpoch }
        val interviewAndIeltsRecs = oralRecordings.filter { it.promptType != "ORAL_MATH" }.sortedBy { it.createdAtEpoch }

        // First pass: compute raw BKT + Retrievability + Earned Level Progression per node
        val rawBktMap = mutableMapOf<String, Double>()
        val rawRetMap = mutableMapOf<String, Double>()
        val rawCountMap = mutableMapOf<String, Int>()
        val realCountMap = mutableMapOf<String, Int>()
        val reviewDueMap = mutableMapOf<String, Boolean>()
        val levelSummaryMap = mutableMapOf<String, LevelTraceSummary>()

        for (node in examNodes) {
            when (node.id) {
                "eng_oral_math" -> {
                    val tr = traceOralNodeDetailed(nowEpoch, oralMathRecs)
                    rawBktMap[node.id] = tr.pL
                    rawRetMap[node.id] = tr.retrievability
                    rawCountMap[node.id] = oralMathRecs.size
                    realCountMap[node.id] = oralMathRecs.count { it.filePath.isNotBlank() || !it.id.startsWith("diag_") }
                    reviewDueMap[node.id] = tr.due
                    levelSummaryMap[node.id] = traceOralLevelProgress(
                        recsOldestFirst = oralMathRecs,
                        bktPct = (tr.pL * 100.0).roundToInt(),
                        isStageProven = node.stage == "PROVEN",
                        bktTimeline = tr.bktAfterRealRec
                    )
                }
                "eng_interview_academic" -> {
                    val tr = traceOralNodeDetailed(nowEpoch, interviewAndIeltsRecs)
                    rawBktMap[node.id] = tr.pL
                    rawRetMap[node.id] = tr.retrievability
                    rawCountMap[node.id] = interviewAndIeltsRecs.size
                    realCountMap[node.id] = interviewAndIeltsRecs.count { it.filePath.isNotBlank() || !it.id.startsWith("diag_") }
                    reviewDueMap[node.id] = tr.due
                    levelSummaryMap[node.id] = traceOralLevelProgress(
                        recsOldestFirst = interviewAndIeltsRecs,
                        bktPct = (tr.pL * 100.0).roundToInt(),
                        isStageProven = node.stage == "PROVEN",
                        bktTimeline = tr.bktAfterRealRec
                    )
                }
                "eng_academic_writing" -> {
                    val atts = attemptsByNode[node.id].orEmpty()
                        .filter { !PatternLearningEngine.isChunkOrStageAttempt(it) }
                        .sortedBy { it.createdAtEpoch }
                    val tr = tracePracticeNodeDetailed(nowEpoch, node, atts)
                    rawBktMap[node.id] = tr.pL
                    rawRetMap[node.id] = tr.retrievability
                    rawCountMap[node.id] = atts.size
                    realCountMap[node.id] = atts.count { it.difficulty != "DIAGNOSTIC" }
                    reviewDueMap[node.id] = tr.due
                    levelSummaryMap[node.id] = traceWritingLevelProgress(
                        attemptsOldestFirst = atts,
                        bktPct = (tr.pL * 100.0).roundToInt(),
                        isStageProven = node.stage == "PROVEN",
                        bktTimeline = tr.bktAfterRealAttempt
                    )
                }
                else -> {
                    val atts = attemptsByNode[node.id].orEmpty()
                        .filter { !PatternLearningEngine.isChunkOrStageAttempt(it) }
                        .sortedBy { it.createdAtEpoch }
                    val tr = tracePracticeNodeDetailed(nowEpoch, node, atts)
                    rawBktMap[node.id] = tr.pL
                    rawRetMap[node.id] = tr.retrievability
                    rawCountMap[node.id] = atts.size
                    realCountMap[node.id] = atts.count { it.difficulty != "DIAGNOSTIC" }
                    reviewDueMap[node.id] = tr.due
                    val passedPromoLevels = mockExamSessions?.let { sessions ->
                        (2..4).filter { tgt ->
                            val bpId = PromotionExamEngine.blueprintIdFor(node.id, tgt)
                            val minPass = PromotionExamEngine.passPercentForTargetLevel(tgt)
                            val maxDurSec = PromotionExamEngine.buildBlueprint(node.id, node.title, tgt).durationMinutes * 60 + 20
                            sessions.any {
                                it.blueprintId == bpId &&
                                    it.scorePercent >= minPass &&
                                    it.verdict != "BELUM_LULUS" &&
                                    (it.durationSeconds <= 0 || it.durationSeconds <= maxDurSec)
                            }
                        }.toSet()
                    }
                    levelSummaryMap[node.id] = traceStemLevelProgress(
                        attemptsOldestFirst = atts,
                        bktPct = (tr.pL * 100.0).roundToInt(),
                        isStageProven = node.stage == "PROVEN",
                        bktTimeline = tr.bktAfterRealAttempt,
                        passedPromoLevels = passedPromoLevels
                    )
                }
            }
        }

        val titleById = examNodes.associate { it.id to it.title.substringBefore(" (").trim() }

        // Second pass: evaluate strict sequential prerequisite gates & ZPD status
        val states = examNodes.map { node ->
            val pL = rawBktMap[node.id] ?: 0.20
            val ret = rawRetMap[node.id] ?: 1.0
            val count = rawCountMap[node.id] ?: 0
            val realCount = realCountMap[node.id] ?: 0
            val due = reviewDueMap[node.id] ?: false
            val lvl = levelSummaryMap[node.id] ?: LevelTraceSummary(1, 1, 0, 3, false, false, "")
            val effective = (pL * (0.45 + 0.55 * ret)).coerceIn(0.05, 0.99)

            val activePrereqs = PREREQUISITES[node.id].orEmpty().filter { it in nodeIdSet }
            val blockingPrereqId = activePrereqs.firstOrNull { pid ->
                val pSummary = levelSummaryMap[pid]
                if (node.id == "phys_mext_core") {
                    val clearedLv1 = (pSummary?.unlockedLevel ?: 1) >= 2
                    !clearedLv1
                } else {
                    !(pSummary?.blockCleared ?: false)
                }
            }
            val prereqsMet = blockingPrereqId == null
            val missingPrereqTitle = blockingPrereqId?.let { titleById[it] ?: it }

            // Never display misleading non-zero mastery percentages on an unattempted or locked block
            // OR on a node where the learner only answered "No Clue / Belum Pernah" during diagnostic placement.
            val nodeAtts = attemptsByNode[node.id].orEmpty()
                .filter { !PatternLearningEngine.isChunkOrStageAttempt(it) }
                .sortedBy { it.createdAtEpoch }
            val onlySkippedDiag = realCount == 0 && nodeAtts.isNotEmpty() && nodeAtts.all {
                it.difficulty == "DIAGNOSTIC" && !it.isCorrect &&
                    it.errorTag in setOf("BELUM_PERNAH", "BELUM_TAHU", "KOSONG")
            }
            val hideZeroPct = count == 0 || !prereqsMet || onlySkippedDiag
            val bktPct = if (hideZeroPct) 0 else (pL * 100.0).roundToInt().coerceIn(5, 99)
            val retPct = (ret * 100.0).roundToInt().coerceIn(25, 100)
            val effPct = if (hideZeroPct) 0 else (effective * 100.0).roundToInt().coerceIn(5, 99)

            val status = when {
                !prereqsMet -> "TERKUNCI"
                due -> "PERLU REVIEW"
                count == 0 -> "BELUM DIUKUR"
                lvl.remedialActive || effPct < 48 -> "PERLU PONDASI"
                lvl.unlockedLevel < 4 && effPct < 78 -> "SIAP PUSH"
                lvl.unlockedLevel >= 3 && effPct >= 78 -> "KUAT"
                else -> "SIAP PUSH"
            }

            val latestNonDiag = nodeAtts.filter { it.difficulty != "DIAGNOSTIC" }
            val needsConceptIntro = nodeAtts.any { it.errorTag == "BELUM_PERNAH" } &&
                latestNonDiag.count { it.isCorrect } < 2
            val confidenceGap = nodeAtts.takeLast(4).any {
                it.errorTag == "RAGU_TAPI_BENAR" || it.errorTag == "BENAR_PAKAI_HINT" || it.recognizedWorkflowNote.contains("QUAD:RAGU_TAPI_BENAR")
            }
            val hiddenMiscon = nodeAtts.takeLast(3).any {
                !it.isCorrect && it.recognizedWorkflowNote.contains("QUAD:YAKIN_TAPI_SALAH")
            }

            val reason = when {
                !prereqsMet && node.id == "phys_mext_core" ->
                    "Terkunci: selesaikan Lv 1 (Fondasi) pada $missingPrereqTitle dulu agar aljabar fisika lancar."
                !prereqsMet ->
                    "Terkunci: luluskan $missingPrereqTitle sampai Lv 2 (Terapan, BKT >=65%) dulu untuk naik blok."
                needsConceptIntro ->
                    "Mode Fondasi Nol: materi ini ditandai 'Belum Pernah / No Clue'. Buka Hint 1-3 + baca langkah dasar sebelum mengerjakan mandiri."
                hiddenMiscon ->
                    "Miskonsepsi Tersembunyi: kamu sempat yakin tapi salah di sini. Ulang 2 soal pola ini dengan cek tanda/rumus eksplisit."
                confidenceGap && effPct >= 48 ->
                    "Confidence Gap (Tahu tapi Ga Pede): jawabanmu benar namun masih ragu/pakai Hint. Kerjakan 2 soal mandiri tanpa Hint + jelaskan lisan 15d."
                lvl.remedialActive ->
                    "Mode Remedial Aktif: 2 kesalahan berturut terdeteksi. Kuatkan 2 soal di ${MasteryLevel.fromLevel(lvl.recommendedLevel).fullLabel} dulu."
                status == "BELUM DIUKUR" ->
                    "Mulai dari Lv 1 (Fondasi): kerjakan 3 soal benar agar Lv 2 (Terapan) terbuka."
                status == "PERLU REVIEW" ->
                    "Retensi memori turun ke $retPct%. Ulang 2 soal agar stabilitas memori naik."
                status == "PERLU PONDASI" ->
                    "${MasteryLevel.fromLevel(lvl.unlockedLevel).fullLabel} · BKT $bktPct%. ${lvl.requirementText}"
                status == "SIAP PUSH" ->
                    "${MasteryLevel.fromLevel(lvl.unlockedLevel).fullLabel} · ${lvl.requirementText}"
                else ->
                    "${MasteryLevel.fromLevel(lvl.unlockedLevel).fullLabel} · Penguasaan kuat ($bktPct%, retensi $retPct%). ${lvl.requirementText}"
            }

            // Multi-gate Scholarship Qualification Audit per skill (prevents premature "ready" claims after 3 easy questions)
            val realCorrectAttempts = latestNonDiag.filter { it.isCorrect }
            val independentCorrect = realCorrectAttempts.count { it.errorTag != "BENAR_PAKAI_HINT" }
            val independentRatio = if (realCorrectAttempts.isEmpty()) 0.0 else independentCorrect.toDouble() / realCorrectAttempts.size
            val distinctWibDays = latestNonDiag.map {
                java.time.Instant.ofEpochMilli(it.createdAtEpoch).atZone(WibTimeConverter.WIB_ZONE).toLocalDate()
            }.distinct().size
            val timeSpanHours = if (latestNonDiag.size >= 2) {
                (latestNonDiag.last().createdAtEpoch - latestNonDiag.first().createdAtEpoch) / 3_600_000.0
            } else 0.0
            val spacedVerified = distinctWibDays >= 2 || timeSpanHours >= 4.0
            val hasOralDefense = oralRecordings.any {
                !it.id.startsWith("diag_") &&
                    it.promptType == "ORAL_MATH" &&
                    it.filePath.isNotBlank() &&
                    it.durationSeconds >= 10 &&
                    it.selfRating != "TOO_SHORT" &&
                    it.overallScore >= 60
            }
            val hasSubstantiveVolume = if (node.pillar == "MATH" || node.pillar == "PHYSICS") latestNonDiag.size >= 6 else count >= 3
            val gates = buildList {
                add(
                    ProgressionGateCheck(
                        label = "Penguasaan & Level (Lv >= 3, BKT >= 75%)",
                        passed = prereqsMet && lvl.unlockedLevel >= 3 && bktPct >= 75 && hasSubstantiveVolume,
                        detail = "Lv ${if (prereqsMet) lvl.unlockedLevel else 1}/4 · BKT $bktPct% · ${latestNonDiag.size} latihan nyata"
                    )
                )
                if (node.pillar == "MATH" || node.pillar == "PHYSICS") {
                    add(
                        ProgressionGateCheck(
                            label = "Mandiri Tanpa Hint (>= 70% 0-Hint)",
                            passed = realCorrectAttempts.size >= 4 && independentRatio >= 0.70,
                            detail = "${(independentRatio * 100).roundToInt()}% benar mandiri ($independentCorrect/${realCorrectAttempts.size})"
                        )
                    )
                    add(
                        ProgressionGateCheck(
                            label = "Nol Miskonsepsi Tersembunyi Terbaru",
                            passed = !hiddenMiscon && !lvl.remedialActive && realCount >= 3,
                            detail = when {
                                realCount < 3 -> "Butuh minimal 3 latihan nyata (${realCount}/3) untuk audit miskonsepsi"
                                hiddenMiscon -> "Masih ada Yakin-tapi-Salah di 3 percobaan terakhir"
                                else -> "Bebas miskonsepsi aktif"
                            }
                        )
                    )
                    add(
                        ProgressionGateCheck(
                            label = "Retensi Lintas Waktu (>= 2 hari / >= 4 jam)",
                            passed = spacedVerified && retPct >= 75,
                            detail = when {
                                realCount == 0 -> "Belum ada sesi latihan nyata"
                                spacedVerified -> "Teruji di $distinctWibDays hari berbeda (retensi $retPct%)"
                                else -> "Baru 1 sesi kilat; wajib lolos ulang di hari/sesi berbeda"
                            }
                        )
                    )
                    add(
                        ProgressionGateCheck(
                            label = "Transfer Penjelasan Lisan (Oral Defense)",
                            passed = hasOralDefense,
                            detail = if (hasOralDefense) "Terverifikasi mampu menjelaskan lisan >=10d" else "Belum ada rekaman Oral STEM nyata >=10d (skor >=60)"
                        )
                    )
                } else {
                    add(
                        ProgressionGateCheck(
                            label = "Konsistensi Lintas Sesi",
                            passed = count >= 3 && retPct >= 75,
                            detail = "$count sesi teraudit · retensi $retPct%"
                        )
                    )
                }
            }
            val qualifiedNow = gates.isNotEmpty() && gates.all { it.passed }
            val qualLabel = when {
                !prereqsMet -> "TERKUNCI PRASYARAT"
                realCount == 0 -> "BELUM TERUKUR"
                qualifiedNow -> "TERKUALIFIKASI BEASISWA"
                gates.count { it.passed } >= gates.size - 1 -> "HAMPIR TERKUALIFIKASI"
                lvl.unlockedLevel >= 2 -> "DALAM PEMBINAAN (BELUM SIAP UJIAN)"
                else -> "TAHAP FONDASI"
            }

            SkillMasteryState(
                nodeId = node.id,
                title = titleById[node.id] ?: node.title,
                pillar = node.pillar,
                bktMasteryPercent = bktPct,
                retrievabilityPercent = retPct,
                effectiveMasteryPercent = effPct,
                attemptsCount = count,
                needsSpacedReview = due,
                prerequisitesMet = prereqsMet,
                missingPrerequisiteTitle = missingPrereqTitle,
                status = status,
                guidanceReason = reason,
                unlockedLevel = if (prereqsMet) lvl.unlockedLevel else 1,
                recommendedLevel = if (prereqsMet) lvl.recommendedLevel else 1,
                levelProgressCorrect = lvl.progressAtCurrent,
                levelTargetCorrect = lvl.targetForNext,
                remedialModeActive = prereqsMet && (lvl.remedialActive || hiddenMiscon),
                blockClearedForNext = lvl.blockCleared,
                nextLevelRequirementText = if (!prereqsMet) {
                    if (node.id == "phys_mext_core") "Buka dengan lulus Lv 1 $missingPrereqTitle"
                    else "Buka dengan lulus Lv 1-2 $missingPrereqTitle"
                } else lvl.requirementText,
                missingPrerequisiteId = blockingPrereqId,
                needsConceptIntro = needsConceptIntro,
                confidenceGapDetected = confidenceGap,
                hasHiddenMisconception = hiddenMiscon,
                hasRealPractice = realCount > 0,
                gateChecks = gates,
                isScholarshipQualified = qualifiedNow,
                qualificationLabel = qualLabel,
                readyForPromotionExam = prereqsMet && lvl.readyForPromotionExam,
                pendingExamTargetLevel = if (prereqsMet) lvl.pendingExamTargetLevel else null,
                pendingExamBlueprintId = if (prereqsMet && lvl.pendingExamTargetLevel != null) {
                    PromotionExamEngine.blueprintIdFor(node.id, lvl.pendingExamTargetLevel)
                } else null,
                pendingExamPassPercent = lvl.pendingExamTargetLevel?.let { PromotionExamEngine.passPercentForTargetLevel(it) } ?: 80,
                passedPromotionExamsCount = lvl.passedPromotionExamsCount
            )
        }

        // Zone of Proximal Development (ZPD) ranking strictly on SCHOLARSHIP syllabus nodes so Frontier Research blocks
        // never distort or dilute undergraduate scholarship readiness, while Frontier blocks retain full BKT & Promotion Exams.
        val scholarshipStates = states.filter { it.nodeId in scholarshipNodeIds }
        val frontierStates = states.filter { it.nodeId in frontierNodeIds }
        val topFocus = scholarshipStates
            .sortedWith(
                compareBy<SkillMasteryState> { !it.prerequisitesMet }
                    .thenBy {
                        when (it.status) {
                            "PERLU PONDASI" -> 0
                            "PERLU REVIEW" -> 1
                            "BELUM DIUKUR" -> 2
                            "SIAP PUSH" -> 3
                            "KUAT" -> 4
                            else -> 5
                        }
                    }
                    .thenBy { it.unlockedLevel }
                    .thenBy { it.effectiveMasteryPercent }
            )
            .firstOrNull() ?: states.firstOrNull()

        val reviewDue = scholarshipStates.filter { it.prerequisitesMet && it.needsSpacedReview }

        fun pillarAvg(predicate: (SkillMasteryState) -> Boolean): Int {
            val allInPillar = scholarshipStates.filter(predicate)
            val measured = allInPillar.filter { it.attemptsCount > 0 && it.effectiveMasteryPercent > 0 }
            if (measured.isEmpty()) return 0
            val sum = allInPillar.sumOf {
                if (it.attemptsCount > 0 && it.effectiveMasteryPercent > 0) it.effectiveMasteryPercent else 0
            }
            return (sum.toDouble() / allInPillar.size).roundToInt()
        }
        val frontierPct = if (frontierStates.isEmpty()) 0 else {
            val sum = frontierStates.sumOf { if (it.hasRealPractice) it.effectiveMasteryPercent else 0 }
            (sum.toDouble() / frontierStates.size).roundToInt()
        }

        val mathAvg = pillarAvg { it.pillar == "MATH" }
        val physAvg = pillarAvg { it.pillar == "PHYSICS" }
        val speakAvg = pillarAvg { it.nodeId == "eng_oral_math" || it.nodeId == "eng_interview_academic" }
        val writeAvg = pillarAvg { it.nodeId == "eng_academic_writing" }
        val pillarScores = mapOf(
            "MATH" to mathAvg,
            "PHYSICS" to physAvg,
            "SPEAKING" to speakAvg,
            "WRITING" to writeAvg
        )
        val hasAnyMeasurement = states.any { it.attemptsCount > 0 }
        val overall = if (!hasAnyMeasurement) 0 else pillarScores.values.average().roundToInt()

        val headline = when {
            states.all { it.attemptsCount == 0 } ->
                "Mulai dengan Tes Pemetaan Awal (~6 menit), lalu bangun level bertahap dari Blok 1 Lv 1 (Fondasi)."
            topFocus != null && topFocus.remedialModeActive ->
                "Remedial ${topFocus.title}: kuatkan 2 soal pondasi dulu sebelum lanjut ke ${MasteryLevel.fromLevel(topFocus.unlockedLevel).shortLabel}."
            topFocus != null && topFocus.status == "PERLU PONDASI" ->
                "Prioritas #1: ${topFocus.title} (${MasteryLevel.fromLevel(topFocus.unlockedLevel).shortLabel} · BKT ${topFocus.bktMasteryPercent}%). ${topFocus.nextLevelRequirementText}"
            topFocus != null && topFocus.status == "PERLU REVIEW" ->
                "Spaced Review: ${topFocus.title} (retensi ${topFocus.retrievabilityPercent}%). Kerjakan 2 soal agar stabilitas naik."
            topFocus != null ->
                "Fokus Aktif: ${topFocus.title} (${MasteryLevel.fromLevel(topFocus.unlockedLevel).fullLabel}). ${topFocus.nextLevelRequirementText}"
            else ->
                "Seluruh pilar terkalibrasi. Pertahankan siklus Soal -> Speaking -> Academic Writing."
        }

        return AdaptiveLearningPlan(
            skillStates = states,
            topFocusNode = topFocus,
            reviewDueNodes = reviewDue,
            pillarScores = pillarScores,
            overallReadinessPercent = overall,
            headlineGuidance = headline,
            frontierMasteryPercent = frontierPct
        )
    }

    /**
     * Deterministic sequential 4-level ladder for Math & Physics nodes.
     * Enforces strict earned progression: Lv 1 -> Lv 2 -> Lv 3 (Tricky) -> Lv 4 (Master).
     * Earned unlocks are MONOTONIC (anti-relock): struggling on harder Lv 3/Lv 4 problems activates
     * auto-remedial scaffolding without erasing previously earned level or block unlocks.
     */
    private fun traceStemLevelProgress(
        attemptsOldestFirst: List<PracticeAttemptEntity>,
        bktPct: Int,
        isStageProven: Boolean,
        bktTimeline: List<Int> = emptyList(),
        passedPromoLevels: Set<Int>? = null
    ): LevelTraceSummary {
        val realAttempts = attemptsOldestFirst.filter { it.difficulty != "DIAGNOSTIC" && it.difficulty != "PAT_STAGE" }
        val requireExam = passedPromoLevels != null
        val passedExamSet = passedPromoLevels ?: emptySet()
        if (isStageProven && realAttempts.isEmpty()) {
            return LevelTraceSummary(
                unlockedLevel = 3,
                recommendedLevel = 3,
                progressAtCurrent = 0,
                targetForNext = 3,
                remedialActive = false,
                blockCleared = true,
                requirementText = "Blok lulus · 0/3 benar Lv 3 (Tricky) menuju Ujian Master Lv 4",
                passedPromotionExamsCount = passedExamSet.size
            )
        }

        fun checkPoolPass(
            prefix: List<PracticeAttemptEntity>,
            lvl: Int,
            minCorrect: Int,
            minAcc: Double,
            minBkt: Int,
            runningBkt: Int,
            maxAvgSec: Double = 999.0
        ): Boolean {
            if (runningBkt < minBkt) return false
            val atThisLevel = prefix.filter { MasteryLevel.fromDifficultyCode(it.difficulty).level == lvl }
            val higherOrEqual = prefix.filter { MasteryLevel.fromDifficultyCode(it.difficulty).level >= lvl }
            val targetPool = if (atThisLevel.isNotEmpty()) atThisLevel else higherOrEqual
            // Anti-hint-cheese gate: for Lv >= 2 promotion (unlocking Lv 3 Tricky / next block / Lv 4 Master),
            // answers solved with >=2 hints ("BENAR_PAKAI_HINT") do NOT count as independent mastery!
            fun isIndependentPass(a: PracticeAttemptEntity): Boolean =
                a.isCorrect && (lvl < 2 || a.errorTag != "BENAR_PAKAI_HINT")
            val correctCount = targetPool.count { isIndependentPass(it) }
            if (correctCount < minCorrect) return false
            val recent5 = targetPool.takeLast(5)
            // Block premature promotion if a hidden misconception (Yakin-tapi-Salah) occurred in the last 2 attempts at Lv >= 2
            val unresolvedMiscon = lvl >= 2 && targetPool.takeLast(2).any {
                !it.isCorrect && it.recognizedWorkflowNote.contains("QUAD:YAKIN_TAPI_SALAH")
            }
            if (unresolvedMiscon) return false
            val recentAcc = recent5.count { isIndependentPass(it) }.toDouble() / recent5.size.coerceAtLeast(1)
            val last3 = targetPool.takeLast(minCorrect)
            val cleanStreakPass = last3.size >= minCorrect && last3.all { isIndependentPass(it) }
            val avgSec = recent5.map { it.durationSeconds }.average()
            return (recentAcc >= minAcc || cleanStreakPass) && avgSec <= maxAvgSec
        }

        // Chronological high-water mark so earned unlocks & block clears NEVER regress when trying harder problems
        var unlocked = 1
        var everClearedBlock = isStageProven
        var practiceReadyLv2 = false
        var practiceReadyLv3 = false
        var practiceReadyLv4 = false
        val prefix = mutableListOf<PracticeAttemptEntity>()
        for (idx in realAttempts.indices) {
            prefix.add(realAttempts[idx])
            val runningBkt = bktTimeline.getOrElse(idx) { bktPct }
            if (!practiceReadyLv2 && checkPoolPass(prefix, 1, minCorrect = 3, minAcc = 0.68, minBkt = 50, runningBkt = runningBkt)) {
                practiceReadyLv2 = true
            }
            if (unlocked < 2 && (practiceReadyLv2 && (!requireExam || 2 in passedExamSet) || (requireExam && 2 in passedExamSet))) {
                unlocked = 2
            }
            if (unlocked >= 2 && !practiceReadyLv3 && checkPoolPass(prefix, 2, minCorrect = 3, minAcc = 0.72, minBkt = 65, runningBkt = runningBkt)) {
                practiceReadyLv3 = true
            }
            if (unlocked >= 2 && unlocked < 3 && (practiceReadyLv3 && (!requireExam || 3 in passedExamSet) || (requireExam && 3 in passedExamSet))) {
                unlocked = 3
                everClearedBlock = true
            }
            if (unlocked >= 3 && !practiceReadyLv4 && checkPoolPass(prefix, 3, minCorrect = 3, minAcc = 0.75, minBkt = 80, runningBkt = runningBkt, maxAvgSec = 85.0)) {
                practiceReadyLv4 = true
            }
            if (unlocked >= 3 && unlocked < 4 && (practiceReadyLv4 && (!requireExam || 4 in passedExamSet) || (requireExam && 4 in passedExamSet))) {
                unlocked = 4
            }
            if (unlocked >= 3 && runningBkt >= 65 && (!requireExam || 3 in passedExamSet)) {
                everClearedBlock = true
            }
        }
        // Also honor passed promotion exams directly even before additional regular practice attempts
        if (requireExam) {
            if (2 in passedExamSet && unlocked < 2) unlocked = 2
            if (3 in passedExamSet && unlocked < 3) {
                unlocked = 3
                everClearedBlock = true
            }
            if (4 in passedExamSet && unlocked < 4) {
                unlocked = 4
                everClearedBlock = true
            }
        }

        // Determine whether the learner has cleared practice prerequisites and now needs to pass the Promotion Exam
        val pendingTarget: Int? = if (!requireExam) null else when {
            unlocked == 1 && practiceReadyLv2 && 2 !in passedExamSet -> 2
            unlocked == 2 && practiceReadyLv3 && 3 !in passedExamSet -> 3
            unlocked == 3 && practiceReadyLv4 && 4 !in passedExamSet -> 4
            else -> null
        }

        // Adaptive auto-remedial detection: last 2 attempts failed OR >=2 wrong in last 3 with latest wrong
        val last3 = realAttempts.takeLast(3)
        val last2 = realAttempts.takeLast(2)
        val remedialActive = (last2.size == 2 && last2.all { !it.isCorrect }) ||
            (last3.size == 3 && last3.count { !it.isCorrect } >= 2 && !last3.last().isCorrect)

        val recommended = if (remedialActive) (unlocked - 1).coerceAtLeast(1) else unlocked
        val currentPool = realAttempts.filter { MasteryLevel.fromDifficultyCode(it.difficulty).level == unlocked }
        val progressCurrent = currentPool.takeLast(5).count {
            it.isCorrect && (unlocked < 2 || it.errorTag != "BENAR_PAKAI_HINT")
        }.coerceAtMost(3)

        val reqText = when {
            pendingTarget == 2 -> "Latihan Lv 1 tuntas! Lulus Ujian Kenaikan Lv 2 (10 soal variasi, min 80%) untuk naik level."
            pendingTarget == 3 -> "Latihan Lv 2 tuntas! Lulus Ujian Kenaikan Blok (12 soal variasi, min 83%) untuk buka Lv 3 & Blok Berikutnya."
            pendingTarget == 4 -> "Latihan Lv 3 tuntas! Lulus Ujian Master Lv 4 (12 soal variasi, min 90%) untuk gelar Master."
            unlocked == 1 -> "$progressCurrent/3 benar di Lv 1 (Fondasi) + BKT >=50% -> buka Ujian Kenaikan Lv 2 (min 80%)"
            unlocked == 2 -> "$progressCurrent/3 benar mandiri Lv 2 + BKT >=65% -> buka Ujian Kenaikan Blok (min 83%)"
            unlocked == 3 -> "$progressCurrent/3 benar mandiri Lv 3 (<=85d) + BKT >=80% -> buka Ujian Master Lv 4 (min 90%)"
            else -> "Level maksimal terbuka (Lv 4 Master · BKT $bktPct%). Pertahankan tempo <50d."
        }

        return LevelTraceSummary(
            unlockedLevel = unlocked,
            recommendedLevel = recommended,
            progressAtCurrent = if (unlocked == 4) 3 else progressCurrent,
            targetForNext = 3,
            remedialActive = remedialActive,
            blockCleared = everClearedBlock,
            requirementText = reqText,
            readyForPromotionExam = pendingTarget != null,
            pendingExamTargetLevel = pendingTarget,
            passedPromotionExamsCount = passedExamSet.size
        )
    }

    private fun traceOralLevelProgress(
        recsOldestFirst: List<OralDrillRecordingEntity>,
        bktPct: Int,
        isStageProven: Boolean,
        bktTimeline: List<Int> = emptyList()
    ): LevelTraceSummary {
        val realRecs = recsOldestFirst.filter { it.filePath.isNotBlank() || !it.id.startsWith("diag_") }
        fun scoreOf(r: OralDrillRecordingEntity): Int = when {
            r.overallScore > 0 -> r.overallScore
            r.structureScore > 0 -> r.structureScore
            r.selfRating == "SMOOTH" -> 74
            else -> 48
        }
        // Require minimum substantive duration (>=10s) so 1-2 second clips can NEVER farm level unlocks
        fun isSubstantive(r: OralDrillRecordingEntity): Boolean =
            r.durationSeconds >= 10 && r.selfRating != "TOO_SHORT"

        var unlocked = 1
        var passLv1 = 0
        var passLv2 = 0
        var passLv3 = 0
        for (idx in realRecs.indices) {
            val r = realRecs[idx]
            val runningBkt = bktTimeline.getOrElse(idx) { bktPct }
            if (isSubstantive(r)) {
                val sc = scoreOf(r)
                if (sc >= 52 && r.pausesOver5Sec <= 1) passLv1++
                if (sc >= 65 && r.pausesOver5Sec == 0) passLv2++
                if (sc >= 76 && r.pausesOver5Sec == 0 && r.fillerStretchCount <= 1) passLv3++
            }
            if (passLv1 >= 2 && runningBkt >= 48) unlocked = maxOf(unlocked, 2)
            if (unlocked >= 2 && passLv2 >= 2 && runningBkt >= 65) unlocked = maxOf(unlocked, 3)
            if (unlocked >= 3 && passLv3 >= 2 && runningBkt >= 78) unlocked = maxOf(unlocked, 4)
        }

        val last2 = realRecs.takeLast(2)
        val remedial = last2.size == 2 && last2.all { scoreOf(it) < 55 || it.pausesOver5Sec >= 2 }
        val recommended = if (remedial) (unlocked - 1).coerceAtLeast(1) else unlocked
        val progressCurrent = when (unlocked) {
            1 -> passLv1.coerceAtMost(2)
            2 -> passLv2.coerceAtMost(2)
            3 -> passLv3.coerceAtMost(2)
            else -> 2
        }
        val reqText = when (unlocked) {
            1 -> "$progressCurrent/2 rekaman (>=10d, skor >=52) untuk buka Lv 2"
            2 -> "$progressCurrent/2 rekaman terstruktur (>=10d, skor >=65, 0 jeda >5d) untuk buka Lv 3"
            3 -> "$progressCurrent/2 rekaman lancar (>=10d, skor >=76, minim filler) untuk buka Lv 4"
            else -> "Lv 4 Speaking Master tercapai (BKT $bktPct%)."
        }
        return LevelTraceSummary(
            unlockedLevel = unlocked,
            recommendedLevel = recommended,
            progressAtCurrent = progressCurrent,
            targetForNext = 2,
            remedialActive = remedial,
            blockCleared = isStageProven || unlocked >= 3,
            requirementText = reqText
        )
    }

    private fun traceWritingLevelProgress(
        attemptsOldestFirst: List<PracticeAttemptEntity>,
        bktPct: Int,
        isStageProven: Boolean,
        bktTimeline: List<Int> = emptyList()
    ): LevelTraceSummary {
        val realEssays = attemptsOldestFirst.filter {
            it.difficulty != "DIAGNOSTIC" && !PatternLearningEngine.isChunkOrStageAttempt(it)
        }
        var unlocked = 1
        var passLv1 = 0
        var passLv2 = 0
        var passLv3 = 0
        for (idx in realEssays.indices) {
            val e = realEssays[idx]
            val runningBkt = bktTimeline.getOrElse(idx) { bktPct }
            if (e.scratchpadStrokes >= 55) passLv1++
            if (e.scratchpadStrokes >= 66) passLv2++
            if (e.scratchpadStrokes >= 76 && e.scratchpadErases == 0) passLv3++
            if (passLv1 >= 2 && runningBkt >= 48) unlocked = maxOf(unlocked, 2)
            if (unlocked >= 2 && passLv2 >= 2 && runningBkt >= 65) unlocked = maxOf(unlocked, 3)
            if (unlocked >= 3 && passLv3 >= 2 && runningBkt >= 78) unlocked = maxOf(unlocked, 4)
        }

        val last2 = realEssays.takeLast(2)
        val remedial = last2.size == 2 && last2.all { it.scratchpadStrokes < 52 }
        val recommended = if (remedial) (unlocked - 1).coerceAtLeast(1) else unlocked
        val progressCurrent = when (unlocked) {
            1 -> passLv1.coerceAtMost(2)
            2 -> passLv2.coerceAtMost(2)
            3 -> passLv3.coerceAtMost(2)
            else -> 2
        }
        val reqText = when (unlocked) {
            1 -> "$progressCurrent/2 esai skor >=55 untuk buka Lv 2"
            2 -> "$progressCurrent/2 esai skor >=66 (kohesi utuh) untuk buka Lv 3"
            3 -> "$progressCurrent/2 esai skor >=76 (0 informal, complex sentences) untuk buka Lv 4"
            else -> "Lv 4 Academic Writing Master tercapai (BKT $bktPct%)."
        }
        return LevelTraceSummary(
            unlockedLevel = unlocked,
            recommendedLevel = recommended,
            progressAtCurrent = progressCurrent,
            targetForNext = 2,
            remedialActive = remedial,
            blockCleared = isStageProven || unlocked >= 3,
            requirementText = reqText
        )
    }

    /**
     * Runs exact sequential Bayesian Knowledge Tracing (BKT) + FSRS exponential retrievability
     * over a single skill's chronological attempts.
     */
    fun tracePracticeNode(
        nowEpoch: Long,
        node: MasteryNodeEntity,
        attemptsOldestFirst: List<PracticeAttemptEntity>
    ): Triple<Double, Double, Boolean> {
        val tr = tracePracticeNodeDetailed(nowEpoch, node, attemptsOldestFirst)
        return Triple(tr.pL, tr.retrievability, tr.due)
    }

    private fun tracePracticeNodeDetailed(
        nowEpoch: Long,
        node: MasteryNodeEntity,
        attemptsOldestFirst: List<PracticeAttemptEntity>
    ): PracticeTraceResult {
        val filteredAttempts = attemptsOldestFirst.filter { it.difficulty != "PAT_STAGE" }
        if (filteredAttempts.isEmpty()) {
            val basePrior = if (node.targetProblems > 0 && node.completedProblems > 0) {
                (0.22 + (node.completedProblems.toDouble() / node.targetProblems) * 0.35).coerceIn(0.20, 0.55)
            } else 0.20
            return PracticeTraceResult(basePrior, 1.0, false, emptyList())
        }

        var pL = 0.22
        var spacedStreak = 0
        var prevEpoch = 0L
        var hasNonDiagnosticAttempt = false
        val bktAfterReal = mutableListOf<Int>()
        for (att in filteredAttempts) {
            val isDiagnostic = att.difficulty == "DIAGNOSTIC"
            val isZeroExposure = att.errorTag == "BELUM_PERNAH"
            val isSkipped = att.errorTag == "BELUM_TAHU" || att.errorTag == "KOSONG" || isZeroExposure
            val isUnsureCorrect = att.errorTag == "RAGU_TAPI_BENAR" || att.errorTag == "BENAR_PAKAI_HINT"
            val isHiddenMiscon = !att.isCorrect && att.recognizedWorkflowNote.contains("QUAD:YAKIN_TAPI_SALAH")
            val isWriting = att.nodeId == "eng_writing_academic" || att.nodeId == "eng_academic_writing"

            if (isZeroExposure && !hasNonDiagnosticAttempt) {
                pL = minOf(pL, 0.12)
                prevEpoch = att.createdAtEpoch
                if (!isDiagnostic) bktAfterReal.add((pL * 100.0).roundToInt())
                continue
            }
            if (isDiagnostic && isSkipped) {
                if (!hasNonDiagnosticAttempt) pL = minOf(pL, 0.14)
                prevEpoch = att.createdAtEpoch
                continue
            }
            if (!isDiagnostic) hasNonDiagnosticAttempt = true

            val pGuess = when {
                isDiagnostic -> 0.25
                isUnsureCorrect -> 0.24
                isWriting -> 0.10
                else -> 0.18
            }
            val pSlip = when {
                isHiddenMiscon -> 0.10
                isDiagnostic -> 0.12
                att.errorTag == "SALAH_TANDA" || att.errorTag == "TERBURU_BURU" -> 0.18
                att.errorTag == "SELISIH_HITUNG" -> 0.15
                else -> 0.12
            }
            val pLearn = when {
                isDiagnostic -> 0.0
                isSkipped -> 0.0
                isWriting -> if (att.isCorrect) 0.15 else 0.05
                isUnsureCorrect -> 0.06
                att.isCorrect && att.durationSeconds <= 55 && att.scratchpadErases < 3 -> 0.13
                att.isCorrect -> 0.09
                else -> 0.02
            }

            val pPosterior = if (att.isCorrect) {
                val num = pL * (1.0 - pSlip)
                val den = num + (1.0 - pL) * pGuess
                if (den > 1e-9) num / den else pL
            } else {
                val num = pL * pSlip
                val den = num + (1.0 - pL) * (1.0 - pGuess)
                if (den > 1e-9) num / den else pL
            }

            val updated = pPosterior + (1.0 - pPosterior) * pLearn
            pL = when {
                isWriting && att.scratchpadStrokes in 15..100 ->
                    (updated * 0.55 + (att.scratchpadStrokes / 100.0) * 0.45).coerceIn(0.08, 0.98)
                isDiagnostic && !hasNonDiagnosticAttempt ->
                    updated.coerceIn(0.10, 0.56)
                else -> updated.coerceIn(0.05, 0.98)
            }
            if (!isDiagnostic) bktAfterReal.add((pL * 100.0).roundToInt())

            if (att.isCorrect && !isDiagnostic) {
                val dtDays = if (prevEpoch > 0L) (att.createdAtEpoch - prevEpoch) / 86_400_000.0 else 1.0
                if (dtDays >= 0.5 || spacedStreak == 0) {
                    spacedStreak = (spacedStreak + 1).coerceAtMost(6)
                }
            } else if (!att.isCorrect && !isDiagnostic) {
                spacedStreak = (spacedStreak - 2).coerceAtLeast(0)
            }
            prevEpoch = att.createdAtEpoch
        }

        val lastEpoch = filteredAttempts.last().createdAtEpoch
        val daysSince = ((nowEpoch - lastEpoch).coerceAtLeast(0L) / 86_400_000.0)
        val stabilityDays = (2.2 * 1.85.pow(spacedStreak.coerceAtMost(6))).coerceIn(1.8, 45.0)
        val retrievability = exp(-daysSince / stabilityDays).coerceIn(0.25, 1.0)
        val due = daysSince >= stabilityDays * 0.29 && pL >= 0.45 && hasNonDiagnosticAttempt
        return PracticeTraceResult(pL, retrievability, due, bktAfterReal)
    }

    private fun traceOralNodeDetailed(
        nowEpoch: Long,
        recsOldestFirst: List<OralDrillRecordingEntity>
    ): OralTraceResult {
        if (recsOldestFirst.isEmpty()) return OralTraceResult(0.20, 1.0, false, emptyList())
        var pL = 0.24
        var spacedStreak = 0
        var prevEpoch = 0L
        var hasRealRecording = false
        val bktAfterReal = mutableListOf<Int>()
        for (rec in recsOldestFirst) {
            val isDiagSeed = rec.filePath.isBlank() && rec.id.startsWith("diag_")
            if (!isDiagSeed) hasRealRecording = true
            val isTooShort = !isDiagSeed && (rec.durationSeconds < 8 || rec.selfRating == "TOO_SHORT")
            val goodSession = !isTooShort && if (rec.overallScore > 0) {
                rec.overallScore >= 65 && rec.pausesOver5Sec == 0
            } else {
                rec.selfRating == "SMOOTH" || (rec.pausesOver5Sec == 0 && rec.structureScore >= 65)
            }
            val pSlip = 0.14
            val pGuess = if (isDiagSeed) 0.26 else 0.08
            val pPosterior = if (goodSession) {
                val num = pL * (1.0 - pSlip)
                num / (num + (1.0 - pL) * pGuess)
            } else {
                val num = pL * pSlip
                num / (num + (1.0 - pL) * (1.0 - pGuess))
            }
            val pLearn = if (isDiagSeed || isTooShort) 0.0 else if (goodSession) 0.18 else 0.04
            val updated = pPosterior + (1.0 - pPosterior) * pLearn
            pL = if (isDiagSeed && !hasRealRecording) {
                updated.coerceIn(0.14, 0.56)
            } else {
                updated.coerceIn(0.08, 0.96)
            }
            if (!isDiagSeed) bktAfterReal.add((pL * 100.0).roundToInt())
            if (goodSession) {
                val dtDays = if (prevEpoch > 0L) (rec.createdAtEpoch - prevEpoch) / 86_400_000.0 else 1.0
                if (dtDays >= 0.5 || spacedStreak == 0) spacedStreak = (spacedStreak + 1).coerceAtMost(6)
            } else if (!isDiagSeed) {
                spacedStreak = (spacedStreak - 2).coerceAtLeast(0)
            }
            prevEpoch = rec.createdAtEpoch
        }
        val lastEpoch = recsOldestFirst.last().createdAtEpoch
        val daysSince = ((nowEpoch - lastEpoch).coerceAtLeast(0L) / 86_400_000.0)
        val stabilityDays = (2.0 * 1.75.pow(spacedStreak.coerceAtMost(6))).coerceIn(1.6, 35.0)
        val retrievability = exp(-daysSince / stabilityDays).coerceIn(0.25, 1.0)
        val due = daysSince >= stabilityDays * 0.29 && pL >= 0.45 && hasRealRecording
        return OralTraceResult(pL, retrievability, due, bktAfterReal)
    }
}
