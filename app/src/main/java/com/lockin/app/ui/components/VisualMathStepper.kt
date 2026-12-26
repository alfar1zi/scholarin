package com.lockin.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lockin.app.domain.DomainVisualSpec
import com.lockin.app.domain.TransferVisualSpec
import com.lockin.app.domain.VisualMathKind
import com.lockin.app.domain.VisualMathStep
import com.lockin.app.domain.VisualMathStepParser
import com.lockin.app.ui.theme.LockInColors

/**
 * Photomath / Brilliant-inspired Visual Math Stepper:
 * turns dense paragraph derivations into scannable visual cards featuring
 * term-transfer arc arrows, diagonal cancellation slashes, domain number lines,
 * and interactive step-by-step scrubbing.
 */
@Composable
fun VisualMathStepper(
    steps: List<String>,
    symbolMode: Boolean,
    firstPrincipleHint: String = "",
    initiallyExpandedAll: Boolean = false,
    modifier: Modifier = Modifier
) {
    val parsed = remember(steps) { VisualMathStepParser.parseSteps(steps) }
    if (parsed.isEmpty()) return

    val haptic = LocalHapticFeedback.current
    var showAll by remember(initiallyExpandedAll, steps) { mutableStateOf(initiallyExpandedAll || parsed.size <= 1) }
    var activeIdx by remember(steps) { mutableIntStateOf(0) }
    val safeIdx = activeIdx.coerceIn(0, parsed.lastIndex)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Header row: label + mode toggle (Per Langkah vs Semua)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pembahasan Visual (${parsed.size} langkah)",
                style = MaterialTheme.typography.titleSmall,
                color = LockInColors.Ink,
                fontWeight = FontWeight.Bold
            )
            if (parsed.size > 1) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(LockInColors.SurfaceAlt)
                        .border(0.75.dp, LockInColors.Hairline, RoundedCornerShape(999.dp))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(false to "Langkah", true to "Semua").forEach { (isAll, label) ->
                        val active = showAll == isAll
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) LockInColors.SurfacePure else Color.Transparent)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showAll = isAll
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) LockInColors.AccentHi else LockInColors.Muted,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        if (firstPrincipleHint.isNotBlank() && !showAll && safeIdx == 0) {
            Text(
                text = firstPrincipleHint.split(Regex("(?<=[.!?])\\s+")).firstOrNull().orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = LockInColors.AccentHi,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LockInColors.AccentBg.copy(alpha = 0.72f))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        if (showAll) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                parsed.forEach { step ->
                    VisualMathStepCard(step = step, symbolMode = symbolMode)
                }
            }
        } else {
            // Interactive step dots progress strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                parsed.forEachIndexed { idx, _ ->
                    val reached = idx <= safeIdx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (reached) LockInColors.Accent else LockInColors.SurfaceAlt)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                activeIdx = idx
                            }
                    )
                }
            }

            AnimatedContent(
                targetState = parsed[safeIdx],
                transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(110)) },
                label = "visualMathStep"
            ) { step ->
                VisualMathStepCard(step = step, symbolMode = symbolMode)
            }

            // Playback scrubber bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassButton(
                    onClick = {
                        if (safeIdx > 0) activeIdx = safeIdx - 1
                    },
                    enabled = safeIdx > 0,
                    compact = true
                ) {
                    Text("< Prev", style = MaterialTheme.typography.labelMedium, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    text = "Langkah ${safeIdx + 1} / ${parsed.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = LockInColors.Muted,
                    fontWeight = FontWeight.SemiBold
                )
                LiquidGlassButton(
                    onClick = {
                        if (safeIdx < parsed.lastIndex) activeIdx = safeIdx + 1
                    },
                    enabled = safeIdx < parsed.lastIndex,
                    compact = true
                ) {
                    Text(
                        text = if (safeIdx < parsed.lastIndex) "Lanjut >" else "Selesai",
                        style = MaterialTheme.typography.labelMedium,
                        color = LockInColors.AccentHi,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun VisualMathStepCard(
    step: VisualMathStep,
    symbolMode: Boolean
) {
    var expandedDetail by remember(step.stepNumber, step.actionTitle) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LockInColors.Bg)
            .border(1.dp, LockInColors.Hairline, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Number circle + crisp action title + optional transfer badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(LockInColors.Accent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${step.stepNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = LockInColors.OnAccent,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = step.actionTitle,
                style = MaterialTheme.typography.titleSmall,
                color = LockInColors.Ink,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (step.transferBadge.isNotBlank()) {
                StatusPill(
                    text = step.transferBadge,
                    fg = LockInColors.AccentHi,
                    bg = LockInColors.AccentBg
                )
            }
        }

        // Custom Canvas Visual Diagrams (Photomath / Brilliant style)
        when (step.visualKind) {
            VisualMathKind.TRANSFER_ARROW -> {
                step.transferSpec?.let { spec ->
                    TermTransferDiagram(spec = spec, symbolMode = symbolMode)
                }
            }
            VisualMathKind.CANCEL_BOTH_SIDES -> {
                step.cancelTokens?.let { (leftTok, rightTok) ->
                    CancelBothSidesDiagram(leftToken = leftTok, rightToken = rightTok)
                }
            }
            VisualMathKind.DOMAIN_NUMBER_LINE -> {
                step.domainCheck?.let { dom ->
                    DomainNumberLineDiagram(spec = dom, symbolMode = symbolMode)
                }
            }
            else -> {}
        }

        // Highlighted equation cards
        if (step.equations.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                step.equations.forEach { eq ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LockInColors.SurfacePure)
                            .border(0.9.dp, LockInColors.Accent.copy(alpha = 0.20f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        MathRichText(
                            text = eq,
                            symbolMode = symbolMode,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = LockInColors.AccentHi
                        )
                    }
                }
            }
        }

        // Concise 1-line takeaway + optional "Detail" disclosure
        if (step.shortNote.isNotBlank()) {
            val hasMore = step.fullProseNote.length > step.shortNote.length + 6
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    MathRichText(
                        text = if (expandedDetail) step.fullProseNote else step.shortNote,
                        symbolMode = symbolMode,
                        style = MaterialTheme.typography.bodySmall,
                        color = LockInColors.Muted,
                        modifier = Modifier.weight(1f)
                    )
                    if (hasMore) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (expandedDetail) "Tutup" else "Detail",
                            style = MaterialTheme.typography.labelSmall,
                            color = LockInColors.Accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { expandedDetail = !expandedDetail }
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = false,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {}
    }
}

/**
 * Curved Bezier arc arrow jumping from LHS -> RHS across '=' with floating operation flip pill.
 */
@Composable
private fun TermTransferDiagram(
    spec: TransferVisualSpec,
    symbolMode: Boolean
) {
    var drawTrigger by remember(spec) { mutableStateOf(false) }
    LaunchedEffect(spec) { drawTrigger = true }
    val prog by animateFloatAsState(
        targetValue = if (drawTrigger) 1f else 0f,
        animationSpec = tween(520, easing = EmilEaseOut),
        label = "transferArc"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LockInColors.SurfacePure)
            .border(0.75.dp, LockInColors.Hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Arc arrow jumping over '='
        Box(modifier = Modifier.fillMaxWidth().height(34.dp), contentAlignment = Alignment.TopCenter) {
            Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                val startX = size.width * 0.24f
                val endX = size.width * 0.76f
                val baseY = size.height * 0.90f
                val ctrlY = size.height * 0.08f
                val fullPath = Path().apply {
                    moveTo(startX, baseY)
                    quadraticTo(size.width * 0.50f, ctrlY, endX, baseY)
                }
                val pm = PathMeasure()
                pm.setPath(fullPath, false)
                val seg = Path()
                pm.getSegment(0f, pm.length * prog, seg, true)
                drawPath(
                    path = seg,
                    color = LockInColors.Accent,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                if (prog > 0.9f) {
                    val tip = Offset(endX, baseY)
                    drawLine(LockInColors.Accent, tip, Offset(tip.x - 9.dp.toPx(), tip.y - 3.dp.toPx()), 2.5.dp.toPx(), StrokeCap.Round)
                    drawLine(LockInColors.Accent, tip, Offset(tip.x - 3.dp.toPx(), tip.y - 10.dp.toPx()), 2.5.dp.toPx(), StrokeCap.Round)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(LockInColors.AccentBg)
                    .border(0.75.dp, LockInColors.Accent.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${spec.movedTerm}  (${spec.opBadge})",
                    style = MaterialTheme.typography.labelSmall,
                    color = LockInColors.AccentHi,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(LockInColors.UrgentBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                MathRichText(spec.lhsText, symbolMode, style = MaterialTheme.typography.labelMedium, color = LockInColors.Urgent, fontWeight = FontWeight.SemiBold)
            }
            Text("=", style = MaterialTheme.typography.titleMedium, color = LockInColors.Muted, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(LockInColors.GoodBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                MathRichText(spec.rhsText, symbolMode, style = MaterialTheme.typography.labelMedium, color = LockInColors.Good, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * Animated diagonal slash cancellation pill showing left & right terms canceling out.
 */
@Composable
private fun CancelBothSidesDiagram(
    leftToken: String,
    rightToken: String
) {
    var drawTrigger by remember(leftToken, rightToken) { mutableStateOf(false) }
    LaunchedEffect(leftToken, rightToken) { drawTrigger = true }
    val slashProg by animateFloatAsState(
        targetValue = if (drawTrigger) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "cancelSlash"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LockInColors.SurfacePure)
            .border(0.75.dp, LockInColors.Hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SlashedCancelPill(label = leftToken, progress = slashProg)
        Spacer(Modifier.width(10.dp))
        Text("saling coret", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(10.dp))
        SlashedCancelPill(label = rightToken, progress = slashProg)
    }
}

@Composable
private fun SlashedCancelPill(label: String, progress: Float) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(LockInColors.UrgentBg.copy(alpha = 0.78f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = LockInColors.Urgent,
            fontWeight = FontWeight.Bold,
            textDecoration = TextDecoration.None
        )
        Canvas(modifier = Modifier.matchParentSize()) {
            val endX = size.width * progress
            val endY = size.height * (1f - progress)
            drawLine(
                color = LockInColors.Urgent,
                start = Offset(0f, size.height),
                end = Offset(endX, endY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Clean horizontal number line showing valid domain ray (shaded Sage),
 * valid candidate (green check), and extraneous rejected root (red cross).
 */
@Composable
private fun DomainNumberLineDiagram(
    spec: DomainVisualSpec,
    symbolMode: Boolean
) {
    var drawTrigger by remember(spec) { mutableStateOf(false) }
    LaunchedEffect(spec) { drawTrigger = true }
    val prog by animateFloatAsState(
        targetValue = if (drawTrigger) 1f else 0f,
        animationSpec = tween(460, easing = EmilEaseOut),
        label = "domainRay"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LockInColors.SurfacePure)
            .border(0.75.dp, LockInColors.Hairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Garis Batas Valid", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted, fontWeight = FontWeight.SemiBold)
            MathRichText(spec.boundText, symbolMode, style = MaterialTheme.typography.labelSmall, color = LockInColors.AccentHi, fontWeight = FontWeight.Bold)
        }

        Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
            val y = size.height * 0.55f
            val pad = 16.dp.toPx()
            val leftX = pad
            val rightX = size.width - pad
            val boundX = size.width * 0.45f

            // Full muted axis
            drawLine(LockInColors.Hairline, Offset(leftX, y), Offset(rightX, y), 3.dp.toPx(), StrokeCap.Round)

            // Valid shaded ray
            val rayEnd = if (spec.directionRight) boundX + (rightX - boundX) * prog else boundX - (boundX - leftX) * prog
            drawLine(LockInColors.Accent, Offset(boundX, y), Offset(rayEnd, y), 6.dp.toPx(), StrokeCap.Round)

            // Boundary circle
            drawCircle(LockInColors.SurfacePure, radius = 6.dp.toPx(), center = Offset(boundX, y))
            drawCircle(LockInColors.Accent, radius = 6.dp.toPx(), center = Offset(boundX, y), style = Stroke(2.2.dp.toPx()))

            // Rejected root pin (left side when ray goes right)
            if (spec.rejectedNum != null) {
                val rejX = if (spec.directionRight) size.width * 0.22f else size.width * 0.76f
                drawCircle(LockInColors.Urgent, radius = 4.5.dp.toPx(), center = Offset(rejX, y))
            }
            // Valid root pin (inside ray)
            if (spec.validNum != null) {
                val valX = if (spec.directionRight) size.width * 0.74f else size.width * 0.24f
                drawCircle(LockInColors.Good, radius = 5.dp.toPx(), center = Offset(valX, y))
            }
        }

        if (spec.rejectedValue.isNotBlank() || spec.validValue.isNotBlank()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (spec.rejectedValue.isNotBlank()) {
                    StatusPill("× ${spec.rejectedValue} (palsu)", fg = LockInColors.Urgent, bg = LockInColors.UrgentBg)
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (spec.validValue.isNotBlank()) {
                    StatusPill("✓ ${spec.validValue} (sah)", fg = LockInColors.Good, bg = LockInColors.GoodBg)
                }
            }
        }
    }
}
