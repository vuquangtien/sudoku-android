package dev.tien.sudoku.engine.validation

import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.model.SudokuBoard
import java.util.Collections
import java.util.LinkedHashSet

/** Pure checks for standard 9×9 Sudoku row, column and 3×3 region rules. */
object SudokuValidator {
    fun validate(board: SudokuBoard): BoardValidation {
        val conflicts = findConflicts(board)
        if (conflicts.isNotEmpty()) {
            return BoardValidation.Invalid(Collections.unmodifiableList(conflicts))
        }
        return if (board.isFull) BoardValidation.Complete
        else BoardValidation.Incomplete(board.emptyCellCount)
    }

    fun findConflicts(board: SudokuBoard): List<CellConflict> {
        val conflicts = mutableListOf<CellConflict>()
        for (index in 0 until CellIndex.GRID_SIZE) {
            addConflictsForUnit(
                board = board,
                unit = ConstraintUnit.ROW,
                unitIndex = index,
                cells = List(CellIndex.GRID_SIZE) { column -> CellIndex(index, column) },
                output = conflicts,
            )
            addConflictsForUnit(
                board = board,
                unit = ConstraintUnit.COLUMN,
                unitIndex = index,
                cells = List(CellIndex.GRID_SIZE) { row -> CellIndex(row, index) },
                output = conflicts,
            )
            val regionStartRow = (index / CellIndex.REGION_SIZE) * CellIndex.REGION_SIZE
            val regionStartColumn = (index % CellIndex.REGION_SIZE) * CellIndex.REGION_SIZE
            val regionCells = buildList(CellIndex.GRID_SIZE) {
                for (rowOffset in 0 until CellIndex.REGION_SIZE) {
                    for (columnOffset in 0 until CellIndex.REGION_SIZE) {
                        add(CellIndex(regionStartRow + rowOffset, regionStartColumn + columnOffset))
                    }
                }
            }
            addConflictsForUnit(
                board = board,
                unit = ConstraintUnit.REGION,
                unitIndex = index,
                cells = regionCells,
                output = conflicts,
            )
        }
        return Collections.unmodifiableList(conflicts)
    }

    /** Conflicts involving [cell], for local gameplay highlighting. */
    fun conflictsAt(board: SudokuBoard, cell: CellIndex): List<CellConflict> =
        findConflicts(board).filter { conflict -> cell in conflict.cells }

    /** Candidates for an empty cell, excluding all digits already present in its peers. */
    fun candidates(board: SudokuBoard, cell: CellIndex): Set<Int> {
        if (board[cell] != SudokuBoard.EMPTY_VALUE) return emptySet()

        val used = BooleanArray(SudokuBoard.MAX_VALUE + 1)
        for (index in 0 until CellIndex.GRID_SIZE) {
            used[board[CellIndex(cell.row, index)]] = true
            used[board[CellIndex(index, cell.column)]] = true
        }
        val regionStartRow = (cell.row / CellIndex.REGION_SIZE) * CellIndex.REGION_SIZE
        val regionStartColumn = (cell.column / CellIndex.REGION_SIZE) * CellIndex.REGION_SIZE
        for (rowOffset in 0 until CellIndex.REGION_SIZE) {
            for (columnOffset in 0 until CellIndex.REGION_SIZE) {
                used[board[CellIndex(regionStartRow + rowOffset, regionStartColumn + columnOffset)]] = true
            }
        }

        val candidates = LinkedHashSet<Int>()
        for (digit in SudokuBoard.MIN_DIGIT..SudokuBoard.MAX_VALUE) {
            if (!used[digit]) candidates += digit
        }
        return Collections.unmodifiableSet(candidates)
    }

    fun isLocallyValid(board: SudokuBoard): Boolean =
        findConflicts(board).isEmpty()

    fun isComplete(board: SudokuBoard): Boolean =
        validate(board) is BoardValidation.Complete

    private fun addConflictsForUnit(
        board: SudokuBoard,
        unit: ConstraintUnit,
        unitIndex: Int,
        cells: List<CellIndex>,
        output: MutableList<CellConflict>,
    ) {
        val cellsByDigit = Array(SudokuBoard.MAX_VALUE + 1) { mutableListOf<CellIndex>() }
        cells.forEach { cell ->
            val digit = board[cell]
            if (digit != SudokuBoard.EMPTY_VALUE) cellsByDigit[digit] += cell
        }
        for (digit in SudokuBoard.MIN_DIGIT..SudokuBoard.MAX_VALUE) {
            val duplicateCells = cellsByDigit[digit]
            if (duplicateCells.size > 1) {
                output += CellConflict(
                    unit = unit,
                    unitIndex = unitIndex,
                    digit = digit,
                    cells = Collections.unmodifiableList(duplicateCells.toList()),
                )
            }
        }
    }
}
