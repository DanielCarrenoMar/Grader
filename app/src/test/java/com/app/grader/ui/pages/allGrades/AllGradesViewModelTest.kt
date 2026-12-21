package com.app.grader.ui.pages.allGrades

import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.types.Percentage
import com.app.grader.domain.usecase.course.GetCoursesFromSemesterUseCase
import com.app.grader.domain.usecase.grade.DeleteGradeByIdUseCase
import com.app.grader.domain.usecase.grade.GetGradeByIdUseCase
import com.app.grader.domain.usecase.grade.GetGradesFromSemesterUseCase
import com.app.grader.testing.FakeLocalStorageRepository
import com.app.grader.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AllGradesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repo: FakeLocalStorageRepository
    private lateinit var viewModel: AllGradesViewModel

    @Before
    fun setup() {
        repo = FakeLocalStorageRepository()
        viewModel = AllGradesViewModel(
            getCoursesFromSemesterUseCase = GetCoursesFromSemesterUseCase(repo),
            getGradesFromSemesterUseCase = GetGradesFromSemesterUseCase(repo),
            deleteGradeByIdUseCase = DeleteGradeByIdUseCase(repo),
            getGradeByIdUseCase = GetGradeByIdUseCase(repo),
        )
    }

    @Test
    fun getAllGradesWithCourses_groupsGradesByActiveCourse() = runTest {
        val typeGrade = repo.getTypeGradeById(3)!!
        val c1 = repo.saveCourse(CourseModel(title = "Math", uc = 4, semesterId = null, typeGradeId = 3)).toInt()
        val c2 = repo.saveCourse(CourseModel(title = "Physics", uc = 3, semesterId = null, typeGradeId = 3)).toInt()
        repo.saveGrade(GradeModel(c1, "G1", "", 15.0, typeGrade, Percentage(50.0)))
        repo.saveGrade(GradeModel(c1, "G2", "", 18.0, typeGrade, Percentage(50.0)))
        repo.saveGrade(GradeModel(c2, "G3", "", 14.0, typeGrade, Percentage(100.0)))

        viewModel.getAllGradesWithCourses()

        assertFalse(viewModel.isLoading.value)
        assertEquals(2, viewModel.courses.value.size)
        assertEquals(2, viewModel.grades.value[0].size)
        assertEquals(1, viewModel.grades.value[1].size)
    }

    @Test
    fun deleteGradeFromId_removesGradeAndRefreshes() = runTest {
        val typeGrade = repo.getTypeGradeById(3)!!
        val c1 = repo.saveCourse(CourseModel(title = "Math", uc = 4, semesterId = null, typeGradeId = 3)).toInt()
        val g1 = repo.saveGrade(GradeModel(c1, "G1", "", 15.0, typeGrade, Percentage(50.0))).toInt()

        var completed = false
        viewModel.deleteGradeFromId(g1, onComplete = { completed = true })

        assertTrue(completed)
        assertFalse(viewModel.isDeleting.value)
        assertTrue(repo.grades.isEmpty())
    }
}
