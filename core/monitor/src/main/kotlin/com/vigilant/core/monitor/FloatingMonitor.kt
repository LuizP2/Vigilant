package com.vigilant.core.monitor

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

/** Small always-on-top readout of CPU/RAM/temperature. Plain View: no Compose runtime in a window. */
internal class FloatingMonitor(private val context: Context) {
    private val wm = context.getSystemService(WindowManager::class.java)
    private var view: TextView? = null

    fun show(text: String) {
        if (!Settings.canDrawOverlays(context)) return hide()
        val v = view ?: create().also { view = it }
        v.text = text
    }

    fun hide() {
        view?.let { runCatching { wm.removeView(it) } }
        view = null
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
}
