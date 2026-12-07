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
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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

/**
 * TV Episode Card sharing Home's TvShowcaseCardFrame engraving engine:
 * - Unscaled outer hit slot with GPU 1.08f focus lift so neighbors never jitter.
 * - Top-Center flush open-top U-notch badge showing S·E + live Download/Offline/Watched status.
 * - Resting bottom-left anchor lifting into metadata + 2-line synopsis on D-pad focus.
 * - Centered glowing white bottom underline pill beneath the focused card.
 * - Long-Press OK / Menu / Info keys open Hero-mood Episode Quick Actions dialog.
 */
@Composable
internal fun TvEpisodeShowcaseCard(
    episode: EpisodeItem,
    fallbackArtworkUrl: String?,
    progress: Float,
    isWatched: Boolean,
    cardWidth: Dp,
    cardHeight: Dp,
    cornerRadius: Dp,
    focusKey: String,
    onClick: () -> Unit,
    onOpenQuickActions: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val cleanTitle = remember(episode) { resolveTvEpisodeDisplayTitle(episode) }
    val artworkUrl = remember(episode.thumbnail, fallbackArtworkUrl) {
        episode.thumbnail?.takeIf { it.isNotBlank() } ?: fallbackArtworkUrl
    }

    val notchLabel = remember(episode.seasonNumber, episode.episodeNumber, isWatched) {
        if (isWatched) {
            "S${episode.seasonNumber} E${episode.episodeNumber} · WATCHED"
        } else {
            "S${episode.seasonNumber} · E${episode.episodeNumber}"
        }
    }
    val notchTag = remember(notchLabel) {
        TvCardNotchTag.EpisodeBadge(label = notchLabel, isMovie = false)
    }

    val metadataSummary = remember(episode.duration, progress, isWatched) {
        buildList {
            episode.duration?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (isWatched) {
                add("Watched")
            } else if (progress > 0.02f) {
                add("${(progress * 100f).toInt().coerceIn(1, 99)}% watched")
            }
        }.joinToString("  ·  ")
    }

    var metadataHeightPx by remember { mutableIntStateOf(0) }
    val restingBottomPad = if (progress > 0.02f) 14.dp else 12.dp
    val restingScrimBrush = remember {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.36f to Color(0xFF06070B).copy(alpha = 0.10f),
                0.68f to Color(0xFF06070B).copy(alpha = 0.62f),
                1.00f to Color(0xFF06070B).copy(alpha = 0.94f)
            )
        )
    }
    val focusedScrimBrush = remember {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFF06070B).copy(alpha = 0.04f),
                0.28f to Color(0xFF06070B).copy(alpha = 0.36f),
                0.62f to Color(0xFF06070B).copy(alpha = 0.80f),
                1.00f to Color(0xFF06070B).copy(alpha = 0.98f)
            )
        )
    }
    val targetEpWidthPx = with(density) { (cardWidth * 1.1f).toPx().roundToInt() }
    val targetEpHeightPx = with(density) { (cardHeight * 1.1f).toPx().roundToInt() }
    val epArtworkRequest = remember(context, artworkUrl, targetEpWidthPx, targetEpHeightPx) {
        artworkUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(targetEpWidthPx, targetEpHeightPx)
                .precision(Precision.INEXACT)
                .build()
        }
    }

    TvShowcaseCardFrame(
        cardWidth = cardWidth,
        cardHeight = cardHeight,
        cornerRadius = cornerRadius,
        focusedScale = 1.08f,
        contentDescription = "Episode ${episode.episodeNumber}: $cleanTitle",
        onClick = onClick,
        onLongClick = onOpenQuickActions,
        focusKey = focusKey,
        subtleBottomOutline = true,
        onFocusChange = onFocusChange,
        modifier = modifier
            .testTag("tv_episode_card_${episode.seasonNumber}_${episode.episodeNumber}")
            .onPreviewKeyEvent { keyEvent ->
                if (
                    keyEvent.type == KeyEventType.KeyUp &&
                    (keyEvent.key == Key.Menu || keyEvent.key == Key.Info || keyEvent.key == Key.Bookmark)
                ) {
                    onOpenQuickActions()
                    true
                } else {
                    false
                }
            },
        rimOverlay = { focusProgressProvider ->
            TvCardTopFlushNotchBadge(
                tag = notchTag,
                focusProgressProvider = focusProgressProvider,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    ) { focusProgressProvider ->
        if (epArtworkRequest != null) {
            AsyncImage(
                model = epArtworkRequest,
                contentDescription = cleanTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF171822)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "E${episode.episodeNumber}",
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.28f)
                    )
                )
            }
        }

        // Resting + Focused readability gradient stack
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(restingScrimBrush)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = focusProgressProvider() }
                .background(focusedScrimBrush)
        )

        // Architectural Episode Numeral Watermark top-left (glows gently into focus without harsh pills)
        val epIndexLabel = remember(episode.episodeNumber) {
            formatTvChapterIndex(episode.episodeNumber)
        }
        Text(
            text = epIndexLabel,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.03).em,
                fontFeatureSettings = "tnum",
                color = Color.White,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.72f),
                    offset = Offset(0f, 2f),
                    blurRadius = 10f
                ),
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 14.dp, top = 11.dp)
                .graphicsLayer { alpha = 0.14f + 0.24f * focusProgressProvider() }
        )

        // Bottom-left Editorial Chapter Eyebrow + Title (lifts smoothly on focus)
        val hasFocusDetails = metadataSummary.isNotBlank() || !episode.description.isNullOrBlank()
        val gapAboveMetaPx = with(density) { 4.dp.toPx() }
        val liftExtraPx = with(density) { 4.dp.toPx() }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .padding(bottom = restingBottomPad)
                .graphicsLayer {
                    val f = focusProgressProvider()
                    val detailsLift = if (hasFocusDetails && metadataHeightPx > 0) {
                        metadataHeightPx.toFloat() + gapAboveMetaPx + liftExtraPx
                    } else 0f
                    translationY = -detailsLift * f
                },
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = cleanTitle,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.72f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 6f
                    )
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Focused Metadata + 2-Line Synopsis
        if (hasFocusDetails) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = restingBottomPad + 2.dp)
                    .onSizeChanged { metadataHeightPx = it.height }
                    .graphicsLayer {
                        val f = focusProgressProvider()
                        alpha = ((f - 0.14f) / 0.86f).coerceIn(0f, 1f)
                        translationY = (1f - f) * with(density) { 8.dp.toPx() }
                    },
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (metadataSummary.isNotBlank()) {
                    Text(
                        text = metadataSummary,
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                            color = Color.White.copy(alpha = 0.84f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val synopsis = episode.description?.trim().orEmpty()
                if (synopsis.isNotBlank()) {
                    Text(
                        text = synopsis,
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontFeatureSettings = "tnum",
                            color = Color.White.copy(alpha = 0.72f)
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Unfocused bottom resume bar (fades smoothly as full card opens on focus)
        if (progress > 0.02f && !isWatched) {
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
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(Accent)
                )
            }
        }
    }
}

@Composable
internal fun TvCastShowcaseCard(
    member: CastMember,
    moodColor: Color,
    focusKey: String,
    onClick: () -> Unit,
    onFocusChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val focusProgress by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = 0.80f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tvCastFocus"
    )
    val cardScale = if (reduceMotion) 1f else 1f + 0.065f * focusProgress
    val avatarSizePx = with(density) { 88.dp.toPx().roundToInt() }
    val avatarRequest = remember(context, member.profileUrl, avatarSizePx) {
        member.profileUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(avatarSizePx, avatarSizePx)
                .precision(Precision.INEXACT)
                .build()
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(126.dp)
            .zIndex(if (isFocused) 2f else 0f)
            .padding(bottom = TV_CARD_GUTTER_HEIGHT)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                }
                .clip(RoundedCornerShape(18.dp))
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.00f to Color.White.copy(alpha = 0.05f + 0.11f * focusProgress),
                            0.62f to moodColor.copy(alpha = 0.04f + 0.08f * focusProgress),
                            1.00f to Color.Transparent
                        )
                    )
                    val strokePx = (0.55f + 0.25f * focusProgress).dp.toPx()
                    val radiusPx = 18.dp.toPx()
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0.00f to Color.White.copy(alpha = 0.12f + 0.24f * focusProgress),
                            0.45f to Color.White.copy(alpha = 0.04f + 0.08f * focusProgress),
                            1.00f to Color.Transparent
                        ),
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokePx)
                    )
                }
                .tvClickable(
                    role = androidx.compose.ui.semantics.Role.Button,
                    onClickLabel = "${member.name}${member.character?.let { ", as $it" } ?: ""}",
                    focusKey = focusKey,
                    focusedScale = 1.0f,
                    pressScale = 0.965f,
                    focusedBorderWidth = 0.dp,
                    onFocusChange = { focused ->
                        isFocused = focused
                        onFocusChange(focused)
                    },
                    onClick = onClick
                )
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF141620)),
                contentAlignment = Alignment.Center
            ) {
                val initials = remember(member.name) {
                    member.name.trim()
                        .split(Regex("""\s+"""))
                        .take(2)
                        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                        .joinToString("")
                        .ifBlank { "?" }
                }
                Text(
                    text = initials,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                )
                if (avatarRequest != null) {
                    AsyncImage(
                        model = avatarRequest,
                        contentDescription = member.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                // Soft perimeter vignette so circular portraits merge smoothly into the glass tile
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0.64f to Color.Transparent,
                                    0.92f to Color(0xFF080A10).copy(alpha = 0.28f),
                                    1.00f to Color(0xFF080A10).copy(alpha = 0.54f)
                                )
                            )
                            drawCircle(
                                brush = Brush.verticalGradient(
                                    0.00f to Color.White.copy(alpha = 0.16f + 0.26f * focusProgress),
                                    0.42f to Color.Transparent,
                                    1.00f to Color.Transparent
                                ),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.85.dp.toPx())
                            )
                        }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = member.name,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            val character = member.character?.trim().orEmpty()
            if (character.isNotBlank()) {
                Text(
                    text = character,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 14.sp,
                        fontFeatureSettings = "tnum",
                        color = Color.White.copy(alpha = 0.68f)
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                )
            }
        }

        // Tapered focus underline indicator matching Home cards
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(3.dp)
                .graphicsLayer {
                    alpha = focusProgress
                    scaleX = 0.45f + 0.55f * focusProgress
                }
                .clip(ShapeFull)
                .background(Color.White)
        )
    }
}

/**
 * Clean spaced editorial hero metadata strip (zero glass pill badges,
 * zero repetition with Top Notch, and zero provider/standalone audio clutter).
 */
@Composable
internal fun TvHeroDotMetadataRow(
    year: Int?,
    type: MediaType?,
    isLiveTv: Boolean,
    isTv: Boolean,
    seasonCount: Int,
    duration: String?,
    contentRating: String?,
    quality: String?,
    imdbRating: String?,
    rottenTomatoesRating: String?,
    modifier: Modifier = Modifier
) {
    val typeLabel = when {
        isLiveTv -> "Live TV"
        type == MediaType.MOVIE -> "Movie"
        type == MediaType.TV_SERIES -> "Series"
        type == MediaType.ANIME -> "Anime"
        else -> null
    }
    val spanLabel = when {
        isLiveTv -> null
        isTv && seasonCount > 0 -> if (seasonCount == 1) "1 Season" else "$seasonCount Seasons"
        else -> duration?.takeIf { it.isNotBlank() }
    }
    val cleanImdb = remember(imdbRating) {
        val raw = imdbRating?.trim().orEmpty()
        val numeric = raw.substringBefore("/").toDoubleOrNull()
        if (numeric != null && numeric > 0.0) String.format(Locale.US, "%.1f", numeric) else null
    }
    val cleanRt = remember(rottenTomatoesRating) {
        val raw = rottenTomatoesRating?.trim()?.takeIf { it.isNotBlank() } ?: return@remember null
        val pct = if (raw.endsWith("%")) raw else "$raw%"
        val scoreInt = raw.replace("%", "").toIntOrNull() ?: 0
        pct to (if (scoreInt >= 60) RottenTomatoesFresh else RottenTomatoesRotten)
    }

    val textTokens = remember(year, typeLabel, contentRating, spanLabel, quality) {
        buildList {
            year?.takeIf { it > 0 }?.let { add(it.toString()) }
            typeLabel?.let { add(it) }
            contentRating?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
            spanLabel?.let { add(it) }
            quality?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
        }
    }

    if (textTokens.isEmpty() && cleanImdb == null && cleanRt == null) return

    val textShadow = remember {
        Shadow(
            color = Color.Black.copy(alpha = 0.68f),
            offset = Offset(0f, 1.5f),
            blurRadius = 10f
        )
    }
    val textStyle = remember(textShadow) {
        TextStyle(
            fontFamily = AppFontFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
            color = Color.White.copy(alpha = 0.92f),
            shadow = textShadow,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
    ) {
        textTokens.forEach { token ->
            Text(
                text = token,
                style = textStyle,
                maxLines = 1,
                softWrap = false
            )
        }

        if (cleanImdb != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_imdb_logo_badge),
                    contentDescription = "IMDb rating",
                    modifier = Modifier.height(14.dp)
                )
                Text(
                    text = cleanImdb,
                    style = textStyle.copy(fontWeight = FontWeight.SemiBold, color = Color.White),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        if (cleanRt != null) {
            val (rtText, rtTint) = cleanRt
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_rating_tomato),
                    contentDescription = "Rotten Tomatoes score",
                    colorFilter = ColorFilter.tint(rtTint),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = rtText,
                    style = textStyle.copy(fontWeight = FontWeight.SemiBold, color = Color.White),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Flush Top-Center Frosted Glass Notch matching Home's HeroCategoryBar language.
 * Consolidates Director, Genres, Total Episodes (for TV), and multi-track Audio behind
 * 0.75dp vertical hairline separators without duplicating Hero dot row facts or cluttering with Source/single audio.
 */
@Composable
internal fun TvDetailsTopMetadataNotch(
    detail: MediaDetail,
    isTv: Boolean,
    seasonCount: Int,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    modifier: Modifier = Modifier
) {
    val cells = remember(detail, isTv, seasonCount) {
        buildList {
            if (detail.directors.isNotEmpty()) {
                add("DIR" to detail.directors.take(2).joinToString(", "))
            }
            if (detail.genres.isNotEmpty()) {
                add("GENRES" to detail.genres.take(2).joinToString(", "))
            }
            if (isTv && detail.episodes.isNotEmpty()) {
                add("EPISODES" to "${detail.episodes.size} Total")
            }
            val mergedAudioTracks = (detail.availableAudioTypes + detail.episodes.map { it.audioType }).distinct()
            if (mergedAudioTracks.size > 1) {
                add("AUDIO" to mergedAudioTracks.joinToString(" / ") { audioReleaseTypeLabel(it) })
            }
        }.take(4)
    }

    if (cells.isEmpty()) return

    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val notchCornerRadius = if (isDesktop) 8.dp else 24.dp
    val notchShape = if (isDesktop) {
        RoundedCornerShape(8.dp)
    } else {
        rememberTvBottomRoundedNotchShape(bottomCornerRadius = notchCornerRadius)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .then(if (isDesktop) Modifier.padding(top = 18.dp) else Modifier)
            .height(if (isDesktop) 40.dp else 46.dp)
            .widthIn(max = 880.dp)
            .then(
                if (isDesktop) {
                    Modifier
                        .clip(notchShape)
                        .background(com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground.copy(alpha = 0.92f), notchShape)
                        .border(1.dp, com.euthopiar.ui.theme.LauncherStyle.BorderSubtle, notchShape)
                } else {
                    Modifier.tvCategoryDockGlassSurface(
                        shape = notchShape,
                        hazeState = hazeState,
                        isAmoled = isAmoled,
                        isTopNotch = true,
                        notchBottomCornerRadius = notchCornerRadius,
                        moodColor = moodColor
                    )
                }
            )
            .padding(horizontal = 18.dp)
    ) {
        cells.forEachIndexed { index, (label, value) ->
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .width(HairlineWidth)
                        .height(14.dp)
                        .background(Color.White.copy(alpha = 0.14f))
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.widthIn(max = 220.dp)
            ) {
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = if (isDesktop) 11.sp else 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.06.em,
                        fontFeatureSettings = "tnum",
                        color = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.LabelGrey else TextTertiary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = value,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = if (isDesktop) 13.sp else 14.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                        color = Color.White.copy(alpha = 0.92f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false
                )
            }
        }
    }
}

internal data class TvSegmentedDockOption(
    val id: String,
    val label: String,
    val isSelected: Boolean,
    val focusKey: String,
    val testTag: String?,
    val onClickLabel: String,
    val onClick: () -> Unit
)

internal data class TvSegmentedDockAction(
    val label: String,
    val trailingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val focusKey: String,
    val testTag: String?,
    val onClickLabel: String,
    val onClick: () -> Unit
)

@Composable
internal fun TvDetailsSegmentedDockBar(
    options: List<TvSegmentedDockOption>,
    trailingAction: TvSegmentedDockAction?,
    hazeState: HazeState?,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    focusFallbackKey: String,
    onOptionFocused: (String) -> Unit,
    modifier: Modifier = Modifier,
    prefixLabel: String? = null,
    dockHeight: Dp = 46.dp
) {
    if (options.isEmpty() && trailingAction == null) return

    if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
        val outerShape = com.euthopiar.ui.theme.LauncherStyle.ControlShape
        val innerShape = com.euthopiar.ui.theme.LauncherStyle.InnerShape
        Row(
            modifier = modifier
                .height(42.dp)
                .clip(outerShape)
                .background(com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground, outerShape)
                .border(1.dp, com.euthopiar.ui.theme.LauncherStyle.BorderSubtle, outerShape)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (!prefixLabel.isNullOrBlank()) {
                Text(
                    text = prefixLabel,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.06.em,
                        color = com.euthopiar.ui.theme.LauncherStyle.LabelGrey,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = 10.dp, end = 6.dp)
                )
                Box(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .width(1.dp)
                        .height(14.dp)
                        .background(com.euthopiar.ui.theme.LauncherStyle.Divider)
                )
            }
            options.forEach { option ->
                key(option.id) {
                    val interaction = remember { MutableInteractionSource() }
                    val hovered by interaction.collectIsHoveredAsState()
                    var isFocused by remember { mutableStateOf(false) }
                    val bgColor = when {
                        option.isSelected -> Color.White
                        hovered || isFocused -> Color.White.copy(alpha = 0.08f)
                        else -> Color.Transparent
                    }
                    val textColor = when {
                        option.isSelected -> com.euthopiar.ui.theme.LauncherStyle.PrimaryInk
                        hovered || isFocused -> Color.White
                        else -> Color.White.copy(alpha = 0.55f)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .then(if (option.testTag != null) Modifier.testTag(option.testTag) else Modifier)
                            .clip(innerShape)
                            .background(bgColor, innerShape)
                            .hoverable(interaction)
                            .tvClickable(
                                shape = innerShape,
                                focusedScale = 1f,
                                pressScale = 0.985f,
                                focusedBorderWidth = 0.dp,
                                focusedElevation = 0.dp,
                                focusKey = option.focusKey,
                                focusFallbackKey = focusFallbackKey,
                                onFocusChange = { focused ->
                                    isFocused = focused
                                    if (focused) onOptionFocused(option.focusKey)
                                },
                                onClickLabel = option.onClickLabel,
                                onClick = option.onClick
                            )
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 13.sp,
                                fontWeight = if (option.isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                                color = textColor,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            if (trailingAction != null) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .width(1.dp)
                        .height(14.dp)
                        .background(com.euthopiar.ui.theme.LauncherStyle.Divider)
                )
                val interaction = remember { MutableInteractionSource() }
                val hovered by interaction.collectIsHoveredAsState()
                var isActionFocused by remember { mutableStateOf(false) }
                val active = hovered || isActionFocused
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .then(if (trailingAction.testTag != null) Modifier.testTag(trailingAction.testTag) else Modifier)
                        .clip(innerShape)
                        .background(if (active) Color.White.copy(alpha = 0.10f) else Color.Transparent, innerShape)
                        .hoverable(interaction)
                        .tvClickable(
                            shape = innerShape,
                            focusedScale = 1f,
                            pressScale = 0.985f,
                            focusedBorderWidth = 0.dp,
                            focusedElevation = 0.dp,
                            focusKey = trailingAction.focusKey,
                            focusFallbackKey = focusFallbackKey,
                            onFocusChange = { focused ->
                                isActionFocused = focused
                                if (focused) onOptionFocused(trailingAction.focusKey)
                            },
                            onClickLabel = trailingAction.onClickLabel,
                            onClick = trailingAction.onClick
                        )
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = trailingAction.label,
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                            color = if (active) Color.White else Color.White.copy(alpha = 0.72f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = trailingAction.trailingIcon,
                        contentDescription = null,
                        tint = if (active) Color.White else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
        return
    }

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
            .height(dockHeight)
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
                        width = HairlineWidth,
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
            if (!prefixLabel.isNullOrBlank()) {
                Text(
                    text = prefixLabel,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.08.em,
                        fontFeatureSettings = "tnum",
                        color = Color.White.copy(alpha = 0.62f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = 10.dp, end = 6.dp)
                )
                Box(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .width(0.75.dp)
                        .height(14.dp)
                        .background(Color.White.copy(alpha = 0.16f))
                )
            }

            options.forEach { option ->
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
                            .onGloballyPositioned { coords ->
                                val b = coords.boundsInParent()
                                val prev = boundsById[option.id]
                                if (prev == null || prev.first != b.left || prev.second != b.width) {
                                    boundsById[option.id] = b.left to b.width
                                }
                            }
                            .then(if (option.testTag != null) Modifier.testTag(option.testTag) else Modifier)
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
                            .padding(horizontal = 15.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = option.label,
                                style = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontSize = 16.sp,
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

            if (trailingAction != null) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .width(0.75.dp)
                        .height(16.dp)
                        .background(Color.White.copy(alpha = 0.16f))
                )

                var isActionFocused by remember { mutableStateOf(false) }
                val actionColors = rememberTvGlassFocusColors(
                    isFocused = isActionFocused,
                    unfocusedContainer = Color.Transparent,
                    focusedContainer = Color.White,
                    focusedContentColor = Color(0xFF0B0B0F),
                    unfocusedContentColor = Color.White,
                    unselectedContentColor = Color.White.copy(alpha = 0.84f),
                    reduceMotion = reduceMotion
                )

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .zIndex(if (isActionFocused) 2f else 0f)
                        .then(if (trailingAction.testTag != null) Modifier.testTag(trailingAction.testTag) else Modifier)
                        .tvClickable(
                            shape = ShapeFull,
                            focusedScale = 1.05f,
                            pressScale = 0.965f,
                            focusedBorderWidth = 0.dp,
                            focusedElevation = 4.dp,
                            focusKey = trailingAction.focusKey,
                            focusFallbackKey = focusFallbackKey,
                            onFocusChange = { focused ->
                                isActionFocused = focused
                                if (focused) onOptionFocused(trailingAction.focusKey)
                            },
                            onClickLabel = trailingAction.onClickLabel,
                            onClick = trailingAction.onClick
                        )
                        .clip(ShapeFull)
                        .background(actionColors.containerColor)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = trailingAction.label,
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                                color = actionColors.contentColor,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = trailingAction.trailingIcon,
                            contentDescription = null,
                            tint = actionColors.contentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Immutable
internal data class TvSeasonBannerSnapshot(
    val seasonNumber: Int,
    val seasonYear: Int?,
    val seasonName: String? = null,
    val episodeSpanLabel: String,
    val watchedCount: Int,
    val totalCount: Int,
    val seasonPosterUrl: String?,
    val seasonStillUrl: String?
)

@Composable
internal fun TvSeasonBannerStrip(
    bannerState: TvSeasonBannerSnapshot,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val bannerShape = RoundedCornerShape(16.dp)
    val posterWidthPx = with(density) { 44.dp.toPx().roundToInt() }
    val posterHeightPx = with(density) { 64.dp.toPx().roundToInt() }
    val stillWidthPx = with(density) { 420.dp.toPx().roundToInt() }
    val stillHeightPx = with(density) { 82.dp.toPx().roundToInt() }

    AnimatedContent(
        targetState = bannerState,
        contentKey = { it.seasonNumber },
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(snap()) togetherWith fadeOut(snap())
            } else {
                fadeIn(tween(durationMillis = 200, easing = LinearOutSlowInEasing)) togetherWith
                    fadeOut(tween(durationMillis = 130, easing = FastOutSlowInEasing))
            }
        },
        modifier = modifier.focusProperties { canFocus = false },
        label = "tvSeasonBannerSwitch"
    ) { snap ->
        val activeSeason = snap.seasonNumber
        val activeNumeral = remember(activeSeason) { formatTvChapterIndex(activeSeason) }
        val watchedFraction = if (snap.totalCount > 0) {
            (snap.watchedCount.toFloat() / snap.totalCount.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val posterRequest = remember(context, snap.seasonPosterUrl, posterWidthPx, posterHeightPx) {
            snap.seasonPosterUrl?.takeIf { it.isNotBlank() }?.let { url ->
                ImageRequest.Builder(context)
                    .data(url)
                    .size(posterWidthPx, posterHeightPx)
                    .precision(Precision.INEXACT)
                    .build()
            }
        }
        val stillRequest = remember(context, snap.seasonStillUrl, stillWidthPx, stillHeightPx) {
            snap.seasonStillUrl?.takeIf { it.isNotBlank() }?.let { url ->
                ImageRequest.Builder(context)
                    .data(url)
                    .size(stillWidthPx, stillHeightPx)
                    .precision(Precision.INEXACT)
                    .build()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .heroMoodGlassSurface(
                    shape = bannerShape,
                    moodColor = moodColor,
                    isAmoled = isAmoled,
                    hazeState = hazeState,
                    blurRadius = GlassDefaults.BlurRadius,
                    borderWidth = 0.75.dp,
                    topLightAlpha = 0.10f,
                    catchlightAlpha = 0.34f
                )
        ) {
            if (stillRequest != null) {
                AsyncImage(
                    model = stillRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxWidth(0.58f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                            alpha = 0.42f
                        }
                        .drawWithCache {
                            val featherBrush = Brush.horizontalGradient(
                                0.00f to Color.Transparent,
                                0.24f to Color(0x40000000),
                                0.68f to Color(0xCC000000),
                                1.00f to Color.Black
                            )
                            onDrawWithContent {
                                drawContent()
                                drawRect(brush = featherBrush, blendMode = BlendMode.DstIn)
                            }
                        }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(64.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(HairlineWidth, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (posterRequest != null) {
                        AsyncImage(
                            model = posterRequest,
                            contentDescription = "Season $activeSeason artwork",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = activeNumeral,
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                                color = Color.White.copy(alpha = 0.54f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val eyebrow = buildString {
                        append(if (activeSeason <= 0) "SPECIALS" else "SEASON $activeNumeral")
                        val yr = snap.seasonYear
                        if (yr != null && yr > 0) {
                            append("  ·  ")
                            append(yr)
                        }
                    }
                    val seasonDisplayTitle = resolveSeasonDisplayTitle(activeSeason, snap.seasonName)
                    Text(
                        text = eyebrow,
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.08.em,
                            fontFeatureSettings = "tnum",
                            color = Color.White.copy(alpha = 0.78f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = seasonDisplayTitle,
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = snap.episodeSpanLabel,
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                                color = Color.White.copy(alpha = 0.72f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (snap.watchedCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { watchedFraction },
                                color = Accent,
                                trackColor = Color.White.copy(alpha = 0.16f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(3.dp)
                                    .clip(ShapeFull)
                            )
                            Text(
                                text = "${snap.watchedCount} of ${snap.totalCount} watched",
                                style = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                    color = Color.White.copy(alpha = 0.70f),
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
