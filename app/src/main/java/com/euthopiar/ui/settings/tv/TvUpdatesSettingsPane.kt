package com.euthopiar.ui.settings.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.data.update.ApkDownloadState
import com.euthopiar.data.update.AppUpdateConfig
import com.euthopiar.data.update.AppUpdateManager
import com.euthopiar.data.update.ReleaseInfo
import com.euthopiar.data.update.UpdateCheckState
import com.euthopiar.tv.companion.TvDialogPillButton
import com.euthopiar.tv.companion.TvStandaloneQrDialog
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.HairlineWidth
import kotlinx.coroutines.launch

@Composable
fun TvUpdatesSettingsPane() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { PreferencesRepository.getInstance(context) }
    val updateManager = remember(context) { AppUpdateManager.getInstance(context) }

    val updateState by updateManager.updateState.collectAsState()
    val downloadState by updateManager.downloadState.collectAsState()
    val autoCheck by prefs.autoCheckUpdates.collectAsState(initial = true)
    val includePrereleases by prefs.includePrereleases.collectAsState(initial = true)
    val currentVersion = remember(updateManager) { updateManager.getCurrentVersionName() }

    var changelogRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var releasesQrUrl by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = changelogRelease != null) { changelogRelease = null }

    val activeRelease = when (val st = updateState) {
        is UpdateCheckState.UpdateAvailable -> st.release
        is UpdateCheckState.UpToDate -> st.latestRelease
        else -> null
    }

    val viewingChangelog = changelogRelease
    if (viewingChangelog != null) {
        TvChangelogInlineView(release = viewingChangelog, onBack = { changelogRelease = null })
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TvUpdateStatusHeroCard(
                currentVersion = currentVersion,
                includePrereleases = includePrereleases,
                updateState = updateState,
                downloadState = downloadState,
                onCheckNow = { scope.launch { updateManager.checkForUpdates(forceManual = true) } },
                onDownloadInstall = { rel -> updateManager.downloadAndInstallUpdate(rel) },
                onInstallReady = { file, url -> updateManager.triggerInstallApk(file, url) },
                onViewChangelog = { rel -> changelogRelease = rel }
            )

            TvSettingsSectionHeader("Update preferences")
            TvSettingsToggleRow(
                title = "Automatic update checks",
                subtitle = "Check GitHub for updates on launch",
                checked = autoCheck,
                onCheckedChange = { en -> scope.launch { prefs.setAutoCheckUpdates(en) } }
            )
            TvSettingsToggleRow(
                title = "Include pre-release builds",
                subtitle = if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
                    "Include rolling desktop builds and beta releases"
                } else {
                    "Include beta and release-candidate builds"
                },
                checked = includePrereleases,
                onCheckedChange = { en -> scope.launch { prefs.setIncludePrereleases(en) } }
            )
            if (activeRelease != null) {
                TvSettingsActionRow(
                    title = "View release notes",
                    subtitle = "Changelog for ${activeRelease.tagName}",
                    valueText = activeRelease.publishedAt.ifBlank { "Notes" },
                    onClick = { changelogRelease = activeRelease }
                )
            }
            val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
            TvSettingsActionRow(
                title = "GitHub releases (${AppUpdateConfig.GITHUB_OWNER}/${AppUpdateConfig.GITHUB_REPO})",
                subtitle = "Browse releases and changelogs on GitHub",
                valueText = if (isDesktop) "Open" else "QR Code",
                showDivider = false,
                onClick = {
                    val url = activeRelease?.htmlUrl ?: AppUpdateConfig.GITHUB_RELEASES_URL
                    if (isDesktop) updateManager.openInBrowser(url) else releasesQrUrl = url
                }
            )
        }
    }

    releasesQrUrl?.let { url ->
        TvStandaloneQrDialog(
            title = if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) "Lumi Releases" else "Euthopiar TV Releases",
            subtitle = "Scan this QR code on your phone to open $url",
            qrUrl = url,
            onDismiss = { releasesQrUrl = null }
        )
    }
}

@Composable
private fun TvUpdateStatusHeroCard(
    currentVersion: String,
    includePrereleases: Boolean,
    updateState: UpdateCheckState,
    downloadState: ApkDownloadState,
    onCheckNow: () -> Unit,
    onDownloadInstall: (ReleaseInfo) -> Unit,
    onInstallReady: (java.io.File, String) -> Unit,
    onViewChangelog: (ReleaseInfo) -> Unit
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val shape = if (isDesktop) RoundedCornerShape(8.dp) else RoundedCornerShape(14.dp)
    val isChecking = updateState is UpdateCheckState.Checking
    val appLabel = if (isDesktop) "Lumi" else "Euthopiar TV"
    val statusLine = when (updateState) {
        UpdateCheckState.Idle -> "Check GitHub for the latest $appLabel release"
        UpdateCheckState.Checking -> "Checking $appLabel releases..."
        is UpdateCheckState.UpdateAvailable -> "New release ${updateState.release.tagName} is available"
        is UpdateCheckState.UpToDate -> "You are running the latest version (v$currentVersion)"
        is UpdateCheckState.Error -> updateState.message
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.RailBackground else Color.White.copy(alpha = 0.05f))
            .border(
                if (isDesktop) 1.dp else HairlineWidth,
                if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.BorderSubtle else Color.White.copy(alpha = 0.10f),
                shape
            )
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$appLabel v$currentVersion",
                style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.SemiBold, fontSize = if (isDesktop) 17.sp else 19.sp, fontFeatureSettings = "tnum", color = Color.White)
            )
            Box(
                modifier = Modifier
                    .clip(if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.InnerShape else RoundedCornerShape(6.dp))
                    .background(if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated else Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (includePrereleases) "Pre-release channel" else "Stable channel",
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, fontFeatureSettings = "tnum", color = Color.White.copy(alpha = 0.72f))
                )
            }
        }
        Text(text = statusLine, style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, lineHeight = 22.sp, color = Color.White.copy(alpha = 0.64f)))

        if (downloadState is ApkDownloadState.Downloading) {
            LinearProgressIndicator(
                progress = { downloadState.progressFraction.coerceIn(0f, 1f) },
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
            )
        } else if (downloadState is ApkDownloadState.Error) {
            Text(text = downloadState.message, style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, color = Color(0xFFFCA5A5)))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            when {
                downloadState is ApkDownloadState.ReadyToInstall && updateState is UpdateCheckState.UpdateAvailable -> {
                    TvDialogPillButton(
                        text = if (isDesktop) "Restart & Apply" else "Install APK Now",
                        isPrimary = true,
                        onClick = { onInstallReady(downloadState.apkFile, updateState.release.htmlUrl) }
                    )
                }
                updateState is UpdateCheckState.UpdateAvailable -> {
                    val downloading = downloadState is ApkDownloadState.Downloading
                    TvDialogPillButton(
                        text = if (downloading) {
                            "Downloading ${(downloadState.progressFraction * 100).toInt()}%"
                        } else if (isDesktop) {
                            "Update & Restart"
                        } else {
                            "Download & Install"
                        },
                        isPrimary = true,
                        enabled = !downloading,
                        onClick = { onDownloadInstall(updateState.release) }
                    )
                    TvDialogPillButton(text = "Changelog", isPrimary = false, onClick = { onViewChangelog(updateState.release) })
                }
                else -> {
                    TvDialogPillButton(text = if (isChecking) "Checking..." else "Check for Updates", isPrimary = true, enabled = !isChecking, onClick = onCheckNow)
                }
            }
        }
    }
}

@Composable
private fun TvChangelogInlineView(release: ReleaseInfo, onBack: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TvSettingsInlineBackHeader(
            parentLabel = "Updates",
            title = release.releaseTitle.ifBlank { release.tagName },
            subtitle = release.publishedAt.takeIf { it.isNotBlank() },
            onBack = onBack
        )
        Text(
            text = release.changelog.ifBlank { "No release notes provided for this build." },
            style = TextStyle(fontFamily = AppFontFamily, fontSize = 16.sp, lineHeight = 24.sp, color = Color.White.copy(alpha = 0.78f)),
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}
