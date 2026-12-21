package com.app.grader.ui.componets

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.app.grader.R
import com.app.grader.ui.theme.LocalAppColorPalette

@Composable
fun InfoAlertDialogComp(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    confirmText: String = stringResource(R.string.action_understood),
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = { Text(message, style = MaterialTheme.typography.labelMedium) },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    contentColor = Color(LocalAppColorPalette.current.shadow50)
                ),
            ) {
                Text(confirmText)
            }
        }
    )
}

