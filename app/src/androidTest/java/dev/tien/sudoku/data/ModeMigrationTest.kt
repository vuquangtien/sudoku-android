package dev.tien.sudoku.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tien.sudoku.data.room.SudokuDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModeMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        SudokuDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    fun v1DataMigratesAndDefaultsToClassicWithoutLoss() {
        val dbName = "mode-migration-v1-v2"
        helper.createDatabase(dbName, 1).apply {
            execSQL("""INSERT INTO active_game VALUES ('legacy-session','p','EASY',NULL,'0','0','0','000','2','VALUE',1200,1,0,'PAUSED',10,20,1,3)""")
            execSQL("""INSERT INTO game_history VALUES ('legacy-result','p','EASY','COMPLETED',900,0,0,50)""")
            close()
        }
        val migrated = helper.runMigrationsAndValidate(
            dbName,
            3,
            true,
            SudokuDatabase.MIGRATION_1_2,
            SudokuDatabase.MIGRATION_2_3,
        )
        migrated.query("SELECT sessionId, modeId, elapsedActiveMillis FROM active_game").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals("legacy-session", cursor.getString(0))
            assertEquals("CLASSIC", cursor.getString(1))
            assertEquals(1_200L, cursor.getLong(2))
        }
        migrated.query("SELECT sessionId, modeId, score, scoreCalculated FROM game_history").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals("legacy-result", cursor.getString(0))
            assertEquals("CLASSIC", cursor.getString(1))
            assertEquals(0, cursor.getInt(2))
            assertEquals(0, cursor.getInt(3)) // Historical zero is unknown, not a calculated score.
        }
        migrated.query("SELECT redoHistory FROM active_game WHERE sessionId = 'legacy-session'").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals("", cursor.getString(0))
        }
        migrated.close()
    }

    @Test
    fun v2ToV3PreservesExistingScoreButMarksItUncalculatedAndAddsEmptyRedo() {
        val dbName = "mode-migration-v2-v3"
        helper.createDatabase(dbName, 2).apply {
            execSQL("INSERT INTO active_game (sessionId,puzzleIdentity,difficulty,seed,givens,solution,currentBoard,noteMasks,selectedCell,inputMode,elapsedActiveMillis,mistakeCount,hintCount,gameStatus,createdAtEpochMillis,updatedAtEpochMillis,snapshotSchemaVersion,revision,modeId,dailyUtcDate,timeLimitMillis,mistakeLimit) VALUES ('legacy-active','p','EASY',NULL,'0','0','0','000',NULL,'VALUE',1200,1,0,'PAUSED',10,20,1,3,'CLASSIC',NULL,NULL,NULL)")
            execSQL("INSERT INTO game_history (sessionId,puzzleIdentity,difficulty,status,elapsedActiveMillis,mistakeCount,hintCount,completedAtEpochMillis,modeId,score) VALUES ('legacy-v2','p','MEDIUM','COMPLETED',1200,0,0,99,'TIME_ATTACK',0)")
            close()
        }
        val migrated = helper.runMigrationsAndValidate(dbName, 3, true, SudokuDatabase.MIGRATION_2_3)
        migrated.query("SELECT modeId, score, scoreCalculated FROM game_history WHERE sessionId='legacy-v2'").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals("TIME_ATTACK", cursor.getString(0))
            assertEquals(0, cursor.getInt(1))
            assertEquals(0, cursor.getInt(2))
        }
        migrated.query("SELECT sessionId, redoHistory FROM active_game").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals("legacy-active", cursor.getString(0))
            assertEquals("", cursor.getString(1))
        }
        migrated.close()
    }

    @Test
    fun v3ToV4PreservesExistingRowsAndDoesNotInventTerminalAttemptsOrRewards() {
        val dbName = "progression-migration-v3-v4"
        helper.createDatabase(dbName, 3).apply {
            execSQL("INSERT INTO active_game (sessionId,puzzleIdentity,difficulty,seed,givens,solution,currentBoard,noteMasks,selectedCell,inputMode,elapsedActiveMillis,mistakeCount,hintCount,gameStatus,createdAtEpochMillis,updatedAtEpochMillis,snapshotSchemaVersion,revision,modeId,dailyUtcDate,timeLimitMillis,mistakeLimit,redoHistory) VALUES ('active-v3','p','MEDIUM',7,'0','0','0','000',NULL,'VALUE',1200,1,2,'PAUSED',10,20,1,3,'DAILY_CHALLENGE','2026-12-17',NULL,NULL,'')")
            execSQL("INSERT INTO active_game_undo VALUES ('active-v3',0,'0','000',NULL,'VALUE')")
            execSQL("INSERT INTO game_history (sessionId,puzzleIdentity,difficulty,status,elapsedActiveMillis,mistakeCount,hintCount,completedAtEpochMillis,modeId,score,scoreCalculated) VALUES ('old-result','p','EASY','COMPLETED',900,0,0,50,'CLASSIC',0,0)")
            close()
        }
        val migrated = helper.runMigrationsAndValidate(dbName, 4, true, SudokuDatabase.MIGRATION_3_4)
        migrated.query("SELECT sessionId, status, modeId, difficulty, dailyUtcDate, elapsedActiveMillis FROM game_attempt").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals("active-v3", cursor.getString(0))
            assertEquals("IN_PROGRESS", cursor.getString(1))
            assertEquals("DAILY_CHALLENGE", cursor.getString(2))
            assertEquals("MEDIUM", cursor.getString(3))
            assertEquals("2026-12-17", cursor.getString(4))
            assertEquals(1_200L, cursor.getLong(5))
            check(!cursor.moveToNext())
        }
        migrated.query("SELECT xpAwarded, dailyBonusXp FROM game_history WHERE sessionId='old-result'").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
            assertEquals(0, cursor.getInt(1))
        }
        migrated.query("SELECT sessionId, stepIndex FROM active_game_undo").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals("active-v3", cursor.getString(0))
            assertEquals(0, cursor.getInt(1))
        }
        migrated.query("SELECT totalXp FROM player_profile WHERE profileId=1").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals(0L, cursor.getLong(0))
        }
        migrated.query("SELECT COUNT(*) FROM achievement_progress").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        migrated.close()
    }

    @Test
    fun fullV1ToV4ChainKeepsLegacyHistoryOutsideTrackedWinRateLedger() {
        val dbName = "progression-migration-v1-v4"
        helper.createDatabase(dbName, 1).apply {
            execSQL("INSERT INTO active_game VALUES ('active-v1','p','EASY',NULL,'0','0','0','000',2,'VALUE',600,0,0,'PAUSED',100,200,1,1)")
            execSQL("INSERT INTO game_history VALUES ('history-v1','p','HARD','COMPLETED',900,0,0,300)")
            close()
        }
        val migrated = helper.runMigrationsAndValidate(
            dbName, 4, true,
            SudokuDatabase.MIGRATION_1_2,
            SudokuDatabase.MIGRATION_2_3,
            SudokuDatabase.MIGRATION_3_4,
        )
        migrated.query("SELECT COUNT(*) FROM game_attempt").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
        migrated.query("SELECT sessionId, status FROM game_attempt").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals("active-v1", cursor.getString(0))
            assertEquals("IN_PROGRESS", cursor.getString(1))
        }
        migrated.query("SELECT COUNT(*) FROM game_history").use { cursor ->
            check(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
        migrated.close()
    }
}
