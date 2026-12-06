package com.euthopiar.desktop.compat.webview

import java.net.URL
import java.net.URLConnection
import java.net.URLStreamHandler

/**
 * JavaFX WebKit loads through java.net.URLConnection. Wrapping the http/https stream handlers
 * lets android.webkit.WebViewClient.shouldInterceptRequest observe every resource request
 * (media sniffing), just as it does on Android.
 */
internal object WebKitNetworkHook {
    @Volatile private var installed = false

    fun install() {
        if (installed) return
        installed = true
        val http = defaultHandler("http") ?: return
        val https = defaultHandler("https") ?: return
        runCatching {
            URL.setURLStreamHandlerFactory { protocol ->
                when (protocol) {
                    "http" -> Observing(http)
                    "https" -> Observing(https)
                    else -> null
                }
            }
        }
    }

    private fun defaultHandler(protocol: String): URLStreamHandler? = runCatching {
        Class.forName("sun.net.www.protocol.$protocol.Handler").getDeclaredConstructor().newInstance() as URLStreamHandler
    }.getOrNull()

    private class Observing(private val delegate: URLStreamHandler) : URLStreamHandler() {
        private val open = URLStreamHandler::class.java.getDeclaredMethod("openConnection", URL::class.java).apply { isAccessible = true }
        private val openProxy = URLStreamHandler::class.java.getDeclaredMethod("openConnection", URL::class.java, java.net.Proxy::class.java).apply { isAccessible = true }

        override fun openConnection(u: URL): URLConnection {
            notify(u)
            return open.invoke(delegate, u) as URLConnection
        }
        override fun openConnection(u: URL, p: java.net.Proxy): URLConnection {
            notify(u)
            return openProxy.invoke(delegate, u, p) as URLConnection
        }
        private fun notify(u: URL) {
            if (FxWebEngineHost.active.isEmpty()) return
            // Only WebKit's loader threads are of interest; app networking uses OkHttp.
            val stack = Thread.currentThread().stackTrace
            if (stack.none { it.className.startsWith("com.sun.webkit") || it.className.startsWith("javafx.scene.web") }) return
            val s = u.toString()
            FxWebEngineHost.active.forEach { it.onNetworkRequest(s, "GET", emptyMap()) }
        }
    }
}
