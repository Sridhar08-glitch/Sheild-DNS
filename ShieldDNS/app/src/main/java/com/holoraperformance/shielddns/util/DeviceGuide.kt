package com.holoraperformance.shielddns.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/**
 * Manufacturer-specific battery-optimisation guidance. Aggressive OEMs (Samsung,
 * Xiaomi/Poco/Redmi, Realme, Oppo, Vivo, Huawei) kill background services, which
 * can silently stop the VPN. This produces the right deep-link intent and a short
 * tailored instruction string.
 */
object DeviceGuide {

    enum class Vendor { SAMSUNG, XIAOMI, REALME_OPPO_VIVO, HUAWEI, OTHER }

    fun vendor(): Vendor {
        val m = Build.MANUFACTURER.lowercase()
        val b = Build.BRAND.lowercase()
        return when {
            m.contains("samsung") -> Vendor.SAMSUNG
            m.contains("xiaomi") || b.contains("redmi") || b.contains("poco") -> Vendor.XIAOMI
            m.contains("realme") || m.contains("oppo") || m.contains("vivo") -> Vendor.REALME_OPPO_VIVO
            m.contains("huawei") || m.contains("honor") -> Vendor.HUAWEI
            else -> Vendor.OTHER
        }
    }

    fun isAggressiveVendor(): Boolean = vendor() != Vendor.OTHER

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(PowerManager::class.java) ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    /** Intent that requests the system to ignore battery optimisation for us. */
    fun requestIgnoreBatteryOptimizationsIntent(context: Context): Intent =
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }

    /** Fallback: the general battery-optimisation settings list. */
    fun batterySettingsIntent(): Intent =
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)

    /** Always-on VPN settings (where the user enables lockdown / kill switch). */
    fun alwaysOnVpnSettingsIntent(): Intent =
        Intent(Settings.ACTION_VPN_SETTINGS)

    fun instructions(): String = when (vendor()) {
        Vendor.SAMSUNG ->
            "Samsung: Settings → Battery → Background usage limits → make sure ShieldDNS is NOT in 'Sleeping apps' or 'Deep sleeping apps'. Then Settings → Apps → ShieldDNS → Battery → Unrestricted."
        Vendor.XIAOMI ->
            "Xiaomi/Redmi/Poco: Settings → Apps → ShieldDNS → Battery saver → No restrictions; and enable Autostart. In Recents, lock ShieldDNS so MIUI doesn't kill it."
        Vendor.REALME_OPPO_VIVO ->
            "Realme/Oppo/Vivo: Settings → Battery → ShieldDNS → allow background activity and Auto-launch; disable 'Sleep standby optimisation' for ShieldDNS."
        Vendor.HUAWEI ->
            "Huawei/Honor: Settings → Battery → App launch → ShieldDNS → Manage manually → enable Auto-launch, Secondary launch and Run in background."
        Vendor.OTHER ->
            "Allow ShieldDNS to ignore battery optimisation so the system doesn't stop protection in the background."
    }
}
