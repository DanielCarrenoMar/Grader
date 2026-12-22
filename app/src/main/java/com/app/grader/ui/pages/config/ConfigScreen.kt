package com.app.grader.ui.pages.config

import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.app.grader.R
import com.app.grader.core.locale.AppLanguage
import com.app.grader.core.locale.AppLocaleManager
import com.app.grader.debug.DebugHelper
import com.app.grader.domain.model.backup.AppBackupData
import com.app.grader.ui.componets.DeleteConfirmationComp
import com.app.grader.ui.componets.DropdownSelectorComp
import com.app.grader.ui.componets.HeaderMenu
import com.app.grader.ui.componets.card.IconCardButton
import com.app.grader.ui.componets.card.SwitchCardComp
import com.app.grader.ui.testing.TestTags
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
    backupViewModel: BackupAndSyncViewModel = hiltViewModel(),
) {
    val showDeleteConfirmation = remember { mutableStateOf(false) }
    val pendingImportUri = remember { mutableStateOf<Uri?>(null) }
    val showWeeklyBackupsDialog = remember { mutableStateOf(false) }
    val context = LocalContext.current
    val versionName = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    val isDebugBuild = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    val exportSuccessMsg = stringResource(R.string.config_export_success)
    val exportErrorTemplate = stringResource(R.string.config_export_error)
    val importSuccessTemplate = stringResource(R.string.config_import_success)
    val importErrorTemplate = stringResource(R.string.config_import_error)
    val driveNotConfiguredMsg = stringResource(R.string.config_drive_status_not_configured)
    val driveSyncSuccessMsg = stringResource(R.string.config_drive_sync_success)
    val driveSyncBackupCreatedMsg = stringResource(R.string.config_drive_sync_backup_created)
    val driveSyncErrorTemplate = stringResource(R.string.config_drive_sync_error)
    val driveRestoreSuccessTemplate = stringResource(R.string.config_drive_restore_success)
    val driveRestoreErrorTemplate = stringResource(R.string.config_drive_restore_error)
    val driveConnectedMsg = stringResource(R.string.config_drive_connected_toast)
    val driveDisconnectedMsg = stringResource(R.string.config_drive_disconnected_toast)
    val driveConnectErrorTemplate = stringResource(R.string.config_drive_connect_error)

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        if (activityResult.resultCode == Activity.RESULT_OK) {
            backupViewModel.handleDriveAuthResult(
                data = activityResult.data,
                onConnected = {
                    Toast.makeText(context, driveConnectedMsg, Toast.LENGTH_SHORT).show()
                },
                onError = { message ->
                    Toast.makeText(context, driveConnectErrorTemplate.format(message), Toast.LENGTH_LONG).show()
                },
            )
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(AppBackupData.MIME_TYPE_JSON)
    ) { uri ->
        if (uri != null) {
            backupViewModel.exportToUri(
                context = context,
                uri = uri,
                appVersion = versionName,
                onSuccess = {
                    Toast.makeText(context, exportSuccessMsg, Toast.LENGTH_SHORT).show()
                },
                onError = { message ->
                    Toast.makeText(context, exportErrorTemplate.format(message), Toast.LENGTH_LONG).show()
                },
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri.value = uri
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, backupViewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.updateConfiguration()
            backupViewModel.refreshDriveStatus()
        }
    }

    if (pendingImportUri.value != null) {
        val uriToImport = pendingImportUri.value!!
        AlertDialog(
            onDismissRequest = { pendingImportUri.value = null },
            title = { Text(stringResource(R.string.config_import_confirm_title)) },
            text = { Text(stringResource(R.string.config_import_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImportUri.value = null
                        backupViewModel.importFromUri(
                            context = context,
                            uri = uriToImport,
                            onSuccess = { summary ->
                                viewModel.updateConfiguration()
                                AppLocaleManager.applyLanguage(context, viewModel.languageTag.value)
                                val msg = importSuccessTemplate.format(
                                    summary.semestersCount,
                                    summary.coursesCount,
                                    summary.gradesCount,
                                )
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            },
                            onError = { message ->
                                Toast.makeText(context, importErrorTemplate.format(message), Toast.LENGTH_LONG).show()
                            },
                        )
                    }
                ) {
                    Text(stringResource(R.string.config_import_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri.value = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showWeeklyBackupsDialog.value) {
        val backups = backupViewModel.weeklyBackups.value
        AlertDialog(
            onDismissRequest = { showWeeklyBackupsDialog.value = false },
            title = { Text(stringResource(R.string.config_drive_weekly_backups)) },
            text = {
                if (backups.isEmpty()) {
                    Text(stringResource(R.string.config_drive_weekly_backups_empty))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        backups.forEach { file ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.weekKey,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    val formattedDate = backupViewModel.formatTimestamp(file.modifiedTimeEpochMillis)
                                    if (formattedDate.isNotEmpty()) {
                                        Text(
                                            text = formattedDate,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        showWeeklyBackupsDialog.value = false
                                        backupViewModel.restoreWeeklyBackup(
                                            fileId = file.id,
                                            onSuccess = { summary ->
                                                viewModel.updateConfiguration()
                                                Toast.makeText(
                                                    context,
                                                    driveRestoreSuccessTemplate.format(summary.coursesCount),
                                                    Toast.LENGTH_LONG,
                                                ).show()
                                            },
                                            onError = { message ->
                                                Toast.makeText(
                                                    context,
                                                    driveRestoreErrorTemplate.format(message),
                                                    Toast.LENGTH_LONG,
                                                ).show()
                                            },
                                        )
                                    }
                                ) {
                                    Text(stringResource(R.string.config_drive_restore_action))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWeeklyBackupsDialog.value = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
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
                .testTag(TestTags.CONFIG_SCREEN)
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(10.dp))
            IconCardButton(
                onClick = navigateToThemePalette,
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.primary,
                icon = AppIcons.Palette,
                text = stringResource(R.string.config_palette_button),
            )
            IconCardButton(
                onClick = navigateToTypeGrades,
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.primary,
                icon = AppIcons.List,
                text = stringResource(R.string.type_grades_title),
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
            Text(
                text = stringResource(R.string.config_data_section_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            IconCardButton(
                onClick = { exportLauncher.launch(backupViewModel.defaultExportFileName()) },
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.primary,
                icon = AppIcons.Upload,
                text = stringResource(R.string.config_export_json),
            )
            IconCardButton(
                onClick = {
                    importLauncher.launch(arrayOf(AppBackupData.MIME_TYPE_JSON, "text/plain"))
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.primary,
                icon = AppIcons.Download,
                text = stringResource(R.string.config_import_json),
            )
            val driveStatus = backupViewModel.driveStatus.value
            Text(
                text = stringResource(R.string.config_drive_section_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
            )
            val driveStatusText = when {
                !driveStatus.isAuthConfigured -> stringResource(R.string.config_drive_status_not_configured)
                !driveStatus.isConnected -> stringResource(R.string.config_drive_status_not_connected)
                driveStatus.lastSyncEpochMillis <= 0L && !driveStatus.accountEmail.isNullOrBlank() -> stringResource(
                    R.string.config_drive_status_never_synced,
                    driveStatus.accountEmail,
                )
                driveStatus.lastSyncEpochMillis <= 0L -> stringResource(
                    R.string.config_drive_status_connected_never_synced,
                )
                else -> stringResource(
                    R.string.config_drive_status_last_sync,
                    backupViewModel.formatTimestamp(driveStatus.lastSyncEpochMillis),
                )
            }
            Text(
                text = driveStatusText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            IconCardButton(
                onClick = {
                    if (driveStatus.isConnected) {
                        backupViewModel.disconnectGoogleDrive(
                            onDisconnected = {
                                Toast.makeText(context, driveDisconnectedMsg, Toast.LENGTH_SHORT).show()
                            }
                        )
                    } else {
                        backupViewModel.connectGoogleDrive(
                            onNeedsConsent = { intentSender ->
                                driveAuthLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                            },
                            onConnected = {
                                Toast.makeText(context, driveConnectedMsg, Toast.LENGTH_SHORT).show()
                            },
                            onError = { message ->
                                Toast.makeText(context, driveConnectErrorTemplate.format(message), Toast.LENGTH_LONG).show()
                            },
                        )
                    }
                },
                contentColor = if (driveStatus.isConnected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                iconColor = if (driveStatus.isConnected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                icon = AppIcons.CloudSync,
                text = if (driveStatus.isConnected) {
                    stringResource(R.string.config_drive_disconnect)
                } else {
                    stringResource(R.string.config_drive_connect)
                },
            )
            SwitchCardComp(
                checked = driveStatus.isSyncEnabled,
                onCheckedChange = { enabled ->
                    backupViewModel.setDriveAutoSyncEnabled(enabled)
                    if (enabled && !driveStatus.isAuthConfigured) {
                        Toast.makeText(context, driveNotConfiguredMsg, Toast.LENGTH_LONG).show()
                    }
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.onSurface,
                icon = AppIcons.CloudSync,
                text = stringResource(R.string.config_drive_auto_sync),
            )
            IconCardButton(
                onClick = {
                    backupViewModel.syncDriveNow(
                        appVersion = versionName,
                        onSuccess = { backupCreated ->
                            Toast.makeText(
                                context,
                                if (backupCreated) driveSyncBackupCreatedMsg else driveSyncSuccessMsg,
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        onNotReady = { reason ->
                            Toast.makeText(context, reason, Toast.LENGTH_LONG).show()
                        },
                        onError = { message ->
                            Toast.makeText(context, driveSyncErrorTemplate.format(message), Toast.LENGTH_LONG).show()
                        },
                    )
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.primary,
                icon = AppIcons.CloudSync,
                text = if (backupViewModel.isSyncing.value) {
                    stringResource(R.string.config_drive_syncing)
                } else {
                    stringResource(R.string.config_drive_sync_now)
                },
            )
            IconCardButton(
                onClick = {
                    backupViewModel.loadWeeklyBackups(
                        onError = { message ->
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    )
                    showWeeklyBackupsDialog.value = true
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.primary,
                icon = AppIcons.History,
                text = stringResource(R.string.config_drive_weekly_backups),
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
