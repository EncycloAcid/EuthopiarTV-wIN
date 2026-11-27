package com.euthopiar

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import com.euthopiar.core.sync.simkl.SimklClient
import com.euthopiar.data.preferences.PreferencesRepository
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.compose.material3.MaterialTheme
import com.euthopiar.core.registry.PluginRegistry
import com.euthopiar.data.profile.ProfileManager
import com.euthopiar.ui.navigation.AppNavHost
import com.euthopiar.ui.splash.AppIgnitionSequence
import com.euthopiar.ui.splash.AppLaunchCoordinator
import com.euthopiar.ui.splash.LaunchDestinationMode
import com.euthopiar.ui.theme.EuthopiarTheme

class MainActivity : ComponentActivity() {

    companion object {
        private var hasShownSplashInProcess: Boolean = false
        private var hasPromptedNotificationPermissionInProcess: Boolean = false
        private var pendingCredentialCallback: ((Boolean) -> Unit)? = null
        @Volatile
        private var lastHandledOAuthCode: String? = null

        fun launchDeviceCredential(activity: Activity, intent: Intent, onResult: (Boolean) -> Unit) {
            val mainActivity = activity as? MainActivity
            if (mainActivity != null) {
                pendingCredentialCallback = onResult
                mainActivity.deviceCredentialLauncher.launch(intent)
            } else {
                onResult(false)
            }
        }
    }

    private val deviceCredentialLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val isSuccess = result.resultCode == Activity.RESULT_OK
            val cb = pendingCredentialCallback
            pendingCredentialCallback = null
            cb?.invoke(isSuccess)
        }

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            // Notification permission granted or dismissed
        }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (hasPromptedNotificationPermissionInProcess) return
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        hasPromptedNotificationPermissionInProcess = true
        requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleDeepLink(intent)
        enableEdgeToEdge()

        val isWarmStart = savedInstanceState != null || hasShownSplashInProcess
        if (!isWarmStart) {
            AppLaunchCoordinator.reset()
        }

        // Ordered startup reconciliation: wait until Home hydrates (or max 5s) so startup network &
        // Room bandwidth stay dedicated to Home catalog & posters, then pull cloud tombstones first,
        // followed by Trakt & Simkl sync.
        lifecycleScope.launch(Dispatchers.IO) {
            withTimeoutOrNull(5_000L) {
                AppLaunchCoordinator.isHomeDataReady.first { it }
            }
            delay(1_500L)
            try {
                com.euthopiar.data.sync.supabase.SupabaseSyncManager.getInstance(applicationContext).syncAll()
            } catch (_: Exception) {}
            try {
                com.euthopiar.data.sync.MediaSyncManager.getInstance(applicationContext).syncAll()
            } catch (_: Exception) {}
        }
        setContent {
            EuthopiarTheme {
                var showSplash by rememberSaveable { mutableStateOf(!isWarmStart) }
                val destinationMode by AppLaunchCoordinator.destinationMode.collectAsState()
                val firstRunCompleted by remember {
                    PreferencesRepository.getInstance(applicationContext).firstRunCompleted
                }.collectAsState(initial = null)
                val profileManager = remember { ProfileManager.getInstance(applicationContext) }
                val activeProfile by profileManager.activeProfile.collectAsState()
                val unlockedProfileIds by profileManager.unlockedProfileIds.collectAsState()
                val isCurrentProfileUnlocked = !activeProfile.isPinLocked || unlockedProfileIds.contains(activeProfile.id)

                LaunchedEffect(showSplash, destinationMode, firstRunCompleted, isCurrentProfileUnlocked) {
                    if (!showSplash &&
                        destinationMode == LaunchDestinationMode.HOME &&
                        firstRunCompleted == true &&
                        isCurrentProfileUnlocked
                    ) {
                        requestNotificationPermissionIfNeeded()
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    AppNavHost(registry = PluginRegistry.Default)

                    if (showSplash) {
                        AppIgnitionSequence(
                            onIgnitionFinished = {
                                hasShownSplashInProcess = true
                                showSplash = false
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        com.euthopiar.tv.ecosystem.TvEcosystemBridge.attachActivity(this)
        if (com.euthopiar.ui.splash.AppLaunchCoordinator.isHomeDataReady.value) {
            lifecycleScope.launch(Dispatchers.IO) {
                com.euthopiar.data.sync.supabase.SupabaseSyncManager.getInstance(applicationContext).syncAll()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        com.euthopiar.tv.ecosystem.TvEcosystemBridge.detachActivity(this)
    }

    override fun onStop() {
        super.onStop()
        com.euthopiar.data.sync.supabase.SupabaseSyncManager.getInstance(applicationContext).flushPendingChangesAsync()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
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
                        val result = SimklClient.getInstance().exchangeCodeForToken(code, codeVerifier = verifier)
                        result.fold(
                            onSuccess = { tokenResp ->
                                if (tokenResp.accessToken.isNotBlank()) {
                                    prefs.setSimklAuth(tokenResp.accessToken)
                                    prefs.setSimklScrobbleEnabled(true)
                                    prefs.clearSimklCodeVerifier()
                                    applicationContext.getSharedPreferences("simkl_auth_prefs", Context.MODE_PRIVATE).edit().clear().commit()
                                    com.euthopiar.data.sync.MediaSyncManager.getInstance(applicationContext).syncSimklNow()
                                }
                            },
                            onFailure = { err ->
                                android.util.Log.e("MainActivity", "Simkl token exchange failed: ${err.message}", err)
                            }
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
            val oauthError = uri.getQueryParameter("error")
            if (!oauthError.isNullOrBlank()) {
                val errorDesc = uri.getQueryParameter("error_description")
                android.util.Log.w("MainActivity", "Trakt OAuth returned error: $oauthError ($errorDesc)")
                intent.data = null
                return
            }
            val code = uri.getQueryParameter("code")
            if (!code.isNullOrBlank() && lastHandledOAuthCode != "trakt:$code") {
                lastHandledOAuthCode = "trakt:$code"
                intent.data = null
                lifecycleScope.launch(Dispatchers.IO) {
                    try {
                        val prefs = PreferencesRepository.getInstance(applicationContext)
                        val syncVerifier = applicationContext.getSharedPreferences("trakt_auth_prefs", Context.MODE_PRIVATE)
                            .getString("pending_code_verifier", null)
                        val storedVerifier = prefs.traktCodeVerifier.firstOrNull()?.ifBlank { null }
                        val verifier = syncVerifier ?: storedVerifier ?: com.euthopiar.core.sync.trakt.TraktClient.getInstance().pendingCodeVerifier
                        val result = com.euthopiar.core.sync.trakt.TraktClient.getInstance().exchangeCodeForToken(code, codeVerifier = verifier)
                        result.fold(
                            onSuccess = { tokenResp ->
                                if (tokenResp.accessToken.isNotBlank()) {
                                    val profile = com.euthopiar.core.sync.trakt.TraktClient.getInstance().getUserProfile(tokenResp.accessToken).getOrNull()
                                    val username = profile?.username?.ifBlank { "Trakt User" } ?: "Trakt User"
                                    prefs.setTraktAuth(tokenResp.accessToken, tokenResp.refreshToken, username)
                                    prefs.setTraktScrobbleEnabled(true)
                                    prefs.clearTraktCodeVerifier()
                                    applicationContext.getSharedPreferences("trakt_auth_prefs", Context.MODE_PRIVATE).edit().clear().commit()
                                    com.euthopiar.data.sync.MediaSyncManager.getInstance(applicationContext).syncTraktNow()
                                }
                            },
                            onFailure = { err ->
                                android.util.Log.e("MainActivity", "Trakt token exchange failed: ${err.message}", err)
                            }
                        )
                    } catch (e: Exception) {
                        android.util.Log.e("MainActivity", "Trakt OAuth error: ${e.message}", e)
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}
