package com.holoraperformance.shielddns.core

import com.holoraperformance.shielddns.core.matcher.DomainMatcher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DomainMatcherTest {

    private lateinit var matcher: DomainMatcher

    @Before
    fun setUp() {
        matcher = DomainMatcher()
        matcher.buildStatic(listOf("ads.example.com", "*.tracker.io", "malware.test"))
    }

    @Test
    fun static_block_and_subtree() {
        assertTrue(matcher.isBlocked("ads.example.com"))
        assertTrue(matcher.isBlocked("x.ads.example.com"))
        assertFalse(matcher.isBlocked("example.com"))
        assertFalse(matcher.isBlocked("safe.org"))
    }

    @Test
    fun wildcard_rule() {
        assertTrue(matcher.isBlocked("a.tracker.io"))
        assertFalse(matcher.isBlocked("tracker.io"))
    }

    @Test
    fun whitelist_overrides_block() {
        assertTrue(matcher.isBlocked("ads.example.com"))
        matcher.whitelist("ads.example.com")
        assertFalse(matcher.isBlocked("ads.example.com"))
    }

    @Test
    fun whitelist_parent_covers_children() {
        matcher.whitelist("example.com")
        assertFalse(matcher.isBlocked("ads.example.com"))
    }

    @Test
    fun session_block_added_at_runtime() {
        assertFalse(matcher.isBlocked("evil.live"))
        matcher.blockDomain("evil.live")
        assertTrue(matcher.isBlocked("evil.live"))
        assertTrue(matcher.isBlocked("sub.evil.live"))
    }

    @Test
    fun expired_whitelist_not_applied() {
        matcher.whitelist("ads.example.com", expiryEpochMs = System.currentTimeMillis() - 1)
        assertTrue(matcher.isBlocked("ads.example.com"))
    }
}
