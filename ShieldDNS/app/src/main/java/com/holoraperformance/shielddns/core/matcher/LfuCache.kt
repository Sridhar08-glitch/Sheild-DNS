package com.holoraperformance.shielddns.core.matcher

/**
 * A classic O(1) Least-Frequently-Used cache (Java/Kotlin port of the standard
 * frequency-bucket design). Used as the blocking engine's "hot cache" of recent
 * domain decisions so repeat queries skip the Trie/Bloom path entirely.
 *
 * Ties at the same frequency are broken LRU-style (the oldest within the lowest
 * frequency bucket is evicted first). All operations are synchronised because
 * the DNS pipeline may resolve concurrently.
 */
class LfuCache<V>(private val capacity: Int) {

    private val keyToVal = HashMap<String, V>()
    private val keyToFreq = HashMap<String, Int>()
    private val freqToKeys = HashMap<Int, LinkedHashSet<String>>()
    private var minFreq = 0
    private val lock = Any()

    fun get(key: String): V? = synchronized(lock) {
        if (!keyToVal.containsKey(key)) return null
        bumpFrequency(key)
        keyToVal[key]
    }

    fun put(key: String, value: V) = synchronized(lock) {
        if (capacity <= 0) return
        if (keyToVal.containsKey(key)) {
            keyToVal[key] = value
            bumpFrequency(key)
            return
        }
        if (keyToVal.size >= capacity) evictLfu()
        keyToVal[key] = value
        keyToFreq[key] = 1
        freqToKeys.getOrPut(1) { LinkedHashSet() }.add(key)
        minFreq = 1
    }

    fun contains(key: String): Boolean = synchronized(lock) { keyToVal.containsKey(key) }

    fun size(): Int = synchronized(lock) { keyToVal.size }

    fun clear() = synchronized(lock) {
        keyToVal.clear()
        keyToFreq.clear()
        freqToKeys.clear()
        minFreq = 0
    }

    private fun bumpFrequency(key: String) {
        val freq = keyToFreq[key] ?: return
        keyToFreq[key] = freq + 1
        freqToKeys[freq]?.let { bucket ->
            bucket.remove(key)
            if (bucket.isEmpty()) {
                freqToKeys.remove(freq)
                if (minFreq == freq) minFreq = freq + 1
            }
        }
        freqToKeys.getOrPut(freq + 1) { LinkedHashSet() }.add(key)
    }

    private fun evictLfu() {
        val bucket = freqToKeys[minFreq] ?: return
        val it = bucket.iterator()
        if (!it.hasNext()) return
        val evict = it.next()
        it.remove()
        if (bucket.isEmpty()) freqToKeys.remove(minFreq)
        keyToVal.remove(evict)
        keyToFreq.remove(evict)
    }
}
