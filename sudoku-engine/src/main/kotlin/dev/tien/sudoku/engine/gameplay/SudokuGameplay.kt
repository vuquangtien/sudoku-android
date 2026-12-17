package dev.tien.sudoku.engine.gameplay

import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.model.BoardCreationResult
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.model.SudokuPuzzle
import dev.tien.sudoku.engine.validation.CellConflict
import dev.tien.sudoku.engine.validation.SudokuValidator

enum class SolutionCheckingPolicy {
    RULES_ONLY,
    ALSO_COMPARE_WITH_SOLUTION,
}

enum class SolutionMatch {
    NOT_CHECKED,
    EMPTY,
    MATCHES_SOLUTION,
    DIFFERS_FROM_SOLUTION,
}

enum class MoveRejection {
    GIVEN_CELL,
    INVALID_VALUE,
    GIVEN_INVARIANT_BROKEN,
}

sealed interface MoveEvaluation {
    data class Rejected(val reason: MoveRejection) : MoveEvaluation

    /**
     * A proposed immutable board. Rule conflicts and solution comparison are independent:
     * UIs may choose to retain conflicting entries and highlight them.
     */
    data class Proposed(
        val board: SudokuBoard,
        val conflicts: List<CellConflict>,
        val solutionMatch: SolutionMatch,
    ) : MoveEvaluation {
        val followsSudokuRules: Boolean
            get() = conflicts.isEmpty()
    }
}

data class SudokuHint(val cell: CellIndex, val value: Int)

sealed interface HintResult {
    data class Available(val hint: SudokuHint) : HintResult
    data object NoEligibleCell : HintResult
    data object GivenInvariantBroken : HintResult
}

sealed interface CompletionResult {
    data object Complete : CompletionResult

    data class Incomplete(
        val emptyCells: Int,
        val conflicts: List<CellConflict>,
        val cellsDifferingFromSolution: List<CellIndex>,
    ) : CompletionResult

    data class GivenInvariantBroken(val cells: List<CellIndex>) : CompletionResult
}

/** Pure gameplay-facing operations. Session history, notes and timer belong to M03. */
object SudokuGameplay {
    fun candidates(board: SudokuBoard, cell: CellIndex): Set<Int> =
        SudokuValidator.candidates(board, cell)

    fun conflicts(board: SudokuBoard): List<CellConflict> =
        SudokuValidator.findConflicts(board)

    fun proposeMove(
        puzzle: SudokuPuzzle,
        currentBoard: SudokuBoard,
        cell: CellIndex,
        value: Int,
        solutionCheckingPolicy: SolutionCheckingPolicy = SolutionCheckingPolicy.RULES_ONLY,
    ): MoveEvaluation {
        if (value !in SudokuBoard.EMPTY_VALUE..SudokuBoard.MAX_VALUE) {
            return MoveEvaluation.Rejected(MoveRejection.INVALID_VALUE)
        }
        if (puzzle.isGiven(cell)) return MoveEvaluation.Rejected(MoveRejection.GIVEN_CELL)
        if (givenInvariantViolations(puzzle, currentBoard).isNotEmpty()) {
            return MoveEvaluation.Rejected(MoveRejection.GIVEN_INVARIANT_BROKEN)
        }

        val proposed = (currentBoard.withValue(cell, value) as BoardCreationResult.Created).board
        val solutionMatch = when {
            solutionCheckingPolicy == SolutionCheckingPolicy.RULES_ONLY -> SolutionMatch.NOT_CHECKED
            value == SudokuBoard.EMPTY_VALUE -> SolutionMatch.EMPTY
            value == puzzle.solution.board[cell] -> SolutionMatch.MATCHES_SOLUTION
            else -> SolutionMatch.DIFFERS_FROM_SOLUTION
        }
        return MoveEvaluation.Proposed(
            board = proposed,
            conflicts = SudokuValidator.findConflicts(proposed),
            solutionMatch = solutionMatch,
        )
    }

    fun hint(
        puzzle: SudokuPuzzle,
        currentBoard: SudokuBoard,
        preferredCell: CellIndex? = null,
    ): HintResult {
        if (givenInvariantViolations(puzzle, currentBoard).isNotEmpty()) {
            return HintResult.GivenInvariantBroken
        }
        val eligible = (0 until CellIndex.CELL_COUNT)
            .map(CellIndex::fromFlatIndex)
            .filter { cell ->
                !puzzle.isGiven(cell) && currentBoard[cell] != puzzle.solution.board[cell]
            }
        val cell = preferredCell?.takeIf { it in eligible } ?: eligible.firstOrNull()
            ?: return HintResult.NoEligibleCell
        return HintResult.Available(SudokuHint(cell, puzzle.solution.board[cell]))
    }

    fun checkCompletion(
        puzzle: SudokuPuzzle,
        currentBoard: SudokuBoard,
    ): CompletionResult {
        val changedGivens = givenInvariantViolations(puzzle, currentBoard)
        if (changedGivens.isNotEmpty()) return CompletionResult.GivenInvariantBroken(changedGivens)

        val conflicts = SudokuValidator.findConflicts(currentBoard)
        if (currentBoard == puzzle.solution.board && conflicts.isEmpty()) {
            return CompletionResult.Complete
        }
        val differingCells = (0 until CellIndex.CELL_COUNT)
            .map(CellIndex::fromFlatIndex)
            .filter { cell -> currentBoard[cell] != puzzle.solution.board[cell] }
        return CompletionResult.Incomplete(
            emptyCells = currentBoard.emptyCellCount,
            conflicts = conflicts,
            cellsDifferingFromSolution = differingCells,
        )
    }

    private fun givenInvariantViolations(
        puzzle: SudokuPuzzle,
        currentBoard: SudokuBoard,
    ): List<CellIndex> = (0 until CellIndex.CELL_COUNT)
        .map(CellIndex::fromFlatIndex)
        .filter { cell ->
            puzzle.isGiven(cell) && currentBoard[cell] != puzzle.givens[cell]
        }
}
