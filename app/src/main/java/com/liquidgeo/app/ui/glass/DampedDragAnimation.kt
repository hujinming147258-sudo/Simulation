package com.liquidgeo.app.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatorMutex
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.tanh

class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    val initialValue: Float,
    val valueRange: ClosedRange<Float>,
    val visibilityThreshold: Float,
    val initialScale: Float,
    val pressedScale: Float,
    val onDragStarted: DampedDragAnimation.(position: Offset) -> Unit,
    val onDragStopped: DampedDragAnimation.() -> Unit,
    val onDrag: DampedDragAnimation.(size: IntSize, dragAmount: Offset) -> Unit,
    private val verticalAxis: Boolean = false,
) {
    private val valueAnimationSpec = spring(0.88f, 520f, visibilityThreshold)
    private val velocityAnimationSpec = spring(0.85f, 380f, 0.01f)
    private val pressProgressAnimationSpec = spring(0.92f, 650f, 0.001f)
    private val scaleXAnimationSpec = spring(0.75f, 360f, 0.001f)
    private val scaleYAnimationSpec = spring(0.82f, 360f, 0.001f)

    private val valueAnimation = Animatable(initialValue, visibilityThreshold)
    private val velocityAnimation = Animatable(0f, 0.01f)
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)

    private val mutatorMutex = MutatorMutex()

    private var lastPointerTimeMs = 0L
    private var smoothedVelocity = 0f

    val value: Float get() = valueAnimation.value
    val progress: Float
        get() {
            val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-5f)
            return ((value - valueRange.start) / span).coerceIn(0f, 1f)
        }
    val targetValue: Float get() = valueAnimation.targetValue
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = velocityAnimation.value

    val modifier: Modifier = Modifier.pointerInput(Unit) {
        inspectDragGestures(
            onDragStart = { down ->
                lastPointerTimeMs = System.currentTimeMillis()
                smoothedVelocity = 0f
                onDragStarted(down.position)
                press()
            },
            onDragEnd = {
                resetVelocity()
                onDragStopped()
                release()
            },
            onDragCancel = {
                resetVelocity()
                onDragStopped()
                release()
            }
        ) { _, dragAmount ->
            recordFingerVelocity(if (verticalAxis) dragAmount.y else dragAmount.x)
            onDrag(size, dragAmount)
        }
    }

    fun press() {
        lastPointerTimeMs = System.currentTimeMillis()
        smoothedVelocity = 0f
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(pressedScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(pressedScale, scaleYAnimationSpec) }
        }
    }

    fun release() {
        resetVelocity()
        animationScope.launch {
            awaitFrame()
            if (abs(value - targetValue) > visibilityThreshold) {
                val threshold = (valueRange.endInclusive - valueRange.start) * 0.025f
                snapshotFlow { valueAnimation.value }
                    .filter { abs(it - valueAnimation.targetValue) < threshold }
                    .first()
            }
            launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
        }
    }

    fun snapValue(value: Float) {
        val target = value.coerceIn(valueRange)
        animationScope.launch {
            valueAnimation.snapTo(target)
        }
    }

    fun recordFingerVelocity(dragDeltaPx: Float) {
        val now = System.currentTimeMillis()
        val dtMs = (now - lastPointerTimeMs).coerceIn(8L, 64L)
        lastPointerTimeMs = now
        val pxPerSec = (dragDeltaPx / dtMs.toFloat()) * 1000f
        val normalized = tanh(pxPerSec / 1800f)
        smoothedVelocity = smoothedVelocity * 0.55f + normalized * 0.45f
        animationScope.launch {
            velocityAnimation.snapTo(smoothedVelocity)
        }
    }

    fun resetVelocity() {
        smoothedVelocity = 0f
        animationScope.launch {
            velocityAnimation.animateTo(0f, velocityAnimationSpec)
        }
    }

    fun updateValue(value: Float) {
        val target = value.coerceIn(valueRange)
        animationScope.launch {
            valueAnimation.animateTo(target, valueAnimationSpec)
        }
    }

    fun animateToValue(value: Float) {
        animationScope.launch {
            mutatorMutex.mutate {
                press()
                val target = value.coerceIn(valueRange)
                launch { valueAnimation.animateTo(target, valueAnimationSpec) }
                if (velocity != 0f) {
                    launch { velocityAnimation.animateTo(0f, velocityAnimationSpec) }
                }
                release()
            }
        }
    }
}
