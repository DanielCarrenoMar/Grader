package com.app.grader.ui.componets.chart

import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.grader.core.lib.getColorForGrade
import com.app.grader.domain.types.GradeValue

@Composable
fun CircleCourse(
    modifier: Modifier = Modifier,
    gradeValue: GradeValue,
    strokeWith: Dp = 5.dp,
    radius: Dp = 40.dp
) {
    if (strokeWith < 0.dp) throw IllegalArgumentException("Stroke width must be positive")
    if (radius < 0.dp) throw IllegalArgumentException("Radius must be positive")
    if (strokeWith > radius) throw IllegalArgumentException("Stroke width must be less than radius")

    val colorOnBase = getColorForGrade(gradeValue)
    val textGrade = when {
        gradeValue.isBlank() -> "--"
        else -> gradeValue.toString()
    }
    val sections = if (gradeValue.isNotBlank()) {
        listOf(
            DonutArcSection(
                amount = (gradeValue.getValue() ?: 0.0).toFloat(),
                color = colorOnBase
            )
        )
    } else {
        listOf(
            DonutArcSection(
                amount = gradeValue.getMax().toFloat(),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
            )
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(radius * 2)
    ) {
        DonutProgressCanvas(
            sections = sections,
            cap = gradeValue.getMax().toFloat(),
            strokeWidth = strokeWith,
            backgroundLineColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(radius * 2),
            startAngleDegrees = 270f,
            animationSpec = spring(),
        )
        Text(
            text = textGrade,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}