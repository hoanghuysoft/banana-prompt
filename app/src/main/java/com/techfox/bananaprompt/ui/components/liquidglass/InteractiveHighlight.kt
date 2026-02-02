package com.techfox.bananaprompt.ui.components.liquidglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Interactive highlight effect that follows touch position.
 * Creates a radial gradient highlight at the touch point.
 */
class InteractiveHighlight(
    private val animationScope: CoroutineScope,
    private val position: (size: Size, offset: Offset) -> Offset
) {
    private var currentOffset by mutableStateOf(Offset.Zero)
    private var currentSize by mutableStateOf(Size.Zero)
    private val alphaAnimation = Animatable(0f)
    
    val modifier: Modifier = Modifier.drawWithContent {
        drawContent()
        val highlightPosition = position(size, currentOffset)
        val alpha = alphaAnimation.value
        if (alpha > 0f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.3f * alpha),
                        Color.Transparent
                    ),
                    center = highlightPosition,
                    radius = size.minDimension * 0.5f
                ),
                radius = size.minDimension * 0.5f,
                center = highlightPosition,
                blendMode = BlendMode.SoftLight
            )
        }
        currentSize = size
    }
    
    val gestureModifier: Modifier = Modifier.pointerInput(animationScope) {
        awaitEachGesture {
            val down = awaitFirstDown()
            currentOffset = down.position
            animationScope.launch {
                alphaAnimation.animateTo(1f, spring(0.5f, 300f))
            }
            
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull() ?: break
                    if (!change.pressed) break
                    currentOffset = change.position
                }
            } finally {
                animationScope.launch {
                    alphaAnimation.animateTo(0f, spring(0.5f, 300f))
                }
            }
        }
    }
}

@Composable
fun rememberInteractiveHighlight(
    animationScope: CoroutineScope,
    position: (size: Size, offset: Offset) -> Offset
): InteractiveHighlight {
    return remember(animationScope) {
        InteractiveHighlight(animationScope, position)
    }
}
