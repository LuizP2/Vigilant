package com.vigilant.core.system.privileged

object ShellCommands {
    const val FORCE_IDLE = "dumpsys deviceidle force-idle"
    const val CPU_INFO = "dumpsys cpuinfo"
    const val MEM_INFO = "dumpsys meminfo -c"
    const val GET_ANIMATION_SCALE = "settings get global animator_duration_scale"
    const val GET_CACHED_APPS_FREEZER = "settings get global cached_apps_freezer"

    fun forceStop(packageName: String): String = TODO()
    fun stopService(packageName: String, className: String): String = TODO()
    fun backgroundRestricted(packageName: String, restricted: Boolean): String = TODO()
    fun setAnimationScale(scale: Float): List<String> = TODO()
    fun setCachedAppsFreezer(enabled: Boolean): String = TODO()
}
