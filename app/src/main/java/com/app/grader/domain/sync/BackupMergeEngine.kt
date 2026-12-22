package com.app.grader.domain.sync

import com.app.grader.domain.model.backup.AppBackupData
import com.app.grader.domain.model.backup.BackupTombstone
import com.app.grader.domain.model.backup.SyncEntityType

/**
 * Fusión automática (last-write-wins) con soporte para tombstones
 * evitando que registros eliminados resuciten al sincronizar.
 */
object BackupMergeEngine {

    fun merge(local: AppBackupData, remote: AppBackupData): AppBackupData {
        val mergedTombstones = mergeTombstones(local.tombstones, remote.tombstones)
        val tombstoneMap = mergedTombstones.associateBy { it.entityType to it.entityId }

        val mergedPreferences = if (remote.preferences.updatedAtEpochMillis > local.preferences.updatedAtEpochMillis) {
            remote.preferences
        } else {
            local.preferences
        }

        val mergedTypeGrades = mergeEntities(
            local = local.typeGrades,
            remote = remote.typeGrades,
            type = SyncEntityType.TYPE_GRADE,
            idOf = { it.id },
            updatedAtOf = { it.updatedAtEpochMillis },
            tombstones = tombstoneMap,
        )

        val mergedThemePalettes = mergeEntities(
            local = local.themePalettes,
            remote = remote.themePalettes,
            type = SyncEntityType.THEME_PALETTE,
            idOf = { it.id },
            updatedAtOf = { it.updatedAtEpochMillis },
            tombstones = tombstoneMap,
        )

        val mergedSemesters = mergeEntities(
            local = local.semesters,
            remote = remote.semesters,
            type = SyncEntityType.SEMESTER,
            idOf = { it.id },
            updatedAtOf = { it.updatedAtEpochMillis },
            tombstones = tombstoneMap,
        )
        val validSemesterIds = mergedSemesters.map { it.id }.toSet()

        val mergedCourses = mergeEntities(
            local = local.courses,
            remote = remote.courses,
            type = SyncEntityType.COURSE,
            idOf = { it.id },
            updatedAtOf = { it.updatedAtEpochMillis },
            tombstones = tombstoneMap,
        ).filter { it.semesterId == null || it.semesterId in validSemesterIds }
        val validCourseIds = mergedCourses.map { it.id }.toSet()

        val mergedGrades = mergeEntities(
            local = local.grades,
            remote = remote.grades,
            type = SyncEntityType.GRADE,
            idOf = { it.id },
            updatedAtOf = { it.updatedAtEpochMillis },
            tombstones = tombstoneMap,
        ).filter { it.courseId in validCourseIds }
        val validGradeIds = mergedGrades.map { it.id }.toSet()

        val mergedSubGrades = mergeEntities(
            local = local.subGrades,
            remote = remote.subGrades,
            type = SyncEntityType.SUB_GRADE,
            idOf = { it.id },
            updatedAtOf = { it.updatedAtEpochMillis },
            tombstones = tombstoneMap,
        ).filter { it.gradeId in validGradeIds }

        val now = maxOf(local.exportedAtEpochMillis, remote.exportedAtEpochMillis, System.currentTimeMillis())

        return AppBackupData(
            schemaVersion = maxOf(local.schemaVersion, remote.schemaVersion, AppBackupData.CURRENT_SCHEMA_VERSION),
            exportedAtEpochMillis = now,
            appVersion = local.appVersion.ifBlank { remote.appVersion },
            preferences = mergedPreferences,
            typeGrades = mergedTypeGrades,
            themePalettes = mergedThemePalettes,
            semesters = mergedSemesters,
            courses = mergedCourses,
            grades = mergedGrades,
            subGrades = mergedSubGrades,
            tombstones = mergedTombstones,
        )
    }

    private fun mergeTombstones(
        local: List<BackupTombstone>,
        remote: List<BackupTombstone>,
    ): List<BackupTombstone> {
        val byKey = LinkedHashMap<Pair<SyncEntityType, Int>, BackupTombstone>()
        (local + remote).forEach { tombstone ->
            val key = tombstone.entityType to tombstone.entityId
            val existing = byKey[key]
            if (existing == null || tombstone.deletedAtEpochMillis > existing.deletedAtEpochMillis) {
                byKey[key] = tombstone
            }
        }
        return byKey.values.toList()
    }

    private fun <T> mergeEntities(
        local: List<T>,
        remote: List<T>,
        type: SyncEntityType,
        idOf: (T) -> Int,
        updatedAtOf: (T) -> Long,
        tombstones: Map<Pair<SyncEntityType, Int>, BackupTombstone>,
    ): List<T> {
        val merged = LinkedHashMap<Int, T>()
        local.forEach { merged[idOf(it)] = it }
        remote.forEach { remoteItem ->
            val id = idOf(remoteItem)
            val localItem = merged[id]
            if (localItem == null || updatedAtOf(remoteItem) > updatedAtOf(localItem)) {
                merged[id] = remoteItem
            }
        }
        return merged.values.filter { item ->
            val tombstone = tombstones[type to idOf(item)]
            tombstone == null || updatedAtOf(item) > tombstone.deletedAtEpochMillis
        }.sortedBy(idOf)
    }
}
