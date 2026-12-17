package dev.tien.sudoku.engine.generator

import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.model.BoardCreationResult
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.model.SudokuPuzzle
import dev.tien.sudoku.engine.model.SudokuSolution
import dev.tien.sudoku.engine.rating.DifficultyAssessment
import dev.tien.sudoku.engine.rating.DifficultyAssessmentResult
import dev.tien.sudoku.engine.rating.DifficultyRater
import dev.tien.sudoku.engine.solver.CancellationSignal
import dev.tien.sudoku.engine.solver.SolutionCountResult
import dev.tien.sudoku.engine.solver.SolveResult
import dev.tien.sudoku.engine.solver.SudokuSolver
import dev.tien.sudoku.engine.validation.BoardValidation
import dev.tien.sudoku.engine.validation.SudokuValidator
import java.util.Random

data class GenerationConfiguration(
    val difficulty: SudokuDifficulty,
    val seed: Long,
    val maxAttempts: Int = 32,
    val maxCandidateChecksPerAttempt: Int = CellIndex.CELL_COUNT,
    val minimumEmptyCells: Int = 30,
    val maxNodesPerUniquenessCheck: Long = 100_000,
    val maxNodesForDifficultyRating: Long = 100_000,
    val maxNodesToGenerateSolution: Long = 100_000,
) {
    init {
        require(maxAttempts > 0) { "maxAttempts must be positive" }
        require(maxCandidateChecksPerAttempt in 1..CellIndex.CELL_COUNT)
        require(minimumEmptyCells in 1 until CellIndex.CELL_COUNT)
        require(maxNodesPerUniquenessCheck > 0)
        require(maxNodesForDifficultyRating > 0)
        require(maxNodesToGenerateSolution > 0)
    }
}

data class GenerationMetrics(
    val attempts: Int,
    val candidateChecks: Int,
    val uniquenessChecks: Int,
    val acceptedRemovals: Int,
    val searchNodes: Long,
    val lastAssessment: DifficultyAssessment?,
    val lastAttemptGivenCells: Int? = null,
    val lastAttemptSolutionCount: Int? = null,
)

enum class GenerationFailureReason {
    DIFFICULTY_NOT_REACHED,
    SOLUTION_SEARCH_BUDGET_EXCEEDED,
    UNIQUENESS_SEARCH_BUDGET_EXCEEDED,
    RATING_SEARCH_BUDGET_EXCEEDED,
    INVALID_GENERATED_STATE,
    CANCELLED,
}

sealed interface GenerationResult {
    data class Success(
        val puzzle: SudokuPuzzle,
        val assessment: DifficultyAssessment,
        val metrics: GenerationMetrics,
    ) : GenerationResult

    data class Failure(
        val reason: GenerationFailureReason,
        val metrics: GenerationMetrics,
    ) : GenerationResult
}

/**
 * Seeded, bounded generator. A cell is removed only after a limit-2 search proves uniqueness.
 * Any returned puzzle is independently rechecked before construction.
 */
class SudokuGenerator(
    private val solver: SudokuSolver = SudokuSolver(),
) {
    fun generate(
        configuration: GenerationConfiguration,
        cancellation: CancellationSignal = CancellationSignal.THREAD_INTERRUPTED,
    ): GenerationResult {
        var totalCandidateChecks = 0
        var totalUniquenessChecks = 0
        var totalAcceptedRemovals = 0
        var totalSearchNodes = 0L
        var lastAssessment: DifficultyAssessment? = null
        var lastAttemptGivenCells: Int? = null
        var lastAttemptSolutionCount: Int? = null
        var sawUniquenessBudget = false
        var sawRatingBudget = false
        val rater = DifficultyRater(
            solver = solver,
            maxSearchNodes = configuration.maxNodesForDifficultyRating,
        )

        repeat(configuration.maxAttempts) { attemptIndex ->
            lastAssessment = null
            lastAttemptGivenCells = null
            lastAttemptSolutionCount = null
            if (cancellation.isCancelled()) {
                return failure(
                    GenerationFailureReason.CANCELLED,
                    attemptIndex,
                    totalCandidateChecks,
                    totalUniquenessChecks,
                    totalAcceptedRemovals,
                    totalSearchNodes,
                    lastAssessment,
                )
            }

            val attemptSeed = GenerationSeedMixer.derive(configuration.seed, attemptIndex.toLong())
            val solvedResult = when (
                val result = solver.solve(
                    board = SudokuBoard.EMPTY,
                    maxSearchNodes = configuration.maxNodesToGenerateSolution,
                    seed = GenerationSeedMixer.derive(attemptSeed, SOLUTION_SEED_SALT),
                    cancellation = cancellation,
                )
            ) {
                is SolveResult.Solved -> result
                is SolveResult.Cancelled -> return failure(
                    GenerationFailureReason.CANCELLED,
                    attemptIndex + 1,
                    totalCandidateChecks,
                    totalUniquenessChecks,
                    totalAcceptedRemovals,
                    totalSearchNodes + result.searchNodes,
                    lastAssessment,
                )
                is SolveResult.SearchBudgetExceeded -> return failure(
                    GenerationFailureReason.SOLUTION_SEARCH_BUDGET_EXCEEDED,
                    attemptIndex + 1,
                    totalCandidateChecks,
                    totalUniquenessChecks,
                    totalAcceptedRemovals,
                    totalSearchNodes + result.searchNodes,
                    lastAssessment,
                )
                is SolveResult.InvalidBoard,
                is SolveResult.NoSolution,
                -> return failure(
                    GenerationFailureReason.INVALID_GENERATED_STATE,
                    attemptIndex + 1,
                    totalCandidateChecks,
                    totalUniquenessChecks,
                    totalAcceptedRemovals,
                    totalSearchNodes,
                    lastAssessment,
                )
            }
            val solvedBoard = solvedResult.solution
            totalSearchNodes += solvedResult.searchNodes
            lastAttemptGivenCells = CellIndex.CELL_COUNT
            lastAttemptSolutionCount = 1

            if (SudokuValidator.validate(solvedBoard.board) !is BoardValidation.Complete) {
                return failure(
                    GenerationFailureReason.INVALID_GENERATED_STATE,
                    attemptIndex + 1,
                    totalCandidateChecks,
                    totalUniquenessChecks,
                    totalAcceptedRemovals,
                    totalSearchNodes,
                    lastAssessment,
                )
            }

            var currentBoard = solvedBoard.board
            val candidateOrder = shuffledCellIndices(
                GenerationSeedMixer.derive(attemptSeed, REMOVAL_SEED_SALT),
            )
            var checksThisAttempt = 0

            for (flatIndex in candidateOrder) {
                if (cancellation.isCancelled()) {
                    return failure(
                        GenerationFailureReason.CANCELLED,
                        attemptIndex + 1,
                        totalCandidateChecks,
                        totalUniquenessChecks,
                        totalAcceptedRemovals,
                        totalSearchNodes,
                        lastAssessment,
                    )
                }
                if (checksThisAttempt >= configuration.maxCandidateChecksPerAttempt) break
                if (currentBoard.emptyCellCount >= CellIndex.CELL_COUNT - MINIMUM_GIVENS) break

                checksThisAttempt++
                totalCandidateChecks++
                val cell = CellIndex.fromFlatIndex(flatIndex)
                val proposedBoard = (currentBoard.withValue(cell, SudokuBoard.EMPTY_VALUE)
                    as? BoardCreationResult.Created)?.board
                    ?: return failure(
                        GenerationFailureReason.INVALID_GENERATED_STATE,
                        attemptIndex + 1,
                        totalCandidateChecks,
                        totalUniquenessChecks,
                        totalAcceptedRemovals,
                        totalSearchNodes,
                        lastAssessment,
                    )

                totalUniquenessChecks++
                var removalAccepted = false
                when (
                    val uniqueness = solver.countSolutions(
                        board = proposedBoard,
                        limit = UNIQUENESS_LIMIT,
                        maxSearchNodes = configuration.maxNodesPerUniquenessCheck,
                        cancellation = cancellation,
                    )
                ) {
                    is SolutionCountResult.Completed -> {
                        totalSearchNodes += uniqueness.searchNodes
                        when (uniqueness.solutionCount) {
                            1 -> {
                                currentBoard = proposedBoard
                                totalAcceptedRemovals++
                                removalAccepted = true
                                lastAttemptGivenCells =
                                    CellIndex.CELL_COUNT - currentBoard.emptyCellCount
                                lastAttemptSolutionCount = 1
                            }
                            0 -> return failure(
                                GenerationFailureReason.INVALID_GENERATED_STATE,
                                attemptIndex + 1,
                                totalCandidateChecks,
                                totalUniquenessChecks,
                                totalAcceptedRemovals,
                                totalSearchNodes,
                                lastAssessment,
                            )
                            else -> Unit // A complete search may only return one here with limit two.
                        }
                    }
                    is SolutionCountResult.LimitReached -> {
                        totalSearchNodes += uniqueness.searchNodes
                        // Two or more solutions: retain the prior puzzle.
                    }
                    is SolutionCountResult.SearchBudgetExceeded -> {
                        totalSearchNodes += uniqueness.searchNodes
                        sawUniquenessBudget = true
                    }
                    is SolutionCountResult.Cancelled -> return failure(
                        GenerationFailureReason.CANCELLED,
                        attemptIndex + 1,
                        totalCandidateChecks,
                        totalUniquenessChecks,
                        totalAcceptedRemovals,
                        totalSearchNodes + uniqueness.searchNodes,
                        lastAssessment,
                    )
                    is SolutionCountResult.InvalidBoard -> return failure(
                        GenerationFailureReason.INVALID_GENERATED_STATE,
                        attemptIndex + 1,
                        totalCandidateChecks,
                        totalUniquenessChecks,
                        totalAcceptedRemovals,
                        totalSearchNodes,
                        lastAssessment,
                    )
                }

                if (!removalAccepted) continue
                if (currentBoard.emptyCellCount < configuration.minimumEmptyCells) continue
                when (
                    val rating = rater.assess(currentBoard, cancellation)
                ) {
                    is DifficultyAssessmentResult.Rated -> {
                        totalSearchNodes += rating.assessment.searchNodes
                        lastAssessment = rating.assessment
                        if (rating.assessment.difficulty == configuration.difficulty) {
                            return finishSuccess(
                                board = currentBoard,
                                solution = solvedBoard,
                                configuration = configuration,
                                assessment = rating.assessment,
                                attempts = attemptIndex + 1,
                                candidateChecks = totalCandidateChecks,
                                uniquenessChecks = totalUniquenessChecks,
                                acceptedRemovals = totalAcceptedRemovals,
                                searchNodes = totalSearchNodes,
                                cancellation = cancellation,
                            )
                        }
                    }
                    is DifficultyAssessmentResult.SearchBudgetExceeded -> {
                        totalSearchNodes += rating.searchNodes
                        sawRatingBudget = true
                    }
                    is DifficultyAssessmentResult.Cancelled -> return failure(
                        GenerationFailureReason.CANCELLED,
                        attemptIndex + 1,
                        totalCandidateChecks,
                        totalUniquenessChecks,
                        totalAcceptedRemovals,
                        totalSearchNodes + rating.searchNodes,
                        lastAssessment,
                    )
                    is DifficultyAssessmentResult.InvalidBoard,
                    is DifficultyAssessmentResult.Unsolvable,
                    -> return failure(
                        GenerationFailureReason.INVALID_GENERATED_STATE,
                        attemptIndex + 1,
                        totalCandidateChecks,
                        totalUniquenessChecks,
                        totalAcceptedRemovals,
                        totalSearchNodes,
                        lastAssessment,
                    )
                }
            }
        }

        val reason = when {
            sawRatingBudget -> GenerationFailureReason.RATING_SEARCH_BUDGET_EXCEEDED
            sawUniquenessBudget -> GenerationFailureReason.UNIQUENESS_SEARCH_BUDGET_EXCEEDED
            else -> GenerationFailureReason.DIFFICULTY_NOT_REACHED
        }
        return failure(
            reason,
            configuration.maxAttempts,
            totalCandidateChecks,
            totalUniquenessChecks,
            totalAcceptedRemovals,
            totalSearchNodes,
            lastAssessment,
            lastAttemptGivenCells,
            lastAttemptSolutionCount,
        )
    }

    private fun finishSuccess(
        board: SudokuBoard,
        solution: SudokuSolution,
        configuration: GenerationConfiguration,
        assessment: DifficultyAssessment,
        attempts: Int,
        candidateChecks: Int,
        uniquenessChecks: Int,
        acceptedRemovals: Int,
        searchNodes: Long,
        cancellation: CancellationSignal,
    ): GenerationResult {
        var verificationSearchNodes = 0L
        when (
            val finalCount = solver.countSolutions(
                board = board,
                limit = UNIQUENESS_LIMIT,
                maxSearchNodes = configuration.maxNodesPerUniquenessCheck,
                cancellation = cancellation,
            )
        ) {
            is SolutionCountResult.Completed -> if (finalCount.solutionCount != 1) {
                return failure(
                    GenerationFailureReason.INVALID_GENERATED_STATE,
                    attempts,
                    candidateChecks,
                    uniquenessChecks + 1,
                    acceptedRemovals,
                    searchNodes + finalCount.searchNodes,
                    assessment,
                )
            } else verificationSearchNodes = finalCount.searchNodes
            is SolutionCountResult.LimitReached,
            is SolutionCountResult.InvalidBoard,
            -> return failure(
                GenerationFailureReason.INVALID_GENERATED_STATE,
                attempts,
                candidateChecks,
                uniquenessChecks + 1,
                acceptedRemovals,
                searchNodes + finalCount.searchNodes,
                assessment,
            )
            is SolutionCountResult.SearchBudgetExceeded -> return failure(
                GenerationFailureReason.UNIQUENESS_SEARCH_BUDGET_EXCEEDED,
                attempts,
                candidateChecks,
                uniquenessChecks + 1,
                acceptedRemovals,
                searchNodes + finalCount.searchNodes,
                assessment,
            )
            is SolutionCountResult.Cancelled -> return failure(
                GenerationFailureReason.CANCELLED,
                attempts,
                candidateChecks,
                uniquenessChecks + 1,
                acceptedRemovals,
                searchNodes + finalCount.searchNodes,
                assessment,
            )
        }

        val puzzle = SudokuPuzzle.fromKnownUnique(
            givens = board,
            solution = solution,
            difficulty = assessment.difficulty,
            seed = configuration.seed,
        )
        return GenerationResult.Success(
            puzzle = puzzle,
            assessment = assessment,
            metrics = GenerationMetrics(
                attempts = attempts,
                candidateChecks = candidateChecks,
                uniquenessChecks = uniquenessChecks + 1,
                acceptedRemovals = acceptedRemovals,
                searchNodes = searchNodes + verificationSearchNodes,
                lastAssessment = assessment,
                lastAttemptGivenCells = CellIndex.CELL_COUNT - board.emptyCellCount,
                lastAttemptSolutionCount = 1,
            ),
        )
    }

    private fun failure(
        reason: GenerationFailureReason,
        attempts: Int,
        candidateChecks: Int,
        uniquenessChecks: Int,
        acceptedRemovals: Int,
        searchNodes: Long,
        lastAssessment: DifficultyAssessment?,
        lastAttemptGivenCells: Int? = null,
        lastAttemptSolutionCount: Int? = null,
    ) = GenerationResult.Failure(
        reason = reason,
        metrics = GenerationMetrics(
            attempts = attempts,
            candidateChecks = candidateChecks,
            uniquenessChecks = uniquenessChecks,
            acceptedRemovals = acceptedRemovals,
            searchNodes = searchNodes,
            lastAssessment = lastAssessment,
            lastAttemptGivenCells = lastAttemptGivenCells,
            lastAttemptSolutionCount = lastAttemptSolutionCount,
        ),
    )

    private fun shuffledCellIndices(seed: Long): List<Int> {
        val indices = (0 until CellIndex.CELL_COUNT).toMutableList()
        val random = Random(seed)
        for (index in indices.lastIndex downTo 1) {
            val other = random.nextInt(index + 1)
            val temp = indices[index]
            indices[index] = indices[other]
            indices[other] = temp
        }
        return indices
    }

    companion object {
        private const val UNIQUENESS_LIMIT = 2
        private const val MINIMUM_GIVENS = 17
        private const val SOLUTION_SEED_SALT = 0x51A7E5L
        private const val REMOVAL_SEED_SALT = 0xC4A7D1L
    }
}

/** Combines seed and attempt/salt as separate inputs instead of adding them. */
internal object GenerationSeedMixer {
    fun derive(seed: Long, salt: Long): Long {
        val saltHash = mix64(salt + GOLDEN_GAMMA)
        var mixed = seed xor saltHash
        mixed = (mixed xor (mixed ushr 30)) * -4658895280553007687L
        mixed = (mixed xor (mixed ushr 27)) * -7723592293110705685L
        return mixed xor (mixed ushr 31)
    }

    private fun mix64(input: Long): Long {
        var mixed = input
        mixed = (mixed xor (mixed ushr 30)) * -4658895280553007687L
        mixed = (mixed xor (mixed ushr 27)) * -7723592293110705685L
        return mixed xor (mixed ushr 31)
    }

    private const val GOLDEN_GAMMA = -7046029254386353131L
}
