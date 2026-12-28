package com.app.grader.domain.repository

import com.app.grader.domain.model.backup.BackupImportSummary

data class DriveBackupFile(
    val id: String,
    val name: String,
    val weekKey: String,
    val modifiedTimeEpochMillis: Long,
    val sizeBytes: Long,
)

data class DriveSyncStatus(
    val isAuthConfigured: Boolean,
    val isConnected: Boolean,
    val accountEmail: String?,
    val isSyncEnabled: Boolean,
    val isAutoSyncEnabled: Boolean = false,
    val lastSyncEpochMillis: Long,
    val lastError: String?,
)

sealed interface DriveSyncResult {
    data class Success(val syncedAtEpochMillis: Long, val backupCreated: Boolean) : DriveSyncResult
    data class NotConfigured(val reason: String) : DriveSyncResult
    data class NotSignedIn(val reason: String) : DriveSyncResult
    data class Error(val message: String, val cause: Throwable? = null) : DriveSyncResult
}

interface DriveAuthProvider {
    val isConfigured: Boolean
    suspend fun getAccessToken(): String?
    suspend fun getAccountEmail(): String?
    suspend fun signOut()
}

interface DriveSyncRepository {
    fun getStatus(): DriveSyncStatus
    fun setSyncEnabled(enabled: Boolean)
    fun setAutoSyncEnabled(enabled: Boolean)
    suspend fun syncNow(appVersion: String): DriveSyncResult
    suspend fun listWeeklyBackups(): Result<List<DriveBackupFile>>
    suspend fun restoreWeeklyBackup(fileId: String): Result<BackupImportSummary>
    suspend fun disconnect()
}
