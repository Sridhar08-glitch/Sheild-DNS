package com.holoraperformance.shielddns.core.vpn

import java.net.DatagramSocket
import java.net.Socket

/**
 * Abstraction over [android.net.VpnService.protect] so the DNS resolver layer can
 * protect its upstream sockets from being routed back into our own TUN, without
 * depending directly on the service class. ShieldVpnService implements this (its
 * inherited VpnService.protect overloads satisfy the interface).
 *
 * Protecting a socket binds it to the underlying physical network, so DoH/DoT/UDP
 * upstream traffic bypasses the tunnel even if the default network has become the
 * VPN itself — the classic cause of a DNS routing loop.
 */
interface SocketProtector {
    fun protect(socket: Socket): Boolean
    fun protect(socket: DatagramSocket): Boolean
}
