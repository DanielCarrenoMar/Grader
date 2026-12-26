package com.app.grader.ui.pages.course

import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.policy.GradeRules
import com.app.grader.domain.types.Percentage
import com.app.grader.domain.usecase.course.CalculateNeededGradesUseCase
import com.app.grader.domain.usecase.course.DeleteCourseByIdUseCase
import com.app.grader.domain.usecase.course.GetAverageFromCourseUseCase
import com.app.grader.domain.usecase.course.GetCourseByIdUseCase
import com.app.grader.domain.usecase.course.GetCourseStatisticsUseCase
import com.app.grader.domain.usecase.grade.DeleteGradeByIdUseCase
import com.app.grader.domain.usecase.grade.GetGradeByIdUseCase
import com.app.grader.domain.usecase.grade.GetGradesFromCourseUseCase
import com.app.grader.domain.usecase.grade.UpdateGradeUseCase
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
class CourseViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repo: FakeLocalStorageRepository
    private lateinit var viewModel: CourseViewModel

    @Before
    fun setup() {
        repo = FakeLocalStorageRepository()
        viewModel = CourseViewModel(
            getGradesFromCourseUseCase = GetGradesFromCourseUseCase(repo),
            getCourseByIdUseCase = GetCourseByIdUseCase(repo),
            getGradeByIdUseCase = GetGradeByIdUseCase(repo),
            deleteGradeByIdUseCase = DeleteGradeByIdUseCase(repo),
            getAverageFromCourseUseCase = GetAverageFromCourseUseCase(repo),
            getCourseStatisticsUseCase = GetCourseStatisticsUseCase(repo),
            updateGradeUseCase = UpdateGradeUseCase(repo, GradeRules()),
            deleteCourseByIdUseCase = DeleteCourseByIdUseCase(repo),
            calculateNeededGradesUseCase = CalculateNeededGradesUseCase(),
        )
    }

    @Test
    fun quickEdit_cancelRevertsDraftChanges() = runTest {
        val typeGrade = repo.getTypeGradeById(3)!!
        val courseId = repo.saveCourse(CourseModel(title = "Calc", uc = 4, semesterId = null, typeGradeId = 3)).toInt()
        val g1Id = repo.saveGrade(GradeModel(courseId, "P1", "", 12.0, typeGrade, Percentage(50.0))).toInt()
        repo.saveGrade(GradeModel(courseId, "P2", "", null, typeGrade, Percentage(50.0)))

        viewModel.getCourseFromId(courseId)
        viewModel.getGradesFromCourse(courseId)
        viewModel.calPoints(courseId)

        val originalAccumulated = viewModel.accumulatePoints.doubleValue

        viewModel.enterQuickEdit(g1Id)
        viewModel.updateDraftGrade(g1Id, "20")
        assertTrue(viewModel.accumulatePoints.doubleValue > originalAccumulated)

        viewModel.cancelQuickEdit()

        assertFalse(viewModel.isEditingGrade.value)
        assertEquals(originalAccumulated, viewModel.accumulatePoints.doubleValue, 1e-6)
        assertEquals(12.0, viewModel.grades.value.first { it.id == g1Id }.gradeValue.getValue()!!, 1e-6)
        assertEquals(0, repo.updateGradeCalls.size)
    }

    @Test
    fun quickEdit_acceptPersistsOnlyModifiedGrades() = runTest {
        val typeGrade = repo.getTypeGradeById(3)!!
        val courseId = repo.saveCourse(CourseModel(title = "Calc", uc = 4, semesterId = null, typeGradeId = 3)).toInt()
        val g1Id = repo.saveGrade(GradeModel(courseId, "P1", "", 12.0, typeGrade, Percentage(50.0))).toInt()
        val g2Id = repo.saveGrade(GradeModel(courseId, "P2", "", null, typeGrade, Percentage(50.0))).toInt()

        viewModel.getCourseFromId(courseId)
        viewModel.getGradesFromCourse(courseId)
        viewModel.calPoints(courseId)

        viewModel.enterQuickEdit(g2Id)
        viewModel.updateDraftGrade(g2Id, "16")
        viewModel.acceptQuickEdit()

        assertFalse(viewModel.isEditingGrade.value)
        assertEquals(1, repo.updateGradeCalls.size)
        assertEquals(g2Id, repo.updateGradeCalls.single().id)
        assertEquals(16.0, repo.getGradeById(g2Id)!!.gradeValue.getValue()!!, 1e-6)
        assertEquals(12.0, repo.getGradeById(g1Id)!!.gradeValue.getValue()!!, 1e-6)
    }

    @Test
    fun toggleCalculationMode_switchesActiveAndTooltip() = runTest {
        val typeGrade = repo.getTypeGradeById(3)!!
        val courseId = repo.saveCourse(CourseModel(title = "Calc", uc = 4, semesterId = null, typeGradeId = 3)).toInt()
        repo.saveGrade(GradeModel(courseId, "P1", "", 10.0, typeGrade, Percentage(50.0)))
        repo.saveGrade(GradeModel(courseId, "P2", "", null, typeGrade, Percentage(50.0)))

        viewModel.getCourseFromId(courseId)
        viewModel.getGradesFromCourse(courseId)

        viewModel.toggleCalculationMode()
        assertTrue(viewModel.isCalculationModeActive.value)
        assertTrue(viewModel.showCalculationTooltip.value)

        viewModel.dismissCalculationTooltip()
        assertTrue(viewModel.isCalculationModeActive.value)
        assertFalse(viewModel.showCalculationTooltip.value)

        viewModel.deactivateCalculationMode()
        assertFalse(viewModel.isCalculationModeActive.value)
    }

    @Test
    fun reloadCourse_updatesDataAndInvokesOnCourseNotFoundWhenDeleted() = runTest {
        val typeGrade = repo.getTypeGradeById(3)!!
        val courseId = repo.saveCourse(CourseModel(title = "Calc", uc = 4, semesterId = null, typeGradeId = 3)).toInt()
        repo.saveGrade(GradeModel(courseId, "P1", "", 14.0, typeGrade, Percentage(50.0)))

        viewModel.reloadCourse(courseId)
        assertEquals("Calc", viewModel.course.value.title)
        assertEquals(1, viewModel.grades.value.size)
        assertEquals(7.0, viewModel.accumulatePoints.doubleValue, 1e-6)

        repo.deleteCourseById(courseId)
        var notFoundCalled = false
        viewModel.reloadCourse(courseId, onCourseNotFound = { notFoundCalled = true })
        assertTrue(notFoundCalled)
    }
}
