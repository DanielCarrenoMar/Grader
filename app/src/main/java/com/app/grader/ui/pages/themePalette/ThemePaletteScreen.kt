package com.app.grader.ui.pages.themePalette

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.app.grader.R
import com.app.grader.domain.model.AppColorPalette
import com.app.grader.domain.model.ColorTokenGroup
import com.app.grader.domain.model.ColorTokenKey
import com.app.grader.domain.model.PalettePreset
import com.app.grader.ui.componets.HeaderBack
import com.app.grader.ui.componets.MenuAction
import com.app.grader.ui.theme.AppIcons
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePaletteScreen(
    navigateBack: () -> Unit,
    viewModel: ThemePaletteViewModel = hiltViewModel(),
) {
    val selectedPaletteId = viewModel.selectedPaletteId.value
    val activePalette = viewModel.activePalette
    val editingToken = remember { mutableStateOf<ColorTokenKey?>(null) }

    editingToken.value?.let { tokenKey ->
        ColorTokenPickerDialog(
            tokenName = tokenKey.tokenName,
            initialArgb = activePalette.getToken(tokenKey),
            onDismiss = { editingToken.value = null },
            onConfirm = { newArgb ->
                viewModel.updateCustomToken(tokenKey, newArgb)
                editingToken.value = null
            },
        )
    }

    val tokenGroups = remember { ColorTokenGroup.entries.toList() }

    HeaderBack(
        title = {
            Text(
                text = stringResource(R.string.palette_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        navigateBack = navigateBack,
        actions = listOf(
            MenuAction(
                label = stringResource(R.string.palette_copy_to_custom),
                onClick = { viewModel.copyActiveToCustom() },
            ),
            MenuAction(
                label = stringResource(R.string.palette_reset_custom),
                onClick = { viewModel.resetCustomToDefault() },
            ),
        ),
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                PalettePreviewCard(palette = activePalette)
            }

            item {
                Text(
                    text = stringResource(R.string.palette_presets_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            items(PalettePreset.entries, key = { it.id }) { preset ->
                PresetPaletteCard(
                    title = stringResource(presetDisplayNameRes(preset)),
                    palette = preset.palette,
                    isSelected = selectedPaletteId == preset.id,
                    onClick = { viewModel.selectPreset(preset) },
                )
            }

            item {
                val isCustomSelected = selectedPaletteId == PalettePreset.CUSTOM_ID
                PresetPaletteCard(
                    title = stringResource(R.string.palette_custom_title),
                    palette = viewModel.customPalette.value,
                    isSelected = isCustomSelected,
                    onClick = { viewModel.selectCustomPalette() },
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.palette_token_editor_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.palette_token_editor_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    OutlinedButton(onClick = { viewModel.resetCustomToDefault() }) {
                        Icon(
                            imageVector = AppIcons.Reset,
                            contentDescription = stringResource(R.string.action_reset),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_reset),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }

            items(tokenGroups, key = { it.name }) { group ->
                val keys = remember(group) { ColorTokenKey.entries.filter { it.group == group } }
                TokenGroupCard(
                    groupTitle = stringResource(groupDisplayNameRes(group)),
                    keys = keys,
                    palette = activePalette,
                    onTokenClick = { editingToken.value = it },
                )
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PalettePreviewCard(palette: AppColorPalette) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.palette_preview),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PreviewChip(stringResource(R.string.palette_chip_primary), MaterialTheme.colorScheme.primary)
                PreviewChip(stringResource(R.string.palette_chip_secondary), MaterialTheme.colorScheme.secondary)
                PreviewChip(stringResource(R.string.palette_chip_pass), MaterialTheme.colorScheme.tertiary)
                PreviewChip(stringResource(R.string.palette_chip_warning), Color(palette.warning))
                PreviewChip(stringResource(R.string.palette_chip_error), MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun PreviewChip(label: String, color: Color) {
    val contentColor = if (color.luminance() > 0.5f) Color.Black else Color.White
    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(color)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun PresetPaletteCard(
    title: String,
    palette: AppColorPalette,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 2.dp else 0.dp,
                color = borderColor,
                shape = MaterialTheme.shapes.medium,
            ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        palette.primaryLight,
                        palette.secondary400,
                        palette.successLight,
                        palette.warning,
                        palette.error500,
                        palette.backgroundLight,
                        palette.backgroundDark,
                    ).forEach { argb ->
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                    shape = CircleShape,
                                )
                        )
                    }
                }
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = title,
                        tint = if (MaterialTheme.colorScheme.primary.luminance() > 0.5f) Color.Black else Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TokenGroupCard(
    groupTitle: String,
    keys: List<ColorTokenKey>,
    palette: AppColorPalette,
    onTokenClick: (ColorTokenKey) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = groupTitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            keys.forEachIndexed { index, key ->
                val argb = palette.getToken(key)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onTokenClick(key) }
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
                                )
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
                if (index < keys.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorTokenPickerDialog(
    tokenName: String,
    initialArgb: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    var red by remember(initialArgb) { mutableFloatStateOf(((initialArgb shr 16) and 0xFF).toFloat()) }
    var green by remember(initialArgb) { mutableFloatStateOf(((initialArgb shr 8) and 0xFF).toFloat()) }
    var blue by remember(initialArgb) { mutableFloatStateOf((initialArgb and 0xFF).toFloat()) }

    val currentArgb = (0xFFL shl 24) or
        (red.roundToInt().coerceIn(0, 255).toLong() shl 16) or
        (green.roundToInt().coerceIn(0, 255).toLong() shl 8) or
        blue.roundToInt().coerceIn(0, 255).toLong()

    var hexText by remember(initialArgb) { mutableStateOf(AppColorPalette.formatHex(initialArgb)) }

    val quickSwatches = remember {
        listOf(
            0xFF8B23CCL, 0xFFBB73E6L, 0xFF2750CCL, 0xFF0077B6L,
            0xFF2D6A4FL, 0xFF24AB3DL, 0xFFF2B705L, 0xFFD94F30L,
            0xFFF33E3EL, 0xFFC2185BL, 0xFF17181CL, 0xFFFFFFFFL,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = tokenName,
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(Color(currentArgb))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                            shape = MaterialTheme.shapes.small,
                        )
                )

                OutlinedTextField(
                    value = hexText,
                    onValueChange = { input ->
                        hexText = input.uppercase().take(7)
                        AppColorPalette.parseHexOrNull(hexText)?.let { parsed ->
                            red = ((parsed shr 16) and 0xFF).toFloat()
                            green = ((parsed shr 8) and 0xFF).toFloat()
                            blue = (parsed and 0xFF).toFloat()
                        }
                    },
                    label = { Text(stringResource(R.string.palette_hex_label), style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.labelMedium,
                )

                ChannelSlider(
                    label = "R",
                    value = red,
                    trackColor = Color(0xFFE53935),
                    onValueChange = {
                        red = it
                        val nextArgb = (0xFFL shl 24) or
                            (red.roundToInt().toLong() shl 16) or
                            (green.roundToInt().toLong() shl 8) or
                            blue.roundToInt().toLong()
                        hexText = AppColorPalette.formatHex(nextArgb)
                    },
                )
                ChannelSlider(
                    label = "G",
                    value = green,
                    trackColor = Color(0xFF43A047),
                    onValueChange = {
                        green = it
                        val nextArgb = (0xFFL shl 24) or
                            (red.roundToInt().toLong() shl 16) or
                            (green.roundToInt().toLong() shl 8) or
                            blue.roundToInt().toLong()
                        hexText = AppColorPalette.formatHex(nextArgb)
                    },
                )
                ChannelSlider(
                    label = "B",
                    value = blue,
                    trackColor = Color(0xFF1E88E5),
                    onValueChange = {
                        blue = it
                        val nextArgb = (0xFFL shl 24) or
                            (red.roundToInt().toLong() shl 16) or
                            (green.roundToInt().toLong() shl 8) or
                            blue.roundToInt().toLong()
                        hexText = AppColorPalette.formatHex(nextArgb)
                    },
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickSwatches.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .border(
                                    width = if (swatch == currentArgb) 2.dp else 1.dp,
                                    color = if (swatch == currentArgb) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                                    },
                                    shape = CircleShape,
                                )
                                .clickable {
                                    red = ((swatch shr 16) and 0xFF).toFloat()
                                    green = ((swatch shr 8) and 0xFF).toFloat()
                                    blue = (swatch and 0xFF).toFloat()
                                    hexText = AppColorPalette.formatHex(swatch)
                                }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(currentArgb) }) {
                Text(stringResource(R.string.action_apply), style = MaterialTheme.typography.bodyLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), style = MaterialTheme.typography.bodyLarge)
            }
        },
    )
}

@Composable
private fun ChannelSlider(
    label: String,
    value: Float,
    trackColor: Color,
    onValueChange: (Float) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = "$label ${value.roundToInt()}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(42.dp),
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = trackColor,
                activeTrackColor = trackColor,
            ),
        )
    }
}

private fun presetDisplayNameRes(preset: PalettePreset): Int = when (preset) {
    PalettePreset.DEFAULT -> R.string.palette_preset_default
    PalettePreset.OCEAN -> R.string.palette_preset_ocean
    PalettePreset.FOREST -> R.string.palette_preset_forest
    PalettePreset.SUNSET -> R.string.palette_preset_sunset
    PalettePreset.ROSE -> R.string.palette_preset_rose
    PalettePreset.MONOCHROME -> R.string.palette_preset_monochrome
}

private fun groupDisplayNameRes(group: ColorTokenGroup): Int = when (group) {
    ColorTokenGroup.BRAND -> R.string.palette_group_brand
    ColorTokenGroup.STATES -> R.string.palette_group_states
    ColorTokenGroup.LIGHT_BACKGROUNDS -> R.string.palette_group_light_bg
    ColorTokenGroup.DARK_BACKGROUNDS -> R.string.palette_group_dark_bg
    ColorTokenGroup.SURFACES_AND_SHADOWS -> R.string.palette_group_surfaces
    ColorTokenGroup.NEUTRALS -> R.string.palette_group_neutrals
}
