package com.lockin.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lockin.app.domain.MathSymbolFormatter
import com.lockin.app.ui.theme.LockInColors

private val StabiloYellow = Color(0xFFFFEC99)
private val StabiloInk = Color(0xFF1F261F)

/**
 * Formats mathematical strings according to the user's chosen visual mode (Symbol vs Text)
 * and optionally applies a warm yellow Stabilo highlighter pen ONLY to matching query spans.
 */
fun buildHighlightedMathText(
    raw: String,
    symbolMode: Boolean,
    highlightQuery: String = ""
): AnnotatedString {
    val display = MathSymbolFormatter.format(raw, symbolMode)
    val q = highlightQuery.trim()
    if (q.isBlank()) return AnnotatedString(display)
    val lowerDisplay = display.lowercase()
    val lowerQ = q.lowercase()
    return buildAnnotatedString {
        append(display)
        var startIdx = 0
        while (startIdx < lowerDisplay.length) {
            val found = lowerDisplay.indexOf(lowerQ, startIdx)
            if (found < 0) break
            addStyle(
                style = SpanStyle(
                    background = StabiloYellow,
                    color = StabiloInk,
                    fontWeight = FontWeight.Bold
                ),
                start = found,
                end = found + lowerQ.length
            )
            startIdx = found + lowerQ.length
        }
    }
}

@Composable
fun MathRichText(
    text: String,
    symbolMode: Boolean,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = LockInColors.Ink,
    fontWeight: FontWeight? = null,
    highlightQuery: String = "",
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val annotated = remember(text, symbolMode, highlightQuery) {
        buildHighlightedMathText(text, symbolMode, highlightQuery)
    }
    Text(
        text = annotated,
        modifier = modifier,
        style = style,
        color = color,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = overflow
    )
}

/**
 * Compact 1-tap toggle between Symbol mode (√, x², ≥) and Plain Text mode (sqrt, x^2, >=).
 */
@Composable
fun MathModeTogglePill(
    symbolMode: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(LockInColors.SurfaceAlt)
            .border(1.dp, LockInColors.Border, RoundedCornerShape(999.dp))
            .clickable { onToggle(!symbolMode) }
            .padding(horizontal = 9.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (symbolMode) "Simbol (√, x²)" else "Teks (sqrt, x^2)",
            style = MaterialTheme.typography.labelSmall,
            color = LockInColors.AccentHi,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
