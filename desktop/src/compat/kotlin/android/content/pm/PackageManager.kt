package android.content.pm

import android.content.Intent

open class PackageManager {
    class NameNotFoundException(msg: String? = null) : Exception(msg)
    fun getPackageInfo(pkg: String, flags: Int): PackageInfo = PackageInfo().apply {
        packageName = pkg; versionName = com.euthopiar.BuildConfig.VERSION_NAME; versionCode = com.euthopiar.BuildConfig.VERSION_CODE
        longVersionCode = com.euthopiar.BuildConfig.VERSION_CODE.toLong()
    }
    fun getPackageInfo(pkg: String, flags: PackageInfoFlags): PackageInfo = getPackageInfo(pkg, 0)
    fun hasSystemFeature(feature: String): Boolean = when (feature) {
        FEATURE_LEANBACK, FEATURE_TELEVISION, FEATURE_TOUCHSCREEN -> false
        else -> false
    }
    fun queryIntentActivities(intent: Intent, flags: Int): List<ResolveInfo> = emptyList()
    fun resolveActivity(intent: Intent, flags: Int): ResolveInfo? = if (intent.data != null || intent.action == Intent.ACTION_VIEW) ResolveInfo() else null
    fun getLaunchIntentForPackage(pkg: String): Intent? = null
    fun canRequestPackageInstalls(): Boolean = true
    fun getApplicationLabel(info: ApplicationInfo): CharSequence = "Euthopiar"
    fun getInstallerPackageName(pkg: String): String? = null

    class PackageInfoFlags private constructor(val value: Long) { companion object { @JvmStatic fun of(v: Long) = PackageInfoFlags(v) } }

    companion object {
        const val PERMISSION_GRANTED = 0
        const val PERMISSION_DENIED = -1
        const val GET_META_DATA = 128
        const val MATCH_DEFAULT_ONLY = 65536
        const val FEATURE_LEANBACK = "android.software.leanback"
        const val FEATURE_TELEVISION = "android.hardware.type.television"
        const val FEATURE_TOUCHSCREEN = "android.hardware.touchscreen"
        val instance = PackageManager()
    }
}
class PackageInfo {
    var packageName: String = ""
    var versionName: String? = null
    @Deprecated("") var versionCode: Int = 0
    var longVersionCode: Long = 0
    var firstInstallTime: Long = 0
    var lastUpdateTime: Long = 0
    var applicationInfo: ApplicationInfo? = ApplicationInfo()
}
open class ApplicationInfo { var flags: Int = 0; var dataDir: String = ""; var nativeLibraryDir: String = ""; var sourceDir: String = ""
    companion object { const val FLAG_DEBUGGABLE = 2 } }
class ResolveInfo { var activityInfo: ActivityInfo? = ActivityInfo() }
class ActivityInfo { var packageName: String = ""; var name: String = ""
    companion object {
        const val SCREEN_ORIENTATION_UNSPECIFIED = -1; const val SCREEN_ORIENTATION_LANDSCAPE = 0; const val SCREEN_ORIENTATION_PORTRAIT = 1
        const val SCREEN_ORIENTATION_SENSOR_LANDSCAPE = 6; const val SCREEN_ORIENTATION_SENSOR_PORTRAIT = 7; const val SCREEN_ORIENTATION_USER = 2
        const val SCREEN_ORIENTATION_FULL_SENSOR = 10; const val SCREEN_ORIENTATION_SENSOR = 4; const val SCREEN_ORIENTATION_USER_LANDSCAPE = 11
    } }
class ServiceInfo { companion object { const val FOREGROUND_SERVICE_TYPE_DATA_SYNC = 1; const val FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK = 2 } }
