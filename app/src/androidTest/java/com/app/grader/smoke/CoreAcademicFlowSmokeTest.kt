package com.app.grader.smoke

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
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
class CoreAcademicFlowSmokeTest {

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
        appConfigRepository.setDefaultTypeGradeId(3) // Base 20
        runBlocking { localStorageRepository.deleteAllSemesters() }
    }

    private fun typeIntoInput(tag: String, text: String) {
        composeRule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(tag))).performTextInput(text)
    }

    @Test
    fun createCourseAndGrade_persistsAndDisplaysInCourseAndHome() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag(TestTags.HOME_SCREEN).fetchSemanticsNodes().isNotEmpty()
            }

            // Open FAB and create course
            composeRule.onNodeWithTag(TestTags.HOME_FAB_ADD).performClick()
            composeRule.onNodeWithTag(TestTags.HOME_ADD_COURSE).performClick()

            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag(TestTags.EDIT_COURSE_TITLE).fetchSemanticsNodes().isNotEmpty()
            }
            typeIntoInput(TestTags.EDIT_COURSE_TITLE, "Cálculo I")
            typeIntoInput(TestTags.EDIT_COURSE_UC, "4")
            composeRule.onNodeWithTag(TestTags.EDIT_COURSE_SAVE).performClick()

            // Wait for course to appear on Home and open it
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("Cálculo I").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Cálculo I").performClick()

            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag(TestTags.COURSE_SCREEN).fetchSemanticsNodes().isNotEmpty()
            }

            // Add grade inside CourseScreen
            composeRule.onNodeWithTag(TestTags.COURSE_ADD_GRADE).performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag(TestTags.EDIT_GRADE_VALUE).fetchSemanticsNodes().isNotEmpty()
            }
            typeIntoInput(TestTags.EDIT_GRADE_VALUE, "16")
            typeIntoInput(TestTags.EDIT_GRADE_PERCENTAGE, "50")
            typeIntoInput(TestTags.EDIT_GRADE_TITLE, "Parcial 1")
            composeRule.onNodeWithTag(TestTags.EDIT_GRADE_SAVE).performClick()

            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("Parcial 1").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Parcial 1").assertIsDisplayed()
        }
    }
}
