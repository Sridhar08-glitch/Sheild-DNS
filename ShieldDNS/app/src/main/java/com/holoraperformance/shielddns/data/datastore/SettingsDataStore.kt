package com.holoraperformance.shielddns.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.holoraperformance.shielddns.domain.model.DnsProtocol
import com.holoraperformance.shielddns.domain.model.DnsProvider
import com.holoraperformance.shielddns.domain.model.OperatingMode
import com.holoraperformance.shielddns.domain.model.ShieldLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** A typed snapshot of all settings, derived from the Preferences store. */
data class AppSettings(
    val vpnEnabled: Boolean,
    val operatingMode: OperatingMode,
    val shieldLevel: ShieldLevel,
    val providerId: String,
    val protocol: DnsProtocol,
    val customDohUrl: String,
    val customIp: String,
    val nextDnsConfig: String,
    val killSwitch: Boolean,
    val autoReconnect: Boolean,
    val autoStart: Boolean,
    val bufferRetentionSeconds: Int,
    val ublockConfirmed: Boolean,
    val onboardingComplete: Boolean,
    val redirectEduAck: Boolean,
    val batteryGuidanceShown: Boolean,
    val pausedUntil: Long,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "shield_settings")

/**
 * Settings persistence. DNS/VPN settings live here (never in Room).
 *
 * Cross-process note: Preferences DataStore is single-process. The VPN runs in a
 * separate `:vpn` process, so it reads a snapshot at start via [snapshot] and is
 * then kept in sync by the UI process pushing live changes over AIDL
 * (setProtectionLevel, etc.). This avoids two processes writing the same file.
 */
class SettingsDataStore(private val context: Context) {

    private object Keys {
        val VPN_ENABLED = booleanPreferencesKey("vpn_enabled")
        val MODE = intPreferencesKey("operating_mode")
        val LEVEL = intPreferencesKey("shield_level")
        val PROVIDER = stringPreferencesKey("dns_provider")
        val PROTOCOL = intPreferencesKey("dns_protocol")
        val CUSTOM_URL = stringPreferencesKey("dns_custom_url")
        val CUSTOM_IP = stringPreferencesKey("dns_custom_ip")
        val NEXTDNS = stringPreferencesKey("nextdns_config")
        val KILL_SWITCH = booleanPreferencesKey("kill_switch")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val AUTO_START = booleanPreferencesKey("auto_start")
        val BUFFER_RETENTION = intPreferencesKey("buffer_retention_seconds")
        val UBLOCK = booleanPreferencesKey("ublock_confirmed")
        val ONBOARDING = booleanPreferencesKey("onboarding_complete")
        val EDU_ACK = booleanPreferencesKey("redirect_edu_ack")
        val BATTERY_GUIDE = booleanPreferencesKey("battery_guidance_shown")
        val PAUSED_UNTIL = longPreferencesKey("paused_until")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p -> p.toSettings() }

    suspend fun snapshot(): AppSettings = context.dataStore.data.first().toSettings()

    private fun Preferences.toSettings(): AppSettings = AppSettings(
        vpnEnabled = this[Keys.VPN_ENABLED] ?: false,
        operatingMode = OperatingMode.fromId(this[Keys.MODE] ?: OperatingMode.LIGHT.id),
        shieldLevel = ShieldLevel.fromId(this[Keys.LEVEL] ?: ShieldLevel.NORMAL.id),
        providerId = this[Keys.PROVIDER] ?: DnsProvider.DEFAULT_ID,
        protocol = DnsProtocol.fromId(this[Keys.PROTOCOL] ?: DnsProtocol.DOH.id),
        customDohUrl = this[Keys.CUSTOM_URL] ?: "",
        customIp = this[Keys.CUSTOM_IP] ?: "",
        nextDnsConfig = this[Keys.NEXTDNS] ?: "",
        killSwitch = this[Keys.KILL_SWITCH] ?: false,
        autoReconnect = this[Keys.AUTO_RECONNECT] ?: true,
        autoStart = this[Keys.AUTO_START] ?: true,
        bufferRetentionSeconds = this[Keys.BUFFER_RETENTION] ?: 30,
        ublockConfirmed = this[Keys.UBLOCK] ?: false,
        onboardingComplete = this[Keys.ONBOARDING] ?: false,
        redirectEduAck = this[Keys.EDU_ACK] ?: false,
        batteryGuidanceShown = this[Keys.BATTERY_GUIDE] ?: false,
        pausedUntil = this[Keys.PAUSED_UNTIL] ?: 0L,
    )

    suspend fun setVpnEnabled(enabled: Boolean) = edit { it[Keys.VPN_ENABLED] = enabled }
    suspend fun setOperatingMode(mode: OperatingMode) = edit { it[Keys.MODE] = mode.id }
    suspend fun setShieldLevel(level: ShieldLevel) = edit { it[Keys.LEVEL] = level.id }
    suspend fun setProvider(id: String) = edit { it[Keys.PROVIDER] = id }
    suspend fun setProtocol(protocol: DnsProtocol) = edit { it[Keys.PROTOCOL] = protocol.id }
    suspend fun setCustomDoh(url: String, ip: String) = edit {
        it[Keys.CUSTOM_URL] = url; it[Keys.CUSTOM_IP] = ip
    }
    suspend fun setNextDns(config: String) = edit { it[Keys.NEXTDNS] = config }
    suspend fun setKillSwitch(enabled: Boolean) = edit { it[Keys.KILL_SWITCH] = enabled }
    suspend fun setAutoReconnect(enabled: Boolean) = edit { it[Keys.AUTO_RECONNECT] = enabled }
    suspend fun setAutoStart(enabled: Boolean) = edit { it[Keys.AUTO_START] = enabled }
    suspend fun setBufferRetention(seconds: Int) = edit { it[Keys.BUFFER_RETENTION] = seconds }
    suspend fun setUblockConfirmed(confirmed: Boolean) = edit { it[Keys.UBLOCK] = confirmed }
    suspend fun setOnboardingComplete(done: Boolean) = edit { it[Keys.ONBOARDING] = done }
    suspend fun setRedirectEduAck(ack: Boolean) = edit { it[Keys.EDU_ACK] = ack }
    suspend fun setBatteryGuidanceShown(shown: Boolean) = edit { it[Keys.BATTERY_GUIDE] = shown }
    suspend fun setPausedUntil(epochMs: Long) = edit { it[Keys.PAUSED_UNTIL] = epochMs }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }
}
