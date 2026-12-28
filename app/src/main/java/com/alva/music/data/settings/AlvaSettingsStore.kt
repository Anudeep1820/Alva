package com.alva.music.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File

enum class GlassTint(val id: String, val label: String) {
    CLEAR("clear", "Clear"),
    ROSE("rose", "Rose"),
    OCEAN("ocean", "Ocean"),
    MIDNIGHT("midnight", "Midnight");

    companion object {
        fun fromId(id: String?): GlassTint = entries.firstOrNull { it.id == id } ?: CLEAR
    }
}

enum class SoundProfile(
    val id: String,
    val label: String,
    val subtitle: String,
    val bassStrength: Int,
    val virtualizerStrength: Int
) {
    BALANCED("balanced", "Balanced", "Original stereo output", 0, 0),
    DOLBY_WIDE("dolby_wide", "Spatial Wide", "Dolby-style wide stage & warmth", 380, 720),
    BASS_BOOST("bass_boost", "Deep Bass", "Rich low-end punch", 650, 220),
    VOCAL_CLARITY("vocal", "Vocal Clarity", "Crisp mids & clear lyrics", 120, 320),
    TREBLE_AIR("air", "Bright Air", "Extra sparkle & detail", 180, 480);

    fun bandLevelsDb(bandCount: Int): List<Float> {
        if (bandCount <= 0) return emptyList()
        val fiveBand = when (this) {
            BALANCED -> listOf(0f, 0f, 0f, 0f, 0f)
            DOLBY_WIDE -> listOf(3.5f, 1.5f, 0.5f, 2.5f, 4.0f)
            BASS_BOOST -> listOf(5.5f, 3.5f, 0.5f, 0.0f, 1.0f)
            VOCAL_CLARITY -> listOf(-1.0f, 1.0f, 4.0f, 3.0f, 1.0f)
            TREBLE_AIR -> listOf(0.5f, 0.5f, 1.5f, 3.5f, 5.0f)
        }
        if (bandCount == 5) return fiveBand
        return List(bandCount) { i ->
            val pos = (i.toFloat() / (bandCount - 1).coerceAtLeast(1)) * 4f
            val lo = pos.toInt().coerceIn(0, 4)
            val hi = (lo + 1).coerceIn(0, 4)
            val frac = pos - lo
            fiveBand[lo] + (fiveBand[hi] - fiveBand[lo]) * frac
        }
    }

    companion object {
        fun fromId(id: String?): SoundProfile = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

data class LiquidGlassConfig(
    val enabled: Boolean = true,
    val intensity: Float = 0.65f,
    val borderGlow: Float = 0.70f,
    val tint: GlassTint = GlassTint.CLEAR
)

class AlvaSettingsStore(context: Context) {

    private val storageFile = File(context.filesDir, "alva_settings.json")

    private val _liquidGlass = MutableStateFlow(LiquidGlassConfig())
    val liquidGlass: StateFlow<LiquidGlassConfig> = _liquidGlass.asStateFlow()

    private val _soundProfile = MutableStateFlow(SoundProfile.BALANCED)
    val soundProfile: StateFlow<SoundProfile> = _soundProfile.asStateFlow()

    init {
        load()
    }

    fun setEnabled(enabled: Boolean) {
        update { it.copy(enabled = enabled) }
    }

    fun setIntensity(intensity: Float) {
        update { it.copy(intensity = intensity.coerceIn(0f, 1f)) }
    }

    fun setBorderGlow(borderGlow: Float) {
        update { it.copy(borderGlow = borderGlow.coerceIn(0f, 1f)) }
    }

    fun setTint(tint: GlassTint) {
        update { it.copy(tint = tint) }
    }

    fun setSoundProfile(profile: SoundProfile) {
        _soundProfile.value = profile
        save()
    }

    fun resetDefaults() {
        _liquidGlass.value = LiquidGlassConfig()
        save()
    }

    private fun update(transform: (LiquidGlassConfig) -> LiquidGlassConfig) {
        _liquidGlass.value = transform(_liquidGlass.value)
        save()
    }

    private fun load() {
        runCatching {
            if (!storageFile.exists()) return
            val json = JSONObject(storageFile.readText())
            _liquidGlass.value = LiquidGlassConfig(
                enabled = json.optBoolean("enabled", true),
                intensity = json.optDouble("intensity", 0.65).toFloat().coerceIn(0f, 1f),
                borderGlow = json.optDouble("borderGlow", 0.70).toFloat().coerceIn(0f, 1f),
                tint = GlassTint.fromId(json.optString("tint"))
            )
            _soundProfile.value = SoundProfile.fromId(json.optString("soundProfile"))
        }
    }

    private fun save() {
        runCatching {
            val c = _liquidGlass.value
            val json = JSONObject().apply {
                put("enabled", c.enabled)
                put("intensity", c.intensity.toDouble())
                put("borderGlow", c.borderGlow.toDouble())
                put("tint", c.tint.id)
                put("soundProfile", _soundProfile.value.id)
            }
            val tmp = File(storageFile.parentFile, "alva_settings.json.tmp")
            tmp.writeText(json.toString())
            if (!tmp.renameTo(storageFile)) {
                storageFile.writeText(json.toString())
                tmp.delete()
            }
        }
    }
}
