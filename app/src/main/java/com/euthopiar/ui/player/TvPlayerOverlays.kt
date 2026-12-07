package com.euthopiar.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.size.Precision
import com.euthopiar.core.model.EpisodeItem
import com.euthopiar.core.network.QualityConflict
import com.euthopiar.data.local.PlaybackHistoryEntity
import com.euthopiar.ui.components.TvModalButtonRow
import com.euthopiar.ui.components.TvModalGlassContainer
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.theme.Accent
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.components.desktopHorizontalDragScroll
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.HudEnterEasing
import com.euthopiar.ui.theme.HudExitEasing
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.Motion
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.util.UserError
import kotlinx.coroutines.delay
import kotlin.math.ceil

/**
 * Full-width bottom Cinema Episodes Theatre Browser powered by TMDB episode stills, runtimes & synopses.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun TvCinemaEpisodesSheet(
    uiState: PlayerUiState,
    onSelectSeason: (Int) -> Unit,
    onSelectEpisode: (EpisodeItem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }

    val reduceMotion = LocalReduceMotion.current
    val selectedSeason = uiState.selectedSeasonForSelector
    val totalSeasons = if (uiState.availableSeasons.isNotEmpty()) uiState.availableSeasons.distinct().size else 1
    val seasonEpisodes = remember(uiState.availableEpisodes, selectedSeason) {
        val exact = uiState.availableEpisodes.filter { it.seasonNumber == selectedSeason }
        if (exact.isNotEmpty()) exact else uiState.availableEpisodes
    }
    val currentPlayingIndex = remember(seasonEpisodes, uiState.seasonNumber, uiState.episodeNumber) {
        seasonEpisodes.indexOfFirst {
            it.seasonNumber == uiState.seasonNumber && it.episodeNumber == uiState.episodeNumber
        }.coerceAtLeast(0)
    }
    var focusedEpisode by remember(selectedSeason) {
        mutableStateOf(seasonEpisodes.getOrNull(currentPlayingIndex) ?: seasonEpisodes.firstOrNull())
    }
    LaunchedEffect(selectedSeason, seasonEpisodes, currentPlayingIndex) {
        val current = focusedEpisode
        val stillPresent = current != null && seasonEpisodes.any {
            it.seasonNumber == current.seasonNumber && it.episodeNumber == current.episodeNumber
        }
        if (!stillPresent) {
            focusedEpisode = seasonEpisodes.getOrNull(currentPlayingIndex) ?: seasonEpisodes.firstOrNull()
        }
    }
    var isSeasonBarFocused by remember { mutableStateOf(false) }
    val seasonBandAlpha by animateFloatAsState(
        targetValue = if (isSeasonBarFocused) 1f else 0.74f,
        animationSpec = if (reduceMotion) snap() else tween(Motion.DurationHudExit, easing = HudExitEasing),
        label = "tvSeasonBandAlpha"
    )
    val railBandAlpha by animateFloatAsState(
        targetValue = if (isSeasonBarFocused) 0.78f else 1f,
        animationSpec = if (reduceMotion) snap() else tween(Motion.DurationHudExit, easing = HudExitEasing),
        label = "tvEpisodesBandAlpha"
    )

    val seasonBarFocusRequester = remember { FocusRequester() }
    val episodesRowFocusRequester = remember { FocusRequester() }
    val activeEpisodeFocusRequester = remember { FocusRequester() }
    val density = LocalDensity.current
    val horizontalBringSpec = rememberTvCleanListBringIntoViewSpec(topClearancePx = with(density) { 48.dp.toPx() })
    var hasInitiallyFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.56f)),
        contentAlignment = Alignment.BottomCenter
    ) {
        TvEpisodesSheetGradientContainer {
            if (totalSeasons > 1) {
                TvEpisodesSeasonBar(
                    seasons = uiState.availableSeasons.ifEmpty { listOf(selectedSeason) },
                    selectedSeason = selectedSeason, seasonNames = uiState.seasonNames,
                    seasonYears = uiState.seasonYears, episodeCount = seasonEpisodes.size,
                    barFocusRequester = seasonBarFocusRequester,
                    downFocusRequester = if (seasonEpisodes.isNotEmpty()) episodesRowFocusRequester else null,
                    onBandFocused = { isSeasonBarFocused = true }, onSelectSeason = onSelectSeason,
                    modifier = Modifier.alpha(seasonBandAlpha)
                )
            }
            TvFocusedEpisodeInspector(episode = focusedEpisode, uiState = uiState)
            TvCinemaEpisodesRail(
                uiState = uiState, selectedSeason = selectedSeason,
                totalSeasons = totalSeasons,
                horizontalBringSpec = horizontalBringSpec,
                episodesRowFocusRequester = episodesRowFocusRequester,
                activeEpisodeFocusRequester = activeEpisodeFocusRequester,
                seasonBarFocusRequester = seasonBarFocusRequester,
                hasInitiallyFocused = hasInitiallyFocused,
                onMarkInitiallyFocused = { hasInitiallyFocused = true },
                onBandFocused = { isSeasonBarFocused = false },
                onFocusEpisode = { focusedEpisode = it }, onSelectEpisode = onSelectEpisode,
                modifier = Modifier.alpha(railBandAlpha)
            )
        }
    }
}

@Composable
private fun TvEpisodesSheetGradientContainer(
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.12f to Color(0xEB08080C),
                    0.30f to Color(0xFA08080C),
                    1.0f to Color(0xFF07070A)
                )
            )
            .padding(top = 34.dp, bottom = Dimens.TvOverscanPadding)
            .focusGroup()
            .testTag("tv_player_episodes_sheet"),
        content = content
    )
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
private fun TvCinemaEpisodesRail(
    uiState: PlayerUiState,
    selectedSeason: Int,
    totalSeasons: Int,
    horizontalBringSpec: BringIntoViewSpec,
    episodesRowFocusRequester: FocusRequester,
    activeEpisodeFocusRequester: FocusRequester,
    seasonBarFocusRequester: FocusRequester,
    hasInitiallyFocused: Boolean,
    onMarkInitiallyFocused: () -> Unit,
    onBandFocused: () -> Unit,
    onFocusEpisode: (EpisodeItem) -> Unit,
    onSelectEpisode: (EpisodeItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    AnimatedContent(
        targetState = selectedSeason,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(snap()).togetherWith(fadeOut(snap()))
            } else if (targetState > initialState) {
                (slideInHorizontally(tween(180, easing = HudEnterEasing)) { width -> width / 6 } +
                    fadeIn(tween(180, easing = HudEnterEasing)))
                    .togetherWith(
                        slideOutHorizontally(tween(Motion.DurationHudExit, easing = HudExitEasing)) { width -> -width / 6 } +
                            fadeOut(tween(Motion.DurationHudExit, easing = HudExitEasing))
                    )
            } else {
                (slideInHorizontally(tween(180, easing = HudEnterEasing)) { width -> -width / 6 } +
                    fadeIn(tween(180, easing = HudEnterEasing)))
                    .togetherWith(
                        slideOutHorizontally(tween(Motion.DurationHudExit, easing = HudExitEasing)) { width -> width / 6 } +
                            fadeOut(tween(Motion.DurationHudExit, easing = HudExitEasing))
                    )
            }
        },
        label = "tvSeasonRailTransition",
        modifier = modifier
    ) { pageSeason ->
        val isCurrentSeasonPage = pageSeason == selectedSeason
        val pageEpisodes = remember(uiState.availableEpisodes, pageSeason) {
            val exact = uiState.availableEpisodes.filter { it.seasonNumber == pageSeason }
            if (exact.isNotEmpty()) exact else uiState.availableEpisodes
        }
        val pagePlayingIndex = remember(pageEpisodes, uiState.seasonNumber, uiState.episodeNumber) {
            pageEpisodes.indexOfFirst {
                it.seasonNumber == uiState.seasonNumber && it.episodeNumber == uiState.episodeNumber
            }.coerceAtLeast(0)
        }
        val pageTargetIndex = remember(pageSeason, uiState.seasonNumber, pagePlayingIndex) {
            if (pageSeason == uiState.seasonNumber) pagePlayingIndex else 0
        }
        val pageListState = remember(pageSeason) {
            LazyListState(firstVisibleItemIndex = pageTargetIndex)
        }
        val pageRowFocusRequester = if (isCurrentSeasonPage) {
            episodesRowFocusRequester
        } else {
            remember(pageSeason) { FocusRequester() }
        }
        val pageActiveFocusRequester = if (isCurrentSeasonPage) {
            activeEpisodeFocusRequester
        } else {
            remember(pageSeason) { FocusRequester() }
        }

        LaunchedEffect(isCurrentSeasonPage, pageSeason, pageEpisodes.size, uiState.isEpisodesLoading, hasInitiallyFocused) {
            if (!isCurrentSeasonPage) return@LaunchedEffect
            if (pageEpisodes.isNotEmpty()) {
                runCatching { pageListState.scrollToItem(pageTargetIndex) }
                if (!hasInitiallyFocused) {
                    var focused = false
                    for (frame in 0 until 6) {
                        withFrameNanos { }
                        focused = runCatching { pageActiveFocusRequester.requestFocus(); true }.getOrDefault(false)
                        if (focused) break
                    }
                    if (!focused) {
                        runCatching { pageRowFocusRequester.requestFocus() }
                    }
                    onMarkInitiallyFocused()
                }
            } else if (totalSeasons > 1 && !uiState.isEpisodesLoading && !hasInitiallyFocused) {
                repeat(2) { withFrameNanos { } }
                runCatching { seasonBarFocusRequester.requestFocus() }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { canFocus = isCurrentSeasonPage }
        ) {
            if (uiState.isEpisodesLoading && pageEpisodes.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 48.dp, vertical = 48.dp)
                ) {
                    BufferingSpinnerArc(modifier = Modifier.size(18.dp))
                    Text(
                        text = "Loading episodes from TMDB…",
                        style = AppTypography.labelLarge.copy(fontSize = 16.sp),
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            } else if (pageEpisodes.isEmpty()) {
                Text(
                    text = "No episodes available for Season $pageSeason.",
                    style = AppTypography.bodyMedium.copy(fontSize = 16.sp),
                    color = Color.White.copy(alpha = 0.60f),
                    modifier = Modifier.padding(horizontal = Dimens.TvOverscanPadding, vertical = 44.dp)
                )
            } else {
                CompositionLocalProvider(LocalBringIntoViewSpec provides horizontalBringSpec) {
                    LazyRow(
                        state = pageListState,
                        contentPadding = PaddingValues(horizontal = Dimens.TvOverscanPadding, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .desktopHorizontalDragScroll(pageListState)
                            .onFocusChanged { if (it.hasFocus) onBandFocused() }
                            .focusRequester(pageRowFocusRequester)
                            .focusRestorer()
                            .focusGroup()
                            .testTag("tv_episodes_card_rail")
                    ) {
                        itemsIndexed(
                            items = pageEpisodes,
                            key = { index, ep -> "${ep.seasonNumber}_${ep.episodeNumber}_${ep.id.ifBlank { index.toString() }}" },
                            contentType = { _, _ -> "episode_card" }
                        ) { index, episode ->
                            val isPlayingNow = episode.seasonNumber == uiState.seasonNumber &&
                                episode.episodeNumber == uiState.episodeNumber
                            val history = uiState.episodePlaybackMap[episode.seasonNumber to episode.episodeNumber]
                            TvCinemaEpisodeStillCard(
                                episode = episode,
                                fallbackBackdrop = uiState.backdropUrl ?: uiState.posterUrl,
                                isPlayingNow = isPlayingNow,
                                history = history,
                                isFirst = index == 0,
                                isLast = index == pageEpisodes.lastIndex,
                                upFocusRequester = if (totalSeasons > 1) seasonBarFocusRequester else null,
                                focusRequester = if (index == pageTargetIndex) pageActiveFocusRequester else null,
                                onFocused = { onFocusEpisode(episode) },
                                onClick = { onSelectEpisode(episode) }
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
private fun TvEpisodesSeasonBar(
    seasons: List<Int>,
    selectedSeason: Int,
    seasonNames: Map<Int, String>,
    seasonYears: Map<Int, Int>,
    episodeCount: Int,
    barFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester?,
    onBandFocused: () -> Unit,
    onSelectSeason: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackShape = remember { RoundedCornerShape(12.dp) }
    val selectedSeasonFocusRequester = remember { FocusRequester() }
    val seasonsListState = rememberLazyListState()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.TvOverscanPadding)
            .onFocusChanged { if (it.hasFocus) onBandFocused() }
    ) {
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(trackShape)
                .background(Color.White.copy(alpha = 0.05f), trackShape)
                .border(HairlineWidth, Color.White.copy(alpha = 0.09f), trackShape)
                .padding(4.dp)
        ) {
            LazyRow(
                state = seasonsListState,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .desktopHorizontalDragScroll(seasonsListState)
                    .focusRequester(barFocusRequester)
                    .focusProperties { enter = { selectedSeasonFocusRequester } }
                    .focusRestorer(onRestoreFailed = { selectedSeasonFocusRequester })
                    .focusGroup()
            ) {
                itemsIndexed(
                    items = seasons,
                    key = { _, s -> "season_$s" },
                    contentType = { _, _ -> "season_pill" }
                ) { index, season ->
                    val customName = seasonNames[season]?.trim()?.takeIf {
                        it.isNotBlank() && !it.equals("Season $season", ignoreCase = true)
                    }
                    val label = if (customName != null && customName.length <= 22) {
                        "S$season · $customName"
                    } else {
                        "Season $season"
                    }
                    val isSelected = season == selectedSeason
                    TvSeasonPillButton(
                        label = label,
                        isSelected = isSelected,
                        isFirst = index == 0,
                        isLast = index == seasons.lastIndex,
                        downFocusRequester = downFocusRequester,
                        onClick = { onSelectSeason(season) },
                        modifier = if (isSelected) Modifier.focusRequester(selectedSeasonFocusRequester) else Modifier
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        val seasonYear = seasonYears[selectedSeason]
        val summary = listOfNotNull(
            seasonYear?.toString(),
            if (episodeCount == 1) "1 episode" else "$episodeCount episodes"
        ).joinToString(" · ")
        Text(
            text = summary,
            style = AppTypography.labelMedium.copy(fontSize = 14.sp, fontFeatureSettings = "tnum"),
            color = Color.White.copy(alpha = 0.54f),
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvSeasonPillButton(
    label: String,
    isSelected: Boolean,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    downFocusRequester: FocusRequester?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }
    val segmentShape = remember { RoundedCornerShape(8.dp) }

    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isSelected -> Color.White.copy(alpha = 0.14f)
            else -> Color.Transparent
        },
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(110, easing = HudEnterEasing),
        label = "tvSeasonPillBg"
    )
    val inkColor = when {
        isFocused -> TvFocusInk
        isSelected -> Color.White
        else -> Color.White.copy(alpha = 0.66f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(40.dp)
            .clip(segmentShape)
            .background(bgColor, segmentShape)
            .focusProperties {
                up = FocusRequester.Cancel
                if (isFirst) left = FocusRequester.Cancel
                if (isLast) right = FocusRequester.Cancel
                if (downFocusRequester != null) down = downFocusRequester
            }
            .tvClickable(
                shape = segmentShape,
                focusedScale = 1.02f,
                pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClick = onClick
            )
            .padding(horizontal = 14.dp)
    ) {
        Text(
            text = label,
            style = AppTypography.labelMedium.copy(
                fontSize = 16.sp,
                fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = inkColor,
            maxLines = 1
        )
    }
}

@Composable
private fun TvFocusedEpisodeInspector(
    episode: EpisodeItem?,
    uiState: PlayerUiState
) {
    if (episode == null) return
    val isCurrent = episode.seasonNumber == uiState.seasonNumber && episode.episodeNumber == uiState.episodeNumber
    val history = uiState.episodePlaybackMap[episode.seasonNumber to episode.episodeNumber]
    val progressPct = if (history != null && history.durationMs > 0L && !history.isCompleted) {
        ((history.currentPositionMs.toFloat() / history.durationMs.toFloat()) * 100f).toInt().coerceIn(1, 99)
    } else null

    val statusBadge = when {
        isCurrent -> "Now playing"
        history?.isCompleted == true -> "Watched"
        progressPct != null -> "$progressPct% watched"
        else -> null
    }

    val epCode = "S${episode.seasonNumber.toString().padStart(2, '0')}E${episode.episodeNumber.toString().padStart(2, '0')}"
    val cleanTitle = episode.title.ifBlank { "Episode ${episode.episodeNumber}" }
    val badgeShape = remember { RoundedCornerShape(7.dp) }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.TvOverscanPadding)
            .testTag("tv_episode_inspector")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "$epCode · $cleanTitle",
                style = AppTypography.titleMedium.copy(
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            episode.duration?.takeIf { it.isNotBlank() }?.let { dur ->
                Text(
                    text = dur,
                    style = AppTypography.labelMedium.copy(fontSize = 14.sp, fontFeatureSettings = "tnum"),
                    color = Color.White.copy(alpha = 0.60f),
                    maxLines = 1
                )
            }
            if (statusBadge != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(badgeShape)
                        .background(Color.White.copy(alpha = if (isCurrent) 0.16f else 0.10f), badgeShape)
                        .border(HairlineWidth, Color.White.copy(alpha = if (isCurrent) 0.24f else 0.14f), badgeShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = statusBadge,
                        style = AppTypography.labelSmall.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
        }

        val desc = episode.description?.trim()?.takeIf { it.isNotBlank() }
        if (desc != null) {
            Text(
                text = desc,
                style = AppTypography.bodyMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
                color = Color.White.copy(alpha = 0.66f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(0.76f)
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvCinemaEpisodeStillCard(
    episode: EpisodeItem,
    fallbackBackdrop: String?,
    isPlayingNow: Boolean,
    history: PlaybackHistoryEntity?,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    upFocusRequester: FocusRequester? = null,
    focusRequester: FocusRequester?,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val artworkUrl = episode.thumbnail?.takeIf { it.isNotBlank() } ?: fallbackBackdrop
    val progress = if (history != null && history.durationMs > 0L) {
        (history.currentPositionMs.toFloat() / history.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val cardShape = remember { RoundedCornerShape(12.dp) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .width(252.dp)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .focusProperties {
                up = upFocusRequester ?: FocusRequester.Cancel
                down = FocusRequester.Cancel
                if (isFirst) left = FocusRequester.Cancel
                if (isLast) right = FocusRequester.Cancel
            }
            .tvClickable(
                shape = cardShape,
                focusedScale = 1.04f,
                pressScale = 0.985f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedBorderColor = Color.Transparent,
                focusedElevation = 0.dp,
                onFocusChange = { focused -> isFocused = focused; if (focused) onFocused() },
                onClick = onClick
            )
            .testTag("tv_episode_card_s${episode.seasonNumber}_e${episode.episodeNumber}")
    ) {
        TvEpisodeStillArtworkBox(
            episode = episode,
            artworkUrl = artworkUrl,
            cardShape = cardShape,
            isFocused = isFocused,
            isPlayingNow = isPlayingNow,
            isCompleted = history?.isCompleted == true,
            progress = progress
        )
        Text(
            text = episode.title.ifBlank { "Episode ${episode.episodeNumber}" },
            style = AppTypography.labelLarge.copy(
                fontSize = 16.sp,
                fontWeight = if (isFocused || isPlayingNow) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun TvEpisodeStillArtworkBox(
    episode: EpisodeItem,
    artworkUrl: String?,
    cardShape: RoundedCornerShape,
    isFocused: Boolean,
    isPlayingNow: Boolean,
    isCompleted: Boolean,
    progress: Float
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(142.dp)
            .clip(cardShape)
            .background(Color(0xFF14141B))
            .border(
                width = if (isFocused) 2.dp else if (isPlayingNow) 1.dp else HairlineWidth,
                color = when {
                    isFocused -> Color.White
                    isPlayingNow -> Color.White.copy(alpha = 0.40f)
                    else -> Color.White.copy(alpha = 0.12f)
                },
                shape = cardShape
            )
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(artworkUrl)
                    .size(504, 284)
                    .precision(Precision.INEXACT)
                    .build(),
                contentDescription = episode.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(0.0f to Color.Transparent, 0.55f to Color.Transparent, 1.0f to Color.Black.copy(alpha = 0.82f))
            )
        )
        TvEpisodeStillStatusBadge(
            isPlayingNow = isPlayingNow,
            isCompleted = isCompleted,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (progress > 0f) 10.dp else 8.dp)
        ) {
            Text(
                text = "E${episode.episodeNumber.toString().padStart(2, '0')}",
                style = AppTypography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                color = Color.White
            )
            episode.duration?.takeIf { it.isNotBlank() }?.let { dur ->
                Text(
                    text = dur,
                    style = AppTypography.labelSmall.copy(fontSize = 14.sp, fontFeatureSettings = "tnum"),
                    color = Color.White.copy(alpha = 0.80f)
                )
            }
        }
        if (progress > 0f && !isCompleted) {
            Box(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.22f))
            ) {
                Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(progress).background(Accent))
            }
        }
    }
}

@Composable
private fun TvEpisodeStillStatusBadge(
    isPlayingNow: Boolean,
    isCompleted: Boolean,
    modifier: Modifier = Modifier
) {
    if (isPlayingNow) {
        val badgeShape = remember { RoundedCornerShape(7.dp) }
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .clip(badgeShape)
                .background(Color.Black.copy(alpha = 0.78f), badgeShape)
                .border(HairlineWidth, Color.White.copy(alpha = 0.28f), badgeShape)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = "Playing",
                style = AppTypography.labelSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
                color = Color.White
            )
        }
    } else if (isCompleted) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.74f))
                .border(HairlineWidth, Color.White.copy(alpha = 0.30f), CircleShape)
        ) {
            Icon(imageVector = LucideIcons.Check, contentDescription = "Watched", tint = Color.White, modifier = Modifier.size(13.dp))
        }
    }
}

/**
 * TV Skip Intro / Skip Outro floating obsidian pill with animated 8-second perimeter countdown timer.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvSkipIntroOverlay(
    visible: Boolean,
    isOutro: Boolean,
    skipLabel: String,
    controlsVisible: Boolean,
    onSkip: () -> Unit,
    onDismiss: () -> Unit,
    onOpenControls: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val skipFocusRequester = remember { FocusRequester() }
    val animProgress = remember { Animatable(1f) }
    val durationMs = 8_000

    LaunchedEffect(visible, isOutro) {
        if (visible) {
            animProgress.snapTo(1f)
            animProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
            )
            onDismiss()
        }
    }

    LaunchedEffect(visible, controlsVisible) {
        if (visible && !controlsVisible) {
            for (frame in 0 until 6) {
                withFrameNanos { }
                if (runCatching { skipFocusRequester.requestFocus(); true }.getOrDefault(false)) break
            }
        }
    }

    val remainingSeconds = ceil(animProgress.value * (durationMs / 1000f)).toInt().coerceIn(1, 8)

    AnimatedVisibility(
        visible = visible,
        enter = if (reduceMotion) fadeIn(snap()) else fadeIn(tween(200, easing = HudEnterEasing)) + scaleIn(tween(200, easing = HudEnterEasing), initialScale = 0.95f),
        exit = if (reduceMotion) fadeOut(snap()) else fadeOut(tween(Motion.DurationHudExit, easing = HudExitEasing)) + scaleOut(tween(Motion.DurationHudExit, easing = HudExitEasing), targetScale = 0.96f),
        modifier = modifier
    ) {
        TvSkipIntroActionRow(
            isOutro = isOutro,
            skipLabel = skipLabel,
            remainingSeconds = remainingSeconds,
            progress = animProgress.value,
            controlsVisible = controlsVisible,
            skipFocusRequester = skipFocusRequester,
            onSkip = onSkip,
            onDismiss = onDismiss,
            onOpenControls = onOpenControls
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvSkipIntroActionRow(
    isOutro: Boolean,
    skipLabel: String,
    remainingSeconds: Int,
    progress: Float,
    controlsVisible: Boolean,
    skipFocusRequester: FocusRequester,
    onSkip: () -> Unit,
    onDismiss: () -> Unit,
    onOpenControls: () -> Unit
) {
    var skipBackArmed by remember { mutableStateOf(false) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .focusGroup()
            .onPreviewKeyEvent { event ->
                val isBack = event.key == Key.Back || event.key == Key.Escape ||
                    event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_BACK ||
                    event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_ESCAPE
                if (isBack) {
                    when (event.type) {
                        KeyEventType.KeyDown -> {
                            if (event.nativeKeyEvent.repeatCount == 0) skipBackArmed = true
                            true
                        }
                        KeyEventType.KeyUp -> {
                            val armed = skipBackArmed
                            skipBackArmed = false
                            if (armed && !event.nativeKeyEvent.isCanceled) onDismiss()
                            true
                        }
                        else -> false
                    }
                } else if (event.type == KeyEventType.KeyDown && !controlsVisible) {
                    when (event.key) {
                        Key.DirectionUp -> {
                            onOpenControls()
                            true
                        }
                        Key.DirectionDown -> {
                            onDismiss()
                            true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        TvSkipIntroCountdownPill(
            isOutro = isOutro,
            skipLabel = skipLabel,
            remainingSeconds = remainingSeconds,
            progress = progress,
            skipFocusRequester = skipFocusRequester,
            onSkip = onSkip
        )
        TvCinemaCircleIconButton(
            icon = LucideIcons.Close,
            contentDescription = "Dismiss",
            size = 40.dp,
            restingAlpha = 0.14f,
            onClick = onDismiss,
            modifier = Modifier.testTag("tv_skip_dismiss_button")
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvSkipIntroCountdownPill(
    isOutro: Boolean,
    skipLabel: String,
    remainingSeconds: Int,
    progress: Float,
    skipFocusRequester: FocusRequester,
    onSkip: () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    var isSkipFocused by remember { mutableStateOf(false) }
    val pillShape = remember { RoundedCornerShape(10.dp) }
    val badgeShape = remember { RoundedCornerShape(6.dp) }
    val bgColor by animateColorAsState(
        targetValue = if (isSkipFocused) Color.White else TvOverlayCardSurface,
        animationSpec = if (reduceMotion || !isSkipFocused) snap() else tween(110, easing = HudEnterEasing),
        label = "tvSkipBg"
    )
    val inkColor = if (isSkipFocused) TvFocusInk else Color.White
    val trackColor = if (isSkipFocused) Color(0x260B0B0F) else Color.White.copy(alpha = 0.16f)
    val activeStrokeColor = if (isSkipFocused) TvFocusInk else Color.White.copy(alpha = 0.92f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .height(44.dp)
            .clip(pillShape)
            .background(bgColor, pillShape)
            .drawWithContent {
                drawContent()
                val strokeW = 1.6.dp.toPx()
                if (size.width > strokeW && size.height > strokeW) {
                    val half = strokeW / 2f
                    val rPx = 10.dp.toPx()
                    val path = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(Offset(half, half), Size(size.width - strokeW, size.height - strokeW)),
                                cornerRadius = CornerRadius(rPx, rPx)
                            )
                        )
                    }
                    drawPath(path = path, color = trackColor, style = Stroke(width = strokeW))
                    if (progress > 0.005f) {
                        val pm = PathMeasure().apply { setPath(path, forceClosed = true) }
                        val seg = Path()
                        pm.getSegment(0f, pm.length * progress, seg, startWithMoveTo = true)
                        drawPath(path = seg, color = activeStrokeColor, style = Stroke(width = strokeW, cap = StrokeCap.Round))
                    }
                }
            }
            .focusRequester(skipFocusRequester)
            .tvClickable(
                shape = pillShape, focusedScale = 1.03f, pressScale = 0.98f,
                unfocusedBorderWidth = 0.dp, unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp, focusedBorderColor = Color.Transparent, focusedElevation = 0.dp,
                onFocusChange = { isSkipFocused = it }, onClick = onSkip
            )
            .padding(horizontal = 16.dp)
            .testTag(if (isOutro) "tv_skip_outro_pill" else "tv_skip_intro_pill")
    ) {
        Icon(imageVector = LucideIcons.FastForward, contentDescription = null, tint = inkColor, modifier = Modifier.size(16.dp))
        Text(text = skipLabel, style = AppTypography.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium), color = inkColor, maxLines = 1)
        Text(
            text = "${remainingSeconds}s",
            style = AppTypography.labelSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
            color = if (isSkipFocused) Color.White else Color.White.copy(alpha = 0.90f),
            modifier = Modifier
                .clip(badgeShape)
                .background(if (isSkipFocused) TvFocusInk else Color.White.copy(alpha = 0.14f), badgeShape)
                .padding(horizontal = 6.dp, vertical = 2.dp)
                .testTag("tv_skip_countdown_badge")
        )
    }
}

/**
 * TV Up Next Episode Countdown cinema card with 16:9 TMDB thumbnail still & animated countdown progress bar.
 */
@Composable
fun TvUpNextCountdownCard(
    visible: Boolean,
    nextEpisode: EpisodeItem?,
    countdownSeconds: Int,
    totalSeconds: Int = 10,
    fallbackBackdrop: String? = null,
    controlsVisible: Boolean,
    onPlayNow: () -> Unit,
    onDismiss: () -> Unit,
    onOpenControls: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val playNextFocusRequester = remember { FocusRequester() }
    LaunchedEffect(visible, controlsVisible) {
        if (visible && !controlsVisible) {
            for (frame in 0 until 6) {
                withFrameNanos { }
                if (runCatching { playNextFocusRequester.requestFocus(); true }.getOrDefault(false)) break
            }
        }
    }

    val reduceMotion = LocalReduceMotion.current
    val safeTotal = totalSeconds.coerceAtLeast(1)
    val progress by animateFloatAsState(
        targetValue = (countdownSeconds.coerceIn(0, safeTotal).toFloat() / safeTotal.toFloat()),
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 320, easing = LinearEasing),
        label = "tvUpNextProgress"
    )

    AnimatedVisibility(
        visible = visible && nextEpisode != null,
        enter = if (reduceMotion) fadeIn(snap()) else fadeIn(tween(220, easing = HudEnterEasing)) + slideInVertically(tween(220, easing = HudEnterEasing)) { it / 3 },
        exit = if (reduceMotion) fadeOut(snap()) else fadeOut(tween(Motion.DurationHudExit, easing = HudExitEasing)) + slideOutVertically(tween(Motion.DurationHudExit, easing = HudExitEasing)) { it / 3 },
        modifier = modifier
    ) {
        if (nextEpisode != null) {
            TvUpNextCountdownSurface(
                nextEpisode = nextEpisode,
                countdownSeconds = countdownSeconds,
                progress = progress,
                fallbackBackdrop = fallbackBackdrop,
                controlsVisible = controlsVisible,
                playNextFocusRequester = playNextFocusRequester,
                onPlayNow = onPlayNow,
                onDismiss = onDismiss,
                onOpenControls = onOpenControls
            )
        }
    }
}

@Composable
private fun TvUpNextCountdownSurface(
    nextEpisode: EpisodeItem,
    countdownSeconds: Int,
    progress: Float,
    fallbackBackdrop: String?,
    controlsVisible: Boolean,
    playNextFocusRequester: FocusRequester,
    onPlayNow: () -> Unit,
    onDismiss: () -> Unit,
    onOpenControls: () -> Unit
) {
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvUpNextMood")
    val cardShape = remember { RoundedCornerShape(20.dp) }
    val thumbUrl = nextEpisode.thumbnail?.takeIf { it.isNotBlank() } ?: fallbackBackdrop
    var upNextBackArmed by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .width(388.dp)
            .heroMoodGlassSurface(shape = cardShape, moodColor = moodColor, isAmoled = isAmoled, solidAlpha = 0.92f)
            .border(HairlineWidth, Color.White.copy(alpha = 0.16f), cardShape)
            .padding(18.dp)
            .focusGroup()
            .onPreviewKeyEvent { event ->
                val isBack = event.key == Key.Back || event.key == Key.Escape ||
                    event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_BACK ||
                    event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_ESCAPE
                if (isBack) {
                    when (event.type) {
                        KeyEventType.KeyDown -> {
                            if (event.nativeKeyEvent.repeatCount == 0) upNextBackArmed = true
                            true
                        }
                        KeyEventType.KeyUp -> {
                            val armed = upNextBackArmed
                            upNextBackArmed = false
                            if (armed && !event.nativeKeyEvent.isCanceled) onDismiss()
                            true
                        }
                        else -> false
                    }
                } else if (!controlsVisible && event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionUp -> {
                            onOpenControls()
                            true
                        }
                        Key.DirectionDown -> {
                            onDismiss()
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .testTag("tv_up_next_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Up next in ${countdownSeconds.coerceAtLeast(0)}s",
                style = AppTypography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp, fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.68f)
            )
            TvCinemaCircleIconButton(
                icon = LucideIcons.Close, contentDescription = "Dismiss Up Next", size = 30.dp, restingAlpha = 0.08f,
                onClick = onDismiss, modifier = Modifier.testTag("tv_up_next_dismiss_button")
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth().height(2.5.dp).clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f)).testTag("tv_up_next_progress_bar")
        ) {
            Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).clip(CircleShape).background(Color.White))
        }
        TvUpNextEpisodePreviewRow(nextEpisode = nextEpisode, thumbUrl = thumbUrl)
        TvCinemaActionPill(
            label = "Play Next Episode", icon = LucideIcons.Play, isPrimary = true, onClick = onPlayNow,
            modifier = Modifier.fillMaxWidth().focusRequester(playNextFocusRequester).testTag("tv_up_next_play_button")
        )
    }
}

@Composable
private fun TvUpNextEpisodePreviewRow(
    nextEpisode: EpisodeItem,
    thumbUrl: String?
) {
    val thumbShape = remember { RoundedCornerShape(10.dp) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(width = 112.dp, height = 63.dp)
                .clip(thumbShape)
                .background(Color(0xFF16161E))
                .border(HairlineWidth, Color.White.copy(alpha = 0.14f), thumbShape)
        ) {
            if (!thumbUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(thumbUrl)
                        .size(224, 126)
                        .precision(Precision.INEXACT)
                        .build(),
                    contentDescription = nextEpisode.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            val codeAndDur = listOfNotNull(
                "S${nextEpisode.seasonNumber}E${nextEpisode.episodeNumber}",
                nextEpisode.duration?.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            Text(
                text = codeAndDur,
                style = AppTypography.labelSmall.copy(fontSize = 14.sp, fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.66f),
                maxLines = 1
            )
            Text(
                text = nextEpisode.title.ifBlank { "Episode ${nextEpisode.episodeNumber}" },
                style = AppTypography.titleSmall.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * TV D-Pad Focusable Resume Notice banner with 5.5-second depleting countdown bar.
 */
@Composable
fun TvResumeNoticeOverlay(
    resumeNotice: String?,
    controlsVisible: Boolean,
    onStartOver: () -> Unit,
    onDismiss: () -> Unit = {},
    onOpenControls: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvResumeNoticeMood")
    val animProgress = remember { Animatable(1f) }
    val startOverFocusRequester = remember { FocusRequester() }
    var resumeBackArmed by remember { mutableStateOf(false) }

    LaunchedEffect(resumeNotice) {
        if (resumeNotice != null) {
            animProgress.snapTo(1f)
            animProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 5500, easing = LinearEasing)
            )
        }
    }

    LaunchedEffect(resumeNotice, controlsVisible) {
        if (resumeNotice != null && !controlsVisible) {
            for (frame in 0 until 6) {
                withFrameNanos { }
                if (runCatching { startOverFocusRequester.requestFocus(); true }.getOrDefault(false)) break
            }
        }
    }

    AnimatedVisibility(
        visible = resumeNotice != null,
        enter = if (reduceMotion) fadeIn(snap()) else fadeIn(tween(200, easing = HudEnterEasing)) + slideInVertically(tween(200, easing = HudEnterEasing)) { it / 2 },
        exit = if (reduceMotion) fadeOut(snap()) else fadeOut(tween(Motion.DurationHudExit, easing = HudExitEasing)) + slideOutVertically(tween(Motion.DurationHudExit, easing = HudExitEasing)) { it / 2 },
        modifier = modifier
    ) {
        val shape = remember { RoundedCornerShape(14.dp) }
        Column(
            modifier = Modifier
                .heroMoodGlassSurface(shape = shape, moodColor = moodColor, isAmoled = isAmoled, solidAlpha = 0.92f)
                .border(HairlineWidth, Color.White.copy(alpha = 0.16f), shape)
                .onPreviewKeyEvent { event ->
                    val isBack = event.key == Key.Back || event.key == Key.Escape ||
                        event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_BACK ||
                        event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_ESCAPE
                    if (isBack) {
                        when (event.type) {
                            KeyEventType.KeyDown -> {
                                if (event.nativeKeyEvent.repeatCount == 0) resumeBackArmed = true
                                true
                            }
                            KeyEventType.KeyUp -> {
                                val armed = resumeBackArmed
                                resumeBackArmed = false
                                if (armed && !event.nativeKeyEvent.isCanceled) onDismiss()
                                true
                            }
                            else -> false
                        }
                    } else if (event.type == KeyEventType.KeyDown && !controlsVisible) {
                        when (event.key) {
                            Key.DirectionUp -> {
                                onOpenControls()
                                true
                            }
                            Key.DirectionDown -> {
                                onDismiss()
                                true
                            }
                            else -> false
                        }
                    } else false
                }
                .testTag("tv_resume_notice_overlay")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Text(
                    text = resumeNotice ?: "",
                    style = AppTypography.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                    color = Color.White,
                    maxLines = 1
                )
                TvCinemaActionPill(
                    label = "Start Over",
                    icon = LucideIcons.Refresh,
                    isPrimary = true,
                    height = 34.dp,
                    horizontalPadding = 12.dp,
                    onClick = onStartOver,
                    modifier = Modifier
                        .focusRequester(startOverFocusRequester)
                        .testTag("tv_resume_start_over_button")
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animProgress.value.coerceIn(0f, 1f))
                        .background(Color.White)
                )
            }
        }
    }
}

/**
 * Clean minimal TV Failover status banner (non-blocking, frosted glass, depleting progress line).
 */
@Composable
fun TvFailoverBanner(
    notice: FailoverNotice?,
    controlsVisible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvFailoverMood")
    val density = LocalDensity.current
    var activeNotice by remember { mutableStateOf<FailoverNotice?>(null) }
    var visible by remember { mutableStateOf(false) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(notice?.id) {
        if (notice != null) {
            activeNotice = notice
            visible = true
            progress.snapTo(1f)
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = PlayerTokens.FailoverCountdownMs, easing = LinearEasing)
            )
            visible = false
            delay(180L)
            onDismiss()
        } else {
            visible = false
        }
    }

    val targetTopShiftPx = with(density) { if (controlsVisible) 48.dp.toPx() else 0f }
    val topShiftPx by animateFloatAsState(
        targetValue = targetTopShiftPx,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringFocus,
        label = "tvFailoverTopShift"
    )

    AnimatedVisibility(
        visible = visible && activeNotice != null,
        enter = if (reduceMotion) fadeIn(snap()) else fadeIn(tween(180, easing = HudEnterEasing)) + slideInVertically(tween(180, easing = HudEnterEasing)) { -it / 2 },
        exit = if (reduceMotion) fadeOut(snap()) else fadeOut(tween(Motion.DurationHudExit, easing = HudExitEasing)) + slideOutVertically(tween(Motion.DurationHudExit, easing = HudExitEasing)) { -it / 2 },
        modifier = modifier
            .padding(top = Dimens.TvOverscanPadding)
            .graphicsLayer { translationY = topShiftPx }
    ) {
        val current = activeNotice ?: return@AnimatedVisibility
        val provider = current.provider.ifBlank { current.serverName }.ifBlank { "Stream" }
        val quality = current.resolutionLabel.ifBlank { "Auto" }
        val shape = remember { RoundedCornerShape(14.dp) }

        Column(
            modifier = Modifier
                .heroMoodGlassSurface(shape = shape, moodColor = moodColor, isAmoled = isAmoled, solidAlpha = 0.92f)
                .border(HairlineWidth, Color.White.copy(alpha = 0.16f), shape)
                .testTag("tv_failover_banner")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                BufferingSpinnerArc(modifier = Modifier.size(14.dp))
                Text(
                    text = "Switching to $provider · $quality",
                    style = AppTypography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                    color = Color.White,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                        .background(Color.White)
                )
            }
        }
    }
}

/**
 * Frosted obsidian TV Bandwidth Warning dialog.
 */
@Composable
fun TvQualityConflictDialog(
    conflict: QualityConflict,
    onSwitchRecommended: () -> Unit,
    onContinueAnyway: () -> Unit,
    onDismiss: () -> Unit
) {
    val reqMbps = (conflict.requiredBitrateBps / 1_000_000L).coerceAtLeast(1)
    val estMbps = (conflict.estimatedBitrateBps / 1_000_000L).coerceAtLeast(1)
    val primaryFocusRequester = remember { FocusRequester() }

    TvModalGlassContainer(
        onDismissRequest = onDismiss,
        maxWidth = 500.dp,
        contentPadding = PaddingValues(28.dp),
        disableWindowBlur = true,
        initialFocusRequester = primaryFocusRequester,
        modifier = Modifier.testTag("tv_quality_conflict_dialog")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = LucideIcons.WifiOff,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.84f),
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Bandwidth Warning",
                    style = AppTypography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Medium),
                    color = TextPrimary
                )
            }

            Text(
                text = "Streaming in ${conflict.requestedQuality} needs ~$reqMbps Mbps, while your current network speed is estimated at ~$estMbps Mbps.",
                style = AppTypography.bodyMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
                color = Color.White.copy(alpha = 0.78f)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                com.euthopiar.ui.components.TvModalPillButton(
                    text = "Continue Anyway",
                    isPrimary = false,
                    onClick = onContinueAnyway,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tv_conflict_continue_button")
                )
                com.euthopiar.ui.components.TvModalPillButton(
                    text = "Switch to ${conflict.recommendedQuality}",
                    isPrimary = true,
                    onClick = onSwitchRecommended,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(primaryFocusRequester)
                        .testTag("tv_conflict_switch_button")
                )
            }
        }
    }
}

/**
 * Clean minimal frosted Toast pill for TV Player feedback.
 */
@Composable
fun TvPlayerToastPill(
    message: String?,
    controlsVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvToastMood")
    val density = LocalDensity.current
    val targetTopShiftPx = with(density) { if (controlsVisible) 48.dp.toPx() else 0f }
    val topShiftPx by animateFloatAsState(
        targetValue = targetTopShiftPx,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringFocus,
        label = "tvToastTopShift"
    )

    AnimatedVisibility(
        visible = message != null,
        enter = if (reduceMotion) fadeIn(snap()) else fadeIn(tween(150, easing = HudEnterEasing)) + slideInVertically(tween(150, easing = HudEnterEasing)) { -it / 2 },
        exit = if (reduceMotion) fadeOut(snap()) else fadeOut(tween(Motion.DurationHudExit, easing = HudExitEasing)),
        modifier = modifier
            .padding(top = Dimens.TvOverscanPadding)
            .graphicsLayer { translationY = topShiftPx }
    ) {
        message?.let { msg ->
            val shape = remember { RoundedCornerShape(10.dp) }
            Box(
                modifier = Modifier
                    .heroMoodGlassSurface(shape = shape, moodColor = moodColor, isAmoled = isAmoled, solidAlpha = 0.92f)
                    .border(HairlineWidth, Color.White.copy(alpha = 0.16f), shape)
                    .padding(horizontal = 16.dp, vertical = 9.dp)
                    .testTag("tv_player_toast")
            ) {
                Text(
                    text = msg,
                    style = AppTypography.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * TV D-Pad Focusable Playback Error Overlay.
 */
@Composable
fun TvPlayerErrorOverlay(
    activeError: UserError,
    hasAlternateSources: Boolean,
    onChooseAnotherSource: () -> Unit,
    onRetry: () -> Unit,
    onOpenAddons: (() -> Unit)?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAmoled = LocalAmoledMode.current
    val moodColor = rememberHeroMoodGlassColor(label = "tvErrorOverlayMood")
    val primaryFocusRequester = remember { FocusRequester() }
    LaunchedEffect(activeError) {
        for (frame in 0 until 6) {
            withFrameNanos { }
            if (runCatching { primaryFocusRequester.requestFocus(); true }.getOrDefault(false)) break
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.86f))
            .padding(Dimens.TvOverscanPadding)
            .testTag("tv_player_error_overlay")
    ) {
        val cardShape = remember { RoundedCornerShape(22.dp) }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .widthIn(max = 600.dp)
                .heroMoodGlassSurface(shape = cardShape, moodColor = moodColor, isAmoled = isAmoled, solidAlpha = 0.94f)
                .border(HairlineWidth, Color.White.copy(alpha = 0.18f), cardShape)
                .padding(28.dp)
                .focusGroup()
        ) {
            Icon(
                imageVector = LucideIcons.WifiOff,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = if (activeError is UserError.NoSources) "No Stream Repositories Installed" else "Source Playback Failed",
                style = AppTypography.titleLarge.copy(fontWeight = FontWeight.Medium),
                color = TextPrimary
            )
            Text(
                text = if (activeError is UserError.NoSources) {
                    "Install a plugin repository or Stremio addon in Settings to browse sources on TV."
                } else {
                    "This stream stopped responding. Return to Sources to pick another mirror or retry."
                },
                style = AppTypography.bodyMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
                color = Color.White.copy(alpha = 0.74f)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                val primaryLabel = when {
                    activeError is UserError.NoSources && onOpenAddons != null -> "Open Plugins"
                    hasAlternateSources -> "Choose Source"
                    else -> "Retry Stream"
                }
                val primaryClick = when {
                    activeError is UserError.NoSources && onOpenAddons != null -> onOpenAddons
                    hasAlternateSources -> onChooseAnotherSource
                    else -> onRetry
                }
                TvCinemaActionPill(
                    label = primaryLabel,
                    icon = LucideIcons.Refresh,
                    isPrimary = true,
                    onClick = primaryClick,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(primaryFocusRequester)
                        .testTag("tv_error_primary_button")
                )
                if (hasAlternateSources && activeError !is UserError.NoSources) {
                    TvCinemaActionPill(
                        label = "Retry",
                        icon = null,
                        isPrimary = false,
                        onClick = onRetry,
                        modifier = Modifier.weight(1f).testTag("tv_error_retry_button")
                    )
                }
                TvCinemaActionPill(
                    label = "Exit",
                    icon = null,
                    isPrimary = false,
                    onClick = onBack,
                    modifier = Modifier.weight(1f).testTag("tv_error_exit_button")
                )
            }
        }
    }
}
