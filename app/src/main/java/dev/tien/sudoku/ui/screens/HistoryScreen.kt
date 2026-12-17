package dev.tien.sudoku.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.tien.sudoku.data.CompletedGame
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.game.GameModeId
import dev.tien.sudoku.game.displayName
import dev.tien.sudoku.ui.viewmodel.HistoryUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(state: HistoryUiState, onFilter: (String?) -> Unit, onModeFilter: (String?) -> Unit, onToggleSort: () -> Unit, onRetry: () -> Unit, onBack: () -> Unit) {
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 12.dp)) {
            TextButton(onClick = onBack) { Text("←  Home") }
            Text("Game history", style = MaterialTheme.typography.headlineLarge)
            Text("Completed and ended runs saved on this device", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.difficultyFilter == null, onClick = { onFilter(null) }, label = { Text("All") })
                SudokuDifficulty.entries.forEach { difficulty ->
                    FilterChip(
                        selected = state.difficultyFilter == difficulty.name,
                        onClick = { onFilter(if (state.difficultyFilter == difficulty.name) null else difficulty.name) },
                        label = { Text(difficulty.displayName()) },
                    )
                }
            }
            LazyRow(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = state.modeFilter == null, onClick = { onModeFilter(null) }, label = { Text("All modes") }) }
                items(GameModeId.entries, key = { it.name }) { mode ->
                    FilterChip(selected = state.modeFilter == mode.name, onClick = { onModeFilter(if (state.modeFilter == mode.name) null else mode.name) }, label = { Text(mode.displayName) })
                }
            }
            TextButton(onClick = onToggleSort, modifier = Modifier.height(40.dp)) { Text(if (state.newestFirst) "Newest first · change order" else "Oldest first · change order") }
            when {
                state.isLoading -> Text("Loading saved results…", modifier = Modifier.padding(top = 18.dp))
                state.error != null -> {
                    Text("History could not be loaded. ${state.error}", color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = onRetry, modifier = Modifier.padding(top = 10.dp)) { Text("Retry") }
                }
                state.games.isEmpty() -> Text(
                    if (state.difficultyFilter == null) "No game results yet. Finish or end a run and it will appear here."
                    else "No ${state.difficultyFilter.orEmpty().lowercase()} results yet.",
                    modifier = Modifier.padding(top = 18.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.games, key = CompletedGame::sessionId) { game -> HistoryCard(game) }
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(game: CompletedGame) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(game.difficulty.lowercase().replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(if (game.status == "COMPLETED") "Completed" else "Run ended", color = if (game.status == "COMPLETED") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
            }
            Text("${game.modeId.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase)} mode", style = MaterialTheme.typography.labelMedium)
            Text(formatDate(game.completedAtEpochMillis), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${formatDuration(game.elapsedMillis)} active · ${game.mistakes} mistakes · ${game.hints} hints")
            if (game.score != null) Text("${game.score} points", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
        }
    }
}

internal fun formatDuration(millis: Long): String {
    val totalSeconds = (millis.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}

private fun formatDate(epochMillis: Long): String = runCatching {
    DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm")
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(epochMillis))
}.getOrDefault("Date unavailable")
