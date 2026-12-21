package com.app.grader.core.lib

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.types.GradeValue
import com.app.grader.ui.theme.LocalAppColorPalette

fun interpolateColors(colors: List<Color>, fraction: Float): Color {
    require(colors.isNotEmpty()) { "Color list must not be empty" }
    require(fraction in 0f..1f) { "Fraction must be between 0 and 1" }

    if (colors.size == 1) return colors.first()

    val position = (fraction * (colors.size - 1)).coerceIn(0f, (colors.size - 1).toFloat())
    val index = position.toInt()
    val localFraction = position - index

    return if (index == colors.size - 1) {
        colors.last()
    } else {
        lerp(colors[index], colors[index + 1], localFraction)
    }
}

fun interpolatedColor(fraction: Float, start: Color, end: Color): Color {
    return lerp(start, end, fraction.coerceIn(0f, 1f))
}

fun getColorForGrade(
    gradeValue: GradeValue,
    palette: AppColorPalette = AppColorPalette.defaultLight(),
): Color {
    if (gradeValue.isBlank()) return Color(palette.onSurfaceColor).copy(alpha = 0.35f)

    val warning = Color(palette.warningColor)
    val error = Color(palette.errorColor)
    val success = Color(palette.successColor)

    return interpolateColors(
        listOf(
            interpolatedColor(0.55f, warning, error),
            warning,
            interpolatedColor(0.20f, success, warning),
            success
        ),
        gradeValue.getGradeRating()
    )
}

@Composable
fun gradeColor(gradeValue: GradeValue): Color {
    return getColorForGrade(gradeValue, LocalAppColorPalette.current)
}
