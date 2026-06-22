package com.holoraperformance.shielddns.core.matcher

import com.holoraperformance.shielddns.util.Constants
import com.holoraperformance.shielddns.util.DomainUtils
import java.util.concurrent.ConcurrentHashMap

/**
 * Layer 1 of the blocking engine: the static-blocklist decision facade.
 *
 * Lookup order, fastest first:
 *   1. session whitelist  → ALLOW immediately
 *   2. LFU hot cache      → return the cached decision
 *   3. session blacklist  → BLOCK (runtime "block this domain/chain" rules)
 *   4. Bloom prefilter    → if NO suffix of the host is even possibly listed, the
 *                           domain is DEFINITELY not blocked → cache+return false
 *   5. Patricia Trie      → authoritative subtree/exact/wildcard match
 *
 * The Bloom prefilter is checked against the host and each of its parent domain
 * suffixes, because subtree rules ("example.com" also blocks "ads.example.com")
 * mean the exact host may be absent while a parent is present.
 *
 * The static [trie]/[bloom] are built once and thereafter read-only; the session
 * blacklist/whitelist are mutable at runtime and synchronised.
 */
class DomainMatcher {

    @Volatile private var trie: DomainTrie = DomainTrie()
    @Volatile private var bloom: BloomFilter =
        BloomFilter.create(1024, Constants.BLOOM_BLOCKLIST_FPP)

    private val hotCache = LfuCache<Boolean>(Constants.HOT_CACHE_CAPACITY)

    // Runtime "block what just happened" additions (block domain + subdomains).
    private val sessionTrie = DomainTrie()
    private val sessionLock = Any()

    // domain -> expiryEpochMs (null = forever). Whitelisting an entry overrides
    // every block layer for that name and its subdomains.
    private val whitelist = ConcurrentHashMap<String, Long>()
    private val WHITELIST_FOREVER = Long.MAX_VALUE

    val staticDomainCount: Long get() = trie.size

    /**
     * Swap in a freshly built static index (called at startup after Trie/Bloom
     * deserialisation, and after a blocklist update rebuild).
     */
    fun setStaticIndex(newTrie: DomainTrie, newBloom: BloomFilter) {
        trie = newTrie
        bloom = newBloom
        hotCache.clear()
    }

    /** Build the static index in-process from raw rules (used by tests / rebuild). */
    fun buildStatic(rules: List<String>) {
        val newTrie = DomainTrie()
        val newBloom = BloomFilter.create(
            maxOf(1024L, rules.size.toLong()), Constants.BLOOM_BLOCKLIST_FPP
        )
        for (rule in rules) {
            if (rule.startsWith("*.")) {
                val parent = rule.substring(2)
                newTrie.insertWildcard(parent)
                newBloom.put(DomainUtils.normalize(parent))
            } else {
                newTrie.insert(rule)
                newBloom.put(DomainUtils.normalize(rule))
            }
        }
        newTrie.compress()
        setStaticIndex(newTrie, newBloom)
    }

    fun isBlocked(host: String): Boolean {
        val domain = DomainUtils.normalize(host)
        if (domain.isEmpty()) return false

        // 1. Whitelist short-circuit.
        if (isWhitelisted(domain)) return false

        // 2. Hot cache.
        hotCache.get(domain)?.let { return it }

        // 3. Session blacklist (runtime additions).
        synchronized(sessionLock) {
            if (sessionTrie.contains(domain)) {
                hotCache.put(domain, true)
                return true
            }
        }

        // 4. Bloom prefilter over the host and its parent suffixes.
        if (!bloomMightContainAnySuffix(domain)) {
            hotCache.put(domain, false)
            return false
        }

        // 5. Authoritative Trie lookup.
        val blocked = trie.contains(domain)
        hotCache.put(domain, blocked)
        return blocked
    }

    private fun bloomMightContainAnySuffix(domain: String): Boolean {
        // Check "ads.example.com", "example.com", "com" — any present means the
        // Trie must be consulted; none present means a guaranteed miss.
        var current = domain
        while (true) {
            if (bloom.mightContain(current)) return true
            val dot = current.indexOf('.')
            if (dot < 0) break
            current = current.substring(dot + 1)
            if (current.isEmpty()) break
        }
        return false
    }

    // --- Session blacklist ----------------------------------------------------

    fun blockDomain(host: String) {
        val domain = DomainUtils.normalize(host)
        if (domain.isEmpty()) return
        synchronized(sessionLock) { sessionTrie.insert(domain) }
        hotCache.put(domain, true)
    }

    fun blockDomains(hosts: Collection<String>) {
        synchronized(sessionLock) {
            for (h in hosts) {
                val d = DomainUtils.normalize(h)
                if (d.isNotEmpty()) sessionTrie.insert(d)
            }
        }
        for (h in hosts) hotCache.put(DomainUtils.normalize(h), true)
    }

    // --- Whitelist ------------------------------------------------------------

    fun whitelist(host: String, expiryEpochMs: Long? = null) {
        val domain = DomainUtils.normalize(host)
        if (domain.isEmpty()) return
        whitelist[domain] = expiryEpochMs ?: WHITELIST_FOREVER
        // Do NOT seed the hot cache here: the whitelist check runs first in
        // isBlocked(), and caching "false" would incorrectly survive expiry.
    }

    fun removeWhitelist(host: String) {
        whitelist.remove(DomainUtils.normalize(host))
    }

    fun isWhitelisted(host: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val domain = DomainUtils.normalize(host)
        if (domain.isEmpty()) return false
        // Check the domain and each parent (a whitelisted parent covers children).
        var current = domain
        while (true) {
            val expiry = whitelist[current]
            if (expiry != null) {
                if (expiry == WHITELIST_FOREVER || expiry > nowMs) return true
                whitelist.remove(current) // expired
            }
            val dot = current.indexOf('.')
            if (dot < 0) break
            current = current.substring(dot + 1)
            if (current.isEmpty() || !current.contains('.')) {
                // Don't treat a bare TLD as a whitelist key.
                if (current.isNotEmpty() && whitelist.containsKey(current)) {
                    val e = whitelist[current]!!
                    if (e == WHITELIST_FOREVER || e > nowMs) return true
                }
                break
            }
        }
        return false
    }

    /** Load whitelist entries from persistent storage at startup. */
    fun loadWhitelist(entries: Map<String, Long?>) {
        for ((domain, expiry) in entries) {
            val d = DomainUtils.normalize(domain)
            if (d.isNotEmpty()) whitelist[d] = expiry ?: WHITELIST_FOREVER
        }
    }

    fun clearSession() {
        synchronized(sessionLock) { sessionTrie.reset() }
        hotCache.clear()
    }
}
