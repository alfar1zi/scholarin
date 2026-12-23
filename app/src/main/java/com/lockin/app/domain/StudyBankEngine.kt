package com.lockin.app.domain

import com.lockin.app.data.preferences.LockInSettings
import java.time.LocalDate

data class StudyBankSnapshot(
    val dateKeyWib: String,
    val enabled: Boolean,
    val balanceSeconds: Int,
    val earnedTodaySeconds: Int,
    val spentTodaySeconds: Int,
    val dailyCapMinutes: Int,
    val minutesPerReward: Int,
    val quizRewardMinutes: Int,
    val mindfulPauseSeconds: Int
) {
    val dailyCapSeconds: Int get() = (dailyCapMinutes.coerceIn(5, 120)) * 60
    val remainingEarnableCapSeconds: Int get() = (dailyCapSeconds - earnedTodaySeconds).coerceAtLeast(0)
    val remainingSpendableCapSeconds: Int get() = (dailyCapSeconds - spentTodaySeconds).coerceAtLeast(0)
    val isDailyCapReached: Boolean get() = spentTodaySeconds >= dailyCapSeconds
    val balanceMinutesRounded: Int get() = (balanceSeconds + 30) / 60
    val formattedBalance: String get() {
        val m = balanceSeconds / 60
        val s = balanceSeconds % 60
        return if (m > 0) "${m}m ${s.toString().padStart(2, '0')}d" else "${s}d"
    }
}

data class StudyBankUpdate(
    val dateKeyWib: String,
    val balanceSeconds: Int,
    val earnedTodaySeconds: Int,
    val spentTodaySeconds: Int,
    val actualDeltaSeconds: Int
)

data class ExternalStudyAppMeta(
    val packageName: String,
    val label: String,
    val category: String, // "AI", "VIDEO", "BROWSER", "STUDY"
    val dailyCreditCapMinutes: Int
)

data class ExternalStudyAppUsage(
    val packageName: String,
    val label: String,
    val category: String,
    val rawMinutes: Int,
    val creditedMinutes: Int
)

data class ExternalStudySummary(
    val totalRawMinutes: Int,
    val totalCreditedMinutes: Int,
    val apps: List<ExternalStudyAppUsage>,
    val summaryText: String
)

/**
 * Pure domain engine for the Dopamine-Gated Study Bank ("Dompet Menit Sosmed")
 * and External Study App Tracker (Gemini, ChatGPT, Claude, YouTube, Chrome, Anki, Notion).
 */
object StudyBankEngine {

    const val MAX_EMERGENCY_UNLOCKS_PER_DAY = 1

    val EXTERNAL_STUDY_APPS: Map<String, ExternalStudyAppMeta> = mapOf(
        "com.google.android.apps.bard" to ExternalStudyAppMeta("com.google.android.apps.bard", "Gemini", "AI", 180),
        "com.openai.chatgpt" to ExternalStudyAppMeta("com.openai.chatgpt", "ChatGPT", "AI", 180),
        "com.anthropic.claude" to ExternalStudyAppMeta("com.anthropic.claude", "Claude", "AI", 180),
        "ai.perplexity.app.android" to ExternalStudyAppMeta("ai.perplexity.app.android", "Perplexity", "AI", 150),
        "com.deepseek.chat" to ExternalStudyAppMeta("com.deepseek.chat", "DeepSeek", "AI", 150),
        "com.google.android.youtube" to ExternalStudyAppMeta("com.google.android.youtube", "YouTube", "VIDEO", 90),
        "com.android.chrome" to ExternalStudyAppMeta("com.android.chrome", "Chrome", "BROWSER", 90),
        "com.chrome.beta" to ExternalStudyAppMeta("com.chrome.beta", "Chrome Beta", "BROWSER", 90),
        "com.chrome.dev" to ExternalStudyAppMeta("com.chrome.dev", "Chrome Dev", "BROWSER", 90),
        "com.ichi2.anki" to ExternalStudyAppMeta("com.ichi2.anki", "AnkiDroid", "STUDY", 180),
        "org.khanacademy.android" to ExternalStudyAppMeta("org.khanacademy.android", "Khan Academy", "STUDY", 180),
        "org.coursera.android" to ExternalStudyAppMeta("org.coursera.android", "Coursera", "STUDY", 180),
        "notion.id" to ExternalStudyAppMeta("notion.id", "Notion", "STUDY", 120),
        "md.obsidian" to ExternalStudyAppMeta("md.obsidian", "Obsidian", "STUDY", 120),
        "com.google.android.apps.docs" to ExternalStudyAppMeta("com.google.android.apps.docs", "Google Drive", "STUDY", 120),
        "com.google.android.apps.docs.editors.docs" to ExternalStudyAppMeta("com.google.android.apps.docs.editors.docs", "Google Docs", "STUDY", 120)
    )

    fun todayWibKey(): String = LocalDate.now(WibTimeConverter.WIB_ZONE).toString()

    fun snapshotForToday(settings: LockInSettings, todayWibIso: String = todayWibKey()): StudyBankSnapshot {
        val sameDay = settings.studyBankDateKey == todayWibIso
        val capMin = settings.studyBankDailyCapMinutes.coerceIn(5, 120)
        val capSec = capMin * 60
        val earned = if (sameDay) settings.studyBankEarnedTodaySeconds.coerceIn(0, capSec) else 0
        val spent = if (sameDay) settings.studyBankSpentTodaySeconds.coerceAtLeast(0) else 0
        val rawBalance = if (sameDay) settings.studyBankBalanceSeconds.coerceAtLeast(0) else 0
        val effectiveBalance = rawBalance.coerceAtMost((capSec - spent).coerceAtLeast(0))
        return StudyBankSnapshot(
            dateKeyWib = todayWibIso,
            enabled = settings.studyBankEnabled,
            balanceSeconds = effectiveBalance,
            earnedTodaySeconds = earned,
            spentTodaySeconds = spent,
            dailyCapMinutes = capMin,
            minutesPerReward = settings.studyBankMinutesPerReward.coerceIn(2, 15),
            quizRewardMinutes = settings.studyBankQuizRewardMinutes.coerceIn(1, 5),
            mindfulPauseSeconds = settings.mindfulPauseSeconds.coerceIn(0, 20)
        )
    }

    /**
     * Awards social-media seconds earned from focused study seconds (e.g. 5 min study -> +1 min bank),
     * strictly bounded by the daily cap.
     */
    fun earnFromStudySeconds(
        settings: LockInSettings,
        studySeconds: Int,
        todayWibIso: String = todayWibKey()
    ): StudyBankUpdate {
        val snap = snapshotForToday(settings, todayWibIso)
        if (studySeconds <= 0) {
            return StudyBankUpdate(todayWibIso, snap.balanceSeconds, snap.earnedTodaySeconds, snap.spentTodaySeconds, 0)
        }
        val rawReward = studySeconds / snap.minutesPerReward
        return earnDirectSeconds(settings, rawReward, todayWibIso)
    }

    /**
     * Awards social-media seconds earned from completing 1 Pocket / Pattern Quick Quiz (default +2 min).
     */
    fun earnFromQuickQuiz(
        settings: LockInSettings,
        todayWibIso: String = todayWibKey()
    ): StudyBankUpdate {
        val snap = snapshotForToday(settings, todayWibIso)
        return earnDirectSeconds(settings, snap.quizRewardMinutes * 60, todayWibIso)
    }

    /**
     * Adds explicit reward seconds, clamped so today's total earned never exceeds the daily cap.
     */
    fun earnDirectSeconds(
        settings: LockInSettings,
        rewardSeconds: Int,
        todayWibIso: String = todayWibKey()
    ): StudyBankUpdate {
        val snap = snapshotForToday(settings, todayWibIso)
        val granted = rewardSeconds.coerceAtLeast(0).coerceAtMost(snap.remainingEarnableCapSeconds)
        val nextEarned = (snap.earnedTodaySeconds + granted).coerceAtMost(snap.dailyCapSeconds)
        val nextBalance = (snap.balanceSeconds + granted).coerceAtMost(snap.remainingSpendableCapSeconds)
        return StudyBankUpdate(
            dateKeyWib = todayWibIso,
            balanceSeconds = nextBalance,
            earnedTodaySeconds = nextEarned,
            spentTodaySeconds = snap.spentTodaySeconds,
            actualDeltaSeconds = granted
        )
    }

    /**
     * Deducts actively spent social-media seconds while inside a gated social app, Shorts, or browser social site.
     */
    fun spendSeconds(
        settings: LockInSettings,
        elapsedSeconds: Int,
        todayWibIso: String = todayWibKey()
    ): StudyBankUpdate {
        val snap = snapshotForToday(settings, todayWibIso)
        val spend = elapsedSeconds.coerceAtLeast(0).coerceAtMost(snap.balanceSeconds)
        val nextBalance = (snap.balanceSeconds - spend).coerceAtLeast(0)
        val nextSpent = snap.spentTodaySeconds + spend
        return StudyBankUpdate(
            dateKeyWib = todayWibIso,
            balanceSeconds = nextBalance,
            earnedTodaySeconds = snap.earnedTodaySeconds,
            spentTodaySeconds = nextSpent,
            actualDeltaSeconds = -spend
        )
    }

    fun emergencyUnlocksRemainingToday(
        settings: LockInSettings,
        todayWibIso: String = todayWibKey()
    ): Int {
        val used = if (settings.emergencyUnlockDateKey == todayWibIso) settings.emergencyUnlockCountToday else 0
        return (MAX_EMERGENCY_UNLOCKS_PER_DAY - used).coerceAtLeast(0)
    }

    /**
     * Aggregates foreground usage of approved external AI / study apps (Gemini, ChatGPT, Claude,
     * YouTube lectures, Chrome research, Anki, Notion, Khan Academy, Coursera).
     * Applies per-app sanity caps so an accidentally open browser/video tab cannot farm infinite credit.
     */
    fun computeExternalStudySummary(usageMinutesByPackage: Map<String, Int>): ExternalStudySummary {
        val usages = EXTERNAL_STUDY_APPS.values.mapNotNull { meta ->
            val raw = usageMinutesByPackage[meta.packageName] ?: 0
            if (raw <= 0) null
            else ExternalStudyAppUsage(
                packageName = meta.packageName,
                label = meta.label,
                category = meta.category,
                rawMinutes = raw,
                creditedMinutes = raw.coerceAtMost(meta.dailyCreditCapMinutes)
            )
        }.sortedByDescending { it.creditedMinutes }

        val totalRaw = usages.sumOf { it.rawMinutes }
        val totalCredited = usages.sumOf { it.creditedMinutes }.coerceAtMost(240)
        val summary = if (usages.isEmpty()) {
            ""
        } else {
            usages.take(4).joinToString(" · ") { "${it.label} ${it.creditedMinutes}m" }
        }
        return ExternalStudySummary(
            totalRawMinutes = totalRaw,
            totalCreditedMinutes = totalCredited,
            apps = usages,
            summaryText = summary
        )
    }
}
