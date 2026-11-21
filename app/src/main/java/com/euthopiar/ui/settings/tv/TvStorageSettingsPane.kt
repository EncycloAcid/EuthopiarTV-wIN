package com.euthopiar.ui.settings.tv

import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.euthopiar.data.cache.CacheBreakdown
import com.euthopiar.data.cache.CacheCategory
import com.euthopiar.tv.companion.PortalSection
import com.euthopiar.ui.components.EuthopiarGlassDialog
import com.euthopiar.ui.components.LocalSnackbarController
import com.euthopiar.ui.settings.pages.StorageSettingsViewModel
import com.euthopiar.ui.theme.AppFontFamily
import java.util.Locale

private val TV_MAX_CACHE_LIMITS_MB = listOf(250, 500, 1024, 2048)
private val TV_CACHE_RETENTION_DAYS = listOf(3, 7, 14, 30)

@Composable
fun TvStorageSettingsPane(
    onOpenQrPortal: (PortalSection) -> Unit,
    viewModel: StorageSettingsViewModel = viewModel()
) {
    val snackbar = LocalSnackbarController.current
    val cacheFormatted by viewModel.cacheSizeFormatted.collectAsState()
    val cacheBytes by viewModel.cacheSizeBytes.collectAsState()
    val cacheBreakdown by viewModel.cacheBreakdown.collectAsState()
    val clearingCategory by viewModel.clearingCategory.collectAsState()
    val autoCleanup by viewModel.autoCleanupEnabled.collectAsState()
    val maxCacheLimitMb by viewModel.maxCacheLimitMb.collectAsState()
    val retentionDays by viewModel.cacheRetentionDays.collectAsState()
    val autoClearP2pOnExit by viewModel.autoClearP2pOnExit.collectAsState()
    val configBytes by viewModel.configSizeBytes.collectAsState()
    val isClearing by viewModel.isClearing.collectAsState()
    var showClearCacheConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshAllStorageTelemetry()
    }

    val freeSpaceFormatted = remember { readDeviceFreeSpaceFormatted() }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TvStorageOverviewCard(
            cacheBytes = cacheBytes,
            configBytes = configBytes,
            cacheFormatted = cacheFormatted,
            freeSpaceFormatted = freeSpaceFormatted
        )

        TvSmartCacheControlsSection(
            autoCleanup = autoCleanup,
            maxCacheLimitMb = maxCacheLimitMb,
            retentionDays = retentionDays,
            autoClearP2pOnExit = autoClearP2pOnExit,
            viewModel = viewModel
        )

        TvCacheBreakdownSection(
            cacheBreakdown = cacheBreakdown,
            clearingCategory = clearingCategory,
            isClearingAll = isClearing,
            cacheFormatted = cacheFormatted,
            onClearCategory = { cat, label ->
                viewModel.clearCacheCategory(cat) { reclaimed ->
                    snackbar.show("Cleared $label (${formatBytes(reclaimed)})")
                }
            },
            onRequestClearAll = { showClearCacheConfirm = true }
        )

        TvSettingsSectionHeader("Backup & Restore")
        TvSettingsPhoneBannerCard(
            title = "Export & Restore Backup via Phone",
            subtitle = "Download a portable JSON backup directly to your phone, or upload a backup file and confirm restore on TV",
            buttonText = "Backup QR",
            onOpenQr = { onOpenQrPortal(PortalSection.BACKUP) }
        )
    }

    if (showClearCacheConfirm) {
        EuthopiarGlassDialog(
            title = "Clear Cache?",
            message = "Clears $cacheFormatted of cached artwork and stream buffers. Your watch history, watchlist, playlists, and plugins remain untouched.",
            confirmText = "Clear Cache",
            dismissText = "Cancel",
            icon = Icons.Outlined.CleaningServices,
            onConfirm = {
                showClearCacheConfirm = false
                viewModel.clearCache { snackbar.show("Cache cleared") }
            },
            onDismiss = { showClearCacheConfirm = false }
        )
    }
}

@Composable
private fun TvSmartCacheControlsSection(
    autoCleanup: Boolean,
    maxCacheLimitMb: Int,
    retentionDays: Int,
    autoClearP2pOnExit: Boolean,
    viewModel: StorageSettingsViewModel
) {
    TvSettingsSectionHeader("Automatic Cache Policy")
    TvSettingsToggleRow(
        title = "Automatic cache cleanup",
        subtitle = "Prune stale stream buffers and enforce storage ceiling on launch",
        checked = autoCleanup,
        onCheckedChange = viewModel::setAutoCleanupEnabled
    )
    TvSettingsSegmentedRow(
        title = "Max cache ceiling",
        subtitle = "Combined budget across poster artwork, stream buffers, and P2P chunks",
        options = TV_MAX_CACHE_LIMITS_MB,
        selected = maxCacheLimitMb,
        labelProvider = { if (it >= 1024) "${it / 1024} GB" else "$it MB" },
        onSelected = viewModel::setMaxCacheLimitMb
    )
    TvSettingsSegmentedRow(
        title = "Cache retention period",
        subtitle = "Automatically evict unused stream and metadata files older than threshold",
        options = TV_CACHE_RETENTION_DAYS,
        selected = retentionDays,
        labelProvider = { "${it}d" },
        onSelected = viewModel::setCacheRetentionDays
    )
    TvSettingsToggleRow(
        title = "Auto-clear P2P cache on player exit",
        subtitle = "Immediately reclaim temporary torrent pieces when leaving a P2P stream",
        checked = autoClearP2pOnExit,
        showDivider = false,
        onCheckedChange = viewModel::setAutoClearP2pOnExit
    )
}

@Composable
private fun TvCacheBreakdownSection(
    cacheBreakdown: CacheBreakdown,
    clearingCategory: CacheCategory?,
    isClearingAll: Boolean,
    cacheFormatted: String,
    onClearCategory: (CacheCategory, String) -> Unit,
    onRequestClearAll: () -> Unit
) {
    TvSettingsSectionHeader("Cache Breakdown & Manual Cleanup")
    TvSettingsActionRow(
        title = "Poster & backdrop artwork",
        subtitle = "Select to clear cached TMDB and addon images",
        valueText = if (clearingCategory == CacheCategory.IMAGES) "Clearing..." else formatBytes(cacheBreakdown.imagesBytes),
        enabled = clearingCategory == null && !isClearingAll,
        onClick = { onClearCategory(CacheCategory.IMAGES, "artwork cache") }
    )
    TvSettingsActionRow(
        title = "Video playback buffers",
        subtitle = "Select to clear ExoPlayer and sequential stream chunks",
        valueText = if (clearingCategory == CacheCategory.VIDEO_BUFFERS) "Clearing..." else formatBytes(cacheBreakdown.videoBuffersBytes),
        enabled = clearingCategory == null && !isClearingAll,
        onClick = { onClearCategory(CacheCategory.VIDEO_BUFFERS, "video buffers") }
    )
    TvSettingsActionRow(
        title = "P2P torrent pieces",
        subtitle = "Select to clear idle BitTorrent swarm cache and metadata",
        valueText = if (clearingCategory == CacheCategory.P2P_TORRENT) "Clearing..." else formatBytes(cacheBreakdown.p2pBytes),
        enabled = clearingCategory == null && !isClearingAll,
        onClick = { onClearCategory(CacheCategory.P2P_TORRENT, "P2P cache") }
    )
    TvSettingsActionRow(
        title = "HTTP metadata & temp files",
        subtitle = "Select to clear DNS/HTTP disk cache and temporary update packages",
        valueText = if (clearingCategory == CacheCategory.METADATA_AND_TEMP) "Clearing..." else formatBytes(cacheBreakdown.metadataAndTempBytes),
        enabled = clearingCategory == null && !isClearingAll,
        onClick = { onClearCategory(CacheCategory.METADATA_AND_TEMP, "metadata cache") }
    )
    TvSettingsActionRow(
        title = "Clear all cache",
        subtitle = "Reclaims all cached posters, HTTP metadata, and temporary stream segments",
        valueText = if (isClearingAll) "Clearing..." else cacheFormatted,
        enabled = !isClearingAll && clearingCategory == null,
        showDivider = false,
        onClick = onRequestClearAll
    )
}

@Composable
private fun TvStorageOverviewCard(
    cacheBytes: Long,
    configBytes: Long,
    cacheFormatted: String,
    freeSpaceFormatted: String
) {
    val totalUsed = (cacheBytes + configBytes).coerceAtLeast(1L)
    val cacheFraction = (cacheBytes.toFloat() / totalUsed.toFloat()).coerceIn(0.06f, 0.94f)
    val configFraction = (1f - cacheFraction).coerceAtLeast(0.06f)
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.05f))
            .border(0.5.dp, Color.White.copy(alpha = 0.10f), shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = "TV app storage", style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = Color.White.copy(alpha = 0.56f)))
                Text(
                    text = formatBytes(cacheBytes + configBytes),
                    style = TextStyle(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium, fontSize = 26.sp, fontFeatureSettings = "tnum", color = Color.White)
                )
            }
            Text(
                text = "$freeSpaceFormatted free on TV",
                style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.5.sp, fontFeatureSettings = "tnum", color = Color.White.copy(alpha = 0.62f))
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
        ) {
            Box(modifier = Modifier.weight(cacheFraction).fillMaxHeight().background(Color.White.copy(alpha = 0.88f)))
            Box(modifier = Modifier.weight(configFraction).fillMaxHeight().background(Color.White.copy(alpha = 0.34f)))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            TvStorageLegendDot("Cache", cacheFormatted, Color.White.copy(alpha = 0.88f))
            TvStorageLegendDot("App data & config", formatBytes(configBytes), Color.White.copy(alpha = 0.36f))
        }
    }
}

@Composable
private fun TvStorageLegendDot(label: String, size: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(
            text = "$label · $size",
            style = TextStyle(fontFamily = AppFontFamily, fontSize = 13.sp, fontFeatureSettings = "tnum", color = Color.White.copy(alpha = 0.68f))
        )
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes <= 0L -> "0.0 MB"
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
    bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / (1024f * 1024f))
    else -> String.format(Locale.US, "%.2f GB", bytes / (1024f * 1024f * 1024f))
}

private fun readDeviceFreeSpaceFormatted(): String = runCatching {
    val stat = StatFs(Environment.getDataDirectory().path)
    formatBytes(stat.availableBytes)
}.getOrDefault("Available")
