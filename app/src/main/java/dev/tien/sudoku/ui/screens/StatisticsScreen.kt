package dev.tien.sudoku.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.tien.sudoku.data.GameHistoryStatistics
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.game.GameModeId
import dev.tien.sudoku.game.displayName
import dev.tien.sudoku.ui.viewmodel.StatisticsUiState

@Composable
fun StatisticsScreen(state: StatisticsUiState, onRetry: () -> Unit, onBack: () -> Unit) {
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(onClick = onBack) { Text("←  Home") }
            Text("Your statistics", style = MaterialTheme.typography.headlineLarge)
            Text("Local records from this device. Win rate uses only attempts tracked since the progression update.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            when {
                state.isLoading -> Text("Loading saved statistics…")
                state.error != null -> {
                    Text("Statistics could not be loaded. ${state.error}", color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = onRetry) { Text("Retry") }
                }
                state.statistics != null -> StatisticsContent(state.statistics)
            }
        }
    }
}

@Composable
private fun StatisticsContent(stats: GameHistoryStatistics) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SummaryCard("All-time wins", stats.completedGames.toString(), Modifier.weight(1f))
        SummaryCard("Tracked attempts", stats.totalAttempts.toString(), Modifier.weight(1f))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SummaryCard("Win rate", stats.winRate?.let { "${(it * 100).formatOneDecimal()}%" } ?: "—", Modifier.weight(1f))
        SummaryCard("Tracked victories", stats.trackedVictories.toString(), Modifier.weight(1f))
    }
    if (stats.completedGames == 0) {
        Text("No completed games yet. Finish a puzzle to create your first record.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        SummaryCard("Total active playing time", formatDuration(stats.totalActiveMillis))
        SummaryCard("Average time · best time", "${stats.averageElapsedMillis?.let(::formatDuration) ?: "—"} · ${stats.bestElapsedMillis?.let(::formatDuration) ?: "—"}")
    }
    SummaryCard("Tracked mistakes · hints", "${stats.trackedTotalMistakes} · ${stats.trackedTotalHints}")
    SummaryCard("Tracked average mistakes · hints", "${stats.trackedAverageMistakes?.formatOneDecimal() ?: "—"} · ${stats.trackedAverageHints?.formatOneDecimal() ?: "—"}")
    if (stats.totalAttempts == 0) Text("No attempts are available for win-rate calculation yet; older history is excluded because it did not track unsuccessful attempts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text("Attempts by mode", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        BreakdownRow("Failed", stats.failedAttempts)
        BreakdownRow("Abandoned", stats.abandonedAttempts)
    }
    GameModeId.entries.forEach { mode ->
        BreakdownRow(mode.displayName, stats.attemptsByMode[mode.name] ?: 0)
    }
    Text("Attempts by difficulty", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
    SudokuDifficulty.entries.forEach { difficulty ->
        BreakdownRow(difficulty.displayName(), stats.attemptsByDifficulty[difficulty.name] ?: 0)
    }
    Text("Completed games by difficulty", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
    SudokuDifficulty.entries.forEach { difficulty ->
        val item = stats.byDifficulty[difficulty.name]
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(difficulty.displayName(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${item?.gameCount ?: 0} wins", color = MaterialTheme.colorScheme.primary)
                }
                Text("Best ${item?.bestElapsedMillis?.let(::formatDuration) ?: "—"} · Average ${item?.averageElapsedMillis?.let(::formatDuration) ?: "—"}")
            }
        }
    }
    Text("Completed games by mode", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
    GameModeId.entries.forEach { mode ->
        val item = stats.byMode[mode.name]
        Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
            BreakdownRow(mode.displayName, item?.completedGames ?: 0)
            Text("Best ${item?.bestElapsedMillis?.let(::formatDuration) ?: "—"} · Average ${item?.averageElapsedMillis?.let(::formatDuration) ?: "—"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Text("Activity · last 35 UTC days", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
    ActivityBars(stats.attemptsByUtcDate)
}

@Composable
private fun SummaryCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BreakdownRow(label: String, count: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(count.toString(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ActivityBars(activity: Map<String, Int>) {
    val color = MaterialTheme.colorScheme.primary
    val max = activity.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Daily attempts", style = MaterialTheme.typography.titleMedium)
            Canvas(Modifier.fillMaxWidth().height(100.dp)) {
                val count = 35
                val slot = size.width / count
                val gap = slot * .28f
                val bottom = size.height
                val start = java.time.LocalDate.now(java.time.ZoneOffset.UTC).minusDays(34)
                repeat(count) { index ->
                    val day = start.plusDays(index.toLong()).toString()
                    val value = activity[day] ?: 0
                    val barHeight = (value.toFloat() / max) * size.height
                    if (value > 0) drawLine(color, Offset(index * slot + slot / 2f, bottom), Offset(index * slot + slot / 2f, bottom - barHeight), slot - gap)
                }
            }
            Text("UTC · ${activity.values.sum()} tracked attempts in the displayed period", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun Double.formatOneDecimal(): String = "%.1f".format(this)
