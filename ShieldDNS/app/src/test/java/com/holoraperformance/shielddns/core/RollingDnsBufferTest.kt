package com.holoraperformance.shielddns.core

import com.holoraperformance.shielddns.core.buffer.DnsEvent
import com.holoraperformance.shielddns.core.buffer.DnsResult
import com.holoraperformance.shielddns.core.buffer.RollingDnsBuffer
import com.holoraperformance.shielddns.util.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RollingDnsBufferTest {

    private fun event(ts: Long, domain: String, type: Int = Constants.QTYPE_A) = DnsEvent(
        timestampNanos = ts, domain = domain, queryType = type,
        registrableDomain = domain, appUid = null, resolverUsed = "test",
        result = DnsResult.ALLOWED, riskScore = 0, resolvedIp = null
    )

    @Test
    fun dedup_within_window_suppresses() {
        val buf = RollingDnsBuffer(capacity = 100, retentionNanos = Long.MAX_VALUE / 2)
        val first = buf.record(event(1_000L, "a.com"))
        val second = buf.record(event(1_000L + Constants.BUFFER_DEDUP_WINDOW_NS / 2, "a.com"))
        assertTrue(first != null)
        assertNull(second)
        assertEquals(1, buf.size())
    }

    @Test
    fun different_qtype_not_deduped() {
        val buf = RollingDnsBuffer(capacity = 100, retentionNanos = Long.MAX_VALUE / 2)
        buf.record(event(1_000L, "a.com", Constants.QTYPE_A))
        buf.record(event(1_000L, "a.com", Constants.QTYPE_AAAA))
        assertEquals(2, buf.size())
    }

    @Test
    fun capacity_eviction_fifo() {
        val buf = RollingDnsBuffer(capacity = 3, retentionNanos = Long.MAX_VALUE / 2)
        for (i in 0 until 5) buf.record(event(i * 1_000_000L, "d$i.com"))
        assertEquals(3, buf.size())
        val domains = buf.all().map { it.domain }
        // Oldest two evicted.
        assertTrue(domains.contains("d4.com"))
        assertTrue(!domains.contains("d0.com"))
    }

    @Test
    fun time_eviction() {
        val retention = 10_000_000L // 10ms in ns
        val buf = RollingDnsBuffer(capacity = 100, retentionNanos = retention)
        buf.record(event(0L, "old.com"))
        buf.record(event(retention + 1_000_000L, "new.com"))
        val all = buf.all().map { it.domain }
        assertTrue(all.contains("new.com"))
        assertTrue(!all.contains("old.com"))
    }

    @Test
    fun snapshot_respects_window() {
        val buf = RollingDnsBuffer(capacity = 100, retentionNanos = Long.MAX_VALUE / 2)
        buf.record(event(0L, "a.com"))
        buf.record(event(500_000_000L, "b.com"))
        val recent = buf.snapshot(windowNanos = 300_000_000L, nowNanos = 500_000_000L)
        assertEquals(listOf("b.com"), recent.map { it.domain })
    }

    @Test
    fun burst_pause_prevents_eviction() {
        val retention = 10_000_000L
        val buf = RollingDnsBuffer(capacity = 100, retentionNanos = retention)
        buf.record(event(0L, "evidence.com"))
        buf.pauseEvictionForBurst(0L)
        // This event is far past retention but eviction is paused.
        buf.record(event(retention + 5_000_000L, "burst.com"))
        assertTrue(buf.all().any { it.domain == "evidence.com" })
    }
}
