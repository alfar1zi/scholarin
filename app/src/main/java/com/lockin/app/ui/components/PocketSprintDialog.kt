package com.lockin.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lockin.app.R
import com.lockin.app.domain.AcademicWritingEvaluator
import com.lockin.app.domain.BlockSummaryRepository
import com.lockin.app.domain.PatternChunkBlueprint
import com.lockin.app.domain.PatternChunkEvaluation
import com.lockin.app.domain.PatternLearningEngine
import com.lockin.app.domain.PracticeAndPromptGenerator
import com.lockin.app.domain.StudyBankSnapshot
import com.lockin.app.ui.theme.LockInColors

private data class SilentSpeakingPuzzle(
    val trackTitle: String,
    val prompt: String,
    val orderedSteps: List<Pair<String, String>>, // (slotLabel, sampleClause)
    val shuffledOrder: List<Int>
)

private fun buildSilentSpeakingPuzzle(seed: Int): SilentSpeakingPuzzle {
    val puzzles = listOf(
        SilentSpeakingPuzzle(
            trackTitle = "Oral STEM (4 Langkah)",
            prompt = "Explain how to solve sqrt(x + 18) = x - 2 cleanly without falling into an extraneous root.",
            orderedSteps = listOf(
                "1. Identifikasi & Domain" to "First, since the square root is non-negative, I lock the domain constraint x >= 2.",
                "2. Pilih Hukum" to "I square both sides to remove the radical because squaring is the inverse of the root.",
                "3. Eksekusi Aljabar" to "Expanding gives x^2 - 5x - 14 = 0, which factors into (x - 7)(x + 2) = 0.",
                "4. Uji Balik & Simpul" to "Testing candidates rejects x = -2 as extraneous; therefore, the only valid solution is x = 7."
            ),
            shuffledOrder = listOf(2, 0, 3, 1)
        ),
        SilentSpeakingPuzzle(
            trackTitle = "IELTS Part 2 Cue Card (4 Bagian)",
            prompt = "Describe a technical project or tool that changed how you learn.",
            orderedSteps = listOf(
                "1. Objek Spesifik" to "I would like to talk about a lightweight 2D Kalman Filter simulator I built in Python.",
                "2. Awal Mula (Past)" to "I first started it last year when I struggled to see why noisy sensors drift over time.",
                "3. Dua Alasan Inti" to "What fascinates me is seeing matrices stabilize live data; on top of that, debugging it sharpened my math intuition.",
                "4. Dampak & Masa Depan" to "Looking back, it reshaped how I study, and in the future I hope to scale it to real autonomous robotics."
            ),
            shuffledOrder = listOf(1, 3, 0, 2)
        ),
        SilentSpeakingPuzzle(
            trackTitle = "Scholarship Interview STAR (4 Bagian)",
            prompt = "Tell me about a tough engineering challenge you solved and how it fits our program.",
            orderedSteps = listOf(
                "1. Konteks & Tujuan" to "From an engineering perspective, my core goal was stabilizing orientation estimates on a low-cost IMU.",
                "2. Bottleneck Teknis" to "The main bottleneck was gyroscope drift over long runs, whereas the accelerometer suffered from vibration noise.",
                "3. Aksi & Metrik" to "So I implemented a complementary fusion filter in Python, cutting angle error by 38% at 100 Hz.",
                "4. Refleksi & Kecocokan" to "Although fast linear acceleration remains tricky, this prepared me to contribute to your Perception and Autonomy lab."
            ),
            shuffledOrder = listOf(3, 1, 2, 0)
        )
    )
    return puzzles[Math.floorMod(seed, puzzles.size)]
}

/**
 * Zero-Paper, 1-Thumb "Mode Saku 2 Menit" Sprint Dialog.
 * Designed specifically for out-of-home / transit / low-energy moments without a notebook or laptop,
 * and directly powers the Study Bank ("Dompet Menit Sosmed") reward loop (+2m per completed micro-sprint).
 */
@Composable
fun PocketSprintDialog(
    targetNodeId: String,
    targetLevel: Int,
    symbolMode: Boolean,
    bankSnapshot: StudyBankSnapshot,
    onEarnPocketReward: (modeLabel: String, nodeId: String, summaryNote: String) -> Unit,
    onRecordStemStage: (nodeId: String, topicLabel: String, checkpoint: com.lockin.app.domain.StemMicroCheckpoint, passed: Boolean) -> Unit = { _, _, _, _ -> },
    onSubmitWritingChunk: (chunk: PatternChunkBlueprint, promptId: String, draft: String) -> PatternChunkEvaluation?,
    onDismiss: () -> Unit
) {
    var modeTab by remember { mutableIntStateOf(0) } // 0=STEM Kilat, 1=Silent Speaking, 2=Flash Rangkuman, 3=Micro-Writing
    var roundSeed by remember { mutableIntStateOf(0) }
    var earnedRoundsThisOpen by remember { mutableIntStateOf(0) }
    var conceptClaimsThisOpen by remember { mutableIntStateOf(0) }
    var lastRewardBanner by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LockInColors.Bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Mode Saku 2 Menit",
                        style = MaterialTheme.typography.titleLarge,
                        color = LockInColors.Ink,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "1 soal cepat tanpa buku · +${bankSnapshot.quizRewardMinutes}m kuota sosmed",
                        style = MaterialTheme.typography.labelSmall,
                        color = LockInColors.AccentHi
                    )
                }
                StatusPill(
                    text = "Saldo ${bankSnapshot.formattedBalance}",
                    fg = LockInColors.AccentHi,
                    bg = LockInColors.AccentBg
                )
                IconButton(onClick = onDismiss) {
                    PhosphorIcon(R.drawable.ic_close, contentDescription = "Tutup", tint = LockInColors.Ink, size = 18.dp)
                }
            }

            // 4 Zero-Paper Modes
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("STEM Kilat", "Silent Speaking", "Flash Konsep", "1 Paragraf").forEachIndexed { idx, label ->
                    QuietChip(
                        label = label,
                        active = modeTab == idx,
                        onClick = {
                            modeTab = idx
                            lastRewardBanner = null
                        }
                    )
                }
            }

            // 2-Minute Rule Momentum Banner after winning a round
            AnimatedVisibility(visible = lastRewardBanner != null) {
                BentoTile(accentGlow = LockInColors.Good) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = lastRewardBanner.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LockInColors.Good,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            LiquidGlassPrimaryButton(
                                onClick = {
                                    roundSeed++
                                    lastRewardBanner = null
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Lanjut 1 Soal Lagi (+${bankSnapshot.quizRewardMinutes}m)", color = LockInColors.OnAccent, fontWeight = FontWeight.SemiBold)
                            }
                            LiquidGlassButton(
                                onClick = onDismiss,
                                compact = true
                            ) {
                                Text("Cukup", color = LockInColors.Ink)
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DirectionalTabContent(
                    targetState = modeTab,
                    label = "pocketSprintTab"
                ) { activeModeTab ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (activeModeTab) {
                    // 0. STEM KILAT (1-thumb T1 + T2 Pattern Checkpoints, zero paper needed)
                    0 -> {
                        val problem = remember(targetNodeId, targetLevel, roundSeed) {
                            PracticeAndPromptGenerator.generateMathOrPhysicsProblem(
                                nodeId = targetNodeId,
                                forcedLevel = targetLevel.coerceIn(1, 4),
                                seed = System.currentTimeMillis() + roundSeed * 997L
                            )
                        }
                        val checkpoints = remember(problem.id) {
                            PatternLearningEngine.buildStemMicroCheckpoints(problem)
                        }
                        var stagePassCount by remember(problem.id) { mutableIntStateOf(0) }
                        var stageAttemptCount by remember(problem.id) { mutableIntStateOf(0) }
                        var rewardedThisProblem by remember(problem.id) { mutableStateOf(false) }

                        BentoTile {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SubjectDotLabel(label = "${problem.topicLabel} · Lv ${problem.level}", dotColor = LockInColors.Accent)
                                MathRichText(
                                    text = problem.question,
                                    symbolMode = symbolMode,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = LockInColors.Ink
                                )
                                Text(
                                    text = "Tanpa perlu hitung di kertas: selesaikan 2 tahap identifikasi pola di bawah untuk klaim +${bankSnapshot.quizRewardMinutes}m saldo.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LockInColors.Muted
                                )
                            }
                        }

                        StemMicroCheckpointsCard(
                            problemId = problem.id,
                            checkpoints = checkpoints,
                            symbolMode = symbolMode,
                            onStageAnswered = { stageId, ok ->
                                onRecordStemStage(problem.nodeId, problem.topicLabel, stageId, ok)
                                stageAttemptCount++
                                if (ok) stagePassCount++
                                if (!rewardedThisProblem && stageAttemptCount >= checkpoints.size && stagePassCount >= 1) {
                                    rewardedThisProblem = true
                                    earnedRoundsThisOpen++
                                    onEarnPocketReward("STEM Kilat", problem.nodeId, "${problem.topicLabel} ($stagePassCount/${checkpoints.size})")
                                    lastRewardBanner = "Mantap! Pola STEM tuntas ($stagePassCount/${checkpoints.size}). +${bankSnapshot.quizRewardMinutes}m masuk Dompet Sosmed (Ronde #$earnedRoundsThisOpen)."
                                }
                            }
                        )
                    }

                    // 1. SILENT SPEAKING BUILDER (Publik-friendly: susun urutan argumen tanpa bersuara!)
                    1 -> {
                        val puzzle = remember(roundSeed) { buildSilentSpeakingPuzzle(roundSeed) }
                        var pickedOrder by remember(roundSeed) { mutableStateOf<List<Int>>(emptyList()) }
                        var checked by remember(roundSeed) { mutableStateOf(false) }
                        var isPerfect by remember(roundSeed) { mutableStateOf(false) }

                        BentoTile {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SubjectDotLabel(label = "${puzzle.trackTitle} · Mode Senyap", dotColor = LockInColors.ShortBreak)
                                Text(puzzle.prompt, style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                                Text(
                                    "Lagi di luar / tempat ramai? Ketuk 4 kartu kalimat di bawah sesuai urutan pola jawaban yang benar (tanpa perlu bersuara).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LockInColors.Muted
                                )
                            }
                        }

                        puzzle.shuffledOrder.forEach { realIdx ->
                            val step = puzzle.orderedSteps[realIdx]
                            val pickPos = pickedOrder.indexOf(realIdx)
                            val isPicked = pickPos >= 0
                            val isRightSpot = checked && pickPos == realIdx
                            val bg = when {
                                checked && isRightSpot -> LockInColors.GoodBg
                                checked && isPicked -> LockInColors.UrgentBg
                                isPicked -> LockInColors.AccentBg
                                else -> LockInColors.Surface
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bg)
                                    .border(0.8.dp, if (isPicked) LockInColors.Accent else LockInColors.Hairline, RoundedCornerShape(14.dp))
                                    .clickable(enabled = !checked) {
                                        pickedOrder = if (isPicked) pickedOrder - realIdx else pickedOrder + realIdx
                                    }
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isPicked) "Urutan #${pickPos + 1}" else "Ketuk untuk pilih urutan",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isPicked) LockInColors.AccentHi else LockInColors.Muted,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (checked) {
                                            Text(
                                                text = "Asli: ${step.first}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isRightSpot) LockInColors.Good else LockInColors.Urgent,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Text("\"${step.second}\"", style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            LiquidGlassButton(
                                onClick = {
                                    pickedOrder = emptyList()
                                    checked = false
                                    isPerfect = false
                                },
                                modifier = Modifier.weight(0.35f)
                            ) {
                                Text("Ulangi", color = LockInColors.Ink)
                            }
                            LiquidGlassPrimaryButton(
                                onClick = {
                                    checked = true
                                    val correctCount = pickedOrder.indices.count { i -> pickedOrder[i] == i }
                                    isPerfect = correctCount == puzzle.orderedSteps.size
                                    if (correctCount >= 3) {
                                        earnedRoundsThisOpen++
                                        onEarnPocketReward("Silent Speaking", "eng_oral_math", "${puzzle.trackTitle} ($correctCount/4)")
                                        lastRewardBanner = if (isPerfect) {
                                            "Sempurna 4/4! Pola alur Speaking terkunci. +${bankSnapshot.quizRewardMinutes}m masuk Dompet Sosmed."
                                        } else {
                                            "Cukup baik ($correctCount/4)! Cek urutan asli di kartu, +${bankSnapshot.quizRewardMinutes}m masuk Dompet Sosmed."
                                        }
                                    }
                                },
                                enabled = pickedOrder.size == puzzle.orderedSteps.size && !checked,
                                modifier = Modifier.weight(0.65f)
                            ) {
                                Text("Periksa Urutan Pola", color = LockInColors.OnAccent, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    // 2. FLASH RANGKUMAN + 1 CEK PAHAM
                    2 -> {
                        val summary = remember(targetNodeId) { BlockSummaryRepository.guideFor(targetNodeId) }
                        val topics = summary.subTopics
                        val topic = topics.getOrNull(Math.floorMod(roundSeed, topics.size.coerceAtLeast(1)))
                        var revealedTrap by remember(roundSeed, targetNodeId) { mutableStateOf(false) }
                        var claimedConcept by remember(roundSeed, targetNodeId) { mutableStateOf(false) }

                        if (topic != null) {
                            BentoTile {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SubjectDotLabel(label = "${summary.blockTitle} · Konsep Kilat", dotColor = LockInColors.Accent)
                                    Text(topic.title, style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink, fontWeight = FontWeight.Bold)
                                    MathRichText(
                                        text = topic.firstPrincipleWhy,
                                        symbolMode = symbolMode,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = LockInColors.Ink
                                    )
                                    if (topic.keyFormulas.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(LockInColors.SurfaceAlt)
                                                .padding(10.dp)
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("Rumus Inti:", style = MaterialTheme.typography.labelSmall, color = LockInColors.AccentHi, fontWeight = FontWeight.Bold)
                                                topic.keyFormulas.take(3).forEach { f ->
                                                    MathRichText(text = "• $f", symbolMode = symbolMode, style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                                                }
                                            }
                                        }
                                    }
                                    if (!revealedTrap) {
                                        LiquidGlassButton(
                                            onClick = { revealedTrap = true },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Lihat Jebakan Klasik & Contoh Cepat", color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(LockInColors.UrgentBg)
                                                .padding(10.dp)
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text("Jebakan Klasik:", style = MaterialTheme.typography.labelSmall, color = LockInColors.Urgent, fontWeight = FontWeight.Bold)
                                                topic.classicTraps.take(2).forEach { tr ->
                                                    MathRichText(text = "• $tr", symbolMode = symbolMode, style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                                                }
                                            }
                                        }
                                        if (!claimedConcept && conceptClaimsThisOpen < 1) {
                                            LiquidGlassPrimaryButton(
                                                onClick = {
                                                    claimedConcept = true
                                                    conceptClaimsThisOpen++
                                                    earnedRoundsThisOpen++
                                                    onEarnPocketReward("Flash Konsep", targetNodeId, topic.title)
                                                    lastRewardBanner = "Konsep '${topic.title}' selesai diulas! +${bankSnapshot.quizRewardMinutes}m masuk Dompet Sosmed (maks 1x/sesi; lanjut STEM/Speaking/Writing untuk tambahan)."
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Paham! Klaim +${bankSnapshot.quizRewardMinutes}m Sosmed", color = LockInColors.OnAccent, fontWeight = FontWeight.Bold)
                                            }
                                        } else if (conceptClaimsThisOpen >= 1 && !claimedConcept) {
                                            Text(
                                                "Klaim baca konsep dibatasi 1x per sesi agar anti-farming. Selesaikan STEM Kilat, Silent Speaking, atau Micro-Writing untuk tambahan menit.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LockInColors.Muted
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            BentoTile {
                                Text("Rangkuman blok ini belum tersedia. Pindah ke STEM Kilat atau Silent Speaking.", style = MaterialTheme.typography.bodyMedium, color = LockInColors.Muted)
                            }
                        }
                    }

                    // 3. 1-SLOT MICRO-WRITING (2-3 kalimat saja, resep terlipat rapi)
                    else -> {
                        val prompts = remember { AcademicWritingEvaluator.promptsForTrack("IELTS_TASK2") }
                        val activePrompt = prompts[Math.floorMod(roundSeed, prompts.size)]
                        val chunks = remember { PatternLearningEngine.writingChunksForTrack("IELTS_TASK2") }
                        val activeChunk = chunks[Math.floorMod(roundSeed, chunks.size)]
                        var microDraft by remember(roundSeed) { mutableStateOf("") }
                        var microEval by remember(roundSeed) { mutableStateOf<PatternChunkEvaluation?>(null) }
                        val wc = remember(microDraft) {
                            Regex("[a-zA-Z0-9']+").findAll(microDraft).count()
                        }

                        BentoTile {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SubjectDotLabel(label = "Micro-Writing · ${activeChunk.shortLabel}", dotColor = LockInColors.ShortBreak)
                                Text(activePrompt.prompt, style = MaterialTheme.typography.bodyMedium, color = LockInColors.Ink, fontWeight = FontWeight.Medium)
                                PatternRecipeCard(
                                    chunk = activeChunk,
                                    masteryState = null,
                                    defaultExpanded = false,
                                    onInsertStem = { stem ->
                                        val cleanStem = stem.replace(Regex("\\[[^\\]]+\\]"), "___")
                                        microDraft = if (microDraft.isBlank()) cleanStem else "${microDraft.trimEnd()} $cleanStem"
                                    }
                                )
                                OutlinedTextField(
                                    value = microDraft,
                                    onValueChange = { microDraft = it },
                                    label = { Text("Tulis ${activeChunk.shortLabel} (${activeChunk.targetWordRange.first}+ kata Inggris)") },
                                    minLines = 3,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("$wc / ${activeChunk.targetWordRange.first} kata", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                                    LiquidGlassPrimaryButton(
                                        onClick = {
                                            val ev = onSubmitWritingChunk(activeChunk, activePrompt.id, microDraft)
                                            microEval = ev
                                            if (ev != null && ev.scorePercent >= 65) {
                                                // MainViewModel.submitWritingChunk() already credits Study Bank + mastery minutes (no double-credit!)
                                                earnedRoundsThisOpen++
                                                lastRewardBanner = "Paragraf ${activeChunk.shortLabel} lulus (${ev.scorePercent}%)! +${bankSnapshot.quizRewardMinutes}m masuk Dompet Sosmed."
                                            }
                                        },
                                        enabled = wc >= 10
                                    ) {
                                        Text("Periksa & Klaim", color = LockInColors.OnAccent, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                microEval?.let { ev ->
                                    PatternChunkAuditCard(
                                        evaluation = ev,
                                        hasNextChunk = true,
                                        onNextChunk = {
                                            roundSeed++
                                            lastRewardBanner = null
                                        }
                                    )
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
}
