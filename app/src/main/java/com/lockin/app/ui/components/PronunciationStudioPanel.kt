package com.lockin.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lockin.app.R
import com.lockin.app.domain.AlignedWordState
import com.lockin.app.domain.LiveAlignmentResult
import com.lockin.app.domain.PronunciationDnaState
import com.lockin.app.domain.PronunciationSentence
import com.lockin.app.domain.PronunciationSentenceResult
import com.lockin.app.domain.PronunciationStudioEngine
import com.lockin.app.domain.PronunciationTrack
import com.lockin.app.domain.WordMatchStatus
import com.lockin.app.domain.WordRole
import com.lockin.app.service.SpeechTranscriptState
import com.lockin.app.service.TtsSpeakerState
import com.lockin.app.ui.theme.LockInColors

// Harmonized Warm Sage & Linen semantic colors for real-time word feedback
private val WordGrayInk = Color(0xFF849086)
private val WordGreenInk = Color(0xFF2B6A4C)
private val WordGreenBg = Color(0xFFE2F2E8)
private val WordOrangeInk = Color(0xFFB56918)
private val WordOrangeBg = Color(0xFFFDF0DF)
private val WordRedInk = Color(0xFFB1413B)
private val WordRedBg = Color(0xFFFBE6E4)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PronunciationStudioPanel(
    dna: PronunciationDnaState,
    transcriptState: SpeechTranscriptState,
    ttsState: TtsSpeakerState,
    symbolMode: Boolean,
    onSpeakText: (text: String, slow: Boolean) -> Unit,
    onStopSpeak: () -> Unit,
    onStartListening: (biasingWords: List<String>) -> Unit,
    onStopListening: () -> Unit,
    onClearTranscript: () -> Unit,
    onAttemptCompleted: (PronunciationSentence, LiveAlignmentResult, PronunciationSentenceResult) -> Unit,
    onBridgeToDirectSpeaking: (PronunciationTrack) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var selectedTrackIdx by rememberSaveable { mutableIntStateOf(0) }
    val tracks = PronunciationTrack.entries
    val activeTrack = tracks[selectedTrackIdx.coerceIn(0, tracks.lastIndex)]
    val trackSentences = remember(activeTrack, dna.troubleWords) {
        PronunciationStudioEngine.sentencesForTrack(activeTrack, dna)
    }
    var sentenceIdx by rememberSaveable(activeTrack.key) { mutableIntStateOf(0) }
    val sentence = trackSentences[sentenceIdx.coerceIn(0, (trackSentences.size - 1).coerceAtLeast(0))]

    // 0 = L1 Teks Penuh, 1 = L2 Isi Kosong (Cloze), 2 = L3 Tanpa Teks (Cue)
    var scaffoldLevel by rememberSaveable { mutableIntStateOf(0) }
    var strictWordMode by rememberSaveable { mutableStateOf(false) } // false = Alir Terus, true = Ketat per Kata
    var highlightPatterns by rememberSaveable { mutableStateOf(true) }
    var showPhoneticHint by rememberSaveable { mutableStateOf(true) }
    var showVocabDrawer by remember { mutableStateOf(false) }

    // Per-sentence interactive state
    val lockedGreenWords = remember(sentence.id) { mutableStateMapOf<Int, AlignedWordState>() }
    var skippedIndices by remember(sentence.id) { mutableStateOf<Set<Int>>(emptySet()) }
    var inspectedWordIndex by remember(sentence.id) { mutableStateOf<Int?>(null) }
    var isFinalized by remember(sentence.id) { mutableStateOf(false) }
    var lastResult by remember(sentence.id) { mutableStateOf<PronunciationSentenceResult?>(null) }
    var prevGreenCount by remember(sentence.id) { mutableIntStateOf(0) }

    // Cleanly stop TTS / ASR if user leaves Pronunciation panel
    DisposableEffect(Unit) {
        onDispose {
            onStopSpeak()
            onStopListening()
        }
    }

    fun resetSentenceSession() {
        onStopSpeak()
        onStopListening()
        onClearTranscript()
        lockedGreenWords.clear()
        skippedIndices = emptySet()
        inspectedWordIndex = null
        isFinalized = false
        lastResult = null
        prevGreenCount = 0
    }

    val liveCombinedText = transcriptState.combinedLiveText
    val bestConfidence = transcriptState.confidenceScores.firstOrNull()

    val alignment = remember(
        sentence.id,
        liveCombinedText,
        transcriptState.nBestHypotheses,
        bestConfidence,
        strictWordMode,
        lockedGreenWords.size,
        skippedIndices,
        isFinalized
    ) {
        PronunciationStudioEngine.alignLiveTranscript(
            sentence = sentence,
            primarySpokenText = liveCombinedText,
            nBestHypotheses = transcriptState.nBestHypotheses,
            finalConfidence = bestConfidence,
            strictWordByWord = strictWordMode,
            lockedStates = lockedGreenWords.toMap(),
            skippedIndices = skippedIndices,
            isFinalPass = isFinalized
        )
    }

    // Lock already-green prefix words so SpeechRecognizer silence rearms NEVER reset user progress!
    LaunchedEffect(alignment.wordStates, transcriptState.isListening) {
        if (transcriptState.isListening) {
            alignment.wordStates.forEach { st ->
                if (st.status == WordMatchStatus.CORRECT && lockedGreenWords[st.index] == null) {
                    lockedGreenWords[st.index] = st
                }
            }
            if (alignment.greenCount > prevGreenCount) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            prevGreenCount = alignment.greenCount
            // Auto-complete smoothly when all words are spoken cleanly
            if (alignment.isSentenceFinished && !isFinalized) {
                isFinalized = true
                onStopListening()
                val res = PronunciationStudioEngine.evaluateSentenceAttempt(sentence, alignment)
                lastResult = res
                onAttemptCompleted(sentence, alignment, res)
            }
        }
    }

    val troubleCount = dna.activeTroubleWords().size
    val progressFrac by animateFloatAsState(
        targetValue = (alignment.completedCount.toFloat() / sentence.words.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(220, easing = EmilEaseOut),
        label = "pronProgress"
    )
    val panelBreath = rememberInfiniteTransition(label = "activeWordBreath")
    val activeWordPulse by panelBreath.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Track Selector Pills (Oral Math, IELTS P1, P2, P3/Interview, Kata Sulitku)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tracks.forEachIndexed { idx, tr ->
                val label = if (tr == PronunciationTrack.TROUBLE_REVIEW && troubleCount > 0) {
                    "${tr.label} ($troubleCount)"
                } else {
                    tr.label
                }
                QuietChip(
                    label = label,
                    active = idx == selectedTrackIdx,
                    onClick = {
                        if (idx != selectedTrackIdx) {
                            resetSentenceSession()
                            selectedTrackIdx = idx
                        }
                    }
                )
            }
        }

        // 2. Main Interactive Karaoke Card
        BentoTile(
            accentGlow = when {
                transcriptState.isListening -> LockInColors.Accent
                lastResult?.passed == true -> LockInColors.Good
                else -> null
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Header: Step tag, CEFR badge, Progress count
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SubjectDotLabel(label = sentence.stepTag, dotColor = LockInColors.Accent)
                        Text(
                            text = "${sentenceIdx + 1}/${trackSentences.size} · CEFR ${sentence.cefrLevel} · ${alignment.greenCount} hijau · ${alignment.orangeCount} oren · ${alignment.redCount} merah",
                            style = MaterialTheme.typography.labelSmall,
                            color = LockInColors.Muted
                        )
                    }
                    if (alignment.maxGreenStreak >= 3) {
                        StatusPill(
                            text = "${alignment.maxGreenStreak} lancar",
                            fg = WordGreenInk,
                            bg = WordGreenBg
                        )
                    }
                }

                CalmProgressBar(
                    progress = progressFrac,
                    color = if (lastResult?.passed == true) WordGreenInk else LockInColors.Accent
                )

                // Compact Controls Row (L1/L2/L3 + Alir/Ketat + Pola)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("L1 Teks", "L2 Kosong", "L3 Cue").forEachIndexed { lvlIdx, lbl ->
                        QuietChip(
                            label = lbl,
                            active = scaffoldLevel == lvlIdx,
                            onClick = { scaffoldLevel = lvlIdx }
                        )
                    }
                    QuietChip(
                        label = if (strictWordMode) "Mode: Ketat" else "Mode: Alir",
                        active = strictWordMode,
                        onClick = { strictWordMode = !strictWordMode }
                    )
                    QuietChip(
                        label = if (highlightPatterns) "Pola ON" else "Pola",
                        active = highlightPatterns,
                        onClick = { highlightPatterns = !highlightPatterns }
                    )
                    QuietChip(
                        label = if (showPhoneticHint) "Baca ON" else "Baca",
                        active = showPhoneticHint,
                        onClick = { showPhoneticHint = !showPhoneticHint }
                    )
                }

                // Optional Pattern & Formula Banner (clean, calm Warm Stone surface)
                AnimatedVisibility(
                    visible = highlightPatterns || sentence.displayFormula != null,
                    enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                    exit = fadeOut(tween(110)) + shrinkVertically(tween(130))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LockInColors.Bg)
                            .border(0.75.dp, LockInColors.Hairline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        sentence.displayFormula?.let { formula ->
                            MathRichText(
                                text = formula,
                                symbolMode = symbolMode,
                                style = MaterialTheme.typography.titleSmall,
                                color = LockInColors.AccentHi
                            )
                        }
                        if (highlightPatterns) {
                            Text(
                                text = "Pola: ${sentence.patternStructure}",
                                style = MaterialTheme.typography.labelMedium,
                                color = LockInColors.Ink,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = sentence.patternExplainId,
                                style = MaterialTheme.typography.bodySmall,
                                color = LockInColors.Muted
                            )
                        }
                    }
                }

                // Active word phonetic mini-banner (helps B1 speakers immediately know how to pronounce the upcoming hard word)
                val activeWord = alignment.wordStates.getOrNull(alignment.activeWordIndex)
                if (showPhoneticHint && activeWord != null && !isFinalized && activeWord.spec.phoneticGuide.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(LockInColors.AccentBg.copy(alpha = 0.7f))
                            .clickable { onSpeakText(activeWord.spec.normalizedTarget, true) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fokus kata: \"${activeWord.spec.displayText}\" -> ${activeWord.spec.phoneticGuide} ${activeWord.spec.ipa}",
                            style = MaterialTheme.typography.labelMedium,
                            color = LockInColors.AccentHi,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Dengar 0.75x",
                            style = MaterialTheme.typography.labelSmall,
                            color = LockInColors.Accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Interactive Flow-Wrap Karaoke Word Canvas with AnimatedContent sentence switch!
                AnimatedContent(
                    targetState = sentence.id,
                    transitionSpec = {
                        (fadeIn(tween(160, easing = EmilEaseOut)) + slideInHorizontally { it / 12 }) togetherWith
                            (fadeOut(tween(100)) + slideOutHorizontally { -it / 12 })
                    },
                    label = "sentenceTransition"
                ) { _ ->
                    if (scaffoldLevel == 2 && !isFinalized) {
                        // L3: Cue-only mode (forces independent recall; reveals word pills as they turn Green/Orange/Red!)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Mode Tanpa Teks (L3): ucapkan kalimat mengikuti pola & kata kunci di bawah. Kata muncul otomatis saat kamu ucapkan!",
                                style = MaterialTheme.typography.bodySmall,
                                color = LockInColors.Muted
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                alignment.wordStates.forEach { ws ->
                                    val revealed = ws.status == WordMatchStatus.CORRECT || ws.status == WordMatchStatus.CLOSE || ws.status == WordMatchStatus.WRONG
                                    val cueDisplay = when {
                                        revealed -> ws.spec.displayText
                                        ws.spec.role != WordRole.NORMAL -> "[${ws.spec.meaningId.ifBlank { ws.spec.role.name.lowercase() }}]"
                                        else -> "•••"
                                    }
                                    KaraokeWordChip(
                                        wordState = ws,
                                        displayOverride = cueDisplay,
                                        highlightPattern = highlightPatterns,
                                        isSelected = inspectedWordIndex == ws.index,
                                        activePulseAlpha = activeWordPulse,
                                        onClick = {
                                            inspectedWordIndex = if (inspectedWordIndex == ws.index) null else ws.index
                                            onSpeakText(ws.spec.normalizedTarget, true)
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            alignment.wordStates.forEach { ws ->
                                val maskInL2 = scaffoldLevel == 1 &&
                                    ws.spec.role != WordRole.NORMAL &&
                                    ws.status != WordMatchStatus.CORRECT &&
                                    ws.status != WordMatchStatus.CLOSE &&
                                    !isFinalized
                                val labelText = if (maskInL2) {
                                    "___ (${ws.spec.meaningId.take(12).ifBlank { "vocab" }})"
                                } else {
                                    ws.spec.displayText
                                }
                                KaraokeWordChip(
                                    wordState = ws,
                                    displayOverride = labelText,
                                    highlightPattern = highlightPatterns,
                                    isSelected = inspectedWordIndex == ws.index,
                                    activePulseAlpha = activeWordPulse,
                                    onClick = {
                                        inspectedWordIndex = if (inspectedWordIndex == ws.index) null else ws.index
                                        onSpeakText(ws.spec.normalizedTarget, true)
                                    }
                                )
                            }
                        }
                    }
                }

                // Tap-Any-Word Interactive Coach Popover
                inspectedWordIndex?.let { wIdx ->
                    val ws = alignment.wordStates.getOrNull(wIdx)
                    if (ws != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(LockInColors.SurfaceAlt)
                                .border(0.75.dp, LockInColors.Accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${ws.spec.displayText}  ·  ${ws.spec.phoneticGuide}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = LockInColors.Ink,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (ws.spec.ipa.isNotBlank() || ws.spec.meaningId.isNotBlank()) {
                                        Text(
                                            text = listOf(ws.spec.ipa, ws.spec.meaningId).filter { it.isNotBlank() }.joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LockInColors.AccentHi
                                        )
                                    }
                                }
                                StatusPill(
                                    text = when (ws.status) {
                                        WordMatchStatus.CORRECT -> "Benar"
                                        WordMatchStatus.CLOSE -> "Hampir"
                                        WordMatchStatus.WRONG -> "Perbaiki"
                                        else -> ws.spec.phonemeCategory.label.substringBefore(" ")
                                    },
                                    fg = when (ws.status) {
                                        WordMatchStatus.CORRECT -> WordGreenInk
                                        WordMatchStatus.CLOSE -> WordOrangeInk
                                        WordMatchStatus.WRONG -> WordRedInk
                                        else -> LockInColors.AccentHi
                                    },
                                    bg = when (ws.status) {
                                        WordMatchStatus.CORRECT -> WordGreenBg
                                        WordMatchStatus.CLOSE -> WordOrangeBg
                                        WordMatchStatus.WRONG -> WordRedBg
                                        else -> LockInColors.AccentBg
                                    }
                                )
                            }
                            if (ws.feedbackNote.isNotBlank() && ws.status != WordMatchStatus.CORRECT) {
                                Text(
                                    text = ws.feedbackNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (ws.status == WordMatchStatus.WRONG) WordRedInk else WordOrangeInk,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                text = "Tips lidah/bibir: ${ws.spec.indonesianTip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = LockInColors.Muted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LiquidGlassButton(
                                    onClick = { onSpeakText(ws.spec.normalizedTarget, true) },
                                    compact = true
                                ) {
                                    Text("Dengar 0.75x", style = MaterialTheme.typography.labelSmall, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                                }
                                LiquidGlassButton(
                                    onClick = { onSpeakText(ws.spec.normalizedTarget, false) },
                                    compact = true
                                ) {
                                    Text("1.0x Normal", style = MaterialTheme.typography.labelSmall, color = LockInColors.Ink)
                                }
                                if (strictWordMode && ws.status == WordMatchStatus.WRONG) {
                                    LiquidGlassButton(
                                        onClick = {
                                            skippedIndices = skippedIndices + ws.index
                                            inspectedWordIndex = null
                                        },
                                        compact = true
                                    ) {
                                        Text("Lewati Kata", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Organic Voice Bars while mic is active
                AnimatedVisibility(visible = transcriptState.isListening) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OrganicVoiceBars(rmsDb = transcriptState.liveRmsDb)
                        Text(
                            text = if (transcriptState.livePartialText.isNotBlank()) {
                                "Terdengar: \"${transcriptState.livePartialText}\""
                            } else {
                                transcriptState.statusNote.ifBlank { "Ucapkan perlahan kata per kata..." }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = LockInColors.AccentHi
                        )
                    }
                }

                if (ttsState.errorNote.isNotBlank()) {
                    Text(ttsState.errorNote, style = MaterialTheme.typography.labelSmall, color = WordOrangeInk)
                }

                // Audio Model Row: Dengar Pelan (0.75x) + Dengar Normal (1.0x) + Vocab List toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassButton(
                        onClick = {
                            if (ttsState.isSpeaking && ttsState.activeRate < 0.9f) onStopSpeak()
                            else {
                                onStopListening()
                                onSpeakText(sentence.fullText, true)
                            }
                        },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (ttsState.isSpeaking && ttsState.activeRate < 0.9f) "Stop Audio" else "Dengar 0.75x",
                            style = MaterialTheme.typography.labelMedium,
                            color = LockInColors.Ink,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    LiquidGlassButton(
                        onClick = {
                            if (ttsState.isSpeaking && ttsState.activeRate >= 0.9f) onStopSpeak()
                            else {
                                onStopListening()
                                onSpeakText(sentence.fullText, false)
                            }
                        },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (ttsState.isSpeaking && ttsState.activeRate >= 0.9f) "Stop Audio" else "Dengar 1.0x",
                            style = MaterialTheme.typography.labelMedium,
                            color = LockInColors.Ink,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (sentence.keyVocabWords.isNotEmpty()) {
                        LiquidGlassButton(
                            onClick = { showVocabDrawer = !showVocabDrawer },
                            compact = true
                        ) {
                            Text(
                                text = "Vocab (${sentence.keyVocabWords.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = LockInColors.AccentHi,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Expandable Vocab Spotlight Drawer (keeps default screen clean!)
                AnimatedVisibility(visible = showVocabDrawer) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LockInColors.Bg)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Vocab & Istilah Kunci Kalimat Ini (ketuk untuk dengar):", style = MaterialTheme.typography.labelSmall, color = LockInColors.AccentHi, fontWeight = FontWeight.Bold)
                        sentence.keyVocabWords.forEach { vw ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(LockInColors.Surface)
                                    .clickable { onSpeakText(vw.normalizedTarget, true) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${vw.normalizedTarget} (${vw.phoneticGuide})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LockInColors.Ink,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (vw.meaningId.isNotBlank()) {
                                        Text(
                                            text = "${vw.ipa} · ${vw.meaningId}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LockInColors.Muted
                                        )
                                    }
                                }
                                Text("Putar", style = MaterialTheme.typography.labelSmall, color = LockInColors.Accent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Primary Mic + Reset + Next Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassButton(
                        onClick = { resetSentenceSession() },
                        modifier = Modifier.weight(0.26f).height(48.dp)
                    ) {
                        Text("Ulang", style = MaterialTheme.typography.labelMedium, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                    }
                    LiquidGlassPrimaryButton(
                        onClick = {
                            if (transcriptState.isListening) {
                                onStopListening()
                                isFinalized = true
                                val finalAlign = PronunciationStudioEngine.alignLiveTranscript(
                                    sentence = sentence,
                                    primarySpokenText = transcriptState.combinedLiveText,
                                    nBestHypotheses = transcriptState.nBestHypotheses,
                                    finalConfidence = bestConfidence,
                                    strictWordByWord = strictWordMode,
                                    lockedStates = lockedGreenWords.toMap(),
                                    skippedIndices = skippedIndices,
                                    isFinalPass = true
                                )
                                if (finalAlign.completedCount > 0) {
                                    val res = PronunciationStudioEngine.evaluateSentenceAttempt(sentence, finalAlign)
                                    lastResult = res
                                    onAttemptCompleted(sentence, finalAlign, res)
                                }
                            } else {
                                if (isFinalized) resetSentenceSession()
                                onStopSpeak()
                                onStartListening(sentence.biasingKeywords)
                            }
                        },
                        destructive = transcriptState.isListening,
                        modifier = Modifier.weight(0.48f).height(48.dp)
                    ) {
                        val ink = if (transcriptState.isListening) LockInColors.Surface else LockInColors.OnAccent
                        PhosphorIcon(
                            if (transcriptState.isListening) R.drawable.ic_stop else R.drawable.ic_mic,
                            tint = ink,
                            size = 16.dp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (transcriptState.isListening) "Selesai" else "Mulai Ucap",
                            color = ink,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LiquidGlassButton(
                        onClick = {
                            resetSentenceSession()
                            sentenceIdx = (sentenceIdx + 1) % trackSentences.size.coerceAtLeast(1)
                        },
                        modifier = Modifier.weight(0.26f).height(48.dp)
                    ) {
                        Text("Lanjut ->", style = MaterialTheme.typography.labelMedium, color = LockInColors.AccentHi, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 3. 5-Dimension Result Summary Card + Direct Speaking Bridge
        lastResult?.let { res ->
            BentoTile(accentGlow = if (res.passed) LockInColors.Good else LockInColors.Amber) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (res.passed) "Pengucapan Lulus · ${res.overallScore}%" else "Perlu Poles · ${res.overallScore}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (res.passed) WordGreenInk else WordOrangeInk,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(
                            text = "Akurasi ${res.wordAccuracyPercent}%",
                            fg = if (res.passed) WordGreenInk else WordOrangeInk,
                            bg = if (res.passed) WordGreenBg else WordOrangeBg
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricMiniPill("Kata", "${res.wordAccuracyPercent}%", Modifier.weight(1f))
                        MetricMiniPill("Vocab/Math", "${res.vocabMathScorePercent}%", Modifier.weight(1f))
                        MetricMiniPill("Alur", "${res.flowScorePercent}%", Modifier.weight(1f))
                    }

                    Text(res.summaryFeedback, style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)

                    if (res.weakPhonemes.isNotEmpty()) {
                        Text(
                            text = "Fokus bunyi berikutnya: ${res.weakPhonemes.joinToString(" · ") { it.label }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = LockInColors.AccentHi,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (res.troubleWords.isNotEmpty()) {
                        Text("Ketuk kata merah/oranye di bawah untuk dengar 0.75x:", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            res.troubleWords.take(6).forEach { tw ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (tw.status == WordMatchStatus.WRONG) WordRedBg else WordOrangeBg)
                                        .clickable {
                                            inspectedWordIndex = tw.index
                                            onSpeakText(tw.spec.normalizedTarget, true)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "${tw.spec.displayText} (${tw.spec.phoneticGuide})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (tw.status == WordMatchStatus.WRONG) WordRedInk else WordOrangeInk,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (scaffoldLevel < 2 && res.passed) {
                            LiquidGlassButton(
                                onClick = {
                                    scaffoldLevel = (scaffoldLevel + 1).coerceAtMost(2)
                                    resetSentenceSession()
                                },
                                compact = true,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Naik Level L${scaffoldLevel + 2}", color = LockInColors.AccentHi, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (dna.isReadyForDirectSpeaking(activeTrack) || res.passed) {
                            LiquidGlassPrimaryButton(
                                onClick = { onBridgeToDirectSpeaking(activeTrack) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Coba Langsung Speaking ->", color = LockInColors.OnAccent, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // 4. Compact Pronunciation DNA Weak-Spot Card (only when user has accumulated real data)
        val topWeak = dna.topWeakPhonemes(3)
        if (topWeak.isNotEmpty()) {
            BentoTile {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("DNA Pengucapanmu", style = MaterialTheme.typography.titleSmall, color = LockInColors.Ink, fontWeight = FontWeight.Bold)
                        Text("${dna.totalDrillsCompleted} latihan · maks ${dna.bestAccuracyPercent}%", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                    }
                    topWeak.forEach { (cat, cnt) ->
                        Text(
                            text = "• ${cat.label} (${cnt}x): ${cat.quickTip}",
                            style = MaterialTheme.typography.bodySmall,
                            color = LockInColors.Muted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KaraokeWordChip(
    wordState: AlignedWordState,
    displayOverride: String,
    highlightPattern: Boolean,
    isSelected: Boolean,
    activePulseAlpha: Float,
    onClick: () -> Unit
) {
    // Spring pop on Green (CORRECT), Soft Pulse on Orange (CLOSE), Micro Shake on Red (WRONG)
    val popScale by animateFloatAsState(
        targetValue = when (wordState.status) {
            WordMatchStatus.CORRECT -> 1.0f
            WordMatchStatus.ACTIVE -> 1.04f
            else -> 1.0f
        },
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
        label = "wordPop"
    )
    val popAnim = remember(wordState.index) { Animatable(1f) }
    val shakeX = remember(wordState.index) { Animatable(0f) }

    LaunchedEffect(wordState.status) {
        when (wordState.status) {
            WordMatchStatus.CORRECT -> {
                popAnim.snapTo(0.92f)
                popAnim.animateTo(1.08f, tween(90, easing = EmilEaseOut))
                popAnim.animateTo(1.0f, spring(dampingRatio = 0.52f, stiffness = 460f))
            }
            WordMatchStatus.CLOSE -> {
                popAnim.snapTo(1.0f)
                popAnim.animateTo(1.05f, tween(150, easing = FastOutSlowInEasing))
                popAnim.animateTo(1.0f, tween(180, easing = EmilEaseOut))
            }
            WordMatchStatus.WRONG -> {
                shakeX.snapTo(0f)
                shakeX.animateTo(-7f, tween(45))
                shakeX.animateTo(7f, tween(50))
                shakeX.animateTo(-4f, tween(45))
                shakeX.animateTo(0f, tween(55, easing = EmilEaseOut))
            }
            else -> {}
        }
    }

    val textColor by animateColorAsState(
        targetValue = when (wordState.status) {
            WordMatchStatus.PENDING -> WordGrayInk
            WordMatchStatus.ACTIVE -> LockInColors.Ink
            WordMatchStatus.CORRECT -> WordGreenInk
            WordMatchStatus.CLOSE -> WordOrangeInk
            WordMatchStatus.WRONG -> WordRedInk
        },
        animationSpec = tween(180, easing = EmilEaseOut),
        label = "wordTextColor"
    )

    val bgColor by animateColorAsState(
        targetValue = when (wordState.status) {
            WordMatchStatus.PENDING -> Color.Transparent
            WordMatchStatus.ACTIVE -> LockInColors.AccentBg
            WordMatchStatus.CORRECT -> WordGreenBg
            WordMatchStatus.CLOSE -> WordOrangeBg
            WordMatchStatus.WRONG -> WordRedBg
        },
        animationSpec = tween(180, easing = EmilEaseOut),
        label = "wordBgColor"
    )

    val borderColor = when {
        isSelected -> LockInColors.AccentHi
        wordState.status == WordMatchStatus.ACTIVE -> LockInColors.Accent.copy(alpha = activePulseAlpha)
        wordState.status == WordMatchStatus.CLOSE -> WordOrangeInk.copy(alpha = 0.38f)
        wordState.status == WordMatchStatus.WRONG -> WordRedInk.copy(alpha = 0.42f)
        else -> Color.Transparent
    }

    val roleDotColor = when {
        !highlightPattern -> null
        wordState.spec.role == WordRole.MATH_TERM -> LockInColors.Accent
        wordState.spec.role == WordRole.VOCAB_KEY -> LockInColors.ShortBreak
        wordState.spec.role == WordRole.CONNECTOR -> LockInColors.LongBreak
        else -> null
    }

    Column(
        modifier = Modifier
            .graphicsLayer {
                scaleX = popScale * popAnim.value
                scaleY = popScale * popAnim.value
                translationX = shakeX.value
            }
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.dp, borderColor, RoundedCornerShape(10.dp))
                } else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = displayOverride,
            color = textColor,
            fontSize = 19.sp,
            lineHeight = 25.sp,
            fontWeight = when (wordState.status) {
                WordMatchStatus.ACTIVE, WordMatchStatus.CORRECT, WordMatchStatus.CLOSE, WordMatchStatus.WRONG -> FontWeight.SemiBold
                WordMatchStatus.PENDING -> if (wordState.spec.role != WordRole.NORMAL && highlightPattern) FontWeight.Medium else FontWeight.Normal
            }
        )
        if (roleDotColor != null) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(width = 14.dp, height = 2.5.dp)
                    .clip(CircleShape)
                    .background(roleDotColor.copy(alpha = 0.65f))
            )
        }
    }
}

@Composable
private fun OrganicVoiceBars(rmsDb: Float) {
    val norm = ((rmsDb + 2f) / 12f).coerceIn(0.08f, 1f)
    val weights = listOf(0.45f, 0.72f, 0.92f, 1.0f, 0.88f, 0.68f, 0.42f)
    Row(
        modifier = Modifier.fillMaxWidth().height(28.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        weights.forEachIndexed { idx, w ->
            val targetH by animateFloatAsState(
                targetValue = (6f + 20f * norm * w),
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
                label = "voiceBar_$idx"
            )
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(targetH.dp)
                    .clip(CircleShape)
                    .background(LockInColors.Accent.copy(alpha = 0.55f + 0.45f * norm))
            )
        }
    }
}

@Composable
private fun MetricMiniPill(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(LockInColors.Bg)
            .padding(vertical = 7.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleSmall, color = LockInColors.Ink, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
    }
}
