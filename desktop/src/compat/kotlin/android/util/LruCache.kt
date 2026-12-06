package android.util

open class LruCache<K : Any, V : Any>(private var maxSize: Int) {
    private val map = LinkedHashMap<K, V>(0, 0.75f, true)
    private var size = 0
    protected open fun sizeOf(key: K, value: V): Int = 1
    protected open fun entryRemoved(evicted: Boolean, key: K, oldValue: V, newValue: V?) {}
    protected open fun create(key: K): V? = null

    @Synchronized fun get(key: K): V? {
        map[key]?.let { return it }
        val created = create(key) ?: return null
        put(key, created); return created
    }
    @Synchronized fun put(key: K, value: V): V? {
        size += sizeOf(key, value)
        val prev = map.put(key, value)
        if (prev != null) { size -= sizeOf(key, prev); entryRemoved(false, key, prev, value) }
        trimToSize(maxSize); return prev
    }
    @Synchronized fun remove(key: K): V? {
        val prev = map.remove(key) ?: return null
        size -= sizeOf(key, prev); entryRemoved(false, key, prev, null); return prev
    }
    @Synchronized fun trimToSize(max: Int) {
        while (size > max && map.isNotEmpty()) {
            val e = map.entries.iterator().next()
            map.remove(e.key); size -= sizeOf(e.key, e.value); entryRemoved(true, e.key, e.value, null)
        }
    }
    @Synchronized fun evictAll() = trimToSize(-1)
    @Synchronized fun size(): Int = size
    @Synchronized fun maxSize(): Int = maxSize
    @Synchronized fun resize(max: Int) { maxSize = max; trimToSize(max) }
    @Synchronized fun snapshot(): Map<K, V> = LinkedHashMap(map)
}
