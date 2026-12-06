package android.os

open class BaseBundle {
    protected val map = LinkedHashMap<String, Any?>()
    fun putString(k: String, v: String?) { map[k] = v }
    fun putInt(k: String, v: Int) { map[k] = v }
    fun putLong(k: String, v: Long) { map[k] = v }
    fun putBoolean(k: String, v: Boolean) { map[k] = v }
    fun putDouble(k: String, v: Double) { map[k] = v }
    fun getString(k: String): String? = map[k] as? String
    fun getString(k: String, d: String): String = map[k] as? String ?: d
    fun getInt(k: String, d: Int = 0): Int = map[k] as? Int ?: d
    fun getLong(k: String, d: Long = 0): Long = map[k] as? Long ?: d
    fun getBoolean(k: String, d: Boolean = false): Boolean = map[k] as? Boolean ?: d
    fun getDouble(k: String, d: Double = 0.0): Double = map[k] as? Double ?: d
    fun containsKey(k: String) = map.containsKey(k)
    fun keySet(): Set<String> = map.keys
    fun remove(k: String) { map.remove(k) }
    fun isEmpty() = map.isEmpty()
    fun size() = map.size
}
class Bundle : BaseBundle() {
    fun putParcelable(k: String, v: Any?) { map[k] = v }
    fun putSerializable(k: String, v: java.io.Serializable?) { map[k] = v }
    fun putStringArrayList(k: String, v: ArrayList<String>?) { map[k] = v }
    @Suppress("UNCHECKED_CAST") fun getStringArrayList(k: String): ArrayList<String>? = map[k] as? ArrayList<String>
    @Suppress("UNCHECKED_CAST") fun <T> getParcelable(k: String): T? = map[k] as? T
    fun get(k: String): Any? = map[k]
    fun putAll(b: Bundle) { map.putAll(b.map) }
}
class PersistableBundle : BaseBundle()
interface Parcelable
interface IBinder
