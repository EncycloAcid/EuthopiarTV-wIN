package com.euthopiar.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.euthopiar.core.model.CatalogRow
import com.euthopiar.core.model.MediaItem
import com.euthopiar.ui.navigation.LocalTvRailFocusRequester
import com.euthopiar.ui.theme.Background
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.rememberWindowDimensions

/**
 * Modern Apple TV / Netflix-style Content Row with scale-aware poster gaps and rail rhythm.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun ContentRow(
    row: CatalogRow,
    onItemClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    sectionLabelStyle: com.euthopiar.data.preferences.SectionLabelStyle = com.euthopiar.data.preferences.SectionLabelStyle.AccentBar,
    onItemLongClick: ((MediaItem) -> Unit)? = null,
    onSeeAllClick: (() -> Unit)? = null,
    rowFocusKey: String = "row:${row.title}",
    lazyItemKey: String? = null,
    leftFocusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    firstCardFocusRequester: FocusRequester? = null
) {
    if (row.items.isEmpty()) return

    val windowDimensions = rememberWindowDimensions()
    val isTv = windowDimensions.isTV
    val resolvedLeftFocusRequester = leftFocusRequester ?: LocalTvRailFocusRequester.current
    val scaleMode = LocalCardScaleMode.current
    val horizontalGap = if (isTv) {
        CardDimensions.tvShowcaseGap(scaleMode)
    } else {
        CardDimensions.posterGap(scaleMode)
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

    val rowListState = androidx.compose.runtime.remember(rowFocusKey) {
        val (savedIndex, savedOffset) = TvRowScrollPositionStore.get(rowFocusKey)
        androidx.compose.foundation.lazy.LazyListState(
            firstVisibleItemIndex = savedIndex,
            firstVisibleItemScrollOffset = savedOffset
        )
    }

    androidx.compose.runtime.DisposableEffect(rowFocusKey, rowListState) {
        onDispose {
            TvRowScrollPositionStore.save(
                key = rowFocusKey,
                index = rowListState.firstVisibleItemIndex,
                offset = rowListState.firstVisibleItemScrollOffset,
            )
        }
    }

    val isRowScrolling = androidx.compose.runtime.remember(rowListState) {
        androidx.compose.runtime.derivedStateOf { rowListState.isScrollInProgress }
    }
    val showLeftFeather by androidx.compose.runtime.remember(rowListState) {
        androidx.compose.runtime.derivedStateOf {
            rowListState.firstVisibleItemIndex > 0 || rowListState.firstVisibleItemScrollOffset > 0
        }
    }
    val isAmoled = LocalAmoledMode.current
    val edgeFadeColor = if (isAmoled) Color.Black else Background

    val focusMemory = LocalTvContentFocusMemory.current
    val focusRoute = LocalTvContentFocusRoute.current ?: focusMemory?.activeRoute
    val pendingRestoreVersion = if (isTv && focusMemory != null && focusRoute != null) {
        focusMemory.pendingRestoreVersion(focusRoute)
    } else {
        0
    }
    androidx.compose.runtime.LaunchedEffect(isTv, focusMemory, focusRoute, pendingRestoreVersion, rowFocusKey, row.items) {
        val mem = focusMemory ?: return@LaunchedEffect
        val route = focusRoute ?: return@LaunchedEffect
        if (!isTv || !mem.isPendingRestore(route)) return@LaunchedEffect
        val savedKey = mem.savedKeyForRoute(route) ?: return@LaunchedEffect
        val prefix = "$rowFocusKey:"
        if (!savedKey.startsWith(prefix)) return@LaunchedEffect
        val suffix = savedKey.removePrefix(prefix)
        val targetIndex = row.items.indexOfFirst { "${it.id}_${it.provider ?: ""}" == suffix }
        if (targetIndex >= 0 && rowListState.layoutInfo.visibleItemsInfo.none { it.index == targetIndex }) {
            rowListState.scrollToItem(targetIndex)
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalTvFocusRowScope provides TvFocusRowScope(
            rowKey = rowFocusKey,
            lazyItemKey = lazyItemKey
        ),
        LocalTvRailScrolling provides isRowScrolling
    ) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = bottomPadding)
    ) {
        SectionHeader(
            title = row.title,
            style = sectionLabelStyle,
            subtitle = row.subtitle,
            eyebrow = row.eyebrow,
            onSeeAll = onSeeAllClick,
            startPaddingOverride = if (isTv) Dimens.tvRailShowcaseStartInset else null
        )

        val defaultBringIntoViewSpec = LocalBringIntoViewSpec.current
        val tvBringIntoViewSpec = rememberTvHorizontalBringIntoViewSpec(
            leadingClearance = Dimens.tvRailShowcaseStartInset
        )
        CompositionLocalProvider(
            LocalBringIntoViewSpec provides if (isTv) tvBringIntoViewSpec else defaultBringIntoViewSpec
        ) {
        val itemKeys = androidx.compose.runtime.remember(row.items) {
            val counts = HashMap<String, Int>(row.items.size)
            row.items.map { item ->
                val base = "${item.id}_${item.provider ?: ""}"
                val occ = (counts[base] ?: 0) + 1
                counts[base] = occ
                if (occ == 1) base else "$base#$occ"
            }
        }
        LazyRow(
            state = rowListState,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(horizontalGap),
            modifier = Modifier
                .fillMaxWidth()
                .desktopHorizontalDragScroll(rowListState)
                .focusRestorer()
                .focusGroup()
                .tvHorizontalLeftFeatherFade(
                    enabled = isTv && !com.euthopiar.ui.navigation.NavChrome.desktopChrome && showLeftFeather,
                    fadeColor = if (isTv) null else edgeFadeColor
                )
        ) {
            itemsIndexed(
                items = row.items,
                key = { index, _ -> itemKeys[index] },
                contentType = { _, _ -> if (isTv) "tv_horizontal_media_card" else "media_card" }
            ) { index, item ->
                if (isTv) {
                    TvHorizontalMediaCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongClick = onItemLongClick?.let { { it(item) } },
                        leftFocusRequester = if (index == 0) resolvedLeftFocusRequester else null,
                        upFocusRequester = upFocusRequester,
                        modifier = if (index == 0 && firstCardFocusRequester != null) {
                            Modifier.focusRequester(firstCardFocusRequester)
                        } else {
                            Modifier
                        }
                    )
                } else {
                    MediaCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongClick = onItemLongClick?.let { { it(item) } }
                    )
                }
            }
        }
        }
    }
    }
}
