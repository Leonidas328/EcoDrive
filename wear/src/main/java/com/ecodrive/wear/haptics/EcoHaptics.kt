package com.ecodrive.wear.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Subtle eyes-on-the-road haptic cues on the wrist so drivers feel Eco-Boost
 * streaks or harsh braking without glancing at the watch.
 */
class EcoHaptics(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun onFeedback(feedback: String) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val effect = when (feedback) {
            "BOOST_READY", "GREEN_WAVE" ->
                VibrationEffect.createWaveform(longArrayOf(0, 35, 60, 35), intArrayOf(0, 120, 0, 170), -1)
            "HARSH_BRAKE", "HARD_LAUNCH" ->
                VibrationEffect.createOneShot(140L, 230)
            "GENTLE_BRAKE" ->
                VibrationEffect.createOneShot(25L, 90)
            else -> return
        }
        v.vibrate(effect)
    }

    fun onRunFinished() {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val effect = VibrationEffect.createWaveform(
            longArrayOf(0, 40, 60, 40, 60, 70),
            intArrayOf(0, 140, 0, 180, 0, 220),
            -1
        )
        v.vibrate(effect)
    }
}
