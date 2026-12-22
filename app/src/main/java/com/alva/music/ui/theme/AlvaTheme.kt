package com.alva.music.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class AlvaColors(
    val accent: Color,
    val accentSoft: Color,
    val accentHover: Color,
    val windowBackground: Color,
    val sidebarBackground: Color,
    val transportBarBackground: Color,
    val lcdBackground: Color,
    val contentBackground: Color,
    val subtleCard: Color,
    val subtleDivider: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val selectedSidebarRow: Color,
    val isDark: Boolean
)

val AlvaAccent = Color(0xFFFA233B)
val AlvaAccentSoft = Color(0xFFFA233B).copy(alpha = 0.14f)
val AlvaAccentHover = Color(0xFFFF3C52)

private val DarkAlvaColors = AlvaColors(
    accent = AlvaAccent,
    accentSoft = AlvaAccentSoft,
    accentHover = AlvaAccentHover,
    windowBackground = Color(0xFF1C1C1E),
    sidebarBackground = Color(0xFF242426),
    transportBarBackground = Color(0xE628282B),
    lcdBackground = Color(0xFF323236),
    contentBackground = Color(0xFF1C1C1E),
    subtleCard = Color.White.copy(alpha = 0.055f),
    subtleDivider = Color.White.copy(alpha = 0.095f),
    primaryText = Color(0xFFF5F5F7),
    secondaryText = Color(0xFF98989D),
    selectedSidebarRow = Color.White.copy(alpha = 0.11f),
    isDark = true
)

private val LightAlvaColors = AlvaColors(
    accent = AlvaAccent,
    accentSoft = AlvaAccentSoft,
    accentHover = AlvaAccentHover,
    windowBackground = Color(0xFFFFFFFF),
    sidebarBackground = Color(0xFFF2F2F7),
    transportBarBackground = Color(0xEBFAFAFC),
    lcdBackground = Color(0xFFEFEFF4),
    contentBackground = Color(0xFFFFFFFF),
    subtleCard = Color.Black.copy(alpha = 0.045f),
    subtleDivider = Color.Black.copy(alpha = 0.09f),
    primaryText = Color(0xFF1C1C1E),
    secondaryText = Color(0xFF6E6E73),
    selectedSidebarRow = Color.Black.copy(alpha = 0.09f),
    isDark = false
)

val LocalAlvaColors = staticCompositionLocalOf { DarkAlvaColors }

object AlvaTheme {
    val colors: AlvaColors
        @Composable get() = LocalAlvaColors.current
}

@Composable
fun AlvaAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val alvaColors = if (darkTheme) DarkAlvaColors else LightAlvaColors
    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = AlvaAccent,
            onPrimary = Color.White,
            secondary = AlvaAccent,
            background = alvaColors.windowBackground,
            surface = alvaColors.sidebarBackground,
            onBackground = alvaColors.primaryText,
            onSurface = alvaColors.primaryText,
            surfaceVariant = alvaColors.lcdBackground,
            onSurfaceVariant = alvaColors.secondaryText,
            outline = alvaColors.subtleDivider
        )
    } else {
        lightColorScheme(
            primary = AlvaAccent,
            onPrimary = Color.White,
            secondary = AlvaAccent,
            background = alvaColors.windowBackground,
            surface = alvaColors.sidebarBackground,
            onBackground = alvaColors.primaryText,
            onSurface = alvaColors.primaryText,
            surfaceVariant = alvaColors.lcdBackground,
            onSurfaceVariant = alvaColors.secondaryText,
            outline = alvaColors.subtleDivider
        )
    }

    CompositionLocalProvider(LocalAlvaColors provides alvaColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            content = content
        )
    }
}
