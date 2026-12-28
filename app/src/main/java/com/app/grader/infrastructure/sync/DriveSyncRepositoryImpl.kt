package com.app.grader.infrastructure.sync

import android.content.Context
import com.app.grader.domain.backup.BackupJsonCodec
import com.app.grader.domain.model.backup.AppBackupData
import com.app.grader.domain.model.backup.BackupImportSummary
import com.app.grader.domain.model.backup.CoursesShardData
import com.app.grader.domain.model.backup.ExternalChangesFile
import com.app.grader.domain.model.backup.GradesShardData
import com.app.grader.domain.model.backup.PreferencesShardData
import com.app.grader.domain.model.backup.SemestersShardData
import com.app.grader.domain.model.backup.SubGradesShardData
import com.app.grader.domain.model.backup.SyncHistoryData
import com.app.grader.domain.model.backup.SyncManifestData
import com.app.grader.domain.model.backup.SyncShard
import com.app.grader.domain.model.backup.ThemePalettesShardData
import com.app.grader.domain.model.backup.TypeGradesShardData
import com.app.grader.domain.repository.BackupRepository
import com.app.grader.domain.repository.DriveAuthProvider
import com.app.grader.domain.repository.DriveBackupFile
import com.app.grader.domain.repository.DriveSyncRepository
import com.app.grader.domain.repository.DriveSyncResult
import com.app.grader.domain.repository.DriveSyncStatus
import com.app.grader.domain.sync.BackupMergeEngine
import com.app.grader.domain.sync.ExternalChangesProcessor
import com.app.grader.domain.sync.WeeklyBackupPolicy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DriveSyncRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authProvider: DriveAuthProvider,
    private val driveClient: GoogleDriveRestClient,
    private val backupRepository: BackupRepository,
    private val syncMetadataStore: SyncMetadataStore,
) : DriveSyncRepository {

    private val rootFolderName: String
        get() = WeeklyBackupPolicy.rootFolderName(context.packageName)

    private val syncMutex = Mutex()

    override fun getStatus(): DriveSyncStatus {
        val email = syncMetadataStore.getDriveAccountEmail()
        val isConnected = authProvider.isConfigured && (syncMetadataStore.isDriveConnected() || !email.isNullOrBlank())
        val isSyncEnabled = syncMetadataStore.isDriveSyncEnabled()
        return DriveSyncStatus(
            isAuthConfigured = authProvider.isConfigured,
            isConnected = isConnected,
            accountEmail = email,
            isSyncEnabled = isSyncEnabled,
            isAutoSyncEnabled = isSyncEnabled && syncMetadataStore.isDriveAutoSyncEnabled(),
            lastSyncEpochMillis = syncMetadataStore.getLastSyncEpochMillis(),
            lastError = syncMetadataStore.getLastSyncError(),
        )
    }

    override fun setSyncEnabled(enabled: Boolean) {
        syncMetadataStore.setDriveSyncEnabled(enabled)
        if (!enabled) {
            syncMetadataStore.setDriveAutoSyncEnabled(false)
        }
    }

    override fun setAutoSyncEnabled(enabled: Boolean) {
        if (enabled && !syncMetadataStore.isDriveSyncEnabled()) {
            syncMetadataStore.setDriveSyncEnabled(true)
        }
        syncMetadataStore.setDriveAutoSyncEnabled(enabled)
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

                val rootFolderId = driveClient.findOrCreateFolder(accessToken, rootFolderName)
                val dataFolderId = driveClient.findOrCreateFolder(accessToken, WeeklyBackupPolicy.DATA_FOLDER_NAME, rootFolderId)
                val backupFolderId = driveClient.findOrCreateFolder(accessToken, WeeklyBackupPolicy.BACKUP_FOLDER_NAME, rootFolderId)

                var attempt = 0
                while (attempt < MAX_CONCURRENCY_RETRIES) {
                    attempt++
                    val nowMillis = System.currentTimeMillis()
                    val lastRemoteMd5s = syncMetadataStore.getShardRemoteMd5s()
                    val lastLocalHashes = syncMetadataStore.getShardLocalHashes()

                    // 1 sola llamada HTTP para obtener metadatos (id, md5Checksum, modifiedTime) de todos los archivos en Grader/data/
                    val dataFiles = driveClient.listFilesInFolder(accessToken, dataFolderId)
                        .associateBy { it.name }
                        .toMutableMap()

                    // Asegurar que external_changes.json exista (creado por Grader para scope drive.file)
                    if (WeeklyBackupPolicy.EXTERNAL_CHANGES_FILE_NAME !in dataFiles) {
                        val createdExt = driveClient.uploadJsonFile(
                            accessToken = accessToken,
                            fileName = WeeklyBackupPolicy.EXTERNAL_CHANGES_FILE_NAME,
                            folderId = dataFolderId,
                            jsonContent = BackupJsonCodec.encodeExternalChanges(ExternalChangesFile()),
                            existingFileId = null,
                        )
                        dataFiles[WeeklyBackupPolicy.EXTERNAL_CHANGES_FILE_NAME] = createdExt
                    }

                    val localSnapshot = BackupJsonCodec.normalize(backupRepository.buildBackupSnapshot(appVersion))
                    val localHistory = backupRepository.buildSyncHistory()

                    val localShardJsons = encodeAllShards(localSnapshot)
                    val localShardHashes = localShardJsons.mapValues { (_, json) -> sha256(json) }

                    val changedRemoteShards = SyncShard.entries.filter { shard ->
                        val meta = dataFiles[shard.fileName]
                        meta != null && (meta.md5Checksum == null || meta.md5Checksum != lastRemoteMd5s[shard.fileName])
                    }.toSet()
                    val missingRemoteShards = SyncShard.entries.filter { it.fileName !in dataFiles }.toSet()

                    val historyMeta = dataFiles[WeeklyBackupPolicy.HISTORY_FILE_NAME]
                    val remoteHistoryChanged = historyMeta != null &&
                        (historyMeta.md5Checksum == null || historyMeta.md5Checksum != lastRemoteMd5s[WeeklyBackupPolicy.HISTORY_FILE_NAME])

                    val externalMeta = dataFiles[WeeklyBackupPolicy.EXTERNAL_CHANGES_FILE_NAME]
                    val remoteExternalChanged = externalMeta != null &&
                        (externalMeta.md5Checksum == null || externalMeta.md5Checksum != lastRemoteMd5s[WeeklyBackupPolicy.EXTERNAL_CHANGES_FILE_NAME])

                    val changedLocalShards = SyncShard.entries.filter { shard ->
                        localShardHashes[shard] != lastLocalHashes[shard.fileName]
                    }.toSet()

                    val currentWeekKey = WeeklyBackupPolicy.currentWeekKey(nowMillis)
                    val needsWeeklyBackup = syncMetadataStore.getLastBackupWeekKey() != currentWeekKey

                    // Fast path: si nada cambió ni local ni remotamente y todos los archivos existen, terminar al instante
                    if (changedRemoteShards.isEmpty() &&
                        missingRemoteShards.isEmpty() &&
                        changedLocalShards.isEmpty() &&
                        !remoteHistoryChanged &&
                        !remoteExternalChanged &&
                        historyMeta != null &&
                        WeeklyBackupPolicy.MANIFEST_FILE_NAME in dataFiles &&
                        !needsWeeklyBackup
                    ) {
                        val syncedAt = System.currentTimeMillis()
                        syncMetadataStore.setLastSyncEpochMillis(syncedAt)
                        syncMetadataStore.setLastSyncError(null)
                        return@withContext DriveSyncResult.Success(syncedAtEpochMillis = syncedAt, backupCreated = false)
                    }

                    // Descargar únicamente sync_history.json si cambió remotamente
                    val remoteHistory = if (remoteHistoryChanged && historyMeta != null) {
                        val rawHistory = driveClient.downloadFileContent(accessToken, historyMeta.id)
                        BackupJsonCodec.decodeHistory(rawHistory).getOrElse { SyncHistoryData() }
                    } else {
                        SyncHistoryData()
                    }

                    // Descargar únicamente los shards que cambiaron remotamente
                    var remoteCandidate = localSnapshot
                    var maxRemoteModifiedMillis = 0L
                    changedRemoteShards.forEach { shard ->
                        val meta = dataFiles.getValue(shard.fileName)
                        maxRemoteModifiedMillis = maxOf(maxRemoteModifiedMillis, parseIsoTime(meta.modifiedTime))
                        val raw = driveClient.downloadFileContent(accessToken, meta.id)
                        remoteCandidate = applyShardJsonToBackup(remoteCandidate, shard, raw).getOrElse { err ->
                            syncMetadataStore.setLastSyncError(err.message)
                            return@withContext DriveSyncResult.Error(
                                message = "Failed to parse remote shard '${shard.fileName}': ${err.message}",
                                cause = err,
                            )
                        }
                    }

                    val mergeResult = if (changedRemoteShards.isNotEmpty() || remoteHistoryChanged) {
                        val directEditCheck = BackupMergeEngine.detectExternalDirectEdits(
                            remote = remoteCandidate,
                            baselineHashes = syncMetadataStore.getEntityBaselineHashes(),
                            remoteModifiedTimeMillis = maxRemoteModifiedMillis,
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

                    // Descargar y procesar external_changes.json solo si cambió remotamente
                    val externalResult = if (remoteExternalChanged && externalMeta != null) {
                        val rawExternal = driveClient.downloadFileContent(accessToken, externalMeta.id)
                        val remoteExternalFile = BackupJsonCodec.decodeExternalChanges(rawExternal)
                            .getOrElse { ExternalChangesFile() }
                        ExternalChangesProcessor.process(
                            currentBackup = mergeResult.backup,
                            currentHistory = mergeResult.history,
                            externalFile = remoteExternalFile,
                            nowMillis = nowMillis,
                        )
                    } else {
                        ExternalChangesProcessor.process(
                            currentBackup = mergeResult.backup,
                            currentHistory = mergeResult.history,
                            externalFile = ExternalChangesFile(),
                            nowMillis = nowMillis,
                        )
                    }

                    val finalBackup = externalResult.backup
                    val finalHistory = externalResult.history

                    // Control de concurrencia optimista sobre manifest.json
                    val manifestMeta = dataFiles[WeeklyBackupPolicy.MANIFEST_FILE_NAME]
                    if (manifestMeta != null && !manifestMeta.md5Checksum.isNullOrBlank()) {
                        val latestManifest = driveClient.getFileMetadata(accessToken, manifestMeta.id)
                        if (latestManifest.md5Checksum != null && latestManifest.md5Checksum != manifestMeta.md5Checksum) {
                            if (attempt < MAX_CONCURRENCY_RETRIES) {
                                continue
                            }
                        }
                    }

                    // Aplicar cambios localmente solo si hubo cambios remotos o externos
                    if (changedRemoteShards.isNotEmpty() || remoteHistoryChanged || externalResult.hadPendingOperations) {
                        backupRepository.applyMergedState(finalBackup, finalHistory).getOrElse {
                            syncMetadataStore.setLastSyncError(it.message)
                            return@withContext DriveSyncResult.Error(
                                message = "Failed to apply merged Drive data: ${it.message}",
                                cause = it,
                            )
                        }
                    }

                    // Calcular hashes finales por shard y subir SOLO los que cambiaron o faltan
                    val finalShardJsons = encodeAllShards(finalBackup)
                    val finalShardHashes = finalShardJsons.mapValues { (_, json) -> sha256(json) }
                    val updatedRemoteMd5s = lastRemoteMd5s.toMutableMap()
                    var anyShardUploaded = false

                    SyncShard.entries.forEach { shard ->
                        val existingMeta = dataFiles[shard.fileName]
                        val newHash = finalShardHashes.getValue(shard)
                        val shouldUpload = existingMeta == null ||
                            newHash != lastLocalHashes[shard.fileName] ||
                            shard in changedRemoteShards && newHash != sha256(encodeSingleShard(remoteCandidate, shard))
                        if (shouldUpload) {
                            val uploaded = driveClient.uploadJsonFile(
                                accessToken = accessToken,
                                fileName = shard.fileName,
                                folderId = dataFolderId,
                                jsonContent = finalShardJsons.getValue(shard),
                                existingFileId = existingMeta?.id,
                            )
                            uploaded.md5Checksum?.let { updatedRemoteMd5s[shard.fileName] = it }
                            anyShardUploaded = true
                        } else if (existingMeta.md5Checksum != null) {
                            updatedRemoteMd5s[shard.fileName] = existingMeta.md5Checksum
                        }
                    }

                    // Subir sync_history.json solo si cambió o falta
                    if (historyMeta == null || anyShardUploaded || remoteHistoryChanged || externalResult.hadPendingOperations || localHistory.events.size != remoteHistory.events.size) {
                        val uploadedHistory = driveClient.uploadJsonFile(
                            accessToken = accessToken,
                            fileName = WeeklyBackupPolicy.HISTORY_FILE_NAME,
                            folderId = dataFolderId,
                            jsonContent = BackupJsonCodec.encodeHistory(finalHistory),
                            existingFileId = historyMeta?.id,
                        )
                        uploadedHistory.md5Checksum?.let { updatedRemoteMd5s[WeeklyBackupPolicy.HISTORY_FILE_NAME] = it }
                    } else if (historyMeta.md5Checksum != null) {
                        updatedRemoteMd5s[WeeklyBackupPolicy.HISTORY_FILE_NAME] = historyMeta.md5Checksum
                    }

                    // Subir external_changes.json solo si había operaciones pendientes
                    if (externalResult.hadPendingOperations) {
                        val uploadedExternal = driveClient.uploadJsonFile(
                            accessToken = accessToken,
                            fileName = WeeklyBackupPolicy.EXTERNAL_CHANGES_FILE_NAME,
                            folderId = dataFolderId,
                            jsonContent = BackupJsonCodec.encodeExternalChanges(externalResult.externalFile),
                            existingFileId = externalMeta?.id,
                        )
                        uploadedExternal.md5Checksum?.let { updatedRemoteMd5s[WeeklyBackupPolicy.EXTERNAL_CHANGES_FILE_NAME] = it }
                    } else if (externalMeta?.md5Checksum != null) {
                        updatedRemoteMd5s[WeeklyBackupPolicy.EXTERNAL_CHANGES_FILE_NAME] = externalMeta.md5Checksum
                    }

                    // Subir manifest.json solo si cambió algún shard o si falta
                    if (manifestMeta == null || anyShardUploaded) {
                        val manifest = SyncManifestData(
                            schemaVersion = AppBackupData.CURRENT_SCHEMA_VERSION,
                            exportedAtEpochMillis = finalBackup.exportedAtEpochMillis,
                            appVersion = appVersion,
                            shardHashes = finalShardHashes.entries.associate { (k, v) -> k.fileName to v },
                        )
                        val uploadedManifest = driveClient.uploadJsonFile(
                            accessToken = accessToken,
                            fileName = WeeklyBackupPolicy.MANIFEST_FILE_NAME,
                            folderId = dataFolderId,
                            jsonContent = BackupJsonCodec.encodeManifest(manifest),
                            existingFileId = manifestMeta?.id,
                        )
                        uploadedManifest.md5Checksum?.let { updatedRemoteMd5s[WeeklyBackupPolicy.MANIFEST_FILE_NAME] = it }
                    } else if (manifestMeta.md5Checksum != null) {
                        updatedRemoteMd5s[WeeklyBackupPolicy.MANIFEST_FILE_NAME] = manifestMeta.md5Checksum
                    }

                    // Persistir metadatos locales de hashes y md5 por shard
                    syncMetadataStore.setShardRemoteMd5s(updatedRemoteMd5s)
                    syncMetadataStore.setShardLocalHashes(finalShardHashes.entries.associate { (k, v) -> k.fileName to v })
                    syncMetadataStore.setEntityBaselineHashes(BackupMergeEngine.computeBaselineHashes(finalBackup))

                    // Backup semanal automático en carpeta `backup` (archivo completo autocontenido)
                    var backupCreated = false
                    if (needsWeeklyBackup) {
                        val backupName = WeeklyBackupPolicy.backupFileName(currentWeekKey)
                        val existingBackup = driveClient.findFileByName(accessToken, backupName, backupFolderId)
                        driveClient.uploadJsonFile(
                            accessToken = accessToken,
                            fileName = backupName,
                            folderId = backupFolderId,
                            jsonContent = BackupJsonCodec.encode(finalBackup),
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

                syncMetadataStore.setLastSyncError("Remote sync state changed concurrently multiple times")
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
                name = rootFolderName,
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
        syncMetadataStore.setDriveAutoSyncEnabled(false)
        syncMetadataStore.setDriveAccountEmail(null)
        syncMetadataStore.setLastSyncError(null)
        syncMetadataStore.setShardRemoteMd5s(emptyMap())
        syncMetadataStore.setShardLocalHashes(emptyMap())
        syncMetadataStore.setEntityBaselineHashes(emptyMap())
        syncMetadataStore.setLastSyncEpochMillis(0L)
        syncMetadataStore.setLastBackupWeekKey(null)
    }

    private fun encodeAllShards(data: AppBackupData): Map<SyncShard, String> =
        SyncShard.entries.associateWith { shard -> encodeSingleShard(data, shard) }

    private fun encodeSingleShard(data: AppBackupData, shard: SyncShard): String = when (shard) {
        SyncShard.PREFERENCES -> BackupJsonCodec.encodePreferencesShard(PreferencesShardData(preferences = data.preferences))
        SyncShard.TYPE_GRADES -> BackupJsonCodec.encodeTypeGradesShard(TypeGradesShardData(items = data.typeGrades))
        SyncShard.THEME_PALETTES -> BackupJsonCodec.encodeThemePalettesShard(ThemePalettesShardData(items = data.themePalettes))
        SyncShard.SEMESTERS -> BackupJsonCodec.encodeSemestersShard(SemestersShardData(items = data.semesters))
        SyncShard.COURSES -> BackupJsonCodec.encodeCoursesShard(CoursesShardData(items = data.courses))
        SyncShard.GRADES -> BackupJsonCodec.encodeGradesShard(GradesShardData(items = data.grades))
        SyncShard.SUB_GRADES -> BackupJsonCodec.encodeSubGradesShard(SubGradesShardData(items = data.subGrades))
    }

    private fun applyShardJsonToBackup(
        base: AppBackupData,
        shard: SyncShard,
        rawJson: String,
    ): Result<AppBackupData> = when (shard) {
        SyncShard.PREFERENCES -> BackupJsonCodec.decodePreferencesShard(rawJson).map { base.copy(preferences = it.preferences) }
        SyncShard.TYPE_GRADES -> BackupJsonCodec.decodeTypeGradesShard(rawJson).map { base.copy(typeGrades = it.items) }
        SyncShard.THEME_PALETTES -> BackupJsonCodec.decodeThemePalettesShard(rawJson).map { base.copy(themePalettes = it.items) }
        SyncShard.SEMESTERS -> BackupJsonCodec.decodeSemestersShard(rawJson).map { base.copy(semesters = it.items) }
        SyncShard.COURSES -> BackupJsonCodec.decodeCoursesShard(rawJson).map { base.copy(courses = it.items) }
        SyncShard.GRADES -> BackupJsonCodec.decodeGradesShard(rawJson).map { base.copy(grades = it.items) }
        SyncShard.SUB_GRADES -> BackupJsonCodec.decodeSubGradesShard(rawJson).map { base.copy(subGrades = it.items) }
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

    private fun sha256(content: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(content.toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { "%02x".format(it) }
    }

    companion object {
        private const val MAX_CONCURRENCY_RETRIES = 3
    }
}
