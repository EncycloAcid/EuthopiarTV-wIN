package android.net

import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class Network internal constructor(val id: Int)

class NetworkCapabilities internal constructor(private val online: Boolean, private val ethernet: Boolean) {
    fun hasCapability(c: Int): Boolean = when (c) {
        NET_CAPABILITY_INTERNET, NET_CAPABILITY_VALIDATED -> online
        NET_CAPABILITY_NOT_METERED, NET_CAPABILITY_NOT_ROAMING, NET_CAPABILITY_NOT_RESTRICTED, NET_CAPABILITY_NOT_VPN -> true
        else -> false
    }
    fun hasTransport(t: Int): Boolean = when (t) {
        TRANSPORT_ETHERNET -> online && ethernet
        TRANSPORT_WIFI -> online && !ethernet
        else -> false
    }
    val linkDownstreamBandwidthKbps: Int get() = if (online) 100_000 else 0
    val linkUpstreamBandwidthKbps: Int get() = if (online) 20_000 else 0
    companion object {
        const val NET_CAPABILITY_INTERNET = 12; const val NET_CAPABILITY_VALIDATED = 16; const val NET_CAPABILITY_NOT_METERED = 11
        const val NET_CAPABILITY_NOT_ROAMING = 18; const val NET_CAPABILITY_NOT_RESTRICTED = 13; const val NET_CAPABILITY_NOT_VPN = 15
        const val TRANSPORT_CELLULAR = 0; const val TRANSPORT_WIFI = 1; const val TRANSPORT_BLUETOOTH = 2; const val TRANSPORT_ETHERNET = 3; const val TRANSPORT_VPN = 4
    }
}

class NetworkRequest private constructor() {
    class Builder {
        fun addCapability(c: Int) = this
        fun addTransportType(t: Int) = this
        fun removeCapability(c: Int) = this
        fun build() = NetworkRequest()
    }
}

class NetworkInfo internal constructor(private val online: Boolean) {
    val isConnected: Boolean get() = online
    val isConnectedOrConnecting: Boolean get() = online
    val type: Int get() = ConnectivityManager.TYPE_ETHERNET
}

/** Connectivity is derived from active network interfaces plus a periodic reachability probe. */
class ConnectivityManager {
    open class NetworkCallback {
        open fun onAvailable(network: Network) {}
        open fun onLost(network: Network) {}
        open fun onUnavailable() {}
        open fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {}
        open fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {}
        open fun onLinkPropertiesChanged(network: Network, lp: Any?) {}
    }
    private val callbacks = CopyOnWriteArrayList<NetworkCallback>()
    private val net = Network(1)
    @Volatile private var online: Boolean = interfacesUp()
    private val ethernet: Boolean = runCatching {
        NetworkInterface.getNetworkInterfaces().toList().any { it.isUp && !it.isLoopback && !it.isVirtual &&
            (it.displayName.contains("Ethernet", true) || it.name.startsWith("eth") || it.name.startsWith("en")) }
    }.getOrDefault(true)

    init {
        Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "connectivity-monitor").apply { isDaemon = true } }
            .scheduleWithFixedDelay({
                val now = probe()
                if (now != online) {
                    online = now
                    callbacks.forEach { cb -> if (now) { cb.onAvailable(net); cb.onCapabilitiesChanged(net, caps()) } else cb.onLost(net) }
                }
            }, 0, 15, TimeUnit.SECONDS)
    }

    private fun interfacesUp(): Boolean = runCatching {
        NetworkInterface.getNetworkInterfaces().toList().any { it.isUp && !it.isLoopback && it.inetAddresses.hasMoreElements() }
    }.getOrDefault(true)

    private fun probe(): Boolean {
        if (!interfacesUp()) return false
        return listOf("1.1.1.1" to 443, "8.8.8.8" to 443).any { (h, p) ->
            runCatching { Socket().use { it.connect(InetSocketAddress(h, p), 1500) }; true }.getOrDefault(false)
        } || System.getProperty("https.proxyHost") != null
    }
    private fun caps() = NetworkCapabilities(online, ethernet)

    val activeNetwork: Network? get() = if (online) net else null
    fun getNetworkCapabilities(n: Network?): NetworkCapabilities? = if (n != null) caps() else null
    @Deprecated("") val activeNetworkInfo: NetworkInfo? get() = NetworkInfo(online)
    val isActiveNetworkMetered: Boolean get() = false
    val allNetworks: Array<Network> get() = if (online) arrayOf(net) else emptyArray()
    fun registerNetworkCallback(req: NetworkRequest, cb: NetworkCallback) { callbacks += cb; if (online) cb.onAvailable(net) }
    fun registerDefaultNetworkCallback(cb: NetworkCallback) { callbacks += cb; if (online) { cb.onAvailable(net); cb.onCapabilitiesChanged(net, caps()) } }
    fun registerDefaultNetworkCallback(cb: NetworkCallback, h: android.os.Handler?) = registerDefaultNetworkCallback(cb)
    fun requestNetwork(req: NetworkRequest, cb: NetworkCallback) = registerNetworkCallback(req, cb)
    fun unregisterNetworkCallback(cb: NetworkCallback) { callbacks -= cb }
    fun bindProcessToNetwork(n: Network?): Boolean = true
    fun getLinkProperties(n: Network?): Any? = null

    companion object {
        const val TYPE_MOBILE = 0; const val TYPE_WIFI = 1; const val TYPE_ETHERNET = 9
        val instance by lazy { ConnectivityManager() }
    }
}

class LinkProperties {
    val interfaceName: String? get() = null
    val linkAddresses: List<Any> get() = emptyList()
}
