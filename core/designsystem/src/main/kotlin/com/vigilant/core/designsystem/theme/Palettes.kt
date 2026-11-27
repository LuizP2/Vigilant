package com.vigilant.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.vigilant.core.model.AppTheme

/**
 * Every palette from the design canvas. Tokens not drawn in the canvas (warning/success
 * surfaces) are derived by tinting the background, so each theme stays self-consistent.
 */
object VigilantPalettes {
    fun of(theme: AppTheme): VigilantColors = when (theme) {
        AppTheme.VERDE -> VigilantColors()
        AppTheme.AZUL -> dark(
            background = 0xFF0D1117, surface = 0xFF161B22, raised = 0xFF1F2630, selected = 0xFF1C2A3D, outline = 0xFF2A3340,
            text = 0xFFE6EDF3, secondary = 0xFF9BA7B4, accent = 0xFF58A6FF, accentSoft = 0xFF79B8FF, success = 0xFF3FB950,
            warning = 0xFFF0A04B, danger = 0xFFFF7B72, dangerSurface = 0xFF22181A, dangerOutline = 0xFF3A2A2C, inverseAccent = 0xFF0550AE,
        )
        AppTheme.ROXO -> dark(
            background = 0xFF0E0A12, surface = 0xFF17111F, raised = 0xFF211A2C, selected = 0xFF241A3A, outline = 0xFF33284A,
            text = 0xFFEDE7F6, secondary = 0xFFA99BBF, accent = 0xFF9D6BFF, accentSoft = 0xFFC3A6FF, success = 0xFF6EE7B7,
            warning = 0xFFF0A04B, danger = 0xFFFF7B9C, dangerSurface = 0xFF2A1520, dangerOutline = 0xFF4A2433, inverseAccent = 0xFF5B2DC9,
        )
        AppTheme.CIANO -> dark(
            background = 0xFF071318, surface = 0xFF0D1D24, raised = 0xFF13272F, selected = 0xFF0E2E38, outline = 0xFF1F3A45,
            text = 0xFFE0F4F8, secondary = 0xFF8FB0BA, accent = 0xFF22D3EE, accentSoft = 0xFF67E8F9, success = 0xFF34D399,
            warning = 0xFFFBBF24, danger = 0xFFFB7185, dangerSurface = 0xFF2A141B, dangerOutline = 0xFF47232E, inverseAccent = 0xFF0E7490,
        )
        AppTheme.AMBAR -> dark(
            background = 0xFF12100D, surface = 0xFF1B1814, raised = 0xFF25211B, selected = 0xFF2E2416, outline = 0xFF383128,
            text = 0xFFF3EDE4, secondary = 0xFFADA391, accent = 0xFFFFA94D, accentSoft = 0xFFFFC98A, success = 0xFF69DB7C,
            warning = 0xFFFFD43B, danger = 0xFFFF6B6B, dangerSurface = 0xFF2B1715, dangerOutline = 0xFF4A2623, inverseAccent = 0xFFA04E00,
        )
        AppTheme.MAGENTA -> dark(
            background = 0xFF110B14, surface = 0xFF1A1120, raised = 0xFF24182B, selected = 0xFF33162A, outline = 0xFF3A2843,
            text = 0xFFF5E9F7, secondary = 0xFFB49DBB, accent = 0xFFFF5FA2, accentSoft = 0xFFFF9CC6, success = 0xFF5EEAD4,
            warning = 0xFFFFB86B, danger = 0xFFFF8A5C, dangerSurface = 0xFF2D1812, dangerOutline = 0xFF4D2A1E, inverseAccent = 0xFFB0105A,
        )
        AppTheme.CLARO -> {
            val bg = Color(0xFFF6F7F9)
            VigilantColors(
                background = bg, surface = Color(0xFFFFFFFF), surfaceRaised = Color(0xFFEEF1F5), surfaceSelected = Color(0xFFE7ECFF),
                outline = Color(0xFFD9DEE5), text = Color(0xFF14181F), textSecondary = Color(0xFF5A6472),
                accent = Color(0xFF3B5BDB), accentSoft = Color(0xFF748FFC), onAccent = Color(0xFFFFFFFF), success = Color(0xFF2B8A3E),
                warning = Color(0xFFB8590A), warningSurface = Color(0xFFFFF1E3), danger = Color(0xFFC92A5A),
                dangerSurface = Color(0xFFFDECEF), dangerOutline = Color(0xFFF6C9D5), successSurface = Color(0xFFE6F4EA),
                scrim = Color(0x66141820), inverseSurface = Color(0xFF14181F), onInverse = bg, inverseAccent = Color(0xFF91A7FF),
                onAvatar = Color(0xFF14181F), isLight = true,
            )
        }
    }

    private fun dark(
        background: Long, surface: Long, raised: Long, selected: Long, outline: Long, text: Long, secondary: Long,
        accent: Long, accentSoft: Long, success: Long, warning: Long, danger: Long,
        dangerSurface: Long, dangerOutline: Long, inverseAccent: Long,
    ): VigilantColors {
        val bg = Color(background)
        return VigilantColors(
            background = bg, surface = Color(surface), surfaceRaised = Color(raised), surfaceSelected = Color(selected),
            outline = Color(outline), text = Color(text), textSecondary = Color(secondary), accent = Color(accent),
            accentSoft = Color(accentSoft), onAccent = bg, success = Color(success), warning = Color(warning),
            warningSurface = lerp(bg, Color(warning), 0.16f), danger = Color(danger), dangerSurface = Color(dangerSurface),
            dangerOutline = Color(dangerOutline), successSurface = lerp(bg, Color(success), 0.16f),
            scrim = Color(0xA8010409), inverseSurface = Color(text), onInverse = bg, inverseAccent = Color(inverseAccent),
            onAvatar = bg,
        )
    }
}
