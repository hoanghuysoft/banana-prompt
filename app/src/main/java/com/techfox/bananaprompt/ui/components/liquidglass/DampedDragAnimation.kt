package com.techfox.bananaprompt.ui.components.liquidglass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * A damped drag animation utility for smooth tab selection with physics-based animations.
 * Inspired by the Kyant Backdrop catalog implementation.
 */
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
    private val velocityTracker = VelocityTracker()
    
    val value: Float get() = valueAnimation.value
    var targetValue: Float by mutableFloatStateOf(initialValue)
        private set
    
    val scaleX: Float get() = scaleAnimation.value
    val scaleY: Float get() = scaleAnimation.value
    
    var pressProgress: Float by mutableFloatStateOf(0f)
        private set
    
    var velocity: Float by mutableFloatStateOf(0f)
        private set
    
    private val pressAnimatable = Animatable(0f)
    
    val modifier: Modifier = Modifier
        .pointerInput(animationScope) {
            val animSpec: AnimationSpec<Float> = spring(0.6f, 400f, visibilityThreshold)
            awaitEachGesture {
                // Press down
                val down = awaitFirstDown()
                onDragStarted()
                animationScope.launch {
                    pressAnimatable.animateTo(1f, animSpec)
                    pressProgress = pressAnimatable.value
                }
                animationScope.launch {
                    scaleAnimation.animateTo(pressedScale, animSpec)
                }
                
                // Wait for drag or release
                var lastPosition = down.position
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        
                        val dragAmount = change.position - lastPosition
                        lastPosition = change.position
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        onDrag(change.position, dragAmount)
                        velocity = velocityTracker.calculateVelocity().x / 1000f
                    }
                } finally {
                    // Release
                    onDragStopped()
                    animationScope.launch {
                        pressAnimatable.animateTo(0f, animSpec)
                        pressProgress = pressAnimatable.value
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
