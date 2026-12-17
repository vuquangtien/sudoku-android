package dev.tien.sudoku.engine

import dev.tien.sudoku.engine.model.BoardCreationResult
import dev.tien.sudoku.engine.model.PuzzleCreationResult
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.model.SudokuPuzzle

internal object SudokuFixtures {
    val uniquePuzzle: SudokuBoard = board(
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

    val knownSolution: SudokuBoard = board(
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

    /** Locally valid but unsolvable: digit 1 is locally legal at r1c3 and breaks the puzzle. */
    val unsolvablePuzzle: SudokuBoard = board(
        "531070000",
        "600195000",
        "098000060",
        "800060003",
        "400803001",
        "700020006",
        "060000280",
        "000419005",
        "000080079",
    )

    fun board(vararg rows: String): SudokuBoard {
        require(rows.size == CellIndex.GRID_SIZE)
        require(rows.all { it.length == CellIndex.GRID_SIZE })
        val values = rows.map { row -> row.map { char -> char.digitToInt() } }
        return when (val result = SudokuBoard.fromRows(values)) {
            is BoardCreationResult.Created -> result.board
            else -> error("Invalid test board: $result")
        }
    }

    fun puzzle(
        givens: SudokuBoard = uniquePuzzle,
        solution: SudokuBoard = knownSolution,
        difficulty: SudokuDifficulty = SudokuDifficulty.EASY,
        seed: Long? = 41L,
    ): SudokuPuzzle = when (
        val result = SudokuPuzzle.verify(
            givens = givens,
            solutionBoard = solution,
            difficulty = difficulty,
            seed = seed,
        )
    ) {
        is PuzzleCreationResult.Created -> result.puzzle
        else -> error("Invalid test puzzle: $result")
    }
}
