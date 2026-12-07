package com.euthopiar.data.update

import android.content.Context
import androidx.compose.runtime.Immutable
import com.euthopiar.core.network.DohDns
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.desktop.DesktopBuildInfo
import com.euthopiar.desktop.DesktopUpdater
import com.euthopiar.desktop.compat.DesktopPaths
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.awt.Desktop
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object AppUpdateConfig {
    const val GITHUB_OWNER = DesktopBuildInfo.GITHUB_OWNER
    const val GITHUB_REPO = DesktopBuildInfo.GITHUB_REPO
    const val GITHUB_REPO_FALLBACK = DesktopBuildInfo.GITHUB_REPO
    const val GITHUB_REPO_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO"
    const val GITHUB_RELEASES_URL = "$GITHUB_REPO_URL/releases"
    const val GITHUB_LATEST_API_URL = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val GITHUB_ALL_RELEASES_API_URL = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=15"
    const val GITHUB_LATEST_FALLBACK_API_URL = GITHUB_LATEST_API_URL
    const val GITHUB_ALL_FALLBACK_API_URL = GITHUB_ALL_RELEASES_API_URL
}

@Immutable
data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val changelog: String,
    val publishedAt: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long = 0L,
    val isPrerelease: Boolean = false
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpdateAvailable(val release: ReleaseInfo, val currentVersion: String) : UpdateCheckState
    data class UpToDate(val currentVersion: String, val latestRelease: ReleaseInfo? = null) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(val progressFraction: Float, val downloadedBytes: Long, val totalBytes: Long) : ApkDownloadState
    data class ReadyToInstall(val apkFile: File) : ApkDownloadState
    data class Error(val message: String) : ApkDownloadState
}

/**
 * Compares [currentVersion] against [remoteTag], supporting both semantic versions (`0.5.2 -> 0.5.3`)
 * and rolling desktop build metadata (`0.5.2-Alpha+78db2af -> v0.5.2-Alpha+9a1b2c3`).
 */
fun isRemoteVersionNewer(currentVersion: String, remoteTag: String): Boolean {
    val cleanCurrent = currentVersion.trim().removePrefix("v").removePrefix("V")
    val cleanRemote = remoteTag.trim().removePrefix("v").removePrefix("V")

    val semverCmp = DesktopUpdater.compareSemver(cleanCurrent, cleanRemote)
    if (semverCmp < 0) return true
    if (semverCmp > 0) return false

    val remoteBuild = cleanRemote.substringAfter("+", "").trim()
    if (remoteBuild.isBlank()) return false
    val currentBuild = cleanCurrent.substringAfter("+", "").trim()
    return !currentBuild.equals(remoteBuild, ignoreCase = true)
}

class AppUpdateManager private constructor(private val context: Context) {

    private val preferencesRepository = PreferencesRepository.getInstance(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private val _downloadState = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)
    val downloadState: StateFlow<ApkDownloadState> = _downloadState.asStateFlow()

    private val _bannerDismissedForSession = MutableStateFlow(false)
    val bannerDismissedForSession: StateFlow<Boolean> = _bannerDismissedForSession.asStateFlow()

    private val _autoPopupShownForSession = MutableStateFlow(false)
    val autoPopupShownForSession: StateFlow<Boolean> = _autoPopupShownForSession.asStateFlow()

    private val plansByDownloadUrl = ConcurrentHashMap<String, DesktopUpdater.UpdatePlan>()

    @Volatile
    private var lastStagedUpdate: StagedUpdate? = null

    private data class StagedUpdate(
        val downloadZip: File,
        val stagedDir: File,
        val mode: DesktopUpdater.UpdatePackageMode
    )

    private data class ParsedAssets(
        val manifestUrl: String?,
        val corePatchUrl: String?,
        val corePatchSize: Long,
        val portableZipUrl: String?,
        val portableZipSize: Long,
        val latestAssetUpdatedAt: Instant?
    ) {
        val hasDesktopAssets: Boolean
            get() = manifestUrl != null || corePatchUrl != null || portableZipUrl != null
    }

    fun getCurrentVersionName(): String {
        val localManifest = DesktopUpdater.readLocalManifest()
        return localManifest?.version?.ifBlank { null } ?: DesktopBuildInfo.VERSION_NAME
    }

    fun getCurrentBuildId(): String {
        val localManifest = DesktopUpdater.readLocalManifest()
        return localManifest?.buildId?.ifBlank { null } ?: DesktopBuildInfo.BUILD_ID
    }

    suspend fun checkForUpdates(forceManual: Boolean = false) {
        _updateState.value = UpdateCheckState.Checking
        val localManifest = DesktopUpdater.readLocalManifest()
        val localVersion = localManifest?.version?.ifBlank { null } ?: DesktopBuildInfo.VERSION_NAME
        val localBuildId = localManifest?.buildId?.ifBlank { null } ?: DesktopBuildInfo.BUILD_ID
        val localBuiltAt = localManifest?.builtAt

        withContext(Dispatchers.IO) {
            try {
                val includePrereleases = preferencesRepository.includePrereleases.first()
                val client = DohDns.sharedBaseClient

                val request = Request.Builder()
                    .url(AppUpdateConfig.GITHUB_ALL_RELEASES_API_URL)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "Lumi-Desktop")
                    .build()

                val releases = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("GitHub API returned HTTP ${response.code}")
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) JSONArray() else JSONArray(body)
                }

                val candidates = mutableListOf<Pair<JSONObject, ParsedAssets>>()
                var fallbackRelease: Pair<JSONObject, ParsedAssets>? = null

                for (i in 0 until releases.length()) {
                    val obj = releases.getJSONObject(i)
                    if (obj.optBoolean("draft", false)) continue
                    val isPre = obj.optBoolean("prerelease", false)
                    if (!includePrereleases && isPre) continue

                    val assets = parseReleaseAssets(obj)
                    if (fallbackRelease == null) fallbackRelease = obj to assets
                    if (assets.hasDesktopAssets) {
                        candidates.add(obj to assets)
                    }
                }

                preferencesRepository.setLastUpdateCheckTimestamp(System.currentTimeMillis())

                // Rolling releases (desktop-latest) keep their original published_at while asset updated_at advances.
                val chosen = candidates.maxByOrNull { (obj, assets) ->
                    val pub = parseInstant(obj.optString("published_at", ""))
                    val assetUpd = assets.latestAssetUpdatedAt
                    when {
                        pub != null && assetUpd != null -> if (assetUpd.isAfter(pub)) assetUpd else pub
                        assetUpd != null -> assetUpd
                        pub != null -> pub
                        else -> Instant.EPOCH
                    }
                } ?: fallbackRelease

                if (chosen == null) {
                    _updateState.value = UpdateCheckState.UpToDate(localVersion, null)
                    return@withContext
                }

                val (releaseJson, assets) = chosen
                val remoteManifest = assets.manifestUrl?.let { fetchRemoteManifest(client, it) }
                val plan = DesktopUpdater.chooseUpdatePlan(
                    localManifest = localManifest,
                    remoteManifest = remoteManifest,
                    corePatchUrl = assets.corePatchUrl,
                    corePatchSize = assets.corePatchSize,
                    portableZipUrl = assets.portableZipUrl,
                    portableZipSize = assets.portableZipSize
                )

                val rawTag = releaseJson.optString("tag_name", "").ifBlank { "v$localVersion" }
                val remoteVersion = remoteManifest?.version?.ifBlank { null }
                    ?: rawTag.removePrefix("v").removePrefix("V")
                val remoteBuildId = remoteManifest?.buildId?.ifBlank { null }
                val remoteBuiltAt = remoteManifest?.builtAt?.ifBlank { null }
                    ?: assets.latestAssetUpdatedAt?.toString()
                    ?: releaseJson.optString("published_at", "")

                val isNewer = DesktopUpdater.isDesktopUpdateNewer(
                    localVersion = localVersion,
                    localBuildId = localBuildId,
                    localBuiltAt = localBuiltAt,
                    remoteVersion = remoteVersion,
                    remoteBuildId = remoteBuildId,
                    remoteBuiltAt = remoteBuiltAt
                )

                val sameSemverRolling = DesktopUpdater.compareSemver(localVersion, remoteVersion) == 0 &&
                    !remoteBuildId.isNullOrBlank()

                val displayRemoteVersion = if (sameSemverRolling) {
                    "$remoteVersion+$remoteBuildId"
                } else {
                    remoteVersion
                }
                val displayRemoteTag = "v$displayRemoteVersion"
                val displayCurrentVersion = if (sameSemverRolling && localBuildId.isNotBlank() && localBuildId != "dev") {
                    "$localVersion+$localBuildId"
                } else {
                    localVersion
                }

                val baseChangelog = releaseJson.optString("body", "").ifBlank {
                    "Bug fixes and performance improvements."
                }
                val patchSummaryLine = plan?.let { p ->
                    val mb = String.format(Locale.US, "%.1f MB", p.sizeBytes / (1024.0 * 1024.0))
                    val prefix = if (p.mode == DesktopUpdater.UpdatePackageMode.CORE_PATCH) {
                        "**Fast Delta Patch ($mb):** Updates only changed app files and restarts automatically."
                    } else {
                        "**Full Portable Update ($mb):** Updates app and runtime files without touching your profile or settings."
                    }
                    "$prefix\n\n"
                }.orEmpty()

                val releaseInfo = ReleaseInfo(
                    tagName = displayRemoteTag,
                    versionName = displayRemoteVersion,
                    releaseTitle = releaseJson.optString("name", "").ifBlank { displayRemoteTag },
                    changelog = patchSummaryLine + baseChangelog,
                    publishedAt = formatPublishedDate(remoteBuiltAt),
                    htmlUrl = releaseJson.optString("html_url", AppUpdateConfig.GITHUB_RELEASES_URL),
                    apkDownloadUrl = plan?.downloadUrl,
                    apkSizeBytes = plan?.sizeBytes ?: 0L,
                    isPrerelease = releaseJson.optBoolean("prerelease", false)
                )

                if (plan != null) {
                    plansByDownloadUrl[plan.downloadUrl] = plan
                }

                if (isNewer) {
                    _updateState.value = UpdateCheckState.UpdateAvailable(releaseInfo, displayCurrentVersion)
                } else {
                    _updateState.value = UpdateCheckState.UpToDate(localVersion, releaseInfo)
                }
            } catch (e: Exception) {
                if (forceManual) {
                    _updateState.value = UpdateCheckState.Error(e.message ?: "Failed to check for updates")
                } else {
                    _updateState.value = UpdateCheckState.UpToDate(localVersion, null)
                }
            }
        }
    }

    private fun parseReleaseAssets(json: JSONObject): ParsedAssets {
        var manifestUrl: String? = null
        var corePatchUrl: String? = null
        var corePatchSize = 0L
        var portableZipUrl: String? = null
        var portableZipSize = 0L
        var latestUpdatedAt: Instant? = null

        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name", "")
                val url = asset.optString("browser_download_url", "").takeIf { it.isNotBlank() }
                val size = asset.optLong("size", 0L)
                val updated = parseInstant(asset.optString("updated_at", ""))
                if (updated != null && (latestUpdatedAt == null || updated.isAfter(latestUpdatedAt))) {
                    latestUpdatedAt = updated
                }
                when {
                    name.equals(DesktopUpdater.MANIFEST_ASSET_NAME, ignoreCase = true) -> {
                        manifestUrl = url
                    }
                    name.equals(DesktopUpdater.CORE_PATCH_ASSET_NAME, ignoreCase = true) ||
                        (corePatchUrl == null && name.endsWith("-core-patch.zip", ignoreCase = true)) -> {
                        corePatchUrl = url
                        corePatchSize = size
                    }
                    name.equals(DesktopUpdater.PORTABLE_ZIP_ASSET_NAME, ignoreCase = true) ||
                        (portableZipUrl == null && name.endsWith("-portable.zip", ignoreCase = true)) -> {
                        portableZipUrl = url
                        portableZipSize = size
                    }
                }
            }
        }

        return ParsedAssets(
            manifestUrl = manifestUrl,
            corePatchUrl = corePatchUrl,
            corePatchSize = corePatchSize,
            portableZipUrl = portableZipUrl,
            portableZipSize = portableZipSize,
            latestAssetUpdatedAt = latestUpdatedAt
        )
    }

    private fun fetchRemoteManifest(client: okhttp3.OkHttpClient, url: String): DesktopUpdater.BuildManifest? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Lumi-Desktop")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                DesktopUpdater.parseBuildManifest(body)
            }
        }.getOrNull()
    }

    private fun parseInstant(iso: String?): Instant? {
        if (iso.isNullOrBlank()) return null
        return runCatching { Instant.parse(iso.trim()) }.getOrNull()
    }

    private fun formatPublishedDate(isoStr: String): String {
        if (isoStr.isBlank()) return "Recently"
        return try {
            val instant = Instant.parse(isoStr)
            val zdt = instant.atZone(ZoneId.systemDefault())
            DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.US).format(zdt)
        } catch (_: Exception) {
            isoStr.substringBefore("T")
        }
    }

    fun downloadAndInstallUpdate(release: ReleaseInfo) {
        val downloadUrl = release.apkDownloadUrl
        if (downloadUrl.isNullOrBlank()) {
            openInBrowser(release.htmlUrl)
            return
        }

        val plan = plansByDownloadUrl[downloadUrl] ?: DesktopUpdater.UpdatePlan(
            mode = if (downloadUrl.contains("core-patch", ignoreCase = true)) {
                DesktopUpdater.UpdatePackageMode.CORE_PATCH
            } else {
                DesktopUpdater.UpdatePackageMode.FULL_PORTABLE
            },
            downloadUrl = downloadUrl,
            fileName = downloadUrl.substringAfterLast('/').ifBlank { DesktopUpdater.CORE_PATCH_ASSET_NAME },
            expectedSha256 = null,
            sizeBytes = release.apkSizeBytes,
            reason = "Desktop update"
        )

        scope.launch(Dispatchers.IO) {
            try {
                _downloadState.value = ApkDownloadState.Downloading(0f, 0L, plan.sizeBytes)
                val updatesDir = File(DesktopPaths.cache, "updates").apply { mkdirs() }
                val archiveFile = File(updatesDir, plan.fileName)
                if (archiveFile.exists()) archiveFile.delete()

                val client = DohDns.sharedBaseClient.newBuilder()
                    .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                val request = Request.Builder()
                    .url(plan.downloadUrl)
                    .header("User-Agent", "Lumi-Desktop")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        _downloadState.value = ApkDownloadState.Error("HTTP download error: ${response.code}")
                        return@launch
                    }

                    val body = response.body ?: run {
                        _downloadState.value = ApkDownloadState.Error("Empty response body from GitHub")
                        return@launch
                    }

                    val totalBytes = if (body.contentLength() > 0L) body.contentLength() else plan.sizeBytes
                    var downloadedBytes = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(archiveFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var bytesRead: Int
                            var lastProgressUpdate = 0L

                            while (input.read(buffer).also { bytesRead = it } != -1) {
                                output.write(buffer, 0, bytesRead)
                                downloadedBytes += bytesRead

                                val now = System.currentTimeMillis()
                                if (now - lastProgressUpdate > 80L || downloadedBytes == totalBytes) {
                                    lastProgressUpdate = now
                                    val fraction = if (totalBytes > 0L) {
                                        (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }
                                    _downloadState.value = ApkDownloadState.Downloading(
                                        progressFraction = fraction,
                                        downloadedBytes = downloadedBytes,
                                        totalBytes = totalBytes
                                    )
                                }
                            }
                            output.flush()
                        }
                    }
                }

                // Verify archive SHA-256 integrity before extracting
                if (!DesktopUpdater.verifyFileSha256(archiveFile, plan.expectedSha256)) {
                    archiveFile.delete()
                    _downloadState.value = ApkDownloadState.Error("Update integrity check failed (SHA-256 mismatch). Please retry.")
                    return@launch
                }

                val stagedDir = File(updatesDir, "staged")
                DesktopUpdater.extractZipSafely(
                    zipFile = archiveFile,
                    destDir = stagedDir,
                    unwrapSingleRootDir = plan.mode == DesktopUpdater.UpdatePackageMode.FULL_PORTABLE
                )

                if (plan.mode == DesktopUpdater.UpdatePackageMode.CORE_PATCH &&
                    !DesktopUpdater.verifyStagedCoreFiles(stagedDir, plan.remoteManifest)
                ) {
                    stagedDir.deleteRecursively()
                    archiveFile.delete()
                    _downloadState.value = ApkDownloadState.Error("Staged patch files failed verification. Please retry.")
                    return@launch
                }

                lastStagedUpdate = StagedUpdate(
                    downloadZip = archiveFile,
                    stagedDir = stagedDir,
                    mode = plan.mode
                )

                _downloadState.value = ApkDownloadState.ReadyToInstall(archiveFile)
                withContext(Dispatchers.Main) {
                    triggerInstallApk(archiveFile, release.htmlUrl)
                }
            } catch (e: Exception) {
                _downloadState.value = ApkDownloadState.Error(e.message ?: "Update download failed")
            }
        }
    }

    fun triggerInstallApk(apkFile: File, fallbackUrl: String) {
        val staged = lastStagedUpdate
        if (staged == null || !staged.stagedDir.isDirectory) {
            openInBrowser(fallbackUrl)
            return
        }

        val installDir = DesktopUpdater.detectInstallRoot()
        if (!DesktopPaths.isWindows || installDir == null) {
            _downloadState.value = ApkDownloadState.Error(
                "Auto-patching requires the packaged Windows portable build (Lumi.exe)."
            )
            openInBrowser(fallbackUrl)
            return
        }

        try {
            val updatesDir = File(DesktopPaths.cache, "updates")
            DesktopUpdater.launchApplyAndRestart(
                installDir = installDir,
                stagedDir = staged.stagedDir,
                downloadZip = apkFile,
                mode = staged.mode,
                updatesDir = updatesDir
            )
        } catch (e: Exception) {
            _downloadState.value = ApkDownloadState.Error(e.message ?: "Failed to launch updater")
        }
    }

    fun openInBrowser(url: String) {
        runCatching {
            val uri = URI(url)
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(uri)
            } else if (DesktopPaths.isWindows) {
                ProcessBuilder("cmd", "/c", "start", "", url).start()
            }
        }
    }

    fun dismissBannerForSession() {
        _bannerDismissedForSession.value = true
    }

    fun markAutoPopupShownForSession() {
        _autoPopupShownForSession.value = true
    }

    fun skipVersion(versionName: String) {
        scope.launch {
            preferencesRepository.setSkippedUpdateVersion(versionName)
        }
    }

    fun resetDownloadState() {
        _downloadState.value = ApkDownloadState.Idle
    }

    companion object {
        @Volatile
        private var instance: AppUpdateManager? = null

        fun getInstance(context: Context): AppUpdateManager {
            return instance ?: synchronized(this) {
                instance ?: AppUpdateManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
