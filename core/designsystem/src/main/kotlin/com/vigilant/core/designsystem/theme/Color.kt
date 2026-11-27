package com.vigilant.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** "Verde Android" palette from the design canvas. Single source of truth for colors. */
object VerdeAndroid {
    val Background = Color(0xFF0A0F0C)
    val Surface = Color(0xFF111A15)
    val SurfaceRaised = Color(0xFF18241D)
    val SurfaceSelected = Color(0xFF13291D)
    val Outline = Color(0xFF24352B)
    val Text = Color(0xFFE3F2E8)
    val TextSecondary = Color(0xFF93AA9B)
    val Accent = Color(0xFF3DDC84)
    val AccentSoft = Color(0xFF7EEBB0)
    val AccentDeep = Color(0xFF14713F)
    val Warning = Color(0xFFF2C14E)
    val Danger = Color(0xFFFF6B6B)
    val DangerSurface = Color(0xFF2A1616)
    val DangerOutline = Color(0xFF472424)
    val WarningSurface = Color(0xFF33291A)
    val SuccessSurface = Color(0xFF16301F)
    val Scrim = Color(0xA8010409)
}

@Immutable
data class VigilantColors(
    val background: Color = VerdeAndroid.Background,
    val surface: Color = VerdeAndroid.Surface,
    val surfaceRaised: Color = VerdeAndroid.SurfaceRaised,
    val surfaceSelected: Color = VerdeAndroid.SurfaceSelected,
    val outline: Color = VerdeAndroid.Outline,
    val text: Color = VerdeAndroid.Text,
    val textSecondary: Color = VerdeAndroid.TextSecondary,
    val accent: Color = VerdeAndroid.Accent,
    val accentSoft: Color = VerdeAndroid.AccentSoft,
    val onAccent: Color = VerdeAndroid.Background,
    val warning: Color = VerdeAndroid.Warning,
    val warningSurface: Color = VerdeAndroid.WarningSurface,
    val danger: Color = VerdeAndroid.Danger,
    val dangerSurface: Color = VerdeAndroid.DangerSurface,
    val dangerOutline: Color = VerdeAndroid.DangerOutline,
    val successSurface: Color = VerdeAndroid.SuccessSurface,
    val scrim: Color = VerdeAndroid.Scrim,
    val success: Color = VerdeAndroid.AccentSoft,
    val inverseSurface: Color = VerdeAndroid.Text,
    val onInverse: Color = VerdeAndroid.Background,
    val inverseAccent: Color = VerdeAndroid.AccentDeep,
    /** Letter color on the pastel app avatars. */
    val onAvatar: Color = VerdeAndroid.Background,
    val isLight: Boolean = false,
)

val LocalVigilantColors = staticCompositionLocalOf { VigilantColors() }

/** Deterministic avatar tint per package, picked from a palette that reads on the dark ground. */
private val AvatarTints = listOf(
    0xFF7EEBB0, 0xFFE39AC4, 0xFFFFA198, 0xFF7EE2A8, 0xFF56D364,
    0xFFF0C674, 0xFFF8A07B, 0xFF79B8FF, 0xFFFFB86B, 0xFFF0E27A, 0xFFC9D1D9,
).map { Color(it) }

fun avatarTint(key: String): Color = AvatarTints[(key.hashCode() and Int.MAX_VALUE) % AvatarTints.size]
