package com.euthopiar.ui.library

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewResponder
import androidx.compose.foundation.relocation.bringIntoViewResponder
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.bitmapConfig
import coil3.request.transformations
import coil3.size.Precision
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.data.local.PlaybackHistoryEntity
import com.euthopiar.data.repository.Playlist
import com.euthopiar.data.repository.PlaylistItem
import com.euthopiar.ui.components.CardDimensions
import com.euthopiar.ui.components.LocalCardScaleMode
import com.euthopiar.ui.components.LocalSnackbarController
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.LocalTvContentFocusRoute
import com.euthopiar.ui.components.LocalTvFocusRowScope
import com.euthopiar.ui.components.TvCardContinueWatchingSpec
import com.euthopiar.ui.components.TvCardNotchTag
import com.euthopiar.ui.components.TvFocusRowScope
import com.euthopiar.ui.components.TvHeroGlassPillButton
import com.euthopiar.ui.components.TvHorizontalMediaCard
import com.euthopiar.ui.components.TvModalButtonRow
import com.euthopiar.ui.components.TvModalGlassContainer
import com.euthopiar.ui.components.TvModalPillButton
import com.euthopiar.ui.components.TvShowcaseCardFrame
import com.euthopiar.ui.components.buildBottomRoundedNotchPath
import com.euthopiar.ui.components.desktopHorizontalDragScroll
import com.euthopiar.ui.components.drawHorizontalCategoryLens
import com.euthopiar.ui.components.rememberHeroFrostedGlassModifier
import com.euthopiar.ui.components.rememberPosterTint
import com.euthopiar.ui.components.rememberTvCardMediaEnrichment
import com.euthopiar.ui.components.rememberTvGlassFocusColors
import com.euthopiar.ui.components.rememberTvHorizontalBringIntoViewSpec
import com.euthopiar.ui.components.tvCategoryDockGlassSurface
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.components.tvHorizontalLeftFeatherFade
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.library.components.AddToPlaylistSheet
import com.euthopiar.ui.navigation.LocalTvRailFocusRequester
import com.euthopiar.ui.navigation.LocalTvRailFocused
import com.euthopiar.ui.navigation.NavTab
import com.euthopiar.ui.theme.Accent
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalHeroMoodState
import com.euthopiar.ui.theme.LocalLowEndDevice
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.euthopiarAmbientTvCanvas
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColorState
import com.euthopiar.ui.theme.rememberWindowDimensions
import com.euthopiar.ui.util.TrimTransparentTransformation
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvLibraryTopNotchDock(
    activeTab: TvLibraryTab,
    refineActiveCount: Int,
    hasHistoryItems: Boolean,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    entryFocusRequester: FocusRequester,
    utilityFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    railFocusRequester: FocusRequester?,
    onSelectTab: (TvLibraryTab) -> Unit,
    onDownRequested: () -> Unit,
    onUtilityClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = TvLibraryTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)
    val tabFocusRequesters = remember { List(tabs.size) { FocusRequester() } }

    if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
        val showUtilitySegment = when (activeTab) {
            TvLibraryTab.SAVED -> true
            TvLibraryTab.PLAYLISTS -> true
            TvLibraryTab.HISTORY -> hasHistoryItems
        }
        val outerShape = com.euthopiar.ui.theme.LauncherStyle.ControlShape
        val innerShape = com.euthopiar.ui.theme.LauncherStyle.InnerShape
        val (utilityIcon, utilityLabel, utilityTag) = when (activeTab) {
            TvLibraryTab.SAVED -> Triple(LucideIcons.Tune, "Refine", "tv_library_refine_button")
            TvLibraryTab.HISTORY -> Triple(LucideIcons.Delete, "Clear", "tv_library_clear_history_button")
            TvLibraryTab.PLAYLISTS -> Triple(LucideIcons.Add, "New Playlist", "tv_library_new_playlist_button")
        }
        Row(
            modifier = modifier
                .padding(top = 20.dp)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                        onDownRequested()
                        true
                    } else {
                        false
                    }
                }
                .testTag("tv_library_top_notch"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .height(42.dp)
                    .clip(outerShape)
                    .background(com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground, outerShape)
                    .border(1.dp, com.euthopiar.ui.theme.LauncherStyle.BorderSubtle, outerShape)
                    .padding(4.dp)
                    .focusRequester(entryFocusRequester)
                    .focusProperties {
                        enter = { tabFocusRequesters[selectedIndex] }
                    }
                    .focusGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = tab == activeTab
                    val interaction = remember { MutableInteractionSource() }
                    val hovered by interaction.collectIsHoveredAsState()
                    var isFocused by remember { mutableStateOf(false) }
                    val bgColor = when {
                        isSelected -> Color.White
                        hovered || isFocused -> Color.White.copy(alpha = 0.08f)
                        else -> Color.Transparent
                    }
                    val textColor = when {
                        isSelected -> com.euthopiar.ui.theme.LauncherStyle.PrimaryInk
                        hovered || isFocused -> Color.White
                        else -> Color.White.copy(alpha = 0.55f)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(innerShape)
                            .background(bgColor, innerShape)
                            .hoverable(interaction)
                            .focusRequester(tabFocusRequesters[index])
                            .focusProperties {
                                left = if (index > 0) tabFocusRequesters[index - 1] else (railFocusRequester ?: FocusRequester.Default)
                                right = when {
                                    index < tabs.lastIndex -> tabFocusRequesters[index + 1]
                                    showUtilitySegment -> utilityFocusRequester
                                    else -> FocusRequester.Cancel
                                }
                                up = FocusRequester.Cancel
                                down = downFocusRequester
                            }
                            .tvClickable(
                                shape = innerShape,
                                focusedScale = 1f,
                                pressScale = 0.985f,
                                focusedBorderWidth = 0.dp,
                                focusedElevation = 0.dp,
                                focusKey = "library:tab:${tab.name.lowercase()}",
                                focusFallbackKey = "library:tab:saved",
                                onFocusChange = { isFocused = it },
                                onClickLabel = tab.label,
                                onClick = { onSelectTab(tab) }
                            )
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = AppTypography.labelLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = textColor,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (showUtilitySegment) {
                val isUtilityActive = activeTab == TvLibraryTab.SAVED && refineActiveCount > 0
                val interaction = remember { MutableInteractionSource() }
                val hovered by interaction.collectIsHoveredAsState()
                var isUtilityFocused by remember { mutableStateOf(false) }
                val active = hovered || isUtilityFocused
                val bgColor = when {
                    active -> com.euthopiar.ui.theme.LauncherStyle.SurfaceHover
                    isUtilityActive -> com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated
                    else -> com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground
                }
                val borderColor = if (active || isUtilityActive) {
                    com.euthopiar.ui.theme.LauncherStyle.BorderActive
                } else {
                    com.euthopiar.ui.theme.LauncherStyle.BorderSubtle
                }
                Row(
                    modifier = Modifier
                        .height(42.dp)
                        .clip(outerShape)
                        .background(bgColor, outerShape)
                        .border(1.dp, borderColor, outerShape)
                        .hoverable(interaction)
                        .focusRequester(utilityFocusRequester)
                        .focusProperties {
                            left = tabFocusRequesters.last()
                            up = FocusRequester.Cancel
                            right = FocusRequester.Cancel
                            down = downFocusRequester
                        }
                        .testTag(utilityTag)
                        .tvClickable(
                            shape = outerShape,
                            focusedScale = 1f,
                            pressScale = 0.985f,
                            focusedBorderWidth = 0.dp,
                            focusedElevation = 0.dp,
                            focusKey = "library:notch:utility",
                            focusFallbackKey = "library:tab:saved",
                            onFocusChange = { isUtilityFocused = it },
                            onClickLabel = utilityLabel,
                            onClick = onUtilityClick
                        )
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = utilityIcon,
                        contentDescription = null,
                        tint = if (active || isUtilityActive) Color.White else Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = utilityLabel,
                        style = AppTypography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (active || isUtilityActive) Color.White else Color.White.copy(alpha = 0.78f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                    if (isUtilityActive) {
                        Box(
                            modifier = Modifier
                                .size(19.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = refineActiveCount.toString(),
                                style = AppTypography.badge.copy(
                                    fontSize = 11.sp,
                                    color = com.euthopiar.ui.theme.LauncherStyle.PrimaryInk,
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
        return
    }

    val boundsByTab = remember { mutableStateMapOf<TvLibraryTab, Pair<Float, Float>>() }
    val lensLeftAnim = remember { Animatable(0f) }
    val lensWidthAnim = remember { Animatable(0f) }
    var hasSettledLens by remember { mutableStateOf(false) }

    val targetBounds = boundsByTab[activeTab]
    LaunchedEffect(targetBounds?.first, targetBounds?.second) {
        val bounds = targetBounds ?: return@LaunchedEffect
        val (left, width) = bounds
        if (width <= 0f) return@LaunchedEffect
        if (!hasSettledLens || reduceMotion) {
            lensLeftAnim.snapTo(left)
            lensWidthAnim.snapTo(width)
            hasSettledLens = true
        } else {
            val spec = spring<Float>(dampingRatio = 0.88f, stiffness = 460f)
            launch { lensLeftAnim.animateTo(left, spec) }
            launch { lensWidthAnim.animateTo(width, spec) }
        }
    }

    val notchBottomRadius = 24.dp
    val segmentBottomRadius = 18.dp
    val dockShape = remember {
        RoundedCornerShape(
            topStart = 0.dp,
            topEnd = 0.dp,
            bottomStart = notchBottomRadius,
            bottomEnd = notchBottomRadius
        )
    }
    val segmentShape = remember {
        RoundedCornerShape(
            topStart = 0.dp,
            topEnd = 0.dp,
            bottomStart = segmentBottomRadius,
            bottomEnd = segmentBottomRadius
        )
    }

    val showUtilitySegment = when (activeTab) {
        TvLibraryTab.SAVED -> true
        TvLibraryTab.PLAYLISTS -> true
        TvLibraryTab.HISTORY -> hasHistoryItems
    }

    Box(
        modifier = modifier
            .height(46.dp)
            .wrapContentWidth()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                    onDownRequested()
                    true
                } else {
                    false
                }
            }
            .testTag("tv_library_top_notch"),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .tvCategoryDockGlassSurface(
                    shape = dockShape,
                    hazeState = hazeState,
                    isAmoled = isAmoled,
                    isTopNotch = true,
                    notchBottomCornerRadius = notchBottomRadius,
                    moodColor = moodColor
                )
        )

        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 6.dp, end = 6.dp, top = 0.dp, bottom = 6.dp)
                .focusRequester(entryFocusRequester)
                .focusProperties {
                    enter = { tabFocusRequesters[selectedIndex] }
                }
                .focusGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxHeight()
                    .drawBehind {
                        val widthPx = lensWidthAnim.value
                        if (hasSettledLens && widthPx > 1f && size.height > 0f) {
                            drawHorizontalCategoryLens(
                                left = lensLeftAnim.value,
                                width = widthPx,
                                height = size.height,
                                isTopNotch = true,
                                notchBottomRadiusPx = segmentBottomRadius.toPx()
                            )
                        }
                    }
            ) {
                tabs.forEachIndexed { index, tab ->
                    TvLibraryNotchTabPill(
                        tab = tab,
                        isSelected = tab == activeTab,
                        segmentShape = segmentShape,
                        segmentBottomRadius = segmentBottomRadius,
                        reduceMotion = reduceMotion,
                        focusRequester = tabFocusRequesters[index],
                        leftFocusRequester = if (index > 0) tabFocusRequesters[index - 1] else railFocusRequester,
                        rightFocusRequester = when {
                            index < tabs.lastIndex -> tabFocusRequesters[index + 1]
                            showUtilitySegment -> utilityFocusRequester
                            else -> FocusRequester.Cancel
                        },
                        downFocusRequester = downFocusRequester,
                        onBoundsReported = { leftPx, widthPx ->
                            val prev = boundsByTab[tab]
                            if (prev == null || prev.first != leftPx || prev.second != widthPx) {
                                boundsByTab[tab] = leftPx to widthPx
                            }
                        },
                        onClick = { onSelectTab(tab) }
                    )
                }
            }

            if (showUtilitySegment) {
                Box(
                    modifier = Modifier
                        .width(HairlineWidth)
                        .height(16.dp)
                        .background(Color.White.copy(alpha = 0.16f))
                )

                TvLibraryNotchUtilityPill(
                    activeTab = activeTab,
                    refineActiveCount = refineActiveCount,
                    segmentShape = segmentShape,
                    segmentBottomRadius = segmentBottomRadius,
                    reduceMotion = reduceMotion,
                    focusRequester = utilityFocusRequester,
                    leftFocusRequester = tabFocusRequesters.last(),
                    downFocusRequester = downFocusRequester,
                    onClick = onUtilityClick
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvLibraryNotchTabPill(
    tab: TvLibraryTab,
    isSelected: Boolean,
    segmentShape: RoundedCornerShape,
    segmentBottomRadius: Dp,
    reduceMotion: Boolean,
    focusRequester: FocusRequester,
    leftFocusRequester: FocusRequester?,
    rightFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onBoundsReported: (Float, Float) -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusFillAlpha by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(120),
        label = "tvLibNotchTabFill_${tab.name}"
    )
    val focusScale by animateFloatAsState(
        targetValue = if (isFocused) 1.07f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 480f),
        label = "tvLibNotchTabScale_${tab.name}"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isFocused -> EuthopiarGlassTokens.TextDark
            isSelected -> Color.White
            else -> Color.White.copy(alpha = 0.72f)
        },
        animationSpec = if (reduceMotion) snap() else tween(115),
        label = "tvLibNotchTabTint_${tab.name}"
    )

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .zIndex(if (isFocused) 2f else 0f)
            .onGloballyPositioned { coords ->
                onBoundsReported(coords.positionInParent().x, coords.size.width.toFloat())
            }
            .focusRequester(focusRequester)
            .focusProperties {
                up = FocusRequester.Cancel
                down = downFocusRequester
                if (leftFocusRequester != null) left = leftFocusRequester
                right = rightFocusRequester
            }
            .testTag("tv_library_tab_${tab.name.lowercase()}")
            .tvClickable(
                shape = segmentShape,
                focusedScale = 1.0f,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = "library:tab:${tab.name.lowercase()}",
                focusFallbackKey = "library:tab:saved",
                onFocusChange = { isFocused = it },
                onClickLabel = "${tab.label} tab",
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = focusScale
                    scaleY = focusScale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    shape = segmentShape
                    clip = false
                }
                .drawBehind {
                    if (focusFillAlpha > 0.01f) {
                        val fillPath = buildBottomRoundedNotchPath(
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            bottomCornerRadiusPx = segmentBottomRadius.toPx(),
                            closedTop = true
                        )
                        drawPath(path = fillPath, color = Color.White.copy(alpha = focusFillAlpha))
                    }
                }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tab.label,
                style = AppTypography.labelLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = textColor,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvLibraryNotchUtilityPill(
    activeTab: TvLibraryTab,
    refineActiveCount: Int,
    segmentShape: RoundedCornerShape,
    segmentBottomRadius: Dp,
    reduceMotion: Boolean,
    focusRequester: FocusRequester,
    leftFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onClick: () -> Unit
) {
    var isUtilityFocused by remember { mutableStateOf(false) }
    val isUtilityActive = activeTab == TvLibraryTab.SAVED && refineActiveCount > 0
    val focusFillAlpha by animateFloatAsState(
        targetValue = if (isUtilityFocused) 1f else 0f,
        animationSpec = if (reduceMotion || !isUtilityFocused) snap() else tween(120),
        label = "tvLibNotchUtilityFill"
    )
    val focusScale by animateFloatAsState(
        targetValue = if (isUtilityFocused) 1.07f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 480f),
        label = "tvLibNotchUtilityScale"
    )
    val utilityContentColor by animateColorAsState(
        targetValue = when {
            isUtilityFocused -> EuthopiarGlassTokens.TextDark
            isUtilityActive -> Color.White
            else -> Color.White.copy(alpha = 0.78f)
        },
        animationSpec = if (reduceMotion) snap() else tween(115),
        label = "tvLibNotchUtilityTint"
    )

    val (utilityIcon, utilityLabel, utilityTag) = when (activeTab) {
        TvLibraryTab.SAVED -> Triple(LucideIcons.Tune, "Refine", "tv_library_refine_button")
        TvLibraryTab.HISTORY -> Triple(LucideIcons.Delete, "Clear", "tv_library_clear_history_button")
        TvLibraryTab.PLAYLISTS -> Triple(LucideIcons.Add, "New", "tv_library_new_playlist_button")
    }

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .zIndex(if (isUtilityFocused) 2f else 0f)
            .focusRequester(focusRequester)
            .focusProperties {
                left = leftFocusRequester
                up = FocusRequester.Cancel
                right = FocusRequester.Cancel
                down = downFocusRequester
            }
            .testTag(utilityTag)
            .tvClickable(
                shape = segmentShape,
                focusedScale = 1.0f,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = "library:notch:utility",
                focusFallbackKey = "library:tab:saved",
                onFocusChange = { isUtilityFocused = it },
                onClickLabel = utilityLabel,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = focusScale
                    scaleY = focusScale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    shape = segmentShape
                    clip = false
                }
                .drawBehind {
                    val bottomRadiusPx = segmentBottomRadius.toPx()
                    if (focusFillAlpha > 0.01f) {
                        val fillPath = buildBottomRoundedNotchPath(
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            bottomCornerRadiusPx = bottomRadiusPx,
                            closedTop = true
                        )
                        drawPath(path = fillPath, color = Color.White.copy(alpha = focusFillAlpha))
                    } else if (isUtilityActive) {
                        val fillPath = buildBottomRoundedNotchPath(
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            bottomCornerRadiusPx = bottomRadiusPx,
                            closedTop = true
                        )
                        val edgePath = buildBottomRoundedNotchPath(
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            bottomCornerRadiusPx = bottomRadiusPx,
                            closedTop = false
                        )
                        drawPath(path = fillPath, color = Color.White.copy(alpha = 0.16f))
                        drawPath(
                            path = edgePath,
                            color = Color.White.copy(alpha = 0.28f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = HairlineWidth.toPx())
                        )
                    }
                }
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = utilityIcon,
                    contentDescription = null,
                    tint = utilityContentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = utilityLabel,
                    style = AppTypography.labelLarge.copy(
                        fontSize = 16.sp,
                        fontWeight = if (isUtilityFocused || isUtilityActive) FontWeight.SemiBold else FontWeight.Medium,
                        color = utilityContentColor,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                if (isUtilityActive) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (isUtilityFocused) EuthopiarGlassTokens.TextDark else Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = refineActiveCount.toString(),
                            style = AppTypography.badge.copy(
                                color = if (isUtilityFocused) Color.White else EuthopiarGlassTokens.TextDark,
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

@Composable
internal fun TvLibrarySectionTitleRow(
    title: String,
    startInset: Dp,
    endInset: Dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startInset, end = endInset, top = 6.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = AppTypography.titleLarge.copy(
                letterSpacing = (-0.4).sp,
                color = TextPrimary,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TvLibraryActiveRefineStrip(
    savedFilter: LibraryFilter,
    sortOrder: LibrarySortOrder,
    startInset: Dp,
    endInset: Dp,
    reduceMotion: Boolean,
    bringIntoViewSpec: BringIntoViewSpec,
    upFocusRequester: FocusRequester? = null,
    railFocusRequester: FocusRequester? = null,
    onClearFilter: () -> Unit,
    onClearSort: () -> Unit,
    onResetAll: () -> Unit,
    onFocused: (String) -> Unit
) {
    CompositionLocalProvider(
        LocalBringIntoViewSpec provides bringIntoViewSpec,
        LocalTvFocusRowScope provides TvFocusRowScope(
            rowKey = "library:refine:active",
            lazyItemKey = "tv_library_active_filters"
        )
    ) {
        val firstIsFilter = savedFilter != LibraryFilter.ALL
        val firstIsSort = !firstIsFilter && sortOrder != LibrarySortOrder.RECENTLY_ADDED

        val activeFiltersState = rememberLazyListState()
        LazyRow(
            state = activeFiltersState,
            contentPadding = PaddingValues(
                start = startInset,
                end = endInset,
                top = 8.dp,
                bottom = 10.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .desktopHorizontalDragScroll(activeFiltersState)
                .focusRestorer()
                .focusGroup()
                .tvHorizontalLeftFeatherFade(enabled = !com.euthopiar.ui.navigation.NavChrome.desktopChrome, fadeColor = null)
                .testTag("tv_library_active_filters_row")
        ) {
            item(key = "active_eyebrow", contentType = "label") {
                Text(
                    text = "Active",
                    style = AppTypography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.64f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }

            if (savedFilter != LibraryFilter.ALL) {
                item(key = "active_filter", contentType = "filter_chip") {
                    TvLibraryRemovableChip(
                        label = savedFilter.tvDisplayLabel(),
                        reduceMotion = reduceMotion,
                        testTag = "tv_library_active_filter_chip",
                        focusKey = "library:refine:active:filter",
                        upFocusRequester = upFocusRequester,
                        leftFocusRequester = if (firstIsFilter) railFocusRequester else null,
                        onFocusChange = { if (it) onFocused("library:refine:active:filter") },
                        onClick = onClearFilter
                    )
                }
            }

            if (sortOrder != LibrarySortOrder.RECENTLY_ADDED) {
                item(key = "active_sort", contentType = "filter_chip") {
                    TvLibraryRemovableChip(
                        label = "Sort: ${sortOrder.tvShortLabel()}",
                        reduceMotion = reduceMotion,
                        testTag = "tv_library_active_sort_chip",
                        focusKey = "library:refine:active:sort",
                        upFocusRequester = upFocusRequester,
                        leftFocusRequester = if (firstIsSort) railFocusRequester else null,
                        onFocusChange = { if (it) onFocused("library:refine:active:sort") },
                        onClick = onClearSort
                    )
                }
            }

            item(key = "active_reset", contentType = "reset_chip") {
                TvLibraryRemovableChip(
                    label = "Reset",
                    reduceMotion = reduceMotion,
                    testTag = "tv_library_reset_refine",
                    focusKey = "library:refine:reset",
                    isSubtle = true,
                    upFocusRequester = upFocusRequester,
                    onFocusChange = { if (it) onFocused("library:refine:reset") },
                    onClick = onResetAll
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvLibraryRemovableChip(
    label: String,
    reduceMotion: Boolean,
    testTag: String,
    focusKey: String,
    isSubtle: Boolean = false,
    upFocusRequester: FocusRequester? = null,
    leftFocusRequester: FocusRequester? = null,
    onFocusChange: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var isFocused by remember { mutableStateOf(false) }
    val active = isFocused || (isDesktop && hovered)
    val chipShape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else ShapeFull
    val colors = rememberTvGlassFocusColors(
        isFocused = if (isDesktop) false else isFocused,
        isSelected = !isSubtle,
        unfocusedContainer = if (isDesktop) {
            if (active) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover else com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground
        } else Color.White.copy(alpha = if (isSubtle) 0.08f else 0.14f),
        selectedContainer = if (isDesktop) {
            if (active) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover else com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated
        } else Color.White.copy(alpha = 0.14f),
        focusedContainer = Color.White,
        focusedContentColor = EuthopiarGlassTokens.TextDark,
        unfocusedContentColor = Color.White,
        unselectedContentColor = Color.White.copy(alpha = 0.88f),
        unfocusedBorderAlpha = if (isDesktop) (if (active) 0.35f else 0.10f) else 0.20f,
        selectedBorderAlpha = if (isDesktop) (if (active) 0.35f else 0.16f) else 0.28f,
        reduceMotion = reduceMotion
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .height(if (isDesktop) 34.dp else 40.dp)
            .zIndex(if (active) 2f else 0f)
            .then(
                if (upFocusRequester != null || leftFocusRequester != null) {
                    Modifier.focusProperties {
                        if (upFocusRequester != null) up = upFocusRequester
                        if (leftFocusRequester != null) left = leftFocusRequester
                    }
                } else {
                    Modifier
                }
            )
            .testTag(testTag)
            .then(if (isDesktop) Modifier.hoverable(interaction) else Modifier)
            .tvClickable(
                shape = chipShape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = focusKey,
                focusFallbackKey = "library:refine:active",
                onFocusChange = {
                    isFocused = it
                    onFocusChange(it)
                },
                onClickLabel = "Remove $label",
                onClick = onClick
            )
            .clip(chipShape)
            .background(colors.containerColor)
            .border(if (isDesktop) 1.dp else HairlineWidth, colors.borderColor, chipShape)
            .padding(start = 12.dp, end = 10.dp)
    ) {
        Text(
            text = label,
            style = AppTypography.labelLarge.copy(
                fontSize = if (isDesktop) 13.sp else 16.sp,
                fontWeight = if (isFocused || !isSubtle) FontWeight.SemiBold else FontWeight.Medium,
                color = colors.contentColor,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
        Icon(
            imageVector = LucideIcons.Close,
            contentDescription = null,
            tint = if (!isDesktop && isFocused) EuthopiarGlassTokens.TextDark else Color.White.copy(alpha = 0.72f),
            modifier = Modifier.size(if (isDesktop) 14.dp else 16.dp)
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun TvLibraryContinueHeroCard(
    entity: PlaybackHistoryEntity,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    startInset: Dp,
    endInset: Dp,
    resumeFocusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    railFocusRequester: FocusRequester?,
    onFocused: (String) -> Unit,
    onResume: () -> Unit,
    onDetails: () -> Unit
) {
    val context = LocalContext.current
    val cleanTitle = remember(entity.title) { sanitizeTitle(entity.title) }
    val resolvedType = remember(entity) {
        entity.mediaType?.let {
            try { MediaType.valueOf(it) } catch (_: Exception) { null }
        } ?: if (entity.seasonNumber != null || entity.episodeNumber != null) MediaType.TV_SERIES else MediaType.MOVIE
    }
    val syntheticItem = remember(entity, cleanTitle, resolvedType) {
        MediaItem(
            id = entity.mediaId,
            title = cleanTitle,
            url = "",
            posterUrl = entity.posterUrl,
            backdropUrl = entity.backdropUrl,
            type = resolvedType,
            provider = entity.provider
        )
    }
    val enrichment = rememberTvCardMediaEnrichment(item = syntheticItem)
    val artworkUrl = enrichment.backdropUrl
        ?: entity.backdropUrl?.takeIf { it.isNotBlank() }
        ?: entity.posterUrl?.takeIf { it.isNotBlank() }
    val effectiveLogoUrl = enrichment.logoUrl

    val progress = if (entity.durationMs > 0L) {
        (entity.currentPositionMs.toFloat() / entity.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val remainingMin = ((entity.durationMs - entity.currentPositionMs).coerceAtLeast(0L) / 60_000L).toInt()
    val timeLeftLabel = when {
        entity.durationMs <= 0L -> null
        remainingMin <= 1 -> "1 min left"
        remainingMin < 60 -> "$remainingMin min left"
        else -> {
            val h = remainingMin / 60
            val m = remainingMin % 60
            if (m == 0) "${h}h left" else "${h}h ${m}m left"
        }
    }
    val episodeLine = remember(entity) {
        buildString {
            if (entity.seasonNumber != null && entity.episodeNumber != null) {
                append("S${entity.seasonNumber} E${entity.episodeNumber}")
                entity.episodeTitle?.takeIf { it.isNotBlank() }?.let {
                    append("  ${sanitizeTitle(it)}")
                }
            }
        }.ifBlank { null }
    }

    var isResumeFocused by remember { mutableStateOf(false) }
    var isDetailsFocused by remember { mutableStateOf(false) }
    val isActive = isResumeFocused || isDetailsFocused

    val backdropScale by animateFloatAsState(
        targetValue = if (isActive && !reduceMotion) 1.035f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.88f, stiffness = 360f),
        label = "tvLibraryContinueBackdropScale"
    )

    var isLogoError by remember(effectiveLogoUrl) { mutableStateOf(false) }
    val logoRequest = remember(context, effectiveLogoUrl) {
        effectiveLogoUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(480, 140)
                .precision(Precision.INEXACT)
                .bitmapConfig(Bitmap.Config.ARGB_8888)
                .transformations(TrimTransparentTransformation.Default)
                .build()
        }
    }

    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val cardShape = if (isDesktop) {
        com.euthopiar.ui.theme.LauncherStyle.PanelShape
    } else {
        RoundedCornerShape(22.dp)
    }
    val primaryGlass = rememberHeroFrostedGlassModifier(
        heroHazeState = null,
        shape = ShapeFull,
        heroMoodColor = moodColor,
        isPrimaryGlass = true
    )
    val secondaryGlass = rememberHeroFrostedGlassModifier(
        heroHazeState = null,
        shape = ShapeFull,
        heroMoodColor = moodColor,
        isPrimaryGlass = false
    )

    var heroCardSize by remember { mutableStateOf(IntSize.Zero) }
    val heroBringIntoViewResponder = remember {
        object : BringIntoViewResponder {
            override fun calculateRectForParent(localRect: Rect): Rect {
                return if (heroCardSize.width > 0 && heroCardSize.height > 0) {
                    Rect(0f, 0f, heroCardSize.width.toFloat(), heroCardSize.height.toFloat())
                } else {
                    localRect
                }
            }

            override suspend fun bringChildIntoView(localRect: () -> Rect?) {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { heroCardSize = it }
            .bringIntoViewResponder(heroBringIntoViewResponder)
            .padding(start = startInset, end = endInset, bottom = 14.dp)
            .height(232.dp)
            .heroMoodGlassSurface(
                shape = cardShape,
                moodColor = moodColor,
                isAmoled = isAmoled,
                hazeState = null,
                borderWidth = if (isActive) 1.4.dp else HairlineWidth,
                topLightAlpha = if (isActive) 0.14f else 0.09f,
                catchlightAlpha = if (isActive) 0.62f else 0.36f
            )
            .testTag("tv_library_continue_card")
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .size(960, 540)
                    .precision(Precision.INEXACT)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.60f)
                    .fillMaxHeight()
                    .then(
                        if (isDesktop) {
                            Modifier.drawWithCache {
                                val surfaceFade = Brush.horizontalGradient(
                                    0.00f to com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground,
                                    0.38f to com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground.copy(alpha = 0.65f),
                                    0.72f to Color.Transparent
                                )
                                onDrawWithContent {
                                    drawContent()
                                    drawRect(brush = surfaceFade)
                                }
                            }
                        } else {
                            Modifier
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                    scaleX = backdropScale
                                    scaleY = backdropScale
                                }
                                .drawWithCache {
                                    val horizontalMask = Brush.horizontalGradient(
                                        0.00f to Color.Transparent,
                                        0.14f to Color(0x28000000),
                                        0.38f to Color(0xBC000000),
                                        0.72f to Color.Black,
                                        1.00f to Color.Black
                                    )
                                    onDrawWithContent {
                                        drawContent()
                                        drawRect(brush = horizontalMask, blendMode = BlendMode.DstIn)
                                    }
                                }
                        }
                    )
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.56f)
                .padding(start = 24.dp, top = 16.dp, bottom = 16.dp, end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = "Continue Watching",
                style = AppTypography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.72f),
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false
            )

            if (logoRequest != null && !isLogoError) {
                AsyncImage(
                    model = logoRequest,
                    contentDescription = cleanTitle,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    onError = { isLogoError = true },
                    modifier = Modifier
                        .heightIn(min = 24.dp, max = 46.dp)
                        .widthIn(max = 260.dp)
                )
            } else {
                Text(
                    text = cleanTitle,
                    style = AppTypography.titleLarge.copy(
                        letterSpacing = (-0.4).sp,
                        color = TextPrimary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (episodeLine != null) {
                Text(
                    text = episodeLine,
                    style = AppTypography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                        color = Color.White.copy(alpha = 0.86f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (progress > 0f) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(0.88f)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.5.dp)
                            .clip(ShapeFull)
                            .background(Color.White.copy(alpha = 0.20f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .clip(ShapeFull)
                                .background(if (isDesktop) Color.White else Accent)
                        )
                    }
                    if (timeLeftLabel != null) {
                        Text(
                            text = timeLeftLabel,
                            style = AppTypography.badge.copy(
                                color = Color.White.copy(alpha = 0.80f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                TvHeroGlassPillButton(
                    glassModifier = primaryGlass,
                    reduceMotion = reduceMotion,
                    onClickLabel = "Resume $cleanTitle",
                    onClick = onResume,
                    solid = isDesktop,
                    onFocusChange = { focused ->
                        isResumeFocused = focused
                        if (focused) onFocused("library:continue:resume")
                    },
                    focusKey = "library:continue:resume",
                    focusFallbackKey = "library:continue",
                    focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                    modifier = Modifier
                        .height(Dimens.buttonHeight)
                        .then(if (resumeFocusRequester != null) Modifier.focusRequester(resumeFocusRequester) else Modifier)
                        .focusProperties {
                            if (railFocusRequester != null) left = railFocusRequester
                            if (upFocusRequester != null) up = upFocusRequester
                        }
                        .testTag("tv_library_continue_resume")
                ) { contentTint, _ ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Play,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Resume",
                            style = AppTypography.labelLarge.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = contentTint,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                TvHeroGlassPillButton(
                    glassModifier = secondaryGlass,
                    reduceMotion = reduceMotion,
                    onClickLabel = "Details for $cleanTitle",
                    onClick = onDetails,
                    onFocusChange = { focused ->
                        isDetailsFocused = focused
                        if (focused) onFocused("library:continue:details")
                    },
                    focusKey = "library:continue:details",
                    focusFallbackKey = "library:continue",
                    focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                    modifier = Modifier
                        .height(Dimens.buttonHeight)
                        .then(
                            if (upFocusRequester != null) {
                                Modifier.focusProperties { up = upFocusRequester }
                            } else {
                                Modifier
                            }
                        )
                        .testTag("tv_library_continue_details")
                ) { contentTint, _ ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Info,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Details",
                            style = AppTypography.labelLarge.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = contentTint,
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

@Composable
internal fun TvLibraryThreeColumnGridRow(
    rowItems: List<LibraryItem>,
    rowKey: String,
    lazyItemKey: String,
    startInset: Dp,
    endInset: Dp,
    gridGap: Dp,
    cardWidth: Dp,
    cardHeight: Dp,
    cornerRadius: Dp,
    showProgress: Boolean,
    upFocusRequester: FocusRequester? = null,
    onUpOverride: (() -> Unit)? = null,
    railFocusRequester: FocusRequester?,
    itemRequesters: MutableMap<String, FocusRequester>,
    onItemFocus: (LibraryItem) -> Unit,
    onItemClick: (LibraryItem) -> Unit,
    onItemLongClick: (LibraryItem) -> Unit
) {
    CompositionLocalProvider(
        LocalTvFocusRowScope provides TvFocusRowScope(
            rowKey = rowKey,
            lazyItemKey = lazyItemKey
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onUpOverride != null) {
                        Modifier.onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                                onUpOverride()
                                true
                            } else {
                                false
                            }
                        }
                    } else {
                        Modifier
                    }
                )
                .padding(start = startInset, end = endInset, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(gridGap),
            verticalAlignment = Alignment.Top
        ) {
            rowItems.forEachIndexed { colIndex, item ->
                key("${colIndex}_${item.id}") {
                    val mediaItem = remember(item) { item.toTvMediaItem() }
                    val cwSpec = remember(item, showProgress) {
                        if (showProgress) item.toContinueWatchingSpec() else null
                    }
                    val notchTag = remember(item) { item.toLibraryNotchTag() }
                    val cardRequester = remember(item.id) { FocusRequester() }
                    DisposableEffect(item.id, cardRequester) {
                        itemRequesters[item.id] = cardRequester
                        onDispose {
                            if (itemRequesters[item.id] === cardRequester) {
                                itemRequesters.remove(item.id)
                            }
                        }
                    }
                    TvHorizontalMediaCard(
                        item = mediaItem,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        cornerRadius = cornerRadius,
                        focusedScale = EuthopiarMotionTokens.MediaCardFocusScale,
                        notchTag = notchTag,
                        continueWatching = cwSpec,
                        subtleBottomOutline = true,
                        focusKey = "$rowKey:${item.id}",
                        leftFocusRequester = if (colIndex == 0) railFocusRequester else null,
                        upFocusRequester = upFocusRequester,
                        onFocusChange = { focused ->
                            if (focused) onItemFocus(item)
                        },
                        onClick = { onItemClick(item) },
                        onLongClick = { onItemLongClick(item) },
                        modifier = Modifier
                            .focusRequester(cardRequester)
                            .testTag("tv_library_card_${item.mediaId}")
                    )
                }
            }
        }
    }
}

@Composable
internal fun TvLibraryPlaylistCard(
    playlist: Playlist,
    cardWidth: Dp,
    cardHeight: Dp,
    cornerRadius: Dp,
    leftFocusRequester: FocusRequester?,
    upFocusRequester: FocusRequester? = null,
    onFocus: () -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coverUrl = remember(playlist.items) {
        playlist.items.firstNotNullOfOrNull { it.backdropUrl?.takeIf { u -> u.isNotBlank() } ?: it.posterUrl?.takeIf { u -> u.isNotBlank() } }
    }
    val countText = "${playlist.items.size} ${if (playlist.items.size == 1) "title" else "titles"}"

    TvShowcaseCardFrame(
        cardWidth = cardWidth,
        cardHeight = cardHeight,
        cornerRadius = cornerRadius,
        contentDescription = "${playlist.title}, $countText",
        onClick = onClick,
        onLongClick = onLongClick,
        focusedScale = EuthopiarMotionTokens.MediaCardFocusScale,
        focusKey = "library:playlist:${playlist.id}",
        subtleBottomOutline = true,
        leftFocusRequester = leftFocusRequester,
        upFocusRequester = upFocusRequester,
        onFocusChange = { if (it) onFocus() },
        modifier = modifier.testTag("tv_library_playlist_${playlist.id}")
    ) { _ ->
        val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDesktop) {
                        Brush.linearGradient(
                            colors = listOf(
                                com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated,
                                com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1A1E2B), Color(0xFF0E1017))
                        )
                    }
                )
        ) {
            if (!coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(coverUrl)
                        .size(640, 360)
                        .precision(Precision.INEXACT)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = LucideIcons.Episodes,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(44.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.00f to Color(0x1807090E),
                            0.45f to Color(0x6607090E),
                            1.00f to Color(0xEB07090E)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = countText,
                        style = AppTypography.badge.copy(
                            color = Color.White.copy(alpha = 0.78f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                    if (playlist.isSystem) {
                        Text(
                            text = "System",
                            style = AppTypography.badge.copy(
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.54f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Text(
                    text = playlist.title,
                    style = AppTypography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        color = TextPrimary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
internal fun TvLibraryPlaylistDetailContent(
    playlist: Playlist,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    startInset: Dp,
    endInset: Dp,
    gridGap: Dp,
    cardWidth: Dp,
    cardHeight: Dp,
    cornerRadius: Dp,
    railFocusRequester: FocusRequester?,
    bringIntoViewSpec: BringIntoViewSpec,
    anyDialogOpen: Boolean,
    pendingRemoval: PendingPlaylistRemovalTarget?,
    onClearPendingRemoval: () -> Unit,
    onBack: () -> Unit,
    onDeletePlaylist: () -> Unit,
    onItemFocus: (PlaylistItem, String) -> Unit,
    onItemClick: (PlaylistItem) -> Unit,
    onItemLongClick: (PlaylistItem) -> Unit
) {
    val detailListState = rememberSaveable(playlist.id, saver = LazyListState.Saver) { LazyListState() }
    val backFocusRequester = remember { FocusRequester() }
    val deleteFocusRequester = remember { FocusRequester() }
    val itemRequesters = remember(playlist.id) { mutableMapOf<String, FocusRequester>() }
    val focusMemory = LocalTvContentFocusMemory.current
    val focusRoute = LocalTvContentFocusRoute.current ?: NavTab.LIBRARY.route
    val windowInfo = LocalWindowInfo.current
    val pendingRestoreVersion = focusMemory?.pendingRestoreVersion(focusRoute) ?: 0

    val orderedDetailKeys = remember(playlist) {
        buildPlaylistDetailLazyItemKeys(playlist)
    }

    var initializedPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(playlist.id) {
        if (initializedPlaylistId != playlist.id) {
            initializedPlaylistId = playlist.id
            val savedKey = focusMemory?.savedKeyForRoute(focusRoute)
            val restoringItemInThisPlaylist = savedKey != null &&
                savedKey.startsWith("library:pl:${playlist.id}:")
            if (!restoringItemInThisPlaylist) {
                runCatching { detailListState.scrollToItem(0) }
                withFrameNanos { }
                withFrameNanos { }
                runCatching { backFocusRequester.requestFocus() }
            }
        }
    }

    // Offscreen scroll + exact focus restoration inside open Playlist detail when returning from Details/Player
    LaunchedEffect(playlist.id, pendingRestoreVersion, windowInfo.isWindowFocused) {
        val mem = focusMemory ?: return@LaunchedEffect
        if (!windowInfo.isWindowFocused) return@LaunchedEffect
        if (!mem.isPendingRestore(focusRoute)) return@LaunchedEffect
        val savedKey = mem.savedKeyForRoute(focusRoute) ?: return@LaunchedEffect
        if (!savedKey.startsWith("library:pl:${playlist.id}:")) return@LaunchedEffect

        withFrameNanos { }
        val savedLazyKey = mem.savedLazyItemKeyForRoute(focusRoute)
        if (savedLazyKey != null && detailListState.layoutInfo.visibleItemsInfo.none { it.key == savedLazyKey }) {
            val targetIdx = resolveLibraryLazyItemIndex(savedLazyKey, orderedDetailKeys)
            detailListState.scrollToItem(targetIdx)
            withFrameNanos { }
        }
        var restored = mem.tryRestoreExactForRoute(focusRoute)
        var attempts = 0
        while (!restored && attempts < 10) {
            withFrameNanos { }
            restored = mem.tryRestoreExactForRoute(focusRoute)
            attempts++
        }
        if (!restored && !mem.restoreFallbackForRoute(focusRoute)) {
            runCatching { backFocusRequester.requestFocus() }
            mem.clearPendingRestore(focusRoute)
        }
    }

    // Neighbor item / Back button focus handoff after removing an item from the open playlist
    LaunchedEffect(playlist.items, pendingRemoval, anyDialogOpen) {
        val removal = pendingRemoval ?: return@LaunchedEffect
        if (anyDialogOpen || removal.playlistId != playlist.id) return@LaunchedEffect
        if (playlist.items.any { it.uniqueKey == removal.removedUniqueKey }) return@LaunchedEffect

        onClearPendingRemoval()
        withFrameNanos { }
        withFrameNanos { }

        if (playlist.items.isEmpty()) {
            runCatching { detailListState.scrollToItem(0) }
            withFrameNanos { }
            runCatching { backFocusRequester.requestFocus() }
        } else {
            val targetKey = removal.neighborUniqueKey
                ?.takeIf { key -> playlist.items.any { it.uniqueKey == key } }
                ?: playlist.items.first().uniqueKey
            val itemIdx = playlist.items.indexOfFirst { it.uniqueKey == targetKey }
            if (itemIdx >= 0) {
                val targetRowKeyPrefix = "pl_detail_row_${itemIdx / 3}_"
                val rowIdx = orderedDetailKeys.indexOfFirst { it.startsWith(targetRowKeyPrefix) }
                if (rowIdx >= 0 && detailListState.layoutInfo.visibleItemsInfo.none { it.index == rowIdx }) {
                    detailListState.scrollToItem(rowIdx)
                    withFrameNanos { }
                }
            }
            val restored = itemRequesters[targetKey]?.let { req ->
                runCatching { req.requestFocus(); true }.getOrDefault(false)
            } ?: false
            if (!restored) {
                runCatching { backFocusRequester.requestFocus() }
            }
        }
    }

    val buttonGlass = Modifier.heroMoodGlassSurface(
        shape = ShapeFull,
        moodColor = moodColor,
        isAmoled = isAmoled,
        hazeState = null,
        solidAlpha = 0.86f,
        borderWidth = HairlineWidth,
        topLightAlpha = 0.10f,
        catchlightAlpha = 0.34f
    )

    CompositionLocalProvider(LocalBringIntoViewSpec provides bringIntoViewSpec) {
        LazyColumn(
            state = detailListState,
            contentPadding = PaddingValues(top = Dimens.TvOverscanPadding, bottom = maxOf(56.dp, Dimens.TvOverscanPadding)),
            modifier = Modifier
                .fillMaxSize()
                .focusRestorer()
                .focusGroup()
                .testTag("tv_library_playlist_detail")
        ) {
            item(key = "tv_playlist_detail_header", contentType = "playlist_detail_header") {
                CompositionLocalProvider(
                    LocalTvFocusRowScope provides TvFocusRowScope(
                        rowKey = "library:pl:${playlist.id}:header",
                        lazyItemKey = "tv_playlist_detail_header"
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = startInset, end = endInset, bottom = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            TvHeroGlassPillButton(
                                glassModifier = buttonGlass,
                                reduceMotion = reduceMotion,
                                onClickLabel = "Back to Playlists",
                                onClick = onBack,
                                focusKey = "library:pl:${playlist.id}:back",
                                focusFallbackKey = "library:pl:${playlist.id}:header",
                                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                                modifier = Modifier
                                    .size(Dimens.buttonHeight)
                                    .focusRequester(backFocusRequester)
                                    .focusProperties {
                                        up = FocusRequester.Cancel
                                        if (railFocusRequester != null) left = railFocusRequester
                                        right = if (!playlist.isSystem) deleteFocusRequester else FocusRequester.Cancel
                                    }
                                    .testTag("tv_library_playlist_back")
                            ) { contentTint, _ ->
                                Icon(
                                    imageVector = LucideIcons.ArrowBack,
                                    contentDescription = "Back",
                                    tint = contentTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Text(
                                text = playlist.title,
                                style = AppTypography.titleLarge.copy(
                                    fontSize = 26.sp,
                                    letterSpacing = (-0.4).sp,
                                    color = TextPrimary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!playlist.isSystem) {
                            TvHeroGlassPillButton(
                                glassModifier = buttonGlass,
                                reduceMotion = reduceMotion,
                                onClickLabel = "Delete playlist",
                                onClick = onDeletePlaylist,
                                focusKey = "library:pl:${playlist.id}:delete",
                                focusFallbackKey = "library:pl:${playlist.id}:header",
                                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                                modifier = Modifier
                                    .height(Dimens.buttonHeight)
                                    .focusRequester(deleteFocusRequester)
                                    .focusProperties {
                                        up = FocusRequester.Cancel
                                        left = backFocusRequester
                                        right = FocusRequester.Cancel
                                    }
                                    .testTag("tv_library_playlist_delete")
                            ) { contentTint, _ ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.padding(horizontal = 18.dp)
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Delete,
                                        contentDescription = null,
                                        tint = contentTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Delete",
                                        style = AppTypography.labelLarge.copy(
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = contentTint,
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

            if (playlist.items.isEmpty()) {
                item(key = "tv_playlist_detail_empty", contentType = "empty") {
                    CompositionLocalProvider(
                        LocalTvFocusRowScope provides TvFocusRowScope(
                            rowKey = "library:pl:${playlist.id}:empty",
                            lazyItemKey = "tv_playlist_detail_empty"
                        )
                    ) {
                        TvLibraryEmptyCard(
                            icon = LucideIcons.Episodes,
                            title = "This playlist is empty",
                            subtitle = "Add titles from quick actions or Details.",
                            primaryLabel = "Back to Playlists",
                            primaryIcon = LucideIcons.ArrowBack,
                            onPrimaryClick = onBack,
                            moodColor = moodColor,
                            isAmoled = isAmoled,
                            reduceMotion = reduceMotion,
                            startInset = startInset,
                            endInset = endInset,
                            upFocusRequester = backFocusRequester,
                            railFocusRequester = railFocusRequester
                        )
                    }
                }
            } else {
                val rows = playlist.items.chunked(3)
                itemsIndexed(
                    items = rows,
                    key = { idx, row -> "pl_detail_row_${idx}_${row.firstOrNull()?.uniqueKey ?: ""}" },
                    contentType = { _, _ -> "playlist_detail_row" }
                ) { rowIndex, rowItems ->
                    val rowLazyKey = "pl_detail_row_${rowIndex}_${rowItems.firstOrNull()?.uniqueKey ?: ""}"
                    CompositionLocalProvider(
                        LocalTvFocusRowScope provides TvFocusRowScope(
                            rowKey = "library:pl:${playlist.id}:$rowIndex",
                            lazyItemKey = rowLazyKey
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = startInset, end = endInset, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(gridGap),
                            verticalAlignment = Alignment.Top
                        ) {
                            rowItems.forEachIndexed { colIndex, plItem ->
                                key("${colIndex}_${plItem.uniqueKey}") {
                                    val mediaItem = remember(plItem) { plItem.toTvMediaItem() }
                                    val cardRequester = remember(plItem.uniqueKey) { FocusRequester() }
                                    DisposableEffect(plItem.uniqueKey, cardRequester) {
                                        itemRequesters[plItem.uniqueKey] = cardRequester
                                        onDispose {
                                            if (itemRequesters[plItem.uniqueKey] === cardRequester) {
                                                itemRequesters.remove(plItem.uniqueKey)
                                            }
                                        }
                                    }
                                    val rowUpTarget = when {
                                        rowIndex > 0 -> null
                                        !playlist.isSystem && colIndex >= 1 -> deleteFocusRequester
                                        else -> backFocusRequester
                                    }
                                    TvHorizontalMediaCard(
                                        item = mediaItem,
                                        cardWidth = cardWidth,
                                        cardHeight = cardHeight,
                                        cornerRadius = cornerRadius,
                                        focusedScale = EuthopiarMotionTokens.MediaCardFocusScale,
                                        subtleBottomOutline = true,
                                        focusKey = "library:pl:${playlist.id}:${plItem.uniqueKey}",
                                        leftFocusRequester = if (colIndex == 0) railFocusRequester else null,
                                        upFocusRequester = rowUpTarget,
                                        onFocusChange = { if (it) onItemFocus(plItem, rowLazyKey) },
                                        onClick = { onItemClick(plItem) },
                                        onLongClick = { onItemLongClick(plItem) },
                                        modifier = Modifier
                                            .focusRequester(cardRequester)
                                            .testTag("tv_library_pl_item_${plItem.mediaId}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvLibraryEmptyCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    primaryLabel: String,
    primaryIcon: ImageVector,
    onPrimaryClick: () -> Unit,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    startInset: Dp,
    endInset: Dp,
    upFocusRequester: FocusRequester? = null,
    railFocusRequester: FocusRequester?
) {
    val primaryGlass = rememberHeroFrostedGlassModifier(
        heroHazeState = null,
        shape = ShapeFull,
        heroMoodColor = moodColor,
        isPrimaryGlass = true
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startInset, end = endInset, top = 8.dp, bottom = 18.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .heroMoodGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    moodColor = moodColor,
                    isAmoled = isAmoled,
                    hazeState = null,
                    borderWidth = HairlineWidth,
                    topLightAlpha = 0.10f,
                    catchlightAlpha = 0.36f
                )
                .padding(horizontal = 26.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = title,
                style = AppTypography.titleMedium.copy(
                    letterSpacing = (-0.3).sp,
                    color = TextPrimary,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )
            Text(
                text = subtitle,
                style = AppTypography.bodyMedium.copy(
                    color = TextSecondary
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            TvHeroGlassPillButton(
                glassModifier = primaryGlass,
                reduceMotion = reduceMotion,
                onClickLabel = primaryLabel,
                onClick = onPrimaryClick,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                modifier = Modifier
                    .height(Dimens.buttonHeight)
                    .then(
                        if (railFocusRequester != null || upFocusRequester != null) {
                            Modifier.focusProperties {
                                if (railFocusRequester != null) left = railFocusRequester
                                if (upFocusRequester != null) up = upFocusRequester
                            }
                        } else {
                            Modifier
                        }
                    )
                    .testTag("tv_library_empty_cta")
            ) { contentTint, _ ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 18.dp)
                ) {
                    Icon(
                        imageVector = primaryIcon,
                        contentDescription = null,
                        tint = contentTint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = primaryLabel,
                        style = AppTypography.labelLarge.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = contentTint,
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

