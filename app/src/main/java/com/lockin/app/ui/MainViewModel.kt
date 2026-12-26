package com.lockin.app.ui

import android.content.Context
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lockin.app.data.local.AchievementEntity
import com.lockin.app.data.local.AppDatabase
import com.lockin.app.data.local.BlockedAppRuleEntity
import com.lockin.app.data.local.BlockedAttemptLogEntity
import com.lockin.app.data.local.FocusSessionEntity
import com.lockin.app.data.local.MasteryNodeEntity
import com.lockin.app.data.local.MockExamSessionEntity
import com.lockin.app.data.local.OralDrillRecordingEntity
import com.lockin.app.data.local.PortfolioProjectEntity
import com.lockin.app.data.local.PracticeAttemptEntity
import com.lockin.app.data.local.ScholarshipDocumentEntity
import com.lockin.app.data.local.ScholarshipEntity
import com.lockin.app.data.local.StudyScheduleBlockEntity
import com.lockin.app.data.model.ProjectMilestone
import com.lockin.app.data.model.ScholarshipStage
import com.lockin.app.data.preferences.LockInPreferences
import com.lockin.app.data.preferences.LockInSettings
import com.lockin.app.domain.AcademicWritingEvaluation
import com.lockin.app.domain.AcademicWritingEvaluator
import com.lockin.app.domain.AdaptiveLearningEngine
import com.lockin.app.domain.AdaptiveLearningPlan
import com.lockin.app.domain.AnswerEvaluator
import com.lockin.app.domain.DiagnosticResultSummary
import com.lockin.app.domain.WritingPrompt
import com.lockin.app.domain.AppBlockerRuleEvaluator
import com.lockin.app.domain.DailySchedulePlanner
import com.lockin.app.domain.DynamicApplicantProfile
import com.lockin.app.domain.DynamicProfileEvaluator
import com.lockin.app.domain.EvaluatedScholarship
import com.lockin.app.domain.LearnerConfidence
import com.lockin.app.domain.MasteryLevel
import com.lockin.app.domain.MockExamForensicReport
import com.lockin.app.domain.NextActionRecommendation
import com.lockin.app.domain.PatternAdaptiveProfile
import com.lockin.app.domain.PatternChunkBlueprint
import com.lockin.app.domain.PatternChunkEvaluation
import com.lockin.app.domain.PatternLearningEngine
import com.lockin.app.domain.PracticeProblem
import com.lockin.app.domain.PromotionExamEngine
import com.lockin.app.domain.RecommendationEngine
import com.lockin.app.domain.RecursiveLearnerEngine
import com.lockin.app.domain.RecursiveLearnerProfile
import android.app.AlarmManager
import android.os.Build
import com.lockin.app.domain.ExternalStudySummary
import com.lockin.app.domain.LiveAlignmentResult
import com.lockin.app.domain.PronunciationDnaState
import com.lockin.app.domain.PronunciationSentence
import com.lockin.app.domain.PronunciationSentenceResult
import com.lockin.app.domain.PronunciationStudioEngine
import com.lockin.app.domain.PronunciationTrack
import com.lockin.app.domain.SpeakingEvaluationEngine
import com.lockin.app.domain.SpeakingFullAudit
import com.lockin.app.domain.StemMicroCheckpoint
import com.lockin.app.domain.StudyBankEngine
import com.lockin.app.domain.StudyBankSnapshot
import com.lockin.app.domain.OralDspMetrics
import com.lockin.app.domain.UploadVerificationEngine
import com.lockin.app.domain.WeaknessAndAdaptiveEngine
import com.lockin.app.domain.WeaknessReport
import com.lockin.app.domain.WibTimeConverter
import java.time.ZonedDateTime
import com.lockin.app.ui.components.ScratchpadAnalysisResult
import com.lockin.app.ui.components.ScratchpadDraftStore
import com.lockin.app.service.AiCoachUiState
import com.lockin.app.service.AppBlockerAccessibilityService
import com.lockin.app.service.AppUpdateManager
import com.lockin.app.service.AppUpdateState
import com.lockin.app.service.CloudAccountBackupManager
import com.lockin.app.service.EnglishSpeechTranscriber
import com.lockin.app.service.FocusTimerForegroundService
import com.lockin.app.service.FocusTimerStateHolder
import com.lockin.app.service.FocusTimerUiState
import com.lockin.app.service.GeminiAiCoach
import com.lockin.app.service.GitHubSyncManager
import com.lockin.app.service.InstalledAppInfo
import com.lockin.app.service.OralAudioRecorder
import com.lockin.app.service.OralMeterState
import com.lockin.app.service.PdfAndDocumentManager
import com.lockin.app.service.PronunciationTtsSpeaker
import com.lockin.app.service.ScheduleAlarmScheduler
import com.lockin.app.service.ScholarshipFeedUpdater
import com.lockin.app.service.SpeechTranscriptState
import com.lockin.app.service.TtsSpeakerState
import com.lockin.app.service.UsageStatsQuotaTracker
import com.lockin.app.widget.ScholarinWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.lockin.app.domain.AnswerEvaluation
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

data class BlockerPermissionStatus(
    val usageAccess: Boolean = false,
    val accessibility: Boolean = false,
    val overlay: Boolean = false,
    val exactAlarm: Boolean = true
) {
    val allGranted: Boolean get() = usageAccess && accessibility && overlay
}

data class FocusNavigationRequest(
    val subTab: Int = 0, // 0=Timer, 1=Speaking, 2=Soal, 3=Writing
    val oralMode: Int? = null, // 0=Oral STEM, 1=IELTS, 2=Interview
    val nodeId: String? = null,
    val targetTitle: String? = null,
    val category: String? = null,
    val problemSeed: Long? = null,
    val problemLevel: Int? = null,
    val openCanvas: Boolean = false,
    val openMockId: String? = null,
    val nonce: Long = System.nanoTime()
)

data class LevelUpEvent(
    val title: String,
    val detail: String,
    val unlockedNodeId: String? = null,
    val unlockedLevel: Int? = null,
    val nonce: Long = System.nanoTime()
)

data class ScratchpadRequest(
    val problemKey: String,
    val prompt: String,
    val expectedAnswer: String? = null,
    val solutionSteps: List<String> = emptyList(),
    val typedUserAnswer: String? = null,
    val onComplete: (ScratchpadAnalysisResult) -> Unit
)

data class MainUiState(
    val settings: LockInSettings = LockInSettings(),
    val timer: FocusTimerUiState = FocusTimerUiState(),
    val oralMeter: OralMeterState = OralMeterState(),
    val dynamicProfile: DynamicApplicantProfile = DynamicApplicantProfile(0.0, 0, 0, null, false, 0, 0, 0, 0),
    val scholarships: List<ScholarshipEntity> = emptyList(),
    val evaluatedScholarships: List<EvaluatedScholarship> = emptyList(),
    val documents: List<ScholarshipDocumentEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val masteryNodes: List<MasteryNodeEntity> = emptyList(),
    val recommendedMaterials: List<MasteryNodeEntity> = emptyList(),
    val projects: List<PortfolioProjectEntity> = emptyList(),
    val schedules: List<StudyScheduleBlockEntity> = emptyList(),
    val sessions: List<FocusSessionEntity> = emptyList(),
    val oralRecordings: List<OralDrillRecordingEntity> = emptyList(),
    val practiceAttempts: List<PracticeAttemptEntity> = emptyList(),
    val blockerRules: List<BlockedAppRuleEntity> = emptyList(),
    val blockedAttempts: List<BlockedAttemptLogEntity> = emptyList(),
    val mockExamSessions: List<MockExamSessionEntity> = emptyList(),
    val nextAction: NextActionRecommendation? = null,
    val weaknessReport: WeaknessReport = WeaknessAndAdaptiveEngine.analyze(emptyList(), emptyList(), emptyList()),
    val adaptivePlan: AdaptiveLearningPlan = AdaptiveLearningEngine.computePlan(0L, emptyList(), emptyList(), emptyList()),
    val recursiveProfile: RecursiveLearnerProfile = RecursiveLearnerEngine.analyze(
        AdaptiveLearningEngine.computePlan(0L, emptyList(), emptyList(), emptyList()),
        emptyList(),
        emptyList(),
        emptyList(),
        emptyList()
    ),
    val patternProfile: PatternAdaptiveProfile = PatternLearningEngine.computeAdaptiveProfile(emptyList(), emptyList()),
    val recommendedTodaySchedule: List<StudyScheduleBlockEntity> = emptyList(),
    val recommendedTomorrowSchedule: List<StudyScheduleBlockEntity> = emptyList(),
    val completedTodayScheduleIds: Set<String> = emptySet(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val permissions: BlockerPermissionStatus = BlockerPermissionStatus(),
    val studyBank: StudyBankSnapshot = StudyBankEngine.snapshotForToday(LockInSettings()),
    val externalStudy: ExternalStudySummary = ExternalStudySummary(0, 0, emptyList(), ""),
    val pronunciationDna: PronunciationDnaState = PronunciationDnaState(),
    val isBusySyncing: Boolean = false,
    val statusMessage: String? = null
)

private data class CoreBundle(
    val settings: LockInSettings,
    val timer: FocusTimerUiState,
    val oralMeter: OralMeterState,
    val scholarships: List<ScholarshipEntity>,
    val documents: List<ScholarshipDocumentEntity>,
    val achievements: List<AchievementEntity>,
    val mastery: List<MasteryNodeEntity>
)

private data class SecondaryBundle(
    val projects: List<PortfolioProjectEntity>,
    val schedules: List<StudyScheduleBlockEntity>,
    val sessions: List<FocusSessionEntity>,
    val recordings: List<OralDrillRecordingEntity>,
    val attempts: List<PracticeAttemptEntity>,
    val rules: List<BlockedAppRuleEntity>,
    val blockedLogs: List<BlockedAttemptLogEntity>,
    val mockExams: List<MockExamSessionEntity>
)

class MainViewModel(
    private val context: Context,
    private val db: AppDatabase,
    private val prefs: LockInPreferences,
    val pdfManager: PdfAndDocumentManager,
    private val audioRecorder: OralAudioRecorder,
    private val speechTranscriber: EnglishSpeechTranscriber,
    private val ttsSpeaker: PronunciationTtsSpeaker,
    private val githubSync: GitHubSyncManager,
    private val feedUpdater: ScholarshipFeedUpdater,
    private val backupManager: CloudAccountBackupManager,
    private val appUpdateManager: AppUpdateManager,
    private val aiCoach: GeminiAiCoach,
    val json: Json
) : ViewModel() {

    val speechTranscript: StateFlow<SpeechTranscriptState> = speechTranscriber.state
    val ttsState: StateFlow<TtsSpeakerState> = ttsSpeaker.state
    val oralMeterFlow: StateFlow<OralMeterState> = audioRecorder.meter

    private val _lastSpeakingAudit = MutableStateFlow<SpeakingFullAudit?>(null)
    val lastSpeakingAudit: StateFlow<SpeakingFullAudit?> = _lastSpeakingAudit

    private val _lastPracticeEval = MutableStateFlow<AnswerEvaluation?>(null)
    val lastPracticeEval: StateFlow<AnswerEvaluation?> = _lastPracticeEval

    private val _lastLevelUpEvent = MutableStateFlow<LevelUpEvent?>(null)

    private val _celebrationEvent = MutableStateFlow<com.lockin.app.ui.components.CelebrationTrigger?>(null)
    val celebrationEvent: StateFlow<com.lockin.app.ui.components.CelebrationTrigger?> = _celebrationEvent

    fun dismissCelebration() {
        _celebrationEvent.value = null
    }

    fun triggerCelebration(title: String, subtitle: String, badgeText: String = "Mantap!", isGrand: Boolean = true) {
        _celebrationEvent.value = com.lockin.app.ui.components.CelebrationTrigger(
            title = title,
            subtitle = subtitle,
            badgeText = badgeText,
            isGrand = isGrand
        )
    }

    fun toggleTodayScheduleCompleted(block: StudyScheduleBlockEntity) {
        val todayIso = java.time.ZonedDateTime.now(WibTimeConverter.WIB_ZONE).toLocalDate().toString()
        val prevDone = uiState.value.completedTodayScheduleIds
        val todayBlocks = uiState.value.recommendedTodaySchedule.filter { it.isEnabled }
        viewModelScope.launch(Dispatchers.IO) {
            val updated = prefs.toggleCompletedScheduleBlock(block.id, todayIso)
            ScholarinWidgetUpdater.refreshAll(context)
            val nowChecked = block.id in updated && block.id !in prevDone
            if (nowChecked) {
                val allDone = todayBlocks.isNotEmpty() && todayBlocks.all { it.id in updated }
                if (allDone) {
                    _celebrationEvent.value = com.lockin.app.ui.components.CelebrationTrigger(
                        title = "Semua Todo Hari Ini Beres!",
                        subtitle = "${todayBlocks.size}/${todayBlocks.size} jadwal selesai 100%. Mantap!",
                        badgeText = "Target Tuntas",
                        isGrand = true
                    )
                    statusMsgFlow.value = "Semua jadwal & todo hari ini tuntas (${todayBlocks.size}/${todayBlocks.size})!"
                } else {
                    statusMsgFlow.value = "Selesai: ${block.title} (${updated.count { id -> todayBlocks.any { it.id == id } }}/${todayBlocks.size})"
                }
            }
        }
    }
    val lastLevelUpEvent: StateFlow<LevelUpEvent?> = _lastLevelUpEvent

    private val _aiCoachState = MutableStateFlow(AiCoachUiState())
    val aiCoachState: StateFlow<AiCoachUiState> = _aiCoachState

    private val _focusNavRequest = MutableStateFlow<FocusNavigationRequest?>(null)
    val focusNavRequest: StateFlow<FocusNavigationRequest?> = _focusNavRequest

    private val _scholarshipTabRequest = MutableStateFlow<Int?>(null)
    val scholarshipTabRequest: StateFlow<Int?> = _scholarshipTabRequest

    private val _appUpdateState = MutableStateFlow(AppUpdateState())
    val appUpdateState: StateFlow<AppUpdateState> = _appUpdateState

    fun requestFocusNavigation(req: FocusNavigationRequest) { _focusNavRequest.value = req }
    fun clearFocusNavigation() { _focusNavRequest.value = null }
    fun requestScholarshipTab(tab: Int) { _scholarshipTabRequest.value = tab }
    fun clearScholarshipTab() { _scholarshipTabRequest.value = null }
    fun consumeFinishedTimerPhase() { FocusTimerStateHolder.consumeFinishedPhase() }

    private val installedAppsFlow = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val permissionsFlow = MutableStateFlow(BlockerPermissionStatus())
    private val busySyncFlow = MutableStateFlow(false)
    private val statusMsgFlow = MutableStateFlow<String?>(null)

    private val _scratchpadRequest = MutableStateFlow<ScratchpadRequest?>(null)
    val scratchpadRequest: StateFlow<ScratchpadRequest?> = _scratchpadRequest

    private val _showDiagnostic = MutableStateFlow(false)
    val showDiagnostic: StateFlow<Boolean> = _showDiagnostic

    fun openDiagnostic() { _showDiagnostic.value = true }
    fun closeDiagnostic() { _showDiagnostic.value = false }

    fun clearAiCoach() { _aiCoachState.value = AiCoachUiState() }

    fun setGeminiApiKey(rawKey: String, testAfterSave: Boolean = false) {
        val clean = rawKey.trim()
        viewModelScope.launch {
            prefs.setGeminiApiKey(clean)
            if (clean.isBlank()) {
                _aiCoachState.value = AiCoachUiState()
                statusMsgFlow.value = "API Key Gemini dihapus. Mode offline Tier-1 tetap aktif 100%."
                return@launch
            }
            if (testAfterSave) {
                _aiCoachState.value = AiCoachUiState(isLoading = true, activeContext = "TEST")
                aiCoach.testConnection(clean)
                    .onSuccess { msg ->
                        _aiCoachState.value = AiCoachUiState(activeContext = "TEST", responseText = msg)
                        statusMsgFlow.value = "Gemini 2.5 Flash terhubung dan siap dipakai."
                    }
                    .onFailure { err ->
                        val msg = err.message ?: "Gagal menghubungi Gemini."
                        _aiCoachState.value = AiCoachUiState(activeContext = "TEST", errorMessage = msg)
                        statusMsgFlow.value = msg
                    }
            } else {
                statusMsgFlow.value = "API Key Gemini disimpan lokal di perangkat ini."
            }
        }
    }

    fun runAiCanvasAudit(
        problemPrompt: String,
        expectedAnswer: String?,
        solutionSteps: List<String>,
        userAnswer: String,
        ocrText: String,
        pngBytes: ByteArray?
    ) {
        val apiKey = uiState.value.settings.geminiApiKey
        viewModelScope.launch {
            _aiCoachState.value = AiCoachUiState(isLoading = true, activeContext = "CANVAS")
            aiCoach.auditCanvasHandwriting(
                apiKey = apiKey,
                problemPrompt = problemPrompt,
                expectedAnswer = expectedAnswer,
                solutionSteps = solutionSteps,
                userAnswer = userAnswer,
                ocrText = ocrText,
                pngBytes = pngBytes
            ).onSuccess { text ->
                _aiCoachState.value = AiCoachUiState(activeContext = "CANVAS", responseText = text)
            }.onFailure { err ->
                _aiCoachState.value = AiCoachUiState(activeContext = "CANVAS", errorMessage = err.message ?: "Gagal analisis Canvas.")
            }
        }
    }

    fun runAiWritingCritique(prompt: WritingPrompt, essay: String, eval: AcademicWritingEvaluation) {
        val apiKey = uiState.value.settings.geminiApiKey
        viewModelScope.launch {
            _aiCoachState.value = AiCoachUiState(isLoading = true, activeContext = "WRITING")
            aiCoach.critiqueWritingDeep(
                apiKey = apiKey,
                promptTitle = "${prompt.track} - ${prompt.label}",
                promptTask = prompt.prompt,
                essay = essay,
                localBand = eval.estimatedBand,
                localWeaknesses = eval.weakTagCodes
            ).onSuccess { text ->
                _aiCoachState.value = AiCoachUiState(activeContext = "WRITING", responseText = text)
            }.onFailure { err ->
                _aiCoachState.value = AiCoachUiState(activeContext = "WRITING", errorMessage = err.message ?: "Gagal bedah Writing.")
            }
        }
    }

    fun runAiSpeakingCritique(promptTitle: String, transcript: String, audit: SpeakingFullAudit) {
        val apiKey = uiState.value.settings.geminiApiKey
        val weakList = audit.subSkills.filter { it.status == "KURANG" }.joinToString(", ") { "${it.title} (${it.metricLabel})" }
        val dspSummary = "Band ~${audit.estimatedBand}, skor ${audit.overallScore}/100, sinyal ${audit.signalQuality}, kata transkrip ${audit.transcriptWordCount}, filler ${audit.detectedSpokenFillers.joinToString()}, kelemahan: ${weakList.ifBlank { audit.primaryWeaknessTag }}"
        viewModelScope.launch {
            _aiCoachState.value = AiCoachUiState(isLoading = true, activeContext = "SPEAKING")
            aiCoach.critiqueSpeakingDeep(
                apiKey = apiKey,
                promptTitle = promptTitle,
                transcript = transcript,
                dspSummary = dspSummary
            ).onSuccess { text ->
                _aiCoachState.value = AiCoachUiState(activeContext = "SPEAKING", responseText = text)
            }.onFailure { err ->
                _aiCoachState.value = AiCoachUiState(activeContext = "SPEAKING", errorMessage = err.message ?: "Gagal bedah Speaking.")
            }
        }
    }

    fun runAiSocraticHint(problem: PracticeProblem, userDraft: String, ocrText: String) {
        val apiKey = uiState.value.settings.geminiApiKey
        val levelLabel = MasteryLevel.fromLevel(problem.level).fullLabel
        viewModelScope.launch {
            _aiCoachState.value = AiCoachUiState(isLoading = true, activeContext = "HINT")
            aiCoach.explainSocraticHint(
                apiKey = apiKey,
                problemPrompt = problem.question,
                levelLabel = levelLabel,
                userDraft = userDraft,
                ocrText = ocrText
            ).onSuccess { text ->
                _aiCoachState.value = AiCoachUiState(activeContext = "HINT", responseText = text)
            }.onFailure { err ->
                _aiCoachState.value = AiCoachUiState(activeContext = "HINT", errorMessage = err.message ?: "Gagal meminta panduan Sokratik.")
            }
        }
    }

    fun completeDiagnosticPlacement(summary: DiagnosticResultSummary, onSaved: (() -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            // Replace prior diagnostic seeds cleanly on retake.
            // Never mutate MasteryNodeEntity on diagnostic probes so locked blocks (e.g. Blok 4) remain strictly 0% until unlocked & practiced.
            db.practiceAttemptDao().deleteDiagnosticSeeds()
            db.oralRecordingDao().deleteDiagnosticSeeds()
            summary.practiceSeeds.forEach { db.practiceAttemptDao().insert(it) }
            db.oralRecordingDao().insert(summary.oralSeed)
            ScratchpadDraftStore.clearAll()
            prefs.setDiagnosticCompleted(true)
            ScholarinWidgetUpdater.refreshAll(context)
            statusMsgFlow.value = "Peta awal BKT tersimpan: ${summary.startingFocusTitle}"
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                onSaved?.invoke()
            }
        }
    }

    fun resetAllLearningProgress(onDone: (() -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            db.practiceAttemptDao().deleteAll()
            db.oralRecordingDao().deleteAll()
            db.mockExamDao().deleteAll()
            db.focusSessionDao().deleteAll()
            db.masteryDao().resetAllProgress()
            prefs.setDiagnosticCompleted(false)
            prefs.savePronunciationDnaJson("{}")
            prefs.clearCompletedScheduleToday()
            runCatching {
                File(context.filesDir, "audio").listFiles()?.forEach { f ->
                    if (f.isFile) f.delete()
                }
            }
            ScratchpadDraftStore.clearAll()
            _lastPracticeEval.value = null
            _lastSpeakingAudit.value = null
            _lastLevelUpEvent.value = null
            _aiCoachState.value = AiCoachUiState()
            ScholarinWidgetUpdater.refreshAll(context)
            statusMsgFlow.value = "Seluruh progress belajar, sesi, DNA pengucapan & BKT direset ke 0%. Kamu bisa mulai ulang dari awal."
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                onDone?.invoke()
            }
        }
    }

    fun openScratchpad(
        prompt: String,
        problemKey: String = prompt,
        expectedAnswer: String? = null,
        solutionSteps: List<String> = emptyList(),
        typedUserAnswer: String? = null,
        onComplete: (ScratchpadAnalysisResult) -> Unit
    ) {
        _aiCoachState.value = AiCoachUiState()
        _scratchpadRequest.value = ScratchpadRequest(
            problemKey = problemKey,
            prompt = prompt,
            expectedAnswer = expectedAnswer,
            solutionSteps = solutionSteps,
            typedUserAnswer = typedUserAnswer,
            onComplete = onComplete
        )
    }

    fun closeScratchpad() {
        _aiCoachState.value = AiCoachUiState()
        _scratchpadRequest.value = null
    }

    private val externalStudyFlow = MutableStateFlow(ExternalStudySummary(0, 0, emptyList(), ""))

    // Only pass low-frequency isRecording boolean into coreFlow so 30Hz PCM waveform ticks
    // never recompute BKT, schedules, or scholarships every frame!
    private val recordingStateOnlyFlow = audioRecorder.meter
        .map { OralMeterState(isRecording = it.isRecording) }
        .distinctUntilChanged()

    // Decouple 1Hz timer remainingSeconds from domain recomputation so BKT/Weakness/Recursive/Widget
    // engines NEVER recompute every second while the timer is ticking!
    private val timerPhaseOnlyFlow = FocusTimerStateHolder.state
        .map { it.copy(remainingSeconds = 0) }
        .distinctUntilChanged()

    private val coreFlow = combine(
        prefs.settingsFlow,
        timerPhaseOnlyFlow,
        recordingStateOnlyFlow,
        db.scholarshipDao().observeAll(),
        db.documentDao().observeAll(),
        db.achievementDao().observeAll(),
        db.masteryDao().observeAll()
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        CoreBundle(
            settings = arr[0] as LockInSettings,
            timer = arr[1] as FocusTimerUiState,
            oralMeter = arr[2] as OralMeterState,
            scholarships = arr[3] as List<ScholarshipEntity>,
            documents = arr[4] as List<ScholarshipDocumentEntity>,
            achievements = arr[5] as List<AchievementEntity>,
            mastery = arr[6] as List<MasteryNodeEntity>
        )
    }

    private val secondaryFlow = combine(
        db.portfolioDao().observeAll(),
        db.scheduleDao().observeAll(),
        db.focusSessionDao().observeAll(),
        db.oralRecordingDao().observeAll(),
        db.practiceAttemptDao().observeAll(),
        db.blockerDao().observeRules(),
        db.blockerDao().observeAttempts(),
        db.mockExamDao().observeAll()
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        SecondaryBundle(
            projects = arr[0] as List<PortfolioProjectEntity>,
            schedules = arr[1] as List<StudyScheduleBlockEntity>,
            sessions = arr[2] as List<FocusSessionEntity>,
            recordings = arr[3] as List<OralDrillRecordingEntity>,
            attempts = arr[4] as List<PracticeAttemptEntity>,
            rules = arr[5] as List<BlockedAppRuleEntity>,
            blockedLogs = arr[6] as List<BlockedAttemptLogEntity>,
            mockExams = arr[7] as List<MockExamSessionEntity>
        )
    }

    private val baseDomainStateFlow = combine(
        coreFlow,
        secondaryFlow,
        installedAppsFlow,
        permissionsFlow,
        busySyncFlow,
        statusMsgFlow,
        externalStudyFlow
    ) { arr ->
        val core = arr[0] as CoreBundle
        val sec = arr[1] as SecondaryBundle
        @Suppress("UNCHECKED_CAST")
        val apps = arr[2] as List<InstalledAppInfo>
        val perms = arr[3] as BlockerPermissionStatus
        val syncing = arr[4] as Boolean
        val msg = arr[5] as String?
        val extStudy = arr[6] as ExternalStudySummary

        val now = System.currentTimeMillis()
        val adaptivePlan = AdaptiveLearningEngine.computePlan(
            nowEpoch = now,
            masteryNodes = core.mastery,
            practiceAttempts = sec.attempts,
            oralRecordings = sec.recordings,
            mextEnabled = core.settings.mextTrackEnabled,
            mockExamSessions = sec.mockExams
        )
        val weakness = WeaknessAndAdaptiveEngine.analyze(
            oralRecordings = sec.recordings,
            practiceAttempts = sec.attempts,
            masteryNodes = core.mastery,
            mockExamSessions = sec.mockExams,
            precomputedPlan = adaptivePlan
        )
        val patternProfile = PatternLearningEngine.computeAdaptiveProfile(sec.attempts, sec.recordings)
        val wibTodayDate = WibTimeConverter.toWibDate(now)
        val wibTodayDow = wibTodayDate.dayOfWeek.value
        val wibTomorrowDow = wibTodayDate.plusDays(1).dayOfWeek.value
        val todayExisting = sec.schedules.filter { it.dayOfWeek == wibTodayDow }
        val tomorrowExisting = sec.schedules.filter { it.dayOfWeek == wibTomorrowDow }
        val recommendedToday = DailySchedulePlanner.buildRecommendedDailyScheduleForDay(
            dayOfWeek = wibTodayDow,
            existingForDay = todayExisting,
            weaknessReport = weakness,
            adaptivePlan = adaptivePlan,
            diagnosticCompleted = core.settings.diagnosticCompleted
        )
        val recommendedTomorrow = DailySchedulePlanner.buildRecommendedDailyScheduleForDay(
            dayOfWeek = wibTomorrowDow,
            existingForDay = tomorrowExisting,
            weaknessReport = weakness,
            adaptivePlan = adaptivePlan,
            diagnosticCompleted = true
        )
        val evaluatedSch = DynamicProfileEvaluator.evaluateAll(
            nowEpoch = now,
            scholarships = core.scholarships,
            documents = core.documents,
            achievements = core.achievements,
            masteryNodes = core.mastery,
            settings = core.settings,
            adaptiveReadinessPercent = adaptivePlan.overallReadinessPercent
        )
        val recursiveProfile = RecursiveLearnerEngine.analyze(
            plan = adaptivePlan,
            evaluatedScholarships = evaluatedSch,
            practiceAttempts = sec.attempts,
            oralRecordings = sec.recordings,
            mockExamSessions = sec.mockExams
        )
        MainUiState(
            settings = core.settings,
            timer = core.timer,
            oralMeter = core.oralMeter,
            dynamicProfile = DynamicProfileEvaluator.buildProfile(core.documents, core.achievements, core.settings),
            scholarships = core.scholarships,
            evaluatedScholarships = evaluatedSch,
            documents = core.documents,
            achievements = core.achievements,
            masteryNodes = core.mastery,
            recommendedMaterials = RecommendationEngine.recommendMaterials(core.mastery, core.settings.mextTrackEnabled, adaptivePlan),
            projects = sec.projects,
            schedules = sec.schedules,
            sessions = sec.sessions,
            oralRecordings = sec.recordings,
            practiceAttempts = sec.attempts,
            blockerRules = sec.rules,
            blockedAttempts = sec.blockedLogs,
            mockExamSessions = sec.mockExams,
            nextAction = RecommendationEngine.recommendNextAction(
                nowEpoch = now,
                scholarships = core.scholarships,
                documents = core.documents,
                masteryNodes = core.mastery,
                projects = sec.projects,
                mextEnabled = core.settings.mextTrackEnabled,
                adaptivePlan = adaptivePlan,
                diagnosticCompleted = core.settings.diagnosticCompleted
            ),
            weaknessReport = weakness,
            adaptivePlan = adaptivePlan,
            recursiveProfile = recursiveProfile,
            patternProfile = patternProfile,
            recommendedTodaySchedule = recommendedToday,
            recommendedTomorrowSchedule = recommendedTomorrow,
            completedTodayScheduleIds = if (core.settings.completedScheduleDateWib == wibTodayDate.toString()) {
                core.settings.completedScheduleIdsCsv.split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()
            } else emptySet(),
            installedApps = apps,
            permissions = perms,
            studyBank = StudyBankEngine.snapshotForToday(core.settings, wibTodayDate.toString()),
            externalStudy = extStudy,
            pronunciationDna = runCatching {
                val raw = core.settings.pronunciationDnaJson
                if (raw.isBlank() || raw == "{}") PronunciationDnaState()
                else json.decodeFromString<PronunciationDnaState>(raw)
            }.getOrDefault(PronunciationDnaState()),
            isBusySyncing = syncing,
            statusMessage = msg
        )
    }.flowOn(Dispatchers.Default)

    // Cheap O(1) overlay of live 1Hz FocusTimer countdown without triggering domain engine recomputation
    val uiState: StateFlow<MainUiState> = combine(
        baseDomainStateFlow,
        FocusTimerStateHolder.state
    ) { base, liveTimer ->
        base.copy(timer = liveTimer)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MainUiState())

    init {
        refreshPermissionsAndApps()
        syncExternalStudyUsage(notifyIfEarned = false)
        checkForAppUpdate(silent = true)
    }

    fun onAppResumed() {
        refreshPermissionsAndApps()
        syncExternalStudyUsage(notifyIfEarned = true)
        val cur = _appUpdateState.value
        // Auto-resume APK installer cleanly ONLY after re-verifying SHA-256 on Dispatchers.IO and checking no active focus/audio session
        val live = uiState.value
        if (cur.needsInstallPermission && cur.verifiedApkPath != null && cur.availableUpdate != null &&
            appUpdateManager.canRequestPackageInstalls() && !live.timer.isRunning && !oralMeterFlow.value.isRecording
        ) {
            val info = cur.availableUpdate
            val path = cur.verifiedApkPath
            viewModelScope.launch {
                val verified = withContext(Dispatchers.IO) {
                    appUpdateManager.findVerifiedPendingApk(info, info.tagName, path)
                }
                if (verified != null) {
                    _appUpdateState.value = _appUpdateState.value.copy(
                        needsInstallPermission = false,
                        statusMessage = "Izin pemasangan aktif & SHA-256 valid. Membuka pemasang Android..."
                    )
                    appUpdateManager.launchApkInstaller(verified).onFailure { err ->
                        statusMsgFlow.value = err.message ?: "Gagal membuka pemasang APK."
                    }
                } else {
                    _appUpdateState.value = _appUpdateState.value.copy(
                        needsInstallPermission = false,
                        verifiedApkPath = null,
                        statusMessage = "Berkas APK cache tidak lolos cek SHA-256. Ketuk Unduh ulang."
                    )
                }
            }
        } else if (!cur.checking && !cur.downloading) {
            // Re-check GitHub Releases silently if > 6 hours since last check (catches any newly pushed tag!)
            val now = System.currentTimeMillis()
            if (now - cur.lastCheckedEpoch > 6L * 3600_000L) {
                checkForAppUpdate(silent = true)
            }
        }
    }

    fun checkForAppUpdate(silent: Boolean = false) {
        if (_appUpdateState.value.checking || _appUpdateState.value.downloading) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val curSettings = runCatching { prefs.getCurrentSettings() }.getOrNull()
            val hasPendingDownloadedApk = !curSettings?.pendingUpdateTag.isNullOrBlank() &&
                !curSettings?.pendingUpdateApkPath.isNullOrBlank()
            if (silent && !hasPendingDownloadedApk) {
                val lastPersistedCheck = curSettings?.lastUpdateCheckEpoch ?: 0L
                if (now - lastPersistedCheck < 6L * 3600_000L) {
                    return@launch
                }
            }
            _appUpdateState.value = _appUpdateState.value.copy(
                checking = true,
                statusMessage = if (silent) _appUpdateState.value.statusMessage else "Mengecek rilis terbaru di GitHub..."
            )
            appUpdateManager.checkLatestRelease()
                .onSuccess { info ->
                    // Stamp throttle ONLY on successful network check so offline checks never block for 6h!
                    runCatching { prefs.setLastUpdateCheckEpoch(now) }
                    if (info != null) {
                        val persistedApk = withContext(Dispatchers.IO) {
                            appUpdateManager.findVerifiedPendingApk(
                                info = info,
                                persistedTag = curSettings?.pendingUpdateTag.orEmpty(),
                                persistedPath = curSettings?.pendingUpdateApkPath.orEmpty()
                            )
                        }
                        val existingPath = persistedApk?.absolutePath
                        val canInstallNow = appUpdateManager.canRequestPackageInstalls()
                        _appUpdateState.value = _appUpdateState.value.copy(
                            checking = false,
                            availableUpdate = info,
                            verifiedApkPath = existingPath,
                            needsInstallPermission = existingPath != null && !canInstallNow,
                            lastCheckedEpoch = now,
                            statusMessage = "Versi baru ${info.tagName} tersedia."
                        )
                        // Auto-resume installer seamlessly after Android 11-15 process restart from granting Unknown Sources!
                        val liveNow = uiState.value
                        if (hasPendingDownloadedApk && persistedApk != null && canInstallNow &&
                            !liveNow.timer.isRunning && !oralMeterFlow.value.isRecording
                        ) {
                            _appUpdateState.value = _appUpdateState.value.copy(
                                statusMessage = "Izin aktif & SHA-256 valid. Melanjutkan pemasangan ${info.tagName}..."
                            )
                            appUpdateManager.launchApkInstaller(persistedApk).onFailure { err ->
                                statusMsgFlow.value = err.message ?: "Gagal membuka pemasang APK."
                            }
                        } else if (!silent) {
                            statusMsgFlow.value = "Update ${info.tagName} tersedia. Data dan progres BKT aman."
                        }
                    } else {
                        appUpdateManager.cleanupStaleCachedUpdates()
                        _appUpdateState.value = _appUpdateState.value.copy(
                            checking = false,
                            availableUpdate = null,
                            verifiedApkPath = null,
                            needsInstallPermission = false,
                            lastCheckedEpoch = now,
                            statusMessage = "Aplikasi sudah versi terbaru (v${com.lockin.app.BuildConfig.VERSION_NAME})."
                        )
                        if (!silent) {
                            statusMsgFlow.value = "Scholarin sudah versi terbaru (v${com.lockin.app.BuildConfig.VERSION_NAME})."
                        }
                    }
                }
                .onFailure { err ->
                    _appUpdateState.value = _appUpdateState.value.copy(
                        checking = false,
                        statusMessage = if (silent) _appUpdateState.value.statusMessage else (err.message ?: "Gagal mengecek update.")
                    )
                    if (!silent) {
                        statusMsgFlow.value = err.message ?: "Gagal mengecek update GitHub."
                    }
                }
        }
    }

    fun downloadAndInstallUpdate() {
        val currentState = _appUpdateState.value
        val info = currentState.availableUpdate ?: return
        if (currentState.downloading) return

        // Safety guard: never disrupt an active Pomodoro session or Speaking recording
        val live = uiState.value
        if (live.timer.isRunning || oralMeterFlow.value.isRecording) {
            val guardMsg = "Selesaikan atau jeda sesi fokus / rekaman suara dulu sebelum update agar progres tidak terganggu."
            _appUpdateState.value = currentState.copy(statusMessage = guardMsg)
            statusMsgFlow.value = guardMsg
            return
        }

        // Always re-verify cached APK SHA-256 on Dispatchers.IO before launching installer
        val cachedPath = currentState.verifiedApkPath
        if (!cachedPath.isNullOrBlank()) {
            viewModelScope.launch {
                val verified = withContext(Dispatchers.IO) {
                    appUpdateManager.findVerifiedPendingApk(info, info.tagName, cachedPath)
                }
                if (verified != null) {
                    if (!appUpdateManager.canRequestPackageInstalls()) {
                        _appUpdateState.value = _appUpdateState.value.copy(
                            needsInstallPermission = true,
                            statusMessage = "Aktifkan izin pasang aplikasi untuk Scholarin, lalu kembali ke aplikasi."
                        )
                        appUpdateManager.openInstallPermissionSettings()
                        return@launch
                    }
                    _appUpdateState.value = _appUpdateState.value.copy(
                        needsInstallPermission = false,
                        statusMessage = "SHA-256 valid. Membuka pemasang sistem Android (data & progres aman)..."
                    )
                    appUpdateManager.launchApkInstaller(verified).onFailure { err ->
                        statusMsgFlow.value = err.message ?: "Gagal membuka pemasang APK."
                    }
                    return@launch
                }
                _appUpdateState.value = _appUpdateState.value.copy(verifiedApkPath = null)
                downloadAndInstallUpdate()
            }
            return
        }

        viewModelScope.launch {
            _appUpdateState.value = currentState.copy(
                downloading = true,
                downloadProgress = 0,
                verifiedApkPath = null,
                needsInstallPermission = false,
                statusMessage = "Mengunduh ${info.tagName}, memverifikasi SHA-256 & mencadangkan data..."
            )
            appUpdateManager.downloadVerifyAndPrepareInstall(info) { pct ->
                _appUpdateState.value = _appUpdateState.value.copy(downloadProgress = pct)
            }.onSuccess { apkFile ->
                // Re-check active session guard before launching Android installer after download finishes
                if (FocusTimerStateHolder.state.value.isRunning || oralMeterFlow.value.isRecording) {
                    _appUpdateState.value = _appUpdateState.value.copy(
                        downloading = false,
                        downloadProgress = 100,
                        verifiedApkPath = apkFile.absolutePath,
                        needsInstallPermission = !appUpdateManager.canRequestPackageInstalls(),
                        statusMessage = "APK siap dipasang setelah sesi fokus/rekaman selesai."
                    )
                    return@onSuccess
                }
                if (!appUpdateManager.canRequestPackageInstalls()) {
                    _appUpdateState.value = _appUpdateState.value.copy(
                        downloading = false,
                        downloadProgress = 100,
                        verifiedApkPath = apkFile.absolutePath,
                        needsInstallPermission = true,
                        statusMessage = "APK terverifikasi & backup pra-update tersimpan. Izinkan pemasangan lalu kembali ke aplikasi."
                    )
                    statusMsgFlow.value = "Izinkan Scholarin memasang update, lalu kembali ke aplikasi."
                    appUpdateManager.openInstallPermissionSettings()
                } else {
                    _appUpdateState.value = _appUpdateState.value.copy(
                        downloading = false,
                        downloadProgress = 100,
                        verifiedApkPath = apkFile.absolutePath,
                        needsInstallPermission = false,
                        statusMessage = "SHA-256 cocok & backup aman. Membuka pemasang Android..."
                    )
                    appUpdateManager.launchApkInstaller(apkFile).onFailure { err ->
                        statusMsgFlow.value = err.message ?: "Gagal membuka pemasang APK."
                    }
                }
            }.onFailure { err ->
                val msg = err.message ?: "Unduhan update gagal."
                _appUpdateState.value = _appUpdateState.value.copy(
                    downloading = false,
                    downloadProgress = 0,
                    statusMessage = msg
                )
                statusMsgFlow.value = msg
            }
        }
    }

    fun openInstallPermissionSettings() {
        appUpdateManager.openInstallPermissionSettings()
    }

    fun clearStatusMessage() {
        statusMsgFlow.value = null
    }

    fun refreshPermissionsAndApps() {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { am?.canScheduleExactAlarms() ?: false }.getOrDefault(false)
        } else true
        permissionsFlow.value = BlockerPermissionStatus(
            usageAccess = UsageStatsQuotaTracker.hasUsageStatsPermission(context),
            accessibility = AppBlockerAccessibilityService.isAccessibilityEnabled(context),
            overlay = Settings.canDrawOverlays(context),
            exactAlarm = canExact
        )
        viewModelScope.launch(Dispatchers.IO) {
            installedAppsFlow.value = UsageStatsQuotaTracker.getLaunchableInstalledApps(context)
        }
    }

    fun syncExternalStudyUsage(notifyIfEarned: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!UsageStatsQuotaTracker.hasUsageStatsPermission(context)) return@launch
            val summary = runCatching { UsageStatsQuotaTracker.getTodayExternalStudySummary(context) }.getOrNull() ?: return@launch
            externalStudyFlow.value = summary
            // Avoid double-crediting Study Bank while an active Focus Timer is already earning minutes
            if (summary.totalCreditedMinutes > 0 && !FocusTimerStateHolder.state.value.isRunning) {
                val (deltaStudyMins, grantedBankSec) = prefs.syncExternalStudyUsage(
                    totalCreditedMinutes = summary.totalCreditedMinutes,
                    summaryText = summary.summaryText
                )
                if (deltaStudyMins > 0) {
                    ScholarinWidgetUpdater.refreshAll(context)
                }
                if (notifyIfEarned && deltaStudyMins >= 5 && grantedBankSec >= 60) {
                    statusMsgFlow.value = "Belajar eksternal terdeteksi (+${deltaStudyMins}m: ${summary.summaryText}) -> +${grantedBankSec / 60}m Dompet Sosmed!"
                }
            }
        }
    }

    fun setStudyBankConfig(
        enabled: Boolean? = null,
        dailyCapMinutes: Int? = null,
        minutesPerReward: Int? = null,
        quizRewardMinutes: Int? = null,
        mindfulPauseSeconds: Int? = null,
        blockYoutubeShorts: Boolean? = null,
        blockBrowserSocials: Boolean? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.setStudyBankConfig(
                enabled = enabled,
                dailyCapMinutes = dailyCapMinutes,
                minutesPerReward = minutesPerReward,
                quizRewardMinutes = quizRewardMinutes,
                mindfulPauseSeconds = mindfulPauseSeconds,
                blockYoutubeShorts = blockYoutubeShorts,
                blockBrowserSocials = blockBrowserSocials
            )
        }
    }

    fun earnPocketSprintReward(modeLabel: String, nodeId: String, summaryNote: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val grantedSec = prefs.creditStudyBankFromQuickQuiz()
            val now = System.currentTimeMillis()
            db.focusSessionDao().insert(
                FocusSessionEntity(
                    id = "pocket_${UUID.randomUUID().toString().take(8)}",
                    startedAtEpoch = now - 120_000L,
                    endedAtEpoch = now,
                    durationSeconds = 120,
                    category = if (nodeId.startsWith("eng_")) "ENGLISH" else "MATH",
                    linkedId = nodeId,
                    linkedTitle = "Mode Saku ($modeLabel): $summaryNote",
                    mode = "POCKET_SPRINT",
                    completed = true
                )
            )
            if (nodeId.isNotBlank()) {
                db.masteryDao().addMinutes(nodeId, 2)
            }
            ScholarinWidgetUpdater.refreshAll(context)
            val bonusText = if (grantedSec > 0) "+${grantedSec / 60}m masuk Dompet Sosmed!" else "Batas harian Dompet Sosmed sudah penuh, tapi progres & streak tercatat."
            statusMsgFlow.value = "Mode Saku ($modeLabel) selesai. $bonusText"
        }
    }

    fun startFocusSession(
        title: String,
        category: String,
        linkedId: String,
        mode: String,
        minutes: Int,
        blockApps: Boolean? = null
    ) {
        val isBreak = mode == "SHORT_BREAK" || mode == "LONG_BREAK"
        val curState = uiState.value
        val inStudySchedule = curState.settings.blockDuringSchedule &&
            AppBlockerRuleEvaluator.findActiveStudyBlock(
                curState.schedules,
                ZonedDateTime.now(WibTimeConverter.WIB_ZONE)
            ) != null
        // Never auto-latch ACTIVE_BLOCK_APPS just because timer started inside a schedule:
        // SCHEDULE_ACTIVE already locks during the schedule window and automatically unlocks when the schedule ends.
        val effectiveBlockApps = if (isBreak) false else (blockApps ?: false)

        FocusTimerForegroundService.start(context, title, category, linkedId, mode, minutes, effectiveBlockApps)
        refreshPermissionsAndApps()
        val perms = permissionsFlow.value
        statusMsgFlow.value = when {
            isBreak -> "Timer istirahat dimulai ($minutes menit). Aplikasi tidak diblokir."
            effectiveBlockApps && perms.accessibility && perms.overlay ->
                "Sesi fokus terkunci ($minutes menit): sosmed & game dikunci selama sesi ini."
            inStudySchedule && perms.accessibility && perms.overlay ->
                "Jam Belajar aktif ($minutes menit): sosmed terkunci selama jadwal belajar dan otomatis terbuka saat jam belajar selesai."
            !effectiveBlockApps && !inStudySchedule ->
                "Belajar Tambahan berjalan ($minutes menit). Di luar jam belajar, aplikasi tetap bebas."
            else ->
                "Timer Fokus berjalan. Aktifkan Izin Aksesibilitas & Overlay di App Blocker agar blokir jadwal berjalan."
        }
    }

    fun pauseOrResumeTimer() {
        val action = if (uiState.value.timer.isPaused) {
            FocusTimerForegroundService.ACTION_RESUME
        } else {
            FocusTimerForegroundService.ACTION_PAUSE
        }
        FocusTimerForegroundService.sendAction(context, action)
    }

    fun stopTimer() {
        FocusTimerForegroundService.sendAction(context, FocusTimerForegroundService.ACTION_STOP)
        viewModelScope.launch {
            prefs.setActiveTimerState(running = false)
        }
    }

    fun toggleManualShield(enabled: Boolean) {
        refreshPermissionsAndApps()
        viewModelScope.launch {
            prefs.setManualShield(enabled)
            val perms = permissionsFlow.value
            statusMsgFlow.value = when {
                !enabled -> "Focus Shield dimatikan."
                !perms.accessibility -> "Shield aktif, tetapi izin Aksesibilitas belum nyala. Aktifkan di App Blocker agar sosmed langsung terblokir."
                else -> "Focus Shield aktif: sosmed terblokir (WhatsApp, Gemini, ChatGPT, Chrome & YouTube tetap bisa dibuka)."
            }
        }
    }

    fun setStrictMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setStrictMode(enabled) }
    }

    fun setBlockDuringSchedule(enabled: Boolean) {
        viewModelScope.launch { prefs.setBlockDuringSchedule(enabled) }
    }

    fun setEnforceDailyQuota(enabled: Boolean) {
        viewModelScope.launch { prefs.setEnforceDailyQuota(enabled) }
    }

    fun setMextEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setMextEnabled(enabled) }
    }

    fun setDarkModeEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkModeEnabled(enabled) }
    }

    fun setMathSymbolMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setMathSymbolMode(enabled) }
    }

    fun saveBlockNotesMap(updatedMap: Map<String, List<com.lockin.app.domain.UserBlockNote>>) {
        viewModelScope.launch(Dispatchers.IO) {
            val encoded = runCatching { json.encodeToString(updatedMap) }.getOrDefault("{}")
            prefs.saveBlockNotesJson(encoded)
        }
    }

    fun toggleDocumentStatus(doc: ScholarshipDocumentEntity) {
        if (doc.localFileUri.isNullOrBlank()) {
            statusMsgFlow.value = "Unggah & verifikasi berkas asli dulu sebelum menandai siap/submitted."
            return
        }
        val next = if (doc.status == "READY") "SUBMITTED" else "READY"
        viewModelScope.launch(Dispatchers.IO) {
            db.documentDao().updateStatus(doc.id, next)
            ScholarinWidgetUpdater.refreshAll(context)
        }
    }

    fun verifyAndAttachDocument(doc: ScholarshipDocumentEntity, uri: Uri) {
        viewModelScope.launch {
            busySyncFlow.value = true
            val tempRes = pdfManager.copyUriToTempFile(doc.id, uri)
            if (tempRes.isFailure) {
                busySyncFlow.value = false
                statusMsgFlow.value = tempRes.exceptionOrNull()?.message ?: "Gagal membaca berkas."
                return@launch
            }
            val tmpFile = tempRes.getOrThrow()
            val v = UploadVerificationEngine.verifyFileOnDevice(context, tmpFile, doc.category, doc.title)
            if (!v.accepted) {
                tmpFile.delete()
                busySyncFlow.value = false
                statusMsgFlow.value = "Ditolak: ${v.reason}"
                return@launch
            }
            val existingDup = db.documentDao().findByHash(v.sha256)
            if (existingDup != null && existingDup.id != doc.id) {
                tmpFile.delete()
                busySyncFlow.value = false
                statusMsgFlow.value = "Ditolak: File duplikat dengan '${existingDup.title}'."
                return@launch
            }

            val saved = pdfManager.promoteTempToVault(tmpFile, doc.id)
            db.documentDao().upsert(
                doc.copy(
                    localFileUri = saved.absolutePath,
                    fileHashSha256 = v.sha256,
                    status = "READY",
                    verificationNote = v.reason,
                    extractedScore = v.extractedScore
                )
            )
            busySyncFlow.value = false
            ScholarinWidgetUpdater.refreshAll(context)
            statusMsgFlow.value = "Terverifikasi & tersimpan: ${v.reason}"
        }
    }

    fun verifyAndUploadAchievement(category: String, title: String, uri: Uri) {
        viewModelScope.launch {
            busySyncFlow.value = true
            val id = "ach_${UUID.randomUUID().toString().take(8)}"
            val tempRes = pdfManager.copyUriToTempFile(id, uri)
            if (tempRes.isFailure) {
                busySyncFlow.value = false
                statusMsgFlow.value = tempRes.exceptionOrNull()?.message ?: "Gagal membaca berkas."
                return@launch
            }
            val tmpFile = tempRes.getOrThrow()
            val v = UploadVerificationEngine.verifyFileOnDevice(context, tmpFile, category, title)
            if (!v.accepted) {
                tmpFile.delete()
                busySyncFlow.value = false
                statusMsgFlow.value = "Sertifikat ditolak: ${v.reason}"
                return@launch
            }
            val dup = db.achievementDao().findByHash(v.sha256)
            if (dup != null) {
                tmpFile.delete()
                busySyncFlow.value = false
                statusMsgFlow.value = "Ditolak: Sertifikat yang sama sudah pernah diunggah ('${dup.title}')."
                return@launch
            }

            val saved = pdfManager.promoteTempToVault(tmpFile, id)
            db.achievementDao().insert(
                AchievementEntity(
                    id = id,
                    category = category,
                    title = title.trim().ifBlank { category },
                    extractedScore = v.extractedScore ?: 0.0,
                    verifiedPoints = v.verifiedPoints,
                    fileUri = saved.absolutePath,
                    fileHashSha256 = v.sha256,
                    verificationSummary = v.reason,
                    createdAtEpoch = System.currentTimeMillis()
                )
            )
            busySyncFlow.value = false
            ScholarinWidgetUpdater.refreshAll(context)
            statusMsgFlow.value = "${v.reason} Kriteria beasiswa diperbarui otomatis."
        }
    }

    fun deleteAchievement(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.achievementDao().getById(id)
            db.achievementDao().deleteById(id)
            if (existing != null && existing.fileUri.isNotBlank()) {
                runCatching { File(existing.fileUri).delete() }
            }
            ScholarinWidgetUpdater.refreshAll(context)
        }
    }

    fun syncGitHub(username: String, token: String) {
        viewModelScope.launch {
            busySyncFlow.value = true
            val res = githubSync.syncUserRepos(username, token)
            res.onSuccess { r ->
                prefs.saveGitHubSync(
                    username = r.username,
                    token = token,
                    techRepoCount = r.verifiedTechRepoCount,
                    totalStars = r.totalStars,
                    summary = r.summary,
                    syncEpoch = System.currentTimeMillis()
                )
                statusMsgFlow.value = "GitHub tersinkron: ${r.summary}"
            }.onFailure { err ->
                statusMsgFlow.value = err.message ?: "Gagal sinkron GitHub"
            }
            busySyncFlow.value = false
        }
    }

    fun syncScholarshipFeed(feedUrl: String) {
        viewModelScope.launch {
            busySyncFlow.value = true
            val current = db.scholarshipDao().getAllOnce()
            val (res, upserts) = feedUpdater.syncFeedAndPortals(current, feedUrl)
            if (upserts.isNotEmpty()) {
                db.scholarshipDao().upsertAll(upserts)
            }
            prefs.saveFeedSync(feedUrl, res.statusText, System.currentTimeMillis())
            ScholarinWidgetUpdater.refreshAll(context)
            busySyncFlow.value = false
            statusMsgFlow.value = res.statusText
        }
    }

    fun downloadScholarshipGuideline(scholarship: ScholarshipEntity) {
        if (scholarship.guidelinePdfUrl.isBlank()) {
            statusMsgFlow.value = "Link PDF langsung belum tersedia; gunakan tombol Portal Resmi."
            return
        }
        viewModelScope.launch {
            statusMsgFlow.value = "Mengunduh dokumen resmi..."
            pdfManager.downloadGuidelinePdf(scholarship.id, scholarship.guidelinePdfUrl)
                .onSuccess { path ->
                    db.scholarshipDao().updateGuidelinePath(scholarship.id, path)
                    statusMsgFlow.value = "PDF resmi tersimpan offline."
                }
                .onFailure {
                    statusMsgFlow.value = it.message ?: "Gagal unduh PDF"
                }
        }
    }

    fun toggleScholarshipStage(scholarship: ScholarshipEntity, stageOrder: Int) {
        val stages = runCatching {
            json.decodeFromString<List<ScholarshipStage>>(scholarship.stagesJson)
        }.getOrDefault(emptyList())
        val updated = stages.map {
            if (it.order == stageOrder) it.copy(completed = !it.completed) else it
        }
        viewModelScope.launch(Dispatchers.IO) {
            db.scholarshipDao().updateStages(scholarship.id, json.encodeToString(updated))
            ScholarinWidgetUpdater.refreshAll(context)
        }
    }

    fun clearLevelUpEvent() {
        _lastLevelUpEvent.value = null
    }

    fun notifyMessage(message: String) {
        statusMsgFlow.value = message
    }

    fun refreshAllWidgets() {
        ScholarinWidgetUpdater.refreshAll(context)
        statusMsgFlow.value = "Semua widget Layar Utama disegarkan."
    }

    fun pinWidgetToHomeScreen(providerClass: Class<out android.appwidget.AppWidgetProvider>, label: String) {
        val ok = ScholarinWidgetUpdater.requestPinWidget(context, providerClass)
        statusMsgFlow.value = if (ok) {
            "Konfirmasi pemasangan $label dibuka oleh launcher."
        } else {
            "Launcher HP ini perlu pemasangan manual: tahan area kosong Layar Utama -> Widget -> Scholarin."
        }
    }

    fun submitPracticeAnswer(
        problem: PracticeProblem,
        userAnswer: String,
        durationSeconds: Int = 30,
        canvasAnalysis: ScratchpadAnalysisResult? = null,
        confidence: LearnerConfidence = LearnerConfidence.CONFIDENT,
        hintsUsed: Int = 0,
        workingNotes: String = ""
    ): Boolean {
        val snapshotState = uiState.value
        val eval = AnswerEvaluator.evaluate(
            problem = problem,
            userAnswer = userAnswer,
            durationSeconds = durationSeconds,
            canvasErases = canvasAnalysis?.erasesCount ?: 0,
            confidence = confidence,
            hintsUsed = hintsUsed,
            canvasCandidateAnswer = canvasAnalysis?.candidateAnswer,
            canvasStepsCount = canvasAnalysis?.detectedStepsCount ?: 0,
            workingNotes = workingNotes,
            historicalErrorCounts = snapshotState.recursiveProfile.historicalErrorCounts,
            problemLevel = problem.level
        )
        _lastPracticeEval.value = eval
        _lastLevelUpEvent.value = null
        val correct = eval.isCorrect
        val errTag = eval.errorTag
        val tip = if (!correct) {
            eval.diagnosticFeedback
        } else {
            canvasAnalysis?.workflowFeedback?.takeIf { it.isNotBlank() } ?: eval.diagnosticFeedback
        }

        val prevPlan = snapshotState.adaptivePlan
        val prevSkill = prevPlan.skillStates.firstOrNull { it.nodeId == problem.nodeId }
        val prevUnlockedBlocks = prevPlan.skillStates.filter { it.prerequisitesMet }.map { it.nodeId }.toSet()
        val nowEpoch = System.currentTimeMillis()
        val metaNote = buildList {
            canvasAnalysis?.recognizedText?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (eval.confidenceQuad.isNotBlank()) add("QUAD:${eval.confidenceQuad}")
            if (hintsUsed > 0) add("HINTS:$hintsUsed")
        }.joinToString(" | ")
        val newAttempt = PracticeAttemptEntity(
            id = "att_${UUID.randomUUID().toString().take(8)}",
            nodeId = problem.nodeId,
            topicLabel = problem.topicLabel,
            difficulty = MasteryLevel.fromLevel(problem.level).code,
            isCorrect = correct,
            durationSeconds = durationSeconds.coerceAtLeast(1),
            errorTag = errTag,
            scratchpadStrokes = canvasAnalysis?.strokesCount ?: 0,
            scratchpadErases = canvasAnalysis?.erasesCount ?: 0,
            detectedStepsCount = canvasAnalysis?.detectedStepsCount ?: 0,
            recognizedWorkflowNote = metaNote,
            coachingTip = tip,
            createdAtEpoch = nowEpoch
        )

        viewModelScope.launch(Dispatchers.IO) {
            db.practiceAttemptDao().insert(newAttempt)
            var updatedNodes = snapshotState.masteryNodes
            if (correct) {
                val node = db.masteryDao().getById(problem.nodeId)
                if (node != null) {
                    val nextCount = node.completedProblems + 1
                    val nextStage = when {
                        node.stage == "PROVEN" -> "PROVEN"
                        nextCount >= node.targetProblems -> "PRACTICED"
                        else -> "LEARNED"
                    }
                    val updatedNode = node.copy(completedProblems = nextCount, stage = nextStage)
                    db.masteryDao().update(updatedNode)
                    updatedNodes = updatedNodes.map { if (it.id == updatedNode.id) updatedNode else it }
                }
                prefs.creditStudyBankFromQuickQuiz()
            }

            // Detect deterministic level-up or new curriculum block unlock right after attempt
            val nextPlan = AdaptiveLearningEngine.computePlan(
                nowEpoch = nowEpoch,
                masteryNodes = updatedNodes,
                practiceAttempts = snapshotState.practiceAttempts + newAttempt,
                oralRecordings = snapshotState.oralRecordings,
                mextEnabled = snapshotState.settings.mextTrackEnabled,
                mockExamSessions = snapshotState.mockExamSessions
            )
            val nextSkill = nextPlan.skillStates.firstOrNull { it.nodeId == problem.nodeId }
            val newlyUnlockedBlock = nextPlan.skillStates.firstOrNull {
                it.prerequisitesMet && it.nodeId !in prevUnlockedBlocks
            }

            when {
                newlyUnlockedBlock != null -> {
                    val msg = "Naik Blok! ${newlyUnlockedBlock.title} resmi terbuka."
                    _lastLevelUpEvent.value = LevelUpEvent(
                        title = "Blok Baru Terbuka!",
                        detail = "${newlyUnlockedBlock.title} kini siap dilatih mulai dari Lv 1 (Fondasi). Kamu juga sudah membuka Lv ${nextSkill?.unlockedLevel ?: 3} di blok ini.",
                        unlockedNodeId = newlyUnlockedBlock.nodeId,
                        unlockedLevel = nextSkill?.unlockedLevel
                    )
                    triggerCelebration(
                        title = "Blok Baru Terbuka!",
                        subtitle = "${newlyUnlockedBlock.title} siap kamu kuasai dari Lv 1.",
                        badgeText = "Naik Blok",
                        isGrand = true
                    )
                    statusMsgFlow.value = msg
                }
                prevSkill != null && nextSkill != null && !prevSkill.readyForPromotionExam && nextSkill.readyForPromotionExam -> {
                    val targetLvl = nextSkill.pendingExamTargetLevel ?: 2
                    val minPct = nextSkill.pendingExamPassPercent
                    val examName = if (targetLvl == 3) "Ujian Kenaikan Blok & Lv 3" else "Ujian Kenaikan Lv $targetLvl"
                    _lastLevelUpEvent.value = LevelUpEvent(
                        title = "Siap $examName!",
                        detail = "Prasyarat latihan selesai. Lulus $examName (minimal $minPct% dari 10-12 soal variasi) untuk resmi naik tingkatan!",
                        unlockedNodeId = nextSkill.nodeId,
                        unlockedLevel = targetLvl
                    )
                    statusMsgFlow.value = "Siap $examName (min $minPct%)!"
                }
                prevSkill != null && nextSkill != null && nextSkill.unlockedLevel > prevSkill.unlockedLevel -> {
                    val newLvl = MasteryLevel.fromLevel(nextSkill.unlockedLevel)
                    val msg = "Naik Level! ${newLvl.fullLabel} terbuka untuk ${nextSkill.title}."
                    _lastLevelUpEvent.value = LevelUpEvent(
                        title = "Naik ke ${newLvl.fullLabel}!",
                        detail = "Kamu menuntaskan level sebelumnya dengan konsisten. Soal ${newLvl.fullLabel} kini aktif di ${nextSkill.title}.",
                        unlockedNodeId = nextSkill.nodeId,
                        unlockedLevel = newLvl.level
                    )
                    triggerCelebration(
                        title = "Naik ke ${newLvl.fullLabel}!",
                        subtitle = nextSkill.title,
                        badgeText = "Level Up",
                        isGrand = true
                    )
                    statusMsgFlow.value = msg
                }
                nextSkill?.remedialModeActive == true && !correct -> {
                    statusMsgFlow.value = "Mode Remedial aktif: kuatkan 2 soal pondasi dulu sebelum lanjut ke Lv ${nextSkill.unlockedLevel}."
                }
            }
            ScholarinWidgetUpdater.refreshAll(context)
        }
        statusMsgFlow.value = if (correct) {
            "Benar (${durationSeconds}d): ${eval.diagnosticFeedback}"
        } else {
            eval.diagnosticFeedback
        }
        return correct
    }

    fun submitMockExamReport(report: MockExamForensicReport) {
        val now = System.currentTimeMillis()
        val breakdownText = report.topicBreakdown.entries.joinToString(" | ") { (nid, pair) ->
            "$nid:${pair.first}/${pair.second}"
        }
        val sessionEntity = MockExamSessionEntity(
            id = "mock_${UUID.randomUUID().toString().take(8)}",
            blueprintId = report.blueprint.id,
            scholarshipId = report.blueprint.scholarshipId,
            title = report.blueprint.title,
            totalQuestions = report.totalQuestions,
            correctCount = report.correctCount,
            scorePercent = report.scorePercent,
            durationSeconds = report.totalDurationSeconds,
            verdict = report.verdict,
            fatalErrorsSummary = report.fatalErrorPatterns.joinToString(", "),
            topicBreakdownJson = breakdownText,
            createdAtEpoch = now
        )
        viewModelScope.launch(Dispatchers.IO) {
            db.mockExamDao().insert(sessionEntity)
            // Feed unlocked Mock Exam answers back into BKT + Error DNA, while isolating locked Blok 2..8 as DIAGNOSTIC so locks never leak!
            val unlockedSet = uiState.value.adaptivePlan.skillStates
                .filter { it.prerequisitesMet }
                .map { it.nodeId }
                .toSet()
            val mockAttempts = report.records.mapIndexed { idx, rec ->
                val isUnlocked = rec.nodeId in unlockedSet
                PracticeAttemptEntity(
                    id = "mockatt_${sessionEntity.id}_$idx",
                    nodeId = rec.nodeId,
                    topicLabel = "[MOCK ${report.blueprint.shortBadge}] ${rec.topicLabel}",
                    difficulty = if (isUnlocked) MasteryLevel.fromLevel(rec.targetLevel).code else "DIAGNOSTIC",
                    isCorrect = rec.evaluation.isCorrect,
                    durationSeconds = rec.durationSeconds.coerceAtLeast(1),
                    errorTag = rec.evaluation.errorTag,
                    recognizedWorkflowNote = "MOCK:${report.blueprint.id} | QUAD:${rec.evaluation.confidenceQuad}",
                    coachingTip = rec.evaluation.diagnosticFeedback,
                    createdAtEpoch = now + idx
                )
            }
            db.practiceAttemptDao().upsertAll(mockAttempts)
            report.records.filter { it.evaluation.isCorrect && it.nodeId in unlockedSet }.groupBy { it.nodeId }.forEach { (nid, list) ->
                db.masteryDao().addProblems(nid, list.size)
            }
            if (PromotionExamEngine.isPromotionBlueprint(report.blueprint.id) &&
                report.scorePercent >= report.blueprint.passPercent &&
                report.verdict != "BELUM_LULUS"
            ) {
                val parsed = PromotionExamEngine.parsePromotionBlueprint(report.blueprint.id)
                if (parsed != null) {
                    val (nodeId, tgtLvl) = parsed
                    if (tgtLvl >= 3) {
                        db.masteryDao().getById(nodeId)?.let { curNode ->
                            db.masteryDao().update(curNode.copy(stage = "PROVEN", proofNote = "Lulus Ujian Kenaikan Lv $tgtLvl (${report.scorePercent}%)"))
                        }
                    }
                    val title = if (tgtLvl == 3) "Lulus Ujian Kenaikan Blok!" else "Lulus Ujian Kenaikan Lv $tgtLvl!"
                    _lastLevelUpEvent.value = LevelUpEvent(
                        title = title,
                        detail = "Skor ${report.scorePercent}% >= ${report.blueprint.passPercent}% (${PromotionExamEngine.buildDifficultySummary(report)}). Tingkatan baru resmi terbuka!",
                        unlockedNodeId = nodeId,
                        unlockedLevel = tgtLvl
                    )
                }
            }
            ScholarinWidgetUpdater.refreshAll(context)
        }
        statusMsgFlow.value = if (PromotionExamEngine.isPromotionBlueprint(report.blueprint.id)) {
            if (report.scorePercent >= report.blueprint.passPercent) {
                "LULUS ${report.blueprint.shortBadge}: ${report.scorePercent}% (>= ${report.blueprint.passPercent}%)! Tingkatan baru resmi terbuka."
            } else {
                "BELUM LULUS ${report.blueprint.shortBadge}: ${report.scorePercent}% (butuh >= ${report.blueprint.passPercent}%). Tinjau bedah soal lalu ulangi."
            }
        } else {
            "Mock ${report.blueprint.shortBadge} tersimpan: ${report.scorePercent}% (${com.lockin.app.domain.HumanLabelMapper.examVerdictLabel(report.verdict)})"
        }
    }

    fun submitAcademicWriting(
        prompt: WritingPrompt,
        rawText: String,
        durationSeconds: Int
    ): AcademicWritingEvaluation {
        val isZeroStart = uiState.value.practiceAttempts.none {
            it.nodeId in setOf("eng_academic_writing", "eng_writing_academic") &&
                it.difficulty != "DIAGNOSTIC" &&
                !PatternLearningEngine.isChunkOrStageAttempt(it)
        }
        val eval = AcademicWritingEvaluator.evaluate(prompt, rawText, isZeroStart)
        val chunkBreakdown = PatternLearningEngine.evaluateFullEssayChunkBreakdown(prompt, rawText)
        val patSummary = chunkBreakdown.joinToString("||") { it.telemetryTag }
        if (eval.wordCount > 0) {
            viewModelScope.launch(Dispatchers.IO) {
                db.practiceAttemptDao().insert(
                    PracticeAttemptEntity(
                        id = "wr_${UUID.randomUUID().toString().take(8)}",
                        nodeId = "eng_academic_writing",
                        topicLabel = prompt.label,
                        difficulty = prompt.track,
                        isCorrect = eval.passedTarget,
                        durationSeconds = durationSeconds.coerceAtLeast(10),
                        errorTag = eval.primaryWeaknessTag.ifBlank { "BAND_${eval.estimatedBand}" },
                        scratchpadStrokes = eval.overallScore,
                        scratchpadErases = eval.informalFlags.size,
                        detectedStepsCount = eval.paragraphCount,
                        recognizedWorkflowNote = "${eval.wordCount} kata | Band ~${eval.estimatedBand} | ${eval.weakTagCodes.joinToString(",")} || $patSummary",
                        coachingTip = eval.revisionActions.firstOrNull().orEmpty(),
                        createdAtEpoch = System.currentTimeMillis()
                    )
                )
                val mins = (durationSeconds / 60).coerceAtLeast(1)
                db.masteryDao().addMinutes("eng_academic_writing", mins)
                if (eval.passedTarget) {
                    db.masteryDao().addProblems("eng_academic_writing", 1)
                }
                ScholarinWidgetUpdater.refreshAll(context)
            }
            val weakestPara = chunkBreakdown.minByOrNull { it.scorePercent }
            val extra = weakestPara?.takeIf { !it.passed }?.let { " · Bagian terlemah: ${it.chunkTitle.substringBefore(":")} (${it.scorePercent}%)." }.orEmpty()
            statusMsgFlow.value = "Writing dievaluasi: ~Band ${eval.estimatedBand} (${eval.wordCount} kata)$extra"
        } else {
            statusMsgFlow.value = "Tulis minimal beberapa kalimat dulu sebelum memeriksa."
        }
        return eval
    }

    fun submitWritingChunk(
        prompt: WritingPrompt,
        chunk: PatternChunkBlueprint,
        draft: String,
        durationSeconds: Int
    ): PatternChunkEvaluation {
        val ev = PatternLearningEngine.evaluateWritingChunk(prompt, chunk, draft)
        if (ev.wordCount > 0) {
            viewModelScope.launch(Dispatchers.IO) {
                db.practiceAttemptDao().insert(
                    PracticeAttemptEntity(
                        id = "wrchk_${UUID.randomUUID().toString().take(8)}",
                        nodeId = "eng_academic_writing",
                        topicLabel = "[${chunk.shortLabel}] ${prompt.label}",
                        difficulty = "${prompt.track}_CHUNK",
                        isCorrect = ev.passed,
                        durationSeconds = durationSeconds.coerceAtLeast(10),
                        errorTag = ev.weakestSlot?.slotId?.uppercase() ?: "PAT_SOLID",
                        scratchpadStrokes = ev.scorePercent,
                        scratchpadErases = 0,
                        detectedStepsCount = ev.slotChecks.count { it.passed },
                        recognizedWorkflowNote = ev.telemetryTag,
                        coachingTip = ev.specificRecommendation,
                        createdAtEpoch = System.currentTimeMillis()
                    )
                )
                db.masteryDao().addMinutes("eng_academic_writing", (durationSeconds / 60).coerceAtLeast(1))
                if (ev.passed) prefs.creditStudyBankFromQuickQuiz()
                ScholarinWidgetUpdater.refreshAll(context)
            }
            statusMsgFlow.value = if (ev.passed) {
                "${chunk.shortLabel} LULUS (${ev.scorePercent}%)! Lanjut ke bagian berikutnya."
            } else {
                "${chunk.shortLabel} (${ev.scorePercent}%): perbaiki slot '${ev.weakestSlot?.label ?: "pola"}'."
            }
        } else {
            statusMsgFlow.value = "Tulis minimal 1-2 kalimat sesuai Kartu Pola dulu."
        }
        return ev
    }

    fun submitSpeakingChunk(
        chunk: PatternChunkBlueprint,
        promptText: String,
        transcript: String,
        dsp: OralDspMetrics? = null
    ): PatternChunkEvaluation {
        val ev = PatternLearningEngine.evaluateSpeakingChunk(chunk, promptText, transcript, dsp)
        if (ev.wordCount > 0 || (dsp?.speechDetected == true)) {
            viewModelScope.launch(Dispatchers.IO) {
                val targetNode = if (chunk.trackKey == "ORAL_MATH") "eng_oral_math" else "eng_interview_academic"
                db.practiceAttemptDao().insert(
                    PracticeAttemptEntity(
                        id = "spchk_${UUID.randomUUID().toString().take(8)}",
                        nodeId = targetNode,
                        topicLabel = "[${chunk.shortLabel}] ${promptText.take(40)}",
                        difficulty = "${chunk.trackKey}_CHUNK",
                        isCorrect = ev.passed,
                        durationSeconds = (dsp?.activeSpeechSeconds?.toInt() ?: 15).coerceAtLeast(5),
                        errorTag = ev.weakestSlot?.slotId?.uppercase() ?: "PAT_SOLID",
                        scratchpadStrokes = ev.scorePercent,
                        scratchpadErases = 0,
                        detectedStepsCount = ev.slotChecks.count { it.passed },
                        recognizedWorkflowNote = ev.telemetryTag,
                        coachingTip = ev.specificRecommendation,
                        createdAtEpoch = System.currentTimeMillis()
                    )
                )
                db.masteryDao().addMinutes(targetNode, 2)
                if (ev.passed) prefs.creditStudyBankFromQuickQuiz()
                ScholarinWidgetUpdater.refreshAll(context)
            }
            statusMsgFlow.value = if (ev.passed) {
                "Speaking ${chunk.shortLabel} LULUS (${ev.scorePercent}%)!"
            } else {
                "Speaking ${chunk.shortLabel} (${ev.scorePercent}%): ${ev.weakestSlot?.label ?: "perbaiki struktur"}."
            }
        } else {
            statusMsgFlow.value = "Rekam suara atau aktifkan Transkrip/tulis ucapanmu dulu."
        }
        return ev
    }

    fun recordStemStageCheckpoint(
        nodeId: String,
        topicLabel: String,
        checkpoint: StemMicroCheckpoint,
        passed: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val score = if (passed) 95 else 25
            db.practiceAttemptDao().insert(
                PracticeAttemptEntity(
                    id = "stchk_${UUID.randomUUID().toString().take(8)}",
                    nodeId = nodeId,
                    topicLabel = "[${checkpoint.title}] $topicLabel",
                    difficulty = "PAT_STAGE",
                    isCorrect = passed,
                    durationSeconds = 8,
                    errorTag = if (passed) "PAT_SOLID" else "KONSEP_DASAR",
                    recognizedWorkflowNote = "PAT_ID=${checkpoint.chunkId};PAT_MODE=CHUNK;PAT_SCORE=$score;PAT_SLOTS=stage_${checkpoint.stageNumber}:${if (passed) 1 else 0}",
                    coachingTip = if (passed) checkpoint.whyCorrect else checkpoint.whyTrapFails,
                    createdAtEpoch = System.currentTimeMillis()
                )
            )
        }
    }

    fun triggerPushReminderTest() {
        val nextBlock = uiState.value.recommendedTodaySchedule.firstOrNull()
        val nearest = uiState.value.evaluatedScholarships.firstOrNull()
        val intent = android.content.Intent(context, com.lockin.app.service.ScheduleReminderReceiver::class.java).apply {
            putExtra("title", nextBlock?.title ?: nearest?.scholarship?.name ?: "Scholarin Focus")
            putExtra("category", nextBlock?.category ?: "WIB")
            putExtra("duration", nextBlock?.durationMinutes ?: 45)
            putExtra("reqCode", 4099)
        }
        context.sendBroadcast(intent)
        statusMsgFlow.value = "Notifikasi pengingat jadwal WIB dikirim."
    }

    fun cycleMasteryStage(node: MasteryNodeEntity, proofNote: String = node.proofNote) {
        val skill = uiState.value.adaptivePlan.skillStates.firstOrNull { it.nodeId == node.id }
        if (skill != null && !skill.prerequisitesMet) {
            statusMsgFlow.value = "Blok masih terkunci. ${skill.nextLevelRequirementText}."
            return
        }
        val canMarkProven = skill == null || skill.unlockedLevel >= 3
        val next = when (node.stage) {
            "UNSTARTED" -> "LEARNED"
            "LEARNED" -> "PRACTICED"
            "PRACTICED" -> if (canMarkProven) "PROVEN" else "UNSTARTED"
            else -> "UNSTARTED"
        }
        if (node.stage == "PRACTICED" && !canMarkProven) {
            statusMsgFlow.value = "Status PROVEN terbuka otomatis setelah kamu menuntaskan Lv 1 dan Lv 2 di blok ini."
        }
        viewModelScope.launch(Dispatchers.IO) {
            db.masteryDao().update(node.copy(stage = next, proofNote = proofNote))
        }
    }

    fun toggleProjectMilestone(project: PortfolioProjectEntity, index: Int) {
        val milestones = runCatching {
            json.decodeFromString<List<ProjectMilestone>>(project.milestonesJson)
        }.getOrDefault(emptyList())
        val updated = milestones.mapIndexed { i, m -> if (i == index) m.copy(done = !m.done) else m }
        val status = when {
            updated.isNotEmpty() && updated.all { it.done } -> "SHIPPED"
            updated.any { it.done } -> "ACTIVE"
            else -> project.status
        }
        viewModelScope.launch(Dispatchers.IO) {
            db.portfolioDao().upsert(project.copy(milestonesJson = json.encodeToString(updated), status = status))
        }
    }

    fun addPortfolioProject(title: String, domain: String, hookNote: String) {
        val milestones = listOf(
            ProjectMilestone("Desain arsitektur & setup repository GitHub", false),
            ProjectMilestone("Implementasi inti & uji metrik", false),
            ProjectMilestone("Dokumentasi README + demo video 60 detik", false)
        )
        viewModelScope.launch(Dispatchers.IO) {
            db.portfolioDao().upsert(
                PortfolioProjectEntity(
                    id = "proj_${UUID.randomUUID().toString().take(8)}",
                    title = title.trim(),
                    domain = domain,
                    status = "ACTIVE",
                    repoUrl = "",
                    milestonesJson = json.encodeToString(milestones),
                    essayHookNote = hookNote.trim()
                )
            )
        }
    }

    fun toggleScheduleBlock(block: StudyScheduleBlockEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.scheduleDao().upsert(block.copy(isEnabled = !block.isEnabled))
            ScheduleAlarmScheduler.scheduleAll(context, db.scheduleDao().getAllOnce())
        }
    }

    fun addScheduleBlock(
        dayOfWeek: Int,
        hour: Int,
        minute: Int,
        durationMinutes: Int,
        category: String,
        title: String,
        autoBlock: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            db.scheduleDao().upsert(
                StudyScheduleBlockEntity(
                    id = "sch_${UUID.randomUUID().toString().take(8)}",
                    dayOfWeek = dayOfWeek,
                    startMinuteOfDay = hour * 60 + minute,
                    durationMinutes = durationMinutes,
                    category = category,
                    linkedId = "",
                    title = title.trim(),
                    autoBlockApps = autoBlock,
                    reminderMinutesBefore = 10,
                    isEnabled = true
                )
            )
            ScheduleAlarmScheduler.scheduleAll(context, db.scheduleDao().getAllOnce())
        }
    }

    fun deleteScheduleBlock(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            ScheduleAlarmScheduler.cancelAlarmForBlock(context, id)
            db.scheduleDao().deleteById(id)
            ScheduleAlarmScheduler.scheduleAll(context, db.scheduleDao().getAllOnce())
        }
    }

    fun toggleScheduleAutoBlock(block: StudyScheduleBlockEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.scheduleDao().upsert(block.copy(autoBlockApps = !block.autoBlockApps))
            statusMsgFlow.value = if (!block.autoBlockApps) {
                "Auto-blokir sosmed aktif untuk slot '${block.title}'."
            } else {
                "Auto-blokir dimatikan untuk slot '${block.title}'."
            }
        }
    }

    fun saveScheduleTimesForDay(
        dayOfWeek: Int,
        updatedBlocks: List<StudyScheduleBlockEntity>,
        markPlannedDateIso: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            // Preserve each existing DB row's original linkedId/title/category/autoBlockApps so prerequisite-gated
            // display copies NEVER permanently overwrite Tue-Sun curriculum rows or manual Blokir OFF toggles!
            val existingById = db.scheduleDao().getAllOnce().associateBy { it.id }
            val persistable = updatedBlocks
                .filter { it.category != "DIAGNOSTIC" }
                .map { draft ->
                    val orig = existingById[draft.id]
                    if (orig != null) {
                        orig.copy(
                            dayOfWeek = dayOfWeek,
                            startMinuteOfDay = draft.startMinuteOfDay,
                            durationMinutes = draft.durationMinutes,
                            isEnabled = draft.isEnabled
                        )
                    } else {
                        draft.copy(dayOfWeek = dayOfWeek, autoBlockApps = draft.isEnabled && draft.category != "ADMIN")
                    }
                }
            if (persistable.isNotEmpty()) {
                db.scheduleDao().upsertAll(persistable)
            }
            if (!markPlannedDateIso.isNullOrBlank()) {
                prefs.setLastPlannedDateWib(markPlannedDateIso)
            }
            ScheduleAlarmScheduler.scheduleAll(context, db.scheduleDao().getAllOnce())
            ScholarinWidgetUpdater.refreshAll(context)
            statusMsgFlow.value = "Jam belajar tersimpan & alarm WIB diperbarui."
        }
    }

    fun toggleBlockedApp(packageName: String, label: String, currentlyBlocked: Boolean, limitMinutes: Int = 15) {
        if (packageName in AppBlockerRuleEvaluator.PERMANENT_WHITELIST) return
        viewModelScope.launch(Dispatchers.IO) {
            db.blockerDao().upsertRule(
                BlockedAppRuleEntity(
                    packageName = packageName,
                    appLabel = label,
                    category = "SOCIAL",
                    isBlocked = !currentlyBlocked,
                    dailyLimitMinutes = limitMinutes,
                    isWhitelistedLocked = false
                )
            )
        }
    }

    fun updateAppDailyLimit(rule: BlockedAppRuleEntity, limitMinutes: Int) {
        if (rule.isWhitelistedLocked) return
        viewModelScope.launch(Dispatchers.IO) {
            db.blockerDao().upsertRule(rule.copy(dailyLimitMinutes = limitMinutes))
        }
    }

    fun blockAllDetectedSocialAndGames() {
        val detected = installedAppsFlow.value
        viewModelScope.launch(Dispatchers.IO) {
            for (app in detected) {
                if (app.packageName in AppBlockerRuleEvaluator.PERMANENT_WHITELIST) continue
                if (app.isLikelySocialOrGame) {
                    db.blockerDao().upsertRule(
                        BlockedAppRuleEntity(
                            packageName = app.packageName,
                            appLabel = app.label,
                            category = "SOCIAL",
                            isBlocked = true,
                            dailyLimitMinutes = 15,
                            isWhitelistedLocked = false
                        )
                    )
                }
            }
            statusMsgFlow.value = "Semua aplikasi sosmed & game terdeteksi telah diblokir."
        }
    }

    fun startEnglishTranscript(biasingWords: List<String> = emptyList()) {
        if (oralMeterFlow.value.isRecording) {
            statusMsgFlow.value = "Selesaikan rekaman audio dulu sebelum mengaktifkan Transkrip ASR agar mikrofon tidak bentrok."
            return
        }
        ttsSpeaker.stop()
        speechTranscriber.startListening(biasingWords)
    }

    fun speakPronunciationModel(text: String, slow: Boolean) {
        speechTranscriber.stopListening()
        if (oralMeterFlow.value.isRecording) return
        ttsSpeaker.speak(text, rate = if (slow) 0.74f else 0.98f)
    }

    fun stopPronunciationModel() {
        ttsSpeaker.stop()
    }

    fun recordPronunciationAttempt(
        sentence: PronunciationSentence,
        alignment: LiveAlignmentResult,
        result: PronunciationSentenceResult
    ) {
        val now = System.currentTimeMillis()
        val currentDna = uiState.value.pronunciationDna
        val onCooldown = PronunciationStudioEngine.isRewardOnCooldown(currentDna, sentence.id, now)
        val baselineIelts = uiState.value.dynamicProfile.verifiedIelts
        val (nextDna, promoted) = PronunciationStudioEngine.mergeAttemptIntoDna(
            current = currentDna,
            sentence = sentence,
            alignment = alignment,
            result = result,
            baselineIelts = baselineIelts,
            nowEpoch = now
        )
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                prefs.savePronunciationDnaJson(json.encodeToString(nextDna))
            }
            val targetNode = if (sentence.track == PronunciationTrack.ORAL_MATH) "eng_oral_math" else "eng_interview_academic"
            if (result.passed && !onCooldown) {
                db.masteryDao().addMinutes(targetNode, 2)
                val granted = prefs.creditStudyBankFromQuickQuiz()
                db.focusSessionDao().insert(
                    FocusSessionEntity(
                        id = "pron_${UUID.randomUUID().toString().take(8)}",
                        startedAtEpoch = now - 90_000L,
                        endedAtEpoch = now,
                        durationSeconds = 90,
                        category = "ENGLISH",
                        linkedId = targetNode,
                        linkedTitle = "Latihan Ucap ${sentence.level.shortLabel}: ${sentence.stepTag}",
                        mode = "PRONUNCIATION",
                        completed = true
                    )
                )
                ScholarinWidgetUpdater.refreshAll(context)
                val promoText = promoted?.let { " Naik ke ${it.shortLabel} (${it.bandRange})!" }.orEmpty()
                if (promoted != null) {
                    triggerCelebration(
                        title = "Naik ke ${promoted.shortLabel}!",
                        subtitle = "Level Pronunciation ${promoted.bandRange} kini terbuka.",
                        badgeText = "Band Up",
                        isGrand = true
                    )
                }
                val bonus = if (granted >= 60) " (+${granted / 60}m Dompet Sosmed)" else ""
                statusMsgFlow.value = "Pengucapan lulus ${result.overallScore}%!$promoText$bonus"
            } else if (result.passed) {
                statusMsgFlow.value = "Pengucapan lulus ${result.overallScore}%! Coba 'Variasi Baru' untuk klaim menit tambahan."
            } else {
                statusMsgFlow.value = "Pengucapan ${result.overallScore}%: ketuk kata merah/oranye untuk dengar 0.75x & ulangi."
            }
        }
    }

    fun stopEnglishTranscript() {
        speechTranscriber.stopListening()
    }

    fun updateManualTranscript(text: String) {
        speechTranscriber.setManualTranscript(text)
    }

    fun clearEnglishTranscript() {
        speechTranscriber.clear()
    }

    fun startOralRecording(): String? {
        ttsSpeaker.stop()
        speechTranscriber.stopListening()
        return runCatching { audioRecorder.startRecording() }
            .onFailure { statusMsgFlow.value = it.message ?: "Izin mikrofon diperlukan untuk Speaking Lab." }
            .getOrNull()
    }

    fun discardOralRecording() {
        audioRecorder.discardRecording()
    }

    fun stopAndSaveOralRecording(
        promptTitle: String,
        promptType: String,
        notes: String,
        transcript: String = speechTranscriber.state.value.finalTranscript,
        expectedNumericAnswer: Double? = null,
        solutionSteps: List<String> = emptyList(),
        activeChunk: PatternChunkBlueprint? = null,
        onChunkEvaluated: ((PatternChunkEvaluation) -> Unit)? = null
    ) {
        viewModelScope.launch {
            busySyncFlow.value = true
            val res = audioRecorder.stopRecording()
            if (res == null) {
                busySyncFlow.value = false
                return@launch
            }
            if (!res.speechDetected) {
                File(res.filePath).delete()
                busySyncFlow.value = false
                statusMsgFlow.value = "Suara tidak terdeteksi (${res.avgRmsDb.toInt()} dB). Dekatkan mikrofon lalu rekam ulang."
                return@launch
            }
            val audit = SpeakingEvaluationEngine.evaluate(
                dsp = res.dspMetrics,
                promptText = promptTitle,
                transcript = transcript,
                durationSeconds = res.durationSeconds,
                expectedNumericAnswer = expectedNumericAnswer,
                solutionSteps = solutionSteps
            )
            _lastSpeakingAudit.value = audit
            val chunkEval = activeChunk?.let { ch ->
                PatternLearningEngine.evaluateSpeakingChunk(
                    chunk = ch,
                    promptText = promptTitle,
                    transcript = transcript,
                    dsp = res.dspMetrics
                )
            }
            val combinedNotes = if (chunkEval != null) "$notes | ${chunkEval.telemetryTag}" else notes
            val effectiveRating = if (res.suggestedRating == "SMOOTH" && audit.overallScore < 68) "NEEDS_POLISH" else res.suggestedRating
            kotlinx.coroutines.withContext(Dispatchers.IO) {
                db.oralRecordingDao().insert(
                    OralDrillRecordingEntity(
                        id = UUID.randomUUID().toString(),
                        promptTitle = promptTitle,
                        promptType = promptType,
                        filePath = res.filePath,
                        durationSeconds = res.durationSeconds,
                        pausesOver5Sec = res.pausesOver5Sec,
                        longestPauseSec = res.longestPauseSec,
                        avgRmsDb = res.avgRmsDb,
                        voicedRatio = res.voicedRatio,
                        speechRateSps = res.speechRateSps,
                        pitchVarianceHz = res.pitchVarianceHz,
                        structureScore = res.structureScore,
                        weaknessTags = res.weaknessTags,
                        coachingAdvice = audit.summaryAdvice,
                        selfRating = effectiveRating,
                        createdAtEpoch = System.currentTimeMillis(),
                        notes = combinedNotes,
                        overallScore = audit.overallScore,
                        estimatedBand = audit.estimatedBand.toString(),
                        fillerStretchCount = res.dspMetrics.fillerStretchCount,
                        stumbleCount = res.dspMetrics.stumbleCount,
                        transcript = transcript.trim(),
                        primaryWeaknessTag = audit.primaryWeaknessTag
                    )
                )
                val targetId = if (promptType == "ORAL_MATH") "eng_oral_math" else "eng_interview_academic"
                db.masteryDao().addMinutes(targetId, (res.durationSeconds / 60).coerceAtLeast(1))
                if (audit.overallScore >= 68 && res.pausesOver5Sec == 0) {
                    db.masteryDao().addProblems(targetId, 1)
                }
                if (audit.overallScore >= 65 || chunkEval?.passed == true) {
                    prefs.creditStudyBankFromQuickQuiz()
                }
            }
            if (chunkEval != null) {
                onChunkEvaluated?.invoke(chunkEval)
            }
            // Clear transcript after saving so it never leaks into the next prompt
            speechTranscriber.clear()
            ScholarinWidgetUpdater.refreshAll(context)
            busySyncFlow.value = false
            statusMsgFlow.value = if (chunkEval != null) {
                "Speaking ${activeChunk.shortLabel} (${chunkEval.scorePercent}%) + DSP (~Band ${audit.estimatedBand}) tersimpan!"
            } else {
                "Speaking diaudit (~Band ${audit.estimatedBand} | ${audit.overallScore}/100): ${audit.summaryAdvice}"
            }
        }
    }

    fun playOralRecording(path: String, onDone: () -> Unit) {
        if (path.isBlank() || !File(path).exists()) {
            statusMsgFlow.value = "Berkas audio rekaman tidak ditemukan di perangkat ini."
            onDone()
            return
        }
        audioRecorder.play(path, onDone)
    }

    fun stopOralPlayback() {
        audioRecorder.stopPlayback()
    }

    fun deleteOralRecording(rec: OralDrillRecordingEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            audioRecorder.stopPlayback()
            db.oralRecordingDao().deleteById(rec.id)
            runCatching { File(rec.filePath).delete() }
        }
    }

    fun exportBackupJson() {
        viewModelScope.launch(Dispatchers.IO) {
            val outDir = File(context.filesDir, "docs").apply { mkdirs() }
            val outFile = File(outDir, "lockin_backup.json")
            val snapshot = backupManager.buildSnapshot()
            outFile.writeText(json.encodeToString(snapshot))
            prefs.saveBackupStatus(snapshot.exportedAtEpoch, "Cadangan lokal (${backupManager.countRecords(snapshot)} item)")
            pdfManager.openFileExternally(outFile.absolutePath)
        }
    }

    fun signInWithGoogleAccount(email: String, displayName: String, provider: String) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            statusMsgFlow.value = "Email Google tidak valid."
            return
        }
        viewModelScope.launch {
            prefs.saveGoogleAccount(
                email = cleanEmail,
                displayName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") },
                provider = provider
            )
            statusMsgFlow.value = "Akun Google terhubung: $cleanEmail"
        }
    }

    fun signOutGoogleAccount() {
        viewModelScope.launch {
            prefs.clearGoogleAccount()
            statusMsgFlow.value = "Akun Google dilepas."
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            busySyncFlow.value = true
            backupManager.exportFullSnapshotToUri(uri)
                .onSuccess { res ->
                    statusMsgFlow.value = "${res.summary}."
                }
                .onFailure { err ->
                    statusMsgFlow.value = err.message ?: "Gagal menyimpan cadangan."
                }
            busySyncFlow.value = false
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            busySyncFlow.value = true
            backupManager.restoreFullSnapshotFromUri(uri)
                .onSuccess { res ->
                    ScheduleAlarmScheduler.scheduleAll(context, db.scheduleDao().getAllOnce())
                    statusMsgFlow.value = "${res.summary}."
                }
                .onFailure { err ->
                    statusMsgFlow.value = err.message ?: "File cadangan tidak valid."
                }
            busySyncFlow.value = false
        }
    }

    fun computeStreakDays(sessions: List<FocusSessionEntity>): Int {
        val snap = uiState.value
        return com.lockin.app.domain.WidgetDataAggregator.computeUnifiedStreakDays(
            nowEpoch = System.currentTimeMillis(),
            sessions = sessions,
            attempts = snap.practiceAttempts,
            oralRecordings = snap.oralRecordings,
            externalStudyMinutesToday = snap.externalStudy.totalCreditedMinutes
        )
    }

    override fun onCleared() {
        ttsSpeaker.shutdown()
        audioRecorder.stopPlayback()
        speechTranscriber.stopListening()
        if (audioRecorder.meter.value.isRecording) {
            audioRecorder.discardRecording()
        }
        super.onCleared()
    }
}
