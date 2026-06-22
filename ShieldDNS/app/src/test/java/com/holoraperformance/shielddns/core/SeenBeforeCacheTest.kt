package com.holoraperformance.shielddns.core

import com.holoraperformance.shielddns.core.buffer.SeenBeforeCache
import com.holoraperformance.shielddns.util.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import java.io.File
import org.junit.Test

class SeenBeforeCacheTest {

    @Test
    fun observe_marks_seen_and_counts() {
        val cache = SeenBeforeCache()
        assertFalse(cache.hasSeen("a.com"))
        assertEquals(1, cache.observe("a.com"))
        assertTrue(cache.hasSeen("a.com"))
        assertEquals(2, cache.observe("a.com"))
        assertEquals(2, cache.frequencyOf("a.com"))
    }

    @Test
    fun frequency_trust_threshold() {
        val cache = SeenBeforeCache()
        repeat(Constants.FREQUENCY_TRUST_THRESHOLD) { cache.observe("popular.com") }
        assertTrue(cache.isTrustedByFrequency("popular.com"))
    }

    @Test
    fun two_rotations_drop_from_both_windows() {
        val cache = SeenBeforeCache()
        cache.observe("ephemeral.com")
        assertTrue(cache.hasSeen("ephemeral.com"))
        cache.rotate()            // now in previous filter
        assertTrue(cache.hasSeen("ephemeral.com"))
        cache.rotate()            // dropped from both
        assertFalse(cache.hasSeen("ephemeral.com"))
    }

    @Test
    fun rotate_halves_frequency() {
        val cache = SeenBeforeCache()
        repeat(8) { cache.observe("x.com") }
        cache.rotate()
        assertEquals(4, cache.frequencyOf("x.com"))
    }

    @Test
    fun save_and_load_roundtrip() {
        val cache = SeenBeforeCache()
        repeat(5) { cache.observe("keep.com") }
        repeat(3) { cache.observe("also.com") }
        val file = File.createTempFile("freq", ".json")
        file.deleteOnExit()
        cache.save(file)

        val loaded = SeenBeforeCache()
        loaded.load(file, nowMs = System.currentTimeMillis())
        assertEquals(5, loaded.frequencyOf("keep.com"))
        assertEquals(3, loaded.frequencyOf("also.com"))
    }

    @Test
    fun expired_file_is_discarded() {
        val cache = SeenBeforeCache()
        repeat(5) { cache.observe("stale.com") }
        val file = File.createTempFile("freq2", ".json")
        file.deleteOnExit()
        cache.save(file)

        val loaded = SeenBeforeCache()
        // Pretend we load it well beyond the 24h TTL.
        loaded.load(file, nowMs = System.currentTimeMillis() + Constants.FREQUENCY_TTL_MS + 1)
        assertEquals(0, loaded.frequencyOf("stale.com"))
    }
}
