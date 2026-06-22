package com.holoraperformance.shielddns.core.dns

import com.holoraperformance.shielddns.util.DomainUtils

/**
 * CNAME uncloaking.
 *
 * Modern trackers hide behind CNAME cloaking: `analytics.site.com` is a CNAME to
 * `tracker.evil.com`, which finally resolves to an A record. A naive blocker only
 * checks the queried name and misses it. This checks **every hop** of the CNAME
 * chain (and the final target name) against the blocklist, catching ~30% of
 * trackers that domain-only blockers let through.
 *
 * The blocklist test is injected as [isBlocked] so this class is pure and unit-
 * testable. A circular-reference guard prevents infinite loops on malicious
 * self-referential chains.
 */
class CnameUncloaker(
    private val isBlocked: (String) -> Boolean,
) {

    data class Result(
        val blocked: Boolean,
        /** The specific hop that triggered the block (null when not blocked). */
        val blockedHop: String?,
        /** Every distinct name examined, in order (query name first). */
        val inspectedChain: List<String>,
    )

    /**
     * Inspect a resolved [response]. Checks the original question name plus each
     * CNAME target. Returns as soon as any hop is blocked.
     */
    fun inspect(response: DnsMessage): Result {
        val chain = ArrayList<String>(response.answers.size + 1)
        val seen = HashSet<String>()

        val queryName = DomainUtils.normalize(response.primaryName())
        if (queryName.isNotEmpty()) {
            chain.add(queryName)
            seen.add(queryName)
            if (isBlocked(queryName)) return Result(true, queryName, chain)
        }

        // Walk CNAME targets in answer order, guarding against cycles.
        for (target in response.cnameChain()) {
            val name = DomainUtils.normalize(target)
            if (name.isEmpty()) continue
            if (!seen.add(name)) continue // circular reference: skip, don't loop
            chain.add(name)
            if (isBlocked(name)) return Result(true, name, chain)
        }
        return Result(false, null, chain)
    }

    /**
     * Convenience for callers that only have a list of names (e.g. when the chain
     * was pre-extracted). Same circular-reference protection.
     */
    fun inspectNames(names: List<String>): Result {
        val chain = ArrayList<String>(names.size)
        val seen = HashSet<String>()
        for (raw in names) {
            val name = DomainUtils.normalize(raw)
            if (name.isEmpty()) continue
            if (!seen.add(name)) continue
            chain.add(name)
            if (isBlocked(name)) return Result(true, name, chain)
        }
        return Result(false, null, chain)
    }
}
