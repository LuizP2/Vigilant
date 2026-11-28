package com.vigilant.core.monitor

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Choreographer
import android.view.WindowManager
import android.widget.TextView
import com.vigilant.core.model.DeviceSnapshot
import com.vigilant.core.model.OverlayMetric
import com.vigilant.core.model.OverlayPosition
import com.vigilant.core.model.UserSettings
import com.vigilant.core.domain.OverlayText

/**
 * Small always-on-top readout of CPU/RAM/temperature and, optionally, the display frame rate.
 * Plain View: no Compose runtime in a window. Must be used from the main thread.
 *
 * FPS is what the display delivers (Choreographer vsync); reading another app's own frame
 * rate needs SurfaceFlinger access (root/ADB), which unprivileged apps do not have.
 */
internal class FloatingMonitor(private val context: Context) {
    private val wm = context.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val meter = FpsMeter()
    private var view: TextView? = null
    private var snapshot: DeviceSnapshot? = null
    private var fpsEnabled = false
    private var metrics: Set<OverlayMetric> = UserSettings.DEFAULT_OVERLAY_METRICS
    private var position: OverlayPosition? = null
    private var painted = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            meter.onFrame(frameTimeNanos)
            if (fpsEnabled && view != null) Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private val ticker = object : Runnable {
        override fun run() {
            render()
            if (fpsEnabled && view != null) handler.postDelayed(this, TICK_MS)
        }
    }

    fun show(snapshot: DeviceSnapshot, metrics: Set<OverlayMetric>, position: OverlayPosition, hot: Boolean = false) {
        if (!Settings.canDrawOverlays(context)) return hide()
        this.snapshot = snapshot
        this.metrics = metrics
        val v = view ?: create(position).also { view = it; this.position = position }
        if (position != this.position) move(v, position)
        paint(v, hot)
        // Frame callbacks only run while FPS is actually displayed.
        val showFps = OverlayMetric.FPS in metrics
        if (showFps && !fpsEnabled) startFps() else if (!showFps && fpsEnabled) stopFps()
        render()
    }

    /** Red while overheating (≥ 70 °C), the normal green otherwise. */
    private fun paint(v: TextView, hot: Boolean) {
        if (hot == painted) return
        val density = context.resources.displayMetrics.density
        (v.background as? GradientDrawable)?.apply {
            setColor(if (hot) 0xF0B3261E.toInt() else 0xE6111A15.toInt())
            setStroke(density.toInt().coerceAtLeast(1), if (hot) 0xFFFFB4AB.toInt() else 0xFF3DDC84.toInt())
        }
        v.setTextColor(if (hot) 0xFFFFFFFF.toInt() else 0xFFE3F2E8.toInt())
        painted = hot
    }

    private fun move(v: TextView, position: OverlayPosition) {
        val params = v.layoutParams as? WindowManager.LayoutParams ?: return
        apply(params, position)
        runCatching { wm.updateViewLayout(v, params) }
        this.position = position
    }

    private fun apply(params: WindowManager.LayoutParams, position: OverlayPosition) {
        val placement = OverlayPlacement.of(position, context.resources.displayMetrics.density)
        params.gravity = placement.gravity
        params.x = placement.xPx
        params.y = placement.yPx
    }

    fun hide() {
        painted = false
        stopFps()
        view?.let { runCatching { wm.removeView(it) } }
        view = null
    }

    private fun startFps() {
        fpsEnabled = true
        meter.reset()
        Choreographer.getInstance().postFrameCallback(frameCallback)
        handler.postDelayed(ticker, TICK_MS)
    }

    private fun stopFps() {
        fpsEnabled = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        handler.removeCallbacks(ticker)
    }

    private fun render() {
        val fps = if (fpsEnabled) meter.fps(System.nanoTime()) else null
        view?.text = OverlayText.format(snapshot, fps, metrics)
    }

    private fun create(position: OverlayPosition): TextView {
        val density = context.resources.displayMetrics.density
        val tv = TextView(context).apply {
            typeface = Typeface.MONOSPACE
            textSize = 11f
            setTextColor(0xFFE3F2E8.toInt())
            val pad = (8 * density).toInt()
            setPadding(pad, pad / 2, pad, pad / 2)
            background = GradientDrawable().apply {
                cornerRadius = 10 * density
                setColor(0xE6111A15.toInt())
                setStroke(density.toInt().coerceAtLeast(1), 0xFF3DDC84.toInt())
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT,
        ).also { apply(it, position) }
        wm.addView(tv, params)
        return tv
    }

    private companion object { const val TICK_MS = 500L }
}
