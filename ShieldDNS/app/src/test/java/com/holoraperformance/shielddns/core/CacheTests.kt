package com.holoraperformance.shielddns.core

import com.holoraperformance.shielddns.core.dns.DnsCache
import com.holoraperformance.shielddns.core.matcher.LfuCache
import com.holoraperformance.shielddns.util.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LfuCacheTest {

    @Test
    fun get_returns_stored_value() {
        val cache = LfuCache<Boolean>(2)
        cache.put("a", true)
        assertEquals(true, cache.get("a"))
        assertNull(cache.get("missing"))
    }

    @Test
    fun evicts_least_frequently_used() {
        val cache = LfuCache<Int>(2)
        cache.put("a", 1)
        cache.put("b", 2)
        // Bump 'a' so 'b' becomes least-frequently-used.
        cache.get("a")
        cache.get("a")
        cache.put("c", 3) // should evict 'b'
        assertNull(cache.get("b"))
        assertEquals(1, cache.get("a"))
        assertEquals(3, cache.get("c"))
    }

    @Test
    fun zero_capacity_is_noop() {
        val cache = LfuCache<Int>(0)
        cache.put("a", 1)
        assertNull(cache.get("a"))
    }
}

class DnsCacheTest {

    @Test
    fun response_cached_until_ttl() {
        val cache = DnsCache()
        val bytes = byteArrayOf(1, 2, 3)
        cache.putResponse("a.com", Constants.QTYPE_A, bytes, ttlSeconds = 60, nowMs = 0)
        val hit = cache.get("a.com", Constants.QTYPE_A, nowMs = 1_000)
        assertTrue(hit != null && hit.responseBytes != null)
        // After TTL it expires.
        assertNull(cache.get("a.com", Constants.QTYPE_A, nowMs = 61_001))
    }

    @Test
    fun decision_cached() {
        val cache = DnsCache()
        cache.putDecision("bad.com", Constants.QTYPE_A, DnsCache.Decision.BLOCK, ttlSeconds = 300, nowMs = 0)
        val hit = cache.get("bad.com", Constants.QTYPE_A, nowMs = 1_000)
        assertEquals(DnsCache.Decision.BLOCK, hit?.decision)
    }

    @Test
    fun prewarm_seeds_allow_decisions() {
        val cache = DnsCache()
        cache.prewarmAllow(listOf("google.com"))
        val hit = cache.get("google.com", Constants.QTYPE_A)
        assertEquals(DnsCache.Decision.ALLOW, hit?.decision)
    }

    @Test
    fun lru_capacity_bound() {
        val cache = DnsCache(capacity = 2)
        cache.putDecision("a", 1, DnsCache.Decision.ALLOW, nowMs = 0)
        cache.putDecision("b", 1, DnsCache.Decision.ALLOW, nowMs = 0)
        cache.get("a", 1, nowMs = 0) // touch a
        cache.putDecision("c", 1, DnsCache.Decision.ALLOW, nowMs = 0) // evicts b (LRU)
        assertNull(cache.get("b", 1, nowMs = 0))
        assertFalse(cache.get("a", 1, nowMs = 0) == null)
    }
}
