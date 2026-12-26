package com.app.grader.ui.componets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.grader.R
import com.app.grader.ui.theme.AppIcons

/**
 * Chip discreto que indica que una entidad fue creada por una fuente externa.
 * Se muestra únicamente en las pantallas de edición.
 */
@Composable
fun ExternalSourceBadgeComp(
    externalSource: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val trimmed = externalSource.trim()
    val resolvedName = if (
        trimmed.isBlank() ||
        trimmed.equals("external", ignoreCase = true) ||
        trimmed.equals("unknown", ignoreCase = true)
    ) {
        stringResource(R.string.external_source_generic)
    } else {
        trimmed
    }
    val text = if (compact) {
        resolvedName
    } else {
        stringResource(R.string.external_source_created_by, resolvedName)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 2.dp else 4.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = AppIcons.CloudSync,
                contentDescription = stringResource(R.string.external_source_cd),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(if (compact) 12.dp else 14.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
