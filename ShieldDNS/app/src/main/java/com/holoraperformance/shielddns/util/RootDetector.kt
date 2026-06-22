package com.holoraperformance.shielddns.util

import android.os.Build
import java.io.File

/**
 * Best-effort root / Magisk detection. ShieldDNS does NOT block usage on rooted
 * devices — it only warns the user that root can intercept DNS before the tunnel,
 * weakening protection guarantees.
 */
object RootDetector {

    private val SU_PATHS = arrayOf(
        "/system/bin/su", "/system/xbin/su", "/sbin/su", "/system/su",
        "/vendor/bin/su", "/su/bin/su", "/data/local/xbin/su",
        "/data/local/bin/su", "/system/sd/xbin/su", "/system/bin/failsafe/su"
    )

    private val MAGISK_PATHS = arrayOf(
        "/sbin/.magisk", "/cache/.disable_magisk", "/dev/.magisk.unblock",
        "/data/adb/magisk", "/data/adb/modules"
    )

    fun isLikelyRooted(): Boolean =
        hasTestKeys() || hasSuBinary() || hasMagisk() || canExecuteSu()

    private fun hasTestKeys(): Boolean =
        Build.TAGS?.contains("test-keys") == true

    private fun hasSuBinary(): Boolean = SU_PATHS.any { runCatching { File(it).exists() }.getOrDefault(false) }

    private fun hasMagisk(): Boolean = MAGISK_PATHS.any { runCatching { File(it).exists() }.getOrDefault(false) }

    private fun canExecuteSu(): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("which", "su"))
            val result = process.inputStream.bufferedReader().readLine()
            process.destroy()
            !result.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }
}
