package dev.tien.sudoku.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.game.GameModeConfig
import dev.tien.sudoku.game.GameModeId
import dev.tien.sudoku.game.currentUtcChallengeDate
import dev.tien.sudoku.game.displayName
import dev.tien.sudoku.ui.viewmodel.GameUiState
import java.time.ZoneOffset
import java.time.ZonedDateTime

@Composable
fun ModeSelectionScreen(
    state: GameUiState,
    onStart: (GameModeConfig) -> Unit,
    onConfirmReplace: () -> Unit,
    onCancelReplace: () -> Unit,
    onBack: () -> Unit,
) {
    var mode by remember { mutableStateOf(GameModeId.CLASSIC) }
    var difficulty by remember { mutableStateOf(SudokuDifficulty.EASY) }
    var timeLimitMinutes by remember { mutableStateOf(5) }
    var mistakeLimit by remember { mutableStateOf(3) }
    val utcDate = currentUtcChallengeDate()
    val nextReset = ZonedDateTime.now(ZoneOffset.UTC).toLocalDate().plusDays(1)
    val descriptions = mapOf(
        GameModeId.CLASSIC to "A relaxed standard puzzle. No time or mistake limit.",
        GameModeId.DAILY_CHALLENGE to "One repeatable puzzle for this UTC date and difficulty. Resets at 00:00 UTC.",
        GameModeId.TIME_ATTACK to "Choose a 3, 5 or 10 minute active-time limit. Pausing stops the countdown.",
        GameModeId.ZEN to "Practice without solution-mismatch strikes. Rules and given clues still apply.",
        GameModeId.SURVIVAL to "Choose a limit of 3, 5 or 10 solution-mismatch mistakes.",
        GameModeId.TRAINING to "A guided practice run with a short instruction before play.",
    )
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(onClick = onBack) { Text("←  Home") }
            Text("Choose a game", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Modes share the same verified Sudoku engine; their rules are applied by the game session.", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SudokuDifficulty.entries.forEach { option ->
                    if (difficulty == option) Button(onClick = { difficulty = option }) { Text(option.name.lowercase().replaceFirstChar(Char::uppercase)) }
                    else OutlinedButton(onClick = { difficulty = option }) { Text(option.name.lowercase().replaceFirstChar(Char::uppercase)) }
                }
            }
            GameModeId.entries.forEach { option ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.RadioButton) { mode = option },
                    border = if (mode == option) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                    colors = androidx.compose.material3.CardDefaults.cardColors(
                        containerColor = if (mode == option) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    ),
                ) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        androidx.compose.material3.Surface(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                            color = if (mode == option) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (mode == option) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        ) {
                            Text(option.glyph, Modifier.padding(horizontal = 14.dp, vertical = 11.dp), style = MaterialTheme.typography.titleLarge)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(option.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(descriptions.getValue(option), style = MaterialTheme.typography.bodySmall)
                            if (option == GameModeId.DAILY_CHALLENGE) {
                                Text("UTC date: $utcDate · next reset: $nextReset 00:00 UTC", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            if (mode == GameModeId.TIME_ATTACK) {
                Text("Active-time limit", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3, 5, 10).forEach { minutes ->
                        if (minutes == timeLimitMinutes) Button(onClick = { timeLimitMinutes = minutes }) { Text("$minutes min") }
                        else OutlinedButton(onClick = { timeLimitMinutes = minutes }) { Text("$minutes min") }
                    }
                }
            }
            if (mode == GameModeId.SURVIVAL) {
                Text("Mistake limit", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3, 5, 10).forEach { mistakes ->
                        if (mistakes == mistakeLimit) Button(onClick = { mistakeLimit = mistakes }) { Text("$mistakes") }
                        else OutlinedButton(onClick = { mistakeLimit = mistakes }) { Text("$mistakes") }
                    }
                }
            }
            Button(onClick = {
                val config = when (mode) {
                    GameModeId.CLASSIC, GameModeId.ZEN, GameModeId.TRAINING -> GameModeConfig(mode, difficulty)
                    GameModeId.DAILY_CHALLENGE -> GameModeConfig.daily(difficulty, utcDate)
                    GameModeId.TIME_ATTACK -> GameModeConfig.timeAttack(difficulty, timeLimitMinutes * 60_000L)
                    GameModeId.SURVIVAL -> GameModeConfig.survival(difficulty, mistakeLimit)
                }
                onStart(config)
            }, modifier = Modifier.fillMaxWidth()) { Text("Start ${mode.displayName}") }
            Text("Difficulty is based on the engine's solving profile, not a human-calibrated rating.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    state.pendingReplacementDifficulty?.let { requested ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = onCancelReplace,
            title = { Text("Replace this puzzle?") },
            text = { Text("Starting a ${mode.displayName} ${requested.name.lowercase()} game will discard the unfinished run.") },
            confirmButton = { Button(onClick = onConfirmReplace) { Text("Replace and start") } },
            dismissButton = { OutlinedButton(onClick = onCancelReplace) { Text("Keep my puzzle") } },
        )
    }
}

private val GameModeId.glyph: String
    get() = when (this) {
        GameModeId.CLASSIC -> "▦"
        GameModeId.DAILY_CHALLENGE -> "☼"
        GameModeId.TIME_ATTACK -> "◷"
        GameModeId.ZEN -> "≈"
        GameModeId.SURVIVAL -> "▲"
        GameModeId.TRAINING -> "✦"
    }
