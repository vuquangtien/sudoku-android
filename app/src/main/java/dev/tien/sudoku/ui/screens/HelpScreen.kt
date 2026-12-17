package dev.tien.sudoku.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val helpItems = listOf(
    "The board" to "Sudoku has 9 rows, 9 columns and nine 3×3 regions. Fill each empty square with a digit from 1 to 9.",
    "The goal" to "A digit may appear only once in each row, each column and each 3×3 region. Complete the grid while keeping every starting clue unchanged.",
    "Clues and your entries" to "Bold dark digits are original clues and cannot be edited. Colored digits are your entries. Select a square, then tap a digit on the number pad.",
    "Notes" to "Turn on Notes to pencil possible digits into an empty square. Tap the same digit again to remove that note. Entering a value or using a hint clears notes in that square.",
    "Undo and erase" to "Undo restores the previous board and notes. Erase clears the selected editable entry or notes. The timer does not rewind.",
    "Hints and mistakes" to "Hint fills a selected square with the value from the puzzle's verified solution. A mistake is counted once when a changed entry disagrees with that solution; changing it again may count another mistake.",
    "Pause and resume" to "Pause stops active time. The game also pauses when the app goes to the background. Resume when you are ready to continue.",
    "Game modes" to "Classic has no time or mistake limit. Daily Challenge uses a repeatable puzzle for the displayed UTC date and resets at 00:00 UTC. Time Attack ends at five minutes of active play. Survival ends after three solution-mismatch mistakes. Zen does not add solution-mismatch strikes. Training shows an in-game rule tip.",
    "Result records" to "Only a successfully generated run is installed as a game. Completed and failed Time Attack or Survival runs are recorded once; a canceled generation is not a played result.",
)

@Composable
fun HelpScreen(onBack: () -> Unit) {
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(onClick = onBack) { Text("←  Back") }
            Text("How to play", style = MaterialTheme.typography.headlineLarge)
            Text("A quick guide to the board and controls.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            RuleIllustration()
            helpItems.forEach { (title, body) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(body, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun RuleIllustration() {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.large) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Example row", style = MaterialTheme.typography.labelLarge)
                Text("1  2  3  4  5  6  7  8  9", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text("No repeats", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}
