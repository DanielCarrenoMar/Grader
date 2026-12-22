package com.app.grader.infrastructure.database.entitites

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sync_change_log",
    indices = [
        Index(value = ["entity_type", "entity_sync_id", "timestamp_epoch_millis"]),
        Index(value = ["timestamp_epoch_millis"]),
    ],
)
data class SyncChangeLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "event_id") val eventId: String,
    @ColumnInfo(name = "entity_type") val entityType: String,
    @ColumnInfo(name = "entity_sync_id") val entitySyncId: String,
    @ColumnInfo(name = "operation") val operation: String,
    @ColumnInfo(name = "timestamp_epoch_millis") val timestampEpochMillis: Long,
    @ColumnInfo(name = "source_id") val sourceId: String,
    @ColumnInfo(name = "summary") val summary: String? = null,
)
