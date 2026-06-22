package com.holoraperformance.shielddns.core

import com.holoraperformance.shielddns.util.DomainUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainUtilsTest {

    @Test
    fun normalize_lowercases_and_strips_trailing_dot() {
        assertEquals("ads.example.com", DomainUtils.normalize("Ads.Example.COM."))
    }

    @Test
    fun normalize_idn_to_ascii() {
        // bücher.example -> xn--bcher-kva.example
        val n = DomainUtils.normalize("bücher.example")
        assertTrue(n.startsWith("xn--"))
        assertTrue(n.endsWith(".example"))
    }

    @Test
    fun registrableDomain_two_level_tld() {
        assertEquals("bbc.co.uk", DomainUtils.registrableDomain("www.bbc.co.uk"))
        assertEquals("bbc.co.uk", DomainUtils.registrableDomain("bbc.co.uk"))
    }

    @Test
    fun registrableDomain_generic() {
        assertEquals("example.com", DomainUtils.registrableDomain("a.b.example.com"))
        assertEquals("example.com", DomainUtils.registrableDomain("example.com"))
    }

    @Test
    fun registrableDomain_ip_literal_returned_as_is() {
        assertEquals("1.2.3.4", DomainUtils.registrableDomain("1.2.3.4"))
    }

    @Test
    fun subdomainPart_extracts_left_of_registrable() {
        assertEquals("analytics.ads", DomainUtils.subdomainPart("analytics.ads.example.com"))
        assertEquals("", DomainUtils.subdomainPart("example.com"))
    }

    @Test
    fun shannonEntropy_higher_for_random_strings() {
        val low = DomainUtils.shannonEntropy("aaaaaa")
        val high = DomainUtils.shannonEntropy("x7q9z2k4m1")
        assertTrue(high > low)
        assertEquals(0.0, DomainUtils.shannonEntropy(""), 0.0001)
    }

    @Test
    fun levenshtein_with_cap() {
        assertEquals(0, DomainUtils.levenshtein("google.com", "google.com"))
        assertEquals(1, DomainUtils.levenshtein("google.com", "googl3.com", 2))
        assertEquals(3, DomainUtils.levenshtein("abc", "xyz", 5))
        // Capped: true distance 3 but cap 2 -> returns cap+1.
        assertEquals(3, DomainUtils.levenshtein("abc", "xyz", 2))
    }

    @Test
    fun riskyTld_detection() {
        assertTrue(DomainUtils.hasRiskyTld("foo.xyz"))
        assertTrue(DomainUtils.hasRiskyTld("bar.tk"))
        assertFalse(DomainUtils.hasRiskyTld("example.com"))
    }

    @Test
    fun isIpLiteral() {
        assertTrue(DomainUtils.isIpLiteral("192.168.0.1"))
        assertTrue(DomainUtils.isIpLiteral("2606:4700:4700::1111"))
        assertFalse(DomainUtils.isIpLiteral("example.com"))
        assertFalse(DomainUtils.isIpLiteral("999.1.1.1"))
    }

    @Test
    fun reversedLabels() {
        assertEquals(listOf("com", "example", "ads"), DomainUtils.reversedLabels("ads.example.com"))
    }
}
