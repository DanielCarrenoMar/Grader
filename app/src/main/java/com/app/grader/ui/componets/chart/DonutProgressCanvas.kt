package com.app.grader.ui.componets.chart

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

@Immutable
data class DonutArcSection(
    val amount: Float,
    val color: Color,
)

@Composable
fun DonutProgressCanvas(
    sections: List<DonutArcSection>,
    cap: Float,
    strokeWidth: Dp,
    backgroundLineColor: Color,
    modifier: Modifier = Modifier,
    startAngleDegrees: Float = 270f,
    animationSpec: AnimationSpec<Float> = spring(),
) {
    val safeCap = if (cap > 0f) cap else 1f
    val animatedBackgroundColor = animateColorAsState(
        targetValue = backgroundLineColor,
        animationSpec = spring(),
        label = "donutBackgroundColor"
    )

    val animatedAmounts = sections.mapIndexed { index, section ->
        animateFloatAsState(
            targetValue = section.amount.coerceAtLeast(0f),
            animationSpec = animationSpec,
            label = "donutSectionAmount_$index"
        )
    }

    val animatedColors = sections.mapIndexed { index, section ->
        animateColorAsState(
            targetValue = section.color,
            animationSpec = spring(),
            label = "donutSectionColor_$index"
        )
    }

    Canvas(modifier = modifier) {
        if (size.minDimension <= 0f) return@Canvas
        val strokePx = strokeWidth.toPx().coerceAtLeast(0f)
        val inset = strokePx / 2f
        val arcSize = Size(
            width = (size.width - strokePx).coerceAtLeast(0f),
            height = (size.height - strokePx).coerceAtLeast(0f),
        )
        val topLeft = Offset(inset, inset)
        val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Butt)

        drawArc(
            color = animatedBackgroundColor.value,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = strokeStyle,
        )

        var currentAngle = startAngleDegrees
        var remainingSweep = 360f

        for (index in animatedAmounts.indices) {
            if (remainingSweep <= 0f) break
            val sweep = ((animatedAmounts[index].value / safeCap) * 360f).coerceIn(0f, remainingSweep)
            if (sweep > 0f) {
                drawArc(
                    color = animatedColors[index].value,
                    startAngle = currentAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = strokeStyle,
                )
                currentAngle += sweep
                remainingSweep -= sweep
            }
        }
    }
}
