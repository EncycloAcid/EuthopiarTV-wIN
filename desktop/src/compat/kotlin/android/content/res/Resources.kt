package android.content.res

import com.euthopiar.desktop.compat.GeneratedResourceTable
import java.io.InputStream

open class Resources {
    class NotFoundException(msg: String? = null) : RuntimeException(msg)
    val configuration: Configuration get() = Configuration.current
    val displayMetrics: android.util.DisplayMetrics get() = android.util.DisplayMetrics.current
    fun getString(id: Int): String = GeneratedResourceTable.entries[id]?.removePrefix("string:") ?: throw NotFoundException("#$id")
    fun getString(id: Int, vararg args: Any?): String = String.format(getString(id), *args)
    /** Colour resources from res/values/colors.xml (stored as "color:#AARRGGBB"). */
    fun getColor(id: Int): Int = GeneratedResourceTable.entries[id]?.takeIf { it.startsWith("color:") }
        ?.removePrefix("color:")?.let { android.graphics.Color.parseColor(it) } ?: throw NotFoundException("#$id")
    fun getColor(id: Int, theme: Any?): Int = getColor(id)
    fun getIdentifier(name: String, type: String, pkg: String): Int = 0
    fun openRawResource(id: Int): InputStream = javaClass.classLoader.getResourceAsStream(GeneratedResourceTable.entries[id] ?: throw NotFoundException("#$id"))
        ?: throw NotFoundException("#$id")
    companion object {
        val instance = Resources()
        @JvmStatic fun getSystem(): Resources = instance
    }
}

class Configuration {
    @JvmField var orientation: Int = ORIENTATION_LANDSCAPE
    @JvmField var screenWidthDp: Int = 1280
    @JvmField var screenHeightDp: Int = 720
    @JvmField var smallestScreenWidthDp: Int = 720
    @JvmField var densityDpi: Int = 160
    @JvmField var fontScale: Float = 1f
    @JvmField var uiMode: Int = UI_MODE_TYPE_NORMAL or UI_MODE_NIGHT_YES
    @JvmField var screenLayout: Int = SCREENLAYOUT_SIZE_XLARGE
    @JvmField var keyboard: Int = 2
    @JvmField var touchscreen: Int = 1
    @JvmField var navigation: Int = 1
    val isScreenRound: Boolean get() = false
    fun isNightModeActive() = true
    companion object {
        const val ORIENTATION_UNDEFINED = 0; const val ORIENTATION_PORTRAIT = 1; const val ORIENTATION_LANDSCAPE = 2
        const val UI_MODE_TYPE_MASK = 15; const val UI_MODE_TYPE_NORMAL = 1; const val UI_MODE_TYPE_TELEVISION = 4
        const val UI_MODE_NIGHT_MASK = 48; const val UI_MODE_NIGHT_NO = 16; const val UI_MODE_NIGHT_YES = 32
        const val SCREENLAYOUT_SIZE_MASK = 15; const val SCREENLAYOUT_SIZE_LARGE = 3; const val SCREENLAYOUT_SIZE_XLARGE = 4
        const val KEYBOARD_QWERTY = 2; const val TOUCHSCREEN_NOTOUCH = 1; const val TOUCHSCREEN_FINGER = 3
        const val NAVIGATION_DPAD = 2; const val NAVIGATION_NONAV = 1
        @Volatile var current = Configuration()
    }
}

class AssetManager {
    fun open(path: String): InputStream =
        javaClass.classLoader.getResourceAsStream("euthopiar-assets/$path") ?: throw java.io.FileNotFoundException(path)
    fun list(path: String): Array<String> {
        val url = javaClass.classLoader.getResource("euthopiar-assets/$path") ?: return emptyArray()
        return when (url.protocol) {
            "file" -> java.io.File(url.toURI()).list() ?: emptyArray()
            "jar" -> {
                val jarPath = url.path.substringAfter("file:").substringBefore("!")
                val prefix = "euthopiar-assets/" + path.trimEnd('/') + "/"
                java.util.jar.JarFile(java.net.URLDecoder.decode(jarPath, "UTF-8")).use { jar ->
                    jar.entries().asSequence().map { it.name }.filter { it.startsWith(prefix) && it.length > prefix.length }
                        .map { it.removePrefix(prefix).substringBefore('/') }.distinct().toList().toTypedArray()
                }
            }
            else -> emptyArray()
        }
    }
    companion object { val instance = AssetManager() }
}
