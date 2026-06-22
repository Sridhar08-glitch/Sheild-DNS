package com.holoraperformance.shielddns.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/**
 * Reads the running APK's signing certificate digest so the app can self-check it
 * matches the expected release certificate (tamper / re-sign detection). The
 * expected digest is filled in after the first real signing — see SIGNING.md. In
 * debug builds (and before the expected digest is set) the check is informational
 * only and never blocks the app.
 */
object SignatureVerifier {

    /** Lowercase hex SHA-256 of the signing cert, or null if unavailable. */
    fun currentSignatureSha256(context: Context): String? {
        return try {
            val pm = context.packageManager
            val pkg = context.packageName
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val signers = info.signingInfo
                val sigs = signers?.apkContentsSigners
                sigs?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray()
            }
            certBytes?.let { sha256Hex(it) }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * True if the current signature matches [expected] (case-insensitive hex).
     * Returns true when [expected] is blank (not yet configured) so development
     * builds are never blocked.
     */
    fun matchesExpected(context: Context, expected: String): Boolean {
        if (expected.isBlank()) return true
        val current = currentSignatureSha256(context) ?: return false
        return current.equals(expected.replace(":", "").trim(), ignoreCase = true)
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
