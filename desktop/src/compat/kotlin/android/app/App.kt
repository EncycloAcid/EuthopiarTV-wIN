package android.app

import android.content.ComponentCallbacks
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import android.view.Window

open class Application : ContextWrapper(null) {
    open fun onCreate() {}
    open fun onTerminate() {}
    open fun onLowMemory() {}
    open fun onTrimMemory(level: Int) {}
    override val applicationContext: Context get() = this
}

/** The desktop "activity" is the main Compose window. */
open class Activity : ContextWrapper(null) {
    open fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean = com.euthopiar.desktop.compat.DesktopPlatform.dispatchKey(event)
    var requestedOrientation: Int = -1
    open val window: Window get() = Window.main
    open val intent: Intent get() = com.euthopiar.desktop.compat.DesktopPlatform.launchIntent
    open fun finish() { com.euthopiar.desktop.compat.DesktopPlatform.requestExit() }
    open fun finishAffinity() = finish()
    open fun moveTaskToBack(nonRoot: Boolean): Boolean { com.euthopiar.desktop.compat.DesktopPlatform.minimize(); return true }
    open fun recreate() {}
    open val isFinishing: Boolean get() = false
    open val isDestroyed: Boolean get() = false
    open val isInPictureInPictureMode: Boolean get() = com.euthopiar.desktop.compat.DesktopPlatform.isPictureInPicture
    open fun enterPictureInPictureMode(params: PictureInPictureParams): Boolean { com.euthopiar.desktop.compat.DesktopPlatform.enterPictureInPicture(); return true }
    open fun enterPictureInPictureMode() { com.euthopiar.desktop.compat.DesktopPlatform.enterPictureInPicture() }
    open fun setPictureInPictureParams(params: PictureInPictureParams) {}
    open fun runOnUiThread(r: Runnable) { javax.swing.SwingUtilities.invokeLater(r) }
    open fun startActivityForResult(intent: Intent, requestCode: Int) = startActivity(intent)
    open fun setResult(code: Int) {}
    open fun setResult(code: Int, data: Intent?) {}
    open fun onBackPressed() {}
    open val currentFocus: android.view.View? get() = null
    companion object { const val RESULT_OK = -1; const val RESULT_CANCELED = 0 }
}

class PictureInPictureParams private constructor() {
    class Builder {
        fun setAspectRatio(r: android.util.Rational?) = this
        fun setAutoEnterEnabled(b: Boolean) = this
        fun setSeamlessResizeEnabled(b: Boolean) = this
        fun setSourceRectHint(r: android.graphics.Rect?) = this
        fun setActions(a: List<Any>) = this
        fun build() = PictureInPictureParams()
    }
}

open class Service : ContextWrapper(null) {
    open fun onCreate() {}
    open fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY
    open fun onDestroy() {}
    open fun onBind(intent: Intent?): android.os.IBinder? = null
    open fun onTaskRemoved(rootIntent: Intent?) {}
    fun stopSelf() { com.euthopiar.desktop.compat.DesktopPlatform.stopServiceInstance(this) }
    fun stopSelf(startId: Int) = stopSelf()
    fun startForeground(id: Int, n: Notification) {}
    fun startForeground(id: Int, n: Notification, type: Int) {}
    fun stopForeground(removeNotification: Boolean) {}
    fun stopForeground(flags: Int) {}
    open fun onTimeout(startId: Int) {}
    open fun onTimeout(startId: Int, fgsType: Int) {}
    companion object {
        const val START_STICKY = 1; const val START_NOT_STICKY = 2; const val START_REDELIVER_INTENT = 3
        const val STOP_FOREGROUND_REMOVE = 1; const val STOP_FOREGROUND_DETACH = 2
    }
}

class ActivityManager {
    class MemoryInfo { @JvmField var availMem: Long = 0; @JvmField var totalMem: Long = 0; @JvmField var lowMemory: Boolean = false; @JvmField var threshold: Long = 0 }
    fun getMemoryInfo(info: MemoryInfo) {
        val os = java.lang.management.ManagementFactory.getOperatingSystemMXBean() as? com.sun.management.OperatingSystemMXBean
        info.totalMem = os?.totalMemorySize ?: Runtime.getRuntime().maxMemory()
        info.availMem = os?.freeMemorySize ?: Runtime.getRuntime().freeMemory()
        info.lowMemory = false
        info.threshold = 256L * 1024 * 1024
    }
    val isLowRamDevice: Boolean get() = false
    val memoryClass: Int get() = (Runtime.getRuntime().maxMemory() / (1024 * 1024)).toInt()
    val largeMemoryClass: Int get() = memoryClass
}

class Notification {
    @JvmField var title: String? = null
    @JvmField var text: String? = null
    @JvmField var ongoing: Boolean = false
    @JvmField var progress: Int = -1
    companion object { const val CATEGORY_PROGRESS = "progress"; const val PRIORITY_LOW = -1; const val VISIBILITY_PUBLIC = 1 }
}
class NotificationChannel(val id: String, val name: CharSequence, val importance: Int) {
    var description: String? = null
    fun setShowBadge(b: Boolean) {}
    fun setSound(a: Any?, b: Any?) {}
    fun enableVibration(b: Boolean) {}
}
class NotificationManager {
    fun createNotificationChannel(c: NotificationChannel) {}
    fun notify(id: Int, n: Notification) = com.euthopiar.desktop.compat.DesktopPlatform.onNotification(id, n)
    fun notify(tag: String?, id: Int, n: Notification) = notify(id, n)
    fun cancel(id: Int) = com.euthopiar.desktop.compat.DesktopPlatform.onNotificationCancel(id)
    fun cancelAll() {}
    fun areNotificationsEnabled() = true
    companion object { const val IMPORTANCE_LOW = 2; const val IMPORTANCE_DEFAULT = 3; const val IMPORTANCE_HIGH = 4; const val IMPORTANCE_MIN = 1 }
}
class PendingIntent private constructor(val intent: Intent) {
    companion object {
        const val FLAG_IMMUTABLE = 0x04000000; const val FLAG_UPDATE_CURRENT = 0x08000000; const val FLAG_MUTABLE = 0x02000000
        @JvmStatic fun getActivity(c: Context, code: Int, i: Intent, flags: Int) = PendingIntent(i)
        @JvmStatic fun getService(c: Context, code: Int, i: Intent, flags: Int) = PendingIntent(i)
        @JvmStatic fun getBroadcast(c: Context, code: Int, i: Intent, flags: Int) = PendingIntent(i)
    }
}
