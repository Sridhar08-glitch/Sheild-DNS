package com.holoraperformance.shielddns.core

import com.holoraperformance.shielddns.core.dns.DnsMessage
import com.holoraperformance.shielddns.core.dns.DnsParseException
import com.holoraperformance.shielddns.util.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import java.io.ByteArrayOutputStream
import org.junit.Test

class DnsMessageTest {

    @Test
    fun build_and_parse_query_roundtrip() {
        val q = DnsMessage.buildQuery("example.com", Constants.QTYPE_A, 0x1234)
        val parsed = DnsMessage.parse(q)
        assertEquals(0x1234, parsed.id)
        assertEquals("example.com", parsed.primaryName())
        assertEquals(Constants.QTYPE_A, parsed.primaryType())
        assertTrue(!parsed.isResponse)
    }

    @Test
    fun synthetic_nxdomain_response() {
        val q = DnsMessage.buildQuery("blocked.example.com", Constants.QTYPE_A, 0x4242)
        val resp = DnsMessage.buildSyntheticResponse(q, Constants.RCODE_NXDOMAIN)
        val parsed = DnsMessage.parse(resp)
        assertEquals(0x4242, parsed.id)
        assertTrue(parsed.isResponse)
        assertEquals(Constants.RCODE_NXDOMAIN, parsed.rcode)
        assertEquals("blocked.example.com", parsed.primaryName())
        assertEquals(0, parsed.answers.size)
    }

    @Test
    fun synthetic_servfail_response() {
        val q = DnsMessage.buildQuery("quarantined.test", Constants.QTYPE_AAAA, 0x0001)
        val resp = DnsMessage.buildSyntheticResponse(q, Constants.RCODE_SERVFAIL)
        val parsed = DnsMessage.parse(resp)
        assertEquals(Constants.RCODE_SERVFAIL, parsed.rcode)
    }

    @Test
    fun parse_a_record_response() {
        val response = buildAResponse("example.com", "93.184.216.34")
        val parsed = DnsMessage.parse(response)
        assertTrue(parsed.isResponse)
        assertEquals("example.com", parsed.primaryName())
        assertEquals(listOf("93.184.216.34"), parsed.resolvedIps())
        assertEquals("93.184.216.34", parsed.firstResolvedIp())
    }

    @Test
    fun parse_cname_then_a() {
        val response = buildCnameAResponse("www.example.com", "example.com", "1.1.1.1")
        val parsed = DnsMessage.parse(response)
        assertEquals(listOf("example.com"), parsed.cnameChain())
        assertEquals(listOf("1.1.1.1"), parsed.resolvedIps())
    }

    @Test(expected = DnsParseException::class)
    fun truncated_packet_throws() {
        DnsMessage.parse(byteArrayOf(0x12, 0x34))
    }

    @Test
    fun rewrite_and_read_id() {
        val q = DnsMessage.buildQuery("a.com", Constants.QTYPE_A, 0x1111)
        DnsMessage.rewriteId(q, 0xABCD)
        assertEquals(0xABCD, DnsMessage.readId(q))
    }

    // --- Helpers: assemble raw response packets --------------------------------

    private fun buildAResponse(name: String, ip: String): ByteArray {
        val q = DnsMessage.buildQuery(name, Constants.QTYPE_A, 0x1234)
        q[2] = 0x81.toByte(); q[3] = 0x80.toByte() // QR + RA
        q[6] = 0x00; q[7] = 0x01                    // ANCOUNT = 1
        val out = ByteArrayOutputStream()
        out.write(q)
        // Answer: name pointer to offset 12.
        out.write(0xC0); out.write(0x0C)
        out.write(0x00); out.write(Constants.QTYPE_A) // type A
        out.write(0x00); out.write(0x01)              // class IN
        out.write(byteArrayOf(0, 0, 0, 60))           // TTL
        out.write(0x00); out.write(0x04)              // RDLENGTH
        for (part in ip.split('.')) out.write(part.toInt())
        return out.toByteArray()
    }

    private fun buildCnameAResponse(name: String, cnameTarget: String, ip: String): ByteArray {
        val q = DnsMessage.buildQuery(name, Constants.QTYPE_A, 0x1234)
        q[2] = 0x81.toByte(); q[3] = 0x80.toByte()
        q[6] = 0x00; q[7] = 0x02 // ANCOUNT = 2
        val out = ByteArrayOutputStream()
        out.write(q)
        // CNAME answer (name = pointer to qname).
        out.write(0xC0); out.write(0x0C)
        out.write(0x00); out.write(Constants.QTYPE_CNAME)
        out.write(0x00); out.write(0x01)
        out.write(byteArrayOf(0, 0, 0, 60))
        val cnameBytes = encodeName(cnameTarget)
        out.write((cnameBytes.size ushr 8) and 0xFF); out.write(cnameBytes.size and 0xFF)
        out.write(cnameBytes)
        // A answer for the CNAME target (name encoded inline for simplicity).
        out.write(cnameBytes) // reuse target name (no compression)
        out.write(0x00); out.write(Constants.QTYPE_A)
        out.write(0x00); out.write(0x01)
        out.write(byteArrayOf(0, 0, 0, 60))
        out.write(0x00); out.write(0x04)
        for (part in ip.split('.')) out.write(part.toInt())
        return out.toByteArray()
    }

    private fun encodeName(name: String): ByteArray {
        val out = ByteArrayOutputStream()
        for (label in name.split('.')) {
            val b = label.toByteArray(Charsets.US_ASCII)
            out.write(b.size); out.write(b)
        }
        out.write(0)
        return out.toByteArray()
    }
}
