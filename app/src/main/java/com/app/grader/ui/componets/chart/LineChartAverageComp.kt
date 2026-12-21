package com.app.grader.ui.componets.chart

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun LineChartAverage(gradeSeries: List<Double>, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.secondary

    Spacer(
        modifier = modifier.drawWithCache {
            if (gradeSeries.isEmpty() || size.width <= 0f || size.height <= 0f) {
                return@drawWithCache onDrawBehind {}
            }

            val pointRadiusPx = 4.dp.toPx()
            val lineWidthPx = 2.5.dp.toPx()
            val padding = pointRadiusPx + lineWidthPx

            val chartWidth = (size.width - padding * 2f).coerceAtLeast(0f)
            val chartHeight = (size.height - padding * 2f).coerceAtLeast(0f)
            val bottomY = size.height - padding

            val minVal = gradeSeries.minOrNull() ?: 0.0
            val maxVal = gradeSeries.maxOrNull() ?: 0.0
            val range = maxVal - minVal

            val points = gradeSeries.mapIndexed { index, value ->
                val x = if (gradeSeries.size == 1) {
                    size.width / 2f
                } else {
                    padding + (index.toFloat() / (gradeSeries.size - 1).toFloat()) * chartWidth
                }
                val normalizedY = if (range > 0.0) {
                    ((value - minVal) / range).toFloat()
                } else {
                    0.5f
                }
                val y = padding + (1f - normalizedY) * chartHeight
                Offset(x, y)
            }

            var linePath: Path? = null
            var areaPath: Path? = null
            var areaBrush: Brush? = null
            val lineStroke = Stroke(
                width = lineWidthPx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )

            if (points.size > 1) {
                val builtLinePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val current = points[i]
                        val next = points[i + 1]
                        val controlX = (current.x + next.x) / 2f
                        cubicTo(
                            x1 = controlX,
                            y1 = current.y,
                            x2 = controlX,
                            y2 = next.y,
                            x3 = next.x,
                            y3 = next.y,
                        )
                    }
                }
                linePath = builtLinePath

                areaPath = Path().apply {
                    addPath(builtLinePath)
                    lineTo(points.last().x, bottomY)
                    lineTo(points.first().x, bottomY)
                    close()
                }

                val topY = points.minOf { it.y }
                areaBrush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.4f),
                        Color.Transparent,
                    ),
                    startY = topY,
                    endY = bottomY,
                )
            }

            onDrawBehind {
                if (areaPath != null && areaBrush != null && linePath != null) {
                    drawPath(path = areaPath, brush = areaBrush)
                    drawPath(path = linePath, color = lineColor, style = lineStroke)
                }

                points.forEach { point ->
                    drawCircle(
                        color = lineColor,
                        radius = pointRadiusPx,
                        center = point,
                    )
                }
            }
        }
    )
}
