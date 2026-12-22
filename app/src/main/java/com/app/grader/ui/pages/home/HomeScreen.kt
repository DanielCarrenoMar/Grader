package com.app.grader.ui.pages.home

import android.util.Log
import androidx.compose.foundation.Image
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.app.grader.R
import com.app.grader.domain.types.CourseCardType
import com.app.grader.domain.types.cardTypeFromCourse
import com.app.grader.ui.componets.DeleteConfirmationComp
import com.app.grader.ui.componets.DrivePullToRefreshBox
import com.app.grader.ui.componets.FloatingMenuComp
import com.app.grader.ui.componets.FloatingMenuCompItem
import com.app.grader.ui.componets.HeaderMenu
import com.app.grader.ui.componets.card.CourseCard
import com.app.grader.ui.componets.card.InfoSemesterCard
import com.app.grader.ui.testing.TestTags
import com.app.grader.ui.theme.AppIcons
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navigateToAllGrades: () -> Unit,
    navigateToConfig: () -> Unit,
    navigateToRecord: () -> Unit,
    navigateToCourse: (Int) -> Unit,
    navigateToEditCourse: (Int, Int) -> Unit,
    navigateToEditGrade: (Int, Int, Int) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val courses by viewModel.courses
    val showDeleteConfirmation = remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.CREATED) {
            viewModel.getCoursesAndCalTotalAverageFromSemester(null)
            viewModel.getGradeFromSemester(null)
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

    if (showDeleteConfirmation.value) {
        DeleteConfirmationComp(
            {
                viewModel.deleteSelectedCourse {
                    showDeleteConfirmation.value = false
                    viewModel.getCoursesAndCalTotalAverageFromSemester(null)
                }
            },
            { showDeleteConfirmation.value = false },
            stringResource(R.string.delete_confirm_item, viewModel.deleteCourse.value.title),
            enabled = !viewModel.isDeleting.value,
        )
    }
    HeaderMenu(
        stringResource(R.string.nav_courses),
        null,
        navigateToAllGrades,
        navigateToRecord,
        navigateToConfig,
        snackbarHostState = snackbarHostState
    ) { innerPadding ->
        DrivePullToRefreshBox(
            onRefresh = {
                viewModel.getCoursesAndCalTotalAverageFromSemester(null)
                viewModel.getGradeFromSemester(null)
            },
            snackbarHostState = snackbarHostState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(TestTags.HOME_SCREEN)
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
                        val transitionToken = viewModel.changedCourseStateTokens.value[course.id]
                        CourseCard(
                            course,
                            appConfigRepository = viewModel.appConfigRepository,
                            onClick =  { navigateToCourse(course.id) },
                            onEdit =   { navigateToEditCourse(-1, course.id) },
                            onDelete = {
                                viewModel.selectDeleteCourse(course)
                                showDeleteConfirmation.value = true
                            },
                            type = courseCardType,
                            stateChangeToken = transitionToken,
                            onStateChangeAnimationFinished = {
                                transitionToken?.let { viewModel.consumeCourseTransition(course.id, it) }
                            },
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
        val addCourseFirstMsg = stringResource(R.string.home_add_course_first)
        FloatingMenuComp(
            items = listOf(
                FloatingMenuCompItem(
                    stringResource(R.string.label_course),
                    AppIcons.GraduationCap,
                    testTag = TestTags.HOME_ADD_COURSE,
                ) { navigateToEditCourse(-1, -1) },
                FloatingMenuCompItem(
                    stringResource(R.string.label_grade),
                    AppIcons.Star,
                    testTag = TestTags.HOME_ADD_GRADE,
                ) {
                    if (courses.isEmpty()) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(addCourseFirstMsg)
                        }
                    } else {
                        navigateToEditGrade(-1, -1, -1)
                    }
                },
            ),
            fabTestTag = TestTags.HOME_FAB_ADD,
        )
    }
}
