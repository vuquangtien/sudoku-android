package dev.tien.sudoku.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.tien.sudoku.data.progression.TutorialWriteResult
import dev.tien.sudoku.engine.CellIndex
import dev.tien.sudoku.engine.model.SudokuBoard
import dev.tien.sudoku.game.TrainingTutorial
import dev.tien.sudoku.game.TutorialLesson
import kotlinx.coroutines.launch

@Composable
fun TrainingTutorialScreen(
    savedCheckpoints: Int,
    isCompleted: Boolean,
    onSave: suspend (checkpoints: Int, completed: Boolean) -> TutorialWriteResult,
    onBack: () -> Unit,
) {
    val lessonsResult = remember { runCatching { TrainingTutorial.lessons() } }
    val lessons = lessonsResult.getOrNull().orEmpty()
    var step by rememberSaveable { mutableStateOf(savedCheckpoints.coerceIn(0, TrainingTutorial.CHECKPOINT_COUNT)) }
    var selectedCells by remember { mutableStateOf(emptySet<CellIndex>()) }
    var selectedDigit by remember { mutableStateOf<Int?>(null) }
    var showExplanation by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(savedCheckpoints) { step = maxOf(step, savedCheckpoints.coerceIn(0, TrainingTutorial.CHECKPOINT_COUNT)) }

    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("←  Progress") }
                Spacer(Modifier.weight(1f))
                Text("GUIDED PRACTICE", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Text("Learn Sudoku step by step", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            when {
                lessonsResult.isFailure -> Text("A tutorial example failed engine validation, so the lesson is unavailable.", color = MaterialTheme.colorScheme.error)
                step >= lessons.size -> {
                    Text("Tutorial complete", style = MaterialTheme.typography.titleLarge)
                    Text("You practiced rules, pencil candidates, Naked Singles, Hidden Singles and Naked Pairs. Your checkpoint is saved on this device.", textAlign = TextAlign.Center)
                    if (isCompleted) Text("Completion record saved.", color = MaterialTheme.colorScheme.primary)
                    Button(onClick = onBack) { Text("Back to Progress") }
                }
                else -> {
                    val lesson = lessons[step]
                    LessonContent(
                        lesson = lesson,
                        index = step,
                        selectedCells = selectedCells,
                        selectedDigit = selectedDigit,
                        showExplanation = showExplanation,
                        onCell = { cell -> selectedCells = if (cell in selectedCells) selectedCells - cell else selectedCells + cell },
                        onDigit = { selectedDigit = it },
                        onShowExplanation = { showExplanation = true },
                    )
                    val valid = TrainingTutorial.isObjectiveComplete(lesson, selectedCells, selectedDigit)
                    Button(
                        onClick = {
                            if (!valid || isSaving) return@Button
                            isSaving = true
                            saveError = null
                            scope.launch {
                                val nextStep = step + 1
                                val completed = nextStep == lessons.size
                                when (val result = onSave(nextStep, completed)) {
                                    TutorialWriteResult.Saved -> {
                                        step = nextStep
                                        selectedCells = emptySet()
                                        selectedDigit = null
                                        showExplanation = false
                                    }
                                    is TutorialWriteResult.Failed -> saveError = result.reason
                                }
                                isSaving = false
                            }
                        },
                        enabled = valid && !isSaving,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) { Text(if (isSaving) "Saving checkpoint…" else if (step == lessons.lastIndex) "Finish tutorial" else "Check and continue") }
                    Text("Checkpoint ${step + 1} of ${lessons.size}${if (isCompleted) " · previously completed" else ""}", style = MaterialTheme.typography.labelMedium)
                }
            }
            saveError?.let { Text("Progress could not be saved: $it", color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun LessonContent(
    lesson: TutorialLesson,
    index: Int,
    selectedCells: Set<CellIndex>,
    selectedDigit: Int?,
    showExplanation: Boolean,
    onCell: (CellIndex) -> Unit,
    onDigit: (Int) -> Unit,
    onShowExplanation: () -> Unit,
) {
    Text("${index + 1}. ${lesson.title}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    Text(lesson.instruction, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val boardWidth = maxWidth.coerceAtMost(350.dp)
        TutorialBoard(lesson, boardWidth, selectedCells, onCell)
    }
    if (lesson.selectableDigits.isNotEmpty()) {
        Text("Candidates: ${lesson.selectableDigits.sorted().joinToString()}", style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
            lesson.selectableDigits.sorted().forEach { digit ->
                if (selectedDigit == digit) Button(onClick = { onDigit(digit) }, contentPadding = PaddingValues(horizontal = 13.dp, vertical = 6.dp)) { Text(digit.toString()) }
                else OutlinedButton(onClick = { onDigit(digit) }, contentPadding = PaddingValues(horizontal = 13.dp, vertical = 6.dp)) { Text(digit.toString()) }
            }
        }
    } else {
        Text("Select the highlighted example square to continue.", style = MaterialTheme.typography.bodySmall)
    }
    if (showExplanation) {
        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(14.dp)) {
            Text(lesson.explanation, Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.bodySmall)
        }
    } else {
        TextButton(onClick = onShowExplanation) { Text("Show the rule explanation") }
    }
}

@Composable
private fun TutorialBoard(lesson: TutorialLesson, width: androidx.compose.ui.unit.Dp, selected: Set<CellIndex>, onCell: (CellIndex) -> Unit) {
    Column(
        Modifier.width(width).aspectRatio(1f).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(5.dp))
            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(5.dp)),
    ) {
        for (row in 0 until 9) Row(Modifier.weight(1f)) {
            for (column in 0 until 9) {
                val cell = CellIndex(row, column)
                val digit = lesson.board[cell]
                val chosen = cell in selected
                val focused = cell in lesson.focusCells
                val related = selected.any { it.row == row || it.column == column || it.regionIndex == cell.regionIndex }
                val primary = MaterialTheme.colorScheme.primary
                val outline = MaterialTheme.colorScheme.outlineVariant
                Box(
                    Modifier.weight(1f).fillMaxSize()
                        .background(when { chosen -> MaterialTheme.colorScheme.tertiaryContainer; focused -> MaterialTheme.colorScheme.primaryContainer; related -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = .40f); else -> MaterialTheme.colorScheme.surface })
                        .drawBehind {
                            val thin = .5.dp.toPx(); val thick = 1.4.dp.toPx()
                            drawLine(if (column % 3 == 2) primary else outline, Offset(size.width, 0f), Offset(size.width, size.height), if (column % 3 == 2) thick else thin)
                            drawLine(if (row % 3 == 2) primary else outline, Offset(0f, size.height), Offset(size.width, size.height), if (row % 3 == 2) thick else thin)
                        }
                        .clickable { onCell(cell) }
                        .semantics { contentDescription = "Row ${row + 1}, column ${column + 1}, ${if (digit == SudokuBoard.EMPTY_VALUE) "empty" else "value $digit"}${if (focused) ", lesson example" else ""}" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (digit != SudokuBoard.EMPTY_VALUE) Text(digit.toString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
