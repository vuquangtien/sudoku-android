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
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class ActiveGameDao_Impl(
  __db: RoomDatabase,
) : ActiveGameDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfActiveGameEntity: EntityInsertAdapter<ActiveGameEntity>

  private val __updateAdapterOfActiveGameEntity: EntityDeleteOrUpdateAdapter<ActiveGameEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfActiveGameEntity = object : EntityInsertAdapter<ActiveGameEntity>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `active_game` (`sessionId`,`puzzleIdentity`,`difficulty`,`seed`,`givens`,`solution`,`currentBoard`,`noteMasks`,`selectedCell`,`inputMode`,`elapsedActiveMillis`,`mistakeCount`,`hintCount`,`gameStatus`,`createdAtEpochMillis`,`updatedAtEpochMillis`,`snapshotSchemaVersion`,`revision`,`modeId`,`dailyUtcDate`,`timeLimitMillis`,`mistakeLimit`,`redoHistory`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ActiveGameEntity) {
        statement.bindText(1, entity.sessionId)
        statement.bindText(2, entity.puzzleIdentity)
        statement.bindText(3, entity.difficulty)
        val _tmpSeed: Long? = entity.seed
        if (_tmpSeed == null) {
          statement.bindNull(4)
        } else {
          statement.bindLong(4, _tmpSeed)
        }
        statement.bindText(5, entity.givens)
        statement.bindText(6, entity.solution)
        statement.bindText(7, entity.currentBoard)
        statement.bindText(8, entity.noteMasks)
        val _tmpSelectedCell: Int? = entity.selectedCell
        if (_tmpSelectedCell == null) {
          statement.bindNull(9)
        } else {
          statement.bindLong(9, _tmpSelectedCell.toLong())
        }
        statement.bindText(10, entity.inputMode)
        statement.bindLong(11, entity.elapsedActiveMillis)
        statement.bindLong(12, entity.mistakeCount.toLong())
        statement.bindLong(13, entity.hintCount.toLong())
        statement.bindText(14, entity.gameStatus)
        statement.bindLong(15, entity.createdAtEpochMillis)
        statement.bindLong(16, entity.updatedAtEpochMillis)
        statement.bindLong(17, entity.snapshotSchemaVersion.toLong())
        statement.bindLong(18, entity.revision)
        statement.bindText(19, entity.modeId)
        val _tmpDailyUtcDate: String? = entity.dailyUtcDate
        if (_tmpDailyUtcDate == null) {
          statement.bindNull(20)
        } else {
          statement.bindText(20, _tmpDailyUtcDate)
        }
        val _tmpTimeLimitMillis: Long? = entity.timeLimitMillis
        if (_tmpTimeLimitMillis == null) {
          statement.bindNull(21)
        } else {
          statement.bindLong(21, _tmpTimeLimitMillis)
        }
        val _tmpMistakeLimit: Int? = entity.mistakeLimit
        if (_tmpMistakeLimit == null) {
          statement.bindNull(22)
        } else {
          statement.bindLong(22, _tmpMistakeLimit.toLong())
        }
        statement.bindText(23, entity.redoHistory)
      }
    }
    this.__updateAdapterOfActiveGameEntity = object : EntityDeleteOrUpdateAdapter<ActiveGameEntity>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `active_game` SET `sessionId` = ?,`puzzleIdentity` = ?,`difficulty` = ?,`seed` = ?,`givens` = ?,`solution` = ?,`currentBoard` = ?,`noteMasks` = ?,`selectedCell` = ?,`inputMode` = ?,`elapsedActiveMillis` = ?,`mistakeCount` = ?,`hintCount` = ?,`gameStatus` = ?,`createdAtEpochMillis` = ?,`updatedAtEpochMillis` = ?,`snapshotSchemaVersion` = ?,`revision` = ?,`modeId` = ?,`dailyUtcDate` = ?,`timeLimitMillis` = ?,`mistakeLimit` = ?,`redoHistory` = ? WHERE `sessionId` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: ActiveGameEntity) {
        statement.bindText(1, entity.sessionId)
        statement.bindText(2, entity.puzzleIdentity)
        statement.bindText(3, entity.difficulty)
        val _tmpSeed: Long? = entity.seed
        if (_tmpSeed == null) {
          statement.bindNull(4)
        } else {
          statement.bindLong(4, _tmpSeed)
        }
        statement.bindText(5, entity.givens)
        statement.bindText(6, entity.solution)
        statement.bindText(7, entity.currentBoard)
        statement.bindText(8, entity.noteMasks)
        val _tmpSelectedCell: Int? = entity.selectedCell
        if (_tmpSelectedCell == null) {
          statement.bindNull(9)
        } else {
          statement.bindLong(9, _tmpSelectedCell.toLong())
        }
        statement.bindText(10, entity.inputMode)
        statement.bindLong(11, entity.elapsedActiveMillis)
        statement.bindLong(12, entity.mistakeCount.toLong())
        statement.bindLong(13, entity.hintCount.toLong())
        statement.bindText(14, entity.gameStatus)
        statement.bindLong(15, entity.createdAtEpochMillis)
        statement.bindLong(16, entity.updatedAtEpochMillis)
        statement.bindLong(17, entity.snapshotSchemaVersion.toLong())
        statement.bindLong(18, entity.revision)
        statement.bindText(19, entity.modeId)
        val _tmpDailyUtcDate: String? = entity.dailyUtcDate
        if (_tmpDailyUtcDate == null) {
          statement.bindNull(20)
        } else {
          statement.bindText(20, _tmpDailyUtcDate)
        }
        val _tmpTimeLimitMillis: Long? = entity.timeLimitMillis
        if (_tmpTimeLimitMillis == null) {
          statement.bindNull(21)
        } else {
          statement.bindLong(21, _tmpTimeLimitMillis)
        }
        val _tmpMistakeLimit: Int? = entity.mistakeLimit
        if (_tmpMistakeLimit == null) {
          statement.bindNull(22)
        } else {
          statement.bindLong(22, _tmpMistakeLimit.toLong())
        }
        statement.bindText(23, entity.redoHistory)
        statement.bindText(24, entity.sessionId)
      }
    }
  }

  public override suspend fun insert(entity: ActiveGameEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfActiveGameEntity.insert(_connection, entity)
  }

  public override suspend fun update(entity: ActiveGameEntity): Int = performSuspending(__db, false, true) { _connection ->
    var _result: Int = 0
    _result += __updateAdapterOfActiveGameEntity.handle(_connection, entity)
    _result
  }

  public override suspend fun getCurrent(): ActiveGameEntity? {
    val _sql: String = "SELECT * FROM active_game LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfPuzzleIdentity: Int = getColumnIndexOrThrow(_stmt, "puzzleIdentity")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfSeed: Int = getColumnIndexOrThrow(_stmt, "seed")
        val _columnIndexOfGivens: Int = getColumnIndexOrThrow(_stmt, "givens")
        val _columnIndexOfSolution: Int = getColumnIndexOrThrow(_stmt, "solution")
        val _columnIndexOfCurrentBoard: Int = getColumnIndexOrThrow(_stmt, "currentBoard")
        val _columnIndexOfNoteMasks: Int = getColumnIndexOrThrow(_stmt, "noteMasks")
        val _columnIndexOfSelectedCell: Int = getColumnIndexOrThrow(_stmt, "selectedCell")
        val _columnIndexOfInputMode: Int = getColumnIndexOrThrow(_stmt, "inputMode")
        val _columnIndexOfElapsedActiveMillis: Int = getColumnIndexOrThrow(_stmt, "elapsedActiveMillis")
        val _columnIndexOfMistakeCount: Int = getColumnIndexOrThrow(_stmt, "mistakeCount")
        val _columnIndexOfHintCount: Int = getColumnIndexOrThrow(_stmt, "hintCount")
        val _columnIndexOfGameStatus: Int = getColumnIndexOrThrow(_stmt, "gameStatus")
        val _columnIndexOfCreatedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "createdAtEpochMillis")
        val _columnIndexOfUpdatedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "updatedAtEpochMillis")
        val _columnIndexOfSnapshotSchemaVersion: Int = getColumnIndexOrThrow(_stmt, "snapshotSchemaVersion")
        val _columnIndexOfRevision: Int = getColumnIndexOrThrow(_stmt, "revision")
        val _columnIndexOfModeId: Int = getColumnIndexOrThrow(_stmt, "modeId")
        val _columnIndexOfDailyUtcDate: Int = getColumnIndexOrThrow(_stmt, "dailyUtcDate")
        val _columnIndexOfTimeLimitMillis: Int = getColumnIndexOrThrow(_stmt, "timeLimitMillis")
        val _columnIndexOfMistakeLimit: Int = getColumnIndexOrThrow(_stmt, "mistakeLimit")
        val _columnIndexOfRedoHistory: Int = getColumnIndexOrThrow(_stmt, "redoHistory")
        val _result: ActiveGameEntity?
        if (_stmt.step()) {
          val _tmpSessionId: String
          _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          val _tmpPuzzleIdentity: String
          _tmpPuzzleIdentity = _stmt.getText(_columnIndexOfPuzzleIdentity)
          val _tmpDifficulty: String
          _tmpDifficulty = _stmt.getText(_columnIndexOfDifficulty)
          val _tmpSeed: Long?
          if (_stmt.isNull(_columnIndexOfSeed)) {
            _tmpSeed = null
          } else {
            _tmpSeed = _stmt.getLong(_columnIndexOfSeed)
          }
          val _tmpGivens: String
          _tmpGivens = _stmt.getText(_columnIndexOfGivens)
          val _tmpSolution: String
          _tmpSolution = _stmt.getText(_columnIndexOfSolution)
          val _tmpCurrentBoard: String
          _tmpCurrentBoard = _stmt.getText(_columnIndexOfCurrentBoard)
          val _tmpNoteMasks: String
          _tmpNoteMasks = _stmt.getText(_columnIndexOfNoteMasks)
          val _tmpSelectedCell: Int?
          if (_stmt.isNull(_columnIndexOfSelectedCell)) {
            _tmpSelectedCell = null
          } else {
            _tmpSelectedCell = _stmt.getLong(_columnIndexOfSelectedCell).toInt()
          }
          val _tmpInputMode: String
          _tmpInputMode = _stmt.getText(_columnIndexOfInputMode)
          val _tmpElapsedActiveMillis: Long
          _tmpElapsedActiveMillis = _stmt.getLong(_columnIndexOfElapsedActiveMillis)
          val _tmpMistakeCount: Int
          _tmpMistakeCount = _stmt.getLong(_columnIndexOfMistakeCount).toInt()
          val _tmpHintCount: Int
          _tmpHintCount = _stmt.getLong(_columnIndexOfHintCount).toInt()
          val _tmpGameStatus: String
          _tmpGameStatus = _stmt.getText(_columnIndexOfGameStatus)
          val _tmpCreatedAtEpochMillis: Long
          _tmpCreatedAtEpochMillis = _stmt.getLong(_columnIndexOfCreatedAtEpochMillis)
          val _tmpUpdatedAtEpochMillis: Long
          _tmpUpdatedAtEpochMillis = _stmt.getLong(_columnIndexOfUpdatedAtEpochMillis)
          val _tmpSnapshotSchemaVersion: Int
          _tmpSnapshotSchemaVersion = _stmt.getLong(_columnIndexOfSnapshotSchemaVersion).toInt()
          val _tmpRevision: Long
          _tmpRevision = _stmt.getLong(_columnIndexOfRevision)
          val _tmpModeId: String
          _tmpModeId = _stmt.getText(_columnIndexOfModeId)
          val _tmpDailyUtcDate: String?
          if (_stmt.isNull(_columnIndexOfDailyUtcDate)) {
            _tmpDailyUtcDate = null
          } else {
            _tmpDailyUtcDate = _stmt.getText(_columnIndexOfDailyUtcDate)
          }
          val _tmpTimeLimitMillis: Long?
          if (_stmt.isNull(_columnIndexOfTimeLimitMillis)) {
            _tmpTimeLimitMillis = null
          } else {
            _tmpTimeLimitMillis = _stmt.getLong(_columnIndexOfTimeLimitMillis)
          }
          val _tmpMistakeLimit: Int?
          if (_stmt.isNull(_columnIndexOfMistakeLimit)) {
            _tmpMistakeLimit = null
          } else {
            _tmpMistakeLimit = _stmt.getLong(_columnIndexOfMistakeLimit).toInt()
          }
          val _tmpRedoHistory: String
          _tmpRedoHistory = _stmt.getText(_columnIndexOfRedoHistory)
          _result = ActiveGameEntity(_tmpSessionId,_tmpPuzzleIdentity,_tmpDifficulty,_tmpSeed,_tmpGivens,_tmpSolution,_tmpCurrentBoard,_tmpNoteMasks,_tmpSelectedCell,_tmpInputMode,_tmpElapsedActiveMillis,_tmpMistakeCount,_tmpHintCount,_tmpGameStatus,_tmpCreatedAtEpochMillis,_tmpUpdatedAtEpochMillis,_tmpSnapshotSchemaVersion,_tmpRevision,_tmpModeId,_tmpDailyUtcDate,_tmpTimeLimitMillis,_tmpMistakeLimit,_tmpRedoHistory)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeCurrent(): Flow<ActiveGameEntity?> {
    val _sql: String = "SELECT * FROM active_game LIMIT 1"
    return createFlow(__db, false, arrayOf("active_game")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfPuzzleIdentity: Int = getColumnIndexOrThrow(_stmt, "puzzleIdentity")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfSeed: Int = getColumnIndexOrThrow(_stmt, "seed")
        val _columnIndexOfGivens: Int = getColumnIndexOrThrow(_stmt, "givens")
        val _columnIndexOfSolution: Int = getColumnIndexOrThrow(_stmt, "solution")
        val _columnIndexOfCurrentBoard: Int = getColumnIndexOrThrow(_stmt, "currentBoard")
        val _columnIndexOfNoteMasks: Int = getColumnIndexOrThrow(_stmt, "noteMasks")
        val _columnIndexOfSelectedCell: Int = getColumnIndexOrThrow(_stmt, "selectedCell")
        val _columnIndexOfInputMode: Int = getColumnIndexOrThrow(_stmt, "inputMode")
        val _columnIndexOfElapsedActiveMillis: Int = getColumnIndexOrThrow(_stmt, "elapsedActiveMillis")
        val _columnIndexOfMistakeCount: Int = getColumnIndexOrThrow(_stmt, "mistakeCount")
        val _columnIndexOfHintCount: Int = getColumnIndexOrThrow(_stmt, "hintCount")
        val _columnIndexOfGameStatus: Int = getColumnIndexOrThrow(_stmt, "gameStatus")
        val _columnIndexOfCreatedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "createdAtEpochMillis")
        val _columnIndexOfUpdatedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "updatedAtEpochMillis")
        val _columnIndexOfSnapshotSchemaVersion: Int = getColumnIndexOrThrow(_stmt, "snapshotSchemaVersion")
        val _columnIndexOfRevision: Int = getColumnIndexOrThrow(_stmt, "revision")
        val _columnIndexOfModeId: Int = getColumnIndexOrThrow(_stmt, "modeId")
        val _columnIndexOfDailyUtcDate: Int = getColumnIndexOrThrow(_stmt, "dailyUtcDate")
        val _columnIndexOfTimeLimitMillis: Int = getColumnIndexOrThrow(_stmt, "timeLimitMillis")
        val _columnIndexOfMistakeLimit: Int = getColumnIndexOrThrow(_stmt, "mistakeLimit")
        val _columnIndexOfRedoHistory: Int = getColumnIndexOrThrow(_stmt, "redoHistory")
        val _result: ActiveGameEntity?
        if (_stmt.step()) {
          val _tmpSessionId: String
          _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          val _tmpPuzzleIdentity: String
          _tmpPuzzleIdentity = _stmt.getText(_columnIndexOfPuzzleIdentity)
          val _tmpDifficulty: String
          _tmpDifficulty = _stmt.getText(_columnIndexOfDifficulty)
          val _tmpSeed: Long?
          if (_stmt.isNull(_columnIndexOfSeed)) {
            _tmpSeed = null
          } else {
            _tmpSeed = _stmt.getLong(_columnIndexOfSeed)
          }
          val _tmpGivens: String
          _tmpGivens = _stmt.getText(_columnIndexOfGivens)
          val _tmpSolution: String
          _tmpSolution = _stmt.getText(_columnIndexOfSolution)
          val _tmpCurrentBoard: String
          _tmpCurrentBoard = _stmt.getText(_columnIndexOfCurrentBoard)
          val _tmpNoteMasks: String
          _tmpNoteMasks = _stmt.getText(_columnIndexOfNoteMasks)
          val _tmpSelectedCell: Int?
          if (_stmt.isNull(_columnIndexOfSelectedCell)) {
            _tmpSelectedCell = null
          } else {
            _tmpSelectedCell = _stmt.getLong(_columnIndexOfSelectedCell).toInt()
          }
          val _tmpInputMode: String
          _tmpInputMode = _stmt.getText(_columnIndexOfInputMode)
          val _tmpElapsedActiveMillis: Long
          _tmpElapsedActiveMillis = _stmt.getLong(_columnIndexOfElapsedActiveMillis)
          val _tmpMistakeCount: Int
          _tmpMistakeCount = _stmt.getLong(_columnIndexOfMistakeCount).toInt()
          val _tmpHintCount: Int
          _tmpHintCount = _stmt.getLong(_columnIndexOfHintCount).toInt()
          val _tmpGameStatus: String
          _tmpGameStatus = _stmt.getText(_columnIndexOfGameStatus)
          val _tmpCreatedAtEpochMillis: Long
          _tmpCreatedAtEpochMillis = _stmt.getLong(_columnIndexOfCreatedAtEpochMillis)
          val _tmpUpdatedAtEpochMillis: Long
          _tmpUpdatedAtEpochMillis = _stmt.getLong(_columnIndexOfUpdatedAtEpochMillis)
          val _tmpSnapshotSchemaVersion: Int
          _tmpSnapshotSchemaVersion = _stmt.getLong(_columnIndexOfSnapshotSchemaVersion).toInt()
          val _tmpRevision: Long
          _tmpRevision = _stmt.getLong(_columnIndexOfRevision)
          val _tmpModeId: String
          _tmpModeId = _stmt.getText(_columnIndexOfModeId)
          val _tmpDailyUtcDate: String?
          if (_stmt.isNull(_columnIndexOfDailyUtcDate)) {
            _tmpDailyUtcDate = null
          } else {
            _tmpDailyUtcDate = _stmt.getText(_columnIndexOfDailyUtcDate)
          }
          val _tmpTimeLimitMillis: Long?
          if (_stmt.isNull(_columnIndexOfTimeLimitMillis)) {
            _tmpTimeLimitMillis = null
          } else {
            _tmpTimeLimitMillis = _stmt.getLong(_columnIndexOfTimeLimitMillis)
          }
          val _tmpMistakeLimit: Int?
          if (_stmt.isNull(_columnIndexOfMistakeLimit)) {
            _tmpMistakeLimit = null
          } else {
            _tmpMistakeLimit = _stmt.getLong(_columnIndexOfMistakeLimit).toInt()
          }
          val _tmpRedoHistory: String
          _tmpRedoHistory = _stmt.getText(_columnIndexOfRedoHistory)
          _result = ActiveGameEntity(_tmpSessionId,_tmpPuzzleIdentity,_tmpDifficulty,_tmpSeed,_tmpGivens,_tmpSolution,_tmpCurrentBoard,_tmpNoteMasks,_tmpSelectedCell,_tmpInputMode,_tmpElapsedActiveMillis,_tmpMistakeCount,_tmpHintCount,_tmpGameStatus,_tmpCreatedAtEpochMillis,_tmpUpdatedAtEpochMillis,_tmpSnapshotSchemaVersion,_tmpRevision,_tmpModeId,_tmpDailyUtcDate,_tmpTimeLimitMillis,_tmpMistakeLimit,_tmpRedoHistory)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteBySessionId(sessionId: String): Int {
    val _sql: String = "DELETE FROM active_game WHERE sessionId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, sessionId)
        _stmt.step()
        getTotalChangedRows(_connection)
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteAll() {
    val _sql: String = "DELETE FROM active_game"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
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
