package com.vigilant.core.monitor

import android.view.Gravity
import com.google.common.truth.Truth.assertThat
import com.vigilant.core.model.OverlayPosition
import org.junit.Test

class OverlayPlacementTest {
    @Test fun everyPositionMapsToItsGravity() {
        val expected = mapOf(
            OverlayPosition.TOP_START to (Gravity.TOP or Gravity.START),
            OverlayPosition.TOP_CENTER to (Gravity.TOP or Gravity.CENTER_HORIZONTAL),
            OverlayPosition.TOP_END to (Gravity.TOP or Gravity.END),
            OverlayPosition.MIDDLE_START to (Gravity.CENTER_VERTICAL or Gravity.START),
            OverlayPosition.MIDDLE_END to (Gravity.CENTER_VERTICAL or Gravity.END),
            OverlayPosition.BOTTOM_START to (Gravity.BOTTOM or Gravity.START),
            OverlayPosition.BOTTOM_CENTER to (Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL),
            OverlayPosition.BOTTOM_END to (Gravity.BOTTOM or Gravity.END),
        )
        assertThat(expected.keys).containsExactlyElementsIn(OverlayPosition.entries)
        expected.forEach { (pos, gravity) -> assertThat(OverlayPlacement.of(pos, density = 1f).gravity).isEqualTo(gravity) }
    }

    /** Clear of the status bar on top and of the navigation bar at the bottom; no offset where centered. */
    @Test fun marginsScaleWithDensityAndRespectSystemBars() {
        val topStart = OverlayPlacement.of(OverlayPosition.TOP_START, density = 2f)
        assertThat(topStart.xPx).isEqualTo(16)
        assertThat(topStart.yPx).isEqualTo(96)

        val bottomCenter = OverlayPlacement.of(OverlayPosition.BOTTOM_CENTER, density = 2f)
        assertThat(bottomCenter.xPx).isEqualTo(0)
        assertThat(bottomCenter.yPx).isEqualTo(112)

        assertThat(OverlayPlacement.of(OverlayPosition.MIDDLE_END, density = 3f).yPx).isEqualTo(0)
    }
}
