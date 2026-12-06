package androidx.credentials

import android.content.Context
import android.os.Bundle
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.euthopiar.desktop.compat.DesktopPlatform
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID

abstract class Credential(val type: String, val data: Bundle)
open class CustomCredential(type: String, data: Bundle) : Credential(type, data)

abstract class CredentialOption

class GetCredentialRequest private constructor(val credentialOptions: List<CredentialOption>) {
    class Builder {
        private val options = mutableListOf<CredentialOption>()
        fun addCredentialOption(o: CredentialOption) = apply { options += o }
        fun setPreferImmediatelyAvailableCredentials(b: Boolean) = this
        fun build() = GetCredentialRequest(options)
    }
}

class GetCredentialResponse(val credential: Credential)

/**
 * Desktop Credential Manager: Google sign-in runs in the system browser (OpenID Connect implicit
 * flow, form_post to a fixed loopback redirect). The Google OAuth client named by
 * GOOGLE_WEB_CLIENT_ID must list [REDIRECT_URI] as an authorised redirect URI.
 */
class CredentialManager private constructor() {
    suspend fun getCredential(request: GetCredentialRequest, context: Context): GetCredentialResponse {
        val google = request.credentialOptions.filterIsInstance<GetGoogleIdOption>().firstOrNull()
            ?: throw NoCredentialException("No supported credential option")
        val token = browserSignIn(google)
        val data = Bundle().apply { putString(GoogleIdTokenCredential.BUNDLE_KEY_ID_TOKEN, token) }
        return GetCredentialResponse(CustomCredential(GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL, data))
    }

    private suspend fun browserSignIn(option: GetGoogleIdOption): String {
        val result = CompletableDeferred<String?>()
        val server = try {
            HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), REDIRECT_PORT), 0)
        } catch (e: Exception) {
            throw GetCredentialException("sign-in", "Port $REDIRECT_PORT is busy: ${e.message}")
        }
        val state = UUID.randomUUID().toString()
        server.createContext("/") { ex ->
            val body = if (ex.requestMethod == "POST") ex.requestBody.readBytes().decodeToString() else ex.requestURI.rawQuery.orEmpty()
            val params = body.split('&').mapNotNull { p ->
                val i = p.indexOf('='); if (i <= 0) null else URLDecoder.decode(p.substring(0, i), "UTF-8") to URLDecoder.decode(p.substring(i + 1), "UTF-8")
            }.toMap()
            val ok = params["state"] == state && params["id_token"] != null
            val html = if (ok) "<html><body style='font-family:sans-serif;background:#111;color:#eee'><h2>Signed in to Euthopiar</h2>You can close this tab.</body></html>"
            else "<html><body style='font-family:sans-serif'><h2>Sign-in failed</h2>${params["error"] ?: ""}</body></html>"
            val bytes = html.toByteArray()
            ex.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
            ex.sendResponseHeaders(200, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
            if (ex.requestMethod == "POST" || params.containsKey("error")) result.complete(if (ok) params["id_token"] else null)
        }
        server.start()
        try {
            val url = "https://accounts.google.com/o/oauth2/v2/auth?" + listOf(
                "client_id" to option.serverClientId,
                "response_type" to "id_token",
                "response_mode" to "form_post",
                "redirect_uri" to REDIRECT_URI,
                "scope" to "openid email profile",
                "prompt" to "select_account",
                "state" to state,
                "nonce" to (option.nonce ?: UUID.randomUUID().toString()),
            ).joinToString("&") { (k, v) -> k + "=" + URLEncoder.encode(v, "UTF-8") }
            DesktopPlatform.openExternal(url)
            val token = withTimeoutOrNull(5 * 60_000L) { result.await() }
            return token ?: throw GetCredentialCancellationException("Sign-in was cancelled or timed out")
        } finally {
            server.stop(0)
        }
    }

    companion object {
        const val REDIRECT_PORT = 53682
        const val REDIRECT_URI = "http://127.0.0.1:$REDIRECT_PORT/"
        @JvmStatic fun create(context: Context): CredentialManager = CredentialManager()
    }
}
