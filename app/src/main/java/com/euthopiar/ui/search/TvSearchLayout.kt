package com.euthopiar.ui.search

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.euthopiar.R
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.data.repository.LibraryRepository
import com.euthopiar.tv.companion.PortalSection
import com.euthopiar.tv.companion.TvCompanionQrDialog
import com.euthopiar.ui.components.CardDimensions
import com.euthopiar.ui.components.LocalCardScaleMode
import com.euthopiar.ui.components.LocalSnackbarController
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.LocalTvContentFocusRoute
import com.euthopiar.ui.components.LocalTvFocusRowScope
import com.euthopiar.ui.components.OfflineBanner
import com.euthopiar.ui.components.SectionHeader
import com.euthopiar.ui.components.TopTenRow
import com.euthopiar.ui.components.desktopHorizontalDragScroll
import com.euthopiar.ui.components.TvCardTopFlushNotchBadge
import com.euthopiar.ui.components.TvFocusRowScope
import com.euthopiar.ui.components.TvHeroGlassPillButton
import com.euthopiar.ui.components.TvHorizontalMediaCard
import com.euthopiar.ui.components.TvModalGlassContainer
import com.euthopiar.ui.components.TvModalPillButton
import com.euthopiar.ui.components.buildBottomRoundedNotchPath
import com.euthopiar.ui.components.deriveDefaultNotchTag
import com.euthopiar.ui.components.drawHorizontalCategoryLens
import com.euthopiar.ui.components.formatImdbScoreValue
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
import com.euthopiar.ui.library.sanitizeTitle
import com.euthopiar.ui.longpress.SheetActions
import com.euthopiar.ui.longpress.TvMediaQuickActionsDialog
import com.euthopiar.ui.longpress.UserReaction
import com.euthopiar.ui.longpress.toSheetItem
import com.euthopiar.ui.navigation.LocalTvRailFocusRequester
import com.euthopiar.ui.navigation.LocalTvRailFocused
import com.euthopiar.ui.navigation.NavTab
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
import com.euthopiar.ui.theme.SkeletonBase
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.euthopiarAmbientTvCanvas
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColorState
import com.euthopiar.ui.theme.rememberWindowDimensions
import com.euthopiar.ui.util.TrimTransparentTransformation
import com.euthopiar.ui.util.UserError
import com.euthopiar.ui.util.getHint
import com.euthopiar.ui.util.getTitle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal const val TV_SEARCH_INPUT_KEY = "search:bar:input"

internal val TV_SEARCH_YEAR_CHIPS = listOf(
    "Any year", "2026", "2025", "2024", "2020s", "2010s", "Classic"
)

internal val TV_SEARCH_GENRE_CHIPS = listOf(
    "All genres", "Action", "Sci-Fi", "Thriller", "Drama", "Comedy",
    "Animation", "Horror", "Fantasy", "Crime", "Mystery", "Romance",
    "Adventure", "Documentaries"
)

internal class TvSearchFocusKeyHolder(var key: String? = null)

private class TvSearchPinnedKeysHolder(var keys: List<String> = emptyList())

internal data class TvSearchSegmentedOption(
    val id: String,
    val label: String,
    val isSelected: Boolean,
    val focusKey: String,
    val testTag: String,
    val onClickLabel: String,
    val onClick: () -> Unit
)

internal fun normalizeSearchGenreFilter(genre: String?): String? {
    val trimmed = genre?.trim() ?: return null
    if (trimmed.isEmpty() ||
        trimmed.equals("All genres", ignoreCase = true) ||
        trimmed.equals("All", ignoreCase = true)
    ) {
        return null
    }
    return trimmed
}

internal fun normalizeSearchYearFilter(year: String?): String? {
    val trimmed = year?.trim() ?: return null
    if (trimmed.isEmpty() ||
        trimmed.equals("Any year", ignoreCase = true) ||
        trimmed.equals("All", ignoreCase = true)
    ) {
        return null
    }
    return trimmed
}

internal fun expandGenreAliases(normalizedGenre: String): Set<String> =
    when (normalizedGenre.lowercase()) {
        "documentaries", "documentary" -> setOf("documentaries", "documentary")
        "sci-fi", "science fiction", "scifi" -> setOf("sci-fi", "science fiction", "sci-fi & fantasy", "scifi")
        "action" -> setOf("action", "action & adventure")
        "adventure" -> setOf("adventure", "action & adventure")
        "fantasy" -> setOf("fantasy", "sci-fi & fantasy")
        "crime" -> setOf("crime", "crime & mystery")
        "mystery" -> setOf("mystery", "crime & mystery")
        "war" -> setOf("war", "war & politics")
        "anime", "animation" -> setOf("anime", "animation")
        else -> setOf(normalizedGenre.lowercase())
    }

internal fun matchesSearchGenre(item: MediaItem, normalizedGenre: String): Boolean {
    val aliases = expandGenreAliases(normalizedGenre)
    if (normalizedGenre.equals("Anime", ignoreCase = true) && item.type == MediaType.ANIME) {
        return true
    }
    if (item.genres.isNotEmpty()) {
        return item.genres.any { rawTag ->
            val clean = rawTag.trim().lowercase()
            clean in aliases || clean.split("&", "/", ",").any { it.trim() in aliases }
        }
    }
    if ((normalizedGenre.equals("Anime", ignoreCase = true) ||
            normalizedGenre.equals("Animation", ignoreCase = true)) &&
        item.type == MediaType.ANIME
    ) {
        return true
    }
    return aliases.any { alias ->
        Regex("\\b${Regex.escape(alias)}\\b", RegexOption.IGNORE_CASE)
            .containsMatchIn(item.title)
    }
}

internal fun filterAndSortSearchItems(
    items: List<MediaItem>,
    query: String,
    selectedType: MediaType?,
    selectedGenre: String?,
    selectedYear: String?,
    selectedSort: SearchSortOption
): List<MediaItem> {
    var list = items

    if (selectedType != null) {
        list = list.filter { it.type == selectedType }
    }

    val normalizedYear = normalizeSearchYearFilter(selectedYear)
    if (normalizedYear != null) {
        list = list.filter { item ->
            val y = item.year ?: return@filter false
            when (normalizedYear) {
                "2026" -> y == 2026
                "2025" -> y == 2025
                "2024" -> y == 2024
                "2023" -> y == 2023
                "2022" -> y == 2022
                "2021" -> y == 2021
                "2020" -> y == 2020
                "2020s" -> y in 2020..2029
                "2010s" -> y in 2010..2019
                "2000s" -> y in 2000..2009
                "1990s" -> y in 1990..1999
                "Classic" -> y < 1990
                else -> normalizedYear.toIntOrNull()?.let { y == it } ?: true
            }
        }
    }

    val normalizedGenre = normalizeSearchGenreFilter(selectedGenre)
    if (normalizedGenre != null) {
        list = list.filter { item -> matchesSearchGenre(item, normalizedGenre) }
    }

    return when (selectedSort) {
        SearchSortOption.BEST_MATCH -> {
            val q = query.trim().lowercase()
            if (q.isEmpty()) {
                list
            } else {
                list.sortedWith(
                    compareByDescending<MediaItem> { it.title.trim().lowercase() == q }
                        .thenByDescending { it.title.trim().lowercase().startsWith(q) }
                        .thenByDescending { it.rating?.toFloatOrNull() ?: 0f }
                )
            }
        }
        SearchSortOption.RATING -> list.sortedByDescending { it.rating?.toFloatOrNull() ?: 0f }
        SearchSortOption.NEWEST -> list.sortedByDescending { it.year ?: 0 }
        SearchSortOption.A_TO_Z -> list.sortedBy { it.title.lowercase() }
    }
}

internal fun buildSearchLazyItemKeys(
    activeConfigCount: Int,
    isResultsActive: Boolean,
    hasActiveFilter: Boolean,
    recentSearches: List<String>,
    rawTrending: List<MediaItem>,
    filteredDiscovery: List<MediaItem>,
    filteredResults: List<MediaItem>,
    uiState: SearchUiState
): List<String> = buildList {
    add("tv_search_offline_banner")
    if (activeConfigCount > 0) {
        add("tv_search_active_filters")
    }
    if (!isResultsActive && recentSearches.isNotEmpty()) {
        add("tv_search_recents")
    }
    if (!isResultsActive) {
        if (!hasActiveFilter) {
            if (rawTrending.isNotEmpty()) {
                add("tv_search_top10")
                add("tv_search_discovery_header")
                rawTrending.chunked(3).forEachIndexed { rowIndex, row ->
                    add("discovery_row_${rowIndex}_${row.firstOrNull()?.id ?: ""}")
                }
            } else if ((uiState as? SearchUiState.Trending)?.isLoading == true) {
                add("tv_search_discovery_loading")
            } else {
                add("tv_search_discovery_error")
            }
        } else {
            add("tv_search_filtered_discovery_header")
            if (filteredDiscovery.isEmpty()) {
                add("tv_search_filtered_discovery_empty")
            } else {
                filteredDiscovery.chunked(3).forEachIndexed { rowIndex, row ->
                    add("filtered_discovery_row_${rowIndex}_${row.firstOrNull()?.id ?: ""}")
                }
            }
        }
    } else {
        add("tv_search_results_header")
        when (uiState) {
            is SearchUiState.Searching -> add("tv_search_results_loading")
            is SearchUiState.Error -> add("tv_search_results_error")
            is SearchUiState.Empty -> {
                add("tv_search_results_empty")
                if (rawTrending.isNotEmpty()) {
                    add("tv_search_empty_trending_header")
                    rawTrending.take(6).chunked(3).forEachIndexed { idx, row ->
                        add("empty_fallback_${idx}_${row.firstOrNull()?.id ?: ""}")
                    }
                }
            }
            is SearchUiState.Results -> {
                if (filteredResults.isEmpty()) {
                    add("tv_search_filtered_results_empty")
                    if (rawTrending.isNotEmpty()) {
                        add("tv_search_filtered_empty_trending_header")
                        rawTrending.take(6).chunked(3).forEachIndexed { idx, row ->
                            add("filtered_empty_fallback_${idx}_${row.firstOrNull()?.id ?: ""}")
                        }
                    }
                } else {
                    add("tv_search_best_match")
                    val remainingResults = filteredResults.drop(1)
                    if (remainingResults.isNotEmpty()) {
                        add("tv_search_more_results_header")
                        remainingResults.chunked(3).forEachIndexed { rowIndex, row ->
                            add("tv_search_grid_row_${rowIndex}_${row.firstOrNull()?.id ?: ""}")
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

internal fun resolveSearchLazyItemIndex(
    lazyKey: String?,
    orderedKeys: List<String>
): Int {
    if (lazyKey == null || orderedKeys.isEmpty()) return 0
    val exact = orderedKeys.indexOf(lazyKey)
    if (exact >= 0) return exact

    val rowPrefix = listOf(
        "discovery_row_",
        "filtered_discovery_row_",
        "empty_fallback_",
        "filtered_empty_fallback_",
        "tv_search_grid_row_",
        "provider_row_"
    ).firstOrNull { lazyKey.startsWith(it) }

    if (rowPrefix != null) {
        val afterPrefix = lazyKey.removePrefix(rowPrefix)
        val rowNumPrefix = afterPrefix.substringBefore('_')
        val candidatePrefix = "$rowPrefix$rowNumPrefix"
        val prefixIdx = orderedKeys.indexOfFirst { it.startsWith(candidatePrefix) }
        if (prefixIdx >= 0) return prefixIdx
        val anyRowIdx = orderedKeys.indexOfFirst { it.startsWith(rowPrefix) }
        if (anyRowIdx >= 0) return anyRowIdx
    }

    return 0
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
fun TvSearchScreen(
    uiState: SearchUiState,
    query: String,
    recentSearches: List<String>,
    isResultsActive: Boolean,
    selectedType: MediaType?,
    selectedGenre: String?,
    selectedYear: String?,
    selectedSort: SearchSortOption,
    cachedTrending: List<MediaItem>,
    isRefining: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmitImmediateSearch: (String) -> Unit,
    onClearQuery: () -> Unit,
    onBackToSearch: () -> Unit,
    onSetTypeFilter: (MediaType?) -> Unit,
    onSetGenreFilter: (String?) -> Unit,
    onSetYearFilter: (String?) -> Unit,
    onSetSort: (SearchSortOption) -> Unit,
    onClearFilters: () -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onRetrySearch: () -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    onPlayMedia: ((MediaItem) -> Unit)?,
    modifier: Modifier = Modifier,
    onNavigateToPluginManager: (() -> Unit)? = null,
    onItemLongClick: ((MediaItem) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val windowInfo = LocalWindowInfo.current
    val windowDimensions = rememberWindowDimensions()
    val keyboardController = LocalSoftwareKeyboardController.current
    val snackbarController = LocalSnackbarController.current
    val isAmoled = LocalAmoledMode.current
    val reduceMotion = LocalReduceMotion.current
    val isLowEndDevice = LocalLowEndDevice.current
    val useLiveHaze = com.euthopiar.ui.navigation.NavChrome.useLiveBlur &&
        !isLowEndDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val startInset = Dimens.tvRailClearanceStart
    val endInset = maxOf(windowDimensions.horizontalMargin, Dimens.TvOverscanPadding)

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val searchHazeState = rememberHazeState()
    val searchBarFocusRequester = remember { FocusRequester() }
    val imeTextFieldFocusRequester = remember { FocusRequester() }
    val notchClearButtonFocusRequester = remember { FocusRequester() }
    val voiceButtonFocusRequester = remember { FocusRequester() }
    val phoneQrButtonFocusRequester = remember { FocusRequester() }
    val filtersButtonFocusRequester = remember { FocusRequester() }
    val firstContentFocusRequester = remember { FocusRequester() }
    val bestMatchPlayFocusRequester = remember { FocusRequester() }
    val resultsClearButtonFocusRequester = remember { FocusRequester() }
    val errorRetryFocusRequester = remember { FocusRequester() }
    val isRailFocusedState = LocalTvRailFocused.current
    val density = LocalDensity.current

    val libraryRepo = remember(context) {
        runCatching { LibraryRepository.getInstance(context) }.getOrNull()
    }
    val prefsRepo = remember(context) {
        runCatching { PreferencesRepository.getInstance(context) }.getOrNull()
    }
    val watchlistEntities by (libraryRepo?.watchlist ?: kotlinx.coroutines.flow.flowOf(emptyList()))
        .collectAsState(initial = emptyList())
    val bookmarkedIds = remember(watchlistEntities) {
        watchlistEntities.map { it.mediaId }.toSet()
    }
    val mediaReactions by (prefsRepo?.mediaReactions ?: kotlinx.coroutines.flow.flowOf(emptyMap()))
        .collectAsState(initial = emptyMap())

    var isEditingQuery by remember { mutableStateOf(false) }
    var showFiltersDialog by remember { mutableStateOf(false) }
    var showPhoneSearchQr by remember { mutableStateOf(false) }
    var quickActionItem by remember { mutableStateOf<MediaItem?>(null) }
    var addToPlaylistMedia by remember { mutableStateOf<MediaItem?>(null) }
    var isSearchCapsuleFocused by remember { mutableStateOf(false) }
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = query, selection = TextRange(query.length)))
    }
    LaunchedEffect(query) {
        if (textFieldValue.text != query) {
            textFieldValue = TextFieldValue(text = query, selection = TextRange(query.length))
        }
    }

    DisposableEffect(isEditingQuery, isSearchCapsuleFocused) {
        if (isEditingQuery || isSearchCapsuleFocused) {
            val token = com.euthopiar.tv.ecosystem.TvEcosystemBridge.registerInputTarget(
                hint = "Search movies, shows, or actors..."
            ) { incomingText ->
                val clean = incomingText.take(80)
                textFieldValue = TextFieldValue(text = clean, selection = TextRange(clean.length))
                onQueryChange(clean)
                if (clean.isNotBlank()) {
                    onSubmitImmediateSearch(clean)
                    isEditingQuery = false
                }
            }
            onDispose { com.euthopiar.tv.ecosystem.TvEcosystemBridge.unregisterInputTarget(token) }
        } else {
            onDispose { }
        }
    }

    LaunchedEffect(isEditingQuery) {
        if (isEditingQuery) {
            withFrameNanos { }
            runCatching {
                imeTextFieldFocusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    val focusMemory = LocalTvContentFocusMemory.current
    val focusRoute = LocalTvContentFocusRoute.current ?: NavTab.SEARCH.route
    val lastFocusedKeyHolder = remember { TvSearchFocusKeyHolder() }
    var hasFocusedSearchResults by remember { mutableStateOf(false) }
    val recordFocusedKey: (String) -> Unit = remember {
        { key ->
            lastFocusedKeyHolder.key = key
            hasFocusedSearchResults =
                key.startsWith("search:best_match") || key.startsWith("search:grid:")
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
                    searchBarFocusRequester.requestFocus()
                    true
                } catch (_: Throwable) {
                    false
                }
                if (focused) {
                    recordFocusedKey(TV_SEARCH_INPUT_KEY)
                    break
                }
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

    val normalizedGenreFilter = remember(selectedGenre) { normalizeSearchGenreFilter(selectedGenre) }
    val normalizedYearFilter = remember(selectedYear) { normalizeSearchYearFilter(selectedYear) }
    val hasTypeFilter = selectedType != null
    val hasGenreFilter = normalizedGenreFilter != null
    val hasYearFilter = normalizedYearFilter != null
    val hasSortOverride = selectedSort != SearchSortOption.BEST_MATCH
    val hasActiveFilter = hasTypeFilter || hasGenreFilter || hasYearFilter
    val activeConfigCount = (if (hasTypeFilter) 1 else 0) +
        (if (hasGenreFilter) 1 else 0) +
        (if (hasYearFilter) 1 else 0) +
        (if (hasSortOverride) 1 else 0)

    val rawTrending = (uiState as? SearchUiState.Trending)?.items?.takeIf { it.isNotEmpty() } ?: cachedTrending
    val rawResults = (uiState as? SearchUiState.Results)?.items ?: emptyList()

    val filteredDiscovery = remember(rawTrending, selectedType, normalizedGenreFilter, normalizedYearFilter, selectedSort) {
        filterAndSortSearchItems(
            items = rawTrending,
            query = "",
            selectedType = selectedType,
            selectedGenre = normalizedGenreFilter,
            selectedYear = normalizedYearFilter,
            selectedSort = selectedSort
        )
    }

    val sortedFilteredResults = remember(rawResults, query, selectedType, normalizedGenreFilter, normalizedYearFilter, selectedSort) {
        filterAndSortSearchItems(
            items = rawResults,
            query = query,
            selectedType = selectedType,
            selectedGenre = normalizedGenreFilter,
            selectedYear = normalizedYearFilter,
            selectedSort = selectedSort
        )
    }

    val pinnedResultsHolder = remember { TvSearchPinnedKeysHolder() }
    remember(query, selectedType, normalizedGenreFilter, normalizedYearFilter, selectedSort, isResultsActive) {
        pinnedResultsHolder.keys = emptyList()
        true
    }
    LaunchedEffect(query, selectedType, normalizedGenreFilter, normalizedYearFilter, selectedSort, isResultsActive) {
        hasFocusedSearchResults = false
    }

    val filteredResults = remember(sortedFilteredResults, isResultsActive, uiState, hasFocusedSearchResults) {
        if (!isResultsActive || uiState !is SearchUiState.Results) {
            pinnedResultsHolder.keys = emptyList()
            sortedFilteredResults
        } else {
            val (stabilized, nextKeys) = stabilizeTvSearchResults(
                incoming = sortedFilteredResults,
                pinnedKeys = pinnedResultsHolder.keys,
                freezeOrder = hasFocusedSearchResults
            )
            pinnedResultsHolder.keys = nextKeys
            stabilized
        }
    }

    val orderedLazyItemKeys = remember(
        activeConfigCount,
        isResultsActive,
        hasActiveFilter,
        recentSearches,
        rawTrending,
        filteredDiscovery,
        filteredResults,
        uiState
    ) {
        buildSearchLazyItemKeys(
            activeConfigCount = activeConfigCount,
            isResultsActive = isResultsActive,
            hasActiveFilter = hasActiveFilter,
            recentSearches = recentSearches,
            rawTrending = rawTrending,
            filteredDiscovery = filteredDiscovery,
            filteredResults = filteredResults,
            uiState = uiState
        )
    }

    LaunchedEffect(pendingRestoreVersion, focusRestoreTrigger, windowInfo.isWindowFocused) {
        val mem = focusMemory ?: return@LaunchedEffect
        if (!windowInfo.isWindowFocused) return@LaunchedEffect
        if (!mem.isPendingRestore(focusRoute) && focusRestoreTrigger == 0) return@LaunchedEffect

        withFrameNanos { }
        val savedLazyKey = mem.savedLazyItemKeyForRoute(focusRoute)
        val savedKey = mem.savedKeyForRoute(focusRoute)
        if (savedLazyKey == null) {
            if (savedKey?.startsWith("search:bar:") == true &&
                (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0)
            ) {
                listState.scrollToItem(0)
                withFrameNanos { }
            }
        } else {
            val hasMatchingVisible = listState.layoutInfo.visibleItemsInfo.any { it.key == savedLazyKey }
            if (!hasMatchingVisible) {
                val targetIdx = resolveSearchLazyItemIndex(
                    lazyKey = savedLazyKey,
                    orderedKeys = orderedLazyItemKeys
                )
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
            runCatching { searchBarFocusRequester.requestFocus() }
            mem.clearPendingRestore(focusRoute)
        }
    }

    val exitEditAndFocusBar: () -> Unit = {
        isEditingQuery = false
        keyboardController?.hide()
        coroutineScope.launch {
            withFrameNanos { }
            runCatching { searchBarFocusRequester.requestFocus() }
        }
    }

    val performClearAndReturnToDiscovery: () -> Unit = {
        isEditingQuery = false
        keyboardController?.hide()
        textFieldValue = TextFieldValue("")
        onClearQuery()
        onBackToSearch()
        focusMemory?.clearPendingRestore(focusRoute)
        coroutineScope.launch {
            runCatching { listState.scrollToItem(0) }
            withFrameNanos { }
            withFrameNanos { }
            val focusedBar = runCatching {
                searchBarFocusRequester.requestFocus()
                true
            }.getOrDefault(false)
            if (focusedBar) {
                recordFocusedKey(TV_SEARCH_INPUT_KEY)
            } else {
                runCatching { firstContentFocusRequester.requestFocus() }
            }
        }
    }

    val hasAnyOverlayOpen = showFiltersDialog ||
        showPhoneSearchQr ||
        quickActionItem != null ||
        addToPlaylistMedia != null

    BackHandler(enabled = !hasAnyOverlayOpen && (isEditingQuery || isResultsActive || query.isNotBlank())) {
        when {
            isEditingQuery -> exitEditAndFocusBar()
            isResultsActive -> {
                onBackToSearch()
                coroutineScope.launch {
                    withFrameNanos { }
                    runCatching { searchBarFocusRequester.requestFocus() }
                }
            }
            query.isNotBlank() -> performClearAndReturnToDiscovery()
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                isEditingQuery = false
                onSubmitImmediateSearch(spoken)
            }
        }
    }

    var focusedMoodItem by remember { mutableStateOf<MediaItem?>(null) }
    val effectiveMoodItem = focusedMoodItem
        ?: if (isResultsActive) filteredResults.firstOrNull() else rawTrending.firstOrNull()

    var debouncedMoodItem by remember { mutableStateOf<MediaItem?>(effectiveMoodItem) }
    LaunchedEffect(effectiveMoodItem?.id) {
        if (debouncedMoodItem == null && effectiveMoodItem != null) {
            debouncedMoodItem = effectiveMoodItem
        } else {
            delay(280L)
            debouncedMoodItem = effectiveMoodItem
        }
    }
    val settledMoodItem = debouncedMoodItem

    val extractedMood = if (settledMoodItem != null) {
        rememberPosterTint(
            itemId = "tv_search_mood:${settledMoodItem.id}",
            imageUrl = settledMoodItem.backdropUrl ?: settledMoodItem.posterUrl,
            fallbackColor = Color(0xFF2A2859)
        )
    } else {
        Color(0xFF2A2859)
    }
    val heroMoodState = LocalHeroMoodState.current
    LaunchedEffect(extractedMood) {
        heroMoodState.targetColor = extractedMood
    }
    val moodColorState = rememberHeroMoodGlassColorState(label = "tvSearchMood")
    val moodColor = extractedMood

    val defaultBringIntoViewSpec = LocalBringIntoViewSpec.current
    val notchClearancePx = with(density) { 82.dp.toPx() }
    val tvSearchBringIntoViewSpec = remember(defaultBringIntoViewSpec, notchClearancePx) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(
                offset: Float,
                size: Float,
                containerSize: Float
            ): Float {
                if (size > 0f && containerSize > 0f && size <= containerSize) {
                    val comfortableTop = maxOf(containerSize * 0.20f, notchClearancePx)
                    return when {
                        offset < notchClearancePx -> offset - comfortableTop
                        offset + size > containerSize - containerSize * 0.06f -> offset - comfortableTop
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

    val triggerItemQuickActions: (MediaItem) -> Unit = { item ->
        if (onItemLongClick != null) {
            onItemLongClick(item)
        } else {
            quickActionItem = item
        }
    }

    val railFocusRequester = LocalTvRailFocusRequester.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .focusProperties {
                enter = { searchBarFocusRequester }
            }
            .focusGroup()
            .testTag("tv_search_screen")
    ) {
        val gridGap = 18.dp
        val gridAvailableWidth = (maxWidth - startInset - endInset).coerceAtLeast(360.dp)
        val gridCardWidth = ((gridAvailableWidth - gridGap * 2) / 3f).coerceAtLeast(160.dp)
        val gridCardHeight = gridCardWidth * 9f / 16f
        val gridCardCornerRadius = CardDimensions.tvShowcaseCornerRadius(LocalCardScaleMode.current)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (useLiveHaze) Modifier.hazeSource(state = searchHazeState) else Modifier)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .euthopiarAmbientTvCanvas(isAmoled = isAmoled, accentTintProvider = { moodColorState.value })
            )

            CompositionLocalProvider(LocalBringIntoViewSpec provides tvSearchBringIntoViewSpec) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(top = 82.dp, bottom = maxOf(56.dp, Dimens.TvOverscanPadding)),
                    modifier = Modifier
                        .fillMaxSize()
                        .focusRequester(firstContentFocusRequester)
                        .focusRestorer()
                        .focusGroup()
                        .testTag("tv_search_lazy_column")
                ) {
                    item(key = "tv_search_offline_banner", contentType = "banner") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = startInset, end = endInset)
                        ) {
                            OfflineBanner()
                        }
                    }

                    // 2. ACTIVE FILTER SUMMARY STRIP
                    if (activeConfigCount > 0) {
                        item(key = "tv_search_active_filters", contentType = "active_filters") {
                            CompositionLocalProvider(
                                LocalBringIntoViewSpec provides horizontalRowBringIntoViewSpec,
                                LocalTvFocusRowScope provides TvFocusRowScope(
                                    rowKey = "search:filter:active",
                                    lazyItemKey = "tv_search_active_filters"
                                )
                            ) {
                                val firstChipIsType = hasTypeFilter
                                val firstChipIsSort = !hasTypeFilter && hasSortOverride
                                val firstChipIsYear = !hasTypeFilter && !hasSortOverride && hasYearFilter
                                val firstChipIsGenre = !hasTypeFilter && !hasSortOverride && !hasYearFilter && hasGenreFilter

                                val activeFiltersState = rememberLazyListState()
                                LazyRow(
                                    state = activeFiltersState,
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
                                        .desktopHorizontalDragScroll(activeFiltersState)
                                        .focusRestorer()
                                        .focusGroup()
                                        .tvHorizontalLeftFeatherFade(enabled = !com.euthopiar.ui.navigation.NavChrome.desktopChrome, fadeColor = null)
                                        .testTag("tv_search_active_filters_row")
                                ) {
                                    item(key = "active_label", contentType = "label") {
                                        Text(
                                            text = "Active",
                                            style = AppTypography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White.copy(alpha = 0.64f),
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(end = 4.dp)
                                        )
                                    }

                                    if (hasTypeFilter) {
                                        val typeLabel = when (selectedType) {
                                            MediaType.MOVIE -> "Movies"
                                            MediaType.TV_SERIES -> "Series"
                                            MediaType.ANIME -> "Anime"
                                            MediaType.LIVE_TV -> "Live TV"
                                            null -> ""
                                        }
                                        item(key = "active_type", contentType = "filter_chip") {
                                            TvSearchActiveFilterChip(
                                                label = typeLabel,
                                                reduceMotion = reduceMotion,
                                                focusKey = "search:filter:active:type",
                                                testTag = "tv_search_active_type",
                                                upFocusRequester = searchBarFocusRequester,
                                                leftFocusRequester = if (firstChipIsType) railFocusRequester else null,
                                                onFocusChange = { focused ->
                                                    if (focused) recordFocusedKey("search:filter:active:type")
                                                },
                                                onRemove = { onSetTypeFilter(null) }
                                            )
                                        }
                                    }

                                    if (hasSortOverride) {
                                        item(key = "active_sort", contentType = "filter_chip") {
                                            TvSearchActiveFilterChip(
                                                label = "Sort: ${selectedSort.displayName}",
                                                reduceMotion = reduceMotion,
                                                focusKey = "search:filter:active:sort",
                                                testTag = "tv_search_active_sort",
                                                upFocusRequester = searchBarFocusRequester,
                                                leftFocusRequester = if (firstChipIsSort) railFocusRequester else null,
                                                onFocusChange = { focused ->
                                                    if (focused) recordFocusedKey("search:filter:active:sort")
                                                },
                                                onRemove = { onSetSort(SearchSortOption.BEST_MATCH) }
                                            )
                                        }
                                    }

                                    if (hasYearFilter) {
                                        item(key = "active_year", contentType = "filter_chip") {
                                            TvSearchActiveFilterChip(
                                                label = normalizedYearFilter.orEmpty(),
                                                reduceMotion = reduceMotion,
                                                focusKey = "search:filter:active:year",
                                                testTag = "tv_search_active_year",
                                                upFocusRequester = searchBarFocusRequester,
                                                leftFocusRequester = if (firstChipIsYear) railFocusRequester else null,
                                                onFocusChange = { focused ->
                                                    if (focused) recordFocusedKey("search:filter:active:year")
                                                },
                                                onRemove = { onSetYearFilter("Any year") }
                                            )
                                        }
                                    }

                                    if (hasGenreFilter) {
                                        item(key = "active_genre", contentType = "filter_chip") {
                                            TvSearchActiveFilterChip(
                                                label = normalizedGenreFilter.orEmpty(),
                                                reduceMotion = reduceMotion,
                                                focusKey = "search:filter:active:genre",
                                                testTag = "tv_search_active_genre",
                                                upFocusRequester = searchBarFocusRequester,
                                                leftFocusRequester = if (firstChipIsGenre) railFocusRequester else null,
                                                onFocusChange = { focused ->
                                                    if (focused) recordFocusedKey("search:filter:active:genre")
                                                },
                                                onRemove = { onSetGenreFilter("All genres") }
                                            )
                                        }
                                    }

                                    item(key = "active_reset", contentType = "reset_chip") {
                                        TvSearchResetFilterPill(
                                            reduceMotion = reduceMotion,
                                            upFocusRequester = searchBarFocusRequester,
                                            onFocusChange = { focused ->
                                                if (focused) recordFocusedKey("search:filter:reset")
                                            },
                                            onClick = onClearFilters
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. COMPACT SINGLE-ROW RECENT SEARCHES (Discovery Stage only)
                    if (!isResultsActive && recentSearches.isNotEmpty()) {
                        item(key = "tv_search_recents", contentType = "recents") {
                            CompositionLocalProvider(
                                LocalBringIntoViewSpec provides horizontalRowBringIntoViewSpec,
                                LocalTvFocusRowScope provides TvFocusRowScope(
                                    rowKey = "search:recent",
                                    lazyItemKey = "tv_search_recents"
                                )
                            ) {
                                val recentSearchesState = rememberLazyListState()
                                LazyRow(
                                    state = recentSearchesState,
                                    contentPadding = PaddingValues(
                                        start = startInset,
                                        end = endInset,
                                        top = 8.dp,
                                        bottom = 12.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .desktopHorizontalDragScroll(recentSearchesState)
                                        .focusRestorer()
                                        .focusGroup()
                                        .tvHorizontalLeftFeatherFade(enabled = !com.euthopiar.ui.navigation.NavChrome.desktopChrome, fadeColor = null)
                                ) {
                                    item(key = "recent_eyebrow", contentType = "eyebrow") {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(end = 2.dp)
                                        ) {
                                            Text(
                                                text = "Recent",
                                                style = AppTypography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White.copy(alpha = 0.64f),
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(HairlineWidth)
                                                    .height(14.dp)
                                                    .background(Color.White.copy(alpha = 0.16f))
                                            )
                                        }
                                    }

                                    itemsIndexed(
                                        items = recentSearches.take(8),
                                        key = { idx, it -> "recent_${idx}_$it" },
                                        contentType = { _, _ -> "recent_chip" }
                                    ) { idx, recent ->
                                        TvSearchRecentChip(
                                            queryText = recent,
                                            reduceMotion = reduceMotion,
                                            upFocusRequester = if (activeConfigCount == 0) searchBarFocusRequester else null,
                                            leftFocusRequester = if (idx == 0) railFocusRequester else null,
                                            onFocusChange = { focused ->
                                                if (focused) recordFocusedKey("search:recent:$recent")
                                            },
                                            onClick = { onSubmitImmediateSearch(recent) },
                                            onLongClick = { onRemoveRecentSearch(recent) }
                                        )
                                    }

                                    item(key = "recent_clear_all", contentType = "clear_chip") {
                                        TvSearchClearRecentsChip(
                                            reduceMotion = reduceMotion,
                                            upFocusRequester = if (activeConfigCount == 0) searchBarFocusRequester else null,
                                            onFocusChange = { focused ->
                                                if (focused) recordFocusedKey("search:recent:clear_all")
                                            },
                                            onClick = onClearRecentSearches
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. DISCOVERY STAGE vs. LIVE RESULTS STAGE
                    if (!isResultsActive) {
                        if (!hasActiveFilter) {
                            if (rawTrending.isNotEmpty()) {
                                item(key = "tv_search_top10", contentType = "top10") {
                                    TopTenRow(
                                        items = rawTrending.take(10),
                                        title = "Trending Today",
                                        onItemClick = onMediaClick,
                                        onItemLongClick = triggerItemQuickActions,
                                        rowFocusKey = "search:top10",
                                        lazyItemKey = "tv_search_top10",
                                        upFocusRequester = if (activeConfigCount == 0 && recentSearches.isEmpty()) searchBarFocusRequester else null
                                    )
                                }

                                item(key = "tv_search_discovery_header", contentType = "header") {
                                    SectionHeader(
                                        title = "Popular Discovery",
                                        style = com.euthopiar.data.preferences.SectionLabelStyle.AccentBar,
                                        startPaddingOverride = startInset
                                    )
                                }

                                val discoveryRows = rawTrending.chunked(3)
                                itemsIndexed(
                                    items = discoveryRows,
                                    key = { rowIndex, row ->
                                        "discovery_row_${rowIndex}_${row.firstOrNull()?.id ?: ""}"
                                    },
                                    contentType = { _, _ -> "grid_row" }
                                ) { rowIndex, rowItems ->
                                    TvSearchThreeColumnGridRow(
                                        rowItems = rowItems,
                                        rowKey = "search:discovery:$rowIndex",
                                        lazyItemKey = "discovery_row_${rowIndex}_${rowItems.firstOrNull()?.id ?: ""}",
                                        startInset = startInset,
                                        endInset = endInset,
                                        gridGap = gridGap,
                                        cardWidth = gridCardWidth,
                                        cardHeight = gridCardHeight,
                                        cornerRadius = gridCardCornerRadius,
                                        onItemFocus = { item ->
                                            focusedMoodItem = item
                                            recordFocusedKey("search:discovery:$rowIndex:${item.id}_${item.provider ?: ""}")
                                        },
                                        onItemClick = onMediaClick,
                                        onItemLongClick = triggerItemQuickActions
                                    )
                                }
                            } else if ((uiState as? SearchUiState.Trending)?.isLoading == true) {
                                item(key = "tv_search_discovery_loading", contentType = "skeleton") {
                                    TvSearchGridSkeleton(
                                        startInset = startInset,
                                        endInset = endInset,
                                        gridGap = gridGap,
                                        cardWidth = gridCardWidth,
                                        cardHeight = gridCardHeight,
                                        cornerRadius = gridCardCornerRadius
                                    )
                                }
                            } else {
                                val errorModel = (uiState as? SearchUiState.Error)?.error ?: UserError.SourceUnavailable
                                item(key = "tv_search_discovery_error", contentType = "message") {
                                    TvSearchMessageCard(
                                        title = errorModel.getTitle(context),
                                        subtitle = errorModel.getHint(context),
                                        primaryLabel = "Try Again",
                                        primaryIcon = LucideIcons.Refresh,
                                        onPrimaryClick = onRetrySearch,
                                        primaryTestTag = "tv_search_error_retry",
                                        primaryFocusRequester = errorRetryFocusRequester,
                                        secondaryLabel = if (onNavigateToPluginManager != null) "Manage sources" else "Adjust filters",
                                        secondaryIcon = if (onNavigateToPluginManager != null) LucideIcons.Extension else LucideIcons.Tune,
                                        onSecondaryClick = {
                                            if (onNavigateToPluginManager != null) {
                                                onNavigateToPluginManager()
                                            } else {
                                                showFiltersDialog = true
                                            }
                                        },
                                        secondaryTestTag = if (onNavigateToPluginManager != null) {
                                            "tv_search_error_manage_sources"
                                        } else {
                                            "tv_search_error_adjust_filters"
                                        },
                                        moodColor = moodColor,
                                        isAmoled = isAmoled,
                                        reduceMotion = reduceMotion,
                                        startInset = startInset,
                                        endInset = endInset,
                                        lazyItemKey = "tv_search_discovery_error",
                                        upFocusRequester = searchBarFocusRequester,
                                        leftFocusRequester = railFocusRequester
                                    )
                                }
                            }
                        } else {
                            item(key = "tv_search_filtered_discovery_header", contentType = "header") {
                                SectionHeader(
                                    title = "Filtered Discovery",
                                    style = com.euthopiar.data.preferences.SectionLabelStyle.AccentBar,
                                    startPaddingOverride = startInset
                                )
                            }

                            if (filteredDiscovery.isEmpty()) {
                                item(key = "tv_search_filtered_discovery_empty", contentType = "message") {
                                    TvSearchMessageCard(
                                        title = "No titles match these filters",
                                        subtitle = "Adjust your type, year, or genre filters.",
                                        primaryLabel = "Reset Filters",
                                        primaryIcon = LucideIcons.Close,
                                        onPrimaryClick = onClearFilters,
                                        secondaryLabel = "Adjust filters",
                                        secondaryIcon = LucideIcons.Tune,
                                        onSecondaryClick = { showFiltersDialog = true },
                                        secondaryTestTag = "tv_search_adjust_filters_button",
                                        moodColor = moodColor,
                                        isAmoled = isAmoled,
                                        reduceMotion = reduceMotion,
                                        startInset = startInset,
                                        endInset = endInset,
                                        lazyItemKey = "tv_search_filtered_discovery_empty",
                                        upFocusRequester = searchBarFocusRequester,
                                        leftFocusRequester = railFocusRequester
                                    )
                                }
                            } else {
                                val filteredDiscoveryRows = filteredDiscovery.chunked(3)
                                itemsIndexed(
                                    items = filteredDiscoveryRows,
                                    key = { rowIndex, row ->
                                        "filtered_discovery_row_${rowIndex}_${row.firstOrNull()?.id ?: ""}"
                                    },
                                    contentType = { _, _ -> "grid_row" }
                                ) { rowIndex, rowItems ->
                                    TvSearchThreeColumnGridRow(
                                        rowItems = rowItems,
                                        rowKey = "search:filtered_discovery:$rowIndex",
                                        lazyItemKey = "filtered_discovery_row_${rowIndex}_${rowItems.firstOrNull()?.id ?: ""}",
                                        startInset = startInset,
                                        endInset = endInset,
                                        gridGap = gridGap,
                                        cardWidth = gridCardWidth,
                                        cardHeight = gridCardHeight,
                                        cornerRadius = gridCardCornerRadius,
                                        upFocusRequester = if (rowIndex == 0 && activeConfigCount == 0 && recentSearches.isEmpty()) {
                                            searchBarFocusRequester
                                        } else {
                                            null
                                        },
                                        onItemFocus = { item ->
                                            focusedMoodItem = item
                                            recordFocusedKey("search:filtered_discovery:$rowIndex:${item.id}_${item.provider ?: ""}")
                                        },
                                        onItemClick = onMediaClick,
                                        onItemLongClick = triggerItemQuickActions
                                    )
                                }
                            }
                        }
                    } else {
                        // RESULTS STAGE
                        item(key = "tv_search_results_header", contentType = "results_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = startInset, end = endInset, top = 6.dp, bottom = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = query.ifBlank { "Search" },
                                    style = AppTypography.titleLarge.copy(
                                        fontSize = 26.sp,
                                        letterSpacing = (-0.4).sp,
                                        color = TextPrimary,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                if (query.isNotEmpty() || isResultsActive) {
                                    TvSearchResetFilterPill(
                                        label = "Clear",
                                        testTag = "tv_search_clear_button",
                                        reduceMotion = reduceMotion,
                                        focusRequester = resultsClearButtonFocusRequester,
                                        upFocusRequester = if (activeConfigCount == 0) searchBarFocusRequester else null,
                                        leftFocusRequester = railFocusRequester,
                                        downFocusRequester = if (uiState is SearchUiState.Results && filteredResults.isNotEmpty()) {
                                            bestMatchPlayFocusRequester
                                        } else {
                                            null
                                        },
                                        onFocusChange = { focused ->
                                            if (focused) recordFocusedKey("search:bar:clear")
                                        },
                                        onClick = performClearAndReturnToDiscovery
                                    )
                                }
                            }
                        }

                        when (uiState) {
                            is SearchUiState.Searching -> {
                                item(key = "tv_search_results_loading", contentType = "skeleton") {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(18.dp),
                                        modifier = Modifier.testTag("tv_search_loading")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = startInset, end = endInset)
                                                .height(228.dp)
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(SkeletonBase)
                                                .border(HairlineWidth, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                                        )
                                        TvSearchGridSkeleton(
                                            startInset = startInset,
                                            endInset = endInset,
                                            gridGap = gridGap,
                                            cardWidth = gridCardWidth,
                                            cardHeight = gridCardHeight,
                                            cornerRadius = gridCardCornerRadius
                                        )
                                    }
                                }
                            }

                            is SearchUiState.Error -> {
                                item(key = "tv_search_results_error", contentType = "message") {
                                    TvSearchMessageCard(
                                        title = uiState.error.getTitle(context),
                                        subtitle = uiState.error.getHint(context),
                                        primaryLabel = "Try Again",
                                        primaryIcon = LucideIcons.Refresh,
                                        onPrimaryClick = onRetrySearch,
                                        primaryTestTag = "tv_search_error_retry",
                                        primaryFocusRequester = errorRetryFocusRequester,
                                        secondaryLabel = if (hasActiveFilter) "Adjust filters" else "Manage sources",
                                        secondaryIcon = if (hasActiveFilter) LucideIcons.Tune else LucideIcons.Extension,
                                        onSecondaryClick = {
                                            if (hasActiveFilter) {
                                                showFiltersDialog = true
                                            } else if (onNavigateToPluginManager != null) {
                                                onNavigateToPluginManager()
                                            } else {
                                                showFiltersDialog = true
                                            }
                                        },
                                        secondaryTestTag = if (hasActiveFilter) {
                                            "tv_search_error_adjust_filters"
                                        } else {
                                            "tv_search_error_manage_sources"
                                        },
                                        tertiaryLabel = if (hasActiveFilter && onNavigateToPluginManager != null) {
                                            "Manage sources"
                                        } else {
                                            null
                                        },
                                        tertiaryIcon = if (hasActiveFilter && onNavigateToPluginManager != null) {
                                            LucideIcons.Extension
                                        } else {
                                            null
                                        },
                                        onTertiaryClick = if (hasActiveFilter && onNavigateToPluginManager != null) {
                                            onNavigateToPluginManager
                                        } else {
                                            null
                                        },
                                        tertiaryTestTag = "tv_search_error_manage_sources",
                                        moodColor = moodColor,
                                        isAmoled = isAmoled,
                                        reduceMotion = reduceMotion,
                                        startInset = startInset,
                                        endInset = endInset,
                                        lazyItemKey = "tv_search_results_error",
                                        upFocusRequester = searchBarFocusRequester,
                                        leftFocusRequester = railFocusRequester
                                    )
                                }
                            }

                            is SearchUiState.Empty -> {
                                item(key = "tv_search_results_empty", contentType = "message") {
                                    TvSearchMessageCard(
                                        title = "No results for \"$query\"",
                                        subtitle = "Check spelling or adjust active filters.",
                                        primaryLabel = if (hasActiveFilter) "Reset Filters" else "Edit Search",
                                        primaryIcon = if (hasActiveFilter) LucideIcons.Close else LucideIcons.Search,
                                        onPrimaryClick = {
                                            if (hasActiveFilter) {
                                                onClearFilters()
                                            } else {
                                                isEditingQuery = true
                                            }
                                        },
                                        secondaryLabel = "Adjust filters",
                                        secondaryIcon = LucideIcons.Tune,
                                        onSecondaryClick = { showFiltersDialog = true },
                                        secondaryTestTag = "tv_search_adjust_filters_button",
                                        tertiaryLabel = if (onNavigateToPluginManager != null) "Manage sources" else null,
                                        tertiaryIcon = if (onNavigateToPluginManager != null) LucideIcons.Extension else null,
                                        onTertiaryClick = onNavigateToPluginManager,
                                        tertiaryTestTag = "tv_search_error_manage_sources",
                                        moodColor = moodColor,
                                        isAmoled = isAmoled,
                                        reduceMotion = reduceMotion,
                                        startInset = startInset,
                                        endInset = endInset,
                                        lazyItemKey = "tv_search_results_empty",
                                        upFocusRequester = searchBarFocusRequester,
                                        leftFocusRequester = railFocusRequester
                                    )
                                }

                                if (rawTrending.isNotEmpty()) {
                                    item(key = "tv_search_empty_trending_header", contentType = "header") {
                                        SectionHeader(
                                            title = "Trending Today",
                                            style = com.euthopiar.data.preferences.SectionLabelStyle.AccentBar,
                                            startPaddingOverride = startInset
                                        )
                                    }
                                    val fallbackRows = rawTrending.take(6).chunked(3)
                                    itemsIndexed(
                                        items = fallbackRows,
                                        key = { idx, row -> "empty_fallback_${idx}_${row.firstOrNull()?.id ?: ""}" },
                                        contentType = { _, _ -> "grid_row" }
                                    ) { rowIndex, rowItems ->
                                        TvSearchThreeColumnGridRow(
                                            rowItems = rowItems,
                                            rowKey = "search:empty_trending:$rowIndex",
                                            lazyItemKey = "empty_fallback_${rowIndex}_${rowItems.firstOrNull()?.id ?: ""}",
                                            startInset = startInset,
                                            endInset = endInset,
                                            gridGap = gridGap,
                                            cardWidth = gridCardWidth,
                                            cardHeight = gridCardHeight,
                                            cornerRadius = gridCardCornerRadius,
                                            onItemFocus = { item ->
                                                focusedMoodItem = item
                                                recordFocusedKey("search:empty_trending:$rowIndex:${item.id}_${item.provider ?: ""}")
                                            },
                                            onItemClick = onMediaClick,
                                            onItemLongClick = triggerItemQuickActions
                                        )
                                    }
                                }
                            }

                            is SearchUiState.Results -> {
                                if (filteredResults.isEmpty()) {
                                    item(key = "tv_search_filtered_results_empty", contentType = "message") {
                                        TvSearchMessageCard(
                                            title = if (query.isBlank()) "Type to search" else "No matching titles",
                                            subtitle = if (query.isBlank()) {
                                                "Enter a title in the search bar."
                                            } else {
                                                "Reset or adjust active filters."
                                            },
                                            primaryLabel = if (hasActiveFilter && query.isNotBlank()) "Reset Filters" else "Edit Search",
                                            primaryIcon = if (hasActiveFilter && query.isNotBlank()) LucideIcons.Close else LucideIcons.Search,
                                            onPrimaryClick = {
                                                if (hasActiveFilter && query.isNotBlank()) {
                                                    onClearFilters()
                                                } else {
                                                    isEditingQuery = true
                                                }
                                            },
                                            secondaryLabel = "Adjust filters",
                                            secondaryIcon = LucideIcons.Tune,
                                            onSecondaryClick = { showFiltersDialog = true },
                                            secondaryTestTag = "tv_search_adjust_filters_button",
                                            moodColor = moodColor,
                                            isAmoled = isAmoled,
                                            reduceMotion = reduceMotion,
                                            startInset = startInset,
                                            endInset = endInset,
                                            lazyItemKey = "tv_search_filtered_results_empty",
                                            upFocusRequester = searchBarFocusRequester,
                                            leftFocusRequester = railFocusRequester
                                        )
                                    }

                                    if (rawTrending.isNotEmpty()) {
                                        item(key = "tv_search_filtered_empty_trending_header", contentType = "header") {
                                            SectionHeader(
                                                title = "Trending Today",
                                                style = com.euthopiar.data.preferences.SectionLabelStyle.AccentBar,
                                                startPaddingOverride = startInset
                                            )
                                        }
                                        val fallbackRows = rawTrending.take(6).chunked(3)
                                        itemsIndexed(
                                            items = fallbackRows,
                                            key = { idx, row -> "filtered_empty_fallback_${idx}_${row.firstOrNull()?.id ?: ""}" },
                                            contentType = { _, _ -> "grid_row" }
                                        ) { rowIndex, rowItems ->
                                            TvSearchThreeColumnGridRow(
                                                rowItems = rowItems,
                                                rowKey = "search:filtered_empty_trending:$rowIndex",
                                                lazyItemKey = "filtered_empty_fallback_${rowIndex}_${rowItems.firstOrNull()?.id ?: ""}",
                                                startInset = startInset,
                                                endInset = endInset,
                                                gridGap = gridGap,
                                                cardWidth = gridCardWidth,
                                                cardHeight = gridCardHeight,
                                                cornerRadius = gridCardCornerRadius,
                                                onItemFocus = { item ->
                                                    focusedMoodItem = item
                                                    recordFocusedKey("search:filtered_empty_trending:$rowIndex:${item.id}_${item.provider ?: ""}")
                                                },
                                                onItemClick = onMediaClick,
                                                onItemLongClick = triggerItemQuickActions
                                            )
                                        }
                                    }
                                } else {
                                    val bestMatch = filteredResults.first()
                                    item(key = "tv_search_best_match", contentType = "best_match") {
                                        CompositionLocalProvider(
                                            LocalTvFocusRowScope provides TvFocusRowScope(
                                                rowKey = "search:best_match",
                                                lazyItemKey = "tv_search_best_match"
                                            )
                                        ) {
                                            TvSearchBestMatchCard(
                                                item = bestMatch,
                                                moodColor = moodColor,
                                                isAmoled = isAmoled,
                                                reduceMotion = reduceMotion,
                                                startInset = startInset,
                                                endInset = endInset,
                                                playFocusRequester = bestMatchPlayFocusRequester,
                                                upFocusRequester = resultsClearButtonFocusRequester,
                                                railFocusRequester = railFocusRequester,
                                                onFocused = {
                                                    focusedMoodItem = bestMatch
                                                    recordFocusedKey(it)
                                                    if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                                                        coroutineScope.launch {
                                                            listState.animateScrollToItem(0)
                                                        }
                                                    }
                                                },
                                                onPlay = {
                                                    if (onPlayMedia != null) {
                                                        onPlayMedia(bestMatch)
                                                    } else {
                                                        onMediaClick(bestMatch)
                                                    }
                                                },
                                                onDetails = { onMediaClick(bestMatch) },
                                                onLongClick = { triggerItemQuickActions(bestMatch) }
                                            )
                                        }
                                    }

                                    val remainingResults = filteredResults.drop(1)
                                    if (remainingResults.isNotEmpty()) {
                                        item(key = "tv_search_more_results_header", contentType = "header") {
                                            SectionHeader(
                                                title = "More Results",
                                                style = com.euthopiar.data.preferences.SectionLabelStyle.AccentBar,
                                                startPaddingOverride = startInset
                                            )
                                        }

                                        val gridRows = remainingResults.chunked(3)
                                        itemsIndexed(
                                            items = gridRows,
                                            key = { rowIndex, row ->
                                                "tv_search_grid_row_${rowIndex}_${row.firstOrNull()?.id ?: ""}"
                                            },
                                            contentType = { _, _ -> "grid_row" }
                                        ) { rowIndex, rowItems ->
                                            TvSearchThreeColumnGridRow(
                                                rowItems = rowItems,
                                                rowKey = "search:grid:$rowIndex",
                                                lazyItemKey = "tv_search_grid_row_${rowIndex}_${rowItems.firstOrNull()?.id ?: ""}",
                                                startInset = startInset,
                                                endInset = endInset,
                                                gridGap = gridGap,
                                                cardWidth = gridCardWidth,
                                                cardHeight = gridCardHeight,
                                                cornerRadius = gridCardCornerRadius,
                                                onUpFromTopRow = if (rowIndex == 0) {
                                                    {
                                                        coroutineScope.launch {
                                                            listState.animateScrollToItem(0)
                                                            withFrameNanos { }
                                                            runCatching { bestMatchPlayFocusRequester.requestFocus() }
                                                        }
                                                    }
                                                } else {
                                                    null
                                                },
                                                onItemFocus = { item ->
                                                    focusedMoodItem = item
                                                    recordFocusedKey("search:grid:${item.id}_${item.provider ?: ""}")
                                                },
                                                onItemClick = onMediaClick,
                                                onItemLongClick = triggerItemQuickActions
                                            )
                                        }
                                    }
                                }
                            }

                            else -> Unit
                        }
                    }
                }
            }
        }

        // TOP-FLUSH LIQUID GLASS SEARCH NOTCH (46dp / 24dp / 18dp aligned with Home & Library)
        TvSearchTopNotchDock(
            query = query,
            isResultsActive = isResultsActive,
            textFieldValue = textFieldValue,
            isEditingQuery = isEditingQuery,
            isSearchFocused = isSearchCapsuleFocused,
            isRefining = isRefining,
            activeConfigCount = activeConfigCount,
            moodColor = moodColor,
            isAmoled = isAmoled,
            hazeState = if (useLiveHaze) searchHazeState else null,
            reduceMotion = reduceMotion,
            searchBarFocusRequester = searchBarFocusRequester,
            imeFocusRequester = imeTextFieldFocusRequester,
            clearButtonFocusRequester = notchClearButtonFocusRequester,
            voiceFocusRequester = voiceButtonFocusRequester,
            phoneQrButtonFocusRequester = phoneQrButtonFocusRequester,
            filtersButtonFocusRequester = filtersButtonFocusRequester,
            downFocusRequester = when {
                uiState is SearchUiState.Error -> errorRetryFocusRequester
                isResultsActive && uiState is SearchUiState.Results && filteredResults.isNotEmpty() -> bestMatchPlayFocusRequester
                else -> firstContentFocusRequester
            },
            railFocusRequester = railFocusRequester,
            onSearchFocusChange = { focused ->
                isSearchCapsuleFocused = focused
                if (focused) {
                    recordFocusedKey(TV_SEARCH_INPUT_KEY)
                    if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                        coroutineScope.launch { listState.animateScrollToItem(0) }
                    }
                }
            },
            onActivateEdit = { isEditingQuery = true },
            onExitEdit = exitEditAndFocusBar,
            onTextChange = { newValue ->
                textFieldValue = newValue
                if (newValue.text != query) {
                    onQueryChange(newValue.text)
                }
            },
            onSubmit = { submitted ->
                isEditingQuery = false
                keyboardController?.hide()
                onSubmitImmediateSearch(submitted)
                coroutineScope.launch {
                    withFrameNanos { }
                    runCatching { searchBarFocusRequester.requestFocus() }
                }
            },
            onClearClick = performClearAndReturnToDiscovery,
            onVoiceClick = {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(
                        RecognizerIntent.EXTRA_PROMPT,
                        "Search movies, series, anime"
                    )
                }
                try {
                    if (intent.resolveActivity(context.packageManager) != null) {
                        speechLauncher.launch(intent)
                    } else {
                        snackbarController.show("Voice search is unavailable on this TV")
                    }
                } catch (_: Throwable) {
                    snackbarController.show("Voice search is unavailable on this TV")
                }
            },
            onPhoneQrClick = {
                isEditingQuery = false
                keyboardController?.hide()
                showPhoneSearchQr = true
            },
            onFiltersClick = {
                isEditingQuery = false
                keyboardController?.hide()
                showFiltersDialog = true
            },
            onRecordFocusedKey = recordFocusedKey,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(20f)
        )

        if (showFiltersDialog) {
            val liveMatchCount = if (isResultsActive) filteredResults.size else filteredDiscovery.size
            TvSearchFiltersDialog(
                selectedType = selectedType,
                selectedSort = selectedSort,
                selectedYear = normalizedYearFilter,
                selectedGenre = normalizedGenreFilter,
                activeConfigCount = activeConfigCount,
                liveMatchCount = liveMatchCount,
                moodColor = moodColor,
                isAmoled = isAmoled,
                reduceMotion = reduceMotion,
                onSetTypeFilter = onSetTypeFilter,
                onSetSort = onSetSort,
                onSetYearFilter = onSetYearFilter,
                onSetGenreFilter = onSetGenreFilter,
                onClearFilters = onClearFilters,
                onDismiss = {
                    showFiltersDialog = false
                }
            )
        }

        if (showPhoneSearchQr) {
            TvCompanionQrDialog(
                initialSection = PortalSection.SEARCH,
                onDismiss = {
                    showPhoneSearchQr = false
                    coroutineScope.launch {
                        withFrameNanos { }
                        runCatching { phoneQrButtonFocusRequester.requestFocus() }
                    }
                },
                onSearchQueryPushed = { pushedQuery, submit ->
                    textFieldValue = TextFieldValue(
                        text = pushedQuery,
                        selection = TextRange(pushedQuery.length)
                    )
                    if (submit) {
                        showPhoneSearchQr = false
                        onSubmitImmediateSearch(pushedQuery)
                        coroutineScope.launch {
                            withFrameNanos { }
                            withFrameNanos { }
                            val focused = runCatching {
                                bestMatchPlayFocusRequester.requestFocus()
                                true
                            }.getOrDefault(false)
                            if (!focused) {
                                runCatching { firstContentFocusRequester.requestFocus() }
                            }
                        }
                    } else {
                        onQueryChange(pushedQuery)
                    }
                }
            )
        }

        quickActionItem?.let { item ->
            val isBookmarked = item.id in bookmarkedIds
            val reaction = UserReaction.fromId(mediaReactions[item.id])
            val sheetItem = item.toSheetItem(
                history = null,
                inWatchlist = isBookmarked,
                reaction = reaction
            )
            val actions = SheetActions(
                onPlay = {
                    quickActionItem = null
                    if (onPlayMedia != null) onPlayMedia(item) else onMediaClick(item)
                },
                onResume = {
                    quickActionItem = null
                    if (onPlayMedia != null) onPlayMedia(item) else onMediaClick(item)
                },
                onToggleWatchlist = {
                    val repo = libraryRepo
                    if (repo != null) {
                        coroutineScope.launch {
                            repo.toggleWatchlist(item)
                            snackbarController.show(
                                message = if (isBookmarked) "Removed from watchlist" else "Added to watchlist",
                                actionLabel = "Undo",
                                durationMillis = 4000L
                            ) {
                                coroutineScope.launch { repo.toggleWatchlist(item) }
                            }
                        }
                    }
                },
                onReact = { nextReaction ->
                    val repo = prefsRepo
                    if (repo != null) {
                        coroutineScope.launch {
                            repo.setMediaReaction(item.id, nextReaction.id)
                        }
                    }
                },
                onShare = {
                    quickActionItem = null
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, item.title)
                        putExtra(Intent.EXTRA_TEXT, "Watch ${item.title} on Euthopiar")
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, "Share ${item.title}"))
                    }
                },
                onDownload = {
                    quickActionItem = null
                    onMediaClick(item)
                },
                onOpenDetails = {
                    quickActionItem = null
                    onMediaClick(item)
                },
                onAddToPlaylist = {
                    quickActionItem = null
                    addToPlaylistMedia = item
                }
            )
            TvMediaQuickActionsDialog(
                item = sheetItem,
                actions = actions,
                onDismiss = { quickActionItem = null }
            )
        }

        addToPlaylistMedia?.let { media ->
            AddToPlaylistSheet(
                mediaId = media.id,
                title = media.title,
                posterUrl = media.posterUrl ?: media.backdropUrl,
                backdropUrl = media.backdropUrl ?: media.posterUrl,
                isTvSeries = media.type == MediaType.TV_SERIES || media.type == MediaType.ANIME,
                year = media.year,
                provider = media.provider,
                hazeState = null,
                onDismiss = {
                    addToPlaylistMedia = null
                    focusMemory?.markPendingRestore(focusRoute)
                    focusRestoreTrigger++
                },
                onPlaylistAction = { msg -> snackbarController.show(msg) }
            )
        }
    }
}

internal fun searchResultStableKey(item: MediaItem): String =
    "${item.type.name}|${item.id}|${item.provider.orEmpty()}"

/**
 * Keeps already-rendered search cards in their exact positions once TV focus enters results,
 * appending newly arrived progressive items strictly at the bottom so D-Pad focus never jumps.
 */
internal fun stabilizeTvSearchResults(
    incoming: List<MediaItem>,
    pinnedKeys: List<String>,
    freezeOrder: Boolean
): Pair<List<MediaItem>, List<String>> {
    if (!freezeOrder || pinnedKeys.isEmpty()) {
        return incoming to incoming.map(::searchResultStableKey)
    }
    val byKey = LinkedHashMap<String, MediaItem>(incoming.size)
    incoming.forEach { item ->
        byKey.putIfAbsent(searchResultStableKey(item), item)
    }
    val ordered = ArrayList<MediaItem>(incoming.size)
    val emittedKeys = HashSet<String>(incoming.size * 2)
    pinnedKeys.forEach { key ->
        val existing = byKey[key]
        if (existing != null && emittedKeys.add(key)) {
            ordered.add(existing)
        }
    }
    incoming.forEach { item ->
        val key = searchResultStableKey(item)
        if (emittedKeys.add(key)) {
            ordered.add(item)
        }
    }
    return ordered to ordered.map(::searchResultStableKey)
}

