package com.holoraperformance.shielddns.domain.model

import com.holoraperformance.shielddns.BuildConfig

/** Transport for talking to an upstream resolver. */
enum class DnsProtocol(val id: Int) {
    DOH(0),   // DNS-over-HTTPS (HTTP/2)
    DOT(1),   // DNS-over-TLS (port 853)
    PLAIN(2); // Plain UDP/53 directly to the provider IP (last-resort fallback)

    companion object { fun fromId(id: Int) = entries.firstOrNull { it.id == id } ?: DOH }
}

/**
 * A resolver configuration. Bootstrap IPs come from BuildConfig so the tunnel can
 * reach the resolver before DNS is available. NextDNS and Custom carry user data.
 */
data class DnsProvider(
    val id: String,
    val displayName: String,
    val dohUrl: String,
    val dotHost: String,
    val bootstrapIps: List<String>,
    val supportsDoh: Boolean = true,
    val supportsDot: Boolean = true,
    val supportsPlain: Boolean = true,
) {
    companion object {
        const val ID_CLOUDFLARE = "cloudflare"
        const val ID_CLOUDFLARE_FAMILY = "cloudflare_family"
        const val ID_QUAD9 = "quad9"
        const val ID_ADGUARD = "adguard"
        const val ID_MULLVAD = "mullvad"
        const val ID_GOOGLE = "google"
        const val ID_NEXTDNS = "nextdns"
        const val ID_CUSTOM = "custom"

        const val DEFAULT_ID = ID_CLOUDFLARE_FAMILY

        private fun ips(csv: String): List<String> =
            csv.split(',').map { it.trim() }.filter { it.isNotEmpty() }

        /** The built-in providers (NextDNS/Custom are constructed on demand). */
        val BUILTINS: List<DnsProvider> = listOf(
            DnsProvider(
                ID_CLOUDFLARE, "Cloudflare",
                BuildConfig.DOH_CLOUDFLARE_URL, BuildConfig.DOH_CLOUDFLARE_HOST,
                ips(BuildConfig.DOH_CLOUDFLARE_IPS)
            ),
            DnsProvider(
                ID_CLOUDFLARE_FAMILY, "Cloudflare Families",
                BuildConfig.DOH_CLOUDFLARE_FAMILY_URL, BuildConfig.DOH_CLOUDFLARE_FAMILY_HOST,
                ips(BuildConfig.DOH_CLOUDFLARE_FAMILY_IPS)
            ),
            DnsProvider(
                ID_QUAD9, "Quad9",
                BuildConfig.DOH_QUAD9_URL, BuildConfig.DOT_QUAD9_HOST,
                ips(BuildConfig.DOH_QUAD9_IPS)
            ),
            DnsProvider(
                ID_ADGUARD, "AdGuard",
                BuildConfig.DOH_ADGUARD_URL, BuildConfig.DOH_ADGUARD_HOST,
                ips(BuildConfig.DOH_ADGUARD_IPS)
            ),
            DnsProvider(
                ID_MULLVAD, "Mullvad",
                BuildConfig.DOH_MULLVAD_URL, BuildConfig.DOH_MULLVAD_HOST,
                ips(BuildConfig.DOH_MULLVAD_IPS), supportsDot = false
            ),
            DnsProvider(
                ID_GOOGLE, "Google",
                BuildConfig.DOH_GOOGLE_URL, BuildConfig.DOH_GOOGLE_HOST,
                ips(BuildConfig.DOH_GOOGLE_IPS)
            ),
        )

        fun builtinById(id: String): DnsProvider? = BUILTINS.firstOrNull { it.id == id }

        fun nextDns(configId: String): DnsProvider = DnsProvider(
            id = ID_NEXTDNS,
            displayName = "NextDNS",
            dohUrl = "https://dns.nextdns.io/${configId.trim()}",
            dotHost = "${configId.trim()}.dns.nextdns.io",
            bootstrapIps = listOf("45.90.28.0", "45.90.30.0"),
            supportsPlain = false,
        )

        fun custom(url: String, ip: String): DnsProvider = DnsProvider(
            id = ID_CUSTOM,
            displayName = "Custom",
            dohUrl = url.trim(),
            dotHost = "",
            bootstrapIps = ip.split(',').map { it.trim() }.filter { it.isNotEmpty() },
            supportsDot = false,
        )
    }
}
