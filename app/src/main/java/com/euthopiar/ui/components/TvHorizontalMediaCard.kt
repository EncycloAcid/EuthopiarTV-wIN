package com.euthopiar.ui.components

import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.bitmapConfig
import coil3.request.crossfade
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
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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

private val tvEnrichmentSemaphore = Semaphore(permits = 4)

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

private fun TvCardMediaEnrichment.needsNetworkResolution(): Boolean =
    logoUrl.isNullOrBlank() ||
        backdropUrl.isNullOrBlank() ||
        synopsis.isNullOrBlank() ||
        rating.isNullOrBlank()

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
    return resolveAndCacheTvCardEnrichment(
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

    LaunchedEffect(cacheKey, enabled) {
        if (!enabled || !enrichment.needsNetworkResolution()) return@LaunchedEffect
        // Defer briefly during rapid rail scrolling so transient off-screen cards cancel before hitting network.
        delay(90L)
        enrichment = resolveAndCacheTvCardEnrichment(
            item = item,
            cleanTitle = cleanTitle,
            isTv = isTv,
            cacheKey = cacheKey,
            seed = enrichment
        )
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
    val reduceMotion = LocalReduceMotion.current

    var animAlphaState: State<Float>? = null
    var animScaleState: State<Float>? = null
    if (isFocused && tag is TvCardNotchTag.InCinemas && !reduceMotion) {
        val pulse = rememberInfiniteTransition(label = "tvCardInCinemasBeacon")
        animAlphaState = pulse.animateFloat(
            initialValue = 0.62f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "beaconAlpha"
        )
        animScaleState = pulse.animateFloat(
            initialValue = 0.90f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "beaconScale"
        )
    }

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
                            .graphicsLayer {
                                val s = animScaleState?.value ?: 1f
                                scaleX = s
                                scaleY = s
                                alpha = animAlphaState?.value ?: 1f
                            }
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
    focusedScale: Float = 1.085f,
    focusKey: String? = null,
    subtleBottomOutline: Boolean = false,
    leftFocusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    onFocusChange: ((Boolean) -> Unit)? = null
) {
    val density = LocalDensity.current
    val context = LocalContext.current

    var metadataHeightPx by remember { mutableIntStateOf(0) }
    var logoHeightPx by remember { mutableIntStateOf(0) }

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
    var isCardFocused by remember { mutableStateOf(false) }
    val targetArtworkWidthPx = with(density) { (cardWidth * 1.1f).toPx().roundToInt() }
    val targetArtworkHeightPx = with(density) { (cardHeight * 1.1f).toPx().roundToInt() }
    val artworkRequest = remember(context, artworkUrl, targetArtworkWidthPx, targetArtworkHeightPx) {
        artworkUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(targetArtworkWidthPx, targetArtworkHeightPx)
                .precision(Precision.INEXACT)
                .crossfade(220)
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
                .bitmapConfig(Bitmap.Config.ARGB_8888)
                .crossfade(true)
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

        // 3. Focused deepened obsidian atmospheric scrim (pure GPU alpha)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = focusProgressProvider() }
                .background(focusedVerticalScrimBrush)
                .background(focusedLeftScrimBrush)
        )

            // 5. Focused Metadata + Synopsis / Hero-style Continue Watching Progress Block
            // Only composed while card is focused or fading out (~60% fewer Compose nodes per rail at rest).
            val showFocusedMetadata by remember(focusProgressProvider) {
                derivedStateOf { isCardFocused || focusProgressProvider() > 0.01f }
            }
            if (showFocusedMetadata) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .onSizeChanged { metadataHeightPx = it.height }
                    .graphicsLayer {
                        val progress = focusProgressProvider()
                        val logoLiftProgress = (progress / 0.45f).coerceIn(0f, 1f)
                        alpha = ((progress - 0.45f) / 0.55f).coerceIn(0f, 1f)
                        translationY = (1f - logoLiftProgress) * metadataRisePx
                    }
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
            } // if (showFocusedMetadata)

            // 6. Bottom-left Custom ClearLogo (or crisp editorial wordmark) shifting cleanly up on focus
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, end = 14.dp, bottom = restingBottomPad)
                    .onSizeChanged { logoHeightPx = it.height }
                    .graphicsLayer {
                        val logoLiftProgress = (focusProgressProvider() / 0.45f).coerceIn(0f, 1f)
                        val effectiveMetaPx = if (metadataHeightPx > 0) {
                            metadataHeightPx + logoGapPx
                        } else {
                            fallbackLiftPx
                        }
                        val maxAllowedLiftPx = (cardHeightPx - notchSafeTopPx - logoHeightPx - restingBottomPadPx)
                            .coerceAtLeast(0f)
                        val liftPx = minOf(effectiveMetaPx, maxAllowedLiftPx)
                        translationY = -liftPx * logoLiftProgress
                    }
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

internal val TV_CARD_GUTTER_HEIGHT = 18.dp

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
    focusedScale: Float = 1.085f,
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
    val reduceMotion = LocalReduceMotion.current
    val isAmoled = LocalAmoledMode.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPointerPressed by interactionSource.collectIsPressedAsState()

    var isFocused by remember { mutableStateOf(false) }
    var isKeyPressed by remember { mutableStateOf(false) }
    var longPressConsumed by remember { mutableStateOf(false) }

    val isPressed = isPointerPressed || isKeyPressed

    val cardScaleState = animateFloatAsState(
        targetValue = when {
            isPressed -> 0.965f
            isFocused -> focusedScale
            else -> 1f
        },
        animationSpec = if (reduceMotion) {
            snap()
        } else if (isPressed) {
            spring(dampingRatio = 0.78f, stiffness = 620f)
        } else {
            spring(dampingRatio = 0.78f, stiffness = 420f)
        },
        label = "tvCardScale"
    )

    val focusProgressState = animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = if (reduceMotion) {
            snap()
        } else if (isFocused) {
            tween(durationMillis = 220, easing = FastOutSlowInEasing)
        } else {
            tween(durationMillis = 160, easing = FastOutSlowInEasing)
        },
        label = "tvCardFocusProgress"
    )

    val underlineAlphaState = animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = if (!isFocused || reduceMotion) snap() else tween(150, easing = FastOutSlowInEasing),
        label = "tvCardUnderlineAlpha"
    )

    val underlineExpandState = animateFloatAsState(
        targetValue = if (isFocused) 1f else 0.16f,
        animationSpec = if (!isFocused || reduceMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.76f, stiffness = 480f)
        },
        label = "tvCardUnderlineExpand"
    )

    val focusProgressProvider = remember(focusProgressState) { { focusProgressState.value } }
    val underlineAlphaProvider = remember(underlineAlphaState) { { underlineAlphaState.value } }
    val underlineExpandProvider = remember(underlineExpandState) { { underlineExpandState.value } }

    val cardShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val cornerRadiusPx = with(density) { cornerRadius.toPx() }

    Box(
        modifier = modifier
            .width(cardWidth)
            .height(cardHeight + TV_CARD_GUTTER_HEIGHT)
            .zIndex(if (isFocused) 10f else 0f)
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
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = contentDescription,
                    onLongClick = onLongClick,
                    onClick = onClick
                )
        ) {
            if (!isAmoled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val w = size.width
                            val h = size.height
                            val unitR = 100f
                            val shadowInk = Color(0xFF020307)

                            fun gaussianBrush(center: Offset): Brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.00f to shadowInk,
                                    0.24f to shadowInk.copy(alpha = 0.70f),
                                    0.48f to shadowInk.copy(alpha = 0.32f),
                                    0.70f to shadowInk.copy(alpha = 0.10f),
                                    0.88f to shadowInk.copy(alpha = 0.022f),
                                    1.00f to Color.Transparent
                                ),
                                center = center,
                                radius = unitR
                            )

                            val floorCenter = Offset(w * 0.50f, h * 0.90f)
                            val leftLobeCenter = Offset(w * 0.35f, h * 0.62f)
                            val rightLobeCenter = Offset(w * 0.68f, h * 0.54f)
                            val contactCenter = Offset(w * 0.50f, h * 0.97f)

                            val floorBrush = gaussianBrush(floorCenter)
                            val leftLobeBrush = gaussianBrush(leftLobeCenter)
                            val rightLobeBrush = gaussianBrush(rightLobeCenter)
                            val contactBrush = gaussianBrush(contactCenter)

                            val floorRx = w * 0.56f
                            val floorRy = (h * 0.22f).coerceAtLeast(16.dp.toPx())
                            val leftRx = w * 0.41f
                            val leftRy = h * 0.49f
                            val rightRx = w * 0.38f
                            val rightRy = h * 0.48f
                            val contactRx = w * 0.46f
                            val contactRy = 9.dp.toPx()

                            onDrawBehind {
                                val fp = focusProgressState.value
                                val liftSpread = 1f + (0.07f * fp)

                                // Single resting contact shadow always drawn; 3 wide lift lobes activate only on focus
                                withTransform({
                                    scale(
                                        scaleX = (contactRx * liftSpread) / unitR,
                                        scaleY = contactRy / unitR,
                                        pivot = contactCenter
                                    )
                                }) {
                                    drawCircle(
                                        brush = contactBrush,
                                        radius = unitR,
                                        center = contactCenter,
                                        alpha = 0.18f + 0.24f * fp
                                    )
                                }

                                if (fp > 0.01f) {
                                    withTransform({
                                        scale(
                                            scaleX = (floorRx * liftSpread) / unitR,
                                            scaleY = (floorRy * liftSpread) / unitR,
                                            pivot = floorCenter
                                        )
                                    }) {
                                        drawCircle(
                                            brush = floorBrush,
                                            radius = unitR,
                                            center = floorCenter,
                                            alpha = 0.22f + 0.34f * fp
                                        )
                                    }

                                    withTransform({
                                        scale(
                                            scaleX = (leftRx * liftSpread) / unitR,
                                            scaleY = (leftRy * liftSpread) / unitR,
                                            pivot = leftLobeCenter
                                        )
                                    }) {
                                        drawCircle(
                                            brush = leftLobeBrush,
                                            radius = unitR,
                                            center = leftLobeCenter,
                                            alpha = 0.12f + 0.20f * fp
                                        )
                                    }

                                    withTransform({
                                        scale(
                                            scaleX = (rightRx * liftSpread) / unitR,
                                            scaleY = (rightRy * liftSpread) / unitR,
                                            pivot = rightLobeCenter
                                        )
                                    }) {
                                        drawCircle(
                                            brush = rightLobeBrush,
                                            radius = unitR,
                                            center = rightLobeCenter,
                                            alpha = 0.09f + 0.17f * fp
                                        )
                                    }
                                }
                            }
                        }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = cardScaleState.value
                        scaleX = scale
                        scaleY = scale
                        shadowElevation = 0f
                        shape = cardShape
                        clip = true
                    }
                    .background(SurfaceLow)
            ) {
                content(focusProgressProvider)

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
                                val progress = focusProgressState.value.coerceIn(0f, 1f)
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

                rimOverlay(focusProgressProvider)
            }
        }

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
                    focusedScale = 1.06f,
                    pressScale = 0.965f,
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
