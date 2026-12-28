package com.app.grader.infrastructure.sync

import com.app.grader.domain.model.backup.SyncEntityType
import com.app.grader.domain.model.backup.SyncOperation
import com.app.grader.infrastructure.database.dao.SyncChangeLogDao
import com.app.grader.infrastructure.database.entitites.SyncChangeLogEntity
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Registra cada alta, edición y eliminación local en `sync_change_log`
 * y programa una sincronización con debounce hacia Google Drive.
 */
interface SyncChangeRecorder {
    suspend fun record(
        entityType: SyncEntityType,
        entitySyncId: String,
        operation: SyncOperation,
        timestampEpochMillis: Long = System.currentTimeMillis(),
        summary: String? = null,
    )

    fun notifyLocalDataChanged()
}

object NoOpSyncChangeRecorder : SyncChangeRecorder {
    override suspend fun record(
        entityType: SyncEntityType,
        entitySyncId: String,
        operation: SyncOperation,
        timestampEpochMillis: Long,
        summary: String?,
    ) = Unit

    override fun notifyLocalDataChanged() = Unit
}

@Singleton
class DefaultSyncChangeRecorder @Inject constructor(
    private val syncChangeLogDao: SyncChangeLogDao,
    private val syncMetadataStore: SyncMetadataStore,
    private val driveSyncScheduler: DriveSyncScheduler,
) : SyncChangeRecorder {

    override suspend fun record(
        entityType: SyncEntityType,
        entitySyncId: String,
        operation: SyncOperation,
        timestampEpochMillis: Long,
        summary: String?,
    ) {
        if (entitySyncId.isBlank()) return
        val deviceId = syncMetadataStore.getOrCreateDeviceId()
        syncChangeLogDao.insertEvent(
            SyncChangeLogEntity(
                eventId = UUID.randomUUID().toString(),
                entityType = entityType.name,
                entitySyncId = entitySyncId,
                operation = operation.name,
                timestampEpochMillis = timestampEpochMillis,
                sourceId = "device:$deviceId",
                summary = summary,
            )
        )
    }

    override fun notifyLocalDataChanged() {
        if (syncMetadataStore.isDriveConnected() &&
            syncMetadataStore.isDriveSyncEnabled() &&
            syncMetadataStore.isDriveAutoSyncEnabled()
        ) {
            driveSyncScheduler.scheduleDebouncedSync()
        }
    }
}
