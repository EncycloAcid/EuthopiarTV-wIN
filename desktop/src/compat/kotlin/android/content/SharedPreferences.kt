package android.content

import com.euthopiar.desktop.compat.DesktopPaths
import kotlinx.serialization.json.*
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

interface SharedPreferences {
    val all: Map<String, *>
    fun getString(key: String, defValue: String?): String?
    fun getStringSet(key: String, defValues: Set<String>?): Set<String>?
    fun getInt(key: String, defValue: Int): Int
    fun getLong(key: String, defValue: Long): Long
    fun getFloat(key: String, defValue: Float): Float
    fun getBoolean(key: String, defValue: Boolean): Boolean
    fun contains(key: String): Boolean
    fun edit(): Editor
    fun registerOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener)
    fun unregisterOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener)

    fun interface OnSharedPreferenceChangeListener { fun onSharedPreferenceChanged(prefs: SharedPreferences, key: String?) }

    interface Editor {
        fun putString(key: String, value: String?): Editor
        fun putStringSet(key: String, values: Set<String>?): Editor
        fun putInt(key: String, value: Int): Editor
        fun putLong(key: String, value: Long): Editor
        fun putFloat(key: String, value: Float): Editor
        fun putBoolean(key: String, value: Boolean): Editor
        fun remove(key: String): Editor
        fun clear(): Editor
        fun commit(): Boolean
        fun apply()
    }
}

/** JSON-file backed SharedPreferences, one file per name under the app data directory. */
internal class FileSharedPreferences private constructor(private val file: File) : SharedPreferences {
    private val values = ConcurrentHashMap<String, Any>()
    private val listeners = CopyOnWriteArrayList<SharedPreferences.OnSharedPreferenceChangeListener>()

    init { load() }

    private fun load() {
        if (!file.exists()) return
        runCatching {
            val obj = Json.parseToJsonElement(file.readText()).jsonObject
            for ((k, v) in obj) {
                val o = v.jsonObject
                val t = o["t"]!!.jsonPrimitive.content
                val raw = o["v"]!!
                val value: Any = when (t) {
                    "s" -> raw.jsonPrimitive.content
                    "i" -> raw.jsonPrimitive.int
                    "l" -> raw.jsonPrimitive.long
                    "f" -> raw.jsonPrimitive.float
                    "b" -> raw.jsonPrimitive.boolean
                    "ss" -> raw.jsonArray.map { it.jsonPrimitive.content }.toSet()
                    else -> continue
                }
                values[k] = value
            }
        }
    }

    @Synchronized private fun persist() {
        val obj = buildJsonObject {
            for ((k, v) in values) put(k, buildJsonObject {
                when (v) {
                    is String -> { put("t", "s"); put("v", v) }
                    is Int -> { put("t", "i"); put("v", v) }
                    is Long -> { put("t", "l"); put("v", v) }
                    is Float -> { put("t", "f"); put("v", v) }
                    is Boolean -> { put("t", "b"); put("v", v) }
                    is Set<*> -> { put("t", "ss"); put("v", JsonArray(v.map { JsonPrimitive(it.toString()) })) }
                }
            })
        }
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(obj.toString())
        if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
    }

    override val all: Map<String, *> get() = HashMap(values)
    override fun getString(key: String, defValue: String?) = values[key] as? String ?: defValue
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String, defValues: Set<String>?) = (values[key] as? Set<String>)?.toSet() ?: defValues
    override fun getInt(key: String, defValue: Int) = (values[key] as? Number)?.toInt() ?: defValue
    override fun getLong(key: String, defValue: Long) = (values[key] as? Number)?.toLong() ?: defValue
    override fun getFloat(key: String, defValue: Float) = (values[key] as? Number)?.toFloat() ?: defValue
    override fun getBoolean(key: String, defValue: Boolean) = values[key] as? Boolean ?: defValue
    override fun contains(key: String) = values.containsKey(key)
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) { listeners += listener }
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) { listeners -= listener }

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val pending = LinkedHashMap<String, Any?>()
        private var clear = false
        override fun putString(key: String, value: String?) = apply { pending[key] = value }
        override fun putStringSet(key: String, values: Set<String>?) = apply { pending[key] = values?.toSet() }
        override fun putInt(key: String, value: Int) = apply { pending[key] = value }
        override fun putLong(key: String, value: Long) = apply { pending[key] = value }
        override fun putFloat(key: String, value: Float) = apply { pending[key] = value }
        override fun putBoolean(key: String, value: Boolean) = apply { pending[key] = value }
        override fun remove(key: String) = apply { pending[key] = null }
        override fun clear() = apply { clear = true }
        private fun applyInMemory(): List<String> {
            if (clear) values.clear()
            for ((k, v) in pending) if (v == null) values.remove(k) else values[k] = v
            return pending.keys.toList()
        }
        override fun commit(): Boolean {
            val changed = applyInMemory()
            runCatching { persist() }
            changed.forEach { k -> listeners.forEach { it.onSharedPreferenceChanged(this@FileSharedPreferences, k) } }
            return true
        }
        override fun apply() {
            val changed = applyInMemory()
            ioExecutor.execute { runCatching { persist() } }
            changed.forEach { k -> listeners.forEach { it.onSharedPreferenceChanged(this@FileSharedPreferences, k) } }
        }
    }

    companion object {
        private val ioExecutor = java.util.concurrent.Executors.newSingleThreadExecutor { r ->
            Thread(r, "euthopiar-prefs-io").apply { isDaemon = true }
        }
        private val cache = ConcurrentHashMap<String, FileSharedPreferences>()
        fun get(name: String): SharedPreferences = cache.getOrPut(name) {
            FileSharedPreferences(File(DesktopPaths.prefs, name.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".json"))
        }
    }
}
