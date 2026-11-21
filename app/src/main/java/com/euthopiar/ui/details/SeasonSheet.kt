package com.euthopiar.ui.details

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.euthopiar.core.model.EpisodeItem
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.rememberTvGlassFocusColors
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.theme.Accent
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.theme.rememberWindowDimensions
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Approved Frosted Glass Season Sheet:
 * - Obsidian dark 85% alpha (92% AMOLED)
 * - 24dp Haze background blur
 * - 0.5dp hairline border @ 16% white alpha
 * - 28dp top corners, 36x4dp drag handle
 * - Full-screen black scrim @ 65% opacity
 * - Pinned header: "Select season" (20sp Bold, 96% white), series name & season count (13sp Normal, 54% white)
 * - Subtle hairline divider: 0.5dp @ 10% white alpha
 * - Rows: 48dp tall with 0.5dp hairline separators
 * - Pop selection animation with 200ms close delay
 */
@Composable
fun SeasonSheet(
    seriesTitle: String,
    availableSeasons: List<Int>,
    selectedSeason: Int,
    episodes: List<EpisodeItem>,
    onSelectSeason: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    seasonBanners: Map<Int, String> = emptyMap(),
    seasonYears: Map<Int, Int> = emptyMap(),
    seasonNames: Map<Int, String> = emptyMap(),
    fallbackBackdropUrl: String? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val isAmoled = LocalAmoledMode.current
    val density = LocalDensity.current
    val isTv = rememberWindowDimensions().isTV

    val sheetProgress = remember { Animatable(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isDismissing by remember { mutableStateOf(false) }
    var locallySelectedSeason by remember { mutableIntStateOf(selectedSeason) }
    val selectedSeasonFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            sheetProgress.snapTo(1f)
        } else {
            sheetProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f)
            )
        }
    }

    val dismissWithAnim: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                if (reduceMotion) {
                    onDismiss()
                } else {
                    sheetProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 160, easing = LinearOutSlowInEasing)
                    )
                    onDismiss()
                }
            }
        }
    }

    BackHandler(enabled = true) { dismissWithAnim() }

    val maxSheetHeight = (configuration.screenHeightDp * if (isTv) 0.78f else 0.70f).dp
    val listState = rememberLazyListState()
    val tvGridState = rememberLazyGridState()
    var sheetHeightPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(availableSeasons, selectedSeason, isTv) {
        val selectedIdx = availableSeasons.indexOf(selectedSeason)
        if (isTv) {
            if (selectedIdx >= 0) {
                tvGridState.scrollToItem((selectedIdx - 2).coerceAtLeast(0))
            }
            if (availableSeasons.isNotEmpty()) {
                withFrameNanos { }
                kotlinx.coroutines.delay(40)
                runCatching { selectedSeasonFocusRequester.requestFocus() }
            }
        } else if (selectedIdx >= 0) {
            val targetIdx = (selectedIdx - 2).coerceAtLeast(0)
            listState.scrollToItem(targetIdx)
        }
    }

    val sheetShape = if (isTv) {
        RoundedCornerShape(EuthopiarGlassTokens.RadiusDialog)
    } else {
        RoundedCornerShape(topStart = EuthopiarGlassTokens.RadiusSheet, topEnd = EuthopiarGlassTokens.RadiusSheet)
    }
    val heroMoodColor = rememberHeroMoodGlassColor(label = "seasonSheetMood")
    val sheetFill = GlassDefaults.resolveHeroMoodSurfacePalette(
        moodColor = heroMoodColor,
        isAmoled = isAmoled
    ).solidSurfaceColor
    val headerMaxOffsetPx = remember(density) { with(density) { 8.dp.toPx() } }
    val progressProvider: () -> Float = { sheetProgress.value }

    if (isTv) {
        Dialog(
            onDismissRequest = dismissWithAnim,
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = true,
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            ApplyDialogWindowBlur(enabled = !isAmoled)
            BackHandler(enabled = true) { dismissWithAnim() }
            var sheetBackArmed by remember { mutableStateOf(false) }
            CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onPreviewKeyEvent { event ->
                            if (event.key == Key.Back || event.key == Key.Escape) {
                                when (event.type) {
                                    KeyEventType.KeyDown -> {
                                        if (event.nativeKeyEvent.repeatCount == 0) {
                                            sheetBackArmed = true
                                        }
                                        true
                                    }
                                    KeyEventType.KeyUp -> {
                                        val wasArmed = sheetBackArmed
                                        sheetBackArmed = false
                                        if (wasArmed && !event.nativeKeyEvent.isCanceled) {
                                            dismissWithAnim()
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
                            val v = if (reduceMotion) 1f else (progressProvider() / (250f / 340f)).coerceIn(0f, 1f)
                            drawRect(Color.Black.copy(alpha = (EuthopiarGlassTokens.ScrimAlpha * v).coerceIn(0f, EuthopiarGlassTokens.ScrimAlpha)))
                        }
                        .focusProperties { canFocus = false }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = dismissWithAnim
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = modifier
                            .widthIn(min = 600.dp, max = 740.dp)
                            .heightIn(max = maxSheetHeight)
                            .padding(24.dp)
                            .graphicsLayer {
                                val v = if (reduceMotion) 1f else progressProvider().coerceIn(0f, 1f)
                                val scale = if (reduceMotion) 1f else 0.94f + 0.06f * v
                                scaleX = scale
                                scaleY = scale
                                alpha = v
                            }
                            .focusProperties { canFocus = false }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { /* prevent click through */ }
                            )
                            .heroMoodGlassSurface(
                                shape = sheetShape,
                                moodColor = heroMoodColor,
                                isAmoled = isAmoled,
                                hazeState = null,
                                blurRadius = EuthopiarGlassTokens.BlurRadius,
                                borderWidth = EuthopiarGlassTokens.HairlineWidth,
                                topLightAlpha = 0.12f,
                                catchlightAlpha = 0.40f,
                                useWindowBlurTranslucentFill = !isAmoled
                            )
                    ) {
                        TvSeasonMatrixSheetBody(
                            seriesTitle = seriesTitle,
                            availableSeasons = availableSeasons,
                            selectedSeason = selectedSeason,
                            locallySelectedSeason = locallySelectedSeason,
                            episodes = episodes,
                            seasonBanners = seasonBanners,
                            seasonYears = seasonYears,
                            seasonNames = seasonNames,
                            fallbackBackdropUrl = fallbackBackdropUrl,
                            gridState = tvGridState,
                            progressProvider = progressProvider,
                            headerMaxOffsetPx = headerMaxOffsetPx,
                            reduceMotion = reduceMotion,
                            selectedSeasonFocusRequester = selectedSeasonFocusRequester,
                            onSelectSeason = { seasonNum ->
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                locallySelectedSeason = seasonNum
                                onSelectSeason(seasonNum)
                                dismissWithAnim()
                            }
                        )
                    }
                }
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = dismissWithAnim
                )
        ) {
            // Scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val v = if (reduceMotion) 1f else (progressProvider() / (250f / 340f)).coerceIn(0f, 1f)
                        drawRect(Color.Black.copy(alpha = (EuthopiarGlassTokens.ScrimAlpha * v).coerceIn(0f, EuthopiarGlassTokens.ScrimAlpha)))
                    }
            )

            // Sheet Container: slides up from bottom
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .onGloballyPositioned { coordinates ->
                        sheetHeightPx = coordinates.size.height.toFloat()
                    }
                    .offset {
                        val a = if (reduceMotion) 1f else progressProvider()
                        val slideDistance = if (sheetHeightPx > 0f) sheetHeightPx else with(density) { maxSheetHeight.toPx() }
                        val currentY = (1f - a) * slideDistance + dragOffsetY
                        IntOffset(0, currentY.roundToInt())
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* prevent click through */ }
                    )
                    .draggable(
                        state = rememberDraggableState { delta ->
                            val next = dragOffsetY + if (dragOffsetY + delta < 0f) delta * 0.18f else delta
                            dragOffsetY = next.coerceAtLeast(-24f)
                        },
                        orientation = Orientation.Vertical,
                        onDragStopped = { velocity ->
                            // Project momentum: fast downward flick (velocity > 900f px/s) or drag > 120f dismisses
                            val projected = dragOffsetY + (velocity * 0.15f)
                            if (dragOffsetY > 120f || (dragOffsetY > 24f && velocity > 900f) || projected > 220f) {
                                dismissWithAnim()
                            } else {
                                coroutineScope.launch {
                                    Animatable(dragOffsetY).animateTo(
                                        targetValue = 0f,
                                        initialVelocity = velocity,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioLowBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    ) {
                                        dragOffsetY = value
                                    }
                                }
                            }
                        }
                    )
                    .heroMoodGlassSurface(
                        shape = sheetShape,
                        moodColor = heroMoodColor,
                        isAmoled = isAmoled,
                        hazeState = hazeState,
                        blurRadius = EuthopiarGlassTokens.BlurRadius,
                        borderWidth = EuthopiarGlassTokens.HairlineWidth,
                        topLightAlpha = 0.11f,
                        catchlightAlpha = 0.36f
                    )
            ) {
                SeasonSheetBody(
                    seriesTitle = seriesTitle,
                    availableSeasons = availableSeasons,
                    selectedSeason = selectedSeason,
                    locallySelectedSeason = locallySelectedSeason,
                    episodes = episodes,
                    listState = listState,
                    progressProvider = progressProvider,
                    headerMaxOffsetPx = headerMaxOffsetPx,
                    sheetFill = sheetFill,
                    reduceMotion = reduceMotion,
                    isTv = false,
                    includeDragHandle = true,
                    selectedSeasonFocusRequester = selectedSeasonFocusRequester,
                    onSelectSeason = { seasonNum ->
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        locallySelectedSeason = seasonNum
                        onSelectSeason(seasonNum)
                        dismissWithAnim()
                    }
                )
            }
        }
    }
}

@Composable
private fun SeasonSheetBody(
    seriesTitle: String,
    availableSeasons: List<Int>,
    selectedSeason: Int,
    locallySelectedSeason: Int,
    episodes: List<EpisodeItem>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    progressProvider: () -> Float,
    headerMaxOffsetPx: Float,
    sheetFill: Color,
    reduceMotion: Boolean,
    isTv: Boolean,
    includeDragHandle: Boolean,
    selectedSeasonFocusRequester: FocusRequester,
    onSelectSeason: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (includeDragHandle) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.28f))
                )
            }
        } else {
            Spacer(modifier = Modifier.height(22.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val v = if (reduceMotion) 1f else progressProvider().coerceIn(0f, 1f)
                    alpha = v
                    translationY = if (reduceMotion) 0f else (1f - v) * headerMaxOffsetPx
                }
                .padding(horizontal = 24.dp)
                .padding(bottom = 14.dp)
        ) {
            Text(
                text = "Select season",
                style = EuthopiarGlassTokens.HeaderTitle.let {
                    if (isTv) it.copy(fontSize = 22.sp, lineHeight = 26.sp) else it
                }
            )

            Spacer(modifier = Modifier.height(4.dp))

            val seasonsCountText = when {
                availableSeasons.isEmpty() -> "0 seasons"
                availableSeasons.size == 1 -> "1 season"
                else -> "${availableSeasons.size} seasons"
            }
            val displayTitle = seriesTitle.ifBlank { "Series" }
            Text(
                text = "$displayTitle · $seasonsCountText",
                style = EuthopiarGlassTokens.HeaderSubtitle.let {
                    if (isTv) it.copy(fontSize = 15.sp, lineHeight = 20.sp) else it
                }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(EuthopiarGlassTokens.HairlineWidth)
                .background(EuthopiarGlassTokens.HairlineDivider)
        )

        Box(modifier = Modifier.fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = if (isTv) {
                    PaddingValues(vertical = 12.dp, horizontal = 20.dp)
                } else {
                    PaddingValues(bottom = 24.dp)
                },
                verticalArrangement = Arrangement.spacedBy(if (isTv) 8.dp else 0.dp)
            ) {
                itemsIndexed(availableSeasons, key = { _, s -> s }) { index, seasonNum ->
                    val isSelected = seasonNum == locallySelectedSeason
                    val epCount = episodes.count { it.seasonNumber == seasonNum }
                    val rowFocusModifier = if (isTv && (isSelected || (index == 0 && !availableSeasons.contains(selectedSeason)))) {
                        Modifier.focusRequester(selectedSeasonFocusRequester)
                    } else Modifier

                    SeasonRow(
                        seasonNumber = seasonNum,
                        episodeCount = epCount,
                        isSelected = isSelected,
                        staggerIndex = index,
                        progressProvider = progressProvider,
                        reduceMotion = reduceMotion,
                        isTv = isTv,
                        modifier = rowFocusModifier,
                        onSelect = { onSelectSeason(seasonNum) }
                    )

                    if (!isTv && index < availableSeasons.size - 1) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(EuthopiarGlassTokens.HairlineWidth)
                                .background(EuthopiarGlassTokens.HairlineDivider)
                        )
                    }
                }
            }

            if (listState.canScrollForward) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(70.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, sheetFill.copy(alpha = 0.85f))
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun SeasonRow(
    seasonNumber: Int,
    episodeCount: Int,
    isSelected: Boolean,
    staggerIndex: Int,
    progressProvider: () -> Float,
    reduceMotion: Boolean,
    isTv: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var isFocused by remember { mutableStateOf(false) }

    val scaleAnim by animateFloatAsState(
        targetValue = when {
            isTv -> 1f
            isPressed && !reduceMotion -> 0.96f
            else -> 1f
        },
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "rowScale"
    )

    val checkScale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "checkScale"
    )

    val staggerDelay = (staggerIndex.coerceAtMost(6) * 0.06f)
    val tvShape = RoundedCornerShape(14.dp)
    val tvGlassColors = if (isTv) {
        rememberTvGlassFocusColors(
            isFocused = isFocused,
            isSelected = isSelected,
            unfocusedContainer = Color.White.copy(alpha = 0.06f),
            selectedContainer = Color.White.copy(alpha = 0.14f),
            focusedContainer = Color.White,
            focusedContentColor = Color(0xFF0B0B0F),
            unfocusedContentColor = Color.White,
            unselectedContentColor = EuthopiarGlassTokens.TextWhite82,
            unfocusedBorderAlpha = 0.15f,
            selectedBorderAlpha = 0.28f,
            reduceMotion = reduceMotion
        )
    } else null
    val titleColor = if (isTv && tvGlassColors != null) {
        tvGlassColors.contentColor
    } else if (isSelected) Color.White else EuthopiarGlassTokens.TextWhite82
    val subtitleColor = if (isTv && isFocused) Color(0xFF0B0B0F).copy(alpha = 0.72f) else EuthopiarGlassTokens.TextWhite54

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (isTv) 54.dp else 48.dp)
            .zIndex(if (isTv && isFocused) 2f else 0f)
            .graphicsLayer {
                if (!isTv) {
                    scaleX = scaleAnim
                    scaleY = scaleAnim
                }
                val rowProgress = ((progressProvider() - staggerDelay) / (1f - staggerDelay)).coerceIn(0f, 1f)
                alpha = if (reduceMotion) 1f else rowProgress
                translationY = if (reduceMotion) 0f else (1f - rowProgress) * 10f
            }
            .then(
                if (isTv && tvGlassColors != null) {
                    Modifier
                        .tvClickable(
                            shape = tvShape,
                            focusedScale = 1.03f,
                            pressScale = 0.965f,
                            focusedBorderWidth = 0.dp,
                            focusedElevation = 6.dp,
                            onFocusChange = { isFocused = it },
                            onClickLabel = "Select Season $seasonNumber",
                            onClick = onSelect
                        )
                        .clip(tvShape)
                        .background(tvGlassColors.containerColor)
                        .border(0.6.dp, tvGlassColors.borderColor, tvShape)
                        .padding(horizontal = 16.dp)
                } else {
                    Modifier
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClick = onSelect
                        )
                        .background(if (isPressed) Color.White.copy(alpha = 0.06f) else Color.Transparent)
                        .padding(horizontal = 24.dp)
                }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Season $seasonNumber",
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = if (isTv) 17.sp else 15.5.sp,
                    fontWeight = if (isSelected || (isTv && isFocused)) FontWeight.SemiBold else FontWeight.Normal,
                    color = titleColor
                )
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "$episodeCount ${if (episodeCount == 1) "episode" else "episodes"}",
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = if (isTv) 15.sp else 12.sp,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = "tnum",
                        color = subtitleColor
                    )
                )

                Box(
                    modifier = Modifier.size(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = checkScale
                                    scaleY = checkScale
                                }
                                .clip(CircleShape)
                                .background(if (isTv && isFocused) Color(0xFF0B0B0F) else Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Selected",
                                tint = if (isTv && isFocused) Color.White else EuthopiarGlassTokens.TextDark,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Architectural 2-Column Chapter Matrix for Android TV Season selection.
 * Uses frosted index tiles with large tabular numerals, episode spans, and
 * Home-matching crisp white D-pad focus elevation.
 */
internal fun resolveSeasonDisplayTitle(seasonNumber: Int, rawSeasonName: String?): String {
    val fallbackTitle = if (seasonNumber <= 0) "Specials" else "Season $seasonNumber"
    val cleaned = rawSeasonName?.trim().orEmpty()
    if (cleaned.isBlank()) return fallbackTitle
    if (cleaned.equals(fallbackTitle, ignoreCase = true)) return fallbackTitle
    if (cleaned.equals("Season ${seasonNumber.toString().padStart(2, '0')}", ignoreCase = true)) {
        return fallbackTitle
    }
    return cleaned
}

@Composable
private fun TvSeasonMatrixSheetBody(
    seriesTitle: String,
    availableSeasons: List<Int>,
    selectedSeason: Int,
    locallySelectedSeason: Int,
    episodes: List<EpisodeItem>,
    seasonBanners: Map<Int, String>,
    seasonYears: Map<Int, Int>,
    seasonNames: Map<Int, String>,
    fallbackBackdropUrl: String?,
    gridState: LazyGridState,
    progressProvider: () -> Float,
    headerMaxOffsetPx: Float,
    reduceMotion: Boolean,
    selectedSeasonFocusRequester: FocusRequester,
    onSelectSeason: (Int) -> Unit
) {
    val episodesBySeason = remember(episodes) { episodes.groupBy { it.seasonNumber } }
    val headerEyebrowAccent = Color.White.copy(alpha = 0.78f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val v = if (reduceMotion) 1f else progressProvider().coerceIn(0f, 1f)
                    alpha = v
                    translationY = if (reduceMotion) 0f else (1f - v) * headerMaxOffsetPx
                }
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CHAPTERS · ${availableSeasons.size} SEASONS",
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.08.em,
                        fontFeatureSettings = "tnum",
                        color = headerEyebrowAccent,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
                if (episodes.isNotEmpty()) {
                    Text(
                        text = "${episodes.size} Total Episodes",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                            color = Color.White.copy(alpha = 0.64f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            }
            Text(
                text = seriesTitle.ifBlank { "Select Season" },
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(Color.White.copy(alpha = 0.12f))
        )

        val hasSelectedSeasonInList = availableSeasons.contains(selectedSeason)
        Box(modifier = Modifier.fillMaxWidth()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(
                    items = availableSeasons,
                    key = { _, s -> s }
                ) { index, seasonNum ->
                    val seasonEps = episodesBySeason[seasonNum].orEmpty()
                    val epCount = seasonEps.size
                    val seasonPosterUrl = seasonBanners[seasonNum]?.takeIf { it.isNotBlank() }
                    val seasonBackdropUrl = remember(seasonEps, seasonPosterUrl, fallbackBackdropUrl) {
                        seasonEps.firstOrNull { !it.thumbnail.isNullOrBlank() }?.thumbnail
                            ?: seasonPosterUrl
                            ?: fallbackBackdropUrl
                    }
                    val seasonYear = seasonYears[seasonNum]
                    val seasonTitle = resolveSeasonDisplayTitle(seasonNum, seasonNames[seasonNum])
                    val epRange = remember(seasonEps) {
                        if (seasonEps.isEmpty()) {
                            ""
                        } else {
                            val minEp = seasonEps.minOf { it.episodeNumber }
                            val maxEp = seasonEps.maxOf { it.episodeNumber }
                            if (minEp == maxEp) {
                                "E${minEp.toString().padStart(2, '0')}"
                            } else {
                                "E${minEp.toString().padStart(2, '0')}–E${maxEp.toString().padStart(2, '0')}"
                            }
                        }
                    }
                    val isSelected = seasonNum == locallySelectedSeason
                    val focusReqModifier = if (seasonNum == selectedSeason || (index == 0 && !hasSelectedSeasonInList)) {
                        Modifier.focusRequester(selectedSeasonFocusRequester)
                    } else {
                        Modifier
                    }

                    TvSeasonChapterTile(
                        seasonNum = seasonNum,
                        seasonTitle = seasonTitle,
                        episodeCount = epCount,
                        episodeRangeLabel = epRange,
                        seasonYear = seasonYear,
                        seasonPosterUrl = seasonPosterUrl ?: seasonBackdropUrl,
                        seasonBackdropUrl = seasonBackdropUrl,
                        isSelected = isSelected,
                        reduceMotion = reduceMotion,
                        onClick = { onSelectSeason(seasonNum) },
                        modifier = focusReqModifier
                    )
                }
            }

            if (gridState.canScrollForward) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xCC0B0B10))
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun TvSeasonChapterTile(
    seasonNum: Int,
    seasonTitle: String,
    episodeCount: Int,
    episodeRangeLabel: String,
    seasonYear: Int?,
    seasonPosterUrl: String?,
    seasonBackdropUrl: String?,
    isSelected: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var isFocused by remember { mutableStateOf(false) }
    val tileShape = RoundedCornerShape(18.dp)
    val indexNumeral = remember(seasonNum) {
        if (seasonNum <= 0) "SP" else seasonNum.toString().padStart(2, '0')
    }

    val focusColors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        isSelected = isSelected,
        unfocusedContainer = Color.White.copy(alpha = 0.06f),
        selectedContainer = Color.White.copy(alpha = 0.14f),
        focusedContainer = Color.White,
        focusedContentColor = Color(0xFF0B0B0F),
        unfocusedContentColor = Color.White,
        unselectedContentColor = Color.White.copy(alpha = 0.88f),
        reduceMotion = reduceMotion
    )

    val subtitleColor = when {
        isFocused -> Color(0xFF0B0B0F).copy(alpha = 0.72f)
        isSelected -> Color.White.copy(alpha = 0.82f)
        else -> Color.White.copy(alpha = 0.64f)
    }
    val eyebrowColor = when {
        isFocused -> Color(0xFF0B0B0F).copy(alpha = 0.65f)
        isSelected -> Color.White.copy(alpha = 0.88f)
        else -> Color.White.copy(alpha = 0.76f)
    }
    val borderColor = when {
        isFocused -> Color.White
        isSelected -> Color.White.copy(alpha = 0.44f)
        else -> Color.White.copy(alpha = 0.14f)
    }
    val bannerAlpha by animateFloatAsState(
        targetValue = when {
            isFocused -> 0.14f
            isSelected -> 0.36f
            else -> 0.26f
        },
        animationSpec = if (reduceMotion) snap() else tween(180, easing = FastOutSlowInEasing),
        label = "tvSeasonTileBannerAlpha"
    )
    val posterWidthPx = with(density) { 46.dp.toPx().roundToInt() }
    val posterHeightPx = with(density) { 68.dp.toPx().roundToInt() }
    val backdropWidthPx = with(density) { 260.dp.toPx().roundToInt() }
    val backdropHeightPx = with(density) { 96.dp.toPx().roundToInt() }
    val posterRequest = remember(context, seasonPosterUrl, posterWidthPx, posterHeightPx) {
        seasonPosterUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(posterWidthPx, posterHeightPx)
                .crossfade(180)
                .build()
        }
    }
    val backdropRequest = remember(context, seasonBackdropUrl, backdropWidthPx, backdropHeightPx) {
        seasonBackdropUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .size(backdropWidthPx, backdropHeightPx)
                .crossfade(200)
                .build()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .zIndex(if (isFocused) 2f else 0f)
            .tvClickable(
                shape = tileShape,
                focusedScale = 1.04f,
                pressScale = 0.965f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 8.dp,
                onFocusChange = { isFocused = it },
                onClickLabel = "Select Season $seasonNum",
                onClick = onClick
            )
            .clip(tileShape)
            .background(focusColors.containerColor)
            .border(if (isSelected && !isFocused) 0.85.dp else 0.6.dp, borderColor, tileShape)
    ) {
        if (backdropRequest != null) {
            AsyncImage(
                model = backdropRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.68f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                        alpha = bannerAlpha
                    }
                    .drawWithCache {
                        val featherBrush = Brush.horizontalGradient(
                            0.00f to Color.Transparent,
                            0.22f to Color(0x44000000),
                            0.64f to Color(0xCC000000),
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
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(68.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        if (isFocused) Color(0xFF0B0B0F).copy(alpha = 0.08f)
                        else Color.White.copy(alpha = 0.08f)
                    )
                    .border(
                        width = 0.6.dp,
                        color = if (isFocused) Color(0xFF0B0B0F).copy(alpha = 0.16f) else Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(9.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (posterRequest != null) {
                    AsyncImage(
                        model = posterRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = indexNumeral,
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            color = focusColors.contentColor.copy(alpha = 0.52f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val eyebrow = buildString {
                    append(if (seasonNum <= 0) "SPECIALS" else "SEASON $indexNumeral")
                    if (seasonYear != null && seasonYear > 0) {
                        append("  ·  ")
                        append(seasonYear)
                    }
                }
                Text(
                    text = eyebrow,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.08.em,
                        fontFeatureSettings = "tnum",
                        color = eyebrowColor,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = seasonTitle,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 16.sp,
                        fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = focusColors.contentColor,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val metaLine = buildString {
                    if (episodeRangeLabel.isNotEmpty()) {
                        append(episodeRangeLabel)
                        append("  ·  ")
                    }
                    append("$episodeCount ${if (episodeCount == 1) "Ep" else "Eps"}")
                }
                Text(
                    text = metaLine,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = "tnum",
                        color = subtitleColor,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isFocused) Color(0xFF0B0B0F) else Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Selected",
                        tint = if (isFocused) Color.White else EuthopiarGlassTokens.TextDark,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        if (isSelected && !isFocused) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(0.55f)
                    .height(2.dp)
                    .clip(ShapeFull)
                    .background(Color.White.copy(alpha = 0.72f))
            )
        }
    }
}
