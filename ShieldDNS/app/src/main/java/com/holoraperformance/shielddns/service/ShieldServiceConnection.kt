package com.holoraperformance.shielddns.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import com.holoraperformance.shielddns.service.aidl.DnsEventParcel
import com.holoraperformance.shielddns.service.aidl.FirewallRuleParcel
import com.holoraperformance.shielddns.service.aidl.IShieldVpnService
import com.holoraperformance.shielddns.service.aidl.RealtimeStats
import com.holoraperformance.shielddns.service.aidl.RedirectChainParcel
import com.holoraperformance.shielddns.service.aidl.VpnState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

/**
 * UI-process client for the `:vpn` process AIDL. Binds to the service, exposes
 * the live binder, and offers polling flows for state/stats plus safe call
 * wrappers that no-op when the service isn't bound.
 */
@Singleton
class ShieldServiceConnection @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val _service = MutableStateFlow<IShieldVpnService?>(null)
    val service: StateFlow<IShieldVpnService?> = _service.asStateFlow()

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            _service.value = IShieldVpnService.Stub.asInterface(binder)
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            _service.value = null
        }
    }

    @Volatile private var bound = false

    fun bind() {
        if (bound) return
        // Explicit intent, no action → service returns the AIDL binder.
        val intent = Intent(context, ShieldVpnService::class.java)
        bound = runCatching { context.bindService(intent, connection, Context.BIND_AUTO_CREATE) }
            .getOrDefault(false)
    }

    fun unbind() {
        if (!bound) return
        runCatching { context.unbindService(connection) }
        bound = false
        _service.value = null
    }

    /** Poll VPN state ~1Hz for the dashboard. */
    fun vpnStateFlow(): Flow<VpnState?> = flow {
        while (true) {
            emit(runCatching { _service.value?.vpnState }.getOrNull())
            delay(1_000)
        }
    }

    fun realtimeStatsFlow(intervalMs: Long = 2_000): Flow<RealtimeStats?> = flow {
        while (true) {
            emit(runCatching { _service.value?.realtimeStats }.getOrNull())
            delay(intervalMs)
        }
    }

    fun timelineFlow(windowSeconds: Int, intervalMs: Long = 2_000): Flow<List<DnsEventParcel>> = flow {
        while (true) {
            emit(runCatching { _service.value?.getTimeline(windowSeconds) }.getOrNull() ?: emptyList())
            delay(intervalMs)
        }
    }

    fun recentEventsFlow(max: Int, intervalMs: Long = 2_000): Flow<List<DnsEventParcel>> = flow {
        while (true) {
            emit(runCatching { _service.value?.getRecentEvents(max) }.getOrNull() ?: emptyList())
            delay(intervalMs)
        }
    }

    fun chainsFlow(intervalMs: Long = 3_000): Flow<List<RedirectChainParcel>> = flow {
        while (true) {
            emit(runCatching { _service.value?.chains }.getOrNull() ?: emptyList())
            delay(intervalMs)
        }
    }

    // --- Safe call wrappers ---------------------------------------------------

    fun setProtectionLevel(levelId: Int) = call { it.setProtectionLevel(levelId) }
    fun blockDomain(domain: String) = call { it.blockDomain(domain) }
    fun blockDomains(domains: List<String>) = call { it.blockDomains(domains) }
    fun blockChain(chainId: String) = call { it.blockChain(chainId) }
    fun updateWhitelist(domain: String) = call { it.updateWhitelist(domain) }
    fun clearBuffer() = call { it.clearBuffer() }
    fun updateFirewallRule(uid: Int, rule: FirewallRuleParcel) = call { it.updateFirewallRule(uid, rule) }

    private inline fun call(block: (IShieldVpnService) -> Unit) {
        _service.value?.let { runCatching { block(it) } }
    }
}
