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
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class PlayerProfileDao_Impl(
  __db: RoomDatabase,
) : PlayerProfileDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfPlayerProfileEntity: EntityInsertAdapter<PlayerProfileEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfPlayerProfileEntity = object : EntityInsertAdapter<PlayerProfileEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `player_profile` (`profileId`,`totalXp`,`updatedAtEpochMillis`) VALUES (?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: PlayerProfileEntity) {
        statement.bindLong(1, entity.profileId.toLong())
        statement.bindLong(2, entity.totalXp)
        statement.bindLong(3, entity.updatedAtEpochMillis)
      }
    }
  }

  public override suspend fun save(profile: PlayerProfileEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfPlayerProfileEntity.insert(_connection, profile)
  }

  public override suspend fun `get`(): PlayerProfileEntity? {
    val _sql: String = "SELECT * FROM player_profile WHERE profileId = 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfProfileId: Int = getColumnIndexOrThrow(_stmt, "profileId")
        val _columnIndexOfTotalXp: Int = getColumnIndexOrThrow(_stmt, "totalXp")
        val _columnIndexOfUpdatedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "updatedAtEpochMillis")
        val _result: PlayerProfileEntity?
        if (_stmt.step()) {
          val _tmpProfileId: Int
          _tmpProfileId = _stmt.getLong(_columnIndexOfProfileId).toInt()
          val _tmpTotalXp: Long
          _tmpTotalXp = _stmt.getLong(_columnIndexOfTotalXp)
          val _tmpUpdatedAtEpochMillis: Long
          _tmpUpdatedAtEpochMillis = _stmt.getLong(_columnIndexOfUpdatedAtEpochMillis)
          _result = PlayerProfileEntity(_tmpProfileId,_tmpTotalXp,_tmpUpdatedAtEpochMillis)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun observe(): Flow<PlayerProfileEntity?> {
    val _sql: String = "SELECT * FROM player_profile WHERE profileId = 1"
    return createFlow(__db, false, arrayOf("player_profile")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfProfileId: Int = getColumnIndexOrThrow(_stmt, "profileId")
        val _columnIndexOfTotalXp: Int = getColumnIndexOrThrow(_stmt, "totalXp")
        val _columnIndexOfUpdatedAtEpochMillis: Int = getColumnIndexOrThrow(_stmt, "updatedAtEpochMillis")
        val _result: PlayerProfileEntity?
        if (_stmt.step()) {
          val _tmpProfileId: Int
          _tmpProfileId = _stmt.getLong(_columnIndexOfProfileId).toInt()
          val _tmpTotalXp: Long
          _tmpTotalXp = _stmt.getLong(_columnIndexOfTotalXp)
          val _tmpUpdatedAtEpochMillis: Long
          _tmpUpdatedAtEpochMillis = _stmt.getLong(_columnIndexOfUpdatedAtEpochMillis)
          _result = PlayerProfileEntity(_tmpProfileId,_tmpTotalXp,_tmpUpdatedAtEpochMillis)
        } else {
          _result = null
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
