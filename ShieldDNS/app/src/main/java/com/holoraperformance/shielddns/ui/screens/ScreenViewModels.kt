package com.holoraperformance.shielddns.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.holoraperformance.shielddns.core.dns.DnsMessage
import com.holoraperformance.shielddns.core.dns.UpstreamResolver
import com.holoraperformance.shielddns.data.datastore.AppSettings
import com.holoraperformance.shielddns.data.db.entity.BlacklistEntity
import com.holoraperformance.shielddns.data.db.entity.BlocklistEntity
import com.holoraperformance.shielddns.data.db.entity.StatisticsDailyEntity
import com.holoraperformance.shielddns.data.db.entity.WhitelistEntity
import com.holoraperformance.shielddns.data.repository.BlacklistRepository
import com.holoraperformance.shielddns.data.repository.BlocklistRepository
import com.holoraperformance.shielddns.data.repository.FirewallRepository
import com.holoraperformance.shielddns.data.repository.SettingsRepository
import com.holoraperformance.shielddns.data.repository.StatisticsRepository
import com.holoraperformance.shielddns.data.repository.WhitelistRepository
import com.holoraperformance.shielddns.domain.model.AppEntry
import com.holoraperformance.shielddns.domain.model.DnsProtocol
import com.holoraperformance.shielddns.domain.model.DnsProvider
import com.holoraperformance.shielddns.domain.model.FirewallRule
import com.holoraperformance.shielddns.domain.model.OperatingMode
import com.holoraperformance.shielddns.domain.model.ShieldLevel
import com.holoraperformance.shielddns.domain.usecase.BrowserCompanionManager
import com.holoraperformance.shielddns.domain.usecase.SettingsBackup
import com.holoraperformance.shielddns.domain.usecase.VpnController
import com.holoraperformance.shielddns.service.ShieldServiceConnection
import com.holoraperformance.shielddns.service.aidl.DnsEventParcel
import com.holoraperformance.shielddns.service.aidl.FirewallRuleParcel
import com.holoraperformance.shielddns.service.aidl.RedirectChainParcel
import com.holoraperformance.shielddns.worker.WorkScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

// ---------------------------------------------------------------------------
// Protection screen
// ---------------------------------------------------------------------------
@HiltViewModel
class ProtectionViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val vpnController: VpnController,
) : ViewModel() {
    val settings: StateFlow<AppSettings?> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setMode(mode: OperatingMode) = viewModelScope.launch { vpnController.setMode(mode) }
    fun setKillSwitch(enabled: Boolean) = viewModelScope.launch { vpnController.setKillSwitch(enabled) }
    fun setAutoReconnect(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAutoReconnect(enabled) }
}

// ---------------------------------------------------------------------------
// DNS settings screen
// ---------------------------------------------------------------------------
@HiltViewModel
class DnsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
) : ViewModel() {
    val settings: StateFlow<AppSettings?> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val providers: List<DnsProvider> = DnsProvider.BUILTINS

    private val _pingResult = MutableStateFlow<Map<String, Long?>>(emptyMap())
    val pingResult: StateFlow<Map<String, Long?>> = _pingResult.asStateFlow()

    fun setProvider(id: String) = viewModelScope.launch { settingsRepo.setProvider(id) }
    fun setProtocol(p: DnsProtocol) = viewModelScope.launch { settingsRepo.setProtocol(p) }
    fun setCustom(url: String, ip: String) = viewModelScope.launch { settingsRepo.setCustomDoh(url, ip) }
    fun setNextDns(config: String) = viewModelScope.launch { settingsRepo.setNextDns(config) }

    /** Real DoH round-trip test against a provider; updates [pingResult]. */
    fun testProvider(provider: DnsProvider) {
        viewModelScope.launch {
            val latency = withContext(Dispatchers.IO) {
                val resolver = UpstreamResolver(provider, DnsProtocol.DOH, null)
                val query = DnsMessage.buildQuery("cloudflare.com", 1, 0x4242)
                val start = System.currentTimeMillis()
                val resp = resolver.resolve(query)
                if (resp != null) System.currentTimeMillis() - start else null
            }
            _pingResult.value = _pingResult.value.toMutableMap().apply { put(provider.id, latency) }
        }
    }
}

// ---------------------------------------------------------------------------
// Blocklists screen
// ---------------------------------------------------------------------------
@HiltViewModel
class BlocklistsViewModel @Inject constructor(
    private val repo: BlocklistRepository,
    private val workScheduler: WorkScheduler,
) : ViewModel() {
    val lists: StateFlow<List<BlocklistEntity>> =
        repo.observeLists().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setEnabled(id: String, enabled: Boolean) = viewModelScope.launch {
        repo.setEnabled(id, enabled)
        repo.buildIndex()
    }

    fun updateNow() = workScheduler.runBlocklistUpdateNow()

    fun deleteCustom(id: String) = viewModelScope.launch { repo.deleteCustomList(id) }
}

// ---------------------------------------------------------------------------
// Logs screen (session-only, from the rolling buffer via AIDL)
// ---------------------------------------------------------------------------
enum class LogFilter { ALL, BLOCKED, ALLOWED, QUARANTINED, CHAINS }

@HiltViewModel
class LogsViewModel @Inject constructor(
    private val connection: ShieldServiceConnection,
) : ViewModel() {
    private val _filter = MutableStateFlow(LogFilter.ALL)
    val filter: StateFlow<LogFilter> = _filter.asStateFlow()

    private val _search = MutableStateFlow("")
    val search: StateFlow<String> = _search.asStateFlow()

    val events: StateFlow<List<DnsEventParcel>> = combine(
        connection.recentEventsFlow(300),
        _filter,
        _search,
    ) { list, filter, query ->
        list.filter { e ->
            (query.isBlank() || e.domain.contains(query, ignoreCase = true)) &&
                when (filter) {
                    LogFilter.ALL -> true
                    LogFilter.BLOCKED -> e.result == 1
                    LogFilter.ALLOWED -> e.result == 0
                    LogFilter.QUARANTINED -> e.result == 2 || e.result == 3
                    LogFilter.CHAINS -> e.chainId != null
                }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setFilter(f: LogFilter) { _filter.value = f }
    fun setSearch(q: String) { _search.value = q }
    fun clear() = connection.clearBuffer()
    fun block(domain: String) = connection.blockDomain(domain)
    fun allow(domain: String) = connection.updateWhitelist(domain)
}

// ---------------------------------------------------------------------------
// Chains screen + Timeline bottom sheet
// ---------------------------------------------------------------------------
@HiltViewModel
class ChainsViewModel @Inject constructor(
    private val connection: ShieldServiceConnection,
) : ViewModel() {
    val chains: StateFlow<List<RedirectChainParcel>> =
        connection.chainsFlow().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun blockChain(chainId: String) = connection.blockChain(chainId)
    fun blockDomains(domains: List<String>) = connection.blockDomains(domains)
    fun whitelistDomains(domains: List<String>) = domains.forEach { connection.updateWhitelist(it) }
}

@HiltViewModel
class TimelineViewModel @Inject constructor(
    private val connection: ShieldServiceConnection,
) : ViewModel() {
    private val _window = MutableStateFlow(30) // seconds
    val window: StateFlow<Int> = _window.asStateFlow()

    val events: StateFlow<List<DnsEventParcel>> = combine(
        connection.timelineFlow(30, intervalMs = 1_500),
        _window,
    ) { _, window ->
        // Re-fetch with the chosen window each emission.
        connection.service.value?.getTimeline(window) ?: emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setWindow(seconds: Int) { _window.value = seconds }
    fun blockSelected(domains: List<String>) = connection.blockDomains(domains)
    fun blockAll(domains: List<String>) = connection.blockDomains(domains)
    fun blockChain(chainId: String) = connection.blockChain(chainId)
}

// ---------------------------------------------------------------------------
// Statistics screen
// ---------------------------------------------------------------------------
@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val statsRepo: StatisticsRepository,
    private val connection: ShieldServiceConnection,
) : ViewModel() {
    val daily: StateFlow<List<StatisticsDailyEntity>> =
        statsRepo.observeRecent(31).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val topBlocked: StateFlow<List<Pair<String, Int>>> =
        connection.recentEventsFlow(300, intervalMs = 3_000)
            .map { events ->
                events.filter { it.result != 0 }
                    .groupingBy { it.registrableDomain.ifEmpty { it.domain } }
                    .eachCount()
                    .entries.sortedByDescending { it.value }
                    .take(15)
                    .map { e -> e.key to e.value }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

// ---------------------------------------------------------------------------
// Firewall screen
// ---------------------------------------------------------------------------
@HiltViewModel
class FirewallViewModel @Inject constructor(
    private val firewallRepo: FirewallRepository,
    private val settingsRepo: SettingsRepository,
    private val connection: ShieldServiceConnection,
) : ViewModel() {
    val settings: StateFlow<AppSettings?> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _search = MutableStateFlow("")
    val search: StateFlow<String> = _search.asStateFlow()

    fun load() = viewModelScope.launch { _apps.value = firewallRepo.listApps() }
    fun setSearch(q: String) { _search.value = q }

    fun setRule(entry: AppEntry, rule: FirewallRule) = viewModelScope.launch {
        firewallRepo.setRule(entry, rule)
        connection.updateFirewallRule(
            entry.uid,
            FirewallRuleParcel(entry.uid, rule.blockWifi, rule.blockMobile, rule.blockRoaming, rule.blockBackground)
        )
        _apps.value = _apps.value.map { if (it.uid == entry.uid) it.copy(rule = rule) else it }
    }

    fun filtered(): List<AppEntry> {
        val q = _search.value
        return if (q.isBlank()) _apps.value
        else _apps.value.filter { it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
    }
}

// ---------------------------------------------------------------------------
// Whitelist screen
// ---------------------------------------------------------------------------
@HiltViewModel
class WhitelistViewModel @Inject constructor(
    private val repo: WhitelistRepository,
    private val connection: ShieldServiceConnection,
) : ViewModel() {
    val entries: StateFlow<List<WhitelistEntity>> =
        repo.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(domain: String, durationMs: Long?) = viewModelScope.launch {
        repo.add(domain, durationMs)
        connection.updateWhitelist(domain)
    }

    fun remove(id: Long) = viewModelScope.launch { repo.removeById(id) }
}

// ---------------------------------------------------------------------------
// Settings screen
// ---------------------------------------------------------------------------
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val backup: SettingsBackup,
    private val vpnController: VpnController,
    private val browser: BrowserCompanionManager,
) : ViewModel() {
    val settings: StateFlow<AppSettings?> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setAutoStart(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAutoStart(enabled) }
    fun setAutoReconnect(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAutoReconnect(enabled) }
    fun setKillSwitch(enabled: Boolean) = viewModelScope.launch { vpnController.setKillSwitch(enabled) }
    fun setUblockConfirmed(confirmed: Boolean) = viewModelScope.launch { settingsRepo.setUblockConfirmed(confirmed) }

    suspend fun exportJson(): String = backup.export()
    fun importJson(json: String, onDone: (Boolean) -> Unit) = viewModelScope.launch {
        onDone(backup.import(json))
    }

    fun hasFirefox() = browser.hasFirefox()
    fun hasBrave() = browser.hasBrave()
}

// ---------------------------------------------------------------------------
// Onboarding screen
// ---------------------------------------------------------------------------
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val browser: BrowserCompanionManager,
) : ViewModel() {
    fun setProvider(id: String) = viewModelScope.launch { settingsRepo.setProvider(id) }
    fun setLevel(level: ShieldLevel) = viewModelScope.launch { settingsRepo.setShieldLevel(level) }
    fun ackRedirectEdu() = viewModelScope.launch { settingsRepo.setRedirectEduAck(true) }
    fun confirmUblock(confirmed: Boolean) = viewModelScope.launch { settingsRepo.setUblockConfirmed(confirmed) }
    fun complete() = viewModelScope.launch { settingsRepo.setOnboardingComplete(true) }

    fun hasFirefox() = browser.hasFirefox()
    fun hasBrave() = browser.hasBrave()
}
