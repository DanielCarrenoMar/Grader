package com.app.grader.ui.componets.chart

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.grader.domain.types.GradeValue

@Composable
fun CircleAverage(
    average: GradeValue,
    accumulatePoints: Double,
    pendingPoints: Double,
    strokeWith: Dp = 7.dp,
    radius: Dp = 40.dp
) {
    val animatedAverage by animateFloatAsState(
        targetValue = (average.getValue() ?: 0.0).toFloat(),
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "averageAnimation"
    )

    val textAverage = when {
        average.isBlank() -> "--"
        else -> GradeValue.formatText(animatedAverage)
    }
    val sections = if (average.isNotBlank()) {
        listOf(
            DonutArcSection(amount = accumulatePoints.toFloat(), color = MaterialTheme.colorScheme.tertiary),
            DonutArcSection(amount = pendingPoints.toFloat(), color = MaterialTheme.colorScheme.secondary),
        )
    } else {
        listOf(
            DonutArcSection(amount = 0f, color = MaterialTheme.colorScheme.tertiary),
            DonutArcSection(amount = 0f, color = MaterialTheme.colorScheme.secondary),
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(radius * 2)
    ) {
        DonutProgressCanvas(
            sections = sections,
            cap = average.getMax().toFloat(),
            strokeWidth = strokeWith,
            backgroundLineColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(radius * 2),
            startAngleDegrees = 270f,
            animationSpec = spring(),
        )
        Text(
            text = textAverage,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}