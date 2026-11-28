package com.vigilant.core.monitor

import com.vigilant.core.model.OverlayPosition

data class OverlayPlacement(val gravity: Int, val xPx: Int, val yPx: Int) {
    companion object {
        fun of(position: OverlayPosition, density: Float): OverlayPlacement = TODO()
    }
}
