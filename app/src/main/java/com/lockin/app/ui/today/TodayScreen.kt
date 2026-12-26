package com.lockin.app.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lockin.app.ui.FocusNavigationRequest
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lockin.app.R
import com.lockin.app.data.local.StudyScheduleBlockEntity
import com.lockin.app.domain.AppBlockerRuleEvaluator
import com.lockin.app.domain.DailySchedulePlanner
import com.lockin.app.domain.WibTimeConverter
import com.lockin.app.ui.MainUiState
import com.lockin.app.ui.MainViewModel
import com.lockin.app.ui.components.BentoTile
import com.lockin.app.ui.components.CalmBottomSheet
import com.lockin.app.ui.components.CalmProgressBar
import com.lockin.app.ui.components.IosGroupDivider
import com.lockin.app.ui.components.IosInsetGroup
import com.lockin.app.ui.components.IosLargeHeader
import com.lockin.app.ui.components.IosSectionLabel
import com.lockin.app.ui.components.IosSlimBanner
import com.lockin.app.ui.components.LiquidGlassButton
import com.lockin.app.ui.components.LiquidGlassPrimaryButton
import com.lockin.app.ui.components.MetricBentoCard
import com.lockin.app.ui.components.OpalFocusOrb
import com.lockin.app.ui.components.PhosphorIcon
import com.lockin.app.ui.components.QuietSubTabRow
import com.lockin.app.ui.components.StatusPill
import com.lockin.app.ui.components.TintedHeroCard
import com.lockin.app.ui.components.dayOfWeekLabel
import com.lockin.app.ui.components.formatMinuteOfDay
import com.lockin.app.ui.theme.LockInColors
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    state: MainUiState,
    vm: MainViewModel,
    onNavigateToFocus: () -> Unit,
    onNavigateToBlocker: () -> Unit,
    onNavigateToScholarships: () -> Unit,
    onOpenPocketSprint: () -> Unit = {}
) {
    val nowEpoch = System.currentTimeMillis()
    val wibNow = remember(nowEpoch / 60_000L) { ZonedDateTime.now(WibTimeConverter.WIB_ZONE) }
    val wibDate = wibNow.toLocalDate()
    val todayDow = wibDate.dayOfWeek.value
    val tomorrowDate = wibDate.plusDays(1)
    val tomorrowDow = tomorrowDate.dayOfWeek.value
    val tomorrowIso = tomorrowDate.toString()
    val needsEveningTomorrowPlan = wibNow.hour >= 19 && state.settings.lastPlannedDateWib != tomorrowIso
    val dateSubtitle = remember(wibDate, wibNow.hour) {
        val monthShort = wibDate.format(DateTimeFormatter.ofPattern("d MMM", Locale("id", "ID")))
        val greeting = when (wibNow.hour) {
            in 4..10 -> "Selamat pagi"
            in 11..14 -> "Selamat siang"
            in 15..18 -> "Selamat sore"
            else -> "Selamat malam"
        }
        "$greeting · ${dayOfWeekLabel(todayDow)}, $monthShort"
    }
    val todaySchedules = state.recommendedTodaySchedule
    val activeScholarships = state.evaluatedScholarships.filter { it.daysRemaining >= 0 }
    val eligibleList = activeScholarships.filter { it.isEligibleNow }
    val nearest = eligibleList.minByOrNull { it.daysRemaining }
        ?: activeScholarships.minByOrNull { it.daysRemaining }
        ?: state.evaluatedScholarships.firstOrNull()
    val activeScheduleNow = remember(state.schedules, nowEpoch / 60_000L) {
        AppBlockerRuleEvaluator.findActiveStudyBlock(state.schedules, wibNow)
    }
    val shieldActive = state.settings.focusShieldManualOn ||
        (state.settings.blockDuringSchedule && activeScheduleNow != null) ||
        (state.timer.isRunning && state.timer.blockApps)
    val streak = vm.computeStreakDays(state.sessions)
    val updateState by vm.appUpdateState.collectAsStateWithLifecycle()

    var selectedTimelineBlock by remember { mutableStateOf<StudyScheduleBlockEntity?>(null) }
    var showBktSheet by remember { mutableStateOf(false) }
    var showUpdateSheet by remember { mutableStateOf(false) }
    var showSchedulePlannerSheet by remember { mutableStateOf(false) }
    var showQuickAddTodoDialog by remember { mutableStateOf(false) }
    var plannerDayTab by remember { mutableIntStateOf(1) } // 0 = Hari Ini, 1 = Besok
    val haptic = LocalHapticFeedback.current
    val nowMinuteOfDay = wibNow.hour * 60 + wibNow.minute
    val livePulse = rememberInfiniteTransition(label = "todayLiveBeacon")
    val liveBeaconAlpha by livePulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "beaconAlpha"
    )

    val timerProgress = if (state.timer.isRunning && state.timer.totalSeconds > 0) {
        (state.timer.totalSeconds - state.timer.remainingSeconds).toFloat() / state.timer.totalSeconds.toFloat()
    } else if (shieldActive) 1f else 0.16f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            IosLargeHeader(
                title = "Hari Ini",
                subtitle = dateSubtitle,
                trailing = {
                    // Single calm unified status pill (Streak + Shield)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (shieldActive) LockInColors.AccentBg else LockInColors.Surface)
                            .border(
                                0.75.dp,
                                if (shieldActive) LockInColors.Accent.copy(alpha = 0.28f) else LockInColors.Hairline,
                                RoundedCornerShape(50)
                            )
                            .clickable { onNavigateToBlocker() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            PhosphorIcon(R.drawable.ic_fire, tint = LockInColors.Amber, size = 14.dp)
                            Text(
                                text = "${streak} hari",
                                style = MaterialTheme.typography.labelMedium,
                                color = LockInColors.Ink,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(12.dp)
                                .background(LockInColors.Hairline)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            PhosphorIcon(
                                resId = if (shieldActive) R.drawable.ic_shield_check else R.drawable.ic_shield,
                                tint = if (shieldActive) LockInColors.AccentHi else LockInColors.Muted,
                                size = 14.dp
                            )
                            Text(
                                text = if (shieldActive) "On" else "Shield",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (shieldActive) LockInColors.AccentHi else LockInColors.Muted,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            )
        }

        // Ultra-slim 1-line contextual banner ONLY when update or initial placement is pending
        updateState.availableUpdate?.let { upd ->
            item {
                IosSlimBanner(
                    title = "Update ${upd.tagName} tersedia",
                    badge = if (updateState.downloading) "${updateState.downloadProgress}%" else "Detail",
                    onClick = { showUpdateSheet = true }
                )
            }
        }

        if (!state.settings.diagnosticCompleted) {
            item {
                IosSlimBanner(
                    title = "Tes Pemetaan Awal",
                    badge = "6 mnt",
                    onClick = { vm.openDiagnostic() }
                )
            }
        }

        if (needsEveningTomorrowPlan) {
            item {
                IosSlimBanner(
                    title = "Atur jam belajar besok (${dayOfWeekLabel(tomorrowDow)})",
                    badge = "Pilih Jam",
                    onClick = {
                        plannerDayTab = 1
                        showSchedulePlannerSheet = true
                    }
                )
            }
        }

        // Minimal Hero Focus Card (one focal point, phase-tinted ceramic depth)
        item {
            val isDiagnosticHero = !state.timer.isRunning && state.nextAction?.category == "DIAGNOSTIC"
            val effectivePhaseMode = if (state.timer.isRunning) state.timer.mode else "DEEP_WORK"
            val heroAccent = when (effectivePhaseMode) {
                "SHORT_BREAK" -> LockInColors.ShortBreak
                "LONG_BREAK" -> LockInColors.LongBreak
                else -> LockInColors.Accent
            }
            val heroPillText = when {
                state.timer.isRunning && state.timer.mode == "SHORT_BREAK" -> "Istirahat Pendek"
                state.timer.isRunning && state.timer.mode == "LONG_BREAK" -> "Istirahat Panjang"
                state.timer.isRunning -> "Sesi Aktif"
                isDiagnosticHero -> "Langkah 1 · 6 Menit"
                shieldActive -> "Jadwal Terkunci"
                else -> "Siap Fokus"
            }
            TintedHeroCard(accentColor = heroAccent) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StatusPill(
                        text = heroPillText,
                        fg = when (effectivePhaseMode) {
                            "SHORT_BREAK" -> LockInColors.ShortBreak
                            "LONG_BREAK" -> LockInColors.LongBreak
                            else -> LockInColors.AccentHi
                        },
                        bg = LockInColors.SurfacePure.copy(alpha = 0.85f)
                    )
                    Spacer(Modifier.height(14.dp))
                    OpalFocusOrb(
                        isActive = state.timer.isRunning || shieldActive,
                        progress = timerProgress,
                        phaseMode = effectivePhaseMode,
                        centerLabel = if (state.timer.isRunning) {
                            String.format("%02d:%02d", state.timer.remainingSeconds / 60, state.timer.remainingSeconds % 60)
                        } else if (isDiagnosticHero) "6m"
                        else if (shieldActive) "Aktif" else "${state.nextAction?.suggestedMinutes ?: 45}m",
                        centerSub = when {
                            state.timer.isRunning && state.timer.mode == "SHORT_BREAK" -> "Istirahat"
                            state.timer.isRunning && state.timer.mode == "LONG_BREAK" -> "Istirahat Panjang"
                            isDiagnosticHero -> "Langkah 1"
                            state.timer.isRunning && !state.timer.blockApps -> "Belajar Tambahan"
                            shieldActive -> "Jam Belajar Terkunci"
                            else -> "Sesi Berikutnya"
                        },
                        size = 188.dp,
                        onClick = {
                            when {
                                state.timer.isRunning -> {
                                    vm.requestFocusNavigation(FocusNavigationRequest(subTab = 0))
                                    onNavigateToFocus()
                                }
                                isDiagnosticHero || !state.settings.diagnosticCompleted -> vm.openDiagnostic()
                                else -> {
                                    vm.requestFocusNavigation(FocusNavigationRequest(subTab = 0))
                                    onNavigateToFocus()
                                }
                            }
                        }
                    )

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = state.nextAction?.title ?: "Deep Work Session",
                        style = MaterialTheme.typography.titleMedium,
                        color = LockInColors.Ink,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(16.dp))

                    LiquidGlassPrimaryButton(
                        onClick = {
                            val rec = state.nextAction
                            if (state.timer.isRunning) {
                                vm.requestFocusNavigation(FocusNavigationRequest(subTab = 0))
                                onNavigateToFocus()
                                return@LiquidGlassPrimaryButton
                            }
                            if (rec?.category == "DIAGNOSTIC") {
                                vm.openDiagnostic()
                                return@LiquidGlassPrimaryButton
                            }
                            if (rec?.category == "ADMIN") {
                                vm.requestScholarshipTab(3)
                                onNavigateToScholarships()
                                return@LiquidGlassPrimaryButton
                            }
                            if (rec != null) {
                                when {
                                    rec.linkedId == "eng_academic_writing" -> {
                                        vm.requestFocusNavigation(FocusNavigationRequest(subTab = 3, nodeId = rec.linkedId))
                                    }
                                    rec.category == "ENGLISH" -> {
                                        val om = if (rec.linkedId == "eng_interview_academic") 2 else 0
                                        vm.requestFocusNavigation(FocusNavigationRequest(subTab = 1, oralMode = om, nodeId = rec.linkedId))
                                    }
                                    else -> {
                                        vm.startFocusSession(
                                            title = rec.title,
                                            category = rec.category,
                                            linkedId = rec.linkedId,
                                            mode = "DEEP_WORK",
                                            minutes = rec.suggestedMinutes
                                        )
                                        vm.requestFocusNavigation(
                                            FocusNavigationRequest(
                                                subTab = 0,
                                                nodeId = rec.linkedId,
                                                targetTitle = rec.title,
                                                category = rec.category
                                            )
                                        )
                                    }
                                }
                            }
                            onNavigateToFocus()
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        PhosphorIcon(R.drawable.ic_play, tint = LockInColors.OnAccent, size = 15.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                state.timer.isRunning -> "Buka Timer"
                                isDiagnosticHero -> "Mulai Tes Awal"
                                else -> "Mulai Fokus"
                            },
                            color = LockInColors.OnAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Zero-Friction Out-of-Home "Mode Saku · 2 Menit" + Live Social Quota Card
        item {
            val bank = state.studyBank
            val spentMin = bank.spentTodaySeconds / 60
            val quotaFrac = if (bank.dailyCapMinutes > 0) (spentMin.toFloat() / bank.dailyCapMinutes.toFloat()).coerceIn(0f, 1f) else 0f
            TintedHeroCard(accentColor = LockInColors.Accent, cornerRadius = 24.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(LockInColors.SurfacePure.copy(alpha = 0.88f)),
                                contentAlignment = Alignment.Center
                            ) {
                                PhosphorIcon(R.drawable.ic_sparkles, tint = LockInColors.AccentHi, size = 16.dp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mode Saku · 2 Menit", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "1 soal cepat tanpa buku · +${bank.quizRewardMinutes}m kuota sosmed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LockInColors.Muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = "Saldo ${bank.formattedBalance}",
                            fg = if (bank.balanceSeconds > 0) LockInColors.Good else LockInColors.AccentHi,
                            bg = LockInColors.SurfacePure.copy(alpha = 0.9f)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CalmProgressBar(
                            progress = quotaFrac,
                            color = LockInColors.Accent,
                            trackColor = LockInColors.SurfacePure.copy(alpha = 0.72f),
                            height = 4.dp
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Kuota sosmed terpakai", style = MaterialTheme.typography.labelSmall, color = LockInColors.Subtle)
                            Text("${spentMin}/${bank.dailyCapMinutes} mnt", style = MaterialTheme.typography.labelSmall, color = LockInColors.AccentHi, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassPrimaryButton(
                            onClick = onOpenPocketSprint,
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text("Mulai Soal Kilat", color = LockInColors.OnAccent, fontWeight = FontWeight.SemiBold)
                        }
                        LiquidGlassButton(
                            onClick = onNavigateToBlocker,
                            compact = true
                        ) {
                            Text("Atur", style = MaterialTheme.typography.labelMedium, color = LockInColors.Ink)
                        }
                    }
                }
            }
        }

        // Verified External Study Tracker Card (Gemini / ChatGPT / Claude / YouTube / Chrome -> Active Recall Bridge)
        if (state.externalStudy.totalCreditedMinutes > 0) {
            item {
                val ext = state.externalStudy
                BentoTile(accentGlow = LockInColors.Good) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Belajar di Luar App", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                            StatusPill("+${ext.totalCreditedMinutes} mnt", fg = LockInColors.Good, bg = LockInColors.GoodBg)
                        }
                        Text(
                            text = ext.summaryText.ifBlank { "Belajar lewat Gemini, ChatGPT, Claude, YouTube, dan Chrome tercatat otomatis." },
                            style = MaterialTheme.typography.bodySmall,
                            color = LockInColors.Muted
                        )
                        LiquidGlassButton(
                            onClick = onOpenPocketSprint,
                            compact = true,
                            tint = LockInColors.AccentHi,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Kunci Ingatan · 1 Soal", color = LockInColors.AccentHi, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Minimal 2-Column Apple Health-style Metric Strip (tap either tile for details)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricBentoCard(
                    label = "Kesiapan",
                    value = "${state.adaptivePlan.overallReadinessPercent}%",
                    subtitle = state.adaptivePlan.topFocusNode?.title?.substringAfter(": ")?.trim() ?: "Kesiapan Belajar",
                    iconRes = R.drawable.ic_chart,
                    ringPercent = state.adaptivePlan.overallReadinessPercent,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = { showBktSheet = true }
                )

                MetricBentoCard(
                    label = "Target",
                    value = if (nearest != null && nearest.daysRemaining >= 0) "${nearest.daysRemaining}h" else "${state.dynamicProfile.verifiedDocsCount}/${state.dynamicProfile.totalDocsCount}",
                    subtitle = nearest?.scholarship?.name
                        ?.removePrefix("SH: ")
                        ?.removePrefix("University of ")
                        ?: "Berkas ${state.dynamicProfile.verifiedDocsCount}/${state.dynamicProfile.totalDocsCount}",
                    iconRes = R.drawable.ic_graduation,
                    accentColor = LockInColors.LongBreak,
                    accentBg = LockInColors.LongBreakBg,
                    progressFraction = nearest?.let { it.completionPercent / 100f },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = onNavigateToScholarships
                )
            }
        }

        // Structured / Tiimo-Inspired Live Vertical Todo-List Timeline with animated completion effects
        item {
            val doneIds = state.completedTodayScheduleIds
            val realTodoBlocks = todaySchedules.filter { it.category != "DIAGNOSTIC" }
            val doneCount = realTodoBlocks.count { it.id in doneIds }
            val totalCount = realTodoBlocks.size
            val doneFraction = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Jadwal & Todo Hari Ini",
                            style = MaterialTheme.typography.labelMedium,
                            color = LockInColors.Muted,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (totalCount > 0) {
                            StatusPill(
                                text = if (doneCount >= totalCount) "✓ $doneCount/$totalCount Beres" else "$doneCount/$totalCount selesai",
                                fg = if (doneCount >= totalCount) LockInColors.Good else LockInColors.AccentHi,
                                bg = if (doneCount >= totalCount) LockInColors.GoodBg else LockInColors.AccentBg
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "+ Tugas",
                            style = MaterialTheme.typography.labelMedium,
                            color = LockInColors.Accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showQuickAddTodoDialog = true }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                        Text(
                            text = "Atur Waktu",
                            style = MaterialTheme.typography.labelMedium,
                            color = LockInColors.Muted,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    plannerDayTab = if (wibNow.hour >= 19) 1 else 0
                                    showSchedulePlannerSheet = true
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                if (totalCount > 0) {
                    CalmProgressBar(
                        progress = doneFraction,
                        color = LockInColors.Good,
                        height = 5.dp
                    )
                }

                IosInsetGroup {
                    todaySchedules.forEachIndexed { idx, block ->
                        val isDiagnostic = block.category == "DIAGNOSTIC"
                        val isDone = !isDiagnostic && block.id in doneIds
                        val endMin = block.startMinuteOfDay + block.durationMinutes
                        val isLiveNow = !isDiagnostic && !isDone && block.isEnabled &&
                            nowMinuteOfDay in block.startMinuteOfDay until endMin
                        val isMissed = !isDiagnostic && !isDone && block.isEnabled &&
                            nowMinuteOfDay >= endMin
                        val remainingMin = (endMin - nowMinuteOfDay).coerceAtLeast(0)
                        val elapsedFrac = if (isLiveNow && block.durationMinutes > 0) {
                            ((nowMinuteOfDay - block.startMinuteOfDay).toFloat() / block.durationMinutes.toFloat()).coerceIn(0.05f, 1f)
                        } else 0f

                        val startClock = if (isDiagnostic) "Awal" else formatMinuteOfDay(block.startMinuteOfDay)
                        val rowBg by animateColorAsState(
                            targetValue = when {
                                isLiveNow -> LockInColors.AccentBg.copy(alpha = 0.55f)
                                isDone -> LockInColors.Bg.copy(alpha = 0.45f)
                                else -> androidx.compose.ui.graphics.Color.Transparent
                            },
                            animationSpec = tween(220),
                            label = "todoRowBg"
                        )
                        val checkScale by animateFloatAsState(
                            targetValue = if (isDone) 1f else 0.94f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = 460f),
                            label = "todoCheckScale"
                        )
                        val rowAlpha by animateFloatAsState(
                            targetValue = if (isDone) 0.58f else 1f,
                            animationSpec = tween(240),
                            label = "todoRowAlpha"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .background(rowBg)
                                .clickable {
                                    if (isDiagnostic) vm.openDiagnostic() else selectedTimelineBlock = block
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Chronological time spine column
                            Text(
                                text = startClock,
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isLiveNow -> LockInColors.AccentHi
                                    isDone -> LockInColors.Subtle
                                    else -> LockInColors.Muted
                                },
                                fontWeight = if (isLiveNow) FontWeight.Bold else FontWeight.SemiBold,
                                modifier = Modifier.width(44.dp).padding(vertical = 13.dp)
                            )

                            // Structured vertical spine + interactive circular checkbox / pulsing live beacon
                            Box(
                                modifier = Modifier
                                    .width(30.dp)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                // Connecting spine lines above/below checkbox
                                Column(
                                    modifier = Modifier.fillMaxHeight().width(2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .width(1.6.dp)
                                            .background(
                                                if (idx == 0) androidx.compose.ui.graphics.Color.Transparent
                                                else if (isDone) LockInColors.Good.copy(alpha = 0.45f)
                                                else LockInColors.Hairline
                                            )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .width(1.6.dp)
                                            .background(
                                                if (idx == todaySchedules.lastIndex) androidx.compose.ui.graphics.Color.Transparent
                                                else if (isDone) LockInColors.Good.copy(alpha = 0.45f)
                                                else LockInColors.Hairline
                                            )
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .graphicsLayer {
                                            scaleX = checkScale
                                            scaleY = checkScale
                                        }
                                        .clickable(enabled = !isDiagnostic) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            vm.toggleTodayScheduleCompleted(block)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isLiveNow) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(LockInColors.Accent.copy(alpha = liveBeaconAlpha * 0.35f))
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isDone -> LockInColors.Good
                                                    isDiagnostic -> LockInColors.AmberBg
                                                    isLiveNow -> LockInColors.SurfacePure
                                                    else -> LockInColors.SurfacePure
                                                }
                                            )
                                            .border(
                                                width = if (isLiveNow) 2.2.dp else 1.5.dp,
                                                color = when {
                                                    isDone -> LockInColors.Good
                                                    isDiagnostic -> LockInColors.Amber
                                                    isLiveNow -> LockInColors.Accent
                                                    isMissed -> LockInColors.Amber.copy(alpha = 0.65f)
                                                    else -> LockInColors.Border
                                                },
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isDone) {
                                            Canvas(modifier = Modifier.size(12.dp)) {
                                                val w = size.width
                                                val h = size.height
                                                val path = Path().apply {
                                                    moveTo(w * 0.16f, h * 0.52f)
                                                    lineTo(w * 0.42f, h * 0.78f)
                                                    lineTo(w * 0.86f, h * 0.24f)
                                                }
                                                drawPath(
                                                    path = path,
                                                    color = LockInColors.OnAccent,
                                                    style = Stroke(
                                                        width = 2.1.dp.toPx(),
                                                        cap = StrokeCap.Round,
                                                        join = StrokeJoin.Round
                                                    )
                                                )
                                            }
                                        } else if (isLiveNow) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(LockInColors.Accent)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.width(10.dp))

                            Column(
                                modifier = Modifier.weight(1f).alpha(rowAlpha).padding(vertical = 13.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = block.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isDone) LockInColors.Muted else LockInColors.Ink,
                                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${block.durationMinutes} mnt",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LockInColors.Subtle
                                    )
                                    when {
                                        isDone -> Text("· Selesai", style = MaterialTheme.typography.labelSmall, color = LockInColors.Good, fontWeight = FontWeight.SemiBold)
                                        isLiveNow -> Text("· Sedang jalan · sisa ${remainingMin}m", style = MaterialTheme.typography.labelSmall, color = LockInColors.AccentHi, fontWeight = FontWeight.Bold)
                                        isMissed -> Text("· Terlewat", style = MaterialTheme.typography.labelSmall, color = LockInColors.Amber, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                if (isLiveNow) {
                                    Spacer(Modifier.height(2.dp))
                                    CalmProgressBar(
                                        progress = elapsedFrac,
                                        color = LockInColors.Accent,
                                        height = 3.5.dp
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            PhosphorIcon(R.drawable.ic_caret_right, tint = LockInColors.Subtle, size = 15.dp)
                        }
                        if (idx < todaySchedules.lastIndex) {
                            IosGroupDivider(startIndent = 92.dp)
                        }
                    }
                }
            }
        }
    }

    // Progressive Disclosure Sheet 1: Schedule Block Details
    selectedTimelineBlock?.let { block ->
        val detail = remember(block.id, state.masteryNodes, state.projects, state.documents, state.weaknessReport) {
            DailySchedulePlanner.buildDetailForBlock(
                block = block,
                masteryNodes = state.masteryNodes,
                projects = state.projects,
                documents = state.documents,
                weaknessReport = state.weaknessReport
            )
        }
        CalmBottomSheet(
            onDismissRequest = { selectedTimelineBlock = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(detail.timeWindowWib, fg = LockInColors.AccentHi, bg = LockInColors.AccentBg)
                    StatusPill(detail.modeType, fg = LockInColors.Muted, bg = LockInColors.SurfaceAlt)
                }

                Text(block.title, style = MaterialTheme.typography.titleLarge, color = LockInColors.Ink)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(LockInColors.Bg)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Progres", style = MaterialTheme.typography.labelMedium, color = LockInColors.Muted)
                        Text(detail.linkedProgressText, style = MaterialTheme.typography.labelMedium, color = LockInColors.AccentHi, fontWeight = FontWeight.SemiBold)
                    }
                    CalmProgressBar(
                        progress = detail.linkedProgressRatio,
                        color = LockInColors.Accent,
                        trackColor = LockInColors.SurfaceAlt
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(detail.actionTitle, style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                    detail.actionSteps.forEachIndexed { i, step ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text("${i + 1}.", style = MaterialTheme.typography.bodyMedium, color = LockInColors.Accent, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(8.dp))
                            Text(step, style = MaterialTheme.typography.bodyMedium, color = LockInColors.Muted)
                        }
                    }
                }

                if (detail.weaknessTip.isNotBlank()) {
                    Text(
                        text = detail.weaknessTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = LockInColors.Muted
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (block.category in setOf("MATH", "PHYSICS")) {
                        LiquidGlassButton(
                            onClick = {
                                val p = block.title
                                selectedTimelineBlock = null
                                vm.openScratchpad(p) {}
                            },
                            modifier = Modifier.weight(0.42f)
                        ) {
                            PhosphorIcon(R.drawable.ic_pencil, tint = LockInColors.Ink, size = 15.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("Coretan", color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    LiquidGlassPrimaryButton(
                        onClick = {
                            selectedTimelineBlock = null
                            when {
                                block.category == "ADMIN" -> {
                                    vm.requestScholarshipTab(3)
                                    onNavigateToScholarships()
                                }
                                block.linkedId == "eng_academic_writing" -> {
                                    vm.requestFocusNavigation(FocusNavigationRequest(subTab = 3, nodeId = block.linkedId))
                                    onNavigateToFocus()
                                }
                                block.category == "ENGLISH" -> {
                                    val om = if (block.linkedId == "eng_interview_academic") 2 else 0
                                    vm.requestFocusNavigation(FocusNavigationRequest(subTab = 1, oralMode = om, nodeId = block.linkedId))
                                    onNavigateToFocus()
                                }
                                else -> {
                                    if (!state.timer.isRunning) {
                                        vm.startFocusSession(
                                            title = block.title,
                                            category = block.category,
                                            linkedId = block.linkedId,
                                            mode = "DEEP_WORK",
                                            minutes = block.durationMinutes
                                        )
                                    }
                                    vm.requestFocusNavigation(
                                        FocusNavigationRequest(
                                            subTab = if (block.category in setOf("MATH", "PHYSICS")) 2 else 0,
                                            nodeId = block.linkedId.takeIf { it.isNotBlank() },
                                            targetTitle = block.title,
                                            category = block.category
                                        )
                                    )
                                    onNavigateToFocus()
                                }
                            }
                        },
                        modifier = Modifier.weight(0.58f)
                    ) {
                        PhosphorIcon(R.drawable.ic_zap, tint = LockInColors.OnAccent, size = 15.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (block.category == "ADMIN") "Buka Vault" else "Mulai Blok",
                            color = LockInColors.OnAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    // Progressive Disclosure Sheet 2: BKT Adaptive Guidance
    if (showBktSheet) {
        val plan = state.adaptivePlan
        CalmBottomSheet(
            onDismissRequest = { showBktSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Panduan Adaptif BKT", style = MaterialTheme.typography.titleLarge, color = LockInColors.Ink)
                    StatusPill("${plan.overallReadinessPercent}% Siap", fg = LockInColors.AccentHi, bg = LockInColors.AccentBg)
                }
                Text(plan.headlineGuidance, style = MaterialTheme.typography.bodyMedium, color = LockInColors.Muted)

                plan.skillStates.forEach { sk ->
                    val isLocked = !sk.prerequisitesMet
                    val isUnmeasured = !sk.hasRealPractice && sk.attemptsCount == 0
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(sk.title, style = MaterialTheme.typography.bodyMedium, color = if (isLocked) LockInColors.Subtle else LockInColors.Ink, fontWeight = FontWeight.Medium)
                            Text(
                                text = when {
                                    isLocked -> "Terkunci"
                                    isUnmeasured -> "Belum diukur"
                                    else -> "${sk.effectiveMasteryPercent}%"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isLocked -> LockInColors.Subtle
                                    sk.status == "PERLU PONDASI" -> LockInColors.Urgent
                                    else -> LockInColors.Muted
                                }
                            )
                        }
                        CalmProgressBar(
                            progress = if (isLocked || isUnmeasured) 0f else sk.effectiveMasteryPercent / 100f,
                            color = if (sk.needsSpacedReview) LockInColors.ShortBreak else LockInColors.Accent
                        )
                    }
                }

                LiquidGlassPrimaryButton(
                    onClick = {
                        showBktSheet = false
                        if (!state.settings.diagnosticCompleted) vm.openDiagnostic() else onNavigateToFocus()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (!state.settings.diagnosticCompleted) "Mulai Pemetaan Awal" else "Lanjut Latihan",
                        color = LockInColors.OnAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Progressive Disclosure Sheet 3: Safe Auto-Update
    if (showUpdateSheet && updateState.availableUpdate != null) {
        val upd = updateState.availableUpdate!!
        val sessionActive = state.timer.isRunning || state.oralMeter.isRecording
        CalmBottomSheet(
            onDismissRequest = { showUpdateSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Update ${upd.tagName}", style = MaterialTheme.typography.titleLarge, color = LockInColors.Ink)
                    StatusPill("Data Aman", fg = LockInColors.AccentHi, bg = LockInColors.AccentBg)
                }
                Text(
                    text = upd.releaseNotes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LockInColors.Muted
                )
                Text(
                    text = "SHA-256 diverifikasi otomatis dan data BKT dicadangkan sebelum pemasangan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LockInColors.Subtle
                )
                updateState.statusMessage?.takeIf { it.isNotBlank() }?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (msg.contains("gagal", true) || msg.contains("tidak cocok", true)) LockInColors.Urgent else LockInColors.AccentHi
                    )
                }
                if (updateState.downloading) {
                    CalmProgressBar(
                        progress = (updateState.downloadProgress / 100f).coerceIn(0f, 1f),
                        color = LockInColors.Accent
                    )
                    Text("Mengunduh ${updateState.downloadProgress}%...", style = MaterialTheme.typography.labelMedium, color = LockInColors.Muted)
                } else {
                    if (sessionActive) {
                        Text("Jeda sesi fokus atau rekaman suara dulu sebelum memasang update.", style = MaterialTheme.typography.labelMedium, color = LockInColors.Amber)
                    }
                    LiquidGlassPrimaryButton(
                        onClick = { vm.downloadAndInstallUpdate() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !sessionActive
                    ) {
                        Text(
                            text = when {
                                updateState.needsInstallPermission -> "Izinkan & Pasang"
                                updateState.verifiedApkPath != null -> "Pasang Sekarang"
                                else -> "Update Aman"
                            },
                            color = LockInColors.OnAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Progressive Disclosure Sheet 4: Flexible Nightly & Daily Time Picker (Fixed System Duration, User Picks Clock Times)
    if (showSchedulePlannerSheet) {
        val draftByDow = remember { mutableStateMapOf<Int, List<StudyScheduleBlockEntity>>() }
        val targetDow = if (plannerDayTab == 0) todayDow else tomorrowDow
        val rawBase = if (plannerDayTab == 0) {
            state.schedules.filter { it.dayOfWeek == todayDow }.ifEmpty { state.recommendedTodaySchedule.filter { it.category != "DIAGNOSTIC" } }
        } else {
            state.schedules.filter { it.dayOfWeek == tomorrowDow }.ifEmpty { state.recommendedTomorrowSchedule }
        }
        val initialForDow = remember(targetDow, state.schedules) {
            DailySchedulePlanner.buildRecommendedDailyScheduleForDay(
                dayOfWeek = targetDow,
                existingForDay = rawBase.map { it.copy(isEnabled = true) },
                weaknessReport = state.weaknessReport,
                adaptivePlan = state.adaptivePlan,
                diagnosticCompleted = true
            ).map { rec ->
                val saved = rawBase.firstOrNull { it.id == rec.id }
                if (saved != null) rec.copy(isEnabled = saved.isEnabled) else rec
            }
        }
        val draftBlocks = draftByDow[targetDow] ?: initialForDow
        fun updateDraft(newList: List<StudyScheduleBlockEntity>) {
            draftByDow[targetDow] = newList
        }

        val enabledSorted = draftBlocks.filter { it.isEnabled }.sortedBy { it.startMinuteOfDay }
        val hasOverlap = enabledSorted.zipWithNext().any { (a, b) ->
            (a.startMinuteOfDay + a.durationMinutes) > b.startMinuteOfDay
        }

        CalmBottomSheet(
            onDismissRequest = { showSchedulePlannerSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Atur Jam Belajar", style = MaterialTheme.typography.titleLarge, color = LockInColors.Ink)
                Text(
                    "Materi dan durasi sudah disusun sistem. Pilih jam mulai di sela kuliah atau kegiatanmu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LockInColors.Muted
                )

                QuietSubTabRow(
                    options = listOf("Hari Ini (${dayOfWeekLabel(todayDow)})", "Besok (${dayOfWeekLabel(tomorrowDow)})"),
                    selectedIndex = plannerDayTab,
                    onSelect = { plannerDayTab = it }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    draftBlocks.forEachIndexed { idx, block ->
                        val endMin = (block.startMinuteOfDay + block.durationMinutes).coerceAtMost(23 * 60 + 55)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(LockInColors.Bg)
                                .border(0.75.dp, LockInColors.Hairline, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = block.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (block.isEnabled) LockInColors.Ink else LockInColors.Subtle,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Durasi tetap: ${block.durationMinutes} mnt",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LockInColors.Accent
                                    )
                                }
                                Switch(
                                    checked = block.isEnabled,
                                    onCheckedChange = { on ->
                                        updateDraft(draftBlocks.mapIndexed { i, b ->
                                            if (i == idx) b.copy(isEnabled = on) else b
                                        })
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = LockInColors.SurfacePure,
                                        checkedTrackColor = LockInColors.Accent,
                                        uncheckedThumbColor = LockInColors.SurfacePure,
                                        uncheckedTrackColor = LockInColors.SurfaceAlt,
                                        uncheckedBorderColor = LockInColors.Border
                                    )
                                )
                            }

                            if (block.isEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LockInColors.SurfaceAlt)
                                            .clickable {
                                                updateDraft(draftBlocks.mapIndexed { i, b ->
                                                    if (i == idx) b.copy(startMinuteOfDay = (b.startMinuteOfDay - 15).coerceAtLeast(300)) else b
                                                })
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text("-15m", style = MaterialTheme.typography.labelMedium, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                                    }

                                    Text(
                                        text = "${formatMinuteOfDay(block.startMinuteOfDay)} - ${formatMinuteOfDay(endMin)} WIB",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = LockInColors.Ink,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LockInColors.SurfaceAlt)
                                            .clickable {
                                                updateDraft(draftBlocks.mapIndexed { i, b ->
                                                    val maxStart = (24 * 60 - b.durationMinutes).coerceAtLeast(300)
                                                    if (i == idx) b.copy(startMinuteOfDay = (b.startMinuteOfDay + 15).coerceAtMost(maxStart)) else b
                                                })
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text("+15m", style = MaterialTheme.typography.labelMedium, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("07:00" to 420, "13:00" to 780, "16:30" to 990, "19:30" to 1170, "21:00" to 1260).forEach { (lbl, mins) ->
                                        val chosen = block.startMinuteOfDay == mins
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (chosen) LockInColors.AccentBg else LockInColors.SurfacePure)
                                                .border(0.75.dp, if (chosen) LockInColors.Accent else LockInColors.Hairline, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    updateDraft(draftBlocks.mapIndexed { i, b ->
                                                        if (i == idx) {
                                                            val maxStart = (24 * 60 - b.durationMinutes).coerceAtLeast(0)
                                                            b.copy(startMinuteOfDay = mins.coerceAtMost(maxStart))
                                                        } else b
                                                    })
                                                }
                                                .padding(vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (chosen) LockInColors.AccentHi else LockInColors.Muted,
                                                fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = LockInColors.Hairline, thickness = 0.75.dp)

                if (hasOverlap) {
                    Text(
                        text = "Ada dua blok aktif yang waktunya bertabrakan. Geser salah satu jam sebelum menyimpan.",
                        style = MaterialTheme.typography.labelMedium,
                        color = LockInColors.Urgent
                    )
                }

                var pendingPlannerStrictSave by remember { mutableStateOf<(() -> Unit)?>(null) }

                LiquidGlassPrimaryButton(
                    onClick = {
                        val commitSave = {
                            draftByDow.forEach { (dowKey, blocksForDow) ->
                                vm.saveScheduleTimesForDay(
                                    dayOfWeek = dowKey,
                                    updatedBlocks = blocksForDow,
                                    markPlannedDateIso = if (dowKey == tomorrowDow) tomorrowIso else null
                                )
                            }
                            if (targetDow !in draftByDow) {
                                vm.saveScheduleTimesForDay(
                                    dayOfWeek = targetDow,
                                    updatedBlocks = draftBlocks,
                                    markPlannedDateIso = if (plannerDayTab == 1) tomorrowIso else null
                                )
                            }
                            showSchedulePlannerSheet = false
                        }
                        val editedTodayActive = state.settings.strictModeEnabled &&
                            activeScheduleNow != null &&
                            (todayDow in draftByDow || targetDow == todayDow)
                        if (editedTodayActive) {
                            pendingPlannerStrictSave = commitSave
                        } else {
                            commitSave()
                        }
                    },
                    enabled = !hasOverlap,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Simpan Jadwal", color = LockInColors.OnAccent, fontWeight = FontWeight.SemiBold)
                }
                pendingPlannerStrictSave?.let { onConfirm ->
                    com.lockin.app.ui.recap.StrictFrictionConfirmDialog(
                        actionLabel = "Ubah Jadwal Saat Blok Aktif",
                        onDismiss = { pendingPlannerStrictSave = null },
                        onPassed = {
                            pendingPlannerStrictSave = null
                            onConfirm()
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    // Quick-Add Today Todo Dialog (+ Tugas)
    if (showQuickAddTodoDialog) {
        var todoTitle by remember { mutableStateOf("") }
        var todoDur by remember { mutableIntStateOf(30) }
        var todoCat by remember { mutableStateOf("MATH") }
        AlertDialog(
            onDismissRequest = { showQuickAddTodoDialog = false },
            title = { Text("Tambah Todo Hari Ini") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = todoTitle,
                        onValueChange = { todoTitle = it },
                        label = { Text("Apa yang mau diselesaikan?") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Durasi", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 45, 60).forEach { m ->
                            com.lockin.app.ui.components.QuietChip(
                                label = "${m}m",
                                active = todoDur == m,
                                onClick = { todoDur = m }
                            )
                        }
                    }
                    Text("Bidang", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("MATH" to "Matematika", "PHYSICS" to "Fisika", "ENGLISH" to "Inggris", "PROJECT" to "Proyek").forEach { (code, lbl) ->
                            com.lockin.app.ui.components.QuietChip(
                                label = lbl,
                                active = todoCat == code,
                                onClick = { todoCat = code }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = todoTitle.isNotBlank(),
                    onClick = {
                        vm.addScheduleBlock(
                            dayOfWeek = todayDow,
                            hour = (wibNow.hour + 1).coerceIn(0, 23),
                            minute = 0,
                            durationMinutes = todoDur,
                            category = todoCat,
                            title = todoTitle.trim(),
                            autoBlock = false
                        )
                        showQuickAddTodoDialog = false
                    }
                ) { Text("Tambah", color = LockInColors.AccentHi, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showQuickAddTodoDialog = false }) { Text("Batal") }
            }
        )
    }
}
