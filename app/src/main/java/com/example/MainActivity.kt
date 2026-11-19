package com.example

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.RateShareDialog
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.ActiveScreen
import com.example.viewmodel.PlayVitalsViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: PlayVitalsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleIntentExtras(intent)

        setContent {
            val hudSettings by viewModel.hudSettings.collectAsStateWithLifecycle()
            val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
            val liveStats by viewModel.liveStats.collectAsStateWithLifecycle()

            MyApplicationTheme(themeMode = hudSettings.themeMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntentExtras(intent)
    }

    private fun handleIntentExtras(intent: Intent?) {
        val reportPkg = intent?.getStringExtra("SHOW_SESSION_REPORT_PKG")
        if (!reportPkg.isNullOrBlank()) {
            viewModel.openSessionReportByPackage(reportPkg)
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

    // Proper backstack handling on secondary screens
    BackHandler(enabled = !showSplash && currentScreen != ActiveScreen.DASHBOARD && currentScreen != ActiveScreen.ONBOARDING) {
        viewModel.navigateBack()
    }

    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = {
            val isReturningToDashboard = targetState == ActiveScreen.DASHBOARD && initialState != ActiveScreen.ONBOARDING
            val isOnboarding = targetState == ActiveScreen.ONBOARDING || initialState == ActiveScreen.ONBOARDING
            when {
                isOnboarding -> {
                    (fadeIn(tween(280)) + scaleIn(initialScale = 0.96f, animationSpec = tween(280))) togetherWith
                        fadeOut(tween(200))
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
                    SessionReportScreen(
                        viewModel = viewModel,
                        session = session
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
