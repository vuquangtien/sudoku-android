package dev.tien.sudoku.engine

import dev.tien.sudoku.engine.model.BoardCreationResult
import dev.tien.sudoku.engine.model.PuzzleCreationResult
import dev.tien.sudoku.engine.model.SolutionCreationResult
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.model.SudokuPuzzle
import dev.tien.sudoku.engine.model.SudokuSolution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuPuzzleTest {
    @Test
    fun createsOnlyAConsistentUniquePuzzle() {
        val puzzle = SudokuFixtures.puzzle()
        assertEquals(SudokuFixtures.uniquePuzzle, puzzle.givens)
        assertEquals(SudokuFixtures.knownSolution, puzzle.solution.board)
        assertEquals(SudokuDifficulty.EASY, puzzle.difficulty)
        assertEquals(41L, puzzle.seed)
        assertTrue(puzzle.isGiven(CellIndex(0, 0)))
        assertTrue(!puzzle.isGiven(CellIndex(0, 2)))
    }

    @Test
    fun rejectsPuzzleGivensThatDisagreeWithTheProvidedSolution() {
        val result = SudokuPuzzle.verify(
            givens = SudokuFixtures.unsolvablePuzzle,
            solutionBoard = SudokuFixtures.knownSolution,
            difficulty = SudokuDifficulty.EASY,
        )
        assertTrue(result is PuzzleCreationResult.GivenDoesNotMatchSolution)
    }

    @Test
    fun rejectsConflictingGivensBeforeSearching() {
        val invalid = (
            SudokuBoard.EMPTY.withValue(CellIndex(0, 0), 5) as BoardCreationResult.Created
            ).board.withValue(CellIndex(0, 1), 5) as BoardCreationResult.Created
        val result = SudokuPuzzle.verify(
            invalid.board,
            SudokuFixtures.knownSolution,
            SudokuDifficulty.EASY,
        )
        assertTrue(result is PuzzleCreationResult.ConflictingGivens)
    }

    @Test
    fun rejectsAValidSolutionBoardThatIsIncomplete() {
        val result = SudokuSolution.create(SudokuFixtures.uniquePuzzle)
        assertTrue(result is SolutionCreationResult.InvalidBoard)
        val puzzleResult = SudokuPuzzle.verify(
            givens = SudokuFixtures.uniquePuzzle,
            solutionBoard = SudokuFixtures.uniquePuzzle,
            difficulty = SudokuDifficulty.EASY,
        )
        assertTrue(puzzleResult is PuzzleCreationResult.InvalidSolution)
    }

    @Test
    fun refusesToLabelAnEmptyGridAsAUniquePuzzle() {
        val result = SudokuPuzzle.verify(
            givens = SudokuBoard.EMPTY,
            solutionBoard = SudokuFixtures.knownSolution,
            difficulty = SudokuDifficulty.EASY,
        )
        assertTrue(result is PuzzleCreationResult.NotUniquelySolvable)
    }

    @Test
    fun distinguishesUnverifiedUniquenessFromAnActuallyNonUniquePuzzle() {
        val result = SudokuPuzzle.verify(
            givens = SudokuFixtures.uniquePuzzle,
            solutionBoard = SudokuFixtures.knownSolution,
            difficulty = SudokuDifficulty.EASY,
            maxSearchNodes = 1,
        )
        assertTrue(result is PuzzleCreationResult.VerificationIncomplete)
    }

    @Test
    fun refusesAnIncorrectDifficultyLabel() {
        val result = SudokuPuzzle.verify(
            givens = SudokuFixtures.uniquePuzzle,
            solutionBoard = SudokuFixtures.knownSolution,
            difficulty = SudokuDifficulty.HARD,
        )
        assertEquals(
            PuzzleCreationResult.DifficultyMismatch(
                requested = SudokuDifficulty.HARD,
                assessed = SudokuDifficulty.EASY,
            ),
            result,
        )
    }
}
