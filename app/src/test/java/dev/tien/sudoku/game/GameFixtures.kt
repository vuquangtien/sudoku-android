package dev.tien.sudoku.game

import dev.tien.sudoku.engine.model.BoardCreationResult
import dev.tien.sudoku.engine.model.PuzzleCreationResult
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.model.SudokuPuzzle

internal object GameFixtures {
    val givens = board(
        "530070000",
        "600195000",
        "098000060",
        "800060003",
        "400803001",
        "700020006",
        "060000280",
        "000419005",
        "000080079",
    )

    val solution = board(
        "534678912",
        "672195348",
        "198342567",
        "859761423",
        "426853791",
        "713924856",
        "961537284",
        "287419635",
        "345286179",
    )

    val easyPuzzle: SudokuPuzzle = puzzle(givens, solution)
    val oneBlankPuzzle: SudokuPuzzle = puzzle(
        board(
            "530678912",
            "672195348",
            "198342567",
            "859761423",
            "426853791",
            "713924856",
            "961537284",
            "287419635",
            "345286179",
        ),
        solution,
    )

    fun board(vararg rows: String): SudokuBoard {
        val values = rows.flatMap { row -> row.map(Char::digitToInt) }
        return (SudokuBoard.fromValues(values) as BoardCreationResult.Created).board
    }

    private fun puzzle(givens: SudokuBoard, solution: SudokuBoard): SudokuPuzzle =
        when (
            val result = SudokuPuzzle.verify(
                givens = givens,
                solutionBoard = solution,
                difficulty = SudokuDifficulty.EASY,
                seed = 99L,
            )
        ) {
            is PuzzleCreationResult.Created -> result.puzzle
            else -> error("Test fixture puzzle failed validation: $result")
        }
}
