package dev.tien.sudoku.data

import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.game.GameFixtures
import dev.tien.sudoku.game.GameModeConfig
import dev.tien.sudoku.game.GameSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PersonalBestTest {
    @Test
    fun previousBestUsesOnlyPriorCompletedResultForSameModeAndDifficulty() {
        val session = GameSession.create(GameFixtures.oneBlankPuzzle, "current", 0L)
            .select(CellIndex(0, 2)).enterDigit(4, 10_000L)
        val history = listOf(
            completed("current", 1_000L), // Excluded even if corrupt/duplicated in the query result.
            completed("classic-prior", 12_000L),
            completed("hard-prior", 3_000L, difficulty = "HARD"),
            completed("failed-prior", 2_000L, status = "FAILED_TIME_EXPIRED"),
            completed("other-mode", 1_000L, modeId = "ZEN"),
        )
        assertEquals(12_000L, previousPersonalBestMillis(session, history))
    }

    @Test
    fun noComparablePriorResultHasNoPersonalBest() {
        val session = GameSession.create(GameFixtures.oneBlankPuzzle, "current", 0L)
            .select(CellIndex(0, 2)).enterDigit(4, 10_000L)
        assertNull(previousPersonalBestMillis(session, emptyList()))
    }

    private fun completed(
        id: String,
        elapsed: Long,
        difficulty: String = "EASY",
        status: String = "COMPLETED",
        modeId: String = "CLASSIC",
    ) = CompletedGame(id, difficulty, elapsed, 0, 0, 1L, status, modeId)
}
