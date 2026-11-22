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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.PlaylistAddCheck
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import coil3.request.bitmapConfig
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
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.Background
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalHeroMoodState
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private const val TV_DETAILS_HERO_PLAY_KEY = "details:hero:play"
private val TV_DETAILS_HORIZONTAL_MARGIN = 24.dp

private class TvFocusKeyHolder(var key: String? = null)

@Composable
private fun rememberTvBottomRoundedNotchShape(bottomCornerRadius: Dp = 18.dp): Shape {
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

private fun formatTvChapterIndex(value: Int): String =
    if (value <= 0) "SP" else value.toString().padStart(2, '0')

@Composable
private fun rememberTvSectionBringIntoViewModifier(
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

private fun tvDetailsBaseBackground(
    isAmoled: Boolean,
    moodColor: Color = Color(0xFF1E222E)
): Color = GlassDefaults.resolveAmbientTvCanvasBase(
    isAmoled = isAmoled,
    moodColor = moodColor
)

private fun resolveDetailsLazyItemIndex(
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
        focusKey.startsWith("details:hero:") -> 0
        focusKey.startsWith("details:ep:") ||
            focusKey.startsWith("details:season:") ||
            focusKey.startsWith("details:audio:") ||
            focusKey.startsWith("details:chunk:") -> episodesIndex.takeIf { it >= 0 } ?: 0
        focusKey.startsWith("details:cast:") -> castIndex.takeIf { it >= 0 } ?: 0
        focusKey.startsWith("details:rec:") -> recIndex.takeIf { it >= 0 } ?: 0
        else -> 0
    }
}

private fun watchlistPillLabel(status: String?): String = when (status) {
    "WATCHING" -> "Watching"
    "TO_BE_WATCHED" -> "Plan to Watch"
    "COMPLETED" -> "Completed"
    "ON_HOLD" -> "On Hold"
    "DROPPED" -> "Dropped"
    else -> "Watchlist"
}

private fun audioReleaseTypeLabel(type: AudioReleaseType): String = when (type) {
    AudioReleaseType.SUB -> "Sub"
    AudioReleaseType.DUB -> "Dub"
    AudioReleaseType.DUAL_AUDIO -> "Dual Audio"
    AudioReleaseType.ORIGINAL -> "Original"
}

private fun resolveTvEpisodeDisplayTitle(episode: EpisodeItem): String {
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

private fun isEpisodeWatched(playback: PlaybackHistoryEntity?): Boolean =
    playback != null && isEpisodeWatched(playback.currentPositionMs, playback.durationMs, playback.isCompleted)

private fun resolveEpisodePlaybackFraction(
    playback: PlaybackHistoryEntity?
): Float {
    if (playback == null) return 0f
    if (playback.isCompleted) return 1f
    if (playback.durationMs <= 0L) return 0f
    return (playback.currentPositionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
}

@Composable
internal fun TvMediaDetailsLoadingView(
    title: String?,
    posterUrl: String?,
    logoUrl: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isAmoled = LocalAmoledMode.current
    val reduceMotion = LocalReduceMotion.current
    val horizontalMargin = TV_DETAILS_HORIZONTAL_MARGIN
    val heroHeight = (configuration.screenHeightDp.dp * 0.77f).coerceIn(396.dp, 456.dp)
    val trimTransformation = remember { TrimTransparentTransformation() }
    val artworkUrl = posterUrl?.takeIf { it.isNotBlank() }
    val loadingHazeState = remember { HazeState() }
    val extractedTint = rememberPosterTint(
        itemId = "details_loading:${title ?: ""}:${artworkUrl ?: ""}",
        imageUrl = artworkUrl,
        fallbackColor = Color(0xFF1E222E)
    )
    val heroMoodColor by animateColorAsState(
        targetValue = extractedTint,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 500, easing = LinearOutSlowInEasing),
        label = "tvDetailsLoadingMood"
    )
    val baseBg = tvDetailsBaseBackground(isAmoled, heroMoodColor)
    val pulseTransition = rememberInfiniteTransition(label = "tvDetailsLoadingPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.19f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tvDetailsLoadingAlpha"
    )
    val skeletonTint = if (reduceMotion) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = pulseAlpha)
    val notchCornerRadius = 18.dp
    val notchShape = rememberTvBottomRoundedNotchShape(bottomCornerRadius = notchCornerRadius)

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val glowBrush = if (!isAmoled) {
                    Brush.radialGradient(
                        colors = listOf(
                            heroMoodColor.copy(alpha = 0.30f),
                            heroMoodColor.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.24f, size.height * 0.28f),
                        radius = size.maxDimension * 0.85f
                    )
                } else null
                onDrawBehind {
                    drawRect(baseBg)
                    if (glowBrush != null) drawRect(glowBrush)
                }
            }
            .testTag("tv_details_loading")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Matching Hero Stage skeleton so morphing into loaded screen has zero layout jump
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(state = loadingHazeState)
                ) {
                    if (artworkUrl != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(artworkUrl)
                                .size(1280, 720)
                                .crossfade(260)
                                .build(),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .tvUnevenHeroFeather(
                                    heroMoodColor = heroMoodColor,
                                    baseBg = baseBg,
                                    isAmoled = isAmoled
                                )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawBehind {
                                    drawRect(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                heroMoodColor.copy(alpha = 0.26f),
                                                Color.Transparent
                                            ),
                                            center = Offset(size.width * 0.62f, size.height * 0.35f),
                                            radius = size.maxDimension * 0.65f
                                        )
                                    )
                                }
                        )
                    }
                }

                // Subtle Top Metadata Notch placeholder
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .height(38.dp)
                        .tvCategoryDockGlassSurface(
                            shape = notchShape,
                            hazeState = loadingHazeState,
                            isAmoled = isAmoled,
                            isTopNotch = true,
                            notchBottomCornerRadius = notchCornerRadius,
                            moodColor = heroMoodColor
                        )
                        .padding(horizontal = 22.dp)
                ) {
                    Box(modifier = Modifier.width(68.dp).height(9.dp).clip(ShapeFull).background(skeletonTint))
                    Box(modifier = Modifier.width(0.75.dp).height(16.dp).background(Color.White.copy(alpha = 0.14f)))
                    Box(modifier = Modifier.width(86.dp).height(9.dp).clip(ShapeFull).background(skeletonTint))
                    Box(modifier = Modifier.width(0.75.dp).height(16.dp).background(Color.White.copy(alpha = 0.14f)))
                    Box(modifier = Modifier.width(52.dp).height(9.dp).clip(ShapeFull).background(skeletonTint))
                }

                // Bottom Cinema Anchor: Logo / Title + calm frosted shimmer metadata & split action pills
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = horizontalMargin, vertical = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!logoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(logoUrl)
                                .size(640, 180)
                                .bitmapConfig(Bitmap.Config.ARGB_8888)
                                .crossfade(200)
                                .transformations(trimTransformation)
                                .build(),
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                            modifier = Modifier
                                .heightIn(max = 76.dp)
                                .widthIn(max = 380.dp)
                        )
                    } else if (!title.isNullOrBlank()) {
                        Text(
                            text = sanitizeTitle(title),
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 40.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.8).sp,
                                lineHeight = 44.sp,
                                color = Color.White,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    offset = Offset(0f, 3f),
                                    blurRadius = 14f
                                )
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 620.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .width(280.dp)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(skeletonTint)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(44.dp).height(14.dp).clip(ShapeFull).background(skeletonTint))
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(skeletonTint))
                        Box(modifier = Modifier.width(58.dp).height(14.dp).clip(ShapeFull).background(skeletonTint))
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(skeletonTint))
                        Box(modifier = Modifier.width(42.dp).height(14.dp).clip(ShapeFull).background(skeletonTint))
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(skeletonTint))
                        Box(modifier = Modifier.width(72.dp).height(14.dp).clip(ShapeFull).background(skeletonTint))
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .width(460.dp)
                                .height(14.dp)
                                .clip(ShapeFull)
                                .background(skeletonTint)
                        )
                        Box(
                            modifier = Modifier
                                .width(310.dp)
                                .height(14.dp)
                                .clip(ShapeFull)
                                .background(skeletonTint)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.width(122.dp).height(44.dp).clip(ShapeFull).background(skeletonTint))
                            Box(modifier = Modifier.width(102.dp).height(44.dp).clip(ShapeFull).background(skeletonTint))
                            Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(skeletonTint))
                            Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(skeletonTint))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(skeletonTint))
                            Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(skeletonTint))
                        }
                    }
                }
            }

            // Soft peeking rail silhouettes beneath Hero so screen feels seamlessly composed while hydrating
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalMargin, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(130.dp)
                        .height(16.dp)
                        .clip(ShapeFull)
                        .background(skeletonTint.copy(alpha = skeletonTint.alpha * 0.75f))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(4) {
                        Box(
                            modifier = Modifier
                                .width(220.dp)
                                .height(124.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(skeletonTint.copy(alpha = skeletonTint.alpha * 0.55f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TvMediaDetailsErrorView(
    error: UserError,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAmoled = LocalAmoledMode.current
    val baseBg = tvDetailsBaseBackground(isAmoled)
    val heroHazeState = remember { HazeState() }
    val heroMoodColor = rememberHeroMoodGlassColor(label = "tv-details-error")
    val reduceMotion = LocalReduceMotion.current
    val retryFocusRequester = remember { FocusRequester() }
    val primaryGlass = rememberHeroFrostedGlassModifier(
        heroHazeState = heroHazeState,
        shape = ShapeFull,
        heroMoodColor = heroMoodColor,
        isPrimaryGlass = true
    )
    val secondaryGlass = rememberHeroFrostedGlassModifier(
        heroHazeState = heroHazeState,
        shape = ShapeFull,
        heroMoodColor = heroMoodColor
    )

    val (headline, subtitle) = remember(error) {
        when (error) {
            is UserError.Offline ->
                "You're offline" to "Reconnect to the internet to load details, episodes, and recommendations."
            is UserError.Timeout ->
                "Taking too long to respond" to "The source timed out before finishing. Try refreshing this title."
            is UserError.SourceUnavailable ->
                "Title temporarily unavailable" to "Could not reach the metadata or catalog source right now."
            is UserError.NoSources ->
                "No details found" to "This title returned empty metadata from the active provider."
            is UserError.NoResults ->
                "Unavailable" to "Nothing could be loaded for this selection."
            is UserError.Unknown ->
                "Something went wrong" to "Unable to load this title right now. Please try again."
        }
    }

    LaunchedEffect(Unit) {
        delay(80)
        try {
            retryFocusRequester.requestFocus()
        } catch (_: Throwable) {
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("tv_details_error"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = heroHazeState)
                .drawBehind {
                    drawRect(baseBg)
                    if (!isAmoled) {
                        drawRect(
                            Brush.radialGradient(
                                colors = listOf(
                                    heroMoodColor.copy(alpha = 0.24f),
                                    baseBg
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.42f),
                                radius = size.maxDimension * 0.7f
                            )
                        )
                    }
                }
        )
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .heroMoodGlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    moodColor = heroMoodColor,
                    isAmoled = isAmoled,
                    hazeState = heroHazeState
                )
                .padding(horizontal = 36.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = headline,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    color = TextPrimary
                )
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 16.sp,
                    lineHeight = 23.sp,
                    color = TextSecondary
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvHeroGlassPillButton(
                    glassModifier = primaryGlass,
                    reduceMotion = reduceMotion,
                    onClickLabel = "Try again",
                    onClick = onRetry,
                    modifier = Modifier.focusRequester(retryFocusRequester)
                ) { contentTint, _ ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Try Again",
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = contentTint
                            )
                        )
                    }
                }

                TvHeroGlassPillButton(
                    glassModifier = secondaryGlass,
                    reduceMotion = reduceMotion,
                    onClickLabel = "Go back",
                    onClick = onBack
                ) { contentTint, _ ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Back",
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = contentTint
                            )
                        )
                    }
                }
            }
        }
    }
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
    val heroBackdropHazeState = remember(detail.id) { HazeState() }
    val ambientHazeState = hazeState

    val visibleCastMembers = remember(castMembers) { castMembers.take(10) }
    val availableSeasons = remember(detail.episodes) {
        detail.episodes.map { it.seasonNumber }.distinct().sorted()
    }
    val hasEpisodesSection = isTv && detail.episodes.isNotEmpty()
    val hasCastSection = visibleCastMembers.isNotEmpty()
    val hasRecommendationsSection = detail.recommendations.isNotEmpty()

    var showFullSynopsisDialog by remember(detail.id) { mutableStateOf(false) }
    var quickActionsEpisode by remember(detail.id) { mutableStateOf<EpisodeItem?>(null) }
    var spotlightCastMember by remember(detail.id) { mutableStateOf<CastMember?>(null) }

    val isAnyLocalOverlayOpen = showFullSynopsisDialog ||
        quickActionsEpisode != null ||
        spotlightCastMember != null
    val isOverlayOpen = isAnyExternalOverlayOpen || isAnyLocalOverlayOpen
    val latestOverlayOpen by rememberUpdatedState(isOverlayOpen)

    val listState = rememberLazyListState()
    val detailsFocusMemory = remember(detail.id, depth) { TvRouteFocusMemory() }
    val detailsFocusRoute = remember(detail.id, depth) { "details:${detail.id}:$depth" }
    val playButtonFocusRequester = remember { FocusRequester() }
    val lastFocusedDetailsKeyHolder = remember(detail.id, depth) { TvFocusKeyHolder() }
    var isHeroFocusActive by remember(detail.id, depth) { mutableStateOf(true) }
    val recordFocusedDetailsKey: (String) -> Unit = remember(detail.id, depth) {
        { focusKey ->
            lastFocusedDetailsKeyHolder.key = focusKey
            val inHero = focusKey.startsWith("details:hero:")
            if (isHeroFocusActive != inHero) {
                isHeroFocusActive = inHero
            }
        }
    }
    var focusRestoreTrigger by remember(detail.id, depth) { mutableIntStateOf(0) }
    var prevOverlayOpen by remember(detail.id, depth) { mutableStateOf(false) }

    LaunchedEffect(detail.id, depth) {
        for (attempt in 0 until 20) {
            withFrameNanos { }
            if (isOverlayOpen) break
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
        // Re-verify after WindowManager / FocusRestorer settles following Dialog dismissal
        // so transient focus teardown never leaves Details unfocused.
        withFrameNanos { }
        withFrameNanos { }
        delay(45L)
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
                if (activeKey.startsWith("details:hero:")) {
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
                    .hazeSource(state = ambientHazeState)
                    .euthopiarAmbientTvCanvas(
                        isAmoled = isAmoled,
                        accentTintProvider = { tvAmbientMoodState.value }
                    )
            )

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 56.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("tv_details_lazy_column")
            ) {
                // 1. CINEMA HERO STAGE
                item(key = "tv_hero_stage") {
                    val primaryGlass = rememberHeroFrostedGlassModifier(
                        heroHazeState = heroBackdropHazeState,
                        shape = ShapeFull,
                        heroMoodColor = heroMoodColor,
                        isPrimaryGlass = true
                    )
                    val pillGlass = rememberHeroFrostedGlassModifier(
                        heroHazeState = heroBackdropHazeState,
                        shape = ShapeFull,
                        heroMoodColor = heroMoodColor
                    )
                    val trimTransformation = remember { TrimTransparentTransformation() }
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
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(state = heroBackdropHazeState)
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
                                            .crossfade(300)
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
                            hazeState = heroBackdropHazeState,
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .clip(ShapeFull)
                                        .background(Color(0xFFDC2626).copy(alpha = 0.22f))
                                        .border(0.5.dp, Color(0xFFEF4444).copy(alpha = 0.45f), ShapeFull)
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFEF4444))
                                    )
                                    Text(
                                        text = "LIVE CHANNEL",
                                        style = TextStyle(
                                            fontFamily = AppFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.08.em,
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
                                        .bitmapConfig(Bitmap.Config.ARGB_8888)
                                        .crossfade(200)
                                        .transformations(trimTransformation)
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
                                        shadow = Shadow(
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
                                        shadow = Shadow(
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
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFeatureSettings = "tnum",
                                            color = Color.White.copy(alpha = 0.80f)
                                        )
                                    )
                                    LinearProgressIndicator(
                                        progress = { heroActionState.progress.coerceIn(0f, 1f) },
                                        color = Accent,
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
                                                    fontSize = 15.sp,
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
                                                    imageVector = Icons.Outlined.Movie,
                                                    contentDescription = null,
                                                    tint = contentTint,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Trailer",
                                                    style = TextStyle(
                                                        fontFamily = AppFontFamily,
                                                        fontSize = 15.sp,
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
                                                imageVector = if (isWatchlist) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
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
                                                    Icons.AutoMirrored.Outlined.PlaylistAddCheck
                                                } else {
                                                    Icons.AutoMirrored.Outlined.PlaylistAdd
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
                                                imageVector = Icons.Outlined.Info,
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
                                                        Icons.AutoMirrored.Filled.VolumeOff
                                                    } else {
                                                        Icons.AutoMirrored.Filled.VolumeUp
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
                    item(key = "tv_episodes_section") {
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
                        val activeResumeSeason = if (resumePlaybackForPlay != null) {
                            targetEpisodeForPlay?.seasonNumber ?: resumePlaybackForPlay.seasonNumber
                        } else null
                        val activeResumeEpisode = if (resumePlaybackForPlay != null && activeResumeSeason == selectedSeason) {
                            targetEpisodeForPlay?.episodeNumber ?: resumePlaybackForPlay.episodeNumber
                        } else null

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(episodesSectionBringIntoView)
                                .testTag("tv_episodes_section")
                        ) {
                            SectionHeader(
                                title = "Episodes",
                                style = sectionLabelStyle,
                                subtitle = "Hold OK or Menu for episode options",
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
                                val seasonSegments = remember(visibleSeasons, selectedSeason, activeResumeSeason) {
                                    visibleSeasons.map { seasonNum ->
                                        TvSegmentedDockOption(
                                            id = "season_$seasonNum",
                                            label = formatTvChapterIndex(seasonNum),
                                            isSelected = seasonNum == selectedSeason,
                                            hasDot = activeResumeSeason == seasonNum && seasonNum != selectedSeason,
                                            focusKey = "details:season:$seasonNum",
                                            testTag = "tv_season_pill_$seasonNum",
                                            onClickLabel = "Season $seasonNum",
                                            onClick = { onSelectSeason(seasonNum) }
                                        )
                                    }
                                }
                                val trailingAllAction = if (availableSeasons.size > 3) {
                                    TvSegmentedDockAction(
                                        label = "All (${availableSeasons.size})",
                                        trailingIcon = Icons.Filled.ExpandMore,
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
                                    hazeState = ambientHazeState,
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
                                        hazeState = ambientHazeState,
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
                                hazeState = ambientHazeState,
                                reduceMotion = reduceMotion,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = horizontalMargin, end = horizontalMargin, bottom = 14.dp)
                            )

                            // Creative Episode Range Chapter Scrubber (> 20 episodes)
                            if (chunkCount > 1) {
                                val chunkOptions = remember(chunkCount, selectedChunkIndex, seasonEpisodes, seasonEpCount, chunkSize, activeResumeEpisode) {
                                    val sourceCount = seasonEpisodes.size
                                    (0 until chunkCount).map { idx ->
                                        val startIdx = idx * chunkSize
                                        val endIdx = minOf((idx + 1) * chunkSize, maxOf(sourceCount, seasonEpCount)) - 1
                                        val startEp = seasonEpisodes.getOrNull(startIdx)?.episodeNumber ?: (startIdx + 1)
                                        val endEp = seasonEpisodes.getOrNull(endIdx)?.episodeNumber ?: (endIdx + 1)
                                        val hasResumeEp = activeResumeEpisode != null && activeResumeEpisode in startEp..endEp
                                        TvSegmentedDockOption(
                                            id = "chunk_$idx",
                                            label = "${formatTvChapterIndex(startEp)}–${formatTvChapterIndex(endEp)}",
                                            isSelected = idx == selectedChunkIndex,
                                            hasDot = hasResumeEp && idx != selectedChunkIndex,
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
                                        hazeState = ambientHazeState,
                                        moodColor = heroMoodColor,
                                        isAmoled = isAmoled,
                                        reduceMotion = reduceMotion,
                                        focusFallbackKey = TV_DETAILS_HERO_PLAY_KEY,
                                        prefixLabel = "CHAPTERS",
                                        dockHeight = 38.dp,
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
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(
                                            items = displayedEpisodes,
                                            key = { ep -> "${ep.id}_${ep.seasonNumber}_${ep.episodeNumber}" }
                                        ) { ep ->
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
                    item(key = "tv_cast_section") {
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
                                    contentPadding = PaddingValues(
                                        start = horizontalMargin,
                                        end = horizontalMargin,
                                        top = 8.dp,
                                        bottom = 8.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    itemsIndexed(
                                        items = visibleCastMembers,
                                        key = { index, member -> "${member.id}_${member.name}_$index" }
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
                    item(key = "tv_recommendations_section") {
                        val cardScaleMode = LocalCardScaleMode.current
                        val recGap = CardDimensions.tvShowcaseGap(cardScaleMode)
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
                                    contentPadding = PaddingValues(
                                        start = horizontalMargin,
                                        end = horizontalMargin,
                                        top = 12.dp,
                                        bottom = 6.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(recGap),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(
                                        items = detail.recommendations,
                                        key = { rec -> "${rec.id}_${rec.provider ?: ""}" }
                                    ) { recItem ->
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

/**
 * TV Episode Card sharing Home's TvShowcaseCardFrame engraving engine:
 * - Unscaled outer hit slot with GPU 1.08f focus lift so neighbors never jitter.
 * - Top-Center flush open-top U-notch badge showing S·E + live Download/Offline/Watched status.
 * - Resting bottom-left anchor lifting into metadata + 2-line synopsis on D-pad focus.
 * - Centered glowing white bottom underline pill beneath the focused card.
 * - Long-Press OK / Menu / Info keys open Hero-mood Episode Quick Actions dialog.
 */
@Composable
private fun TvEpisodeShowcaseCard(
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
        val base = "S${episode.seasonNumber} · E${episode.episodeNumber}"
        if (isWatched) "$base · WATCHED" else base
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
        }.joinToString("  •  ")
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
                .crossfade(220)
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

        // Subtle focus-only hint top-right
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 10.dp, end = 10.dp)
                .graphicsLayer { alpha = focusProgressProvider() * 0.90f }
                .clip(ShapeFull)
                .background(Color.Black.copy(alpha = 0.45f))
                .border(0.5.dp, Color.White.copy(alpha = 0.20f), ShapeFull)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = "Hold · Options",
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.88f)
                )
            )
        }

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
                            fontSize = 13.sp,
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
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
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
private fun TvCastShowcaseCard(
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
                .crossfade(220)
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
                    fontSize = 15.sp,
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
                        fontSize = 13.sp,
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

@Composable
private fun TvDotMetaSeparator(style: TextStyle) {
    Text(
        text = "·",
        style = style.copy(
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.48f)
        ),
        maxLines = 1,
        softWrap = false
    )
}

/**
 * Clean dot-separated editorial hero metadata strip (zero glass pill badges,
 * zero repetition with Top Notch, and zero provider/standalone audio clutter).
 */
@Composable
private fun TvHeroDotMetadataRow(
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
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
            color = Color.White.copy(alpha = 0.92f),
            shadow = textShadow,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        modifier = modifier
    ) {
        var renderedAny = false

        textTokens.forEach { token ->
            if (renderedAny) TvDotMetaSeparator(textStyle)
            Text(
                text = token,
                style = textStyle,
                maxLines = 1,
                softWrap = false
            )
            renderedAny = true
        }

        if (cleanImdb != null) {
            if (renderedAny) TvDotMetaSeparator(textStyle)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_imdb_logo_badge),
                    contentDescription = "IMDb rating",
                    modifier = Modifier.height(13.dp)
                )
                Text(
                    text = cleanImdb,
                    style = textStyle.copy(fontWeight = FontWeight.SemiBold, color = Color.White),
                    maxLines = 1,
                    softWrap = false
                )
            }
            renderedAny = true
        }

        if (cleanRt != null) {
            if (renderedAny) TvDotMetaSeparator(textStyle)
            val (rtText, rtTint) = cleanRt
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_rating_tomato),
                    contentDescription = "Rotten Tomatoes score",
                    colorFilter = ColorFilter.tint(rtTint),
                    modifier = Modifier.size(13.dp)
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
private fun TvDetailsTopMetadataNotch(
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
                add("GENRES" to detail.genres.take(2).joinToString(" · "))
            }
            if (isTv && detail.episodes.isNotEmpty()) {
                add("EPISODES" to "${detail.episodes.size} Total")
            }
            val mergedAudioTracks = (detail.availableAudioTypes + detail.episodes.map { it.audioType }).distinct()
            if (mergedAudioTracks.size > 1) {
                add("AUDIO" to mergedAudioTracks.joinToString(" · ") { audioReleaseTypeLabel(it) })
            }
        }.take(4)
    }

    if (cells.isEmpty()) return

    val notchCornerRadius = 18.dp
    val notchShape = rememberTvBottomRoundedNotchShape(bottomCornerRadius = notchCornerRadius)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(40.dp)
            .widthIn(max = 840.dp)
            .tvCategoryDockGlassSurface(
                shape = notchShape,
                hazeState = hazeState,
                isAmoled = isAmoled,
                isTopNotch = true,
                notchBottomCornerRadius = notchCornerRadius,
                moodColor = moodColor
            )
            .padding(horizontal = 20.dp)
    ) {
        cells.forEachIndexed { index, (label, value) ->
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .width(0.75.dp)
                        .height(14.dp)
                        .background(Color.White.copy(alpha = 0.16f))
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.widthIn(max = 210.dp)
            ) {
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.08.em,
                        color = TextTertiary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = value,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 13.5.sp,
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

private data class TvSegmentedDockOption(
    val id: String,
    val label: String,
    val isSelected: Boolean,
    val hasDot: Boolean = false,
    val focusKey: String,
    val testTag: String?,
    val onClickLabel: String,
    val onClick: () -> Unit
)

private data class TvSegmentedDockAction(
    val label: String,
    val trailingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val focusKey: String,
    val testTag: String?,
    val onClickLabel: String,
    val onClick: () -> Unit
)

@Composable
private fun TvDetailsSegmentedDockBar(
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
    dockHeight: Dp = 42.dp
) {
    if (options.isEmpty() && trailingAction == null) return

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
            if (!prefixLabel.isNullOrBlank()) {
                Text(
                    text = prefixLabel,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.12.em,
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
                                    fontSize = 14.sp,
                                    fontWeight = if (isFocused || option.isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                    color = focusColors.contentColor,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                            if (option.hasDot) {
                                Box(
                                    modifier = Modifier
                                        .size(4.5.dp)
                                        .clip(CircleShape)
                                        .background(if (isFocused) Color(0xFF0B0B0F) else Accent)
                                )
                            }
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
                                fontSize = 14.sp,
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

@Composable
private fun TvModalDialogShell(
    moodColor: Color,
    isAmoled: Boolean,
    maxWidth: Dp,
    onDismiss: () -> Unit,
    testTag: String? = null,
    content: @Composable (requestDismiss: () -> Unit) -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val enterAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    var isClosing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            enterAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing)
            )
        }
    }

    val dismissAnimated: () -> Unit = {
        if (!isClosing) {
            isClosing = true
            if (reduceMotion) {
                onDismiss()
            } else {
                scope.launch {
                    enterAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                    )
                    onDismiss()
                }
            }
        }
    }

    BackHandler(enabled = true) { dismissAnimated() }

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
                    .padding(horizontal = 56.dp, vertical = 36.dp)
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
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

@androidx.compose.runtime.Immutable
private data class TvSeasonBannerSnapshot(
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
private fun TvSeasonBannerStrip(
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
                    .crossfade(180)
                    .build()
            }
        }
        val stillRequest = remember(context, snap.seasonStillUrl, stillWidthPx, stillHeightPx) {
            snap.seasonStillUrl?.takeIf { it.isNotBlank() }?.let { url ->
                ImageRequest.Builder(context)
                    .data(url)
                    .size(stillWidthPx, stillHeightPx)
                    .crossfade(220)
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
                        .border(0.6.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp)),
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
                            fontSize = 13.sp,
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
                                fontSize = 13.5.sp,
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
                                    fontSize = 13.sp,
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

@Composable
private fun TvFullSynopsisDialog(
    detail: MediaDetail,
    isTv: Boolean,
    isLiveTv: Boolean,
    seasonCount: Int,
    moodColor: Color,
    isAmoled: Boolean,
    onDismiss: () -> Unit
) {
    val closeFocusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()
    val scrollScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        delay(50)
        runCatching { closeFocusRequester.requestFocus() }
    }

    val primaryFacts = remember(detail, isTv, isLiveTv, seasonCount) {
        buildList {
            detail.year?.takeIf { it > 0 }?.let { add(it.toString()) }
            detail.contentRating?.takeIf { it.isNotBlank() }?.let { add(it) }
            detail.duration?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (isTv && !isLiveTv && seasonCount > 0) {
                add("$seasonCount ${if (seasonCount == 1) "Season" else "Seasons"}")
            }
            detail.rating?.takeIf { it.isNotBlank() }?.let { add("IMDb $it") }
            detail.rottenTomatoesRating?.takeIf { it.isNotBlank() }?.let { add("RT $it") }
        }.joinToString("  •  ")
    }

    val creditsSummary = remember(detail, isTv, isLiveTv) {
        buildList {
            if (detail.genres.isNotEmpty()) {
                add(detail.genres.take(4).joinToString(", "))
            }
            if (detail.directors.isNotEmpty()) {
                add("Directed by ${detail.directors.take(2).joinToString(", ")}")
            }
            if (isTv && !isLiveTv) {
                val tracks = (detail.availableAudioTypes + detail.episodes.map { it.audioType }).distinct()
                if (tracks.isNotEmpty()) {
                    add(tracks.joinToString(" / ") { audioReleaseTypeLabel(it) })
                }
            }
        }.joinToString("  •  ")
    }

    TvModalDialogShell(
        moodColor = moodColor,
        isAmoled = isAmoled,
        maxWidth = 740.dp,
        onDismiss = onDismiss,
        testTag = "tv_full_synopsis_dialog"
    ) { requestDismiss ->
        Column(
            modifier = Modifier
                .padding(horizontal = 32.dp, vertical = 28.dp)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && scrollState.maxValue > 0) {
                        when (event.key) {
                            Key.DirectionDown -> if (scrollState.canScrollForward) {
                                scrollScope.launch {
                                    scrollState.animateScrollTo((scrollState.value + 160).coerceAtMost(scrollState.maxValue))
                                }
                                return@onPreviewKeyEvent true
                            }
                            Key.DirectionUp -> if (scrollState.canScrollBackward) {
                                scrollScope.launch {
                                    scrollState.animateScrollTo((scrollState.value - 160).coerceAtLeast(0))
                                }
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                    false
                },
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "SYNOPSIS & DETAILS",
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.08.em,
                    color = Color.White.copy(alpha = 0.72f)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sanitizeTitle(detail.title),
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (primaryFacts.isNotBlank()) {
                Text(
                    text = primaryFacts,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 14.sp,
                        fontFeatureSettings = "tnum",
                        color = Color.White.copy(alpha = 0.80f)
                    )
                )
            }
            if (creditsSummary.isNotBlank()) {
                Text(
                    text = creditsSummary,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 14.sp,
                        fontFeatureSettings = "tnum",
                        color = TextSecondary
                    )
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(Color.White.copy(alpha = 0.14f))
            )
            val fullSynopsis = detail.synopsis?.trim()?.takeIf { it.isNotBlank() }
                ?: "No synopsis available for this title."
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(scrollState)
            ) {
                Text(
                    text = fullSynopsis,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 15.5.sp,
                        lineHeight = 24.sp,
                        color = Color.White.copy(alpha = 0.90f)
                    ),
                    modifier = Modifier.testTag("tv_full_synopsis_body")
                )
            }
            if (scrollState.maxValue > 0) {
                Text(
                    text = "Use Up / Down to scroll",
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 12.5.sp,
                        color = Color.White.copy(alpha = 0.52f)
                    )
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                TvModalGlassActionRow(
                    label = "Close",
                    icon = Icons.Outlined.Close,
                    onClick = requestDismiss,
                    highlighted = true,
                    modifier = Modifier
                        .focusRequester(closeFocusRequester)
                        .testTag("tv_full_synopsis_close")
                )
            }
        }
    }
}

@Composable
private fun TvEpisodeQuickActionsDialog(
    seriesTitle: String,
    episode: EpisodeItem,
    playback: PlaybackHistoryEntity?,
    isWatched: Boolean,
    moodColor: Color,
    isAmoled: Boolean,
    onPlay: () -> Unit,
    onToggleWatched: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDismiss: () -> Unit
) {
    val firstFocusRequester = remember { FocusRequester() }
    val progress = resolveEpisodePlaybackFraction(playback)
    val epTitle = resolveTvEpisodeDisplayTitle(episode)

    LaunchedEffect(Unit) {
        delay(50)
        try {
            firstFocusRequester.requestFocus()
        } catch (_: Throwable) {
        }
    }

    TvModalDialogShell(
        moodColor = moodColor,
        isAmoled = isAmoled,
        maxWidth = 580.dp,
        onDismiss = onDismiss,
        testTag = "tv_episode_quick_actions_dialog"
    ) { _ ->
        Column(
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "$seriesTitle · S${episode.seasonNumber} E${episode.episodeNumber}".uppercase(Locale.US),
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.08.em,
                    color = Color.White.copy(alpha = 0.72f)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = epTitle,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = remember(episode.duration, progress, isWatched) {
                buildList {
                    episode.duration?.takeIf { it.isNotBlank() }?.let { add(it) }
                    if (isWatched) add("Watched")
                    else if (progress > 0.02f) add("${(progress * 100f).toInt()}% watched")
                }.joinToString("  •  ")
            }
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 15.sp,
                        fontFeatureSettings = "tnum",
                        color = TextSecondary
                    )
                )
            }
            val episodeSynopsis = episode.description?.trim().orEmpty()
            if (episodeSynopsis.isNotBlank()) {
                val synopsisScroll = rememberScrollState()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 120.dp)
                        .verticalScroll(synopsisScroll)
                ) {
                    Text(
                        text = episodeSynopsis,
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 15.sp,
                            lineHeight = 21.sp,
                            color = Color.White.copy(alpha = 0.84f)
                        ),
                        modifier = Modifier.testTag("tv_ep_action_synopsis")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                TvModalGlassActionRow(
                    label = if (!isWatched && progress > 0.02f) "Resume Episode" else "Play Episode",
                    icon = LucideIcons.Play,
                    onClick = onPlay,
                    highlighted = true,
                    modifier = Modifier
                        .focusRequester(firstFocusRequester)
                        .testTag("tv_ep_action_play")
                )
                TvModalGlassActionRow(
                    label = if (isWatched) "Mark as Unwatched" else "Mark as Watched",
                    icon = if (isWatched) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    onClick = onToggleWatched,
                    modifier = Modifier.testTag("tv_ep_action_watched")
                )
                TvModalGlassActionRow(
                    label = "Add Episode to Playlist",
                    icon = Icons.AutoMirrored.Outlined.PlaylistAdd,
                    onClick = onAddToPlaylist,
                    modifier = Modifier.testTag("tv_ep_action_playlist")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvCastSpotlightDialog(
    member: CastMember,
    moodColor: Color,
    isAmoled: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val closeFocusRequester = remember { FocusRequester() }
    val portraitPx = with(density) { 96.dp.toPx().roundToInt() }
    val personId = remember(member.id) { member.id.trim().toIntOrNull() }
    var spotlight by remember(member.id, member.name) { mutableStateOf<TmdbBridge.PersonSpotlight?>(null) }

    LaunchedEffect(member.id, member.name) {
        spotlight = TmdbBridge.fetchPersonSpotlight(
            personId = personId ?: 0,
            personName = member.name
        )
    }

    LaunchedEffect(Unit) {
        delay(50)
        try {
            closeFocusRequester.requestFocus()
        } catch (_: Throwable) {
        }
    }

    TvModalDialogShell(
        moodColor = moodColor,
        isAmoled = isAmoled,
        maxWidth = 560.dp,
        onDismiss = onDismiss,
        testTag = "tv_cast_spotlight_dialog"
    ) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF141620)),
                    contentAlignment = Alignment.Center
                ) {
                    val initials = member.name.trim()
                        .split(Regex("""\s+"""))
                        .take(2)
                        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                        .joinToString("")
                        .ifBlank { "?" }
                    Text(
                        text = initials,
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.60f)
                        )
                    )
                    val avatarUrl = member.profileUrl?.takeIf { it.isNotBlank() } ?: spotlight?.profileUrl
                    if (!avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(avatarUrl)
                                .size(portraitPx, portraitPx)
                                .crossfade(220)
                                .build(),
                            contentDescription = member.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        0.64f to Color.Transparent,
                                        1.00f to Color(0xFF080A10).copy(alpha = 0.50f)
                                    )
                                )
                                drawCircle(
                                    brush = Brush.verticalGradient(
                                        0.00f to Color.White.copy(alpha = 0.24f),
                                        0.45f to Color.Transparent
                                    ),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                                )
                            }
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "CAST & CREW",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.08.em,
                            color = Color.White.copy(alpha = 0.68f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = spotlight?.name ?: member.name,
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val character = member.character?.trim()?.takeIf { it.isNotBlank() }
                    if (character != null) {
                        Text(
                            text = "As $character",
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 15.sp,
                                color = Color.White.copy(alpha = 0.84f)
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val personFacts = remember(spotlight) {
                        val info = spotlight ?: return@remember ""
                        listOfNotNull(
                            info.knownForDepartment?.takeIf { it.isNotBlank() },
                            info.birthday?.take(4)?.takeIf { it.isNotBlank() }?.let { "Born $it" }
                        ).joinToString("  ·  ")
                    }
                    if (personFacts.isNotBlank()) {
                        Text(
                            text = personFacts,
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 13.sp,
                                fontFeatureSettings = "tnum",
                                color = Color.White.copy(alpha = 0.68f)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val bioExcerpt = spotlight?.biography?.trim()?.takeIf { it.isNotBlank() }
            if (bioExcerpt != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.75.dp)
                        .background(Color.White.copy(alpha = 0.12f))
                )
                Text(
                    text = bioExcerpt,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 14.5.sp,
                        lineHeight = 20.sp,
                        color = Color.White.copy(alpha = 0.82f)
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val knownForTitles = spotlight?.knownForTitles.orEmpty().take(4)
            if (knownForTitles.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "KNOWN FOR",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.08.em,
                            color = Color.White.copy(alpha = 0.62f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        knownForTitles.forEach { title ->
                            Text(
                                text = title,
                                style = TextStyle(
                                    fontFamily = AppFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.90f),
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .widthIn(max = 230.dp)
                                    .clip(ShapeFull)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.20f), ShapeFull)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            TvModalGlassActionRow(
                label = "Close",
                icon = Icons.Outlined.Close,
                onClick = requestDismiss,
                highlighted = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(closeFocusRequester)
            )
        }
    }
}

@Composable
private fun TvModalGlassActionRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    destructive: Boolean = false
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }

    val glassColors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        isPrimary = highlighted,
        unfocusedContainer = if (destructive) {
            Color.White.copy(alpha = 0.06f)
        } else {
            Color.White.copy(alpha = 0.08f)
        },
        primaryUnfocusedContainer = Color.White.copy(alpha = 0.20f),
        focusedContainer = Color.White,
        focusedContentColor = if (destructive) Color(0xFFB91C1C) else Color(0xFF0B0B0F),
        unfocusedContentColor = if (destructive) {
            Color.White.copy(alpha = 0.86f)
        } else {
            TextPrimary
        },
        unfocusedBorderAlpha = when {
            highlighted -> 0.30f
            destructive -> 0.14f
            else -> 0.18f
        },
        reduceMotion = reduceMotion
    )

    val iconTint = when {
        isFocused -> glassColors.contentColor
        destructive -> Color(0xFFFCA5A5)
        else -> glassColors.contentColor
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isFocused) 2f else 0f)
            .tvClickable(
                shape = RoundedCornerShape(14.dp),
                focusedScale = 1.03f,
                pressScale = 0.965f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 6.dp,
                role = androidx.compose.ui.semantics.Role.Button,
                onClickLabel = label,
                onFocusChange = { isFocused = it },
                onClick = onClick
            )
            .clip(RoundedCornerShape(14.dp))
            .background(glassColors.containerColor)
            .border(0.6.dp, glassColors.borderColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontSize = 15.sp,
                fontWeight = if (isFocused || highlighted) FontWeight.Bold else FontWeight.SemiBold,
                color = glassColors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
