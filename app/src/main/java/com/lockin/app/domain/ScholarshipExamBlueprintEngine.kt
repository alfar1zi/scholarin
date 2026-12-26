package com.lockin.app.domain

import kotlin.math.roundToInt
import kotlin.random.Random

data class ScholarshipExamBlueprint(
    val id: String,
    val scholarshipId: String,
    val title: String,
    val shortBadge: String,
    val officialSourceNote: String,
    val questionCount: Int,
    val durationMinutes: Int,
    val passPercent: Int,
    val competitivePercent: Int,
    val topicWeights: List<Pair<String, Int>>, // (nodeId, number of questions in mock)
    val minLevel: Int,
    val maxLevel: Int
)

data class MockQuestionItem(
    val index: Int,
    val problem: PracticeProblem,
    val targetLevel: Int,
    val hideTopicDuringExam: Boolean = true
)

data class MockQuestionAnswerRecord(
    val questionIndex: Int,
    val nodeId: String,
    val topicLabel: String,
    val targetLevel: Int,
    val userAnswer: String,
    val expectedDisplay: String,
    val evaluation: AnswerEvaluation,
    val durationSeconds: Int,
    val questionText: String = "",
    val solutionSteps: List<String> = emptyList()
)

data class MockExamForensicReport(
    val blueprint: ScholarshipExamBlueprint,
    val totalQuestions: Int,
    val correctCount: Int,
    val scorePercent: Int,
    val totalDurationSeconds: Int,
    val verdict: String,         // "LULUS_KOMPETITIF", "LULUS_PERBATASAN", "BELUM_LULUS"
    val verdictLabel: String,
    val topicBreakdown: Map<String, Pair<Int, Int>>, // nodeId -> (correct, total)
    val fatalErrorPatterns: List<String>,
    val pacingNote: String,
    val prescription: String,
    val records: List<MockQuestionAnswerRecord>
)

/**
 * Encodes real official scholarship entrance exam syllabi & generates timed, unlabeled
 * multi-topic Mock Exams (Debrecen BSc CS, MEXT Math B + Physics, TU Delft CSE CST)
 * with brutal, honest forensic grading against real scholarship cutoffs.
 */
object ScholarshipExamBlueprintEngine {

    val blueprints: List<ScholarshipExamBlueprint> = listOf(
        ScholarshipExamBlueprint(
            id = "mock_debrecen_cs",
            scholarshipId = "sh_debrecen",
            title = "SH Univ. of Debrecen · BSc CS Written Math Mock",
            shortBadge = "DEBRECEN CS",
            officialSourceNote = "Berbasis silabus resmi Univ. of Debrecen (mathematics_1_1.pdf): Aljabar, Fungsi/Log, Trigonometri, Limit/Turunan, Barisan, Statistika/Kombinatorika, Himpunan/Logika.",
            questionCount = 8,
            durationMinutes = 20,
            passPercent = 65,
            competitivePercent = 80,
            topicWeights = listOf(
                "math_b1_algebra" to 1,
                "math_b2_functions" to 1,
                "math_b3_trig" to 1,
                "math_b4_calculus" to 1,
                "math_b5_sequences" to 1,
                "math_b6_combinatorics" to 1,
                "math_b7_matrices_vectors" to 1,
                "math_b8_logic" to 1
            ),
            minLevel = 2,
            maxLevel = 3
        ),
        ScholarshipExamBlueprint(
            id = "mock_mext_stem",
            scholarshipId = "mext_kosen",
            title = "MEXT Natural Sciences · Math B + Physics Mock",
            shortBadge = "MEXT STEM",
            officialSourceNote = "Berbasis soal resmi MEXT (Study in Japan Past Papers): Kalkulus, Barisan, Vektor/Matriks, Mekanika, Termodinamika, Gelombang/Doppler, Kapasitor, Fisika Modern.",
            questionCount = 8,
            durationMinutes = 25,
            passPercent = 65,
            competitivePercent = 80,
            topicWeights = listOf(
                "math_b2_functions" to 1,
                "math_b3_trig" to 1,
                "math_b4_calculus" to 2,
                "math_b5_sequences" to 1,
                "math_b7_matrices_vectors" to 1,
                "phys_mext_core" to 2
            ),
            minLevel = 3,
            maxLevel = 4
        ),
        ScholarshipExamBlueprint(
            id = "mock_tudelft_mit",
            scholarshipId = "tu_delft_cse",
            title = "TU Delft CST / MIT · Logic, Algo & Calculus Mock",
            shortBadge = "CST / MIT",
            officialSourceNote = "Berbasis TU Delft CSE Cognitive Skills Test (final-answer-only, ketat waktu): Kalkulus, Systematic Reasoning & Logic, Pseudocode/Recursion Tracing, Probabilitas.",
            questionCount = 8,
            durationMinutes = 20,
            passPercent = 70,
            competitivePercent = 85,
            topicWeights = listOf(
                "math_b1_algebra" to 1,
                "math_b4_calculus" to 2,
                "math_b6_combinatorics" to 1,
                "math_b7_matrices_vectors" to 1,
                "math_b8_logic" to 3
            ),
            minLevel = 3,
            maxLevel = 4
        )
    )

    fun blueprintForId(id: String): ScholarshipExamBlueprint =
        blueprints.firstOrNull { it.id == id } ?: blueprints.first()

    fun blueprintForScholarship(scholarshipId: String): ScholarshipExamBlueprint = when (scholarshipId) {
        "mext_kosen", "mext_senshu", "gks_embassy", "gks_uic_ajou" -> blueprintForId("mock_mext_stem")
        "tu_delft_cse", "eth_zurich_cs", "mit_eecs", "icl_eee_ai", "kaist_regular" -> blueprintForId("mock_tudelft_mit")
        else -> blueprintForId("mock_debrecen_cs")
    }

    /**
     * Generates a shuffled, unlabeled timed Mock Exam matching the exact official topic weights.
     */
    fun generateMockExam(
        blueprint: ScholarshipExamBlueprint,
        seed: Long = System.currentTimeMillis()
    ): List<MockQuestionItem> {
        val rng = Random(seed)
        val rawSlots = mutableListOf<Pair<String, Int>>()
        blueprint.topicWeights.forEach { (nodeId, count) ->
            repeat(count) { idx ->
                val lvl = if (blueprint.minLevel == blueprint.maxLevel) {
                    blueprint.minLevel
                } else {
                    if ((idx + rng.nextInt(2)) % 2 == 0) blueprint.minLevel else blueprint.maxLevel
                }
                rawSlots.add(nodeId to lvl)
            }
        }
        val shuffled = rawSlots.shuffled(rng)
        val seenQuestions = mutableSetOf<String>()
        return shuffled.mapIndexed { idx, (nodeId, lvl) ->
            var prob = PracticeAndPromptGenerator.generateMathOrPhysicsProblem(
                nodeId = nodeId,
                seed = seed + (idx + 1) * 7919L,
                forcedLevel = lvl
            )
            var attempt = 1
            while (!seenQuestions.add(prob.question) && attempt <= 20) {
                prob = PracticeAndPromptGenerator.generateMathOrPhysicsProblem(
                    nodeId = nodeId,
                    seed = seed + (idx + 1) * 7919L + attempt * 104729L,
                    forcedLevel = lvl
                )
                attempt++
            }
            MockQuestionItem(
                index = idx + 1,
                problem = prob,
                targetLevel = lvl,
                hideTopicDuringExam = true
            )
        }
    }

    /**
     * Grades a finished Mock Exam across every question with zero partial-credit fluff,
     * pinpointing topic collapse, pacing failures, and chronic error archetypes.
     */
    fun gradeMockExam(
        blueprint: ScholarshipExamBlueprint,
        items: List<MockQuestionItem>,
        answersByIndex: Map<Int, String>,
        durationsByIndex: Map<Int, Int>,
        totalElapsedSeconds: Int
    ): MockExamForensicReport {
        val records = items.map { item ->
            val ans = answersByIndex[item.index].orEmpty()
            val sec = durationsByIndex[item.index] ?: (totalElapsedSeconds / items.size.coerceAtLeast(1))
            val eval = AnswerEvaluator.evaluate(
                problem = item.problem,
                userAnswer = ans,
                durationSeconds = sec,
                confidence = if (ans.isBlank()) LearnerConfidence.SKIPPED else LearnerConfidence.CONFIDENT,
                hintsUsed = 0,
                problemLevel = item.targetLevel
            )
            val expDisp = item.problem.expectedNumericAnswer?.let {
                if (kotlin.math.abs(it - it.toLong()) < 1e-6) it.toLong().toString() else "%.3f".format(it).trimEnd('0').trimEnd('.')
            } ?: item.problem.acceptedTextAnswers.firstOrNull().orEmpty()
            MockQuestionAnswerRecord(
                questionIndex = item.index,
                nodeId = item.problem.nodeId,
                topicLabel = item.problem.topicLabel,
                targetLevel = item.targetLevel,
                userAnswer = ans.ifBlank { "(kosong)" },
                expectedDisplay = expDisp,
                evaluation = eval,
                durationSeconds = sec,
                questionText = item.problem.question,
                solutionSteps = item.problem.solutionSteps
            )
        }

        val total = records.size.coerceAtLeast(1)
        val correct = records.count { it.evaluation.isCorrect }
        val scorePct = ((correct * 100.0) / total).roundToInt()

        val topicMap = records.groupBy { it.nodeId }.mapValues { (_, list) ->
            list.count { it.evaluation.isCorrect } to list.size
        }
        val errCounts = records.filter { !it.evaluation.isCorrect }
            .groupingBy { it.evaluation.errorTag }
            .eachCount()
            .entries.sortedByDescending { it.value }
            .map { "${it.key} (${it.value}x)" }

        val timeLimitSec = blueprint.durationMinutes * 60
        val avgSec = totalElapsedSeconds / total
        val pacingNote = when {
            totalElapsedSeconds > timeLimitSec -> "Melebihi batas waktu ujian (${totalElapsedSeconds / 60}m vs ${blueprint.durationMinutes}m). Perlu latih kecepatan pengenalan pola."
            avgSec > 135 -> "Tempo cukup lambat (${avgSec}d/soal). Di ujian asli, targetkan <=90-110d/soal agar ada sisa 5 menit cek tanda."
            else -> "Tempo sehat (${avgSec}d/soal, selesai dalam ${totalElapsedSeconds / 60}m ${totalElapsedSeconds % 60}d)."
        }

        val withinTime = totalElapsedSeconds <= timeLimitSec + 15
        val verdict = when {
            scorePct >= blueprint.competitivePercent && withinTime -> "LULUS_KOMPETITIF"
            scorePct >= blueprint.passPercent && withinTime -> "LULUS_PERBATASAN"
            else -> "BELUM_LULUS"
        }
        val verdictLabel = when (verdict) {
            "LULUS_KOMPETITIF" -> "KOMPETITIF (${scorePct}% >= ${blueprint.competitivePercent}%) · Siap hadapi ujian tulis & lanjutkan Oral Defense!"
            "LULUS_PERBATASAN" -> "PERBATASAN (${scorePct}%, aman minimal ${blueprint.passPercent}%, target kompetitif ${blueprint.competitivePercent}%) · Masih rawan gagal bila soal asli lebih ketat."
            else -> "BELUM LULUS (${scorePct}% < batas ${blueprint.passPercent}%) · Jangan klaim siap dulu; perbaiki blok merah di bawah."
        }

        val weakestTopic = topicMap.entries
            .filter { it.value.first < it.value.second }
            .minByOrNull { it.value.first.toDouble() / it.value.second.coerceAtLeast(1) }
        val prescription = when {
            weakestTopic != null -> "Fokus perbaikan utama: kerjakan 5 soal berturut-turut tanpa Hint pada topik ${weakestTopic.key} lalu ulang Mock ${blueprint.shortBadge} 48 jam lagi."
            verdict == "LULUS_KOMPETITIF" -> "Hasil mock tulis sangat solid! Sekarang uji transfer di Speaking Lab (jelaskan 2 soal terberatmu dalam bahasa Inggris tanpa catatan)."
            else -> "Ulangi mock dengan batas waktu ketat dan tinjau pola kesalahan: ${errCounts.take(2).joinToString()}."
        }

        return MockExamForensicReport(
            blueprint = blueprint,
            totalQuestions = total,
            correctCount = correct,
            scorePercent = scorePct,
            totalDurationSeconds = totalElapsedSeconds,
            verdict = verdict,
            verdictLabel = verdictLabel,
            topicBreakdown = topicMap,
            fatalErrorPatterns = errCounts,
            pacingNote = pacingNote,
            prescription = prescription,
            records = records
        )
    }
}
