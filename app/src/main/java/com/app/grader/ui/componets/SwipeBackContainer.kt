package com.app.grader.ui.componets

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

internal fun isWithinLeftEdge(startX: Float, edgeWidthPx: Float): Boolean {
    return edgeWidthPx > 0f && startX in 0f..edgeWidthPx
}

internal fun shouldTriggerSwipeBack(
    offsetPx: Float,
    velocityPxPerSec: Float,
    containerWidthPx: Int,
    distanceThresholdPx: Float,
    velocityThresholdPxPerSec: Float,
    minFlingDistancePx: Float,
): Boolean {
    if (offsetPx <= 0f) return false
    val effectiveDistanceThreshold = if (containerWidthPx > 0) {
        minOf(distanceThresholdPx, containerWidthPx * 0.3f)
    } else {
        distanceThresholdPx
    }
    return offsetPx >= effectiveDistanceThreshold ||
        (velocityPxPerSec >= velocityThresholdPxPerSec && offsetPx >= minFlingDistancePx)
}

@Composable
fun SwipeBackContainer(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    edgeWidth: Dp = 48.dp,
    content: @Composable () -> Unit,
) {
    val offsetX = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()
    val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)
    var hasNavigatedBack by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val edgeWidthPx = with(density) { edgeWidth.toPx() }
    val distanceThresholdPx = with(density) { 110.dp.toPx() }
    val velocityThresholdPxPerSec = with(density) { 500.dp.toPx() }
    val minFlingDistancePx = with(density) { 32.dp.toPx() }

    LaunchedEffect(enabled) {
        if (!enabled && offsetX.value != 0f) {
            offsetX.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val gestureModifier = if (enabled) {
        Modifier.pointerInput(edgeWidthPx) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (hasNavigatedBack || !isWithinLeftEdge(down.position.x, edgeWidthPx)) {
                    return@awaitEachGesture
                }

                var overSlop = 0f
                val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                    if (over > 0f) {
                        change.consume()
                        overSlop = over
                    }
                } ?: return@awaitEachGesture

                val velocityTracker = VelocityTracker()
                velocityTracker.addPosition(down.uptimeMillis, down.position)
                velocityTracker.addPosition(drag.uptimeMillis, drag.position)

                var dragOffset = (offsetX.value + overSlop).coerceAtLeast(0f)
                coroutineScope.launch {
                    offsetX.snapTo(dragOffset)
                }

                val dragCompleted = horizontalDrag(drag.id) { change ->
                    val deltaX = change.positionChange().x
                    if (deltaX != 0f) {
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        dragOffset = (dragOffset + deltaX).coerceAtLeast(0f)
                        val targetOffset = dragOffset
                        coroutineScope.launch {
                            offsetX.snapTo(targetOffset)
                        }
                    }
                }

                val velocityX = velocityTracker.calculateVelocity().x
                val shouldNavigate = dragCompleted && shouldTriggerSwipeBack(
                    offsetPx = dragOffset,
                    velocityPxPerSec = velocityX,
                    containerWidthPx = size.width,
                    distanceThresholdPx = distanceThresholdPx,
                    velocityThresholdPxPerSec = velocityThresholdPxPerSec,
                    minFlingDistancePx = minFlingDistancePx,
                )

                if (shouldNavigate) {
                    hasNavigatedBack = true
                    currentOnNavigateBack()
                } else {
                    coroutineScope.launch {
                        offsetX.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                        )
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(gestureModifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = offsetX.value
                }
        ) {
            content()
        }
    }
}
