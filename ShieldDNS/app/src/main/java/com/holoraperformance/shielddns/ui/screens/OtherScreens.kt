package com.holoraperformance.shielddns.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.holoraperformance.shielddns.BuildConfig
import com.holoraperformance.shielddns.domain.model.DnsProtocol
import com.holoraperformance.shielddns.domain.model.FirewallRule
import com.holoraperformance.shielddns.domain.model.OperatingMode
import com.holoraperformance.shielddns.ui.components.RiskBadge
import com.holoraperformance.shielddns.ui.components.SectionCard
import com.holoraperformance.shielddns.ui.navigation.Dest
import com.holoraperformance.shielddns.ui.theme.ShieldAmber
import com.holoraperformance.shielddns.ui.theme.ShieldBlue
import com.holoraperformance.shielddns.ui.theme.ShieldPrimary
import com.holoraperformance.shielddns.ui.theme.ShieldRed
import com.holoraperformance.shielddns.util.DeviceGuide
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ===========================================================================
// Protection
// ===========================================================================
@Composable
fun ProtectionScreen(viewModel: ProtectionViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    var confirmMode by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            SectionCard(title = "Operating mode") {
                Text(
                    "Light Mode filters only DNS and uses the least battery. Full-VPN Mode " +
                        "also enables the per-app firewall but uses more power.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OperatingMode.entries.forEach { m ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = settings?.operatingMode == m,
                            onClick = { confirmMode = true; viewModel.setMode(m) },
                        )
                        Text(if (m == OperatingMode.LIGHT) "Light Mode" else "Full-VPN Mode (higher battery)")
                    }
                }
            }
        }
        item {
            SectionCard(title = "Kill switch") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Block DNS when the tunnel drops")
                    Switch(checked = settings?.killSwitch == true, onCheckedChange = { viewModel.setKillSwitch(it) })
                }
                Text(
                    "For full OS-level lockdown, also enable 'Always-on VPN' and 'Block connections without VPN' in system settings.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { runCatching { context.startActivity(DeviceGuide.alwaysOnVpnSettingsIntent()) } }) {
                    Text("Open VPN settings")
                }
            }
        }
        item {
            SectionCard(title = "Auto-reconnect") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Reconnect after network changes")
                    Switch(checked = settings?.autoReconnect == true, onCheckedChange = { viewModel.setAutoReconnect(it) })
                }
            }
        }
        item {
            SectionCard(title = "Battery") {
                Text(DeviceGuide.instructions(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = {
                    runCatching { context.startActivity(DeviceGuide.requestIgnoreBatteryOptimizationsIntent(context)) }
                }) { Text("Open battery settings") }
            }
        }
    }
}

// ===========================================================================
// DNS settings
// ===========================================================================
@Composable
fun DnsScreen(viewModel: DnsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsState()
    val ping by viewModel.pingResult.collectAsState()
    var custom by remember { mutableStateOf("") }
    var customIp by remember { mutableStateOf("") }
    var nextDns by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Provider", style = MaterialTheme.typography.titleMedium) }
        items(viewModel.providers) { provider ->
            SectionCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = settings?.providerId == provider.id, onClick = { viewModel.setProvider(provider.id) })
                    Column(Modifier.weight(1f)) {
                        Text(provider.displayName, fontWeight = FontWeight.Medium)
                        Text(provider.dohUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    val p = ping[provider.id]
                    TextButton(onClick = { viewModel.testProvider(provider) }) {
                        Text(if (ping.containsKey(provider.id)) (p?.let { "${it}ms" } ?: "fail") else "Test")
                    }
                }
            }
        }
        item {
            SectionCard(title = "Transport") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DnsProtocol.entries.forEach { proto ->
                        FilterChip(selected = settings?.protocol == proto, onClick = { viewModel.setProtocol(proto) }, label = { Text(proto.name) })
                    }
                }
            }
        }
        item {
            SectionCard(title = "NextDNS") {
                OutlinedTextField(value = nextDns, onValueChange = { nextDns = it }, label = { Text("Config ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Button(onClick = { viewModel.setNextDns(nextDns); viewModel.setProvider("nextdns") }) { Text("Use NextDNS") }
            }
        }
        item {
            SectionCard(title = "Custom DoH") {
                OutlinedTextField(value = custom, onValueChange = { custom = it }, label = { Text("DoH URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = customIp, onValueChange = { customIp = it }, label = { Text("Bootstrap IP(s)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Button(onClick = { viewModel.setCustom(custom, customIp); viewModel.setProvider("custom") }) { Text("Use custom") }
            }
        }
    }
}

// ===========================================================================
// Blocklists
// ===========================================================================
@Composable
fun BlocklistsScreen(viewModel: BlocklistsViewModel = hiltViewModel()) {
    val lists by viewModel.lists.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Button(onClick = { viewModel.updateNow() }, modifier = Modifier.fillMaxWidth()) { Text("Update now") }
        }
        items(lists) { list ->
            SectionCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(list.name, fontWeight = FontWeight.Medium)
                        Text(
                            "${list.domainCount} domains" + if (list.lastUpdated > 0)
                                " · updated ${formatDate(list.lastUpdated)}" else " · not downloaded",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = list.enabled, onCheckedChange = { viewModel.setEnabled(list.id, it) })
                }
            }
        }
    }
}

// ===========================================================================
// Statistics (Compose Canvas chart, no MPAndroidChart)
// ===========================================================================
@Composable
fun StatisticsScreen(viewModel: StatisticsViewModel = hiltViewModel()) {
    val daily by viewModel.daily.collectAsState()
    val top by viewModel.topBlocked.collectAsState()

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            SectionCard(title = "Blocked per day (last ${daily.size})") {
                BarChart(values = daily.reversed().map { it.queriesBlocked }, color = ShieldRed)
            }
        }
        item {
            val totalBlocked = daily.sumOf { it.queriesBlocked }
            val totalSaved = daily.sumOf { it.dataSavedKb }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Blocked", totalBlocked.toString(), ShieldRed, Modifier.weight(1f))
                StatTile("Data saved", "${totalSaved / 1024} MB", ShieldPrimary, Modifier.weight(1f))
            }
        }
        item { Text("Top blocked", style = MaterialTheme.typography.titleMedium) }
        items(top) { (domain, count) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(domain, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("$count", color = ShieldRed)
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    SectionCard(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BarChart(values: List<Long>, color: Color) {
    val max = (values.maxOrNull() ?: 1L).coerceAtLeast(1L)
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        if (values.isEmpty()) return@Canvas
        val gap = 3f
        val barWidth = (size.width - gap * (values.size - 1)) / values.size
        values.forEachIndexed { i, v ->
            val h = (v.toFloat() / max) * size.height
            val x = i * (barWidth + gap)
            drawRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(x, size.height - h),
                size = androidx.compose.ui.geometry.Size(barWidth, h),
            )
        }
    }
}

// ===========================================================================
// Logs (session only)
// ===========================================================================
@Composable
fun LogsScreen(viewModel: LogsViewModel = hiltViewModel()) {
    val events by viewModel.events.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val search by viewModel.search.collectAsState()

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = search, onValueChange = { viewModel.setSearch(it) },
            label = { Text("Search") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LogFilter.entries.forEach { f ->
                FilterChip(selected = filter == f, onClick = { viewModel.setFilter(f) }, label = { Text(f.name.lowercase().replaceFirstChar { it.uppercase() }) })
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { viewModel.clear() }) { Text("Clear") }
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(events) { e ->
                val color = when (e.result) {
                    1 -> ShieldRed; 0 -> ShieldPrimary; 2, 3 -> ShieldAmber; else -> ShieldBlue
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(color, CircleShape))
                    Spacer(Modifier.size(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.domain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(e.resolverUsed + (e.resolvedIp?.let { " · $it" } ?: ""), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (e.result == 0) TextButton(onClick = { viewModel.block(e.domain) }) { Text("Block") }
                    else TextButton(onClick = { viewModel.allow(e.domain) }) { Text("Allow") }
                }
            }
        }
    }
}

// ===========================================================================
// Chains
// ===========================================================================
@Composable
fun ChainsScreen(viewModel: ChainsViewModel = hiltViewModel()) {
    val chains by viewModel.chains.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (chains.isEmpty()) {
            item { Text("No redirect chains detected this session.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(chains) { chain ->
            SectionCard {
                val confidence = when (chain.confidence) { 2 -> "High"; 1 -> "Medium"; else -> "Low" }
                val confColor = when (chain.confidence) { 2 -> ShieldRed; 1 -> ShieldAmber; else -> ShieldBlue }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Redirect chain", fontWeight = FontWeight.Medium)
                    Text("$confidence confidence", color = confColor, style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.height(6.dp))
                chain.hops.forEachIndexed { i, hop ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.size(6.dp))
                        Column(Modifier.weight(1f)) {
                            Text(hop.domain, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                (hop.resolvedIp ?: "") + if (i > 0) "  +${hop.gapMs}ms" else "",
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (hop.riskScore > 0) RiskBadge(hop.riskScore)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Inferred from DNS timing. May not perfectly match the browser redirect path.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { viewModel.blockChain(chain.chainId) }) { Text("Block chain") }
                    OutlinedButton(onClick = { viewModel.whitelistDomains(chain.hops.map { it.domain }) }) { Text("Whitelist") }
                }
            }
        }
    }
}

// ===========================================================================
// Firewall (Full-VPN Mode only)
// ===========================================================================
@Composable
fun FirewallScreen(viewModel: FirewallViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsState()
    val apps by viewModel.apps.collectAsState()
    val search by viewModel.search.collectAsState()
    val locked = settings?.operatingMode != OperatingMode.FULL_VPN

    LaunchedEffect(locked) { if (!locked) viewModel.load() }

    if (locked) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Per-app firewall needs Full-VPN Mode", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "Light Mode only routes DNS, so it can't apply per-app rules. Switch to Full-VPN Mode in Protection.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Blocks an app's DNS resolution on the chosen network.", style = MaterialTheme.typography.bodySmall, color = ShieldAmber)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = search, onValueChange = { viewModel.setSearch(it) }, label = { Text("Search apps") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.fillMaxSize()) {
            items(viewModel.filtered()) { app ->
                SectionCard(Modifier.padding(vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).background(ShieldBlue.copy(alpha = 0.2f), CircleShape), contentAlignment = Alignment.Center) {
                            Text(app.label.take(1).uppercase(), color = ShieldBlue, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.size(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = app.rule.blockWifi, onClick = { viewModel.setRule(app, app.rule.copy(blockWifi = !app.rule.blockWifi)) }, label = { Text("WiFi") })
                        FilterChip(selected = app.rule.blockMobile, onClick = { viewModel.setRule(app, app.rule.copy(blockMobile = !app.rule.blockMobile)) }, label = { Text("Mobile") })
                        FilterChip(selected = app.rule.blockRoaming, onClick = { viewModel.setRule(app, app.rule.copy(blockRoaming = !app.rule.blockRoaming)) }, label = { Text("Roaming") })
                    }
                }
            }
        }
    }
}

// ===========================================================================
// Whitelist
// ===========================================================================
@Composable
fun WhitelistScreen(viewModel: WhitelistViewModel = hiltViewModel()) {
    val entries by viewModel.entries.collectAsState()
    var domain by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf<Long?>(null) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(value = domain, onValueChange = { domain = it }, label = { Text("Domain") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val opts = listOf<Pair<String, Long?>>("30m" to 30L*60*1000, "1h" to 60L*60*1000, "24h" to 24L*60*60*1000, "Forever" to null)
            opts.forEach { (label, ms) ->
                FilterChip(selected = duration == ms, onClick = { duration = ms }, label = { Text(label) })
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = { if (domain.isNotBlank()) { viewModel.add(domain.trim(), duration); domain = "" } }, modifier = Modifier.fillMaxWidth()) { Text("Add to whitelist") }
        Spacer(Modifier.height(12.dp))
        LazyColumn(Modifier.fillMaxSize()) {
            items(entries) { e ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(e.domain)
                        Text(e.expiresAt?.let { "until ${formatDate(it)}" } ?: "forever", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { viewModel.remove(e.id) }) { Text("Remove") }
                }
                Divider(color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

// ===========================================================================
// Settings
// ===========================================================================
@Composable
fun SettingsScreen(onNavigate: (Dest) -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            SectionCard(title = "Behaviour") {
                ToggleRow("Auto-start on boot", settings?.autoStart == true) { viewModel.setAutoStart(it) }
                ToggleRow("Auto-reconnect", settings?.autoReconnect == true) { viewModel.setAutoReconnect(it) }
                ToggleRow("Kill switch", settings?.killSwitch == true) { viewModel.setKillSwitch(it) }
                ToggleRow("uBlock Origin confirmed", settings?.ublockConfirmed == true) { viewModel.setUblockConfirmed(it) }
            }
        }
        item {
            SectionCard(title = "Configuration") {
                NavRow("Protection & mode") { onNavigate(Dest.Protection) }
                NavRow("DNS provider") { onNavigate(Dest.Dns) }
                NavRow("Blocklists") { onNavigate(Dest.Blocklists) }
                NavRow("Per-app firewall") { onNavigate(Dest.Firewall) }
                NavRow("Whitelist") { onNavigate(Dest.Whitelist) }
                NavRow("About") { onNavigate(Dest.About) }
            }
        }
        item {
            SectionCard(title = "Backup") {
                Button(onClick = {
                    scope.launch {
                        val json = viewModel.exportJson()
                        runCatching {
                            val share = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(android.content.Intent.EXTRA_TEXT, json)
                            }
                            context.startActivity(android.content.Intent.createChooser(share, "Export settings"))
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Export settings as JSON") }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun NavRow(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = MaterialTheme.colorScheme.onSurface)
            Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ===========================================================================
// About
// ===========================================================================
@Composable
fun AboutScreen() {
    var showEdu by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SectionCard {
                Text("ShieldDNS", style = MaterialTheme.typography.headlineMedium, color = ShieldPrimary)
                Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodyMedium)
                Text("Built ${formatDate(BuildConfig.BUILD_TIMESTAMP)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            SectionCard {
                Text(
                    "On-device DNS firewall. No Play Services, no Firebase, no analytics, no telemetry. " +
                        "The only network traffic is encrypted DNS and optional blocklist downloads. " +
                        "DNS query logs and browsing history are never stored.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        item {
            Button(onClick = { showEdu = true }, modifier = Modifier.fillMaxWidth()) { Text("How protection works") }
        }
        item {
            SectionCard(title = "Keeping it running") {
                Text(DeviceGuide.instructions(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (showEdu) RedirectEducationDialog(onDismiss = { showEdu = false })
}

private fun formatDate(epochMs: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(epochMs))
