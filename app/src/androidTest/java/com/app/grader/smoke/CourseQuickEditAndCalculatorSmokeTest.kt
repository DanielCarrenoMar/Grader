package com.app.grader.smoke

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.repository.LocalStorageRepository
import com.app.grader.domain.types.Percentage
import com.app.grader.ui.MainActivity
import com.app.grader.ui.testing.TestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class CourseQuickEditAndCalculatorSmokeTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject
    lateinit var appConfigRepository: AppConfigRepository

    @Inject
    lateinit var localStorageRepository: LocalStorageRepository

    @Before
    fun setup() {
        hiltRule.inject()
        appConfigRepository.setLaunchCount(1)
        appConfigRepository.setDefaultTypeGradeId(3)
        runBlocking {
            localStorageRepository.deleteAllSemesters()
            val base20 = localStorageRepository.getTypeGradeById(3)!!
            val courseId = localStorageRepository.saveCourse(
                CourseModel(title = "Álgebra", uc = 4, semesterId = null, typeGradeId = 3, typeGradeModel = base20)
            ).toInt()
            localStorageRepository.saveGrade(
                GradeModel(courseId = courseId, title = "Parcial 1", description = "", gradeValueRaw = 12.0, typeGradeModel = base20, weight = Percentage(50.0))
            )
            localStorageRepository.saveGrade(
                GradeModel(courseId = courseId, title = "Parcial 2", description = "", gradeValueRaw = null, typeGradeModel = base20, weight = Percentage(50.0))
            )
        }
    }

    @Test
    fun courseScreen_showsNeededGradesCalculatorToggle() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("Álgebra").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Álgebra").performClick()

            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag(TestTags.COURSE_SCREEN).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag(TestTags.COURSE_CALC_TOGGLE).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag(TestTags.COURSE_CALC_TOGGLE).assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Parcial 2").assertIsDisplayed()
        }
    }
}
