package com.holoraperformance.shielddns.core

import com.holoraperformance.shielddns.core.buffer.DnsEvent
import com.holoraperformance.shielddns.core.buffer.DnsResult
import com.holoraperformance.shielddns.core.buffer.RollingDnsBuffer
import com.holoraperformance.shielddns.core.redirectchain.BurstDetector
import com.holoraperformance.shielddns.util.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BurstDetectorTest {

    private fun event(tsMs: Long, domain: String, ip: String) = DnsEvent(
        timestampNanos = tsMs * 1_000_000, domain = domain, queryType = Constants.QTYPE_A,
        registrableDomain = domain, appUid = null, resolverUsed = "u",
        result = DnsResult.ALLOWED, riskScore = 0, resolvedIp = ip,
    )

    private val neverSeen: (String) -> Boolean = { false }

    @Test
    fun fires_on_five_unique_new_domains_across_ip_blocks() {
        val buffer = RollingDnsBuffer(retentionNanos = Long.MAX_VALUE / 2)
        for (i in 1..5) buffer.record(event(i * 50L, "a$i.com", "$i.$i.$i.1"))
        val detector = BurstDetector()
        val result = detector.evaluate(buffer, 300L * 1_000_000, neverSeen)
        assertTrue(result.active)
        assertEquals(5, result.members.size)
    }

    @Test
    fun cdn_same_ip_block_suppressed() {
        val buffer = RollingDnsBuffer(retentionNanos = Long.MAX_VALUE / 2)
        for (i in 1..6) buffer.record(event(i * 50L, "a$i.com", "9.9.9.1"))
        val detector = BurstDetector()
        val result = detector.evaluate(buffer, 350L * 1_000_000, neverSeen)
        assertFalse(result.active)
    }

    @Test
    fun below_threshold_does_not_fire() {
        val buffer = RollingDnsBuffer(retentionNanos = Long.MAX_VALUE / 2)
        for (i in 1..4) buffer.record(event(i * 50L, "a$i.com", "$i.$i.$i.1"))
        val detector = BurstDetector()
        val result = detector.evaluate(buffer, 250L * 1_000_000, neverSeen)
        assertFalse(result.active)
    }

    @Test
    fun top_domains_excluded_from_count() {
        val buffer = RollingDnsBuffer(retentionNanos = Long.MAX_VALUE / 2)
        // 3 new + 3 top-tier domains; only 3 new should count → below threshold.
        buffer.record(event(10, "new1.com", "1.1.1.1"))
        buffer.record(event(20, "new2.com", "2.2.2.2"))
        buffer.record(event(30, "new3.com", "3.3.3.3"))
        buffer.record(event(40, "google.com", "4.4.4.4"))
        buffer.record(event(50, "youtube.com", "5.5.5.5"))
        buffer.record(event(60, "facebook.com", "6.6.6.6"))
        val detector = BurstDetector()
        val result = detector.evaluate(buffer, 100L * 1_000_000, neverSeen)
        assertFalse(result.active)
    }
}
