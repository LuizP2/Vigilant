package com.vigilant.core.model

enum class PrivateDnsMode { OFF, AUTOMATIC, HOSTNAME }

/** Android's Private DNS (Settings › Network › Private DNS): off, automatic or a fixed host. */
data class PrivateDns(val mode: PrivateDnsMode, val hostname: String? = null) {
    companion object {
        val Off = PrivateDns(PrivateDnsMode.OFF)
        val Automatic = PrivateDns(PrivateDnsMode.AUTOMATIC)
        fun hostname(host: String) = PrivateDns(PrivateDnsMode.HOSTNAME, host)
    }
}

data class DnsProvider(val name: String, val hostname: String, val description: String)

/** Free, no-sign-up DNS servers that block ad and tracker domains (DNS over TLS, as Private DNS needs). */
object AdBlockDns {
    val providers: List<DnsProvider> = listOf(
        DnsProvider("AdGuard DNS", "dns.adguard-dns.com", "Bloqueia anúncios e rastreadores"),
        DnsProvider("Mullvad", "adblock.dns.mullvad.net", "Anúncios e rastreadores, sem guardar registros"),
        DnsProvider("Control D", "p2.freedns.controld.com", "Anúncios e rastreadores, sem cadastro"),
    )

    /** Plain DNS hostname: letters, digits and hyphens in dot-separated labels, at least one dot. */
    private val HOSTNAME = Regex("^(?=.{4,253}$)([A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\\.)+[A-Za-z]{2,63}$")

    fun isValidHostname(host: String): Boolean = HOSTNAME.matches(host)
}
