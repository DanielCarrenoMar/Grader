package com.app.grader.domain.sync

import com.app.grader.domain.model.backup.AppBackupData
import com.app.grader.domain.model.backup.BackupTypeGrade
import com.app.grader.domain.model.backup.ExternalChangeOperation
import com.app.grader.domain.model.backup.ExternalChangesFile
import com.app.grader.domain.model.backup.ExternalOperationAction
import com.app.grader.domain.model.backup.ExternalOperationStatus
import com.app.grader.domain.model.backup.SyncHistoryData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalChangesProcessorTest {

    private fun baseBackup(): AppBackupData = AppBackupData(
        exportedAtEpochMillis = 1000L,
        typeGrades = listOf(
            BackupTypeGrade(id = 3, syncId = "system:type_grade:3", title = "Base 20", max = 20, minToPass = 9.5, isFromSystem = true)
        ),
    )

    @Test
    fun process_appliesSemesterCourseGradeAndSubGradeOperations() {
        val externalFile = ExternalChangesFile(
            operations = listOf(
                ExternalChangeOperation(
                    opId = "op-1",
                    timestampEpochMillis = 100L,
                    sourceApp = "portal",
                    action = ExternalOperationAction.ADD_SEMESTER,
                    syncId = "sem-ext-1",
                    title = "2026-II",
                ),
                ExternalChangeOperation(
                    opId = "op-2",
                    timestampEpochMillis = 200L,
                    sourceApp = "portal",
                    action = ExternalOperationAction.ADD_COURSE,
                    syncId = "course-ext-1",
                    semesterTitle = "2026-II",
                    title = "Cálculo II",
                    uc = 4,
                ),
                ExternalChangeOperation(
                    opId = "op-3",
                    timestampEpochMillis = 300L,
                    sourceApp = "portal",
                    action = ExternalOperationAction.ADD_GRADE,
                    syncId = "grade-ext-1",
                    courseTitle = "Cálculo II",
                    title = "Parcial 1",
                    gradeValue = 16.0, // 16 / 20 = 80%
                    weightingPercentage = 30.0,
                ),
                ExternalChangeOperation(
                    opId = "op-4",
                    timestampEpochMillis = 400L,
                    sourceApp = "portal",
                    action = ExternalOperationAction.ADD_SUB_GRADE,
                    gradeSyncId = "grade-ext-1",
                    title = "Parte A",
                    gradeValue = 18.0, // 90%
                ),
            )
        )

        val result = ExternalChangesProcessor.process(
            currentBackup = baseBackup(),
            currentHistory = SyncHistoryData(),
            externalFile = externalFile,
            nowMillis = 500L,
        )

        assertTrue(result.hadPendingOperations)
        assertEquals(4, result.appliedCount)
        assertTrue(result.externalFile.operations.isEmpty())
        assertEquals(4, result.externalFile.processedOperations.size)
        assertTrue(result.externalFile.processedOperations.all { it.status == ExternalOperationStatus.APPLIED })

        assertEquals(1, result.backup.semesters.size)
        assertEquals(1, result.backup.courses.size)
        assertEquals("sem-ext-1", result.backup.courses.first().semesterSyncId)
        assertEquals(80.0, result.backup.grades.first().gradePercentage!!, 0.001)
        assertEquals(90.0, result.backup.subGrades.first().gradePercentage!!, 0.001)
        assertEquals("portal", result.backup.semesters.first().externalSource)
        assertEquals("portal", result.backup.courses.first().externalSource)
        assertEquals("portal", result.backup.grades.first().externalSource)
        assertEquals("portal", result.backup.subGrades.first().externalSource)
        assertEquals(4, result.history.events.size)
        assertTrue(result.history.events.all { it.sourceId == "external:portal" })
    }

    @Test
    fun process_updatePreservesExternalSourceAndEmptySourceFallsBackToExternal() {
        val addFile = ExternalChangesFile(
            operations = listOf(
                ExternalChangeOperation(
                    opId = "op-add",
                    timestampEpochMillis = 100L,
                    sourceApp = "",
                    action = ExternalOperationAction.ADD_COURSE,
                    syncId = "c-ext",
                    title = "Física",
                    uc = 3,
                ),
            )
        )
        val afterAdd = ExternalChangesProcessor.process(
            currentBackup = baseBackup(),
            currentHistory = SyncHistoryData(),
            externalFile = addFile,
            nowMillis = 200L,
        )
        assertEquals("external", afterAdd.backup.courses.single().externalSource)

        val updateFile = ExternalChangesFile(
            operations = listOf(
                ExternalChangeOperation(
                    opId = "op-upd",
                    timestampEpochMillis = 300L,
                    sourceApp = "m75",
                    action = ExternalOperationAction.UPDATE_COURSE,
                    syncId = "c-ext",
                    title = "Física I",
                ),
            )
        )
        val afterUpdate = ExternalChangesProcessor.process(
            currentBackup = afterAdd.backup,
            currentHistory = afterAdd.history,
            externalFile = updateFile,
            nowMillis = 400L,
        )
        assertEquals("Física I", afterUpdate.backup.courses.single().title)
        assertEquals("external", afterUpdate.backup.courses.single().externalSource)
    }

    @Test
    fun process_rejectsInvalidOperationWithoutBlockingValidOnes() {
        val externalFile = ExternalChangesFile(
            operations = listOf(
                ExternalChangeOperation(
                    opId = "op-ok",
                    timestampEpochMillis = 100L,
                    action = ExternalOperationAction.ADD_COURSE,
                    syncId = "c-1",
                    title = "Historia",
                    uc = 3,
                ),
                ExternalChangeOperation(
                    opId = "op-bad-weight",
                    timestampEpochMillis = 200L,
                    action = ExternalOperationAction.ADD_GRADE,
                    courseSyncId = "c-1",
                    title = "Exceso",
                    weightingPercentage = 150.0,
                ),
            )
        )

        val result = ExternalChangesProcessor.process(
            currentBackup = baseBackup(),
            currentHistory = SyncHistoryData(),
            externalFile = externalFile,
            nowMillis = 300L,
        )

        assertEquals(1, result.appliedCount)
        assertEquals(1, result.backup.courses.size)
        assertTrue(result.backup.grades.isEmpty())
        assertEquals(ExternalOperationStatus.APPLIED, result.externalFile.processedOperations[0].status)
        assertEquals(ExternalOperationStatus.REJECTED, result.externalFile.processedOperations[1].status)
    }
}
