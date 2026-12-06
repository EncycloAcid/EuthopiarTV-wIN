package com.euthopiar.desktop.compat.webview

import android.net.Uri
import android.webkit.ValueCallback
import android.webkit.WebResourceRequest
import android.webkit.WebView
import javafx.application.Platform
import javafx.concurrent.Worker
import javafx.scene.web.WebEngine
import netscape.javascript.JSObject
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.CountDownLatch
import javax.swing.SwingUtilities

/** Owns the off-screen JavaFX WebEngine behind one android.webkit.WebView. */
class FxWebEngineHost(private val view: WebView) {
    @Volatile private var engine: WebEngine? = null
    @Volatile var currentUrl: String? = null; private set
    @Volatile var title: String? = null; private set
    @Volatile var progress: Int = 0; private set
    private val interfaces = LinkedHashMap<String, Any>()
    @Volatile private var destroyed = false
    @Volatile private var userAgent: String = android.webkit.WebSettings.DESKTOP_UA
    @Volatile private var jsEnabled = true

    init { ensureToolkit(); fx { createEngine() }; active += this }

    private fun createEngine() {
        val e = WebEngine()
        e.userAgent = userAgent
        e.isJavaScriptEnabled = jsEnabled
        e.setCreatePopupHandler { null } // block popups like the Android resolver does
        e.locationProperty().addListener { _, old, new ->
            if (new == null || new == old || destroyed) return@addListener
            val req = request(new, mainFrame = true)
            val override = onUi { view.webViewClient.shouldOverrideUrlLoading(view, req) }
            if (override == true && old != null) { Platform.runLater { e.loadWorker.cancel() }; return@addListener }
            currentUrl = new
        }
        e.titleProperty().addListener { _, _, t -> title = t; ui { view.webChromeClient?.onReceivedTitle(view, t) } }
        e.loadWorker.progressProperty().addListener { _, _, p -> progress = (p.toDouble() * 100).toInt().coerceIn(0, 100)
            ui { view.webChromeClient?.onProgressChanged(view, progress) } }
        e.documentProperty().addListener { _, _, doc ->
            if (doc != null) { bindInterfaces(e); val u = e.location; ui { view.webViewClient.onPageCommitVisible(view, u) } }
        }
        e.loadWorker.stateProperty().addListener { _, _, state ->
            val u = e.location
            when (state) {
                Worker.State.RUNNING -> { currentUrl = u; bindInterfaces(e); ui { view.webViewClient.onPageStarted(view, u, null) } }
                Worker.State.SUCCEEDED -> { bindInterfaces(e); ui { view.webViewClient.onPageFinished(view, u) } }
                Worker.State.FAILED -> ui {
                    view.webViewClient.onReceivedError(view, request(u ?: "", true), android.webkit.WebResourceError(-1, e.loadWorker.exception?.message ?: "error"))
                    view.webViewClient.onPageFinished(view, u)
                }
                else -> {}
            }
        }
        engine = e
    }

    private fun bindInterfaces(e: WebEngine) {
        if (interfaces.isEmpty()) return
        runCatching {
            val window = e.executeScript("window") as JSObject
            interfaces.forEach { (name, obj) -> window.setMember(name, obj) }
        }
    }

    fun setUserAgent(ua: String) { userAgent = ua; fx { engine?.userAgent = ua } }
    fun setJavaScriptEnabled(b: Boolean) { jsEnabled = b; fx { engine?.isJavaScriptEnabled = b } }

    fun load(url: String, headers: Map<String, String>) {
        currentUrl = url
        fx { engine?.load(url) }
    }
    fun loadContent(data: String, mime: String, baseUrl: String? = null) { fx { engine?.loadContent(data, mime) } }
    fun stop() = fx { engine?.loadWorker?.cancel() }
    fun reload() = fx { engine?.reload() }
    fun goBack() = fx { runCatching { engine?.history?.go(-1) } }
    fun canGoBack(): Boolean = (engine?.history?.currentIndex ?: 0) > 0
    fun addInterface(obj: Any, name: String) { interfaces[name] = obj; fx { engine?.let { bindInterfaces(it) } } }
    fun removeInterface(name: String) { interfaces.remove(name) }

    /** Android semantics: the callback receives the JSON encoding of the script's completion value. */
    fun evaluate(script: String, cb: ValueCallback<String>?) {
        fx {
            val e = engine
            val result: String = if (e == null || destroyed) "null" else runCatching {
                val wrapped = "(function(){try{var __r=(0,eval)(" + jsString(script) + ");" +
                    "if(__r===undefined)return 'null';try{return JSON.stringify(__r)}catch(x){return JSON.stringify(String(__r))}}catch(err){return 'null'}})()"
                (e.executeScript(wrapped) as? String) ?: "null"
            }.getOrDefault("null")
            if (cb != null) ui { cb.onReceiveValue(result) }
        }
    }

    fun destroy() {
        destroyed = true; active -= this
        fx { engine?.loadWorker?.cancel(); engine?.load("about:blank"); engine = null }
    }

    /** Called from the network hook for every request WebKit makes while this host is active. */
    internal fun onNetworkRequest(url: String, method: String, headers: Map<String, String>) {
        if (destroyed) return
        val req = request(url, mainFrame = url == currentUrl, method = method, headers = headers)
        runCatching { view.webViewClient.shouldInterceptRequest(view, req) }
        ui { view.webViewClient.onLoadResource(view, url) }
    }

    private fun request(url: String, mainFrame: Boolean, method: String = "GET", headers: Map<String, String> = emptyMap()) = object : WebResourceRequest {
        override val url: Uri = Uri.parse(url)
        override val method: String = method
        override val requestHeaders: Map<String, String> = headers + mapOf("User-Agent" to userAgent)
        override val isForMainFrame: Boolean = mainFrame
        override val isRedirect: Boolean = false
    }

    private fun ui(block: () -> Unit) { if (SwingUtilities.isEventDispatchThread()) block() else SwingUtilities.invokeLater(block) }
    private fun <T> onUi(block: () -> T): T? {
        if (SwingUtilities.isEventDispatchThread()) return block()
        var r: T? = null
        runCatching { SwingUtilities.invokeAndWait { r = block() } }
        return r
    }

    companion object {
        internal val active = CopyOnWriteArraySet<FxWebEngineHost>()
        @Volatile private var started = false

        @Synchronized fun ensureToolkit() {
            if (started) return
            DesktopCookieStore.install()
            WebKitNetworkHook.install()
            val latch = CountDownLatch(1)
            try {
                Platform.startup { latch.countDown() }
            } catch (_: IllegalStateException) { latch.countDown() }
            Platform.setImplicitExit(false)
            latch.await()
            started = true
        }
        fun fx(block: () -> Unit) { if (Platform.isFxApplicationThread()) block() else Platform.runLater(block) }
        private fun jsString(s: String): String = buildString {
            append('"')
            s.forEach { c ->
                when (c) {
                    '\\' -> append("\\\\"); '"' -> append("\\\""); '\n' -> append("\\n"); '\r' -> append("\\r")
                    ' ' -> append("\\u2028"); ' ' -> append("\\u2029")
                    else -> if (c < ' ') append(String.format("\\u%04x", c.code)) else append(c)
                }
            }
            append('"')
        }
    }
}
