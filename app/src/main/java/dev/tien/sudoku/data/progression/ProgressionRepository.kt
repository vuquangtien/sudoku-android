package dev.tien.sudoku.data.progression

import dev.tien.sudoku.data.room.DailyCompletionEntity
import dev.tien.sudoku.data.room.GameAttemptEntity
import dev.tien.sudoku.data.room.TutorialProgressEntity
import kotlinx.coroutines.flow.Flow

data class ProgressionData(
    val totalXp: Long,
    val attempts: List<GameAttemptEntity>,
    val dailyCompletions: List<DailyCompletionEntity>,
    val achievements: List<AchievementView>,
    val tutorials: List<TutorialProgressEntity>,
    val dailyPersonalBestByDifficulty: Map<String, Long> = emptyMap(),
) {
    val level: LevelProgress get() = ProgressionRules.levelProgress(totalXp)
    val victories: Int get() = attempts.count { it.status == "COMPLETED" }
    val currentDailyStreak: Int get() = ProgressionRules.streaks(dailyCompletions, java.time.LocalDate.now(java.time.ZoneOffset.UTC)).first
    val longestDailyStreak: Int get() = ProgressionRules.streaks(dailyCompletions, java.time.LocalDate.now(java.time.ZoneOffset.UTC)).second
}

sealed interface TutorialWriteResult {
    data object Saved : TutorialWriteResult
    data class Failed(val reason: String) : TutorialWriteResult
}

interface ProgressionRepository {
    fun observeProgression(): Flow<ProgressionData>
    suspend fun saveTutorialProgress(
        tutorialId: String,
        completedCheckpoints: Int,
        isCompleted: Boolean,
        updatedAtEpochMillis: Long,
    ): TutorialWriteResult
}
