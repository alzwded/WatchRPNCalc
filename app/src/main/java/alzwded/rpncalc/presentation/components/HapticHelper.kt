/*
 * Copyright (c) 2026 Vlad Meșco
 *
 * RPNCalc — a standalone Wear OS RPN calculator.
 *
 * BSD 2-Clause License; see the LICENSE file for the full text.
 */

package alzwded.rpncalc.presentation.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Decoupled tactile feedback. Uses VibratorManager (API 31+) with a
 * backward-compatible fallback to the legacy Vibrator service.
 */
class HapticHelper(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun keyPress() {
        // EFFECT_TICK is the light, brief keyboard-style feedback available on
        // all supported API levels (VibrationEffect has no EFFECT_KEY_PRESS).
        vibrate(VibrationEffect.EFFECT_TICK)
    }

    fun heavyClick() {
        vibrate(VibrationEffect.EFFECT_HEAVY_CLICK)
    }

    fun actionClick() {
        vibrate(VibrationEffect.EFFECT_CLICK)
    }

    private fun vibrate(effectId: Int) {
        vibrator?.vibrate(VibrationEffect.createPredefined(effectId))
    }
}
