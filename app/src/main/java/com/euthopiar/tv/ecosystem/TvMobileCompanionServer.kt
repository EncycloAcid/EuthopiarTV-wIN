package com.euthopiar.tv.ecosystem

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.Base64
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Embedded LAN HTTP + RFC 6455 WebSocket server for Euthopiar Mobile <-> Android TV communication.
 * Implements the exact v1 REST + /ws contract on port 47831 (or ephemeral port 0 for tests).
 */
class TvMobileCompanionServer(
    private val validatePinAndIssueToken: suspend (pin: String, deviceName: String) -> PairResult,
    private val authenticateBearerToken: (token: String) -> AuthenticatedDevice?,
    private val onHandoff: suspend (payload: TvHandoffPayload, deviceName: String) -> Unit,
    private val onCommand: (command: TvRemoteCommand, deviceName: String) -> Unit,
    private val onConfigPush: suspend (payload: TvConfigPushPayload, deviceName: String) -> TvConfigPushResponse,
    private val currentStatusProvider: () -> TvLiveStatus,
) {
    sealed interface PairResult {
        data class Accepted(val response: TvPairResponse) : PairResult
        data class Rejected(val message: String) : PairResult
    }

    data class AuthenticatedDevice(
        val token: String,
        val deviceName: String
    )

    private class WsClientSession(
        val id: String,
        val token: String,
        val deviceName: String,
        val socket: Socket,
        val output: OutputStream,
        val writeLock: Any = Any()
    )

    companion object {
        private const val WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"
        private const val MAX_HEADER_BYTES = 16 * 1024
        private const val MAX_BODY_BYTES = 2 * 1024 * 1024
        private const val MAX_WS_FRAME_BYTES = 256 * 1024
        private const val HTTP_SOCKET_TIMEOUT_MS = 12_000

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = true
        }
    }

    private var serverSocket: ServerSocket? = null
    private var serverScope: CoroutineScope? = null
    private var acceptJob: Job? = null
    private val wsClients = ConcurrentHashMap<String, WsClientSession>()

    private val _connectedDeviceNames = MutableStateFlow<Set<String>>(emptySet())
    val connectedDeviceNames: StateFlow<Set<String>> = _connectedDeviceNames.asStateFlow()

    val listeningPort: Int
        get() = serverSocket?.localPort ?: -1

    val isRunning: Boolean
        get() = serverSocket != null && serverSocket?.isClosed == false

    fun start(port: Int = TV_COMPANION_DEFAULT_PORT): Result<Int> {
        stop()
        val socket = runCatching {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress("0.0.0.0", port), 32)
            }
        }.getOrElse { err ->
            return Result.failure(err)
        }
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
                launch { handleConnection(client) }
            }
        }
        return Result.success(socket.localPort)
    }

    fun stop() {
        disconnectAllClients()
        runCatching { acceptJob?.cancel() }
        runCatching { serverSocket?.close() }
        runCatching { serverScope?.cancel() }
        acceptJob = null
        serverSocket = null
        serverScope = null
    }

    fun broadcastStatus(status: TvLiveStatus) {
        if (wsClients.isEmpty()) return
        val envelopeJson = json.encodeToString(TvWsEnvelope(type = "status_update", status = status))
        val frame = buildUnmaskedTextFrame(envelopeJson)
        val deadIds = mutableListOf<String>()
        for ((id, client) in wsClients) {
            val ok = writeWsFrame(client, frame)
            if (!ok) deadIds.add(id)
        }
        if (deadIds.isNotEmpty()) {
            deadIds.forEach { id -> closeClient(id) }
            publishConnectedNames()
        }
    }

    fun disconnectToken(token: String) {
        val matching = wsClients.values.filter {
            MessageDigest.isEqual(it.token.toByteArray(Charsets.UTF_8), token.toByteArray(Charsets.UTF_8))
        }
        if (matching.isEmpty()) return
        matching.forEach { session ->
            writeWsFrame(session, byteArrayOf(0x88.toByte(), 0x00))
            closeClient(session.id)
        }
        publishConnectedNames()
    }

    fun disconnectAllClients() {
        val ids = wsClients.keys.toList()
        ids.forEach { id ->
            wsClients[id]?.let { session -> writeWsFrame(session, byteArrayOf(0x88.toByte(), 0x00)) }
            closeClient(id)
        }
        publishConnectedNames()
    }

    private suspend fun handleConnection(socket: Socket) {
        var keepOpenForWebSocket = false
        try {
            socket.soTimeout = HTTP_SOCKET_TIMEOUT_MS
            val input = BufferedInputStream(socket.getInputStream())
            val output = socket.getOutputStream()

            val parsed = parseHttpRequest(input)
            when (parsed) {
                is HttpParse.Empty -> return
                is HttpParse.Error -> {
                    writeJsonHttp(output, parsed.code, json.encodeToString(TvOkResponse(ok = false, error = parsed.message)))
                    return
                }
                is HttpParse.Ok -> {
                    val req = parsed.req
                    if (req.path == "/ws") {
                        keepOpenForWebSocket = handleWebSocketUpgrade(socket, input, output, req)
                        return
                    }
                    dispatchHttpRequest(output, req)
                }
            }
        } catch (_: Exception) {
            // Client closed early or socket timeout
        } finally {
            if (!keepOpenForWebSocket) {
                runCatching { socket.close() }
            }
        }
    }

    private suspend fun dispatchHttpRequest(output: OutputStream, req: ParsedRequest) {
        if (req.method == "OPTIONS") {
            writeRawHttp(output, 204, "No Content", "text/plain; charset=utf-8", ByteArray(0))
            return
        }

        if (req.path == "/api/v1/pair" && req.method == "POST") {
            val pairReq = runCatching { json.decodeFromString<TvPairRequest>(req.bodyText()) }.getOrNull()
            if (pairReq == null) {
                writeJsonHttp(output, 400, json.encodeToString(TvPairResponse(ok = false, error = "Invalid JSON payload")))
                return
            }
            when (val res = validatePinAndIssueToken(pairReq.pin, pairReq.deviceName)) {
                is PairResult.Accepted -> writeJsonHttp(output, 200, json.encodeToString(res.response))
                is PairResult.Rejected -> writeJsonHttp(output, 401, json.encodeToString(TvPairResponse(ok = false, error = res.message)))
            }
            return
        }

        val bearer = extractBearerToken(req)
        val device = bearer?.let { authenticateBearerToken(it) }
        if (device == null) {
            writeJsonHttp(output, 401, json.encodeToString(TvOkResponse(ok = false, error = "Unauthorized")))
            return
        }

        when {
            req.path == "/api/v1/ping" && req.method == "GET" -> {
                writeJsonHttp(output, 200, json.encodeToString(TvOkResponse(ok = true)))
            }
            req.path == "/api/v1/handoff" && req.method == "POST" -> {
                val payload = runCatching { json.decodeFromString<TvHandoffPayload>(req.bodyText()) }.getOrNull()
                if (payload == null) {
                    writeJsonHttp(output, 400, json.encodeToString(TvOkResponse(ok = false, error = "Invalid handoff JSON")))
                    return
                }
                writeJsonHttp(output, 200, json.encodeToString(TvOkResponse(ok = true)))
                serverScope?.launch { runCatching { onHandoff(payload, device.deviceName) } }
            }
            req.path == "/api/v1/command" && req.method == "POST" -> {
                val cmd = runCatching { json.decodeFromString<TvRemoteCommand>(req.bodyText()) }.getOrNull()
                if (cmd == null) {
                    writeJsonHttp(output, 400, json.encodeToString(TvOkResponse(ok = false, error = "Invalid command JSON")))
                    return
                }
                onCommand(cmd, device.deviceName)
                writeJsonHttp(output, 200, json.encodeToString(TvOkResponse(ok = true)))
            }
            req.path == "/api/v1/config/push" && req.method == "POST" -> {
                val cfg = runCatching { json.decodeFromString<TvConfigPushPayload>(req.bodyText()) }.getOrNull()
                if (cfg == null) {
                    writeJsonHttp(output, 400, json.encodeToString(TvConfigPushResponse(ok = false, error = "Invalid config JSON")))
                    return
                }
                val result = runCatching { onConfigPush(cfg, device.deviceName) }.getOrElse { err ->
                    TvConfigPushResponse(ok = false, error = err.message ?: "Config sync failed")
                }
                writeJsonHttp(output, 200, json.encodeToString(result))
            }
            else -> {
                writeJsonHttp(output, 404, json.encodeToString(TvOkResponse(ok = false, error = "Not found")))
            }
        }
    }

    private fun handleWebSocketUpgrade(
        socket: Socket,
        input: BufferedInputStream,
        output: OutputStream,
        req: ParsedRequest
    ): Boolean {
        val token = req.queryParams["token"]?.trim()?.takeIf { it.isNotEmpty() } ?: extractBearerToken(req)
        val device = token?.let { authenticateBearerToken(it) }
        if (device == null) {
            writeJsonHttp(output, 401, json.encodeToString(TvOkResponse(ok = false, error = "Unauthorized")))
            return false
        }
        val wsKey = req.headers["sec-websocket-key"]?.trim()?.takeIf { it.isNotEmpty() }
        if (wsKey == null) {
            writeJsonHttp(output, 400, json.encodeToString(TvOkResponse(ok = false, error = "Missing Sec-WebSocket-Key")))
            return false
        }

        val acceptHash = Base64.getEncoder().encodeToString(
            MessageDigest.getInstance("SHA-1").digest((wsKey + WS_GUID).toByteArray(Charsets.UTF_8))
        )
        val handshake = buildString {
            append("HTTP/1.1 101 Switching Protocols\r\n")
            append("Upgrade: websocket\r\n")
            append("Connection: Upgrade\r\n")
            append("Sec-WebSocket-Accept: $acceptHash\r\n")
            append("\r\n")
        }
        output.write(handshake.toByteArray(Charsets.ISO_8859_1))
        output.flush()

        runCatching { socket.soTimeout = 0 }
        val sessionId = "${device.deviceName}_${System.nanoTime()}"
        val session = WsClientSession(
            id = sessionId,
            token = device.token,
            deviceName = device.deviceName,
            socket = socket,
            output = output
        )
        wsClients[sessionId] = session
        publishConnectedNames()

        // Immediately push current TV state to newly connected client
        val initialStatus = json.encodeToString(TvWsEnvelope(type = "status_update", status = currentStatusProvider()))
        writeWsFrame(session, buildUnmaskedTextFrame(initialStatus))

        runWebSocketReadLoop(session, input)
        return true
    }

    private fun runWebSocketReadLoop(session: WsClientSession, input: BufferedInputStream) {
        val fragmentedText = ByteArrayOutputStream()
        var accumulatingText = false
        try {
            while (!session.socket.isClosed) {
                val b0 = input.read()
                if (b0 == -1) break
                val b1 = input.read()
                if (b1 == -1) break

                val fin = (b0 and 0x80) != 0
                val opcode = b0 and 0x0F
                val masked = (b1 and 0x80) != 0
                var payloadLen = (b1 and 0x7F).toLong()

                if (payloadLen == 126L) {
                    val hi = input.read()
                    val lo = input.read()
                    if (hi == -1 || lo == -1) break
                    payloadLen = ((hi shl 8) or lo).toLong()
                } else if (payloadLen == 127L) {
                    val lenBytes = readExact(input, 8) ?: break
                    payloadLen = ByteBuffer.wrap(lenBytes).long
                }
                if (payloadLen < 0L || payloadLen > MAX_WS_FRAME_BYTES) break

                val maskKey = if (masked) (readExact(input, 4) ?: break) else null
                val payload = readExact(input, payloadLen.toInt()) ?: break
                if (maskKey != null) {
                    for (i in payload.indices) {
                        payload[i] = (payload[i].toInt() xor maskKey[i % 4].toInt()).toByte()
                    }
                }

                when (opcode) {
                    0x8 -> { // Close
                        writeWsFrame(session, byteArrayOf(0x88.toByte(), 0x00))
                        break
                    }
                    0x9 -> { // Ping -> Pong
                        writeWsFrame(session, buildUnmaskedFrame(0xA, payload))
                    }
                    0xA -> Unit // Pong
                    0x1 -> { // Text
                        if (fin) {
                            handleWebSocketText(session, payload.toString(Charsets.UTF_8))
                            accumulatingText = false
                            fragmentedText.reset()
                        } else {
                            fragmentedText.reset()
                            fragmentedText.write(payload)
                            accumulatingText = true
                        }
                    }
                    0x0 -> { // Continuation
                        if (accumulatingText) {
                            if (fragmentedText.size() + payload.size > MAX_WS_FRAME_BYTES) break
                            fragmentedText.write(payload)
                            if (fin) {
                                handleWebSocketText(session, fragmentedText.toByteArray().toString(Charsets.UTF_8))
                                accumulatingText = false
                                fragmentedText.reset()
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Client disconnected
        } finally {
            closeClient(session.id)
            publishConnectedNames()
        }
    }

    private fun handleWebSocketText(session: WsClientSession, text: String) {
        val env = runCatching { json.decodeFromString<TvWsEnvelope>(text) }.getOrNull() ?: return
        if (env.type == "command") {
            env.command?.let { cmd -> onCommand(cmd, session.deviceName) }
        }
    }

    private fun publishConnectedNames() {
        _connectedDeviceNames.value = wsClients.values.map { it.deviceName }.toSet()
    }

    private fun closeClient(id: String) {
        val removed = wsClients.remove(id) ?: return
        runCatching { removed.socket.close() }
    }

    private fun writeWsFrame(session: WsClientSession, frame: ByteArray): Boolean {
        return synchronized(session.writeLock) {
            try {
                session.output.write(frame)
                session.output.flush()
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun buildUnmaskedTextFrame(text: String): ByteArray =
        buildUnmaskedFrame(0x1, text.toByteArray(Charsets.UTF_8))

    private fun buildUnmaskedFrame(opcode: Int, payload: ByteArray): ByteArray {
        val len = payload.size
        val header = when {
            len <= 125 -> byteArrayOf((0x80 or opcode).toByte(), len.toByte())
            len <= 65_535 -> byteArrayOf(
                (0x80 or opcode).toByte(),
                126.toByte(),
                ((len ushr 8) and 0xFF).toByte(),
                (len and 0xFF).toByte()
            )
            else -> byteArrayOf(
                (0x80 or opcode).toByte(),
                127.toByte(),
                0, 0, 0, 0,
                ((len ushr 24) and 0xFF).toByte(),
                ((len ushr 16) and 0xFF).toByte(),
                ((len ushr 8) and 0xFF).toByte(),
                (len and 0xFF).toByte()
            )
        }
        return header + payload
    }

    private fun extractBearerToken(req: ParsedRequest): String? {
        val auth = req.headers["authorization"] ?: return null
        if (!auth.startsWith("Bearer ", ignoreCase = true)) return null
        return auth.substring(7).trim().takeIf { it.isNotEmpty() }
    }

    private data class ParsedRequest(
        val method: String,
        val path: String,
        val queryParams: Map<String, String>,
        val headers: Map<String, String>,
        val bodyBytes: ByteArray
    ) {
        fun bodyText(): String = bodyBytes.toString(Charsets.UTF_8)
    }

    private sealed interface HttpParse {
        data object Empty : HttpParse
        data class Ok(val req: ParsedRequest) : HttpParse
        data class Error(val code: Int, val message: String) : HttpParse
    }

    private fun parseHttpRequest(input: BufferedInputStream): HttpParse {
        val headerBuf = ByteArrayOutputStream()
        var matched = 0
        while (headerBuf.size() <= MAX_HEADER_BYTES) {
            val b = input.read()
            if (b == -1) return if (headerBuf.size() == 0) HttpParse.Empty else HttpParse.Error(400, "Incomplete request")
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
        if (matched != 4) return HttpParse.Error(413, "Headers too large")

        val lines = headerBuf.toString(Charsets.ISO_8859_1.name()).split("\r\n").filter { it.isNotEmpty() }
        if (lines.isEmpty()) return HttpParse.Empty
        val parts = lines.first().split(" ")
        if (parts.size < 2) return HttpParse.Error(400, "Malformed request line")

        val method = parts[0].uppercase(Locale.US)
        val rawTarget = parts[1]
        val path = rawTarget.substringBefore("?").ifBlank { "/" }
        val queryParams = parseQueryParams(rawTarget.substringAfter("?", ""))
        val headers = mutableMapOf<String, String>()
        for (i in 1 until lines.size) {
            val idx = lines[i].indexOf(':')
            if (idx > 0) {
                headers[lines[i].substring(0, idx).trim().lowercase(Locale.US)] = lines[i].substring(idx + 1).trim()
            }
        }

        val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
        if (contentLength < 0) return HttpParse.Error(400, "Invalid Content-Length")
        if (contentLength > MAX_BODY_BYTES) return HttpParse.Error(413, "Payload exceeds limit")

        val body = if (contentLength > 0) (readExact(input, contentLength) ?: return HttpParse.Error(400, "Truncated body")) else ByteArray(0)
        return HttpParse.Ok(ParsedRequest(method, path, queryParams, headers, body))
    }

    private fun readExact(input: BufferedInputStream, length: Int): ByteArray? {
        if (length == 0) return ByteArray(0)
        val data = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = input.read(data, offset, length - offset)
            if (read == -1) return null
            offset += read
        }
        return data
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        val result = mutableMapOf<String, String>()
        query.split("&").forEach { pair ->
            if (pair.isBlank()) return@forEach
            val idx = pair.indexOf('=')
            val rawK = if (idx >= 0) pair.substring(0, idx) else pair
            val rawV = if (idx >= 0) pair.substring(idx + 1) else ""
            val k = runCatching { URLDecoder.decode(rawK, "UTF-8") }.getOrDefault(rawK)
            val v = runCatching { URLDecoder.decode(rawV, "UTF-8") }.getOrDefault(rawV)
            if (k.isNotBlank()) result[k] = v
        }
        return result
    }

    private fun writeJsonHttp(output: OutputStream, code: Int, body: String) {
        val statusText = when (code) {
            200 -> "OK"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            404 -> "Not Found"
            413 -> "Payload Too Large"
            else -> "Error"
        }
        writeRawHttp(output, code, statusText, "application/json; charset=utf-8", body.toByteArray(Charsets.UTF_8))
    }

    private fun writeRawHttp(output: OutputStream, code: Int, reason: String, contentType: String, bodyBytes: ByteArray) {
        val headers = buildString {
            append("HTTP/1.1 $code $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bodyBytes.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Headers: Content-Type, Authorization\r\n")
            append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
            append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }
        try {
            output.write(headers.toByteArray(Charsets.ISO_8859_1))
            if (bodyBytes.isNotEmpty()) output.write(bodyBytes)
            output.flush()
        } catch (_: IOException) {
        }
    }
}
