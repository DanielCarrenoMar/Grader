package com.app.grader.domain.usecase.course

import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.model.TypeGradeModel
import com.app.grader.domain.types.GradeValue
import javax.inject.Inject

data class NeededGradesResult(
    val canShowCalculator: Boolean = false,
    val neededPoints: Double = 0.0,
    val suggestedGrades: Map<Int, GradeValue> = emptyMap(),
)

class CalculateNeededGradesUseCase @Inject constructor() {

    operator fun invoke(
        grades: List<GradeModel>,
        typeGrade: TypeGradeModel,
    ): NeededGradesResult {
        if (grades.isEmpty()) return NeededGradesResult()

        val courseMax = typeGrade.max.toDouble()
        if (courseMax <= 0.0) return NeededGradesResult()

        val blankGrades = grades.filter { it.gradeValue.isBlank() }
        if (blankGrades.isEmpty()) {
            return NeededGradesResult()
        }

        val minToPass = typeGrade.minToPass ?: (courseMax / 2.0)
        val minToPassPct = ((minToPass / courseMax) * 100.0).coerceIn(0.0, 100.0)

        val currentAccumulatedPct = grades.sumOf { grade ->
            val pct = grade.getGradePercentage() ?: return@sumOf 0.0
            pct * (grade.weight.getPercentage() / 100.0)
        }

        val remainingWeight = blankGrades.sumOf { it.weight.getPercentage() }
        val maxAchievablePct = currentAccumulatedPct + remainingWeight

        // Already passed mathematically
        if (currentAccumulatedPct + CALC_EPSILON >= minToPassPct) {
            return NeededGradesResult()
        }

        // Impossible to pass mathematically
        if (maxAchievablePct + CALC_EPSILON < minToPassPct) {
            return NeededGradesResult()
        }

        var neededPct = (minToPassPct - currentAccumulatedPct).coerceAtLeast(0.0)
        val suggested = mutableMapOf<Int, GradeValue>()

        // grades are ordered newest-first (created_at DESC), so reverse to go bottom-to-top
        // (first/oldest pending evaluation first).
        for (grade in grades.asReversed()) {
            if (!grade.gradeValue.isBlank()) continue
            val weight = grade.weight.getPercentage()
            val maxGradeValue = grade.gradeValue.getMax()

            val assignedContribution = minOf(neededPct, weight)
            val assignedGradePct = if (weight > 0.0) {
                (assignedContribution / weight) * 100.0
            } else {
                0.0
            }
            val rawSuggested = (assignedGradePct * maxGradeValue / 100.0)
                .coerceIn(0.0, maxGradeValue)

            suggested[grade.id] = GradeValue(
                value = rawSuggested,
                minToPass = grade.gradeValue.getMinToPass(),
                max = maxGradeValue,
            )
            neededPct = (neededPct - assignedContribution).coerceAtLeast(0.0)
        }

        val displayMax = if (typeGrade.isDirectPercentage) 100.0 else courseMax
        val neededPoints = ((minToPassPct - currentAccumulatedPct).coerceAtLeast(0.0) * displayMax / 100.0)

        return NeededGradesResult(
            canShowCalculator = true,
            neededPoints = neededPoints,
            suggestedGrades = suggested,
        )
    }

    private companion object {
        const val CALC_EPSILON = 1e-6
    }
}
