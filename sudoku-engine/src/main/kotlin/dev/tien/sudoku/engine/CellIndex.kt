package dev.tien.sudoku.engine

/** A validated coordinate in the standard 9×9 Sudoku grid. */
data class CellIndex(val row: Int, val column: Int) {
    init {
        require(row in 0..8) { "row must be in 0..8" }
        require(column in 0..8) { "column must be in 0..8" }
    }

    val flatIndex: Int
        get() = row * GRID_SIZE + column

    /** The zero-based 3×3 region containing this cell. */
    val regionIndex: Int
        get() = (row / REGION_SIZE) * REGION_SIZE + column / REGION_SIZE

    companion object {
        const val GRID_SIZE = 9
        const val REGION_SIZE = 3
        const val CELL_COUNT = GRID_SIZE * GRID_SIZE

        fun fromFlatIndex(index: Int): CellIndex {
            require(index in 0 until CELL_COUNT) { "index must be in 0 until $CELL_COUNT" }
            return CellIndex(row = index / GRID_SIZE, column = index % GRID_SIZE)
        }
    }
}
