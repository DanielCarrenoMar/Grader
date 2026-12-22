package com.app.grader.domain.sync

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Política de nombres y retención de backups semanales en la carpeta `backup` de Google Drive.
 */
object WeeklyBackupPolicy {
    const val DATA_FOLDER_NAME = "data"
    const val BACKUP_FOLDER_NAME = "backup"
    const val ROOT_FOLDER_NAME = "Grader"
    const val MANIFEST_FILE_NAME = "manifest.json"
    const val PREFERENCES_FILE_NAME = "preferences.json"
    const val TYPE_GRADES_FILE_NAME = "type_grades.json"
    const val THEME_PALETTES_FILE_NAME = "theme_palettes.json"
    const val SEMESTERS_FILE_NAME = "semesters.json"
    const val COURSES_FILE_NAME = "courses.json"
    const val GRADES_FILE_NAME = "grades.json"
    const val SUB_GRADES_FILE_NAME = "sub_grades.json"
    const val HISTORY_FILE_NAME = "sync_history.json"
    const val EXTERNAL_CHANGES_FILE_NAME = "external_changes.json"
    const val BACKUP_FILE_PREFIX = "grader_backup_"
    const val BACKUP_FILE_SUFFIX = ".json"
    const val DEFAULT_RETENTION_WEEKS = 12

    fun rootFolderName(applicationId: String): String =
        "$ROOT_FOLDER_NAME $applicationId"

    fun currentWeekKey(epochMillis: Long = System.currentTimeMillis()): String {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            timeInMillis = epochMillis
        }
        val year = calendar.get(Calendar.YEAR)
        val week = calendar.get(Calendar.WEEK_OF_YEAR)
        val month = calendar.get(Calendar.MONTH)
        // Ajuste ISO para fin/inicio de año cuando la semana pertenece al año adyacente
        val isoYear = when {
            month == Calendar.DECEMBER && week == 1 -> year + 1
            month == Calendar.JANUARY && week >= 52 -> year - 1
            else -> year
        }
        return String.format(Locale.US, "%04d-W%02d", isoYear, week)
    }

    fun backupFileName(weekKey: String): String =
        "$BACKUP_FILE_PREFIX$weekKey$BACKUP_FILE_SUFFIX"

    fun extractWeekKey(fileName: String): String? {
        if (!fileName.startsWith(BACKUP_FILE_PREFIX) || !fileName.endsWith(BACKUP_FILE_SUFFIX)) {
            return null
        }
        return fileName.removePrefix(BACKUP_FILE_PREFIX).removeSuffix(BACKUP_FILE_SUFFIX)
            .takeIf { it.matches(Regex("\\d{4}-W\\d{2}")) }
    }

    fun selectFilesToDelete(
        existingFileNames: List<String>,
        retentionWeeks: Int = DEFAULT_RETENTION_WEEKS,
    ): List<String> {
        val keyed = existingFileNames.mapNotNull { name ->
            extractWeekKey(name)?.let { key -> key to name }
        }.sortedByDescending { it.first }
        if (keyed.size <= retentionWeeks.coerceAtLeast(1)) return emptyList()
        return keyed.drop(retentionWeeks.coerceAtLeast(1)).map { it.second }
    }
}
