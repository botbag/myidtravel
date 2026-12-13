package com.agenttim1.v27_6.data.local

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "leg01_records")
data class Leg01RecordEntity(
    @PrimaryKey val recordId: String,
    val sectionOwner: String,
    val fieldLabel: String,
    val fieldValue: String,
    val isNumericNominal: Boolean,
    val priorityTag: String,
    val isDone: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "offline_sync_queue")
data class SyncQueueEntity(
    @PrimaryKey val opId: String,
    val ownerAgent: String,
    val legCode: String,
    val actionType: String,
    val payloadSummary: String,
    val versionTag: String,
    val syncStatus: String,
    val timestampEpochMs: Long
)

@Dao
interface TripDao {
    @Query("SELECT * FROM leg01_records ORDER BY recordId ASC")
    fun observeLeg01Records(): Flow<List<Leg01RecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<Leg01RecordEntity>)

    @Query("UPDATE leg01_records SET fieldValue = :newValue, updatedAtEpochMs = :ts WHERE recordId = :id")
    suspend fun updateFieldValue(id: String, newValue: String, ts: Long)

    @Query("UPDATE leg01_records SET isDone = :done, updatedAtEpochMs = :ts WHERE recordId = :id")
    suspend fun toggleDone(id: String, done: Boolean, ts: Long)

    @Query("SELECT * FROM offline_sync_queue ORDER BY timestampEpochMs DESC")
    fun observeSyncQueue(): Flow<List<SyncQueueEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueSyncOp(op: SyncQueueEntity)
}

@Database(
    entities = [Leg01RecordEntity::class, SyncQueueEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MasterTripDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao

    companion object {
        @Volatile
        private var INSTANCE: MasterTripDatabase? = null

        fun getInstance(context: Context): MasterTripDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MasterTripDatabase::class.java,
                    "agent_tim1_v27_6_github.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
