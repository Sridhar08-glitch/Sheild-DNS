package com.holoraperformance.shielddns.core

import com.holoraperformance.shielddns.core.reputation.ReputationScorer
import com.holoraperformance.shielddns.core.reputation.ScoreAction
import com.holoraperformance.shielddns.domain.model.ShieldLevel
import com.holoraperformance.shielddns.util.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReputationScorerTest {

    private val now = 1_000_000_000L

    @Test
    fun normal_level_never_acts() {
        val s = ReputationScorer()
        val r = s.evaluate(
            host = "abcdefghijklmnop.example.xyz",
            seenBefore = false, frequencyCount = 0,
            inChain = true, inBurst = true,
            level = ShieldLevel.NORMAL, nowMs = now
        )
        assertEquals(ScoreAction.ALLOW, r.action)
    }

    @Test
    fun trusted_domain_immune() {
        val s = ReputationScorer()
        val r = s.evaluate(
            host = "ads.google.com",
            seenBefore = false, frequencyCount = 0,
            inChain = true, inBurst = true,
            level = ShieldLevel.NUCLEAR, nowMs = now
        )
        assertEquals(ScoreAction.ALLOW, r.action)
        assertTrue(r.signals.staticTrusted)
        assertTrue(r.score < Constants.SCORE_QUARANTINE)
    }

    @Test
    fun aggressive_quarantine_band() {
        val s = ReputationScorer()
        // newlySeen(+30) + riskyTld(+20) + highEntropy(+15) = 65 -> quarantine.
        val r = s.evaluate(
            host = "abcdefghijklmnop.example.xyz",
            seenBefore = false, frequencyCount = 0,
            inChain = false, inBurst = false,
            level = ShieldLevel.AGGRESSIVE, nowMs = now
        )
        assertEquals(65, r.score)
        assertEquals(ScoreAction.QUARANTINE, r.action)
    }

    @Test
    fun aggressive_autoblock_band() {
        val s = ReputationScorer()
        // +30 +20 +15 +20(chain) = 85 -> auto-block.
        val r = s.evaluate(
            host = "abcdefghijklmnop.example.xyz",
            seenBefore = false, frequencyCount = 0,
            inChain = true, inBurst = false,
            level = ShieldLevel.AGGRESSIVE, nowMs = now
        )
        assertEquals(85, r.score)
        assertEquals(ScoreAction.AUTO_BLOCK, r.action)
    }

    @Test
    fun nuclear_quarantines_with_additional_signal() {
        val s = ReputationScorer()
        val r = s.evaluate(
            host = "abcdefghijklmnop.example.xyz",
            seenBefore = false, frequencyCount = 0,
            inChain = false, inBurst = false,
            level = ShieldLevel.NUCLEAR, nowMs = now
        )
        // Has risky TLD + high entropy as additional signals -> quarantine.
        assertEquals(ScoreAction.QUARANTINE, r.action)
        assertTrue(r.signals.additionalRiskSignals() >= 1)
    }

    @Test
    fun frequency_trust_lowers_score() {
        val s = ReputationScorer()
        val trusted = s.evaluate(
            host = "shop.example.com",
            seenBefore = true, frequencyCount = Constants.FREQUENCY_TRUST_THRESHOLD,
            inChain = false, inBurst = false,
            level = ShieldLevel.NUCLEAR, nowMs = now
        )
        assertTrue(trusted.signals.frequencyTrusted)
        assertEquals(ScoreAction.ALLOW, trusted.action)
    }

    @Test
    fun score_decays_over_time() {
        val s = ReputationScorer()
        s.evaluate(
            host = "abcdefghijklmnop.example.xyz",
            seenBefore = false, frequencyCount = 0,
            inChain = true, inBurst = false,
            level = ShieldLevel.AGGRESSIVE, nowMs = now
        )
        assertEquals(85, s.currentScore("abcdefghijklmnop.example.xyz", now))
        val tenMinLater = now + Constants.SCORE_DECAY_INTERVAL_MS
        val decayed = s.currentScore("abcdefghijklmnop.example.xyz", tenMinLater)
        assertTrue(decayed in 38..47) // ~half of 85
        val expired = s.currentScore("abcdefghijklmnop.example.xyz", now + Constants.SCORE_EXPIRY_MS)
        assertEquals(0, expired)
    }
}
