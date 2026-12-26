package com.lockin.app.ui.recap

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lockin.app.R
import com.lockin.app.domain.AppBlockerRuleEvaluator
import com.lockin.app.domain.StrictModeChallengeGenerator
import com.lockin.app.domain.WibTimeConverter
import com.lockin.app.ui.MainUiState
import com.lockin.app.ui.MainViewModel
import com.lockin.app.ui.components.BentoTile
import com.lockin.app.ui.components.LiquidGlassButton
import com.lockin.app.ui.components.LiquidGlassPrimaryButton
import com.lockin.app.ui.components.OpalMineralBadge
import com.lockin.app.ui.components.PhosphorIcon
import com.lockin.app.ui.components.StatusPill
import com.lockin.app.ui.components.warmSageSliderColors
import com.lockin.app.ui.theme.LockInColors
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

private fun brandDrawableForPackage(pkg: String): Int? = when {
    pkg.contains("tiktok") || pkg.contains("musically") || pkg.contains("trill") || pkg.contains("aweme") -> R.drawable.ic_brand_tiktok
    pkg.contains("instagram") -> R.drawable.ic_brand_instagram
    pkg.contains("youtube") -> R.drawable.ic_brand_youtube
    pkg.contains("chrome") -> R.drawable.ic_brand_chrome
    pkg.contains("twitter") -> R.drawable.ic_brand_x
    pkg.contains("reddit") -> R.drawable.ic_brand_reddit
    pkg.contains("discord") -> R.drawable.ic_brand_discord
    else -> null
}

private fun loadAppBitmap(pm: PackageManager, pkg: String): ImageBitmap? = runCatching {
    val d = pm.getApplicationIcon(pkg)
    val bmp = if (d is BitmapDrawable && d.bitmap != null) {
        d.bitmap
    } else {
        val w = d.intrinsicWidth.coerceAtLeast(64)
        val h = d.intrinsicHeight.coerceAtLeast(64)
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { b ->
            val c = Canvas(b)
            d.setBounds(0, 0, c.width, c.height)
            d.draw(c)
        }
    }
    bmp.asImageBitmap()
}.getOrNull()

@Composable
fun BlockerSettingsScreen(
    state: MainUiState,
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    BackHandler(onBack = onBack)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshPermissionsAndApps()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val rulesByPkg = state.blockerRules.associateBy { it.packageName }
    val wibNow = remember(System.currentTimeMillis() / 30_000L) {
        ZonedDateTime.now(WibTimeConverter.WIB_ZONE)
    }
    val activeBlock = remember(state.schedules, wibNow) {
        AppBlockerRuleEvaluator.findActiveStudyBlock(state.schedules, wibNow)
    }
    val scheduleLockOn = state.settings.blockDuringSchedule && activeBlock != null
    val manualLockOn = state.settings.focusShieldManualOn
    val timerLockOn = state.timer.isRunning && state.timer.blockApps
    val anyHardLock = scheduleLockOn || manualLockOn || timerLockOn

    // Anti-cheat Strict Mode Friction Gate: weakening protection while Strict Mode is active requires a 20s cooldown + 2 math problems
    var pendingStrictAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    fun guardWeakeningAction(actionLabel: String, requireAlwaysWhenStrict: Boolean = false, action: () -> Unit) {
        val mustGuard = state.settings.strictModeEnabled && (anyHardLock || state.settings.studyBankEnabled || requireAlwaysWhenStrict)
        if (mustGuard) {
            pendingStrictAction = actionLabel to action
        } else {
            action()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    PhosphorIcon(R.drawable.ic_arrow_left, contentDescription = "Kembali", tint = LockInColors.Ink, size = 20.dp)
                }
                OpalMineralBadge(iconRes = R.drawable.ic_shield_check, accent = LockInColors.AccentHi, size = 38.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("App Blocker & Dompet Sosmed", style = MaterialTheme.typography.titleLarge, color = LockInColors.Ink)
                    Text("AI, Chrome belajar & YouTube kuliah tetap bebas", style = MaterialTheme.typography.labelMedium, color = LockInColors.AccentHi)
                }
                LiquidGlassButton(onClick = { vm.triggerPushReminderTest() }, compact = true) {
                    Text("Tes Notif", style = MaterialTheme.typography.labelSmall, color = LockInColors.Ink)
                }
            }
        }

        // Live Blocker + Study Bank Diagnostic Card
        item {
            val bank = state.studyBank
            val spentMin = bank.spentTodaySeconds / 60
            val lockReasonText = when {
                manualLockOn -> "Kunci Manual sedang aktif (mengunci sosmed meski di luar jam belajar)."
                timerLockOn -> "Sesi Fokus saat ini mengaktifkan opsi Kunci Sosmed."
                scheduleLockOn -> "Sedang dalam Jam Belajar terjadwal: ${activeBlock?.title}."
                bank.enabled && bank.isDailyCapReached -> "Batas harian Dompet Sosmed tercapai (${spentMin}/${bank.dailyCapMinutes}m)."
                bank.enabled && bank.balanceSeconds <= 0 -> "Dompet Sosmed kosong (0m). Kerjakan 1 Soal Kilat atau sprint ${bank.minutesPerReward}m untuk membuka sosmed."
                bank.enabled -> "Dompet Sosmed aktif: saldo ${bank.formattedBalance} · terpakai ${spentMin}/${bank.dailyCapMinutes}m (Jeda Napas ${bank.mindfulPauseSeconds}d)."
                state.settings.enforceDailyQuota -> "Di luar jam belajar, Pembatasan Kuota Harian aktif."
                else -> "BEBAS. Di luar jam belajar, seluruh aplikasi terbuka normal."
            }
            BentoTile(accentGlow = if (anyHardLock || (bank.enabled && bank.balanceSeconds <= 0)) LockInColors.Accent else LockInColors.Good) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Status Kunci Saat Ini", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                        StatusPill(
                            text = when {
                                anyHardLock -> "TERKUNCI"
                                bank.enabled -> "DOMPET ${bank.formattedBalance}"
                                state.settings.enforceDailyQuota -> "KUOTA"
                                else -> "BEBAS"
                            },
                            fg = when {
                                anyHardLock || (bank.enabled && bank.balanceSeconds <= 0) -> LockInColors.AccentHi
                                bank.enabled -> LockInColors.Good
                                state.settings.enforceDailyQuota -> LockInColors.Amber
                                else -> LockInColors.Good
                            },
                            bg = when {
                                anyHardLock || (bank.enabled && bank.balanceSeconds <= 0) -> LockInColors.AccentBg
                                bank.enabled -> LockInColors.GoodBg
                                state.settings.enforceDailyQuota -> LockInColors.AmberBg
                                else -> LockInColors.GoodBg
                            }
                        )
                    }
                    Text(lockReasonText, style = MaterialTheme.typography.bodySmall, color = LockInColors.Muted)
                    if (manualLockOn || timerLockOn) {
                        LiquidGlassButton(
                            onClick = {
                                guardWeakeningAction("Matikan Kunci Manual / Sesi Fokus", requireAlwaysWhenStrict = true) {
                                    if (manualLockOn) vm.toggleManualShield(false)
                                    if (timerLockOn) vm.stopTimer()
                                }
                            },
                            compact = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (state.settings.strictModeEnabled) "Matikan Kunci Sekarang (Strict Challenge)" else "Matikan Kunci Manual / Sesi Sekarang",
                                color = LockInColors.Ink,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Study Bank ("Dompet Menit Sosmed") & Shorts / Browser Social Controls
        item {
            val s = state.settings
            var capSlider by remember(s.studyBankDailyCapMinutes) { mutableFloatStateOf(s.studyBankDailyCapMinutes.toFloat()) }
            var ratioSlider by remember(s.studyBankMinutesPerReward) { mutableFloatStateOf(s.studyBankMinutesPerReward.toFloat()) }
            var pauseSlider by remember(s.mindfulPauseSeconds) { mutableFloatStateOf(s.mindfulPauseSeconds.toFloat()) }

            BentoTile(accentGlow = LockInColors.Accent) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Dompet Menit Sosmed (Study Bank)", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                    Text(
                        "Di luar jam belajar, buka TikTok/IG/Threads butuh saldo menit hasil belajar (termasuk belajar di Gemini/ChatGPT/Claude/YouTube) atau 1 Soal Kilat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LockInColors.Muted
                    )
                    ToggleRow("Aktifkan Dompet Sosmed", s.studyBankEnabled) { next ->
                        if (!next) {
                            guardWeakeningAction("Matikan Dompet Sosmed", requireAlwaysWhenStrict = true) {
                                vm.setStudyBankConfig(enabled = false)
                            }
                        } else {
                            vm.setStudyBankConfig(enabled = true)
                        }
                    }
                    ToggleRow("Kunci YouTube Shorts (Video Kuliah Tetap Bebas)", s.blockYoutubeShorts) { next ->
                        if (!next) {
                            guardWeakeningAction("Matikan Kunci YouTube Shorts") { vm.setStudyBankConfig(blockYoutubeShorts = false) }
                        } else {
                            vm.setStudyBankConfig(blockYoutubeShorts = true)
                        }
                    }
                    ToggleRow("Kunci Sosmed di Chrome / Browser (tiktok.com, ig, threads)", s.blockBrowserSocials) { next ->
                        if (!next) {
                            guardWeakeningAction("Matikan Kunci Sosmed Browser") { vm.setStudyBankConfig(blockBrowserSocials = false) }
                        } else {
                            vm.setStudyBankConfig(blockBrowserSocials = true)
                        }
                    }
                    if (s.studyBankEnabled) {
                        Text(
                            "Rasio: ${ratioSlider.toInt()} mnt belajar = +1 mnt sosmed | 1 Soal = +${s.studyBankQuizRewardMinutes}m",
                            style = MaterialTheme.typography.labelMedium,
                            color = LockInColors.Ink
                        )
                        Slider(
                            value = ratioSlider.coerceIn(2f, 10f),
                            onValueChange = { ratioSlider = it },
                            onValueChangeFinished = {
                                val nextRatio = ratioSlider.toInt()
                                if (nextRatio < s.studyBankMinutesPerReward) {
                                    guardWeakeningAction("Turunkan Rasio Belajar (${s.studyBankMinutesPerReward}m -> ${nextRatio}m)") {
                                        vm.setStudyBankConfig(minutesPerReward = nextRatio)
                                    }
                                    ratioSlider = s.studyBankMinutesPerReward.toFloat()
                                } else {
                                    vm.setStudyBankConfig(minutesPerReward = nextRatio)
                                }
                            },
                            valueRange = 2f..10f,
                            steps = 7,
                            colors = warmSageSliderColors()
                        )
                        Text(
                            "Batas Maksimal Harian (Hard Cap): ${capSlider.toInt()} menit/hari",
                            style = MaterialTheme.typography.labelMedium,
                            color = LockInColors.Ink
                        )
                        Slider(
                            value = capSlider.coerceIn(10f, 60f),
                            onValueChange = { capSlider = it },
                            onValueChangeFinished = {
                                val nextCap = capSlider.toInt()
                                if (nextCap > s.studyBankDailyCapMinutes) {
                                    guardWeakeningAction("Naikkan Hard Cap Sosmed (${s.studyBankDailyCapMinutes}m -> ${nextCap}m)") {
                                        vm.setStudyBankConfig(dailyCapMinutes = nextCap)
                                    }
                                    capSlider = s.studyBankDailyCapMinutes.toFloat()
                                } else {
                                    vm.setStudyBankConfig(dailyCapMinutes = nextCap)
                                }
                            },
                            valueRange = 10f..60f,
                            steps = 9,
                            colors = warmSageSliderColors()
                        )
                        Text(
                            "Jeda Napas Anti-Impulsif sebelum sosmed terbuka: ${pauseSlider.toInt()} detik",
                            style = MaterialTheme.typography.labelMedium,
                            color = LockInColors.Ink
                        )
                        Slider(
                            value = pauseSlider.coerceIn(0f, 15f),
                            onValueChange = { pauseSlider = it },
                            onValueChangeFinished = {
                                val nextPause = pauseSlider.toInt()
                                if (nextPause < s.mindfulPauseSeconds) {
                                    guardWeakeningAction("Kurangi Jeda Napas (${s.mindfulPauseSeconds}d -> ${nextPause}d)") {
                                        vm.setStudyBankConfig(mindfulPauseSeconds = nextPause)
                                    }
                                    pauseSlider = s.mindfulPauseSeconds.toFloat()
                                } else {
                                    vm.setStudyBankConfig(mindfulPauseSeconds = nextPause)
                                }
                            },
                            valueRange = 0f..15f,
                            steps = 14,
                            colors = warmSageSliderColors()
                        )
                    }
                }
            }
        }

        // Permissions Card (including Android 12-15 Exact Alarm!)
        item {
            BentoTile(accentGlow = if (state.permissions.allGranted && state.permissions.exactAlarm) LockInColors.Good else LockInColors.Amber) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Izin Sistem Android", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                    PermissionRow("1. Usage Access (Lacak belajar AI & kuota)", state.permissions.usageAccess) {
                        runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                    PermissionRow("2. Accessibility Service (Wajib untuk blokir & Shorts)", state.permissions.accessibility) {
                        runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    }
                    if (!state.permissions.accessibility) {
                        Text(
                            text = "Catatan Android 13-15: jika tombol Aksesibilitas terkunci (Setelan Terbatas), buka Info Aplikasi Scholarin, ketuk titik 3 kanan atas, lalu pilih Izinkan setelan terbatas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LockInColors.Muted
                        )
                        LiquidGlassButton(
                            onClick = {
                                val appInfo = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { context.startActivity(appInfo) }
                            },
                            compact = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Buka Info Aplikasi (Izinkan Setelan Terbatas)", color = LockInColors.Ink, fontWeight = FontWeight.Medium)
                        }
                    }
                    PermissionRow("3. Display Over Other Apps (Overlay & Jeda Napas)", state.permissions.overlay) {
                        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        PermissionRow("4. Alarm Presisi WIB (Jadwal tepat waktu)", state.permissions.exactAlarm) {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(intent) }
                        }
                    }
                    LiquidGlassButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Bebaskan dari Battery Saver", color = LockInColors.Ink, fontWeight = FontWeight.SemiBold) }
                }
            }
        }

        // Strictness Toggles (Protected by Strict Mode Challenge against 3-second disable)
        item {
            BentoTile {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Aturan App Blocker", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                    Text(
                        "Saat Strict Mode aktif, mematikan kunci atau menonaktifkan perlindungan membutuhkan tantangan matematika + jeda 20 detik agar tidak impulsif.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LockInColors.Muted
                    )
                    ToggleRow("Blokir Otomatis Saat Jam Belajar", state.settings.blockDuringSchedule) { next ->
                        if (!next) {
                            guardWeakeningAction("Matikan Blokir Saat Jam Belajar", requireAlwaysWhenStrict = true) {
                                vm.setBlockDuringSchedule(false)
                            }
                        } else vm.setBlockDuringSchedule(true)
                    }
                    ToggleRow("Kunci Manual Sekarang", state.settings.focusShieldManualOn) { next ->
                        if (!next) {
                            guardWeakeningAction("Matikan Kunci Manual", requireAlwaysWhenStrict = true) {
                                vm.toggleManualShield(false)
                            }
                        } else vm.toggleManualShield(true)
                    }
                    ToggleRow("Batasi Kuota Harian per Aplikasi", state.settings.enforceDailyQuota) { next ->
                        if (!next) {
                            guardWeakeningAction("Matikan Kuota Harian") { vm.setEnforceDailyQuota(false) }
                        } else vm.setEnforceDailyQuota(true)
                    }
                    ToggleRow("Strict Mode (Anti-Cheat + Cooldown + Math)", state.settings.strictModeEnabled) { next ->
                        if (!next) {
                            guardWeakeningAction("Matikan Strict Mode", requireAlwaysWhenStrict = true) {
                                vm.setStrictMode(false)
                            }
                        } else vm.setStrictMode(true)
                    }
                }
            }
        }

        // Expanded Whitelist Banner
        item {
            BentoTile(accentGlow = LockInColors.Accent) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Whitelist Permanen Belajar Aktif", style = MaterialTheme.typography.titleMedium, color = LockInColors.AccentHi)
                    Text(
                        "WhatsApp, Gemini, ChatGPT, Claude, Perplexity, DeepSeek, Chrome (non-sosmed), YouTube (non-Shorts), AnkiDroid, Khan Academy, Notion & Google Docs selalu bebas dan durasinya dikreditkan ke belajar eksternal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LockInColors.Muted
                    )
                }
            }
        }

        // Complete Quick Social Presets (including Threads, TikTok Asia/Lite/Douyin, Facebook, X Lite, SnackVideo)
        item {
            BentoTile {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Target Sosmed Utama", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                    val presetGroups = listOf(
                        Triple("com.zhiliaoapp.musically", "TikTok (Semua Varian)", listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go", "com.tiktok.lite.go", "com.ss.android.ugc.aweme")),
                        Triple("com.instagram.android", "Instagram & Lite", listOf("com.instagram.android", "com.instagram.lite")),
                        Triple("com.instagram.barcelona", "Threads", listOf("com.instagram.barcelona")),
                        Triple("com.twitter.android", "X / Twitter & Lite", listOf("com.twitter.android", "com.twitter.android.lite")),
                        Triple("com.facebook.katana", "Facebook & Messenger", listOf("com.facebook.katana", "com.facebook.lite", "com.facebook.orca")),
                        Triple("com.kwai.video", "SnackVideo / Kwai", listOf("com.kwai.video", "com.smile.gifmaker")),
                        Triple("com.reddit.frontpage", "Reddit", listOf("com.reddit.frontpage")),
                        Triple("com.discord", "Discord", listOf("com.discord"))
                    )
                    presetGroups.forEach { (primaryPkg, lbl, allPkgs) ->
                        val primaryRule = rulesByPkg[primaryPkg]
                        val isBlocked = allPkgs.any { rulesByPkg[it]?.isBlocked ?: (it == primaryPkg) }
                        val brandRes = brandDrawableForPackage(primaryPkg)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(32.dp).clip(CircleShape).background(LockInColors.SurfaceAlt),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (brandRes != null) {
                                        val isMonoWhiteIcon = brandRes == R.drawable.ic_brand_tiktok || brandRes == R.drawable.ic_brand_x
                                        Image(
                                            painter = painterResource(brandRes),
                                            contentDescription = lbl,
                                            colorFilter = if (isMonoWhiteIcon) ColorFilter.tint(LockInColors.Ink) else null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        PhosphorIcon(R.drawable.ic_lock, tint = LockInColors.Accent, size = 15.dp)
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(lbl, style = MaterialTheme.typography.bodyLarge, color = LockInColors.Ink)
                            }
                            Switch(
                                checked = isBlocked,
                                onCheckedChange = {
                                    val applyToggle = {
                                        allPkgs.forEach { p ->
                                            vm.toggleBlockedApp(p, lbl, isBlocked, primaryRule?.dailyLimitMinutes ?: 15)
                                        }
                                    }
                                    if (isBlocked) {
                                        guardWeakeningAction("Buka Blokir $lbl") { applyToggle() }
                                    } else {
                                        applyToggle()
                                    }
                                },
                                colors = warmSageSwitchColors()
                            )
                        }
                    }
                }
            }
        }

        item {
            LiquidGlassPrimaryButton(
                onClick = { vm.blockAllDetectedSocialAndGames() },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                PhosphorIcon(R.drawable.ic_lock, tint = LockInColors.OnAccent, size = 16.dp)
                Spacer(Modifier.width(6.dp))
                Text("Blokir Semua Sosmed & Game", color = LockInColors.OnAccent, fontWeight = FontWeight.Bold)
            }
        }

        item {
            Text("Aplikasi Terpasang (${state.installedApps.size})", style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
        }

        items(state.installedApps, key = { it.packageName }) { app ->
            val isPermWhitelist = app.packageName in AppBlockerRuleEvaluator.PERMANENT_WHITELIST
            val rule = rulesByPkg[app.packageName]
            val isBlocked = !isPermWhitelist && (rule?.isBlocked ?: (app.packageName in AppBlockerRuleEvaluator.DEFAULT_BLOCKED_SOCIAL_PACKAGES))
            val quota = (rule?.dailyLimitMinutes ?: 15).coerceIn(5, 120)
            var sliderQuota by remember(app.packageName, quota) { mutableFloatStateOf(quota.toFloat()) }
            val appIcon = remember(app.packageName) { loadAppBitmap(context.packageManager, app.packageName) }

            BentoTile {
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            if (appIcon != null) {
                                Image(
                                    bitmap = appIcon,
                                    contentDescription = app.label,
                                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                            Column {
                                Text(app.label, style = MaterialTheme.typography.titleMedium, color = LockInColors.Ink)
                                Text(app.packageName, style = MaterialTheme.typography.labelMedium, color = LockInColors.Muted)
                            }
                        }
                        if (isPermWhitelist) {
                            StatusPill("Selalu Bebas", fg = LockInColors.Good, bg = LockInColors.GoodBg)
                        } else {
                            Switch(
                                checked = isBlocked,
                                onCheckedChange = {
                                    if (isBlocked) {
                                        guardWeakeningAction("Buka Blokir ${app.label}") {
                                            vm.toggleBlockedApp(app.packageName, app.label, true, quota)
                                        }
                                    } else {
                                        vm.toggleBlockedApp(app.packageName, app.label, false, quota)
                                    }
                                },
                                colors = warmSageSwitchColors()
                            )
                        }
                    }
                    if (isBlocked && !isPermWhitelist) {
                        Spacer(Modifier.height(4.dp))
                        Text("Kuota harian: ${sliderQuota.toInt()} menit", style = MaterialTheme.typography.labelMedium, color = LockInColors.Muted)
                        Slider(
                            value = sliderQuota.coerceIn(5f, 120f),
                            onValueChange = { sliderQuota = it.coerceIn(5f, 120f) },
                            onValueChangeFinished = {
                                val nextVal = sliderQuota.toInt().coerceIn(5, 120)
                                if (rule != null) {
                                    vm.updateAppDailyLimit(rule, nextVal)
                                } else {
                                    vm.toggleBlockedApp(app.packageName, app.label, false, nextVal)
                                }
                            },
                            valueRange = 5f..120f,
                            steps = 22,
                            colors = warmSageSliderColors()
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(92.dp)) }
    }

    pendingStrictAction?.let { (label, onConfirmAction) ->
        StrictFrictionConfirmDialog(
            actionLabel = label,
            onDismiss = { pendingStrictAction = null },
            onPassed = {
                pendingStrictAction = null
                onConfirmAction()
            }
        )
    }
}

@Composable
fun StrictFrictionConfirmDialog(
    actionLabel: String,
    onDismiss: () -> Unit,
    onPassed: () -> Unit
) {
    val challenges = remember(actionLabel) { StrictModeChallengeGenerator.generate() }
    var a1 by remember(actionLabel) { mutableStateOf("") }
    var a2 by remember(actionLabel) { mutableStateOf("") }
    var errorMsg by remember(actionLabel) { mutableStateOf<String?>(null) }
    var cooldownSec by remember(actionLabel) { mutableIntStateOf(20) }

    LaunchedEffect(actionLabel) {
        while (cooldownSec > 0) {
            delay(1_000L)
            cooldownSec--
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Strict Mode: $actionLabel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Selesaikan 2 soal & tunggu jeda anti-impulsif sebelum melonggarkan perlindungan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LockInColors.Muted
                )
                Text(
                    if (cooldownSec > 0) "Jeda wajib: ${cooldownSec} detik lagi..." else "Jeda selesai. Verifikasi jawaban:",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (cooldownSec > 0) LockInColors.Amber else LockInColors.Good,
                    fontWeight = FontWeight.SemiBold
                )
                Text("1. ${challenges[0].prompt}", style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                OutlinedTextField(value = a1, onValueChange = { a1 = it }, label = { Text("Jawaban #1") }, singleLine = true)
                Text("2. ${challenges[1].prompt}", style = MaterialTheme.typography.bodySmall, color = LockInColors.Ink)
                OutlinedTextField(value = a2, onValueChange = { a2 = it }, label = { Text("Jawaban #2") }, singleLine = true)
                errorMsg?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = LockInColors.Urgent)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = cooldownSec == 0,
                onClick = {
                    if (StrictModeChallengeGenerator.verify(challenges, listOf(a1, a2))) {
                        onPassed()
                    } else {
                        errorMsg = "Jawaban belum tepat. Fokus dulu atau hitung ulang."
                    }
                }
            ) {
                Text(
                    if (cooldownSec > 0) "Tunggu (${cooldownSec}d)" else "Verifikasi",
                    color = if (cooldownSec > 0) LockInColors.Muted else LockInColors.Urgent,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal (Tetap Fokus)") }
        }
    )
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onGrant: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = LockInColors.Ink, modifier = Modifier.weight(1f))
        if (granted) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PhosphorIcon(R.drawable.ic_check_circle, tint = LockInColors.Good, size = 16.dp)
                Spacer(Modifier.width(4.dp))
                Text("Aktif", style = MaterialTheme.typography.labelMedium, color = LockInColors.Good)
            }
        } else {
            LiquidGlassButton(onClick = onGrant, compact = true, tint = LockInColors.AccentHi) {
                Text("Aktifkan", style = MaterialTheme.typography.labelMedium, color = LockInColors.AccentHi, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun warmSageSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = LockInColors.SurfacePure,
    checkedTrackColor = LockInColors.Accent,
    uncheckedThumbColor = LockInColors.SurfacePure,
    uncheckedTrackColor = LockInColors.SurfaceAlt,
    uncheckedBorderColor = LockInColors.Border
)

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = LockInColors.Ink, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, colors = warmSageSwitchColors())
    }
}
