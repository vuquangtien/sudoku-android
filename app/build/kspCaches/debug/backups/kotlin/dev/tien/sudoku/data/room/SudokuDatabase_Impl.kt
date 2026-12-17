package dev.tien.sudoku.`data`.room

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class SudokuDatabase_Impl : SudokuDatabase() {
  private val _activeGameDao: Lazy<ActiveGameDao> = lazy {
    ActiveGameDao_Impl(this)
  }

  private val _activeGameUndoDao: Lazy<ActiveGameUndoDao> = lazy {
    ActiveGameUndoDao_Impl(this)
  }

  private val _gameHistoryDao: Lazy<GameHistoryDao> = lazy {
    GameHistoryDao_Impl(this)
  }

  private val _gameAttemptDao: Lazy<GameAttemptDao> = lazy {
    GameAttemptDao_Impl(this)
  }

  private val _playerProfileDao: Lazy<PlayerProfileDao> = lazy {
    PlayerProfileDao_Impl(this)
  }

  private val _achievementProgressDao: Lazy<AchievementProgressDao> = lazy {
    AchievementProgressDao_Impl(this)
  }

  private val _dailyCompletionDao: Lazy<DailyCompletionDao> = lazy {
    DailyCompletionDao_Impl(this)
  }

  private val _tutorialProgressDao: Lazy<TutorialProgressDao> = lazy {
    TutorialProgressDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(4, "60a12c3f4297ad48237d137a97683c06", "0944d2fa16af0fc95b6cf7a4d85d1f17") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `active_game` (`sessionId` TEXT NOT NULL, `puzzleIdentity` TEXT NOT NULL, `difficulty` TEXT NOT NULL, `seed` INTEGER, `givens` TEXT NOT NULL, `solution` TEXT NOT NULL, `currentBoard` TEXT NOT NULL, `noteMasks` TEXT NOT NULL, `selectedCell` INTEGER, `inputMode` TEXT NOT NULL, `elapsedActiveMillis` INTEGER NOT NULL, `mistakeCount` INTEGER NOT NULL, `hintCount` INTEGER NOT NULL, `gameStatus` TEXT NOT NULL, `createdAtEpochMillis` INTEGER NOT NULL, `updatedAtEpochMillis` INTEGER NOT NULL, `snapshotSchemaVersion` INTEGER NOT NULL, `revision` INTEGER NOT NULL, `modeId` TEXT NOT NULL DEFAULT 'CLASSIC', `dailyUtcDate` TEXT, `timeLimitMillis` INTEGER, `mistakeLimit` INTEGER, `redoHistory` TEXT NOT NULL DEFAULT '', PRIMARY KEY(`sessionId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `active_game_undo` (`sessionId` TEXT NOT NULL, `stepIndex` INTEGER NOT NULL, `board` TEXT NOT NULL, `noteMasks` TEXT NOT NULL, `selectedCell` INTEGER, `inputMode` TEXT NOT NULL, PRIMARY KEY(`sessionId`, `stepIndex`), FOREIGN KEY(`sessionId`) REFERENCES `active_game`(`sessionId`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_active_game_undo_sessionId` ON `active_game_undo` (`sessionId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `game_history` (`sessionId` TEXT NOT NULL, `puzzleIdentity` TEXT NOT NULL, `difficulty` TEXT NOT NULL, `status` TEXT NOT NULL, `elapsedActiveMillis` INTEGER NOT NULL, `mistakeCount` INTEGER NOT NULL, `hintCount` INTEGER NOT NULL, `completedAtEpochMillis` INTEGER NOT NULL, `modeId` TEXT NOT NULL DEFAULT 'CLASSIC', `score` INTEGER NOT NULL DEFAULT 0, `scoreCalculated` INTEGER NOT NULL DEFAULT 0, `xpAwarded` INTEGER NOT NULL DEFAULT 0, `dailyBonusXp` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`sessionId`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_game_history_completedAtEpochMillis` ON `game_history` (`completedAtEpochMillis`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `game_attempt` (`sessionId` TEXT NOT NULL, `modeId` TEXT NOT NULL, `difficulty` TEXT NOT NULL, `status` TEXT NOT NULL, `startedAtEpochMillis` INTEGER NOT NULL, `endedAtEpochMillis` INTEGER, `elapsedActiveMillis` INTEGER NOT NULL, `mistakeCount` INTEGER NOT NULL, `hintCount` INTEGER NOT NULL, `dailyUtcDate` TEXT, PRIMARY KEY(`sessionId`))")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_game_attempt_startedAtEpochMillis` ON `game_attempt` (`startedAtEpochMillis`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_game_attempt_status` ON `game_attempt` (`status`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_game_attempt_modeId_difficulty` ON `game_attempt` (`modeId`, `difficulty`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `player_profile` (`profileId` INTEGER NOT NULL, `totalXp` INTEGER NOT NULL, `updatedAtEpochMillis` INTEGER NOT NULL, PRIMARY KEY(`profileId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `achievement_progress` (`achievementId` TEXT NOT NULL, `progress` INTEGER NOT NULL, `unlockedAtEpochMillis` INTEGER, `updatedAtEpochMillis` INTEGER NOT NULL, PRIMARY KEY(`achievementId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `daily_completion` (`utcDate` TEXT NOT NULL, `difficulty` TEXT NOT NULL, `sessionId` TEXT NOT NULL, `elapsedActiveMillis` INTEGER NOT NULL, `mistakeCount` INTEGER NOT NULL, `hintCount` INTEGER NOT NULL, `completedAtEpochMillis` INTEGER NOT NULL, `dailyBonusXp` INTEGER NOT NULL, PRIMARY KEY(`utcDate`, `difficulty`))")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_daily_completion_sessionId` ON `daily_completion` (`sessionId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `tutorial_progress` (`tutorialId` TEXT NOT NULL, `completedCheckpoints` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL, `updatedAtEpochMillis` INTEGER NOT NULL, PRIMARY KEY(`tutorialId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '60a12c3f4297ad48237d137a97683c06')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `active_game`")
        connection.execSQL("DROP TABLE IF EXISTS `active_game_undo`")
        connection.execSQL("DROP TABLE IF EXISTS `game_history`")
        connection.execSQL("DROP TABLE IF EXISTS `game_attempt`")
        connection.execSQL("DROP TABLE IF EXISTS `player_profile`")
        connection.execSQL("DROP TABLE IF EXISTS `achievement_progress`")
        connection.execSQL("DROP TABLE IF EXISTS `daily_completion`")
        connection.execSQL("DROP TABLE IF EXISTS `tutorial_progress`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        connection.execSQL("PRAGMA foreign_keys = ON")
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection): RoomOpenDelegate.ValidationResult {
        val _columnsActiveGame: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsActiveGame.put("sessionId", TableInfo.Column("sessionId", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("puzzleIdentity", TableInfo.Column("puzzleIdentity", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("difficulty", TableInfo.Column("difficulty", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("seed", TableInfo.Column("seed", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("givens", TableInfo.Column("givens", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("solution", TableInfo.Column("solution", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("currentBoard", TableInfo.Column("currentBoard", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("noteMasks", TableInfo.Column("noteMasks", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("selectedCell", TableInfo.Column("selectedCell", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("inputMode", TableInfo.Column("inputMode", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("elapsedActiveMillis", TableInfo.Column("elapsedActiveMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("mistakeCount", TableInfo.Column("mistakeCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("hintCount", TableInfo.Column("hintCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("gameStatus", TableInfo.Column("gameStatus", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("createdAtEpochMillis", TableInfo.Column("createdAtEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("updatedAtEpochMillis", TableInfo.Column("updatedAtEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("snapshotSchemaVersion", TableInfo.Column("snapshotSchemaVersion", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("revision", TableInfo.Column("revision", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("modeId", TableInfo.Column("modeId", "TEXT", true, 0, "'CLASSIC'", TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("dailyUtcDate", TableInfo.Column("dailyUtcDate", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("timeLimitMillis", TableInfo.Column("timeLimitMillis", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("mistakeLimit", TableInfo.Column("mistakeLimit", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGame.put("redoHistory", TableInfo.Column("redoHistory", "TEXT", true, 0, "''", TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysActiveGame: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesActiveGame: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoActiveGame: TableInfo = TableInfo("active_game", _columnsActiveGame, _foreignKeysActiveGame, _indicesActiveGame)
        val _existingActiveGame: TableInfo = read(connection, "active_game")
        if (!_infoActiveGame.equals(_existingActiveGame)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |active_game(dev.tien.sudoku.data.room.ActiveGameEntity).
              | Expected:
              |""".trimMargin() + _infoActiveGame + """
              |
              | Found:
              |""".trimMargin() + _existingActiveGame)
        }
        val _columnsActiveGameUndo: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsActiveGameUndo.put("sessionId", TableInfo.Column("sessionId", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGameUndo.put("stepIndex", TableInfo.Column("stepIndex", "INTEGER", true, 2, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGameUndo.put("board", TableInfo.Column("board", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGameUndo.put("noteMasks", TableInfo.Column("noteMasks", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGameUndo.put("selectedCell", TableInfo.Column("selectedCell", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsActiveGameUndo.put("inputMode", TableInfo.Column("inputMode", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysActiveGameUndo: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysActiveGameUndo.add(TableInfo.ForeignKey("active_game", "CASCADE", "NO ACTION", listOf("sessionId"), listOf("sessionId")))
        val _indicesActiveGameUndo: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesActiveGameUndo.add(TableInfo.Index("index_active_game_undo_sessionId", false, listOf("sessionId"), listOf("ASC")))
        val _infoActiveGameUndo: TableInfo = TableInfo("active_game_undo", _columnsActiveGameUndo, _foreignKeysActiveGameUndo, _indicesActiveGameUndo)
        val _existingActiveGameUndo: TableInfo = read(connection, "active_game_undo")
        if (!_infoActiveGameUndo.equals(_existingActiveGameUndo)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |active_game_undo(dev.tien.sudoku.data.room.ActiveGameUndoEntity).
              | Expected:
              |""".trimMargin() + _infoActiveGameUndo + """
              |
              | Found:
              |""".trimMargin() + _existingActiveGameUndo)
        }
        val _columnsGameHistory: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsGameHistory.put("sessionId", TableInfo.Column("sessionId", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameHistory.put("puzzleIdentity", TableInfo.Column("puzzleIdentity", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameHistory.put("difficulty", TableInfo.Column("difficulty", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameHistory.put("status", TableInfo.Column("status", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameHistory.put("elapsedActiveMillis", TableInfo.Column("elapsedActiveMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameHistory.put("mistakeCount", TableInfo.Column("mistakeCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameHistory.put("hintCount", TableInfo.Column("hintCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameHistory.put("completedAtEpochMillis", TableInfo.Column("completedAtEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameHistory.put("modeId", TableInfo.Column("modeId", "TEXT", true, 0, "'CLASSIC'", TableInfo.CREATED_FROM_ENTITY))
        _columnsGameHistory.put("score", TableInfo.Column("score", "INTEGER", true, 0, "0", TableInfo.CREATED_FROM_ENTITY))
        _columnsGameHistory.put("scoreCalculated", TableInfo.Column("scoreCalculated", "INTEGER", true, 0, "0", TableInfo.CREATED_FROM_ENTITY))
        _columnsGameHistory.put("xpAwarded", TableInfo.Column("xpAwarded", "INTEGER", true, 0, "0", TableInfo.CREATED_FROM_ENTITY))
        _columnsGameHistory.put("dailyBonusXp", TableInfo.Column("dailyBonusXp", "INTEGER", true, 0, "0", TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysGameHistory: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesGameHistory: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesGameHistory.add(TableInfo.Index("index_game_history_completedAtEpochMillis", false, listOf("completedAtEpochMillis"), listOf("ASC")))
        val _infoGameHistory: TableInfo = TableInfo("game_history", _columnsGameHistory, _foreignKeysGameHistory, _indicesGameHistory)
        val _existingGameHistory: TableInfo = read(connection, "game_history")
        if (!_infoGameHistory.equals(_existingGameHistory)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |game_history(dev.tien.sudoku.data.room.GameHistoryEntity).
              | Expected:
              |""".trimMargin() + _infoGameHistory + """
              |
              | Found:
              |""".trimMargin() + _existingGameHistory)
        }
        val _columnsGameAttempt: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsGameAttempt.put("sessionId", TableInfo.Column("sessionId", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameAttempt.put("modeId", TableInfo.Column("modeId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameAttempt.put("difficulty", TableInfo.Column("difficulty", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameAttempt.put("status", TableInfo.Column("status", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameAttempt.put("startedAtEpochMillis", TableInfo.Column("startedAtEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameAttempt.put("endedAtEpochMillis", TableInfo.Column("endedAtEpochMillis", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameAttempt.put("elapsedActiveMillis", TableInfo.Column("elapsedActiveMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameAttempt.put("mistakeCount", TableInfo.Column("mistakeCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameAttempt.put("hintCount", TableInfo.Column("hintCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsGameAttempt.put("dailyUtcDate", TableInfo.Column("dailyUtcDate", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysGameAttempt: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesGameAttempt: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesGameAttempt.add(TableInfo.Index("index_game_attempt_startedAtEpochMillis", false, listOf("startedAtEpochMillis"), listOf("ASC")))
        _indicesGameAttempt.add(TableInfo.Index("index_game_attempt_status", false, listOf("status"), listOf("ASC")))
        _indicesGameAttempt.add(TableInfo.Index("index_game_attempt_modeId_difficulty", false, listOf("modeId", "difficulty"), listOf("ASC", "ASC")))
        val _infoGameAttempt: TableInfo = TableInfo("game_attempt", _columnsGameAttempt, _foreignKeysGameAttempt, _indicesGameAttempt)
        val _existingGameAttempt: TableInfo = read(connection, "game_attempt")
        if (!_infoGameAttempt.equals(_existingGameAttempt)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |game_attempt(dev.tien.sudoku.data.room.GameAttemptEntity).
              | Expected:
              |""".trimMargin() + _infoGameAttempt + """
              |
              | Found:
              |""".trimMargin() + _existingGameAttempt)
        }
        val _columnsPlayerProfile: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsPlayerProfile.put("profileId", TableInfo.Column("profileId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPlayerProfile.put("totalXp", TableInfo.Column("totalXp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPlayerProfile.put("updatedAtEpochMillis", TableInfo.Column("updatedAtEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysPlayerProfile: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesPlayerProfile: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoPlayerProfile: TableInfo = TableInfo("player_profile", _columnsPlayerProfile, _foreignKeysPlayerProfile, _indicesPlayerProfile)
        val _existingPlayerProfile: TableInfo = read(connection, "player_profile")
        if (!_infoPlayerProfile.equals(_existingPlayerProfile)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |player_profile(dev.tien.sudoku.data.room.PlayerProfileEntity).
              | Expected:
              |""".trimMargin() + _infoPlayerProfile + """
              |
              | Found:
              |""".trimMargin() + _existingPlayerProfile)
        }
        val _columnsAchievementProgress: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAchievementProgress.put("achievementId", TableInfo.Column("achievementId", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAchievementProgress.put("progress", TableInfo.Column("progress", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAchievementProgress.put("unlockedAtEpochMillis", TableInfo.Column("unlockedAtEpochMillis", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAchievementProgress.put("updatedAtEpochMillis", TableInfo.Column("updatedAtEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAchievementProgress: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAchievementProgress: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoAchievementProgress: TableInfo = TableInfo("achievement_progress", _columnsAchievementProgress, _foreignKeysAchievementProgress, _indicesAchievementProgress)
        val _existingAchievementProgress: TableInfo = read(connection, "achievement_progress")
        if (!_infoAchievementProgress.equals(_existingAchievementProgress)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |achievement_progress(dev.tien.sudoku.data.room.AchievementProgressEntity).
              | Expected:
              |""".trimMargin() + _infoAchievementProgress + """
              |
              | Found:
              |""".trimMargin() + _existingAchievementProgress)
        }
        val _columnsDailyCompletion: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsDailyCompletion.put("utcDate", TableInfo.Column("utcDate", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDailyCompletion.put("difficulty", TableInfo.Column("difficulty", "TEXT", true, 2, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDailyCompletion.put("sessionId", TableInfo.Column("sessionId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDailyCompletion.put("elapsedActiveMillis", TableInfo.Column("elapsedActiveMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDailyCompletion.put("mistakeCount", TableInfo.Column("mistakeCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDailyCompletion.put("hintCount", TableInfo.Column("hintCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDailyCompletion.put("completedAtEpochMillis", TableInfo.Column("completedAtEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsDailyCompletion.put("dailyBonusXp", TableInfo.Column("dailyBonusXp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysDailyCompletion: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesDailyCompletion: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesDailyCompletion.add(TableInfo.Index("index_daily_completion_sessionId", true, listOf("sessionId"), listOf("ASC")))
        val _infoDailyCompletion: TableInfo = TableInfo("daily_completion", _columnsDailyCompletion, _foreignKeysDailyCompletion, _indicesDailyCompletion)
        val _existingDailyCompletion: TableInfo = read(connection, "daily_completion")
        if (!_infoDailyCompletion.equals(_existingDailyCompletion)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |daily_completion(dev.tien.sudoku.data.room.DailyCompletionEntity).
              | Expected:
              |""".trimMargin() + _infoDailyCompletion + """
              |
              | Found:
              |""".trimMargin() + _existingDailyCompletion)
        }
        val _columnsTutorialProgress: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsTutorialProgress.put("tutorialId", TableInfo.Column("tutorialId", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTutorialProgress.put("completedCheckpoints", TableInfo.Column("completedCheckpoints", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTutorialProgress.put("isCompleted", TableInfo.Column("isCompleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTutorialProgress.put("updatedAtEpochMillis", TableInfo.Column("updatedAtEpochMillis", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysTutorialProgress: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesTutorialProgress: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoTutorialProgress: TableInfo = TableInfo("tutorial_progress", _columnsTutorialProgress, _foreignKeysTutorialProgress, _indicesTutorialProgress)
        val _existingTutorialProgress: TableInfo = read(connection, "tutorial_progress")
        if (!_infoTutorialProgress.equals(_existingTutorialProgress)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |tutorial_progress(dev.tien.sudoku.data.room.TutorialProgressEntity).
              | Expected:
              |""".trimMargin() + _infoTutorialProgress + """
              |
              | Found:
              |""".trimMargin() + _existingTutorialProgress)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "active_game", "active_game_undo", "game_history", "game_attempt", "player_profile", "achievement_progress", "daily_completion", "tutorial_progress")
  }

  public override fun clearAllTables() {
    super.performClear(true, "active_game", "active_game_undo", "game_history", "game_attempt", "player_profile", "achievement_progress", "daily_completion", "tutorial_progress")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(ActiveGameDao::class, ActiveGameDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(ActiveGameUndoDao::class, ActiveGameUndoDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(GameHistoryDao::class, GameHistoryDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(GameAttemptDao::class, GameAttemptDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(PlayerProfileDao::class, PlayerProfileDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(AchievementProgressDao::class, AchievementProgressDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(DailyCompletionDao::class, DailyCompletionDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(TutorialProgressDao::class, TutorialProgressDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>): List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun activeGameDao(): ActiveGameDao = _activeGameDao.value

  public override fun activeGameUndoDao(): ActiveGameUndoDao = _activeGameUndoDao.value

  public override fun gameHistoryDao(): GameHistoryDao = _gameHistoryDao.value

  public override fun gameAttemptDao(): GameAttemptDao = _gameAttemptDao.value

  public override fun playerProfileDao(): PlayerProfileDao = _playerProfileDao.value

  public override fun achievementProgressDao(): AchievementProgressDao = _achievementProgressDao.value

  public override fun dailyCompletionDao(): DailyCompletionDao = _dailyCompletionDao.value

  public override fun tutorialProgressDao(): TutorialProgressDao = _tutorialProgressDao.value
}
