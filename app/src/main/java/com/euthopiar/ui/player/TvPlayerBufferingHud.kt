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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun rememberTvCleanListBringIntoViewSpec(topClearancePx: Float): BringIntoViewSpec {
    return remember(topClearancePx) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                val trailingTarget = (containerSize - 24f).coerceAtLeast(topClearancePx + 1f)
                return when {
                    size <= 0f -> 0f
                    offset < topClearancePx -> offset - topClearancePx
                    offset + size > trailingTarget -> (offset + size) - trailingTarget
                    else -> 0f
                }
            }
        }
    }
}

@Immutable
data class TvHudPanelFocusHandles(
    val audio: FocusRequester = FocusRequester(),
    val subtitles: FocusRequester = FocusRequester(),
    val video: FocusRequester = FocusRequester(),
    val xray: FocusRequester = FocusRequester(),
    val sources: FocusRequester = FocusRequester(),
    val episodes: FocusRequester = FocusRequester(),
    val settings: FocusRequester = FocusRequester()
) {
    fun requesterFor(panel: PlayerSidePanelType): FocusRequester? = when (panel) {
        PlayerSidePanelType.AUDIO, PlayerSidePanelType.AUDIO_SUBTITLES -> audio
        PlayerSidePanelType.SUBTITLES -> subtitles
        PlayerSidePanelType.VIDEO -> video
        PlayerSidePanelType.XRAY -> xray
        PlayerSidePanelType.SOURCES, PlayerSidePanelType.VIDEO_QUALITY -> sources
        PlayerSidePanelType.EPISODES -> episodes
        PlayerSidePanelType.SETTINGS, PlayerSidePanelType.SPEED, PlayerSidePanelType.SLEEP_TIMER -> settings
        PlayerSidePanelType.NONE -> null
    }
}

internal fun resolveEuclideanNearestRequester(
    sourceCenterX: Float?,
    targetCenters: Map<Int, Float>,
    targetRequesters: Map<Int, FocusRequester>,
    fallback: FocusRequester
): FocusRequester {
    if (sourceCenterX == null || targetCenters.isEmpty()) return fallback
    val nearestKey = targetCenters.minByOrNull { (_, cx) -> abs(cx - sourceCenterX) }?.key
    return nearestKey?.let { targetRequesters[it] } ?: fallback
}

internal fun resolveEuclideanNearestRepoRequester(
    sourceCenterX: Float?,
    repoKeysOrder: List<String>,
    repoCenters: Map<String, Float>,
    repoRequesters: Map<String, FocusRequester>,
    fallback: FocusRequester
): FocusRequester {
    if (sourceCenterX == null || repoCenters.isEmpty()) return fallback
    val validEntries = repoKeysOrder.mapNotNull { key ->
        val cx = repoCenters[key]
        val req = repoRequesters[key]
        if (cx != null && req != null) cx to req else null
    }
    return validEntries.minByOrNull { (cx, _) -> abs(cx - sourceCenterX) }?.second ?: fallback
}

/**
 * Shared rich metadata strip featuring the official Home-page IMDb badge, RT score, year, rating & runtime.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TvImdbMetadataRow(
    rating: String?,
    rottenTomatoesRating: String?,
    releaseYear: Int?,
    contentRating: String?,
    runtimeLabel: String?,
    genres: List<String>,
    showGenres: Boolean = true,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val imdbScore = remember(rating) { formatImdbScoreValue(rating) }
    val cleanRt = remember(rottenTomatoesRating) {
        rottenTomatoesRating?.trim()?.takeIf { it.isNotBlank() }?.let { if (it.endsWith("%")) it else "$it%" }
    }
    val textSize = 14.sp
    val badgeHeight = if (compact) 12.5.dp else 14.dp

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        if (imdbScore != null) {
            TvImdbScoreBadgeChip(imdbScore = imdbScore, textSize = textSize, badgeHeight = badgeHeight)
        }
        if (cleanRt != null) {
            TvRottenTomatoesBadgeChip(cleanRt = cleanRt, textSize = textSize, badgeHeight = badgeHeight)
        }
        if (releaseYear != null && releaseYear > 1900) {
            Text(
                text = releaseYear.toString(),
                style = AppTypography.labelMedium.copy(fontSize = textSize, fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.72f)
            )
        }
        if (!contentRating.isNullOrBlank()) {
            Text(
                text = contentRating.trim(),
                style = AppTypography.labelSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = Color.White.copy(alpha = 0.88f),
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .border(HairlineWidth, Color.White.copy(alpha = 0.28f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 6.dp, vertical = 1.5.dp)
            )
        }
        if (!runtimeLabel.isNullOrBlank()) {
            Text(
                text = runtimeLabel.trim(),
                style = AppTypography.labelMedium.copy(fontSize = textSize, fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.72f)
            )
        }
        if (showGenres && genres.isNotEmpty()) {
            Text(
                text = genres.take(3).joinToString(", "),
                style = AppTypography.labelMedium.copy(fontSize = textSize),
                color = Color.White.copy(alpha = 0.56f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun TvImdbScoreBadgeChip(
    imdbScore: String,
    textSize: androidx.compose.ui.unit.TextUnit,
    badgeHeight: Dp
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.testTag("tv_imdb_badge_row")
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_imdb_logo_badge),
            contentDescription = "IMDb",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .height(badgeHeight)
                .aspectRatio(256f / 129f)
        )
        Text(
            text = "$imdbScore/10",
            style = AppTypography.labelMedium.copy(
                fontSize = textSize,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = Color.White
        )
    }
}

@Composable
internal fun TvRottenTomatoesBadgeChip(
    cleanRt: String,
    textSize: androidx.compose.ui.unit.TextUnit,
    badgeHeight: Dp
) {
    val rtColor = remember(cleanRt) {
        val scoreInt = cleanRt.replace("%", "").toIntOrNull() ?: 0
        if (scoreInt >= 60) RottenTomatoesFresh else RottenTomatoesRotten
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_rating_tomato),
            contentDescription = "Rotten Tomatoes",
            tint = rtColor,
            modifier = Modifier.size(badgeHeight)
        )
        Text(
            text = cleanRt,
            style = AppTypography.labelMedium.copy(
                fontSize = textSize,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = Color.White.copy(alpha = 0.90f)
        )
    }
}

@Composable
internal fun TvCinemaActionPill(
    label: String,
    icon: ImageVector?,
    isPrimary: Boolean,
    isSelected: Boolean = false,
    height: Dp = 40.dp,
    horizontalPadding: Dp = 16.dp,
    onFocusChange: ((Boolean) -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = remember { RoundedCornerShape(10.dp) }

    val containerColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isPrimary -> Color.White.copy(alpha = 0.14f)
            isSelected -> Color.White.copy(alpha = 0.14f)
            else -> Color.White.copy(alpha = 0.07f)
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvCinemaPillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.Transparent
            isPrimary || isSelected -> Color.White.copy(alpha = 0.24f)
            else -> Color.White.copy(alpha = 0.10f)
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvCinemaPillBorder"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isFocused -> TvFocusInk
            isPrimary || isSelected -> Color.White
            else -> Color.White.copy(alpha = 0.84f)
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(100),
        label = "tvCinemaPillInk"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(containerColor, shape)
            .border(if (isFocused) 0.dp else HairlineWidth, borderColor, shape)
            .tvClickable(
                shape = shape,
                focusedScale = 1.02f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange?.invoke(focused)
                },
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = AppTypography.labelLarge.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun TvCinemaCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp = 36.dp,
    restingAlpha: Float = 0.08f,
    onFocusChange: ((Boolean) -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }

    val containerColor by animateColorAsState(
        targetValue = if (isFocused) Color.White else Color.White.copy(alpha = restingAlpha),
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvCircleBtnBg"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isFocused) TvFocusInk else Color.White.copy(alpha = 0.86f),
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(100),
        label = "tvCircleBtnInk"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .tvClickable(
                shape = CircleShape,
                focusedScale = 1.05f,
                pressScale = 0.96f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { focused ->
                    isFocused = focused
                    onFocusChange?.invoke(focused)
                },
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconColor,
            modifier = Modifier.size(17.dp)
        )
    }
}

/**
 * Surface 2: Two-Tier TV Buffering Overlay.
 * Tier 1: Rich Cinema Startup Slate (Poster + ClearLogo + Official IMDb Mark + Metadata + Synopsis + Sweep Bar).
 * Tier 2: Minimal dark obsidian mid-playback capsule.
 */
@Composable
fun TvPlayerBufferingOverlay(
    uiState: PlayerUiState,
    hasActiveError: Boolean,
    onSwitchSource: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shouldShow = !uiState.isPrePlaySourceSelectionActive &&
        !hasActiveError &&
        (uiState.isLoading || uiState.isBuffering)

    if (!shouldShow) return

    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val isStartup = !uiState.hasRenderedFirstFrame
    val delayMs = if (isDesktop) 0L else if (isStartup) 4000L else 5000L
    var showSwitchSource by remember(isStartup, uiState.selectedServer?.id) { mutableStateOf(isDesktop) }

    LaunchedEffect(isStartup, uiState.selectedServer?.id, shouldShow) {
        if (delayMs == 0L) {
            showSwitchSource = true
        } else {
            showSwitchSource = false
            delay(delayMs)
            showSwitchSource = true
        }
    }

    if (isStartup) {
        TvBufferingTierOneScreen(
            uiState = uiState,
            showSwitchSource = showSwitchSource,
            onSwitchSource = onSwitchSource,
            onBack = onBack,
            modifier = modifier
        )
    } else {
        TvBufferingTierTwoCapsule(
            uiState = uiState,
            showSwitchSource = showSwitchSource,
            onSwitchSource = onSwitchSource,
            modifier = modifier
        )
    }
}

@Composable
private fun TvBufferingTierOneScreen(
    uiState: PlayerUiState,
    showSwitchSource: Boolean,
    onSwitchSource: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val switchFocusRequester = remember { FocusRequester() }
    val backdropImage = uiState.backdropUrl?.takeIf { it.isNotBlank() } ?: uiState.posterUrl
    val posterImage = uiState.posterUrl?.takeIf { it.isNotBlank() } ?: uiState.backdropUrl

    LaunchedEffect(showSwitchSource) {
        if (showSwitchSource) {
            for (frame in 0 until 6) {
                withFrameNanos { }
                if (runCatching { switchFocusRequester.requestFocus(); true }.getOrDefault(false)) break
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF060609))
            .testTag("tv_buffering_tier_1")
    ) {
        TvBufferingTierOneBackdrop(backdropImage = backdropImage)
        if (com.euthopiar.ui.navigation.NavChrome.desktopChrome && onBack != null) {
            com.euthopiar.ui.components.DesktopBackButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 24.dp, top = 16.dp)
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(34.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .widthIn(max = 860.dp)
                .padding(horizontal = Dimens.TvOverscanPadding)
        ) {
            if (!posterImage.isNullOrBlank()) {
                TvBufferingTierOnePoster(posterImage = posterImage, title = uiState.mediaTitle)
            }
            TvBufferingTierOneDetails(
                uiState = uiState,
                showSwitchSource = showSwitchSource,
                switchFocusRequester = switchFocusRequester,
                onSwitchSource = onSwitchSource,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TvBufferingTierOneBackdrop(backdropImage: String?) {
    if (!backdropImage.isNullOrBlank()) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(backdropImage)
                .size(1280, 720)
                .precision(Precision.INEXACT)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.34f }
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.72f),
                    0.46f to Color.Black.copy(alpha = 0.62f),
                    1.0f to Color.Black.copy(alpha = 0.94f)
                )
            )
    )
}

@Composable
private fun TvBufferingTierOnePoster(posterImage: String, title: String) {
    val posterShape = remember { RoundedCornerShape(14.dp) }
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(posterImage)
            .size(480, 720)
            .precision(Precision.INEXACT)
            .build(),
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .width(156.dp)
            .height(234.dp)
            .clip(posterShape)
            .background(Color(0xFF14141A))
            .border(HairlineWidth, Color.White.copy(alpha = 0.18f), posterShape)
            .testTag("tv_buffering_poster")
    )
}

@Composable
private fun TvBufferingTierOneDetails(
    uiState: PlayerUiState,
    showSwitchSource: Boolean,
    switchFocusRequester: FocusRequester,
    onSwitchSource: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusText = buildBufferingTelemetryLabel(uiState, isStartup = true)
    val epSubtitle = remember(uiState.seasonNumber, uiState.episodeNumber, uiState.episodeTitle) {
        buildEpisodeSubtitleLine(uiState)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier) {
        TvBufferingTitleOrLogo(logoUrl = uiState.logoUrl, mediaTitle = uiState.mediaTitle)
        if (epSubtitle.isNotBlank()) {
            Text(
                text = epSubtitle,
                style = AppTypography.titleSmall.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TvImdbMetadataRow(
            rating = uiState.rating,
            rottenTomatoesRating = uiState.rottenTomatoesRating,
            releaseYear = uiState.releaseYear,
            contentRating = uiState.contentRating,
            runtimeLabel = uiState.runtimeLabel,
            genres = uiState.genres,
            showGenres = true,
            compact = false
        )
        uiState.synopsis?.trim()?.takeIf { it.isNotBlank() }?.let { synopsis ->
            Text(
                text = synopsis,
                style = AppTypography.bodyMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        TvCinemaIndeterminateBar(modifier = Modifier.fillMaxWidth(0.82f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BufferingSpinnerArc(modifier = Modifier.size(16.dp))
            Text(
                text = statusText,
                style = AppTypography.labelMedium.copy(fontSize = 14.sp, fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showSwitchSource) {
            TvCinemaActionPill(
                label = "Switch Source",
                icon = LucideIcons.Refresh,
                isPrimary = true,
                onClick = onSwitchSource,
                modifier = Modifier.padding(top = 4.dp).focusRequester(switchFocusRequester).testTag("tv_buffering_switch_source_pill")
            )
        }
    }
}

@Composable
private fun TvBufferingTitleOrLogo(logoUrl: String?, mediaTitle: String) {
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
            modifier = Modifier.widthIn(max = 360.dp).heightIn(min = 34.dp, max = 68.dp)
        )
    } else {
        Text(
            text = mediaTitle.ifBlank { "Preparing Playback" },
            style = AppTypography.displayHero.copy(fontSize = 32.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold),
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvCinemaIndeterminateBar(modifier: Modifier = Modifier) {
    val reduceMotion = LocalReduceMotion.current
    val frac = if (reduceMotion) {
        0.45f
    } else {
        val transition = rememberInfiniteTransition(label = "tvBufferingSweep")
        val sweep by transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "tvBufferingSweepPos"
        )
        sweep
    }

    Canvas(
        modifier = modifier
            .height(2.5.dp)
            .clip(CircleShape)
    ) {
        val r = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = Color.White.copy(alpha = 0.14f),
            size = size,
            cornerRadius = r
        )
        val segW = size.width * 0.34f
        val startX = (frac * size.width).coerceIn(0f, size.width)
        val endX = ((frac * size.width) + segW).coerceIn(0f, size.width)
        if (endX > startX) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(startX, 0f),
                size = Size(endX - startX, size.height),
                cornerRadius = r
            )
        }
    }
}

@Composable
private fun TvBufferingTierTwoCapsule(
    uiState: PlayerUiState,
    showSwitchSource: Boolean,
    onSwitchSource: () -> Unit,
    modifier: Modifier = Modifier
) {
    val switchFocusRequester = remember { FocusRequester() }
    val statusText = buildBufferingTelemetryLabel(uiState, isStartup = false)

    LaunchedEffect(showSwitchSource) {
        if (showSwitchSource) {
            for (frame in 0 until 6) {
                withFrameNanos { }
                if (runCatching { switchFocusRequester.requestFocus(); true }.getOrDefault(false)) break
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .testTag("tv_buffering_tier_2")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .clip(ShapeFull)
                    .background(Color(0xDC0A0A0E), ShapeFull)
                    .border(0.75.dp, Color.White.copy(alpha = 0.12f), ShapeFull)
                    .padding(horizontal = 20.dp, vertical = 11.dp)
            ) {
                BufferingSpinnerArc(modifier = Modifier.size(17.dp))
                Text(
                    text = statusText,
                    style = AppTypography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = TextPrimary,
                    maxLines = 1
                )
            }

            if (showSwitchSource) {
                TvCinemaActionPill(
                    label = "Switch Source",
                    icon = LucideIcons.Refresh,
                    isPrimary = true,
                    onClick = onSwitchSource,
                    modifier = Modifier
                        .focusRequester(switchFocusRequester)
                        .testTag("tv_rebuffer_switch_source_pill")
                )
            }
        }
    }
}

private fun buildBufferingTelemetryLabel(uiState: PlayerUiState, isStartup: Boolean): String {
    if (uiState.isP2pStream) {
        val phase = uiState.p2pPhaseLabel?.takeIf { it.isNotBlank() } ?: "Streaming P2P"
        val speed = if (uiState.p2pDownloadSpeed > 0L) formatP2pSpeed(uiState.p2pDownloadSpeed) else null
        val peers = "${uiState.p2pPeers} peers, ${uiState.p2pSeeds} seeds"
        val telemetry = listOfNotNull(speed, peers).joinToString("  ")
        return listOfNotNull(phase, telemetry.takeIf { it.isNotBlank() }).joinToString(" · ")
    }
    val serverName = uiState.selectedServer?.let { cleanReleaseTitle(it.serverName) }?.takeIf { it.isNotBlank() }
    val res = uiState.selectedServer?.let { formatResolutionBadge(it) }
    val prefix = if (isStartup) "Connecting" else "Buffering"
    val target = listOfNotNull(serverName, res).joinToString(" ").takeIf { it.isNotBlank() }
    return listOfNotNull(prefix, target).joinToString(" · ")
}

/**
 * Surface 3: Pure minimal cinema TV Player HUD — zero glassmorphism, zero redundant Back button.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvPlayerHudOverlay(
    uiState: PlayerUiState,
    isTvSeries: Boolean,
    showRemainingTime: Boolean,
    onToggleRemainingTime: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenSettings: () -> Unit,
    onScrubStart: (Long) -> Unit,
    onScrubProgress: (Long) -> Unit,
    onScrubEnd: (Long) -> Unit,
    onInteraction: () -> Unit,
    playPauseFocusRequester: FocusRequester,
    scrubberFocusRequester: FocusRequester,
    bottomActionRowFocusRequester: FocusRequester = remember { FocusRequester() },
    panelFocusHandles: TvHudPanelFocusHandles = remember { TvHudPanelFocusHandles() },
    timelineProvider: () -> TvPlaybackTimeline = {
        TvPlaybackTimeline(
            currentPositionMs = uiState.currentPositionMs,
            bufferedPositionMs = uiState.bufferedPositionMs,
            durationMs = uiState.durationMs,
            isScrubbing = uiState.isScrubbing,
            scrubPositionMs = uiState.scrubPositionMs
        )
    },
    onScrubSettle: (Long) -> Unit = onScrubEnd,
    onOpenVideo: () -> Unit = {},
    onOpenXRay: () -> Unit = {},
    videoPictureSettings: VideoPictureSettings = VideoPictureSettings.DEFAULT,
    desktopVolume: Float = 1f,
    onVolumeChange: (Float) -> Unit = {},
    onToggleMute: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val visible = uiState.controlsVisible &&
        !uiState.isPrePlaySourceSelectionActive &&
        uiState.activeSidePanel != PlayerSidePanelType.EPISODES
    val reduceMotion = LocalReduceMotion.current
    val hasTimeline = !uiState.isLiveStream && uiState.durationMs > 0L

    Box(modifier = modifier.fillMaxSize()) {
        PlayerTopGradient(visible = visible, modifier = Modifier.align(Alignment.TopCenter))
        PlayerBottomGradient(visible = visible, modifier = Modifier.align(Alignment.BottomCenter))

        AnimatedVisibility(
            visible = visible,
            enter = if (reduceMotion) fadeIn(snap()) else fadeIn(tween(220, easing = HudEnterEasing)) +
                slideInVertically(tween(220, easing = HudEnterEasing)) { -it / 4 },
            exit = if (reduceMotion) fadeOut(snap()) else fadeOut(tween(Motion.DurationHudExit, easing = HudExitEasing)) +
                slideOutVertically(tween(Motion.DurationHudExit, easing = HudExitEasing)) { -it / 4 },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            TvPlayerTopHeaderBar(uiState = uiState, isTvSeries = isTvSeries, onBack = onBack)
        }

        AnimatedVisibility(
            visible = visible,
            enter = if (reduceMotion) fadeIn(snap()) else fadeIn(tween(240, easing = HudEnterEasing)) +
                slideInVertically(tween(240, easing = HudEnterEasing)) { it / 4 },
            exit = if (reduceMotion) fadeOut(snap()) else fadeOut(tween(Motion.DurationHudExit, easing = HudExitEasing)) +
                slideOutVertically(tween(Motion.DurationHudExit, easing = HudExitEasing)) { it / 4 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            TvPlayerBottomCinemaBar(
                uiState = uiState,
                isTvSeries = isTvSeries,
                showRemainingTime = showRemainingTime,
                hasTimeline = hasTimeline,
                playPauseFocusRequester = playPauseFocusRequester,
                scrubberFocusRequester = scrubberFocusRequester,
                bottomActionRowFocusRequester = bottomActionRowFocusRequester,
                panelFocusHandles = panelFocusHandles,
                timelineProvider = timelineProvider,
                onToggleRemainingTime = onToggleRemainingTime,
                onTogglePlayPause = onTogglePlayPause,
                onNextEpisode = onNextEpisode,
                onOpenAudio = onOpenAudio,
                onOpenSubtitles = onOpenSubtitles,
                onOpenVideo = onOpenVideo,
                onOpenXRay = onOpenXRay,
                videoPictureSettings = videoPictureSettings,
                desktopVolume = desktopVolume,
                onVolumeChange = onVolumeChange,
                onToggleMute = onToggleMute,
                onOpenSources = onOpenSources,
                onOpenEpisodes = onOpenEpisodes,
                onOpenSettings = onOpenSettings,
                onScrubStart = onScrubStart,
                onScrubProgress = onScrubProgress,
                onScrubSettle = onScrubSettle,
                onScrubEnd = onScrubEnd,
                onInteraction = onInteraction
            )
        }
    }
}

@Composable
private fun TvPlayerTopHeaderBar(
    uiState: PlayerUiState,
    isTvSeries: Boolean,
    onBack: (() -> Unit)? = null
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val clearRightChrome = isDesktop && !com.euthopiar.ui.navigation.NavChrome.isWindowFullscreen
    val chipShape = remember { RoundedCornerShape(8.dp) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = if (isDesktop) 24.dp else Dimens.TvOverscanPadding,
                end = if (clearRightChrome) 136.dp else Dimens.TvOverscanPadding,
                top = if (isDesktop) 16.dp else Dimens.TvOverscanPadding,
                bottom = Dimens.TvOverscanPadding
            )
            .testTag("tv_player_top_header")
    ) {
        if (isDesktop && onBack != null) {
            com.euthopiar.ui.components.DesktopBackButton(onClick = onBack)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
            Text(
                text = uiState.mediaTitle.ifBlank { "Now Playing" },
                style = AppTypography.titleLarge.copy(
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.3).sp,
                    shadow = TvHudTextShadow
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val metaParts = buildList {
                if (isTvSeries && uiState.seasonNumber != null && uiState.episodeNumber != null) {
                    add("S${uiState.seasonNumber}E${uiState.episodeNumber}")
                }
                val episodeLabel = uiState.episodeTitle?.takeIf { it.isNotBlank() }
                val sourceLabel = uiState.selectedServer?.let { server ->
                    cleanReleaseTitle(server.serverName).ifBlank { uiState.providerName }
                }?.takeIf { it.isNotBlank() }
                if (episodeLabel != null) {
                    add(episodeLabel)
                } else if (sourceLabel != null) {
                    add(sourceLabel)
                }
            }.take(2)
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" · "),
                    style = AppTypography.labelMedium.copy(fontSize = 14.sp, fontFeatureSettings = "tnum", shadow = TvHudTextShadow),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        PlayerFormatBadges(formatInfo = uiState.mediaFormatInfo, visible = uiState.mediaFormatInfo.hasAnyBadge)
        val remainingSleep = uiState.sleepTimerRemainingSeconds
        if (remainingSleep != null && remainingSleep > 0) {
            val mins = (remainingSleep / 60).coerceAtLeast(1)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(chipShape)
                    .background(Color.White.copy(alpha = 0.14f), chipShape)
                    .border(HairlineWidth, Color.White.copy(alpha = 0.20f), chipShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(imageVector = LucideIcons.Schedule, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Text(text = "${mins}m", style = AppTypography.labelSmall.copy(fontSize = 14.sp, fontFeatureSettings = "tnum"), color = Color.White)
            }
        }
    }
}

@Composable
private fun TvPlayerBottomCinemaBar(
    uiState: PlayerUiState,
    isTvSeries: Boolean,
    showRemainingTime: Boolean,
    hasTimeline: Boolean,
    playPauseFocusRequester: FocusRequester,
    scrubberFocusRequester: FocusRequester,
    bottomActionRowFocusRequester: FocusRequester,
    panelFocusHandles: TvHudPanelFocusHandles,
    timelineProvider: () -> TvPlaybackTimeline,
    onToggleRemainingTime: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenVideo: () -> Unit,
    onOpenXRay: () -> Unit,
    videoPictureSettings: VideoPictureSettings,
    desktopVolume: Float,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenSettings: () -> Unit,
    onScrubStart: (Long) -> Unit,
    onScrubProgress: (Long) -> Unit,
    onScrubSettle: (Long) -> Unit,
    onScrubEnd: (Long) -> Unit,
    onInteraction: () -> Unit
) {
    val timecodeFocusRequester = remember { FocusRequester() }
    val bottomHoverInteraction = remember { MutableInteractionSource() }
    val isBottomHovered by bottomHoverInteraction.collectIsHoveredAsState()

    // Keep desktop HUD alive while cursor rests on the scrubber or bottom controls.
    LaunchedEffect(isBottomHovered) {
        if (com.euthopiar.ui.navigation.NavChrome.desktopChrome && isBottomHovered) {
            while (true) {
                onInteraction()
                delay(1_500L)
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) Modifier.hoverable(bottomHoverInteraction) else Modifier)
            .padding(horizontal = Dimens.TvOverscanPadding, vertical = Dimens.TvOverscanPadding)
            .testTag("tv_player_bottom_hud")
    ) {
        TvPlayerLogoTimecodeHeaderRow(
            logoUrl = uiState.logoUrl,
            mediaTitle = uiState.mediaTitle,
            isLiveStream = uiState.isLiveStream,
            showRemainingTime = showRemainingTime,
            hasTimeline = hasTimeline,
            timecodeFocusRequester = timecodeFocusRequester,
            scrubberFocusRequester = scrubberFocusRequester,
            bottomActionRowFocusRequester = bottomActionRowFocusRequester,
            timelineProvider = timelineProvider,
            onInteraction = onInteraction,
            onToggleRemainingTime = onToggleRemainingTime
        )
        if (hasTimeline) {
            TvPlayerFocusableScrubber(
                timelineProvider = timelineProvider,
                focusRequester = scrubberFocusRequester,
                upFocusRequester = timecodeFocusRequester,
                downFocusRequester = bottomActionRowFocusRequester,
                onScrubStart = onScrubStart,
                onScrubProgress = onScrubProgress,
                onScrubSettle = onScrubSettle,
                onScrubEnd = onScrubEnd,
                onInteraction = onInteraction
            )
        }
        TvPlayerBottomActionRow(
            isPlaying = uiState.isPlaying,
            isLiveStream = uiState.isLiveStream,
            isTvSeries = isTvSeries,
            hasNextEpisode = uiState.hasNextEpisode,
            activeSidePanel = uiState.activeSidePanel,
            selectedServer = uiState.selectedServer,
            rowFocusRequester = bottomActionRowFocusRequester,
            playPauseFocusRequester = playPauseFocusRequester,
            timecodeFocusRequester = timecodeFocusRequester,
            upFocusRequester = if (hasTimeline) scrubberFocusRequester else null,
            panelFocusHandles = panelFocusHandles,
            onTogglePlayPause = { onInteraction(); onTogglePlayPause() },
            onNextEpisode = { onInteraction(); onNextEpisode() },
            onOpenAudio = { onInteraction(); onOpenAudio() },
            onOpenSubtitles = { onInteraction(); onOpenSubtitles() },
            onOpenVideo = { onInteraction(); onOpenVideo() },
            onOpenXRay = { onInteraction(); onOpenXRay() },
            videoPictureSettings = videoPictureSettings,
            desktopVolume = desktopVolume,
            onVolumeChange = { onInteraction(); onVolumeChange(it) },
            onToggleMute = { onInteraction(); onToggleMute() },
            onOpenSources = { onInteraction(); onOpenSources() },
            onOpenEpisodes = { onInteraction(); onOpenEpisodes() },
            onOpenSettings = { onInteraction(); onOpenSettings() },
            onInteraction = onInteraction
        )
    }
}

@Composable
private fun TvPlayerLogoTimecodeHeaderRow(
    logoUrl: String?,
    mediaTitle: String,
    isLiveStream: Boolean,
    showRemainingTime: Boolean,
    hasTimeline: Boolean,
    timecodeFocusRequester: FocusRequester,
    scrubberFocusRequester: FocusRequester,
    bottomActionRowFocusRequester: FocusRequester,
    timelineProvider: () -> TvPlaybackTimeline,
    onInteraction: () -> Unit,
    onToggleRemainingTime: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (!logoUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(logoUrl)
                    .size(320, 96)
                    .precision(Precision.INEXACT)
                    .transformations(TrimTransparentTransformation.Default)
                    .build(),
                contentDescription = mediaTitle,
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                modifier = Modifier.widthIn(max = 176.dp).height(26.dp)
            )
        } else {
            Spacer(modifier = Modifier.width(1.dp))
        }
        if (isLiveStream) {
            Text(
                text = "LIVE",
                style = AppTypography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, shadow = TvHudTextShadow),
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFE50914))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        } else {
            TvHudTimecodePill(
                showRemainingTime = showRemainingTime,
                timelineProvider = timelineProvider,
                focusRequester = timecodeFocusRequester,
                downFocusRequester = if (hasTimeline) scrubberFocusRequester else bottomActionRowFocusRequester,
                onFocusChange = { if (it) onInteraction() },
                onClick = { onInteraction(); onToggleRemainingTime() }
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvHudTimecodePill(
    showRemainingTime: Boolean,
    timelineProvider: () -> TvPlaybackTimeline,
    focusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val timeline = timelineProvider()
    val effectivePos = if (timeline.isScrubbing) timeline.scrubPositionMs else timeline.currentPositionMs
    val forceHours = timeline.durationMs >= 3_600_000L
    val totalStr = formatTimecode(timeline.durationMs, forceHours = forceHours)
    val labelText = if (showRemainingTime && timeline.durationMs > 0L) {
        "-${formatTimecode((timeline.durationMs - effectivePos).coerceAtLeast(0L), forceHours = forceHours)}"
    } else {
        "${formatTimecode(effectivePos, forceHours = forceHours)} / $totalStr"
    }
    var isFocused by remember { mutableStateOf(false) }
    val pillShape = remember { RoundedCornerShape(8.dp) }

    Text(
        text = labelText,
        style = AppTypography.timeLabel.copy(
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
            shadow = if (isFocused) null else TvHudTextShadow
        ),
        color = if (isFocused) TvFocusInk else Color.White.copy(alpha = 0.88f),
        modifier = Modifier
            .testTag("tv_hud_timecode_pill")
            .focusRequester(focusRequester)
            .clip(pillShape)
            .background(if (isFocused) Color.White else Color.Transparent, pillShape)
            .focusProperties {
                up = FocusRequester.Cancel
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
                down = downFocusRequester
            }
            .tvClickable(
                shape = pillShape,
                focusedScale = 1.03f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it; onFocusChange(it) },
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvPlayerFocusableScrubber(
    timelineProvider: () -> TvPlaybackTimeline,
    focusRequester: FocusRequester,
    upFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onScrubStart: (Long) -> Unit,
    onScrubProgress: (Long) -> Unit,
    onScrubSettle: (Long) -> Unit,
    onScrubEnd: (Long) -> Unit,
    onInteraction: () -> Unit
) {
    val timeline = timelineProvider()
    var isFocused by remember { mutableStateOf(false) }
    var isPointerDragging by remember { mutableStateOf(false) }
    var trackWidthPx by remember { mutableIntStateOf(0) }
    val hoverInteraction = remember { MutableInteractionSource() }
    val isHovered by hoverInteraction.collectIsHoveredAsState()
    val safeDuration = timeline.durationMs.coerceAtLeast(1L)
    val latestDuration by rememberUpdatedState(safeDuration)
    val latestOnStart by rememberUpdatedState(onScrubStart)
    val latestOnProgress by rememberUpdatedState(onScrubProgress)
    val latestOnEnd by rememberUpdatedState(onScrubEnd)
    val latestOnInteraction by rememberUpdatedState(onInteraction)

    val displayPos = if (timeline.isScrubbing) timeline.scrubPositionMs else timeline.currentPositionMs
    val progressFraction = (displayPos.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val bufferedFraction = (timeline.bufferedPositionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val activeTrack = isFocused || isHovered || isPointerDragging || timeline.isScrubbing

    fun xToMs(x: Float): Long {
        val w = trackWidthPx
        val dur = latestDuration
        if (w <= 0) return displayPos
        val frac = (x / w.toFloat()).coerceIn(0f, 1f)
        return (frac * dur.toDouble()).toLong().coerceIn(0L, dur)
    }

    LaunchedEffect(isFocused, isPointerDragging) {
        if (!isFocused && !isHovered && !isPointerDragging && timeline.isScrubbing) {
            onScrubEnd(timeline.scrubPositionMs)
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .onSizeChanged { trackWidthPx = it.width }
            .hoverable(hoverInteraction)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPointerDragging = true
                    var targetMs = xToMs(down.position.x)
                    latestOnInteraction()
                    latestOnStart(targetMs)
                    latestOnProgress(targetMs)
                    try {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Main)
                            val change = ev.changes.firstOrNull() ?: break
                            targetMs = xToMs(change.position.x)
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            latestOnInteraction()
                            latestOnProgress(targetMs)
                        }
                    } finally {
                        isPointerDragging = false
                        latestOnInteraction()
                        latestOnEnd(targetMs)
                    }
                }
            }
            .focusRequester(focusRequester)
            .focusProperties { up = upFocusRequester; down = downFocusRequester }
            .onFocusChanged { focused ->
                isFocused = focused.isFocused
                if (focused.isFocused) onInteraction()
            }
            .onKeyEvent { event ->
                handleTvScrubberKeyEvent(
                    event = event,
                    timelineProvider = timelineProvider,
                    safeDuration = safeDuration,
                    onScrubStart = onScrubStart,
                    onScrubProgress = onScrubProgress,
                    onScrubSettle = onScrubSettle,
                    onScrubEnd = onScrubEnd,
                    onInteraction = onInteraction
                )
            }
            .focusable()
            .testTag("tv_player_scrubber")
    ) {
        TvScrubberTrackCanvas(
            isFocused = activeTrack,
            isScrubbing = timeline.isScrubbing,
            progressFraction = progressFraction,
            bufferedFraction = bufferedFraction
        )
        if (activeTrack) {
            TvScrubberSeekTooltip(
                displayPos = displayPos,
                currentPositionMs = timeline.currentPositionMs,
                safeDuration = safeDuration,
                isScrubbing = timeline.isScrubbing,
                progressFraction = progressFraction,
                modifier = Modifier.align(BiasAlignment((progressFraction * 2f - 1f).coerceIn(-0.88f, 0.88f), -1.0f))
            )
        }
    }
}

private fun handleTvScrubberKeyEvent(
    event: androidx.compose.ui.input.key.KeyEvent,
    timelineProvider: () -> TvPlaybackTimeline,
    safeDuration: Long,
    onScrubStart: (Long) -> Unit,
    onScrubProgress: (Long) -> Unit,
    onScrubSettle: (Long) -> Unit,
    onScrubEnd: (Long) -> Unit,
    onInteraction: () -> Unit
): Boolean {
    val isLeft = event.key == Key.DirectionLeft || event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT
    val isRight = event.key == Key.DirectionRight || event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_RIGHT
    val isCenter = event.key == Key.DirectionCenter || event.key == Key.Enter ||
        event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
        event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_ENTER
    val timeline = timelineProvider()

    if (event.type == KeyEventType.KeyDown && (isLeft || isRight)) {
        val baseStep = if (safeDuration >= 600_000L) 10_000L else (safeDuration / 60L).coerceIn(5_000L, 10_000L)
        val step = when {
            event.nativeKeyEvent.repeatCount >= 12 -> (baseStep * 6L).coerceAtMost(60_000L)
            event.nativeKeyEvent.repeatCount >= 5 -> (baseStep * 3L).coerceAtMost(30_000L)
            else -> baseStep
        }
        val delta = step * if (isLeft) -1L else 1L
        if (!timeline.isScrubbing) onScrubStart(timeline.currentPositionMs)
        val anchor = if (timeline.isScrubbing) timeline.scrubPositionMs else timeline.currentPositionMs
        onScrubProgress((anchor + delta).coerceIn(0L, safeDuration))
        onInteraction()
        return true
    }
    if (event.type == KeyEventType.KeyUp && (isLeft || isRight) && timeline.isScrubbing) {
        onScrubSettle(timeline.scrubPositionMs)
        onInteraction()
        return true
    }
    if (event.type == KeyEventType.KeyDown && isCenter && timeline.isScrubbing) {
        onScrubEnd(timeline.scrubPositionMs)
        onInteraction()
        return true
    }
    return false
}

@Composable
private fun TvScrubberTrackCanvas(
    isFocused: Boolean,
    isScrubbing: Boolean,
    progressFraction: Float,
    bufferedFraction: Float
) {
    val reduceMotion = LocalReduceMotion.current
    val trackHeightDp by animateFloatAsState(
        targetValue = if (isFocused || isScrubbing) 6f else 3.5f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringFocus,
        label = "tvScrubberHeight"
    )
    val thumbRadiusDp by animateFloatAsState(
        targetValue = if (isFocused || isScrubbing) 7f else 0f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringFocus,
        label = "tvScrubberThumb"
    )

    Canvas(modifier = Modifier.fillMaxWidth().height(18.dp)) {
        val barH = trackHeightDp.dp.toPx()
        val yCenter = size.height / 2f
        val yTop = yCenter - (barH / 2f)
        val corner = CornerRadius(barH / 2f, barH / 2f)

        drawRoundRect(
            color = Color.White.copy(alpha = if (isFocused) 0.28f else 0.20f),
            topLeft = Offset(0f, yTop),
            size = Size(size.width, barH),
            cornerRadius = corner
        )
        if (bufferedFraction > 0f) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.36f),
                topLeft = Offset(0f, yTop),
                size = Size(size.width * bufferedFraction, barH),
                cornerRadius = corner
            )
        }
        if (progressFraction > 0f) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(0f, yTop),
                size = Size(size.width * progressFraction, barH),
                cornerRadius = corner
            )
        }
        val thumbR = thumbRadiusDp.dp.toPx()
        if (thumbR > 0.5f) {
            val thumbX = (size.width * progressFraction).coerceIn(thumbR, size.width - thumbR)
            drawCircle(color = Color.Black.copy(alpha = 0.50f), radius = thumbR + 1.5.dp.toPx(), center = Offset(thumbX, yCenter))
            drawCircle(color = Color.White, radius = thumbR, center = Offset(thumbX, yCenter))
        }
    }
}

@Composable
private fun TvScrubberSeekTooltip(
    displayPos: Long,
    currentPositionMs: Long,
    safeDuration: Long,
    isScrubbing: Boolean,
    progressFraction: Float,
    modifier: Modifier = Modifier
) {
    val tooltipShape = remember { RoundedCornerShape(8.dp) }
    val deltaSeconds = if (isScrubbing) ((displayPos - currentPositionMs) / 1000L).toInt() else 0
    val stamp = formatTimecode(displayPos, forceHours = safeDuration >= 3_600_000L)
    val tooltipText = if (isScrubbing && deltaSeconds != 0) {
        val deltaText = if (deltaSeconds > 0) "+${deltaSeconds}s" else "${deltaSeconds}s"
        "$stamp ($deltaText)"
    } else {
        stamp
    }
    val tooltipShiftYPx = with(LocalDensity.current) { (-6).dp.toPx() }
    Text(
        text = tooltipText,
        style = AppTypography.timeLabel.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
        color = TvFocusInk,
        modifier = modifier
            .graphicsLayer { translationY = tooltipShiftYPx }
            .clip(tooltipShape)
            .background(Color.White, tooltipShape)
            .padding(horizontal = 9.dp, vertical = 3.dp)
            .testTag("tv_scrubber_seek_tooltip")
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvPlayerBottomActionRow(
    isPlaying: Boolean,
    isLiveStream: Boolean,
    isTvSeries: Boolean,
    hasNextEpisode: Boolean,
    activeSidePanel: PlayerSidePanelType,
    selectedServer: ServerSourceOption?,
    rowFocusRequester: FocusRequester,
    playPauseFocusRequester: FocusRequester,
    timecodeFocusRequester: FocusRequester,
    upFocusRequester: FocusRequester?,
    panelFocusHandles: TvHudPanelFocusHandles,
    onTogglePlayPause: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenVideo: () -> Unit,
    onOpenXRay: () -> Unit,
    videoPictureSettings: VideoPictureSettings,
    desktopVolume: Float,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenSettings: () -> Unit,
    onInteraction: () -> Unit
) {
    val resolvedUp = upFocusRequester ?: FocusRequester.Cancel
    val settingsUp = upFocusRequester ?: if (!isLiveStream) timecodeFocusRequester else FocusRequester.Cancel
    val sourceLabel = selectedServer?.let { server -> formatResolutionBadge(server)?.let { "Sources · $it" } } ?: "Sources"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(rowFocusRequester)
            .focusRestorer()
            .focusGroup()
            .testTag("tv_hud_control_row")
    ) {
        TvHudMinimalActionButton(
            icon = if (isPlaying) LucideIcons.Pause else LucideIcons.Play,
            label = if (isPlaying) "Pause" else "Play",
            isPrimary = true,
            isSelected = false,
            onFocusChange = { if (it) onInteraction() },
            onClick = onTogglePlayPause,
            modifier = Modifier
                .focusRequester(playPauseFocusRequester)
                .focusProperties { left = FocusRequester.Cancel; down = FocusRequester.Cancel; up = resolvedUp }
                .testTag("tv_hud_play_pause_pill")
        )
        if (isTvSeries && hasNextEpisode) {
            TvHudMinimalActionButton(
                icon = LucideIcons.SkipNext,
                label = "Next",
                isPrimary = false,
                isSelected = false,
                onFocusChange = { if (it) onInteraction() },
                onClick = onNextEpisode,
                modifier = Modifier.focusProperties { down = FocusRequester.Cancel; up = resolvedUp }.testTag("tv_hud_next_ep_pill")
            )
        }
        if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
            DesktopHudVolumeControl(
                volume = desktopVolume,
                onVolumeChange = onVolumeChange,
                onToggleMute = onToggleMute
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        TvHudRightPanelButtons(
            isTvSeries = isTvSeries,
            activeSidePanel = activeSidePanel,
            sourceLabel = sourceLabel,
            resolvedUp = resolvedUp,
            settingsUp = settingsUp,
            panelFocusHandles = panelFocusHandles,
            onOpenAudio = onOpenAudio,
            onOpenSubtitles = onOpenSubtitles,
            onOpenVideo = onOpenVideo,
            onOpenXRay = onOpenXRay,
            videoPictureSettings = videoPictureSettings,
            onOpenSources = onOpenSources,
            onOpenEpisodes = onOpenEpisodes,
            onOpenSettings = onOpenSettings,
            onInteraction = onInteraction
        )
    }
}

@Composable
private fun DesktopHudVolumeControl(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit
) {
    val clamped = volume.coerceIn(0f, 1f)
    val latestOnVolumeChange by rememberUpdatedState(onVolumeChange)
    var trackWidthPx by remember { mutableIntStateOf(1) }
    val muteInteraction = remember { MutableInteractionSource() }
    val muteHovered by muteInteraction.collectIsHoveredAsState()
    val containerShape = remember { RoundedCornerShape(10.dp) }
    val volumeIcon = when {
        clamped <= 0.005f -> LucideIcons.VolumeMute
        clamped < 0.50f -> LucideIcons.VolumeDown
        else -> LucideIcons.VolumeUp
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .height(42.dp)
            .clip(containerShape)
            .background(Color.White.copy(alpha = 0.08f), containerShape)
            .border(HairlineWidth, Color.White.copy(alpha = 0.14f), containerShape)
            .padding(horizontal = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (muteHovered) Color.White.copy(alpha = 0.16f) else Color.Transparent, CircleShape)
                .hoverable(muteInteraction)
                .clickable(onClick = onToggleMute)
        ) {
            Icon(
                imageVector = volumeIcon,
                contentDescription = if (clamped <= 0.005f) "Unmute" else "Mute",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(76.dp)
                .height(28.dp)
                .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        latestOnVolumeChange((down.position.x / trackWidthPx.toFloat()).coerceIn(0f, 1f))
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Main)
                            val change = ev.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            latestOnVolumeChange((change.position.x / trackWidthPx.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                val trackH = 4.dp.toPx()
                val cy = size.height / 2f
                val corner = CornerRadius(trackH / 2f, trackH / 2f)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.24f),
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = corner
                )
                val fillW = (size.width * clamped).coerceIn(0f, size.width)
                if (fillW > 0f) {
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = corner
                    )
                }
                val thumbX = (size.width * clamped).coerceIn(5.dp.toPx(), size.width - 5.dp.toPx())
                drawCircle(color = Color.White, radius = 5.dp.toPx(), center = Offset(thumbX, cy))
            }
        }
    }
}

@Composable
private fun TvHudRightPanelButtons(
    isTvSeries: Boolean,
    activeSidePanel: PlayerSidePanelType,
    sourceLabel: String,
    resolvedUp: FocusRequester,
    settingsUp: FocusRequester,
    panelFocusHandles: TvHudPanelFocusHandles,
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenVideo: () -> Unit,
    onOpenXRay: () -> Unit,
    videoPictureSettings: VideoPictureSettings,
    onOpenSources: () -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenSettings: () -> Unit,
    onInteraction: () -> Unit
) {
    if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
        TvHudMinimalActionButton(
            icon = LucideIcons.Info,
            label = "X-Ray",
            isPrimary = false,
            isSelected = activeSidePanel == PlayerSidePanelType.XRAY,
            onFocusChange = { if (it) onInteraction() },
            onClick = onOpenXRay,
            modifier = Modifier
                .focusRequester(panelFocusHandles.xray)
                .focusProperties { down = FocusRequester.Cancel; up = resolvedUp }
                .testTag("tv_hud_xray_pill")
        )
    }
    TvHudMinimalActionButton(
        icon = Icons.Rounded.GraphicEq, label = "Audio", isPrimary = false,
        isSelected = activeSidePanel == PlayerSidePanelType.AUDIO,
        onFocusChange = { if (it) onInteraction() }, onClick = onOpenAudio,
        modifier = Modifier.focusRequester(panelFocusHandles.audio).focusProperties { down = FocusRequester.Cancel; up = resolvedUp }.testTag("tv_hud_audio_pill")
    )
    TvHudMinimalActionButton(
        icon = LucideIcons.Subtitles, label = "Subtitles", isPrimary = false,
        isSelected = activeSidePanel == PlayerSidePanelType.SUBTITLES,
        onFocusChange = { if (it) onInteraction() }, onClick = onOpenSubtitles,
        modifier = Modifier.focusRequester(panelFocusHandles.subtitles).focusProperties { down = FocusRequester.Cancel; up = resolvedUp }.testTag("tv_hud_subtitles_pill")
    )
    if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
        val videoBadge = videoPictureSettings.summaryBadge()
        val videoLabel = if (videoBadge != null) "Video · $videoBadge" else "Video"
        TvHudMinimalActionButton(
            icon = LucideIcons.Tune,
            label = videoLabel,
            isPrimary = false,
            isSelected = activeSidePanel == PlayerSidePanelType.VIDEO || !videoPictureSettings.isDefault,
            onFocusChange = { if (it) onInteraction() },
            onClick = onOpenVideo,
            modifier = Modifier
                .focusRequester(panelFocusHandles.video)
                .focusProperties { down = FocusRequester.Cancel; up = resolvedUp }
                .testTag("tv_hud_video_pill")
        )
    }
    TvHudMinimalActionButton(
        icon = Icons.Rounded.HighQuality, label = sourceLabel, isPrimary = false,
        isSelected = activeSidePanel == PlayerSidePanelType.SOURCES,
        onFocusChange = { if (it) onInteraction() }, onClick = onOpenSources,
        modifier = Modifier.focusRequester(panelFocusHandles.sources).focusProperties { down = FocusRequester.Cancel; up = resolvedUp }.testTag("tv_hud_sources_pill")
    )
    if (isTvSeries) {
        TvHudMinimalActionButton(
            icon = LucideIcons.Episodes, label = "Episodes", isPrimary = false,
            isSelected = activeSidePanel == PlayerSidePanelType.EPISODES,
            onFocusChange = { if (it) onInteraction() }, onClick = onOpenEpisodes,
            modifier = Modifier.focusRequester(panelFocusHandles.episodes).focusProperties { down = FocusRequester.Cancel; up = resolvedUp }.testTag("tv_hud_episodes_pill")
        )
    }
    TvHudMinimalActionButton(
        icon = LucideIcons.Settings, label = "Settings", isPrimary = false,
        isSelected = activeSidePanel == PlayerSidePanelType.SETTINGS,
        onFocusChange = { if (it) onInteraction() }, onClick = onOpenSettings,
        modifier = Modifier.focusRequester(panelFocusHandles.settings).focusProperties {
            if (!com.euthopiar.ui.navigation.NavChrome.desktopChrome) right = FocusRequester.Cancel
            down = FocusRequester.Cancel
            up = settingsUp
        }.testTag("tv_hud_settings_pill")
    )
    if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
        val isFs = com.euthopiar.ui.navigation.NavChrome.isWindowFullscreen
        TvHudMinimalActionButton(
            icon = if (isFs) LucideIcons.FullscreenExit else LucideIcons.Fullscreen,
            label = if (isFs) "Exit Full" else "Fullscreen",
            isPrimary = false,
            isSelected = isFs,
            onFocusChange = { if (it) onInteraction() },
            onClick = {
                onInteraction()
                com.euthopiar.ui.navigation.NavChrome.onToggleWindowFullscreen()
            },
            modifier = Modifier.focusProperties { right = FocusRequester.Cancel; down = FocusRequester.Cancel; up = settingsUp }
        )
    }
}

@Composable
private fun TvHudMinimalActionButton(
    icon: ImageVector,
    label: String,
    isPrimary: Boolean,
    isSelected: Boolean,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val buttonShape = remember { RoundedCornerShape(10.dp) }

    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isSelected -> Color.White.copy(alpha = 0.16f)
            isPrimary -> Color.White.copy(alpha = 0.12f)
            else -> Color.Transparent
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110),
        label = "tvHudBtnBg"
    )
    val inkColor by animateColorAsState(
        targetValue = when {
            isFocused -> TvFocusInk
            isPrimary || isSelected -> Color.White
            else -> Color.White.copy(alpha = 0.86f)
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(100),
        label = "tvHudBtnInk"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
            .height(42.dp)
            .clip(buttonShape)
            .background(bgColor, buttonShape)
            .then(
                if (!isFocused && (isSelected || isPrimary)) {
                    Modifier.border(
                        width = HairlineWidth,
                        color = Color.White.copy(alpha = if (isSelected) 0.24f else 0.14f),
                        shape = buttonShape
                    )
                } else Modifier
            )
            .tvClickable(
                shape = buttonShape,
                focusedScale = 1.03f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { focused -> isFocused = focused; onFocusChange(focused) },
                onClick = onClick
            )
            .padding(horizontal = 12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = inkColor, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = AppTypography.labelLarge.copy(
                fontSize = 16.sp,
                fontWeight = if (isFocused || isPrimary || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontFeatureSettings = "tnum",
                shadow = if (isFocused) null else TvHudTextShadow
            ),
            color = inkColor, maxLines = 1, softWrap = false
        )
    }
}

