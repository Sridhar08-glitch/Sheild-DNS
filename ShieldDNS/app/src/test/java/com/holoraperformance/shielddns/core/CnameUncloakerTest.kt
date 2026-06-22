package com.holoraperformance.shielddns.core

import com.holoraperformance.shielddns.core.dns.CnameUncloaker
import com.holoraperformance.shielddns.core.dns.DnsMessage
import com.holoraperformance.shielddns.core.dns.DnsQuestion
import com.holoraperformance.shielddns.core.dns.DnsRecord
import com.holoraperformance.shielddns.util.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CnameUncloakerTest {

    private fun message(question: String, vararg cnames: String): DnsMessage {
        val answers = ArrayList<DnsRecord>()
        var prev = question
        for (target in cnames) {
            answers.add(DnsRecord(prev, Constants.QTYPE_CNAME, 1, 300, target))
            prev = target
        }
        answers.add(DnsRecord(prev, Constants.QTYPE_A, 1, 300, "1.2.3.4"))
        return DnsMessage(
            id = 1, flags = 0x8180,
            questions = listOf(DnsQuestion(question, Constants.QTYPE_A, 1)),
            answers = answers, authority = emptyList(), additional = emptyList()
        )
    }

    @Test
    fun single_cname_target_blocked() {
        val uncloaker = CnameUncloaker { it == "tracker.evil.com" }
        val result = uncloaker.inspect(message("analytics.site.com", "tracker.evil.com"))
        assertTrue(result.blocked)
        assertEquals("tracker.evil.com", result.blockedHop)
    }

    @Test
    fun chain_of_three_checks_every_hop() {
        val uncloaker = CnameUncloaker { it == "c.evil.com" }
        val result = uncloaker.inspect(message("a.site.com", "b.cdn.com", "c.evil.com"))
        assertTrue(result.blocked)
        assertEquals("c.evil.com", result.blockedHop)
        assertEquals(listOf("a.site.com", "b.cdn.com", "c.evil.com"), result.inspectedChain)
    }

    @Test
    fun nothing_blocked_when_clean() {
        val uncloaker = CnameUncloaker { false }
        val result = uncloaker.inspect(message("a.site.com", "b.cdn.com"))
        assertFalse(result.blocked)
        assertNull(result.blockedHop)
    }

    @Test
    fun circular_reference_guard() {
        val uncloaker = CnameUncloaker { false }
        // a -> b -> a -> b ... must terminate.
        val result = uncloaker.inspectNames(listOf("a.com", "b.com", "a.com", "b.com", "a.com"))
        assertFalse(result.blocked)
        assertEquals(listOf("a.com", "b.com"), result.inspectedChain)
    }

    @Test
    fun query_name_itself_blocked() {
        val uncloaker = CnameUncloaker { it == "a.site.com" }
        val result = uncloaker.inspect(message("a.site.com", "b.cdn.com"))
        assertTrue(result.blocked)
        assertEquals("a.site.com", result.blockedHop)
    }
}
