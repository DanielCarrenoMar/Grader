package com.app.grader.ui.pages.config

import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.SemesterModel
import com.app.grader.domain.usecase.course.DeleteAllCoursesUseCase
import com.app.grader.domain.usecase.grade.DeleteAllGradesUseCase
import com.app.grader.domain.usecase.semester.DeleteAllSemestersUseCase
import com.app.grader.domain.usecase.subGrade.DeleteAllSubGradesUseCase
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
class ConfigViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repo: FakeLocalStorageRepository
    private lateinit var appConfig: TestAppConfigRepository
    private lateinit var viewModel: ConfigViewModel

    @Before
    fun setup() {
        repo = FakeLocalStorageRepository()
        appConfig = TestAppConfigRepository()
        viewModel = ConfigViewModel(
            deleteAllGradesUseCase = DeleteAllGradesUseCase(repo),
            deleteAllCoursesUseCase = DeleteAllCoursesUseCase(repo),
            deleteAllSubGradesUseCase = DeleteAllSubGradesUseCase(repo),
            deleteAllSemestersUseCase = DeleteAllSemestersUseCase(repo),
            appConfigRepository = appConfig,
        )
    }

    @Test
    fun deleteAll_callsAllDeleteUseCasesAndCompletes() = runTest {
        repo.saveSemester(SemesterModel(title = "2025-I"))
        repo.saveCourse(CourseModel(title = "Math", uc = 4, semesterId = null, typeGradeId = 3))

        var completed = false
        viewModel.deleteAll(onComplete = { completed = true })

        assertTrue(completed)
        assertFalse(viewModel.isDeletingAll.value)
        assertEquals(1, repo.deleteAllSemestersCalls.size)
        assertEquals(1, repo.deleteAllCoursesCalls.size)
        assertEquals(1, repo.deleteAllGradesCalls.size)
        assertEquals(1, repo.deleteAllSubGradesCalls.size)
    }

    @Test
    fun deleteAll_doesNotCallOnCompleteWhenAnyStepFails() = runTest {
        repo.failNextDeleteAllSemestersMessage = "boom"

        var completed = false
        viewModel.deleteAll(onComplete = { completed = true })

        assertFalse(completed)
        assertFalse(viewModel.isDeletingAll.value)
    }

    @Test
    fun configSetters_persistInAppConfigRepository() {
        viewModel.setLanguageTag("en")
        viewModel.setRoundFinalCourseAverage(true)
        viewModel.setSoundEffectsEnabled(false)
        appConfig.setLaunchCount(5)
        viewModel.resetLaunchCount()

        assertEquals("en", appConfig.getLanguageTag())
        assertTrue(appConfig.isRoundFinalCourseAverage())
        assertFalse(appConfig.isSoundEffectsEnabled())
        assertEquals(0, appConfig.getLaunchCount())
    }
}
