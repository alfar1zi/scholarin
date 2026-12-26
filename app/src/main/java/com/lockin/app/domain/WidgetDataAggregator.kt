package com.lockin.app.domain

import com.lockin.app.data.local.AchievementEntity
import com.lockin.app.data.local.FocusSessionEntity
import com.lockin.app.data.local.MasteryNodeEntity
import com.lockin.app.data.local.OralDrillRecordingEntity
import com.lockin.app.data.local.PracticeAttemptEntity
import com.lockin.app.data.local.ScholarshipDocumentEntity
import com.lockin.app.data.local.ScholarshipEntity
import com.lockin.app.data.local.StudyScheduleBlockEntity
import com.lockin.app.data.model.ScholarshipStage
import com.lockin.app.data.preferences.LockInSettings
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

enum class WidgetMascotMood {
    SLEEPY_START,
    WARMING_UP,
    LOCKED_IN,
    CROWN_SLAY
}

data class HeatmapCell(
    val date: LocalDate,
    val activityPoints: Int,
    val level: Int, // 0..4 (GitHub 5-tier intensity scale)
    val isToday: Boolean = false,
    val isFuture: Boolean = false
)

data class ActivityWidgetData(
    val weeks: List<List<HeatmapCell>>, // 12 columns x 7 rows (Mon..Sun)
    val monthLabels: List<Pair<Int, String>>, // (weekIndex, shortMonth)
    val streakDays: Int,
    val activeDaysCount: Int,
    val totalMinutes30d: Int,
    val totalContributions: Int,
    val vibeTag: String,
    val mood: WidgetMascotMood
)

data class QuizWidgetData(
    val problem: PracticeProblem,
    val problemSeed: Long = 0L,
    val badgeText: String,
    val isSpacedReview: Boolean,
    val masteryPercent: Int,
    val unlockedLevel: Int,
    val hint1: String
)

data class ScholarshipWidgetRow(
    val id: String,
    val shortName: String,
    val countryCode: String,
    val deadlineDateLabel: String,
    val daysRemaining: Long,
    val completionPercent: Int,
    val docsLabel: String,
    val stagesLabel: String,
    val isEligible: Boolean
)

data class ScholarshipWidgetData(
    val primary: ScholarshipWidgetRow?,
    val upcoming: List<ScholarshipWidgetRow>,
    val overallDocsReady: Int,
    val overallDocsTotal: Int,
    val vibeStamp: String
)

data class DailyVibeWidgetData(
    val readinessPercent: Int,
    val todayMinutes: Int,
    val streakDays: Int,
    val nextWindowLabel: String,
    val mood: WidgetMascotMood,
    val moodLine: String,
    val focusHeadline: String,
    val todayDoneBlocks: Int = 0,
    val todayTotalBlocks: Int = 0,
    val liveBlockTitle: String = ""
)

/**
 * Pure domain aggregator for all 4 Scholarin Home Screen Widgets.
 * Computes GitHub-style 12-week contribution grids, live spaced-review/BKT flash quiz cards,
 * exact scholarship completion percentages + Indonesian deadline dates, and daily mood telemetry.
 */
object WidgetDataAggregator {

    private val idLocale = Locale("id", "ID")
    private val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)
    private val monthFormatter = DateTimeFormatter.ofPattern("MMM", idLocale)

    fun buildActivityHeatmap(
        nowEpoch: Long,
        sessions: List<FocusSessionEntity>,
        attempts: List<PracticeAttemptEntity>,
        oralRecordings: List<OralDrillRecordingEntity>,
        weekColumns: Int = 12,
        externalStudyMinutesToday: Int = 0
    ): ActivityWidgetData {
        val zone = WibTimeConverter.WIB_ZONE
        val today = Instant.ofEpochMilli(nowEpoch).atZone(zone).toLocalDate()
        val currentWeekMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val startMonday = currentWeekMonday.minusWeeks((weekColumns - 1).toLong())

        val pointsByDate = mutableMapOf<LocalDate, Int>()
        val minsByDate = mutableMapOf<LocalDate, Int>()

        if (externalStudyMinutesToday >= 5) {
            minsByDate[today] = (minsByDate[today] ?: 0) + externalStudyMinutesToday
            pointsByDate[today] = (pointsByDate[today] ?: 0) + (externalStudyMinutesToday / 15).coerceAtLeast(1)
        }
        sessions.forEach { s ->
            val d = Instant.ofEpochMilli(s.startedAtEpoch).atZone(zone).toLocalDate()
            val mins = (s.durationSeconds / 60).coerceAtLeast(1)
            minsByDate[d] = (minsByDate[d] ?: 0) + mins
            // Every 15 focused minutes counts as 1 contribution unit
            pointsByDate[d] = (pointsByDate[d] ?: 0) + (mins / 15).coerceAtLeast(1)
        }
        attempts.filter { !it.id.startsWith("diag_") && it.difficulty != "DIAGNOSTIC" && it.difficulty != "PAT_STAGE" && !it.id.startsWith("stchk_") }.forEach { a ->
            val d = Instant.ofEpochMilli(a.createdAtEpoch).atZone(zone).toLocalDate()
            pointsByDate[d] = (pointsByDate[d] ?: 0) + 1
        }
        oralRecordings.filter { !it.id.startsWith("diag_") && it.filePath.isNotBlank() }.forEach { r ->
            val d = Instant.ofEpochMilli(r.createdAtEpoch).atZone(zone).toLocalDate()
            pointsByDate[d] = (pointsByDate[d] ?: 0) + 2
        }

        val weeks = mutableListOf<List<HeatmapCell>>()
        val monthLabels = mutableListOf<Pair<Int, String>>()
        var lastMonth = -1
        var activeDays = 0
        var totalContribs = 0

        for (w in 0 until weekColumns) {
            val col = mutableListOf<HeatmapCell>()
            val colMonday = startMonday.plusWeeks(w.toLong())
            if (colMonday.monthValue != lastMonth) {
                monthLabels.add(w to colMonday.format(monthFormatter))
                lastMonth = colMonday.monthValue
            }
            for (dayOffset in 0 until 7) {
                val date = colMonday.plusDays(dayOffset.toLong())
                val isFuture = date.isAfter(today)
                val pts = if (isFuture) 0 else (pointsByDate[date] ?: 0)
                val lvl = when {
                    isFuture || pts <= 0 -> 0
                    pts <= 2 -> 1
                    pts <= 5 -> 2
                    pts <= 9 -> 3
                    else -> 4
                }
                if (!isFuture && pts > 0) {
                    activeDays++
                    totalContribs += pts
                }
                col.add(
                    HeatmapCell(
                        date = date,
                        activityPoints = pts,
                        level = lvl,
                        isToday = date == today,
                        isFuture = isFuture
                    )
                )
            }
            weeks.add(col)
        }

        val streak = computeCombinedStreak(today, pointsByDate.filterValues { it > 0 }.keys)
        val start30d = today.minusDays(29)
        val mins30d = minsByDate.filterKeys { !it.isBefore(start30d) && !it.isAfter(today) }.values.sum()
        val todayPts = pointsByDate[today] ?: 0

        val mood = when {
            streak >= 5 || todayPts >= 6 -> WidgetMascotMood.CROWN_SLAY
            streak >= 2 || todayPts >= 2 -> WidgetMascotMood.LOCKED_IN
            todayPts >= 1 || totalContribs > 0 -> WidgetMascotMood.WARMING_UP
            else -> WidgetMascotMood.SLEEPY_START
        }
        val vibeTag = when (mood) {
            WidgetMascotMood.CROWN_SLAY -> "no zero days!"
            WidgetMascotMood.LOCKED_IN -> "lock-in era"
            WidgetMascotMood.WARMING_UP -> "lagi cooking..."
            WidgetMascotMood.SLEEPY_START -> "yuk gas 1 blok!"
        }

        return ActivityWidgetData(
            weeks = weeks,
            monthLabels = monthLabels,
            streakDays = streak,
            activeDaysCount = activeDays,
            totalMinutes30d = mins30d,
            totalContributions = totalContribs,
            vibeTag = vibeTag,
            mood = mood
        )
    }

    fun buildFlashQuizCard(
        nowEpoch: Long,
        masteryNodes: List<MasteryNodeEntity>,
        attempts: List<PracticeAttemptEntity>,
        oralRecordings: List<OralDrillRecordingEntity>,
        settings: LockInSettings,
        seedOffset: Long = 0L,
        mockExamSessions: List<com.lockin.app.data.local.MockExamSessionEntity>? = null
    ): QuizWidgetData {
        val plan = AdaptiveLearningEngine.computePlan(
            nowEpoch = nowEpoch,
            masteryNodes = masteryNodes,
            practiceAttempts = attempts,
            oralRecordings = oralRecordings,
            mextEnabled = settings.mextTrackEnabled,
            mockExamSessions = mockExamSessions
        )
        val report = WeaknessAndAdaptiveEngine.analyze(oralRecordings, attempts, masteryNodes, mockExamSessions)

        // Strictly pick ONLY unlocked STEM topics (never jump into locked Blok 4+)
        val unlockedStem = plan.skillStates.filter {
            it.prerequisitesMet && it.pillar in setOf("MATH", "PHYSICS")
        }
        val reviewDue = unlockedStem.firstOrNull { it.needsSpacedReview }
        val chosenSkill = reviewDue
            ?: plan.topFocusNode?.takeIf { it.prerequisitesMet && it.pillar in setOf("MATH", "PHYSICS") }
            ?: unlockedStem.firstOrNull()

        val targetNodeId = chosenSkill?.nodeId ?: "math_b1_algebra"
        val targetLevel = (chosenSkill?.recommendedLevel ?: 1).coerceIn(1, (chosenSkill?.unlockedLevel ?: 1).coerceIn(1, 4))

        // Deterministic hourly bucket + user tap seedOffset so widget stays stable between repaints until "Soal Lain" tapped
        val dayBucket = Instant.ofEpochMilli(nowEpoch).atZone(WibTimeConverter.WIB_ZONE).toLocalDate().toEpochDay()
        val seed = (dayBucket * 997L) + (seedOffset * 7919L) + targetNodeId.hashCode().toLong()

        val problem = PracticeAndPromptGenerator.generateAdaptiveProblem(
            report = report,
            preferredNodeId = targetNodeId,
            seed = seed,
            forcedLevel = targetLevel
        )

        val badgeText = when {
            reviewDue != null -> "REVIEW DUE!"
            chosenSkill?.remedialModeActive == true -> "REMEDIAL POP!"
            chosenSkill?.needsConceptIntro == true -> "FONDASI BARU"
            else -> "POP QUIZ!"
        }

        val hint1 = problem.hints.firstOrNull()
            ?: problem.conceptSummary.ifBlank { "Tulis besaran diketahui dan rumus utamanya terlebih dahulu." }

        return QuizWidgetData(
            problem = problem,
            problemSeed = seed,
            badgeText = badgeText,
            isSpacedReview = reviewDue != null,
            masteryPercent = chosenSkill?.effectiveMasteryPercent ?: 0,
            unlockedLevel = chosenSkill?.unlockedLevel ?: 1,
            hint1 = hint1
        )
    }

    fun buildScholarshipCountdown(
        nowEpoch: Long,
        scholarships: List<ScholarshipEntity>,
        documents: List<ScholarshipDocumentEntity>,
        achievements: List<AchievementEntity>,
        masteryNodes: List<MasteryNodeEntity>,
        settings: LockInSettings,
        adaptiveReadinessPercent: Int,
        json: Json
    ): ScholarshipWidgetData {
        val evaluated = DynamicProfileEvaluator.evaluateAll(
            nowEpoch = nowEpoch,
            scholarships = scholarships,
            documents = documents,
            achievements = achievements,
            masteryNodes = masteryNodes,
            settings = settings,
            adaptiveReadinessPercent = adaptiveReadinessPercent
        )

        val zone = WibTimeConverter.WIB_ZONE
        val rows = evaluated
            .filter { it.daysRemaining >= 0 || it.scholarship.deadlineEpoch == 0L }
            .sortedWith(
                compareByDescending<EvaluatedScholarship> { it.isEligibleNow }
                    .thenBy { if (it.daysRemaining >= 0) it.daysRemaining else 9999L }
                    .thenBy { it.scholarship.priorityRank }
            )
            .map { ev ->
                val sch = ev.scholarship
                // Consume unified completionPercent & stage counts directly from DynamicProfileEvaluator (Single Source of Truth)
                val completionPct = ev.completionPercent

                val dateLabel = if (sch.deadlineEpoch > 0L) {
                    Instant.ofEpochMilli(sch.deadlineEpoch).atZone(zone).toLocalDate().format(dateFormatter)
                } else {
                    sch.deadlineApprox.ifBlank { "Cek portal" }
                }

                val cleanName = sch.name
                    .removePrefix("SH: ")
                    .removePrefix("University of ")
                    .trim()

                val countryCode = when {
                    sch.country.contains("Hungar", true) -> "HU"
                    sch.country.contains("Korea", true) -> "KR"
                    sch.country.contains("Jepang", true) || sch.country.contains("Japan", true) -> "JP"
                    sch.country.contains("Roman", true) || sch.country.contains("Ruman", true) -> "RO"
                    sch.country.contains("Turk", true) || sch.country.contains("Tür", true) -> "TR"
                    sch.country.contains("Belanda", true) || sch.country.contains("Nether", true) -> "NL"
                    sch.country.contains("Amerika", true) || sch.country.contains("USA", true) || sch.country.contains("United States", true) -> "US"
                    sch.country.contains("Inggris", true) || sch.country.contains("UK", true) || sch.country.contains("United Kingdom", true) -> "UK"
                    sch.country.contains("Singap", true) -> "SG"
                    sch.country.contains("Swiss", true) || sch.country.contains("Switz", true) -> "CH"
                    sch.country.contains("Jerman", true) || sch.country.contains("German", true) -> "DE"
                    else -> sch.country.take(2).uppercase()
                }

                ScholarshipWidgetRow(
                    id = sch.id,
                    shortName = cleanName,
                    countryCode = countryCode,
                    deadlineDateLabel = dateLabel,
                    daysRemaining = ev.daysRemaining.coerceAtLeast(0L),
                    completionPercent = completionPct,
                    docsLabel = "${ev.docsReadyCount}/${ev.docsTotalCount} berkas",
                    stagesLabel = "${ev.stagesDoneCount}/${ev.stagesTotalCount} tahap",
                    isEligible = ev.isEligibleNow
                )
            }

        val primary = rows.firstOrNull()
        val overallReady = documents.count { !it.localFileUri.isNullOrBlank() && (it.status == "READY" || it.status == "SUBMITTED") }
        val stamp = when {
            primary == null -> "ROAD TO ABROAD"
            primary.daysRemaining <= 30 -> "CRUNCH TIME!"
            primary.completionPercent >= 70 -> "READY TO FLY!"
            else -> "NEXT STOP: ${primary.countryCode}"
        }

        return ScholarshipWidgetData(
            primary = primary,
            upcoming = rows.drop(1).take(2),
            overallDocsReady = overallReady,
            overallDocsTotal = documents.size,
            vibeStamp = stamp
        )
    }

    fun buildDailyVibe(
        nowEpoch: Long,
        sessions: List<FocusSessionEntity>,
        attempts: List<PracticeAttemptEntity>,
        oralRecordings: List<OralDrillRecordingEntity>,
        masteryNodes: List<MasteryNodeEntity>,
        schedules: List<StudyScheduleBlockEntity>,
        settings: LockInSettings,
        mockExamSessions: List<com.lockin.app.data.local.MockExamSessionEntity>? = null
    ): DailyVibeWidgetData {
        val zone = WibTimeConverter.WIB_ZONE
        val wibNow = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowEpoch), zone)
        val today = wibNow.toLocalDate()
        val nowMinute = wibNow.hour * 60 + wibNow.minute

        val plan = AdaptiveLearningEngine.computePlan(
            nowEpoch = nowEpoch,
            masteryNodes = masteryNodes,
            practiceAttempts = attempts,
            oralRecordings = oralRecordings,
            mextEnabled = settings.mextTrackEnabled,
            mockExamSessions = mockExamSessions
        )

        val externalTodayMin = if (settings.externalStudyDateKey == today.toString()) {
            settings.externalStudyTotalMinutes.coerceAtLeast(0)
        } else 0
        val todayMinutes = (sessions
            .filter { Instant.ofEpochMilli(it.startedAtEpoch).atZone(zone).toLocalDate() == today }
            .sumOf { it.durationSeconds } / 60) + externalTodayMin

        val streak = computeUnifiedStreakDays(
            nowEpoch = nowEpoch,
            sessions = sessions,
            attempts = attempts,
            oralRecordings = oralRecordings,
            externalStudyMinutesToday = externalTodayMin
        )

        val todayBlocks = schedules
            .filter { it.dayOfWeek == today.dayOfWeek.value && it.isEnabled }
            .sortedBy { it.startMinuteOfDay }
        val completedIds = if (settings.completedScheduleDateWib == today.toString()) {
            settings.completedScheduleIdsCsv.split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()
        } else emptySet()
        val doneCount = todayBlocks.count { it.id in completedIds }
        val totalCount = todayBlocks.size
        val liveBlock = todayBlocks.firstOrNull {
            it.id !in completedIds &&
                nowMinute in it.startMinuteOfDay until (it.startMinuteOfDay + it.durationMinutes)
        }

        val activeOrNext = liveBlock ?: todayBlocks.firstOrNull {
            it.id !in completedIds && (it.startMinuteOfDay + it.durationMinutes) > nowMinute
        }
        val nextWindow = when {
            totalCount > 0 && doneCount >= totalCount -> "$doneCount/$totalCount beres!"
            liveBlock != null -> "LIVE · ${liveBlock.startMinuteOfDay / 60}:${String.format("%02d", liveBlock.startMinuteOfDay % 60)}"
            activeOrNext != null -> {
                val h = activeOrNext.startMinuteOfDay / 60
                val m = activeOrNext.startMinuteOfDay % 60
                String.format("%02d:%02d WIB", h, m)
            }
            else -> "Bebas / Extra"
        }

        val mood = when {
            (totalCount > 0 && doneCount >= totalCount) || todayMinutes >= 60 -> WidgetMascotMood.CROWN_SLAY
            todayMinutes >= 20 || doneCount > 0 -> WidgetMascotMood.LOCKED_IN
            todayMinutes > 0 || streak > 0 -> WidgetMascotMood.WARMING_UP
            else -> WidgetMascotMood.SLEEPY_START
        }
        val moodLine = when {
            totalCount > 0 && doneCount >= totalCount -> "todo beres semua!"
            liveBlock != null -> "lagi jam belajar!"
            mood == WidgetMascotMood.CROWN_SLAY -> "slay! target tembus"
            mood == WidgetMascotMood.LOCKED_IN -> "lagi on fire!"
            mood == WidgetMascotMood.WARMING_UP -> "gas 1 sesi lagi"
            else -> "yuk mulai 15m!"
        }
        val headline = liveBlock?.title?.substringBefore(" (")?.trim()
            ?: plan.topFocusNode?.title?.substringAfter(": ")?.substringBefore(" (")?.trim()
            ?: "Aljabar & Fondasi"

        return DailyVibeWidgetData(
            readinessPercent = plan.overallReadinessPercent,
            todayMinutes = todayMinutes,
            streakDays = streak,
            nextWindowLabel = nextWindow,
            mood = mood,
            moodLine = moodLine,
            focusHeadline = headline,
            todayDoneBlocks = doneCount,
            todayTotalBlocks = totalCount,
            liveBlockTitle = liveBlock?.title.orEmpty()
        )
    }

    /**
     * Single source of truth for study streak across Today, Recap, and all Home Screen Widgets (WIB).
     */
    fun computeUnifiedStreakDays(
        nowEpoch: Long,
        sessions: List<FocusSessionEntity>,
        attempts: List<PracticeAttemptEntity>,
        oralRecordings: List<OralDrillRecordingEntity>,
        externalStudyMinutesToday: Int = 0
    ): Int {
        val zone = WibTimeConverter.WIB_ZONE
        val today = Instant.ofEpochMilli(nowEpoch).atZone(zone).toLocalDate()
        val activeDates = buildSet {
            if (externalStudyMinutesToday >= 5) add(today)
            sessions.forEach { add(Instant.ofEpochMilli(it.startedAtEpoch).atZone(zone).toLocalDate()) }
            attempts.filter {
                !it.id.startsWith("diag_") &&
                    it.difficulty != "DIAGNOSTIC" &&
                    it.difficulty != "PAT_STAGE" &&
                    !it.id.startsWith("stchk_")
            }.forEach {
                add(Instant.ofEpochMilli(it.createdAtEpoch).atZone(zone).toLocalDate())
            }
            oralRecordings.filter { !it.id.startsWith("diag_") && it.filePath.isNotBlank() }.forEach {
                add(Instant.ofEpochMilli(it.createdAtEpoch).atZone(zone).toLocalDate())
            }
        }
        return computeCombinedStreak(today, activeDates)
    }

    private fun computeCombinedStreak(today: LocalDate, activeDays: Set<LocalDate>): Int {
        if (activeDays.isEmpty()) return 0
        var cursor = if (today in activeDays) today else today.minusDays(1)
        var streak = 0
        while (cursor in activeDays) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }
}
