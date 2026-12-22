package com.app.grader.domain.sync

import com.app.grader.domain.model.backup.AppBackupData
import com.app.grader.domain.model.backup.BackupCourse
import com.app.grader.domain.model.backup.BackupGrade
import com.app.grader.domain.model.backup.BackupPreferences
import com.app.grader.domain.model.backup.BackupSemester
import com.app.grader.domain.model.backup.BackupTombstone
import com.app.grader.domain.model.backup.SyncEntityType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupMergeEngineTest {

    @Test
    fun merge_keepsMostRecentEntityAndPreferences() {
        val local = AppBackupData(
            exportedAtEpochMillis = 100L,
            preferences = BackupPreferences(languageTag = "es", updatedAtEpochMillis = 200L),
            semesters = listOf(BackupSemester(id = 1, title = "Old Title", updatedAtEpochMillis = 100L)),
        )
        val remote = AppBackupData(
            exportedAtEpochMillis = 300L,
            preferences = BackupPreferences(languageTag = "en", updatedAtEpochMillis = 300L),
            semesters = listOf(BackupSemester(id = 1, title = "New Title", updatedAtEpochMillis = 250L)),
        )

        val merged = BackupMergeEngine.merge(local, remote)

        assertEquals("en", merged.preferences.languageTag)
        assertEquals(listOf(BackupSemester(id = 1, title = "New Title", updatedAtEpochMillis = 250L)), merged.semesters)
    }

    @Test
    fun merge_respectsTombstoneSoDeletedRecordsDoNotResurrect() {
        val local = AppBackupData(
            exportedAtEpochMillis = 500L,
            semesters = emptyList(),
            courses = emptyList(),
            tombstones = listOf(BackupTombstone(SyncEntityType.COURSE, 10, deletedAtEpochMillis = 400L)),
        )
        val remote = AppBackupData(
            exportedAtEpochMillis = 300L,
            courses = listOf(BackupCourse(id = 10, semesterId = null, typeGradeId = 3, title = "Ghost", uc = 3, updatedAtEpochMillis = 200L)),
            grades = listOf(BackupGrade(id = 1, courseId = 10, title = "Orphan", description = "", gradePercentage = 50.0, weightingPercentage = 100.0, createdAtEpochMillis = 200L, updatedAtEpochMillis = 200L)),
        )

        val merged = BackupMergeEngine.merge(local, remote)

        assertTrue(merged.courses.isEmpty())
        assertTrue(merged.grades.isEmpty())
    }

    @Test
    fun merge_allowsNewerUpdateToSupersedeOlderTombstone() {
        val local = AppBackupData(
            exportedAtEpochMillis = 500L,
            tombstones = listOf(BackupTombstone(SyncEntityType.SEMESTER, 5, deletedAtEpochMillis = 200L)),
        )
        val remote = AppBackupData(
            exportedAtEpochMillis = 600L,
            semesters = listOf(BackupSemester(id = 5, title = "Restored", updatedAtEpochMillis = 500L)),
        )

        val merged = BackupMergeEngine.merge(local, remote)

        assertEquals(1, merged.semesters.size)
        assertEquals("Restored", merged.semesters.first().title)
    }
}
