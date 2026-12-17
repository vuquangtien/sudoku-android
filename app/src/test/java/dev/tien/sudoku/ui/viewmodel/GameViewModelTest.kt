package dev.tien.sudoku.ui.viewmodel

import dev.tien.sudoku.engine.generator.GenerationConfiguration
import dev.tien.sudoku.engine.generator.GenerationFailureReason
import dev.tien.sudoku.engine.generator.GenerationMetrics
import dev.tien.sudoku.engine.generator.GenerationResult
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.solver.CancellationSignal
import dev.tien.sudoku.data.CompletedGame
import dev.tien.sudoku.data.CompletionWriteResult
import dev.tien.sudoku.data.CurrentGameLoad
import dev.tien.sudoku.data.GameHistoryStatistics
import dev.tien.sudoku.data.GameRepository
import dev.tien.sudoku.data.PersistenceWriteResult
import dev.tien.sudoku.game.CurrentGameState
import dev.tien.sudoku.game.GameFixtures
import dev.tien.sudoku.game.GamePuzzleGenerator
import dev.tien.sudoku.game.GameSeedSource
import dev.tien.sudoku.game.GameSessionIdSource
import dev.tien.sudoku.game.GameSessionStatus
import dev.tien.sudoku.game.GameModeConfig
import dev.tien.sudoku.game.dailyChallengeSeed
import dev.tien.sudoku.game.MonotonicTimeSource
import dev.tien.sudoku.game.SudokuInputMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun dailyModeUsesDateSeedAndPersistsModeInCreatedSession() = runTest(mainDispatcherRule.dispatcher) {
        val date = java.time.LocalDate.parse("2026-12-17")
        val generator = FakeGenerator(success())
        val viewModel = createViewModel(generator)
        viewModel.onEvent(GameEvent.StartMode(GameModeConfig.daily(SudokuDifficulty.EASY, date)))
        runCurrent()
        assertEquals(dailyChallengeSeed(date, SudokuDifficulty.EASY), generator.configurations.single().seed)
        assertEquals(GameModeConfig.daily(SudokuDifficulty.EASY, date), viewModel.uiState.value.session?.modeConfig)
        viewModel.onEvent(GameEvent.Pause)
    }

    @Test
    fun survivalFailureIsRecordedOnceAndStopsGameplay() = runTest(mainDispatcherRule.dispatcher) {
        val repository = RecordingGameRepository()
        val viewModel = createViewModel(FakeGenerator(success()), repository = repository)
        runCurrent()
        viewModel.onEvent(GameEvent.StartMode(GameModeConfig.survival(SudokuDifficulty.EASY, mistakes = 1)))
        runCurrent()
        val cell = dev.tien.sudoku.engine.CellIndex(0, 2)
        viewModel.onEvent(GameEvent.SelectCell(cell))
        viewModel.onEvent(GameEvent.EnterNumber(1))
        runCurrent()
        assertEquals(GameSessionStatus.FAILED, viewModel.uiState.value.session?.status)
        assertEquals(1, repository.completed.size)
        assertEquals(GameSessionStatus.FAILED, repository.completed.single().status)
        viewModel.onEvent(GameEvent.EnterNumber(4))
        runCurrent()
        assertEquals(1, repository.completed.size)
    }

    @Test
    fun initialStateIsIdleAndNewGameGeneratesOffTheUiTransition() =
        runTest(mainDispatcherRule.dispatcher) {
            val generator = FakeGenerator(success())
            val viewModel = createViewModel(generator)

            assertEquals(GameUiStatus.IDLE, viewModel.uiState.value.status)
            viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
            assertEquals(GameUiStatus.GENERATING, viewModel.uiState.value.status)
            assertEquals(0, generator.configurations.size)

            runCurrent()
            assertEquals(1, generator.configurations.size)
            assertEquals(SudokuDifficulty.EASY, generator.configurations.single().difficulty)
            assertEquals(GameUiStatus.PLAYING, viewModel.uiState.value.status)
            assertEquals(GameSessionStatus.PLAYING, viewModel.uiState.value.session?.status)
            viewModel.onEvent(GameEvent.Pause)
        }

    @Test
    fun generationFailureIsVisibleAndRetryStartsASecondBoundedRequest() =
        runTest(mainDispatcherRule.dispatcher) {
            val generator = FakeGenerator(failure(), success())
            val viewModel = createViewModel(generator)

            viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
            runCurrent()
            assertEquals(GameUiStatus.GENERATION_FAILED, viewModel.uiState.value.status)
            assertTrue(viewModel.uiState.value.message.orEmpty().contains("difficulty"))

            viewModel.onEvent(GameEvent.RetryGeneration)
            runCurrent()
            assertEquals(2, generator.configurations.size)
            assertEquals(GameUiStatus.PLAYING, viewModel.uiState.value.status)
            viewModel.onEvent(GameEvent.Pause)
        }

    @Test
    fun leavingDuringQueuedGenerationCancelsItAndItsResultCannotBecomeCurrent() =
        runTest(mainDispatcherRule.dispatcher) {
            val generator = FakeGenerator(success())
            val viewModel = createViewModel(generator)

            viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.MEDIUM))
            val requestId = (viewModel.uiState.value.game as CurrentGameState.Generating).requestId
            viewModel.onEvent(GameEvent.ReturnHome)
            runCurrent()

            assertEquals(GameUiStatus.IDLE, viewModel.uiState.value.status)
            assertEquals(0, generator.configurations.size)
            assertTrue(requestId > 0L)
        }

    @Test
    fun replacingAnUnfinishedGameRequiresConfirmationAndCancellationPreservesIt() =
        runTest(mainDispatcherRule.dispatcher) {
            val generator = FakeGenerator(success(), success())
            val viewModel = createViewModel(generator)
            viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
            runCurrent()
            val firstId = viewModel.uiState.value.session?.id

            viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
            assertEquals(GameUiStatus.PAUSED, viewModel.uiState.value.status)
            assertEquals(SudokuDifficulty.EASY, viewModel.uiState.value.pendingReplacementDifficulty)
            viewModel.onEvent(GameEvent.CancelReplaceGame)
            assertEquals(firstId, viewModel.uiState.value.session?.id)
            assertNull(viewModel.uiState.value.pendingReplacementDifficulty)
            assertEquals(1, generator.configurations.size)

            viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
            viewModel.onEvent(GameEvent.ConfirmReplaceGame)
            runCurrent()
            assertEquals(2, generator.configurations.size)
            assertNotEquals(firstId, viewModel.uiState.value.session?.id)
            assertEquals(GameUiStatus.PLAYING, viewModel.uiState.value.status)
            viewModel.onEvent(GameEvent.Pause)
        }

    @Test
    fun failedReplacementGenerationKeepsThePreviousSessionAvailable() = runTest(mainDispatcherRule.dispatcher) {
        val repository = RecordingGameRepository()
        val viewModel = createViewModel(
            FakeGenerator(success(), failure()),
            repository = repository,
        )
        runCurrent()
        viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
        runCurrent()
        val previousId = viewModel.uiState.value.session!!.id

        viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.MEDIUM))
        viewModel.onEvent(GameEvent.ConfirmReplaceGame)
        runCurrent()

        assertEquals(GameUiStatus.PAUSED, viewModel.uiState.value.status)
        assertEquals(previousId, viewModel.uiState.value.session?.id)
        assertTrue(viewModel.uiState.value.message.orEmpty().contains("previous game is still here"))
        assertEquals(1, repository.installed.size)
    }

    @Test
    fun cancellingReplacementGenerationRestoresPreviousSessionInMemory() = runTest(mainDispatcherRule.dispatcher) {
        val repository = RecordingGameRepository()
        val generator = FakeGenerator(success(), success())
        val viewModel = createViewModel(generator, repository = repository)
        runCurrent()
        viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
        runCurrent()
        val previousId = viewModel.uiState.value.session!!.id

        viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.HARD))
        viewModel.onEvent(GameEvent.ConfirmReplaceGame)
        viewModel.onEvent(GameEvent.CancelGeneration)
        runCurrent()

        assertEquals(GameUiStatus.PAUSED, viewModel.uiState.value.status)
        assertEquals(previousId, viewModel.uiState.value.session?.id)
        assertEquals(1, generator.configurations.size)
    }

    @Test
    fun continueResumesTheSameSessionAndMonotonicTimerStopsInBackground() =
        runTest(mainDispatcherRule.dispatcher) {
            val clock = FakeClock()
            val viewModel = createViewModel(FakeGenerator(success()), clock = clock)
            viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
            runCurrent()
            val sessionId = viewModel.uiState.value.session?.id

            clock.now = 1_500L
            advanceTimeBy(1_000L)
            runCurrent()
            assertEquals(1_500L, viewModel.uiState.value.elapsedMillis)

            viewModel.onEvent(GameEvent.AppBackgrounded)
            assertEquals(GameUiStatus.PAUSED, viewModel.uiState.value.status)
            clock.now = 9_000L
            advanceTimeBy(2_000L)
            runCurrent()
            assertEquals(1_500L, viewModel.uiState.value.elapsedMillis)

            viewModel.onEvent(GameEvent.Resume)
            assertEquals(GameUiStatus.PLAYING, viewModel.uiState.value.status)
            assertEquals(sessionId, viewModel.uiState.value.session?.id)
            clock.now = 10_000L
            advanceTimeBy(1_000L)
            runCurrent()
            assertEquals(2_500L, viewModel.uiState.value.elapsedMillis)
            viewModel.onEvent(GameEvent.Pause)
        }

    @Test
    fun completionEmitsOneResultEffectAndLocksGameplay() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = createViewModel(
                generator = FakeGenerator(success(GameFixtures.oneBlankPuzzle)),
            )
            val received = mutableListOf<GameEffect>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.effects.collect(received::add)
            }

            viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
            runCurrent()
            val sessionId = viewModel.uiState.value.session!!.id
            viewModel.onEvent(GameEvent.SelectCell(dev.tien.sudoku.engine.CellIndex(0, 2)))
            viewModel.onEvent(GameEvent.EnterNumber(4))
            viewModel.onEvent(GameEvent.EnterNumber(4))
            runCurrent()

            assertEquals(GameUiStatus.COMPLETED, viewModel.uiState.value.status)
            assertEquals(listOf(GameEffect.ShowGameResult(sessionId)), received.filterIsInstance<GameEffect.ShowGameResult>())
            assertFalse(viewModel.uiState.value.session!!.canUndo)
        }

    @Test
    fun repeatedStartTapDoesNotCreateOverlappingGenerationJobs() =
        runTest(mainDispatcherRule.dispatcher) {
            val generator = FakeGenerator(success(), success())
            val viewModel = createViewModel(generator)
            viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
            val firstRequest = (viewModel.uiState.value.game as CurrentGameState.Generating).requestId
            viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
            val secondRequest = (viewModel.uiState.value.game as CurrentGameState.Generating).requestId
            runCurrent()

            assertEquals(firstRequest, secondRequest)
            assertEquals(1, generator.configurations.size)
            assertEquals(GameUiStatus.PLAYING, viewModel.uiState.value.status)
            viewModel.onEvent(GameEvent.Pause)
        }

    @Test
    fun generatedDifficultyMismatchIsRejectedRatherThanSilentlySubstituted() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = createViewModel(FakeGenerator(success()))
            viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.MEDIUM))
            runCurrent()

            assertEquals(GameUiStatus.GENERATION_FAILED, viewModel.uiState.value.status)
            assertNull(viewModel.uiState.value.session)
            val failure = viewModel.uiState.value.game as CurrentGameState.GenerationFailed
            assertTrue(failure.reason.contains("difficulty"))
        }

    @Test
    fun restoredSessionLoadsPausedAndKeepsElapsedBoardAndNotes() = runTest(mainDispatcherRule.dispatcher) {
        val cell = dev.tien.sudoku.engine.CellIndex(0, 2)
        val saved = dev.tien.sudoku.game.GameSession.create(GameFixtures.easyPuzzle, "restore-vm", 0L)
            .select(cell).toggleInputMode().enterDigit(4, 4_000L)
            .pause(6_500L)
        val repository = RecordingGameRepository(loadResult = CurrentGameLoad.Restored(saved))
        val viewModel = createViewModel(FakeGenerator(success()), repository = repository)

        runCurrent()

        assertEquals(GameUiStatus.PAUSED, viewModel.uiState.value.status)
        assertEquals("restore-vm", viewModel.uiState.value.session?.id)
        assertEquals(6_500L, viewModel.uiState.value.elapsedMillis)
        assertEquals(setOf(4), viewModel.uiState.value.session?.noteDigitsAt(cell))
        assertTrue(repository.installed.isEmpty())
    }

    @Test
    fun newGameAndEachMutationArePersistedInOrder() = runTest(mainDispatcherRule.dispatcher) {
        val repository = RecordingGameRepository()
        val viewModel = createViewModel(FakeGenerator(success()), repository = repository)
        runCurrent() // Finish the initial saved-game check before sending user input.

        viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
        runCurrent()
        val sessionId = viewModel.uiState.value.session!!.id
        assertEquals(listOf(sessionId), repository.installed.map { it.id })

        val cell = dev.tien.sudoku.engine.CellIndex(0, 2)
        viewModel.onEvent(GameEvent.SelectCell(cell))
        viewModel.onEvent(GameEvent.EnterNumber(1))
        viewModel.onEvent(GameEvent.ToggleNotes)
        viewModel.onEvent(GameEvent.EnterNumber(7))
        viewModel.onEvent(GameEvent.Undo)
        runCurrent()

        assertEquals(listOf(sessionId), repository.saved.map { it.id }.distinct())
        assertEquals(1, repository.saved.first { it.mistakeCount == 1 }.mistakeCount)
        assertEquals(emptySet<Int>(), repository.saved.last().noteDigitsAt(cell))
        assertEquals(SudokuInputMode.VALUE, repository.saved.last().inputMode)
        viewModel.onEvent(GameEvent.Pause) // Stop the timer job before runTest drains its scheduler.
        runCurrent()
    }

    @Test
    fun slowStorageCoalescesRapidMutationsAndCommitsTheLatestFullSnapshot() =
        runTest(mainDispatcherRule.dispatcher) {
            val repository = RecordingGameRepository()
            val viewModel = createViewModel(FakeGenerator(success()), repository = repository)
            runCurrent()
            viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
            runCurrent()

            val gate = CompletableDeferred<Unit>()
            repository.saveGate = gate
            repository.saveStarted = CompletableDeferred()
            viewModel.onEvent(GameEvent.SelectCell(dev.tien.sudoku.engine.CellIndex(0, 2)))
            runCurrent()
            repository.saveStarted!!.await()

            var latest = dev.tien.sudoku.engine.CellIndex(0, 2)
            repeat(50) { offset ->
                latest = dev.tien.sudoku.engine.CellIndex.fromFlatIndex((offset + 20) % 81)
                viewModel.onEvent(GameEvent.SelectCell(latest))
            }
            assertTrue(viewModel.uiState.value.isPersistenceSaving)
            assertTrue(repository.saved.isEmpty())

            gate.complete(Unit)
            runCurrent()
            assertEquals(2, repository.saved.size) // in-flight snapshot + one coalesced latest snapshot
            assertEquals(latest, repository.saved.last().selectedCell)
            assertTrue(repository.saved.last().undoDepth >= 0)
            assertFalse(viewModel.uiState.value.isPersistenceSaving)
            viewModel.onEvent(GameEvent.Pause)
            runCurrent()
        }

    @Test
    fun completionStaysBehindPendingSnapshotAndCannotBeDropped() = runTest(mainDispatcherRule.dispatcher) {
        val repository = RecordingGameRepository()
        val viewModel = createViewModel(
            FakeGenerator(success(GameFixtures.oneBlankPuzzle)),
            repository = repository,
        )
        runCurrent()
        val effects = mutableListOf<GameEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect(effects::add) }
        viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
        runCurrent()

        val gate = CompletableDeferred<Unit>()
        repository.saveGate = gate
        repository.saveStarted = CompletableDeferred()
        viewModel.onEvent(GameEvent.SelectCell(dev.tien.sudoku.engine.CellIndex(0, 2)))
        runCurrent()
        repository.saveStarted!!.await()
        viewModel.onEvent(GameEvent.EnterNumber(4))
        runCurrent()
        assertEquals(0, repository.completionCount)
        assertTrue(effects.filterIsInstance<GameEffect.ShowGameResult>().isEmpty())

        gate.complete(Unit)
        runCurrent()
        assertEquals(1, repository.completionCount)
        assertEquals(listOf(GameEffect.ShowGameResult(viewModel.uiState.value.session!!.id)), effects.filterIsInstance<GameEffect.ShowGameResult>())
        assertTrue(repository.operationOrder.indexOfFirst { it.startsWith("save:") } <
            repository.operationOrder.indexOfFirst { it.startsWith("complete:") })
    }

    @Test
    fun databaseWriteFailureRemainsVisibleUntilLatestStateRetrySucceeds() = runTest(mainDispatcherRule.dispatcher) {
        val repository = RecordingGameRepository(
            saveResults = listOf(
                PersistenceWriteResult.Failed("disk unavailable"),
                PersistenceWriteResult.Saved,
            ),
        )
        val viewModel = createViewModel(FakeGenerator(success()), repository = repository)
        runCurrent()
        viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
        runCurrent()
        val cell = dev.tien.sudoku.engine.CellIndex(0, 2)
        viewModel.onEvent(GameEvent.SelectCell(cell))
        viewModel.onEvent(GameEvent.EnterNumber(1))
        runCurrent()

        assertTrue(viewModel.uiState.value.persistenceMessage.orEmpty().contains("disk unavailable"))
        viewModel.onEvent(GameEvent.RetryPersistence)
        runCurrent()
        assertNull(viewModel.uiState.value.persistenceMessage)
        assertEquals(1, repository.saved.last().mistakeCount)
        viewModel.onEvent(GameEvent.Pause)
        runCurrent()
    }

    @Test
    fun replacementInstallRemainsOrderedAfterPreviousSessionCheckpoint() = runTest(mainDispatcherRule.dispatcher) {
        val repository = RecordingGameRepository()
        val viewModel = createViewModel(FakeGenerator(success(), success()), repository = repository)
        runCurrent()
        viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
        runCurrent()
        val oldId = viewModel.uiState.value.session!!.id

        val gate = CompletableDeferred<Unit>()
        repository.saveGate = gate
        repository.saveStarted = CompletableDeferred()
        viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
        viewModel.onEvent(GameEvent.ConfirmReplaceGame)
        runCurrent()
        repository.saveStarted!!.await()
        val newId = viewModel.uiState.value.session!!.id
        assertNotEquals(oldId, newId)

        gate.complete(Unit)
        runCurrent()
        val oldSaveIndex = repository.operationOrder.indexOf("save:$oldId")
        val newInstallIndex = repository.operationOrder.indexOf("install:$newId")
        assertTrue(oldSaveIndex >= 0 && newInstallIndex > oldSaveIndex)
        assertEquals(newId, repository.installed.last().id)
        viewModel.onEvent(GameEvent.Pause)
        runCurrent()
    }

    @Test
    fun boundedQueueReportsPressureAndRetryPersistsCurrentReplacement() = runTest(mainDispatcherRule.dispatcher) {
        val repository = RecordingGameRepository()
        val generator = FakeGenerator(*Array(40) { success() })
        val viewModel = createViewModel(generator, repository = repository)
        runCurrent()
        val installGate = CompletableDeferred<Unit>()
        repository.installGate = installGate
        repository.installStarted = CompletableDeferred()
        viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
        runCurrent()
        repository.installStarted!!.await()

        repeat(25) {
            if (viewModel.uiState.value.persistenceMessage != null) return@repeat
            viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
            viewModel.onEvent(GameEvent.ConfirmReplaceGame)
            runCurrent()
        }
        val latestId = viewModel.uiState.value.session!!.id
        assertTrue(viewModel.uiState.value.persistenceMessage.orEmpty().contains("queue is full"))
        assertTrue(viewModel.uiState.value.isPersistenceSaving)

        installGate.complete(Unit)
        runCurrent()
        assertEquals(latestId, viewModel.uiState.value.session?.id)
        assertEquals(latestId, repository.installed.last().id)
        assertNull(viewModel.uiState.value.persistenceMessage)
        viewModel.onEvent(GameEvent.Pause)
        runCurrent()
    }

    @Test
    fun damagedSnapshotBlocksNewGameUntilExplicitDiscard() = runTest(mainDispatcherRule.dispatcher) {
        val repository = RecordingGameRepository(
            loadResult = CurrentGameLoad.InvalidSnapshot("broken-id", "unsupported snapshot schema"),
        )
        val generator = FakeGenerator(success())
        val viewModel = createViewModel(generator, repository = repository)
        runCurrent()

        assertEquals("broken-id", viewModel.uiState.value.invalidSnapshotId)
        viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
        runCurrent()
        assertEquals(0, generator.configurations.size)

        viewModel.onEvent(GameEvent.DiscardInvalidSavedGame)
        runCurrent()
        assertEquals(listOf("broken-id"), repository.discarded)
        assertNull(viewModel.uiState.value.invalidSnapshotId)
        viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
        runCurrent()
        assertEquals(GameUiStatus.PLAYING, viewModel.uiState.value.status)
        viewModel.onEvent(GameEvent.Pause)
        runCurrent()
    }

    @Test
    fun resultNavigationWaitsForIdempotentCompletionPersistence() = runTest(mainDispatcherRule.dispatcher) {
        val repository = RecordingGameRepository(
            completionResults = listOf(
                CompletionWriteResult.Failed("database temporarily unavailable"),
                CompletionWriteResult.Recorded,
                CompletionWriteResult.AlreadyRecorded,
            ),
        )
        val viewModel = createViewModel(
            FakeGenerator(success(GameFixtures.oneBlankPuzzle)),
            repository = repository,
        )
        runCurrent() // The real Home screen waits for this restore gate before enabling New Game.
        val effects = mutableListOf<GameEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effects.collect(effects::add) }
        viewModel.onEvent(GameEvent.StartNewGame(SudokuDifficulty.EASY))
        runCurrent()
        viewModel.onEvent(GameEvent.SelectCell(dev.tien.sudoku.engine.CellIndex(0, 2)))
        viewModel.onEvent(GameEvent.EnterNumber(4))
        runCurrent()

        assertEquals(GameUiStatus.COMPLETED, viewModel.uiState.value.status)
        assertTrue(viewModel.uiState.value.persistenceMessage.orEmpty().contains("wasn't saved"))
        assertTrue(effects.filterIsInstance<GameEffect.ShowGameResult>().isEmpty())

        viewModel.onEvent(GameEvent.RetryPersistence)
        runCurrent()
        assertEquals(1, effects.filterIsInstance<GameEffect.ShowGameResult>().size)
        viewModel.onEvent(GameEvent.RetryPersistence)
        runCurrent()
        assertEquals(1, effects.filterIsInstance<GameEffect.ShowGameResult>().size)
        assertEquals(3, repository.completionCount)
    }

    private fun createViewModel(
        generator: FakeGenerator,
        clock: FakeClock = FakeClock(),
        repository: GameRepository = dev.tien.sudoku.data.NoOpGameRepository,
    ) = GameViewModel(
        puzzleGenerator = generator,
        workerDispatcher = mainDispatcherRule.dispatcher,
        timeSource = clock,
        seedSource = SequenceSeedSource(),
        sessionIdSource = SequenceSessionIdSource(),
        gameRepository = repository,
        persistenceDispatcher = mainDispatcherRule.dispatcher,
        epochTimeMillis = { 1_700_000_000_000L },
    )

    private fun success(puzzle: dev.tien.sudoku.engine.model.SudokuPuzzle = GameFixtures.easyPuzzle) =
        GenerationResult.Success(
            puzzle = puzzle,
            assessment = dev.tien.sudoku.engine.rating.DifficultyAssessment(
                difficulty = puzzle.difficulty,
                logicalSteps = 0,
                techniquesUsed = emptySet(),
                searchNodes = 0,
                emptyCells = puzzle.givens.emptyCellCount,
                requiredGuessing = false,
            ),
            metrics = GenerationMetrics(1, 1, 1, 1, 1, null),
        )

    private fun failure() = GenerationResult.Failure(
        reason = GenerationFailureReason.DIFFICULTY_NOT_REACHED,
        metrics = GenerationMetrics(1, 10, 10, 4, 100, null),
    )

    private class FakeGenerator(vararg results: GenerationResult) : GamePuzzleGenerator {
        val configurations = mutableListOf<GenerationConfiguration>()
        private val queuedResults = ArrayDeque(results.toList())
        override fun generate(
            configuration: GenerationConfiguration,
            cancellation: CancellationSignal,
        ): GenerationResult {
            configurations += configuration
            return queuedResults.removeFirst()
        }
    }

    private class FakeClock(var now: Long = 0L) : MonotonicTimeSource {
        override fun nowMillis(): Long = now
    }

    private class SequenceSeedSource : GameSeedSource {
        private var next = 100L
        override fun nextSeed(): Long = next++
    }

    private class SequenceSessionIdSource : GameSessionIdSource {
        private var next = 1
        override fun nextId(): String = "session-${next++}"
    }

    private class RecordingGameRepository(
        var loadResult: CurrentGameLoad = CurrentGameLoad.None,
        completionResults: List<CompletionWriteResult> = listOf(CompletionWriteResult.Recorded),
        saveResults: List<PersistenceWriteResult> = emptyList(),
    ) : GameRepository {
        val installed = mutableListOf<dev.tien.sudoku.game.GameSession>()
        val saved = mutableListOf<dev.tien.sudoku.game.GameSession>()
        val completed = mutableListOf<dev.tien.sudoku.game.GameSession>()
        val discarded = mutableListOf<String>()
        val operationOrder = mutableListOf<String>()
        var completionCount = 0
        private val outcomes = ArrayDeque(completionResults)
        private val saveOutcomes = ArrayDeque(saveResults)
        var saveGate: CompletableDeferred<Unit>? = null
        var saveStarted: CompletableDeferred<Unit>? = null
        var installGate: CompletableDeferred<Unit>? = null
        var installStarted: CompletableDeferred<Unit>? = null

        override suspend fun loadCurrentGame() = loadResult
        override suspend fun installNewGame(session: dev.tien.sudoku.game.GameSession, nowMonotonicMillis: Long): PersistenceWriteResult {
            operationOrder += "install:${session.id}"
            installStarted?.complete(Unit)
            installGate?.let { gate -> installGate = null; gate.await() }
            installed += session
            return PersistenceWriteResult.Saved
        }
        override suspend fun saveCurrentGame(session: dev.tien.sudoku.game.GameSession, nowMonotonicMillis: Long): PersistenceWriteResult {
            operationOrder += "save:${session.id}"
            saveStarted?.complete(Unit)
            saveGate?.let { gate -> saveGate = null; gate.await() }
            saved += session
            return if (saveOutcomes.isEmpty()) PersistenceWriteResult.Saved else saveOutcomes.removeFirst()
        }
        override suspend fun recordCompletion(session: dev.tien.sudoku.game.GameSession, completedAtEpochMillis: Long): CompletionWriteResult {
            operationOrder += "complete:${session.id}"
            completed += session
            completionCount++
            return if (outcomes.isEmpty()) CompletionWriteResult.AlreadyRecorded else outcomes.removeFirst()
        }
        override suspend fun abandonCurrentGame(sessionId: String): PersistenceWriteResult = PersistenceWriteResult.Saved
        override suspend fun discardInvalidGame(sessionId: String): PersistenceWriteResult {
            discarded += sessionId
            loadResult = CurrentGameLoad.None
            return PersistenceWriteResult.Saved
        }
        override fun observeHistory(): Flow<List<CompletedGame>> = flowOf(emptyList())
        override fun observeStatistics(): Flow<GameHistoryStatistics> = flowOf(
            GameHistoryStatistics(0, null, null, 0, 0, emptyMap()),
        )
    }
}
