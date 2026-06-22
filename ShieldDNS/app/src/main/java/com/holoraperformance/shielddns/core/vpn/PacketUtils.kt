package com.holoraperformance.shielddns.core.vpn

/**
 * Minimal IPv4/IPv6 + UDP parsing and response building for the DNS packet loop.
 * Only UDP is handled (DNS over the tunnel is UDP/53); TCP DNS is uncommon and,
 * when present, is left to fall through (the system retries over UDP).
 *
 * Checksums are computed correctly for both IPv4 (header + UDP pseudo-header) and
 * IPv6 (mandatory UDP checksum).
 */
object PacketUtils {

    const val PROTO_UDP = 17
    const val PROTO_TCP = 6

    data class UdpDatagram(
        val ipVersion: Int,
        val srcIp: ByteArray,
        val dstIp: ByteArray,
        val srcPort: Int,
        val dstPort: Int,
        val payload: ByteArray,
    )

    /** Parse an IP packet; returns the UDP datagram or null if not IPv4/IPv6 UDP. */
    fun parseUdp(packet: ByteArray, length: Int): UdpDatagram? {
        if (length < 1) return null
        return when ((packet[0].toInt() ushr 4) and 0xF) {
            4 -> parseUdpV4(packet, length)
            6 -> parseUdpV6(packet, length)
            else -> null
        }
    }

    private fun parseUdpV4(p: ByteArray, len: Int): UdpDatagram? {
        if (len < 20) return null
        val ihl = (p[0].toInt() and 0x0F) * 4
        if (ihl < 20 || len < ihl + 8) return null
        if ((p[9].toInt() and 0xFF) != PROTO_UDP) return null
        val srcIp = p.copyOfRange(12, 16)
        val dstIp = p.copyOfRange(16, 20)
        val udp = ihl
        val srcPort = u16(p, udp)
        val dstPort = u16(p, udp + 2)
        val udpLen = u16(p, udp + 4)
        val payloadStart = udp + 8
        val payloadLen = (udpLen - 8).coerceAtLeast(0).coerceAtMost(len - payloadStart)
        if (payloadLen < 0 || payloadStart + payloadLen > len) return null
        val payload = p.copyOfRange(payloadStart, payloadStart + payloadLen)
        return UdpDatagram(4, srcIp, dstIp, srcPort, dstPort, payload)
    }

    private fun parseUdpV6(p: ByteArray, len: Int): UdpDatagram? {
        if (len < 40) return null
        if ((p[6].toInt() and 0xFF) != PROTO_UDP) return null // no extension-header walk
        val srcIp = p.copyOfRange(8, 24)
        val dstIp = p.copyOfRange(24, 40)
        val udp = 40
        if (len < udp + 8) return null
        val srcPort = u16(p, udp)
        val dstPort = u16(p, udp + 2)
        val udpLen = u16(p, udp + 4)
        val payloadStart = udp + 8
        val payloadLen = (udpLen - 8).coerceAtLeast(0).coerceAtMost(len - payloadStart)
        if (payloadStart + payloadLen > len) return null
        val payload = p.copyOfRange(payloadStart, payloadStart + payloadLen)
        return UdpDatagram(6, srcIp, dstIp, srcPort, dstPort, payload)
    }

    /**
     * Build a response IP packet for [request] carrying [dnsPayload], swapping
     * source/destination so it returns to the querying app.
     */
    fun buildUdpResponse(request: UdpDatagram, dnsPayload: ByteArray): ByteArray {
        return if (request.ipVersion == 4) buildV4(request, dnsPayload) else buildV6(request, dnsPayload)
    }

    private fun buildV4(req: UdpDatagram, payload: ByteArray): ByteArray {
        val udpLen = 8 + payload.size
        val totalLen = 20 + udpLen
        val pkt = ByteArray(totalLen)
        // IPv4 header.
        pkt[0] = 0x45.toByte()           // version 4, IHL 5
        pkt[1] = 0x00                    // DSCP/ECN
        put16(pkt, 2, totalLen)
        put16(pkt, 4, 0)                 // identification
        put16(pkt, 6, 0x4000)            // flags: don't fragment
        pkt[8] = 64                      // TTL
        pkt[9] = PROTO_UDP.toByte()
        // src = original dst (the DNS server), dst = original src (the app)
        System.arraycopy(req.dstIp, 0, pkt, 12, 4)
        System.arraycopy(req.srcIp, 0, pkt, 16, 4)
        put16(pkt, 10, 0)                // checksum placeholder
        put16(pkt, 10, ipChecksum(pkt, 0, 20))
        // UDP header.
        val udp = 20
        put16(pkt, udp, req.dstPort)     // src port = original dst port (53)
        put16(pkt, udp + 2, req.srcPort) // dst port = original src port
        put16(pkt, udp + 4, udpLen)
        put16(pkt, udp + 6, 0)           // checksum placeholder
        System.arraycopy(payload, 0, pkt, udp + 8, payload.size)
        val csum = udpChecksumV4(pkt, req.dstIp, req.srcIp, udp, udpLen)
        put16(pkt, udp + 6, if (csum == 0) 0xFFFF else csum)
        return pkt
    }

    private fun buildV6(req: UdpDatagram, payload: ByteArray): ByteArray {
        val udpLen = 8 + payload.size
        val totalLen = 40 + udpLen
        val pkt = ByteArray(totalLen)
        pkt[0] = 0x60.toByte()           // version 6
        put16(pkt, 4, udpLen)            // payload length
        pkt[6] = PROTO_UDP.toByte()      // next header
        pkt[7] = 64                      // hop limit
        System.arraycopy(req.dstIp, 0, pkt, 8, 16)   // src = original dst
        System.arraycopy(req.srcIp, 0, pkt, 24, 16)  // dst = original src
        val udp = 40
        put16(pkt, udp, req.dstPort)
        put16(pkt, udp + 2, req.srcPort)
        put16(pkt, udp + 4, udpLen)
        put16(pkt, udp + 6, 0)
        System.arraycopy(payload, 0, pkt, udp + 8, payload.size)
        val csum = udpChecksumV6(pkt, req.dstIp, req.srcIp, udp, udpLen)
        put16(pkt, udp + 6, if (csum == 0) 0xFFFF else csum)
        return pkt
    }

    // --- Checksums ------------------------------------------------------------

    private fun ipChecksum(data: ByteArray, off: Int, len: Int): Int {
        var sum = 0L
        var i = off
        val end = off + len
        while (i + 1 < end) {
            sum += ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)
            i += 2
        }
        if (i < end) sum += (data[i].toInt() and 0xFF) shl 8
        while (sum shr 16 != 0L) sum = (sum and 0xFFFF) + (sum shr 16)
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun udpChecksumV4(pkt: ByteArray, srcIp: ByteArray, dstIp: ByteArray, udpOff: Int, udpLen: Int): Int {
        var sum = 0L
        // Pseudo-header: src(4) + dst(4) + zero + proto + udpLen.
        sum += word(srcIp, 0); sum += word(srcIp, 2)
        sum += word(dstIp, 0); sum += word(dstIp, 2)
        sum += PROTO_UDP.toLong()
        sum += udpLen.toLong()
        var i = udpOff
        val end = udpOff + udpLen
        while (i + 1 < end) {
            sum += ((pkt[i].toInt() and 0xFF) shl 8) or (pkt[i + 1].toInt() and 0xFF)
            i += 2
        }
        if (i < end) sum += (pkt[i].toInt() and 0xFF) shl 8
        while (sum shr 16 != 0L) sum = (sum and 0xFFFF) + (sum shr 16)
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun udpChecksumV6(pkt: ByteArray, srcIp: ByteArray, dstIp: ByteArray, udpOff: Int, udpLen: Int): Int {
        var sum = 0L
        for (k in 0 until 16 step 2) sum += word(srcIp, k)
        for (k in 0 until 16 step 2) sum += word(dstIp, k)
        sum += udpLen.toLong()
        sum += PROTO_UDP.toLong()
        var i = udpOff
        val end = udpOff + udpLen
        while (i + 1 < end) {
            sum += ((pkt[i].toInt() and 0xFF) shl 8) or (pkt[i + 1].toInt() and 0xFF)
            i += 2
        }
        if (i < end) sum += (pkt[i].toInt() and 0xFF) shl 8
        while (sum shr 16 != 0L) sum = (sum and 0xFFFF) + (sum shr 16)
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun word(b: ByteArray, off: Int): Long =
        (((b[off].toInt() and 0xFF) shl 8) or (b[off + 1].toInt() and 0xFF)).toLong()

    private fun u16(b: ByteArray, off: Int): Int =
        ((b[off].toInt() and 0xFF) shl 8) or (b[off + 1].toInt() and 0xFF)

    private fun put16(b: ByteArray, off: Int, v: Int) {
        b[off] = ((v ushr 8) and 0xFF).toByte()
        b[off + 1] = (v and 0xFF).toByte()
    }
}
