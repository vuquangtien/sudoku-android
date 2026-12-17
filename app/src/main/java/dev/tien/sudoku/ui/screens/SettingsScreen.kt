package dev.tien.sudoku.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.tien.sudoku.data.settings.AppPreferences
import dev.tien.sudoku.data.settings.PreferenceWriteResult
import dev.tien.sudoku.data.settings.ThemeMode
import dev.tien.sudoku.data.settings.VisualPalette
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    onSetThemeMode: suspend (ThemeMode) -> PreferenceWriteResult,
    onSetVisualPalette: suspend (VisualPalette) -> PreferenceWriteResult,
    onSetSoundEnabled: suspend (Boolean) -> PreferenceWriteResult,
    onSetVibrationEnabled: suspend (Boolean) -> PreferenceWriteResult,
    onSetReducedMotion: suspend (Boolean) -> PreferenceWriteResult,
    onSetErrorFeedback: suspend (Boolean) -> PreferenceWriteResult,
    onSetRelatedHighlight: suspend (Boolean) -> PreferenceWriteResult,
    onSetMatchingHighlight: suspend (Boolean) -> PreferenceWriteResult,
    onSetAutomaticCandidates: suspend (Boolean) -> PreferenceWriteResult,
    onSetAutoRemoveInvalidNotes: suspend (Boolean) -> PreferenceWriteResult,
    onHelp: () -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var saveError by remember { mutableStateOf<String?>(null) }
    var showAbout by remember { mutableStateOf(false) }
    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(onClick = onBack) { Text("←  Home") }
            Text("Settings", style = MaterialTheme.typography.headlineLarge)
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            Text("Theme changes apply immediately and are saved on this device. System, Light and Dark adapt the non-classic palettes.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            ThemeMode.entries.forEach { mode ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.RadioButton) {
                        scope.launch { saveError = resultMessage(onSetThemeMode(mode)) }
                    }.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = preferences.themeMode == mode,
                        onClick = { scope.launch { saveError = resultMessage(onSetThemeMode(mode)) } },
                    )
                    Text(mode.displayName(), modifier = Modifier.padding(start = 8.dp))
                }
            }
            Text("Colour palette", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            Text("Palette changes update the whole app immediately. High Contrast uses stronger light or dark surfaces.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            VisualPalette.entries.forEach { palette ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.RadioButton) {
                        scope.launch { saveError = resultMessage(onSetVisualPalette(palette)) }
                    }.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = preferences.visualPalette == palette,
                        onClick = { scope.launch { saveError = resultMessage(onSetVisualPalette(palette)) } },
                    )
                    Text(palette.displayName(), modifier = Modifier.padding(start = 8.dp))
                }
            }
            PreferenceSwitch("Sound effects", "Play short locally generated tones for game actions.", preferences.soundEnabled) {
                scope.launch { saveError = resultMessage(onSetSoundEnabled(it)) }
            }
            PreferenceSwitch("Vibration", "Use brief haptic feedback for game actions.", preferences.vibrationEnabled) {
                scope.launch { saveError = resultMessage(onSetVibrationEnabled(it)) }
            }
            PreferenceSwitch("Reduce motion", "Use static state changes instead of optional movement and celebration effects.", preferences.reducedMotion) {
                scope.launch { saveError = resultMessage(onSetReducedMotion(it)) }
            }
            Text("Gameplay feedback", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            PreferenceSwitch("Show error feedback", "Marks rule conflicts and entries that differ from the solution. This never changes move validation or completion rules.", preferences.showErrorFeedback) {
                scope.launch { saveError = resultMessage(onSetErrorFeedback(it)) }
            }
            PreferenceSwitch("Highlight related cells", "Highlights the selected cell's row, column and 3×3 region.", preferences.highlightRelatedCells) {
                scope.launch { saveError = resultMessage(onSetRelatedHighlight(it)) }
            }
            PreferenceSwitch("Highlight matching numbers", "Highlights other cells containing the selected digit.", preferences.highlightMatchingNumbers) {
                scope.launch { saveError = resultMessage(onSetMatchingHighlight(it)) }
            }
            PreferenceSwitch("Show automatic candidates", "Show legal digits in empty cells that have no pencil notes.", preferences.showAutomaticCandidates) {
                scope.launch { saveError = resultMessage(onSetAutomaticCandidates(it)) }
            }
            PreferenceSwitch("Clean invalid notes automatically", "After entering a value, remove pencil notes that are no longer legal. Undo and Redo restore the notes.", preferences.autoRemoveInvalidNotes) {
                scope.launch { saveError = resultMessage(onSetAutoRemoveInvalidNotes(it)) }
            }
            preferences.readError?.let {
                Text("Saved preferences could not be read. Defaults are active. $it", color = MaterialTheme.colorScheme.error)
            }
            saveError?.let { Text("Preference update failed: $it", color = MaterialTheme.colorScheme.error) }
            TextButton(onClick = onHelp) { Text("Sudoku rules and help") }
            TextButton(onClick = { showAbout = true }) { Text("About this app") }
        }
    }
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("Sudoku") },
            text = { Text("An offline Sudoku puzzle game built as a Mobile Programming course project. Puzzle difficulty is an engine profile and has not been calibrated through a human study.") },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun PreferenceSwitch(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(role = Role.Switch) { onChange(!checked) }.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

private suspend fun resultMessage(result: PreferenceWriteResult): String? = when (result) {
    PreferenceWriteResult.Saved -> null
    is PreferenceWriteResult.Failed -> result.reason
}

private fun ThemeMode.displayName(): String = when (this) {
    ThemeMode.SYSTEM -> "System default"
    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
}

private fun VisualPalette.displayName(): String = when (this) {
    VisualPalette.CLASSIC_LIGHT -> "Classic Light"
    VisualPalette.CLASSIC_DARK -> "Classic Dark"
    VisualPalette.OCEAN -> "Ocean"
    VisualPalette.FOREST -> "Forest"
    VisualPalette.WARM_PAPER -> "Warm Paper"
    VisualPalette.HIGH_CONTRAST -> "High Contrast"
}
