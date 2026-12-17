package dev.tien.sudoku.engine

import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.rating.DifficultyAssessmentResult
import dev.tien.sudoku.engine.rating.DifficultyRater
import dev.tien.sudoku.engine.solver.CancellationSignal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DifficultyRaterTest {
    private val rater = DifficultyRater()

    @Test
    fun completedBoardRatesEasyWithoutSearch() {
        val result = rater.assess(SudokuFixtures.knownSolution)
        assertTrue(result is DifficultyAssessmentResult.Rated)
        val assessment = (result as DifficultyAssessmentResult.Rated).assessment
        assertEquals(SudokuDifficulty.EASY, assessment.difficulty)
        assertFalse(assessment.requiredGuessing)
        assertEquals(0L, assessment.searchNodes)
    }

    @Test
    fun singlesSolveTheKnownTeachingPuzzle() {
        val result = rater.assess(SudokuFixtures.uniquePuzzle)
        assertTrue(result is DifficultyAssessmentResult.Rated)
        val assessment = (result as DifficultyAssessmentResult.Rated).assessment
        assertEquals(SudokuDifficulty.EASY, assessment.difficulty)
        assertFalse(assessment.requiredGuessing)
        assertTrue(assessment.logicalSteps > 0)
    }

    @Test
    fun recognizesAStalledValidButUnsolvableGrid() {
        val result = rater.assess(SudokuFixtures.unsolvablePuzzle)
        assertTrue(result is DifficultyAssessmentResult.Unsolvable)
    }

    @Test
    fun propagatesCancellation() {
        val result = rater.assess(
            SudokuFixtures.uniquePuzzle,
            cancellation = CancellationSignal { true },
        )
        assertTrue(result is DifficultyAssessmentResult.Cancelled)
    }
}
