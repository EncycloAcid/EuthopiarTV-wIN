package com.euthopiar.ui.library

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.relocation.BringIntoViewResponder
import androidx.compose.foundation.relocation.bringIntoViewResponder
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.bitmapConfig
import coil3.request.crossfade
import coil3.request.transformations
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.data.local.PlaybackHistoryEntity
import com.euthopiar.data.repository.Playlist
import com.euthopiar.data.repository.PlaylistItem
import com.euthopiar.ui.components.CardDimensions
import com.euthopiar.ui.components.LocalCardScaleMode
import com.euthopiar.ui.components.LocalSnackbarController
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.LocalTvContentFocusRoute
import com.euthopiar.ui.components.LocalTvFocusRowScope
import com.euthopiar.ui.components.TvCardContinueWatchingSpec
import com.euthopiar.ui.components.TvCardNotchTag
import com.euthopiar.ui.components.TvFocusRowScope
import com.euthopiar.ui.components.TvHeroGlassPillButton
import com.euthopiar.ui.components.TvHorizontalMediaCard
import com.euthopiar.ui.components.TvShowcaseCardFrame
import com.euthopiar.ui.components.buildBottomRoundedNotchPath
import com.euthopiar.ui.components.drawHorizontalCategoryLens
import com.euthopiar.ui.components.rememberHeroFrostedGlassModifier
import com.euthopiar.ui.components.rememberPosterTint
import com.euthopiar.ui.components.rememberTvCardMediaEnrichment
import com.euthopiar.ui.components.rememberTvGlassFocusColors
import com.euthopiar.ui.components.rememberTvHorizontalBringIntoViewSpec
import com.euthopiar.ui.components.tvCategoryDockGlassSurface
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.components.tvHorizontalLeftFeatherFade
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.navigation.LocalTvRailFocusRequester
import com.euthopiar.ui.navigation.LocalTvRailFocused
import com.euthopiar.ui.navigation.NavTab
import com.euthopiar.ui.theme.Accent
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalHeroMoodState
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.euthopiarAmbientTvCanvas
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.theme.rememberHeroMoodGlassColorState
import com.euthopiar.ui.theme.rememberWindowDimensions
import com.euthopiar.ui.util.TrimTransparentTransformation
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * TV-only Library tabs. Downloads is intentionally omitted on Android TV.
 */
enum class TvLibraryTab(val label: String) {
    SAVED("Saved"),
    HISTORY("History"),
    PLAYLISTS("Playlists")
}

private val TV_SAVED_FILTERS = listOf(
    LibraryFilter.ALL,
    LibraryFilter.WATCHLIST,
    LibraryFilter.FAVORITES,
    LibraryFilter.WATCHING,
    LibraryFilter.TO_BE_WATCHED,
    LibraryFilter.COMPLETED
)

private class TvLibraryFocusKeyHolder(var key: String? = null)

private fun LibraryItem.toTvMediaItem(): MediaItem = MediaItem(
    id = mediaId,
    title = title,
    url = "",
    posterUrl = posterUrl,
    backdropUrl = backdropUrl,
    type = mediaType,
    rating = rating?.let { String.format(java.util.Locale.US, "%.1f", it) },
    year = year,
    provider = provider
)

private fun PlaylistItem.toTvMediaItem(): MediaItem = MediaItem(
    id = mediaId,
    title = sanitizeTitle(title),
    url = "",
    posterUrl = posterUrl,
    backdropUrl = backdropUrl,
    type = if (isTvSeries) MediaType.TV_SERIES else MediaType.MOVIE,
    year = year,
    provider = provider
)

private fun LibraryItem.toContinueWatchingSpec(): TvCardContinueWatchingSpec? {
    if (isCompleted || currentPositionMs <= 1000L || durationMs <= 0L) return null
    val remainingMin = ((durationMs - currentPositionMs).coerceAtLeast(0L) / 60_000L).toInt().coerceAtLeast(1)
    val epSub = if (seasonNumber != null && episodeNumber != null) {
        buildString {
            append("S$seasonNumber E$episodeNumber")
            if (!episodeTitle.isNullOrBlank()) append(" · $episodeTitle")
        }
    } else null
    return TvCardContinueWatchingSpec(
        progress = progress,
        minutesLeft = remainingMin,
        episodeSubtitle = epSub
    )
}

private fun LibraryItem.toLibraryNotchTag(): TvCardNotchTag? {
    if (seasonNumber != null && episodeNumber != null) {
        return TvCardNotchTag.EpisodeBadge(
            label = "S$seasonNumber · E$episodeNumber",
            isMovie = false
        )
    }
    return null
}

private fun LibraryFilter.tvDisplayLabel(): String = when (this) {
    LibraryFilter.ALL -> "All"
    LibraryFilter.WATCHLIST -> "Watchlist"
    LibraryFilter.FAVORITES -> "Favorites"
    LibraryFilter.WATCHING -> "Watching"
    LibraryFilter.TO_BE_WATCHED -> "To Watch"
    LibraryFilter.COMPLETED -> "Completed"
    LibraryFilter.HISTORY -> "History"
    LibraryFilter.DOWNLOADS -> "All"
}

private fun LibrarySortOrder.tvShortLabel(): String = when (this) {
    LibrarySortOrder.RECENTLY_ADDED -> "Recent"
    LibrarySortOrder.TITLE -> "A–Z"
    LibrarySortOrder.RELEASE_DATE -> "Release"
}

@Composable
fun TvLibraryScreen(
    viewModel: LibraryViewModel,
    onMediaClick: (mediaId: String, type: MediaType, provider: String?) -> Unit,
    onPlayMedia: (mediaId: String, title: String, epTitle: String?, season: Int?, episode: Int?, type: MediaType, provider: String?, episodeData: String?) -> Unit,
    onExploreClick: (() -> Unit)? = null,
    initialFilter: LibraryFilter? = null,
    modifier: Modifier = Modifier
) {
    val snackbarController = LocalSnackbarController.current
    val items by viewModel.items.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val continueWatchingList by viewModel.continueWatching.collectAsState(initial = emptyList())
    val sortOrder by viewModel.sortOrder.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()

    var activeTab by rememberSaveable {
        mutableStateOf(
            when (initialFilter) {
                LibraryFilter.HISTORY -> TvLibraryTab.HISTORY
                else -> TvLibraryTab.SAVED
            }
        )
    }
    var savedFilterPreference by rememberSaveable {
        mutableStateOf(
            when (initialFilter) {
                LibraryFilter.WATCHLIST,
                LibraryFilter.FAVORITES,
                LibraryFilter.WATCHING,
                LibraryFilter.TO_BE_WATCHED,
                LibraryFilter.COMPLETED -> initialFilter
                else -> LibraryFilter.ALL
            }
        )
    }

    // Keep ViewModel filter synchronized with the active TV tab (never LibraryFilter.DOWNLOADS)
    LaunchedEffect(activeTab, savedFilterPreference) {
        when (activeTab) {
            TvLibraryTab.SAVED -> {
                val safeFilter = if (savedFilterPreference in TV_SAVED_FILTERS) savedFilterPreference else LibraryFilter.ALL
                if (viewModel.selectedFilter.value != safeFilter) {
                    viewModel.selectFilter(safeFilter)
                }
            }
            TvLibraryTab.HISTORY -> {
                if (viewModel.selectedFilter.value != LibraryFilter.HISTORY) {
                    viewModel.selectFilter(LibraryFilter.HISTORY)
                }
            }
            TvLibraryTab.PLAYLISTS -> Unit
        }
    }

    // Strip any synthetic download-only items on TV
    val tvFilteredItems = remember(items) {
        items.filterNot { it.id.startsWith("download_") }
    }
    val continueWatchingItem = remember(continueWatchingList) {
        continueWatchingList.firstOrNull { !it.isCompleted && it.currentPositionMs > 1000L }
    }

    TvLibraryScreenContent(
        activeTab = activeTab,
        savedFilter = savedFilterPreference,
        sortOrder = sortOrder,
        items = tvFilteredItems,
        continueWatchingItem = continueWatchingItem,
        playlists = playlists,
        onSelectTab = { tab -> activeTab = tab },
        onSelectSavedFilter = { filter ->
            val safe = if (filter in TV_SAVED_FILTERS) filter else LibraryFilter.ALL
            savedFilterPreference = safe
            viewModel.selectFilter(safe)
        },
        onSelectSortOrder = { order -> viewModel.setSortOrder(order) },
        onResetSavedRefine = {
            savedFilterPreference = LibraryFilter.ALL
            viewModel.selectFilter(LibraryFilter.ALL)
            viewModel.setSortOrder(LibrarySortOrder.RECENTLY_ADDED)
        },
        onMediaClick = onMediaClick,
        onPlayMedia = onPlayMedia,
        onToggleFavorite = { mediaId -> viewModel.toggleFavorite(mediaId) },
        onMarkCompleted = { item -> viewModel.markAsCompleted(item) },
        onMoveToToBeWatched = { item -> viewModel.moveToToBeWatched(item) },
        onRemoveItem = { item ->
            viewModel.removeFromCurrentFilterWithUndo(listOf(item)) { undo ->
                snackbarController.show(
                    message = "Removed \"${item.title}\"",
                    actionLabel = "Undo",
                    onAction = undo
                )
            }
        },
        onClearHistory = {
            viewModel.clearHistoryWithUndo { undo ->
                snackbarController.show(
                    message = "Watch history cleared",
                    actionLabel = "Undo",
                    onAction = undo
                )
            }
        },
        onCreatePlaylist = { title ->
            viewModel.createPlaylist(title)
            snackbarController.show("Created \"$title\"")
        },
        onDeletePlaylist = { playlist ->
            viewModel.deletePlaylist(playlist.id)
            snackbarController.show("Deleted \"${playlist.title}\"")
        },
        onRemoveFromPlaylist = { playlistId, item ->
            viewModel.removeItemFromPlaylist(playlistId, item.uniqueKey)
            snackbarController.show("Removed \"${sanitizeTitle(item.title)}\"")
        },
        onExploreClick = onExploreClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
internal fun TvLibraryScreenContent(
    activeTab: TvLibraryTab,
    savedFilter: LibraryFilter,
    sortOrder: LibrarySortOrder,
    items: List<LibraryItem>,
    continueWatchingItem: PlaybackHistoryEntity?,
    playlists: List<Playlist>,
    onSelectTab: (TvLibraryTab) -> Unit,
    onSelectSavedFilter: (LibraryFilter) -> Unit,
    onSelectSortOrder: (LibrarySortOrder) -> Unit,
    onResetSavedRefine: () -> Unit,
    onMediaClick: (mediaId: String, type: MediaType, provider: String?) -> Unit,
    onPlayMedia: (mediaId: String, title: String, epTitle: String?, season: Int?, episode: Int?, type: MediaType, provider: String?, episodeData: String?) -> Unit,
    onToggleFavorite: (mediaId: String) -> Unit,
    onMarkCompleted: (LibraryItem) -> Unit,
    onMoveToToBeWatched: (LibraryItem) -> Unit,
    onRemoveItem: (LibraryItem) -> Unit,
    onClearHistory: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    onRemoveFromPlaylist: (playlistId: String, PlaylistItem) -> Unit,
    onExploreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val windowInfo = LocalWindowInfo.current
    val windowDimensions = rememberWindowDimensions()
    val isAmoled = LocalAmoledMode.current
    val reduceMotion = LocalReduceMotion.current
    val railFocusRequester = LocalTvRailFocusRequester.current

    val startInset = Dimens.tvRailShowcaseStartInset
    val endInset = windowDimensions.horizontalMargin

    val savedListState = rememberLazyListState()
    val historyListState = rememberLazyListState()
    val playlistsListState = rememberLazyListState()
    val listState = when (activeTab) {
        TvLibraryTab.SAVED -> savedListState
        TvLibraryTab.HISTORY -> historyListState
        TvLibraryTab.PLAYLISTS -> playlistsListState
    }
    val libraryHazeState = rememberHazeState()
    val canvasHazeState = libraryHazeState
    val notchFocusRequester = remember { FocusRequester() }
    val utilityFocusRequester = remember { FocusRequester() }
    val firstContentFocusRequester = remember { FocusRequester() }
    val continueHeroResumeFocusRequester = remember { FocusRequester() }
    var isContinueHeroAttached by remember { mutableStateOf(false) }
    val scrollCoroutineScope = rememberCoroutineScope()
    val isRailFocusedState = LocalTvRailFocused.current
    val density = LocalDensity.current

    var selectedPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastOpenedPlaylistId by remember { mutableStateOf<String?>(null) }
    val playlistCardRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val activePlaylist = remember(playlists, selectedPlaylistId) {
        selectedPlaylistId?.let { id -> playlists.firstOrNull { it.id == id } }
    }
    LaunchedEffect(activePlaylist, selectedPlaylistId) {
        if (selectedPlaylistId != null && activePlaylist == null) {
            selectedPlaylistId = null
        }
    }

    val closePlaylistAndRestoreFocus: () -> Unit = {
        val returnId = selectedPlaylistId ?: lastOpenedPlaylistId
        selectedPlaylistId = null
        scrollCoroutineScope.launch {
            withFrameNanos { }
            withFrameNanos { }
            val restored = returnId?.let { id ->
                playlistCardRequesters[id]?.let { req -> runCatching { req.requestFocus(); true }.getOrDefault(false) }
            } ?: false
            if (!restored) {
                runCatching { notchFocusRequester.requestFocus() }
            }
        }
    }

    var showRefineDialog by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var pendingDeletePlaylist by remember { mutableStateOf<Playlist?>(null) }
    var quickActionItem by remember { mutableStateOf<LibraryItem?>(null) }
    var quickActionPlaylistItem by remember { mutableStateOf<Pair<Playlist, PlaylistItem>?>(null) }

    val focusMemory = LocalTvContentFocusMemory.current
    val focusRoute = LocalTvContentFocusRoute.current ?: NavTab.LIBRARY.route
    val lastFocusedKeyHolder = remember { TvLibraryFocusKeyHolder() }
    val recordFocusedKey: (String) -> Unit = remember {
        { key -> lastFocusedKeyHolder.key = key }
    }

    var hasRequestedInitialFocus by rememberSaveable { mutableStateOf(false) }
    val pendingRestoreVersion = focusMemory?.pendingRestoreVersion(focusRoute) ?: 0
    var focusRestoreTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        if (!hasRequestedInitialFocus &&
            !isRailFocusedState.value &&
            focusMemory?.isPendingRestore(focusRoute) != true &&
            focusMemory?.hasSavedFocusTarget(focusRoute) != true
        ) {
            hasRequestedInitialFocus = true
            for (attempt in 0 until 12) {
                withFrameNanos { }
                if (isRailFocusedState.value) break
                val focused = try {
                    notchFocusRequester.requestFocus()
                    true
                } catch (_: Throwable) {
                    false
                }
                if (focused) break
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        var wasPaused = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> wasPaused = true
                Lifecycle.Event.ON_RESUME -> {
                    if (wasPaused) {
                        wasPaused = false
                        focusMemory?.markPendingRestore(focusRoute)
                        focusRestoreTrigger++
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(pendingRestoreVersion, focusRestoreTrigger, windowInfo.isWindowFocused) {
        val mem = focusMemory ?: return@LaunchedEffect
        if (!windowInfo.isWindowFocused) return@LaunchedEffect
        if (!mem.isPendingRestore(focusRoute) && focusRestoreTrigger == 0) return@LaunchedEffect
        withFrameNanos { }
        var restored = mem.tryRestoreExactForRoute(focusRoute)
        var attempts = 0
        while (!restored && attempts < 10) {
            withFrameNanos { }
            restored = mem.tryRestoreExactForRoute(focusRoute)
            attempts++
        }
        if (!restored && !mem.restoreFallbackForRoute(focusRoute)) {
            runCatching { notchFocusRequester.requestFocus() }
            mem.clearPendingRestore(focusRoute)
        }
    }

    val anyDialogOpen = showRefineDialog ||
        showCreatePlaylistDialog ||
        showClearHistoryDialog ||
        pendingDeletePlaylist != null ||
        quickActionItem != null ||
        quickActionPlaylistItem != null

    BackHandler(enabled = !anyDialogOpen && activePlaylist != null) {
        closePlaylistAndRestoreFocus()
    }

    // Live Ambient Mood Sync from focused card (or first available item)
    var focusedMoodId by remember { mutableStateOf<String?>(null) }
    var focusedMoodUrl by remember { mutableStateOf<String?>(null) }

    val fallbackMoodPair = remember(activeTab, activePlaylist, items, continueWatchingItem, playlists) {
        when {
            activePlaylist != null -> {
                val first = activePlaylist.items.firstOrNull()
                first?.let { "pl_item_${it.mediaId}" to (it.backdropUrl ?: it.posterUrl) }
            }
            activeTab == TvLibraryTab.PLAYLISTS -> {
                val first = playlists.firstOrNull()?.items?.firstOrNull()
                first?.let { "pl_${it.mediaId}" to (it.backdropUrl ?: it.posterUrl) }
            }
            activeTab == TvLibraryTab.SAVED && savedFilter == LibraryFilter.ALL && continueWatchingItem != null -> {
                "cw_${continueWatchingItem.mediaId}" to (continueWatchingItem.backdropUrl ?: continueWatchingItem.posterUrl)
            }
            else -> {
                val first = items.firstOrNull()
                first?.let { "lib_${it.mediaId}" to (it.backdropUrl ?: it.posterUrl) }
            }
        }
    }
    val effectiveMoodId = focusedMoodId ?: fallbackMoodPair?.first
    val effectiveMoodUrl = focusedMoodUrl ?: fallbackMoodPair?.second
    var debouncedMoodPair by remember { mutableStateOf<Pair<String?, String?>>(effectiveMoodId to effectiveMoodUrl) }
    LaunchedEffect(effectiveMoodId, effectiveMoodUrl) {
        if (debouncedMoodPair.first == null && effectiveMoodId != null) {
            debouncedMoodPair = effectiveMoodId to effectiveMoodUrl
        } else {
            delay(280L)
            debouncedMoodPair = effectiveMoodId to effectiveMoodUrl
        }
    }
    val settledMoodId = debouncedMoodPair.first
    val settledMoodUrl = debouncedMoodPair.second

    val extractedMood = if (settledMoodId != null && !settledMoodUrl.isNullOrBlank()) {
        rememberPosterTint(
            itemId = "tv_library_mood:$settledMoodId",
            imageUrl = settledMoodUrl,
            fallbackColor = Color(0xFF282652)
        )
    } else {
        Color(0xFF282652)
    }
    val heroMoodState = LocalHeroMoodState.current
    LaunchedEffect(extractedMood) {
        heroMoodState.targetColor = extractedMood
    }
    val moodColorState = rememberHeroMoodGlassColorState(label = "tvLibraryMood")
    val moodColor = extractedMood

    val hasSavedFilterOverride = savedFilter != LibraryFilter.ALL
    val hasSortOverride = sortOrder != LibrarySortOrder.RECENTLY_ADDED
    val refineActiveCount = (if (hasSavedFilterOverride) 1 else 0) + (if (hasSortOverride) 1 else 0)

    val defaultBringIntoViewSpec = LocalBringIntoViewSpec.current
    val notchClearancePx = with(density) { 82.dp.toPx() }
    val detailTopClearancePx = with(density) { 32.dp.toPx() }
    val bottomClearancePx = with(density) { 36.dp.toPx() }
    val tvLibraryBringIntoViewSpec = remember(defaultBringIntoViewSpec, notchClearancePx, bottomClearancePx) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                if (size > 0f && containerSize > 0f && size <= containerSize) {
                    val bottomEdge = containerSize - bottomClearancePx
                    return when {
                        offset < notchClearancePx -> offset - notchClearancePx
                        offset + size > bottomEdge -> (offset + size) - bottomEdge
                        else -> 0f
                    }
                }
                return defaultBringIntoViewSpec.calculateScrollDistance(offset, size, containerSize)
            }
        }
    }
    val playlistDetailBringIntoViewSpec = remember(defaultBringIntoViewSpec, detailTopClearancePx, bottomClearancePx) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                if (size > 0f && containerSize > 0f && size <= containerSize) {
                    val bottomEdge = containerSize - bottomClearancePx
                    return when {
                        offset < detailTopClearancePx -> offset - detailTopClearancePx
                        offset + size > bottomEdge -> (offset + size) - bottomEdge
                        else -> 0f
                    }
                }
                return defaultBringIntoViewSpec.calculateScrollDistance(offset, size, containerSize)
            }
        }
    }

    LaunchedEffect(activeTab) {
        runCatching { listState.scrollToItem(0) }
    }

    val horizontalRowBringIntoViewSpec = rememberTvHorizontalBringIntoViewSpec(
        leadingClearance = startInset,
        trailingClearance = endInset
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .focusProperties {
                enter = { notchFocusRequester }
            }
            .focusGroup()
            .testTag("tv_library_screen")
    ) {
        val gridGap = 18.dp
        val gridAvailableWidth = (maxWidth - startInset - endInset).coerceAtLeast(360.dp)
        val gridCardWidth = ((gridAvailableWidth - gridGap * 2) / 3f).coerceAtLeast(160.dp)
        val gridCardHeight = gridCardWidth * 9f / 16f
        val gridCardCornerRadius = CardDimensions.tvShowcaseCornerRadius(LocalCardScaleMode.current)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = libraryHazeState)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .euthopiarAmbientTvCanvas(isAmoled = isAmoled, accentTintProvider = { moodColorState.value })
            )
            AnimatedContent(
                targetState = activePlaylist,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else if (targetState != null) {
                        (fadeIn(tween(210, easing = LinearOutSlowInEasing)) +
                            slideInHorizontally(tween(220, easing = LinearOutSlowInEasing)) { it / 18 })
                            .togetherWith(fadeOut(tween(130, easing = FastOutSlowInEasing)))
                    } else {
                        (fadeIn(tween(190, easing = LinearOutSlowInEasing)) +
                            slideInHorizontally(tween(200, easing = LinearOutSlowInEasing)) { -it / 20 })
                            .togetherWith(fadeOut(tween(130, easing = FastOutSlowInEasing)))
                    }
                },
                label = "tvLibraryPlaylistTransition",
                modifier = Modifier.fillMaxSize()
            ) { playlistDetail ->
            if (playlistDetail != null) {
                TvLibraryPlaylistDetailContent(
                    playlist = playlistDetail,
                    moodColor = moodColor,
                    isAmoled = isAmoled,
                    hazeState = canvasHazeState,
                    reduceMotion = reduceMotion,
                    startInset = startInset,
                    endInset = endInset,
                    gridGap = gridGap,
                    cardWidth = gridCardWidth,
                    cardHeight = gridCardHeight,
                    cornerRadius = gridCardCornerRadius,
                    railFocusRequester = railFocusRequester,
                    bringIntoViewSpec = playlistDetailBringIntoViewSpec,
                    onBack = closePlaylistAndRestoreFocus,
                    onDeletePlaylist = { pendingDeletePlaylist = playlistDetail },
                    onItemFocus = { item ->
                        focusedMoodId = "pl_item_${item.mediaId}"
                        focusedMoodUrl = item.backdropUrl ?: item.posterUrl
                        recordFocusedKey("library:playlist:${playlistDetail.id}:${item.uniqueKey}")
                    },
                    onItemClick = { item ->
                        onMediaClick(
                            item.mediaId,
                            if (item.isTvSeries) MediaType.TV_SERIES else MediaType.MOVIE,
                            item.provider
                        )
                    },
                    onItemLongClick = { item ->
                        quickActionPlaylistItem = playlistDetail to item
                    }
                )
            } else {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(snap()) togetherWith fadeOut(snap())
                        } else {
                            fadeIn(tween(170, easing = LinearOutSlowInEasing)) togetherWith
                                fadeOut(tween(110, easing = FastOutSlowInEasing))
                        }
                    },
                    label = "tvLibraryTabTransition",
                    modifier = Modifier.fillMaxSize()
                ) { renderedTab ->
                val tabListState = when (renderedTab) {
                    TvLibraryTab.SAVED -> savedListState
                    TvLibraryTab.HISTORY -> historyListState
                    TvLibraryTab.PLAYLISTS -> playlistsListState
                }
                CompositionLocalProvider(LocalBringIntoViewSpec provides tvLibraryBringIntoViewSpec) {
                    LazyColumn(
                        state = tabListState,
                        contentPadding = PaddingValues(top = 82.dp, bottom = 56.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .focusRequester(firstContentFocusRequester)
                            .focusRestorer()
                            .focusGroup()
                            .testTag("tv_library_lazy_column")
                    ) {
                        when (renderedTab) {
                            TvLibraryTab.SAVED -> {
                                if (refineActiveCount > 0) {
                                    item(key = "tv_library_active_filters") {
                                        TvLibraryActiveRefineStrip(
                                            savedFilter = savedFilter,
                                            sortOrder = sortOrder,
                                            startInset = startInset,
                                            endInset = endInset,
                                            reduceMotion = reduceMotion,
                                            bringIntoViewSpec = horizontalRowBringIntoViewSpec,
                                            upFocusRequester = notchFocusRequester,
                                            onClearFilter = { onSelectSavedFilter(LibraryFilter.ALL) },
                                            onClearSort = { onSelectSortOrder(LibrarySortOrder.RECENTLY_ADDED) },
                                            onResetAll = onResetSavedRefine,
                                            onFocused = recordFocusedKey
                                        )
                                    }
                                }

                                if (savedFilter == LibraryFilter.ALL && continueWatchingItem != null) {
                                    item(key = "tv_library_continue_card") {
                                        DisposableEffect(Unit) {
                                            isContinueHeroAttached = true
                                            onDispose { isContinueHeroAttached = false }
                                        }
                                        TvLibraryContinueHeroCard(
                                            entity = continueWatchingItem,
                                            moodColor = moodColor,
                                            isAmoled = isAmoled,
                                            hazeState = canvasHazeState,
                                            reduceMotion = reduceMotion,
                                            startInset = startInset,
                                            endInset = endInset,
                                            resumeFocusRequester = continueHeroResumeFocusRequester,
                                            upFocusRequester = if (refineActiveCount == 0) notchFocusRequester else null,
                                            railFocusRequester = railFocusRequester,
                                            onFocused = { key ->
                                                focusedMoodId = "cw_${continueWatchingItem.mediaId}"
                                                focusedMoodUrl = continueWatchingItem.backdropUrl ?: continueWatchingItem.posterUrl
                                                recordFocusedKey(key)
                                                if (savedListState.firstVisibleItemIndex > 0 || savedListState.firstVisibleItemScrollOffset > 0) {
                                                    scrollCoroutineScope.launch {
                                                        runCatching { savedListState.animateScrollToItem(0) }
                                                    }
                                                }
                                            },
                                            onResume = {
                                                val resolvedType = continueWatchingItem.mediaType?.let {
                                                    try { MediaType.valueOf(it) } catch (_: Exception) { null }
                                                } ?: if (continueWatchingItem.seasonNumber != null || continueWatchingItem.episodeNumber != null) {
                                                    MediaType.TV_SERIES
                                                } else {
                                                    MediaType.MOVIE
                                                }
                                                onPlayMedia(
                                                    continueWatchingItem.mediaId,
                                                    sanitizeTitle(continueWatchingItem.title),
                                                    continueWatchingItem.episodeTitle?.let { sanitizeTitle(it) },
                                                    continueWatchingItem.seasonNumber,
                                                    continueWatchingItem.episodeNumber,
                                                    resolvedType,
                                                    continueWatchingItem.provider,
                                                    continueWatchingItem.episodeData
                                                )
                                            },
                                            onDetails = {
                                                val resolvedType = continueWatchingItem.mediaType?.let {
                                                    try { MediaType.valueOf(it) } catch (_: Exception) { null }
                                                } ?: if (continueWatchingItem.seasonNumber != null || continueWatchingItem.episodeNumber != null) {
                                                    MediaType.TV_SERIES
                                                } else {
                                                    MediaType.MOVIE
                                                }
                                                onMediaClick(
                                                    continueWatchingItem.mediaId,
                                                    resolvedType,
                                                    continueWatchingItem.provider
                                                )
                                            }
                                        )
                                    }
                                }

                                item(key = "tv_library_saved_header") {
                                    val sectionTitle = if (savedFilter == LibraryFilter.ALL) {
                                        "Saved Collection"
                                    } else {
                                        savedFilter.tvDisplayLabel()
                                    }
                                    TvLibrarySectionTitleRow(
                                        title = sectionTitle,
                                        countLabel = "${items.size} ${if (items.size == 1) "TITLE" else "TITLES"}",
                                        hint = if (items.isNotEmpty()) "Hold OK for actions" else null,
                                        startInset = startInset,
                                        endInset = endInset
                                    )
                                }

                                if (items.isEmpty()) {
                                    item(key = "tv_library_saved_empty") {
                                        TvLibraryEmptyCard(
                                            icon = Icons.Outlined.VideoLibrary,
                                            title = if (refineActiveCount > 0) {
                                                "No titles in ${savedFilter.tvDisplayLabel()}"
                                            } else {
                                                "Your library is empty"
                                            },
                                            subtitle = if (refineActiveCount > 0) {
                                                "Try switching filters or clearing your active refinement."
                                            } else {
                                                "Add movies and shows from Home or Search to build your collection."
                                            },
                                            primaryLabel = if (refineActiveCount > 0) "Reset Filters" else "Explore Catalog",
                                            primaryIcon = if (refineActiveCount > 0) Icons.Outlined.Close else Icons.Outlined.Explore,
                                            onPrimaryClick = {
                                                if (refineActiveCount > 0) {
                                                    onResetSavedRefine()
                                                } else {
                                                    onExploreClick?.invoke()
                                                }
                                            },
                                            moodColor = moodColor,
                                            isAmoled = isAmoled,
                                            hazeState = canvasHazeState,
                                            reduceMotion = reduceMotion,
                                            startInset = startInset,
                                            endInset = endInset,
                                            upFocusRequester = if (refineActiveCount == 0 && continueWatchingItem == null) notchFocusRequester else null,
                                            railFocusRequester = railFocusRequester
                                        )
                                    }
                                } else {
                                    val hasContinueAbove = savedFilter == LibraryFilter.ALL && continueWatchingItem != null
                                    val rows = items.chunked(3)
                                    itemsIndexed(
                                        items = rows,
                                        key = { idx, row -> "lib_saved_row_${idx}_${row.firstOrNull()?.id ?: ""}" }
                                    ) { rowIndex, rowItems ->
                                        TvLibraryThreeColumnGridRow(
                                            rowItems = rowItems,
                                            rowKey = "library:saved:$rowIndex",
                                            lazyItemKey = "lib_saved_row_${rowIndex}_${rowItems.firstOrNull()?.id ?: ""}",
                                            startInset = startInset,
                                            endInset = endInset,
                                            gridGap = gridGap,
                                            cardWidth = gridCardWidth,
                                            cardHeight = gridCardHeight,
                                            cornerRadius = gridCardCornerRadius,
                                            showProgress = true,
                                            upFocusRequester = when {
                                                rowIndex == 0 && !hasContinueAbove && refineActiveCount == 0 -> notchFocusRequester
                                                else -> null
                                            },
                                            onUpOverride = if (rowIndex == 0 && hasContinueAbove) {
                                                {
                                                    scrollCoroutineScope.launch {
                                                        if (savedListState.firstVisibleItemIndex > 0 || savedListState.firstVisibleItemScrollOffset > 0) {
                                                            runCatching { savedListState.animateScrollToItem(0) }
                                                            withFrameNanos { }
                                                        }
                                                        runCatching { continueHeroResumeFocusRequester.requestFocus() }
                                                    }
                                                }
                                            } else null,
                                            railFocusRequester = railFocusRequester,
                                            onItemFocus = { item ->
                                                focusedMoodId = "lib_${item.mediaId}"
                                                focusedMoodUrl = item.backdropUrl ?: item.posterUrl
                                                recordFocusedKey("library:saved:${item.id}")
                                            },
                                            onItemClick = { item ->
                                                onMediaClick(item.mediaId, item.mediaType, item.provider)
                                            },
                                            onItemLongClick = { item ->
                                                quickActionItem = item
                                            }
                                        )
                                    }
                                }
                            }

                            TvLibraryTab.HISTORY -> {
                                item(key = "tv_library_history_header") {
                                    TvLibrarySectionTitleRow(
                                        title = "Watch History",
                                        countLabel = "${items.size} ${if (items.size == 1) "TITLE" else "TITLES"}",
                                        hint = if (items.isNotEmpty()) "Hold OK for actions" else null,
                                        startInset = startInset,
                                        endInset = endInset
                                    )
                                }

                                if (items.isEmpty()) {
                                    item(key = "tv_library_history_empty") {
                                        TvLibraryEmptyCard(
                                            icon = Icons.Outlined.History,
                                            title = "No watch history yet",
                                            subtitle = "Movies and episodes you stream will appear here so you can pick up right where you left off.",
                                            primaryLabel = "Explore Catalog",
                                            primaryIcon = Icons.Outlined.Explore,
                                            onPrimaryClick = { onExploreClick?.invoke() },
                                            moodColor = moodColor,
                                            isAmoled = isAmoled,
                                            hazeState = canvasHazeState,
                                            reduceMotion = reduceMotion,
                                            startInset = startInset,
                                            endInset = endInset,
                                            upFocusRequester = notchFocusRequester,
                                            railFocusRequester = railFocusRequester
                                        )
                                    }
                                } else {
                                    val rows = items.chunked(3)
                                    itemsIndexed(
                                        items = rows,
                                        key = { idx, row -> "lib_history_row_${idx}_${row.firstOrNull()?.id ?: ""}" }
                                    ) { rowIndex, rowItems ->
                                        TvLibraryThreeColumnGridRow(
                                            rowItems = rowItems,
                                            rowKey = "library:history:$rowIndex",
                                            lazyItemKey = "lib_history_row_${rowIndex}_${rowItems.firstOrNull()?.id ?: ""}",
                                            startInset = startInset,
                                            endInset = endInset,
                                            gridGap = gridGap,
                                            cardWidth = gridCardWidth,
                                            cardHeight = gridCardHeight,
                                            cornerRadius = gridCardCornerRadius,
                                            showProgress = true,
                                            upFocusRequester = if (rowIndex == 0) notchFocusRequester else null,
                                            railFocusRequester = railFocusRequester,
                                            onItemFocus = { item ->
                                                focusedMoodId = "hist_${item.mediaId}"
                                                focusedMoodUrl = item.backdropUrl ?: item.posterUrl
                                                recordFocusedKey("library:history:${item.id}")
                                            },
                                            onItemClick = { item ->
                                                onMediaClick(item.mediaId, item.mediaType, item.provider)
                                            },
                                            onItemLongClick = { item ->
                                                quickActionItem = item
                                            }
                                        )
                                    }
                                }
                            }

                            TvLibraryTab.PLAYLISTS -> {
                                item(key = "tv_library_playlists_header") {
                                    TvLibrarySectionTitleRow(
                                        title = "Playlists",
                                        countLabel = "${playlists.size} ${if (playlists.size == 1) "COLLECTION" else "COLLECTIONS"}",
                                        hint = "Select a playlist or create a new one above",
                                        startInset = startInset,
                                        endInset = endInset
                                    )
                                }

                                if (playlists.isEmpty()) {
                                    item(key = "tv_library_playlists_empty") {
                                        TvLibraryEmptyCard(
                                            icon = Icons.AutoMirrored.Outlined.PlaylistPlay,
                                            title = "No playlists yet",
                                            subtitle = "Organize favorite franchises, movie nights, or comfort shows into custom collections.",
                                            primaryLabel = "Create Playlist",
                                            primaryIcon = Icons.Outlined.Add,
                                            onPrimaryClick = { showCreatePlaylistDialog = true },
                                            moodColor = moodColor,
                                            isAmoled = isAmoled,
                                            hazeState = canvasHazeState,
                                            reduceMotion = reduceMotion,
                                            startInset = startInset,
                                            endInset = endInset,
                                            upFocusRequester = notchFocusRequester,
                                            railFocusRequester = railFocusRequester
                                        )
                                    }
                                } else {
                                    val playlistRows = playlists.chunked(3)
                                    itemsIndexed(
                                        items = playlistRows,
                                        key = { idx, row -> "lib_pl_row_${idx}_${row.firstOrNull()?.id ?: ""}" }
                                    ) { rowIndex, rowPlaylists ->
                                        CompositionLocalProvider(
                                            LocalTvFocusRowScope provides TvFocusRowScope(
                                                rowKey = "library:playlists:$rowIndex",
                                                lazyItemKey = "lib_pl_row_${rowIndex}_${rowPlaylists.firstOrNull()?.id ?: ""}"
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = startInset, end = endInset, bottom = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(gridGap),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                rowPlaylists.forEachIndexed { colIndex, playlist ->
                                                    key(playlist.id) {
                                                        val cardRequester = remember(playlist.id) {
                                                            playlistCardRequesters.getOrPut(playlist.id) { FocusRequester() }
                                                        }
                                                        TvLibraryPlaylistCard(
                                                            playlist = playlist,
                                                            cardWidth = gridCardWidth,
                                                            cardHeight = gridCardHeight,
                                                            cornerRadius = gridCardCornerRadius,
                                                            leftFocusRequester = if (colIndex == 0) railFocusRequester else null,
                                                            upFocusRequester = if (rowIndex == 0) notchFocusRequester else null,
                                                            onFocus = {
                                                                val lead = playlist.items.firstOrNull()
                                                                if (lead != null) {
                                                                    focusedMoodId = "pl_${lead.mediaId}"
                                                                    focusedMoodUrl = lead.backdropUrl ?: lead.posterUrl
                                                                }
                                                                recordFocusedKey("library:playlist:${playlist.id}")
                                                            },
                                                            onClick = {
                                                                lastOpenedPlaylistId = playlist.id
                                                                selectedPlaylistId = playlist.id
                                                            },
                                                            onLongClick = if (!playlist.isSystem) {
                                                                { pendingDeletePlaylist = playlist }
                                                            } else null,
                                                            modifier = Modifier.focusRequester(cardRequester)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
        }

        // TOP-FLUSH LIQUID GLASS LIBRARY NOTCH (Smoothly hides while viewing an individual playlist detail)
        AnimatedVisibility(
            visible = activePlaylist == null,
            enter = if (reduceMotion) fadeIn(snap()) else fadeIn(tween(180, easing = LinearOutSlowInEasing)) +
                slideInVertically(tween(190, easing = LinearOutSlowInEasing)) { -it / 2 },
            exit = if (reduceMotion) fadeOut(snap()) else fadeOut(tween(120, easing = FastOutSlowInEasing)) +
                slideOutVertically(tween(130, easing = FastOutSlowInEasing)) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(20f)
        ) {
            TvLibraryTopNotchDock(
                activeTab = activeTab,
                refineActiveCount = refineActiveCount,
                hasHistoryItems = activeTab == TvLibraryTab.HISTORY && items.isNotEmpty(),
                moodColor = moodColor,
                isAmoled = isAmoled,
                hazeState = libraryHazeState,
                reduceMotion = reduceMotion,
                entryFocusRequester = notchFocusRequester,
                utilityFocusRequester = utilityFocusRequester,
                downFocusRequester = firstContentFocusRequester,
                railFocusRequester = railFocusRequester,
                onSelectTab = { tab ->
                    onSelectTab(tab)
                },
                onUtilityClick = {
                    when (activeTab) {
                        TvLibraryTab.SAVED -> showRefineDialog = true
                        TvLibraryTab.HISTORY -> showClearHistoryDialog = true
                        TvLibraryTab.PLAYLISTS -> showCreatePlaylistDialog = true
                    }
                }
            )
        }

        TvLibraryDialogsOverlay(
            activeTab = activeTab,
            savedFilter = savedFilter,
            sortOrder = sortOrder,
            itemsCount = items.size,
            refineActiveCount = refineActiveCount,
            moodColor = moodColor,
            isAmoled = isAmoled,
            reduceMotion = reduceMotion,
            showRefineDialog = showRefineDialog,
            showCreatePlaylistDialog = showCreatePlaylistDialog,
            showClearHistoryDialog = showClearHistoryDialog,
            pendingDeletePlaylist = pendingDeletePlaylist,
            quickActionItem = quickActionItem,
            quickActionPlaylistItem = quickActionPlaylistItem,
            notchFocusRequester = notchFocusRequester,
            utilityFocusRequester = utilityFocusRequester,
            onDismissRefine = { showRefineDialog = false },
            onSelectSavedFilter = onSelectSavedFilter,
            onSelectSortOrder = onSelectSortOrder,
            onResetSavedRefine = onResetSavedRefine,
            onDismissCreatePlaylist = { showCreatePlaylistDialog = false },
            onCreatePlaylist = onCreatePlaylist,
            onDismissClearHistory = { showClearHistoryDialog = false },
            onClearHistory = onClearHistory,
            onDismissDeletePlaylist = { pendingDeletePlaylist = null },
            onConfirmDeletePlaylist = { playlistToDelete ->
                pendingDeletePlaylist = null
                if (selectedPlaylistId == playlistToDelete.id) {
                    selectedPlaylistId = null
                }
                onDeletePlaylist(playlistToDelete)
            },
            onDismissQuickAction = { quickActionItem = null },
            onDismissQuickActionPlaylist = { quickActionPlaylistItem = null },
            onMediaClick = onMediaClick,
            onPlayMedia = onPlayMedia,
            onToggleFavorite = onToggleFavorite,
            onMarkCompleted = onMarkCompleted,
            onMoveToToBeWatched = onMoveToToBeWatched,
            onRemoveItem = onRemoveItem,
            onRemoveFromPlaylist = onRemoveFromPlaylist
        )
    }
}

@Composable
private fun TvLibraryDialogsOverlay(
    activeTab: TvLibraryTab,
    savedFilter: LibraryFilter,
    sortOrder: LibrarySortOrder,
    itemsCount: Int,
    refineActiveCount: Int,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    showRefineDialog: Boolean,
    showCreatePlaylistDialog: Boolean,
    showClearHistoryDialog: Boolean,
    pendingDeletePlaylist: Playlist?,
    quickActionItem: LibraryItem?,
    quickActionPlaylistItem: Pair<Playlist, PlaylistItem>?,
    notchFocusRequester: FocusRequester,
    utilityFocusRequester: FocusRequester,
    onDismissRefine: () -> Unit,
    onSelectSavedFilter: (LibraryFilter) -> Unit,
    onSelectSortOrder: (LibrarySortOrder) -> Unit,
    onResetSavedRefine: () -> Unit,
    onDismissCreatePlaylist: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDismissClearHistory: () -> Unit,
    onClearHistory: () -> Unit,
    onDismissDeletePlaylist: () -> Unit,
    onConfirmDeletePlaylist: (Playlist) -> Unit,
    onDismissQuickAction: () -> Unit,
    onDismissQuickActionPlaylist: () -> Unit,
    onMediaClick: (String, MediaType, String?) -> Unit,
    onPlayMedia: (String, String, String?, Int?, Int?, MediaType, String?, String?) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMarkCompleted: (LibraryItem) -> Unit,
    onMoveToToBeWatched: (LibraryItem) -> Unit,
    onRemoveItem: (LibraryItem) -> Unit,
    onRemoveFromPlaylist: (String, PlaylistItem) -> Unit
) {
    if (showRefineDialog) {
        TvLibraryRefineDialog(
            selectedFilter = savedFilter,
            selectedSort = sortOrder,
            liveCount = itemsCount,
            activeCount = refineActiveCount,
            moodColor = moodColor,
            isAmoled = isAmoled,
            reduceMotion = reduceMotion,
            onSelectFilter = onSelectSavedFilter,
            onSelectSort = onSelectSortOrder,
            onReset = onResetSavedRefine,
            onDismiss = {
                onDismissRefine()
                runCatching { utilityFocusRequester.requestFocus() }
            }
        )
    }

    if (showCreatePlaylistDialog) {
        TvCreatePlaylistDialog(
            moodColor = moodColor,
            isAmoled = isAmoled,
            reduceMotion = reduceMotion,
            onCreate = { name ->
                onCreatePlaylist(name)
                onDismissCreatePlaylist()
                runCatching { utilityFocusRequester.requestFocus() }
            },
            onDismiss = {
                onDismissCreatePlaylist()
                runCatching { utilityFocusRequester.requestFocus() }
            }
        )
    }

    if (showClearHistoryDialog) {
        TvLibraryConfirmDialog(
            eyebrow = "WATCH HISTORY",
            title = "Clear all watch history?",
            message = "Your recent playback entries will be removed. You can still undo immediately afterward.",
            confirmLabel = "Clear History",
            moodColor = moodColor,
            isAmoled = isAmoled,
            reduceMotion = reduceMotion,
            onConfirm = {
                onDismissClearHistory()
                onClearHistory()
                runCatching { notchFocusRequester.requestFocus() }
            },
            onDismiss = {
                onDismissClearHistory()
                runCatching { utilityFocusRequester.requestFocus() }
            }
        )
    }

    pendingDeletePlaylist?.let { playlistToDelete ->
        TvLibraryConfirmDialog(
            eyebrow = "PLAYLIST",
            title = "Delete \"${playlistToDelete.title}\"?",
            message = "This removes the playlist collection. Your saved titles in Watchlist remain untouched.",
            confirmLabel = "Delete Playlist",
            moodColor = moodColor,
            isAmoled = isAmoled,
            reduceMotion = reduceMotion,
            onConfirm = { onConfirmDeletePlaylist(playlistToDelete) },
            onDismiss = onDismissDeletePlaylist
        )
    }

    quickActionItem?.let { item ->
        TvLibraryItemActionsDialog(
            item = item,
            activeTab = activeTab,
            savedFilter = savedFilter,
            moodColor = moodColor,
            isAmoled = isAmoled,
            reduceMotion = reduceMotion,
            onPlay = {
                onDismissQuickAction()
                onPlayMedia(
                    item.mediaId,
                    item.title,
                    item.episodeTitle,
                    item.seasonNumber,
                    item.episodeNumber,
                    item.mediaType,
                    item.provider,
                    item.episodeData
                )
            },
            onDetails = {
                onDismissQuickAction()
                onMediaClick(item.mediaId, item.mediaType, item.provider)
            },
            onToggleFavorite = {
                onDismissQuickAction()
                onToggleFavorite(item.mediaId)
            },
            onToggleCompleted = {
                onDismissQuickAction()
                if (item.isCompleted) onMoveToToBeWatched(item) else onMarkCompleted(item)
            },
            onRemove = {
                onDismissQuickAction()
                onRemoveItem(item)
            },
            onDismiss = onDismissQuickAction
        )
    }

    quickActionPlaylistItem?.let { (playlist, plItem) ->
        TvPlaylistItemActionsDialog(
            playlist = playlist,
            item = plItem,
            moodColor = moodColor,
            isAmoled = isAmoled,
            reduceMotion = reduceMotion,
            onPlay = {
                onDismissQuickActionPlaylist()
                onPlayMedia(
                    plItem.mediaId,
                    sanitizeTitle(plItem.title),
                    plItem.episodeTitle?.let { sanitizeTitle(it) },
                    plItem.seasonNumber,
                    plItem.episodeNumber,
                    if (plItem.isTvSeries) MediaType.TV_SERIES else MediaType.MOVIE,
                    plItem.provider,
                    plItem.episodeData
                )
            },
            onDetails = {
                onDismissQuickActionPlaylist()
                onMediaClick(
                    plItem.mediaId,
                    if (plItem.isTvSeries) MediaType.TV_SERIES else MediaType.MOVIE,
                    plItem.provider
                )
            },
            onRemoveFromPlaylist = if (!playlist.isSystem) {
                {
                    onDismissQuickActionPlaylist()
                    onRemoveFromPlaylist(playlist.id, plItem)
                }
            } else null,
            onDismiss = onDismissQuickActionPlaylist
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvLibraryTopNotchDock(
    activeTab: TvLibraryTab,
    refineActiveCount: Int,
    hasHistoryItems: Boolean,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    entryFocusRequester: FocusRequester,
    utilityFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    railFocusRequester: FocusRequester?,
    onSelectTab: (TvLibraryTab) -> Unit,
    onUtilityClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = TvLibraryTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)
    val tabFocusRequesters = remember { List(tabs.size) { FocusRequester() } }

    val boundsByTab = remember { mutableStateMapOf<TvLibraryTab, Pair<Float, Float>>() }
    val lensLeftAnim = remember { Animatable(0f) }
    val lensWidthAnim = remember { Animatable(0f) }
    var hasSettledLens by remember { mutableStateOf(false) }

    val targetBounds = boundsByTab[activeTab]
    LaunchedEffect(targetBounds?.first, targetBounds?.second) {
        val bounds = targetBounds ?: return@LaunchedEffect
        val (left, width) = bounds
        if (width <= 0f) return@LaunchedEffect
        if (!hasSettledLens || reduceMotion) {
            lensLeftAnim.snapTo(left)
            lensWidthAnim.snapTo(width)
            hasSettledLens = true
        } else {
            val spec = spring<Float>(dampingRatio = 0.84f, stiffness = 460f)
            launch { lensLeftAnim.animateTo(left, spec) }
            launch { lensWidthAnim.animateTo(width, spec) }
        }
    }

    val notchBottomRadius = 24.dp
    val segmentBottomRadius = 18.dp
    val dockShape = remember {
        RoundedCornerShape(
            topStart = 0.dp,
            topEnd = 0.dp,
            bottomStart = notchBottomRadius,
            bottomEnd = notchBottomRadius
        )
    }
    val segmentShape = remember {
        RoundedCornerShape(
            topStart = 0.dp,
            topEnd = 0.dp,
            bottomStart = segmentBottomRadius,
            bottomEnd = segmentBottomRadius
        )
    }

    val showUtilitySegment = when (activeTab) {
        TvLibraryTab.SAVED -> true
        TvLibraryTab.PLAYLISTS -> true
        TvLibraryTab.HISTORY -> hasHistoryItems
    }

    Box(
        modifier = modifier
            .height(46.dp)
            .wrapContentWidth()
            .testTag("tv_library_top_notch"),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .tvCategoryDockGlassSurface(
                    shape = dockShape,
                    hazeState = hazeState,
                    isAmoled = isAmoled,
                    isTopNotch = true,
                    notchBottomCornerRadius = notchBottomRadius,
                    moodColor = moodColor
                )
        )

        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 6.dp, end = 6.dp, top = 0.dp, bottom = 6.dp)
                .focusRequester(entryFocusRequester)
                .focusProperties {
                    enter = { tabFocusRequesters[selectedIndex] }
                }
                .focusGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Sliding liquid-glass lens matching Home HeroCategoryBar pixel-for-pixel
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxHeight()
                    .drawBehind {
                        val widthPx = lensWidthAnim.value
                        if (hasSettledLens && widthPx > 1f && size.height > 0f) {
                            drawHorizontalCategoryLens(
                                left = lensLeftAnim.value,
                                width = widthPx,
                                height = size.height,
                                isTopNotch = true,
                                notchBottomRadiusPx = segmentBottomRadius.toPx()
                            )
                        }
                    }
            ) {
                tabs.forEachIndexed { index, tab ->
                    TvLibraryNotchTabPill(
                        tab = tab,
                        isSelected = tab == activeTab,
                        segmentShape = segmentShape,
                        segmentBottomRadius = segmentBottomRadius,
                        reduceMotion = reduceMotion,
                        focusRequester = tabFocusRequesters[index],
                        leftFocusRequester = if (index > 0) tabFocusRequesters[index - 1] else railFocusRequester,
                        rightFocusRequester = when {
                            index < tabs.lastIndex -> tabFocusRequesters[index + 1]
                            showUtilitySegment -> utilityFocusRequester
                            else -> FocusRequester.Cancel
                        },
                        downFocusRequester = downFocusRequester,
                        onBoundsReported = { leftPx, widthPx ->
                            val prev = boundsByTab[tab]
                            if (prev == null || prev.first != leftPx || prev.second != widthPx) {
                                boundsByTab[tab] = leftPx to widthPx
                            }
                        },
                        onClick = { onSelectTab(tab) }
                    )
                }
            }

            if (showUtilitySegment) {
                Box(
                    modifier = Modifier
                        .width(0.75.dp)
                        .height(16.dp)
                        .background(Color.White.copy(alpha = 0.16f))
                )

                TvLibraryNotchUtilityPill(
                    activeTab = activeTab,
                    refineActiveCount = refineActiveCount,
                    segmentShape = segmentShape,
                    segmentBottomRadius = segmentBottomRadius,
                    reduceMotion = reduceMotion,
                    focusRequester = utilityFocusRequester,
                    leftFocusRequester = tabFocusRequesters.last(),
                    downFocusRequester = downFocusRequester,
                    onClick = onUtilityClick
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvLibraryNotchTabPill(
    tab: TvLibraryTab,
    isSelected: Boolean,
    segmentShape: RoundedCornerShape,
    segmentBottomRadius: Dp,
    reduceMotion: Boolean,
    focusRequester: FocusRequester,
    leftFocusRequester: FocusRequester?,
    rightFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onBoundsReported: (Float, Float) -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusFillAlpha by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(120),
        label = "tvLibNotchTabFill_${tab.name}"
    )
    val focusScale by animateFloatAsState(
        targetValue = if (isFocused) 1.07f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 480f),
        label = "tvLibNotchTabScale_${tab.name}"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color(0xFF0B0B0F)
            isSelected -> Color.White
            else -> Color.White.copy(alpha = 0.72f)
        },
        animationSpec = if (reduceMotion) snap() else tween(115),
        label = "tvLibNotchTabTint_${tab.name}"
    )

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .zIndex(if (isFocused) 2f else 0f)
            .onGloballyPositioned { coords ->
                onBoundsReported(coords.positionInParent().x, coords.size.width.toFloat())
            }
            .focusRequester(focusRequester)
            .focusProperties {
                up = FocusRequester.Cancel
                down = downFocusRequester
                if (leftFocusRequester != null) left = leftFocusRequester
                right = rightFocusRequester
            }
            .testTag("tv_library_tab_${tab.name.lowercase()}")
            .tvClickable(
                shape = segmentShape,
                focusedScale = 1.0f,
                pressScale = 0.965f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = "library:tab:${tab.name.lowercase()}",
                focusFallbackKey = "library:tab:saved",
                onFocusChange = { isFocused = it },
                onClickLabel = "${tab.label} tab",
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = focusScale
                    scaleY = focusScale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    shape = segmentShape
                    clip = false
                }
                .drawBehind {
                    if (focusFillAlpha > 0.01f) {
                        val fillPath = buildBottomRoundedNotchPath(
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            bottomCornerRadiusPx = segmentBottomRadius.toPx(),
                            closedTop = true
                        )
                        drawPath(path = fillPath, color = Color.White.copy(alpha = focusFillAlpha))
                    }
                }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tab.label,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 14.sp,
                    fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = textColor,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvLibraryNotchUtilityPill(
    activeTab: TvLibraryTab,
    refineActiveCount: Int,
    segmentShape: RoundedCornerShape,
    segmentBottomRadius: Dp,
    reduceMotion: Boolean,
    focusRequester: FocusRequester,
    leftFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onClick: () -> Unit
) {
    var isUtilityFocused by remember { mutableStateOf(false) }
    val isUtilityActive = activeTab == TvLibraryTab.SAVED && refineActiveCount > 0
    val focusFillAlpha by animateFloatAsState(
        targetValue = if (isUtilityFocused) 1f else 0f,
        animationSpec = if (reduceMotion || !isUtilityFocused) snap() else tween(120),
        label = "tvLibNotchUtilityFill"
    )
    val focusScale by animateFloatAsState(
        targetValue = if (isUtilityFocused) 1.07f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 480f),
        label = "tvLibNotchUtilityScale"
    )
    val utilityContentColor by animateColorAsState(
        targetValue = when {
            isUtilityFocused -> Color(0xFF0B0B0F)
            isUtilityActive -> Color.White
            else -> Color.White.copy(alpha = 0.78f)
        },
        animationSpec = if (reduceMotion) snap() else tween(115),
        label = "tvLibNotchUtilityTint"
    )

    val (utilityIcon, utilityLabel, utilityTag) = when (activeTab) {
        TvLibraryTab.SAVED -> Triple(Icons.Outlined.Tune, "Refine", "tv_library_refine_button")
        TvLibraryTab.HISTORY -> Triple(Icons.Outlined.DeleteSweep, "Clear", "tv_library_clear_history_button")
        TvLibraryTab.PLAYLISTS -> Triple(Icons.Outlined.Add, "New", "tv_library_new_playlist_button")
    }

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .zIndex(if (isUtilityFocused) 2f else 0f)
            .focusRequester(focusRequester)
            .focusProperties {
                left = leftFocusRequester
                up = FocusRequester.Cancel
                right = FocusRequester.Cancel
                down = downFocusRequester
            }
            .testTag(utilityTag)
            .tvClickable(
                shape = segmentShape,
                focusedScale = 1.0f,
                pressScale = 0.965f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = "library:notch:utility",
                focusFallbackKey = "library:tab:saved",
                onFocusChange = { isUtilityFocused = it },
                onClickLabel = utilityLabel,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = focusScale
                    scaleY = focusScale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    shape = segmentShape
                    clip = false
                }
                .drawBehind {
                    val bottomRadiusPx = segmentBottomRadius.toPx()
                    if (focusFillAlpha > 0.01f) {
                        val fillPath = buildBottomRoundedNotchPath(
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            bottomCornerRadiusPx = bottomRadiusPx,
                            closedTop = true
                        )
                        drawPath(path = fillPath, color = Color.White.copy(alpha = focusFillAlpha))
                    } else if (isUtilityActive) {
                        val fillPath = buildBottomRoundedNotchPath(
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            bottomCornerRadiusPx = bottomRadiusPx,
                            closedTop = true
                        )
                        val edgePath = buildBottomRoundedNotchPath(
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            bottomCornerRadiusPx = bottomRadiusPx,
                            closedTop = false
                        )
                        drawPath(path = fillPath, color = Color.White.copy(alpha = 0.16f))
                        drawPath(
                            path = edgePath,
                            color = Color.White.copy(alpha = 0.28f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.75.dp.toPx())
                        )
                    }
                }
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = utilityIcon,
                    contentDescription = null,
                    tint = utilityContentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = utilityLabel,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 14.sp,
                        fontWeight = if (isUtilityFocused || isUtilityActive) FontWeight.SemiBold else FontWeight.Medium,
                        color = utilityContentColor,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                if (isUtilityActive) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (isUtilityFocused) Color(0xFF0B0B0F) else Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = refineActiveCount.toString(),
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                                color = if (isUtilityFocused) Color.White else Color(0xFF0B0B0F),
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvLibrarySectionTitleRow(
    title: String,
    countLabel: String,
    hint: String?,
    startInset: Dp,
    endInset: Dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startInset, end = endInset, top = 6.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    color = TextPrimary,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false
            )
            Box(
                modifier = Modifier
                    .clip(ShapeFull)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.18f), ShapeFull)
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text(
                    text = countLabel,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.08.em,
                        fontFeatureSettings = "tnum",
                        color = Color.White.copy(alpha = 0.86f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        if (!hint.isNullOrBlank()) {
            Text(
                text = hint,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 12.5.sp,
                    color = Color.White.copy(alpha = 0.48f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvLibraryActiveRefineStrip(
    savedFilter: LibraryFilter,
    sortOrder: LibrarySortOrder,
    startInset: Dp,
    endInset: Dp,
    reduceMotion: Boolean,
    bringIntoViewSpec: BringIntoViewSpec,
    upFocusRequester: FocusRequester? = null,
    onClearFilter: () -> Unit,
    onClearSort: () -> Unit,
    onResetAll: () -> Unit,
    onFocused: (String) -> Unit
) {
    CompositionLocalProvider(
        LocalBringIntoViewSpec provides bringIntoViewSpec,
        LocalTvFocusRowScope provides TvFocusRowScope(
            rowKey = "library:refine:active",
            lazyItemKey = "tv_library_active_filters"
        )
    ) {
        LazyRow(
            contentPadding = PaddingValues(
                start = startInset,
                end = endInset,
                top = 8.dp,
                bottom = 10.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (upFocusRequester != null) Modifier.focusProperties { up = upFocusRequester } else Modifier)
                .focusRestorer()
                .focusGroup()
                .tvHorizontalLeftFeatherFade(enabled = true, fadeColor = null)
                .testTag("tv_library_active_filters_row")
        ) {
            item(key = "active_eyebrow") {
                Text(
                    text = "ACTIVE",
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.12.em,
                        color = Color.White.copy(alpha = 0.56f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }

            if (savedFilter != LibraryFilter.ALL) {
                item(key = "active_filter") {
                    TvLibraryRemovableChip(
                        label = savedFilter.tvDisplayLabel(),
                        reduceMotion = reduceMotion,
                        testTag = "tv_library_active_filter_chip",
                        focusKey = "library:refine:active:filter",
                        onFocusChange = { if (it) onFocused("library:refine:active:filter") },
                        onClick = onClearFilter
                    )
                }
            }

            if (sortOrder != LibrarySortOrder.RECENTLY_ADDED) {
                item(key = "active_sort") {
                    TvLibraryRemovableChip(
                        label = "Sort: ${sortOrder.tvShortLabel()}",
                        reduceMotion = reduceMotion,
                        testTag = "tv_library_active_sort_chip",
                        focusKey = "library:refine:active:sort",
                        onFocusChange = { if (it) onFocused("library:refine:active:sort") },
                        onClick = onClearSort
                    )
                }
            }

            item(key = "active_reset") {
                TvLibraryRemovableChip(
                    label = "Reset",
                    reduceMotion = reduceMotion,
                    testTag = "tv_library_reset_refine",
                    focusKey = "library:refine:reset",
                    isSubtle = true,
                    onFocusChange = { if (it) onFocused("library:refine:reset") },
                    onClick = onResetAll
                )
            }
        }
    }
}

@Composable
private fun TvLibraryRemovableChip(
    label: String,
    reduceMotion: Boolean,
    testTag: String,
    focusKey: String,
    isSubtle: Boolean = false,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        isSelected = !isSubtle,
        unfocusedContainer = Color.White.copy(alpha = if (isSubtle) 0.08f else 0.14f),
        selectedContainer = Color.White.copy(alpha = 0.14f),
        focusedContainer = Color.White,
        focusedContentColor = Color(0xFF0B0B0F),
        unfocusedContentColor = Color.White,
        unselectedContentColor = Color.White.copy(alpha = 0.88f),
        unfocusedBorderAlpha = 0.20f,
        selectedBorderAlpha = 0.28f,
        reduceMotion = reduceMotion
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .height(34.dp)
            .zIndex(if (isFocused) 2f else 0f)
            .testTag(testTag)
            .tvClickable(
                shape = ShapeFull,
                focusedScale = 1.06f,
                pressScale = 0.965f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 4.dp,
                focusKey = focusKey,
                focusFallbackKey = "library:refine:active",
                onFocusChange = {
                    isFocused = it
                    onFocusChange(it)
                },
                onClickLabel = "Remove $label",
                onClick = onClick
            )
            .clip(ShapeFull)
            .background(colors.containerColor)
            .border(0.6.dp, colors.borderColor, ShapeFull)
            .padding(start = 12.dp, end = 9.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontSize = 13.sp,
                fontWeight = if (isFocused || !isSubtle) FontWeight.SemiBold else FontWeight.Medium,
                color = colors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
        Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = null,
            tint = if (isFocused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(13.dp)
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
private fun TvLibraryContinueHeroCard(
    entity: PlaybackHistoryEntity,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    startInset: Dp,
    endInset: Dp,
    resumeFocusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    railFocusRequester: FocusRequester?,
    onFocused: (String) -> Unit,
    onResume: () -> Unit,
    onDetails: () -> Unit
) {
    val context = LocalContext.current
    val cleanTitle = remember(entity.title) { sanitizeTitle(entity.title) }
    val resolvedType = remember(entity) {
        entity.mediaType?.let {
            try { MediaType.valueOf(it) } catch (_: Exception) { null }
        } ?: if (entity.seasonNumber != null || entity.episodeNumber != null) MediaType.TV_SERIES else MediaType.MOVIE
    }
    val syntheticItem = remember(entity, cleanTitle, resolvedType) {
        MediaItem(
            id = entity.mediaId,
            title = cleanTitle,
            url = "",
            posterUrl = entity.posterUrl,
            backdropUrl = entity.backdropUrl,
            type = resolvedType,
            provider = entity.provider
        )
    }
    val enrichment = rememberTvCardMediaEnrichment(item = syntheticItem)
    val artworkUrl = enrichment.backdropUrl
        ?: entity.backdropUrl?.takeIf { it.isNotBlank() }
        ?: entity.posterUrl?.takeIf { it.isNotBlank() }
    val effectiveLogoUrl = enrichment.logoUrl

    val progress = if (entity.durationMs > 0L) {
        (entity.currentPositionMs.toFloat() / entity.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val remainingMin = ((entity.durationMs - entity.currentPositionMs).coerceAtLeast(0L) / 60_000L).toInt()
    val timeLeftLabel = when {
        entity.durationMs <= 0L -> null
        remainingMin <= 1 -> "1 min left"
        remainingMin < 60 -> "$remainingMin min left"
        else -> {
            val h = remainingMin / 60
            val m = remainingMin % 60
            if (m == 0) "${h}h left" else "${h}h ${m}m left"
        }
    }
    val episodeLine = remember(entity) {
        buildString {
            if (entity.seasonNumber != null && entity.episodeNumber != null) {
                append("S${entity.seasonNumber} · E${entity.episodeNumber}")
                entity.episodeTitle?.takeIf { it.isNotBlank() }?.let {
                    append("  ·  ${sanitizeTitle(it)}")
                }
            }
        }.ifBlank { null }
    }

    var isResumeFocused by remember { mutableStateOf(false) }
    var isDetailsFocused by remember { mutableStateOf(false) }
    val isActive = isResumeFocused || isDetailsFocused

    val backdropScale by animateFloatAsState(
        targetValue = if (isActive && !reduceMotion) 1.035f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.84f, stiffness = 360f),
        label = "tvLibraryContinueBackdropScale"
    )

    val trimTransformation = remember { TrimTransparentTransformation() }
    var isLogoError by remember(effectiveLogoUrl) { mutableStateOf(false) }
    val logoRequest = remember(context, effectiveLogoUrl) {
        effectiveLogoUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(480, 140)
                .bitmapConfig(Bitmap.Config.ARGB_8888)
                .crossfade(true)
                .transformations(trimTransformation)
                .build()
        }
    }

    val cardShape = RoundedCornerShape(22.dp)
    val primaryGlass = rememberHeroFrostedGlassModifier(
        heroHazeState = hazeState,
        shape = ShapeFull,
        heroMoodColor = moodColor,
        isPrimaryGlass = true
    )
    val secondaryGlass = rememberHeroFrostedGlassModifier(
        heroHazeState = hazeState,
        shape = ShapeFull,
        heroMoodColor = moodColor,
        isPrimaryGlass = false
    )

    var heroCardSize by remember { mutableStateOf(IntSize.Zero) }
    val heroBringIntoViewResponder = remember {
        object : BringIntoViewResponder {
            override fun calculateRectForParent(localRect: Rect): Rect {
                return if (heroCardSize.width > 0 && heroCardSize.height > 0) {
                    Rect(0f, 0f, heroCardSize.width.toFloat(), heroCardSize.height.toFloat())
                } else {
                    localRect
                }
            }

            override suspend fun bringChildIntoView(localRect: () -> Rect?) {
                // Hero card has no internal scroll container.
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { heroCardSize = it }
            .bringIntoViewResponder(heroBringIntoViewResponder)
            .padding(start = startInset, end = endInset, bottom = 14.dp)
            .height(224.dp)
            .heroMoodGlassSurface(
                shape = cardShape,
                moodColor = moodColor,
                isAmoled = isAmoled,
                hazeState = hazeState,
                blurRadius = 24.dp,
                borderWidth = if (isActive) 1.4.dp else 0.75.dp,
                topLightAlpha = if (isActive) 0.14f else 0.09f,
                catchlightAlpha = if (isActive) 0.62f else 0.36f
            )
            .testTag("tv_library_continue_card")
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .size(960, 540)
                    .crossfade(240)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.60f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                        scaleX = backdropScale
                        scaleY = backdropScale
                    }
                    .drawWithCache {
                        val horizontalMask = Brush.horizontalGradient(
                            0.00f to Color.Transparent,
                            0.14f to Color(0x28000000),
                            0.38f to Color(0xBC000000),
                            0.72f to Color.Black,
                            1.00f to Color.Black
                        )
                        onDrawWithContent {
                            drawContent()
                            drawRect(brush = horizontalMask, blendMode = BlendMode.DstIn)
                        }
                    }
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.54f)
                .padding(start = 24.dp, top = 16.dp, bottom = 16.dp, end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = "CONTINUE WATCHING",
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.11.em,
                    color = Color.White.copy(alpha = 0.68f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false
            )

            if (logoRequest != null && !isLogoError) {
                AsyncImage(
                    model = logoRequest,
                    contentDescription = cleanTitle,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    onError = { isLogoError = true },
                    modifier = Modifier
                        .heightIn(min = 24.dp, max = 46.dp)
                        .widthIn(max = 260.dp)
                )
            } else {
                Text(
                    text = cleanTitle,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        color = TextPrimary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (episodeLine != null) {
                Text(
                    text = episodeLine,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                        color = Color.White.copy(alpha = 0.84f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Playback progress bar (accent #E50914 reserved strictly for playback progress)
            if (progress > 0f) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(0.85f)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.5.dp)
                            .clip(ShapeFull)
                            .background(Color.White.copy(alpha = 0.20f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .clip(ShapeFull)
                                .background(Accent)
                        )
                    }
                    if (timeLeftLabel != null) {
                        Text(
                            text = timeLeftLabel,
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                                color = Color.White.copy(alpha = 0.72f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                TvHeroGlassPillButton(
                    glassModifier = primaryGlass,
                    reduceMotion = reduceMotion,
                    onClickLabel = "Resume $cleanTitle",
                    onClick = onResume,
                    onFocusChange = { focused ->
                        isResumeFocused = focused
                        if (focused) onFocused("library:continue:resume")
                    },
                    focusKey = "library:continue:resume",
                    focusFallbackKey = "library:continue",
                    focusedScale = 1.07f,
                    modifier = Modifier
                        .height(42.dp)
                        .then(if (resumeFocusRequester != null) Modifier.focusRequester(resumeFocusRequester) else Modifier)
                        .focusProperties {
                            if (railFocusRequester != null) left = railFocusRequester
                            if (upFocusRequester != null) up = upFocusRequester
                        }
                        .testTag("tv_library_continue_resume")
                ) { contentTint, _ ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Play,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Resume",
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = contentTint,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                TvHeroGlassPillButton(
                    glassModifier = secondaryGlass,
                    reduceMotion = reduceMotion,
                    onClickLabel = "Details for $cleanTitle",
                    onClick = onDetails,
                    onFocusChange = { focused ->
                        isDetailsFocused = focused
                        if (focused) onFocused("library:continue:details")
                    },
                    focusKey = "library:continue:details",
                    focusFallbackKey = "library:continue",
                    focusedScale = 1.07f,
                    modifier = Modifier
                        .height(42.dp)
                        .then(
                            if (upFocusRequester != null) {
                                Modifier.focusProperties { up = upFocusRequester }
                            } else {
                                Modifier
                            }
                        )
                        .testTag("tv_library_continue_details")
                ) { contentTint, _ ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Details",
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = contentTint,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvLibraryThreeColumnGridRow(
    rowItems: List<LibraryItem>,
    rowKey: String,
    lazyItemKey: String,
    startInset: Dp,
    endInset: Dp,
    gridGap: Dp,
    cardWidth: Dp,
    cardHeight: Dp,
    cornerRadius: Dp,
    showProgress: Boolean,
    upFocusRequester: FocusRequester? = null,
    onUpOverride: (() -> Unit)? = null,
    railFocusRequester: FocusRequester?,
    onItemFocus: (LibraryItem) -> Unit,
    onItemClick: (LibraryItem) -> Unit,
    onItemLongClick: (LibraryItem) -> Unit
) {
    CompositionLocalProvider(
        LocalTvFocusRowScope provides TvFocusRowScope(
            rowKey = rowKey,
            lazyItemKey = lazyItemKey
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onUpOverride != null) {
                        Modifier.onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                                onUpOverride()
                                true
                            } else {
                                false
                            }
                        }
                    } else {
                        Modifier
                    }
                )
                .padding(start = startInset, end = endInset, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(gridGap),
            verticalAlignment = Alignment.Top
        ) {
            rowItems.forEachIndexed { colIndex, item ->
                key(item.id) {
                    val mediaItem = remember(item) { item.toTvMediaItem() }
                    val cwSpec = remember(item, showProgress) {
                        if (showProgress) item.toContinueWatchingSpec() else null
                    }
                    val notchTag = remember(item) { item.toLibraryNotchTag() }
                    TvHorizontalMediaCard(
                        item = mediaItem,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        cornerRadius = cornerRadius,
                        focusedScale = 1.07f,
                        notchTag = notchTag,
                        continueWatching = cwSpec,
                        subtleBottomOutline = true,
                        focusKey = "$rowKey:${item.id}",
                        leftFocusRequester = if (colIndex == 0) railFocusRequester else null,
                        upFocusRequester = upFocusRequester,
                        onFocusChange = { focused ->
                            if (focused) onItemFocus(item)
                        },
                        onClick = { onItemClick(item) },
                        onLongClick = { onItemLongClick(item) },
                        modifier = Modifier.testTag("tv_library_card_${item.mediaId}")
                    )
                }
            }
        }
    }
}

@Composable
private fun TvLibraryPlaylistCard(
    playlist: Playlist,
    cardWidth: Dp,
    cardHeight: Dp,
    cornerRadius: Dp,
    leftFocusRequester: FocusRequester?,
    upFocusRequester: FocusRequester? = null,
    onFocus: () -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coverUrl = remember(playlist.items) {
        playlist.items.firstNotNullOfOrNull { it.backdropUrl?.takeIf { u -> u.isNotBlank() } ?: it.posterUrl?.takeIf { u -> u.isNotBlank() } }
    }
    val countText = "${playlist.items.size} ${if (playlist.items.size == 1) "title" else "titles"}"

    TvShowcaseCardFrame(
        cardWidth = cardWidth,
        cardHeight = cardHeight,
        cornerRadius = cornerRadius,
        contentDescription = "${playlist.title}, $countText",
        onClick = onClick,
        onLongClick = onLongClick,
        focusedScale = 1.07f,
        focusKey = "library:playlist:${playlist.id}",
        subtleBottomOutline = true,
        leftFocusRequester = leftFocusRequester,
        upFocusRequester = upFocusRequester,
        onFocusChange = { if (it) onFocus() },
        modifier = modifier.testTag("tv_library_playlist_${playlist.id}")
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF1A1E2B), Color(0xFF0E1017))
                    )
                )
        ) {
            if (!coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(coverUrl)
                        .size(640, 360)
                        .crossfade(220)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.PlaylistPlay,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(44.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.00f to Color(0x1807090E),
                            0.45f to Color(0x6607090E),
                            1.00f to Color(0xEB07090E)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = countText.uppercase(),
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.08.em,
                            fontFeatureSettings = "tnum",
                            color = Color.White.copy(alpha = 0.72f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                    if (playlist.isSystem) {
                        Text(
                            text = "·  SYSTEM",
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.08.em,
                                color = Color.White.copy(alpha = 0.50f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Text(
                    text = playlist.title,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        color = TextPrimary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun TvLibraryPlaylistDetailContent(
    playlist: Playlist,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    startInset: Dp,
    endInset: Dp,
    gridGap: Dp,
    cardWidth: Dp,
    cardHeight: Dp,
    cornerRadius: Dp,
    railFocusRequester: FocusRequester?,
    bringIntoViewSpec: BringIntoViewSpec,
    onBack: () -> Unit,
    onDeletePlaylist: () -> Unit,
    onItemFocus: (PlaylistItem) -> Unit,
    onItemClick: (PlaylistItem) -> Unit,
    onItemLongClick: (PlaylistItem) -> Unit
) {
    val detailListState = rememberLazyListState()
    val backFocusRequester = remember { FocusRequester() }
    val deleteFocusRequester = remember { FocusRequester() }
    LaunchedEffect(playlist.id) {
        runCatching { detailListState.scrollToItem(0) }
        withFrameNanos { }
        withFrameNanos { }
        runCatching { backFocusRequester.requestFocus() }
    }

    val buttonGlass = Modifier.heroMoodGlassSurface(
        shape = ShapeFull,
        moodColor = moodColor,
        isAmoled = isAmoled,
        hazeState = null,
        solidAlpha = 0.86f,
        borderWidth = 0.75.dp,
        topLightAlpha = 0.10f,
        catchlightAlpha = 0.34f
    )

    CompositionLocalProvider(LocalBringIntoViewSpec provides bringIntoViewSpec) {
        LazyColumn(
            state = detailListState,
            contentPadding = PaddingValues(top = 32.dp, bottom = 56.dp),
            modifier = Modifier
                .fillMaxSize()
                .focusRestorer()
                .focusGroup()
                .testTag("tv_library_playlist_detail")
        ) {
            item(key = "tv_playlist_detail_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = startInset, end = endInset, bottom = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        TvHeroGlassPillButton(
                            glassModifier = buttonGlass,
                            reduceMotion = reduceMotion,
                            onClickLabel = "Back to Playlists",
                            onClick = onBack,
                            focusedScale = 1.07f,
                            modifier = Modifier
                                .size(44.dp)
                                .focusRequester(backFocusRequester)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                    if (railFocusRequester != null) left = railFocusRequester
                                    right = if (!playlist.isSystem) deleteFocusRequester else FocusRequester.Cancel
                                }
                                .testTag("tv_library_playlist_back")
                        ) { contentTint, _ ->
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = contentTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "PLAYLIST",
                                style = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.12.em,
                                    color = Color.White.copy(alpha = 0.58f),
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = playlist.title,
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.4).sp,
                                        color = TextPrimary,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(ShapeFull)
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .border(0.6.dp, Color.White.copy(alpha = 0.18f), ShapeFull)
                                        .padding(horizontal = 11.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "${playlist.items.size} ${if (playlist.items.size == 1) "TITLE" else "TITLES"}",
                                        style = TextStyle(
                                            fontFamily = AppFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.08.em,
                                            fontFeatureSettings = "tnum",
                                            color = Color.White.copy(alpha = 0.86f),
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    if (!playlist.isSystem) {
                        TvHeroGlassPillButton(
                            glassModifier = buttonGlass,
                            reduceMotion = reduceMotion,
                            onClickLabel = "Delete playlist",
                            onClick = onDeletePlaylist,
                            focusedScale = 1.07f,
                            modifier = Modifier
                                .height(42.dp)
                                .focusRequester(deleteFocusRequester)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                    left = backFocusRequester
                                    right = FocusRequester.Cancel
                                }
                                .testTag("tv_library_playlist_delete")
                        ) { contentTint, _ ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = contentTint,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Delete",
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = contentTint,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            if (playlist.items.isEmpty()) {
                item(key = "tv_playlist_detail_empty") {
                    TvLibraryEmptyCard(
                        icon = Icons.AutoMirrored.Outlined.PlaylistPlay,
                        title = "This playlist is empty",
                        subtitle = "Open any movie or show's Details page and select \"Add to Playlist\" to populate this collection.",
                        primaryLabel = "Back to Playlists",
                        primaryIcon = Icons.AutoMirrored.Outlined.ArrowBack,
                        onPrimaryClick = onBack,
                        moodColor = moodColor,
                        isAmoled = isAmoled,
                        hazeState = hazeState,
                        reduceMotion = reduceMotion,
                        startInset = startInset,
                        endInset = endInset,
                        upFocusRequester = backFocusRequester,
                        railFocusRequester = railFocusRequester
                    )
                }
            } else {
                val rows = playlist.items.chunked(3)
                itemsIndexed(
                    items = rows,
                    key = { idx, row -> "pl_detail_row_${idx}_${row.firstOrNull()?.uniqueKey ?: ""}" }
                ) { rowIndex, rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = startInset, end = endInset, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(gridGap),
                        verticalAlignment = Alignment.Top
                    ) {
                        rowItems.forEachIndexed { colIndex, plItem ->
                            key(plItem.uniqueKey) {
                                val mediaItem = remember(plItem) { plItem.toTvMediaItem() }
                                TvHorizontalMediaCard(
                                    item = mediaItem,
                                    cardWidth = cardWidth,
                                    cardHeight = cardHeight,
                                    cornerRadius = cornerRadius,
                                    focusedScale = 1.07f,
                                    subtleBottomOutline = true,
                                    focusKey = "library:pl:${playlist.id}:${plItem.uniqueKey}",
                                    leftFocusRequester = if (colIndex == 0) railFocusRequester else null,
                                    upFocusRequester = if (rowIndex == 0) backFocusRequester else null,
                                    onFocusChange = { if (it) onItemFocus(plItem) },
                                    onClick = { onItemClick(plItem) },
                                    onLongClick = { onItemLongClick(plItem) },
                                    modifier = Modifier.testTag("tv_library_pl_item_${plItem.mediaId}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvLibraryEmptyCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    primaryLabel: String,
    primaryIcon: ImageVector,
    onPrimaryClick: () -> Unit,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    startInset: Dp,
    endInset: Dp,
    upFocusRequester: FocusRequester? = null,
    railFocusRequester: FocusRequester?
) {
    val primaryGlass = rememberHeroFrostedGlassModifier(
        heroHazeState = hazeState,
        shape = ShapeFull,
        heroMoodColor = moodColor,
        isPrimaryGlass = true
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startInset, end = endInset, top = 8.dp, bottom = 18.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .heroMoodGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    moodColor = moodColor,
                    isAmoled = isAmoled,
                    hazeState = hazeState,
                    blurRadius = 22.dp,
                    borderWidth = 0.75.dp,
                    topLightAlpha = 0.10f,
                    catchlightAlpha = 0.36f
                )
                .padding(horizontal = 26.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    color = TextPrimary,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    color = Color.White.copy(alpha = 0.76f)
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            TvHeroGlassPillButton(
                glassModifier = primaryGlass,
                reduceMotion = reduceMotion,
                onClickLabel = primaryLabel,
                onClick = onPrimaryClick,
                focusedScale = 1.07f,
                modifier = Modifier
                    .height(42.dp)
                    .then(
                        if (railFocusRequester != null || upFocusRequester != null) {
                            Modifier.focusProperties {
                                if (railFocusRequester != null) left = railFocusRequester
                                if (upFocusRequester != null) up = upFocusRequester
                            }
                        } else {
                            Modifier
                        }
                    )
                    .testTag("tv_library_empty_cta")
            ) { contentTint, _ ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 18.dp)
                ) {
                    Icon(
                        imageVector = primaryIcon,
                        contentDescription = null,
                        tint = contentTint,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = primaryLabel,
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = contentTint,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun TvLibraryGlassDialogShell(
    maxWidth: Dp,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    testTag: String,
    onDismiss: () -> Unit,
    content: @Composable (dismissAnimated: () -> Unit) -> Unit
) {
    val scope = rememberCoroutineScope()
    val enterAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    var isDismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            enterAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 190, easing = LinearOutSlowInEasing)
            )
        }
    }

    val dismissAnimated: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            if (reduceMotion) {
                onDismiss()
            } else {
                scope.launch {
                    enterAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)
                    )
                    onDismiss()
                }
            }
        }
    }

    Dialog(
        onDismissRequest = dismissAnimated,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = false
        )
    ) {
        ApplyDialogWindowBlur(enabled = !isAmoled)
        var dialogBackArmed by remember { mutableStateOf(false) }

        CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
            BackHandler(onBack = dismissAnimated)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { event ->
                        if (event.key == Key.Back || event.key == Key.Escape) {
                            when (event.type) {
                                KeyEventType.KeyDown -> {
                                    if (event.nativeKeyEvent.repeatCount == 0) {
                                        dialogBackArmed = true
                                    }
                                    true
                                }
                                KeyEventType.KeyUp -> {
                                    val wasArmed = dialogBackArmed
                                    dialogBackArmed = false
                                    if (wasArmed && !event.nativeKeyEvent.isCanceled) {
                                        dismissAnimated()
                                    }
                                    true
                                }
                                else -> false
                            }
                        } else {
                            false
                        }
                    }
                    .drawBehind {
                        drawRect(Color.Black.copy(alpha = 0.72f * enterAnim.value))
                    }
                    .padding(horizontal = 48.dp, vertical = 24.dp)
                    .testTag(testTag),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = maxWidth)
                        .graphicsLayer {
                            val p = enterAnim.value
                            val s = 0.94f + 0.06f * p
                            scaleX = s
                            scaleY = s
                            alpha = p
                        }
                        .heroMoodGlassSurface(
                            shape = RoundedCornerShape(28.dp),
                            moodColor = moodColor,
                            isAmoled = isAmoled,
                            hazeState = null,
                            useWindowBlurTranslucentFill = !isAmoled
                        )
                ) {
                    content(dismissAnimated)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvLibraryRefineDialog(
    selectedFilter: LibraryFilter,
    selectedSort: LibrarySortOrder,
    liveCount: Int,
    activeCount: Int,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    onSelectFilter: (LibraryFilter) -> Unit,
    onSelectSort: (LibrarySortOrder) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val firstFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { firstFocusRequester.requestFocus() }
    }

    val doneGlass = Modifier.heroMoodGlassSurface(
        shape = ShapeFull,
        moodColor = moodColor,
        isAmoled = isAmoled,
        hazeState = null,
        borderWidth = 1.dp,
        topLightAlpha = 0.16f,
        catchlightAlpha = 0.56f
    )
    val resetGlass = Modifier.heroMoodGlassSurface(
        shape = ShapeFull,
        moodColor = moodColor,
        isAmoled = isAmoled,
        hazeState = null,
        borderWidth = 0.75.dp,
        topLightAlpha = 0.08f,
        catchlightAlpha = 0.34f
    )

    TvLibraryGlassDialogShell(
        maxWidth = 640.dp,
        moodColor = moodColor,
        isAmoled = isAmoled,
        reduceMotion = reduceMotion,
        testTag = "tv_library_refine_dialog",
        onDismiss = onDismiss
    ) { dismissAnimated ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "SAVED LIBRARY",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.12.em,
                            color = Color.White.copy(alpha = 0.60f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                    Text(
                        text = "Filter & Sort",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp,
                            color = TextPrimary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(ShapeFull)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.22f), ShapeFull)
                        .padding(horizontal = 13.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "$liveCount ${if (liveCount == 1) "TITLE" else "TITLES"}",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.08.em,
                            fontFeatureSettings = "tnum",
                            color = Color.White.copy(alpha = 0.90f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "COLLECTION",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.11.em,
                            color = Color.White.copy(alpha = 0.58f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TV_SAVED_FILTERS.forEachIndexed { index, filter ->
                            TvLibraryDialogPill(
                                label = filter.tvDisplayLabel(),
                                isSelected = selectedFilter == filter,
                                reduceMotion = reduceMotion,
                                testTag = "tv_library_filter_${filter.name.lowercase()}",
                                modifier = if (index == 0) Modifier.focusRequester(firstFocusRequester) else Modifier,
                                onClick = { onSelectFilter(filter) }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SORT BY",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.11.em,
                            color = Color.White.copy(alpha = 0.58f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LibrarySortOrder.entries.forEach { order ->
                            TvLibraryDialogPill(
                                label = order.label,
                                isSelected = selectedSort == order,
                                reduceMotion = reduceMotion,
                                testTag = "tv_library_sort_${order.name.lowercase()}",
                                onClick = { onSelectSort(order) }
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(Color.White.copy(alpha = 0.14f))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (activeCount > 0) {
                    TvHeroGlassPillButton(
                        glassModifier = resetGlass,
                        reduceMotion = reduceMotion,
                        onClickLabel = "Reset filters",
                        onClick = onReset,
                        focusedScale = 1.06f,
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("tv_library_dialog_reset")
                    ) { contentTint, _ ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = null,
                                tint = contentTint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Reset All",
                                style = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = contentTint,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Press Back or Done to apply",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 12.5.sp,
                            color = Color.White.copy(alpha = 0.52f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }

                TvHeroGlassPillButton(
                    glassModifier = doneGlass,
                    reduceMotion = reduceMotion,
                    onClickLabel = "Done",
                    onClick = dismissAnimated,
                    focusedScale = 1.06f,
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("tv_library_dialog_done")
                ) { contentTint, _ ->
                    Text(
                        text = "Done",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = contentTint,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TvLibraryDialogPill(
    label: String,
    isSelected: Boolean,
    reduceMotion: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        isSelected = isSelected,
        unfocusedContainer = Color.White.copy(alpha = 0.07f),
        selectedContainer = Color.White.copy(alpha = 0.20f),
        focusedContainer = Color.White,
        focusedContentColor = Color(0xFF0B0B0F),
        unfocusedContentColor = Color.White,
        unselectedContentColor = Color.White.copy(alpha = 0.80f),
        unfocusedBorderAlpha = 0.14f,
        selectedBorderAlpha = 0.34f,
        reduceMotion = reduceMotion
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .height(36.dp)
            .zIndex(if (isFocused) 2f else 0f)
            .testTag(testTag)
            .tvClickable(
                shape = ShapeFull,
                focusedScale = 1.06f,
                pressScale = 0.965f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 4.dp,
                onFocusChange = { isFocused = it },
                onClickLabel = label,
                onClick = onClick
            )
            .clip(ShapeFull)
            .background(colors.containerColor)
            .border(0.6.dp, colors.borderColor, ShapeFull)
            .padding(horizontal = 14.dp)
    ) {
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(4.5.dp)
                    .clip(CircleShape)
                    .background(if (isFocused) Color(0xFF0B0B0F) else Color.White)
            )
        }
        Text(
            text = label,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontSize = 13.5.sp,
                fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = colors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TvLibraryItemActionsDialog(
    item: LibraryItem,
    activeTab: TvLibraryTab,
    savedFilter: LibraryFilter,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleCompleted: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val firstActionFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { firstActionFocus.requestFocus() }
    }

    val removeLabel = when {
        activeTab == TvLibraryTab.HISTORY -> "Remove from History"
        savedFilter == LibraryFilter.FAVORITES -> "Remove from Favorites"
        savedFilter == LibraryFilter.WATCHLIST || savedFilter == LibraryFilter.TO_BE_WATCHED -> "Remove from Watchlist"
        else -> "Remove from Library"
    }

    TvLibraryGlassDialogShell(
        maxWidth = 460.dp,
        moodColor = moodColor,
        isAmoled = isAmoled,
        reduceMotion = reduceMotion,
        testTag = "tv_library_actions_dialog",
        onDismiss = onDismiss
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = item.title,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    color = TextPrimary,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(Color.White.copy(alpha = 0.12f))
            )

            TvLibraryActionDialogRow(
                icon = LucideIcons.Play,
                label = if (item.currentPositionMs > 1000L && !item.isCompleted) "Resume Playback" else "Play Now",
                reduceMotion = reduceMotion,
                testTag = "tv_library_action_play",
                modifier = Modifier.focusRequester(firstActionFocus),
                onClick = onPlay
            )
            TvLibraryActionDialogRow(
                icon = Icons.Outlined.Info,
                label = "View Details",
                reduceMotion = reduceMotion,
                testTag = "tv_library_action_details",
                onClick = onDetails
            )
            TvLibraryActionDialogRow(
                icon = if (item.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                label = if (item.isFavorite) "Remove from Favorites" else "Add to Favorites",
                reduceMotion = reduceMotion,
                testTag = "tv_library_action_favorite",
                onClick = onToggleFavorite
            )
            TvLibraryActionDialogRow(
                icon = Icons.Outlined.CheckCircle,
                label = if (item.isCompleted) "Move to To Watch" else "Mark as Completed",
                reduceMotion = reduceMotion,
                testTag = "tv_library_action_status",
                onClick = onToggleCompleted
            )
            TvLibraryActionDialogRow(
                icon = Icons.Outlined.DeleteOutline,
                label = removeLabel,
                reduceMotion = reduceMotion,
                testTag = "tv_library_action_remove",
                onClick = onRemove
            )
        }
    }
}

@Composable
private fun TvPlaylistItemActionsDialog(
    playlist: Playlist,
    item: PlaylistItem,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { firstFocus.requestFocus() }
    }

    TvLibraryGlassDialogShell(
        maxWidth = 440.dp,
        moodColor = moodColor,
        isAmoled = isAmoled,
        reduceMotion = reduceMotion,
        testTag = "tv_library_playlist_item_actions",
        onDismiss = onDismiss
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = sanitizeTitle(item.title),
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    color = TextPrimary,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(Color.White.copy(alpha = 0.12f))
            )
            TvLibraryActionDialogRow(
                icon = LucideIcons.Play,
                label = "Play Now",
                reduceMotion = reduceMotion,
                testTag = "tv_library_pl_action_play",
                modifier = Modifier.focusRequester(firstFocus),
                onClick = onPlay
            )
            TvLibraryActionDialogRow(
                icon = Icons.Outlined.Info,
                label = "View Details",
                reduceMotion = reduceMotion,
                testTag = "tv_library_pl_action_details",
                onClick = onDetails
            )
            if (onRemoveFromPlaylist != null) {
                TvLibraryActionDialogRow(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "Remove from ${playlist.title}",
                    reduceMotion = reduceMotion,
                    testTag = "tv_library_pl_action_remove",
                    onClick = onRemoveFromPlaylist
                )
            }
        }
    }
}

@Composable
private fun TvLibraryActionDialogRow(
    icon: ImageVector,
    label: String,
    reduceMotion: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        unfocusedContainer = Color.White.copy(alpha = 0.06f),
        focusedContainer = Color.White,
        focusedContentColor = Color(0xFF0B0B0F),
        unfocusedContentColor = Color.White,
        unselectedContentColor = Color.White.copy(alpha = 0.90f),
        unfocusedBorderAlpha = 0.12f,
        reduceMotion = reduceMotion
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .zIndex(if (isFocused) 2f else 0f)
            .testTag(testTag)
            .tvClickable(
                shape = RoundedCornerShape(14.dp),
                focusedScale = 1.03f,
                pressScale = 0.975f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 4.dp,
                onFocusChange = { isFocused = it },
                onClickLabel = label,
                onClick = onClick
            )
            .clip(RoundedCornerShape(14.dp))
            .background(colors.containerColor)
            .border(0.6.dp, colors.borderColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.contentColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontSize = 15.sp,
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                color = colors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvCreatePlaylistDialog(
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val inputPillFocus = remember { FocusRequester() }
    val imeFieldFocus = remember { FocusRequester() }
    var isEditing by remember { mutableStateOf(false) }
    var isPillFocused by remember { mutableStateOf(false) }
    var textValue by remember { mutableStateOf(TextFieldValue("")) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { inputPillFocus.requestFocus() }
    }
    LaunchedEffect(isEditing) {
        if (isEditing) {
            withFrameNanos { }
            runCatching {
                imeFieldFocus.requestFocus()
                keyboardController?.show()
            }
        }
    }

    val createGlass = Modifier.heroMoodGlassSurface(
        shape = ShapeFull,
        moodColor = moodColor,
        isAmoled = isAmoled,
        hazeState = null,
        borderWidth = 1.dp,
        topLightAlpha = 0.16f,
        catchlightAlpha = 0.56f
    )
    val cancelGlass = Modifier.heroMoodGlassSurface(
        shape = ShapeFull,
        moodColor = moodColor,
        isAmoled = isAmoled,
        hazeState = null,
        borderWidth = 0.75.dp,
        topLightAlpha = 0.08f,
        catchlightAlpha = 0.34f
    )

    TvLibraryGlassDialogShell(
        maxWidth = 500.dp,
        moodColor = moodColor,
        isAmoled = isAmoled,
        reduceMotion = reduceMotion,
        testTag = "tv_library_create_playlist_dialog",
        onDismiss = onDismiss
    ) { dismissAnimated ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "NEW COLLECTION",
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.12.em,
                        color = Color.White.copy(alpha = 0.60f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
                Text(
                    text = "Create Playlist",
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        color = TextPrimary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }

            // Explicit-edit input pill prevents Android TV IME focus traps
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .focusRequester(inputPillFocus)
                    .testTag("tv_library_playlist_name_pill")
                    .tvClickable(
                        shape = RoundedCornerShape(14.dp),
                        focusedScale = 1.02f,
                        pressScale = 0.985f,
                        focusedBorderWidth = 0.dp,
                        focusedElevation = 4.dp,
                        onFocusChange = { isPillFocused = it },
                        onClickLabel = "Edit playlist name",
                        onClick = { if (!isEditing) isEditing = true }
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = if (isEditing || isPillFocused) 0.14f else 0.07f))
                    .border(
                        width = if (isEditing || isPillFocused) 1.2.dp else 0.6.dp,
                        color = Color.White.copy(alpha = if (isEditing || isPillFocused) 0.72f else 0.18f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (isEditing) {
                            if (textValue.text.isEmpty()) {
                                Text(
                                    text = "e.g., Sci-Fi Classics, Weekend Watch…",
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontSize = 15.sp,
                                        color = Color.White.copy(alpha = 0.44f)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = textValue,
                                onValueChange = { textValue = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White
                                ),
                                cursorBrush = SolidColor(Color.White),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        isEditing = false
                                        keyboardController?.hide()
                                        runCatching { inputPillFocus.requestFocus() }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(imeFieldFocus)
                                    .onPreviewKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown &&
                                            (event.key == Key.Back || event.key == Key.Escape || event.key == Key.DirectionDown)
                                        ) {
                                            isEditing = false
                                            keyboardController?.hide()
                                            runCatching { inputPillFocus.requestFocus() }
                                            true
                                        } else false
                                    }
                                    .testTag("tv_library_playlist_name_input")
                            )
                        } else {
                            Text(
                                text = textValue.text.ifBlank { "Press OK to name playlist…" },
                                style = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = if (textValue.text.isBlank()) FontWeight.Normal else FontWeight.Medium,
                                    color = if (textValue.text.isBlank()) Color.White.copy(alpha = 0.54f) else Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(ShapeFull)
                            .background(if (isPillFocused && !isEditing) Color.White else Color.White.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isEditing) "Editing" else "OK · Type",
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isPillFocused && !isEditing) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.85f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvHeroGlassPillButton(
                    glassModifier = cancelGlass,
                    reduceMotion = reduceMotion,
                    onClickLabel = "Cancel",
                    onClick = dismissAnimated,
                    focusedScale = 1.06f,
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("tv_library_create_playlist_cancel")
                ) { contentTint, _ ->
                    Text(
                        text = "Cancel",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = contentTint,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }

                val canCreate = textValue.text.trim().isNotEmpty()
                TvHeroGlassPillButton(
                    glassModifier = createGlass,
                    reduceMotion = reduceMotion,
                    enabled = canCreate,
                    onClickLabel = "Create playlist",
                    onClick = {
                        val trimmed = textValue.text.trim()
                        if (trimmed.isNotEmpty()) {
                            keyboardController?.hide()
                            onCreate(trimmed)
                        }
                    },
                    focusedScale = 1.06f,
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("tv_library_create_playlist_confirm")
                ) { contentTint, _ ->
                    Text(
                        text = "Create",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = contentTint.copy(alpha = if (canCreate) 1f else 0.42f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        modifier = Modifier.padding(horizontal = 22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TvLibraryConfirmDialog(
    eyebrow: String,
    title: String,
    message: String,
    confirmLabel: String,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { cancelFocus.requestFocus() }
    }

    val primaryGlass = Modifier.heroMoodGlassSurface(
        shape = ShapeFull,
        moodColor = moodColor,
        isAmoled = isAmoled,
        hazeState = null,
        borderWidth = 1.dp,
        topLightAlpha = 0.16f,
        catchlightAlpha = 0.56f
    )
    val cancelGlass = Modifier.heroMoodGlassSurface(
        shape = ShapeFull,
        moodColor = moodColor,
        isAmoled = isAmoled,
        hazeState = null,
        borderWidth = 0.75.dp,
        topLightAlpha = 0.08f,
        catchlightAlpha = 0.34f
    )

    TvLibraryGlassDialogShell(
        maxWidth = 460.dp,
        moodColor = moodColor,
        isAmoled = isAmoled,
        reduceMotion = reduceMotion,
        testTag = "tv_library_confirm_dialog",
        onDismiss = onDismiss
    ) { dismissAnimated ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = eyebrow,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.12.em,
                    color = Color.White.copy(alpha = 0.60f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp,
                    color = TextPrimary,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
            Text(
                text = message,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    color = Color.White.copy(alpha = 0.76f)
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvHeroGlassPillButton(
                    glassModifier = cancelGlass,
                    reduceMotion = reduceMotion,
                    onClickLabel = "Cancel",
                    onClick = dismissAnimated,
                    focusedScale = 1.06f,
                    modifier = Modifier
                        .height(40.dp)
                        .focusRequester(cancelFocus)
                        .testTag("tv_library_confirm_cancel")
                ) { contentTint, _ ->
                    Text(
                        text = "Cancel",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = contentTint,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }

                TvHeroGlassPillButton(
                    glassModifier = primaryGlass,
                    reduceMotion = reduceMotion,
                    onClickLabel = confirmLabel,
                    onClick = onConfirm,
                    focusedScale = 1.06f,
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("tv_library_confirm_ok")
                ) { contentTint, _ ->
                    Text(
                        text = confirmLabel,
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = contentTint,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }
            }
        }
    }
}
