package dev.tien.sudoku.`data`.room

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Double
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class GameHistoryDao_Impl(
  __db: RoomDatabase,
) : GameHistoryDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfGameHistoryEntity: EntityInsertAdapter<GameHistoryEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfGameHistoryEntity = object : EntityInsertAdapter<GameHistoryEntity>() {
      protected override fun createQuery(): String = "INSERT OR IGNORE INTO `game_history` (`sessionId`,`puzzleIdentity`,`difficulty`,`status`,`elapsedActiveMillis`,`mistakeCount`,`hintCount`,`completedAtEpochMillis`,`modeId`,`score`,`scoreCalculated`,`xpAwarded`,`dailyBonusXp`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: GameHistoryEntity) {
        statement.bindText(1, entity.sessionId)
        statement.bindText(2, entity.puzzleIdentity)
        statement.bindText(3, entity.difficulty)
        statement.bindText(4, entity.status)
        statement.bindLong(5, entity.elapsedActiveMillis)
        statement.bindLong(6, entity.mistakeCount.toLong())
        statement.bindLong(7, entity.hintCount.toLong())
        statement.bindLong(8, entity.completedAtEpochMillis)
        statement.bindText(9, entity.modeId)
        statement.bindLong(10, entity.score.toLong())
        val _tmp: Int = if (entity.scoreCalculated) 1 else 0
        statement.bindLong(11, _tmp.toLong())
        statement.bindLong(12, entity.xpAwarded.toLong())
        statement.bindLong(13, entity.dailyBonusXp.toLong())
      }
    }
  }

  public override suspend fun insertIfAbsent(entity: GameHistoryEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfGameHistoryEntity.insertAndReturnId(_connection, entity)
    _result
  }

  public override fun observeAll(): Flow<List<GameHistoryEntity>> {
    val _sql: String = "SELECT * FROM game_history ORDER BY completedAtEpochMillis DESC, sessionId DESC"
    return createFlow(__db, false, arrayOf("game_history")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfPuzzleIdentity: Int = getColumnIndexOrThrow(_stmt, "puzzleIdentity")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfElapsedActiveMillis: Int = getColumnIndexOrThrow(_stmt, "elapsedActiveMillis")
        val _columnIndexOfMistakeCount: Int = getColumnIndexOrThrow(_stmt, "mistakeCount")
        val _columnIndexOfHintCount: Int = getColumnIndexOrThrow(_stmt, "hintCount")
        val _columnIndexOfCompletedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "completedAtEpochMillis")
        val _columnIndexOfModeId: Int = getColumnIndexOrThrow(_stmt, "modeId")
        val _columnIndexOfScore: Int = getColumnIndexOrThrow(_stmt, "score")
        val _columnIndexOfScoreCalculated: Int = getColumnIndexOrThrow(_stmt, "scoreCalculated")
        val _columnIndexOfXpAwarded: Int = getColumnIndexOrThrow(_stmt, "xpAwarded")
        val _columnIndexOfDailyBonusXp: Int = getColumnIndexOrThrow(_stmt, "dailyBonusXp")
        val _result: MutableList<GameHistoryEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: GameHistoryEntity
          val _tmpSessionId: String
          _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          val _tmpPuzzleIdentity: String
          _tmpPuzzleIdentity = _stmt.getText(_columnIndexOfPuzzleIdentity)
          val _tmpDifficulty: String
          _tmpDifficulty = _stmt.getText(_columnIndexOfDifficulty)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpElapsedActiveMillis: Long
          _tmpElapsedActiveMillis = _stmt.getLong(_columnIndexOfElapsedActiveMillis)
          val _tmpMistakeCount: Int
          _tmpMistakeCount = _stmt.getLong(_columnIndexOfMistakeCount).toInt()
          val _tmpHintCount: Int
          _tmpHintCount = _stmt.getLong(_columnIndexOfHintCount).toInt()
          val _tmpCompletedAtEpochMillis: Long
          _tmpCompletedAtEpochMillis = _stmt.getLong(_columnIndexOfCompletedAtEpochMillis)
          val _tmpModeId: String
          _tmpModeId = _stmt.getText(_columnIndexOfModeId)
          val _tmpScore: Int
          _tmpScore = _stmt.getLong(_columnIndexOfScore).toInt()
          val _tmpScoreCalculated: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfScoreCalculated).toInt()
          _tmpScoreCalculated = _tmp != 0
          val _tmpXpAwarded: Int
          _tmpXpAwarded = _stmt.getLong(_columnIndexOfXpAwarded).toInt()
          val _tmpDailyBonusXp: Int
          _tmpDailyBonusXp = _stmt.getLong(_columnIndexOfDailyBonusXp).toInt()
          _item = GameHistoryEntity(_tmpSessionId,_tmpPuzzleIdentity,_tmpDifficulty,_tmpStatus,_tmpElapsedActiveMillis,_tmpMistakeCount,_tmpHintCount,_tmpCompletedAtEpochMillis,_tmpModeId,_tmpScore,_tmpScoreCalculated,_tmpXpAwarded,_tmpDailyBonusXp)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeByDifficulty(difficulty: String?): Flow<List<GameHistoryEntity>> {
    val _sql: String = "SELECT * FROM game_history WHERE (? IS NULL OR difficulty = ?) ORDER BY completedAtEpochMillis DESC, sessionId DESC"
    return createFlow(__db, false, arrayOf("game_history")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        if (difficulty == null) {
          _stmt.bindNull(_argIndex)
        } else {
          _stmt.bindText(_argIndex, difficulty)
        }
        _argIndex = 2
        if (difficulty == null) {
          _stmt.bindNull(_argIndex)
        } else {
          _stmt.bindText(_argIndex, difficulty)
        }
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfPuzzleIdentity: Int = getColumnIndexOrThrow(_stmt, "puzzleIdentity")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfElapsedActiveMillis: Int = getColumnIndexOrThrow(_stmt, "elapsedActiveMillis")
        val _columnIndexOfMistakeCount: Int = getColumnIndexOrThrow(_stmt, "mistakeCount")
        val _columnIndexOfHintCount: Int = getColumnIndexOrThrow(_stmt, "hintCount")
        val _columnIndexOfCompletedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "completedAtEpochMillis")
        val _columnIndexOfModeId: Int = getColumnIndexOrThrow(_stmt, "modeId")
        val _columnIndexOfScore: Int = getColumnIndexOrThrow(_stmt, "score")
        val _columnIndexOfScoreCalculated: Int = getColumnIndexOrThrow(_stmt, "scoreCalculated")
        val _columnIndexOfXpAwarded: Int = getColumnIndexOrThrow(_stmt, "xpAwarded")
        val _columnIndexOfDailyBonusXp: Int = getColumnIndexOrThrow(_stmt, "dailyBonusXp")
        val _result: MutableList<GameHistoryEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: GameHistoryEntity
          val _tmpSessionId: String
          _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          val _tmpPuzzleIdentity: String
          _tmpPuzzleIdentity = _stmt.getText(_columnIndexOfPuzzleIdentity)
          val _tmpDifficulty: String
          _tmpDifficulty = _stmt.getText(_columnIndexOfDifficulty)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpElapsedActiveMillis: Long
          _tmpElapsedActiveMillis = _stmt.getLong(_columnIndexOfElapsedActiveMillis)
          val _tmpMistakeCount: Int
          _tmpMistakeCount = _stmt.getLong(_columnIndexOfMistakeCount).toInt()
          val _tmpHintCount: Int
          _tmpHintCount = _stmt.getLong(_columnIndexOfHintCount).toInt()
          val _tmpCompletedAtEpochMillis: Long
          _tmpCompletedAtEpochMillis = _stmt.getLong(_columnIndexOfCompletedAtEpochMillis)
          val _tmpModeId: String
          _tmpModeId = _stmt.getText(_columnIndexOfModeId)
          val _tmpScore: Int
          _tmpScore = _stmt.getLong(_columnIndexOfScore).toInt()
          val _tmpScoreCalculated: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfScoreCalculated).toInt()
          _tmpScoreCalculated = _tmp != 0
          val _tmpXpAwarded: Int
          _tmpXpAwarded = _stmt.getLong(_columnIndexOfXpAwarded).toInt()
          val _tmpDailyBonusXp: Int
          _tmpDailyBonusXp = _stmt.getLong(_columnIndexOfDailyBonusXp).toInt()
          _item = GameHistoryEntity(_tmpSessionId,_tmpPuzzleIdentity,_tmpDifficulty,_tmpStatus,_tmpElapsedActiveMillis,_tmpMistakeCount,_tmpHintCount,_tmpCompletedAtEpochMillis,_tmpModeId,_tmpScore,_tmpScoreCalculated,_tmpXpAwarded,_tmpDailyBonusXp)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeCount(): Flow<Int> {
    val _sql: String = "SELECT COUNT(*) FROM game_history"
    return createFlow(__db, false, arrayOf("game_history")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAggregate(): Flow<HistoryAggregateRow> {
    val _sql: String = """
        |
        |        SELECT COUNT(*) AS completedGames,
        |               AVG(elapsedActiveMillis) AS averageElapsedMillis,
        |               MIN(elapsedActiveMillis) AS bestElapsedMillis,
        |               COALESCE(SUM(elapsedActiveMillis), 0) AS totalActiveMillis,
        |               COALESCE(SUM(mistakeCount), 0) AS totalMistakes,
        |               COALESCE(SUM(hintCount), 0) AS totalHints,
        |               AVG(mistakeCount) AS averageMistakes,
        |               AVG(hintCount) AS averageHints
        |        FROM game_history WHERE status = 'COMPLETED'
        |        
        """.trimMargin()
    return createFlow(__db, false, arrayOf("game_history")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfCompletedGames: Int = 0
        val _columnIndexOfAverageElapsedMillis: Int = 1
        val _columnIndexOfBestElapsedMillis: Int = 2
        val _columnIndexOfTotalActiveMillis: Int = 3
        val _columnIndexOfTotalMistakes: Int = 4
        val _columnIndexOfTotalHints: Int = 5
        val _columnIndexOfAverageMistakes: Int = 6
        val _columnIndexOfAverageHints: Int = 7
        val _result: HistoryAggregateRow
        if (_stmt.step()) {
          val _tmpCompletedGames: Int
          _tmpCompletedGames = _stmt.getLong(_columnIndexOfCompletedGames).toInt()
          val _tmpAverageElapsedMillis: Double?
          if (_stmt.isNull(_columnIndexOfAverageElapsedMillis)) {
            _tmpAverageElapsedMillis = null
          } else {
            _tmpAverageElapsedMillis = _stmt.getDouble(_columnIndexOfAverageElapsedMillis)
          }
          val _tmpBestElapsedMillis: Long?
          if (_stmt.isNull(_columnIndexOfBestElapsedMillis)) {
            _tmpBestElapsedMillis = null
          } else {
            _tmpBestElapsedMillis = _stmt.getLong(_columnIndexOfBestElapsedMillis)
          }
          val _tmpTotalActiveMillis: Long
          _tmpTotalActiveMillis = _stmt.getLong(_columnIndexOfTotalActiveMillis)
          val _tmpTotalMistakes: Int
          _tmpTotalMistakes = _stmt.getLong(_columnIndexOfTotalMistakes).toInt()
          val _tmpTotalHints: Int
          _tmpTotalHints = _stmt.getLong(_columnIndexOfTotalHints).toInt()
          val _tmpAverageMistakes: Double?
          if (_stmt.isNull(_columnIndexOfAverageMistakes)) {
            _tmpAverageMistakes = null
          } else {
            _tmpAverageMistakes = _stmt.getDouble(_columnIndexOfAverageMistakes)
          }
          val _tmpAverageHints: Double?
          if (_stmt.isNull(_columnIndexOfAverageHints)) {
            _tmpAverageHints = null
          } else {
            _tmpAverageHints = _stmt.getDouble(_columnIndexOfAverageHints)
          }
          _result = HistoryAggregateRow(_tmpCompletedGames,_tmpAverageElapsedMillis,_tmpBestElapsedMillis,_tmpTotalMistakes,_tmpTotalHints,_tmpTotalActiveMillis,_tmpAverageMistakes,_tmpAverageHints)
        } else {
          error("The query result was empty, but expected a single row to return a NON-NULL object of type 'dev.tien.sudoku.`data`.room.HistoryAggregateRow'.")
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeDifficultyCounts(): Flow<List<DifficultyCountRow>> {
    val _sql: String = "SELECT difficulty, COUNT(*) AS gameCount FROM game_history GROUP BY difficulty"
    return createFlow(__db, false, arrayOf("game_history")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfDifficulty: Int = 0
        val _columnIndexOfGameCount: Int = 1
        val _result: MutableList<DifficultyCountRow> = mutableListOf()
        while (_stmt.step()) {
          val _item: DifficultyCountRow
          val _tmpDifficulty: String
          _tmpDifficulty = _stmt.getText(_columnIndexOfDifficulty)
          val _tmpGameCount: Int
          _tmpGameCount = _stmt.getLong(_columnIndexOfGameCount).toInt()
          _item = DifficultyCountRow(_tmpDifficulty,_tmpGameCount)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeDifficultyStatistics(): Flow<List<DifficultyStatisticsRow>> {
    val _sql: String = "SELECT difficulty, COUNT(*) AS gameCount, AVG(elapsedActiveMillis) AS averageElapsedMillis, MIN(elapsedActiveMillis) AS bestElapsedMillis FROM game_history WHERE status = 'COMPLETED' GROUP BY difficulty"
    return createFlow(__db, false, arrayOf("game_history")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfDifficulty: Int = 0
        val _columnIndexOfGameCount: Int = 1
        val _columnIndexOfAverageElapsedMillis: Int = 2
        val _columnIndexOfBestElapsedMillis: Int = 3
        val _result: MutableList<DifficultyStatisticsRow> = mutableListOf()
        while (_stmt.step()) {
          val _item: DifficultyStatisticsRow
          val _tmpDifficulty: String
          _tmpDifficulty = _stmt.getText(_columnIndexOfDifficulty)
          val _tmpGameCount: Int
          _tmpGameCount = _stmt.getLong(_columnIndexOfGameCount).toInt()
          val _tmpAverageElapsedMillis: Double?
          if (_stmt.isNull(_columnIndexOfAverageElapsedMillis)) {
            _tmpAverageElapsedMillis = null
          } else {
            _tmpAverageElapsedMillis = _stmt.getDouble(_columnIndexOfAverageElapsedMillis)
          }
          val _tmpBestElapsedMillis: Long?
          if (_stmt.isNull(_columnIndexOfBestElapsedMillis)) {
            _tmpBestElapsedMillis = null
          } else {
            _tmpBestElapsedMillis = _stmt.getLong(_columnIndexOfBestElapsedMillis)
          }
          _item = DifficultyStatisticsRow(_tmpDifficulty,_tmpGameCount,_tmpAverageElapsedMillis,_tmpBestElapsedMillis)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeModeStatistics(): Flow<List<ModeStatisticsRow>> {
    val _sql: String = "SELECT modeId, COUNT(*) AS gameCount, AVG(elapsedActiveMillis) AS averageElapsedMillis, MIN(elapsedActiveMillis) AS bestElapsedMillis FROM game_history WHERE status = 'COMPLETED' GROUP BY modeId"
    return createFlow(__db, false, arrayOf("game_history")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfModeId: Int = 0
        val _columnIndexOfGameCount: Int = 1
        val _columnIndexOfAverageElapsedMillis: Int = 2
        val _columnIndexOfBestElapsedMillis: Int = 3
        val _result: MutableList<ModeStatisticsRow> = mutableListOf()
        while (_stmt.step()) {
          val _item: ModeStatisticsRow
          val _tmpModeId: String
          _tmpModeId = _stmt.getText(_columnIndexOfModeId)
          val _tmpGameCount: Int
          _tmpGameCount = _stmt.getLong(_columnIndexOfGameCount).toInt()
          val _tmpAverageElapsedMillis: Double?
          if (_stmt.isNull(_columnIndexOfAverageElapsedMillis)) {
            _tmpAverageElapsedMillis = null
          } else {
            _tmpAverageElapsedMillis = _stmt.getDouble(_columnIndexOfAverageElapsedMillis)
          }
          val _tmpBestElapsedMillis: Long?
          if (_stmt.isNull(_columnIndexOfBestElapsedMillis)) {
            _tmpBestElapsedMillis = null
          } else {
            _tmpBestElapsedMillis = _stmt.getLong(_columnIndexOfBestElapsedMillis)
          }
          _item = ModeStatisticsRow(_tmpModeId,_tmpGameCount,_tmpAverageElapsedMillis,_tmpBestElapsedMillis)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeDailyBestTimes(): Flow<List<BestTimeByDifficultyRow>> {
    val _sql: String = "SELECT difficulty, MIN(elapsedActiveMillis) AS bestElapsedMillis FROM game_history WHERE status = 'COMPLETED' AND modeId = 'DAILY_CHALLENGE' GROUP BY difficulty"
    return createFlow(__db, false, arrayOf("game_history")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfDifficulty: Int = 0
        val _columnIndexOfBestElapsedMillis: Int = 1
        val _result: MutableList<BestTimeByDifficultyRow> = mutableListOf()
        while (_stmt.step()) {
          val _item: BestTimeByDifficultyRow
          val _tmpDifficulty: String
          _tmpDifficulty = _stmt.getText(_columnIndexOfDifficulty)
          val _tmpBestElapsedMillis: Long
          _tmpBestElapsedMillis = _stmt.getLong(_columnIndexOfBestElapsedMillis)
          _item = BestTimeByDifficultyRow(_tmpDifficulty,_tmpBestElapsedMillis)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun setProgressionReward(
    sessionId: String,
    xpAwarded: Int,
    dailyBonusXp: Int,
  ) {
    val _sql: String = "UPDATE game_history SET xpAwarded = ?, dailyBonusXp = ? WHERE sessionId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, xpAwarded.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, dailyBonusXp.toLong())
        _argIndex = 3
        _stmt.bindText(_argIndex, sessionId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
