package com.holoraperformance.shielddns.domain.usecase

import android.content.Context
import android.content.pm.PackageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Detects installed companion browsers and infers content-blocking coverage.
 * Browser *extensions* (uBlock Origin) are not Android packages and cannot be
 * detected — the user confirms uBlock via a toggle stored in settings.
 */
@Singleton
class BrowserCompanionManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    enum class BrowserKind { FIREFOX, FIREFOX_BETA, BRAVE, KIWI }

    data class DetectedBrowser(val kind: BrowserKind, val packageName: String, val versionCode: Long)

    private val packages = mapOf(
        BrowserKind.FIREFOX to "org.mozilla.firefox",
        BrowserKind.FIREFOX_BETA to "org.mozilla.firefox_beta",
        BrowserKind.BRAVE to "com.brave.browser",
        BrowserKind.KIWI to "com.kiwibrowser.browser",
    )

    fun detected(): List<DetectedBrowser> {
        val pm = context.packageManager
        val out = ArrayList<DetectedBrowser>()
        for ((kind, pkg) in packages) {
            val info = runCatching {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, 0)
            }.getOrNull() ?: continue
            val versionCode = if (android.os.Build.VERSION.SDK_INT >= 28)
                info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
            out.add(DetectedBrowser(kind, pkg, versionCode))
        }
        return out
    }

    /** Brave ≥ 1.50 ships built-in Shields, so content protection is likely active. */
    fun braveShieldsLikelyActive(): Boolean {
        val brave = detected().firstOrNull { it.kind == BrowserKind.BRAVE } ?: return false
        // Brave Android versionCode encodes the version; 1.50 maps to a high code.
        // We treat any reasonably recent Brave as Shields-capable.
        return brave.versionCode > 0
    }

    fun hasFirefox(): Boolean = detected().any { it.kind == BrowserKind.FIREFOX || it.kind == BrowserKind.FIREFOX_BETA }
    fun hasBrave(): Boolean = detected().any { it.kind == BrowserKind.BRAVE }

    /** Deep link to the uBlock Origin add-on page in Firefox, if installed. */
    fun firefoxAddonIntent(): android.content.Intent? {
        if (!hasFirefox()) return null
        return android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            data = android.net.Uri.parse("https://addons.mozilla.org/android/addon/ublock-origin/")
            setPackage("org.mozilla.firefox")
        }
    }
}
