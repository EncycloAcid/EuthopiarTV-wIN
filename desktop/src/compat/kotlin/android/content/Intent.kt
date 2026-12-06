package android.content

import android.net.Uri
import android.os.Bundle

open class Intent() {
    var action: String? = null
    var data: Uri? = null
    var type: String? = null
    var component: ComponentName? = null
    var flags: Int = 0
    val categories = LinkedHashSet<String>()
    var `package`: String? = null
    private val extrasBundle = Bundle()
    val extras: Bundle? get() = extrasBundle

    constructor(action: String?) : this() { this.action = action }
    constructor(action: String?, uri: Uri?) : this() { this.action = action; this.data = uri }
    constructor(context: Context, cls: Class<*>) : this() { component = ComponentName(context, cls) }
    constructor(other: Intent) : this() {
        action = other.action; data = other.data; type = other.type; component = other.component; flags = other.flags
        categories += other.categories; extrasBundle.putAll(other.extrasBundle)
    }

    fun setAction(a: String?) = apply { action = a }
    fun setData(u: Uri?) = apply { data = u }
    fun setType(t: String?) = apply { type = t }
    fun setDataAndType(u: Uri?, t: String?) = apply { data = u; type = t }
    fun setPackage(p: String?) = apply { `package` = p }
    fun setClass(c: Context, cls: Class<*>) = apply { component = ComponentName(c, cls) }
    fun setComponent(c: ComponentName?) = apply { component = c }
    fun addFlags(f: Int) = apply { flags = flags or f }
    fun setFlags(f: Int) = apply { flags = f }
    fun addCategory(c: String) = apply { categories += c }
    fun hasCategory(c: String) = c in categories
    val dataString: String? get() = data?.toString()

    fun putExtra(k: String, v: String?) = apply { extrasBundle.putString(k, v) }
    fun putExtra(k: String, v: Int) = apply { extrasBundle.putInt(k, v) }
    fun putExtra(k: String, v: Long) = apply { extrasBundle.putLong(k, v) }
    fun putExtra(k: String, v: Boolean) = apply { extrasBundle.putBoolean(k, v) }
    fun putExtra(k: String, v: Double) = apply { extrasBundle.putDouble(k, v) }
    fun putExtra(k: String, v: Float) = apply { extrasBundle.putDouble(k, v.toDouble()) }
    fun putExtra(k: String, v: Array<String>?) = apply { extrasBundle.putParcelable(k, v) }
    fun putExtra(k: String, v: Bundle?) = apply { extrasBundle.putParcelable(k, v) }
    fun putExtra(k: String, v: java.io.Serializable?) = apply { extrasBundle.putSerializable(k, v) }
    fun putExtra(k: String, v: CharSequence?) = apply { extrasBundle.putString(k, v?.toString()) }
    fun putExtras(b: Bundle) = apply { extrasBundle.putAll(b) }
    fun putStringArrayListExtra(k: String, v: ArrayList<String>?) = apply { extrasBundle.putStringArrayList(k, v) }
    fun getStringExtra(k: String): String? = extrasBundle.getString(k)
    fun getIntExtra(k: String, d: Int): Int = extrasBundle.getInt(k, d)
    fun getLongExtra(k: String, d: Long): Long = extrasBundle.getLong(k, d)
    fun getBooleanExtra(k: String, d: Boolean): Boolean = extrasBundle.getBoolean(k, d)
    fun getDoubleExtra(k: String, d: Double): Double = extrasBundle.getDouble(k, d)
    fun getFloatExtra(k: String, d: Float): Float = extrasBundle.getDouble(k, d.toDouble()).toFloat()
    fun getStringArrayListExtra(k: String): ArrayList<String>? = extrasBundle.getStringArrayList(k)
    fun hasExtra(k: String) = extrasBundle.containsKey(k)
    fun removeExtra(k: String) { extrasBundle.remove(k) }
    fun resolveActivity(pm: android.content.pm.PackageManager): ComponentName? = if (data != null) ComponentName("desktop", "shell") else null

    companion object {
        const val ACTION_VIEW = "android.intent.action.VIEW"
        const val ACTION_SEND = "android.intent.action.SEND"
        const val ACTION_MAIN = "android.intent.action.MAIN"
        const val ACTION_OPEN_DOCUMENT = "android.intent.action.OPEN_DOCUMENT"
        const val ACTION_OPEN_DOCUMENT_TREE = "android.intent.action.OPEN_DOCUMENT_TREE"
        const val ACTION_CREATE_DOCUMENT = "android.intent.action.CREATE_DOCUMENT"
        const val ACTION_GET_CONTENT = "android.intent.action.GET_CONTENT"
        const val ACTION_INSTALL_PACKAGE = "android.intent.action.INSTALL_PACKAGE"
        const val ACTION_SETTINGS = "android.settings.SETTINGS"
        const val CATEGORY_DEFAULT = "android.intent.category.DEFAULT"
        const val CATEGORY_BROWSABLE = "android.intent.category.BROWSABLE"
        const val CATEGORY_OPENABLE = "android.intent.category.OPENABLE"
        const val CATEGORY_LAUNCHER = "android.intent.category.LAUNCHER"
        const val CATEGORY_LEANBACK_LAUNCHER = "android.intent.category.LEANBACK_LAUNCHER"
        const val EXTRA_TEXT = "android.intent.extra.TEXT"
        const val EXTRA_SUBJECT = "android.intent.extra.SUBJECT"
        const val EXTRA_TITLE = "android.intent.extra.TITLE"
        const val EXTRA_STREAM = "android.intent.extra.STREAM"
        const val EXTRA_MIME_TYPES = "android.intent.extra.MIME_TYPES"
        const val FLAG_ACTIVITY_NEW_TASK = 0x10000000
        const val FLAG_ACTIVITY_CLEAR_TOP = 0x04000000
        const val FLAG_ACTIVITY_CLEAR_TASK = 0x00008000
        const val FLAG_ACTIVITY_SINGLE_TOP = 0x20000000
        const val FLAG_ACTIVITY_NO_HISTORY = 0x40000000
        const val FLAG_GRANT_READ_URI_PERMISSION = 1
        const val FLAG_GRANT_WRITE_URI_PERMISSION = 2
        const val FLAG_GRANT_PERSISTABLE_URI_PERMISSION = 64
        @JvmStatic fun createChooser(target: Intent, title: CharSequence?): Intent = target
    }
}
