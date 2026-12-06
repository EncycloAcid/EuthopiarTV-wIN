package com.euthopiar.desktop.compat

import java.util.concurrent.CopyOnWriteArrayList

/** Equivalent of OnBackPressedDispatcher for the desktop window. */
object BackDispatcher {
    class Entry(val onBack: () -> Unit) { @Volatile var enabled: Boolean = true }
    private val stack = CopyOnWriteArrayList<Entry>()
    fun push(e: Entry) { stack.add(e) }
    fun remove(e: Entry) { stack.remove(e) }
    val hasEnabled: Boolean get() = stack.any { it.enabled }
    /** Returns true if a handler consumed the back press. */
    @Volatile private var fallback: Entry? = null
    fun setFallback(e: Entry) { fallback = e }
    fun clearFallback(e: Entry) { if (fallback === e) fallback = null }
    fun dispatch(): Boolean {
        val e = stack.lastOrNull { it.enabled } ?: fallback ?: return false
        e.onBack(); return true
    }
}
