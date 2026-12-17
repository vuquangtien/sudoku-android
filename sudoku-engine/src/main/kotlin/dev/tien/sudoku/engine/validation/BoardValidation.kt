package dev.tien.sudoku.engine.validation

import dev.tien.sudoku.engine.CellIndex

enum class ConstraintUnit {
    ROW,
    COLUMN,
    REGION,
}

/** All cells containing the same repeated digit in one Sudoku constraint unit. */
data class CellConflict(
    val unit: ConstraintUnit,
    val unitIndex: Int,
    val digit: Int,
    val cells: List<CellIndex>,
)

sealed interface BoardValidation {
    data class Invalid(val conflicts: List<CellConflict>) : BoardValidation

    data class Incomplete(val emptyCells: Int) : BoardValidation

    data object Complete : BoardValidation
}
