package com.holoraperformance.shielddns.core

import com.holoraperformance.shielddns.core.matcher.BloomFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Test

class BloomFilterTest {

    @Test
    fun no_false_negatives_over_one_million() {
        val n = 1_000_000L
        val bf = BloomFilter.create(n, 0.001)
        for (i in 0 until n) bf.put("domain$i.example.com")
        // Every inserted element MUST be reported present.
        for (i in 0 until n) {
            assertTrue("missing domain$i", bf.mightContain("domain$i.example.com"))
        }
    }

    @Test
    fun false_positive_rate_within_bound() {
        val n = 100_000L
        val bf = BloomFilter.create(n, 0.01)
        for (i in 0 until n) bf.put("in-$i.test")
        var fp = 0
        val trials = 100_000
        for (i in 0 until trials) {
            if (bf.mightContain("out-$i.absent")) fp++
        }
        val rate = fp.toDouble() / trials
        // Allow generous head-room above the configured 1% target.
        assertTrue("fp rate too high: $rate", rate < 0.03)
    }

    @Test
    fun serialization_roundtrip_preserves_membership() {
        val bf = BloomFilter.create(10_000, 0.001)
        val members = (0 until 5_000).map { "m$it.example.org" }
        members.forEach { bf.put(it) }

        val bytes = ByteArrayOutputStream().also { bf.writeTo(it) }.toByteArray()
        val restored = BloomFilter.readFrom(ByteArrayInputStream(bytes))

        assertEquals(bf.bitCount, restored.bitCount)
        assertEquals(bf.hashCount, restored.hashCount)
        members.forEach { assertTrue(restored.mightContain(it)) }
    }
}
