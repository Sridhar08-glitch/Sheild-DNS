package com.holoraperformance.shielddns.core.buffer

import com.holoraperformance.shielddns.util.Constants
import java.util.concurrent.ConcurrentLinkedDeque
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * A bounded, time-windowed, in-memory ring of recent [DnsEvent]s.
 *
 * Guarantees / behaviour required by the spec:
 *   * capacity-bounded (default 20,000) with FIFO eviction;
 *   * time-bounded retention (default 30s, configurable to 5m / 30m);
 *   * during an active burst, eviction is paused for [Constants.BUFFER_BURST_PAUSE_NS]
 *     so evidence isn't dropped mid-attack;
 *   * duplicate suppression: the same (domain, queryType) within
 *     [Constants.BUFFER_DEDUP_WINDOW_NS] collapses to a single event, preventing
 *     DNS retry storms from inflating burst counters;
 *   * thread-safe via [ConcurrentLinkedDeque] + atomics.
 *
 * Nothing here is persisted. Clearing the buffer (or stopping the service) loses
 * all events by design.
 */
class RollingDnsBuffer(
    private val capacity: Int = Constants.BUFFER_CAPACITY,
    @Volatile var retentionNanos: Long = 30L * 1_000_000_000L,
) {
    private val deque = ConcurrentLinkedDeque<DnsEvent>()
    private val count = AtomicInteger(0)

    // Eviction pause control (set when a burst is detected).
    private val evictionPausedUntil = AtomicLong(0L)

    // Last (domain|qtype) -> timestamp, for dedup. Kept tiny via opportunistic
    // pruning on insert.
    private val lastSeen = HashMap<String, Long>(1024)
    private val lastSeenLock = Any()

    /**
     * Record an event. Returns the stored [DnsEvent] (which may be an existing
     * one if deduplicated within the window), or null if fully suppressed as a
     * duplicate.
     */
    fun record(event: DnsEvent): DnsEvent? {
        val key = event.domain + "|" + event.queryType
        synchronized(lastSeenLock) {
            val prev = lastSeen[key]
            if (prev != null && event.timestampNanos - prev < Constants.BUFFER_DEDUP_WINDOW_NS) {
                // Duplicate within window: refresh timestamp, suppress new event.
                lastSeen[key] = event.timestampNanos
                return null
            }
            lastSeen[key] = event.timestampNanos
            // Opportunistic prune of stale dedup keys to bound the map.
            if (lastSeen.size > 4096) {
                val cutoff = event.timestampNanos - Constants.BUFFER_DEDUP_WINDOW_NS * 4
                val it = lastSeen.entries.iterator()
                while (it.hasNext()) {
                    if (it.next().value < cutoff) it.remove()
                }
            }
        }

        deque.addLast(event)
        count.incrementAndGet()
        evict(event.timestampNanos)
        return event
    }

    /** Pause time/capacity eviction for the configured burst window. */
    fun pauseEvictionForBurst(nowNanos: Long = System.nanoTime()) {
        evictionPausedUntil.set(nowNanos + Constants.BUFFER_BURST_PAUSE_NS)
    }

    private fun evict(nowNanos: Long) {
        if (nowNanos < evictionPausedUntil.get()) return

        // Time-based eviction from the front (oldest).
        val cutoff = nowNanos - retentionNanos
        while (true) {
            val head = deque.peekFirst() ?: break
            if (head.timestampNanos < cutoff) {
                if (deque.remove(head)) count.decrementAndGet() else break
            } else break
        }
        // Capacity eviction (drop oldest until within bound).
        while (count.get() > capacity) {
            deque.pollFirst() ?: break
            count.decrementAndGet()
        }
    }

    /** Events within the last [windowNanos], oldest-first. */
    fun snapshot(windowNanos: Long, nowNanos: Long = System.nanoTime()): List<DnsEvent> {
        val cutoff = nowNanos - windowNanos
        val result = ArrayList<DnsEvent>(minOf(count.get(), 4096))
        val it = deque.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (e.timestampNanos >= cutoff) result.add(e)
        }
        return result
    }

    /** All retained events, oldest-first. */
    fun all(): List<DnsEvent> = ArrayList(deque)

    /** Most recent [n] events, newest-first. */
    fun recent(n: Int): List<DnsEvent> {
        val result = ArrayList<DnsEvent>(n)
        val it = deque.descendingIterator()
        while (it.hasNext() && result.size < n) result.add(it.next())
        return result
    }

    fun size(): Int = count.get()

    fun clear() {
        deque.clear()
        count.set(0)
        synchronized(lastSeenLock) { lastSeen.clear() }
        evictionPausedUntil.set(0L)
    }
}
