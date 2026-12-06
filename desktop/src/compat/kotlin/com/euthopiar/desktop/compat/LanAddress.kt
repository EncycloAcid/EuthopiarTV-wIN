package com.euthopiar.desktop.compat

import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

object LanAddress {
    /** Picks the site-local IPv4 address of the active physical adapter (Wi-Fi / Ethernet). */
    fun bestLocalAddress(): InetAddress? = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback && !it.isVirtual && !it.isPointToPoint }
            .sortedBy { iface ->
                val n = (iface.displayName + iface.name).lowercase()
                when {
                    n.contains("virtual") || n.contains("vmware") || n.contains("hyper-v") || n.contains("vbox") || n.contains("wsl") || n.contains("docker") -> 3
                    n.contains("wi-fi") || n.contains("wlan") || n.contains("wireless") -> 0
                    n.contains("ethernet") || n.startsWith("eth") || n.startsWith("en") -> 1
                    else -> 2
                }
            }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }
    }.getOrNull()
}
