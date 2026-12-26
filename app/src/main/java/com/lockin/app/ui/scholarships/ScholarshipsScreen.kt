package com.lockin.app.ui.scholarships

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lockin.app.R
import com.lockin.app.data.local.ScholarshipDocumentEntity
import com.lockin.app.data.model.ScholarshipStage
import com.lockin.app.domain.EvaluatedScholarship
import com.lockin.app.domain.ScholarshipQualificationAudit
import com.lockin.app.domain.WibTimeConverter
import com.lockin.app.ui.FocusNavigationRequest
import com.lockin.app.ui.MainUiState
import com.lockin.app.ui.MainViewModel
import com.lockin.app.ui.components.BentoTile
import com.lockin.app.ui.components.CalmProgressBar
import com.lockin.app.ui.components.CircularMetricRing
import com.lockin.app.ui.components.DirectionalTabContent
import com.lockin.app.ui.components.EmilEaseOut
import com.lockin.app.ui.components.IosGroupDivider
import com.lockin.app.ui.components.IosInsetGroup
import com.lockin.app.ui.components.IosLargeHeader
import com.lockin.app.ui.components.IosSectionLabel
import com.lockin.app.ui.components.LiquidGlassButton
import com.lockin.app.ui.components.LiquidGlassPrimaryButton
import com.lockin.app.ui.components.OpalMineralBadge
import com.lockin.app.ui.components.PdfViewerDialog
import com.lockin.app.ui.components.PhosphorIcon
import com.lockin.app.ui.components.SegmentedPillBar
import com.lockin.app.ui.components.StatusPill
import com.lockin.app.ui.components.TintedHeroCard
import com.lockin.app.ui.components.openUrlInChrome
import com.lockin.app.ui.theme.LockInColors
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

data class ScholarshipCalendarEvent(
    val date: LocalDate,
    val title: String,
    val type: String,
    val detail: String
)

private fun universityLogoRes(id: String): Int? = when (id) {
    "sh_debrecen" -> R.drawable.logo_debrecen
    "sh_miskolc" -> R.drawable.logo_miskolc
    "sh_nyiregyhaza" -> R.drawable.logo_nyiregyhaza
    "turkiye_burslari" -> R.drawable.logo_ytb
    "romania_gov" -> R.drawable.logo_romania
    "mext_kosen" -> R.drawable.logo_mext
    "mext_senshu" -> R.drawable.logo_mext
    "gks_uic_ajou" -> R.drawable.logo_ajou
    "gks_embassy" -> R.drawable.logo_gks
    "kaist_regular" -> R.drawable.logo_kaist
    "asean_sg" -> R.drawable.logo_nus
    "mit_eecs" -> R.drawable.logo_mit
    "icl_eee_ai" -> R.drawable.logo_imperial
    "tu_delft_cse" -> R.drawable.logo_tudelft
    "eth_zurich_cs" -> R.drawable.logo_eth
    else -> null
}

private fun uniMonogramFallback(id: String): String = when {
    id.contains("ntu") -> "NTU"
    id.contains("mit") -> "MIT"
    id.contains("icl") -> "ICL"
    else -> "S1"
}

@Composable
private fun UniversityCrestBadge(scholarshipId: String) {
    val logoRes = universityLogoRes(scholarshipId)
    val shape = RoundedCornerShape(14.dp)
    if (logoRes != null) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(shape)
                .border(1.dp, LockInColors.Hairline, shape)
        ) {
            Image(
                painter = painterResource(logoRes),
                contentDescription = scholarshipId,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(shape)
                .background(LockInColors.SurfaceAlt)
                .border(0.85.dp, LockInColors.Hairline, shape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                uniMonogramFallback(scholarshipId),
                style = MaterialTheme.typography.titleMedium,
                color = LockInColors.AccentHi,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ScholarshipsScreen(
    state: MainUiState,
    vm: MainViewModel,
    onNavigateToFocus: () -> Unit = {}
) {
    var selectedScholarshipId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var showFeedDialog by remember { mutableStateOf(false) }
    var showAddAchievementDialog by remember { mutableStateOf(false) }
    val schTabReq by vm.scholarshipTabRequest.collectAsStateWithLifecycle()

    LaunchedEffect(schTabReq) {
        val t = schTabReq ?: return@LaunchedEffect
        selectedScholarshipId = null
        activeTab = t.coerceIn(0, 3)
        vm.clearScholarshipTab()
    }

    val selectedEval = state.evaluatedScholarships.firstOrNull { it.scholarship.id == selectedScholarshipId }
    val eligibleList = state.evaluatedScholarships.filter { it.isEligibleNow }
    val lockedList = state.evaluatedScholarships.filter { !it.isEligibleNow }
    val spotlight = eligibleList.filter { it.daysRemaining >= 0 }.minByOrNull { it.daysRemaining }
        ?: state.evaluatedScholarships.filter { it.daysRemaining >= 0 }.minByOrNull { it.daysRemaining }
        ?: state.evaluatedScholarships.firstOrNull()

    AnimatedContent(
        targetState = selectedEval,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally(tween(220, easing = EmilEaseOut)) { it / 3 } + fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(tween(160, easing = EmilEaseOut)) { -it / 6 } + fadeOut(tween(130)))
            } else {
                (slideInHorizontally(tween(200, easing = EmilEaseOut)) { -it / 6 } + fadeIn(tween(160))) togetherWith
                    (slideOutHorizontally(tween(180, easing = EmilEaseOut)) { it / 3 } + fadeOut(tween(130)))
            }
        },
        label = "scholarshipDetailPush"
    ) { detailTarget ->
        if (detailTarget != null) {
            val qualAudit = state.recursiveProfile.scholarshipAudits.firstOrNull { it.scholarshipId == detailTarget.scholarship.id }
            ScholarshipDetailView(
                evaluated = detailTarget,
                qualificationAudit = qualAudit,
                docs = state.documents.filter { it.scholarshipId == null || it.scholarshipId == detailTarget.scholarship.id },
                vm = vm,
                onLaunchMock = { mockId ->
                    vm.requestFocusNavigation(FocusNavigationRequest(subTab = 2, openMockId = mockId))
                    onNavigateToFocus()
                },
                onBack = { selectedScholarshipId = null }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
            ) {
                IosLargeHeader(
                    title = "Beasiswa",
                    trailing = {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(LockInColors.Surface)
                                .border(0.75.dp, LockInColors.Hairline, CircleShape)
                                .clickable { showFeedDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            PhosphorIcon(R.drawable.ic_refresh, contentDescription = "Sinkron Info", tint = LockInColors.Accent, size = 16.dp)
                        }
                    }
                )
                if (state.settings.lastFeedStatus.isNotBlank()) {
                    Text(state.settings.lastFeedStatus, style = MaterialTheme.typography.labelMedium, color = LockInColors.Accent)
                }
                Spacer(Modifier.height(10.dp))
                SegmentedPillBar(
                    options = listOf("Target", "Kalender", "Siap", "Vault"),
                    selectedIndex = activeTab,
                    onSelect = { activeTab = it }
                )
                Spacer(Modifier.height(12.dp))

                DirectionalTabContent(
                    targetState = activeTab,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    label = "scholarshipSubTab"
                ) { tabIdx ->
                    val haptic = LocalHapticFeedback.current
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (tabIdx) {
                            0, 2 -> {
                                if (tabIdx == 0 && spotlight != null) {
                                    item {
                                        TintedHeroCard(
                                            accentColor = LockInColors.LongBreak,
                                            cornerRadius = 24.dp,
                                            onClick = { selectedScholarshipId = spotlight.scholarship.id }
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    StatusPill(
                                                        text = "Tenggat Terdekat",
                                                        fg = LockInColors.LongBreak,
                                                        bg = LockInColors.SurfacePure.copy(alpha = 0.9f)
                                                    )
                                                    if (spotlight.daysRemaining >= 0) {
                                                        Text(
                                                            "${spotlight.daysRemaining} hari lagi",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = LockInColors.LongBreak,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    UniversityCrestBadge(spotlight.scholarship.id)
                                                    Spacer(Modifier.width(12.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            spotlight.scholarship.name,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = LockInColors.Ink,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            "${spotlight.scholarship.country} · ${spotlight.docsReadyCount}/${spotlight.docsTotalCount} berkas",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = LockInColors.Muted,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    Spacer(Modifier.width(10.dp))
                                                    CircularMetricRing(
                                                        progress = spotlight.completionPercent / 100f,
                                                        color = LockInColors.LongBreak,
                                                        size = 46.dp,
                                                        strokeWidth = 3.8.dp,
                                                        centerText = "${spotlight.completionPercent}%"
                                                    )
                                                }
                                                CalmProgressBar(
                                                    progress = spotlight.completionPercent / 100f,
                                                    color = LockInColors.LongBreak,
                                                    trackColor = LockInColors.SurfacePure.copy(alpha = 0.72f),
                                                    height = 4.dp
                                                )
                                            }
                                        }
                                    }
                                }

                                val groups = if (tabIdx == 0) {
                                    listOf(
                                        "Siap Didaftarkan" to eligibleList,
                                        "Dalam Persiapan" to lockedList
                                    ).filter { it.second.isNotEmpty() }
                                } else {
                                    listOf("Siap Didaftarkan" to eligibleList).filter { it.second.isNotEmpty() }
                                }

                                groups.forEach { (groupTitle, list) ->
                                    item {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            IosSectionLabel("$groupTitle (${list.size})")
                                            IosInsetGroup {
                                                list.forEachIndexed { idx, ev ->
                                                    val sch = ev.scholarship
                                                    val ringColor = if (ev.isEligibleNow) LockInColors.Accent else LockInColors.Subtle
                                                    val metaLine = buildString {
                                                        append(sch.country)
                                                        if (ev.daysRemaining >= 0) append(" · ${ev.daysRemaining}h lagi")
                                                        else append(" · ${ev.docsReadyCount}/${ev.docsTotalCount} berkas")
                                                    }
                                                    val rowInt = remember { MutableInteractionSource() }
                                                    val rowPressed by rowInt.collectIsPressedAsState()
                                                    val rowScale by animateFloatAsState(
                                                        targetValue = if (rowPressed) 0.985f else 1f,
                                                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 540f),
                                                        label = "schRowScale"
                                                    )

                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .graphicsLayer {
                                                                scaleX = rowScale
                                                                scaleY = rowScale
                                                            }
                                                            .clickable(
                                                                interactionSource = rowInt,
                                                                indication = null,
                                                                onClick = {
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    selectedScholarshipId = sch.id
                                                                }
                                                            )
                                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        UniversityCrestBadge(sch.id)
                                                        Spacer(Modifier.width(12.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = sch.name,
                                                                style = MaterialTheme.typography.titleMedium,
                                                                color = LockInColors.Ink,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Spacer(Modifier.height(2.dp))
                                                            Text(
                                                                text = metaLine,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = LockInColors.Muted,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        Spacer(Modifier.width(10.dp))
                                                        CircularMetricRing(
                                                            progress = ev.completionPercent / 100f,
                                                            color = ringColor,
                                                            size = 40.dp,
                                                            strokeWidth = 3.5.dp,
                                                            centerText = "${ev.completionPercent}%"
                                                        )
                                                    }
                                                    if (idx < list.lastIndex) {
                                                        IosGroupDivider(startIndent = 76.dp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            1 -> item { ScholarshipCalendarView(state = state) }
                            3 -> item {
                                VaultAndAchievementsSection(
                                    state = state,
                                    vm = vm,
                                    onAddAchievementClick = { showAddAchievementDialog = true }
                                )
                            }
                        }
                        item { Spacer(Modifier.height(92.dp)) }
                    }
                }
            }
        }
    }

    if (showFeedDialog) {
        var url by remember(state.settings.scholarshipFeedUrl) { mutableStateOf(state.settings.scholarshipFeedUrl) }
        AlertDialog(
            onDismissRequest = { showFeedDialog = false },
            title = { Text("Sinkron Info Beasiswa") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Memeriksa portal aktif dan menyaring feed agar hanya S1 Perception & Autonomy yang masuk.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("URL JSON Feed (opsional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.syncScholarshipFeed(url)
                    showFeedDialog = false
                }) { Text("Sinkron") }
            },
            dismissButton = { TextButton(onClick = { showFeedDialog = false }) { Text("Tutup") } }
        )
    }

    if (showAddAchievementDialog) {
        UploadAchievementDialog(vm = vm, onDismiss = { showAddAchievementDialog = false })
    }
}

@Composable
private fun ScholarshipCalendarView(state: MainUiState) {
    val zone = ZoneId.of("Asia/Jakarta")
    val todayWib = remember { LocalDate.now(zone) }
    var currentMonth by remember { mutableStateOf(YearMonth.from(todayWib)) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(todayWib) }

    val events = remember(state.scholarships) {
        val list = mutableListOf<ScholarshipCalendarEvent>()
        for (s in state.scholarships) {
            if (s.openDateEpoch > 0L) {
                val d = WibTimeConverter.toWibDate(s.openDateEpoch)
                list.add(ScholarshipCalendarEvent(d, "Buka: ${s.name}", "OPEN", "${s.program} (${WibTimeConverter.formatEpochWib(s.openDateEpoch)})"))
            }
            if (s.deadlineEpoch > 0L) {
                val d = WibTimeConverter.toWibDate(s.deadlineEpoch)
                list.add(ScholarshipCalendarEvent(d, "Tutup: ${s.name}", "DEADLINE", WibTimeConverter.convertWindowToWib(s.deadlineApprox)))
            }
        }
        val ieltsDoc = state.documents.firstOrNull { it.id == "doc_ielts" || it.title.contains("IELTS", ignoreCase = true) }
        val ieltsVal = state.dynamicProfile.verifiedIelts
        val ieltsBand = if (ieltsVal > 0.0) String.format(Locale.US, "%.1f", ieltsVal) else "5.5"
        val ieltsExpiry = if (ieltsDoc != null && ieltsDoc.dueDateEpoch > 0L) {
            WibTimeConverter.toWibDate(ieltsDoc.dueDateEpoch)
        } else {
            LocalDate.of(2027, 3, 29)
        }
        list.add(ScholarshipCalendarEvent(ieltsExpiry, "IELTS $ieltsBand Kedaluwarsa", "EXPIRY", "Batas berlaku sertifikat IELTS"))
        list.groupBy { it.date }
    }

    val firstDay = currentMonth.atDay(1)
    val daysInMonth = currentMonth.lengthOfMonth()
    val leadingBlanks = firstDay.dayOfWeek.value - 1

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BentoTile {
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                        PhosphorIcon(R.drawable.ic_caret_left, contentDescription = "Prev", tint = LockInColors.Ink, size = 18.dp)
                    }
                    Text(
                        text = "${currentMonth.month.getDisplayName(TextStyle.FULL, Locale("id", "ID"))} ${currentMonth.year}",
                        style = MaterialTheme.typography.titleMedium,
                        color = LockInColors.Ink
                    )
                    IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                        PhosphorIcon(R.drawable.ic_caret_right, contentDescription = "Next", tint = LockInColors.Ink, size = 18.dp)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth()) {
                    listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach { d ->
                        Text(d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                    }
                }
                Spacer(Modifier.height(6.dp))

                val totalCells = leadingBlanks + daysInMonth
                val rows = (totalCells + 6) / 7
                for (r in 0 until rows) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (c in 0 until 7) {
                            val cellIdx = r * 7 + c
                            val dayNum = cellIdx - leadingBlanks + 1
                            if (dayNum in 1..daysInMonth) {
                                val date = currentMonth.atDay(dayNum)
                                val dayEvs = events[date].orEmpty()
                                val isSel = selectedDate == date
                                val dotColor = when {
                                    dayEvs.any { it.type == "DEADLINE" } -> LockInColors.Urgent
                                    dayEvs.any { it.type == "EXPIRY" } -> LockInColors.Amber
                                    dayEvs.isNotEmpty() -> LockInColors.Accent
                                    else -> Color.Transparent
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) LockInColors.Accent.copy(alpha = 0.22f) else Color.Transparent)
                                        .border(
                                            width = if (dayEvs.isNotEmpty() && !isSel) 0.75.dp else 0.dp,
                                            color = if (dayEvs.isNotEmpty() && !isSel) dotColor.copy(alpha = 0.5f) else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedDate = date },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text("$dayNum", style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = if (isSel) LockInColors.Accent else LockInColors.Ink)
                                    if (dayEvs.isNotEmpty()) {
                                        Box(Modifier.size(5.dp).clip(CircleShape).background(dotColor))
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                }
            }
        }

        val dayItems = selectedDate?.let { events[it] }.orEmpty()
        if (selectedDate != null && dayItems.isNotEmpty()) {
            Text("Agenda $selectedDate", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
            dayItems.forEach { ev ->
                BentoTile(accentGlow = if (ev.type == "DEADLINE") LockInColors.Urgent else LockInColors.Accent) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(ev.title, style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                            Text(ev.detail, style = MaterialTheme.typography.labelMedium, color = LockInColors.Muted)
                        }
                        StatusPill(ev.type, fg = if (ev.type == "DEADLINE") LockInColors.Urgent else LockInColors.Accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultAndAchievementsSection(
    state: MainUiState,
    vm: MainViewModel,
    onAddAchievementClick: () -> Unit
) {
    var pendingDocId by rememberSaveable { mutableStateOf<String?>(null) }
    var activePdf by remember { mutableStateOf<Pair<String, String>?>(null) }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val d = state.documents.firstOrNull { it.id == pendingDocId }
        if (uri != null && d != null) vm.verifyAndAttachDocument(d, uri)
        pendingDocId = null
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.isBusySyncing) {
            Text(
                text = "Memverifikasi isi PDF/OCR di perangkat...",
                style = MaterialTheme.typography.labelMedium,
                color = LockInColors.AccentHi
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BentoTile(modifier = Modifier.weight(1f).fillMaxHeight(), accentGlow = LockInColors.Good) {
                Column(modifier = Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Text("TERVERIFIKASI", style = MaterialTheme.typography.labelSmall, color = LockInColors.Good)
                    Column {
                        Text("${state.dynamicProfile.verifiedDocsCount}/${state.dynamicProfile.totalDocsCount}", style = MaterialTheme.typography.displaySmall, color = LockInColors.Ink)
                        Text("Berkas", style = MaterialTheme.typography.labelMedium, color = LockInColors.Muted)
                    }
                }
            }
            BentoTile(modifier = Modifier.weight(1f).fillMaxHeight(), accentGlow = LockInColors.Accent) {
                Column(modifier = Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                    Text("HOLISTIK", style = MaterialTheme.typography.labelSmall, color = LockInColors.Accent)
                    Column {
                        Text("+${state.dynamicProfile.achievementBonusPoints}", style = MaterialTheme.typography.displaySmall, color = LockInColors.Ink)
                        Text("Bonus Poin", style = MaterialTheme.typography.labelMedium, color = LockInColors.Muted)
                    }
                }
            }
        }

        LiquidGlassPrimaryButton(
            onClick = onAddAchievementClick,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            PhosphorIcon(R.drawable.ic_upload, tint = LockInColors.OnAccent, size = 16.dp)
            Spacer(Modifier.width(8.dp))
            Text("Unggah Sertifikat", color = LockInColors.OnAccent, fontWeight = FontWeight.Bold)
        }

        if (state.achievements.isNotEmpty()) {
            state.achievements.forEach { ach ->
                BentoTile {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(ach.category, fg = LockInColors.Good, bg = LockInColors.GoodBg)
                                StatusPill("+${ach.verifiedPoints} pts")
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(ach.title, style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                        }
                        IconButton(onClick = { vm.deleteAchievement(ach.id) }) {
                            PhosphorIcon(R.drawable.ic_trash, contentDescription = "Hapus", tint = LockInColors.Muted, size = 17.dp)
                        }
                    }
                }
            }
        }

        Text("Berkas Wajib (${state.dynamicProfile.verifiedDocsCount}/${state.documents.size})", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
        state.documents.forEach { doc ->
            val hasFile = !doc.localFileUri.isNullOrBlank() && File(doc.localFileUri).exists()
            val isVerified = hasFile || doc.status == "READY" || doc.status == "SUBMITTED"
            val noteText = when {
                !hasFile && isVerified -> "Terverifikasi (backup) · unggah ulang untuk pratinjau"
                doc.verificationNote.isNotBlank() -> doc.verificationNote
                else -> doc.status
            }
            BentoTile {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(doc.title, style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = noteText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isVerified) LockInColors.Good else LockInColors.Urgent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isVerified) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (doc.status == "SUBMITTED") LockInColors.AccentBg else LockInColors.GoodBg)
                                    .clickable { vm.toggleDocumentStatus(doc) }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (doc.status == "SUBMITTED") "Terkirim ✓" else "Siap",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (doc.status == "SUBMITTED") LockInColors.AccentHi else LockInColors.Good,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (hasFile) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(LockInColors.GoodBg)
                                    .clickable {
                                        val p = doc.localFileUri!!
                                        if (p.endsWith(".pdf", true)) activePdf = doc.title to p
                                        else vm.pdfManager.openFileExternally(p)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                PhosphorIcon(R.drawable.ic_file_text, contentDescription = "Buka", tint = LockInColors.Good, size = 16.dp)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(LockInColors.SurfaceAlt)
                                .clickable {
                                    pendingDocId = doc.id
                                    docPicker.launch(arrayOf("application/pdf", "image/*"))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            PhosphorIcon(R.drawable.ic_paperclip, contentDescription = "Unggah", tint = LockInColors.Accent, size = 16.dp)
                        }
                    }
                }
            }
        }
    }

    activePdf?.let { (t, p) ->
        PdfViewerDialog(title = t, pdfPath = p, pdfManager = vm.pdfManager, onDismiss = { activePdf = null })
    }
}

@Composable
private fun UploadAchievementDialog(vm: MainViewModel, onDismiss: () -> Unit) {
    var category by remember { mutableStateOf("LANGUAGE_IELTS") }
    var title by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            vm.verifyAndUploadAchievement(category, title, uri)
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Unggah Sertifikat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Unggah PDF/gambar sertifikat resmi.", style = MaterialTheme.typography.bodyMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "LANGUAGE_IELTS" to "IELTS",
                        "LANGUAGE_TOEIC" to "TOEIC",
                        "LANGUAGE_TOPIK" to "TOPIK",
                        "LANGUAGE_JLPT" to "JLPT",
                        "COMPETITION" to "Lomba",
                        "VOLUNTEERING" to "Volunteer",
                        "COURSE" to "Kursus",
                        "STANDARDIZED_TEST" to "SAT/UTBK"
                    ).forEach { (id, lbl) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (category == id) LockInColors.AccentBg else LockInColors.SurfaceAlt)
                                .clickable { category = id }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelMedium, color = if (category == id) LockInColors.Accent else LockInColors.Muted)
                        }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nama Sertifikat") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = { picker.launch(arrayOf("application/pdf", "image/*")) }) { Text("Pilih File") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun ScholarshipDetailView(
    evaluated: EvaluatedScholarship,
    qualificationAudit: ScholarshipQualificationAudit?,
    docs: List<ScholarshipDocumentEntity>,
    vm: MainViewModel,
    onLaunchMock: (String) -> Unit,
    onBack: () -> Unit
) {
    val scholarship = evaluated.scholarship
    val context = LocalContext.current
    BackHandler(onBack = onBack)
    val stages = remember(scholarship.stagesJson) {
        runCatching { vm.json.decodeFromString<List<ScholarshipStage>>(scholarship.stagesJson) }.getOrDefault(emptyList())
    }
    var activePdfToView by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingDocId by rememberSaveable { mutableStateOf<String?>(null) }

    val attachLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val d = docs.firstOrNull { it.id == pendingDocId }
        if (uri != null && d != null) vm.verifyAndAttachDocument(d, uri)
        pendingDocId = null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    PhosphorIcon(R.drawable.ic_arrow_left, contentDescription = "Kembali", tint = LockInColors.Ink, size = 20.dp)
                }
                UniversityCrestBadge(scholarship.id)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(scholarship.name, style = MaterialTheme.typography.titleLarge, color = LockInColors.Ink)
                    Text(scholarship.program, style = MaterialTheme.typography.bodyMedium, color = LockInColors.Muted)
                }
            }
        }

        item {
            TintedHeroCard(accentColor = if (evaluated.isEligibleNow) LockInColors.Accent else LockInColors.LongBreak, cornerRadius = 24.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LockInColors.SurfacePure.copy(alpha = 0.85f))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("Tenggat", style = MaterialTheme.typography.labelSmall, color = LockInColors.Subtle)
                            Text(WibTimeConverter.convertWindowToWib(scholarship.deadlineApprox), style = MaterialTheme.typography.labelMedium, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold, maxLines = 2)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LockInColors.SurfacePure.copy(alpha = 0.85f))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("Penerimaan", style = MaterialTheme.typography.labelSmall, color = LockInColors.Subtle)
                            Text(scholarship.acceptanceRateText.ifBlank { "Kompetitif" }, style = MaterialTheme.typography.labelMedium, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold, maxLines = 2)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LockInColors.SurfacePure.copy(alpha = 0.85f))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("Wawancara", style = MaterialTheme.typography.labelSmall, color = LockInColors.Subtle)
                            Text(
                                if (scholarship.interviewWindowWib.isNotBlank()) WibTimeConverter.convertWindowToWib(scholarship.interviewWindowWib) else "Sesuai portal",
                                style = MaterialTheme.typography.labelMedium,
                                color = LockInColors.Ink,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LockInColors.SurfacePure.copy(alpha = 0.85f))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("Biaya", style = MaterialTheme.typography.labelSmall, color = LockInColors.Subtle)
                            Text(scholarship.feeText, style = MaterialTheme.typography.labelMedium, color = LockInColors.Ink, fontWeight = FontWeight.SemiBold, maxLines = 2)
                        }
                    }
                    StatusPill(
                        text = evaluated.dynamicGateMessage,
                        fg = if (evaluated.isEligibleNow) LockInColors.Good else LockInColors.AccentHi,
                        bg = LockInColors.SurfacePure.copy(alpha = 0.9f)
                    )
                    Text(scholarship.fitSummary, style = MaterialTheme.typography.bodySmall, color = LockInColors.Muted)
                }
            }
        }

        if (qualificationAudit != null) {
            item {
                val isReady = qualificationAudit.verdict in setOf("KOMPETITIF", "SIAP_SELEKSI")
                val isBorder = qualificationAudit.verdict == "PERBATASAN_RISIKO"
                BentoTile(accentGlow = if (isReady) LockInColors.Good else if (isBorder) LockInColors.Amber else LockInColors.Urgent) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Audit Kualifikasi Nyata", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                            StatusPill(
                                text = "${qualificationAudit.verdictBadge} · ${qualificationAudit.qualificationScore}%",
                                fg = if (isReady) LockInColors.Good else if (isBorder) LockInColors.Amber else LockInColors.Urgent,
                                bg = if (isReady) LockInColors.GoodBg else if (isBorder) LockInColors.AmberBg else LockInColors.UrgentBg
                            )
                        }
                        Text("Silabus: ${qualificationAudit.syllabusCoverageSummary}", style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                        Text("Mock Ujian: ${qualificationAudit.mockExamSummary}", style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                        Text("Inggris: ${qualificationAudit.englishSummary} · Oral: ${qualificationAudit.oralInterviewSummary}", style = MaterialTheme.typography.bodySmall, color = LockInColors.Muted)
                        if (qualificationAudit.blockers.isNotEmpty()) {
                            qualificationAudit.blockers.take(3).forEach { blk ->
                                Text("! $blk", style = MaterialTheme.typography.labelSmall, color = LockInColors.Urgent)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        LiquidGlassButton(
                            onClick = { onLaunchMock(qualificationAudit.recommendedMockId) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Mulai Simulasi Ujian", color = LockInColors.AccentHi, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (scholarship.portalUrl.isNotBlank()) {
                    LiquidGlassPrimaryButton(
                        onClick = { openUrlInChrome(context, scholarship.portalUrl) },
                        modifier = Modifier.weight(1f)
                    ) {
                        PhosphorIcon(R.drawable.ic_external, tint = LockInColors.OnAccent, size = 15.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Portal", color = LockInColors.OnAccent, fontWeight = FontWeight.Bold)
                    }
                }
                val hasLocalPdf = !scholarship.localGuidelinePath.isNullOrBlank() && File(scholarship.localGuidelinePath).exists()
                if (hasLocalPdf) {
                    LiquidGlassButton(
                        onClick = { activePdfToView = scholarship.name to scholarship.localGuidelinePath!! },
                        modifier = Modifier.weight(1f)
                    ) { Text("Baca PDF", color = LockInColors.Ink, fontWeight = FontWeight.SemiBold) }
                } else if (scholarship.guidelinePdfUrl.isNotBlank()) {
                    val isDirectPdf = scholarship.guidelinePdfUrl.lowercase().substringBefore("?").endsWith(".pdf")
                    LiquidGlassButton(
                        onClick = {
                            if (isDirectPdf) vm.downloadScholarshipGuideline(scholarship)
                            else openUrlInChrome(context, scholarship.guidelinePdfUrl)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        PhosphorIcon(if (isDirectPdf) R.drawable.ic_download else R.drawable.ic_external, tint = LockInColors.AccentHi, size = 15.dp)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isDirectPdf) "Unduh PDF" else "Panduan Web", color = LockInColors.Ink, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (stages.isNotEmpty()) {
            item { IosSectionLabel("Tahapan Seleksi") }
            item {
                IosInsetGroup {
                    stages.forEachIndexed { idx, st ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .clickable { vm.toggleScholarshipStage(scholarship, st.order) }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxHeight().width(2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .width(1.6.dp)
                                            .background(
                                                if (idx == 0) Color.Transparent
                                                else if (st.completed) LockInColors.Good.copy(alpha = 0.45f)
                                                else LockInColors.Hairline
                                            )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .width(1.6.dp)
                                            .background(
                                                if (idx == stages.lastIndex) Color.Transparent
                                                else if (st.completed) LockInColors.Good.copy(alpha = 0.45f)
                                                else LockInColors.Hairline
                                            )
                                    )
                                }
                                PhosphorIcon(
                                    resId = if (st.completed) R.drawable.ic_check_circle else R.drawable.ic_circle,
                                    tint = if (st.completed) LockInColors.Good else LockInColors.Muted,
                                    size = 18.dp
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f).padding(vertical = 12.dp)) {
                                Text(
                                    "${st.order}. ${st.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (st.completed) LockInColors.Muted else LockInColors.Ink,
                                    textDecoration = if (st.completed) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text(
                                    WibTimeConverter.convertWindowToWib(st.date),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (st.completed) LockInColors.Subtle else LockInColors.Accent
                                )
                            }
                        }
                        if (idx < stages.lastIndex) {
                            IosGroupDivider(startIndent = 52.dp)
                        }
                    }
                }
            }
        }

        item { Text("Dokumen Wajib (${evaluated.docsReadyCount}/${evaluated.docsTotalCount})", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink) }
        items(docs, key = { it.id }) { doc ->
            val hasFile = !doc.localFileUri.isNullOrBlank() && File(doc.localFileUri).exists()
            val isVerified = hasFile || doc.status == "READY" || doc.status == "SUBMITTED"
            val noteText = when {
                !hasFile && isVerified -> "Terverifikasi (backup) · unggah ulang untuk pratinjau"
                doc.verificationNote.isNotBlank() -> doc.verificationNote
                else -> doc.status
            }
            BentoTile {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(doc.title, style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(noteText, style = MaterialTheme.typography.labelMedium, color = if (isVerified) LockInColors.Good else LockInColors.Urgent)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isVerified) {
                            LiquidGlassButton(
                                onClick = { vm.toggleDocumentStatus(doc) },
                                compact = true,
                                tint = if (doc.status == "SUBMITTED") LockInColors.AccentHi else LockInColors.Good
                            ) {
                                Text(
                                    text = if (doc.status == "SUBMITTED") "Terkirim" else "Tandai Kirim",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (doc.status == "SUBMITTED") LockInColors.AccentHi else LockInColors.Good
                                )
                            }
                        }
                        if (hasFile) {
                            LiquidGlassButton(onClick = {
                                val p = doc.localFileUri!!
                                if (p.endsWith(".pdf", true)) activePdfToView = doc.title to p
                                else vm.pdfManager.openFileExternally(p)
                            }, compact = true) { Text("Buka", style = MaterialTheme.typography.labelMedium, color = LockInColors.Ink) }
                        }
                        LiquidGlassButton(onClick = {
                            pendingDocId = doc.id
                            attachLauncher.launch(arrayOf("application/pdf", "image/*"))
                        }, compact = true, tint = LockInColors.AccentHi) {
                            Text(if (hasFile) "Ganti" else "Unggah", style = MaterialTheme.typography.labelMedium, color = LockInColors.AccentHi)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(92.dp)) }
    }

    activePdfToView?.let { (pdfTitle, pdfPath) ->
        PdfViewerDialog(title = pdfTitle, pdfPath = pdfPath, pdfManager = vm.pdfManager, onDismiss = { activePdfToView = null })
    }
}
