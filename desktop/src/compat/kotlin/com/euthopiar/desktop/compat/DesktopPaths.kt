package com.euthopiar.desktop.compat

import java.io.File

/** Per-user storage locations for the Windows build (falls back to ~/.euthopiar elsewhere). */
object DesktopPaths {
    val root: File by lazy {
        val override = System.getProperty("euthopiar.dataDir")
        val dir = when {
            override != null -> File(override)
            isWindows -> File(System.getenv("LOCALAPPDATA") ?: (System.getProperty("user.home") + "\\AppData\\Local"), "Euthopiar")
            else -> File(System.getProperty("user.home"), ".euthopiar")
        }
        dir.apply { mkdirs() }
    }
    val files: File get() = File(root, "files").apply { mkdirs() }
    val cache: File get() = File(root, "cache").apply { mkdirs() }
    val noBackup: File get() = File(root, "no_backup").apply { mkdirs() }
    val databases: File get() = File(root, "databases").apply { mkdirs() }
    val prefs: File get() = File(root, "shared_prefs").apply { mkdirs() }
    val datastore: File get() = File(files, "datastore").apply { mkdirs() }
    val downloads: File get() {
        val home = System.getProperty("user.home")
        return File(File(home, "Videos"), "Euthopiar").apply { mkdirs() }
    }

    val isWindows: Boolean = System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)
}
