package com.app.grader.domain.model.backup

import kotlinx.serialization.Serializable

/**
 * Contrato JSON versionado compartido entre:
 * - Exportación / importación local.
 * - Sincronización automática multidispositivo y backups semanales en Google Drive.
 *
 * `schemaVersion = 1` usa `syncId` (UUID global) como clave canónica para evitar
 * colisiones de IDs autoincrementales entre dispositivos y apps externas.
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
    val selectedThemePaletteSyncId: String = "",
    val languageTag: String = "",
    val roundFinalCourseAverage: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val defaultTypeGradeId: Int = 3,
    val defaultTypeGradeSyncId: String = "",
    val updatedAtEpochMillis: Long = 0L,
)

@Serializable
data class BackupTypeGrade(
    val id: Int = 0,
    val syncId: String = "",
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
    val id: Int = 0,
    val syncId: String = "",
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
    val id: Int = 0,
    val syncId: String = "",
    val title: String,
    val updatedAtEpochMillis: Long = 0L,
    val externalSource: String? = null,
)

@Serializable
data class BackupCourse(
    val id: Int = 0,
    val syncId: String = "",
    val semesterId: Int? = null,
    val semesterSyncId: String? = null,
    val typeGradeId: Int = 3,
    val typeGradeSyncId: String = "",
    val title: String,
    val uc: Int,
    val updatedAtEpochMillis: Long = 0L,
    val externalSource: String? = null,
)

@Serializable
data class BackupGrade(
    val id: Int = 0,
    val syncId: String = "",
    val courseId: Int = 0,
    val courseSyncId: String = "",
    val title: String,
    val description: String = "",
    val gradePercentage: Double? = null,
    val weightingPercentage: Double,
    val createdAtEpochMillis: Long = 0L,
    val updatedAtEpochMillis: Long = 0L,
    val externalSource: String? = null,
)

@Serializable
data class BackupSubGrade(
    val id: Int = 0,
    val syncId: String = "",
    val gradeId: Int = 0,
    val gradeSyncId: String = "",
    val title: String,
    val gradePercentage: Double? = null,
    val updatedAtEpochMillis: Long = 0L,
    val externalSource: String? = null,
)

@Serializable
data class BackupTombstone(
    val entityType: SyncEntityType,
    val entitySyncId: String = "",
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
    PREFERENCES,
}

@Serializable
enum class SyncOperation {
    CREATE,
    UPDATE,
    DELETE,
}

@Serializable
data class SyncChangeEvent(
    val eventId: String,
    val entityType: SyncEntityType,
    val entitySyncId: String,
    val operation: SyncOperation,
    val timestampEpochMillis: Long,
    val sourceId: String,
    val summary: String? = null,
)

/**
 * Contenido del archivo `Grader/data/sync_history.json` en Google Drive.
 * Conserva el historial de cambios (CREATE/UPDATE/DELETE) y tombstones compactados.
 */
@Serializable
data class SyncHistoryData(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val updatedAtEpochMillis: Long = 0L,
    val events: List<SyncChangeEvent> = emptyList(),
    val tombstones: List<BackupTombstone> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val MAX_EVENTS = 1000
        const val RETENTION_MS = 90L * 24L * 60L * 60L * 1000L
    }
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
