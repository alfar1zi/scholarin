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
        't' to 'ᵗ', 'T' to 'ᵀ', 'a' to 'ᵃ', 'b' to 'ᵇ', 'c' to 'ᶜ'
    )

    private val subMap = mapOf(
        '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
        '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
        '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍', ')' to '₎',
        'a' to 'ₐ', 'e' to 'ₑ', 'h' to 'ₕ', 'i' to 'ᵢ', 'j' to 'ⱼ',
        'k' to 'ₖ', 'l' to 'ₗ', 'm' to 'ₘ', 'n' to 'ₙ', 'o' to 'ₒ',
        'p' to 'ₚ', 'r' to 'ᵣ', 's' to 'ₛ', 't' to 'ₜ', 'u' to 'ᵤ',
        'v' to 'ᵥ', 'x' to 'ₓ'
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

        // 1. Roots: handle nested sqrt(...) cleanly by replacing prefix "sqrt(" -> "√("
        s = s.replace(Regex("(?i)\\bsqrt\\("), "√(")
        s = s.replace(Regex("(?i)\\bsqrt\\s+([a-zA-Z0-9]+)"), "√$1")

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
        // Only treat ~ as logical negation on single logic variables (~P, ~Q, ~(P)), NEVER on "~Band 7" or "~N(0,1)"!
        s = s.replace(Regex("(?<![a-zA-Z0-9])~([PQpq]\\b|\\()"), "¬$1")

        // 3. Common math, physics & engineering Greek symbols (safe against hyphenated Indonesian like "nilai-mu" and English prose "for all")
        s = s.replace(Regex("(?i)\\binfinity\\b"), "∞")
        s = s.replace(Regex("\\bpi\\b"), "π")
        s = s.replace(Regex("\\btheta\\b", RegexOption.IGNORE_CASE), "θ")
        s = s.replace(Regex("\\blambda\\b", RegexOption.IGNORE_CASE), "λ")
        s = s.replace(Regex("\\bSigma\\b"), "Σ")
        s = s.replace(Regex("\\bsigma\\b"), "σ")
        s = s.replace(Regex("\\bkappa\\b", RegexOption.IGNORE_CASE), "κ")
        s = s.replace(Regex("\\bomega\\b", RegexOption.IGNORE_CASE), "ω")
        s = s.replace(Regex("\\balpha\\b", RegexOption.IGNORE_CASE), "α")
        s = s.replace(Regex("\\bbeta\\b", RegexOption.IGNORE_CASE), "β")
        s = s.replace(Regex("\\bgamma\\b", RegexOption.IGNORE_CASE), "γ")
        s = s.replace(Regex("\\bDelta\\b"), "Δ")
        s = s.replace(Regex("(?<!-)\\bmu\\b"), "μ")
        s = s.replace(Regex("\\bOhm\\b"), "Ω")
        s = s.replace(Regex("\\buF\\b"), "μF")
        s = s.replace(Regex("\\buJ\\b"), "μJ")
        s = s.replace(Regex("\\bSum\\b"), "∑")
        s = s.replace(Regex("\\bProd\\b"), "∏")
        s = s.replace(Regex("\\bforall\\b", RegexOption.IGNORE_CASE), "∀")

        // 4. Multiplication sign BEFORE superscripts/subscripts so "x_1 * x_2" and "A*v" format cleanly without corrupting "x* adalah"
        s = s.replace(Regex("(?<=[0-9)a-zA-ZπλσθωΔΣ])\\s*\\*\\s*(?=[0-9(√a-zA-ZπλσθωΔΣ](?![a-z]{3,}))"), " × ")

        // 5. Parenthesized exponents first: ^(n - 1), ^(-2), ^(2x)
        s = Regex("\\^\\(([^()]{1,10})\\)").replace(s) { m ->
            val inner = m.groupValues[1]
            toSuperscriptOrNull(inner) ?: "^($inner)"
        }
        // Simple exponents with strict word boundary so 2^10000 and x^2y are NOT partially corrupted
        s = Regex("\\^(-?[0-9]{1,4}|[a-zA-Z+])(?![0-9a-zA-Z])").replace(s) { m ->
            val inner = m.groupValues[1]
            toSuperscriptOrNull(inner) ?: "^$inner"
        }

        // 6. Subscripts on math variables / Greek symbols / log bases: x_1, a_n, lambda_i, kappa_2, log_2
        s = Regex("(?<=(?:\\blog|\\blim|\\b[a-zA-Z]|[λσσκωαβγμΔΣ]))_([0-9a-zA-Z]{1,3})(?![0-9a-zA-Z_])").replace(s) { m ->
            val inner = m.groupValues[1]
            toSubscriptOrNull(inner) ?: "_$inner"
        }

        // 7. Degree shorthand when followed by space/punctuation ("sin(30 deg)")
        s = s.replace(Regex("(?<=\\d)\\s*deg\\b", RegexOption.IGNORE_CASE), "°")

        return s
    }
}
