package com.euthopiar.desktop.compat

object DeviceId {
    /** Stable per-installation id (stand-in for Settings.Secure.ANDROID_ID). */
    val value: String by lazy {
        val f = java.io.File(DesktopPaths.root, "device_id")
        f.takeIf { it.exists() }?.readText()?.trim()?.takeIf { it.isNotEmpty() }
            ?: java.util.UUID.randomUUID().toString().replace("-", "").take(16).also { f.writeText(it) }
    }
}
