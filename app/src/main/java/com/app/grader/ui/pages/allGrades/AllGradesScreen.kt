package com.app.grader.ui.pages.allGrades

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.app.grader.R
import com.app.grader.ui.componets.DeleteConfirmationComp
import com.app.grader.ui.componets.GradeBottomSheet
import com.app.grader.ui.componets.HeaderMenu
import com.app.grader.ui.componets.card.CardContainer
import com.app.grader.ui.componets.card.GradeCardComp
import com.app.grader.ui.testing.TestTags
import com.app.grader.ui.theme.IconMedium

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllGradesScreen(
    navigateToHome: () -> Unit,
    navigateToConfig: () -> Unit,
    navigateToRecord: () -> Unit,
    navigateToEditGrade: (Int, Int, Int) -> Unit,
    navigateToCourse: (Int) -> Unit,
    viewModel: AllGradesViewModel = hiltViewModel()
) {
    val sheetState = rememberModalBottomSheetState()
    val showBottomSheet = remember { mutableStateOf(false) }
    val showDeleteConfirmation = remember { mutableStateOf(false) }
    val isGradesEmpty  = remember { mutableStateOf(true) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.CREATED) {
            viewModel.getAllGradesWithCourses()
        }
    }

    if (showDeleteConfirmation.value) {
        DeleteConfirmationComp(
            {
                viewModel.deleteGradeFromId(
                    viewModel.showGrade.value.id,
                    onComplete = { showDeleteConfirmation.value = false },
                )
            },
            { showDeleteConfirmation.value = false },
            stringResource(R.string.delete_confirm_item, viewModel.showGrade.value.title),
            enabled = !viewModel.isDeleting.value,
        )
    }
    HeaderMenu(
        stringResource(R.string.nav_grades),
        navigateToHome,
        null,
        navigateToRecord ,
        navigateToConfig
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag(TestTags.ALL_GRADES_SCREEN)
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp)
        ) {
            if (viewModel.isLoading.value) {
                item {
                    Spacer(Modifier.height(10.dp))
                    Row (
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ){
                        CircularProgressIndicator(
                            modifier = Modifier.size(64.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            } else {

                itemsIndexed(viewModel.courses.value) { index, course ->
                    if (viewModel.grades.value[index].isEmpty()) return@itemsIndexed
                    isGradesEmpty.value = false
                    CardContainer(
                        onClick = {navigateToCourse(course.id)},
                    ){
                        Row (
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.alpha(0.7f).padding(10.dp, 10.dp, 0.dp, 10.dp)
                        ) {
                            Text(
                                text = course.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(9f)
                            )
                            Spacer(Modifier.weight(1f))
                            Icon(
                                painter = painterResource(id = R.drawable.arrow_right),
                                contentDescription = "arrow",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(IconMedium)
                            )
                        }
                    }

                    val gradesForCurrentCourse = viewModel.grades.value[index]
                    gradesForCurrentCourse.forEach { grade ->
                        GradeCardComp(
                            grade = grade,
                            onClick = {
                                viewModel.setShowGrade(grade.id)
                                showBottomSheet.value = true
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
                if (isGradesEmpty.value) {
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
                                contentDescription = "Empty Grades",
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.all_grades_empty),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    }
    if (showBottomSheet.value) {
        GradeBottomSheet(
            onDismissRequest = {
                showBottomSheet.value = false
            },
            sheetState = sheetState,
            showGrade = viewModel.showGrade.value,
            editOnClick = {
                navigateToEditGrade(
                    -1,
                    viewModel.showGrade.value.courseId,
                    viewModel.showGrade.value.id
                ); showBottomSheet.value = false
            },
            deleteOnClick = { showDeleteConfirmation.value = true; showBottomSheet.value = false }
        )
    }
}