package com.euthopiar

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.euthopiar.core.registry.PluginRegistry
import com.euthopiar.core.sync.simkl.SimklClient
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.desktop.compat.DesktopPlatform
import com.euthopiar.ui.navigation.AppNavHost
import com.euthopiar.ui.splash.AppIgnitionSequence
import com.euthopiar.ui.splash.AppLaunchCoordinator
import com.euthopiar.ui.theme.EuthopiarTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Desktop counterpart of the Android MainActivity: same start-up sync, same root UI
 * (theme, navigation host and ignition splash) and the same Trakt / Simkl deep-link handling.
 * The window itself is created by [com.euthopiar.desktop.main].
 */
class MainActivity : Activity() {

    companion object {
        private var hasShownSplashInProcess: Boolean = false
        @Volatile private var lastHandledOAuthCode: String? = null

        /**
         * Windows has no device-credential screen the app can launch. Returning false keeps a
         * PIN-locked profile locked (the PIN pad is still available).
         */
        fun launchDeviceCredential(activity: Activity, intent: Intent, onResult: (Boolean) -> Unit) {
            onResult(false)
        }
    }

    val lifecycleScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var currentIntent: Intent = DesktopPlatform.launchIntent
    override val intent: Intent get() = currentIntent
    fun setIntent(i: Intent) { currentIntent = i; DesktopPlatform.launchIntent = i }

    fun onCreate() {
        handleDeepLink(intent)
        if (!hasShownSplashInProcess) AppLaunchCoordinator.reset()
        lifecycleScope.launch(Dispatchers.IO) {
            withTimeoutOrNull(5_000L) { AppLaunchCoordinator.isHomeDataReady.first { it } }
            delay(1_500L)
            runCatching { com.euthopiar.data.sync.supabase.SupabaseSyncManager.getInstance(applicationContext).syncAll() }
            runCatching { com.euthopiar.data.sync.MediaSyncManager.getInstance(applicationContext).syncAll() }
        }
    }

    @Composable
    fun Content() {
        EuthopiarTheme {
            var showSplash by rememberSaveable { mutableStateOf(!hasShownSplashInProcess) }
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                AppNavHost(registry = PluginRegistry.Default)
                if (showSplash) {
                    AppIgnitionSequence(onIgnitionFinished = {
                        hasShownSplashInProcess = true
                        showSplash = false
                    })
                }
            }
        }
    }

    fun onResume() {
        com.euthopiar.tv.ecosystem.TvEcosystemBridge.attachActivity(this)
        if (AppLaunchCoordinator.isHomeDataReady.value) {
            lifecycleScope.launch(Dispatchers.IO) {
                runCatching { com.euthopiar.data.sync.supabase.SupabaseSyncManager.getInstance(applicationContext).syncAll() }
            }
        }
    }

    fun onPause() {
        com.euthopiar.tv.ecosystem.TvEcosystemBridge.detachActivity(this)
    }

    fun onStop() {
        runCatching { com.euthopiar.data.sync.supabase.SupabaseSyncManager.getInstance(applicationContext).flushPendingChangesAsync() }
    }

    fun onDestroy() {
        lifecycleScope.cancel()
    }

    /** Called when another launch (e.g. an `euthopiar://` link opened in the browser) is forwarded here. */
    fun onNewIntent(intent: Intent) {
        setIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme?.equals("Euthopiar", ignoreCase = true) == true &&
            uri.host.equals("auth", ignoreCase = true) &&
            uri.path?.startsWith("/simkl") == true
        ) {
            val code = uri.getQueryParameter("code")
            if (!code.isNullOrBlank() && lastHandledOAuthCode != "simkl:$code") {
                lastHandledOAuthCode = "simkl:$code"
                intent.data = null
                lifecycleScope.launch(Dispatchers.IO) {
                    try {
                        val prefs = PreferencesRepository.getInstance(applicationContext)
                        val syncVerifier = applicationContext.getSharedPreferences("simkl_auth_prefs", Context.MODE_PRIVATE)
                            .getString("pending_code_verifier", null)
                        val storedVerifier = prefs.simklCodeVerifier.firstOrNull()?.ifBlank { null }
                        val verifier = syncVerifier ?: storedVerifier ?: SimklClient.getInstance().pendingCodeVerifier
                        SimklClient.getInstance().exchangeCodeForToken(code, codeVerifier = verifier).fold(
                            onSuccess = { tokenResp ->
                                if (tokenResp.accessToken.isNotBlank()) {
                                    prefs.setSimklAuth(tokenResp.accessToken)
                                    prefs.setSimklScrobbleEnabled(true)
                                    prefs.clearSimklCodeVerifier()
                                    applicationContext.getSharedPreferences("simkl_auth_prefs", Context.MODE_PRIVATE).edit().clear().commit()
                                    com.euthopiar.data.sync.MediaSyncManager.getInstance(applicationContext).syncSimklNow()
                                    DesktopPlatform.toast("Simkl connected")
                                }
                            },
                            onFailure = { err -> android.util.Log.e("MainActivity", "Simkl token exchange failed: ${err.message}", err) }
                        )
                    } catch (e: Exception) {
                        android.util.Log.e("MainActivity", "Simkl OAuth error: ${e.message}", e)
                    }
                }
            }
        }

        val isTrakt = (uri.scheme?.equals("euthopiar", ignoreCase = true) == true &&
            uri.host.equals("auth", ignoreCase = true) &&
            uri.path?.startsWith("/trakt") == true) ||
            (uri.scheme?.equals("http", ignoreCase = true) == true &&
                uri.host?.equals("localhost", ignoreCase = true) == true)

        if (isTrakt) {
            if (!uri.getQueryParameter("error").isNullOrBlank()) { intent.data = null; return }
            val code = uri.getQueryParameter("code")
            if (!code.isNullOrBlank() && lastHandledOAuthCode != "trakt:$code") {
                lastHandledOAuthCode = "trakt:$code"
                intent.data = null
                lifecycleScope.launch(Dispatchers.IO) {
                    try {
                        val prefs = PreferencesRepository.getInstance(applicationContext)
                        val trakt = com.euthopiar.core.sync.trakt.TraktClient.getInstance()
                        val syncVerifier = applicationContext.getSharedPreferences("trakt_auth_prefs", Context.MODE_PRIVATE)
                            .getString("pending_code_verifier", null)
                        val storedVerifier = prefs.traktCodeVerifier.firstOrNull()?.ifBlank { null }
                        val verifier = syncVerifier ?: storedVerifier ?: trakt.pendingCodeVerifier
                        trakt.exchangeCodeForToken(code, codeVerifier = verifier).fold(
                            onSuccess = { tokenResp ->
                                if (tokenResp.accessToken.isNotBlank()) {
                                    val profile = trakt.getUserProfile(tokenResp.accessToken).getOrNull()
                                    val username = profile?.username?.ifBlank { "Trakt User" } ?: "Trakt User"
                                    prefs.setTraktAuth(tokenResp.accessToken, tokenResp.refreshToken, username)
                                    prefs.setTraktScrobbleEnabled(true)
                                    prefs.clearTraktCodeVerifier()
                                    applicationContext.getSharedPreferences("trakt_auth_prefs", Context.MODE_PRIVATE).edit().clear().commit()
                                    com.euthopiar.data.sync.MediaSyncManager.getInstance(applicationContext).syncTraktNow()
                                    DesktopPlatform.toast("Trakt connected")
                                }
                            },
                            onFailure = { err -> android.util.Log.e("MainActivity", "Trakt token exchange failed: ${err.message}", err) }
                        )
                    } catch (e: Exception) {
                        android.util.Log.e("MainActivity", "Trakt OAuth error: ${e.message}", e)
                    }
                }
            }
        }
    }
}
