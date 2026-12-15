package com.lockin.app.domain

/**
 * Pure offline math typography formatter supporting two visual modes:
 * - SYMBOL mode (default): renders sqrt(x+18), x^2, x_1, >=, <=, !=, ->, =>, pi, Delta, mu, etc.
 *   into crisp mathematical symbols (√(x + 18), x², x₁, ≥, ≤, ≠, →, ⇒, π, Δ, μ) with Unicode
 *   superscripts/subscripts so formulas read like a clean printed textbook.
 * - TEXT mode: preserves plain ASCII keyboard-friendly math notation (sqrt(...), x^2, >=, ->)
 *   so learners can easily inspect exact typing syntax.
 *
 * NOTE: Never emits em-dash or en-dash anywhere.
 */
object MathSymbolFormatter {

    private val superMap = mapOf(
        '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
        '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
        '+' to '⁺', '-' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾',
        'n' to 'ⁿ', 'i' to 'ⁱ', 'x' to 'ˣ', 'y' to 'ʸ', 'k' to 'ᵏ',
        't' to 'ᵗ', 'a' to 'ᵃ', 'b' to 'ᵇ', 'c' to 'ᶜ'
    )

    private val subMap = mapOf(
        '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
        '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
        '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍', ')' to '₎',
        'a' to 'ₐ', 'e' to 'ₑ', 'i' to 'ᵢ', 'k' to 'ₖ', 'm' to 'ₘ',
        'n' to 'ₙ', 'o' to 'ₒ', 'p' to 'ₚ', 'r' to 'ᵣ', 's' to 'ₛ',
        't' to 'ₜ', 'x' to 'ₓ'
    )

    private fun toSuperscriptOrNull(raw: String): String? {
        if (raw.isEmpty()) return null
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            if (ch == ' ') continue
            val mapped = superMap[ch] ?: return null
            sb.append(mapped)
        }
        return sb.toString()
    }

    private fun toSubscriptOrNull(raw: String): String? {
        if (raw.isEmpty()) return null
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            if (ch == ' ') continue
            val mapped = subMap[ch] ?: return null
            sb.append(mapped)
        }
        return sb.toString()
    }

    fun format(raw: String, symbolMode: Boolean): String {
        if (!symbolMode) return raw
        var s = raw

        // 1. Roots: sqrt(...) -> √(...) and sqrt(num) -> √num for simple tokens
        s = s.replace(Regex("(?i)\\bsqrt\\(([^()]+)\\)"), "√($1)")
        s = s.replace(Regex("(?i)\\bsqrt\\s*([a-zA-Z0-9]+)"), "√$1")

        // 2. Logic & comparison operators
        s = s.replace("<=>", "⇔")
        s = s.replace("==>", "⇒")
        s = s.replace("=>", "⇒")
        s = s.replace("->", "→")
        s = s.replace(">=", "≥")
        s = s.replace("<=", "≤")
        s = s.replace("!=", "≠")
        s = s.replace("===", "≡")
        s = s.replace("+-", "±")
        s = s.replace(Regex("~([A-Za-z(])"), "¬$1")

        // 3. Common math & physics constants/symbols (strict word boundaries)
        s = s.replace(Regex("(?i)\\binfinity\\b"), "∞")
        s = s.replace(Regex("\\bpi\\b"), "π")
        s = s.replace(Regex("\\btheta\\b", RegexOption.IGNORE_CASE), "θ")
        s = s.replace(Regex("\\bDelta\\b"), "Δ")
        s = s.replace(Regex("\\bmu\\b"), "μ")
        s = s.replace(Regex("\\bOhm\\b"), "Ω")
        s = s.replace(Regex("\\buF\\b"), "μF")
        s = s.replace(Regex("\\buJ\\b"), "μJ")
        s = s.replace(Regex("\\bfor all\\b", RegexOption.IGNORE_CASE), "∀")

        // 4. Parenthesized exponents first: ^(n - 1), ^(-2), ^(2x)
        s = Regex("\\^\\(([^()]{1,10})\\)").replace(s) { m ->
            val inner = m.groupValues[1]
            toSuperscriptOrNull(inner) ?: "^($inner)"
        }
        // Simple exponents: ^2, ^3, ^-1, ^n, ^x, ^10
        s = Regex("\\^(-?[0-9a-zA-Z]{1,4})").replace(s) { m ->
            val inner = m.groupValues[1]
            toSuperscriptOrNull(inner) ?: "^$inner"
        }

        // 5. Subscripts on math variables / log bases: x_1, a_n, v_0, log_2, f_0, P_1, V_2, C_1, T_0
        s = Regex("(?<=\\b(?:log|lim|[a-zA-Z]))_([0-9a-zA-Z]{1,3})\\b").replace(s) { m ->
            val inner = m.groupValues[1]
            toSubscriptOrNull(inner) ?: "_$inner"
        }

        // 6. Multiplication sign between numbers / parentheses / variables ("2 * 3" -> "2 × 3")
        s = s.replace(Regex("(?<=[0-9)xXyYnNkKπ])\\s*\\*\\s*(?=[0-9(√a-zA-Zπ])"), " × ")

        // 7. Degree shorthand when followed by space/punctuation ("sin(30 deg)")
        s = s.replace(Regex("(?<=\\d)\\s*deg\\b", RegexOption.IGNORE_CASE), "°")

        return s
    }
}
