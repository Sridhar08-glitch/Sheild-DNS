package com.holoraperformance.shielddns.core.dns

import android.net.Network
import android.util.Log
import com.holoraperformance.shielddns.core.vpn.SocketProtector
import com.holoraperformance.shielddns.domain.model.DnsProtocol
import com.holoraperformance.shielddns.domain.model.DnsProvider
import com.holoraperformance.shielddns.util.Constants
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
import javax.net.SocketFactory
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLParameters
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Talks to a single upstream resolver over DoH (HTTP/2), DoT (TLS/853), or plain
 * UDP/53 — in that fallback order.
 *
 * Every upstream socket is kept OUT of our own tunnel by two mechanisms working
 * together:
 *   1. it is created through the **underlying (non-VPN) network's** socket factory
 *      / bound via [Network.bindSocket]; and
 *   2. it is passed through [SocketProtector.protect] (VpnService.protect), which
 *      binds it to the underlying physical network.
 * Either alone is sufficient; together they are robust even if the default
 * network briefly becomes the VPN — the classic DNS routing-loop bug.
 *
 * Bootstrap IPs come from [DnsProvider] (baked into BuildConfig), so the resolver
 * host is reachable before any DNS exists — there is never a fallback to the
 * system resolver, which would leak queries to the ISP.
 */
class UpstreamResolver(
    @Volatile private var provider: DnsProvider,
    @Volatile private var protocol: DnsProtocol,
    @Volatile private var network: Network?,
    private val protector: SocketProtector? = null,
) {
    @Volatile private var client: OkHttpClient = buildClient()

    fun update(provider: DnsProvider, protocol: DnsProtocol, network: Network?) {
        this.provider = provider
        this.protocol = protocol
        this.network = network
        this.client = buildClient()
    }

    fun updateNetwork(network: Network?) {
        this.network = network
        this.client = buildClient()
    }

    /**
     * Resolve a raw DNS query, honouring the preferred protocol first and then
     * falling back through the remaining transports. Returns the raw response
     * bytes, or null if every transport failed/timed out.
     */
    fun resolve(query: ByteArray): ByteArray? {
        val order = when (protocol) {
            DnsProtocol.DOH -> listOf(DnsProtocol.DOH, DnsProtocol.DOT, DnsProtocol.PLAIN)
            DnsProtocol.DOT -> listOf(DnsProtocol.DOT, DnsProtocol.DOH, DnsProtocol.PLAIN)
            DnsProtocol.PLAIN -> listOf(DnsProtocol.PLAIN, DnsProtocol.DOT, DnsProtocol.DOH)
        }
        for (p in order) {
            val result = when (p) {
                DnsProtocol.DOH -> if (provider.supportsDoh && provider.dohUrl.isNotEmpty()) resolveDoh(query) else null
                DnsProtocol.DOT -> if (provider.supportsDot && provider.dotHost.isNotEmpty()) resolveDot(query) else null
                DnsProtocol.PLAIN -> if (provider.supportsPlain && provider.bootstrapIps.isNotEmpty()) resolvePlain(query) else null
            }
            if (result != null) return result
        }
        Log.w(TAG, "All upstream transports failed for ${provider.displayName}")
        return null
    }

    // --- DoH ------------------------------------------------------------------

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

    // --- DoT ------------------------------------------------------------------

    private fun resolveDot(query: ByteArray): ByteArray? {
        var sslSocket: SSLSocket? = null
        return try {
            val ip = provider.bootstrapIps.firstOrNull() ?: return null
            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            // Underlying-network socket, then protect() it from our tunnel.
            val base: Socket = network?.socketFactory?.createSocket() ?: Socket()
            protector?.protect(base)
            base.connect(
                InetSocketAddress(InetAddress.getByName(ip), Constants.DOT_PORT),
                Constants.UPSTREAM_TIMEOUT_MS.toInt()
            )
            base.soTimeout = Constants.UPSTREAM_TIMEOUT_MS.toInt()
            val socket = factory.createSocket(base, provider.dotHost, Constants.DOT_PORT, true) as SSLSocket
            sslSocket = socket
            socket.sslParameters = (socket.sslParameters as SSLParameters).apply {
                serverNames = listOf(SNIHostName(provider.dotHost))
            }
            socket.startHandshake()
            val verifier = HttpsURLConnection.getDefaultHostnameVerifier()
            if (!verifier.verify(provider.dotHost, socket.session)) {
                Log.w(TAG, "DoT hostname verification failed for ${provider.dotHost}")
                return null
            }

            val out = DataOutputStream(socket.outputStream)
            out.writeShort(query.size)
            out.write(query)
            out.flush()

            val inp = DataInputStream(socket.inputStream)
            val len = inp.readUnsignedShort()
            if (len <= 0 || len > 65535) return null
            val response = ByteArray(len)
            inp.readFully(response)
            response
        } catch (e: Exception) {
            Log.w(TAG, "DoT ${provider.displayName} failed: ${e.javaClass.simpleName} ${e.message}")
            null
        } finally {
            try { sslSocket?.close() } catch (_: Exception) {}
        }
    }

    // --- Plain UDP/53 directly to provider IP (never the system resolver) -----

    private fun resolvePlain(query: ByteArray): ByteArray? {
        var socket: DatagramSocket? = null
        return try {
            val ip = provider.bootstrapIps.firstOrNull() ?: return null
            socket = DatagramSocket()
            // Protect + bind to the underlying network.
            protector?.protect(socket)
            network?.bindSocket(socket)
            socket.soTimeout = Constants.UPSTREAM_TIMEOUT_MS.toInt()
            val addr = InetAddress.getByName(ip)
            socket.send(DatagramPacket(query, query.size, addr, Constants.DNS_PORT))
            val buf = ByteArray(4096)
            val packet = DatagramPacket(buf, buf.size)
            socket.receive(packet)
            buf.copyOf(packet.length)
        } catch (e: Exception) {
            Log.w(TAG, "Plain DNS ${provider.displayName} failed: ${e.javaClass.simpleName} ${e.message}")
            null
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    // --- OkHttp client (bound + protected to the underlying network) ----------

    private fun buildClient(): OkHttpClient {
        val net = network
        val bootstrap = provider.bootstrapIps.mapNotNull { runCatching { InetAddress.getByName(it) }.getOrNull() }
        val providerHost = hostFromUrl(provider.dohUrl)
        // okhttp3.Dns is a (non-fun) Kotlin interface — implement with an object.
        val bootstrapDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                return if (bootstrap.isNotEmpty() && hostname.equals(providerHost, ignoreCase = true)) {
                    bootstrap
                } else {
                    Dns.SYSTEM.lookup(hostname)
                }
            }
        }
        val delegateFactory: SocketFactory = net?.socketFactory ?: SocketFactory.getDefault()
        val builder = OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .callTimeout(Constants.UPSTREAM_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .connectTimeout(Constants.UPSTREAM_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .readTimeout(Constants.UPSTREAM_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)
            .dns(bootstrapDns)
            .socketFactory(ProtectedSocketFactory(delegateFactory, protector))
        return builder.build()
    }

    private fun hostFromUrl(url: String): String =
        runCatching { java.net.URI(url).host ?: "" }.getOrDefault("")

    /**
     * SocketFactory that delegates creation to the underlying-network factory and
     * additionally protects each socket from the VPN. Used for DoH so OkHttp's
     * sockets never enter our own tunnel.
     */
    private class ProtectedSocketFactory(
        private val delegate: SocketFactory,
        private val protector: SocketProtector?,
    ) : SocketFactory() {
        private fun protect(s: Socket): Socket {
            runCatching { protector?.protect(s) }
            return s
        }
        override fun createSocket(): Socket = protect(delegate.createSocket())
        override fun createSocket(host: String?, port: Int): Socket = protect(delegate.createSocket(host, port))
        override fun createSocket(host: String?, port: Int, localHost: InetAddress?, localPort: Int): Socket =
            protect(delegate.createSocket(host, port, localHost, localPort))
        override fun createSocket(host: InetAddress?, port: Int): Socket = protect(delegate.createSocket(host, port))
        override fun createSocket(address: InetAddress?, port: Int, localAddress: InetAddress?, localPort: Int): Socket =
            protect(delegate.createSocket(address, port, localAddress, localPort))
    }

    companion object {
        private const val TAG = "ShieldDNS"
        private val DNS_MESSAGE = "application/dns-message".toMediaType()
    }
}
