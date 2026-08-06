package com.sridhar.shielddns.core.matcher

import com.sridhar.shielddns.util.DomainUtils

/**
 * Parses the three blocklist formats ShieldDNS ingests into a normalised stream
 * of blockable domain rules:
 *   * hosts file:   `0.0.0.0 ads.example.com`  /  `127.0.0.1 tracker.com`
 *   * plain list:   `ads.example.com`
 *   * AdBlock Plus: `||ads.example.com^`  (subdomain rules → block the domain)
 *
 * Output rules are normalised (lowercase, IDN→ASCII) and may be wildcard rules
 * prefixed with `*.` (consumed by [DomainTrie.build]). Comments, element-hiding
 * rules, exceptions (`@@`), and non-domain cosmetic rules are skipped.
 */
object BlocklistParser {

    private val HOSTS_IPS = hashSetOf("0.0.0.0", "127.0.0.1", "::", "::1", "::0")
    private val SKIP_HOSTNAMES = hashSetOf(
        "localhost", "localhost.localdomain", "local", "broadcasthost",
        "ip6-localhost", "ip6-loopback", "ip6-localnet", "ip6-mcastprefix",
        "ip6-allnodes", "ip6-allrouters", "0.0.0.0"
    )

    /**
     * Parse a full file body, returning the de-duplicated rule list.
     *
     * Hosts-format lines (`0.0.0.0 foo.com bar.com`) may list multiple hostnames;
     * all of them are extracted (not just the first) so hosts files with multi-
     * column entries (e.g. some ad-hoc blocks) are fully imported.
     */
    fun parse(lines: Sequence<String>): List<String> {
        val out = LinkedHashSet<String>()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith('#') || trimmed.startsWith('!')) continue
            // Hosts format: extract ALL hostnames on the line, not just the first.
            val firstToken = trimmed.split(Regex("\\s+"), limit = 2).firstOrNull() ?: continue
            if (HOSTS_IPS.contains(firstToken)) {
                parseHostsLineAll(trimmed).forEach { out.add(it) }
                continue
            }
            // All other formats: single rule per line.
            parseLine(trimmed)?.let { out.add(it) }
        }
        return out.toList()
    }

    /**
     * Parse a single line. Returns a normalised domain rule (optionally `*.`-
     * prefixed for subdomain-only rules), or null to skip.
     */
    fun parseLine(raw: String): String? {
        var line = raw.trim()
        if (line.isEmpty()) return null

        // Comments.
        if (line.startsWith("#") || line.startsWith("!") || line.startsWith("//")) return null

        // AdBlock element hiding / cosmetic rules: domain##selector, domain#@#...
        if (line.contains("##") || line.contains("#@#") || line.contains("#?#")) return null

        // AdBlock exception rules (@@) — these *allow*, not block. Skip for the
        // blocklist (whitelist handling lives elsewhere).
        if (line.startsWith("@@")) return null

        // AdBlock network rule: ||domain^ (optionally with $options).
        if (line.startsWith("||")) {
            var body = line.substring(2)
            // Strip filter options after '$'.
            val dollar = body.indexOf('$')
            if (dollar >= 0) body = body.substring(0, dollar)
            // Strip the separator anchor '^' and trailing slash/path.
            body = body.trimEnd('^', '/', '|')
            val slash = body.indexOf('/')
            if (slash >= 0) body = body.substring(0, slash)
            // Must look like a bare domain (no wildcards in the middle, no scheme).
            if (body.isEmpty() || body.contains('*') || body.contains(' ')) return null
            return normalizeRule(body)
        }

        // Strip an inline comment.
        val hash = line.indexOf('#')
        if (hash >= 0) line = line.substring(0, hash).trim()
        if (line.isEmpty()) return null

        // Hosts format: "<ip> <hostname> [more]".
        val tokens = line.split(Regex("\\s+"))
        if (tokens.size >= 2 && HOSTS_IPS.contains(tokens[0])) {
            // There may be multiple hostnames on one line; return the first
            // blockable one. (Callers iterate lines, so emit one per line; extra
            // hostnames on the same line are rare and handled by parseHostsLine.)
            for (i in 1 until tokens.size) {
                val host = tokens[i]
                if (host.startsWith("#")) break
                val rule = normalizeRule(host) ?: continue
                return rule
            }
            return null
        }

        // Plain domain list (single token).
        if (tokens.size == 1) {
            return normalizeRule(tokens[0])
        }
        return null
    }

    /**
     * Hosts lines can list several hostnames after the IP. This returns ALL of
     * them (the single-result [parseLine] is enough for the common one-host case,
     * but the Trie builder uses this to avoid dropping extras).
     */
    fun parseHostsLineAll(raw: String): List<String> {
        var line = raw.trim()
        if (line.isEmpty() || line.startsWith("#") || line.startsWith("!")) return emptyList()
        val hash = line.indexOf('#')
        if (hash >= 0) line = line.substring(0, hash).trim()
        val tokens = line.split(Regex("\\s+"))
        if (tokens.size < 2 || !HOSTS_IPS.contains(tokens[0])) return emptyList()
        val result = ArrayList<String>(tokens.size - 1)
        for (i in 1 until tokens.size) {
            normalizeRule(tokens[i])?.let { result.add(it) }
        }
        return result
    }

    private fun normalizeRule(token: String): String? {
        var t = token.trim().trimEnd('.', '^', '/')
        if (t.isEmpty()) return null
        // Leading wildcard → subdomain rule.
        val wildcard = t.startsWith("*.")
        if (wildcard) t = t.substring(2)
        // Reject obvious non-domains.
        if (t.contains('/') || t.contains(' ') || t.contains(':')) return null
        if (SKIP_HOSTNAMES.contains(t.lowercase())) return null
        if (!t.contains('.')) return null
        val normalized = DomainUtils.normalize(t)
        if (normalized.isEmpty()) return null
        // Must contain at least one dot and valid label chars.
        if (!normalized.contains('.')) return null
        for (c in normalized) {
            if (!(c.isLetterOrDigit() || c == '.' || c == '-' || c == '_')) return null
        }
        return if (wildcard) "*.$normalized" else normalized
    }
}
