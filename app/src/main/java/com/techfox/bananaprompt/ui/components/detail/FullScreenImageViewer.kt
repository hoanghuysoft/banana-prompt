package com.techfox.bananaprompt.ui.components.detail

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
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
        zoomSpec = ZoomSpec(maxZoomFactor = 3f)
    )
    val zoomableImageState = rememberZoomableImageState(zoomableState)

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    val dismissThreshold = 150f

    val currentZoomFraction = zoomableState.zoomFraction
    BackHandler(enabled = (currentZoomFraction ?: 0f) <= 1f && !isDragging) {
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                val currentZoom = zoomableState.zoomFraction
                if (currentZoom != null && currentZoom <= 1f) {
                    onDismiss()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Background scrim with Draw-phase alpha deferral (skips composition during drag)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val currentAlpha = if (isDragging) {
                        (1f - (abs(dragOffsetY) / (dismissThreshold * 2f))).coerceIn(0f, 1f)
                    } else 1f
                    alpha = currentAlpha * 0.8f
                }
                .background(Color.Black)
        )

        ZoomableAsyncImage(
            model = imageModel,
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, dragOffsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { _ ->
                            val currentZoom = zoomableState.zoomFraction
                            if (currentZoom != null && currentZoom <= 1f) {
                                isDragging = true
                            }
                        },
                        onDragEnd = {
                            if (isDragging) {
                                if (abs(dragOffsetY) > dismissThreshold) {
                                    onDismiss()
                                } else {
                                    dragOffsetY = 0f
                                }
                                isDragging = false
                            }
                        },
                        onDrag = { _, dragAmount ->
                            val currentZoom = zoomableState.zoomFraction
                            if (currentZoom != null && currentZoom <= 1f && isDragging) {
                                dragOffsetY += dragAmount.y * 0.3f
                            }
                        }
                    )
                }
                .sharedElement(
                    sharedContentState = rememberSharedContentState(key = "image-$promptId"),
                    animatedVisibilityScope = animatedVisibilityScope
                ),
            state = zoomableImageState,
            onLongClick = {
                val currentZoom = zoomableState.zoomFraction
                if (currentZoom != null && currentZoom <= 1f) onDismiss()
            }
        )
    }
}
