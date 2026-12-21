package com.app.grader.ui.pages.record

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.app.grader.R
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.model.GradeModel
import com.app.grader.domain.model.SemesterModel
import com.app.grader.domain.types.GradeValue
import com.app.grader.ui.componets.DeleteConfirmationComp
import com.app.grader.ui.componets.FloatingMenuComp
import com.app.grader.ui.componets.FloatingMenuCompItem
import com.app.grader.ui.componets.HeaderMenu
import com.app.grader.ui.componets.TitleIcon
import com.app.grader.ui.componets.card.CardContainer
import com.app.grader.ui.componets.card.CurrentRecordSemesterCard
import com.app.grader.ui.componets.card.RecordSemesterCard
import com.app.grader.ui.componets.chart.ChartDetailPoint
import com.app.grader.ui.componets.chart.LineChartAverage
import com.app.grader.ui.componets.chart.LineChartDetailBottomSheet
import com.app.grader.ui.theme.AppIcons
import kotlinx.coroutines.launch
import java.security.InvalidParameterException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordScreen(
    navigateToHome: () -> Unit,
    navigateToAllGrades: () -> Unit,
    navigateToConfig: () -> Unit,
    navigateToEditSemester: (Int) -> Unit,
    navigateToRecordSemester: (Int) -> Unit,
    navigateToTransferSemester: () -> Unit,
    viewModel: RecordViewModel = hiltViewModel(),
) {
    val showDeleteConfirmation = remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.CREATED) {
            viewModel.getAllSemestersAndCalTotalAverage()
            viewModel.getCurrentSemester()
            viewModel.getAllGradesLessActualSemester()
        }
    }

    if (showDeleteConfirmation.value) {
        DeleteConfirmationComp(
            {
                viewModel.deleteSelectSemester {
                    showDeleteConfirmation.value = false
                    viewModel.getAllSemestersAndCalTotalAverage()
                }
            },
            { showDeleteConfirmation.value = false },
            "¿Realmente desea eliminar ${viewModel.deleteSemester.value.title}?",
            enabled = !viewModel.isDeleting.value,
        )
    }

    HeaderMenu(
        "Registros Académicos",
        navigateToHome,
        navigateToAllGrades,
        null,
        navigateToConfig,
        snackbarHostState = snackbarHostState
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 15.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    InfoRecordCard(
                        viewModel.totalAverage.value,
                        viewModel.grades.value,
                        viewModel.totalWeight.intValue,
                        viewModel.totalCourses.intValue,
                        courses = viewModel.allCourses.value,
                        semesters = viewModel.semesters.value,
                    )
                    Spacer(modifier = Modifier.height(25.dp))
                }
            }

            if (viewModel.isLoading.value) {
                item(
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(64.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            } else {
                item {
                    CurrentRecordSemesterCard(
                        viewModel.currentSemester.value,
                        onClick =  { navigateToHome() },
                        onTransfer =  {
                            try {
                                viewModel.validActualSemesterToTransfer()
                                navigateToTransferSemester()
                            } catch (e: InvalidParameterException) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(e.message ?: "Error desconocido")
                                }
                            }
                        }
                    )
                }
                items(viewModel.semesters.value) { semester ->
                    RecordSemesterCard(
                        semester =  semester,
                        onClick =  { navigateToRecordSemester(semester.id) },
                        transferEnabled = !viewModel.isTransferring.value,
                        onTransfer = {
                            // Guard against duplicate transfer while a transfer is in flight.
                            if (viewModel.isTransferring.value) return@RecordSemesterCard
                            if (semester.size == 0) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("No puedes transferir un registro vacío")
                                }
                                return@RecordSemesterCard
                            } else if (viewModel.currentSemester.value.size != 0) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Debes vaciar el registro actual primero")
                                }
                                return@RecordSemesterCard
                            }
                            viewModel.transferSelfToActualSemester(semester.id)
                        },
                        onEdit =  { navigateToEditSemester(semester.id) },
                        onDelete =  {
                            viewModel.selectDeleteSemester(semester)
                            showDeleteConfirmation.value = true
                        },
                    )
                }
            }
        }

        FloatingMenuComp(
            listOf(
                FloatingMenuCompItem(
                    "Crear nuevo",
                    AppIcons.Star
                ) { navigateToEditSemester(-1) },
                FloatingMenuCompItem(
                    "Guardar semestre actual",
                    AppIcons.GraduationCap
                ) {
                    try {
                        viewModel.validActualSemesterToTransfer()
                        navigateToTransferSemester()
                    } catch (e: InvalidParameterException) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(e.message ?: "Error desconocido")
                        }
                    }
                },
            )
        )
    }
}

@Composable
fun InfoRecordCard(
    average: GradeValue,
    grades: List<GradeModel>,
    totalWeight: Int,
    coursesLength: Int,
    courses: List<CourseModel> = emptyList(),
    semesters: List<SemesterModel> = emptyList(),
) {
    var showChartDetail by remember { mutableStateOf(false) }
    val coursesById = remember(courses) { courses.associateBy { it.id } }
    val semesterTitlesById = remember(semesters) { semesters.associate { it.id to it.title } }
    val detailPoints = remember(grades, coursesById, semesterTitlesById) {
        grades
            .filter { it.gradeValue.isNotBlank() }
            .map { grade ->
                val course = coursesById[grade.courseId]
                val semesterTitle = course?.semesterId?.let { semesterTitlesById[it] }.orEmpty()
                ChartDetailPoint(
                    value = grade.gradeValue.getValue() ?: 0.0,
                    displayLabel = grade.gradeValue.toString(),
                    primaryLabel = course?.title.orEmpty(),
                    secondaryLabel = semesterTitle,
                )
            }
    }

    if (showChartDetail) {
        LineChartDetailBottomSheet(
            title = "Evolución del historial",
            points = detailPoints,
            onDismiss = { showChartDetail = false },
        )
    }

    CardContainer { innerPading ->
        Column(
            modifier = Modifier
                .padding(innerPading)
                .fillMaxWidth()
                .height(200.dp),
        ) {
            TitleIcon(
                iconName = "chart mixed",
                iconId = R.drawable.chart_mixed
            ) {
                Text(text = "Promedio Final", style = MaterialTheme.typography.labelLarge)
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (average.isNotBlank()) average.toString() else "--",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 48.sp,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(enabled = detailPoints.isNotEmpty()) {
                            showChartDetail = true
                        }
                ) {
                    if (grades.isNotEmpty()) {
                        LineChartAverage(
                            gradeSeries = grades.map { it.gradeValue.getValue() ?: 0.0 },
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(0.7f)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "$coursesLength",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (coursesLength == 1) " asignatura" else " asignaturas",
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
                        text = "Peso",
                        modifier = Modifier
                            .padding(start = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}