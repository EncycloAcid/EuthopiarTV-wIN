package com.euthopiar.tv.companion

import com.euthopiar.tv.ecosystem.TvMobileCompanionServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.security.MessageDigest
import java.util.Locale

data class HttpRequest(
    val method: String,
    val path: String,
    val queryParams: Map<String, String>,
    val headers: Map<String, String>,
    val bodyBytes: ByteArray
) {
    fun bodyText(): String = bodyBytes.toString(Charsets.UTF_8)
}

data class HttpResponse(
    val statusCode: Int,
    val statusText: String,
    val contentType: String,
    val bodyBytes: ByteArray,
    val extraHeaders: Map<String, String> = emptyMap()
) {
    companion object {
        fun json(statusCode: Int, body: String): HttpResponse = HttpResponse(
            statusCode = statusCode,
            statusText = reasonPhrase(statusCode),
            contentType = "application/json; charset=utf-8",
            bodyBytes = body.toByteArray(Charsets.UTF_8)
        )

        fun html(statusCode: Int, body: String): HttpResponse = HttpResponse(
            statusCode = statusCode,
            statusText = reasonPhrase(statusCode),
            contentType = "text/html; charset=utf-8",
            bodyBytes = body.toByteArray(Charsets.UTF_8)
        )

        fun downloadJson(filename: String, body: String): HttpResponse = HttpResponse(
            statusCode = 200,
            statusText = "OK",
            contentType = "application/json; charset=utf-8",
            bodyBytes = body.toByteArray(Charsets.UTF_8),
            extraHeaders = mapOf(
                "Content-Disposition" to "attachment; filename=\"$filename\""
            )
        )

        fun bytes(statusCode: Int, contentType: String, bodyBytes: ByteArray): HttpResponse = HttpResponse(
            statusCode = statusCode,
            statusText = reasonPhrase(statusCode),
            contentType = contentType,
            bodyBytes = bodyBytes
        )

        fun text(statusCode: Int, body: String): HttpResponse = HttpResponse(
            statusCode = statusCode,
            statusText = reasonPhrase(statusCode),
            contentType = "text/plain; charset=utf-8",
            bodyBytes = body.toByteArray(Charsets.UTF_8)
        )

        private fun reasonPhrase(code: Int): String = when (code) {
            200 -> "OK"
            204 -> "No Content"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            404 -> "Not Found"
            405 -> "Method Not Allowed"
            409 -> "Conflict"
            413 -> "Payload Too Large"
            422 -> "Unprocessable Entity"
            429 -> "Too Many Requests"
            else -> "Internal Server Error"
        }
    }
}

class TvCompanionHttpServer(
    private val sessionToken: String,
    private val onHandleRequest: suspend (HttpRequest) -> HttpResponse
) {
    companion object {
        private const val MAX_HEADER_BYTES = 16 * 1024
        private const val MAX_STANDARD_BODY_BYTES = 512 * 1024
        private const val MAX_BACKUP_BODY_BYTES = 16 * 1024 * 1024
        private const val SOCKET_TIMEOUT_MS = 12_000

        private const val MAX_FAILED_AUTH_PER_IP = 5
        private const val MAX_FAILED_AUTH_PER_SESSION = 15
        private const val AUTH_FAILURE_WINDOW_MS = 2 * 60 * 1000L
        private const val AUTH_LOCKOUT_DURATION_MS = 60 * 1000L
        private const val MAX_TRACKED_AUTH_IPS = 256
    }

    private class AuthRateLimiter(
        private val clockMs: () -> Long = System::currentTimeMillis
    ) {
        private class AttemptBucket {
            val failureTimestamps = ArrayDeque<Long>()
            var lockedUntilMs: Long = 0L
        }

        private val lock = Any()
        private val sessionBucket = AttemptBucket()
        private val ipBuckets = HashMap<String, AttemptBucket>()

        fun isLockedOut(remoteAddress: String): Boolean {
            val now = clockMs()
            val key = TvMobileCompanionServer.normalizeRemoteAddress(remoteAddress)
            synchronized(lock) {
                pruneBucket(sessionBucket, now)
                val ipBucket = ipBuckets[key]
                if (ipBucket != null) pruneBucket(ipBucket, now)
                return sessionBucket.lockedUntilMs > now || (ipBucket?.lockedUntilMs ?: 0L) > now
            }
        }

        fun recordFailure(remoteAddress: String): Boolean {
            val now = clockMs()
            val key = TvMobileCompanionServer.normalizeRemoteAddress(remoteAddress)
            synchronized(lock) {
                pruneStaleIpBuckets(now)
                val ipLocked = recordIntoBucket(ipBuckets.getOrPut(key) { AttemptBucket() }, now, MAX_FAILED_AUTH_PER_IP)
                val sessionLocked = recordIntoBucket(sessionBucket, now, MAX_FAILED_AUTH_PER_SESSION)
                return ipLocked || sessionLocked
            }
        }

        fun recordSuccess(remoteAddress: String) {
            val key = TvMobileCompanionServer.normalizeRemoteAddress(remoteAddress)
            synchronized(lock) {
                ipBuckets.remove(key)
                sessionBucket.failureTimestamps.clear()
                sessionBucket.lockedUntilMs = 0L
            }
        }

        fun reset() {
            synchronized(lock) {
                ipBuckets.clear()
                sessionBucket.failureTimestamps.clear()
                sessionBucket.lockedUntilMs = 0L
            }
        }

        private fun pruneBucket(bucket: AttemptBucket, now: Long) {
            if (bucket.lockedUntilMs > 0L && bucket.lockedUntilMs <= now) {
                bucket.lockedUntilMs = 0L
            }
            val cutoff = now - AUTH_FAILURE_WINDOW_MS
            while (bucket.failureTimestamps.isNotEmpty() && bucket.failureTimestamps.first() < cutoff) {
                bucket.failureTimestamps.removeFirst()
            }
        }

        private fun recordIntoBucket(bucket: AttemptBucket, now: Long, maxAttempts: Int): Boolean {
            pruneBucket(bucket, now)
            bucket.failureTimestamps.addLast(now)
            return if (bucket.failureTimestamps.size >= maxAttempts) {
                bucket.lockedUntilMs = now + AUTH_LOCKOUT_DURATION_MS
                bucket.failureTimestamps.clear()
                true
            } else {
                false
            }
        }

        private fun pruneStaleIpBuckets(now: Long) {
            if (ipBuckets.size <= MAX_TRACKED_AUTH_IPS) return
            val iter = ipBuckets.entries.iterator()
            while (iter.hasNext()) {
                val entry = iter.next()
                pruneBucket(entry.value, now)
                if (entry.value.lockedUntilMs <= now && entry.value.failureTimestamps.isEmpty()) {
                    iter.remove()
                }
            }
        }
    }

    private var serverSocket: ServerSocket? = null
    private var serverScope: CoroutineScope? = null
    private var acceptJob: Job? = null
    private val authRateLimiter = AuthRateLimiter()

    val listeningPort: Int
        get() = serverSocket?.localPort ?: -1

    fun start(preferredPorts: IntRange = 8765..8799): Result<Int> {
        stop()
        authRateLimiter.reset()
        val socket = bindAvailableSocket(preferredPorts)
            ?: return Result.failure(IllegalStateException("Could not bind a local HTTP port"))
        serverSocket = socket
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        serverScope = scope
        acceptJob = scope.launch {
            while (isActive && !socket.isClosed) {
                val client = try {
                    socket.accept()
                } catch (_: Exception) {
                    break
                }
                launch {
                    handleClient(client)
                }
            }
        }
        return Result.success(socket.localPort)
    }

    fun stop() {
        authRateLimiter.reset()
        runCatching { acceptJob?.cancel() }
        runCatching { serverSocket?.close() }
        runCatching { serverScope?.cancel() }
        acceptJob = null
        serverSocket = null
        serverScope = null
    }

    fun isTokenValid(provided: String?): Boolean {
        if (provided.isNullOrBlank()) return false
        return MessageDigest.isEqual(
            sessionToken.toByteArray(Charsets.UTF_8),
            provided.trim().toByteArray(Charsets.UTF_8)
        )
    }

    private fun bindAvailableSocket(preferredPorts: IntRange): ServerSocket? {
        for (port in preferredPorts) {
            val bound = runCatching {
                ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(port), 16)
                }
            }.getOrNull()
            if (bound != null) return bound
        }
        return runCatching {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(0), 16)
            }
        }.getOrNull()
    }

    private suspend fun handleClient(socket: Socket) {
        try {
            socket.soTimeout = SOCKET_TIMEOUT_MS
            val input = BufferedInputStream(socket.getInputStream())
            val output = socket.getOutputStream()
            val remoteAddress = TvMobileCompanionServer.normalizeRemoteAddress(socket.inetAddress?.hostAddress)

            val parsed = parseHttpRequest(input)
            val requestOrigin = (parsed as? ParseResult.Ok)?.request?.headers?.get("origin")
            val response = when (parsed) {
                is ParseResult.Ok -> {
                    val req = parsed.request
                    if (req.method == "OPTIONS") {
                        HttpResponse(204, "No Content", "text/plain; charset=utf-8", ByteArray(0))
                    } else if (authRateLimiter.isLockedOut(remoteAddress)) {
                        if (req.path.startsWith("/api/")) {
                            HttpResponse.json(
                                429,
                                """{"error":"Too many failed authentication attempts. Wait 60s and reopen the QR code on your TV."}"""
                            )
                        } else {
                            HttpResponse.html(429, rateLimitedHtml())
                        }
                    } else if (!isAuthorized(req)) {
                        val locked = authRateLimiter.recordFailure(remoteAddress)
                        if (locked) {
                            if (req.path.startsWith("/api/")) {
                                HttpResponse.json(
                                    429,
                                    """{"error":"Too many failed authentication attempts. Wait 60s and reopen the QR code on your TV."}"""
                                )
                            } else {
                                HttpResponse.html(429, rateLimitedHtml())
                            }
                        } else if (req.path.startsWith("/api/")) {
                            HttpResponse.json(401, """{"error":"Session expired or invalid token. Scan the QR code on your TV again."}""")
                        } else {
                            HttpResponse.html(401, unauthorizedHtml())
                        }
                    } else {
                        authRateLimiter.recordSuccess(remoteAddress)
                        runCatching { onHandleRequest(req) }.getOrElse { err ->
                            HttpResponse.json(
                                500,
                                """{"error":"${escapeJson(err.message ?: "Unexpected server error")}"}"""
                            )
                        }
                    }
                }
                is ParseResult.Error -> {
                    HttpResponse.json(parsed.code, """{"error":"${escapeJson(parsed.message)}"}""")
                }
                ParseResult.Empty -> return
            }

            writeHttpResponse(output, response, requestOrigin)
        } catch (_: Exception) {
            // Connection reset or timeout by mobile browser
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun isAuthorized(req: HttpRequest): Boolean {
        val headerToken = req.headers["x-session-token"]
        val queryToken = req.queryParams["token"]
        return isTokenValid(headerToken) || isTokenValid(queryToken)
    }

    private sealed interface ParseResult {
        data object Empty : ParseResult
        data class Ok(val request: HttpRequest) : ParseResult
        data class Error(val code: Int, val message: String) : ParseResult
    }

    private fun parseHttpRequest(input: BufferedInputStream): ParseResult {
        val headerBuf = ByteArrayOutputStream()
        var matched = 0
        while (headerBuf.size() <= MAX_HEADER_BYTES) {
            val b = input.read()
            if (b == -1) {
                return if (headerBuf.size() == 0) ParseResult.Empty else ParseResult.Error(400, "Incomplete HTTP request")
            }
            headerBuf.write(b)
            matched = when {
                matched == 0 && b == '\r'.code -> 1
                matched == 1 && b == '\n'.code -> 2
                matched == 2 && b == '\r'.code -> 3
                matched == 3 && b == '\n'.code -> 4
                b == '\r'.code -> 1
                else -> 0
            }
            if (matched == 4) break
        }
        if (matched != 4) {
            return ParseResult.Error(413, "HTTP headers exceed limit")
        }

        val headerText = headerBuf.toString(Charsets.ISO_8859_1.name())
        val lines = headerText.split("\r\n").filter { it.isNotEmpty() }
        if (lines.isEmpty()) return ParseResult.Empty

        val requestParts = lines.first().split(" ")
        if (requestParts.size < 2) return ParseResult.Error(400, "Malformed request line")

        val method = requestParts[0].uppercase(Locale.US)
        if (method != "GET" && method != "POST" && method != "OPTIONS") {
            return ParseResult.Error(405, "Method $method not allowed")
        }
        val rawTarget = requestParts[1]
        val path = rawTarget.substringBefore("?").ifBlank { "/" }
        val queryString = rawTarget.substringAfter("?", "")
        val queryParams = parseQueryParams(queryString)

        val headers = mutableMapOf<String, String>()
        for (i in 1 until lines.size) {
            val idx = lines[i].indexOf(':')
            if (idx > 0) {
                val k = lines[i].substring(0, idx).trim().lowercase(Locale.US)
                val v = lines[i].substring(idx + 1).trim()
                headers[k] = v
            }
        }

        val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
        if (contentLength < 0) return ParseResult.Error(400, "Invalid Content-Length")

        val maxAllowed = if (path.startsWith("/api/backup/") || path == "/api/commit") {
            MAX_BACKUP_BODY_BYTES
        } else {
            MAX_STANDARD_BODY_BYTES
        }
        if (contentLength > maxAllowed) {
            return ParseResult.Error(413, "Request payload exceeds limit")
        }

        val body = if (contentLength > 0) {
            val data = ByteArray(contentLength)
            var offset = 0
            while (offset < contentLength) {
                val read = input.read(data, offset, contentLength - offset)
                if (read == -1) return ParseResult.Error(400, "Unexpected end of request body")
                offset += read
            }
            data
        } else {
            ByteArray(0)
        }

        return ParseResult.Ok(HttpRequest(method, path, queryParams, headers, body))
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        val result = mutableMapOf<String, String>()
        query.split("&").forEach { pair ->
            if (pair.isBlank()) return@forEach
            val idx = pair.indexOf('=')
            val key = if (idx >= 0) pair.substring(0, idx) else pair
            val value = if (idx >= 0) pair.substring(idx + 1) else ""
            val decodedKey = runCatching { URLDecoder.decode(key, "UTF-8") }.getOrDefault(key)
            val decodedVal = runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
            if (decodedKey.isNotBlank()) result[decodedKey] = decodedVal
        }
        return result
    }

    private fun writeHttpResponse(
        output: OutputStream,
        response: HttpResponse,
        requestOrigin: String? = null
    ) {
        val allowedOrigin = TvMobileCompanionServer.resolveAllowedCorsOrigin(requestOrigin)
        val sb = StringBuilder()
        sb.append("HTTP/1.1 ").append(response.statusCode).append(' ').append(response.statusText).append("\r\n")
        sb.append("Content-Type: ").append(response.contentType).append("\r\n")
        sb.append("Content-Length: ").append(response.bodyBytes.size).append("\r\n")
        if (allowedOrigin != null) {
            sb.append("Access-Control-Allow-Origin: ").append(allowedOrigin).append("\r\n")
            sb.append("Vary: Origin\r\n")
            sb.append("Access-Control-Allow-Headers: Content-Type, X-Session-Token, Authorization\r\n")
            sb.append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
        } else if (!requestOrigin.isNullOrBlank()) {
            sb.append("Vary: Origin\r\n")
        }
        sb.append("Cache-Control: no-store, no-cache, must-revalidate\r\n")
        sb.append("X-Content-Type-Options: nosniff\r\n")
        sb.append("X-Frame-Options: DENY\r\n")
        sb.append("Content-Security-Policy: default-src 'self' 'unsafe-inline'; connect-src 'self'; img-src 'self' data:; frame-ancestors 'none'\r\n")
        sb.append("Connection: close\r\n")
        response.extraHeaders.forEach { (k, v) ->
            sb.append(k).append(": ").append(v).append("\r\n")
        }
        sb.append("\r\n")
        output.write(sb.toString().toByteArray(Charsets.ISO_8859_1))
        if (response.bodyBytes.isNotEmpty()) {
            output.write(response.bodyBytes)
        }
        output.flush()
    }

    private fun escapeJson(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ")

    private fun unauthorizedHtml(): String = """
        <!doctype html>
        <html lang="en">
        <head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
        <title>Euthopiar TV · Session Expired</title>
        <style>body{margin:0;min-height:100vh;display:grid;place-items:center;background:#09090D;color:#fff;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;padding:24px;text-align:center}.card{max-width:360px;padding:28px;border-radius:22px;background:rgba(255,255,255,.06);border:1px solid rgba(255,255,255,.14)}h1{margin:0 0 10px;font-size:20px;font-weight:600}p{margin:0;font-size:14px;line-height:1.5;color:rgba(255,255,255,.64)}</style>
        </head><body><div class="card"><h1>Session Expired</h1><p>This pairing link is no longer active. Open Manage from Phone on your TV and scan the fresh QR code to continue.</p></div></body></html>
    """.trimIndent()

    private fun rateLimitedHtml(): String = """
        <!doctype html>
        <html lang="en">
        <head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
        <title>Euthopiar TV · Too Many Requests</title>
        <style>body{margin:0;min-height:100vh;display:grid;place-items:center;background:#09090D;color:#fff;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',sans-serif;padding:24px;text-align:center}.card{max-width:360px;padding:28px;border-radius:22px;background:rgba(255,255,255,.06);border:1px solid rgba(255,255,255,.14)}h1{margin:0 0 10px;font-size:20px;font-weight:600}p{margin:0;font-size:14px;line-height:1.5;color:rgba(255,255,255,.64)}</style>
        </head><body><div class="card"><h1>Too Many Attempts</h1><p>Wait 60 seconds and reopen the QR portal on your TV to generate a fresh link.</p></div></body></html>
    """.trimIndent()
}
