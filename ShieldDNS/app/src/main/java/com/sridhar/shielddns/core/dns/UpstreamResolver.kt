package com.sridhar.shielddns.core.dns

import android.net.Network
import android.util.Log
import com.sridhar.shielddns.core.vpn.SocketProtector
import com.sridhar.shielddns.domain.model.DnsProtocol
import com.sridhar.shielddns.domain.model.DnsProvider
import com.sridhar.shielddns.util.Constants
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import javax.net.SocketFactory
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLParameters
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlin.concurrent.withLock

/**
 * Talks to a single upstream resolver over DoH (HTTP/2), plain UDP/53, or DoT
 * (TLS/853) — in that order by default.
 *
 * Key improvements over the original design:
 *
 * 1. **DoH connection-pool preservation** — the OkHttpClient is created ONCE and
 *    never rebuilt on network changes. A [MutableSocketFactory] wrapper delegates
 *    to the current network's factory; updating it on [updateNetwork] keeps all
 *    existing HTTP/2 connections alive and multiplexed, eliminating the cold-start
 *    TLS handshake on every network event.
 *
 * 2. **DoT connection pool** — a single persistent TLS socket is kept alive with
 *    an idle timeout. Subsequent DoT queries reuse the handshake, cutting per-query
 *    latency from ~300ms to ~30ms after warm-up.
 *
 * 3. **Plain UDP socket pool** — one reusable DatagramSocket (protected + bound)
 *    is kept open, avoiding repeated protect/bind overhead.
 *
 * 4. **Adaptive transport order** — default order is DoH → Plain UDP → DoT.
 *    Plain UDP is tried second because it is the fastest after DoH (no TLS) and
 *    avoids the 2s DoH timeout from cascading into DoT's new-TLS overhead.
 *
 * 5. **Reduced timeouts** — 1 500 ms per transport (down from 2 000 ms) cuts the
 *    worst-case stall from 6 s to 4.5 s.
 */
class UpstreamResolver(
    @Volatile private var provider: DnsProvider,
    @Volatile private var protocol: DnsProtocol,
    network: Network?,
    private val protector: SocketProtector? = null,
) {
    // Mutable wrapper so we never rebuild the OkHttpClient on network changes.
    private val mutableSocketFactory = MutableSocketFactory(network?.socketFactory, protector)

    @Volatile private var network: Network? = network

    // OkHttpClient is built ONCE and never recreated — the MutableSocketFactory
    // delegates to the current network transparently.
    private val client: OkHttpClient = buildClient()

    // DoT connection pool: one persistent TLS socket per provider host.
    private val dotLock = ReentrantLock()
    @Volatile private var dotSocket: SSLSocket? = null
    private var dotLastUsedMs: Long = 0L

    // Plain UDP pool: one reusable socket.
    private val udpLock = ReentrantLock()
    @Volatile private var udpSocket: DatagramSocket? = null

    fun update(provider: DnsProvider, protocol: DnsProtocol, network: Network?) {
        this.provider = provider
        this.protocol = protocol
        updateNetwork(network)
    }

    /**
     * Update the underlying network without destroying the HTTP/2 connection pool.
     * Only the socket factory delegate is updated — existing connections in the
     * OkHttp pool continue to work until they are naturally recycled.
     */
    fun updateNetwork(network: Network?) {
        this.network = network
        mutableSocketFactory.delegate = network?.socketFactory ?: SocketFactory.getDefault()
        // Invalidate DoT socket on network change (bound to old network).
        dotLock.withLock {
            runCatching { dotSocket?.close() }
            dotSocket = null
        }
        // Invalidate UDP socket on network change.
        udpLock.withLock {
            runCatching { udpSocket?.close() }
            udpSocket = null
        }
    }

    /**
     * Resolve a raw DNS query. Tries each transport in priority order, returning
     * the first successful response, or null if all fail.
     *
     * Default order: DoH → Plain UDP → DoT.
     * DoH is first (fast, multiplexed, encrypted). Plain UDP is second because it
     * is the lowest-latency fallback. DoT is last because a pool-miss requires a
     * new TLS handshake — expensive as a fallback.
     */
    fun resolve(query: ByteArray): ByteArray? {
        val order = when (protocol) {
            DnsProtocol.DOH   -> listOf(DnsProtocol.DOH, DnsProtocol.PLAIN, DnsProtocol.DOT)
            DnsProtocol.DOT   -> listOf(DnsProtocol.DOT, DnsProtocol.DOH,   DnsProtocol.PLAIN)
            DnsProtocol.PLAIN -> listOf(DnsProtocol.PLAIN, DnsProtocol.DOH, DnsProtocol.DOT)
        }
        for (p in order) {
            val result = when (p) {
                DnsProtocol.DOH   -> if (provider.supportsDoh   && provider.dohUrl.isNotEmpty())       resolveDoh(query)   else null
                DnsProtocol.DOT   -> if (provider.supportsDot   && provider.dotHost.isNotEmpty())      resolveDot(query)   else null
                DnsProtocol.PLAIN -> if (provider.supportsPlain && provider.bootstrapIps.isNotEmpty()) resolvePlain(query) else null
            }
            if (result != null) return result
        }
        Log.w(TAG, "All upstream transports failed for ${provider.displayName}")
        return null
    }

    // --- DoH (HTTP/2, persistent connection pool) ----------------------------

    private fun resolveDoh(query: ByteArray): ByteArray? {
        return try {
            val body = query.toRequestBody(DNS_MESSAGE)
            val request = Request.Builder()
                .url(provider.dohUrl)
                .header("Accept", "application/dns-message")
                .post(body)
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "DoH ${provider.displayName} HTTP ${resp.code}")
                    return null
                }
                resp.body?.bytes()
            }
        } catch (e: Exception) {
            Log.w(TAG, "DoH ${provider.displayName} failed: ${e.javaClass.simpleName} ${e.message}")
            null
        }
    }

    // --- DoT (persistent pooled TLS socket) ----------------------------------

    private fun resolveDot(query: ByteArray): ByteArray? {
        // Try to reuse the pooled socket.
        val pooled = acquireDotSocket()
        if (pooled != null) {
            val result = sendDotQuery(pooled, query)
            if (result != null) {
                releaseDotSocket(pooled)
                return result
            }
            // Socket broken — discard and fall through to create a new one.
            runCatching { pooled.close() }
            dotLock.withLock { dotSocket = null }
        }

        // Open a fresh connection.
        val fresh = createDotSocket() ?: return null
        val result = sendDotQuery(fresh, query)
        if (result != null) {
            releaseDotSocket(fresh)
        } else {
            runCatching { fresh.close() }
        }
        return result
    }

    private fun acquireDotSocket(): SSLSocket? = dotLock.withLock {
        val s = dotSocket ?: return@withLock null
        val idleMs = System.currentTimeMillis() - dotLastUsedMs
        if (idleMs > DOT_IDLE_TIMEOUT_MS || s.isClosed) {
            runCatching { s.close() }
            dotSocket = null
            return@withLock null
        }
        dotSocket = null // taken
        s
    }

    private fun releaseDotSocket(s: SSLSocket) = dotLock.withLock {
        if (!s.isClosed) {
            dotSocket = s
            dotLastUsedMs = System.currentTimeMillis()
        }
    }

    private fun createDotSocket(): SSLSocket? {
        return try {
            val ip = provider.bootstrapIps.firstOrNull() ?: return null
            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            val base: Socket = network?.socketFactory?.createSocket() ?: Socket()
            protector?.protect(base)
            base.connect(
                InetSocketAddress(InetAddress.getByName(ip), Constants.DOT_PORT),
                Constants.UPSTREAM_TIMEOUT_MS.toInt()
            )
            base.soTimeout = Constants.UPSTREAM_TIMEOUT_MS.toInt()
            val ssl = factory.createSocket(base, provider.dotHost, Constants.DOT_PORT, true) as SSLSocket
            ssl.sslParameters = (ssl.sslParameters as SSLParameters).apply {
                serverNames = listOf(SNIHostName(provider.dotHost))
            }
            ssl.startHandshake()
            val verifier = HttpsURLConnection.getDefaultHostnameVerifier()
            if (!verifier.verify(provider.dotHost, ssl.session)) {
                Log.w(TAG, "DoT hostname verification failed for ${provider.dotHost}")
                runCatching { ssl.close() }
                return null
            }
            ssl
        } catch (e: Exception) {
            Log.w(TAG, "DoT ${provider.displayName} connect failed: ${e.javaClass.simpleName} ${e.message}")
            null
        }
    }

    private fun sendDotQuery(ssl: SSLSocket, query: ByteArray): ByteArray? {
        return try {
            val out = DataOutputStream(ssl.outputStream)
            out.writeShort(query.size)
            out.write(query)
            out.flush()
            val inp = DataInputStream(ssl.inputStream)
            val len = inp.readUnsignedShort()
            if (len <= 0 || len > 65535) return null
            val response = ByteArray(len)
            inp.readFully(response)
            response
        } catch (e: Exception) {
            Log.w(TAG, "DoT ${provider.displayName} query failed: ${e.javaClass.simpleName}")
            null
        }
    }

    // --- Plain UDP (pooled socket) -------------------------------------------

    private fun resolvePlain(query: ByteArray): ByteArray? {
        val socket = acquireUdpSocket() ?: return null
        return try {
            val ip = provider.bootstrapIps.firstOrNull() ?: return null
            val addr = InetAddress.getByName(ip)
            socket.send(DatagramPacket(query, query.size, addr, Constants.DNS_PORT))
            val buf = ByteArray(4096)
            val packet = DatagramPacket(buf, buf.size)
            socket.receive(packet)
            val result = buf.copyOf(packet.length)
            releaseUdpSocket(socket)
            result
        } catch (e: Exception) {
            Log.w(TAG, "Plain DNS ${provider.displayName} failed: ${e.javaClass.simpleName}")
            // Discard the socket on error — it may be unbound or in bad state.
            runCatching { socket.close() }
            udpLock.withLock { if (udpSocket === socket) udpSocket = null }
            null
        }
    }

    private fun acquireUdpSocket(): DatagramSocket? {
        udpLock.withLock {
            val s = udpSocket
            if (s != null && !s.isClosed) {
                udpSocket = null
                return s
            }
        }
        return createUdpSocket()
    }

    private fun releaseUdpSocket(s: DatagramSocket) = udpLock.withLock {
        if (!s.isClosed) udpSocket = s
    }

    private fun createUdpSocket(): DatagramSocket? {
        return try {
            val s = DatagramSocket()
            protector?.protect(s)
            network?.bindSocket(s)
            s.soTimeout = Constants.UPSTREAM_TIMEOUT_MS.toInt()
            s
        } catch (e: Exception) {
            Log.w(TAG, "UDP socket creation failed: ${e.javaClass.simpleName}")
            null
        }
    }

    // --- OkHttp client (built once; network updates via MutableSocketFactory) -

    private fun buildClient(): OkHttpClient {
        val bootstrap = provider.bootstrapIps.mapNotNull {
            runCatching { InetAddress.getByName(it) }.getOrNull()
        }
        val providerHost = hostFromUrl(provider.dohUrl)
        val bootstrapDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> =
                if (bootstrap.isNotEmpty() && hostname.equals(providerHost, ignoreCase = true)) {
                    bootstrap
                } else {
                    Dns.SYSTEM.lookup(hostname)
                }
        }
        return OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .callTimeout(Constants.UPSTREAM_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .connectTimeout(Constants.UPSTREAM_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .readTimeout(Constants.UPSTREAM_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)
            .dns(bootstrapDns)
            // MutableSocketFactory: updating its delegate updates the socket binding
            // without recreating the client or destroying the connection pool.
            .socketFactory(mutableSocketFactory)
            .build()
    }

    private fun hostFromUrl(url: String): String =
        runCatching { java.net.URI(url).host ?: "" }.getOrDefault("")

    /** Release resources — call when the service stops or the resolver is replaced. */
    fun close() {
        dotLock.withLock {
            runCatching { dotSocket?.close() }
            dotSocket = null
        }
        udpLock.withLock {
            runCatching { udpSocket?.close() }
            udpSocket = null
        }
        client.connectionPool.evictAll()
        client.dispatcher.executorService.shutdown()
    }

    // --- MutableSocketFactory ------------------------------------------------

    /**
     * A SocketFactory whose [delegate] can be swapped at runtime. All socket
     * creation and VPN protection are forwarded to the current delegate so that
     * OkHttp's connection pool stays alive across network changes.
     */
    private class MutableSocketFactory(
        delegate: SocketFactory?,
        private val protector: SocketProtector?,
    ) : SocketFactory() {

        @Volatile var delegate: SocketFactory = delegate ?: SocketFactory.getDefault()

        private fun protect(s: Socket): Socket {
            runCatching { protector?.protect(s) }
            return s
        }

        override fun createSocket(): Socket                                      = protect(delegate.createSocket())
        override fun createSocket(h: String?, p: Int): Socket                   = protect(delegate.createSocket(h, p))
        override fun createSocket(h: String?, p: Int, l: InetAddress?, lp: Int) = protect(delegate.createSocket(h, p, l, lp))
        override fun createSocket(h: InetAddress?, p: Int): Socket              = protect(delegate.createSocket(h, p))
        override fun createSocket(a: InetAddress?, p: Int, la: InetAddress?, lp: Int) = protect(delegate.createSocket(a, p, la, lp))
    }

    companion object {
        private const val TAG = "ShieldDNS"
        private val DNS_MESSAGE = "application/dns-message".toMediaType()
        // DoT idle timeout — close a pooled socket that hasn't been used for 30s.
        private const val DOT_IDLE_TIMEOUT_MS = 30_000L
    }
}
