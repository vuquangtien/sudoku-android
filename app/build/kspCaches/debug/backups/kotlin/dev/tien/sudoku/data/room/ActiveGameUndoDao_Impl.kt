package dev.tien.sudoku.`data`.room

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Int
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class ActiveGameUndoDao_Impl(
  __db: RoomDatabase,
) : ActiveGameUndoDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfActiveGameUndoEntity: EntityInsertAdapter<ActiveGameUndoEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfActiveGameUndoEntity = object : EntityInsertAdapter<ActiveGameUndoEntity>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `active_game_undo` (`sessionId`,`stepIndex`,`board`,`noteMasks`,`selectedCell`,`inputMode`) VALUES (?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: ActiveGameUndoEntity) {
        statement.bindText(1, entity.sessionId)
        statement.bindLong(2, entity.stepIndex.toLong())
        statement.bindText(3, entity.board)
        statement.bindText(4, entity.noteMasks)
        val _tmpSelectedCell: Int? = entity.selectedCell
        if (_tmpSelectedCell == null) {
          statement.bindNull(5)
        } else {
          statement.bindLong(5, _tmpSelectedCell.toLong())
        }
        statement.bindText(6, entity.inputMode)
      }
    }
  }

  public override suspend fun insertAll(entities: List<ActiveGameUndoEntity>): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfActiveGameUndoEntity.insert(_connection, entities)
  }

  public override suspend fun getForSession(sessionId: String): List<ActiveGameUndoEntity> {
    val _sql: String = "SELECT * FROM active_game_undo WHERE sessionId = ? ORDER BY stepIndex ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, sessionId)
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfStepIndex: Int = getColumnIndexOrThrow(_stmt, "stepIndex")
        val _columnIndexOfBoard: Int = getColumnIndexOrThrow(_stmt, "board")
        val _columnIndexOfNoteMasks: Int = getColumnIndexOrThrow(_stmt, "noteMasks")
        val _columnIndexOfSelectedCell: Int = getColumnIndexOrThrow(_stmt, "selectedCell")
        val _columnIndexOfInputMode: Int = getColumnIndexOrThrow(_stmt, "inputMode")
        val _result: MutableList<ActiveGameUndoEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: ActiveGameUndoEntity
          val _tmpSessionId: String
          _tmpSessionId = _stmt.getText(_columnIndexOfSessionId)
          val _tmpStepIndex: Int
          _tmpStepIndex = _stmt.getLong(_columnIndexOfStepIndex).toInt()
          val _tmpBoard: String
          _tmpBoard = _stmt.getText(_columnIndexOfBoard)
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
          _item = ActiveGameUndoEntity(_tmpSessionId,_tmpStepIndex,_tmpBoard,_tmpNoteMasks,_tmpSelectedCell,_tmpInputMode)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteForSession(sessionId: String) {
    val _sql: String = "DELETE FROM active_game_undo WHERE sessionId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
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
