package com.euthopiar.desktop.compat.input

import android.view.KeyEvent
import java.util.concurrent.ConcurrentHashMap
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent

/**
 * Tracks key auto-repeat so `repeatCount` and long-press behave like an Android TV remote:
 * the OS generates repeated KEY_PRESSED events while a key is held.
 */
object KeyRepeatTracker {
    private val counts = ConcurrentHashMap<Int, Int>()
    private val cache = java.util.WeakHashMap<java.awt.event.KeyEvent, KeyEvent>()

    @Synchronized fun translate(awt: java.awt.event.KeyEvent): KeyEvent {
        cache[awt]?.let { return it }
        val code = KeyEvent.fromAwt(awt.keyCode, awt.keyLocation)
        val ev = when (awt.id) {
            java.awt.event.KeyEvent.KEY_PRESSED -> {
                val n = counts[awt.keyCode]?.plus(1) ?: 0
                counts[awt.keyCode] = n
                KeyEvent(KeyEvent.ACTION_DOWN, code, n, false, awt.`when`)
            }
            java.awt.event.KeyEvent.KEY_RELEASED -> {
                counts.remove(awt.keyCode)
                KeyEvent(KeyEvent.ACTION_UP, code, 0, false, awt.`when`)
            }
            else -> KeyEvent(KeyEvent.ACTION_MULTIPLE, code, 0, false, awt.`when`)
        }
        cache[awt] = ev
        return ev
    }

    /** Called when the window loses focus so held keys don't stay "down". */
    fun reset() = counts.clear()
}

/** The Android KeyEvent equivalent of a Compose key event (used where the TV code reads nativeKeyEvent). */
val ComposeKeyEvent.androidKeyEvent: KeyEvent
    get() = (nativeKeyEvent as? java.awt.event.KeyEvent)?.let { KeyRepeatTracker.translate(it) }
        ?: KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_UNKNOWN)
