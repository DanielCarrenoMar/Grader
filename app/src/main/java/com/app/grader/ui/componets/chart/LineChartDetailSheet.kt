package com.app.grader.ui.componets.chart

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.grader.R
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.types.GradeValue
import com.app.grader.ui.theme.AppIcons
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot

enum class ChartDetailMode {
    CURRENT_PERIOD,
    ALL_PERIODS,
}

enum class ChartHighlightKind {
    MOST_POSITIVE,
    MOST_NEGATIVE,
    UPPER_OUTLIER,
    LOWER_OUTLIER,
}

data class ChartDetailPoint(
    val value: Double,
    val displayLabel: String,
    val primaryLabel: String,
    val secondaryLabel: String,
    val semesterLabel: String = "",
    val dateLabel: String = "",
    val weightPercentage: Double = 0.0,
    val gradePercentage: Double = 0.0,
    val rawGradeValue: Double? = null,
) {
    val weightedScore: Double
        get() = (gradePercentage / 100.0) * weightPercentage

    val absoluteValue: Double
        get() = (rawGradeValue ?: value) * (weightPercentage / 100.0)
}

data class ChartPointHighlight(
    val index: Int,
    val kind: ChartHighlightKind,
    val point: ChartDetailPoint,
)

data class ChartDetailAnalysis(
    val highlights: List<ChartPointHighlight>,
    val significantPointIndices: Set<Int>,
) {
    val highlightsByIndex: Map<Int, ChartPointHighlight> =
        highlights.associateBy { it.index }
}

fun formatChartDate(date: Date?): String {
    if (date == null) return ""
    return SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(date)
}

fun gradeToChartDetailPoint(
    grade: GradeModel,
    courseTitle: String,
    defaultMaxScale: Double,
    semesterTitle: String = "",
): ChartDetailPoint {
    val pct = grade.getGradePercentage() ?: 0.0
    val scaledValue = if (defaultMaxScale > 0.0) {
        (pct / 100.0) * defaultMaxScale
    } else {
        grade.gradeValue.getValue() ?: pct
    }
    return ChartDetailPoint(
        value = scaledValue,
        displayLabel = GradeValue.formatText(scaledValue),
        primaryLabel = grade.title,
        secondaryLabel = courseTitle,
        semesterLabel = semesterTitle,
        dateLabel = formatChartDate(grade.createdAt),
        weightPercentage = grade.weight.getPercentage(),
        gradePercentage = pct,
        rawGradeValue = scaledValue,
    )
}

private fun percentile(sortedValues: List<Double>, p: Double): Double {
    if (sortedValues.isEmpty()) return 0.0
    if (sortedValues.size == 1) return sortedValues.first()
    val index = p * (sortedValues.size - 1)
    val lower = index.toInt()
    val upper = (lower + 1).coerceAtMost(sortedValues.lastIndex)
    val fraction = index - lower
    return sortedValues[lower] + (sortedValues[upper] - sortedValues[lower]) * fraction
}

fun analyzeChartPoints(
    points: List<ChartDetailPoint>,
    mode: ChartDetailMode = ChartDetailMode.CURRENT_PERIOD,
): ChartDetailAnalysis {
    if (points.isEmpty()) {
        return ChartDetailAnalysis(
            highlights = emptyList(),
            significantPointIndices = emptySet(),
        )
    }

    return when (mode) {
        ChartDetailMode.CURRENT_PERIOD -> analyzeCurrentPeriodPoints(points)
        ChartDetailMode.ALL_PERIODS -> analyzeAllPeriodsPoints(points)
    }
}

private fun analyzeCurrentPeriodPoints(points: List<ChartDetailPoint>): ChartDetailAnalysis {
    val indexed = points.withIndex().toList()

    val mostPositive = indexed.maxWithOrNull(
        compareBy<IndexedValue<ChartDetailPoint>>(
            { it.value.weightedScore },
            { it.value.value },
            { it.value.weightPercentage },
        )
    )

    val mostNegative = if (indexed.size >= 2 && mostPositive != null) {
        indexed
            .filter { it.index != mostPositive.index }
            .minWithOrNull(
                compareBy<IndexedValue<ChartDetailPoint>>(
                    { it.value.weightedScore },
                    { it.value.value },
                    { -it.value.weightPercentage },
                )
            )
    } else {
        null
    }

    val highlights = buildList {
        mostPositive?.let {
            add(ChartPointHighlight(it.index, ChartHighlightKind.MOST_POSITIVE, it.value))
        }
        mostNegative?.let {
            add(ChartPointHighlight(it.index, ChartHighlightKind.MOST_NEGATIVE, it.value))
        }
    }

    return ChartDetailAnalysis(
        highlights = highlights,
        significantPointIndices = highlights.mapTo(mutableSetOf()) { it.index },
    )
}

private fun analyzeAllPeriodsPoints(points: List<ChartDetailPoint>): ChartDetailAnalysis {
    val indexed = points.withIndex().toList()
    if (points.size == 1) {
        val highlight = ChartPointHighlight(0, ChartHighlightKind.UPPER_OUTLIER, points.first())
        return ChartDetailAnalysis(
            highlights = listOf(highlight),
            significantPointIndices = setOf(0),
        )
    }

    val sortedValues = points.map { it.value }.sorted()
    val p10 = percentile(sortedValues, 0.10)
    val p90 = percentile(sortedValues, 0.90)

    if (p90 <= p10) {
        return ChartDetailAnalysis(
            highlights = emptyList(),
            significantPointIndices = emptySet(),
        )
    }

    val highlights = buildList {
        indexed.forEach { (idx, pt) ->
            when {
                pt.value >= p90 -> add(ChartPointHighlight(idx, ChartHighlightKind.UPPER_OUTLIER, pt))
                pt.value <= p10 -> add(ChartPointHighlight(idx, ChartHighlightKind.LOWER_OUTLIER, pt))
            }
        }
    }

    return ChartDetailAnalysis(
        highlights = highlights,
        significantPointIndices = highlights.mapTo(mutableSetOf()) { it.index },
    )
}

private val ChartHorizontalPadding = 24.dp
private val ChartPointSpacing = 19.dp
private val ChartHeight = 230.dp
private val ChartTopPadding = 26.dp
private val ChartBottomPadding = 26.dp
private val ChartTapRadius = 24.dp

internal fun calculateChartContentWidth(
    pointCount: Int,
    minWidth: Dp,
    pointSpacing: Dp = ChartPointSpacing,
    horizontalPadding: Dp = ChartHorizontalPadding,
): Dp {
    val requiredWidth = if (pointCount <= 1) {
        horizontalPadding * 2
    } else {
        horizontalPadding * 2 + pointSpacing * (pointCount - 1)
    }
    return maxOf(minWidth, requiredWidth)
}

private fun computeChartOffsets(
    points: List<ChartDetailPoint>,
    widthPx: Float,
    heightPx: Float,
    horizontalPaddingPx: Float,
    pointSpacingPx: Float,
    topPaddingPx: Float,
    bottomPaddingPx: Float,
): List<Offset> {
    val chartHeight = (heightPx - topPaddingPx - bottomPaddingPx).coerceAtLeast(0f)
    val minVal = points.minOf { it.value }
    val maxVal = points.maxOf { it.value }
    val range = maxVal - minVal

    return points.mapIndexed { index, pt ->
        val x = if (points.size == 1) {
            widthPx / 2f
        } else {
            horizontalPaddingPx + index * pointSpacingPx
        }
        val normalizedY = if (range > 0.0) {
            ((pt.value - minVal) / range).toFloat()
        } else {
            0.5f
        }
        val y = topPaddingPx + (1f - normalizedY) * chartHeight
        Offset(x, y)
    }
}

@Composable
private fun highlightKindColor(kind: ChartHighlightKind): Color = when (kind) {
    ChartHighlightKind.MOST_POSITIVE,
    ChartHighlightKind.UPPER_OUTLIER -> MaterialTheme.colorScheme.tertiary
    ChartHighlightKind.MOST_NEGATIVE,
    ChartHighlightKind.LOWER_OUTLIER -> MaterialTheme.colorScheme.error
}

private fun highlightKindIcon(kind: ChartHighlightKind): ImageVector = when (kind) {
    ChartHighlightKind.MOST_POSITIVE,
    ChartHighlightKind.UPPER_OUTLIER -> AppIcons.TrendingUp
    ChartHighlightKind.MOST_NEGATIVE,
    ChartHighlightKind.LOWER_OUTLIER -> AppIcons.TrendingDown
}

@Composable
private fun highlightKindTitle(kind: ChartHighlightKind): String = when (kind) {
    ChartHighlightKind.MOST_POSITIVE -> stringResource(R.string.chart_most_positive_title)
    ChartHighlightKind.MOST_NEGATIVE -> stringResource(R.string.chart_most_negative_title)
    ChartHighlightKind.UPPER_OUTLIER -> stringResource(R.string.chart_upper_outlier_title)
    ChartHighlightKind.LOWER_OUTLIER -> stringResource(R.string.chart_lower_outlier_title)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LineChartDetailBottomSheet(
    title: String,
    points: List<ChartDetailPoint>,
    onDismiss: () -> Unit,
    mode: ChartDetailMode = ChartDetailMode.CURRENT_PERIOD,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val analysis = remember(points, mode) { analyzeChartPoints(points, mode) }
    val defaultSelectedIndex = remember(analysis) {
        analysis.highlights
            .firstOrNull {
                it.kind == ChartHighlightKind.MOST_POSITIVE ||
                    it.kind == ChartHighlightKind.UPPER_OUTLIER
            }
            ?.index
            ?: analysis.highlights.firstOrNull()?.index
    }
    var selectedPointIndex by remember(points, mode, defaultSelectedIndex) {
        mutableStateOf(defaultSelectedIndex)
    }

    val lineColor = MaterialTheme.colorScheme.secondary
    val positiveColor = MaterialTheme.colorScheme.tertiary
    val negativeColor = MaterialTheme.colorScheme.error
    val labelColor = MaterialTheme.colorScheme.onSurface
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val labelStyle = MaterialTheme.typography.bodySmall.copy(
        fontWeight = FontWeight.SemiBold,
        color = labelColor,
    )
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    fun colorForKind(kind: ChartHighlightKind): Color = when (kind) {
        ChartHighlightKind.MOST_POSITIVE,
        ChartHighlightKind.UPPER_OUTLIER -> positiveColor
        ChartHighlightKind.MOST_NEGATIVE,
        ChartHighlightKind.LOWER_OUTLIER -> negativeColor
    }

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
            if (points.isNotEmpty() && analysis.highlights.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.chart_tap_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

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
                val horizontalScrollState = rememberScrollState()

                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val contentWidth = calculateChartContentWidth(
                        pointCount = points.size,
                        minWidth = maxWidth,
                        pointSpacing = ChartPointSpacing,
                        horizontalPadding = ChartHorizontalPadding,
                    )
                    val contentWidthPx = with(density) { contentWidth.toPx() }
                    val chartHeightPx = with(density) { ChartHeight.toPx() }
                    val horizontalPaddingPx = with(density) { ChartHorizontalPadding.toPx() }
                    val pointSpacingPx = with(density) { ChartPointSpacing.toPx() }
                    val topPaddingPx = with(density) { ChartTopPadding.toPx() }
                    val bottomPaddingPx = with(density) { ChartBottomPadding.toPx() }
                    val tapRadiusPx = with(density) { ChartTapRadius.toPx() }

                    val offsets = remember(
                        points,
                        contentWidthPx,
                        chartHeightPx,
                        horizontalPaddingPx,
                        pointSpacingPx,
                        topPaddingPx,
                        bottomPaddingPx,
                    ) {
                        computeChartOffsets(
                            points = points,
                            widthPx = contentWidthPx,
                            heightPx = chartHeightPx,
                            horizontalPaddingPx = horizontalPaddingPx,
                            pointSpacingPx = pointSpacingPx,
                            topPaddingPx = topPaddingPx,
                            bottomPaddingPx = bottomPaddingPx,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(horizontalScrollState),
                    ) {
                        Spacer(
                            modifier = Modifier
                                .width(contentWidth)
                                .height(ChartHeight)
                                .pointerInput(offsets, analysis, tapRadiusPx) {
                                    detectTapGestures { tapOffset ->
                                        val hit = analysis.highlightsByIndex.keys
                                            .mapNotNull { idx ->
                                                val ptOffset = offsets.getOrNull(idx) ?: return@mapNotNull null
                                                val dist = hypot(tapOffset.x - ptOffset.x, tapOffset.y - ptOffset.y)
                                                if (dist <= tapRadiusPx) idx to dist else null
                                            }
                                            .minByOrNull { it.second }
                                            ?.first
                                        if (hit != null) {
                                            selectedPointIndex = if (selectedPointIndex == hit) null else hit
                                        }
                                    }
                                }
                                .drawWithCache {
                                    if (size.width <= 0f || size.height <= 0f) {
                                        return@drawWithCache onDrawBehind {}
                                    }

                                    val pointRadiusPx = 4.5.dp.toPx()
                                    val highlightRadiusPx = 7.dp.toPx()
                                    val selectedRadiusPx = 8.5.dp.toPx()
                                    val highlightHaloRadiusPx = highlightRadiusPx + 4.dp.toPx()
                                    val selectedHaloRadiusPx = selectedRadiusPx + 6.dp.toPx()
                                    val selectedRingStrokePx = 2.dp.toPx()
                                    val lineWidthPx = 2.5.dp.toPx()
                                    val gridStrokeWidthPx = 1.dp.toPx()

                                    val chartHeight = (size.height - topPaddingPx - bottomPaddingPx).coerceAtLeast(0f)
                                    val bottomY = size.height - bottomPaddingPx

                                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                                    val gridYs = floatArrayOf(
                                        topPaddingPx,
                                        topPaddingPx + 0.5f * chartHeight,
                                        topPaddingPx + chartHeight,
                                    )

                                    val lineStroke = Stroke(
                                        width = lineWidthPx,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round,
                                    )
                                    val selectedRingStroke = Stroke(width = selectedRingStrokePx)

                                    var linePath: Path? = null
                                    var areaPath: Path? = null
                                    var areaBrush: Brush? = null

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
                                    }

                                    data class MeasuredLabel(
                                        val textLayout: TextLayoutResult,
                                        val topLeft: Offset,
                                    )

                                    val canvasWidth = size.width
                                    val canvasHeight = size.height
                                    val measuredLabels = buildList {
                                        offsets.forEachIndexed { index, point ->
                                            if (index in analysis.significantPointIndices) {
                                                val highlight = analysis.highlightsByIndex[index]
                                                val dotColor = highlight?.let { colorForKind(it.kind) } ?: lineColor
                                                val textLayout = textMeasurer.measure(
                                                    text = points[index].displayLabel,
                                                    style = labelStyle.copy(
                                                        color = if (highlight != null) dotColor else labelColor,
                                                    ),
                                                )
                                                val placeBelow = highlight?.kind == ChartHighlightKind.MOST_NEGATIVE ||
                                                    highlight?.kind == ChartHighlightKind.LOWER_OUTLIER ||
                                                    (highlight == null && index > 0 && points[index].value < points[index - 1].value)
                                                val labelOffsetY = if (index == selectedPointIndex) 14.dp.toPx() else 10.dp.toPx()
                                                val labelX = (point.x - textLayout.size.width / 2f)
                                                    .coerceIn(
                                                        4.dp.toPx(),
                                                        (canvasWidth - textLayout.size.width - 4.dp.toPx()).coerceAtLeast(4.dp.toPx()),
                                                    )
                                                val rawY = if (placeBelow) {
                                                    point.y + labelOffsetY
                                                } else {
                                                    point.y - textLayout.size.height - labelOffsetY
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
                                                start = Offset(horizontalPaddingPx, gy),
                                                end = Offset(size.width - horizontalPaddingPx, gy),
                                                strokeWidth = gridStrokeWidthPx,
                                                pathEffect = dashEffect,
                                            )
                                        }

                                        if (areaPath != null && areaBrush != null && linePath != null) {
                                            drawPath(path = areaPath, brush = areaBrush)
                                            drawPath(path = linePath, color = lineColor, style = lineStroke)
                                        }

                                        offsets.forEachIndexed { index, point ->
                                            val highlight = analysis.highlightsByIndex[index]
                                            val isSelected = index == selectedPointIndex
                                            val dotColor = highlight?.let { colorForKind(it.kind) } ?: lineColor

                                            if (highlight != null) {
                                                drawCircle(
                                                    color = dotColor.copy(alpha = if (isSelected) 0.30f else 0.22f),
                                                    radius = if (isSelected) selectedHaloRadiusPx else highlightHaloRadiusPx,
                                                    center = point,
                                                )
                                                if (isSelected) {
                                                    drawCircle(
                                                        color = dotColor,
                                                        radius = selectedHaloRadiusPx,
                                                        center = point,
                                                        style = selectedRingStroke,
                                                    )
                                                }
                                                drawCircle(
                                                    color = dotColor,
                                                    radius = if (isSelected) selectedRadiusPx else highlightRadiusPx,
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
                    }
                }

                val selectedHighlight = selectedPointIndex?.let { analysis.highlightsByIndex[it] }
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 176.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (selectedHighlight != null) {
                        SelectedPointDetailCard(
                            highlight = selectedHighlight,
                            accentColor = highlightKindColor(selectedHighlight.kind),
                            icon = highlightKindIcon(selectedHighlight.kind),
                            title = highlightKindTitle(selectedHighlight.kind),
                            onClose = { selectedPointIndex = null },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedPointDetailCard(
    highlight: ChartPointHighlight,
    accentColor: Color,
    icon: ImageVector,
    title: String,
    onClose: () -> Unit,
) {
    val point = highlight.point
    val rawGrade = point.rawGradeValue ?: point.value
    val absoluteText = stringResource(
        R.string.chart_detail_absolute_value,
        GradeValue.formatText(point.absoluteValue),
        GradeValue.formatText(rawGrade),
        GradeValue.formatText(point.weightPercentage),
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(accentColor.copy(alpha = 0.10f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = AppIcons.ArrowLeft,
                    contentDescription = stringResource(R.string.chart_detail_close_cd),
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = accentColor,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = point.displayLabel,
                style = MaterialTheme.typography.titleLarge,
                color = accentColor,
                fontWeight = FontWeight.Bold,
            )
        }

        HorizontalDivider(color = accentColor.copy(alpha = 0.2f))

        if (point.semesterLabel.isNotBlank()) {
            DetailMetaRow(
                label = stringResource(R.string.chart_detail_semester_label),
                value = point.semesterLabel,
            )
        }
        if (point.secondaryLabel.isNotBlank()) {
            DetailMetaRow(
                label = stringResource(R.string.chart_detail_course_label),
                value = point.secondaryLabel,
            )
        }
        DetailMetaRow(
            label = stringResource(R.string.chart_detail_absolute_label),
            value = absoluteText,
        )
        if (point.primaryLabel.isNotBlank()) {
            DetailMetaRow(
                label = stringResource(R.string.chart_detail_evaluation_label),
                value = point.primaryLabel,
            )
        }
        if (point.dateLabel.isNotBlank()) {
            DetailMetaRow(
                label = stringResource(R.string.chart_detail_date_label),
                value = point.dateLabel,
            )
        }
    }
}

@Composable
private fun DetailMetaRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
