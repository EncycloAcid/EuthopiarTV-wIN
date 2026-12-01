package com.euthopiar.tv.ecosystem

import com.euthopiar.tv.companion.LanNetworkResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress

/**
 * Lightweight UDP LAN discovery responder for routers/hotspots that block or drop mDNS multicast.
 * Listens on port 47832 (or ephemeral port 0 in tests) and replies unicast to valid LAN/loopback probes.
 */
class TvLanDiscoveryResponder(
    private val onWarning: ((String) -> Unit)? = null
) {
    companion object {
        private const val MAX_PROBE_BYTES = 512

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = true
        }
    }

    private var socket: DatagramSocket? = null
    private var scope: CoroutineScope? = null
    private var listenJob: Job? = null

    val listeningPort: Int
        get() = socket?.localPort ?: -1

    val isRunning: Boolean
        get() = socket != null && socket?.isClosed == false

    fun start(
        port: Int = TV_COMPANION_UDP_DISCOVERY_PORT,
        packetProvider: () -> TvUdpReplyPacket
    ): Result<Int> {
        stop()
        val boundSocket = runCatching {
            DatagramSocket(null).apply {
                reuseAddress = true
                broadcast = true
                bind(InetSocketAddress("0.0.0.0", port))
            }
        }.getOrElse { err ->
            onWarning?.invoke("Could not bind UDP discovery port $port: ${err.message}")
            return Result.failure(err)
        }

        socket = boundSocket
        val responderScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = responderScope
        listenJob = responderScope.launch {
            val buffer = ByteArray(MAX_PROBE_BYTES)
            while (isActive && !boundSocket.isClosed) {
                val incoming = DatagramPacket(buffer, buffer.size)
                try {
                    boundSocket.receive(incoming)
                } catch (_: Exception) {
                    if (boundSocket.isClosed || !isActive) break
                    continue
                }
                val senderAddr = incoming.address ?: continue
                val senderPort = incoming.port
                if (senderPort !in 1..65535) continue
                if (!isAllowedLanOrLoopbackSender(senderAddr)) continue

                val payload = String(incoming.data, incoming.offset, incoming.length, Charsets.UTF_8)
                if (!payload.contains(TV_COMPANION_UDP_DISCOVER_MAGIC)) continue

                runCatching {
                    val replyBytes = json.encodeToString(packetProvider()).toByteArray(Charsets.UTF_8)
                    boundSocket.send(DatagramPacket(replyBytes, replyBytes.size, senderAddr, senderPort))
                }.onFailure { err ->
                    onWarning?.invoke("UDP discovery reply failed: ${err.message}")
                }
            }
        }
        return Result.success(boundSocket.localPort)
    }

    fun stop() {
        runCatching { listenJob?.cancel() }
        runCatching { socket?.close() }
        runCatching { scope?.cancel() }
        listenJob = null
        socket = null
        scope = null
    }

    private fun isAllowedLanOrLoopbackSender(addr: InetAddress): Boolean {
        if (addr.isLoopbackAddress || addr.isSiteLocalAddress) return true
        val host = addr.hostAddress?.substringBefore('%').orEmpty()
        if (host.isBlank()) return false
        val normalized = if (host.startsWith("::ffff:", ignoreCase = true)) {
            host.substring(7)
        } else {
            host
        }
        if (LanNetworkResolver.isPrivateLanIpv4(normalized)) return true
        val bytes = addr.address
        return bytes.size == 16 && (bytes[0].toInt() and 0xFE) == 0xFC
    }
}
