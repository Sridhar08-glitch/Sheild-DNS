package com.holoraperformance.shielddns.core

import com.holoraperformance.shielddns.core.buffer.DnsEvent
import com.holoraperformance.shielddns.core.buffer.DnsResult
import com.holoraperformance.shielddns.core.buffer.RollingDnsBuffer
import com.holoraperformance.shielddns.core.redirectchain.ChainConfidence
import com.holoraperformance.shielddns.core.redirectchain.ChainDetector
import com.holoraperformance.shielddns.util.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChainDetectorTest {

    private fun event(tsMs: Long, domain: String, ip: String) = DnsEvent(
        timestampNanos = tsMs * 1_000_000, domain = domain, queryType = Constants.QTYPE_A,
        registrableDomain = domain, appUid = null, resolverUsed = "u",
        result = DnsResult.ALLOWED, riskScore = 0, resolvedIp = ip,
    )

    /** Record an event and immediately feed it to the detector, as in production. */
    private fun feed(buffer: RollingDnsBuffer, detector: ChainDetector, tsMs: Long, domain: String, ip: String) =
        detector.onEvent(buffer.record(event(tsMs, domain, ip))!!, buffer)

    @Test
    fun detects_chain_of_three_different_ips() {
        val buffer = RollingDnsBuffer(retentionNanos = Long.MAX_VALUE / 2)
        val detector = ChainDetector()
        assertNull(feed(buffer, detector, 0, "a.com", "1.1.1.1"))
        assertNull(feed(buffer, detector, 50, "b.com", "2.2.2.2"))
        val chain = feed(buffer, detector, 120, "c.com", "3.3.3.3")
        assertNotNull(chain)
        assertEquals(3, chain!!.hops.size)
        assertEquals(ChainConfidence.HIGH, chain.confidence)
        assertEquals(listOf("a.com", "b.com", "c.com"), chain.domains)
    }

    @Test
    fun same_ip_block_is_not_a_chain() {
        val buffer = RollingDnsBuffer(retentionNanos = Long.MAX_VALUE / 2)
        val detector = ChainDetector()
        feed(buffer, detector, 0, "a.com", "5.5.5.1")
        feed(buffer, detector, 50, "b.com", "5.5.5.1")
        assertNull(feed(buffer, detector, 100, "c.com", "5.5.5.1"))
    }

    @Test
    fun wide_gaps_break_the_chain() {
        val buffer = RollingDnsBuffer(retentionNanos = Long.MAX_VALUE / 2)
        val detector = ChainDetector()
        feed(buffer, detector, 0, "a.com", "1.1.1.1")
        feed(buffer, detector, 400, "b.com", "2.2.2.2") // 400ms gap > 150ms
        assertNull(feed(buffer, detector, 800, "c.com", "3.3.3.3"))
    }
}
