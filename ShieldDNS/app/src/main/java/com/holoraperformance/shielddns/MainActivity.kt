package com.holoraperformance.shielddns

import android.app.Activity
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.holoraperformance.shielddns.data.repository.SettingsRepository
import com.holoraperformance.shielddns.domain.usecase.VpnController
import com.holoraperformance.shielddns.ui.navigation.ShieldNavGraph
import com.holoraperformance.shielddns.ui.theme.ShieldTheme
import com.holoraperformance.shielddns.util.RootDetector
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var vpnController: VpnController
    @Inject lateinit var settingsRepo: SettingsRepository

    @Volatile private var ready = false
    @Volatile private var startWithOnboarding = true
    private val contentSet = AtomicBoolean(false)

    private val vpnConsentLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            vpnController.start()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        splash.setKeepOnScreenCondition { !ready }

        // Bind to the VPN service for live state.
        vpnController.bind()

        lifecycleScope.launch {
            val settings = settingsRepo.settings.first()
            startWithOnboarding = !settings.onboardingComplete
            ready = true
            showUi()
        }
    }

    private fun showUi() {
        if (!contentSet.compareAndSet(false, true)) return
        val rooted = RootDetector.isLikelyRooted()
        setContent {
            ShieldTheme {
                ShieldNavGraph(
                    startWithOnboarding = startWithOnboarding,
                    onEnableProtection = ::enableProtection,
                    onDisableProtection = ::disableProtection,
                )
            }
        }
        // Schedule background jobs once the UI is up (idempotent KEEP policy).
        vpnController.scheduleBackgroundWork()
        if (rooted) { /* surfaced via a banner inside Settings/About in a future pass */ }
    }

    private fun enableProtection() {
        val consent = vpnController.prepareIntent()
        if (consent == null) {
            vpnController.start()
        } else {
            vpnConsentLauncher.launch(consent)
        }
    }

    private fun disableProtection() {
        vpnController.stop()
    }

    override fun onDestroy() {
        if (isFinishing) vpnController.unbind()
        super.onDestroy()
    }
}
