package com.euthopiar.tv.companion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Socket

class TvCompanionSystemTest {

    @Test
    fun lanNetworkResolver_identifiesPrivateLanIpv4Only() {
        assertTrue(LanNetworkResolver.isPrivateLanIpv4("192.168.1.42"))
        assertTrue(LanNetworkResolver.isPrivateLanIpv4("10.0.0.15"))
        assertTrue(LanNetworkResolver.isPrivateLanIpv4("172.16.0.1"))
        assertTrue(LanNetworkResolver.isPrivateLanIpv4("172.31.255.254"))

        assertFalse(LanNetworkResolver.isPrivateLanIpv4("8.8.8.8"))
        assertFalse(LanNetworkResolver.isPrivateLanIpv4("127.0.0.1"))
        assertFalse(LanNetworkResolver.isPrivateLanIpv4("169.254.10.20"))
        assertFalse(LanNetworkResolver.isPrivateLanIpv4("172.15.0.1"))
        assertFalse(LanNetworkResolver.isPrivateLanIpv4("172.32.0.1"))
        assertFalse(LanNetworkResolver.isPrivateLanIpv4("999.168.1.1"))
        assertFalse(LanNetworkResolver.isPrivateLanIpv4("not-an-ip"))
    }

    @Test
    fun lanNetworkResolver_blocksLoopbackAndSelfIp() {
        assertTrue(LanNetworkResolver.isSelfOrLoopbackHost("localhost", "192.168.1.40"))
        assertTrue(LanNetworkResolver.isSelfOrLoopbackHost("foo.localhost", "192.168.1.40"))
        assertTrue(LanNetworkResolver.isSelfOrLoopbackHost("127.0.0.1", "192.168.1.40"))
        assertTrue(LanNetworkResolver.isSelfOrLoopbackHost("127.0.1.5", "192.168.1.40"))
        assertTrue(LanNetworkResolver.isSelfOrLoopbackHost("0.0.0.0", "192.168.1.40"))
        assertTrue(LanNetworkResolver.isSelfOrLoopbackHost("[::1]", "192.168.1.40"))
        assertTrue(LanNetworkResolver.isSelfOrLoopbackHost("169.254.169.254", "192.168.1.40"))
        assertTrue(LanNetworkResolver.isSelfOrLoopbackHost("192.168.1.40", "192.168.1.40"))

        assertFalse(LanNetworkResolver.isSelfOrLoopbackHost("raw.githubusercontent.com", "192.168.1.40"))
        assertFalse(LanNetworkResolver.isSelfOrLoopbackHost("torrentio.strem.fun", "192.168.1.40"))
    }

    @Test
    fun commitEngine_urlValidationNormalizesStremioAndBlocksMaliciousInputs() {
        val validRepo = TvCompanionCommitEngine.normalizeAndValidateRemoteUrl(
            rawUrl = "  https://raw.githubusercontent.com/TheARCreactorGUY/Plugins/main/manifest.json  ",
            allowStremioScheme = false,
            serverIp = "192.168.1.40"
        )
        assertTrue(validRepo.isSuccess)
        assertEquals(
            "https://raw.githubusercontent.com/TheARCreactorGUY/Plugins/main/manifest.json",
            validRepo.getOrNull()
        )

        val validStremio = TvCompanionCommitEngine.normalizeAndValidateRemoteUrl(
            rawUrl = "stremio://torrentio.strem.fun/manifest.json",
            allowStremioScheme = true,
            serverIp = "192.168.1.40"
        )
        assertTrue(validStremio.isSuccess)
        assertTrue(validStremio.getOrThrow().startsWith("https://torrentio.strem.fun/"))

        val rejectedCases = listOf(
            "",
            "   ",
            "javascript:alert(1)",
            "file:///etc/passwd",
            "http://localhost:8765/api/state",
            "http://127.0.0.1:8765/manifest.json",
            "http://192.168.1.40:8765/manifest.json",
            "https://example.com/has space/manifest.json",
            "https://example.com/\nheader-inject",
            "https://example.com/" + "a".repeat(2100)
        )
        rejectedCases.forEach { badUrl ->
            val res = TvCompanionCommitEngine.normalizeAndValidateRemoteUrl(
                rawUrl = badUrl,
                allowStremioScheme = true,
                serverIp = "192.168.1.40"
            )
            assertTrue("Expected rejection for URL: $badUrl", res.isFailure)
        }
    }

    @Test
    fun commitEngine_masksApiKeysSafelyWithoutLeakingSecret() {
        assertEquals("Not configured", TvCompanionCommitEngine.maskApiKey(""))
        assertEquals("Not configured", TvCompanionCommitEngine.maskApiKey("   "))
        assertEquals("••••", TvCompanionCommitEngine.maskApiKey("abcd"))
        val masked = TvCompanionCommitEngine.maskApiKey("RD-SUPER-SECRET-TOKEN-9876")
        assertEquals("••••••••9876", masked)
        assertFalse(masked.contains("SUPER"))
        assertFalse(masked.contains("SECRET"))
    }

    @Test
    fun webPortalHtml_embedsTokenSafelyAndAvoidsExternalCdnOrInnerHtml() {
        val html = TvCompanionWebPortalHtml.buildPage(
            sessionToken = "tokTest12345\"<script>",
            initialSection = PortalSection.ADDONS.queryParam
        )
        assertTrue(html.contains("const TOKEN = \"tokTest12345script\";"))
        assertTrue(html.contains("\"addons\""))
        assertFalse("Token sanitizer must strip quotes/angle brackets", html.contains("\"<script>"))
        assertFalse("Web portal must not use innerHTML sink", html.contains(".innerHTML"))
        assertFalse("Web portal must not depend on external CDN scripts", html.contains("https://cdn."))
    }

    @Test
    fun httpServer_enforcesTokenAuthSecurityHeadersAndBodyLimits() {
        val token = "secretSessionToken42"
        val server = TvCompanionHttpServer(
            sessionToken = token,
            onHandleRequest = { req ->
                when (req.path) {
                    "/" -> HttpResponse.html(200, "<html>ok</html>")
                    "/api/state" -> HttpResponse.json(200, """{"ok":true}""")
                    "/api/echo" -> HttpResponse.json(200, req.bodyText())
                    else -> HttpResponse.json(404, """{"error":"not_found"}""")
                }
            }
        )
        val port = server.start().getOrThrow()
        try {
            // 1. Missing token -> 401
            val unauth = sendRawHttp(port, "GET /api/state HTTP/1.1\r\nHost: localhost\r\n\r\n")
            assertTrue("Expected 401 without token, got: $unauth", unauth.startsWith("HTTP/1.1 401"))

            // 2. Wrong token -> 401
            val wrongTok = sendRawHttp(
                port,
                "GET /api/state HTTP/1.1\r\nHost: localhost\r\nX-Session-Token: wrong\r\n\r\n"
            )
            assertTrue("Expected 401 with wrong token, got: $wrongTok", wrongTok.startsWith("HTTP/1.1 401"))

            // 3. Valid query token on / -> 200 + strict security headers
            val rootOk = sendRawHttp(port, "GET /?token=$token HTTP/1.1\r\nHost: localhost\r\n\r\n")
            assertTrue("Expected 200 on root, got: $rootOk", rootOk.startsWith("HTTP/1.1 200"))
            assertTrue(rootOk.contains("X-Content-Type-Options: nosniff"))
            assertTrue(rootOk.contains("Cache-Control: no-store"))
            assertTrue(rootOk.contains("Content-Security-Policy:"))
            assertTrue(rootOk.contains("<html>ok</html>"))

            // 4. Valid header token on /api/state -> 200
            val apiOk = sendRawHttp(
                port,
                "GET /api/state HTTP/1.1\r\nHost: localhost\r\nX-Session-Token: $token\r\n\r\n"
            )
            assertTrue("Expected 200 on /api/state, got: $apiOk", apiOk.startsWith("HTTP/1.1 200"))
            assertTrue(apiOk.contains("""{"ok":true}"""))

            // 5. Oversized POST Content-Length on standard endpoint -> 413
            val tooBig = sendRawHttp(
                port,
                "POST /api/echo HTTP/1.1\r\nHost: localhost\r\nX-Session-Token: $token\r\nContent-Length: 900000\r\n\r\n"
            )
            assertTrue("Expected 413 for oversized body, got: $tooBig", tooBig.startsWith("HTTP/1.1 413"))

            // 6. Disallowed method -> 405
            val badMethod = sendRawHttp(
                port,
                "DELETE /api/state HTTP/1.1\r\nHost: localhost\r\nX-Session-Token: $token\r\n\r\n"
            )
            assertTrue("Expected 405 for DELETE, got: $badMethod", badMethod.startsWith("HTTP/1.1 405"))
        } finally {
            server.stop()
        }
    }

    private fun sendRawHttp(port: Int, rawRequest: String): String {
        Socket("127.0.0.1", port).use { socket ->
            socket.soTimeout = 5_000
            val out = socket.getOutputStream()
            out.write(rawRequest.toByteArray(Charsets.UTF_8))
            out.flush()
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
            val sb = StringBuilder()
            val buf = CharArray(4096)
            while (true) {
                val read = reader.read(buf)
                if (read <= 0) break
                sb.append(buf, 0, read)
            }
            return sb.toString()
        }
    }
}
