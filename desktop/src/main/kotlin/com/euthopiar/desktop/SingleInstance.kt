package com.euthopiar.desktop

import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import com.euthopiar.desktop.compat.DesktopPaths

/**
 * Keeps one running Euthopiar window. A second launch (for example Windows opening an
 * `euthopiar://auth/...` sign-in link) hands its link to the running instance over loopback and exits.
 */
object SingleInstance {
    @Volatile var onForward: (String) -> Unit = {}
    private val portFile get() = File(DesktopPaths.root, "instance.port")
    private var server: ServerSocket? = null

    /** Returns true if this process should continue as the main instance. */
    fun acquire(deepLink: String?): Boolean {
        if (System.getProperty("euthopiar.multiInstance") == "true") return true
        val existing = runCatching { portFile.readText().trim().toInt() }.getOrNull()
        if (existing != null) {
            val sent = runCatching {
                Socket(InetAddress.getLoopbackAddress(), existing).use { s ->
                    s.soTimeout = 2_000
                    s.getOutputStream().write(((deepLink ?: "") + "\n").toByteArray())
                    s.getOutputStream().flush()
                    s.getInputStream().read() == 'K'.code
                }
            }.getOrDefault(false)
            if (sent) return false
        }
        val ss = ServerSocket(0, 8, InetAddress.getLoopbackAddress())
        server = ss
        portFile.writeText(ss.localPort.toString())
        Runtime.getRuntime().addShutdownHook(Thread { runCatching { portFile.delete() } })
        Thread {
            while (!ss.isClosed) {
                val s = runCatching { ss.accept() }.getOrNull() ?: break
                runCatching {
                    s.use {
                        val line = it.getInputStream().bufferedReader().readLine().orEmpty()
                        it.getOutputStream().write('K'.code); it.getOutputStream().flush()
                        onForward(line)
                    }
                }
            }
        }.apply { isDaemon = true; name = "single-instance" }.start()
        return true
    }

    /** Releases the single-instance lock immediately (used before self-update restart). */
    fun release() {
        runCatching { server?.close() }
        server = null
        runCatching { portFile.delete() }
    }
}
