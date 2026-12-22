package com.app.grader.infrastructure.backup

import com.app.grader.domain.backup.BackupJsonCodec
import com.app.grader.domain.model.backup.AppBackupData
import com.app.grader.domain.model.backup.BackupCourse
import com.app.grader.domain.model.backup.BackupGrade
import com.app.grader.domain.model.backup.BackupImportSummary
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
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.repository.BackupRepository
import com.app.grader.infrastructure.database.TransactionRunner
import com.app.grader.infrastructure.database.dao.CourseDao
import com.app.grader.infrastructure.database.dao.GradeDao
import com.app.grader.infrastructure.database.dao.SemesterDao
import com.app.grader.infrastructure.database.dao.SubGradeDao
import com.app.grader.infrastructure.database.dao.SyncChangeLogDao
import com.app.grader.infrastructure.database.dao.ThemePaletteDao
import com.app.grader.infrastructure.database.dao.TypeGradeDao
import com.app.grader.infrastructure.database.entitites.CourseEntity
import com.app.grader.infrastructure.database.entitites.GradeEntity
import com.app.grader.infrastructure.database.entitites.SemesterEntity
import com.app.grader.infrastructure.database.entitites.SubGradeEntity
import com.app.grader.infrastructure.database.entitites.SyncChangeLogEntity
import com.app.grader.infrastructure.database.entitites.ThemePaletteEntity
import com.app.grader.infrastructure.database.entitites.TypeGradeEntity
import com.app.grader.infrastructure.sync.SyncMetadataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.UUID
import javax.inject.Inject

class BackupRepositoryImpl @Inject constructor(
    private val semesterDao: SemesterDao,
    private val courseDao: CourseDao,
    private val gradeDao: GradeDao,
    private val subGradeDao: SubGradeDao,
    private val typeGradeDao: TypeGradeDao,
    private val themePaletteDao: ThemePaletteDao,
    private val syncChangeLogDao: SyncChangeLogDao,
    private val appConfigRepository: AppConfigRepository,
    private val transactionRunner: TransactionRunner,
    private val syncMetadataStore: SyncMetadataStore,
) : BackupRepository {

    override suspend fun buildBackupSnapshot(appVersion: String): AppBackupData =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val rawTypeGrades = typeGradeDao.getAllTypeGrades()
            val rawThemePalettes = themePaletteDao.getAllThemePalettes()
            val rawSemesters = semesterDao.getAllSemesters()
            val rawCourses = courseDao.getAllRawCourses()
            val rawGrades = gradeDao.getAllRawGrades()
            val rawSubGrades = subGradeDao.getAllSubGrades()

            val typeGradeSyncById = rawTypeGrades.associate { it.id to it.syncId }
            val themePaletteSyncById = rawThemePalettes.associate { it.id to it.syncId }
            val semesterSyncById = rawSemesters.associate { it.id to it.syncId }
            val courseSyncById = rawCourses.associate { it.id to it.syncId }
            val gradeSyncById = rawGrades.associate { it.id to it.syncId }

            val typeGrades = rawTypeGrades.map { entity ->
                BackupTypeGrade(
                    id = entity.id,
                    syncId = entity.syncId,
                    title = entity.title,
                    max = entity.max,
                    minToPass = entity.minToPass,
                    isFromSystem = entity.isFromSystem,
                    isDirectPercentage = entity.isDirectPercentage,
                    active = entity.active,
                    updatedAtEpochMillis = entity.updatedAt,
                )
            }
            val themePalettes = rawThemePalettes.map { entity ->
                BackupThemePalette(
                    id = entity.id,
                    syncId = entity.syncId,
                    title = entity.title,
                    isDark = entity.isDark,
                    isFromSystem = entity.isFromSystem,
                    primaryColor = entity.primaryColor,
                    secondaryColor = entity.secondaryColor,
                    successColor = entity.successColor,
                    warningColor = entity.warningColor,
                    errorColor = entity.errorColor,
                    backgroundColor = entity.backgroundColor,
                    surfaceColor = entity.surfaceColor,
                    surfaceVariantColor = entity.surfaceVariantColor,
                    inverseSurfaceColor = entity.inverseSurfaceColor,
                    onBackgroundColor = entity.onBackgroundColor,
                    onSurfaceColor = entity.onSurfaceColor,
                    updatedAtEpochMillis = entity.updatedAt,
                )
            }
            val semesters = rawSemesters.map { entity ->
                BackupSemester(
                    id = entity.id,
                    syncId = entity.syncId,
                    title = entity.title,
                    updatedAtEpochMillis = entity.updatedAt,
                )
            }
            val courses = rawCourses.map { entity ->
                BackupCourse(
                    id = entity.id,
                    syncId = entity.syncId,
                    semesterId = entity.semesterId,
                    semesterSyncId = entity.semesterId?.let { semesterSyncById[it] },
                    typeGradeId = entity.typeGradeId,
                    typeGradeSyncId = typeGradeSyncById[entity.typeGradeId].orEmpty(),
                    title = entity.title,
                    uc = entity.uc,
                    updatedAtEpochMillis = entity.updatedAt,
                )
            }
            val grades = rawGrades.map { entity ->
                BackupGrade(
                    id = entity.id,
                    syncId = entity.syncId,
                    courseId = entity.courseId,
                    courseSyncId = courseSyncById[entity.courseId].orEmpty(),
                    title = entity.title,
                    description = entity.description,
                    gradePercentage = entity.gradePercentage,
                    weightingPercentage = entity.weightingPercentage,
                    createdAtEpochMillis = entity.createdAt.time,
                    updatedAtEpochMillis = entity.updatedAt.takeIf { it > 0L } ?: entity.createdAt.time,
                )
            }
            val subGrades = rawSubGrades.map { entity ->
                BackupSubGrade(
                    id = entity.id,
                    syncId = entity.syncId,
                    gradeId = entity.gradeId,
                    gradeSyncId = gradeSyncById[entity.gradeId].orEmpty(),
                    title = entity.title,
                    gradePercentage = entity.gradePercentage,
                    updatedAtEpochMillis = entity.updatedAt,
                )
            }
            val selectedPaletteId = appConfigRepository.getSelectedThemePaletteId()
            val defaultTypeGradeId = appConfigRepository.getDefaultTypeGradeId()
            val preferences = BackupPreferences(
                selectedThemePaletteId = selectedPaletteId,
                selectedThemePaletteSyncId = themePaletteSyncById[selectedPaletteId]
                    ?: "system:theme_palette:$selectedPaletteId",
                languageTag = appConfigRepository.getLanguageTag(),
                roundFinalCourseAverage = appConfigRepository.isRoundFinalCourseAverage(),
                soundEffectsEnabled = appConfigRepository.isSoundEffectsEnabled(),
                defaultTypeGradeId = defaultTypeGradeId,
                defaultTypeGradeSyncId = typeGradeSyncById[defaultTypeGradeId]
                    ?: "system:type_grade:$defaultTypeGradeId",
                updatedAtEpochMillis = syncMetadataStore.getPreferencesUpdatedAt(),
            )
            val tombstones = collectTombstones()
            AppBackupData(
                schemaVersion = AppBackupData.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMillis = now,
                appVersion = appVersion,
                preferences = preferences,
                typeGrades = typeGrades,
                themePalettes = themePalettes,
                semesters = semesters,
                courses = courses,
                grades = grades,
                subGrades = subGrades,
                tombstones = tombstones,
            )
        }

    override suspend fun buildSyncHistory(): SyncHistoryData = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val events = syncChangeLogDao.getAllEvents().mapNotNull { row ->
            val type = runCatching { SyncEntityType.valueOf(row.entityType) }.getOrNull() ?: return@mapNotNull null
            val op = runCatching { SyncOperation.valueOf(row.operation) }.getOrNull() ?: return@mapNotNull null
            SyncChangeEvent(
                eventId = row.eventId,
                entityType = type,
                entitySyncId = row.entitySyncId,
                operation = op,
                timestampEpochMillis = row.timestampEpochMillis,
                sourceId = row.sourceId,
                summary = row.summary,
            )
        }
        val tombstones = collectTombstones(events)
        SyncHistoryData(
            schemaVersion = SyncHistoryData.CURRENT_SCHEMA_VERSION,
            updatedAtEpochMillis = now,
            events = events,
            tombstones = tombstones,
        )
    }

    override suspend fun exportToJson(appVersion: String): String {
        val snapshot = buildBackupSnapshot(appVersion)
        return BackupJsonCodec.encode(snapshot)
    }

    override suspend fun importFromJson(rawJson: String): Result<BackupImportSummary> {
        return BackupJsonCodec.decode(rawJson).fold(
            onSuccess = { data -> applyBackupData(data) },
            onFailure = { error -> Result.failure(error) },
        )
    }

    override suspend fun applyBackupData(data: AppBackupData): Result<BackupImportSummary> {
        val history = buildSyncHistory().let { current ->
            current.copy(
                tombstones = (current.tombstones + data.tombstones)
                    .filter { it.entitySyncId.isNotBlank() }
                    .groupBy { it.entityType to it.entitySyncId }
                    .mapNotNull { (_, list) -> list.maxByOrNull { it.deletedAtEpochMillis } }
            )
        }
        return applyMergedState(data, history)
    }

    override suspend fun applyMergedState(
        data: AppBackupData,
        history: SyncHistoryData,
    ): Result<BackupImportSummary> = withContext(Dispatchers.IO) {
        val normalized = BackupJsonCodec.normalize(data)
        BackupJsonCodec.validate(normalized).getOrElse { return@withContext Result.failure(it) }
        try {
            var resolvedSelectedPaletteId = normalized.preferences.selectedThemePaletteId
            var resolvedDefaultTypeGradeId = normalized.preferences.defaultTypeGradeId

            transactionRunner.runInTransaction {
                // Preservar los IDs locales existentes por syncId para mantener estabilidad en la UI
                val existingTypeGradeIdBySync = typeGradeDao.getAllTypeGrades().associate { it.syncId to it.id }
                val existingPaletteIdBySync = themePaletteDao.getAllThemePalettes().associate { it.syncId to it.id }
                val existingSemesterIdBySync = semesterDao.getAllSemesters().associate { it.syncId to it.id }
                val existingCourseIdBySync = courseDao.getAllRawCourses().associate { it.syncId to it.id }
                val existingGradeIdBySync = gradeDao.getAllRawGrades().associate { it.syncId to it.id }
                val existingSubGradeIdBySync = subGradeDao.getAllSubGrades().associate { it.syncId to it.id }

                val typeGradeIdBySync = allocateLocalIds(
                    items = normalized.typeGrades,
                    syncIdOf = { it.syncId },
                    preferredIdOf = { it.id },
                    existingBySync = existingTypeGradeIdBySync,
                )
                val paletteIdBySync = allocateLocalIds(
                    items = normalized.themePalettes,
                    syncIdOf = { it.syncId },
                    preferredIdOf = { it.id },
                    existingBySync = existingPaletteIdBySync,
                )
                val semesterIdBySync = allocateLocalIds(
                    items = normalized.semesters,
                    syncIdOf = { it.syncId },
                    preferredIdOf = { it.id },
                    existingBySync = existingSemesterIdBySync,
                )
                val courseIdBySync = allocateLocalIds(
                    items = normalized.courses,
                    syncIdOf = { it.syncId },
                    preferredIdOf = { it.id },
                    existingBySync = existingCourseIdBySync,
                )
                val gradeIdBySync = allocateLocalIds(
                    items = normalized.grades,
                    syncIdOf = { it.syncId },
                    preferredIdOf = { it.id },
                    existingBySync = existingGradeIdBySync,
                )
                val subGradeIdBySync = allocateLocalIds(
                    items = normalized.subGrades,
                    syncIdOf = { it.syncId },
                    preferredIdOf = { it.id },
                    existingBySync = existingSubGradeIdBySync,
                )

                // Delete children first to satisfy FK constraints cleanly
                subGradeDao.deleteAllSubGrades()
                gradeDao.deleteAllGrades()
                courseDao.deleteAllCourses()
                semesterDao.deleteAllSemesters()

                if (normalized.typeGrades.isNotEmpty()) {
                    typeGradeDao.deleteAllTypeGrades()
                    typeGradeDao.replaceTypeGrades(
                        normalized.typeGrades.map { item ->
                            TypeGradeEntity(
                                id = typeGradeIdBySync.getValue(item.syncId),
                                title = item.title,
                                max = item.max,
                                minToPass = item.minToPass,
                                isFromSystem = item.isFromSystem,
                                isDirectPercentage = item.isDirectPercentage,
                                active = item.active,
                                syncId = item.syncId,
                                updatedAt = item.updatedAtEpochMillis,
                            )
                        }
                    )
                }

                if (normalized.themePalettes.isNotEmpty()) {
                    themePaletteDao.deleteAllThemePalettes()
                    themePaletteDao.replaceThemePalettes(
                        normalized.themePalettes.map { item ->
                            ThemePaletteEntity(
                                id = paletteIdBySync.getValue(item.syncId),
                                title = item.title,
                                isDark = item.isDark,
                                isFromSystem = item.isFromSystem,
                                primaryColor = item.primaryColor,
                                secondaryColor = item.secondaryColor,
                                successColor = item.successColor,
                                warningColor = item.warningColor,
                                errorColor = item.errorColor,
                                backgroundColor = item.backgroundColor,
                                surfaceColor = item.surfaceColor,
                                surfaceVariantColor = item.surfaceVariantColor,
                                inverseSurfaceColor = item.inverseSurfaceColor,
                                onBackgroundColor = item.onBackgroundColor,
                                onSurfaceColor = item.onSurfaceColor,
                                syncId = item.syncId,
                                updatedAt = item.updatedAtEpochMillis,
                            )
                        }
                    )
                }

                if (normalized.semesters.isNotEmpty()) {
                    semesterDao.replaceSemesters(
                        normalized.semesters.map { item ->
                            SemesterEntity(
                                id = semesterIdBySync.getValue(item.syncId),
                                title = item.title,
                                syncId = item.syncId,
                                updatedAt = item.updatedAtEpochMillis,
                            )
                        }
                    )
                }

                if (normalized.courses.isNotEmpty()) {
                    courseDao.replaceCourses(
                        normalized.courses.map { item ->
                            val localSemesterId = item.semesterSyncId?.let { semesterIdBySync[it] }
                            val localTypeGradeId = typeGradeIdBySync[item.typeGradeSyncId]
                                ?: existingTypeGradeIdBySync[item.typeGradeSyncId]
                                ?: item.typeGradeId
                            CourseEntity(
                                id = courseIdBySync.getValue(item.syncId),
                                semesterId = localSemesterId,
                                typeGradeId = localTypeGradeId,
                                title = item.title,
                                uc = item.uc,
                                syncId = item.syncId,
                                updatedAt = item.updatedAtEpochMillis,
                            )
                        }
                    )
                }

                if (normalized.grades.isNotEmpty()) {
                    gradeDao.replaceGrades(
                        normalized.grades.map { item ->
                            GradeEntity(
                                id = gradeIdBySync.getValue(item.syncId),
                                courseId = courseIdBySync.getValue(item.courseSyncId),
                                title = item.title,
                                description = item.description,
                                gradePercentage = item.gradePercentage,
                                weightingPercentage = item.weightingPercentage,
                                createdAt = Date(item.createdAtEpochMillis),
                                syncId = item.syncId,
                                updatedAt = item.updatedAtEpochMillis,
                            )
                        }
                    )
                }

                if (normalized.subGrades.isNotEmpty()) {
                    subGradeDao.replaceSubGrades(
                        normalized.subGrades.map { item ->
                            SubGradeEntity(
                                id = subGradeIdBySync.getValue(item.syncId),
                                gradeId = gradeIdBySync.getValue(item.gradeSyncId),
                                title = item.title,
                                gradePercentage = item.gradePercentage,
                                syncId = item.syncId,
                                updatedAt = item.updatedAtEpochMillis,
                            )
                        }
                    )
                }

                // Persistir historial de cambios unificado
                val cutoff = System.currentTimeMillis() - SyncHistoryData.RETENTION_MS
                syncChangeLogDao.deleteAllEvents()
                if (history.events.isNotEmpty()) {
                    syncChangeLogDao.insertEvents(
                        history.events
                            .filter { it.timestampEpochMillis >= cutoff || System.currentTimeMillis() < SyncHistoryData.RETENTION_MS }
                            .take(SyncHistoryData.MAX_EVENTS)
                            .map { event ->
                                SyncChangeLogEntity(
                                    eventId = event.eventId,
                                    entityType = event.entityType.name,
                                    entitySyncId = event.entitySyncId,
                                    operation = event.operation.name,
                                    timestampEpochMillis = event.timestampEpochMillis,
                                    sourceId = event.sourceId,
                                    summary = event.summary,
                                )
                            }
                    )
                }

                resolvedSelectedPaletteId = paletteIdBySync[normalized.preferences.selectedThemePaletteSyncId]
                    ?: existingPaletteIdBySync[normalized.preferences.selectedThemePaletteSyncId]
                    ?: normalized.preferences.selectedThemePaletteId
                resolvedDefaultTypeGradeId = typeGradeIdBySync[normalized.preferences.defaultTypeGradeSyncId]
                    ?: existingTypeGradeIdBySync[normalized.preferences.defaultTypeGradeSyncId]
                    ?: normalized.preferences.defaultTypeGradeId
            }

            // Restore preferences after DB transaction succeeds
            val prefs = normalized.preferences
            appConfigRepository.setSelectedThemePaletteId(resolvedSelectedPaletteId)
            appConfigRepository.setLanguageTag(prefs.languageTag)
            appConfigRepository.setRoundFinalCourseAverage(prefs.roundFinalCourseAverage)
            appConfigRepository.setSoundEffectsEnabled(prefs.soundEffectsEnabled)
            appConfigRepository.setDefaultTypeGradeId(resolvedDefaultTypeGradeId)

            syncMetadataStore.setPreferencesUpdatedAt(prefs.updatedAtEpochMillis)
            syncMetadataStore.replaceTombstones(history.tombstones)

            Result.success(
                BackupImportSummary(
                    semestersCount = normalized.semesters.size,
                    coursesCount = normalized.courses.size,
                    gradesCount = normalized.grades.size,
                    subGradesCount = normalized.subGrades.size,
                    typeGradesCount = normalized.typeGrades.size,
                    themePalettesCount = normalized.themePalettes.size,
                    schemaVersion = normalized.schemaVersion,
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun recordTombstone(
        entityType: SyncEntityType,
        entityId: Int,
        deletedAtEpochMillis: Long,
    ) {
        syncMetadataStore.recordTombstone(entityType, entityId, deletedAtEpochMillis)
        syncChangeLogDao.insertEvent(
            SyncChangeLogEntity(
                eventId = UUID.randomUUID().toString(),
                entityType = entityType.name,
                entitySyncId = "legacy:${entityType.name.lowercase()}:$entityId",
                operation = SyncOperation.DELETE.name,
                timestampEpochMillis = deletedAtEpochMillis,
                sourceId = "device:${syncMetadataStore.getOrCreateDeviceId()}",
            )
        )
    }

    private suspend fun collectTombstones(
        cachedEvents: List<SyncChangeEvent>? = null,
    ): List<BackupTombstone> {
        val fromLog = (cachedEvents ?: syncChangeLogDao.getAllDeleteEvents().mapNotNull { row ->
            val type = runCatching { SyncEntityType.valueOf(row.entityType) }.getOrNull() ?: return@mapNotNull null
            SyncChangeEvent(
                eventId = row.eventId,
                entityType = type,
                entitySyncId = row.entitySyncId,
                operation = SyncOperation.DELETE,
                timestampEpochMillis = row.timestampEpochMillis,
                sourceId = row.sourceId,
                summary = row.summary,
            )
        })
            .filter { it.operation == SyncOperation.DELETE && it.entitySyncId.isNotBlank() }
            .map {
                BackupTombstone(
                    entityType = it.entityType,
                    entitySyncId = it.entitySyncId,
                    deletedAtEpochMillis = it.timestampEpochMillis,
                )
            }
        val fromPrefs = syncMetadataStore.getTombstones().filter { it.entitySyncId.isNotBlank() }
        return (fromLog + fromPrefs)
            .groupBy { it.entityType to it.entitySyncId }
            .mapNotNull { (_, list) -> list.maxByOrNull { it.deletedAtEpochMillis } }
    }

    private fun <T> allocateLocalIds(
        items: List<T>,
        syncIdOf: (T) -> String,
        preferredIdOf: (T) -> Int,
        existingBySync: Map<String, Int>,
    ): Map<String, Int> {
        val allocated = LinkedHashMap<String, Int>()
        val usedIds = mutableSetOf<Int>()

        // 1. Mantener los IDs locales existentes para registros ya conocidos
        items.forEach { item ->
            val syncId = syncIdOf(item)
            val existingId = existingBySync[syncId]
            if (existingId != null && existingId > 0 && existingId !in usedIds) {
                allocated[syncId] = existingId
                usedIds.add(existingId)
            }
        }

        // 2. Respetar ID preferido si está libre (ej. registros del sistema 1..4 o importaciones limpias)
        items.forEach { item ->
            val syncId = syncIdOf(item)
            if (syncId in allocated) return@forEach
            val preferred = preferredIdOf(item)
            if (preferred > 0 && preferred !in usedIds) {
                allocated[syncId] = preferred
                usedIds.add(preferred)
            }
        }

        // 3. Asignar nuevos IDs secuenciales sin colisión para los restantes
        var nextId = (usedIds.maxOrNull() ?: 0) + 1
        items.forEach { item ->
            val syncId = syncIdOf(item)
            if (syncId in allocated) return@forEach
            while (nextId in usedIds) nextId++
            allocated[syncId] = nextId
            usedIds.add(nextId)
            nextId++
        }

        return allocated
    }
}
