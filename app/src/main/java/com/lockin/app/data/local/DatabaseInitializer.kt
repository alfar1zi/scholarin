package com.lockin.app.data.local

import android.content.Context
import androidx.room.withTransaction
import com.lockin.app.data.model.SeedBundle
import com.lockin.app.data.preferences.LockInPreferences
import com.lockin.app.domain.WibTimeConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class DatabaseInitializer(
    private val context: Context,
    private val db: AppDatabase,
    private val json: Json,
    private val prefs: LockInPreferences
) {
    private val seedMutex = Mutex()
    @Volatile private var seededInProcess = false

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (seededInProcess) return@withContext
        seedMutex.withLock {
            if (seededInProcess) return@withLock
            val raw = context.assets.open("seed_data.json").bufferedReader().use { it.readText() }
            val seed = json.decodeFromString<SeedBundle>(raw)
            val settings = prefs.getCurrentSettings()
            val hasExistingSchedules = db.scheduleDao().getAllOnce().isNotEmpty()

            db.withTransaction {
            db.scholarshipDao().insertAllIgnore(seed.scholarships.map { s ->
                val convertedStages = s.stages.map { st ->
                    st.copy(date = WibTimeConverter.convertWindowToWib(st.date))
                }
                ScholarshipEntity(
                    id = s.id,
                    name = s.name,
                    program = s.program,
                    country = s.country,
                    level = s.level,
                    fieldTagsJson = json.encodeToString(s.fieldTags),
                    priorityRank = s.priorityRank,
                    fitRank = s.fitRank,
                    status = s.status,
                    openDateEpoch = s.openDateEpoch,
                    deadlineEpoch = s.deadlineEpoch,
                    deadlineApprox = WibTimeConverter.convertWindowToWib(s.deadlineApprox),
                    portalUrl = s.portalUrl,
                    infoUrl = s.infoUrl,
                    guidelinePdfUrl = s.guidelinePdfUrl,
                    feeText = s.feeText,
                    minAvgScore = s.minAvgScore,
                    minIelts = s.minIelts,
                    minToeic = s.minToeic,
                    requiresStandardizedTest = s.requiresStandardizedTest,
                    maxAge = s.maxAge,
                    gateStatus = "",
                    fitSummary = s.fitSummary,
                    acceptanceRateText = s.acceptanceRateText,
                    acceptanceRatePct = s.acceptanceRatePct,
                    targetTier = s.targetTier,
                    interviewWindowWib = WibTimeConverter.convertWindowToWib(s.interviewWindowWib),
                    stagesJson = json.encodeToString(convertedStages),
                    notes = s.notes
                )
            })

            db.documentDao().insertAllIgnore(seed.documents.map { d ->
                ScholarshipDocumentEntity(
                    id = d.id,
                    scholarshipId = d.scholarshipId,
                    title = d.title,
                    category = d.category,
                    status = "MISSING",
                    dueDateEpoch = d.dueDateEpoch,
                    notes = d.notes
                )
            })

            db.masteryDao().insertAllIgnore(seed.masteryNodes.map { m ->
                MasteryNodeEntity(
                    id = m.id,
                    pillar = m.pillar,
                    trackType = m.trackType,
                    orderIndex = m.orderIndex,
                    title = m.title,
                    description = m.description,
                    targetProblems = m.targetProblems,
                    targetMinutes = m.targetMinutes,
                    resourcesJson = json.encodeToString(m.resources)
                )
            })

            db.portfolioDao().insertAllIgnore(seed.portfolioProjects.map { p ->
                PortfolioProjectEntity(
                    id = p.id,
                    title = p.title,
                    domain = p.domain,
                    status = p.status,
                    repoUrl = p.repoUrl,
                    milestonesJson = json.encodeToString(p.milestones),
                    essayHookNote = p.essayHookNote
                )
            })

            // Seed starter schedule templates with autoBlockApps = false on fresh install so pre-seeded hours
            // NEVER unexpectedly lock apps before the user explicitly sets their own study schedule in Atur Jam Belajar.
            if (!settings.initialSeedDone && !hasExistingSchedules) {
                db.scheduleDao().insertAllIgnore(seed.schedules.map { sc ->
                    StudyScheduleBlockEntity(
                        id = sc.id,
                        dayOfWeek = sc.dayOfWeek,
                        startMinuteOfDay = sc.startMinuteOfDay,
                        durationMinutes = sc.durationMinutes,
                        category = sc.category,
                        linkedId = sc.linkedId,
                        title = sc.title,
                        autoBlockApps = false,
                        reminderMinutesBefore = sc.reminderMinutesBefore,
                        isEnabled = true
                    )
                })
            }

            // Non-destructive repairs that also run on OTA upgrades for existing installs
            db.scheduleDao().repairLinkedId("proj_kalman_imu", "proj_imu_kalman")
            db.scheduleDao().repairLinkedId("proj_embedded_pid", "proj_webots_autonomy")
            db.scholarshipDao().updateDeadlineEpoch("icl_eee_ai", 1799949600000L)
            db.scholarshipDao().updateDeadlineEpoch("eth_zurich_cs", 1809122340000L)
            db.scholarshipDao().updateDeadlineEpoch("mit_eecs", 1799211540000L)

            db.blockerDao().insertRulesIgnore(
                listOf(
                    BlockedAppRuleEntity("com.google.android.youtube", "YouTube (Materi & Kuliah)", "VIDEO", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                    BlockedAppRuleEntity("com.android.chrome", "Google Chrome (Riset & Portal)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                    BlockedAppRuleEntity("com.whatsapp", "WhatsApp (Komunikasi)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                    BlockedAppRuleEntity("com.google.android.apps.bard", "Google Gemini (AI Belajar)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                    BlockedAppRuleEntity("com.openai.chatgpt", "ChatGPT (AI Belajar)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                    BlockedAppRuleEntity("com.anthropic.claude", "Claude (AI Belajar)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                    BlockedAppRuleEntity("ai.perplexity.app.android", "Perplexity (AI Riset)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                    BlockedAppRuleEntity("com.deepseek.chat", "DeepSeek (AI Belajar)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                    BlockedAppRuleEntity("com.ichi2.anki", "AnkiDroid (Flashcards)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                    BlockedAppRuleEntity("org.khanacademy.android", "Khan Academy", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                    BlockedAppRuleEntity("notion.id", "Notion (Catatan)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                    BlockedAppRuleEntity("com.instagram.android", "Instagram", "SOCIAL", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.instagram.lite", "Instagram Lite", "SOCIAL", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.zhiliaoapp.musically", "TikTok", "SOCIAL", isBlocked = true, dailyLimitMinutes = 10, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.ss.android.ugc.trill", "TikTok (Asia)", "SOCIAL", isBlocked = true, dailyLimitMinutes = 10, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.zhiliaoapp.musically.go", "TikTok Lite", "SOCIAL", isBlocked = true, dailyLimitMinutes = 10, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.tiktok.lite.go", "TikTok Lite (Global)", "SOCIAL", isBlocked = true, dailyLimitMinutes = 10, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.ss.android.ugc.aweme", "TikTok / Douyin", "SOCIAL", isBlocked = true, dailyLimitMinutes = 10, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.twitter.android", "X / Twitter", "SOCIAL", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.twitter.android.lite", "X Lite", "SOCIAL", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.facebook.katana", "Facebook", "SOCIAL", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.facebook.lite", "Facebook Lite", "SOCIAL", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.facebook.orca", "Messenger", "SOCIAL", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.kwai.video", "SnackVideo", "SOCIAL", isBlocked = true, dailyLimitMinutes = 10, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.pinterest", "Pinterest", "SOCIAL", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("tv.twitch.android.app", "Twitch", "SOCIAL", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.reddit.frontpage", "Reddit", "SOCIAL", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.instagram.barcelona", "Threads", "SOCIAL", isBlocked = true, dailyLimitMinutes = 10, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.snapchat.android", "Snapchat", "SOCIAL", isBlocked = true, dailyLimitMinutes = 10, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.discord", "Discord", "SOCIAL", isBlocked = true, dailyLimitMinutes = 30, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("org.telegram.messenger", "Telegram", "SOCIAL", isBlocked = true, dailyLimitMinutes = 20, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("org.thunderdog.challegram", "Telegram X", "SOCIAL", isBlocked = true, dailyLimitMinutes = 20, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.mobile.legends", "Mobile Legends", "GAME", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.tencent.ig", "PUBG Mobile", "GAME", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.dts.freefireth", "Free Fire", "GAME", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.roblox.client", "Roblox", "GAME", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false),
                    BlockedAppRuleEntity("com.miHoYo.GenshinImpact", "Genshin Impact", "GAME", isBlocked = true, dailyLimitMinutes = 15, isWhitelistedLocked = false)
                )
            )
            // Enforce permanent whitelist on existing DB installs too
            listOf(
                BlockedAppRuleEntity("com.google.android.youtube", "YouTube (Materi & Kuliah)", "VIDEO", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                BlockedAppRuleEntity("com.android.chrome", "Google Chrome (Riset & Portal)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                BlockedAppRuleEntity("com.whatsapp", "WhatsApp (Komunikasi)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                BlockedAppRuleEntity("com.google.android.apps.bard", "Google Gemini (AI Belajar)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                BlockedAppRuleEntity("com.openai.chatgpt", "ChatGPT (AI Belajar)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                BlockedAppRuleEntity("com.anthropic.claude", "Claude (AI Belajar)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                BlockedAppRuleEntity("ai.perplexity.app.android", "Perplexity (AI Riset)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true),
                BlockedAppRuleEntity("com.deepseek.chat", "DeepSeek (AI Belajar)", "OTHER", isBlocked = false, dailyLimitMinutes = 999, isWhitelistedLocked = true)
            ).forEach { db.blockerDao().upsertRule(it) }
        }
            if (!settings.initialSeedDone) {
                prefs.setInitialSeedDone(true)
            }
            seededInProcess = true
        }
    }
}
