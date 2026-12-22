package com.app.grader.domain.model.backup

import com.app.grader.domain.sync.WeeklyBackupPolicy
import kotlinx.serialization.Serializable

/**
 * Identifica cada archivo parcial dentro de `Grader/data/` en Google Drive.
 * Permite descargar y subir únicamente los bloques que cambiaron.
 */
enum class SyncShard(val fileName: String) {
    PREFERENCES(WeeklyBackupPolicy.PREFERENCES_FILE_NAME),
    TYPE_GRADES(WeeklyBackupPolicy.TYPE_GRADES_FILE_NAME),
    THEME_PALETTES(WeeklyBackupPolicy.THEME_PALETTES_FILE_NAME),
    SEMESTERS(WeeklyBackupPolicy.SEMESTERS_FILE_NAME),
    COURSES(WeeklyBackupPolicy.COURSES_FILE_NAME),
    GRADES(WeeklyBackupPolicy.GRADES_FILE_NAME),
    SUB_GRADES(WeeklyBackupPolicy.SUB_GRADES_FILE_NAME),
}

@Serializable
data class SyncManifestData(
    val schemaVersion: Int = AppBackupData.CURRENT_SCHEMA_VERSION,
    val exportedAtEpochMillis: Long = 0L,
    val appVersion: String = "",
    val shardHashes: Map<String, String> = emptyMap(),
)

@Serializable
data class PreferencesShardData(
    val schemaVersion: Int = AppBackupData.CURRENT_SCHEMA_VERSION,
    val preferences: BackupPreferences = BackupPreferences(),
)

@Serializable
data class TypeGradesShardData(
    val schemaVersion: Int = AppBackupData.CURRENT_SCHEMA_VERSION,
    val items: List<BackupTypeGrade> = emptyList(),
)

@Serializable
data class ThemePalettesShardData(
    val schemaVersion: Int = AppBackupData.CURRENT_SCHEMA_VERSION,
    val items: List<BackupThemePalette> = emptyList(),
)

@Serializable
data class SemestersShardData(
    val schemaVersion: Int = AppBackupData.CURRENT_SCHEMA_VERSION,
    val items: List<BackupSemester> = emptyList(),
)

@Serializable
data class CoursesShardData(
    val schemaVersion: Int = AppBackupData.CURRENT_SCHEMA_VERSION,
    val items: List<BackupCourse> = emptyList(),
)

@Serializable
data class GradesShardData(
    val schemaVersion: Int = AppBackupData.CURRENT_SCHEMA_VERSION,
    val items: List<BackupGrade> = emptyList(),
)

@Serializable
data class SubGradesShardData(
    val schemaVersion: Int = AppBackupData.CURRENT_SCHEMA_VERSION,
    val items: List<BackupSubGrade> = emptyList(),
)
