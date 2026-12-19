package com.beastmode.gym.ui.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Safely triggers haptic pulses and notification tones for rest timer, set completion, and exercise completion.
 */
object HapticHelper {

    fun notifyRestFinished(context: Context, hapticEnabled: Boolean, soundEnabled: Boolean) {
        if (hapticEnabled) {
            vibrateRestFinished(context)
        }
        if (soundEnabled) {
            playCompletionBeep()
        }
    }

    fun vibrateExerciseCompleted(context: Context) {
        runCatching {
            val vibrator = obtainVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            val timings = longArrayOf(0L, 90L, 55L, 140L)
            val amplitudes = intArrayOf(0, 200, 0, 255)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        }
    }

    fun vibrateRestFinished(context: Context) {
        runCatching {
            val vibrator = obtainVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            val timings = longArrayOf(0L, 180L, 90L, 260L)
            val amplitudes = intArrayOf(0, 220, 0, 255)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        }
    }

    fun vibrateTick(context: Context) {
        runCatching {
            val vibrator = obtainVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            vibrator.vibrate(
                VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        }
    }

    private fun playCompletionBeep() {
        runCatching {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 280)
        }
    }

    @Suppress("DEPRECATION")
    private fun obtainVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
