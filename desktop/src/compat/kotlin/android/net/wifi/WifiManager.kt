package android.net.wifi

class WifiManager {
    inner class MulticastLock internal constructor() {
        private var held = false
        fun acquire() { held = true }
        fun release() { held = false }
        fun setReferenceCounted(b: Boolean) {}
        val isHeld: Boolean get() = held
    }
    inner class WifiLock internal constructor() { fun acquire() {}; fun release() {}; fun setReferenceCounted(b: Boolean) {}; val isHeld = false }
    fun createMulticastLock(tag: String) = MulticastLock()
    fun createWifiLock(mode: Int, tag: String) = WifiLock()
    val isWifiEnabled: Boolean get() = true
    @Suppress("DEPRECATION") val connectionInfo: WifiInfo get() = WifiInfo()
    companion object { const val WIFI_MODE_FULL_HIGH_PERF = 3; const val WIFI_MODE_FULL_LOW_LATENCY = 4 }
}
class WifiInfo { val ipAddress: Int get() = 0; val ssid: String get() = "<unknown ssid>" }
