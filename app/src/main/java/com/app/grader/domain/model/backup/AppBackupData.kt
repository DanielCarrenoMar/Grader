package com.app.grader.domain.model.backup

import kotlinx.serialization.Serializable

/**
 * Contrato JSON versionado compartido entre:
 * - Exportación / importación local (Tarea 11).
 * - Sincronización automática y backups semanales en Google Drive (Tarea 2).
 */
@Serializable
data class AppBackupData(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtEpochMillis: Long,
    val appVersion: String = "",
    val preferences: BackupPreferences = BackupPreferences(),
    val typeGrades: List<BackupTypeGrade> = emptyList(),
    val themePalettes: List<BackupThemePalette> = emptyList(),
    val semesters: List<BackupSemester> = emptyList(),
    val courses: List<BackupCourse> = emptyList(),
    val grades: List<BackupGrade> = emptyList(),
    val subGrades: List<BackupSubGrade> = emptyList(),
    val tombstones: List<BackupTombstone> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val MIME_TYPE_JSON = "application/json"
    }
}

@Serializable
data class BackupPreferences(
    val selectedThemePaletteId: Int = 1,
    val languageTag: String = "",
    val roundFinalCourseAverage: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val defaultTypeGradeId: Int = 3,
    val updatedAtEpochMillis: Long = 0L,
)

@Serializable
data class BackupTypeGrade(
    val id: Int,
    val title: String,
    val max: Int,
    val minToPass: Double? = null,
    val isFromSystem: Boolean = false,
    val isDirectPercentage: Boolean = false,
    val active: Boolean = true,
    val updatedAtEpochMillis: Long = 0L,
)

@Serializable
data class BackupThemePalette(
    val id: Int,
    val title: String,
    val isDark: Boolean,
    val isFromSystem: Boolean,
    val primaryColor: Long,
    val secondaryColor: Long,
    val successColor: Long,
    val warningColor: Long,
    val errorColor: Long,
    val backgroundColor: Long,
    val surfaceColor: Long,
    val surfaceVariantColor: Long,
    val inverseSurfaceColor: Long,
    val onBackgroundColor: Long,
    val onSurfaceColor: Long,
    val updatedAtEpochMillis: Long = 0L,
)

@Serializable
data class BackupSemester(
    val id: Int,
    val title: String,
    val updatedAtEpochMillis: Long = 0L,
)

@Serializable
data class BackupCourse(
    val id: Int,
    val semesterId: Int? = null,
    val typeGradeId: Int,
    val title: String,
    val uc: Int,
    val updatedAtEpochMillis: Long = 0L,
)

@Serializable
data class BackupGrade(
    val id: Int,
    val courseId: Int,
    val title: String,
    val description: String,
    val gradePercentage: Double? = null,
    val weightingPercentage: Double,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long = 0L,
)

@Serializable
data class BackupSubGrade(
    val id: Int,
    val gradeId: Int,
    val title: String,
    val gradePercentage: Double? = null,
    val updatedAtEpochMillis: Long = 0L,
)

@Serializable
data class BackupTombstone(
    val entityType: SyncEntityType,
    val entityId: Int,
    val deletedAtEpochMillis: Long,
)

@Serializable
enum class SyncEntityType {
    SEMESTER,
    COURSE,
    GRADE,
    SUB_GRADE,
    TYPE_GRADE,
    THEME_PALETTE,
}

data class BackupImportSummary(
    val semestersCount: Int,
    val coursesCount: Int,
    val gradesCount: Int,
    val subGradesCount: Int,
    val typeGradesCount: Int,
    val themePalettesCount: Int,
    val schemaVersion: Int,
)
