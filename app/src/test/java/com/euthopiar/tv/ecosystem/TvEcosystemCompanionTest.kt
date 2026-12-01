package com.euthopiar.tv.ecosystem

import com.euthopiar.core.model.MediaType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.security.MessageDigest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

class TvEcosystemCompanionTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = true }
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    private var server: TvMobileCompanionServer? = null
    private var udpResponder: TvLanDiscoveryResponder? = null

    @After
    fun tearDown() {
        udpResponder?.stop()
        udpResponder = null
        server?.stop()
        server = null
    }

    @Test
    fun ecosystemHelpers_normalizeMediaTypesUrlsAndDebridProviders() {
        assertEquals(MediaType.TV_SERIES, normalizeHandoffMediaType("SERIES"))
        assertEquals(MediaType.TV_SERIES, normalizeHandoffMediaType("tv_series"))
        assertEquals(MediaType.ANIME, normalizeHandoffMediaType("ANIME"))
        assertEquals(MediaType.LIVE_TV, normalizeHandoffMediaType("LIVE_TV"))
        assertEquals(MediaType.MOVIE, normalizeHandoffMediaType("MOVIE"))

        assertTrue(isLoopbackOrLocalUrl("http://127.0.0.1:8080/video.mp4"))
        assertTrue(isLoopbackOrLocalUrl("http://localhost:8080/stream.m3u8"))
        assertTrue(isLoopbackOrLocalUrl("http://[::1]:9000/test.mp4"))
        assertTrue(isLoopbackOrLocalUrl("file:///storage/emulated/0/movie.mp4"))
        assertTrue(isLoopbackOrLocalUrl("content://media/external/video/1"))
        assertFalse(isLoopbackOrLocalUrl("https://cdn.example.com/master.m3u8"))

        assertEquals("realdebrid", normalizeDebridProviderId("REAL_DEBRID"))
        assertEquals("alldebrid", normalizeDebridProviderId("ALL_DEBRID"))
        assertEquals("torbox", normalizeDebridProviderId("TOR_BOX"))
        assertEquals("torbox", normalizeDebridProviderId("torbox"))

        assertEquals(
            "euthopiar-tv://pair?host=192.168.1.42&port=47831&pin=123456&name=Living%20Room%20TV",
            buildPairingQrPayload("192.168.1.42", 47831, "123456", "Living Room TV")
        )
        assertEquals("", buildPairingQrPayload(null, 47831, "123456", "Living Room TV"))
    }

    @Test
    fun companionServer_fullRestAndWebSocketLifecycle_behavesPerContract() {
        val activePin = "482910"
        val issuedToken = "9f8e7d6c5b4a3928172635445566778899aabbccddeeff001122334455667788"
        var tokenRevoked = false

        val lastHandoff = AtomicReference<TvHandoffPayload?>()
        val lastCommand = AtomicReference<TvRemoteCommand?>()
        val lastConfig = AtomicReference<TvConfigPushPayload?>()
        val liveStatus = AtomicReference(
            TvLiveStatus(
                isPlaying = true,
                mediaId = "tt0944947",
                title = "Game of Thrones",
                episodeTitle = "Winter Is Coming",
                seasonNumber = 1,
                episodeNumber = 1,
                positionMs = 430_000L,
                durationMs = 3_600_000L,
                activeInputFocused = false
            )
        )

        val srv = TvMobileCompanionServer(
            validatePinAndIssueToken = { pin, deviceName ->
                if (pin == activePin) {
                    TvMobileCompanionServer.PairResult.Accepted(
                        TvPairResponse(
                            ok = true,
                            token = issuedToken,
                            tvId = "tv-uuid-1234",
                            tvName = "Living Room TV",
                            error = null
                        )
                    )
                } else {
                    TvMobileCompanionServer.PairResult.Rejected("Invalid pairing PIN")
                }
            },
            authenticateBearerToken = { candidate ->
                if (!tokenRevoked && MessageDigest.isEqual(candidate.toByteArray(), issuedToken.toByteArray())) {
                    TvMobileCompanionServer.AuthenticatedDevice(token = issuedToken, deviceName = "Google Pixel 8")
                } else {
                    null
                }
            },
            onHandoff = { payload, _ -> lastHandoff.set(payload) },
            onCommand = { cmd, _ -> lastCommand.set(cmd) },
            onConfigPush = { cfg, _ ->
                lastConfig.set(cfg)
                TvConfigPushResponse(ok = true, reposAdded = cfg.repoUrls.size, addonsAdded = cfg.stremioAddonUrls.size, debridUpdated = cfg.debridEnabled == true)
            },
            currentStatusProvider = { liveStatus.get() }
        )
        server = srv
        val port = srv.start(0).getOrThrow()
        val baseUrl = "http://127.0.0.1:$port"

        // 1. Unauthenticated /ping -> 401
        val unauthPing = httpClient.newCall(Request.Builder().url("$baseUrl/api/v1/ping").build()).execute()
        assertEquals(401, unauthPing.code)
        unauthPing.close()

        // 2. Wrong PIN -> 401
        val badPairBody = json.encodeToString(TvPairRequest(pin = "000000", deviceName = "Pixel"))
        val badPairResp = httpClient.newCall(
            Request.Builder().url("$baseUrl/api/v1/pair").post(badPairBody.toRequestBody(jsonMedia)).build()
        ).execute()
        assertEquals(401, badPairResp.code)
        assertFalse(json.decodeFromString<TvPairResponse>(badPairResp.body!!.string()).ok)
        badPairResp.close()

        // 3. Valid PIN -> 200 with bearer token
        val goodPairBody = json.encodeToString(TvPairRequest(pin = activePin, deviceName = "Google Pixel 8"))
        val goodPairResp = httpClient.newCall(
            Request.Builder().url("$baseUrl/api/v1/pair").post(goodPairBody.toRequestBody(jsonMedia)).build()
        ).execute()
        assertEquals(200, goodPairResp.code)
        val parsedPair = json.decodeFromString<TvPairResponse>(goodPairResp.body!!.string())
        assertTrue(parsedPair.ok)
        assertEquals(issuedToken, parsedPair.token)
        assertEquals("Living Room TV", parsedPair.tvName)
        goodPairResp.close()

        // 4. Authenticated /ping -> 200
        val authPing = httpClient.newCall(
            Request.Builder().url("$baseUrl/api/v1/ping").header("Authorization", "Bearer $issuedToken").build()
        ).execute()
        assertEquals(200, authPing.code)
        authPing.close()

        // 5. Handoff -> 200
        val handoffPayload = TvHandoffPayload(
            mediaId = "tt0944947",
            title = "Game of Thrones",
            mediaType = "SERIES",
            provider = "CineStream",
            seasonNumber = 1,
            episodeNumber = 1,
            positionMs = 425_000L,
            streamUrl = "https://cdn.example.com/master.m3u8",
            isM3u8 = true
        )
        val handoffResp = httpClient.newCall(
            Request.Builder()
                .url("$baseUrl/api/v1/handoff")
                .header("Authorization", "Bearer $issuedToken")
                .post(json.encodeToString(handoffPayload).toRequestBody(jsonMedia))
                .build()
        ).execute()
        assertEquals(200, handoffResp.code)
        handoffResp.close()

        // Wait briefly for async handoff dispatch
        var waitAttempts = 0
        while (lastHandoff.get() == null && waitAttempts < 30) {
            Thread.sleep(20)
            waitAttempts++
        }
        assertEquals("tt0944947", lastHandoff.get()?.mediaId)

        // 6. Config push -> 200
        val cfgPayload = TvConfigPushPayload(
            repoUrls = listOf("https://example.com/repos.json"),
            stremioAddonUrls = listOf("https://torrentio.strem.fun/manifest.json"),
            activeDebridProvider = "REAL_DEBRID",
            realDebridApiKey = "rd_secret_key",
            debridEnabled = true
        )
        val cfgResp = httpClient.newCall(
            Request.Builder()
                .url("$baseUrl/api/v1/config/push")
                .header("Authorization", "Bearer $issuedToken")
                .post(json.encodeToString(cfgPayload).toRequestBody(jsonMedia))
                .build()
        ).execute()
        assertEquals(200, cfgResp.code)
        val cfgParsed = json.decodeFromString<TvConfigPushResponse>(cfgResp.body!!.string())
        assertTrue(cfgParsed.ok)
        assertEquals(1, cfgParsed.reposAdded)
        assertEquals(1, cfgParsed.addonsAdded)
        assertTrue(cfgParsed.debridUpdated)
        cfgResp.close()

        // 7. WebSocket handshake rejected on invalid token
        val badWsLatch = CountDownLatch(1)
        var badWsCode = 0
        httpClient.newWebSocket(
            Request.Builder().url("ws://127.0.0.1:$port/ws?token=invalid").build(),
            object : WebSocketListener() {
                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    badWsCode = response?.code ?: -1
                    badWsLatch.countDown()
                }
            }
        )
        assertTrue(badWsLatch.await(3, TimeUnit.SECONDS))
        assertEquals(401, badWsCode)

        // 8. WebSocket handshake succeeds with valid token, receives status_update, sends remote command
        val wsStatusLatch = CountDownLatch(1)
        val wsCmdLatch = CountDownLatch(1)
        val receivedStatus = AtomicReference<TvLiveStatus?>()
        val srvWithCmdSignal = srv
        val ws = httpClient.newWebSocket(
            Request.Builder().url("ws://127.0.0.1:$port/ws?token=$issuedToken").build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    val cmdEnv = json.encodeToString(
                        TvWsEnvelope(type = "command", command = TvRemoteCommand(command = "seek_relative", valueMs = 10_000L))
                    )
                    webSocket.send(cmdEnv)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val env = json.decodeFromString<TvWsEnvelope>(text)
                    if (env.type == "status_update" && env.status != null) {
                        receivedStatus.set(env.status)
                        wsStatusLatch.countDown()
                    }
                }
            }
        )
        assertTrue(wsStatusLatch.await(3, TimeUnit.SECONDS))
        assertNotNull(receivedStatus.get())
        assertEquals("Game of Thrones", receivedStatus.get()?.title)
        assertEquals(1, receivedStatus.get()?.seasonNumber)

        var cmdWait = 0
        while (lastCommand.get() == null && cmdWait < 40) {
            Thread.sleep(25)
            cmdWait++
        }
        assertEquals("seek_relative", lastCommand.get()?.command)
        assertEquals(10_000L, lastCommand.get()?.valueMs)

        // 9. Broadcast updated input focus status over open WebSocket
        val inputStatusLatch = CountDownLatch(1)
        val updatedStatus = TvLiveStatus(activeInputFocused = true, currentInputHint = "Search movies, shows, or actors...")
        srvWithCmdSignal.broadcastStatus(updatedStatus)
        Thread.sleep(60)
        ws.close(1000, "done")
        wsCmdLatch.countDown()

        // 10. Revoking token rejects subsequent /ping with 401
        tokenRevoked = true
        srv.disconnectToken(issuedToken)
        val revokedPing = httpClient.newCall(
            Request.Builder().url("$baseUrl/api/v1/ping").header("Authorization", "Bearer $issuedToken").build()
        ).execute()
        assertEquals(401, revokedPing.code)
        revokedPing.close()
    }

    @Test
    fun infoEndpoint_returnsUnauthenticatedTvIdentity() {
        val srv = TvMobileCompanionServer(
            validatePinAndIssueToken = { _, _ -> TvMobileCompanionServer.PairResult.Rejected("unused") },
            authenticateBearerToken = { null },
            onHandoff = { _, _ -> },
            onCommand = { _, _ -> },
            onConfigPush = { _, _ -> TvConfigPushResponse(ok = true) },
            currentStatusProvider = { TvLiveStatus() },
            infoProvider = {
                TvInfoResponse(
                    ok = true,
                    tvId = "tv-uuid-v2",
                    tvName = "Cinema OLED TV",
                    port = TV_COMPANION_DEFAULT_PORT,
                    appVersion = "0.5.2-Beta",
                    protocolVersion = TV_COMPANION_PROTOCOL_VERSION
                )
            }
        )
        server = srv
        val port = srv.start(0).getOrThrow()

        val resp = httpClient.newCall(
            Request.Builder().url("http://127.0.0.1:$port/api/v1/info").get().build()
        ).execute()
        assertEquals(200, resp.code)
        val body = resp.body!!.string()
        resp.close()

        val info = json.decodeFromString<TvInfoResponse>(body)
        assertTrue(info.ok)
        assertEquals("tv-uuid-v2", info.tvId)
        assertEquals("Cinema OLED TV", info.tvName)
        assertEquals(TV_COMPANION_DEFAULT_PORT, info.port)
        assertEquals("0.5.2-Beta", info.appVersion)
        assertEquals(2, info.protocolVersion)
    }

    @Test
    fun udpDiscoveryResponder_repliesWithTvMetadataToProbe() {
        val responder = TvLanDiscoveryResponder()
        udpResponder = responder
        val udpPort = responder.start(0) {
            TvUdpReplyPacket(
                magic = TV_COMPANION_UDP_ANNOUNCE_MAGIC,
                tvId = "tv-udp-99",
                tvName = "Living Room TV",
                port = TV_COMPANION_DEFAULT_PORT,
                version = "0.5.2-Beta",
                protocolVersion = TV_COMPANION_PROTOCOL_VERSION
            )
        }.getOrThrow()

        DatagramSocket().use { clientSocket ->
            clientSocket.soTimeout = 3_000
            val probeBytes = """{"magic":"$TV_COMPANION_UDP_DISCOVER_MAGIC","nonce":"abc123"}""".toByteArray(Charsets.UTF_8)
            val loopback = InetAddress.getByName("127.0.0.1")
            clientSocket.send(DatagramPacket(probeBytes, probeBytes.size, loopback, udpPort))

            val recvBuf = ByteArray(1024)
            val recvPacket = DatagramPacket(recvBuf, recvBuf.size)
            clientSocket.receive(recvPacket)
            val replyJson = String(recvPacket.data, recvPacket.offset, recvPacket.length, Charsets.UTF_8)
            val reply = json.decodeFromString<TvUdpReplyPacket>(replyJson)

            assertEquals(TV_COMPANION_UDP_ANNOUNCE_MAGIC, reply.magic)
            assertEquals("tv-udp-99", reply.tvId)
            assertEquals("Living Room TV", reply.tvName)
            assertEquals(TV_COMPANION_DEFAULT_PORT, reply.port)
            assertEquals("0.5.2-Beta", reply.version)
            assertEquals(2, reply.protocolVersion)
        }
    }

    @Test
    fun websocketReconnect_evictsPreviousSessionForSameToken() {
        val token = "same-token-for-reconnect-test"
        val srv = TvMobileCompanionServer(
            validatePinAndIssueToken = { _, _ -> TvMobileCompanionServer.PairResult.Rejected("unused") },
            authenticateBearerToken = { candidate ->
                if (candidate == token) {
                    TvMobileCompanionServer.AuthenticatedDevice(token = token, deviceName = "Google Pixel 8")
                } else {
                    null
                }
            },
            onHandoff = { _, _ -> },
            onCommand = { _, _ -> },
            onConfigPush = { _, _ -> TvConfigPushResponse(ok = true) },
            currentStatusProvider = { TvLiveStatus() }
        )
        server = srv
        val port = srv.start(0).getOrThrow()

        val ws1Open = CountDownLatch(1)
        val ws1Evicted = CountDownLatch(1)
        val ws1 = httpClient.newWebSocket(
            Request.Builder().url("ws://127.0.0.1:$port/ws?token=$token").build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    ws1Open.countDown()
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    ws1Evicted.countDown()
                    webSocket.close(1000, null)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    ws1Evicted.countDown()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    ws1Evicted.countDown()
                }
            }
        )
        assertTrue(ws1Open.await(3, TimeUnit.SECONDS))
        assertEquals(1, srv.activeClientCount)
        assertEquals(setOf("Google Pixel 8"), srv.connectedDeviceNames.value)

        val ws2Open = CountDownLatch(1)
        val ws2Alive = AtomicBoolean(false)
        val ws2 = httpClient.newWebSocket(
            Request.Builder().url("ws://127.0.0.1:$port/ws?token=$token").build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    ws2Alive.set(true)
                    ws2Open.countDown()
                }
            }
        )
        assertTrue(ws2Open.await(3, TimeUnit.SECONDS))
        assertTrue("Previous WS session with the same token must be evicted", ws1Evicted.await(3, TimeUnit.SECONDS))
        assertTrue(ws2Alive.get())

        // Allow WS1 read loop finally block to settle if still unwinding
        Thread.sleep(50)
        assertEquals(1, srv.activeClientCount)
        assertEquals(setOf("Google Pixel 8"), srv.connectedDeviceNames.value)

        // Heartbeat should keep fresh WS2 alive and prune if stale timeout is exceeded
        srv.pingClientsAndPruneStale(System.currentTimeMillis())
        assertEquals(1, srv.activeClientCount)
        srv.pingClientsAndPruneStale(System.currentTimeMillis() + 80_000L)
        assertEquals(0, srv.activeClientCount)
        assertTrue(srv.connectedDeviceNames.value.isEmpty())

        ws1.cancel()
        ws2.cancel()
    }
}
