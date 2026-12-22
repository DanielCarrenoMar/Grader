package com.app.grader.domain.backup

import com.app.grader.domain.model.backup.AppBackupData
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

object BackupJsonCodec {
    val json: Json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = true
    }

    fun encode(data: AppBackupData): String {
        return json.encodeToString(AppBackupData.serializer(), data)
    }

    fun decode(rawJson: String): Result<AppBackupData> {
        if (rawJson.isBlank()) {
            return Result.failure(IllegalArgumentException("Backup file is empty"))
        }
        return try {
            val parsed = json.decodeFromString(AppBackupData.serializer(), rawJson)
            validate(parsed).map { parsed }
        } catch (e: SerializationException) {
            Result.failure(IllegalArgumentException("Invalid backup JSON format: ${e.message}", e))
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        }
    }

    fun validate(data: AppBackupData): Result<Unit> {
        if (data.schemaVersion < 1) {
            return Result.failure(
                IllegalArgumentException("Unsupported backup schema version: ${data.schemaVersion}")
            )
        }
        if (data.schemaVersion > AppBackupData.CURRENT_SCHEMA_VERSION) {
            return Result.failure(
                IllegalArgumentException(
                    "Backup schema version ${data.schemaVersion} is newer than supported version ${AppBackupData.CURRENT_SCHEMA_VERSION}"
                )
            )
        }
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
        val semesterIds = data.semesters.map { it.id }.toSet()
        if (data.courses.any { it.semesterId != null && it.semesterId !in semesterIds }) {
            return Result.failure(
                IllegalArgumentException("Backup contains a course referencing a missing semester")
            )
        }
        val typeGradeIds = data.typeGrades.map { it.id }.toSet()
        if (data.typeGrades.isNotEmpty() && data.courses.any { it.typeGradeId !in typeGradeIds }) {
            return Result.failure(
                IllegalArgumentException("Backup contains a course referencing a missing grading scale")
            )
        }
        val courseIds = data.courses.map { it.id }.toSet()
        if (data.grades.any { it.courseId !in courseIds }) {
            return Result.failure(
                IllegalArgumentException("Backup contains a grade referencing a missing course")
            )
        }
        val gradeIds = data.grades.map { it.id }.toSet()
        if (data.subGrades.any { it.gradeId !in gradeIds }) {
            return Result.failure(
                IllegalArgumentException("Backup contains a sub-grade referencing a missing grade")
            )
        }
        return Result.success(Unit)
    }
}
