package com.sridhar.shielddns.service

import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.ServiceCompat
import com.sridhar.shielddns.core.dns.DnsCache
import com.sridhar.shielddns.core.dns.DnsResolutionEngine
import com.sridhar.shielddns.core.dns.UpstreamResolver
import com.sridhar.shielddns.core.firewall.FirewallEnforcer
import com.sridhar.shielddns.core.redirectchain.BurstDetector
import com.sridhar.shielddns.core.redirectchain.ChainDetector
import com.sridhar.shielddns.core.redirectchain.RedirectChain
import com.sridhar.shielddns.core.buffer.RollingDnsBuffer
import com.sridhar.shielddns.core.buffer.SeenBeforeCache
import com.sridhar.shielddns.core.matcher.DomainMatcher
import com.sridhar.shielddns.core.vpn.CpuMonitor
import com.sridhar.shielddns.core.vpn.PacketUtils
import com.sridhar.shielddns.core.vpn.SocketProtector
import com.sridhar.shielddns.data.repository.BlacklistRepository
import com.sridhar.shielddns.data.repository.BlocklistRepository
import com.sridhar.shielddns.data.repository.FirewallRepository
import com.sridhar.shielddns.data.repository.SettingsRepository
import com.sridhar.shielddns.data.repository.StatisticsCollector
import com.sridhar.shielddns.data.repository.StatisticsRepository
import com.sridhar.shielddns.data.repository.WhitelistRepository
import com.sridhar.shielddns.domain.model.DnsProtocol
import com.sridhar.shielddns.domain.model.DnsProvider
import com.sridhar.shielddns.domain.model.FirewallRule
import com.sridhar.shielddns.domain.model.OperatingMode
import com.sridhar.shielddns.domain.model.ShieldLevel
import com.sridhar.shielddns.service.aidl.ChainHopParcel
import com.sridhar.shielddns.service.aidl.DnsEventParcel
import com.sridhar.shielddns.service.aidl.FirewallRuleParcel
import com.sridhar.shielddns.service.aidl.IShieldVpnService
import com.sridhar.shielddns.service.aidl.RealtimeStats
import com.sridhar.shielddns.service.aidl.RedirectChainParcel
import com.sridhar.shielddns.service.aidl.VpnState
import com.sridhar.shielddns.util.Constants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineDispatcher
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject

/**
 * The core foreground VpnService. Runs in the isolated `:vpn` process.
 *
 * Design (see README for the honest scope notes):
 *  * Both Light and Full-VPN modes route ONLY the virtual DNS addresses through
 *    the TUN, so non-DNS traffic uses the normal network untouched — this is the
 *    battery-efficient, correct way to do on-device DNS filtering. Full-VPN Mode
 *    additionally enables the per-app firewall (enforced at the DNS layer: a
 *    blocked app's DNS resolution is denied on the blocked transport) and the
 *    CPU/battery watchdog.
 *  * Our own package is added to the VPN's disallowed apps so resolver (DoH/DoT)
 *    traffic never loops back into the tunnel.
 *  * START_STICKY + persisted enabled-state give crash/boot recovery.
 */
@AndroidEntryPoint
class ShieldVpnService : VpnService(), SocketProtector {

    @Inject lateinit var matcher: DomainMatcher
    @Inject lateinit var buffer: RollingDnsBuffer
    @Inject lateinit var seenCache: SeenBeforeCache
    @Inject lateinit var scorer: com.sridhar.shielddns.core.reputation.ReputationScorer
    @Inject lateinit var stats: StatisticsCollector
    @Inject lateinit var blocklistRepo: BlocklistRepository
    @Inject lateinit var whitelistRepo: WhitelistRepository
    @Inject lateinit var blacklistRepo: BlacklistRepository
    @Inject lateinit var firewallRepo: FirewallRepository
    @Inject lateinit var settingsRepo: SettingsRepository
    @Inject lateinit var statsRepo: StatisticsRepository
    @Inject lateinit var workScheduler: com.sridhar.shielddns.worker.WorkScheduler

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // Bounded pool for concurrent DNS resolution so one slow upstream query never
    // blocks the TUN read loop (the cause of "extremely slow" internet).
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val dnsDispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(32)
    // Serialises writes back to the single TUN file descriptor.
    private val tunWriteLock = Any()
    private var foregroundStarted = false
    private lateinit var notifications: NotificationHelper
    private val cpuMonitor = CpuMonitor()

    private lateinit var engine: DnsResolutionEngine
    private val chainDetector = ChainDetector()
    private val burstDetector = BurstDetector()
    private val dnsCache = DnsCache()

    private var tun: ParcelFileDescriptor? = null
    private var packetJob: Job? = null
    private var maintenanceJob: Job? = null
    private val reconnectBackoff = longArrayOf(1_000, 2_000, 4_000, 8_000, 30_000)
    private var reconnectAttempt = 0

    @Volatile private var mode: OperatingMode = OperatingMode.LIGHT
    @Volatile private var level: ShieldLevel = ShieldLevel.NORMAL
    @Volatile private var killSwitch = false
    @Volatile private var providerName = ""
    @Volatile private var statusCode = VpnState.STOPPED
    @Volatile private var errorMessage: String? = null
    @Volatile private var cpuLoadCode = 0

    private val activeNetwork = AtomicReference<Network?>(null)
    private val firewallRules = ConcurrentHashMap<Int, FirewallRule>()
    private var primaryResolver: UpstreamResolver? = null
    private var secondaryResolver: UpstreamResolver? = null

    private val cm by lazy { getSystemService(ConnectivityManager::class.java) }

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onCreate() {
        super.onCreate()
        notifications = NotificationHelper(this)
        notifications.createChannels()
        engine = DnsResolutionEngine(
            matcher, buffer, seenCache, scorer, dnsCache, chainDetector, burstDetector, stats
        ).apply {
            callbacks = engineCallbacks
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            Constants.ACTION_STOP_VPN -> { stopEverything(); return START_NOT_STICKY }
            Constants.ACTION_RESTART_VPN -> { ensureForeground(); scope.launch { restart() } }
            Constants.ACTION_RELOAD_BLOCKLISTS -> { scope.launch { reloadIndex() } }
            Constants.ACTION_PAUSE_1H -> { pauseFor(60L * 60L * 1000L) }
            Constants.ACTION_NOTIF_BLOCK -> {
                intent.getStringExtra(Constants.EXTRA_DOMAIN)?.let { matcher.blockDomain(it) }
            }
            Constants.ACTION_NOTIF_ALLOW_ONCE -> {
                intent.getStringExtra(Constants.EXTRA_DOMAIN)?.let {
                    matcher.whitelist(it, System.currentTimeMillis() + 60L * 60L * 1000L)
                }
            }
            // Default + null-intent (START_STICKY redelivery / boot): start the VPN.
            else -> { ensureForeground(); scope.launch { startVpn() } }
        }
        return START_STICKY
    }

    /**
     * Promote to a foreground service IMMEDIATELY and synchronously. This MUST run
     * before any slow work (settings load, Trie build) — otherwise the system's
     * 5-second startForeground deadline elapses and the :vpn process is killed
     * with ForegroundServiceDidNotStartInTimeException. This was the root cause of
     * the observed "PROCESS STARTED → PROCESS ENDED".
     */
    private fun ensureForeground() {
        if (foregroundStarted) return
        val notification = notifications.buildProtectionNotification(0)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                // Android 14+: a specialUse FGS must declare its type at start.
                ServiceCompat.startForeground(
                    this, Constants.NOTIF_ID_PROTECTION, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                // API 26–33: the specialUse type constant doesn't exist; the plain
                // 2-arg startForeground is correct.
                @Suppress("DEPRECATION")
                startForeground(Constants.NOTIF_ID_PROTECTION, notification)
            }
            foregroundStarted = true
            Log.i(TAG, "Foreground service started")
        }.onFailure { Log.e(TAG, "startForeground failed", it) }
    }

    override fun onBind(intent: Intent?): IBinder? {
        // The system binds with the VpnService action; our UI binds with the
        // AIDL action. Return the AIDL binder for the latter, super for the former.
        return if (intent != null && SERVICE_INTERFACE == intent.action) {
            super.onBind(intent)
        } else {
            binder
        }
    }

    // --- Lifecycle ------------------------------------------------------------

    private suspend fun startVpn() {
        if (statusCode == VpnState.RUNNING || statusCode == VpnState.CONNECTING) return
        statusCode = VpnState.CONNECTING
        errorMessage = null
        Log.i(TAG, "Starting VPN")
        try {
            // Foreground was already started synchronously in onStartCommand.
            captureActiveNetwork()
            registerNetworkCallback()
            loadSettings()
            loadEngineState()
            establishTunnel()
            settingsRepo.setVpnEnabled(true)
            statusCode = VpnState.RUNNING
            reconnectAttempt = 0
            notifications.updateProtection(stats.blockedTodayCount())
            startMaintenance()
            maybeShowModeNotices()
            Log.i(TAG, "VPN started (mode=$mode level=$level provider=$providerName)")
        } catch (e: Exception) {
            errorMessage = e.message
            statusCode = VpnState.ERROR
            Log.e(TAG, "VPN start failed", e)
            scheduleReconnect()
        }
    }

    private suspend fun loadSettings() {
        val s = settingsRepo.snapshot()
        mode = s.operatingMode
        level = s.shieldLevel
        killSwitch = s.killSwitch
        engine.level = level
        buffer.retentionNanos = s.bufferRetentionSeconds.toLong() * 1_000_000_000L
        // Resolve provider config.
        val provider = resolveProvider(s.providerId, s.nextDnsConfig, s.customDohUrl, s.customIp)
        providerName = provider.displayName
        val secondary = secondaryFor(provider)
        val net = activeNetwork.get()
        // Pass `this` as the SocketProtector so all upstream sockets are kept out
        // of our own tunnel via VpnService.protect().
        primaryResolver = UpstreamResolver(provider, s.protocol, net, this)
        secondaryResolver = UpstreamResolver(secondary, DnsProtocol.DOH, net, this)
        engine.setResolvers(primaryResolver!!, secondaryResolver)
        // Firewall rules.
        firewallRules.clear()
        firewallRules.putAll(firewallRepo.rulesByUid())
    }

    private fun resolveProvider(id: String, nextDns: String, customUrl: String, customIp: String): DnsProvider =
        when (id) {
            DnsProvider.ID_NEXTDNS -> DnsProvider.nextDns(nextDns)
            DnsProvider.ID_CUSTOM -> DnsProvider.custom(customUrl, customIp)
            else -> DnsProvider.builtinById(id) ?: DnsProvider.builtinById(DnsProvider.DEFAULT_ID)!!
        }

    private fun secondaryFor(primary: DnsProvider): DnsProvider {
        val fallbackId = if (primary.id == DnsProvider.ID_QUAD9) DnsProvider.ID_CLOUDFLARE else DnsProvider.ID_QUAD9
        return DnsProvider.builtinById(fallbackId)!!
    }

    private suspend fun loadEngineState() {
        // Index (Trie + Bloom): load from disk or build from Room.
        val needsDownload = blocklistRepo.seedBuiltinsIfNeeded()
        val (trie, bloom) = blocklistRepo.ensureIndex()
        matcher.setStaticIndex(trie, bloom)
        // Whitelist + blacklist.
        matcher.loadWhitelist(whitelistRepo.activeEntries())
        blacklistRepo.all().forEach { matcher.blockDomain(it.domain) }
        // Frequency popularity cache.
        seenCache.load(File(filesDir, Constants.FILE_FREQUENCY))
        // Pre-warm DNS cache with common allow decisions.
        dnsCache.prewarmAllow(PREWARM_DOMAINS)

        // If bundled assets were missing and/or enabled lists have < 1000 domains,
        // trigger an immediate download so blocking coverage reaches acceptable levels
        // without waiting for the 24-hour periodic job.
        if (needsDownload || blocklistRepo.totalEnabledDomainCount() < 1_000L) {
            Log.w(TAG, "Blocklist domain count is critically low — triggering immediate download")
            workScheduler.runFirstLaunchDownload()
        }
    }

    private fun establishTunnel() {
        closeTun()
        val builder = Builder()
            .setSession("ShieldDNS")
            .setMtu(Constants.TUN_MTU)
            .addAddress(Constants.TUN_IPV4_ADDRESS, Constants.TUN_IPV4_PREFIX)
            .addDnsServer(Constants.VIRTUAL_DNS_IPV4)
            // Route only the virtual DNS so only DNS enters the tunnel.
            .addRoute(Constants.VIRTUAL_DNS_IPV4, 32)
        runCatching {
            builder.addAddress(Constants.TUN_IPV6_ADDRESS, Constants.TUN_IPV6_PREFIX)
                .addDnsServer(Constants.VIRTUAL_DNS_IPV6)
                .addRoute(Constants.VIRTUAL_DNS_IPV6, 128)
        }
        // Never route our own resolver traffic back into the tunnel.
        runCatching { builder.addDisallowedApplication(packageName) }
        if (killSwitch && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Best-effort: keeps the fd blocking so DNS can't leak while we are the
            // active VPN. True OS lockdown ("Block connections without VPN") is a
            // system setting the UI deep-links the user to.
            runCatching { builder.setBlocking(true) }
        }
        builder.setUnderlyingNetworks(activeNetwork.get()?.let { arrayOf(it) })
        Log.i(TAG, "Establishing TUN: dns=${Constants.VIRTUAL_DNS_IPV4} route=DNS-only underlying=${activeNetwork.get()}")
        val pfd = builder.establish() ?: throw IllegalStateException("VPN establish() returned null")
        tun = pfd
        startPacketLoop(pfd)
        if (killSwitch) notifications.showKillSwitchActive()
        Log.i(TAG, "TUN established")
    }

    // --- Packet loop ----------------------------------------------------------

    private fun startPacketLoop(pfd: ParcelFileDescriptor) {
        packetJob?.cancel()
        packetJob = scope.launch {
            val input = FileInputStream(pfd.fileDescriptor)
            val output = FileOutputStream(pfd.fileDescriptor)
            val readBuf = ByteArray(Constants.TUN_MTU + 80)
            Log.i(TAG, "Packet loop started")
            try {
                while (isActive) {
                    val n = try { input.read(readBuf) } catch (_: Exception) { -1 }
                    if (n <= 0) {
                        if (n < 0) break
                        continue
                    }
                    // Copy the packet so the read buffer can be reused immediately
                    // while resolution happens on a worker coroutine.
                    val packet = readBuf.copyOf(n)
                    val datagram = PacketUtils.parseUdp(packet, n) ?: continue
                    if (datagram.dstPort != Constants.DNS_PORT) continue

                    // Resolve concurrently: never block the read loop on upstream I/O.
                    launch(dnsDispatcher) { handleDnsPacket(output, datagram) }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Packet loop ended: ${e.javaClass.simpleName}")
            } finally {
                runCatching { input.close() }
                runCatching { output.close() }
                Log.i(TAG, "Packet loop stopped")
            }
        }
    }

    private fun handleDnsPacket(output: FileOutputStream, datagram: PacketUtils.UdpDatagram) {
        try {
            // Per-app firewall (Full-VPN Mode only) — UID lookup is relatively
            // expensive, so only attempt it when a rule could apply.
            if (mode == OperatingMode.FULL_VPN && firewallRules.isNotEmpty()) {
                val appUid = lookupUid(datagram)
                if (isFirewallBlocked(appUid)) {
                    val nx = com.sridhar.shielddns.core.dns.DnsMessage
                        .buildSyntheticResponse(datagram.payload, Constants.RCODE_NXDOMAIN)
                    writeResponse(output, datagram, nx)
                    return
                }
                val response = engine.handle(datagram.payload, appUid)
                writeResponse(output, datagram, response)
            } else {
                val response = engine.handle(datagram.payload, null)
                writeResponse(output, datagram, response)
            }
        } catch (e: Exception) {
            Log.e(TAG, "DNS handling error", e)
            // Never leave the app hanging — synthesise SERVFAIL so it can retry.
            runCatching {
                val sf = com.sridhar.shielddns.core.dns.DnsMessage
                    .buildSyntheticResponse(datagram.payload, Constants.RCODE_SERVFAIL)
                writeResponse(output, datagram, sf)
            }
        }
    }

    private fun writeResponse(output: FileOutputStream, request: PacketUtils.UdpDatagram, dnsResponse: ByteArray) {
        val packet = PacketUtils.buildUdpResponse(request, dnsResponse)
        // Concurrent workers share one TUN fd — serialise writes.
        synchronized(tunWriteLock) {
            runCatching { output.write(packet); output.flush() }
                .onFailure { Log.w(TAG, "TUN write failed: ${it.javaClass.simpleName}") }
        }
    }

    /** Resolve the owning app uid for a captured datagram (API 29+). */
    private fun lookupUid(d: PacketUtils.UdpDatagram): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return try {
            val local = InetSocketAddress(java.net.InetAddress.getByAddress(d.srcIp), d.srcPort)
            val remote = InetSocketAddress(java.net.InetAddress.getByAddress(d.dstIp), d.dstPort)
            val uid = cm.getConnectionOwnerUid(PacketUtils.PROTO_UDP, local, remote)
            if (uid == -1) null else uid
        } catch (_: Exception) {
            null
        }
    }

    private fun isFirewallBlocked(uid: Int?): Boolean {
        if (uid == null) return false
        val rule = firewallRules[uid] ?: return false
        return FirewallEnforcer.shouldBlock(rule, currentTransport(), isRoaming())
    }

    private fun currentTransport(): FirewallEnforcer.Transport {
        val caps = cm.getNetworkCapabilities(activeNetwork.get() ?: cm.activeNetwork)
            ?: return FirewallEnforcer.Transport.OTHER
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> FirewallEnforcer.Transport.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> FirewallEnforcer.Transport.CELLULAR
            else -> FirewallEnforcer.Transport.OTHER
        }
    }

    private fun isRoaming(): Boolean {
        val caps = cm.getNetworkCapabilities(activeNetwork.get() ?: cm.activeNetwork) ?: return false
        return !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING)
    }

    // --- Network monitoring + reconnect --------------------------------------

    /** Bootstrap the underlying network before the tunnel is up (cm.activeNetwork
     *  is still the physical network at this point). The NOT_VPN callback keeps it
     *  correct afterwards. */
    private fun captureActiveNetwork() {
        activeNetwork.set(cm.activeNetwork)
    }

    private fun registerNetworkCallback() {
        if (networkCallback != null) return
        // CRITICAL: only track NON-VPN networks. Without NET_CAPABILITY_NOT_VPN the
        // callback fires for our own VPN network once it comes up; binding the
        // resolver sockets to that network sends DoH/DoT traffic back into the TUN
        // (which only handles port 53) — a routing loop that kills all DNS and
        // makes the internet appear dead.
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val prev = activeNetwork.getAndSet(network)
                val networkChanged = prev != network
                Log.i(TAG, "Underlying network available: $network (changed=$networkChanged)")
                if (networkChanged) {
                    // New physical network — update socket bindings.
                    primaryResolver?.updateNetwork(network)
                    secondaryResolver?.updateNetwork(network)
                }
                runCatching { setUnderlyingNetworks(arrayOf(network)) }
                if (statusCode != VpnState.RUNNING && tun != null) scope.launch { reconnect() }
            }
            override fun onLost(network: Network) {
                if (network == activeNetwork.get()) {
                    Log.w(TAG, "Underlying network lost: $network")
                    activeNetwork.set(null)
                    statusCode = VpnState.RECONNECTING
                    scope.launch { reconnect() }
                }
            }
            override fun onLinkPropertiesChanged(network: Network, lp: LinkProperties) {
                // Only propagate if this is a DIFFERENT network handle. Firing on
                // every link-property event (DHCP renewal, RSSI updates, etc.) was
                // destroying the DoH connection pool and causing cold-start TLS on
                // every minor network fluctuation.
                if (network != activeNetwork.get()) {
                    activeNetwork.set(network)
                    primaryResolver?.updateNetwork(network)
                    secondaryResolver?.updateNetwork(network)
                }
            }
        }
        networkCallback = cb
        runCatching { cm.registerNetworkCallback(request, cb) }
    }

    private suspend fun reconnect() {
        try {
            // Do NOT read cm.activeNetwork here — once the VPN is up it returns the
            // VPN network. The NOT_VPN callback already holds the correct underlying
            // network in activeNetwork.
            establishTunnel()
            statusCode = VpnState.RUNNING
            reconnectAttempt = 0
        } catch (e: Exception) {
            errorMessage = e.message
            scheduleReconnect()
        }
    }

    private fun scheduleReconnect() {
        val delayMs = reconnectBackoff[reconnectAttempt.coerceAtMost(reconnectBackoff.size - 1)]
        reconnectAttempt++
        statusCode = VpnState.RECONNECTING
        scope.launch {
            delay(delayMs)
            if (statusCode != VpnState.RUNNING) reconnect()
        }
    }

    /** Rebuild/reload the static index after a blocklist update — no tunnel drop. */
    private suspend fun reloadIndex() {
        val (trie, bloom) = blocklistRepo.ensureIndex()
        matcher.setStaticIndex(trie, bloom)
    }

    private suspend fun restart() {
        closeTun()
        delay(150)
        loadSettings()
        establishTunnel()
        statusCode = VpnState.RUNNING
    }

    // --- Maintenance loop (stats flush, frequency save, cpu, decay) -----------

    private fun startMaintenance() {
        maintenanceJob?.cancel()
        maintenanceJob = scope.launch {
            var lastFreqSave = System.currentTimeMillis()
            var lastStatsFlush = System.currentTimeMillis()
            while (isActive) {
                delay(5_000)
                val now = System.currentTimeMillis()
                // Engine housekeeping.
                engine.prune()
                seenCache.rotateIfDue(now)
                // Stats flush every 60s.
                if (now - lastStatsFlush >= Constants.STATS_FLUSH_INTERVAL_MS) {
                    runCatching { statsRepo.flush() }
                    lastStatsFlush = now
                    notifications.updateProtection(stats.blockedTodayCount())
                }
                // Frequency cache save every 15 min.
                if (now - lastFreqSave >= Constants.FREQUENCY_SAVE_INTERVAL_MS) {
                    runCatching { seenCache.save(File(filesDir, Constants.FILE_FREQUENCY)) }
                    lastFreqSave = now
                }
                // CPU watchdog (Full-VPN Mode).
                if (mode == OperatingMode.FULL_VPN) {
                    val load = cpuMonitor.sample(now)
                    cpuLoadCode = cpuMonitor.loadCode(load)
                    if (cpuMonitor.sustainedHigh(now)) {
                        notifications.showBatteryWarning()
                    }
                }
            }
        }
    }

    private fun maybeShowModeNotices() {
        if (mode == OperatingMode.FULL_VPN) notifications.showBatteryWarning()
        if (level == ShieldLevel.NUCLEAR && seenCache.isEmpty()) {
            notifications.showLearning()
            scope.launch {
                delay(30L * 60L * 1000L)
                notifications.cancelLearning()
            }
        }
    }

    private fun pauseFor(durationMs: Long) {
        engine.paused = true
        statusCode = VpnState.PAUSED
        scope.launch {
            settingsRepo.setPausedUntil(System.currentTimeMillis() + durationMs)
            delay(durationMs)
            engine.paused = false
            if (tun != null) statusCode = VpnState.RUNNING
            settingsRepo.setPausedUntil(0)
        }
    }

    private fun stopEverything() {
        scope.launch {
            runCatching { statsRepo.flush() }
            runCatching { seenCache.save(File(filesDir, Constants.FILE_FREQUENCY)) }
            settingsRepo.setVpnEnabled(false)
        }
        closeTun()
        packetJob?.cancel()
        maintenanceJob?.cancel()
        networkCallback?.let { runCatching { cm.unregisterNetworkCallback(it) } }
        networkCallback = null
        // Release resolver resources (DoT socket, UDP socket, OkHttp pool).
        runCatching { primaryResolver?.close() }
        runCatching { secondaryResolver?.close() }
        primaryResolver = null
        secondaryResolver = null
        statusCode = VpnState.STOPPED
        foregroundStarted = false
        Log.i(TAG, "VPN stopped")
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun closeTun() {
        packetJob?.cancel()
        runCatching { tun?.close() }
        tun = null
    }

    override fun onDestroy() {
        runCatching { seenCache.save(File(filesDir, Constants.FILE_FREQUENCY)) }
        scope.cancel()
        super.onDestroy()
    }

    override fun onRevoke() {
        // The user (or another VPN app) revoked our permission.
        scope.launch { settingsRepo.setVpnEnabled(false) }
        stopEverything()
        super.onRevoke()
    }

    // --- Engine callbacks → notifications -------------------------------------

    private val engineCallbacks = object : DnsResolutionEngine.Callbacks {
        override fun onQuarantine(domain: String, score: Int, appUid: Int?) {
            val label = appUid?.let { uidLabel(it) } ?: "an app"
            notifications.showThreat(domain, score, label, appUid)
        }
        override fun onAutoBlocked(domain: String, score: Int) { /* counted in stats */ }
        override fun onChainDetected(chain: RedirectChain) { /* surfaced in UI via AIDL */ }
    }

    private fun uidLabel(uid: Int): String {
        return try {
            val pkgs = packageManager.getPackagesForUid(uid)
            val first = pkgs?.firstOrNull() ?: return "uid $uid"
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(first, 0)
            ).toString()
        } catch (_: Exception) { "uid $uid" }
    }

    // --- AIDL binder ----------------------------------------------------------

    private val binder = object : IShieldVpnService.Stub() {
        override fun getVpnState(): VpnState = VpnState(
            status = statusCode, mode = mode.id, level = level.id,
            killSwitch = killSwitch, providerName = providerName,
            cpuLoad = cpuLoadCode, errorMessage = errorMessage
        )

        override fun getRealtimeStats(): RealtimeStats = RealtimeStats(
            blockedToday = stats.blockedTodayCount(),
            totalQueries = stats.totalQueries(),
            avgLatencyMs = stats.avgLatencyMs(),
            activeChains = chainDetector.activeCount(),
            bufferSize = buffer.size(),
        )

        override fun updateWhitelist(domain: String) {
            matcher.whitelist(domain)
            scope.launch { whitelistRepo.add(domain, null) }
        }

        override fun updateFirewallRule(uid: Int, rule: FirewallRuleParcel) {
            firewallRules[uid] = FirewallRule(
                rule.blockWifi, rule.blockMobile, rule.blockRoaming, rule.blockBackground
            )
        }

        override fun setProtectionLevel(levelId: Int) {
            level = ShieldLevel.fromId(levelId)
            engine.level = level
        }

        override fun blockDomain(domain: String) {
            matcher.blockDomain(domain)
            scope.launch { blacklistRepo.add(domain, "manual") }
        }

        override fun blockChain(chainId: String) {
            val domains = chainDetector.domainsForChain(chainId)
            matcher.blockDomains(domains)
            scope.launch { blacklistRepo.addAll(domains, "chain") }
        }

        override fun getRecentEvents(max: Int): MutableList<DnsEventParcel> =
            buffer.recent(max).map { it.toParcel() }.toMutableList()

        override fun getTimeline(windowSeconds: Int): MutableList<DnsEventParcel> =
            buffer.snapshot(windowSeconds.toLong() * 1_000_000_000L)
                .asReversed().map { it.toParcel() }.toMutableList()

        override fun getChains(): MutableList<RedirectChainParcel> =
            chainDetector.activeChains().map { it.toParcel() }.toMutableList()

        override fun clearBuffer() {
            buffer.clear()
            chainDetector.clear()
        }

        override fun blockDomains(domains: MutableList<String>) {
            matcher.blockDomains(domains)
            scope.launch { blacklistRepo.addAll(domains, "manual") }
        }
    }

    private fun com.sridhar.shielddns.core.buffer.DnsEvent.toParcel() = DnsEventParcel(
        timestampMs = System.currentTimeMillis() - (System.nanoTime() - timestampNanos) / 1_000_000,
        domain = domain, queryType = queryType, registrableDomain = registrableDomain,
        appUid = appUid ?: -1, resolverUsed = resolverUsed,
        result = result.ordinal, riskScore = riskScore, resolvedIp = resolvedIp, chainId = chainId,
    )

    private fun RedirectChain.toParcel() = RedirectChainParcel(
        chainId = chainId, confidence = confidence.ordinal,
        hops = hops.map { ChainHopParcel(it.domain, it.resolvedIp, it.riskScore, it.gapMs) },
    )

    companion object {
        private const val TAG = "ShieldDNS"

        // Top-N common domains pre-warmed as allow decisions at startup. A small
        // representative slice of the global most-popular domains.
        private val PREWARM_DOMAINS = listOf(
            "google.com", "www.google.com", "gstatic.com", "googleapis.com",
            "youtube.com", "youtubei.googleapis.com", "ytimg.com", "googlevideo.com",
            "facebook.com", "graph.facebook.com", "fbcdn.net", "instagram.com",
            "apple.com", "gateway.icloud.com", "mzstatic.com", "microsoft.com",
            "login.live.com", "outlook.office365.com", "amazon.com", "amazonaws.com",
            "cloudflare.com", "cloudfront.net", "akamaihd.net", "fastly.net",
            "github.com", "raw.githubusercontent.com", "wikipedia.org", "whatsapp.net",
            "netflix.com", "nflxvideo.net", "spotify.com", "scdn.co",
            "reddit.com", "redd.it", "x.com", "twimg.com", "linkedin.com", "licdn.com"
        )
    }
}
