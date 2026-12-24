package com.lockin.app.service

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.lockin.app.MainActivity
import com.lockin.app.data.local.AppDatabase
import com.lockin.app.data.local.BlockedAppRuleEntity
import com.lockin.app.data.local.BlockedAttemptLogEntity
import com.lockin.app.data.local.StudyScheduleBlockEntity
import com.lockin.app.data.preferences.LockInPreferences
import com.lockin.app.data.preferences.LockInSettings
import com.lockin.app.domain.AppBlockerRuleEvaluator
import com.lockin.app.domain.BlockDecisionReason
import com.lockin.app.domain.BlockEvaluationResult
import com.lockin.app.domain.StudyBankEngine
import com.lockin.app.domain.WibTimeConverter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.time.ZonedDateTime
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class AppBlockerAccessibilityService : AccessibilityService(), KoinComponent {

    private val db: AppDatabase by inject()
    private val prefs: LockInPreferences by inject()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var overlayManager: BlockingOverlayManager

    @Volatile private var latestSettings = LockInSettings()
    @Volatile private var rulesMap: Map<String, BlockedAppRuleEntity> = emptyMap()
    @Volatile private var activeSchedules: List<StudyScheduleBlockEntity> = emptyList()
    @Volatile private var cachedUsageMinutes: Map<String, Int> = emptyMap()
    @Volatile private var lastUsageFetchEpoch = 0L
    @Volatile private var lastContentCheckEpoch = 0L
    @Volatile private var lastKickEpoch = 0L
    @Volatile private var lastOverlayShowEpoch = 0L
    private val lastVirtualByPkg = ConcurrentHashMap<String, Pair<Long, VisibleWindowTarget?>>()
    private var screenStateReceiver: BroadcastReceiver? = null

    private val temporaryUnlocks = ConcurrentHashMap<String, Long>()
    private val lastLoggedAttempt = ConcurrentHashMap<String, Long>()

    // Mindful Pause + Active Study Bank drain state
    @Volatile private var activeDrainTargetKey: String? = null
    @Volatile private var activeDrainLabel: String = ""
    @Volatile private var mindfulPausePassedKey: String? = null
    @Volatile private var leftSocialAtEpoch: Long = 0L
    private var drainTickerJob: Job? = null
    private var pendingSpendBufferSec: Int = 0
    private var continuousSocialSec: Int = 0
    private var warned60sThisVisit: Boolean = false

    private data class VisibleWindowTarget(
        val targetKey: String,
        val packageName: String,
        val isYoutubeShorts: Boolean = false,
        val browserSocialLabel: String? = null
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlayManager = BlockingOverlayManager(this)
        registerScreenOffReceiver()

        serviceScope.launch(Dispatchers.IO) {
            runCatching { latestSettings = prefs.getCurrentSettings() }
            runCatching { rulesMap = db.blockerDao().getRulesOnce().associateBy { it.packageName } }
            runCatching { activeSchedules = db.scheduleDao().getEnabledOnce() }
            runCatching {
                cachedUsageMinutes = UsageStatsQuotaTracker.getTodayUsageMinutesByPackage(this@AppBlockerAccessibilityService)
                lastUsageFetchEpoch = System.currentTimeMillis()
            }
        }

        serviceScope.launch {
            prefs.settingsFlow.collectLatest { s ->
                val shieldJustEnabled = (!latestSettings.focusShieldManualOn && s.focusShieldManualOn) ||
                    (!latestSettings.activeFocusBlockApps && s.activeFocusBlockApps) ||
                    (!latestSettings.blockDuringSchedule && s.blockDuringSchedule) ||
                    (!latestSettings.enforceDailyQuota && s.enforceDailyQuota) ||
                    (!latestSettings.studyBankEnabled && s.studyBankEnabled)
                val shieldTurnedOff = (latestSettings.focusShieldManualOn && !s.focusShieldManualOn) ||
                    (latestSettings.activeFocusBlockApps && !s.activeFocusBlockApps) ||
                    (latestSettings.blockDuringSchedule && !s.blockDuringSchedule) ||
                    (latestSettings.enforceDailyQuota && !s.enforceDailyQuota) ||
                    (latestSettings.studyBankEnabled && !s.studyBankEnabled)
                latestSettings = s
                if (shieldJustEnabled) {
                    evaluateVisibleWindows(eventPkg = null)
                } else if (shieldTurnedOff && overlayManager.isShowing()) {
                    val nowWib = ZonedDateTime.now(WibTimeConverter.WIB_ZONE)
                    val stillInSchedule = s.blockDuringSchedule &&
                        AppBlockerRuleEvaluator.findActiveStudyBlock(activeSchedules, nowWib) != null
                    if (!s.focusShieldManualOn && !s.activeFocusBlockApps && !stillInSchedule && !s.studyBankEnabled && !s.enforceDailyQuota) {
                        overlayManager.dismiss()
                    }
                }
            }
        }
        serviceScope.launch {
            db.blockerDao().observeRules().collectLatest { list ->
                rulesMap = list.associateBy { it.packageName }
            }
        }
        serviceScope.launch {
            db.scheduleDao().observeAll().collectLatest { list ->
                activeSchedules = list.filter { it.isEnabled }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val type = event?.eventType ?: return
        val nowEpoch = System.currentTimeMillis()
        if (type == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            if (nowEpoch - lastContentCheckEpoch < 400L) return
            lastContentCheckEpoch = nowEpoch
        } else if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && type != AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            return
        }

        val eventPkg = event.packageName?.toString()?.takeIf { it.isNotBlank() }
        evaluateVisibleWindows(eventPkg)
    }

    private fun collectVisibleAppPackages(eventPkg: String?): Set<String> {
        val visible = linkedSetOf<String>()
        runCatching {
            windows?.forEach { win ->
                if (win.type == AccessibilityWindowInfo.TYPE_APPLICATION) {
                    val pkg = win.root?.packageName?.toString()?.takeIf { it.isNotBlank() }
                    if (pkg != null && !AppBlockerRuleEvaluator.isSystemTransientPackage(pkg) && pkg != packageName) {
                        visible.add(pkg)
                    }
                }
            }
        }
        runCatching { rootInActiveWindow?.packageName?.toString() }
            .getOrNull()
            ?.takeIf { it.isNotBlank() && !AppBlockerRuleEvaluator.isSystemTransientPackage(it) && it != packageName }
            ?.let { visible.add(it) }
        if (visible.isEmpty() && eventPkg != null && !AppBlockerRuleEvaluator.isSystemTransientPackage(eventPkg) && eventPkg != packageName) {
            visible.add(eventPkg)
        }
        return visible
    }

    private fun registerScreenOffReceiver() {
        if (screenStateReceiver != null) return
        val rx = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                    stopStudyBankDrain(System.currentTimeMillis())
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(rx, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(rx, filter)
            }
            screenStateReceiver = rx
        }
    }

    private fun isScreenUnlockedInteractive(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val interactive = pm?.isInteractive ?: true
        val locked = km?.isKeyguardLocked ?: false
        return interactive && !locked
    }

    /**
     * Bounded, fast DOM inspection for YouTube Shorts & Browser social-media URL bypasses.
     * Supports split-screen windows (scans matching window root, not only rootInActiveWindow)
     * and caches per-package results across 250ms throttle so Study Bank drain never drops.
     */
    private fun inspectVirtualSocialTarget(pkg: String, nowEpoch: Long): VisibleWindowTarget? {
        val isYoutube = pkg == "com.google.android.youtube" && latestSettings.blockYoutubeShorts
        val isBrowser = pkg in AppBlockerRuleEvaluator.BROWSER_PACKAGES && latestSettings.blockBrowserSocials
        if (!isYoutube && !isBrowser) return null

        val cached = lastVirtualByPkg[pkg]
        if (cached != null && (nowEpoch - cached.first) < 250L) {
            return cached.second
        }

        // Collect all matching window roots (supports split-screen / multi-window!)
        val roots = buildList {
            runCatching {
                windows?.forEach { win ->
                    if (win.type == AccessibilityWindowInfo.TYPE_APPLICATION) {
                        val r = win.root
                        if (r != null && r.packageName?.toString() == pkg) add(r)
                    }
                }
            }
            runCatching { rootInActiveWindow }.getOrNull()?.let { r ->
                if (r.packageName?.toString() == pkg && none { it == r }) add(r)
            }
        }
        if (roots.isEmpty()) {
            lastVirtualByPkg[pkg] = nowEpoch to null
            return null
        }

        var detectedTarget: VisibleWindowTarget? = null
        if (isYoutube) {
            val shortsIds = listOf(
                "com.google.android.youtube:id/reel_recycler",
                "com.google.android.youtube:id/reel_player_page_container",
                "com.google.android.youtube:id/shorts_player",
                "com.google.android.youtube:id/reel_watch_fragment_root"
            )
            outerYt@ for (root in roots) {
                for (vid in shortsIds) {
                    val found = runCatching { root.findAccessibilityNodeInfosByViewId(vid) }.getOrNull()
                    if (!found.isNullOrEmpty()) {
                        detectedTarget = VisibleWindowTarget(
                            targetKey = "$pkg#shorts",
                            packageName = pkg,
                            isYoutubeShorts = true
                        )
                        break@outerYt
                    }
                }
            }
        } else if (isBrowser) {
            val urlBarIds = listOf(
                "$pkg:id/url_bar",
                "$pkg:id/location_bar_edit_text",
                "$pkg:id/mozac_browser_toolbar_url_view",
                "$pkg:id/url_field",
                "$pkg:id/search_box_text",
                "com.android.chrome:id/url_bar"
            )
            outerBr@ for (root in roots) {
                for (vid in urlBarIds) {
                    val nodes = runCatching { root.findAccessibilityNodeInfosByViewId(vid) }.getOrNull()
                    if (!nodes.isNullOrEmpty()) {
                        for (node in nodes) {
                            val rawUrl = node.text?.toString()
                            val detected = AppBlockerRuleEvaluator.detectBlockedSocialUrlLabel(rawUrl)
                            if (detected != null) {
                                detectedTarget = VisibleWindowTarget(
                                    targetKey = "$pkg#social#$detected",
                                    packageName = pkg,
                                    browserSocialLabel = detected
                                )
                                break@outerBr
                            }
                        }
                    }
                }
                val detectedFromFallback = findSocialUrlBounded(root, maxNodes = 40)
                if (detectedFromFallback != null) {
                    detectedTarget = VisibleWindowTarget(
                        targetKey = "$pkg#social#$detectedFromFallback",
                        packageName = pkg,
                        browserSocialLabel = detectedFromFallback
                    )
                    break@outerBr
                }
            }
        }
        lastVirtualByPkg[pkg] = nowEpoch to detectedTarget
        return detectedTarget
    }

    private fun findSocialUrlBounded(root: AccessibilityNodeInfo, maxNodes: Int): String? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < maxNodes) {
            val node = queue.removeFirst()
            visited++
            val vid = node.viewIdResourceName.orEmpty().lowercase()
            val cls = node.className?.toString().orEmpty()
            if (vid.contains("url") || vid.contains("address") || vid.contains("omnibox") || cls.contains("EditText")) {
                val label = AppBlockerRuleEvaluator.detectBlockedSocialUrlLabel(node.text?.toString())
                if (label != null) return label
            }
            val childCount = node.childCount.coerceAtMost(8)
            for (i in 0 until childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    private fun evaluateVisibleWindows(eventPkg: String?) {
        if (!::overlayManager.isInitialized) return
        val nowEpoch = System.currentTimeMillis()
        if (!isScreenUnlockedInteractive()) {
            stopStudyBankDrain(nowEpoch)
            return
        }
        val visiblePackages = collectVisibleAppPackages(eventPkg)

        // Scholarin brought to foreground without any blocked pane beside it -> dismiss overlay cleanly
        if (eventPkg == packageName && overlayManager.isShowing()) {
            val graceActive = (nowEpoch - lastOverlayShowEpoch) < 700L
            if (!graceActive && visiblePackages.isEmpty()) {
                val activeRootPkg = runCatching { rootInActiveWindow?.packageName?.toString() }.getOrNull()
                if (activeRootPkg == packageName) {
                    overlayManager.dismiss()
                }
            }
            stopStudyBankDrain(nowEpoch)
            return
        }

        if (visiblePackages.isEmpty()) {
            stopStudyBankDrain(nowEpoch)
            return
        }

        // Refresh usage cache & external AI/YouTube study credit asynchronously every 30s
        if (nowEpoch - lastUsageFetchEpoch > 30_000L) {
            lastUsageFetchEpoch = nowEpoch
            serviceScope.launch(Dispatchers.IO) {
                cachedUsageMinutes = UsageStatsQuotaTracker.getTodayUsageMinutesByPackage(this@AppBlockerAccessibilityService)
                if (latestSettings.studyBankEnabled &&
                    UsageStatsQuotaTracker.hasUsageStatsPermission(this@AppBlockerAccessibilityService) &&
                    !FocusTimerStateHolder.state.value.isRunning
                ) {
                    runCatching {
                        val summary = UsageStatsQuotaTracker.getTodayExternalStudySummary(this@AppBlockerAccessibilityService)
                        if (summary.totalCreditedMinutes > 0) {
                            prefs.syncExternalStudyUsage(summary.totalCreditedMinutes, summary.summaryText)
                        }
                    }
                }
                launch(Dispatchers.Main.immediate) {
                    evaluateVisibleWindows(eventPkg = null)
                }
            }
        }

        val nowWib = ZonedDateTime.now(WibTimeConverter.WIB_ZONE)
        var matchedDrainTarget: Pair<String, String>? = null

        for (pkg in visiblePackages) {
            // 1. Inspect virtual social targets inside whitelisted YouTube (Shorts) or Browsers (tiktok.com, instagram.com, threads.net)
            val virtualTarget = inspectVirtualSocialTarget(pkg, nowEpoch)
            val candidate = virtualTarget ?: VisibleWindowTarget(targetKey = pkg, packageName = pkg)

            if (virtualTarget == null && pkg in AppBlockerRuleEvaluator.PERMANENT_WHITELIST) {
                continue
            }

            val tempExpiry = temporaryUnlocks[candidate.targetKey] ?: temporaryUnlocks[pkg] ?: 0L
            if (nowEpoch < tempExpiry) continue

            // Reset mindful-pause pass whenever user left social media for >= 4s (even when returning to the SAME app!)
            if (mindfulPausePassedKey != null && leftSocialAtEpoch > 0L && (nowEpoch - leftSocialAtEpoch) >= 4_000L) {
                mindfulPausePassedKey = null
            }
            val pausePassed = (mindfulPausePassedKey == candidate.targetKey)

            val decision = AppBlockerRuleEvaluator.evaluateTarget(
                packageName = candidate.packageName,
                settings = latestSettings,
                rulesByPackage = rulesMap,
                schedules = activeSchedules,
                now = nowWib,
                todayUsageMinutesByPackage = cachedUsageMinutes,
                isYoutubeShorts = candidate.isYoutubeShorts,
                browserSocialLabel = candidate.browserSocialLabel,
                mindfulPausePassed = pausePassed,
                respectStudyBank = true
            )

            if (decision.shouldBlock && decision.reason != null) {
                stopStudyBankDrain(nowEpoch)
                enforceBlock(candidate, decision, nowEpoch)
                return
            }

            if (decision.shouldDrainStudyBank) {
                val label = decision.targetLabelOverride
                    ?: rulesMap[pkg]?.appLabel
                    ?: AppBlockerRuleEvaluator.DEFAULT_BLOCKED_SOCIAL_PACKAGES[pkg]
                    ?: pkg
                matchedDrainTarget = candidate.targetKey to label
            }
        }

        if (matchedDrainTarget != null) {
            startOrKeepStudyBankDrain(matchedDrainTarget.first, matchedDrainTarget.second)
        } else {
            stopStudyBankDrain(nowEpoch)
        }

        // Dismiss overlay cleanly when user returned to a clean non-blocked app (including clean YouTube/Chrome study tabs after exiting Shorts/social URL!)
        if (overlayManager.isShowing()) {
            val showingVirtual = overlayManager.currentBlockedPackage?.let { it.contains("#shorts") || it.contains("#social#") } == true
            val graceMs = when {
                showingVirtual -> 700L
                latestSettings.strictModeEnabled && overlayManager.currentReason != BlockDecisionReason.MINDFUL_PAUSE -> 31_000L
                else -> 1_800L
            }
            val graceActive = (nowEpoch - lastOverlayShowEpoch) < graceMs
            val safeToDismiss = if (showingVirtual) {
                visiblePackages.any { it !in AppBlockerRuleEvaluator.LAUNCHER_PACKAGES }
            } else {
                visiblePackages.any {
                    it !in AppBlockerRuleEvaluator.LAUNCHER_PACKAGES && it != "com.google.android.youtube"
                }
            }
            if (!graceActive && safeToDismiss) {
                overlayManager.dismiss()
            }
        }
    }

    private fun startOrKeepStudyBankDrain(targetKey: String, label: String) {
        leftSocialAtEpoch = 0L
        if (activeDrainTargetKey == targetKey && drainTickerJob?.isActive == true) return
        activeDrainTargetKey = targetKey
        activeDrainLabel = label
        continuousSocialSec = 0
        warned60sThisVisit = false
        drainTickerJob?.cancel()
        drainTickerJob = serviceScope.launch {
            while (isActive && activeDrainTargetKey == targetKey) {
                delay(1_000L)
                if (!isScreenUnlockedInteractive()) {
                    stopStudyBankDrain(System.currentTimeMillis())
                    break
                }
                val s = latestSettings
                if (!s.studyBankEnabled) break
                pendingSpendBufferSec += 1
                continuousSocialSec += 1

                val snap = StudyBankEngine.snapshotForToday(s)
                val projectedRemaining = (snap.balanceSeconds - pendingSpendBufferSec).coerceAtLeast(0)

                // Time-blindness warning at 60s left
                if (!warned60sThisVisit && projectedRemaining in 1..60 && snap.balanceSeconds > 60) {
                    warned60sThisVisit = true
                    overlayManager.showTimeWarningBanner(
                        "Dompet Sosmed tinggal 1 menit lagi ($activeDrainLabel)",
                        isUrgent = true
                    )
                }

                // Time-blindness reality check every 5 continuous minutes
                if (continuousSocialSec > 0 && continuousSocialSec % 300 == 0 && projectedRemaining > 60) {
                    overlayManager.showTimeWarningBanner(
                        "Sudah ${continuousSocialSec / 60}m di $activeDrainLabel · Saldo: ${projectedRemaining / 60}m",
                        isUrgent = false
                    )
                }

                // Flush to DataStore every 5s or immediately on reaching 0
                if (pendingSpendBufferSec >= 5 || projectedRemaining <= 0) {
                    val toSpend = pendingSpendBufferSec
                    pendingSpendBufferSec = 0
                    val remaining = prefs.spendStudyBankSeconds(toSpend)
                    if (remaining <= 0) {
                        // Synchronously mirror balance=0 into latestSettings BEFORE re-evaluating so it triggers STUDY_BANK_EMPTY (not stale MINDFUL_PAUSE!)
                        latestSettings = latestSettings.copy(studyBankBalanceSeconds = 0)
                        mindfulPausePassedKey = null
                        activeDrainTargetKey = null
                        evaluateVisibleWindows(eventPkg = null)
                        break
                    }
                }
            }
        }
    }

    private fun stopStudyBankDrain(nowEpoch: Long) {
        if (activeDrainTargetKey != null) {
            leftSocialAtEpoch = nowEpoch
            activeDrainTargetKey = null
        }
        drainTickerJob?.cancel()
        drainTickerJob = null
        if (pendingSpendBufferSec > 0) {
            val flush = pendingSpendBufferSec
            pendingSpendBufferSec = 0
            serviceScope.launch(Dispatchers.IO) {
                runCatching { prefs.spendStudyBankSeconds(flush) }
            }
        }
    }

    private fun enforceBlock(
        target: VisibleWindowTarget,
        decision: BlockEvaluationResult,
        nowEpoch: Long
    ) {
        val reason = decision.reason ?: return
        val pkg = target.packageName
        val appLabel = decision.targetLabelOverride
            ?: rulesMap[pkg]?.appLabel
            ?: AppBlockerRuleEvaluator.DEFAULT_BLOCKED_SOCIAL_PACKAGES[pkg]
            ?: pkg
        val activeTitle = latestSettings.activeFocusTitle.ifBlank {
            decision.activeScheduleTitle.orEmpty()
        }

        // Prevent infinite PiP / floating-window kick loop: if overlay is already showing for this exact target & reason, stay put!
        if (overlayManager.isShowing() && overlayManager.currentBlockedPackage == target.targetKey && overlayManager.currentReason == reason) {
            return
        }

        val lastLog = lastLoggedAttempt[target.targetKey] ?: 0L
        if (reason != BlockDecisionReason.MINDFUL_PAUSE && nowEpoch - lastLog > 3_500L) {
            lastLoggedAttempt[target.targetKey] = nowEpoch
            serviceScope.launch(Dispatchers.IO) {
                db.blockerDao().logAttempt(
                    BlockedAttemptLogEntity(
                        id = UUID.randomUUID().toString(),
                        packageName = pkg,
                        appLabel = appLabel,
                        timestampEpoch = nowEpoch,
                        reason = reason.name,
                        bypassed = false
                    )
                )
            }
        }

        // Layer 1 (hard exits, throttled to prevent PiP infinite Home loop):
        // Do NOT kick away during Mindful Pause so pressing "Lanjutkan" lands right back inside the app seamlessly.
        if (reason != BlockDecisionReason.MINDFUL_PAUSE && nowEpoch - lastKickEpoch > 1_200L) {
            lastKickEpoch = nowEpoch
            if (target.isYoutubeShorts || !target.browserSocialLabel.isNullOrBlank()) {
                // Close Shorts / social browser page cleanly without killing the user's normal YouTube/Chrome study tabs
                performGlobalAction(GLOBAL_ACTION_BACK)
            } else {
                performGlobalAction(GLOBAL_ACTION_HOME)
            }
        }

        // Layer 2: Calm Warm Sage overlay
        val bankSnap = StudyBankEngine.snapshotForToday(latestSettings)
        val emergencyLeft = StudyBankEngine.emergencyUnlocksRemainingToday(latestSettings)

        if (Settings.canDrawOverlays(this)) {
            lastOverlayShowEpoch = nowEpoch
            overlayManager.show(
                blockedPackage = target.targetKey,
                appLabel = appLabel,
                reason = reason,
                activeGoalTitle = activeTitle,
                strictModeEnabled = latestSettings.strictModeEnabled,
                bankSnapshot = bankSnap,
                emergencyUnlocksRemaining = emergencyLeft,
                onTemporaryUnlock = { unlockedKey ->
                    temporaryUnlocks[unlockedKey] = System.currentTimeMillis() + 5 * 60_000L
                    serviceScope.launch(Dispatchers.IO) {
                        prefs.recordEmergencyUnlock()
                        db.blockerDao().logAttempt(
                            BlockedAttemptLogEntity(
                                id = UUID.randomUUID().toString(),
                                packageName = pkg,
                                appLabel = appLabel,
                                timestampEpoch = System.currentTimeMillis(),
                                reason = reason.name,
                                bypassed = true
                            )
                        )
                    }
                },
                onMindfulPauseContinue = { passedKey ->
                    mindfulPausePassedKey = passedKey
                    leftSocialAtEpoch = 0L
                    // Only start draining if the user is still inside a non-launcher app (never drain on Home screen!)
                    val curVisible = collectVisibleAppPackages(null)
                    if (curVisible.any { it !in AppBlockerRuleEvaluator.LAUNCHER_PACKAGES }) {
                        startOrKeepStudyBankDrain(passedKey, appLabel)
                    }
                }
            )
        } else if (reason != BlockDecisionReason.MINDFUL_PAUSE && nowEpoch - lastOverlayShowEpoch > 1_000L) {
            lastOverlayShowEpoch = nowEpoch
            val returnIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            runCatching { startActivity(returnIntent) }
        }
    }

    override fun onInterrupt() {
        stopStudyBankDrain(System.currentTimeMillis())
        if (::overlayManager.isInitialized) {
            overlayManager.dismissWarningBanner()
            overlayManager.dismiss()
        }
    }

    override fun onDestroy() {
        screenStateReceiver?.let { runCatching { unregisterReceiver(it) } }
        screenStateReceiver = null
        stopStudyBankDrain(System.currentTimeMillis())
        if (::overlayManager.isInitialized) {
            overlayManager.dismissWarningBanner()
            overlayManager.dismiss()
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        fun isAccessibilityEnabled(context: Context): Boolean {
            val expected = ComponentName(context, AppBlockerAccessibilityService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            while (splitter.hasNext()) {
                val component = ComponentName.unflattenFromString(splitter.next())
                if (component == expected) return true
            }
            return false
        }
    }
}
