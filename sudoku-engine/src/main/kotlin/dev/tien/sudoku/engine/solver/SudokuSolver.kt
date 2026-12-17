package dev.tien.sudoku.engine.solver

import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.model.SudokuSolution
import dev.tien.sudoku.engine.validation.BoardValidation
import dev.tien.sudoku.engine.validation.CellConflict
import dev.tien.sudoku.engine.validation.SudokuValidator
import java.util.Collections
import java.util.Random

sealed interface SolutionCountResult {
    val solutions: List<SudokuSolution>
    val searchNodes: Long

    /** Search exhausted before finding [solutionCount] solutions, including zero solutions. */
    data class Completed(
        val solutionCount: Int,
        override val solutions: List<SudokuSolution>,
        override val searchNodes: Long,
    ) : SolutionCountResult

    /** Search stopped exactly when this call reached its positive solution limit. */
    data class LimitReached(
        val limit: Int,
        override val solutions: List<SudokuSolution>,
        override val searchNodes: Long,
    ) : SolutionCountResult

    data class InvalidBoard(
        val conflicts: List<CellConflict>,
        override val searchNodes: Long = 0,
        override val solutions: List<SudokuSolution> = emptyList(),
    ) : SolutionCountResult

    data class Cancelled(
        override val searchNodes: Long,
        override val solutions: List<SudokuSolution>,
    ) : SolutionCountResult

    data class SearchBudgetExceeded(
        val maxSearchNodes: Long,
        override val searchNodes: Long,
        override val solutions: List<SudokuSolution>,
    ) : SolutionCountResult
}

sealed interface SolveResult {
    data class Solved(val solution: SudokuSolution, val searchNodes: Long) : SolveResult
    data class NoSolution(val searchNodes: Long) : SolveResult
    data class InvalidBoard(val conflicts: List<CellConflict>) : SolveResult
    data class Cancelled(val searchNodes: Long) : SolveResult
    data class SearchBudgetExceeded(val maxSearchNodes: Long, val searchNodes: Long) : SolveResult
}

/**
 * Backtracking Sudoku solver using minimum remaining values (MRV).
 * A supplied seed randomizes candidate order reproducibly; without one the search is stable.
 */
class SudokuSolver {
    fun solve(
        board: SudokuBoard,
        maxSearchNodes: Long = DEFAULT_MAX_SEARCH_NODES,
        seed: Long? = null,
        cancellation: CancellationSignal = CancellationSignal.THREAD_INTERRUPTED,
    ): SolveResult = when (
        val result = countSolutions(
            board = board,
            limit = 1,
            maxSearchNodes = maxSearchNodes,
            seed = seed,
            cancellation = cancellation,
        )
    ) {
        is SolutionCountResult.Completed -> if (result.solutionCount == 0) {
            SolveResult.NoSolution(result.searchNodes)
        } else {
            SolveResult.Solved(result.solutions.first(), result.searchNodes)
        }
        is SolutionCountResult.LimitReached -> SolveResult.Solved(
            result.solutions.first(),
            result.searchNodes,
        )
        is SolutionCountResult.InvalidBoard -> SolveResult.InvalidBoard(result.conflicts)
        is SolutionCountResult.Cancelled -> SolveResult.Cancelled(result.searchNodes)
        is SolutionCountResult.SearchBudgetExceeded -> SolveResult.SearchBudgetExceeded(
            result.maxSearchNodes,
            result.searchNodes,
        )
    }

    /**
     * Count solutions up to [limit]. MRV chooses the next empty cell with the fewest candidates.
     * The caller's board is never mutated. [limit] and [maxSearchNodes] must be positive.
     */
    fun countSolutions(
        board: SudokuBoard,
        limit: Int = 2,
        maxSearchNodes: Long = DEFAULT_MAX_SEARCH_NODES,
        seed: Long? = null,
        cancellation: CancellationSignal = CancellationSignal.THREAD_INTERRUPTED,
    ): SolutionCountResult {
        require(limit > 0) { "solution limit must be positive" }
        require(maxSearchNodes > 0) { "search node budget must be positive" }

        val conflicts = SudokuValidator.findConflicts(board)
        if (conflicts.isNotEmpty()) {
            return SolutionCountResult.InvalidBoard(conflicts)
        }

        val search = Search(
            initialValues = board.copyValues(),
            solutionLimit = limit,
            maxSearchNodes = maxSearchNodes,
            random = seed?.let(::Random),
            cancellation = cancellation,
        )
        search.run()

        val solutions = Collections.unmodifiableList(search.solutions.toList())
        return when {
            search.cancelled -> SolutionCountResult.Cancelled(search.nodesVisited, solutions)
            search.budgetExceeded -> SolutionCountResult.SearchBudgetExceeded(
                maxSearchNodes,
                search.nodesVisited,
                solutions,
            )
            search.solutions.size >= limit -> SolutionCountResult.LimitReached(
                limit,
                solutions,
                search.nodesVisited,
            )
            else -> SolutionCountResult.Completed(
                search.solutions.size,
                solutions,
                search.nodesVisited,
            )
        }
    }

    private class Search(
        initialValues: IntArray,
        private val solutionLimit: Int,
        private val maxSearchNodes: Long,
        private val random: Random?,
        private val cancellation: CancellationSignal,
    ) {
        private val values = initialValues
        private val rowMasks = IntArray(CellIndex.GRID_SIZE)
        private val columnMasks = IntArray(CellIndex.GRID_SIZE)
        private val regionMasks = IntArray(CellIndex.GRID_SIZE)
        val solutions = mutableListOf<SudokuSolution>()
        var nodesVisited: Long = 0
            private set
        var cancelled: Boolean = false
            private set
        var budgetExceeded: Boolean = false
            private set

        init {
            for (flatIndex in values.indices) {
                val digit = values[flatIndex]
                if (digit == SudokuBoard.EMPTY_VALUE) continue
                val cell = CellIndex.fromFlatIndex(flatIndex)
                val bit = 1 shl digit
                rowMasks[cell.row] = rowMasks[cell.row] or bit
                columnMasks[cell.column] = columnMasks[cell.column] or bit
                regionMasks[cell.regionIndex] = regionMasks[cell.regionIndex] or bit
            }
        }

        fun run() = search()

        private fun search() {
            if (solutions.size >= solutionLimit || cancelled || budgetExceeded) return
            if (cancellation.isCancelled()) {
                cancelled = true
                return
            }
            if (nodesVisited >= maxSearchNodes) {
                budgetExceeded = true
                return
            }
            nodesVisited++

            var selectedIndex = -1
            var selectedMask = 0
            var smallestCandidateCount = SudokuBoard.MAX_VALUE + 1
            for (flatIndex in values.indices) {
                if (values[flatIndex] != SudokuBoard.EMPTY_VALUE) continue
                val cell = CellIndex.fromFlatIndex(flatIndex)
                val candidates = FULL_DIGIT_MASK and (
                    rowMasks[cell.row] or columnMasks[cell.column] or regionMasks[cell.regionIndex]
                    ).inv()
                val candidateCount = Integer.bitCount(candidates)
                if (candidateCount == 0) return
                if (candidateCount < smallestCandidateCount) {
                    selectedIndex = flatIndex
                    selectedMask = candidates
                    smallestCandidateCount = candidateCount
                    if (candidateCount == 1) break
                }
            }

            if (selectedIndex == -1) {
                val solvedBoard = SudokuBoard.fromTrustedValues(values)
                solutions += SudokuSolution.fromVerifiedBoard(solvedBoard)
                return
            }

            val cell = CellIndex.fromFlatIndex(selectedIndex)
            val digits = candidateDigits(selectedMask)
            if (random != null) shuffle(digits, random)
            for (digit in digits) {
                val bit = 1 shl digit
                values[selectedIndex] = digit
                rowMasks[cell.row] = rowMasks[cell.row] or bit
                columnMasks[cell.column] = columnMasks[cell.column] or bit
                regionMasks[cell.regionIndex] = regionMasks[cell.regionIndex] or bit

                search()

                values[selectedIndex] = SudokuBoard.EMPTY_VALUE
                rowMasks[cell.row] = rowMasks[cell.row] xor bit
                columnMasks[cell.column] = columnMasks[cell.column] xor bit
                regionMasks[cell.regionIndex] = regionMasks[cell.regionIndex] xor bit
                if (solutions.size >= solutionLimit || cancelled || budgetExceeded) return
            }
        }

        private fun candidateDigits(mask: Int): MutableList<Int> =
            (SudokuBoard.MIN_DIGIT..SudokuBoard.MAX_VALUE)
                .filterTo(mutableListOf()) { digit -> mask and (1 shl digit) != 0 }

        private fun shuffle(values: MutableList<Int>, random: Random) {
            for (index in values.lastIndex downTo 1) {
                val other = random.nextInt(index + 1)
                val temp = values[index]
                values[index] = values[other]
                values[other] = temp
            }
        }
    }

    companion object {
        const val DEFAULT_MAX_SEARCH_NODES: Long = 2_000_000
        private const val FULL_DIGIT_MASK = 0b11_1111_1110
    }
}
