package com.app.grader.ui.componets.card

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.grader.R
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.types.GradeValue
import com.app.grader.ui.componets.TitleIcon
import com.app.grader.ui.componets.chart.ChartDetailMode
import com.app.grader.ui.componets.chart.LineChartAverage
import com.app.grader.ui.componets.chart.LineChartDetailBottomSheet
import com.app.grader.ui.componets.chart.gradeToChartDetailPoint

@Composable
fun InfoSemesterCard(
    average: GradeValue,
    grades: List<GradeModel>,
    coursesLength: Int,
    totalWeight: Int,
    courses: List<CourseModel> = emptyList(),
) {
    var showChartDetail by remember { mutableStateOf(false) }
    val courseTitlesById = remember(courses) { courses.associate { it.id to it.title } }
    val defaultMaxScale = average.getMax()
    val detailPoints = remember(grades, courseTitlesById, defaultMaxScale) {
        grades
            .filter { it.gradeValue.isNotBlank() }
            .reversed()
            .map { grade ->
                gradeToChartDetailPoint(
                    grade = grade,
                    courseTitle = courseTitlesById[grade.courseId].orEmpty(),
                    defaultMaxScale = defaultMaxScale,
                )
            }
    }
    val gradeSeries = remember(detailPoints) { detailPoints.map { it.value } }

    if (showChartDetail) {
        LineChartDetailBottomSheet(
            title = stringResource(R.string.chart_progression_detail_title),
            points = detailPoints,
            mode = ChartDetailMode.CURRENT_PERIOD,
            onDismiss = { showChartDetail = false },
        )
    }

    CardContainer { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxWidth()
                .height(150.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    TitleIcon(
                        iconName = "chart mixed",
                        iconId = R.drawable.chart_mixed
                    ) {
                        Text(text = stringResource(R.string.card_progression), style = MaterialTheme.typography.labelLarge)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(MaterialTheme.shapes.small)
                            .clickable(enabled = gradeSeries.isNotEmpty()) {
                                showChartDetail = true
                            }
                            .padding(vertical = 15.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (gradeSeries.isNotEmpty()) LineChartAverage(
                            gradeSeries,
                            Modifier.fillMaxSize()
                        )
                        else Text(
                            text = stringResource(R.string.card_no_grades),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
                Box(
                    modifier = Modifier.weight(0.9f),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (average.isNotBlank()) average.toString() else "--",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Text(
                            text = stringResource(R.string.card_your_average),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$coursesLength",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = " " + stringResource(if (coursesLength == 1) R.string.label_course_singular else R.string.label_course_plural),
                    modifier = Modifier
                        .padding(start = 2.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "$totalWeight",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.label_weight),
                    modifier = Modifier
                        .padding(start = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}