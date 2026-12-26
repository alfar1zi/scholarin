package com.lockin.app.ui.recap

import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lockin.app.BuildConfig
import com.lockin.app.R
import com.lockin.app.domain.WidgetDataAggregator
import com.lockin.app.domain.WibTimeConverter
import com.lockin.app.widget.ActivityHeatmapWidgetProvider
import com.lockin.app.widget.DailyVibeWidgetProvider
import com.lockin.app.widget.FlashQuizWidgetProvider
import com.lockin.app.widget.ScholarshipCountdownWidgetProvider
import com.lockin.app.widget.WidgetStickerRenderer
import com.lockin.app.ui.MainUiState
import com.lockin.app.ui.MainViewModel
import com.lockin.app.ui.components.BentoTile
import com.lockin.app.ui.components.CalmBottomSheet
import com.lockin.app.ui.components.CalmProgressBar
import com.lockin.app.ui.components.CompactSlidingToggle
import com.lockin.app.ui.components.IosDisclosureRow
import com.lockin.app.ui.components.IosGroupDivider
import com.lockin.app.ui.components.IosInsetGroup
import com.lockin.app.ui.components.IosLargeHeader
import com.lockin.app.ui.components.IosSectionLabel
import com.lockin.app.ui.components.LiquidGlassButton
import com.lockin.app.ui.components.LiquidGlassPrimaryButton
import com.lockin.app.ui.components.MetricBentoCard
import com.lockin.app.ui.components.PhosphorIcon
import com.lockin.app.ui.components.StatusPill
import com.lockin.app.ui.components.dayOfWeekLabel
import com.lockin.app.ui.theme.LockInColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecapScreen(
    state: MainUiState,
    vm: MainViewModel,
    onOpenBlocker: (() -> Unit)? = null
) {
    var showBlockerSettings by rememberSaveable { mutableStateOf(false) }
    var periodIdx by rememberSaveable { mutableIntStateOf(0) }
    var showBktWeaknessSheet by remember { mutableStateOf(false) }
    var showRecursiveDnaSheet by remember { mutableStateOf(false) }
    var showBackupSheet by remember { mutableStateOf(false) }
    var showUpdateSheet by remember { mutableStateOf(false) }
    var showAiCoachSheet by remember { mutableStateOf(false) }
    var showWidgetsSheet by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showEmailLinkDialog by remember { mutableStateOf(false) }
    var manualEmail by remember(state.settings.googleEmail) { mutableStateOf(state.settings.googleEmail) }
    var apiKeyDraft by remember(state.settings.geminiApiKey) { mutableStateOf(state.settings.geminiApiKey) }
    val periodDays = if (periodIdx == 0) 7 else 30
    val updateState by vm.appUpdateState.collectAsStateWithLifecycle()
    val aiCoachState by vm.aiCoachState.collectAsStateWithLifecycle()

    val accountPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val email = res.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME).orEmpty()
            if (email.isNotBlank()) {
                vm.signInWithGoogleAccount(email, email.substringBefore("@"), "Google Account")
            } else {
                showEmailLinkDialog = true
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) vm.exportBackupToUri(uri)
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.restoreBackupFromUri(uri)
    }

    if (showBlockerSettings) {
        BlockerSettingsScreen(state = state, vm = vm, onBack = { showBlockerSettings = false })
        return
    }

    val now = System.currentTimeMillis()
    val startWindow = now - periodDays * 86_400_000L
    val periodSessions = state.sessions.filter { it.startedAtEpoch >= startWindow }
    val totalMinutes = periodSessions.sumOf { it.durationSeconds } / 60
    val blockedCount = state.blockedAttempts.count { it.timestampEpoch >= startWindow && !it.bypassed }
    val streakDays = vm.computeStreakDays(state.sessions)

    val zone = com.lockin.app.domain.WibTimeConverter.WIB_ZONE
    val today = LocalDate.now(zone)
    val chartBuckets = if (periodDays == 7) {
        (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val hrs = (periodSessions
                .filter { Instant.ofEpochMilli(it.startedAtEpoch).atZone(zone).toLocalDate() == d }
                .sumOf { it.durationSeconds } / 3600f)
            dayOfWeekLabel(d.dayOfWeek.value) to hrs
        }
    } else {
        // 6 clean 5-day buckets for 30-day overview
        (5 downTo 0).map { bucketIdx ->
            val endDay = today.minusDays((bucketIdx * 5).toLong())
            val startDay = endDay.minusDays(4)
            val hrs = periodSessions.filter {
                val ld = Instant.ofEpochMilli(it.startedAtEpoch).atZone(zone).toLocalDate()
                !ld.isBefore(startDay) && !ld.isAfter(endDay)
            }.sumOf { it.durationSeconds } / 3600f
            "${endDay.dayOfMonth}/${endDay.monthValue}" to hrs
        }
    }

    val isSignedIn = state.settings.googleEmail.isNotBlank()
    val availUpdate = updateState.availableUpdate
    val readinessPct = state.adaptivePlan.overallReadinessPercent

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            IosLargeHeader(
                title = "Recap",
                trailing = {
                    CompactSlidingToggle(
                        options = "7 Hari" to "30 Hari",
                        selectedIndex = periodIdx,
                        onSelect = { periodIdx = it }
                    )
                }
            )
        }

        // Apple Health-Style Clean 2x2 Metric Grid with icon badges & micro-ring
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                ) {
                    MetricBentoCard(
                        label = "Fokus",
                        value = "${totalMinutes / 60}j ${totalMinutes % 60}m",
                        subtitle = "${periodSessions.size} sesi",
                        iconRes = R.drawable.ic_timer,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    MetricBentoCard(
                        label = "Streak",
                        value = "$streakDays hari",
                        subtitle = "Konsistensi",
                        iconRes = R.drawable.ic_fire,
                        accentColor = LockInColors.LongBreak,
                        accentBg = LockInColors.LongBreakBg,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                ) {
                    MetricBentoCard(
                        label = "Ditahan",
                        value = "${blockedCount}x",
                        subtitle = "Distraksi",
                        iconRes = R.drawable.ic_shield_check,
                        accentColor = LockInColors.ShortBreak,
                        accentBg = LockInColors.ShortBreakBg,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    MetricBentoCard(
                        label = "Kesiapan",
                        value = "$readinessPct%",
                        subtitle = "Kesiapan Belajar",
                        iconRes = R.drawable.ic_chart,
                        ringPercent = readinessPct,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = { showBktWeaknessSheet = true }
                    )
                }
            }
        }

        // Apple Health-Style Clean Focus Bar Chart (clean integer Y ticks, weekday X labels, horizontal hairlines only)
        item {
            BentoTile {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (periodDays == 7) "Jam Fokus 7 Hari" else "Jam Fokus 30 Hari",
                            style = MaterialTheme.typography.titleMedium,
                            color = LockInColors.Ink
                        )
                        Text("Target 17-22j/mgg", style = MaterialTheme.typography.labelMedium, color = LockInColors.Subtle)
                    }
                    CalmFocusBarChart(buckets = chartBuckets, isEmpty = totalMinutes == 0)
                }
            }
        }

        // Semantic iOS InsetGroupedList: split cleanly into Analitik Belajar + Sistem & Perangkat
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IosSectionLabel("Analitik Belajar")
                IosInsetGroup {
                    IosDisclosureRow(
                        title = "Peta Penguasaan & Titik Lemah",
                        subtitle = if (state.practiceAttempts.isEmpty() && state.oralRecordings.isEmpty()) {
                            "Mulai pemetaan awal untuk kalibrasi"
                        } else {
                            state.weaknessReport.rootBottleneck
                        },
                        value = "$readinessPct%",
                        valueColor = if (readinessPct > 0) LockInColors.AccentHi else LockInColors.Muted,
                        leadingIconRes = R.drawable.ic_chart,
                        onClick = { showBktWeaknessSheet = true }
                    )
                    IosGroupDivider(startIndent = 62.dp)
                    IosDisclosureRow(
                        title = "Pola Kesalahan & Audit Beasiswa",
                        subtitle = state.recursiveProfile.evolutionLabel,
                        value = "${state.recursiveProfile.errorDna.count { it.status == "AKTIF_KRONIS" || it.status == "KAMBUH" }} kronis",
                        valueColor = if (state.recursiveProfile.errorDna.any { it.status == "AKTIF_KRONIS" || it.status == "KAMBUH" }) LockInColors.Urgent else LockInColors.Good,
                        leadingIconRes = R.drawable.ic_check_circle,
                        onClick = { showRecursiveDnaSheet = true }
                    )
                    IosGroupDivider(startIndent = 62.dp)
                    IosDisclosureRow(
                        title = "Widget Layar Utama",
                        subtitle = "Heatmap GitHub, Pop Quiz, Beasiswa & Stiker",
                        value = "4 Widget",
                        valueColor = LockInColors.AccentHi,
                        leadingIconRes = R.drawable.ic_sparkles,
                        onClick = { showWidgetsSheet = true }
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IosSectionLabel("Sistem & Perangkat")
                IosInsetGroup {
                    IosDisclosureRow(
                        title = "App Blocker",
                        subtitle = "${state.blockerRules.count { it.isBlocked }} aplikasi diawasi",
                        value = if (state.permissions.allGranted) "Aktif" else "Setup",
                        valueColor = if (state.permissions.allGranted) LockInColors.Good else LockInColors.Amber,
                        leadingIconRes = R.drawable.ic_shield,
                        onClick = { onOpenBlocker?.invoke() ?: run { showBlockerSettings = true } }
                    )
                    IosGroupDivider(startIndent = 62.dp)
                    IosDisclosureRow(
                        title = "AI Coach (Gemini 2.5 Flash)",
                        subtitle = if (state.settings.geminiApiKey.isNotBlank()) {
                            "Bedah Vision Canvas & Writing aktif"
                        } else {
                            "Opsional: kunci gratis Google AI Studio"
                        },
                        value = if (state.settings.geminiApiKey.isNotBlank()) "Aktif" else "Offline",
                        valueColor = if (state.settings.geminiApiKey.isNotBlank()) LockInColors.Good else LockInColors.Muted,
                        leadingIconRes = R.drawable.ic_sparkles,
                        onClick = { showAiCoachSheet = true }
                    )
                    IosGroupDivider(startIndent = 62.dp)
                    IosDisclosureRow(
                        title = "Cadangan & Ekspor JSON",
                        subtitle = if (isSignedIn) "Profil lokal: ${state.settings.googleEmail}" else "Ekspor & pulihkan file JSON portabel",
                        value = if (state.settings.lastBackupEpoch > 0L) "Tersimpan" else "Lokal",
                        valueColor = if (state.settings.lastBackupEpoch > 0L) LockInColors.Good else LockInColors.Muted,
                        leadingIconRes = R.drawable.ic_upload,
                        onClick = { showBackupSheet = true }
                    )
                    IosGroupDivider(startIndent = 62.dp)
                    IosDisclosureRow(
                        title = "Versi & Auto-Update",
                        subtitle = BuildConfig.GITHUB_UPDATE_REPO,
                        value = availUpdate?.tagName ?: "v${BuildConfig.VERSION_NAME}",
                        valueColor = if (availUpdate != null) LockInColors.AccentHi else LockInColors.Muted,
                        leadingIconRes = R.drawable.ic_download,
                        onClick = { showUpdateSheet = true }
                    )
                }
            }
        }
    }

    // SHEET 1B: Recursive Error DNA, Cross-Modal Checks & Honest Scholarship Qualification
    if (showRecursiveDnaSheet) {
        val rp = state.recursiveProfile
        CalmBottomSheet(onDismissRequest = { showRecursiveDnaSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Pola Kesalahan & Kesiapan Beasiswa", style = MaterialTheme.typography.titleLarge, color = LockInColors.Ink)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(LockInColors.AccentBg)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(rp.evolutionLabel, style = MaterialTheme.typography.titleSmall, color = LockInColors.AccentHi, fontWeight = FontWeight.Bold)
                    Text(rp.scaffoldingTightness, style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                }

                Text("DNA Pola Kesalahan Lintas Bidang", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                if (rp.errorDna.isEmpty()) {
                    Text("Belum ada pola kesalahan berulang tercatat. Selesaikan latihan Soal, Writing, & Speaking agar DNA terbentuk.", style = MaterialTheme.typography.bodySmall, color = LockInColors.Muted)
                } else {
                    rp.errorDna.forEach { dna ->
                        val isAlert = dna.status == "AKTIF_KRONIS" || dna.status == "KAMBUH"
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isAlert) LockInColors.UrgentBg else if (dna.status == "SEMBUH") LockInColors.GoodBg else LockInColors.SurfaceAlt)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(dna.label, style = MaterialTheme.typography.labelLarge, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                StatusPill(
                                    text = "${com.lockin.app.domain.HumanLabelMapper.dnaStatusLabel(dna.status)} · ${dna.totalCount}x",
                                    fg = if (isAlert) LockInColors.Urgent else if (dna.status == "SEMBUH") LockInColors.Good else LockInColors.AccentHi,
                                    bg = LockInColors.Surface
                                )
                            }
                            Text("Bidang: ${dna.domainsAffected.joinToString(", ")} · ${dna.rootCause}", style = MaterialTheme.typography.bodySmall, color = LockInColors.Muted)
                            Text("Penawar: ${dna.counterDrill}", style = MaterialTheme.typography.labelSmall, color = LockInColors.Ink)
                        }
                    }
                }

                Text("Cross-Check Konsistensi Lintas Modalitas", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                rp.crossModalChecks.forEach { cm ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when (cm.status) {
                                    "KONTRADIKSI" -> LockInColors.UrgentBg
                                    "PERHATIAN" -> LockInColors.AmberBg
                                    "KONSISTEN" -> LockInColors.GoodBg
                                    else -> LockInColors.SurfaceAlt
                                }
                            )
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(cm.title, style = MaterialTheme.typography.labelLarge, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(com.lockin.app.domain.HumanLabelMapper.crossModalStatusLabel(cm.status), style = MaterialTheme.typography.labelSmall, color = LockInColors.AccentHi, fontWeight = FontWeight.Bold)
                        }
                        Text(cm.finding, style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                        Text("Tindakan: ${cm.action}", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                    }
                }

                if (state.mockExamSessions.isNotEmpty()) {
                    Text("Riwayat Simulasi Ujian (${state.mockExamSessions.size}x)", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                    state.mockExamSessions.take(5).forEach { ms ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(LockInColors.Bg)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ms.title, style = MaterialTheme.typography.labelMedium, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                                Text("${ms.correctCount}/${ms.totalQuestions} benar · ${ms.durationSeconds / 60}m ${ms.durationSeconds % 60}d", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                            }
                            StatusPill(
                                text = "${ms.scorePercent}% · ${com.lockin.app.domain.HumanLabelMapper.examVerdictLabel(ms.verdict)}",
                                fg = if (ms.verdict == "LULUS_KOMPETITIF") LockInColors.Good else if (ms.verdict == "LULUS_PERBATASAN") LockInColors.Amber else LockInColors.Urgent,
                                bg = LockInColors.Surface
                            )
                        }
                    }
                }

                Text("Vonis Kualifikasi Beasiswa (Jujur & Ketat)", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                rp.scholarshipAudits.take(6).forEach { aud ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LockInColors.Bg)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(aud.title, style = MaterialTheme.typography.labelLarge, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            StatusPill(
                                text = "${aud.verdictBadge} (${aud.qualificationScore}%)",
                                fg = when (aud.verdict) {
                                    "SIAP_SELEKSI", "KOMPETITIF" -> LockInColors.Good
                                    "PERBATASAN_RISIKO" -> LockInColors.Amber
                                    else -> LockInColors.Urgent
                                },
                                bg = LockInColors.Surface
                            )
                        }
                        Text("${aud.syllabusCoverageSummary} · ${aud.mockExamSummary}", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                        Text("Fokus: ${aud.nextMilestone}", style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    // SHEET 1: BKT Mastery Map + Weakness Diagnosis + Coaching
    if (showBktWeaknessSheet) {
        val plan = state.adaptivePlan
        val w = state.weaknessReport
        CalmBottomSheet(
            onDismissRequest = { showBktWeaknessSheet = false }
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
                    Text("Peta Penguasaan & Titik Lemah", style = MaterialTheme.typography.titleLarge, color = LockInColors.Ink)
                    StatusPill("${plan.overallReadinessPercent}% Siap")
                }
                Text(plan.headlineGuidance, style = MaterialTheme.typography.bodyMedium, color = LockInColors.Muted)

                plan.skillStates.forEach { sk ->
                    val isLocked = !sk.prerequisitesMet
                    val isUnmeasured = !sk.hasRealPractice && sk.attemptsCount == 0
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = sk.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isLocked) LockInColors.Subtle else LockInColors.Ink,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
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

                IosSectionLabel("Bottleneck Utama")
                Text(w.rootBottleneck, style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                if (w.microInsights.isNotEmpty()) {
                    IosSectionLabel("Cross-Check Detail (Pede, Hint, Miskonsepsi & Lisan)")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(LockInColors.Bg)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        w.microInsights.forEach { insight ->
                            Text("• $insight", style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                        }
                    }
                }
                w.recurringPatterns.forEach { pat ->
                    Text("• $pat", style = MaterialTheme.typography.bodySmall, color = LockInColors.Muted)
                }
                w.coachingRules.forEach { rule ->
                    Text("• $rule", style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                }
                if (w.crossSkillInsight.isNotBlank()) {
                    Text(w.crossSkillInsight, style = MaterialTheme.typography.bodySmall, color = LockInColors.Muted)
                }
                if (w.targetScoreRoadmaps.isNotEmpty()) {
                    IosSectionLabel("Roadmap Target Nilai Beasiswa")
                    w.targetScoreRoadmaps.forEach { rm ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(LockInColors.AccentBg.copy(alpha = 0.65f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(rm.targetName, style = MaterialTheme.typography.labelLarge, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text(rm.currentEstimate, style = MaterialTheme.typography.labelSmall, color = LockInColors.AccentHi, fontWeight = FontWeight.SemiBold)
                            }
                            Text("• ${rm.nextMilestone}", style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                            Text("• ${rm.topTierPrescription}", style = MaterialTheme.typography.bodySmall, color = LockInColors.Muted)
                        }
                    }
                }

                LiquidGlassButton(
                    onClick = {
                        showBktWeaknessSheet = false
                        vm.openDiagnostic()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (state.settings.diagnosticCompleted) "Ulang Pemetaan Awal" else "Mulai Pemetaan Awal (6 mnt)",
                        color = LockInColors.Ink,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                LiquidGlassButton(
                    onClick = { showResetConfirmDialog = true },
                    tint = LockInColors.Urgent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Reset Progress & Mulai Ulang (0%)",
                        color = LockInColors.Urgent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // SHEET 2: Local Profile Metadata & Portable JSON Backup
    if (showBackupSheet) {
        CalmBottomSheet(
            onDismissRequest = { showBackupSheet = false }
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
                    Text("Cadangan & Ekspor JSON", style = MaterialTheme.typography.titleLarge, color = LockInColors.Ink)
                    StatusPill(if (state.settings.lastBackupEpoch > 0L) "Siap" else "Lokal")
                }
                Text(
                    text = if (isSignedIn) "Label akun lokal: ${state.settings.googleEmail}" else "Simpan file JSON ke Drive/penyimpanan perangkat untuk pindah HP tanpa kehilangan BKT, jadwal, dan riwayat latihan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LockInColors.Ink
                )
                Text(
                    text = buildString {
                        append("API Key AI tidak pernah ikut diekspor demi keamanan")
                        if (state.settings.lastBackupNote.isNotBlank()) append(" · ${state.settings.lastBackupNote}")
                        if (state.settings.lastBackupEpoch > 0L) append(" (${WibTimeConverter.formatEpochWib(state.settings.lastBackupEpoch)})")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = LockInColors.Muted
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    LiquidGlassPrimaryButton(
                        onClick = { exportBackupLauncher.launch("scholarin-backup.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        PhosphorIcon(R.drawable.ic_download, tint = LockInColors.OnAccent, size = 14.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Ekspor JSON", color = LockInColors.OnAccent, fontWeight = FontWeight.SemiBold)
                    }
                    LiquidGlassButton(
                        onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        PhosphorIcon(R.drawable.ic_upload, tint = LockInColors.AccentHi, size = 14.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Pulihkan", color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    LiquidGlassButton(
                        onClick = {
                            val intent = AccountManager.newChooseAccountIntent(null, null, arrayOf("com.google"), null, null, null, null)
                            runCatching { accountPickerLauncher.launch(intent) }.onFailure { showEmailLinkDialog = true }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isSignedIn) "Ganti Label Email" else "Tautkan Label Email", color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                    }
                    if (isSignedIn) {
                        LiquidGlassButton(onClick = { vm.signOutGoogleAccount() }, modifier = Modifier.weight(0.45f)) {
                            Text("Lepas", color = LockInColors.Muted, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // SHEET 3: App Version & Zero-Data-Loss GitHub Auto-Update
    if (showUpdateSheet) {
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
                    Text("Scholarin v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleLarge, color = LockInColors.Ink)
                    StatusPill("Build ${BuildConfig.VERSION_CODE}")
                }
                Text(
                    text = "Repo ${BuildConfig.GITHUB_UPDATE_REPO}. Update selalu memverifikasi SHA-256 dan mencadangkan data BKT sebelum dipasang.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LockInColors.Muted
                )
                updateState.statusMessage?.takeIf { it.isNotBlank() }?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.labelMedium, color = LockInColors.Ink)
                }
                if (updateState.downloading) {
                    CalmProgressBar(progress = (updateState.downloadProgress / 100f).coerceIn(0f, 1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    LiquidGlassButton(
                        onClick = { vm.checkForAppUpdate(silent = false) },
                        enabled = !updateState.checking && !updateState.downloading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (updateState.checking) "Mengecek..." else "Cek Update", color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                    }
                    if (availUpdate != null) {
                        LiquidGlassPrimaryButton(
                            onClick = { vm.downloadAndInstallUpdate() },
                            enabled = !updateState.downloading && !sessionActive,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = when {
                                    updateState.downloading -> "${updateState.downloadProgress}%"
                                    updateState.needsInstallPermission -> "Izinkan Pasang"
                                    updateState.verifiedApkPath != null -> "Pasang APK"
                                    else -> "Unduh & Pasang"
                                },
                                color = LockInColors.OnAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // SHEET 4: Optional Hybrid AI Coach (Gemini 2.5 Flash BYOK)
    if (showAiCoachSheet) {
        val hasKey = state.settings.geminiApiKey.isNotBlank()
        CalmBottomSheet(
            onDismissRequest = { showAiCoachSheet = false }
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
                    Text("AI Coach Hybrid", style = MaterialTheme.typography.titleLarge, color = LockInColors.Ink)
                    StatusPill(
                        text = if (hasKey) "Gemini Aktif" else "Tier-1 Offline",
                        fg = if (hasKey) LockInColors.Good else LockInColors.Muted,
                        bg = if (hasKey) LockInColors.GoodBg else LockInColors.SurfaceAlt
                    )
                }
                Text(
                    text = "Mesin Tier-1 (BKT/FSRS, parser matematika, deteksi jebakan, DSP audio, Writing NLP) berjalan 100% offline. Tambahkan API Key gratis Google AI Studio (aistudio.google.com/apikey) untuk membuka Tier-2 Gemini 2.5 Flash: baca coretan Canvas Vision baris demi baris, bedah kalimat Writing + rewrite Band 7.5+, dan tutor Sokratik.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LockInColors.Muted
                )
                OutlinedTextField(
                    value = apiKeyDraft,
                    onValueChange = { apiKeyDraft = it },
                    label = { Text("Gemini API Key (disimpan lokal di HP)") },
                    placeholder = { Text("AIza...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (aiCoachState.activeContext == "TEST") {
                    when {
                        aiCoachState.isLoading -> Text("Menguji koneksi ke Gemini 2.5 Flash...", style = MaterialTheme.typography.labelMedium, color = LockInColors.AccentHi)
                        !aiCoachState.responseText.isNullOrBlank() -> Text(aiCoachState.responseText!!, style = MaterialTheme.typography.bodySmall, color = LockInColors.Good)
                        !aiCoachState.errorMessage.isNullOrBlank() -> Text(aiCoachState.errorMessage!!, style = MaterialTheme.typography.bodySmall, color = LockInColors.Urgent)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    LiquidGlassPrimaryButton(
                        onClick = { vm.setGeminiApiKey(apiKeyDraft, testAfterSave = true) },
                        enabled = !aiCoachState.isLoading && apiKeyDraft.trim().isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (aiCoachState.isLoading) "Menguji..." else "Simpan & Tes", color = LockInColors.OnAccent, fontWeight = FontWeight.SemiBold)
                    }
                    if (hasKey) {
                        LiquidGlassButton(
                            onClick = {
                                apiKeyDraft = ""
                                vm.setGeminiApiKey("")
                            },
                            modifier = Modifier.weight(0.42f)
                        ) {
                            Text("Hapus", color = LockInColors.Urgent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Text(
                    text = "Kunci API tidak pernah masuk ke berkas cadangan JSON maupun repositori.",
                    style = MaterialTheme.typography.labelSmall,
                    color = LockInColors.Subtle
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // SHEET 5: Gen-Z Playful Home Screen Widgets Studio (Live Previews + 1-Tap Pin)
    if (showWidgetsSheet) {
        val ctx = LocalContext.current
        val nowMs = remember { System.currentTimeMillis() }
        val actData = remember(state.sessions, state.practiceAttempts, state.oralRecordings) {
            WidgetDataAggregator.buildActivityHeatmap(
                nowEpoch = nowMs,
                sessions = state.sessions,
                attempts = state.practiceAttempts,
                oralRecordings = state.oralRecordings,
                externalStudyMinutesToday = state.externalStudy.totalCreditedMinutes
            )
        }
        val quizData = remember(state.masteryNodes, state.practiceAttempts, state.oralRecordings, state.settings) {
            WidgetDataAggregator.buildFlashQuizCard(nowMs, state.masteryNodes, state.practiceAttempts, state.oralRecordings, state.settings)
        }
        val schData = remember(state.scholarships, state.documents, state.achievements, state.masteryNodes, state.settings, state.adaptivePlan) {
            WidgetDataAggregator.buildScholarshipCountdown(
                nowEpoch = nowMs,
                scholarships = state.scholarships,
                documents = state.documents,
                achievements = state.achievements,
                masteryNodes = state.masteryNodes,
                settings = state.settings,
                adaptiveReadinessPercent = state.adaptivePlan.overallReadinessPercent,
                json = vm.json
            )
        }
        val vibeData = remember(state.sessions, state.practiceAttempts, state.oralRecordings, state.masteryNodes, state.schedules, state.settings) {
            WidgetDataAggregator.buildDailyVibe(nowMs, state.sessions, state.practiceAttempts, state.oralRecordings, state.masteryNodes, state.schedules, state.settings)
        }

        val heatmapPreview = remember(actData) { WidgetStickerRenderer.renderActivityHeatmap(ctx, actData).asImageBitmap() }
        val gaugePreview = remember(schData) { WidgetStickerRenderer.renderScholarshipGauge(ctx, schData.primary).asImageBitmap() }
        val vibePreview = remember(vibeData) { WidgetStickerRenderer.renderDailyVibeCard(ctx, vibeData).asImageBitmap() }
        val mascotPreview = remember(actData.mood) { WidgetStickerRenderer.renderMascotSticker(ctx, actData.mood, 112, 6f).asImageBitmap() }

        CalmBottomSheet(
            onDismissRequest = { showWidgetsSheet = false }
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
                    Text("Widget Layar Utama", style = MaterialTheme.typography.titleLarge, color = LockInColors.Ink)
                    StatusPill("Gen-Z Pack · 4")
                }
                Text(
                    text = "Pasang langsung ke Layar Utama HP-mu dengan 1 ketuk, lengkap dengan stiker maskot Scholarin, washi tape, dan data live dari progresmu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LockInColors.Muted
                )

                // Widget 1: Activity Heatmap (GitHub Style)
                BentoTile {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("1. Study Activity Heatmap (4x2)", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                                Text("Grafik kontribusi 18 minggu (widget) ala GitHub + streak & stiker.", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                            }
                            StatusPill(actData.vibeTag, fg = LockInColors.AccentHi, bg = LockInColors.AccentBg)
                        }
                        Image(
                            bitmap = heatmapPreview,
                            contentDescription = "Preview Activity Heatmap",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        )
                        LiquidGlassPrimaryButton(
                            onClick = { vm.pinWidgetToHomeScreen(ActivityHeatmapWidgetProvider::class.java, "Activity Heatmap") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Pasang Activity Heatmap", color = LockInColors.OnAccent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Widget 2: Flash Quiz & Spaced Review Card
                BentoTile {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Image(
                                bitmap = mascotPreview,
                                contentDescription = "Stiker Scholarin",
                                modifier = Modifier.size(46.dp)
                            )
                            Column(Modifier.weight(1f)) {
                                Text("2. Pop Quiz & Review Card (4x2)", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                                Text("${quizData.badgeText} · ${quizData.problem.topicLabel}", style = MaterialTheme.typography.labelSmall, color = LockInColors.AccentHi)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(LockInColors.Bg)
                                .border(0.75.dp, LockInColors.Hairline, RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = quizData.problem.question,
                                style = MaterialTheme.typography.bodyMedium,
                                color = LockInColors.Ink,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Punya tombol interaktif langsung di widget: Hint, Soal Lain, & Jawab.",
                            style = MaterialTheme.typography.labelSmall,
                            color = LockInColors.Muted
                        )
                        LiquidGlassPrimaryButton(
                            onClick = { vm.pinWidgetToHomeScreen(FlashQuizWidgetProvider::class.java, "Pop Quiz Card") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Pasang Pop Quiz Card", color = LockInColors.OnAccent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Widget 3: Scholarship Countdown & Completion %
                BentoTile {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("3. Beasiswa & Deadline (4x2)", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Image(
                                bitmap = gaugePreview,
                                contentDescription = "Preview Beasiswa Gauge",
                                modifier = Modifier.size(92.dp)
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusPill(schData.vibeStamp, fg = LockInColors.AccentHi, bg = LockInColors.AccentBg)
                                Text(schData.primary?.shortName ?: "Target Beasiswa", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = schData.primary?.let { "Tenggat: ${it.deadlineDateLabel} (H-${it.daysRemaining})" } ?: "Jadwal beasiswa aktif",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LockInColors.AccentHi
                                )
                                Text("${schData.overallDocsReady}/${schData.overallDocsTotal} berkas terverifikasi", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                            }
                        }
                        LiquidGlassPrimaryButton(
                            onClick = { vm.pinWidgetToHomeScreen(ScholarshipCountdownWidgetProvider::class.java, "Beasiswa Countdown") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Pasang Widget Beasiswa", color = LockInColors.OnAccent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Widget 4: Daily Lock-In Vibe 2x2 Sticker Card
                BentoTile {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Column(Modifier.fillMaxWidth()) {
                            Text("4. Daily Lock-In Vibe (2x2)", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                            Text("Stiker maskot dinamis + washi tape + BKT + streak + jam WIB berikutnya.", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                        }
                        Image(
                            bitmap = vibePreview,
                            contentDescription = "Preview Daily Vibe 2x2",
                            modifier = Modifier.size(186.dp).clip(RoundedCornerShape(22.dp))
                        )
                        LiquidGlassPrimaryButton(
                            onClick = { vm.pinWidgetToHomeScreen(DailyVibeWidgetProvider::class.java, "Daily Lock-In Vibe") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Pasang Daily Vibe 2x2", color = LockInColors.OnAccent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                LiquidGlassButton(
                    onClick = { vm.refreshAllWidgets() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Segarkan Semua Widget Sekarang", color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Reset Progress Belajar?") },
            text = {
                Text("Seluruh riwayat soal, rekaman Speaking, dan nilai pemetaan BKT akan direset ke 0% agar kamu bisa mulai ulang dari awal. Data Beasiswa, Dokumen, Portofolio, dan App Blocker tetap aman.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirmDialog = false
                        showBktWeaknessSheet = false
                        vm.resetAllLearningProgress {
                            vm.openDiagnostic()
                        }
                    }
                ) { Text("Reset & Mulai Ulang", color = LockInColors.Urgent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showEmailLinkDialog) {
        AlertDialog(
            onDismissRequest = { showEmailLinkDialog = false },
            title = { Text("Tautkan Akun Google") },
            text = {
                OutlinedTextField(
                    value = manualEmail,
                    onValueChange = { manualEmail = it },
                    label = { Text("Email Google") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.signInWithGoogleAccount(manualEmail, manualEmail.substringBefore("@"), "Google Email")
                        showEmailLinkDialog = false
                    }
                ) { Text("Hubungkan") }
            },
            dismissButton = {
                TextButton(onClick = { showEmailLinkDialog = false }) { Text("Batal") }
            }
        )
    }
}

/**
 * Apple Health-inspired clean focus bar chart:
 * - Integer Y-axis scale (0j..maxJ) with subtle horizontal hairlines only
 * - Weekday / date X labels (no raw 0..6 indices)
 * - Calm centered empty caption when zero hours logged
 */
@Composable
private fun CalmFocusBarChart(
    buckets: List<Pair<String, Float>>,
    isEmpty: Boolean
) {
    val maxVal = buckets.maxOfOrNull { it.second } ?: 0f
    val rawMax = maxOf(3, ceil(maxVal.toDouble()).toInt())
    // Round yMax up to a multiple of 3 so Y-axis gridlines [yMax, 2*yMax/3, yMax/3, 0] are strictly linear
    val yMax = ((rawMax + 2) / 3) * 3
    val ticks = listOf(yMax, (yMax * 2) / 3, yMax / 3, 0)
    var selectedIdx by remember(buckets) { mutableStateOf<Int?>(null) }
    var chartRevealed by remember(buckets) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(buckets) {
        chartRevealed = true
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AnimatedVisibility(visible = selectedIdx != null && !isEmpty) {
            selectedIdx?.takeIf { it in buckets.indices }?.let { idx ->
                val (lbl, hrs) = buckets[idx]
                val totalMin = (hrs * 60f).toInt().coerceAtLeast(0)
                val formatted = if (totalMin >= 60) "${totalMin / 60}j ${totalMin % 60}m" else "${totalMin}m"
                StatusPill(
                    text = "$lbl · $formatted fokus",
                    fg = LockInColors.AccentHi,
                    bg = LockInColors.AccentBg
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
        ) {
            // Subtle horizontal reference gridlines + integer Y labels
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                ticks.forEach { t ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${t}j",
                            style = MaterialTheme.typography.labelSmall,
                            color = LockInColors.Subtle,
                            modifier = Modifier.width(24.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(0.65.dp)
                                .background(LockInColors.Hairline)
                        )
                    }
                }
            }

            if (isEmpty) {
                Text(
                    text = "Belum ada sesi tercatat. Mulai 15 menit hari ini.",
                    style = MaterialTheme.typography.labelMedium,
                    color = LockInColors.Subtle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(start = 24.dp)
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 30.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    buckets.forEachIndexed { idx, (_, hrs) ->
                        val rawFrac = (hrs / yMax.toFloat()).coerceIn(0f, 1f)
                        val targetFrac = if (chartRevealed && rawFrac > 0.01f) rawFrac.coerceAtLeast(0.06f) else 0f
                        val animFrac by animateFloatAsState(
                            targetValue = targetFrac,
                            animationSpec = spring(
                                dampingRatio = 0.72f,
                                stiffness = (290f + idx * 24f)
                            ),
                            label = "focusBar_$idx"
                        )
                        val isSelected = selectedIdx == idx
                        val barBrush = if (isSelected) {
                            Brush.verticalGradient(listOf(LockInColors.AccentHi, LockInColors.Accent))
                        } else {
                            Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color(0xFF5D8171), LockInColors.Accent))
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        if (rawFrac > 0.01f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedIdx = if (selectedIdx == idx) null else idx
                                        }
                                    }
                                )
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (animFrac > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(animFrac)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                        .background(barBrush)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 30.dp, end = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            buckets.forEachIndexed { idx, (label, _) ->
                val isSelected = selectedIdx == idx
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) LockInColors.AccentHi else LockInColors.Subtle,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
            }
        }
    }
}
