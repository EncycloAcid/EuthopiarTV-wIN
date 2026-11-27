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

@Composable
internal fun TvFullSynopsisDialog(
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

    val primaryFactTokens = remember(detail, isTv, isLiveTv, seasonCount) {
        buildList {
            detail.year?.takeIf { it > 0 }?.let { add(it.toString()) }
            detail.contentRating?.takeIf { it.isNotBlank() }?.let { add(it) }
            detail.duration?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (isTv && !isLiveTv && seasonCount > 0) {
                add("$seasonCount ${if (seasonCount == 1) "Season" else "Seasons"}")
            }
            detail.rating?.takeIf { it.isNotBlank() }?.let { add("IMDb $it") }
            detail.rottenTomatoesRating?.takeIf { it.isNotBlank() }?.let { add("RT $it") }
        }
    }

    val creditFactTokens = remember(detail, isTv, isLiveTv) {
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
        }
    }

    TvModalGlassContainer(
        onDismissRequest = onDismiss,
        maxWidth = 740.dp,
        horizontalMargin = Dimens.TvOverscanPadding,
        verticalMargin = Dimens.TvOverscanPadding,
        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 28.dp),
        initialFocusRequester = closeFocusRequester,
        modifier = Modifier.testTag("tv_full_synopsis_dialog")
    ) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                    fontSize = 14.sp,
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
            if (primaryFactTokens.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    primaryFactTokens.forEach { fact ->
                        Text(
                            text = fact,
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 14.sp,
                                fontFeatureSettings = "tnum",
                                color = Color.White.copy(alpha = 0.80f)
                            )
                        )
                    }
                }
            }
            if (creditFactTokens.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    creditFactTokens.forEach { fact ->
                        Text(
                            text = fact,
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontSize = 16.sp,
                                fontFeatureSettings = "tnum",
                                color = TextSecondary
                            )
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HairlineWidth)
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
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        color = Color.White.copy(alpha = 0.90f)
                    ),
                    modifier = Modifier.testTag("tv_full_synopsis_body")
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            TvModalPillButton(
                text = "Close",
                isPrimary = true,
                icon = LucideIcons.Close,
                onClick = requestDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(closeFocusRequester)
                    .testTag("tv_full_synopsis_close")
            )
        }
    }
}

@Composable
internal fun TvEpisodeQuickActionsDialog(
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

    TvModalGlassContainer(
        onDismissRequest = onDismiss,
        maxWidth = 580.dp,
        horizontalMargin = Dimens.TvOverscanPadding,
        verticalMargin = Dimens.TvOverscanPadding,
        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 28.dp),
        initialFocusRequester = firstFocusRequester,
        modifier = Modifier.testTag("tv_episode_quick_actions_dialog")
    ) { requestDismiss ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "$seriesTitle · S${episode.seasonNumber} E${episode.episodeNumber}".uppercase(Locale.US),
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.08.em,
                    fontFeatureSettings = "tnum",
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
                }.joinToString("  ·  ")
            }
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 16.sp,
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
                            fontSize = 16.sp,
                            lineHeight = 23.sp,
                            color = Color.White.copy(alpha = 0.84f)
                        ),
                        modifier = Modifier.testTag("tv_ep_action_synopsis")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TvModalPillButton(
                    text = if (!isWatched && progress > 0.02f) "Resume Episode" else "Play Episode",
                    isPrimary = true,
                    icon = LucideIcons.Play,
                    onClick = onPlay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(firstFocusRequester)
                        .testTag("tv_ep_action_play")
                )
                TvModalPillButton(
                    text = if (isWatched) "Mark as Unwatched" else "Mark as Watched",
                    isPrimary = false,
                    icon = if (isWatched) LucideIcons.VisibilityOff else LucideIcons.Visibility,
                    onClick = onToggleWatched,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tv_ep_action_watched")
                )
                TvModalPillButton(
                    text = "Add Episode to Playlist",
                    isPrimary = false,
                    icon = LucideIcons.PlaylistAdd,
                    onClick = onAddToPlaylist,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tv_ep_action_playlist")
                )
                TvModalPillButton(
                    text = "Cancel",
                    isPrimary = false,
                    icon = LucideIcons.Close,
                    onClick = requestDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tv_ep_action_cancel")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TvCastSpotlightDialog(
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

    TvModalGlassContainer(
        onDismissRequest = onDismiss,
        maxWidth = 560.dp,
        horizontalMargin = Dimens.TvOverscanPadding,
        verticalMargin = Dimens.TvOverscanPadding,
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 24.dp),
        initialFocusRequester = closeFocusRequester,
        modifier = Modifier.testTag("tv_cast_spotlight_dialog")
    ) { requestDismiss ->
        Column(
            modifier = Modifier.fillMaxWidth(),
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
                                .precision(Precision.INEXACT)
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
                            fontSize = 14.sp,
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
                                fontSize = 16.sp,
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
                                fontSize = 14.sp,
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
                        .height(HairlineWidth)
                        .background(Color.White.copy(alpha = 0.12f))
                )
                Text(
                    text = bioExcerpt,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 16.sp,
                        lineHeight = 23.sp,
                        color = Color.White.copy(alpha = 0.84f)
                    ),
                    maxLines = 3,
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
                            fontSize = 14.sp,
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
                                    fontSize = 14.sp,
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
                                    .border(HairlineWidth, Color.White.copy(alpha = 0.20f), ShapeFull)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            TvModalPillButton(
                text = "Close",
                isPrimary = true,
                icon = LucideIcons.Close,
                onClick = requestDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(closeFocusRequester)
            )
        }
    }
}
