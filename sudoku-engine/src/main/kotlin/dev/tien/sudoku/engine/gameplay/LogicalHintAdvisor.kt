package dev.tien.sudoku.engine.gameplay

import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.validation.SudokuValidator

enum class LogicalTechnique { NAKED_SINGLE, HIDDEN_SINGLE, NAKED_PAIR }

/** A deduction with enough evidence for the UI to explain and highlight it. */
data class LogicalHint(
    val technique: LogicalTechnique,
    val target: CellIndex,
    val digit: Int?,
    val involvedCells: List<CellIndex>,
    val eliminatedCandidates: Set<Int> = emptySet(),
    val explanation: String,
)

/** Finds only elementary, directly verifiable deductions. The input must be conflict-free. */
object LogicalHintAdvisor {
    fun next(board: SudokuBoard): LogicalHint? {
        if (!SudokuValidator.isLocallyValid(board)) return null
        for (flat in 0 until CellIndex.CELL_COUNT) {
            val cell = CellIndex.fromFlatIndex(flat)
            if (board[cell] == 0 && SudokuValidator.candidates(board, cell).size == 1) {
                val digit = SudokuValidator.candidates(board, cell).single()
                return LogicalHint(LogicalTechnique.NAKED_SINGLE, cell, digit, listOf(cell),
                    explanation = "Row ${cell.row + 1}, column ${cell.column + 1} has only one legal candidate: $digit.")
            }
        }

        val units = allUnits()
        for ((unitName, cells) in units) {
            for (digit in 1..9) {
                val possible = cells.filter { board[it] == 0 && digit in SudokuValidator.candidates(board, it) }
                if (possible.size == 1) {
                    val cell = possible.single()
                    return LogicalHint(LogicalTechnique.HIDDEN_SINGLE, cell, digit, listOf(cell),
                        explanation = "In this $unitName, $digit has only one possible square: row ${cell.row + 1}, column ${cell.column + 1}.")
                }
            }
        }

        return findNakedPair(board)
    }

    /** Returns a directly verified Naked Pair elimination, independent of easier hints in the board. */
    fun findNakedPair(board: SudokuBoard): LogicalHint? {
        if (!SudokuValidator.isLocallyValid(board)) return null
        val units = allUnits()
        for ((unitName, cells) in units) {
            val pairs = cells.filter { board[it] == 0 }
                .map { it to SudokuValidator.candidates(board, it) }
                .filter { it.second.size == 2 }
            for (firstIndex in pairs.indices) for (secondIndex in firstIndex + 1 until pairs.size) {
                val first = pairs[firstIndex]
                val second = pairs[secondIndex]
                if (first.second != second.second) continue
                val pairCells = setOf(first.first, second.first)
                val digits = first.second
                val target = cells.firstOrNull { candidateCell ->
                    candidateCell !in pairCells && board[candidateCell] == 0 &&
                        SudokuValidator.candidates(board, candidateCell).intersect(digits).isNotEmpty()
                } ?: continue
                val removed = SudokuValidator.candidates(board, target).intersect(digits)
                return LogicalHint(
                    technique = LogicalTechnique.NAKED_PAIR,
                    target = target,
                    digit = null,
                    involvedCells = listOf(first.first, second.first, target),
                    eliminatedCandidates = removed,
                    explanation = "In the $unitName, cells r${first.first.row + 1}c${first.first.column + 1} and r${second.first.row + 1}c${second.first.column + 1} share the pair (${digits.sorted().joinToString()}); eliminate ${removed.sorted().joinToString()} from r${target.row + 1}c${target.column + 1}.",
                )
            }
        }
        return null
    }

    private fun allUnits(): List<Pair<String, List<CellIndex>>> = buildList {
        for (index in 0..8) {
            add("row" to List(9) { column -> CellIndex(index, column) })
            add("column" to List(9) { row -> CellIndex(row, index) })
            val startRow = index / 3 * 3
            val startColumn = index % 3 * 3
            add("box" to buildList { for (row in startRow until startRow + 3) for (column in startColumn until startColumn + 3) add(CellIndex(row, column)) })
        }
    }
}
