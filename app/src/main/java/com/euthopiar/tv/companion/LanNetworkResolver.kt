package com.euthopiar.tv.companion

import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Locale

sealed interface LanAddressResult {
    data class Ready(val ipAddress: String, val interfaceName: String) : LanAddressResult
    data class Unavailable(val reason: String) : LanAddressResult
}

object LanNetworkResolver {

    private val excludedInterfacePrefixes = listOf(
        "lo", "tun", "tap", "ppp", "rmnet", "ccmni", "p2p", "dummy", "docker", "veth", "br-"
    )

    fun resolveLocalLanAddress(): LanAddressResult {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            val candidates = mutableListOf<Triple<Int, String, String>>()

            for (iface in interfaces) {
                val name = iface.name.orEmpty().lowercase(Locale.US)
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                if (excludedInterfacePrefixes.any { name.startsWith(it) }) continue

                for (addr in iface.inetAddresses.toList()) {
                    if (addr !is Inet4Address) continue
                    val host = addr.hostAddress ?: continue
                    if (addr.isLoopbackAddress || addr.isLinkLocalAddress || addr.isMulticastAddress) continue
                    if (!isPrivateLanIpv4(host)) continue

                    val score = scoreInterfaceAndAddress(name, host)
                    candidates.add(Triple(score, host, iface.name ?: name))
                }
            }

            val best = candidates.maxByOrNull { it.first }
            if (best != null) {
                LanAddressResult.Ready(ipAddress = best.second, interfaceName = best.third)
            } else {
                LanAddressResult.Unavailable(
                    "Connect your TV to Wi-Fi or Ethernet on the same network as your phone to use the QR portal."
                )
            }
        } catch (e: Exception) {
            LanAddressResult.Unavailable(
                "Could not read local network address: ${e.message ?: "network unavailable"}"
            )
        }
    }

    fun isPrivateLanIpv4(ip: String): Boolean {
        val parts = ip.split(".")
        if (parts.size != 4) return false
        val octets = parts.map { it.toIntOrNull() ?: return false }
        if (octets.any { it !in 0..255 }) return false
        return when {
            octets[0] == 192 && octets[1] == 168 -> true
            octets[0] == 10 -> true
            octets[0] == 172 && octets[1] in 16..31 -> true
            else -> false
        }
    }

    fun isSelfOrLoopbackHost(host: String, serverIp: String?): Boolean {
        val normalized = host.trim().lowercase(Locale.US).removeSurrounding("[", "]")
        if (normalized.isBlank()) return true
        if (normalized == "localhost" || normalized.endsWith(".localhost")) return true
        if (normalized == "::1" || normalized == "0.0.0.0") return true
        if (normalized.startsWith("127.") || normalized.startsWith("169.254.")) return true
        if (!serverIp.isNullOrBlank() && normalized == serverIp.lowercase(Locale.US)) return true
        return false
    }

    private fun scoreInterfaceAndAddress(ifaceName: String, ip: String): Int {
        var score = 0
        when {
            ifaceName.startsWith("wlan") || ifaceName.startsWith("wifi") -> score += 100
            ifaceName.startsWith("eth") || ifaceName.startsWith("en") -> score += 90
            else -> score += 40
        }
        when {
            ip.startsWith("192.168.") -> score += 30
            ip.startsWith("10.") -> score += 20
            ip.startsWith("172.") -> score += 15
        }
        return score
    }
}
