package com.holoraperformance.shielddns.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.holoraperformance.shielddns.data.datastore.AppSettings
import com.holoraperformance.shielddns.data.repository.SettingsRepository
import com.holoraperformance.shielddns.domain.model.ShieldLevel
import com.holoraperformance.shielddns.domain.usecase.BrowserCompanionManager
import com.holoraperformance.shielddns.domain.usecase.VpnController
import com.holoraperformance.shielddns.service.ShieldServiceConnection
import com.holoraperformance.shielddns.service.aidl.DnsEventParcel
import com.holoraperformance.shielddns.service.aidl.RealtimeStats
import com.holoraperformance.shielddns.service.aidl.VpnState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val settings: AppSettings? = null,
    val vpnState: VpnState? = null,
    val stats: RealtimeStats? = null,
    val recentBlocked: List<DnsEventParcel> = emptyList(),
    val browserConfirmed: Boolean = false,
    val braveShields: Boolean = false,
) {
    val running: Boolean get() = vpnState?.status == VpnState.RUNNING
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val connection: ShieldServiceConnection,
    private val vpnController: VpnController,
    private val browser: BrowserCompanionManager,
) : ViewModel() {

    init {
        connection.bind()
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        settingsRepo.settings,
        connection.vpnStateFlow(),
        connection.realtimeStatsFlow(),
        connection.recentEventsFlow(20),
    ) { settings, state, stats, events ->
        DashboardUiState(
            settings = settings,
            vpnState = state,
            stats = stats,
            recentBlocked = events.filter { it.result != 0 }.take(10),
            browserConfirmed = settings.ublockConfirmed,
            braveShields = browser.braveShieldsLikelyActive(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    fun setLevel(level: ShieldLevel) {
        viewModelScope.launch { vpnController.setLevel(level) }
    }

    override fun onCleared() {
        super.onCleared()
        // Keep the binding alive across screens via the singleton connection; do
        // not unbind here.
    }
}
