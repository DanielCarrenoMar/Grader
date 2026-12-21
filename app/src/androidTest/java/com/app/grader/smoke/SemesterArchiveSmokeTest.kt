package com.app.grader.smoke

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.SemesterModel
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.repository.LocalStorageRepository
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
class SemesterArchiveSmokeTest {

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
            val semesterId = localStorageRepository.saveSemester(SemesterModel(title = "2026-I")).toInt()
            localStorageRepository.saveCourse(
                CourseModel(title = "Historia", uc = 3, semesterId = semesterId, typeGradeId = 3, typeGradeModel = base20)
            )
        }
    }

    @Test
    fun navigateToRecord_displaysArchivedSemesterAndOpensDetails() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag(TestTags.HOME_SCREEN).fetchSemanticsNodes().isNotEmpty()
            }

            // Open drawer and navigate to Record
            composeRule.onNodeWithContentDescription("Menu").performClick()
            composeRule.onNodeWithTag(TestTags.NAV_RECORD).performClick()

            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag(TestTags.RECORD_SCREEN).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("2026-I").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("2026-I").assertIsDisplayed().performClick()

            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("Historia").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Historia").assertIsDisplayed()
        }
    }
}
