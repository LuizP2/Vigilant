package com.vigilant.core.designsystem.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Stroke icons ported from the design's inline SVGs (24x24 viewport, 2px stroke). */
object VigilantIcons {
    val Refresh = icon("Refresh", "M21 12a9 9 0 1 1-2.64-6.36", "M21 3v6h-6")
    val Pulse = icon("Pulse", "M3 12h4l3-8 4 16 3-8h4")
    val Power = icon("Power", "M12 2v10", "M18.4 6.6a9 9 0 1 1-12.8 0")
    val Startup = icon("Startup", "M12 2v6", "M16.2 5.8a8 8 0 1 1-8.4 0")
    val Sliders = icon(
        "Sliders",
        "M4 6h10", "M18 6h2", "M14 6a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
        "M4 18h4", "M12 18h8", "M8 18a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
        "M4 12h2", "M10 12h10", "M6 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
    )
    val Sort = icon("Sort", "M3 6h18", "M6 12h12", "M10 18h4")
    val Lock = icon("Lock", "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2H7a2 2 0 0 1 -2 -2v-6a2 2 0 0 1 2 -2z", "M8 11V7a4 4 0 0 1 8 0v4")
    val Back = icon("Back", "M15 18l-6-6 6-6")
    val More = icon("More", "M12 5h.01", "M12 12h.01", "M12 19h.01")
    val Bolt = icon("Bolt", "M13 2L4 14h7l-1 8 9-12h-7z")
    val Close = icon("Close", "M6 6l12 12", "M18 6L6 18", width = 2.5f)
    val Check = icon("Check", "M5 12l5 5 9-10", width = 2.5f)
    val Alert = icon("Alert", "M12 8v5", "M12 17h.01", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", width = 2.5f)
    val Plus = icon("Plus", "M12 5v14", "M5 12h14")
    val Minus = icon("Minus", "M5 12h14")

    private fun icon(name: String, vararg paths: String, width: Float = 2f): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach { data ->
                addPath(
                    pathData = addPathNodes(data),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = width,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
