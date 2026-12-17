package dev.tien.sudoku.engine.model

import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.solver.SolutionCountResult
import dev.tien.sudoku.engine.solver.SudokuSolver
import dev.tien.sudoku.engine.rating.DifficultyAssessmentResult
import dev.tien.sudoku.engine.rating.DifficultyRater
import dev.tien.sudoku.engine.validation.BoardValidation
import dev.tien.sudoku.engine.validation.SudokuValidator

sealed interface SolutionCreationResult {
    data class Created(val solution: SudokuSolution) : SolutionCreationResult
    data class InvalidBoard(val validation: BoardValidation) : SolutionCreationResult
}

/** A full, locally valid solved board. */
class SudokuSolution private constructor(val board: SudokuBoard) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is SudokuSolution && board == other.board)

    override fun hashCode(): Int = board.hashCode()

    companion object {
        fun create(board: SudokuBoard): SolutionCreationResult =
            when (val validation = SudokuValidator.validate(board)) {
                is BoardValidation.Complete -> SolutionCreationResult.Created(SudokuSolution(board))
                else -> SolutionCreationResult.InvalidBoard(validation)
            }

        internal fun fromVerifiedBoard(board: SudokuBoard): SudokuSolution =
            (create(board) as? SolutionCreationResult.Created)?.solution
                ?: error("Expected a complete, valid solution board")
    }
}

sealed interface PuzzleCreationResult {
    data class Created(val puzzle: SudokuPuzzle) : PuzzleCreationResult

    data class InvalidSolution(val validation: BoardValidation) : PuzzleCreationResult

    data class ConflictingGivens(val conflicts: List<dev.tien.sudoku.engine.validation.CellConflict>) :
        PuzzleCreationResult

    data class GivenDoesNotMatchSolution(val cell: CellIndex) : PuzzleCreationResult

    data class NotUniquelySolvable(val result: SolutionCountResult) : PuzzleCreationResult

    data class VerificationIncomplete(val result: SolutionCountResult) : PuzzleCreationResult

    data class DifficultyMismatch(
        val requested: SudokuDifficulty,
        val assessed: SudokuDifficulty,
    ) : PuzzleCreationResult

    data class DifficultyVerificationIncomplete(
        val result: DifficultyAssessmentResult,
    ) : PuzzleCreationResult
}

/** Immutable puzzle definition. The givens and solution are copied/immutable board values. */
class SudokuPuzzle private constructor(
    val givens: SudokuBoard,
    val solution: SudokuSolution,
    val difficulty: SudokuDifficulty,
    val seed: Long?,
) {
    fun isGiven(cell: CellIndex): Boolean = givens[cell] != SudokuBoard.EMPTY_VALUE

    override fun equals(other: Any?): Boolean = this === other || (
        other is SudokuPuzzle && givens == other.givens && solution == other.solution &&
            difficulty == other.difficulty && seed == other.seed
        )

    override fun hashCode(): Int = listOf(givens, solution, difficulty, seed).hashCode()

    companion object {
        /**
         * Validate a puzzle loaded from storage or supplied by a caller, including uniqueness.
         * A successful result is safe to pass to gameplay operations.
         */
        fun verify(
            givens: SudokuBoard,
            solutionBoard: SudokuBoard,
            difficulty: SudokuDifficulty,
            seed: Long? = null,
            solver: SudokuSolver = SudokuSolver(),
            maxSearchNodes: Long = SudokuSolver.DEFAULT_MAX_SEARCH_NODES,
        ): PuzzleCreationResult {
            val solution = when (val result = SudokuSolution.create(solutionBoard)) {
                is SolutionCreationResult.Created -> result.solution
                is SolutionCreationResult.InvalidBoard -> {
                    return PuzzleCreationResult.InvalidSolution(result.validation)
                }
            }

            val givenValidation = SudokuValidator.validate(givens)
            if (givenValidation is BoardValidation.Invalid) {
                return PuzzleCreationResult.ConflictingGivens(givenValidation.conflicts)
            }
            for (index in 0 until CellIndex.CELL_COUNT) {
                val cell = CellIndex.fromFlatIndex(index)
                val given = givens[cell]
                if (given != SudokuBoard.EMPTY_VALUE && given != solution.board[cell]) {
                    return PuzzleCreationResult.GivenDoesNotMatchSolution(cell)
                }
            }

            val count = solver.countSolutions(
                board = givens,
                limit = UNIQUE_SOLUTION_LIMIT,
                maxSearchNodes = maxSearchNodes,
            )
            when (count) {
                is SolutionCountResult.Completed -> if (count.solutionCount != 1) {
                    return PuzzleCreationResult.NotUniquelySolvable(count)
                }
                is SolutionCountResult.LimitReached -> return PuzzleCreationResult.NotUniquelySolvable(count)
                is SolutionCountResult.InvalidBoard -> return PuzzleCreationResult.ConflictingGivens(
                    count.conflicts,
                )
                is SolutionCountResult.Cancelled,
                is SolutionCountResult.SearchBudgetExceeded,
                -> return PuzzleCreationResult.VerificationIncomplete(count)
            }

            when (
                val assessment = DifficultyRater(
                    solver = solver,
                    maxSearchNodes = maxSearchNodes,
                ).assess(givens)
            ) {
                is DifficultyAssessmentResult.Rated -> {
                    if (assessment.assessment.difficulty != difficulty) {
                        return PuzzleCreationResult.DifficultyMismatch(
                            requested = difficulty,
                            assessed = assessment.assessment.difficulty,
                        )
                    }
                }
                is DifficultyAssessmentResult.InvalidBoard -> return PuzzleCreationResult.ConflictingGivens(
                    assessment.conflicts,
                )
                is DifficultyAssessmentResult.Unsolvable ->
                    return PuzzleCreationResult.NotUniquelySolvable(count)
                is DifficultyAssessmentResult.SearchBudgetExceeded,
                is DifficultyAssessmentResult.Cancelled,
                -> return PuzzleCreationResult.DifficultyVerificationIncomplete(assessment)
            }
            return PuzzleCreationResult.Created(SudokuPuzzle(givens, solution, difficulty, seed))
        }

        /** Generator-only path after an independent two-solution uniqueness check. */
        internal fun fromKnownUnique(
            givens: SudokuBoard,
            solution: SudokuSolution,
            difficulty: SudokuDifficulty,
            seed: Long,
        ): SudokuPuzzle {
            require(SudokuValidator.validate(givens) !is BoardValidation.Invalid)
            require(solution.board.isFull)
            for (index in 0 until CellIndex.CELL_COUNT) {
                val cell = CellIndex.fromFlatIndex(index)
                val given = givens[cell]
                require(given == SudokuBoard.EMPTY_VALUE || given == solution.board[cell])
            }
            return SudokuPuzzle(givens, solution, difficulty, seed)
        }

        private const val UNIQUE_SOLUTION_LIMIT = 2
    }
}
