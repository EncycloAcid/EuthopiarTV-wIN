package com.euthopiar.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import android.view.KeyEvent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.bitmapConfig
import coil3.request.transformations
import coil3.size.Precision
import com.euthopiar.R
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.core.model.ReleaseStatus
import com.euthopiar.core.network.DohDns
import com.euthopiar.core.util.TmdbBridge
import com.euthopiar.ui.library.sanitizeTitle
import com.euthopiar.ui.theme.Accent
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.SurfaceLow
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.util.TrimTransparentTransformation
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

@Immutable
sealed interface TvCardNotchTag {
    data object InCinemas : TvCardNotchTag
    data class Upcoming(val formattedDate: String?) : TvCardNotchTag
    data class EpisodeBadge(val label: String, val isMovie: Boolean) : TvCardNotchTag
}

@Immutable
data class TvCardContinueWatchingSpec(
    val progress: Float,
    val minutesLeft: Int,
    val episodeSubtitle: String? = null
)

@Immutable
data class TvCardMediaEnrichment(
    val logoUrl: String? = null,
    val backdropUrl: String? = null,
    val synopsis: String? = null,
    val rating: String? = null,
    val year: Int? = null
)

val LocalTvRailScrolling = staticCompositionLocalOf<State<Boolean>> { mutableStateOf(false) }

@Stable
object TvRowScrollPositionStore {
    private val positions = HashMap<String, Pair<Int, Int>>(64)
    fun get(key: String): Pair<Int, Int> = synchronized(positions) { positions[key] ?: (0 to 0) }
    fun save(key: String, index: Int, offset: Int) {
        synchronized(positions) { positions[key] = index to offset }
    }
}

private val tvEnrichmentSemaphore = Semaphore(permits = 2)

private val tvCardEnrichmentCache: MutableMap<String, TvCardMediaEnrichment> =
    Collections.synchronizedMap(
        object : LinkedHashMap<String, TvCardMediaEnrichment>(256, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<String, TvCardMediaEnrichment>?
            ): Boolean = size > 600
        }
    )

internal fun deriveDefaultNotchTag(item: MediaItem): TvCardNotchTag? = when (item.releaseStatus) {
    ReleaseStatus.IN_CINEMAS -> TvCardNotchTag.InCinemas
    ReleaseStatus.UPCOMING -> {
        val dateText = formatShortReleaseDate(item.releaseDate).takeIf { it.isNotBlank() }
        TvCardNotchTag.Upcoming(formattedDate = dateText)
    }
    else -> null
}

private fun isTvLikeMediaType(type: MediaType, provider: String?): Boolean {
    if (type == MediaType.TV_SERIES) return true
    if (type == MediaType.ANIME) {
        return provider?.contains("movie", ignoreCase = true) != true
    }
    return false
}

private fun extractTmdbNumericId(rawId: String): String? {
    val clean = rawId.trim()
        .removePrefix("tmdb:")
        .removePrefix("tmdb/")
        .substringBefore(':')
        .substringBefore('/')
        .trim()
    return clean.takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
}

private fun extractImdbId(rawId: String): String? {
    val base = rawId.trim().substringBefore(':').substringBefore('/').trim()
    return base.takeIf { it.startsWith("tt", ignoreCase = true) && it.length >= 6 }
}

private fun buildTvCardCacheKey(item: MediaItem, cleanTitle: String): String =
    "${item.type.name}:${item.id.trim().lowercase()}:${cleanTitle.lowercase()}"

private fun readCachedTvCardEnrichment(
    item: MediaItem,
    isTv: Boolean,
    cacheKey: String
): TvCardMediaEnrichment {
    val sessionCached = tvCardEnrichmentCache[cacheKey]
    val numericId = extractTmdbNumericId(item.id)
    val cachedDetails = numericId?.let { TmdbBridge.getCachedEnrichedDetails(it, isTv) }
    val cachedLogo = numericId?.let { TmdbBridge.getCachedLogo(it, isTv) }
        ?: TmdbBridge.getCachedLogo(item.id, isTv)

    return TvCardMediaEnrichment(
        logoUrl = item.logoUrl?.takeIf { it.isNotBlank() }
            ?: sessionCached?.logoUrl
            ?: cachedDetails?.logoUrl?.takeIf { it.isNotBlank() }
            ?: cachedLogo?.takeIf { it.isNotBlank() },
        backdropUrl = item.backdropUrl?.takeIf { it.isNotBlank() }
            ?: sessionCached?.backdropUrl
            ?: cachedDetails?.backdropUrl?.takeIf { it.isNotBlank() },
        synopsis = item.description?.takeIf { it.isNotBlank() }
            ?: sessionCached?.synopsis
            ?: cachedDetails?.synopsis?.takeIf { it.isNotBlank() },
        rating = item.rating?.takeIf { it.isNotBlank() }
            ?: sessionCached?.rating
            ?: cachedDetails?.rating?.takeIf { it.isNotBlank() },
        year = item.year
            ?: sessionCached?.year
            ?: cachedDetails?.year
    )
}

private fun TvCardMediaEnrichment.needsNetworkResolution(isFocused: Boolean = true): Boolean =
    if (isFocused) {
        logoUrl.isNullOrBlank() ||
            backdropUrl.isNullOrBlank() ||
            synopsis.isNullOrBlank() ||
            rating.isNullOrBlank()
    } else {
        logoUrl.isNullOrBlank() || backdropUrl.isNullOrBlank()
    }

private suspend fun resolveAndCacheTvCardEnrichment(
    item: MediaItem,
    cleanTitle: String,
    isTv: Boolean,
    cacheKey: String,
    seed: TvCardMediaEnrichment
): TvCardMediaEnrichment = withContext(Dispatchers.IO) {
    tvEnrichmentSemaphore.withPermit {
        try {
            val client = DohDns.metadataClient
            val numericId = extractTmdbNumericId(item.id)
                ?: extractImdbId(item.id)?.let { imdb ->
                    TmdbBridge.findTmdbIdByImdb(client = client, imdbId = imdb, isTv = isTv)
                }
                ?: cleanTitle.takeIf { it.isNotBlank() }?.let { query ->
                    TmdbBridge.searchTmdbId(
                        client = client,
                        title = query,
                        year = seed.year,
                        isTv = isTv
                    )
                }

            if (numericId.isNullOrBlank()) {
                return@withPermit seed
            }

            val needsFullDetails = seed.backdropUrl.isNullOrBlank() ||
                seed.synopsis.isNullOrBlank() ||
                seed.rating.isNullOrBlank() ||
                seed.year == null
            val details = if (needsFullDetails) {
                TmdbBridge.getCachedEnrichedDetails(numericId, isTv)
                    ?: TmdbBridge.fetchEnrichedDetails(
                        client = client,
                        tmdbId = numericId,
                        isTv = isTv,
                        providerName = item.provider.orEmpty(),
                        includeExternalRatings = false
                    )
            } else {
                TmdbBridge.getCachedEnrichedDetails(numericId, isTv)
            }

            val resolvedLogo = seed.logoUrl
                ?: details?.logoUrl?.takeIf { it.isNotBlank() }
                ?: TmdbBridge.getCachedLogo(numericId, isTv)
                ?: TmdbBridge.resolveLogo(
                    client = client,
                    tmdbId = numericId,
                    isTv = isTv,
                    imdbId = extractImdbId(item.id)
                )

            val resolved = TvCardMediaEnrichment(
                logoUrl = resolvedLogo?.takeIf { it.isNotBlank() },
                backdropUrl = seed.backdropUrl
                    ?: details?.backdropUrl?.takeIf { it.isNotBlank() },
                synopsis = seed.synopsis
                    ?: details?.synopsis?.takeIf { it.isNotBlank() },
                rating = seed.rating
                    ?: details?.rating?.takeIf { it.isNotBlank() },
                year = seed.year ?: details?.year
            )
            tvCardEnrichmentCache[cacheKey] = resolved
            resolved
        } catch (_: Exception) {
            seed
        }
    }
}

object TvCardEnrichmentCoordinator {
    // 2 permits on low-end TV devices to avoid TMDB network saturation and thread starvation
    private val semaphore = Semaphore(permits = 2)
    private val inFlight = ConcurrentHashMap<String, Deferred<TvCardMediaEnrichment>>()
    private val networkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun resolve(
        item: MediaItem,
        cleanTitle: String,
        isTv: Boolean,
        cacheKey: String,
        seed: TvCardMediaEnrichment,
    ): TvCardMediaEnrichment {
        // 1. Fast cache hit (zero semaphore wait)
        tvCardEnrichmentCache[cacheKey]?.let { return it }

        // 2. Deduplicate concurrent lookups across rails
        val deferred = inFlight.computeIfAbsent(cacheKey) {
            networkScope.async {
                try {
                    semaphore.withPermit {
                        // 3. Double-checked cache read after acquiring permit
                        tvCardEnrichmentCache[cacheKey]?.let { return@withPermit it }
                        resolveAndCacheTvCardEnrichment(item, cleanTitle, isTv, cacheKey, seed)
                    }
                } finally {
                    inFlight.remove(cacheKey)
                }
            }
        }
        return deferred.await()
    }
}

/**
 * Pre-warms TMDB metadata and ClearLogo caches off the scroll path so visible TV rails arrive warm.
 */
suspend fun prewarmTvCardEnrichment(item: MediaItem): TvCardMediaEnrichment {
    val cleanTitle = sanitizeTitle(item.title)
    val isTv = isTvLikeMediaType(item.type, item.provider)
    val cacheKey = buildTvCardCacheKey(item, cleanTitle)
    val current = readCachedTvCardEnrichment(item = item, isTv = isTv, cacheKey = cacheKey)
    if (!current.needsNetworkResolution()) {
        tvCardEnrichmentCache.putIfAbsent(cacheKey, current)
        return current
    }
    return TvCardEnrichmentCoordinator.resolve(
        item = item,
        cleanTitle = cleanTitle,
        isTv = isTv,
        cacheKey = cacheKey,
        seed = current
    )
}

@Composable
fun rememberTvCardMediaEnrichment(
    item: MediaItem,
    isFocused: Boolean = false,
    enabled: Boolean = true
): TvCardMediaEnrichment {
    val cleanTitle = remember(item.title) { sanitizeTitle(item.title) }
    val isTv = remember(item.type, item.provider) { isTvLikeMediaType(item.type, item.provider) }
    val cacheKey = remember(item.id, item.type, cleanTitle) {
        buildTvCardCacheKey(item, cleanTitle)
    }

    val initialEnrichment = remember(cacheKey, item.logoUrl, item.backdropUrl, item.description, item.rating, item.year) {
        readCachedTvCardEnrichment(item = item, isTv = isTv, cacheKey = cacheKey)
    }

    var enrichment by remember(cacheKey) { mutableStateOf(initialEnrichment) }
    val isScrollingState = LocalTvRailScrolling.current

    val needsNetwork = enabled && enrichment.needsNetworkResolution(isFocused = isFocused)
    if (needsNetwork) {
        LaunchedEffect(cacheKey, isFocused) {
            if (isFocused) {
                // Priority 0: Focused card settles quickly
                delay(110L)
            } else {
                // Priority 1: Unfocused cards wait until rail scrolling stops
                snapshotFlow { isScrollingState.value }.first { !it }
                delay(200L)
                if (isScrollingState.value) return@LaunchedEffect
            }
            enrichment = TvCardEnrichmentCoordinator.resolve(
                item = item,
                cleanTitle = cleanTitle,
                isTv = isTv,
                cacheKey = cacheKey,
                seed = enrichment
            )
        }
    }

    return enrichment
}

/**
 * Flush Top-Center open-top U-notch mirroring [HeroCategoryBar]'s geometry so status and
 * Continue Watching tags stay anchored at the upper center without ever colliding with the
 * bottom-left ClearLogo or expanded metadata.
 */
@Composable
fun TvCardTopFlushNotchBadge(
    tag: TvCardNotchTag,
    focusProgressProvider: () -> Float,
    modifier: Modifier = Modifier,
    isFocused: Boolean = false
) {
    Box(
        modifier = modifier
            .height(24.dp)
            .drawWithCache {
                val radiusPx = 10.dp.toPx().coerceAtMost(size.height * 0.92f)
                val fillPath = buildBottomRoundedNotchPath(
                    left = 0f,
                    top = 0f,
                    width = size.width,
                    height = size.height,
                    bottomCornerRadiusPx = radiusPx,
                    closedTop = true
                )
                val strokePx = 0.75.dp.toPx()
                val inset = strokePx * 0.5f
                val strokePath = buildBottomRoundedNotchPath(
                    left = inset,
                    top = 0f,
                    width = (size.width - strokePx).coerceAtLeast(1f),
                    height = (size.height - inset).coerceAtLeast(1f),
                    bottomCornerRadiusPx = (radiusPx - inset).coerceAtLeast(1f),
                    closedTop = false
                )
                val restingBorderBrush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.12f)
                    )
                )
                val focusedBorderBrush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.84f),
                        Color.White.copy(alpha = 0.46f)
                    )
                )
                val borderStroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                onDrawBehind {
                    val progress = focusProgressProvider()
                    val fillAlpha = 0.90f + (0.07f * progress)
                    drawPath(path = fillPath, color = Color(0xFF090B10).copy(alpha = fillAlpha))
                    val restAlpha = (1f - progress).coerceIn(0f, 1f)
                    if (restAlpha > 0.01f) {
                        drawPath(
                            path = strokePath,
                            brush = restingBorderBrush,
                            alpha = restAlpha,
                            style = borderStroke
                        )
                    }
                    if (progress > 0.01f) {
                        drawPath(
                            path = strokePath,
                            brush = focusedBorderBrush,
                            alpha = progress.coerceIn(0f, 1f),
                            style = borderStroke
                        )
                    }
                }
            }
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        when (tag) {
            TvCardNotchTag.InCinemas -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF453A))
                    )
                    Text(
                        text = "IN CINEMAS",
                        fontFamily = AppFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.45.sp,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
            }

            is TvCardNotchTag.Upcoming -> {
                val label = tag.formattedDate?.let { "SOON · $it" } ?: "UPCOMING"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = label.uppercase(),
                        fontFamily = AppFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
            }

            is TvCardNotchTag.EpisodeBadge -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.5.dp)
                ) {
                    Icon(
                        imageVector = if (tag.isMovie) Icons.Outlined.Movie else Icons.Outlined.Tv,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = tag.label,
                        fontFamily = AppFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            fontFeatureSettings = "tnum",
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            }
        }
    }
}

/**
 * Zero-recomposition overlay layout placing metadata and ClearLogo on the RenderThread
 * via placeWithLayer, completely eliminating onSizeChanged measurement passes.
 */
@Composable
fun TvCardOverlayLayout(
    cardHeightPx: Float,
    notchSafeTopPx: Float,
    restingBottomPadPx: Float,
    logoGapPx: Float,
    fallbackLiftPx: Float,
    metadataRisePx: Float,
    focusProgressProvider: () -> Float,
    modifier: Modifier = Modifier,
    isFocusedOrAnimating: Boolean = true,
    metadataContent: @Composable () -> Unit,
    logoContent: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            metadataContent()
            logoContent()
        }
    ) { measurables, constraints ->
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val metadataPlaceable = if (isFocusedOrAnimating && measurables.isNotEmpty()) {
            measurables[0].measure(looseConstraints.copy(minWidth = constraints.maxWidth))
        } else {
            null
        }
        val logoPlaceable = if (measurables.size > 1) measurables[1].measure(looseConstraints) else null

        val metaH = metadataPlaceable?.height ?: 0
        val logoH = logoPlaceable?.height ?: 0
        val effectiveMetaPx = if (metaH > 0) metaH + logoGapPx else fallbackLiftPx
        val maxAllowedLiftPx = (cardHeightPx - notchSafeTopPx - logoH - restingBottomPadPx).coerceAtLeast(0f)
        val liftPx = minOf(effectiveMetaPx, maxAllowedLiftPx)

        layout(constraints.maxWidth, constraints.maxHeight) {
            if (!isFocusedOrAnimating) {
                logoPlaceable?.placeRelative(
                    x = 0,
                    y = constraints.maxHeight - logoH
                )
            } else {
                metadataPlaceable?.placeWithLayer(
                    x = 0,
                    y = constraints.maxHeight - metaH
                ) {
                    val progress = focusProgressProvider()
                    val logoLiftProgress = (progress / 0.45f).coerceIn(0f, 1f)
                    alpha = ((progress - 0.45f) / 0.55f).coerceIn(0f, 1f)
                    translationY = (1f - logoLiftProgress) * metadataRisePx
                }
                logoPlaceable?.placeWithLayer(
                    x = 0,
                    y = constraints.maxHeight - logoH
                ) {
                    val logoLiftProgress = (focusProgressProvider() / 0.45f).coerceIn(0f, 1f)
                    translationY = -liftPx * logoLiftProgress
                }
            }
        }
    }
}

/**
 * Single frame-driven motion controller consolidating 4 separate animateFloatAsState animations
 * into 1 withFrameNanos loop with zero coroutine allocations when unfocused.
 */
@Stable
class TvCardMotionState(
    initialFocused: Boolean = false,
    initialPressed: Boolean = false,
    focusedScale: Float = EuthopiarMotionTokens.MediaCardFocusScale,
) {
    var scale by mutableFloatStateOf(
        when {
            initialPressed -> EuthopiarMotionTokens.KeyPressRecoilScale
            initialFocused -> focusedScale
            else -> 1f
        }
    )
        private set

    var focusProgress by mutableFloatStateOf(if (initialFocused) 1f else 0f)
        private set

    var underlineAlpha by mutableFloatStateOf(if (initialFocused) 1f else 0f)
        private set

    var underlineExpand by mutableFloatStateOf(if (initialFocused) 1f else 0.16f)
        private set

    private var lastFocused = initialFocused
    private var lastPressed = initialPressed
    private var lastFocusedScale = focusedScale
    private var scaleVelocity = 0f
    private var underlineExpandVelocity = 0f
    private var animJob: Job? = null

    fun sync(
        isFocused: Boolean,
        isPressed: Boolean,
        focusedScale: Float,
        reduceMotion: Boolean,
        scope: CoroutineScope,
    ) {
        if (isFocused == lastFocused && isPressed == lastPressed && focusedScale == lastFocusedScale) {
            return
        }
        lastFocused = isFocused
        lastPressed = isPressed
        lastFocusedScale = focusedScale

        animJob?.cancel()

        val targetScale = when {
            isPressed -> EuthopiarMotionTokens.KeyPressRecoilScale
            isFocused -> focusedScale
            else -> 1f
        }
        val targetFocus = if (isFocused) 1f else 0f
        val targetUnderlineAlpha = if (isFocused) 1f else 0f
        val targetUnderlineExpand = if (isFocused) 1f else 0.16f

        if (reduceMotion) {
            scale = targetScale
            focusProgress = targetFocus
            underlineAlpha = targetUnderlineAlpha
            underlineExpand = targetUnderlineExpand
            scaleVelocity = 0f
            underlineExpandVelocity = 0f
            return
        }

        val animateUnderlineAlpha = isFocused
        if (!animateUnderlineAlpha) {
            underlineAlpha = 0f
        }

        val scaleAnim = TargetBasedAnimation(
            animationSpec = if (isPressed) EuthopiarMotionTokens.SpringPress else EuthopiarMotionTokens.SpringFocus,
            typeConverter = Float.VectorConverter,
            initialValue = scale,
            targetValue = targetScale,
            initialVelocity = scaleVelocity,
        )
        val focusAnim = TargetBasedAnimation(
            animationSpec = FocusTweenSpec,
            typeConverter = Float.VectorConverter,
            initialValue = focusProgress,
            targetValue = targetFocus,
        )
        val underlineAlphaAnim = if (animateUnderlineAlpha) {
            TargetBasedAnimation(
                animationSpec = UnderlineAlphaTweenSpec,
                typeConverter = Float.VectorConverter,
                initialValue = underlineAlpha,
                targetValue = targetUnderlineAlpha,
            )
        } else null
        val underlineExpandAnim = TargetBasedAnimation(
            animationSpec = UnderlineExpandSpringSpec,
            typeConverter = Float.VectorConverter,
            initialValue = underlineExpand,
            targetValue = targetUnderlineExpand,
            initialVelocity = underlineExpandVelocity,
        )

        animJob = scope.launch {
            val firstFrameNanos = withFrameNanos { it }
            val startNanos = firstFrameNanos - 16_666_667L
            var frameNanos = firstFrameNanos
            while (true) {
                val playNanos = (frameNanos - startNanos).coerceAtLeast(0L)
                var anyRunning = false

                if (!scaleAnim.isFinishedFromNanos(playNanos)) {
                    scale = scaleAnim.getValueFromNanos(playNanos)
                    scaleVelocity = scaleAnim.getVelocityVectorFromNanos(playNanos).value
                    anyRunning = true
                } else {
                    scale = targetScale
                    scaleVelocity = 0f
                }

                if (!focusAnim.isFinishedFromNanos(playNanos)) {
                    focusProgress = focusAnim.getValueFromNanos(playNanos)
                    anyRunning = true
                } else {
                    focusProgress = targetFocus
                }

                if (underlineAlphaAnim != null) {
                    if (!underlineAlphaAnim.isFinishedFromNanos(playNanos)) {
                        underlineAlpha = underlineAlphaAnim.getValueFromNanos(playNanos)
                        anyRunning = true
                    } else {
                        underlineAlpha = targetUnderlineAlpha
                    }
                }

                if (!underlineExpandAnim.isFinishedFromNanos(playNanos)) {
                    underlineExpand = underlineExpandAnim.getValueFromNanos(playNanos)
                    underlineExpandVelocity = underlineExpandAnim.getVelocityVectorFromNanos(playNanos).value
                    anyRunning = true
                } else {
                    underlineExpand = targetUnderlineExpand
                    underlineExpandVelocity = 0f
                }

                if (!anyRunning) break
                frameNanos = withFrameNanos { it }
            }
        }
    }

    companion object {
        private val FocusTweenSpec = tween<Float>(durationMillis = 220, easing = FastOutSlowInEasing)
        private val UnderlineAlphaTweenSpec = tween<Float>(durationMillis = 150, easing = FastOutSlowInEasing)
        private val UnderlineExpandSpringSpec = spring<Float>(dampingRatio = 0.90f, stiffness = 480f)
    }
}

/**
 * Shared pre-baked 0.25x ImageBitmap cache for TV card Gaussian shadows.
 * Eliminates live multi-gradient shader passes across all unfocused and focused cards.
 */
object TvCardShadowCache {
    private const val SCALE = 0.25f
    private const val UNIT_R = 100f
    private const val PEAK_SPREAD = 1.07f
    private val ShadowInk = Color(0xFF020307)

    data class BakedShadows(
        val contactBmp: ImageBitmap,
        val contactRyPx: Float,
        val ambientBmp: ImageBitmap,
        val padXPx: Int,
        val padTopPx: Int,
        val padBottomPx: Int,
        val bakedW: Int,
        val bakedH: Int,
    )

    private data class Key(val qW: Int, val qH: Int, val densityBits: Int)

    private val cache = object : LruCache<Key, BakedShadows>(6) {}

    fun getOrCreate(
        cardWidthPx: Float,
        cardHeightPx: Float,
        density: Density,
        layoutDirection: LayoutDirection,
    ): BakedShadows {
        val qW = (cardWidthPx.roundToInt() + 3) and 3.inv()
        val qH = (cardHeightPx.roundToInt() + 3) and 3.inv()
        val key = Key(qW, qH, density.density.toRawBits())
        cache.get(key)?.let { return it }

        val w = qW.toFloat()
        val h = qH.toFloat()
        val contactRy = with(density) { 9.dp.toPx() }
        val floorRy = (h * 0.22f).coerceAtLeast(with(density) { 16.dp.toPx() })
        val contactRx = w * 0.46f
        val floorRx = w * 0.56f
        val leftRx = w * 0.41f
        val leftRy = h * 0.49f
        val rightRx = w * 0.38f
        val rightRy = h * 0.48f

        fun gaussianBrush(center: Offset): Brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to ShadowInk,
                0.24f to ShadowInk.copy(alpha = 0.70f),
                0.48f to ShadowInk.copy(alpha = 0.32f),
                0.70f to ShadowInk.copy(alpha = 0.10f),
                0.88f to ShadowInk.copy(alpha = 0.022f),
                1.00f to Color.Transparent,
            ),
            center = center,
            radius = UNIT_R,
        )

        // 1. Bake tight contact strip (w x 2*contactRy) at 0.25x scale
        val contactLogicalH = (contactRy * 2f).coerceAtLeast(4f)
        val contactBmpW = (w * SCALE).roundToInt().coerceAtLeast(2)
        val contactBmpH = (contactLogicalH * SCALE).roundToInt().coerceAtLeast(2)
        val contactBmp = ImageBitmap(contactBmpW, contactBmpH, ImageBitmapConfig.Argb8888)
        CanvasDrawScope().draw(
            density = density,
            layoutDirection = layoutDirection,
            canvas = Canvas(contactBmp),
            size = Size(contactBmpW.toFloat(), contactBmpH.toFloat()),
        ) {
            scale(scaleX = SCALE, scaleY = SCALE, pivot = Offset.Zero) {
                val center = Offset(w * 0.50f, contactRy)
                withTransform({
                    scale(scaleX = contactRx / UNIT_R, scaleY = contactRy / UNIT_R, pivot = center)
                }) {
                    drawCircle(brush = gaussianBrush(center), radius = UNIT_R, center = center, alpha = 1f)
                }
            }
        }

        // 2. Bake 3 ambient lobes at exact peak focused state (fp = 1f, liftSpread = 1.07f)
        val padX = ceil(w * 0.12f).toInt()
        val padTop = ceil(with(density) { 4.dp.toPx() }).toInt()
        val padBottom = ceil(
            maxOf(h * 0.16f, floorRy * PEAK_SPREAD - h * 0.10f) + with(density) { 4.dp.toPx() }
        ).toInt()

        val fullW = qW + padX * 2
        val fullH = qH + padTop + padBottom
        val ambBmpW = (fullW * SCALE).roundToInt().coerceAtLeast(2)
        val ambBmpH = (fullH * SCALE).roundToInt().coerceAtLeast(2)
        val ambientBmp = ImageBitmap(ambBmpW, ambBmpH, ImageBitmapConfig.Argb8888)

        CanvasDrawScope().draw(
            density = density,
            layoutDirection = layoutDirection,
            canvas = Canvas(ambientBmp),
            size = Size(ambBmpW.toFloat(), ambBmpH.toFloat()),
        ) {
            scale(scaleX = SCALE, scaleY = SCALE, pivot = Offset.Zero) {
                translate(left = padX.toFloat(), top = padTop.toFloat()) {
                    val floorCenter = Offset(w * 0.50f, h * 0.90f)
                    val leftCenter = Offset(w * 0.35f, h * 0.62f)
                    val rightCenter = Offset(w * 0.68f, h * 0.54f)

                    withTransform({
                        scale(
                            scaleX = (floorRx * PEAK_SPREAD) / UNIT_R,
                            scaleY = (floorRy * PEAK_SPREAD) / UNIT_R,
                            pivot = floorCenter,
                        )
                    }) {
                        drawCircle(brush = gaussianBrush(floorCenter), radius = UNIT_R, center = floorCenter, alpha = 0.56f)
                    }
                    withTransform({
                        scale(
                            scaleX = (leftRx * PEAK_SPREAD) / UNIT_R,
                            scaleY = (leftRy * PEAK_SPREAD) / UNIT_R,
                            pivot = leftCenter,
                        )
                    }) {
                        drawCircle(brush = gaussianBrush(leftCenter), radius = UNIT_R, center = leftCenter, alpha = 0.32f)
                    }
                    withTransform({
                        scale(
                            scaleX = (rightRx * PEAK_SPREAD) / UNIT_R,
                            scaleY = (rightRy * PEAK_SPREAD) / UNIT_R,
                            pivot = rightCenter,
                        )
                    }) {
                        drawCircle(brush = gaussianBrush(rightCenter), radius = UNIT_R, center = rightCenter, alpha = 0.26f)
                    }
                }
            }
        }

        return BakedShadows(
            contactBmp = contactBmp,
            contactRyPx = contactRy,
            ambientBmp = ambientBmp,
            padXPx = padX,
            padTopPx = padTop,
            padBottomPx = padBottom,
            bakedW = qW,
            bakedH = qH,
        ).also { cache.put(key, it) }
    }
}

/**
 * Flagship 16:9 widescreen showcase card for Android TV Home rails (`Continue Watching`,
 * `My List`, `Top 10`, and Catalog rows):
 * - Fixed slot width so focusing enlarges smoothly on the GPU (`scale` + `zIndex`) without
 *   shifting horizontal neighbors or scrolling jitter.
 * - Bottom-left ClearLogo (with transparent-trim transform & crisp editorial wordmark fallback)
 *   glides upward on focus as `[Type · Year · IMDb x.x/10]` + 2-line summary (or Continue Watching
 *   episode info + Hero-style `[=====---]  XX min left` progress row) fades in cleanly inside
 *   card bounds.
 * - Flush Top-Center open-top U-notch for status (`IN CINEMAS`, `UPCOMING`) and Continue Watching
 *   exact season/episode or movie tags.
 * - Centered glowing white underline pill below the enlarged card (no perimeter box outline
 *   clashing with the top U-notch).
 */
@Composable
fun TvHorizontalMediaCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    notchTag: TvCardNotchTag? = deriveDefaultNotchTag(item),
    continueWatching: TvCardContinueWatchingSpec? = null,
    cardWidth: Dp = CardDimensions.tvShowcaseWidth(LocalCardScaleMode.current),
    cardHeight: Dp = CardDimensions.tvShowcaseHeight(LocalCardScaleMode.current),
    cornerRadius: Dp = CardDimensions.tvShowcaseCornerRadius(LocalCardScaleMode.current),
    focusedScale: Float = EuthopiarMotionTokens.MediaCardFocusScale,
    focusKey: String? = null,
    subtleBottomOutline: Boolean = false,
    leftFocusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    onFocusChange: ((Boolean) -> Unit)? = null
) {
    val density = LocalDensity.current
    val context = LocalContext.current

    val cleanTitle = remember(item.title) { sanitizeTitle(item.title) }
    var isCardFocused by remember { mutableStateOf(false) }
    val enrichment = rememberTvCardMediaEnrichment(item = item, isFocused = isCardFocused)

    val artworkUrl = remember(enrichment.backdropUrl, item.backdropUrl, item.posterUrl) {
        val raw = enrichment.backdropUrl
            ?: item.backdropUrl?.takeIf { it.isNotBlank() }
            ?: item.posterUrl?.takeIf { it.isNotBlank() }
        if (raw != null && raw.contains("image.tmdb.org/t/p/w1280")) {
            raw.replace("/w1280", "/w500")
        } else if (raw != null && raw.contains("image.tmdb.org/t/p/original")) {
            raw.replace("/original", "/w500")
        } else {
            raw
        }
    }
    val effectiveLogoUrl = remember(enrichment.logoUrl, item.logoUrl) {
        val raw = enrichment.logoUrl ?: item.logoUrl?.takeIf { it.isNotBlank() }
        if (raw != null && raw.contains("image.tmdb.org/t/p/original")) {
            raw.replace("/original", "/w500")
        } else {
            raw
        }
    }
    val effectiveYear = enrichment.year ?: item.year
    val effectiveRating = remember(enrichment.rating, item.rating) {
        formatImdbScoreValue(enrichment.rating ?: item.rating)
    }
    val effectiveSynopsis = enrichment.synopsis?.takeIf { it.isNotBlank() }
        ?: item.description?.takeIf { it.isNotBlank() }
        ?: continueWatching?.episodeSubtitle?.takeIf { it.isNotBlank() }

    val typeLabel = remember(item.type, item.provider) {
        when (item.type) {
            MediaType.MOVIE -> "Movie"
            MediaType.TV_SERIES -> "Series"
            MediaType.ANIME -> "Anime"
            MediaType.LIVE_TV -> "Live TV"
        }
    }

    val restingBottomPad = if (continueWatching != null) 14.dp else 12.dp
    val restingScrimBrush = remember {
        Brush.verticalGradient(
            0.34f to Color.Transparent,
            0.68f to Color(0x6E06070B),
            1.00f to Color(0xE006070B)
        )
    }
    val focusedVerticalScrimBrush = remember {
        Brush.verticalGradient(
            0.00f to Color(0x1406070B),
            0.38f to Color(0x8A06070B),
            0.70f to Color(0xDF06070B),
            1.00f to Color(0xF806070B)
        )
    }
    val focusedLeftScrimBrush = remember {
        Brush.horizontalGradient(
            0.00f to Color(0xBA06070B),
            0.68f to Color(0x5206070B),
            1.00f to Color.Transparent
        )
    }

    val cardHeightPx = with(density) { cardHeight.toPx() }
    val restingBottomPadPx = with(density) { restingBottomPad.toPx() }
    val notchSafeTopPx = with(density) { (if (notchTag != null) 28.dp else 14.dp).toPx() }
    val logoGapPx = with(density) { 6.dp.toPx() }
    val fallbackLiftPx = with(density) { (if (continueWatching != null) 42.dp else 52.dp).toPx() }
    val metadataRisePx = with(density) { 8.dp.toPx() }

    var isLogoError by remember(effectiveLogoUrl) { mutableStateOf(false) }
    val targetArtworkWidthPx = with(density) { (cardWidth * 1.1f).toPx().roundToInt() }
    val targetArtworkHeightPx = with(density) { (cardHeight * 1.1f).toPx().roundToInt() }
    val artworkRequest = remember(context, artworkUrl, targetArtworkWidthPx, targetArtworkHeightPx) {
        artworkUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(targetArtworkWidthPx, targetArtworkHeightPx)
                .precision(Precision.INEXACT)
                .build()
        }
    }
    val targetLogoWidthPx = with(density) { (cardWidth * 0.56f).toPx().roundToInt().coerceIn(160, 360) }
    val targetLogoHeightPx = with(density) { 40.dp.toPx().roundToInt().coerceIn(48, 120) }
    val logoRequest = remember(context, effectiveLogoUrl, targetLogoWidthPx, targetLogoHeightPx) {
        effectiveLogoUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(targetLogoWidthPx, targetLogoHeightPx)
                .precision(Precision.INEXACT)
                .transformations(TrimTransparentTransformation.Default)
                .build()
        }
    }

    val resolvedFocusKey = focusKey ?: LocalTvFocusRowScope.current?.let { scope ->
        "${scope.rowKey}:${item.id}_${item.provider ?: ""}"
    }

    TvShowcaseCardFrame(
        cardWidth = cardWidth,
        cardHeight = cardHeight,
        cornerRadius = cornerRadius,
        focusedScale = focusedScale,
        contentDescription = cleanTitle,
        onClick = onClick,
        onLongClick = onLongClick,
        focusKey = resolvedFocusKey,
        subtleBottomOutline = subtleBottomOutline,
        leftFocusRequester = leftFocusRequester,
        upFocusRequester = upFocusRequester,
        onFocusChange = { focused ->
            isCardFocused = focused
            onFocusChange?.invoke(focused)
        },
        modifier = modifier,
        rimOverlay = { focusProgressProvider ->
            // Flush Top-Center open-top U-notch badge (IN CINEMAS / UPCOMING / S·E) sits above card rim
            if (notchTag != null) {
                TvCardTopFlushNotchBadge(
                    tag = notchTag,
                    focusProgressProvider = focusProgressProvider,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 24.dp),
                    isFocused = isCardFocused
                )
            }
        }
    ) { focusProgressProvider ->
        // 1. Widescreen artwork layer
        AppAsyncImage(
            model = artworkRequest ?: artworkUrl,
            contentDescription = null,
            titleForFallback = cleanTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Resting bottom vignette for clean resting ClearLogo contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(restingScrimBrush)
        )

        val hasFocusVisuals by remember(focusProgressProvider) {
            derivedStateOf { focusProgressProvider() > 0.001f }
        }

        // 3. Focused deepened obsidian atmospheric scrim (mounted only when focused/animating)
        if (hasFocusVisuals) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = focusProgressProvider() }
                    .background(focusedVerticalScrimBrush)
                    .background(focusedLeftScrimBrush)
            )
        }

            // 5 & 6. Focused Metadata + Custom ClearLogo Overlay Layout (pure GPU placeWithLayer when active)
            TvCardOverlayLayout(
                cardHeightPx = cardHeightPx,
                notchSafeTopPx = notchSafeTopPx,
                restingBottomPadPx = restingBottomPadPx,
                logoGapPx = logoGapPx,
                fallbackLiftPx = fallbackLiftPx,
                metadataRisePx = metadataRisePx,
                focusProgressProvider = focusProgressProvider,
                isFocusedOrAnimating = hasFocusVisuals,
                modifier = Modifier.fillMaxSize(),
                metadataContent = {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (hasFocusVisuals) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Metadata strip: Type · Year · IMDb x.x/10
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val primaryMeta = remember(typeLabel, effectiveYear, continueWatching?.episodeSubtitle) {
                                buildString {
                                    append(typeLabel)
                                    effectiveYear?.let { append(" · $it") }
                                }
                            }
                            Text(
                                text = primaryMeta,
                                fontFamily = AppFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondary,
                                maxLines = 1,
                                softWrap = false,
                                style = TextStyle(
                                    fontFeatureSettings = "tnum",
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )

                            if (!effectiveRating.isNullOrBlank()) {
                                Text(
                                    text = "·",
                                    fontFamily = AppFontFamily,
                                    fontSize = 12.5.sp,
                                    color = TextSecondary.copy(alpha = 0.72f),
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                                Image(
                                    painter = painterResource(id = R.drawable.ic_imdb_logo_badge),
                                    contentDescription = "IMDb",
                                    modifier = Modifier
                                        .height(12.dp)
                                        .aspectRatio(256f / 129f),
                                    contentScale = ContentScale.Fit
                                )
                                Text(
                                    text = "$effectiveRating/10",
                                    fontFamily = AppFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = TextStyle(
                                        fontFeatureSettings = "tnum",
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }
                        }

                        if (continueWatching != null) {
                            if (!continueWatching.episodeSubtitle.isNullOrBlank()) {
                                Text(
                                    text = continueWatching.episodeSubtitle,
                                    fontFamily = AppFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            } else if (!effectiveSynopsis.isNullOrBlank()) {
                                Text(
                                    text = effectiveSynopsis,
                                    fontFamily = AppFontFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 15.5.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color.White.copy(alpha = 0.84f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                                )
                            }

                            // Hero-style progression bar + remaining minutes
                            if (continueWatching.progress > 0f || continueWatching.minutesLeft > 0) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(1.5.dp))
                                            .background(Color.White.copy(alpha = 0.22f))
                                    ) {
                                        val clamped = continueWatching.progress.coerceIn(0f, 1f)
                                        if (clamped > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(clamped)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(1.5.dp))
                                                    .background(Accent)
                                            )
                                        }
                                    }
                                    if (continueWatching.minutesLeft > 0) {
                                        Text(
                                            text = "${continueWatching.minutesLeft} min left",
                                            fontFamily = AppFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White.copy(alpha = 0.88f),
                                            maxLines = 1,
                                            softWrap = false,
                                            style = TextStyle(
                                                fontFeatureSettings = "tnum",
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            )
                                        )
                                    }
                                }
                            }
                        } else if (!effectiveSynopsis.isNullOrBlank()) {
                            Text(
                                text = effectiveSynopsis,
                                fontFamily = AppFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White.copy(alpha = 0.86f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }
                    }
                        }
                    }
                },
                logoContent = {
                    Box(
                        modifier = Modifier
                            .padding(start = 14.dp, end = 14.dp, bottom = restingBottomPad)
                    ) {
                        val maxLogoWidth = cardWidth * 0.56f
                        if (logoRequest != null && !isLogoError) {
                            AsyncImage(
                                model = logoRequest,
                                contentDescription = null,
                                modifier = Modifier
                                    .heightIn(min = 18.dp, max = 36.dp)
                                    .widthIn(max = maxLogoWidth),
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.BottomStart,
                                onError = { isLogoError = true }
                            )
                        } else {
                            Text(
                                text = cleanTitle.uppercase(),
                                fontFamily = AppFontFamily,
                                fontSize = 15.5.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.01.em,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = cardWidth * 0.68f),
                                style = TextStyle(
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.80f),
                                        offset = Offset(0f, 2f),
                                        blurRadius = 8f
                                    ),
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }
                    }
                }
            )

            // 7. Unfocused bottom progress track for Continue Watching (fades cleanly into Hero bar)
            if (continueWatching != null && continueWatching.progress > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .graphicsLayer {
                            alpha = (1f - focusProgressProvider() * 1.45f).coerceIn(0f, 1f)
                        }
                        .background(Color.White.copy(alpha = 0.20f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(continueWatching.progress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(Accent)
                    )
                }
            }
    }
}

internal val TV_CARD_GUTTER_HEIGHT = if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) 6.dp else 18.dp

/**
 * Shared TV showcase card frame holding an unscaled D-pad focus/hit slot around a GPU-scaled
 * rounded card surface, radial underglow, top-lit specular catchlight rim, and tapered
 * bottom light bar so navigating horizontally never causes vertical focus-rect jiggle.
 */
@Composable
internal fun TvShowcaseCardFrame(
    cardWidth: Dp,
    cardHeight: Dp,
    cornerRadius: Dp,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusedScale: Float = EuthopiarMotionTokens.MediaCardFocusScale,
    lightBarWidth: Dp = 96.dp,
    focusKey: String? = null,
    subtleBottomOutline: Boolean = false,
    leftFocusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    onLongClick: (() -> Unit)? = null,
    onFocusChange: ((Boolean) -> Unit)? = null,
    rimOverlay: @Composable BoxScope.(focusProgressProvider: () -> Float) -> Unit = {},
    content: @Composable BoxScope.(focusProgressProvider: () -> Float) -> Unit
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val effectiveFocusedScale = if (isDesktop) 1f else focusedScale
    val reduceMotion = LocalReduceMotion.current
    val isAmoled = LocalAmoledMode.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPointerPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    var isFocused by remember { mutableStateOf(false) }
    var isKeyPressed by remember { mutableStateOf(false) }
    var longPressConsumed by remember { mutableStateOf(false) }

    val isActive = isFocused || (isDesktop && isHovered)
    val isPressed = isPointerPressed || isKeyPressed

    val scope = rememberCoroutineScope()
    val motionState = remember(contentDescription) {
        TvCardMotionState(
            initialFocused = isActive,
            initialPressed = false,
            focusedScale = effectiveFocusedScale
        )
    }

    SideEffect {
        motionState.sync(
            isFocused = isActive,
            isPressed = isPressed,
            focusedScale = effectiveFocusedScale,
            reduceMotion = reduceMotion,
            scope = scope
        )
    }

    val focusProgressProvider = remember(motionState) { { motionState.focusProgress } }
    val underlineAlphaProvider = remember(motionState) { { motionState.underlineAlpha } }
    val underlineExpandProvider = remember(motionState) { { motionState.underlineExpand } }

    val cardShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val cornerRadiusPx = with(density) { cornerRadius.toPx() }

    Box(
        modifier = modifier
            .width(cardWidth)
            .height(cardHeight + TV_CARD_GUTTER_HEIGHT)
            .zIndex(if (isActive) 10f else 0f)
    ) {
        // Focus target sits on an UNSCALED card slot so horizontal navigation never alters
        // focus rect height/Y or triggers vertical LazyColumn bring-into-view jiggle.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .width(cardWidth)
                .height(cardHeight)
                .onFocusChanged { state ->
                    val nowFocused = state.isFocused
                    if (isFocused != nowFocused) {
                        isFocused = nowFocused
                        if (!nowFocused) {
                            isKeyPressed = false
                            longPressConsumed = false
                        }
                        onFocusChange?.invoke(nowFocused)
                    }
                }
                .onPreviewKeyEvent { event ->
                    when {
                        event.key == Key.DirectionCenter ||
                            event.key == Key.Enter ||
                            event.key == Key.NumPadEnter -> {
                            when (event.nativeKeyEvent.action) {
                                KeyEvent.ACTION_DOWN -> {
                                    if (longPressConsumed && event.nativeKeyEvent.repeatCount > 0) {
                                        true
                                    } else if (
                                        onLongClick != null &&
                                        !longPressConsumed &&
                                        (event.nativeKeyEvent.isLongPress || event.nativeKeyEvent.repeatCount == 1)
                                    ) {
                                        longPressConsumed = true
                                        isKeyPressed = false
                                        onLongClick()
                                        true
                                    } else {
                                        if (event.nativeKeyEvent.repeatCount == 0) {
                                            longPressConsumed = false
                                        }
                                        isKeyPressed = true
                                        false
                                    }
                                }

                                KeyEvent.ACTION_UP -> {
                                    isKeyPressed = false
                                    if (longPressConsumed) {
                                        longPressConsumed = false
                                        true
                                    } else {
                                        false
                                    }
                                }

                                else -> false
                            }
                        }

                        event.key == Key.Menu &&
                            event.nativeKeyEvent.action == KeyEvent.ACTION_UP &&
                            onLongClick != null -> {
                            onLongClick()
                            true
                        }

                        else -> false
                    }
                }
                .semantics {
                    this.contentDescription = contentDescription
                }
                .then(
                    if (leftFocusRequester != null || upFocusRequester != null) {
                        Modifier.focusProperties {
                            if (leftFocusRequester != null) left = leftFocusRequester
                            if (upFocusRequester != null) up = upFocusRequester
                        }
                    } else {
                        Modifier
                    }
                )
                .trackTvContentFocus(focusKey = focusKey)
                .then(
                    if (isDesktop) Modifier.hoverable(interactionSource) else Modifier
                )
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = contentDescription,
                    onLongClick = onLongClick,
                    onClick = onClick
                )
        ) {
            if (!isAmoled && !isDesktop) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val baked = TvCardShadowCache.getOrCreate(
                                cardWidthPx = size.width,
                                cardHeightPx = size.height,
                                density = this,
                                layoutDirection = layoutDirection,
                            )
                            val w = size.width
                            val h = size.height
                            val contactY = (h * 0.97f - baked.contactRyPx).roundToInt()
                            val contactH = (baked.contactRyPx * 2f).roundToInt().coerceAtLeast(1)
                            val ambFullW = w + baked.padXPx * 2
                            val ambFullH = h + baked.padTopPx + baked.padBottomPx

                            onDrawBehind {
                                val fp = motionState.focusProgress

                                // 1. Resting + focused contact shadow (1 tiny quad, no live shader)
                                val contactSpread = 1f + 0.07f * fp
                                val contactW = (w * contactSpread).roundToInt()
                                val contactX = ((w - contactW) * 0.5f).roundToInt()
                                drawImage(
                                    image = baked.contactBmp,
                                    dstOffset = IntOffset(contactX, contactY),
                                    dstSize = IntSize(contactW, contactH),
                                    alpha = 0.18f + 0.24f * fp,
                                    filterQuality = FilterQuality.Low,
                                )

                                // 2. 3-lobe ambient lift shadow (ONLY drawn on focused/transitioning card)
                                if (fp > 0.004f) {
                                    val ambAlpha = (fp * 5f).coerceIn(0f, 1f) * (0.38f + 0.62f * fp)
                                    val ambScale = 0.935f + 0.065f * fp
                                    val dstW = (ambFullW * ambScale).roundToInt()
                                    val dstH = (ambFullH * ambScale).roundToInt()
                                    val dstX = (-baked.padXPx + (ambFullW - dstW) * 0.5f).roundToInt()
                                    val dstY = (-baked.padTopPx + (ambFullH - dstH) * 0.5f).roundToInt()
                                    drawImage(
                                        image = baked.ambientBmp,
                                        dstOffset = IntOffset(dstX, dstY),
                                        dstSize = IntSize(dstW, dstH),
                                        alpha = ambAlpha,
                                        filterQuality = FilterQuality.Low,
                                    )
                                }
                            }
                        }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = motionState.scale
                        scaleX = scale
                        scaleY = scale
                        shadowElevation = 0f
                        shape = cardShape
                        clip = true
                    }
                    .background(if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground else SurfaceLow)
            ) {
                content(focusProgressProvider)

                if (isDesktop) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 1.dp,
                                color = if (isActive) {
                                    com.euthopiar.ui.theme.LauncherStyle.BorderActive
                                } else {
                                    com.euthopiar.ui.theme.LauncherStyle.BorderSubtle
                                },
                                shape = cardShape
                            )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val restingStrokePx = (if (subtleBottomOutline) 0.55f else 0.72f).dp.toPx()
                                val focusedStrokePx = (if (subtleBottomOutline) 0.80f else 1.00f).dp.toPx()
                                val restingHalf = restingStrokePx * 0.5f
                                val focusedHalf = focusedStrokePx * 0.5f
                                val restingRadius = CornerRadius((cornerRadiusPx - restingHalf).coerceAtLeast(0f))
                                val focusedRadius = CornerRadius((cornerRadiusPx - focusedHalf).coerceAtLeast(0f))
                                val restingTopLeft = Offset(restingHalf, restingHalf)
                                val focusedTopLeft = Offset(focusedHalf, focusedHalf)
                                val restingSize = Size(size.width - restingStrokePx, size.height - restingStrokePx)
                                val focusedSize = Size(size.width - focusedStrokePx, size.height - focusedStrokePx)
                                val restingBrush = Brush.verticalGradient(
                                    0.00f to Color.White.copy(alpha = if (subtleBottomOutline) 0.08f else 0.13f),
                                    0.36f to Color.White.copy(alpha = if (subtleBottomOutline) 0.03f else 0.08f),
                                    0.82f to Color.White.copy(alpha = if (subtleBottomOutline) 0f else 0.10f),
                                    1.00f to Color.White.copy(alpha = if (subtleBottomOutline) 0f else 0.11f)
                                )
                                val focusedBrush = Brush.verticalGradient(
                                    0.00f to Color.White.copy(alpha = if (subtleBottomOutline) 0.36f else 0.39f),
                                    0.36f to Color.White.copy(alpha = if (subtleBottomOutline) 0.13f else 0.19f),
                                    0.82f to Color.White.copy(alpha = if (subtleBottomOutline) 0.015f else 0.22f),
                                    1.00f to Color.White.copy(alpha = if (subtleBottomOutline) 0f else 0.24f)
                                )
                                val restingStroke = Stroke(width = restingStrokePx)
                                val focusedStroke = Stroke(width = focusedStrokePx)

                                onDrawBehind {
                                    val progress = motionState.focusProgress.coerceIn(0f, 1f)
                                    val restAlpha = 1f - progress
                                    if (restAlpha > 0.01f) {
                                        drawRoundRect(
                                            brush = restingBrush,
                                            topLeft = restingTopLeft,
                                            size = restingSize,
                                            cornerRadius = restingRadius,
                                            alpha = restAlpha,
                                            style = restingStroke
                                        )
                                    }
                                    if (progress > 0.01f) {
                                        drawRoundRect(
                                            brush = focusedBrush,
                                            topLeft = focusedTopLeft,
                                            size = focusedSize,
                                            cornerRadius = focusedRadius,
                                            alpha = progress,
                                            style = focusedStroke
                                        )
                                    }
                                }
                            }
                    )
                }

                rimOverlay(focusProgressProvider)
            }
        }

        if (!isDesktop) {
            val showLightBar by remember(motionState) {
                derivedStateOf { motionState.underlineAlpha > 0.001f }
            }
            if (isFocused || showLightBar) {
                TvCardFocusLightBar(
                    alphaProvider = underlineAlphaProvider,
                    expandProvider = underlineExpandProvider,
                    barWidth = lightBarWidth,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 1.dp)
                )
            }
        }
    }
}

/**
 * In-rail frosted Obsidian Glass utility card placed at the end of TV Continue Watching so users
 * can clear playback history organically via D-pad without cluttering the section header.
 */
@Composable
internal fun TvContinueWatchingClearAllCard(
    itemCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scaleMode = LocalCardScaleMode.current
    val reduceMotion = LocalReduceMotion.current
    val cardHeight = CardDimensions.tvShowcaseHeight(scaleMode)
    val cornerRadius = CardDimensions.tvShowcaseCornerRadius(scaleMode)
    val cardShape = RoundedCornerShape(cornerRadius)
    val countLabel = if (itemCount == 1) "1 item" else "$itemCount items"

    if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
        val interaction = remember { MutableInteractionSource() }
        val hovered by interaction.collectIsHoveredAsState()
        var isFocused by remember { mutableStateOf(false) }
        val active = hovered || isFocused
        Box(
            modifier = modifier
                .width(176.dp)
                .height(cardHeight)
                .clip(cardShape)
                .background(
                    if (active) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover
                    else com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground,
                    cardShape
                )
                .border(
                    1.dp,
                    if (active) com.euthopiar.ui.theme.LauncherStyle.BorderActive
                    else com.euthopiar.ui.theme.LauncherStyle.BorderSubtle,
                    cardShape
                )
                .hoverable(interaction)
                .tvClickable(
                    shape = cardShape,
                    focusedScale = 1f,
                    pressScale = 0.985f,
                    focusedBorderWidth = 0.dp,
                    focusedElevation = 0.dp,
                    focusKey = "cw:clear_all",
                    focusFallbackKey = "cw",
                    onFocusChange = { isFocused = it },
                    onClickLabel = "Clear All Continue Watching ($countLabel)",
                    onClick = onClick
                )
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = com.euthopiar.ui.icons.LucideIcons.Delete,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Clear All",
                    style = com.euthopiar.ui.theme.AppTypography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    ),
                    maxLines = 1
                )
                Text(
                    text = countLabel,
                    style = com.euthopiar.ui.theme.AppTypography.bodySmall.copy(
                        fontSize = 12.sp,
                        color = com.euthopiar.ui.theme.LauncherStyle.TextMuted
                    ),
                    maxLines = 1
                )
            }
        }
        return
    }

    var isFocused by remember { mutableStateOf(false) }
    val glassColors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        unfocusedContainer = Color.Transparent,
        focusedContainer = Color.White,
        focusedContentColor = Color(0xFF0B0B0F),
        unfocusedContentColor = Color.White,
        unfocusedBorderAlpha = 0.20f,
        reduceMotion = reduceMotion
    )
    val focusProgressProvider = { glassColors.focusProgress }
    val expandProgress by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = if (reduceMotion || !isFocused) {
            snap()
        } else {
            tween(durationMillis = 190, easing = FastOutSlowInEasing)
        },
        label = "tvClearAllBarExpand"
    )
    val heroMoodColor = rememberHeroMoodGlassColor(label = "tvClearAllMood")
    val isAmoled = LocalAmoledMode.current
    val obsidianGlassGradient = remember(heroMoodColor, isAmoled) {
        val topColor = GlassDefaults.resolveHeroMoodObsidianTint(
            moodColor = heroMoodColor,
            baseObsidian = if (isAmoled) Color(0xFF06070B) else Color(0xFF141822),
            isAmoled = isAmoled,
            blendAmount = 0.42f
        ).copy(alpha = if (isAmoled) 0.90f else 0.86f)
        val bottomColor = GlassDefaults.resolveHeroMoodObsidianTint(
            moodColor = heroMoodColor,
            baseObsidian = if (isAmoled) Color(0xFF030406) else Color(0xFF0B0E14),
            isAmoled = isAmoled,
            blendAmount = 0.34f
        ).copy(alpha = if (isAmoled) 0.95f else 0.92f)
        Brush.verticalGradient(
            0.00f to topColor,
            1.00f to bottomColor
        )
    }

    Column(
        modifier = modifier
            .width(176.dp)
            .zIndex(if (isFocused) 2f else 0f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                .tvClickable(
                    shape = cardShape,
                    focusedScale = EuthopiarMotionTokens.MediaCardFocusScale,
                    pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                    focusedBorderWidth = 0.dp,
                    focusedElevation = 8.dp,
                    focusKey = "cw:clear_all",
                    focusFallbackKey = "cw",
                    onFocusChange = { isFocused = it },
                    onClickLabel = "Clear All Continue Watching ($countLabel)",
                    onClick = onClick
                )
                .semantics {
                    this.contentDescription = "Clear All Continue Watching ($countLabel)"
                }
                .clip(cardShape)
                .background(obsidianGlassGradient, cardShape)
                .background(Color.White.copy(alpha = glassColors.focusProgress), cardShape)
                .drawBehind {
                    val p = glassColors.focusProgress
                    val borderFade = (1f - p).coerceIn(0f, 1f)
                    if (borderFade > 0.01f) {
                        val radiusPx = cornerRadius.toPx()
                        val cr = CornerRadius(radiusPx, radiusPx)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0.00f to Color.White.copy(alpha = 0.28f * borderFade),
                                0.55f to Color.White.copy(alpha = 0.12f * borderFade),
                                1.00f to Color.White.copy(alpha = 0.06f * borderFade)
                            ),
                            cornerRadius = cr,
                            style = Stroke(width = 0.75.dp.toPx())
                        )
                        val streakInset = 22.dp.toPx()
                        if (size.width > streakInset * 2f) {
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.34f * borderFade),
                                        Color.Transparent
                                    ),
                                    startX = streakInset,
                                    endX = size.width - streakInset
                                ),
                                start = Offset(streakInset, 0.8.dp.toPx()),
                                end = Offset(size.width - streakInset, 0.8.dp.toPx()),
                                strokeWidth = 0.75.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            val p = glassColors.focusProgress
            val medallionFill = lerp(
                Color.White.copy(alpha = 0.09f),
                Color(0xFFB91C1C).copy(alpha = 0.11f),
                p
            )
            val medallionBorder = lerp(
                Color.White.copy(alpha = 0.20f),
                Color(0xFFB91C1C).copy(alpha = 0.24f),
                p
            )
            val iconTint = lerp(Color.White, Color(0xFFB91C1C), p)
            val titleTint = glassColors.contentColor
            val subtitleTint = lerp(Color.White.copy(alpha = 0.68f), Color(0xFF475569), p)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(medallionFill)
                        .border(0.6.dp, medallionBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Clear All",
                        fontFamily = AppFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = titleTint,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                    Text(
                        text = "Remove $countLabel",
                        fontFamily = AppFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = subtitleTint,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            fontFeatureSettings = "tnum",
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))
        TvCardFocusLightBar(
            alphaProvider = focusProgressProvider,
            expandProvider = { 0.48f + 0.52f * expandProgress },
            barWidth = 64.dp
        )
    }
}

/**
 * Shared tapered under-card focus light beam & soft ambient aura used beneath focused
 * 16:9 media cards and in-rail TV utility cards.
 */
@Composable
internal fun TvCardFocusLightBar(
    alphaProvider: () -> Float,
    expandProvider: () -> Float,
    modifier: Modifier = Modifier,
    barWidth: Dp = 96.dp
) {
    val haloWidth = barWidth * 1.48f
    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = alphaProvider()
                scaleX = expandProvider()
            }
            .width(haloWidth)
            .height(9.dp)
            .drawWithCache {
                val haloBrush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = size.width * 0.5f
                )
                val barW = barWidth.toPx().coerceAtMost(size.width)
                val barH = 3.dp.toPx()
                val barLeft = (size.width - barW) * 0.5f
                val barTop = (size.height - barH) * 0.5f
                val barBrush = Brush.horizontalGradient(
                    0.00f to Color.Transparent,
                    0.16f to Color.White.copy(alpha = 0.65f),
                    0.50f to Color.White,
                    0.84f to Color.White.copy(alpha = 0.65f),
                    1.00f to Color.Transparent,
                    startX = barLeft,
                    endX = barLeft + barW
                )
                val barRadius = CornerRadius(barH * 0.5f, barH * 0.5f)
                onDrawBehind {
                    if (alphaProvider() > 0.01f) {
                        drawOval(brush = haloBrush)
                        drawRoundRect(
                            brush = barBrush,
                            topLeft = Offset(barLeft, barTop),
                            size = Size(barW, barH),
                            cornerRadius = barRadius
                        )
                    }
                }
            }
    )
}
