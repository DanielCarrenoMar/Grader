package com.app.grader.domain.usecase.course

import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.model.TypeGradeModel
import com.app.grader.domain.types.Percentage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculateNeededGradesUseCaseTest {

    private val useCase = CalculateNeededGradesUseCase()

    private val scale20 = TypeGradeModel(
        id = 1,
        title = "Escala 0-20",
        max = 20,
        minToPass = 10.0,
        isFromSystem = true,
        isDirectPercentage = false,
    )

    private val directPct100 = TypeGradeModel(
        id = 2,
        title = "Porcentaje directo",
        max = 100,
        minToPass = 50.0,
        isFromSystem = false,
        isDirectPercentage = true,
    )

    private fun grade(
        id: Int,
        value: Double?,
        weight: Double,
        typeGrade: TypeGradeModel = scale20,
    ) = GradeModel(
        courseId = 1,
        title = "Eval $id",
        description = "",
        gradeValueRaw = value,
        typeGradeModel = typeGrade,
        weight = Percentage(weight),
        id = id,
    )

    @Test
    fun `shows calculator when total percentage is less than 100 but enough to pass`() {
        val grades = listOf(
            grade(id = 2, value = null, weight = 40.0), // max +8.0 pts
            grade(id = 1, value = 10.0, weight = 30.0), // 3.0 pts accumulated -> max 11.0 >= 10.0
        )
        val result = useCase(grades, scale20)
        assertTrue(result.canShowCalculator)
        assertEquals(7.0, result.neededPoints, 1e-4)
        assertEquals(17.5, result.suggestedGrades[2]?.getValue()!!, 1e-4)
    }

    @Test
    fun `returns hidden when total percentage is less than 100 and not enough to pass`() {
        val grades = listOf(
            grade(id = 2, value = null, weight = 30.0), // max +6.0 pts
            grade(id = 1, value = 10.0, weight = 30.0), // 3.0 pts accumulated -> max 9.0 < 10.0
        )
        val result = useCase(grades, scale20)
        assertFalse(result.canShowCalculator)
        assertTrue(result.suggestedGrades.isEmpty())
    }

    @Test
    fun `returns hidden when there are no blank grades`() {
        val grades = listOf(
            grade(id = 2, value = 6.0, weight = 50.0),
            grade(id = 1, value = 8.0, weight = 50.0),
        )
        val result = useCase(grades, scale20)
        assertFalse(result.canShowCalculator)
    }

    @Test
    fun `returns hidden when course is already passed`() {
        val grades = listOf(
            grade(id = 2, value = null, weight = 40.0),
            grade(id = 1, value = 18.0, weight = 60.0), // 10.8 pts accumulated >= 10
        )
        val result = useCase(grades, scale20)
        assertFalse(result.canShowCalculator)
    }

    @Test
    fun `returns hidden when passing is mathematically impossible`() {
        val grades = listOf(
            grade(id = 2, value = null, weight = 20.0), // max +4 pts
            grade(id = 1, value = 5.0, weight = 80.0),  // 4.0 pts accumulated -> max 8.0 < 10
        )
        val result = useCase(grades, scale20)
        assertFalse(result.canShowCalculator)
    }

    @Test
    fun `assigns greedy bottom-to-top filling earliest blank first`() {
        // List is ordered newest-first (created_at DESC):
        // index 0 (id=3) is latest/top, index 2 (id=1) is earliest/bottom.
        val grades = listOf(
            grade(id = 3, value = null, weight = 30.0), // top (latest)
            grade(id = 2, value = null, weight = 30.0), // bottom blank (earliest blank)
            grade(id = 1, value = 5.0, weight = 40.0),  // 2.0 pts accumulated, needs 8.0 more
        )
        val result = useCase(grades, scale20)

        assertTrue(result.canShowCalculator)
        assertEquals(8.0, result.neededPoints, 1e-4)
        // id=2 (30%) can contribute max 6.0 pts at 20/20 -> gets 20.0, leaving 2.0 pts needed
        assertEquals(20.0, result.suggestedGrades[2]?.getValue()!!, 1e-4)
        // id=3 (30%) needs 2.0 pts -> 2.0 / 0.30 = 6.6667
        assertEquals(2.0 / 0.30, result.suggestedGrades[3]?.getValue()!!, 1e-4)
    }

    @Test
    fun `leaves upper blank at zero when bottom blank covers all needed points`() {
        val grades = listOf(
            grade(id = 3, value = null, weight = 25.0), // top
            grade(id = 2, value = null, weight = 25.0), // bottom blank
            grade(id = 1, value = 16.0, weight = 50.0), // 8.0 pts accumulated, needs 2.0 more
        )
        val result = useCase(grades, scale20)

        assertTrue(result.canShowCalculator)
        assertEquals(2.0, result.neededPoints, 1e-4)
        // id=2 (25%) covers 2.0 pts -> 2.0 / 0.25 = 8.0
        assertEquals(8.0, result.suggestedGrades[2]?.getValue()!!, 1e-4)
        // id=3 (25%) needs 0.0
        assertEquals(0.0, result.suggestedGrades[3]?.getValue()!!, 1e-4)
    }

    @Test
    fun `calculates correctly for direct percentage scale`() {
        val grades = listOf(
            grade(id = 3, value = null, weight = 30.0, typeGrade = directPct100), // top
            grade(id = 2, value = null, weight = 30.0, typeGrade = directPct100), // bottom blank
            grade(id = 1, value = 30.0, weight = 40.0, typeGrade = directPct100), // 30% accumulated, needs 20%
        )
        val result = useCase(grades, directPct100)

        assertTrue(result.canShowCalculator)
        assertEquals(20.0, result.neededPoints, 1e-4)
        assertEquals(20.0, result.suggestedGrades[2]?.getValue()!!, 1e-4)
        assertEquals(0.0, result.suggestedGrades[3]?.getValue()!!, 1e-4)
    }
}
