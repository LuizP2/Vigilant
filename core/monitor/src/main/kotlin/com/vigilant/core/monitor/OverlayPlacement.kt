package com.vigilant.core.monitor

import android.view.Gravity
import com.vigilant.core.model.OverlayPosition

/** Window gravity and offsets for each overlay position; keeps clear of the system bars. */
data class OverlayPlacement(val gravity: Int, val xPx: Int, val yPx: Int) {
    companion object {
        private const val SIDE_DP = 8
        private const val TOP_DP = 48     // below the status bar
        private const val BOTTOM_DP = 56  // above the navigation bar

        fun of(position: OverlayPosition, density: Float): OverlayPlacement {
            val vertical = when (position) {
                OverlayPosition.TOP_START, OverlayPosition.TOP_CENTER, OverlayPosition.TOP_END -> Gravity.TOP
                OverlayPosition.MIDDLE_START, OverlayPosition.MIDDLE_END -> Gravity.CENTER_VERTICAL
                else -> Gravity.BOTTOM
            }
            val horizontal = when (position) {
                OverlayPosition.TOP_START, OverlayPosition.MIDDLE_START, OverlayPosition.BOTTOM_START -> Gravity.START
                OverlayPosition.TOP_END, OverlayPosition.MIDDLE_END, OverlayPosition.BOTTOM_END -> Gravity.END
                else -> Gravity.CENTER_HORIZONTAL
            }
            val x = if (horizontal == Gravity.CENTER_HORIZONTAL) 0 else SIDE_DP
            val y = when (vertical) { Gravity.TOP -> TOP_DP; Gravity.BOTTOM -> BOTTOM_DP; else -> 0 }
            return OverlayPlacement(vertical or horizontal, (x * density).toInt(), (y * density).toInt())
        }
    }
}
