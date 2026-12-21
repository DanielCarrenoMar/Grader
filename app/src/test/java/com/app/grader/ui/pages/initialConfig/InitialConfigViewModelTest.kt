package com.app.grader.ui.pages.initialConfig

import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.usecase.course.UpdateTypeGradeForAllCoursesUseCase
import com.app.grader.domain.usecase.typeGrade.ChangeAllTypeGradeUseCase
import com.app.grader.domain.usecase.typeGrade.ChangeTypeGradeUseCase
import com.app.grader.domain.usecase.typeGrade.GetAllTypeGradeUseCase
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
class InitialConfigViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repo: FakeLocalStorageRepository
    private lateinit var appConfig: TestAppConfigRepository
    private lateinit var viewModel: InitialConfigViewModel

    @Before
    fun setup() {
        repo = FakeLocalStorageRepository()
        appConfig = TestAppConfigRepository()
        viewModel = InitialConfigViewModel(
            appConfigRepository = appConfig,
            getAllTypeGradeUseCase = GetAllTypeGradeUseCase(repo),
            changeTypeGradeUseCase = ChangeTypeGradeUseCase(repo),
            changeAllTypeGradeUseCase = ChangeAllTypeGradeUseCase(repo),
            updateTypeGradeForAllCoursesUseCase = UpdateTypeGradeForAllCoursesUseCase(repo),
        )
    }

    @Test
    fun setSelectedTypeGradeId_updatesDefaultAndExistingCourses() = runTest {
        repo.saveCourse(CourseModel(title = "Math", uc = 4, semesterId = null, typeGradeId = 3))

        viewModel.setSelectedTypeGradeId(4) // Base 100

        assertEquals(4, appConfig.getDefaultTypeGradeId())
        assertEquals(4, repo.courses.single().typeGradeId)
    }

    @Test
    fun setMinToPass_validatesRangeAgainstSelectedMax() = runTest {
        viewModel.setSelectedTypeGradeId(3) // Base 20

        viewModel.setMinToPass("25")
        assertTrue(viewModel.minToPassError.value)

        viewModel.setMinToPass("11.5")
        assertFalse(viewModel.minToPassError.value)
        assertEquals(11.5, repo.getTypeGradeById(3)!!.minToPass!!, 1e-6)
    }

    @Test
    fun toggles_updateDirectPercentageAndRounding() = runTest {
        viewModel.setDirectPercentage(true)
        assertTrue(viewModel.isDirectPercentage.value)
        assertTrue(repo.typeGrades.all { it.isDirectPercentage })

        viewModel.setRoundFinalCourseAverage(true)
        assertTrue(viewModel.isRoundFinalCourseAverage.value)
        assertTrue(appConfig.isRoundFinalCourseAverage())
    }
}
