package dev.tien.sudoku.`data`.room

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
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
public class TutorialProgressDao_Impl(
  __db: RoomDatabase,
) : TutorialProgressDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfTutorialProgressEntity: EntityInsertAdapter<TutorialProgressEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfTutorialProgressEntity = object : EntityInsertAdapter<TutorialProgressEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `tutorial_progress` (`tutorialId`,`completedCheckpoints`,`isCompleted`,`updatedAtEpochMillis`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: TutorialProgressEntity) {
        statement.bindText(1, entity.tutorialId)
        statement.bindLong(2, entity.completedCheckpoints.toLong())
        val _tmp: Int = if (entity.isCompleted) 1 else 0
        statement.bindLong(3, _tmp.toLong())
        statement.bindLong(4, entity.updatedAtEpochMillis)
      }
    }
  }

  public override suspend fun save(progress: TutorialProgressEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfTutorialProgressEntity.insert(_connection, progress)
  }

  public override suspend fun getAll(): List<TutorialProgressEntity> {
    val _sql: String = "SELECT * FROM tutorial_progress"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfTutorialId: Int = getColumnIndexOrThrow(_stmt, "tutorialId")
        val _columnIndexOfCompletedCheckpoints: Int = getColumnIndexOrThrow(_stmt, "completedCheckpoints")
        val _columnIndexOfIsCompleted: Int = getColumnIndexOrThrow(_stmt, "isCompleted")
        val _columnIndexOfUpdatedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "updatedAtEpochMillis")
        val _result: MutableList<TutorialProgressEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: TutorialProgressEntity
          val _tmpTutorialId: String
          _tmpTutorialId = _stmt.getText(_columnIndexOfTutorialId)
          val _tmpCompletedCheckpoints: Int
          _tmpCompletedCheckpoints = _stmt.getLong(_columnIndexOfCompletedCheckpoints).toInt()
          val _tmpIsCompleted: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsCompleted).toInt()
          _tmpIsCompleted = _tmp != 0
          val _tmpUpdatedAtEpochMillis: Long
          _tmpUpdatedAtEpochMillis = _stmt.getLong(_columnIndexOfUpdatedAtEpochMillis)
          _item = TutorialProgressEntity(_tmpTutorialId,_tmpCompletedCheckpoints,_tmpIsCompleted,_tmpUpdatedAtEpochMillis)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observeAll(): Flow<List<TutorialProgressEntity>> {
    val _sql: String = "SELECT * FROM tutorial_progress"
    return createFlow(__db, false, arrayOf("tutorial_progress")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfTutorialId: Int = getColumnIndexOrThrow(_stmt, "tutorialId")
        val _columnIndexOfCompletedCheckpoints: Int = getColumnIndexOrThrow(_stmt, "completedCheckpoints")
        val _columnIndexOfIsCompleted: Int = getColumnIndexOrThrow(_stmt, "isCompleted")
        val _columnIndexOfUpdatedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "updatedAtEpochMillis")
        val _result: MutableList<TutorialProgressEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: TutorialProgressEntity
          val _tmpTutorialId: String
          _tmpTutorialId = _stmt.getText(_columnIndexOfTutorialId)
          val _tmpCompletedCheckpoints: Int
          _tmpCompletedCheckpoints = _stmt.getLong(_columnIndexOfCompletedCheckpoints).toInt()
          val _tmpIsCompleted: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsCompleted).toInt()
          _tmpIsCompleted = _tmp != 0
          val _tmpUpdatedAtEpochMillis: Long
          _tmpUpdatedAtEpochMillis = _stmt.getLong(_columnIndexOfUpdatedAtEpochMillis)
          _item = TutorialProgressEntity(_tmpTutorialId,_tmpCompletedCheckpoints,_tmpIsCompleted,_tmpUpdatedAtEpochMillis)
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
