package com.techfox.bananaprompt.ui.components.detail

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import dev.liquiddroid.compose.LiquidGlassHost
import dev.liquiddroid.compose.LiquidIconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SharedTransitionScope.FullScreenImageViewer(
    imageModel: File,
    contentDescription: String,
    onDismiss: () -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope,
    promptId: String
) {
    val zoomableState = rememberZoomableState(
        zoomSpec = ZoomSpec(maxZoomFactor = 4f)
    )
    val zoomableImageState = rememberZoomableImageState(zoomableState)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop

    val dismissDistancePx = with(density) { 120.dp.toPx() }
    val dismissVelocityPx = with(density) { 750.dp.toPx() }

    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isDismissing by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }

    val isUnzoomed by remember {
        derivedStateOf { (zoomableState.zoomFraction ?: 0f) <= 0.01f }
    }

    val dragProgress by remember {
        derivedStateOf { (abs(offsetY.value) / (dismissDistancePx * 1.6f)).coerceIn(0f, 1f) }
    }

    BackHandler(enabled = true) {
        if (!isUnzoomed) {
            scope.launch { zoomableState.resetZoom() }
        } else if (!isDismissing) {
            isDismissing = true
            onDismiss()
        }
    }

    LiquidGlassHost(
        modifier = Modifier.fillMaxSize(),
        backdrop = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = (1f - dragProgress * 0.85f).coerceIn(0f, 1f) * 0.94f
                    }
                    .background(Color.Black)
            )

            val dragScale = 1f - dragProgress * 0.18f
            val dragCornerRadius = (dragProgress * 20f).dp

            ZoomableAsyncImage(
                model = imageModel,
                contentDescription = contentDescription,
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                    .graphicsLayer {
                        scaleX = dragScale
                        scaleY = dragScale
                        if (dragCornerRadius > 0.dp) {
                            shape = RoundedCornerShape(dragCornerRadius)
                            clip = true
                        }
                    }
                    .pointerInput(Unit) {
                        val springSpec = spring<Float>(
                            dampingRatio = 0.78f,
                            stiffness = Spring.StiffnessMedium
                        )
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (!isUnzoomed || isDismissing) return@awaitEachGesture

                            val velocityTracker = VelocityTracker()
                            var dragStarted = false
                            var totalX = 0f
                            var totalY = 0f
                            val pointerId = down.id

                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.changes.count { it.pressed } > 1 || !isUnzoomed) {
                                    if (dragStarted) {
                                        isDragging = false
                                        scope.launch { offsetX.animateTo(0f, springSpec) }
                                        scope.launch { offsetY.animateTo(0f, springSpec) }
                                    }
                                    return@awaitEachGesture
                                }

                                val change = event.changes.firstOrNull { it.id == pointerId }
                                    ?: event.changes.firstOrNull()
                                    ?: break

                                if (!change.pressed) {
                                    if (dragStarted) {
                                        val velocityY = velocityTracker.calculateVelocity().y
                                        val shouldDismiss = abs(offsetY.value) > dismissDistancePx ||
                                            (abs(velocityY) > dismissVelocityPx && abs(offsetY.value) > touchSlop * 2f)
                                        isDragging = false
                                        if (shouldDismiss) {
                                            isDismissing = true
                                            onDismiss()
                                        } else {
                                            scope.launch { offsetX.animateTo(0f, springSpec) }
                                            scope.launch { offsetY.animateTo(0f, springSpec) }
                                        }
                                    }
                                    break
                                }

                                val delta = change.positionChange()
                                if (!dragStarted) {
                                    totalX += delta.x
                                    totalY += delta.y
                                    if (abs(totalY) > touchSlop && abs(totalY) > abs(totalX) * 1.15f) {
                                        dragStarted = true
                                        isDragging = true
                                    } else if (abs(totalX) > touchSlop * 1.5f && abs(totalX) > abs(totalY)) {
                                        return@awaitEachGesture
                                    }
                                }

                                if (dragStarted) {
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val nextX = offsetX.value + delta.x * 0.75f
                                    val nextY = offsetY.value + delta.y
                                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        offsetX.snapTo(nextX)
                                        offsetY.snapTo(nextY)
                                    }
                                }
                            }
                        }
                    }
                    .sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "fullscreen-image-$promptId"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        boundsTransform = { _, _ ->
                            spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
                        },
                        resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                        zIndexInOverlay = 2f
                    ),
                state = zoomableImageState,
                onClick = {
                    if (!isDismissing) {
                        showControls = !showControls
                    }
                },
                onLongClick = {
                    if (isUnzoomed && !isDismissing) {
                        isDismissing = true
                        onDismiss()
                    }
                }
            )
        }
    ) {
        AnimatedVisibility(
            visible = showControls && !isDragging && !isDismissing && isUnzoomed,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(120)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            LiquidIconButton(
                onClick = {
                    if (!isDismissing) {
                        isDismissing = true
                        onDismiss()
                    }
                },
                size = 44.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close image viewer"
                )
            }
        }
    }
}
