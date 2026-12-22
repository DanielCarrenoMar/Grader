package com.app.grader.ui.pages.recordSemester

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.app.grader.R
import com.app.grader.domain.types.CourseCardType
import com.app.grader.domain.types.cardTypeFromCourse
import com.app.grader.ui.componets.FloatingMenuComp
import com.app.grader.ui.componets.FloatingMenuCompItem
import com.app.grader.ui.componets.card.CourseCard
import com.app.grader.ui.componets.DeleteConfirmationComp
import com.app.grader.ui.componets.DrivePullToRefreshBox
import com.app.grader.ui.componets.HeaderBack
import com.app.grader.ui.componets.MenuAction
import com.app.grader.ui.componets.card.InfoSemesterCard
import com.app.grader.ui.theme.AppIcons
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordSemesterScreen(
    semesterId: Int,
    navigateBack: () -> Unit,
    navigateToEditSemester: (Int) -> Unit,
    navigateToCourse: (Int) -> Unit,
    navigateToEditCourse: (Int, Int) -> Unit,
    navigateToEditGrade: (Int, Int, Int) -> Unit,
    viewModel: RecordSemesterViewModel = hiltViewModel()
) {
    val courses by viewModel.courses
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showDeleteSelfConfirmation by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val cannotTransferEmptyMsg = stringResource(R.string.record_cannot_transfer_empty)
    val emptyCurrentFirstMsg = stringResource(R.string.record_empty_current_first)
    val addCourseFirstMsg = stringResource(R.string.home_add_course_first)

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.CREATED) {
            viewModel.getCoursesAndCalTotalAverageFromSemester(semesterId)
            viewModel.getGradeFromSemester(semesterId)
            viewModel.getSemester(semesterId)
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(courses) {
        if (courses.isNotEmpty()) {
            listState.animateScrollToItem(index = 0)
        }
    }

    val sortedCourses = remember(courses) {
        courses.sortedWith(compareBy { course ->
            val typeForSort = cardTypeFromCourse(course)
            when (typeForSort) {
                CourseCardType.Normal -> 1
                CourseCardType.Pass -> 1
                CourseCardType.Finish -> 2
                CourseCardType.Fail -> 3
            }
        })
    }

    if (showDeleteConfirmation) {
        DeleteConfirmationComp(
            {
                viewModel.deleteSelectedCourse(
                    onDeleteAction = {
                        showDeleteConfirmation = false
                        viewModel.getCoursesAndCalTotalAverageFromSemester(semesterId)
                    }
                )
            },
            { showDeleteConfirmation = false },
            stringResource(R.string.delete_confirm_item, viewModel.deleteCourse.value.title),
            enabled = !viewModel.isDeleting.value,
        )
    }
    if (showDeleteSelfConfirmation) {
        DeleteConfirmationComp(
            { viewModel.deleteSelf(navigateBack) },
            { showDeleteSelfConfirmation = false },
            stringResource(R.string.delete_confirm_item, viewModel.semester.value.title),
            enabled = !viewModel.isDeletingSemester.value,
        )
    }
    HeaderBack(
        title = {
            Text(
                text = viewModel.semester.value.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        },
        snackbarHostState = snackbarHostState,
        navigateBack = navigateBack,
        actions = listOf(
            MenuAction(
                label = stringResource(R.string.record_transfer_to_current),
                onClick = {
                    // Guard against duplicate transfer while a transfer is in flight.
                    if (viewModel.isTransferring.value) return@MenuAction
                    if (viewModel.semester.value.size <= 0) coroutineScope.launch {
                        snackbarHostState.showSnackbar(cannotTransferEmptyMsg)
                        return@launch
                    }
                    viewModel.onGetSizeOfActualSemester{ size ->
                        if (size > 0) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(emptyCurrentFirstMsg)
                            }
                            return@onGetSizeOfActualSemester
                        }
                        viewModel.transferSelfToActualSemester(navigateBack)
                    }
                },
                enabled = !viewModel.isTransferring.value,
            ),
            MenuAction(stringResource(R.string.action_edit)) { navigateToEditSemester(semesterId) },
            MenuAction(stringResource(R.string.action_delete)) { showDeleteSelfConfirmation = true },
        ),
        topAppBarColors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.inverseSurface,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            navigationIconContentColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            subtitleContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.primary,
        )
    ) { innerPadding ->
        DrivePullToRefreshBox(
            onRefresh = {
                viewModel.getCoursesAndCalTotalAverageFromSemester(semesterId)
                viewModel.getGradeFromSemester(semesterId)
                viewModel.getSemester(semesterId)
            },
            snackbarHostState = snackbarHostState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.inverseSurface)
                    .padding(horizontal = 15.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                state = listState,
            ) {
            item {
                Spacer(modifier = Modifier.height(10.dp))
                InfoSemesterCard(
                    viewModel.totalAverage.value,
                    viewModel.grades.value,
                    viewModel.totalCourses.intValue,
                    viewModel.totalWeight.intValue,
                    courses = courses,
                )
                Spacer(modifier = Modifier.height(25.dp))
            }
            if (viewModel.isLoading.value) {
                item {
                    CircularProgressIndicator(
                        modifier = Modifier.size(64.dp),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            } else {
                if (sortedCourses.isEmpty()) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.mountain_bg),
                                modifier = Modifier.clip(MaterialTheme.shapes.large),
                                contentDescription = "Empty Courses",
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.home_empty_courses),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                } else {
                    items(sortedCourses, key = { it.id }) { course ->
                        val courseCardType = cardTypeFromCourse(course)
                        CourseCard(
                            course,
                            appConfigRepository = viewModel.appConfigRepository,
                            onClick =  { navigateToCourse(course.id) },
                            onEdit =  { navigateToEditCourse(-1, course.id) },
                            onDelete = {
                                viewModel.selectDeleteCourse(course)
                                showDeleteConfirmation = true
                            },
                            type = courseCardType
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
            item {
                Spacer(Modifier.height(80.dp))
            }
            }
        }
        FloatingMenuComp(
            listOf(
                FloatingMenuCompItem(
                    stringResource(R.string.label_course),
                    AppIcons.GraduationCap
                ) { navigateToEditCourse(semesterId, -1) },
                FloatingMenuCompItem(
                    stringResource(R.string.label_grade),
                    AppIcons.Star
                ) {
                    if (courses.isEmpty()) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(addCourseFirstMsg)
                        }
                    } else {
                        navigateToEditGrade(semesterId, -1, -1)
                    }
                },
            )
        )
    }
}