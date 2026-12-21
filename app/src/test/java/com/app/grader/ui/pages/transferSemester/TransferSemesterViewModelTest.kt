package com.app.grader.ui.pages.transferSemester

import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.usecase.course.GetCoursesFromSemesterUseCase
import com.app.grader.domain.usecase.semester.GetSemesterByIdUseCase
import com.app.grader.domain.usecase.semester.SaveSemesterUseCase
import com.app.grader.domain.usecase.semester.TransferSemesterToSemesterUseCase
import com.app.grader.domain.usecase.semester.UpdateSemesterUseCase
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

@OptIn(ExperimentalCoroutinesApi::class)
class TransferSemesterViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repo: FakeLocalStorageRepository
    private lateinit var viewModel: TransferSemesterViewModel

    @Before
    fun setup() {
        repo = FakeLocalStorageRepository()
        viewModel = TransferSemesterViewModel(
            getSemesterByIdUseCase = GetSemesterByIdUseCase(repo),
            saveSemesterUseCase = SaveSemesterUseCase(repo),
            updateSemesterUseCase = UpdateSemesterUseCase(repo),
            transferSemesterToSemesterUseCase = TransferSemesterToSemesterUseCase(repo),
            getCoursesFromSemesterUseCase = GetCoursesFromSemesterUseCase(repo),
            appConfigRepository = TestAppConfigRepository(),
        )
    }

    @Test
    fun transferCoursesToNewSemester_createsSemesterAndMovesActiveCourses() = runTest {
        repo.saveCourse(CourseModel(title = "Math", uc = 4, semesterId = null, typeGradeId = 3))
        viewModel.setTitle("2026-I")

        var completed = false
        viewModel.transferCoursesToNewSemester(onComplete = { completed = true })

        assertTrue(completed)
        assertTrue(viewModel.isTransferring.value) // sticky on success
        assertEquals(1, repo.semesters.size)
        val newSemesterId = repo.semesters.single().id
        assertEquals("2026-I", repo.semesters.single().title)
        assertEquals(0, repo.getCoursesFromSemester(null).size)
        assertEquals(1, repo.getCoursesFromSemester(newSemesterId).size)
    }

    @Test
    fun transferCoursesToNewSemester_releasesFlagOnError() = runTest {
        repo.saveCourse(CourseModel(title = "Math", uc = 4, semesterId = null, typeGradeId = 3))
        repo.failNextTransferSemesterMessage = "DB error"
        viewModel.setTitle("2026-I")

        var completed = false
        viewModel.transferCoursesToNewSemester(onComplete = { completed = true })

        assertFalse(completed)
        assertFalse(viewModel.isTransferring.value)
    }
}
