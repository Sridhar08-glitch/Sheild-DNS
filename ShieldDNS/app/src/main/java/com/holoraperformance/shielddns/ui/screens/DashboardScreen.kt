package com.holoraperformance.shielddns.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.holoraperformance.shielddns.domain.model.ShieldLevel
import com.holoraperformance.shielddns.ui.components.RiskBadge
import com.holoraperformance.shielddns.ui.components.SectionCard
import com.holoraperformance.shielddns.ui.components.ShieldEmblem
import com.holoraperformance.shielddns.ui.components.StatusRow
import com.holoraperformance.shielddns.ui.navigation.Dest
import com.holoraperformance.shielddns.ui.theme.ShieldAmber
import com.holoraperformance.shielddns.ui.theme.ShieldBlue
import com.holoraperformance.shielddns.ui.theme.ShieldPrimary
import com.holoraperformance.shielddns.ui.theme.ShieldRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onEnableProtection: () -> Unit,
    onDisableProtection: () -> Unit,
    onNavigate: (Dest) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    var showEducation by remember { mutableStateOf(false) }
    var showTimeline by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ShieldEmblem(size = 140.dp, active = state.running)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (state.running) "Protected" else "Protection off",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (state.running) ShieldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "${state.stats?.blockedToday ?: 0L} blocked today",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { showEducation = true }, modifier = Modifier.align(Alignment.TopEnd)) {
                    Icon(Icons.Default.Info, contentDescription = "How protection works")
                }
            }
        }

        item {
            SectionCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Protection", style = MaterialTheme.typography.titleMedium)
                    Switch(
                        checked = state.running,
                        onCheckedChange = { if (it) onEnableProtection() else onDisableProtection() },
                    )
                }
            }
        }

        item {
            SectionCard(title = "Shield level") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShieldLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = state.settings?.shieldLevel == lvl,
                            onClick = { viewModel.setLevel(lvl) },
                            label = { Text(lvl.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
            }
        }

        item {
            SectionCard(title = "Protection score") {
                StatusRow(
                    "DNS layer", if (state.running) ShieldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    if (state.running) "Active" else "Off"
                )
                StatusRow(
                    "Browser layer",
                    when { state.browserConfirmed -> ShieldPrimary; state.braveShields -> ShieldBlue; else -> ShieldAmber },
                    when {
                        state.browserConfirmed -> "uBlock confirmed"
                        state.braveShields -> "Brave Shields"
                        else -> "Not confirmed"
                    }
                )
                Spacer(Modifier.height(8.dp))
                val full = state.running && (state.browserConfirmed || state.braveShields)
                Text(
                    if (full) "Full Protection" else "Partial Protection — tap to complete setup",
                    color = if (full) ShieldPrimary else ShieldAmber,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showTimeline = true }, modifier = Modifier.weight(1f)) {
                    Text("Block what just happened")
                }
                val chains = state.stats?.activeChains ?: 0
                OutlinedButton(onClick = { onNavigate(Dest.Chains) }) {
                    Text(if (chains > 0) "Chains ($chains)" else "Chains")
                }
            }
        }

        item { Text("Recently blocked", style = MaterialTheme.typography.titleMedium) }
        items(state.recentBlocked) { event ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    event.domain, style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                    color = ShieldRed,
                )
                if (event.riskScore > 0) RiskBadge(event.riskScore)
            }
        }
    }

    if (showEducation) {
        RedirectEducationDialog(onDismiss = { showEducation = false })
    }
    if (showTimeline) {
        ModalBottomSheet(
            onDismissRequest = { showTimeline = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            TimelineBottomSheetContent(onDone = { showTimeline = false })
        }
    }
}

@Composable
private fun TimelineBottomSheetContent(
    onDone: () -> Unit,
    viewModel: TimelineViewModel = hiltViewModel(),
) {
    val events by viewModel.events.collectAsState()
    val window by viewModel.window.collectAsState()
    val selected = remember { mutableStateOf(setOf<String>()) }

    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Text("Block what just happened", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(
            "Inferred from DNS timing. May not perfectly match the browser redirect path.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30 to "30s", 300 to "5m", 1800 to "30m").forEach { (secs, label) ->
                FilterChip(selected = window == secs, onClick = { viewModel.setWindow(secs) }, label = { Text(label) })
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.fillMaxWidth().height(320.dp)) {
            items(events) { e ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = selected.value.contains(e.domain),
                        onCheckedChange = {
                            selected.value = if (it) selected.value + e.domain else selected.value - e.domain
                        },
                    )
                    Column(Modifier.weight(1f)) {
                        Text(e.domain, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            buildString {
                                e.resolvedIp?.let { append(it).append("  ") }
                                e.chainId?.let { append("chain") }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (e.riskScore > 0) RiskBadge(e.riskScore)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { viewModel.blockSelected(selected.value.toList()); onDone() },
                enabled = selected.value.isNotEmpty(),
                modifier = Modifier.weight(1f),
            ) { Text("Block selected") }
            OutlinedButton(
                onClick = { viewModel.blockAll(events.map { it.domain }); onDone() },
                modifier = Modifier.weight(1f),
            ) { Text("Block all") }
        }
    }
}

@Composable
fun RedirectEducationDialog(onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { Button(onClick = onDismiss) { Text("I understand") } },
        title = { Text("How ShieldDNS blocks redirects") },
        text = {
            Text(
                "When a streaming or piracy site hijacks your click:\n\n" +
                    "1. You click anywhere on the page.\n" +
                    "2. JavaScript runs window.open() — BEFORE any DNS query.\n" +
                    "3. Your browser opens a new tab. ShieldDNS cannot stop this step.\n" +
                    "4. The new tab tries to load the redirect destination.\n" +
                    "5. ShieldDNS intercepts the DNS query for that destination.\n" +
                    "6. If the destination is blocked, the tab shows an error page.\n" +
                    "7. The redirect is dead-ended — but you still saw the tab open.\n\n" +
                    "ShieldDNS cannot prevent the tab from opening. For complete protection, " +
                    "pair it with uBlock Origin in Firefox, or use Brave.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    )
}
