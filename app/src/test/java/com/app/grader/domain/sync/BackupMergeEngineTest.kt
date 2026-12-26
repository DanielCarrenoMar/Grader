package com.app.grader.domain.sync

import com.app.grader.domain.model.backup.AppBackupData
import com.app.grader.domain.model.backup.BackupCourse
import com.app.grader.domain.model.backup.BackupGrade
import com.app.grader.domain.model.backup.BackupPreferences
import com.app.grader.domain.model.backup.BackupSemester
import com.app.grader.domain.model.backup.BackupTombstone
import com.app.grader.domain.model.backup.SyncEntityType
import com.app.grader.domain.model.backup.SyncHistoryData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupMergeEngineTest {

    @Test
    fun merge_keepsMostRecentEntityAndPreferences() {
        val local = AppBackupData(
            exportedAtEpochMillis = 100L,
            preferences = BackupPreferences(languageTag = "es", updatedAtEpochMillis = 200L),
            semesters = listOf(BackupSemester(id = 1, syncId = "sem-1", title = "Old Title", updatedAtEpochMillis = 100L)),
        )
        val remote = AppBackupData(
            exportedAtEpochMillis = 300L,
            preferences = BackupPreferences(languageTag = "en", updatedAtEpochMillis = 300L),
            semesters = listOf(BackupSemester(id = 1, syncId = "sem-1", title = "New Title", updatedAtEpochMillis = 250L)),
        )

        val merged = BackupMergeEngine.merge(local, remote)

        assertEquals("en", merged.preferences.languageTag)
        assertEquals(1, merged.semesters.size)
        assertEquals("New Title", merged.semesters.first().title)
        assertEquals(250L, merged.semesters.first().updatedAtEpochMillis)
    }

    @Test
    fun merge_offlineCreatesWithSameLocalIdDoNotCollideWhenSyncIdsDiffer() {
        val deviceA = AppBackupData(
            exportedAtEpochMillis = 200L,
            semesters = listOf(BackupSemester(id = 1, syncId = "uuid-a", title = "Device A Sem", updatedAtEpochMillis = 200L)),
        )
        val deviceB = AppBackupData(
            exportedAtEpochMillis = 250L,
            semesters = listOf(BackupSemester(id = 1, syncId = "uuid-b", title = "Device B Sem", updatedAtEpochMillis = 250L)),
        )

        val merged = BackupMergeEngine.merge(deviceA, deviceB)

        assertEquals(2, merged.semesters.size)
        assertEquals(setOf("uuid-a", "uuid-b"), merged.semesters.map { it.syncId }.toSet())
    }

    @Test
    fun merge_respectsTombstoneSoDeletedRecordsDoNotResurrect() {
        val local = AppBackupData(
            exportedAtEpochMillis = 500L,
            tombstones = listOf(BackupTombstone(SyncEntityType.COURSE, entitySyncId = "course-10", deletedAtEpochMillis = 400L)),
        )
        val remote = AppBackupData(
            exportedAtEpochMillis = 300L,
            courses = listOf(BackupCourse(id = 10, syncId = "course-10", semesterId = null, typeGradeId = 3, title = "Ghost", uc = 3, updatedAtEpochMillis = 200L)),
            grades = listOf(BackupGrade(id = 1, syncId = "grade-1", courseId = 10, courseSyncId = "course-10", title = "Orphan", description = "", gradePercentage = 50.0, weightingPercentage = 100.0, createdAtEpochMillis = 200L, updatedAtEpochMillis = 200L)),
        )

        val merged = BackupMergeEngine.merge(local, remote)

        assertTrue(merged.courses.isEmpty())
        assertTrue(merged.grades.isEmpty())
    }

    @Test
    fun merge_allowsNewerUpdateToSupersedeOlderTombstone() {
        val local = AppBackupData(
            exportedAtEpochMillis = 500L,
            tombstones = listOf(BackupTombstone(SyncEntityType.SEMESTER, entitySyncId = "sem-5", deletedAtEpochMillis = 200L)),
        )
        val remote = AppBackupData(
            exportedAtEpochMillis = 600L,
            semesters = listOf(BackupSemester(id = 5, syncId = "sem-5", title = "Restored", updatedAtEpochMillis = 500L)),
        )

        val merged = BackupMergeEngine.merge(local, remote)

        assertEquals(1, merged.semesters.size)
        assertEquals("Restored", merged.semesters.first().title)
    }

    @Test
    fun merge_preservesExternalSourceEvenWhenNewerWinnerOmitsIt() {
        val local = AppBackupData(
            exportedAtEpochMillis = 100L,
            semesters = listOf(
                BackupSemester(
                    id = 1,
                    syncId = "sem-ext",
                    title = "2026-I",
                    updatedAtEpochMillis = 100L,
                    externalSource = "m75",
                )
            ),
            courses = listOf(
                BackupCourse(
                    id = 1,
                    syncId = "course-ext",
                    semesterSyncId = "sem-ext",
                    typeGradeId = 3,
                    typeGradeSyncId = "system:type_grade:3",
                    title = "Algo",
                    uc = 4,
                    updatedAtEpochMillis = 100L,
                    externalSource = "m75",
                )
            ),
        )
        val remote = AppBackupData(
            exportedAtEpochMillis = 300L,
            semesters = listOf(
                BackupSemester(
                    id = 1,
                    syncId = "sem-ext",
                    title = "2026-I Editado",
                    updatedAtEpochMillis = 300L,
                    externalSource = null,
                )
            ),
            courses = listOf(
                BackupCourse(
                    id = 1,
                    syncId = "course-ext",
                    semesterSyncId = "sem-ext",
                    typeGradeId = 3,
                    typeGradeSyncId = "system:type_grade:3",
                    title = "Algoritmos",
                    uc = 4,
                    updatedAtEpochMillis = 300L,
                    externalSource = null,
                )
            ),
        )

        val merged = BackupMergeEngine.merge(local, remote)

        assertEquals("2026-I Editado", merged.semesters.single().title)
        assertEquals("m75", merged.semesters.single().externalSource)
        assertEquals("Algoritmos", merged.courses.single().title)
        assertEquals("m75", merged.courses.single().externalSource)
    }

    @Test
    fun mergeWithHistory_resolvesWeightingOverflowPrioritizingNewerGrades() {
        val course = BackupCourse(id = 1, syncId = "c-1", title = "Calc", uc = 4, typeGradeId = 3, typeGradeSyncId = "system:type_grade:3", updatedAtEpochMillis = 100L)
        val local = AppBackupData(
            exportedAtEpochMillis = 500L,
            courses = listOf(course),
            grades = listOf(
                BackupGrade(id = 1, syncId = "g-old", courseId = 1, courseSyncId = "c-1", title = "Old Exam", weightingPercentage = 60.0, createdAtEpochMillis = 100L, updatedAtEpochMillis = 100L)
            ),
        )
        val remote = AppBackupData(
            exportedAtEpochMillis = 500L,
            courses = listOf(course),
            grades = listOf(
                BackupGrade(id = 2, syncId = "g-new", courseId = 1, courseSyncId = "c-1", title = "New Exam", weightingPercentage = 60.0, createdAtEpochMillis = 200L, updatedAtEpochMillis = 300L)
            ),
        )

        val result = BackupMergeEngine.mergeWithHistory(local, remote, SyncHistoryData(), SyncHistoryData(), nowMillis = 500L)

        val newExam = result.backup.grades.first { it.syncId == "g-new" }
        val oldExam = result.backup.grades.first { it.syncId == "g-old" }
        assertEquals(60.0, newExam.weightingPercentage, 0.001)
        assertEquals(40.0, oldExam.weightingPercentage, 0.001)
        assertEquals(100.0, result.backup.grades.sumOf { it.weightingPercentage }, 0.001)
        assertTrue(result.history.events.any { it.sourceId == "sync:weighting_conflict" })
    }

    @Test
    fun detectExternalDirectEdits_bumpsTimestampWhenContentChangedWithoutUpdatedAt() {
        val initial = AppBackupData(
            exportedAtEpochMillis = 100L,
            semesters = listOf(BackupSemester(id = 1, syncId = "sem-1", title = "Original", updatedAtEpochMillis = 100L)),
        )
        val baseline = BackupMergeEngine.computeBaselineHashes(initial)
        val externallyEdited = initial.copy(
            semesters = listOf(BackupSemester(id = 1, syncId = "sem-1", title = "Edited Externally", updatedAtEpochMillis = 100L)),
        )

        val check = BackupMergeEngine.detectExternalDirectEdits(
            remote = externallyEdited,
            baselineHashes = baseline,
            remoteModifiedTimeMillis = 500L,
            lastSyncEpochMillis = 200L,
        )

        assertTrue(check.backup.semesters.first().updatedAtEpochMillis > 200L)
        assertEquals(1, check.detectedEvents.size)
        assertEquals("external:direct_edit", check.detectedEvents.first().sourceId)
    }
}
