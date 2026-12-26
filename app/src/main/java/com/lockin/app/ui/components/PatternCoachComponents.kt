package com.lockin.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lockin.app.R
import com.lockin.app.domain.PatternChunkBlueprint
import com.lockin.app.domain.PatternChunkEvaluation
import com.lockin.app.domain.StemMicroCheckpoint
import com.lockin.app.domain.SubPatternMasteryState
import com.lockin.app.ui.theme.LockInColors

@Composable
fun QuietChip(
    label: String,
    active: Boolean,
    hasDisclosure: Boolean = false,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(50)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "chipPressScale"
    )
    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .defaultMinSize(minHeight = 34.dp)
            .clip(shape)
            .background(if (active) LockInColors.AccentBg else LockInColors.SurfaceAlt)
            .border(
                0.75.dp,
                if (active) LockInColors.Accent.copy(alpha = 0.25f) else LockInColors.Hairline,
                shape
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) LockInColors.AccentHi else LockInColors.Muted,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
        if (hasDisclosure) {
            PhosphorIcon(
                resId = R.drawable.ic_caret_right,
                tint = if (active) LockInColors.AccentHi else LockInColors.Subtle,
                size = 12.dp
            )
        }
    }
}

@Composable
fun PatternChunkStrip(
    chunks: List<PatternChunkBlueprint>,
    selectedChunkId: String,
    masteryById: Map<String, SubPatternMasteryState>,
    onSelect: (PatternChunkBlueprint) -> Unit,
    onJumpWeakest: (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pecahan Pola Bertahap",
                style = MaterialTheme.typography.labelMedium,
                color = LockInColors.AccentHi,
                fontWeight = FontWeight.SemiBold
            )
            if (onJumpWeakest != null) {
                Text(
                    text = "Lompat ke Terlemah",
                    style = MaterialTheme.typography.labelSmall,
                    color = LockInColors.Accent,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(LockInColors.AccentBg)
                        .clickable { onJumpWeakest() }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            chunks.forEach { ch ->
                val active = ch.chunkId == selectedChunkId
                val st = masteryById[ch.chunkId]
                val pct = st?.masteryPercent ?: 0
                val isStuck = st?.status == "STUCK"
                val isStrong = st?.status == "KUAT"
                val bg = when {
                    active -> LockInColors.Accent
                    isStuck -> LockInColors.UrgentBg
                    isStrong -> LockInColors.GoodBg
                    else -> LockInColors.SurfaceAlt
                }
                val fg = when {
                    active -> LockInColors.OnAccent
                    isStuck -> LockInColors.Urgent
                    isStrong -> LockInColors.Good
                    else -> LockInColors.Ink
                }
                val badge = when {
                    isStrong -> " ✓"
                    isStuck -> " !"
                    (st?.attempts ?: 0) > 0 -> " $pct%"
                    else -> ""
                }
                val pillShape = RoundedCornerShape(999.dp)
                val haptic = LocalHapticFeedback.current
                val chInteraction = remember { MutableInteractionSource() }
                val chPressed by chInteraction.collectIsPressedAsState()
                val chScale by animateFloatAsState(
                    targetValue = if (chPressed) 0.94f else 1f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
                    label = "chunkScale"
                )
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = chScale
                            scaleY = chScale
                        }
                        .clip(pillShape)
                        .background(bg)
                        .border(
                            0.75.dp,
                            if (active) LockInColors.Accent else LockInColors.Hairline,
                            pillShape
                        )
                        .clickable(
                            interactionSource = chInteraction,
                            indication = null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(ch)
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "${ch.shortLabel}$badge",
                        style = MaterialTheme.typography.labelMedium,
                        color = fg,
                        fontWeight = if (active || isStuck) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun PatternRecipeCard(
    chunk: PatternChunkBlueprint,
    masteryState: SubPatternMasteryState?,
    defaultExpanded: Boolean = true,
    onInsertStem: ((String) -> Unit)? = null
) {
    var expanded by remember(chunk.chunkId, defaultExpanded) { mutableStateOf(defaultExpanded) }
    var showExample by remember(chunk.chunkId) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(LockInColors.Bg)
            .border(0.75.dp, LockInColors.Hairline, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = chunk.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = LockInColors.Ink,
                    fontWeight = FontWeight.SemiBold
                )
                val statusLabel = masteryState?.let {
                    if (it.attempts == 0) "Belum dilatih · Target ${chunk.targetWordRange.first}-${chunk.targetWordRange.last} kata"
                    else "Penguasaan ${it.masteryPercent}% (${it.status}) · ${it.recommendedScaffold.label}"
                } ?: "Target ${chunk.targetWordRange.first}-${chunk.targetWordRange.last} kata"
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (masteryState?.status == "STUCK") LockInColors.Urgent else LockInColors.AccentHi
                )
            }
            val chevronRot by animateFloatAsState(
                targetValue = if (expanded) 90f else 0f,
                animationSpec = spring(dampingRatio = 0.76f, stiffness = 460f),
                label = "recipeChevron"
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (expanded) "Ringkas" else "Buka Pola",
                    style = MaterialTheme.typography.labelSmall,
                    color = LockInColors.Accent,
                    fontWeight = FontWeight.SemiBold
                )
                Box(modifier = Modifier.graphicsLayer { rotationZ = chevronRot }) {
                    PhosphorIcon(R.drawable.ic_caret_right, tint = LockInColors.Accent, size = 12.dp)
                }
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = chunk.whyThisPatternWorks,
                    style = MaterialTheme.typography.bodySmall,
                    color = LockInColors.Muted
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Rumus Langkah Pola:",
                        style = MaterialTheme.typography.labelMedium,
                        color = LockInColors.Ink,
                        fontWeight = FontWeight.SemiBold
                    )
                    chunk.formulaSteps.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodySmall,
                            color = LockInColors.Ink
                        )
                    }
                }

                if (chunk.sentenceStems.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = if (onInsertStem != null) "Frasa Pembuka (ketuk untuk sisipkan):" else "Frasa Pembuka Anti-Blank:",
                            style = MaterialTheme.typography.labelMedium,
                            color = LockInColors.AccentHi,
                            fontWeight = FontWeight.SemiBold
                        )
                        chunk.sentenceStems.forEach { stem ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(LockInColors.AccentBg)
                                    .then(
                                        if (onInsertStem != null) Modifier.clickable { onInsertStem(stem) } else Modifier
                                    )
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "\"$stem\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LockInColors.AccentHi
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showExample) "Sembunyikan Contoh & Jebakan" else "Lihat Contoh Bagus & Jebakan",
                        style = MaterialTheme.typography.labelSmall,
                        color = LockInColors.ShortBreak,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showExample = !showExample }
                            .padding(vertical = 2.dp)
                    )
                }

                AnimatedVisibility(visible = showExample) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(LockInColors.GoodBg)
                                .padding(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Contoh Acuan Band 7.5+:", style = MaterialTheme.typography.labelSmall, color = LockInColors.Good, fontWeight = FontWeight.Bold)
                                Text(chunk.exampleGood, style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                            }
                        }
                        if (chunk.classicTraps.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(LockInColors.UrgentBg)
                                    .padding(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Jebakan yang Harus Dihindari:", style = MaterialTheme.typography.labelSmall, color = LockInColors.Urgent, fontWeight = FontWeight.Bold)
                                    chunk.classicTraps.forEach { trap ->
                                        Text("• $trap", style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PatternChunkAuditCard(
    evaluation: PatternChunkEvaluation,
    hasNextChunk: Boolean,
    onNextChunk: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (evaluation.passed) LockInColors.GoodBg else LockInColors.AmberBg)
            .border(
                0.85.dp,
                if (evaluation.passed) LockInColors.Good.copy(alpha = 0.45f) else LockInColors.Amber.copy(alpha = 0.45f),
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (evaluation.passed) "Pola Terpenuhi · ${evaluation.scorePercent}%" else "Perlu Poles Pola · ${evaluation.scorePercent}%",
                style = MaterialTheme.typography.titleSmall,
                color = if (evaluation.passed) LockInColors.Good else LockInColors.Amber,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${evaluation.wordCount} kata",
                style = MaterialTheme.typography.labelSmall,
                color = LockInColors.Muted
            )
        }

        evaluation.slotChecks.forEach { slot ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = if (slot.passed) "✓" else "✕",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (slot.passed) LockInColors.Good else LockInColors.Urgent,
                    fontWeight = FontWeight.Bold
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(slot.label, style = MaterialTheme.typography.labelMedium, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                    Text(slot.detail, style = MaterialTheme.typography.bodySmall, color = LockInColors.Muted)
                }
            }
        }

        Text(
            text = "Rekomendasi Spesifik: ${evaluation.specificRecommendation}",
            style = MaterialTheme.typography.bodySmall,
            color = LockInColors.Ink,
            fontWeight = FontWeight.Medium
        )

        if (evaluation.beforeAfterUpgrade.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(LockInColors.Surface.copy(alpha = 0.85f))
                    .padding(10.dp)
            ) {
                Text(
                    text = evaluation.beforeAfterUpgrade,
                    style = MaterialTheme.typography.bodySmall,
                    color = LockInColors.Muted
                )
            }
        }

        if (hasNextChunk) {
            LiquidGlassButton(
                onClick = onNextChunk,
                compact = true,
                tint = LockInColors.AccentHi,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (evaluation.passed) "Lanjut ke Pecahan Berikutnya" else "Pindah ke Pecahan Berikutnya",
                    color = LockInColors.AccentHi,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun StemMicroCheckpointsCard(
    problemId: String,
    checkpoints: List<StemMicroCheckpoint>,
    symbolMode: Boolean,
    onStageAnswered: (StemMicroCheckpoint, Boolean) -> Unit
) {
    var selectedOptByStage by remember(problemId) { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var activeStageIdx by remember(problemId) { mutableStateOf(0) }
    val cp = checkpoints.getOrNull(activeStageIdx) ?: return
    val chosenIdx = selectedOptByStage[cp.stageNumber]
    val answeredCorrect = chosenIdx == cp.correctIndex

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(LockInColors.Bg)
            .border(0.75.dp, LockInColors.Accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = cp.title,
                style = MaterialTheme.typography.labelLarge,
                color = LockInColors.AccentHi,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                checkpoints.forEachIndexed { idx, item ->
                    val done = selectedOptByStage[item.stageNumber] == item.correctIndex
                    val sel = idx == activeStageIdx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) LockInColors.Accent else if (done) LockInColors.GoodBg else LockInColors.SurfaceAlt)
                            .clickable { activeStageIdx = idx }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (done) "T${item.stageNumber} ✓" else "T${item.stageNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sel) LockInColors.OnAccent else if (done) LockInColors.Good else LockInColors.Muted,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        MathRichText(
            text = cp.question,
            symbolMode = symbolMode,
            style = MaterialTheme.typography.bodySmall,
            color = LockInColors.Ink
        )

        cp.options.forEachIndexed { optIdx, optText ->
            val isChosen = chosenIdx == optIdx
            val isRight = optIdx == cp.correctIndex
            val bg = when {
                chosenIdx == null -> LockInColors.Surface
                isChosen && isRight -> LockInColors.GoodBg
                isChosen && !isRight -> LockInColors.UrgentBg
                isRight -> LockInColors.GoodBg.copy(alpha = 0.55f)
                else -> LockInColors.Surface
            }
            val borderCol = when {
                chosenIdx == null -> LockInColors.Hairline
                isChosen && isRight -> LockInColors.Good
                isChosen && !isRight -> LockInColors.Urgent
                else -> LockInColors.Hairline
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .border(0.75.dp, borderCol, RoundedCornerShape(10.dp))
                    .clickable(enabled = chosenIdx == null) {
                        selectedOptByStage = selectedOptByStage + (cp.stageNumber to optIdx)
                        onStageAnswered(cp, optIdx == cp.correctIndex)
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                MathRichText(
                    text = "${('A' + optIdx)}. $optText",
                    symbolMode = symbolMode,
                    style = MaterialTheme.typography.bodySmall,
                    color = LockInColors.Ink
                )
            }
        }

        if (chosenIdx != null) {
            Text(
                text = if (answeredCorrect) cp.whyCorrect else cp.whyTrapFails,
                style = MaterialTheme.typography.bodySmall,
                color = if (answeredCorrect) LockInColors.Good else LockInColors.Urgent,
                fontWeight = FontWeight.Medium
            )
            if (activeStageIdx < checkpoints.lastIndex) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Lanjut ke Tahap ${activeStageIdx + 2}",
                    style = MaterialTheme.typography.labelMedium,
                    color = LockInColors.AccentHi,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { activeStageIdx += 1 }
                        .padding(vertical = 2.dp)
                )
            }
        }
    }
}
