package dev.tien.sudoku.data.room

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ActiveGameEntity::class, ActiveGameUndoEntity::class, GameHistoryEntity::class,
        GameAttemptEntity::class, PlayerProfileEntity::class, AchievementProgressEntity::class,
        DailyCompletionEntity::class, TutorialProgressEntity::class,
    ],
    version = SudokuDatabase.VERSION,
    exportSchema = true,
)
abstract class SudokuDatabase : RoomDatabase() {
    abstract fun activeGameDao(): ActiveGameDao
    abstract fun activeGameUndoDao(): ActiveGameUndoDao
    abstract fun gameHistoryDao(): GameHistoryDao
    abstract fun gameAttemptDao(): GameAttemptDao
    abstract fun playerProfileDao(): PlayerProfileDao
    abstract fun achievementProgressDao(): AchievementProgressDao
    abstract fun dailyCompletionDao(): DailyCompletionDao
    abstract fun tutorialProgressDao(): TutorialProgressDao

    companion object {
    const val VERSION = 4

    /** Existing v1 games and results remain intact and are explicitly classified as Classic. */
    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE active_game ADD COLUMN modeId TEXT NOT NULL DEFAULT 'CLASSIC'")
            db.execSQL("ALTER TABLE active_game ADD COLUMN dailyUtcDate TEXT")
            db.execSQL("ALTER TABLE active_game ADD COLUMN timeLimitMillis INTEGER")
            db.execSQL("ALTER TABLE active_game ADD COLUMN mistakeLimit INTEGER")
            db.execSQL("ALTER TABLE game_history ADD COLUMN modeId TEXT NOT NULL DEFAULT 'CLASSIC'")
            db.execSQL("ALTER TABLE game_history ADD COLUMN score INTEGER NOT NULL DEFAULT 0")
        }
    }

    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE active_game ADD COLUMN redoHistory TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE game_history ADD COLUMN scoreCalculated INTEGER NOT NULL DEFAULT 0")
        }
    }

    /** Adds only forward-looking attempts; terminal v3 history is intentionally not backfilled. */
    val MIGRATION_3_4: Migration = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE game_history ADD COLUMN xpAwarded INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE game_history ADD COLUMN dailyBonusXp INTEGER NOT NULL DEFAULT 0")
            db.execSQL("""CREATE TABLE IF NOT EXISTS game_attempt (
                sessionId TEXT NOT NULL PRIMARY KEY,
                modeId TEXT NOT NULL,
                difficulty TEXT NOT NULL,
                status TEXT NOT NULL,
                startedAtEpochMillis INTEGER NOT NULL,
                endedAtEpochMillis INTEGER,
                elapsedActiveMillis INTEGER NOT NULL,
                mistakeCount INTEGER NOT NULL,
                hintCount INTEGER NOT NULL,
                dailyUtcDate TEXT
            )""".trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS index_game_attempt_startedAtEpochMillis ON game_attempt(startedAtEpochMillis)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_game_attempt_status ON game_attempt(status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_game_attempt_modeId_difficulty ON game_attempt(modeId, difficulty)")
            db.execSQL("""INSERT OR IGNORE INTO game_attempt(
                sessionId, modeId, difficulty, status, startedAtEpochMillis, endedAtEpochMillis,
                elapsedActiveMillis, mistakeCount, hintCount, dailyUtcDate
            ) SELECT sessionId, modeId, difficulty, 'IN_PROGRESS', createdAtEpochMillis, NULL,
                elapsedActiveMillis, mistakeCount, hintCount, dailyUtcDate FROM active_game""".trimIndent())

            db.execSQL("""CREATE TABLE IF NOT EXISTS player_profile (
                profileId INTEGER NOT NULL PRIMARY KEY,
                totalXp INTEGER NOT NULL,
                updatedAtEpochMillis INTEGER NOT NULL
            )""".trimIndent())
            db.execSQL("INSERT OR IGNORE INTO player_profile(profileId, totalXp, updatedAtEpochMillis) VALUES (1, 0, 0)")

            db.execSQL("""CREATE TABLE IF NOT EXISTS achievement_progress (
                achievementId TEXT NOT NULL PRIMARY KEY,
                progress INTEGER NOT NULL,
                unlockedAtEpochMillis INTEGER,
                updatedAtEpochMillis INTEGER NOT NULL
            )""".trimIndent())

            db.execSQL("""CREATE TABLE IF NOT EXISTS daily_completion (
                utcDate TEXT NOT NULL,
                difficulty TEXT NOT NULL,
                sessionId TEXT NOT NULL,
                elapsedActiveMillis INTEGER NOT NULL,
                mistakeCount INTEGER NOT NULL,
                hintCount INTEGER NOT NULL,
                completedAtEpochMillis INTEGER NOT NULL,
                dailyBonusXp INTEGER NOT NULL,
                PRIMARY KEY(utcDate, difficulty)
            )""".trimIndent())
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_daily_completion_sessionId ON daily_completion(sessionId)")

            db.execSQL("""CREATE TABLE IF NOT EXISTS tutorial_progress (
                tutorialId TEXT NOT NULL PRIMARY KEY,
                completedCheckpoints INTEGER NOT NULL,
                isCompleted INTEGER NOT NULL,
                updatedAtEpochMillis INTEGER NOT NULL
            )""".trimIndent())
        }
    }
    }
}
