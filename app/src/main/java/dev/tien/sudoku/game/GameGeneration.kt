package dev.tien.sudoku.game

import android.os.SystemClock
import dev.tien.sudoku.engine.generator.GenerationConfiguration
import dev.tien.sudoku.engine.generator.GenerationResult
import dev.tien.sudoku.engine.generator.SudokuGenerator
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.engine.solver.CancellationSignal
import java.util.UUID
import kotlin.random.Random

fun interface GamePuzzleGenerator {
    fun generate(configuration: GenerationConfiguration, cancellation: CancellationSignal): GenerationResult
}

class EngineGamePuzzleGenerator(
    private val engine: SudokuGenerator = SudokuGenerator(),
) : GamePuzzleGenerator {
    override fun generate(
        configuration: GenerationConfiguration,
        cancellation: CancellationSignal,
    ): GenerationResult = engine.generate(configuration, cancellation)
}

fun interface MonotonicTimeSource {
    fun nowMillis(): Long
}

object AndroidMonotonicTimeSource : MonotonicTimeSource {
    override fun nowMillis(): Long = SystemClock.elapsedRealtime()
}

fun interface GameSeedSource {
    fun nextSeed(): Long
}

object RandomGameSeedSource : GameSeedSource {
    override fun nextSeed(): Long = Random.nextLong()
}

fun interface GameSessionIdSource {
    fun nextId(): String
}

object UuidGameSessionIdSource : GameSessionIdSource {
    override fun nextId(): String = UUID.randomUUID().toString()
}

sealed interface CurrentGameState {
    data object Idle : CurrentGameState
    data class Generating(
        val difficulty: SudokuDifficulty,
        val requestId: Long,
        val modeConfig: GameModeConfig = GameModeConfig.classic(difficulty),
    ) : CurrentGameState
    data class Active(val session: GameSession) : CurrentGameState
    data class GenerationFailed(
        val difficulty: SudokuDifficulty,
        val reason: String,
        val modeConfig: GameModeConfig = GameModeConfig.classic(difficulty),
    ) : CurrentGameState
}
