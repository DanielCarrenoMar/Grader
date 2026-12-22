package com.app.grader.ui.componets.chart

import androidx.compose.ui.unit.dp
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.model.TypeGradeModel
import com.app.grader.domain.types.Percentage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LineChartDetailAnalysisTest {

    @Test
    fun `empty list returns no highlights in either mode`() {
        val current = analyzeChartPoints(emptyList(), ChartDetailMode.CURRENT_PERIOD)
        assertTrue(current.highlights.isEmpty())
        assertTrue(current.significantPointIndices.isEmpty())

        val all = analyzeChartPoints(emptyList(), ChartDetailMode.ALL_PERIODS)
        assertTrue(all.highlights.isEmpty())
        assertTrue(all.significantPointIndices.isEmpty())
    }

    @Test
    fun `single point returns one highlight without duplicates`() {
        val single = listOf(
            ChartDetailPoint(
                value = 80.0,
                displayLabel = "16",
                primaryLabel = "Parcial 1",
                secondaryLabel = "Cálculo",
                dateLabel = "10/03/2026",
                weightPercentage = 25.0,
                gradePercentage = 80.0,
                rawGradeValue = 16.0,
            )
        )

        val current = analyzeChartPoints(single, ChartDetailMode.CURRENT_PERIOD)
        assertEquals(1, current.highlights.size)
        assertEquals(ChartHighlightKind.MOST_POSITIVE, current.highlights.first().kind)
        assertEquals(setOf(0), current.significantPointIndices)

        val all = analyzeChartPoints(single, ChartDetailMode.ALL_PERIODS)
        assertEquals(1, all.highlights.size)
        assertEquals(ChartHighlightKind.UPPER_OUTLIER, all.highlights.first().kind)
        assertEquals(setOf(0), all.significantPointIndices)
    }

    @Test
    fun `current period highlights highest and lowest absolute contribution`() {
        val points = listOf(
            // 100% * 5% = 5.0 earned (small weight, lowest absolute)
            ChartDetailPoint(100.0, "20", "Quiz 1", "Física", "01/03/2026", weightPercentage = 5.0, gradePercentage = 100.0, rawGradeValue = 20.0),
            // 60% * 20% = 12.0 earned
            ChartDetailPoint(60.0, "12", "Lab 1", "Física", "05/03/2026", weightPercentage = 20.0, gradePercentage = 60.0, rawGradeValue = 12.0),
            // 90% * 40% = 36.0 earned (highest absolute)
            ChartDetailPoint(90.0, "18", "Parcial 1", "Física", "12/03/2026", weightPercentage = 40.0, gradePercentage = 90.0, rawGradeValue = 18.0),
            // 50% * 30% = 15.0 earned
            ChartDetailPoint(50.0, "10", "Proyecto", "Física", "20/03/2026", weightPercentage = 30.0, gradePercentage = 50.0, rawGradeValue = 10.0),
        )

        val analysis = analyzeChartPoints(points, ChartDetailMode.CURRENT_PERIOD)

        assertEquals(2, analysis.highlights.size)
        val positive = analysis.highlights.first { it.kind == ChartHighlightKind.MOST_POSITIVE }
        val negative = analysis.highlights.first { it.kind == ChartHighlightKind.MOST_NEGATIVE }

        assertEquals(2, positive.index)
        assertEquals(7.2, positive.point.absoluteValue, 0.001) // 18 * 0.40
        assertEquals(0, negative.index)
        assertEquals(1.0, negative.point.absoluteValue, 0.001) // 20 * 0.05
        assertEquals(setOf(0, 2), analysis.significantPointIndices)
    }

    @Test
    fun `all periods highlights multiple upper and lower points using p10 and p90`() {
        val points = (1..20).map { i ->
            ChartDetailPoint(
                value = i.toDouble(),
                displayLabel = i.toString(),
                primaryLabel = "Eval $i",
                secondaryLabel = "Materia",
                dateLabel = "01/02/2026",
                weightPercentage = 10.0,
                gradePercentage = i * 5.0,
                rawGradeValue = i.toDouble(),
            )
        }

        val analysis = analyzeChartPoints(points, ChartDetailMode.ALL_PERIODS)
        val uppers = analysis.highlights.filter { it.kind == ChartHighlightKind.UPPER_OUTLIER }.map { it.index }.toSet()
        val lowers = analysis.highlights.filter { it.kind == ChartHighlightKind.LOWER_OUTLIER }.map { it.index }.toSet()

        // p10 of 1..20 is 2.9 -> values 1, 2 (indices 0, 1)
        // p90 of 1..20 is 18.1 -> values 19, 20 (indices 18, 19)
        assertEquals(setOf(18, 19), uppers)
        assertEquals(setOf(0, 1), lowers)
        assertEquals(setOf(0, 1, 18, 19), analysis.significantPointIndices)
    }

    @Test
    fun `all periods returns no highlights when all values are equal`() {
        val points = List(5) { i ->
            ChartDetailPoint(
                value = 15.0,
                displayLabel = "15",
                primaryLabel = "Eval $i",
                secondaryLabel = "Materia",
                weightPercentage = 20.0,
                gradePercentage = 75.0,
                rawGradeValue = 15.0,
            )
        }

        val analysis = analyzeChartPoints(points, ChartDetailMode.ALL_PERIODS)
        assertTrue(analysis.highlights.isEmpty())
        assertTrue(analysis.significantPointIndices.isEmpty())
    }

    @Test
    fun `chart content width keeps minWidth for few points and expands with fixed spacing`() {
        assertEquals(
            320.dp,
            calculateChartContentWidth(pointCount = 1, minWidth = 320.dp),
        )
        assertEquals(
            320.dp,
            calculateChartContentWidth(pointCount = 10, minWidth = 320.dp),
        )
        assertEquals(
            409.dp, // 24*2 + 19*(20-1)
            calculateChartContentWidth(pointCount = 20, minWidth = 320.dp),
        )
    }

    @Test
    fun `gradeToChartDetailPoint converts grade to default scale`() {
        val fiveScale = TypeGradeModel(
            id = 1,
            title = "0-5",
            max = 5,
            minToPass = 3.0,
            isFromSystem = false,
            isDirectPercentage = false,
        )
        val grade = GradeModel(
            courseId = 1,
            title = "Parcial 1",
            description = "",
            gradeValueRaw = 4.0, // 80%
            typeGradeModel = fiveScale,
            weight = Percentage(30.0),
        )

        val pointOnTwenty = gradeToChartDetailPoint(
            grade = grade,
            courseTitle = "Cálculo",
            defaultMaxScale = 20.0,
            semesterTitle = "2026-I",
        )
        assertEquals(16.0, pointOnTwenty.value, 0.001)
        assertEquals("16", pointOnTwenty.displayLabel)
        assertEquals("2026-I", pointOnTwenty.semesterLabel)
        assertEquals(16.0, pointOnTwenty.rawGradeValue ?: 0.0, 0.001)
        assertEquals(4.8, pointOnTwenty.absoluteValue, 0.001) // 16 * 0.30

        val pointOnHundred = gradeToChartDetailPoint(grade, "Cálculo", defaultMaxScale = 100.0)
        assertEquals(80.0, pointOnHundred.value, 0.001)
        assertEquals("80", pointOnHundred.displayLabel)
        assertEquals("", pointOnHundred.semesterLabel)
        assertEquals(24.0, pointOnHundred.absoluteValue, 0.001) // 80 * 0.30
    }
}
