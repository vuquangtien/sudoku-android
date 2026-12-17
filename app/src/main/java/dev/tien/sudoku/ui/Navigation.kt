package dev.tien.sudoku.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.Alignment
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.tien.sudoku.ui.screens.DifficultyScreen
import dev.tien.sudoku.ui.screens.GameResultScreen
import dev.tien.sudoku.ui.screens.GameScreen
import dev.tien.sudoku.ui.screens.HomeScreen
import dev.tien.sudoku.ui.screens.HistoryScreen
import dev.tien.sudoku.ui.screens.HelpScreen
import dev.tien.sudoku.ui.screens.SettingsScreen
import dev.tien.sudoku.ui.screens.StatisticsScreen
import dev.tien.sudoku.ui.screens.ModeSelectionScreen
import dev.tien.sudoku.data.settings.AppPreferences
import dev.tien.sudoku.data.previousPersonalBestMillis
import dev.tien.sudoku.SudokuApplication
import dev.tien.sudoku.SudokuAppContainer
import dev.tien.sudoku.ui.theme.SudokuTheme
import dev.tien.sudoku.game.CurrentGameState
import dev.tien.sudoku.game.GameSessionStatus
import dev.tien.sudoku.ui.viewmodel.GameEffect
import dev.tien.sudoku.ui.viewmodel.GameEvent
import dev.tien.sudoku.ui.viewmodel.GameUiStatus
import dev.tien.sudoku.ui.viewmodel.GameViewModel
import dev.tien.sudoku.ui.GameplayFeedbackPlayer
import dev.tien.sudoku.ui.viewmodel.HistoryViewModel
import dev.tien.sudoku.ui.viewmodel.StatisticsViewModel
import dev.tien.sudoku.ui.viewmodel.ProgressionViewModel
import dev.tien.sudoku.ui.screens.ProgressionScreen
import dev.tien.sudoku.ui.screens.TrainingTutorialScreen
import kotlinx.coroutines.flow.collect

private object Routes {
    const val HOME = "home"
    const val DIFFICULTY = "difficulty"
    const val MODES = "modes"
    const val GAME = "game"
    const val RESULT = "result"
    const val STATISTICS = "statistics"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val HELP = "help"
    const val PROGRESSION = "progression"
    const val TUTORIAL = "tutorial"
}

@Composable
fun SudokuApp(
    providedGameViewModel: GameViewModel? = null,
    providedAppContainer: SudokuAppContainer? = null,
) {
    val context = LocalContext.current
    val container = providedAppContainer ?:
        (context.applicationContext as SudokuApplication).container
    val preferences by container.settingsRepository.preferences.collectAsStateWithLifecycle(
        initialValue = AppPreferences(),
    )
    val gameViewModel = providedGameViewModel ?: viewModel<GameViewModel>(
        factory = container.gameViewModelFactory,
    )
    SudokuTheme(themeMode = preferences.themeMode, palette = preferences.visualPalette, reducedMotion = preferences.reducedMotion) {
        SudokuNavigationContent(gameViewModel, container, preferences)
    }
}

@Composable
private fun SudokuNavigationContent(
    gameViewModel: GameViewModel,
    container: SudokuAppContainer,
    preferences: AppPreferences,
) {
    val navController = rememberNavController()
    // Activity-scoped ViewModel keeps one live session as destinations change.
    val state by gameViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val feedbackPlayer = remember(context) { GameplayFeedbackPlayer(context) }
    val progressionViewModel = viewModel<ProgressionViewModel>(factory = container.progressionViewModelFactory)
    val progressionState by progressionViewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    DisposableEffect(feedbackPlayer) {
        onDispose { feedbackPlayer.close() }
    }

    LaunchedEffect(preferences.autoRemoveInvalidNotes, gameViewModel) {
        gameViewModel.onEvent(GameEvent.SetNoteCleanup(preferences.autoRemoveInvalidNotes))
    }

    LaunchedEffect(progressionViewModel) {
        progressionViewModel.notices.collect { snackbarHostState.showSnackbar(it) }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (context.findActivity()?.isChangingConfigurations != true) {
            gameViewModel.onEvent(GameEvent.AppBackgrounded)
        }
    }

    LaunchedEffect(gameViewModel, navController, preferences.soundEnabled, preferences.vibrationEnabled) {
        gameViewModel.effects.collect { effect ->
            when (effect) {
                is GameEffect.ShowGameResult -> {
                    val completed = gameViewModel.uiState.value.session
                    if (completed?.id == effect.sessionId &&
                        completed.status in setOf(GameSessionStatus.COMPLETED, GameSessionStatus.FAILED)
                    ) {
                        navController.openResult()
                    }
                }
                is GameEffect.GameplayFeedback -> {
                    if (preferences.soundEnabled) feedbackPlayer.play(effect.action)
                    if (preferences.vibrationEnabled) {
                        val type = when (effect.action) {
                            dev.tien.sudoku.ui.viewmodel.GameplayAction.INCORRECT_ENTRY,
                            dev.tien.sudoku.ui.viewmodel.GameplayAction.GAME_FAILED -> HapticFeedbackType.Reject
                            dev.tien.sudoku.ui.viewmodel.GameplayAction.GAME_COMPLETED,
                            dev.tien.sudoku.ui.viewmodel.GameplayAction.UNIT_COMPLETED,
                            dev.tien.sudoku.ui.viewmodel.GameplayAction.HINT_APPLIED -> HapticFeedbackType.Confirm
                            else -> HapticFeedbackType.TextHandleMove
                        }
                        hapticFeedback.performHapticFeedback(type)
                    }
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = {
            if (preferences.reducedMotion) EnterTransition.None
            else fadeIn(tween(170)) + slideInHorizontally(tween(170)) { width -> width / 18 }
        },
        exitTransition = {
            if (preferences.reducedMotion) ExitTransition.None else fadeOut(tween(120))
        },
        popEnterTransition = {
            if (preferences.reducedMotion) EnterTransition.None
            else fadeIn(tween(150)) + slideInHorizontally(tween(150)) { width -> -width / 18 }
        },
        popExitTransition = {
            if (preferences.reducedMotion) ExitTransition.None
            else fadeOut(tween(120)) + slideOutHorizontally(tween(120)) { width -> width / 18 }
        },
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                state = state,
                onNewGame = { navController.navigate(Routes.MODES) { launchSingleTop = true } },
                onContinue = {
                    gameViewModel.onEvent(GameEvent.Resume)
                    navController.navigate(Routes.GAME) { launchSingleTop = true }
                },
                onStatistics = { navController.navigate(Routes.STATISTICS) { launchSingleTop = true } },
                onHistory = { navController.navigate(Routes.HISTORY) { launchSingleTop = true } },
                onSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                onHelp = { navController.navigate(Routes.HELP) { launchSingleTop = true } },
                onProgression = { navController.navigate(Routes.PROGRESSION) { launchSingleTop = true } },
                onAbandon = { gameViewModel.onEvent(GameEvent.AbandonCurrentGame) },
                onRetryPersistence = { gameViewModel.onEvent(GameEvent.RetryPersistence) },
                onRetryRestore = { gameViewModel.onEvent(GameEvent.RetryRestore) },
                onDiscardInvalidSave = { gameViewModel.onEvent(GameEvent.DiscardInvalidSavedGame) },
            )
        }
        composable(Routes.DIFFICULTY) {
            DifficultyScreen(
                state = state,
                onSelectDifficulty = { difficulty ->
                    gameViewModel.onEvent(GameEvent.StartNewGame(difficulty))
                    if (gameViewModel.uiState.value.status in setOf(GameUiStatus.GENERATING, GameUiStatus.PLAYING)) {
                    navController.navigate(Routes.GAME) { launchSingleTop = true }
                    }
                },
                onConfirmReplace = {
                    gameViewModel.onEvent(GameEvent.ConfirmReplaceGame)
                    if (gameViewModel.uiState.value.status in setOf(GameUiStatus.GENERATING, GameUiStatus.PLAYING)) {
                        navController.navigate(Routes.GAME) { launchSingleTop = true }
                    }
                },
                onCancelReplace = { gameViewModel.onEvent(GameEvent.CancelReplaceGame) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.MODES) {
            ModeSelectionScreen(
                state = state,
                onStart = { config ->
                    gameViewModel.onEvent(GameEvent.StartMode(config))
                    if (gameViewModel.uiState.value.status in setOf(GameUiStatus.GENERATING, GameUiStatus.PLAYING)) {
                        navController.navigate(Routes.GAME) { launchSingleTop = true }
                    }
                },
                onConfirmReplace = {
                    gameViewModel.onEvent(GameEvent.ConfirmReplaceGame)
                    if (gameViewModel.uiState.value.status in setOf(GameUiStatus.GENERATING, GameUiStatus.PLAYING)) {
                        navController.navigate(Routes.GAME) { launchSingleTop = true }
                    }
                },
                onCancelReplace = { gameViewModel.onEvent(GameEvent.CancelReplaceGame) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.GAME) {
            GameScreen(
                state = state,
                preferences = preferences,
                onEvent = gameViewModel::onEvent,
                onReturnHome = { navController.openHome() },
            )
        }
        composable(Routes.RESULT) {
            val session = (state.game as? CurrentGameState.Active)?.session
            val historyViewModel = viewModel<HistoryViewModel>(factory = container.historyViewModelFactory)
            val history by historyViewModel.state.collectAsStateWithLifecycle()
            GameResultScreen(
                session = session,
                elapsedMillis = state.elapsedMillis,
                previousBestMillis = session?.let { previousPersonalBestMillis(it, history.games) },
                historyLoading = history.isLoading,
                onNewGame = {
                    navController.navigate(Routes.MODES) {
                        popUpTo(Routes.RESULT) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onHome = { navController.openHome() },
                onHistory = { navController.navigate(Routes.HISTORY) { launchSingleTop = true } },
                onStatistics = { navController.navigate(Routes.STATISTICS) { launchSingleTop = true } },
            )
        }
        composable(Routes.STATISTICS) {
            val viewModel = viewModel<StatisticsViewModel>(factory = container.statisticsViewModelFactory)
            val statistics by viewModel.state.collectAsStateWithLifecycle()
            StatisticsScreen(state = statistics, onRetry = viewModel::retry, onBack = { navController.popBackStack() })
        }
        composable(Routes.HISTORY) {
            val viewModel = viewModel<HistoryViewModel>(factory = container.historyViewModelFactory)
            val history by viewModel.state.collectAsStateWithLifecycle()
            HistoryScreen(
                state = history,
                onFilter = viewModel::setDifficultyFilter,
                onModeFilter = viewModel::setModeFilter,
                onToggleSort = viewModel::toggleSort,
                onRetry = viewModel::retry,
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                preferences = preferences,
                onSetThemeMode = container.settingsRepository::setThemeMode,
                onSetVisualPalette = container.settingsRepository::setVisualPalette,
                onSetSoundEnabled = container.settingsRepository::setSoundEnabled,
                onSetVibrationEnabled = container.settingsRepository::setVibrationEnabled,
                onSetReducedMotion = container.settingsRepository::setReducedMotion,
                onSetErrorFeedback = container.settingsRepository::setShowErrorFeedback,
                onSetRelatedHighlight = container.settingsRepository::setHighlightRelatedCells,
                onSetMatchingHighlight = container.settingsRepository::setHighlightMatchingNumbers,
                onSetAutomaticCandidates = container.settingsRepository::setShowAutomaticCandidates,
                onSetAutoRemoveInvalidNotes = container.settingsRepository::setAutoRemoveInvalidNotes,
                onHelp = { navController.navigate(Routes.HELP) { launchSingleTop = true } },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.HELP) { HelpScreen(onBack = { navController.popBackStack() }) }
        composable(Routes.PROGRESSION) {
            ProgressionScreen(
                state = progressionState,
                onBack = { navController.popBackStack() },
                onRetry = progressionViewModel::retry,
                onStatistics = { navController.navigate(Routes.STATISTICS) { launchSingleTop = true } },
                onHistory = { navController.navigate(Routes.HISTORY) { launchSingleTop = true } },
                onTutorial = { navController.navigate(Routes.TUTORIAL) { launchSingleTop = true } },
            )
        }
        composable(Routes.TUTORIAL) {
            val data = progressionState.data
            TrainingTutorialScreen(
                savedCheckpoints = data?.tutorials?.firstOrNull { it.tutorialId == "guided-basics-v1" }?.completedCheckpoints ?: 0,
                isCompleted = data?.tutorials?.firstOrNull { it.tutorialId == "guided-basics-v1" }?.isCompleted == true,
                onSave = { checkpoints, completed ->
                    progressionViewModel.saveTutorialCheckpoint(checkpoints, completed, System.currentTimeMillis())
                },
                onBack = { navController.popBackStack() },
            )
        }
    }
    SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

private fun NavHostController.openHome() {
    navigate(Routes.HOME) {
        popUpTo(Routes.HOME) { inclusive = false }
        launchSingleTop = true
    }
}

private fun NavHostController.openResult() {
    navigate(Routes.RESULT) {
        popUpTo(Routes.HOME) { inclusive = false }
        launchSingleTop = true
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
