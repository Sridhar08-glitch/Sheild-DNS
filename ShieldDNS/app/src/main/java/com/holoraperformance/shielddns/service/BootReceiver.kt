package com.holoraperformance.shielddns.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import com.holoraperformance.shielddns.data.repository.SettingsRepository
import com.holoraperformance.shielddns.util.Constants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Restarts the VPN after a reboot or app update if it was enabled when the device
 * last shut down. Only starts when VPN consent has already been granted
 * (VpnService.prepare returns null); otherwise it stays off until the user opens
 * the app, since we cannot show the consent dialog from a receiver.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var settingsRepo: SettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val settings = settingsRepo.snapshot()
                        if (settings.vpnEnabled && VpnService.prepare(context) == null) {
                            val svc = Intent(context, ShieldVpnService::class.java)
                                .setAction(Constants.ACTION_START_VPN)
                            context.startForegroundService(svc)
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}
