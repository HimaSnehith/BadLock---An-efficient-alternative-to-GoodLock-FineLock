package com.dark.badlock.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Samsung One UI 7 brand accents
val SamsungBlue = Color(0xFF0381FE)
val SamsungBlueLight = Color(0xFF54A8FF)
val SamsungBlueGlow = Color(0xFF1A56DB)
val SamsungBlueContainerDark = Color(0xFF0D284D)
val SamsungBlueContainerLight = Color(0xFFE1EEFF)

val StatusGreen = Color(0xFF12B981)
val StatusGreenLight = Color(0xFF059669)
val StatusGreenContainerDark = Color(0xFF063A2A)
val StatusGreenContainerLight = Color(0xFFD1FAE5)

val StatusAmber = Color(0xFFF59E0B)
val StatusAmberLight = Color(0xFFD97706)
val StatusAmberContainerDark = Color(0xFF422905)
val StatusAmberContainerLight = Color(0xFFFEF3C7)

// BitChord-inspired OLED Dark surfaces
val DarkBackground = Color(0xFF000000)
val DarkSurface = Color(0xFF0C0D12)
val DarkCard = Color(0xFF14161D)
val DarkCardElevated = Color(0xFF1C1E26)
val DarkCardHighest = Color(0xFF262933)
val DarkBorder = Color(0xFF232630)
val DarkBorderSubtle = Color(0xFF1A1C24)
val DarkTextPrimary = Color(0xFFF5F6FA)
val DarkTextSecondary = Color(0xFF989CA8)
val DarkTextMuted = Color(0xFF636875)

// Crisp Light surfaces
val LightBackground = Color(0xFFF4F5F9)
val LightSurface = Color(0xFFFFFFFF)
val LightCard = Color(0xFFFFFFFF)
val LightCardElevated = Color(0xFFF1F3F8)
val LightCardHighest = Color(0xFFE5E8F0)
val LightBorder = Color(0xFFE2E5EE)
val LightBorderSubtle = Color(0xFFECEEF4)
val LightTextPrimary = Color(0xFF0B0D12)
val LightTextSecondary = Color(0xFF5C6270)
val LightTextMuted = Color(0xFF8C92A0)

/** Semantic theme-adaptive color tokens used across Badlock screens and glass components. */
@Immutable
data class BadlockExtendedColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val card: Color,
    val cardElevated: Color,
    val border: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentContainer: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val ambientGlowPrimary: Color,
    val ambientGlowWarning: Color,
)

val DarkExtendedColors = BadlockExtendedColors(
    isDark = true,
    background = DarkBackground,
    surface = DarkSurface,
    card = DarkCard,
    cardElevated = DarkCardElevated,
    border = Color.White.copy(alpha = 0.08f),
    borderSubtle = Color.White.copy(alpha = 0.05f),
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textMuted = DarkTextMuted,
    accent = SamsungBlue,
    accentSoft = SamsungBlueLight,
    accentContainer = SamsungBlueContainerDark,
    success = StatusGreen,
    successContainer = StatusGreenContainerDark,
    warning = StatusAmber,
    warningContainer = StatusAmberContainerDark,
    ambientGlowPrimary = SamsungBlue.copy(alpha = 0.22f),
    ambientGlowWarning = StatusAmber.copy(alpha = 0.16f),
)

val LightExtendedColors = BadlockExtendedColors(
    isDark = false,
    background = LightBackground,
    surface = LightSurface,
    card = LightCard,
    cardElevated = LightCardElevated,
    border = Color.Black.copy(alpha = 0.07f),
    borderSubtle = Color.Black.copy(alpha = 0.04f),
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    accent = SamsungBlue,
    accentSoft = SamsungBlue,
    accentContainer = SamsungBlueContainerLight,
    success = StatusGreenLight,
    successContainer = StatusGreenContainerLight,
    warning = StatusAmberLight,
    warningContainer = StatusAmberContainerLight,
    ambientGlowPrimary = SamsungBlue.copy(alpha = 0.12f),
    ambientGlowWarning = StatusAmber.copy(alpha = 0.12f),
)

val LocalBadlockColors = staticCompositionLocalOf { DarkExtendedColors }
