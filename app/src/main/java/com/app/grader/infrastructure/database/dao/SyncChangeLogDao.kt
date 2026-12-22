package com.app.grader.infrastructure.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.app.grader.infrastructure.database.entitites.SyncChangeLogEntity

@Dao
interface SyncChangeLogDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEvent(event: SyncChangeLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEvents(events: List<SyncChangeLogEntity>): List<Long>

    @Query("SELECT * FROM sync_change_log ORDER BY timestamp_epoch_millis DESC, event_id ASC")
    suspend fun getAllEvents(): List<SyncChangeLogEntity>

    @Query(
        """
        SELECT * FROM sync_change_log
        WHERE operation = 'DELETE'
        ORDER BY timestamp_epoch_millis DESC
        """
    )
    suspend fun getAllDeleteEvents(): List<SyncChangeLogEntity>

    @Query("DELETE FROM sync_change_log")
    suspend fun deleteAllEvents(): Int

    @Query("DELETE FROM sync_change_log WHERE timestamp_epoch_millis < :cutoffEpochMillis")
    suspend fun pruneBefore(cutoffEpochMillis: Long): Int
}
