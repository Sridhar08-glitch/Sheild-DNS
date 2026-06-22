package com.holoraperformance.shielddns.core.matcher

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.max

/**
 * A space-efficient Bloom filter with **no false negatives** (if [mightContain]
 * returns false, the element was definitely never [put]). Backed by a [LongArray]
 * bit set so it serialises compactly and can be reloaded at startup without a
 * rebuild.
 *
 * Hashing uses 64-bit FNV-1a split into two 32-bit halves and combined with the
 * Kirsch–Mitzenmacher double-hashing scheme `h_i = h1 + i*h2`, which gives the
 * same false-positive behaviour as `k` independent hashes for far less work.
 *
 * Thread-safety: [put] is not synchronised; the static blocklist filter is built
 * once on a background thread and thereafter only read, and reads on a Bloom
 * filter are safe under benign data races (a half-written long can only cause a
 * spurious *true*, never a false negative — and the build completes before reads
 * begin). The ephemeral seen-before filters are guarded externally.
 */
class BloomFilter private constructor(
    @JvmField val bitCount: Long,
    @JvmField val hashCount: Int,
    private val words: LongArray,
) {
    /** Approximate number of elements inserted (for diagnostics only). */
    @Volatile
    var insertedCount: Long = 0L
        private set

    fun put(value: String) {
        val (h1, h2) = hash(value)
        var combined = h1
        for (i in 0 until hashCount) {
            val bit = (combined and Long.MAX_VALUE) % bitCount
            setBit(bit)
            combined += h2
        }
        insertedCount++
    }

    fun mightContain(value: String): Boolean {
        val (h1, h2) = hash(value)
        var combined = h1
        for (i in 0 until hashCount) {
            val bit = (combined and Long.MAX_VALUE) % bitCount
            if (!getBit(bit)) return false
            combined += h2
        }
        return true
    }

    /** Clear all bits (used when an ephemeral filter rotates). */
    fun clear() {
        words.fill(0L)
        insertedCount = 0L
    }

    private fun setBit(bit: Long) {
        val word = (bit ushr 6).toInt()
        words[word] = words[word] or (1L shl (bit and 63).toInt())
    }

    private fun getBit(bit: Long): Boolean {
        val word = (bit ushr 6).toInt()
        return (words[word] and (1L shl (bit and 63).toInt())) != 0L
    }

    /** FNV-1a 64-bit, then derive two 32-bit hashes for double hashing. */
    private fun hash(value: String): Pair<Long, Long> {
        var h = FNV_OFFSET
        for (i in value.indices) {
            h = h xor (value[i].code.toLong() and 0xFF)
            h *= FNV_PRIME
            // mix high bits of multi-byte chars too
            h = h xor ((value[i].code shr 8).toLong() and 0xFF)
            h *= FNV_PRIME
        }
        val h1 = h
        // Second hash: a different finaliser (splitmix64-style) so h2 != h1.
        var z = h + -0x61c8864680b583ebL
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        var h2 = z xor (z ushr 31)
        // h2 must be non-zero so successive probes differ.
        if (h2 == 0L) h2 = 0x9E3779B97F4A7C15uL.toLong()
        return Pair(h1, h2)
    }

    // --- Serialisation --------------------------------------------------------

    fun writeTo(out: OutputStream) {
        DataOutputStream(out.buffered()).use { dos ->
            dos.writeInt(MAGIC)
            dos.writeInt(VERSION)
            dos.writeLong(bitCount)
            dos.writeInt(hashCount)
            dos.writeLong(insertedCount)
            dos.writeInt(words.size)
            for (w in words) dos.writeLong(w)
            dos.flush()
        }
    }

    companion object {
        private const val FNV_OFFSET = -0x340d631b7bdddcdbL // 14695981039346656037
        private const val FNV_PRIME = 0x100000001b3L
        private const val MAGIC = 0x53444246 // "SDBF"
        private const val VERSION = 1

        /**
         * Create a filter sized for [expectedInsertions] at false-positive
         * probability [fpp]. Computes optimal bit count `m` and hash count `k`:
         *   m = -n*ln(p) / (ln2)^2,  k = (m/n)*ln2.
         */
        fun create(expectedInsertions: Long, fpp: Double): BloomFilter {
            require(expectedInsertions > 0) { "expectedInsertions must be > 0" }
            require(fpp in 0.0..1.0 && fpp > 0.0) { "fpp must be in (0,1)" }
            val n = expectedInsertions.toDouble()
            val ln2 = ln(2.0)
            val mBits = ceil(-n * ln(fpp) / (ln2 * ln2)).toLong()
            val bitCount = max(64L, mBits)
            val k = max(1, Math.round((bitCount / n) * ln2).toInt())
            val wordCount = ((bitCount + 63) ushr 6).toInt()
            return BloomFilter(bitCount, k, LongArray(wordCount))
        }

        fun readFrom(input: InputStream): BloomFilter {
            DataInputStream(input.buffered()).use { dis ->
                val magic = dis.readInt()
                require(magic == MAGIC) { "Bad Bloom magic: $magic" }
                val version = dis.readInt()
                require(version == VERSION) { "Unsupported Bloom version: $version" }
                val bitCount = dis.readLong()
                val hashCount = dis.readInt()
                val inserted = dis.readLong()
                val wordCount = dis.readInt()
                val words = LongArray(wordCount)
                for (i in 0 until wordCount) words[i] = dis.readLong()
                return BloomFilter(bitCount, hashCount, words).also { it.insertedCount = inserted }
            }
        }
    }
}
