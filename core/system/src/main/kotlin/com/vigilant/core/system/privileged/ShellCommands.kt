package com.vigilant.core.system.privileged

/**
 * Every privileged command Vigilant runs. Inputs reach a shell, so names are validated against
 * strict Java package/class grammars and anything else is rejected (no quoting games).
 */
object ShellCommands {
    const val FORCE_IDLE = "dumpsys deviceidle force-idle"
    const val CPU_INFO = "dumpsys cpuinfo"
    const val MEM_INFO = "dumpsys meminfo -c"
    const val GET_ANIMATION_SCALE = "settings get global animator_duration_scale"
    const val GET_CACHED_APPS_FREEZER = "settings get global cached_apps_freezer"

    private val PACKAGE = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")
    private val CLASS = Regex("^[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)*(\\$[A-Za-z0-9_]+)*$")
    private val ANIMATION_KEYS = listOf("window_animation_scale", "transition_animation_scale", "animator_duration_scale")

    fun forceStop(packageName: String) = "am force-stop ${pkg(packageName)}"

    fun stopService(packageName: String, className: String): String {
        require(CLASS.matches(className)) { "Nome de classe inválido: $className" }
        // '$' (inner classes) would be expanded by the shell: single-quote the component then.
        val component = "${pkg(packageName)}/$className"
        return "am stopservice -n " + if ('$' in className) "'$component'" else component
    }

    fun backgroundRestricted(packageName: String, restricted: Boolean) =
        "cmd appops set ${pkg(packageName)} RUN_ANY_IN_BACKGROUND ${if (restricted) "ignore" else "allow"}"

    fun setAnimationScale(scale: Float): List<String> {
        require(scale in 0f..10f) { "Escala inválida: $scale" }
        return ANIMATION_KEYS.map { "settings put global $it $scale" }
    }

    fun setCachedAppsFreezer(enabled: Boolean) =
        "settings put global cached_apps_freezer ${if (enabled) "enabled" else "disabled"}"

    /** `cmd power set-mode` exists from Android 10; before it, the global setting drives the saver. */
    fun setBatterySaver(enabled: Boolean, sdk: Int): String {
        val v = if (enabled) 1 else 0
        return if (sdk >= 29) "cmd power set-mode $v" else "settings put global low_power $v"
    }

    const val GET_PRIVATE_DNS_MODE = "settings get global private_dns_mode"
    const val GET_PRIVATE_DNS_HOST = "settings get global private_dns_specifier"

    /** The host goes first, so the mode never points at a missing or stale host. */
    fun setPrivateDns(dns: com.vigilant.core.model.PrivateDns): List<String> = when (dns.mode) {
        com.vigilant.core.model.PrivateDnsMode.OFF -> listOf("settings put global private_dns_mode off")
        com.vigilant.core.model.PrivateDnsMode.AUTOMATIC -> listOf("settings put global private_dns_mode opportunistic")
        com.vigilant.core.model.PrivateDnsMode.HOSTNAME -> {
            val host = dns.hostname.orEmpty()
            require(com.vigilant.core.model.AdBlockDns.isValidHostname(host)) { "Host de DNS inválido: $host" }
            listOf("settings put global private_dns_specifier $host", "settings put global private_dns_mode hostname")
        }
    }

    private fun pkg(name: String): String {
        require(PACKAGE.matches(name)) { "Nome de pacote inválido: $name" }
        return name
    }
}
