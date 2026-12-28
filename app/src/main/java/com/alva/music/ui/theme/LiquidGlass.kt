package com.alva.music.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alva.music.data.settings.GlassTint
import com.alva.music.data.settings.LiquidGlassConfig

val LocalLiquidGlass = staticCompositionLocalOf { LiquidGlassConfig() }

@Composable
fun glassTintColor(tint: GlassTint, isDark: Boolean): Color {
    return when (tint) {
        GlassTint.CLEAR -> if (isDark) Color(0xFFD8E2EE) else Color(0xFFFFFFFF)
        GlassTint.ROSE -> Color(0xFFFA233B)
        GlassTint.OCEAN -> Color(0xFF2EA8FF)
        GlassTint.MIDNIGHT -> Color(0xFF6B5CE7)
    }
}

/**
 * Applies Alva's adjustable Liquid Glass texture:
 * - Translucent frosted tint scaled by [LiquidGlassConfig.intensity]
 * - Multi-stop diagonal specular liquid sheen
 * - Hairline refractive glass rim border scaled by [LiquidGlassConfig.borderGlow]
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    fallbackColor: Color = AlvaTheme.colors.lcdBackground,
    borderWidth: Dp = 1.dp,
    darkOverlay: Boolean = false
): Modifier {
    val glass = LocalLiquidGlass.current
    val colors = AlvaTheme.colors
    val useDarkBase = darkOverlay || colors.isDark

    if (!glass.enabled || glass.intensity <= 0.01f) {
        return this
            .clip(shape)
            .background(fallbackColor)
            .border(0.75.dp, colors.subtleDivider, shape)
    }

    val intensity = glass.intensity.coerceIn(0f, 1f)
    val rim = glass.borderGlow.coerceIn(0f, 1f)
    val tintColor = glassTintColor(glass.tint, useDarkBase)

    val baseFill = if (useDarkBase) {
        Color(0xFF1C1C22).copy(alpha = (0.42f + intensity * 0.42f).coerceIn(0.35f, 0.88f))
    } else {
        Color(0xFFF6F7FB).copy(alpha = (0.55f + intensity * 0.34f).coerceIn(0.50f, 0.92f))
    }

    val tintOverlayAlpha = when (glass.tint) {
        GlassTint.CLEAR -> intensity * (if (useDarkBase) 0.11f else 0.20f)
        else -> intensity * (if (useDarkBase) 0.18f else 0.12f)
    }

    val sheenTopAlpha = intensity * (if (useDarkBase) 0.22f else 0.55f)
    val sheenMidAlpha = intensity * (if (useDarkBase) 0.05f else 0.14f)
    val rimTopAlpha = (0.14f + rim * (if (useDarkBase) 0.42f else 0.65f)).coerceIn(0f, 0.85f)
    val rimBottomAlpha = (0.04f + rim * (if (useDarkBase) 0.12f else 0.20f)).coerceIn(0f, 0.35f)

    return this
        .clip(shape)
        .background(baseFill)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    tintColor.copy(alpha = tintOverlayAlpha + sheenTopAlpha * 0.45f),
                    tintColor.copy(alpha = tintOverlayAlpha * 0.45f),
                    Color.Transparent
                )
            )
        )
        .drawWithContent {
            drawContent()
            // Liquid specular top-left highlight gliding across the surface
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = sheenTopAlpha),
                        Color.White.copy(alpha = sheenMidAlpha),
                        Color.Transparent,
                        Color.White.copy(alpha = sheenMidAlpha * 0.7f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.95f, size.height * 0.95f)
                )
            )
        }
        .border(
            width = borderWidth,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = rimTopAlpha),
                    tintColor.copy(alpha = rimBottomAlpha + tintOverlayAlpha * 0.5f),
                    Color.White.copy(alpha = rimBottomAlpha)
                )
            ),
            shape = shape
        )
}
