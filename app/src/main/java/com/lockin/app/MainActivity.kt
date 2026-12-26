package com.lockin.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lockin.app.domain.AcademicWritingEvaluator
import com.lockin.app.ui.components.PocketSprintDialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lockin.app.ui.FocusNavigationRequest
import com.lockin.app.ui.MainViewModel
import com.lockin.app.widget.WidgetIntentExtras
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.lockin.app.ui.components.DiagnosticPlacementDialog
import com.lockin.app.ui.components.EmilEaseOut
import com.lockin.app.ui.components.FloatingNavPill
import com.lockin.app.ui.components.ScratchpadCanvasDialog
import com.lockin.app.ui.focus.FocusScreen
import com.lockin.app.ui.mastery.MasteryScreen
import com.lockin.app.ui.recap.BlockerSettingsScreen
import com.lockin.app.ui.recap.RecapScreen
import com.lockin.app.ui.scholarships.ScholarshipsScreen
import com.lockin.app.ui.theme.LockInColors
import com.lockin.app.ui.theme.LockInTheme
import com.lockin.app.ui.today.TodayScreen
import org.koin.androidx.compose.koinViewModel

private data class WidgetDeepLink(
    val tab: Int,
    val focusSubTab: Int? = null,
    val nodeId: String? = null,
    val problemSeed: Long? = null,
    val problemLevel: Int? = null,
    val openCanvas: Boolean = false,
    val openPocketSprint: Boolean = false,
    val quickSprintMinutes: Int = 0,
    val nonce: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {
    private val pendingWidgetLink = MutableStateFlow<WidgetDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dispatchWidgetIntent(intent)
        setContent {
            val vm: MainViewModel = koinViewModel()
            LockInTheme {
                val view = LocalView.current
                val topBarArgb = Color(0xFFF7F8F3).toArgb()
                val bottomBarArgb = Color(0xFFE9EDE4).toArgb()
                SideEffect {
                    @Suppress("DEPRECATION")
                    window.statusBarColor = topBarArgb
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = bottomBarArgb
                    val ctrl = WindowCompat.getInsetsController(window, view)
                    ctrl.isAppearanceLightStatusBars = true
                    ctrl.isAppearanceLightNavigationBars = true
                }
                LockInRoot(
                    vm = vm,
                    widgetDeepLinkFlow = pendingWidgetLink,
                    onConsumeWidgetLink = { pendingWidgetLink.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchWidgetIntent(intent)
    }

    private fun dispatchWidgetIntent(incoming: Intent?) {
        if (incoming == null || !incoming.hasExtra(WidgetIntentExtras.EXTRA_TAB)) return
        val tab = incoming.getIntExtra(WidgetIntentExtras.EXTRA_TAB, 0).coerceIn(0, 4)
        val subTab = if (incoming.hasExtra(WidgetIntentExtras.EXTRA_FOCUS_SUBTAB)) {
            incoming.getIntExtra(WidgetIntentExtras.EXTRA_FOCUS_SUBTAB, 0).coerceIn(0, 3)
        } else null
        val nodeId = incoming.getStringExtra(WidgetIntentExtras.EXTRA_NODE_ID)
        val problemSeed = if (incoming.hasExtra(WidgetIntentExtras.EXTRA_PROBLEM_SEED)) {
            incoming.getLongExtra(WidgetIntentExtras.EXTRA_PROBLEM_SEED, 0L)
        } else null
        val problemLevel = if (incoming.hasExtra(WidgetIntentExtras.EXTRA_PROBLEM_LEVEL)) {
            incoming.getIntExtra(WidgetIntentExtras.EXTRA_PROBLEM_LEVEL, 1).coerceIn(1, 4)
        } else null
        val openCanvas = incoming.getBooleanExtra(WidgetIntentExtras.EXTRA_OPEN_CANVAS, false)
        val openPocket = incoming.getBooleanExtra(WidgetIntentExtras.EXTRA_OPEN_POCKET_SPRINT, false)
        val quickSprintMin = incoming.getIntExtra(WidgetIntentExtras.EXTRA_START_QUICK_SPRINT_MIN, 0)
        pendingWidgetLink.value = WidgetDeepLink(
            tab = tab,
            focusSubTab = subTab,
            nodeId = nodeId,
            problemSeed = problemSeed,
            problemLevel = problemLevel,
            openCanvas = openCanvas,
            openPocketSprint = openPocket,
            quickSprintMinutes = quickSprintMin
        )
        incoming.removeExtra(WidgetIntentExtras.EXTRA_TAB)
        incoming.removeExtra(WidgetIntentExtras.EXTRA_FOCUS_SUBTAB)
        incoming.removeExtra(WidgetIntentExtras.EXTRA_NODE_ID)
        incoming.removeExtra(WidgetIntentExtras.EXTRA_PROBLEM_SEED)
        incoming.removeExtra(WidgetIntentExtras.EXTRA_PROBLEM_LEVEL)
        incoming.removeExtra(WidgetIntentExtras.EXTRA_OPEN_CANVAS)
        incoming.removeExtra(WidgetIntentExtras.EXTRA_OPEN_POCKET_SPRINT)
        incoming.removeExtra(WidgetIntentExtras.EXTRA_START_QUICK_SPRINT_MIN)
    }
}

@Composable
private fun LockInRoot(
    vm: MainViewModel = koinViewModel(),
    widgetDeepLinkFlow: StateFlow<WidgetDeepLink?>,
    onConsumeWidgetLink: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by vm.uiState.collectAsStateWithLifecycle()
    val scratchpadReq by vm.scratchpadRequest.collectAsStateWithLifecycle()
    val aiCoachState by vm.aiCoachState.collectAsStateWithLifecycle()
    val showDiagnostic by vm.showDiagnostic.collectAsStateWithLifecycle()
    val widgetLink by widgetDeepLinkFlow.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var openBlockerDirectly by rememberSaveable { mutableIntStateOf(0) }
    var showPocketSprint by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val tabStateHolder = rememberSaveableStateHolder()

    LaunchedEffect(widgetLink?.nonce) {
        val link = widgetLink ?: return@LaunchedEffect
        vm.closeScratchpad()
        vm.closeDiagnostic()
        openBlockerDirectly = 0
        selectedTab = link.tab
        if (link.openPocketSprint) {
            showPocketSprint = true
        }
        if (link.quickSprintMinutes > 0) {
            val topNode = state.adaptivePlan.topFocusNode
            vm.startFocusSession(
                title = "Sprint Kilat ${link.quickSprintMinutes}m (+Dompet Sosmed)",
                category = topNode?.pillar ?: "MATH",
                linkedId = topNode?.nodeId ?: "math_b1_algebra",
                mode = "DEEP_WORK",
                minutes = link.quickSprintMinutes,
                blockApps = true
            )
            vm.requestFocusNavigation(FocusNavigationRequest(subTab = 0))
            selectedTab = 1
        }
        if (link.tab == 1 && link.focusSubTab != null) {
            vm.requestFocusNavigation(
                FocusNavigationRequest(
                    subTab = link.focusSubTab,
                    nodeId = link.nodeId,
                    problemSeed = link.problemSeed,
                    problemLevel = link.problemLevel,
                    openCanvas = link.openCanvas
                )
            )
        }
        onConsumeWidgetLink()
    }

    // Refresh permissions, auto-resume verified APK install after Settings return, and check new GitHub tags
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Pressing system Back on secondary tabs returns smoothly to Today instead of killing the app
    BackHandler(enabled = openBlockerDirectly == 0 && selectedTab != 0 && !showDiagnostic && scratchpadReq == null) {
        selectedTab = 0
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusMessage()
        }
    }

    val navItems = listOf(
        "Today" to R.drawable.ic_calendar,
        "Focus" to R.drawable.ic_timer,
        "Mastery" to R.drawable.ic_atom,
        "Beasiswa" to R.drawable.ic_graduation,
        "Recap" to R.drawable.ic_chart
    )
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val ambientGlowColor by animateColorAsState(
        targetValue = when {
            state.timer.isRunning && state.timer.mode == "SHORT_BREAK" -> LockInColors.ShortBreak
            state.timer.isRunning && state.timer.mode == "LONG_BREAK" -> LockInColors.LongBreak
            selectedTab == 3 -> LockInColors.LongBreak
            else -> LockInColors.Accent
        },
        animationSpec = tween(550),
        label = "rootAmbientGlow"
    )

    AnimatedContent(
        targetState = openBlockerDirectly == 1,
        transitionSpec = {
            if (targetState) {
                (slideInHorizontally(tween(220, easing = EmilEaseOut)) { it / 3 } + fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(tween(160, easing = EmilEaseOut)) { -it / 6 } + fadeOut(tween(130)))
            } else {
                (slideInHorizontally(tween(200, easing = EmilEaseOut)) { -it / 6 } + fadeIn(tween(160))) togetherWith
                    (slideOutHorizontally(tween(180, easing = EmilEaseOut)) { it / 3 } + fadeOut(tween(130)))
            }
        },
        label = "blockerPushTransition"
    ) { showingBlocker ->
        if (showingBlocker) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFF7F8F3), Color(0xFFF1F4EC), Color(0xFFE9EDE4))
                        )
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                BlockerSettingsScreen(
                    state = state,
                    vm = vm,
                    onBack = { openBlockerDirectly = 0 }
                )
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(16.dp),
                        containerColor = LockInColors.Ink,
                        contentColor = LockInColors.SurfacePure,
                        actionColor = Color(0xFF7BA190)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFF7F8F3), Color(0xFFF1F4EC), Color(0xFFE9EDE4))
                        )
                    )
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(ambientGlowColor.copy(alpha = 0.085f), Color.Transparent),
                                center = Offset(size.width * 0.5f, -size.height * 0.04f),
                                radius = size.width * 0.92f
                            ),
                            radius = size.width * 0.92f,
                            center = Offset(size.width * 0.5f, -size.height * 0.04f)
                        )
                    }
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                ) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            val forward = targetState > initialState
                            val enterX = if (forward) 36 else -36
                            val exitX = if (forward) -22 else 22
                            (slideInHorizontally(tween(185, easing = EmilEaseOut)) { enterX } +
                                fadeIn(tween(175, easing = EmilEaseOut)) +
                                scaleIn(initialScale = 0.988f, animationSpec = tween(185, easing = EmilEaseOut))) togetherWith
                                (slideOutHorizontally(tween(115, easing = EmilEaseOut)) { exitX } +
                                    fadeOut(tween(105, easing = EmilEaseOut)))
                        },
                        label = "mainTabTransition"
                    ) { tab ->
                        tabStateHolder.SaveableStateProvider(key = tab) {
                            when (tab) {
                                0 -> TodayScreen(
                                    state = state,
                                    vm = vm,
                                    onNavigateToFocus = { selectedTab = 1 },
                                    onNavigateToBlocker = { openBlockerDirectly = 1 },
                                    onNavigateToScholarships = { selectedTab = 3 },
                                    onOpenPocketSprint = { showPocketSprint = true }
                                )
                                1 -> FocusScreen(state = state, vm = vm)
                                2 -> MasteryScreen(state = state, vm = vm, onNavigateToFocus = { selectedTab = 1 })
                                3 -> ScholarshipsScreen(state = state, vm = vm, onNavigateToFocus = { selectedTab = 1 })
                                4 -> RecapScreen(state = state, vm = vm, onOpenBlocker = { openBlockerDirectly = 1 })
                            }
                        }
                    }
                }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .padding(bottom = if (imeVisible) 16.dp else 92.dp, start = 16.dp, end = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(16.dp),
                containerColor = LockInColors.Ink,
                contentColor = LockInColors.SurfacePure,
                actionColor = Color(0xFF7BA190)
            )
        }

        // Hide floating dock while soft keyboard is open so IME never lifts nav bar over input fields
        AnimatedVisibility(
            visible = !imeVisible,
            enter = fadeIn(tween(140)) + slideInVertically { it / 2 },
            exit = fadeOut(tween(100)) + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.22f to Color(0xFFE9EDE4).copy(alpha = 0.65f),
                            0.50f to Color(0xFFE9EDE4).copy(alpha = 0.96f),
                            0.72f to Color(0xFFE9EDE4),
                            1.0f to Color(0xFFE9EDE4)
                        )
                    )
                    .padding(top = 24.dp)
            ) {
                FloatingNavPill(
                    items = navItems,
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }
        }

        scratchpadReq?.let { req ->
            ScratchpadCanvasDialog(
                problemPrompt = req.prompt,
                problemKey = req.problemKey,
                expectedAnswer = req.expectedAnswer,
                solutionSteps = req.solutionSteps,
                typedUserAnswer = req.typedUserAnswer,
                aiCoachState = aiCoachState,
                hasAiKey = state.settings.geminiApiKey.isNotBlank(),
                onRequestAiAudit = { res ->
                    vm.runAiCanvasAudit(
                        problemPrompt = req.prompt,
                        expectedAnswer = req.expectedAnswer,
                        solutionSteps = req.solutionSteps,
                        userAnswer = req.typedUserAnswer?.takeIf { it.isNotBlank() } ?: res.candidateAnswer.orEmpty(),
                        ocrText = res.recognizedText,
                        pngBytes = res.renderedPngBytes
                    )
                },
                onDismiss = { vm.closeScratchpad() },
                onAnalysisComplete = req.onComplete
            )
        }

        if (showPocketSprint) {
            val topFocus = state.adaptivePlan.topFocusNode
            val topStem = if (topFocus != null && topFocus.prerequisitesMet && topFocus.pillar in setOf("MATH", "PHYSICS")) {
                topFocus
            } else {
                state.adaptivePlan.skillStates.firstOrNull {
                    it.prerequisitesMet && it.pillar in setOf("MATH", "PHYSICS")
                }
            }
            PocketSprintDialog(
                targetNodeId = topStem?.nodeId ?: "math_b1_algebra",
                targetLevel = (topStem?.recommendedLevel ?: 1).coerceIn(1, 4),
                symbolMode = state.settings.mathSymbolMode,
                bankSnapshot = state.studyBank,
                onEarnPocketReward = { modeLabel, nid, note ->
                    vm.earnPocketSprintReward(modeLabel, nid, note)
                },
                onRecordStemStage = { nid, topic, checkpoint, ok ->
                    vm.recordStemStageCheckpoint(nid, topic, checkpoint, ok)
                },
                onSubmitWritingChunk = { chunk, promptId, draft ->
                    val prompt = AcademicWritingEvaluator.promptsForTrack("IELTS_TASK2")
                        .firstOrNull { it.id == promptId }
                        ?: AcademicWritingEvaluator.promptsForTrack("IELTS_TASK2").first()
                    vm.submitWritingChunk(prompt, chunk, draft, 45)
                },
                onDismiss = { showPocketSprint = false }
            )
        }

        if (showDiagnostic) {
            DiagnosticPlacementDialog(
                onDismiss = { vm.closeDiagnostic() },
                onCompleted = { summary ->
                    // Await Room + prefs commit, then return cleanly to Today so updated Hero/Kesiapan/Jadwal show immediately
                    vm.completeDiagnosticPlacement(summary) {
                        selectedTab = 0
                    }
                }
            )
        }

                val celebration by vm.celebrationEvent.collectAsStateWithLifecycle()
                com.lockin.app.ui.components.ScholarinConfettiOverlay(
                    trigger = celebration,
                    onDismiss = { vm.dismissCelebration() }
                )
            }
        }
    }
}
