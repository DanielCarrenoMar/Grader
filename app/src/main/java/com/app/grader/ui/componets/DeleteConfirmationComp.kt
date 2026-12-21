package com.app.grader.ui.componets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import com.app.grader.R
import com.app.grader.ui.theme.LocalAppColorPalette

@Composable
fun DeleteConfirmationComp(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    description: String = stringResource(R.string.delete_confirm_default),
    enabled: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = {
            // Gate dismissal while deleting to avoid a trapped disabled dialog.
            if (enabled) onDismiss()
        },
        title = {
                    Text(
                        text = stringResource(R.string.action_delete),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
        text = {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color(LocalAppColorPalette.current.shadow50)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(if (enabled) R.string.action_delete else R.string.action_deleting))
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    contentColor = Color(LocalAppColorPalette.current.shadow50)
                ),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        properties = DialogProperties(dismissOnBackPress = enabled, dismissOnClickOutside = enabled)
    )
}