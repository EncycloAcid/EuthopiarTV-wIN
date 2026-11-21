package com.euthopiar.ui.settings.tv

import android.app.Activity
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.euthopiar.core.sync.simkl.SimklClient
import com.euthopiar.core.sync.trakt.TraktClient
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.data.sync.supabase.SupabaseSyncManager
import com.euthopiar.data.sync.supabase.SyncStatus
import com.euthopiar.tv.companion.PortalSection
import com.euthopiar.tv.companion.TvCompanionCommitEngine
import com.euthopiar.tv.companion.TvDialogPillButton
import com.euthopiar.tv.companion.TvStandaloneQrDialog
import com.euthopiar.ui.components.EuthopiarGlassDialog
import com.euthopiar.ui.settings.pages.IntegrationsSettingsViewModel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

private val TV_DEBRID_PROVIDERS = listOf("realdebrid", "alldebrid", "torbox")

@Composable
fun TvIntegrationsSettingsPane(
    onOpenQrPortal: (PortalSection) -> Unit,
    viewModel: IntegrationsSettingsViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val debridEnabled by viewModel.debridEnabled.collectAsState()
    val activeProvider by viewModel.activeDebridProvider.collectAsState()
    val rdKey by viewModel.realDebridApiKey.collectAsState()
    val adKey by viewModel.allDebridApiKey.collectAsState()
    val tbKey by viewModel.torBoxApiKey.collectAsState()

    var editingKeyProvider by remember { mutableStateOf<String?>(null) }
    var showSimklKeyboardInput by remember { mutableStateOf(false) }
    var showDisconnectSimkl by remember { mutableStateOf(false) }
    var traktQrUrl by remember { mutableStateOf<String?>(null) }
    var showTraktKeyboardInput by remember { mutableStateOf(false) }
    var showDisconnectTrakt by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TvSettingsPhoneBannerCard(
            title = "Manage Debrid Keys & Simkl from Phone",
            subtitle = "Scan QR to paste API keys or authorize Simkl comfortably from your phone browser",
            buttonText = "Open QR",
            onOpenQr = { onOpenQrPortal(PortalSection.DEBRID) }
        )
        TvSettingsSectionHeader("Google Cloud Sync")
        TvGoogleCloudSyncSection()
        TvDebridIntegrationsSection(
            debridEnabled = debridEnabled, activeProvider = activeProvider,
            rdKey = rdKey, adKey = adKey, tbKey = tbKey,
            onToggleDebrid = viewModel::setDebridEnabled,
            onSelectProvider = viewModel::setActiveDebridProvider,
            onEditKey = { editingKeyProvider = it }
        )
        TvSimklAndTraktColumns(
            viewModel = viewModel,
            onOpenSimklQr = { onOpenQrPortal(PortalSection.SIMKL) },
            onSimklKeyboardInput = { showSimklKeyboardInput = true },
            onDisconnectSimkl = { showDisconnectSimkl = true },
            onOpenTraktQr = { traktQrUrl = prepareTraktPkceUrl(context, scope) },
            onTraktKeyboardInput = { showTraktKeyboardInput = true },
            onDisconnectTrakt = { showDisconnectTrakt = true }
        )
    }

    TvIntegrationsDialogsHost(
        editingKeyProvider = editingKeyProvider,
        currentKey = when (editingKeyProvider) {
            "Real-Debrid" -> rdKey; "AllDebrid" -> adKey; "TorBox" -> tbKey; else -> ""
        },
        showSimklKeyboardInput = showSimklKeyboardInput, showDisconnectSimkl = showDisconnectSimkl,
        traktQrUrl = traktQrUrl, showTraktKeyboardInput = showTraktKeyboardInput,
        showDisconnectTrakt = showDisconnectTrakt,
        onDismissKeyEditor = { editingKeyProvider = null },
        onDismissSimklInput = { showSimklKeyboardInput = false },
        onDismissDisconnectSimkl = { showDisconnectSimkl = false },
        onDismissTraktQr = { traktQrUrl = null },
        onDismissTraktInput = { showTraktKeyboardInput = false },
        onDismissDisconnectTrakt = { showDisconnectTrakt = false },
        onVerifySimklToken = { raw ->
            scope.launch {
                Toast.makeText(context, verifyAndStoreSimklToken(context, raw, viewModel), Toast.LENGTH_SHORT).show()
                showSimklKeyboardInput = false
            }
        },
        onVerifyTraktCode = { raw ->
            scope.launch {
                Toast.makeText(context, verifyAndStoreTraktCode(context, raw, viewModel), Toast.LENGTH_SHORT).show()
                showTraktKeyboardInput = false
            }
        },
        viewModel = viewModel
    )
}

@Composable
private fun TvSimklAndTraktColumns(
    viewModel: IntegrationsSettingsViewModel,
    onOpenSimklQr: () -> Unit,
    onSimklKeyboardInput: () -> Unit,
    onDisconnectSimkl: () -> Unit,
    onOpenTraktQr: () -> Unit,
    onTraktKeyboardInput: () -> Unit,
    onDisconnectTrakt: () -> Unit
) {
    val simklToken by viewModel.simklAccessToken.collectAsState()
    val simklScrobble by viewModel.simklScrobbleEnabled.collectAsState()
    val simklWatchlist by viewModel.simklSyncWatchlist.collectAsState()
    val simklHistory by viewModel.simklSyncHistory.collectAsState()
    val traktToken by viewModel.traktAccessToken.collectAsState()
    val traktUsername by viewModel.traktUsername.collectAsState()
    val traktScrobble by viewModel.traktScrobbleEnabled.collectAsState()
    val traktWatchlist by viewModel.traktSyncWatchlist.collectAsState()
    val traktPlayback by viewModel.traktSyncPlayback.collectAsState()
    val traktHistory by viewModel.traktSyncHistory.collectAsState()
    val isSimklSyncing by viewModel.isSimklSyncing.collectAsState()
    val isTraktSyncing by viewModel.isTraktSyncing.collectAsState()

    TvSimklIntegrationsSection(
        isConnected = simklToken.isNotBlank(), isSyncing = isSimklSyncing,
        scrobble = simklScrobble, syncWatchlist = simklWatchlist, syncHistory = simklHistory,
        onOpenQr = onOpenSimklQr, onKeyboardInput = onSimklKeyboardInput,
        onSyncNow = viewModel::triggerSimklSyncNow, onDisconnect = onDisconnectSimkl, viewModel = viewModel
    )
    TvTraktIntegrationsSection(
        isConnected = traktToken.isNotBlank(), username = traktUsername, isSyncing = isTraktSyncing,
        scrobble = traktScrobble, syncWatchlist = traktWatchlist,
        syncPlayback = traktPlayback, syncHistory = traktHistory,
        onOpenQr = onOpenTraktQr, onKeyboardInput = onTraktKeyboardInput,
        onSyncNow = viewModel::triggerTraktSyncNow, onDisconnect = onDisconnectTrakt, viewModel = viewModel
    )
}

private fun prepareTraktPkceUrl(context: Context, scope: kotlinx.coroutines.CoroutineScope): String {
    val authUrl = TraktClient.getInstance().getAuthorizationUrl()
    val verifier = TraktClient.getInstance().pendingCodeVerifier
    if (!verifier.isNullOrBlank()) {
        context.getSharedPreferences("trakt_auth_prefs", Context.MODE_PRIVATE)
            .edit().putString("pending_code_verifier", verifier).commit()
        scope.launch { PreferencesRepository.getInstance(context).setTraktCodeVerifier(verifier) }
    }
    return authUrl
}

@Composable
private fun TvDebridIntegrationsSection(
    debridEnabled: Boolean,
    activeProvider: String,
    rdKey: String,
    adKey: String,
    tbKey: String,
    onToggleDebrid: (Boolean) -> Unit,
    onSelectProvider: (String) -> Unit,
    onEditKey: (String) -> Unit
) {
    TvSettingsSectionHeader("Debrid Cloud Services")
    TvSettingsToggleRow(
        title = "Enable Debrid services",
        subtitle = "Stream cached high-bitrate torrents directly from cloud servers",
        checked = debridEnabled,
        showDivider = debridEnabled,
        onCheckedChange = onToggleDebrid
    )
    if (debridEnabled) {
        TvSettingsSegmentedRow(
            title = "Active Debrid provider",
            subtitle = "Primary engine used to resolve cloud torrent streams",
            options = TV_DEBRID_PROVIDERS,
            selected = activeProvider.lowercase(),
            labelProvider = ::debridLabel,
            onSelected = onSelectProvider
        )
        TvSettingsActionRow(
            title = "Real-Debrid API key",
            subtitle = "Use QR Portal above, or select to type with TV keyboard",
            valueText = TvCompanionCommitEngine.maskApiKey(rdKey),
            onClick = { onEditKey("Real-Debrid") }
        )
        TvSettingsActionRow(
            title = "AllDebrid API key",
            subtitle = "Use QR Portal above, or select to type with TV keyboard",
            valueText = TvCompanionCommitEngine.maskApiKey(adKey),
            onClick = { onEditKey("AllDebrid") }
        )
        TvSettingsActionRow(
            title = "TorBox API key",
            subtitle = "Use QR Portal above, or select to type with TV keyboard",
            valueText = TvCompanionCommitEngine.maskApiKey(tbKey),
            showDivider = false,
            onClick = { onEditKey("TorBox") }
        )
    }
}

@Composable
private fun TvGoogleCloudSyncSection() {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val prefs = remember { PreferencesRepository.getInstance(context) }
    val syncManager = remember { SupabaseSyncManager.getInstance(context) }
    val session by syncManager.sessionFlow.collectAsState()
    val syncStatus by syncManager.syncStatus.collectAsState()

    val syncPlayback by prefs.supabaseSyncPlayback.collectAsState(initial = true)
    val syncWatchlist by prefs.supabaseSyncWatchlist.collectAsState(initial = true)
    val syncPlaylists by prefs.supabaseSyncPlaylists.collectAsState(initial = true)
    val syncPreferences by prefs.supabaseSyncSettings.collectAsState(initial = true)
    val syncAddons by prefs.supabaseSyncAddons.collectAsState(initial = true)

    var isSigningIn by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    if (session == null) {
        TvSettingsActionRow(
            title = "Sign in with Google",
            subtitle = "Sync watch history, bookmarks, playlists, addons, and preferences across devices",
            valueText = if (isSigningIn) "Signing in..." else "Connect",
            enabled = !isSigningIn,
            showDivider = false,
            onClick = {
                if (activity != null && !isSigningIn) {
                    isSigningIn = true
                    scope.launch {
                        val res = syncManager.signInWithGoogle(activity)
                        isSigningIn = false
                        res.onSuccess {
                            Toast.makeText(context, "Signed in as ${it.email}", Toast.LENGTH_SHORT).show()
                            syncManager.syncAll(forceFull = true)
                        }.onFailure { err ->
                            Toast.makeText(context, err.message ?: "Google Sign-In failed", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        )
    } else {
        val statusLabel = when (syncStatus) {
            SyncStatus.SYNCING -> "Syncing..."
            SyncStatus.ERROR -> "Sync failed"
            SyncStatus.SUCCESS -> "Synced"
            SyncStatus.IDLE -> "Ready"
        }
        TvSettingsActionRow(
            title = session?.email ?: "Google Cloud Sync",
            subtitle = "Cloud sync active · Select to sync now",
            valueText = statusLabel,
            onClick = { scope.launch { syncManager.syncAll(forceFull = true) } }
        )
        TvSettingsToggleRow("Watch progress & history", "Sync Continue Watching across Mobile & TV", syncPlayback, { v -> scope.launch { prefs.setSupabaseSyncPlayback(v) } })
        TvSettingsToggleRow("Watchlist & bookmarks", "Keep saved movies and shows synced", syncWatchlist, { v -> scope.launch { prefs.setSupabaseSyncWatchlist(v) } })
        TvSettingsToggleRow("Custom playlists", "Sync custom collections across devices", syncPlaylists, { v -> scope.launch { prefs.setSupabaseSyncPlaylists(v) } })
        TvSettingsToggleRow("Player controls & preferences", "Sync subtitle styling, quality, and display preferences", syncPreferences, { v -> scope.launch { prefs.setSupabaseSyncSettings(v) } })
        TvSettingsToggleRow("Plugin repositories & Stremio addons", "Keep sources synchronized across devices", syncAddons, { v -> scope.launch { prefs.setSupabaseSyncAddons(v) } })
        TvSettingsActionRow(title = "Sign out of Google Cloud Sync", subtitle = "Stops cloud syncing; local TV data remains intact", showChevron = false, showDivider = false, onClick = { showSignOutConfirm = true })
    }

    if (showSignOutConfirm) {
        EuthopiarGlassDialog(
            title = "Sign Out of Cloud Sync?",
            message = "Your local TV watch history, bookmarks, and plugins remain on this device.",
            confirmText = "Sign Out",
            dismissText = "Cancel",
            isDestructive = true,
            icon = Icons.Outlined.CloudOff,
            onConfirm = {
                showSignOutConfirm = false
                scope.launch {
                    syncManager.signOut()
                    Toast.makeText(context, "Signed out of Cloud Sync", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showSignOutConfirm = false }
        )
    }
}

@Composable
private fun TvSimklIntegrationsSection(
    isConnected: Boolean,
    isSyncing: Boolean,
    scrobble: Boolean,
    syncWatchlist: Boolean,
    syncHistory: Boolean,
    onOpenQr: () -> Unit,
    onKeyboardInput: () -> Unit,
    onSyncNow: () -> Unit,
    onDisconnect: () -> Unit,
    viewModel: IntegrationsSettingsViewModel
) {
    TvSettingsSectionHeader("Simkl Watchlist & History")
    if (!isConnected) {
        TvSettingsActionRow(
            title = "Connect Simkl via Phone (QR)",
            subtitle = "Authorize on Simkl.com from your phone browser and commit directly to TV",
            valueText = "QR Code",
            onClick = onOpenQr
        )
        TvSettingsActionRow(
            title = "Enter Simkl token manually",
            subtitle = "Fallback TV keyboard entry if you already have a Simkl token",
            showDivider = false,
            onClick = onKeyboardInput
        )
    } else {
        TvSettingsActionRow(
            title = "Simkl account connected",
            subtitle = "Two-way anime, TV series, and movie sync active",
            valueText = if (isSyncing) "Syncing..." else "Sync Now",
            enabled = !isSyncing,
            onClick = onSyncNow
        )
        TvSettingsToggleRow("Auto-scrobble playback", "Mark watched automatically at 80% progress", scrobble, viewModel::setSimklScrobble)
        TvSettingsToggleRow("Sync watchlist", "Keep Simkl Plan-to-Watch aligned with Library", syncWatchlist, viewModel::setSimklSyncWatchlist)
        TvSettingsToggleRow("Sync watched history", "Import and export completed episodes & movies", syncHistory, viewModel::setSimklSyncHistory)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TvDialogPillButton(text = "Manage via QR", isPrimary = false, onClick = onOpenQr, modifier = Modifier.weight(1f))
            TvDialogPillButton(text = "Disconnect Simkl", isPrimary = false, onClick = onDisconnect, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun TvTraktIntegrationsSection(
    isConnected: Boolean,
    username: String,
    isSyncing: Boolean,
    scrobble: Boolean,
    syncWatchlist: Boolean,
    syncPlayback: Boolean,
    syncHistory: Boolean,
    onOpenQr: () -> Unit,
    onKeyboardInput: () -> Unit,
    onSyncNow: () -> Unit,
    onDisconnect: () -> Unit,
    viewModel: IntegrationsSettingsViewModel
) {
    TvSettingsSectionHeader("Trakt.tv Tracking")
    if (!isConnected) {
        TvSettingsActionRow(
            title = "Connect Trakt.tv via Phone (QR)",
            subtitle = "Scan QR to authorize Trakt OAuth 2.0 PKCE on your phone, then paste the code below",
            valueText = "QR Code",
            onClick = onOpenQr
        )
        TvSettingsActionRow(
            title = "Enter Trakt authorization code",
            subtitle = "Paste your Trakt redirect URL or OAuth code (supports Phone Companion keyboard)",
            showDivider = false,
            onClick = onKeyboardInput
        )
    } else {
        TvSettingsActionRow(
            title = "Trakt.tv connected (${username.ifBlank { "Trakt User" }})",
            subtitle = "Two-way watchlist, playback resume & watched history sync active",
            valueText = if (isSyncing) "Syncing..." else "Sync Now",
            enabled = !isSyncing,
            onClick = onSyncNow
        )
        TvSettingsToggleRow("Auto-scrobble playback", "Broadcast live playback start, pause, and 85% completion to Trakt", scrobble, viewModel::setTraktScrobble)
        TvSettingsToggleRow("Sync watchlist", "Keep Trakt watchlist synchronized with Library (including deletions)", syncWatchlist, viewModel::setTraktSyncWatchlist)
        TvSettingsToggleRow("Sync playback progress", "Resume movies and episodes across Trakt-connected apps", syncPlayback, viewModel::setTraktSyncPlayback)
        TvSettingsToggleRow("Sync watched history", "Import and export completed movies & episodes", syncHistory, viewModel::setTraktSyncHistory)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TvDialogPillButton(text = "Disconnect Trakt", isPrimary = false, onClick = onDisconnect, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun TvIntegrationsDialogsHost(
    editingKeyProvider: String?,
    currentKey: String,
    showSimklKeyboardInput: Boolean,
    showDisconnectSimkl: Boolean,
    traktQrUrl: String?,
    showTraktKeyboardInput: Boolean,
    showDisconnectTrakt: Boolean,
    onDismissKeyEditor: () -> Unit,
    onDismissSimklInput: () -> Unit,
    onDismissDisconnectSimkl: () -> Unit,
    onDismissTraktQr: () -> Unit,
    onDismissTraktInput: () -> Unit,
    onDismissDisconnectTrakt: () -> Unit,
    onVerifySimklToken: (String) -> Unit,
    onVerifyTraktCode: (String) -> Unit,
    viewModel: IntegrationsSettingsViewModel
) {
    editingKeyProvider?.let { providerName ->
        TvSettingsTextInputDialog(
            title = "$providerName API Key",
            subtitle = "For faster pasting, use Manage from Phone (QR) above.",
            initialValue = currentKey,
            placeholder = "Enter API token",
            confirmText = "Save Key",
            isSecret = true,
            onConfirm = { value ->
                when (providerName) {
                    "Real-Debrid" -> viewModel.setRealDebridKey(value)
                    "AllDebrid" -> viewModel.setAllDebridKey(value)
                    "TorBox" -> viewModel.setTorBoxKey(value)
                }
                onDismissKeyEditor()
            },
            onDismiss = onDismissKeyEditor
        )
    }

    if (showSimklKeyboardInput) {
        TvSettingsTextInputDialog(
            title = "Simkl Access Token",
            subtitle = "Paste your Simkl OAuth token or redirect code.",
            placeholder = "Paste Simkl token",
            confirmText = "Connect",
            onConfirm = onVerifySimklToken,
            onDismiss = onDismissSimklInput
        )
    }

    if (showDisconnectSimkl) {
        EuthopiarGlassDialog(
            title = "Disconnect Simkl?",
            message = "Stops Simkl scrobbling and watchlist sync on this TV. Local watch history is not deleted.",
            confirmText = "Disconnect",
            dismissText = "Cancel",
            isDestructive = true,
            onConfirm = { viewModel.disconnectSimkl(); onDismissDisconnectSimkl() },
            onDismiss = onDismissDisconnectSimkl
        )
    }

    traktQrUrl?.let { authUrl ->
        TvStandaloneQrDialog(
            title = "Authorize Trakt.tv",
            subtitle = "Scan this QR code on your phone to sign in on Trakt.tv, then select 'Enter Trakt authorization code' and paste the code.",
            qrUrl = authUrl,
            onDismiss = onDismissTraktQr
        )
    }

    if (showTraktKeyboardInput) {
        TvSettingsTextInputDialog(
            title = "Trakt Authorization Code",
            subtitle = "Paste the Trakt redirect URL or authorization code.",
            placeholder = "Paste Trakt redirect URL or code",
            confirmText = "Connect",
            onConfirm = onVerifyTraktCode,
            onDismiss = onDismissTraktInput
        )
    }

    if (showDisconnectTrakt) {
        EuthopiarGlassDialog(
            title = "Disconnect Trakt.tv?",
            message = "Stops Trakt scrobbling and watchlist sync on this TV. Local watch history is not deleted.",
            confirmText = "Disconnect",
            dismissText = "Cancel",
            isDestructive = true,
            onConfirm = { viewModel.disconnectTrakt(); onDismissDisconnectTrakt() },
            onDismiss = onDismissDisconnectTrakt
        )
    }
}

private fun debridLabel(id: String): String = when (id.lowercase()) {
    "alldebrid" -> "AllDebrid"
    "torbox" -> "TorBox"
    else -> "Real-Debrid"
}

private suspend fun verifyAndStoreSimklToken(
    context: Context,
    rawInput: String,
    viewModel: IntegrationsSettingsViewModel
): String {
    val clean = rawInput.trim()
    if (clean.isEmpty()) return "Token cannot be empty"
    val prefs = PreferencesRepository.getInstance(context)
    val client = SimklClient()
    val pendingVerifier = prefs.simklCodeVerifier.firstOrNull().orEmpty()
    val token = if (clean.contains("code=", ignoreCase = true) || (pendingVerifier.isNotBlank() && clean.length < 48)) {
        val code = if (clean.contains("code=", ignoreCase = true)) clean.substringAfter("code=").substringBefore("&") else clean
        client.exchangeCodeForToken(code = code, codeVerifier = pendingVerifier).getOrNull()?.accessToken
            ?: return "Could not exchange Simkl code"
    } else clean
    val valid = client.getUserProfile(token).isSuccess
    if (!valid) return "Invalid Simkl token"
    viewModel.setSimklAuth(token)
    prefs.clearSimklCodeVerifier()
    return "Simkl connected"
}

private suspend fun verifyAndStoreTraktCode(
    context: Context,
    rawInput: String,
    viewModel: IntegrationsSettingsViewModel
): String {
    val clean = rawInput.trim()
    if (clean.isEmpty()) return "Authorization code cannot be empty"
    val prefs = PreferencesRepository.getInstance(context)
    val client = TraktClient.getInstance()
    val code = Regex("""code=([^&#]+)""").find(clean)?.groupValues?.get(1) ?: clean
    val syncVerifier = context.getSharedPreferences("trakt_auth_prefs", Context.MODE_PRIVATE)
        .getString("pending_code_verifier", null)
    val storedVerifier = prefs.traktCodeVerifier.firstOrNull()?.ifBlank { null }
    val verifier = syncVerifier ?: storedVerifier ?: client.pendingCodeVerifier
    val tokenResp = client.exchangeCodeForToken(code = code, codeVerifier = verifier).getOrNull()
        ?: return "Could not exchange Trakt code (open QR first to generate PKCE session)"
    if (tokenResp.accessToken.isBlank()) return "Invalid Trakt token response"
    val profile = client.getUserProfile(tokenResp.accessToken).getOrNull()
    val username = profile?.username?.ifBlank { "Trakt User" } ?: "Trakt User"
    viewModel.setTraktAuth(tokenResp.accessToken, tokenResp.refreshToken, username)
    prefs.clearTraktCodeVerifier()
    context.getSharedPreferences("trakt_auth_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    return "Trakt connected as $username"
}
