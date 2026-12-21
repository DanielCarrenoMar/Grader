package com.app.grader.ui.pages.config

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.app.grader.R
import com.app.grader.core.locale.AppLanguage
import com.app.grader.core.locale.AppLocaleManager
import com.app.grader.ui.componets.DropdownSelectorComp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.app.grader.domain.types.ThemeType
import com.app.grader.debug.DebugHelper
import com.app.grader.ui.componets.DeleteConfirmationComp
import com.app.grader.ui.componets.HeaderMenu
import com.app.grader.ui.componets.card.IconCardButton
import com.app.grader.ui.componets.card.SwitchCardComp
import com.app.grader.ui.theme.AppIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen(
    navigateToHome: () -> Unit,
    navigateToAllGrades: () -> Unit,
    navigateToRecord: () -> Unit,
    navigateToTypeGrades: () -> Unit,
    navigateToThemePalette: () -> Unit,
    viewModel: ConfigViewModel = hiltViewModel(),
) {
    val showDeleteConfirmation = remember { mutableStateOf(false) }
    val context = LocalContext.current
    val versionName = context.packageManager.getPackageInfo(context.packageName, 0).versionName
    val isDebugBuild = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.updateConfiguration()
        }
    }

    if (showDeleteConfirmation.value) {
        DeleteConfirmationComp(
            {
                viewModel.deleteAll(
                    onComplete = { showDeleteConfirmation.value = false }
                )
            },
            { showDeleteConfirmation.value = false },
            stringResource(R.string.delete_all_confirm),
            enabled = !viewModel.isDeletingAll.value,
        )
    }

    HeaderMenu(
        stringResource(R.string.nav_settings),
        navigateToHome,
        navigateToAllGrades,
        navigateToRecord,
        null,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(10.dp))
            SelectorCard(
                title = stringResource(R.string.config_theme_title),
                items = listOf(
                    SelectorItem(stringResource(R.string.config_theme_system), ThemeType.SYSTEM_DEFAULT.name),
                    SelectorItem(stringResource(R.string.config_theme_light), ThemeType.LIGHT.name),
                    SelectorItem(stringResource(R.string.config_theme_dark), ThemeType.DARK.name),
                ),
                current = viewModel.typeTheme.value.name,
                onSelect = {
                    viewModel.setTypeTheme(ThemeType.valueOf(it))
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.onSurface,
                icon = when(viewModel.typeTheme.value){
                    ThemeType.DARK -> AppIcons.Moon
                    ThemeType.LIGHT -> AppIcons.Sun
                    ThemeType.SYSTEM_DEFAULT -> if (isSystemInDarkTheme()) AppIcons.Moon else AppIcons.Sun
                },
            )
            IconCardButton(
                onClick = navigateToThemePalette,
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.primary,
                icon = AppIcons.Palette,
                text = stringResource(R.string.config_palette_button),
            )
            SelectorCard(
                title = stringResource(R.string.config_language_title),
                items = listOf(
                    SelectorItem(stringResource(R.string.config_language_system), AppLanguage.SYSTEM.tag),
                    SelectorItem(stringResource(R.string.config_language_spanish), AppLanguage.SPANISH.tag),
                    SelectorItem(stringResource(R.string.config_language_english), AppLanguage.ENGLISH.tag),
                ),
                current = AppLanguage.fromTag(viewModel.languageTag.value).tag,
                onSelect = { selectedTag ->
                    viewModel.setLanguageTag(selectedTag)
                    AppLocaleManager.applyLanguage(context, selectedTag)
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.onSurface,
                icon = AppIcons.Languages,
            )
            SelectorCard(
                title = stringResource(R.string.config_type_grade_title),
                items = viewModel.typeGradeList.value.map { SelectorItem(it.title, it.id.toString()) },
                current = viewModel.selectedTypeGradeId.intValue.toString(),
                onSelect = { viewModel.setSelectedTypeGradeId(it.toInt()) },
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.onSurface,
                icon = AppIcons.List,
            )
            IconCardButton(
                onClick = navigateToTypeGrades,
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.primary,
                icon = AppIcons.Edit,
                text = stringResource(R.string.type_grades_title),
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            SwitchCardComp(
                checked = viewModel.isRoundFinalCourseAverage.value,
                onCheckedChange = {
                    viewModel.setRoundFinalCourseAverage(it)
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.onSurface,
                icon = AppIcons.Round,
                text = stringResource(R.string.config_round_average),
            )
            SwitchCardComp(
                checked = viewModel.isDirectPercentage.value,
                onCheckedChange = {
                    viewModel.setDirectPercentage(it)
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.onSurface,
                icon = AppIcons.Layers,
                text = stringResource(R.string.config_direct_percentage),
            )
            SwitchCardComp(
                checked = viewModel.isSoundEffectsEnabled.value,
                onCheckedChange = {
                    viewModel.setSoundEffectsEnabled(it)
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.onSurface,
                icon = if (viewModel.isSoundEffectsEnabled.value) AppIcons.VolumeOn else AppIcons.VolumeOff,
                text = stringResource(R.string.config_sound_effects),
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            IconCardButton(
                onClick = {
                    val url = "https://play.google.com/store/apps/details?id=com.app.grader&pcampaignid=web_share"
                    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                    context.startActivity(intent)
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.primary,
                icon = AppIcons.Heart,
                text = stringResource(R.string.config_rate_app),
            )
            IconCardButton(
                onClick = {
                    val url = "https://github.com/DanielCarrenoMar/Grader/issues/new"
                    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                    context.startActivity(intent)
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.primary,
                icon = AppIcons.Exclamation,
                text = stringResource(R.string.config_report_bug),
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            IconCardButton(
                onClick = { showDeleteConfirmation.value = true },
                contentColor = MaterialTheme.colorScheme.error,
                icon = AppIcons.Delete,
                text = stringResource(R.string.config_delete_all),
            )
            if (isDebugBuild) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                DebugHelper.DebugOptionsComp()
                val resetToastMsg = stringResource(R.string.config_reset_launch_count_toast)
                IconCardButton(
                    onClick = {
                        viewModel.resetLaunchCount()
                        Toast.makeText(context, resetToastMsg, Toast.LENGTH_SHORT).show()
                    },
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    iconColor = MaterialTheme.colorScheme.primary,
                    icon = AppIcons.Settings,
                    text = stringResource(R.string.config_reset_launch_count),
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.config_version, versionName.orEmpty()),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.config_credits),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

}

data class SelectorItem(val title: String, val value: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorCard(
    title: String,
    items: List<SelectorItem>,
    current: String,
    onSelect: (String) -> Unit,
    contentColor: Color,
    iconColor: Color = contentColor,
    icon: ImageVector,
) {
    DropdownSelectorComp(
        items = items,
        selectedText = items.find { it.value == current }?.title ?: "",
        label = title,
        leadingIcon = icon,
        contentDescription = title,
        contentColor = contentColor,
        iconColor = iconColor,
        itemLabel = { it.title },
        isItemSelected = { it.value == current },
        onItemSelected = { onSelect(it.value) },
    )
}
