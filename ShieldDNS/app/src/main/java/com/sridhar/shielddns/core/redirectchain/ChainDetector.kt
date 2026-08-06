package com.sridhar.shielddns.core.redirectchain

import com.sridhar.shielddns.core.buffer.DnsEvent
import com.sridhar.shielddns.core.buffer.RollingDnsBuffer
import com.sridhar.shielddns.util.Constants
import com.sridhar.shielddns.util.DomainUtils
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Reconstructs redirect chains from the rolling DNS buffer.
 *
 * Redesigned from a strict-timing rule to a scoring approach:
 *
 *   * Look at a 3-second window (up from 1.5s) to catch slower server-side
 *     redirect chains.
 *   * A chain is scored by: hop count, IP-block diversity, gap consistency,
 *     and whether the chain ends without a known CDN.
 *   * Minimum score 40 is required (prevents false positives from normal
 *     page loads that happen to touch multiple unique hosts).
 *   * Gaps up to 500ms between consecutive hops are allowed (up from 150ms)
 *     with a small score penalty per gap overage.
 *   * Domains with the SAME IP as a prior hop are still excluded (CDN fan-out
 *     guard), unless the IP is null (resolver error → include cautiously).
 *
 * Detected chains are kept in a short-lived map for the Chains screen and
 * pruned as they age out of the buffer window.
 */
class ChainDetector {

    private val chains = ConcurrentHashMap<String, RedirectChain>()

    /** Returns a newly detected chain if this event completed one, else null. */
    fun onEvent(event: DnsEvent, buffer: RollingDnsBuffer): RedirectChain? {
        val now = event.timestampNanos
        val window = buffer.snapshot(WINDOW_NS, now)
            .filter { it.chainId == null }
            .sortedBy { it.timestampNanos }
        if (window.size < Constants.CHAIN_MIN_HOPS) return null

        // Build candidate runs: consecutive hops with gap < MAX_GAP and
        // a different resolved IP (same IP = CDN, skip).
        val best = longestScoredRun(window) ?: return null
        if (best.size < Constants.CHAIN_MIN_HOPS) return null

        val score = scoreChain(best)
        if (score < MIN_CHAIN_SCORE) return null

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
            confidence = confidence(score),
            firstSeenNanos = best.first().timestampNanos,
            lastSeenNanos = best.last().timestampNanos,
        )
        chains[chainId] = chain
        return chain
    }

    /**
     * Find the longest scoring run in [window] where:
     *   - consecutive gap < MAX_GAP_NS
     *   - resolved IP is different from the previous hop's (or one of them is null)
     */
    private fun longestScoredRun(window: List<DnsEvent>): List<DnsEvent>? {
        var run = ArrayList<DnsEvent>()
        var best = ArrayList<DnsEvent>()
        var prev: DnsEvent? = null

        for (e in window) {
            val p = prev
            if (p == null) {
                run = arrayListOf(e)
            } else {
                val gap = e.timestampNanos - p.timestampNanos
                val ipDiffers = p.resolvedIp == null || e.resolvedIp == null ||
                    e.resolvedIp != p.resolvedIp
                if (gap in 1..MAX_GAP_NS && ipDiffers) {
                    run.add(e)
                } else {
                    if (run.size > best.size) best = ArrayList(run)
                    run = arrayListOf(e)
                }
            }
            prev = e
        }
        if (run.size > best.size) best = run
        return if (best.size >= Constants.CHAIN_MIN_HOPS) best else null
    }

    /**
     * Score 0–100:
     *   +30 base for meeting the 3-hop minimum
     *   +5 per additional hop (cap at +25)
     *   +20 for IP-block diversity (≥3 different /24s)
     *   +10 for IP-block diversity (exactly 2 different /24s)
     *   -2 per hop whose gap exceeded the original strict 150ms threshold
     *   -10 if the chain has fewer than 3 unique registrable domains
     */
    private fun scoreChain(hops: List<DnsEvent>): Int {
        var score = 30
        score += ((hops.size - Constants.CHAIN_MIN_HOPS) * 5).coerceAtMost(25)

        val blocks = hops.mapNotNull { it.resolvedIp }.map { ipBlock(it) }.toSet()
        score += when {
            blocks.size >= 3 -> 20
            blocks.size == 2 -> 10
            else -> 0
        }

        // Penalise hops that exceeded the original strict gap limit.
        val strictGapNs = Constants.CHAIN_MAX_GAP_NS
        for (i in 1 until hops.size) {
            val gap = hops[i].timestampNanos - hops[i - 1].timestampNanos
            if (gap > strictGapNs) score -= 2
        }

        // Penalise if all hops are from the same registrable domain (CDN subdomain fan-out).
        val registrables = hops.map { DomainUtils.registrableDomain(it.domain) }.toSet()
        if (registrables.size < 3) score -= 10

        return score.coerceIn(0, 100)
    }

    private fun confidence(score: Int): ChainConfidence = when {
        score >= 70 -> ChainConfidence.HIGH
        score >= 50 -> ChainConfidence.MEDIUM
        else        -> ChainConfidence.LOW
    }

    /** /24 for IPv4, /48 for IPv6 — used to distinguish networks. */
    private fun ipBlock(ip: String): String {
        if (ip.contains(':')) {
            return ip.split(':').take(3).joinToString(":")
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

    companion object {
        // Wider window to catch slower server-side redirect chains.
        private const val WINDOW_NS = 3_000_000_000L  // 3 seconds (up from 1.5s)
        // More lenient per-hop gap — real redirect chains can be slow.
        private const val MAX_GAP_NS = 500_000_000L   // 500ms (up from 150ms)
        // Minimum score for a candidate run to be treated as a chain.
        private const val MIN_CHAIN_SCORE = 40
    }
}
