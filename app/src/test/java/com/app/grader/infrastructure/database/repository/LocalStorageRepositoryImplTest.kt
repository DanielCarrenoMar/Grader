package com.app.grader.infrastructure.database.repository

import com.app.grader.infrastructure.database.dao.CalculatedCourse
import com.app.grader.infrastructure.database.dao.CalculatedGrade
import com.app.grader.infrastructure.database.entitites.TypeGradeEntity
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.model.TypeGradeModel
import com.app.grader.domain.types.Percentage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for percentage-sum validation in [LocalStorageRepositoryImpl].
 *
 * Contract: `saveGrade` and `updateGrade` MUST refuse to persist a grade when
 * the resulting per-course weighting sum would exceed 100%. The error surface
 * is `IllegalArgumentException` with the exact (Spanish) message
 * "La suma de las notas excede el 100%".
 */
class LocalStorageRepositoryImplTest {

    private val semesterDao = FakeSemesterDao()
    private val courseDao = FakeCourseDao()
    private val gradeDao = FakeGradeDao()
    private val subGradeDao = FakeSubGradeDao()
    private val typeGradeDao = FakeTypeGradeDao()
    private val themePaletteDao = FakeThemePaletteDao()
    private val appConfigRepository = FakeAppConfigRepository()

    private val repo = LocalStorageRepositoryImpl(
        semesterDao = semesterDao,
        courseDao = courseDao,
        gradeDao = gradeDao,
        subGradeDao = subGradeDao,
        typeGradeDao = typeGradeDao,
        themePaletteDao = themePaletteDao,
        appConfigRepository = appConfigRepository,
    )

    private fun gradeModel(percentage: Double, id: Int = -1, courseId: Int = 1): GradeModel =
        GradeModel(
            courseId = courseId,
            title = "Quiz",
            description = "",
            gradeValueRaw = 15.0,
            typeGradeModel = TypeGradeModel(id = 0, title = "", max = 20, minToPass = 9.5, isFromSystem = false, isDirectPercentage = false),
            weight = Percentage(percentage),
            id = id,
        )

    private fun currentGradeEntity(weightingPercentage: Double): CalculatedGrade =
        CalculatedGrade(
            id = 7,
            courseId = 1,
            title = "Midterm",
            description = "",
            gradePercentage = 75.0,
            weightingPercentage = weightingPercentage
        )

    private fun typeGradeEntity(max: Int, isDirectPercentage: Boolean): TypeGradeEntity =
        TypeGradeEntity(
            id = 1,
            title = "Test",
            max = max,
            minToPass = null,
            isFromSystem = false,
            isDirectPercentage = isDirectPercentage,
            active = true,
        )

    @Test
    fun getCourseById_resolvesAndStoresCourseTypeGradeModel() {
        runBlocking {
            courseDao.coursesById[1] = CalculatedCourse(
                id = 1,
                semesterId = null,
                typeGradeId = 1,
                title = "Course",
                uc = 4,
                average = 75.0,
                totalWeightingPercentage = 50.0,
            )
            typeGradeDao.typeGradesById[1] = typeGradeEntity(max = 20, isDirectPercentage = false)

            val result = repo.getCourseById(1)

            assertEquals(TypeGradeModel(id = 1, title = "Test", max = 20, minToPass = null, isFromSystem = false, isDirectPercentage = false), result?.typeGradeModel)
        }
    }

    @Test
    fun saveGrade_succeedsWhenSumPlusNewAtMost100() {
        runBlocking {
            gradeDao.sumPercentageByCourseId[1] = 60.0
            gradeDao.nextInsertId = 42L

            val model = gradeModel(percentage = 40.0) // 60 + 40 = 100 OK
            val result = repo.saveGrade(model)

            assertEquals(42L, result)
            assertEquals(1, gradeDao.insertedGrades.size)
        }
    }

    @Test
    fun updateGrade_excludesCurrentGradeFromSum() {
        runBlocking {
            // Existing grades on the course: 60 + 60 = 120 (overweighted).
            // The current grade being updated has percentage 60.
            // Excluding it: 120 - 60 = 60. New percentage 40 → 60 + 40 = 100 OK.
            gradeDao.sumPercentageByCourseId[1] = 120.0
            gradeDao.gradesById[7] = currentGradeEntity(weightingPercentage = 60.0)
            gradeDao.updateResult = 1

            val model = gradeModel(percentage = 40.0, id = 7, courseId = 1)
            val result = repo.updateGrade(model)

            assertEquals(true, result)
            assertEquals(1, gradeDao.updatedGrades.size)
            assertEquals(7, gradeDao.updatedGrades.single().gradeId)
            assertEquals(40.0, gradeDao.updatedGrades.single().weightingPercentage, 0.0)
        }
    }

    @Test
    fun transferSemesterToSemester_passesTimestampAndNotifiesSyncRecorder() {
        runBlocking {
            val events = mutableListOf<String>()
            var notifyCalls = 0
            val recordingRepo = LocalStorageRepositoryImpl(
                semesterDao = object : com.app.grader.infrastructure.database.dao.SemesterDao by semesterDao {
                    override suspend fun transferSemesterToSemester(
                        semesterIdSender: Int?,
                        semesterIdReceiver: Int?,
                        updatedAt: Long,
                    ): Int {
                        assertTrue(updatedAt > 0L)
                        return 2
                    }
                },
                courseDao = object : com.app.grader.infrastructure.database.dao.CourseDao by courseDao {
                    override suspend fun getSyncIdsFromSemesterId(semesterId: Int?): List<String> =
                        listOf("c-1", "c-2")
                },
                gradeDao = gradeDao,
                subGradeDao = subGradeDao,
                typeGradeDao = typeGradeDao,
                themePaletteDao = themePaletteDao,
                appConfigRepository = appConfigRepository,
                syncChangeRecorder = object : com.app.grader.infrastructure.sync.SyncChangeRecorder {
                    override suspend fun record(
                        entityType: com.app.grader.domain.model.backup.SyncEntityType,
                        entitySyncId: String,
                        operation: com.app.grader.domain.model.backup.SyncOperation,
                        timestampEpochMillis: Long,
                        summary: String?,
                    ) {
                        events.add(entitySyncId)
                    }

                    override fun notifyLocalDataChanged() {
                        notifyCalls++
                    }
                },
            )

            val moved = recordingRepo.transferSemesterToSemester(null, 5)
            assertEquals(2, moved)
            assertEquals(listOf("c-1", "c-2"), events)
            assertEquals(1, notifyCalls)
        }
    }
}
