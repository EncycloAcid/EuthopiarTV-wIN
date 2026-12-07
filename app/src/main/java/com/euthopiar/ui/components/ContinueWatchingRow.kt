package com.euthopiar.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.focusRestorer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import com.euthopiar.ui.icons.LucideIcons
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
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.data.local.PlaybackHistoryEntity
import com.euthopiar.ui.navigation.LocalTvRailFocusRequester
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.Background
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.ShapeM
import com.euthopiar.ui.theme.SurfaceLow
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.rememberWindowDimensions

/**
 * Modern Netflix / Apple TV style Continue Watching Row.
 * Uses 16:9 widescreen thumbnails with a crisp Accent red bottom progress line,
 * single clean title/episode label below, and dynamic scale-aware spacing across 3 card sizes.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun ContinueWatchingRow(
    items: List<PlaybackHistoryEntity>,
    onItemClick: (PlaybackHistoryEntity) -> Unit,
    onDeleteItem: ((PlaybackHistoryEntity) -> Unit)? = null,
    onClearAll: (() -> Unit)? = null,
    onItemLongClick: ((PlaybackHistoryEntity) -> Unit)? = null,
    sectionLabelStyle: com.euthopiar.data.preferences.SectionLabelStyle = com.euthopiar.data.preferences.SectionLabelStyle.AccentBar,
    modifier: Modifier = Modifier,
    leftFocusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    firstCardFocusRequester: FocusRequester? = null
) {
    if (items.isEmpty()) return

    val resolvedLeftFocusRequester = leftFocusRequester ?: LocalTvRailFocusRequester.current

    var itemToDelete by remember { mutableStateOf<PlaybackHistoryEntity?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    val clearAllFocusRequester = remember { FocusRequester() }
    val focusMemory = LocalTvContentFocusMemory.current
    val focusRoute = LocalTvContentFocusRoute.current ?: focusMemory?.activeRoute
    val isWindowFocused = LocalWindowInfo.current.isWindowFocused
    var wasShowingClearDialog by remember { mutableStateOf(false) }
    var wasShowingDeleteDialog by remember { mutableStateOf(false) }
    LaunchedEffect(showClearAllDialog, isWindowFocused) {
        if (wasShowingClearDialog && !showClearAllDialog && isWindowFocused) {
            withFrameNanos { }
            try {
                clearAllFocusRequester.requestFocus()
            } catch (_: Exception) {
                focusMemory?.let { mem ->
                    if (focusRoute != null) mem.markPendingRestore(focusRoute)
                }
            }
            wasShowingClearDialog = false
        } else if (showClearAllDialog) {
            wasShowingClearDialog = true
        }
    }
    LaunchedEffect(itemToDelete, isWindowFocused) {
        if (wasShowingDeleteDialog && itemToDelete == null && isWindowFocused) {
            withFrameNanos { }
            focusMemory?.let { mem ->
                if (focusRoute != null) mem.markPendingRestore(focusRoute)
            }
            wasShowingDeleteDialog = false
        } else if (itemToDelete != null) {
            wasShowingDeleteDialog = true
        }
    }
    val windowDimensions = rememberWindowDimensions()
    val isTv = windowDimensions.isTV
    val scaleMode = LocalCardScaleMode.current
    val horizontalGap = if (isTv) {
        CardDimensions.tvShowcaseGap(scaleMode)
    } else {
        CardDimensions.horizontalCardGap(scaleMode)
    }
    val bottomPadding = CardDimensions.railBottomSpacing(scaleMode)
    val contentPadding = if (isTv) {
        PaddingValues(
            start = Dimens.tvRailShowcaseStartInset,
            end = maxOf(windowDimensions.horizontalMargin, Dimens.TvOverscanPadding),
            top = 18.dp,
            bottom = 18.dp
        )
    } else {
        PaddingValues(
            start = windowDimensions.startContentMargin,
            end = windowDimensions.horizontalMargin
        )
    }

    val continueWatchingState = androidx.compose.runtime.saveable.rememberSaveable(
        "continue_watching_row",
        saver = androidx.compose.foundation.lazy.LazyListState.Saver
    ) {
        androidx.compose.foundation.lazy.LazyListState()
    }

    val showLeftFeather by androidx.compose.runtime.remember(continueWatchingState) {
        androidx.compose.runtime.derivedStateOf {
            continueWatchingState.firstVisibleItemIndex > 0 || continueWatchingState.firstVisibleItemScrollOffset > 0
        }
    }
    val isAmoled = LocalAmoledMode.current
    val edgeFadeColor = if (isAmoled) Color.Black else Background

    val pendingRestoreVersion = if (isTv && focusMemory != null && focusRoute != null) {
        focusMemory.pendingRestoreVersion(focusRoute)
    } else {
        0
    }
    LaunchedEffect(isTv, focusMemory, focusRoute, pendingRestoreVersion, items) {
        val mem = focusMemory ?: return@LaunchedEffect
        val route = focusRoute ?: return@LaunchedEffect
        if (!isTv || !mem.isPendingRestore(route)) return@LaunchedEffect
        val savedKey = mem.savedKeyForRoute(route) ?: return@LaunchedEffect
        if (savedKey == "cw:clear_all") {
            val clearIndex = items.size
            if (continueWatchingState.layoutInfo.visibleItemsInfo.none { it.index == clearIndex }) {
                continueWatchingState.scrollToItem(clearIndex)
            }
        } else if (savedKey.startsWith("cw:")) {
            val targetId = savedKey.removePrefix("cw:")
            val targetIndex = items.indexOfFirst { it.id == targetId }
            if (targetIndex >= 0 && continueWatchingState.layoutInfo.visibleItemsInfo.none { it.index == targetIndex }) {
                continueWatchingState.scrollToItem(targetIndex)
            }
        }
    }

    CompositionLocalProvider(
        LocalTvFocusRowScope provides TvFocusRowScope(
            rowKey = "cw",
            lazyItemKey = "continue_watching"
        )
    ) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = bottomPadding)
    ) {
        SectionHeader(
            title = "Continue Watching",
            style = sectionLabelStyle,
            actionLabel = if (!isTv && onClearAll != null) "Clear" else "See all",
            onSeeAll = if (!isTv && onClearAll != null) { { showClearAllDialog = true } } else null,
            startPaddingOverride = if (isTv) Dimens.tvRailShowcaseStartInset else null
        )

        val defaultBringIntoViewSpec = LocalBringIntoViewSpec.current
        val tvBringIntoViewSpec = rememberTvHorizontalBringIntoViewSpec(
            leadingClearance = Dimens.tvRailShowcaseStartInset
        )
        CompositionLocalProvider(
            LocalBringIntoViewSpec provides if (isTv) tvBringIntoViewSpec else defaultBringIntoViewSpec
        ) {
        val cwKeys = remember(items) {
            val counts = HashMap<String, Int>(items.size)
            items.map { item ->
                val base = item.id
                val occ = (counts[base] ?: 0) + 1
                counts[base] = occ
                if (occ == 1) base else "$base#$occ"
            }
        }
        LazyRow(
            state = continueWatchingState,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(horizontalGap),
            modifier = Modifier
                .fillMaxWidth()
                .desktopHorizontalDragScroll(continueWatchingState)
                .focusRestorer()
                .focusGroup()
                .tvHorizontalLeftFeatherFade(
                    enabled = isTv && !com.euthopiar.ui.navigation.NavChrome.desktopChrome && showLeftFeather,
                    fadeColor = if (isTv) null else edgeFadeColor
                )
        ) {
            itemsIndexed(
                items = items,
                key = { index, _ -> cwKeys[index] },
                contentType = { _, _ -> if (isTv) "tv_cw_card" else "cw_card" }
            ) { index, item ->
                if (isTv) {
                    TvContinueWatchingCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongClick = {
                            if (onItemLongClick != null) {
                                onItemLongClick(item)
                            } else {
                                itemToDelete = item
                            }
                        },
                        leftFocusRequester = if (index == 0) resolvedLeftFocusRequester else null,
                        upFocusRequester = upFocusRequester,
                        modifier = if (index == 0 && firstCardFocusRequester != null) {
                            Modifier.focusRequester(firstCardFocusRequester)
                        } else {
                            Modifier
                        }
                    )
                } else {
                    ContinueWatchingCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongClick = {
                            if (onItemLongClick != null) {
                                onItemLongClick(item)
                            } else {
                                itemToDelete = item
                            }
                        }
                    )
                }
            }

            if (isTv && onClearAll != null && items.isNotEmpty()) {
                item(
                    key = "tv_cw_clear_all_card",
                    contentType = "tv_cw_clear_all_card"
                ) {
                    TvContinueWatchingClearAllCard(
                        itemCount = items.size,
                        onClick = { showClearAllDialog = true },
                        modifier = Modifier
                            .focusRequester(clearAllFocusRequester)
                            .then(
                                if (upFocusRequester != null) {
                                    Modifier.onPreviewKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                                            try {
                                                upFocusRequester.requestFocus()
                                                true
                                            } catch (_: Exception) {
                                                false
                                            }
                                        } else {
                                            false
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    )
                }
            }
        }
        }
    }
    }

    itemToDelete?.let { item ->
        val metadata = if (item.seasonNumber != null && item.episodeNumber != null) {
            "Season ${item.seasonNumber}, Episode ${item.episodeNumber}"
        } else {
            item.mediaType?.replaceFirstChar { it.uppercase() } ?: "Movie"
        }
        EuthopiarGlassDialog(
            onDismissRequest = { itemToDelete = null },
            title = "Remove from Continue Watching?",
            message = "Remove this title from your continue watching list?",
            confirmText = "Remove",
            dismissText = "Cancel",
            icon = LucideIcons.Delete,
            isDestructive = true,
            itemPreview = {
                EuthopiarDialogSingleItemRow(
                    title = item.title,
                    metadata = metadata,
                    posterUrl = item.posterUrl
                )
            },
            onConfirm = {
                onDeleteItem?.invoke(item)
                itemToDelete = null
            },
            onDismiss = { itemToDelete = null }
        )
    }

    if (showClearAllDialog) {
        EuthopiarGlassDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = "Clear Continue Watching?",
            message = "This will remove all items from your continue watching list.",
            confirmText = "Clear All",
            dismissText = "Cancel",
            icon = LucideIcons.Delete,
            isDestructive = true,
            onConfirm = {
                focusMemory?.let { mem ->
                    if (focusRoute != null) mem.markPendingRestore(focusRoute)
                }
                onClearAll?.invoke()
                showClearAllDialog = false
            },
            onDismiss = { showClearAllDialog = false }
        )
    }
}

@Composable
private fun TvContinueWatchingCard(
    item: PlaybackHistoryEntity,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    leftFocusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null
) {
    val presentation = remember(item) { resolveContinueWatchingMeta(item) }
    val mediaItem = remember(item, presentation.mediaType) {
        MediaItem(
            id = item.mediaId,
            title = item.title,
            url = "",
            posterUrl = item.posterUrl,
            backdropUrl = item.backdropUrl,
            provider = item.provider,
            type = presentation.mediaType
        )
    }

    TvHorizontalMediaCard(
        item = mediaItem,
        notchTag = TvCardNotchTag.EpisodeBadge(
            label = presentation.tagText,
            isMovie = presentation.isMovie
        ),
        continueWatching = TvCardContinueWatchingSpec(
            progress = presentation.progress,
            minutesLeft = presentation.minutesLeft,
            episodeSubtitle = presentation.episodeSubtitle
        ),
        focusKey = "cw:${item.id}",
        leftFocusRequester = leftFocusRequester,
        upFocusRequester = upFocusRequester,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
    )
}

private data class ContinueWatchingPresentation(
    val progress: Float,
    val minutesLeft: Int,
    val mediaType: MediaType,
    val tagText: String,
    val isMovie: Boolean,
    val episodeSubtitle: String?
)

private fun resolveContinueWatchingMeta(item: PlaybackHistoryEntity): ContinueWatchingPresentation {
    val progress = if (item.durationMs > 0) {
        (item.currentPositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val remainingMs = (item.durationMs - item.currentPositionMs).coerceAtLeast(0L)
    val minutesLeft = if (item.durationMs > 0L && remainingMs > 0L) {
        ((remainingMs + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
    } else 0

    val isAnime = item.mediaType?.contains("anime", ignoreCase = true) == true
    val isTv = item.seasonNumber != null || item.episodeNumber != null ||
        item.mediaType?.contains("tv", ignoreCase = true) == true ||
        item.mediaType?.contains("series", ignoreCase = true) == true ||
        isAnime
    val isSeries = isTv && (item.seasonNumber != null || item.episodeNumber != null || !item.mediaType.equals("movie", ignoreCase = true))

    val mediaType = when {
        isAnime -> MediaType.ANIME
        isSeries -> MediaType.TV_SERIES
        else -> MediaType.MOVIE
    }

    val tagText = when {
        item.seasonNumber != null && item.episodeNumber != null -> "S${item.seasonNumber} · E${item.episodeNumber}"
        item.seasonNumber != null -> "Season ${item.seasonNumber}"
        item.episodeNumber != null -> "EP ${item.episodeNumber}"
        isAnime -> "Anime"
        isSeries -> "Series"
        else -> "Movie"
    }

    val episodeSubtitle = when {
        item.seasonNumber != null && item.episodeNumber != null && !item.episodeTitle.isNullOrBlank() ->
            "Season ${item.seasonNumber}, Ep ${item.episodeNumber} · ${item.episodeTitle}"
        item.seasonNumber != null && item.episodeNumber != null ->
            "Season ${item.seasonNumber}, Episode ${item.episodeNumber}"
        !item.episodeTitle.isNullOrBlank() -> item.episodeTitle
        else -> null
    }

    return ContinueWatchingPresentation(
        progress = progress,
        minutesLeft = minutesLeft,
        mediaType = mediaType,
        tagText = tagText,
        isMovie = tagText == "Movie",
        episodeSubtitle = episodeSubtitle
    )
}

@Composable
fun ContinueWatchingCard(
    item: PlaybackHistoryEntity,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scaleMode = LocalCardScaleMode.current
    val cardWidth = CardDimensions.horizontalWidth(scaleMode)
    val titleTopGap = CardDimensions.titleTopSpacing(scaleMode)
    val titleFontSize = CardDimensions.titleFontSize(scaleMode)
    val titleLineHeight = CardDimensions.titleLineHeight(scaleMode)

    val presentation = remember(item) { resolveContinueWatchingMeta(item) }
    val progress = presentation.progress
    val tagText = presentation.tagText
    val tagIcon = if (presentation.isMovie) LucideIcons.Movie else LucideIcons.Episodes

    Column(
        modifier = modifier
            .width(cardWidth)
            .tvClickable(
                shape = ShapeM,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = 0.96f,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        // 16:9 Thumbnail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(Dimens.backdropAspectRatio)
                .clip(ShapeM)
                .background(SurfaceLow)
                .border(0.5.dp, Color.White.copy(alpha = 0.08f), ShapeM)
        ) {
            AppAsyncImage(
                model = item.backdropUrl ?: item.posterUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                titleForFallback = item.title,
                modifier = Modifier.fillMaxSize()
            )

            // Top Season/Episode Tag with cool icon matching library page style
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0B0B0F).copy(alpha = 0.85f))
                    .border(
                        0.5.dp,
                        Color.White.copy(alpha = 0.16f),
                        CircleShape
                    )
                    .padding(horizontal = 8.dp, vertical = 3.5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = tagIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = tagText,
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum",
                            color = Color.White
                        )
                    )
                }
            }

            // Bottom Accent Red Progress Bar
            if (progress > 0f) {
                ProgressBarThin(
                    progress = progress,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        Spacer(modifier = Modifier.height(titleTopGap))

        // Dynamic single clean text line below: Title
        Text(
            text = item.title,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = titleFontSize,
                lineHeight = titleLineHeight,
                letterSpacing = (-0.01).em,
                color = TextPrimary,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
