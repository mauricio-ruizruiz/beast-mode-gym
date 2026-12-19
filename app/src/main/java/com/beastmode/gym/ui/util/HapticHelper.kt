package com.beastmode.gym.ui.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class HapticIntensityOption(
    val key: String,
    val label: String,
    val tickMs: Long,
    val tickAmp: Int,
    val pulsePrimaryAmp: Int,
    val pulseSecondaryAmp: Int,
    val durationScale: Float
) {
    LOW("LOW", "Bajo", 18L, 65, 85, 110, 0.75f),
    MEDIUM("MEDIUM", "Medio", 26L, 125, 145, 175, 0.90f),
    STRONG("STRONG", "Fuerte", 34L, 195, 210, 245, 1.0f),
    EXTRA_STRONG("EXTRA_STRONG", "Extra Fuerte", 46L, 255, 255, 255, 1.25f);

    companion object {
        fun fromKey(key: String?): HapticIntensityOption {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: STRONG
        }
    }
}

/**
 * Triggers intensity-aware haptic pulses and zero-AudioFocus SoundPool notification tones.
 */
object HapticHelper {

    @Volatile
    private var cachedIntensity: HapticIntensityOption = HapticIntensityOption.STRONG

    fun setGlobalIntensity(intensityKey: String?) {
        cachedIntensity = HapticIntensityOption.fromKey(intensityKey)
    }

    fun notifyRestFinished(
        context: Context,
        hapticEnabled: Boolean,
        soundEnabled: Boolean,
        hapticIntensity: String? = null,
        soundTone: String? = null
    ) {
        if (hapticEnabled) {
            vibrateRestFinished(context, hapticIntensity)
        }
        if (soundEnabled) {
            BeastSoundManager.playTone(context, soundTone)
        }
    }

    fun previewIntensity(context: Context, intensityKey: String) {
        val level = HapticIntensityOption.fromKey(intensityKey)
        cachedIntensity = level
        runCatching {
            val vibrator = obtainVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            val d1 = (70L * level.durationScale).toLong()
            val d2 = (110L * level.durationScale).toLong()
            val timings = longArrayOf(0L, d1, 45L, d2)
            val amplitudes = intArrayOf(0, level.pulsePrimaryAmp, 0, level.pulseSecondaryAmp)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        }
    }

    fun vibrateExerciseCompleted(context: Context, intensityKey: String? = null) {
        val level = intensityKey?.let { HapticIntensityOption.fromKey(it) } ?: cachedIntensity
        runCatching {
            val vibrator = obtainVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            val d1 = (90L * level.durationScale).toLong()
            val d2 = (145L * level.durationScale).toLong()
            val timings = longArrayOf(0L, d1, 55L, d2)
            val amplitudes = intArrayOf(0, level.pulsePrimaryAmp, 0, level.pulseSecondaryAmp)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        }
    }

    fun vibrateRestFinished(context: Context, intensityKey: String? = null) {
        val level = intensityKey?.let { HapticIntensityOption.fromKey(it) } ?: cachedIntensity
        runCatching {
            val vibrator = obtainVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            val d1 = (175L * level.durationScale).toLong()
            val d2 = (260L * level.durationScale).toLong()
            val timings = longArrayOf(0L, d1, 85L, d2)
            val amplitudes = intArrayOf(0, level.pulsePrimaryAmp, 0, level.pulseSecondaryAmp)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        }
    }

    fun vibrateTick(context: Context, intensityKey: String? = null) {
        val level = intensityKey?.let { HapticIntensityOption.fromKey(it) } ?: cachedIntensity
        runCatching {
            val vibrator = obtainVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            val amp = if (vibrator.hasAmplitudeControl()) {
                level.tickAmp
            } else {
                VibrationEffect.DEFAULT_AMPLITUDE
            }
            vibrator.vibrate(VibrationEffect.createOneShot(level.tickMs, amp))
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
