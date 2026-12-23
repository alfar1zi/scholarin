package com.lockin.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.lockin.app.domain.BlockSummaryGuide
import com.lockin.app.domain.UserBlockNote
import com.lockin.app.ui.theme.LockInColors
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Full-screen First-Principles Block Study Guide ("Rangkuman Blok") with:
 * - Quick Search bar that highlights ONLY matching titles in warm Stabilo yellow (#FFEC99)
 * - Instant Jump chips + Prev/Next match navigation scrolling smoothly to the section
 * - Global 1-tap Symbol (√, x²) vs Text (sqrt, x^2) toggle
 * - Additional Personal Notes per block (Add, Edit, Delete, persisted & searchable!)
 */
@Composable
fun BlockSummaryDialog(
    guide: BlockSummaryGuide,
    userNotes: List<UserBlockNote>,
    symbolMode: Boolean,
    onToggleSymbolMode: (Boolean) -> Unit,
    onSaveNotes: (List<UserBlockNote>) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeMatchCursor by remember { mutableIntStateOf(0) }
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<UserBlockNote?>(null) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Compute LazyColumn item indices so Quick Search Jump scrolls to the exact card cleanly:
    // index 0 = Overview card
    // index 1..subTopics.size = official sub-topics
    // index subTopics.size + 1 = Personal Notes header
    // index subTopics.size + 2 .. = personal notes
    val q = searchQuery.trim()
    val matchedTargets = remember(q, guide, userNotes, symbolMode) {
        if (q.isBlank()) {
            emptyList()
        } else {
            val lq = q.lowercase()
            val formattedQ = com.lockin.app.domain.MathSymbolFormatter.format(q, true).lowercase()
            buildList {
                guide.subTopics.forEachIndexed { idx, sub ->
                    val rawHay = "${sub.title} ${sub.firstPrincipleWhy} ${sub.keyFormulas.joinToString(" ")} ${sub.classicTraps.joinToString(" ")} ${sub.workedExampleQuestion} ${sub.workedExampleSteps.joinToString(" ")}"
                    val symHay = com.lockin.app.domain.MathSymbolFormatter.format(rawHay, true)
                    if (rawHay.lowercase().contains(lq) || symHay.lowercase().contains(lq) || symHay.lowercase().contains(formattedQ)) {
                        add(Triple(idx + 1, sub.title, false))
                    }
                }
                userNotes.forEachIndexed { idx, note ->
                    val haystack = "${note.title} ${note.body}".lowercase()
                    if (haystack.contains(lq)) {
                        add(Triple(guide.subTopics.size + 2 + idx, "Catatan: ${note.title}", true))
                    }
                }
            }
        }
    }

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
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Sticky Top Bar + Quick Search + Stabilo Jump Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LockInColors.Surface)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Rangkuman Materi",
                                style = MaterialTheme.typography.labelSmall,
                                color = LockInColors.AccentHi,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = guide.blockTitle,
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

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            activeMatchCursor = 0
                        },
                        placeholder = { Text("Cari cepat (mis. SPLDV, eksponensial, akar, catatanmu)...") },
                        singleLine = true,
                        trailingIcon = if (searchQuery.isNotBlank()) {
                            {
                                TextButton(onClick = { searchQuery = "" }) {
                                    Text("Hapus", style = MaterialTheme.typography.labelSmall, color = LockInColors.Muted)
                                }
                            }
                        } else null,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (q.isNotBlank()) {
                        if (matchedTargets.isEmpty()) {
                            Text(
                                "Tidak ditemukan bagian yang cocok untuk '$q'.",
                                style = MaterialTheme.typography.labelSmall,
                                color = LockInColors.Muted
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${matchedTargets.size} topik cocok (judul distabilo)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LockInColors.AccentHi,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "Lompat",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LockInColors.OnAccent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(LockInColors.Accent)
                                            .clickable {
                                                val target = matchedTargets[activeMatchCursor % matchedTargets.size]
                                                activeMatchCursor = (activeMatchCursor + 1) % matchedTargets.size
                                                scope.launch { listState.animateScrollToItem(target.first) }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                matchedTargets.forEach { (listIdx, label, isNote) ->
                                    Text(
                                        text = label.take(28),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF1F261F),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (isNote) LockInColors.AccentBg else Color(0xFFFFEC99))
                                            .border(1.dp, LockInColors.Border, RoundedCornerShape(999.dp))
                                            .clickable {
                                                scope.launch { listState.animateScrollToItem(listIdx) }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        // Table of contents quick-jump pills even before typing!
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            guide.subTopics.forEachIndexed { idx, sub ->
                                val shortTitle = sub.title.substringBefore(" (").let {
                                    if (it.length > 22) "${it.take(20)}…" else it
                                }
                                Text(
                                    text = "${idx + 1}. $shortTitle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LockInColors.Ink,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(LockInColors.SurfaceAlt)
                                        .clickable { scope.launch { listState.animateScrollToItem(idx + 1) } }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Text(
                                text = "+ Catatan (${userNotes.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = LockInColors.AccentHi,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(LockInColors.AccentBg)
                                    .clickable { scope.launch { listState.animateScrollToItem(guide.subTopics.size + 1) } }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Index 0: Overview
                    item {
                        BentoTile(accentGlow = LockInColors.Accent) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val isFrontier = com.lockin.app.domain.ResearchEngineeringProblemGenerator.isFrontierNode(guide.nodeId)
                                Text(
                                    if (isFrontier) "Kenapa Blok Ini Krusial untuk Riset & Engineering" else "Kenapa Blok Ini Krusial untuk Beasiswa",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = LockInColors.AccentHi,
                                    fontWeight = FontWeight.Bold
                                )
                                MathRichText(
                                    text = guide.overviewWhyItMatters,
                                    symbolMode = symbolMode,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LockInColors.Ink
                                )
                            }
                        }
                    }

                    // Index 1..N: Detailed First-Principles Sub-Topics
                    itemsIndexed(guide.subTopics, key = { _, s -> s.id }) { idx, sub ->
                        val titleMatchesQuery = q.isNotBlank() &&
                            "${sub.title} ${sub.firstPrincipleWhy} ${sub.keyFormulas.joinToString(" ")}".lowercase().contains(q.lowercase())
                        BentoTile(accentGlow = if (titleMatchesQuery) Color(0xFFD4A72C) else null) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    // Stabilo highlight applied ONLY to the title!
                                    MathRichText(
                                        text = "${idx + 1}. ${sub.title}",
                                        symbolMode = symbolMode,
                                        highlightQuery = q,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = LockInColors.Ink,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    StatusPill(
                                        text = sub.examTags.substringBefore(" · "),
                                        fg = LockInColors.AccentHi,
                                        bg = LockInColors.SurfaceAlt
                                    )
                                }

                                // First Principles (WHY)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(LockInColors.AccentBg)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text("Prinsip Dasar (First Principles)", style = MaterialTheme.typography.labelSmall, color = LockInColors.AccentHi, fontWeight = FontWeight.Bold)
                                    MathRichText(
                                        text = sub.firstPrincipleWhy,
                                        symbolMode = symbolMode,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LockInColors.Ink
                                    )
                                }

                                // Key Formulas
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(LockInColors.Bg)
                                        .border(1.dp, LockInColors.Border, RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("Rumus & Aturan Inti", style = MaterialTheme.typography.labelSmall, color = LockInColors.Ink, fontWeight = FontWeight.Bold)
                                    sub.keyFormulas.forEach { f ->
                                        MathRichText(
                                            text = "• $f",
                                            symbolMode = symbolMode,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LockInColors.Ink,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                // Classic Traps
                                if (sub.classicTraps.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(LockInColors.UrgentBg)
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text("Jebakan Klasik Ujian", style = MaterialTheme.typography.labelSmall, color = LockInColors.Urgent, fontWeight = FontWeight.Bold)
                                        sub.classicTraps.forEach { trap ->
                                            MathRichText(
                                                text = "! $trap",
                                                symbolMode = symbolMode,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = LockInColors.Ink
                                            )
                                        }
                                    }
                                }

                                // Worked Example (Full Langkah 1..4)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(LockInColors.SurfaceAlt)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text("Contoh Bedah Lengkap", style = MaterialTheme.typography.labelSmall, color = LockInColors.AccentHi, fontWeight = FontWeight.Bold)
                                    MathRichText(
                                        text = sub.workedExampleQuestion,
                                        symbolMode = symbolMode,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LockInColors.Ink,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    sub.workedExampleSteps.forEach { step ->
                                        MathRichText(
                                            text = step,
                                            symbolMode = symbolMode,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LockInColors.Ink
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Personal Additional Notes Header
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Catatan Tambahan Kamu (${userNotes.size})", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink, fontWeight = FontWeight.Bold)
                            LiquidGlassPrimaryButton(
                                onClick = {
                                    editingNote = null
                                    showAddNoteDialog = true
                                }
                            ) {
                                Text("+ Tambah Catatan", color = LockInColors.OnAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (userNotes.isEmpty()) {
                        item {
                            BentoTile {
                                Text(
                                    "Belum ada catatan pribadi di blok ini. Klik '+ Tambah Catatan' untuk menyimpan trik cepat, rumus tambahan, atau rangkuman versi kamu sendiri (bisa dicari juga lewat Quick Search!).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LockInColors.Muted
                                )
                            }
                        }
                    } else {
                        itemsIndexed(userNotes, key = { _, n -> n.id }) { _, note ->
                            BentoTile {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MathRichText(
                                            text = note.title,
                                            symbolMode = symbolMode,
                                            highlightQuery = q,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = LockInColors.Ink,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(onClick = {
                                                editingNote = note
                                                showAddNoteDialog = true
                                            }) { Text("Edit", style = MaterialTheme.typography.labelSmall, color = LockInColors.AccentHi) }
                                            TextButton(onClick = {
                                                onSaveNotes(userNotes.filterNot { it.id == note.id })
                                            }) { Text("Hapus", style = MaterialTheme.typography.labelSmall, color = LockInColors.Urgent) }
                                        }
                                    }
                                    MathRichText(
                                        text = note.body,
                                        symbolMode = symbolMode,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LockInColors.Ink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddNoteDialog) {
        var noteTitle by remember(editingNote) { mutableStateOf(editingNote?.title.orEmpty()) }
        var noteBody by remember(editingNote) { mutableStateOf(editingNote?.body.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showAddNoteDialog = false },
            title = { Text(if (editingNote == null) "Tambah Catatan Blok" else "Edit Catatan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        label = { Text("Judul catatan (bisa distabilo lewat Search)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteBody,
                        onValueChange = { noteBody = it },
                        label = { Text("Isi penjelasan / rumus (ketik sqrt(...), x^2, >= otomatis jadi simbol!)") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val t = noteTitle.trim()
                        val b = noteBody.trim()
                        if (t.isNotBlank() && b.isNotBlank()) {
                            val updated = if (editingNote == null) {
                                userNotes + UserBlockNote(
                                    id = "note_${UUID.randomUUID().toString().take(8)}",
                                    title = t,
                                    body = b,
                                    createdAtEpoch = System.currentTimeMillis()
                                )
                            } else {
                                userNotes.map { if (it.id == editingNote!!.id) it.copy(title = t, body = b) else it }
                            }
                            onSaveNotes(updated)
                            showAddNoteDialog = false
                        }
                    }
                ) { Text("Simpan", color = LockInColors.AccentHi, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddNoteDialog = false }) { Text("Batal") }
            }
        )
    }
}
