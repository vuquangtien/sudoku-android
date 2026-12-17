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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.tien.sudoku.data.progression.AchievementView
import dev.tien.sudoku.data.progression.ProgressionData
import dev.tien.sudoku.ui.viewmodel.ProgressionUiState
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun ProgressionScreen(
    state: ProgressionUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onStatistics: () -> Unit,
    onHistory: () -> Unit,
    onTutorial: () -> Unit,
) {
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("←  Home") }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onStatistics) { Text("Statistics") }
                TextButton(onClick = onHistory) { Text("History") }
            }
            when {
                state.isLoading -> Text("Loading local progress…", Modifier.padding(20.dp))
                state.error != null -> Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Player progress could not be loaded. ${state.error}", color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = onRetry) { Text("Retry") }
                }
                state.data != null -> ProgressionContent(state.data, onTutorial)
            }
        }
    }
}

@Composable
private fun ProgressionContent(data: ProgressionData, onTutorial: () -> Unit) {
    val level = data.level
    val progress = (level.xpIntoLevel.toFloat() / level.xpForNextLevel.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val today = remember { LocalDate.now(ZoneOffset.UTC) }
    var selectedDate by rememberSaveable { mutableStateOf(today.toString()) }
    val dailyDates = remember(data.dailyCompletions) { data.dailyCompletions.map { it.utcDate }.toSet() }
    val firstDay = today.minusDays((today.dayOfWeek.value - 1 + 28).toLong())
    val days = remember(today, dailyDates) { (0..34).map { firstDay.plusDays(it.toLong()) } }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Your profile", style = MaterialTheme.typography.headlineLarge)
            Text("Local progress on this device", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SUDOKU SOLVER", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Level ${level.level}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("${data.totalXp} total XP · ${level.xpIntoLevel}/${level.xpForNextLevel} XP to next level")
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    Text("${data.victories} tracked victories · ${data.attempts.size} tracked attempts", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Current streak", "${data.currentDailyStreak} days", Modifier.weight(1f))
                MetricCard("Longest streak", "${data.longestDailyStreak} days", Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Daily Challenge calendar", style = MaterialTheme.typography.titleLarge)
                    Text("UTC dates · a day is counted after a Daily Challenge is completed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { Text(it, style = MaterialTheme.typography.labelSmall) }
                    }
                    days.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            week.forEach { date ->
                                val completed = date.toString() in dailyDates
                                Surface(
                                    modifier = Modifier.size(34.dp).clickable { selectedDate = date.toString() }.semantics {
                                        contentDescription = "$date${if (completed) ", Daily Challenge completed" else ", no completion recorded"}"
                                    },
                                    shape = CircleShape,
                                    color = when { selectedDate == date.toString() -> MaterialTheme.colorScheme.tertiary; completed -> MaterialTheme.colorScheme.primary; else -> MaterialTheme.colorScheme.surfaceVariant },
                                    contentColor = when { selectedDate == date.toString() -> MaterialTheme.colorScheme.onTertiary; completed -> MaterialTheme.colorScheme.onPrimary; else -> MaterialTheme.colorScheme.onSurfaceVariant },
                                ) {
                                    Box(contentAlignment = Alignment.Center) { Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }
                    val selectedRecords = data.dailyCompletions.filter { it.utcDate == selectedDate }
                    Text(
                        if (selectedRecords.isEmpty()) "$selectedDate UTC · no Daily Challenge completion recorded"
                        else "$selectedDate UTC · ${selectedRecords.joinToString { "${it.difficulty.lowercase().replaceFirstChar(Char::uppercase)} ${formatDuration(it.elapsedActiveMillis)}" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("Today resets at 00:00 UTC. Replaying a completed date/difficulty is recorded as an attempt, but gives no repeat Daily bonus.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Daily Challenge personal bests", style = MaterialTheme.typography.titleMedium)
                    dev.tien.sudoku.engine.model.SudokuDifficulty.entries.forEach { difficulty ->
                        val best = data.dailyPersonalBestByDifficulty[difficulty.name]
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(difficulty.displayName())
                            Text(best?.let(::formatDuration) ?: "No record", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Achievements", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text("${data.achievements.count { it.unlocked }}/${data.achievements.size} earned", style = MaterialTheme.typography.labelMedium)
            }
        }
        items(data.achievements, key = { it.definition.id }) { achievement -> AchievementCard(achievement) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Guided Sudoku lessons", style = MaterialTheme.typography.titleMedium)
                    val saved = data.tutorials.firstOrNull { it.tutorialId == "guided-basics-v1" }
                    Text(if (saved?.isCompleted == true) "Tutorial complete · ${saved.completedCheckpoints}/5 checkpoints" else "${saved?.completedCheckpoints ?: 0}/5 checkpoints saved")
                    Button(onClick = onTutorial) { Text(if (saved?.isCompleted == true) "Review lessons" else "Continue tutorial") }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AchievementCard(item: AchievementView) {
    val fraction = item.progress.toFloat() / item.definition.target.coerceAtLeast(1)
    Card(colors = CardDefaults.cardColors(
        containerColor = if (item.unlocked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
    )) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(12.dp), color = if (item.unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant) {
                Text(if (item.unlocked) "★" else "◇", Modifier.padding(10.dp), color = if (item.unlocked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.definition.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(item.definition.description, style = MaterialTheme.typography.bodySmall)
                if (!item.unlocked) LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().padding(top = 3.dp))
                Text(if (item.unlocked) "Earned" else "${item.progress}/${item.definition.target}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
