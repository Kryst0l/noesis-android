package com.noesis.app.core.designsystem

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Tactile feedback controller tuned for crisp, low-latency Apple-like micro-pulses.
 */
class NoesisHaptics(
    private val context: Context,
    private val enabled: Boolean,
    private val composeTick: () -> Unit,
    private val composeLong: () -> Unit
) {
    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
            null
        }
    }

    private val softDetentEffect: VibrationEffect? by lazy {
        val v = vibrator
        if (v == null || !v.hasVibrator()) return@lazy null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
            ) {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.80f)
                    .compose()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
            ) {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.56f)
                    .compose()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && v.hasAmplitudeControl()) {
                VibrationEffect.createOneShot(10L, 90)
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private var lastDetentMs: Long = 0L

    fun tick() {
        if (!enabled) return
        composeTick()
    }

    /** Crisp mechanical crown-tick for fluid slider detents (throttled so fast slides stay clean). */
    fun detent() {
        if (!enabled) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastDetentMs < 22L) return
        lastDetentMs = now
        val v = vibrator
        val effect = softDetentEffect
        if (v != null && effect != null) {
            try {
                v.vibrate(effect)
                return
            } catch (_: Throwable) {
                // Fallback below
            }
        }
        composeTick()
    }

    fun confirm() {
        if (!enabled) return
        val v = vibrator
        if (v != null && v.hasVibrator()) {
            try {
                v.vibrate(VibrationEffect.createOneShot(24L, 140))
                return
            } catch (_: Throwable) {
                // Fallback to Compose haptics
            }
        }
        composeLong()
    }

    fun error() {
        if (!enabled) return
        val v = vibrator
        if (v != null && v.hasVibrator()) {
            try {
                v.vibrate(
                    VibrationEffect.createWaveform(
                        longArrayOf(0L, 25L, 45L, 35L),
                        intArrayOf(0, 160, 0, 180),
                        -1
                    )
                )
                return
            } catch (_: Throwable) {
                // Fallback
            }
        }
        composeLong()
    }

    fun unlock() {
        if (!enabled) return
        val v = vibrator
        if (v != null && v.hasVibrator()) {
            try {
                v.vibrate(
                    VibrationEffect.createWaveform(
                        longArrayOf(0L, 18L, 35L, 42L),
                        intArrayOf(0, 110, 0, 210),
                        -1
                    )
                )
                return
            } catch (_: Throwable) {
                // Fallback
            }
        }
        composeLong()
    }
}

@Composable
fun rememberNoesisHaptics(): NoesisHaptics {
    val context = LocalContext.current
    val enabled = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    return remember(context, enabled, haptic) {
        NoesisHaptics(
            context = context,
            enabled = enabled,
            composeTick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
            composeLong = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
        )
    }
}
