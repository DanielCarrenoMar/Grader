package com.app.grader.smoke

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.repository.LocalStorageRepository
import com.app.grader.ui.MainActivity
import com.app.grader.ui.testing.TestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import javax.inject.Inject

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class OnboardingSmokeTest {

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
        appConfigRepository.setLaunchCount(0)
        runBlocking { localStorageRepository.deleteAllSemesters() }
    }

    @Test
    fun firstLaunch_completesInitialConfigAndNavigatesToHome() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag(TestTags.INITIAL_CONFIG_SCREEN).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag(TestTags.INITIAL_CONFIG_SCREEN).assertIsDisplayed()

            // Advance through all 5 onboarding pages
            repeat(5) {
                composeRule.onNodeWithTag(TestTags.INITIAL_CONFIG_CONTINUE).performClick()
                composeRule.waitForIdle()
            }

            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag(TestTags.HOME_SCREEN).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag(TestTags.HOME_SCREEN).assertIsDisplayed()
            assertTrue(appConfigRepository.getLaunchCount() >= 1)
        }
    }
}
