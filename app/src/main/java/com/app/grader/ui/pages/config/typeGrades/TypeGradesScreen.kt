package com.app.grader.ui.pages.config.typeGrades

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.app.grader.R
import com.app.grader.domain.model.TypeGradeModel
import com.app.grader.domain.types.GradeValue
import com.app.grader.ui.common.localizeDomainError
import com.app.grader.ui.componets.DeleteConfirmationComp
import com.app.grader.ui.componets.FloatingMenuComp
import com.app.grader.ui.componets.FloatingMenuCompItem
import com.app.grader.ui.componets.HeaderBack
import com.app.grader.ui.componets.SwipeBackContainer
import com.app.grader.ui.componets.TitleIcon
import com.app.grader.ui.componets.card.CardContainer
import com.app.grader.ui.theme.AppIcons
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TypeGradesScreen(
    navigateBack: () -> Unit,
    navigateToEditTypeGrade: (Int) -> Unit,
    viewModel: TypeGradesViewModel = hiltViewModel(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var pendingDelete by remember { mutableStateOf<TypeGradeModel?>(null) }

    LaunchedEffect(viewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.loadTypeGrades()
        }
    }

    pendingDelete?.let { target ->
        DeleteConfirmationComp(
            onConfirm = {
                viewModel.deleteTypeGrade(
                    typeGrade = target,
                    onSuccess = { pendingDelete = null },
                    onError = { message ->
                        pendingDelete = null
                        coroutineScope.launch { snackbarHostState.showSnackbar(localizeDomainError(context, message)) }
                    },
                )
            },
            onDismiss = { pendingDelete = null },
            description = stringResource(R.string.type_grades_delete_confirm, target.title),
            enabled = !viewModel.isDeleting.value,
        )
    }

    val selectedTypeGrade = viewModel.selectedTypeGrade

    SwipeBackContainer(
        enabled = pendingDelete == null,
        onNavigateBack = navigateBack,
    ) {
        HeaderBack(
            snackbarHostState = snackbarHostState,
            title = {
                Text(
                    text = stringResource(R.string.type_grades_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigateBack = navigateBack,
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 15.dp),
                ) {
                    Spacer(modifier = Modifier.height(6.dp))
                    if (selectedTypeGrade != null) {
                        SelectedTypeGradeCard(
                            typeGrade = selectedTypeGrade,
                            onDeleteClick = if (!selectedTypeGrade.isFromSystem) {
                                { pendingDelete = selectedTypeGrade }
                            } else {
                                null
                            },
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                    CardContainer(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = 16.dp),
                    ) { cardInnerPadding ->
                        Column(
                            modifier = Modifier
                                .padding(cardInnerPadding)
                                .fillMaxHeight(),
                        ) {
                            TitleIcon(
                                iconName = stringResource(R.string.type_grades_title),
                                icon = AppIcons.ListFilled,
                            ) {
                                Text(
                                    text = stringResource(R.string.type_grades_default_header),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(
                                    items = viewModel.typeGradeList.value,
                                    key = { it.id },
                                ) { typeGrade ->
                                    val isSelected = typeGrade.id == viewModel.defaultTypeGradeId.intValue
                                    TypeGradeSelectableCard(
                                        title = typeGrade.title,
                                        isSelected = isSelected,
                                        onClick = {
                                            if (isSelected) {
                                                if (!typeGrade.isFromSystem) {
                                                    navigateToEditTypeGrade(typeGrade.id)
                                                }
                                            } else {
                                                viewModel.setDefaultTypeGrade(typeGrade.id)
                                            }
                                        },
                                    )
                                }
                                item { Spacer(modifier = Modifier.height(80.dp)) }
                            }
                        }
                    }
                }
            }
            FloatingMenuComp(
                listOf(
                    FloatingMenuCompItem(
                        title = stringResource(R.string.type_grades_create_cd),
                        icon = AppIcons.List,
                    ) {
                        navigateToEditTypeGrade(-1)
                    },
                ),
            )
        }
    }
}

@Composable
private fun SelectedTypeGradeCard(
    typeGrade: TypeGradeModel,
    onDeleteClick: (() -> Unit)? = null,
) {
    val minText = typeGrade.minToPass?.let(GradeValue::formatText)
        ?: stringResource(R.string.type_grades_default_min_suffix, GradeValue.formatText(typeGrade.max / 2.0))

    CardContainer { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TitleIcon(
                iconName = typeGrade.title,
                icon = AppIcons.StarFilled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = typeGrade.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (typeGrade.isFromSystem) {
                    Spacer(modifier = Modifier.size(8.dp))
                    ScaleBadge(
                        text = stringResource(R.string.type_grades_system_badge),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (onDeleteClick != null) {
                    Spacer(modifier = Modifier.size(8.dp))
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = AppIcons.Delete,
                            contentDescription = stringResource(R.string.type_grades_delete_cd),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.type_grades_range_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.type_grades_range_value, typeGrade.max),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.type_grades_min_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = minText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun TypeGradeSelectableCard(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    }
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = MaterialTheme.shapes.medium,
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.background.copy(alpha = 0.5f)
            },
        ),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = title,
                        tint = if (MaterialTheme.colorScheme.primary.luminance() > 0.5f) {
                            Color.Black
                        } else {
                            Color.White
                        },
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScaleBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
