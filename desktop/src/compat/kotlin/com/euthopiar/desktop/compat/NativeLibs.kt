package com.euthopiar.desktop.compat

import java.io.File

/** Extracts bundled native libraries (shipped inside dependency jars) to the app cache. */
object NativeLibs {
    @Volatile private var jlt = false

    @Synchronized fun ensureJlibtorrent() {
        if (jlt || System.getProperty("jlibtorrent.jni.path") != null) return
        val arch = if (System.getProperty("os.arch").contains("64")) "x86_64" else "x86"
        val name = when {
            DesktopPaths.isWindows -> "jlibtorrent.dll"
            System.getProperty("os.name").lowercase().contains("mac") -> "libjlibtorrent.dylib"
            else -> "libjlibtorrent.so"
        }
        val res = listOf("lib/$arch/$name", "lib/$name").firstNotNullOfOrNull { javaClass.classLoader.getResource(it) }
        if (res != null) {
            val out = File(File(DesktopPaths.cache, "native"), name)
            out.parentFile.mkdirs()
            res.openStream().use { input -> out.outputStream().use { input.copyTo(it) } }
            System.setProperty("jlibtorrent.jni.path", out.absolutePath)
        }
        jlt = true
    }
}
