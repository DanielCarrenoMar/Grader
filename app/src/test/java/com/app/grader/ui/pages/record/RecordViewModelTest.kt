package com.app.grader.ui.pages.record

import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.SemesterModel
import com.app.grader.domain.usecase.course.GetAllCoursesUseCase
import com.app.grader.domain.usecase.grade.GetGradesFromSemesterLessThanUseCase
import com.app.grader.domain.usecase.semester.DeleteSemesterByIdUseCase
import com.app.grader.domain.usecase.semester.GetAllSemestersUseCase
import com.app.grader.domain.usecase.semester.GetAverageFromSemesterUseCase
import com.app.grader.domain.usecase.semester.GetSizeFromSemesterUseCase
import com.app.grader.domain.usecase.semester.GetTotalSemesterStatisticsUseCase
import com.app.grader.domain.usecase.semester.GetWeightFromSemesterUseCase
import com.app.grader.domain.usecase.semester.TransferSemesterToSemesterUseCase
import com.app.grader.testing.FakeLocalStorageRepository
import com.app.grader.testing.MainDispatcherRule
import com.app.grader.testing.TestAppConfigRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.security.InvalidParameterException

@OptIn(ExperimentalCoroutinesApi::class)
class RecordViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repo: FakeLocalStorageRepository
    private lateinit var appConfig: TestAppConfigRepository
    private lateinit var viewModel: RecordViewModel

    @Before
    fun setup() {
        repo = FakeLocalStorageRepository()
        appConfig = TestAppConfigRepository()
        viewModel = RecordViewModel(
            getAllSemestersUseCase = GetAllSemestersUseCase(repo),
            deleteSemesterByIdUseCase = DeleteSemesterByIdUseCase(repo),
            getGradesFromSemesterLessThanUseCase = GetGradesFromSemesterLessThanUseCase(repo),
            getAverageFromSemesterUseCase = GetAverageFromSemesterUseCase(repo),
            getSizeFromSemesterUseCase = GetSizeFromSemesterUseCase(repo),
            getWeightFromSemesterUSeCase = GetWeightFromSemesterUseCase(repo),
            getTotalSemesterStatisticsUseCase = GetTotalSemesterStatisticsUseCase(repo, appConfig),
            transferSemesterToSemesterUseCase = TransferSemesterToSemesterUseCase(repo),
            getAllCoursesUseCase = GetAllCoursesUseCase(repo),
        )
    }

    @Test(expected = InvalidParameterException::class)
    fun validActualSemesterToTransfer_throwsWhenEmpty() = runTest {
        viewModel.getCurrentSemester()
        viewModel.validActualSemesterToTransfer()
    }

    @Test
    fun getCurrentSemester_loadsActiveCoursesCountAndWeight() = runTest {
        repo.saveCourse(CourseModel(title = "Math", uc = 4, semesterId = null, typeGradeId = 3))
        repo.saveCourse(CourseModel(title = "Physics", uc = 3, semesterId = null, typeGradeId = 3))

        viewModel.getCurrentSemester()

        assertEquals(2, viewModel.currentSemester.value.size)
        assertEquals(7, viewModel.currentSemester.value.weight)
        assertFalse(viewModel.isLoading.value)
    }

    @Test
    fun transferSelfToActualSemester_movesCoursesToNullAndDeletesSourceSemester() = runTest {
        val semesterId = repo.saveSemester(SemesterModel(title = "2025-II")).toInt()
        repo.saveCourse(CourseModel(title = "History", uc = 2, semesterId = semesterId, typeGradeId = 3))

        viewModel.transferSelfToActualSemester(semesterId)

        assertFalse(viewModel.isTransferring.value)
        assertTrue(repo.semesters.none { it.id == semesterId })
        assertEquals(1, repo.getCoursesFromSemester(null).size)
        assertEquals("History", repo.getCoursesFromSemester(null).single().title)
    }
}
