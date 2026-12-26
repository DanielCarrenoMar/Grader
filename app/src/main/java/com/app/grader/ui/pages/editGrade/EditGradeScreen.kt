package com.app.grader.ui.pages.editGrade

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.grader.R
import com.app.grader.ui.common.localizeDomainError
import com.app.grader.ui.componets.ButtonState
import com.app.grader.ui.componets.DropdownSelectorComp
import com.app.grader.ui.componets.EditScreenInputComp
import com.app.grader.ui.componets.ExternalSourceBadgeComp
import com.app.grader.ui.componets.HeaderBack
import com.app.grader.ui.testing.TestTags
import com.app.grader.ui.theme.AppIcons
import com.app.grader.ui.theme.IconLarge
import com.app.grader.ui.theme.LocalAppColorPalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditGradeScreen(
    semesterId: Int,
    courseId: Int,
    gradeId: Int,
    navigateBack: () -> Unit,
    viewModel: EditGradeViewModel = hiltViewModel(),
) {
    val listState = rememberLazyListState()
    val descriptionBringIntoView = remember { BringIntoViewRequester() }
    var descriptionFocused by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val activity = LocalActivity.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val defaultTypeGrade by viewModel.defaultTypeGrade.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val scaleMismatchSuggestion by viewModel.scaleMismatchSuggestion.collectAsStateWithLifecycle()

    scaleMismatchSuggestion?.let { suggestion ->
        ScaleMismatchDialog(
            suggestedScaleTitle = suggestion.suggestedScale.title,
            onChangeCourseOnly = {
                viewModel.applySuggestedScale(updateAllAndDefault = false) {
                    coroutineScope.launch {
                        val error = viewModel.submitGrade(gradeId, activity)
                        if (error == null && viewModel.scaleMismatchSuggestion.value == null) {
                            navigateBack()
                        } else if (error != null) {
                            snackbarHostState.showSnackbar(localizeDomainError(context, error))
                        }
                    }
                }
            },
            onChangeAllAndDefault = {
                viewModel.applySuggestedScale(updateAllAndDefault = true) {
                    coroutineScope.launch {
                        val error = viewModel.submitGrade(gradeId, activity)
                        if (error == null && viewModel.scaleMismatchSuggestion.value == null) {
                            navigateBack()
                        } else if (error != null) {
                            snackbarHostState.showSnackbar(localizeDomainError(context, error))
                        }
                    }
                }
            },
            onDismiss = { viewModel.dismissScaleMismatchSuggestion() },
        )
    }

    val descriptionItemIndex = remember(defaultTypeGrade?.isDirectPercentage, uiState.subGrades.size) {
        val subGradeItems = if (defaultTypeGrade?.isDirectPercentage != true) uiState.subGrades.size else 0
        subGradeItems + 2
    }

    ImeDescriptionAutoScroller(
        descriptionFocused = descriptionFocused,
        description = uiState.description,
        descriptionItemIndex = descriptionItemIndex,
        listState = listState,
        descriptionBringIntoView = descriptionBringIntoView,
    )

    LaunchedEffect(viewModel) {
        viewModel.setCourseId(courseId, gradeId)
        viewModel.loadGradeFromId(gradeId)
        viewModel.loadSubGradesFromGrade(gradeId)
        viewModel.loadCourseOptionsFromSemester(semesterId, courseId, gradeId)
        viewModel.actDefaultPercentage(courseId, gradeId)
    }

    HeaderBack(
        title = {
            Text(
                text = stringResource(R.string.label_grade),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingItem = {
            ButtonState(
                text = stringResource(if (gradeId == -1) R.string.action_create else R.string.action_save),
                isLoading = isSubmitting,
                modifier = Modifier.widthIn(min = 88.dp, max = 120.dp).testTag(TestTags.EDIT_GRADE_SAVE),
                onClick = {
                    coroutineScope.launch {
                        val error = viewModel.submitGrade(gradeId, activity)
                        if (error == null && viewModel.scaleMismatchSuggestion.value == null) {
                            navigateBack()
                        } else if (error != null) {
                            snackbarHostState.showSnackbar(localizeDomainError(context, error))
                        }
                    }
                }
            )
        },
        snackbarHostState = snackbarHostState,
        navigateBack = navigateBack
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp)
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Spacer(Modifier.height(10.dp))
                val gradeExternalSource = uiState.externalSource
                if (gradeId != -1 && !gradeExternalSource.isNullOrBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        ExternalSourceBadgeComp(externalSource = gradeExternalSource)
                    }
                }
                EditScreenInputComp(
                    modifier = Modifier.testTag(TestTags.EDIT_GRADE_VALUE),
                    enabled = uiState.subGrades.isEmpty(),
                    placeHolderText = stringResource(R.string.edit_grade_placeholder_range, uiState.max),
                    value = uiState.gradeValue,
                    onValueChange = {
                        viewModel.setGrade(it)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    leadingIcon = if (uiState.subGrades.isEmpty()) AppIcons.Star else AppIcons.StarHalf,
                    isError = uiState.fieldErrors.containsKey("grade"),
                    maxLength = 5,
                    suffix = if (defaultTypeGrade?.isDirectPercentage != true) {
                        {
                            IconButton(
                                onClick = { viewModel.addSubGrade() },
                                enabled = !isSubmitting,
                                modifier = Modifier.size(IconLarge).testTag(TestTags.EDIT_GRADE_ADD_SUBGRADE)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Add,
                                    contentDescription = "Grade",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                )
                            }
                        }
                    } else {
                        {
                            Text(
                                text = "%",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(start = 5.dp)
                            )
                        }
                    },
                    maxLines = 1
                )
            }
            if (defaultTypeGrade?.isDirectPercentage != true) itemsIndexed(
                items = uiState.subGrades,
                key = { index, subgrade -> if (subgrade.id > 0) "sub_${subgrade.id}" else "new_$index" },
                contentType = { _, _ -> "subgrade" },
            ) { index, subgrade ->
                val focusRequester = remember { FocusRequester() }

                LaunchedEffect(Unit) {
                    if (index == uiState.subGrades.size - 1) {
                        focusRequester.requestFocus()
                    }
                }

                Column(modifier = Modifier.animateItem().fillMaxWidth()) {
                    val subExternalSource = subgrade.externalSource
                    if (!subExternalSource.isNullOrBlank()) {
                        ExternalSourceBadgeComp(
                            externalSource = subExternalSource,
                            compact = true,
                            modifier = Modifier.padding(start = 5.dp, bottom = 2.dp),
                        )
                    }
                    EditScreenInputComp(
                        modifier = Modifier
                            .height(65.dp)
                            .padding(start = 5.dp)
                            .focusRequester(focusRequester),
                    placeHolderText = stringResource(R.string.edit_grade_placeholder),
                    value = uiState.subGradeTexts.getOrNull(index).orEmpty(),
                    onValueChange = {
                        if (index in viewModel.uiState.value.subGrades.indices) viewModel.setSubGrade(
                            index,
                            it
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    leadingIcon = AppIcons.StarHalf,
                    isError = uiState.fieldErrors.containsKey("subgrade:$index"),
                        maxLength = 5,
                        suffix = {
                            IconButton(
                                onClick = {
                                    if (index in viewModel.uiState.value.subGrades.indices) viewModel.removeSubGrade(
                                        index
                                    )
                                },
                                enabled = !isSubmitting,
                                modifier = Modifier.size(IconLarge)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        },
                        maxLines = 1
                    )
                }
            }

            item {
                DropdownSelectorComp(
                    items = uiState.courses,
                    selectedText = uiState.course.title,
                    leadingIcon = AppIcons.GraduationCap,
                    contentDescription = stringResource(R.string.edit_grade_select_course_cd),
                    itemLabel = { it.title },
                    isItemSelected = { it.id == uiState.course.id },
                    onItemSelected = { option ->
                        viewModel.setCourse(option)
                        viewModel.setCourseId(option.id)
                    }
                )
                EditScreenInputComp(
                    modifier = Modifier.testTag(TestTags.EDIT_GRADE_PERCENTAGE),
                    placeHolderText = viewModel.defaultPercentage.toString()
                        .removeSuffix(".0"),
                    value = uiState.percentage,
                    onValueChange = { viewModel.setPercentage(it) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    leadingIcon = AppIcons.Weight,
                    isError = uiState.fieldErrors.containsKey("percentage"),
                    suffix = {
                        Text(
                            text = "%",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = 5.dp)
                        )
                    },
                    maxLength = 6,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(30.dp))
                HorizontalDivider(modifier = Modifier.alpha(0.5f))
                EditScreenInputComp(
                    modifier = Modifier.testTag(TestTags.EDIT_GRADE_TITLE),
                    placeHolderText = stringResource(R.string.edit_grade_title_placeholder),
                    value = uiState.title,
                    onValueChange = {
                        viewModel.setTitle(it)
                    },
                    keyboardOptions = KeyboardOptions.Default.copy(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    leadingIcon = AppIcons.Bookmark,
                    maxLength = 50,
                    maxLines = 1
                )
            }
            item {
                EditScreenInputComp(
                    modifier = Modifier
                        .bringIntoViewRequester(descriptionBringIntoView)
                        .onFocusEvent { focusState ->
                            descriptionFocused = focusState.isFocused
                        },
                    placeHolderText = stringResource(R.string.edit_grade_description_placeholder),
                    value = uiState.description,
                    onValueChange = {
                        viewModel.setDescription(it)
                    },
                    keyboardOptions = KeyboardOptions.Default.copy(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    leadingIcon = AppIcons.AlignStart,
                )
            }
        }
    }
}

@Composable
private fun ImeDescriptionAutoScroller(
    descriptionFocused: Boolean,
    description: String,
    descriptionItemIndex: Int,
    listState: LazyListState,
    descriptionBringIntoView: BringIntoViewRequester,
) {
    if (!descriptionFocused) return
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    LaunchedEffect(description, descriptionItemIndex, imeBottomPx) {
        listState.scrollToItem(descriptionItemIndex)
        descriptionBringIntoView.bringIntoView()
    }
}

@Composable
private fun ScaleMismatchDialog(
    suggestedScaleTitle: String,
    onChangeCourseOnly: () -> Unit,
    onChangeAllAndDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.edit_grade_scale_mismatch_title, suggestedScaleTitle),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onChangeCourseOnly,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        contentColor = androidx.compose.ui.graphics.Color.White,
                    ),
                ) {
                    Text(stringResource(R.string.edit_grade_scale_mismatch_course_only))
                }
                Button(
                    onClick = onChangeAllAndDefault,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        contentColor = androidx.compose.ui.graphics.Color.White,
                    ),
                ) {
                    Text(stringResource(R.string.edit_grade_scale_mismatch_all))
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = androidx.compose.ui.graphics.Color.White,
                    ),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        },
    )
}