package dev.tien.sudoku.game

import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.gameplay.CompletionResult
import dev.tien.sudoku.engine.gameplay.HintResult
import dev.tien.sudoku.engine.gameplay.LogicalHint
import dev.tien.sudoku.engine.gameplay.LogicalHintAdvisor
import dev.tien.sudoku.engine.gameplay.MoveEvaluation
import dev.tien.sudoku.engine.gameplay.SolutionCheckingPolicy
import dev.tien.sudoku.engine.gameplay.SolutionMatch
import dev.tien.sudoku.engine.gameplay.SudokuGameplay
import dev.tien.sudoku.engine.model.BoardCreationResult
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.model.SudokuPuzzle
import dev.tien.sudoku.engine.validation.SudokuValidator
import java.util.Collections

enum class GameSessionStatus { PLAYING, PAUSED, COMPLETED, FAILED }
enum class SudokuInputMode { VALUE, NOTES }

sealed interface HintActionResult {
    data class Applied(
        val session: GameSession,
        val cell: CellIndex,
        val value: Int,
        val logicalHint: LogicalHint? = null,
    ) : HintActionResult
    data class Explained(val session: GameSession, val hint: LogicalHint) : HintActionResult
    data object NoEligibleCell : HintActionResult
    data object GivenInvariantBroken : HintActionResult
}

/**
 * Immutable source of truth for one in-memory game. Notes are stored as digit bit masks and
 * exposed as copies. Undo history includes board, notes, selection and input mode; assistance
 * counters and active time are intentionally historical and do not rewind.
 */
class GameSession private constructor(
    val id: String,
    val puzzle: SudokuPuzzle,
    val requestedDifficulty: SudokuDifficulty,
    val assessedDifficulty: SudokuDifficulty,
    val currentBoard: SudokuBoard,
    val selectedCell: CellIndex?,
    val inputMode: SudokuInputMode,
    private val noteMasks: List<Int>,
    val elapsedBeforeCurrentRunMillis: Long,
    private val activeSinceMonotonicMillis: Long?,
    val mistakeCount: Int,
    val hintCount: Int,
    private val undoHistory: List<UndoSnapshot>,
    private val redoHistory: List<UndoSnapshot>,
    val status: GameSessionStatus,
    val modeConfig: GameModeConfig,
    val failureReason: GameFailureReason? = null,
) {
    val trainingGuidance: String
        get() = when {
            modeConfig.mode != GameModeId.TRAINING -> ""
            selectedCell == null -> "Practice objective: choose an empty square, inspect its legal candidates, then solve it with a small step."
            puzzle.isGiven(selectedCell) -> "That square is a fixed clue. Choose an empty square to practice."
            inputMode == SudokuInputMode.NOTES -> "Practice notes: add or remove a pencil mark. Then turn Notes off and enter one legal candidate as the answer."
            currentBoard[selectedCell] == SudokuBoard.EMPTY_VALUE -> "Legal candidates for this square: ${SudokuGameplay.candidates(currentBoard, selectedCell).sorted().joinToString().ifEmpty { "none (check for a conflict)" }}. A digit must not repeat in its row, column or 3×3 box."
            else -> "Review your entry. Use Undo to restore the previous move or Erase to clear this square."
        }

    val canUndo: Boolean
        get() = status == GameSessionStatus.PLAYING && undoHistory.isNotEmpty()

    val undoDepth: Int
        get() = undoHistory.size

    val canRedo: Boolean
        get() = status == GameSessionStatus.PLAYING && redoHistory.isNotEmpty()

    val redoDepth: Int
        get() = redoHistory.size

    val progressFraction: Float
        get() {
            val editable = (0 until CellIndex.CELL_COUNT).count { index -> !puzzle.isGiven(CellIndex.fromFlatIndex(index)) }
            if (editable == 0) return 1f
            val correct = (0 until CellIndex.CELL_COUNT).count { index ->
                val cell = CellIndex.fromFlatIndex(index)
                !puzzle.isGiven(cell) && currentBoard[cell] == puzzle.solution.board[cell]
            }
            return correct.toFloat() / editable
        }

    val remainingDigitCounts: List<Int>
        get() = (SudokuBoard.MIN_DIGIT..SudokuBoard.MAX_VALUE).map { digit ->
            (9 - (0 until CellIndex.CELL_COUNT).count { currentBoard[CellIndex.fromFlatIndex(it)] == digit }).coerceAtLeast(0)
        }

    val completedRows: Int
        get() = (0 until CellIndex.GRID_SIZE).count { row ->
            (0 until CellIndex.GRID_SIZE).map { column -> currentBoard[CellIndex(row, column)] }.toSet() == DIGITS
        }

    val completedColumns: Int
        get() = (0 until CellIndex.GRID_SIZE).count { column ->
            (0 until CellIndex.GRID_SIZE).map { row -> currentBoard[CellIndex(row, column)] }.toSet() == DIGITS
        }

    val completedRegions: Int
        get() = (0 until CellIndex.GRID_SIZE).count { region ->
            val startRow = region / CellIndex.REGION_SIZE * CellIndex.REGION_SIZE
            val startColumn = region % CellIndex.REGION_SIZE * CellIndex.REGION_SIZE
            buildSet {
                for (row in startRow until startRow + CellIndex.REGION_SIZE) {
                    for (column in startColumn until startColumn + CellIndex.REGION_SIZE) add(currentBoard[CellIndex(row, column)])
                }
            } == DIGITS
        }

    fun elapsedActiveTimeAt(nowMonotonicMillis: Long): Long =
        if (status == GameSessionStatus.PLAYING && activeSinceMonotonicMillis != null) {
            elapsedBeforeCurrentRunMillis + (nowMonotonicMillis - activeSinceMonotonicMillis).coerceAtLeast(0L)
        } else {
            elapsedBeforeCurrentRunMillis
        }

    fun noteDigitsAt(cell: CellIndex, showAutomaticCandidates: Boolean = false): Set<Int> {
        val mask = noteMasks[cell.flatIndex]
        val manual = (SudokuBoard.MIN_DIGIT..SudokuBoard.MAX_VALUE)
            .filterTo(linkedSetOf()) { digit -> mask and digitBit(digit) != 0 }
        if (manual.isEmpty() && showAutomaticCandidates && !puzzle.isGiven(cell)) {
            return SudokuGameplay.candidates(currentBoard, cell)
        }
        return manual
    }

    fun candidatesAt(cell: CellIndex): Set<Int> = SudokuGameplay.candidates(currentBoard, cell)

    /** Returns a frozen snapshot for Room. Running time is captured, but restore will be paused. */
    fun snapshotForPersistence(nowMonotonicMillis: Long): GameSessionSnapshot {
        require(status == GameSessionStatus.PLAYING || status == GameSessionStatus.PAUSED) { "Terminal games are recorded as results" }
        return GameSessionSnapshot(
            sessionId = id,
            puzzle = puzzle,
            currentBoard = currentBoard,
            selectedCell = selectedCell,
            inputMode = inputMode,
            noteMasks = Collections.unmodifiableList(noteMasks.toList()),
            elapsedActiveMillis = elapsedActiveTimeAt(nowMonotonicMillis),
            mistakeCount = mistakeCount,
            hintCount = hintCount,
            undoHistory = Collections.unmodifiableList(undoHistory.map { snapshot ->
                GameUndoSnapshot(
                    board = snapshot.currentBoard,
                    noteMasks = Collections.unmodifiableList(snapshot.noteMasks.toList()),
                    selectedCell = snapshot.selectedCell,
                    inputMode = snapshot.inputMode,
                )
            }),
            modeConfig = modeConfig,
            redoHistory = Collections.unmodifiableList(redoHistory.map { snapshot ->
                GameUndoSnapshot(
                    board = snapshot.currentBoard,
                    noteMasks = Collections.unmodifiableList(snapshot.noteMasks.toList()),
                    selectedCell = snapshot.selectedCell,
                    inputMode = snapshot.inputMode,
                )
            }),
        )
    }

    fun select(cell: CellIndex): GameSession =
        if (status != GameSessionStatus.PLAYING || selectedCell == cell) this
        else revised(selectedCell = cell)

    fun toggleInputMode(): GameSession =
        if (status != GameSessionStatus.PLAYING) this
        else revised(
            inputMode = if (inputMode == SudokuInputMode.VALUE) SudokuInputMode.NOTES else SudokuInputMode.VALUE,
        )

    /** In Notes mode a digit toggles a note in an empty editable cell; otherwise it enters a value. */
    fun enterDigit(digit: Int, nowMonotonicMillis: Long, cleanupInvalidNotes: Boolean = true): GameSession {
        val expired = expireIfTimeLimitReached(nowMonotonicMillis)
        if (expired !== this) return expired
        if (status != GameSessionStatus.PLAYING || digit !in SudokuBoard.MIN_DIGIT..SudokuBoard.MAX_VALUE) {
            return this
        }
        val cell = selectedCell ?: return this
        if (puzzle.isGiven(cell)) return this

        if (inputMode == SudokuInputMode.NOTES) {
            if (currentBoard[cell] != SudokuBoard.EMPTY_VALUE) return this
            val oldMask = noteMasks[cell.flatIndex]
            val bit = digitBit(digit)
            val newMask = oldMask xor bit
            if (newMask == oldMask) return this
            val changedNotes = noteMasks.toMutableList().apply { set(cell.flatIndex, newMask) }
            return revised(noteMasks = changedNotes, undoHistory = appendUndo(), redoHistory = emptyList())
        }

        if (currentBoard[cell] == digit) return this
        val proposal = SudokuGameplay.proposeMove(
            puzzle = puzzle,
            currentBoard = currentBoard,
            cell = cell,
            value = digit,
            solutionCheckingPolicy = SolutionCheckingPolicy.ALSO_COMPARE_WITH_SOLUTION,
        ) as? MoveEvaluation.Proposed ?: return this
        val changedBoard = proposal.board
        val changedNotes = noteMasks.toMutableList().apply { set(cell.flatIndex, 0) }
        if (cleanupInvalidNotes) pruneInvalidNotes(changedBoard, changedNotes)
        val wrongCount = mistakeCount + if (proposal.solutionMatch == SolutionMatch.DIFFERS_FROM_SOLUTION && modeConfig.mode != GameModeId.ZEN) 1 else 0
        val moved = revised(
            currentBoard = changedBoard,
            noteMasks = changedNotes,
            mistakeCount = wrongCount,
            undoHistory = appendUndo(),
            redoHistory = emptyList(),
        ).failIfMistakeLimitReached(nowMonotonicMillis)
        return moved.finishIfSolved(nowMonotonicMillis)
    }

    /** In Notes mode erase clears only notes; in Value mode it clears the value and cell notes. */
    fun erase(): GameSession {
        if (status != GameSessionStatus.PLAYING) return this
        val cell = selectedCell ?: return this
        if (puzzle.isGiven(cell)) return this
        val oldValue = currentBoard[cell]
        val oldNotes = noteMasks[cell.flatIndex]
        val clearValue = inputMode == SudokuInputMode.VALUE
        if ((!clearValue || oldValue == SudokuBoard.EMPTY_VALUE) && oldNotes == 0) return this

        val changedBoard = if (clearValue && oldValue != SudokuBoard.EMPTY_VALUE) {
            currentBoard.withValue(cell, SudokuBoard.EMPTY_VALUE).createdBoard()
        } else currentBoard
        val changedNotes = noteMasks.toMutableList().apply { set(cell.flatIndex, 0) }
        return revised(
            currentBoard = changedBoard,
            noteMasks = changedNotes,
            undoHistory = appendUndo(),
            redoHistory = emptyList(),
        )
    }

    fun undo(): GameSession {
        if (!canUndo) return this
        val previous = undoHistory.last()
        return revised(
            currentBoard = previous.currentBoard,
            noteMasks = previous.noteMasks,
            selectedCell = previous.selectedCell,
            inputMode = previous.inputMode,
            undoHistory = undoHistory.dropLast(1),
            redoHistory = (redoHistory + snapshot()).takeLast(MAX_UNDO_DEPTH),
        )
    }

    fun redo(): GameSession {
        if (!canRedo) return this
        val next = redoHistory.last()
        return revised(
            currentBoard = next.currentBoard,
            noteMasks = next.noteMasks,
            selectedCell = next.selectedCell,
            inputMode = next.inputMode,
            undoHistory = (undoHistory + snapshot()).takeLast(MAX_UNDO_DEPTH),
            redoHistory = redoHistory.dropLast(1),
        )
    }

    fun requestHint(nowMonotonicMillis: Long, cleanupInvalidNotes: Boolean = true): HintActionResult {
        if (status != GameSessionStatus.PLAYING) return HintActionResult.NoEligibleCell
        val hasWrongPlayerEntry = (0 until CellIndex.CELL_COUNT).any { flat ->
            val cell = CellIndex.fromFlatIndex(flat)
            !puzzle.isGiven(cell) && currentBoard[cell] != 0 && currentBoard[cell] != puzzle.solution.board[cell]
        }
        if (!hasWrongPlayerEntry) {
            val logical = LogicalHintAdvisor.next(currentBoard)
            if (logical != null) {
                if (logical.digit == null) {
                    return HintActionResult.Explained(
                        revised(selectedCell = logical.target, hintCount = hintCount + 1),
                        logical,
                    )
                }
                val digit = requireNotNull(logical.digit)
                val changedBoard = currentBoard.withValue(logical.target, digit).createdBoard()
                val changedNotes = noteMasks.toMutableList().apply { set(logical.target.flatIndex, 0) }
                if (cleanupInvalidNotes) pruneInvalidNotes(changedBoard, changedNotes)
                val updated = revised(
                    currentBoard = changedBoard,
                    selectedCell = logical.target,
                    noteMasks = changedNotes,
                    hintCount = hintCount + 1,
                    undoHistory = appendUndo(),
                    redoHistory = emptyList(),
                ).finishIfSolved(nowMonotonicMillis)
                return HintActionResult.Applied(updated, logical.target, digit, logical)
            }
        }
        return when (val result = SudokuGameplay.hint(puzzle, currentBoard, selectedCell)) {
            is HintResult.Available -> {
                val hint = result.hint
                val changedBoard = currentBoard.withValue(hint.cell, hint.value).createdBoard()
                val changedNotes = noteMasks.toMutableList().apply { set(hint.cell.flatIndex, 0) }
                if (cleanupInvalidNotes) pruneInvalidNotes(changedBoard, changedNotes)
                val updated = revised(
                    currentBoard = changedBoard,
                    selectedCell = hint.cell,
                    noteMasks = changedNotes,
                    hintCount = hintCount + 1,
                    undoHistory = appendUndo(),
                    redoHistory = emptyList(),
                ).finishIfSolved(nowMonotonicMillis)
                HintActionResult.Applied(updated, hint.cell, hint.value)
            }
            HintResult.NoEligibleCell -> HintActionResult.NoEligibleCell
            HintResult.GivenInvariantBroken -> HintActionResult.GivenInvariantBroken
        }
    }

    fun pause(nowMonotonicMillis: Long): GameSession {
        val expired = expireIfTimeLimitReached(nowMonotonicMillis)
        if (expired !== this) return expired
        if (status != GameSessionStatus.PLAYING) return this
        return revised(
            elapsedBeforeCurrentRunMillis = elapsedActiveTimeAt(nowMonotonicMillis),
            activeSinceMonotonicMillis = null,
            status = GameSessionStatus.PAUSED,
        )
    }

    fun resume(nowMonotonicMillis: Long): GameSession {
        if (status != GameSessionStatus.PAUSED) return this
        return revised(
            activeSinceMonotonicMillis = nowMonotonicMillis,
            status = GameSessionStatus.PLAYING,
        ).expireIfTimeLimitReached(nowMonotonicMillis)
    }

    fun expireIfTimeLimitReached(nowMonotonicMillis: Long): GameSession {
        val limit = modeConfig.timeLimitMillis ?: return this
        if (status != GameSessionStatus.PLAYING || elapsedActiveTimeAt(nowMonotonicMillis) < limit) return this
        return revised(
            elapsedBeforeCurrentRunMillis = limit,
            activeSinceMonotonicMillis = null,
            status = GameSessionStatus.FAILED,
            failureReason = GameFailureReason.TIME_EXPIRED,
        )
    }

    private fun failIfMistakeLimitReached(nowMonotonicMillis: Long): GameSession {
        val limit = modeConfig.mistakeLimit ?: return this
        if (mistakeCount < limit) return this
        return revised(
            elapsedBeforeCurrentRunMillis = elapsedActiveTimeAt(nowMonotonicMillis),
            activeSinceMonotonicMillis = null,
            status = GameSessionStatus.FAILED,
            failureReason = GameFailureReason.MISTAKE_LIMIT_REACHED,
        )
    }

    fun restart(newId: String, nowMonotonicMillis: Long): GameSession =
        create(puzzle, newId, nowMonotonicMillis, requestedDifficulty, modeConfig)

    private fun finishIfSolved(nowMonotonicMillis: Long): GameSession =
        if (SudokuGameplay.checkCompletion(puzzle, currentBoard) is CompletionResult.Complete) {
            revised(
                elapsedBeforeCurrentRunMillis = elapsedActiveTimeAt(nowMonotonicMillis),
                activeSinceMonotonicMillis = null,
                status = GameSessionStatus.COMPLETED,
            )
        } else this

    private fun appendUndo(): List<UndoSnapshot> =
        (undoHistory + snapshot()).takeLast(MAX_UNDO_DEPTH)

    private fun pruneInvalidNotes(board: SudokuBoard, masks: MutableList<Int>) {
        for (index in 0 until CellIndex.CELL_COUNT) {
            val cell = CellIndex.fromFlatIndex(index)
            if (board[cell] != SudokuBoard.EMPTY_VALUE || puzzle.isGiven(cell) || masks[index] == 0) continue
            val legalMask = SudokuGameplay.candidates(board, cell).fold(0) { mask, digit -> mask or digitBit(digit) }
            masks[index] = masks[index] and legalMask
        }
    }

    private fun snapshot(): UndoSnapshot = UndoSnapshot(
        currentBoard = currentBoard,
        noteMasks = immutableMasks(noteMasks),
        selectedCell = selectedCell,
        inputMode = inputMode,
    )

    private fun revised(
        currentBoard: SudokuBoard = this.currentBoard,
        selectedCell: CellIndex? = this.selectedCell,
        inputMode: SudokuInputMode = this.inputMode,
        noteMasks: List<Int> = this.noteMasks,
        elapsedBeforeCurrentRunMillis: Long = this.elapsedBeforeCurrentRunMillis,
        activeSinceMonotonicMillis: Long? = this.activeSinceMonotonicMillis,
        mistakeCount: Int = this.mistakeCount,
        hintCount: Int = this.hintCount,
        undoHistory: List<UndoSnapshot> = this.undoHistory,
        redoHistory: List<UndoSnapshot> = this.redoHistory,
        status: GameSessionStatus = this.status,
        failureReason: GameFailureReason? = this.failureReason,
    ) = GameSession(
        id = id,
        puzzle = puzzle,
        requestedDifficulty = requestedDifficulty,
        assessedDifficulty = assessedDifficulty,
        currentBoard = currentBoard,
        selectedCell = selectedCell,
        inputMode = inputMode,
        noteMasks = immutableMasks(noteMasks),
        elapsedBeforeCurrentRunMillis = elapsedBeforeCurrentRunMillis,
        activeSinceMonotonicMillis = activeSinceMonotonicMillis,
        mistakeCount = mistakeCount,
        hintCount = hintCount,
        undoHistory = Collections.unmodifiableList(undoHistory.toList()),
        redoHistory = Collections.unmodifiableList(redoHistory.toList()),
        status = status,
        modeConfig = modeConfig,
        failureReason = failureReason,
    )

    private class UndoSnapshot(
        val currentBoard: SudokuBoard,
        noteMasks: List<Int>,
        val selectedCell: CellIndex?,
        val inputMode: SudokuInputMode,
    ) {
        val noteMasks: List<Int> = immutableMasks(noteMasks)
    }

    companion object {
        const val MAX_UNDO_DEPTH = 100
        private const val FULL_NOTE_MASK = 0b11_1111_1110
        private val DIGITS = (SudokuBoard.MIN_DIGIT..SudokuBoard.MAX_VALUE).toSet()

        fun create(
            puzzle: SudokuPuzzle,
            id: String,
            nowMonotonicMillis: Long,
            requestedDifficulty: SudokuDifficulty = puzzle.difficulty,
            modeConfig: GameModeConfig = GameModeConfig.classic(requestedDifficulty),
        ): GameSession {
            require(id.isNotBlank())
            require(requestedDifficulty == puzzle.difficulty) {
                "A generated puzzle must match its requested difficulty"
            }
            require(modeConfig.difficulty == puzzle.difficulty)
            return GameSession(
                id = id,
                puzzle = puzzle,
                requestedDifficulty = requestedDifficulty,
                assessedDifficulty = puzzle.difficulty,
                currentBoard = puzzle.givens,
                selectedCell = null,
                inputMode = SudokuInputMode.VALUE,
                noteMasks = immutableMasks(List(CellIndex.CELL_COUNT) { 0 }),
                elapsedBeforeCurrentRunMillis = 0L,
                activeSinceMonotonicMillis = nowMonotonicMillis,
                mistakeCount = 0,
                hintCount = 0,
                undoHistory = emptyList(),
                redoHistory = emptyList(),
                status = GameSessionStatus.PLAYING,
                modeConfig = modeConfig,
            )
        }

        /** Rebuilds a validated stored session as paused; process downtime is never counted. */
        fun restore(snapshot: GameSessionSnapshot): GameSession {
            require(snapshot.sessionId.isNotBlank())
            require(snapshot.modeConfig.difficulty == snapshot.puzzle.difficulty)
            require(snapshot.elapsedActiveMillis >= 0L)
            require(snapshot.mistakeCount >= 0 && snapshot.hintCount >= 0)
            require(snapshot.undoHistory.size <= MAX_UNDO_DEPTH)
            require(snapshot.redoHistory.size <= MAX_UNDO_DEPTH)
            require(snapshot.currentBoard.preservesGivens(snapshot.puzzle))
            requireValidNotes(snapshot.currentBoard, snapshot.puzzle, snapshot.noteMasks)
            snapshot.undoHistory.forEach { undo ->
                require(undo.board.preservesGivens(snapshot.puzzle))
                requireValidNotes(undo.board, snapshot.puzzle, undo.noteMasks)
            }
            snapshot.redoHistory.forEach { redo ->
                require(redo.board.preservesGivens(snapshot.puzzle))
                requireValidNotes(redo.board, snapshot.puzzle, redo.noteMasks)
            }
            return GameSession(
                id = snapshot.sessionId,
                puzzle = snapshot.puzzle,
                requestedDifficulty = snapshot.puzzle.difficulty,
                assessedDifficulty = snapshot.puzzle.difficulty,
                currentBoard = snapshot.currentBoard,
                selectedCell = snapshot.selectedCell,
                inputMode = snapshot.inputMode,
                noteMasks = immutableMasks(snapshot.noteMasks),
                elapsedBeforeCurrentRunMillis = snapshot.elapsedActiveMillis,
                activeSinceMonotonicMillis = null,
                mistakeCount = snapshot.mistakeCount,
                hintCount = snapshot.hintCount,
                undoHistory = Collections.unmodifiableList(snapshot.undoHistory.map { undo ->
                    UndoSnapshot(
                        currentBoard = undo.board,
                        noteMasks = immutableMasks(undo.noteMasks),
                        selectedCell = undo.selectedCell,
                        inputMode = undo.inputMode,
                    )
                }),
                redoHistory = Collections.unmodifiableList(snapshot.redoHistory.map { redo ->
                    UndoSnapshot(
                        currentBoard = redo.board,
                        noteMasks = immutableMasks(redo.noteMasks),
                        selectedCell = redo.selectedCell,
                        inputMode = redo.inputMode,
                    )
                }),
                status = GameSessionStatus.PAUSED,
                modeConfig = snapshot.modeConfig,
            )
        }

        private fun digitBit(digit: Int): Int = 1 shl digit

        private fun immutableMasks(masks: List<Int>): List<Int> {
            require(masks.size == CellIndex.CELL_COUNT)
            require(masks.all { it >= 0 && (it and FULL_NOTE_MASK) == it })
            return Collections.unmodifiableList(masks.toList())
        }

        private fun requireValidNotes(board: SudokuBoard, puzzle: SudokuPuzzle, masks: List<Int>) {
            immutableMasks(masks)
            for (flatIndex in 0 until CellIndex.CELL_COUNT) {
                val cell = CellIndex.fromFlatIndex(flatIndex)
                if (puzzle.isGiven(cell) || board[cell] != SudokuBoard.EMPTY_VALUE) {
                    require(masks[flatIndex] == 0) { "Notes must belong only to empty editable cells" }
                }
            }
        }
    }
}

private fun SudokuBoard.preservesGivens(puzzle: SudokuPuzzle): Boolean =
    (0 until CellIndex.CELL_COUNT).all { index ->
        val cell = CellIndex.fromFlatIndex(index)
        !puzzle.isGiven(cell) || this[cell] == puzzle.givens[cell]
    }

private fun BoardCreationResult.createdBoard(): SudokuBoard =
    (this as? BoardCreationResult.Created)?.board ?: error("Valid digit must produce a board")
