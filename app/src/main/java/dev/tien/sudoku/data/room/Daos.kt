package dev.tien.sudoku.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ActiveGameDao {
    @Query("SELECT * FROM active_game LIMIT 1")
    suspend fun getCurrent(): ActiveGameEntity?

    @Query("SELECT * FROM active_game LIMIT 1")
    fun observeCurrent(): Flow<ActiveGameEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: ActiveGameEntity)

    @Update
    suspend fun update(entity: ActiveGameEntity): Int

    @Query("DELETE FROM active_game WHERE sessionId = :sessionId")
    suspend fun deleteBySessionId(sessionId: String): Int

    @Query("DELETE FROM active_game")
    suspend fun deleteAll()
}

@Dao
interface ActiveGameUndoDao {
    @Query("SELECT * FROM active_game_undo WHERE sessionId = :sessionId ORDER BY stepIndex ASC")
    suspend fun getForSession(sessionId: String): List<ActiveGameUndoEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(entities: List<ActiveGameUndoEntity>)

    @Query("DELETE FROM active_game_undo WHERE sessionId = :sessionId")
    suspend fun deleteForSession(sessionId: String)
}

@Dao
interface GameHistoryDao {
    @Query("SELECT * FROM game_history ORDER BY completedAtEpochMillis DESC, sessionId DESC")
    fun observeAll(): Flow<List<GameHistoryEntity>>

    @Query("SELECT * FROM game_history WHERE (:difficulty IS NULL OR difficulty = :difficulty) ORDER BY completedAtEpochMillis DESC, sessionId DESC")
    fun observeByDifficulty(difficulty: String?): Flow<List<GameHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entity: GameHistoryEntity): Long

    @Query("UPDATE game_history SET xpAwarded = :xpAwarded, dailyBonusXp = :dailyBonusXp WHERE sessionId = :sessionId")
    suspend fun setProgressionReward(sessionId: String, xpAwarded: Int, dailyBonusXp: Int)

    @Query("SELECT COUNT(*) FROM game_history")
    fun observeCount(): Flow<Int>

    @Query("""
        SELECT COUNT(*) AS completedGames,
               AVG(elapsedActiveMillis) AS averageElapsedMillis,
               MIN(elapsedActiveMillis) AS bestElapsedMillis,
               COALESCE(SUM(elapsedActiveMillis), 0) AS totalActiveMillis,
               COALESCE(SUM(mistakeCount), 0) AS totalMistakes,
               COALESCE(SUM(hintCount), 0) AS totalHints,
               AVG(mistakeCount) AS averageMistakes,
               AVG(hintCount) AS averageHints
        FROM game_history WHERE status = 'COMPLETED'
        """)
    fun observeAggregate(): Flow<HistoryAggregateRow>

    @Query("SELECT difficulty, COUNT(*) AS gameCount FROM game_history GROUP BY difficulty")
    fun observeDifficultyCounts(): Flow<List<DifficultyCountRow>>

    @Query("SELECT difficulty, COUNT(*) AS gameCount, AVG(elapsedActiveMillis) AS averageElapsedMillis, MIN(elapsedActiveMillis) AS bestElapsedMillis FROM game_history WHERE status = 'COMPLETED' GROUP BY difficulty")
    fun observeDifficultyStatistics(): Flow<List<DifficultyStatisticsRow>>

    @Query("SELECT modeId, COUNT(*) AS gameCount, AVG(elapsedActiveMillis) AS averageElapsedMillis, MIN(elapsedActiveMillis) AS bestElapsedMillis FROM game_history WHERE status = 'COMPLETED' GROUP BY modeId")
    fun observeModeStatistics(): Flow<List<ModeStatisticsRow>>

    @Query("SELECT difficulty, MIN(elapsedActiveMillis) AS bestElapsedMillis FROM game_history WHERE status = 'COMPLETED' AND modeId = 'DAILY_CHALLENGE' GROUP BY difficulty")
    fun observeDailyBestTimes(): Flow<List<BestTimeByDifficultyRow>>
}

@Dao
interface GameAttemptDao {
    @Query("SELECT * FROM game_attempt WHERE sessionId = :sessionId")
    suspend fun get(sessionId: String): GameAttemptEntity?

    @Query("SELECT * FROM game_attempt ORDER BY startedAtEpochMillis DESC, sessionId DESC")
    fun observeAll(): Flow<List<GameAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(attempt: GameAttemptEntity): Long

    @Update
    suspend fun update(attempt: GameAttemptEntity): Int

    @Query("UPDATE game_attempt SET status = 'ABANDONED', endedAtEpochMillis = :endedAt, elapsedActiveMillis = :elapsed, mistakeCount = :mistakes, hintCount = :hints WHERE sessionId = :sessionId AND status = 'IN_PROGRESS'")
    suspend fun abandon(sessionId: String, endedAt: Long, elapsed: Long, mistakes: Int, hints: Int): Int

    @Query("SELECT COUNT(*) AS totalAttempts, COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS victories, COALESCE(SUM(CASE WHEN status LIKE 'FAILED%' THEN 1 ELSE 0 END), 0) AS failed, COALESCE(SUM(CASE WHEN status = 'ABANDONED' THEN 1 ELSE 0 END), 0) AS abandoned, AVG(hintCount) AS averageHints, AVG(mistakeCount) AS averageMistakes, COALESCE(SUM(mistakeCount), 0) AS totalMistakes, COALESCE(SUM(hintCount), 0) AS totalHints FROM game_attempt")
    fun observeAggregate(): Flow<AttemptAggregateRow>

    @Query("SELECT modeId AS groupKey, COUNT(*) AS attempts, COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS victories FROM game_attempt GROUP BY modeId")
    fun observeModeBreakdown(): Flow<List<AttemptBreakdownRow>>

    @Query("SELECT difficulty AS groupKey, COUNT(*) AS attempts, COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS victories FROM game_attempt GROUP BY difficulty")
    fun observeDifficultyBreakdown(): Flow<List<AttemptBreakdownRow>>

    @Query("SELECT strftime('%Y-%m-%d', startedAtEpochMillis / 1000, 'unixepoch') AS utcDate, COUNT(*) AS attempts, COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS victories FROM game_attempt WHERE startedAtEpochMillis >= :fromEpochMillis AND startedAtEpochMillis < :untilEpochMillis GROUP BY utcDate ORDER BY utcDate")
    fun observeActivity(fromEpochMillis: Long, untilEpochMillis: Long): Flow<List<ActivityDayRow>>

    @Query("SELECT * FROM game_attempt")
    suspend fun getAll(): List<GameAttemptEntity>
}

@Dao
interface PlayerProfileDao {
    @Query("SELECT * FROM player_profile WHERE profileId = 1")
    suspend fun get(): PlayerProfileEntity?

    @Query("SELECT * FROM player_profile WHERE profileId = 1")
    fun observe(): Flow<PlayerProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(profile: PlayerProfileEntity)
}

@Dao
interface AchievementProgressDao {
    @Query("SELECT * FROM achievement_progress")
    suspend fun getAll(): List<AchievementProgressEntity>

    @Query("SELECT * FROM achievement_progress")
    fun observeAll(): Flow<List<AchievementProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAll(rows: List<AchievementProgressEntity>)
}

@Dao
interface DailyCompletionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(row: DailyCompletionEntity): Long

    @Query("SELECT * FROM daily_completion WHERE utcDate = :utcDate AND difficulty = :difficulty")
    suspend fun get(utcDate: String, difficulty: String): DailyCompletionEntity?

    @Query("SELECT * FROM daily_completion ORDER BY utcDate DESC, difficulty ASC")
    fun observeAll(): Flow<List<DailyCompletionEntity>>

    @Query("SELECT * FROM daily_completion ORDER BY utcDate DESC, difficulty ASC")
    suspend fun getAll(): List<DailyCompletionEntity>
}

@Dao
interface TutorialProgressDao {
    @Query("SELECT * FROM tutorial_progress")
    suspend fun getAll(): List<TutorialProgressEntity>

    @Query("SELECT * FROM tutorial_progress")
    fun observeAll(): Flow<List<TutorialProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(progress: TutorialProgressEntity)
}
