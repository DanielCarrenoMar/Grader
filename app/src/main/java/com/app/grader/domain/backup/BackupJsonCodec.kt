package com.app.grader.domain.backup

import com.app.grader.domain.model.backup.AppBackupData
import com.app.grader.domain.model.backup.BackupCourse
import com.app.grader.domain.model.backup.BackupGrade
import com.app.grader.domain.model.backup.BackupSemester
import com.app.grader.domain.model.backup.BackupSubGrade
import com.app.grader.domain.model.backup.BackupThemePalette
import com.app.grader.domain.model.backup.BackupTombstone
import com.app.grader.domain.model.backup.BackupTypeGrade
import com.app.grader.domain.model.backup.CoursesShardData
import com.app.grader.domain.model.backup.ExternalChangesFile
import com.app.grader.domain.model.backup.GradesShardData
import com.app.grader.domain.model.backup.PreferencesShardData
import com.app.grader.domain.model.backup.SemestersShardData
import com.app.grader.domain.model.backup.SubGradesShardData
import com.app.grader.domain.model.backup.SyncEntityType
import com.app.grader.domain.model.backup.SyncHistoryData
import com.app.grader.domain.model.backup.SyncManifestData
import com.app.grader.domain.model.backup.ThemePalettesShardData
import com.app.grader.domain.model.backup.TypeGradesShardData
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.util.UUID

object BackupJsonCodec {
    val json: Json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = true
    }

    fun encode(data: AppBackupData): String {
        val normalized = normalize(data)
        return json.encodeToString(AppBackupData.serializer(), normalized)
    }

    fun decode(rawJson: String): Result<AppBackupData> {
        if (rawJson.isBlank()) {
            return Result.failure(IllegalArgumentException("Backup file is empty"))
        }
        return try {
            val parsed = json.decodeFromString(AppBackupData.serializer(), rawJson)
            val normalized = normalize(parsed)
            validate(normalized).map { normalized }
        } catch (e: SerializationException) {
            Result.failure(IllegalArgumentException("Invalid backup JSON format: ${e.message}", e))
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        }
    }

    fun encodeHistory(data: SyncHistoryData): String =
        json.encodeToString(SyncHistoryData.serializer(), data)

    fun decodeHistory(rawJson: String): Result<SyncHistoryData> {
        if (rawJson.isBlank()) {
            return Result.success(SyncHistoryData())
        }
        return try {
            Result.success(json.decodeFromString(SyncHistoryData.serializer(), rawJson))
        } catch (e: SerializationException) {
            Result.failure(IllegalArgumentException("Invalid sync history JSON format: ${e.message}", e))
        }
    }

    fun encodeExternalChanges(data: ExternalChangesFile): String =
        json.encodeToString(ExternalChangesFile.serializer(), data)

    fun decodeExternalChanges(rawJson: String): Result<ExternalChangesFile> {
        if (rawJson.isBlank()) {
            return Result.success(ExternalChangesFile())
        }
        return try {
            Result.success(json.decodeFromString(ExternalChangesFile.serializer(), rawJson))
        } catch (e: SerializationException) {
            Result.failure(IllegalArgumentException("Invalid external changes JSON format: ${e.message}", e))
        }
    }

    fun encodeManifest(data: SyncManifestData): String =
        json.encodeToString(SyncManifestData.serializer(), data)

    fun decodeManifest(rawJson: String): Result<SyncManifestData> =
        decodeShard("manifest", rawJson) { json.decodeFromString(SyncManifestData.serializer(), it) }

    fun encodePreferencesShard(data: PreferencesShardData): String =
        json.encodeToString(PreferencesShardData.serializer(), data)

    fun decodePreferencesShard(rawJson: String): Result<PreferencesShardData> =
        decodeShard("preferences", rawJson) { json.decodeFromString(PreferencesShardData.serializer(), it) }

    fun encodeTypeGradesShard(data: TypeGradesShardData): String =
        json.encodeToString(TypeGradesShardData.serializer(), data)

    fun decodeTypeGradesShard(rawJson: String): Result<TypeGradesShardData> =
        decodeShard("type_grades", rawJson) { json.decodeFromString(TypeGradesShardData.serializer(), it) }

    fun encodeThemePalettesShard(data: ThemePalettesShardData): String =
        json.encodeToString(ThemePalettesShardData.serializer(), data)

    fun decodeThemePalettesShard(rawJson: String): Result<ThemePalettesShardData> =
        decodeShard("theme_palettes", rawJson) { json.decodeFromString(ThemePalettesShardData.serializer(), it) }

    fun encodeSemestersShard(data: SemestersShardData): String =
        json.encodeToString(SemestersShardData.serializer(), data)

    fun decodeSemestersShard(rawJson: String): Result<SemestersShardData> =
        decodeShard("semesters", rawJson) { json.decodeFromString(SemestersShardData.serializer(), it) }

    fun encodeCoursesShard(data: CoursesShardData): String =
        json.encodeToString(CoursesShardData.serializer(), data)

    fun decodeCoursesShard(rawJson: String): Result<CoursesShardData> =
        decodeShard("courses", rawJson) { json.decodeFromString(CoursesShardData.serializer(), it) }

    fun encodeGradesShard(data: GradesShardData): String =
        json.encodeToString(GradesShardData.serializer(), data)

    fun decodeGradesShard(rawJson: String): Result<GradesShardData> =
        decodeShard("grades", rawJson) { json.decodeFromString(GradesShardData.serializer(), it) }

    fun encodeSubGradesShard(data: SubGradesShardData): String =
        json.encodeToString(SubGradesShardData.serializer(), data)

    fun decodeSubGradesShard(rawJson: String): Result<SubGradesShardData> =
        decodeShard("sub_grades", rawJson) { json.decodeFromString(SubGradesShardData.serializer(), it) }

    private fun <T> decodeShard(name: String, rawJson: String, parser: (String) -> T): Result<T> {
        if (rawJson.isBlank()) {
            return Result.failure(IllegalArgumentException("Shard '$name' is empty"))
        }
        return try {
            Result.success(parser(rawJson))
        } catch (e: SerializationException) {
            Result.failure(IllegalArgumentException("Invalid $name shard JSON format: ${e.message}", e))
        }
    }

    /**
     * Normaliza campos opcionales omitidos por apps externas en backups `schemaVersion = 1`.
     * - Asigna `syncId` deterministas para registros del sistema (`system:<tipo>:<id>`).
     * - Asigna UUID determinista por contenido si una app externa agregó un registro sin `syncId`.
     * - Enlaza referencias padre (`semesterSyncId`, `typeGradeSyncId`, `courseSyncId`, `gradeSyncId`).
     */
    fun normalize(data: AppBackupData): AppBackupData {
        val defaultTimestamp = data.exportedAtEpochMillis.takeIf { it > 0L } ?: 0L

        val typeGrades = data.typeGrades.map { item ->
            val syncId = item.syncId.ifBlank {
                if (item.isFromSystem && item.id > 0) "system:type_grade:${item.id}"
                else deterministicSyncId("type_grade", item.title, item.max.toString())
            }
            item.copy(syncId = syncId)
        }
        val typeGradeSyncById = typeGrades.associateBy({ it.id }, { it.syncId })
        val fallbackTypeGradeSyncId = typeGradeSyncById[3] ?: typeGrades.firstOrNull()?.syncId ?: "system:type_grade:3"

        val themePalettes = data.themePalettes.map { item ->
            val syncId = item.syncId.ifBlank {
                if (item.isFromSystem && item.id > 0) "system:theme_palette:${item.id}"
                else deterministicSyncId("theme_palette", item.title, item.isDark.toString())
            }
            item.copy(syncId = syncId)
        }
        val themePaletteSyncById = themePalettes.associateBy({ it.id }, { it.syncId })

        val semesters = data.semesters.map { item ->
            val syncId = item.syncId.ifBlank { deterministicSyncId("semester", item.title) }
            item.copy(syncId = syncId)
        }
        val semesterSyncById = semesters.associateBy({ it.id }, { it.syncId })

        val courses = data.courses.map { item ->
            val syncId = item.syncId.ifBlank {
                deterministicSyncId("course", item.title, item.uc.toString(), item.semesterSyncId ?: item.semesterId?.toString().orEmpty())
            }
            val resolvedSemesterSyncId = item.semesterSyncId?.takeIf { it.isNotBlank() }
                ?: item.semesterId?.let { semesterSyncById[it] }
            val resolvedTypeGradeSyncId = item.typeGradeSyncId.ifBlank {
                typeGradeSyncById[item.typeGradeId] ?: fallbackTypeGradeSyncId
            }
            item.copy(
                syncId = syncId,
                semesterSyncId = resolvedSemesterSyncId,
                typeGradeSyncId = resolvedTypeGradeSyncId,
            )
        }
        val courseSyncById = courses.associateBy({ it.id }, { it.syncId })

        val grades = data.grades.map { item ->
            val syncId = item.syncId.ifBlank {
                deterministicSyncId("grade", item.courseSyncId.ifBlank { item.courseId.toString() }, item.title, item.weightingPercentage.toString())
            }
            val resolvedCourseSyncId = item.courseSyncId.ifBlank {
                courseSyncById[item.courseId].orEmpty()
            }
            val createdAt = item.createdAtEpochMillis.takeIf { it > 0L }
                ?: item.updatedAtEpochMillis.takeIf { it > 0L }
                ?: defaultTimestamp
            val updatedAt = item.updatedAtEpochMillis.takeIf { it > 0L } ?: createdAt
            item.copy(
                syncId = syncId,
                courseSyncId = resolvedCourseSyncId,
                createdAtEpochMillis = createdAt,
                updatedAtEpochMillis = updatedAt,
            )
        }
        val gradeSyncById = grades.associateBy({ it.id }, { it.syncId })

        val subGrades = data.subGrades.map { item ->
            val syncId = item.syncId.ifBlank {
                deterministicSyncId("sub_grade", item.gradeSyncId.ifBlank { item.gradeId.toString() }, item.title)
            }
            val resolvedGradeSyncId = item.gradeSyncId.ifBlank {
                gradeSyncById[item.gradeId].orEmpty()
            }
            item.copy(
                syncId = syncId,
                gradeSyncId = resolvedGradeSyncId,
            )
        }

        val tombstones = data.tombstones.filter { it.entitySyncId.isNotBlank() }

        val preferences = data.preferences.copy(
            selectedThemePaletteSyncId = data.preferences.selectedThemePaletteSyncId.ifBlank {
                themePaletteSyncById[data.preferences.selectedThemePaletteId]
                    ?: "system:theme_palette:${data.preferences.selectedThemePaletteId}"
            },
            defaultTypeGradeSyncId = data.preferences.defaultTypeGradeSyncId.ifBlank {
                typeGradeSyncById[data.preferences.defaultTypeGradeId]
                    ?: fallbackTypeGradeSyncId
            },
        )

        return data.copy(
            schemaVersion = AppBackupData.CURRENT_SCHEMA_VERSION,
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

    fun validate(data: AppBackupData): Result<Unit> {
        if (data.grades.any { it.weightingPercentage <= 0.0 }) {
            return Result.failure(
                IllegalArgumentException("Backup contains a grade with non-positive weighting percentage")
            )
        }
        if (data.typeGrades.any { it.max <= 0 }) {
            return Result.failure(
                IllegalArgumentException("Backup contains a grading scale with non-positive max value")
            )
        }

        val normalized = normalize(data)
        val semesterKeys = normalized.semesters.map { it.syncId }.toSet()
        if (normalized.courses.any { it.semesterSyncId != null && it.semesterSyncId !in semesterKeys }) {
            return Result.failure(
                IllegalArgumentException("Backup contains a course referencing a missing semester")
            )
        }
        val typeGradeKeys = normalized.typeGrades.map { it.syncId }.toSet()
        if (normalized.typeGrades.isNotEmpty() && normalized.courses.any { it.typeGradeSyncId !in typeGradeKeys }) {
            return Result.failure(
                IllegalArgumentException("Backup contains a course referencing a missing grading scale")
            )
        }
        val courseKeys = normalized.courses.map { it.syncId }.toSet()
        if (normalized.grades.any { it.courseSyncId !in courseKeys }) {
            return Result.failure(
                IllegalArgumentException("Backup contains a grade referencing a missing course")
            )
        }
        val gradeKeys = normalized.grades.map { it.syncId }.toSet()
        if (normalized.subGrades.any { it.gradeSyncId !in gradeKeys }) {
            return Result.failure(
                IllegalArgumentException("Backup contains a sub-grade referencing a missing grade")
            )
        }
        return Result.success(Unit)
    }

    private fun deterministicSyncId(vararg parts: String): String {
        val raw = parts.joinToString(separator = "|")
        return "ext:${UUID.nameUUIDFromBytes(raw.toByteArray(Charsets.UTF_8))}"
    }
}
