package com.euthopiar.tv.companion

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Base64
import com.euthopiar.app.plugin.PluginRepositoryService
import com.euthopiar.core.BuildConfig
import com.euthopiar.core.addons.AddonManifestParser
import com.euthopiar.core.addons.AddonRepository
import com.euthopiar.core.addons.addonTransportBaseUrl
import com.euthopiar.core.js.JsPluginStorage
import com.euthopiar.core.js.network.httpRequestRaw
import com.euthopiar.core.sync.simkl.SimklClient
import com.euthopiar.core.sync.supabase.SupabaseSession
import com.euthopiar.core.sync.trakt.TraktClient
import com.euthopiar.data.backup.ConfigurationBackupManager
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.data.profile.CustomAvatarRepository
import com.euthopiar.data.profile.ProfileManager
import com.euthopiar.data.profile.defaultAvatarPresets
import com.euthopiar.data.sync.MediaSyncManager
import com.euthopiar.data.sync.supabase.SupabaseSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.URLDecoder
import java.util.Locale
import java.util.UUID

sealed interface StageCommitOutcome {
    data class Staged(
        val pendingCommit: PendingTvCommit,
        val validationResults: List<ValidationItemResult>
    ) : StageCommitOutcome

    data class NoValidChanges(
        val message: String,
        val validationResults: List<ValidationItemResult>
    ) : StageCommitOutcome
}

object TvCompanionCommitEngine {

    private val allowedDebridProviders = setOf("realdebrid", "alldebrid", "torbox")
    private const val MAX_API_KEY_LENGTH = 512
    private const val MAX_AVATAR_BYTES = 512 * 1024
    private const val MAX_AVATAR_BASE64_LENGTH = 720_000
    private const val AVATAR_TARGET_PX = 256
    private val validPresetAvatarIds = (1..8).map { "avatar_$it" }.toSet()
    private val safeCustomFileNameRegex = Regex("""^[a-zA-Z0-9_.-]+\.(png|jpg|jpeg)$""")
    private val helperJson = Json { ignoreUnknownKeys = true }
    private val backgroundSyncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun maskApiKey(key: String): String {
        val clean = key.trim()
        if (clean.isEmpty()) return "Not configured"
        if (clean.length <= 4) return "••••"
        return "••••••••${clean.takeLast(4)}"
    }

    fun normalizeAndValidateRemoteUrl(
        rawUrl: String,
        allowStremioScheme: Boolean,
        serverIp: String?
    ): Result<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("URL cannot be empty"))
        if (trimmed.length > 2048) return Result.failure(IllegalArgumentException("URL is too long"))
        if (trimmed.any { it.isISOControl() || it.isWhitespace() }) {
            return Result.failure(IllegalArgumentException("URL contains invalid whitespace or control characters"))
        }

        val withScheme = if (allowStremioScheme && trimmed.startsWith("stremio://", ignoreCase = true)) {
            "https://${trimmed.substring("stremio://".length)}"
        } else {
            trimmed
        }

        val uri = runCatching { URI(withScheme) }.getOrElse {
            return Result.failure(IllegalArgumentException("Malformed URL format"))
        }
        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme != "http" && scheme != "https") {
            return Result.failure(IllegalArgumentException("URL must start with http:// or https://"))
        }
        val host = uri.host?.trim().orEmpty()
        if (host.isBlank() || !host.contains(".")) {
            return Result.failure(IllegalArgumentException("URL must include a valid host name"))
        }
        if (LanNetworkResolver.isSelfOrLoopbackHost(host, serverIp)) {
            return Result.failure(IllegalArgumentException("Localhost and TV loop addresses are not allowed"))
        }

        val finalUrl = if (allowStremioScheme) AddonRepository.normalizeAddonUrl(withScheme) else withScheme
        return Result.success(finalUrl)
    }

    suspend fun buildSnapshot(
        context: Context,
        initialSection: PortalSection,
        pendingCommit: PendingTvCommit?,
        targetProfileId: String? = null
    ): PortalSnapshotResponse = withContext(Dispatchers.IO) {
        val prefs = PreferencesRepository.getInstance(context)
        val pluginService = PluginRepositoryService.getInstance(context)
        val addonRepo = AddonRepository.getInstance(context)
        val profileManager = ProfileManager.getInstance(context)
        val syncManager = SupabaseSyncManager.getInstance(context)
        CustomAvatarRepository.initialize(context)
        addonRepo.initialize()

        val repoUrls = prefs.repositoryUrls.first().filter { it.isNotBlank() }.sorted()
        val scrapers = pluginService.getInstalledPlugins().filterNot { it.isAdultPlugin }.distinctBy { it.id }
        val addons = addonRepo.uiState.value.addons.distinctBy { it.manifestUrl }

        val repoDtos = repoUrls.map { url ->
            val matchingScrapers = scrapers.count { it.siteUrl.equals(url, ignoreCase = true) }
            val fallbackName = url.substringAfterLast("/").substringBefore(".json").ifBlank { url }
            PortalRepoDto(url = url, name = fallbackName, scraperCount = matchingScrapers)
        }

        val addonDtos = addons.map { addon ->
            val configurable = addon.manifest?.behaviorHints?.configurable == true
            val configureUrl = if (configurable) {
                val base = addonTransportBaseUrl(addon.manifestUrl)
                val query = addon.manifestUrl.substringAfter("?", "")
                if (query.isNotBlank()) "$base/configure?$query" else "$base/configure"
            } else null
            PortalAddonDto(
                manifestUrl = addon.manifestUrl,
                title = addon.displayTitle,
                version = addon.manifest?.version ?: "1.0",
                description = addon.manifest?.description.orEmpty(),
                enabled = addon.enabled,
                configurable = configurable,
                configureUrl = configureUrl
            )
        }

        val scraperDtos = scrapers.map { s ->
            PortalScraperDto(
                id = s.id,
                name = s.name,
                version = s.versionName.ifBlank { s.version.toString() },
                description = s.description,
                enabled = s.isEnabled,
                isBuiltIn = s.isBuiltIn,
                supportedTypes = s.supportedTypes
            )
        }

        val rdKey = prefs.realDebridApiKey.first()
        val adKey = prefs.allDebridApiKey.first()
        val tbKey = prefs.torBoxApiKey.first()

        val debridDto = PortalDebridDto(
            enabled = prefs.debridEnabled.first(),
            activeProvider = prefs.activeDebridProvider.first(),
            realDebridConfigured = rdKey.isNotBlank(),
            realDebridHint = maskApiKey(rdKey),
            allDebridConfigured = adKey.isNotBlank(),
            allDebridHint = maskApiKey(adKey),
            torBoxConfigured = tbKey.isNotBlank(),
            torBoxHint = maskApiKey(tbKey)
        )

        val simklDto = PortalSimklDto(
            connected = prefs.simklAccessToken.first().isNotBlank(),
            scrobbleEnabled = prefs.simklScrobbleEnabled.first(),
            syncWatchlist = prefs.simklSyncWatchlist.first(),
            syncHistory = prefs.simklSyncHistory.first()
        )

        val traktDto = PortalTraktDto(
            connected = prefs.traktAccessToken.first().isNotBlank(),
            username = prefs.traktUsername.first(),
            scrobbleEnabled = prefs.traktScrobbleEnabled.first(),
            syncWatchlist = prefs.traktSyncWatchlist.first(),
            syncPlayback = prefs.traktSyncPlayback.first(),
            syncHistory = prefs.traktSyncHistory.first()
        )

        val cloudSession = syncManager.sessionFlow.value ?: prefs.supabaseSession.firstOrNull()
        val googleDto = PortalGoogleDto(
            connected = cloudSession != null,
            email = cloudSession?.email,
            displayName = cloudSession?.displayName,
            oauthConfigured = BuildConfig.SUPABASE_URL.isNotBlank(),
            syncPlayback = prefs.supabaseSyncPlayback.first(),
            syncWatchlist = prefs.supabaseSyncWatchlist.first(),
            syncPlaylists = prefs.supabaseSyncPlaylists.first(),
            syncSettings = prefs.supabaseSyncSettings.first(),
            syncAddons = prefs.supabaseSyncAddons.first()
        )

        val activeId = profileManager.activeProfileId.value
        val allProfiles = profileManager.profiles.value
        val resolvedTargetId = targetProfileId?.takeIf { id -> allProfiles.any { it.id == id } } ?: activeId
        val avatarDto = PortalAvatarDto(
            activeProfileId = activeId,
            targetProfileId = resolvedTargetId,
            profiles = allProfiles.map { prof ->
                PortalProfileSummaryDto(
                    id = prof.id,
                    name = prof.name,
                    avatarId = prof.avatarId,
                    isActive = prof.id == activeId
                )
            },
            presets = defaultAvatarPresets.map { PortalAvatarPresetDto(id = it.id, label = it.label) },
            recentCustomAvatars = CustomAvatarRepository.recentAvatars.value.map { "custom:$it" }
        )

        val appVersion = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        }.getOrDefault("1.0.0")

        val deviceName = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}".trim()

        PortalSnapshotResponse(
            tvDeviceName = deviceName.ifBlank { "Android TV" },
            appVersion = appVersion,
            initialSection = initialSection.queryParam,
            repositories = repoDtos,
            addons = addonDtos,
            scrapers = scraperDtos,
            debrid = debridDto,
            simkl = simklDto,
            trakt = traktDto,
            google = googleDto,
            avatar = avatarDto,
            backupStats = PortalBackupStatsDto(
                repositoriesCount = repoDtos.size,
                addonsCount = addonDtos.size,
                scrapersCount = scraperDtos.size,
                profilesCount = allProfiles.size
            ),
            pendingCommit = pendingCommit?.toDto()
        )
    }

    suspend fun generateSimklAuthUrl(context: Context): String = withContext(Dispatchers.IO) {
        val client = SimklClient.getInstance()
        val authUrl = client.getAuthorizationUrl()
        val verifier = client.pendingCodeVerifier
        if (!verifier.isNullOrBlank()) {
            context.getSharedPreferences("simkl_auth_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("pending_code_verifier", verifier)
                .commit()
            PreferencesRepository.getInstance(context).setSimklCodeVerifier(verifier)
        }
        authUrl
    }

    suspend fun generateTraktAuthUrl(context: Context): String = withContext(Dispatchers.IO) {
        val client = TraktClient.getInstance()
        val authUrl = client.getAuthorizationUrl()
        val verifier = client.pendingCodeVerifier
        if (!verifier.isNullOrBlank()) {
            context.getSharedPreferences("trakt_auth_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("pending_code_verifier", verifier)
                .commit()
            PreferencesRepository.getInstance(context).setTraktCodeVerifier(verifier)
        }
        authUrl
    }

    fun generateGoogleAuthUrl(): Pair<String, Boolean> {
        val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        if (baseUrl.isBlank()) return "" to false
        return "$baseUrl/auth/v1/authorize?provider=google" to true
    }

    suspend fun validateAndStageCommit(
        context: Context,
        request: PortalCommitRequest,
        serverIp: String?
    ): StageCommitOutcome = withContext(Dispatchers.IO) {
        val prefs = PreferencesRepository.getInstance(context)
        val storage = JsPluginStorage.getInstance(context)
        val pluginService = PluginRepositoryService.getInstance(context)
        val addonRepo = AddonRepository.getInstance(context)
        addonRepo.initialize()

        val existingRepos = prefs.repositoryUrls.first().toSet()
        val existingAddons = addonRepo.uiState.value.addons
        val existingScrapers = pluginService.getInstalledPlugins().associateBy { it.id }

        val validationResults = mutableListOf<ValidationItemResult>()
        val summaryLines = mutableListOf<CommitChangeSummaryItem>()
        val warnings = mutableListOf<String>()

        // 1. Repositories to Add
        val validReposToAdd = mutableListOf<Pair<String, String>>()
        val seenAddRepos = mutableSetOf<String>()
        for (rawUrl in request.repositoriesToAdd) {
            val urlRes = normalizeAndValidateRemoteUrl(rawUrl, allowStremioScheme = false, serverIp = serverIp)
            if (urlRes.isFailure) {
                val err = urlRes.exceptionOrNull()?.message ?: "Invalid repository URL"
                validationResults.add(ValidationItemResult("repository", rawUrl, rawUrl, false, err))
                warnings.add("Skipped repo: $err")
                continue
            }
            val cleanUrl = urlRes.getOrThrow()
            val key = cleanUrl.lowercase(Locale.US)
            if (!seenAddRepos.add(key) || existingRepos.any { it.equals(cleanUrl, ignoreCase = true) }) {
                validationResults.add(ValidationItemResult("repository", cleanUrl, cleanUrl, false, "Repository is already installed"))
                warnings.add("Skipped duplicate repo: $cleanUrl")
                continue
            }
            val manifestRes = storage.fetchRepositoryManifest(cleanUrl)
            if (manifestRes.isSuccess) {
                val repoManifest = manifestRes.getOrThrow()
                val title = repoManifest.name.ifBlank { cleanUrl.substringAfterLast("/") }
                validReposToAdd.add(cleanUrl to title)
                validationResults.add(ValidationItemResult("repository", cleanUrl, title, true, resolvedTitle = title))
                summaryLines.add(
                    CommitChangeSummaryItem(
                        operation = ChangeOperation.ADD,
                        category = "Plugins",
                        title = "Add repository \"$title\"",
                        detail = "${repoManifest.scrapers.size} scrapers · ${cleanUrl.removePrefix("https://").substringBefore("/")}"
                    )
                )
            } else {
                val err = manifestRes.exceptionOrNull()?.message ?: "Repository manifest unreachable or invalid"
                validationResults.add(ValidationItemResult("repository", cleanUrl, cleanUrl, false, err))
                warnings.add("Repo failed validation ($cleanUrl): $err")
            }
        }

        // 2. Repositories to Remove
        val validReposToRemove = request.repositoriesToRemove
            .map { it.trim() }
            .distinct()
            .filter { target -> existingRepos.any { it.equals(target, ignoreCase = true) } }
        for (repoUrl in validReposToRemove) {
            val name = repoUrl.substringAfterLast("/").substringBefore(".json").ifBlank { repoUrl }
            summaryLines.add(
                CommitChangeSummaryItem(
                    operation = ChangeOperation.REMOVE,
                    category = "Plugins",
                    title = "Remove repository \"$name\"",
                    detail = "Removes repository and its installed scrapers"
                )
            )
        }

        // 3. Official Repo Sync
        if (request.syncOfficialRepos) {
            summaryLines.add(
                CommitChangeSummaryItem(
                    operation = ChangeOperation.SYNC,
                    category = "Plugins",
                    title = "Sync official repositories",
                    detail = "Installs and refreshes official community scrapers"
                )
            )
        }

        // 4. Stremio Addons to Add
        val validAddonsToAdd = mutableListOf<Pair<String, String>>()
        val seenAddAddons = mutableSetOf<String>()
        for (rawUrl in request.addonsToAdd) {
            val urlRes = normalizeAndValidateRemoteUrl(rawUrl, allowStremioScheme = true, serverIp = serverIp)
            if (urlRes.isFailure) {
                val err = urlRes.exceptionOrNull()?.message ?: "Invalid Stremio addon URL"
                validationResults.add(ValidationItemResult("addon", rawUrl, rawUrl, false, err))
                warnings.add("Skipped addon: $err")
                continue
            }
            val manifestUrl = urlRes.getOrThrow()
            val key = manifestUrl.lowercase(Locale.US)
            if (!seenAddAddons.add(key) || existingAddons.any { it.manifestUrl.equals(manifestUrl, ignoreCase = true) }) {
                validationResults.add(ValidationItemResult("addon", manifestUrl, manifestUrl, false, "Addon is already installed"))
                warnings.add("Skipped duplicate addon: $manifestUrl")
                continue
            }
            val fetchRes = runCatching {
                val response = httpRequestRaw("GET", manifestUrl, emptyMap(), "", followRedirects = true)
                if (response.status !in 200..299 || response.body.isBlank()) {
                    error("HTTP ${response.status} fetching manifest")
                }
                AddonManifestParser.parse(manifestUrl, response.body)
            }
            if (fetchRes.isSuccess) {
                val manifest = fetchRes.getOrThrow()
                val title = manifest.name.ifBlank { manifestUrl }
                validAddonsToAdd.add(manifestUrl to title)
                validationResults.add(ValidationItemResult("addon", manifestUrl, title, true, resolvedTitle = title))
                summaryLines.add(
                    CommitChangeSummaryItem(
                        operation = ChangeOperation.ADD,
                        category = "Addons",
                        title = "Install Stremio addon \"$title\"",
                        detail = "v${manifest.version.ifBlank { "1.0" }}"
                    )
                )
            } else {
                val err = fetchRes.exceptionOrNull()?.message ?: "Could not validate Stremio manifest"
                validationResults.add(ValidationItemResult("addon", manifestUrl, manifestUrl, false, err))
                warnings.add("Addon failed validation ($manifestUrl): $err")
            }
        }

        // 5. Addons to Remove & Toggle
        val validAddonsToRemove = mutableListOf<String>()
        for (url in request.addonsToRemove.distinct()) {
            val match = existingAddons.firstOrNull { it.manifestUrl.equals(url, ignoreCase = true) }
            if (match != null) {
                validAddonsToRemove.add(match.manifestUrl)
                summaryLines.add(
                    CommitChangeSummaryItem(
                        operation = ChangeOperation.REMOVE,
                        category = "Addons",
                        title = "Remove addon \"${match.displayTitle}\"",
                        detail = "Unlinks manifest from TV"
                    )
                )
            }
        }

        val validAddonToggles = mutableMapOf<String, Boolean>()
        for ((url, enabled) in request.addonToggleChanges) {
            if (validAddonsToRemove.contains(url)) continue
            val match = existingAddons.firstOrNull { it.manifestUrl.equals(url, ignoreCase = true) }
            if (match != null && match.enabled != enabled) {
                validAddonToggles[match.manifestUrl] = enabled
                summaryLines.add(
                    CommitChangeSummaryItem(
                        operation = ChangeOperation.UPDATE,
                        category = "Addons",
                        title = "${if (enabled) "Enable" else "Disable"} \"${match.displayTitle}\"",
                        detail = "Stremio addon status"
                    )
                )
            }
        }

        // 6. Scraper Toggles & Uninstalls
        val validScrapersToUninstall = mutableListOf<String>()
        for (id in request.scrapersToUninstall.distinct()) {
            val scraper = existingScrapers[id] ?: continue
            if (scraper.isBuiltIn) {
                validationResults.add(
                    ValidationItemResult("scraper", id, scraper.name, false, "Built-in scrapers cannot be uninstalled")
                )
                warnings.add("Protected built-in scraper: ${scraper.name}")
                continue
            }
            validScrapersToUninstall.add(id)
            summaryLines.add(
                CommitChangeSummaryItem(
                    operation = ChangeOperation.REMOVE,
                    category = "Scrapers",
                    title = "Uninstall scraper \"${scraper.name}\"",
                    detail = "Removes provider from stream resolution"
                )
            )
        }

        val validScraperToggles = mutableMapOf<String, Boolean>()
        for ((id, enabled) in request.scraperToggleChanges) {
            if (validScrapersToUninstall.contains(id)) continue
            val scraper = existingScrapers[id] ?: continue
            if (scraper.isEnabled != enabled) {
                validScraperToggles[id] = enabled
                summaryLines.add(
                    CommitChangeSummaryItem(
                        operation = ChangeOperation.UPDATE,
                        category = "Scrapers",
                        title = "${if (enabled) "Enable" else "Disable"} \"${scraper.name}\"",
                        detail = "Scraper state"
                    )
                )
            }
        }

        // 7. Debrid Changes
        var sanitizedDebridPatch: DebridCommitPatch? = null
        request.debridChanges?.let { patch ->
            val currentEnabled = prefs.debridEnabled.first()
            val currentProvider = prefs.activeDebridProvider.first()
            val enabledDiff = patch.enabled?.takeIf { it != currentEnabled }
            val providerDiff = patch.activeProvider?.trim()?.lowercase(Locale.US)
                ?.takeIf { it in allowedDebridProviders && it != currentProvider }

            val rdKey = sanitizeApiKey(patch.realDebridKey, "Real-Debrid", validationResults, warnings)
            val adKey = sanitizeApiKey(patch.allDebridKey, "AllDebrid", validationResults, warnings)
            val tbKey = sanitizeApiKey(patch.torBoxKey, "TorBox", validationResults, warnings)

            if (enabledDiff != null || providerDiff != null || rdKey != null || adKey != null || tbKey != null) {
                sanitizedDebridPatch = DebridCommitPatch(
                    enabled = enabledDiff,
                    activeProvider = providerDiff,
                    realDebridKey = rdKey,
                    allDebridKey = adKey,
                    torBoxKey = tbKey
                )
                if (enabledDiff != null) {
                    summaryLines.add(
                        CommitChangeSummaryItem(
                            operation = ChangeOperation.UPDATE,
                            category = "Debrid",
                            title = if (enabledDiff) "Enable Debrid Cloud Services" else "Disable Debrid Cloud Services"
                        )
                    )
                }
                if (providerDiff != null) {
                    summaryLines.add(
                        CommitChangeSummaryItem(
                            operation = ChangeOperation.UPDATE,
                            category = "Debrid",
                            title = "Switch active Debrid provider to ${providerLabel(providerDiff)}"
                        )
                    )
                }
                addDebridKeySummary(summaryLines, "Real-Debrid", rdKey)
                addDebridKeySummary(summaryLines, "AllDebrid", adKey)
                addDebridKeySummary(summaryLines, "TorBox", tbKey)
            }
        }

        // 8. Simkl Changes
        var resolvedSimklToken: String? = null
        var simklDisconnect = false
        var simklScrobbleDiff: Boolean? = null
        var simklWatchlistDiff: Boolean? = null
        var simklHistoryDiff: Boolean? = null

        request.simklChanges?.let { patch ->
            if (patch.disconnect) {
                if (prefs.simklAccessToken.first().isNotBlank()) {
                    simklDisconnect = true
                    summaryLines.add(
                        CommitChangeSummaryItem(
                            operation = ChangeOperation.REMOVE,
                            category = "Simkl",
                            title = "Disconnect Simkl account",
                            detail = "Stops automated scrobbling and watchlist sync"
                        )
                    )
                }
            } else if (!patch.codeOrToken.isNullOrBlank()) {
                val raw = patch.codeOrToken.trim()
                val simklClient = SimklClient.getInstance()
                val syncVerifier = context.getSharedPreferences("simkl_auth_prefs", Context.MODE_PRIVATE)
                    .getString("pending_code_verifier", null)
                val storedVerifier = prefs.simklCodeVerifier.firstOrNull()?.ifBlank { null }
                val verifier = syncVerifier ?: storedVerifier ?: simklClient.pendingCodeVerifier

                val extractedCode = Regex("""code=([^&]+)""").find(raw)?.groupValues?.get(1) ?: raw
                val exchangeRes = simklClient.exchangeCodeForToken(extractedCode, codeVerifier = verifier)
                val candidateToken = if (exchangeRes.isSuccess && exchangeRes.getOrThrow().accessToken.isNotBlank()) {
                    exchangeRes.getOrThrow().accessToken
                } else {
                    extractedCode
                }
                val profileRes = simklClient.getUserProfile(candidateToken)
                if (profileRes.isSuccess) {
                    resolvedSimklToken = candidateToken
                    validationResults.add(ValidationItemResult("simkl", "simkl", "Simkl Account", true, resolvedTitle = "Verified"))
                    summaryLines.add(
                        CommitChangeSummaryItem(
                            operation = ChangeOperation.ADD,
                            category = "Simkl",
                            title = "Link Simkl account",
                            detail = "Verified token ready for sync & scrobbling"
                        )
                    )
                } else {
                    val err = exchangeRes.exceptionOrNull()?.message
                        ?: profileRes.exceptionOrNull()?.message
                        ?: "Invalid Simkl authorization code or token"
                    validationResults.add(ValidationItemResult("simkl", "simkl", "Simkl Account", false, err))
                    warnings.add("Simkl verification failed: $err")
                }
            }

            if (!simklDisconnect) {
                patch.scrobbleEnabled?.takeIf { it != prefs.simklScrobbleEnabled.first() }?.let {
                    simklScrobbleDiff = it
                    summaryLines.add(
                        CommitChangeSummaryItem(
                            operation = ChangeOperation.UPDATE,
                            category = "Simkl",
                            title = "${if (it) "Enable" else "Disable"} Simkl live scrobbling"
                        )
                    )
                }
                patch.syncWatchlist?.takeIf { it != prefs.simklSyncWatchlist.first() }?.let {
                    simklWatchlistDiff = it
                    summaryLines.add(
                        CommitChangeSummaryItem(
                            operation = ChangeOperation.UPDATE,
                            category = "Simkl",
                            title = "${if (it) "Enable" else "Disable"} Simkl Plan to Watch sync"
                        )
                    )
                }
                patch.syncHistory?.takeIf { it != prefs.simklSyncHistory.first() }?.let {
                    simklHistoryDiff = it
                    summaryLines.add(
                        CommitChangeSummaryItem(
                            operation = ChangeOperation.UPDATE,
                            category = "Simkl",
                            title = "${if (it) "Enable" else "Disable"} Simkl watch history sync"
                        )
                    )
                }
            }
        }

        // 9. Trakt Changes
        var resolvedTraktAccessToken: String? = null
        var resolvedTraktRefreshToken: String? = null
        var resolvedTraktUsername: String? = null
        var traktDisconnect = false
        var traktScrobbleDiff: Boolean? = null
        var traktWatchlistDiff: Boolean? = null
        var traktPlaybackDiff: Boolean? = null
        var traktHistoryDiff: Boolean? = null

        request.traktChanges?.let { patch ->
            if (patch.disconnect) {
                if (prefs.traktAccessToken.first().isNotBlank()) {
                    traktDisconnect = true
                    summaryLines.add(
                        CommitChangeSummaryItem(
                            operation = ChangeOperation.REMOVE,
                            category = "Trakt",
                            title = "Disconnect Trakt.tv account",
                            detail = "Stops automated scrobbling and Trakt sync"
                        )
                    )
                }
            } else if (!patch.codeOrToken.isNullOrBlank()) {
                val raw = patch.codeOrToken.trim()
                val traktClient = TraktClient.getInstance()
                val syncVerifier = context.getSharedPreferences("trakt_auth_prefs", Context.MODE_PRIVATE)
                    .getString("pending_code_verifier", null)
                val storedVerifier = prefs.traktCodeVerifier.firstOrNull()?.ifBlank { null }
                val verifier = syncVerifier ?: storedVerifier ?: traktClient.pendingCodeVerifier

                val extractedCode = Regex("""code=([^&#]+)""").find(raw)?.groupValues?.get(1) ?: raw
                val exchangeRes = traktClient.exchangeCodeForToken(code = extractedCode, codeVerifier = verifier)
                val candidateAccess = if (exchangeRes.isSuccess && exchangeRes.getOrThrow().accessToken.isNotBlank()) {
                    exchangeRes.getOrThrow().accessToken
                } else {
                    extractedCode
                }
                val candidateRefresh = exchangeRes.getOrNull()?.refreshToken.orEmpty()
                val profileRes = traktClient.getUserProfile(candidateAccess)
                if (profileRes.isSuccess) {
                    val username = profileRes.getOrThrow().username.ifBlank { "Trakt User" }
                    resolvedTraktAccessToken = candidateAccess
                    resolvedTraktRefreshToken = candidateRefresh
                    resolvedTraktUsername = username
                    validationResults.add(ValidationItemResult("trakt", "trakt", "Trakt.tv Account", true, resolvedTitle = username))
                    summaryLines.add(
                        CommitChangeSummaryItem(
                            operation = ChangeOperation.ADD,
                            category = "Trakt",
                            title = "Link Trakt.tv ($username)",
                            detail = "Verified token ready for scrobbling and two-way sync"
                        )
                    )
                } else {
                    val err = exchangeRes.exceptionOrNull()?.message
                        ?: profileRes.exceptionOrNull()?.message
                        ?: "Invalid Trakt authorization code or token"
                    validationResults.add(ValidationItemResult("trakt", "trakt", "Trakt.tv Account", false, err))
                    warnings.add("Trakt verification failed: $err")
                }
            }

            if (!traktDisconnect) {
                patch.scrobbleEnabled?.takeIf { it != prefs.traktScrobbleEnabled.first() }?.let {
                    traktScrobbleDiff = it
                    summaryLines.add(
                        CommitChangeSummaryItem(
                            operation = ChangeOperation.UPDATE,
                            category = "Trakt",
                            title = "${if (it) "Enable" else "Disable"} Trakt auto-scrobbling"
                        )
                    )
                }
                patch.syncWatchlist?.takeIf { it != prefs.traktSyncWatchlist.first() }?.let {
                    traktWatchlistDiff = it
                    summaryLines.add(
                        CommitChangeSummaryItem(
                            operation = ChangeOperation.UPDATE,
                            category = "Trakt",
                            title = "${if (it) "Enable" else "Disable"} Trakt watchlist sync"
                        )
                    )
                }
                patch.syncPlayback?.takeIf { it != prefs.traktSyncPlayback.first() }?.let {
                    traktPlaybackDiff = it
                    summaryLines.add(
                        CommitChangeSummaryItem(
                            operation = ChangeOperation.UPDATE,
                            category = "Trakt",
                            title = "${if (it) "Enable" else "Disable"} Trakt playback progress sync"
                        )
                    )
                }
                patch.syncHistory?.takeIf { it != prefs.traktSyncHistory.first() }?.let {
                    traktHistoryDiff = it
                    summaryLines.add(
                        CommitChangeSummaryItem(
                            operation = ChangeOperation.UPDATE,
                            category = "Trakt",
                            title = "${if (it) "Enable" else "Disable"} Trakt watch history sync"
                        )
                    )
                }
            }
        }

        // 10. Google / Supabase Cloud Sync
        var resolvedSupabaseSession: SupabaseSession? = null
        var googleSignOut = false
        var googleSyncPlaybackDiff: Boolean? = null
        var googleSyncWatchlistDiff: Boolean? = null
        var googleSyncPlaylistsDiff: Boolean? = null
        var googleSyncSettingsDiff: Boolean? = null
        var googleSyncAddonsDiff: Boolean? = null

        request.googleChanges?.let { patch ->
            val syncManager = SupabaseSyncManager.getInstance(context)
            val existingSession = syncManager.sessionFlow.value ?: prefs.supabaseSession.firstOrNull()
            if (patch.signOut) {
                if (existingSession != null) {
                    googleSignOut = true
                    summaryLines.add(
                        CommitChangeSummaryItem(
                            operation = ChangeOperation.REMOVE,
                            category = "Cloud Sync",
                            title = "Sign out of Google Cloud Sync",
                            detail = "Keeps local TV data intact"
                        )
                    )
                }
            } else if (!patch.tokenOrRedirectUrl.isNullOrBlank()) {
                val parsedCred = parseGoogleCompanionCredential(patch.tokenOrRedirectUrl)
                if (parsedCred.error != null) {
                    validationResults.add(ValidationItemResult("google", "google", "Google Cloud Sync", false, parsedCred.error))
                    warnings.add("Google Cloud Sync: ${parsedCred.error}")
                } else {
                    val authRes = when {
                        !parsedCred.refreshToken.isNullOrBlank() -> syncManager.authClient.refreshSession(parsedCred.refreshToken)
                        !parsedCred.googleIdToken.isNullOrBlank() -> syncManager.authClient.signInWithGoogleIdToken(parsedCred.googleIdToken)
                        else -> Result.failure(IllegalArgumentException("Missing Supabase refresh token or Google ID token"))
                    }
                    if (authRes.isSuccess) {
                        val session = authRes.getOrThrow()
                        val accountLabel = session.email?.ifBlank { null } ?: session.displayName ?: "Cloud Account"
                        resolvedSupabaseSession = session
                        validationResults.add(ValidationItemResult("google", "google", "Google Cloud Sync", true, resolvedTitle = accountLabel))
                        summaryLines.add(
                            CommitChangeSummaryItem(
                                operation = ChangeOperation.ADD,
                                category = "Cloud Sync",
                                title = "Sign in to Google Cloud Sync",
                                detail = accountLabel
                            )
                        )
                    } else {
                        val err = authRes.exceptionOrNull()?.message ?: "Could not verify Google / Supabase session"
                        validationResults.add(ValidationItemResult("google", "google", "Google Cloud Sync", false, err))
                        warnings.add("Google Cloud Sync failed: $err")
                    }
                }
            }

            if (!googleSignOut) {
                patch.syncPlayback?.takeIf { it != prefs.supabaseSyncPlayback.first() }?.let {
                    googleSyncPlaybackDiff = it
                    summaryLines.add(CommitChangeSummaryItem(ChangeOperation.UPDATE, "Cloud Sync", "${if (it) "Enable" else "Disable"} watch progress sync"))
                }
                patch.syncWatchlist?.takeIf { it != prefs.supabaseSyncWatchlist.first() }?.let {
                    googleSyncWatchlistDiff = it
                    summaryLines.add(CommitChangeSummaryItem(ChangeOperation.UPDATE, "Cloud Sync", "${if (it) "Enable" else "Disable"} watchlist sync"))
                }
                patch.syncPlaylists?.takeIf { it != prefs.supabaseSyncPlaylists.first() }?.let {
                    googleSyncPlaylistsDiff = it
                    summaryLines.add(CommitChangeSummaryItem(ChangeOperation.UPDATE, "Cloud Sync", "${if (it) "Enable" else "Disable"} playlist sync"))
                }
                patch.syncSettings?.takeIf { it != prefs.supabaseSyncSettings.first() }?.let {
                    googleSyncSettingsDiff = it
                    summaryLines.add(CommitChangeSummaryItem(ChangeOperation.UPDATE, "Cloud Sync", "${if (it) "Enable" else "Disable"} settings sync"))
                }
                patch.syncAddons?.takeIf { it != prefs.supabaseSyncAddons.first() }?.let {
                    googleSyncAddonsDiff = it
                    summaryLines.add(CommitChangeSummaryItem(ChangeOperation.UPDATE, "Cloud Sync", "${if (it) "Enable" else "Disable"} addon & repo sync"))
                }
            }
        }

        // 11. Profile Avatar Update
        var validatedAvatar: ValidatedAvatarUpdate? = null
        request.avatarChanges?.let { patch ->
            val avatarOutcome = validateAvatarPatch(context, patch)
            if (avatarOutcome.isSuccess) {
                val (avatarUpdate, summaryItem) = avatarOutcome.getOrThrow()
                validatedAvatar = avatarUpdate
                validationResults.add(ValidationItemResult("avatar", "avatar", "Profile Avatar", true))
                summaryLines.add(summaryItem)
            } else {
                val err = avatarOutcome.exceptionOrNull()?.message ?: "Invalid profile avatar"
                validationResults.add(ValidationItemResult("avatar", "avatar", "Profile Avatar", false, err))
                warnings.add("Avatar rejected: $err")
            }
        }

        // 12. Backup JSON Restore
        var validBackupInspection: com.euthopiar.data.backup.BackupInspectionResult? = null
        if (!request.backupRestoreJson.isNullOrBlank()) {
            val backupMgr = ConfigurationBackupManager(context)
            val inspection = backupMgr.inspectBackupJson(request.backupRestoreJson)
            if (inspection.isValid && inspection.summary != null) {
                validBackupInspection = inspection
                val s = inspection.summary
                validationResults.add(ValidationItemResult("backup", "backup", "Configuration Backup", true))
                summaryLines.add(
                    CommitChangeSummaryItem(
                        operation = ChangeOperation.RESTORE,
                        category = "Backup",
                        title = "Restore configuration backup",
                        detail = "${s.preferencesCount} settings · ${s.repositoriesCount} repos · ${s.addonsCount} addons · ${s.savedContentCount} saved"
                    )
                )
            } else {
                val err = inspection.errorMessage ?: "Invalid backup JSON file"
                validationResults.add(ValidationItemResult("backup", "backup", "Configuration Backup", false, err))
                warnings.add("Backup file rejected: $err")
            }
        }

        if (summaryLines.isEmpty()) {
            val msg = warnings.firstOrNull() ?: "No valid changes to commit"
            return@withContext StageCommitOutcome.NoValidChanges(msg, validationResults)
        }

        val payload = ValidatedCommitPayload(
            repositoriesToAdd = validReposToAdd,
            repositoriesToRemove = validReposToRemove,
            syncOfficialRepos = request.syncOfficialRepos,
            addonsToAdd = validAddonsToAdd,
            addonsToRemove = validAddonsToRemove,
            addonToggleChanges = validAddonToggles,
            scraperToggleChanges = validScraperToggles,
            scrapersToUninstall = validScrapersToUninstall,
            debridChanges = sanitizedDebridPatch,
            resolvedSimklToken = resolvedSimklToken,
            simklDisconnect = simklDisconnect,
            simklScrobble = simklScrobbleDiff,
            simklSyncWatchlist = simklWatchlistDiff,
            simklSyncHistory = simklHistoryDiff,
            resolvedTraktAccessToken = resolvedTraktAccessToken,
            resolvedTraktRefreshToken = resolvedTraktRefreshToken,
            resolvedTraktUsername = resolvedTraktUsername,
            traktDisconnect = traktDisconnect,
            traktScrobble = traktScrobbleDiff,
            traktSyncWatchlist = traktWatchlistDiff,
            traktSyncPlayback = traktPlaybackDiff,
            traktSyncHistory = traktHistoryDiff,
            resolvedSupabaseSession = resolvedSupabaseSession,
            googleSignOut = googleSignOut,
            googleSyncPlayback = googleSyncPlaybackDiff,
            googleSyncWatchlist = googleSyncWatchlistDiff,
            googleSyncPlaylists = googleSyncPlaylistsDiff,
            googleSyncSettings = googleSyncSettingsDiff,
            googleSyncAddons = googleSyncAddonsDiff,
            avatarUpdate = validatedAvatar,
            backupInspection = validBackupInspection
        )

        StageCommitOutcome.Staged(
            pendingCommit = PendingTvCommit(
                commitId = UUID.randomUUID().toString().take(12),
                createdAtMs = System.currentTimeMillis(),
                summary = summaryLines,
                warnings = warnings,
                status = CommitApprovalStatus.AWAITING_TV_CONFIRMATION,
                payload = payload
            ),
            validationResults = validationResults
        )
    }

    suspend fun applyApprovedCommit(
        context: Context,
        commit: PendingTvCommit,
        onAvatarResolved: ((String) -> Unit)? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val prefs = PreferencesRepository.getInstance(context)
            val pluginService = PluginRepositoryService.getInstance(context)
            val addonRepo = AddonRepository.getInstance(context)
            val syncManager = SupabaseSyncManager.getInstance(context)
            addonRepo.initialize()

            val payload = commit.payload
            var shouldScheduleCloudSync = false

            // 1. Optional full backup restore first (if user uploaded one)
            payload.backupInspection?.rootJson?.let { rootJson ->
                ConfigurationBackupManager(context).applyBackup(rootJson).getOrThrow()
                shouldScheduleCloudSync = true
            }

            // 2. Repositories add / remove / official sync
            for ((url, _) in payload.repositoriesToAdd) {
                val installed = pluginService.installAllFromRepo(url)
                if (installed >= 0) {
                    prefs.addRepositoryUrl(url)
                    shouldScheduleCloudSync = true
                }
            }
            for (url in payload.repositoriesToRemove) {
                pluginService.removeRepository(url)
                prefs.addPendingDeletedAddonUrl(url)
                shouldScheduleCloudSync = true
            }
            if (payload.syncOfficialRepos) {
                val existing = prefs.repositoryUrls.first().filter { it.isNotBlank() }
                val targets = existing.ifEmpty {
                    prefs.addRepositoryUrl(PluginRepositoryService.DEFAULT_REPO_URL)
                    listOf(PluginRepositoryService.DEFAULT_REPO_URL)
                }
                for (url in targets) {
                    pluginService.installAllFromRepo(url)
                }
                shouldScheduleCloudSync = true
            }

            // 3. Stremio Addons add / remove / toggle
            for ((url, _) in payload.addonsToAdd) {
                if (addonRepo.installAddon(url).isSuccess) {
                    shouldScheduleCloudSync = true
                }
            }
            for (url in payload.addonsToRemove) {
                addonRepo.removeAddon(url)
                prefs.addPendingDeletedAddonUrl(url)
                shouldScheduleCloudSync = true
            }
            for ((url, enabled) in payload.addonToggleChanges) {
                addonRepo.toggleAddon(url, enabled)
                shouldScheduleCloudSync = true
            }

            // 4. Scrapers toggle / uninstall
            val installedMap = pluginService.getInstalledPlugins().associateBy { it.id }
            for ((id, enabled) in payload.scraperToggleChanges) {
                val manifest = installedMap[id] ?: continue
                pluginService.setPluginEnabled(manifest, enabled)
                shouldScheduleCloudSync = true
            }
            for (id in payload.scrapersToUninstall) {
                val manifest = installedMap[id] ?: continue
                if (!manifest.isBuiltIn) {
                    pluginService.uninstallPlugin(id)
                    shouldScheduleCloudSync = true
                }
            }

            // 5. Debrid changes
            payload.debridChanges?.let { patch ->
                patch.enabled?.let { prefs.setDebridEnabled(it); shouldScheduleCloudSync = true }
                patch.activeProvider?.let { prefs.setActiveDebridProvider(it); shouldScheduleCloudSync = true }
                patch.realDebridKey?.let { prefs.setRealDebridApiKey(it) }
                patch.allDebridKey?.let { prefs.setAllDebridApiKey(it) }
                patch.torBoxKey?.let { prefs.setTorBoxApiKey(it) }
            }

            // 6. Simkl changes
            if (payload.simklDisconnect) {
                MediaSyncManager.getInstance(context).notifySimklDisconnected()
                prefs.clearSimklAuth()
                prefs.setSimklScrobbleEnabled(false)
            } else {
                payload.resolvedSimklToken?.let { token ->
                    prefs.setSimklAuth(token)
                    prefs.setSimklScrobbleEnabled(true)
                    prefs.clearSimklCodeVerifier()
                    context.getSharedPreferences("simkl_auth_prefs", Context.MODE_PRIVATE).edit().clear().commit()
                    backgroundSyncScope.launch {
                        runCatching { MediaSyncManager.getInstance(context.applicationContext).syncSimklNow() }
                    }
                }
                payload.simklScrobble?.let { prefs.setSimklScrobbleEnabled(it); shouldScheduleCloudSync = true }
                payload.simklSyncWatchlist?.let { prefs.setSimklSyncWatchlist(it); shouldScheduleCloudSync = true }
                payload.simklSyncHistory?.let { prefs.setSimklSyncHistory(it); shouldScheduleCloudSync = true }
            }

            // 7. Trakt changes
            if (payload.traktDisconnect) {
                MediaSyncManager.getInstance(context).notifyTraktDisconnected()
                prefs.clearTraktAuth()
                prefs.setTraktScrobbleEnabled(false)
            } else {
                payload.resolvedTraktAccessToken?.let { accessToken ->
                    val refreshToken = payload.resolvedTraktRefreshToken.orEmpty()
                    val username = payload.resolvedTraktUsername?.ifBlank { "Trakt User" } ?: "Trakt User"
                    prefs.setTraktAuth(accessToken, refreshToken, username)
                    prefs.setTraktScrobbleEnabled(true)
                    prefs.clearTraktCodeVerifier()
                    context.getSharedPreferences("trakt_auth_prefs", Context.MODE_PRIVATE).edit().clear().commit()
                    backgroundSyncScope.launch {
                        runCatching { MediaSyncManager.getInstance(context.applicationContext).syncTraktNow() }
                    }
                }
                payload.traktScrobble?.let { prefs.setTraktScrobbleEnabled(it); shouldScheduleCloudSync = true }
                payload.traktSyncWatchlist?.let { prefs.setTraktSyncWatchlist(it); shouldScheduleCloudSync = true }
                payload.traktSyncPlayback?.let { prefs.setTraktSyncPlayback(it); shouldScheduleCloudSync = true }
                payload.traktSyncHistory?.let { prefs.setTraktSyncHistory(it); shouldScheduleCloudSync = true }
            }

            // 8. Google / Supabase Cloud Sync changes
            if (payload.googleSignOut) {
                syncManager.signOut()
                shouldScheduleCloudSync = false
            } else {
                payload.googleSyncPlayback?.let { prefs.setSupabaseSyncPlayback(it); shouldScheduleCloudSync = true }
                payload.googleSyncWatchlist?.let { prefs.setSupabaseSyncWatchlist(it); shouldScheduleCloudSync = true }
                payload.googleSyncPlaylists?.let { prefs.setSupabaseSyncPlaylists(it); shouldScheduleCloudSync = true }
                payload.googleSyncSettings?.let { prefs.setSupabaseSyncSettings(it); shouldScheduleCloudSync = true }
                payload.googleSyncAddons?.let { prefs.setSupabaseSyncAddons(it); shouldScheduleCloudSync = true }

                payload.resolvedSupabaseSession?.let { verifiedSession ->
                    syncManager.restoreSessionFromCompanion(verifiedSession).getOrThrow()
                    shouldScheduleCloudSync = false
                }
            }

            // 9. Profile Avatar Update
            payload.avatarUpdate?.let { avatarPatch ->
                val resolvedAvatarId = when {
                    avatarPatch.decodedCustomPngBytes != null -> {
                        val bmp = BitmapFactory.decodeByteArray(
                            avatarPatch.decodedCustomPngBytes,
                            0,
                            avatarPatch.decodedCustomPngBytes.size
                        ) ?: error("Failed to decode validated avatar image")
                        try {
                            CustomAvatarRepository.saveCroppedAvatar(context, bmp)
                        } finally {
                            if (!bmp.isRecycled) bmp.recycle()
                        }
                    }
                    !avatarPatch.presetOrRecentAvatarId.isNullOrBlank() -> avatarPatch.presetOrRecentAvatarId
                    else -> null
                }
                if (resolvedAvatarId != null) {
                    val profileManager = ProfileManager.getInstance(context)
                    val target = profileManager.profiles.value.firstOrNull { it.id == avatarPatch.targetProfileId }
                        ?: profileManager.activeProfile.value
                    profileManager.updateProfile(
                        target.copy(
                            avatarId = resolvedAvatarId,
                            avatarPresetId = resolvedAvatarId
                        )
                    )
                    onAvatarResolved?.invoke(resolvedAvatarId)
                }
            }

            if (shouldScheduleCloudSync) {
                syncManager.scheduleSync()
            }

            val count = commit.summary.size
            "Applied $count change${if (count == 1) "" else "s"} to TV"
        }
    }

    private data class ParsedGoogleCredential(
        val refreshToken: String? = null,
        val googleIdToken: String? = null,
        val error: String? = null
    )

    private fun parseGoogleCompanionCredential(rawInput: String): ParsedGoogleCredential {
        val clean = rawInput.trim()
        if (clean.isEmpty()) return ParsedGoogleCredential(error = "Credential input cannot be empty")
        if (clean.length > 8192) return ParsedGoogleCredential(error = "Credential input exceeds limit")

        if (clean.startsWith("{")) {
            val obj = runCatching { helperJson.parseToJsonElement(clean).jsonObject }.getOrNull()
                ?: return ParsedGoogleCredential(error = "Malformed session JSON")
            val refresh = (obj["refresh_token"] ?: obj["refreshToken"])?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotEmpty() }
            val idTok = (obj["id_token"] ?: obj["idToken"])?.jsonPrimitive?.content?.trim()?.takeIf { it.isNotEmpty() }
            return when {
                refresh != null -> ParsedGoogleCredential(refreshToken = refresh)
                idTok != null -> ParsedGoogleCredential(googleIdToken = idTok)
                else -> ParsedGoogleCredential(error = "Session JSON does not contain refresh_token or id_token")
            }
        }

        val refreshMatch = Regex("""(?:^|[#?&])refresh_token=([^&#\s]+)""").find(clean)
        if (refreshMatch != null) {
            val decoded = runCatching { URLDecoder.decode(refreshMatch.groupValues[1], "UTF-8") }.getOrDefault(refreshMatch.groupValues[1]).trim()
            if (decoded.isNotEmpty()) return ParsedGoogleCredential(refreshToken = decoded)
        }

        val idTokenMatch = Regex("""(?:^|[#?&])id_token=([^&#\s]+)""").find(clean)
        if (idTokenMatch != null) {
            val decoded = runCatching { URLDecoder.decode(idTokenMatch.groupValues[1], "UTF-8") }.getOrDefault(idTokenMatch.groupValues[1]).trim()
            if (decoded.isNotEmpty()) return ParsedGoogleCredential(googleIdToken = decoded)
        }

        if (clean.contains("://") && clean.contains("access_token=", ignoreCase = true)) {
            return ParsedGoogleCredential(error = "Redirect URL missing refresh_token. Copy the complete URL after Google sign-in.")
        }

        if (clean.count { it == '.' } == 2 && clean.startsWith("eyJ")) {
            val issuer = extractJwtIssuer(clean)
            if (issuer != null && issuer.contains("accounts.google.com", ignoreCase = true)) {
                return ParsedGoogleCredential(googleIdToken = clean)
            }
            return ParsedGoogleCredential(error = "Paste your Supabase refresh_token or full redirect link (not an access token JWT).")
        }

        if (clean.any { it.isWhitespace() || it.isISOControl() }) {
            return ParsedGoogleCredential(error = "Token contains invalid whitespace")
        }
        return ParsedGoogleCredential(refreshToken = clean)
    }

    private fun extractJwtIssuer(jwt: String): String? = runCatching {
        val payloadPart = jwt.split('.').getOrNull(1) ?: return null
        val decoded = Base64.decode(payloadPart, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val obj = helperJson.parseToJsonElement(decoded.toString(Charsets.UTF_8)).jsonObject
        obj["iss"]?.jsonPrimitive?.content
    }.getOrNull()

    private fun validateAvatarPatch(
        context: Context,
        patch: AvatarCommitPatch
    ): Result<Pair<ValidatedAvatarUpdate, CommitChangeSummaryItem>> {
        val profileManager = ProfileManager.getInstance(context)
        val targetProfile = patch.profileId?.let { id -> profileManager.profiles.value.firstOrNull { it.id == id } }
            ?: profileManager.activeProfile.value

        val rawB64 = patch.customImageBase64?.trim()
        if (!rawB64.isNullOrEmpty()) {
            if (rawB64.length > MAX_AVATAR_BASE64_LENGTH) {
                return Result.failure(IllegalArgumentException("Avatar image exceeds 512 KB upload limit"))
            }
            val cleanedB64 = if (rawB64.startsWith("data:", ignoreCase = true)) {
                val lowerPrefix = rawB64.substringBefore(",", "").lowercase(Locale.US)
                if (lowerPrefix != "data:image/png;base64" &&
                    lowerPrefix != "data:image/jpeg;base64" &&
                    lowerPrefix != "data:image/jpg;base64"
                ) {
                    return Result.failure(IllegalArgumentException("Only PNG and JPEG avatar images are supported"))
                }
                rawB64.substringAfter(",", "")
            } else {
                rawB64
            }

            val rawBytes = runCatching { Base64.decode(cleanedB64, Base64.DEFAULT) }.getOrNull()
                ?: return Result.failure(IllegalArgumentException("Malformed base64 image data"))
            if (rawBytes.isEmpty() || rawBytes.size > MAX_AVATAR_BYTES) {
                return Result.failure(IllegalArgumentException("Avatar image exceeds 512 KB limit"))
            }
            if (!isPngOrJpeg(rawBytes)) {
                return Result.failure(IllegalArgumentException("File is not a valid PNG or JPEG image"))
            }

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
            if (boundsOpts.outWidth !in 1..4096 || boundsOpts.outHeight !in 1..4096) {
                return Result.failure(IllegalArgumentException("Invalid avatar image dimensions"))
            }

            var sampleSize = 1
            while ((boundsOpts.outWidth / sampleSize) > AVATAR_TARGET_PX * 2 ||
                (boundsOpts.outHeight / sampleSize) > AVATAR_TARGET_PX * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return Result.failure(IllegalArgumentException("Unable to decode avatar image"))

            val pngBytes = try {
                val minSide = minOf(decoded.width, decoded.height)
                val cropX = (decoded.width - minSide) / 2
                val cropY = (decoded.height - minSide) / 2
                val square = if (decoded.width != decoded.height) {
                    Bitmap.createBitmap(decoded, cropX, cropY, minSide, minSide)
                } else decoded
                val scaled = if (square.width > AVATAR_TARGET_PX) {
                    Bitmap.createScaledBitmap(square, AVATAR_TARGET_PX, AVATAR_TARGET_PX, true)
                } else square
                try {
                    ByteArrayOutputStream().use { baos ->
                        scaled.compress(Bitmap.CompressFormat.PNG, 100, baos)
                        baos.toByteArray()
                    }
                } finally {
                    if (scaled !== square && !scaled.isRecycled) scaled.recycle()
                    if (square !== decoded && !square.isRecycled) square.recycle()
                }
            } finally {
                if (!decoded.isRecycled) decoded.recycle()
            }

            if (pngBytes.isEmpty() || pngBytes.size > MAX_AVATAR_BYTES) {
                return Result.failure(IllegalArgumentException("Processed avatar exceeds 512 KB limit"))
            }

            return Result.success(
                ValidatedAvatarUpdate(
                    targetProfileId = targetProfile.id,
                    decodedCustomPngBytes = pngBytes
                ) to CommitChangeSummaryItem(
                    operation = ChangeOperation.UPDATE,
                    category = "Profile",
                    title = "Update avatar for \"${targetProfile.name}\"",
                    detail = "Custom photo (${(rawBytes.size / 1024).coerceAtLeast(1)} KB)"
                )
            )
        }

        val candidateId = patch.presetOrRecentAvatarId?.trim().orEmpty()
        if (candidateId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Select a preset or upload a PNG/JPEG avatar"))
        }

        val isValidPreset = candidateId in validPresetAvatarIds
        val isValidCustom = if (candidateId.startsWith("custom:")) {
            val fileName = candidateId.removePrefix("custom:")
            !fileName.contains("..") && !fileName.contains("/") && !fileName.contains("\\") &&
                safeCustomFileNameRegex.matches(fileName) &&
                CustomAvatarRepository.getAvatarFile(context, fileName).exists()
        } else false

        if (!isValidPreset && !isValidCustom) {
            return Result.failure(IllegalArgumentException("Unknown avatar selection"))
        }

        return Result.success(
            ValidatedAvatarUpdate(
                targetProfileId = targetProfile.id,
                presetOrRecentAvatarId = candidateId
            ) to CommitChangeSummaryItem(
                operation = ChangeOperation.UPDATE,
                category = "Profile",
                title = "Update avatar for \"${targetProfile.name}\"",
                detail = if (isValidCustom) "Recent custom avatar" else "Preset ${candidateId.replace("_", " ")}"
            )
        )
    }

    private fun isPngOrJpeg(bytes: ByteArray): Boolean {
        val isPng = bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte() &&
            bytes[4] == 0x0D.toByte() &&
            bytes[5] == 0x0A.toByte() &&
            bytes[6] == 0x1A.toByte() &&
            bytes[7] == 0x0A.toByte()
        val isJpeg = bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()
        return isPng || isJpeg
    }

    private fun sanitizeApiKey(
        rawKey: String?,
        providerName: String,
        validationResults: MutableList<ValidationItemResult>,
        warnings: MutableList<String>
    ): String? {
        if (rawKey == null) return null
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.length > MAX_API_KEY_LENGTH || trimmed.any { it.isISOControl() || it.isWhitespace() }) {
            val err = "$providerName key contains invalid characters or exceeds maximum length"
            validationResults.add(ValidationItemResult("debrid", providerName, providerName, false, err))
            warnings.add(err)
            return null
        }
        validationResults.add(ValidationItemResult("debrid", providerName, providerName, true))
        return trimmed
    }

    private fun addDebridKeySummary(
        summaryLines: MutableList<CommitChangeSummaryItem>,
        providerName: String,
        sanitizedKey: String?
    ) {
        if (sanitizedKey == null) return
        if (sanitizedKey.isEmpty()) {
            summaryLines.add(
                CommitChangeSummaryItem(
                    operation = ChangeOperation.REMOVE,
                    category = "Debrid",
                    title = "Clear $providerName API key"
                )
            )
        } else {
            summaryLines.add(
                CommitChangeSummaryItem(
                    operation = ChangeOperation.UPDATE,
                    category = "Debrid",
                    title = "Update $providerName API key",
                    detail = maskApiKey(sanitizedKey)
                )
            )
        }
    }

    private fun providerLabel(id: String): String = when (id) {
        "realdebrid" -> "Real-Debrid"
        "alldebrid" -> "AllDebrid"
        "torbox" -> "TorBox"
        else -> id
    }
}
