package com.app.grader.ui.pages.editGrade

import android.app.Activity
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.policy.GradeRules
import com.app.grader.domain.policy.InAppReviewPolicy
import com.app.grader.domain.repository.DistributionPlatformRepository
import com.app.grader.domain.types.Percentage
import com.app.grader.domain.usecase.course.GetCourseByIdUseCase
import com.app.grader.domain.usecase.course.GetCourseTotalGradesRemainingPercentageUseCase
import com.app.grader.domain.usecase.course.GetCoursesFromSemesterUseCase
import com.app.grader.domain.usecase.course.UpdateCourseUseCase
import com.app.grader.domain.usecase.course.UpdateTypeGradeForAllCoursesUseCase
import com.app.grader.domain.usecase.grade.GetGradeByIdUseCase
import com.app.grader.domain.usecase.grade.SaveGradeDetailUseCase
import com.app.grader.domain.usecase.grade.SaveGradeUseCase
import com.app.grader.domain.usecase.grade.UpdateGradeDetailUseCase
import com.app.grader.domain.usecase.grade.UpdateGradeUseCase
import com.app.grader.domain.usecase.review.LaunchInAppReviewIfValidUseCase
import com.app.grader.domain.usecase.subGrade.DeleteAllSubGradesFromGradeUseCase
import com.app.grader.domain.usecase.subGrade.GetSubGradesFromGradeUseCase
import com.app.grader.domain.usecase.subGrade.SaveSubGradeUseCase
import com.app.grader.domain.usecase.typeGrade.GetAllTypeGradeUseCase
import com.app.grader.domain.usecase.typeGrade.GetTypeGradeFromCourseIdUseCase
import com.app.grader.testing.FakeLocalStorageRepository
import com.app.grader.testing.MainDispatcherRule
import com.app.grader.testing.TestAppConfigRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditGradeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repo: FakeLocalStorageRepository
    private lateinit var appConfig: TestAppConfigRepository
    private lateinit var viewModel: EditGradeViewModel

    private val noOpDistribution = object : DistributionPlatformRepository {
        override suspend fun requestReview(activity: Activity): Result<Unit> = Result.success(Unit)
    }

    @Before
    fun setup() {
        repo = FakeLocalStorageRepository()
        appConfig = TestAppConfigRepository()
        viewModel = EditGradeViewModel(
            getGradeByIdUseCase = GetGradeByIdUseCase(repo),
            saveGradeDetailUseCase = SaveGradeDetailUseCase(repo, GradeRules()),
            updateGradeDetailUseCase = UpdateGradeDetailUseCase(repo, GradeRules()),
            getCoursesFromSemesterUseCase = GetCoursesFromSemesterUseCase(repo),
            getCourseByIdUseCase = GetCourseByIdUseCase(repo),
            getCourseTotalGradesRemainingPercentageUseCase = GetCourseTotalGradesRemainingPercentageUseCase(repo),
            getSubGradesFromGradeUseCase = GetSubGradesFromGradeUseCase(repo),
            launchInAppReviewIfValidUseCase = LaunchInAppReviewIfValidUseCase(
                appConfig,
                noOpDistribution,
                InAppReviewPolicy(),
            ),
            getTypeGradeFromCourseIdUseCase = GetTypeGradeFromCourseIdUseCase(repo),
            getAllTypeGradeUseCase = GetAllTypeGradeUseCase(repo),
            updateCourseUseCase = UpdateCourseUseCase(repo),
            updateTypeGradeForAllCoursesUseCase = UpdateTypeGradeForAllCoursesUseCase(repo),
            appConfigRepository = appConfig,
        )
    }

    @Test
    fun submitGrade_createsValidGradeAndKeepsSubmittingSticky() = runTest {
        val courseId = repo.saveCourse(CourseModel(title = "Math", uc = 4, semesterId = null, typeGradeId = 3)).toInt()

        viewModel.setCourseId(courseId)
        viewModel.setTitle("Parcial 1")
        viewModel.setGrade("16")
        viewModel.setPercentage("40")

        val error = viewModel.submitGrade(gradeId = -1, activity = null)

        assertNull(error)
        assertTrue(viewModel.isSubmitting.value)
        assertEquals(1, repo.saveGradeCalls.size)
        assertEquals("Parcial 1", repo.saveGradeCalls.single().title)
        assertEquals(40.0, repo.saveGradeCalls.single().weight.getPercentage(), 1e-6)
    }

    @Test
    fun submitGrade_whenSaveFails_releasesIsSubmittingAndSetsPercentageError() = runTest {
        val courseId = repo.saveCourse(CourseModel(title = "Math", uc = 4, semesterId = null, typeGradeId = 3)).toInt()
        repo.failNextSaveGradeMessage = "La suma de las notas excede el 100%"

        viewModel.setCourseId(courseId)
        viewModel.setGrade("15")
        viewModel.setPercentage("100")

        val error = viewModel.submitGrade(gradeId = -1, activity = null)

        assertEquals("La suma de las notas excede el 100%", error)
        assertFalse(viewModel.isSubmitting.value)
        assertTrue(viewModel.uiState.value.fieldErrors.containsKey("percentage"))
    }

    @Test
    fun submitGrade_detectsScaleMismatchWhenValueExceedsMax() = runTest {
        val courseId = repo.saveCourse(CourseModel(title = "Physics", uc = 3, semesterId = null, typeGradeId = 3)).toInt()

        viewModel.setCourseId(courseId)
        viewModel.setGrade("85") // Exceeds Base 20, should suggest Base 100
        viewModel.setPercentage("50")

        val error = viewModel.submitGrade(gradeId = -1, activity = null)

        assertNull(error)
        val suggestion = viewModel.scaleMismatchSuggestion.value
        assertNotNull(suggestion)
        assertEquals(20, suggestion!!.currentScale.max)
        assertEquals(100, suggestion.suggestedScale.max)
    }

    @Test
    fun actDefaultPercentage_includesCurrentGradeWeightWhenEditing() = runTest {
        val typeGrade = repo.getTypeGradeById(3)!!
        val courseId = repo.saveCourse(CourseModel(title = "Chem", uc = 3, semesterId = null, typeGradeId = 3)).toInt()
        val gradeId = repo.saveGrade(
            GradeModel(
                courseId = courseId,
                title = "G1",
                description = "",
                gradeValueRaw = 14.0,
                typeGradeModel = typeGrade,
                weight = Percentage(60.0),
                id = -1,
            )
        ).toInt()

        viewModel.setCourseId(courseId, gradeId)
        viewModel.actDefaultPercentage(courseId, gradeId)

        // Remaining is 40%, plus this grade's 60% = 100%
        assertEquals(100.0, viewModel.uiState.value.defaultPercentage, 1e-6)
    }

    @Test
    fun subGrades_averageUpdatesGradeValue() = runTest {
        val courseId = repo.saveCourse(CourseModel(title = "History", uc = 2, semesterId = null, typeGradeId = 3)).toInt()

        viewModel.setCourseId(courseId)
        viewModel.addSubGrade()
        viewModel.setSubGrade(0, "12")
        viewModel.addSubGrade() // Debounced inside 400ms unless we pause
        // Verify first subgrade directly reflected in gradeValue
        assertEquals("12", viewModel.uiState.value.gradeValue)
    }

    @Test
    fun loadGradeFromId_loadsAndPreservesExternalSourceOnSubGradeEdit() = runTest {
        val typeGrade = repo.getTypeGradeById(3)!!
        val courseId = repo.saveCourse(CourseModel(title = "Bio", uc = 3, semesterId = null, typeGradeId = 3)).toInt()
        val gradeId = repo.saveGrade(
            GradeModel(
                courseId = courseId,
                title = "Lab",
                description = "",
                gradeValueRaw = 16.0,
                typeGradeModel = typeGrade,
                weight = Percentage(50.0),
                externalSource = "m75",
            )
        ).toInt()
        repo.saveSubGrade(
            com.app.grader.domain.model.SubGradeModel.create(
                gradeId = gradeId,
                title = "Sub 1",
                gradeValue = 16.0,
                minToPass = typeGrade.minToPass,
                max = typeGrade.max,
                externalSource = "m75",
            ).getOrThrow()
        )

        viewModel.setCourseId(courseId, gradeId)
        viewModel.loadGradeFromId(gradeId)
        viewModel.loadSubGradesFromGrade(gradeId)

        assertEquals("m75", viewModel.uiState.value.externalSource)
        assertEquals("m75", viewModel.uiState.value.subGrades.single().externalSource)

        viewModel.setSubGrade(0, "18")
        assertEquals("m75", viewModel.uiState.value.subGrades.single().externalSource)
    }
}
