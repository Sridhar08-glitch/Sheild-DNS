package com.holoraperformance.shielddns.core.dns

import com.holoraperformance.shielddns.util.Constants
import java.util.concurrent.ConcurrentHashMap

/**
 * In-memory LRU DNS cache keyed by "name|type". Stores the full upstream
 * response bytes with a TTL derived from the answer's minimum TTL, plus cached
 * *decisions* (block/allow) so repeat queries skip the whole pipeline.
 *
 * Bounded LRU is implemented with a synchronized [LinkedHashMap] in access order.
 */
class DnsCache(private val capacity: Int = Constants.DNS_CACHE_CAPACITY) {

    enum class Decision { ALLOW, BLOCK, QUARANTINE }

    private class Entry(
        val responseBytes: ByteArray?,
        val decision: Decision,
        val expiryMs: Long,
    )

    private val map = object : LinkedHashMap<String, Entry>(1024, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>): Boolean =
            size > capacity
    }
    private val lock = Any()

    private fun key(name: String, type: Int) = "$name|$type"

    /** Cache a real upstream response with [ttlSeconds]. */
    fun putResponse(name: String, type: Int, responseBytes: ByteArray, ttlSeconds: Long, nowMs: Long = System.currentTimeMillis()) {
        val ttl = ttlSeconds.coerceIn(0, 86_400)
        synchronized(lock) {
            map[key(name, type)] = Entry(responseBytes.copyOf(), Decision.ALLOW, nowMs + ttl * 1000)
        }
    }

    /** Cache a block/quarantine decision (synthetic; short TTL). */
    fun putDecision(name: String, type: Int, decision: Decision, ttlSeconds: Long = 300, nowMs: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            map[key(name, type)] = Entry(null, decision, nowMs + ttlSeconds * 1000)
        }
    }

    data class Hit(val responseBytes: ByteArray?, val decision: Decision)

    fun get(name: String, type: Int, nowMs: Long = System.currentTimeMillis()): Hit? {
        synchronized(lock) {
            val e = map[key(name, type)] ?: return null
            if (e.expiryMs <= nowMs) {
                map.remove(key(name, type))
                return null
            }
            return Hit(e.responseBytes?.copyOf(), e.decision)
        }
    }

    /** Pre-warm allow decisions for a list of common domains at startup. */
    fun prewarmAllow(domains: List<String>, types: List<Int> = listOf(Constants.QTYPE_A, Constants.QTYPE_AAAA)) {
        val now = System.currentTimeMillis()
        synchronized(lock) {
            for (d in domains) for (t in types) {
                map[key(d, t)] = Entry(null, Decision.ALLOW, now + 3_600_000)
            }
        }
    }

    fun size(): Int = synchronized(lock) { map.size }
    fun clear() = synchronized(lock) { map.clear() }
}
