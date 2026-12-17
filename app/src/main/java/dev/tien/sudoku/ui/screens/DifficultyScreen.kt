package dev.tien.sudoku.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.ui.viewmodel.GameUiState

@Composable
fun DifficultyScreen(
    state: GameUiState,
    onSelectDifficulty: (SudokuDifficulty) -> Unit,
    onConfirmReplace: () -> Unit,
    onCancelReplace: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedButton(onClick = onBack) { Text("←  Home") }
            Text("Choose your pace", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "These levels follow the puzzle engine's solving profile. They are not a human difficulty rating.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DifficultyOption(
                difficulty = SudokuDifficulty.EASY,
                title = "Easy",
                description = "The engine's singles techniques can finish the puzzle.",
                marker = "01",
                onClick = { onSelectDifficulty(SudokuDifficulty.EASY) },
            )
            DifficultyOption(
                difficulty = SudokuDifficulty.MEDIUM,
                title = "Medium",
                description = "The engine needs a modest amount of search.",
                marker = "02",
                onClick = { onSelectDifficulty(SudokuDifficulty.MEDIUM) },
            )
            DifficultyOption(
                difficulty = SudokuDifficulty.HARD,
                title = "Hard",
                description = "The engine needs a deeper search to solve it.",
                marker = "03",
                onClick = { onSelectDifficulty(SudokuDifficulty.HARD) },
            )
            Spacer(Modifier.height(4.dp))
            Text("Your unfinished puzzle is kept until you confirm replacing it. Abandoned puzzles are not added to history.", style = MaterialTheme.typography.bodySmall)
        }
    }

    state.pendingReplacementDifficulty?.let { difficulty ->
        AlertDialog(
            onDismissRequest = onCancelReplace,
            title = { Text("Replace this puzzle?") },
            text = {
                Text("Starting a ${difficulty.name.lowercase()} puzzle will replace this unfinished game. It will not be recorded as a completed result.")
            },
            confirmButton = {
                Button(onClick = onConfirmReplace) { Text("Replace and start") }
            },
            dismissButton = {
                OutlinedButton(onClick = onCancelReplace) { Text("Keep my puzzle") }
            },
        )
    }
}

@Composable
private fun DifficultyOption(
    difficulty: SudokuDifficulty,
    title: String,
    description: String,
    marker: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(98.dp)
            .testTag("difficulty-${difficulty.name.lowercase()}")
            .semantics { contentDescription = "$title difficulty. $description" }
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(Modifier.fillMaxSize().padding(18.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(marker, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
            Column(Modifier.padding(start = 16.dp).weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}
