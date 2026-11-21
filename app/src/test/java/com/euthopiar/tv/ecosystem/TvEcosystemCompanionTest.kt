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
import java.security.MessageDigest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class TvEcosystemCompanionTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; explicitNulls = true }
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    private var server: TvMobileCompanionServer? = null

    @After
    fun tearDown() {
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
}
