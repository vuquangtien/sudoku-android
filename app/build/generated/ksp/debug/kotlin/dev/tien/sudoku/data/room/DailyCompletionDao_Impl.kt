package dev.tien.sudoku.`data`.room

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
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
public class DailyCompletionDao_Impl(
  __db: RoomDatabase,
) : DailyCompletionDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfDailyCompletionEntity: EntityInsertAdapter<DailyCompletionEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfDailyCompletionEntity = object : EntityInsertAdapter<DailyCompletionEntity>() {
      protected override fun createQuery(): String = "INSERT OR IGNORE INTO `daily_completion` (`utcDate`,`difficulty`,`sessionId`,`elapsedActiveMillis`,`mistakeCount`,`hintCount`,`completedAtEpochMillis`,`dailyBonusXp`) VALUES (?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: DailyCompletionEntity) {
        statement.bindText(1, entity.utcDate)
        statement.bindText(2, entity.difficulty)
        statement.bindText(3, entity.sessionId)
        statement.bindLong(4, entity.elapsedActiveMillis)
        statement.bindLong(5, entity.mistakeCount.toLong())
        statement.bindLong(6, entity.hintCount.toLong())
        statement.bindLong(7, entity.completedAtEpochMillis)
        statement.bindLong(8, entity.dailyBonusXp.toLong())
      }
    }
  }

  public override suspend fun insertIfAbsent(row: DailyCompletionEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfDailyCompletionEntity.insertAndReturnId(_connection, row)
    _result
  }

  public override suspend fun `get`(utcDate: String, difficulty: String): DailyCompletionEntity? {
    val _sql: String = "SELECT * FROM daily_completion WHERE utcDate = ? AND difficulty = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, utcDate)
        _argIndex = 2
        _stmt.bindText(_argIndex, difficulty)
        val _columnIndexOfUtcDate: Int = getColumnIndexOrThrow(_stmt, "utcDate")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfElapsedActiveMillis: Int = getColumnIndexOrThrow(_stmt, "elapsedActiveMillis")
        val _columnIndexOfMistakeCount: Int = getColumnIndexOrThrow(_stmt, "mistakeCount")
        val _columnIndexOfHintCount: Int = getColumnIndexOrThrow(_stmt, "hintCount")
        val _columnIndexOfCompletedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "completedAtEpochMillis")
        val _columnIndexOfDailyBonusXp: Int = getColumnIndexOrThrow(_stmt, "dailyBonusXp")
        val _result: DailyCompletionEntity?
        if (_stmt.step()) {
          val _tmpUtcDate: String
          _tmpUtcDate = _stmt.getText(_columnIndexOfUtcDate)
          val _tmpDifficulty: String
          _tmpDifficulty = _stmt.getText(_columnIndexOfDifficulty)
          val _tmpSessionId: String
          _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          val _tmpElapsedActiveMillis: Long
          _tmpElapsedActiveMillis = _stmt.getLong(_columnIndexOfElapsedActiveMillis)
          val _tmpMistakeCount: Int
          _tmpMistakeCount = _stmt.getLong(_columnIndexOfMistakeCount).toInt()
          val _tmpHintCount: Int
          _tmpHintCount = _stmt.getLong(_columnIndexOfHintCount).toInt()
          val _tmpCompletedAtEpochMillis: Long
          _tmpCompletedAtEpochMillis = _stmt.getLong(_columnIndexOfCompletedAtEpochMillis)
          val _tmpDailyBonusXp: Int
          _tmpDailyBonusXp = _stmt.getLong(_columnIndexOfDailyBonusXp).toInt()
          _result = DailyCompletionEntity(_tmpUtcDate,_tmpDifficulty,_tmpSessionId,_tmpElapsedActiveMillis,_tmpMistakeCount,_tmpHintCount,_tmpCompletedAtEpochMillis,_tmpDailyBonusXp)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAll(): Flow<List<DailyCompletionEntity>> {
    val _sql: String = "SELECT * FROM daily_completion ORDER BY utcDate DESC, difficulty ASC"
    return createFlow(__db, false, arrayOf("daily_completion")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfUtcDate: Int = getColumnIndexOrThrow(_stmt, "utcDate")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfElapsedActiveMillis: Int = getColumnIndexOrThrow(_stmt, "elapsedActiveMillis")
        val _columnIndexOfMistakeCount: Int = getColumnIndexOrThrow(_stmt, "mistakeCount")
        val _columnIndexOfHintCount: Int = getColumnIndexOrThrow(_stmt, "hintCount")
        val _columnIndexOfCompletedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "completedAtEpochMillis")
        val _columnIndexOfDailyBonusXp: Int = getColumnIndexOrThrow(_stmt, "dailyBonusXp")
        val _result: MutableList<DailyCompletionEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: DailyCompletionEntity
          val _tmpUtcDate: String
          _tmpUtcDate = _stmt.getText(_columnIndexOfUtcDate)
          val _tmpDifficulty: String
          _tmpDifficulty = _stmt.getText(_columnIndexOfDifficulty)
          val _tmpSessionId: String
          _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          val _tmpElapsedActiveMillis: Long
          _tmpElapsedActiveMillis = _stmt.getLong(_columnIndexOfElapsedActiveMillis)
          val _tmpMistakeCount: Int
          _tmpMistakeCount = _stmt.getLong(_columnIndexOfMistakeCount).toInt()
          val _tmpHintCount: Int
          _tmpHintCount = _stmt.getLong(_columnIndexOfHintCount).toInt()
          val _tmpCompletedAtEpochMillis: Long
          _tmpCompletedAtEpochMillis = _stmt.getLong(_columnIndexOfCompletedAtEpochMillis)
          val _tmpDailyBonusXp: Int
          _tmpDailyBonusXp = _stmt.getLong(_columnIndexOfDailyBonusXp).toInt()
          _item = DailyCompletionEntity(_tmpUtcDate,_tmpDifficulty,_tmpSessionId,_tmpElapsedActiveMillis,_tmpMistakeCount,_tmpHintCount,_tmpCompletedAtEpochMillis,_tmpDailyBonusXp)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAll(): List<DailyCompletionEntity> {
    val _sql: String = "SELECT * FROM daily_completion ORDER BY utcDate DESC, difficulty ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfUtcDate: Int = getColumnIndexOrThrow(_stmt, "utcDate")
        val _columnIndexOfDifficulty: Int = getColumnIndexOrThrow(_stmt, "difficulty")
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfElapsedActiveMillis: Int = getColumnIndexOrThrow(_stmt, "elapsedActiveMillis")
        val _columnIndexOfMistakeCount: Int = getColumnIndexOrThrow(_stmt, "mistakeCount")
        val _columnIndexOfHintCount: Int = getColumnIndexOrThrow(_stmt, "hintCount")
        val _columnIndexOfCompletedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "completedAtEpochMillis")
        val _columnIndexOfDailyBonusXp: Int = getColumnIndexOrThrow(_stmt, "dailyBonusXp")
        val _result: MutableList<DailyCompletionEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: DailyCompletionEntity
          val _tmpUtcDate: String
          _tmpUtcDate = _stmt.getText(_columnIndexOfUtcDate)
          val _tmpDifficulty: String
          _tmpDifficulty = _stmt.getText(_columnIndexOfDifficulty)
          val _tmpSessionId: String
          _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          val _tmpElapsedActiveMillis: Long
          _tmpElapsedActiveMillis = _stmt.getLong(_columnIndexOfElapsedActiveMillis)
          val _tmpMistakeCount: Int
          _tmpMistakeCount = _stmt.getLong(_columnIndexOfMistakeCount).toInt()
          val _tmpHintCount: Int
          _tmpHintCount = _stmt.getLong(_columnIndexOfHintCount).toInt()
          val _tmpCompletedAtEpochMillis: Long
          _tmpCompletedAtEpochMillis = _stmt.getLong(_columnIndexOfCompletedAtEpochMillis)
          val _tmpDailyBonusXp: Int
          _tmpDailyBonusXp = _stmt.getLong(_columnIndexOfDailyBonusXp).toInt()
          _item = DailyCompletionEntity(_tmpUtcDate,_tmpDifficulty,_tmpSessionId,_tmpElapsedActiveMillis,_tmpMistakeCount,_tmpHintCount,_tmpCompletedAtEpochMillis,_tmpDailyBonusXp)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
