package com.holoraperformance.shielddns.domain.usecase

import android.content.Context
import android.content.Intent
import android.net.VpnService
import com.holoraperformance.shielddns.data.repository.SettingsRepository
import com.holoraperformance.shielddns.domain.model.OperatingMode
import com.holoraperformance.shielddns.domain.model.ShieldLevel
import com.holoraperformance.shielddns.service.ShieldServiceConnection
import com.holoraperformance.shielddns.service.ShieldVpnService
import com.holoraperformance.shielddns.util.Constants
import com.holoraperformance.shielddns.worker.WorkScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Orchestrates VPN lifecycle from the UI side: consent, start/stop/restart, and
 * pushing live setting changes to the running service over AIDL.
 */
@Singleton
class VpnController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepo: SettingsRepository,
    private val workScheduler: WorkScheduler,
    private val connection: ShieldServiceConnection,
) {
    /** Returns the consent Intent to launch, or null if consent already granted. */
    fun prepareIntent(): Intent? = VpnService.prepare(context)

    fun start() {
        context.startForegroundService(serviceIntent(Constants.ACTION_START_VPN))
        connection.bind()
    }

    fun stop() {
        context.startService(serviceIntent(Constants.ACTION_STOP_VPN))
    }

    fun restart() {
        context.startService(serviceIntent(Constants.ACTION_RESTART_VPN))
    }

    suspend fun setMode(mode: OperatingMode) {
        settingsRepo.setOperatingMode(mode)
        // Mode change requires a tunnel restart.
        restart()
    }

    suspend fun setLevel(level: ShieldLevel) {
        settingsRepo.setShieldLevel(level)
        connection.setProtectionLevel(level.id)
    }

    suspend fun setKillSwitch(enabled: Boolean) {
        settingsRepo.setKillSwitch(enabled)
        // Kill-switch affects tunnel establishment flags → restart to apply.
        restart()
    }

    fun scheduleBackgroundWork() = workScheduler.scheduleAll()

    fun bind() = connection.bind()
    fun unbind() = connection.unbind()

    private fun serviceIntent(action: String): Intent =
        Intent(context, ShieldVpnService::class.java).setAction(action)
}
