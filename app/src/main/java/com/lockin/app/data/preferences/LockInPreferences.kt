package com.lockin.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

val Context.lockInDataStore: DataStore<Preferences> by preferencesDataStore(name = "lockin_prefs")

@Serializable
data class LockInSettings(
    val focusShieldManualOn: Boolean = false,
    val focusTimerRunning: Boolean = false,
    val activeFocusTitle: String = "",
    val activeFocusCategory: String = "MATH",
    val activeFocusLinkedId: String = "",
    val activeFocusMode: String = "DEEP_WORK",
    val activeFocusEndsAtEpoch: Long = 0L,
    val activeFocusBlockApps: Boolean = false,
    val activeTimerStartedAtEpoch: Long = 0L,
    val activeTimerTotalSeconds: Int = 0,
    val strictModeEnabled: Boolean = true,
    val blockDuringSchedule: Boolean = true,
    val enforceDailyQuota: Boolean = false,
    val studyBankEnabled: Boolean = true,
    val studyBankBalanceSeconds: Int = 0,
    val studyBankEarnedTodaySeconds: Int = 0,
    val studyBankSpentTodaySeconds: Int = 0,
    val studyBankDateKey: String = "",
    val studyBankDailyCapMinutes: Int = 25,
    val studyBankMinutesPerReward: Int = 5,
    val studyBankQuizRewardMinutes: Int = 2,
    val mindfulPauseSeconds: Int = 8,
    val blockYoutubeShorts: Boolean = true,
    val blockBrowserSocials: Boolean = true,
    val emergencyUnlockDateKey: String = "",
    val emergencyUnlockCountToday: Int = 0,
    val externalStudyDateKey: String = "",
    val externalStudyCreditedMinutes: Int = 0,
    val externalStudyTotalMinutes: Int = 0,
    val externalStudySummaryText: String = "",
    val lastUpdateCheckEpoch: Long = 0L,
    val mextTrackEnabled: Boolean = false,
    val weeklyGoalHours: Int = 20,
    val githubUsername: String = "",
    val githubToken: String = "",
    val githubTechRepoCount: Int = 0,
    val githubTotalStars: Int = 0,
    val githubSummary: String = "",
    val githubLastSyncEpoch: Long = 0L,
    val scholarshipFeedUrl: String = "",
    val lastFeedSyncEpoch: Long = 0L,
    val lastFeedStatus: String = "",
    val googleEmail: String = "",
    val googleDisplayName: String = "",
    val googleAuthProvider: String = "",
    val lastBackupEpoch: Long = 0L,
    val lastBackupNote: String = "",
    val darkModeEnabled: Boolean = false,
    val diagnosticCompleted: Boolean = false,
    val lastPlannedDateWib: String = "",
    val initialSeedDone: Boolean = false,
    val lastNotifiedUpdateTag: String = "",
    val lastUpdateEtag: String = "",
    val pendingUpdateTag: String = "",
    val pendingUpdateApkPath: String = "",
    val geminiApiKey: String = "",
    val mathSymbolMode: Boolean = true,
    val blockNotesJson: String = "{}",
    val pronunciationDnaJson: String = "{}",
    val completedScheduleDateWib: String = "",
    val completedScheduleIdsCsv: String = ""
)

class LockInPreferences(private val context: Context) {
    private object Keys {
        val FOCUS_SHIELD_MANUAL = booleanPreferencesKey("focus_shield_manual")
        val FOCUS_TIMER_RUNNING = booleanPreferencesKey("focus_timer_running")
        val ACTIVE_TITLE = stringPreferencesKey("active_title")
        val ACTIVE_CATEGORY = stringPreferencesKey("active_category")
        val ACTIVE_LINKED_ID = stringPreferencesKey("active_linked_id")
        val ACTIVE_MODE = stringPreferencesKey("active_mode")
        val ACTIVE_ENDS_AT = longPreferencesKey("active_ends_at")
        val ACTIVE_BLOCK_APPS = booleanPreferencesKey("active_block_apps")
        val ACTIVE_STARTED_AT = longPreferencesKey("active_started_at")
        val ACTIVE_TOTAL_SECONDS = intPreferencesKey("active_total_seconds")
        val STRICT_MODE = booleanPreferencesKey("strict_mode")
        val BLOCK_SCHEDULE = booleanPreferencesKey("block_schedule")
        val ENFORCE_QUOTA = booleanPreferencesKey("enforce_quota")
        val STUDY_BANK_ENABLED = booleanPreferencesKey("study_bank_enabled")
        val STUDY_BANK_BALANCE_SEC = intPreferencesKey("study_bank_balance_sec")
        val STUDY_BANK_EARNED_SEC = intPreferencesKey("study_bank_earned_sec")
        val STUDY_BANK_SPENT_SEC = intPreferencesKey("study_bank_spent_sec")
        val STUDY_BANK_DATE_KEY = stringPreferencesKey("study_bank_date_key")
        val STUDY_BANK_DAILY_CAP_MIN = intPreferencesKey("study_bank_daily_cap_min")
        val STUDY_BANK_MIN_PER_REWARD = intPreferencesKey("study_bank_min_per_reward")
        val STUDY_BANK_QUIZ_REWARD_MIN = intPreferencesKey("study_bank_quiz_reward_min")
        val MINDFUL_PAUSE_SEC = intPreferencesKey("mindful_pause_sec")
        val BLOCK_YOUTUBE_SHORTS = booleanPreferencesKey("block_youtube_shorts")
        val BLOCK_BROWSER_SOCIALS = booleanPreferencesKey("block_browser_socials")
        val EMERGENCY_UNLOCK_DATE = stringPreferencesKey("emergency_unlock_date")
        val EMERGENCY_UNLOCK_COUNT = intPreferencesKey("emergency_unlock_count")
        val EXTERNAL_STUDY_DATE = stringPreferencesKey("external_study_date")
        val EXTERNAL_STUDY_CREDITED_MIN = intPreferencesKey("external_study_credited_min")
        val EXTERNAL_STUDY_TOTAL_MIN = intPreferencesKey("external_study_total_min")
        val EXTERNAL_STUDY_SUMMARY = stringPreferencesKey("external_study_summary")
        val LAST_UPDATE_CHECK_EPOCH = longPreferencesKey("last_update_check_epoch")
        val MEXT_ENABLED = booleanPreferencesKey("mext_enabled")
        val WEEKLY_GOAL_HOURS = intPreferencesKey("weekly_goal_hours")
        val GH_USER = stringPreferencesKey("gh_username")
        val GH_TOKEN = stringPreferencesKey("gh_token")
        val GH_TECH_REPOS = intPreferencesKey("gh_tech_repos")
        val GH_STARS = intPreferencesKey("gh_stars")
        val GH_SUMMARY = stringPreferencesKey("gh_summary")
        val GH_LAST_SYNC = longPreferencesKey("gh_last_sync")
        val FEED_URL = stringPreferencesKey("feed_url")
        val FEED_LAST_SYNC = longPreferencesKey("feed_last_sync")
        val FEED_STATUS = stringPreferencesKey("feed_status")
        val GOOGLE_EMAIL = stringPreferencesKey("google_email")
        val GOOGLE_DISPLAY_NAME = stringPreferencesKey("google_display_name")
        val GOOGLE_AUTH_PROVIDER = stringPreferencesKey("google_auth_provider")
        val LAST_BACKUP_EPOCH = longPreferencesKey("last_backup_epoch")
        val LAST_BACKUP_NOTE = stringPreferencesKey("last_backup_note")
        val DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
        val DIAGNOSTIC_COMPLETED = booleanPreferencesKey("diagnostic_completed")
        val LAST_PLANNED_DATE_WIB = stringPreferencesKey("last_planned_date_wib")
        val INITIAL_SEED_DONE = booleanPreferencesKey("initial_seed_done")
        val LAST_NOTIFIED_UPDATE_TAG = stringPreferencesKey("last_notified_update_tag")
        val LAST_UPDATE_ETAG = stringPreferencesKey("last_update_etag")
        val PENDING_UPDATE_TAG = stringPreferencesKey("pending_update_tag")
        val PENDING_UPDATE_APK_PATH = stringPreferencesKey("pending_update_apk_path")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val MATH_SYMBOL_MODE = booleanPreferencesKey("math_symbol_mode")
        val BLOCK_NOTES_JSON = stringPreferencesKey("block_notes_json")
        val PRONUNCIATION_DNA_JSON = stringPreferencesKey("pronunciation_dna_json")
        val COMPLETED_SCHEDULE_DATE_WIB = stringPreferencesKey("completed_schedule_date_wib")
        val COMPLETED_SCHEDULE_IDS_CSV = stringPreferencesKey("completed_schedule_ids_csv")
    }

    val settingsFlow: Flow<LockInSettings> = context.lockInDataStore.data.map { prefs ->
        LockInSettings(
            focusShieldManualOn = prefs[Keys.FOCUS_SHIELD_MANUAL] ?: false,
            focusTimerRunning = prefs[Keys.FOCUS_TIMER_RUNNING] ?: false,
            activeFocusTitle = prefs[Keys.ACTIVE_TITLE] ?: "",
            activeFocusCategory = prefs[Keys.ACTIVE_CATEGORY] ?: "MATH",
            activeFocusLinkedId = prefs[Keys.ACTIVE_LINKED_ID] ?: "",
            activeFocusMode = prefs[Keys.ACTIVE_MODE] ?: "DEEP_WORK",
            activeFocusEndsAtEpoch = prefs[Keys.ACTIVE_ENDS_AT] ?: 0L,
            activeFocusBlockApps = prefs[Keys.ACTIVE_BLOCK_APPS] ?: false,
            activeTimerStartedAtEpoch = prefs[Keys.ACTIVE_STARTED_AT] ?: 0L,
            activeTimerTotalSeconds = prefs[Keys.ACTIVE_TOTAL_SECONDS] ?: 0,
            strictModeEnabled = prefs[Keys.STRICT_MODE] ?: true,
            blockDuringSchedule = prefs[Keys.BLOCK_SCHEDULE] ?: true,
            enforceDailyQuota = prefs[Keys.ENFORCE_QUOTA] ?: false,
            studyBankEnabled = prefs[Keys.STUDY_BANK_ENABLED] ?: true,
            studyBankBalanceSeconds = prefs[Keys.STUDY_BANK_BALANCE_SEC] ?: 0,
            studyBankEarnedTodaySeconds = prefs[Keys.STUDY_BANK_EARNED_SEC] ?: 0,
            studyBankSpentTodaySeconds = prefs[Keys.STUDY_BANK_SPENT_SEC] ?: 0,
            studyBankDateKey = prefs[Keys.STUDY_BANK_DATE_KEY] ?: "",
            studyBankDailyCapMinutes = prefs[Keys.STUDY_BANK_DAILY_CAP_MIN] ?: 25,
            studyBankMinutesPerReward = prefs[Keys.STUDY_BANK_MIN_PER_REWARD] ?: 5,
            studyBankQuizRewardMinutes = prefs[Keys.STUDY_BANK_QUIZ_REWARD_MIN] ?: 2,
            mindfulPauseSeconds = prefs[Keys.MINDFUL_PAUSE_SEC] ?: 8,
            blockYoutubeShorts = prefs[Keys.BLOCK_YOUTUBE_SHORTS] ?: true,
            blockBrowserSocials = prefs[Keys.BLOCK_BROWSER_SOCIALS] ?: true,
            emergencyUnlockDateKey = prefs[Keys.EMERGENCY_UNLOCK_DATE] ?: "",
            emergencyUnlockCountToday = prefs[Keys.EMERGENCY_UNLOCK_COUNT] ?: 0,
            externalStudyDateKey = prefs[Keys.EXTERNAL_STUDY_DATE] ?: "",
            externalStudyCreditedMinutes = prefs[Keys.EXTERNAL_STUDY_CREDITED_MIN] ?: 0,
            externalStudyTotalMinutes = prefs[Keys.EXTERNAL_STUDY_TOTAL_MIN] ?: 0,
            externalStudySummaryText = prefs[Keys.EXTERNAL_STUDY_SUMMARY] ?: "",
            lastUpdateCheckEpoch = prefs[Keys.LAST_UPDATE_CHECK_EPOCH] ?: 0L,
            mextTrackEnabled = prefs[Keys.MEXT_ENABLED] ?: false,
            weeklyGoalHours = prefs[Keys.WEEKLY_GOAL_HOURS] ?: 20,
            githubUsername = prefs[Keys.GH_USER] ?: "",
            githubToken = prefs[Keys.GH_TOKEN] ?: "",
            githubTechRepoCount = prefs[Keys.GH_TECH_REPOS] ?: 0,
            githubTotalStars = prefs[Keys.GH_STARS] ?: 0,
            githubSummary = prefs[Keys.GH_SUMMARY] ?: "",
            githubLastSyncEpoch = prefs[Keys.GH_LAST_SYNC] ?: 0L,
            scholarshipFeedUrl = prefs[Keys.FEED_URL] ?: "",
            lastFeedSyncEpoch = prefs[Keys.FEED_LAST_SYNC] ?: 0L,
            lastFeedStatus = prefs[Keys.FEED_STATUS] ?: "",
            googleEmail = prefs[Keys.GOOGLE_EMAIL] ?: "",
            googleDisplayName = prefs[Keys.GOOGLE_DISPLAY_NAME] ?: "",
            googleAuthProvider = prefs[Keys.GOOGLE_AUTH_PROVIDER] ?: "",
            lastBackupEpoch = prefs[Keys.LAST_BACKUP_EPOCH] ?: 0L,
            lastBackupNote = prefs[Keys.LAST_BACKUP_NOTE] ?: "",
            darkModeEnabled = prefs[Keys.DARK_MODE] ?: false,
            diagnosticCompleted = prefs[Keys.DIAGNOSTIC_COMPLETED] ?: false,
            lastPlannedDateWib = prefs[Keys.LAST_PLANNED_DATE_WIB] ?: "",
            initialSeedDone = prefs[Keys.INITIAL_SEED_DONE] ?: false,
            lastNotifiedUpdateTag = prefs[Keys.LAST_NOTIFIED_UPDATE_TAG] ?: "",
            lastUpdateEtag = prefs[Keys.LAST_UPDATE_ETAG] ?: "",
            pendingUpdateTag = prefs[Keys.PENDING_UPDATE_TAG] ?: "",
            pendingUpdateApkPath = prefs[Keys.PENDING_UPDATE_APK_PATH] ?: "",
            geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: "",
            mathSymbolMode = prefs[Keys.MATH_SYMBOL_MODE] ?: true,
            blockNotesJson = prefs[Keys.BLOCK_NOTES_JSON] ?: "{}",
            pronunciationDnaJson = prefs[Keys.PRONUNCIATION_DNA_JSON] ?: "{}",
            completedScheduleDateWib = prefs[Keys.COMPLETED_SCHEDULE_DATE_WIB] ?: "",
            completedScheduleIdsCsv = prefs[Keys.COMPLETED_SCHEDULE_IDS_CSV] ?: ""
        )
    }

    suspend fun getCurrentSettings(): LockInSettings = settingsFlow.first()

    suspend fun setManualShield(enabled: Boolean) {
        context.lockInDataStore.edit { it[Keys.FOCUS_SHIELD_MANUAL] = enabled }
    }

    suspend fun setActiveTimerState(
        running: Boolean,
        title: String = "",
        category: String = "MATH",
        linkedId: String = "",
        mode: String = "DEEP_WORK",
        endsAtEpoch: Long = 0L,
        blockApps: Boolean = false,
        startedAtEpoch: Long = 0L,
        totalSeconds: Int = 0
    ) {
        context.lockInDataStore.edit {
            it[Keys.FOCUS_TIMER_RUNNING] = running
            it[Keys.ACTIVE_TITLE] = title
            it[Keys.ACTIVE_CATEGORY] = category
            it[Keys.ACTIVE_LINKED_ID] = linkedId
            it[Keys.ACTIVE_MODE] = mode
            it[Keys.ACTIVE_ENDS_AT] = endsAtEpoch
            it[Keys.ACTIVE_BLOCK_APPS] = running && blockApps
            it[Keys.ACTIVE_STARTED_AT] = if (running) startedAtEpoch else 0L
            it[Keys.ACTIVE_TOTAL_SECONDS] = if (running) totalSeconds else 0
        }
    }

    suspend fun setStudyBankConfig(
        enabled: Boolean? = null,
        dailyCapMinutes: Int? = null,
        minutesPerReward: Int? = null,
        quizRewardMinutes: Int? = null,
        mindfulPauseSeconds: Int? = null,
        blockYoutubeShorts: Boolean? = null,
        blockBrowserSocials: Boolean? = null
    ) {
        context.lockInDataStore.edit {
            if (enabled != null) it[Keys.STUDY_BANK_ENABLED] = enabled
            if (dailyCapMinutes != null) it[Keys.STUDY_BANK_DAILY_CAP_MIN] = dailyCapMinutes.coerceIn(5, 120)
            if (minutesPerReward != null) it[Keys.STUDY_BANK_MIN_PER_REWARD] = minutesPerReward.coerceIn(2, 15)
            if (quizRewardMinutes != null) it[Keys.STUDY_BANK_QUIZ_REWARD_MIN] = quizRewardMinutes.coerceIn(1, 5)
            if (mindfulPauseSeconds != null) it[Keys.MINDFUL_PAUSE_SEC] = mindfulPauseSeconds.coerceIn(0, 20)
            if (blockYoutubeShorts != null) it[Keys.BLOCK_YOUTUBE_SHORTS] = blockYoutubeShorts
            if (blockBrowserSocials != null) it[Keys.BLOCK_BROWSER_SOCIALS] = blockBrowserSocials
        }
    }

    suspend fun creditStudyBankFromStudySeconds(
        studySeconds: Int,
        todayWibIso: String = com.lockin.app.domain.StudyBankEngine.todayWibKey()
    ): Int {
        var granted = 0
        context.lockInDataStore.edit { prefs ->
            val current = settingsFromPrefs(prefs)
            val updated = com.lockin.app.domain.StudyBankEngine.earnFromStudySeconds(current, studySeconds, todayWibIso)
            prefs[Keys.STUDY_BANK_DATE_KEY] = updated.dateKeyWib
            prefs[Keys.STUDY_BANK_BALANCE_SEC] = updated.balanceSeconds
            prefs[Keys.STUDY_BANK_EARNED_SEC] = updated.earnedTodaySeconds
            prefs[Keys.STUDY_BANK_SPENT_SEC] = updated.spentTodaySeconds
            granted = updated.actualDeltaSeconds
        }
        return granted
    }

    suspend fun creditStudyBankFromQuickQuiz(
        todayWibIso: String = com.lockin.app.domain.StudyBankEngine.todayWibKey()
    ): Int {
        var granted = 0
        context.lockInDataStore.edit { prefs ->
            val current = settingsFromPrefs(prefs)
            val updated = com.lockin.app.domain.StudyBankEngine.earnFromQuickQuiz(current, todayWibIso)
            prefs[Keys.STUDY_BANK_DATE_KEY] = updated.dateKeyWib
            prefs[Keys.STUDY_BANK_BALANCE_SEC] = updated.balanceSeconds
            prefs[Keys.STUDY_BANK_EARNED_SEC] = updated.earnedTodaySeconds
            prefs[Keys.STUDY_BANK_SPENT_SEC] = updated.spentTodaySeconds
            granted = updated.actualDeltaSeconds
        }
        return granted
    }

    suspend fun spendStudyBankSeconds(
        elapsedSeconds: Int,
        todayWibIso: String = com.lockin.app.domain.StudyBankEngine.todayWibKey()
    ): Int {
        var remaining = 0
        context.lockInDataStore.edit { prefs ->
            val current = settingsFromPrefs(prefs)
            val updated = com.lockin.app.domain.StudyBankEngine.spendSeconds(current, elapsedSeconds, todayWibIso)
            prefs[Keys.STUDY_BANK_DATE_KEY] = updated.dateKeyWib
            prefs[Keys.STUDY_BANK_BALANCE_SEC] = updated.balanceSeconds
            prefs[Keys.STUDY_BANK_EARNED_SEC] = updated.earnedTodaySeconds
            prefs[Keys.STUDY_BANK_SPENT_SEC] = updated.spentTodaySeconds
            remaining = updated.balanceSeconds
        }
        return remaining
    }

    suspend fun recordEmergencyUnlock(
        todayWibIso: String = com.lockin.app.domain.StudyBankEngine.todayWibKey()
    ) {
        context.lockInDataStore.edit { prefs ->
            val prevDate = prefs[Keys.EMERGENCY_UNLOCK_DATE] ?: ""
            val prevCount = if (prevDate == todayWibIso) (prefs[Keys.EMERGENCY_UNLOCK_COUNT] ?: 0) else 0
            prefs[Keys.EMERGENCY_UNLOCK_DATE] = todayWibIso
            prefs[Keys.EMERGENCY_UNLOCK_COUNT] = prevCount + 1
        }
    }

    /**
     * Syncs verified external study minutes (Gemini/ChatGPT/Claude/YouTube/Chrome/Anki) for today
     * and credits any newly observed study minutes into the Study Bank automatically.
     * Returns Pair(newlyCreditedStudyMinutes, grantedBankSeconds).
     */
    suspend fun syncExternalStudyUsage(
        totalCreditedMinutes: Int,
        summaryText: String,
        todayWibIso: String = com.lockin.app.domain.StudyBankEngine.todayWibKey()
    ): Pair<Int, Int> {
        var deltaStudyMins = 0
        var grantedBankSec = 0
        context.lockInDataStore.edit { prefs ->
            val prevDate = prefs[Keys.EXTERNAL_STUDY_DATE] ?: ""
            val prevCredited = if (prevDate == todayWibIso) (prefs[Keys.EXTERNAL_STUDY_CREDITED_MIN] ?: 0) else 0
            val clampedTotal = totalCreditedMinutes.coerceAtLeast(prevCredited)
            deltaStudyMins = (clampedTotal - prevCredited).coerceAtLeast(0)
            prefs[Keys.EXTERNAL_STUDY_DATE] = todayWibIso
            prefs[Keys.EXTERNAL_STUDY_TOTAL_MIN] = clampedTotal
            prefs[Keys.EXTERNAL_STUDY_CREDITED_MIN] = clampedTotal
            prefs[Keys.EXTERNAL_STUDY_SUMMARY] = summaryText
            if (deltaStudyMins > 0) {
                val current = settingsFromPrefs(prefs)
                val updated = com.lockin.app.domain.StudyBankEngine.earnFromStudySeconds(
                    settings = current,
                    studySeconds = deltaStudyMins * 60,
                    todayWibIso = todayWibIso
                )
                prefs[Keys.STUDY_BANK_DATE_KEY] = updated.dateKeyWib
                prefs[Keys.STUDY_BANK_BALANCE_SEC] = updated.balanceSeconds
                prefs[Keys.STUDY_BANK_EARNED_SEC] = updated.earnedTodaySeconds
                prefs[Keys.STUDY_BANK_SPENT_SEC] = updated.spentTodaySeconds
                grantedBankSec = updated.actualDeltaSeconds
            }
        }
        return deltaStudyMins to grantedBankSec
    }

    suspend fun setLastUpdateCheckEpoch(epoch: Long) {
        context.lockInDataStore.edit { it[Keys.LAST_UPDATE_CHECK_EPOCH] = epoch }
    }

    private fun settingsFromPrefs(prefs: Preferences): LockInSettings = LockInSettings(
        studyBankEnabled = prefs[Keys.STUDY_BANK_ENABLED] ?: true,
        studyBankBalanceSeconds = prefs[Keys.STUDY_BANK_BALANCE_SEC] ?: 0,
        studyBankEarnedTodaySeconds = prefs[Keys.STUDY_BANK_EARNED_SEC] ?: 0,
        studyBankSpentTodaySeconds = prefs[Keys.STUDY_BANK_SPENT_SEC] ?: 0,
        studyBankDateKey = prefs[Keys.STUDY_BANK_DATE_KEY] ?: "",
        studyBankDailyCapMinutes = prefs[Keys.STUDY_BANK_DAILY_CAP_MIN] ?: 25,
        studyBankMinutesPerReward = prefs[Keys.STUDY_BANK_MIN_PER_REWARD] ?: 5,
        studyBankQuizRewardMinutes = prefs[Keys.STUDY_BANK_QUIZ_REWARD_MIN] ?: 2,
        mindfulPauseSeconds = prefs[Keys.MINDFUL_PAUSE_SEC] ?: 8,
        blockYoutubeShorts = prefs[Keys.BLOCK_YOUTUBE_SHORTS] ?: true,
        blockBrowserSocials = prefs[Keys.BLOCK_BROWSER_SOCIALS] ?: true,
        emergencyUnlockDateKey = prefs[Keys.EMERGENCY_UNLOCK_DATE] ?: "",
        emergencyUnlockCountToday = prefs[Keys.EMERGENCY_UNLOCK_COUNT] ?: 0
    )

    suspend fun setStrictMode(enabled: Boolean) {
        context.lockInDataStore.edit { it[Keys.STRICT_MODE] = enabled }
    }

    suspend fun setBlockDuringSchedule(enabled: Boolean) {
        context.lockInDataStore.edit { it[Keys.BLOCK_SCHEDULE] = enabled }
    }

    suspend fun setEnforceDailyQuota(enabled: Boolean) {
        context.lockInDataStore.edit { it[Keys.ENFORCE_QUOTA] = enabled }
    }

    suspend fun setMextEnabled(enabled: Boolean) {
        context.lockInDataStore.edit { it[Keys.MEXT_ENABLED] = enabled }
    }

    suspend fun setDarkModeEnabled(enabled: Boolean) {
        context.lockInDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setDiagnosticCompleted(done: Boolean) {
        context.lockInDataStore.edit { it[Keys.DIAGNOSTIC_COMPLETED] = done }
    }

    suspend fun setLastPlannedDateWib(dateIso: String) {
        context.lockInDataStore.edit { it[Keys.LAST_PLANNED_DATE_WIB] = dateIso.trim() }
    }

    suspend fun setInitialSeedDone(done: Boolean) {
        context.lockInDataStore.edit { it[Keys.INITIAL_SEED_DONE] = done }
    }

    suspend fun setLastNotifiedUpdateTag(tag: String) {
        context.lockInDataStore.edit { it[Keys.LAST_NOTIFIED_UPDATE_TAG] = tag.trim() }
    }

    suspend fun setLastUpdateEtag(etag: String) {
        context.lockInDataStore.edit { it[Keys.LAST_UPDATE_ETAG] = etag.trim() }
    }

    suspend fun setPendingUpdateInstall(tag: String, apkPath: String) {
        context.lockInDataStore.edit {
            it[Keys.PENDING_UPDATE_TAG] = tag.trim()
            it[Keys.PENDING_UPDATE_APK_PATH] = apkPath.trim()
        }
    }

    suspend fun setGeminiApiKey(apiKey: String) {
        context.lockInDataStore.edit {
            it[Keys.GEMINI_API_KEY] = apiKey.trim()
        }
    }

    suspend fun setMathSymbolMode(enabled: Boolean) {
        context.lockInDataStore.edit {
            it[Keys.MATH_SYMBOL_MODE] = enabled
        }
    }

    suspend fun saveBlockNotesJson(notesJson: String) {
        context.lockInDataStore.edit {
            it[Keys.BLOCK_NOTES_JSON] = notesJson
        }
    }

    suspend fun savePronunciationDnaJson(dnaJson: String) {
        context.lockInDataStore.edit {
            it[Keys.PRONUNCIATION_DNA_JSON] = dnaJson
        }
    }

    suspend fun toggleCompletedScheduleBlock(blockId: String, todayWibIso: String): Set<String> {
        var result: Set<String> = emptySet()
        context.lockInDataStore.edit { prefs ->
            val currentDate = prefs[Keys.COMPLETED_SCHEDULE_DATE_WIB].orEmpty()
            val curSet = if (currentDate == todayWibIso) {
                prefs[Keys.COMPLETED_SCHEDULE_IDS_CSV].orEmpty()
                    .split(',')
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .toMutableSet()
            } else {
                mutableSetOf()
            }
            if (!curSet.add(blockId)) {
                curSet.remove(blockId)
            }
            prefs[Keys.COMPLETED_SCHEDULE_DATE_WIB] = todayWibIso
            prefs[Keys.COMPLETED_SCHEDULE_IDS_CSV] = curSet.joinToString(",")
            result = curSet.toSet()
        }
        return result
    }

    suspend fun markScheduleBlockCompleted(blockId: String, todayWibIso: String): Set<String> {
        var result: Set<String> = emptySet()
        context.lockInDataStore.edit { prefs ->
            val currentDate = prefs[Keys.COMPLETED_SCHEDULE_DATE_WIB].orEmpty()
            val curSet = if (currentDate == todayWibIso) {
                prefs[Keys.COMPLETED_SCHEDULE_IDS_CSV].orEmpty()
                    .split(',')
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .toMutableSet()
            } else {
                mutableSetOf()
            }
            curSet.add(blockId)
            prefs[Keys.COMPLETED_SCHEDULE_DATE_WIB] = todayWibIso
            prefs[Keys.COMPLETED_SCHEDULE_IDS_CSV] = curSet.joinToString(",")
            result = curSet.toSet()
        }
        return result
    }

    suspend fun clearCompletedScheduleToday() {
        context.lockInDataStore.edit { prefs ->
            prefs[Keys.COMPLETED_SCHEDULE_DATE_WIB] = ""
            prefs[Keys.COMPLETED_SCHEDULE_IDS_CSV] = ""
        }
    }

    suspend fun saveGitHubSync(
        username: String,
        token: String,
        techRepoCount: Int,
        totalStars: Int,
        summary: String,
        syncEpoch: Long
    ) {
        context.lockInDataStore.edit {
            it[Keys.GH_USER] = username
            it[Keys.GH_TOKEN] = token
            it[Keys.GH_TECH_REPOS] = techRepoCount
            it[Keys.GH_STARS] = totalStars
            it[Keys.GH_SUMMARY] = summary
            it[Keys.GH_LAST_SYNC] = syncEpoch
        }
    }

    suspend fun saveFeedSync(feedUrl: String, status: String, syncEpoch: Long) {
        context.lockInDataStore.edit {
            it[Keys.FEED_URL] = feedUrl
            it[Keys.FEED_STATUS] = status
            it[Keys.FEED_LAST_SYNC] = syncEpoch
        }
    }

    suspend fun saveGoogleAccount(email: String, displayName: String, provider: String) {
        context.lockInDataStore.edit {
            it[Keys.GOOGLE_EMAIL] = email.trim()
            it[Keys.GOOGLE_DISPLAY_NAME] = displayName.trim()
            it[Keys.GOOGLE_AUTH_PROVIDER] = provider
        }
    }

    suspend fun clearGoogleAccount() {
        context.lockInDataStore.edit {
            it[Keys.GOOGLE_EMAIL] = ""
            it[Keys.GOOGLE_DISPLAY_NAME] = ""
            it[Keys.GOOGLE_AUTH_PROVIDER] = ""
        }
    }

    suspend fun saveBackupStatus(epoch: Long, note: String) {
        context.lockInDataStore.edit {
            it[Keys.LAST_BACKUP_EPOCH] = epoch
            it[Keys.LAST_BACKUP_NOTE] = note
        }
    }

    suspend fun restoreSettings(snapshot: LockInSettings) {
        context.lockInDataStore.edit {
            it[Keys.STRICT_MODE] = snapshot.strictModeEnabled
            it[Keys.BLOCK_SCHEDULE] = snapshot.blockDuringSchedule
            it[Keys.ENFORCE_QUOTA] = snapshot.enforceDailyQuota
            it[Keys.STUDY_BANK_ENABLED] = snapshot.studyBankEnabled
            it[Keys.STUDY_BANK_BALANCE_SEC] = snapshot.studyBankBalanceSeconds.coerceAtLeast(0)
            it[Keys.STUDY_BANK_EARNED_SEC] = snapshot.studyBankEarnedTodaySeconds.coerceAtLeast(0)
            it[Keys.STUDY_BANK_SPENT_SEC] = snapshot.studyBankSpentTodaySeconds.coerceAtLeast(0)
            if (snapshot.studyBankDateKey.isNotBlank()) it[Keys.STUDY_BANK_DATE_KEY] = snapshot.studyBankDateKey
            it[Keys.STUDY_BANK_DAILY_CAP_MIN] = snapshot.studyBankDailyCapMinutes.coerceIn(5, 120)
            it[Keys.STUDY_BANK_MIN_PER_REWARD] = snapshot.studyBankMinutesPerReward.coerceIn(2, 15)
            it[Keys.STUDY_BANK_QUIZ_REWARD_MIN] = snapshot.studyBankQuizRewardMinutes.coerceIn(1, 5)
            it[Keys.MINDFUL_PAUSE_SEC] = snapshot.mindfulPauseSeconds.coerceIn(0, 20)
            it[Keys.BLOCK_YOUTUBE_SHORTS] = snapshot.blockYoutubeShorts
            it[Keys.BLOCK_BROWSER_SOCIALS] = snapshot.blockBrowserSocials
            if (snapshot.emergencyUnlockDateKey.isNotBlank()) {
                it[Keys.EMERGENCY_UNLOCK_DATE] = snapshot.emergencyUnlockDateKey
                it[Keys.EMERGENCY_UNLOCK_COUNT] = snapshot.emergencyUnlockCountToday.coerceAtLeast(0)
            }
            if (snapshot.externalStudyDateKey.isNotBlank()) {
                it[Keys.EXTERNAL_STUDY_DATE] = snapshot.externalStudyDateKey
                it[Keys.EXTERNAL_STUDY_CREDITED_MIN] = snapshot.externalStudyCreditedMinutes.coerceAtLeast(0)
                it[Keys.EXTERNAL_STUDY_TOTAL_MIN] = snapshot.externalStudyTotalMinutes.coerceAtLeast(0)
                it[Keys.EXTERNAL_STUDY_SUMMARY] = snapshot.externalStudySummaryText
            }
            it[Keys.FOCUS_SHIELD_MANUAL] = snapshot.focusShieldManualOn
            it[Keys.MEXT_ENABLED] = snapshot.mextTrackEnabled
            it[Keys.WEEKLY_GOAL_HOURS] = snapshot.weeklyGoalHours
            if (snapshot.geminiApiKey.isNotBlank()) it[Keys.GEMINI_API_KEY] = snapshot.geminiApiKey
            if (snapshot.githubUsername.isNotBlank()) it[Keys.GH_USER] = snapshot.githubUsername
            if (snapshot.githubToken.isNotBlank()) it[Keys.GH_TOKEN] = snapshot.githubToken
            it[Keys.GH_TECH_REPOS] = snapshot.githubTechRepoCount
            it[Keys.GH_STARS] = snapshot.githubTotalStars
            it[Keys.GH_SUMMARY] = snapshot.githubSummary
            it[Keys.GH_LAST_SYNC] = snapshot.githubLastSyncEpoch
            if (snapshot.scholarshipFeedUrl.isNotBlank()) it[Keys.FEED_URL] = snapshot.scholarshipFeedUrl
            it[Keys.FEED_LAST_SYNC] = snapshot.lastFeedSyncEpoch
            if (snapshot.lastFeedStatus.isNotBlank()) it[Keys.FEED_STATUS] = snapshot.lastFeedStatus
            if (snapshot.googleEmail.isNotBlank()) {
                it[Keys.GOOGLE_EMAIL] = snapshot.googleEmail
                it[Keys.GOOGLE_DISPLAY_NAME] = snapshot.googleDisplayName
                it[Keys.GOOGLE_AUTH_PROVIDER] = snapshot.googleAuthProvider
            }
            it[Keys.LAST_BACKUP_EPOCH] = snapshot.lastBackupEpoch
            it[Keys.LAST_BACKUP_NOTE] = snapshot.lastBackupNote
            it[Keys.DARK_MODE] = snapshot.darkModeEnabled
            it[Keys.DIAGNOSTIC_COMPLETED] = snapshot.diagnosticCompleted
            it[Keys.LAST_PLANNED_DATE_WIB] = snapshot.lastPlannedDateWib
            it[Keys.MATH_SYMBOL_MODE] = snapshot.mathSymbolMode
            if (snapshot.blockNotesJson.isNotBlank() && snapshot.blockNotesJson != "{}") {
                it[Keys.BLOCK_NOTES_JSON] = snapshot.blockNotesJson
            }
            if (snapshot.pronunciationDnaJson.isNotBlank() && snapshot.pronunciationDnaJson != "{}") {
                it[Keys.PRONUNCIATION_DNA_JSON] = snapshot.pronunciationDnaJson
            }
            if (snapshot.completedScheduleDateWib.isNotBlank()) {
                it[Keys.COMPLETED_SCHEDULE_DATE_WIB] = snapshot.completedScheduleDateWib
                it[Keys.COMPLETED_SCHEDULE_IDS_CSV] = snapshot.completedScheduleIdsCsv
            }
        }
    }
}
