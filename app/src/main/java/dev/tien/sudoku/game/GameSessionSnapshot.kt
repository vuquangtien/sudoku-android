package dev.tien.sudoku.game

import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.model.SudokuPuzzle

/** Plain domain snapshot used at the persistence boundary; it contains no Room or Android types. */
data class GameSessionSnapshot(
    val sessionId: String,
    val puzzle: SudokuPuzzle,
    val currentBoard: SudokuBoard,
    val selectedCell: CellIndex?,
    val inputMode: SudokuInputMode,
    val noteMasks: List<Int>,
    val elapsedActiveMillis: Long,
    val mistakeCount: Int,
    val hintCount: Int,
    val undoHistory: List<GameUndoSnapshot>,
    val modeConfig: GameModeConfig = GameModeConfig.classic(puzzle.difficulty),
    val redoHistory: List<GameUndoSnapshot> = emptyList(),
)

data class GameUndoSnapshot(
    val board: SudokuBoard,
    val noteMasks: List<Int>,
    val selectedCell: CellIndex?,
    val inputMode: SudokuInputMode,
)
