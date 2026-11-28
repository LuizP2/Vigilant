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
    val Game = icon(
        "Game", "M6 11h4", "M8 9v4", "M15 12h.01", "M18 10h.01",
        "M17.32 5H6.68a4 4 0 0 0-3.978 3.59c-.006.052-.01.101-.017.152C2.604 9.416 2 14.456 2 16a3 3 0 0 0 3 3c1 0 1.5-.5 2-1l1.414-1.414A2 2 0 0 1 9.828 16h4.344a2 2 0 0 1 1.414.586L17 18c.5.5 1 1 2 1a3 3 0 0 0 3-3c0-1.545-.604-6.584-.685-7.258-.007-.05-.011-.1-.017-.151A4 4 0 0 0 17.32 5z",
    )
    val Camera = icon(
        "Camera",
        "M14.5 4h-5L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-3l-2.5-3z",
        "M9 13a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
    )
    val Focus = icon(
        "Focus",
        "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0",
        "M6 12a6 6 0 1 0 12 0a6 6 0 1 0 -12 0",
        "M10 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0",
    )
    val Battery = icon("Battery", "M4 7h12a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2H4a2 2 0 0 1 -2 -2V9a2 2 0 0 1 2 -2z", "M22 11v2", "M6 11v2")
    val Music = icon("Music", "M9 18V5l12-2v13", "M3 18a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M15 16a3 3 0 1 0 6 0a3 3 0 1 0 -6 0")
    val Sparkle = icon("Sparkle", "M12 3l1.9 5.8 5.8 1.9 -5.8 1.9L12 18.4l-1.9 -5.8 -5.8 -1.9 5.8 -1.9z", "M19 17v4", "M17 19h4")
    val Trash = icon("Trash", "M3 6h18", "M8 6V4h8v2", "M19 6l-1 14H6L5 6")
    val Folder = icon("Folder", "M3 7a2 2 0 0 1 2 -2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2H5a2 2 0 0 1 -2 -2z")
    val File = icon("File", "M14 3H7a2 2 0 0 0 -2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2 -2V8z", "M14 3v5h5")
    val Chevron = icon("Chevron", "M9 6l6 6 -6 6")
    val Info = icon("Info", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", "M12 16v-4", "M12 8h.01")
    val Modes = icon("Modes", "M12 3l1.9 5.8 5.8 1.9 -5.8 1.9L12 18.4l-1.9 -5.8 -5.8 -1.9 5.8 -1.9z")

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
