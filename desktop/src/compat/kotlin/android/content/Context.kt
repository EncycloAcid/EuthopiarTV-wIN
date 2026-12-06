package android.content

import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.content.res.Resources
import android.os.Bundle
import com.euthopiar.desktop.compat.DesktopPaths
import com.euthopiar.desktop.compat.DesktopPlatform
import com.euthopiar.desktop.compat.GeneratedResourceTable
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Desktop Context. There is exactly one application context; activity/service objects
 * are thin wrappers around it. System services return desktop implementations.
 */
abstract class Context {
    open val applicationContext: Context get() = DesktopPlatform.application
    open val packageName: String get() = "com.euthopiar"
    open val filesDir: File get() = DesktopPaths.files
    open val cacheDir: File get() = DesktopPaths.cache
    open val noBackupFilesDir: File get() = DesktopPaths.noBackup
    open val dataDir: File get() = DesktopPaths.root
    open val codeCacheDir: File get() = File(DesktopPaths.cache, "code").apply { mkdirs() }
    open val externalCacheDir: File? get() = cacheDir
    open val externalCacheDirs: Array<File?> get() = arrayOf(cacheDir)
    open fun getExternalFilesDir(type: String?): File? =
        (if (type == null) File(DesktopPaths.root, "external") else File(File(DesktopPaths.root, "external"), type)).apply { mkdirs() }
    open fun getExternalFilesDirs(type: String?): Array<File?> = arrayOf(getExternalFilesDir(type))
    open fun getDatabasePath(name: String): File = File(DesktopPaths.databases, name)
    open fun deleteDatabase(name: String): Boolean = getDatabasePath(name).delete()
    open fun getDir(name: String, mode: Int): File = File(DesktopPaths.root, "app_$name").apply { mkdirs() }
    open fun getFileStreamPath(name: String): File = File(filesDir, name)
    open fun openFileInput(name: String): FileInputStream = FileInputStream(File(filesDir, name))
    open fun openFileOutput(name: String, mode: Int): FileOutputStream = FileOutputStream(File(filesDir, name), mode == MODE_APPEND)
    open fun deleteFile(name: String): Boolean = File(filesDir, name).delete()
    open fun fileList(): Array<String> = filesDir.list() ?: emptyArray()

    open fun getSharedPreferences(name: String, mode: Int): SharedPreferences = FileSharedPreferences.get(name)
    open fun getSystemService(name: String): Any? = DesktopPlatform.systemService(name)
    open fun <T> getSystemService(cls: Class<T>): T? = DesktopPlatform.systemService(cls)

    open val packageManager: PackageManager get() = PackageManager.instance
    open val contentResolver: ContentResolver get() = ContentResolver.instance
    open val assets: AssetManager get() = AssetManager.instance
    open val resources: Resources get() = Resources.instance
    open val theme: Any? get() = null
    open val mainLooper: android.os.Looper get() = android.os.Looper.getMainLooper()

    open fun getString(resId: Int): String = resources.getString(resId)
    open fun getString(resId: Int, vararg args: Any?): String = resources.getString(resId, *args)
    open fun getText(resId: Int): CharSequence = getString(resId)

    open fun startActivity(intent: Intent) { DesktopPlatform.startActivity(intent) }
    open fun startActivity(intent: Intent, options: Bundle?) = startActivity(intent)
    open fun startService(intent: Intent): ComponentName? { DesktopPlatform.startService(intent); return intent.component }
    open fun startForegroundService(intent: Intent): ComponentName? = startService(intent)
    open fun stopService(intent: Intent): Boolean { DesktopPlatform.stopService(intent); return true }
    open fun sendBroadcast(intent: Intent) { DesktopPlatform.sendBroadcast(intent) }
    open fun registerReceiver(receiver: BroadcastReceiver?, filter: IntentFilter?): Intent? { DesktopPlatform.registerReceiver(receiver, filter); return null }
    open fun registerReceiver(receiver: BroadcastReceiver?, filter: IntentFilter?, flags: Int): Intent? = registerReceiver(receiver, filter)
    open fun unregisterReceiver(receiver: BroadcastReceiver?) { DesktopPlatform.unregisterReceiver(receiver) }
    open fun checkSelfPermission(permission: String): Int = PackageManager.PERMISSION_GRANTED
    open fun checkCallingOrSelfPermission(permission: String): Int = PackageManager.PERMISSION_GRANTED
    open fun registerComponentCallbacks(cb: ComponentCallbacks) {}
    open fun unregisterComponentCallbacks(cb: ComponentCallbacks) {}
    open fun createConfigurationContext(c: android.content.res.Configuration): Context = this
    open val isRestricted: Boolean get() = false

    companion object {
        const val MODE_PRIVATE = 0
        const val MODE_APPEND = 0x8000
        const val MODE_WORLD_READABLE = 1
        const val CONNECTIVITY_SERVICE = "connectivity"
        const val ACTIVITY_SERVICE = "activity"
        const val POWER_SERVICE = "power"
        const val NOTIFICATION_SERVICE = "notification"
        const val WIFI_SERVICE = "wifi"
        const val NSD_SERVICE = "servicediscovery"
        const val CLIPBOARD_SERVICE = "clipboard"
        const val AUDIO_SERVICE = "audio"
        const val STORAGE_SERVICE = "storage"
        const val JOB_SCHEDULER_SERVICE = "jobscheduler"
        const val INPUT_METHOD_SERVICE = "input_method"
        const val WINDOW_SERVICE = "window"
        const val UI_MODE_SERVICE = "uimode"
        const val DOWNLOAD_SERVICE = "download"
        const val VIBRATOR_SERVICE = "vibrator"
        const val RECEIVER_EXPORTED = 2
        const val RECEIVER_NOT_EXPORTED = 4
        const val BIND_AUTO_CREATE = 1
    }
}

open class ContextWrapper(base: Context?) : Context() {
    private var mBase: Context? = base
    open val baseContext: Context get() = mBase ?: DesktopPlatform.application
    protected fun attachBaseContext(base: Context?) { mBase = base }
}

class MutableContextWrapper(base: Context?) : ContextWrapper(base) {
    fun setBaseContext(base: Context?) { attachBaseContext(base) }
}

interface ComponentCallbacks {
    fun onConfigurationChanged(newConfig: android.content.res.Configuration)
    fun onLowMemory()
}
interface ComponentCallbacks2 : ComponentCallbacks {
    fun onTrimMemory(level: Int)
    companion object {
        const val TRIM_MEMORY_COMPLETE = 80; const val TRIM_MEMORY_MODERATE = 60; const val TRIM_MEMORY_BACKGROUND = 40
        const val TRIM_MEMORY_UI_HIDDEN = 20; const val TRIM_MEMORY_RUNNING_CRITICAL = 15; const val TRIM_MEMORY_RUNNING_LOW = 10; const val TRIM_MEMORY_RUNNING_MODERATE = 5
    }
}

data class ComponentName(val packageName: String, val className: String) {
    constructor(context: Context, cls: Class<*>) : this(context.packageName, cls.name)
    fun flattenToString() = "$packageName/$className"
}

abstract class BroadcastReceiver {
    abstract fun onReceive(context: Context, intent: Intent)
}

class IntentFilter(vararg actions: String) {
    val actions = actions.toMutableList()
    fun addAction(a: String) { actions += a }
    fun hasAction(a: String) = a in actions
}

class ClipData private constructor(val label: CharSequence?, val text: CharSequence?) {
    class Item(val text: CharSequence?) { fun coerceToText(c: Context?): CharSequence = text ?: "" }
    val itemCount: Int get() = if (text != null) 1 else 0
    fun getItemAt(i: Int): Item = Item(text)
    companion object { @JvmStatic fun newPlainText(label: CharSequence?, text: CharSequence?) = ClipData(label, text) }
}

class ClipboardManager {
    private val clipboard get() = java.awt.Toolkit.getDefaultToolkit().systemClipboard
    fun setPrimaryClip(clip: ClipData) {
        runCatching { clipboard.setContents(java.awt.datatransfer.StringSelection(clip.text?.toString().orEmpty()), null) }
    }
    val primaryClip: ClipData?
        get() = runCatching {
            ClipData.newPlainText("clip", clipboard.getData(java.awt.datatransfer.DataFlavor.stringFlavor) as? String)
        }.getOrNull()
    fun hasPrimaryClip() = primaryClip?.text != null
}

class ContentResolver {
    fun openFileDescriptor(uri: android.net.Uri, mode: String): android.os.ParcelFileDescriptor? = uri.toLocalFile()?.takeIf { it.exists() }?.let { android.os.ParcelFileDescriptor(it) }
    fun openInputStream(uri: android.net.Uri): java.io.InputStream? = uri.toLocalFile()?.inputStream()
        ?: if (uri.scheme == "http" || uri.scheme == "https") java.net.URL(uri.toString()).openStream() else null
    fun openOutputStream(uri: android.net.Uri): java.io.OutputStream? = uri.toLocalFile()?.apply { parentFile?.mkdirs() }?.outputStream()
    fun openOutputStream(uri: android.net.Uri, mode: String): java.io.OutputStream? =
        uri.toLocalFile()?.let { FileOutputStream(it.apply { parentFile?.mkdirs() }, mode.contains('a')) }
    fun getType(uri: android.net.Uri): String? = uri.toLocalFile()?.let { java.nio.file.Files.probeContentType(it.toPath()) }
    fun takePersistableUriPermission(uri: android.net.Uri, flags: Int) {}
    fun releasePersistableUriPermission(uri: android.net.Uri, flags: Int) {}
    fun registerContentObserver(uri: android.net.Uri, notify: Boolean, observer: android.database.ContentObserver) {}
    fun unregisterContentObserver(observer: android.database.ContentObserver) {}
    fun delete(uri: android.net.Uri, where: String?, args: Array<String>?): Int = if (uri.toLocalFile()?.delete() == true) 1 else 0
    companion object { val instance = ContentResolver() }
}
