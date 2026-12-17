package dev.tien.sudoku.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tien.sudoku.ui.theme.LocalMotionEnabled
import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.validation.SudokuValidator
import dev.tien.sudoku.game.CurrentGameState
import dev.tien.sudoku.game.GameSession
import dev.tien.sudoku.game.GameSessionStatus
import dev.tien.sudoku.game.displayName
import dev.tien.sudoku.game.SudokuInputMode
import dev.tien.sudoku.data.settings.AppPreferences
import dev.tien.sudoku.ui.viewmodel.GameEvent
import dev.tien.sudoku.ui.viewmodel.GameUiState

@Composable
fun GameScreen(
    state: GameUiState,
    preferences: AppPreferences,
    onEvent: (GameEvent) -> Unit,
    onReturnHome: () -> Unit,
) {
    val active = state.session
    var showRestartConfirmation by remember { mutableStateOf(false) }
    val canHandleBack = state.status in setOf(
        dev.tien.sudoku.ui.viewmodel.GameUiStatus.PLAYING,
        dev.tien.sudoku.ui.viewmodel.GameUiStatus.PAUSED,
        dev.tien.sudoku.ui.viewmodel.GameUiStatus.GENERATING,
        dev.tien.sudoku.ui.viewmodel.GameUiStatus.GENERATION_FAILED,
    )
    BackHandler(enabled = canHandleBack) {
        onEvent(GameEvent.ReturnHome)
        onReturnHome()
    }

    Scaffold { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(contentPadding),
        ) {
            GameTopBar(
                title = when (state.status) {
                    dev.tien.sudoku.ui.viewmodel.GameUiStatus.GENERATING -> "New puzzle"
                    dev.tien.sudoku.ui.viewmodel.GameUiStatus.GENERATION_FAILED -> "Puzzle unavailable"
                    else -> "Your puzzle"
                },
                onBack = {
                    onEvent(GameEvent.ReturnHome)
                    onReturnHome()
                },
                onPause = { onEvent(GameEvent.Pause) },
                onRestart = { showRestartConfirmation = true },
                showGameActions = active != null && active.status == GameSessionStatus.PLAYING,
            )
            when (val game = state.game) {
                CurrentGameState.Idle -> EmptyGameState(onReturnHome)
                is CurrentGameState.Generating -> GeneratingGameState(game.difficulty) {
                    onEvent(GameEvent.CancelGeneration)
                    onReturnHome()
                }
                is CurrentGameState.GenerationFailed -> GenerationFailedState(
                    reason = game.reason,
                    onRetry = { onEvent(GameEvent.RetryGeneration) },
                    onHome = onReturnHome,
                )
                is CurrentGameState.Active -> ActiveGameContent(
                    session = game.session,
                    elapsedMillis = state.elapsedMillis,
                    message = state.message,
                    hintCells = state.hintCells,
                    persistenceMessage = state.persistenceMessage,
                    isPersistenceSaving = state.isPersistenceSaving,
                    onEvent = onEvent,
                    preferences = preferences,
                )
            }
        }
    }

    if (active?.status == GameSessionStatus.PAUSED) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Take a breather") },
            text = {
                Column {
                    Text("Your puzzle is paused and the timer has stopped.")
                    Text(formatElapsed(state.elapsedMillis), modifier = Modifier.padding(top = 8.dp), fontWeight = FontWeight.SemiBold)
                }
            },
            confirmButton = {
                Button(onClick = { onEvent(GameEvent.Resume) }, modifier = Modifier.testTag("resume-game")) {
                    Text("Resume puzzle")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        onEvent(GameEvent.ReturnHome)
                        onReturnHome()
                    },
                ) { Text("Save in memory and go home") }
            },
        )
    }

    if (showRestartConfirmation && active != null) {
        AlertDialog(
            onDismissRequest = { showRestartConfirmation = false },
            title = { Text("Restart this puzzle?") },
            text = { Text("Your entries, notes, move history, and counters will be cleared. The same puzzle will start again.") },
            confirmButton = {
                Button(onClick = {
                    showRestartConfirmation = false
                    onEvent(GameEvent.Restart)
                }) { Text("Restart") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRestartConfirmation = false }) { Text("Keep playing") }
            },
        )
    }
}

@Composable
private fun GameTopBar(
    title: String,
    onBack: () -> Unit,
    onPause: () -> Unit,
    onRestart: () -> Unit,
    showGameActions: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(62.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        OutlinedButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
            Text("←  Home")
        }
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (showGameActions) {
            Row {
                androidx.compose.material3.IconButton(onClick = onRestart, modifier = Modifier.semantics {
                    contentDescription = "Restart puzzle"
                }) { Text("↺", fontSize = 22.sp) }
                androidx.compose.material3.IconButton(onClick = onPause, modifier = Modifier.semantics {
                    contentDescription = "Pause puzzle"
                }) { Text("Ⅱ", fontSize = 18.sp) }
            }
        } else {
            Spacer(Modifier.width(84.dp))
        }
    }
}

@Composable
private fun ActiveGameContent(
    session: GameSession,
    elapsedMillis: Long,
    message: String?,
    hintCells: Set<CellIndex>,
    persistenceMessage: String?,
    isPersistenceSaving: Boolean,
    onEvent: (GameEvent) -> Unit,
    preferences: AppPreferences,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (session.modeConfig.mode == dev.tien.sudoku.game.GameModeId.TRAINING) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    session.trainingGuidance,
                    Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(session.requestedDifficulty.displayName(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(session.modeConfig.mode.displayName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("${81 - session.currentBoard.emptyCellCount} of 81 filled", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val remaining = session.modeConfig.timeLimitMillis?.let { (it - elapsedMillis).coerceAtLeast(0L) }
            val urgent = session.modeConfig.timeLimitMillis != null && remaining!! <= 30_000L
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (urgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Text("◷  ${formatElapsed(remaining ?: elapsedMillis)}", modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = if (urgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface)
            }
            Column(horizontalAlignment = Alignment.End) {
                val limit = session.modeConfig.mistakeLimit
                Text(if (limit == null) "${session.mistakeCount}" else "${"●".repeat(session.mistakeCount.coerceAtMost(limit))} ${session.mistakeCount}/$limit", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = if (session.mistakeCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                Text("mistakes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
            val animatedProgress by animateFloatAsState(
                targetValue = session.progressFraction,
                animationSpec = tween(if (LocalMotionEnabled.current) 220 else 0),
                label = "game-progress",
            )
            LinearProgressIndicator(progress = { animatedProgress }, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Correct entries ${"%.0f".format(session.progressFraction * 100)}%", style = MaterialTheme.typography.labelSmall)
                Text("Rows ${session.completedRows} · columns ${session.completedColumns} · boxes ${session.completedRegions}", style = MaterialTheme.typography.labelSmall)
            }
            Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                session.remainingDigitCounts.forEachIndexed { index, count ->
                    Text("${index + 1}:$count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val wide = maxWidth >= 760.dp
            val boardWidth = (if (wide) maxWidth * 0.58f else maxWidth).coerceAtMost(480.dp)
            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.Top,
                ) {
                    SudokuBoardView(session, boardWidth, preferences, hintCells, onSelect = { onEvent(GameEvent.SelectCell(it)) })
                    Column(Modifier.width(320.dp).padding(start = 24.dp)) {
                        GameControls(session, message, onEvent)
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    SudokuBoardView(session, boardWidth, preferences, hintCells, onSelect = { onEvent(GameEvent.SelectCell(it)) })
                    Spacer(Modifier.height(14.dp))
                    GameControls(session, message, onEvent)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "The level reflects the puzzle engine's search profile, not a human rating.",
            modifier = Modifier.padding(bottom = 12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        when {
            persistenceMessage != null -> {
                Text(
                    persistenceMessage,
                    modifier = Modifier.padding(bottom = 6.dp),
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
                if (session.status == GameSessionStatus.COMPLETED || session.status == GameSessionStatus.FAILED) {
                    OutlinedButton(onClick = { onEvent(GameEvent.RetryPersistence) }) {
                        Text("Retry saving result")
                    }
                } else {
                    OutlinedButton(onClick = { onEvent(GameEvent.RetryPersistence) }) {
                        Text("Retry saving progress")
                    }
                }
            }
            isPersistenceSaving -> Text(
                "Saving progress locally…",
                modifier = Modifier.padding(bottom = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SudokuBoardView(
    session: GameSession,
    width: Dp,
    preferences: AppPreferences,
    hintCells: Set<CellIndex>,
    onSelect: (CellIndex) -> Unit,
) {
    val board = session.currentBoard
    val selected = session.selectedCell
    val conflicts = remember(board, preferences.showErrorFeedback) {
        if (preferences.showErrorFeedback) SudokuValidator.findConflicts(board).flatMap { it.cells }.toSet() else emptySet()
    }
    val completedUnitCells = remember(board, session.puzzle.solution.board) {
        buildSet {
            fun addUnit(cells: List<CellIndex>) {
                if (cells.all { board[it] != SudokuBoard.EMPTY_VALUE && board[it] == session.puzzle.solution.board[it] }) addAll(cells)
            }
            for (index in 0 until CellIndex.GRID_SIZE) {
                addUnit((0 until CellIndex.GRID_SIZE).map { CellIndex(index, it) })
                addUnit((0 until CellIndex.GRID_SIZE).map { CellIndex(it, index) })
            }
            for (region in 0 until CellIndex.GRID_SIZE) {
                val rowStart = region / CellIndex.REGION_SIZE * CellIndex.REGION_SIZE
                val columnStart = region % CellIndex.REGION_SIZE * CellIndex.REGION_SIZE
                addUnit((rowStart until rowStart + CellIndex.REGION_SIZE).flatMap { row ->
                    (columnStart until columnStart + CellIndex.REGION_SIZE).map { column -> CellIndex(row, column) }
                })
            }
        }
    }
    val solutionMismatches = remember(board, session.puzzle, preferences.showErrorFeedback) {
        buildSet {
            if (!preferences.showErrorFeedback) return@buildSet
            for (index in 0 until CellIndex.CELL_COUNT) {
                val cell = CellIndex.fromFlatIndex(index)
                val value = board[cell]
                if (value != SudokuBoard.EMPTY_VALUE && value != session.puzzle.solution.board[cell] && !session.puzzle.isGiven(cell)) {
                    add(cell)
                }
            }
        }
    }
    Column(
        modifier = Modifier
            .width(width)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(5.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(5.dp))
            .testTag("sudoku-board"),
    ) {
        for (row in 0 until CellIndex.GRID_SIZE) {
            Row(Modifier.weight(1f)) {
                for (column in 0 until CellIndex.GRID_SIZE) {
                    val cell = CellIndex(row, column)
                    SudokuCell(
                        session = session,
                        preferences = preferences,
                        cell = cell,
                        conflicts = conflicts,
                        completedUnitCells = completedUnitCells,
                        solutionMismatches = solutionMismatches,
                        hintCells = hintCells,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = { onSelect(cell) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SudokuCell(
    session: GameSession,
    preferences: AppPreferences,
    cell: CellIndex,
    conflicts: Set<CellIndex>,
    completedUnitCells: Set<CellIndex>,
    solutionMismatches: Set<CellIndex>,
    hintCells: Set<CellIndex>,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val isSelected = session.selectedCell == cell
    val value = session.currentBoard[cell]
    val manualNotes = session.noteDigitsAt(cell)
    val related = preferences.highlightRelatedCells && session.selectedCell?.let { chosen ->
        chosen.row == cell.row || chosen.column == cell.column || chosen.regionIndex == cell.regionIndex
    } == true
    val sameDigit = preferences.highlightMatchingNumbers && !isSelected && value != SudokuBoard.EMPTY_VALUE &&
        session.selectedCell?.let { session.currentBoard[it] == value } == true
    val isConflict = cell in conflicts
    val isSolutionMismatch = cell in solutionMismatches
    val isInCompletedUnit = cell in completedUnitCells
    val isHintCell = cell in hintCells
    val regionLineColor = MaterialTheme.colorScheme.primary
    val gridLineColor = MaterialTheme.colorScheme.outlineVariant
    val hintOutlineColor = MaterialTheme.colorScheme.tertiary
    val backgroundColor = when {
        isConflict -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
        isSolutionMismatch -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.52f)
        isSelected -> MaterialTheme.colorScheme.tertiaryContainer
        isHintCell -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
        sameDigit -> MaterialTheme.colorScheme.primaryContainer
        related -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.48f)
        isInCompletedUnit -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        else -> MaterialTheme.colorScheme.surface
    }
    val motionEnabled = LocalMotionEnabled.current
    val animatedBackground by animateColorAsState(
        targetValue = backgroundColor,
        animationSpec = tween(if (motionEnabled) 130 else 0),
        label = "cell-highlight-${cell.row}-${cell.column}",
    )
    val description = buildString {
        append("Row ${cell.row + 1}, column ${cell.column + 1}, ")
        append(if (value == 0) "empty" else "value $value")
        append(if (session.puzzle.isGiven(cell)) ", given clue" else ", editable")
        if (isSelected) append(", selected")
        if (isHintCell) append(", involved in the current hint")
        if (isConflict) append(", rule conflict")
        if (isSolutionMismatch) append(", differs from the solution")
        val notes = session.noteDigitsAt(cell)
        if (notes.isNotEmpty()) append(", notes ${notes.sorted().joinToString()}")
    }

    Box(
        modifier = modifier
            .background(animatedBackground)
            .drawBehind {
                val thin = 0.55.dp.toPx()
                val strong = 1.55.dp.toPx()
                drawLine(
                    color = if (cell.column % 3 == 2) regionLineColor else gridLineColor,
                    start = Offset(size.width, 0f),
                    end = Offset(size.width, size.height),
                    strokeWidth = if (cell.column % 3 == 2) strong else thin,
                )
                drawLine(
                    color = if (cell.row % 3 == 2) regionLineColor else gridLineColor,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = if (cell.row % 3 == 2) strong else thin,
                )
                if (isSelected) drawRect(regionLineColor, style = Stroke(width = 2.dp.toPx()))
                if (isHintCell) drawRect(hintOutlineColor, style = Stroke(width = 2.dp.toPx()))
            }
            .testTag("sudoku-cell-${cell.row}-${cell.column}")
            .semantics(mergeDescendants = true) {
                contentDescription = description
                selected = isSelected
            }
            .clickable(
                enabled = session.status == GameSessionStatus.PLAYING,
                role = Role.Button,
                onClickLabel = "Select row ${cell.row + 1}, column ${cell.column + 1}",
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = CellPresentation(value, manualNotes),
            transitionSpec = {
                if (motionEnabled) fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                else EnterTransition.None togetherWith ExitTransition.None
            },
            label = "cell-value-${cell.row}-${cell.column}",
        ) { presentation ->
          if (presentation.value != SudokuBoard.EMPTY_VALUE) {
            Text(
                text = when {
                    isConflict -> "${presentation.value}!"
                    isSolutionMismatch -> "${presentation.value}?"
                    else -> presentation.value.toString()
                },
                color = when {
                    isConflict || isSolutionMismatch -> MaterialTheme.colorScheme.error
                    session.puzzle.isGiven(cell) -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.primary
                },
                fontWeight = if (session.puzzle.isGiven(cell)) FontWeight.Bold else FontWeight.Medium,
                fontSize = 21.sp,
                maxLines = 1,
            )
          } else {
            val visibleNotes = if (presentation.notes.isNotEmpty()) presentation.notes
            else session.noteDigitsAt(cell, preferences.showAutomaticCandidates)
            CandidateNotes(visibleNotes)
          }
        }
    }
}

private data class CellPresentation(val value: Int, val notes: Set<Int>)

@Composable
private fun CandidateNotes(notes: Set<Int>) {
    if (notes.isEmpty()) return
    Column(Modifier.fillMaxSize().padding(1.dp), verticalArrangement = Arrangement.Center) {
        for (noteRow in 0..2) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                for (noteColumn in 0..2) {
                    val digit = noteRow * 3 + noteColumn + 1
                    Text(
                        text = if (digit in notes) digit.toString() else "",
                        modifier = Modifier.weight(1f),
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun GameControls(session: GameSession, message: String?, onEvent: (GameEvent) -> Unit) {
    val selectedCell = session.selectedCell
    val selectedGiven = selectedCell?.let(session.puzzle::isGiven) == true
    val selectedHasValue = selectedCell?.let { session.currentBoard[it] != SudokuBoard.EMPTY_VALUE } == true
    // Automatic candidates are display-only; they must not enable Erase as if they were stored notes.
    val selectedHasNotes = selectedCell?.let { session.noteDigitsAt(it).isNotEmpty() } == true
    val numberEnabled = session.status == GameSessionStatus.PLAYING && selectedCell != null && !selectedGiven &&
        (session.inputMode == SudokuInputMode.VALUE || !selectedHasValue)
    val eraseEnabled = session.status == GameSessionStatus.PLAYING && selectedCell != null && !selectedGiven &&
        if (session.inputMode == SudokuInputMode.NOTES) selectedHasNotes else selectedHasValue || selectedHasNotes
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            selectedCell == null -> Text("Choose a square", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            selectedGiven -> Text("Clue cell · locked", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            session.inputMode == SudokuInputMode.NOTES && selectedHasValue -> Text("Switch to Value mode to erase this entry", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            session.inputMode == SudokuInputMode.NOTES -> Text("Notes mode · tap digits to toggle", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            else -> Text("Enter a digit", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ActionButton("↶", "Undo", enabled = session.canUndo, modifier = Modifier.weight(1f)) { onEvent(GameEvent.Undo) }
            ActionButton("↷", "Redo", enabled = session.canRedo, modifier = Modifier.weight(1f)) { onEvent(GameEvent.Redo) }
            ActionButton("⌫", "Erase", enabled = eraseEnabled, modifier = Modifier.weight(1f)) { onEvent(GameEvent.Erase) }
            ActionButton(
                if (session.inputMode == SudokuInputMode.NOTES) "✎" else "· · ·",
                if (session.inputMode == SudokuInputMode.NOTES) "Notes on" else "Notes",
                selected = session.inputMode == SudokuInputMode.NOTES,
                enabled = session.status == GameSessionStatus.PLAYING,
                modifier = Modifier.weight(1f),
            ) { onEvent(GameEvent.ToggleNotes) }
            ActionButton("✦", "Hint", enabled = session.status == GameSessionStatus.PLAYING, modifier = Modifier.weight(1f)) { onEvent(GameEvent.RequestHint) }
        }
        if (message != null) {
            Text(
                message,
                modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
        Column(Modifier.fillMaxWidth().padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (row in 0..2) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (column in 0..2) {
                        val digit = row * 3 + column + 1
                        FilledTonalButton(
                            onClick = { onEvent(GameEvent.EnterNumber(digit)) },
                            enabled = numberEnabled,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("number-$digit")
                                .semantics {
                                    contentDescription = if (session.inputMode == SudokuInputMode.NOTES) {
                                        "Toggle note $digit"
                                    } else "Enter digit $digit"
                                },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text(digit.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        Text(
            "${session.hintCount} hints used · mistake count increases once per changed wrong entry",
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ActionButton(
    glyph: String,
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(58.dp).semantics { contentDescription = label },
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(glyph, style = MaterialTheme.typography.titleMedium, lineHeight = 18.sp)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun GeneratingGameState(difficulty: SudokuDifficulty, onCancel: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator()
        Text("Preparing ${difficulty.displayName()}", modifier = Modifier.padding(top = 18.dp), style = MaterialTheme.typography.headlineSmall)
        Text("Checking that this offline puzzle has one solution.", modifier = Modifier.padding(top = 8.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = onCancel, modifier = Modifier.padding(top = 18.dp)) { Text("Cancel") }
    }
}

@Composable
private fun GenerationFailedState(reason: String, onRetry: () -> Unit, onHome: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Let's try again", style = MaterialTheme.typography.headlineMedium)
        Text(reason, modifier = Modifier.padding(top = 10.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
        Button(onClick = onRetry, modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) { Text("Retry") }
        OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Return home") }
    }
}

@Composable
private fun EmptyGameState(onHome: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("No puzzle is open", style = MaterialTheme.typography.headlineSmall)
        Button(onClick = onHome, modifier = Modifier.padding(top = 14.dp)) { Text("Return home") }
    }
}
