package com.app.grader.ui.componets.card

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.app.grader.R
import com.app.grader.domain.repository.AppConfigRepository
import com.app.grader.domain.model.CourseModel
import com.app.grader.domain.types.CourseCardType
import com.app.grader.ui.componets.TitleIcon
import com.app.grader.ui.componets.chart.CircleCourse
import com.app.grader.ui.theme.AppIcons
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Composable
fun CourseCard(
    course: CourseModel,
    appConfigRepository: AppConfigRepository,
    modifier: Modifier = Modifier,
    onClick: (()-> Unit)? = null,
    onDelete: (()-> Unit)? = null,
    onEdit: (()-> Unit)? = null,
    type: CourseCardType = CourseCardType.Normal,
    stateChangeToken: Long? = null,
    onStateChangeAnimationFinished: (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val screenWidth = LocalWindowInfo.current.containerSize.width.dp
    val iconResId: Int = when (type) {
        CourseCardType.Normal -> R.drawable.education_cap
        CourseCardType.Fail -> R.drawable.skull
        CourseCardType.Pass -> R.drawable.fire
        CourseCardType.Finish -> R.drawable.check
    }
    val iconName: String = when (type) {
        CourseCardType.Normal -> "education cap"
        CourseCardType.Fail -> "skull"
        CourseCardType.Pass -> "fire"
        CourseCardType.Finish -> "check"
    }
    val targetPrimaryColor: Color = when (type) {
        CourseCardType.Normal -> MaterialTheme.colorScheme.primary
        CourseCardType.Pass -> MaterialTheme.colorScheme.primary
        CourseCardType.Fail -> MaterialTheme.colorScheme.onSurface
        CourseCardType.Finish -> MaterialTheme.colorScheme.secondary
    }
    val primaryColor by animateColorAsState(
        targetValue = targetPrimaryColor,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "courseCardPrimaryColor",
    )

    val density = LocalDensity.current
    val stampDropPx = remember(density) { with(density) { (-4).dp.toPx() } }
    val cardShape = MaterialTheme.shapes.large

    val pulseScale = remember { Animatable(1f) }
    val borderHighlightAlpha = remember { Animatable(0f) }
    val iconScale = remember { Animatable(1f) }
    val iconAlpha = remember { Animatable(1f) }
    val iconRotation = remember { Animatable(0f) }
    val iconTranslationY = remember { Animatable(0f) }
    val circleScale = remember { Animatable(1f) }
    val stampRingScale = remember { Animatable(1f) }
    val stampRingAlpha = remember { Animatable(0f) }

    LaunchedEffect(stateChangeToken) {
        if (stateChangeToken != null) {
            iconScale.snapTo(2.6f)
            iconAlpha.snapTo(0f)
            iconRotation.snapTo(-18f)
            iconTranslationY.snapTo(stampDropPx)
            circleScale.snapTo(1f)
            stampRingScale.snapTo(0.9f)
            stampRingAlpha.snapTo(0f)

            // Phase 1: stamp descends and impacts the circle
            coroutineScope {
                launch {
                    iconScale.animateTo(
                        targetValue = 0.82f,
                        animationSpec = tween(durationMillis = 175, easing = FastOutLinearInEasing),
                    )
                }
                launch {
                    iconAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
                    )
                }
                launch {
                    iconRotation.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 175, easing = FastOutLinearInEasing),
                    )
                }
                launch {
                    iconTranslationY.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 175, easing = FastOutLinearInEasing),
                    )
                }
            }

            // Phase 2: impact absorption, ink ring, icon settle, and card pulse
            borderHighlightAlpha.snapTo(0.75f)
            stampRingAlpha.snapTo(0.65f)
            coroutineScope {
                launch {
                    iconScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.45f, stiffness = 700f),
                    )
                }
                launch {
                    circleScale.animateTo(
                        targetValue = 0.84f,
                        animationSpec = tween(durationMillis = 55, easing = FastOutSlowInEasing),
                    )
                    circleScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.46f, stiffness = 520f),
                    )
                }
                launch {
                    stampRingScale.animateTo(
                        targetValue = 1.7f,
                        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                    )
                }
                launch {
                    stampRingAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                    )
                }
                launch {
                    pulseScale.animateTo(
                        targetValue = 1.028f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 460f),
                    )
                    pulseScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f),
                    )
                }
                launch {
                    borderHighlightAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
                    )
                }
            }

            onStateChangeAnimationFinished?.invoke()
        } else {
            pulseScale.snapTo(1f)
            borderHighlightAlpha.snapTo(0f)
            iconScale.snapTo(1f)
            iconAlpha.snapTo(1f)
            iconRotation.snapTo(0f)
            iconTranslationY.snapTo(0f)
            circleScale.snapTo(1f)
            stampRingScale.snapTo(1f)
            stampRingAlpha.snapTo(0f)
        }
    }

    CardContainer(
        onClick = onClick,
        modifier = modifier
            .graphicsLayer {
                scaleX = pulseScale.value
                scaleY = pulseScale.value
            }
            .drawWithContent {
                drawContent()
                val alpha = borderHighlightAlpha.value
                if (alpha > 0.01f) {
                    val strokeWidthPx = 1.5.dp.toPx()
                    val outline = cardShape.createOutline(size, layoutDirection, this)
                    drawOutline(
                        outline = outline,
                        color = primaryColor.copy(alpha = alpha),
                        style = Stroke(width = strokeWidthPx),
                    )
                }
            }
    ) { innerPadding ->
        Row (
            modifier = Modifier
                .padding(innerPadding).height(80.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ){
            Column (
                modifier = Modifier.weight(1f).fillMaxHeight().padding(0.dp,0.dp,8.dp,0.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ){
                TitleIcon(
                    iconName = iconName,
                    iconId = iconResId,
                    backgroundColor = primaryColor,
                    circleModifier = Modifier.graphicsLayer {
                        scaleX = circleScale.value
                        scaleY = circleScale.value
                    },
                    iconModifier = Modifier.graphicsLayer {
                        scaleX = iconScale.value
                        scaleY = iconScale.value
                        alpha = iconAlpha.value
                        rotationZ = iconRotation.value
                        translationY = iconTranslationY.value
                    },
                    badgeOverlay = {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer {
                                    scaleX = stampRingScale.value
                                    scaleY = stampRingScale.value
                                    alpha = stampRingAlpha.value
                                }
                                .border(
                                    width = 1.5.dp,
                                    color = primaryColor,
                                    shape = CircleShape,
                                ),
                        )
                    },
                ) {
                    Text(
                        text = course.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = primaryColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row (
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.padding(start = 40.dp)
                ){
                    Text(
                        text = "${course.uc}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.label_weight),
                        modifier = Modifier
                            .padding(start = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Row (
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxHeight()
            ){
                Column (
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.fillMaxHeight()
                ){
                    CircleCourse(
                        gradeValue = if (appConfigRepository.isRoundFinalCourseAverage() && type == CourseCardType.Finish) course.average.getRounded() else course.average,
                        radius = 33.dp
                    )
                }
                if (onDelete != null || onEdit != null)
                    Column(verticalArrangement = Arrangement.Top){
                        IconButton(
                            onClick = { expanded = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.MoreVertical,
                                contentDescription = "edit",
                                tint = primaryColor,
                            )
                        }
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            offset = DpOffset(x = screenWidth - 200.dp, y = 0.dp),
                            modifier = Modifier.width(200.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            if (onEdit != null)
                                DropdownMenuItem(
                                    onClick = { onEdit();expanded = false },
                                    text = {
                                        Text(
                                            stringResource(R.string.action_edit),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                )
                            if (onDelete != null)
                                DropdownMenuItem(
                                    onClick = {onDelete();expanded = false},
                                    text = {
                                        Text(stringResource(R.string.action_delete), style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                                    }
                                )
                        }
                    }
            }
        }

    }
}