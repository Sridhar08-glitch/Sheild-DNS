package com.holoraperformance.shielddns.core

import com.holoraperformance.shielddns.core.firewall.FirewallEnforcer
import com.holoraperformance.shielddns.core.firewall.FirewallEnforcer.Transport
import com.holoraperformance.shielddns.domain.model.FirewallRule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirewallEnforcerTest {

    @Test
    fun null_or_empty_rule_never_blocks() {
        assertFalse(FirewallEnforcer.shouldBlock(null, Transport.WIFI, false))
        assertFalse(FirewallEnforcer.shouldBlock(FirewallRule(), Transport.CELLULAR, true))
    }

    @Test
    fun wifi_block() {
        val rule = FirewallRule(blockWifi = true)
        assertTrue(FirewallEnforcer.shouldBlock(rule, Transport.WIFI, false))
        assertFalse(FirewallEnforcer.shouldBlock(rule, Transport.CELLULAR, false))
    }

    @Test
    fun mobile_and_roaming() {
        val mobile = FirewallRule(blockMobile = true)
        assertTrue(FirewallEnforcer.shouldBlock(mobile, Transport.CELLULAR, false))
        assertTrue(FirewallEnforcer.shouldBlock(mobile, Transport.CELLULAR, true))

        val roamingOnly = FirewallRule(blockRoaming = true)
        assertFalse(FirewallEnforcer.shouldBlock(roamingOnly, Transport.CELLULAR, false))
        assertTrue(FirewallEnforcer.shouldBlock(roamingOnly, Transport.CELLULAR, true))
    }

    @Test
    fun other_transport_never_blocks() {
        val rule = FirewallRule(blockWifi = true, blockMobile = true, blockRoaming = true)
        assertFalse(FirewallEnforcer.shouldBlock(rule, Transport.OTHER, true))
    }
}
