package com.vigilant.core.monitor

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Choreographer
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import com.vigilant.core.model.DeviceSnapshot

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

    fun show(snapshot: DeviceSnapshot, showFps: Boolean) {
        if (!Settings.canDrawOverlays(context)) return hide()
        this.snapshot = snapshot
        if (view == null) view = create()
        if (showFps && !fpsEnabled) startFps() else if (!showFps && fpsEnabled) stopFps()
        render()
    }

    fun hide() {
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
        view?.text = OverlayText.format(snapshot, fps)
    }

    private fun create(): TextView {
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
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = (8 * density).toInt()
            y = (48 * density).toInt()
        }
        wm.addView(tv, params)
        return tv
    }

    private companion object { const val TICK_MS = 500L }
}
