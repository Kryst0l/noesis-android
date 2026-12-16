package com.noesis.app.core.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Custom silky-smooth 1:1 finger-tracking slider built directly on `awaitEachPointer`.
 *
 * Fixes the Compose Material3 1.2.0 `Slider` bug where dragging inside `LazyColumn`, `verticalScroll`,
 * or `AlertDialog` only reacted to clicks instead of following finger drags smoothly.
 * - Immediately tracks press + horizontal slide with zero dead clicks.
 * - Locks horizontal drag cleanly once horizontal movement starts so scroll containers never steal it.
 * - Fires crisp tactile `haptics.detent()` ticks at every configurable notch step (e.g., 1 min).
 */
@Composable
fun NoesisFluidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    activeTrackColor: Color = NoesisThemeTokens.colors.accentStrategy,
    inactiveTrackColor: Color = NoesisThemeTokens.colors.surface3,
    thumbColor: Color = activeTrackColor,
    hapticStep: Float = 0f,
    showDetentTicks: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptics = rememberNoesisHaptics()
    val density = LocalDensity.current

    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    val currentRange by rememberUpdatedState(valueRange)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentHapticStep by rememberUpdatedState(hapticStep)

    var widthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(value) }
    var lastDetentBucket by remember { mutableIntStateOf(Int.MIN_VALUE) }

    val displayedValue = (if (isDragging) dragValue else value).coerceIn(valueRange.start, valueRange.endInclusive)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((displayedValue - valueRange.start) / span).coerceIn(0f, 1f)

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.22f else 1f,
        animationSpec = tween(120),
        label = "fluid_slider_thumb"
    )

    val thumbPadPx = with(density) { 14.dp.toPx() }

    fun xToValue(x: Float): Float {
        val usable = (widthPx - thumbPadPx * 2f).coerceAtLeast(1f)
        val frac = ((x - thumbPadPx) / usable).coerceIn(0f, 1f)
        return currentRange.start + frac * (currentRange.endInclusive - currentRange.start)
    }

    fun emitValue(next: Float) {
        dragValue = next
        if (currentHapticStep > 0f) {
            val bucket = ((next - currentRange.start) / currentHapticStep).roundToInt()
            if (bucket != lastDetentBucket) {
                lastDetentBucket = bucket
                haptics.detent()
            }
        }
        currentOnValueChange(next)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!currentEnabled) return@awaitEachGesture

                    val startPos = down.position
                    val initialVal = xToValue(startPos.x)
                    isDragging = true
                    if (currentHapticStep > 0f) {
                        lastDetentBucket = ((initialVal - currentRange.start) / currentHapticStep).roundToInt()
                    }
                    // Consume immediately on press so parent scrollables don't hijack a thumb grab
                    down.consume()
                    emitValue(initialVal)

                    var horizontalLocked = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break

                        if (!change.pressed) {
                            change.consume()
                            break
                        }

                        val dx = abs(change.position.x - startPos.x)
                        val dy = abs(change.position.y - startPos.y)
                        if (!horizontalLocked && (dx >= 4f || dx >= dy)) {
                            horizontalLocked = true
                        }
                        if (horizontalLocked || dx > 1f) {
                            change.consume()
                            emitValue(xToValue(change.position.x))
                        }
                    }

                    isDragging = false
                    currentOnFinished?.invoke()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(42.dp)) {
            val cy = size.height / 2f
            val left = thumbPadPx
            val right = (size.width - thumbPadPx).coerceAtLeast(left + 1f)
            val usableW = right - left
            val trackH = 6.dp.toPx()
            val trackRadius = CornerRadius(trackH / 2f, trackH / 2f)

            // Inactive background track
            drawRoundRect(
                color = inactiveTrackColor,
                topLeft = Offset(left, cy - trackH / 2f),
                size = Size(usableW, trackH),
                cornerRadius = trackRadius
            )

            // Optional subtle tick notches
            if (showDetentTicks) {
                val notchCount = 17
                val notchColor = inactiveTrackColor.copy(alpha = 0.9f)
                for (i in 1 until notchCount) {
                    val nx = left + usableW * (i.toFloat() / notchCount.toFloat())
                    drawCircle(
                        color = notchColor,
                        radius = 1.4.dp.toPx(),
                        center = Offset(nx, cy)
                    )
                }
            }

            // Active filled track
            val thumbX = left + usableW * fraction
            val activeW = (thumbX - left).coerceAtLeast(0f)
            if (activeW > 0.5f) {
                drawRoundRect(
                    color = activeTrackColor,
                    topLeft = Offset(left, cy - trackH / 2f),
                    size = Size(activeW, trackH),
                    cornerRadius = trackRadius
                )
            }

            // Soft halo while actively dragging
            val baseThumbR = 10.5.dp.toPx()
            val thumbR = baseThumbR * thumbScale
            if (isDragging) {
                drawCircle(
                    color = thumbColor.copy(alpha = 0.22f),
                    radius = thumbR * 1.55f,
                    center = Offset(thumbX, cy)
                )
            }

            // Outer ring + crisp tactile thumb
            drawCircle(
                color = thumbColor,
                radius = thumbR,
                center = Offset(thumbX, cy)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.92f),
                radius = thumbR * 0.42f,
                center = Offset(thumbX, cy)
            )
        }
    }
}
