package dev.tien.sudoku.data.progression

import dev.tien.sudoku.data.room.DailyCompletionEntity
import dev.tien.sudoku.data.room.GameAttemptEntity
import dev.tien.sudoku.data.room.TutorialProgressEntity
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.game.GameModeId
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionRulesTest {
    @Test
    fun xpFormulaUsesDifficultyModeAndOnlyAwardsDailyBonusOnce() {
        assertEquals(25, ProgressionRules.rewardXp(SudokuDifficulty.EASY, GameModeId.CLASSIC, false))
        assertEquals(95, ProgressionRules.rewardXp(SudokuDifficulty.HARD, GameModeId.DAILY_CHALLENGE, true))
        assertEquals(60, ProgressionRules.rewardXp(SudokuDifficulty.HARD, GameModeId.DAILY_CHALLENGE, false))
        assertEquals(55, ProgressionRules.rewardXp(SudokuDifficulty.MEDIUM, GameModeId.TIME_ATTACK, false))
        assertEquals(80, ProgressionRules.rewardXp(SudokuDifficulty.HARD, GameModeId.SURVIVAL, false))
        assertEquals(65, ProgressionRules.rewardXp(SudokuDifficulty.HARD, GameModeId.TRAINING, false))
    }

    @Test
    fun levelThresholdsAreMonotonicAndExposeWithinLevelProgress() {
        assertEquals(LevelProgress(1, 0, 100), ProgressionRules.levelProgress(0))
        assertEquals(LevelProgress(1, 99, 100), ProgressionRules.levelProgress(99))
        assertEquals(LevelProgress(2, 0, 200), ProgressionRules.levelProgress(100))
        assertEquals(LevelProgress(2, 199, 200), ProgressionRules.levelProgress(299))
        assertEquals(LevelProgress(3, 0, 300), ProgressionRules.levelProgress(300))
        val maximum = ProgressionRules.levelProgress(Long.MAX_VALUE)
        assertTrue(maximum.level > 1)
        assertTrue(maximum.xpIntoLevel in 0 until maximum.xpForNextLevel)
    }

    @Test
    fun dailyStreakUsesDistinctUtcDatesAndResetsAfterTwoMissingDays() {
        val dates = listOf("2026-12-10", "2026-12-11", "2026-12-12", "2026-12-14")
            .mapIndexed { index, date -> daily(date, "EASY", "s$index") }
        assertEquals(1 to 3, ProgressionRules.streaks(dates, LocalDate.parse("2026-12-15")))
        assertEquals(0 to 3, ProgressionRules.streaks(dates, LocalDate.parse("2026-12-17")))
    }

    @Test
    fun achievementCatalogHasSeventeenRealConditionsAndDoesNotInventLegacyUnlocks() {
        assertEquals(17, AchievementCatalog.definitions.size)
        val noV4Evidence = AchievementCatalog.evaluate(ProgressionFacts(emptyList(), emptyList(), emptyList()), emptyList(), 100L)
        assertTrue(noV4Evidence.all { !it.unlocked && it.progress == 0 })

        val oneWin = attempt("win", "COMPLETED", "EASY", "CLASSIC", 0, 0)
        val progress = AchievementCatalog.evaluate(ProgressionFacts(listOf(oneWin), emptyList(), emptyList()), emptyList(), 200L)
        assertTrue(progress.first { it.definition.id == "FIRST_VICTORY" }.unlocked)
        assertTrue(progress.first { it.definition.id == "EASY_SOLVER" }.unlocked)
        assertFalse(progress.first { it.definition.id == "HARD_SOLVER" }.unlocked)
        assertEquals(200L, progress.first { it.definition.id == "FLAWLESS" }.unlockedAtEpochMillis)
    }

    @Test
    fun modeAndTrainingAchievementsUseRecordedEvidenceOnly() {
        val facts = ProgressionFacts(
            attempts = listOf(
                attempt("daily", "COMPLETED", "MEDIUM", "DAILY_CHALLENGE", 0, 0),
                attempt("clock", "COMPLETED", "HARD", "TIME_ATTACK", 2, 1),
                attempt("loss", "FAILED_TIMEOUT", "EASY", "TIME_ATTACK", 0, 0),
            ),
            dailyCompletions = listOf(daily("2026-12-16", "MEDIUM", "daily")),
            tutorials = listOf(TutorialProgressEntity("guided-basics-v1", 3, false, 10L)),
        )
        val views = AchievementCatalog.evaluate(facts, emptyList(), 300L).associateBy { it.definition.id }
        assertTrue(views.getValue("DAILY_FIRST").unlocked)
        assertTrue(views.getValue("TIME_ATTACK_WIN").unlocked)
        assertTrue(views.getValue("TRAINING_CHECKPOINT").unlocked)
        assertFalse(views.getValue("SURVIVAL_WIN").unlocked)
        assertFalse(views.getValue("TRAINING_GRADUATE").unlocked)
        assertEquals(1, views.getValue("FIRST_VICTORY").progress)
        assertEquals(2, views.getValue("TEN_WINS").progress)
    }

    private fun attempt(id: String, status: String, difficulty: String, mode: String, mistakes: Int, hints: Int) =
        GameAttemptEntity(id, mode, difficulty, status, 1L, 2L, 3_600_000L, mistakes, hints, null)

    private fun daily(date: String, difficulty: String, id: String) =
        DailyCompletionEntity(date, difficulty, id, 100L, 0, 0, 1L, 25)
}
