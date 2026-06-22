package com.holoraperformance.shielddns.core

import com.holoraperformance.shielddns.core.matcher.DomainTrie
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Test

class DomainTrieTest {

    @Test
    fun exact_and_subtree_block() {
        val t = DomainTrie()
        t.insert("example.com")
        assertTrue(t.contains("example.com"))
        assertTrue(t.contains("ads.example.com"))
        assertTrue(t.contains("a.b.c.example.com"))
        assertFalse(t.contains("notexample.com"))
        assertFalse(t.contains("example.com.evil.net"))
    }

    @Test
    fun unrelated_sibling_not_blocked() {
        val t = DomainTrie()
        t.insert("ads.example.com")
        assertTrue(t.contains("ads.example.com"))
        assertTrue(t.contains("x.ads.example.com"))
        assertFalse(t.contains("example.com"))
        assertFalse(t.contains("safe.example.com"))
    }

    @Test
    fun wildcard_blocks_subdomains_only() {
        val t = DomainTrie()
        t.insertWildcard("tracking.com")
        assertTrue(t.contains("a.tracking.com"))
        assertTrue(t.contains("deep.sub.tracking.com"))
        assertFalse(t.contains("tracking.com"))
    }

    @Test
    fun multilevel_wildcard_via_build() {
        val t = DomainTrie()
        t.build(sequenceOf("*.ads.net", "evil.org"))
        assertTrue(t.contains("x.ads.net"))
        assertTrue(t.contains("y.x.ads.net"))
        assertFalse(t.contains("ads.net"))
        assertTrue(t.contains("evil.org"))
        assertTrue(t.contains("sub.evil.org"))
    }

    @Test
    fun empty_and_root_edges() {
        val t = DomainTrie()
        t.insert("example.com")
        assertFalse(t.contains(""))
        assertFalse(t.contains("com"))
        assertFalse(t.contains("."))
    }

    @Test
    fun idn_domains_normalised() {
        val t = DomainTrie()
        t.insert("xn--bcher-kva.example") // bücher.example
        assertTrue(t.contains("bücher.example"))
        assertTrue(t.contains("sub.bücher.example"))
    }

    @Test
    fun serialization_roundtrip() {
        val t = DomainTrie()
        t.build(sequenceOf("ads.example.com", "*.tracker.io", "malware.test"))
        val bytes = ByteArrayOutputStream().also { t.writeTo(it) }.toByteArray()
        val restored = DomainTrie.readFrom(ByteArrayInputStream(bytes))

        assertTrue(restored.contains("ads.example.com"))
        assertTrue(restored.contains("x.ads.example.com"))
        assertTrue(restored.contains("a.tracker.io"))
        assertFalse(restored.contains("tracker.io"))
        assertTrue(restored.contains("malware.test"))
        assertFalse(restored.contains("safe.com"))
    }

    @Test
    fun reset_clears_all() {
        val t = DomainTrie()
        t.insert("example.com")
        assertTrue(t.contains("example.com"))
        t.reset()
        assertFalse(t.contains("example.com"))
    }
}
