package com.sridhar.shielddns.domain.model

/**
 * The three protection intensities. Stored in DataStore; pushed to the VPN
 * process to reconfigure the scoring/detection parameters live.
 *
 *  - NORMAL  : static blocklist + redirect-chain detection + conservative reputation
 *              scoring (auto-block threshold 90, no quarantine). Tuned for near-zero
 *              false positives while still catching obvious redirect chains.
 *  - AGGRESSIVE: static + full scoring (auto-block ≥80, quarantine ≥60) + risky-TLD
 *              + redirect chains. Burst detection OFF. Higher blocking, small FP risk.
 *  - NUCLEAR : everything in AGGRESSIVE plus burst detection and multi-signal new-
 *              domain quarantine with frequency-trust learning.
 */
enum class ShieldLevel(val id: Int) {
    NORMAL(0),
    AGGRESSIVE(1),
    NUCLEAR(2);

    /** Whether any behavioural signals (chain, burst, scoring) are active at all. */
    val behaviouralDetectionEnabled: Boolean get() = true

    /** Whether the reputation scorer's QUARANTINE and AUTO_BLOCK thresholds apply. */
    val scoreThresholdsEnabled: Boolean get() = this != NORMAL

    /**
     * Conservative auto-block threshold used in NORMAL mode (no quarantine). A
     * domain must score above this to be auto-blocked without user interaction.
     * AGGRESSIVE/NUCLEAR use [SCORE_AUTOBLOCK] from Constants.
     */
    val conservativeAutoblockThreshold: Int get() = 90

    /** Whether risky-TLD scoring adds to the reputation score. */
    val riskyTldEnabled: Boolean get() = this != NORMAL

    /** Whether redirect-chain detection fires and chains are reconstructed. */
    val redirectChainEnabled: Boolean get() = true   // ALL levels — light but always on

    /** Whether auto-blocking happens for chains detected in NORMAL mode. */
    val chainAutoblockEnabled: Boolean get() = this != NORMAL

    /** Whether burst detection fires (nuclear only — highest FP risk). */
    val burstDetectionEnabled: Boolean get() = this == NUCLEAR

    /** Whether a newly-seen domain alone can trigger quarantine (NUCLEAR + signals). */
    val newDomainQuarantine: Boolean get() = this == NUCLEAR

    companion object {
        fun fromId(id: Int): ShieldLevel = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}
