package dev.tien.sudoku.engine

import dev.tien.sudoku.engine.model.BoardCreationResult
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.validation.BoardValidation
import dev.tien.sudoku.engine.validation.ConstraintUnit
import dev.tien.sudoku.engine.validation.SudokuValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardValidationTest {
    @Test
    fun rejectsIncorrectCellRowAndColumnDimensions() {
        assertTrue(SudokuBoard.fromValues(List(80) { 0 }) is BoardCreationResult.WrongCellCount)
        assertTrue(SudokuBoard.fromRows(List(8) { List(9) { 0 } }) is BoardCreationResult.WrongRowCount)
        assertTrue(
            SudokuBoard.fromRows(List(9) { row -> List(if (row == 4) 8 else 9) { 0 } }) is
                BoardCreationResult.WrongColumnCount,
        )
    }

    @Test
    fun rejectsDigitsOutsideZeroThroughNine() {
        val tooLarge = MutableList(81) { 0 }.also { it[17] = 10 }
        val negative = MutableList(81) { 0 }.also { it[2] = -1 }
        assertTrue(SudokuBoard.fromValues(tooLarge) is BoardCreationResult.ValueOutOfRange)
        assertTrue(SudokuBoard.fromValues(negative) is BoardCreationResult.ValueOutOfRange)
    }

    @Test
    fun emptyBoardIsValidIncompleteWithEveryCandidate() {
        val validation = SudokuValidator.validate(SudokuBoard.EMPTY)
        assertEquals(BoardValidation.Incomplete(emptyCells = 81), validation)
        assertEquals((1..9).toSet(), SudokuValidator.candidates(SudokuBoard.EMPTY, CellIndex(4, 4)))
    }

    @Test
    fun acceptsKnownPartialBoardAndFindsExpectedCandidates() {
        assertEquals(BoardValidation.Incomplete(51), SudokuValidator.validate(SudokuFixtures.uniquePuzzle))
        assertEquals(
            setOf(1, 2, 4),
            SudokuValidator.candidates(SudokuFixtures.uniquePuzzle, CellIndex(0, 2)),
        )
        assertTrue(SudokuValidator.candidates(SudokuFixtures.uniquePuzzle, CellIndex(0, 0)).isEmpty())
    }

    @Test
    fun identifiesDuplicateRowColumnAndRegionValues() {
        val rowBoard = withValues(CellIndex(0, 0) to 5, CellIndex(0, 1) to 5)
        val columnBoard = withValues(CellIndex(0, 0) to 7, CellIndex(1, 0) to 7)
        val regionBoard = withValues(CellIndex(0, 0) to 9, CellIndex(1, 1) to 9)

        assertTrue(SudokuValidator.findConflicts(rowBoard).any { it.unit == ConstraintUnit.ROW })
        assertTrue(SudokuValidator.findConflicts(columnBoard).any { it.unit == ConstraintUnit.COLUMN })
        assertTrue(SudokuValidator.findConflicts(regionBoard).any { it.unit == ConstraintUnit.REGION })
    }

    @Test
    fun conflictCellsIdentifyEveryDuplicatePosition() {
        val board = withValues(CellIndex(0, 0) to 4, CellIndex(0, 4) to 4, CellIndex(0, 8) to 4)
        val rowConflict = SudokuValidator.conflictsAt(board, CellIndex(0, 4))
            .single { it.unit == ConstraintUnit.ROW }
        assertEquals(listOf(CellIndex(0, 0), CellIndex(0, 4), CellIndex(0, 8)), rowConflict.cells)
        assertEquals(4, rowConflict.digit)
    }

    @Test
    fun recognizesACompleteValidSolution() {
        assertEquals(BoardValidation.Complete, SudokuValidator.validate(SudokuFixtures.knownSolution))
        assertTrue(SudokuValidator.isComplete(SudokuFixtures.knownSolution))
    }

    @Test
    fun copiesInputArraysAndReturnsDefensiveValueCopies() {
        val source = IntArray(81)
        val board = (SudokuBoard.fromValues(source) as BoardCreationResult.Created).board
        source[0] = 9
        assertEquals(0, board[0])

        val returned = board.toFlatValues().toMutableList()
        returned[0] = 8
        assertEquals(0, board[0])

        val changed = board.withValue(CellIndex(0, 0), 3) as BoardCreationResult.Created
        assertNotSame(board, changed.board)
        assertEquals(0, board[CellIndex(0, 0)])
        assertEquals(3, changed.board[CellIndex(0, 0)])
    }

    @Test
    fun candidateSetsDoNotShareMutableBoardState() {
        val candidates = SudokuValidator.candidates(SudokuBoard.EMPTY, CellIndex(0, 0))
        assertFalse(candidates.contains(0))
        assertEquals(81, SudokuBoard.EMPTY.emptyCellCount)
    }

    private fun withValues(vararg values: Pair<CellIndex, Int>): SudokuBoard {
        var board = SudokuBoard.EMPTY
        values.forEach { (cell, value) ->
            board = (board.withValue(cell, value) as BoardCreationResult.Created).board
        }
        return board
    }
}
