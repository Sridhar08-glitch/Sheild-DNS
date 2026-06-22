package com.holoraperformance.shielddns.core.buffer

/** Outcome of a DNS query as decided by the resolution pipeline. */
enum class DnsResult {
    ALLOWED,
    BLOCKED,
    QUARANTINED,
    SERVFAIL
}

/**
 * A single DNS event held in the [RollingDnsBuffer]. This is **in-memory only**,
 * never persisted and never written to logs/disk. It is the evidence source for
 * "Block What Just Happened", burst/redirect-chain detection, and the live Logs
 * screen — all of which operate on a short rolling window.
 *
 * Timestamps use [System.nanoTime] (monotonic) for accurate inter-event gap math.
 */
data class DnsEvent(
    val timestampNanos: Long,
    val domain: String,
    val queryType: Int,
    val registrableDomain: String,
    val appUid: Int?,
    val resolverUsed: String,
    val result: DnsResult,
    val riskScore: Int,
    val resolvedIp: String?,
    /** Set when this event has been clustered into a detected redirect chain. */
    @Volatile var chainId: String? = null,
)
