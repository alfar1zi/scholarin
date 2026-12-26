package com.lockin.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lockin.app.R
import com.lockin.app.ui.theme.LockInColors
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class CelebrationTrigger(
    val id: Long = System.nanoTime(),
    val title: String,
    val subtitle: String,
    val badgeText: String = "Mantap!",
    val isGrand: Boolean = true
)

private data class ConfettiParticle(
    val startXFrac: Float,
    val vx: Float,
    val vy: Float,
    val gravity: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val sizeDp: Float,
    val rotSpeed: Float,
    val initialAngle: Float,
    val color: Color,
    val isCircle: Boolean
)

private val ConfettiPalette = listOf(
    Color(0xFF4A6B5D), // Deep Calm Sage
    Color(0xFFDFB44A), // Sunlit Gold
    Color(0xFF5C869C), // Slate Blue
    Color(0xFFD47A6A), // Warm Coral
    Color(0xFF84B39D), // Soft Mint
    Color(0xFFEBD399)  // Butter Cream
)

/**
 * Pure Compose Canvas confetti & celebration toast overlay.
 * Zero external dependencies, smooth 60fps withFrameNanos physics, haptic punctuation,
 * tap-to-dismiss, and automatic cleanup after 3.2 seconds.
 */
@Composable
fun ScholarinConfettiOverlay(
    trigger: CelebrationTrigger?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var elapsedMs by remember(trigger?.id) { mutableLongStateOf(0L) }

    val particles = remember(trigger?.id) {
        if (trigger == null) emptyList()
        else {
            val rng = Random(trigger.id)
            val count = if (trigger.isGrand) 65 else 28
            List(count) { i ->
                val spread = (rng.nextFloat() - 0.5f) * 2f
                ConfettiParticle(
                    startXFrac = 0.5f + (rng.nextFloat() - 0.5f) * 0.25f,
                    vx = spread * (260f + rng.nextFloat() * 340f),
                    vy = -(520f + rng.nextFloat() * 520f),
                    gravity = 920f + rng.nextFloat() * 380f,
                    swayAmp = 18f + rng.nextFloat() * 34f,
                    swayFreq = 2.5f + rng.nextFloat() * 3.5f,
                    sizeDp = if (i % 3 == 0) 9f else 7f + rng.nextFloat() * 4f,
                    rotSpeed = (rng.nextFloat() - 0.5f) * 420f,
                    initialAngle = rng.nextFloat() * 360f,
                    color = ConfettiPalette[i % ConfettiPalette.size],
                    isCircle = i % 4 == 0
                )
            }
        }
    }

    LaunchedEffect(trigger?.id) {
        if (trigger == null) return@LaunchedEffect
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val startNanos = withFrameNanos { it }
        while (elapsedMs < 3200L) {
            withFrameNanos { now ->
                elapsedMs = (now - startNanos) / 1_000_000L
            }
        }
        onDismiss()
    }

    // Safety fallback auto-dismiss in case animation clock pauses
    LaunchedEffect(trigger?.id) {
        if (trigger != null) {
            delay(3600L)
            onDismiss()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (trigger != null && particles.isNotEmpty()) {
            val t = (elapsedMs / 1000f).coerceIn(0f, 3.2f)
            val fadeAlpha = if (t > 2.4f) ((3.2f - t) / 0.8f).coerceIn(0f, 1f) else 1f
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            ) {
                val originY = size.height * 0.28f
                val density = this.density
                particles.forEach { p ->
                    val x = size.width * p.startXFrac + p.vx * t * 0.88f + sin(t * p.swayFreq + p.initialAngle) * p.swayAmp
                    val y = originY + p.vy * t + 0.5f * p.gravity * t * t
                    if (y < -40f || y > size.height + 40f) return@forEach
                    val sz = p.sizeDp * density
                    val angle = p.initialAngle + p.rotSpeed * t
                    val wobble = (0.35f + 0.65f * kotlin.math.abs(cos(t * 5.2f + p.initialAngle)))
                    val c = p.color.copy(alpha = fadeAlpha)
                    rotate(degrees = angle, pivot = Offset(x, y)) {
                        if (p.isCircle) {
                            drawCircle(color = c, radius = sz * 0.45f, center = Offset(x, y))
                        } else {
                            drawRect(
                                color = c,
                                topLeft = Offset(x - sz * 0.5f, y - sz * 0.28f * wobble),
                                size = Size(sz, sz * 0.56f * wobble)
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = trigger != null,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.86f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f)
            ),
            exit = fadeOut(tween(240)) + scaleOut(targetScale = 0.92f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 84.dp, start = 24.dp, end = 24.dp)
        ) {
            trigger?.let { tr ->
                val shape = RoundedCornerShape(22.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 16.dp,
                            shape = shape,
                            ambientColor = LockInColors.Accent.copy(alpha = 0.24f),
                            spotColor = LockInColors.Accent.copy(alpha = 0.28f)
                        )
                        .clip(shape)
                        .background(LockInColors.SurfacePure.copy(alpha = 0.97f))
                        .border(1.2.dp, LockInColors.Accent.copy(alpha = 0.35f), shape)
                        .clickable { onDismiss() }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(LockInColors.AccentBg),
                        contentAlignment = Alignment.Center
                    ) {
                        PhosphorIcon(R.drawable.ic_sparkles, tint = LockInColors.AccentHi, size = 22.dp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        StatusPill(
                            text = tr.badgeText,
                            fg = LockInColors.Good,
                            bg = LockInColors.GoodBg
                        )
                        Text(
                            text = tr.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = LockInColors.Ink,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Start
                        )
                        if (tr.subtitle.isNotBlank()) {
                            Text(
                                text = tr.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = LockInColors.Muted
                            )
                        }
                    }
                }
            }
        }
    }
}
