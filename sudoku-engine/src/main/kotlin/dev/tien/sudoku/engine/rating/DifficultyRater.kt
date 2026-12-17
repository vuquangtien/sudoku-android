package dev.tien.sudoku.engine.rating

import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.model.BoardCreationResult
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.solver.CancellationSignal
import dev.tien.sudoku.engine.solver.SolutionCountResult
import dev.tien.sudoku.engine.solver.SudokuSolver
import dev.tien.sudoku.engine.validation.BoardValidation
import dev.tien.sudoku.engine.validation.CellConflict
import dev.tien.sudoku.engine.validation.ConstraintUnit
import dev.tien.sudoku.engine.validation.SudokuValidator

enum class LogicalTechnique {
    NAKED_SINGLE,
    HIDDEN_SINGLE_ROW,
    HIDDEN_SINGLE_COLUMN,
    HIDDEN_SINGLE_REGION,
}

/** Deterministic solver-profile proxy. It is not calibrated to human player populations. */
data class DifficultyAssessment(
    val difficulty: SudokuDifficulty,
    val logicalSteps: Int,
    val techniquesUsed: Set<LogicalTechnique>,
    val searchNodes: Long,
    val emptyCells: Int,
    val requiredGuessing: Boolean,
)

sealed interface DifficultyAssessmentResult {
    data class Rated(val assessment: DifficultyAssessment) : DifficultyAssessmentResult
    data class InvalidBoard(val conflicts: List<CellConflict>) : DifficultyAssessmentResult
    data class Unsolvable(val searchNodes: Long) : DifficultyAssessmentResult
    data class SearchBudgetExceeded(val maxSearchNodes: Long, val searchNodes: Long) :
        DifficultyAssessmentResult
    data class Cancelled(val searchNodes: Long) : DifficultyAssessmentResult
}

/**
 * Applies naked singles and hidden singles, then uses deterministic MRV search effort if needed.
 * Clue count is reported but never used as the classification rule.
 */
class DifficultyRater(
    private val solver: SudokuSolver = SudokuSolver(),
    private val maxSearchNodes: Long = SudokuSolver.DEFAULT_MAX_SEARCH_NODES,
) {
    init {
        require(maxSearchNodes > 0)
    }

    fun assess(
        puzzle: SudokuBoard,
        cancellation: CancellationSignal = CancellationSignal.THREAD_INTERRUPTED,
    ): DifficultyAssessmentResult {
        val initialConflicts = SudokuValidator.findConflicts(puzzle)
        if (initialConflicts.isNotEmpty()) {
            return DifficultyAssessmentResult.InvalidBoard(initialConflicts)
        }

        var workingBoard = puzzle
        var logicalSteps = 0
        val techniques = linkedSetOf<LogicalTechnique>()
        while (!workingBoard.isFull) {
            if (cancellation.isCancelled()) return DifficultyAssessmentResult.Cancelled(0)
            val next = findNextSingle(workingBoard)
            when (next) {
                is SingleSearch.Contradiction -> return DifficultyAssessmentResult.Unsolvable(0)
                is SingleSearch.Found -> {
                    val changed = workingBoard.withValue(next.cell, next.digit)
                    workingBoard = (changed as BoardCreationResult.Created).board
                    logicalSteps++
                    techniques += next.technique
                }
                SingleSearch.Stuck -> return searchRating(puzzle, logicalSteps, techniques, cancellation)
            }
        }

        return DifficultyAssessmentResult.Rated(
            DifficultyAssessment(
                difficulty = SudokuDifficulty.EASY,
                logicalSteps = logicalSteps,
                techniquesUsed = techniques.toSet(),
                searchNodes = 0,
                emptyCells = puzzle.emptyCellCount,
                requiredGuessing = false,
            ),
        )
    }

    private fun searchRating(
        original: SudokuBoard,
        logicalSteps: Int,
        techniques: Set<LogicalTechnique>,
        cancellation: CancellationSignal,
    ): DifficultyAssessmentResult = when (
        val result = solver.countSolutions(
            board = original,
            limit = 1,
            maxSearchNodes = maxSearchNodes,
            cancellation = cancellation,
        )
    ) {
        is SolutionCountResult.Completed -> if (result.solutionCount == 0) {
            DifficultyAssessmentResult.Unsolvable(result.searchNodes)
        } else {
            ratedBySearch(original, logicalSteps, techniques, result.searchNodes)
        }
        is SolutionCountResult.LimitReached ->
            ratedBySearch(original, logicalSteps, techniques, result.searchNodes)
        is SolutionCountResult.InvalidBoard -> DifficultyAssessmentResult.InvalidBoard(result.conflicts)
        is SolutionCountResult.Cancelled -> DifficultyAssessmentResult.Cancelled(result.searchNodes)
        is SolutionCountResult.SearchBudgetExceeded -> DifficultyAssessmentResult.SearchBudgetExceeded(
            result.maxSearchNodes,
            result.searchNodes,
        )
    }

    private fun ratedBySearch(
        board: SudokuBoard,
        logicalSteps: Int,
        techniques: Set<LogicalTechnique>,
        searchNodes: Long,
    ) = DifficultyAssessmentResult.Rated(
        DifficultyAssessment(
            difficulty = if (searchNodes <= MEDIUM_MAX_SEARCH_NODES) {
                SudokuDifficulty.MEDIUM
            } else {
                SudokuDifficulty.HARD
            },
            logicalSteps = logicalSteps,
            techniquesUsed = techniques.toSet(),
            searchNodes = searchNodes,
            emptyCells = board.emptyCellCount,
            requiredGuessing = true,
        ),
    )

    private fun findNextSingle(board: SudokuBoard): SingleSearch {
        var hasEmptyWithCandidates = false
        for (index in 0 until CellIndex.CELL_COUNT) {
            val cell = CellIndex.fromFlatIndex(index)
            if (board[cell] != SudokuBoard.EMPTY_VALUE) continue
            val candidates = SudokuValidator.candidates(board, cell)
            if (candidates.isEmpty()) return SingleSearch.Contradiction
            hasEmptyWithCandidates = true
            if (candidates.size == 1) {
                return SingleSearch.Found(cell, candidates.single(), LogicalTechnique.NAKED_SINGLE)
            }
        }
        if (!hasEmptyWithCandidates) return SingleSearch.Stuck

        for (unit in ConstraintUnit.entries) {
            for (unitIndex in 0 until CellIndex.GRID_SIZE) {
                val unitCells = cellsInUnit(unit, unitIndex)
                for (digit in SudokuBoard.MIN_DIGIT..SudokuBoard.MAX_VALUE) {
                    if (unitCells.any { cell -> board[cell] == digit }) continue
                    val possibleCells = unitCells.filter { cell ->
                        board[cell] == SudokuBoard.EMPTY_VALUE &&
                            digit in SudokuValidator.candidates(board, cell)
                    }
                    if (possibleCells.isEmpty()) return SingleSearch.Contradiction
                    if (possibleCells.size == 1) {
                        val technique = when (unit) {
                            ConstraintUnit.ROW -> LogicalTechnique.HIDDEN_SINGLE_ROW
                            ConstraintUnit.COLUMN -> LogicalTechnique.HIDDEN_SINGLE_COLUMN
                            ConstraintUnit.REGION -> LogicalTechnique.HIDDEN_SINGLE_REGION
                        }
                        return SingleSearch.Found(possibleCells.single(), digit, technique)
                    }
                }
            }
        }
        return SingleSearch.Stuck
    }

    private fun cellsInUnit(unit: ConstraintUnit, unitIndex: Int): List<CellIndex> = when (unit) {
        ConstraintUnit.ROW -> List(CellIndex.GRID_SIZE) { column -> CellIndex(unitIndex, column) }
        ConstraintUnit.COLUMN -> List(CellIndex.GRID_SIZE) { row -> CellIndex(row, unitIndex) }
        ConstraintUnit.REGION -> {
            val startRow = (unitIndex / CellIndex.REGION_SIZE) * CellIndex.REGION_SIZE
            val startColumn = (unitIndex % CellIndex.REGION_SIZE) * CellIndex.REGION_SIZE
            buildList(CellIndex.GRID_SIZE) {
                for (rowOffset in 0 until CellIndex.REGION_SIZE) {
                    for (columnOffset in 0 until CellIndex.REGION_SIZE) {
                        add(CellIndex(startRow + rowOffset, startColumn + columnOffset))
                    }
                }
            }
        }
    }

    private sealed interface SingleSearch {
        data class Found(
            val cell: CellIndex,
            val digit: Int,
            val technique: LogicalTechnique,
        ) : SingleSearch

        data object Stuck : SingleSearch
        data object Contradiction : SingleSearch
    }

    companion object {
        /** Above this deterministic first-solution search effort, a stalled singles profile is HARD. */
        const val MEDIUM_MAX_SEARCH_NODES = 500L
    }
}
