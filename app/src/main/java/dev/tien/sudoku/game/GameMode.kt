package dev.tien.sudoku.game

import dev.tien.sudoku.engine.model.SudokuDifficulty
import java.time.LocalDate
import java.time.ZoneOffset

/** Shared rules/configuration for all game modes. Null options mean the rule does not apply. */
enum class GameModeId { CLASSIC, DAILY_CHALLENGE, TIME_ATTACK, ZEN, SURVIVAL, TRAINING }

enum class GameFailureReason { TIME_EXPIRED, MISTAKE_LIMIT_REACHED }

data class GameModeConfig(
    val mode: GameModeId = GameModeId.CLASSIC,
    val difficulty: SudokuDifficulty = SudokuDifficulty.EASY,
    val dailyUtcDate: String? = null,
    val timeLimitMillis: Long? = null,
    val mistakeLimit: Int? = null,
) {
    init {
        require((mode == GameModeId.DAILY_CHALLENGE) == (dailyUtcDate != null))
        require(dailyUtcDate == null || runCatching { LocalDate.parse(dailyUtcDate) }.isSuccess)
        require((mode == GameModeId.TIME_ATTACK) == (timeLimitMillis != null))
        require(timeLimitMillis == null || timeLimitMillis > 0L)
        require((mode == GameModeId.SURVIVAL) == (mistakeLimit != null))
        require(mistakeLimit == null || mistakeLimit > 0)
    }

    companion object {
        fun classic(difficulty: SudokuDifficulty) = GameModeConfig(difficulty = difficulty)
        fun daily(difficulty: SudokuDifficulty, utcDate: LocalDate) = GameModeConfig(
            mode = GameModeId.DAILY_CHALLENGE, difficulty = difficulty, dailyUtcDate = utcDate.toString(),
        )
        fun timeAttack(difficulty: SudokuDifficulty, limitMillis: Long) = GameModeConfig(
            mode = GameModeId.TIME_ATTACK, difficulty = difficulty, timeLimitMillis = limitMillis,
        )
        fun survival(difficulty: SudokuDifficulty, mistakes: Int) = GameModeConfig(
            mode = GameModeId.SURVIVAL, difficulty = difficulty, mistakeLimit = mistakes,
        )
    }
}

/** Stable seed for a given UTC date/difficulty/generator version; independent of device locale. */
fun dailyChallengeSeed(utcDate: LocalDate, difficulty: SudokuDifficulty, generatorVersion: Int = 1): Long {
    require(generatorVersion > 0)
    val text = "sudoku-daily-v$generatorVersion:${utcDate}:$difficulty"
    var hash = -0x340d631b7bdddcdbL
    text.toByteArray(Charsets.UTF_8).forEach { byte ->
        hash = hash xor (byte.toLong() and 0xffL)
        hash *= 0x100000001b3L
    }
    return hash
}

fun currentUtcChallengeDate(): LocalDate = LocalDate.now(ZoneOffset.UTC)

val GameModeId.displayName: String
    get() = when (this) {
        GameModeId.CLASSIC -> "Classic"
        GameModeId.DAILY_CHALLENGE -> "Daily Challenge"
        GameModeId.TIME_ATTACK -> "Time Attack"
        GameModeId.ZEN -> "Zen"
        GameModeId.SURVIVAL -> "Survival"
        GameModeId.TRAINING -> "Training"
    }

/** Small, explainable bonus/penalty model used only for successful mode results. */
object GameModeScoring {
    fun score(session: GameSession): Int {
        if (session.status != GameSessionStatus.COMPLETED) return 0
        val base = when (session.assessedDifficulty) {
            SudokuDifficulty.EASY -> 1_000
            SudokuDifficulty.MEDIUM -> 1_500
            SudokuDifficulty.HARD -> 2_000
        }
        val penalties = session.mistakeCount * 50 + session.hintCount * 100
        val bonus = when (session.modeConfig.mode) {
            GameModeId.CLASSIC, GameModeId.ZEN -> 0
            GameModeId.DAILY_CHALLENGE -> 250
            GameModeId.TRAINING -> 50
            GameModeId.SURVIVAL -> 100
            GameModeId.TIME_ATTACK -> {
                val remaining = (session.modeConfig.timeLimitMillis!! - session.elapsedBeforeCurrentRunMillis).coerceAtLeast(0L)
                (remaining / 1_000L * 10L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            }
        }
        return (base - penalties + bonus).coerceAtLeast(0)
    }
}
