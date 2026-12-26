package com.app.grader.infrastructure.database.entitites

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "semester",
    indices = [Index(value = ["sync_id"], unique = true)],
)
data class SemesterEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Int = 0,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "sync_id") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0L,
    @ColumnInfo(name = "external_source") val externalSource: String? = null,
)
