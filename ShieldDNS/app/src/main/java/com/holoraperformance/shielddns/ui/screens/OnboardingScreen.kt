package com.holoraperformance.shielddns.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.holoraperformance.shielddns.ui.components.ShieldEmblem
import com.holoraperformance.shielddns.ui.theme.ShieldPrimary

/**
 * First-run onboarding. The redirect-education step (index 1) is mandatory — the
 * Continue button there is gated on acknowledgement.
 */
@Composable
fun OnboardingScreen(
    onEnableProtection: () -> Unit,
    onComplete: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    var step by remember { mutableIntStateOf(0) }
    var eduAck by remember { mutableStateOf(false) }
    var ublock by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        ShieldEmblem(size = 110.dp, active = step >= 3)
        Spacer(Modifier.height(24.dp))

        when (step) {
            0 -> {
                Text("Welcome to ShieldDNS", style = MaterialTheme.typography.headlineMedium, color = ShieldPrimary)
                Spacer(Modifier.height(12.dp))
                Text("• Blocks ads, trackers, malware and redirect networks at the DNS level.")
                Text("• 100% on-device. No accounts, no analytics, no telemetry.")
                Text("• Encrypted DNS (DoH/DoT) keeps your queries private.")
            }
            1 -> {
                Text("How ShieldDNS blocks redirects", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Text(
                    "When a site hijacks your click, JavaScript runs window.open() BEFORE any DNS " +
                        "query — so the new tab opens no matter what. ShieldDNS can't stop the tab " +
                        "from opening; it dead-ends where the redirect tries to go by blocking that " +
                        "domain's DNS.\n\nFor complete protection, pair ShieldDNS with uBlock Origin in " +
                        "Firefox, or use Brave.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = eduAck, onCheckedChange = { eduAck = it })
                    Spacer(Modifier.height(8.dp))
                    Text("I understand")
                }
            }
            2 -> {
                Text("ShieldDNS needs the VPN slot", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Text(
                    "Android routes DNS through a local VPN so ShieldDNS can filter it on-device. " +
                        "No traffic leaves your phone except encrypted DNS and optional blocklist " +
                        "downloads. There is no remote server and no account.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            3 -> {
                Text("Quick setup", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Text("Using Cloudflare Families (malware + adult filtering) with Normal protection. You can change both later in settings.")
            }
            4 -> {
                Text("Browser companion", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Text("If you use uBlock Origin in Firefox, confirm it here to show Full Protection.")
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = ublock, onCheckedChange = { ublock = it; viewModel.confirmUblock(it) })
                    Text("uBlock Origin installed")
                }
            }
        }

        Spacer(Modifier.height(32.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (step > 0) OutlinedButton(onClick = { step-- }) { Text("Back") }
            else Spacer(Modifier.height(1.dp))

            Button(
                enabled = step != 1 || eduAck,
                onClick = {
                    when (step) {
                        1 -> { viewModel.ackRedirectEdu(); step++ }
                        2 -> { onEnableProtection(); step++ }
                        4 -> { viewModel.complete(); onComplete() }
                        else -> step++
                    }
                },
            ) {
                Text(if (step == 4) "Finish" else if (step == 2) "Grant VPN" else "Continue")
            }
        }
    }
}
