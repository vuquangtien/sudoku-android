package dev.tien.sudoku.`data`.room

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.getTotalChangedRows
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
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
public class GameAttemptDao_Impl(
  __db: RoomDatabase,
) : GameAttemptDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfGameAttemptEntity: EntityInsertAdapter<GameAttemptEntity>

  private val __updateAdapterOfGameAttemptEntity: EntityDeleteOrUpdateAdapter<GameAttemptEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfGameAttemptEntity = object : EntityInsertAdapter<GameAttemptEntity>() {
      protected override fun createQuery(): String = "INSERT OR IGNORE INTO `game_attempt` (`sessionId`,`modeId`,`difficulty`,`status`,`startedAtEpochMillis`,`endedAtEpochMillis`,`elapsedActiveMillis`,`mistakeCount`,`hintCount`,`dailyUtcDate`) VALUES (?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: GameAttemptEntity) {
        statement.bindText(1, entity.sessionId)
        statement.bindText(2, entity.modeId)
        statement.bindText(3, entity.difficulty)
        statement.bindText(4, entity.status)
        statement.bindLong(5, entity.startedAtEpochMillis)
        val _tmpEndedAtEpochMillis: Long? = entity.endedAtEpochMillis
        if (_tmpEndedAtEpochMillis == null) {
          statement.bindNull(6)
        } else {
          statement.bindLong(6, _tmpEndedAtEpochMillis)
        }
        statement.bindLong(7, entity.elapsedActiveMillis)
        statement.bindLong(8, entity.mistakeCount.toLong())
        statement.bindLong(9, entity.hintCount.toLong())
        val _tmpDailyUtcDate: String? = entity.dailyUtcDate
        if (_tmpDailyUtcDate == null) {
          statement.bindNull(10)
        } else {
          statement.bindText(10, _tmpDailyUtcDate)
        }
      }
    }
    this.__updateAdapterOfGameAttemptEntity = object : EntityDeleteOrUpdateAdapter<GameAttemptEntity>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `game_attempt` SET `sessionId` = ?,`modeId` = ?,`difficulty` = ?,`status` = ?,`startedAtEpochMillis` = ?,`endedAtEpochMillis` = ?,`elapsedActiveMillis` = ?,`mistakeCount` = ?,`hintCount` = ?,`dailyUtcDate` = ? WHERE `sessionId` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: GameAttemptEntity) {
        statement.bindText(1, entity.sessionId)
        statement.bindText(2, entity.modeId)
        statement.bindText(3, entity.difficulty)
        statement.bindText(4, entity.status)
        statement.bindLong(5, entity.startedAtEpochMillis)
        val _tmpEndedAtEpochMillis: Long? = entity.endedAtEpochMillis
        if (_tmpEndedAtEpochMillis == null) {
          statement.bindNull(6)
        } else {
          statement.bindLong(6, _tmpEndedAtEpochMillis)
        }
        statement.bindLong(7, entity.elapsedActiveMillis)
        statement.bindLong(8, entity.mistakeCount.toLong())
        statement.bindLong(9, entity.hintCount.toLong())
        val _tmpDailyUtcDate: String? = entity.dailyUtcDate
        if (_tmpDailyUtcDate == null) {
          statement.bindNull(10)
        } else {
          statement.bindText(10, _tmpDailyUtcDate)
        }
        statement.bindText(11, entity.sessionId)
      }
    }
  }

  public override suspend fun insertIfAbsent(attempt: GameAttemptEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfGameAttemptEntity.insertAndReturnId(_connection, attempt)
    _result
  }

  public override suspend fun update(attempt: GameAttemptEntity): Int = performSuspending(__db, false, true) { _connection ->
    var _result: Int = 0
    _result += __updateAdapterOfGameAttemptEntity.handle(_connection, attempt)
    _result
  }

  public override suspend fun `get`(sessionId: String): GameAttemptEntity? {
    val _sql: String = "SELECT * FROM game_attempt WHERE sessionId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, sessionId)
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfModeId: Int = getColumnIndexOrThrow(_stmt, "modeId")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfStartedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "startedAtEpochMillis")
        val _columnIndexOfEndedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "endedAtEpochMillis")
        val _columnIndexOfElapsedActiveMillis: Int = getColumnIndexOrThrow(_stmt, "elapsedActiveMillis")
        val _columnIndexOfMistakeCount: Int = getColumnIndexOrThrow(_stmt, "mistakeCount")
        val _columnIndexOfHintCount: Int = getColumnIndexOrThrow(_stmt, "hintCount")
        val _columnIndexOfDailyUtcDate: Int = getColumnIndexOrThrow(_stmt, "dailyUtcDate")
        val _result: GameAttemptEntity?
        if (_stmt.step()) {
          val _tmpSessionId: String
          _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          val _tmpModeId: String
          _tmpModeId = _stmt.getText(_columnIndexOfModeId)
          val _tmpDifficulty: String
          _tmpDifficulty = _stmt.getText(_columnIndexOfDifficulty)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpStartedAtEpochMillis: Long
          _tmpStartedAtEpochMillis = _stmt.getLong(_columnIndexOfStartedAtEpochMillis)
          val _tmpEndedAtEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfEndedAtEpochMillis)) {
            _tmpEndedAtEpochMillis = null
          } else {
            _tmpEndedAtEpochMillis = _stmt.getLong(_columnIndexOfEndedAtEpochMillis)
          }
          val _tmpElapsedActiveMillis: Long
          _tmpElapsedActiveMillis = _stmt.getLong(_columnIndexOfElapsedActiveMillis)
          val _tmpMistakeCount: Int
          _tmpMistakeCount = _stmt.getLong(_columnIndexOfMistakeCount).toInt()
          val _tmpHintCount: Int
          _tmpHintCount = _stmt.getLong(_columnIndexOfHintCount).toInt()
          val _tmpDailyUtcDate: String?
          if (_stmt.isNull(_columnIndexOfDailyUtcDate)) {
            _tmpDailyUtcDate = null
          } else {
            _tmpDailyUtcDate = _stmt.getText(_columnIndexOfDailyUtcDate)
          }
          _result = GameAttemptEntity(_tmpSessionId,_tmpModeId,_tmpDifficulty,_tmpStatus,_tmpStartedAtEpochMillis,_tmpEndedAtEpochMillis,_tmpElapsedActiveMillis,_tmpMistakeCount,_tmpHintCount,_tmpDailyUtcDate)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAll(): Flow<List<GameAttemptEntity>> {
    val _sql: String = "SELECT * FROM game_attempt ORDER BY startedAtEpochMillis DESC, sessionId DESC"
    return createFlow(__db, false, arrayOf("game_attempt")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfModeId: Int = getColumnIndexOrThrow(_stmt, "modeId")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfStartedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "startedAtEpochMillis")
        val _columnIndexOfEndedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "endedAtEpochMillis")
        val _columnIndexOfElapsedActiveMillis: Int = getColumnIndexOrThrow(_stmt, "elapsedActiveMillis")
        val _columnIndexOfMistakeCount: Int = getColumnIndexOrThrow(_stmt, "mistakeCount")
        val _columnIndexOfHintCount: Int = getColumnIndexOrThrow(_stmt, "hintCount")
        val _columnIndexOfDailyUtcDate: Int = getColumnIndexOrThrow(_stmt, "dailyUtcDate")
        val _result: MutableList<GameAttemptEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: GameAttemptEntity
          val _tmpSessionId: String
          _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          val _tmpModeId: String
          _tmpModeId = _stmt.getText(_columnIndexOfModeId)
          val _tmpDifficulty: String
          _tmpDifficulty = _stmt.getText(_columnIndexOfDifficulty)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpStartedAtEpochMillis: Long
          _tmpStartedAtEpochMillis = _stmt.getLong(_columnIndexOfStartedAtEpochMillis)
          val _tmpEndedAtEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfEndedAtEpochMillis)) {
            _tmpEndedAtEpochMillis = null
          } else {
            _tmpEndedAtEpochMillis = _stmt.getLong(_columnIndexOfEndedAtEpochMillis)
          }
          val _tmpElapsedActiveMillis: Long
          _tmpElapsedActiveMillis = _stmt.getLong(_columnIndexOfElapsedActiveMillis)
          val _tmpMistakeCount: Int
          _tmpMistakeCount = _stmt.getLong(_columnIndexOfMistakeCount).toInt()
          val _tmpHintCount: Int
          _tmpHintCount = _stmt.getLong(_columnIndexOfHintCount).toInt()
          val _tmpDailyUtcDate: String?
          if (_stmt.isNull(_columnIndexOfDailyUtcDate)) {
            _tmpDailyUtcDate = null
          } else {
            _tmpDailyUtcDate = _stmt.getText(_columnIndexOfDailyUtcDate)
          }
          _item = GameAttemptEntity(_tmpSessionId,_tmpModeId,_tmpDifficulty,_tmpStatus,_tmpStartedAtEpochMillis,_tmpEndedAtEpochMillis,_tmpElapsedActiveMillis,_tmpMistakeCount,_tmpHintCount,_tmpDailyUtcDate)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAggregate(): Flow<AttemptAggregateRow> {
    val _sql: String = "SELECT COUNT(*) AS totalAttempts, COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS victories, COALESCE(SUM(CASE WHEN status LIKE 'FAILED%' THEN 1 ELSE 0 END), 0) AS failed, COALESCE(SUM(CASE WHEN status = 'ABANDONED' THEN 1 ELSE 0 END), 0) AS abandoned, AVG(hintCount) AS averageHints, AVG(mistakeCount) AS averageMistakes, COALESCE(SUM(mistakeCount), 0) AS totalMistakes, COALESCE(SUM(hintCount), 0) AS totalHints FROM game_attempt"
    return createFlow(__db, false, arrayOf("game_attempt")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfTotalAttempts: Int = 0
        val _columnIndexOfVictories: Int = 1
        val _columnIndexOfFailed: Int = 2
        val _columnIndexOfAbandoned: Int = 3
        val _columnIndexOfAverageHints: Int = 4
        val _columnIndexOfAverageMistakes: Int = 5
        val _columnIndexOfTotalMistakes: Int = 6
        val _columnIndexOfTotalHints: Int = 7
        val _result: AttemptAggregateRow
        if (_stmt.step()) {
          val _tmpTotalAttempts: Int
          _tmpTotalAttempts = _stmt.getLong(_columnIndexOfTotalAttempts).toInt()
          val _tmpVictories: Int
          _tmpVictories = _stmt.getLong(_columnIndexOfVictories).toInt()
          val _tmpFailed: Int
          _tmpFailed = _stmt.getLong(_columnIndexOfFailed).toInt()
          val _tmpAbandoned: Int
          _tmpAbandoned = _stmt.getLong(_columnIndexOfAbandoned).toInt()
          val _tmpAverageHints: Double?
          if (_stmt.isNull(_columnIndexOfAverageHints)) {
            _tmpAverageHints = null
          } else {
            _tmpAverageHints = _stmt.getDouble(_columnIndexOfAverageHints)
          }
          val _tmpAverageMistakes: Double?
          if (_stmt.isNull(_columnIndexOfAverageMistakes)) {
            _tmpAverageMistakes = null
          } else {
            _tmpAverageMistakes = _stmt.getDouble(_columnIndexOfAverageMistakes)
          }
          val _tmpTotalMistakes: Int
          _tmpTotalMistakes = _stmt.getLong(_columnIndexOfTotalMistakes).toInt()
          val _tmpTotalHints: Int
          _tmpTotalHints = _stmt.getLong(_columnIndexOfTotalHints).toInt()
          _result = AttemptAggregateRow(_tmpTotalAttempts,_tmpVictories,_tmpFailed,_tmpAbandoned,_tmpAverageHints,_tmpAverageMistakes,_tmpTotalMistakes,_tmpTotalHints)
        } else {
          error("The query result was empty, but expected a single row to return a NON-NULL object of type 'dev.tien.sudoku.`data`.room.AttemptAggregateRow'.")
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeModeBreakdown(): Flow<List<AttemptBreakdownRow>> {
    val _sql: String = "SELECT modeId AS groupKey, COUNT(*) AS attempts, COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS victories FROM game_attempt GROUP BY modeId"
    return createFlow(__db, false, arrayOf("game_attempt")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfGroupKey: Int = 0
        val _columnIndexOfAttempts: Int = 1
        val _columnIndexOfVictories: Int = 2
        val _result: MutableList<AttemptBreakdownRow> = mutableListOf()
        while (_stmt.step()) {
          val _item: AttemptBreakdownRow
          val _tmpGroupKey: String
          _tmpGroupKey = _stmt.getText(_columnIndexOfGroupKey)
          val _tmpAttempts: Int
          _tmpAttempts = _stmt.getLong(_columnIndexOfAttempts).toInt()
          val _tmpVictories: Int
          _tmpVictories = _stmt.getLong(_columnIndexOfVictories).toInt()
          _item = AttemptBreakdownRow(_tmpGroupKey,_tmpAttempts,_tmpVictories)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeDifficultyBreakdown(): Flow<List<AttemptBreakdownRow>> {
    val _sql: String = "SELECT difficulty AS groupKey, COUNT(*) AS attempts, COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS victories FROM game_attempt GROUP BY difficulty"
    return createFlow(__db, false, arrayOf("game_attempt")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfGroupKey: Int = 0
        val _columnIndexOfAttempts: Int = 1
        val _columnIndexOfVictories: Int = 2
        val _result: MutableList<AttemptBreakdownRow> = mutableListOf()
        while (_stmt.step()) {
          val _item: AttemptBreakdownRow
          val _tmpGroupKey: String
          _tmpGroupKey = _stmt.getText(_columnIndexOfGroupKey)
          val _tmpAttempts: Int
          _tmpAttempts = _stmt.getLong(_columnIndexOfAttempts).toInt()
          val _tmpVictories: Int
          _tmpVictories = _stmt.getLong(_columnIndexOfVictories).toInt()
          _item = AttemptBreakdownRow(_tmpGroupKey,_tmpAttempts,_tmpVictories)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeActivity(fromEpochMillis: Long, untilEpochMillis: Long): Flow<List<ActivityDayRow>> {
    val _sql: String = "SELECT strftime('%Y-%m-%d', startedAtEpochMillis / 1000, 'unixepoch') AS utcDate, COUNT(*) AS attempts, COALESCE(SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS victories FROM game_attempt WHERE startedAtEpochMillis >= ? AND startedAtEpochMillis < ? GROUP BY utcDate ORDER BY utcDate"
    return createFlow(__db, false, arrayOf("game_attempt")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, fromEpochMillis)
        _argIndex = 2
        _stmt.bindLong(_argIndex, untilEpochMillis)
        val _columnIndexOfUtcDate: Int = 0
        val _columnIndexOfAttempts: Int = 1
        val _columnIndexOfVictories: Int = 2
        val _result: MutableList<ActivityDayRow> = mutableListOf()
        while (_stmt.step()) {
          val _item: ActivityDayRow
          val _tmpUtcDate: String
          _tmpUtcDate = _stmt.getText(_columnIndexOfUtcDate)
          val _tmpAttempts: Int
          _tmpAttempts = _stmt.getLong(_columnIndexOfAttempts).toInt()
          val _tmpVictories: Int
          _tmpVictories = _stmt.getLong(_columnIndexOfVictories).toInt()
          _item = ActivityDayRow(_tmpUtcDate,_tmpAttempts,_tmpVictories)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAll(): List<GameAttemptEntity> {
    val _sql: String = "SELECT * FROM game_attempt"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfModeId: Int = getColumnIndexOrThrow(_stmt, "modeId")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfStartedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "startedAtEpochMillis")
        val _columnIndexOfEndedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "endedAtEpochMillis")
        val _columnIndexOfElapsedActiveMillis: Int = getColumnIndexOrThrow(_stmt, "elapsedActiveMillis")
        val _columnIndexOfMistakeCount: Int = getColumnIndexOrThrow(_stmt, "mistakeCount")
        val _columnIndexOfHintCount: Int = getColumnIndexOrThrow(_stmt, "hintCount")
        val _columnIndexOfDailyUtcDate: Int = getColumnIndexOrThrow(_stmt, "dailyUtcDate")
        val _result: MutableList<GameAttemptEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: GameAttemptEntity
          val _tmpSessionId: String
          _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          val _tmpModeId: String
          _tmpModeId = _stmt.getText(_columnIndexOfModeId)
          val _tmpDifficulty: String
          _tmpDifficulty = _stmt.getText(_columnIndexOfDifficulty)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpStartedAtEpochMillis: Long
          _tmpStartedAtEpochMillis = _stmt.getLong(_columnIndexOfStartedAtEpochMillis)
          val _tmpEndedAtEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfEndedAtEpochMillis)) {
            _tmpEndedAtEpochMillis = null
          } else {
            _tmpEndedAtEpochMillis = _stmt.getLong(_columnIndexOfEndedAtEpochMillis)
          }
          val _tmpElapsedActiveMillis: Long
          _tmpElapsedActiveMillis = _stmt.getLong(_columnIndexOfElapsedActiveMillis)
          val _tmpMistakeCount: Int
          _tmpMistakeCount = _stmt.getLong(_columnIndexOfMistakeCount).toInt()
          val _tmpHintCount: Int
          _tmpHintCount = _stmt.getLong(_columnIndexOfHintCount).toInt()
          val _tmpDailyUtcDate: String?
          if (_stmt.isNull(_columnIndexOfDailyUtcDate)) {
            _tmpDailyUtcDate = null
          } else {
            _tmpDailyUtcDate = _stmt.getText(_columnIndexOfDailyUtcDate)
          }
          _item = GameAttemptEntity(_tmpSessionId,_tmpModeId,_tmpDifficulty,_tmpStatus,_tmpStartedAtEpochMillis,_tmpEndedAtEpochMillis,_tmpElapsedActiveMillis,_tmpMistakeCount,_tmpHintCount,_tmpDailyUtcDate)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun abandon(
    sessionId: String,
    endedAt: Long,
    elapsed: Long,
    mistakes: Int,
    hints: Int,
  ): Int {
    val _sql: String = "UPDATE game_attempt SET status = 'ABANDONED', endedAtEpochMillis = ?, elapsedActiveMillis = ?, mistakeCount = ?, hintCount = ? WHERE sessionId = ? AND status = 'IN_PROGRESS'"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, endedAt)
        _argIndex = 2
        _stmt.bindLong(_argIndex, elapsed)
        _argIndex = 3
        _stmt.bindLong(_argIndex, mistakes.toLong())
        _argIndex = 4
        _stmt.bindLong(_argIndex, hints.toLong())
        _argIndex = 5
        _stmt.bindText(_argIndex, sessionId)
        _stmt.step()
        getTotalChangedRows(_connection)
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
