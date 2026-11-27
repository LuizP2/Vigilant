package com.vigilant.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import com.vigilant.core.model.AppTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val Sans = FontFamily.SansSerif
val MonoFamily = FontFamily.Monospace

private val VigilantTypography = Typography(
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = (-0.02).em),
    headlineSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = (-0.01).em),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 19.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 13.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 11.sp),
)

object VigilantTextStyles {
    val MetricHero = TextStyle(fontFamily = MonoFamily, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 32.sp)
    val MetricLarge = TextStyle(fontFamily = MonoFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
    val MetricMedium = TextStyle(fontFamily = MonoFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    val MetricSmall = TextStyle(fontFamily = MonoFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    val Mono = TextStyle(fontFamily = MonoFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp)
    val SectionLabel = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 0.06.em)
}

@Composable
fun VigilantTheme(theme: AppTheme = AppTheme.VERDE, content: @Composable () -> Unit) {
    val colors = VigilantPalettes.of(theme)
    val build = if (colors.isLight) ::lightScheme else ::darkScheme
    val scheme = build(colors)
    CompositionLocalProvider(LocalVigilantColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = VigilantTypography, content = content)
    }
}

private fun lightScheme(colors: VigilantColors) = lightColorScheme(
    primary = colors.accent, onPrimary = colors.onAccent, secondary = colors.accentSoft,
    background = colors.background, onBackground = colors.text, surface = colors.surface, onSurface = colors.text,
    surfaceVariant = colors.surfaceRaised, onSurfaceVariant = colors.textSecondary, outline = colors.outline,
    error = colors.danger, onError = colors.onAccent,
    surfaceContainer = colors.surface, surfaceContainerHigh = colors.surface,
)

private fun darkScheme(colors: VigilantColors) = darkColorScheme(
        primary = colors.accent,
        onPrimary = colors.onAccent,
        secondary = colors.accentSoft,
        background = colors.background,
        onBackground = colors.text,
        surface = colors.surface,
        onSurface = colors.text,
        surfaceVariant = colors.surfaceRaised,
        onSurfaceVariant = colors.textSecondary,
        outline = colors.outline,
        error = colors.danger,
        onError = colors.onAccent,
        surfaceContainer = colors.surface,
        surfaceContainerHigh = colors.surface,
    )

object Vigilant {
    val colors: VigilantColors
        @Composable @ReadOnlyComposable get() = LocalVigilantColors.current
}
