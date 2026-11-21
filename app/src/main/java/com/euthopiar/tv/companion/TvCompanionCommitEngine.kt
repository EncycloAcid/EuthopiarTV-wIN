package com.euthopiar.tv.companion

import android.content.Context
import android.os.Build
import com.euthopiar.app.plugin.PluginRepositoryService
import com.euthopiar.core.addons.AddonManifestParser
import com.euthopiar.core.addons.AddonRepository
import com.euthopiar.core.addons.addonTransportBaseUrl
import com.euthopiar.core.js.JsPluginStorage
import com.euthopiar.core.js.network.httpRequestRaw
import com.euthopiar.core.sync.simkl.SimklClient
import com.euthopiar.data.backup.ConfigurationBackupManager
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.data.profile.ProfileManager
import com.euthopiar.data.sync.supabase.SupabaseSyncManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.net.URI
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
        pendingCommit: PendingTvCommit?
    ): PortalSnapshotResponse = withContext(Dispatchers.IO) {
        val prefs = PreferencesRepository.getInstance(context)
        val pluginService = PluginRepositoryService.getInstance(context)
        val addonRepo = AddonRepository.getInstance(context)
        val profileManager = ProfileManager.getInstance(context)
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
            backupStats = PortalBackupStatsDto(
                repositoriesCount = repoDtos.size,
                addonsCount = addonDtos.size,
                scrapersCount = scraperDtos.size,
                profilesCount = profileManager.profiles.value.size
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

        // 9. Backup JSON Restore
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
        commit: PendingTvCommit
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
                prefs.clearSimklAuth()
            } else {
                payload.resolvedSimklToken?.let { token ->
                    prefs.setSimklAuth(token)
                    prefs.clearSimklCodeVerifier()
                    context.getSharedPreferences("simkl_auth_prefs", Context.MODE_PRIVATE).edit().clear().commit()
                }
                payload.simklScrobble?.let { prefs.setSimklScrobbleEnabled(it); shouldScheduleCloudSync = true }
                payload.simklSyncWatchlist?.let { prefs.setSimklSyncWatchlist(it); shouldScheduleCloudSync = true }
                payload.simklSyncHistory?.let { prefs.setSimklSyncHistory(it); shouldScheduleCloudSync = true }
            }

            if (shouldScheduleCloudSync) {
                syncManager.scheduleSync()
            }

            val count = commit.summary.size
            "Applied $count change${if (count == 1) "" else "s"} to TV"
        }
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
