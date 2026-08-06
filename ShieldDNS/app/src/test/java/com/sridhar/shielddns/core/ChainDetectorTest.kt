package com.sridhar.shielddns.core

import com.sridhar.shielddns.core.buffer.DnsEvent
import com.sridhar.shielddns.core.buffer.DnsResult
import com.sridhar.shielddns.core.buffer.RollingDnsBuffer
import com.sridhar.shielddns.core.redirectchain.ChainConfidence
import com.sridhar.shielddns.core.redirectchain.ChainDetector
import com.sridhar.shielddns.util.Constants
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
    fun gaps_up_to_500ms_are_now_allowed() {
        // Redesigned detector allows gaps up to 500ms — real-world redirect chains
        // often have server-side latency that the old 150ms limit rejected.
        val buffer = RollingDnsBuffer(retentionNanos = Long.MAX_VALUE / 2)
        val detector = ChainDetector()
        assertNull(feed(buffer, detector, 0, "a.com", "1.1.1.1"))
        assertNull(feed(buffer, detector, 300, "b.com", "2.2.2.2"))  // 300ms gap — old code rejected
        val chain = feed(buffer, detector, 600, "c.com", "3.3.3.3") // 300ms gap
        assertNotNull("Chains with 300ms gaps should be detected", chain)
    }

    @Test
    fun gaps_over_500ms_break_the_chain() {
        // Gaps > 500ms (the new MAX_GAP) reset the run.
        val buffer = RollingDnsBuffer(retentionNanos = Long.MAX_VALUE / 2)
        val detector = ChainDetector()
        feed(buffer, detector, 0, "a.com", "1.1.1.1")
        feed(buffer, detector, 700, "b.com", "2.2.2.2")   // 700ms > 500ms — breaks run
        assertNull(feed(buffer, detector, 1400, "c.com", "3.3.3.3"))  // only 2 events in latest run
    }
}
