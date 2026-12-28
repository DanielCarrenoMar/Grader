package com.app.grader.ui.pages.course

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.app.grader.R
import com.app.grader.domain.types.GradeValue
import com.app.grader.ui.componets.DeleteConfirmationComp
import com.app.grader.ui.componets.DrivePullToRefreshBox
import com.app.grader.ui.componets.FloatingMenuComp
import com.app.grader.ui.componets.FloatingMenuCompItem
import com.app.grader.ui.componets.GradeBottomSheet
import com.app.grader.ui.componets.HeaderBack
import com.app.grader.ui.componets.InfoAlertDialogComp
import com.app.grader.ui.componets.MenuAction
import com.app.grader.ui.componets.SwipeBackContainer
import com.app.grader.ui.componets.TitleIcon
import com.app.grader.ui.componets.card.CardContainer
import com.app.grader.ui.componets.card.GradeCardComp
import com.app.grader.ui.componets.chart.CircleAverage
import com.app.grader.ui.testing.TestTags
import com.app.grader.ui.theme.AppIcons
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseScreen(
    courseId: Int,
    navigateBack: () -> Unit,
    navigateToEditCourse: (Int, Int) -> Unit,
    navigateToEditGrade: (Int, Int, Int) -> Unit,
    viewModel: CourseViewModel = hiltViewModel(),
) {
    val sheetState = rememberModalBottomSheetState(true)
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showBottomSheet by remember { mutableStateOf(false) }
    var showDeleteGradeConfirmation by remember { mutableStateOf(false) }
    var showDeleteSelfConfirmation by remember { mutableStateOf(false) }
    var showQuickEditInfoDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.CREATED) {
            viewModel.getGradesFromCourse(courseId)
            viewModel.getCourseFromId(courseId)
            viewModel.calPoints(courseId)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.deactivateCalculationMode()
        }
    }

    if (showDeleteGradeConfirmation) {
        DeleteConfirmationComp(
            {
                viewModel.deleteGradeFromId(
                    viewModel.showGrade.value.id,
                    onComplete = { showDeleteGradeConfirmation = false },
                )
            },
            { showDeleteGradeConfirmation = false },
            stringResource(R.string.delete_confirm_item, viewModel.showGrade.value.title),
            enabled = !viewModel.isDeletingGrade.value,
        )
    }
    if (showDeleteSelfConfirmation) {
        DeleteConfirmationComp(
            {
                viewModel.deactivateCalculationMode()
                viewModel.deleteSelf(navigateBack)
            },
            { showDeleteSelfConfirmation = false },
            stringResource(R.string.delete_confirm_item, viewModel.course.value.title),
            enabled = !viewModel.isDeletingCourse.value,
        )
    }
    if (showQuickEditInfoDialog) {
        InfoAlertDialogComp(
            title = stringResource(R.string.course_quick_edit_title),
            message = stringResource(R.string.course_quick_edit_message),
            onDismiss = { showQuickEditInfoDialog = false }
        )
    }

    BackHandler(enabled = !showBottomSheet && viewModel.isEditingGrade.value) {
        viewModel.cancelQuickEdit()
    }

    val neededGrades = viewModel.neededGradesResult.value
    val isCalculationActive = viewModel.isCalculationModeActive.value
    val showCalculatorButton = neededGrades.canShowCalculator || isCalculationActive
    val isDirectPercentage = viewModel.course.value.typeGradeModel.isDirectPercentage
    val handleNavigateBack: () -> Unit = {
        viewModel.deactivateCalculationMode()
        navigateBack()
    }
    val canSwipeBack = !viewModel.isEditingGrade.value &&
        !showBottomSheet &&
        !showDeleteGradeConfirmation &&
        !showDeleteSelfConfirmation &&
        !showQuickEditInfoDialog

    SwipeBackContainer(
        enabled = canSwipeBack,
        onNavigateBack = handleNavigateBack,
    ) {
        HeaderBack(
            title = {
                Text(
                    text = viewModel.course.value.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            snackbarHostState = snackbarHostState,
            navigateBack = handleNavigateBack,
            actions = listOf(
                MenuAction(stringResource(R.string.action_edit)) {
                    viewModel.deactivateCalculationMode()
                    navigateToEditCourse(-1, courseId)
                },
                MenuAction(stringResource(R.string.action_delete)) { showDeleteSelfConfirmation = true },
            )
        ) { innerPadding ->
        DrivePullToRefreshBox(
            enabled = !viewModel.isEditingGrade.value,
            onRefresh = {
                viewModel.reloadCourse(
                    courseId = courseId,
                    onCourseNotFound = handleNavigateBack,
                )
            },
            snackbarHostState = snackbarHostState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag(TestTags.COURSE_SCREEN)
                .let { baseModifier ->
                    if (viewModel.isEditingGrade.value) {
                        baseModifier.clickable(
                            onClick = { viewModel.cancelQuickEdit() },
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        )
                    } else baseModifier
                },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 15.dp)
            ) {
                InfoCourseCard(
                    viewModel.course.value.average,
                    viewModel.accumulatePoints.value,
                    viewModel.pendingPoints.value,
                    viewModel.course.value.uc,
                    isDirectPercentage,
                )
                Spacer(modifier = Modifier.height(25.dp))
                CardContainer(
                    modifier = Modifier.weight(1f)
                ) { cardInnerPadding ->
                    Column(
                        modifier = Modifier
                            .padding(cardInnerPadding)
                            .fillMaxHeight()
                    ) {
                        TitleIcon(
                            iconName = "book",
                            iconId = R.drawable.book
                        ) {
                            Text(
                                text = stringResource(R.string.nav_grades),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.width(6.dp))
                            if (!viewModel.isEditingGrade.value && viewModel.totalPercentage.value.getPercentage() != 0.0) Text(
                                modifier = Modifier.alpha(if (viewModel.totalPercentage.value.getPercentage() >= 100) 0.4f else 1f),
                                text = viewModel.totalPercentage.value.toString() + "%",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (viewModel.totalPercentage.value.getPercentage() >= 100) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(Modifier.weight(1f))
                            if (viewModel.isEditingGrade.value) {
                                Button(
                                    onClick = { viewModel.acceptQuickEdit() },
                                    enabled = !viewModel.isSavingDraft.value,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    modifier = Modifier.height(36.dp).testTag(TestTags.COURSE_QUICK_EDIT_ACCEPT),
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_save),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            } else {
                                if (showCalculatorButton) {
                                    val density = LocalDensity.current
                                    val gapPx = with(density) { 4.dp.roundToPx() }
                                    val marginPx = with(density) { 12.dp.roundToPx() }
                                    val aboveButtonPositionProvider = remember(gapPx, marginPx) {
                                        object : PopupPositionProvider {
                                            override fun calculatePosition(
                                                anchorBounds: IntRect,
                                                windowSize: IntSize,
                                                layoutDirection: LayoutDirection,
                                                popupContentSize: IntSize,
                                            ): IntOffset {
                                                val x = (anchorBounds.right - popupContentSize.width)
                                                    .coerceIn(marginPx, (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx))
                                                val y = (anchorBounds.top - popupContentSize.height - gapPx)
                                                    .coerceAtLeast(marginPx)
                                                return IntOffset(x, y)
                                            }
                                        }
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { viewModel.toggleCalculationMode() },
                                            modifier = Modifier.testTag(TestTags.COURSE_CALC_TOGGLE),
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Question,
                                                contentDescription = stringResource(R.string.course_needed_grades_cd),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (isCalculationActive) {
                                            Popup(
                                                popupPositionProvider = aboveButtonPositionProvider,
                                                properties = PopupProperties(
                                                    focusable = false,
                                                    dismissOnBackPress = false,
                                                    dismissOnClickOutside = false,
                                                ),
                                            ) {
                                                Surface(
                                                    shape = MaterialTheme.shapes.medium,
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    tonalElevation = 3.dp,
                                                    shadowElevation = 4.dp,
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.course_needed_grades_prompt),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                IconButton(onClick = { showQuickEditInfoDialog = true }) {
                                    Icon(
                                        imageVector = AppIcons.Info,
                                        contentDescription = stringResource(R.string.course_quick_edit_info_cd),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(15.dp))
                        if (viewModel.isLoading.value) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(64.dp),
                                    color = MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                )
                            }
                        } else if (viewModel.grades.value.isEmpty()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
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
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(
                                    items = viewModel.grades.value,
                                    key = { it.id },
                                ) { grade ->
                                    val suggestedGrade = if (isCalculationActive) {
                                        neededGrades.suggestedGrades[grade.id]
                                    } else {
                                        null
                                    }
                                    GradeCardComp(
                                        grade = grade,
                                        onClick = {
                                            viewModel.setShowGrade(grade.id)
                                            showBottomSheet = true
                                        },
                                        onLongClick = {
                                            viewModel.enterQuickEdit(grade.id)
                                        },
                                        isEditing = viewModel.isEditingGrade.value,
                                        onInputValueChange = { newValue ->
                                            viewModel.updateDraftGrade(grade.id, newValue)
                                        },
                                        suggestedGradeValue = suggestedGrade,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showBottomSheet) {
                GradeBottomSheet(
                    onDismissRequest = {
                        showBottomSheet = false
                    },
                    sheetState = sheetState,
                    showGrade = viewModel.showGrade.value,
                    editOnClick = {
                        viewModel.deactivateCalculationMode()
                        navigateToEditGrade(viewModel.course.value.semesterId ?: -1, courseId, viewModel.showGrade.value.id)
                        showBottomSheet = false
                    },
                    deleteOnClick = { showDeleteGradeConfirmation = true; showBottomSheet = false }
                )
            }
        }
        }
        val fullPercentageMsg = stringResource(R.string.course_grades_full_percentage)
        if (!viewModel.isEditingGrade.value) {
            FloatingMenuComp(
                items = listOf(
                    FloatingMenuCompItem(stringResource(R.string.label_grade), AppIcons.Star) {
                        if (viewModel.totalPercentage.value.getPercentage() < 100.0) {
                            viewModel.deactivateCalculationMode()
                            navigateToEditGrade(viewModel.course.value.semesterId ?: -1, courseId, -1)
                        } else coroutineScope.launch {
                            snackbarHostState.showSnackbar(fullPercentageMsg)
                        }
                    },
                ),
                fabTestTag = TestTags.COURSE_ADD_GRADE,
            )
        }
        }
    }
}

@Composable
fun InfoCourseCard(
    average: GradeValue,
    accumulatePoints: Double,
    pendingPoints: Double,
    uc: Int,
    isDirectPercentage: Boolean,
    modifier: Modifier = Modifier,
) {
    CardContainer { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding)
        ) {
            TitleIcon(
                iconName = "chart pie",
                iconId = R.drawable.chart_pie
            ) {
                Text(text = stringResource(R.string.course_average), style = MaterialTheme.typography.labelLarge)
            }
            Row(
                modifier = Modifier
                    .padding(horizontal = 0.dp, vertical = 10.dp)
            ) {
                CircleAverage(average, accumulatePoints, pendingPoints)
                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                    ) {
                        AnimatedPointsSummary(
                            accumulatePoints = accumulatePoints,
                            pendingPoints = pendingPoints,
                            isDirectPercentage = isDirectPercentage,
                            modifier = Modifier
                                .weight(1f)
                                .align(Alignment.CenterVertically),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$uc",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.label_weight),
                            modifier = Modifier
                                .padding(start = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedPointsSummary(
    accumulatePoints: Double,
    pendingPoints: Double,
    isDirectPercentage: Boolean,
    modifier: Modifier = Modifier,
) {
    val animatedAccumulatePoints by animateFloatAsState(
        targetValue = accumulatePoints.toFloat(),
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "accumulatePointsAnimation"
    )
    val animatedPendingPoints by animateFloatAsState(
        targetValue = pendingPoints.toFloat(),
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "pendingPointsAnimation"
    )

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = GradeValue.formatText(animatedAccumulatePoints),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.tertiary,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(if (isDirectPercentage) R.string.course_accumulated_pct else R.string.course_accumulated_pts),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = GradeValue.formatText(animatedPendingPoints),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(if (isDirectPercentage) R.string.course_pending_pct else R.string.course_pending_pts),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
