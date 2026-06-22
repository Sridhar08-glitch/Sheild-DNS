package com.holoraperformance.shielddns.util

import java.net.IDN
import java.util.Locale
import kotlin.math.ln
import kotlin.math.min

/**
 * Pure-function domain helpers used across the matcher, reputation, buffer and
 * chain-detection code. Everything here is allocation-light and side-effect-free
 * so it is safe to call on the hot DNS path.
 *
 * eTLD+1 ("registrable domain") is computed against an embedded subset of the
 * Mozilla Public Suffix List. The embedded set covers the common multi-label
 * suffixes (co.uk, com.au, etc.) plus a handful of long public suffixes. For a
 * production release you can drop the full `public_suffix_list.dat` into assets
 * and call [loadPublicSuffixes] at startup to replace the embedded set; the
 * algorithm is identical either way.
 */
object DomainUtils {

    /**
     * Public suffixes (the part the user cannot register *under* directly). Only
     * multi-label and notable single-label entries are listed — single-label
     * TLDs ("com", "net", ...) are handled implicitly by the algorithm (the last
     * label is always treated as a suffix).
     *
     * `!` exception rules and `*` wildcard rules are supported by [registrableDomain].
     */
    private val DEFAULT_PUBLIC_SUFFIXES: MutableSet<String> = hashSetOf(
        // United Kingdom
        "co.uk", "org.uk", "me.uk", "ltd.uk", "plc.uk", "net.uk", "sch.uk", "gov.uk", "ac.uk",
        // Australia
        "com.au", "net.au", "org.au", "edu.au", "gov.au", "id.au",
        // Japan
        "co.jp", "or.jp", "ne.jp", "ac.jp", "go.jp", "ad.jp",
        // Brazil
        "com.br", "net.br", "org.br", "gov.br", "edu.br",
        // India
        "co.in", "net.in", "org.in", "gen.in", "firm.in", "ind.in",
        // South Africa, NZ, etc.
        "co.za", "org.za", "co.nz", "net.nz", "org.nz", "govt.nz", "ac.nz",
        // China / Hong Kong
        "com.cn", "net.cn", "org.cn", "gov.cn", "com.hk", "org.hk",
        // Korea, Singapore, Mexico, Spain, Russia commercial
        "co.kr", "or.kr", "com.sg", "com.mx", "com.es", "com.ru", "org.ru", "net.ru",
        // Wildcard public suffixes (anything one label under these is a suffix)
        "*.compute.amazonaws.com", "*.cloudfront.net",
        // Long public suffixes used by hosting providers
        "github.io", "githubusercontent.com", "web.app", "firebaseapp.com",
        "pages.dev", "workers.dev", "vercel.app", "netlify.app",
        "blogspot.com", "appspot.com", "azurewebsites.net", "herokuapp.com",
        "s3.amazonaws.com"
    )

    /** Exception rules from the PSL (a leading "!" entry). Rare; kept for completeness. */
    private val DEFAULT_PUBLIC_SUFFIX_EXCEPTIONS: MutableSet<String> = hashSetOf(
        "city.kawasaki.jp", "city.kitakyushu.jp", "city.kobe.jp",
        "city.nagoya.jp", "city.sapporo.jp", "city.sendai.jp", "city.yokohama.jp"
    )

    @Volatile private var publicSuffixes: Set<String> = DEFAULT_PUBLIC_SUFFIXES
    @Volatile private var publicSuffixExceptions: Set<String> = DEFAULT_PUBLIC_SUFFIX_EXCEPTIONS

    /**
     * Replace the embedded suffix list with a fuller one (e.g. parsed from the
     * bundled Mozilla PSL). Lines starting with `//` and blank lines are ignored;
     * `!` exception rules and `*.` wildcard rules are honoured.
     */
    fun loadPublicSuffixes(lines: Sequence<String>) {
        val suffixes = HashSet<String>(DEFAULT_PUBLIC_SUFFIXES.size + 8192)
        val exceptions = HashSet<String>(64)
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("//")) continue
            when {
                line.startsWith("!") -> exceptions.add(line.substring(1))
                else -> suffixes.add(line)
            }
        }
        if (suffixes.isNotEmpty()) {
            publicSuffixes = suffixes
            publicSuffixExceptions = exceptions
        }
    }

    /**
     * Normalise a host: lowercase, strip a trailing dot, and Punycode-encode any
     * Unicode (IDN) labels to ASCII. Returns the input lowercased on any IDN
     * failure rather than throwing.
     */
    fun normalize(host: String): String {
        var h = host.trim().lowercase(Locale.ROOT)
        if (h.endsWith(".")) h = h.dropLast(1)
        if (h.isEmpty()) return h
        // Only run IDN conversion if there are non-ASCII chars (cheap guard).
        if (h.any { it.code > 0x7F }) {
            h = try {
                IDN.toASCII(h, IDN.ALLOW_UNASSIGNED).lowercase(Locale.ROOT)
            } catch (_: Exception) {
                h
            }
        }
        return h
    }

    /** True if [host] is a literal IPv4/IPv6 address rather than a domain name. */
    fun isIpLiteral(host: String): Boolean {
        if (host.isEmpty()) return false
        if (host.contains(':')) return true // IPv6
        // IPv4: four dotted decimal octets.
        val parts = host.split('.')
        if (parts.size != 4) return false
        return parts.all { p -> p.isNotEmpty() && p.length <= 3 && p.all { it.isDigit() } &&
            p.toInt() in 0..255 }
    }

    /**
     * Split a domain into its reversed label sequence for Trie insertion.
     * "ads.example.com" -> ["com", "example", "ads"]. Empty labels are dropped.
     */
    fun reversedLabels(domain: String): List<String> {
        val labels = domain.split('.').filter { it.isNotEmpty() }
        return labels.asReversed()
    }

    /**
     * Compute the registrable domain (eTLD+1). Implements the Mozilla PSL
     * algorithm: find the longest matching public suffix (honouring `*` and `!`),
     * then take one additional label below it.
     *
     * Examples:
     *   www.bbc.co.uk      -> bbc.co.uk
     *   a.b.example.com    -> example.com
     *   example.com        -> example.com
     *   co.uk              -> co.uk        (the suffix itself; no registrable part)
     *   1.2.3.4            -> 1.2.3.4      (IP literal returned as-is)
     */
    fun registrableDomain(host: String): String {
        val domain = normalize(host)
        if (domain.isEmpty() || isIpLiteral(domain)) return domain

        val labels = domain.split('.').filter { it.isNotEmpty() }
        if (labels.size <= 1) return domain

        // Exception rule: if the full domain matches an exception suffix, the
        // registrable domain is the exception minus its first label.
        for (i in labels.indices) {
            val candidate = labels.subList(i, labels.size).joinToString(".")
            if (publicSuffixExceptions.contains(candidate)) {
                // Registrable = this candidate (exception turns it registrable).
                return candidate
            }
        }

        // Find the longest matching public suffix. Walk from the most-specific
        // (largest) candidate to the least, checking exact and wildcard matches.
        var matchedSuffixLabels = 1 // last label is always at least a suffix
        for (i in labels.indices) {
            val candidate = labels.subList(i, labels.size).joinToString(".")
            val suffixLabelCount = labels.size - i
            if (publicSuffixes.contains(candidate)) {
                matchedSuffixLabels = maxOf(matchedSuffixLabels, suffixLabelCount)
            } else {
                // Wildcard: "*.foo" matches "anything.foo".
                if (suffixLabelCount >= 2) {
                    val parentLabels = labels.subList(i + 1, labels.size).joinToString(".")
                    if (publicSuffixes.contains("*.$parentLabels")) {
                        matchedSuffixLabels = maxOf(matchedSuffixLabels, suffixLabelCount)
                    }
                }
            }
        }

        // Registrable domain = suffix + one label. If there is no extra label,
        // the domain *is* the public suffix; return it unchanged.
        val take = min(matchedSuffixLabels + 1, labels.size)
        return labels.subList(labels.size - take, labels.size).joinToString(".")
    }

    /**
     * The subdomain portion (everything left of the registrable domain). For
     * "analytics.ads.example.com" with registrable "example.com" this returns
     * "analytics.ads". Empty when the host has no subdomain.
     */
    fun subdomainPart(host: String): String {
        val domain = normalize(host)
        val registrable = registrableDomain(domain)
        if (domain == registrable) return ""
        if (!domain.endsWith(".$registrable")) return ""
        return domain.substring(0, domain.length - registrable.length - 1)
    }

    /**
     * Shannon entropy (bits per character) of a string. High entropy on the
     * subdomain part is a signal of algorithmically-generated/DGA domains.
     */
    fun shannonEntropy(s: String): Double {
        if (s.isEmpty()) return 0.0
        val counts = IntArray(256)
        var total = 0
        for (c in s) {
            counts[c.code and 0xFF]++
            total++
        }
        var entropy = 0.0
        val totalD = total.toDouble()
        for (count in counts) {
            if (count == 0) continue
            val p = count / totalD
            entropy -= p * (ln(p) / LN2)
        }
        return entropy
    }

    private val LN2 = ln(2.0)

    /**
     * Levenshtein edit distance with an early-exit [max] cap. Returns [max]+1 if
     * the true distance exceeds the cap (so callers can cheaply test `<= max`).
     */
    fun levenshtein(a: String, b: String, max: Int = Int.MAX_VALUE): Int {
        if (a == b) return 0
        if (a.isEmpty()) return if (b.length <= max) b.length else max + 1
        if (b.isEmpty()) return if (a.length <= max) a.length else max + 1
        if (kotlin.math.abs(a.length - b.length) > max) return max + 1

        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            var rowMin = curr[0]
            val ca = a[i - 1]
            for (j in 1..b.length) {
                val cost = if (ca == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost
                )
                if (curr[j] < rowMin) rowMin = curr[j]
            }
            if (rowMin > max) return max + 1
            System.arraycopy(curr, 0, prev, 0, curr.size)
        }
        return if (prev[b.length] <= max) prev[b.length] else max + 1
    }

    /** Risky TLDs frequently used by throwaway ad/malware infrastructure. */
    val RISKY_TLDS: Set<String> = hashSetOf(
        "xyz", "top", "click", "cfd", "sbs", "gdn", "cyou", "lol",
        "tk", "ml", "ga", "cf", "pw", "cc", "su"
    )

    /** Return the final TLD label, or "" for IP literals / malformed input. */
    fun tld(host: String): String {
        val domain = normalize(host)
        if (domain.isEmpty() || isIpLiteral(domain)) return ""
        val idx = domain.lastIndexOf('.')
        return if (idx in 0 until domain.length - 1) domain.substring(idx + 1) else ""
    }

    fun hasRiskyTld(host: String): Boolean = RISKY_TLDS.contains(tld(host))

    /** Stable 64-bit FNV-1a hash, used as a compact Room primary key for domains. */
    fun stableHash64(s: String): Long {
        var h = -0x340d631b7bdddcdbL // FNV offset basis
        for (c in s) {
            h = h xor (c.code.toLong() and 0xFF)
            h *= 0x100000001b3L
        }
        return h
    }
}
