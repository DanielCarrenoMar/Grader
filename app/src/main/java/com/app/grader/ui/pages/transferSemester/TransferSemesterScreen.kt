package com.app.grader.ui.pages.transferSemester

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.app.grader.R
import com.app.grader.domain.types.cardTypeFromCourse
import com.app.grader.ui.componets.ButtonState
import com.app.grader.ui.componets.EditScreenInputComp
import com.app.grader.ui.componets.HeaderBack
import com.app.grader.ui.componets.TitleIcon
import com.app.grader.ui.componets.card.CourseCard
import com.app.grader.ui.testing.TestTags
import com.app.grader.ui.theme.AppIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferSemesterScreen(
    navigateBack: () -> Unit,
    viewModel: TransferSemesterViewModel = hiltViewModel(),
    ) {
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.CREATED) {
            viewModel.getCoursesFromSemester(null)
        }
    }

    HeaderBack(
        title = {
            Text(
                text = stringResource(R.string.label_record),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingItem = {
            ButtonState(
                text = stringResource(R.string.action_save),
                isLoading = viewModel.isTransferring.value || viewModel.isSaving.value,
                modifier = Modifier.widthIn(min = 88.dp, max = 120.dp).testTag(TestTags.TRANSFER_SEMESTER_CONFIRM),
                onClick = {
                    // Await transfer completion before navigating back.
                    viewModel.transferCoursesToNewSemester(
                        onComplete = { navigateBack() }
                    )
                }
            )
        },
        navigateBack = navigateBack
    ) { innerPadding ->
        LazyColumn (
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
        ) {
            item {
                Spacer(Modifier.height(10.dp))
                EditScreenInputComp(
                    modifier = Modifier.testTag(TestTags.TRANSFER_SEMESTER_TITLE),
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
                    maxLength = 50
                )
                Spacer(Modifier.height(40.dp))
                Row (
                    modifier = Modifier
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ){
                    TitleIcon(
                        iconName = "star",
                        iconId = R.drawable.star
                    ) {
                        Text(text = stringResource(R.string.transfer_courses_heading), style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(Modifier.height(25.dp))
            }

            items(viewModel.courses.value, key = { it.id }) { course ->
                val courseCardType = cardTypeFromCourse(course)
                CourseCard(
                    course,
                    appConfigRepository = viewModel.appConfigRepository,
                    type = courseCardType
                )
            }
        }
    }
}