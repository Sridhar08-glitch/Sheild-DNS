package com.holoraperformance.shielddns.core.buffer

import com.holoraperformance.shielddns.core.matcher.BloomFilter
import com.holoraperformance.shielddns.util.Constants
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Ephemeral "have I seen this domain recently?" oracle plus a popularity
 * frequency counter — the two inputs the reputation engine uses to avoid
 * penalising domains the user clearly visits often.
 *
 * Two-filter sliding window (eliminates the single-filter "hourly cliff"):
 *   * [currentFilter] receives all writes and is checked on lookups;
 *   * [previousFilter] is read-only and also checked on lookups;
 *   * on hourly [rotate], the previous filter is dropped, current is promoted to
 *     previous, and a fresh current is created.
 * A domain is "seen before" if it is in EITHER filter.
 *
 * Frequency map: registrable-domain -> query count (decays by half hourly).
 * Persisted to disk as a flat `{domain: count}` JSON with a 24h TTL — this is a
 * popularity counter ONLY (no timestamps, no order, not browsing history). It
 * exists solely to warm Nuclear-mode trust on cold start without storing any
 * privacy-sensitive data.
 *
 * Thread-safety: filters are guarded by a write lock for rotation; reads tolerate
 * benign races (a missed bit can only yield a spurious "not seen", which is the
 * safe direction — it raises a score, never lowers protection). The frequency
 * map is a [ConcurrentHashMap] of [AtomicInteger].
 */
class SeenBeforeCache(
    capacity: Long = Constants.BLOOM_SEEN_CAPACITY,
    fpp: Double = Constants.BLOOM_SEEN_FPP,
) {
    @Volatile private var currentFilter: BloomFilter = BloomFilter.create(capacity, fpp)
    @Volatile private var previousFilter: BloomFilter = BloomFilter.create(capacity, fpp)
    private val filterCapacity = capacity
    private val filterFpp = fpp
    private val rotateLock = Any()

    private val frequency = ConcurrentHashMap<String, AtomicInteger>()
    private val lastRotation = AtomicLong(System.currentTimeMillis())

    /** Was this domain seen in either active window? */
    fun hasSeen(domain: String): Boolean {
        return currentFilter.mightContain(domain) || previousFilter.mightContain(domain)
    }

    /**
     * Record a query for [domain] (registrable form recommended). Adds to the
     * current Bloom filter and increments the frequency counter. Returns the new
     * frequency count.
     */
    fun observe(domain: String): Int {
        currentFilter.put(domain)
        val counter = frequency.computeIfAbsent(domain) { AtomicInteger(0) }
        return counter.incrementAndGet()
    }

    fun frequencyOf(domain: String): Int = frequency[domain]?.get() ?: 0

    fun isTrustedByFrequency(domain: String): Boolean =
        frequencyOf(domain) >= Constants.FREQUENCY_TRUST_THRESHOLD

    /** Number of distinct domains with a non-zero count (warm-up readiness). */
    fun warmDomainCount(): Int = frequency.size

    fun isEmpty(): Boolean = frequency.isEmpty()

    /**
     * Rotate the Bloom windows and halve all frequency counts. Call hourly. Safe
     * to call more often; it no-ops unless the rotation interval has elapsed.
     */
    fun rotateIfDue(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (nowMs - lastRotation.get() < Constants.SEEN_ROTATION_INTERVAL_MS) return false
        rotate(nowMs)
        return true
    }

    fun rotate(nowMs: Long = System.currentTimeMillis()) {
        synchronized(rotateLock) {
            // Drop previous, promote current, fresh current.
            previousFilter = currentFilter
            currentFilter = BloomFilter.create(filterCapacity, filterFpp)
            lastRotation.set(nowMs)
        }
        // Halve frequency counts (decay). Remove entries that hit zero.
        val it = frequency.entries.iterator()
        while (it.hasNext()) {
            val entry = it.next()
            val halved = entry.value.get() / 2
            if (halved <= 0) it.remove() else entry.value.set(halved)
        }
    }

    // --- Persistence (flat {domain:count} JSON, 24h TTL) ----------------------

    /**
     * Save the frequency map to [file] as a minimal JSON object with an embedded
     * save timestamp used only for TTL expiry on load. Atomic via temp + rename.
     */
    fun save(file: File) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        val sb = StringBuilder(frequency.size * 24 + 64)
        sb.append('{')
        sb.append("\"_ts\":").append(System.currentTimeMillis())
        for ((domain, counter) in frequency) {
            val c = counter.get()
            if (c <= 0) continue
            sb.append(',').append('"').append(escape(domain)).append('"').append(':').append(c)
        }
        sb.append('}')
        tmp.writeText(sb.toString(), Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            // Fallback to copy if rename across the same dir failed.
            file.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }

    /**
     * Load the frequency map from [file]. Entries are discarded entirely if the
     * file's save timestamp is older than the 24h TTL (stale popularity data).
     */
    fun load(file: File, nowMs: Long = System.currentTimeMillis()) {
        if (!file.exists()) return
        val text = try { file.readText(Charsets.UTF_8) } catch (_: Exception) { return }
        val parsed = parseFlatJson(text) ?: return
        val ts = parsed.timestamp
        if (ts > 0 && nowMs - ts > Constants.FREQUENCY_TTL_MS) {
            // Expired: ignore and delete.
            file.delete()
            return
        }
        for ((domain, count) in parsed.counts) {
            if (count > 0) frequency[domain] = AtomicInteger(count)
        }
    }

    fun clear() {
        frequency.clear()
        synchronized(rotateLock) {
            currentFilter = BloomFilter.create(filterCapacity, filterFpp)
            previousFilter = BloomFilter.create(filterCapacity, filterFpp)
        }
    }

    // --- Minimal JSON (flat string->int + "_ts") ------------------------------

    private data class Parsed(val timestamp: Long, val counts: Map<String, Int>)

    private fun parseFlatJson(text: String): Parsed? {
        val t = text.trim()
        if (t.length < 2 || t[0] != '{' || t[t.length - 1] != '}') return null
        val body = t.substring(1, t.length - 1)
        if (body.isBlank()) return Parsed(0, emptyMap())
        val counts = HashMap<String, Int>()
        var timestamp = 0L
        var i = 0
        val n = body.length
        while (i < n) {
            // Skip whitespace and commas.
            while (i < n && (body[i] == ',' || body[i].isWhitespace())) i++
            if (i >= n) break
            if (body[i] != '"') return null
            // Parse key.
            val keyEnd = findStringEnd(body, i + 1) ?: return null
            val key = unescape(body.substring(i + 1, keyEnd))
            i = keyEnd + 1
            // Expect ':'.
            while (i < n && body[i].isWhitespace()) i++
            if (i >= n || body[i] != ':') return null
            i++
            while (i < n && body[i].isWhitespace()) i++
            // Parse integer value.
            val start = i
            if (i < n && (body[i] == '-' || body[i] == '+')) i++
            while (i < n && body[i].isDigit()) i++
            val numStr = body.substring(start, i)
            val value = numStr.toLongOrNull() ?: return null
            if (key == "_ts") timestamp = value else counts[key] = value.coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
        }
        return Parsed(timestamp, counts)
    }

    private fun findStringEnd(s: String, from: Int): Int? {
        var i = from
        while (i < s.length) {
            when (s[i]) {
                '\\' -> i += 2
                '"' -> return i
                else -> i++
            }
        }
        return null
    }

    private fun escape(s: String): String {
        val sb = StringBuilder(s.length + 8)
        for (c in s) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun unescape(s: String): String {
        if (s.indexOf('\\') < 0) return s
        val sb = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                sb.append(s[i + 1]); i += 2
            } else {
                sb.append(c); i++
            }
        }
        return sb.toString()
    }
}
