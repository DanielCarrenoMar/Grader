package com.app.grader.domain.sync

import com.app.grader.domain.backup.BackupJsonCodec
import com.app.grader.domain.model.backup.AppBackupData
import com.app.grader.domain.model.backup.BackupCourse
import com.app.grader.domain.model.backup.BackupGrade
import com.app.grader.domain.model.backup.BackupPreferences
import com.app.grader.domain.model.backup.BackupSemester
import com.app.grader.domain.model.backup.BackupSubGrade
import com.app.grader.domain.model.backup.BackupThemePalette
import com.app.grader.domain.model.backup.BackupTombstone
import com.app.grader.domain.model.backup.BackupTypeGrade
import com.app.grader.domain.model.backup.SyncChangeEvent
import com.app.grader.domain.model.backup.SyncEntityType
import com.app.grader.domain.model.backup.SyncHistoryData
import com.app.grader.domain.model.backup.SyncOperation
import java.security.MessageDigest
import java.util.UUID

data class SyncMergeResult(
    val backup: AppBackupData,
    val history: SyncHistoryData,
)

data class DirectEditDetectionResult(
    val backup: AppBackupData,
    val detectedEvents: List<SyncChangeEvent>,
)

/**
 * Fusión automática (Last-Write-Wins determinista) indexada por `syncId` global:
 * - Evita colisiones de IDs autoincrementales entre dispositivos.
 * - Combina historiales de cambios (`sync_history.json`) y tombstones.
 * - Impide que registros eliminados resuciten al sincronizar.
 * - Resuelve conflictos de suma de ponderaciones > 100% priorizando las notas más recientes.
 * - Detecta ediciones directas realizadas por apps externas en los shards de `Grader/data/`.
 */
object BackupMergeEngine {

    private const val WEIGHTING_EPSILON = 1e-6

    fun merge(local: AppBackupData, remote: AppBackupData): AppBackupData {
        return mergeWithHistory(
            local = local,
            remote = remote,
            localHistory = SyncHistoryData(tombstones = local.tombstones),
            remoteHistory = SyncHistoryData(tombstones = remote.tombstones),
        ).backup
    }

    fun mergeWithHistory(
        local: AppBackupData,
        remote: AppBackupData,
        localHistory: SyncHistoryData,
        remoteHistory: SyncHistoryData,
        nowMillis: Long = System.currentTimeMillis(),
    ): SyncMergeResult {
        val normLocal = BackupJsonCodec.normalize(local)
        val normRemote = BackupJsonCodec.normalize(remote)

        val baseMergedHistory = mergeHistory(localHistory, remoteHistory, nowMillis)
        val combinedTombstones = mergeTombstones(
            normLocal.tombstones + normRemote.tombstones,
            baseMergedHistory.tombstones + deleteEventsAsTombstones(baseMergedHistory.events),
        )
        val tombstoneMap = combinedTombstones.associateBy { it.entityType to it.entitySyncId }

        val mergedPreferences = mergePreferences(normLocal.preferences, normRemote.preferences)

        val mergedTypeGrades = mergeEntities(
            local = normLocal.typeGrades,
            remote = normRemote.typeGrades,
            type = SyncEntityType.TYPE_GRADE,
            syncIdOf = { it.syncId },
            updatedAtOf = { it.updatedAtEpochMillis },
            contentHashOf = { hashContent(it.title, it.max, it.minToPass, it.isFromSystem, it.isDirectPercentage, it.active) },
            tombstones = tombstoneMap,
        )
        val validTypeGradeKeys = mergedTypeGrades.map { it.syncId }.toSet()
        val fallbackTypeGradeSyncId = mergedTypeGrades.firstOrNull { it.id == 3 }?.syncId
            ?: mergedTypeGrades.firstOrNull()?.syncId
            ?: "system:type_grade:3"

        val mergedThemePalettes = mergeEntities(
            local = normLocal.themePalettes,
            remote = normRemote.themePalettes,
            type = SyncEntityType.THEME_PALETTE,
            syncIdOf = { it.syncId },
            updatedAtOf = { it.updatedAtEpochMillis },
            contentHashOf = {
                hashContent(
                    it.title, it.isDark, it.isFromSystem,
                    it.primaryColor, it.secondaryColor, it.successColor, it.warningColor,
                    it.errorColor, it.backgroundColor, it.surfaceColor, it.surfaceVariantColor,
                    it.inverseSurfaceColor, it.onBackgroundColor, it.onSurfaceColor,
                )
            },
            tombstones = tombstoneMap,
        )

        val mergedSemesters = mergeEntities(
            local = normLocal.semesters,
            remote = normRemote.semesters,
            type = SyncEntityType.SEMESTER,
            syncIdOf = { it.syncId },
            updatedAtOf = { it.updatedAtEpochMillis },
            contentHashOf = { hashContent(it.title) },
            tombstones = tombstoneMap,
            preserveMetadata = { winner, loser ->
                winner.copy(externalSource = winner.externalSource ?: loser.externalSource)
            },
        )
        val validSemesterKeys = mergedSemesters.map { it.syncId }.toSet()

        val mergedCourses = mergeEntities(
            local = normLocal.courses,
            remote = normRemote.courses,
            type = SyncEntityType.COURSE,
            syncIdOf = { it.syncId },
            updatedAtOf = { it.updatedAtEpochMillis },
            contentHashOf = { hashContent(it.semesterSyncId, it.typeGradeSyncId, it.title, it.uc) },
            tombstones = tombstoneMap,
            preserveMetadata = { winner, loser ->
                winner.copy(externalSource = winner.externalSource ?: loser.externalSource)
            },
        )
            .filter { it.semesterSyncId == null || it.semesterSyncId in validSemesterKeys }
            .map { course ->
                if (mergedTypeGrades.isNotEmpty() && course.typeGradeSyncId !in validTypeGradeKeys) {
                    course.copy(typeGradeSyncId = fallbackTypeGradeSyncId)
                } else {
                    course
                }
            }
        val validCourseKeys = mergedCourses.map { it.syncId }.toSet()

        val rawMergedGrades = mergeEntities(
            local = normLocal.grades,
            remote = normRemote.grades,
            type = SyncEntityType.GRADE,
            syncIdOf = { it.syncId },
            updatedAtOf = { it.updatedAtEpochMillis },
            contentHashOf = {
                hashContent(it.courseSyncId, it.title, it.description, it.gradePercentage, it.weightingPercentage)
            },
            tombstones = tombstoneMap,
            preserveMetadata = { winner, loser ->
                winner.copy(externalSource = winner.externalSource ?: loser.externalSource)
            },
        ).filter { it.courseSyncId in validCourseKeys }

        val adjustmentEvents = mutableListOf<SyncChangeEvent>()
        val adjustmentTombstones = mutableListOf<BackupTombstone>()
        val mergedGrades = enforceWeightingLimit(
            grades = rawMergedGrades,
            nowMillis = nowMillis,
            outEvents = adjustmentEvents,
            outTombstones = adjustmentTombstones,
        )
        val validGradeKeys = mergedGrades.map { it.syncId }.toSet()

        val mergedSubGrades = mergeEntities(
            local = normLocal.subGrades,
            remote = normRemote.subGrades,
            type = SyncEntityType.SUB_GRADE,
            syncIdOf = { it.syncId },
            updatedAtOf = { it.updatedAtEpochMillis },
            contentHashOf = { hashContent(it.gradeSyncId, it.title, it.gradePercentage) },
            tombstones = tombstoneMap,
            preserveMetadata = { winner, loser ->
                winner.copy(externalSource = winner.externalSource ?: loser.externalSource)
            },
        ).filter { it.gradeSyncId in validGradeKeys }

        val finalTombstones = mergeTombstones(combinedTombstones, adjustmentTombstones)
            .filter { it.deletedAtEpochMillis >= nowMillis - SyncHistoryData.RETENTION_MS || nowMillis < SyncHistoryData.RETENTION_MS }
        val finalEvents = mergeEvents(baseMergedHistory.events, adjustmentEvents, nowMillis)

        val resolvedPrefs = mergedPreferences.copy(
            selectedThemePaletteSyncId = mergedPreferences.selectedThemePaletteSyncId.ifBlank {
                mergedThemePalettes.firstOrNull { it.id == mergedPreferences.selectedThemePaletteId }?.syncId
                    ?: "system:theme_palette:${mergedPreferences.selectedThemePaletteId}"
            },
            defaultTypeGradeSyncId = mergedPreferences.defaultTypeGradeSyncId.ifBlank {
                mergedTypeGrades.firstOrNull { it.id == mergedPreferences.defaultTypeGradeId }?.syncId
                    ?: fallbackTypeGradeSyncId
            },
        )

        val exportedAt = maxOf(normLocal.exportedAtEpochMillis, normRemote.exportedAtEpochMillis, nowMillis)

        val mergedBackup = AppBackupData(
            schemaVersion = AppBackupData.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMillis = exportedAt,
            appVersion = normLocal.appVersion.ifBlank { normRemote.appVersion },
            preferences = resolvedPrefs,
            typeGrades = mergedTypeGrades,
            themePalettes = mergedThemePalettes,
            semesters = mergedSemesters,
            courses = mergedCourses,
            grades = mergedGrades,
            subGrades = mergedSubGrades,
            tombstones = finalTombstones,
        )
        val mergedHistory = SyncHistoryData(
            schemaVersion = SyncHistoryData.CURRENT_SCHEMA_VERSION,
            updatedAtEpochMillis = exportedAt,
            events = finalEvents,
            tombstones = finalTombstones,
        )
        return SyncMergeResult(backup = mergedBackup, history = mergedHistory)
    }

    /**
     * Detecta ediciones directas hechas sobre los shards de `Grader/data/` por apps externas
     * comparando el hash de cada entidad contra el último baseline sincronizado.
     * Si el contenido cambió pero `updatedAtEpochMillis` no avanzó, se eleva el timestamp
     * para que el cambio externo prevalezca sobre la copia local y se registra en el historial.
     */
    fun detectExternalDirectEdits(
        remote: AppBackupData,
        baselineHashes: Map<String, String>,
        remoteModifiedTimeMillis: Long,
        lastSyncEpochMillis: Long,
    ): DirectEditDetectionResult {
        if (baselineHashes.isEmpty()) {
            return DirectEditDetectionResult(remote, emptyList())
        }
        val normalized = BackupJsonCodec.normalize(remote)
        val bumpTime = maxOf(remoteModifiedTimeMillis, lastSyncEpochMillis + 1L, System.currentTimeMillis())
        val events = mutableListOf<SyncChangeEvent>()

        fun maybeBump(
            type: SyncEntityType,
            syncId: String,
            updatedAt: Long,
            hash: String,
            summary: String,
        ): Long {
            val key = entityHashKey(type, syncId)
            val previousHash = baselineHashes[key]
            val changedWithoutTimestampBump = when {
                previousHash == null -> updatedAt <= lastSyncEpochMillis
                previousHash != hash -> updatedAt <= lastSyncEpochMillis
                else -> false
            }
            if (!changedWithoutTimestampBump) return updatedAt

            val operation = if (previousHash == null) SyncOperation.CREATE else SyncOperation.UPDATE
            events.add(
                SyncChangeEvent(
                    eventId = "ext-direct-${UUID.nameUUIDFromBytes("$key|$hash|$bumpTime".toByteArray(Charsets.UTF_8))}",
                    entityType = type,
                    entitySyncId = syncId,
                    operation = operation,
                    timestampEpochMillis = bumpTime,
                    sourceId = "external:direct_edit",
                    summary = summary,
                )
            )
            return bumpTime
        }

        val semesters = normalized.semesters.map { item ->
            val h = hashContent(item.title)
            item.copy(updatedAtEpochMillis = maybeBump(SyncEntityType.SEMESTER, item.syncId, item.updatedAtEpochMillis, h, item.title))
        }
        val courses = normalized.courses.map { item ->
            val h = hashContent(item.semesterSyncId, item.typeGradeSyncId, item.title, item.uc)
            item.copy(updatedAtEpochMillis = maybeBump(SyncEntityType.COURSE, item.syncId, item.updatedAtEpochMillis, h, item.title))
        }
        val grades = normalized.grades.map { item ->
            val h = hashContent(item.courseSyncId, item.title, item.description, item.gradePercentage, item.weightingPercentage)
            item.copy(updatedAtEpochMillis = maybeBump(SyncEntityType.GRADE, item.syncId, item.updatedAtEpochMillis, h, item.title))
        }
        val subGrades = normalized.subGrades.map { item ->
            val h = hashContent(item.gradeSyncId, item.title, item.gradePercentage)
            item.copy(updatedAtEpochMillis = maybeBump(SyncEntityType.SUB_GRADE, item.syncId, item.updatedAtEpochMillis, h, item.title))
        }
        val typeGrades = normalized.typeGrades.map { item ->
            val h = hashContent(item.title, item.max, item.minToPass, item.isFromSystem, item.isDirectPercentage, item.active)
            item.copy(updatedAtEpochMillis = maybeBump(SyncEntityType.TYPE_GRADE, item.syncId, item.updatedAtEpochMillis, h, item.title))
        }
        val themePalettes = normalized.themePalettes.map { item ->
            val h = hashContent(
                item.title, item.isDark, item.isFromSystem,
                item.primaryColor, item.secondaryColor, item.successColor, item.warningColor,
                item.errorColor, item.backgroundColor, item.surfaceColor, item.surfaceVariantColor,
                item.inverseSurfaceColor, item.onBackgroundColor, item.onSurfaceColor,
            )
            item.copy(updatedAtEpochMillis = maybeBump(SyncEntityType.THEME_PALETTE, item.syncId, item.updatedAtEpochMillis, h, item.title))
        }

        val updated = normalized.copy(
            semesters = semesters,
            courses = courses,
            grades = grades,
            subGrades = subGrades,
            typeGrades = typeGrades,
            themePalettes = themePalettes,
        )
        return DirectEditDetectionResult(updated, events)
    }

    fun computeBaselineHashes(data: AppBackupData): Map<String, String> {
        val norm = BackupJsonCodec.normalize(data)
        val hashes = LinkedHashMap<String, String>()
        norm.semesters.forEach {
            hashes[entityHashKey(SyncEntityType.SEMESTER, it.syncId)] = hashContent(it.title)
        }
        norm.courses.forEach {
            hashes[entityHashKey(SyncEntityType.COURSE, it.syncId)] =
                hashContent(it.semesterSyncId, it.typeGradeSyncId, it.title, it.uc)
        }
        norm.grades.forEach {
            hashes[entityHashKey(SyncEntityType.GRADE, it.syncId)] =
                hashContent(it.courseSyncId, it.title, it.description, it.gradePercentage, it.weightingPercentage)
        }
        norm.subGrades.forEach {
            hashes[entityHashKey(SyncEntityType.SUB_GRADE, it.syncId)] =
                hashContent(it.gradeSyncId, it.title, it.gradePercentage)
        }
        norm.typeGrades.forEach {
            hashes[entityHashKey(SyncEntityType.TYPE_GRADE, it.syncId)] =
                hashContent(it.title, it.max, it.minToPass, it.isFromSystem, it.isDirectPercentage, it.active)
        }
        norm.themePalettes.forEach {
            hashes[entityHashKey(SyncEntityType.THEME_PALETTE, it.syncId)] = hashContent(
                it.title, it.isDark, it.isFromSystem,
                it.primaryColor, it.secondaryColor, it.successColor, it.warningColor,
                it.errorColor, it.backgroundColor, it.surfaceColor, it.surfaceVariantColor,
                it.inverseSurfaceColor, it.onBackgroundColor, it.onSurfaceColor,
            )
        }
        return hashes
    }

    fun mergeHistory(
        local: SyncHistoryData,
        remote: SyncHistoryData,
        nowMillis: Long = System.currentTimeMillis(),
    ): SyncHistoryData {
        val mergedEvents = mergeEvents(local.events, remote.events, nowMillis)
        val mergedTombstones = mergeTombstones(
            local.tombstones + deleteEventsAsTombstones(local.events),
            remote.tombstones + deleteEventsAsTombstones(remote.events),
        ).filter { it.deletedAtEpochMillis >= nowMillis - SyncHistoryData.RETENTION_MS || nowMillis < SyncHistoryData.RETENTION_MS }
        return SyncHistoryData(
            schemaVersion = SyncHistoryData.CURRENT_SCHEMA_VERSION,
            updatedAtEpochMillis = maxOf(local.updatedAtEpochMillis, remote.updatedAtEpochMillis, nowMillis),
            events = mergedEvents,
            tombstones = mergedTombstones,
        )
    }

    private fun mergePreferences(local: BackupPreferences, remote: BackupPreferences): BackupPreferences {
        return when {
            remote.updatedAtEpochMillis > local.updatedAtEpochMillis -> remote
            local.updatedAtEpochMillis > remote.updatedAtEpochMillis -> local
            else -> {
                val localHash = hashContent(local.selectedThemePaletteSyncId, local.languageTag, local.roundFinalCourseAverage, local.soundEffectsEnabled, local.defaultTypeGradeSyncId)
                val remoteHash = hashContent(remote.selectedThemePaletteSyncId, remote.languageTag, remote.roundFinalCourseAverage, remote.soundEffectsEnabled, remote.defaultTypeGradeSyncId)
                if (remoteHash > localHash) remote else local
            }
        }
    }

    private fun enforceWeightingLimit(
        grades: List<BackupGrade>,
        nowMillis: Long,
        outEvents: MutableList<SyncChangeEvent>,
        outTombstones: MutableList<BackupTombstone>,
    ): List<BackupGrade> {
        val result = mutableListOf<BackupGrade>()
        grades.groupBy { it.courseSyncId }.forEach { (_, courseGrades) ->
            val total = courseGrades.sumOf { it.weightingPercentage }
            if (total <= 100.0 + WEIGHTING_EPSILON) {
                result.addAll(courseGrades)
            } else {
                var remaining = 100.0
                val prioritized = courseGrades.sortedWith(
                    compareByDescending<BackupGrade> { it.updatedAtEpochMillis }
                        .thenByDescending { it.syncId }
                )
                prioritized.forEach { grade ->
                    if (remaining <= WEIGHTING_EPSILON) {
                        outTombstones.add(
                            BackupTombstone(
                                entityType = SyncEntityType.GRADE,
                                entitySyncId = grade.syncId,
                                deletedAtEpochMillis = maxOf(grade.updatedAtEpochMillis + 1L, nowMillis),
                            )
                        )
                        outEvents.add(
                            SyncChangeEvent(
                                eventId = "conflict-drop-${grade.syncId}-$nowMillis",
                                entityType = SyncEntityType.GRADE,
                                entitySyncId = grade.syncId,
                                operation = SyncOperation.DELETE,
                                timestampEpochMillis = maxOf(grade.updatedAtEpochMillis + 1L, nowMillis),
                                sourceId = "sync:weighting_conflict",
                                summary = "Dropped '${grade.title}' (course weighting exceeded 100%)",
                            )
                        )
                    } else if (grade.weightingPercentage > remaining + WEIGHTING_EPSILON) {
                        val trimmed = remaining
                        remaining = 0.0
                        result.add(grade.copy(weightingPercentage = trimmed))
                        outEvents.add(
                            SyncChangeEvent(
                                eventId = "conflict-trim-${grade.syncId}-$nowMillis",
                                entityType = SyncEntityType.GRADE,
                                entitySyncId = grade.syncId,
                                operation = SyncOperation.UPDATE,
                                timestampEpochMillis = maxOf(grade.updatedAtEpochMillis, nowMillis),
                                sourceId = "sync:weighting_conflict",
                                summary = "Trimmed '${grade.title}' weight from ${grade.weightingPercentage}% to $trimmed%",
                            )
                        )
                    } else {
                        remaining -= grade.weightingPercentage
                        result.add(grade)
                    }
                }
            }
        }
        return result.sortedWith(compareBy({ it.courseSyncId }, { it.createdAtEpochMillis }, { it.syncId }))
    }

    private fun deleteEventsAsTombstones(events: List<SyncChangeEvent>): List<BackupTombstone> {
        return events
            .filter { it.operation == SyncOperation.DELETE }
            .map {
                BackupTombstone(
                    entityType = it.entityType,
                    entitySyncId = it.entitySyncId,
                    deletedAtEpochMillis = it.timestampEpochMillis,
                )
            }
    }

    private fun mergeEvents(
        local: List<SyncChangeEvent>,
        remote: List<SyncChangeEvent>,
        nowMillis: Long,
    ): List<SyncChangeEvent> {
        val cutoff = nowMillis - SyncHistoryData.RETENTION_MS
        val byId = LinkedHashMap<String, SyncChangeEvent>()
        (local + remote).forEach { event ->
            if (event.timestampEpochMillis >= cutoff || nowMillis < SyncHistoryData.RETENTION_MS) {
                byId.putIfAbsent(event.eventId, event)
            }
        }
        return byId.values
            .sortedWith(compareByDescending<SyncChangeEvent> { it.timestampEpochMillis }.thenBy { it.eventId })
            .take(SyncHistoryData.MAX_EVENTS)
    }

    private fun mergeTombstones(
        local: List<BackupTombstone>,
        remote: List<BackupTombstone>,
    ): List<BackupTombstone> {
        val byKey = LinkedHashMap<Pair<SyncEntityType, String>, BackupTombstone>()
        (local + remote).forEach { tombstone ->
            if (tombstone.entitySyncId.isBlank()) return@forEach
            val key = tombstone.entityType to tombstone.entitySyncId
            val existing = byKey[key]
            if (existing == null || tombstone.deletedAtEpochMillis > existing.deletedAtEpochMillis) {
                byKey[key] = tombstone
            }
        }
        return byKey.values.sortedWith(compareBy({ it.entityType.name }, { it.entitySyncId }))
    }

    private fun <T> mergeEntities(
        local: List<T>,
        remote: List<T>,
        type: SyncEntityType,
        syncIdOf: (T) -> String,
        updatedAtOf: (T) -> Long,
        contentHashOf: (T) -> String,
        tombstones: Map<Pair<SyncEntityType, String>, BackupTombstone>,
        preserveMetadata: ((winner: T, loser: T) -> T)? = null,
    ): List<T> {
        val merged = LinkedHashMap<String, T>()
        local.forEach { merged[syncIdOf(it)] = it }
        remote.forEach { remoteItem ->
            val key = syncIdOf(remoteItem)
            val localItem = merged[key]
            if (localItem == null) {
                merged[key] = remoteItem
            } else {
                val remoteTs = updatedAtOf(remoteItem)
                val localTs = updatedAtOf(localItem)
                val remoteWins = when {
                    remoteTs > localTs -> true
                    remoteTs < localTs -> false
                    else -> contentHashOf(remoteItem) > contentHashOf(localItem)
                }
                val winner = if (remoteWins) remoteItem else localItem
                val loser = if (remoteWins) localItem else remoteItem
                merged[key] = preserveMetadata?.invoke(winner, loser) ?: winner
            }
        }
        return merged.values.filter { item ->
            val tombstone = tombstones[type to syncIdOf(item)]
            tombstone == null || updatedAtOf(item) > tombstone.deletedAtEpochMillis
        }.sortedBy(syncIdOf)
    }

    private fun entityHashKey(type: SyncEntityType, syncId: String): String =
        "${type.name}:$syncId"

    private fun hashContent(vararg values: Any?): String {
        val payload = values.joinToString(separator = "\u001f") { it?.toString() ?: "<null>" }
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { "%02x".format(it) }
    }
}
