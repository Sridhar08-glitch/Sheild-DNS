package com.holoraperformance.shielddns.core.redirectchain

import com.holoraperformance.shielddns.core.buffer.RollingDnsBuffer
import com.holoraperformance.shielddns.util.Constants
import com.holoraperformance.shielddns.util.DomainUtils

/** Outcome of a burst evaluation. */
data class BurstResult(
    val active: Boolean,
    val members: Set<String>,
    val uniqueRegistrableCount: Int,
)

/**
 * Detects a "burst" of newly-seen domains — the signature of a page suddenly
 * spraying DNS lookups (e.g. a malicious overlay / popunder cascade).
 *
 * Rules (Nuclear mode only):
 *   * count UNIQUE registrable domains in the last 800ms that are NOT in the
 *     seen-before cache AND NOT in the Tranco-style top seed (legitimate page
 *     loads hit many top domains, so those are excluded);
 *   * a burst fires at ≥ 5 such domains;
 *   * false-positive guard: if those domains all share a common registrable
 *     parent OR all resolve into the same /24 IP block, it's a CDN fan-out, not
 *     an attack — suppress.
 */
class BurstDetector {

    fun evaluate(
        buffer: RollingDnsBuffer,
        nowNanos: Long,
        seenBefore: (String) -> Boolean,
    ): BurstResult {
        val window = buffer.snapshot(Constants.BURST_WINDOW_NS, nowNanos)
        if (window.isEmpty()) return BurstResult(false, emptySet(), 0)

        // Unique registrable domains that are new and not top-tier.
        val candidates = LinkedHashMap<String, String?>() // registrable -> sample IP
        for (e in window) {
            val r = e.registrableDomain.ifEmpty { DomainUtils.registrableDomain(e.domain) }
            if (r.isEmpty()) continue
            if (TopDomainsSeed.contains(r)) continue
            if (seenBefore(r)) continue
            // Keep first IP we see for the registrable (for /24 guard).
            if (!candidates.containsKey(r)) candidates[r] = e.resolvedIp
            else if (candidates[r] == null) candidates[r] = e.resolvedIp
        }

        val unique = candidates.keys
        if (unique.size < Constants.BURST_UNIQUE_DOMAIN_THRESHOLD) {
            return BurstResult(false, emptySet(), unique.size)
        }

        // FP guard 1: common registrable parent (all share the same eTLD+1).
        // (Already de-duplicated by registrable, so >1 distinct registrable means
        // this guard only fires if they share a parent label cluster — check the
        // second-level grouping.)
        if (sharesCommonParent(unique)) {
            return BurstResult(false, unique, unique.size)
        }

        // FP guard 2: all in the same /24 (or /48) IP block → CDN.
        val blocks = candidates.values.filterNotNull().map { ipBlock(it) }.toSet()
        if (blocks.isNotEmpty() && blocks.size == 1) {
            return BurstResult(false, unique, unique.size)
        }

        return BurstResult(true, unique, unique.size)
    }

    /** True if every candidate is a subdomain grouping under a single parent. */
    private fun sharesCommonParent(registrables: Set<String>): Boolean {
        if (registrables.size <= 1) return true
        // Compare the parent label (the label just below the public suffix's
        // registrable). Since these are already registrable domains, identical
        // "second word" across all is a weak shared-parent signal we treat as CDN.
        val parents = registrables.map { it.substringBefore('.') }.toSet()
        return parents.size == 1
    }

    private fun ipBlock(ip: String): String {
        if (ip.contains(':')) return ip.split(':').take(3).joinToString(":")
        val o = ip.split('.')
        return if (o.size == 4) "${o[0]}.${o[1]}.${o[2]}" else ip
    }
}
