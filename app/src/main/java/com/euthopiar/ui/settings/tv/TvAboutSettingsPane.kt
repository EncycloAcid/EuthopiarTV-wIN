package com.euthopiar.ui.settings.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.R
import com.euthopiar.data.update.AppUpdateConfig
import com.euthopiar.tv.companion.TvStandaloneQrDialog
import com.euthopiar.ui.theme.AppFontFamily

private enum class TvAboutSubView { NONE, LICENSES, PRIVACY }

private val TV_LICENSE_ENTRIES = listOf(
    "Jetpack Compose & Material 3" to "Google LLC · Apache License 2.0",
    "Media3 ExoPlayer v1.5" to "Google LLC · Apache License 2.0",
    "Haze Glass Blur" to "Chris Banes · Apache License 2.0",
    "Coil 3 Image Loader" to "Coil Contributors · Apache License 2.0",
    "KotlinX Coroutines & Serialization" to "JetBrains s.r.o. · Apache License 2.0",
    "OkHttp & ZXing Core" to "Square / ZXing Contributors · Apache License 2.0"
)

private val TV_PRIVACY_ENTRIES = listOf(
    "Zero Telemetry" to "No tracking SDKs, no behavioral analytics, and no remote crash loggers.",
    "Local-First Database" to "Watch history, bookmarks, and playlists stay strictly on your TV unless you opt into Cloud Sync.",
    "Direct Provider Auth" to "Simkl and Debrid credentials communicate directly with their official HTTPS endpoints.",
    "Ephemeral LAN Companion" to "The local phone setup server runs only while its QR code is open and uses a fresh token per session."
)

@Composable
fun TvAboutSettingsPane(
    onOpenUpdates: () -> Unit
) {
    val context = LocalContext.current
    var showSupportQr by remember { mutableStateOf(false) }
    var showGithubQr by remember { mutableStateOf(false) }
    var activeSubView by remember { mutableStateOf(TvAboutSubView.NONE) }

    BackHandler(enabled = activeSubView != TvAboutSubView.NONE) { activeSubView = TvAboutSubView.NONE }

    val versionLabel = remember(context) {
        runCatching {
            val v = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0.4.2-Beta"
            "v$v · TV Edition"
        }.getOrDefault("v0.4.2-Beta · TV Edition")
    }

    when (activeSubView) {
        TvAboutSubView.LICENSES -> TvAboutInlineDocView(
            title = "Open-source licenses",
            subtitle = "Built with permissive Apache 2.0 and MIT open-source libraries",
            entries = TV_LICENSE_ENTRIES,
            onBack = { activeSubView = TvAboutSubView.NONE }
        )
        TvAboutSubView.PRIVACY -> TvAboutInlineDocView(
            title = "Privacy architecture",
            subtitle = "Zero telemetry and local-first storage",
            entries = TV_PRIVACY_ENTRIES,
            onBack = { activeSubView = TvAboutSubView.NONE }
        )
        TvAboutSubView.NONE -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TvAboutBrandHeroCard(versionLabel = versionLabel)

            TvSettingsSectionHeader("Community & Trust")
            TvSettingsActionRow(
                title = "Support Euthopiar",
                subtitle = "Scan a QR code on your phone to buy a coffee and keep Euthopiar free & open source",
                valueText = "QR Code",
                onClick = { showSupportQr = true }
            )
            TvSettingsActionRow(
                title = "Application updates",
                subtitle = "Check for newer Euthopiar TV builds and view release notes",
                onClick = onOpenUpdates
            )
            TvSettingsActionRow(
                title = "GitHub repository (TheARCreactorGUY/EuthopiarTV)",
                subtitle = "Scan QR to view Euthopiar TV source code, issues, and releases",
                valueText = "QR Code",
                onClick = { showGithubQr = true }
            )
            TvSettingsActionRow(
                title = "Open-source licenses",
                subtitle = "ExoPlayer, Jetpack Compose, Coil, Haze, Material3, ZXing",
                onClick = { activeSubView = TvAboutSubView.LICENSES }
            )
            TvSettingsActionRow(
                title = "Privacy architecture",
                subtitle = "Zero telemetry, on-device storage, direct HTTPS connections",
                showDivider = false,
                onClick = { activeSubView = TvAboutSubView.PRIVACY }
            )

            TvSettingsSectionHeader("Engine & Build Stack")
            TvAboutStaticRow("Media engine", "Media3 ExoPlayer v1.5 with GPU hardware surface tunneling", "Media3", showDivider = true)
            TvAboutStaticRow("UI framework", "Jetpack Compose with 10-foot D-pad focus & frosted glass", "Compose", showDivider = true)
            TvAboutStaticRow("Target edition", "Dedicated Android TV Leanback 10-foot cinema build", "Android TV", showDivider = false)
        }
    }

    if (showSupportQr) {
        TvStandaloneQrDialog(
            title = "Support Euthopiar",
            subtitle = "Free and open source. If Euthopiar is part of your evenings, scan this QR code from your phone to buy a coffee.",
            useDonationDrawable = true,
            onDismiss = { showSupportQr = false }
        )
    }

    if (showGithubQr) {
        TvStandaloneQrDialog(
            title = "Euthopiar TV GitHub Repository",
            subtitle = "Scan this QR code on your phone to open ${AppUpdateConfig.GITHUB_REPO_URL}",
            qrUrl = AppUpdateConfig.GITHUB_REPO_URL,
            onDismiss = { showGithubQr = false }
        )
    }
}

@Composable
private fun TvAboutInlineDocView(
    title: String,
    subtitle: String,
    entries: List<Pair<String, String>>,
    onBack: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TvSettingsInlineBackHeader(
            parentLabel = "About",
            title = title,
            subtitle = subtitle,
            onBack = onBack
        )
        entries.forEachIndexed { idx, (head, desc) ->
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = head, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 15.5.sp, color = Color.White))
                Text(text = desc, style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.5.sp, lineHeight = 19.sp, color = Color.White.copy(alpha = 0.62f)))
            }
            if (idx < entries.lastIndex) {
                HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(horizontal = 8.dp))
            }
        }
    }
}

@Composable
private fun TvAboutBrandHeroCard(versionLabel: String) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.05f))
            .border(0.5.dp, Color.White.copy(alpha = 0.10f), shape)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Image(painter = painterResource(id = R.drawable.euthopiar_logo_e), contentDescription = "Euthopiar", modifier = Modifier.size(30.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = "Euthopiar", style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 20.sp, color = Color.White))
            Text(text = "10-foot cinema streaming experience", style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.5.sp, color = Color.White.copy(alpha = 0.58f)))
        }
        Text(
            text = versionLabel,
            style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, fontFeatureSettings = "tnum", color = Color.White.copy(alpha = 0.68f))
        )
    }
}

@Composable
private fun TvAboutStaticRow(title: String, subtitle: String, badge: String, showDivider: Boolean) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(text = title, style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = Color.White.copy(alpha = 0.92f)))
                Text(text = subtitle, style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.sp, lineHeight = 18.sp, color = Color.White.copy(alpha = 0.54f)))
            }
            Text(
                text = badge,
                style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = Color.White.copy(alpha = 0.68f))
            )
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}
