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

@Immutable
internal data class TvPrePlayFocusMesh(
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
internal data class TvPrePlayFilterCriteria(
    val repositoryKey: String = TV_ALL_REPOSITORIES_KEY,
    val qualityTab: TvPrePlayQualityTab = TvPrePlayQualityTab.ALL,
    val audioFilter: TvPrePlayAudioFilter = TvPrePlayAudioFilter.ALL,
    val sortOption: SourceSortOption = SourceSortOption.BEST_MATCH
)

@Composable
internal fun rememberStableOrderedServers(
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
    if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
        DesktopPrePlaySourceScreen(
            uiState = uiState,
            streamsUiState = streamsUiState,
            onSelectServer = onSelectServer,
            onPauseAutoPlay = onPauseAutoPlay,
            onRetrySearch = onRetrySearch,
            onBack = onBack,
            modifier = modifier,
            installedScrapersOverride = installedScrapersOverride,
            onNavigateToPluginManager = onNavigateToPluginManager
        )
        return
    }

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
        repeat(3) { withFrameNanos { } }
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
            for (frame in 0 until 6) {
                withFrameNanos { }
                if (userHasNavigated || isAutoPlayPaused) return@LaunchedEffect
                val focused = runCatching { focusMesh.playNow.requestFocus(); true }.getOrDefault(false)
                if (focused) {
                    onMarkBestMatchFocused()
                    break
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
        val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
        TvPrePlayCinemaBackdrop(imageUrl = backdropImage, baseColor = baseColor, isAmoled = isAmoled)
        Row(
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = Dimens.TvOverscanPadding,
                    end = Dimens.TvOverscanPadding,
                    top = if (isDesktop) 64.dp else Dimens.TvOverscanPadding,
                    bottom = Dimens.TvOverscanPadding
                )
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
        if (isDesktop) {
            com.euthopiar.ui.components.DesktopBackButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = Dimens.TvOverscanPadding, top = 16.dp)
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
        TvPrePlaySourcesPaneHeader()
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
        Box(modifier = Modifier.fillMaxWidth().height(HairlineWidth).background(TvHairline))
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
            .border(if (isPaneActive) 1.dp else HairlineWidth, Color.White.copy(alpha = borderAlpha), stageShape)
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
private fun TvPrePlaySourcesPaneHeader() {
    Text(
        text = "Sources",
        style = AppTypography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium),
        color = TextPrimary,
        maxLines = 1,
        modifier = Modifier.fillMaxWidth()
    )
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
                    .size(1280, 720)
                    .precision(Precision.INEXACT)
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
        Box(modifier = Modifier.fillMaxWidth().height(HairlineWidth).background(TvHairline))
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
                model = ImageRequest.Builder(LocalContext.current)
                    .data(posterUrl)
                    .size(384, 576)
                    .precision(Precision.INEXACT)
                    .build(),
                contentDescription = mediaTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(96.dp).height(144.dp).clip(posterShape)
                    .background(Color(0xFF14141A))
                    .border(HairlineWidth, Color.White.copy(alpha = 0.16f), posterShape)
                    .testTag("tv_pre_play_poster")
            )
        } else {
            Box(
                modifier = Modifier
                    .width(96.dp).height(144.dp).clip(posterShape)
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(HairlineWidth, Color.White.copy(alpha = 0.12f), posterShape)
                    .testTag("tv_pre_play_poster")
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            if (!logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(logoUrl)
                        .size(480, 140)
                        .precision(Precision.INEXACT)
                        .transformations(TrimTransparentTransformation.Default)
                        .build(),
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
                        fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"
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
        onlyCloudOrP2p -> "Manual pick · Cloud / P2P"
        uiState.isPrePlayAutoPlayPaused -> "Auto-play paused"
        bestServer == null -> "Scanning sources · ${countdown}s"
        uiState.isPrePlayBestServerLocked -> "Ready · ${countdown}s"
        else -> "Best match · ${countdown}s"
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("tv_pre_play_best_match_card")
    ) {
        Text(
            text = statusText,
            style = AppTypography.labelMedium.copy(
                fontSize = 14.sp, fontWeight = FontWeight.Medium,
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
                style = AppTypography.titleSmall.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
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
    val reduceMotion = LocalReduceMotion.current
    val progress by animateFloatAsState(
        targetValue = countdown / 15f,
        animationSpec = if (reduceMotion) snap() else tween(300, easing = FastOutSlowInEasing),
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
        style = AppTypography.bodyMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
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
            .border(HairlineWidth, Color.White.copy(alpha = 0.09f), trackShape)
            .padding(4.dp)
    ) {
        LazyRow(
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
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
            itemsIndexed(
                items = tabs,
                key = { _, item -> item.key },
                contentType = { _, _ -> "repo_tab" }
            ) { index, tab ->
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
            .height(40.dp)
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
            style = AppTypography.labelLarge.copy(fontSize = 16.sp, fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium),
            color = inkColor, maxLines = 1, softWrap = false
        )
        if (tab.isLoading) BufferingSpinnerArc(modifier = Modifier.size(12.dp))
        Text(
            text = tab.streamCount.toString(),
            style = AppTypography.labelSmall.copy(fontSize = 14.sp, fontFeatureSettings = "tnum"),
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
            .height(38.dp)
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
                .border(HairlineWidth, Color.White.copy(alpha = 0.08f), qualityTrackShape)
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
            icon = LucideIcons.Sort,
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
            .height(if (isSegmented) 32.dp else 36.dp)
            .onGloballyPositioned { coords -> onCenterMeasured(coords.positionInRoot().x + coords.size.width / 2f) }
            .clip(shape)
            .background(bgColor, shape)
            .then(
                if (!isSegmented && !isFocused) {
                    Modifier.border(
                        width = HairlineWidth,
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
            .padding(horizontal = 10.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = inkColor, modifier = Modifier.size(13.dp))
        }
        Text(
            text = label,
            style = AppTypography.labelMedium.copy(
                fontSize = 14.sp,
                fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontFeatureSettings = "tnum"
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

    val keyedServers = remember(filteredServers) {
        val seen = mutableMapOf<String, Int>()
        filteredServers.map { server ->
            val base = "${server.id}_${server.streamSource.addonId.orEmpty()}_${server.streamSource.infoHash.orEmpty()}_${server.streamSource.fileIdx ?: -1}_${server.streamSource.url.hashCode()}"
            val count = seen.getOrDefault(base, 0)
            seen[base] = count + 1
            val uniqueKey = if (count == 0) base else "${base}_dup$count"
            uniqueKey to server
        }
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
                items = keyedServers,
                key = { _, entry -> entry.first },
                contentType = { _, _ -> "source_row" }
            ) { index, (_, server) ->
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
                    style = AppTypography.labelMedium.copy(fontSize = 14.sp, fontFeatureSettings = "tnum"),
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
                    .height(HairlineWidth)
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
        modifier = Modifier.width(104.dp)
    ) {
        Text(
            text = formatResolutionBadge(server) ?: "Auto",
            style = AppTypography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
            color = primaryColor,
            maxLines = 1
        )
        Text(
            text = resolveServerTransportBadge(server),
            style = AppTypography.labelSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp, fontFeatureSettings = "tnum"),
            color = secondaryColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
                text = formatTvServerPrimaryTitle(server),
                style = AppTypography.titleSmall.copy(fontSize = 16.sp, fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium),
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (isBestCandidate) {
                Text(
                    text = "Best",
                    style = AppTypography.labelSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp, fontFeatureSettings = "tnum"),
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
            style = AppTypography.labelSmall.copy(fontSize = 14.sp, fontFeatureSettings = "tnum"),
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
                    style = AppTypography.bodyMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
                    color = Color.White.copy(alpha = 0.60f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                    val primaryLabel = when {
                        hasActiveFilterMismatch -> "Reset Filters"
                        isNoProviders && onNavigateToPluginManager != null -> "Open Plugins"
                        else -> "Retry Scan"
                    }
                    val primaryIcon = if (isNoProviders && !hasActiveFilterMismatch && onNavigateToPluginManager != null) LucideIcons.Settings else LucideIcons.Refresh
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
    val firstFocusRequester = remember { FocusRequester() }

    TvModalGlassContainer(
        onDismissRequest = onDismiss,
        maxWidth = 400.dp,
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 20.dp),
        disableWindowBlur = true,
        initialFocusRequester = firstFocusRequester
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = AppTypography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium),
                color = TextPrimary,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            Box(modifier = Modifier.fillMaxWidth().height(HairlineWidth).background(TvHairline))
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

