package com.example.intervalalarm.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "alarm_history")
data class AlarmHistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "FIRED",
    val initialTimeAloneSeconds: Long = 0,
    val elapsedTimeSeconds: Long = 0,
    val actualDurationSeconds: Long? = null
)

@Dao
interface AlarmHistoryDao {

    @Query("SELECT * FROM alarm_history ORDER BY timestamp DESC")
    fun getAll(): Flow<List<AlarmHistoryEntry>>

    @Insert
    suspend fun insert(entry: AlarmHistoryEntry): Long

    @Query("UPDATE alarm_history SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("UPDATE alarm_history SET status = :status, elapsedTimeSeconds = :elapsedTimeSeconds WHERE id = :id")
    suspend fun updateOutcome(id: Long, status: String, elapsedTimeSeconds: Long)

    @Query("UPDATE alarm_history SET actualDurationSeconds = :actualDurationSeconds WHERE id = :id")
    suspend fun updateActualDuration(id: Long, actualDurationSeconds: Long?)

    @Query("DELETE FROM alarm_history WHERE timestamp < :cutoffMillis")
    suspend fun deleteBefore(cutoffMillis: Long)

    @Query("DELETE FROM alarm_history")
    suspend fun clearAll()
}

@Database(entities = [AlarmHistoryEntry::class], version = 3, exportSchema = false)
abstract class AlarmHistoryDatabase : RoomDatabase() {
    abstract fun dao(): AlarmHistoryDao

    companion object {
        @Volatile private var INSTANCE: AlarmHistoryDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE alarm_history ADD COLUMN actualDurationSeconds INTEGER")
            }
        }

        fun get(ctx: Context): AlarmHistoryDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    ctx.applicationContext,
                    AlarmHistoryDatabase::class.java,
                    "alarm_history.db"
                ).addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build().also { INSTANCE = it }
            }
    }
}
