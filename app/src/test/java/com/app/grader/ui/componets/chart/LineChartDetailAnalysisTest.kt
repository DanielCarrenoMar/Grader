package com.app.grader.ui.componets.chart

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LineChartDetailAnalysisTest {

    @Test
    fun `empty and single point return no drop or rise`() {
        val empty = analyzeChartPoints(emptyList())
        assertNull(empty.largestDrop)
        assertNull(empty.largestRise)
        assertTrue(empty.significantPointIndices.isEmpty())

        val single = analyzeChartPoints(
            listOf(ChartDetailPoint(15.0, "15", "Parcial 1", "Cálculo"))
        )
        assertNull(single.largestDrop)
        assertNull(single.largestRise)
        assertEquals(setOf(0), single.significantPointIndices)
    }

    @Test
    fun `identifies largest rise and largest drop with significant labels only`() {
        val points = listOf(
            ChartDetailPoint(14.0, "14", "Eval 1", "Física"),
            ChartDetailPoint(14.5, "14.5", "Eval 2", "Física"), // +0.5 (small)
            ChartDetailPoint(9.0, "9", "Eval 3", "Física"),    // -5.5 (largest drop)
            ChartDetailPoint(18.0, "18", "Eval 4", "Física"),  // +9.0 (largest rise)
            ChartDetailPoint(17.8, "17.8", "Eval 5", "Física"), // -0.2 (small)
        )

        val analysis = analyzeChartPoints(points)

        assertEquals(2, analysis.largestDrop?.toIndex)
        assertEquals(-5.5, analysis.largestDrop?.delta ?: 0.0, 0.001)
        assertEquals("Eval 3", analysis.largestDrop?.point?.primaryLabel)

        assertEquals(3, analysis.largestRise?.toIndex)
        assertEquals(9.0, analysis.largestRise?.delta ?: 0.0, 0.001)
        assertEquals("Eval 4", analysis.largestRise?.point?.primaryLabel)

        assertTrue(2 in analysis.significantPointIndices)
        assertTrue(3 in analysis.significantPointIndices)
        assertTrue(1 !in analysis.significantPointIndices)
        assertTrue(4 !in analysis.significantPointIndices)
    }
}
