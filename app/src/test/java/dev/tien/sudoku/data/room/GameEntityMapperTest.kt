package dev.tien.sudoku.data.room

import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.game.GameFixtures
import dev.tien.sudoku.game.GameSession
import dev.tien.sudoku.game.GameSessionStatus
import dev.tien.sudoku.game.SudokuInputMode
import dev.tien.sudoku.game.GameModeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GameEntityMapperTest {
    @Test
    fun modeConfigurationPersistsInTheActiveRoomSnapshot() {
        val config = GameModeConfig.timeAttack(GameFixtures.easyPuzzle.difficulty, 300_000L)
        val session = GameSession.create(GameFixtures.easyPuzzle, "timed-restore", 0L, modeConfig = config)
        val (entity, undo) = GameEntityMapper.toActiveEntities(session.snapshotForPersistence(12_000L), 1L, 2L, 0L)
        val restored = GameEntityMapper.restoreSession(entity, undo)
        assertEquals(config, restored.modeConfig)
        assertEquals("TIME_ATTACK", entity.modeId)
        assertEquals(300_000L, entity.timeLimitMillis)
    }

    @Test
    fun activeGameAndUndoStateRoundTripIntoPausedSession() {
        val cell = CellIndex(0, 2)
        val active = GameSession.create(GameFixtures.easyPuzzle, "stored-1", 0L)
            .select(cell)
            .toggleInputMode()
            .enterDigit(4, 3_000L)
        val snapshot = active.snapshotForPersistence(8_500L)
        val (entity, undo) = GameEntityMapper.toActiveEntities(
            snapshot = snapshot,
            createdAtEpochMillis = 100L,
            updatedAtEpochMillis = 200L,
            revision = 5L,
        )

        val restored = GameEntityMapper.restoreSession(entity, undo)

        assertEquals("stored-1", restored.id)
        assertEquals(GameSessionStatus.PAUSED, restored.status)
        assertEquals(GameFixtures.easyPuzzle, restored.puzzle)
        assertEquals(active.currentBoard, restored.currentBoard)
        assertEquals(setOf(4), restored.noteDigitsAt(cell))
        assertEquals(8_500L, restored.elapsedActiveTimeAt(900_000L))
        assertEquals(1, restored.undoDepth)
        assertEquals(SudokuInputMode.NOTES, restored.inputMode)
        val undone = restored.resume(20_000L).undo()
        assertEquals(0, undone.currentBoard[cell])
        assertEquals(emptySet<Int>(), undone.noteDigitsAt(cell))
    }

    @Test
    fun mapperRoundTripsRedoBranch() {
        val cell = CellIndex(0, 2)
        val current = GameSession.create(GameFixtures.easyPuzzle, "redo-map", 0L)
            .select(cell).enterDigit(1, 1_000L).undo()
        val snapshot = current.snapshotForPersistence(2_000L)
        val (entity, undo) = GameEntityMapper.toActiveEntities(snapshot, 10L, 20L, 2L)
        val restored = GameEntityMapper.restoreSession(entity, undo)
        assertEquals(false, restored.canRedo)
        val resumed = restored.resume(3_000L)
        assertEquals(true, resumed.canRedo)
        assertEquals(1, resumed.redo().currentBoard[cell])
        assertEquals(1, resumed.redo().mistakeCount)
    }

    @Test
    fun mapperRejectsUnsupportedSchemaAndSnapshotThatChangesGiven() {
        val session = GameSession.create(GameFixtures.easyPuzzle, "stored-2", 0L)
        val (entity, undo) = GameEntityMapper.toActiveEntities(
            session.snapshotForPersistence(0L),
            createdAtEpochMillis = 100L,
            updatedAtEpochMillis = 100L,
            revision = 0L,
        )

        assertThrows(IllegalArgumentException::class.java) {
            GameEntityMapper.restoreSession(entity.copy(snapshotSchemaVersion = 99), undo)
        }
        assertThrows(IllegalArgumentException::class.java) {
            GameEntityMapper.restoreSession(entity.copy(currentBoard = "630070000" + entity.currentBoard.drop(9)), undo)
        }
    }
}
