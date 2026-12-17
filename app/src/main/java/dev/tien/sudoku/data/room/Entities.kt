package dev.tien.sudoku.data.room

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "active_game")
data class ActiveGameEntity(
    @PrimaryKey val sessionId: String,
    val puzzleIdentity: String,
    val difficulty: String,
    val seed: Long?,
    val givens: String,
    val solution: String,
    val currentBoard: String,
    val noteMasks: String,
    val selectedCell: Int?,
    val inputMode: String,
    val elapsedActiveMillis: Long,
    val mistakeCount: Int,
    val hintCount: Int,
    val gameStatus: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val snapshotSchemaVersion: Int,
    val revision: Long,
    @ColumnInfo(defaultValue = "'CLASSIC'") val modeId: String = "CLASSIC",
    val dailyUtcDate: String? = null,
    val timeLimitMillis: Long? = null,
    val mistakeLimit: Int? = null,
    @ColumnInfo(defaultValue = "''") val redoHistory: String = "",
)

@Entity(
    tableName = "active_game_undo",
    primaryKeys = ["sessionId", "stepIndex"],
    foreignKeys = [
        ForeignKey(
            entity = ActiveGameEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId")],
)
data class ActiveGameUndoEntity(
    val sessionId: String,
    val stepIndex: Int,
    val board: String,
    val noteMasks: String,
    val selectedCell: Int?,
    val inputMode: String,
)

@Entity(tableName = "game_history", indices = [Index(value = ["completedAtEpochMillis"])])
data class GameHistoryEntity(
    @PrimaryKey val sessionId: String,
    val puzzleIdentity: String,
    val difficulty: String,
    val status: String,
    val elapsedActiveMillis: Long,
    val mistakeCount: Int,
    val hintCount: Int,
    val completedAtEpochMillis: Long,
    @ColumnInfo(defaultValue = "'CLASSIC'") val modeId: String = "CLASSIC",
    @ColumnInfo(defaultValue = "0") val score: Int = 0,
    @ColumnInfo(defaultValue = "0") val scoreCalculated: Boolean = false,
    @ColumnInfo(defaultValue = "0") val xpAwarded: Int = 0,
    @ColumnInfo(defaultValue = "0") val dailyBonusXp: Int = 0,
)

data class DifficultyCountRow(
    val difficulty: String,
    val gameCount: Int,
)

data class HistoryAggregateRow(
    val completedGames: Int,
    val averageElapsedMillis: Double?,
    val bestElapsedMillis: Long?,
    val totalMistakes: Int,
    val totalHints: Int,
    val totalActiveMillis: Long,
    val averageMistakes: Double?,
    val averageHints: Double?,
)

data class DifficultyStatisticsRow(
    val difficulty: String,
    val gameCount: Int,
    val averageElapsedMillis: Double?,
    val bestElapsedMillis: Long?,
)

data class ModeStatisticsRow(
    val modeId: String,
    val gameCount: Int,
    val averageElapsedMillis: Double?,
    val bestElapsedMillis: Long?,
)

@Entity(
    tableName = "game_attempt",
    indices = [Index("startedAtEpochMillis"), Index("status"), Index(value = ["modeId", "difficulty"])],
)
data class GameAttemptEntity(
    @PrimaryKey val sessionId: String,
    val modeId: String,
    val difficulty: String,
    val status: String,
    val startedAtEpochMillis: Long,
    val endedAtEpochMillis: Long?,
    val elapsedActiveMillis: Long,
    val mistakeCount: Int,
    val hintCount: Int,
    val dailyUtcDate: String?,
)

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val profileId: Int = SINGLE_PROFILE_ID,
    val totalXp: Long = 0L,
    val updatedAtEpochMillis: Long = 0L,
) {
    companion object { const val SINGLE_PROFILE_ID = 1 }
}

@Entity(tableName = "achievement_progress")
data class AchievementProgressEntity(
    @PrimaryKey val achievementId: String,
    val progress: Int,
    val unlockedAtEpochMillis: Long?,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "daily_completion",
    primaryKeys = ["utcDate", "difficulty"],
    indices = [Index(value = ["sessionId"], unique = true)],
)
data class DailyCompletionEntity(
    val utcDate: String,
    val difficulty: String,
    val sessionId: String,
    val elapsedActiveMillis: Long,
    val mistakeCount: Int,
    val hintCount: Int,
    val completedAtEpochMillis: Long,
    val dailyBonusXp: Int,
)

@Entity(tableName = "tutorial_progress")
data class TutorialProgressEntity(
    @PrimaryKey val tutorialId: String,
    val completedCheckpoints: Int,
    val isCompleted: Boolean,
    val updatedAtEpochMillis: Long,
)

data class AttemptAggregateRow(
    val totalAttempts: Int,
    val victories: Int,
    val failed: Int,
    val abandoned: Int,
    val averageHints: Double?,
    val averageMistakes: Double?,
    val totalMistakes: Int,
    val totalHints: Int,
)

data class AttemptBreakdownRow(
    val groupKey: String,
    val attempts: Int,
    val victories: Int,
)

data class ActivityDayRow(
    val utcDate: String,
    val attempts: Int,
    val victories: Int,
)

data class BestTimeByDifficultyRow(
    val difficulty: String,
    val bestElapsedMillis: Long,
)
