package com.lockin.app.domain

import kotlin.math.abs
import kotlin.math.hypot

data class ScratchpadPoint(val x: Float, val y: Float)

data class ScratchpadTelemetry(
    val detectedStepsCount: Int,
    val strokesCount: Int,
    val erasesCount: Int,
    val overlapHotspots: Int,
    val efficiencyRating: String,
    val workflowFeedback: String,
    val candidateAnswer: String? = null
)

data class LineDerivationAudit(
    val lineNumber: Int,
    val rawText: String,
    val status: String,     // "VALID_EQ", "ALGEBRA_STEP", "FIRST_ERROR", "FINAL_MATCH", "FINAL_MISMATCH"
    val diagnosis: String
)

data class StepAuditResult(
    val summary: String,
    val issues: List<String> = emptyList(),
    val verifiedEquations: Int = 0,
    val lineAudits: List<LineDerivationAudit> = emptyList(),
    val firstErrorLine: Int? = null,
    val candidateAnswer: String? = null,
    val canvasVsTypedCrossCheck: String? = null
)

/**
 * Pure geometry + OCR line analyzer for handwritten math/physics steps.
 * Uses zoom-independent stroke height clustering (instead of fixed pixel gaps)
 * and spatial grid overlap detection so zooming or messy rewrites are diagnosed accurately.
 */
object ScratchpadAnalyzer {

    fun analyzeGeometry(
        drawStrokes: List<List<ScratchpadPoint>>,
        erasesCount: Int,
        ocrLines: List<String> = emptyList()
    ): ScratchpadTelemetry {
        val nonEmpty = drawStrokes.filter { it.isNotEmpty() }
        if (nonEmpty.isEmpty()) {
            return ScratchpadTelemetry(
                detectedStepsCount = 0,
                strokesCount = 0,
                erasesCount = erasesCount,
                overlapHotspots = 0,
                efficiencyRating = "KOSONG",
                workflowFeedback = "Tulis langkah penurunan atau sistem persamaan pada Canvas terlebih dahulu."
            )
        }

        var totalInkLen = 0f
        for (st in nonEmpty) {
            for (i in 1 until st.size) {
                totalInkLen += hypot(st[i].x - st[i - 1].x, st[i].y - st[i - 1].y)
            }
        }
        if (totalInkLen < 45f && nonEmpty.size <= 2) {
            return ScratchpadTelemetry(
                detectedStepsCount = 0,
                strokesCount = nonEmpty.size,
                erasesCount = erasesCount,
                overlapHotspots = 0,
                efficiencyRating = "TERLALU SINGKAT",
                workflowFeedback = "Baru terdeteksi titik/goresan sangat pendek. Tuliskan langkah persamaan lengkap agar pola pengerjaan terbaca."
            )
        }

        val allPts = nonEmpty.flatten()
        val minX = allPts.minOf { it.x }
        val maxX = allPts.maxOf { it.x }
        val minY = allPts.minOf { it.y }
        val maxY = allPts.maxOf { it.y }
        val spanW = (maxX - minX).coerceAtLeast(1f)
        val spanH = (maxY - minY).coerceAtLeast(1f)

        // Zoom-independent row clustering via median stroke height
        val strokeHeights = nonEmpty.map { st ->
            (st.maxOf { it.y } - st.minOf { it.y }).coerceAtLeast(6f)
        }.sorted()
        val medianH = strokeHeights[strokeHeights.size / 2]
        val rowGapThreshold = maxOf(medianH * 1.45f, spanH / 11f).coerceIn(14f, 88f)

        val strokeMidYs = nonEmpty.map { st -> st.map { it.y }.average().toFloat() }.sorted()
        var stepRows = 1
        var prevRowY = strokeMidYs.first()
        for (y in strokeMidYs) {
            if (abs(y - prevRowY) > rowGapThreshold) {
                stepRows++
                prevRowY = y
            }
        }

        val normalizedOcr = normalizeMathOcr(ocrLines)
        val candidate = extractCandidateAnswer(normalizedOcr)
        val stepsCount = maxOf(stepRows, normalizedOcr.count { it.isNotBlank() })

        // Spatial 10x10 grid overlap detection (catches scribbles / overwriting in the same spot without Eraser)
        val cellHits = mutableMapOf<Pair<Int, Int>, MutableSet<Int>>()
        nonEmpty.forEachIndexed { strokeIdx, st ->
            val mx = st.map { it.x }.average().toFloat()
            val my = st.map { it.y }.average().toFloat()
            val gx = (((mx - minX) / spanW) * 9f).toInt().coerceIn(0, 9)
            val gy = (((my - minY) / spanH) * 9f).toInt().coerceIn(0, 9)
            cellHits.getOrPut(gx to gy) { mutableSetOf() }.add(strokeIdx)
        }
        val overlapHotspots = cellHits.values.count { strokeIds ->
            val sorted = strokeIds.sorted()
            // 4+ distinct strokes crowded or non-consecutive later rewrites over old cell
            sorted.size >= 4 || (sorted.size >= 3 && (sorted.last() - sorted.first()) >= 5)
        }

        val eraseRatio = erasesCount.toFloat() / nonEmpty.size.coerceAtLeast(1)
        val rating: String
        val feedback: String
        when {
            erasesCount >= 4 || eraseRatio > 0.35f -> {
                rating = "BANYAK HAPUS ULANG"
                feedback = "Terdeteksi ${erasesCount}x hapus ulang pada ${nonEmpty.size} goresan ($stepsCount baris). Tulis dulu informasi diketahui sebelum menghitung agar tidak mundur ulang."
            }
            overlapHotspots >= 2 -> {
                rating = "CORETAN MENUMPUK"
                feedback = "Ada $overlapHotspots area ditimpa/dicoret ulang tanpa terpisah rapi ($stepsCount baris). Beri spasi antar baris atau pakai Undo daripada menimpa angka lama."
            }
            stepsCount <= 1 && nonEmpty.size >= 6 -> {
                rating = "MENUMPUK SATU BARIS"
                feedback = "Semua coretan terkumpul di 1 baris. Pisahkan setiap transformasi aljabar ke baris baru di bawahnya agar kesalahan tanda minus langsung terlihat."
            }
            stepsCount >= 3 -> {
                rating = "TERSTRUKTUR CEPAT"
                feedback = "Pola pengerjaan rapi ($stepsCount baris langkah, ${erasesCount}x koreksi). Gunakan eliminasi langsung tanpa menulis ulang konstanta untuk memangkas waktu."
            }
            else -> {
                rating = "CUKUP RAPI"
                feedback = "Terdeteksi $stepsCount baris langkah kerja (${nonEmpty.size} goresan). Tambahkan baris pengecekan tanda sebelum menekan Periksa."
            }
        }

        return ScratchpadTelemetry(
            detectedStepsCount = stepsCount,
            strokesCount = nonEmpty.size,
            erasesCount = erasesCount,
            overlapHotspots = overlapHotspots,
            efficiencyRating = rating,
            workflowFeedback = feedback,
            candidateAnswer = candidate
        )
    }

    /**
     * Cleans common handwriting ML Kit OCR confusions in mathematical equations
     * (unicode minus/multiply/divide, O->0 and l/I->1 adjacent to digits/operators).
     */
    fun normalizeMathOcr(lines: List<String>): List<String> {
        return lines.mapNotNull { raw ->
            var s = raw.trim()
                .replace(Regex("(?<=\\b[1-9]\\d{0,2}),(?=\\d{3}(?:,\\d{3})*(?:\\D|$))"), "")
                .replace("\u2212", "-")
                .replace("\u2013", "-")
                .replace("\u2014", "-")
                .replace("\u00D7", "*")
                .replace("\u00F7", "/")
                .replace("\u221A", "sqrt")
                // Only convert decimal comma (digit,digit) without corrupting coordinates "(3, 4)" or lists "2, 5"
                .replace(Regex("(?<=\\d),(?=\\d)"), ".")
                .replace(Regex("\\s+"), " ")
            // Replace O/o adjacent to numbers or math operators with 0 (preserve "log", "cos", "mod")
            s = s.replace(Regex("(?<=[0-9.=+\\-*/^(])[Oo](?![a-zA-Z])|(?<![a-zA-Z])[Oo](?=[0-9.=+\\-*/^)])"), "0")
            s = s.replace(Regex("(?<==\\s?)[Oo](?=\\s*$)"), "0")
            // Replace l/I adjacent to digits with 1 ONLY when NOT starting a math function (ln, log) or current label (I1/I2)
            s = s.replace(Regex("(?<=\\d)[lI](?![a-zA-Z])|(?<![a-zA-Z])l(?=\\d)"), "1")
            s = s.trim()
            s.takeIf { it.isNotBlank() }
        }
    }

    /**
     * Extracts the most likely final numeric or algebraic answer from bottom-most OCR lines
     * (preferring the right-hand side of the last '=' expression).
     */
    fun extractCandidateAnswer(lines: List<String>): String? {
        val cleaned = normalizeMathOcr(lines)
        for (line in cleaned.asReversed()) {
            val rhs = if (line.contains("=")) {
                line.substringAfterLast("=").trim()
            } else {
                line
            }.trimEnd('.', ',', ';', ':')
            if (rhs.isBlank()) continue
            val parsed = AnswerEvaluator.parseMathNumber(rhs)
            if (parsed != null) {
                return rhs
            }
        }
        return null
    }

    /**
     * Local offline multi-line equation verifier.
     * Checks numeric equality across '=' chains, detects sign flips against target answer,
     * and flags missing intermediate steps without needing network access.
     */
    fun auditDerivationLines(
        lines: List<String>,
        expectedAnswer: String? = null,
        solutionSteps: List<String> = emptyList(),
        typedUserAnswer: String? = null
    ): StepAuditResult {
        val cleaned = normalizeMathOcr(lines)
        if (cleaned.isEmpty()) {
            return StepAuditResult(
                summary = "Belum ada persamaan terbaca OCR. Tulis angka/simbol lebih tegak atau pakai Bedah AI Vision untuk tulisan sambung."
            )
        }

        val issues = mutableListOf<String>()
        val lineAudits = mutableListOf<LineDerivationAudit>()
        var verifiedEq = 0
        var firstErrorLine: Int? = null
        var prevLinearSolvedX: Double? = null

        // Helper to solve simple 1-variable linear lines "ax + b = c" or "ax = c" for consecutive-step continuity check
        fun solveSimpleLinearX(line: String): Double? {
            if (!line.contains("=") || Regex("[<>!]\\s*=").containsMatchIn(line)) return null
            val parts = line.split("=")
            if (parts.size != 2) return null
            val lhs = parts[0].replace(" ", "")
            val rhsVal = AnswerEvaluator.parseMathNumber(parts[1].trim()) ?: return null
            val mAxB = Regex("^([+-]?\\d*(?:\\.\\d+)?)\\*?x([+-]\\d+(?:\\.\\d+)?)?$", RegexOption.IGNORE_CASE).matchEntire(lhs)
                ?: return null
            val aStr = mAxB.groupValues[1]
            val a = when (aStr) {
                "", "+" -> 1.0
                "-" -> -1.0
                else -> aStr.toDoubleOrNull() ?: return null
            }
            if (abs(a) < 1e-9) return null
            val b = mAxB.groupValues[2].takeIf { it.isNotBlank() }?.toDoubleOrNull() ?: 0.0
            return (rhsVal - b) / a
        }

        cleaned.forEachIndexed { idx, line ->
            val lineNo = idx + 1
            var lineStatus = "ALGEBRA_STEP"
            var lineDiag = "Langkah aljabar/simbolik terbaca."

            // Skip inequalities (<=, >=, !=) so "f(x) <= 0" is never mistakenly split as an equation on '='
            val hasStandaloneEq = line.contains("=") && !Regex("[<>!]\\s*=").containsMatchIn(line)
            if (hasStandaloneEq) {
                val parts = line.split("=").map { it.trim() }.filter { it.isNotBlank() }
                for (i in 0 until parts.lastIndex) {
                    val leftRaw = parts[i]
                    val rightRaw = parts[i + 1]
                    val hasFreeVarLeft = Regex("[a-zA-Z]").containsMatchIn(
                        leftRaw.replace(Regex("(?i)\\b(sqrt|sin|cos|tan|log|ln|pi)\\b"), "")
                    )
                    val hasFreeVarRight = Regex("[a-zA-Z]").containsMatchIn(
                        rightRaw.replace(Regex("(?i)\\b(sqrt|sin|cos|tan|log|ln|pi)\\b"), "")
                    )
                    if (!hasFreeVarLeft && !hasFreeVarRight) {
                        val lv = AnswerEvaluator.parseMathNumber(leftRaw)
                        val rv = AnswerEvaluator.parseMathNumber(rightRaw)
                        if (lv != null && rv != null) {
                            val tol = maxOf(0.02, abs(lv) * 0.015)
                            if (abs(lv - rv) > tol) {
                                val msg = "Baris $lineNo ('$line'): ruas kiri (${formatShort(lv)}) tidak sama dengan ruas kanan (${formatShort(rv)})."
                                issues.add(msg)
                                lineStatus = "FIRST_ERROR"
                                lineDiag = msg
                                if (firstErrorLine == null) firstErrorLine = lineNo
                            } else {
                                verifiedEq++
                                lineStatus = "VALID_EQ"
                                lineDiag = "Persamaan numerik konsisten (${formatShort(lv)} = ${formatShort(rv)})."
                            }
                        }
                    }
                }

                // Check consecutive linear-step equivalence (catches sign flip on move-term: 2x+6=10 -> 2x=16!)
                val curX = solveSimpleLinearX(line)
                if (curX != null && prevLinearSolvedX != null && lineStatus != "FIRST_ERROR") {
                    val tol = maxOf(0.02, abs(prevLinearSolvedX!!) * 0.015)
                    if (abs(curX - prevLinearSolvedX!!) > tol) {
                        val msg = "Baris $lineNo ('$line'): solusi berubah dari x=${formatShort(prevLinearSolvedX!!)} menjadi x=${formatShort(curX)}! Cek perpindahan ruas/tanda atau pembagian koefisien."
                        issues.add(msg)
                        lineStatus = "FIRST_ERROR"
                        lineDiag = msg
                        if (firstErrorLine == null) firstErrorLine = lineNo
                    } else {
                        verifiedEq++
                        lineStatus = "VALID_EQ"
                        lineDiag = "Langkah ekuivalen dengan baris sebelumnya (x = ${formatShort(curX)})."
                    }
                }
                if (curX != null) prevLinearSolvedX = curX
            }
            lineAudits.add(LineDerivationAudit(lineNo, line, lineStatus, lineDiag))
        }

        val candidate = extractCandidateAnswer(cleaned)
        val candNum = candidate?.let { AnswerEvaluator.parseMathNumber(it) }
        val expNum = expectedAnswer?.let { AnswerEvaluator.parseMathNumber(it) }
        if (candNum != null && expNum != null) {
            val tol = maxOf(0.02, abs(expNum) * 0.015)
            val lastIdx = lineAudits.lastIndex
            when {
                abs(candNum - expNum) <= tol -> {
                    if (lastIdx >= 0 && lineAudits[lastIdx].status != "FIRST_ERROR") {
                        lineAudits[lastIdx] = lineAudits[lastIdx].copy(
                            status = "FINAL_MATCH",
                            diagnosis = "Hasil akhir coretan ($candidate) cocok dengan target."
                        )
                    }
                }
                abs(candNum + expNum) <= tol && abs(expNum) > 0.001 -> {
                    val msg = "Tanda minus terbalik di baris akhir (terbaca $candidate). Cek ulang perpindahan ruas atau perkalian negatif."
                    issues.add(msg)
                    if (lastIdx >= 0) {
                        lineAudits[lastIdx] = lineAudits[lastIdx].copy(status = "FINAL_MISMATCH", diagnosis = msg)
                        if (firstErrorLine == null) firstErrorLine = lastIdx + 1
                    }
                }
                else -> {
                    val msg = "Nilai akhir coretan ($candidate) belum cocok dengan target. Periksa kembali substitusi pada baris terakhir."
                    issues.add(msg)
                    if (lastIdx >= 0) {
                        lineAudits[lastIdx] = lineAudits[lastIdx].copy(status = "FINAL_MISMATCH", diagnosis = msg)
                        if (firstErrorLine == null) firstErrorLine = lastIdx + 1
                    }
                }
            }
        }

        // Cross-check Canvas final value against Typed Answer (catches copy-paste/transcription slips!)
        val typedNum = typedUserAnswer?.takeIf { it.isNotBlank() }?.let { AnswerEvaluator.parseMathNumber(it) }
        val crossCheck = if (candNum != null && typedNum != null) {
            val tol = maxOf(0.02, abs(candNum) * 0.015)
            if (abs(candNum - typedNum) > tol) {
                if (expNum != null && abs(candNum - expNum) <= maxOf(0.02, abs(expNum) * 0.015)) {
                    "SLIP SALIN CANVAS: Coretanmu sudah BENAR ($candidate), tetapi kamu mengetik '$typedUserAnswer'! Biasakan cocokkan baris akhir sebelum submit."
                } else {
                    "KETIDAKCOCOKAN CANVAS vs JAWABAN: Baris akhir coretan ($candidate) berbeda dari jawaban diketik ('$typedUserAnswer')."
                }
            } else null
        } else null
        if (crossCheck != null) issues.add(0, crossCheck)

        if (cleaned.size < 2 && solutionSteps.size >= 3) {
            issues.add("Baru terbaca ${cleaned.size} baris; tulis langkah perantara di baris terpisah agar sumber error mudah dilacak.")
        }

        val summary = when {
            issues.isNotEmpty() -> issues.first()
            verifiedEq > 0 -> "$verifiedEq langkah/persamaan di coretan konsisten & terverifikasi."
            candidate != null -> "Terbaca ${cleaned.size} baris langkah dengan kandidat hasil $candidate."
            else -> "Terbaca ${cleaned.size} baris catatan. Tulis tanda '=' pada hasil akhir agar nilai terbaca otomatis."
        }
        return StepAuditResult(
            summary = summary,
            issues = issues,
            verifiedEquations = verifiedEq,
            lineAudits = lineAudits,
            firstErrorLine = firstErrorLine,
            candidateAnswer = candidate,
            canvasVsTypedCrossCheck = crossCheck
        )
    }

    private fun formatShort(v: Double): String {
        val rounded = kotlin.math.round(v * 100.0) / 100.0
        return if (abs(rounded - rounded.toLong().toDouble()) < 1e-6) {
            rounded.toLong().toString()
        } else {
            rounded.toString()
        }
    }
}
