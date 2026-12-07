package com.euthopiar.ui.details

import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewResponder
import androidx.compose.foundation.relocation.bringIntoViewResponder
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.euthopiar.ui.components.desktopHorizontalDragScroll
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.request.bitmapConfig
import coil3.size.Precision
import com.euthopiar.core.model.AudioReleaseType
import com.euthopiar.core.model.CastMember
import com.euthopiar.core.model.EpisodeItem
import com.euthopiar.core.model.MediaDetail
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.core.util.TmdbBridge
import com.euthopiar.data.local.PlaybackHistoryEntity
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.data.preferences.SectionLabelStyle
import com.euthopiar.R
import com.euthopiar.ui.components.CardDimensions
import com.euthopiar.ui.components.LocalCardScaleMode
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.LocalTvContentFocusRoute
import com.euthopiar.ui.components.LocalTvFocusRowScope
import com.euthopiar.ui.components.SectionHeader
import com.euthopiar.ui.components.TV_CARD_GUTTER_HEIGHT
import com.euthopiar.ui.components.TvCardNotchTag
import com.euthopiar.ui.components.TvCardTopFlushNotchBadge
import com.euthopiar.ui.components.TvFocusRowScope
import com.euthopiar.ui.components.TvHeroGlassPillButton
import com.euthopiar.ui.components.TvHorizontalMediaCard
import com.euthopiar.ui.components.TvModalButtonRow
import com.euthopiar.ui.components.TvModalGlassContainer
import com.euthopiar.ui.components.TvModalPillButton
import com.euthopiar.ui.components.TvRouteFocusMemory
import com.euthopiar.ui.components.TvShowcaseCardFrame
import com.euthopiar.ui.components.buildBottomRoundedNotchPath
import com.euthopiar.ui.components.rememberHeroFrostedGlassModifier
import com.euthopiar.ui.components.rememberPosterTint
import com.euthopiar.ui.components.rememberTvGlassFocusColors
import com.euthopiar.ui.components.rememberTvHorizontalBringIntoViewSpec
import com.euthopiar.ui.components.tvCategoryDockGlassSurface
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.library.sanitizeTitle
import com.euthopiar.ui.theme.Accent
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.Background
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalHeroMoodState
import com.euthopiar.ui.theme.LocalLowEndDevice
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.RottenTomatoesFresh
import com.euthopiar.ui.theme.RottenTomatoesRotten
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.TextTertiary
import com.euthopiar.ui.theme.euthopiarAmbientTvCanvas
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.theme.rememberHeroMoodGlassColorState
import com.euthopiar.ui.theme.rememberWindowDimensions
import com.euthopiar.ui.theme.tvUnevenHeroFeather
import com.euthopiar.ui.util.TrimTransparentTransformation
import com.euthopiar.ui.util.UserError
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

internal const val TV_DETAILS_HERO_PLAY_KEY = "hero:play"
internal val TV_DETAILS_HORIZONTAL_MARGIN = Dimens.TvOverscanPadding

internal fun isDetailsHeroFocusKey(focusKey: String?): Boolean =
    focusKey == TV_DETAILS_HERO_PLAY_KEY || (focusKey?.startsWith("details:hero:") == true)

internal class TvFocusKeyHolder(var key: String? = null)

@Composable
internal fun rememberTvBottomRoundedNotchShape(bottomCornerRadius: Dp = 18.dp): Shape {
    val density = LocalDensity.current
    val cornerRadiusPx = with(density) { bottomCornerRadius.toPx() }
    return remember(cornerRadiusPx) {
        GenericShape { size, _ ->
            addPath(
                buildBottomRoundedNotchPath(
                    left = 0f,
                    top = 0f,
                    width = size.width,
                    height = size.height,
                    bottomCornerRadiusPx = cornerRadiusPx,
                    closedTop = true
                )
            )
        }
    }
}

internal fun formatTvChapterIndex(value: Int): String =
    if (value <= 0) "SP" else value.toString().padStart(2, '0')

@Composable
internal fun rememberTvSectionBringIntoViewModifier(
    topBreath: Dp = 20.dp,
    bottomBreath: Dp = 28.dp
): Modifier {
    val density = LocalDensity.current
    var sectionHeightPx by remember { mutableIntStateOf(0) }
    var sectionWidthPx by remember { mutableIntStateOf(0) }
    val topBreathPx = with(density) { topBreath.toPx() }
    val bottomBreathPx = with(density) { bottomBreath.toPx() }

    val responder = remember(topBreathPx, bottomBreathPx) {
        object : BringIntoViewResponder {
            override fun calculateRectForParent(localRect: Rect): Rect {
                if (sectionHeightPx <= 0 || sectionWidthPx <= 0) return localRect
                return Rect(
                    left = localRect.left.coerceIn(0f, sectionWidthPx.toFloat()),
                    top = -topBreathPx,
                    right = localRect.right.coerceIn(0f, sectionWidthPx.toFloat()),
                    bottom = sectionHeightPx.toFloat() + bottomBreathPx
                )
            }

            override suspend fun bringChildIntoView(localRect: () -> Rect?) {
                // LazyColumn parent BringIntoViewSpec aligns the section frame.
            }
        }
    }

    return Modifier
        .onSizeChanged {
            sectionWidthPx = it.width
            sectionHeightPx = it.height
        }
        .bringIntoViewResponder(responder)
}

internal fun tvDetailsBaseBackground(
    isAmoled: Boolean,
    moodColor: Color = Color(0xFF1E222E)
): Color = GlassDefaults.resolveAmbientTvCanvasBase(
    isAmoled = isAmoled,
    moodColor = moodColor
)

internal fun resolveDetailsLazyItemIndex(
    focusKey: String?,
    hasEpisodesSection: Boolean,
    hasCastSection: Boolean,
    hasRecommendationsSection: Boolean
): Int {
    if (focusKey == null) return 0
    var nextIndex = 1 // 0 is tv_hero_stage
    val episodesIndex = if (hasEpisodesSection) nextIndex++ else -1
    val castIndex = if (hasCastSection) nextIndex++ else -1
    val recIndex = if (hasRecommendationsSection) nextIndex else -1

    return when {
        isDetailsHeroFocusKey(focusKey) -> 0
        focusKey.startsWith("details:ep:") ||
            focusKey.startsWith("details:season:") ||
            focusKey.startsWith("details:audio:") ||
            focusKey.startsWith("details:chunk:") -> episodesIndex.takeIf { it >= 0 } ?: 0
        focusKey.startsWith("details:cast:") -> castIndex.takeIf { it >= 0 } ?: 0
        focusKey.startsWith("details:rec:") -> recIndex.takeIf { it >= 0 } ?: 0
        else -> 0
    }
}

internal fun watchlistPillLabel(status: String?): String = when (status) {
    "WATCHING" -> "Watching"
    "TO_BE_WATCHED" -> "Plan to Watch"
    "COMPLETED" -> "Completed"
    "ON_HOLD" -> "On Hold"
    "DROPPED" -> "Dropped"
    else -> "Watchlist"
}

internal fun audioReleaseTypeLabel(type: AudioReleaseType): String = when (type) {
    AudioReleaseType.SUB -> "Sub"
    AudioReleaseType.DUB -> "Dub"
    AudioReleaseType.DUAL_AUDIO -> "Dual Audio"
    AudioReleaseType.ORIGINAL -> "Original"
}

internal fun resolveTvEpisodeDisplayTitle(episode: EpisodeItem): String {
    val rawTitle = episode.title.trim()
    return if (
        rawTitle.matches(
            Regex("""^(?:Episode\s+)?${episode.episodeNumber}[:.\s\-]+.*""", RegexOption.IGNORE_CASE)
        )
    ) {
        rawTitle
    } else if (rawTitle.isBlank()) {
        "Episode ${episode.episodeNumber}"
    } else {
        rawTitle
    }
}

internal fun isEpisodeWatched(
    positionMs: Long,
    durationMs: Long,
    explicitWatched: Boolean = false
): Boolean = explicitWatched || (durationMs > 0L && positionMs.toFloat() / durationMs.toFloat() >= 0.90f)

internal fun isEpisodeWatched(playback: PlaybackHistoryEntity?): Boolean =
    playback != null && isEpisodeWatched(playback.currentPositionMs, playback.durationMs, playback.isCompleted)

internal fun resolveEpisodePlaybackFraction(
    playback: PlaybackHistoryEntity?
): Float {
    if (playback == null) return 0f
    if (playback.isCompleted) return 1f
    if (playback.durationMs <= 0L) return 0f
    return (playback.currentPositionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TvMediaDetailsView(
    detail: MediaDetail,
    isTv: Boolean,
    isLiveTv: Boolean,
    depth: Int,
    selectedSeason: Int,
    selectedAudioType: AudioReleaseType,
    isWatchlist: Boolean,
    watchlistStatus: String?,
    isInPlaylist: Boolean,
    targetEpisodeForPlay: EpisodeItem?,
    resumePlaybackForPlay: PlaybackHistoryEntity?,
    episodePlaybackMap: Map<Pair<Int, Int>, PlaybackHistoryEntity>,
    castMembers: List<CastMember>,
    displayedEpisodes: List<EpisodeItem>,
    totalEpisodesCount: Int,
    chunkCount: Int,
    selectedChunkIndex: Int,
    chunkSize: Int,
    canPlayAmbientTrailer: Boolean,
    isAmbientMuted: Boolean,
    isTrailerPlaybackActive: Boolean,
    hasTrailerFailed: Boolean,
    isAnyExternalOverlayOpen: Boolean,
    hazeState: HazeState,
    focusMemory: TvRouteFocusMemory = remember(detail.id, depth) { TvRouteFocusMemory() },
    focusRoute: String = remember(detail.id, depth) { "details:${detail.id}:$depth" },
    listState: LazyListState = rememberLazyListState(),
    onBack: () -> Unit,
    onCloseToRoot: (() -> Unit)?,
    onPlayPrimary: () -> Unit,
    onOpenTrailer: () -> Unit,
    onToggleAmbientMute: () -> Unit,
    onToggleAmbientEnabled: () -> Unit,
    onAmbientPlaybackActive: (Boolean) -> Unit,
    onAmbientPlaybackError: () -> Unit,
    onOpenWatchlist: () -> Unit,
    onOpenPlaylist: () -> Unit,
    onOpenSeasonSheet: () -> Unit,
    onSelectSeason: (Int) -> Unit,
    onSelectAudioType: (AudioReleaseType) -> Unit,
    onSelectChunk: (Int) -> Unit,
    onPlayEpisode: (EpisodeItem) -> Unit,
    onToggleEpisodeWatched: (EpisodeItem) -> Unit,
    onAddToPlaylistEpisode: (EpisodeItem) -> Unit,
    onNavigateToMedia: ((MediaItem) -> Unit)?,
    onAddToPlaylistMedia: ((MediaItem) -> Unit)?,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val windowInfo = LocalWindowInfo.current
    val isAmoled = LocalAmoledMode.current
    val reduceMotion = LocalReduceMotion.current

    val preferencesRepo = remember(context) { PreferencesRepository.getInstance(context) }
    val sectionLabelStyle by preferencesRepo.sectionLabelStyle.collectAsState(initial = SectionLabelStyle.AccentBar)

    val artworkUrl = detail.backdropUrl ?: detail.posterUrl
    val backdropTint = rememberPosterTint(
        itemId = "details_backdrop:${detail.id}:${artworkUrl ?: ""}",
        imageUrl = artworkUrl,
        fallbackColor = Color(0xFF1E222E)
    )
    val heroMoodColor = backdropTint
    val baseBg = tvDetailsBaseBackground(isAmoled, heroMoodColor)
    val heroMoodState = LocalHeroMoodState.current
    LaunchedEffect(backdropTint) {
        heroMoodState.targetColor = backdropTint
    }
    val ambientHazeState = hazeState
    val isLowEndDevice = LocalLowEndDevice.current
    val isDetailsHazeEnabled = com.euthopiar.ui.navigation.NavChrome.useLiveBlur &&
        !isLowEndDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val visibleCastMembers = remember(castMembers) { castMembers.take(10) }
    val availableSeasons = remember(detail.episodes) {
        detail.episodes.map { it.seasonNumber }.distinct().sorted()
    }
    val hasEpisodesSection = isTv && detail.episodes.isNotEmpty()
    val hasCastSection = visibleCastMembers.isNotEmpty()
    val hasRecommendationsSection = detail.recommendations.isNotEmpty()

    val detailsFocusMemory = focusMemory
    val detailsFocusRoute = focusRoute

    var showFullSynopsisDialog by remember(detailsFocusRoute) { mutableStateOf(false) }
    var quickActionsEpisode by remember(detailsFocusRoute) { mutableStateOf<EpisodeItem?>(null) }
    var spotlightCastMember by remember(detailsFocusRoute) { mutableStateOf<CastMember?>(null) }

    val isAnyLocalOverlayOpen = showFullSynopsisDialog ||
        quickActionsEpisode != null ||
        spotlightCastMember != null
    val isOverlayOpen = isAnyExternalOverlayOpen || isAnyLocalOverlayOpen
    val latestOverlayOpen by rememberUpdatedState(isOverlayOpen)

    val playButtonFocusRequester = remember { FocusRequester() }
    val lastFocusedDetailsKeyHolder = remember(detailsFocusRoute) { TvFocusKeyHolder() }
    var isHeroFocusActive by remember(detailsFocusRoute) { mutableStateOf(true) }
    val recordFocusedDetailsKey: (String) -> Unit = remember(detailsFocusRoute) {
        { focusKey ->
            lastFocusedDetailsKeyHolder.key = focusKey
            val inHero = isDetailsHeroFocusKey(focusKey)
            if (isHeroFocusActive != inHero) {
                isHeroFocusActive = inHero
            }
        }
    }
    var focusRestoreTrigger by remember(detailsFocusRoute) { mutableIntStateOf(0) }
    var prevOverlayOpen by remember(detailsFocusRoute) { mutableStateOf(false) }

    LaunchedEffect(detailsFocusMemory, detailsFocusRoute) {
        if (detailsFocusMemory.savedKeyForRoute(detailsFocusRoute) != null) return@LaunchedEffect
        for (attempt in 0 until 20) {
            withFrameNanos { }
            if (isOverlayOpen || detailsFocusMemory.savedKeyForRoute(detailsFocusRoute) != null) break
            val directRequested = try {
                playButtonFocusRequester.requestFocus()
                true
            } catch (_: Throwable) {
                false
            }
            if (directRequested) {
                recordFocusedDetailsKey(TV_DETAILS_HERO_PLAY_KEY)
                break
            }
        }
    }

    LaunchedEffect(isOverlayOpen) {
        if (prevOverlayOpen && !isOverlayOpen) {
            detailsFocusMemory.markPendingRestore(detailsFocusRoute)
            focusRestoreTrigger++
        }
        prevOverlayOpen = isOverlayOpen
    }

    DisposableEffect(lifecycleOwner, isOverlayOpen) {
        var wasPaused = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    wasPaused = true
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (wasPaused) {
                        wasPaused = false
                        if (!isOverlayOpen) {
                            detailsFocusMemory.markPendingRestore(detailsFocusRoute)
                            focusRestoreTrigger++
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(focusRestoreTrigger) {
        if (focusRestoreTrigger <= 0 || isOverlayOpen) return@LaunchedEffect
        val targetKey = detailsFocusMemory.savedKeyForRoute(detailsFocusRoute)
            ?: lastFocusedDetailsKeyHolder.key
            ?: TV_DETAILS_HERO_PLAY_KEY

        for (i in 0 until 45) {
            if (windowInfo.isWindowFocused) break
            withFrameNanos { }
        }
        if (!windowInfo.isWindowFocused || isOverlayOpen) return@LaunchedEffect
        withFrameNanos { }

        val targetItemIndex = resolveDetailsLazyItemIndex(
            focusKey = targetKey,
            hasEpisodesSection = hasEpisodesSection,
            hasCastSection = hasCastSection,
            hasRecommendationsSection = hasRecommendationsSection
        )
        val isVisible = listState.layoutInfo.visibleItemsInfo.any { it.index == targetItemIndex }
        if (!isVisible) {
            listState.scrollToItem(targetItemIndex)
            withFrameNanos { }
        }

        var restored = false
        for (attempt in 0 until 14) {
            if (detailsFocusMemory.tryRestoreExactForRoute(detailsFocusRoute)) {
                restored = true
                break
            }
            withFrameNanos { }
        }
        if (!restored && !detailsFocusMemory.restoreFallbackForRoute(detailsFocusRoute)) {
            try {
                playButtonFocusRequester.requestFocus()
            } catch (_: Throwable) {
            }
        }
        // Re-verify across compose frames after Dialog dismissal settles.
        repeat(3) { withFrameNanos { } }
        if (!latestOverlayOpen &&
            windowInfo.isWindowFocused &&
            !detailsFocusMemory.isRouteCurrentlyFocused(detailsFocusRoute)
        ) {
            val settled = detailsFocusMemory.tryRestoreExactForRoute(detailsFocusRoute) ||
                detailsFocusMemory.restoreFallbackForRoute(detailsFocusRoute)
            if (!settled) {
                try {
                    playButtonFocusRequester.requestFocus()
                } catch (_: Throwable) {
                }
            }
        }
    }

    val defaultBringIntoViewSpec = LocalBringIntoViewSpec.current
    val tvDetailsBringIntoViewSpec = remember(defaultBringIntoViewSpec) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(
                offset: Float,
                size: Float,
                containerSize: Float
            ): Float {
                val activeKey = lastFocusedDetailsKeyHolder.key ?: ""
                if (isDetailsHeroFocusKey(activeKey)) {
                    if (listState.firstVisibleItemIndex == 0 && offset >= 0f) {
                        return 0f
                    }
                    if (offset < 0f) {
                        return offset
                    }
                }
                if (size > 0f && containerSize > 0f) {
                    return if (size <= containerSize) {
                        // Frame full sections in the upper-comfort zone so Headers, Season Docks,
                        // Episode cards, and the next rail preview stay cleanly composed without cropping.
                        val comfortableTop = ((containerSize - size) * 0.24f)
                            .coerceIn(containerSize * 0.08f, containerSize * 0.14f)
                        when {
                            offset < containerSize * 0.055f -> offset - comfortableTop
                            offset + size > containerSize -> offset - comfortableTop
                            else -> 0f
                        }
                    } else {
                        if (offset < 0f || offset > containerSize * 0.10f) offset else 0f
                    }
                }
                return defaultBringIntoViewSpec.calculateScrollDistance(offset, size, containerSize)
            }
        }
    }

    val horizontalMargin = TV_DETAILS_HORIZONTAL_MARGIN
    val rowBringIntoViewSpec = rememberTvHorizontalBringIntoViewSpec(leadingClearance = horizontalMargin)
    val heroHeight = (configuration.screenHeightDp.dp * 0.77f).coerceIn(396.dp, 456.dp)
    val isHeroVisible by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex == 0 }
    }
    val shouldPlayAmbientNow = canPlayAmbientTrailer &&
        !isOverlayOpen &&
        isHeroFocusActive &&
        isHeroVisible

    val heroActionState = remember(resumePlaybackForPlay, detail.type, isLiveTv) {
        if (isLiveTv) PlaybackActionState.Play("Watch Live")
        else PlaybackTargetHelper.resolveActionState(resumePlaybackForPlay, detail.type)
    }
    val primaryPlayLabel = remember(heroActionState, targetEpisodeForPlay, isTv, isLiveTv) {
        if (isLiveTv) {
            "Watch Live"
        } else if (isTv && targetEpisodeForPlay != null && heroActionState is PlaybackActionState.Resume) {
            "Resume S${targetEpisodeForPlay.seasonNumber} · E${targetEpisodeForPlay.episodeNumber}"
        } else if (isTv && targetEpisodeForPlay != null && heroActionState is PlaybackActionState.Play) {
            if (targetEpisodeForPlay.seasonNumber == 1 && targetEpisodeForPlay.episodeNumber == 1) "Play S1 · E1"
            else "Play S${targetEpisodeForPlay.seasonNumber} · E${targetEpisodeForPlay.episodeNumber}"
        } else {
            heroActionState.label
        }
    }

    val qualityLabel = remember(detail.episodes, detail.title) {
        when {
            detail.episodes.any { it.title.contains("4K", ignoreCase = true) } ||
                detail.title.contains("4K", ignoreCase = true) -> "4K"
            detail.episodes.any { it.title.contains("HDR", ignoreCase = true) } ||
                detail.title.contains("HDR", ignoreCase = true) -> "HDR"
            detail.episodes.any { it.title.contains("1080", ignoreCase = true) } ||
                detail.title.contains("1080", ignoreCase = true) -> "1080p"
            else -> null
        }
    }

    CompositionLocalProvider(
        LocalTvContentFocusMemory provides detailsFocusMemory,
        LocalTvContentFocusRoute provides detailsFocusRoute,
        LocalBringIntoViewSpec provides tvDetailsBringIntoViewSpec
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .testTag("tv_media_details_screen")
        ) {
            // Full-screen Backdrop-Mood Ambient Canvas behind LazyColumn
            val tvAmbientMoodState = rememberHeroMoodGlassColorState(label = "tvDetailsCanvasMood")
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isDetailsHazeEnabled) Modifier.hazeSource(state = ambientHazeState)
                        else Modifier
                    )
                    .euthopiarAmbientTvCanvas(
                        isAmoled = isAmoled,
                        accentTintProvider = { tvAmbientMoodState.value }
                    )
            )

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = maxOf(56.dp, Dimens.TvOverscanPadding)),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("tv_details_lazy_column")
            ) {
                // 1. CINEMA HERO STAGE
                item(
                    key = "tv_hero_stage",
                    contentType = "tv_hero_stage"
                ) {
                    val heroOverlayHazeState = if (
                        isDetailsHazeEnabled &&
                        !listState.isScrollInProgress &&
                        listState.firstVisibleItemIndex == 0 &&
                        listState.firstVisibleItemScrollOffset == 0
                    ) {
                        ambientHazeState
                    } else {
                        null
                    }
                    val primaryGlass = rememberHeroFrostedGlassModifier(
                        heroHazeState = heroOverlayHazeState,
                        shape = ShapeFull,
                        heroMoodColor = heroMoodColor,
                        isPrimaryGlass = true
                    )
                    val pillGlass = rememberHeroFrostedGlassModifier(
                        heroHazeState = heroOverlayHazeState,
                        shape = ShapeFull,
                        heroMoodColor = heroMoodColor
                    )
                    val logoUrl = detail.logoUrl?.takeIf { it.isNotBlank() }
                    val heroBringIntoViewModifier = rememberTvSectionBringIntoViewModifier(
                        topBreath = 0.dp,
                        bottomBreath = 0.dp
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(heroHeight)
                            .then(heroBringIntoViewModifier)
                            .focusGroup()
                    ) {
                        // Layer 0 (Sibling behind Hero HUD): Vivid Cinema Backdrop + Ambient Trailer
                        // Feathered smoothly along an uneven asymmetric curve into the Hero mood canvas
                        Box(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .tvUnevenHeroFeather(
                                        heroMoodColor = heroMoodColor,
                                        baseBg = baseBg,
                                        isAmoled = isAmoled
                                    )
                            ) {
                                if (!artworkUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(artworkUrl)
                                            .size(1280, 720)
                                            .precision(Precision.INEXACT)
                                            .build(),
                                        contentDescription = detail.title,
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                if (!detail.trailerUrl.isNullOrBlank() && canPlayAmbientTrailer) {
                                    AmbientBackdropPlayer(
                                        trailerUrl = detail.trailerUrl!!,
                                        canPlay = shouldPlayAmbientNow,
                                        isMuted = isAmbientMuted,
                                        onPlaybackActive = onAmbientPlaybackActive,
                                        onPlaybackError = onAmbientPlaybackError,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        // Top-Center Cinema Metadata Notch (matching Home HeroCategoryBar glass notch + hairlines)
                        TvDetailsTopMetadataNotch(
                            detail = detail,
                            isTv = isTv,
                            seasonCount = availableSeasons.size,
                            moodColor = heroMoodColor,
                            isAmoled = isAmoled,
                            hazeState = heroOverlayHazeState,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .testTag("tv_details_top_metadata_notch")
                        )

                        // Bottom Cinema Anchor: Logo/Title, Metadata, Synopsis, Split Hero Action Deck
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(
                                    start = horizontalMargin,
                                    end = horizontalMargin,
                                    bottom = 26.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (isLiveTv) {
                                Box(
                                    modifier = Modifier
                                        .clip(ShapeFull)
                                        .background(Color(0xFFDC2626).copy(alpha = 0.22f))
                                        .border(HairlineWidth, Color(0xFFEF4444).copy(alpha = 0.45f), ShapeFull)
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "LIVE CHANNEL",
                                        style = TextStyle(
                                            fontFamily = AppFontFamily,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.08.em,
                                            fontFeatureSettings = "tnum",
                                            color = Color.White
                                        )
                                    )
                                }
                            }

                            if (logoUrl != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(logoUrl)
                                        .size(640, 180)
                                        .precision(Precision.INEXACT)
                                        .bitmapConfig(Bitmap.Config.ARGB_8888)
                                        .transformations(TrimTransparentTransformation.Default)
                                        .build(),
                                    contentDescription = detail.title,
                                    contentScale = ContentScale.Fit,
                                    alignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .heightIn(max = 78.dp)
                                        .widthIn(max = 400.dp)
                                )
                            } else {
                                Text(
                                    text = sanitizeTitle(detail.title),
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontSize = 40.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.8).sp,
                                        lineHeight = 44.sp,
                                        color = Color.White,
                                        shadow = if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) null else Shadow(
                                            color = Color.Black.copy(alpha = 0.72f),
                                            offset = Offset(0f, 3f),
                                            blurRadius = 14f
                                        )
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 620.dp)
                                )
                            }

                            TvHeroDotMetadataRow(
                                year = detail.year,
                                type = detail.type,
                                isLiveTv = isLiveTv,
                                isTv = isTv,
                                seasonCount = availableSeasons.size,
                                duration = detail.duration,
                                contentRating = detail.contentRating,
                                quality = qualityLabel,
                                imdbRating = detail.rating,
                                rottenTomatoesRating = detail.rottenTomatoesRating
                            )

                            val synopsisText = detail.synopsis?.trim().orEmpty()
                            if (synopsisText.isNotBlank()) {
                                Text(
                                    text = synopsisText,
                                    style = TextStyle(
                                        fontFamily = AppFontFamily,
                                        fontSize = 16.sp,
                                        lineHeight = 23.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = Color.White.copy(alpha = 0.88f),
                                        shadow = if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) null else Shadow(
                                            color = Color.Black.copy(alpha = 0.65f),
                                            offset = Offset(0f, 2f),
                                            blurRadius = 14f
                                        )
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 640.dp)
                                )
                            }

                            if (heroActionState is PlaybackActionState.Resume) {
                                val pct = (heroActionState.progress * 100f).toInt().coerceIn(1, 99)
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.widthIn(max = 320.dp)
                                ) {
                                    Text(
                                        text = if (heroActionState.minutesLeft > 0) {
                                            "${heroActionState.minutesLeft} min left  •  $pct% watched"
                                        } else {
                                            "$pct% watched"
                                        },
                                        style = TextStyle(
                                            fontFamily = AppFontFamily,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFeatureSettings = "tnum",
                                            color = Color.White.copy(alpha = 0.80f)
                                        )
                                    )
                                    LinearProgressIndicator(
                                        progress = { heroActionState.progress.coerceIn(0f, 1f) },
                                        color = if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) Color.White else Accent,
                                        trackColor = Color.White.copy(alpha = 0.22f),
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(ShapeFull)
                                    )
                                }
                            }

                            // Split Left / Right Cinema Action Deck (Primary actions Left <-> Utility icons Right)
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TvHeroGlassPillButton(
                                        glassModifier = primaryGlass,
                                        reduceMotion = reduceMotion,
                                        onClickLabel = primaryPlayLabel,
                                        onClick = onPlayPrimary,
                                        solid = com.euthopiar.ui.navigation.NavChrome.desktopChrome,
                                        onFocusChange = { focused ->
                                            if (focused) recordFocusedDetailsKey(TV_DETAILS_HERO_PLAY_KEY)
                                        },
                                        focusKey = TV_DETAILS_HERO_PLAY_KEY,
                                        focusFallbackKey = TV_DETAILS_HERO_PLAY_KEY,
                                        focusedScale = 1.07f,
                                        modifier = Modifier
                                            .focusRequester(playButtonFocusRequester)
                                            .testTag("tv_details_play_button")
                                    ) { contentTint, _ ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp)
                                        ) {
                                            Icon(
                                                imageVector = LucideIcons.Play,
                                                contentDescription = null,
                                                tint = contentTint,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = primaryPlayLabel,
                                                style = TextStyle(
                                                    fontFamily = AppFontFamily,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFeatureSettings = "tnum",
                                                    color = contentTint
                                                ),
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    if (!detail.trailerUrl.isNullOrBlank()) {
                                        TvHeroGlassPillButton(
                                            glassModifier = pillGlass,
                                            reduceMotion = reduceMotion,
                                            onClickLabel = "Play Trailer",
                                            onClick = onOpenTrailer,
                                            onFocusChange = { focused ->
                                                if (focused) recordFocusedDetailsKey("details:hero:trailer")
                                            },
                                            focusKey = "details:hero:trailer",
                                            focusFallbackKey = TV_DETAILS_HERO_PLAY_KEY,
                                            focusedScale = 1.07f,
                                            modifier = Modifier.testTag("tv_details_trailer_button")
                                        ) { contentTint, _ ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp)
                                            ) {
                                                Icon(
                                                    imageVector = LucideIcons.Movie,
                                                    contentDescription = null,
                                                    tint = contentTint,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Trailer",
                                                    style = TextStyle(
                                                        fontFamily = AppFontFamily,
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = contentTint
                                                    ),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    val wlLabel = watchlistPillLabel(watchlistStatus)
                                    TvHeroGlassPillButton(
                                        glassModifier = pillGlass,
                                        reduceMotion = reduceMotion,
                                        onClickLabel = if (isWatchlist) "Manage watchlist ($wlLabel)" else "Add to watchlist",
                                        onClick = onOpenWatchlist,
                                        onFocusChange = { focused ->
                                            if (focused) recordFocusedDetailsKey("details:hero:watchlist")
                                        },
                                        focusKey = "details:hero:watchlist",
                                        focusFallbackKey = TV_DETAILS_HERO_PLAY_KEY,
                                        focusedScale = 1.08f,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("tv_details_watchlist_button")
                                    ) { contentTint, focusProgress ->
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isWatchlist) LucideIcons.BookmarkFilled else LucideIcons.Bookmark,
                                                contentDescription = if (isWatchlist) "Manage watchlist ($wlLabel)" else "Add to watchlist",
                                                tint = if (isWatchlist && focusProgress < 0.5f) Accent else contentTint,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }

                                    TvHeroGlassPillButton(
                                        glassModifier = pillGlass,
                                        reduceMotion = reduceMotion,
                                        onClickLabel = if (isInPlaylist) "In Playlist" else "Add to playlist",
                                        onClick = onOpenPlaylist,
                                        onFocusChange = { focused ->
                                            if (focused) recordFocusedDetailsKey("details:hero:playlist")
                                        },
                                        focusKey = "details:hero:playlist",
                                        focusFallbackKey = TV_DETAILS_HERO_PLAY_KEY,
                                        focusedScale = 1.08f,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("tv_details_playlist_button")
                                    ) { contentTint, focusProgress ->
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isInPlaylist) {
                                                    LucideIcons.Check
                                                } else {
                                                    LucideIcons.PlaylistAdd
                                                },
                                                contentDescription = if (isInPlaylist) "In Playlist" else "Add to playlist",
                                                tint = if (isInPlaylist && focusProgress < 0.5f) Accent else contentTint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TvHeroGlassPillButton(
                                        glassModifier = pillGlass,
                                        reduceMotion = reduceMotion,
                                        onClickLabel = "Full synopsis and details",
                                        onClick = { showFullSynopsisDialog = true },
                                        onFocusChange = { focused ->
                                            if (focused) recordFocusedDetailsKey("details:hero:info")
                                        },
                                        focusKey = "details:hero:info",
                                        focusFallbackKey = TV_DETAILS_HERO_PLAY_KEY,
                                        focusedScale = 1.08f,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("tv_details_info_button")
                                    ) { contentTint, _ ->
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = LucideIcons.Info,
                                                contentDescription = "Full synopsis and details",
                                                tint = contentTint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    if (!detail.trailerUrl.isNullOrBlank() && !hasTrailerFailed) {
                                        val audioClickLabel = if (isAmbientMuted) {
                                            "Unmute ambient preview"
                                        } else {
                                            "Mute ambient preview"
                                        }
                                        TvHeroGlassPillButton(
                                            glassModifier = pillGlass,
                                            reduceMotion = reduceMotion,
                                            onClickLabel = audioClickLabel,
                                            onClick = onToggleAmbientMute,
                                            onFocusChange = { focused ->
                                                if (focused) recordFocusedDetailsKey("details:hero:mute")
                                            },
                                            focusKey = "details:hero:mute",
                                            focusFallbackKey = TV_DETAILS_HERO_PLAY_KEY,
                                            focusedScale = 1.08f,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .testTag("tv_details_audio_toggle_button")
                                        ) { contentTint, _ ->
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isAmbientMuted) {
                                                        LucideIcons.VolumeMute
                                                    } else {
                                                        LucideIcons.VolumeUp
                                                    },
                                                    contentDescription = audioClickLabel,
                                                    tint = contentTint,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. SEASON SELECTOR, AUDIO RELEASE FILTER, CHUNK PAGINATION & EPISODE SHOWCASE RAIL
                if (hasEpisodesSection) {
                    item(
                        key = "tv_episodes_section",
                        contentType = "tv_details_episodes_section"
                    ) {
                        val seasonEpCount = totalEpisodesCount
                        val episodesSectionBringIntoView = rememberTvSectionBringIntoViewModifier(
                            topBreath = 18.dp,
                            bottomBreath = 28.dp
                        )
                        val audioTypes = remember(detail.availableAudioTypes, detail.episodes, detail.type) {
                            val fromEpisodes = detail.episodes.map { it.audioType }.toSet()
                            val merged = (detail.availableAudioTypes + fromEpisodes).toList()
                            if (merged.size > 1) merged else emptyList()
                        }

                        val watchedInSeasonCount = remember(detail.episodes, selectedSeason, episodePlaybackMap) {
                            detail.episodes.count { ep ->
                                ep.seasonNumber == selectedSeason &&
                                    isEpisodeWatched(episodePlaybackMap[ep.seasonNumber to ep.episodeNumber])
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(episodesSectionBringIntoView)
                                .testTag("tv_episodes_section")
                        ) {
                            SectionHeader(
                                title = "Episodes",
                                style = sectionLabelStyle,
                                startPaddingOverride = horizontalMargin
                            )

                            // Architectural Season Index Dock + Multi-Audio Filter + Season Telemetry Readout
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = horizontalMargin, end = horizontalMargin, bottom = 14.dp)
                            ) {
                                val visibleSeasons = remember(availableSeasons, selectedSeason) {
                                    if (availableSeasons.size <= 6) {
                                        availableSeasons
                                    } else {
                                        val selectedIdx = availableSeasons.indexOf(selectedSeason).coerceAtLeast(0)
                                        val start = (selectedIdx - 2).coerceIn(0, (availableSeasons.size - 6).coerceAtLeast(0))
                                        availableSeasons.subList(start, minOf(availableSeasons.size, start + 6))
                                    }
                                }
                                val seasonSegments = remember(visibleSeasons, selectedSeason) {
                                    visibleSeasons.map { seasonNum ->
                                        TvSegmentedDockOption(
                                            id = "season_$seasonNum",
                                            label = formatTvChapterIndex(seasonNum),
                                            isSelected = seasonNum == selectedSeason,
                                            focusKey = "details:season:$seasonNum",
                                            testTag = "tv_season_pill_$seasonNum",
                                            onClickLabel = "Season $seasonNum",
                                            onClick = { onSelectSeason(seasonNum) }
                                        )
                                    }
                                }
                                val trailingAllAction = if (availableSeasons.size > 3) {
                                    TvSegmentedDockAction(
                                        label = "All Seasons",
                                        trailingIcon = LucideIcons.ChevronDown,
                                        focusKey = "details:season:all",
                                        testTag = "tv_all_seasons_button",
                                        onClickLabel = "Browse all ${availableSeasons.size} seasons",
                                        onClick = onOpenSeasonSheet
                                    )
                                } else {
                                    null
                                }

                                TvDetailsSegmentedDockBar(
                                    options = seasonSegments,
                                    trailingAction = trailingAllAction,
                                    hazeState = null,
                                    moodColor = heroMoodColor,
                                    isAmoled = isAmoled,
                                    reduceMotion = reduceMotion,
                                    focusFallbackKey = TV_DETAILS_HERO_PLAY_KEY,
                                    prefixLabel = "SEASON",
                                    onOptionFocused = recordFocusedDetailsKey
                                )

                                if (audioTypes.isNotEmpty()) {
                                    val audioSegments = remember(audioTypes, selectedAudioType) {
                                        audioTypes.map { audioType ->
                                            TvSegmentedDockOption(
                                                id = "audio_${audioType.name}",
                                                label = audioReleaseTypeLabel(audioType),
                                                isSelected = audioType == selectedAudioType,
                                                focusKey = "details:audio:${audioType.name}",
                                                testTag = null,
                                                onClickLabel = "${audioReleaseTypeLabel(audioType)} audio release",
                                                onClick = { onSelectAudioType(audioType) }
                                            )
                                        }
                                    }

                                    TvDetailsSegmentedDockBar(
                                        options = audioSegments,
                                        trailingAction = null,
                                        hazeState = null,
                                        moodColor = heroMoodColor,
                                        isAmoled = isAmoled,
                                        reduceMotion = reduceMotion,
                                        focusFallbackKey = TV_DETAILS_HERO_PLAY_KEY,
                                        prefixLabel = "AUDIO",
                                        onOptionFocused = recordFocusedDetailsKey
                                    )
                                }

                                Spacer(modifier = Modifier.weight(1f))
                            }

                            val seasonEpisodes = remember(detail.episodes, selectedSeason, selectedAudioType) {
                                PlaybackTargetHelper.filterSeasonEpisodesByAudio(
                                    episodes = detail.episodes,
                                    selectedSeason = selectedSeason,
                                    selectedAudioType = selectedAudioType
                                )
                            }
                            val seasonPosterArt = detail.seasonBanners[selectedSeason]
                            val seasonStillArt = remember(seasonEpisodes, seasonPosterArt, detail.backdropUrl, detail.posterUrl) {
                                seasonEpisodes.firstOrNull { !it.thumbnail.isNullOrBlank() }?.thumbnail
                                    ?: seasonPosterArt
                                    ?: detail.backdropUrl
                                    ?: detail.posterUrl
                            }
                            val seasonAirYear = detail.seasonYears[selectedSeason]
                            val seasonCustomName = detail.seasonNames[selectedSeason]
                            val epSpanLabel = remember(seasonEpisodes, seasonEpCount) {
                                if (seasonEpisodes.isNotEmpty()) {
                                    val minEp = seasonEpisodes.minOf { it.episodeNumber }
                                    val maxEp = seasonEpisodes.maxOf { it.episodeNumber }
                                    val range = if (minEp == maxEp) {
                                        "E${formatTvChapterIndex(minEp)}"
                                    } else {
                                        "E${formatTvChapterIndex(minEp)}–E${formatTvChapterIndex(maxEp)}"
                                    }
                                    "$range  ·  $seasonEpCount ${if (seasonEpCount == 1) "Episode" else "Episodes"}"
                                } else {
                                    "$seasonEpCount ${if (seasonEpCount == 1) "Episode" else "Episodes"}"
                                }
                            }
                            val seasonBannerState = TvSeasonBannerSnapshot(
                                seasonNumber = selectedSeason,
                                seasonYear = seasonAirYear,
                                seasonName = seasonCustomName,
                                episodeSpanLabel = epSpanLabel,
                                watchedCount = watchedInSeasonCount,
                                totalCount = seasonEpCount,
                                seasonPosterUrl = seasonPosterArt ?: seasonStillArt,
                                seasonStillUrl = seasonStillArt
                            )
                            TvSeasonBannerStrip(
                                bannerState = seasonBannerState,
                                moodColor = heroMoodColor,
                                isAmoled = isAmoled,
                                hazeState = null,
                                reduceMotion = reduceMotion,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = horizontalMargin, end = horizontalMargin, bottom = 14.dp)
                            )

                            // Creative Episode Range Chapter Scrubber (> 20 episodes)
                            if (chunkCount > 1) {
                                val chunkOptions = remember(chunkCount, selectedChunkIndex, seasonEpisodes, seasonEpCount, chunkSize) {
                                    val sourceCount = seasonEpisodes.size
                                    (0 until chunkCount).map { idx ->
                                        val startIdx = idx * chunkSize
                                        val endIdx = minOf((idx + 1) * chunkSize, maxOf(sourceCount, seasonEpCount)) - 1
                                        val startEp = seasonEpisodes.getOrNull(startIdx)?.episodeNumber ?: (startIdx + 1)
                                        val endEp = seasonEpisodes.getOrNull(endIdx)?.episodeNumber ?: (endIdx + 1)
                                        TvSegmentedDockOption(
                                            id = "chunk_$idx",
                                            label = "${formatTvChapterIndex(startEp)}–${formatTvChapterIndex(endEp)}",
                                            isSelected = idx == selectedChunkIndex,
                                            focusKey = "details:chunk:$idx",
                                            testTag = "tv_chunk_pill_$idx",
                                            onClickLabel = "Episodes $startEp to $endEp",
                                            onClick = { onSelectChunk(idx) }
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = horizontalMargin, end = horizontalMargin, bottom = 12.dp)
                                        .testTag("tv_episode_chunk_bar")
                                ) {
                                    TvDetailsSegmentedDockBar(
                                        options = chunkOptions,
                                        trailingAction = null,
                                        hazeState = null,
                                        moodColor = heroMoodColor,
                                        isAmoled = isAmoled,
                                        reduceMotion = reduceMotion,
                                        focusFallbackKey = TV_DETAILS_HERO_PLAY_KEY,
                                        prefixLabel = "CHAPTERS",
                                        dockHeight = 42.dp,
                                        onOptionFocused = recordFocusedDetailsKey
                                    )
                                }
                            }

                            // Episode Showcase Rail with smooth transition on Season / Audio / Chunk switch
                            val cardScaleMode = LocalCardScaleMode.current
                            val epGap = CardDimensions.tvShowcaseGap(cardScaleMode)
                            val epWidth = CardDimensions.tvShowcaseWidth(cardScaleMode) + 12.dp
                            val epHeight = CardDimensions.tvShowcaseHeight(cardScaleMode) + 4.dp
                            val epRadius = CardDimensions.tvShowcaseCornerRadius(cardScaleMode)
                            val episodeListState = rememberLazyListState()
                            var lastEpisodeBucket by remember(detail.id) {
                                mutableStateOf(Triple(selectedSeason, selectedAudioType, selectedChunkIndex))
                            }
                            LaunchedEffect(detail.id, selectedSeason, selectedAudioType, selectedChunkIndex) {
                                val currentBucket = Triple(selectedSeason, selectedAudioType, selectedChunkIndex)
                                if (currentBucket != lastEpisodeBucket) {
                                    lastEpisodeBucket = currentBucket
                                    episodeListState.scrollToItem(0)
                                }
                            }
                            val epRowScope = remember(detail.id, selectedSeason) {
                                TvFocusRowScope(
                                    rowKey = "details:ep:s$selectedSeason",
                                    lazyItemKey = "tv_episodes_section"
                                )
                            }

                            AnimatedContent(
                                targetState = Triple(selectedSeason, selectedAudioType, selectedChunkIndex),
                                transitionSpec = {
                                    if (reduceMotion) {
                                        fadeIn(snap()) togetherWith fadeOut(snap())
                                    } else {
                                        fadeIn(tween(durationMillis = 200, easing = LinearOutSlowInEasing)) togetherWith
                                            fadeOut(tween(durationMillis = 130, easing = FastOutSlowInEasing))
                                    }
                                },
                                label = "tvEpisodesRailSwitch"
                            ) { _ ->
                                val episodeKeys = remember(displayedEpisodes) {
                                    val seen = HashMap<String, Int>(displayedEpisodes.size)
                                    displayedEpisodes.map { ep ->
                                        val baseKey = "${ep.id}_${ep.seasonNumber}_${ep.episodeNumber}"
                                        val count = seen[baseKey] ?: 0
                                        seen[baseKey] = count + 1
                                        if (count == 0) baseKey else "${baseKey}_$count"
                                    }
                                }
                                CompositionLocalProvider(
                                    LocalTvFocusRowScope provides epRowScope,
                                    LocalBringIntoViewSpec provides rowBringIntoViewSpec
                                ) {
                                    LazyRow(
                                        state = episodeListState,
                                        contentPadding = PaddingValues(
                                            start = horizontalMargin,
                                            end = horizontalMargin,
                                            top = 12.dp,
                                            bottom = 6.dp
                                        ),
                                        horizontalArrangement = Arrangement.spacedBy(epGap),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .desktopHorizontalDragScroll(episodeListState)
                                    ) {
                                        itemsIndexed(
                                            items = displayedEpisodes,
                                            key = { idx, _ -> episodeKeys[idx] },
                                            contentType = { _, _ -> "tv_episode_card" }
                                        ) { _, ep ->
                                            val playback = episodePlaybackMap[ep.seasonNumber to ep.episodeNumber]
                                            val progress = resolveEpisodePlaybackFraction(playback)
                                            val isWatched = isEpisodeWatched(playback)
                                            val epFocusKey = "details:ep:s${ep.seasonNumber}e${ep.episodeNumber}"

                                            TvEpisodeShowcaseCard(
                                                episode = ep,
                                                fallbackArtworkUrl = detail.backdropUrl ?: detail.posterUrl,
                                                progress = progress,
                                                isWatched = isWatched,
                                                cardWidth = epWidth,
                                                cardHeight = epHeight,
                                                cornerRadius = epRadius,
                                                focusKey = epFocusKey,
                                                onClick = { onPlayEpisode(ep) },
                                                onOpenQuickActions = { quickActionsEpisode = ep },
                                                onFocusChange = { focused ->
                                                    if (focused) recordFocusedDetailsKey(epFocusKey)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. CAST & CREW RAIL
                if (hasCastSection) {
                    item(
                        key = "tv_cast_section",
                        contentType = "tv_details_cast_section"
                    ) {
                        val castScope = remember(detail.id) {
                            TvFocusRowScope(
                                rowKey = "details:cast",
                                lazyItemKey = "tv_cast_section"
                            )
                        }
                        val castBringIntoView = rememberTvSectionBringIntoViewModifier(
                            topBreath = 18.dp,
                            bottomBreath = 28.dp
                        )
                        val castListState = rememberLazyListState()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(castBringIntoView)
                                .testTag("tv_cast_section")
                        ) {
                            SectionHeader(
                                title = "Cast & Crew",
                                style = sectionLabelStyle,
                                startPaddingOverride = horizontalMargin
                            )

                            CompositionLocalProvider(
                                LocalTvFocusRowScope provides castScope,
                                LocalBringIntoViewSpec provides rowBringIntoViewSpec
                            ) {
                                LazyRow(
                                    state = castListState,
                                    contentPadding = PaddingValues(
                                        start = horizontalMargin,
                                        end = horizontalMargin,
                                        top = 8.dp,
                                        bottom = 8.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .desktopHorizontalDragScroll(castListState)
                                ) {
                                    itemsIndexed(
                                        items = visibleCastMembers,
                                        key = { index, member -> "${member.id}_${member.name}_$index" },
                                        contentType = { _, _ -> "tv_cast_card" }
                                    ) { index, member ->
                                        val castKey = "details:cast:${member.id}_$index"
                                        TvCastShowcaseCard(
                                            member = member,
                                            moodColor = heroMoodColor,
                                            focusKey = castKey,
                                            onClick = { spotlightCastMember = member },
                                            onFocusChange = { focused ->
                                                if (focused) recordFocusedDetailsKey(castKey)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. MORE LIKE THIS RAIL (Reuses Home's TvHorizontalMediaCard Showcase Frame)
                if (hasRecommendationsSection) {
                    item(
                        key = "tv_recommendations_section",
                        contentType = "tv_details_recommendations_section"
                    ) {
                        val cardScaleMode = LocalCardScaleMode.current
                        val recGap = CardDimensions.tvShowcaseGap(cardScaleMode)
                        val recKeys = remember(detail.recommendations) {
                            val seen = HashMap<String, Int>(detail.recommendations.size)
                            detail.recommendations.map { rec ->
                                val baseKey = "${rec.id}_${rec.provider ?: ""}"
                                val count = seen[baseKey] ?: 0
                                seen[baseKey] = count + 1
                                if (count == 0) baseKey else "${baseKey}_$count"
                            }
                        }
                        val recRowScope = remember(detail.id) {
                            TvFocusRowScope(
                                rowKey = "details:rec",
                                lazyItemKey = "tv_recommendations_section"
                            )
                        }
                        val recBringIntoView = rememberTvSectionBringIntoViewModifier(
                            topBreath = 18.dp,
                            bottomBreath = 30.dp
                        )
                        val recListState = rememberLazyListState()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(recBringIntoView)
                                .testTag("tv_recommendations_section")
                        ) {
                            SectionHeader(
                                title = "More Like This",
                                style = sectionLabelStyle,
                                startPaddingOverride = horizontalMargin
                            )

                            CompositionLocalProvider(
                                LocalTvFocusRowScope provides recRowScope,
                                LocalBringIntoViewSpec provides rowBringIntoViewSpec
                            ) {
                                LazyRow(
                                    state = recListState,
                                    contentPadding = PaddingValues(
                                        start = horizontalMargin,
                                        end = horizontalMargin,
                                        top = 12.dp,
                                        bottom = 6.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(recGap),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .desktopHorizontalDragScroll(recListState)
                                ) {
                                    itemsIndexed(
                                        items = detail.recommendations,
                                        key = { idx, _ -> recKeys[idx] },
                                        contentType = { _, _ -> "tv_recommendation_card" }
                                    ) { _, recItem ->
                                        val recFocusKey = "details:rec:${recItem.id}_${recItem.provider ?: ""}"
                                        TvHorizontalMediaCard(
                                            item = recItem,
                                            focusKey = recFocusKey,
                                            subtleBottomOutline = true,
                                            onClick = { onNavigateToMedia?.invoke(recItem) },
                                            onLongClick = onAddToPlaylistMedia?.let { cb -> { cb(recItem) } },
                                            onFocusChange = { focused ->
                                                if (focused) recordFocusedDetailsKey(recFocusKey)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val showTopScrollFade by remember(listState) {
                derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 64 }
            }
            val topFadeAlpha by animateFloatAsState(
                targetValue = if (showTopScrollFade) 1f else 0f,
                animationSpec = if (reduceMotion) snap() else tween(200),
                label = "tvTopScrollFade"
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(42.dp)
                    .drawBehind {
                        val a = topFadeAlpha
                        if (a > 0.01f) {
                            drawRect(
                                Brush.verticalGradient(
                                    0.00f to baseBg.copy(alpha = 0.88f * a),
                                    0.55f to baseBg.copy(alpha = 0.44f * a),
                                    1.00f to Color.Transparent
                                )
                            )
                        }
                    }
            )
            if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
                com.euthopiar.ui.components.DesktopBackButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 24.dp, top = 16.dp)
                        .zIndex(20f)
                )
            }
        }
    }

    // Hero-Mood Frosted Glass Modals
    if (showFullSynopsisDialog) {
        TvFullSynopsisDialog(
            detail = detail,
            isTv = isTv,
            isLiveTv = isLiveTv,
            seasonCount = availableSeasons.size,
            moodColor = heroMoodColor,
            isAmoled = isAmoled,
            onDismiss = { showFullSynopsisDialog = false }
        )
    }

    quickActionsEpisode?.let { ep ->
        val epPlayback = episodePlaybackMap[ep.seasonNumber to ep.episodeNumber]
        val isEpWatched = isEpisodeWatched(epPlayback)
        TvEpisodeQuickActionsDialog(
            seriesTitle = sanitizeTitle(detail.title),
            episode = ep,
            playback = epPlayback,
            isWatched = isEpWatched,
            moodColor = heroMoodColor,
            isAmoled = isAmoled,
            onPlay = {
                quickActionsEpisode = null
                onPlayEpisode(ep)
            },
            onToggleWatched = {
                quickActionsEpisode = null
                onToggleEpisodeWatched(ep)
            },
            onAddToPlaylist = {
                quickActionsEpisode = null
                onAddToPlaylistEpisode(ep)
            },
            onDismiss = { quickActionsEpisode = null }
        )
    }

    spotlightCastMember?.let { member ->
        TvCastSpotlightDialog(
            member = member,
            moodColor = heroMoodColor,
            isAmoled = isAmoled,
            onDismiss = { spotlightCastMember = null }
        )
    }
}

