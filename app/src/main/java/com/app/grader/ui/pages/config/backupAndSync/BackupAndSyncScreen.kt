package com.app.grader.ui.pages.config.backupAndSync

import android.accounts.AccountManager
import android.app.Activity
import android.content.ActivityNotFoundException
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.app.grader.R
import com.app.grader.core.locale.AppLocaleManager
import com.app.grader.domain.model.backup.AppBackupData
import com.app.grader.ui.componets.HeaderBack
import com.app.grader.ui.componets.SwipeBackContainer
import com.app.grader.ui.testing.TestTags
import com.app.grader.ui.theme.AppIcons
import com.app.grader.ui.theme.IconLarge
import com.google.android.gms.auth.api.identity.Identity
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupAndSyncScreen(
    navigateBack: () -> Unit,
    viewModel: BackupAndSyncViewModel = hiltViewModel(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val showSnackbar: (String, SnackbarDuration) -> Unit = { message, duration ->
        coroutineScope.launch {
            snackbarHostState.showSnackbar(message = message, duration = duration)
        }
    }
    val pendingImportUri = remember { mutableStateOf<Uri?>(null) }
    val showWeeklyBackupsDialog = remember { mutableStateOf(false) }
    val context = LocalContext.current
    val versionName = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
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
            viewModel.handleDriveAuthResult(
                data = activityResult.data,
                onConnected = {
                    showSnackbar(driveConnectedMsg, SnackbarDuration.Short)
                },
                onError = { message ->
                    showSnackbar(driveConnectErrorTemplate.format(message), SnackbarDuration.Long)
                },
            )
        } else {
            val errMsg = activityResult.data?.let { data ->
                runCatching {
                    Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
                    null
                }.exceptionOrNull()?.message
            }
            Log.w("BackupAndSyncScreen", "Drive auth canceled/failed: resultCode=${activityResult.resultCode}, error=$errMsg")
            showSnackbar(
                driveConnectErrorTemplate.format(errMsg ?: "canceled (code ${activityResult.resultCode})"),
                SnackbarDuration.Long,
            )
        }
    }

    val accountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        if (activityResult.resultCode == Activity.RESULT_OK) {
            val email = activityResult.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            if (!email.isNullOrBlank()) {
                viewModel.connectGoogleDrive(
                    accountEmail = email,
                    onNeedsConsent = { intentSender ->
                        driveAuthLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                    },
                    onConnected = {
                        showSnackbar(driveConnectedMsg, SnackbarDuration.Short)
                    },
                    onError = { message ->
                        showSnackbar(driveConnectErrorTemplate.format(message), SnackbarDuration.Long)
                    },
                )
            } else {
                Log.w("BackupAndSyncScreen", "Account picker returned OK with blank email")
                showSnackbar(
                    driveConnectErrorTemplate.format("no account email returned"),
                    SnackbarDuration.Long,
                )
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(AppBackupData.MIME_TYPE_JSON)
    ) { uri ->
        if (uri != null) {
            viewModel.exportToUri(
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
    LaunchedEffect(viewModel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.refreshDriveStatus()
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
                        viewModel.importFromUri(
                            context = context,
                            uri = uriToImport,
                            onSuccess = { summary ->
                                AppLocaleManager.applyLanguage(context, viewModel.getLanguageTag())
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
        val backups = viewModel.weeklyBackups.value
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
                                    val formattedDate = viewModel.formatTimestamp(file.modifiedTimeEpochMillis)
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
                                        viewModel.restoreWeeklyBackup(
                                            fileId = file.id,
                                            onSuccess = { summary ->
                                                AppLocaleManager.applyLanguage(context, viewModel.getLanguageTag())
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

    SwipeBackContainer(
        enabled = pendingImportUri.value == null && !showWeeklyBackupsDialog.value,
        onNavigateBack = navigateBack,
    ) {
        HeaderBack(
            snackbarHostState = snackbarHostState,
            title = {
                Text(
                    text = stringResource(R.string.config_backup_sync_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigateBack = navigateBack,
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(TestTags.BACKUP_SYNC_SCREEN)
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Spacer(Modifier.height(10.dp))
                val driveStatus = viewModel.driveStatus.value

                Text(
                    text = stringResource(R.string.config_drive_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 2.dp),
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
                    !driveStatus.accountEmail.isNullOrBlank() -> stringResource(
                        R.string.config_drive_status_connected_last_sync,
                        driveStatus.accountEmail,
                        viewModel.formatTimestamp(driveStatus.lastSyncEpochMillis),
                    )
                    else -> stringResource(
                        R.string.config_drive_status_last_sync,
                        viewModel.formatTimestamp(driveStatus.lastSyncEpochMillis),
                    )
                }
                Text(
                    text = driveStatusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                BackupActionRow(
                    icon = AppIcons.CloudSync,
                    text = if (driveStatus.isConnected) {
                        stringResource(R.string.config_drive_disconnect)
                    } else {
                        stringResource(R.string.config_drive_connect)
                    },
                    contentColor = if (driveStatus.isConnected) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    iconColor = if (driveStatus.isConnected) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    onClick = {
                        if (driveStatus.isConnected) {
                            viewModel.disconnectGoogleDrive(
                                onDisconnected = {
                                    showSnackbar(driveDisconnectedMsg, SnackbarDuration.Short)
                                }
                            )
                        } else {
                            try {
                                accountPickerLauncher.launch(viewModel.createGoogleAccountPickerIntent())
                            } catch (_: ActivityNotFoundException) {
                                viewModel.connectGoogleDrive(
                                    accountEmail = null,
                                    onNeedsConsent = { intentSender ->
                                        driveAuthLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                                    },
                                    onConnected = {
                                        showSnackbar(driveConnectedMsg, SnackbarDuration.Short)
                                    },
                                    onError = { message ->
                                        showSnackbar(driveConnectErrorTemplate.format(message), SnackbarDuration.Long)
                                    },
                                )
                            }
                        }
                    },
                )
                BackupSwitchRow(
                    text = stringResource(R.string.config_drive_enable_sync),
                    checked = driveStatus.isSyncEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setDriveSyncEnabled(enabled)
                        if (enabled && !driveStatus.isAuthConfigured) {
                            Toast.makeText(context, driveNotConfiguredMsg, Toast.LENGTH_LONG).show()
                        }
                    },
                )
                AnimatedVisibility(visible = driveStatus.isSyncEnabled) {
                    Column {
                        BackupSwitchRow(
                            text = stringResource(R.string.config_drive_auto_sync),
                            checked = driveStatus.isAutoSyncEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setDriveAutoSyncEnabled(enabled)
                                if (enabled && !driveStatus.isAuthConfigured) {
                                    Toast.makeText(context, driveNotConfiguredMsg, Toast.LENGTH_LONG).show()
                                }
                            },
                        )
                        BackupActionRow(
                            icon = AppIcons.CloudSync,
                            text = if (viewModel.isSyncing.value) {
                                stringResource(R.string.config_drive_syncing)
                            } else {
                                stringResource(R.string.config_drive_sync_now)
                            },
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            iconColor = MaterialTheme.colorScheme.primary,
                            onClick = {
                                viewModel.syncDriveNow(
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
                        )
                        BackupActionRow(
                            icon = AppIcons.History,
                            text = stringResource(R.string.config_drive_weekly_backups),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            iconColor = MaterialTheme.colorScheme.primary,
                            onClick = {
                                viewModel.loadWeeklyBackups(
                                    onError = { message ->
                                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                    }
                                )
                                showWeeklyBackupsDialog.value = true
                            },
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                Text(
                    text = stringResource(R.string.config_data_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                BackupActionRow(
                    icon = AppIcons.Upload,
                    text = stringResource(R.string.config_export_json),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    iconColor = MaterialTheme.colorScheme.primary,
                    onClick = { exportLauncher.launch(viewModel.defaultExportFileName()) },
                )
                BackupActionRow(
                    icon = AppIcons.Download,
                    text = stringResource(R.string.config_import_json),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    iconColor = MaterialTheme.colorScheme.primary,
                    onClick = {
                        importLauncher.launch(arrayOf(AppBackupData.MIME_TYPE_JSON, "text/plain"))
                    },
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun BackupActionRow(
    icon: ImageVector,
    text: String,
    contentColor: Color,
    iconColor: Color = contentColor,
    trailingText: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = iconColor,
            modifier = Modifier.size(IconLarge),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .padding(start = 16.dp)
                .weight(1f),
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}

@Composable
private fun BackupSwitchRow(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 16.dp),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
