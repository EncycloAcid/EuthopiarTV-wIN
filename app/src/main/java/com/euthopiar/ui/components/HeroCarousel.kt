package com.euthopiar.ui.components

import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import com.euthopiar.ui.theme.Accent
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.euthopiar.ui.icons.LucideIcons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.hazeSource
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.bitmapConfig
import coil3.request.transformations
import coil3.size.Precision
import com.euthopiar.R
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.data.local.PlaybackHistoryEntity
import com.euthopiar.ui.details.PlaybackActionState
import com.euthopiar.ui.details.PlaybackTargetHelper
import com.euthopiar.ui.navigation.LocalTvRailFocusRequester
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.Background
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.HudEnterEasing
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalHeroMoodState
import com.euthopiar.ui.theme.LocalLowEndDevice
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.theme.rememberReduceMotion
import com.euthopiar.ui.theme.Motion
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.pressable
import com.euthopiar.ui.theme.rememberWindowDimensions
import com.euthopiar.ui.theme.tvUnevenHeroFeather
import com.euthopiar.ui.util.TrimTransparentTransformation
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val HERO_BACKGROUND_PARALLAX = 0.06f
private const val TV_HERO_BACKGROUND_PARALLAX = 0.01f
private const val HERO_BACKGROUND_BASE_SCALE = 1.08f
private const val TV_HERO_BACKGROUND_BASE_SCALE = 1.02f
private const val HERO_CONTENT_PARALLAX = 0.18f
private const val HERO_SWIPE_THRESHOLD_FRACTION = 0.16f
private const val HERO_SWIPE_VELOCITY_THRESHOLD = 300f
private const val AUTO_ADVANCE_DURATION_MS = 10000L

/**
 * Flagship Cinematic Hero Carousel Overhaul matching Part 1 - Part 7 design specifications.
 *
 * Global Visual Language:
 * - Bold, minimal, modern, cinematic atmosphere.
 * - Deep artwork field with top safe legibility scrim & multi-stop bottom melt to near-black background.
 * - Soft color haze blob behind lower hero subtly derived from the slide's dominant color tone.
 * - Studio ClearLogo with text fallback in 28-30sp medium wide tracking.
 * - Wrapping row of small glass chips (24px tall, 8px radius, 11sp, 6px gaps, outline icons, no colors).
 * - White primary pill button (48px tall, weight 1f, 15sp medium dark text, dark play icon).
 * - Glass secondary pill button (48px tall, 20px padding, outline info icon, 14sp regular text).
 * - Thin 2px progress bar (white 18% track, white 90% fill, 11sp muted minutes-left label).
 * - Centered thin 2px pagination segments (28px active with auto-advance fill, 16px inactive).
 * - 60fps hardware-accelerated stagger motion on slide transitions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeroCarousel(
    items: List<MediaItem>,
    onPlayClick: (MediaItem, PlaybackHistoryEntity?) -> Unit,
    onDetailsClick: (MediaItem) -> Unit,
    onBookmarkClick: (MediaItem) -> Unit,
    playbackMap: Map<String, PlaybackHistoryEntity> = emptyMap(),
    bookmarkedIds: Set<String> = emptySet(),
    modifier: Modifier = Modifier,
    pagerState: PagerState = rememberPagerState(
        initialPage = if (items.size > 1) (1000 / 2) * items.size else 0,
        pageCount = { if (items.size > 1) items.size * 1000 else items.size.coerceAtLeast(1) }
    ),
    isOffScreen: Boolean = false,
    isOverlayActive: Boolean = false,
    isFeedScrolling: () -> Boolean = { false },
    playFocusRequester: androidx.compose.ui.focus.FocusRequester? = null,
    categoryOptions: List<String> = emptyList(),
    selectedCategoryIndex: Int = 0,
    onCategorySelected: ((Int) -> Unit)? = null,
    categoryEntryFocusRequester: androidx.compose.ui.focus.FocusRequester = remember { androidx.compose.ui.focus.FocusRequester() },
    categoryRightEdgeFocusRequester: androidx.compose.ui.focus.FocusRequester? = null,
    stretchPx: () -> Float = { 0f },
    scrollOffsetPx: () -> Float = { 0f },
) {
    if (items.isEmpty()) return

    val configuration = LocalConfiguration.current
    val reduceMotion = rememberReduceMotion()
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val windowDimensions = rememberWindowDimensions()
    val isTV = windowDimensions.isTV
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isLargeScreen = windowDimensions.isTablet || isTV

    // Responsive carousel height: adapts between portrait phone, landscape phone, tablets, and 10-foot TV
    val carouselHeight = when {
        isTV -> (configuration.screenHeightDp * 0.86f).coerceIn(430f, 940f).dp
        isLandscape && isLargeScreen -> (configuration.screenHeightDp * 0.65f).coerceIn(400f, 600f).dp
        isLandscape -> (configuration.screenHeightDp * 0.85f).coerceIn(280f, 380f).dp
        else -> (configuration.screenHeightDp * 0.60f + 40f).coerceIn(480f, 600f).dp
    }
    val contentBottomPadding = when {
        isTV -> 28.dp
        isLandscape && !isLargeScreen -> Dimens.spacing12
        else -> Dimens.spacing24
    }
    val heroWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val maxStretchPx = with(density) { 180.dp.toPx() }

    val heroHazeState = remember { HazeState() }
    val isLowEndDevice = LocalLowEndDevice.current
    val isHeroHazeEnabled = com.euthopiar.ui.navigation.NavChrome.useLiveBlur &&
        !isLowEndDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val effectiveHeroHazeState = if (isHeroHazeEnabled) heroHazeState else null
    var hasFocus by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Auto-advance progress timer for active pagination segment fill
    val autoAdvanceProgress = remember { Animatable(0f) }
    var isUserTouching by remember { mutableStateOf(false) }
    var lastPage by remember { mutableStateOf(pagerState.currentPage) }
    var lastDpadInteractionMs by remember { mutableLongStateOf(0L) }
    val isRailFocused = com.euthopiar.ui.navigation.LocalTvRailFocused.current.value

    val navigateSlide: (Int) -> Unit = remember(pagerState, coroutineScope, items.size) {
        { delta ->
            if (items.size > 1) {
                val targetPage = (pagerState.currentPage + delta).coerceIn(0, pagerState.pageCount - 1)
                coroutineScope.launch {
                    autoAdvanceProgress.snapTo(0f)
                    pagerState.animateScrollToPage(
                        targetPage,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
            }
        }
    }

    // Auto-advance loop: 10s vsync-synced; pauses indefinitely while focused on Hero controls or TV Rail
    LaunchedEffect(
        items.size,
        reduceMotion,
        hasFocus,
        isOffScreen,
        isOverlayActive,
        isRailFocused,
        lastDpadInteractionMs,
        pagerState.currentPage,
        isUserTouching,
        isTV
    ) {
        if (pagerState.currentPage != lastPage) {
            lastPage = pagerState.currentPage
            autoAdvanceProgress.snapTo(0f)
        }
        val shouldPauseForFocus = hasFocus || isRailFocused
        if (!reduceMotion && items.size > 1 && !isOffScreen && !isOverlayActive && !isUserTouching && !shouldPauseForFocus) {
            if (isTV && lastDpadInteractionMs > 0L) {
                val elapsed = android.os.SystemClock.uptimeMillis() - lastDpadInteractionMs
                val remainingCooldown = 3500L - elapsed
                if (remainingCooldown > 0L) {
                    kotlinx.coroutines.delay(remainingCooldown)
                }
            }
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    snapshotFlow { pagerState.isScrollInProgress || isFeedScrolling() }.first { !it }
                    if (pagerState.currentPage != lastPage || autoAdvanceProgress.value >= 0.999f) {
                        lastPage = pagerState.currentPage
                        autoAdvanceProgress.snapTo(0f)
                    }
                    val remainingFraction = (1f - autoAdvanceProgress.value).coerceIn(0f, 1f)
                    val remainingDuration = (AUTO_ADVANCE_DURATION_MS * remainingFraction).roundToInt().coerceAtLeast(1)

                    autoAdvanceProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = remainingDuration,
                            easing = LinearEasing
                        )
                    )

                    snapshotFlow {
                        pagerState.isScrollInProgress || isFeedScrolling() || shouldPauseForFocus || isUserTouching || isOverlayActive
                    }.first { !it }

                    if (!shouldPauseForFocus && !isOffScreen && !isOverlayActive && !isUserTouching) {
                        val nextPage = if (pagerState.currentPage + 1 < pagerState.pageCount) {
                            pagerState.currentPage + 1
                        } else {
                            (pagerState.pageCount / (2 * items.size)) * items.size
                        }
                        try {
                            pagerState.animateScrollToPage(
                                nextPage,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                            )
                        } finally {
                            if (abs(pagerState.currentPageOffsetFraction) > 0.001f) {
                                withContext(NonCancellable) {
                                    val settleTarget = (pagerState.currentPage + pagerState.currentPageOffsetFraction.roundToInt())
                                        .coerceIn(0, pagerState.pageCount - 1)
                                    pagerState.scrollToPage(settleTarget)
                                }
                            }
                        }
                        lastPage = pagerState.currentPage
                        autoAdvanceProgress.snapTo(0f)
                    }
                }
            }
        }
    }

    // Snap to virtual middle page on initial setup for bidirectional infinity
    LaunchedEffect(items.size) {
        if (items.size > 1 && pagerState.currentPage == 0 && pagerState.pageCount > items.size) {
            val middlePage = (pagerState.pageCount / (2 * items.size)) * items.size
            pagerState.scrollToPage(middlePage)
        }
    }

    // Multi-plane visible layer calculation
    val currentVirtualPage = pagerState.currentPage
    val visiblePages = listOf(
        currentVirtualPage,
        currentVirtualPage - 1,
        currentVirtualPage + 1,
    ).distinct()
        .mapNotNull { page ->
            if (page !in 0 until pagerState.pageCount) return@mapNotNull null
            val pageOffset = heroPageOffset(pagerState, page)
            val visibility = (1f - abs(pageOffset)).coerceIn(0f, 1f)
            if (visibility <= 0f) {
                null
            } else {
                val actualIndex = if (items.isNotEmpty()) {
                    ((page % items.size) + items.size) % items.size
                } else 0
                HeroPageLayer(
                    page = page,
                    itemIndex = actualIndex,
                    visibility = visibility,
                    offset = pageOffset,
                )
            }
        }
        .sortedBy(HeroPageLayer::page)

    val currentActualIndex = if (items.isNotEmpty()) {
        ((currentVirtualPage % items.size) + items.size) % items.size
    } else 0
    val currentSlideItem = items.getOrNull(currentActualIndex)

    // Soft color haze derived from current slide's identity via genuine poster swatch extraction
    val targetHazeColor = if (currentSlideItem != null) {
        rememberPosterTint(
            itemId = currentSlideItem.id,
            imageUrl = currentSlideItem.backdropUrl ?: currentSlideItem.posterUrl,
            fallbackColor = Color(0xFF2A2859)
        )
    } else Color(0xFF2A2859)
    val heroMoodState = LocalHeroMoodState.current
    LaunchedEffect(targetHazeColor) {
        heroMoodState.targetColor = targetHazeColor
    }
    val animatedHazeColor by animateColorAsState(
        targetValue = targetHazeColor,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 280, easing = Motion.EmphasizedDecelerateEasing),
        label = "heroSlideHazeColor"
    )

    val isAmoled = LocalAmoledMode.current
    val baseBg = if (isAmoled) Color.Black else Background

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heroStretchHeight(carouselHeight, stretchPx)
            .then(if (!isTV) Modifier.background(baseBg) else Modifier)
            .heroPagerGesture(
                pagerState = pagerState,
                itemCount = items.size,
                coroutineScope = coroutineScope,
                onUserTouchChange = { isUserTouching = it },
            )
            .clipToBounds()
            .onPreviewKeyEvent { event ->
                if (isTV && event.type == KeyEventType.KeyDown) {
                    lastDpadInteractionMs = android.os.SystemClock.uptimeMillis()
                }
                false
            }
            .onFocusChanged { hasFocus = it.hasFocus }
    ) {
        // Keep Compose's Pager layout measurements fully active in the background
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.001f },
        ) {
            Box(modifier = Modifier.fillMaxSize())
        }

        // ==========================================
        // Plane 1: Backdrop Artwork Field & Contrast Scrims
        // ==========================================
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isHeroHazeEnabled && !isOffScreen) {
                        Modifier.hazeSource(state = heroHazeState)
                    } else {
                        Modifier
                    }
                )
        ) {
            if (isTV) {
                val tvCanvasBase = GlassDefaults.resolveAmbientTvCanvasBase(
                    isAmoled = isAmoled,
                    moodColor = animatedHazeColor
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .tvUnevenHeroFeather(
                            heroMoodColor = animatedHazeColor,
                            baseBg = tvCanvasBase,
                            isAmoled = isAmoled
                        )
                ) {
                    visiblePages.forEach { layer ->
                        key(layer.page) {
                            val item = items[layer.itemIndex]
                            val isCurrentItem = layer.page == currentVirtualPage

                            HeroBackdropLayer(
                                layer = layer,
                                item = item,
                                heroWidthPx = heroWidthPx,
                                isCurrentItem = isCurrentItem,
                                reduceMotion = reduceMotion,
                                animatedHazeColor = animatedHazeColor,
                                scrollOffsetPx = scrollOffsetPx
                            )
                        }
                    }
                }
            } else {
                visiblePages.forEach { layer ->
                    key(layer.page) {
                        val item = items[layer.itemIndex]
                        val isCurrentItem = layer.page == currentVirtualPage

                        HeroBackdropLayer(
                            layer = layer,
                            item = item,
                            heroWidthPx = heroWidthPx,
                            isCurrentItem = isCurrentItem,
                            reduceMotion = reduceMotion,
                            animatedHazeColor = animatedHazeColor,
                            scrollOffsetPx = scrollOffsetPx
                        )
                    }
                }
                HeroScrimsOverlay(
                    baseBg = baseBg,
                    animatedHazeColor = animatedHazeColor,
                    isAmoled = isAmoled,
                    carouselHeight = carouselHeight,
                    isTV = isTV
                )
            }
        }

        // ==========================================
        // Planes 2 & 3: Floating HUD (Logo, Chips, Synopsis, Actions, Progress, Pagination)
        // ==========================================
        Box(
            modifier = Modifier
                .fillMaxSize()
                .heroStretchContentCompress(stretchPx, maxStretchPx)
        ) {
            if (isTV) {
                val showCategoryBar = categoryOptions.size > 1 && onCategorySelected != null
                val fallbackPlayRequester = remember { FocusRequester() }
                val resolvedPlayRequester = playFocusRequester ?: fallbackPlayRequester
                val categoryFocusRequester = remember { FocusRequester() }

                CompositionLocalProvider(
                    LocalTvFocusRowScope provides TvFocusRowScope(
                        rowKey = "hero:controls",
                        lazyItemKey = "hero_carousel"
                    )
                ) {

                visiblePages.forEach { layer ->
                    key(layer.page) {
                        val item = items[layer.itemIndex]
                        val isCurrentItem = layer.page == currentVirtualPage

                        TvHeroSlideMetadataOverlay(
                            layer = layer,
                            item = item,
                            isCurrentItem = isCurrentItem,
                            playbackHistory = playbackMap[item.id],
                            heroHazeState = effectiveHeroHazeState,
                            heroWidthPx = heroWidthPx,
                            scrollOffsetPx = scrollOffsetPx,
                            contentBottomPadding = contentBottomPadding,
                            startMargin = windowDimensions.startContentMargin,
                            endMargin = maxOf(windowDimensions.horizontalMargin, Dimens.TvOverscanPadding),
                            reduceMotion = reduceMotion
                        )
                    }
                }

                if (showCategoryBar) {
                    HeroCategoryBar(
                        options = categoryOptions,
                        selectedIndex = selectedCategoryIndex,
                        onSelected = onCategorySelected!!,
                        hazeState = effectiveHeroHazeState,
                        isTopNotch = true,
                        entryFocusRequester = categoryEntryFocusRequester,
                        downFocusRequester = resolvedPlayRequester,
                        rightEdgeFocusRequester = categoryRightEdgeFocusRequester,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .graphicsLayer {
                                val scrollY = scrollOffsetPx().coerceAtLeast(0f)
                                if (scrollY > 0.5f) {
                                    alpha = (1f - (scrollY / 200.dp.toPx())).coerceIn(0f, 1f)
                                    translationY = -scrollY * 0.35f
                                }
                            }
                    )
                }

                // Persistent focus-safe interactive bar kept outside key(layer.page) so slide transitions never drop focus
                if (currentSlideItem != null) {
                    TvHeroBottomControlBar(
                        item = currentSlideItem,
                        playbackHistory = playbackMap[currentSlideItem.id],
                        isBookmarked = bookmarkedIds.contains(currentSlideItem.id),
                        itemsCount = items.size,
                        currentVirtualPage = currentVirtualPage,
                        progressProvider = { autoAdvanceProgress.value },
                        currentPageOffsetFractionProvider = { pagerState.currentPageOffsetFraction },
                        reduceMotion = reduceMotion,
                        heroHazeState = effectiveHeroHazeState,
                        scrollOffsetPx = scrollOffsetPx,
                        contentBottomPadding = contentBottomPadding,
                        startMargin = windowDimensions.startContentMargin,
                        endMargin = maxOf(windowDimensions.horizontalMargin, Dimens.TvOverscanPadding),
                        playFocusRequester = resolvedPlayRequester,
                        categoryFocusRequester = if (showCategoryBar) categoryEntryFocusRequester else null,
                        onPlayClick = { onPlayClick(currentSlideItem, playbackMap[currentSlideItem.id]) },
                        onDetailsClick = { onDetailsClick(currentSlideItem) },
                        onBookmarkClick = { onBookmarkClick(currentSlideItem) },
                        onPrevSlide = { navigateSlide(-1) },
                        onNextSlide = { navigateSlide(1) }
                    )
                }
                }
            } else {
                visiblePages.forEach { layer ->
                    key(layer.page) {
                        val item = items[layer.itemIndex]
                        val isInteractive = layer.visibility >= 0.7f
                        val isCurrentItem = layer.page == currentVirtualPage

                        HeroHudContent(
                            layer = layer,
                            item = item,
                            isInteractive = isInteractive,
                            isCurrentItem = isCurrentItem,
                            playbackHistory = playbackMap[item.id],
                            isBookmarked = bookmarkedIds.contains(item.id),
                            itemsCount = items.size,
                            heroHazeState = effectiveHeroHazeState,
                            heroWidthPx = heroWidthPx,
                            scrollOffsetPx = scrollOffsetPx,
                            contentBottomPadding = contentBottomPadding,
                            playFocusRequester = playFocusRequester,
                            reduceMotion = reduceMotion,
                            onPlayClick = onPlayClick,
                            onDetailsClick = onDetailsClick,
                            onBookmarkClick = onBookmarkClick
                        )
                    }
                }

                // ==========================================
                // Plane 4: Centered Unified Pagination Bar (Phone/Tablet)
                // ==========================================
                if (items.size > 1) {
                    HeroPagination(
                        itemsCount = items.size,
                        currentVirtualPage = currentVirtualPage,
                        progressProvider = { autoAdvanceProgress.value },
                        reduceMotion = reduceMotion,
                        currentPageOffsetFractionProvider = { pagerState.currentPageOffsetFraction },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = contentBottomPadding)
                    )
                }
            }
        }
    }
}

/**
 * Floating HUD Content block for a carousel slide with staggered element entrance.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BoxScope.HeroHudContent(
    layer: HeroPageLayer,
    item: MediaItem,
    isInteractive: Boolean,
    isCurrentItem: Boolean,
    playbackHistory: PlaybackHistoryEntity?,
    isBookmarked: Boolean,
    itemsCount: Int,
    heroHazeState: HazeState?,
    heroWidthPx: Float,
    scrollOffsetPx: () -> Float,
    contentBottomPadding: androidx.compose.ui.unit.Dp,
    playFocusRequester: androidx.compose.ui.focus.FocusRequester?,
    reduceMotion: Boolean,
    onPlayClick: (MediaItem, PlaybackHistoryEntity?) -> Unit,
    onDetailsClick: (MediaItem) -> Unit,
    onBookmarkClick: (MediaItem) -> Unit
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val tenDpPx = with(density) { 10.dp.toPx() }

    val absOffset = abs(layer.offset)
    val enterFraction = (1f - absOffset).coerceIn(0f, 1f)
    // Outgoing elements fade out quickly (~150ms equivalent in transition)
    val outgoingAlpha = (1f - absOffset * 2.5f).coerceIn(0f, 1f)

    // Stagger calculations for incoming elements: logo -> chips (+40ms) -> actions (+80ms) -> progress (+120ms)
    val logoStagger = if (reduceMotion) enterFraction else ((enterFraction - 0.15f) / 0.65f).coerceIn(0f, 1f)
    val logoAlpha = if (isCurrentItem) outgoingAlpha.coerceAtLeast(logoStagger) else logoStagger
    val logoRise = if (reduceMotion) 0f else (1f - logoStagger) * tenDpPx

    val chipsStagger = if (reduceMotion) enterFraction else ((enterFraction - 0.25f) / 0.65f).coerceIn(0f, 1f)
    val chipsAlpha = if (isCurrentItem) outgoingAlpha.coerceAtLeast(chipsStagger) else chipsStagger
    val chipsRise = if (reduceMotion) 0f else (1f - chipsStagger) * tenDpPx

    val actionsStagger = if (reduceMotion) enterFraction else ((enterFraction - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val actionsAlpha = if (isCurrentItem) outgoingAlpha.coerceAtLeast(actionsStagger) else actionsStagger
    val actionsRise = if (reduceMotion) 0f else (1f - actionsStagger) * tenDpPx

    val progressStagger = if (reduceMotion) enterFraction else ((enterFraction - 0.45f) / 0.55f).coerceIn(0f, 1f)
    val progressAlpha = if (isCurrentItem) outgoingAlpha.coerceAtLeast(progressStagger) else progressStagger
    val progressRise = if (reduceMotion) 0f else (1f - progressStagger) * tenDpPx

    val actionState = remember(item.id, playbackHistory) {
        PlaybackTargetHelper.resolveActionState(playbackHistory, item.type)
    }

    val windowDimensions = com.euthopiar.ui.theme.rememberWindowDimensions()

    // Clearance above centered pagination: 20dp gap + 2dp segment height
    val hudBottomPadding = if (itemsCount > 1) contentBottomPadding + 22.dp else contentBottomPadding

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomStart)
            .padding(
                start = if (windowDimensions.isPhone) 16.dp else windowDimensions.startContentMargin,
                end = windowDimensions.horizontalMargin
            )
            .padding(bottom = hudBottomPadding)
            .graphicsLayer {
                val scrollExitAlpha = (1f - (scrollOffsetPx() / 320.dp.toPx())).coerceIn(0f, 1f)
                alpha = scrollExitAlpha
                translationX = -layer.offset * heroWidthPx * HERO_CONTENT_PARALLAX
            },
        horizontalAlignment = Alignment.Start
    ) {
        // 1. Studio ClearLogo (or Text Fallback, max 70% screen width)
        var isLogoError by remember(item.logoUrl) { mutableStateOf(false) }
        val maxLogoWidth = (configuration.screenWidthDp * 0.70f).dp
        Box(
            modifier = Modifier
                .graphicsLayer {
                    alpha = logoAlpha
                    translationY = logoRise
                }
                .padding(bottom = 12.dp)
        ) {
            if (!item.logoUrl.isNullOrBlank() && !isLogoError) {
                val context = LocalContext.current
                val logoRequest = remember(context, item.logoUrl) {
                    ImageRequest.Builder(context)
                        .data(item.logoUrl)
                        .size(640, 180)
                        .precision(Precision.INEXACT)
                        .bitmapConfig(Bitmap.Config.ARGB_8888)
                        .transformations(TrimTransparentTransformation.Default)
                        .build()
                }
                AsyncImage(
                    model = logoRequest,
                    contentDescription = item.title,
                    modifier = Modifier
                        .heightIn(min = 40.dp, max = 64.dp)
                        .widthIn(max = maxLogoWidth),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    onError = { isLogoError = true }
                )
            } else {
                Text(
                    text = item.title.uppercase(),
                    style = AppTypography.displayHero.copy(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 28.sp,
                        letterSpacing = (-0.01).em
                    ),
                    color = Color.White,
                    maxLines = 2,
                    modifier = Modifier.semantics {
                        contentDescription = item.title
                    }
                )
            }
        }

        // 2. Metadata Chips (wrapping row of small glass chips, missing fields hidden)
        Box(
            modifier = Modifier
                .graphicsLayer {
                    alpha = chipsAlpha
                    translationY = chipsRise
                }
                .padding(bottom = 16.dp)
        ) {
            HeroMetadataChips(
                year = item.year,
                type = item.type,
                quality = item.quality,
                contentRating = item.contentRating,
                imdbRating = item.rating,
                rottenTomatoesRating = item.rottenTomatoesRating,
                hazeState = heroHazeState
            )
        }

        // 3. Action Row: White Primary Pill (flexes) + Glass Details Pill (hugs)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = actionsAlpha
                    translationY = actionsRise
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Primary Button: Solid White Pill filling remaining width (48px tall, 15sp medium dark text, play icon)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(ShapeFull)
                    .background(Color.White)
                    .pressable(
                        scaleDown = 0.96f,
                        pressedAlpha = 0.92f,
                        onClickLabel = "${actionState.label}, ${item.title}",
                        enabled = isInteractive,
                        onClick = { if (isInteractive) onPlayClick(item, playbackHistory) }
                    )
                    .then(
                        if (isInteractive && isCurrentItem && playFocusRequester != null) {
                            Modifier.focusRequester(playFocusRequester)
                        } else Modifier
                    )
                    .tvFocusable(shape = ShapeFull)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Play,
                        contentDescription = null,
                        tint = Color(0xFF0B0B0F),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = actionState.label,
                        fontFamily = AppFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF0B0B0F),
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Secondary Buttons: Full-res Hero-Mood Frosted Optical Glass Pills
            val heroMoodColor = rememberHeroMoodGlassColor(label = "heroMobilePillMood")
            val secondaryPillGlass = rememberHeroFrostedGlassModifier(
                heroHazeState = heroHazeState,
                shape = ShapeFull,
                heroMoodColor = heroMoodColor,
                isPrimaryGlass = false
            )

            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .then(secondaryPillGlass)
                    .pressable(
                        scaleDown = 0.96f,
                        onClickLabel = "Details for ${item.title}",
                        enabled = isInteractive,
                        onClick = { if (isInteractive) onDetailsClick(item) }
                    )
                    .tvFocusable(shape = ShapeFull)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Info,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Details",
                        fontFamily = AppFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Watchlist Button: Frosted Glass Button matching Details
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .then(secondaryPillGlass)
                    .pressable(
                        scaleDown = 0.96f,
                        onClickLabel = if (isBookmarked) "Watchlist options for ${item.title}" else "Add ${item.title} to watchlist",
                        enabled = isInteractive,
                        onClick = { if (isInteractive) onBookmarkClick(item) }
                    )
                    .tvFocusable(shape = ShapeFull),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = isBookmarked,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(snap()) togetherWith fadeOut(snap())
                        } else {
                            (fadeIn(tween(150)) + scaleIn(initialScale = 0.92f, animationSpec = EuthopiarMotionTokens.SpringMicro))
                                .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.92f))
                        }
                    },
                    label = "heroWatchlistTransition"
                ) { bookmarked ->
                    Icon(
                        imageVector = if (bookmarked) LucideIcons.Check else LucideIcons.Add,
                        contentDescription = if (bookmarked) "In watchlist" else "Add to watchlist",
                        tint = if (bookmarked) Accent else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 4. Progress Row Slot: Thin 2px Progress Bar + Muted Minutes Left (only for Resume items)
        // Fixed slot height ensures zero vertical jump when swiping between titles with/without progress (Part 5)
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (actionState is PlaybackActionState.Resume) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = progressAlpha
                            translationY = progressRise
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                    ) {
                        val clampedProgress = actionState.progress.coerceIn(0f, 1f)
                        if (clampedProgress > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(clampedProgress)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(Color.White.copy(alpha = 0.90f))
                            )
                        }
                    }
                    Text(
                        text = "${actionState.minutesLeft} min left",
                        fontFamily = AppFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White.copy(alpha = 0.75f),
                        style = androidx.compose.ui.text.TextStyle(
                            shadow = androidx.compose.ui.graphics.Shadow(
                                color = Color.Black.copy(alpha = 0.40f),
                                offset = Offset(0f, 1f),
                                blurRadius = 4f
                            )
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Shared high-clarity (`0.75x`) Hero-mood optical glass surface for Hero action pills,
 * eliminating half-resolution blur blockiness and default Haze grain noise while preserving 60fps.
 */
@Composable
internal fun rememberHeroFrostedGlassModifier(
    heroHazeState: HazeState?,
    shape: androidx.compose.ui.graphics.Shape,
    heroMoodColor: Color,
    isPrimaryGlass: Boolean = false
): Modifier {
    if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
        val desktopShape = com.euthopiar.ui.theme.LauncherStyle.ControlShape
        return remember(isPrimaryGlass) {
            if (isPrimaryGlass) {
                Modifier
                    .clip(desktopShape)
                    .background(com.euthopiar.ui.theme.LauncherStyle.PrimaryFill, desktopShape)
            } else {
                Modifier
                    .clip(desktopShape)
                    .background(com.euthopiar.ui.theme.LauncherStyle.SurfaceButtonSecondary, desktopShape)
                    .border(1.dp, com.euthopiar.ui.theme.LauncherStyle.BorderControl, desktopShape)
            }
        }
    }
    val isAmoled = LocalAmoledMode.current
    return remember(heroHazeState, shape, heroMoodColor, isPrimaryGlass, isAmoled) {
        Modifier.heroMoodGlassSurface(
            shape = shape,
            moodColor = heroMoodColor,
            isAmoled = isAmoled,
            hazeState = heroHazeState,
            blurRadius = 24.dp,
            borderWidth = if (isPrimaryGlass) 0.9.dp else 0.85.dp,
            topLightAlpha = if (isPrimaryGlass) 0.19f else 0.14f,
            catchlightAlpha = if (isPrimaryGlass) 0.54f else 0.44f,
            anchorAlpha = if (isPrimaryGlass) 0.24f else 0.30f,
            liftAlpha = if (isPrimaryGlass) 0.14f else 0.09f,
            inputScale = HazeInputScale.Fixed(0.35f)
        )
    }
}

/**
 * Non-focusable visual HUD overlay per carousel slide on 10-foot TV:
 * Studio ClearLogo -> Metadata Glass Chips -> 2-line Synopsis -> Resume Progress Bar.
 * Rendered per virtual page while the interactive button row remains mounted persistently below it.
 */
@Composable
private fun BoxScope.TvHeroSlideMetadataOverlay(
    layer: HeroPageLayer,
    item: MediaItem,
    isCurrentItem: Boolean,
    playbackHistory: PlaybackHistoryEntity?,
    heroHazeState: HazeState?,
    heroWidthPx: Float,
    scrollOffsetPx: () -> Float,
    contentBottomPadding: androidx.compose.ui.unit.Dp,
    startMargin: androidx.compose.ui.unit.Dp,
    endMargin: androidx.compose.ui.unit.Dp,
    reduceMotion: Boolean
) {
    val density = LocalDensity.current
    val tenDpPx = with(density) { 10.dp.toPx() }

    val absOffset = abs(layer.offset)
    val enterFraction = (1f - absOffset).coerceIn(0f, 1f)
    val outgoingAlpha = (1f - absOffset * 2.5f).coerceIn(0f, 1f)

    val logoStagger = if (reduceMotion) enterFraction else ((enterFraction - 0.15f) / 0.65f).coerceIn(0f, 1f)
    val logoAlpha = if (isCurrentItem) outgoingAlpha.coerceAtLeast(logoStagger) else logoStagger
    val logoRise = if (reduceMotion) 0f else (1f - logoStagger) * tenDpPx

    val chipsStagger = if (reduceMotion) enterFraction else ((enterFraction - 0.25f) / 0.65f).coerceIn(0f, 1f)
    val chipsAlpha = if (isCurrentItem) outgoingAlpha.coerceAtLeast(chipsStagger) else chipsStagger
    val chipsRise = if (reduceMotion) 0f else (1f - chipsStagger) * tenDpPx

    val synopsisStagger = if (reduceMotion) enterFraction else ((enterFraction - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val synopsisAlpha = if (isCurrentItem) outgoingAlpha.coerceAtLeast(synopsisStagger) else synopsisStagger
    val synopsisRise = if (reduceMotion) 0f else (1f - synopsisStagger) * tenDpPx

    val actionState = remember(item.id, playbackHistory) {
        PlaybackTargetHelper.resolveActionState(playbackHistory, item.type)
    }

    val synopsisText = remember(item.id, item.description, item.genres) {
        item.description?.takeIf { it.isNotBlank() }
            ?: item.genres.take(3).joinToString(", ")
    }

    // Reserve exact vertical space for persistent 52.dp bottom control bar + 16.dp breathing gap
    val overlayBottomPadding = contentBottomPadding + 68.dp

    Column(
        modifier = Modifier
            .widthIn(max = 520.dp)
            .align(Alignment.BottomStart)
            .padding(start = startMargin, end = endMargin, bottom = overlayBottomPadding)
            .graphicsLayer {
                val scrollExitAlpha = (1f - (scrollOffsetPx() / 320.dp.toPx())).coerceIn(0f, 1f)
                alpha = scrollExitAlpha
                translationX = -layer.offset * heroWidthPx * HERO_CONTENT_PARALLAX
            },
        horizontalAlignment = Alignment.Start
    ) {
        // 1. 10-foot Studio ClearLogo (or bold uppercase fallback)
        var isLogoError by remember(item.logoUrl) { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .graphicsLayer {
                    alpha = logoAlpha
                    translationY = logoRise
                }
                .padding(bottom = 14.dp)
        ) {
            if (!item.logoUrl.isNullOrBlank() && !isLogoError) {
                val context = LocalContext.current
                val logoRequest = remember(context, item.logoUrl) {
                    ImageRequest.Builder(context)
                        .data(item.logoUrl)
                        .size(640, 180)
                        .precision(Precision.INEXACT)
                        .bitmapConfig(Bitmap.Config.ARGB_8888)
                        .transformations(TrimTransparentTransformation.Default)
                        .build()
                }
                AsyncImage(
                    model = logoRequest,
                    contentDescription = item.title,
                    modifier = Modifier
                        .heightIn(min = 54.dp, max = 88.dp)
                        .widthIn(max = 380.dp),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    onError = { isLogoError = true }
                )
            } else {
                Text(
                    text = item.title.uppercase(),
                    style = AppTypography.displayHero.copy(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 38.sp,
                        lineHeight = 42.sp,
                        letterSpacing = (-0.01).em
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics {
                        contentDescription = item.title
                    }
                )
            }
        }

        // 2. 10-foot Frosted Metadata Chips
        Box(
            modifier = Modifier
                .graphicsLayer {
                    alpha = chipsAlpha
                    translationY = chipsRise
                }
                .padding(bottom = 12.dp)
        ) {
            HeroMetadataChips(
                year = item.year,
                type = item.type,
                quality = item.quality,
                contentRating = item.contentRating,
                imdbRating = item.rating,
                rottenTomatoesRating = item.rottenTomatoesRating,
                hazeState = heroHazeState
            )
        }

        // 3. Concise 2-Line Editorial Synopsis (or genre line fallback)
        if (synopsisText.isNotBlank()) {
            Text(
                text = synopsisText,
                fontFamily = AppFontFamily,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal,
                color = Color.White.copy(alpha = 0.80f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = androidx.compose.ui.text.TextStyle(
                    shadow = androidx.compose.ui.graphics.Shadow(
                        color = Color.Black.copy(alpha = 0.50f),
                        offset = Offset(0f, 1f),
                        blurRadius = 6f
                    )
                ),
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .graphicsLayer {
                        alpha = synopsisAlpha
                        translationY = synopsisRise
                    }
            )
        }

        // 4. Compact Resume Progress Bar directly above action buttons (when resuming)
        if (actionState is PlaybackActionState.Resume) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = synopsisAlpha
                        translationY = synopsisRise
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    val clampedProgress = actionState.progress.coerceIn(0f, 1f)
                    if (clampedProgress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(clampedProgress)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(Accent)
                        )
                    }
                }
                Text(
                    text = "${actionState.minutesLeft} min left",
                    fontFamily = AppFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 1,
                    softWrap = false,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}

/**
 * Persistent single-instance interactive TV Hero Bottom Control Bar.
 * Mounted OUTSIDE visiblePages/key(layer.page) so slide transitions NEVER dispose focused buttons.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun BoxScope.TvHeroBottomControlBar(
    item: MediaItem,
    playbackHistory: PlaybackHistoryEntity?,
    isBookmarked: Boolean,
    itemsCount: Int,
    currentVirtualPage: Int,
    progressProvider: () -> Float,
    currentPageOffsetFractionProvider: () -> Float,
    reduceMotion: Boolean,
    heroHazeState: HazeState?,
    scrollOffsetPx: () -> Float,
    contentBottomPadding: androidx.compose.ui.unit.Dp,
    startMargin: androidx.compose.ui.unit.Dp,
    endMargin: androidx.compose.ui.unit.Dp,
    playFocusRequester: FocusRequester?,
    categoryFocusRequester: FocusRequester? = null,
    onPlayClick: () -> Unit,
    onDetailsClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onPrevSlide: () -> Unit,
    onNextSlide: () -> Unit
) {
    val actionState = remember(item.id, playbackHistory) {
        PlaybackTargetHelper.resolveActionState(playbackHistory, item.type)
    }

    val fallbackPlayRequester = remember { FocusRequester() }
    val resolvedPlayRequester = playFocusRequester ?: fallbackPlayRequester
    val detailsFocusRequester = remember { FocusRequester() }
    val watchlistFocusRequester = remember { FocusRequester() }
    val prevSlideFocusRequester = remember { FocusRequester() }
    val nextSlideFocusRequester = remember { FocusRequester() }

    // Desktop (top navigation bar): streaming-style squared buttons, a solid white Play and a
    // translucent grey "More Info", instead of the TV's frosted glass pills.
    val desktopHeroButtons = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val heroButtonShape = if (desktopHeroButtons) RoundedCornerShape(6.dp) else ShapeFull
    val heroMoodColor = rememberHeroMoodGlassColor(label = "tvHeroActionPillMood")
    val frostedPrimary = rememberHeroFrostedGlassModifier(
        heroHazeState = heroHazeState,
        shape = ShapeFull,
        heroMoodColor = heroMoodColor,
        isPrimaryGlass = true
    )
    val frostedSecondary = rememberHeroFrostedGlassModifier(
        heroHazeState = heroHazeState,
        shape = ShapeFull,
        heroMoodColor = heroMoodColor,
        isPrimaryGlass = false
    )
    val primaryGlassModifier = if (desktopHeroButtons) {
        Modifier.clip(heroButtonShape).background(Color.White)
    } else frostedPrimary
    val detailsGlassModifier = if (desktopHeroButtons) {
        Modifier.clip(heroButtonShape).background(Color(0xB36D6D6E))
    } else frostedSecondary
    val glassModifier = frostedSecondary

    val reduceMotion = com.euthopiar.ui.theme.LocalReduceMotion.current
    val railFocusRequester = LocalTvRailFocusRequester.current
    val density = LocalDensity.current
    val fadeDistancePx = with(density) { 320.dp.toPx() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomStart)
            .padding(start = startMargin, end = endMargin, bottom = contentBottomPadding)
            .focusRestorer()
            .focusGroup()
            .graphicsLayer {
                alpha = (1f - (scrollOffsetPx() / fadeDistancePx)).coerceIn(0f, 1f)
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Cluster: Frosted glass action pills that expand & beam solid white on focus (zero outline rings)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Primary Button: Full-res crystal frosted optical glass -> solid white + dark ink + 1.07x scale on focus
            TvHeroGlassPillButton(
                glassModifier = primaryGlassModifier,
                reduceMotion = reduceMotion,
                focusedScale = 1.07f,
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 10.dp),
                focusKey = "hero:play",
                shape = heroButtonShape,
                solid = desktopHeroButtons,
                onClickLabel = "${actionState.label}, ${item.title}",
                onClick = onPlayClick,
                modifier = Modifier
                    .height(52.dp)
                    .widthIn(min = 148.dp)
                    .focusRequester(resolvedPlayRequester)
                    .focusProperties {
                        if (railFocusRequester != null) {
                            left = railFocusRequester
                        }
                        right = detailsFocusRequester
                        if (categoryFocusRequester != null) {
                            up = categoryFocusRequester
                        }
                    }
            ) { contentTint, _ ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Play,
                        contentDescription = null,
                        tint = contentTint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AnimatedContent(
                        targetState = actionState.label,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(snap()) togetherWith fadeOut(snap())
                            } else {
                                fadeIn(tween(150)).togetherWith(fadeOut(tween(120)))
                            }
                        },
                        label = "tvHeroPlayLabel"
                    ) { label ->
                        Text(
                            text = label,
                            fontFamily = AppFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = contentTint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Secondary Button: Frosted Optical Glass Details Pill -> solid white + dark ink on focus
            TvHeroGlassPillButton(
                glassModifier = detailsGlassModifier,
                reduceMotion = reduceMotion,
                focusedScale = 1.07f,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                focusKey = "hero:details",
                shape = heroButtonShape,
                onClickLabel = "Details for ${item.title}",
                onClick = onDetailsClick,
                modifier = Modifier
                    .height(52.dp)
                    .focusRequester(detailsFocusRequester)
                    .focusProperties {
                        left = resolvedPlayRequester
                        right = watchlistFocusRequester
                        if (categoryFocusRequester != null) {
                            up = categoryFocusRequester
                        }
                    }
            ) { contentTint, _ ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Info,
                        contentDescription = null,
                        tint = contentTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (desktopHeroButtons) "More Info" else "Details",
                        fontFamily = AppFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = contentTint,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Watchlist Toggle Button: Circular Frosted Glass Button -> solid white + dark ink on focus
            TvHeroGlassPillButton(
                glassModifier = glassModifier,
                reduceMotion = reduceMotion,
                focusedScale = 1.07f,
                focusKey = "hero:watchlist",
                onClickLabel = if (isBookmarked) "Watchlist options for ${item.title}" else "Add ${item.title} to watchlist",
                onClick = onBookmarkClick,
                modifier = Modifier
                    .size(52.dp)
                    .focusRequester(watchlistFocusRequester)
                    .focusProperties {
                        left = detailsFocusRequester
                        if (itemsCount > 1) {
                            right = prevSlideFocusRequester
                        }
                        if (categoryFocusRequester != null) {
                            up = categoryFocusRequester
                        }
                    }
            ) { contentTint, focusProgress ->
                AnimatedContent(
                    targetState = isBookmarked,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(snap()) togetherWith fadeOut(snap())
                        } else {
                            (fadeIn(tween(150)) + scaleIn(initialScale = 0.92f, animationSpec = EuthopiarMotionTokens.SpringMicro))
                                .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.92f))
                        }
                    },
                    label = "tvHeroWatchlistTransition"
                ) { bookmarked ->
                    Icon(
                        imageVector = if (bookmarked) LucideIcons.Check else LucideIcons.Add,
                        contentDescription = if (bookmarked) "In watchlist" else "Add to watchlist",
                        tint = if (bookmarked && focusProgress < 0.5f) Accent else contentTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Right Cluster: Pagination Segments + Frosted Glass Slide Switcher (< / >)
        if (itemsCount > 1) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeroPagination(
                    itemsCount = itemsCount,
                    currentVirtualPage = currentVirtualPage,
                    progressProvider = progressProvider,
                    reduceMotion = reduceMotion,
                    currentPageOffsetFractionProvider = currentPageOffsetFractionProvider,
                    isTV = true
                )

                Spacer(modifier = Modifier.width(2.dp))

                // Previous Slide Button
                TvHeroGlassPillButton(
                    glassModifier = glassModifier,
                    reduceMotion = reduceMotion,
                    focusedScale = 1.08f,
                    focusKey = "hero:prev",
                    onClickLabel = "Previous featured title",
                    onClick = onPrevSlide,
                    modifier = Modifier
                        .size(Dimens.minTouchTarget)
                        .focusRequester(prevSlideFocusRequester)
                        .focusProperties {
                            left = watchlistFocusRequester
                            right = nextSlideFocusRequester
                            if (categoryFocusRequester != null) {
                                up = categoryFocusRequester
                            }
                        }
                ) { contentTint, _ ->
                    Icon(
                        imageVector = LucideIcons.ChevronLeft,
                        contentDescription = "Previous slide",
                        tint = contentTint,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Next Slide Button (center press or D-pad Right advances while keeping focus locked here)
                TvHeroGlassPillButton(
                    glassModifier = glassModifier,
                    reduceMotion = reduceMotion,
                    focusedScale = 1.08f,
                    focusKey = "hero:next",
                    onClickLabel = "Next featured title",
                    onClick = onNextSlide,
                    modifier = Modifier
                        .size(Dimens.minTouchTarget)
                        .focusRequester(nextSlideFocusRequester)
                        .focusProperties {
                            left = prevSlideFocusRequester
                            if (categoryFocusRequester != null) {
                                up = categoryFocusRequester
                            }
                        }
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight) {
                                onNextSlide()
                                true
                            } else {
                                false
                            }
                        }
                ) { contentTint, _ ->
                    Icon(
                        imageVector = LucideIcons.ChevronRight,
                        contentDescription = "Next slide",
                        tint = contentTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun TvHeroGlassPillButton(
    glassModifier: Modifier,
    reduceMotion: Boolean,
    onClickLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    focusedScale: Float = 1.07f,
    focusKey: String? = null,
    focusFallbackKey: String? = "hero:controls",
    onFocusChange: ((Boolean) -> Unit)? = null,
    shape: androidx.compose.ui.graphics.Shape = ShapeFull,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    /** Always a white button with dark ink (desktop Play), rather than glass that turns white on focus. */
    solid: Boolean = false,
    content: @Composable BoxScope.(contentTint: Color, focusProgress: Float) -> Unit
) {
    if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
        val interaction = remember { MutableInteractionSource() }
        val hovered by interaction.collectIsHoveredAsState()
        var isFocused by remember { mutableStateOf(false) }
        val active = (hovered || isFocused) && enabled
        val desktopShape = com.euthopiar.ui.theme.LauncherStyle.ControlShape
        val bgColor = when {
            solid -> if (active) com.euthopiar.ui.theme.LauncherStyle.PrimaryFillHover else com.euthopiar.ui.theme.LauncherStyle.PrimaryFill
            active -> com.euthopiar.ui.theme.LauncherStyle.SurfaceHover
            else -> com.euthopiar.ui.theme.LauncherStyle.SurfaceButtonSecondary
        }
        val borderColor = when {
            solid -> Color.Transparent
            active -> com.euthopiar.ui.theme.LauncherStyle.BorderActive
            else -> com.euthopiar.ui.theme.LauncherStyle.BorderControl
        }
        val contentTint = if (solid) com.euthopiar.ui.theme.LauncherStyle.PrimaryInk else Color.White
        Box(
            modifier = modifier
                .clip(desktopShape)
                .background(bgColor, desktopShape)
                .border(1.dp, borderColor, desktopShape)
                .hoverable(interaction, enabled = enabled)
                .tvClickable(
                    shape = desktopShape,
                    enabled = enabled,
                    focusedScale = 1f,
                    pressScale = 0.985f,
                    focusedBorderWidth = 0.dp,
                    focusedElevation = 0.dp,
                    focusKey = focusKey,
                    focusFallbackKey = focusFallbackKey,
                    onFocusChange = { focused ->
                        isFocused = focused
                        onFocusChange?.invoke(focused)
                    },
                    onClickLabel = onClickLabel,
                    onLongClick = onLongClick,
                    onClick = onClick
                )
                .padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            content(contentTint, if (active || solid) 1f else 0f)
        }
        return
    }
    var isFocused by remember { mutableStateOf(false) }
    val focusProgress by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(durationMillis = 115),
        label = "tvHeroGlassButtonFocusProgress"
    )
    val contentTint by animateColorAsState(
        targetValue = if (isFocused || solid) Color(0xFF0B0B0F) else Color.White,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(durationMillis = 115),
        label = "tvHeroGlassButtonTint"
    )

    Box(
        modifier = modifier
            .tvClickable(
                shape = shape,
                enabled = enabled,
                focusedScale = focusedScale,
                focusedBorderWidth = 0.dp,
                focusedElevation = 10.dp,
                focusKey = focusKey,
                focusFallbackKey = focusFallbackKey,
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange?.invoke(focused)
                },
                onClickLabel = onClickLabel,
                onLongClick = onLongClick,
                onClick = onClick
            )
            .then(glassModifier)
            .background(Color.White.copy(alpha = focusProgress))
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        content(contentTint, focusProgress)
    }
}

/**
 * Centered carousel pagination segments matching Part 3 & Part 7 specifications:
 * - 2px tall on mobile (3px on 10-foot TV), fully rounded.
 * - Active segment is 28px and 90% white (fills left-to-right over auto-advance).
 * - Inactive segments are 16px and 35% white.
 * - 5px gap.
 * - Smooth 250ms ease-out width and alpha transitions.
 * - Compact sliding window for >8 slides.
 * - Accurate 1-based accessibility descriptions ("Slide X of Y").
 * - Zero layout re-measure passes: widths and fills are rendered on GPU Canvas via drawRoundRect.
 */
@Composable
private fun HeroPagination(
    itemsCount: Int,
    currentVirtualPage: Int,
    progressProvider: () -> Float,
    reduceMotion: Boolean,
    currentPageOffsetFractionProvider: () -> Float = { 0f },
    isTV: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (itemsCount <= 1) return

    val activeIndex = if (itemsCount > 0) {
        ((currentVirtualPage % itemsCount) + itemsCount) % itemsCount
    } else 0

    val density = LocalDensity.current
    val segmentHeightDp = if (isTV) 3.dp else 2.dp
    val gapPx = with(density) { 5.dp.toPx() }
    val heightPx = with(density) { segmentHeightDp.toPx() }
    val selectedWidthPx = with(density) { 28.dp.toPx() }
    val unselectedSizePx = with(density) { 16.dp.toPx() }
    val cornerRadius = CornerRadius(heightPx / 2f, heightPx / 2f)

    if (itemsCount <= 8) {
        val dotWidths = remember(itemsCount) { FloatArray(itemsCount) }
        val dotAlphas = remember(itemsCount) { FloatArray(itemsCount) }
        val containerSizeModifier = if (isTV) {
            Modifier.width(((itemsCount - 1) * 21 + 28 + 8).dp)
        } else {
            Modifier.fillMaxWidth()
        }
        val canvasWidthModifier = if (isTV) Modifier.fillMaxWidth() else Modifier.fillMaxWidth()
        Box(
            modifier = modifier
                .then(containerSizeModifier)
                .height(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = canvasWidthModifier
                    .height(segmentHeightDp)
                    .semantics {
                        contentDescription = "Slide ${activeIndex + 1} of $itemsCount"
                    }
            ) {
                val offsetFraction = currentPageOffsetFractionProvider().coerceIn(-1f, 1f)
                val continuousPage = ((activeIndex.toFloat() + offsetFraction) % itemsCount + itemsCount) % itemsCount
                var totalWidthPx = (itemsCount - 1) * gapPx

                for (index in 0 until itemsCount) {
                    val rawDiff = kotlin.math.abs(index.toFloat() - continuousPage)
                    val dist = minOf(rawDiff, itemsCount.toFloat() - rawDiff)
                    val sel = (1f - dist).coerceIn(0f, 1f)
                    val dotWidthPx = unselectedSizePx + (selectedWidthPx - unselectedSizePx) * sel
                    val dotAlpha = 0.22f + (0.90f - 0.22f) * sel
                    dotWidths[index] = dotWidthPx
                    dotAlphas[index] = dotAlpha
                    totalWidthPx += dotWidthPx
                }

                var startX = (size.width - totalWidthPx) / 2f

                for (index in 0 until itemsCount) {
                    val segWidthPx = dotWidths[index]
                    val dotAlpha = dotAlphas[index]
                    val isActive = index == activeIndex

                    // Background segment pill
                    drawRoundRect(
                        color = Color.White.copy(alpha = if (isActive) 0.35f else dotAlpha.coerceAtMost(0.35f)),
                        topLeft = Offset(startX, 0f),
                        size = Size(segWidthPx, heightPx),
                        cornerRadius = cornerRadius
                    )

                    if (isActive) {
                        val fraction = if (!reduceMotion) progressProvider().coerceIn(0f, 1f) else 1f
                        if (fraction > 0f) {
                            drawRoundRect(
                                color = Color.White.copy(alpha = dotAlpha),
                                topLeft = Offset(startX, 0f),
                                size = Size(segWidthPx * fraction, heightPx),
                                cornerRadius = cornerRadius
                            )
                        }
                    }

                    startX += segWidthPx + gapPx
                }
            }
        }
    } else {
        // Compact sliding window for >8 slides
        val maxVisible = 7
        val windowStart = (activeIndex - maxVisible / 2).coerceIn(0, itemsCount - maxVisible)

        val slotData = (0 until maxVisible).map { slot ->
            val slideIndex = windowStart + slot
            val isActive = slideIndex == activeIndex
            val isEdge = (slot == 0 && windowStart > 0) || (slot == maxVisible - 1 && windowStart + maxVisible < itemsCount)
            val targetWidth = when {
                isActive -> 28.dp
                isEdge -> 8.dp
                else -> 16.dp
            }
            val targetAlpha = if (isActive) 0.90f else 0.35f
            val animWidth by animateDpAsState(
                targetValue = targetWidth,
                animationSpec = if (reduceMotion) snap() else tween(durationMillis = 250, easing = HudEnterEasing),
                label = "compactPaginationWidth_$slot"
            )
            val animAlpha by animateFloatAsState(
                targetValue = targetAlpha,
                animationSpec = if (reduceMotion) snap() else tween(durationMillis = 250, easing = HudEnterEasing),
                label = "compactPaginationAlpha_$slot"
            )
            Triple(animWidth, animAlpha, isActive)
        }

        val containerSizeModifier = if (isTV) {
            Modifier.width(156.dp)
        } else {
            Modifier.fillMaxWidth()
        }
        Box(
            modifier = modifier
                .then(containerSizeModifier)
                .height(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(segmentHeightDp)
                    .semantics {
                        contentDescription = "Slide ${activeIndex + 1} of $itemsCount"
                    }
            ) {
                val widthsPx = slotData.map { with(density) { it.first.toPx() } }
                val totalWidthPx = widthsPx.sum() + (maxVisible - 1) * gapPx
                var startX = (size.width - totalWidthPx) / 2f

                for (slot in 0 until maxVisible) {
                    val segWidthPx = widthsPx[slot]
                    val (_, alpha, isActive) = slotData[slot]

                    drawRoundRect(
                        color = Color.White.copy(alpha = if (isActive) 0.35f else alpha),
                        topLeft = Offset(startX, 0f),
                        size = Size(segWidthPx, heightPx),
                        cornerRadius = cornerRadius
                    )

                    if (isActive) {
                        val fraction = if (!reduceMotion) progressProvider().coerceIn(0f, 1f) else 1f
                        if (fraction > 0f) {
                            drawRoundRect(
                                color = Color.White.copy(alpha = alpha),
                                topLeft = Offset(startX, 0f),
                                size = Size(segWidthPx * fraction, heightPx),
                                cornerRadius = cornerRadius
                            )
                        }
                    }

                    startX += segWidthPx + gapPx
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.HeroScrimsOverlay(
    baseBg: Color,
    animatedHazeColor: Color,
    isAmoled: Boolean,
    carouselHeight: androidx.compose.ui.unit.Dp,
    isTV: Boolean = false
) {
    // 2. Multi-stop vertical melt scrim (Smootherstep 11 stops)
    // Sized to the full hero rectangle, extending 2dp past bottom edge to prevent fractional rounding seam
    val meltStops = remember(baseBg, animatedHazeColor, isAmoled) {
        calculateHeroMeltColorStops(
            baseBg = baseBg,
            dominantColor = animatedHazeColor,
            isAmoled = isAmoled
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = meltStops,
                        startY = 0f,
                        endY = size.height
                    ),
                    size = androidx.compose.ui.geometry.Size(size.width, size.height + 2.dp.toPx())
                )
            }
    )

    // 3. HUD Contrast Scrim: Runs from 48dp above top of logo down to hero bottom edge
    // Alpha rises over first 60% with smootherstep from 0 to 0.40, then holds at 0.40
    val hudScrimStops = remember(baseBg) {
        calculateHudScrimColorStops(baseBg)
    }
    val hudScrimHeight = if (isTV) {
        (carouselHeight * 0.54f).coerceAtLeast(250.dp)
    } else {
        (carouselHeight * 0.58f).coerceAtLeast(300.dp)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(hudScrimHeight)
            .align(Alignment.BottomCenter)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = hudScrimStops,
                        startY = 0f,
                        endY = size.height
                    ),
                    size = androidx.compose.ui.geometry.Size(size.width, size.height + 2.dp.toPx())
                )
            }
    )

    // 4. Side vignette for left-aligned editorial contrast (wider left-only legibility zone on 16:9 TV)
    val horizontalStops = remember(baseBg, isTV) {
        if (isTV) {
            arrayOf(
                0.0f to baseBg.copy(alpha = 0.88f),
                0.38f to baseBg.copy(alpha = 0.42f),
                0.68f to baseBg.copy(alpha = 0.00f),
            )
        } else {
            arrayOf(
                0.0f to baseBg.copy(alpha = 0.80f),
                0.45f to baseBg.copy(alpha = 0.30f),
                0.80f to baseBg.copy(alpha = 0.00f),
            )
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colorStops = horizontalStops
                )
            )
    )

    // 5. Top status bar and header protection scrim (mobile/tablet only; TV uses left rail so top artwork stays bright)
    if (!isTV) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.75f),
                        0.55f to Color.Black.copy(alpha = 0.35f),
                        1.0f to Color.Black.copy(alpha = 0.00f),
                    )
                )
        )
    }
}

@Composable
private fun HeroBackdropLayer(
    layer: HeroPageLayer,
    item: MediaItem,
    heroWidthPx: Float,
    isCurrentItem: Boolean,
    reduceMotion: Boolean,
    animatedHazeColor: Color,
    scrollOffsetPx: () -> Float,
) {
    val configuration = LocalConfiguration.current
    val windowDimensions = rememberWindowDimensions()
    val isTV = windowDimensions.isTV
    val isLandscapeOrLarge = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        windowDimensions.isTablet || isTV
    val isAmoled = LocalAmoledMode.current
    val screenBg = if (isTV) {
        GlassDefaults.resolveAmbientTvCanvasBase(isAmoled = isAmoled, moodColor = animatedHazeColor)
    } else if (isAmoled) {
        Color.Black
    } else {
        Background
    }

    val rawArtworkUrl = if (isLandscapeOrLarge) {
        item.backdropUrl ?: item.posterUrl
    } else {
        item.posterUrl ?: item.backdropUrl
    }

    val artworkUrl = remember(rawArtworkUrl, isLandscapeOrLarge) {
        if (rawArtworkUrl == null) null
        else if (isLandscapeOrLarge) {
            rawArtworkUrl.replace("/t/p/w500/", "/t/p/w1280/")
        } else {
            rawArtworkUrl.replace("/t/p/w500/", "/t/p/w780/")
        }
    }

    // Settling scale on slide change: settles from 104% (1.04f) down to 100% (1.00f)
    val settleScaleAnim = remember(layer.page) { Animatable(if (reduceMotion) 1.0f else 1.04f) }
    LaunchedEffect(layer.page, isCurrentItem, reduceMotion) {
        if (isCurrentItem && !reduceMotion) {
            settleScaleAnim.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 500, easing = LinearOutSlowInEasing)
            )
        }
    }

    // Ken Burns subtle cinematic zoom in: active on phones/tablets; settled after entrance on TV to avoid idle 60fps GPU work
    val kenBurnsScale = remember(layer.page) { Animatable(1.0f) }
    LaunchedEffect(layer.page, isCurrentItem, reduceMotion, isTV) {
        if (isCurrentItem && !reduceMotion && !isTV) {
            kenBurnsScale.animateTo(
                targetValue = 1.055f,
                animationSpec = tween(
                    durationMillis = 9600,
                    easing = LinearEasing
                )
            )
        }
    }

    var isImageError by remember(artworkUrl) { mutableStateOf(false) }

    if (artworkUrl == null || isImageError) {
        // Dark neutral block with soft glass icon tile when image is missing or fails to load (Part 5)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(screenBg)
                .graphicsLayer {
                    val scrollY = scrollOffsetPx().coerceAtLeast(0f)
                    alpha = layer.visibility
                    translationX = -layer.offset * heroWidthPx * HERO_BACKGROUND_PARALLAX
                    translationY = scrollY * 0.5f
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(HairlineWidth, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_type_movie_clapperboard),
                    contentDescription = item.title,
                    tint = Color.White.copy(alpha = 0.60f),
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    } else {
        val context = LocalContext.current
        val imageRequest = remember(artworkUrl, context, isLandscapeOrLarge) {
            ImageRequest.Builder(context)
                .data(artworkUrl)
                .size(
                    if (isLandscapeOrLarge) 1280 else 780,
                    if (isLandscapeOrLarge) 720 else 1170
                )
                .precision(Precision.INEXACT)
                .build()
        }

        AsyncImage(
            model = imageRequest,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            alignment = if (isTV || !isLandscapeOrLarge) Alignment.TopCenter else Alignment.Center,
            onError = { isImageError = true },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scrollY = scrollOffsetPx().coerceAtLeast(0f)
                    val parallaxFactor = if (isTV) TV_HERO_BACKGROUND_PARALLAX else HERO_BACKGROUND_PARALLAX
                    val baseScale = if (isTV) TV_HERO_BACKGROUND_BASE_SCALE else HERO_BACKGROUND_BASE_SCALE
                    alpha = layer.visibility
                    translationX = -layer.offset * heroWidthPx * parallaxFactor
                    // 0.5x Parallax drift: backdrop scrolls slower than the feed for true depth
                    translationY = scrollY * 0.5f
                    // Parallax zoom: anchor near top on TV so heads and top artwork stay unclipped
                    val scrollZoom = 1f + (scrollY * 0.0005f).coerceAtMost(0.12f)
                    val scale = baseScale * settleScaleAnim.value * kenBurnsScale.value * scrollZoom
                    transformOrigin = if (isTV) TransformOrigin(0.5f, 0.08f) else TransformOrigin.Center
                    scaleX = scale
                    scaleY = scale
                }
        )
    }
}

/**
 * Resolves soft atmospheric background haze color derived from item characteristics.
 */
private fun resolveSlideHazeColor(item: MediaItem): Color {
    val hash = (item.id.hashCode() and 0x7FFFFFFF) % 5
    return when (hash) {
        0 -> Color(0xFF2A2859) // Indigo
        1 -> Color(0xFF5A2542) // Rose
        2 -> Color(0xFF1A454D) // Teal
        3 -> Color(0xFF4A3820) // Muted warm
        else -> Color(0xFF3B2358) // Violet
    }
}

private data class HeroPageLayer(
    val page: Int,
    val itemIndex: Int,
    val visibility: Float,
    val offset: Float,
)

private fun heroPageOffset(
    pagerState: PagerState,
    page: Int,
): Float = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction

private fun Modifier.heroPagerGesture(
    pagerState: PagerState,
    itemCount: Int,
    coroutineScope: CoroutineScope,
    onUserTouchChange: (Boolean) -> Unit = {},
): Modifier {
    if (itemCount <= 1) return this

    return pointerInput(pagerState, itemCount) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            onUserTouchChange(true)
            val widthPx = size.width.toFloat().takeIf { it > 0f } ?: run {
                onUserTouchChange(false)
                return@awaitEachGesture
            }
            val velocityTracker = VelocityTracker().apply {
                addPosition(down.uptimeMillis, down.position)
            }
            val startPage = pagerState.currentPage
            var totalDx = 0f
            var totalDy = 0f
            var dragging = false

            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null) {
                    onUserTouchChange(false)
                    break
                }
                velocityTracker.addPosition(change.uptimeMillis, change.position)

                if (!change.pressed) {
                    onUserTouchChange(false)
                    if (dragging) {
                        val targetPage = resolveHeroTargetPage(
                            startPage = startPage,
                            pageCount = pagerState.pageCount,
                            totalDx = totalDx,
                            velocityX = velocityTracker.calculateVelocity().x,
                            widthPx = widthPx,
                        )
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(
                                targetPage,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    } else if (abs(pagerState.currentPageOffsetFraction) > 0.001f) {
                        // Settle cleanly if a quick tap or release interrupted an active animation
                        coroutineScope.launch {
                            val targetPage = (pagerState.currentPage + pagerState.currentPageOffsetFraction.roundToInt())
                                .coerceIn(0, pagerState.pageCount - 1)
                            pagerState.animateScrollToPage(
                                targetPage,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    }
                    break
                }

                val delta = change.position - change.previousPosition
                totalDx += delta.x
                totalDy += delta.y

                if (!dragging) {
                    val horizontalDrag =
                        abs(totalDx) > viewConfiguration.touchSlop && abs(totalDx) > abs(totalDy)
                    val verticalDrag =
                        abs(totalDy) > viewConfiguration.touchSlop && abs(totalDy) > abs(totalDx)

                    when {
                        verticalDrag -> {
                            while (true) {
                                val ev = awaitPointerEvent()
                                if (ev.changes.none { it.pressed }) break
                            }
                            onUserTouchChange(false)
                            if (abs(pagerState.currentPageOffsetFraction) > 0.001f) {
                                // If vertical drag interrupted an auto-shift in flight, settle cleanly with fluid spring
                                coroutineScope.launch {
                                    val targetPage = (pagerState.currentPage + pagerState.currentPageOffsetFraction.roundToInt())
                                        .coerceIn(0, pagerState.pageCount - 1)
                                    pagerState.animateScrollToPage(
                                        targetPage,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            }
                            break
                        }
                        horizontalDrag -> dragging = true
                        else -> continue
                    }
                }

                pagerState.dispatchRawDelta(-delta.x)
                change.consume()
            }
        }
    }
}

private fun resolveHeroTargetPage(
    startPage: Int,
    pageCount: Int,
    totalDx: Float,
    velocityX: Float,
    widthPx: Float,
): Int {
    // Kowalski momentum projection: project where finger momentum naturally settles
    val projectedDx = totalDx + (velocityX * 0.18f)
    val pageDelta = -(projectedDx / widthPx).roundToInt()
    val rawTarget = if (pageDelta != 0) {
        startPage + pageDelta
    } else if (abs(totalDx) > widthPx * HERO_SWIPE_THRESHOLD_FRACTION || abs(velocityX) > HERO_SWIPE_VELOCITY_THRESHOLD) {
        if (totalDx > 0f || velocityX > 0f) startPage - 1 else startPage + 1
    } else {
        startPage
    }
    return rawTarget.coerceIn(0, pageCount - 1)
}

/**
 * Calculates 11-stop smootherstep vertical melt scrim color stops:
 * - Curve: a(t) = 6t^5 - 15t^4 + 10t^3 starting at 30% of hero height, reaching 1.000 at 95%
 * - Zero RGB gray-fringe: uses exact baseBg RGB at 0 alpha instead of Color.Transparent
 * - LCD mode: drifts toward dominant muted color in middle (k(t) = 0.25 * 4t(1-t)) and returns to pure baseBg
 * - AMOLED mode: pure #000000 with 0 tint for 100% 0-nit OLED shutoff
 */
internal fun calculateHeroMeltColorStops(
    baseBg: Color,
    dominantColor: Color,
    isAmoled: Boolean
): Array<Pair<Float, Color>> {
    val tValues = floatArrayOf(0.0f, 0.1f, 0.2f, 0.3f, 0.4f, 0.5f, 0.6f, 0.7f, 0.8f, 0.9f, 1.0f)
    val fractions = floatArrayOf(0.300f, 0.365f, 0.430f, 0.495f, 0.560f, 0.625f, 0.690f, 0.755f, 0.820f, 0.885f, 0.950f)
    val alphas = floatArrayOf(0.000f, 0.009f, 0.058f, 0.163f, 0.317f, 0.500f, 0.683f, 0.837f, 0.942f, 0.991f, 1.000f)

    val stops = mutableListOf<Pair<Float, Color>>()
    val zeroAlphaBg = baseBg.copy(alpha = 0f)
    stops.add(0.0f to zeroAlphaBg)

    for (i in tValues.indices) {
        val t = tValues[i]
        val fraction = fractions[i]
        val alpha = alphas[i]

        val rgbColor = if (isAmoled) {
            baseBg
        } else {
            val k = (0.25f * 4f * t * (1f - t)).coerceIn(0f, 0.25f)
            androidx.compose.ui.graphics.lerp(baseBg, dominantColor, k)
        }
        stops.add(fraction to rgbColor.copy(alpha = alpha))
    }

    stops.add(1.0f to baseBg.copy(alpha = 1.0f))
    return stops.toTypedArray()
}

/**
 * Calculates HUD contrast scrim stops:
 * - Runs from 48dp above top of logo down to hero bottom edge
 * - Alpha rises over the first 60% of its height with smootherstep from 0 to 0.40, then holds at 0.40
 */
internal fun calculateHudScrimColorStops(
    baseBg: Color
): Array<Pair<Float, Color>> {
    val zeroAlphaBg = baseBg.copy(alpha = 0f)
    val maxHudAlpha = 0.40f

    return arrayOf(
        0.00f to zeroAlphaBg,
        0.12f to baseBg.copy(alpha = maxHudAlpha * 0.058f),
        0.24f to baseBg.copy(alpha = maxHudAlpha * 0.317f),
        0.36f to baseBg.copy(alpha = maxHudAlpha * 0.683f),
        0.48f to baseBg.copy(alpha = maxHudAlpha * 0.942f),
        0.60f to baseBg.copy(alpha = maxHudAlpha),
        1.00f to baseBg.copy(alpha = maxHudAlpha)
    )
}
