package com.app.grader.domain.policy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class InAppReviewPolicyTest {

    private val policy = InAppReviewPolicy()
    private val now = TimeUnit.DAYS.toMillis(30)
    private val tenDaysAgo = now - TimeUnit.DAYS.toMillis(10)

    @Test
    fun `isEligibleForReview returns false when review is already completed`() {
        assertFalse(
            policy.isEligibleForReview(
                isReviewCompleted = true,
                firstLaunchTime = tenDaysAgo,
                launchCount = InAppReviewPolicy.MIN_LAUNCHES,
                askedCount = 0,
                lastAskedTime = 0L,
                currentTime = now
            )
        )
    }

    @Test
    fun `isEligibleForReview returns false before 7 days since first launch`() {
        assertFalse(
            policy.isEligibleForReview(
                isReviewCompleted = false,
                firstLaunchTime = now - TimeUnit.DAYS.toMillis(6),
                launchCount = InAppReviewPolicy.MIN_LAUNCHES,
                askedCount = 0,
                lastAskedTime = 0L,
                currentTime = now
            )
        )
    }

    @Test
    fun `isEligibleForReview returns false when launch count is below minimum`() {
        assertFalse(
            policy.isEligibleForReview(
                isReviewCompleted = false,
                firstLaunchTime = tenDaysAgo,
                launchCount = InAppReviewPolicy.MIN_LAUNCHES - 1,
                askedCount = 0,
                lastAskedTime = 0L,
                currentTime = now
            )
        )
    }

    @Test
    fun `isEligibleForReview returns false when max ask count is reached`() {
        assertFalse(
            policy.isEligibleForReview(
                isReviewCompleted = false,
                firstLaunchTime = tenDaysAgo,
                launchCount = InAppReviewPolicy.MIN_LAUNCHES,
                askedCount = InAppReviewPolicy.MAX_ASK_COUNT,
                lastAskedTime = 0L,
                currentTime = now
            )
        )
    }

    @Test
    fun `isEligibleForReview returns false when asked 1 day ago`() {
        assertFalse(
            policy.isEligibleForReview(
                isReviewCompleted = false,
                firstLaunchTime = tenDaysAgo,
                launchCount = InAppReviewPolicy.MIN_LAUNCHES,
                askedCount = 1,
                lastAskedTime = now - TimeUnit.DAYS.toMillis(1),
                currentTime = now
            )
        )
    }

    @Test
    fun `isEligibleForReview returns false when asked 2 days and 23 hours ago`() {
        val almostThreeDays = TimeUnit.DAYS.toMillis(3) - TimeUnit.HOURS.toMillis(1)
        assertFalse(
            policy.isEligibleForReview(
                isReviewCompleted = false,
                firstLaunchTime = tenDaysAgo,
                launchCount = InAppReviewPolicy.MIN_LAUNCHES,
                askedCount = 1,
                lastAskedTime = now - almostThreeDays,
                currentTime = now
            )
        )
    }

    @Test
    fun `isEligibleForReview returns true when asked exactly 3 days ago`() {
        assertTrue(
            policy.isEligibleForReview(
                isReviewCompleted = false,
                firstLaunchTime = tenDaysAgo,
                launchCount = InAppReviewPolicy.MIN_LAUNCHES,
                askedCount = 1,
                lastAskedTime = now - TimeUnit.DAYS.toMillis(3),
                currentTime = now
            )
        )
    }

    @Test
    fun `isEligibleForReview returns true on first ask when all criteria are met`() {
        assertTrue(
            policy.isEligibleForReview(
                isReviewCompleted = false,
                firstLaunchTime = tenDaysAgo,
                launchCount = InAppReviewPolicy.MIN_LAUNCHES,
                askedCount = 0,
                lastAskedTime = 0L,
                currentTime = now
            )
        )
    }

    @Test
    fun `shouldMarkAsCompleted returns true only at or above MAX_ASK_COUNT`() {
        assertFalse(policy.shouldMarkAsCompleted(InAppReviewPolicy.MAX_ASK_COUNT - 1))
        assertTrue(policy.shouldMarkAsCompleted(InAppReviewPolicy.MAX_ASK_COUNT))
        assertTrue(policy.shouldMarkAsCompleted(InAppReviewPolicy.MAX_ASK_COUNT + 1))
    }
}
