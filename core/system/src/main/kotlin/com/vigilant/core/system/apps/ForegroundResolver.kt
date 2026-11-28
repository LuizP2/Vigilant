package com.vigilant.core.system.apps

/** One activity lifecycle event from UsageStatsManager, reduced to what foreground detection needs. */
data class ActivityEvent(val type: Type, val packageName: String, val className: String?) {
    enum class Type { RESUMED, PAUSED, STOPPED }
}

sealed interface ForegroundState {
    /** The events show which app is on screen ([packageName] null = none). */
    data class Known(val packageName: String?) : ForegroundState
    /** No activity events at all: the window is too short to tell. */
    data object Unknown : ForegroundState
}

/**
 * Works out the app on screen from activity events, tracking each activity on its own:
 * an app stays in the foreground while any of its activities is resumed, so a late pause of
 * an older screen (splash -> main) does not count as leaving. With several apps resumed
 * (split screen, translucent activities) the most recently resumed one wins.
 */
object ForegroundResolver {
    fun resolve(events: Sequence<ActivityEvent>): ForegroundState {
        val resumed = HashMap<String, MutableSet<String>>()
        val lastResumeOrder = HashMap<String, Int>()
        var seen = 0
        for (e in events) {
            seen++
            val activity = e.className.orEmpty()
            when (e.type) {
                ActivityEvent.Type.RESUMED -> {
                    resumed.getOrPut(e.packageName) { mutableSetOf() } += activity
                    lastResumeOrder[e.packageName] = seen
                }
                ActivityEvent.Type.PAUSED, ActivityEvent.Type.STOPPED -> resumed[e.packageName]?.remove(activity)
            }
        }
        if (seen == 0) return ForegroundState.Unknown
        val onScreen = resumed.filterValues { it.isNotEmpty() }.keys.maxByOrNull { lastResumeOrder[it] ?: 0 }
        return ForegroundState.Known(onScreen)
    }
}
