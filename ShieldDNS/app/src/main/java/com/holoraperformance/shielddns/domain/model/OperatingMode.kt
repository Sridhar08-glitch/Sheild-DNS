package com.holoraperformance.shielddns.domain.model

/**
 * VPN routing mode.
 *  - LIGHT: only DNS (port 53) is pulled through the TUN; all other traffic is
 *    forwarded via a protected raw socket. Default. < 2%/day battery target.
 *  - FULL_VPN: all IP traffic is tunnelled, enabling the per-app firewall. Higher
 *    battery use; shows a persistent warning. < 5%/day target.
 */
enum class OperatingMode(val id: Int) {
    LIGHT(0),
    FULL_VPN(1);

    companion object {
        fun fromId(id: Int): OperatingMode = entries.firstOrNull { it.id == id } ?: LIGHT
    }
}
