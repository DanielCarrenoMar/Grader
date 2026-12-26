package com.app.grader.ui.pages.editCourse

import com.app.grader.domain.usecase.course.GetCourseByIdUseCase
import com.app.grader.domain.usecase.course.SaveCourseUseCase
import com.app.grader.domain.usecase.course.UpdateCourseUseCase
import com.app.grader.domain.usecase.typeGrade.GetAllTypeGradeUseCase
import com.app.grader.testing.FakeLocalStorageRepository
import com.app.grader.testing.MainDispatcherRule
import com.app.grader.testing.TestAppConfigRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.security.InvalidParameterException

@OptIn(ExperimentalCoroutinesApi::class)
class EditCourseViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repo: FakeLocalStorageRepository
    private lateinit var appConfig: TestAppConfigRepository
    private lateinit var viewModel: EditCourseViewModel

    @Before
    fun setup() {
        repo = FakeLocalStorageRepository()
        appConfig = TestAppConfigRepository()
        viewModel = EditCourseViewModel(
            getCourseByIdUseCase = GetCourseByIdUseCase(repo),
            getAllTypeGradeUseCase = GetAllTypeGradeUseCase(repo),
            appConfigRepository = appConfig,
            saveCourseUseCase = SaveCourseUseCase(repo, appConfig),
            updateCourseUseCase = UpdateCourseUseCase(repo),
        )
    }

    @Test
    fun setTitle_blankFallsBackToDefaultUntitled() {
        viewModel.setTitle("   ")
        assertEquals("Sin Título", viewModel.title.value)
    }

    @Test(expected = InvalidParameterException::class)
    fun validCourse_negativeUcThrows() {
        viewModel.uc.intValue = -2
        viewModel.validCourse()
    }

    @Test
    fun updateOrCreateCourse_createsCourseInActiveSemester() = runTest {
        viewModel.setTitle("Cálculo I")
        viewModel.uc.intValue = 4
        viewModel.setSelectedTypeGradeId(3)

        var createdId = -1L
        viewModel.updateOrCreateCourse(
            semesterId = -1,
            courseId = -1,
            onCreate = { createdId = it },
        )

        assertEquals(1, repo.courses.size)
        assertEquals(createdId.toInt(), repo.courses.single().id)
        assertEquals("Cálculo I", repo.courses.single().title)
        assertEquals(4, repo.courses.single().uc)
        assertEquals(null, repo.courses.single().semesterId)
    }

    @Test
    fun loadTypeGrades_fallsBackToFirstWhenConfiguredIdMissing() = runTest {
        appConfig.setDefaultTypeGradeId(999)
        val vm = EditCourseViewModel(
            getCourseByIdUseCase = GetCourseByIdUseCase(repo),
            getAllTypeGradeUseCase = GetAllTypeGradeUseCase(repo),
            appConfigRepository = appConfig,
            saveCourseUseCase = SaveCourseUseCase(repo, appConfig),
            updateCourseUseCase = UpdateCourseUseCase(repo),
        )

        assertEquals(repo.typeGrades.first().id, vm.selectedTypeGradeId.intValue)
    }

    @Test
    fun getCourseFromId_loadsExternalSource() = runTest {
        val courseId = repo.saveCourse(
            com.app.grader.domain.model.CourseModel(
                title = "M75 Course",
                uc = 3,
                semesterId = null,
                typeGradeId = 3,
                externalSource = "m75",
            )
        ).toInt()

        viewModel.getCourseFromId(courseId)

        assertEquals("m75", viewModel.externalSource.value)
    }
}
