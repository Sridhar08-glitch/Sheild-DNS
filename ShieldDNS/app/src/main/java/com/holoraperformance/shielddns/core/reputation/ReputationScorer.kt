package com.holoraperformance.shielddns.core.reputation

import com.holoraperformance.shielddns.domain.model.ShieldLevel
import com.holoraperformance.shielddns.util.Constants
import com.holoraperformance.shielddns.util.DomainUtils
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.pow

/** What the engine should do with a domain based on its reputation score. */
enum class ScoreAction { ALLOW, QUARANTINE, AUTO_BLOCK }

/** Signals that contributed to a score, for UI display and action gating. */
data class ScoreSignals(
    val newlySeen: Boolean = false,
    val inChain: Boolean = false,
    val riskyTld: Boolean = false,
    val highEntropy: Boolean = false,
    val longDomain: Boolean = false,
    val inBurst: Boolean = false,
    val homoglyphOf: String? = null,
    val frequencyTrusted: Boolean = false,
    val staticTrusted: Boolean = false,
) {
    /** Count of "risk" signals beyond bare new-domain (used for Nuclear gating). */
    fun additionalRiskSignals(): Int {
        var n = 0
        if (riskyTld) n++
        if (highEntropy) n++
        if (inBurst) n++
        if (homoglyphOf != null) n++
        if (inChain) n++
        if (longDomain) n++
        return n
    }
}

data class ScoreResult(
    val domain: String,
    val score: Int,
    val action: ScoreAction,
    val signals: ScoreSignals,
    val reasons: List<String>,
)

/**
 * Reputation scoring engine (0–100). Stateful in two ways:
 *   1. it remembers each registrable domain's score with a timestamp, halving it
 *      every 10 minutes of inactivity and forgetting it after 1 hour, so a one-
 *      off spike never permanently quarantines a legitimate site;
 *   2. it raises the instantaneous signal score to at least the decayed prior so
 *      sustained suspicious activity keeps a domain elevated.
 *
 * Action selection respects the [ShieldLevel]:
 *   * NORMAL — thresholds disabled, always ALLOW (static blocklist still applies
 *     upstream of this class).
 *   * AGGRESSIVE — score > 80 → AUTO_BLOCK, 60–80 → QUARANTINE.
 *   * NUCLEAR — same, but a *new domain* alone never quarantines; it needs the
 *     score > 60 AND at least one additional risk signal.
 *
 * Thread-safe via a [ConcurrentHashMap] of per-domain state.
 */
class ReputationScorer {

    private class ScoreState(@Volatile var score: Int, @Volatile var lastUpdatedMs: Long)

    private val state = ConcurrentHashMap<String, ScoreState>()

    /**
     * Evaluate [host] given current context. [seenBefore] is the seen-before
     * Bloom result; [frequencyCount] is its popularity counter; [inChain] and
     * [inBurst] come from behavioural detection.
     */
    fun evaluate(
        host: String,
        seenBefore: Boolean,
        frequencyCount: Int,
        inChain: Boolean,
        inBurst: Boolean,
        level: ShieldLevel,
        nowMs: Long = System.currentTimeMillis(),
    ): ScoreResult {
        val registrable = DomainUtils.registrableDomain(host)
        val reasons = ArrayList<String>(6)

        val staticTrusted = TrustedSeed.isTrusted(host)
        val frequencyTrusted = frequencyCount >= Constants.FREQUENCY_TRUST_THRESHOLD
        val newlySeen = !seenBefore
        val riskyTld = DomainUtils.hasRiskyTld(host)
        val subdomain = DomainUtils.subdomainPart(host)
        val highEntropy = subdomain.isNotEmpty() &&
            DomainUtils.shannonEntropy(subdomain) > Constants.ENTROPY_THRESHOLD
        val longDomain = host.length > Constants.DOMAIN_LENGTH_THRESHOLD
        val homoglyphOf = TrustedSeed.homoglyphMatch(host, Constants.HOMOGLYPH_LEVENSHTEIN_MAX)

        var fresh = 0

        if (newlySeen) {
            if (frequencyCount >= Constants.FREQUENCY_SOFT_THRESHOLD) {
                fresh += 5; reasons.add("New to window but seen recently (+5)")
            } else {
                fresh += 30; reasons.add("Newly seen domain (+30)")
            }
        }
        if (inChain) { fresh += 20; reasons.add("Part of redirect chain (+20)") }
        if (riskyTld) { fresh += 20; reasons.add("Risky TLD .${DomainUtils.tld(host)} (+20)") }
        if (highEntropy) { fresh += 15; reasons.add("High subdomain entropy (+15)") }
        if (longDomain) { fresh += 15; reasons.add("Domain length > 40 (+15)") }
        if (inBurst) { fresh += 10; reasons.add("Active burst member (+10)") }
        if (homoglyphOf != null) { fresh += 10; reasons.add("Look-alike of $homoglyphOf (+10)") }
        if (frequencyTrusted) { fresh -= 20; reasons.add("Frequently visited (-20)") }
        if (staticTrusted) { fresh -= 20; reasons.add("Trusted seed domain (-20)") }

        fresh = fresh.coerceIn(0, 100)

        // Merge with decayed prior score for this registrable domain.
        val prior = state[registrable]
        val decayedPrior = prior?.let { decay(it.score, nowMs - it.lastUpdatedMs) } ?: 0
        val score = max(fresh, decayedPrior).coerceIn(0, 100)

        // Persist, or drop entirely if fully decayed and no fresh signal.
        if (score <= 0) {
            state.remove(registrable)
        } else {
            state[registrable] = ScoreState(score, nowMs)
        }

        val signals = ScoreSignals(
            newlySeen = newlySeen,
            inChain = inChain,
            riskyTld = riskyTld,
            highEntropy = highEntropy,
            longDomain = longDomain,
            inBurst = inBurst,
            homoglyphOf = homoglyphOf,
            frequencyTrusted = frequencyTrusted,
            staticTrusted = staticTrusted,
        )

        val action = decideAction(score, signals, level, staticTrusted)
        return ScoreResult(host, score, action, signals, reasons)
    }

    private fun decideAction(
        score: Int,
        signals: ScoreSignals,
        level: ShieldLevel,
        staticTrusted: Boolean,
    ): ScoreAction {
        // Static-trusted domains are never auto-acted-on by reputation.
        if (staticTrusted) return ScoreAction.ALLOW
        if (!level.scoreThresholdsEnabled) return ScoreAction.ALLOW

        if (score > Constants.SCORE_AUTOBLOCK) return ScoreAction.AUTO_BLOCK

        if (score >= Constants.SCORE_QUARANTINE) {
            if (level.newDomainQuarantine) {
                // Nuclear: a new domain alone is not enough — require an extra
                // risk signal beyond "newly seen".
                val extra = signals.additionalRiskSignals()
                return if (extra >= 1) ScoreAction.QUARANTINE else ScoreAction.ALLOW
            }
            return ScoreAction.QUARANTINE
        }
        return ScoreAction.ALLOW
    }

    /** Halve the stored score once per 10-minute interval elapsed since update. */
    private fun decay(score: Int, elapsedMs: Long): Int {
        if (elapsedMs <= 0) return score
        if (elapsedMs >= Constants.SCORE_EXPIRY_MS) return 0
        val intervals = elapsedMs.toDouble() / Constants.SCORE_DECAY_INTERVAL_MS
        val decayed = score * 0.5.pow(intervals)
        return decayed.toInt().coerceIn(0, 100)
    }

    /** Sweep expired entries (call periodically from a maintenance coroutine). */
    fun sweep(nowMs: Long = System.currentTimeMillis()) {
        val it = state.entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (nowMs - e.value.lastUpdatedMs >= Constants.SCORE_EXPIRY_MS) it.remove()
        }
    }

    fun currentScore(host: String, nowMs: Long = System.currentTimeMillis()): Int {
        val registrable = DomainUtils.registrableDomain(host)
        val s = state[registrable] ?: return 0
        return decay(s.score, nowMs - s.lastUpdatedMs)
    }

    fun clear() = state.clear()
}
