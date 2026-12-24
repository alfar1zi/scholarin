package com.lockin.app.domain

import com.lockin.app.data.local.BlockedAppRuleEntity
import com.lockin.app.data.local.StudyScheduleBlockEntity
import com.lockin.app.data.preferences.LockInSettings
import java.time.ZonedDateTime

enum class BlockDecisionReason {
    FOCUS_ACTIVE,
    SCHEDULE_ACTIVE,
    QUOTA_EXCEEDED,
    STUDY_BANK_EMPTY,
    STUDY_BANK_CAP_REACHED,
    MINDFUL_PAUSE,
    YOUTUBE_SHORTS,
    BROWSER_SOCIAL
}

data class BlockEvaluationResult(
    val shouldBlock: Boolean,
    val reason: BlockDecisionReason? = null,
    val activeScheduleTitle: String? = null,
    val shouldDrainStudyBank: Boolean = false,
    val targetLabelOverride: String? = null
)

object AppBlockerRuleEvaluator {
    /**
     * Permanently whitelisted study, communication, AI assistant, and Android system apps.
     * These apps are NEVER blocked even when Focus Shield or Strict Mode is active.
     */
    val LAUNCHER_PACKAGES = setOf(
        "com.google.android.apps.nexuslauncher",
        "com.sec.android.app.launcher",
        "com.miui.home",
        "com.mi.android.globallauncher",
        "com.android.launcher",
        "com.android.launcher3",
        "com.motorola.launcher3",
        "com.teslacoilsw.launcher",
        "com.sonymobile.home",
        "com.asus.launcher",
        "com.lge.launcher3",
        "com.oppo.launcher",
        "com.coloros.launcher",
        "com.bbk.launcher2",
        "com.oneplus.launcher",
        "com.huawei.android.launcher",
        "com.transsion.hilauncher",
        "com.nothing.launcher"
    )

    val PERMANENT_WHITELIST = setOf(
        // Required user-allowed study, messaging & AI apps
        "com.whatsapp",
        "com.whatsapp.w4b",
        "com.google.android.apps.bard",
        "com.google.android.googlequicksearchbox",
        "com.openai.chatgpt",
        "com.anthropic.claude",
        "ai.perplexity.app.android",
        "com.deepseek.chat",
        "com.ichi2.anki",
        "org.khanacademy.android",
        "org.coursera.android",
        "notion.id",
        "md.obsidian",
        "com.google.android.apps.docs",
        "com.google.android.apps.docs.editors.docs",
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.google.android.youtube",
        "com.google.android.apps.youtube.music",
        // Scholarin & critical OS / keyboard / dialer packages
        "com.lockin.app",
        "com.android.systemui",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.phone",
        "com.android.settings",
        "com.google.android.inputmethod.latin",
        "com.samsung.android.honeyboard",
        "com.touchtype.swiftkey"
    ) + LAUNCHER_PACKAGES

    val BROWSER_PACKAGES = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.brave.browser",
        "org.mozilla.firefox",
        "org.mozilla.firefox_beta",
        "com.sec.android.app.sbrowser",
        "com.microsoft.emmx",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.vivaldi.browser",
        "com.duckduckgo.mobile.android"
    )

    private val BLOCKED_SOCIAL_URL_MARKERS = listOf(
        "tiktok.com" to "TikTok (Browser)",
        "instagram.com" to "Instagram (Browser)",
        "threads.net" to "Threads (Browser)",
        "threads.com" to "Threads (Browser)",
        "x.com" to "X / Twitter (Browser)",
        "twitter.com" to "X / Twitter (Browser)",
        "facebook.com" to "Facebook (Browser)",
        "fb.com" to "Facebook (Browser)",
        "youtube.com/shorts" to "YouTube Shorts (Browser)",
        "youtu.be/shorts" to "YouTube Shorts (Browser)",
        "reddit.com" to "Reddit (Browser)"
    )

    /**
     * Detects whether a browser URL bar / page address points to a blocked social media domain
     * or YouTube Shorts, while ignoring ordinary web searches and academic sites (arXiv, GitHub, etc.).
     */
    fun detectBlockedSocialUrlLabel(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        val cleaned = rawUrl.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .removePrefix("m.")
            .removePrefix("mobile.")
        // Ignore search engine queries so searching "what is tiktok algorithm" on Google is allowed
        if (cleaned.startsWith("google.") || cleaned.startsWith("bing.") || cleaned.startsWith("duckduckgo.") ||
            cleaned.startsWith("scholar.google.") || cleaned.startsWith("arxiv.org") || cleaned.startsWith("github.com")
        ) {
            return null
        }
        val hostAndPath = cleaned.substringBefore("?").substringBefore("#")
        val host = hostAndPath.substringBefore("/")
        for ((marker, label) in BLOCKED_SOCIAL_URL_MARKERS) {
            if (marker.contains("/")) {
                if (hostAndPath.startsWith(marker) || hostAndPath.contains(".$marker")) return label
            } else {
                if (host == marker || host.endsWith(".$marker")) return label
            }
        }
        return null
    }

    /**
     * Known social media / short-video / mobile game packages blocked by default when Shield is ON,
     * even on upgraded installs where a specific package variant was not seeded yet.
     * Users can still override individual apps via rulesByPackage (isBlocked = false).
     */
    val DEFAULT_BLOCKED_SOCIAL_PACKAGES = mapOf(
        "com.instagram.android" to "Instagram",
        "com.instagram.lite" to "Instagram Lite",
        "com.zhiliaoapp.musically" to "TikTok",
        "com.ss.android.ugc.trill" to "TikTok",
        "com.zhiliaoapp.musically.go" to "TikTok Lite",
        "com.tiktok.lite.go" to "TikTok Lite",
        "com.ss.android.ugc.aweme" to "TikTok",
        "com.twitter.android" to "X / Twitter",
        "com.twitter.android.lite" to "X Lite",
        "com.facebook.katana" to "Facebook",
        "com.facebook.lite" to "Facebook Lite",
        "com.facebook.orca" to "Messenger",
        "com.instagram.barcelona" to "Threads",
        "com.reddit.frontpage" to "Reddit",
        "com.snapchat.android" to "Snapchat",
        "com.pinterest" to "Pinterest",
        "com.discord" to "Discord",
        "com.kwai.video" to "SnackVideo",
        "com.smile.gifmaker" to "Kwai",
        "tv.twitch.android.app" to "Twitch",
        "org.telegram.messenger" to "Telegram",
        "org.thunderdog.challegram" to "Telegram X",
        "org.telegram.plus" to "Telegram Plus",
        "com.mobile.legends" to "Mobile Legends",
        "com.tencent.ig" to "PUBG Mobile",
        "com.dts.freefireth" to "Free Fire",
        "com.roblox.client" to "Roblox",
        "com.miHoYo.GenshinImpact" to "Genshin Impact"
    )

    fun isSystemTransientPackage(packageName: String): Boolean =
        packageName == "com.android.systemui" ||
            packageName.contains("inputmethod", ignoreCase = true) ||
            packageName.contains("honeyboard", ignoreCase = true) ||
            packageName.contains("swiftkey", ignoreCase = true)

    /**
     * Returns the currently active study schedule block (if any), supporting blocks that cross midnight.
     */
    fun findActiveStudyBlock(
        schedules: List<StudyScheduleBlockEntity>,
        now: ZonedDateTime
    ): StudyScheduleBlockEntity? {
        val dayOfWeek = now.dayOfWeek.value // 1=Mon .. 7=Sun
        val prevDayOfWeek = if (dayOfWeek == 1) 7 else dayOfWeek - 1
        val minuteOfDay = now.hour * 60 + now.minute
        return schedules.firstOrNull { block ->
            if (!block.isEnabled || !block.autoBlockApps) return@firstOrNull false
            val endMin = block.startMinuteOfDay + block.durationMinutes
            val matchesToday = block.dayOfWeek == dayOfWeek && minuteOfDay in block.startMinuteOfDay until endMin
            val matchesPrevMidnightSpill = block.dayOfWeek == prevDayOfWeek && endMin > 1440 && minuteOfDay < (endMin - 1440)
            matchesToday || matchesPrevMidnightSpill
        }
    }

    fun evaluate(
        packageName: String,
        settings: LockInSettings,
        rulesByPackage: Map<String, BlockedAppRuleEntity>,
        schedules: List<StudyScheduleBlockEntity>,
        now: ZonedDateTime,
        todayUsageMinutesByPackage: Map<String, Int> = emptyMap()
    ): BlockEvaluationResult = evaluateTarget(
        packageName = packageName,
        settings = settings,
        rulesByPackage = rulesByPackage,
        schedules = schedules,
        now = now,
        todayUsageMinutesByPackage = todayUsageMinutesByPackage,
        isYoutubeShorts = false,
        browserSocialLabel = null,
        mindfulPausePassed = true,
        respectStudyBank = false
    )

    /**
     * Full v3.4.0 blocker decision engine supporting:
     * 1) Active scheduled study hours (hard block)
     * 2) Active locked focus session or manual shield (hard block)
     * 3) YouTube Shorts & Browser social-media URL bypass blocking
     * 4) Dopamine-Gated Study Bank outside study hours (Mindful Pause 8s -> active drain -> Micro-Gate at 0s -> daily cap)
     * 5) Optional per-app daily quota fallback
     */
    fun evaluateTarget(
        packageName: String,
        settings: LockInSettings,
        rulesByPackage: Map<String, BlockedAppRuleEntity>,
        schedules: List<StudyScheduleBlockEntity>,
        now: ZonedDateTime,
        todayUsageMinutesByPackage: Map<String, Int> = emptyMap(),
        isYoutubeShorts: Boolean = false,
        browserSocialLabel: String? = null,
        mindfulPausePassed: Boolean = false,
        respectStudyBank: Boolean = true
    ): BlockEvaluationResult {
        val isVirtualSocialTarget = (isYoutubeShorts && settings.blockYoutubeShorts) ||
            (!browserSocialLabel.isNullOrBlank() && settings.blockBrowserSocials)

        if (!isVirtualSocialTarget) {
            if (packageName.isBlank() || packageName in PERMANENT_WHITELIST) {
                return BlockEvaluationResult(shouldBlock = false)
            }
        }

        val rule: BlockedAppRuleEntity? = if (isVirtualSocialTarget) {
            null
        } else {
            val explicitRule = rulesByPackage[packageName]
            val resolved = explicitRule ?: DEFAULT_BLOCKED_SOCIAL_PACKAGES[packageName]?.let { label ->
                BlockedAppRuleEntity(
                    packageName = packageName,
                    appLabel = label,
                    category = "SOCIAL",
                    isBlocked = true,
                    dailyLimitMinutes = 15,
                    isWhitelistedLocked = false
                )
            } ?: return BlockEvaluationResult(shouldBlock = false)
            if (resolved.isWhitelistedLocked || !resolved.isBlocked) {
                return BlockEvaluationResult(shouldBlock = false)
            }
            resolved
        }

        val labelOverride = when {
            isYoutubeShorts -> "YouTube Shorts"
            !browserSocialLabel.isNullOrBlank() -> browserSocialLabel
            else -> null
        }

        // 1. Primary rule: hard block during active scheduled study hours
        if (settings.blockDuringSchedule) {
            val activeBlock = findActiveStudyBlock(schedules, now)
            if (activeBlock != null) {
                return BlockEvaluationResult(
                    shouldBlock = true,
                    reason = BlockDecisionReason.SCHEDULE_ACTIVE,
                    activeScheduleTitle = activeBlock.title,
                    targetLabelOverride = labelOverride
                )
            }
        }

        // 2. Hard block when user opted into locked focus session or manual shield
        val nowEpoch = now.toInstant().toEpochMilli()
        val focusTimerStillActive = settings.focusTimerRunning &&
            (settings.activeFocusEndsAtEpoch <= 0L || nowEpoch < settings.activeFocusEndsAtEpoch)

        if ((focusTimerStillActive && settings.activeFocusBlockApps) || settings.focusShieldManualOn) {
            return BlockEvaluationResult(
                shouldBlock = true,
                reason = BlockDecisionReason.FOCUS_ACTIVE,
                targetLabelOverride = labelOverride
            )
        }

        // 3. Outside scheduled hours: Dopamine-Gated Study Bank ("Dompet Menit Sosmed")
        if (respectStudyBank && settings.studyBankEnabled) {
            val todayIso = now.toLocalDate().toString()
            val bank = StudyBankEngine.snapshotForToday(settings, todayIso)
            if (bank.isDailyCapReached) {
                return BlockEvaluationResult(
                    shouldBlock = true,
                    reason = BlockDecisionReason.STUDY_BANK_CAP_REACHED,
                    targetLabelOverride = labelOverride
                )
            }
            if (bank.balanceSeconds <= 0) {
                return BlockEvaluationResult(
                    shouldBlock = true,
                    reason = BlockDecisionReason.STUDY_BANK_EMPTY,
                    targetLabelOverride = labelOverride
                )
            }
            if (bank.mindfulPauseSeconds > 0 && !mindfulPausePassed) {
                return BlockEvaluationResult(
                    shouldBlock = true,
                    reason = BlockDecisionReason.MINDFUL_PAUSE,
                    targetLabelOverride = labelOverride
                )
            }
            // User has Study Bank balance & passed the 8s Mindful Pause: allow temporarily while draining 1s/s
            return BlockEvaluationResult(
                shouldBlock = false,
                shouldDrainStudyBank = true,
                targetLabelOverride = labelOverride
            )
        }

        // 4. Even when Study Bank is OFF, explicitly block YouTube Shorts & Browser Socials when their guard toggle is ON!
        if (isVirtualSocialTarget) {
            return BlockEvaluationResult(
                shouldBlock = true,
                reason = if (isYoutubeShorts) BlockDecisionReason.YOUTUBE_SHORTS else BlockDecisionReason.BROWSER_SOCIAL,
                targetLabelOverride = labelOverride
            )
        }

        if (settings.enforceDailyQuota && rule != null) {
            val usedMinutes = todayUsageMinutesByPackage[packageName] ?: 0
            if (usedMinutes >= rule.dailyLimitMinutes) {
                return BlockEvaluationResult(
                    shouldBlock = true,
                    reason = BlockDecisionReason.QUOTA_EXCEEDED,
                    targetLabelOverride = labelOverride
                )
            }
        }

        return BlockEvaluationResult(shouldBlock = false)
    }
}
