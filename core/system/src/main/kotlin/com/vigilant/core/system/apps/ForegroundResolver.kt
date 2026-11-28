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

object ForegroundResolver {
    fun resolve(events: Sequence<ActivityEvent>): ForegroundState = ForegroundState.Unknown
}
