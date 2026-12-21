package com.app.grader.ui.componets

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeBackContainerTest {

    @Test
    fun `accepts touches starting within left edge zone`() {
        assertTrue(isWithinLeftEdge(startX = 0f, edgeWidthPx = 144f))
        assertTrue(isWithinLeftEdge(startX = 72f, edgeWidthPx = 144f))
        assertTrue(isWithinLeftEdge(startX = 144f, edgeWidthPx = 144f))
    }

    @Test
    fun `rejects touches starting outside left edge zone`() {
        assertFalse(isWithinLeftEdge(startX = 145f, edgeWidthPx = 144f))
        assertFalse(isWithinLeftEdge(startX = 500f, edgeWidthPx = 144f))
        assertFalse(isWithinLeftEdge(startX = -1f, edgeWidthPx = 144f))
        assertFalse(isWithinLeftEdge(startX = 10f, edgeWidthPx = 0f))
    }

    @Test
    fun `triggers when distance exceeds threshold`() {
        assertTrue(
            shouldTriggerSwipeBack(
                offsetPx = 330f,
                velocityPxPerSec = 0f,
                containerWidthPx = 1080,
                distanceThresholdPx = 330f,
                velocityThresholdPxPerSec = 1500f,
                minFlingDistancePx = 96f,
            )
        )
    }

    @Test
    fun `triggers on fast fling past minimum distance`() {
        assertTrue(
            shouldTriggerSwipeBack(
                offsetPx = 120f,
                velocityPxPerSec = 1800f,
                containerWidthPx = 1080,
                distanceThresholdPx = 330f,
                velocityThresholdPxPerSec = 1500f,
                minFlingDistancePx = 96f,
            )
        )
    }

    @Test
    fun `does not trigger on fast fling below minimum distance`() {
        assertFalse(
            shouldTriggerSwipeBack(
                offsetPx = 40f,
                velocityPxPerSec = 2000f,
                containerWidthPx = 1080,
                distanceThresholdPx = 330f,
                velocityThresholdPxPerSec = 1500f,
                minFlingDistancePx = 96f,
            )
        )
    }

    @Test
    fun `does not trigger on slow short drag`() {
        assertFalse(
            shouldTriggerSwipeBack(
                offsetPx = 150f,
                velocityPxPerSec = 300f,
                containerWidthPx = 1080,
                distanceThresholdPx = 330f,
                velocityThresholdPxPerSec = 1500f,
                minFlingDistancePx = 96f,
            )
        )
    }

    @Test
    fun `does not trigger on zero or negative offset`() {
        assertFalse(
            shouldTriggerSwipeBack(
                offsetPx = 0f,
                velocityPxPerSec = 2500f,
                containerWidthPx = 1080,
                distanceThresholdPx = 330f,
                velocityThresholdPxPerSec = 1500f,
                minFlingDistancePx = 96f,
            )
        )
        assertFalse(
            shouldTriggerSwipeBack(
                offsetPx = -50f,
                velocityPxPerSec = 2500f,
                containerWidthPx = 1080,
                distanceThresholdPx = 330f,
                velocityThresholdPxPerSec = 1500f,
                minFlingDistancePx = 96f,
            )
        )
    }

    @Test
    fun `caps distance threshold to 30 percent of narrow container`() {
        assertTrue(
            shouldTriggerSwipeBack(
                offsetPx = 180f,
                velocityPxPerSec = 0f,
                containerWidthPx = 600,
                distanceThresholdPx = 330f,
                velocityThresholdPxPerSec = 1500f,
                minFlingDistancePx = 96f,
            )
        )
    }
}
