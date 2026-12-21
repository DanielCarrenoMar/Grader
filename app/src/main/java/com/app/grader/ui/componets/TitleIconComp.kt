package com.app.grader.ui.componets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.grader.ui.theme.IconSmall

@Composable
fun TitleIcon(
    modifier: Modifier = Modifier,
    iconName: String,
    iconId: Int,
    size: Dp = IconSmall,
    backgroundColor: Color = MaterialTheme.colorScheme.secondary,
    circleModifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    badgeOverlay: (@Composable BoxScope.() -> Unit)? = null,
    text: @Composable () -> Unit,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .padding(end = 12.dp)
                .size(26.dp),
            contentAlignment = Alignment.Center,
        ) {
            badgeOverlay?.invoke(this)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(circleModifier)
                    .background(
                        color = backgroundColor,
                        shape = CircleShape,
                    ),
            )
            Icon(
                painter = painterResource(id = iconId),
                contentDescription = iconName,
                tint = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .size(size)
                    .then(iconModifier),
            )
        }
        text()
    }
}

@Composable
fun TitleIcon(
    modifier: Modifier = Modifier,
    iconName: String,
    icon: ImageVector,
    size: Dp = IconSmall,
    backgroundColor: Color = MaterialTheme.colorScheme.secondary,
    circleModifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    badgeOverlay: (@Composable BoxScope.() -> Unit)? = null,
    text: @Composable () -> Unit,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .padding(end = 12.dp)
                .size(26.dp),
            contentAlignment = Alignment.Center,
        ) {
            badgeOverlay?.invoke(this)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(circleModifier)
                    .background(
                        color = backgroundColor,
                        shape = CircleShape,
                    ),
            )
            Icon(
                imageVector = icon,
                contentDescription = iconName,
                tint = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .size(size)
                    .then(iconModifier),
            )
        }
        text()
    }
}
