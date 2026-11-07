package com.example.neuroclean.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

// NeuroClean Brand Color Tokens
val NeuroCleanBlue = Color(0xFF2563EB)
val NeuroCleanBlueLight = Color(0xFF38BDF8)
val NeuroCleanDarkBg = Color(0xFF0F172A)
val NeuroCleanDarkCard = Color(0xFF1E293B)
val NeuroCleanDarkSurface = Color(0xFF1E293B)

data class NeuroCleanColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val cardBackground: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val border: Color,
    val primary: Color,
    val bottomBarBackground: Color,
    val bottomBarBorder: Color,
    val inputBackground: Color,
    val dialogBackground: Color,
    val cardBorder: Color = border,
    val inputBorder: Color = border,
    val primaryLight: Color = if (isDark) Color(0xFF1E3A8A) else Color(0xFFEFF6FF)
)

val LightAppColors = NeuroCleanColors(
    isDark = false,
    background = Color(0xFFF8FAFC),
    surface = Color.White,
    cardBackground = Color(0xFFF8FAFC),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B),
    border = Color(0xFFE2E8F0),
    primary = Color(0xFF2563EB),
    bottomBarBackground = Color.White.copy(alpha = 0.95f),
    bottomBarBorder = Color(0xFFE2E8F0),
    inputBackground = Color.White,
    dialogBackground = Color.White,
    cardBorder = Color(0xFFE2E8F0),
    inputBorder = Color(0xFFCBD5E1),
    primaryLight = Color(0xFFEFF6FF)
)

val DarkAppColors = NeuroCleanColors(
    isDark = true,
    background = Color(0xFF0F172A),
    surface = Color(0xFF1E293B),
    cardBackground = Color(0xFF1E293B),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFCBD5E1),
    textMuted = Color(0xFF94A3B8),
    border = Color(0xFF334155),
    primary = Color(0xFF38BDF8),
    bottomBarBackground = Color(0xFF1E293B).copy(alpha = 0.95f),
    bottomBarBorder = Color(0xFF334155),
    inputBackground = Color(0xFF1E293B),
    dialogBackground = Color(0xFF1E293B),
    cardBorder = Color(0xFF334155),
    inputBorder = Color(0xFF475569),
    primaryLight = Color(0xFF1E3A8A)
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }
