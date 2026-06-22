package com.holoraperformance.shielddns.core.reputation

import com.holoraperformance.shielddns.util.DomainUtils

/**
 * Static "never auto-block without explicit user action" allow seed, plus a
 * small Tranco-style top-domain list used for homoglyph comparison. Matching is
 * done on the registrable domain so subdomains (e.g. apis.google.com) inherit
 * the trust.
 */
object TrustedSeed {

    val TRUSTED: Set<String> = hashSetOf(
        "google.com", "googleapis.com", "gstatic.com", "microsoft.com",
        "apple.com", "icloud.com", "cloudflare.com", "akamaihd.net",
        "fastly.net", "amazonaws.com", "github.com", "mozilla.org",
        "youtube.com", "netflix.com", "spotify.com", "twitter.com",
        "instagram.com", "facebook.com", "whatsapp.com", "reddit.com"
    )

    /**
     * A compact set of high-traffic registrable domains used as the reference
     * for homoglyph / typosquat detection (Levenshtein <= 2 against these flags a
     * likely look-alike). Kept small and high-value to avoid false positives.
     */
    val TOP_LOOKALIKE_REFERENCE: Set<String> = hashSetOf(
        "google.com", "youtube.com", "facebook.com", "amazon.com",
        "apple.com", "microsoft.com", "netflix.com", "instagram.com",
        "twitter.com", "reddit.com", "wikipedia.org", "paypal.com",
        "linkedin.com", "whatsapp.com", "spotify.com", "github.com",
        "tiktok.com", "office.com", "live.com", "yahoo.com",
        "bankofamerica.com", "chase.com", "wellsfargo.com", "coinbase.com",
        "binance.com", "dropbox.com", "adobe.com", "steamcommunity.com"
    )

    fun isTrusted(host: String): Boolean =
        TRUSTED.contains(DomainUtils.registrableDomain(host))

    /**
     * Returns the reference domain a [host] is a homoglyph/typo of (edit distance
     * <= [maxDistance] but not identical), or null. Compares registrable domains.
     */
    fun homoglyphMatch(host: String, maxDistance: Int): String? {
        val registrable = DomainUtils.registrableDomain(host)
        if (registrable.isEmpty()) return null
        if (TOP_LOOKALIKE_REFERENCE.contains(registrable)) return null // exact = legit
        for (ref in TOP_LOOKALIKE_REFERENCE) {
            // Quick length gate before the (capped) edit-distance computation.
            if (kotlin.math.abs(ref.length - registrable.length) > maxDistance) continue
            val d = DomainUtils.levenshtein(registrable, ref, maxDistance)
            if (d in 1..maxDistance) return ref
        }
        return null
    }
}
