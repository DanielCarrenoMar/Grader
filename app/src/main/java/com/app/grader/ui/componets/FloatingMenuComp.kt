package com.app.grader.ui.componets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.app.grader.R
import com.app.grader.ui.theme.AppIcons
import com.app.grader.ui.theme.IconMedium

data class FloatingMenuCompItem(
    val title: String,
    val icon: ImageVector,
    val testTag: String? = null,
    val navFun: () -> Unit
)

@Composable
fun FloatingMenuComp(items: List<FloatingMenuCompItem>, fabTestTag: String? = null) {
    var expanded by remember { mutableStateOf(false) }
    val backgroundColor = animateColorAsState(
        targetValue = if (expanded) {
            MaterialTheme.colorScheme.background.copy(0.9f)
        } else {
            MaterialTheme.colorScheme.background.copy(0.0f)
        },
        animationSpec = tween(
            durationMillis = 150,
            easing = EaseIn
        ),
        label = "floatingMenuScrim"
    )

    if (expanded) {
        Box(
            modifier = Modifier
                .zIndex(1f)
                .fillMaxSize()
                .clickable(onClick = { expanded = false })
                .drawBehind { drawRect(color = backgroundColor.value) },
            contentAlignment = Alignment.BottomEnd
        ) {}
    }
    Box(
        modifier = Modifier
            .zIndex(2f)
            .padding(bottom = 68.dp, end = 16.dp)
            .fillMaxSize(),
        contentAlignment = Alignment.BottomEnd
    ) {
        Column(horizontalAlignment = Alignment.End) {
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it }) + expandVertically(),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it }) + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items.forEach { item ->
                        ItemMenu(
                            icon = item.icon,
                            title = item.title,
                            testTag = item.testTag,
                            onClick = {
                                expanded = false
                                item.navFun()
                            }
                        )
                    }
                }
            }
            val transition = updateTransition(targetState = expanded, label = "transition")
            val rotation = transition.animateFloat(label = "rotation") {
                if (it) 315f else 0f
            }

            FloatingActionButton(
                modifier = if (fabTestTag != null) Modifier.testTag(fabTestTag) else Modifier,
                onClick = {
                    if (items.size == 1) {
                        items[0].navFun()
                    } else expanded = !expanded
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = stringResource(R.string.action_add),
                    tint = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .size(25.dp)
                        .graphicsLayer { rotationZ = rotation.value }
                )
            }
        }
    }
}

@Composable
private fun ItemMenu(icon: ImageVector, title: String, testTag: String? = null, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
        modifier = Modifier.padding(end = 8.dp)
    ) {
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(10.dp))
        FloatingActionButton(
            onClick = onClick,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .size(42.dp)
                .let { if (testTag != null) it.testTag(testTag) else it },
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(IconMedium)
            )
        }
    }
}
