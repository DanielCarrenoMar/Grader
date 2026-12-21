package com.app.grader.ui.pages.config.themePalette

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.app.grader.R
import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.model.ColorTokenKey
import com.app.grader.ui.componets.ButtonState
import com.app.grader.ui.componets.DeleteConfirmationComp
import com.app.grader.ui.componets.EditScreenInputComp
import com.app.grader.ui.componets.HeaderBack
import com.app.grader.ui.componets.MenuAction
import com.app.grader.ui.componets.SwipeBackContainer
import com.app.grader.ui.componets.TitleIcon
import com.app.grader.ui.componets.card.CardContainer
import com.app.grader.ui.theme.AppIcons
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditThemePaletteScreen(
    paletteId: Int,
    navigateBack: () -> Unit,
    viewModel: EditThemePaletteViewModel = hiltViewModel(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val draftPalette = viewModel.draftPalette.value
    var editingToken by remember { mutableStateOf<ColorTokenKey?>(null) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val emptyTitleError = stringResource(R.string.palette_error_name_required)

    LaunchedEffect(paletteId) {
        viewModel.loadPalette(paletteId)
    }

    editingToken?.let { tokenKey ->
        val originalArgb = remember(tokenKey) { draftPalette.getToken(tokenKey) }
        ColorPickerBottomSheet(
            tokenName = tokenKey.tokenName,
            initialArgb = originalArgb,
            defaultArgb = AppColorPalette.default(isDark = draftPalette.isDark).getToken(tokenKey),
            onColorChange = { liveArgb ->
                viewModel.updateToken(tokenKey, liveArgb)
            },
            onDismiss = {
                viewModel.updateToken(tokenKey, originalArgb)
                editingToken = null
            },
            onConfirm = { newArgb ->
                viewModel.updateToken(tokenKey, newArgb)
                editingToken = null
            },
        )
    }

    if (showDeleteConfirmation && !draftPalette.isFromSystem) {
        DeleteConfirmationComp(
            onConfirm = {
                viewModel.deletePalette(onSuccess = {
                    showDeleteConfirmation = false
                    navigateBack()
                })
            },
            onDismiss = { showDeleteConfirmation = false },
            description = stringResource(R.string.palette_delete_confirm, draftPalette.title),
            enabled = !viewModel.isDeleting.value,
        )
    }

    val tokenKeys = remember { ColorTokenKey.entries.toList() }
    val actions = if (paletteId != -1 && !draftPalette.isFromSystem) {
        listOf(
            MenuAction(
                label = stringResource(R.string.action_delete),
                onClick = { showDeleteConfirmation = true },
            ),
        )
    } else {
        emptyList()
    }

    SwipeBackContainer(
        enabled = editingToken == null && !showDeleteConfirmation,
        onNavigateBack = navigateBack,
    ) {
        HeaderBack(
            snackbarHostState = snackbarHostState,
            title = {
                Text(
                    text = stringResource(
                        if (paletteId == -1) R.string.palette_new_title else R.string.palette_edit_title,
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            actions = actions,
            leadingItem = {
                ButtonState(
                    text = stringResource(if (paletteId == -1) R.string.action_create else R.string.action_save),
                    isLoading = viewModel.isSaving.value,
                    modifier = Modifier.widthIn(min = 88.dp, max = 120.dp),
                    onClick = {
                        viewModel.saveOrUpdate(
                            paletteId = paletteId,
                            onSuccess = navigateBack,
                            onEmptyTitle = {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(emptyTitleError)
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
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
                    .padding(horizontal = 15.dp),
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                PalettePreviewCard(palette = draftPalette)
                Spacer(modifier = Modifier.height(20.dp))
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
                            iconName = stringResource(R.string.palette_token_editor_title),
                            icon = AppIcons.EditFilled,
                        ) {
                            Text(
                                text = stringResource(R.string.palette_token_editor_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item {
                                EditScreenInputComp(
                                    placeHolderText = stringResource(R.string.palette_name_placeholder),
                                    value = draftPalette.title,
                                    onValueChange = viewModel::setTitle,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                    leadingIcon = AppIcons.Bookmark,
                                    isError = viewModel.titleError.value,
                                    maxLength = 40,
                                    maxLines = 1,
                                )
                            }
                            item {
                                PaletteTypeSelector(
                                    isDark = draftPalette.isDark,
                                    onSelect = viewModel::setIsDark,
                                )
                            }
                            items(tokenKeys.size, key = { tokenKeys[it].name }) { index ->
                                val key = tokenKeys[index]
                                TokenColorRow(
                                    key = key,
                                    argb = draftPalette.getToken(key),
                                    onClick = { editingToken = key },
                                )
                                if (index < tokenKeys.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                            }
                            item { Spacer(modifier = Modifier.height(12.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteTypeSelector(
    isDark: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.palette_type_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PaletteTypeCircleOption(
                label = stringResource(R.string.palette_type_light),
                isSelected = !isDark,
                circleColor = Color(0xFFF5F7FB),
                iconColor = Color(0xFF17181C),
                icon = AppIcons.Sun,
                onClick = { onSelect(false) },
            )
            PaletteTypeCircleOption(
                label = stringResource(R.string.palette_type_dark),
                isSelected = isDark,
                circleColor = Color(0xFF1B1B1D),
                iconColor = Color.White,
                icon = AppIcons.Moon,
                onClick = { onSelect(true) },
            )
        }
    }
}

@Composable
private fun PaletteTypeCircleOption(
    label: String,
    isSelected: Boolean,
    circleColor: Color,
    iconColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(circleColor)
                .border(
                    width = if (isSelected) 3.dp else 1.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                    },
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onBackground
            },
        )
    }
}

@Composable
private fun TokenColorRow(
    key: ColorTokenKey,
    argb: Long,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                        shape = CircleShape,
                    ),
            )
            Text(
                text = key.tokenName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Text(
            text = AppColorPalette.formatHex(argb),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
