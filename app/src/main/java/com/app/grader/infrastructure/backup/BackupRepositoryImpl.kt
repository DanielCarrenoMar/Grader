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
import com.app.grader.domain.model.backup.BackupTypeGrade
import com.app.grader.domain.model.backup.SyncEntityType
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.repository.BackupRepository
import com.app.grader.infrastructure.database.TransactionRunner
import com.app.grader.infrastructure.database.dao.CourseDao
import com.app.grader.infrastructure.database.dao.GradeDao
import com.app.grader.infrastructure.database.dao.SemesterDao
import com.app.grader.infrastructure.database.dao.SubGradeDao
import com.app.grader.infrastructure.database.dao.ThemePaletteDao
import com.app.grader.infrastructure.database.dao.TypeGradeDao
import com.app.grader.infrastructure.database.entitites.CourseEntity
import com.app.grader.infrastructure.database.entitites.GradeEntity
import com.app.grader.infrastructure.database.entitites.SemesterEntity
import com.app.grader.infrastructure.database.entitites.SubGradeEntity
import com.app.grader.infrastructure.database.entitites.ThemePaletteEntity
import com.app.grader.infrastructure.database.entitites.TypeGradeEntity
import com.app.grader.infrastructure.sync.SyncMetadataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date
import javax.inject.Inject

class BackupRepositoryImpl @Inject constructor(
    private val semesterDao: SemesterDao,
    private val courseDao: CourseDao,
    private val gradeDao: GradeDao,
    private val subGradeDao: SubGradeDao,
    private val typeGradeDao: TypeGradeDao,
    private val themePaletteDao: ThemePaletteDao,
    private val appConfigRepository: AppConfigRepository,
    private val transactionRunner: TransactionRunner,
    private val syncMetadataStore: SyncMetadataStore,
) : BackupRepository {

    override suspend fun buildBackupSnapshot(appVersion: String): AppBackupData =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val typeGrades = typeGradeDao.getAllTypeGrades().map { entity ->
                BackupTypeGrade(
                    id = entity.id,
                    title = entity.title,
                    max = entity.max,
                    minToPass = entity.minToPass,
                    isFromSystem = entity.isFromSystem,
                    isDirectPercentage = entity.isDirectPercentage,
                    active = entity.active,
                    updatedAtEpochMillis = syncMetadataStore.getUpdatedAt(SyncEntityType.TYPE_GRADE, entity.id),
                )
            }
            val themePalettes = themePaletteDao.getAllThemePalettes().map { entity ->
                BackupThemePalette(
                    id = entity.id,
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
                    updatedAtEpochMillis = syncMetadataStore.getUpdatedAt(SyncEntityType.THEME_PALETTE, entity.id),
                )
            }
            val semesters = semesterDao.getAllSemesters().map { entity ->
                BackupSemester(
                    id = entity.id,
                    title = entity.title,
                    updatedAtEpochMillis = syncMetadataStore.getUpdatedAt(SyncEntityType.SEMESTER, entity.id),
                )
            }
            val courses = courseDao.getAllCourses().map { row ->
                BackupCourse(
                    id = row.id,
                    semesterId = row.semesterId,
                    typeGradeId = row.typeGradeId,
                    title = row.title,
                    uc = row.uc,
                    updatedAtEpochMillis = syncMetadataStore.getUpdatedAt(SyncEntityType.COURSE, row.id),
                )
            }
            val grades = gradeDao.getAllRawGrades().map { entity ->
                BackupGrade(
                    id = entity.id,
                    courseId = entity.courseId,
                    title = entity.title,
                    description = entity.description,
                    gradePercentage = entity.gradePercentage,
                    weightingPercentage = entity.weightingPercentage,
                    createdAtEpochMillis = entity.createdAt.time,
                    updatedAtEpochMillis = syncMetadataStore
                        .getUpdatedAt(SyncEntityType.GRADE, entity.id)
                        .takeIf { it > 0L } ?: entity.createdAt.time,
                )
            }
            val subGrades = subGradeDao.getAllSubGrades().map { entity ->
                BackupSubGrade(
                    id = entity.id,
                    gradeId = entity.gradeId,
                    title = entity.title,
                    gradePercentage = entity.gradePercentage,
                    updatedAtEpochMillis = syncMetadataStore.getUpdatedAt(SyncEntityType.SUB_GRADE, entity.id),
                )
            }
            val preferences = BackupPreferences(
                selectedThemePaletteId = appConfigRepository.getSelectedThemePaletteId(),
                languageTag = appConfigRepository.getLanguageTag(),
                roundFinalCourseAverage = appConfigRepository.isRoundFinalCourseAverage(),
                soundEffectsEnabled = appConfigRepository.isSoundEffectsEnabled(),
                defaultTypeGradeId = appConfigRepository.getDefaultTypeGradeId(),
                updatedAtEpochMillis = syncMetadataStore.getPreferencesUpdatedAt(),
            )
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
                tombstones = syncMetadataStore.getTombstones(),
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

    override suspend fun applyBackupData(data: AppBackupData): Result<BackupImportSummary> =
        withContext(Dispatchers.IO) {
            BackupJsonCodec.validate(data).getOrElse { return@withContext Result.failure(it) }
            try {
                transactionRunner.runInTransaction {
                    // Delete children first to satisfy FK constraints cleanly
                    subGradeDao.deleteAllSubGrades()
                    gradeDao.deleteAllGrades()
                    courseDao.deleteAllCourses()
                    semesterDao.deleteAllSemesters()

                    if (data.typeGrades.isNotEmpty()) {
                        typeGradeDao.deleteAllTypeGrades()
                        typeGradeDao.replaceTypeGrades(
                            data.typeGrades.map { item ->
                                TypeGradeEntity(
                                    id = item.id,
                                    title = item.title,
                                    max = item.max,
                                    minToPass = item.minToPass,
                                    isFromSystem = item.isFromSystem,
                                    isDirectPercentage = item.isDirectPercentage,
                                    active = item.active,
                                )
                            }
                        )
                    }

                    if (data.themePalettes.isNotEmpty()) {
                        themePaletteDao.deleteAllThemePalettes()
                        themePaletteDao.replaceThemePalettes(
                            data.themePalettes.map { item ->
                                ThemePaletteEntity(
                                    id = item.id,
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
                                )
                            }
                        )
                    }

                    if (data.semesters.isNotEmpty()) {
                        semesterDao.replaceSemesters(
                            data.semesters.map { item ->
                                SemesterEntity(id = item.id, title = item.title)
                            }
                        )
                    }

                    if (data.courses.isNotEmpty()) {
                        courseDao.replaceCourses(
                            data.courses.map { item ->
                                CourseEntity(
                                    id = item.id,
                                    semesterId = item.semesterId,
                                    typeGradeId = item.typeGradeId,
                                    title = item.title,
                                    uc = item.uc,
                                )
                            }
                        )
                    }

                    if (data.grades.isNotEmpty()) {
                        gradeDao.replaceGrades(
                            data.grades.map { item ->
                                GradeEntity(
                                    id = item.id,
                                    courseId = item.courseId,
                                    title = item.title,
                                    description = item.description,
                                    gradePercentage = item.gradePercentage,
                                    weightingPercentage = item.weightingPercentage,
                                    createdAt = Date(item.createdAtEpochMillis),
                                )
                            }
                        )
                    }

                    if (data.subGrades.isNotEmpty()) {
                        subGradeDao.replaceSubGrades(
                            data.subGrades.map { item ->
                                SubGradeEntity(
                                    id = item.id,
                                    gradeId = item.gradeId,
                                    title = item.title,
                                    gradePercentage = item.gradePercentage,
                                )
                            }
                        )
                    }
                }

                // Restore preferences after DB transaction succeeds
                val prefs = data.preferences
                appConfigRepository.setSelectedThemePaletteId(prefs.selectedThemePaletteId)
                appConfigRepository.setLanguageTag(prefs.languageTag)
                appConfigRepository.setRoundFinalCourseAverage(prefs.roundFinalCourseAverage)
                appConfigRepository.setSoundEffectsEnabled(prefs.soundEffectsEnabled)
                appConfigRepository.setDefaultTypeGradeId(prefs.defaultTypeGradeId)

                // Sync timestamps & tombstones
                syncMetadataStore.setPreferencesUpdatedAt(prefs.updatedAtEpochMillis)
                data.typeGrades.forEach { syncMetadataStore.setUpdatedAt(SyncEntityType.TYPE_GRADE, it.id, it.updatedAtEpochMillis) }
                data.themePalettes.forEach { syncMetadataStore.setUpdatedAt(SyncEntityType.THEME_PALETTE, it.id, it.updatedAtEpochMillis) }
                data.semesters.forEach { syncMetadataStore.setUpdatedAt(SyncEntityType.SEMESTER, it.id, it.updatedAtEpochMillis) }
                data.courses.forEach { syncMetadataStore.setUpdatedAt(SyncEntityType.COURSE, it.id, it.updatedAtEpochMillis) }
                data.grades.forEach { syncMetadataStore.setUpdatedAt(SyncEntityType.GRADE, it.id, it.updatedAtEpochMillis) }
                data.subGrades.forEach { syncMetadataStore.setUpdatedAt(SyncEntityType.SUB_GRADE, it.id, it.updatedAtEpochMillis) }
                syncMetadataStore.replaceTombstones(data.tombstones)

                Result.success(
                    BackupImportSummary(
                        semestersCount = data.semesters.size,
                        coursesCount = data.courses.size,
                        gradesCount = data.grades.size,
                        subGradesCount = data.subGrades.size,
                        typeGradesCount = data.typeGrades.size,
                        themePalettesCount = data.themePalettes.size,
                        schemaVersion = data.schemaVersion,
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
    }
}
