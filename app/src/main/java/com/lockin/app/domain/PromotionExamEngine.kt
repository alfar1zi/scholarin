package com.lockin.app.domain

import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Mandatory Promotion Exam Engine ("Ujian Kenaikan Level & Ujian Kenaikan Blok").
 *
 * Enforces strict high-bar mastery verification BEFORE a learner is allowed to climb
 * to the next level or unlock the next curriculum block:
 * - Lv 1 -> Lv 2: 10 varied non-duplicate problems (7 Lv 1 + 3 Lv 2), min pass 80% (8/10), 15 min
 * - Lv 2 -> Lv 3 & Unlock Next Block: 12 varied problems (3 Lv 1 + 6 Lv 2 + 3 Lv 3 Tricky), min pass 83% (10/12), 20 min
 * - Lv 3 -> Lv 4 Master: 12 varied problems (3 Lv 2 + 6 Lv 3 Tricky + 3 Lv 4 Master), min pass 90% (11/12 = 92%), 25 min
 */
object PromotionExamEngine {

    const val PREFIX = "promo_"

    fun blueprintIdFor(nodeId: String, targetLevel: Int): String =
        "${PREFIX}${nodeId}_L${targetLevel.coerceIn(2, 4)}"

    fun isPromotionBlueprint(blueprintId: String): Boolean =
        blueprintId.startsWith(PREFIX)

    fun parsePromotionBlueprint(blueprintId: String): Pair<String, Int>? {
        if (!isPromotionBlueprint(blueprintId)) return null
        val rest = blueprintId.removePrefix(PREFIX)
        val idx = rest.lastIndexOf("_L")
        if (idx <= 0) return null
        val nodeId = rest.substring(0, idx)
        val lvl = rest.substring(idx + 2).toIntOrNull() ?: return null
        return nodeId to lvl.coerceIn(2, 4)
    }

    fun passPercentForTargetLevel(targetLevel: Int): Int = when (targetLevel) {
        2 -> 80
        3 -> 83
        else -> 90
    }

    fun buildBlueprint(nodeId: String, nodeTitle: String, targetLevel: Int): ScholarshipExamBlueprint {
        val lvl = targetLevel.coerceIn(2, 4)
        val cleanTitle = nodeTitle.substringBefore(" (").trim().ifBlank { nodeId }
        val (qCount, mins, passPct, compPct, desc) = when (lvl) {
            2 -> FiveTuple(
                10, 15, 80, 90,
                "Ujian Kenaikan ke Lv 2 ($cleanTitle): 10 soal bervariasi (7 Lv 1 + 3 Lv 2), 0 Hint, syarat lulus ketat minimal 80% (8/10 benar)."
            )
            3 -> FiveTuple(
                12, 20, 83, 92,
                "Ujian Kenaikan Blok & Lv 3 ($cleanTitle): 12 soal variasi kesulitan (3 Lv 1 + 6 Lv 2 + 3 Lv 3 Tricky), 0 Hint, syarat lulus minimal 83% (10/12) untuk membuka Lv 3 & Blok Berikutnya."
            )
            else -> FiveTuple(
                12, 25, 90, 95,
                "Ujian Kenaikan Master Lv 4 ($cleanTitle): 12 soal intensif (3 Lv 2 + 6 Lv 3 Tricky + 3 Lv 4 Master), 0 Hint, syarat lulus minimal 90% (11/12 benar)."
            )
        }
        return ScholarshipExamBlueprint(
            id = blueprintIdFor(nodeId, lvl),
            scholarshipId = nodeId,
            title = when (lvl) {
                2 -> "Ujian Kenaikan Lv 2 · $cleanTitle"
                3 -> "Ujian Kenaikan Blok & Lv 3 · $cleanTitle"
                else -> "Ujian Kenaikan Master Lv 4 · $cleanTitle"
            },
            shortBadge = if (lvl == 3) "UJIAN BLOK" else "UJIAN LV $lvl",
            officialSourceNote = desc,
            questionCount = qCount,
            durationMinutes = mins,
            passPercent = passPct,
            competitivePercent = compPct,
            topicWeights = listOf(nodeId to qCount),
            minLevel = (lvl - 1).coerceAtLeast(1),
            maxLevel = lvl
        )
    }

    /**
     * Generates 10-12 genuinely varied, non-duplicate problems across a structured difficulty mix
     * so the forensic analyzer can accurately diagnose where the learner succeeds vs cracks.
     */
    fun generatePromotionQuestions(
        nodeId: String,
        targetLevel: Int,
        seed: Long = System.currentTimeMillis()
    ): List<MockQuestionItem> {
        val lvl = targetLevel.coerceIn(2, 4)
        val levelSlots: List<Int> = when (lvl) {
            2 -> listOf(1, 1, 1, 1, 1, 1, 1, 2, 2, 2)
            3 -> listOf(1, 1, 1, 2, 2, 2, 2, 2, 2, 3, 3, 3)
            else -> listOf(2, 2, 2, 3, 3, 3, 3, 3, 3, 4, 4, 4)
        }
        val rng = Random(seed)
        val shuffledLevels = levelSlots.shuffled(rng)
        val seenQuestions = mutableSetOf<String>()
        val result = mutableListOf<MockQuestionItem>()

        shuffledLevels.forEachIndexed { idx, slotLevel ->
            var chosen: PracticeProblem? = null
            for (attempt in 0..24) {
                val cand = PracticeAndPromptGenerator.generateMathOrPhysicsProblem(
                    nodeId = nodeId,
                    seed = seed + (idx + 1) * 104729L + attempt * 7919L,
                    forcedLevel = slotLevel
                )
                if (seenQuestions.add(cand.question)) {
                    chosen = cand
                    break
                }
            }
            val finalProb = chosen ?: PracticeAndPromptGenerator.generateMathOrPhysicsProblem(
                nodeId = nodeId,
                seed = seed + (idx + 1) * 99991L,
                forcedLevel = slotLevel
            )
            result.add(
                MockQuestionItem(
                    index = idx + 1,
                    problem = finalProb,
                    targetLevel = slotLevel,
                    hideTopicDuringExam = false
                )
            )
        }
        return result
    }

    /**
     * Builds a per-difficulty forensic breakdown (Lv 1 / Lv 2 / Lv 3 / Lv 4 accuracy)
     * so learners see exact collapse points after a Promotion Exam.
     */
    fun buildDifficultySummary(report: MockExamForensicReport): String {
        val byLvl = report.records.groupBy { it.targetLevel }.toSortedMap()
        return byLvl.entries.joinToString(" | ") { (lvl, list) ->
            val ok = list.count { it.evaluation.isCorrect }
            val pct = ((ok * 100.0) / list.size.coerceAtLeast(1)).roundToInt()
            "Lv $lvl: $ok/${list.size} ($pct%)"
        }
    }

    private data class FiveTuple<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
