package com.app.grader.ui.pages.initialConfig

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.app.grader.R
import com.app.grader.ui.componets.EditScreenInputComp
import com.app.grader.ui.componets.card.SwitchCardComp
import com.app.grader.ui.pages.config.SelectorCard
import com.app.grader.ui.pages.config.SelectorItem
import com.app.grader.ui.testing.TestTags
import com.app.grader.ui.theme.AppIcons
import kotlinx.coroutines.launch

private const val TOTAL_PAGES = 5

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InitialConfigScreen(
    onComplete: () -> Unit,
    viewModel: InitialConfigViewModel = hiltViewModel(),
) {
    val pagerState = rememberPagerState(pageCount = { TOTAL_PAGES })
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag(TestTags.INITIAL_CONFIG_SCREEN)
            .background(MaterialTheme.colorScheme.surface)
            .systemBarsPadding()
    ) {
        LinearProgressIndicator(
            progress = { (pagerState.currentPage + 1).toFloat() / TOTAL_PAGES },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )

        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            modifier = Modifier.weight(1f)
        ) { page ->
            when (page) {
                0 -> WelcomePage()
                1 -> TypeGradePage(viewModel)
                2 -> MinToPassPage(viewModel)
                3 -> DirectPercentagePage(viewModel)
                4 -> RoundingPage(viewModel)
            }
        }

        NavigationButtons(
            currentPage = pagerState.currentPage,
            onNext = {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                }
            },
            onPrevious = {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                }
            },
            onSkip = onComplete,
            onFinish = onComplete,
        )
    }
}

@Composable
private fun WelcomePage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = AppIcons.Settings,
            contentDescription = stringResource(R.string.nav_settings),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(80.dp)
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.onboarding_welcome_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Left,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.onboarding_welcome_desc),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Left,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TypeGradePage(viewModel: InitialConfigViewModel) {
    StepPageLayout(
        icon = AppIcons.List,
        title = stringResource(R.string.onboarding_type_grade_title),
        description = stringResource(R.string.onboarding_type_grade_desc),
    ) {
        SelectorCard(
            title = stringResource(R.string.onboarding_type_grade_title),
            items = viewModel.typeGradeList.value.map { SelectorItem(it.title, it.id.toString()) },
            current = viewModel.selectedTypeGradeId.intValue.toString(),
            onSelect = { viewModel.setSelectedTypeGradeId(it.toInt()) },
            contentColor = MaterialTheme.colorScheme.onSurface,
            iconColor = MaterialTheme.colorScheme.onSurface,
            icon = AppIcons.List,
        )
    }
}

@Composable
private fun MinToPassPage(viewModel: InitialConfigViewModel) {

    StepPageLayout(
        icon = AppIcons.Check,
        title = stringResource(R.string.onboarding_min_pass_title),
        description = stringResource(R.string.onboarding_min_pass_desc),
    ) {
        EditScreenInputComp(
            modifier = Modifier.testTag(TestTags.INITIAL_CONFIG_MIN_TO_PASS),
            placeHolderText = stringResource(R.string.edit_type_grade_min_placeholder),
            value = viewModel.minToPassInput.value,
            onValueChange = viewModel::setMinToPass,
            leadingIcon = AppIcons.Check,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            maxLength = 6,
            maxLines = 1,
            isError = viewModel.minToPassError.value,
        )
    }
}

@Composable
private fun DirectPercentagePage(viewModel: InitialConfigViewModel) {
    StepPageLayout(
        icon = AppIcons.Layers,
        title = stringResource(R.string.onboarding_direct_pct_title),
        description = stringResource(R.string.onboarding_direct_pct_desc)
    ) {
        SwitchCardComp(
            checked = viewModel.isDirectPercentage.value,
            onCheckedChange = { viewModel.setDirectPercentage(it) },
            contentColor = MaterialTheme.colorScheme.onSurface,
            iconColor = MaterialTheme.colorScheme.onSurface,
            icon = AppIcons.Layers,
            text = stringResource(R.string.config_direct_percentage),
        )
    }
}

@Composable
private fun RoundingPage(viewModel: InitialConfigViewModel) {
    StepPageLayout(
        icon = AppIcons.Round,
        title = stringResource(R.string.onboarding_rounding_title),
        description = stringResource(R.string.onboarding_rounding_desc),
    ) {
        SwitchCardComp(
            checked = viewModel.isRoundFinalCourseAverage.value,
            onCheckedChange = { viewModel.setRoundFinalCourseAverage(it) },
            contentColor = MaterialTheme.colorScheme.onSurface,
            iconColor = MaterialTheme.colorScheme.onSurface,
            icon = AppIcons.Round,
            text = stringResource(R.string.config_round_average),
        )
    }
}

@Composable
private fun StepPageLayout(
    icon: ImageVector,
    title: String,
    description: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp)
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Left,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Left,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(32.dp))
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            content()
        }
    }
}

@Composable
private fun NavigationButtons(
    currentPage: Int,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
) {
    val isLastPage = currentPage == TOTAL_PAGES - 1
    val isFirstPage = currentPage == 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .animateContentSize(),
    ) {
        Button(
            onClick = when {
                isLastPage -> onFinish
                else -> onNext
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag(TestTags.INITIAL_CONFIG_CONTINUE),
        ) {
            Text(
                text = stringResource(
                    when {
                        isFirstPage -> R.string.onboarding_start
                        isLastPage -> R.string.onboarding_finish
                        else -> R.string.onboarding_next
                    }
                )
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (!isFirstPage) {
                OutlinedButton(onClick = onPrevious) {
                    Text(stringResource(R.string.onboarding_back))
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }

            TextButton(onClick = onSkip) {
                Text(stringResource(R.string.onboarding_skip))
            }
        }
    }
}
