package com.huly.designsystem

import com.huly.domain.DesignStyle

/** Raw ARGB tokens. Pure Kotlin so contrast can be unit tested without Android. */
data class Palette(
    val background: Long,
    val surface: Long,
    val elevated: Long,
    val pressed: Long,
    val textPrimary: Long,
    val textSecondary: Long,
    val border: Long,
    val outline: Long,
    val shadow: Long,
    val highlight: Long,
    val accent: Long,
    val onAccent: Long,
    val accentSoft: Long,
    val gold: Long,
    val success: Long,
    val warning: Long,
    val error: Long,
)

private val clayLight = Palette(
    background = 0xFFF3F0E8, surface = 0xFFF9F7F1, elevated = 0xFFFFFDF8, pressed = 0xFFE8E4D8,
    textPrimary = 0xFF252C27, textSecondary = 0xFF525C55, border = 0xFFDDD8CA, outline = 0xFF727B72,
    shadow = 0xFF7D7158, highlight = 0xFFFFFFFF, accent = 0xFF344C3D, onAccent = 0xFFF3F0E8,
    accentSoft = 0xFFDCE6D9, gold = 0xFFB8A47A, success = 0xFF2F6B3F, warning = 0xFF75560F, error = 0xFF9B3830,
)

private val clayDark = Palette(
    background = 0xFF171D19, surface = 0xFF212923, elevated = 0xFF29322B, pressed = 0xFF141A16,
    textPrimary = 0xFFEEF0E9, textSecondary = 0xFFB3BCB3, border = 0xFF323C35, outline = 0xFF7D897F,
    shadow = 0xFF000000, highlight = 0xFF506154, accent = 0xFFA3BCA3, onAccent = 0xFF15211A,
    accentSoft = 0xFF33453A, gold = 0xFFB8A47A, success = 0xFF9CC79F, warning = 0xFFD9BE82, error = 0xFFF0A096,
)

private val neuLight = clayLight.copy(
    background = 0xFFECEBE3, surface = 0xFFECEBE3, elevated = 0xFFECEBE3, pressed = 0xFFE3E2D9,
    textSecondary = 0xFF4E574F, outline = 0xFF6C746C, shadow = 0xFFA3A08C,
)

private val neuDark = clayDark.copy(
    background = 0xFF222A24, surface = 0xFF222A24, elevated = 0xFF222A24, pressed = 0xFF1D241F,
    shadow = 0xFF0A0E0B, highlight = 0xFF364339,
)

fun paletteFor(style: DesignStyle, dark: Boolean): Palette = when (style) {
    DesignStyle.CLAY -> if (dark) clayDark else clayLight
    DesignStyle.NEU -> if (dark) neuDark else neuLight
}
