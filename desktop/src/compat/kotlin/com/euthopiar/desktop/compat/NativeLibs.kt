package com.euthopiar.desktop.compat

import java.io.File

/** Extracts bundled native libraries (shipped inside dependency jars) to the app cache. */
object NativeLibs {
    private const val JLIBTORRENT_VERSION = "1.2.0.18"
    @Volatile private var jlt = false

    /**
     * jlibtorrent loads its JNI library from `jlibtorrent.jni.path`, or else from java.library.path
     * as `jlibtorrent-<version>`. The library ships inside `jlibtorrent-<os>.jar` as
     * `lib/<arch>/jlibtorrent-<version>.dll` (or `libjlibtorrent-<version>.so` / `.dylib`), so it is
     * copied out to the cache and the property pointed at it.
     */
    @Synchronized fun ensureJlibtorrent() {
        if (jlt || System.getProperty("jlibtorrent.jni.path") != null) return
        val arch = if (System.getProperty("os.arch").contains("64")) "x86_64" else "x86"
        val os = System.getProperty("os.name").lowercase()
        val name = when {
            os.contains("win") -> "jlibtorrent-$JLIBTORRENT_VERSION.dll"
            os.contains("mac") -> "libjlibtorrent-$JLIBTORRENT_VERSION.dylib"
            else -> "libjlibtorrent-$JLIBTORRENT_VERSION.so"
        }
        val res = listOf("lib/$arch/$name", "lib/$name").firstNotNullOfOrNull { javaClass.classLoader.getResource(it) }
        if (res != null) {
            val out = File(File(DesktopPaths.cache, "native"), name)
            out.parentFile.mkdirs()
            val tmp = File(out.parentFile, "$name.tmp")
            runCatching {
                res.openStream().use { input -> tmp.outputStream().use { input.copyTo(it) } }
                if (!out.exists() || out.length() != tmp.length()) { out.delete(); tmp.renameTo(out) } else tmp.delete()
            }
            if (out.exists()) System.setProperty("jlibtorrent.jni.path", out.absolutePath)
        }
        jlt = true
    }
}
