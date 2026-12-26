package com.lockin.app.domain

enum class VisualMathKind {
    TRANSFER_ARROW,
    CANCEL_BOTH_SIDES,
    DOMAIN_NUMBER_LINE,
    SUBSTITUTE_CHECK,
    EQUATION_FOCUS
}

data class DomainVisualSpec(
    val boundText: String,
    val validValue: String = "",
    val rejectedValue: String = "",
    val boundValue: Double = 0.0,
    val validNum: Double? = null,
    val rejectedNum: Double? = null,
    val directionRight: Boolean = true
)

data class TransferVisualSpec(
    val lhsText: String,
    val rhsText: String,
    val movedTerm: String,
    val opBadge: String
)

data class VisualMathStep(
    val stepNumber: Int,
    val actionTitle: String,
    val equations: List<String>,
    val shortNote: String,
    val fullProseNote: String,
    val visualKind: VisualMathKind,
    val transferBadge: String = "",
    val transferSpec: TransferVisualSpec? = null,
    val cancelTokens: Pair<String, String>? = null,
    val domainCheck: DomainVisualSpec? = null
)

/**
 * Pure parser converting verbose text solution steps into crisp, visual-first
 * math cards (Photomath / Brilliant style): transfer arrows, cancellation slashes,
 * domain number lines, and short 1-line takeaways.
 */
object VisualMathStepParser {

    private val equationLineRegex = Regex(
        "(?:[A-Za-z0-9()√∑π|.,\\s^+\\-*/<>≤≥≠=']{2,}(?:=|>=|<=|≥|≤|=>|->|≈)[^\\n]{1,65})"
    )

    private val numberInExprRegex = Regex("-?\\d+(?:\\.\\d+)?")

    fun parseSteps(rawSteps: List<String>): List<VisualMathStep> {
        return rawSteps.mapIndexedNotNull { idx, raw ->
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return@mapIndexedNotNull null
            parseSingleStep(idx + 1, trimmed)
        }
    }

    fun parseSingleStep(fallbackNumber: Int, raw: String): VisualMathStep {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotBlank() }
        val firstLine = lines.firstOrNull().orEmpty()

        val stepHeaderMatch = Regex("^Langkah\\s+(\\d+)\\s*:\\s*(.+)$", RegexOption.IGNORE_CASE).find(firstLine)
        val stepNumber = stepHeaderMatch?.groupValues?.get(1)?.toIntOrNull() ?: fallbackNumber
        val actionTitle = when {
            stepHeaderMatch != null -> stepHeaderMatch.groupValues[2].trim()
            lines.size >= 2 && lines[0].length <= 46 && !lines[0].contains("=") -> lines[0]
            else -> inferActionTitle(raw, stepNumber)
        }

        val bodyText = if (stepHeaderMatch != null || (lines.size >= 2 && actionTitle == lines[0])) {
            lines.drop(1).joinToString("\n")
        } else {
            raw
        }

        val equations = extractEquations(bodyText)
        val proseLines = bodyText.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() && it !in equations }
        val fullProse = proseLines.joinToString(" ").replace(Regex("\\s+"), " ").trim()
        val shortNote = shortenTakeaway(fullProse, equations.isNotEmpty())

        val lower = raw.lowercase()
        val domainSpec = if (
            lower.contains("domain") || lower.contains("syarat batas") ||
            lower.contains("akar palsu") || lower.contains("extraneous") ||
            lower.contains("numerus") || lower.contains("tidak negatif") ||
            lower.contains(">=") || lower.contains("≥")
        ) {
            extractDomainSpec(bodyText, equations)
        } else null

        val cancelPair = detectCancelTokens(lower, equations)
        val transferSpec = detectTransferSpec(lower, equations)

        val kind = when {
            domainSpec != null -> VisualMathKind.DOMAIN_NUMBER_LINE
            cancelPair != null -> VisualMathKind.CANCEL_BOTH_SIDES
            transferSpec != null -> VisualMathKind.TRANSFER_ARROW
            lower.contains("uji") || lower.contains("validasi") || lower.contains("substitusi") -> VisualMathKind.SUBSTITUTE_CHECK
            else -> VisualMathKind.EQUATION_FOCUS
        }

        val transferBadge = transferSpec?.opBadge ?: when {
            lower.contains("kuadrat") && lower.contains("akar") -> "² ↔ √"
            lower.contains("pindah ruas") -> "+ -> -"
            lower.contains("bagi kedua") -> "× -> ÷"
            else -> ""
        }

        return VisualMathStep(
            stepNumber = stepNumber,
            actionTitle = actionTitle.take(48),
            equations = equations.take(4),
            shortNote = shortNote,
            fullProseNote = fullProse,
            visualKind = kind,
            transferBadge = transferBadge,
            transferSpec = transferSpec,
            cancelTokens = cancelPair,
            domainCheck = domainSpec
        )
    }

    private fun extractEquations(body: String): List<String> {
        val result = linkedSetOf<String>()
        body.lines().map { it.trim() }.forEach { line ->
            val hasMathOp = line.contains("=") || line.contains(">=") || line.contains("<=") ||
                line.contains("≥") || line.contains("≤") || line.contains("=>") || line.contains("->")
            val isMostlyMath = hasMathOp && line.length <= 72 &&
                line.count { it.isLetter() } <= line.length * 0.62
            if (isMostlyMath && !line.endsWith("?")) {
                result.add(line)
            } else if (hasMathOp) {
                equationLineRegex.findAll(line).forEach { m ->
                    val seg = m.value.trim().trimEnd('.', ',', ';', ':')
                    if (seg.length in 3..68 && seg.any { it.isDigit() || it == 'x' || it == 'y' || it == 'u' }) {
                        result.add(seg)
                    }
                }
            }
        }
        return result.toList()
    }

    private fun shortenTakeaway(prose: String, hasEquation: Boolean): String {
        if (prose.isBlank()) return ""
        val firstSentence = prose.split(Regex("(?<=[.!?])\\s+")).firstOrNull()?.trim().orEmpty()
        val limit = if (hasEquation) 92 else 120
        return if (firstSentence.length <= limit) firstSentence
        else firstSentence.take(limit - 1).trimEnd() + "…"
    }

    private fun inferActionTitle(raw: String, stepNumber: Int): String {
        val lower = raw.lowercase()
        return when {
            lower.contains("domain") || lower.contains("syarat batas") -> "Kunci Syarat Batas"
            lower.contains("kuadratkan") -> "Kuadratkan Kedua Ruas"
            lower.contains("pindah") -> "Pindah Ruas & Kelompokkan"
            lower.contains("faktor") -> "Faktorkan Bentuk Kuadrat"
            lower.contains("uji") || lower.contains("validasi") || lower.contains("extraneous") -> "Uji & Saring Akar Palsu"
            lower.contains("substitusi") -> "Substitusi Nilai"
            lower.contains("bagi") -> "Bagi Kedua Ruas"
            lower.contains("kali") -> "Kalikan Kedua Ruas"
            lower.contains("turun") || lower.contains("derivative") -> "Turunkan Fungsi"
            lower.contains("integral") -> "Hitung Integral"
            else -> "Langkah $stepNumber"
        }
    }

    private fun detectCancelTokens(lower: String, equations: List<String>): Pair<String, String>? {
        if (lower.contains("akar") && lower.contains("kuadrat") &&
            (lower.contains("meniadakan") || lower.contains("hilangkan") || lower.contains("kuadratkan kedua ruas"))
        ) {
            return "√(...)" to "( )²"
        }
        if (lower.contains("coret") || lower.contains("saling meniadakan") || lower.contains("cancel")) {
            val eq = equations.firstOrNull().orEmpty()
            if (eq.contains("/")) {
                return "Pembilang" to "Penyebut"
            }
            return "Ruas Kiri" to "Ruas Kanan"
        }
        if (lower.contains("bagi kedua ruas")) {
            val divisor = Regex("bagi(?:lah)?\\s+kedua\\s+ruas\\s+(?:dengan\\s+)?(-?\\d+|[a-z])").find(lower)
                ?.groupValues?.get(1) ?: "k"
            return "÷ $divisor" to "÷ $divisor"
        }
        return null
    }

    private fun detectTransferSpec(lower: String, equations: List<String>): TransferVisualSpec? {
        val mentionsMove = lower.contains("pindah") || lower.contains("kurangi kedua ruas") ||
            lower.contains("tambahkan kedua ruas") || lower.contains("isolasi")
        val targetEq = equations.firstOrNull { it.contains("=") && !it.contains(">=") && !it.contains("<=") }
        if (!mentionsMove && !(lower.contains("linear") && targetEq != null)) return null
        if (targetEq == null) {
            return if (mentionsMove) {
                TransferVisualSpec("Ruas Kiri", "Ruas Kanan", "suku", "+ -> -")
            } else null
        }

        val cleanEq = targetEq.substringBefore("=>").substringBefore("->").trim()
        val parts = cleanEq.split("=")
        if (parts.size != 2) return null
        val lhs = parts[0].trim()
        val rhs = parts[1].trim()

        val plusMatch = Regex("\\+\\s*(\\d+(?:\\.\\d+)?|[a-z])$").find(lhs)
        if (plusMatch != null) {
            val term = plusMatch.groupValues[1]
            return TransferVisualSpec(lhs, rhs, "+$term", "+ -> -")
        }
        val minusMatch = Regex("-\\s*(\\d+(?:\\.\\d+)?|[a-z])$").find(lhs)
        if (minusMatch != null) {
            val term = minusMatch.groupValues[1]
            return TransferVisualSpec(lhs, rhs, "-$term", "- -> +")
        }
        val coeffMatch = Regex("^(-?\\d+)\\s*[a-zA-Z]$").find(lhs)
        if (coeffMatch != null && rhs.isNotBlank()) {
            val c = coeffMatch.groupValues[1]
            return TransferVisualSpec(lhs, rhs, "×$c", "× -> ÷")
        }
        return if (mentionsMove) {
            TransferVisualSpec(lhs.take(18), rhs.take(18), "suku", "Pindah Ruas")
        } else null
    }

    private fun extractDomainSpec(body: String, equations: List<String>): DomainVisualSpec? {
        val boundEq = equations.firstOrNull { it.contains(">=") || it.contains("≥") || it.contains("<=") || it.contains("≤") || it.contains("> 0") }
            ?: Regex("[a-z]\\s*(?:>=|≥|<=|≤|>)\\s*-?\\d+(?:\\.\\d+)?").find(body)?.value
        val validMatch = Regex("x\\s*=\\s*(-?\\d+(?:\\.\\d+)?)[^\\n,;]{0,22}(?<!tidak\\s)\\b(?:valid|memenuhi)\\b", RegexOption.IGNORE_CASE).find(body)
            ?: Regex("(?<!tidak\\s)\\b(?:valid|memenuhi)\\b[^\\n,;)]{0,20}x\\s*=\\s*(-?\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE).find(body)
        val rejMatch = Regex("x\\s*=\\s*(-?\\d+(?:\\.\\d+)?)[^\\n,;]{0,22}\\b(?:gagal|extraneous|palsu|salah|tidak memenuhi)\\b", RegexOption.IGNORE_CASE).find(body)
            ?: Regex("\\b(?:gagal|extraneous|palsu|salah|tidak memenuhi)\\b[^\\n,;)]{0,20}x\\s*=\\s*(-?\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE).find(body)

        if (boundEq == null && validMatch == null && rejMatch == null) return null

        val dirRight = boundEq == null || !(boundEq.contains("<=") || boundEq.contains("≤"))
        val boundNum = boundEq?.let { numberInExprRegex.findAll(it).lastOrNull()?.value?.toDoubleOrNull() } ?: 0.0
        val validNum = validMatch?.groupValues?.get(1)?.toDoubleOrNull()
        val rejNum = rejMatch?.groupValues?.get(1)?.toDoubleOrNull()

        return DomainVisualSpec(
            boundText = boundEq ?: if (dirRight) "x ≥ 0" else "x ≤ 0",
            validValue = validNum?.let { "x = ${formatCleanNum(it)}" }.orEmpty(),
            rejectedValue = rejNum?.let { "x = ${formatCleanNum(it)}" }.orEmpty(),
            boundValue = boundNum,
            validNum = validNum,
            rejectedNum = rejNum,
            directionRight = dirRight
        )
    }

    private fun formatCleanNum(v: Double): String =
        if (v == v.toInt().toDouble()) v.toInt().toString() else v.toString()
}
