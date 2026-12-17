package dev.tien.sudoku.data.room

import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.model.BoardCreationResult
import dev.tien.sudoku.engine.model.PuzzleCreationResult
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.model.SudokuPuzzle
import dev.tien.sudoku.game.GameSession
import dev.tien.sudoku.game.GameModeConfig
import dev.tien.sudoku.game.GameModeId
import dev.tien.sudoku.game.GameModeScoring
import dev.tien.sudoku.game.GameSessionSnapshot
import dev.tien.sudoku.game.GameSessionStatus
import dev.tien.sudoku.game.GameUndoSnapshot
import dev.tien.sudoku.game.SudokuInputMode
import java.security.MessageDigest

internal object GameEntityMapper {
    const val SNAPSHOT_SCHEMA_VERSION = 1
    private const val MASK_HEX_WIDTH = 3
    private const val STORED_STATUS_PAUSED = "PAUSED"
    private const val STORED_STATUS_COMPLETED = "COMPLETED"

    fun toActiveEntities(
        snapshot: GameSessionSnapshot,
        createdAtEpochMillis: Long,
        updatedAtEpochMillis: Long,
        revision: Long,
    ): Pair<ActiveGameEntity, List<ActiveGameUndoEntity>> {
        require(snapshot.sessionId.isNotBlank())
        require(snapshot.elapsedActiveMillis >= 0L)
        require(snapshot.mistakeCount >= 0 && snapshot.hintCount >= 0)
        require(snapshot.undoHistory.size <= GameSession.MAX_UNDO_DEPTH)
        require(createdAtEpochMillis >= 0L && updatedAtEpochMillis >= createdAtEpochMillis)
        require(revision >= 0L)
        require(snapshot.currentBoard.preservesGivens(snapshot.puzzle))
        requireValidNotes(snapshot.currentBoard, snapshot.puzzle, snapshot.noteMasks)

        val entity = ActiveGameEntity(
            sessionId = snapshot.sessionId,
            puzzleIdentity = puzzleIdentity(snapshot.puzzle),
            difficulty = snapshot.puzzle.difficulty.name,
            seed = snapshot.puzzle.seed,
            givens = snapshot.puzzle.givens.toCompactString(),
            solution = snapshot.puzzle.solution.board.toCompactString(),
            currentBoard = snapshot.currentBoard.toCompactString(),
            noteMasks = encodeMasks(snapshot.noteMasks),
            selectedCell = snapshot.selectedCell?.flatIndex,
            inputMode = snapshot.inputMode.name,
            elapsedActiveMillis = snapshot.elapsedActiveMillis,
            mistakeCount = snapshot.mistakeCount,
            hintCount = snapshot.hintCount,
            gameStatus = STORED_STATUS_PAUSED,
            createdAtEpochMillis = createdAtEpochMillis,
            updatedAtEpochMillis = updatedAtEpochMillis,
            snapshotSchemaVersion = SNAPSHOT_SCHEMA_VERSION,
            revision = revision,
            modeId = snapshot.modeConfig.mode.name,
            dailyUtcDate = snapshot.modeConfig.dailyUtcDate,
            timeLimitMillis = snapshot.modeConfig.timeLimitMillis,
            mistakeLimit = snapshot.modeConfig.mistakeLimit,
            redoHistory = encodeUndoSnapshots(snapshot.redoHistory),
        )
        val undo = snapshot.undoHistory.mapIndexed { index, item ->
            require(item.board.preservesGivens(snapshot.puzzle))
            requireValidNotes(item.board, snapshot.puzzle, item.noteMasks)
            ActiveGameUndoEntity(
                sessionId = snapshot.sessionId,
                stepIndex = index,
                board = item.board.toCompactString(),
                noteMasks = encodeMasks(item.noteMasks),
                selectedCell = item.selectedCell?.flatIndex,
                inputMode = item.inputMode.name,
            )
        }
        return entity to undo
    }

    fun restoreSession(
        entity: ActiveGameEntity,
        undoEntities: List<ActiveGameUndoEntity>,
    ): GameSession {
        require(entity.sessionId.isNotBlank()) { "Missing session identity" }
        require(entity.snapshotSchemaVersion == SNAPSHOT_SCHEMA_VERSION) { "Unsupported snapshot schema" }
        require(entity.gameStatus == STORED_STATUS_PAUSED) { "An active snapshot must be stored paused" }
        require(entity.elapsedActiveMillis >= 0L) { "Negative elapsed time" }
        require(entity.mistakeCount >= 0 && entity.hintCount >= 0) { "Negative assistance counters" }
        require(entity.revision >= 0L) { "Negative snapshot revision" }
        require(entity.createdAtEpochMillis >= 0L && entity.updatedAtEpochMillis >= entity.createdAtEpochMillis) {
            "Invalid snapshot timestamps"
        }

        val difficulty = SudokuDifficulty.entries.firstOrNull { it.name == entity.difficulty }
            ?: error("Unknown stored difficulty")
        val givens = decodeBoard(entity.givens)
        val solution = decodeBoard(entity.solution)
        val puzzle = when (
            val verification = SudokuPuzzle.verify(
                givens = givens,
                solutionBoard = solution,
                difficulty = difficulty,
                seed = entity.seed,
            )
        ) {
            is PuzzleCreationResult.Created -> verification.puzzle
            else -> error("Stored puzzle failed validation: $verification")
        }
        require(entity.puzzleIdentity == puzzleIdentity(puzzle)) { "Puzzle identity does not match stored board" }
        val board = decodeBoard(entity.currentBoard)
        require(board.preservesGivens(puzzle)) { "Stored board changes an original clue" }
        val inputMode = enumValueOf<SudokuInputMode>(entity.inputMode)
        val mode = enumValueOf<GameModeId>(entity.modeId)
        val modeConfig = GameModeConfig(
            mode = mode,
            difficulty = difficulty,
            dailyUtcDate = entity.dailyUtcDate,
            timeLimitMillis = entity.timeLimitMillis,
            mistakeLimit = entity.mistakeLimit,
        )
        val selected = entity.selectedCell?.let(CellIndex::fromFlatIndex)
        val masks = decodeMasks(entity.noteMasks)
        requireValidNotes(board, puzzle, masks)

        require(undoEntities.size <= GameSession.MAX_UNDO_DEPTH) { "Stored undo history exceeds limit" }
        require(undoEntities.map { it.stepIndex } == undoEntities.indices.toList()) {
            "Undo history positions are not contiguous"
        }
        require(undoEntities.all { it.sessionId == entity.sessionId }) { "Undo belongs to a different session" }
        val undo = undoEntities.map { stored ->
            val undoBoard = decodeBoard(stored.board)
            require(undoBoard.preservesGivens(puzzle)) { "Undo state changes an original clue" }
            val undoMasks = decodeMasks(stored.noteMasks)
            requireValidNotes(undoBoard, puzzle, undoMasks)
            GameUndoSnapshot(
                board = undoBoard,
                noteMasks = undoMasks,
                selectedCell = stored.selectedCell?.let(CellIndex::fromFlatIndex),
                inputMode = enumValueOf(stored.inputMode),
            )
        }

        return GameSession.restore(
            GameSessionSnapshot(
                sessionId = entity.sessionId,
                puzzle = puzzle,
                currentBoard = board,
                selectedCell = selected,
                inputMode = inputMode,
                noteMasks = masks,
                elapsedActiveMillis = entity.elapsedActiveMillis,
                mistakeCount = entity.mistakeCount,
                hintCount = entity.hintCount,
                undoHistory = undo,
                modeConfig = modeConfig,
            redoHistory = decodeUndoSnapshots(entity.redoHistory, puzzle),
            ),
        ).also { require(it.status == GameSessionStatus.PAUSED) }
    }

    fun toHistoryEntity(session: GameSession, completedAtEpochMillis: Long): GameHistoryEntity {
        require(session.status == GameSessionStatus.COMPLETED || session.status == GameSessionStatus.FAILED) { "Only terminal games can enter history" }
        require(completedAtEpochMillis >= 0L)
        return GameHistoryEntity(
            sessionId = session.id,
            puzzleIdentity = puzzleIdentity(session.puzzle),
            difficulty = session.requestedDifficulty.name,
            status = if (session.status == GameSessionStatus.COMPLETED) STORED_STATUS_COMPLETED else "FAILED_${session.failureReason?.name ?: "UNKNOWN"}",
            elapsedActiveMillis = session.elapsedBeforeCurrentRunMillis,
            mistakeCount = session.mistakeCount,
            hintCount = session.hintCount,
            completedAtEpochMillis = completedAtEpochMillis,
            modeId = session.modeConfig.mode.name,
            score = GameModeScoring.score(session),
            scoreCalculated = true,
        )
    }

    private fun encodeUndoSnapshots(snapshots: List<GameUndoSnapshot>): String {
        require(snapshots.size <= GameSession.MAX_UNDO_DEPTH)
        return snapshots.joinToString(";") { state ->
            "${state.board.toCompactString()}:${encodeMasks(state.noteMasks)}:${state.selectedCell?.flatIndex ?: "-"}:${state.inputMode.name}"
        }
    }

    private fun decodeUndoSnapshots(value: String, puzzle: SudokuPuzzle): List<GameUndoSnapshot> {
        if (value.isEmpty()) return emptyList()
        val encoded = value.split(';')
        require(encoded.size <= GameSession.MAX_UNDO_DEPTH) { "Stored redo history exceeds limit" }
        return encoded.map { item ->
            val parts = item.split(':')
            require(parts.size == 4) { "Stored redo item has an invalid format" }
            val board = decodeBoard(parts[0])
            require(board.preservesGivens(puzzle)) { "Redo state changes an original clue" }
            val masks = decodeMasks(parts[1])
            requireValidNotes(board, puzzle, masks)
            GameUndoSnapshot(
                board = board,
                noteMasks = masks,
                selectedCell = parts[2].takeUnless { it == "-" }?.toInt()?.let(CellIndex::fromFlatIndex),
                inputMode = enumValueOf(parts[3]),
            )
        }
    }

    private fun decodeBoard(value: String): SudokuBoard {
        require(value.length == CellIndex.CELL_COUNT) { "Stored board must contain 81 digits" }
        val digits = value.map { char -> char.digitToIntOrNull() ?: error("Board contains a non-digit") }
        return (SudokuBoard.fromValues(digits) as? BoardCreationResult.Created)?.board
            ?: error("Stored board has a digit outside 0..9")
    }

    private fun encodeMasks(masks: List<Int>): String {
        require(masks.size == CellIndex.CELL_COUNT)
        requireValidMaskValues(masks)
        return buildString(masks.size * MASK_HEX_WIDTH) {
            masks.forEach { mask -> append(mask.toString(16).padStart(MASK_HEX_WIDTH, '0')) }
        }
    }

    private fun decodeMasks(value: String): List<Int> {
        require(value.length == CellIndex.CELL_COUNT * MASK_HEX_WIDTH) { "Stored notes have an invalid length" }
        val masks = (0 until CellIndex.CELL_COUNT).map { index ->
            value.substring(index * MASK_HEX_WIDTH, (index + 1) * MASK_HEX_WIDTH).toInt(16)
        }
        requireValidMaskValues(masks)
        return masks
    }

    private fun requireValidMaskValues(masks: List<Int>) {
        val allDigitsMask = 0b11_1111_1110
        require(masks.all { it >= 0 && (it and allDigitsMask) == it }) { "Stored notes contain invalid digits" }
    }

    private fun requireValidNotes(board: SudokuBoard, puzzle: SudokuPuzzle, masks: List<Int>) {
        require(masks.size == CellIndex.CELL_COUNT)
        requireValidMaskValues(masks)
        for (index in 0 until CellIndex.CELL_COUNT) {
            val cell = CellIndex.fromFlatIndex(index)
            if (puzzle.isGiven(cell) || board[cell] != SudokuBoard.EMPTY_VALUE) {
                require(masks[index] == 0) { "Notes belong only to empty editable cells" }
            }
        }
    }

    private fun SudokuBoard.preservesGivens(puzzle: SudokuPuzzle): Boolean =
        (0 until CellIndex.CELL_COUNT).all { index ->
            val cell = CellIndex.fromFlatIndex(index)
            !puzzle.isGiven(cell) || this[cell] == puzzle.givens[cell]
        }

    private fun puzzleIdentity(puzzle: SudokuPuzzle): String {
        val identity = "${puzzle.difficulty.name}|${puzzle.seed ?: "none"}|" +
            puzzle.givens.toCompactString() + "|" + puzzle.solution.board.toCompactString()
        return MessageDigest.getInstance("SHA-256").digest(identity.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }
    }
}
