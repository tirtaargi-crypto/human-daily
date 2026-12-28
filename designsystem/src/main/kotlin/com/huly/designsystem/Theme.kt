package com.huly.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.huly.domain.DesignStyle

@Immutable
data class HulyColors(
    val background: Color, val surface: Color, val elevated: Color, val pressed: Color,
    val textPrimary: Color, val textSecondary: Color, val border: Color, val outline: Color,
    val shadow: Color, val highlight: Color, val accent: Color, val onAccent: Color,
    val accentSoft: Color, val gold: Color, val success: Color, val warning: Color, val error: Color,
    val dark: Boolean,
    /** 1 = clay, 0 = neumorphism. Animated so depth crossfades with color. */
    val clay: Float,
)

private val LocalHulyColors = compositionLocalOf<HulyColors> { error("HulyTheme missing") }

object Huly {
    val colors: HulyColors
        @Composable get() = LocalHulyColors.current
}

private val inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = inter, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val type = Typography(
    displayLarge = style(56, 64, FontWeight.SemiBold),
    displayMedium = style(44, 52, FontWeight.SemiBold),
    displaySmall = style(32, 40, FontWeight.SemiBold),
    headlineLarge = style(28, 36, FontWeight.SemiBold),
    headlineMedium = style(24, 32, FontWeight.SemiBold),
    headlineSmall = style(22, 28, FontWeight.SemiBold),
    titleLarge = style(20, 28, FontWeight.SemiBold),
    titleMedium = style(16, 24, FontWeight.Medium),
    titleSmall = style(14, 20, FontWeight.Medium),
    bodyLarge = style(16, 24),
    bodyMedium = style(14, 20),
    bodySmall = style(12, 16),
    labelLarge = style(14, 20, FontWeight.Medium),
    labelMedium = style(12, 16, FontWeight.Medium),
    labelSmall = style(11, 16, FontWeight.Medium),
)

@Composable
private fun animated(value: Long): Color {
    val color by animateColorAsState(Color(value), tween(350), label = "token")
    return color
}

@Composable
fun HulyTheme(style: DesignStyle, dark: Boolean, content: @Composable () -> Unit) {
    val p = paletteFor(style, dark)
    val clay by animateFloatAsState(if (style == DesignStyle.CLAY) 1f else 0f, tween(350), label = "clay")
    val c = HulyColors(
        animated(p.background), animated(p.surface), animated(p.elevated), animated(p.pressed),
        animated(p.textPrimary), animated(p.textSecondary), animated(p.border), animated(p.outline),
        animated(p.shadow), animated(p.highlight), animated(p.accent), animated(p.onAccent),
        animated(p.accentSoft), animated(p.gold), animated(p.success), animated(p.warning), animated(p.error),
        dark, clay,
    )
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = c.accent, onPrimary = c.onAccent,
        primaryContainer = c.accentSoft, onPrimaryContainer = c.textPrimary,
        secondary = c.accent, onSecondary = c.onAccent,
        secondaryContainer = c.accentSoft, onSecondaryContainer = c.textPrimary,
        background = c.background, onBackground = c.textPrimary,
        surface = c.surface, onSurface = c.textPrimary,
        surfaceVariant = c.pressed, onSurfaceVariant = c.textSecondary,
        surfaceContainerLowest = c.background, surfaceContainerLow = c.surface,
        surfaceContainer = c.elevated, surfaceContainerHigh = c.elevated,
        surfaceContainerHighest = c.pressed,
        outline = c.outline, outlineVariant = c.border, error = c.error,
        inverseSurface = c.textPrimary, inverseOnSurface = c.background, inversePrimary = c.accentSoft,
    )
    CompositionLocalProvider(LocalHulyColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = type, content = content)
    }
}
