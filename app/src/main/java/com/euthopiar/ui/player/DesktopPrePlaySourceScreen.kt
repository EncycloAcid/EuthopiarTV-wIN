package com.euthopiar.ui.player

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.size.Precision
import com.euthopiar.core.js.JsPluginStorage
import com.euthopiar.core.js.PluginScraper
import com.euthopiar.core.streams.AddonStreamGroup
import com.euthopiar.core.streams.StreamsUiState
import com.euthopiar.ui.components.DesktopBackButton
import com.euthopiar.ui.components.desktopHorizontalDragScroll
import com.euthopiar.ui.components.formatImdbScoreValue
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.LauncherStyle
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.RottenTomatoesFresh
import com.euthopiar.ui.theme.RottenTomatoesRotten
import com.euthopiar.ui.util.TrimTransparentTransformation
import com.euthopiar.ui.util.UserError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private val DesktopCanvas = Color(0xFF09090D)
private val DesktopPanelBg = Color(0xFF101015)
private val DesktopCardBg = Color(0xFF14141B)
private val DesktopRowBg = Color(0xFF15151D)
private val DesktopRowHoverBg = Color(0xFF1E1E29)
private val DesktopBorderSubtle = Color.White.copy(alpha = 0.08f)
private val DesktopBorderStrong = Color.White.copy(alpha = 0.18f)
private val DesktopTextMuted = Color.White.copy(alpha = 0.62f)
private val DesktopTextDim = Color.White.copy(alpha = 0.42f)

private val AccentGold = Color(0xFFF5C451)
private val AccentCyan = Color(0xFF56CCF2)
private val AccentEmerald = Color(0xFF34D399)
private val AccentViolet = Color(0xFFA78BFA)
private val AccentAmber = Color(0xFFFBBF24)
private val AccentBlue = Color(0xFF60A5FA)
private val AccentSlate = Color(0xFF9FB2C9)

@Immutable
private data class DesktopComputedSources(
    val tabs: List<TvRepositoryTabItem> = emptyList(),
    val servers: List<ServerSourceOption> = emptyList(),
    val scraperIndex: ScraperLookupIndex = ScraperLookupIndex(emptyList())
)

/**
 * Redesigned desktop-native Finding Sources / Pre-Play Source Selection screen for Lumi.
 * Offloads repository tab aggregation and source filtering/sorting onto [Dispatchers.Default]
 * so incoming stream bursts never stall the Swing/Skia UI thread.
 */
@Composable
internal fun DesktopPrePlaySourceScreen(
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

    val storageScrapersFlow = remember { JsPluginStorage.getInstanceOrNull()?.scrapersFlow }
    val storageScrapers by storageScrapersFlow?.collectAsState() ?: remember { mutableStateOf(emptyList()) }
    val installedScrapers = installedScrapersOverride ?: storageScrapers

    var criteria by remember { mutableStateOf(TvPrePlayFilterCriteria()) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var userHasInteracted by remember { mutableStateOf(false) }

    val markUserInteraction: () -> Unit = {
        userHasInteracted = true
        if (!uiState.isPrePlayAutoPlayPaused) {
            onPauseAutoPlay()
        }
    }

    // Compute tabs and filtered/sorted server lists off the UI thread so bursts of hundreds of streams
    // never block Swing/Skia frame rendering.
    val computed by produceState(
        initialValue = DesktopComputedSources(),
        uiState.availableServers,
        streamsUiState.groups,
        installedScrapers,
        uiState.providerName,
        uiState.isSearchingStreams,
        streamsUiState.isAnyLoading,
        criteria
    ) {
        value = withContext(Dispatchers.Default) {
            val index = ScraperLookupIndex(installedScrapers)
            val tabs = buildTvRepositoryTabs(
                servers = uiState.availableServers,
                addonGroups = streamsUiState.groups,
                installedScrapers = installedScrapers,
                fallbackProviderName = uiState.providerName,
                isSearchingStreams = uiState.isSearchingStreams,
                isAddonRepoLoading = streamsUiState.isAnyLoading
            )
            val effectiveRepoKey = if (
                criteria.repositoryKey != TV_ALL_REPOSITORIES_KEY &&
                tabs.none { it.key == criteria.repositoryKey }
            ) {
                TV_ALL_REPOSITORIES_KEY
            } else {
                criteria.repositoryKey
            }
            val servers = filterAndSortTvPrePlayServers(
                servers = uiState.availableServers,
                repositoryKey = effectiveRepoKey,
                qualityTab = criteria.qualityTab,
                audioFilter = criteria.audioFilter,
                sortOption = criteria.sortOption,
                addonGroups = streamsUiState.groups,
                installedScrapers = installedScrapers,
                fallbackProviderName = uiState.providerName
            )
            DesktopComputedSources(
                tabs = tabs,
                servers = servers,
                scraperIndex = index
            )
        }
    }

    LaunchedEffect(computed.tabs, criteria.repositoryKey) {
        if (criteria.repositoryKey != TV_ALL_REPOSITORIES_KEY &&
            computed.tabs.isNotEmpty() &&
            computed.tabs.none { it.key == criteria.repositoryKey }
        ) {
            criteria = criteria.copy(repositoryKey = TV_ALL_REPOSITORIES_KEY)
        }
    }

    val filteredServers = rememberStableOrderedServers(
        computedServers = computed.servers,
        criteria = criteria,
        freezeOrder = userHasInteracted
    )
    val isScanning = uiState.isSearchingStreams || streamsUiState.isAnyLoading
    val backdropUrl = uiState.backdropUrl?.takeIf { it.isNotBlank() } ?: uiState.posterUrl

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DesktopCanvas)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    if (showAudioDialog) {
                        showAudioDialog = false
                    } else if (showSortDialog) {
                        showSortDialog = false
                    } else {
                        onBack()
                    }
                    true
                } else {
                    false
                }
            }
    ) {
        DesktopPrePlayBackdrop(imageUrl = backdropUrl)

        Column(modifier = Modifier.fillMaxSize()) {
            DesktopPrePlayTopBar(
                isScanning = isScanning,
                totalSources = uiState.availableServers.size,
                onBack = onBack,
                onRetrySearch = {
                    userHasInteracted = false
                    onRetrySearch()
                },
                onNavigateToPluginManager = onNavigateToPluginManager
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 22.dp)
            ) {
                DesktopPrePlayLeftPane(
                    uiState = uiState,
                    isScanning = isScanning,
                    onPlayBest = onSelectServer,
                    onPauseAutoPlay = onPauseAutoPlay,
                    modifier = Modifier
                        .width(328.dp)
                        .fillMaxHeight()
                )

                DesktopPrePlaySourcesPane(
                    uiState = uiState,
                    streamsUiState = streamsUiState,
                    repositoryTabs = computed.tabs,
                    filteredServers = filteredServers,
                    scraperIndex = computed.scraperIndex,
                    criteria = criteria,
                    isScanning = isScanning,
                    onCriteriaChange = { next ->
                        markUserInteraction()
                        criteria = next
                    },
                    onOpenAudioDialog = {
                        markUserInteraction()
                        showAudioDialog = true
                    },
                    onOpenSortDialog = {
                        markUserInteraction()
                        showSortDialog = true
                    },
                    onRowInteract = markUserInteraction,
                    onSelectServer = onSelectServer,
                    onRetrySearch = {
                        userHasInteracted = false
                        onRetrySearch()
                    },
                    onNavigateToPluginManager = onNavigateToPluginManager,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }

    if (showAudioDialog) {
        DesktopOptionPickerDialog(
            title = "Audio Filter",
            options = TvPrePlayAudioFilter.entries,
            selectedOption = criteria.audioFilter,
            optionLabel = { it.label },
            onSelect = {
                criteria = criteria.copy(audioFilter = it)
                showAudioDialog = false
            },
            onDismiss = { showAudioDialog = false }
        )
    }

    if (showSortDialog) {
        DesktopOptionPickerDialog(
            title = "Sort Sources",
            options = SourceSortOption.entries,
            selectedOption = criteria.sortOption,
            optionLabel = { it.label },
            onSelect = {
                criteria = criteria.copy(sortOption = it)
                showSortDialog = false
            },
            onDismiss = { showSortDialog = false }
        )
    }
}

@Composable
private fun DesktopPrePlayBackdrop(imageUrl: String?) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageUrl)
                    .size(1280, 720)
                    .precision(Precision.INEXACT)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.20f }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to DesktopCanvas.copy(alpha = 0.94f),
                        0.42f to DesktopCanvas.copy(alpha = 0.82f),
                        1.0f to DesktopCanvas.copy(alpha = 0.90f)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to DesktopCanvas.copy(alpha = 0.72f),
                        0.38f to Color.Transparent,
                        1.0f to DesktopCanvas.copy(alpha = 0.96f)
                    )
                )
        )
    }
}

@Composable
private fun DesktopPrePlayTopBar(
    isScanning: Boolean,
    totalSources: Int,
    onBack: () -> Unit,
    onRetrySearch: () -> Unit,
    onNavigateToPluginManager: (() -> Unit)?
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(start = 24.dp, end = 148.dp)
    ) {
        DesktopBackButton(onClick = onBack)

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(20.dp)
                .background(DesktopBorderSubtle)
        )

        Text(
            text = if (isScanning) "Finding Sources" else "Select Source",
            style = AppTypography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp
            ),
            color = Color.White,
            maxLines = 1
        )

        DesktopScanStatusPill(isScanning = isScanning, totalSources = totalSources)

        Spacer(modifier = Modifier.weight(1f))

        DesktopHeaderActionButton(
            label = "Rescan",
            icon = LucideIcons.Refresh,
            onClick = onRetrySearch
        )

        if (onNavigateToPluginManager != null) {
            DesktopHeaderActionButton(
                label = "Plugins",
                icon = LucideIcons.Extension,
                onClick = onNavigateToPluginManager
            )
        }
    }
}

@Composable
private fun DesktopScanStatusPill(
    isScanning: Boolean,
    totalSources: Int
) {
    val reduceMotion = LocalReduceMotion.current
    val pulseAlpha = if (isScanning && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "scanDotPulse")
        val anim by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scanDotAlpha"
        )
        anim
    } else {
        1f
    }

    val dotColor = when {
        isScanning -> AccentCyan
        totalSources > 0 -> AccentEmerald
        else -> AccentAmber
    }
    val label = when {
        isScanning && totalSources > 0 -> "Scanning · $totalSources found"
        isScanning -> "Scanning providers…"
        totalSources == 1 -> "1 source ready"
        totalSources > 1 -> "$totalSources sources ready"
        else -> "No sources found"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, DesktopBorderSubtle, CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor.copy(alpha = pulseAlpha))
        )
        Text(
            text = label,
            style = AppTypography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = Color.White.copy(alpha = 0.84f),
            maxLines = 1
        )
    }
}

@Composable
private fun DesktopHeaderActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg by animateColorAsState(
        targetValue = if (hovered) LauncherStyle.SurfaceHover else Color(0xCC14141B),
        animationSpec = tween(120),
        label = "headerActionBg"
    )
    val borderColor = if (hovered) LauncherStyle.BorderActive else DesktopBorderSubtle

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .height(34.dp)
            .clip(LauncherStyle.ControlShape)
            .background(bg, LauncherStyle.ControlShape)
            .border(1.dp, borderColor, LauncherStyle.ControlShape)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 11.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White.copy(alpha = if (hovered) 1f else 0.80f),
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = AppTypography.labelMedium.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            color = Color.White.copy(alpha = if (hovered) 1f else 0.88f),
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesktopPrePlayLeftPane(
    uiState: PlayerUiState,
    isScanning: Boolean,
    onPlayBest: (ServerSourceOption) -> Unit,
    onPauseAutoPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val posterUrl = uiState.posterUrl?.takeIf { it.isNotBlank() } ?: uiState.backdropUrl
    val epSubtitle = remember(uiState.seasonNumber, uiState.episodeNumber, uiState.episodeTitle) {
        buildEpisodeSubtitleLine(uiState)
    }
    val imdbScore = remember(uiState.rating) { formatImdbScoreValue(uiState.rating) }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.verticalScroll(rememberScrollState())
    ) {
        // Card 1: Media Spotlight
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(LauncherStyle.PanelShape)
                .background(DesktopCardBg)
                .border(1.dp, DesktopBorderSubtle, LauncherStyle.PanelShape)
                .padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                val posterShape = remember { RoundedCornerShape(8.dp) }
                if (!posterUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(posterUrl)
                            .size(320, 480)
                            .precision(Precision.INEXACT)
                            .build(),
                        contentDescription = uiState.mediaTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(86.dp)
                            .height(128.dp)
                            .clip(posterShape)
                            .background(Color(0xFF1A1A22))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), posterShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .width(86.dp)
                            .height(128.dp)
                            .clip(posterShape)
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, DesktopBorderSubtle, posterShape)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (!uiState.logoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(uiState.logoUrl)
                                .size(440, 128)
                                .precision(Precision.INEXACT)
                                .transformations(TrimTransparentTransformation.Default)
                                .build(),
                            contentDescription = uiState.mediaTitle,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 24.dp, max = 48.dp)
                        )
                    } else {
                        Text(
                            text = uiState.mediaTitle.ifBlank { "Untitled" },
                            style = AppTypography.titleMedium.copy(
                                fontSize = 18.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.3).sp
                            ),
                            color = Color.White,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (epSubtitle.isNotBlank()) {
                        Text(
                            text = epSubtitle,
                            style = AppTypography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = AccentCyan,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!imdbScore.isNullOrBlank()) {
                            DesktopMetaPill(
                                text = "★ $imdbScore",
                                textColor = AccentGold,
                                bgColor = AccentGold.copy(alpha = 0.12f)
                            )
                        }
                        uiState.rottenTomatoesRating?.takeIf { it.isNotBlank() }?.let { rt ->
                            val numeric = rt.filter { it.isDigit() }.toIntOrNull()
                            val rtColor = if (numeric != null && numeric < 60) RottenTomatoesRotten else RottenTomatoesFresh
                            DesktopMetaPill(
                                text = "RT $rt",
                                textColor = rtColor,
                                bgColor = rtColor.copy(alpha = 0.12f)
                            )
                        }
                        uiState.releaseYear?.let { year ->
                            DesktopMetaPill(text = year.toString())
                        }
                        uiState.runtimeLabel?.takeIf { it.isNotBlank() }?.let { rt ->
                            DesktopMetaPill(text = rt)
                        }
                        uiState.contentRating?.takeIf { it.isNotBlank() }?.let { cert ->
                            DesktopMetaPill(text = cert)
                        }
                    }
                }
            }

            if (uiState.genres.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.genres.take(4).forEach { genre ->
                        Text(
                            text = genre,
                            style = AppTypography.labelSmall.copy(fontSize = 11.sp),
                            color = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .border(1.dp, DesktopBorderSubtle, RoundedCornerShape(4.dp))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            uiState.synopsis?.takeIf { it.isNotBlank() }?.let { synopsis ->
                Text(
                    text = synopsis,
                    style = AppTypography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    ),
                    color = DesktopTextMuted,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Card 2: Best Match & Auto-Play Card
        DesktopBestMatchCard(
            uiState = uiState,
            isScanning = isScanning,
            onPlayBest = onPlayBest,
            onPauseAutoPlay = onPauseAutoPlay
        )
    }
}

@Composable
private fun DesktopBestMatchCard(
    uiState: PlayerUiState,
    isScanning: Boolean,
    onPlayBest: (ServerSourceOption) -> Unit,
    onPauseAutoPlay: () -> Unit
) {
    val bestServer = uiState.prePlayBestServer
    val countdown = uiState.prePlayCountdownRemainingSeconds.coerceIn(0, 15)
    val hasNoProviders = uiState.userError is UserError.NoSources
    val hasNoSources = bestServer == null && uiState.availableServers.isEmpty() && !isScanning
    val onlyCloudOrP2p = bestServer == null && uiState.availableServers.isNotEmpty() && !isScanning
    val showTimerBar = !uiState.isPrePlayAutoPlayPaused && !onlyCloudOrP2p && !hasNoProviders && !hasNoSources

    val statusPillText = when {
        hasNoProviders -> "No providers"
        hasNoSources -> "Unavailable"
        onlyCloudOrP2p -> "Manual pick"
        uiState.isPrePlayAutoPlayPaused -> "Paused"
        bestServer == null -> "Scanning · ${countdown}s"
        uiState.isPrePlayBestServerLocked -> "Starting in ${countdown}s"
        else -> "Auto-play · ${countdown}s"
    }

    val cardBorder = if (bestServer != null) Color.White.copy(alpha = 0.20f) else DesktopBorderSubtle

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(LauncherStyle.PanelShape)
            .background(DesktopCardBg)
            .border(1.dp, cardBorder, LauncherStyle.PanelShape)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "BEST MATCH",
                style = AppTypography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.9.sp
                ),
                color = if (bestServer != null) AccentEmerald else DesktopTextDim
            )
            Text(
                text = statusPillText,
                style = AppTypography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = if (showTimerBar) Color.White.copy(alpha = 0.85f) else DesktopTextMuted
            )
        }

        if (showTimerBar) {
            DesktopProgressBar(
                progress = countdown / 15f,
                indeterminate = bestServer == null && isScanning
            )
        }

        if (bestServer != null) {
            val resBadge = remember(bestServer.id, bestServer.resolutionLabel) {
                formatResolutionBadge(bestServer) ?: bestServer.resolutionLabel.ifBlank { "HD" }
            }
            val transportBadge = remember(bestServer.id, bestServer.streamTypeBadge, bestServer.isCached, bestServer.isTorrent) {
                resolveServerTransportBadge(bestServer)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DesktopResolutionTag(label = resBadge, compact = true)
                DesktopTransportTag(badge = transportBadge)
                bestServer.latencyMs?.takeIf { it > 0L }?.let { ms ->
                    DesktopLatencyTag(latencyMs = ms, health = bestServer.healthCategory)
                }
            }

            Text(
                text = formatTvServerPrimaryTitle(bestServer),
                style = AppTypography.titleSmall.copy(
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            val specSummary = remember(bestServer.id, bestServer.hdrType, bestServer.codec, bestServer.audioFormat, bestServer.size) {
                listOfNotNull(
                    bestServer.hdrType?.takeIf { it.isNotBlank() }?.uppercase(Locale.US),
                    bestServer.codec?.takeIf { it.isNotBlank() }?.uppercase(Locale.US),
                    bestServer.audioFormat?.takeIf { it.isNotBlank() } ?: bestServer.audioBadge?.takeIf { it.isNotBlank() },
                    bestServer.size?.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
            }
            if (specSummary.isNotBlank()) {
                Text(
                    text = specSummary,
                    style = AppTypography.labelSmall.copy(fontSize = 12.sp),
                    color = DesktopTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                DesktopPrimaryButton(
                    label = "Play Best Match",
                    icon = LucideIcons.Play,
                    onClick = { onPlayBest(bestServer) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (showTimerBar) {
                    DesktopSecondaryButton(
                        label = "Pause Auto-Play",
                        icon = LucideIcons.Pause,
                        onClick = onPauseAutoPlay,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            val helper = when {
                hasNoProviders -> "Install a plugin repository or Stremio addon in Settings to load streams."
                hasNoSources -> "No playable streams were found across your installed providers."
                onlyCloudOrP2p -> "Auto-play skips Cloud & P2P streams. Pick any source on the right to start."
                else -> "Checking your installed addons and scrapers for fast direct streams…"
            }
            Text(
                text = helper,
                style = AppTypography.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp),
                color = DesktopTextMuted
            )
            if (showTimerBar) {
                DesktopSecondaryButton(
                    label = "Pause Auto-Play",
                    icon = LucideIcons.Pause,
                    onClick = onPauseAutoPlay,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun DesktopProgressBar(
    progress: Float,
    indeterminate: Boolean
) {
    val reduceMotion = LocalReduceMotion.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) snap() else tween(280, easing = FastOutSlowInEasing),
        label = "desktopCountdownBar"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
    ) {
        if (indeterminate && !reduceMotion) {
            val transition = rememberInfiniteTransition(label = "indeterminateScan")
            val offset by transition.animateFloat(
                initialValue = -0.35f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "indeterminateOffset"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.35f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = size.width * (offset / 0.35f)
                    }
                    .clip(CircleShape)
                    .background(AccentCyan)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.90f))
            )
        }
    }
}

@Composable
private fun DesktopPrePlaySourcesPane(
    uiState: PlayerUiState,
    streamsUiState: StreamsUiState,
    repositoryTabs: List<TvRepositoryTabItem>,
    filteredServers: List<ServerSourceOption>,
    scraperIndex: ScraperLookupIndex,
    criteria: TvPrePlayFilterCriteria,
    isScanning: Boolean,
    onCriteriaChange: (TvPrePlayFilterCriteria) -> Unit,
    onOpenAudioDialog: () -> Unit,
    onOpenSortDialog: () -> Unit,
    onRowInteract: () -> Unit,
    onSelectServer: (ServerSourceOption) -> Unit,
    onRetrySearch: () -> Unit,
    onNavigateToPluginManager: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val tabsListState = rememberLazyListState()
    val hasActiveFilters = criteria.repositoryKey != TV_ALL_REPOSITORIES_KEY ||
        criteria.qualityTab != TvPrePlayQualityTab.ALL ||
        criteria.audioFilter != TvPrePlayAudioFilter.ALL

    Column(
        modifier = modifier
            .clip(LauncherStyle.PanelShape)
            .background(DesktopPanelBg)
            .border(1.dp, DesktopBorderSubtle, LauncherStyle.PanelShape)
    ) {
        // Provider / Addon Tabs Strip
        LazyRow(
            state = tabsListState,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .desktopHorizontalDragScroll(tabsListState)
        ) {
            items(repositoryTabs, key = { it.key }) { tab ->
                DesktopProviderTabChip(
                    tab = tab,
                    selected = tab.key == criteria.repositoryKey,
                    onClick = { onCriteriaChange(criteria.copy(repositoryKey = tab.key)) }
                )
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(DesktopBorderSubtle))

        // Filter & Sort Toolbar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Segmented Quality Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(LauncherStyle.ControlShape)
                    .background(Color(0xFF171720))
                    .border(1.dp, DesktopBorderSubtle, LauncherStyle.ControlShape)
                    .padding(3.dp)
            ) {
                TvPrePlayQualityTab.entries.forEach { tab ->
                    val shortLabel = when (tab) {
                        TvPrePlayQualityTab.ALL -> "All"
                        TvPrePlayQualityTab.Q_4K -> "4K"
                        TvPrePlayQualityTab.Q_1080P -> "1080p"
                        TvPrePlayQualityTab.Q_720P -> "720p"
                    }
                    DesktopSegmentedChip(
                        label = shortLabel,
                        selected = criteria.qualityTab == tab,
                        onClick = { onCriteriaChange(criteria.copy(qualityTab = tab)) }
                    )
                }
            }

            DesktopToolbarPickerButton(
                icon = LucideIcons.VolumeUp,
                label = if (criteria.audioFilter == TvPrePlayAudioFilter.ALL) "Audio" else criteria.audioFilter.label,
                active = criteria.audioFilter != TvPrePlayAudioFilter.ALL,
                onClick = onOpenAudioDialog
            )

            DesktopToolbarPickerButton(
                icon = LucideIcons.Sort,
                label = criteria.sortOption.label,
                active = criteria.sortOption != SourceSortOption.BEST_MATCH,
                onClick = onOpenSortDialog
            )

            if (hasActiveFilters) {
                DesktopClearFiltersChip(
                    onClick = { onCriteriaChange(TvPrePlayFilterCriteria(sortOption = criteria.sortOption)) }
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            val countText = when {
                uiState.availableServers.isEmpty() -> ""
                filteredServers.size == uiState.availableServers.size -> "${filteredServers.size} streams"
                else -> "${filteredServers.size} of ${uiState.availableServers.size}"
            }
            if (countText.isNotBlank()) {
                Text(
                    text = countText,
                    style = AppTypography.labelSmall.copy(
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = DesktopTextDim,
                    maxLines = 1
                )
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(DesktopBorderSubtle))

        // Source List / Skeleton / Empty States
        when {
            filteredServers.isEmpty() && isScanning && uiState.availableServers.isEmpty() -> {
                DesktopScanningSkeletonList(modifier = Modifier.weight(1f).fillMaxWidth())
            }
            filteredServers.isEmpty() -> {
                DesktopEmptySourcesState(
                    hasAnyServers = uiState.availableServers.isNotEmpty(),
                    userError = uiState.userError,
                    onResetFilters = { onCriteriaChange(TvPrePlayFilterCriteria()) },
                    onRetrySearch = onRetrySearch,
                    onNavigateToPluginManager = onNavigateToPluginManager,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }
            else -> {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    items(
                        items = filteredServers,
                        key = { it.id }
                    ) { server ->
                        val resolvedRepo = remember(server.id, streamsUiState.groups, scraperIndex, uiState.providerName) {
                            resolveServerWithIndex(
                                server = server,
                                addonGroups = streamsUiState.groups,
                                index = scraperIndex,
                                fallbackProviderName = uiState.providerName
                            )
                        }
                        DesktopSourceRow(
                            server = server,
                            resolvedRepo = resolvedRepo,
                            isBestMatch = server.id == uiState.prePlayBestServer?.id,
                            onHover = onRowInteract,
                            onClick = { onSelectServer(server) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopProviderTabChip(
    tab: TvRepositoryTabItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    val bg = when {
        selected -> LauncherStyle.PrimaryFill
        hovered -> Color(0xFF23232F)
        else -> Color(0xFF171720)
    }
    val borderColor = when {
        selected -> Color.White
        hovered -> LauncherStyle.BorderActive
        else -> DesktopBorderSubtle
    }
    val textColor = if (selected) LauncherStyle.PrimaryInk else Color.White.copy(alpha = 0.88f)
    val countBg = if (selected) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.08f)
    val countText = if (selected) LauncherStyle.PrimaryInk.copy(alpha = 0.80f) else DesktopTextMuted

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .height(32.dp)
            .clip(LauncherStyle.ControlShape)
            .background(bg, LauncherStyle.ControlShape)
            .border(1.dp, borderColor, LauncherStyle.ControlShape)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 11.dp)
    ) {
        if (tab.isLoading) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color(0xFF0284C7) else AccentCyan)
            )
        }
        Text(
            text = tab.displayName,
            style = AppTypography.labelMedium.copy(
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = textColor,
            maxLines = 1
        )
        if (tab.streamCount > 0 || !tab.isLoading) {
            Text(
                text = tab.streamCount.toString(),
                style = AppTypography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = countText,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(countBg)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun DesktopSegmentedChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg = when {
        selected -> Color.White.copy(alpha = 0.15f)
        hovered -> Color.White.copy(alpha = 0.07f)
        else -> Color.Transparent
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(26.dp)
            .clip(LauncherStyle.InnerShape)
            .background(bg)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp)
    ) {
        Text(
            text = label,
            style = AppTypography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) Color.White else DesktopTextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun DesktopToolbarPickerButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg = when {
        active -> AccentCyan.copy(alpha = 0.14f)
        hovered -> Color(0xFF23232F)
        else -> Color(0xFF171720)
    }
    val borderColor = when {
        active -> AccentCyan.copy(alpha = 0.45f)
        hovered -> LauncherStyle.BorderActive
        else -> DesktopBorderSubtle
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .height(32.dp)
            .clip(LauncherStyle.ControlShape)
            .background(bg, LauncherStyle.ControlShape)
            .border(1.dp, borderColor, LauncherStyle.ControlShape)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) AccentCyan else DesktopTextMuted,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            style = AppTypography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            color = if (active) Color.White else Color.White.copy(alpha = 0.82f),
            maxLines = 1
        )
        Icon(
            imageVector = LucideIcons.ChevronDown,
            contentDescription = null,
            tint = DesktopTextDim,
            modifier = Modifier.size(12.dp)
        )
    }
}

@Composable
private fun DesktopClearFiltersChip(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Text(
        text = "Reset",
        style = AppTypography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
        color = if (hovered) Color.White else DesktopTextMuted,
        modifier = Modifier
            .clip(LauncherStyle.ControlShape)
            .background(if (hovered) Color.White.copy(alpha = 0.08f) else Color.Transparent)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    )
}

@Composable
private fun DesktopSourceRow(
    server: ServerSourceOption,
    resolvedRepo: TvResolvedRepository,
    isBestMatch: Boolean,
    onHover: () -> Unit,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    LaunchedEffect(hovered) {
        if (hovered) onHover()
    }

    val shape = remember { RoundedCornerShape(10.dp) }
    val bg = when {
        hovered -> DesktopRowHoverBg
        isBestMatch -> Color(0xFF171C1F)
        else -> DesktopRowBg
    }
    val borderColor = when {
        hovered -> Color.White.copy(alpha = 0.28f)
        isBestMatch -> AccentEmerald.copy(alpha = 0.35f)
        else -> DesktopBorderSubtle
    }

    val resBadge = remember(server.id, server.resolutionLabel) {
        formatResolutionBadge(server) ?: server.resolutionLabel.ifBlank { "AUTO" }
    }
    val primaryTitle = remember(server.id, server.serverName, server.primaryServer, server.subServer) {
        formatTvServerPrimaryTitle(server)
    }
    val transportBadge = remember(server.id, server.streamTypeBadge, server.isCached, server.isTorrent) {
        resolveServerTransportBadge(server)
    }
    val providerLabel = remember(resolvedRepo) {
        listOfNotNull(
            resolvedRepo.repoDisplayName.takeIf { it.isNotBlank() },
            resolvedRepo.scraperName?.takeIf {
                it.isNotBlank() && !it.equals(resolvedRepo.repoDisplayName, ignoreCase = true)
            }
        ).joinToString(" · ")
    }
    val techChips = remember(server.id, server.hdrType, server.codec, server.audioFormat, server.audioBadge, server.languageBadge, server.size, server.seeders) {
        buildList {
            server.hdrType?.takeIf { it.isNotBlank() }?.uppercase(Locale.US)?.let { add(it) }
            server.codec?.takeIf { it.isNotBlank() }?.uppercase(Locale.US)?.let { add(it) }
            val audio = server.audioFormat?.takeIf { it.isNotBlank() } ?: server.audioBadge?.takeIf { it.isNotBlank() }
            audio?.let { add(it) }
            server.languageBadge?.takeIf { it.isNotBlank() && !it.equals(audio, ignoreCase = true) }?.let { add(it) }
            server.size?.takeIf { it.isNotBlank() }?.let { add(it) }
            (server.seeders ?: 0).takeIf { it > 0 }?.let { add("$it seeds") }
        }.take(5)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg, shape)
            .border(1.dp, borderColor, shape)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        DesktopResolutionTag(label = resBadge, compact = false)

        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = primaryTitle,
                    style = AppTypography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isBestMatch) {
                    DesktopMicroBadge(
                        text = "BEST",
                        textColor = AccentEmerald,
                        bgColor = AccentEmerald.copy(alpha = 0.14f)
                    )
                }
                if (server.isCached) {
                    DesktopMicroBadge(
                        text = "CACHED",
                        textColor = AccentCyan,
                        bgColor = AccentCyan.copy(alpha = 0.12f)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DesktopTransportTag(badge = transportBadge)

                if (providerLabel.isNotBlank()) {
                    Text(
                        text = providerLabel,
                        style = AppTypography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 170.dp)
                    )
                }

                techChips.forEach { chip ->
                    Text(
                        text = chip,
                        style = AppTypography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = DesktopTextMuted,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Right metrics + Play indicator
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            server.latencyMs?.takeIf { it > 0L }?.let { ms ->
                DesktopLatencyTag(latencyMs = ms, health = server.healthCategory)
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (hovered) Color.White else Color.White.copy(alpha = 0.08f))
            ) {
                Icon(
                    imageVector = LucideIcons.Play,
                    contentDescription = "Play",
                    tint = if (hovered) LauncherStyle.PrimaryInk else Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun DesktopResolutionTag(
    label: String,
    compact: Boolean
) {
    val upper = label.uppercase(Locale.US)
    val (bg, fg, border) = when {
        upper.contains("4K") || upper.contains("2160") -> Triple(
            Color(0xFF28200D), AccentGold, AccentGold.copy(alpha = 0.35f)
        )
        upper.contains("1080") -> Triple(
            Color(0xFF0E232E), AccentCyan, AccentCyan.copy(alpha = 0.32f)
        )
        upper.contains("720") -> Triple(
            Color(0xFF191F28), AccentSlate, AccentSlate.copy(alpha = 0.25f)
        )
        else -> Triple(
            Color(0xFF1C1C24), Color.White.copy(alpha = 0.72f), DesktopBorderSubtle
        )
    }

    val shape = remember { RoundedCornerShape(7.dp) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = if (compact) {
            Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(bg)
                .border(1.dp, border, RoundedCornerShape(5.dp))
                .padding(horizontal = 7.dp, vertical = 3.dp)
        } else {
            Modifier
                .width(56.dp)
                .height(34.dp)
                .clip(shape)
                .background(bg)
                .border(1.dp, border, shape)
        }
    ) {
        Text(
            text = upper.take(6),
            style = AppTypography.labelSmall.copy(
                fontSize = if (compact) 11.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp,
                fontFeatureSettings = "tnum"
            ),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun DesktopTransportTag(badge: String) {
    val upper = badge.uppercase(Locale.US)
    val color = when {
        upper.contains("DEBRID") -> AccentEmerald
        upper.contains("DIRECT") || upper.contains("HLS") || upper.contains("MP4") -> AccentBlue
        upper.contains("CLOUD") -> AccentViolet
        upper.contains("P2P") || upper.contains("TORRENT") -> AccentAmber
        else -> DesktopTextMuted
    }
    DesktopMicroBadge(
        text = upper,
        textColor = color,
        bgColor = color.copy(alpha = 0.13f)
    )
}

@Composable
private fun DesktopLatencyTag(
    latencyMs: Long,
    health: ServerHealthCategory?
) {
    val color = when (health) {
        ServerHealthCategory.EXCELLENT -> AccentEmerald
        ServerHealthCategory.AVERAGE -> AccentAmber
        ServerHealthCategory.POOR, ServerHealthCategory.UNWATCHABLE -> Color(0xFFF87171)
        null -> if (latencyMs < 250L) AccentEmerald else if (latencyMs < 700L) AccentAmber else Color(0xFFF87171)
    }
    Text(
        text = "${latencyMs}ms",
        style = AppTypography.labelSmall.copy(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum"
        ),
        color = color,
        maxLines = 1
    )
}

@Composable
private fun DesktopMicroBadge(
    text: String,
    textColor: Color,
    bgColor: Color
) {
    Text(
        text = text,
        style = AppTypography.labelSmall.copy(
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp
        ),
        color = textColor,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun DesktopMetaPill(
    text: String,
    textColor: Color = Color.White.copy(alpha = 0.78f),
    bgColor: Color = Color.White.copy(alpha = 0.06f)
) {
    Text(
        text = text,
        style = AppTypography.labelSmall.copy(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum"
        ),
        color = textColor,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun DesktopPrimaryButton(
    label: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg = if (hovered) LauncherStyle.PrimaryFillHover else LauncherStyle.PrimaryFill

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(40.dp)
            .clip(LauncherStyle.ControlShape)
            .background(bg, LauncherStyle.ControlShape)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LauncherStyle.PrimaryInk,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = AppTypography.labelLarge.copy(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = LauncherStyle.PrimaryInk,
            maxLines = 1
        )
    }
}

@Composable
private fun DesktopSecondaryButton(
    label: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg = if (hovered) LauncherStyle.SurfaceHover else Color(0xFF1A1A22)
    val borderColor = if (hovered) LauncherStyle.BorderActive else DesktopBorderSubtle

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(36.dp)
            .clip(LauncherStyle.ControlShape)
            .background(bg, LauncherStyle.ControlShape)
            .border(1.dp, borderColor, LauncherStyle.ControlShape)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
        }
        Text(
            text = label,
            style = AppTypography.labelMedium.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            color = Color.White.copy(alpha = 0.90f),
            maxLines = 1
        )
    }
}

@Composable
private fun DesktopScanningSkeletonList(modifier: Modifier = Modifier) {
    val reduceMotion = LocalReduceMotion.current
    val shimmerAlpha = if (reduceMotion) {
        0.08f
    } else {
        val transition = rememberInfiniteTransition(label = "skeletonPulse")
        val anim by transition.animateFloat(
            initialValue = 0.05f,
            targetValue = 0.11f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "skeletonAlpha"
        )
        anim
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(14.dp)
    ) {
        repeat(5) { idx ->
            val titleFraction = when (idx % 3) {
                0 -> 0.56f
                1 -> 0.44f
                else -> 0.64f
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(DesktopRowBg)
                    .border(1.dp, DesktopBorderSubtle, RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.White.copy(alpha = shimmerAlpha))
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(titleFraction)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = shimmerAlpha))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.32f)
                            .height(9.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = shimmerAlpha * 0.7f))
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopEmptySourcesState(
    hasAnyServers: Boolean,
    userError: UserError?,
    onResetFilters: () -> Unit,
    onRetrySearch: () -> Unit,
    onNavigateToPluginManager: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, DesktopBorderSubtle, CircleShape)
            ) {
                Icon(
                    imageVector = if (hasAnyServers) LucideIcons.Search else LucideIcons.WifiOff,
                    contentDescription = null,
                    tint = DesktopTextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = when {
                    hasAnyServers -> "No sources match your current filters"
                    userError is UserError.NoSources -> "No playable sources found"
                    else -> "No streams available"
                },
                style = AppTypography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White
            )

            Text(
                text = when {
                    hasAnyServers -> "Try switching back to All repositories or clearing quality and audio filters."
                    else -> "Try rescanning or check your installed addons and plugin repositories."
                },
                style = AppTypography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = DesktopTextMuted
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                if (hasAnyServers) {
                    DesktopPrimaryButton(
                        label = "Reset Filters",
                        icon = null,
                        onClick = onResetFilters
                    )
                } else {
                    DesktopPrimaryButton(
                        label = "Rescan Sources",
                        icon = LucideIcons.Refresh,
                        onClick = onRetrySearch
                    )
                    if (onNavigateToPluginManager != null) {
                        DesktopSecondaryButton(
                            label = "Manage Plugins",
                            icon = LucideIcons.Extension,
                            onClick = onNavigateToPluginManager
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> DesktopOptionPickerDialog(
    title: String,
    options: List<T>,
    selectedOption: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .width(300.dp)
                .clip(LauncherStyle.DialogShape)
                .background(Color(0xFF14141B))
                .border(1.dp, DesktopBorderStrong, LauncherStyle.DialogShape)
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(
                    text = title,
                    style = AppTypography.titleSmall.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onDismiss)
                ) {
                    Icon(
                        imageVector = LucideIcons.Close,
                        contentDescription = "Close",
                        tint = DesktopTextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(DesktopBorderSubtle))

            options.forEach { option ->
                val isSelected = option == selectedOption
                val interaction = remember { MutableInteractionSource() }
                val hovered by interaction.collectIsHoveredAsState()
                val rowBg = when {
                    isSelected -> Color.White.copy(alpha = 0.12f)
                    hovered -> Color.White.copy(alpha = 0.06f)
                    else -> Color.Transparent
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(LauncherStyle.ControlShape)
                        .background(rowBg)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .hoverable(interaction)
                        .clickable(interactionSource = interaction, indication = null) { onSelect(option) }
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = optionLabel(option),
                        style = AppTypography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.80f)
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = LucideIcons.Check,
                            contentDescription = null,
                            tint = AccentCyan,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
