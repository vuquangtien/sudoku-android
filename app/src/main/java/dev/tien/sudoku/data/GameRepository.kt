package dev.tien.sudoku.data

import dev.tien.sudoku.game.GameSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

sealed interface CurrentGameLoad {
    data object None : CurrentGameLoad
    data class Restored(val session: GameSession) : CurrentGameLoad
    data class InvalidSnapshot(val sessionId: String, val reason: String) : CurrentGameLoad
    data class Failed(val reason: String) : CurrentGameLoad
}

sealed interface PersistenceWriteResult {
    data object Saved : PersistenceWriteResult
    data object StaleSession : PersistenceWriteResult
    data class Failed(val reason: String) : PersistenceWriteResult
}

sealed interface CompletionWriteResult {
    data object Recorded : CompletionWriteResult
    data object AlreadyRecorded : CompletionWriteResult
    data class Failed(val reason: String) : CompletionWriteResult
}

data class CompletedGame(
    val sessionId: String,
    val difficulty: String,
    val elapsedMillis: Long,
    val mistakes: Int,
    val hints: Int,
    val completedAtEpochMillis: Long,
    val status: String = "COMPLETED",
    val modeId: String = "CLASSIC",
    val score: Int? = null,
    val xpAwarded: Int = 0,
    val dailyBonusXp: Int = 0,
)

data class GameHistoryStatistics(
    val completedGames: Int,
    val averageElapsedMillis: Long?,
    val bestElapsedMillis: Long?,
    val totalMistakes: Int,
    val totalHints: Int,
    val gamesByDifficulty: Map<String, Int>,
    val totalActiveMillis: Long = 0L,
    val averageMistakes: Double? = null,
    val averageHints: Double? = null,
    val byDifficulty: Map<String, DifficultyStatistics> = emptyMap(),
    val gamesByMode: Map<String, Int> = emptyMap(),
    val byMode: Map<String, ModeStatistics> = emptyMap(),
    val totalAttempts: Int = 0,
    val trackedVictories: Int = 0,
    val winRate: Double? = null,
    val failedAttempts: Int = 0,
    val abandonedAttempts: Int = 0,
    val attemptsByMode: Map<String, Int> = emptyMap(),
    val attemptsByDifficulty: Map<String, Int> = emptyMap(),
    val attemptsByUtcDate: Map<String, Int> = emptyMap(),
    val trackedTotalMistakes: Int = 0,
    val trackedTotalHints: Int = 0,
    val trackedAverageMistakes: Double? = null,
    val trackedAverageHints: Double? = null,
)

data class DifficultyStatistics(
    val gameCount: Int,
    val averageElapsedMillis: Long?,
    val bestElapsedMillis: Long?,
)

data class ModeStatistics(
    val completedGames: Int,
    val averageElapsedMillis: Long?,
    val bestElapsedMillis: Long?,
)

/** Persistence boundary consumed by the ViewModel; implementations keep Room details private. */
interface GameRepository {
    suspend fun loadCurrentGame(): CurrentGameLoad
    suspend fun installNewGame(session: GameSession, nowMonotonicMillis: Long): PersistenceWriteResult
    suspend fun saveCurrentGame(session: GameSession, nowMonotonicMillis: Long): PersistenceWriteResult
    suspend fun recordCompletion(session: GameSession, completedAtEpochMillis: Long): CompletionWriteResult
    suspend fun abandonCurrentGame(sessionId: String): PersistenceWriteResult
    suspend fun discardInvalidGame(sessionId: String): PersistenceWriteResult
    fun observeHistory(): Flow<List<CompletedGame>>
    fun observeHistoryFiltered(difficulty: String?): Flow<List<CompletedGame>> =
        observeHistory().map { games -> if (difficulty == null) games else games.filter { it.difficulty == difficulty } }
    fun observeStatistics(): Flow<GameHistoryStatistics>
}

/** Test fallback for ViewModels created without the application container. It stores nothing. */
object NoOpGameRepository : GameRepository {
    override suspend fun loadCurrentGame(): CurrentGameLoad = CurrentGameLoad.None
    override suspend fun installNewGame(session: GameSession, nowMonotonicMillis: Long) = PersistenceWriteResult.Saved
    override suspend fun saveCurrentGame(session: GameSession, nowMonotonicMillis: Long) = PersistenceWriteResult.Saved
    override suspend fun recordCompletion(session: GameSession, completedAtEpochMillis: Long) = CompletionWriteResult.Recorded
    override suspend fun abandonCurrentGame(sessionId: String) = PersistenceWriteResult.Saved
    override suspend fun discardInvalidGame(sessionId: String) = PersistenceWriteResult.Saved
    override fun observeHistory(): Flow<List<CompletedGame>> = kotlinx.coroutines.flow.flowOf(emptyList())
    override fun observeStatistics(): Flow<GameHistoryStatistics> = kotlinx.coroutines.flow.flowOf(
        GameHistoryStatistics(completedGames = 0, averageElapsedMillis = null, bestElapsedMillis = null, totalMistakes = 0, totalHints = 0, gamesByDifficulty = emptyMap()),
    )
}
