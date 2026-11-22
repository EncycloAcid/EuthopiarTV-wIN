package com.euthopiar.ui.player

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import com.euthopiar.R
import com.euthopiar.core.debrid.DebridManager
import com.euthopiar.core.js.JsPluginStorage
import com.euthopiar.core.js.PluginScraper
import com.euthopiar.core.model.AudioReleaseType
import com.euthopiar.core.model.EpisodeItem
import com.euthopiar.core.p2p.formatP2pSpeed
import com.euthopiar.core.streams.AddonStreamGroup
import com.euthopiar.core.streams.StreamsUiState
import com.euthopiar.ui.components.formatImdbScoreValue
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.player.sequential.SequentialStreamManager
import com.euthopiar.ui.player.subtitles.SubtitlePreset
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.RottenTomatoesFresh
import com.euthopiar.ui.theme.RottenTomatoesRotten
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.SubtitleColors
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.util.TrimTransparentTransformation
import com.euthopiar.ui.util.UserError
import kotlinx.coroutines.delay
import java.net.URI
import java.util.Locale
import kotlin.math.abs

internal const val TV_ALL_REPOSITORIES_KEY = "__all_repositories__"

internal val TvObsidianCanvas = Color(0xFF08080B)
internal val TvDrawerSurface = Color(0xF509090D)
internal val TvModalSurface = Color(0xF8101015)
internal val TvOverlayCardSurface = Color(0xEE0C0C11)
internal val TvFocusInk = Color(0xFF0B0B0F)
internal val TvFocusMutedInk = Color(0xFF3E3E48)
internal val TvHairline = Color.White.copy(alpha = 0.09f)
internal val TvSubtleHairline = Color.White.copy(alpha = 0.06f)
internal val TvHudTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.72f),
    offset = Offset(0f, 1.5f),
    blurRadius = 6f
)

internal enum class TvPrePlayQualityTab(val label: String) {
    ALL("Any Quality"),
    Q_4K("4K"),
    Q_1080P("1080p"),
    Q_720P("720p")
}

internal enum class TvPrePlayAudioFilter(val label: String) {
    ALL("All Audio"),
    ORIGINAL("Original"),
    ENGLISH("English"),
    HINDI("Hindi"),
    DUAL_AUDIO("Dual Audio"),
    SURROUND("Atmos / 5.1"),
    DUBBED("Dubbed")
}

private enum class TvSubtitleDrawerTab(val label: String) {
    TRACKS("Tracks"),
    SYNC("Sync"),
    STYLE("Style")
}

internal data class TvRepositoryTabItem(
    val key: String,
    val displayName: String,
    val streamCount: Int,
    val isLoading: Boolean,
    val hasError: Boolean = false
)

internal data class TvResolvedRepository(
    val key: String,
    val repoDisplayName: String,
    val scraperName: String? = null
)

private val TV_CLOUD_LABEL_REGEX = Regex("\\b(fsl|cloud stream|fast cloud)\\b")
private val TV_GENERIC_REPO_SEGMENTS = setOf("plugins", "providers", "repo", "repository", "addons", "extensions", "scripts")

internal fun isTvCloudStreamSource(server: ServerSourceOption): Boolean {
    val url = server.streamSource.url.trim().lowercase(Locale.US)
    val name = server.serverName.trim().lowercase(Locale.US)
    if (SequentialStreamManager.isKnownSequentialCloudHost(url)) return true
    if (url.contains("hubcloud") || url.contains("vcloud") || url.contains("fastcloud") ||
        url.contains("driveseed") || url.contains("gdflix") || url.contains("gdtot") ||
        url.contains("filepress") || url.contains("pixeldrain") || url.contains("gofile") ||
        url.contains("workers.dev") || url.contains("drive.google.com") ||
        url.contains("googleusercontent.com") || url.contains("video-seed") ||
        url.contains("cdn.video-gen") || url.contains("gpdl.") || url.contains("fast-dl") ||
        url.contains("r2.dev") || url.contains("cloudflarestorage")
    ) {
        return true
    }
    return name.contains("hubcloud") || name.contains("vcloud") || name.contains("pixeldrain") ||
        name.contains("gofile") || name.contains("gdflix") || name.contains("driveseed") ||
        TV_CLOUD_LABEL_REGEX.containsMatchIn(name)
}

internal fun isTvTorrentStreamSource(server: ServerSourceOption): Boolean {
    val url = server.streamSource.url.trim().lowercase(Locale.US)
    return server.isTorrent ||
        !server.streamSource.infoHash.isNullOrBlank() ||
        url.startsWith("magnet:") ||
        url.startsWith("torrent:") ||
        (server.seeders ?: 0) > 0
}

internal fun resolveServerTransportBadge(
    server: ServerSourceOption,
    hasActiveDebrid: Boolean = try {
        DebridManager.hasActiveDebrid()
    } catch (_: Throwable) {
        false
    }
): String {
    return when {
        isDebridStream(server, hasActiveDebrid) -> "DEBRID"
        isTvTorrentStreamSource(server) -> "P2P"
        isTvCloudStreamSource(server) -> "CLOUD"
        else -> "DIRECT"
    }
}

internal fun formatRepositoryDisplayName(repositoryUrl: String): String {
    val trimmed = repositoryUrl.trim()
    if (trimmed.isBlank() || trimmed.equals("local", ignoreCase = true)) {
        return "Local Plugins"
    }
    val lower = trimmed.lowercase(Locale.US)
    if (lower.contains("thearcreactorguy/plugins") ||
        lower.contains("euthopiar-plugins") ||
        lower.contains("euthopiar/plugins")
    ) {
        return "Euthopiar Plugins"
    }
    if (lower.contains("all-in-one-nuvio")) return "All-in-One Nuvio"
    if (lower.contains("nuvio-providers")) return "Nuvio Providers"

    val parsed = runCatching { URI(trimmed) }.getOrNull()
    val host = parsed?.host?.lowercase(Locale.US).orEmpty()
    val segments = parsed?.path?.split('/')?.filter { it.isNotBlank() }.orEmpty()

    if ((host.contains("github.com") || host.contains("githubusercontent.com")) && segments.size >= 2) {
        val owner = segments[0]
        val repo = segments[1]
        val cleanRepo = humanizeSlug(repo)
        return if (repo.lowercase(Locale.US) in TV_GENERIC_REPO_SEGMENTS) {
            "${humanizeSlug(owner)} $cleanRepo"
        } else {
            cleanRepo
        }
    }

    val hostLabel = host
        .removePrefix("www.")
        .removePrefix("raw.")
        .substringBefore('.')
        .takeIf { it.isNotBlank() }
    return hostLabel?.let { humanizeSlug(it) } ?: "Plugin Repository"
}

private fun humanizeSlug(raw: String): String {
    return raw.split('-', '_', '.')
        .filter { it.isNotBlank() }
        .joinToString(" ") { token ->
            when (token.lowercase(Locale.US)) {
                "tv", "hd", "ai", "aio", "js", "api" -> token.uppercase(Locale.US)
                else -> token.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
                }
            }
        }
        .ifBlank { raw }
}

private class ScraperLookupIndex(scrapers: List<PluginScraper>) {
    private val byFullId = hashMapOf<String, PluginScraper>()
    private val byShortId = hashMapOf<String, PluginScraper>()
    private val byName = hashMapOf<String, PluginScraper>()

    init {
        scrapers.forEach { scraper ->
            val fullId = scraper.id.trim().lowercase(Locale.US)
            if (fullId.isNotBlank()) {
                byFullId[fullId] = scraper
                byFullId["plugin:$fullId"] = scraper
                val shortId = fullId.substringAfter(":")
                if (shortId.isNotBlank() && !byShortId.containsKey(shortId)) {
                    byShortId[shortId] = scraper
                }
            }
            val normName = scraper.name.trim().lowercase(Locale.US)
            if (normName.isNotBlank() && !byName.containsKey(normName)) {
                byName[normName] = scraper
            }
        }
    }

    fun findByAddonId(addonId: String?): PluginScraper? {
        val clean = addonId?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotBlank() } ?: return null
        byFullId[clean]?.let { return it }
        val withoutPrefix = clean.removePrefix("plugin:")
        byFullId[withoutPrefix]?.let { return it }
        return byShortId[withoutPrefix.substringAfter(":")]
    }

    fun findByName(name: String?): PluginScraper? {
        val clean = name?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotBlank() } ?: return null
        return byName[clean]
    }
}

private fun resolveRepositoryForGroup(
    group: AddonStreamGroup,
    index: ScraperLookupIndex
): TvResolvedRepository {
    val addonId = group.addonId.trim()
    val matchedScraper = index.findByAddonId(addonId) ?: index.findByName(group.addonName)
    if (matchedScraper != null) {
        return TvResolvedRepository(
            key = "repo:${matchedScraper.canonicalRepoId}",
            repoDisplayName = formatRepositoryDisplayName(matchedScraper.repositoryUrl),
            scraperName = matchedScraper.name.trim().takeIf { it.isNotBlank() }
        )
    }
    if (addonId.startsWith("plugin:", ignoreCase = true)) {
        val rawId = addonId.removePrefix("plugin:")
        val repoPrefix = rawId.substringBefore(":", missingDelimiterValue = "")
        return when {
            repoPrefix.equals("local", ignoreCase = true) -> TvResolvedRepository(
                key = "repo:local",
                repoDisplayName = "Local Plugins",
                scraperName = group.addonName.trim().takeIf { it.isNotBlank() }
            )
            repoPrefix.startsWith("repo_", ignoreCase = true) -> TvResolvedRepository(
                key = "repo:$repoPrefix",
                repoDisplayName = "Plugin Repository",
                scraperName = group.addonName.trim().takeIf { it.isNotBlank() }
            )
            else -> TvResolvedRepository(
                key = "repo:plugins",
                repoDisplayName = "Installed Plugins",
                scraperName = group.addonName.trim().takeIf { it.isNotBlank() }
            )
        }
    }
    val cleanAddon = group.addonName.trim().ifBlank { addonId.ifBlank { "Addon" } }
    return TvResolvedRepository(
        key = "addon:${cleanAddon.lowercase(Locale.US)}",
        repoDisplayName = cleanAddon,
        scraperName = null
    )
}

internal fun resolveTvServerRepository(
    server: ServerSourceOption,
    addonGroups: List<AddonStreamGroup>,
    installedScrapers: List<PluginScraper>,
    fallbackProviderName: String
): TvResolvedRepository {
    val index = ScraperLookupIndex(installedScrapers)
    return resolveServerWithIndex(server, addonGroups, index, fallbackProviderName)
}

private fun resolveServerWithIndex(
    server: ServerSourceOption,
    addonGroups: List<AddonStreamGroup>,
    index: ScraperLookupIndex,
    fallbackProviderName: String
): TvResolvedRepository {
    val addonId = server.streamSource.addonId?.trim()?.takeIf { it.isNotBlank() }
    val explicitAddonNames = server.addonNames.map { it.trim() }.filter { it.isNotBlank() }

    val matchedScraper = index.findByAddonId(addonId)
        ?: explicitAddonNames.firstNotNullOfOrNull { index.findByName(it) }
        ?: index.findByName(server.streamSource.addonName)
    if (matchedScraper != null) {
        return TvResolvedRepository(
            key = "repo:${matchedScraper.canonicalRepoId}",
            repoDisplayName = formatRepositoryDisplayName(matchedScraper.repositoryUrl),
            scraperName = matchedScraper.name.trim().takeIf { it.isNotBlank() }
        )
    }

    if (addonId != null) {
        val groupMatch = addonGroups.firstOrNull { it.addonId.equals(addonId, ignoreCase = true) }
        if (groupMatch != null) {
            return resolveRepositoryForGroup(groupMatch, index)
        }
        if (addonId.startsWith("plugin:", ignoreCase = true)) {
            val rawId = addonId.removePrefix("plugin:")
            val repoPrefix = rawId.substringBefore(":", missingDelimiterValue = "")
            val scraperLabel = explicitAddonNames.firstOrNull()
                ?: server.streamSource.addonName?.trim()?.takeIf { it.isNotBlank() }
                ?: rawId.substringAfter(":").takeIf { it.isNotBlank() }
            return when {
                repoPrefix.equals("local", ignoreCase = true) -> TvResolvedRepository(
                    key = "repo:local",
                    repoDisplayName = "Local Plugins",
                    scraperName = scraperLabel
                )
                repoPrefix.startsWith("repo_", ignoreCase = true) -> TvResolvedRepository(
                    key = "repo:$repoPrefix",
                    repoDisplayName = "Plugin Repository",
                    scraperName = scraperLabel
                )
                else -> TvResolvedRepository(
                    key = "repo:plugins",
                    repoDisplayName = "Installed Plugins",
                    scraperName = scraperLabel
                )
            }
        }
    }

    val explicitName = explicitAddonNames.firstOrNull()
        ?: server.streamSource.addonName?.trim()?.takeIf { it.isNotBlank() }
    if (!explicitName.isNullOrBlank()) {
        val groupByName = addonGroups.firstOrNull { it.addonName.equals(explicitName, ignoreCase = true) }
        if (groupByName != null) {
            return resolveRepositoryForGroup(groupByName, index)
        }
        return TvResolvedRepository(
            key = "addon:${explicitName.lowercase(Locale.US)}",
            repoDisplayName = explicitName,
            scraperName = null
        )
    }

    val cleanFallback = fallbackProviderName.trim()
        .takeIf { it.isNotBlank() && !it.equals("Universal", ignoreCase = true) }
        ?: "Direct Sources"
    return TvResolvedRepository(
        key = "addon:${cleanFallback.lowercase(Locale.US)}",
        repoDisplayName = cleanFallback,
        scraperName = null
    )
}

internal fun buildTvRepositoryTabs(
    servers: List<ServerSourceOption>,
    addonGroups: List<AddonStreamGroup>,
    installedScrapers: List<PluginScraper>,
    fallbackProviderName: String,
    isSearchingStreams: Boolean,
    isAddonRepoLoading: Boolean
): List<TvRepositoryTabItem> {
    val index = ScraperLookupIndex(installedScrapers)

    data class RepoAccumulator(
        val key: String,
        val displayName: String,
        var serverCount: Int = 0,
        var groupStreamCount: Int = 0,
        var isLoading: Boolean = false,
        var hasError: Boolean = false
    )

    val byRepoKey = linkedMapOf<String, RepoAccumulator>()

    addonGroups.forEach { group ->
        val resolved = resolveRepositoryForGroup(group, index)
        val acc = byRepoKey.getOrPut(resolved.key) {
            RepoAccumulator(key = resolved.key, displayName = resolved.repoDisplayName)
        }
        acc.groupStreamCount += group.streams.size
        if (group.isLoading) acc.isLoading = true
        if (!group.error.isNullOrBlank()) acc.hasError = true
    }

    servers.forEach { server ->
        val resolved = resolveServerWithIndex(server, addonGroups, index, fallbackProviderName)
        val acc = byRepoKey.getOrPut(resolved.key) {
            RepoAccumulator(key = resolved.key, displayName = resolved.repoDisplayName)
        }
        acc.serverCount += 1
    }

    val repoTabs = byRepoKey.values.map { acc ->
        TvRepositoryTabItem(
            key = acc.key,
            displayName = acc.displayName,
            streamCount = maxOf(acc.serverCount, acc.groupStreamCount),
            isLoading = acc.isLoading,
            hasError = acc.hasError
        )
    }.sortedWith(
        compareByDescending<TvRepositoryTabItem> { it.streamCount > 0 }
            .thenByDescending { it.isLoading }
            .thenByDescending { it.streamCount }
            .thenBy { it.displayName.lowercase(Locale.US) }
    )

    val anyScanning = isSearchingStreams || isAddonRepoLoading || repoTabs.any { it.isLoading }
    val allTab = TvRepositoryTabItem(
        key = TV_ALL_REPOSITORIES_KEY,
        displayName = "All",
        streamCount = servers.size,
        isLoading = anyScanning
    )
    return listOf(allTab) + repoTabs
}

internal fun matchesTvPrePlayQuality(
    server: ServerSourceOption,
    qualityTab: TvPrePlayQualityTab
): Boolean {
    if (qualityTab == TvPrePlayQualityTab.ALL) return true
    val badge = formatResolutionBadge(server)?.lowercase(Locale.US).orEmpty()
    val blob = buildString {
        append(badge)
        append(' ')
        append(server.resolutionLabel.lowercase(Locale.US))
        append(' ')
        append(server.streamSource.quality.lowercase(Locale.US))
        append(' ')
        append(server.serverName.lowercase(Locale.US))
    }
    return when (qualityTab) {
        TvPrePlayQualityTab.ALL -> true
        TvPrePlayQualityTab.Q_4K -> blob.contains("4k") || blob.contains("2160") || blob.contains("uhd")
        TvPrePlayQualityTab.Q_1080P -> blob.contains("1080") || blob.contains("fhd")
        TvPrePlayQualityTab.Q_720P -> blob.contains("720") || Regex("\\bhd\\b").containsMatchIn(blob)
    }
}

internal fun matchesTvPrePlayAudio(
    server: ServerSourceOption,
    audioFilter: TvPrePlayAudioFilter
): Boolean {
    if (audioFilter == TvPrePlayAudioFilter.ALL) return true
    val blob = buildString {
        append(server.audioBadge.orEmpty())
        append(' ')
        append(server.serverName)
        append(' ')
        append(server.streamSource.audioTracks.joinToString(" ") { "${it.languageName} ${it.isoCode}" })
    }.lowercase(Locale.US)

    return when (audioFilter) {
        TvPrePlayAudioFilter.ALL -> true
        TvPrePlayAudioFilter.ORIGINAL -> server.streamSource.releaseType == AudioReleaseType.ORIGINAL || blob.contains("orig")
        TvPrePlayAudioFilter.ENGLISH -> Regex("\\b(eng|english)\\b").containsMatchIn(blob)
        TvPrePlayAudioFilter.HINDI -> Regex("\\b(hin|hindi)\\b").containsMatchIn(blob)
        TvPrePlayAudioFilter.DUAL_AUDIO -> blob.contains("dual") || blob.contains("multi")
        TvPrePlayAudioFilter.SURROUND -> blob.contains("atmos") || blob.contains("5.1") || blob.contains("7.1") ||
            blob.contains("ddp") || blob.contains("eac3") || blob.contains("truehd") || blob.contains("dts")
        TvPrePlayAudioFilter.DUBBED -> server.streamSource.releaseType == AudioReleaseType.DUB || blob.contains("dub")
    }
}

internal fun filterAndSortTvPrePlayServers(
    servers: List<ServerSourceOption>,
    repositoryKey: String,
    qualityTab: TvPrePlayQualityTab,
    audioFilter: TvPrePlayAudioFilter,
    sortOption: SourceSortOption,
    addonGroups: List<AddonStreamGroup>,
    installedScrapers: List<PluginScraper>,
    fallbackProviderName: String,
    hasActiveDebrid: Boolean = try {
        DebridManager.hasActiveDebrid()
    } catch (_: Throwable) {
        false
    }
): List<ServerSourceOption> {
    val index = ScraperLookupIndex(installedScrapers)
    val filtered = servers.filter { server ->
        val matchesRepo = repositoryKey == TV_ALL_REPOSITORIES_KEY ||
            resolveServerWithIndex(server, addonGroups, index, fallbackProviderName).key == repositoryKey
        matchesRepo &&
            matchesTvPrePlayQuality(server, qualityTab) &&
            matchesTvPrePlayAudio(server, audioFilter)
    }

    return when (sortOption) {
        SourceSortOption.BEST_MATCH -> filtered.sortedWith(
            compareByDescending<ServerSourceOption> { isDebridStream(it, hasActiveDebrid) }
                .thenBy { isTvCloudStreamSource(it) || isTvTorrentStreamSource(it) }
                .thenByDescending { it.streamSource.matchScore }
                .thenBy { it.latencyMs?.takeIf { ms -> ms > 0 } ?: Long.MAX_VALUE }
        )
        SourceSortOption.LATENCY -> filtered.sortedBy {
            it.latencyMs?.takeIf { ms -> ms > 0 } ?: Long.MAX_VALUE
        }
        SourceSortOption.SIZE_DESC -> filtered.sortedByDescending { parseSizeToBytes(it.size) }
        SourceSortOption.SIZE_ASC -> filtered.sortedBy {
            parseSizeToBytes(it.size).let { bytes -> if (bytes > 0L) bytes else Long.MAX_VALUE }
        }
        SourceSortOption.SEEDERS -> filtered.sortedByDescending { it.seeders ?: 0 }
    }
}

private fun formatTvServerMetadataLine(
    server: ServerSourceOption,
    resolvedRepo: TvResolvedRepository
): String {
    val parts = buildList {
        if (resolvedRepo.repoDisplayName.isNotBlank()) add(resolvedRepo.repoDisplayName)
        resolvedRepo.scraperName?.takeIf {
            it.isNotBlank() && !it.equals(resolvedRepo.repoDisplayName, ignoreCase = true)
        }?.let { add(it) }
        server.hdrType?.takeIf { it.isNotBlank() }?.let { add(it.uppercase(Locale.US)) }
        server.codec?.takeIf { it.isNotBlank() }?.let { add(it.uppercase(Locale.US)) }
        server.audioBadge?.takeIf { it.isNotBlank() }?.let { add(it) }
        server.size?.takeIf { it.isNotBlank() }?.let { add(it) }
        val seeders = server.seeders ?: 0
        if (seeders > 0) add("$seeders seeds")
    }
    return if (parts.isNotEmpty()) parts.joinToString(" · ") else "Streaming Source"
}

internal fun buildEpisodeSubtitleLine(uiState: PlayerUiState): String {
    val parts = buildList {
        if (uiState.seasonNumber != null && uiState.episodeNumber != null) {
            val s = uiState.seasonNumber.toString().padStart(2, '0')
            val e = uiState.episodeNumber.toString().padStart(2, '0')
            add("S$s · E$e")
        }
        uiState.episodeTitle?.takeIf { it.isNotBlank() }?.let { add(it) }
    }
    return parts.joinToString(" · ")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun rememberTvCleanListBringIntoViewSpec(topClearancePx: Float): BringIntoViewSpec {
    return remember(topClearancePx) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                val trailingTarget = (containerSize - 24f).coerceAtLeast(topClearancePx + 1f)
                return when {
                    size <= 0f -> 0f
                    offset < topClearancePx -> offset - topClearancePx
                    offset + size > trailingTarget -> (offset + size) - trailingTarget
                    else -> 0f
                }
            }
        }
    }
}

@Immutable
data class TvHudPanelFocusHandles(
    val audio: FocusRequester = FocusRequester(),
    val subtitles: FocusRequester = FocusRequester(),
    val sources: FocusRequester = FocusRequester(),
    val episodes: FocusRequester = FocusRequester(),
    val settings: FocusRequester = FocusRequester()
) {
    fun requesterFor(panel: PlayerSidePanelType): FocusRequester? = when (panel) {
        PlayerSidePanelType.AUDIO, PlayerSidePanelType.AUDIO_SUBTITLES -> audio
        PlayerSidePanelType.SUBTITLES -> subtitles
        PlayerSidePanelType.SOURCES, PlayerSidePanelType.VIDEO_QUALITY -> sources
        PlayerSidePanelType.EPISODES -> episodes
        PlayerSidePanelType.SETTINGS, PlayerSidePanelType.SPEED, PlayerSidePanelType.SLEEP_TIMER -> settings
        PlayerSidePanelType.NONE -> null
    }
}

internal fun resolveEuclideanNearestRequester(
    sourceCenterX: Float?,
    targetCenters: Map<Int, Float>,
    targetRequesters: Map<Int, FocusRequester>,
    fallback: FocusRequester
): FocusRequester {
    if (sourceCenterX == null || targetCenters.isEmpty()) return fallback
    val nearestKey = targetCenters.minByOrNull { (_, cx) -> abs(cx - sourceCenterX) }?.key
    return nearestKey?.let { targetRequesters[it] } ?: fallback
}

internal fun resolveEuclideanNearestRepoRequester(
    sourceCenterX: Float?,
    repoKeysOrder: List<String>,
    repoCenters: Map<String, Float>,
    repoRequesters: Map<String, FocusRequester>,
    fallback: FocusRequester
): FocusRequester {
    if (sourceCenterX == null || repoCenters.isEmpty()) return fallback
    val validEntries = repoKeysOrder.mapNotNull { key ->
        val cx = repoCenters[key]
        val req = repoRequesters[key]
        if (cx != null && req != null) cx to req else null
    }
    return validEntries.minByOrNull { (cx, _) -> abs(cx - sourceCenterX) }?.second ?: fallback
}

/**
 * Shared rich metadata strip featuring the official Home-page IMDb badge, RT score, year, rating & runtime.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TvImdbMetadataRow(
    rating: String?,
    rottenTomatoesRating: String?,
    releaseYear: Int?,
    contentRating: String?,
    runtimeLabel: String?,
    genres: List<String>,
    showGenres: Boolean = true,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val imdbScore = remember(rating) { formatImdbScoreValue(rating) }
    val cleanRt = remember(rottenTomatoesRating) {
        rottenTomatoesRating?.trim()?.takeIf { it.isNotBlank() }?.let { if (it.endsWith("%")) it else "$it%" }
    }
    val textSize = if (compact) 12.sp else 13.sp
    val badgeHeight = if (compact) 12.5.dp else 14.dp

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        if (imdbScore != null) {
            TvImdbScoreBadgeChip(imdbScore = imdbScore, textSize = textSize, badgeHeight = badgeHeight)
        }
        if (cleanRt != null) {
            TvRottenTomatoesBadgeChip(cleanRt = cleanRt, textSize = textSize, badgeHeight = badgeHeight)
        }
        if (releaseYear != null && releaseYear > 1900) {
            Text(
                text = releaseYear.toString(),
                style = AppTypography.labelMedium.copy(fontSize = textSize, fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.72f)
            )
        }
        if (!contentRating.isNullOrBlank()) {
            Text(
                text = contentRating.trim(),
                style = AppTypography.labelSmall.copy(
                    fontSize = if (compact) 10.5.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White.copy(alpha = 0.88f),
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .border(0.75.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 6.dp, vertical = 1.5.dp)
            )
        }
        if (!runtimeLabel.isNullOrBlank()) {
            Text(
                text = runtimeLabel.trim(),
                style = AppTypography.labelMedium.copy(fontSize = textSize, fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.72f)
            )
        }
        if (showGenres && genres.isNotEmpty()) {
            Text(
                text = genres.take(3).joinToString(" · "),
                style = AppTypography.labelMedium.copy(fontSize = textSize),
                color = Color.White.copy(alpha = 0.56f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TvImdbScoreBadgeChip(
    imdbScore: String,
    textSize: androidx.compose.ui.unit.TextUnit,
    badgeHeight: Dp
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.testTag("tv_imdb_badge_row")
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_imdb_logo_badge),
            contentDescription = "IMDb",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .height(badgeHeight)
                .aspectRatio(256f / 129f)
        )
        Text(
            text = "$imdbScore/10",
            style = AppTypography.labelMedium.copy(
                fontSize = textSize,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = Color.White
        )
    }
}

@Composable
private fun TvRottenTomatoesBadgeChip(
    cleanRt: String,
    textSize: androidx.compose.ui.unit.TextUnit,
    badgeHeight: Dp
) {
    val rtColor = remember(cleanRt) {
        val scoreInt = cleanRt.replace("%", "").toIntOrNull() ?: 0
        if (scoreInt >= 60) RottenTomatoesFresh else RottenTomatoesRotten
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_rating_tomato),
            contentDescription = "Rotten Tomatoes",
            tint = rtColor,
            modifier = Modifier.size(badgeHeight)
        )
        Text(
            text = cleanRt,
            style = AppTypography.labelMedium.copy(
                fontSize = textSize,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = Color.White.copy(alpha = 0.90f)
        )
    }
}

@Composable
internal fun TvCinemaActionPill(
    label: String,
    icon: ImageVector?,
    isPrimary: Boolean,
    isSelected: Boolean = false,
    height: Dp = 40.dp,
    horizontalPadding: Dp = 16.dp,
    onFocusChange: ((Boolean) -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = remember { RoundedCornerShape(10.dp) }

    val containerColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isPrimary -> Color.White.copy(alpha = 0.14f)
            isSelected -> Color.White.copy(alpha = 0.14f)
            else -> Color.White.copy(alpha = 0.07f)
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvCinemaPillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.Transparent
            isPrimary || isSelected -> Color.White.copy(alpha = 0.24f)
            else -> Color.White.copy(alpha = 0.10f)
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvCinemaPillBorder"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isFocused -> TvFocusInk
            isPrimary || isSelected -> Color.White
            else -> Color.White.copy(alpha = 0.84f)
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(100),
        label = "tvCinemaPillInk"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(containerColor, shape)
            .border(if (isFocused) 0.dp else 0.5.dp, borderColor, shape)
            .tvClickable(
                shape = shape,
                focusedScale = 1.02f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange?.invoke(focused)
                },
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = AppTypography.labelLarge.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun TvCinemaCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp = 36.dp,
    restingAlpha: Float = 0.08f,
    onFocusChange: ((Boolean) -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }

    val containerColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.White.copy(alpha = restingAlpha),
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvCircleBtnBg"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isFocused) TvFocusInk else Color.White.copy(alpha = 0.86f),
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(100),
        label = "tvCircleBtnInk"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .tvClickable(
                shape = CircleShape,
                focusedScale = 1.05f,
                pressScale = 0.96f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange?.invoke(focused)
                },
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconColor,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Immutable
private data class TvPrePlayFocusMesh(
    val leftColumn: FocusRequester = FocusRequester(),
    val playNow: FocusRequester = FocusRequester(),
    val pause: FocusRequester = FocusRequester(),
    val repoBar: FocusRequester = FocusRequester(),
    val filterStrip: FocusRequester = FocusRequester(),
    val audioButton: FocusRequester = FocusRequester(),
    val sortButton: FocusRequester = FocusRequester(),
    val sourceList: FocusRequester = FocusRequester(),
    val emptyAction: FocusRequester = FocusRequester()
)

@Immutable
private data class TvPrePlayFilterCriteria(
    val repositoryKey: String = TV_ALL_REPOSITORIES_KEY,
    val qualityTab: TvPrePlayQualityTab = TvPrePlayQualityTab.ALL,
    val audioFilter: TvPrePlayAudioFilter = TvPrePlayAudioFilter.ALL,
    val sortOption: SourceSortOption = SourceSortOption.BEST_MATCH
)

@Composable
private fun rememberStableOrderedServers(
    computedServers: List<ServerSourceOption>,
    criteria: TvPrePlayFilterCriteria,
    freezeOrder: Boolean
): List<ServerSourceOption> {
    val pinnedOrder = remember(criteria) { mutableListOf<String>() }
    return remember(computedServers, criteria, freezeOrder) {
        if (!freezeOrder || pinnedOrder.isEmpty()) {
            pinnedOrder.clear()
            computedServers.forEach { pinnedOrder.add(it.id) }
            computedServers
        } else {
            val byId = computedServers.associateBy { it.id }
            val result = ArrayList<ServerSourceOption>(computedServers.size)
            val seen = HashSet<String>(computedServers.size)
            for (id in pinnedOrder) {
                val match = byId[id]
                if (match != null && seen.add(id)) {
                    result.add(match)
                }
            }
            for (server in computedServers) {
                if (seen.add(server.id)) {
                    pinnedOrder.add(server.id)
                    result.add(server)
                }
            }
            result
        }
    }
}

/**
 * Surface 1: Poster-immersed TV Pre-Play Source Finding & Selection screen (no redundant Back button).
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvPrePlaySourceSelectionScreen(
    uiState: PlayerUiState,
    streamsUiState: StreamsUiState,
    onSelectServer: (ServerSourceOption) -> Unit,
    onPauseAutoPlay: () -> Unit,
    onRetrySearch: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    installedScrapersOverride: List<PluginScraper>? = null,
    onNavigateToPluginManager: (() -> Unit)? = null
) {
    BackHandler { onBack() }

    val isAmoled = LocalAmoledMode.current
    val storageScrapersFlow = remember { JsPluginStorage.getInstanceOrNull()?.scrapersFlow }
    val storageScrapers by storageScrapersFlow?.collectAsState() ?: remember { mutableStateOf(emptyList()) }
    val installedScrapers = installedScrapersOverride ?: storageScrapers

    var criteria by remember { mutableStateOf(TvPrePlayFilterCriteria()) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var allowInteractionPause by remember { mutableStateOf(false) }
    var userHasNavigated by remember { mutableStateOf(false) }
    var hasFocusedBestMatch by remember { mutableStateOf(false) }
    val focusMesh = remember { TvPrePlayFocusMesh() }

    val repositoryTabs = remember(
        uiState.availableServers, streamsUiState.groups, installedScrapers,
        uiState.providerName, uiState.isSearchingStreams, streamsUiState.isAnyLoading
    ) {
        buildTvRepositoryTabs(
            servers = uiState.availableServers,
            addonGroups = streamsUiState.groups,
            installedScrapers = installedScrapers,
            fallbackProviderName = uiState.providerName,
            isSearchingStreams = uiState.isSearchingStreams,
            isAddonRepoLoading = streamsUiState.isAnyLoading
        )
    }

    LaunchedEffect(repositoryTabs, criteria.repositoryKey) {
        if (criteria.repositoryKey != TV_ALL_REPOSITORIES_KEY &&
            repositoryTabs.none { it.key == criteria.repositoryKey }
        ) {
            criteria = criteria.copy(repositoryKey = TV_ALL_REPOSITORIES_KEY)
        }
    }

    val computedServers = remember(uiState.availableServers, criteria, streamsUiState.groups, installedScrapers, uiState.providerName) {
        filterAndSortTvPrePlayServers(
            servers = uiState.availableServers,
            repositoryKey = criteria.repositoryKey,
            qualityTab = criteria.qualityTab,
            audioFilter = criteria.audioFilter,
            sortOption = criteria.sortOption,
            addonGroups = streamsUiState.groups,
            installedScrapers = installedScrapers,
            fallbackProviderName = uiState.providerName
        )
    }
    val filteredServers = rememberStableOrderedServers(computedServers, criteria, freezeOrder = userHasNavigated)
    val isScanning = uiState.isSearchingStreams || streamsUiState.isAnyLoading
    val hasEmptyActionCta = filteredServers.isEmpty() && (!isScanning || uiState.availableServers.isNotEmpty())

    TvPrePlayFocusEffects(
        hasBestServer = uiState.prePlayBestServer != null,
        hasFilteredServers = filteredServers.isNotEmpty(),
        isAutoPlayPaused = uiState.isPrePlayAutoPlayPaused,
        userHasNavigated = userHasNavigated,
        hasFocusedBestMatch = hasFocusedBestMatch,
        focusMesh = focusMesh,
        onAllowInteractionPause = { allowInteractionPause = true },
        onMarkBestMatchFocused = { hasFocusedBestMatch = true }
    )

    val pauseIfUserInitiated: () -> Unit = {
        if (allowInteractionPause) {
            userHasNavigated = true
            if (!uiState.isPrePlayAutoPlayPaused) onPauseAutoPlay()
        }
    }

    TvPrePlayScreenShell(
        uiState = uiState,
        streamsUiState = streamsUiState,
        installedScrapers = installedScrapers,
        repositoryTabs = repositoryTabs,
        filteredServers = filteredServers,
        hasEmptyActionCta = hasEmptyActionCta,
        criteria = criteria,
        isAmoled = isAmoled,
        focusMesh = focusMesh,
        showAudioDialog = showAudioDialog,
        showSortDialog = showSortDialog,
        onCriteriaChange = { pauseIfUserInitiated(); criteria = it },
        onBrowseInteraction = pauseIfUserInitiated,
        onSelectServer = onSelectServer,
        onPauseAutoPlay = onPauseAutoPlay,
        onRetrySearch = onRetrySearch,
        onBack = onBack,
        onNavigateToPluginManager = onNavigateToPluginManager,
        onToggleAudioDialog = { pauseIfUserInitiated(); showAudioDialog = it },
        onToggleSortDialog = { pauseIfUserInitiated(); showSortDialog = it },
        modifier = modifier
    )
}

@Composable
private fun TvPrePlayFocusEffects(
    hasBestServer: Boolean,
    hasFilteredServers: Boolean,
    isAutoPlayPaused: Boolean,
    userHasNavigated: Boolean,
    hasFocusedBestMatch: Boolean,
    focusMesh: TvPrePlayFocusMesh,
    onAllowInteractionPause: () -> Unit,
    onMarkBestMatchFocused: () -> Unit
) {
    LaunchedEffect(Unit) {
        delay(80L)
        runCatching {
            when {
                hasBestServer -> {
                    focusMesh.playNow.requestFocus()
                    onMarkBestMatchFocused()
                }
                hasFilteredServers -> focusMesh.sourceList.requestFocus()
                else -> focusMesh.repoBar.requestFocus()
            }
        }
        onAllowInteractionPause()
    }

    LaunchedEffect(hasBestServer) {
        if (hasBestServer && !hasFocusedBestMatch && !userHasNavigated && !isAutoPlayPaused) {
            delay(80L)
            if (!userHasNavigated && !isAutoPlayPaused) {
                runCatching {
                    focusMesh.playNow.requestFocus()
                    onMarkBestMatchFocused()
                }
            }
        }
    }
}

@Composable
private fun TvPrePlayScreenShell(
    uiState: PlayerUiState,
    streamsUiState: StreamsUiState,
    installedScrapers: List<PluginScraper>,
    repositoryTabs: List<TvRepositoryTabItem>,
    filteredServers: List<ServerSourceOption>,
    hasEmptyActionCta: Boolean,
    criteria: TvPrePlayFilterCriteria,
    isAmoled: Boolean,
    focusMesh: TvPrePlayFocusMesh,
    showAudioDialog: Boolean,
    showSortDialog: Boolean,
    onCriteriaChange: (TvPrePlayFilterCriteria) -> Unit,
    onBrowseInteraction: () -> Unit,
    onSelectServer: (ServerSourceOption) -> Unit,
    onPauseAutoPlay: () -> Unit,
    onRetrySearch: () -> Unit,
    onBack: () -> Unit,
    onNavigateToPluginManager: (() -> Unit)?,
    onToggleAudioDialog: (Boolean) -> Unit,
    onToggleSortDialog: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val backdropImage = uiState.backdropUrl?.takeIf { it.isNotBlank() } ?: uiState.posterUrl
    val baseColor = if (isAmoled) Color.Black else TvObsidianCanvas
    var isRightPaneFocused by remember { mutableStateOf(false) }
    val leftPaneAlpha by animateFloatAsState(
        targetValue = if (isRightPaneFocused) 0.68f else 1f,
        animationSpec = if (reduceMotion) snap() else tween(180),
        label = "tvPrePlayLeftAlpha"
    )
    val downTargetFromLeft: FocusRequester = when {
        filteredServers.isNotEmpty() -> focusMesh.sourceList
        hasEmptyActionCta -> focusMesh.emptyAction
        else -> FocusRequester.Cancel
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
            .testTag("tv_pre_play_screen")
    ) {
        TvPrePlayCinemaBackdrop(imageUrl = backdropImage, baseColor = baseColor, isAmoled = isAmoled)
        Row(
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 40.dp, vertical = 24.dp)
        ) {
            TvPrePlayLeftColumn(
                uiState = uiState,
                isAddonRepoLoading = streamsUiState.isAnyLoading,
                focusMesh = focusMesh,
                downTargetFocusRequester = downTargetFromLeft,
                onPaneFocused = { isRightPaneFocused = false },
                onConfirmServer = onSelectServer,
                onPauseAutoPlay = onPauseAutoPlay,
                modifier = Modifier
                    .width(304.dp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        alpha = leftPaneAlpha
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    }
            )
            TvPrePlayRightColumn(
                uiState = uiState,
                streamsUiState = streamsUiState,
                installedScrapers = installedScrapers,
                repositoryTabs = repositoryTabs,
                filteredServers = filteredServers,
                hasEmptyActionCta = hasEmptyActionCta,
                criteria = criteria,
                isAmoled = isAmoled,
                isPaneActive = isRightPaneFocused,
                focusMesh = focusMesh,
                onPaneFocused = { isRightPaneFocused = true },
                onCriteriaChange = onCriteriaChange,
                onBrowseInteraction = onBrowseInteraction,
                onSelectServer = onSelectServer,
                onRetrySearch = onRetrySearch,
                onBack = onBack,
                onNavigateToPluginManager = onNavigateToPluginManager,
                onOpenAudioDialog = { onToggleAudioDialog(true) },
                onOpenSortDialog = { onToggleSortDialog(true) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        TvPrePlayFilterDialogs(
            criteria = criteria,
            showAudioDialog = showAudioDialog,
            showSortDialog = showSortDialog,
            focusMesh = focusMesh,
            onCriteriaChange = onCriteriaChange,
            onDismissAudio = { onToggleAudioDialog(false) },
            onDismissSort = { onToggleSortDialog(false) }
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvPrePlayRightColumn(
    uiState: PlayerUiState,
    streamsUiState: StreamsUiState,
    installedScrapers: List<PluginScraper>,
    repositoryTabs: List<TvRepositoryTabItem>,
    filteredServers: List<ServerSourceOption>,
    hasEmptyActionCta: Boolean,
    criteria: TvPrePlayFilterCriteria,
    isAmoled: Boolean,
    isPaneActive: Boolean,
    focusMesh: TvPrePlayFocusMesh,
    onPaneFocused: () -> Unit,
    onCriteriaChange: (TvPrePlayFilterCriteria) -> Unit,
    onBrowseInteraction: () -> Unit,
    onSelectServer: (ServerSourceOption) -> Unit,
    onRetrySearch: () -> Unit,
    onBack: () -> Unit,
    onNavigateToPluginManager: (() -> Unit)?,
    onOpenAudioDialog: () -> Unit,
    onOpenSortDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val repoCenters = remember { mutableStateMapOf<String, Float>() }
    val repoRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val filterCenters = remember { mutableStateMapOf<Int, Float>() }
    val filterRequesters = remember { mutableMapOf<Int, FocusRequester>() }
    val hasLeftControls = uiState.prePlayBestServer != null ||
        (!uiState.isPrePlayAutoPlayPaused &&
            uiState.userError !is UserError.NoSources &&
            (uiState.isSearchingStreams || streamsUiState.isAnyLoading))
    val leftZoneTarget = if (hasLeftControls) focusMesh.playNow else focusMesh.leftColumn
    val downFromStrip = when {
        filteredServers.isNotEmpty() -> focusMesh.sourceList
        hasEmptyActionCta -> focusMesh.emptyAction
        else -> null
    }

    TvPrePlayRightGlassStage(
        isAmoled = isAmoled,
        isPaneActive = isPaneActive,
        onPaneFocused = onPaneFocused,
        modifier = modifier
    ) {
        TvPrePlaySourcesPaneHeader(matchingCount = filteredServers.size, isPaneActive = isPaneActive)
        Spacer(modifier = Modifier.height(12.dp))
        TvPrePlayRepositoryBar(
            tabs = repositoryTabs, selectedKey = criteria.repositoryKey, barFocusRequester = focusMesh.repoBar,
            leftZoneFocusRequester = leftZoneTarget, filterStripFocusRequester = focusMesh.filterStrip,
            repoCenters = repoCenters, repoRequesters = repoRequesters, filterCenters = filterCenters,
            filterRequesters = filterRequesters,
            onSelectRepository = { onCriteriaChange(criteria.copy(repositoryKey = it)) },
            onBrowseInteraction = onBrowseInteraction
        )
        Spacer(modifier = Modifier.height(10.dp))
        TvPrePlayFilterStrip(
            criteria = criteria, matchingCount = filteredServers.size, focusMesh = focusMesh,
            leftZoneFocusRequester = leftZoneTarget, downZoneFocusRequester = downFromStrip,
            repoKeysOrder = repositoryTabs.map { it.key }, repoCenters = repoCenters, repoRequesters = repoRequesters,
            filterCenters = filterCenters, filterRequesters = filterRequesters,
            onSelectQuality = { onCriteriaChange(criteria.copy(qualityTab = it)) },
            onOpenAudioPicker = onOpenAudioDialog, onOpenSortPicker = onOpenSortDialog,
            onBrowseInteraction = onBrowseInteraction
        )
        Spacer(modifier = Modifier.height(12.dp))
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(TvHairline))
        TvPrePlaySourceList(
            filteredServers = filteredServers, allServersCount = uiState.availableServers.size,
            addonGroups = streamsUiState.groups, installedScrapers = installedScrapers,
            fallbackProviderName = uiState.providerName, bestServerId = uiState.prePlayBestServer?.id,
            isSearching = uiState.isSearchingStreams || streamsUiState.isAnyLoading, userError = uiState.userError,
            listFocusRequester = focusMesh.sourceList, emptyActionFocusRequester = focusMesh.emptyAction,
            leftZoneFocusRequester = leftZoneTarget, upZoneFocusRequester = focusMesh.filterStrip,
            onSelectServer = onSelectServer, onBrowseInteraction = onBrowseInteraction,
            onResetFilters = {
                onCriteriaChange(TvPrePlayFilterCriteria())
                runCatching { focusMesh.sourceList.requestFocus() }
            },
            onRetrySearch = onRetrySearch, onNavigateToPluginManager = onNavigateToPluginManager,
            onBack = onBack, modifier = Modifier.weight(1f).fillMaxWidth()
        )
    }
}

@Composable
private fun TvPrePlayRightGlassStage(
    isAmoled: Boolean,
    isPaneActive: Boolean,
    onPaneFocused: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvPrePlaySourcesMood")
    val stageShape = remember { RoundedCornerShape(22.dp) }
    val stageAlphaState = animateFloatAsState(
        targetValue = if (isPaneActive) 1f else 0.84f,
        animationSpec = if (reduceMotion) snap() else tween(180),
        label = "tvPrePlayRightAlpha"
    )
    val borderAlpha by animateFloatAsState(
        targetValue = if (isPaneActive) 0.24f else 0.08f,
        animationSpec = if (reduceMotion) snap() else tween(180),
        label = "tvPrePlayRightBorder"
    )
    Column(
        modifier = modifier
            .heroMoodGlassSurface(
                shape = stageShape,
                moodColor = moodColor,
                isAmoled = isAmoled,
                solidAlpha = if (isPaneActive) 0.88f else 0.78f
            )
            .border(if (isPaneActive) 1.dp else 0.5.dp, Color.White.copy(alpha = borderAlpha), stageShape)
            .drawWithContent {
                drawContent()
                val dimAlpha = ((1f - stageAlphaState.value) * 0.65f).coerceIn(0f, 0.55f)
                if (dimAlpha > 0.005f) {
                    drawRect(Color.Black.copy(alpha = dimAlpha))
                }
            }
            .onFocusChanged { if (it.hasFocus) onPaneFocused() }
            .padding(horizontal = 24.dp, vertical = 20.dp),
        content = content
    )
}

@Composable
private fun TvPrePlaySourcesPaneHeader(
    matchingCount: Int,
    isPaneActive: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Sources",
            style = AppTypography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium),
            color = TextPrimary,
            maxLines = 1
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (matchingCount == 1) "1 stream" else "$matchingCount streams",
                style = AppTypography.labelSmall.copy(fontSize = 12.sp, fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.50f),
                maxLines = 1
            )
            TvPaneFocusStatusBadge(
                isActive = isPaneActive,
                inactiveHint = "Press → to browse"
            )
        }
    }
}

@Composable
private fun TvPaneFocusStatusBadge(
    isActive: Boolean,
    inactiveHint: String
) {
    val badgeShape = remember { RoundedCornerShape(8.dp) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(badgeShape)
            .background(Color.White.copy(alpha = if (isActive) 0.12f else 0.05f), badgeShape)
            .border(0.5.dp, Color.White.copy(alpha = if (isActive) 0.20f else 0.08f), badgeShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
        Text(
            text = if (isActive) "Active" else inactiveHint,
            style = AppTypography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp
            ),
            color = Color.White.copy(alpha = if (isActive) 0.90f else 0.50f),
            maxLines = 1
        )
    }
}

@Composable
private fun TvPrePlayFilterDialogs(
    criteria: TvPrePlayFilterCriteria,
    showAudioDialog: Boolean,
    showSortDialog: Boolean,
    focusMesh: TvPrePlayFocusMesh,
    onCriteriaChange: (TvPrePlayFilterCriteria) -> Unit,
    onDismissAudio: () -> Unit,
    onDismissSort: () -> Unit
) {
    if (showAudioDialog) {
        TvPrePlayPickerDialog(
            title = "Audio Filter",
            options = TvPrePlayAudioFilter.entries,
            selectedOption = criteria.audioFilter,
            optionLabel = { it.label },
            onSelect = {
                onCriteriaChange(criteria.copy(audioFilter = it))
                onDismissAudio()
                runCatching { focusMesh.audioButton.requestFocus() }
            },
            onDismiss = {
                onDismissAudio()
                runCatching { focusMesh.audioButton.requestFocus() }
            }
        )
    }
    if (showSortDialog) {
        TvPrePlayPickerDialog(
            title = "Sort Sources",
            options = SourceSortOption.entries,
            selectedOption = criteria.sortOption,
            optionLabel = { it.label },
            onSelect = {
                onCriteriaChange(criteria.copy(sortOption = it))
                onDismissSort()
                runCatching { focusMesh.sortButton.requestFocus() }
            },
            onDismiss = {
                onDismissSort()
                runCatching { focusMesh.sortButton.requestFocus() }
            }
        )
    }
}

@Composable
private fun TvPrePlayCinemaBackdrop(
    imageUrl: String?,
    baseColor: Color,
    isAmoled: Boolean
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageUrl)
                    .crossfade(380)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (isAmoled) 0.24f else 0.34f }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to baseColor.copy(alpha = 0.94f),
                        0.36f to baseColor.copy(alpha = 0.84f),
                        0.72f to baseColor.copy(alpha = 0.78f),
                        1.0f to baseColor.copy(alpha = 0.86f)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to baseColor.copy(alpha = 0.56f),
                        0.40f to Color.Transparent,
                        1.0f to baseColor.copy(alpha = 0.94f)
                    )
                )
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvPrePlayLeftColumn(
    uiState: PlayerUiState,
    isAddonRepoLoading: Boolean,
    focusMesh: TvPrePlayFocusMesh,
    downTargetFocusRequester: FocusRequester,
    onPaneFocused: () -> Unit,
    onConfirmServer: (ServerSourceOption) -> Unit,
    onPauseAutoPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val posterUrl = uiState.posterUrl?.takeIf { it.isNotBlank() } ?: uiState.backdropUrl
    val epSubtitle = remember(uiState.seasonNumber, uiState.episodeNumber, uiState.episodeTitle) {
        buildEpisodeSubtitleLine(uiState)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .onFocusChanged { if (it.hasFocus) onPaneFocused() }
            .focusRequester(focusMesh.leftColumn)
            .focusRestorer()
            .focusGroup()
    ) {
        TvPrePlayPosterIdentityRow(
            posterUrl = posterUrl,
            logoUrl = uiState.logoUrl,
            mediaTitle = uiState.mediaTitle,
            episodeSubtitle = epSubtitle
        )
        TvImdbMetadataRow(
            rating = uiState.rating,
            rottenTomatoesRating = uiState.rottenTomatoesRating,
            releaseYear = uiState.releaseYear,
            contentRating = uiState.contentRating,
            runtimeLabel = uiState.runtimeLabel,
            genres = uiState.genres,
            showGenres = true,
            compact = true
        )
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(TvHairline))
        TvPrePlayBestMatchSection(
            uiState = uiState,
            isAddonRepoLoading = isAddonRepoLoading,
            focusMesh = focusMesh,
            downTargetFocusRequester = downTargetFocusRequester,
            onPlayNow = onConfirmServer,
            onPauseTimer = onPauseAutoPlay
        )
    }
}

@Composable
private fun TvPrePlayPosterIdentityRow(
    posterUrl: String?,
    logoUrl: String?,
    mediaTitle: String,
    episodeSubtitle: String
) {
    val posterShape = remember { RoundedCornerShape(12.dp) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (!posterUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(posterUrl).crossfade(280).build(),
                contentDescription = mediaTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(96.dp).height(144.dp).clip(posterShape)
                    .background(Color(0xFF14141A))
                    .border(0.75.dp, Color.White.copy(alpha = 0.16f), posterShape)
                    .testTag("tv_pre_play_poster")
            )
        } else {
            Box(
                modifier = Modifier
                    .width(96.dp).height(144.dp).clip(posterShape)
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.12f), posterShape)
                    .testTag("tv_pre_play_poster")
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            if (!logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(logoUrl).size(480, 140).transformations(TrimTransparentTransformation()).crossfade(240).build(),
                    contentDescription = mediaTitle,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 24.dp, max = 52.dp)
                )
            } else {
                Text(
                    text = mediaTitle.ifBlank { "Select Source" },
                    style = AppTypography.titleLarge.copy(
                        fontSize = 21.sp, lineHeight = 25.sp,
                        fontWeight = FontWeight.Medium, letterSpacing = (-0.4).sp
                    ),
                    color = TextPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (episodeSubtitle.isNotBlank()) {
                Text(
                    text = episodeSubtitle,
                    style = AppTypography.labelMedium.copy(
                        fontSize = 12.5.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"
                    ),
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TvPrePlayBestMatchSection(
    uiState: PlayerUiState,
    isAddonRepoLoading: Boolean,
    focusMesh: TvPrePlayFocusMesh,
    downTargetFocusRequester: FocusRequester,
    onPlayNow: (ServerSourceOption) -> Unit,
    onPauseTimer: () -> Unit
) {
    val bestServer = uiState.prePlayBestServer
    val countdown = uiState.prePlayCountdownRemainingSeconds.coerceIn(0, 15)
    val isScanning = uiState.isSearchingStreams || isAddonRepoLoading
    val hasNoProviders = uiState.userError is UserError.NoSources
    val hasNoSources = bestServer == null && uiState.availableServers.isEmpty() && !isScanning
    val onlyCloudOrP2p = bestServer == null && uiState.availableServers.isNotEmpty() && !isScanning
    val showTimerBar = !uiState.isPrePlayAutoPlayPaused && !onlyCloudOrP2p && !hasNoProviders && !hasNoSources
    val statusText = when {
        hasNoProviders -> "No providers installed"
        hasNoSources -> "No direct streams"
        onlyCloudOrP2p -> "Manual pick · Cloud / P2P only"
        uiState.isPrePlayAutoPlayPaused -> "Auto-play paused"
        bestServer == null -> "Scanning sources · ${countdown}s"
        uiState.isPrePlayBestServerLocked -> "Ready · Starting in ${countdown}s"
        else -> "Best match · Starting in ${countdown}s"
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("tv_pre_play_best_match_card")
    ) {
        Text(
            text = statusText,
            style = AppTypography.labelMedium.copy(
                fontSize = 12.5.sp, fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp, fontFeatureSettings = "tnum"
            ),
            color = Color.White.copy(alpha = 0.62f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (showTimerBar) {
            TvPrePlayCountdownBar(countdown = countdown)
        }
        if (bestServer != null) {
            Text(
                text = cleanReleaseTitle(bestServer.serverName).ifBlank { bestServer.serverName },
                style = AppTypography.titleSmall.copy(fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            TvPrePlayBestMatchButtons(
                bestServer = bestServer,
                isPauseVisible = showTimerBar,
                focusMesh = focusMesh,
                downTargetFocusRequester = downTargetFocusRequester,
                onPlayNow = onPlayNow,
                onPauseTimer = onPauseTimer
            )
        } else {
            TvPrePlayScanningFallback(
                hasNoProviders = hasNoProviders,
                hasNoSources = hasNoSources,
                onlyCloudOrP2p = onlyCloudOrP2p,
                showTimerBar = showTimerBar,
                focusMesh = focusMesh,
                downTargetFocusRequester = downTargetFocusRequester,
                onPauseTimer = onPauseTimer
            )
        }
    }
}

@Composable
private fun TvPrePlayCountdownBar(countdown: Int) {
    val progress by animateFloatAsState(
        targetValue = countdown / 15f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "prePlayAutoProgress"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.88f))
        )
    }
}

@Composable
private fun TvPrePlayBestMatchButtons(
    bestServer: ServerSourceOption,
    isPauseVisible: Boolean,
    focusMesh: TvPrePlayFocusMesh,
    downTargetFocusRequester: FocusRequester,
    onPlayNow: (ServerSourceOption) -> Unit,
    onPauseTimer: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
    ) {
        TvCinemaActionPill(
            label = "Play Now",
            icon = LucideIcons.Play,
            isPrimary = true,
            onClick = { onPlayNow(bestServer) },
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusMesh.playNow)
                .focusProperties {
                    left = FocusRequester.Cancel
                    up = focusMesh.repoBar
                    right = if (isPauseVisible) focusMesh.pause else focusMesh.filterStrip
                    down = downTargetFocusRequester
                }
                .testTag("tv_pre_play_play_now_button")
        )
        if (isPauseVisible) {
            TvCinemaActionPill(
                label = "Pause",
                icon = null,
                isPrimary = false,
                onClick = onPauseTimer,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusMesh.pause)
                    .focusProperties {
                        left = focusMesh.playNow
                        up = focusMesh.repoBar
                        right = focusMesh.filterStrip
                        down = downTargetFocusRequester
                    }
                    .testTag("tv_pre_play_skip_timer_button")
            )
        }
    }
}

@Composable
private fun TvPrePlayScanningFallback(
    hasNoProviders: Boolean,
    hasNoSources: Boolean,
    onlyCloudOrP2p: Boolean,
    showTimerBar: Boolean,
    focusMesh: TvPrePlayFocusMesh,
    downTargetFocusRequester: FocusRequester,
    onPauseTimer: () -> Unit
) {
    val helper = when {
        hasNoProviders -> "Install a plugin repository or Stremio addon in Settings."
        hasNoSources -> "No playable streams were found across installed repositories."
        onlyCloudOrP2p -> "Auto-play skips Cloud & P2P streams. Choose any source on the right."
        else -> "Checking installed repositories for fast direct streams…"
    }
    Text(
        text = helper,
        style = AppTypography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
        color = Color.White.copy(alpha = 0.62f),
        maxLines = 3
    )
    if (showTimerBar) {
        TvCinemaActionPill(
            label = "Pause Timer",
            icon = null,
            isPrimary = false,
            onClick = onPauseTimer,
            modifier = Modifier
                .padding(top = 2.dp)
                .focusRequester(focusMesh.pause)
                .focusProperties {
                    left = FocusRequester.Cancel
                    up = focusMesh.repoBar
                    right = focusMesh.filterStrip
                    down = downTargetFocusRequester
                }
                .testTag("tv_pre_play_cancel_timer_button")
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvPrePlayRepositoryBar(
    tabs: List<TvRepositoryTabItem>,
    selectedKey: String,
    barFocusRequester: FocusRequester,
    leftZoneFocusRequester: FocusRequester?,
    filterStripFocusRequester: FocusRequester,
    repoCenters: MutableMap<String, Float>,
    repoRequesters: MutableMap<String, FocusRequester>,
    filterCenters: Map<Int, Float>,
    filterRequesters: Map<Int, FocusRequester>,
    onSelectRepository: (String) -> Unit,
    onBrowseInteraction: () -> Unit
) {
    val listState = rememberLazyListState()
    val defaultTabFocusRequester = remember { FocusRequester() }
    val trackShape = remember { RoundedCornerShape(12.dp) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(trackShape)
            .background(Color.White.copy(alpha = 0.05f), trackShape)
            .border(0.5.dp, Color.White.copy(alpha = 0.09f), trackShape)
            .padding(4.dp)
    ) {
        LazyRow(
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithCache {
                    val fadePx = 20.dp.toPx()
                    val leftMask = Brush.horizontalGradient(
                        0f to Color.Transparent,
                        1f to Color.Black,
                        startX = 0f,
                        endX = fadePx
                    )
                    val rightMask = Brush.horizontalGradient(
                        0f to Color.Black,
                        1f to Color.Transparent,
                        startX = (size.width - fadePx).coerceAtLeast(0f),
                        endX = size.width
                    )
                    onDrawWithContent {
                        drawContent()
                        if (listState.canScrollBackward && size.width > fadePx * 2) {
                            drawRect(brush = leftMask, blendMode = BlendMode.DstIn)
                        }
                        if (listState.canScrollForward && size.width > fadePx * 2) {
                            drawRect(brush = rightMask, blendMode = BlendMode.DstIn)
                        }
                    }
                }
                .focusRequester(barFocusRequester)
                .focusRestorer(onRestoreFailed = { defaultTabFocusRequester })
                .focusGroup()
                .testTag("tv_pre_play_repository_bar")
        ) {
            itemsIndexed(tabs, key = { _, item -> item.key }) { index, tab ->
                val pillReq = if (index == 0) {
                    defaultTabFocusRequester.also { repoRequesters[tab.key] = it }
                } else {
                    repoRequesters.getOrPut(tab.key) { FocusRequester() }
                }
                TvPrePlayRepositoryPill(
                    tab = tab,
                    isSelected = tab.key == selectedKey,
                    leftZoneFocusRequester = if (index == 0) leftZoneFocusRequester else null,
                    downFocusRequesterProvider = {
                        resolveEuclideanNearestRequester(repoCenters[tab.key], filterCenters, filterRequesters, filterStripFocusRequester)
                    },
                    onCenterMeasured = { cx -> repoCenters[tab.key] = cx },
                    onFocused = onBrowseInteraction,
                    onClick = { onSelectRepository(tab.key) },
                    modifier = Modifier.focusRequester(pillReq)
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvPrePlayRepositoryPill(
    tab: TvRepositoryTabItem,
    isSelected: Boolean,
    leftZoneFocusRequester: FocusRequester?,
    downFocusRequesterProvider: () -> FocusRequester,
    onCenterMeasured: (Float) -> Unit,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val segmentShape = remember { RoundedCornerShape(8.dp) }
    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isSelected -> Color.White.copy(alpha = 0.14f)
            else -> Color.Transparent
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvRepoTabBg"
    )
    val inkColor by animateColorAsState(
        targetValue = when {
            isFocused -> TvFocusInk
            isSelected -> Color.White
            else -> Color.White.copy(alpha = 0.66f)
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(100),
        label = "tvRepoTabInk"
    )
    val countColor = when {
        isFocused -> TvFocusMutedInk
        isSelected -> Color.White.copy(alpha = 0.72f)
        else -> Color.White.copy(alpha = 0.42f)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
            .height(34.dp)
            .onGloballyPositioned { coords -> onCenterMeasured(coords.positionInRoot().x + coords.size.width / 2f) }
            .clip(segmentShape)
            .background(bgColor, segmentShape)
            .focusProperties {
                up = FocusRequester.Cancel
                down = downFocusRequesterProvider()
                if (leftZoneFocusRequester != null) left = leftZoneFocusRequester
            }
            .tvClickable(
                shape = segmentShape,
                focusedScale = 1.02f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { focused -> isFocused = focused; if (focused) onFocused() },
                onClick = onClick
            )
            .padding(horizontal = 14.dp)
            .testTag("tv_repo_tab_${tab.displayName}")
    ) {
        Text(
            text = tab.displayName,
            style = AppTypography.labelLarge.copy(fontSize = 13.sp, fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium),
            color = inkColor, maxLines = 1, softWrap = false
        )
        if (tab.isLoading) BufferingSpinnerArc(modifier = Modifier.size(12.dp))
        Text(
            text = tab.streamCount.toString(),
            style = AppTypography.labelSmall.copy(fontSize = 11.5.sp, fontFeatureSettings = "tnum"),
            color = countColor, maxLines = 1
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvPrePlayFilterStrip(
    criteria: TvPrePlayFilterCriteria,
    matchingCount: Int,
    focusMesh: TvPrePlayFocusMesh,
    leftZoneFocusRequester: FocusRequester?,
    downZoneFocusRequester: FocusRequester?,
    repoKeysOrder: List<String>,
    repoCenters: Map<String, Float>,
    repoRequesters: Map<String, FocusRequester>,
    filterCenters: MutableMap<Int, Float>,
    filterRequesters: MutableMap<Int, FocusRequester>,
    onSelectQuality: (TvPrePlayQualityTab) -> Unit,
    onOpenAudioPicker: () -> Unit,
    onOpenSortPicker: () -> Unit,
    onBrowseInteraction: () -> Unit
) {
    val defaultFilterFocusRequester = remember { FocusRequester() }
    val qualityTrackShape = remember { RoundedCornerShape(10.dp) }
    val audioIdx = TvPrePlayQualityTab.entries.size
    val sortIdx = audioIdx + 1

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .focusRequester(focusMesh.filterStrip)
            .focusRestorer(onRestoreFailed = { defaultFilterFocusRequester })
            .focusGroup()
            .testTag("tv_pre_play_filter_strip")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .clip(qualityTrackShape)
                .background(Color.White.copy(alpha = 0.04f), qualityTrackShape)
                .border(0.5.dp, Color.White.copy(alpha = 0.08f), qualityTrackShape)
                .padding(3.dp)
        ) {
            TvPrePlayQualityTab.entries.forEachIndexed { index, tab ->
                val req = if (index == 0) defaultFilterFocusRequester else filterRequesters.getOrPut(index) { FocusRequester() }
                filterRequesters[index] = req
                val tag = if (tab == TvPrePlayQualityTab.ALL) "tv_quality_tab_All" else "tv_quality_tab_${tab.label}"
                TvPrePlayCompactFilterPill(
                    label = tab.label,
                    icon = null,
                    isSelected = tab == criteria.qualityTab,
                    isSegmented = true,
                    leftFocusRequester = if (index == 0) leftZoneFocusRequester else null,
                    upFocusRequesterProvider = {
                        resolveEuclideanNearestRepoRequester(filterCenters[index], repoKeysOrder, repoCenters, repoRequesters, focusMesh.repoBar)
                    },
                    downFocusRequester = downZoneFocusRequester,
                    onCenterMeasured = { cx -> filterCenters[index] = cx },
                    onFocused = onBrowseInteraction,
                    onClick = { onSelectQuality(tab) },
                    modifier = Modifier.focusRequester(req).testTag(tag)
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        filterRequesters[audioIdx] = focusMesh.audioButton
        TvPrePlayCompactFilterPill(
            label = if (criteria.audioFilter == TvPrePlayAudioFilter.ALL) "Audio" else criteria.audioFilter.label,
            icon = Icons.Rounded.GraphicEq,
            isSelected = criteria.audioFilter != TvPrePlayAudioFilter.ALL,
            isSegmented = false,
            leftFocusRequester = null,
            upFocusRequesterProvider = {
                resolveEuclideanNearestRepoRequester(filterCenters[audioIdx], repoKeysOrder, repoCenters, repoRequesters, focusMesh.repoBar)
            },
            downFocusRequester = downZoneFocusRequester,
            onCenterMeasured = { cx -> filterCenters[audioIdx] = cx },
            onFocused = onBrowseInteraction,
            onClick = onOpenAudioPicker,
            modifier = Modifier.focusRequester(focusMesh.audioButton).testTag("tv_pre_play_audio_filter_pill")
        )
        filterRequesters[sortIdx] = focusMesh.sortButton
        TvPrePlayCompactFilterPill(
            label = if (criteria.sortOption == SourceSortOption.BEST_MATCH) "Sort" else criteria.sortOption.label,
            icon = Icons.Rounded.Sort,
            isSelected = criteria.sortOption != SourceSortOption.BEST_MATCH,
            isSegmented = false,
            leftFocusRequester = null,
            upFocusRequesterProvider = {
                resolveEuclideanNearestRepoRequester(filterCenters[sortIdx], repoKeysOrder, repoCenters, repoRequesters, focusMesh.repoBar)
            },
            downFocusRequester = downZoneFocusRequester,
            onCenterMeasured = { cx -> filterCenters[sortIdx] = cx },
            onFocused = onBrowseInteraction,
            onClick = onOpenSortPicker,
            modifier = Modifier
                .focusRequester(focusMesh.sortButton)
                .focusProperties { right = FocusRequester.Cancel }
                .testTag("tv_pre_play_sort_filter_pill")
        )
    }
}

@Composable
private fun TvPrePlayCompactFilterPill(
    label: String,
    icon: ImageVector?,
    isSelected: Boolean,
    isSegmented: Boolean,
    leftFocusRequester: FocusRequester?,
    upFocusRequesterProvider: () -> FocusRequester,
    downFocusRequester: FocusRequester?,
    onCenterMeasured: (Float) -> Unit,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = remember(isSegmented) { RoundedCornerShape(if (isSegmented) 7.dp else 8.dp) }

    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isSelected -> Color.White.copy(alpha = 0.14f)
            isSegmented -> Color.Transparent
            else -> Color.White.copy(alpha = 0.05f)
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvCompactFilterBg"
    )
    val inkColor by animateColorAsState(
        targetValue = when {
            isFocused -> TvFocusInk
            isSelected -> Color.White
            else -> Color.White.copy(alpha = 0.66f)
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(100),
        label = "tvCompactFilterInk"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .height(if (isSegmented) 30.dp else 34.dp)
            .onGloballyPositioned { coords -> onCenterMeasured(coords.positionInRoot().x + coords.size.width / 2f) }
            .clip(shape)
            .background(bgColor, shape)
            .then(
                if (!isSegmented && !isFocused) {
                    Modifier.border(
                        width = 0.5.dp,
                        color = Color.White.copy(alpha = if (isSelected) 0.22f else 0.09f),
                        shape = shape
                    )
                } else Modifier
            )
            .focusProperties {
                up = upFocusRequesterProvider()
                if (leftFocusRequester != null) left = leftFocusRequester
                if (downFocusRequester != null) down = downFocusRequester
            }
            .tvClickable(
                shape = shape,
                focusedScale = 1.02f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { focused -> isFocused = focused; if (focused) onFocused() },
                onClick = onClick
            )
            .padding(horizontal = 12.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = inkColor, modifier = Modifier.size(13.dp))
        }
        Text(
            text = label,
            style = AppTypography.labelMedium.copy(
                fontSize = 12.5.sp,
                fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = inkColor, maxLines = 1, softWrap = false
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun TvPrePlaySourceList(
    filteredServers: List<ServerSourceOption>,
    allServersCount: Int,
    addonGroups: List<AddonStreamGroup>,
    installedScrapers: List<PluginScraper>,
    fallbackProviderName: String,
    bestServerId: String?,
    isSearching: Boolean,
    userError: UserError?,
    listFocusRequester: FocusRequester,
    emptyActionFocusRequester: FocusRequester,
    leftZoneFocusRequester: FocusRequester?,
    upZoneFocusRequester: FocusRequester,
    onSelectServer: (ServerSourceOption) -> Unit,
    onBrowseInteraction: () -> Unit,
    onResetFilters: () -> Unit,
    onRetrySearch: () -> Unit,
    onNavigateToPluginManager: (() -> Unit)?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val bringIntoViewSpec = rememberTvCleanListBringIntoViewSpec(topClearancePx = with(density) { 22.dp.toPx() })
    val listState = rememberLazyListState()

    if (filteredServers.isEmpty()) {
        TvPrePlayEmptyState(
            allServersCount = allServersCount,
            isSearching = isSearching,
            userError = userError,
            emptyActionFocusRequester = emptyActionFocusRequester,
            leftZoneFocusRequester = leftZoneFocusRequester,
            upZoneFocusRequester = upZoneFocusRequester,
            onResetFilters = onResetFilters,
            onRetrySearch = onRetrySearch,
            onNavigateToPluginManager = onNavigateToPluginManager,
            onBack = onBack,
            modifier = modifier
        )
        return
    }

    val defaultSourceFocusRequester = remember { FocusRequester() }
    CompositionLocalProvider(LocalBringIntoViewSpec provides bringIntoViewSpec) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            modifier = modifier
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithCache {
                    val fadePx = 16.dp.toPx()
                    val topMask = Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to Color.Black,
                        startY = 0f,
                        endY = fadePx
                    )
                    val bottomMask = Brush.verticalGradient(
                        0f to Color.Black,
                        1f to Color.Transparent,
                        startY = (size.height - fadePx).coerceAtLeast(0f),
                        endY = size.height
                    )
                    onDrawWithContent {
                        drawContent()
                        if (listState.canScrollBackward && size.height > fadePx * 2) {
                            drawRect(brush = topMask, blendMode = BlendMode.DstIn)
                        }
                        if (listState.canScrollForward && size.height > fadePx * 2) {
                            drawRect(brush = bottomMask, blendMode = BlendMode.DstIn)
                        }
                    }
                }
                .focusRequester(listFocusRequester)
                .focusRestorer(onRestoreFailed = { defaultSourceFocusRequester })
                .focusGroup()
                .testTag("tv_pre_play_source_list")
        ) {
            itemsIndexed(
                items = filteredServers,
                key = { _, server ->
                    "${server.id}_${server.streamSource.addonId.orEmpty()}_${server.streamSource.infoHash.orEmpty()}_${server.streamSource.fileIdx ?: -1}_${server.streamSource.url.hashCode()}"
                }
            ) { index, server ->
                val resolvedRepo = remember(server.id, addonGroups, installedScrapers) {
                    resolveTvServerRepository(server, addonGroups, installedScrapers, fallbackProviderName)
                }
                TvPrePlaySourceRow(
                    server = server,
                    resolvedRepo = resolvedRepo,
                    isBestCandidate = server.id == bestServerId,
                    showDivider = index < filteredServers.lastIndex,
                    isLastRow = index == filteredServers.lastIndex,
                    leftZoneFocusRequester = leftZoneFocusRequester,
                    upZoneFocusRequester = if (index == 0 || index == listState.firstVisibleItemIndex) upZoneFocusRequester else null,
                    onFocused = onBrowseInteraction,
                    onClick = { onSelectServer(server) },
                    modifier = if (index == 0) Modifier.focusRequester(defaultSourceFocusRequester) else Modifier
                )
            }
        }
    }
}

@Composable
private fun TvPrePlaySourceRow(
    server: ServerSourceOption,
    resolvedRepo: TvResolvedRepository,
    isBestCandidate: Boolean,
    showDivider: Boolean,
    isLastRow: Boolean = false,
    leftZoneFocusRequester: FocusRequester?,
    upZoneFocusRequester: FocusRequester?,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val rowShape = remember { RoundedCornerShape(12.dp) }
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.Transparent,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvSourceRowBg"
    )
    val primaryColor = if (isFocused) TvFocusInk else TextPrimary
    val secondaryColor = if (isFocused) TvFocusMutedInk else Color.White.copy(alpha = 0.56f)
    val metaLine = remember(server, resolvedRepo) { formatTvServerMetadataLine(server, resolvedRepo) }
    val pingText = server.latencyMs?.takeIf { it > 0 }?.let { "${it} ms" }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(rowShape)
                .background(bgColor, rowShape)
                .focusProperties {
                    if (leftZoneFocusRequester != null) left = leftZoneFocusRequester
                    if (upZoneFocusRequester != null) up = upZoneFocusRequester
                    right = FocusRequester.Cancel
                    if (isLastRow) down = FocusRequester.Cancel
                }
                .tvClickable(
                    shape = rowShape,
                    focusedScale = 1.01f,
                    pressScale = 0.985f,
                    unfocusedBorderWidth = 0.dp,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderWidth = 0.dp,
                    focusedBorderColor = Color.Transparent,
                    focusedElevation = 0.dp,
                    onFocusChange = { focused -> isFocused = focused; if (focused) onFocused() },
                    onClick = onClick
                )
                .padding(horizontal = 14.dp, vertical = 13.dp)
                .testTag("tv_source_row_${server.id}")
        ) {
            TvPrePlaySourceResolutionBadge(server, primaryColor, secondaryColor)
            TvPrePlaySourceTitleBlock(server, metaLine, isBestCandidate, isFocused, primaryColor, secondaryColor, Modifier.weight(1f))
            if (pingText != null) {
                Text(
                    text = pingText,
                    style = AppTypography.labelMedium.copy(fontSize = 12.sp, fontFeatureSettings = "tnum"),
                    color = secondaryColor,
                    maxLines = 1
                )
            }
        }
        if (showDivider && !isFocused) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(0.5.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            )
        }
    }
}

@Composable
private fun TvPrePlaySourceResolutionBadge(
    server: ServerSourceOption,
    primaryColor: Color,
    secondaryColor: Color
) {
    Column(
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.width(64.dp)
    ) {
        Text(
            text = formatResolutionBadge(server) ?: "Auto",
            style = AppTypography.labelLarge.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
            color = primaryColor,
            maxLines = 1
        )
        Text(
            text = resolveServerTransportBadge(server),
            style = AppTypography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
            color = secondaryColor,
            maxLines = 1
        )
    }
}

@Composable
private fun TvPrePlaySourceTitleBlock(
    server: ServerSourceOption,
    metaLine: String,
    isBestCandidate: Boolean,
    isFocused: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    val badgeShape = remember { RoundedCornerShape(6.dp) }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = cleanReleaseTitle(server.serverName).ifBlank { server.serverName },
                style = AppTypography.titleSmall.copy(fontSize = 14.5.sp, fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium),
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (isBestCandidate) {
                Text(
                    text = "Best",
                    style = AppTypography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
                    color = if (isFocused) Color.White else Color.White.copy(alpha = 0.92f),
                    modifier = Modifier
                        .clip(badgeShape)
                        .background(if (isFocused) TvFocusInk else Color.White.copy(alpha = 0.14f), badgeShape)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        Text(
            text = metaLine,
            style = AppTypography.labelSmall.copy(fontSize = 12.sp, fontFeatureSettings = "tnum"),
            color = secondaryColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvPrePlayEmptyState(
    allServersCount: Int,
    isSearching: Boolean,
    userError: UserError?,
    emptyActionFocusRequester: FocusRequester,
    leftZoneFocusRequester: FocusRequester?,
    upZoneFocusRequester: FocusRequester,
    onResetFilters: () -> Unit,
    onRetrySearch: () -> Unit,
    onNavigateToPluginManager: (() -> Unit)?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasActiveFilterMismatch = allServersCount > 0
    val isNoProviders = userError is UserError.NoSources

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 28.dp)
            .testTag("tv_pre_play_empty_state")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (isSearching && !hasActiveFilterMismatch) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BufferingSpinnerArc(modifier = Modifier.size(18.dp))
                    Text(text = "Finding streams across installed repositories…", style = AppTypography.titleSmall, color = TextPrimary)
                }
            } else {
                Text(
                    text = when {
                        hasActiveFilterMismatch -> "No sources match these filters"
                        isNoProviders -> "No stream repositories installed"
                        else -> "No streams found"
                    },
                    style = AppTypography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    color = TextPrimary
                )
                Text(
                    text = when {
                        hasActiveFilterMismatch -> "Switch repository or clear quality/audio filters to see all $allServersCount sources."
                        isNoProviders -> "Install a plugin repository or Stremio addon in Settings."
                        else -> "Retry scanning repositories or pick another title."
                    },
                    style = AppTypography.bodyMedium.copy(fontSize = 13.sp),
                    color = Color.White.copy(alpha = 0.60f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                    val primaryLabel = when {
                        hasActiveFilterMismatch -> "Reset Filters"
                        isNoProviders && onNavigateToPluginManager != null -> "Open Plugins"
                        else -> "Retry Scan"
                    }
                    val primaryIcon = if (isNoProviders && !hasActiveFilterMismatch && onNavigateToPluginManager != null) Icons.Rounded.Settings else Icons.Rounded.Refresh
                    val primaryClick = when {
                        hasActiveFilterMismatch -> onResetFilters
                        isNoProviders && onNavigateToPluginManager != null -> onNavigateToPluginManager
                        else -> onRetrySearch
                    }
                    TvCinemaActionPill(
                        label = primaryLabel,
                        icon = primaryIcon,
                        isPrimary = true,
                        onClick = primaryClick,
                        modifier = Modifier
                            .focusRequester(emptyActionFocusRequester)
                            .focusProperties {
                                if (leftZoneFocusRequester != null) left = leftZoneFocusRequester
                                up = upZoneFocusRequester
                            }
                    )
                    TvCinemaActionPill(
                        label = "Exit",
                        icon = null,
                        isPrimary = false,
                        onClick = onBack,
                        modifier = Modifier.focusProperties { up = upZoneFocusRequester }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun <T> TvPrePlayPickerDialog(
    title: String,
    options: List<T>,
    selectedOption: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvPrePlayPickerMood")
    val dialogShape = remember { RoundedCornerShape(22.dp) }
    val firstFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(60L)
        runCatching { firstFocusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ApplyDialogWindowBlur()
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.68f))
        ) {
            Column(
                modifier = Modifier
                    .width(380.dp)
                    .heroMoodGlassSurface(shape = dialogShape, moodColor = moodColor, isAmoled = isAmoled, solidAlpha = 0.94f)
                    .border(1.dp, Color.White.copy(alpha = 0.18f), dialogShape)
                    .padding(horizontal = 22.dp, vertical = 20.dp)
                    .focusGroup()
            ) {
                Text(
                    text = title,
                    style = AppTypography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium),
                    color = TextPrimary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(TvHairline))
                Spacer(modifier = Modifier.height(6.dp))
                options.forEachIndexed { index, option ->
                    val isSelected = option == selectedOption
                    TvDrawerOptionRow(
                        title = optionLabel(option),
                        subtitle = null,
                        isSelected = isSelected,
                        showDivider = index < options.lastIndex,
                        onClick = { onSelect(option) },
                        modifier = Modifier
                            .then(if (isSelected) Modifier.focusRequester(firstFocusRequester) else Modifier)
                            .focusProperties {
                                left = FocusRequester.Cancel
                                right = FocusRequester.Cancel
                                if (index == 0) up = FocusRequester.Cancel
                                if (index == options.lastIndex) down = FocusRequester.Cancel
                            }
                    )
                }
            }
        }
    }
}

/**
 * Surface 2: Two-Tier TV Buffering Overlay.
 * Tier 1: Rich Cinema Startup Slate (Poster + ClearLogo + Official IMDb Mark + Metadata + Synopsis + Sweep Bar).
 * Tier 2: Minimal dark obsidian mid-playback capsule.
 */
@Composable
fun TvPlayerBufferingOverlay(
    uiState: PlayerUiState,
    hasActiveError: Boolean,
    onSwitchSource: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shouldShow = !uiState.isPrePlaySourceSelectionActive &&
        !hasActiveError &&
        (uiState.isLoading || uiState.isBuffering)

    if (!shouldShow) return

    val isStartup = !uiState.hasRenderedFirstFrame
    val delayMs = if (isStartup) 4000L else 5000L
    var showSwitchSource by remember(isStartup, uiState.selectedServer?.id) { mutableStateOf(false) }

    LaunchedEffect(isStartup, uiState.selectedServer?.id, shouldShow) {
        showSwitchSource = false
        delay(delayMs)
        showSwitchSource = true
    }

    if (isStartup) {
        TvBufferingTierOneScreen(
            uiState = uiState,
            showSwitchSource = showSwitchSource,
            onSwitchSource = onSwitchSource,
            modifier = modifier
        )
    } else {
        TvBufferingTierTwoCapsule(
            uiState = uiState,
            showSwitchSource = showSwitchSource,
            onSwitchSource = onSwitchSource,
            modifier = modifier
        )
    }
}

@Composable
private fun TvBufferingTierOneScreen(
    uiState: PlayerUiState,
    showSwitchSource: Boolean,
    onSwitchSource: () -> Unit,
    modifier: Modifier = Modifier
) {
    val switchFocusRequester = remember { FocusRequester() }
    val backdropImage = uiState.backdropUrl?.takeIf { it.isNotBlank() } ?: uiState.posterUrl
    val posterImage = uiState.posterUrl?.takeIf { it.isNotBlank() } ?: uiState.backdropUrl

    LaunchedEffect(showSwitchSource) {
        if (showSwitchSource) {
            delay(60L)
            runCatching { switchFocusRequester.requestFocus() }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF060609))
            .testTag("tv_buffering_tier_1")
    ) {
        TvBufferingTierOneBackdrop(backdropImage = backdropImage)
        Row(
            horizontalArrangement = Arrangement.spacedBy(34.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .widthIn(max = 860.dp)
                .padding(horizontal = 48.dp)
        ) {
            if (!posterImage.isNullOrBlank()) {
                TvBufferingTierOnePoster(posterImage = posterImage, title = uiState.mediaTitle)
            }
            TvBufferingTierOneDetails(
                uiState = uiState,
                showSwitchSource = showSwitchSource,
                switchFocusRequester = switchFocusRequester,
                onSwitchSource = onSwitchSource,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TvBufferingTierOneBackdrop(backdropImage: String?) {
    if (!backdropImage.isNullOrBlank()) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current).data(backdropImage).crossfade(350).build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.34f }
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.72f),
                    0.46f to Color.Black.copy(alpha = 0.62f),
                    1.0f to Color.Black.copy(alpha = 0.94f)
                )
            )
    )
}

@Composable
private fun TvBufferingTierOnePoster(posterImage: String, title: String) {
    val posterShape = remember { RoundedCornerShape(14.dp) }
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current).data(posterImage).crossfade(300).build(),
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .width(156.dp)
            .height(234.dp)
            .clip(posterShape)
            .background(Color(0xFF14141A))
            .border(0.75.dp, Color.White.copy(alpha = 0.18f), posterShape)
            .testTag("tv_buffering_poster")
    )
}

@Composable
private fun TvBufferingTierOneDetails(
    uiState: PlayerUiState,
    showSwitchSource: Boolean,
    switchFocusRequester: FocusRequester,
    onSwitchSource: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusText = buildBufferingTelemetryLabel(uiState, isStartup = true)
    val epSubtitle = remember(uiState.seasonNumber, uiState.episodeNumber, uiState.episodeTitle) {
        buildEpisodeSubtitleLine(uiState)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier) {
        TvBufferingTitleOrLogo(logoUrl = uiState.logoUrl, mediaTitle = uiState.mediaTitle)
        if (epSubtitle.isNotBlank()) {
            Text(
                text = epSubtitle,
                style = AppTypography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TvImdbMetadataRow(
            rating = uiState.rating,
            rottenTomatoesRating = uiState.rottenTomatoesRating,
            releaseYear = uiState.releaseYear,
            contentRating = uiState.contentRating,
            runtimeLabel = uiState.runtimeLabel,
            genres = uiState.genres,
            showGenres = true,
            compact = false
        )
        uiState.synopsis?.trim()?.takeIf { it.isNotBlank() }?.let { synopsis ->
            Text(
                text = synopsis,
                style = AppTypography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp),
                color = Color.White.copy(alpha = 0.64f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        TvCinemaIndeterminateBar(modifier = Modifier.fillMaxWidth(0.82f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BufferingSpinnerArc(modifier = Modifier.size(16.dp))
            Text(
                text = statusText,
                style = AppTypography.labelMedium.copy(fontSize = 12.5.sp, fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showSwitchSource) {
            TvCinemaActionPill(
                label = "Switch Source",
                icon = Icons.Rounded.Refresh,
                isPrimary = true,
                onClick = onSwitchSource,
                modifier = Modifier.padding(top = 4.dp).focusRequester(switchFocusRequester).testTag("tv_buffering_switch_source_pill")
            )
        }
    }
}

@Composable
private fun TvBufferingTitleOrLogo(logoUrl: String?, mediaTitle: String) {
    if (!logoUrl.isNullOrBlank()) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(logoUrl).size(480, 140).transformations(TrimTransparentTransformation()).crossfade(250).build(),
            contentDescription = mediaTitle,
            contentScale = ContentScale.Fit,
            alignment = Alignment.CenterStart,
            modifier = Modifier.widthIn(max = 360.dp).heightIn(min = 34.dp, max = 68.dp)
        )
    } else {
        Text(
            text = mediaTitle.ifBlank { "Preparing Playback" },
            style = AppTypography.displayHero.copy(fontSize = 32.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold),
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvCinemaIndeterminateBar(modifier: Modifier = Modifier) {
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "tvBufferingSweep")
    val sweep by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tvBufferingSweepPos"
    )

    Canvas(
        modifier = modifier
            .height(2.5.dp)
            .clip(CircleShape)
    ) {
        val r = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = Color.White.copy(alpha = 0.14f),
            size = size,
            cornerRadius = r
        )
        val frac = if (reduceMotion) 0.45f else sweep
        val segW = size.width * 0.34f
        val startX = (frac * size.width).coerceIn(0f, size.width)
        val endX = ((frac * size.width) + segW).coerceIn(0f, size.width)
        if (endX > startX) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(startX, 0f),
                size = Size(endX - startX, size.height),
                cornerRadius = r
            )
        }
    }
}

@Composable
private fun TvBufferingTierTwoCapsule(
    uiState: PlayerUiState,
    showSwitchSource: Boolean,
    onSwitchSource: () -> Unit,
    modifier: Modifier = Modifier
) {
    val switchFocusRequester = remember { FocusRequester() }
    val statusText = buildBufferingTelemetryLabel(uiState, isStartup = false)

    LaunchedEffect(showSwitchSource) {
        if (showSwitchSource) {
            delay(60L)
            runCatching { switchFocusRequester.requestFocus() }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .testTag("tv_buffering_tier_2")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .clip(ShapeFull)
                    .background(Color(0xDC0A0A0E), ShapeFull)
                    .border(0.75.dp, Color.White.copy(alpha = 0.12f), ShapeFull)
                    .padding(horizontal = 20.dp, vertical = 11.dp)
            ) {
                BufferingSpinnerArc(modifier = Modifier.size(17.dp))
                Text(
                    text = statusText,
                    style = AppTypography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = TextPrimary,
                    maxLines = 1
                )
            }

            if (showSwitchSource) {
                TvCinemaActionPill(
                    label = "Switch Source",
                    icon = Icons.Rounded.Refresh,
                    isPrimary = true,
                    onClick = onSwitchSource,
                    modifier = Modifier
                        .focusRequester(switchFocusRequester)
                        .testTag("tv_rebuffer_switch_source_pill")
                )
            }
        }
    }
}

private fun buildBufferingTelemetryLabel(uiState: PlayerUiState, isStartup: Boolean): String {
    if (uiState.isP2pStream) {
        val phase = uiState.p2pPhaseLabel?.takeIf { it.isNotBlank() } ?: "Streaming P2P"
        val speed = if (uiState.p2pDownloadSpeed > 0L) formatP2pSpeed(uiState.p2pDownloadSpeed) else null
        val peers = "${uiState.p2pPeers} peers · ${uiState.p2pSeeds} seeds"
        return listOfNotNull(phase, speed, peers).joinToString(" · ")
    }
    val serverName = uiState.selectedServer?.let { cleanReleaseTitle(it.serverName) }?.takeIf { it.isNotBlank() }
    val res = uiState.selectedServer?.let { formatResolutionBadge(it) }
    val prefix = if (isStartup) "Connecting" else "Buffering"
    return listOfNotNull(prefix, serverName, res).joinToString(" · ")
}

/**
 * Surface 3: Pure minimal cinema TV Player HUD — zero glassmorphism, zero redundant Back button.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvPlayerHudOverlay(
    uiState: PlayerUiState,
    isTvSeries: Boolean,
    showRemainingTime: Boolean,
    onToggleRemainingTime: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenSettings: () -> Unit,
    onScrubStart: (Long) -> Unit,
    onScrubProgress: (Long) -> Unit,
    onScrubEnd: (Long) -> Unit,
    onInteraction: () -> Unit,
    playPauseFocusRequester: FocusRequester,
    scrubberFocusRequester: FocusRequester,
    bottomActionRowFocusRequester: FocusRequester = remember { FocusRequester() },
    panelFocusHandles: TvHudPanelFocusHandles = remember { TvHudPanelFocusHandles() },
    timelineProvider: () -> TvPlaybackTimeline = {
        TvPlaybackTimeline(
            currentPositionMs = uiState.currentPositionMs,
            bufferedPositionMs = uiState.bufferedPositionMs,
            durationMs = uiState.durationMs,
            isScrubbing = uiState.isScrubbing,
            scrubPositionMs = uiState.scrubPositionMs
        )
    },
    onScrubSettle: (Long) -> Unit = onScrubEnd,
    modifier: Modifier = Modifier
) {
    val visible = uiState.controlsVisible &&
        !uiState.isPrePlaySourceSelectionActive &&
        uiState.activeSidePanel != PlayerSidePanelType.EPISODES
    val reduceMotion = LocalReduceMotion.current
    val hasTimeline = !uiState.isLiveStream && uiState.durationMs > 0L

    Box(modifier = modifier.fillMaxSize()) {
        PlayerTopGradient(visible = visible, modifier = Modifier.align(Alignment.TopCenter))
        PlayerBottomGradient(visible = visible, modifier = Modifier.align(Alignment.BottomCenter))

        AnimatedVisibility(
            visible = visible,
            enter = if (reduceMotion) fadeIn(snap()) else fadeIn(tween(220, easing = PlayerTokens.EaseOut)) +
                slideInVertically(tween(220, easing = PlayerTokens.EaseOut)) { -it / 4 },
            exit = if (reduceMotion) fadeOut(snap()) else fadeOut(tween(160, easing = PlayerTokens.EaseIn)) +
                slideOutVertically(tween(160, easing = PlayerTokens.EaseIn)) { -it / 4 },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            TvPlayerTopHeaderBar(uiState = uiState, isTvSeries = isTvSeries)
        }

        AnimatedVisibility(
            visible = visible,
            enter = if (reduceMotion) fadeIn(snap()) else fadeIn(tween(240, easing = PlayerTokens.EaseOut)) +
                slideInVertically(tween(240, easing = PlayerTokens.EaseOut)) { it / 4 },
            exit = if (reduceMotion) fadeOut(snap()) else fadeOut(tween(160, easing = PlayerTokens.EaseIn)) +
                slideOutVertically(tween(160, easing = PlayerTokens.EaseIn)) { it / 4 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            TvPlayerBottomCinemaBar(
                uiState = uiState,
                isTvSeries = isTvSeries,
                showRemainingTime = showRemainingTime,
                hasTimeline = hasTimeline,
                playPauseFocusRequester = playPauseFocusRequester,
                scrubberFocusRequester = scrubberFocusRequester,
                bottomActionRowFocusRequester = bottomActionRowFocusRequester,
                panelFocusHandles = panelFocusHandles,
                timelineProvider = timelineProvider,
                onToggleRemainingTime = onToggleRemainingTime,
                onTogglePlayPause = onTogglePlayPause,
                onNextEpisode = onNextEpisode,
                onOpenAudio = onOpenAudio,
                onOpenSubtitles = onOpenSubtitles,
                onOpenSources = onOpenSources,
                onOpenEpisodes = onOpenEpisodes,
                onOpenSettings = onOpenSettings,
                onScrubStart = onScrubStart,
                onScrubProgress = onScrubProgress,
                onScrubSettle = onScrubSettle,
                onScrubEnd = onScrubEnd,
                onInteraction = onInteraction
            )
        }
    }
}

@Composable
private fun TvPlayerTopHeaderBar(
    uiState: PlayerUiState,
    isTvSeries: Boolean
) {
    val chipShape = remember { RoundedCornerShape(8.dp) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp, vertical = 28.dp)
            .testTag("tv_player_top_header")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
            Text(
                text = uiState.mediaTitle.ifBlank { "Now Playing" },
                style = AppTypography.titleLarge.copy(
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.3).sp,
                    shadow = TvHudTextShadow
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val metaParts = buildList {
                if (isTvSeries && uiState.seasonNumber != null && uiState.episodeNumber != null) {
                    add("S${uiState.seasonNumber} · E${uiState.episodeNumber}")
                }
                uiState.episodeTitle?.takeIf { it.isNotBlank() }?.let { add(it) }
                uiState.selectedServer?.let { server ->
                    add(cleanReleaseTitle(server.serverName).ifBlank { uiState.providerName })
                }
            }
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" · "),
                    style = AppTypography.labelMedium.copy(fontSize = 13.sp, fontFeatureSettings = "tnum", shadow = TvHudTextShadow),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        PlayerFormatBadges(formatInfo = uiState.mediaFormatInfo, visible = uiState.mediaFormatInfo.hasAnyBadge)
        val remainingSleep = uiState.sleepTimerRemainingSeconds
        if (remainingSleep != null && remainingSleep > 0) {
            val mins = (remainingSleep / 60).coerceAtLeast(1)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(chipShape)
                    .background(Color.White.copy(alpha = 0.14f), chipShape)
                    .border(0.5.dp, Color.White.copy(alpha = 0.20f), chipShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Timer, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                Text(text = "${mins}m", style = AppTypography.labelSmall.copy(fontFeatureSettings = "tnum"), color = Color.White)
            }
        }
    }
}

@Composable
private fun TvPlayerBottomCinemaBar(
    uiState: PlayerUiState,
    isTvSeries: Boolean,
    showRemainingTime: Boolean,
    hasTimeline: Boolean,
    playPauseFocusRequester: FocusRequester,
    scrubberFocusRequester: FocusRequester,
    bottomActionRowFocusRequester: FocusRequester,
    panelFocusHandles: TvHudPanelFocusHandles,
    timelineProvider: () -> TvPlaybackTimeline,
    onToggleRemainingTime: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenSettings: () -> Unit,
    onScrubStart: (Long) -> Unit,
    onScrubProgress: (Long) -> Unit,
    onScrubSettle: (Long) -> Unit,
    onScrubEnd: (Long) -> Unit,
    onInteraction: () -> Unit
) {
    val timecodeFocusRequester = remember { FocusRequester() }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp, vertical = 28.dp)
            .testTag("tv_player_bottom_hud")
    ) {
        TvPlayerLogoTimecodeHeaderRow(
            logoUrl = uiState.logoUrl,
            mediaTitle = uiState.mediaTitle,
            isLiveStream = uiState.isLiveStream,
            showRemainingTime = showRemainingTime,
            hasTimeline = hasTimeline,
            timecodeFocusRequester = timecodeFocusRequester,
            scrubberFocusRequester = scrubberFocusRequester,
            bottomActionRowFocusRequester = bottomActionRowFocusRequester,
            timelineProvider = timelineProvider,
            onInteraction = onInteraction,
            onToggleRemainingTime = onToggleRemainingTime
        )
        if (hasTimeline) {
            TvPlayerFocusableScrubber(
                timelineProvider = timelineProvider,
                focusRequester = scrubberFocusRequester,
                upFocusRequester = timecodeFocusRequester,
                downFocusRequester = bottomActionRowFocusRequester,
                onScrubStart = onScrubStart,
                onScrubProgress = onScrubProgress,
                onScrubSettle = onScrubSettle,
                onScrubEnd = onScrubEnd,
                onInteraction = onInteraction
            )
        }
        TvPlayerBottomActionRow(
            isPlaying = uiState.isPlaying,
            isLiveStream = uiState.isLiveStream,
            isTvSeries = isTvSeries,
            hasNextEpisode = uiState.hasNextEpisode,
            activeSidePanel = uiState.activeSidePanel,
            selectedServer = uiState.selectedServer,
            rowFocusRequester = bottomActionRowFocusRequester,
            playPauseFocusRequester = playPauseFocusRequester,
            timecodeFocusRequester = timecodeFocusRequester,
            upFocusRequester = if (hasTimeline) scrubberFocusRequester else null,
            panelFocusHandles = panelFocusHandles,
            onTogglePlayPause = { onInteraction(); onTogglePlayPause() },
            onNextEpisode = { onInteraction(); onNextEpisode() },
            onOpenAudio = { onInteraction(); onOpenAudio() },
            onOpenSubtitles = { onInteraction(); onOpenSubtitles() },
            onOpenSources = { onInteraction(); onOpenSources() },
            onOpenEpisodes = { onInteraction(); onOpenEpisodes() },
            onOpenSettings = { onInteraction(); onOpenSettings() },
            onInteraction = onInteraction
        )
    }
}

@Composable
private fun TvPlayerLogoTimecodeHeaderRow(
    logoUrl: String?,
    mediaTitle: String,
    isLiveStream: Boolean,
    showRemainingTime: Boolean,
    hasTimeline: Boolean,
    timecodeFocusRequester: FocusRequester,
    scrubberFocusRequester: FocusRequester,
    bottomActionRowFocusRequester: FocusRequester,
    timelineProvider: () -> TvPlaybackTimeline,
    onInteraction: () -> Unit,
    onToggleRemainingTime: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (!logoUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(logoUrl).size(320, 96).transformations(TrimTransparentTransformation()).crossfade(200).build(),
                contentDescription = mediaTitle,
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                modifier = Modifier.widthIn(max = 176.dp).height(26.dp)
            )
        } else {
            Spacer(modifier = Modifier.width(1.dp))
        }
        if (isLiveStream) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFEF4444)))
                Text(
                    text = "Live",
                    style = AppTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold, shadow = TvHudTextShadow),
                    color = Color.White
                )
            }
        } else {
            TvHudTimecodePill(
                showRemainingTime = showRemainingTime,
                timelineProvider = timelineProvider,
                focusRequester = timecodeFocusRequester,
                downFocusRequester = if (hasTimeline) scrubberFocusRequester else bottomActionRowFocusRequester,
                onFocusChange = { if (it) onInteraction() },
                onClick = { onInteraction(); onToggleRemainingTime() }
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvHudTimecodePill(
    showRemainingTime: Boolean,
    timelineProvider: () -> TvPlaybackTimeline,
    focusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val timeline = timelineProvider()
    val effectivePos = if (timeline.isScrubbing) timeline.scrubPositionMs else timeline.currentPositionMs
    val forceHours = timeline.durationMs >= 3_600_000L
    val totalStr = formatTimecode(timeline.durationMs, forceHours = forceHours)
    val labelText = if (showRemainingTime && timeline.durationMs > 0L) {
        "-${formatTimecode((timeline.durationMs - effectivePos).coerceAtLeast(0L), forceHours = forceHours)}"
    } else {
        "${formatTimecode(effectivePos, forceHours = forceHours)} / $totalStr"
    }
    var isFocused by remember { mutableStateOf(false) }
    val pillShape = remember { RoundedCornerShape(8.dp) }

    Text(
        text = labelText,
        style = AppTypography.timeLabel.copy(
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
            shadow = if (isFocused) null else TvHudTextShadow
        ),
        color = if (isFocused) TvFocusInk else Color.White.copy(alpha = 0.88f),
        modifier = Modifier
            .testTag("tv_hud_timecode_pill")
            .focusRequester(focusRequester)
            .clip(pillShape)
            .background(if (isFocused) Color.White else Color.Transparent, pillShape)
            .focusProperties {
                up = FocusRequester.Cancel
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
                down = downFocusRequester
            }
            .tvClickable(
                shape = pillShape,
                focusedScale = 1.03f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it; onFocusChange(it) },
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvPlayerFocusableScrubber(
    timelineProvider: () -> TvPlaybackTimeline,
    focusRequester: FocusRequester,
    upFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onScrubStart: (Long) -> Unit,
    onScrubProgress: (Long) -> Unit,
    onScrubSettle: (Long) -> Unit,
    onScrubEnd: (Long) -> Unit,
    onInteraction: () -> Unit
) {
    val timeline = timelineProvider()
    var isFocused by remember { mutableStateOf(false) }
    val safeDuration = timeline.durationMs.coerceAtLeast(1L)
    val displayPos = if (timeline.isScrubbing) timeline.scrubPositionMs else timeline.currentPositionMs
    val progressFraction = (displayPos.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val bufferedFraction = (timeline.bufferedPositionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    LaunchedEffect(isFocused) {
        if (!isFocused && timeline.isScrubbing) {
            onScrubEnd(timeline.scrubPositionMs)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .focusRequester(focusRequester)
            .focusProperties { up = upFocusRequester; down = downFocusRequester }
            .onFocusChanged { focused ->
                isFocused = focused.isFocused
                if (focused.isFocused) onInteraction()
            }
            .onKeyEvent { event ->
                handleTvScrubberKeyEvent(
                    event = event,
                    timelineProvider = timelineProvider,
                    safeDuration = safeDuration,
                    onScrubStart = onScrubStart,
                    onScrubProgress = onScrubProgress,
                    onScrubSettle = onScrubSettle,
                    onScrubEnd = onScrubEnd,
                    onInteraction = onInteraction
                )
            }
            .focusable()
            .testTag("tv_player_scrubber")
    ) {
        TvScrubberTrackCanvas(
            isFocused = isFocused,
            isScrubbing = timeline.isScrubbing,
            progressFraction = progressFraction,
            bufferedFraction = bufferedFraction
        )
        if (isFocused || timeline.isScrubbing) {
            TvScrubberSeekTooltip(
                displayPos = displayPos,
                currentPositionMs = timeline.currentPositionMs,
                safeDuration = safeDuration,
                isScrubbing = timeline.isScrubbing,
                progressFraction = progressFraction,
                modifier = Modifier.align(BiasAlignment((progressFraction * 2f - 1f).coerceIn(-0.88f, 0.88f), -1.0f))
            )
        }
    }
}

private fun handleTvScrubberKeyEvent(
    event: androidx.compose.ui.input.key.KeyEvent,
    timelineProvider: () -> TvPlaybackTimeline,
    safeDuration: Long,
    onScrubStart: (Long) -> Unit,
    onScrubProgress: (Long) -> Unit,
    onScrubSettle: (Long) -> Unit,
    onScrubEnd: (Long) -> Unit,
    onInteraction: () -> Unit
): Boolean {
    val isLeft = event.key == Key.DirectionLeft || event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT
    val isRight = event.key == Key.DirectionRight || event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_RIGHT
    val isCenter = event.key == Key.DirectionCenter || event.key == Key.Enter ||
        event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
        event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_ENTER
    val timeline = timelineProvider()

    if (event.type == KeyEventType.KeyDown && (isLeft || isRight)) {
        val baseStep = if (safeDuration >= 600_000L) 10_000L else (safeDuration / 60L).coerceIn(5_000L, 10_000L)
        val step = when {
            event.nativeKeyEvent.repeatCount >= 12 -> (baseStep * 6L).coerceAtMost(60_000L)
            event.nativeKeyEvent.repeatCount >= 5 -> (baseStep * 3L).coerceAtMost(30_000L)
            else -> baseStep
        }
        val delta = step * if (isLeft) -1L else 1L
        if (!timeline.isScrubbing) onScrubStart(timeline.currentPositionMs)
        val anchor = if (timeline.isScrubbing) timeline.scrubPositionMs else timeline.currentPositionMs
        onScrubProgress((anchor + delta).coerceIn(0L, safeDuration))
        onInteraction()
        return true
    }
    if (event.type == KeyEventType.KeyUp && (isLeft || isRight) && timeline.isScrubbing) {
        onScrubSettle(timeline.scrubPositionMs)
        onInteraction()
        return true
    }
    if (event.type == KeyEventType.KeyDown && isCenter && timeline.isScrubbing) {
        onScrubEnd(timeline.scrubPositionMs)
        onInteraction()
        return true
    }
    return false
}

@Composable
private fun TvScrubberTrackCanvas(
    isFocused: Boolean,
    isScrubbing: Boolean,
    progressFraction: Float,
    bufferedFraction: Float
) {
    val trackHeight by animateDpAsState(
        targetValue = if (isFocused || isScrubbing) 6.dp else 3.5.dp,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f),
        label = "tvScrubberHeight"
    )
    val thumbRadius by animateDpAsState(
        targetValue = if (isFocused || isScrubbing) 7.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
        label = "tvScrubberThumb"
    )

    Canvas(modifier = Modifier.fillMaxWidth().height(18.dp)) {
        val barH = trackHeight.toPx()
        val yCenter = size.height / 2f
        val yTop = yCenter - (barH / 2f)
        val corner = CornerRadius(barH / 2f, barH / 2f)

        drawRoundRect(
            color = Color.White.copy(alpha = if (isFocused) 0.28f else 0.20f),
            topLeft = Offset(0f, yTop),
            size = Size(size.width, barH),
            cornerRadius = corner
        )
        if (bufferedFraction > 0f) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.36f),
                topLeft = Offset(0f, yTop),
                size = Size(size.width * bufferedFraction, barH),
                cornerRadius = corner
            )
        }
        if (progressFraction > 0f) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(0f, yTop),
                size = Size(size.width * progressFraction, barH),
                cornerRadius = corner
            )
        }
        val thumbR = thumbRadius.toPx()
        if (thumbR > 0.5f) {
            val thumbX = (size.width * progressFraction).coerceIn(thumbR, size.width - thumbR)
            drawCircle(color = Color.Black.copy(alpha = 0.50f), radius = thumbR + 1.5.dp.toPx(), center = Offset(thumbX, yCenter))
            drawCircle(color = Color.White, radius = thumbR, center = Offset(thumbX, yCenter))
        }
    }
}

@Composable
private fun TvScrubberSeekTooltip(
    displayPos: Long,
    currentPositionMs: Long,
    safeDuration: Long,
    isScrubbing: Boolean,
    progressFraction: Float,
    modifier: Modifier = Modifier
) {
    val tooltipShape = remember { RoundedCornerShape(8.dp) }
    val deltaSeconds = if (isScrubbing) ((displayPos - currentPositionMs) / 1000L).toInt() else 0
    val stamp = formatTimecode(displayPos, forceHours = safeDuration >= 3_600_000L)
    val tooltipText = if (isScrubbing && deltaSeconds != 0) {
        val deltaText = if (deltaSeconds > 0) "+${deltaSeconds}s" else "${deltaSeconds}s"
        "$stamp ($deltaText)"
    } else {
        stamp
    }
    Text(
        text = tooltipText,
        style = AppTypography.timeLabel.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
        color = TvFocusInk,
        modifier = modifier
            .offset(y = (-6).dp)
            .clip(tooltipShape)
            .background(Color.White, tooltipShape)
            .padding(horizontal = 9.dp, vertical = 3.dp)
            .testTag("tv_scrubber_seek_tooltip")
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvPlayerBottomActionRow(
    isPlaying: Boolean,
    isLiveStream: Boolean,
    isTvSeries: Boolean,
    hasNextEpisode: Boolean,
    activeSidePanel: PlayerSidePanelType,
    selectedServer: ServerSourceOption?,
    rowFocusRequester: FocusRequester,
    playPauseFocusRequester: FocusRequester,
    timecodeFocusRequester: FocusRequester,
    upFocusRequester: FocusRequester?,
    panelFocusHandles: TvHudPanelFocusHandles,
    onTogglePlayPause: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenSettings: () -> Unit,
    onInteraction: () -> Unit
) {
    val resolvedUp = upFocusRequester ?: FocusRequester.Cancel
    val settingsUp = upFocusRequester ?: if (!isLiveStream) timecodeFocusRequester else FocusRequester.Cancel
    val sourceLabel = selectedServer?.let { server -> formatResolutionBadge(server)?.let { "Sources · $it" } } ?: "Sources"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(rowFocusRequester)
            .focusRestorer()
            .focusGroup()
            .testTag("tv_hud_control_row")
    ) {
        TvHudMinimalActionButton(
            icon = if (isPlaying) LucideIcons.Pause else LucideIcons.Play,
            label = if (isPlaying) "Pause" else "Play",
            isPrimary = true,
            isSelected = false,
            onFocusChange = { if (it) onInteraction() },
            onClick = onTogglePlayPause,
            modifier = Modifier
                .focusRequester(playPauseFocusRequester)
                .focusProperties { left = FocusRequester.Cancel; down = FocusRequester.Cancel; up = resolvedUp }
                .testTag("tv_hud_play_pause_pill")
        )
        if (isTvSeries && hasNextEpisode) {
            TvHudMinimalActionButton(
                icon = Icons.Rounded.SkipNext,
                label = "Next",
                isPrimary = false,
                isSelected = false,
                onFocusChange = { if (it) onInteraction() },
                onClick = onNextEpisode,
                modifier = Modifier.focusProperties { down = FocusRequester.Cancel; up = resolvedUp }.testTag("tv_hud_next_ep_pill")
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        TvHudRightPanelButtons(
            isTvSeries = isTvSeries,
            activeSidePanel = activeSidePanel,
            sourceLabel = sourceLabel,
            resolvedUp = resolvedUp,
            settingsUp = settingsUp,
            panelFocusHandles = panelFocusHandles,
            onOpenAudio = onOpenAudio,
            onOpenSubtitles = onOpenSubtitles,
            onOpenSources = onOpenSources,
            onOpenEpisodes = onOpenEpisodes,
            onOpenSettings = onOpenSettings,
            onInteraction = onInteraction
        )
    }
}

@Composable
private fun TvHudRightPanelButtons(
    isTvSeries: Boolean,
    activeSidePanel: PlayerSidePanelType,
    sourceLabel: String,
    resolvedUp: FocusRequester,
    settingsUp: FocusRequester,
    panelFocusHandles: TvHudPanelFocusHandles,
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenSettings: () -> Unit,
    onInteraction: () -> Unit
) {
    TvHudMinimalActionButton(
        icon = Icons.Rounded.GraphicEq, label = "Audio", isPrimary = false,
        isSelected = activeSidePanel == PlayerSidePanelType.AUDIO,
        onFocusChange = { if (it) onInteraction() }, onClick = onOpenAudio,
        modifier = Modifier.focusRequester(panelFocusHandles.audio).focusProperties { down = FocusRequester.Cancel; up = resolvedUp }.testTag("tv_hud_audio_pill")
    )
    TvHudMinimalActionButton(
        icon = Icons.Rounded.Subtitles, label = "Subtitles", isPrimary = false,
        isSelected = activeSidePanel == PlayerSidePanelType.SUBTITLES,
        onFocusChange = { if (it) onInteraction() }, onClick = onOpenSubtitles,
        modifier = Modifier.focusRequester(panelFocusHandles.subtitles).focusProperties { down = FocusRequester.Cancel; up = resolvedUp }.testTag("tv_hud_subtitles_pill")
    )
    TvHudMinimalActionButton(
        icon = Icons.Rounded.HighQuality, label = sourceLabel, isPrimary = false,
        isSelected = activeSidePanel == PlayerSidePanelType.SOURCES,
        onFocusChange = { if (it) onInteraction() }, onClick = onOpenSources,
        modifier = Modifier.focusRequester(panelFocusHandles.sources).focusProperties { down = FocusRequester.Cancel; up = resolvedUp }.testTag("tv_hud_sources_pill")
    )
    if (isTvSeries) {
        TvHudMinimalActionButton(
            icon = LucideIcons.Episodes, label = "Episodes", isPrimary = false,
            isSelected = activeSidePanel == PlayerSidePanelType.EPISODES,
            onFocusChange = { if (it) onInteraction() }, onClick = onOpenEpisodes,
            modifier = Modifier.focusRequester(panelFocusHandles.episodes).focusProperties { down = FocusRequester.Cancel; up = resolvedUp }.testTag("tv_hud_episodes_pill")
        )
    }
    TvHudMinimalActionButton(
        icon = Icons.Rounded.Settings, label = "Settings", isPrimary = false,
        isSelected = activeSidePanel == PlayerSidePanelType.SETTINGS,
        onFocusChange = { if (it) onInteraction() }, onClick = onOpenSettings,
        modifier = Modifier.focusRequester(panelFocusHandles.settings).focusProperties { right = FocusRequester.Cancel; down = FocusRequester.Cancel; up = settingsUp }.testTag("tv_hud_settings_pill")
    )
}

@Composable
private fun TvHudMinimalActionButton(
    icon: ImageVector,
    label: String,
    isPrimary: Boolean,
    isSelected: Boolean,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val buttonShape = remember { RoundedCornerShape(10.dp) }

    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isSelected -> Color.White.copy(alpha = 0.16f)
            isPrimary -> Color.White.copy(alpha = 0.12f)
            else -> Color.Transparent
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvHudBtnBg"
    )
    val inkColor by animateColorAsState(
        targetValue = when {
            isFocused -> TvFocusInk
            isPrimary || isSelected -> Color.White
            else -> Color.White.copy(alpha = 0.86f)
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(100),
        label = "tvHudBtnInk"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
            .height(40.dp)
            .clip(buttonShape)
            .background(bgColor, buttonShape)
            .then(
                if (!isFocused && (isSelected || isPrimary)) {
                    Modifier.border(
                        width = 0.5.dp,
                        color = Color.White.copy(alpha = if (isSelected) 0.24f else 0.14f),
                        shape = buttonShape
                    )
                } else Modifier
            )
            .tvClickable(
                shape = buttonShape,
                focusedScale = 1.03f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { focused -> isFocused = focused; onFocusChange(focused) },
                onClick = onClick
            )
            .padding(horizontal = 14.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = inkColor, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = AppTypography.labelLarge.copy(
                fontSize = 13.5.sp,
                fontWeight = if (isFocused || isPrimary || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontFeatureSettings = "tnum",
                shadow = if (isFocused) null else TvHudTextShadow
            ),
            color = inkColor, maxLines = 1, softWrap = false
        )
    }
}

/**
 * Surface 4: Uncluttered TV Player Panels.
 * - EPISODES opens a full-width TMDB Cinema Theatre Browser along the bottom edge.
 * - AUDIO / SUBTITLES / SOURCES / SETTINGS open a clean dark obsidian right drawer.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvPlayerFloatingConsole(
    uiState: PlayerUiState,
    isTvSeries: Boolean,
    onDismiss: () -> Unit,
    onInteraction: () -> Unit,
    onSelectAudioTrack: (AudioTrackOption) -> Unit,
    onSelectDialogueBoost: (DialogueBoostLevel) -> Unit,
    onToggleNightModeDrc: (Boolean) -> Unit,
    onSelectSubtitle: (SubtitleOption) -> Unit,
    onAdjustSubtitleOffset: (Long) -> Unit,
    onResetSubtitleOffset: () -> Unit,
    onSearchExternalSubtitles: () -> Unit,
    onApplySubtitlePreset: (SubtitlePreset) -> Unit,
    onSelectServer: (ServerSourceOption) -> Unit,
    onSelectQuality: (VideoQualityOption) -> Unit,
    onOpenFullSourceBrowser: () -> Unit,
    onSelectSeason: (Int) -> Unit,
    onSelectEpisode: (EpisodeItem) -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit,
    onSelectSeekInterval: (Int) -> Unit,
    onToggleSmartFailover: (Boolean) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePanel = uiState.activeSidePanel
    val isVisible = activePanel != PlayerSidePanelType.NONE && !uiState.isPrePlaySourceSelectionActive
    if (isVisible) {
        BackHandler { onDismiss() }
    }

    if (activePanel == PlayerSidePanelType.EPISODES && !uiState.isPrePlaySourceSelectionActive) {
        TvCinemaEpisodesSheet(
            uiState = uiState,
            onSelectSeason = { onInteraction(); onSelectSeason(it) },
            onSelectEpisode = { onInteraction(); onSelectEpisode(it) },
            onDismiss = onDismiss,
            modifier = modifier
        )
        return
    }

    val reduceMotion = LocalReduceMotion.current
    val contentFocusRequester = remember { FocusRequester() }
    val closeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(activePanel) {
        if (isVisible && activePanel != PlayerSidePanelType.EPISODES) {
            delay(80L)
            val focusedContent = runCatching { contentFocusRequester.requestFocus(); true }.getOrDefault(false)
            if (!focusedContent) runCatching { closeFocusRequester.requestFocus() }
        }
    }

    AnimatedVisibility(
        visible = isVisible && activePanel != PlayerSidePanelType.EPISODES,
        enter = if (reduceMotion) fadeIn(snap()) else fadeIn(tween(200, easing = PlayerTokens.EaseOut)) +
            slideInHorizontally(tween(220, easing = PlayerTokens.EaseOut)) { it / 2 },
        exit = if (reduceMotion) fadeOut(snap()) else fadeOut(tween(150, easing = PlayerTokens.EaseIn)) +
            slideOutHorizontally(tween(160, easing = PlayerTokens.EaseIn)) { it / 2 },
        modifier = modifier
    ) {
        TvFloatingDrawerPanel(
            uiState = uiState,
            activePanel = activePanel,
            contentFocusRequester = contentFocusRequester,
            closeFocusRequester = closeFocusRequester,
            onDismiss = onDismiss,
            onInteraction = onInteraction,
            onSelectAudioTrack = onSelectAudioTrack,
            onSelectDialogueBoost = onSelectDialogueBoost,
            onToggleNightModeDrc = onToggleNightModeDrc,
            onSelectSubtitle = onSelectSubtitle,
            onAdjustSubtitleOffset = onAdjustSubtitleOffset,
            onResetSubtitleOffset = onResetSubtitleOffset,
            onSearchExternalSubtitles = onSearchExternalSubtitles,
            onApplySubtitlePreset = onApplySubtitlePreset,
            onSelectServer = onSelectServer,
            onSelectQuality = onSelectQuality,
            onOpenFullSourceBrowser = onOpenFullSourceBrowser,
            onSelectPlaybackSpeed = onSelectPlaybackSpeed,
            onSelectAspectRatio = onSelectAspectRatio,
            onSelectSeekInterval = onSelectSeekInterval,
            onToggleSmartFailover = onToggleSmartFailover,
            onSelectSleepTimer = onSelectSleepTimer
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
private fun TvFloatingDrawerPanel(
    uiState: PlayerUiState,
    activePanel: PlayerSidePanelType,
    contentFocusRequester: FocusRequester,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onInteraction: () -> Unit,
    onSelectAudioTrack: (AudioTrackOption) -> Unit,
    onSelectDialogueBoost: (DialogueBoostLevel) -> Unit,
    onToggleNightModeDrc: (Boolean) -> Unit,
    onSelectSubtitle: (SubtitleOption) -> Unit,
    onAdjustSubtitleOffset: (Long) -> Unit,
    onResetSubtitleOffset: () -> Unit,
    onSearchExternalSubtitles: () -> Unit,
    onApplySubtitlePreset: (SubtitlePreset) -> Unit,
    onSelectServer: (ServerSourceOption) -> Unit,
    onSelectQuality: (VideoQualityOption) -> Unit,
    onOpenFullSourceBrowser: () -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit,
    onSelectSeekInterval: (Int) -> Unit,
    onToggleSmartFailover: (Boolean) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit
) {
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvPlayerDrawerMood")
    val drawerShape = remember { RoundedCornerShape(22.dp) }
    val title = when (activePanel) {
        PlayerSidePanelType.AUDIO, PlayerSidePanelType.AUDIO_SUBTITLES -> "Audio"
        PlayerSidePanelType.SUBTITLES -> "Subtitles"
        PlayerSidePanelType.SOURCES, PlayerSidePanelType.VIDEO_QUALITY -> "Sources"
        PlayerSidePanelType.SETTINGS, PlayerSidePanelType.SPEED, PlayerSidePanelType.SLEEP_TIMER -> "Settings"
        else -> ""
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.52f)),
        contentAlignment = Alignment.CenterEnd
    ) {
        Column(
            modifier = Modifier
                .padding(top = 20.dp, bottom = 20.dp, end = 20.dp)
                .width(420.dp)
                .fillMaxHeight()
                .heroMoodGlassSurface(shape = drawerShape, moodColor = moodColor, isAmoled = isAmoled, solidAlpha = 0.92f)
                .border(1.dp, Color.White.copy(alpha = 0.22f), drawerShape)
                .padding(horizontal = 24.dp, vertical = 22.dp)
                .focusGroup()
                .testTag("tv_player_floating_console")
        ) {
            TvFloatingDrawerHeader(
                title = title,
                closeFocusRequester = closeFocusRequester,
                contentFocusRequester = contentFocusRequester,
                onDismiss = onDismiss
            )
            Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(TvHairline))
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .weight(1f).fillMaxWidth()
                    .focusRequester(contentFocusRequester).focusRestorer().focusGroup()
            ) {
                val density = LocalDensity.current
                val drawerBringSpec = rememberTvCleanListBringIntoViewSpec(topClearancePx = with(density) { 22.dp.toPx() })
                CompositionLocalProvider(LocalBringIntoViewSpec provides drawerBringSpec) {
                    TvFloatingDrawerBody(
                        uiState = uiState, activePanel = activePanel, closeFocusRequester = closeFocusRequester,
                        onDismiss = onDismiss, onInteraction = onInteraction, onSelectAudioTrack = onSelectAudioTrack,
                        onSelectDialogueBoost = onSelectDialogueBoost, onToggleNightModeDrc = onToggleNightModeDrc,
                        onSelectSubtitle = onSelectSubtitle, onAdjustSubtitleOffset = onAdjustSubtitleOffset,
                        onResetSubtitleOffset = onResetSubtitleOffset, onSearchExternalSubtitles = onSearchExternalSubtitles,
                        onApplySubtitlePreset = onApplySubtitlePreset, onSelectServer = onSelectServer,
                        onSelectQuality = onSelectQuality, onOpenFullSourceBrowser = onOpenFullSourceBrowser,
                        onSelectPlaybackSpeed = onSelectPlaybackSpeed, onSelectAspectRatio = onSelectAspectRatio,
                        onSelectSeekInterval = onSelectSeekInterval, onToggleSmartFailover = onToggleSmartFailover,
                        onSelectSleepTimer = onSelectSleepTimer
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvFloatingDrawerHeader(
    title: String,
    closeFocusRequester: FocusRequester,
    contentFocusRequester: FocusRequester,
    onDismiss: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = AppTypography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Medium),
                color = TextPrimary
            )
            TvPaneFocusStatusBadge(isActive = true, inactiveHint = "")
        }
        TvCinemaCircleIconButton(
            icon = Icons.Rounded.Close,
            contentDescription = "Close",
            size = 34.dp,
            restingAlpha = 0.08f,
            onClick = onDismiss,
            modifier = Modifier
                .focusRequester(closeFocusRequester)
                .focusProperties {
                    up = FocusRequester.Cancel
                    right = FocusRequester.Cancel
                    down = contentFocusRequester
                }
                .testTag("tv_console_close_button")
        )
    }
}

@Composable
private fun TvFloatingDrawerBody(
    uiState: PlayerUiState,
    activePanel: PlayerSidePanelType,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onInteraction: () -> Unit,
    onSelectAudioTrack: (AudioTrackOption) -> Unit,
    onSelectDialogueBoost: (DialogueBoostLevel) -> Unit,
    onToggleNightModeDrc: (Boolean) -> Unit,
    onSelectSubtitle: (SubtitleOption) -> Unit,
    onAdjustSubtitleOffset: (Long) -> Unit,
    onResetSubtitleOffset: () -> Unit,
    onSearchExternalSubtitles: () -> Unit,
    onApplySubtitlePreset: (SubtitlePreset) -> Unit,
    onSelectServer: (ServerSourceOption) -> Unit,
    onSelectQuality: (VideoQualityOption) -> Unit,
    onOpenFullSourceBrowser: () -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit,
    onSelectSeekInterval: (Int) -> Unit,
    onToggleSmartFailover: (Boolean) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit
) {
    when (activePanel) {
        PlayerSidePanelType.AUDIO, PlayerSidePanelType.AUDIO_SUBTITLES -> TvDrawerAudioContent(
            uiState = uiState, closeFocusRequester = closeFocusRequester, onDismiss = onDismiss,
            onSelectAudioTrack = { onInteraction(); onSelectAudioTrack(it) },
            onSelectDialogueBoost = { onInteraction(); onSelectDialogueBoost(it) },
            onToggleNightModeDrc = { onInteraction(); onToggleNightModeDrc(it) }
        )
        PlayerSidePanelType.SUBTITLES -> TvDrawerSubtitlesContent(
            uiState = uiState, closeFocusRequester = closeFocusRequester, onDismiss = onDismiss,
            onSelectSubtitle = { onInteraction(); onSelectSubtitle(it) },
            onAdjustOffset = { onInteraction(); onAdjustSubtitleOffset(it) },
            onResetOffset = { onInteraction(); onResetSubtitleOffset() },
            onSearchSubtitles = { onInteraction(); onSearchExternalSubtitles() },
            onApplyPreset = { onInteraction(); onApplySubtitlePreset(it) }
        )
        PlayerSidePanelType.SOURCES, PlayerSidePanelType.VIDEO_QUALITY -> TvDrawerSourcesContent(
            uiState = uiState, closeFocusRequester = closeFocusRequester, onDismiss = onDismiss,
            onSelectServer = { onInteraction(); onSelectServer(it) },
            onSelectQuality = { onInteraction(); onSelectQuality(it) },
            onOpenFullSourceBrowser = onOpenFullSourceBrowser
        )
        PlayerSidePanelType.SETTINGS, PlayerSidePanelType.SPEED, PlayerSidePanelType.SLEEP_TIMER -> TvDrawerSettingsContent(
            uiState = uiState, closeFocusRequester = closeFocusRequester, onDismiss = onDismiss,
            onSelectSpeed = { onInteraction(); onSelectPlaybackSpeed(it) },
            onSelectAspectRatio = { onInteraction(); onSelectAspectRatio(it) },
            onSelectSeekInterval = { onInteraction(); onSelectSeekInterval(it) },
            onToggleSmartFailover = { onInteraction(); onToggleSmartFailover(it) },
            onSelectSleepTimer = { onInteraction(); onSelectSleepTimer(it) }
        )
        else -> Unit
    }
}

@Composable
private fun TvDrawerAudioContent(
    uiState: PlayerUiState,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onSelectAudioTrack: (AudioTrackOption) -> Unit,
    onSelectDialogueBoost: (DialogueBoostLevel) -> Unit,
    onToggleNightModeDrc: (Boolean) -> Unit
) {
    val listState = rememberLazyListState()
    val boostLevels = DialogueBoostLevel.entries
    val boostIdx = boostLevels.indexOf(uiState.dialogueBoostLevel).coerceAtLeast(0)

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxWidth().tvVerticalScrollFeather(listState)
    ) {
        item { TvDrawerSectionTitle("Audio track", isFirst = true) }
        itemsIndexed(uiState.availableAudioTracks, key = { _, it -> it.id }) { index, track ->
            TvDrawerOptionRow(
                title = track.displayName,
                subtitle = track.language?.uppercase(Locale.US),
                isSelected = track.id == uiState.selectedAudioTrack.id,
                showDivider = index < uiState.availableAudioTracks.lastIndex,
                onClick = { onSelectAudioTrack(track) },
                onDismiss = onDismiss,
                modifier = if (index == 0) Modifier.focusProperties { up = closeFocusRequester } else Modifier
            )
        }
        item { TvDrawerSectionTitle("Enhancement") }
        item {
            TvDrawerStepperRow(
                title = "Dialogue Boost",
                valueLabel = uiState.dialogueBoostLevel.label,
                showDivider = true,
                onStepPrev = {
                    val prev = boostLevels[(boostIdx - 1 + boostLevels.size) % boostLevels.size]
                    onSelectDialogueBoost(prev)
                },
                onStepNext = {
                    val next = boostLevels[(boostIdx + 1) % boostLevels.size]
                    onSelectDialogueBoost(next)
                }
            )
        }
        item {
            TvDrawerToggleRow(
                title = "Night Mode (DRC)",
                subtitle = "Tame loud explosions & lift dialogue",
                checked = uiState.isNightModeDrcEnabled,
                showDivider = false,
                onToggle = { onToggleNightModeDrc(!uiState.isNightModeDrcEnabled) },
                onDismiss = onDismiss,
                modifier = Modifier.focusProperties { down = FocusRequester.Cancel }
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvDrawerSubtitlesContent(
    uiState: PlayerUiState,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onSelectSubtitle: (SubtitleOption) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onSearchSubtitles: () -> Unit,
    onApplyPreset: (SubtitlePreset) -> Unit
) {
    var activeTab by remember { mutableStateOf(TvSubtitleDrawerTab.TRACKS) }
    val tabBarFocusRequester = remember { FocusRequester() }
    val tabRequesters = remember { TvSubtitleDrawerTab.entries.associateWith { FocusRequester() } }
    val activeTabRequester = tabRequesters[activeTab] ?: tabBarFocusRequester
    val bodyFocusRequester = remember { FocusRequester() }
    val trackShape = remember { RoundedCornerShape(12.dp) }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(trackShape)
                .background(Color.White.copy(alpha = 0.05f), trackShape)
                .border(0.5.dp, Color.White.copy(alpha = 0.09f), trackShape)
                .padding(4.dp)
                .focusRequester(tabBarFocusRequester)
                .focusProperties { enter = { activeTabRequester } }
                .focusRestorer(onRestoreFailed = { activeTabRequester })
                .focusGroup()
        ) {
            TvSubtitleDrawerTab.entries.forEachIndexed { index, tab ->
                val tabReq = tabRequesters[tab] ?: FocusRequester()
                TvDrawerSegmentTab(
                    label = tab.label,
                    isSelected = tab == activeTab,
                    onClick = { activeTab = tab },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(tabReq)
                        .focusProperties {
                            up = closeFocusRequester
                            down = bodyFocusRequester
                            if (index == 0) left = FocusRequester.Cancel
                            if (index == TvSubtitleDrawerTab.entries.lastIndex) right = FocusRequester.Cancel
                        }
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .focusRequester(bodyFocusRequester)
                .focusRestorer()
                .focusGroup()
        ) {
            when (activeTab) {
                TvSubtitleDrawerTab.TRACKS -> TvDrawerSubtitleTracksTab(
                    uiState = uiState,
                    upFocusRequester = activeTabRequester,
                    closeFocusRequester = closeFocusRequester,
                    onDismiss = onDismiss,
                    onSearchSubtitles = onSearchSubtitles,
                    onSelectSubtitle = onSelectSubtitle
                )
                TvSubtitleDrawerTab.SYNC -> TvDrawerSubtitleSyncTab(
                    offsetMs = uiState.subtitleOffsetMs,
                    upFocusRequester = activeTabRequester,
                    closeFocusRequester = closeFocusRequester,
                    onDismiss = onDismiss,
                    onAdjustOffset = onAdjustOffset,
                    onResetOffset = onResetOffset
                )
                TvSubtitleDrawerTab.STYLE -> TvDrawerSubtitleStyleTab(
                    uiState = uiState,
                    upFocusRequester = activeTabRequester,
                    closeFocusRequester = closeFocusRequester,
                    onDismiss = onDismiss,
                    onApplyPreset = onApplyPreset
                )
            }
        }
    }
}

@Composable
private fun TvDrawerSubtitleTracksTab(
    uiState: PlayerUiState,
    upFocusRequester: FocusRequester,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onSearchSubtitles: () -> Unit,
    onSelectSubtitle: (SubtitleOption) -> Unit
) {
    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
        modifier = Modifier.fillMaxWidth().tvVerticalScrollFeather(listState)
    ) {
        item {
            TvDrawerOptionRow(
                title = if (uiState.isSearchingExternalSubtitles) "Searching SubDL…" else "Search Online Subtitles",
                subtitle = "Fetch synced subtitle files via SubDL",
                isSelected = false,
                showDivider = false,
                onClick = onSearchSubtitles,
                onDismiss = onDismiss,
                modifier = Modifier.focusProperties { up = upFocusRequester }
            )
        }
        item { TvDrawerSectionTitle("Available tracks") }
        itemsIndexed(uiState.availableSubtitles, key = { _, it -> it.id }) { index, sub ->
            TvDrawerOptionRow(
                title = sub.label,
                subtitle = sub.language?.uppercase(Locale.US),
                isSelected = sub.id == uiState.selectedSubtitle.id,
                showDivider = index < uiState.availableSubtitles.lastIndex,
                onClick = { onSelectSubtitle(sub) },
                onDismiss = onDismiss,
                modifier = if (index == uiState.availableSubtitles.lastIndex) {
                    Modifier.focusProperties { down = FocusRequester.Cancel }
                } else Modifier
            )
        }
    }
}

@Composable
private fun TvDrawerSubtitleSyncTab(
    offsetMs: Long,
    upFocusRequester: FocusRequester,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit
) {
    val sign = if (offsetMs > 0L) "+" else ""
    val readoutShape = remember { RoundedCornerShape(14.dp) }
    val topLeftReq = remember { FocusRequester() }
    val topRightReq = remember { FocusRequester() }
    val bottomLeftReq = remember { FocusRequester() }
    val bottomRightReq = remember { FocusRequester() }
    val resetReq = remember { FocusRequester() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(readoutShape)
                .background(Color.White.copy(alpha = 0.05f), readoutShape)
                .border(0.5.dp, Color.White.copy(alpha = 0.10f), readoutShape)
                .padding(vertical = 20.dp)
        ) {
            Text(
                text = "Timing offset",
                style = AppTypography.labelMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
                color = Color.White.copy(alpha = 0.56f)
            )
            Text(
                text = "$sign$offsetMs ms",
                style = AppTypography.titleLarge.copy(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = TextPrimary
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            TvDrawerSyncStepButton(
                label = "-250 ms",
                caption = "Earlier",
                onClick = { onAdjustOffset(-250L) },
                onDismiss = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(topLeftReq)
                    .focusProperties { up = upFocusRequester; right = topRightReq; down = bottomLeftReq }
            )
            TvDrawerSyncStepButton(
                label = "-50 ms",
                caption = "Earlier",
                onClick = { onAdjustOffset(-50L) },
                onDismiss = null,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(topRightReq)
                    .focusProperties { up = upFocusRequester; left = topLeftReq; right = FocusRequester.Cancel; down = bottomRightReq }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            TvDrawerSyncStepButton(
                label = "+50 ms",
                caption = "Later",
                onClick = { onAdjustOffset(50L) },
                onDismiss = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(bottomLeftReq)
                    .focusProperties { up = topLeftReq; right = bottomRightReq; down = resetReq }
            )
            TvDrawerSyncStepButton(
                label = "+250 ms",
                caption = "Later",
                onClick = { onAdjustOffset(250L) },
                onDismiss = null,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(bottomRightReq)
                    .focusProperties { up = topRightReq; left = bottomLeftReq; right = FocusRequester.Cancel; down = resetReq }
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(TvHairline))
        TvDrawerOptionRow(
            title = "Reset Sync (0 ms)",
            subtitle = null,
            isSelected = offsetMs == 0L,
            showDivider = false,
            onClick = onResetOffset,
            onDismiss = onDismiss,
            modifier = Modifier
                .focusRequester(resetReq)
                .focusProperties { up = bottomLeftReq; down = FocusRequester.Cancel }
        )
    }
}

@Composable
private fun TvDrawerSyncStepButton(
    label: String,
    caption: String,
    onClick: () -> Unit,
    onDismiss: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = remember { RoundedCornerShape(10.dp) }
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.White.copy(alpha = 0.06f),
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvSyncBtnBg"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(54.dp)
            .clip(shape)
            .background(bgColor, shape)
            .then(
                if (!isFocused) Modifier.border(0.5.dp, Color.White.copy(alpha = 0.10f), shape) else Modifier
            )
            .then(
                if (onDismiss != null) {
                    Modifier.onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown &&
                            (event.key == Key.DirectionLeft || event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT)
                        ) {
                            onDismiss()
                            true
                        } else false
                    }
                } else Modifier
            )
            .tvClickable(
                shape = shape,
                focusedScale = 1.02f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClick = onClick
            )
            .padding(horizontal = 12.dp)
    ) {
        Text(
            text = label,
            style = AppTypography.labelLarge.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = if (isFocused) TvFocusInk else TextPrimary,
            maxLines = 1
        )
        Text(
            text = caption,
            style = AppTypography.labelSmall.copy(fontSize = 11.sp),
            color = if (isFocused) TvFocusMutedInk else Color.White.copy(alpha = 0.50f),
            maxLines = 1
        )
    }
}

@Composable
private fun TvDrawerSubtitleStyleTab(
    uiState: PlayerUiState,
    upFocusRequester: FocusRequester,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onApplyPreset: (SubtitlePreset) -> Unit
) {
    val listState = rememberLazyListState()
    val activePreset = SubtitlePreset.matchingPreset(
        sizeSp = uiState.subtitleSizeSp,
        color = uiState.subtitleColor,
        backgroundEnabled = uiState.subtitleBackgroundEnabled,
        outline = uiState.subtitleOutline
    )
    val previewColor = when (uiState.subtitleColor.uppercase(Locale.US)) {
        "YELLOW" -> SubtitleColors.Yellow
        "CYAN" -> SubtitleColors.Cyan
        "GREEN" -> SubtitleColors.Green
        else -> SubtitleColors.White
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxWidth().tvVerticalScrollFeather(listState)
    ) {
        item {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF040406))
                    .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .then(
                            if (uiState.subtitleBackgroundEnabled) {
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            } else Modifier
                        )
                ) {
                    Text(
                        text = "The future is already here.",
                        color = previewColor,
                        fontSize = uiState.subtitleSizeSp.coerceIn(13, 22).sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            shadow = if (uiState.subtitleOutline) {
                                Shadow(Color.Black, Offset(0f, 1.5f), 5f)
                            } else Shadow.None
                        )
                    )
                }
            }
        }
        item { TvDrawerSectionTitle("Presets") }
        itemsIndexed(SubtitlePreset.entries) { index, preset ->
            TvDrawerOptionRow(
                title = preset.label,
                subtitle = null,
                isSelected = preset == activePreset,
                showDivider = index < SubtitlePreset.entries.lastIndex,
                onClick = { onApplyPreset(preset) },
                onDismiss = onDismiss,
                modifier = Modifier.focusProperties {
                    if (index == 0) up = upFocusRequester
                    if (index == SubtitlePreset.entries.lastIndex) down = FocusRequester.Cancel
                }
            )
        }
    }
}

@Composable
private fun TvDrawerSourcesContent(
    uiState: PlayerUiState,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onSelectServer: (ServerSourceOption) -> Unit,
    onSelectQuality: (VideoQualityOption) -> Unit,
    onOpenFullSourceBrowser: () -> Unit
) {
    val listState = rememberLazyListState()
    val quickServers = remember(uiState.availableServers) { uiState.availableServers.take(15) }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxWidth().tvVerticalScrollFeather(listState)
    ) {
        item {
            TvDrawerOptionRow(
                title = "Open Full Source Browser",
                subtitle = "Filter all ${uiState.availableServers.size} sources by repository",
                isSelected = false,
                showDivider = false,
                onClick = onOpenFullSourceBrowser,
                onDismiss = onDismiss,
                modifier = Modifier
                    .focusProperties { up = closeFocusRequester }
                    .testTag("tv_console_open_full_source_browser")
            )
        }

        if (uiState.availableQualities.size > 1) {
            item { TvDrawerSectionTitle("Stream quality") }
            itemsIndexed(uiState.availableQualities, key = { _, it -> it.id }) { index, quality ->
                TvDrawerOptionRow(
                    title = quality.label,
                    subtitle = null,
                    isSelected = quality.id == uiState.selectedQuality.id,
                    showDivider = index < uiState.availableQualities.lastIndex,
                    onClick = { onSelectQuality(quality) },
                    onDismiss = onDismiss
                )
            }
        }

        item { TvDrawerSectionTitle("Quick switch") }
        itemsIndexed(quickServers, key = { _, it -> it.id }) { index, server ->
            val res = formatResolutionBadge(server)
            val ping = server.latencyMs?.takeIf { it > 0 }?.let { "${it} ms" }
            val sub = listOfNotNull(res, resolveServerTransportBadge(server), ping, server.size).joinToString(" · ")
            TvDrawerOptionRow(
                title = cleanReleaseTitle(server.serverName).ifBlank { server.serverName },
                subtitle = sub,
                isSelected = server.id == uiState.selectedServer?.id,
                showDivider = index < quickServers.lastIndex,
                onClick = { onSelectServer(server) },
                onDismiss = onDismiss,
                modifier = if (index == quickServers.lastIndex) {
                    Modifier.focusProperties { down = FocusRequester.Cancel }
                } else Modifier
            )
        }
    }
}

@Composable
private fun TvDrawerSettingsContent(
    uiState: PlayerUiState,
    closeFocusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit,
    onSelectSeekInterval: (Int) -> Unit,
    onToggleSmartFailover: (Boolean) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit
) {
    val listState = rememberLazyListState()
    val speedOptions = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }
    val seekOptions = remember { listOf(5, 10, 15, 30) }
    val aspectOptions = AspectRatioMode.entries
    val sleepOptions = SleepTimerOption.entries

    val speedIdx = speedOptions.indexOfFirst { abs(it - uiState.playbackSpeed) < 0.01f }.coerceAtLeast(2)
    val seekIdx = seekOptions.indexOf(uiState.seekIntervalSeconds).coerceAtLeast(1)
    val aspectIdx = aspectOptions.indexOf(uiState.aspectRatioMode).coerceAtLeast(0)
    val sleepIdx = sleepOptions.indexOf(uiState.selectedSleepTimer).coerceAtLeast(0)

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxWidth().tvVerticalScrollFeather(listState)
    ) {
        item { TvDrawerSectionTitle("Playback", isFirst = true) }
        item {
            TvDrawerStepperRow(
                title = "Playback Speed",
                valueLabel = "${speedOptions[speedIdx]}x",
                showDivider = true,
                onStepPrev = { onSelectSpeed(speedOptions[(speedIdx - 1 + speedOptions.size) % speedOptions.size]) },
                onStepNext = { onSelectSpeed(speedOptions[(speedIdx + 1) % speedOptions.size]) },
                modifier = Modifier.focusProperties { up = closeFocusRequester }
            )
        }
        item {
            TvDrawerStepperRow(
                title = "Aspect Ratio",
                valueLabel = uiState.aspectRatioMode.label,
                showDivider = true,
                onStepPrev = { onSelectAspectRatio(aspectOptions[(aspectIdx - 1 + aspectOptions.size) % aspectOptions.size]) },
                onStepNext = { onSelectAspectRatio(aspectOptions[(aspectIdx + 1) % aspectOptions.size]) }
            )
        }
        item {
            TvDrawerStepperRow(
                title = "D-Pad Seek Step",
                valueLabel = "${uiState.seekIntervalSeconds}s",
                showDivider = true,
                onStepPrev = { onSelectSeekInterval(seekOptions[(seekIdx - 1 + seekOptions.size) % seekOptions.size]) },
                onStepNext = { onSelectSeekInterval(seekOptions[(seekIdx + 1) % seekOptions.size]) }
            )
        }
        item {
            TvDrawerStepperRow(
                title = "Sleep Timer",
                valueLabel = uiState.selectedSleepTimer.label,
                showDivider = false,
                onStepPrev = { onSelectSleepTimer(sleepOptions[(sleepIdx - 1 + sleepOptions.size) % sleepOptions.size]) },
                onStepNext = { onSelectSleepTimer(sleepOptions[(sleepIdx + 1) % sleepOptions.size]) }
            )
        }
        item { TvDrawerSectionTitle("Reliability") }
        item {
            TvDrawerToggleRow(
                title = "Smart Auto-Failover",
                subtitle = "Automatically switch mirrors if stalls persist",
                checked = uiState.smartFailoverEnabled,
                showDivider = false,
                onToggle = { onToggleSmartFailover(!uiState.smartFailoverEnabled) },
                onDismiss = onDismiss,
                modifier = Modifier.focusProperties { down = FocusRequester.Cancel }
            )
        }
    }
}

private fun Modifier.tvVerticalScrollFeather(
    listState: androidx.compose.foundation.lazy.LazyListState,
    fadeHeight: Dp = 14.dp
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithCache {
        val fadePx = fadeHeight.toPx()
        val topMask = Brush.verticalGradient(
            0f to Color.Transparent,
            1f to Color.Black,
            startY = 0f,
            endY = fadePx
        )
        val bottomMask = Brush.verticalGradient(
            0f to Color.Black,
            1f to Color.Transparent,
            startY = (size.height - fadePx).coerceAtLeast(0f),
            endY = size.height
        )
        onDrawWithContent {
            drawContent()
            if (listState.canScrollBackward && size.height > fadePx * 2) {
                drawRect(brush = topMask, blendMode = BlendMode.DstIn)
            }
            if (listState.canScrollForward && size.height > fadePx * 2) {
                drawRect(brush = bottomMask, blendMode = BlendMode.DstIn)
            }
        }
    }

@Composable
internal fun TvDrawerSectionTitle(text: String, isFirst: Boolean = false) {
    Text(
        text = text,
        style = AppTypography.labelMedium.copy(
            fontSize = 13.sp,
            letterSpacing = 0.sp,
            fontWeight = FontWeight.Medium
        ),
        color = Color.White.copy(alpha = 0.54f),
        modifier = Modifier.padding(
            start = 14.dp,
            top = if (isFirst) 2.dp else 18.dp,
            bottom = 6.dp
        )
    )
}

@Composable
private fun TvDrawerSegmentTab(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val segmentShape = remember { RoundedCornerShape(8.dp) }

    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isSelected -> Color.White.copy(alpha = 0.14f)
            else -> Color.Transparent
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvSubSegBg"
    )
    val inkColor = when {
        isFocused -> TvFocusInk
        isSelected -> Color.White
        else -> Color.White.copy(alpha = 0.66f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(34.dp)
            .clip(segmentShape)
            .background(bgColor, segmentShape)
            .tvClickable(
                shape = segmentShape,
                focusedScale = 1.02f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClick = onClick
            )
    ) {
        Text(
            text = label,
            style = AppTypography.labelMedium.copy(
                fontSize = 13.sp,
                fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = inkColor,
            maxLines = 1
        )
    }
}

@Composable
private fun TvDrawerStepperRow(
    title: String,
    valueLabel: String,
    showDivider: Boolean = true,
    onStepPrev: () -> Unit,
    onStepNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val rowShape = remember { RoundedCornerShape(12.dp) }
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.Transparent,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvStepperBg"
    )
    val primaryColor = if (isFocused) TvFocusInk else TextPrimary
    val valueColor = if (isFocused) TvFocusInk else Color.White.copy(alpha = 0.86f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(rowShape)
                .background(bgColor, rowShape)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        val code = event.nativeKeyEvent.keyCode
                        when {
                            event.key == Key.DirectionLeft || code == AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                                onStepPrev()
                                true
                            }
                            event.key == Key.DirectionRight || code == AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                                onStepNext()
                                true
                            }
                            else -> false
                        }
                    } else false
                }
                .tvClickable(
                    shape = rowShape,
                    focusedScale = 1.01f,
                    pressScale = 0.985f,
                    unfocusedBorderWidth = 0.dp,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderWidth = 0.dp,
                    focusedBorderColor = Color.Transparent,
                    focusedElevation = 0.dp,
                    onFocusChange = { isFocused = it },
                    onClick = onStepNext
                )
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Text(
                text = title,
                style = AppTypography.labelLarge.copy(fontSize = 14.sp, fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium),
                color = primaryColor,
                maxLines = 1
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TvStepperChevronBox(icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous", isRowFocused = isFocused)
                Text(
                    text = valueLabel,
                    style = AppTypography.labelMedium.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                    color = valueColor,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                TvStepperChevronBox(icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next", isRowFocused = isFocused)
            }
        }
        if (showDivider && !isFocused) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(0.5.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            )
        }
    }
}

@Composable
private fun TvStepperChevronBox(
    icon: ImageVector,
    contentDescription: String,
    isRowFocused: Boolean
) {
    val chevronShape = remember { RoundedCornerShape(6.dp) }
    val chevronBg = if (isRowFocused) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.08f)
    val chevronBorder = if (isRowFocused) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.10f)
    val chevronTint = if (isRowFocused) TvFocusInk else Color.White.copy(alpha = 0.72f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(22.dp).clip(chevronShape).background(chevronBg).border(0.5.dp, chevronBorder, chevronShape)
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = chevronTint, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun TvDrawerToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    showDivider: Boolean = true,
    onToggle: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val rowShape = remember { RoundedCornerShape(12.dp) }

    val bgColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.Transparent,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvToggleBg"
    )
    val primaryColor = if (isFocused) TvFocusInk else TextPrimary
    val secondaryColor = if (isFocused) TvFocusMutedInk else Color.White.copy(alpha = 0.56f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(rowShape)
                .background(bgColor, rowShape)
                .focusProperties { right = FocusRequester.Cancel }
                .then(
                    if (onDismiss != null) {
                        Modifier.onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown &&
                                (event.key == Key.DirectionLeft ||
                                    event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT)
                            ) {
                                onDismiss()
                                true
                            } else false
                        }
                    } else Modifier
                )
                .tvClickable(
                    shape = rowShape,
                    focusedScale = 1.01f,
                    pressScale = 0.985f,
                    unfocusedBorderWidth = 0.dp,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderWidth = 0.dp,
                    focusedBorderColor = Color.Transparent,
                    focusedElevation = 0.dp,
                    onFocusChange = { isFocused = it },
                    onClick = onToggle
                )
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = AppTypography.labelLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = primaryColor,
                    maxLines = 1
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = AppTypography.labelSmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                        color = secondaryColor,
                        maxLines = 2
                    )
                }
            }
            TvPlayerSwitchTrack(checked = checked, parentFocused = isFocused)
        }
        if (showDivider && !isFocused) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(0.5.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            )
        }
    }
}

@Composable
private fun TvPlayerSwitchTrack(checked: Boolean, parentFocused: Boolean) {
    val reduceMotion = LocalReduceMotion.current
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringToggleKnob,
        label = "tvPlayerSwitchKnob"
    )
    val trackBg by animateColorAsState(
        targetValue = when {
            parentFocused && checked -> TvFocusInk
            parentFocused -> TvFocusInk.copy(alpha = 0.20f)
            checked -> Color.White.copy(alpha = 0.84f)
            else -> Color.White.copy(alpha = 0.14f)
        },
        animationSpec = if (reduceMotion) snap() else tween(160),
        label = "tvPlayerSwitchTrack"
    )
    val knobColor = when {
        parentFocused && checked -> Color.White
        parentFocused -> TvFocusInk.copy(alpha = 0.72f)
        checked -> TvFocusInk
        else -> Color.White.copy(alpha = 0.64f)
    }

    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 24.dp)
            .clip(CircleShape)
            .background(trackBg, CircleShape)
            .padding(2.5.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(modifier = Modifier.offset(x = knobOffset).size(19.dp).clip(CircleShape).background(knobColor))
    }
}

@Composable
internal fun TvDrawerOptionRow(
    title: String,
    subtitle: String?,
    isSelected: Boolean,
    showDivider: Boolean = true,
    onClick: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val rowShape = remember { RoundedCornerShape(12.dp) }

    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isSelected -> Color.White.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvDrawerRowBg"
    )
    val primaryColor = if (isFocused) TvFocusInk else TextPrimary
    val secondaryColor = if (isFocused) TvFocusMutedInk else Color.White.copy(alpha = 0.56f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(rowShape)
                .background(bgColor, rowShape)
                .focusProperties { right = FocusRequester.Cancel }
                .then(
                    if (onDismiss != null) {
                        Modifier.onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown &&
                                (event.key == Key.DirectionLeft ||
                                    event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT)
                            ) {
                                onDismiss()
                                true
                            } else false
                        }
                    } else Modifier
                )
                .tvClickable(
                    shape = rowShape,
                    focusedScale = 1.01f,
                    pressScale = 0.985f,
                    unfocusedBorderWidth = 0.dp,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderWidth = 0.dp,
                    focusedBorderColor = Color.Transparent,
                    focusedElevation = 0.dp,
                    onFocusChange = { isFocused = it },
                    onClick = onClick
                )
                .padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = AppTypography.labelLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = primaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = AppTypography.labelSmall.copy(fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = "tnum"),
                        color = secondaryColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = if (isFocused) TvFocusInk else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (showDivider && !isFocused) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(0.5.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            )
        }
    }
}
