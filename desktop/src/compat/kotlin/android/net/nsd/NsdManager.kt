package android.net.nsd

import java.net.InetAddress
import javax.jmdns.JmDNS
import javax.jmdns.ServiceInfo as JmServiceInfo

class NsdServiceInfo {
    var serviceName: String = ""
    var serviceType: String = ""
    var port: Int = 0
    var host: InetAddress? = null
    val attributes = LinkedHashMap<String, ByteArray>()
    fun setAttribute(k: String, v: String?) { attributes[k] = (v ?: "").toByteArray() }
    fun removeAttribute(k: String) { attributes.remove(k) }
}

/** mDNS / DNS-SD advertising through JmDNS (same wire protocol Android's NsdManager speaks). */
class NsdManager {
    interface RegistrationListener {
        fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int)
        fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int)
        fun onServiceRegistered(info: NsdServiceInfo)
        fun onServiceUnregistered(info: NsdServiceInfo)
    }
    interface DiscoveryListener {
        fun onStartDiscoveryFailed(type: String, errorCode: Int)
        fun onStopDiscoveryFailed(type: String, errorCode: Int)
        fun onDiscoveryStarted(type: String)
        fun onDiscoveryStopped(type: String)
        fun onServiceFound(info: NsdServiceInfo)
        fun onServiceLost(info: NsdServiceInfo)
    }
    interface ResolveListener {
        fun onResolveFailed(info: NsdServiceInfo, errorCode: Int)
        fun onServiceResolved(info: NsdServiceInfo)
    }

    private val registrations = java.util.concurrent.ConcurrentHashMap<RegistrationListener, Pair<JmDNS, JmServiceInfo>>()

    fun registerService(info: NsdServiceInfo, protocol: Int, listener: RegistrationListener) {
        Thread {
            try {
                val addr = com.euthopiar.desktop.compat.LanAddress.bestLocalAddress() ?: InetAddress.getLocalHost()
                val jm = JmDNS.create(addr, info.serviceName)
                val type = info.serviceType.trimEnd('.') + ".local."
                val props = info.attributes.mapValues { String(it.value) }
                val si = JmServiceInfo.create(type, info.serviceName, info.port, 0, 0, props)
                jm.registerService(si)
                registrations[listener] = jm to si
                listener.onServiceRegistered(info)
            } catch (t: Throwable) {
                listener.onRegistrationFailed(info, FAILURE_INTERNAL_ERROR)
            }
        }.apply { isDaemon = true; name = "nsd-register" }.start()
    }
    fun unregisterService(listener: RegistrationListener) {
        val (jm, si) = registrations.remove(listener) ?: return
        Thread { runCatching { jm.unregisterService(si); jm.close() } }.apply { isDaemon = true }.start()
    }
    fun discoverServices(type: String, protocol: Int, listener: DiscoveryListener) { listener.onDiscoveryStarted(type) }
    fun stopServiceDiscovery(listener: DiscoveryListener) {}
    fun resolveService(info: NsdServiceInfo, listener: ResolveListener) { listener.onResolveFailed(info, FAILURE_INTERNAL_ERROR) }

    companion object { const val PROTOCOL_DNS_SD = 1; const val FAILURE_INTERNAL_ERROR = 0; const val FAILURE_ALREADY_ACTIVE = 3; const val FAILURE_MAX_LIMIT = 4 }
}
