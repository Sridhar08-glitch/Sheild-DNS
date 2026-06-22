package com.holoraperformance.shielddns.core.dns

import com.holoraperformance.shielddns.util.Constants
import java.io.ByteArrayOutputStream

/**
 * A minimal, allocation-conscious DNS wire-format parser and builder covering
 * exactly what the engine needs: question parsing, A / AAAA / CNAME answer
 * extraction (with compression-pointer handling and loop guards), and synthetic
 * response generation (NXDOMAIN / SERVFAIL) without touching upstream.
 *
 * It deliberately does not implement every RR type — unknown RDATA is skipped by
 * length, which is all that's required to walk the answer section safely.
 */
data class DnsQuestion(val name: String, val type: Int, val qclass: Int)

data class DnsRecord(
    val name: String,
    val type: Int,
    val rclass: Int,
    val ttl: Long,
    /** For CNAME: the target name. For A/AAAA: the textual IP. Else null. */
    val data: String?,
)

class DnsParseException(message: String) : Exception(message)

class DnsMessage(
    val id: Int,
    val flags: Int,
    val questions: List<DnsQuestion>,
    val answers: List<DnsRecord>,
    val authority: List<DnsRecord>,
    val additional: List<DnsRecord>,
) {
    val isResponse: Boolean get() = (flags and 0x8000) != 0
    val opcode: Int get() = (flags ushr 11) and 0xF
    val rcode: Int get() = flags and 0xF

    /** Primary question name, or empty if none. */
    fun primaryName(): String = questions.firstOrNull()?.name ?: ""
    fun primaryType(): Int = questions.firstOrNull()?.type ?: 0

    /**
     * The ordered CNAME chain target names in the answer section. For
     * `a -> CNAME b -> CNAME c -> A 1.2.3.4` this returns [b, c].
     */
    fun cnameChain(): List<String> =
        answers.filter { it.type == Constants.QTYPE_CNAME && it.data != null }.map { it.data!! }

    /** All resolved IPs (A + AAAA) in answer order. */
    fun resolvedIps(): List<String> =
        answers.filter { (it.type == Constants.QTYPE_A || it.type == Constants.QTYPE_AAAA) && it.data != null }
            .map { it.data!! }

    fun firstResolvedIp(): String? = resolvedIps().firstOrNull()

    companion object {
        private const val MAX_POINTER_JUMPS = 128

        fun parse(data: ByteArray): DnsMessage {
            if (data.size < 12) throw DnsParseException("Too short for DNS header")
            val id = readU16(data, 0)
            val flags = readU16(data, 2)
            val qd = readU16(data, 4)
            val an = readU16(data, 6)
            val ns = readU16(data, 8)
            val ar = readU16(data, 10)

            val cursor = IntArray(1)
            cursor[0] = 12

            val questions = ArrayList<DnsQuestion>(qd)
            repeat(qd) {
                val name = readName(data, cursor)
                val type = readU16(data, cursor[0]); cursor[0] += 2
                val qclass = readU16(data, cursor[0]); cursor[0] += 2
                questions.add(DnsQuestion(name, type, qclass))
            }

            val answers = readRecords(data, cursor, an)
            val authority = readRecords(data, cursor, ns)
            val additional = readRecords(data, cursor, ar)

            return DnsMessage(id, flags, questions, answers, authority, additional)
        }

        private fun readRecords(data: ByteArray, cursor: IntArray, count: Int): List<DnsRecord> {
            val list = ArrayList<DnsRecord>(count)
            repeat(count) {
                if (cursor[0] >= data.size) return@repeat
                val name = readName(data, cursor)
                if (cursor[0] + 10 > data.size) return list
                val type = readU16(data, cursor[0]); cursor[0] += 2
                val rclass = readU16(data, cursor[0]); cursor[0] += 2
                val ttl = readU32(data, cursor[0]); cursor[0] += 4
                val rdLength = readU16(data, cursor[0]); cursor[0] += 2
                val rdStart = cursor[0]
                if (rdStart + rdLength > data.size) return list
                val parsedData: String? = when (type) {
                    Constants.QTYPE_A -> if (rdLength == 4) {
                        "${data[rdStart].toInt() and 0xFF}." +
                            "${data[rdStart + 1].toInt() and 0xFF}." +
                            "${data[rdStart + 2].toInt() and 0xFF}." +
                            "${data[rdStart + 3].toInt() and 0xFF}"
                    } else null
                    Constants.QTYPE_AAAA -> if (rdLength == 16) formatIpv6(data, rdStart) else null
                    Constants.QTYPE_CNAME, Constants.QTYPE_NS, Constants.QTYPE_PTR -> {
                        val nameCursor = intArrayOf(rdStart)
                        readName(data, nameCursor)
                    }
                    else -> null
                }
                list.add(DnsRecord(name, type, rclass, ttl, parsedData))
                cursor[0] = rdStart + rdLength
            }
            return list
        }

        /** Read a (possibly compressed) DNS name, advancing cursor past it. */
        private fun readName(data: ByteArray, cursor: IntArray): String {
            val sb = StringBuilder()
            var pos = cursor[0]
            var jumped = false
            var jumps = 0
            var cursorAdvanceEnd = -1

            while (true) {
                if (pos >= data.size) throw DnsParseException("Name overruns packet")
                val len = data[pos].toInt() and 0xFF
                when {
                    len == 0 -> {
                        pos++
                        if (!jumped) cursorAdvanceEnd = pos
                        break
                    }
                    (len and 0xC0) == 0xC0 -> {
                        // Compression pointer.
                        if (pos + 1 >= data.size) throw DnsParseException("Truncated pointer")
                        val pointer = ((len and 0x3F) shl 8) or (data[pos + 1].toInt() and 0xFF)
                        if (!jumped) cursorAdvanceEnd = pos + 2
                        jumped = true
                        jumps++
                        if (jumps > MAX_POINTER_JUMPS) throw DnsParseException("Pointer loop")
                        pos = pointer
                    }
                    else -> {
                        pos++
                        if (pos + len > data.size) throw DnsParseException("Label overruns packet")
                        if (sb.isNotEmpty()) sb.append('.')
                        for (i in 0 until len) {
                            sb.append((data[pos + i].toInt() and 0xFF).toChar())
                        }
                        pos += len
                    }
                }
            }
            cursor[0] = if (cursorAdvanceEnd >= 0) cursorAdvanceEnd else pos
            return sb.toString().lowercase()
        }

        private fun formatIpv6(data: ByteArray, start: Int): String {
            val parts = ArrayList<String>(8)
            for (i in 0 until 8) {
                val hi = data[start + i * 2].toInt() and 0xFF
                val lo = data[start + i * 2 + 1].toInt() and 0xFF
                parts.add(Integer.toHexString((hi shl 8) or lo))
            }
            return compressIpv6(parts)
        }

        /** Apply the longest run of zero-group compression (::) per RFC 5952. */
        private fun compressIpv6(groups: List<String>): String {
            var bestStart = -1; var bestLen = 0
            var curStart = -1; var curLen = 0
            for (i in groups.indices) {
                if (groups[i] == "0") {
                    if (curStart < 0) { curStart = i; curLen = 1 } else curLen++
                    if (curLen > bestLen) { bestLen = curLen; bestStart = curStart }
                } else { curStart = -1; curLen = 0 }
            }
            if (bestLen < 2) return groups.joinToString(":")
            val before = groups.subList(0, bestStart).joinToString(":")
            val after = groups.subList(bestStart + bestLen, groups.size).joinToString(":")
            return "$before::$after"
        }

        private fun readU16(data: ByteArray, off: Int): Int =
            ((data[off].toInt() and 0xFF) shl 8) or (data[off + 1].toInt() and 0xFF)

        private fun readU32(data: ByteArray, off: Int): Long =
            ((data[off].toLong() and 0xFF) shl 24) or
                ((data[off + 1].toLong() and 0xFF) shl 16) or
                ((data[off + 2].toLong() and 0xFF) shl 8) or
                (data[off + 3].toLong() and 0xFF)

        // --- Builders ---------------------------------------------------------

        /**
         * Build a synthetic response for [query] with the given [rcode]
         * (NXDOMAIN for blocked, SERVFAIL for quarantined). Copies the query ID
         * and question, sets QR=1, RA=1, and the answer/authority counts to zero.
         */
        fun buildSyntheticResponse(query: ByteArray, rcode: Int): ByteArray {
            if (query.size < 12) throw DnsParseException("Query too short")
            val out = ByteArrayOutputStream(query.size)
            // Header: keep ID.
            out.write(query[0].toInt()); out.write(query[1].toInt())
            // Flags: QR=1, copy opcode + RD from query, RA=1, set rcode.
            val origFlags = readU16(query, 2)
            val opcode = (origFlags ushr 11) and 0xF
            val rd = (origFlags ushr 8) and 0x1
            var flags = 0x8000 // QR
            flags = flags or (opcode shl 11)
            flags = flags or (rd shl 8)
            flags = flags or 0x0080 // RA
            flags = flags or (rcode and 0xF)
            out.write((flags ushr 8) and 0xFF); out.write(flags and 0xFF)
            // QDCOUNT = copy from query (usually 1); ANCOUNT/NSCOUNT/ARCOUNT = 0.
            val qd = readU16(query, 4)
            out.write((qd ushr 8) and 0xFF); out.write(qd and 0xFF)
            out.write(0); out.write(0) // AN
            out.write(0); out.write(0) // NS
            out.write(0); out.write(0) // AR
            // Copy the question section verbatim (walk it to find its end).
            val cursor = intArrayOf(12)
            repeat(qd) {
                readName(query, cursor)
                cursor[0] += 4 // type + class
            }
            val qEnd = cursor[0].coerceAtMost(query.size)
            out.write(query, 12, qEnd - 12)
            return out.toByteArray()
        }

        /** Build a standard recursive query for [name]/[type] with [id]. */
        fun buildQuery(name: String, type: Int, id: Int): ByteArray {
            val out = ByteArrayOutputStream(name.length + 32)
            out.write((id ushr 8) and 0xFF); out.write(id and 0xFF)
            // Flags: RD=1.
            out.write(0x01); out.write(0x00)
            out.write(0); out.write(1) // QDCOUNT=1
            out.write(0); out.write(0) // AN
            out.write(0); out.write(0) // NS
            out.write(0); out.write(0) // AR
            for (label in name.split('.')) {
                if (label.isEmpty()) continue
                val bytes = label.toByteArray(Charsets.US_ASCII)
                out.write(bytes.size and 0xFF)
                out.write(bytes)
            }
            out.write(0) // root
            out.write((type ushr 8) and 0xFF); out.write(type and 0xFF)
            out.write(0); out.write(Constants.DNS_CLASS_IN) // class IN
            return out.toByteArray()
        }

        /** Overwrite the 2-byte transaction ID in-place (for upstream multiplexing). */
        fun rewriteId(packet: ByteArray, newId: Int) {
            if (packet.size < 2) return
            packet[0] = ((newId ushr 8) and 0xFF).toByte()
            packet[1] = (newId and 0xFF).toByte()
        }

        fun readId(packet: ByteArray): Int =
            if (packet.size < 2) 0 else readU16(packet, 0)
    }
}
