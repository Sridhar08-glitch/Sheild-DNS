package com.holoraperformance.shielddns.core.redirectchain

/** Confidence that a detected cluster is a real redirect chain (vs. CDN noise). */
enum class ChainConfidence { LOW, MEDIUM, HIGH }

/** One hop in a reconstructed chain. */
data class ChainHop(
    val domain: String,
    val resolvedIp: String?,
    val riskScore: Int,
    val timestampNanos: Long,
    /** Gap to the previous hop in milliseconds (0 for the first hop). */
    val gapMs: Long,
)

/**
 * A reconstructed redirect chain inferred from DNS timing. This is explicitly an
 * inference — the UI always shows a disclaimer that it may not match the exact
 * browser redirect path.
 */
data class RedirectChain(
    val chainId: String,
    val hops: List<ChainHop>,
    val confidence: ChainConfidence,
    val firstSeenNanos: Long,
    val lastSeenNanos: Long,
) {
    val domains: List<String> get() = hops.map { it.domain }

    fun exportText(): String = buildString {
        append("ShieldDNS redirect chain ").append(chainId).append('\n')
        append("Confidence: ").append(confidence.name).append('\n')
        append("(Inferred from DNS timing; may not match the browser path exactly)\n")
        hops.forEachIndexed { i, h ->
            append(i + 1).append(". ").append(h.domain)
            h.resolvedIp?.let { append("  [").append(it).append(']') }
            append("  risk=").append(h.riskScore)
            if (i > 0) append("  +").append(h.gapMs).append("ms")
            append('\n')
        }
    }
}
