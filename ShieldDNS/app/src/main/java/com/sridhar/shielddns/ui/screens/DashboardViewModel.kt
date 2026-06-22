package com.sridhar.shielddns.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sridhar.shielddns.data.datastore.AppSettings
import com.sridhar.shielddns.data.repository.SettingsRepository
import com.sridhar.shielddns.domain.model.ShieldLevel
import com.sridhar.shielddns.domain.usecase.BrowserCompanionManager
import com.sridhar.shielddns.domain.usecase.VpnController
import com.sridhar.shielddns.service.ShieldServiceConnection
import com.sridhar.shielddns.service.aidl.DnsEventParcel
import com.sridhar.shielddns.service.aidl.RealtimeStats
import com.sridhar.shielddns.service.aidl.VpnState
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
