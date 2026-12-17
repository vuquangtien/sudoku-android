package dev.tien.sudoku.data.progression

import dev.tien.sudoku.data.room.AchievementProgressEntity
import dev.tien.sudoku.data.room.DailyCompletionEntity
import dev.tien.sudoku.data.room.GameAttemptEntity
import dev.tien.sudoku.data.room.TutorialProgressEntity
import dev.tien.sudoku.engine.model.SudokuDifficulty
import dev.tien.sudoku.game.GameModeId
import java.time.LocalDate
import java.math.BigInteger

data class LevelProgress(val level: Int, val xpIntoLevel: Long, val xpForNextLevel: Long)

object ProgressionRules {
    fun rewardXp(difficulty: SudokuDifficulty, mode: GameModeId, firstDailyCompletion: Boolean): Int {
        val base = when (difficulty) {
            SudokuDifficulty.EASY -> 25
            SudokuDifficulty.MEDIUM -> 40
            SudokuDifficulty.HARD -> 60
        }
        val modeBonus = when (mode) {
            GameModeId.CLASSIC -> 0
            GameModeId.DAILY_CHALLENGE -> if (firstDailyCompletion) 10 else 0
            GameModeId.TIME_ATTACK -> 15
            GameModeId.ZEN -> 0
            GameModeId.SURVIVAL -> 20
            GameModeId.TRAINING -> 5
        }
        val dailyBonus = if (mode == GameModeId.DAILY_CHALLENGE && firstDailyCompletion) 25 else 0
        return base + modeBonus + dailyBonus
    }

    /** Level N begins at 50 * (N - 1) * N total XP; each next level costs 100 * current level. */
    fun levelProgress(totalXp: Long): LevelProgress {
        require(totalXp >= 0L)
        val xp = BigInteger.valueOf(totalXp)
        var low = 1
        var high = Int.MAX_VALUE - 1
        while (low < high) {
            val mid = low + (high - low + 1) / 2
            if (xpThreshold(mid) <= xp) low = mid else high = mid - 1
        }
        val level = low
        val start = xpAtLevel(level)
        val next = 100L * level
        return LevelProgress(level, totalXp - start, next)
    }

    fun xpAtLevel(level: Int): Long {
        require(level >= 1)
        return xpThreshold(level).coerceAtMost(BigInteger.valueOf(Long.MAX_VALUE)).toLong()
    }

    private fun xpThreshold(level: Int): BigInteger = BigInteger.valueOf(level.toLong())
        .multiply(BigInteger.valueOf(level.toLong() - 1L))
        .multiply(BigInteger.valueOf(50L))

    fun streaks(dailyRows: List<DailyCompletionEntity>, todayUtc: LocalDate): Pair<Int, Int> {
        val days = dailyRows.mapNotNull { runCatching { LocalDate.parse(it.utcDate) }.getOrNull() }.distinct().sorted()
        if (days.isEmpty()) return 0 to 0
        var longest = 1
        var run = 1
        for (index in 1 until days.size) {
            run = if (days[index] == days[index - 1].plusDays(1)) run + 1 else 1
            longest = maxOf(longest, run)
        }
        val last = days.last()
        if (last != todayUtc && last != todayUtc.minusDays(1)) return 0 to longest
        var current = 1
        for (index in days.lastIndex downTo 1) {
            if (days[index] == days[index - 1].plusDays(1)) current++ else break
        }
        return current to longest
    }
}

data class AchievementDefinition(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
)

data class AchievementView(
    val definition: AchievementDefinition,
    val progress: Int,
    val unlockedAtEpochMillis: Long?,
) {
    val unlocked: Boolean get() = unlockedAtEpochMillis != null
}

data class ProgressionFacts(
    val attempts: List<GameAttemptEntity>,
    val dailyCompletions: List<DailyCompletionEntity>,
    val tutorials: List<TutorialProgressEntity>,
)

object AchievementCatalog {
    val definitions = listOf(
        AchievementDefinition("FIRST_VICTORY", "First Victory", "Complete your first tracked game.", 1),
        AchievementDefinition("EASY_SOLVER", "Easy Solver", "Complete an Easy puzzle.", 1),
        AchievementDefinition("MEDIUM_SOLVER", "Steady Solver", "Complete a Medium puzzle.", 1),
        AchievementDefinition("HARD_SOLVER", "Hard Thinker", "Complete a Hard puzzle.", 1),
        AchievementDefinition("FLAWLESS", "Flawless", "Win a tracked game without mistakes.", 1),
        AchievementDefinition("NO_HINTS", "Self Reliant", "Win a tracked game without hints.", 1),
        AchievementDefinition("DAILY_FIRST", "Daily Focus", "Complete a Daily Challenge.", 1),
        AchievementDefinition("DAILY_STREAK_3", "Three Day Streak", "Complete challenges on three consecutive UTC dates.", 3),
        AchievementDefinition("DAILY_STREAK_7", "Week of Sudoku", "Complete challenges on seven consecutive UTC dates.", 7),
        AchievementDefinition("TIME_ATTACK_WIN", "Against the Clock", "Win a Time Attack game.", 1),
        AchievementDefinition("SURVIVAL_WIN", "Stayed in the Game", "Win a Survival game.", 1),
        AchievementDefinition("TRAINING_CHECKPOINT", "Student", "Complete a guided tutorial checkpoint.", 1),
        AchievementDefinition("TRAINING_GRADUATE", "Training Graduate", "Complete the full guided tutorial.", 1),
        AchievementDefinition("TEN_WINS", "Regular Solver", "Win ten tracked games.", 10),
        AchievementDefinition("FIFTY_WINS", "Sudoku Veteran", "Win fifty tracked games.", 50),
        AchievementDefinition("FOCUSED_HOUR", "A Focused Hour", "Accumulate one hour of tracked active play.", 3_600_000),
        AchievementDefinition("HINT_FREE_FIVE", "Trust Your Logic", "Win five games without hints.", 5),
    )

    fun evaluate(
        facts: ProgressionFacts,
        existing: List<AchievementProgressEntity>,
        nowEpochMillis: Long,
    ): List<AchievementView> {
        val wins = facts.attempts.filter { it.status == "COMPLETED" }
        val dailyDates = facts.dailyCompletions.map { it.utcDate }.toSet()
        val (currentStreak, longestStreak) = ProgressionRules.streaks(facts.dailyCompletions, LocalDate.now(java.time.ZoneOffset.UTC))
        val training = facts.tutorials.firstOrNull { it.tutorialId == "guided-basics-v1" }
        val completedTutorials = facts.tutorials.count { it.isCompleted }
        val progressById = mapOf(
            "FIRST_VICTORY" to wins.size,
            "EASY_SOLVER" to wins.count { it.difficulty == SudokuDifficulty.EASY.name },
            "MEDIUM_SOLVER" to wins.count { it.difficulty == SudokuDifficulty.MEDIUM.name },
            "HARD_SOLVER" to wins.count { it.difficulty == SudokuDifficulty.HARD.name },
            "FLAWLESS" to wins.count { it.mistakeCount == 0 },
            "NO_HINTS" to wins.count { it.hintCount == 0 },
            "DAILY_FIRST" to dailyDates.size,
            "DAILY_STREAK_3" to longestStreak,
            "DAILY_STREAK_7" to longestStreak,
            "TIME_ATTACK_WIN" to wins.count { it.modeId == GameModeId.TIME_ATTACK.name },
            "SURVIVAL_WIN" to wins.count { it.modeId == GameModeId.SURVIVAL.name },
            "TRAINING_CHECKPOINT" to facts.tutorials.sumOf { it.completedCheckpoints },
            "TRAINING_GRADUATE" to completedTutorials,
            "TEN_WINS" to wins.size,
            "FIFTY_WINS" to wins.size,
            "FOCUSED_HOUR" to facts.attempts.sumOf { it.elapsedActiveMillis.coerceAtLeast(0L) }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            "HINT_FREE_FIVE" to wins.count { it.hintCount == 0 },
        )
        val old = existing.associateBy { it.achievementId }
        return definitions.map { definition ->
            val progress = (progressById[definition.id] ?: 0).coerceIn(0, definition.target)
            val unlockedAt = old[definition.id]?.unlockedAtEpochMillis
                ?: nowEpochMillis.takeIf { progress >= definition.target }
            AchievementView(definition, progress, unlockedAt)
        }
    }
}
