package dev.tien.sudoku.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tien.sudoku.data.room.GameEntityMapper
import dev.tien.sudoku.data.room.RoomGameRepository
import dev.tien.sudoku.data.room.SudokuDatabase
import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.model.BoardCreationResult
import dev.tien.sudoku.engine.model.PuzzleCreationResult
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.model.SudokuPuzzle
import dev.tien.sudoku.game.GameSession
import dev.tien.sudoku.game.GameSessionStatus
import dev.tien.sudoku.game.SudokuInputMode
import dev.tien.sudoku.game.GameModeConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomPersistenceIntegrationTest {
    private lateinit var database: SudokuDatabase
    private lateinit var repository: RoomGameRepository

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, SudokuDatabase::class.java).build()
        repository = RoomGameRepository(
            database = database,
            epochTimeMillis = { 1_700_000_000_000L },
            ioDispatcher = Dispatchers.IO,
            validationDispatcher = Dispatchers.Default,
        )
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun roomRestoresBoardNotesUndoCountersAndTimerPaused() = runBlocking {
        val cell = CellIndex(0, 2)
        val session = GameSession.create(easyPuzzle(), "room-round-trip", 1_000L)
            .select(cell).toggleInputMode().enterDigit(4, 2_000L)
            .toggleInputMode().enterDigit(1, 4_000L).undo()

        assertEquals(PersistenceWriteResult.Saved, repository.installNewGame(session, 8_500L))
        val loaded = repository.loadCurrentGame() as CurrentGameLoad.Restored

        assertEquals(GameSessionStatus.PAUSED, loaded.session.status)
        assertEquals(session.currentBoard, loaded.session.currentBoard)
        assertEquals(setOf(4), loaded.session.noteDigitsAt(cell))
        assertEquals(7_500L, loaded.session.elapsedActiveTimeAt(99_000L))
        assertEquals(session.mistakeCount, loaded.session.mistakeCount)
        assertEquals(session.hintCount, loaded.session.hintCount)
        assertEquals(session.undoDepth, loaded.session.undoDepth)
        assertEquals(SudokuInputMode.NOTES, loaded.session.inputMode)
        assertTrue(!loaded.session.canRedo) // Restore is paused; resume permits the persisted redo.

        val redone = loaded.session.resume(100_000L).redo()
        assertEquals(1, redone.currentBoard[cell])
        assertEquals(1, redone.mistakeCount)
        val resumedAndUndone = redone.undo()
        assertEquals(0, resumedAndUndone.currentBoard[cell])
        assertEquals(setOf(4), resumedAndUndone.noteDigitsAt(cell))
    }

    @Test
    fun completionIsTransactionalIdempotentAndRetiresOnlyItsActiveSession() = runBlocking {
        val puzzle = oneBlankPuzzle()
        val started = GameSession.create(puzzle, "completion-idempotency", 0L)
        assertEquals(PersistenceWriteResult.Saved, repository.installNewGame(started, 0L))
        val completed = started.select(CellIndex(0, 2)).enterDigit(5, 1_200L).enterDigit(4, 2_400L)
        assertEquals(GameSessionStatus.COMPLETED, completed.status)

        assertEquals(CompletionWriteResult.Recorded, repository.recordCompletion(completed, 50_000L))
        assertEquals(CompletionWriteResult.AlreadyRecorded, repository.recordCompletion(completed, 51_000L))
        assertEquals(CurrentGameLoad.None, repository.loadCurrentGame())
        val history = repository.observeHistory().first()
        assertEquals(1, history.size)
        assertEquals("completion-idempotency", history.single().sessionId)
        assertEquals(2_400L, history.single().elapsedMillis)
        assertEquals(1, history.single().mistakes)
        val statistics = repository.observeStatistics().first()
        assertEquals(1, statistics.completedGames)
        assertEquals(1, statistics.gamesByDifficulty["EASY"])
        assertEquals(1, statistics.gamesByMode["CLASSIC"])
        assertEquals(2_400L, statistics.byMode.getValue("CLASSIC").bestElapsedMillis)
        assertEquals(2_400L, statistics.totalActiveMillis)
        assertEquals(2_400L, statistics.byDifficulty.getValue("EASY").bestElapsedMillis)
        assertEquals(2_400L, statistics.byDifficulty.getValue("EASY").averageElapsedMillis)
        assertEquals(1, statistics.totalAttempts)
        assertEquals(1, statistics.trackedVictories)
        assertEquals(1.0, statistics.winRate!!, 0.0001)
        assertEquals(25L, database.playerProfileDao().get()?.totalXp)
        assertEquals(1, database.gameAttemptDao().getAll().size)
        assertEquals(25, history.single().xpAwarded)
        assertEquals(1, statistics.trackedTotalMistakes)
        assertEquals(1.0, statistics.trackedAverageMistakes!!, 0.0001)

        val second = GameSession.create(oneBlankPuzzle(SudokuDifficulty.MEDIUM), "medium-history", 0L)
            .select(CellIndex(0, 2)).enterDigit(4, 1_500L)
        assertEquals(PersistenceWriteResult.Saved, repository.installNewGame(second, 0L))
        assertEquals(CompletionWriteResult.Recorded, repository.recordCompletion(second, 60_000L))
        val combined = repository.observeStatistics().first()
        assertEquals(2, combined.completedGames)
        assertEquals(2, combined.totalAttempts)
        assertEquals(3_900L, combined.totalActiveMillis)
        assertEquals(1_950L, combined.averageElapsedMillis)
        assertEquals(1_500L, combined.bestElapsedMillis)
        assertEquals(1, combined.byDifficulty.getValue("MEDIUM").gameCount)
        assertEquals("medium-history", repository.observeHistory().first().first().sessionId)
        assertEquals(listOf("medium-history"), repository.observeHistoryFiltered("MEDIUM").first().map { it.sessionId })
    }

    @Test
    fun roomRestoresDailyModeAndRecordsCompletedModeStatistics() = runBlocking {
        val date = java.time.LocalDate.parse("2026-12-17")
        val config = GameModeConfig.daily(SudokuDifficulty.EASY, date)
        val started = GameSession.create(oneBlankPuzzle(), "daily-room", 100L, modeConfig = config)
        assertEquals(PersistenceWriteResult.Saved, repository.installNewGame(started, 100L))
        val restored = (repository.loadCurrentGame() as CurrentGameLoad.Restored).session
        assertEquals(config, restored.modeConfig)
        val completed = restored.resume(200L).select(CellIndex(0, 2)).enterDigit(4, 1_200L)
        assertEquals(CompletionWriteResult.Recorded, repository.recordCompletion(completed, 5_000L))
        val rows = repository.observeHistory().first()
        assertEquals("DAILY_CHALLENGE", rows.single().modeId)
        assertEquals("COMPLETED", rows.single().status)
        assertEquals(1_250, rows.single().score)
        assertEquals(1, repository.observeStatistics().first().gamesByMode["DAILY_CHALLENGE"])
        assertEquals(1_000L, repository.observeStatistics().first().byMode.getValue("DAILY_CHALLENGE").averageElapsedMillis)
        assertEquals(60, repository.observeHistory().first().single().xpAwarded)
        assertEquals(25, repository.observeHistory().first().single().dailyBonusXp)
        assertEquals(1, database.dailyCompletionDao().getAll().size)
        assertEquals(60L, database.playerProfileDao().get()?.totalXp)

        val replay = GameSession.create(oneBlankPuzzle(), "daily-room-replay", 100L, modeConfig = config)
        assertEquals(PersistenceWriteResult.Saved, repository.installNewGame(replay, 100L))
        val replayCompleted = replay.select(CellIndex(0, 2)).enterDigit(4, 800L)
        assertEquals(CompletionWriteResult.Recorded, repository.recordCompletion(replayCompleted, 6_000L))
        assertEquals(25, repository.observeHistory().first().first().xpAwarded)
        assertEquals(0, repository.observeHistory().first().first().dailyBonusXp)
        assertEquals(1, database.dailyCompletionDao().getAll().size)
        assertEquals(85L, database.playerProfileDao().get()?.totalXp)
        assertEquals(700L, repository.observeProgression().first().dailyPersonalBestByDifficulty.getValue("EASY"))
    }

    @Test
    fun staleSessionWritesCannotReplaceNewActiveSessionAndAbandonIsNotAWin() = runBlocking {
        val old = GameSession.create(easyPuzzle(), "old-session", 0L)
        val newest = GameSession.create(easyPuzzle(), "new-session", 0L)
        repository.installNewGame(old, 0L)
        repository.installNewGame(newest, 0L)

        assertEquals(PersistenceWriteResult.StaleSession, repository.saveCurrentGame(old, 2_000L))
        assertEquals("new-session", (repository.loadCurrentGame() as CurrentGameLoad.Restored).session.id)
        assertEquals(PersistenceWriteResult.Saved, repository.abandonCurrentGame("new-session"))
        assertEquals(CurrentGameLoad.None, repository.loadCurrentGame())
        assertTrue(repository.observeHistory().first().isEmpty())
        val attempts = database.gameAttemptDao().getAll().associateBy { it.sessionId }
        assertEquals("ABANDONED", attempts.getValue("old-session").status)
        assertEquals("ABANDONED", attempts.getValue("new-session").status)
        assertEquals(0, attempts.values.count { it.status == "COMPLETED" })
    }

    @Test
    fun invalidStoredBoardIsReportedAndKeptUntilExplicitDiscard() = runBlocking {
        val session = GameSession.create(easyPuzzle(), "corrupt-session", 0L)
        val (validEntity, undo) = GameEntityMapper.toActiveEntities(
            session.snapshotForPersistence(0L),
            createdAtEpochMillis = 10L,
            updatedAtEpochMillis = 10L,
            revision = 0L,
        )
        val malformed = validEntity.copy(currentBoard = "630070000" + validEntity.currentBoard.drop(9))
        database.activeGameDao().insert(malformed)
        if (undo.isNotEmpty()) database.activeGameUndoDao().insertAll(undo)

        val result = repository.loadCurrentGame()
        assertTrue(result is CurrentGameLoad.InvalidSnapshot)
        assertEquals("corrupt-session", (database.activeGameDao().getCurrent())?.sessionId)
        assertEquals(PersistenceWriteResult.Saved, repository.discardInvalidGame("corrupt-session"))
        assertEquals(CurrentGameLoad.None, repository.loadCurrentGame())
    }

    private fun easyPuzzle() = createPuzzle(
        arrayOf(
            "530070000", "600195000", "098000060", "800060003", "400803001",
            "700020006", "060000280", "000419005", "000080079",
        ),
    )

    private fun oneBlankPuzzle(difficulty: SudokuDifficulty = SudokuDifficulty.EASY) = createPuzzle(
        arrayOf(
            "530678912", "672195348", "198342567", "859761423", "426853791",
            "713924856", "961537284", "287419635", "345286179",
        ), difficulty,
    )

    private fun createPuzzle(givens: Array<String>, difficulty: SudokuDifficulty = SudokuDifficulty.EASY): SudokuPuzzle {
        val solution = board(
            "534678912", "672195348", "198342567", "859761423", "426853791",
            "713924856", "961537284", "287419635", "345286179",
        )
        return when (
            val result = SudokuPuzzle.verify(
                board(*givens), solution, difficulty, seed = 7L,
            )
        ) {
            is PuzzleCreationResult.Created -> result.puzzle
            else -> error("Integration fixture must be a valid unique puzzle: $result")
        }
    }

    private fun board(vararg rows: String): SudokuBoard =
        (SudokuBoard.fromValues(rows.flatMap { row -> row.map(Char::digitToInt) }) as BoardCreationResult.Created).board
}
