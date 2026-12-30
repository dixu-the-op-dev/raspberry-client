package com.raspberry.client.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.raspberry.client.data.ThemeMode

@Immutable
data class RaspberryColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val borderHighlight: Color,
    val divider: Color,
    val accent: Color,
    val accentSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val switchOffTrack: Color
)

val RaspberryPink = Color(0xFFE11D62)
val RaspberryPinkBright = Color(0xFFF43F7A)

private fun darkPalette(ramSaverMode: Boolean) = RaspberryColors(
    isDark = true,
    background = Color(0xFF0B0D12),
    surface = if (ramSaverMode) Color(0xFF151821) else Color(0xC7181C26), // 78% alpha when not in RAM saver
    surfaceElevated = if (ramSaverMode) Color(0xFF1B1F2B) else Color(0xD91E2330),
    border = Color(0x1FFFFFFF), // rgba(255,255,255,0.12)
    borderHighlight = Color(0x2EFFFFFF),
    divider = Color(0x14FFFFFF),
    accent = RaspberryPink,
    accentSoft = Color(0x28E11D62),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFA6B0C0),
    textTertiary = Color(0xFF6B7485),
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFFB7185),
    switchOffTrack = Color(0xFF2B3140)
)

private fun lightPalette(ramSaverMode: Boolean) = RaspberryColors(
    isDark = false,
    background = Color(0xFFF2F4F8),
    surface = if (ramSaverMode) Color(0xFFFFFFFF) else Color(0xE8FFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    border = Color(0x1A0F172A),
    borderHighlight = Color(0x280F172A),
    divider = Color(0x120F172A),
    accent = RaspberryPink,
    accentSoft = Color(0x1CE11D62),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF526071),
    textTertiary = Color(0xFF7B8798),
    success = Color(0xFF059669),
    warning = Color(0xFFD97706),
    danger = Color(0xFFE11D48),
    switchOffTrack = Color(0xFFD8DEE8)
)

val LocalRaspberryColors = staticCompositionLocalOf { darkPalette(ramSaverMode = true) }

val RaspberryTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp
    )
)

@Composable
fun RaspberryTheme(
    themeMode: ThemeMode,
    ramSaverMode: Boolean,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (isDark) darkPalette(ramSaverMode) else lightPalette(ramSaverMode)
    val m3Scheme = if (isDark) {
        darkColorScheme(
            primary = palette.accent,
            background = palette.background,
            surface = palette.surface,
            onPrimary = Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            background = palette.background,
            surface = palette.surface,
            onPrimary = Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    }

    CompositionLocalProvider(LocalRaspberryColors provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = RaspberryTypography,
            content = content
        )
    }
}

object RaspberryThemeDefaults {
    val colors: RaspberryColors
        @Composable get() = LocalRaspberryColors.current
}
