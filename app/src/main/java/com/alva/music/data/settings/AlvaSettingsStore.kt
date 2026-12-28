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
