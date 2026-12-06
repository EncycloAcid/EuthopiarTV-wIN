package com.euthopiar.ui.library

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewResponder
import androidx.compose.foundation.relocation.bringIntoViewResponder
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.bitmapConfig
import coil3.request.transformations
import coil3.size.Precision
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
import com.euthopiar.ui.components.TvModalButtonRow
import com.euthopiar.ui.components.TvModalGlassContainer
import com.euthopiar.ui.components.TvModalPillButton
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
import com.euthopiar.ui.library.components.AddToPlaylistSheet
import com.euthopiar.ui.navigation.LocalTvRailFocusRequester
import com.euthopiar.ui.navigation.LocalTvRailFocused
import com.euthopiar.ui.navigation.NavTab
import com.euthopiar.ui.theme.Accent
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalHeroMoodState
import com.euthopiar.ui.theme.LocalLowEndDevice
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.euthopiarAmbientTvCanvas
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColorState
import com.euthopiar.ui.theme.rememberWindowDimensions
import com.euthopiar.ui.util.TrimTransparentTransformation
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * TV-only Library tabs. Downloads is intentionally omitted on Android TV.
 */
enum class TvLibraryTab(val label: String) {
    SAVED("Saved"),
    HISTORY("History"),
    PLAYLISTS("Playlists")
}

internal val TV_SAVED_FILTERS = listOf(
    LibraryFilter.ALL,
    LibraryFilter.WATCHLIST,
    LibraryFilter.FAVORITES,
    LibraryFilter.WATCHING,
    LibraryFilter.TO_BE_WATCHED,
    LibraryFilter.COMPLETED
)

internal const val MAX_PLAYLIST_TITLE_LENGTH = 40

internal data class SavedTabFocusTarget(
    val focusKey: String,
    val lazyItemKey: String?
)

internal data class PendingGridRemovalTarget(
    val removedItemId: String,
    val neighborItemId: String?
)

internal data class PendingPlaylistRemovalTarget(
    val playlistId: String,
    val removedUniqueKey: String,
    val neighborUniqueKey: String?
)

internal data class AddToPlaylistTarget(
    val mediaId: String,
    val title: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val isTvSeries: Boolean,
    val year: Int?,
    val provider: String?,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val episodeTitle: String? = null,
    val episodeData: String? = null
)

internal fun LibraryItem.toTvMediaItem(): MediaItem = MediaItem(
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

internal fun PlaylistItem.toTvMediaItem(): MediaItem = MediaItem(
    id = mediaId,
    title = sanitizeTitle(title),
    url = "",
    posterUrl = posterUrl,
    backdropUrl = backdropUrl,
    type = if (isTvSeries) MediaType.TV_SERIES else MediaType.MOVIE,
    year = year,
    provider = provider
)

internal fun LibraryItem.toContinueWatchingSpec(): TvCardContinueWatchingSpec? {
    if (isCompleted || currentPositionMs <= 1000L || durationMs <= 0L) return null
    val remainingMin = ((durationMs - currentPositionMs).coerceAtLeast(0L) / 60_000L).toInt().coerceAtLeast(1)
    val epSub = if (seasonNumber != null && episodeNumber != null) {
        buildString {
            append("S$seasonNumber E$episodeNumber")
            if (!episodeTitle.isNullOrBlank()) append("  $episodeTitle")
        }
    } else null
    return TvCardContinueWatchingSpec(
        progress = progress,
        minutesLeft = remainingMin,
        episodeSubtitle = epSub
    )
}

internal fun LibraryItem.toLibraryNotchTag(): TvCardNotchTag? {
    if (seasonNumber != null && episodeNumber != null) {
        return TvCardNotchTag.EpisodeBadge(
            label = "S$seasonNumber E$episodeNumber",
            isMovie = false
        )
    }
    return null
}

internal fun LibraryFilter.tvDisplayLabel(): String = when (this) {
    LibraryFilter.ALL -> "All"
    LibraryFilter.WATCHLIST -> "Watchlist"
    LibraryFilter.FAVORITES -> "Favorites"
    LibraryFilter.WATCHING -> "Watching"
    LibraryFilter.TO_BE_WATCHED -> "To Watch"
    LibraryFilter.COMPLETED -> "Completed"
    LibraryFilter.HISTORY -> "History"
    LibraryFilter.DOWNLOADS -> "All"
}

internal fun LibrarySortOrder.tvShortLabel(): String = when (this) {
    LibrarySortOrder.RECENTLY_ADDED -> "Recent"
    LibrarySortOrder.TITLE -> "A–Z"
    LibrarySortOrder.RELEASE_DATE -> "Release"
}

internal fun buildLibraryLazyItemKeys(
    tab: TvLibraryTab,
    savedFilter: LibraryFilter,
    refineActiveCount: Int,
    hasContinueWatching: Boolean,
    items: List<LibraryItem>,
    playlists: List<Playlist>
): List<String> = buildList {
    when (tab) {
        TvLibraryTab.SAVED -> {
            if (refineActiveCount > 0) add("tv_library_active_filters")
            if (savedFilter == LibraryFilter.ALL && hasContinueWatching) add("tv_library_continue_card")
            add("tv_library_saved_header")
            if (items.isEmpty()) {
                add("tv_library_saved_empty")
            } else {
                items.chunked(3).forEachIndexed { idx, row ->
                    add("lib_saved_row_${idx}_${row.firstOrNull()?.id ?: ""}")
                }
            }
        }
        TvLibraryTab.HISTORY -> {
            add("tv_library_history_header")
            if (items.isEmpty()) {
                add("tv_library_history_empty")
            } else {
                items.chunked(3).forEachIndexed { idx, row ->
                    add("lib_history_row_${idx}_${row.firstOrNull()?.id ?: ""}")
                }
            }
        }
        TvLibraryTab.PLAYLISTS -> {
            add("tv_library_playlists_header")
            if (playlists.isEmpty()) {
                add("tv_library_playlists_empty")
            } else {
                playlists.chunked(3).forEachIndexed { idx, row ->
                    add("lib_pl_row_${idx}_${row.firstOrNull()?.id ?: ""}")
                }
            }
        }
    }
}

internal fun buildPlaylistDetailLazyItemKeys(playlist: Playlist): List<String> = buildList {
    add("tv_playlist_detail_header")
    if (playlist.items.isEmpty()) {
        add("tv_playlist_detail_empty")
    } else {
        playlist.items.chunked(3).forEachIndexed { idx, row ->
            add("pl_detail_row_${idx}_${row.firstOrNull()?.uniqueKey ?: ""}")
        }
    }
}

internal fun resolveLibraryLazyItemIndex(
    lazyKey: String?,
    orderedKeys: List<String>
): Int {
    if (lazyKey == null || orderedKeys.isEmpty()) return 0
    val exact = orderedKeys.indexOf(lazyKey)
    if (exact >= 0) return exact
    val rowPrefix = listOf("lib_saved_row_", "lib_history_row_", "lib_pl_row_", "pl_detail_row_")
        .firstOrNull { lazyKey.startsWith(it) }
    if (rowPrefix != null) {
        val rowNumPrefix = lazyKey.removePrefix(rowPrefix).substringBefore('_')
        val prefixIdx = orderedKeys.indexOfFirst { it.startsWith("$rowPrefix$rowNumPrefix") }
        if (prefixIdx >= 0) return prefixIdx
    }
    return 0
}

internal fun findNeighborLibraryItemId(items: List<LibraryItem>, removedId: String): String? {
    val idx = items.indexOfFirst { it.id == removedId }
    if (idx < 0) return items.firstOrNull()?.id
    return items.getOrNull(idx + 1)?.id ?: if (idx > 0) items.getOrNull(idx - 1)?.id else null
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
    val snackbarController = LocalSnackbarController.current
    val isAmoled = LocalAmoledMode.current
    val isLowEndDevice = LocalLowEndDevice.current
    val useLiveHaze = com.euthopiar.ui.navigation.NavChrome.useLiveBlur &&
        !isLowEndDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val reduceMotion = LocalReduceMotion.current
    val railFocusRequester = LocalTvRailFocusRequester.current

    val startInset = Dimens.tvRailClearanceStart
    val endInset = maxOf(windowDimensions.horizontalMargin, Dimens.TvOverscanPadding)

    val savedListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val historyListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val playlistsListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val listState = when (activeTab) {
        TvLibraryTab.SAVED -> savedListState
        TvLibraryTab.HISTORY -> historyListState
        TvLibraryTab.PLAYLISTS -> playlistsListState
    }

    val libraryHazeState = rememberHazeState()
    val notchFocusRequester = remember { FocusRequester() }
    val utilityFocusRequester = remember { FocusRequester() }
    val firstContentFocusRequester = remember { FocusRequester() }
    val continueHeroResumeFocusRequester = remember { FocusRequester() }
    val scrollCoroutineScope = rememberCoroutineScope()
    val isRailFocusedState = LocalTvRailFocused.current
    val density = LocalDensity.current

    var selectedPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastOpenedPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    val playlistCardRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val gridCardRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val activePlaylist = remember(playlists, selectedPlaylistId) {
        selectedPlaylistId?.let { id -> playlists.firstOrNull { it.id == id } }
    }
    LaunchedEffect(activePlaylist, selectedPlaylistId) {
        if (selectedPlaylistId != null && activePlaylist == null) {
            selectedPlaylistId = null
        }
    }

    val perTabFocusMemory = remember { mutableStateMapOf<TvLibraryTab, SavedTabFocusTarget>() }
    val perSavedFilterFocusMemory = remember { mutableStateMapOf<LibraryFilter, SavedTabFocusTarget>() }

    var pendingGridRemoval by remember { mutableStateOf<PendingGridRemovalTarget?>(null) }
    var pendingPlaylistRemoval by remember { mutableStateOf<PendingPlaylistRemovalTarget?>(null) }
    var pendingPlaylistDeleteNeighborId by remember { mutableStateOf<String?>(null) }

    val hasSavedFilterOverride = savedFilter != LibraryFilter.ALL
    val hasSortOverride = sortOrder != LibrarySortOrder.RECENTLY_ADDED
    val refineActiveCount = (if (hasSavedFilterOverride) 1 else 0) + (if (hasSortOverride) 1 else 0)

    val orderedLazyItemKeys = remember(
        activeTab,
        savedFilter,
        refineActiveCount,
        continueWatchingItem,
        items,
        playlists
    ) {
        buildLibraryLazyItemKeys(
            tab = activeTab,
            savedFilter = savedFilter,
            refineActiveCount = refineActiveCount,
            hasContinueWatching = continueWatchingItem != null,
            items = items,
            playlists = playlists
        )
    }

    var showRefineDialog by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var pendingDeletePlaylist by remember { mutableStateOf<Playlist?>(null) }
    var quickActionItem by remember { mutableStateOf<LibraryItem?>(null) }
    var quickActionPlaylistItem by remember { mutableStateOf<Pair<Playlist, PlaylistItem>?>(null) }
    var addToPlaylistTarget by remember { mutableStateOf<AddToPlaylistTarget?>(null) }

    val anyDialogOpen = showRefineDialog ||
        showCreatePlaylistDialog ||
        showClearHistoryDialog ||
        pendingDeletePlaylist != null ||
        quickActionItem != null ||
        quickActionPlaylistItem != null ||
        addToPlaylistTarget != null

    val focusMemory = LocalTvContentFocusMemory.current
    val focusRoute = LocalTvContentFocusRoute.current ?: NavTab.LIBRARY.route
    val recordTabFocus: (TvLibraryTab, String, String?) -> Unit = remember(savedFilter) {
        { tab, key, lazyKey ->
            val entry = SavedTabFocusTarget(focusKey = key, lazyItemKey = lazyKey)
            perTabFocusMemory[tab] = entry
            if (tab == TvLibraryTab.SAVED) {
                perSavedFilterFocusMemory[savedFilter] = entry
            }
        }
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
        if (activePlaylist != null) return@LaunchedEffect

        withFrameNanos { }
        val savedLazyKey = mem.savedLazyItemKeyForRoute(focusRoute)
        val savedKey = mem.savedKeyForRoute(focusRoute)
        val savedKeyMatchesTab = when (activeTab) {
            TvLibraryTab.SAVED -> savedKey == null ||
                savedKey.startsWith("library:saved:") ||
                savedKey.startsWith("library:continue") ||
                savedKey.startsWith("library:refine:") ||
                savedKey.startsWith("library:tab:") ||
                savedKey.startsWith("library:notch:")
            TvLibraryTab.HISTORY -> savedKey == null ||
                savedKey.startsWith("library:history:") ||
                savedKey.startsWith("library:tab:") ||
                savedKey.startsWith("library:notch:")
            TvLibraryTab.PLAYLISTS -> savedKey == null ||
                savedKey.startsWith("library:playlist:") ||
                savedKey.startsWith("library:tab:") ||
                savedKey.startsWith("library:notch:")
        }

        if (savedKeyMatchesTab && savedLazyKey != null) {
            val visible = listState.layoutInfo.visibleItemsInfo.any { it.key == savedLazyKey }
            if (!visible) {
                val targetIdx = resolveLibraryLazyItemIndex(savedLazyKey, orderedLazyItemKeys)
                listState.scrollToItem(targetIdx)
                withFrameNanos { }
            }
        }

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

    // Neighbor focus recovery after deleting a library card from Saved or History
    LaunchedEffect(items, pendingGridRemoval, anyDialogOpen, activeTab) {
        val removal = pendingGridRemoval ?: return@LaunchedEffect
        if (anyDialogOpen || activePlaylist != null) return@LaunchedEffect
        if (items.any { it.id == removal.removedItemId }) return@LaunchedEffect

        pendingGridRemoval = null
        withFrameNanos { }
        withFrameNanos { }

        val targetId = removal.neighborItemId?.takeIf { id -> items.any { it.id == id } }
            ?: items.firstOrNull()?.id
        if (targetId != null) {
            val itemIdx = items.indexOfFirst { it.id == targetId }
            val prefix = if (activeTab == TvLibraryTab.HISTORY) "lib_history_row_" else "lib_saved_row_"
            val targetRowIdx = orderedLazyItemKeys.indexOfFirst {
                it.startsWith("$prefix${itemIdx / 3}_")
            }.takeIf { it >= 0 }
            if (targetRowIdx != null && listState.layoutInfo.visibleItemsInfo.none { it.index == targetRowIdx }) {
                listState.scrollToItem(targetRowIdx)
                withFrameNanos { }
            }
            val focusedNeighbor = gridCardRequesters[targetId]?.let { req ->
                runCatching { req.requestFocus(); true }.getOrDefault(false)
            } ?: false
            if (!focusedNeighbor) {
                runCatching { firstContentFocusRequester.requestFocus() }
            }
        } else {
            runCatching { firstContentFocusRequester.requestFocus() }
            val fallbackFocused = runCatching { notchFocusRequester.requestFocus(); true }.getOrDefault(false)
            if (!fallbackFocused) {
                runCatching { firstContentFocusRequester.requestFocus() }
            }
        }
    }

    val closePlaylistAndRestoreFocus: () -> Unit = {
        val returnId = selectedPlaylistId ?: lastOpenedPlaylistId
        selectedPlaylistId = null
        scrollCoroutineScope.launch {
            withFrameNanos { }
            withFrameNanos { }
            val targetId = returnId?.takeIf { id -> playlists.any { it.id == id } }
                ?: pendingPlaylistDeleteNeighborId?.takeIf { id -> playlists.any { it.id == id } }
            pendingPlaylistDeleteNeighborId = null
            if (targetId != null) {
                val plIdx = playlists.indexOfFirst { it.id == targetId }
                if (plIdx >= 0) {
                    val targetRowKeyPrefix = "lib_pl_row_${plIdx / 3}_"
                    val rowIdx = orderedLazyItemKeys.indexOfFirst { it.startsWith(targetRowKeyPrefix) }
                    if (rowIdx >= 0 && playlistsListState.layoutInfo.visibleItemsInfo.none { it.index == rowIdx }) {
                        runCatching { playlistsListState.scrollToItem(rowIdx) }
                        withFrameNanos { }
                    }
                }
            }
            val restored = targetId?.let { id ->
                playlistCardRequesters[id]?.let { req -> runCatching { req.requestFocus(); true }.getOrDefault(false) }
            } ?: false
            if (!restored) {
                runCatching { notchFocusRequester.requestFocus() }
            }
        }
    }

    // Restore focus to neighbor playlist card when deleting a playlist from the Playlists grid
    LaunchedEffect(playlists, pendingPlaylistDeleteNeighborId, activePlaylist, anyDialogOpen) {
        val targetId = pendingPlaylistDeleteNeighborId ?: return@LaunchedEffect
        if (anyDialogOpen || activePlaylist != null || activeTab != TvLibraryTab.PLAYLISTS) return@LaunchedEffect
        if (playlists.none { it.id == targetId }) return@LaunchedEffect

        pendingPlaylistDeleteNeighborId = null
        withFrameNanos { }
        withFrameNanos { }
        val plIdx = playlists.indexOfFirst { it.id == targetId }
        if (plIdx >= 0) {
            val rowIdx = orderedLazyItemKeys.indexOfFirst { it.startsWith("lib_pl_row_${plIdx / 3}_") }
            if (rowIdx >= 0 && playlistsListState.layoutInfo.visibleItemsInfo.none { it.index == rowIdx }) {
                playlistsListState.scrollToItem(rowIdx)
                withFrameNanos { }
            }
        }
        val restored = playlistCardRequesters[targetId]?.let { req ->
            runCatching { req.requestFocus(); true }.getOrDefault(false)
        } ?: false
        if (!restored) {
            runCatching { notchFocusRequester.requestFocus() }
        }
    }

    val focusTabSavedTarget: () -> Unit = {
        val savedTarget = if (activeTab == TvLibraryTab.SAVED) {
            perSavedFilterFocusMemory[savedFilter] ?: perTabFocusMemory[TvLibraryTab.SAVED]
        } else {
            perTabFocusMemory[activeTab]
        }
        if (savedTarget != null) {
            scrollCoroutineScope.launch {
                val lazyKey = savedTarget.lazyItemKey
                if (lazyKey != null && listState.layoutInfo.visibleItemsInfo.none { it.key == lazyKey }) {
                    val idx = resolveLibraryLazyItemIndex(lazyKey, orderedLazyItemKeys)
                    runCatching { listState.scrollToItem(idx) }
                    withFrameNanos { }
                }
                val directReq = when {
                    savedTarget.focusKey == "library:continue:resume" -> continueHeroResumeFocusRequester
                    savedTarget.focusKey.startsWith("library:saved:") -> {
                        val id = savedTarget.focusKey.substringAfterLast(':')
                        gridCardRequesters[id]
                    }
                    savedTarget.focusKey.startsWith("library:history:") -> {
                        val id = savedTarget.focusKey.substringAfterLast(':')
                        gridCardRequesters[id]
                    }
                    savedTarget.focusKey.startsWith("library:playlist:") -> {
                        val id = savedTarget.focusKey.substringAfterLast(':')
                        playlistCardRequesters[id]
                    }
                    else -> null
                }
                val focused = directReq?.let { req ->
                    runCatching { req.requestFocus(); true }.getOrDefault(false)
                } ?: false
                if (!focused) {
                    runCatching { firstContentFocusRequester.requestFocus() }
                }
            }
        } else {
            runCatching { firstContentFocusRequester.requestFocus() }
        }
    }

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

    val defaultBringIntoViewSpec = LocalBringIntoViewSpec.current
    val notchClearancePx = with(density) { 82.dp.toPx() }
    val detailTopClearancePx = with(density) { Dimens.TvOverscanPadding.toPx() }
    val bottomClearancePx = with(density) { Dimens.TvOverscanPadding.toPx() }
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
                .then(if (useLiveHaze) Modifier.hazeSource(state = libraryHazeState) else Modifier)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .euthopiarAmbientTvCanvas(isAmoled = isAmoled, accentTintProvider = { moodColorState.value })
            )
            AnimatedContent(
                targetState = activePlaylist?.id,
                contentKey = { it },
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
            ) { playlistId ->
                val playlistDetail = playlistId?.let { id -> playlists.firstOrNull { it.id == id } }
                if (playlistDetail != null) {
                    TvLibraryPlaylistDetailContent(
                        playlist = playlistDetail,
                        moodColor = moodColor,
                        isAmoled = isAmoled,
                        reduceMotion = reduceMotion,
                        startInset = startInset,
                        endInset = endInset,
                        gridGap = gridGap,
                        cardWidth = gridCardWidth,
                        cardHeight = gridCardHeight,
                        cornerRadius = gridCardCornerRadius,
                        railFocusRequester = railFocusRequester,
                        bringIntoViewSpec = playlistDetailBringIntoViewSpec,
                        anyDialogOpen = anyDialogOpen,
                        pendingRemoval = pendingPlaylistRemoval,
                        onClearPendingRemoval = { pendingPlaylistRemoval = null },
                        onBack = closePlaylistAndRestoreFocus,
                        onDeletePlaylist = { pendingDeletePlaylist = playlistDetail },
                        onItemFocus = { item, lazyKey ->
                            focusedMoodId = "pl_item_${item.mediaId}"
                            focusedMoodUrl = item.backdropUrl ?: item.posterUrl
                            recordTabFocus(
                                TvLibraryTab.PLAYLISTS,
                                "library:pl:${playlistDetail.id}:${item.uniqueKey}",
                                lazyKey
                            )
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
                                fadeIn(tween(120, easing = LinearOutSlowInEasing)) togetherWith
                                    fadeOut(tween(90, easing = FastOutSlowInEasing))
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
                                            item(key = "tv_library_active_filters", contentType = "active_filters") {
                                                TvLibraryActiveRefineStrip(
                                                    savedFilter = savedFilter,
                                                    sortOrder = sortOrder,
                                                    startInset = startInset,
                                                    endInset = endInset,
                                                    reduceMotion = reduceMotion,
                                                    bringIntoViewSpec = horizontalRowBringIntoViewSpec,
                                                    upFocusRequester = notchFocusRequester,
                                                    railFocusRequester = railFocusRequester,
                                                    onClearFilter = { onSelectSavedFilter(LibraryFilter.ALL) },
                                                    onClearSort = { onSelectSortOrder(LibrarySortOrder.RECENTLY_ADDED) },
                                                    onResetAll = onResetSavedRefine,
                                                    onFocused = { key ->
                                                        recordTabFocus(TvLibraryTab.SAVED, key, "tv_library_active_filters")
                                                    }
                                                )
                                            }
                                        }

                                        if (savedFilter == LibraryFilter.ALL && continueWatchingItem != null) {
                                            item(key = "tv_library_continue_card", contentType = "continue_hero") {
                                                CompositionLocalProvider(
                                                    LocalTvFocusRowScope provides TvFocusRowScope(
                                                        rowKey = "library:continue",
                                                        lazyItemKey = "tv_library_continue_card"
                                                    )
                                                ) {
                                                    TvLibraryContinueHeroCard(
                                                        entity = continueWatchingItem,
                                                        moodColor = moodColor,
                                                        isAmoled = isAmoled,
                                                        reduceMotion = reduceMotion,
                                                        startInset = startInset,
                                                        endInset = endInset,
                                                        resumeFocusRequester = continueHeroResumeFocusRequester,
                                                        upFocusRequester = if (refineActiveCount == 0) notchFocusRequester else null,
                                                        railFocusRequester = railFocusRequester,
                                                        onFocused = { key ->
                                                            focusedMoodId = "cw_${continueWatchingItem.mediaId}"
                                                            focusedMoodUrl = continueWatchingItem.backdropUrl ?: continueWatchingItem.posterUrl
                                                            recordTabFocus(TvLibraryTab.SAVED, key, "tv_library_continue_card")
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
                                        }

                                        item(key = "tv_library_saved_header", contentType = "header") {
                                            val sectionTitle = if (savedFilter == LibraryFilter.ALL) {
                                                "Saved Collection"
                                            } else {
                                                savedFilter.tvDisplayLabel()
                                            }
                                            TvLibrarySectionTitleRow(
                                                title = sectionTitle,
                                                startInset = startInset,
                                                endInset = endInset
                                            )
                                        }

                                        if (items.isEmpty()) {
                                            item(key = "tv_library_saved_empty", contentType = "empty") {
                                                CompositionLocalProvider(
                                                    LocalTvFocusRowScope provides TvFocusRowScope(
                                                        rowKey = "library:saved:empty",
                                                        lazyItemKey = "tv_library_saved_empty"
                                                    )
                                                ) {
                                                    TvLibraryEmptyCard(
                                                        icon = LucideIcons.Episodes,
                                                        title = if (refineActiveCount > 0) {
                                                            "No titles in ${savedFilter.tvDisplayLabel()}"
                                                        } else {
                                                            "Your library is empty"
                                                        },
                                                        subtitle = if (refineActiveCount > 0) {
                                                            "Try adjusting or resetting your filters."
                                                        } else {
                                                            "Save movies and shows from Home or Search."
                                                        },
                                                        primaryLabel = if (refineActiveCount > 0) "Reset Filters" else "Explore Catalog",
                                                        primaryIcon = if (refineActiveCount > 0) LucideIcons.Close else LucideIcons.Search,
                                                        onPrimaryClick = {
                                                            if (refineActiveCount > 0) {
                                                                onResetSavedRefine()
                                                            } else {
                                                                onExploreClick?.invoke()
                                                            }
                                                        },
                                                        moodColor = moodColor,
                                                        isAmoled = isAmoled,
                                                        reduceMotion = reduceMotion,
                                                        startInset = startInset,
                                                        endInset = endInset,
                                                        upFocusRequester = if (refineActiveCount == 0 && continueWatchingItem == null) notchFocusRequester else null,
                                                        railFocusRequester = railFocusRequester
                                                    )
                                                }
                                            }
                                        } else {
                                            val hasContinueAbove = savedFilter == LibraryFilter.ALL && continueWatchingItem != null
                                            val rows = items.chunked(3)
                                            itemsIndexed(
                                                items = rows,
                                                key = { idx, row -> "lib_saved_row_${idx}_${row.firstOrNull()?.id ?: ""}" },
                                                contentType = { _, _ -> "grid_row" }
                                            ) { rowIndex, rowItems ->
                                                val lazyRowKey = "lib_saved_row_${rowIndex}_${rowItems.firstOrNull()?.id ?: ""}"
                                                TvLibraryThreeColumnGridRow(
                                                    rowItems = rowItems,
                                                    rowKey = "library:saved:$rowIndex",
                                                    lazyItemKey = lazyRowKey,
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
                                                    itemRequesters = gridCardRequesters,
                                                    onItemFocus = { item ->
                                                        focusedMoodId = "lib_${item.mediaId}"
                                                        focusedMoodUrl = item.backdropUrl ?: item.posterUrl
                                                        recordTabFocus(TvLibraryTab.SAVED, "library:saved:${item.id}", lazyRowKey)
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
                                        item(key = "tv_library_history_header", contentType = "header") {
                                            TvLibrarySectionTitleRow(
                                                title = "Watch History",
                                                startInset = startInset,
                                                endInset = endInset
                                            )
                                        }

                                        if (items.isEmpty()) {
                                            item(key = "tv_library_history_empty", contentType = "empty") {
                                                CompositionLocalProvider(
                                                    LocalTvFocusRowScope provides TvFocusRowScope(
                                                        rowKey = "library:history:empty",
                                                        lazyItemKey = "tv_library_history_empty"
                                                    )
                                                ) {
                                                    TvLibraryEmptyCard(
                                                        icon = LucideIcons.History,
                                                        title = "No watch history yet",
                                                        subtitle = "Watched titles appear here.",
                                                        primaryLabel = "Explore Catalog",
                                                        primaryIcon = LucideIcons.Search,
                                                        onPrimaryClick = { onExploreClick?.invoke() },
                                                        moodColor = moodColor,
                                                        isAmoled = isAmoled,
                                                        reduceMotion = reduceMotion,
                                                        startInset = startInset,
                                                        endInset = endInset,
                                                        upFocusRequester = notchFocusRequester,
                                                        railFocusRequester = railFocusRequester
                                                    )
                                                }
                                            }
                                        } else {
                                            val rows = items.chunked(3)
                                            itemsIndexed(
                                                items = rows,
                                                key = { idx, row -> "lib_history_row_${idx}_${row.firstOrNull()?.id ?: ""}" },
                                                contentType = { _, _ -> "grid_row" }
                                            ) { rowIndex, rowItems ->
                                                val lazyRowKey = "lib_history_row_${rowIndex}_${rowItems.firstOrNull()?.id ?: ""}"
                                                TvLibraryThreeColumnGridRow(
                                                    rowItems = rowItems,
                                                    rowKey = "library:history:$rowIndex",
                                                    lazyItemKey = lazyRowKey,
                                                    startInset = startInset,
                                                    endInset = endInset,
                                                    gridGap = gridGap,
                                                    cardWidth = gridCardWidth,
                                                    cardHeight = gridCardHeight,
                                                    cornerRadius = gridCardCornerRadius,
                                                    showProgress = true,
                                                    upFocusRequester = if (rowIndex == 0) notchFocusRequester else null,
                                                    railFocusRequester = railFocusRequester,
                                                    itemRequesters = gridCardRequesters,
                                                    onItemFocus = { item ->
                                                        focusedMoodId = "hist_${item.mediaId}"
                                                        focusedMoodUrl = item.backdropUrl ?: item.posterUrl
                                                        recordTabFocus(TvLibraryTab.HISTORY, "library:history:${item.id}", lazyRowKey)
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
                                        item(key = "tv_library_playlists_header", contentType = "header") {
                                            TvLibrarySectionTitleRow(
                                                title = "Playlists",
                                                startInset = startInset,
                                                endInset = endInset
                                            )
                                        }

                                        if (playlists.isEmpty()) {
                                            item(key = "tv_library_playlists_empty", contentType = "empty") {
                                                CompositionLocalProvider(
                                                    LocalTvFocusRowScope provides TvFocusRowScope(
                                                        rowKey = "library:playlists:empty",
                                                        lazyItemKey = "tv_library_playlists_empty"
                                                    )
                                                ) {
                                                    TvLibraryEmptyCard(
                                                        icon = LucideIcons.Episodes,
                                                        title = "No playlists yet",
                                                        subtitle = "Group titles into custom collections.",
                                                        primaryLabel = "Create Playlist",
                                                        primaryIcon = LucideIcons.Add,
                                                        onPrimaryClick = { showCreatePlaylistDialog = true },
                                                        moodColor = moodColor,
                                                        isAmoled = isAmoled,
                                                        reduceMotion = reduceMotion,
                                                        startInset = startInset,
                                                        endInset = endInset,
                                                        upFocusRequester = notchFocusRequester,
                                                        railFocusRequester = railFocusRequester
                                                    )
                                                }
                                            }
                                        } else {
                                            val playlistRows = playlists.chunked(3)
                                            itemsIndexed(
                                                items = playlistRows,
                                                key = { idx, row -> "lib_pl_row_${idx}_${row.firstOrNull()?.id ?: ""}" },
                                                contentType = { _, _ -> "playlist_grid_row" }
                                            ) { rowIndex, rowPlaylists ->
                                                val lazyRowKey = "lib_pl_row_${rowIndex}_${rowPlaylists.firstOrNull()?.id ?: ""}"
                                                CompositionLocalProvider(
                                                    LocalTvFocusRowScope provides TvFocusRowScope(
                                                        rowKey = "library:playlists:$rowIndex",
                                                        lazyItemKey = lazyRowKey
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
                                                            key("${colIndex}_${playlist.id}") {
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
                                                                        recordTabFocus(
                                                                            TvLibraryTab.PLAYLISTS,
                                                                            "library:playlist:${playlist.id}",
                                                                            lazyRowKey
                                                                        )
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

        // TOP-FLUSH LIQUID GLASS LIBRARY NOTCH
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
                hazeState = if (useLiveHaze) libraryHazeState else null,
                reduceMotion = reduceMotion,
                entryFocusRequester = notchFocusRequester,
                utilityFocusRequester = utilityFocusRequester,
                downFocusRequester = firstContentFocusRequester,
                railFocusRequester = railFocusRequester,
                onSelectTab = { tab -> onSelectTab(tab) },
                onDownRequested = focusTabSavedTarget,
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
            playlists = playlists,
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
                val plIdx = playlists.indexOfFirst { it.id == playlistToDelete.id }
                val neighborPlaylist = if (plIdx >= 0) {
                    playlists.getOrNull(plIdx + 1) ?: if (plIdx > 0) playlists.getOrNull(plIdx - 1) else null
                } else {
                    playlists.firstOrNull { it.id != playlistToDelete.id }
                }
                pendingPlaylistDeleteNeighborId = neighborPlaylist?.id
                if (selectedPlaylistId == playlistToDelete.id) {
                    lastOpenedPlaylistId = neighborPlaylist?.id
                    selectedPlaylistId = null
                }
                onDeletePlaylist(playlistToDelete)
                if (neighborPlaylist == null) {
                    scrollCoroutineScope.launch {
                        withFrameNanos { }
                        runCatching { notchFocusRequester.requestFocus() }
                    }
                }
            },
            onDismissQuickAction = { quickActionItem = null },
            onDismissQuickActionPlaylist = { quickActionPlaylistItem = null },
            onMediaClick = onMediaClick,
            onPlayMedia = onPlayMedia,
            onToggleFavorite = onToggleFavorite,
            onMarkCompleted = onMarkCompleted,
            onMoveToToBeWatched = onMoveToToBeWatched,
            onRemoveItem = { itemToRemove ->
                val neighborId = findNeighborLibraryItemId(items, itemToRemove.id)
                pendingGridRemoval = PendingGridRemovalTarget(
                    removedItemId = itemToRemove.id,
                    neighborItemId = neighborId
                )
                onRemoveItem(itemToRemove)
            },
            onRemoveFromPlaylist = { playlistId, plItem ->
                val targetPlaylist = playlists.firstOrNull { it.id == playlistId }
                val plItems = targetPlaylist?.items.orEmpty()
                val idx = plItems.indexOfFirst { it.uniqueKey == plItem.uniqueKey }
                val neighbor = if (idx >= 0) {
                    plItems.getOrNull(idx + 1) ?: if (idx > 0) plItems.getOrNull(idx - 1) else null
                } else {
                    plItems.firstOrNull { it.uniqueKey != plItem.uniqueKey }
                }
                pendingPlaylistRemoval = PendingPlaylistRemovalTarget(
                    playlistId = playlistId,
                    removedUniqueKey = plItem.uniqueKey,
                    neighborUniqueKey = neighbor?.uniqueKey
                )
                onRemoveFromPlaylist(playlistId, plItem)
            },
            onAddToPlaylistFromLibrary = { item ->
                addToPlaylistTarget = AddToPlaylistTarget(
                    mediaId = item.mediaId,
                    title = sanitizeTitle(item.title),
                    posterUrl = item.posterUrl ?: item.backdropUrl,
                    backdropUrl = item.backdropUrl ?: item.posterUrl,
                    isTvSeries = item.mediaType == MediaType.TV_SERIES || item.mediaType == MediaType.ANIME,
                    year = item.year,
                    provider = item.provider,
                    seasonNumber = item.seasonNumber,
                    episodeNumber = item.episodeNumber,
                    episodeTitle = item.episodeTitle,
                    episodeData = item.episodeData
                )
            },
            onAddToPlaylistFromPlaylistItem = { plItem ->
                addToPlaylistTarget = AddToPlaylistTarget(
                    mediaId = plItem.mediaId,
                    title = sanitizeTitle(plItem.title),
                    posterUrl = plItem.posterUrl ?: plItem.backdropUrl,
                    backdropUrl = plItem.backdropUrl ?: plItem.posterUrl,
                    isTvSeries = plItem.isTvSeries,
                    year = plItem.year,
                    provider = plItem.provider,
                    seasonNumber = plItem.seasonNumber,
                    episodeNumber = plItem.episodeNumber,
                    episodeTitle = plItem.episodeTitle,
                    episodeData = plItem.episodeData
                )
            }
        )

        addToPlaylistTarget?.let { target ->
            AddToPlaylistSheet(
                mediaId = target.mediaId,
                title = target.title,
                posterUrl = target.posterUrl,
                backdropUrl = target.backdropUrl,
                isTvSeries = target.isTvSeries,
                year = target.year,
                provider = target.provider,
                seasonNumber = target.seasonNumber,
                episodeNumber = target.episodeNumber,
                episodeTitle = target.episodeTitle,
                episodeData = target.episodeData,
                hazeState = null,
                onDismiss = {
                    addToPlaylistTarget = null
                    focusMemory?.markPendingRestore(focusRoute)
                    focusRestoreTrigger++
                },
                onPlaylistAction = { msg -> snackbarController.show(msg) }
            )
        }
    }
}

