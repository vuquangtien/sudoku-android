package dev.tien.sudoku.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import dev.tien.sudoku.ui.theme.LocalMotionEnabled
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.tien.sudoku.game.GameSession
import dev.tien.sudoku.game.GameSessionStatus
import dev.tien.sudoku.game.displayName
import dev.tien.sudoku.game.GameModeScoring

@Composable
fun GameResultScreen(
    session: GameSession?,
    elapsedMillis: Long,
    onNewGame: () -> Unit,
    onHome: () -> Unit,
    onHistory: () -> Unit,
    onStatistics: () -> Unit,
    previousBestMillis: Long? = null,
    historyLoading: Boolean = false,
) {
    Scaffold { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(contentPadding).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val won = session?.status == GameSessionStatus.COMPLETED
            val newPersonalBest = won && previousBestMillis != null && elapsedMillis < previousBestMillis
            if (won) VictoryCelebration(session.id)
            Text(
                when {
                    won && session.modeConfig.mode == dev.tien.sudoku.game.GameModeId.DAILY_CHALLENGE -> "DAILY CHALLENGE COMPLETE"
                    newPersonalBest -> "NEW PERSONAL BEST"
                    session?.modeConfig?.mode == dev.tien.sudoku.game.GameModeId.TIME_ATTACK && !won -> "TIME ATTACK OVER"
                    session?.modeConfig?.mode == dev.tien.sudoku.game.GameModeId.SURVIVAL && !won -> "SURVIVAL ENDED"
                    won -> "PUZZLE COMPLETE"
                    else -> "RUN ENDED"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                if (won) "Beautifully solved." else when (session?.failureReason) {
                    dev.tien.sudoku.game.GameFailureReason.TIME_EXPIRED -> "Time is up. Try another run."
                    dev.tien.sudoku.game.GameFailureReason.MISTAKE_LIMIT_REACHED -> "Mistake limit reached. Try again."
                    null -> "This run has ended."
                },
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(if (won) "Your focus paid off." else "Your result has been saved locally.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
                    ResultLine("Difficulty", session?.requestedDifficulty?.displayName() ?: "—")
                    ResultLine("Mode", session?.modeConfig?.mode?.displayName ?: "—")
                    ResultLine("Score", session?.let(GameModeScoring::score)?.toString() ?: "—")
                    ResultLine("Active time", formatElapsed(elapsedMillis))
                    ResultLine("Mistakes", session?.mistakeCount?.toString() ?: "—")
                    ResultLine("Hints used", session?.hintCount?.toString() ?: "—")
                }
            }
            if (won) {
                Text(
                    text = when {
                        historyLoading -> "Checking your previous best…"
                        previousBestMillis == null -> "First completed game in this mode and difficulty."
                        elapsedMillis < previousBestMillis -> "New personal best! Previous best: ${formatElapsed(previousBestMillis)}."
                        else -> "Personal best: ${formatElapsed(previousBestMillis)}."
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Button(onClick = onNewGame, modifier = Modifier.fillMaxWidth().height(54.dp).padding(top = 10.dp)) {
                Text("Play another puzzle")
            }
            OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text("Return home")
            }
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                androidx.compose.material3.TextButton(onClick = onHistory) { Text("History") }
                androidx.compose.material3.TextButton(onClick = onStatistics) { Text("Statistics") }
            }
        }
    }
}

@Composable
private fun VictoryCelebration(sessionId: String) {
    val motionEnabled = LocalMotionEnabled.current
    var hasPlayed by rememberSaveable(sessionId) { mutableStateOf(false) }
    val progress = remember(sessionId) { Animatable(0f) }
    val scheme = MaterialTheme.colorScheme
    LaunchedEffect(sessionId, motionEnabled) {
        if (!hasPlayed) {
            hasPlayed = true
            if (motionEnabled) progress.animateTo(1f, tween(durationMillis = 1_050))
        }
    }
    Box(Modifier.fillMaxWidth().height(92.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val colors = listOf(
                scheme.primary,
                scheme.tertiary,
                scheme.secondary,
            )
            if (!motionEnabled) {
                drawCircle(colors.first(), radius = 4.dp.toPx(), center = Offset(size.width * .38f, size.height * .5f))
                drawCircle(colors[1], radius = 5.dp.toPx(), center = Offset(size.width * .62f, size.height * .5f))
            } else {
                val t = progress.value
                repeat(18) { index ->
                    val startX = size.width * (((index * 37) % 100) / 100f)
                    val y = -8.dp.toPx() + t * size.height
                    val x = startX + kotlin.math.sin(index * 1.7f + t * 5f) * 11.dp.toPx()
                    val alpha = (1f - t * .6f).coerceIn(0f, 1f)
                    drawCircle(colors[index % colors.size].copy(alpha = alpha), radius = (3 + index % 3).dp.toPx(), center = Offset(x, y))
                }
            }
        }
        Text("✦  WELL DONE  ✦", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun ResultLine(label: String, value: String) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}

fun formatElapsed(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1_000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}
