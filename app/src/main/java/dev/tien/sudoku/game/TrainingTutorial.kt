package dev.tien.sudoku.game

import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.gameplay.LogicalHint
import dev.tien.sudoku.engine.gameplay.LogicalHintAdvisor
import dev.tien.sudoku.engine.gameplay.LogicalTechnique
import dev.tien.sudoku.engine.gameplay.SudokuGameplay
import dev.tien.sudoku.engine.model.BoardCreationResult
import dev.tien.sudoku.engine.model.SudokuBoard

data class TutorialLesson(
    val id: String,
    val title: String,
    val instruction: String,
    val board: SudokuBoard,
    val focusCells: List<CellIndex>,
    val selectableDigits: Set<Int>,
    val requiredDigit: Int?,
    val explanation: String,
    val requiresCellSelection: Boolean = true,
)

/** Every practice board and candidate lesson is produced or checked by the real Sudoku engine. */
object TrainingTutorial {
    const val ID = "guided-basics-v1"
    const val CHECKPOINT_COUNT = 5

    private val classicBoard = board(
        "530070000", "600195000", "098000060", "800060003", "400803001",
        "700020006", "060000280", "000419005", "000080079",
    )
    private val pairBoard = board(
        "001203456", "700000000", "000000000", "000000000", "000000000",
        "000000000", "000000000", "000000000", "000000000",
    )
    private val hiddenSingleBoard = board(
        "000670010", "072100000", "098042007", "809701023", "006000790",
        "713924800", "061000084", "287400630", "300286170",
    )

    fun lessons(): List<TutorialLesson> {
        val noteCell = CellIndex(0, 2)
        val noteCandidates = SudokuGameplay.candidates(classicBoard, noteCell)
        require(noteCandidates.isNotEmpty()) { "Tutorial note example has no legal candidates" }

        val nakedBoard = classicBoard
        val nakedHint = firstHintOfType(nakedBoard, LogicalTechnique.NAKED_SINGLE)
        val hiddenBoard = hiddenSingleBoard
        val hiddenHint = LogicalHintAdvisor.next(hiddenBoard)
        require(hiddenHint?.technique == LogicalTechnique.HIDDEN_SINGLE) {
            "Tutorial hidden-single example no longer yields a hidden single"
        }
        val pairHint = LogicalHintAdvisor.findNakedPair(pairBoard)
            ?: error("Tutorial naked-pair example no longer yields a pair")
        require(pairHint.eliminatedCandidates.isNotEmpty())
        require(pairHint.eliminatedCandidates.all { it in SudokuGameplay.candidates(pairBoard, pairHint.target) })

        val ruleCell = CellIndex(0, 2)
        return listOf(
            TutorialLesson(
                "RULES", "Rows, columns and boxes",
                "Choose a square, then notice its row, column and 3×3 box. Each group may contain digits 1–9 once.",
                classicBoard, listOf(ruleCell), emptySet(), null,
                "The selected square is constrained by exactly one row, one column and one 3×3 box.",
            ),
            TutorialLesson(
                "NOTES", "Pencil-mark candidates",
                "Choose the highlighted empty square and choose any candidate verified by the board.",
                classicBoard, listOf(noteCell), noteCandidates, null,
                "Notes are reminders only. Candidates are computed from the square's current row, column and box.",
            ),
            lessonForHint("NAKED_SINGLE", "Naked Single", nakedBoard, nakedHint,
                "Choose the highlighted square and its only legal candidate."),
            lessonForHint("HIDDEN_SINGLE", "Hidden Single", hiddenBoard, hiddenHint,
                "Choose the highlighted square and the digit that has only one possible place in its unit."),
            TutorialLesson(
                "NAKED_PAIR", "Naked Pair",
                "Select the two pair squares and the affected square, then choose a candidate the pair removes.",
                pairBoard, pairHint.involvedCells, pairHint.eliminatedCandidates, null,
                pairHint.explanation,
            ),
        )
    }

    fun isObjectiveComplete(lesson: TutorialLesson, selectedCells: Set<CellIndex>, selectedDigit: Int?): Boolean = when (lesson.id) {
        "RULES" -> selectedCells.any { it in lesson.focusCells }
        "NOTES" -> selectedCells.containsAll(lesson.focusCells) && selectedDigit in lesson.selectableDigits
        "NAKED_PAIR" -> selectedCells.containsAll(lesson.focusCells) && selectedDigit in lesson.selectableDigits
        else -> selectedCells.containsAll(lesson.focusCells) && selectedDigit == lesson.requiredDigit
    }

    private fun lessonForHint(id: String, title: String, board: SudokuBoard, hint: LogicalHint, instruction: String) =
        TutorialLesson(
            id, title, instruction, board, listOf(hint.target),
            SudokuGameplay.candidates(board, hint.target), hint.digit, hint.explanation,
        ).also { lesson ->
            require(hint.digit != null && hint.digit in lesson.selectableDigits)
        }

    private fun firstHintOfType(board: SudokuBoard, technique: LogicalTechnique): LogicalHint {
        var current = board
        repeat(CellIndex.CELL_COUNT) {
            val hint = LogicalHintAdvisor.next(current) ?: error("Tutorial puzzle has no next logical move")
            if (hint.technique == technique) return hint
            require(hint.technique == LogicalTechnique.NAKED_SINGLE)
            val digit = requireNotNull(hint.digit)
            current = (current.withValue(hint.target, digit) as? BoardCreationResult.Created)?.board
                ?: error("Naked Single example could not be applied to its board")
        }
        error("Tutorial puzzle did not produce $technique")
    }

    private fun board(vararg rows: String): SudokuBoard {
        require(rows.size == CellIndex.GRID_SIZE && rows.all { it.length == CellIndex.GRID_SIZE })
        val values = rows.flatMap { row -> row.map(Char::digitToInt) }
        return (SudokuBoard.fromValues(values) as? BoardCreationResult.Created)?.board
            ?: error("Tutorial board is not structurally valid")
    }
}
