package com.app.grader.ui.pages.config.backupAndSync

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.grader.domain.model.backup.BackupImportSummary
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.repository.BackupRepository
import com.app.grader.domain.repository.DriveBackupFile
import com.app.grader.domain.repository.DriveSyncRepository
import com.app.grader.domain.repository.DriveSyncResult
import com.app.grader.domain.repository.DriveSyncStatus
import com.app.grader.infrastructure.sync.DriveSyncScheduler
import com.app.grader.infrastructure.sync.GoogleDriveAuthProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class BackupAndSyncViewModel @Inject constructor(
    private val appConfigRepository: AppConfigRepository,
    private val backupRepository: BackupRepository,
    private val driveSyncRepository: DriveSyncRepository,
    private val driveSyncScheduler: DriveSyncScheduler,
    private val googleDriveAuthProvider: GoogleDriveAuthProvider,
) : ViewModel() {

    fun getLanguageTag(): String = appConfigRepository.getLanguageTag()

    val isExporting = mutableStateOf(false)
    val isImporting = mutableStateOf(false)
    val isSyncing = mutableStateOf(false)
    val isLoadingBackups = mutableStateOf(false)
    val driveStatus = mutableStateOf(driveSyncRepository.getStatus())
    val weeklyBackups = mutableStateOf<List<DriveBackupFile>>(emptyList())

    fun defaultExportFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
        return "grader_backup_$date.json"
    }

    fun refreshDriveStatus() {
        driveStatus.value = driveSyncRepository.getStatus()
    }

    fun createGoogleAccountPickerIntent(): Intent =
        googleDriveAuthProvider.buildAccountPickerIntent()

    fun connectGoogleDrive(
        accountEmail: String? = null,
        onNeedsConsent: (IntentSender) -> Unit,
        onConnected: () -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            try {
                val result = googleDriveAuthProvider.requestAuthorization(accountEmail)
                if (result.hasResolution()) {
                    val intentSender = result.pendingIntent?.intentSender
                    if (intentSender != null) {
                        onNeedsConsent(intentSender)
                    } else {
                        onError("Authorization requires user action but returned no intent")
                    }
                } else {
                    refreshDriveStatus()
                    if (isAutoSyncReady(driveStatus.value)) {
                        driveSyncScheduler.enqueueImmediateSync()
                    }
                    onConnected()
                }
            } catch (e: Exception) {
                onError(e.message ?: "Unknown authorization error")
            }
        }
    }

    fun handleDriveAuthResult(
        data: Intent?,
        onConnected: () -> Unit,
        onError: (String) -> Unit,
    ) {
        googleDriveAuthProvider.handleAuthorizationActivityResult(data).fold(
            onSuccess = {
                refreshDriveStatus()
                if (isAutoSyncReady(driveStatus.value)) {
                    driveSyncScheduler.enqueueImmediateSync()
                }
                onConnected()
            },
            onFailure = { error ->
                onError(error.message ?: "Authorization failed")
            },
        )
    }

    fun disconnectGoogleDrive(onDisconnected: () -> Unit) {
        viewModelScope.launch {
            driveSyncScheduler.cancelAll()
            driveSyncRepository.disconnect()
            weeklyBackups.value = emptyList()
            refreshDriveStatus()
            onDisconnected()
        }
    }

    fun exportToUri(
        context: Context,
        uri: Uri,
        appVersion: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (isExporting.value) return
        isExporting.value = true
        viewModelScope.launch {
            try {
                val jsonContent = backupRepository.exportToJson(appVersion)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(jsonContent.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Could not open destination file")
                }
                onSuccess()
            } catch (e: Exception) {
                onError(e.message ?: "Unknown export error")
            } finally {
                isExporting.value = false
            }
        }
    }

    fun importFromUri(
        context: Context,
        uri: Uri,
        onSuccess: (BackupImportSummary) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (isImporting.value) return
        isImporting.value = true
        viewModelScope.launch {
            try {
                val rawJson = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Could not open selected file")
                }
                backupRepository.importFromJson(rawJson).fold(
                    onSuccess = { summary ->
                        val currentStatus = driveSyncRepository.getStatus()
                        driveStatus.value = currentStatus
                        if (isAutoSyncReady(currentStatus)) {
                            driveSyncScheduler.enqueueImmediateSync()
                        }
                        onSuccess(summary)
                    },
                    onFailure = { error ->
                        onError(error.message ?: "Invalid backup file")
                    },
                )
            } catch (e: Exception) {
                onError(e.message ?: "Unknown import error")
            } finally {
                isImporting.value = false
            }
        }
    }

    fun setDriveSyncEnabled(enabled: Boolean) {
        driveSyncRepository.setSyncEnabled(enabled)
        if (!enabled) {
            driveSyncScheduler.cancelAll()
        }
        refreshDriveStatus()
    }

    fun setDriveAutoSyncEnabled(enabled: Boolean) {
        driveSyncRepository.setAutoSyncEnabled(enabled)
        val updatedStatus = driveSyncRepository.getStatus()
        if (enabled && isAutoSyncReady(updatedStatus)) {
            driveSyncScheduler.enqueueImmediateSync()
        } else if (!enabled) {
            driveSyncScheduler.cancelAll()
        }
        driveStatus.value = updatedStatus
    }

    private fun isAutoSyncReady(status: DriveSyncStatus): Boolean =
        status.isAuthConfigured && status.isConnected && status.isSyncEnabled && status.isAutoSyncEnabled

    fun syncDriveNow(
        appVersion: String,
        onSuccess: (backupCreated: Boolean) -> Unit,
        onNotReady: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (isSyncing.value) return
        isSyncing.value = true
        viewModelScope.launch {
            try {
                when (val result = driveSyncRepository.syncNow(appVersion)) {
                    is DriveSyncResult.Success -> onSuccess(result.backupCreated)
                    is DriveSyncResult.NotConfigured -> onNotReady(result.reason)
                    is DriveSyncResult.NotSignedIn -> onNotReady(result.reason)
                    is DriveSyncResult.Error -> onError(result.message)
                }
                refreshDriveStatus()
            } finally {
                isSyncing.value = false
            }
        }
    }

    fun loadWeeklyBackups(onError: (String) -> Unit = {}) {
        if (isLoadingBackups.value) return
        isLoadingBackups.value = true
        viewModelScope.launch {
            driveSyncRepository.listWeeklyBackups().fold(
                onSuccess = { backups -> weeklyBackups.value = backups },
                onFailure = { error ->
                    weeklyBackups.value = emptyList()
                    onError(error.message ?: "Failed to load backups")
                },
            )
            isLoadingBackups.value = false
        }
    }

    fun restoreWeeklyBackup(
        fileId: String,
        onSuccess: (BackupImportSummary) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (isImporting.value) return
        isImporting.value = true
        viewModelScope.launch {
            driveSyncRepository.restoreWeeklyBackup(fileId).fold(
                onSuccess = { summary ->
                    val currentStatus = driveSyncRepository.getStatus()
                    driveStatus.value = currentStatus
                    if (isAutoSyncReady(currentStatus)) {
                        driveSyncScheduler.scheduleDebouncedSync()
                    }
                    onSuccess(summary)
                },
                onFailure = { error -> onError(error.message ?: "Failed to restore backup") },
            )
            isImporting.value = false
        }
    }

    fun formatTimestamp(epochMillis: Long): String {
        if (epochMillis <= 0L) return ""
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(epochMillis))
    }
}
