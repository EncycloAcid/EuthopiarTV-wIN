package com.euthopiar.ui.player

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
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
import androidx.compose.runtime.withFrameNanos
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
import com.euthopiar.ui.components.formatServerHierarchyTitle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.size.Precision
import com.euthopiar.R
import com.euthopiar.core.debrid.DebridManager
import com.euthopiar.core.js.JsPluginStorage
import com.euthopiar.core.js.PluginScraper
import com.euthopiar.core.model.AudioReleaseType
import com.euthopiar.core.model.EpisodeItem
import com.euthopiar.core.p2p.formatP2pSpeed
import com.euthopiar.core.streams.AddonStreamGroup
import com.euthopiar.core.streams.StreamsUiState
import com.euthopiar.ui.components.TvModalGlassContainer
import com.euthopiar.ui.components.formatImdbScoreValue
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.player.sequential.SequentialStreamManager
import com.euthopiar.ui.player.subtitles.SubtitlePreset
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.HudEnterEasing
import com.euthopiar.ui.theme.HudExitEasing
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.Motion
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

internal val TV_CLOUD_LABEL_REGEX = Regex("\\b(fsl|cloud stream|fast cloud)\\b")
internal val TV_GENERIC_REPO_SEGMENTS = setOf("plugins", "providers", "repo", "repository", "addons", "extensions", "scripts")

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

internal fun formatTvServerPrimaryTitle(server: ServerSourceOption): String {
    val fallback = cleanReleaseTitle(server.serverName).ifBlank { server.serverName }
    return formatServerHierarchyTitle(
        primaryServer = server.primaryServer,
        subServer = server.subServer,
        fallbackName = fallback
    )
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
        !server.streamTypeBadge.isNullOrBlank() -> server.streamTypeBadge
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

internal fun humanizeSlug(raw: String): String {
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

internal class ScraperLookupIndex(scrapers: List<PluginScraper>) {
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

internal fun resolveRepositoryForGroup(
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

internal fun resolveServerWithIndex(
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

internal fun formatTvServerMetadataLine(
    server: ServerSourceOption,
    resolvedRepo: TvResolvedRepository
): String {
    val sourceLabel = listOfNotNull(
        resolvedRepo.repoDisplayName.takeIf { it.isNotBlank() },
        resolvedRepo.scraperName?.takeIf {
            it.isNotBlank() && !it.equals(resolvedRepo.repoDisplayName, ignoreCase = true)
        }
    ).joinToString(" / ")
    val audioInfo = server.audioFormat?.takeIf { it.isNotBlank() }
        ?: if (server.languageBadge.isNullOrBlank()) server.audioBadge?.takeIf { it.isNotBlank() } else null
    val techParts = buildList {
        server.languageBadge?.takeIf { it.isNotBlank() }?.let { add(it) }
        server.sourceType?.takeIf { it.isNotBlank() }?.let { add(it) }
        server.hdrType?.takeIf { it.isNotBlank() }?.uppercase(Locale.US)?.let { add(it) }
        server.codec?.takeIf { it.isNotBlank() }?.uppercase(Locale.US)?.let { add(it) }
        audioInfo?.let { add(it) }
        server.technicalTags.take(2).forEach { tag ->
            if (none { existing -> existing.equals(tag, ignoreCase = true) }) {
                add(tag)
            }
        }
        server.size?.takeIf { it.isNotBlank() }?.let { add(it) }
        (server.seeders ?: 0).takeIf { it > 0 }?.let { add("$it seeds") }
    }
    val parts = listOfNotNull(
        sourceLabel.takeIf { it.isNotBlank() },
        techParts.joinToString("  ").takeIf { it.isNotBlank() }
    )
    return if (parts.isNotEmpty()) parts.joinToString(" · ") else "Streaming Source"
}

internal fun buildEpisodeSubtitleLine(uiState: PlayerUiState): String {
    val parts = buildList {
        if (uiState.seasonNumber != null && uiState.episodeNumber != null) {
            val s = uiState.seasonNumber.toString().padStart(2, '0')
            val e = uiState.episodeNumber.toString().padStart(2, '0')
            add("S${s}E${e}")
        }
        uiState.episodeTitle?.takeIf { it.isNotBlank() }?.let { add(it) }
    }
    return parts.joinToString(" · ")
}

