package android.webkit

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.euthopiar.desktop.compat.webview.FxWebEngineHost
import com.euthopiar.desktop.compat.webview.DesktopCookieStore

@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FUNCTION)
annotation class JavascriptInterface

fun interface ValueCallback<T> { fun onReceiveValue(value: T) }

interface WebResourceRequest {
    val url: Uri
    val method: String
    val requestHeaders: Map<String, String>?
    val isForMainFrame: Boolean
    val isRedirect: Boolean
    fun hasGesture(): Boolean = false
}

open class WebResourceResponse(
    var mimeType: String?, var encoding: String?, var data: java.io.InputStream?
) {
    var statusCode: Int = 200
    var reasonPhrase: String = "OK"
    var responseHeaders: Map<String, String> = emptyMap()
    constructor(mimeType: String?, encoding: String?, statusCode: Int, reasonPhrase: String, headers: Map<String, String>?, data: java.io.InputStream?) :
        this(mimeType, encoding, data) { this.statusCode = statusCode; this.reasonPhrase = reasonPhrase; this.responseHeaders = headers ?: emptyMap() }
}

class WebResourceError(val errorCode: Int, val description: CharSequence)

open class WebViewClient {
    open fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean =
        shouldOverrideUrlLoading(view, request?.url?.toString())
    open fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean = false
    open fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {}
    open fun onPageFinished(view: WebView?, url: String?) {}
    open fun onPageCommitVisible(view: WebView?, url: String?) {}
    open fun onLoadResource(view: WebView?, url: String?) {}
    open fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? = null
    open fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {}
    open fun onReceivedHttpError(view: WebView?, request: WebResourceRequest?, errorResponse: WebResourceResponse?) {}
    open fun onReceivedSslError(view: WebView?, handler: Any?, error: Any?) {}
}

open class WebChromeClient {
    open fun onCreateWindow(view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: android.os.Message?): Boolean = false
    open fun onProgressChanged(view: WebView?, newProgress: Int) {}
    open fun onConsoleMessage(message: ConsoleMessage?): Boolean = false
    open fun onReceivedTitle(view: WebView?, title: String?) {}
    open fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean { result?.confirm(); return true }
}
class ConsoleMessage(private val msg: String) { fun message() = msg }
class JsResult { fun confirm() {}; fun cancel() {} }

class WebSettings internal constructor(private val host: FxWebEngineHost) {
    var javaScriptEnabled: Boolean = true
        set(v) { field = v; host.setJavaScriptEnabled(v) }
    var domStorageEnabled: Boolean = true
    var databaseEnabled: Boolean = true
    var mediaPlaybackRequiresUserGesture: Boolean = false
    var mixedContentMode: Int = MIXED_CONTENT_ALWAYS_ALLOW
    var userAgentString: String = DESKTOP_UA
        set(v) { field = v; host.setUserAgent(v) }
    var loadWithOverviewMode: Boolean = true
    var useWideViewPort: Boolean = true
    var javaScriptCanOpenWindowsAutomatically: Boolean = false
    var blockNetworkImage: Boolean = false
    var loadsImagesAutomatically: Boolean = true
    var cacheMode: Int = LOAD_DEFAULT
    var allowFileAccess: Boolean = false
    var allowContentAccess: Boolean = false
    var builtInZoomControls: Boolean = false
    var displayZoomControls: Boolean = false
    fun setSupportMultipleWindows(b: Boolean) {}
    fun setSupportZoom(b: Boolean) {}

    companion object {
        const val MIXED_CONTENT_ALWAYS_ALLOW = 0
        const val MIXED_CONTENT_NEVER_ALLOW = 1
        const val MIXED_CONTENT_COMPATIBILITY_MODE = 2
        const val LOAD_DEFAULT = -1
        const val LOAD_NO_CACHE = 2
        const val LOAD_CACHE_ELSE_NETWORK = 1
        const val DESKTOP_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        @JvmStatic fun getDefaultUserAgent(context: Context?): String = DESKTOP_UA
    }
}

/**
 * android.webkit.WebView implemented on an off-screen JavaFX WebEngine (WebKit).
 * Calls are marshalled to the JavaFX thread; client callbacks are delivered on the UI thread,
 * matching Android's main-thread contract.
 */
open class WebView(context: Context?) : android.view.ViewGroup(context) {
    internal val host = FxWebEngineHost(this)
    val settings: WebSettings = WebSettings(host)
    var webViewClient: WebViewClient = WebViewClient()
    var webChromeClient: WebChromeClient? = null
    val url: String? get() = host.currentUrl
    val title: String? get() = host.title
    val originalUrl: String? get() = host.currentUrl
    val progress: Int get() = host.progress

    fun loadUrl(url: String) = host.load(url, emptyMap())
    fun loadUrl(url: String, headers: Map<String, String>) = host.load(url, headers)
    fun loadData(data: String, mimeType: String?, encoding: String?) = host.loadContent(data, mimeType ?: "text/html")
    fun loadDataWithBaseURL(baseUrl: String?, data: String, mimeType: String?, encoding: String?, historyUrl: String?) = host.loadContent(data, mimeType ?: "text/html", baseUrl)
    fun evaluateJavascript(script: String, resultCallback: ValueCallback<String>?) = host.evaluate(script, resultCallback)
    fun addJavascriptInterface(obj: Any, name: String) = host.addInterface(obj, name)
    fun removeJavascriptInterface(name: String) = host.removeInterface(name)
    fun stopLoading() = host.stop()
    fun reload() = host.reload()
    fun goBack() = host.goBack()
    fun canGoBack(): Boolean = host.canGoBack()
    fun clearHistory() {}
    fun clearCache(includeDiskFiles: Boolean) {}
    fun clearFormData() {}
    fun onPause() {}
    fun onResume() {}
    fun pauseTimers() {}
    fun resumeTimers() {}
    fun destroy() = host.destroy()

    companion object {
        @JvmStatic fun setWebContentsDebuggingEnabled(enabled: Boolean) {}
    }
}

/** android.webkit.CookieManager over the JVM-wide cookie store shared with WebKit and OkHttp. */
class CookieManager private constructor() {
    fun setAcceptCookie(accept: Boolean) {}
    fun acceptCookie(): Boolean = true
    fun setAcceptThirdPartyCookies(view: WebView?, accept: Boolean) {}
    fun getCookie(url: String?): String? = url?.let { DesktopCookieStore.cookieHeader(it) }
    fun setCookie(url: String?, value: String?) { if (url != null && value != null) DesktopCookieStore.set(url, value) }
    fun setCookie(url: String?, value: String?, callback: ValueCallback<Boolean>?) { setCookie(url, value); callback?.onReceiveValue(true) }
    fun hasCookies(): Boolean = DesktopCookieStore.hasCookies()
    fun removeAllCookies(callback: ValueCallback<Boolean>?) { DesktopCookieStore.clear(); callback?.onReceiveValue(true) }
    fun removeSessionCookies(callback: ValueCallback<Boolean>?) { callback?.onReceiveValue(true) }
    @Deprecated("") fun removeAllCookie() = DesktopCookieStore.clear()
    fun flush() = DesktopCookieStore.flush()
    companion object {
        private val shared by lazy { CookieManager() }
        @JvmStatic fun getInstance(): CookieManager = shared
    }
}

object WebStorage { @JvmStatic fun getInstance() = this; fun deleteAllData() {} }
object WebViewDatabase { @JvmStatic fun getInstance(c: Context?) = this; fun clearHttpAuthUsernamePassword() {} }
