package com.holoraperformance.shielddns.service

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.holoraperformance.shielddns.data.repository.BlacklistRepository
import com.holoraperformance.shielddns.data.repository.WhitelistRepository
import com.holoraperformance.shielddns.util.Constants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Handles notification action buttons (Pause / Block / Allow Once). Persists the
 * decision and forwards a live update to the VPN service so the running engine
 * reflects it immediately.
 */
@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject lateinit var blacklistRepo: BlacklistRepository
    @Inject lateinit var whitelistRepo: WhitelistRepository

    override fun onReceive(context: Context, intent: Intent) {
        val domain = intent.getStringExtra(Constants.EXTRA_DOMAIN)
        when (intent.action) {
            Constants.ACTION_PAUSE_1H -> {
                forwardToService(context, Constants.ACTION_PAUSE_1H, null)
            }
            Constants.ACTION_NOTIF_BLOCK -> {
                if (domain != null) {
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try { blacklistRepo.add(domain, "notification") } finally { pending.finish() }
                    }
                    forwardToService(context, Constants.ACTION_NOTIF_BLOCK, domain)
                }
            }
            Constants.ACTION_NOTIF_ALLOW_ONCE -> {
                if (domain != null) {
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try { whitelistRepo.add(domain, 60L * 60L * 1000L) } finally { pending.finish() }
                    }
                    forwardToService(context, Constants.ACTION_NOTIF_ALLOW_ONCE, domain)
                }
            }
        }
        // Dismiss the originating threat notification if any.
        context.getSystemService(NotificationManager::class.java)?.let { /* per-id cancel handled by autoCancel */ }
    }

    private fun forwardToService(context: Context, action: String, domain: String?) {
        val svc = Intent(context, ShieldVpnService::class.java).setAction(action)
        if (domain != null) svc.putExtra(Constants.EXTRA_DOMAIN, domain)
        runCatching { context.startService(svc) }
    }
}
