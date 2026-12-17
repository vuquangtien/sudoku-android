package dev.tien.sudoku.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.tien.sudoku.data.CompletionWriteResult
import dev.tien.sudoku.data.CurrentGameLoad
import dev.tien.sudoku.data.GameRepository
import dev.tien.sudoku.data.NoOpGameRepository
import dev.tien.sudoku.data.PersistenceWriteResult
import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.generator.GenerationConfiguration
import dev.tien.sudoku.engine.generator.GenerationFailureReason
import dev.tien.sudoku.engine.generator.GenerationResult
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.solver.CancellationSignal
import dev.tien.sudoku.game.AndroidMonotonicTimeSource
import dev.tien.sudoku.game.CurrentGameState
import dev.tien.sudoku.game.GamePuzzleGenerator
import dev.tien.sudoku.game.GameSeedSource
import dev.tien.sudoku.game.GameSession
import dev.tien.sudoku.game.GameSessionIdSource
import dev.tien.sudoku.game.GameSessionStatus
import dev.tien.sudoku.game.GameModeConfig
import dev.tien.sudoku.game.GameModeId
import dev.tien.sudoku.game.dailyChallengeSeed
import dev.tien.sudoku.game.HintActionResult
import dev.tien.sudoku.game.MonotonicTimeSource
import dev.tien.sudoku.game.RandomGameSeedSource
import dev.tien.sudoku.game.SudokuInputMode
import dev.tien.sudoku.game.UuidGameSessionIdSource
import java.util.concurrent.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class GameUiState(
    val game: CurrentGameState = CurrentGameState.Idle,
    val pendingReplacementDifficulty: SudokuDifficulty? = null,
    val message: String? = null,
    val hintCells: Set<CellIndex> = emptySet(),
    val elapsedMillis: Long = 0L,
    val isRestoring: Boolean = false,
    val restoreFailure: String? = null,
    val invalidSnapshotId: String? = null,
    val persistenceMessage: String? = null,
    val isPersistenceSaving: Boolean = false,
) {
    val session: GameSession?
        get() = (game as? CurrentGameState.Active)?.session

    val status: GameUiStatus
        get() = if (isRestoring) GameUiStatus.RESTORING else when (val current = game) {
            CurrentGameState.Idle -> GameUiStatus.IDLE
            is CurrentGameState.Generating -> GameUiStatus.GENERATING
            is CurrentGameState.GenerationFailed -> GameUiStatus.GENERATION_FAILED
            is CurrentGameState.Active -> when (current.session.status) {
                GameSessionStatus.PLAYING -> GameUiStatus.PLAYING
                GameSessionStatus.PAUSED -> GameUiStatus.PAUSED
                GameSessionStatus.COMPLETED -> GameUiStatus.COMPLETED
                GameSessionStatus.FAILED -> GameUiStatus.FAILED
            }
        }

    val canContinue: Boolean
        get() = session?.status == GameSessionStatus.PAUSED || session?.status == GameSessionStatus.PLAYING
}

sealed interface GameEvent {
    data class StartNewGame(val difficulty: SudokuDifficulty) : GameEvent
    data class StartMode(val config: GameModeConfig) : GameEvent
    data object RetryGeneration : GameEvent
    data object ConfirmReplaceGame : GameEvent
    data object CancelReplaceGame : GameEvent
    data class SelectCell(val cell: CellIndex) : GameEvent
    data class EnterNumber(val number: Int) : GameEvent
    data object ToggleNotes : GameEvent
    data object Undo : GameEvent
    data object Redo : GameEvent
    data class SetNoteCleanup(val enabled: Boolean) : GameEvent
    data object Erase : GameEvent
    data object RequestHint : GameEvent
    data object Pause : GameEvent
    data object Resume : GameEvent
    data object Restart : GameEvent
    data object ReturnHome : GameEvent
    data object CancelGeneration : GameEvent
    data object AppBackgrounded : GameEvent
    data object RetryRestore : GameEvent
    data object DiscardInvalidSavedGame : GameEvent
    data object RetryPersistence : GameEvent
    data object AbandonCurrentGame : GameEvent
}

sealed interface GameEffect {
    data class ShowGameResult(val sessionId: String) : GameEffect
    data class GameplayFeedback(val action: GameplayAction, val cell: CellIndex?, val digit: Int? = null) : GameEffect
}

/** Small semantic events reserved for optional visual, sound or haptic feedback in M10. */
enum class GameplayAction {
    CELL_SELECTED, VALUE_ENTERED, INCORRECT_ENTRY, NOTE_TOGGLED, ERASED, UNDONE, REDONE,
    HINT_APPLIED, HINT_EXPLAINED, UNIT_COMPLETED, GAME_COMPLETED, GAME_FAILED,
}

/** State holder and transition boundary for the current in-memory game. */
class GameViewModel(
    private val puzzleGenerator: GamePuzzleGenerator,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val timeSource: MonotonicTimeSource = AndroidMonotonicTimeSource,
    private val seedSource: GameSeedSource = RandomGameSeedSource,
    private val sessionIdSource: GameSessionIdSource = UuidGameSessionIdSource,
    private val gameRepository: GameRepository = NoOpGameRepository,
    private val persistenceDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val epochTimeMillis: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(
        GameUiState(isRestoring = gameRepository !== NoOpGameRepository),
    )
    val uiState = mutableUiState.asStateFlow()

    private val effectChannel = Channel<GameEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    private var generationJob: Job? = null
    private var generationRequestId = 0L
    private var sessionBeingReplaced: GameSession? = null
    private var timerJob: Job? = null
    private val persistenceRequests = Channel<QueuedPersistence>(PERSISTENCE_QUEUE_CAPACITY)
    private val persistenceRetrySignals = Channel<Long>(Channel.CONFLATED)
    private val queuedSaveSnapshots = mutableMapOf<String, PendingSaveSnapshot>()
    private val persistedSessionIds = mutableSetOf<String>()
    private var resultEffectSessionId: String? = null
    private var failedPersistenceRequest: PersistenceRequest? = null
    private var failedPersistenceSequence: Long? = null
    private var nextPersistenceSequence = 0L
    private var pendingCriticalPersistence: PendingCriticalPersistence? = null
    private var pendingPersistenceCount = 0
    private var queuedPersistenceCount = 0
    private var restoreRequestId = 0L
    private var lastTimerCheckpointAt = 0L
    private var autoRemoveInvalidNotes = true

    private sealed interface PersistenceRequest {
        data class Install(val session: GameSession, val nowMonotonicMillis: Long) : PersistenceRequest
        data class Save(val session: GameSession, val nowMonotonicMillis: Long) : PersistenceRequest
        data class Complete(val session: GameSession, val completedAtEpochMillis: Long) : PersistenceRequest
        data class Abandon(val sessionId: String) : PersistenceRequest
        data class DiscardInvalid(val sessionId: String) : PersistenceRequest
    }

    private class PendingSaveSnapshot(
        var sequence: Long,
        var session: GameSession,
        var nowMonotonicMillis: Long,
    )

    private sealed interface QueuedPersistence {
        val sequence: Long

        class Snapshot(val slot: PendingSaveSnapshot, val sessionId: String) : QueuedPersistence {
            override val sequence: Long get() = slot.sequence
        }

        data class Operation(override val sequence: Long, val request: PersistenceRequest) : QueuedPersistence
    }

    private data class PendingCriticalPersistence(
        val sequence: Long,
        val request: PersistenceRequest,
        val requiresUserRetry: Boolean = false,
    )

    init {
        viewModelScope.launch {
            while (isActive) {
                val critical = pendingCriticalPersistence
                if (critical != null && queuedPersistenceCount == 0) {
                    if (!critical.requiresUserRetry) {
                        pendingPersistenceCount++
                        processPersistenceOperation(critical.request, critical.sequence)
                        continue
                    }
                    val retrySequence = persistenceRetrySignals.receiveCatching().getOrNull() ?: break
                    val retry = pendingCriticalPersistence ?: continue
                    if (retry.sequence != retrySequence) continue
                    pendingPersistenceCount++
                    processPersistenceOperation(retry.request, retry.sequence)
                } else {
                    val queued = persistenceRequests.receiveCatching().getOrNull() ?: break
                    queuedPersistenceCount = (queuedPersistenceCount - 1).coerceAtLeast(0)
                    processPersistenceRequest(queued)
                }
            }
        }
        if (gameRepository !== NoOpGameRepository) loadSavedGame()
    }

    constructor() : this(
        puzzleGenerator = dev.tien.sudoku.game.EngineGamePuzzleGenerator(),
    )

    fun onEvent(event: GameEvent) {
        if (pendingCriticalPersistence != null && event.blocksOnCriticalPersistenceFailure()) {
            mutableUiState.value = uiState.value.copy(
                message = "Retry the pending local save before changing or replacing this puzzle.",
            )
            return
        }
        when (event) {
            is GameEvent.StartNewGame -> requestNewGame(GameModeConfig.classic(event.difficulty))
            is GameEvent.StartMode -> requestNewGame(event.config)
            GameEvent.RetryGeneration -> retryGeneration()
            GameEvent.ConfirmReplaceGame -> confirmReplacement()
            GameEvent.CancelReplaceGame -> cancelReplacement()
            is GameEvent.SelectCell -> selectCell(event.cell)
            is GameEvent.EnterNumber -> enterNumber(event.number)
            GameEvent.ToggleNotes -> toggleNotes()
            GameEvent.Undo -> undo()
            GameEvent.Redo -> redo()
            is GameEvent.SetNoteCleanup -> autoRemoveInvalidNotes = event.enabled
            GameEvent.Erase -> erase()
            GameEvent.RequestHint -> requestHint()
            GameEvent.Pause -> pauseCurrentGame()
            GameEvent.Resume -> resumeCurrentGame()
            GameEvent.Restart -> restartCurrentGame()
            GameEvent.ReturnHome -> returnHome()
            GameEvent.CancelGeneration -> cancelGeneration()
            GameEvent.AppBackgrounded -> pauseCurrentGame()
            GameEvent.RetryRestore -> loadSavedGame()
            GameEvent.DiscardInvalidSavedGame -> discardInvalidSavedGame()
            GameEvent.RetryPersistence -> retryPersistence()
            GameEvent.AbandonCurrentGame -> abandonCurrentGame()
        }
    }

    private fun loadSavedGame() {
        if (gameRepository === NoOpGameRepository) return
        val requestId = ++restoreRequestId
        mutableUiState.value = uiState.value.copy(
            isRestoring = true,
            restoreFailure = null,
            invalidSnapshotId = null,
            persistenceMessage = null,
        )
        viewModelScope.launch {
            val result = try {
                withContext(persistenceDispatcher) { gameRepository.loadCurrentGame() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                CurrentGameLoad.Failed(failure.message ?: "Couldn't read the saved game")
            }
            if (requestId != restoreRequestId) return@launch
            when (result) {
                CurrentGameLoad.None -> mutableUiState.value = GameUiState()
                is CurrentGameLoad.Restored -> {
                    persistedSessionIds += result.session.id
                    mutableUiState.value = GameUiState(
                        game = CurrentGameState.Active(result.session),
                        elapsedMillis = result.session.elapsedActiveTimeAt(timeSource.nowMillis()),
                    )
                }
                is CurrentGameLoad.InvalidSnapshot -> mutableUiState.value = GameUiState(
                    invalidSnapshotId = result.sessionId,
                    restoreFailure = result.reason,
                    persistenceMessage = "The saved game needs recovery before you can start another one.",
                )
                is CurrentGameLoad.Failed -> mutableUiState.value = GameUiState(
                    restoreFailure = result.reason,
                    persistenceMessage = "Saved data could not be read. Retry before starting a new game.",
                )
            }
        }
    }

    private fun discardInvalidSavedGame() {
        val sessionId = uiState.value.invalidSnapshotId ?: return
        enqueuePersistence(PersistenceRequest.DiscardInvalid(sessionId))
    }

    private fun abandonCurrentGame() {
        val session = uiState.value.session ?: return
        if (session.status == GameSessionStatus.COMPLETED) return
        timerJob?.cancel()
        timerJob = null
        mutableUiState.value = GameUiState()
        enqueuePersistence(PersistenceRequest.Abandon(session.id))
    }

    private fun retryPersistence() {
        pendingCriticalPersistence?.let { pending ->
            persistenceRetrySignals.trySend(pending.sequence)
            mutableUiState.value = uiState.value.copy(
                isPersistenceSaving = true,
                persistenceMessage = "Retrying the pending local save…",
            )
            return
        }
        when (val failed = failedPersistenceRequest) {
            is PersistenceRequest.Abandon,
            is PersistenceRequest.DiscardInvalid,
            -> {
                enqueuePersistence(failed)
                return
            }
            else -> Unit
        }
        val session = uiState.value.session ?: return
        val now = timeSource.nowMillis()
        when (session.status) {
            GameSessionStatus.COMPLETED,
            GameSessionStatus.FAILED -> enqueuePersistence(
                PersistenceRequest.Complete(session, epochTimeMillis().coerceAtLeast(0L)),
            )
            GameSessionStatus.PLAYING,
            GameSessionStatus.PAUSED,
            -> {
                if (session.id in persistedSessionIds) {
                    enqueuePersistence(PersistenceRequest.Save(session, now))
                } else {
                    enqueuePersistence(PersistenceRequest.Install(session, now))
                }
            }
        }
    }

    private fun enqueuePersistence(request: PersistenceRequest) {
        val sequence = ++nextPersistenceSequence
        if (request is PersistenceRequest.Save) {
            val existing = queuedSaveSnapshots[request.session.id]
            if (existing != null) {
                existing.sequence = sequence
                existing.session = request.session
                existing.nowMonotonicMillis = request.nowMonotonicMillis
                mutableUiState.value = uiState.value.copy(
                    isPersistenceSaving = true,
                    persistenceMessage = uiState.value.persistenceMessage,
                )
                return
            }
            val slot = PendingSaveSnapshot(sequence, request.session, request.nowMonotonicMillis)
            val queued = QueuedPersistence.Snapshot(slot, request.session.id)
            if (tryQueuePersistence(queued, request)) queuedSaveSnapshots[request.session.id] = slot
            return
        }
        tryQueuePersistence(QueuedPersistence.Operation(sequence, request), request)
    }

    private fun tryQueuePersistence(queued: QueuedPersistence, originalRequest: PersistenceRequest): Boolean {
        pendingPersistenceCount++
        mutableUiState.value = uiUiStateForQueuedWrite()
        if (persistenceRequests.trySend(queued).isSuccess) {
            queuedPersistenceCount++
            return true
        }

        pendingPersistenceCount = (pendingPersistenceCount - 1).coerceAtLeast(0)
        recordPersistenceFailure(originalRequest, queued.sequence)
        val message = if (originalRequest is PersistenceRequest.Complete) {
            "Puzzle completed, but its result is waiting for a save retry because local storage is busy."
        } else {
            "Local save queue is full. The latest game remains in memory; retry saving before leaving it."
        }
        mutableUiState.value = uiState.value.copy(
            isPersistenceSaving = pendingPersistenceCount > 0,
            persistenceMessage = message,
        )
        if (originalRequest is PersistenceRequest.Install) pauseForFailedInstall(originalRequest.session.id)
        return false
    }

    private fun uiUiStateForQueuedWrite(): GameUiState = uiState.value.copy(
        isPersistenceSaving = true,
        persistenceMessage = uiState.value.persistenceMessage,
    )

    private fun recordPersistenceFailure(request: PersistenceRequest, sequence: Long) {
        if (failedPersistenceSequence == null || sequence >= failedPersistenceSequence!!) {
            failedPersistenceRequest = request
            failedPersistenceSequence = sequence
        }
        if (request.isCriticalPersistenceOperation() &&
            (pendingCriticalPersistence == null || sequence >= pendingCriticalPersistence!!.sequence)
        ) {
            pendingCriticalPersistence = PendingCriticalPersistence(sequence, request)
        }
    }

    private fun clearPersistenceFailureThrough(sequence: Long): Boolean {
        val failedAt = failedPersistenceSequence
        if (failedAt != null && sequence < failedAt) return false
        failedPersistenceRequest = null
        failedPersistenceSequence = null
        if (pendingCriticalPersistence?.sequence?.let { sequence >= it } == true) {
            pendingCriticalPersistence = null
        }
        return true
    }

    private suspend fun processPersistenceRequest(queued: QueuedPersistence) {
        val sequence: Long
        val request: PersistenceRequest
        when (queued) {
            is QueuedPersistence.Snapshot -> {
                if (queuedSaveSnapshots[queued.sessionId] === queued.slot) {
                    queuedSaveSnapshots.remove(queued.sessionId)
                }
                sequence = queued.slot.sequence
                request = PersistenceRequest.Save(queued.slot.session, queued.slot.nowMonotonicMillis)
            }
            is QueuedPersistence.Operation -> {
                sequence = queued.sequence
                request = queued.request
            }
        }
        processPersistenceOperation(request, sequence)
    }

    private suspend fun processPersistenceOperation(request: PersistenceRequest, sequence: Long) {
        val result = try {
            withContext(persistenceDispatcher) {
                when (request) {
                    is PersistenceRequest.Install -> gameRepository.installNewGame(
                        request.session,
                        request.nowMonotonicMillis,
                    )
                    is PersistenceRequest.Save -> gameRepository.saveCurrentGame(
                        request.session,
                        request.nowMonotonicMillis,
                    )
                    is PersistenceRequest.Complete -> gameRepository.recordCompletion(
                        request.session,
                        request.completedAtEpochMillis,
                    )
                    is PersistenceRequest.Abandon -> gameRepository.abandonCurrentGame(request.sessionId)
                    is PersistenceRequest.DiscardInvalid -> gameRepository.discardInvalidGame(request.sessionId)
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            when (request) {
                is PersistenceRequest.Complete -> CompletionWriteResult.Failed(
                    failure.message ?: "Couldn't record the result",
                )
                else -> PersistenceWriteResult.Failed(failure.message ?: "Couldn't save local data")
            }
        }

        pendingPersistenceCount = (pendingPersistenceCount - 1).coerceAtLeast(0)
        when (request) {
            is PersistenceRequest.Complete -> handleCompletionWrite(request, result as CompletionWriteResult, sequence)
            else -> handlePersistenceWrite(request, result as PersistenceWriteResult, sequence)
        }
    }

    private fun handlePersistenceWrite(request: PersistenceRequest, result: PersistenceWriteResult, sequence: Long) {
        val sessionId = when (request) {
            is PersistenceRequest.Install -> request.session.id
            is PersistenceRequest.Save -> request.session.id
            is PersistenceRequest.Abandon -> request.sessionId
            is PersistenceRequest.DiscardInvalid -> request.sessionId
            is PersistenceRequest.Complete -> return
        }
        val current = uiState.value
        val message = when (result) {
            PersistenceWriteResult.Saved -> {
                val cleared = clearPersistenceFailureThrough(sequence)
                when (request) {
                    is PersistenceRequest.Install -> {
                        persistedSessionIds.clear()
                        persistedSessionIds += sessionId
                    }
                    is PersistenceRequest.Save -> persistedSessionIds += sessionId
                    is PersistenceRequest.Abandon,
                    is PersistenceRequest.DiscardInvalid,
                    -> persistedSessionIds -= sessionId
                    is PersistenceRequest.Complete -> Unit
                }
                if (cleared) null else current.persistenceMessage
            }
            PersistenceWriteResult.StaleSession -> {
                if (clearPersistenceFailureThrough(sequence)) null else current.persistenceMessage
            }
            is PersistenceWriteResult.Failed -> {
                if (failedPersistenceSequence == null || sequence >= failedPersistenceSequence!!) {
                    recordPersistenceFailure(request, sequence)
                    if (request.isCriticalPersistenceOperation()) {
                        pendingCriticalPersistence?.takeIf { it.sequence == sequence }?.let { pending ->
                            pendingCriticalPersistence = pending.copy(requiresUserRetry = true)
                        }
                    }
                    when (request) {
                        is PersistenceRequest.Abandon -> "Couldn't discard the saved game: ${result.reason}"
                        is PersistenceRequest.DiscardInvalid -> "Couldn't remove the damaged save: ${result.reason}"
                        else -> "Game is in memory, but the latest save failed: ${result.reason}"
                    }
                } else {
                    current.persistenceMessage
                }
            }
        }
        val isSameLiveSession = current.session?.id == sessionId
        mutableUiState.value = current.copy(
            isPersistenceSaving = pendingPersistenceCount > 0,
            persistenceMessage = message,
            invalidSnapshotId = if (result == PersistenceWriteResult.Saved && request is PersistenceRequest.DiscardInvalid) {
                null
            } else current.invalidSnapshotId,
            restoreFailure = if (result == PersistenceWriteResult.Saved && request is PersistenceRequest.DiscardInvalid) {
                null
            } else current.restoreFailure,
            game = if (result == PersistenceWriteResult.Saved && request is PersistenceRequest.Abandon && isSameLiveSession) {
                CurrentGameState.Idle
            } else current.game,
        )
        if (request is PersistenceRequest.Install && result is PersistenceWriteResult.Failed) {
            pauseForFailedInstall(request.session.id)
        }
    }

    private fun handleCompletionWrite(
        request: PersistenceRequest.Complete,
        result: CompletionWriteResult,
        sequence: Long,
    ) {
        val current = uiState.value
        val matchingSession = current.session?.id == request.session.id &&
            current.session?.status in setOf(GameSessionStatus.COMPLETED, GameSessionStatus.FAILED)
        when (result) {
            CompletionWriteResult.Recorded,
            CompletionWriteResult.AlreadyRecorded,
            -> {
                val cleared = clearPersistenceFailureThrough(sequence)
                persistedSessionIds -= request.session.id
                mutableUiState.value = current.copy(
                    isPersistenceSaving = pendingPersistenceCount > 0,
                    persistenceMessage = if (cleared) null else current.persistenceMessage,
                )
                if (matchingSession && resultEffectSessionId != request.session.id) {
                    resultEffectSessionId = request.session.id
                    effectChannel.trySend(GameEffect.ShowGameResult(request.session.id))
                }
            }
            is CompletionWriteResult.Failed -> {
                recordPersistenceFailure(request, sequence)
                pendingCriticalPersistence?.takeIf { it.sequence == sequence }?.let { pending ->
                    pendingCriticalPersistence = pending.copy(requiresUserRetry = true)
                }
                mutableUiState.value = current.copy(
                    isPersistenceSaving = pendingPersistenceCount > 0,
                    persistenceMessage = "Puzzle completed, but the result wasn't saved: ${result.reason}",
                )
            }
        }
    }

    private fun requestNewGame(config: GameModeConfig) {
        val difficulty = config.difficulty
        val current = uiState.value
        if (current.isRestoring || current.restoreFailure != null || current.invalidSnapshotId != null) return
        if (failedPersistenceRequest.isCriticalPersistenceOperation()) {
            mutableUiState.value = current.copy(
                message = "Retry the pending save operation before starting or replacing a puzzle.",
            )
            return
        }
        val session = current.session
        if (session != null && session.status != GameSessionStatus.COMPLETED && session.status != GameSessionStatus.FAILED) {
            val paused = if (session.status == GameSessionStatus.PLAYING) {
                session.pause(timeSource.nowMillis())
            } else session
            timerJob?.cancel()
            timerJob = null
            mutableUiState.value = current.copy(
                game = CurrentGameState.Active(paused),
                pendingReplacementDifficulty = difficulty,
                elapsedMillis = paused.elapsedActiveTimeAt(timeSource.nowMillis()),
                message = null,
                isPersistenceSaving = pendingPersistenceCount > 0,
            )
            pendingReplacementConfig = config
            enqueuePersistence(PersistenceRequest.Save(paused, timeSource.nowMillis()))
            return
        }
        val generating = current.game as? CurrentGameState.Generating
        if (generating?.modeConfig == config) return
        startGeneration(config)
    }

    private fun confirmReplacement() {
        if (uiState.value.isRestoring || uiState.value.restoreFailure != null || uiState.value.invalidSnapshotId != null) return
        if (failedPersistenceRequest.isCriticalPersistenceOperation()) return
        val difficulty = uiState.value.pendingReplacementDifficulty ?: return
        val config = (uiState.value.game as? CurrentGameState.Generating)?.modeConfig
            ?.takeIf { it.difficulty == difficulty } ?: pendingReplacementConfig
        sessionBeingReplaced = uiState.value.session?.takeIf {
            it.status != GameSessionStatus.COMPLETED && it.status != GameSessionStatus.FAILED
        }
        startGeneration(config ?: GameModeConfig.classic(difficulty))
    }

    private fun cancelReplacement() {
        mutableUiState.value = uiState.value.copy(pendingReplacementDifficulty = null, message = null)
    }

    private fun retryGeneration() {
        val failed = uiState.value.game as? CurrentGameState.GenerationFailed ?: return
        startGeneration(failed.modeConfig)
    }

    private var pendingReplacementConfig: GameModeConfig? = null

    private fun startGeneration(config: GameModeConfig) {
        val difficulty = config.difficulty
        pendingReplacementConfig = config
        generationJob?.cancel()
        timerJob?.cancel()
        timerJob = null
        val requestId = ++generationRequestId
        mutableUiState.value = GameUiState(
            game = CurrentGameState.Generating(difficulty, requestId, config),
            elapsedMillis = 0L,
        )

        generationJob = viewModelScope.launch {
            val requestJob = coroutineContext[Job]
            try {
                val seed = if (config.mode == GameModeId.DAILY_CHALLENGE) {
                    dailyChallengeSeed(java.time.LocalDate.parse(config.dailyUtcDate), difficulty)
                } else seedSource.nextSeed()
                val result = withContext(workerDispatcher) {
                    puzzleGenerator.generate(
                        configuration = GenerationConfiguration(difficulty = difficulty, seed = seed),
                        cancellation = CancellationSignal { requestJob?.isActive != true },
                    )
                }
                if (requestId != generationRequestId) return@launch
                when (result) {
                    is GenerationResult.Success -> {
                        sessionBeingReplaced = null
                        val session = GameSession.create(
                            puzzle = result.puzzle,
                            id = sessionIdSource.nextId(),
                            nowMonotonicMillis = timeSource.nowMillis(),
                            requestedDifficulty = difficulty,
                            modeConfig = config,
                        )
                        mutableUiState.value = GameUiState(
                            game = CurrentGameState.Active(session),
                            elapsedMillis = 0L,
                            isPersistenceSaving = pendingPersistenceCount > 0,
                        )
                        enqueuePersistence(PersistenceRequest.Install(session, timeSource.nowMillis()))
                        startTimerIfNeeded()
                    }
                    is GenerationResult.Failure -> {
                    showGenerationFailure(config, result.reason.toReadableMessage())
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (requestId == generationRequestId) {
                    showGenerationFailure(
                        config,
                        failure.message ?: "Unexpected generation error",
                    )
                }
            }
        }
    }

    private fun showGenerationFailure(config: GameModeConfig, reason: String) {
        val difficulty = config.difficulty
        val previous = sessionBeingReplaced
        sessionBeingReplaced = null
        if (previous != null) {
            val now = timeSource.nowMillis()
            mutableUiState.value = GameUiState(
                game = CurrentGameState.Active(previous),
                message = "Couldn't create the replacement puzzle. Your previous game is still here. $reason",
                elapsedMillis = previous.elapsedActiveTimeAt(now),
                isPersistenceSaving = pendingPersistenceCount > 0,
            )
        } else {
            mutableUiState.value = GameUiState(
                game = CurrentGameState.GenerationFailed(difficulty = difficulty, reason = reason, modeConfig = config),
                message = reason,
            )
        }
    }

    private fun cancelGeneration() {
        if (uiState.value.game !is CurrentGameState.Generating) return
        generationRequestId++
        generationJob?.cancel()
        generationJob = null
        val previous = sessionBeingReplaced
        sessionBeingReplaced = null
        mutableUiState.value = if (previous != null) {
            GameUiState(
                game = CurrentGameState.Active(previous),
                elapsedMillis = previous.elapsedActiveTimeAt(timeSource.nowMillis()),
                isPersistenceSaving = pendingPersistenceCount > 0,
            )
        } else {
            GameUiState(game = CurrentGameState.Idle)
        }
    }

    private fun enterNumber(number: Int) {
        val session = uiState.value.session ?: return
        if (session.status != GameSessionStatus.PLAYING) return
        val selected = session.selectedCell
        val next = session.enterDigit(number, timeSource.nowMillis(), autoRemoveInvalidNotes)
        if (next === session) {
            val message = when {
                selected == null -> "Select a cell first."
                session.puzzle.isGiven(selected) -> "Given clues are locked."
                session.inputMode == SudokuInputMode.NOTES &&
                    session.currentBoard[selected] != 0 -> "Notes can only go in an empty cell."
                else -> null
            }
            if (message != null) mutableUiState.value = uiState.value.copy(message = message)
            return
        }
        setSession(next)
        val action = if (session.inputMode == SudokuInputMode.NOTES) GameplayAction.NOTE_TOGGLED
        else if (selected != null && next.currentBoard[selected] != next.puzzle.solution.board[selected]) GameplayAction.INCORRECT_ENTRY
        else GameplayAction.VALUE_ENTERED
        effectChannel.trySend(GameEffect.GameplayFeedback(
            action = action,
            cell = selected,
            digit = number,
        ))
    }

    private fun toggleNotes() {
        val session = uiState.value.session ?: return
        if (session.status != GameSessionStatus.PLAYING) return
        setSession(session.toggleInputMode(), message = null)
        effectChannel.trySend(GameEffect.GameplayFeedback(GameplayAction.NOTE_TOGGLED, session.selectedCell))
    }

    private fun erase() {
        val session = uiState.value.session ?: return
        if (session.status != GameSessionStatus.PLAYING) return
        val next = session.erase()
        if (next === session) {
            val message = when {
                session.selectedCell == null -> "Select a cell to erase."
                session.puzzle.isGiven(session.selectedCell) -> "Given clues are locked."
                else -> null
            }
            if (message != null) mutableUiState.value = uiState.value.copy(message = message)
            return
        }
        setSession(next, message = null)
        effectChannel.trySend(GameEffect.GameplayFeedback(GameplayAction.ERASED, session.selectedCell))
    }

    private fun undo() {
        val session = uiState.value.session ?: return
        if (!session.canUndo) {
            mutableUiState.value = uiState.value.copy(message = "There is no move to undo.")
            return
        }
        setSession(session.undo(), message = "Move undone. Mistake and hint totals are unchanged.")
        effectChannel.trySend(GameEffect.GameplayFeedback(GameplayAction.UNDONE, session.selectedCell))
    }

    private fun redo() {
        val session = uiState.value.session ?: return
        if (!session.canRedo) {
            mutableUiState.value = uiState.value.copy(message = "There is no move to redo.")
            return
        }
        setSession(session.redo(), message = "Move restored. Mistake and hint totals are unchanged.")
        effectChannel.trySend(GameEffect.GameplayFeedback(GameplayAction.REDONE, session.selectedCell))
    }

    private fun requestHint() {
        val session = uiState.value.session ?: return
        if (session.status != GameSessionStatus.PLAYING) return
        when (val result = session.requestHint(timeSource.nowMillis(), autoRemoveInvalidNotes)) {
            is HintActionResult.Applied -> setSession(
                result.session,
                message = result.logicalHint?.explanation ?: "Solution-based hint: ${result.value} belongs in row ${result.cell.row + 1}, column ${result.cell.column + 1}.",
                hintCells = result.logicalHint?.involvedCells?.toSet() ?: setOf(result.cell),
            ).also {
                effectChannel.trySend(GameEffect.GameplayFeedback(GameplayAction.HINT_APPLIED, result.cell, result.value))
            }
            is HintActionResult.Explained -> {
                setSession(result.session, message = result.hint.explanation, hintCells = result.hint.involvedCells.toSet())
                effectChannel.trySend(GameEffect.GameplayFeedback(GameplayAction.HINT_EXPLAINED, result.hint.target))
            }
            HintActionResult.NoEligibleCell -> mutableUiState.value = uiState.value.copy(
                message = "No empty or incorrect editable cell needs a hint.",
            )
            HintActionResult.GivenInvariantBroken -> mutableUiState.value = uiState.value.copy(
                message = "The puzzle state is invalid. Restart this game.",
            )
        }
    }

    private fun pauseCurrentGame() {
        val session = uiState.value.session ?: return
        if (session.status != GameSessionStatus.PLAYING) return
        val paused = session.pause(timeSource.nowMillis())
        timerJob?.cancel()
        timerJob = null
        setSession(paused, message = null, synchronizeTimer = false)
    }

    private fun resumeCurrentGame() {
        val session = uiState.value.session ?: return
        if (session.status != GameSessionStatus.PAUSED) return
        setSession(session.resume(timeSource.nowMillis()), message = null)
    }

    private fun restartCurrentGame() {
        val session = uiState.value.session ?: return
        if (session.status == GameSessionStatus.COMPLETED || session.status == GameSessionStatus.FAILED) return
        if (failedPersistenceRequest.isCriticalPersistenceOperation()) return
        timerJob?.cancel()
        timerJob = null
        val restarted = session.restart(sessionIdSource.nextId(), timeSource.nowMillis())
        mutableUiState.value = GameUiState(
            game = CurrentGameState.Active(restarted),
            message = "Puzzle restarted. The move history and counters are reset.",
            isPersistenceSaving = pendingPersistenceCount > 0,
        )
        enqueuePersistence(PersistenceRequest.Install(restarted, timeSource.nowMillis()))
        startTimerIfNeeded()
    }

    private fun returnHome() {
        when (uiState.value.game) {
            is CurrentGameState.Generating -> cancelGeneration()
            is CurrentGameState.Active -> pauseCurrentGame()
            CurrentGameState.Idle,
            is CurrentGameState.GenerationFailed,
            -> Unit
        }
    }

    private fun updateSession(transform: (GameSession) -> GameSession) {
        val session = uiState.value.session ?: return
        if (session.status != GameSessionStatus.PLAYING) return
        val updated = transform(session)
        if (updated !== session) setSession(updated)
    }

    private fun selectCell(cell: CellIndex) {
        val session = uiState.value.session ?: return
        if (session.status != GameSessionStatus.PLAYING) return
        val updated = session.select(cell)
        if (updated !== session) {
            setSession(updated, message = null)
            effectChannel.trySend(GameEffect.GameplayFeedback(GameplayAction.CELL_SELECTED, cell))
        }
    }

    private fun setSession(
        session: GameSession,
        message: String? = uiState.value.message,
        hintCells: Set<CellIndex> = emptySet(),
        synchronizeTimer: Boolean = true,
    ) {
        val oldSession = uiState.value.session
        val now = timeSource.nowMillis()
        mutableUiState.value = uiState.value.copy(
            game = CurrentGameState.Active(session),
            pendingReplacementDifficulty = null,
            message = message,
            hintCells = hintCells,
            elapsedMillis = session.elapsedActiveTimeAt(now),
        )
        if (synchronizeTimer) startTimerIfNeeded()
        val terminal = session.status == GameSessionStatus.COMPLETED || session.status == GameSessionStatus.FAILED
        if (oldSession?.status != GameSessionStatus.COMPLETED && oldSession?.status != GameSessionStatus.FAILED && terminal
        ) {
            effectChannel.trySend(GameEffect.GameplayFeedback(
                if (session.status == GameSessionStatus.COMPLETED) GameplayAction.GAME_COMPLETED else GameplayAction.GAME_FAILED,
                session.selectedCell,
            ))
            enqueuePersistence(PersistenceRequest.Complete(session, epochTimeMillis().coerceAtLeast(0L)))
        } else if (!terminal && oldSession !== session) {
            enqueuePersistence(PersistenceRequest.Save(session, now))
        }
        if (oldSession != null && oldSession.id == session.id &&
            (session.completedRows > oldSession.completedRows || session.completedColumns > oldSession.completedColumns ||
                session.completedRegions > oldSession.completedRegions)
        ) {
            effectChannel.trySend(GameEffect.GameplayFeedback(GameplayAction.UNIT_COMPLETED, session.selectedCell))
        }
    }

    private fun startTimerIfNeeded() {
        val session = uiState.value.session
        if (session?.status != GameSessionStatus.PLAYING) {
            timerJob?.cancel()
            timerJob = null
            return
        }
        if (timerJob?.isActive == true) return
        val sessionId = session.id
        lastTimerCheckpointAt = timeSource.nowMillis()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(TIMER_REFRESH_MILLIS)
                val latest = uiState.value.session
                if (latest?.id != sessionId || latest.status != GameSessionStatus.PLAYING) break
                val now = timeSource.nowMillis()
                val timed = latest.expireIfTimeLimitReached(now)
                if (timed !== latest) {
                    setSession(timed, message = "Time expired. This run has been recorded.")
                    break
                }
                mutableUiState.value = uiState.value.copy(
                    elapsedMillis = latest.elapsedActiveTimeAt(now),
                )
                if (now - lastTimerCheckpointAt >= TIMER_PERSISTENCE_CHECKPOINT_MILLIS) {
                    lastTimerCheckpointAt = now
                    enqueuePersistence(PersistenceRequest.Save(latest, now))
                }
            }
        }
    }

    private fun PersistenceRequest?.isCriticalPersistenceOperation(): Boolean = when (this) {
        is PersistenceRequest.Install,
        is PersistenceRequest.Complete,
        is PersistenceRequest.Abandon,
        is PersistenceRequest.DiscardInvalid,
        -> true
        else -> false
    }

    private fun GameEvent.blocksOnCriticalPersistenceFailure(): Boolean = when (this) {
        is GameEvent.StartNewGame,
        GameEvent.ConfirmReplaceGame,
        GameEvent.Restart,
        is GameEvent.EnterNumber,
        GameEvent.ToggleNotes,
        GameEvent.Undo,
        GameEvent.Redo,
        GameEvent.Erase,
        GameEvent.RequestHint,
        GameEvent.AbandonCurrentGame,
        GameEvent.DiscardInvalidSavedGame,
        -> true
        else -> false
    }

    private fun pauseForFailedInstall(sessionId: String) {
        val current = uiState.value
        val session = current.session ?: return
        if (session.id != sessionId || session.status != GameSessionStatus.PLAYING) return
        val now = timeSource.nowMillis()
        val paused = session.pause(now)
        timerJob?.cancel()
        timerJob = null
        mutableUiState.value = current.copy(
            game = CurrentGameState.Active(paused),
            elapsedMillis = paused.elapsedActiveTimeAt(now),
        )
        queuedSaveSnapshots[sessionId]?.let { slot ->
            slot.session = paused
            slot.nowMonotonicMillis = now
        }
        pendingCriticalPersistence?.let { pending ->
            val install = pending.request as? PersistenceRequest.Install
            if (install?.session?.id == sessionId) {
                val updated = install.copy(session = paused, nowMonotonicMillis = now)
                pendingCriticalPersistence = pending.copy(request = updated)
                val failedInstall = failedPersistenceRequest as? PersistenceRequest.Install
                if (failedInstall?.session?.id == sessionId) {
                    failedPersistenceRequest = updated
                }
            }
        }
    }

    private fun GenerationFailureReason.toReadableMessage(): String = when (this) {
        GenerationFailureReason.DIFFICULTY_NOT_REACHED -> "Couldn't reach that difficulty within the generation limit."
        GenerationFailureReason.SOLUTION_SEARCH_BUDGET_EXCEEDED -> "Puzzle generation reached its search limit."
        GenerationFailureReason.UNIQUENESS_SEARCH_BUDGET_EXCEEDED -> "Uniqueness verification reached its search limit."
        GenerationFailureReason.RATING_SEARCH_BUDGET_EXCEEDED -> "Difficulty verification reached its search limit."
        GenerationFailureReason.INVALID_GENERATED_STATE -> "Generated puzzle failed its integrity check."
        GenerationFailureReason.CANCELLED -> "Puzzle generation was cancelled."
    }

    override fun onCleared() {
        generationRequestId++
        generationJob?.cancel()
        timerJob?.cancel()
        persistenceRequests.close()
        persistenceRetrySignals.close()
        effectChannel.close()
    }

    companion object {
        private const val PERSISTENCE_QUEUE_CAPACITY = 32
        private const val TIMER_REFRESH_MILLIS = 1_000L
        private const val TIMER_PERSISTENCE_CHECKPOINT_MILLIS = 15_000L
    }
}

enum class GameUiStatus { RESTORING, IDLE, GENERATING, PLAYING, PAUSED, COMPLETED, FAILED, GENERATION_FAILED }
