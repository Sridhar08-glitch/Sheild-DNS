package com.holoraperformance.shielddns.core.vpn

import java.io.File

/**
 * Samples the VPN process's own CPU usage from /proc/self/stat as a battery
 * proxy (Full-VPN Mode). Classifies load and tracks how long it has stayed
 * "high" so the service can recommend switching back to Light Mode after 10+
 * minutes of sustained high CPU.
 */
class CpuMonitor {

    enum class Load { LOW, MODERATE, HIGH }

    private var lastTicks = -1L
    private var lastSampleMs = 0L
    private var highSinceMs = 0L

    private val clockTicksPerSec: Long = 100 // _SC_CLK_TCK is 100 on Android

    /** Take a sample; returns the current classified load. */
    fun sample(nowMs: Long = System.currentTimeMillis()): Load {
        val ticks = readProcessTicks() ?: return Load.LOW
        if (lastTicks < 0) {
            lastTicks = ticks
            lastSampleMs = nowMs
            return Load.LOW
        }
        val elapsedMs = (nowMs - lastSampleMs).coerceAtLeast(1)
        val deltaTicks = (ticks - lastTicks).coerceAtLeast(0)
        lastTicks = ticks
        lastSampleMs = nowMs

        // CPU fraction = (deltaTicks / ticksPerSec) / (elapsedSec).
        val cpuSeconds = deltaTicks.toDouble() / clockTicksPerSec
        val elapsedSec = elapsedMs.toDouble() / 1000.0
        val fraction = if (elapsedSec > 0) cpuSeconds / elapsedSec else 0.0

        val load = when {
            fraction >= 0.25 -> Load.HIGH
            fraction >= 0.08 -> Load.MODERATE
            else -> Load.LOW
        }

        if (load == Load.HIGH) {
            if (highSinceMs == 0L) highSinceMs = nowMs
        } else {
            highSinceMs = 0L
        }
        return load
    }

    /** True once CPU has been classified HIGH continuously for ≥ 10 minutes. */
    fun sustainedHigh(nowMs: Long = System.currentTimeMillis()): Boolean =
        highSinceMs != 0L && (nowMs - highSinceMs) >= 10L * 60L * 1000L

    fun loadCode(load: Load): Int = when (load) {
        Load.LOW -> 0; Load.MODERATE -> 1; Load.HIGH -> 2
    }

    private fun readProcessTicks(): Long? {
        return try {
            val stat = File("/proc/self/stat").readText()
            // Field 14 = utime, 15 = stime (1-indexed), after the comm field which
            // may contain spaces inside parentheses.
            val close = stat.lastIndexOf(')')
            if (close < 0) return null
            val rest = stat.substring(close + 2).trim().split(" ")
            // rest[0] is field 3 (state). utime=field14 -> rest[11], stime -> rest[12].
            val utime = rest.getOrNull(11)?.toLongOrNull() ?: return null
            val stime = rest.getOrNull(12)?.toLongOrNull() ?: return null
            utime + stime
        } catch (_: Exception) {
            null
        }
    }
}
