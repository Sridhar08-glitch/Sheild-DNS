package com.holoraperformance.shielddns.data.repository

import com.holoraperformance.shielddns.data.datastore.AppSettings
import com.holoraperformance.shielddns.data.datastore.SettingsDataStore
import com.holoraperformance.shielddns.domain.model.DnsProtocol
import com.holoraperformance.shielddns.domain.model.OperatingMode
import com.holoraperformance.shielddns.domain.model.ShieldLevel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** Thin repository over [SettingsDataStore] for the rest of the app to depend on. */
@Singleton
class SettingsRepository @Inject constructor(
    private val store: SettingsDataStore,
) {
    val settings: Flow<AppSettings> = store.settings
    suspend fun snapshot(): AppSettings = store.snapshot()

    suspend fun setVpnEnabled(enabled: Boolean) = store.setVpnEnabled(enabled)
    suspend fun setOperatingMode(mode: OperatingMode) = store.setOperatingMode(mode)
    suspend fun setShieldLevel(level: ShieldLevel) = store.setShieldLevel(level)
    suspend fun setProvider(id: String) = store.setProvider(id)
    suspend fun setProtocol(protocol: DnsProtocol) = store.setProtocol(protocol)
    suspend fun setCustomDoh(url: String, ip: String) = store.setCustomDoh(url, ip)
    suspend fun setNextDns(config: String) = store.setNextDns(config)
    suspend fun setKillSwitch(enabled: Boolean) = store.setKillSwitch(enabled)
    suspend fun setAutoReconnect(enabled: Boolean) = store.setAutoReconnect(enabled)
    suspend fun setAutoStart(enabled: Boolean) = store.setAutoStart(enabled)
    suspend fun setBufferRetention(seconds: Int) = store.setBufferRetention(seconds)
    suspend fun setUblockConfirmed(confirmed: Boolean) = store.setUblockConfirmed(confirmed)
    suspend fun setOnboardingComplete(done: Boolean) = store.setOnboardingComplete(done)
    suspend fun setRedirectEduAck(ack: Boolean) = store.setRedirectEduAck(ack)
    suspend fun setBatteryGuidanceShown(shown: Boolean) = store.setBatteryGuidanceShown(shown)
    suspend fun setPausedUntil(epochMs: Long) = store.setPausedUntil(epochMs)
}
