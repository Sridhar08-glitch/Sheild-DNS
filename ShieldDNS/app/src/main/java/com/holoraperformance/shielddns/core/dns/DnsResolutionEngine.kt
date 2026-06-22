package com.holoraperformance.shielddns.core.dns

import com.holoraperformance.shielddns.core.buffer.DnsEvent
import com.holoraperformance.shielddns.core.buffer.DnsResult
import com.holoraperformance.shielddns.core.buffer.RollingDnsBuffer
import com.holoraperformance.shielddns.core.buffer.SeenBeforeCache
import com.holoraperformance.shielddns.core.matcher.DomainMatcher
import com.holoraperformance.shielddns.core.matcher.SeedBlocklist
import com.holoraperformance.shielddns.core.redirectchain.BurstDetector
import com.holoraperformance.shielddns.core.redirectchain.ChainDetector
import com.holoraperformance.shielddns.core.redirectchain.RedirectChain
import com.holoraperformance.shielddns.core.reputation.ReputationScorer
import com.holoraperformance.shielddns.core.reputation.ScoreAction
import com.holoraperformance.shielddns.data.db.entity.RuleCategory
import com.holoraperformance.shielddns.data.repository.StatisticsCollector
import com.holoraperformance.shielddns.domain.model.ShieldLevel
import com.holoraperformance.shielddns.util.Constants
import com.holoraperformance.shielddns.util.DomainUtils

/**
 * The DNS decision brain. Implements the full resolution priority chain:
 *
 *   1. cache (recent block/allow decision) — avoids re-querying blocked domains
 *   2. whitelist           → ALLOW (resolve upstream, skip blocking/scoring)
 *   3. static blocklist    → NXDOMAIN (synthetic, no upstream)
 *   4. reputation auto-block → NXDOMAIN ; quarantine → SERVFAIL (block first,
 *      notify second — never resolve then ask)
 *   5–8. upstream via [UpstreamResolver] (DoH → DoT → plain, primary then
 *      secondary provider)
 *   + CNAME uncloaking on the response (every hop checked)
 *   + IPv6 symmetry (block decisions are name-based, so A and AAAA are equal)
 *
 * Every query is recorded into the [RollingDnsBuffer] and fed to burst / redirect
 * chain detection. Nothing is persisted.
 */
class DnsResolutionEngine(
    private val matcher: DomainMatcher,
    private val buffer: RollingDnsBuffer,
    private val seenCache: SeenBeforeCache,
    private val scorer: ReputationScorer,
    private val cache: DnsCache,
    private val chainDetector: ChainDetector,
    private val burstDetector: BurstDetector,
    private val stats: StatisticsCollector,
) {
    interface Callbacks {
        fun onQuarantine(domain: String, score: Int, appUid: Int?)
        fun onAutoBlocked(domain: String, score: Int)
        fun onChainDetected(chain: RedirectChain)
    }

    @Volatile var level: ShieldLevel = ShieldLevel.NORMAL
    @Volatile var paused: Boolean = false
    @Volatile var callbacks: Callbacks? = null

    @Volatile private var primary: UpstreamResolver? = null
    @Volatile private var secondary: UpstreamResolver? = null

    private val popunderSet: Set<String> = SeedBlocklist.POPUNDER_NETWORKS.toHashSet()

    fun setResolvers(primary: UpstreamResolver, secondary: UpstreamResolver?) {
        this.primary = primary
        this.secondary = secondary
    }

    /**
     * Resolve a raw DNS [query] from [appUid]. Returns the response bytes to write
     * back into the tunnel (a synthetic NXDOMAIN/SERVFAIL for blocked/quarantined
     * names, or the real upstream answer).
     */
    fun handle(query: ByteArray, appUid: Int?): ByteArray {
        val parsed = try { DnsMessage.parse(query) } catch (_: Exception) {
            // Unparseable: forward upstream verbatim, else SERVFAIL.
            return resolveUpstream(query) ?: DnsMessage.buildSyntheticResponse(query, Constants.RCODE_SERVFAIL)
        }
        val name = parsed.primaryName()
        val type = parsed.primaryType()
        if (name.isEmpty()) {
            return resolveUpstream(query) ?: DnsMessage.buildSyntheticResponse(query, Constants.RCODE_SERVFAIL)
        }

        val nowNanos = System.nanoTime()
        val registrable = DomainUtils.registrableDomain(name)
        val startMs = System.currentTimeMillis()

        if (paused) {
            val resp = resolveUpstream(query) ?: DnsMessage.buildSyntheticResponse(query, Constants.RCODE_SERVFAIL)
            recordEvent(nowNanos, name, type, registrable, appUid, DnsResult.ALLOWED, 0, parseFirstIp(resp), startMs)
            return resp
        }

        // 1. Cache.
        cache.get(name, type)?.let { hit ->
            return when (hit.decision) {
                DnsCache.Decision.BLOCK -> {
                    recordEvent(nowNanos, name, type, registrable, appUid, DnsResult.BLOCKED, 0, null, startMs, categoryFor(registrable))
                    DnsMessage.buildSyntheticResponse(query, Constants.RCODE_NXDOMAIN)
                }
                DnsCache.Decision.QUARANTINE -> {
                    recordEvent(nowNanos, name, type, registrable, appUid, DnsResult.QUARANTINED, 0, null, startMs)
                    DnsMessage.buildSyntheticResponse(query, Constants.RCODE_SERVFAIL)
                }
                DnsCache.Decision.ALLOW -> {
                    val bytes = hit.responseBytes
                    if (bytes != null) {
                        DnsMessage.rewriteId(bytes, parsed.id)
                        recordEvent(nowNanos, name, type, registrable, appUid, DnsResult.ALLOWED, 0, parseFirstIp(bytes), startMs)
                        bytes
                    } else {
                        resolveAllowed(query, parsed, name, type, registrable, appUid, nowNanos, startMs)
                    }
                }
            }
        }

        // 2. Whitelist short-circuit.
        if (matcher.isWhitelisted(name)) {
            return resolveAllowed(query, parsed, name, type, registrable, appUid, nowNanos, startMs)
        }

        // 3. Static blocklist (name-based ⇒ A and AAAA both covered).
        if (matcher.isBlocked(name)) {
            cache.putDecision(name, type, DnsCache.Decision.BLOCK)
            recordEvent(nowNanos, name, type, registrable, appUid, DnsResult.BLOCKED, 0, null, startMs, categoryFor(registrable))
            return DnsMessage.buildSyntheticResponse(query, Constants.RCODE_NXDOMAIN)
        }

        // 4. Behavioural + reputation scoring (pre-resolution; block before resolve).
        val seenBefore = seenCache.hasSeen(registrable)
        val freq = seenCache.frequencyOf(registrable)

        var inBurst = false
        if (level.burstDetectionEnabled) {
            val burst = burstDetector.evaluate(buffer, nowNanos) { seenCache.hasSeen(it) }
            if (burst.active) {
                buffer.pauseEvictionForBurst(nowNanos)
                inBurst = burst.members.contains(registrable)
            }
        }

        if (level.scoreThresholdsEnabled) {
            val score = scorer.evaluate(
                host = name, seenBefore = seenBefore, frequencyCount = freq,
                inChain = false, inBurst = inBurst, level = level, nowMs = startMs
            )
            when (score.action) {
                ScoreAction.AUTO_BLOCK -> {
                    matcher.blockDomain(name)
                    cache.putDecision(name, type, DnsCache.Decision.BLOCK)
                    seenCache.observe(registrable)
                    recordEvent(nowNanos, name, type, registrable, appUid, DnsResult.BLOCKED, score.score, null, startMs, categoryFor(registrable))
                    callbacks?.onAutoBlocked(name, score.score)
                    return DnsMessage.buildSyntheticResponse(query, Constants.RCODE_NXDOMAIN)
                }
                ScoreAction.QUARANTINE -> {
                    cache.putDecision(name, type, DnsCache.Decision.QUARANTINE, ttlSeconds = 120)
                    seenCache.observe(registrable)
                    recordEvent(nowNanos, name, type, registrable, appUid, DnsResult.QUARANTINED, score.score, null, startMs)
                    callbacks?.onQuarantine(name, score.score, appUid)
                    return DnsMessage.buildSyntheticResponse(query, Constants.RCODE_SERVFAIL)
                }
                ScoreAction.ALLOW -> { /* fall through to resolve */ }
            }
        }

        // 5–8. Resolve upstream, then CNAME-uncloak the answer.
        return resolveAllowed(query, parsed, name, type, registrable, appUid, nowNanos, startMs)
    }

    private fun resolveAllowed(
        query: ByteArray, parsedQuery: DnsMessage, name: String, type: Int,
        registrable: String, appUid: Int?, nowNanos: Long, startMs: Long,
    ): ByteArray {
        val response = resolveUpstream(query)
            ?: return DnsMessage.buildSyntheticResponse(query, Constants.RCODE_SERVFAIL).also {
                recordEvent(nowNanos, name, type, registrable, appUid, DnsResult.SERVFAIL, 0, null, startMs)
            }

        // CNAME uncloaking: inspect the resolved chain; block if any hop is listed.
        val parsedResp = try { DnsMessage.parse(response) } catch (_: Exception) { null }
        if (parsedResp != null) {
            val uncloaker = CnameUncloaker { matcher.isBlocked(it) }
            val result = uncloaker.inspect(parsedResp)
            if (result.blocked) {
                cache.putDecision(name, type, DnsCache.Decision.BLOCK)
                recordEvent(nowNanos, name, type, registrable, appUid, DnsResult.BLOCKED, 0, null, startMs, categoryFor(registrable))
                return DnsMessage.buildSyntheticResponse(query, Constants.RCODE_NXDOMAIN)
            }
        }

        val firstIp = parsedResp?.firstResolvedIp()
        val ttl = minTtl(parsedResp)
        cache.putResponse(name, type, response, ttl)
        DnsMessage.rewriteId(response, parsedQuery.id)
        recordEvent(nowNanos, name, type, registrable, appUid, DnsResult.ALLOWED, 0, firstIp, startMs)
        return response
    }

    private fun resolveUpstream(query: ByteArray): ByteArray? {
        val p = primary
        val s = secondary
        if (p != null) p.resolve(query)?.let { return it }
        if (s != null) s.resolve(query)?.let { return it }
        return null
    }

    /** Record into the buffer, run chain detection, update caches + stats. */
    private fun recordEvent(
        nowNanos: Long, name: String, type: Int, registrable: String, appUid: Int?,
        result: DnsResult, riskScore: Int, resolvedIp: String?, startMs: Long,
        category: Int = RuleCategory.AD,
    ) {
        val event = DnsEvent(
            timestampNanos = nowNanos, domain = name, queryType = type,
            registrableDomain = registrable, appUid = appUid,
            resolverUsed = primary?.let { "upstream" } ?: "synthetic",
            result = result, riskScore = riskScore, resolvedIp = resolvedIp,
        )
        val stored = buffer.record(event) ?: return // deduped within 100ms

        // Update seen-before + frequency for allowed/observed names.
        if (result == DnsResult.ALLOWED) seenCache.observe(registrable)

        // Redirect-chain reconstruction.
        if (level.redirectChainEnabled) {
            chainDetector.onEvent(stored, buffer)?.let { chain ->
                callbacks?.onChainDetected(chain)
            }
        }

        val latency = (System.currentTimeMillis() - startMs).toInt().coerceAtLeast(0)
        stats.record(name, result, category, latency)
    }

    private fun categoryFor(registrable: String): Int =
        if (popunderSet.contains(registrable)) RuleCategory.POPUNDER else RuleCategory.TRACKER

    private fun minTtl(msg: DnsMessage?): Long {
        if (msg == null) return 60
        val ttls = msg.answers.map { it.ttl }.filter { it > 0 }
        return if (ttls.isEmpty()) 60 else ttls.min().coerceIn(5, 86_400)
    }

    private fun parseFirstIp(response: ByteArray): String? =
        runCatching { DnsMessage.parse(response).firstResolvedIp() }.getOrNull()

    fun prune() {
        val nowNanos = System.nanoTime()
        chainDetector.prune(nowNanos, buffer.retentionNanos)
        scorer.sweep()
    }
}
