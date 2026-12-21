package com.app.grader.ui.pages.config.themePalette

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.app.grader.R
import com.app.grader.domain.model.AppColorPalette
import com.app.grader.ui.componets.DeleteConfirmationComp
import com.app.grader.ui.componets.FloatingMenuComp
import com.app.grader.ui.componets.FloatingMenuCompItem
import com.app.grader.ui.componets.HeaderBack
import com.app.grader.ui.componets.SwipeBackContainer
import com.app.grader.ui.componets.TitleIcon
import com.app.grader.ui.componets.card.CardContainer
import com.app.grader.ui.theme.AppIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePaletteScreen(
    navigateBack: () -> Unit,
    navigateToEditThemePalette: (Int) -> Unit,
    viewModel: ThemePaletteViewModel = hiltViewModel(),
) {
    val palettes = viewModel.palettes.value
    val selectedPaletteId = viewModel.selectedPaletteId.value
    val activePalette = viewModel.activePalette
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    if (showDeleteConfirmation && !activePalette.isFromSystem) {
        DeleteConfirmationComp(
            onConfirm = {
                viewModel.deletePalette(
                    palette = activePalette,
                    onComplete = { showDeleteConfirmation = false },
                )
            },
            onDismiss = { showDeleteConfirmation = false },
            description = stringResource(R.string.palette_delete_confirm, activePalette.title),
            enabled = !viewModel.isDeleting.value,
        )
    }

    SwipeBackContainer(
        enabled = !showDeleteConfirmation,
        onNavigateBack = navigateBack,
    ) {
        HeaderBack(
            title = {
                Text(
                    text = stringResource(R.string.palette_title),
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
                    PalettePreviewCard(
                        palette = activePalette,
                        onDeleteClick = if (!activePalette.isFromSystem) {
                            { showDeleteConfirmation = true }
                        } else {
                            null
                        },
                    )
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
                                iconName = stringResource(R.string.palette_presets_section),
                                icon = AppIcons.LayersFilled,
                            ) {
                                Text(
                                    text = stringResource(R.string.palette_presets_section),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(palettes, key = { it.id }) { palette ->
                                    val isSelected = selectedPaletteId == palette.id
                                    PaletteItemCard(
                                        palette = palette,
                                        isSelected = isSelected,
                                        onClick = {
                                            if (isSelected) {
                                                if (!palette.isFromSystem) {
                                                    navigateToEditThemePalette(palette.id)
                                                }
                                            } else {
                                                viewModel.selectPalette(palette.id)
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
                        title = stringResource(R.string.palette_add_label),
                        icon = AppIcons.Palette,
                    ) {
                        navigateToEditThemePalette(-1)
                    },
                ),
            )
        }
    }
}

@Composable
private fun PaletteItemCard(
    palette: AppColorPalette,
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
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (palette.isDark) AppIcons.Moon else AppIcons.Sun,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = palette.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        palette.primaryColor,
                        palette.secondaryColor,
                        palette.successColor,
                        palette.warningColor,
                        palette.errorColor,
                        palette.backgroundColor,
                        palette.surfaceColor,
                    ).forEach { argb ->
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                    shape = CircleShape,
                                ),
                        )
                    }
                }
            }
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
                        contentDescription = palette.title,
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
