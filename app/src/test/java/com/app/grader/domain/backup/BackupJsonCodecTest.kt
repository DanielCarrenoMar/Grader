package com.app.grader.domain.backup

import com.app.grader.domain.model.backup.AppBackupData
import com.app.grader.domain.model.backup.BackupCourse
import com.app.grader.domain.model.backup.BackupGrade
import com.app.grader.domain.model.backup.BackupPreferences
import com.app.grader.domain.model.backup.BackupSemester
import com.app.grader.domain.model.backup.BackupSubGrade
import com.app.grader.domain.model.backup.BackupThemePalette
import com.app.grader.domain.model.backup.BackupTypeGrade
import com.app.grader.domain.model.backup.CoursesShardData
import com.app.grader.domain.model.backup.GradesShardData
import com.app.grader.domain.model.backup.PreferencesShardData
import com.app.grader.domain.model.backup.SemestersShardData
import com.app.grader.domain.model.backup.SubGradesShardData
import com.app.grader.domain.model.backup.SyncManifestData
import com.app.grader.domain.model.backup.ThemePalettesShardData
import com.app.grader.domain.model.backup.TypeGradesShardData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupJsonCodecTest {

    private fun sampleBackup(): AppBackupData = BackupJsonCodec.normalize(
        AppBackupData(
            schemaVersion = AppBackupData.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMillis = 1_760_000_000_000L,
            appVersion = "2.2.0",
            preferences = BackupPreferences(
                selectedThemePaletteId = 2,
                languageTag = "es",
                roundFinalCourseAverage = true,
                soundEffectsEnabled = false,
                defaultTypeGradeId = 3,
                updatedAtEpochMillis = 1_760_000_000_000L,
            ),
            typeGrades = listOf(
                BackupTypeGrade(id = 3, syncId = "system:type_grade:3", title = "0-20", max = 20, minToPass = 10.0, isFromSystem = true)
            ),
            themePalettes = listOf(
                BackupThemePalette(
                    id = 2,
                    syncId = "system:theme_palette:2",
                    title = "Dark",
                    isDark = true,
                    isFromSystem = true,
                    primaryColor = 0xFF112233,
                    secondaryColor = 0xFF223344,
                    successColor = 0xFF00AA00,
                    warningColor = 0xFFFFAA00,
                    errorColor = 0xFFCC0000,
                    backgroundColor = 0xFF000000,
                    surfaceColor = 0xFF111111,
                    surfaceVariantColor = 0xFF222222,
                    inverseSurfaceColor = 0xFFEEEEEE,
                    onBackgroundColor = 0xFFFFFFFF,
                    onSurfaceColor = 0xFFFFFFFF,
                )
            ),
            semesters = listOf(BackupSemester(id = 1, syncId = "sem-1", title = "2026-I", externalSource = "m75")),
            courses = listOf(
                BackupCourse(
                    id = 10,
                    syncId = "course-10",
                    semesterId = 1,
                    semesterSyncId = "sem-1",
                    typeGradeId = 3,
                    typeGradeSyncId = "system:type_grade:3",
                    title = "Cálculo",
                    uc = 4,
                    externalSource = "m75",
                )
            ),
            grades = listOf(
                BackupGrade(
                    id = 100,
                    syncId = "grade-100",
                    courseId = 10,
                    courseSyncId = "course-10",
                    title = "Parcial 1",
                    description = "",
                    gradePercentage = 85.0,
                    weightingPercentage = 30.0,
                    createdAtEpochMillis = 1_759_000_000_000L,
                    updatedAtEpochMillis = 1_759_000_000_000L,
                )
            ),
            subGrades = listOf(
                BackupSubGrade(
                    id = 1000,
                    syncId = "sub-1000",
                    gradeId = 100,
                    gradeSyncId = "grade-100",
                    title = "Parte A",
                    gradePercentage = 90.0,
                )
            ),
        )
    )

    @Test
    fun encodeAndDecode_roundTripPreservesAllFields() {
        val original = sampleBackup()
        val encoded = BackupJsonCodec.encode(original)
        val decoded = BackupJsonCodec.decode(encoded)

        assertTrue(decoded.isSuccess)
        assertEquals(original, decoded.getOrThrow())
    }

    @Test
    fun decode_failsOnEmptyOrMalformedJson() {
        assertTrue(BackupJsonCodec.decode("").isFailure)
        assertTrue(BackupJsonCodec.decode("{invalid").isFailure)
    }

    @Test
    fun validate_failsOnMissingCourseForGrade() {
        val broken = sampleBackup().copy(
            grades = sampleBackup().grades.map { it.copy(courseId = 999, courseSyncId = "missing") }
        )
        assertTrue(BackupJsonCodec.validate(broken).isFailure)
    }

    @Test
    fun validate_failsOnNonPositiveWeighting() {
        val broken = sampleBackup().copy(
            grades = sampleBackup().grades.map { it.copy(weightingPercentage = 0.0) }
        )
        assertTrue(BackupJsonCodec.validate(broken).isFailure)
    }

    @Test
    fun shards_encodeAndDecodeRoundTripPreservesAllData() {
        val sample = sampleBackup()
        val manifest = SyncManifestData(
            exportedAtEpochMillis = sample.exportedAtEpochMillis,
            appVersion = sample.appVersion,
            shardHashes = mapOf("grades.json" to "abc123"),
        )
        assertEquals(manifest, BackupJsonCodec.decodeManifest(BackupJsonCodec.encodeManifest(manifest)).getOrThrow())
        assertEquals(sample.preferences, BackupJsonCodec.decodePreferencesShard(BackupJsonCodec.encodePreferencesShard(PreferencesShardData(preferences = sample.preferences))).getOrThrow().preferences)
        assertEquals(sample.typeGrades, BackupJsonCodec.decodeTypeGradesShard(BackupJsonCodec.encodeTypeGradesShard(TypeGradesShardData(items = sample.typeGrades))).getOrThrow().items)
        assertEquals(sample.themePalettes, BackupJsonCodec.decodeThemePalettesShard(BackupJsonCodec.encodeThemePalettesShard(ThemePalettesShardData(items = sample.themePalettes))).getOrThrow().items)
        assertEquals(sample.semesters, BackupJsonCodec.decodeSemestersShard(BackupJsonCodec.encodeSemestersShard(SemestersShardData(items = sample.semesters))).getOrThrow().items)
        assertEquals(sample.courses, BackupJsonCodec.decodeCoursesShard(BackupJsonCodec.encodeCoursesShard(CoursesShardData(items = sample.courses))).getOrThrow().items)
        assertEquals(sample.grades, BackupJsonCodec.decodeGradesShard(BackupJsonCodec.encodeGradesShard(GradesShardData(items = sample.grades))).getOrThrow().items)
        assertEquals(sample.subGrades, BackupJsonCodec.decodeSubGradesShard(BackupJsonCodec.encodeSubGradesShard(SubGradesShardData(items = sample.subGrades))).getOrThrow().items)
    }
}
