package com.techfox.bananaprompt.ui.components.detail

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import dev.liquiddroid.compose.LiquidGlassHost
import dev.liquiddroid.compose.LiquidIconButton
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
fun FullScreenImageViewer(
    imageModel: File,
    contentDescription: String,
    onDismiss: () -> Unit,
) {
    val zoomableState = rememberZoomableState(zoomSpec = ZoomSpec(maxZoomFactor = 4f))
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
                    .graphicsLayer { alpha = (1f - dragProgress * 0.85f).coerceIn(0f, 1f) * 0.96f }
                    .background(Color.Black),
            )

            val dragScale = 1f - dragProgress * 0.18f
            val dragCornerRadius = (dragProgress * 20f).dp

            ZoomableAsyncImage(
                model = imageModel,
                contentDescription = contentDescription,
                state = zoomableImageState,
                onClick = { showControls = !showControls },
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                    .graphicsLayer {
                        scaleX = dragScale
                        scaleY = dragScale
                        shape = RoundedCornerShape(dragCornerRadius)
                        clip = dragProgress > 0.01f
                    }
                    .pointerInput(isUnzoomed) {
                        if (!isUnzoomed) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val velocityTracker = VelocityTracker()
                            var totalX = 0f
                            var totalY = 0f
                            var trackingVertical = false

                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.changes.size > 1) {
                                    isDragging = false
                                    break
                                }
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val velocityY = velocityTracker.calculateVelocity().y
                                    if (trackingVertical) {
                                        val shouldDismiss = abs(offsetY.value) > dismissDistancePx ||
                                            abs(velocityY) > dismissVelocityPx
                                        if (shouldDismiss && !isDismissing) {
                                            isDismissing = true
                                            onDismiss()
                                        } else {
                                            scope.launch {
                                                launch { offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium)) }
                                                launch { offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium)) }
                                            }
                                        }
                                    }
                                    isDragging = false
                                    break
                                }

                                val delta = change.positionChange()
                                totalX += delta.x
                                totalY += delta.y

                                if (!trackingVertical && abs(totalY) > touchSlop && abs(totalY) > abs(totalX)) {
                                    trackingVertical = true
                                    isDragging = true
                                }

                                if (trackingVertical) {
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        offsetX.snapTo(offsetX.value + delta.x)
                                        offsetY.snapTo(offsetY.value + delta.y)
                                    }
                                }
                            }
                        }
                    },
            )
        },
    ) {
        AnimatedVisibility(
            visible = showControls && !isDragging,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp),
        ) {
            LiquidIconButton(
                onClick = {
                    if (!isDismissing) {
                        isDismissing = true
                        onDismiss()
                    }
                },
                size = 44.dp,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close full screen image",
                    tint = Color.White,
                )
            }
        }
    }
}
