package com.euthopiar.ui.search

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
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
import com.euthopiar.R
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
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
import com.euthopiar.ui.components.TvCardTopFlushNotchBadge
import com.euthopiar.ui.components.TvFocusRowScope
import com.euthopiar.ui.components.TvHeroGlassPillButton
import com.euthopiar.ui.components.TvHorizontalMediaCard
import com.euthopiar.ui.components.buildBottomRoundedNotchPath
import com.euthopiar.ui.components.deriveDefaultNotchTag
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
import com.euthopiar.ui.library.sanitizeTitle
import com.euthopiar.ui.navigation.LocalTvRailFocusRequester
import com.euthopiar.ui.navigation.LocalTvRailFocused
import com.euthopiar.ui.navigation.NavTab
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalHeroMoodState
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary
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

private const val TV_SEARCH_INPUT_KEY = "search:bar:input"

private val TV_SEARCH_YEAR_CHIPS = listOf(
    "Any year", "2026", "2025", "2024", "2020s", "2010s", "Classic"
)

private val TV_SEARCH_GENRE_CHIPS = listOf(
    "All genres", "Action", "Sci-Fi", "Thriller", "Drama", "Comedy",
    "Animation", "Horror", "Fantasy", "Crime", "Mystery", "Romance",
    "Adventure", "Documentaries"
)

private class TvSearchFocusKeyHolder(var key: String? = null)

private data class TvSearchSegmentedOption(
    val id: String,
    val label: String,
    val isSelected: Boolean,
    val focusKey: String,
    val testTag: String,
    val onClickLabel: String,
    val onClick: () -> Unit
)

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

    if (!selectedYear.isNullOrBlank() && selectedYear != "Any year") {
        list = list.filter { item ->
            val y = item.year ?: return@filter false
            when (selectedYear) {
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
                else -> selectedYear.toIntOrNull()?.let { y == it } ?: true
            }
        }
    }

    if (!selectedGenre.isNullOrBlank() && selectedGenre != "All genres") {
        list = list.filter { item ->
            item.genres.any { it.equals(selectedGenre, ignoreCase = true) } ||
                item.title.contains(selectedGenre, ignoreCase = true) ||
                (selectedGenre.equals("Anime", ignoreCase = true) && item.type == MediaType.ANIME)
        }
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

private fun resolveSearchLazyItemIndex(
    lazyKey: String?,
    hasRecents: Boolean,
    isResultsActive: Boolean,
    hasActiveFilter: Boolean,
    hasActiveConfig: Boolean
): Int {
    if (lazyKey == null) return 0
    val filterRowOffset = if (hasActiveConfig) 1 else 0
    return when {
        lazyKey == "tv_search_active_filters" -> 0
        lazyKey == "tv_search_recents" -> if (!isResultsActive && hasRecents) filterRowOffset else 0
        lazyKey == "tv_search_top10" -> if (!isResultsActive && !hasActiveFilter) {
            filterRowOffset + (if (hasRecents) 1 else 0)
        } else 0
        lazyKey == "tv_search_best_match" -> if (isResultsActive) 1 + filterRowOffset else 0
        else -> 0
    }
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val windowInfo = LocalWindowInfo.current
    val windowDimensions = rememberWindowDimensions()
    val keyboardController = LocalSoftwareKeyboardController.current
    val snackbarController = LocalSnackbarController.current
    val isAmoled = LocalAmoledMode.current
    val reduceMotion = LocalReduceMotion.current

    val startInset = Dimens.tvRailShowcaseStartInset
    val endInset = windowDimensions.horizontalMargin

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val searchHazeState = rememberHazeState()
    val searchBarFocusRequester = remember { FocusRequester() }
    val imeTextFieldFocusRequester = remember { FocusRequester() }
    val phoneQrButtonFocusRequester = remember { FocusRequester() }
    val filtersButtonFocusRequester = remember { FocusRequester() }
    val firstContentFocusRequester = remember { FocusRequester() }
    val bestMatchPlayFocusRequester = remember { FocusRequester() }
    val isRailFocusedState = LocalTvRailFocused.current
    val density = LocalDensity.current

    var isEditingQuery by remember { mutableStateOf(false) }
    var showFiltersDialog by remember { mutableStateOf(false) }
    var showPhoneSearchQr by remember { mutableStateOf(false) }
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

    val hasTypeFilter = selectedType != null
    val hasGenreFilter = !selectedGenre.isNullOrBlank() && selectedGenre != "All genres"
    val hasYearFilter = !selectedYear.isNullOrBlank() && selectedYear != "Any year"
    val hasSortOverride = selectedSort != SearchSortOption.BEST_MATCH
    val hasActiveFilter = hasTypeFilter || hasGenreFilter || hasYearFilter
    val activeConfigCount = (if (hasTypeFilter) 1 else 0) +
        (if (hasGenreFilter) 1 else 0) +
        (if (hasYearFilter) 1 else 0) +
        (if (hasSortOverride) 1 else 0)

    LaunchedEffect(pendingRestoreVersion, focusRestoreTrigger, windowInfo.isWindowFocused) {
        val mem = focusMemory ?: return@LaunchedEffect
        if (!windowInfo.isWindowFocused) return@LaunchedEffect
        if (!mem.isPendingRestore(focusRoute) && focusRestoreTrigger == 0) return@LaunchedEffect

        withFrameNanos { }
        val savedLazyKey = mem.savedLazyItemKeyForRoute(focusRoute)
        val hasMatchingVisible = savedLazyKey == null ||
            listState.layoutInfo.visibleItemsInfo.any { it.key == savedLazyKey }
        if (!hasMatchingVisible) {
            val targetIdx = resolveSearchLazyItemIndex(
                lazyKey = savedLazyKey,
                hasRecents = recentSearches.isNotEmpty(),
                isResultsActive = isResultsActive,
                hasActiveFilter = hasActiveFilter,
                hasActiveConfig = activeConfigCount > 0
            )
            listState.scrollToItem(targetIdx)
            withFrameNanos { }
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

    BackHandler(enabled = !showFiltersDialog && (isEditingQuery || isResultsActive || query.isNotBlank())) {
        when {
            isEditingQuery -> {
                isEditingQuery = false
                keyboardController?.hide()
                runCatching { searchBarFocusRequester.requestFocus() }
            }
            isResultsActive -> {
                onBackToSearch()
                runCatching { searchBarFocusRequester.requestFocus() }
            }
            query.isNotBlank() -> {
                onClearQuery()
                runCatching { searchBarFocusRequester.requestFocus() }
            }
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

    val rawTrending = (uiState as? SearchUiState.Trending)?.items?.takeIf { it.isNotEmpty() } ?: cachedTrending
    val rawResults = (uiState as? SearchUiState.Results)?.items ?: emptyList()

    val filteredDiscovery = remember(rawTrending, selectedType, selectedGenre, selectedYear, selectedSort) {
        filterAndSortSearchItems(
            items = rawTrending,
            query = "",
            selectedType = selectedType,
            selectedGenre = selectedGenre,
            selectedYear = selectedYear,
            selectedSort = selectedSort
        )
    }

    val filteredResults = remember(rawResults, query, selectedType, selectedGenre, selectedYear, selectedSort) {
        filterAndSortSearchItems(
            items = rawResults,
            query = query,
            selectedType = selectedType,
            selectedGenre = selectedGenre,
            selectedYear = selectedYear,
            selectedSort = selectedSort
        )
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
    val notchClearancePx = with(density) { 76.dp.toPx() }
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .euthopiarAmbientTvCanvas(isAmoled = isAmoled, accentTintProvider = { moodColorState.value })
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

        CompositionLocalProvider(LocalBringIntoViewSpec provides tvSearchBringIntoViewSpec) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = 70.dp, bottom = 56.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = searchHazeState)
                    .focusRequester(firstContentFocusRequester)
                    .focusRestorer()
                    .focusGroup()
                    .testTag("tv_search_lazy_column")
            ) {
                item(key = "tv_search_offline_banner") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = startInset, end = endInset)
                    ) {
                        OfflineBanner()
                    }
                }

                // 2. ACTIVE FILTER SUMMARY STRIP (Only rendered when user activates a filter or sort)
                if (activeConfigCount > 0) {
                    item(key = "tv_search_active_filters") {
                        CompositionLocalProvider(
                            LocalBringIntoViewSpec provides horizontalRowBringIntoViewSpec,
                            LocalTvFocusRowScope provides TvFocusRowScope(
                                rowKey = "search:filter:active",
                                lazyItemKey = "tv_search_active_filters"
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
                                    .focusRestorer()
                                    .focusGroup()
                                    .tvHorizontalLeftFeatherFade(enabled = true, fadeColor = null)
                                    .testTag("tv_search_active_filters_row")
                            ) {
                                item(key = "active_label") {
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

                                if (hasTypeFilter) {
                                    val typeLabel = when (selectedType) {
                                        MediaType.MOVIE -> "Movies"
                                        MediaType.TV_SERIES -> "Series"
                                        MediaType.ANIME -> "Anime"
                                        MediaType.LIVE_TV -> "Live TV"
                                        null -> ""
                                    }
                                    item(key = "active_type") {
                                        TvSearchActiveFilterChip(
                                            label = typeLabel,
                                            reduceMotion = reduceMotion,
                                            focusKey = "search:filter:active:type",
                                            testTag = "tv_search_active_type",
                                            onFocusChange = { focused ->
                                                if (focused) recordFocusedKey("search:filter:active:type")
                                            },
                                            onRemove = { onSetTypeFilter(null) }
                                        )
                                    }
                                }

                                if (hasSortOverride) {
                                    item(key = "active_sort") {
                                        TvSearchActiveFilterChip(
                                            label = "Sort: ${selectedSort.displayName}",
                                            reduceMotion = reduceMotion,
                                            focusKey = "search:filter:active:sort",
                                            testTag = "tv_search_active_sort",
                                            onFocusChange = { focused ->
                                                if (focused) recordFocusedKey("search:filter:active:sort")
                                            },
                                            onRemove = { onSetSort(SearchSortOption.BEST_MATCH) }
                                        )
                                    }
                                }

                                if (hasYearFilter) {
                                    item(key = "active_year") {
                                        TvSearchActiveFilterChip(
                                            label = selectedYear.orEmpty(),
                                            reduceMotion = reduceMotion,
                                            focusKey = "search:filter:active:year",
                                            testTag = "tv_search_active_year",
                                            onFocusChange = { focused ->
                                                if (focused) recordFocusedKey("search:filter:active:year")
                                            },
                                            onRemove = { onSetYearFilter("Any year") }
                                        )
                                    }
                                }

                                if (hasGenreFilter) {
                                    item(key = "active_genre") {
                                        TvSearchActiveFilterChip(
                                            label = selectedGenre.orEmpty(),
                                            reduceMotion = reduceMotion,
                                            focusKey = "search:filter:active:genre",
                                            testTag = "tv_search_active_genre",
                                            onFocusChange = { focused ->
                                                if (focused) recordFocusedKey("search:filter:active:genre")
                                            },
                                            onRemove = { onSetGenreFilter("All genres") }
                                        )
                                    }
                                }

                                item(key = "active_reset") {
                                    TvSearchResetFilterPill(
                                        reduceMotion = reduceMotion,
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
                    item(key = "tv_search_recents") {
                        CompositionLocalProvider(
                            LocalBringIntoViewSpec provides horizontalRowBringIntoViewSpec,
                            LocalTvFocusRowScope provides TvFocusRowScope(
                                rowKey = "search:recent",
                                lazyItemKey = "tv_search_recents"
                            )
                        ) {
                            LazyRow(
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
                                    .focusRestorer()
                                    .focusGroup()
                                    .tvHorizontalLeftFeatherFade(enabled = true, fadeColor = null)
                            ) {
                                item(key = "recent_eyebrow") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(end = 2.dp)
                                    ) {
                                        Text(
                                            text = "RECENT",
                                            style = TextStyle(
                                                fontFamily = AppFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = 0.12.em,
                                                color = Color.White.copy(alpha = 0.56f),
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(0.75.dp)
                                                .height(14.dp)
                                                .background(Color.White.copy(alpha = 0.16f))
                                        )
                                    }
                                }

                                itemsIndexed(
                                    items = recentSearches.take(8),
                                    key = { _, it -> "recent_$it" }
                                ) { idx, recent ->
                                    TvSearchRecentChip(
                                        queryText = recent,
                                        reduceMotion = reduceMotion,
                                        upFocusRequester = if (activeConfigCount == 0) searchBarFocusRequester else null,
                                        leftFocusRequester = if (idx == 0) LocalTvRailFocusRequester.current else null,
                                        onFocusChange = { focused ->
                                            if (focused) recordFocusedKey("search:recent:$recent")
                                        },
                                        onClick = { onSubmitImmediateSearch(recent) },
                                        onLongClick = { onRemoveRecentSearch(recent) }
                                    )
                                }

                                item(key = "recent_clear_all") {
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
                            item(key = "tv_search_top10") {
                                TopTenRow(
                                    items = rawTrending.take(10),
                                    title = "Trending Today",
                                    subtitle = "Most watched across your sources",
                                    onItemClick = onMediaClick,
                                    rowFocusKey = "search:top10",
                                    lazyItemKey = "tv_search_top10",
                                    upFocusRequester = if (activeConfigCount == 0 && recentSearches.isEmpty()) searchBarFocusRequester else null
                                )
                            }

                            item(key = "tv_search_discovery_header") {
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
                                }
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
                                    onItemClick = onMediaClick
                                )
                            }
                        } else if ((uiState as? SearchUiState.Trending)?.isLoading == true) {
                            item(key = "tv_search_discovery_loading") {
                                TvSearchGridSkeleton(
                                    startInset = startInset,
                                    endInset = endInset,
                                    gridGap = gridGap,
                                    cardWidth = gridCardWidth,
                                    cardHeight = gridCardHeight,
                                    cornerRadius = gridCardCornerRadius,
                                    reduceMotion = reduceMotion
                                )
                            }
                        } else if (uiState is SearchUiState.Error) {
                            item(key = "tv_search_discovery_error") {
                                TvSearchMessageCard(
                                    title = "Couldn't load discovery titles",
                                    subtitle = "Check your connection or active catalog sources and try again.",
                                    primaryLabel = "Try Again",
                                    primaryIcon = Icons.Outlined.Refresh,
                                    onPrimaryClick = onRetrySearch,
                                    moodColor = moodColor,
                                    isAmoled = isAmoled,
                                    hazeState = searchHazeState,
                                    reduceMotion = reduceMotion,
                                    startInset = startInset,
                                    endInset = endInset
                                )
                            }
                        }
                    } else {
                        item(key = "tv_search_filtered_discovery_header") {
                            SectionHeader(
                                title = "Filtered Discovery",
                                subtitle = "${filteredDiscovery.size} ${if (filteredDiscovery.size == 1) "title" else "titles"}",
                                style = com.euthopiar.data.preferences.SectionLabelStyle.AccentBar,
                                startPaddingOverride = startInset
                            )
                        }

                        if (filteredDiscovery.isEmpty()) {
                            item(key = "tv_search_filtered_discovery_empty") {
                                TvSearchMessageCard(
                                    title = "No titles match these filters",
                                    subtitle = "Try broadening your type, year, or genre selection.",
                                    primaryLabel = "Reset Filters",
                                    primaryIcon = Icons.Outlined.Close,
                                    onPrimaryClick = onClearFilters,
                                    moodColor = moodColor,
                                    isAmoled = isAmoled,
                                    hazeState = searchHazeState,
                                    reduceMotion = reduceMotion,
                                    startInset = startInset,
                                    endInset = endInset
                                )
                            }
                        } else {
                            val filteredDiscoveryRows = filteredDiscovery.chunked(3)
                            itemsIndexed(
                                items = filteredDiscoveryRows,
                                key = { rowIndex, row ->
                                    "filtered_discovery_row_${rowIndex}_${row.firstOrNull()?.id ?: ""}"
                                }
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
                                    onItemFocus = { item ->
                                        focusedMoodItem = item
                                        recordFocusedKey("search:filtered_discovery:$rowIndex:${item.id}_${item.provider ?: ""}")
                                    },
                                    onItemClick = onMediaClick
                                )
                            }
                        }
                    }
                } else {
                    // RESULTS STAGE
                    item(key = "tv_search_results_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = startInset, end = endInset, top = 6.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = query.ifBlank { "Search" },
                                style = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.4).sp,
                                    color = TextPrimary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            val countLabel = when (uiState) {
                                is SearchUiState.Searching -> "SEARCHING…"
                                is SearchUiState.Results -> if (isRefining) {
                                    "REFINING…"
                                } else {
                                    "${filteredResults.size} ${if (filteredResults.size == 1) "RESULT" else "RESULTS"}"
                                }
                                is SearchUiState.Empty -> "0 RESULTS"
                                is SearchUiState.Error -> "ERROR"
                                else -> ""
                            }

                            if (countLabel.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(ShapeFull)
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .border(0.6.dp, Color.White.copy(alpha = 0.18f), ShapeFull)
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = countLabel,
                                        style = TextStyle(
                                            fontFamily = AppFontFamily,
                                            fontSize = 13.sp,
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

                            if (query.isNotEmpty()) {
                                TvSearchResetFilterPill(
                                    label = "Clear",
                                    testTag = "tv_search_clear_button",
                                    reduceMotion = reduceMotion,
                                    onFocusChange = { focused ->
                                        if (focused) recordFocusedKey("search:bar:clear")
                                    },
                                    onClick = {
                                        isEditingQuery = false
                                        keyboardController?.hide()
                                        onClearQuery()
                                        runCatching { searchBarFocusRequester.requestFocus() }
                                    }
                                )
                            }
                        }
                    }

                    when (uiState) {
                        is SearchUiState.Searching -> {
                            item(key = "tv_search_results_loading") {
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
                                            .background(Color.White.copy(alpha = 0.06f))
                                            .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                                    )
                                    TvSearchGridSkeleton(
                                        startInset = startInset,
                                        endInset = endInset,
                                        gridGap = gridGap,
                                        cardWidth = gridCardWidth,
                                        cardHeight = gridCardHeight,
                                        cornerRadius = gridCardCornerRadius,
                                        reduceMotion = reduceMotion
                                    )
                                }
                            }
                        }

                        is SearchUiState.Error -> {
                            item(key = "tv_search_results_error") {
                                TvSearchMessageCard(
                                    title = "Couldn't load results",
                                    subtitle = "The catalog or scraper request failed. Try searching again.",
                                    primaryLabel = "Try Again",
                                    primaryIcon = Icons.Outlined.Refresh,
                                    onPrimaryClick = onRetrySearch,
                                    moodColor = moodColor,
                                    isAmoled = isAmoled,
                                    hazeState = searchHazeState,
                                    reduceMotion = reduceMotion,
                                    startInset = startInset,
                                    endInset = endInset
                                )
                            }
                        }

                        is SearchUiState.Empty -> {
                            item(key = "tv_search_results_empty") {
                                TvSearchMessageCard(
                                    title = "No results for \"$query\"",
                                    subtitle = "Check the spelling or edit your search query.",
                                    primaryLabel = if (hasActiveFilter) "Reset Filters" else "Edit Search",
                                    primaryIcon = if (hasActiveFilter) Icons.Outlined.Close else Icons.Outlined.Search,
                                    onPrimaryClick = {
                                        if (hasActiveFilter) {
                                            onClearFilters()
                                        } else {
                                            isEditingQuery = true
                                        }
                                    },
                                    moodColor = moodColor,
                                    isAmoled = isAmoled,
                                    hazeState = searchHazeState,
                                    reduceMotion = reduceMotion,
                                    startInset = startInset,
                                    endInset = endInset
                                )
                            }

                            if (rawTrending.isNotEmpty()) {
                                item(key = "tv_search_empty_trending_header") {
                                    SectionHeader(
                                        title = "Trending Today",
                                        style = com.euthopiar.data.preferences.SectionLabelStyle.AccentBar,
                                        startPaddingOverride = startInset
                                    )
                                }
                                val fallbackRows = rawTrending.take(6).chunked(3)
                                itemsIndexed(
                                    items = fallbackRows,
                                    key = { idx, row -> "empty_fallback_${idx}_${row.firstOrNull()?.id ?: ""}" }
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
                                        onItemClick = onMediaClick
                                    )
                                }
                            }
                        }

                        is SearchUiState.Results -> {
                            if (filteredResults.isEmpty()) {
                                item(key = "tv_search_filtered_results_empty") {
                                    TvSearchMessageCard(
                                        title = if (query.isBlank()) "Type to search" else "No matching titles",
                                        subtitle = if (query.isBlank()) {
                                            "Select the search bar above to enter a title or keyword."
                                        } else {
                                            "Try clearing or relaxing your active filters."
                                        },
                                        primaryLabel = if (hasActiveFilter && query.isNotBlank()) "Reset Filters" else "Edit Search",
                                        primaryIcon = if (hasActiveFilter && query.isNotBlank()) Icons.Outlined.Close else Icons.Outlined.Search,
                                        onPrimaryClick = {
                                            if (hasActiveFilter && query.isNotBlank()) {
                                                onClearFilters()
                                            } else {
                                                isEditingQuery = true
                                            }
                                        },
                                        moodColor = moodColor,
                                        isAmoled = isAmoled,
                                        hazeState = searchHazeState,
                                        reduceMotion = reduceMotion,
                                        startInset = startInset,
                                        endInset = endInset
                                    )
                                }

                                if (rawTrending.isNotEmpty()) {
                                    item(key = "tv_search_filtered_empty_trending_header") {
                                        SectionHeader(
                                            title = "Trending Today",
                                            style = com.euthopiar.data.preferences.SectionLabelStyle.AccentBar,
                                            startPaddingOverride = startInset
                                        )
                                    }
                                    val fallbackRows = rawTrending.take(6).chunked(3)
                                    itemsIndexed(
                                        items = fallbackRows,
                                        key = { idx, row -> "filtered_empty_fallback_${idx}_${row.firstOrNull()?.id ?: ""}" }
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
                                            onItemClick = onMediaClick
                                        )
                                    }
                                }
                            } else {
                                val bestMatch = filteredResults.first()
                                item(key = "tv_search_best_match") {
                                    TvSearchBestMatchCard(
                                        item = bestMatch,
                                        moodColor = moodColor,
                                        isAmoled = isAmoled,
                                        hazeState = searchHazeState,
                                        reduceMotion = reduceMotion,
                                        startInset = startInset,
                                        endInset = endInset,
                                        playFocusRequester = bestMatchPlayFocusRequester,
                                        upFocusRequester = if (activeConfigCount == 0) searchBarFocusRequester else null,
                                        railFocusRequester = LocalTvRailFocusRequester.current,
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
                                        onDetails = { onMediaClick(bestMatch) }
                                    )
                                }

                                val remainingResults = filteredResults.drop(1)
                                if (remainingResults.isNotEmpty()) {
                                    item(key = "tv_search_more_results_header") {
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
                                        }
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
                                            onItemClick = onMediaClick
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

        // TOP-FLUSH LIQUID GLASS SEARCH NOTCH (Search Input + Clear + Voice + Filters)
        TvSearchTopNotchDock(
            query = query,
            textFieldValue = textFieldValue,
            isEditingQuery = isEditingQuery,
            isSearchFocused = isSearchCapsuleFocused,
            isRefining = isRefining,
            activeConfigCount = activeConfigCount,
            moodColor = moodColor,
            isAmoled = isAmoled,
            hazeState = searchHazeState,
            reduceMotion = reduceMotion,
            searchBarFocusRequester = searchBarFocusRequester,
            imeFocusRequester = imeTextFieldFocusRequester,
            phoneQrButtonFocusRequester = phoneQrButtonFocusRequester,
            filtersButtonFocusRequester = filtersButtonFocusRequester,
            downFocusRequester = firstContentFocusRequester,
            railFocusRequester = LocalTvRailFocusRequester.current,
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
            onExitEdit = {
                isEditingQuery = false
                keyboardController?.hide()
                runCatching { searchBarFocusRequester.requestFocus() }
            },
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
                runCatching { searchBarFocusRequester.requestFocus() }
            },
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
                selectedYear = selectedYear,
                selectedGenre = selectedGenre,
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
                    runCatching { filtersButtonFocusRequester.requestFocus() }
                }
            )
        }

        if (showPhoneSearchQr) {
            TvCompanionQrDialog(
                initialSection = PortalSection.SEARCH,
                onDismiss = {
                    showPhoneSearchQr = false
                    runCatching { phoneQrButtonFocusRequester.requestFocus() }
                },
                onSearchQueryPushed = { pushedQuery, submit ->
                    textFieldValue = TextFieldValue(
                        text = pushedQuery,
                        selection = TextRange(pushedQuery.length)
                    )
                    if (submit) {
                        showPhoneSearchQr = false
                        onSubmitImmediateSearch(pushedQuery)
                        runCatching { searchBarFocusRequester.requestFocus() }
                    } else {
                        onQueryChange(pushedQuery)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvSearchTopNotchDock(
    query: String,
    textFieldValue: TextFieldValue,
    isEditingQuery: Boolean,
    isSearchFocused: Boolean,
    isRefining: Boolean,
    activeConfigCount: Int,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    searchBarFocusRequester: FocusRequester,
    imeFocusRequester: FocusRequester,
    phoneQrButtonFocusRequester: FocusRequester,
    filtersButtonFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    railFocusRequester: FocusRequester?,
    onSearchFocusChange: (Boolean) -> Unit,
    onActivateEdit: () -> Unit,
    onExitEdit: () -> Unit,
    onTextChange: (TextFieldValue) -> Unit,
    onSubmit: (String) -> Unit,
    onVoiceClick: () -> Unit,
    onPhoneQrClick: () -> Unit,
    onFiltersClick: () -> Unit,
    onRecordFocusedKey: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val notchBottomRadius = 21.dp
    val segmentBottomRadius = 15.dp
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
    val voiceFocusRequester = remember { FocusRequester() }

    Box(
        modifier = modifier
            .height(42.dp)
            .wrapContentWidth()
            .testTag("tv_search_top_notch"),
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
                .padding(start = 6.dp, end = 6.dp, top = 0.dp, bottom = 5.dp)
                .focusGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Primary Search Input Area (fixed width so it dominates the notch cleanly)
            TvSearchNotchInputSegment(
                query = query,
                textFieldValue = textFieldValue,
                isEditingQuery = isEditingQuery,
                isFocused = isSearchFocused,
                isRefining = isRefining,
                segmentShape = segmentShape,
                notchBottomRadius = segmentBottomRadius,
                reduceMotion = reduceMotion,
                capsuleFocusRequester = searchBarFocusRequester,
                imeFocusRequester = imeFocusRequester,
                leftFocusRequester = railFocusRequester,
                rightFocusRequester = voiceFocusRequester,
                downFocusRequester = downFocusRequester,
                onFocusChange = onSearchFocusChange,
                onActivateEdit = onActivateEdit,
                onExitEdit = onExitEdit,
                onTextChange = onTextChange,
                onSubmit = onSubmit,
                modifier = Modifier
                    .width(230.dp)
                    .fillMaxHeight()
            )

            Box(
                modifier = Modifier
                    .width(0.75.dp)
                    .height(14.dp)
                    .background(Color.White.copy(alpha = 0.16f))
            )

            // 2. Compact Voice Search Action
            TvSearchNotchActionSegment(
                shape = segmentShape,
                notchBottomRadius = segmentBottomRadius,
                reduceMotion = reduceMotion,
                focusRequester = voiceFocusRequester,
                leftFocusRequester = searchBarFocusRequester,
                rightFocusRequester = phoneQrButtonFocusRequester,
                downFocusRequester = downFocusRequester,
                focusKey = "search:bar:voice",
                onClickLabel = "Voice search",
                onFocusChange = { focused ->
                    if (focused) onRecordFocusedKey("search:bar:voice")
                },
                onClick = onVoiceClick,
                modifier = Modifier
                    .width(34.dp)
                    .fillMaxHeight()
                    .testTag("tv_search_voice_button")
            ) { contentTint, _ ->
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = "Voice search",
                    tint = contentTint,
                    modifier = Modifier.size(16.dp)
                )
            }

            // 3. Compact Phone Keyboard QR Action
            TvSearchNotchActionSegment(
                shape = segmentShape,
                notchBottomRadius = segmentBottomRadius,
                reduceMotion = reduceMotion,
                focusRequester = phoneQrButtonFocusRequester,
                leftFocusRequester = voiceFocusRequester,
                rightFocusRequester = filtersButtonFocusRequester,
                downFocusRequester = downFocusRequester,
                focusKey = "search:bar:phone_qr",
                onClickLabel = "Type search from phone via QR",
                onFocusChange = { focused ->
                    if (focused) onRecordFocusedKey("search:bar:phone_qr")
                },
                onClick = onPhoneQrClick,
                modifier = Modifier
                    .width(34.dp)
                    .fillMaxHeight()
                    .testTag("tv_search_phone_qr_button")
            ) { contentTint, _ ->
                Icon(
                    imageVector = Icons.Outlined.QrCode2,
                    contentDescription = "Type search from phone",
                    tint = contentTint,
                    modifier = Modifier.size(16.dp)
                )
            }

            // 4. Compact Filters Action (expands minimally only to show active count badge)
            TvSearchNotchActionSegment(
                shape = segmentShape,
                notchBottomRadius = segmentBottomRadius,
                reduceMotion = reduceMotion,
                focusRequester = filtersButtonFocusRequester,
                leftFocusRequester = phoneQrButtonFocusRequester,
                rightFocusRequester = FocusRequester.Cancel,
                downFocusRequester = downFocusRequester,
                isActive = activeConfigCount > 0,
                focusKey = "search:bar:filters",
                onClickLabel = if (activeConfigCount > 0) {
                    "Filters and sort, $activeConfigCount active"
                } else {
                    "Filters and sort"
                },
                onFocusChange = { focused ->
                    if (focused) onRecordFocusedKey("search:bar:filters")
                },
                onClick = onFiltersClick,
                modifier = Modifier
                    .then(if (activeConfigCount > 0) Modifier.wrapContentWidth() else Modifier.width(34.dp))
                    .fillMaxHeight()
                    .testTag("tv_search_filters_button")
            ) { contentTint, isFocused ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = if (activeConfigCount > 0) {
                        Modifier.padding(horizontal = 9.dp)
                    } else {
                        Modifier
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Filters and sort",
                        tint = contentTint,
                        modifier = Modifier.size(16.dp)
                    )
                    if (activeConfigCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(if (isFocused) Color(0xFF0B0B0F) else Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeConfigCount.toString(),
                                style = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                    color = if (isFocused) Color.White else Color(0xFF0B0B0F),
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
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvSearchNotchInputSegment(
    query: String,
    textFieldValue: TextFieldValue,
    isEditingQuery: Boolean,
    isFocused: Boolean,
    isRefining: Boolean,
    segmentShape: RoundedCornerShape,
    notchBottomRadius: Dp,
    reduceMotion: Boolean,
    capsuleFocusRequester: FocusRequester,
    imeFocusRequester: FocusRequester,
    leftFocusRequester: FocusRequester?,
    rightFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    onActivateEdit: () -> Unit,
    onExitEdit: () -> Unit,
    onTextChange: (TextFieldValue) -> Unit,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeState = isFocused || isEditingQuery
    val glassFillAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && !isEditingQuery -> 0.16f
            isEditingQuery -> 0.12f
            else -> 0f
        },
        animationSpec = if (reduceMotion) snap() else tween(130),
        label = "tvSearchNotchInputGlassFill"
    )
    val rimAlpha by animateFloatAsState(
        targetValue = when {
            isFocused && !isEditingQuery -> 0.62f
            isEditingQuery -> 0.46f
            else -> 0f
        },
        animationSpec = if (reduceMotion) snap() else tween(130),
        label = "tvSearchNotchInputRim"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            activeState -> Color.White
            query.isNotBlank() -> Color.White.copy(alpha = 0.88f)
            else -> Color.White.copy(alpha = 0.72f)
        },
        animationSpec = if (reduceMotion) snap() else tween(120),
        label = "tvSearchNotchInputIconTint"
    )
    val textTint by animateColorAsState(
        targetValue = when {
            activeState -> Color.White
            query.isNotBlank() -> Color.White.copy(alpha = 0.92f)
            else -> Color.White.copy(alpha = 0.62f)
        },
        animationSpec = if (reduceMotion) snap() else tween(120),
        label = "tvSearchNotchInputTextTint"
    )

    Box(
        modifier = modifier
            .zIndex(if (activeState) 2f else 0f)
            .focusRequester(capsuleFocusRequester)
            .focusProperties {
                if (leftFocusRequester != null) left = leftFocusRequester
                right = rightFocusRequester
                up = FocusRequester.Cancel
                down = downFocusRequester
            }
            .tvClickable(
                shape = segmentShape,
                focusedScale = 1.0f,
                pressScale = 0.985f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = TV_SEARCH_INPUT_KEY,
                focusFallbackKey = "search:bar",
                onFocusChange = onFocusChange,
                onClickLabel = if (isEditingQuery) "Editing search query" else "Edit search query",
                onClick = {
                    if (!isEditingQuery) {
                        onActivateEdit()
                    }
                }
            )
            .testTag("tv_search_input_pill"),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    if (glassFillAlpha > 0.005f || rimAlpha > 0.005f) {
                        val bottomRadiusPx = notchBottomRadius.toPx()
                        if (glassFillAlpha > 0.005f) {
                            val fillPath = buildBottomRoundedNotchPath(
                                left = 0f,
                                top = 0f,
                                width = size.width,
                                height = size.height,
                                bottomCornerRadiusPx = bottomRadiusPx,
                                closedTop = true
                            )
                            drawPath(path = fillPath, color = Color.White.copy(alpha = glassFillAlpha))
                        }
                        if (rimAlpha > 0.005f) {
                            val edgePath = buildBottomRoundedNotchPath(
                                left = 0f,
                                top = 0f,
                                width = size.width,
                                height = size.height,
                                bottomCornerRadiusPx = bottomRadiusPx,
                                closedTop = false
                            )
                            drawPath(
                                path = edgePath,
                                color = Color.White.copy(alpha = rimAlpha),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = if (isFocused && !isEditingQuery) 1.1.dp.toPx() else 0.9.dp.toPx()
                                )
                            )
                        }
                    }
                }
                .padding(start = 13.dp, end = 11.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(15.dp)
                )

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (isEditingQuery) {
                        if (textFieldValue.text.isEmpty()) {
                            Text(
                                text = "Type a title…",
                                style = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontSize = 13.5.sp,
                                    color = Color.White.copy(alpha = 0.48f),
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = textFieldValue,
                            onValueChange = onTextChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            ),
                            cursorBrush = SolidColor(Color.White),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { onSubmit(textFieldValue.text) }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(imeFocusRequester)
                                .onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown) {
                                        when (event.key) {
                                            Key.Back, Key.Escape, Key.DirectionDown -> {
                                                onExitEdit()
                                                true
                                            }
                                            Key.Enter, Key.NumPadEnter -> {
                                                onSubmit(textFieldValue.text)
                                                true
                                            }
                                            else -> false
                                        }
                                    } else {
                                        false
                                    }
                                }
                                .testTag("tv_search_text_field")
                        )
                    } else {
                        Text(
                            text = if (query.isEmpty()) "Search titles…" else query,
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = if (query.isNotEmpty() || isFocused) FontWeight.Medium else FontWeight.Normal,
                                color = textTint,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (isRefining) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = Color.White,
                        strokeWidth = 1.8.dp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvSearchNotchActionSegment(
    shape: RoundedCornerShape,
    notchBottomRadius: Dp,
    reduceMotion: Boolean,
    focusRequester: FocusRequester,
    leftFocusRequester: FocusRequester,
    rightFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    focusKey: String,
    onClickLabel: String,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    isActive: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable (contentTint: Color, isFocused: Boolean) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusFillAlpha by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(115),
        label = "tvSearchNotchActionFill"
    )
    val focusScale by animateFloatAsState(
        targetValue = if (isFocused) 1.07f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 480f),
        label = "tvSearchNotchActionScale"
    )
    val contentTint by animateColorAsState(
        targetValue = when {
            isFocused -> Color(0xFF0B0B0F)
            isActive -> Color.White
            else -> Color.White.copy(alpha = 0.78f)
        },
        animationSpec = if (reduceMotion) snap() else tween(115),
        label = "tvSearchNotchActionTint"
    )

    Box(
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .focusRequester(focusRequester)
            .focusProperties {
                left = leftFocusRequester
                right = rightFocusRequester
                up = FocusRequester.Cancel
                down = downFocusRequester
            }
            .tvClickable(
                shape = shape,
                focusedScale = 1.0f,
                pressScale = 0.965f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = focusKey,
                focusFallbackKey = "search:bar",
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange(focused)
                },
                onClickLabel = onClickLabel,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = focusScale
                    scaleY = focusScale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    this.shape = shape
                    clip = false
                }
                .drawBehind {
                    val bottomRadiusPx = notchBottomRadius.toPx()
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
                    } else if (isActive) {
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
                            color = Color.White.copy(alpha = 0.26f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.75.dp.toPx())
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            content(contentTint, isFocused)
        }
    }
}

@Composable
private fun TvSearchSegmentedDockBar(
    prefixLabel: String,
    options: List<TvSearchSegmentedOption>,
    hazeState: HazeState?,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    focusFallbackKey: String,
    onOptionFocused: (String) -> Unit,
    firstOptionFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return

    val density = LocalDensity.current
    val boundsById = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
    val selectedOption = options.firstOrNull { it.isSelected } ?: options.firstOrNull()
    val lensLeftAnim = remember { Animatable(0f) }
    val lensWidthAnim = remember { Animatable(0f) }
    var hasSettledLens by remember { mutableStateOf(false) }

    val targetBounds = selectedOption?.let { boundsById[it.id] }
    LaunchedEffect(targetBounds?.first, targetBounds?.second) {
        val bounds = targetBounds ?: return@LaunchedEffect
        val (targetLeft, targetWidth) = bounds
        if (targetWidth <= 0f) return@LaunchedEffect
        if (!hasSettledLens || reduceMotion) {
            lensLeftAnim.snapTo(targetLeft)
            lensWidthAnim.snapTo(targetWidth)
            hasSettledLens = true
        } else {
            val springSpec = spring<Float>(
                dampingRatio = 0.80f,
                stiffness = Spring.StiffnessMediumLow
            )
            launch { lensLeftAnim.animateTo(targetLeft, springSpec) }
            launch { lensWidthAnim.animateTo(targetWidth, springSpec) }
        }
    }

    Box(
        modifier = modifier
            .height(38.dp)
            .tvCategoryDockGlassSurface(
                shape = ShapeFull,
                hazeState = hazeState,
                isAmoled = isAmoled,
                isTopNotch = false,
                notchBottomCornerRadius = 0.dp,
                moodColor = moodColor
            )
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (hasSettledLens && lensWidthAnim.value > 0f) {
            val widthDp = with(density) { lensWidthAnim.value.toDp() }
            Box(
                modifier = Modifier
                    .offset { IntOffset(lensLeftAnim.value.roundToInt(), 0) }
                    .width(widthDp)
                    .fillMaxHeight()
                    .clip(ShapeFull)
                    .background(Color.White.copy(alpha = if (isAmoled) 0.16f else 0.18f))
                    .border(
                        width = 0.6.dp,
                        color = Color.White.copy(alpha = 0.28f),
                        shape = ShapeFull
                    )
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxHeight()
        ) {
            Text(
                text = prefixLabel,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.10.em,
                    color = Color.White.copy(alpha = 0.62f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(start = 8.dp, end = 5.dp)
            )
            Box(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .width(0.75.dp)
                    .height(14.dp)
                    .background(Color.White.copy(alpha = 0.16f))
            )

            options.forEachIndexed { index, option ->
                key(option.id) {
                    var isFocused by remember { mutableStateOf(false) }
                    val focusColors = rememberTvGlassFocusColors(
                        isFocused = isFocused,
                        isSelected = option.isSelected,
                        unfocusedContainer = Color.Transparent,
                        selectedContainer = Color.Transparent,
                        focusedContainer = Color.White,
                        focusedContentColor = Color(0xFF0B0B0F),
                        unfocusedContentColor = Color.White,
                        unselectedContentColor = Color.White.copy(alpha = 0.76f),
                        reduceMotion = reduceMotion
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .zIndex(if (isFocused) 2f else 0f)
                            .then(
                                if (index == 0 && firstOptionFocusRequester != null) {
                                    Modifier.focusRequester(firstOptionFocusRequester)
                                } else {
                                    Modifier
                                }
                            )
                            .onGloballyPositioned { coords ->
                                val b = coords.boundsInParent()
                                val prev = boundsById[option.id]
                                if (prev == null || prev.first != b.left || prev.second != b.width) {
                                    boundsById[option.id] = b.left to b.width
                                }
                            }
                            .testTag(option.testTag)
                            .tvClickable(
                                shape = ShapeFull,
                                focusedScale = 1.05f,
                                pressScale = 0.965f,
                                focusedBorderWidth = 0.dp,
                                focusedElevation = 4.dp,
                                focusKey = option.focusKey,
                                focusFallbackKey = focusFallbackKey,
                                onFocusChange = { focused ->
                                    isFocused = focused
                                    if (focused) onOptionFocused(option.focusKey)
                                },
                                onClickLabel = option.onClickLabel,
                                onClick = option.onClick
                            )
                            .clip(ShapeFull)
                            .background(focusColors.containerColor)
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 13.sp,
                                fontWeight = if (isFocused || option.isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                                color = focusColors.contentColor,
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
private fun TvSearchActiveFilterChip(
    label: String,
    reduceMotion: Boolean,
    focusKey: String,
    testTag: String,
    onFocusChange: (Boolean) -> Unit,
    onRemove: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        isSelected = true,
        unfocusedContainer = Color.White.copy(alpha = 0.14f),
        selectedContainer = Color.White.copy(alpha = 0.14f),
        focusedContainer = Color.White,
        focusedContentColor = Color(0xFF0B0B0F),
        unfocusedContentColor = Color.White,
        unselectedContentColor = Color.White,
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
                focusFallbackKey = "search:filter:active",
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange(focused)
                },
                onClickLabel = "Remove $label filter",
                onClick = onRemove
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
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                color = colors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
        Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = null,
            tint = if (isFocused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.70f),
            modifier = Modifier.size(13.dp)
        )
    }
}

@Composable
private fun TvSearchResetFilterPill(
    reduceMotion: Boolean,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    label: String = "Reset",
    testTag: String = "tv_search_reset_filters"
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        unfocusedContainer = Color.White.copy(alpha = 0.08f),
        focusedContainer = Color.White,
        focusedContentColor = Color(0xFF0B0B0F),
        unfocusedContentColor = Color.White.copy(alpha = 0.88f),
        unfocusedBorderAlpha = 0.20f,
        reduceMotion = reduceMotion
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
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
                focusKey = "search:filter:${label.lowercase()}",
                focusFallbackKey = "search:filter:active",
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange(focused)
                },
                onClickLabel = label,
                onClick = onClick
            )
            .clip(ShapeFull)
            .background(colors.containerColor)
            .border(0.6.dp, colors.borderColor, ShapeFull)
            .padding(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = null,
            tint = colors.contentColor,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontSize = 13.sp,
                fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Medium,
                color = colors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TvSearchFilterChip(
    label: String,
    isSelected: Boolean,
    reduceMotion: Boolean,
    focusKey: String?,
    testTag: String,
    onFocusChange: (Boolean) -> Unit,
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
                focusFallbackKey = "search:filter:chips",
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange(focused)
                },
                onClickLabel = "Filter by $label",
                onClick = onClick
            )
            .clip(ShapeFull)
            .background(colors.containerColor)
            .border(0.6.dp, colors.borderColor, ShapeFull)
            .padding(horizontal = 12.dp)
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
                fontSize = 13.sp,
                fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontFeatureSettings = "tnum",
                color = colors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TvSearchRecentChip(
    queryText: String,
    reduceMotion: Boolean,
    upFocusRequester: FocusRequester? = null,
    leftFocusRequester: FocusRequester? = null,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        unfocusedContainer = Color.White.copy(alpha = 0.08f),
        focusedContainer = Color.White,
        focusedContentColor = Color(0xFF0B0B0F),
        unfocusedContentColor = Color.White,
        unselectedContentColor = Color.White.copy(alpha = 0.90f),
        unfocusedBorderAlpha = 0.16f,
        reduceMotion = reduceMotion
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .height(36.dp)
            .zIndex(if (isFocused) 2f else 0f)
            .then(
                if (upFocusRequester != null || leftFocusRequester != null) {
                    Modifier.focusProperties {
                        if (upFocusRequester != null) up = upFocusRequester
                        if (leftFocusRequester != null) left = leftFocusRequester
                    }
                } else {
                    Modifier
                }
            )
            .testTag("tv_search_recent_chip_$queryText")
            .tvClickable(
                shape = ShapeFull,
                focusedScale = 1.06f,
                pressScale = 0.965f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 4.dp,
                focusKey = "search:recent:$queryText",
                focusFallbackKey = "search:recent",
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange(focused)
                },
                onClickLabel = "Search for $queryText",
                onLongClick = onLongClick,
                onClick = onClick
            )
            .clip(ShapeFull)
            .background(colors.containerColor)
            .border(0.6.dp, colors.borderColor, ShapeFull)
            .padding(horizontal = 13.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = null,
            tint = if (isFocused) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = queryText,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = colors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 200.dp)
        )
    }
}

@Composable
private fun TvSearchClearRecentsChip(
    reduceMotion: Boolean,
    upFocusRequester: FocusRequester? = null,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val colors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        unfocusedContainer = Color.White.copy(alpha = 0.06f),
        focusedContainer = Color.White,
        focusedContentColor = Color(0xFF0B0B0F),
        unfocusedContentColor = Color.White.copy(alpha = 0.80f),
        unselectedContentColor = Color.White.copy(alpha = 0.76f),
        unfocusedBorderAlpha = 0.14f,
        reduceMotion = reduceMotion
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .height(36.dp)
            .zIndex(if (isFocused) 2f else 0f)
            .then(
                if (upFocusRequester != null) {
                    Modifier.focusProperties { up = upFocusRequester }
                } else {
                    Modifier
                }
            )
            .testTag("tv_search_clear_recents")
            .tvClickable(
                shape = ShapeFull,
                focusedScale = 1.06f,
                pressScale = 0.965f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 4.dp,
                focusKey = "search:recent:clear_all",
                focusFallbackKey = "search:recent",
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange(focused)
                },
                onClickLabel = "Clear all recent searches",
                onClick = onClick
            )
            .clip(ShapeFull)
            .background(colors.containerColor)
            .border(0.6.dp, colors.borderColor, ShapeFull)
            .padding(horizontal = 14.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.DeleteSweep,
            contentDescription = null,
            tint = colors.contentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "Clear All",
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = colors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TvSearchBestMatchCard(
    item: MediaItem,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    startInset: Dp,
    endInset: Dp,
    playFocusRequester: FocusRequester,
    upFocusRequester: FocusRequester?,
    railFocusRequester: FocusRequester?,
    onFocused: (String) -> Unit,
    onPlay: () -> Unit,
    onDetails: () -> Unit
) {
    val context = LocalContext.current
    val cleanTitle = remember(item.title) { sanitizeTitle(item.title) }
    val enrichment = rememberTvCardMediaEnrichment(item = item)

    val artworkUrl = enrichment.backdropUrl
        ?: item.backdropUrl?.takeIf { it.isNotBlank() }
        ?: item.posterUrl?.takeIf { it.isNotBlank() }
    val effectiveLogoUrl = enrichment.logoUrl ?: item.logoUrl?.takeIf { it.isNotBlank() }
    val effectiveYear = enrichment.year ?: item.year
    val effectiveRating = remember(enrichment.rating, item.rating) {
        formatImdbScoreValue(enrichment.rating ?: item.rating)
    }
    val effectiveSynopsis = enrichment.synopsis?.takeIf { it.isNotBlank() }
        ?: item.description?.takeIf { it.isNotBlank() }

    val typeLabel = when (item.type) {
        MediaType.MOVIE -> "Movie"
        MediaType.TV_SERIES -> "Series"
        MediaType.ANIME -> "Anime"
        MediaType.LIVE_TV -> "Live TV"
    }

    var isPlayFocused by remember { mutableStateOf(false) }
    var isDetailsFocused by remember { mutableStateOf(false) }
    val isCardActive = isPlayFocused || isDetailsFocused

    val backdropScale by animateFloatAsState(
        targetValue = if (isCardActive && !reduceMotion) 1.035f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.84f, stiffness = 360f),
        label = "tvSearchBestMatchBackdropScale"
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
    val notchTag = remember(item) { deriveDefaultNotchTag(item) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startInset, end = endInset, bottom = 14.dp)
            .height(244.dp)
            .heroMoodGlassSurface(
                shape = cardShape,
                moodColor = moodColor,
                isAmoled = isAmoled,
                hazeState = hazeState,
                blurRadius = 24.dp,
                borderWidth = if (isCardActive) 1.4.dp else 0.75.dp,
                topLightAlpha = if (isCardActive) 0.14f else 0.09f,
                catchlightAlpha = if (isCardActive) 0.62f else 0.36f
            )
            .testTag("tv_search_best_match_card")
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
                    .fillMaxWidth(0.62f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                        scaleX = backdropScale
                        scaleY = backdropScale
                    }
                    .drawWithCache {
                        val horizontalMask = Brush.horizontalGradient(
                            0.00f to Color.Transparent,
                            0.12f to Color(0x28000000),
                            0.36f to Color(0xB8000000),
                            0.70f to Color.Black,
                            1.00f to Color.Black
                        )
                        val bottomMask = Brush.verticalGradient(
                            0.00f to Color.Black,
                            0.78f to Color.Black,
                            1.00f to Color(0x70000000)
                        )
                        onDrawWithContent {
                            drawContent()
                            drawRect(brush = horizontalMask, blendMode = BlendMode.DstIn)
                            drawRect(brush = bottomMask, blendMode = BlendMode.DstIn)
                        }
                    }
            )
        }

        if (notchTag != null) {
            TvCardTopFlushNotchBadge(
                tag = notchTag,
                focusProgressProvider = { if (isCardActive) 1f else 0f },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 28.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.54f)
                .padding(start = 26.dp, top = 18.dp, bottom = 18.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "BEST MATCH",
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.10.em,
                    color = Color.White.copy(alpha = 0.70f),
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
                        .heightIn(min = 24.dp, max = 52.dp)
                        .widthIn(max = 290.dp)
                )
            } else {
                Text(
                    text = cleanTitle,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        color = TextPrimary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                val baseMeta = buildString {
                    append(typeLabel)
                    effectiveYear?.let { append("  ·  $it") }
                }
                Text(
                    text = baseMeta,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                        color = Color.White.copy(alpha = 0.88f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false
                )

                if (!effectiveRating.isNullOrBlank()) {
                    Text(
                        text = "·",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.54f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                    Image(
                        painter = painterResource(id = R.drawable.ic_imdb_logo_badge),
                        contentDescription = "IMDb",
                        modifier = Modifier
                            .height(12.5.dp)
                            .aspectRatio(256f / 129f),
                        contentScale = ContentScale.Fit
                    )
                    Text(
                        text = "$effectiveRating/10",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                            color = TextPrimary,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (!effectiveSynopsis.isNullOrBlank()) {
                Text(
                    text = effectiveSynopsis,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 14.5.sp,
                        lineHeight = 19.sp,
                        color = Color.White.copy(alpha = 0.80f)
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TvHeroGlassPillButton(
                    glassModifier = primaryGlass,
                    reduceMotion = reduceMotion,
                    onClickLabel = "Play $cleanTitle",
                    onClick = onPlay,
                    onFocusChange = { focused ->
                        isPlayFocused = focused
                        if (focused) onFocused("search:best_match:play")
                    },
                    focusKey = "search:best_match:play",
                    focusFallbackKey = "search:best_match",
                    focusedScale = 1.07f,
                    modifier = Modifier
                        .height(44.dp)
                        .focusRequester(playFocusRequester)
                        .focusProperties {
                            if (upFocusRequester != null) up = upFocusRequester
                            if (railFocusRequester != null) left = railFocusRequester
                        }
                        .testTag("tv_search_best_match_play")
                ) { contentTint, _ ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.padding(horizontal = 20.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Play,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Play",
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 15.sp,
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
                        if (focused) onFocused("search:best_match:details")
                    },
                    focusKey = "search:best_match:details",
                    focusFallbackKey = "search:best_match",
                    focusedScale = 1.07f,
                    modifier = Modifier
                        .height(44.dp)
                        .then(
                            if (upFocusRequester != null) {
                                Modifier.focusProperties { up = upFocusRequester }
                            } else {
                                Modifier
                            }
                        )
                        .testTag("tv_search_best_match_details")
                ) { contentTint, _ ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Details",
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 15.sp,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvSearchThreeColumnGridRow(
    rowItems: List<MediaItem>,
    rowKey: String,
    lazyItemKey: String,
    startInset: Dp,
    endInset: Dp,
    gridGap: Dp,
    cardWidth: Dp,
    cardHeight: Dp,
    cornerRadius: Dp,
    onUpFromTopRow: (() -> Unit)? = null,
    onItemFocus: (MediaItem) -> Unit,
    onItemClick: (MediaItem) -> Unit
) {
    val railFocusRequester = LocalTvRailFocusRequester.current
    CompositionLocalProvider(
        LocalTvFocusRowScope provides TvFocusRowScope(
            rowKey = rowKey,
            lazyItemKey = lazyItemKey
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = startInset, end = endInset, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(gridGap),
            verticalAlignment = Alignment.Top
        ) {
            rowItems.forEachIndexed { colIndex, item ->
                key("${item.id}_${item.provider ?: ""}") {
                    TvHorizontalMediaCard(
                        item = item,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        cornerRadius = cornerRadius,
                        focusedScale = 1.07f,
                        subtleBottomOutline = true,
                        focusKey = "$rowKey:${item.id}_${item.provider ?: ""}",
                        leftFocusRequester = if (colIndex == 0) railFocusRequester else null,
                        onFocusChange = { focused ->
                            if (focused) onItemFocus(item)
                        },
                        onClick = { onItemClick(item) },
                        modifier = Modifier
                            .then(
                                if (onUpFromTopRow != null) {
                                    Modifier.onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type == KeyEventType.KeyDown &&
                                            keyEvent.key == Key.DirectionUp
                                        ) {
                                            onUpFromTopRow()
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .testTag("tv_search_grid_card_${item.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun TvSearchMessageCard(
    title: String,
    subtitle: String,
    primaryLabel: String,
    primaryIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onPrimaryClick: () -> Unit,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    startInset: Dp,
    endInset: Dp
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
            .padding(start = startInset, end = endInset, top = 12.dp, bottom = 18.dp),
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
                    blurRadius = 24.dp
                )
                .padding(horizontal = 26.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    color = TextSecondary
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            TvHeroGlassPillButton(
                glassModifier = primaryGlass,
                reduceMotion = reduceMotion,
                onClickLabel = primaryLabel,
                onClick = onPrimaryClick,
                focusKey = "search:message:action",
                focusFallbackKey = "search:message:action",
                focusedScale = 1.07f,
                modifier = Modifier.height(44.dp)
            ) { contentTint, _ ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    Icon(
                        imageVector = primaryIcon,
                        contentDescription = null,
                        tint = contentTint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = primaryLabel,
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 15.sp,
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
private fun TvSearchGridSkeleton(
    startInset: Dp,
    endInset: Dp,
    gridGap: Dp,
    cardWidth: Dp,
    cardHeight: Dp,
    cornerRadius: Dp,
    reduceMotion: Boolean
) {
    val pulseAlpha = if (reduceMotion) {
        0.09f
    } else {
        val transition = rememberInfiniteTransition(label = "tvSearchSkeletonPulse")
        val alpha by transition.animateFloat(
            initialValue = 0.05f,
            targetValue = 0.13f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "tvSearchSkeletonAlpha"
        )
        alpha
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startInset, end = endInset),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        repeat(2) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(gridGap)
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .width(cardWidth)
                            .height(cardHeight)
                            .clip(RoundedCornerShape(cornerRadius))
                            .background(Color.White.copy(alpha = pulseAlpha))
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvSearchFiltersDialog(
    selectedType: MediaType?,
    selectedSort: SearchSortOption,
    selectedYear: String?,
    selectedGenre: String?,
    activeConfigCount: Int,
    liveMatchCount: Int,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    onSetTypeFilter: (MediaType?) -> Unit,
    onSetSort: (SearchSortOption) -> Unit,
    onSetYearFilter: (String?) -> Unit,
    onSetGenreFilter: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val enterAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    var isDismissing by remember { mutableStateOf(false) }
    val firstOptionFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            enterAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 190, easing = LinearOutSlowInEasing)
            )
        }
        withFrameNanos { }
        runCatching { firstOptionFocusRequester.requestFocus() }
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

    val typeOptions = remember(selectedType) {
        listOf(
            null to "All",
            MediaType.MOVIE to "Movies",
            MediaType.TV_SERIES to "Series",
            MediaType.ANIME to "Anime",
            MediaType.LIVE_TV to "Live TV"
        ).map { (type, label) ->
            TvSearchSegmentedOption(
                id = "dialog_type_${label.lowercase()}",
                label = label,
                isSelected = selectedType == type,
                focusKey = "search:dialog:type:${label.lowercase()}",
                testTag = "tv_search_type_${label.lowercase().replace(' ', '_')}",
                onClickLabel = "Filter by $label",
                onClick = { onSetTypeFilter(type) }
            )
        }
    }

    val sortOptions = remember(selectedSort) {
        SearchSortOption.entries.map { opt ->
            TvSearchSegmentedOption(
                id = "dialog_sort_${opt.name.lowercase()}",
                label = opt.displayName,
                isSelected = selectedSort == opt,
                focusKey = "search:dialog:sort:${opt.name.lowercase()}",
                testTag = "tv_search_sort_${opt.name.lowercase()}",
                onClickLabel = "Sort by ${opt.displayName}",
                onClick = { onSetSort(opt) }
            )
        }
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
                    .padding(horizontal = 48.dp, vertical = 20.dp)
                    .testTag("tv_search_filters_dialog"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 736.dp)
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 26.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Header row with title + live match count pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "REFINE CATALOG",
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.12.em,
                                        color = Color.White.copy(alpha = 0.60f),
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "Filters & Sort",
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.4).sp,
                                        color = TextPrimary,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(ShapeFull)
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .border(0.6.dp, Color.White.copy(alpha = 0.22f), ShapeFull)
                                    .padding(horizontal = 13.dp, vertical = 6.dp)
                                    .testTag("tv_search_dialog_match_count")
                            ) {
                                Text(
                                    text = "$liveMatchCount ${if (liveMatchCount == 1) "MATCH" else "MATCHES"}",
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.08.em,
                                        fontFeatureSettings = "tnum",
                                        color = Color.White.copy(alpha = 0.90f),
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Scrollable filter controls body (fits comfortably without scroll on standard 1080p TV)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TvSearchSegmentedDockBar(
                                prefixLabel = "TYPE",
                                options = typeOptions,
                                hazeState = null,
                                moodColor = moodColor,
                                isAmoled = isAmoled,
                                reduceMotion = reduceMotion,
                                focusFallbackKey = "search:dialog:type:all",
                                onOptionFocused = {},
                                firstOptionFocusRequester = firstOptionFocusRequester
                            )

                            TvSearchSegmentedDockBar(
                                prefixLabel = "SORT",
                                options = sortOptions,
                                hazeState = null,
                                moodColor = moodColor,
                                isAmoled = isAmoled,
                                reduceMotion = reduceMotion,
                                focusFallbackKey = "search:dialog:sort:best_match",
                                onOptionFocused = {}
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text(
                                    text = "RELEASE ERA",
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.11.em,
                                        color = Color.White.copy(alpha = 0.58f),
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TV_SEARCH_YEAR_CHIPS.forEach { yearOption ->
                                        val isYearSelected = if (yearOption == "Any year") {
                                            selectedYear.isNullOrBlank() || selectedYear == "Any year"
                                        } else {
                                            selectedYear == yearOption
                                        }
                                        val normalizedTag = yearOption.lowercase().replace(' ', '_')
                                        TvSearchFilterChip(
                                            label = yearOption,
                                            isSelected = isYearSelected,
                                            reduceMotion = reduceMotion,
                                            focusKey = null,
                                            testTag = "tv_search_year_$normalizedTag",
                                            onFocusChange = {},
                                            onClick = { onSetYearFilter(yearOption) }
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text(
                                    text = "GENRE",
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.11.em,
                                        color = Color.White.copy(alpha = 0.58f),
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TV_SEARCH_GENRE_CHIPS.forEach { genreOption ->
                                        val isGenreSelected = if (genreOption == "All genres") {
                                            selectedGenre.isNullOrBlank() || selectedGenre == "All genres"
                                        } else {
                                            selectedGenre.equals(genreOption, ignoreCase = true)
                                        }
                                        val normalizedTag = genreOption.lowercase().replace(' ', '_')
                                        TvSearchFilterChip(
                                            label = genreOption,
                                            isSelected = isGenreSelected,
                                            reduceMotion = reduceMotion,
                                            focusKey = null,
                                            testTag = "tv_search_genre_$normalizedTag",
                                            onFocusChange = {},
                                            onClick = { onSetGenreFilter(genreOption) }
                                        )
                                    }
                                }
                            }
                        }

                        // Footer hairline + Reset All & Done controls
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
                            if (activeConfigCount > 0) {
                                TvHeroGlassPillButton(
                                    glassModifier = resetGlass,
                                    reduceMotion = reduceMotion,
                                    onClickLabel = "Reset all filters",
                                    onClick = onClearFilters,
                                    focusedScale = 1.06f,
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("tv_search_dialog_reset")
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
                                            ),
                                            maxLines = 1,
                                            softWrap = false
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
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            TvHeroGlassPillButton(
                                glassModifier = doneGlass,
                                reduceMotion = reduceMotion,
                                onClickLabel = "Done filtering",
                                onClick = dismissAnimated,
                                focusedScale = 1.06f,
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("tv_search_dialog_done")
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
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
