package com.holoraperformance.shielddns.core.redirectchain

import com.holoraperformance.shielddns.core.buffer.DnsEvent
import com.holoraperformance.shielddns.core.buffer.RollingDnsBuffer
import com.holoraperformance.shielddns.util.Constants
import com.holoraperformance.shielddns.util.DomainUtils
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Reconstructs redirect chains from the rolling DNS buffer.
 *
 * Algorithm (per the spec):
 *   1. On each new event, look back over the last 1.5s for events that have no
 *      chainId yet.
 *   2. Cluster events whose consecutive gap < 150ms AND that resolve to a
 *      different IP than the previous hop (same IP ⇒ CDN, not a redirect).
 *   3. If a cluster has ≥ 3 hops, assign a fresh chainId to every member.
 *   4. Confidence scales with IP-block diversity: more distinct /24 blocks ⇒
 *      higher confidence; all-same-block ⇒ low (likely CDN).
 *
 * Detected chains are kept in a short-lived map for the Chains screen and pruned
 * as they age out of the buffer window.
 */
class ChainDetector {

    private val chains = ConcurrentHashMap<String, RedirectChain>()

    /** Returns a newly detected chain if this event completed one, else null. */
    fun onEvent(event: DnsEvent, buffer: RollingDnsBuffer): RedirectChain? {
        val now = event.timestampNanos
        val window = buffer.snapshot(Constants.CHAIN_WINDOW_NS, now)
            .filter { it.chainId == null }
            .sortedBy { it.timestampNanos }
        if (window.size < Constants.CHAIN_MIN_HOPS) return null

        // Find the longest qualifying run ending at the latest event.
        var run = ArrayList<DnsEvent>()
        var best = ArrayList<DnsEvent>()
        var prev: DnsEvent? = null
        for (e in window) {
            val p = prev
            if (p == null) {
                run = arrayListOf(e)
            } else {
                val gap = e.timestampNanos - p.timestampNanos
                val differentIp = e.resolvedIp != null && p.resolvedIp != null &&
                    e.resolvedIp != p.resolvedIp
                if (gap in 1 until Constants.CHAIN_MAX_GAP_NS && differentIp) {
                    run.add(e)
                } else {
                    if (run.size > best.size) best = ArrayList(run)
                    run = arrayListOf(e)
                }
            }
            prev = e
        }
        if (run.size > best.size) best = run

        if (best.size < Constants.CHAIN_MIN_HOPS) return null

        val chainId = UUID.randomUUID().toString()
        best.forEach { it.chainId = chainId }

        val hops = best.mapIndexed { i, e ->
            ChainHop(
                domain = e.domain,
                resolvedIp = e.resolvedIp,
                riskScore = e.riskScore,
                timestampNanos = e.timestampNanos,
                gapMs = if (i == 0) 0 else (e.timestampNanos - best[i - 1].timestampNanos) / 1_000_000,
            )
        }
        val chain = RedirectChain(
            chainId = chainId,
            hops = hops,
            confidence = confidence(best),
            firstSeenNanos = best.first().timestampNanos,
            lastSeenNanos = best.last().timestampNanos,
        )
        chains[chainId] = chain
        return chain
    }

    /** IP-block diversity → confidence. */
    private fun confidence(events: List<DnsEvent>): ChainConfidence {
        val blocks = events.mapNotNull { it.resolvedIp }.map { ipBlock(it) }.toSet()
        return when {
            blocks.size >= 3 -> ChainConfidence.HIGH
            blocks.size == 2 -> ChainConfidence.MEDIUM
            else -> ChainConfidence.LOW
        }
    }

    /** /24 for IPv4, /48 for IPv6, used to tell "same network" from "different". */
    private fun ipBlock(ip: String): String {
        if (ip.contains(':')) {
            val groups = ip.split(':')
            return groups.take(3).joinToString(":")
        }
        val octets = ip.split('.')
        return if (octets.size == 4) "${octets[0]}.${octets[1]}.${octets[2]}" else ip
    }

    fun activeChains(): List<RedirectChain> =
        chains.values.sortedByDescending { it.lastSeenNanos }

    fun chain(chainId: String): RedirectChain? = chains[chainId]

    fun activeCount(): Int = chains.size

    /** Drop chains whose last hop is older than the buffer window. */
    fun prune(nowNanos: Long, retentionNanos: Long) {
        val cutoff = nowNanos - retentionNanos
        val it = chains.entries.iterator()
        while (it.hasNext()) {
            if (it.next().value.lastSeenNanos < cutoff) it.remove()
        }
    }

    fun domainsForChain(chainId: String): List<String> =
        chains[chainId]?.domains?.map { DomainUtils.normalize(it) } ?: emptyList()

    fun clear() = chains.clear()
}
