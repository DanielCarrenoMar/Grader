package com.app.grader.infrastructure.sync

import com.app.grader.domain.backup.BackupJsonCodec
import com.app.grader.domain.model.backup.BackupImportSummary
import com.app.grader.domain.model.backup.ExternalChangesFile
import com.app.grader.domain.model.backup.SyncHistoryData
import com.app.grader.domain.repository.BackupRepository
import com.app.grader.domain.repository.DriveAuthProvider
import com.app.grader.domain.repository.DriveBackupFile
import com.app.grader.domain.repository.DriveSyncRepository
import com.app.grader.domain.repository.DriveSyncResult
import com.app.grader.domain.repository.DriveSyncStatus
import com.app.grader.domain.sync.BackupMergeEngine
import com.app.grader.domain.sync.ExternalChangesProcessor
import com.app.grader.domain.sync.WeeklyBackupPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DriveSyncRepositoryImpl @Inject constructor(
    private val authProvider: DriveAuthProvider,
    private val driveClient: GoogleDriveRestClient,
    private val backupRepository: BackupRepository,
    private val syncMetadataStore: SyncMetadataStore,
) : DriveSyncRepository {

    private val syncMutex = Mutex()

    override fun getStatus(): DriveSyncStatus {
        val email = syncMetadataStore.getDriveAccountEmail()
        val isConnected = authProvider.isConfigured && (syncMetadataStore.isDriveConnected() || !email.isNullOrBlank())
        return DriveSyncStatus(
            isAuthConfigured = authProvider.isConfigured,
            isConnected = isConnected,
            accountEmail = email,
            isSyncEnabled = syncMetadataStore.isDriveSyncEnabled(),
            lastSyncEpochMillis = syncMetadataStore.getLastSyncEpochMillis(),
            lastError = syncMetadataStore.getLastSyncError(),
        )
    }

    override fun setSyncEnabled(enabled: Boolean) {
        syncMetadataStore.setDriveSyncEnabled(enabled)
    }

    override suspend fun syncNow(appVersion: String): DriveSyncResult = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            if (!authProvider.isConfigured) {
                return@withContext DriveSyncResult.NotConfigured(
                    "Google Drive OAuth credentials are not configured yet."
                )
            }
            val accessToken = authProvider.getAccessToken()
                ?: return@withContext DriveSyncResult.NotSignedIn("No active Google account session.")

            try {
                val accountEmail = authProvider.getAccountEmail()
                if (!accountEmail.isNullOrBlank()) {
                    syncMetadataStore.setDriveAccountEmail(accountEmail)
                }

                val rootFolderId = driveClient.findOrCreateFolder(accessToken, WeeklyBackupPolicy.ROOT_FOLDER_NAME)
                val dataFolderId = driveClient.findOrCreateFolder(accessToken, WeeklyBackupPolicy.DATA_FOLDER_NAME, rootFolderId)
                val backupFolderId = driveClient.findOrCreateFolder(accessToken, WeeklyBackupPolicy.BACKUP_FOLDER_NAME, rootFolderId)

                // Asegurar que el buzón external_changes.json exista (creado por Grader para scope drive.file)
                var externalFileMeta = driveClient.findFileByName(
                    accessToken = accessToken,
                    name = WeeklyBackupPolicy.EXTERNAL_CHANGES_FILE_NAME,
                    parentId = dataFolderId,
                )
                if (externalFileMeta == null) {
                    externalFileMeta = driveClient.uploadJsonFile(
                        accessToken = accessToken,
                        fileName = WeeklyBackupPolicy.EXTERNAL_CHANGES_FILE_NAME,
                        folderId = dataFolderId,
                        jsonContent = BackupJsonCodec.encodeExternalChanges(ExternalChangesFile()),
                        existingFileId = null,
                    )
                }

                var attempt = 0
                while (attempt < MAX_CONCURRENCY_RETRIES) {
                    attempt++
                    val nowMillis = System.currentTimeMillis()
                    val localSnapshot = backupRepository.buildBackupSnapshot(appVersion)
                    val localHistory = backupRepository.buildSyncHistory()

                    val remoteSyncMeta = driveClient.findFileByName(
                        accessToken = accessToken,
                        name = WeeklyBackupPolicy.SYNC_FILE_NAME,
                        parentId = dataFolderId,
                    )
                    val remoteHistoryMeta = driveClient.findFileByName(
                        accessToken = accessToken,
                        name = WeeklyBackupPolicy.HISTORY_FILE_NAME,
                        parentId = dataFolderId,
                    )
                    val remoteExternalMeta = externalFileMeta ?: driveClient.findFileByName(
                        accessToken = accessToken,
                        name = WeeklyBackupPolicy.EXTERNAL_CHANGES_FILE_NAME,
                        parentId = dataFolderId,
                    )

                    val remoteHistory = if (remoteHistoryMeta != null) {
                        val rawHistory = driveClient.downloadFileContent(accessToken, remoteHistoryMeta.id)
                        BackupJsonCodec.decodeHistory(rawHistory).getOrElse { SyncHistoryData() }
                    } else {
                        SyncHistoryData()
                    }

                    val mergeResult = if (remoteSyncMeta != null) {
                        val remoteRaw = driveClient.downloadFileContent(accessToken, remoteSyncMeta.id)
                        val decodedRemote = BackupJsonCodec.decode(remoteRaw).getOrElse {
                            syncMetadataStore.setLastSyncError(it.message)
                            return@withContext DriveSyncResult.Error(
                                message = "Failed to parse remote Drive backup: ${it.message}",
                                cause = it,
                            )
                        }
                        val directEditCheck = BackupMergeEngine.detectExternalDirectEdits(
                            remote = decodedRemote,
                            baselineHashes = syncMetadataStore.getEntityBaselineHashes(),
                            remoteModifiedTimeMillis = parseIsoTime(remoteSyncMeta.modifiedTime),
                            lastSyncEpochMillis = syncMetadataStore.getLastSyncEpochMillis(),
                        )
                        val enrichedRemoteHistory = if (directEditCheck.detectedEvents.isNotEmpty()) {
                            BackupMergeEngine.mergeHistory(
                                local = remoteHistory,
                                remote = SyncHistoryData(events = directEditCheck.detectedEvents),
                                nowMillis = nowMillis,
                            )
                        } else {
                            remoteHistory
                        }
                        BackupMergeEngine.mergeWithHistory(
                            local = localSnapshot,
                            remote = directEditCheck.backup,
                            localHistory = localHistory,
                            remoteHistory = enrichedRemoteHistory,
                            nowMillis = nowMillis,
                        )
                    } else {
                        BackupMergeEngine.mergeWithHistory(
                            local = localSnapshot,
                            remote = localSnapshot,
                            localHistory = localHistory,
                            remoteHistory = remoteHistory,
                            nowMillis = nowMillis,
                        )
                    }

                    // Procesar operaciones pendientes del buzón external_changes.json
                    val remoteExternalFile = if (remoteExternalMeta != null) {
                        val rawExternal = driveClient.downloadFileContent(accessToken, remoteExternalMeta.id)
                        BackupJsonCodec.decodeExternalChanges(rawExternal).getOrElse { ExternalChangesFile() }
                    } else {
                        ExternalChangesFile()
                    }
                    val externalResult = ExternalChangesProcessor.process(
                        currentBackup = mergeResult.backup,
                        currentHistory = mergeResult.history,
                        externalFile = remoteExternalFile,
                        nowMillis = nowMillis,
                    )

                    val finalBackup = externalResult.backup
                    val finalHistory = externalResult.history

                    // Control de concurrencia optimista: verificar que nadie más subió grader_sync.json mientras fusionábamos
                    if (remoteSyncMeta != null && !remoteSyncMeta.md5Checksum.isNullOrBlank()) {
                        val latestMeta = driveClient.getFileMetadata(accessToken, remoteSyncMeta.id)
                        if (latestMeta.md5Checksum != null && latestMeta.md5Checksum != remoteSyncMeta.md5Checksum) {
                            if (attempt < MAX_CONCURRENCY_RETRIES) {
                                continue
                            }
                        }
                    }

                    // Persistir el estado fusionado localmente
                    backupRepository.applyMergedState(finalBackup, finalHistory).getOrElse {
                        syncMetadataStore.setLastSyncError(it.message)
                        return@withContext DriveSyncResult.Error(
                            message = "Failed to apply merged Drive backup: ${it.message}",
                            cause = it,
                        )
                    }

                    val mergedJson = BackupJsonCodec.encode(finalBackup)
                    val uploadedSyncMeta = driveClient.uploadJsonFile(
                        accessToken = accessToken,
                        fileName = WeeklyBackupPolicy.SYNC_FILE_NAME,
                        folderId = dataFolderId,
                        jsonContent = mergedJson,
                        existingFileId = remoteSyncMeta?.id,
                    )

                    val historyJson = BackupJsonCodec.encodeHistory(finalHistory)
                    driveClient.uploadJsonFile(
                        accessToken = accessToken,
                        fileName = WeeklyBackupPolicy.HISTORY_FILE_NAME,
                        folderId = dataFolderId,
                        jsonContent = historyJson,
                        existingFileId = remoteHistoryMeta?.id,
                    )

                    if (externalResult.hadPendingOperations) {
                        val updatedExternalJson = BackupJsonCodec.encodeExternalChanges(externalResult.externalFile)
                        driveClient.uploadJsonFile(
                            accessToken = accessToken,
                            fileName = WeeklyBackupPolicy.EXTERNAL_CHANGES_FILE_NAME,
                            folderId = dataFolderId,
                            jsonContent = updatedExternalJson,
                            existingFileId = remoteExternalMeta?.id,
                        )
                    }

                    // Guardar baseline de hashes y md5 remoto para detectar futuras ediciones externas directas
                    syncMetadataStore.setEntityBaselineHashes(BackupMergeEngine.computeBaselineHashes(finalBackup))
                    syncMetadataStore.setLastSyncedRemoteMd5(uploadedSyncMeta.md5Checksum)

                    // Backup semanal automático en carpeta `backup` + política de retención
                    val currentWeekKey = WeeklyBackupPolicy.currentWeekKey(nowMillis)
                    var backupCreated = false
                    if (syncMetadataStore.getLastBackupWeekKey() != currentWeekKey) {
                        val backupName = WeeklyBackupPolicy.backupFileName(currentWeekKey)
                        val existingBackup = driveClient.findFileByName(accessToken, backupName, backupFolderId)
                        driveClient.uploadJsonFile(
                            accessToken = accessToken,
                            fileName = backupName,
                            folderId = backupFolderId,
                            jsonContent = mergedJson,
                            existingFileId = existingBackup?.id,
                        )
                        pruneOldBackups(accessToken, backupFolderId)
                        syncMetadataStore.setLastBackupWeekKey(currentWeekKey)
                        backupCreated = true
                    }

                    val syncedAt = System.currentTimeMillis()
                    syncMetadataStore.setLastSyncEpochMillis(syncedAt)
                    syncMetadataStore.setLastSyncError(null)
                    return@withContext DriveSyncResult.Success(
                        syncedAtEpochMillis = syncedAt,
                        backupCreated = backupCreated,
                    )
                }

                syncMetadataStore.setLastSyncError("Remote sync file changed concurrently multiple times")
                DriveSyncResult.Error("Sync conflicted with another device repeatedly; please retry.")
            } catch (e: Exception) {
                syncMetadataStore.setLastSyncError(e.message ?: "Unknown sync error")
                DriveSyncResult.Error(message = e.message ?: "Unknown sync error", cause = e)
            }
        }
    }

    override suspend fun listWeeklyBackups(): Result<List<DriveBackupFile>> = withContext(Dispatchers.IO) {
        if (!authProvider.isConfigured) {
            return@withContext Result.failure(IllegalStateException("Google Drive OAuth is not configured."))
        }
        val accessToken = authProvider.getAccessToken()
            ?: return@withContext Result.failure(IllegalStateException("Not signed in to Google Drive."))
        try {
            val rootFolder = driveClient.findFileByName(
                accessToken = accessToken,
                name = WeeklyBackupPolicy.ROOT_FOLDER_NAME,
                isFolder = true,
            ) ?: return@withContext Result.success(emptyList())
            val backupFolder = driveClient.findFileByName(
                accessToken = accessToken,
                name = WeeklyBackupPolicy.BACKUP_FOLDER_NAME,
                parentId = rootFolder.id,
                isFolder = true,
            ) ?: return@withContext Result.success(emptyList())
            val files = driveClient.listFilesInFolder(accessToken, backupFolder.id)
                .mapNotNull { file ->
                    val weekKey = WeeklyBackupPolicy.extractWeekKey(file.name) ?: return@mapNotNull null
                    DriveBackupFile(
                        id = file.id,
                        name = file.name,
                        weekKey = weekKey,
                        modifiedTimeEpochMillis = parseIsoTime(file.modifiedTime),
                        sizeBytes = file.size?.toLongOrNull() ?: 0L,
                    )
                }
                .sortedByDescending { it.weekKey }
            Result.success(files)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun restoreWeeklyBackup(fileId: String): Result<BackupImportSummary> = withContext(Dispatchers.IO) {
        if (!authProvider.isConfigured) {
            return@withContext Result.failure(IllegalStateException("Google Drive OAuth is not configured."))
        }
        val accessToken = authProvider.getAccessToken()
            ?: return@withContext Result.failure(IllegalStateException("Not signed in to Google Drive."))
        try {
            val rawJson = driveClient.downloadFileContent(accessToken, fileId)
            backupRepository.importFromJson(rawJson)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun disconnect() {
        authProvider.signOut()
        syncMetadataStore.setDriveSyncEnabled(false)
        syncMetadataStore.setDriveAccountEmail(null)
        syncMetadataStore.setLastSyncError(null)
    }

    private suspend fun pruneOldBackups(accessToken: String, backupFolderId: String) {
        val files = driveClient.listFilesInFolder(accessToken, backupFolderId)
        val toDelete = WeeklyBackupPolicy.selectFilesToDelete(
            existingFileNames = files.map { it.name },
            retentionWeeks = WeeklyBackupPolicy.DEFAULT_RETENTION_WEEKS,
        ).toSet()
        files.filter { it.name in toDelete }.forEach { oldFile ->
            driveClient.deleteFile(accessToken, oldFile.id)
        }
    }

    private fun parseIsoTime(isoString: String?): Long {
        if (isoString.isNullOrBlank()) return 0L
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return runCatching { format.parse(isoString)?.time ?: 0L }.getOrDefault(0L)
    }

    companion object {
        private const val MAX_CONCURRENCY_RETRIES = 3
    }
}
