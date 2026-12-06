package android.os

class PowerManager {
    inner class WakeLock internal constructor(private val tag: String) {
        private var held = false
        fun acquire() { held = true; com.euthopiar.desktop.compat.DesktopPlatform.keepScreenOn(true) }
        fun acquire(timeout: Long) = acquire()
        fun release() { held = false; com.euthopiar.desktop.compat.DesktopPlatform.keepScreenOn(false) }
        fun setReferenceCounted(b: Boolean) {}
        val isHeld: Boolean get() = held
    }
    fun newWakeLock(levelAndFlags: Int, tag: String) = WakeLock(tag)
    fun isIgnoringBatteryOptimizations(pkg: String) = true
    val isPowerSaveMode: Boolean get() = false
    val isInteractive: Boolean get() = true
    val isDeviceIdleMode: Boolean get() = false
    companion object { const val PARTIAL_WAKE_LOCK = 1; const val SCREEN_BRIGHT_WAKE_LOCK = 10; const val FULL_WAKE_LOCK = 26; const val ON_AFTER_RELEASE = 0x20000000; const val ACQUIRE_CAUSES_WAKEUP = 0x10000000 }
}
