package com.alva.music.playback

import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.provider.Settings
import android.util.Log
import com.alva.music.data.settings.SoundProfile

/**
 * Safe, non-breaking audio enhancement layer for Alva.
 * - Uses Android's Equalizer, BassBoost, and Virtualizer on global output mix (session 0)
 *   wrapped strictly in runCatching so OEMs that restrict session-0 effects never crash or stall audio.
 * - Also provides a direct shortcut to the phone's built-in Dolby Atmos / Equalizer panel.
 */
class AudioEnhancerController {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var initialized = false

    var isSupported: Boolean = false
        private set

    fun applyProfile(profile: SoundProfile) {
        if (profile == SoundProfile.BALANCED && !initialized) {
            // Don't even attach global audio effects when user keeps Balanced/Default
            return
        }
        ensureInitialized()
        if (!isSupported) return

        runCatching {
            val eq = equalizer
            if (eq != null) {
                val range = eq.bandLevelRange
                val min = range[0].toInt()
                val max = range[1].toInt()
                val bands = eq.numberOfBands.toInt()
                val curve = profile.bandLevelsDb(bands)
                for (i in 0 until bands) {
                    val mb = (curve[i] * 100f).toInt().coerceIn(min, max)
                    eq.setBandLevel(i.toShort(), mb.toShort())
                }
                eq.enabled = profile != SoundProfile.BALANCED
            }

            bassBoost?.let { bb ->
                bb.setStrength(profile.bassStrength.toShort())
                bb.enabled = profile.bassStrength > 0
            }

            virtualizer?.let { virt ->
                virt.setStrength(profile.virtualizerStrength.toShort())
                virt.enabled = profile.virtualizerStrength > 0
            }
        }.onFailure {
            Log.w(TAG, "Audio effect apply skipped on this device: ${it.message}")
        }
    }

    private fun ensureInitialized() {
        if (initialized) return
        initialized = true
        val okEq = runCatching {
            equalizer = Equalizer(0, 0).apply { enabled = false }
            true
        }.getOrDefault(false)

        val okBb = runCatching {
            bassBoost = BassBoost(0, 0).apply { enabled = false }
            true
        }.getOrDefault(false)

        @Suppress("DEPRECATION")
        val okVirt = runCatching {
            virtualizer = Virtualizer(0, 0).apply { enabled = false }
            true
        }.getOrDefault(false)

        isSupported = okEq || okBb || okVirt
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        initialized = false
        isSupported = false
    }

    companion object {
        private const val TAG = "AlvaAudioEnhancer"

        /**
         * Opens the device's built-in Dolby Atmos / Sound Effects / Equalizer panel if available,
         * otherwise falls back cleanly to Android Sound Settings.
         */
        fun openSystemDolbyPanel(context: Context): Boolean {
            val effectIntent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val openedEffect = runCatching {
                context.startActivity(effectIntent)
                true
            }.getOrDefault(false)
            if (openedEffect) return true

            val soundIntent = Intent(Settings.ACTION_SOUND_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return runCatching {
                context.startActivity(soundIntent)
                true
            }.getOrDefault(false)
        }
    }
}
