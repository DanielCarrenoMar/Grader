package com.app.grader.ui.pages.editCourse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.app.grader.R
import com.app.grader.ui.common.localizeDomainError
import com.app.grader.ui.componets.ButtonState
import com.app.grader.ui.componets.DropdownSelectorComp
import com.app.grader.ui.componets.EditScreenInputComp
import com.app.grader.ui.componets.ExternalSourceBadgeComp
import com.app.grader.ui.componets.HeaderBack
import com.app.grader.ui.componets.InfoAlertDialogComp
import com.app.grader.ui.testing.TestTags
import com.app.grader.ui.theme.AppIcons
import kotlinx.coroutines.launch
import java.security.InvalidParameterException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCourseScreen(
    semesterId: Int,
    courseId: Int,
    navigateBack: () -> Unit,
    navigateToEditGrade: (Int, Int, Int) -> Unit,
    navigateToTypeGrades: () -> Unit,
    viewModel: EditCourseViewModel = hiltViewModel(),
    ) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showPesoInfoDialog by remember { mutableStateOf(false) }
    LaunchedEffect(viewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.CREATED) {
            viewModel.getCourseFromId(courseId)
        }
    }
    LaunchedEffect(viewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.loadTypeGrades()
        }
    }

    if (showPesoInfoDialog) {
        InfoAlertDialogComp(
            title = stringResource(R.string.label_weight),
            message = stringResource(R.string.edit_course_weight_info),
            onDismiss = { showPesoInfoDialog = false }
        )
    }

    HeaderBack(
        snackbarHostState = snackbarHostState,
        title = {
            Text(
                text = stringResource(R.string.label_course),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingItem = {
            ButtonState(
                text = stringResource(if (courseId == -1) R.string.action_create else R.string.action_save),
                isLoading = viewModel.isSaving.value,
                modifier = Modifier.widthIn(min = 88.dp, max = 120.dp).testTag(TestTags.EDIT_COURSE_SAVE),
                onClick = {
                    try {
                        viewModel.updateOrCreateCourse(
                            semesterId,
                            courseId,
                            onCreate = { newCourseId ->
                                navigateBack()
                                if (semesterId != -1) navigateToEditGrade(semesterId, newCourseId.toInt(), -1)
                            },
                            onUpdate = {
                                navigateBack()
                            }
                        )

                    }catch (e: InvalidParameterException){
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(localizeDomainError(context, e.message))
                        }
                    }
                }
            )
        },
        navigateBack = navigateBack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))
            val externalSource = viewModel.externalSource.value
            if (courseId != -1 && !externalSource.isNullOrBlank()) {
                ExternalSourceBadgeComp(
                    externalSource = externalSource,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .padding(bottom = 8.dp),
                )
            }
            EditScreenInputComp(
                modifier = Modifier.testTag(TestTags.EDIT_COURSE_TITLE),
                placeHolderText = stringResource(R.string.label_untitled),
                value = viewModel.showTitle.value,
                onValueChange = {
                    viewModel.showTitle.value = it
                    viewModel.setTitle(it)
                },
                keyboardOptions = KeyboardOptions.Default.copy(
                    capitalization = KeyboardCapitalization.Sentences
                ),
                leadingIcon = AppIcons.Bookmark,
                maxLength = 50,
                maxLines = 1
            )
            EditScreenInputComp(
                modifier = Modifier.testTag(TestTags.EDIT_COURSE_UC),
                placeHolderText = stringResource(R.string.edit_course_weight_placeholder),
                value = viewModel.showUc.value,
                onValueChange = {
                    viewModel.showUc.value = it
                    viewModel.uc.intValue = it.toIntOrNull() ?: 1
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                leadingIconId = R.drawable.chart_pie,
                suffix = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.label_weight),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(start = 5.dp)
                        )
                        IconButton(onClick = { showPesoInfoDialog = true }) {
                            Icon(
                                imageVector = AppIcons.Info,
                                contentDescription = stringResource(R.string.edit_course_weight_info_cd),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                maxLength = 3,
                maxLines = 1
            )
            val selectedTypeGrade = viewModel.typeGradeList.value.firstOrNull {
                it.id == viewModel.selectedTypeGradeId.intValue
            } ?: viewModel.typeGradeList.value.firstOrNull()
            DropdownSelectorComp(
                items = viewModel.typeGradeList.value,
                selectedText = selectedTypeGrade?.title ?: stringResource(R.string.edit_course_scale_loading),
                label = stringResource(R.string.edit_course_scale_label),
                leadingIcon = AppIcons.List,
                contentDescription = stringResource(R.string.edit_course_scale_cd),
                itemLabel = { it.title },
                isItemSelected = { it.id == selectedTypeGrade?.id },
                enabled = viewModel.typeGradeList.value.isNotEmpty(),
                onItemSelected = { viewModel.setSelectedTypeGradeId(it.id) },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = navigateToTypeGrades) {
                    Text(stringResource(R.string.edit_course_manage_scales))
                }
            }
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}