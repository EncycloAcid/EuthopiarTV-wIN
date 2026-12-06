package com.euthopiar.desktop.compat

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry

/** Process/window lifecycle: RESUMED while the main window is visible, STARTED when minimized. */
class DesktopLifecycleOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    override val lifecycle: Lifecycle get() = registry
    fun moveTo(state: Lifecycle.State) { javax.swing.SwingUtilities.invokeLater { registry.currentState = state } }
}
