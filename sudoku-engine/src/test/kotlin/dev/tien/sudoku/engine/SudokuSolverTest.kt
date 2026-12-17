package dev.tien.sudoku.engine

import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.solver.CancellationSignal
import dev.tien.sudoku.engine.solver.SolutionCountResult
import dev.tien.sudoku.engine.solver.SolveResult
import dev.tien.sudoku.engine.solver.SudokuSolver
import dev.tien.sudoku.engine.validation.BoardValidation
import dev.tien.sudoku.engine.validation.SudokuValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuSolverTest {
    private val solver = SudokuSolver()

    @Test
    fun solvesKnownUniquePuzzleAndPreservesEveryGiven() {
        val original = SudokuFixtures.uniquePuzzle
        val result = solver.solve(original)
        assertTrue(result is SolveResult.Solved)
        val solved = (result as SolveResult.Solved).solution.board

        assertEquals(SudokuFixtures.knownSolution, solved)
        assertEquals(BoardValidation.Complete, SudokuValidator.validate(solved))
        assertGivensMatch(original, solved)
        assertEquals(SudokuFixtures.uniquePuzzle, original)
    }

    @Test
    fun countsKnownPuzzleAsUniqueAfterExhaustingSearch() {
        val result = solver.countSolutions(SudokuFixtures.uniquePuzzle, limit = 2)
        assertTrue(result is SolutionCountResult.Completed)
        result as SolutionCountResult.Completed
        assertEquals(1, result.solutionCount)
        assertEquals(SudokuFixtures.knownSolution, result.solutions.single().board)
    }

    @Test
    fun reportsLocallyValidUnsolvablePuzzleAsZeroSolutions() {
        assertTrue(SudokuValidator.validate(SudokuFixtures.unsolvablePuzzle) is BoardValidation.Incomplete)
        val result = solver.countSolutions(SudokuFixtures.unsolvablePuzzle, limit = 2)
        assertTrue(result is SolutionCountResult.Completed)
        assertEquals(0, (result as SolutionCountResult.Completed).solutionCount)
        assertTrue(solver.solve(SudokuFixtures.unsolvablePuzzle) is SolveResult.NoSolution)
    }

    @Test
    fun countsMultipleSolutionsAndStopsAtTwo() {
        val result = solver.countSolutions(SudokuBoard.EMPTY, limit = 2)
        assertTrue(result is SolutionCountResult.LimitReached)
        result as SolutionCountResult.LimitReached
        assertEquals(2, result.limit)
        assertEquals(2, result.solutions.size)
        assertTrue(result.searchNodes < 2_000_000)
        assertNotEquals(result.solutions[0].board, result.solutions[1].board)
    }

    @Test
    fun alreadyCompletedBoardHasExactlyOneSolution() {
        val result = solver.countSolutions(SudokuFixtures.knownSolution, limit = 2)
        assertTrue(result is SolutionCountResult.Completed)
        assertEquals(1, (result as SolutionCountResult.Completed).solutionCount)
        assertTrue(solver.solve(SudokuFixtures.knownSolution) is SolveResult.Solved)
    }

    @Test
    fun rejectsInvalidCompletedBoardBeforeSearch() {
        val invalid = SudokuFixtures.board(
            "534678912",
            "672195348",
            "198342567",
            "859761423",
            "426853791",
            "713924856",
            "961537284",
            "287419635",
            "345286175",
        )
        val result = solver.countSolutions(invalid, limit = 2)
        assertTrue(result is SolutionCountResult.InvalidBoard)
        assertTrue(solver.solve(invalid) is SolveResult.InvalidBoard)
    }

    @Test
    fun seededSearchIsReproducibleAndDoesNotChangeCallerBoard() {
        val board = SudokuBoard.EMPTY
        val first = solver.solve(board, seed = 773L) as SolveResult.Solved
        val second = solver.solve(board, seed = 773L) as SolveResult.Solved
        val otherSeed = solver.solve(board, seed = 774L) as SolveResult.Solved

        assertEquals(first.solution.board, second.solution.board)
        assertNotEquals(first.solution.board, otherSeed.solution.board)
        assertEquals(SudokuBoard.EMPTY, board)
    }

    @Test
    fun cancellationIsObservedBeforeSearchMutatesAnything() {
        val result = solver.countSolutions(
            board = SudokuBoard.EMPTY,
            cancellation = CancellationSignal { true },
        )
        assertTrue(result is SolutionCountResult.Cancelled)
        assertEquals(0L, result.searchNodes)
    }

    @Test
    fun requiresPositiveSolutionLimitAndSearchBudget() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            solver.countSolutions(SudokuBoard.EMPTY, limit = 0)
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            solver.countSolutions(SudokuBoard.EMPTY, maxSearchNodes = 0)
        }
    }

    private fun assertGivensMatch(givens: SudokuBoard, solution: SudokuBoard) {
        for (index in 0 until CellIndex.CELL_COUNT) {
            val cell = CellIndex.fromFlatIndex(index)
            if (givens[cell] != 0) assertEquals(givens[cell], solution[cell])
        }
    }
}
