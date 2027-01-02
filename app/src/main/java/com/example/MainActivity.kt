package com.example

import com.example.review.InAppReviewAndShareManager

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.system.DynamicShortcutsHelper
import com.example.system.InAppUpdateManager
import com.example.ui.components.PlayVitalsBottomNavBar
import com.example.ui.components.PlayVitalsNavRail
import com.example.ui.components.RateShareDialog
import com.example.ui.components.TopLevelDestination
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.ActiveScreen
import com.example.viewmodel.PlayVitalsViewModel
import com.example.viewmodel.ReactionState

class MainActivity : ComponentActivity() {
    private lateinit var inAppReviewAndShareManager: InAppReviewAndShareManager
    private lateinit var inAppUpdateManager: InAppUpdateManager

    private val viewModel: PlayVitalsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        inAppReviewAndShareManager = InAppReviewAndShareManager(this).also {
            it.recordAppLaunch()
        }
        inAppUpdateManager = InAppUpdateManager(this).also { mgr ->
            try {
                mgr.registerFlexibleUpdateListener {
                    try {
                        mgr.completeFlexibleUpdate()
                    } catch (_: Exception) {
                    }
                }
                mgr.checkForUpdate(this)
            } catch (_: Exception) {
            }
        }
        enableEdgeToEdge()

        handleIntentExtras(intent)

        setContent {
            val hudSettings by viewModel.hudSettings.collectAsStateWithLifecycle()
            val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
            val liveStats by viewModel.liveStats.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                viewModel.reviewPositiveActionEvent.collect {
                    inAppReviewAndShareManager.recordPositiveAction(
                        activity = this@MainActivity,
                        isOnboarding = viewModel.currentScreen.value == ActiveScreen.ONBOARDING
                    )
                }
            }

            MyApplicationTheme(themeMode = hudSettings.themeMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    PlayVitalsAppShell(viewModel)

                    // Full-bleed animated launch splash overlay (plays once on cold start)
                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(380, easing = FastOutSlowInEasing)) +
                            scaleOut(targetScale = 1.06f, animationSpec = tween(380, easing = FastOutSlowInEasing))
                    ) {
                        SplashScreen(
                            liveStats = liveStats,
                            onFinished = { viewModel.dismissSplash() }
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::inAppUpdateManager.isInitialized) {
            try {
                inAppUpdateManager.unregisterListener()
            } catch (_: Exception) {
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntentExtras(intent)
    }

    private fun handleIntentExtras(intent: Intent?) {
        val reportPkg = intent?.getStringExtra("SHOW_SESSION_REPORT_PKG")
        if (!reportPkg.isNullOrBlank()) {
            viewModel.openSessionReportByPackage(reportPkg)
            return
        }
        val launchPkg = intent?.getStringExtra(DynamicShortcutsHelper.EXTRA_LAUNCH_GAME_PKG)
        if (!launchPkg.isNullOrBlank()) {
            viewModel.launchGameByPackage(launchPkg)
        }
    }
}

@Composable
fun PlayVitalsAppShell(viewModel: PlayVitalsViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
    val isBlitzActive by viewModel.isBlitzActive.collectAsStateWithLifecycle()
    val reactionState by viewModel.reactionState.collectAsStateWithLifecycle()
    val gridshotState by viewModel.gridshotState.collectAsStateWithLifecycle()
    val trackingState by viewModel.trackingState.collectAsStateWithLifecycle()

    val isReflexDrillInProgress = currentScreen == ActiveScreen.REFLEX_TRAINER && (
        isBlitzActive ||
            gridshotState.isActive ||
            trackingState.isActive ||
            reactionState == ReactionState.WAITING_FOR_GREEN ||
            reactionState == ReactionState.READY_TAP_NOW
    )
    val showTopLevelNav = !showSplash && TopLevelDestination.isTopLevel(currentScreen) && !isReflexDrillInProgress

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        if (useNavRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                AnimatedVisibility(visible = showTopLevelNav) {
                    PlayVitalsNavRail(
                        currentScreen = currentScreen,
                        onSelectDestination = { viewModel.selectTopLevelTab(it) }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(
                            if (showTopLevelNav) {
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
                            } else {
                                WindowInsets.safeDrawing
                            }
                        )
                ) {
                    PlayVitalsAppContent(viewModel)
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (showTopLevelNav) {
                        PlayVitalsBottomNavBar(
                            currentScreen = currentScreen,
                            onSelectDestination = { viewModel.selectTopLevelTab(it) }
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    PlayVitalsAppContent(viewModel)
                }
            }
        }
    }
}

@Composable
fun PlayVitalsAppContent(viewModel: PlayVitalsViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val liveStats by viewModel.liveStats.collectAsStateWithLifecycle()
    val launcherGames by viewModel.launcherGames.collectAsStateWithLifecycle()
    val allGames by viewModel.allInstalledGames.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val gameModeState by viewModel.gameModeState.collectAsStateWithLifecycle()
    val hudSettings by viewModel.hudSettings.collectAsStateWithLifecycle()
    val gfxRecommendation by viewModel.gfxRecommendation.collectAsStateWithLifecycle()
    val bestReactionMs by viewModel.bestReactionScore.collectAsStateWithLifecycle()
    val selectedGame by viewModel.selectedGame.collectAsStateWithLifecycle()
    val selectedSession by viewModel.selectedSession.collectAsStateWithLifecycle()
    val showRateShareDialog by viewModel.showRateShareDialog.collectAsStateWithLifecycle()
    val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()

    // Proper backstack handling on secondary screens and non-home tabs
    BackHandler(enabled = !showSplash && currentScreen != ActiveScreen.DASHBOARD && currentScreen != ActiveScreen.ONBOARDING) {
        viewModel.navigateBack()
    }

    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = {
            val isTabSwitch = TopLevelDestination.isTopLevel(initialState) && TopLevelDestination.isTopLevel(targetState)
            val isReturningToDashboard = targetState == ActiveScreen.DASHBOARD && initialState != ActiveScreen.ONBOARDING
            val isOnboarding = targetState == ActiveScreen.ONBOARDING || initialState == ActiveScreen.ONBOARDING
            when {
                isOnboarding -> {
                    (fadeIn(tween(280)) + scaleIn(initialScale = 0.96f, animationSpec = tween(280))) togetherWith
                        fadeOut(tween(200))
                }
                isTabSwitch -> {
                    val fromIdx = TopLevelDestination.entries.indexOfFirst { it.screen == initialState }
                    val toIdx = TopLevelDestination.entries.indexOfFirst { it.screen == targetState }
                    val dir = if (toIdx >= fromIdx) 1 else -1
                    (slideInHorizontally(tween(210, easing = FastOutSlowInEasing)) { dir * (it / 14) } + fadeIn(tween(190))) togetherWith
                        (slideOutHorizontally(tween(190, easing = FastOutSlowInEasing)) { -dir * (it / 14) } + fadeOut(tween(140)))
                }
                isReturningToDashboard -> {
                    (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 5 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 4 } + fadeOut(tween(180)))
                }
                else -> {
                    (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 5 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 6 } + fadeOut(tween(180)))
                }
            }
        },
        label = "screen_transition"
    ) { screen ->
        when (screen) {
            ActiveScreen.ONBOARDING -> {
                OnboardingScreen(viewModel = viewModel)
            }
            ActiveScreen.DASHBOARD -> {
                DashboardScreen(
                    viewModel = viewModel,
                    liveStats = liveStats,
                    launcherGames = launcherGames,
                    gameModeState = gameModeState,
                    bestReactionMs = bestReactionMs,
                    allSessions = allSessions
                )
            }
            ActiveScreen.GAME_DETAIL -> {
                val game = selectedGame
                if (game != null) {
                    val reactiveGame = allGames.find { it.packageName == game.packageName } ?: game
                    GameDetailScreen(
                        viewModel = viewModel,
                        game = reactiveGame,
                        liveStats = liveStats,
                        allSessions = allSessions
                    )
                } else {
                    LaunchedEffect(Unit) { viewModel.navigateBack() }
                }
            }
            ActiveScreen.SESSION_REPORT -> {
                val session = selectedSession
                if (session != null) {
                    val reactiveSession = if (session.id != 0L) {
                        allSessions.find { it.id == session.id } ?: session
                    } else {
                        session
                    }
                    SessionReportScreen(
                        viewModel = viewModel,
                        session = reactiveSession,
                        allSessions = allSessions
                    )
                } else {
                    LaunchedEffect(Unit) { viewModel.navigateBack() }
                }
            }
            ActiveScreen.GAME_INSIGHTS -> {
                GameInsightsScreen(
                    viewModel = viewModel,
                    liveStats = liveStats,
                    allGames = allGames,
                    allSessions = allSessions
                )
            }
            ActiveScreen.GFX_GUIDE -> {
                GfxGuideScreen(
                    viewModel = viewModel,
                    liveStats = liveStats,
                    gfx = gfxRecommendation
                )
            }
            ActiveScreen.GAME_MODE -> {
                GameModeScreen(
                    viewModel = viewModel,
                    gameModeState = gameModeState
                )
            }
            ActiveScreen.HUD_SETTINGS -> {
                HudSettingsScreen(
                    viewModel = viewModel,
                    hudSettings = hudSettings
                )
            }
            ActiveScreen.REFLEX_TRAINER -> {
                ReflexTrainerScreen(viewModel = viewModel)
            }
            ActiveScreen.MANAGE_GAMES -> {
                ManageGamesScreen(
                    viewModel = viewModel,
                    allGames = allGames
                )
            }
        }
    }

    if (showRateShareDialog && !showSplash) {
        RateShareDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.dismissRateShareDialog() }
        )
    }
}
