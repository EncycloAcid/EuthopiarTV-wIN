package com.euthopiar.desktop.compat

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import java.awt.Desktop
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Glue between Android-style calls in the shared code and the Windows shell / main window.
 * The desktop entry point installs the window callbacks.
 */
object DesktopPlatform {
    @Volatile private var app: Application? = null
    val application: Application get() = app ?: Application().also { app = it }
    fun install(application: Application) { app = application }

    @Volatile var launchIntent: Intent = Intent(Intent.ACTION_MAIN)

    /** The single desktop "activity" (the main window). Set by Main.kt. */
    @Volatile var activity: android.app.Activity? = null
    val mainActivity: Context get() = activity ?: application
    val rootView: android.view.View by lazy { android.view.View() }

    /** Handles StartActivityForResult launches (e.g. OAuth / system pickers). */
    @Volatile var activityResultHandler: (Intent, (androidx.activity.result.ActivityResult) -> Unit) -> Unit = { intent, cb ->
        startActivity(intent); cb(androidx.activity.result.ActivityResult(android.app.Activity.RESULT_CANCELED, null))
    }

    // ---- Window hooks (set by Main.kt) -------------------------------------------------------
    @Volatile var onRequestExit: () -> Unit = { kotlin.system.exitProcess(0) }
    @Volatile var onMinimize: () -> Unit = {}
    @Volatile var onKeepScreenOn: (Boolean) -> Unit = {}
    @Volatile var onEnterPictureInPicture: () -> Unit = {}
    @Volatile var isPictureInPicture: Boolean = false
    @Volatile var onToast: (String) -> Unit = { println("Toast: $it") }
    @Volatile var onFullscreen: (Boolean) -> Unit = {}
    /** Shown as a Windows tray notification by Main.kt when not ongoing. */
    @Volatile var onNotification: (Int, android.app.Notification) -> Unit = { _, _ -> }
    @Volatile var onNotificationCancel: (Int) -> Unit = {}
    fun setFullscreen(on: Boolean) = onFullscreen(on)
    @Volatile var windowFocused: Boolean = true
    /** Injects a key into the focused Compose window (used by the phone-companion remote). */
    @Volatile var onDispatchKey: (android.view.KeyEvent) -> Boolean = { false }
    fun dispatchKey(e: android.view.KeyEvent): Boolean = onDispatchKey(e)
    val lifecycleOwner: DesktopLifecycleOwner by lazy { DesktopLifecycleOwner() }

    fun requestExit() = onRequestExit()
    fun minimize() = onMinimize()
    fun keepScreenOn(on: Boolean) = onKeepScreenOn(on)
    fun enterPictureInPicture() = onEnterPictureInPicture()
    fun toast(msg: String) = onToast(msg)

    // ---- Services ------------------------------------------------------------------------------
    private val services = ConcurrentHashMap<String, Any>()
    fun systemService(name: String): Any? = services.getOrPut(name) {
        when (name) {
            Context.CONNECTIVITY_SERVICE -> android.net.ConnectivityManager.instance
            Context.ACTIVITY_SERVICE -> android.app.ActivityManager()
            Context.POWER_SERVICE -> android.os.PowerManager()
            Context.NOTIFICATION_SERVICE -> android.app.NotificationManager()
            Context.WIFI_SERVICE -> android.net.wifi.WifiManager()
            Context.NSD_SERVICE -> android.net.nsd.NsdManager()
            Context.CLIPBOARD_SERVICE -> android.content.ClipboardManager()
            Context.AUDIO_SERVICE -> android.media.AudioManager()
            Context.STORAGE_SERVICE -> android.os.storage.StorageManager()
            Context.JOB_SCHEDULER_SERVICE -> android.app.job.JobScheduler()
            else -> return null
        }
    }
    @Suppress("UNCHECKED_CAST")
    fun <T> systemService(cls: Class<T>): T? = when (cls.name) {
        "android.net.ConnectivityManager" -> systemService(Context.CONNECTIVITY_SERVICE)
        "android.app.ActivityManager" -> systemService(Context.ACTIVITY_SERVICE)
        "android.os.PowerManager" -> systemService(Context.POWER_SERVICE)
        "android.app.NotificationManager" -> systemService(Context.NOTIFICATION_SERVICE)
        "android.media.AudioManager" -> systemService(Context.AUDIO_SERVICE)
        "android.content.ClipboardManager" -> systemService(Context.CLIPBOARD_SERVICE)
        "android.os.storage.StorageManager" -> systemService(Context.STORAGE_SERVICE)
        "android.app.job.JobScheduler" -> systemService(Context.JOB_SCHEDULER_SERVICE)
        else -> null
    } as T?

    // ---- Intents ----------------------------------------------------------------------------
    /** Desktop handlers for in-app intents (e.g. services), keyed by component class name. */
    val serviceHandlers = ConcurrentHashMap<String, (Intent) -> Unit>()
    private val runningServices = ConcurrentHashMap<String, android.app.Service>()

    fun startActivity(intent: Intent) {
        val data = intent.data
        when {
            data != null && (data.scheme == "http" || data.scheme == "https" || data.scheme == "mailto" || data.scheme == "magnet") -> openExternal(data.toString())
            data != null && data.scheme == "file" -> openExternal(data.toString())
            intent.action == Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)?.let {
                android.content.ClipboardManager().setPrimaryClip(android.content.ClipData.newPlainText("share", it))
                toast("Copied to clipboard")
            }
            data != null -> openExternal(data.toString())
        }
    }

    fun openExternal(url: String): Boolean = runCatching {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(java.net.URI(url)); true
        } else if (DesktopPaths.isWindows) {
            ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start(); true
        } else {
            ProcessBuilder("xdg-open", url).start(); true
        }
    }.getOrDefault(false)

    fun startService(intent: Intent) {
        val cls = intent.component?.className ?: return
        serviceHandlers[cls]?.let { it(intent); return }
        val svc = runningServices.getOrPut(cls) {
            runCatching { (Class.forName(cls).getDeclaredConstructor().newInstance() as android.app.Service).also { it.onCreate() } }.getOrNull() ?: return
        }
        Thread { runCatching { svc.onStartCommand(intent, 0, 1) }.onFailure { it.printStackTrace() } }.apply { isDaemon = true }.start()
    }
    fun stopService(intent: Intent) {
        val cls = intent.component?.className ?: return
        runningServices.remove(cls)?.onDestroy()
    }
    fun stopServiceInstance(svc: android.app.Service) {
        runningServices.entries.removeIf { it.value === svc }
        svc.onDestroy()
    }

    private val receivers = CopyOnWriteArrayList<Pair<BroadcastReceiver, IntentFilter?>>()
    fun registerReceiver(r: BroadcastReceiver?, f: IntentFilter?) { if (r != null) receivers += r to f }
    fun unregisterReceiver(r: BroadcastReceiver?) { receivers.removeIf { it.first === r } }
    fun sendBroadcast(intent: Intent) {
        receivers.filter { it.second?.hasAction(intent.action ?: "") != false }.forEach { it.first.onReceive(application, intent) }
    }
}
