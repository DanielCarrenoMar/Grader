package com.app.grader.infrastructure.sync

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.app.grader.domain.model.backup.BackupTombstone
import com.app.grader.domain.model.backup.SyncEntityType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncMetadataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val json = Json { ignoreUnknownKeys = true }

    fun getUpdatedAt(entityType: SyncEntityType, entityId: Int): Long {
        return prefs.getLong(updatedAtKey(entityType, entityId), 0L)
    }

    fun setUpdatedAt(entityType: SyncEntityType, entityId: Int, epochMillis: Long) {
        prefs.edit { putLong(updatedAtKey(entityType, entityId), epochMillis) }
    }

    fun getPreferencesUpdatedAt(): Long {
        return prefs.getLong(KEY_PREFS_UPDATED_AT, 0L)
    }

    fun setPreferencesUpdatedAt(epochMillis: Long) {
        prefs.edit { putLong(KEY_PREFS_UPDATED_AT, epochMillis) }
    }

    fun getTombstones(): List<BackupTombstone> {
        val raw = prefs.getString(KEY_TOMBSTONES, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<BackupTombstone>>(raw) }
            .getOrDefault(emptyList())
    }

    fun recordTombstone(entityType: SyncEntityType, entityId: Int, deletedAtEpochMillis: Long) {
        val current = getTombstones().toMutableList()
        current.removeAll { it.entityType == entityType && it.entityId == entityId }
        current.add(
            BackupTombstone(
                entityType = entityType,
                entityId = entityId,
                entitySyncId = "legacy:${entityType.name.lowercase()}:$entityId",
                deletedAtEpochMillis = deletedAtEpochMillis,
            )
        )
        saveTombstones(current)
    }

    fun replaceTombstones(tombstones: List<BackupTombstone>) {
        saveTombstones(tombstones)
    }

    fun clearAllMetadata() {
        prefs.edit {
            clear()
        }
    }

    private fun saveTombstones(tombstones: List<BackupTombstone>) {
        val cutoff = System.currentTimeMillis() - TOMBSTONE_RETENTION_MS
        val pruned = tombstones.filter { it.deletedAtEpochMillis >= cutoff }
        prefs.edit {
            putString(KEY_TOMBSTONES, json.encodeToString(pruned))
        }
    }

    fun isDriveSyncEnabled(): Boolean = prefs.getBoolean(KEY_DRIVE_SYNC_ENABLED, false)

    fun setDriveSyncEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_DRIVE_SYNC_ENABLED, enabled) }
    }

    fun isDriveConnected(): Boolean = prefs.getBoolean(KEY_DRIVE_CONNECTED, false)

    fun setDriveConnected(connected: Boolean) {
        prefs.edit { putBoolean(KEY_DRIVE_CONNECTED, connected) }
    }

    fun getDriveAccountEmail(): String? = prefs.getString(KEY_DRIVE_ACCOUNT_EMAIL, null)

    fun setDriveAccountEmail(email: String?) {
        prefs.edit {
            if (email.isNullOrBlank()) {
                remove(KEY_DRIVE_ACCOUNT_EMAIL)
            } else {
                putString(KEY_DRIVE_ACCOUNT_EMAIL, email)
            }
        }
    }

    fun getLastSyncEpochMillis(): Long = prefs.getLong(KEY_LAST_SYNC_EPOCH_MILLIS, 0L)

    fun setLastSyncEpochMillis(epochMillis: Long) {
        prefs.edit { putLong(KEY_LAST_SYNC_EPOCH_MILLIS, epochMillis) }
    }

    fun getLastSyncError(): String? = prefs.getString(KEY_LAST_SYNC_ERROR, null)

    fun setLastSyncError(error: String?) {
        prefs.edit {
            if (error.isNullOrBlank()) {
                remove(KEY_LAST_SYNC_ERROR)
            } else {
                putString(KEY_LAST_SYNC_ERROR, error)
            }
        }
    }

    fun getLastBackupWeekKey(): String? = prefs.getString(KEY_LAST_BACKUP_WEEK_KEY, null)

    fun setLastBackupWeekKey(weekKey: String) {
        prefs.edit { putString(KEY_LAST_BACKUP_WEEK_KEY, weekKey) }
    }

    fun getOrCreateDeviceId(): String {
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString()
        prefs.edit { putString(KEY_DEVICE_ID, created) }
        return created
    }

    fun getEntityBaselineHashes(): Map<String, String> {
        val raw = prefs.getString(KEY_ENTITY_BASELINE_HASHES, null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, String>>(raw) }
            .getOrDefault(emptyMap())
    }

    fun setEntityBaselineHashes(hashes: Map<String, String>) {
        prefs.edit { putString(KEY_ENTITY_BASELINE_HASHES, json.encodeToString(hashes)) }
    }

    fun getShardRemoteMd5s(): Map<String, String> {
        val raw = prefs.getString(KEY_SHARD_REMOTE_MD5S, null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, String>>(raw) }
            .getOrDefault(emptyMap())
    }

    fun setShardRemoteMd5s(md5s: Map<String, String>) {
        prefs.edit { putString(KEY_SHARD_REMOTE_MD5S, json.encodeToString(md5s)) }
    }

    fun getShardLocalHashes(): Map<String, String> {
        val raw = prefs.getString(KEY_SHARD_LOCAL_HASHES, null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, String>>(raw) }
            .getOrDefault(emptyMap())
    }

    fun setShardLocalHashes(hashes: Map<String, String>) {
        prefs.edit { putString(KEY_SHARD_LOCAL_HASHES, json.encodeToString(hashes)) }
    }

    private fun updatedAtKey(entityType: SyncEntityType, entityId: Int): String =
        "upd_${entityType.name}_$entityId"

    companion object {
        private const val PREFS_NAME = "sync_metadata"
        private const val KEY_PREFS_UPDATED_AT = "prefs_updated_at"
        private const val KEY_TOMBSTONES = "tombstones"
        private const val KEY_DRIVE_SYNC_ENABLED = "drive_sync_enabled"
        private const val KEY_DRIVE_CONNECTED = "drive_connected"
        private const val KEY_DRIVE_ACCOUNT_EMAIL = "drive_account_email"
        private const val KEY_LAST_SYNC_EPOCH_MILLIS = "last_sync_epoch_millis"
        private const val KEY_LAST_SYNC_ERROR = "last_sync_error"
        private const val KEY_LAST_BACKUP_WEEK_KEY = "last_backup_week_key"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_ENTITY_BASELINE_HASHES = "entity_baseline_hashes"
        private const val KEY_SHARD_REMOTE_MD5S = "shard_remote_md5s"
        private const val KEY_SHARD_LOCAL_HASHES = "shard_local_hashes"
        private const val TOMBSTONE_RETENTION_MS = 90L * 24L * 60L * 60L * 1000L
    }
}
