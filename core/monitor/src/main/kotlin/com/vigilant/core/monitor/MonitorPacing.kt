package com.vigilant.core.monitor

/**
 * Keeps the monitor light. With the screen off nobody sees the overlay or the notification, so
 * samples drop to one a minute (enough for history, alerts and the cached-app limit) and nothing is
 * redrawn. With the screen on, the notification is redrawn at most every [notifyEveryMs]: each
 * update makes the system UI redraw too.
 */
class MonitorPacing(private val notifyEveryMs: Long = 10_000L) {
    private var lastNotifiedMs: Long? = null

    fun sampleDelayMs(profileMs: Long, screenOn: Boolean): Long =
        if (screenOn) profileMs else maxOf(profileMs, SCREEN_OFF_INTERVAL_MS)

    fun notificationDue(nowMs: Long, screenOn: Boolean): Boolean {
        if (!screenOn) return false
        val last = lastNotifiedMs
        if (last != null && nowMs - last < notifyEveryMs) return false
        lastNotifiedMs = nowMs
        return true
    }

    companion object { const val SCREEN_OFF_INTERVAL_MS = 60_000L }
}
