package com.holoraperformance.shielddns.core

import com.holoraperformance.shielddns.core.matcher.BlocklistParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BlocklistParserTest {

    @Test
    fun hosts_format() {
        assertEquals("ads.example.com", BlocklistParser.parseLine("0.0.0.0 ads.example.com"))
        assertEquals("tracker.com", BlocklistParser.parseLine("127.0.0.1 tracker.com # inline comment"))
        assertNull(BlocklistParser.parseLine("127.0.0.1 localhost"))
    }

    @Test
    fun plain_list() {
        assertEquals("ads.example.com", BlocklistParser.parseLine("ads.example.com"))
        assertNull(BlocklistParser.parseLine("notadomain"))
    }

    @Test
    fun adblock_format() {
        assertEquals("ads.example.com", BlocklistParser.parseLine("||ads.example.com^"))
        assertEquals("track.io", BlocklistParser.parseLine("||track.io^\$third-party"))
        assertNull(BlocklistParser.parseLine("@@||allowed.com^"))
        assertNull(BlocklistParser.parseLine("example.com##.ad-banner"))
    }

    @Test
    fun comments_and_blanks_skipped() {
        assertNull(BlocklistParser.parseLine("# comment"))
        assertNull(BlocklistParser.parseLine("! adblock comment"))
        assertNull(BlocklistParser.parseLine("// comment"))
        assertNull(BlocklistParser.parseLine("   "))
    }

    @Test
    fun wildcard_rule_preserved() {
        assertEquals("*.tracking.com", BlocklistParser.parseLine("*.tracking.com"))
    }

    @Test
    fun parse_dedups() {
        val rules = BlocklistParser.parse(
            sequenceOf(
                "0.0.0.0 a.com",
                "a.com",
                "||a.com^",
                "# comment",
                "b.com"
            )
        )
        assertEquals(2, rules.size)
        assertTrue(rules.contains("a.com"))
        assertTrue(rules.contains("b.com"))
    }

    @Test
    fun hosts_multiple_hostnames() {
        val all = BlocklistParser.parseHostsLineAll("0.0.0.0 a.com b.com c.com")
        assertEquals(listOf("a.com", "b.com", "c.com"), all)
    }
}
