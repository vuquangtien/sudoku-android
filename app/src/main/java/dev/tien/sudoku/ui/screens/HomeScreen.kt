package dev.tien.sudoku.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.game.CurrentGameState
import dev.tien.sudoku.ui.viewmodel.GameUiState

@Composable
fun HomeScreen(
    state: GameUiState,
    onNewGame: () -> Unit,
    onContinue: () -> Unit,
    onStatistics: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onHelp: () -> Unit,
    onProgression: () -> Unit,
    onAbandon: () -> Unit,
    onRetryPersistence: () -> Unit,
    onRetryRestore: () -> Unit,
    onDiscardInvalidSave: () -> Unit,
) {
    var showAbandonConfirmation by remember { mutableStateOf(false) }
    Scaffold { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(54.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("9×9", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Column(Modifier.padding(start = 14.dp)) {
                    Text("SUDOKU", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("A little focus,\none square at a time.", style = MaterialTheme.typography.headlineMedium)
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "A quiet offline puzzle, made for your next small break.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(28.dp))

            when {
                state.isRestoring -> Text(
                    "Checking for a saved puzzle…",
                    modifier = Modifier.padding(bottom = 14.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.invalidSnapshotId != null -> {
                    Text(
                        "The saved puzzle could not be validated. Discard it before starting a replacement. ${state.restoreFailure.orEmpty()}",
                        color = MaterialTheme.colorScheme.error,
                    )
                    OutlinedButton(
                        onClick = onDiscardInvalidSave,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    ) { Text("Discard damaged save") }
                }
                state.restoreFailure != null -> {
                    Text(
                        "Saved data could not be read. Your existing data has not been replaced. ${state.restoreFailure}",
                        color = MaterialTheme.colorScheme.error,
                    )
                    OutlinedButton(
                        onClick = onRetryRestore,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    ) { Text("Retry loading saved game") }
                }
            }

            if (state.canContinue) {
                val session = state.session
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text("YOUR PUZZLE", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(
                            "${session?.requestedDifficulty?.displayName() ?: "Sudoku"} · " +
                                "${session?.currentBoard?.let { 81 - it.emptyCellCount } ?: 0}/81 filled · ${formatDuration(state.elapsedMillis)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 5.dp),
                        )
                        Button(
                            onClick = onContinue,
                            enabled = !state.isRestoring,
                            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                        ) {
                            Text(if (state.session?.status == dev.tien.sudoku.game.GameSessionStatus.PAUSED) "Continue puzzle" else "Return to puzzle")
                        }
                        OutlinedButton(
                            onClick = { showAbandonConfirmation = true },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        ) { Text("Discard this puzzle") }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            val canStart = !state.isRestoring && state.restoreFailure == null && state.invalidSnapshotId == null
            Button(onClick = onNewGame, enabled = canStart, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Text(if (state.canContinue) "Start another game" else "Start a new game")
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onStatistics, modifier = Modifier.weight(1f).height(50.dp)) {
                    Text("Statistics")
                }
                OutlinedButton(onClick = onHistory, modifier = Modifier.weight(1f).height(50.dp)) {
                    Text("History")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                OutlinedButton(onClick = onSettings, modifier = Modifier.weight(1f).height(50.dp)) {
                    Text("Settings")
                }
                OutlinedButton(onClick = onHelp, modifier = Modifier.weight(1f).height(50.dp)) {
                    Text("How to play")
                }
            }
            OutlinedButton(onClick = onProgression, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(50.dp)) {
                Text("Profile · achievements · daily calendar")
            }
            val unavailable = state.game is CurrentGameState.GenerationFailed
            if (unavailable) {
                Text(
                    "Puzzle generation needs another try. Start a new game to retry.",
                    modifier = Modifier.padding(top = 16.dp),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (state.isPersistenceSaving) {
                Text("Saving progress locally…", modifier = Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodySmall)
            }
            if (state.restoreFailure == null && state.invalidSnapshotId == null) state.persistenceMessage?.let { message ->
                Text(message, modifier = Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = onRetryPersistence) { Text("Retry local save") }
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Text("OFFLINE", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall)
                }
                Text(
                    "  Levels use an engine profile; no online account needed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showAbandonConfirmation) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAbandonConfirmation = false },
            title = { Text("Discard this puzzle?") },
            text = { Text("Its saved board and undo history will be removed. It will not be recorded as a completed game.") },
            confirmButton = {
                Button(onClick = {
                    showAbandonConfirmation = false
                    onAbandon()
                }) { Text("Discard puzzle") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAbandonConfirmation = false }) { Text("Keep puzzle") }
            },
        )
    }
}

fun SudokuDifficulty.displayName(): String = name.lowercase().replaceFirstChar { it.uppercase() }
