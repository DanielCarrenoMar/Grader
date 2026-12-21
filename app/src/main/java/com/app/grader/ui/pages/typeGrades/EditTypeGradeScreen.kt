package com.app.grader.ui.pages.typeGrades

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.app.grader.R
import com.app.grader.ui.common.localizeDomainError
import com.app.grader.ui.componets.ButtonState
import com.app.grader.ui.componets.EditScreenInputComp
import com.app.grader.ui.componets.HeaderBack
import com.app.grader.ui.componets.InfoAlertDialogComp
import com.app.grader.ui.theme.AppIcons
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTypeGradeScreen(
    typeGradeId: Int,
    navigateBack: () -> Unit,
    viewModel: EditTypeGradeViewModel = hiltViewModel(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    var showMinToPassInfoDialog by remember { mutableStateOf(false) }

    LaunchedEffect(typeGradeId) {
        viewModel.loadTypeGrade(typeGradeId)
    }

    if (showMinToPassInfoDialog) {
        InfoAlertDialogComp(
            title = stringResource(R.string.edit_type_grade_min_info_title),
            message = stringResource(R.string.edit_type_grade_min_info_message),
            onDismiss = { showMinToPassInfoDialog = false },
        )
    }

    HeaderBack(
        snackbarHostState = snackbarHostState,
        title = {
            Text(
                text = stringResource(if (typeGradeId == -1) R.string.edit_type_grade_new_title else R.string.edit_type_grade_edit_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingItem = {
            ButtonState(
                text = stringResource(if (typeGradeId == -1) R.string.action_create else R.string.action_save),
                isLoading = viewModel.isSaving.value,
                modifier = Modifier.widthIn(min = 88.dp, max = 120.dp),
                onClick = {
                    viewModel.saveOrUpdate(
                        typeGradeId = typeGradeId,
                        onSuccess = navigateBack,
                        onError = { message ->
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(localizeDomainError(context, message))
                            }
                        },
                    )
                },
            )
        },
        navigateBack = navigateBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(10.dp))
            EditScreenInputComp(
                placeHolderText = stringResource(R.string.edit_type_grade_name_placeholder),
                value = viewModel.title.value,
                onValueChange = viewModel::setTitle,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                leadingIcon = AppIcons.Bookmark,
                isError = viewModel.titleError.value,
                maxLength = 40,
                maxLines = 1,
            )
            EditScreenInputComp(
                placeHolderText = stringResource(R.string.edit_type_grade_max_placeholder),
                value = viewModel.maxText.value,
                onValueChange = viewModel::setMaxText,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                leadingIcon = AppIcons.Star,
                isError = viewModel.maxError.value,
                maxLength = 5,
                maxLines = 1,
            )
            EditScreenInputComp(
                placeHolderText = stringResource(R.string.edit_type_grade_min_placeholder),
                value = viewModel.minToPassText.value,
                onValueChange = viewModel::setMinToPassText,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                leadingIcon = AppIcons.Check,
                isError = viewModel.minToPassError.value,
                maxLength = 6,
                maxLines = 1,
                suffix = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showMinToPassInfoDialog = true }) {
                            Icon(
                                imageVector = AppIcons.Info,
                                contentDescription = stringResource(R.string.edit_type_grade_min_info_cd),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
            )
        }
    }
}
