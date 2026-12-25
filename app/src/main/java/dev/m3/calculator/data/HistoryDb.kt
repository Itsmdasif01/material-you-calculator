package dev.m3.calculator.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "history_entries")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expression: String,
    val result: String,
    val timestamp: Long,
    val note: String = "",
    val pinned: Boolean = false
)

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history_entries ORDER BY pinned DESC, timestamp DESC")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Query(
        """
        SELECT * FROM history_entries
        WHERE expression LIKE '%' || :query || '%'
           OR result LIKE '%' || :query || '%'
           OR note LIKE '%' || :query || '%'
        ORDER BY pinned DESC, timestamp DESC
        """
    )
    fun search(query: String): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history_entries ORDER BY pinned DESC, timestamp DESC")
    suspend fun getAllOnce(): List<HistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<HistoryEntity>)

    @Query("UPDATE history_entries SET note = :note WHERE id = :id")
    suspend fun updateNote(id: Long, note: String)

    @Query("UPDATE history_entries SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM history_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history_entries")
    suspend fun clearAll()

    @Query("DELETE FROM history_entries WHERE expression = :expr AND result = :res AND pinned = 0 AND note = ''")
    suspend fun deleteDuplicates(expr: String, res: String)

    @Query("SELECT COUNT(*) FROM history_entries")
    suspend fun count(): Int
}

@Database(entities = [HistoryEntity::class], version = 1, exportSchema = false)
abstract class CalcDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
}
