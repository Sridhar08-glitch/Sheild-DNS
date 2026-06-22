package com.holoraperformance.shielddns.core.firewall

import com.holoraperformance.shielddns.domain.model.FirewallRule

/**
 * Pure decision logic for the per-app firewall (Full-VPN Mode). Kept separate
 * from the service so it can be unit-tested. Enforcement in ShieldDNS happens at
 * the DNS layer: when [shouldBlock] is true for the querying app on the current
 * transport, its DNS resolution is denied (NXDOMAIN).
 */
object FirewallEnforcer {

    enum class Transport { WIFI, CELLULAR, OTHER }

    fun shouldBlock(rule: FirewallRule?, transport: Transport, roaming: Boolean): Boolean {
        if (rule == null || !rule.blocksAnything) return false
        return when (transport) {
            Transport.WIFI -> rule.blockWifi
            Transport.CELLULAR -> if (roaming) (rule.blockRoaming || rule.blockMobile) else rule.blockMobile
            Transport.OTHER -> false
        }
    }
}
