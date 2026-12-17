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
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class AchievementProgressDao_Impl(
  __db: RoomDatabase,
) : AchievementProgressDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfAchievementProgressEntity:
      EntityInsertAdapter<AchievementProgressEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfAchievementProgressEntity = object : EntityInsertAdapter<AchievementProgressEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `achievement_progress` (`achievementId`,`progress`,`unlockedAtEpochMillis`,`updatedAtEpochMillis`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AchievementProgressEntity) {
        statement.bindText(1, entity.achievementId)
        statement.bindLong(2, entity.progress.toLong())
        val _tmpUnlockedAtEpochMillis: Long? = entity.unlockedAtEpochMillis
        if (_tmpUnlockedAtEpochMillis == null) {
          statement.bindNull(3)
        } else {
          statement.bindLong(3, _tmpUnlockedAtEpochMillis)
        }
        statement.bindLong(4, entity.updatedAtEpochMillis)
      }
    }
  }

  public override suspend fun saveAll(rows: List<AchievementProgressEntity>): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAchievementProgressEntity.insert(_connection, rows)
  }

  public override suspend fun getAll(): List<AchievementProgressEntity> {
    val _sql: String = "SELECT * FROM achievement_progress"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfAchievementId: Int = getColumnIndexOrThrow(_stmt, "achievementId")
        val _columnIndexOfProgress: Int = getColumnIndexOrThrow(_stmt, "progress")
        val _columnIndexOfUnlockedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "unlockedAtEpochMillis")
        val _columnIndexOfUpdatedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "updatedAtEpochMillis")
        val _result: MutableList<AchievementProgressEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AchievementProgressEntity
          val _tmpAchievementId: String
          _tmpAchievementId = _stmt.getText(_columnIndexOfAchievementId)
          val _tmpProgress: Int
          _tmpProgress = _stmt.getLong(_columnIndexOfProgress).toInt()
          val _tmpUnlockedAtEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfUnlockedAtEpochMillis)) {
            _tmpUnlockedAtEpochMillis = null
          } else {
            _tmpUnlockedAtEpochMillis = _stmt.getLong(_columnIndexOfUnlockedAtEpochMillis)
          }
          val _tmpUpdatedAtEpochMillis: Long
          _tmpUpdatedAtEpochMillis = _stmt.getLong(_columnIndexOfUpdatedAtEpochMillis)
          _item = AchievementProgressEntity(_tmpAchievementId,_tmpProgress,_tmpUnlockedAtEpochMillis,_tmpUpdatedAtEpochMillis)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAll(): Flow<List<AchievementProgressEntity>> {
    val _sql: String = "SELECT * FROM achievement_progress"
    return createFlow(__db, false, arrayOf("achievement_progress")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfAchievementId: Int = getColumnIndexOrThrow(_stmt, "achievementId")
        val _columnIndexOfProgress: Int = getColumnIndexOrThrow(_stmt, "progress")
        val _columnIndexOfUnlockedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "unlockedAtEpochMillis")
        val _columnIndexOfUpdatedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "updatedAtEpochMillis")
        val _result: MutableList<AchievementProgressEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AchievementProgressEntity
          val _tmpAchievementId: String
          _tmpAchievementId = _stmt.getText(_columnIndexOfAchievementId)
          val _tmpProgress: Int
          _tmpProgress = _stmt.getLong(_columnIndexOfProgress).toInt()
          val _tmpUnlockedAtEpochMillis: Long?
          if (_stmt.isNull(_columnIndexOfUnlockedAtEpochMillis)) {
            _tmpUnlockedAtEpochMillis = null
          } else {
            _tmpUnlockedAtEpochMillis = _stmt.getLong(_columnIndexOfUnlockedAtEpochMillis)
          }
          val _tmpUpdatedAtEpochMillis: Long
          _tmpUpdatedAtEpochMillis = _stmt.getLong(_columnIndexOfUpdatedAtEpochMillis)
          _item = AchievementProgressEntity(_tmpAchievementId,_tmpProgress,_tmpUnlockedAtEpochMillis,_tmpUpdatedAtEpochMillis)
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
