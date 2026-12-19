package com.beastmode.gym.ui.util

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.beastmode.gym.R

enum class NotificationToneOption(
    val key: String,
    val label: String,
    val rawResId: Int
) {
    PULSE("PULSE", "Pulso Agudo", R.raw.tone_pulse),
    CYBER("CYBER", "Doble Beep", R.raw.tone_cyber),
    TITANIUM("TITANIUM", "Titanio", R.raw.tone_titanium),
    BEAST("BEAST", "Alerta Bestia", R.raw.tone_beast);

    companion object {
        fun fromKey(key: String?): NotificationToneOption {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PULSE
        }
    }
}

/**
 * Plays crisp high-frequency notification tones using [SoundPool] with
 * [AudioAttributes.USAGE_ASSISTANCE_SONIFICATION] and ZERO AudioFocus requests,
 * ensuring heavy background music (rock/metal/techno) NEVER pauses or ducks.
 */
object BeastSoundManager {

    private var soundPool: SoundPool? = null
    private val soundIdByTone = mutableMapOf<NotificationToneOption, Int>()
    private val loadedSampleIds = mutableSetOf<Int>()
    private var pendingPlaySampleId: Int? = null

    @Synchronized
    private fun ensureInitialized(context: Context): SoundPool {
        val existing = soundPool
        if (existing != null) return existing

        val appCtx = context.applicationContext
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val pool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(attrs)
            .build()

        pool.setOnLoadCompleteListener { sp, sampleId, status ->
            if (status == 0) {
                synchronized(this) {
                    loadedSampleIds.add(sampleId)
                    if (pendingPlaySampleId == sampleId) {
                        pendingPlaySampleId = null
                        sp.play(sampleId, 1.0f, 1.0f, 1, 0, 1.0f)
                    }
                }
            }
        }

        NotificationToneOption.entries.forEach { tone ->
            val sampleId = pool.load(appCtx, tone.rawResId, 1)
            soundIdByTone[tone] = sampleId
        }

        soundPool = pool
        return pool
    }

    fun warmUp(context: Context) {
        runCatching { ensureInitialized(context) }
    }

    @Synchronized
    fun playTone(context: Context, toneKey: String?) {
        runCatching {
            val pool = ensureInitialized(context)
            val option = NotificationToneOption.fromKey(toneKey)
            val sampleId = soundIdByTone[option] ?: return
            if (sampleId in loadedSampleIds) {
                pool.play(sampleId, 1.0f, 1.0f, 1, 0, 1.0f)
            } else {
                pendingPlaySampleId = sampleId
            }
        }
    }
}
