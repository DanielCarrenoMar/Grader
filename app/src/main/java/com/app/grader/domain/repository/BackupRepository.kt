package com.app.grader.domain.repository

import com.app.grader.domain.model.backup.AppBackupData
import com.app.grader.domain.model.backup.BackupImportSummary
import com.app.grader.domain.model.backup.SyncEntityType
import com.app.grader.domain.model.backup.SyncHistoryData

interface BackupRepository {
    suspend fun buildBackupSnapshot(appVersion: String): AppBackupData
    suspend fun buildSyncHistory(): SyncHistoryData
    suspend fun exportToJson(appVersion: String): String
    suspend fun importFromJson(rawJson: String): Result<BackupImportSummary>
    suspend fun applyBackupData(data: AppBackupData): Result<BackupImportSummary>
    suspend fun applyMergedState(data: AppBackupData, history: SyncHistoryData): Result<BackupImportSummary>
    suspend fun recordTombstone(entityType: SyncEntityType, entityId: Int, deletedAtEpochMillis: Long = System.currentTimeMillis())
}
