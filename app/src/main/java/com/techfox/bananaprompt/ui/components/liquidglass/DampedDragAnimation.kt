package com.techfox.bananaprompt.ui.components.liquidglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * A damped drag animation utility for smooth tab selection with physics-based animations.
 * Inspired by the Kyant Backdrop catalog implementation.
 */
@Stable
class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    initialValue: Float,
    private val valueRange: ClosedFloatingPointRange<Float>,
    private val visibilityThreshold: Float = 0.001f,
    private val initialScale: Float = 1f,
    private val pressedScale: Float = 1.2f,
    private val onDragStarted: DampedDragAnimation.() -> Unit = {},
    private val onDragStopped: DampedDragAnimation.() -> Unit = {},
    private val onDrag: DampedDragAnimation.(change: Offset, dragAmount: Offset) -> Unit = { _, _ -> }
) {
    private val valueAnimation = Animatable(initialValue)
    private val scaleAnimation = Animatable(initialScale)
    private val pressAnimatable = Animatable(0f)
    private val velocityTracker = VelocityTracker()

    val value: Float get() = valueAnimation.value

    var targetValue: Float by mutableFloatStateOf(initialValue)
        private set

    val scaleX: Float get() = scaleAnimation.value
    val scaleY: Float get() = scaleAnimation.value

    val pressProgress: Float get() = pressAnimatable.value

    var velocity: Float by mutableFloatStateOf(0f)
        private set

    private val animSpec: AnimationSpec<Float> = spring(0.6f, 400f, visibilityThreshold)

    val modifier: Modifier = Modifier
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                
                // Start press animation
                onDragStarted()
                animationScope.launch {
                    pressAnimatable.animateTo(1f, animSpec)
                }
                animationScope.launch {
                    scaleAnimation.animateTo(pressedScale, animSpec)
                }
                
                velocityTracker.resetTracking()
                velocityTracker.addPosition(down.uptimeMillis, down.position)
                
                try {
                    drag(down.id) { change: PointerInputChange ->
                        val dragAmount = change.positionChange()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        velocity = velocityTracker.calculateVelocity().x / 1000f
                        onDrag(change.position, dragAmount)
                        change.consume()
                    }
                } finally {
                    // Release - end press animation
                    onDragStopped()
                    animationScope.launch {
                        pressAnimatable.animateTo(0f, animSpec)
                    }
                    animationScope.launch {
                        scaleAnimation.animateTo(initialScale, animSpec)
                    }
                    velocity = 0f
                }
            }
        }

    fun updateValue(newValue: Float) {
        targetValue = newValue.coerceIn(valueRange)
        animationScope.launch {
            valueAnimation.snapTo(targetValue)
        }
    }

    fun animateToValue(newValue: Float) {
        targetValue = newValue.coerceIn(valueRange)
        animationScope.launch {
            valueAnimation.animateTo(
                targetValue,
                spring(0.8f, 400f, visibilityThreshold)
            )
        }
    }
}
