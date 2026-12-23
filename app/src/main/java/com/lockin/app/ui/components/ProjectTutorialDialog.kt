package com.lockin.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lockin.app.R
import com.lockin.app.data.model.ProjectMilestone
import com.lockin.app.domain.ProjectTutorialGuide
import com.lockin.app.ui.theme.LockInColors

/**
 * Full-screen Step-by-Step Engineering Project Build Guide with:
 * - Architecture overview & target lab relevance (Waymo / NVIDIA / ASML / Anduril)
 * - First-Principles math intuition rendered via MathRichText (Symbol / Text toggle)
 * - Concrete Python / C++ / ROS2 starter code blueprints
 * - Objective verification metrics + common debugging pitfalls
 * - Live synced milestone checkboxes!
 */
@Composable
fun ProjectTutorialDialog(
    guide: ProjectTutorialGuide,
    milestones: List<ProjectMilestone>,
    symbolMode: Boolean,
    onToggleSymbolMode: (Boolean) -> Unit,
    onToggleMilestone: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFF7F8F3), Color(0xFFF1F4EC), Color(0xFFE9EDE4))
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LockInColors.Surface)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tutorial Proyek Step-by-Step",
                            style = MaterialTheme.typography.labelSmall,
                            color = LockInColors.AccentHi,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = guide.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = LockInColors.Ink,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    MathModeTogglePill(symbolMode = symbolMode, onToggle = onToggleSymbolMode)
                    TextButton(onClick = onDismiss) {
                        Text("Tutup", color = LockInColors.AccentHi)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        BentoTile(accentGlow = LockInColors.Accent) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(guide.targetOrgBadge, fg = LockInColors.OnAccent, bg = LockInColors.Accent)
                                    Text(guide.techStack, style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                                }
                                Text(guide.architectureSummary, style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                                Text(
                                    "Prasyarat: ${guide.prerequisites.joinToString(" · ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LockInColors.AccentHi,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    itemsIndexed(guide.steps, key = { _, s -> s.stepNumber }) { idx, step ->
                        BentoTile {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Tahap ${step.stepNumber}: ${step.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = LockInColors.Ink,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(step.objective, style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(LockInColors.AccentBg)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text("Intuisi Matematika & Persamaan", style = MaterialTheme.typography.labelSmall, color = LockInColors.AccentHi, fontWeight = FontWeight.Bold)
                                    MathRichText(
                                        text = step.mathIntuition,
                                        symbolMode = symbolMode,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LockInColors.Ink
                                    )
                                }

                                val clipboard = LocalClipboardManager.current
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF1F2621))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Blueprint Kode (Starter)", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA7C4B5), fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "Salin Kode",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFEAEFE9),
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFF33433A))
                                                .clickable { clipboard.setText(AnnotatedString(step.codeBlueprint)) }
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    SelectionContainer {
                                        Box(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                                            Text(
                                                text = step.codeBlueprint,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                                color = Color(0xFFEAEFE9),
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(LockInColors.GoodBg)
                                        .padding(9.dp)
                                ) {
                                    MathRichText(
                                        text = "Target Verifikasi: ${step.verificationMetric}",
                                        symbolMode = symbolMode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LockInColors.Good
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(LockInColors.UrgentBg)
                                        .padding(9.dp)
                                ) {
                                    MathRichText(
                                        text = "Jebakan Debugging: ${step.commonBugFix}",
                                        symbolMode = symbolMode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LockInColors.Urgent
                                    )
                                }
                            }
                        }
                    }

                    if (milestones.isNotEmpty()) {
                        item {
                            BentoTile {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Checklist Milestone Proyek (${milestones.count { it.done }}/${milestones.size})", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink, fontWeight = FontWeight.Bold)
                                    milestones.forEachIndexed { mIdx, m ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (m.done) LockInColors.GoodBg else LockInColors.Bg)
                                                .border(1.dp, LockInColors.Border, RoundedCornerShape(10.dp))
                                                .clickable { onToggleMilestone(mIdx) }
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            PhosphorIcon(
                                                resId = if (m.done) R.drawable.ic_check_circle else R.drawable.ic_circle,
                                                tint = if (m.done) LockInColors.Good else LockInColors.Muted,
                                                size = 18.dp
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = m.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = LockInColors.Ink,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }
}
