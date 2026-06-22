package com.holoraperformance.shielddns.domain.model

/**
 * The three protection intensities. Stored in DataStore; pushed to the VPN
 * process to reconfigure the scoring/detection parameters live.
 *
 *  - NORMAL: static blocklist only, behavioural detection off, score thresholds
 *    disabled. Tuned for zero false positives.
 *  - AGGRESSIVE: bigger lists, risky-TLD scoring, redirect-chain detection, score
 *    thresholds active (burst detection stays OFF).
 *  - NUCLEAR: everything in AGGRESSIVE plus burst detection and multi-signal new-
 *    domain quarantine with frequency-trust learning.
 */
enum class ShieldLevel(val id: Int) {
    NORMAL(0),
    AGGRESSIVE(1),
    NUCLEAR(2);

    val behaviouralDetectionEnabled: Boolean get() = this != NORMAL
    val scoreThresholdsEnabled: Boolean get() = this != NORMAL
    val riskyTldEnabled: Boolean get() = this != NORMAL
    val redirectChainEnabled: Boolean get() = this != NORMAL
    val burstDetectionEnabled: Boolean get() = this == NUCLEAR
    val newDomainQuarantine: Boolean get() = this == NUCLEAR

    companion object {
        fun fromId(id: Int): ShieldLevel = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}
