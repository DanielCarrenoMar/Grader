package com.app.grader.domain.sync

import com.app.grader.domain.backup.BackupJsonCodec
import com.app.grader.domain.model.backup.AppBackupData
import com.app.grader.domain.model.backup.BackupCourse
import com.app.grader.domain.model.backup.BackupGrade
import com.app.grader.domain.model.backup.BackupSemester
import com.app.grader.domain.model.backup.BackupSubGrade
import com.app.grader.domain.model.backup.BackupTombstone
import com.app.grader.domain.model.backup.ExternalChangeOperation
import com.app.grader.domain.model.backup.ExternalChangesFile
import com.app.grader.domain.model.backup.ExternalOperationAction
import com.app.grader.domain.model.backup.ExternalOperationStatus
import com.app.grader.domain.model.backup.ProcessedExternalOperation
import com.app.grader.domain.model.backup.SyncChangeEvent
import com.app.grader.domain.model.backup.SyncEntityType
import com.app.grader.domain.model.backup.SyncHistoryData
import com.app.grader.domain.model.backup.SyncOperation
import java.util.UUID

data class ExternalProcessingResult(
    val backup: AppBackupData,
    val history: SyncHistoryData,
    val externalFile: ExternalChangesFile,
    val hadPendingOperations: Boolean,
    val appliedCount: Int,
)

/**
 * Procesa el buzón `Grader/data/external_changes.json` para que aplicaciones externas
 * puedan agregar, editar o eliminar semestres, materias, calificaciones y sub-calificaciones
 * sin romper el formato canónico ni las restricciones de negocio.
 */
object ExternalChangesProcessor {

    private const val WEIGHTING_EPSILON = 1e-6

    fun process(
        currentBackup: AppBackupData,
        currentHistory: SyncHistoryData,
        externalFile: ExternalChangesFile,
        nowMillis: Long = System.currentTimeMillis(),
    ): ExternalProcessingResult {
        if (externalFile.operations.isEmpty()) {
            return ExternalProcessingResult(
                backup = currentBackup,
                history = currentHistory,
                externalFile = externalFile,
                hadPendingOperations = false,
                appliedCount = 0,
            )
        }

        val norm = BackupJsonCodec.normalize(currentBackup)
        val semesters = norm.semesters.toMutableList()
        val courses = norm.courses.toMutableList()
        val grades = norm.grades.toMutableList()
        val subGrades = norm.subGrades.toMutableList()
        val typeGrades = norm.typeGrades
        val tombstones = currentHistory.tombstones.toMutableList()
        val events = currentHistory.events.toMutableList()
        val processed = externalFile.processedOperations.toMutableList()
        val processedIds = processed.map { it.opId }.toMutableSet()

        var appliedCount = 0

        val orderedOps = externalFile.operations.sortedBy { it.timestampEpochMillis }
        orderedOps.forEach { op ->
            if (op.opId.isBlank()) {
                processed.add(
                    ProcessedExternalOperation(
                        opId = "missing-${UUID.randomUUID()}",
                        action = op.action,
                        sourceApp = op.sourceApp,
                        status = ExternalOperationStatus.REJECTED,
                        processedAtEpochMillis = nowMillis,
                        error = "Operation is missing opId",
                    )
                )
                return@forEach
            }
            if (op.opId in processedIds) {
                return@forEach
            }
            processedIds.add(op.opId)

            val ts = op.timestampEpochMillis.takeIf { it > 0L } ?: nowMillis
            val externalSourceLabel = op.sourceApp.trim().takeIf { it.isNotBlank() } ?: "external"
            val source = "external:$externalSourceLabel"

            val result: Result<String> = runCatching {
                when (op.action) {
                    ExternalOperationAction.ADD_SEMESTER -> {
                        val title = op.title?.trim().takeUnless { it.isNullOrBlank() }
                            ?: op.semesterTitle?.trim().takeUnless { it.isNullOrBlank() }
                            ?: error("ADD_SEMESTER requires 'title'")
                        val syncId = op.syncId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                        if (semesters.none { it.syncId == syncId }) {
                            semesters.add(
                                BackupSemester(
                                    syncId = syncId,
                                    title = title,
                                    updatedAtEpochMillis = ts,
                                    externalSource = externalSourceLabel,
                                )
                            )
                        }
                        events.add(event(op.opId, SyncEntityType.SEMESTER, syncId, SyncOperation.CREATE, ts, source, title))
                        syncId
                    }

                    ExternalOperationAction.UPDATE_SEMESTER -> {
                        val idx = findSemesterIndex(semesters, op.syncId, op.semesterTitle ?: op.title, op.localId)
                            ?: error("Semester not found for UPDATE_SEMESTER")
                        val existing = semesters[idx]
                        val newTitle = op.title?.trim().takeUnless { it.isNullOrBlank() } ?: existing.title
                        semesters[idx] = existing.copy(title = newTitle, updatedAtEpochMillis = maxOf(ts, existing.updatedAtEpochMillis + 1L))
                        events.add(event(op.opId, SyncEntityType.SEMESTER, existing.syncId, SyncOperation.UPDATE, semesters[idx].updatedAtEpochMillis, source, newTitle))
                        existing.syncId
                    }

                    ExternalOperationAction.DELETE_SEMESTER -> {
                        val idx = findSemesterIndex(semesters, op.syncId ?: op.semesterSyncId, op.semesterTitle ?: op.title, op.localId)
                            ?: error("Semester not found for DELETE_SEMESTER")
                        val target = semesters.removeAt(idx)
                        val removedCourses = courses.filter { it.semesterSyncId == target.syncId }
                        val removedCourseIds = removedCourses.map { it.syncId }.toSet()
                        val removedGrades = grades.filter { it.courseSyncId in removedCourseIds }
                        val removedGradeIds = removedGrades.map { it.syncId }.toSet()
                        val removedSubGrades = subGrades.filter { it.gradeSyncId in removedGradeIds }

                        courses.removeAll { it.syncId in removedCourseIds }
                        grades.removeAll { it.syncId in removedGradeIds }
                        subGrades.removeAll { it.gradeSyncId in removedGradeIds }

                        removedSubGrades.forEach {
                            tombstones.add(BackupTombstone(SyncEntityType.SUB_GRADE, it.syncId, ts))
                            events.add(event("${op.opId}-${it.syncId}", SyncEntityType.SUB_GRADE, it.syncId, SyncOperation.DELETE, ts, source, it.title))
                        }
                        removedGrades.forEach {
                            tombstones.add(BackupTombstone(SyncEntityType.GRADE, it.syncId, ts))
                            events.add(event("${op.opId}-${it.syncId}", SyncEntityType.GRADE, it.syncId, SyncOperation.DELETE, ts, source, it.title))
                        }
                        removedCourses.forEach {
                            tombstones.add(BackupTombstone(SyncEntityType.COURSE, it.syncId, ts))
                            events.add(event("${op.opId}-${it.syncId}", SyncEntityType.COURSE, it.syncId, SyncOperation.DELETE, ts, source, it.title))
                        }
                        tombstones.add(BackupTombstone(SyncEntityType.SEMESTER, target.syncId, ts))
                        events.add(event(op.opId, SyncEntityType.SEMESTER, target.syncId, SyncOperation.DELETE, ts, source, target.title))
                        target.syncId
                    }

                    ExternalOperationAction.ADD_COURSE -> {
                        val title = op.title?.trim().takeUnless { it.isNullOrBlank() }
                            ?: op.courseTitle?.trim().takeUnless { it.isNullOrBlank() }
                            ?: error("ADD_COURSE requires 'title'")
                        val uc = op.uc ?: 1
                        require(uc >= 0) { "ADD_COURSE requires non-negative 'uc'" }

                        val semesterSyncId = when {
                            !op.semesterSyncId.isNullOrBlank() -> semesters.firstOrNull { it.syncId == op.semesterSyncId }?.syncId
                                ?: error("Semester syncId '${op.semesterSyncId}' not found")
                            !op.semesterTitle.isNullOrBlank() -> semesters.firstOrNull { it.title.equals(op.semesterTitle.trim(), ignoreCase = true) }?.syncId
                                ?: error("Semester '${op.semesterTitle}' not found")
                            else -> null
                        }

                        val defaultTypeGrade = typeGrades.firstOrNull { it.id == norm.preferences.defaultTypeGradeId }
                            ?: typeGrades.firstOrNull { it.id == 3 }
                            ?: typeGrades.firstOrNull()
                        val resolvedTypeGrade = when {
                            !op.typeGradeSyncId.isNullOrBlank() -> typeGrades.firstOrNull { it.syncId == op.typeGradeSyncId }
                            op.typeGradeId != null -> typeGrades.firstOrNull { it.id == op.typeGradeId }
                            else -> defaultTypeGrade
                        }
                        val typeGradeSyncId = resolvedTypeGrade?.syncId
                            ?: norm.preferences.defaultTypeGradeSyncId.ifBlank { "system:type_grade:3" }
                        val typeGradeId = resolvedTypeGrade?.id ?: norm.preferences.defaultTypeGradeId

                        val syncId = op.syncId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                        courses.add(
                            BackupCourse(
                                syncId = syncId,
                                semesterSyncId = semesterSyncId,
                                typeGradeId = typeGradeId,
                                typeGradeSyncId = typeGradeSyncId,
                                title = title,
                                uc = uc,
                                updatedAtEpochMillis = ts,
                                externalSource = externalSourceLabel,
                            )
                        )
                        events.add(event(op.opId, SyncEntityType.COURSE, syncId, SyncOperation.CREATE, ts, source, title))
                        syncId
                    }

                    ExternalOperationAction.UPDATE_COURSE -> {
                        val idx = findCourseIndex(courses, op.syncId ?: op.courseSyncId, op.courseTitle ?: op.title, op.localId)
                            ?: error("Course not found for UPDATE_COURSE")
                        val existing = courses[idx]
                        val newTitle = op.title?.trim().takeUnless { it.isNullOrBlank() } ?: existing.title
                        val newUc = op.uc ?: existing.uc
                        require(newUc >= 0) { "UPDATE_COURSE requires non-negative 'uc'" }
                        val newSemesterSyncId = when {
                            !op.semesterSyncId.isNullOrBlank() -> semesters.firstOrNull { it.syncId == op.semesterSyncId }?.syncId
                                ?: error("Semester syncId '${op.semesterSyncId}' not found")
                            !op.semesterTitle.isNullOrBlank() -> semesters.firstOrNull { it.title.equals(op.semesterTitle.trim(), ignoreCase = true) }?.syncId
                                ?: error("Semester '${op.semesterTitle}' not found")
                            else -> existing.semesterSyncId
                        }
                        val updatedAt = maxOf(ts, existing.updatedAtEpochMillis + 1L)
                        courses[idx] = existing.copy(
                            title = newTitle,
                            uc = newUc,
                            semesterSyncId = newSemesterSyncId,
                            updatedAtEpochMillis = updatedAt,
                        )
                        events.add(event(op.opId, SyncEntityType.COURSE, existing.syncId, SyncOperation.UPDATE, updatedAt, source, newTitle))
                        existing.syncId
                    }

                    ExternalOperationAction.DELETE_COURSE -> {
                        val idx = findCourseIndex(courses, op.syncId ?: op.courseSyncId, op.courseTitle ?: op.title, op.localId)
                            ?: error("Course not found for DELETE_COURSE")
                        val target = courses.removeAt(idx)
                        val removedGrades = grades.filter { it.courseSyncId == target.syncId }
                        val removedGradeIds = removedGrades.map { it.syncId }.toSet()
                        val removedSubGrades = subGrades.filter { it.gradeSyncId in removedGradeIds }

                        grades.removeAll { it.syncId in removedGradeIds }
                        subGrades.removeAll { it.gradeSyncId in removedGradeIds }

                        removedSubGrades.forEach {
                            tombstones.add(BackupTombstone(SyncEntityType.SUB_GRADE, it.syncId, ts))
                            events.add(event("${op.opId}-${it.syncId}", SyncEntityType.SUB_GRADE, it.syncId, SyncOperation.DELETE, ts, source, it.title))
                        }
                        removedGrades.forEach {
                            tombstones.add(BackupTombstone(SyncEntityType.GRADE, it.syncId, ts))
                            events.add(event("${op.opId}-${it.syncId}", SyncEntityType.GRADE, it.syncId, SyncOperation.DELETE, ts, source, it.title))
                        }
                        tombstones.add(BackupTombstone(SyncEntityType.COURSE, target.syncId, ts))
                        events.add(event(op.opId, SyncEntityType.COURSE, target.syncId, SyncOperation.DELETE, ts, source, target.title))
                        target.syncId
                    }

                    ExternalOperationAction.ADD_GRADE -> {
                        val courseIdx = findCourseIndex(courses, op.courseSyncId, op.courseTitle, null)
                            ?: error("Course not found for ADD_GRADE")
                        val course = courses[courseIdx]
                        val title = op.title?.trim().takeUnless { it.isNullOrBlank() }
                            ?: op.gradeTitle?.trim().takeUnless { it.isNullOrBlank() }
                            ?: error("ADD_GRADE requires 'title'")
                        val weighting = op.weightingPercentage
                            ?: error("ADD_GRADE requires 'weightingPercentage'")
                        require(weighting > 0.0) { "weightingPercentage must be > 0" }
                        val currentSum = grades.filter { it.courseSyncId == course.syncId }.sumOf { it.weightingPercentage }
                        if (currentSum + weighting > 100.0 + WEIGHTING_EPSILON) {
                            error("Course weighting would exceed 100% (current=$currentSum, added=$weighting)")
                        }

                        val percentage = resolveGradePercentage(op, course, typeGrades)
                        val syncId = op.syncId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                        grades.add(
                            BackupGrade(
                                syncId = syncId,
                                courseSyncId = course.syncId,
                                title = title,
                                description = op.description.orEmpty(),
                                gradePercentage = percentage,
                                weightingPercentage = weighting,
                                createdAtEpochMillis = ts,
                                updatedAtEpochMillis = ts,
                                externalSource = externalSourceLabel,
                            )
                        )
                        events.add(event(op.opId, SyncEntityType.GRADE, syncId, SyncOperation.CREATE, ts, source, title))
                        syncId
                    }

                    ExternalOperationAction.UPDATE_GRADE -> {
                        val idx = findGradeIndex(grades, courses, op)
                            ?: error("Grade not found for UPDATE_GRADE")
                        val existing = grades[idx]
                        val course = courses.firstOrNull { it.syncId == existing.courseSyncId }
                            ?: error("Parent course not found for UPDATE_GRADE")
                        val newTitle = op.title?.trim().takeUnless { it.isNullOrBlank() } ?: existing.title
                        val newDescription = op.description ?: existing.description
                        val newWeighting = op.weightingPercentage ?: existing.weightingPercentage
                        require(newWeighting > 0.0) { "weightingPercentage must be > 0" }
                        val otherSum = grades
                            .filter { it.courseSyncId == existing.courseSyncId && it.syncId != existing.syncId }
                            .sumOf { it.weightingPercentage }
                        if (otherSum + newWeighting > 100.0 + WEIGHTING_EPSILON) {
                            error("Course weighting would exceed 100% (other=$otherSum, new=$newWeighting)")
                        }
                        val newPercentage = if (op.gradePercentage != null || op.gradeValue != null) {
                            resolveGradePercentage(op, course, typeGrades)
                        } else {
                            existing.gradePercentage
                        }
                        val updatedAt = maxOf(ts, existing.updatedAtEpochMillis + 1L)
                        grades[idx] = existing.copy(
                            title = newTitle,
                            description = newDescription,
                            gradePercentage = newPercentage,
                            weightingPercentage = newWeighting,
                            updatedAtEpochMillis = updatedAt,
                        )
                        events.add(event(op.opId, SyncEntityType.GRADE, existing.syncId, SyncOperation.UPDATE, updatedAt, source, newTitle))
                        existing.syncId
                    }

                    ExternalOperationAction.DELETE_GRADE -> {
                        val idx = findGradeIndex(grades, courses, op)
                            ?: error("Grade not found for DELETE_GRADE")
                        val target = grades.removeAt(idx)
                        val removedSubGrades = subGrades.filter { it.gradeSyncId == target.syncId }
                        subGrades.removeAll { it.gradeSyncId == target.syncId }
                        removedSubGrades.forEach {
                            tombstones.add(BackupTombstone(SyncEntityType.SUB_GRADE, it.syncId, ts))
                            events.add(event("${op.opId}-${it.syncId}", SyncEntityType.SUB_GRADE, it.syncId, SyncOperation.DELETE, ts, source, it.title))
                        }
                        tombstones.add(BackupTombstone(SyncEntityType.GRADE, target.syncId, ts))
                        events.add(event(op.opId, SyncEntityType.GRADE, target.syncId, SyncOperation.DELETE, ts, source, target.title))
                        target.syncId
                    }

                    ExternalOperationAction.ADD_SUB_GRADE -> {
                        val gradeIdx = findGradeIndex(
                            grades = grades,
                            courses = courses,
                            op = op.copy(syncId = op.gradeSyncId, title = op.gradeTitle),
                        ) ?: error("Parent grade not found for ADD_SUB_GRADE")
                        val parentGrade = grades[gradeIdx]
                        val course = courses.firstOrNull { it.syncId == parentGrade.courseSyncId }
                            ?: error("Parent course not found for ADD_SUB_GRADE")
                        val title = op.title?.trim().takeUnless { it.isNullOrBlank() }
                            ?: error("ADD_SUB_GRADE requires 'title'")
                        val percentage = resolveGradePercentage(op, course, typeGrades)
                        val syncId = op.syncId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                        subGrades.add(
                            BackupSubGrade(
                                syncId = syncId,
                                gradeSyncId = parentGrade.syncId,
                                title = title,
                                gradePercentage = percentage,
                                updatedAtEpochMillis = ts,
                                externalSource = externalSourceLabel,
                            )
                        )
                        events.add(event(op.opId, SyncEntityType.SUB_GRADE, syncId, SyncOperation.CREATE, ts, source, title))
                        syncId
                    }

                    ExternalOperationAction.UPDATE_SUB_GRADE -> {
                        val idx = subGrades.indexOfFirst {
                            (!op.syncId.isNullOrBlank() && it.syncId == op.syncId) ||
                                (op.localId != null && it.id == op.localId)
                        }.takeIf { it >= 0 } ?: error("Sub-grade not found for UPDATE_SUB_GRADE")
                        val existing = subGrades[idx]
                        val parentGrade = grades.firstOrNull { it.syncId == existing.gradeSyncId }
                            ?: error("Parent grade not found for UPDATE_SUB_GRADE")
                        val course = courses.firstOrNull { it.syncId == parentGrade.courseSyncId }
                            ?: error("Parent course not found for UPDATE_SUB_GRADE")
                        val newTitle = op.title?.trim().takeUnless { it.isNullOrBlank() } ?: existing.title
                        val newPercentage = if (op.gradePercentage != null || op.gradeValue != null) {
                            resolveGradePercentage(op, course, typeGrades)
                        } else {
                            existing.gradePercentage
                        }
                        val updatedAt = maxOf(ts, existing.updatedAtEpochMillis + 1L)
                        subGrades[idx] = existing.copy(
                            title = newTitle,
                            gradePercentage = newPercentage,
                            updatedAtEpochMillis = updatedAt,
                        )
                        events.add(event(op.opId, SyncEntityType.SUB_GRADE, existing.syncId, SyncOperation.UPDATE, updatedAt, source, newTitle))
                        existing.syncId
                    }

                    ExternalOperationAction.DELETE_SUB_GRADE -> {
                        val idx = subGrades.indexOfFirst {
                            (!op.syncId.isNullOrBlank() && it.syncId == op.syncId) ||
                                (op.localId != null && it.id == op.localId)
                        }.takeIf { it >= 0 } ?: error("Sub-grade not found for DELETE_SUB_GRADE")
                        val target = subGrades.removeAt(idx)
                        tombstones.add(BackupTombstone(SyncEntityType.SUB_GRADE, target.syncId, ts))
                        events.add(event(op.opId, SyncEntityType.SUB_GRADE, target.syncId, SyncOperation.DELETE, ts, source, target.title))
                        target.syncId
                    }
                }
            }

            result.fold(
                onSuccess = { entitySyncId ->
                    appliedCount++
                    processed.add(
                        ProcessedExternalOperation(
                            opId = op.opId,
                            action = op.action,
                            sourceApp = op.sourceApp,
                            status = ExternalOperationStatus.APPLIED,
                            entitySyncId = entitySyncId,
                            processedAtEpochMillis = nowMillis,
                        )
                    )
                },
                onFailure = { error ->
                    processed.add(
                        ProcessedExternalOperation(
                            opId = op.opId,
                            action = op.action,
                            sourceApp = op.sourceApp,
                            status = ExternalOperationStatus.REJECTED,
                            processedAtEpochMillis = nowMillis,
                            error = error.message ?: "Operation failed",
                        )
                    )
                },
            )
        }

        val updatedBackup = norm.copy(
            exportedAtEpochMillis = maxOf(norm.exportedAtEpochMillis, nowMillis),
            semesters = semesters,
            courses = courses,
            grades = grades,
            subGrades = subGrades,
            tombstones = tombstones,
        )
        val updatedHistory = BackupMergeEngine.mergeHistory(
            local = currentHistory,
            remote = SyncHistoryData(
                updatedAtEpochMillis = nowMillis,
                events = events,
                tombstones = tombstones,
            ),
            nowMillis = nowMillis,
        )
        val updatedExternalFile = externalFile.copy(
            operations = emptyList(),
            processedOperations = processed.takeLast(ExternalChangesFile.MAX_PROCESSED_HISTORY),
        )
        return ExternalProcessingResult(
            backup = updatedBackup,
            history = updatedHistory,
            externalFile = updatedExternalFile,
            hadPendingOperations = true,
            appliedCount = appliedCount,
        )
    }

    private fun resolveGradePercentage(
        op: ExternalChangeOperation,
        course: BackupCourse,
        typeGrades: List<com.app.grader.domain.model.backup.BackupTypeGrade>,
    ): Double? {
        if (op.gradePercentage != null) {
            require(op.gradePercentage in 0.0..100.0) {
                "gradePercentage must be between 0 and 100"
            }
            return op.gradePercentage
        }
        if (op.gradeValue != null) {
            val scale = typeGrades.firstOrNull { it.syncId == course.typeGradeSyncId }
                ?: typeGrades.firstOrNull { it.id == course.typeGradeId }
            val max = (scale?.max ?: 20).toDouble()
            require(op.gradeValue in 0.0..max) {
                "gradeValue (${op.gradeValue}) must be between 0 and $max"
            }
            return (op.gradeValue / max) * 100.0
        }
        return null
    }

    private fun findSemesterIndex(
        semesters: List<BackupSemester>,
        syncId: String?,
        title: String?,
        localId: Int?,
    ): Int? {
        if (!syncId.isNullOrBlank()) {
            val bySync = semesters.indexOfFirst { it.syncId == syncId }
            if (bySync >= 0) return bySync
        }
        if (localId != null) {
            val byId = semesters.indexOfFirst { it.id == localId }
            if (byId >= 0) return byId
        }
        if (!title.isNullOrBlank()) {
            val matches = semesters.withIndex().filter { it.value.title.equals(title.trim(), ignoreCase = true) }
            if (matches.size == 1) return matches.first().index
        }
        return null
    }

    private fun findCourseIndex(
        courses: List<BackupCourse>,
        syncId: String?,
        title: String?,
        localId: Int?,
    ): Int? {
        if (!syncId.isNullOrBlank()) {
            val bySync = courses.indexOfFirst { it.syncId == syncId }
            if (bySync >= 0) return bySync
        }
        if (localId != null) {
            val byId = courses.indexOfFirst { it.id == localId }
            if (byId >= 0) return byId
        }
        if (!title.isNullOrBlank()) {
            val matches = courses.withIndex().filter { it.value.title.equals(title.trim(), ignoreCase = true) }
            if (matches.size == 1) return matches.first().index
        }
        return null
    }

    private fun findGradeIndex(
        grades: List<BackupGrade>,
        courses: List<BackupCourse>,
        op: ExternalChangeOperation,
    ): Int? {
        val targetSyncId = op.syncId ?: op.gradeSyncId
        if (!targetSyncId.isNullOrBlank()) {
            val bySync = grades.indexOfFirst { it.syncId == targetSyncId }
            if (bySync >= 0) return bySync
        }
        if (op.localId != null) {
            val byId = grades.indexOfFirst { it.id == op.localId }
            if (byId >= 0) return byId
        }
        val targetTitle = (op.title ?: op.gradeTitle)?.trim()
        if (!targetTitle.isNullOrBlank()) {
            val courseIdx = if (!op.courseSyncId.isNullOrBlank() || !op.courseTitle.isNullOrBlank()) {
                findCourseIndex(courses, op.courseSyncId, op.courseTitle, null)
            } else null
            val courseSyncFilter = courseIdx?.let { courses[it].syncId }
            val matches = grades.withIndex().filter { (_, g) ->
                g.title.equals(targetTitle, ignoreCase = true) &&
                    (courseSyncFilter == null || g.courseSyncId == courseSyncFilter)
            }
            if (matches.size == 1) return matches.first().index
        }
        return null
    }

    private fun event(
        opId: String,
        entityType: SyncEntityType,
        entitySyncId: String,
        operation: SyncOperation,
        timestampEpochMillis: Long,
        sourceId: String,
        summary: String,
    ) = SyncChangeEvent(
        eventId = "ext-$opId",
        entityType = entityType,
        entitySyncId = entitySyncId,
        operation = operation,
        timestampEpochMillis = timestampEpochMillis,
        sourceId = sourceId,
        summary = summary,
    )
}
