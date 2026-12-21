package com.app.grader.ui.componets.chart

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.grader.R
import com.app.grader.domain.types.GradeValue
import com.app.grader.ui.theme.AppIcons
import kotlin.math.abs

data class ChartDetailPoint(
    val value: Double,
    val displayLabel: String,
    val primaryLabel: String,
    val secondaryLabel: String,
)

data class ChartVariationHighlight(
    val fromIndex: Int,
    val toIndex: Int,
    val delta: Double,
    val point: ChartDetailPoint,
)

data class ChartDetailAnalysis(
    val largestDrop: ChartVariationHighlight?,
    val largestRise: ChartVariationHighlight?,
    val significantPointIndices: Set<Int>,
)

fun analyzeChartPoints(points: List<ChartDetailPoint>): ChartDetailAnalysis {
    if (points.size < 2) {
        return ChartDetailAnalysis(
            largestDrop = null,
            largestRise = null,
            significantPointIndices = if (points.size == 1) setOf(0) else emptySet(),
        )
    }

    val minVal = points.minOf { it.value }
    val maxVal = points.maxOf { it.value }
    val range = maxVal - minVal
    val significantThreshold = (range * 0.18).coerceAtLeast(0.01)

    var largestDrop: ChartVariationHighlight? = null
    var largestRise: ChartVariationHighlight? = null
    val significantIndices = mutableSetOf<Int>()

    for (i in 1 until points.size) {
        val delta = points[i].value - points[i - 1].value
        if (delta < 0.0 && (largestDrop == null || delta < largestDrop.delta)) {
            largestDrop = ChartVariationHighlight(
                fromIndex = i - 1,
                toIndex = i,
                delta = delta,
                point = points[i],
            )
        }
        if (delta > 0.0 && (largestRise == null || delta > largestRise.delta)) {
            largestRise = ChartVariationHighlight(
                fromIndex = i - 1,
                toIndex = i,
                delta = delta,
                point = points[i],
            )
        }
        if (abs(delta) >= significantThreshold) {
            significantIndices.add(i)
        }
    }

    largestDrop?.let { significantIndices.add(it.toIndex) }
    largestRise?.let { significantIndices.add(it.toIndex) }

    return ChartDetailAnalysis(
        largestDrop = largestDrop,
        largestRise = largestRise,
        significantPointIndices = significantIndices,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LineChartDetailBottomSheet(
    title: String,
    points: List<ChartDetailPoint>,
    onDismiss: () -> Unit,
    deltaSuffix: String = "",
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val analysis = remember(points) { analyzeChartPoints(points) }

    val riseColor = MaterialTheme.colorScheme.tertiary
    val dropColor = MaterialTheme.colorScheme.error
    val lineColor = MaterialTheme.colorScheme.secondary
    val labelColor = MaterialTheme.colorScheme.onSurface
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val labelStyle = MaterialTheme.typography.bodySmall.copy(
        fontWeight = FontWeight.SemiBold,
        color = labelColor,
    )
    val textMeasurer = rememberTextMeasurer()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (points.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.chart_not_enough_grades),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                }
            } else {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .drawWithCache {
                            if (size.width <= 0f || size.height <= 0f) {
                                return@drawWithCache onDrawBehind {}
                            }

                            val horizontalPadding = 24.dp.toPx()
                            val topPadding = 26.dp.toPx()
                            val bottomPadding = 26.dp.toPx()
                            val pointRadiusPx = 4.5.dp.toPx()
                            val highlightRadiusPx = 7.dp.toPx()
                            val highlightHaloRadiusPx = highlightRadiusPx + 4.dp.toPx()
                            val lineWidthPx = 2.5.dp.toPx()
                            val gridStrokeWidthPx = 1.dp.toPx()

                            val chartWidth = (size.width - horizontalPadding * 2f).coerceAtLeast(0f)
                            val chartHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(0f)
                            val bottomY = size.height - bottomPadding

                            val minVal = points.minOf { it.value }
                            val maxVal = points.maxOf { it.value }
                            val range = maxVal - minVal

                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            val gridYs = floatArrayOf(
                                topPadding,
                                topPadding + 0.5f * chartHeight,
                                topPadding + chartHeight,
                            )

                            val offsets = points.mapIndexed { index, pt ->
                                val x = if (points.size == 1) {
                                    size.width / 2f
                                } else {
                                    horizontalPadding + (index.toFloat() / (points.size - 1).toFloat()) * chartWidth
                                }
                                val normalizedY = if (range > 0.0) {
                                    ((pt.value - minVal) / range).toFloat()
                                } else {
                                    0.5f
                                }
                                val y = topPadding + (1f - normalizedY) * chartHeight
                                Offset(x, y)
                            }

                            val lineStroke = Stroke(
                                width = lineWidthPx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            )
                            val highlightStroke = Stroke(
                                width = 4.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            )

                            var linePath: Path? = null
                            var areaPath: Path? = null
                            var areaBrush: Brush? = null
                            var risePath: Path? = null
                            var dropPath: Path? = null

                            if (offsets.size > 1) {
                                val builtLinePath = Path().apply {
                                    moveTo(offsets.first().x, offsets.first().y)
                                    for (i in 0 until offsets.lastIndex) {
                                        val current = offsets[i]
                                        val next = offsets[i + 1]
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
                                    lineTo(offsets.last().x, bottomY)
                                    lineTo(offsets.first().x, bottomY)
                                    close()
                                }

                                val topY = offsets.minOf { it.y }
                                areaBrush = Brush.verticalGradient(
                                    colors = listOf(
                                        lineColor.copy(alpha = 0.28f),
                                        Color.Transparent,
                                    ),
                                    startY = topY,
                                    endY = bottomY,
                                )

                                fun buildHighlightSegment(highlight: ChartVariationHighlight): Path {
                                    val from = offsets[highlight.fromIndex]
                                    val to = offsets[highlight.toIndex]
                                    val controlX = (from.x + to.x) / 2f
                                    return Path().apply {
                                        moveTo(from.x, from.y)
                                        cubicTo(
                                            x1 = controlX,
                                            y1 = from.y,
                                            x2 = controlX,
                                            y2 = to.y,
                                            x3 = to.x,
                                            y3 = to.y,
                                        )
                                    }
                                }

                                risePath = analysis.largestRise?.let { buildHighlightSegment(it) }
                                dropPath = analysis.largestDrop?.let { buildHighlightSegment(it) }
                            }

                            val dropIndex = analysis.largestDrop?.toIndex
                            val riseIndex = analysis.largestRise?.toIndex

                            data class MeasuredLabel(
                                val textLayout: TextLayoutResult,
                                val topLeft: Offset,
                            )

                            val canvasWidth = size.width
                            val canvasHeight = size.height
                            val measuredLabels = buildList {
                                offsets.forEachIndexed { index, point ->
                                    if (index in analysis.significantPointIndices) {
                                        val isDrop = index == dropIndex
                                        val isRise = index == riseIndex
                                        val dotColor = when {
                                            isDrop -> dropColor
                                            isRise -> riseColor
                                            else -> lineColor
                                        }
                                        val textLayout = textMeasurer.measure(
                                            text = points[index].displayLabel,
                                            style = labelStyle.copy(
                                                color = if (isDrop || isRise) dotColor else labelColor,
                                            ),
                                        )
                                        val placeBelow = isDrop || (index > 0 && points[index].value < points[index - 1].value && !isRise)
                                        val labelX = (point.x - textLayout.size.width / 2f)
                                            .coerceIn(4.dp.toPx(), (canvasWidth - textLayout.size.width - 4.dp.toPx()).coerceAtLeast(4.dp.toPx()))
                                        val rawY = if (placeBelow) {
                                            point.y + 10.dp.toPx()
                                        } else {
                                            point.y - textLayout.size.height - 10.dp.toPx()
                                        }
                                        val labelY = rawY.coerceIn(
                                            2.dp.toPx(),
                                            (canvasHeight - textLayout.size.height - 2.dp.toPx()).coerceAtLeast(2.dp.toPx()),
                                        )
                                        add(MeasuredLabel(textLayout, Offset(labelX, labelY)))
                                    }
                                }
                            }

                            onDrawBehind {
                                gridYs.forEach { gy ->
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(horizontalPadding, gy),
                                        end = Offset(size.width - horizontalPadding, gy),
                                        strokeWidth = gridStrokeWidthPx,
                                        pathEffect = dashEffect,
                                    )
                                }

                                if (areaPath != null && areaBrush != null && linePath != null) {
                                    drawPath(path = areaPath, brush = areaBrush)
                                    drawPath(path = linePath, color = lineColor, style = lineStroke)
                                    risePath?.let { drawPath(path = it, color = riseColor, style = highlightStroke) }
                                    dropPath?.let { drawPath(path = it, color = dropColor, style = highlightStroke) }
                                }

                                offsets.forEachIndexed { index, point ->
                                    val isDrop = index == dropIndex
                                    val isRise = index == riseIndex
                                    val dotColor = when {
                                        isDrop -> dropColor
                                        isRise -> riseColor
                                        else -> lineColor
                                    }
                                    if (isDrop || isRise) {
                                        drawCircle(
                                            color = dotColor.copy(alpha = 0.24f),
                                            radius = highlightHaloRadiusPx,
                                            center = point,
                                        )
                                        drawCircle(
                                            color = dotColor,
                                            radius = highlightRadiusPx,
                                            center = point,
                                        )
                                    } else {
                                        drawCircle(
                                            color = dotColor,
                                            radius = pointRadiusPx,
                                            center = point,
                                        )
                                    }
                                }

                                measuredLabels.forEach { label ->
                                    drawText(
                                        textLayoutResult = label.textLayout,
                                        topLeft = label.topLeft,
                                    )
                                }
                            }
                        },
                )

                if (analysis.largestRise != null || analysis.largestDrop != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        analysis.largestRise?.let { rise ->
                            HighlightSummaryRow(
                                icon = AppIcons.TrendingUp,
                                accentColor = riseColor,
                                title = stringResource(R.string.chart_largest_rise, GradeValue.formatText(rise.delta), deltaSuffix),
                                value = rise.point.displayLabel,
                                primaryLabel = rise.point.primaryLabel,
                                secondaryLabel = rise.point.secondaryLabel,
                            )
                        }
                        analysis.largestDrop?.let { drop ->
                            HighlightSummaryRow(
                                icon = AppIcons.TrendingDown,
                                accentColor = dropColor,
                                title = stringResource(R.string.chart_largest_drop, GradeValue.formatText(drop.delta), deltaSuffix),
                                value = drop.point.displayLabel,
                                primaryLabel = drop.point.primaryLabel,
                                secondaryLabel = drop.point.secondaryLabel,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HighlightSummaryRow(
    icon: ImageVector,
    accentColor: Color,
    title: String,
    value: String,
    primaryLabel: String,
    secondaryLabel: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(accentColor.copy(alpha = 0.10f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                fontWeight = FontWeight.SemiBold,
            )
            val subtitle = listOf(primaryLabel, secondaryLabel)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = accentColor,
            fontWeight = FontWeight.Bold,
        )
    }
}
