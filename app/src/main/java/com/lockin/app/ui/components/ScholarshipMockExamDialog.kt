package com.lockin.app.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lockin.app.R
import com.lockin.app.domain.HumanLabelMapper
import com.lockin.app.domain.MockExamForensicReport
import com.lockin.app.domain.MockQuestionItem
import com.lockin.app.domain.PromotionExamEngine
import com.lockin.app.domain.ScholarshipExamBlueprint
import com.lockin.app.domain.ScholarshipExamBlueprintEngine
import com.lockin.app.ui.theme.LockInColors
import kotlinx.coroutines.delay

@Composable
fun ScholarshipMockExamDialog(
    initialBlueprintId: String? = null,
    symbolMode: Boolean = true,
    onToggleSymbolMode: (Boolean) -> Unit = {},
    nodeTitleResolver: (String) -> String = { it },
    onOpenExamScratchpad: ((prompt: String, key: String, typedAnswer: String, onCandidate: (String?) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
    onReportFinished: (MockExamForensicReport) -> Unit
) {
    val promoParsed = remember(initialBlueprintId) {
        initialBlueprintId?.let { PromotionExamEngine.parsePromotionBlueprint(it) }
    }
    var selectedBlueprintId by remember { mutableStateOf(initialBlueprintId ?: ScholarshipExamBlueprintEngine.blueprints.first().id) }
    val promoBlueprint: ScholarshipExamBlueprint? = remember(promoParsed) {
        promoParsed?.let {
            PromotionExamEngine.buildBlueprint(
                nodeId = it.first,
                nodeTitle = nodeTitleResolver(it.first),
                targetLevel = it.second
            )
        }
    }
    val activeBlueprint: ScholarshipExamBlueprint = remember(selectedBlueprintId, promoBlueprint) {
        if (promoBlueprint != null && selectedBlueprintId == promoBlueprint.id) {
            promoBlueprint
        } else {
            ScholarshipExamBlueprintEngine.blueprintForId(selectedBlueprintId)
        }
    }

    // Phases: 0 = Blueprint Picker, 1 = Active Timed Exam, 2 = Forensic Report
    var phase by remember { mutableIntStateOf(0) }
    var questions by remember { mutableStateOf<List<MockQuestionItem>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    val answers = remember { mutableStateMapOf<Int, String>() }
    val perQuestionSec = remember { mutableStateMapOf<Int, Int>() }
    var totalElapsedSec by remember { mutableIntStateOf(0) }
    var examStartEpoch by remember { mutableLongStateOf(0L) }
    var finalReport by remember { mutableStateOf<MockExamForensicReport?>(null) }
    var showFinishConfirm by remember { mutableStateOf(false) }
    var examCelebration by remember { mutableStateOf<CelebrationTrigger?>(null) }

    // Key ONLY on phase (not currentIndex!) so switching questions NEVER resets the 1s tick
    LaunchedEffect(phase) {
        if (phase == 1) {
            while (phase == 1) {
                delay(1000L)
                totalElapsedSec = ((System.currentTimeMillis() - examStartEpoch) / 1000L).toInt().coerceAtLeast(1)
                val qIdx = questions.getOrNull(currentIndex)?.index
                if (qIdx != null) {
                    perQuestionSec[qIdx] = (perQuestionSec[qIdx] ?: 0) + 1
                }
                if (totalElapsedSec >= activeBlueprint.durationMinutes * 60 && finalReport == null) {
                    showFinishConfirm = false
                    val rep = ScholarshipExamBlueprintEngine.gradeMockExam(
                        blueprint = activeBlueprint,
                        items = questions,
                        answersByIndex = answers.toMap(),
                        durationsByIndex = perQuestionSec.toMap(),
                        totalElapsedSeconds = totalElapsedSec
                    )
                    finalReport = rep
                    phase = 2
                    if (rep.verdict != "BELUM_LULUS") {
                        examCelebration = CelebrationTrigger(
                            title = if (rep.verdict == "LULUS_KOMPETITIF") "Lulus Kompetitif! ${rep.scorePercent}%" else "Lulus Ujian! ${rep.scorePercent}%",
                            subtitle = "${rep.correctCount}/${rep.totalQuestions} benar · ${activeBlueprint.shortBadge}",
                            badgeText = HumanLabelMapper.examVerdictLabel(rep.verdict),
                            isGrand = rep.verdict == "LULUS_KOMPETITIF"
                        )
                    }
                    onReportFinished(rep)
                }
            }
        }
    }

    Dialog(
        onDismissRequest = { if (phase != 1) onDismiss() else showFinishConfirm = true },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnBackPress = phase != 1)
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
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (phase) {
                            0 -> if (promoParsed != null) "Ujian Kenaikan Level / Blok" else "Simulasi Ujian Beasiswa"
                            1 -> "Ujian Aktif · ${activeBlueprint.shortBadge}"
                            else -> "Bedah Forensik Ujian"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = LockInColors.Ink,
                        modifier = Modifier.weight(1f)
                    )
                    MathModeTogglePill(symbolMode = symbolMode, onToggle = onToggleSymbolMode)
                    TextButton(onClick = { if (phase == 1) showFinishConfirm = true else onDismiss() }) {
                        Text(if (phase == 1) "Selesai" else "Tutup", color = LockInColors.AccentHi)
                    }
                }

                when (phase) {
                    0 -> {
                        val availableBlueprints = remember(promoBlueprint) {
                            if (promoBlueprint != null) listOf(promoBlueprint) + ScholarshipExamBlueprintEngine.blueprints
                            else ScholarshipExamBlueprintEngine.blueprints
                        }
                        Text(
                            if (promoParsed != null) {
                                "Syarat wajib naik tingkatan/blok: selesaikan ${activeBlueprint.questionCount} soal bervariasi lintas kesulitan tanpa Hint dengan skor minimal ${activeBlueprint.passPercent}%."
                            } else {
                                "Soal diacak lintas topik TANPA label blok dan TANPA Hint, berbatas waktu sesuai silabus ujian resmi. Hasil langsung mengkalibrasi BKT, DNA Error, dan status Kualifikasi Beasiswa."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = LockInColors.Muted
                        )
                        availableBlueprints.forEach { bp ->
                            val selected = bp.id == selectedBlueprintId
                            BentoTile(
                                accentGlow = if (selected) LockInColors.Accent else null,
                                onClick = { selectedBlueprintId = bp.id }
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            bp.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = LockInColors.Ink,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusPill(
                                            text = bp.shortBadge,
                                            fg = if (selected) LockInColors.OnAccent else LockInColors.AccentHi,
                                            bg = if (selected) LockInColors.Accent else LockInColors.AccentBg
                                        )
                                    }
                                    Text(
                                        "${bp.questionCount} soal variasi · ${bp.durationMinutes} menit · Lulus >=${bp.passPercent}% · Kompetitif >=${bp.competitivePercent}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LockInColors.AccentHi
                                    )
                                    Text(bp.officialSourceNote, style = MaterialTheme.typography.bodySmall, color = LockInColors.Muted)
                                }
                            }
                        }
                        LiquidGlassPrimaryButton(
                            onClick = {
                                val parsedSel = PromotionExamEngine.parsePromotionBlueprint(activeBlueprint.id)
                                questions = if (parsedSel != null) {
                                    PromotionExamEngine.generatePromotionQuestions(parsedSel.first, parsedSel.second)
                                } else {
                                    ScholarshipExamBlueprintEngine.generateMockExam(activeBlueprint)
                                }
                                answers.clear()
                                perQuestionSec.clear()
                                currentIndex = 0
                                totalElapsedSec = 0
                                examStartEpoch = System.currentTimeMillis()
                                finalReport = null
                                phase = 1
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Mulai ${activeBlueprint.shortBadge} (${activeBlueprint.questionCount} soal · ${activeBlueprint.durationMinutes} mnt)", color = LockInColors.OnAccent, fontWeight = FontWeight.Bold)
                        }
                    }

                    1 -> {
                        val item = questions.getOrNull(currentIndex)
                        val remainSec = (activeBlueprint.durationMinutes * 60 - totalElapsedSec).coerceAtLeast(0)
                        val remMin = remainSec / 60
                        val remS = remainSec % 60
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill("Soal ${currentIndex + 1} / ${questions.size}")
                            StatusPill(
                                text = "Sisa %02d:%02d".format(remMin, remS),
                                fg = if (remainSec < 180) LockInColors.Urgent else LockInColors.AccentHi,
                                bg = if (remainSec < 180) LockInColors.UrgentBg else LockInColors.AccentBg
                            )
                        }
                        CalmProgressBar(progress = (currentIndex + 1).toFloat() / questions.size.coerceAtLeast(1).toFloat())

                        if (item != null) {
                            BentoTile {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Topik Disembunyikan (Mode Ujian)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = LockInColors.Muted
                                        )
                                        Text(
                                            "Lv ${item.targetLevel} · ${perQuestionSec[item.index] ?: 0}d",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LockInColors.Subtle
                                        )
                                    }
                                    MathRichText(
                                        text = item.problem.question,
                                        symbolMode = symbolMode,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = LockInColors.Ink
                                    )
                                    OutlinedTextField(
                                        value = answers[item.index].orEmpty(),
                                        onValueChange = { answers[item.index] = it },
                                        label = { Text("Jawaban akhir (angka / pecahan / logika)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    // Quick Math Symbol Bar + Scratchpad access during timed exams (zero paper needed!)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (onOpenExamScratchpad != null) {
                                            QuietChip(
                                                label = "Coretan",
                                                active = false,
                                                onClick = {
                                                    onOpenExamScratchpad(
                                                        item.problem.question,
                                                        "exam_${activeBlueprint.id}_${item.index}",
                                                        answers[item.index].orEmpty()
                                                    ) { candidate ->
                                                        if (!candidate.isNullOrBlank()) {
                                                            answers[item.index] = candidate
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                        listOf("-", "/", "^", "sqrt(", "~", "->", "<=").forEach { sym ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(LockInColors.SurfaceAlt)
                                                    .border(0.75.dp, LockInColors.Hairline, RoundedCornerShape(8.dp))
                                                    .clickable { answers[item.index] = (answers[item.index].orEmpty()) + sym }
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                            ) {
                                                Text(sym, style = MaterialTheme.typography.labelMedium, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LiquidGlassButton(
                                    onClick = { if (currentIndex > 0) currentIndex-- },
                                    enabled = currentIndex > 0,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Sebelumnya", color = LockInColors.Ink)
                                }
                                if (currentIndex < questions.lastIndex) {
                                    LiquidGlassPrimaryButton(
                                        onClick = { currentIndex++ },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Lanjut", color = LockInColors.OnAccent, fontWeight = FontWeight.SemiBold)
                                    }
                                } else {
                                    LiquidGlassPrimaryButton(
                                        onClick = { showFinishConfirm = true },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Kumpulkan Ujian", color = LockInColors.OnAccent, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        val rep = finalReport
                        if (rep != null) {
                            val isGood = rep.verdict == "LULUS_KOMPETITIF"
                            val isBorder = rep.verdict == "LULUS_PERBATASAN"
                            BentoTile(accentGlow = if (isGood) LockInColors.Good else if (isBorder) LockInColors.Amber else LockInColors.Urgent) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${rep.scorePercent}% (${rep.correctCount}/${rep.totalQuestions})",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = LockInColors.Ink,
                                            fontWeight = FontWeight.Bold
                                        )
                                        StatusPill(
                                            text = HumanLabelMapper.examVerdictLabel(rep.verdict),
                                            fg = if (isGood) LockInColors.Good else if (isBorder) LockInColors.Amber else LockInColors.Urgent,
                                            bg = if (isGood) LockInColors.GoodBg else if (isBorder) LockInColors.AmberBg else LockInColors.UrgentBg
                                        )
                                    }
                                    Text(rep.verdictLabel, style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                                    Text("Sebaran Kesulitan: ${PromotionExamEngine.buildDifficultySummary(rep)}", style = MaterialTheme.typography.labelMedium, color = LockInColors.AccentHi)
                                    Text("Tempo: ${rep.pacingNote}", style = MaterialTheme.typography.bodySmall, color = LockInColors.Muted)
                                    if (rep.fatalErrorPatterns.isNotEmpty()) {
                                        val friendlyPatterns = rep.fatalErrorPatterns.map { pat ->
                                            val code = pat.substringBefore(" (").trim()
                                            val suffix = if (pat.contains(" (")) " (${pat.substringAfter(" (")}" else ""
                                            HumanLabelMapper.errorTagLabel(code) + suffix
                                        }
                                        Text("Pola Error Dominan: ${friendlyPatterns.joinToString()}", style = MaterialTheme.typography.labelMedium, color = LockInColors.Urgent)
                                    }
                                    Text("Aksi Berikutnya: ${rep.prescription}", style = MaterialTheme.typography.labelMedium, color = LockInColors.AccentHi)
                                }
                            }
                            Text("Bedah Soal per Soal", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                            rep.records.forEach { rec ->
                                val probObj = questions.firstOrNull { it.index == rec.questionIndex }?.problem
                                val qText = rec.questionText.ifBlank { probObj?.question.orEmpty() }
                                val stepsList = rec.solutionSteps.ifEmpty { probObj?.solutionSteps.orEmpty() }
                                var showCorrectSteps by remember(rec.questionIndex) { mutableStateOf(!rec.evaluation.isCorrect) }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (rec.evaluation.isCorrect) LockInColors.GoodBg.copy(alpha = 0.65f) else LockInColors.UrgentBg.copy(alpha = 0.72f))
                                        .border(
                                            1.dp,
                                            if (rec.evaluation.isCorrect) LockInColors.Good.copy(alpha = 0.22f) else LockInColors.Urgent.copy(alpha = 0.25f),
                                            RoundedCornerShape(16.dp)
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
                                            "#${rec.questionIndex} · ${rec.topicLabel}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = LockInColors.Ink,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        StatusPill(
                                            text = if (rec.evaluation.isCorrect) "Benar · ${rec.durationSeconds}d" else "${HumanLabelMapper.errorTagLabel(rec.evaluation.errorTag)} · ${rec.durationSeconds}d",
                                            fg = if (rec.evaluation.isCorrect) LockInColors.Good else LockInColors.Urgent,
                                            bg = LockInColors.SurfacePure
                                        )
                                    }

                                    // Full original question shown clearly on every exam record!
                                    if (qText.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(LockInColors.SurfacePure)
                                                .border(0.75.dp, LockInColors.Hairline, RoundedCornerShape(12.dp))
                                                .padding(10.dp)
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text("Soal", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted, fontWeight = FontWeight.SemiBold)
                                                MathRichText(
                                                    text = qText,
                                                    symbolMode = symbolMode,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = LockInColors.Ink
                                                )
                                            }
                                        }
                                    }

                                    // Clean 2-column comparison: Jawabanmu vs Kunci Benar
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(LockInColors.SurfacePure)
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Text("Jawabanmu", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                                            MathRichText(
                                                text = rec.userAnswer,
                                                symbolMode = symbolMode,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (rec.evaluation.isCorrect) LockInColors.Good else LockInColors.Urgent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(LockInColors.SurfacePure)
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Text("Kunci Benar", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                                            MathRichText(
                                                text = rec.expectedDisplay,
                                                symbolMode = symbolMode,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = LockInColors.Good,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    if (!rec.evaluation.isCorrect && rec.evaluation.diagnosticFeedback.isNotBlank()) {
                                        MathRichText(
                                            text = rec.evaluation.diagnosticFeedback,
                                            symbolMode = symbolMode,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LockInColors.Muted
                                        )
                                    }

                                    if (stepsList.isNotEmpty()) {
                                        if (showCorrectSteps) {
                                            VisualMathStepper(
                                                steps = stepsList,
                                                symbolMode = symbolMode,
                                                initiallyExpandedAll = true
                                            )
                                        } else {
                                            LiquidGlassButton(
                                                onClick = { showCorrectSteps = true },
                                                compact = true,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Lihat Pembahasan Visual", style = MaterialTheme.typography.labelSmall, color = LockInColors.AccentHi, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                            LiquidGlassPrimaryButton(
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Selesai & Simpan ke DNA Belajar", color = LockInColors.OnAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            ScholarinConfettiOverlay(
                trigger = examCelebration,
                onDismiss = { examCelebration = null }
            )
        }
    }

    if (showFinishConfirm) {
        val answeredCount = answers.values.count { it.isNotBlank() }
        AlertDialog(
            onDismissRequest = { showFinishConfirm = false },
            title = { Text("Kumpulkan Simulasi Ujian?") },
            text = { Text("Kamu sudah mengisi $answeredCount dari ${questions.size} soal. Setelah dikumpulkan, hasil langsung dibedah dan dicatat ke BKT & Kualifikasi Beasiswa.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFinishConfirm = false
                        if (finalReport != null) return@TextButton
                        val rep = ScholarshipExamBlueprintEngine.gradeMockExam(
                            blueprint = activeBlueprint,
                            items = questions,
                            answersByIndex = answers.toMap(),
                            durationsByIndex = perQuestionSec.toMap(),
                            totalElapsedSeconds = totalElapsedSec.coerceAtLeast(1)
                        )
                        finalReport = rep
                        phase = 2
                        if (rep.verdict != "BELUM_LULUS") {
                            examCelebration = CelebrationTrigger(
                                title = if (rep.verdict == "LULUS_KOMPETITIF") "Lulus Kompetitif! ${rep.scorePercent}%" else "Lulus Ujian! ${rep.scorePercent}%",
                                subtitle = "${rep.correctCount}/${rep.totalQuestions} benar · ${activeBlueprint.shortBadge}",
                                badgeText = HumanLabelMapper.examVerdictLabel(rep.verdict),
                                isGrand = rep.verdict == "LULUS_KOMPETITIF"
                            )
                        }
                        onReportFinished(rep)
                    }
                ) { Text("Kumpulkan", color = LockInColors.AccentHi, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showFinishConfirm = false }) { Text("Lanjut Kerjakan") }
            }
        )
    }
}
