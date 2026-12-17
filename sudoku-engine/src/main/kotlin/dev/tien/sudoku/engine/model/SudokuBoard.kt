package dev.tien.sudoku.engine.model

import dev.tien.sudoku.engine.CellIndex

/** Result of constructing a board from untrusted or deserialized values. */
sealed interface BoardCreationResult {
    data class Created(val board: SudokuBoard) : BoardCreationResult

    data class WrongCellCount(val expected: Int, val actual: Int) : BoardCreationResult

    data class WrongRowCount(val expected: Int, val actual: Int) : BoardCreationResult

    data class WrongColumnCount(
        val row: Int,
        val expected: Int,
        val actual: Int,
    ) : BoardCreationResult

    data class ValueOutOfRange(val cell: CellIndex, val value: Int) : BoardCreationResult
}

/**
 * Immutable 9×9 Sudoku values. Zero means empty; values 1 through 9 are digits.
 * A board can be locally contradictory: constraint validation is a separate operation.
 */
class SudokuBoard private constructor(values: IntArray) {
    private val cells: IntArray = values.copyOf()

    val emptyCellCount: Int
        get() = cells.count { it == EMPTY_VALUE }

    val isFull: Boolean
        get() = emptyCellCount == 0

    operator fun get(cell: CellIndex): Int = cells[cell.flatIndex]

    operator fun get(flatIndex: Int): Int = cells[CellIndex.fromFlatIndex(flatIndex).flatIndex]

    /** Returns a copy. Mutating the returned list never changes this board. */
    fun toFlatValues(): List<Int> = cells.toList()

    /** Returns nine independent row lists. */
    fun toRows(): List<List<Int>> = List(CellIndex.GRID_SIZE) { row ->
        List(CellIndex.GRID_SIZE) { column -> get(CellIndex(row, column)) }
    }

    /** A stable 81-character representation useful for persistence and experiment keys. */
    fun toCompactString(): String = buildString(CellIndex.CELL_COUNT) {
        cells.forEach(::append)
    }

    /** Create a board with one value changed, preserving this board. */
    fun withValue(cell: CellIndex, value: Int): BoardCreationResult {
        if (value !in EMPTY_VALUE..MAX_VALUE) {
            return BoardCreationResult.ValueOutOfRange(cell, value)
        }
        val changed = cells.copyOf()
        changed[cell.flatIndex] = value
        return BoardCreationResult.Created(SudokuBoard(changed))
    }

    internal fun copyValues(): IntArray = cells.copyOf()

    override fun equals(other: Any?): Boolean =
        this === other || (other is SudokuBoard && cells.contentEquals(other.cells))

    override fun hashCode(): Int = cells.contentHashCode()

    override fun toString(): String = toRows().joinToString(separator = "\n") { row ->
        row.joinToString(separator = "")
    }

    companion object {
        const val EMPTY_VALUE = 0
        const val MIN_DIGIT = 1
        const val MAX_VALUE = 9

        val EMPTY: SudokuBoard = SudokuBoard(IntArray(CellIndex.CELL_COUNT))

        fun fromValues(values: List<Int>): BoardCreationResult {
            if (values.size != CellIndex.CELL_COUNT) {
                return BoardCreationResult.WrongCellCount(CellIndex.CELL_COUNT, values.size)
            }
            values.forEachIndexed { index, value ->
                if (value !in EMPTY_VALUE..MAX_VALUE) {
                    return BoardCreationResult.ValueOutOfRange(
                        cell = CellIndex.fromFlatIndex(index),
                        value = value,
                    )
                }
            }
            return BoardCreationResult.Created(SudokuBoard(values.toIntArray()))
        }

        fun fromValues(values: IntArray): BoardCreationResult = fromValues(values.toList())

        fun fromRows(rows: List<List<Int>>): BoardCreationResult {
            if (rows.size != CellIndex.GRID_SIZE) {
                return BoardCreationResult.WrongRowCount(CellIndex.GRID_SIZE, rows.size)
            }
            rows.forEachIndexed { index, row ->
                if (row.size != CellIndex.GRID_SIZE) {
                    return BoardCreationResult.WrongColumnCount(
                        row = index,
                        expected = CellIndex.GRID_SIZE,
                        actual = row.size,
                    )
                }
            }
            return fromValues(rows.flatten())
        }

        /** Internal trusted path still copies input so solver buffers cannot escape. */
        internal fun fromTrustedValues(values: IntArray): SudokuBoard {
            require(values.size == CellIndex.CELL_COUNT)
            require(values.all { it in EMPTY_VALUE..MAX_VALUE })
            return SudokuBoard(values)
        }
    }
}
