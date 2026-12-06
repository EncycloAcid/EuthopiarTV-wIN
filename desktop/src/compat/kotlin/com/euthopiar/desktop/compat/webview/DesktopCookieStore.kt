package com.euthopiar.desktop.compat.webview

import com.euthopiar.desktop.compat.DesktopPaths
import java.io.File
import java.net.CookieHandler
import java.net.CookiePolicy
import java.net.HttpCookie
import java.net.URI

/**
 * One cookie store for the whole process: JavaFX WebKit uses it through [CookieHandler],
 * OkHttp through WebViewCookieJar -> android.webkit.CookieManager. Persisted between runs so
 * Cloudflare clearance cookies survive restarts, like Android's CookieManager.
 */
object DesktopCookieStore {
    private val manager = java.net.CookieManager(null, CookiePolicy.ACCEPT_ALL)
    private val file = File(DesktopPaths.files, "cookies.txt")

    init {
        load()
        CookieHandler.setDefault(manager)
    }

    fun install() { /* triggers init */ }

    fun cookieHeader(url: String): String? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val cookies = manager.cookieStore.get(uri).filter { !it.hasExpired() }
        return cookies.takeIf { it.isNotEmpty() }?.joinToString("; ") { "${it.name}=${it.value}" }
    }

    fun set(url: String, value: String) {
        val uri = runCatching { URI(url) }.getOrNull() ?: return
        runCatching { HttpCookie.parse("Set-Cookie: $value") }.getOrNull()?.forEach { c ->
            if (c.domain == null) c.domain = uri.host
            if (c.path == null) c.path = "/"
            manager.cookieStore.add(URI(uri.scheme ?: "https", uri.host, null, null), c)
        }
    }

    fun hasCookies() = manager.cookieStore.cookies.isNotEmpty()
    fun clear() { manager.cookieStore.removeAll(); flush() }

    @Synchronized fun flush() {
        runCatching {
            file.writeText(manager.cookieStore.cookies.filter { !it.hasExpired() }.joinToString("\n") { c ->
                listOf(c.domain ?: "", c.path ?: "/", c.name, c.value, c.maxAge.toString(), c.secure.toString()).joinToString("\t")
            })
        }
    }

    private fun load() {
        if (!file.exists()) return
        runCatching {
            file.readLines().forEach { line ->
                val p = line.split('\t')
                if (p.size < 6) return@forEach
                val c = HttpCookie(p[2], p[3]).apply { domain = p[0]; path = p[1]; maxAge = p[4].toLongOrNull() ?: -1; secure = p[5].toBoolean(); version = 0 }
                val host = p[0].trimStart('.')
                manager.cookieStore.add(URI("https", host, null, null), c)
            }
        }
    }
}
