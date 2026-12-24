package com.lockin.app.service

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.PowerManager
import android.os.Process
import com.lockin.app.domain.ExternalStudySummary
import com.lockin.app.domain.StudyBankEngine
import com.lockin.app.domain.WibTimeConverter
import java.time.LocalDate

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isLikelySocialOrGame: Boolean
)

data class UsageEventSample(
    val packageName: String?,
    val className: String?,
    val eventType: Int,
    val timeStamp: Long
)

object UsageStatsQuotaTracker {

    private const val MAX_UNCLOSED_SPAN_MS = 3L * 60L * 60L * 1000L // 3h safety ceiling against dropped pause events

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getTodayUsageMinutesByPackage(context: Context): Map<String, Int> {
        if (!hasUsageStatsPermission(context)) return emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyMap()
        val start = LocalDate.now(WibTimeConverter.WIB_ZONE)
            .atStartOfDay(WibTimeConverter.WIB_ZONE)
            .toInstant()
            .toEpochMilli()
        val end = System.currentTimeMillis().coerceAtLeast(start + 1L)
        val lookbackStart = (start - 4L * 60L * 60L * 1000L).coerceAtLeast(0L)
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val screenCurrentlyInteractive = runCatching { pm?.isInteractive ?: true }.getOrDefault(true)

        val events = runCatching { usm.queryEvents(lookbackStart, end) }.getOrNull() ?: return emptyMap()
        val samples = ArrayList<UsageEventSample>(256)
        val ev = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(ev)
            samples.add(
                UsageEventSample(
                    packageName = ev.packageName,
                    className = ev.className,
                    eventType = ev.eventType,
                    timeStamp = ev.timeStamp
                )
            )
        }
        return aggregateForegroundMinutes(
            events = samples,
            windowStartMs = start,
            windowEndMs = end,
            screenCurrentlyInteractive = screenCurrentlyInteractive
        )
    }

    fun getTodayExternalStudySummary(context: Context): ExternalStudySummary {
        val usage = getTodayUsageMinutesByPackage(context)
        return StudyBankEngine.computeExternalStudySummary(usage)
    }

    /**
     * Pure, deterministic UsageEvents aggregator:
     * - Closes all active sessions immediately on SCREEN_NON_INTERACTIVE, KEYGUARD_SHOWN, and DEVICE_SHUTDOWN
     *   so locked/screen-off hours NEVER inflate app usage.
     * - Uses lookback events before windowStartMs and clamps intervals to [windowStartMs, windowEndMs]
     *   so sessions crossing 00:00 WIB are counted accurately without 0-minute undercount.
     * - Caps stale unclosed sessions if the OS dropped a PAUSED/STOPPED callback.
     */
    internal fun aggregateForegroundMinutes(
        events: List<UsageEventSample>,
        windowStartMs: Long,
        windowEndMs: Long,
        screenCurrentlyInteractive: Boolean = true
    ): Map<String, Int> {
        if (windowEndMs <= windowStartMs) return emptyMap()
        val activeActivities = mutableMapOf<String, MutableSet<String>>()
        val pkgSessionStart = mutableMapOf<String, Long>()
        val totalMs = mutableMapOf<String, Long>()
        var screenOff = false

        fun addClamped(pkg: String, rawStart: Long, rawEnd: Long) {
            val s = rawStart.coerceAtLeast(windowStartMs)
            val e = rawEnd.coerceAtMost(windowEndMs)
            if (e > s) {
                val span = (e - s).coerceAtMost(MAX_UNCLOSED_SPAN_MS)
                totalMs[pkg] = (totalMs[pkg] ?: 0L) + span
            }
        }

        fun closeAllOpenSessions(atEpochMs: Long) {
            pkgSessionStart.forEach { (p, s) -> addClamped(p, s, atEpochMs) }
            pkgSessionStart.clear()
            activeActivities.clear()
        }

        for (ev in events) {
            when (ev.eventType) {
                UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                UsageEvents.Event.KEYGUARD_SHOWN,
                UsageEvents.Event.DEVICE_SHUTDOWN -> {
                    closeAllOpenSessions(ev.timeStamp)
                    screenOff = true
                }
                UsageEvents.Event.SCREEN_INTERACTIVE,
                UsageEvents.Event.KEYGUARD_HIDDEN -> {
                    screenOff = false
                }
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    val pkg = ev.packageName ?: continue
                    val cls = ev.className ?: "_default"
                    screenOff = false
                    // Close any stale other package that dropped its PAUSED/STOPPED event > 20m ago
                    val staleOther = pkgSessionStart.entries.filter { (otherPkg, startTs) ->
                        otherPkg != pkg && (ev.timeStamp - startTs) > 20L * 60_000L
                    }.map { it.key }
                    staleOther.forEach { otherPkg ->
                        val s = pkgSessionStart.remove(otherPkg)
                        activeActivities.remove(otherPkg)
                        // Cap dropped-pause stale spans at 15 min so a missing ACTIVITY_PAUSED never credits 3 hours!
                        if (s != null) addClamped(otherPkg, s, minOf(ev.timeStamp, s + 15L * 60_000L))
                    }
                    val set = activeActivities.getOrPut(pkg) { mutableSetOf() }
                    if (set.isEmpty()) {
                        pkgSessionStart[pkg] = ev.timeStamp
                    }
                    set.add(cls)
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    val pkg = ev.packageName ?: continue
                    val cls = ev.className ?: "_default"
                    val set = activeActivities[pkg]
                    if (set != null && set.remove(cls)) {
                        if (set.isEmpty()) {
                            val s = pkgSessionStart.remove(pkg)
                            if (s != null) addClamped(pkg, s, ev.timeStamp)
                        }
                    } else if (ev.eventType == UsageEvents.Event.ACTIVITY_STOPPED) {
                        val s = pkgSessionStart.remove(pkg)
                        activeActivities.remove(pkg)
                        if (s != null) addClamped(pkg, s, ev.timeStamp)
                    }
                }
            }
        }

        if (!screenOff && screenCurrentlyInteractive) {
            pkgSessionStart.forEach { (pkg, s) ->
                addClamped(pkg, s, windowEndMs)
            }
        }

        val result = mutableMapOf<String, Int>()
        totalMs.forEach { (pkg, ms) ->
            val mins = (ms / 60_000L).toInt()
            if (mins > 0) result[pkg] = mins
        }
        return result
    }

    fun getLaunchableInstalledApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val launchIntent = android.content.Intent(android.content.Intent.ACTION_MAIN, null).apply {
            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(launchIntent, PackageManager.MATCH_ALL)
        val socialHints = setOf(
            "instagram", "tiktok", "musically", "twitter", "facebook", "reddit",
            "threads", "barcelona", "snapchat", "discord", "telegram", "twitch",
            "game", "mobilelegends", "pubg", "freefire", "roblox", "genshin"
        )
        return resolveInfos
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .map { appInfo ->
                val label = pm.getApplicationLabel(appInfo).toString()
                val pkgLower = appInfo.packageName.lowercase()
                val isGame = (appInfo.category == ApplicationInfo.CATEGORY_GAME) ||
                    (appInfo.category == ApplicationInfo.CATEGORY_SOCIAL)
                val isHint = socialHints.any { pkgLower.contains(it) || label.lowercase().contains(it) }
                InstalledAppInfo(
                    packageName = appInfo.packageName,
                    label = label,
                    isLikelySocialOrGame = isGame || isHint
                )
            }
            .sortedBy { it.label.lowercase() }
    }
}
