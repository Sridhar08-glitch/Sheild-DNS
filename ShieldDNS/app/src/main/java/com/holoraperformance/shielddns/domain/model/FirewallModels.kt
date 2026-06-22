package com.holoraperformance.shielddns.domain.model

/** A per-app firewall rule (Full-VPN Mode only). */
data class FirewallRule(
    val blockWifi: Boolean = false,
    val blockMobile: Boolean = false,
    val blockRoaming: Boolean = false,
    val blockBackground: Boolean = false,
) {
    val blocksAnything: Boolean get() = blockWifi || blockMobile || blockRoaming || blockBackground
}

/** An installed app surfaced in the firewall list. Icon is loaded lazily by UI. */
data class AppEntry(
    val uid: Int,
    val packageName: String,
    val label: String,
    val hasInternet: Boolean,
    val isSystem: Boolean,
    val rule: FirewallRule,
)
