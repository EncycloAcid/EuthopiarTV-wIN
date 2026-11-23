package com.euthopiar.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.focusRestorer

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalDensity
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.bitmapConfig
import coil3.toBitmap
import com.euthopiar.core.model.MediaItem
import com.euthopiar.data.preferences.SectionLabelStyle
import com.euthopiar.data.preferences.Top10Style
import com.euthopiar.ui.theme.Accent
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Background
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.Outline
import com.euthopiar.ui.theme.ShapeS
import com.euthopiar.ui.theme.SurfaceHigh
import com.euthopiar.ui.theme.SurfaceLow
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.pressable
import com.euthopiar.ui.theme.rememberWindowDimensions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

private val posterTintCache = ConcurrentHashMap<String, Color>()

@Composable
fun rememberPosterTint(
    itemId: String,
    imageUrl: String?,
    fallbackColor: Color = Accent
): Color {
    val context = LocalContext.current
    var tintColor by remember(itemId) {
        mutableStateOf(posterTintCache[itemId] ?: fallbackColor)
    }

    LaunchedEffect(itemId, imageUrl) {
        if (posterTintCache.containsKey(itemId)) {
            tintColor = posterTintCache[itemId] ?: fallbackColor
            return@LaunchedEffect
        }
        if (imageUrl.isNullOrBlank()) {
            tintColor = fallbackColor
            return@LaunchedEffect
        }

        withContext(Dispatchers.IO) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .size(48, 48)
                    .allowHardware(false)
                    .bitmapConfig(Bitmap.Config.RGB_565)
                    .memoryCachePolicy(CachePolicy.DISABLED)
                    .build()
                val result = context.imageLoader.execute(request)
                if (result is SuccessResult) {
                    val rawBitmap = result.image.toBitmap()
                    val bitmap = if (rawBitmap.config == Bitmap.Config.HARDWARE) {
                        rawBitmap.copy(Bitmap.Config.ARGB_8888, false)
                    } else {
                        rawBitmap
                    }
                    val palette = androidx.palette.graphics.Palette.from(bitmap)
                        .maximumColorCount(8)
                        .generate()
                    val swatch = palette.vibrantSwatch
                        ?: palette.lightVibrantSwatch
                        ?: palette.darkVibrantSwatch
                        ?: palette.mutedSwatch
                        ?: palette.lightMutedSwatch
                        ?: palette.darkMutedSwatch
                        ?: palette.dominantSwatch

                    val extracted = if (swatch != null) {
                        val hsl = FloatArray(3)
                        androidx.core.graphics.ColorUtils.colorToHSL(swatch.rgb, hsl)
                        // Guarantee sufficient lightness on dark OLED background
                        if (hsl[2] < 0.45f) {
                            hsl[2] = 0.55f
                        }
                        // Guarantee minimum saturation so the numeral looks intentionally colored
                        if (hsl[1] < 0.35f) {
                            hsl[1] = (hsl[1] + 0.35f).coerceAtMost(0.95f)
                        }
                        Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
                    } else {
                        fallbackColor
                    }
                    posterTintCache[itemId] = extracted
                    withContext(Dispatchers.Main) {
                        tintColor = extracted
                    }
                }
            } catch (_: Throwable) {
                posterTintCache[itemId] = fallbackColor
                withContext(Dispatchers.Main) {
                    tintColor = fallbackColor
                }
            }
        }
    }

    val animatedTint by animateColorAsState(
        targetValue = tintColor,
        animationSpec = tween(durationMillis = 240, easing = com.euthopiar.ui.theme.AppleDecelCurve),
        label = "posterTint_$itemId"
    )

    return animatedTint
}

/**
 * Modern Netflix / Apple TV style "Top 10 Today" Row.
 * Supports PosterTinted and GlassTab treatments with zero layout shift.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun TopTenRow(
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Top 10 today",
    style: Top10Style = Top10Style.PosterTinted,
    sectionLabelStyle: SectionLabelStyle = SectionLabelStyle.AccentBar,
    subtitle: String? = null,
    eyebrow: String? = null,
    onItemLongClick: ((MediaItem) -> Unit)? = null,
    rowFocusKey: String = "top10:$title",
    lazyItemKey: String? = "universal_top_10",
    upFocusRequester: androidx.compose.ui.focus.FocusRequester? = null,
    firstCardFocusRequester: androidx.compose.ui.focus.FocusRequester? = null
) {
    if (items.isEmpty()) return
    val topItems = items.take(10)
    val windowDimensions = rememberWindowDimensions()
    val isTv = windowDimensions.isTV
    val scaleMode = LocalCardScaleMode.current
    val horizontalGap = if (isTv) {
        CardDimensions.tvShowcaseGap(scaleMode) + 4.dp
    } else {
        CardDimensions.topTenCardGap(scaleMode)
    }
    val bottomPadding = CardDimensions.railBottomSpacing(scaleMode)
    val contentPadding = if (isTv) {
        PaddingValues(
            start = Dimens.tvRailShowcaseStartInset,
            end = windowDimensions.horizontalMargin,
            top = 18.dp,
            bottom = 18.dp
        )
    } else {
        PaddingValues(
            start = windowDimensions.startContentMargin,
            end = windowDimensions.horizontalMargin
        )
    }
    val topTenRowState = androidx.compose.runtime.saveable.rememberSaveable(
        "top_10_row_$title",
        saver = androidx.compose.foundation.lazy.LazyListState.Saver
    ) {
        androidx.compose.foundation.lazy.LazyListState()
    }

    val showLeftFeather by androidx.compose.runtime.remember(topTenRowState) {
        androidx.compose.runtime.derivedStateOf {
            topTenRowState.firstVisibleItemIndex > 0 || topTenRowState.firstVisibleItemScrollOffset > 0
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
    LaunchedEffect(isTv, focusMemory, focusRoute, pendingRestoreVersion, rowFocusKey, topItems) {
        val mem = focusMemory ?: return@LaunchedEffect
        val route = focusRoute ?: return@LaunchedEffect
        if (!isTv || !mem.isPendingRestore(route)) return@LaunchedEffect
        val savedKey = mem.savedKeyForRoute(route) ?: return@LaunchedEffect
        val prefix = "$rowFocusKey:"
        if (!savedKey.startsWith(prefix)) return@LaunchedEffect
        val suffix = savedKey.removePrefix(prefix)
        val targetIndex = topItems.indexOfFirst { "${it.id}_${it.provider ?: ""}" == suffix }
        if (targetIndex >= 0 && topTenRowState.layoutInfo.visibleItemsInfo.none { it.index == targetIndex }) {
            topTenRowState.scrollToItem(targetIndex)
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalTvFocusRowScope provides TvFocusRowScope(
            rowKey = rowFocusKey,
            lazyItemKey = lazyItemKey
        )
    ) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = bottomPadding)
    ) {
        SectionHeader(
            title = title,
            style = sectionLabelStyle,
            subtitle = subtitle,
            eyebrow = eyebrow,
            startPaddingOverride = if (isTv) Dimens.tvRailShowcaseStartInset else null
        )

        val defaultBringIntoViewSpec = LocalBringIntoViewSpec.current
        val tvBringIntoViewSpec = rememberTvHorizontalBringIntoViewSpec(
            leadingClearance = Dimens.tvRailShowcaseStartInset + 64.dp
        )
        CompositionLocalProvider(
            LocalBringIntoViewSpec provides if (isTv) tvBringIntoViewSpec else defaultBringIntoViewSpec
        ) {
        LazyRow(
            state = topTenRowState,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(horizontalGap),
            modifier = Modifier
                .fillMaxWidth()
                .focusRestorer()
                .focusGroup()
                .tvHorizontalLeftFeatherFade(enabled = isTv && showLeftFeather, fadeColor = if (isTv) null else edgeFadeColor)
        ) {
            itemsIndexed(
                items = topItems,
                key = { _, item -> "top10_${item.id}_${item.provider ?: ""}" },
                contentType = { _, _ -> if (isTv) "tv_top10_card" else "top10_card" }
            ) { index, item ->
                if (isTv) {
                    TvHorizontalTopTenRankCard(
                        rank = index + 1,
                        item = item,
                        style = style,
                        onClick = { onItemClick(item) },
                        onLongClick = onItemLongClick?.let { { it(item) } },
                        upFocusRequester = upFocusRequester,
                        cardFocusRequester = if (index == 0) firstCardFocusRequester else null
                    )
                } else {
                    when (style) {
                        Top10Style.PosterTinted -> {
                            TopTenRankCardPosterTinted(
                                rank = index + 1,
                                item = item,
                                onClick = { onItemClick(item) },
                                onLongClick = onItemLongClick?.let { { it(item) } }
                            )
                        }
                        Top10Style.GlassTab -> {
                            TopTenRankCardGlassTab(
                                rank = index + 1,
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
    }
}

/**
 * TV horizontal Top 10 showcase card preserving the signature behind-card palette-tinted
 * glowing giant rank numeral (or GlassTab accent numeral) tucked behind a 16:9 [TvHorizontalMediaCard].
 */
@Composable
private fun TvHorizontalTopTenRankCard(
    rank: Int,
    item: MediaItem,
    style: Top10Style,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    upFocusRequester: androidx.compose.ui.focus.FocusRequester? = null,
    cardFocusRequester: androidx.compose.ui.focus.FocusRequester? = null
) {
    val scaleMode = LocalCardScaleMode.current
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current
    val cardWidth = CardDimensions.tvShowcaseWidth(scaleMode)
    val cardHeight = CardDimensions.tvShowcaseHeight(scaleMode)
    val gutterHeight = TV_CARD_GUTTER_HEIGHT

    val isTwoDigit = rank >= 10
    val tabPeekWidth = if (isTwoDigit) 84.dp else 54.dp
    val totalItemWidth = cardWidth + tabPeekWidth

    var isCardFocused by remember { mutableStateOf(false) }
    val numeralFocusParallaxState = animateFloatAsState(
        targetValue = if (isCardFocused) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 200),
        label = "tvTopTenNumeralParallax"
    )
    val maxParallaxOffsetPx = with(density) { (-8).dp.toPx() }

    val tintColor = rememberPosterTint(
        itemId = item.id,
        imageUrl = item.posterUrl ?: item.backdropUrl,
        fallbackColor = Accent
    )

    val glowBrush = remember(tintColor, style) {
        if (style == Top10Style.PosterTinted) {
            Brush.radialGradient(
                colors = listOf(
                    tintColor.copy(alpha = 0.44f),
                    tintColor.copy(alpha = 0.22f),
                    Color.Transparent
                )
            )
        } else {
            Brush.radialGradient(
                colors = listOf(
                    Accent.copy(alpha = 0.50f),
                    Accent.copy(alpha = 0.14f),
                    Color.Transparent
                )
            )
        }
    }

    val numberBrush = remember(tintColor) {
        Brush.verticalGradient(
            colors = listOf(
                tintColor.copy(alpha = 0.96f),
                tintColor.copy(alpha = 0.24f)
            )
        )
    }

    val glassBorderBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.25f),
                Color.White.copy(alpha = 0.08f)
            )
        )
    }

    Box(
        modifier = Modifier
            .width(totalItemWidth)
            .height(cardHeight + gutterHeight)
            .semantics {
                this.contentDescription = "Rank $rank, ${item.title}"
            }
            .zIndex(if (isCardFocused) 10f else 0f)
    ) {
        // LAYER 1: Ambient radial diffusion glow behind numeral
        val glowXOffset = if (isTwoDigit) (-14).dp else (-24).dp
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(bottom = gutterHeight)
                .size(220.dp)
                .offset(x = glowXOffset)
                .zIndex(0f)
                .drawBehind {
                    drawCircle(
                        brush = glowBrush,
                        radius = size.minDimension / 2f,
                        center = center,
                        blendMode = if (style == Top10Style.PosterTinted) BlendMode.Plus else BlendMode.Screen
                    )
                }
        )

        // LAYER 2: Giant palette-tinted rank numeral (or GlassTab rail), tucked ~25% behind left card edge
        when (style) {
            Top10Style.PosterTinted -> {
                val rankFontSize = if (isTwoDigit) 114.sp else 136.sp
                val rankLetterSpacing = if (isTwoDigit) (-0.06).em else (-0.04).em
                val rankXOffset = if (isTwoDigit) (-6).dp else (-2).dp

                Text(
                    text = rank.toString(),
                    style = AppTypography.numeralDisplay.copy(
                        fontSize = rankFontSize,
                        lineHeight = rankFontSize,
                        fontWeight = FontWeight.Black,
                        letterSpacing = rankLetterSpacing,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        brush = numberBrush
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = gutterHeight + 2.dp)
                        .offset(x = rankXOffset)
                        .graphicsLayer {
                            translationX = maxParallaxOffsetPx * numeralFocusParallaxState.value
                        }
                        .clearAndSetSemantics { }
                        .zIndex(1f)
                )
            }

            Top10Style.GlassTab -> {
                val glassTabWidth = if (isTwoDigit) 104.dp else 78.dp
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .width(glassTabWidth)
                        .height(cardHeight)
                        .zIndex(1f)
                        .graphicsLayer {
                            translationX = maxParallaxOffsetPx * 0.6f * numeralFocusParallaxState.value
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(
                            width = 1.dp,
                            brush = glassBorderBrush,
                            shape = RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val glassFontSize = if (isTwoDigit) 60.sp else 68.sp
                    Text(
                        text = rank.toString(),
                        style = AppTypography.numeralDisplay.copy(
                            fontSize = glassFontSize,
                            lineHeight = glassFontSize,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if (isTwoDigit) (-0.04).em else 0.em,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            color = Color.White.copy(alpha = 0.92f)
                        ),
                        modifier = Modifier
                            .offset(x = if (isTwoDigit) (-12).dp else (-10).dp)
                            .clearAndSetSemantics { }
                    )
                }
            }
        }

        // LAYER 3: Horizontal 16:9 Showcase Card overlapping the right edge of the rank numeral
        val railFocusRequester = com.euthopiar.ui.navigation.LocalTvRailFocusRequester.current
        TvHorizontalMediaCard(
            item = item,
            onClick = onClick,
            onLongClick = onLongClick,
            cardWidth = cardWidth,
            cardHeight = cardHeight,
            leftFocusRequester = if (rank == 1) railFocusRequester else null,
            upFocusRequester = upFocusRequester,
            onFocusChange = { isCardFocused = it },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .then(
                    if (cardFocusRequester != null) {
                        Modifier.focusRequester(cardFocusRequester)
                    } else {
                        Modifier
                    }
                )
                .zIndex(2f)
        )
    }
}

@Composable
private fun TopTenRankCardPosterTinted(
    rank: Int,
    item: MediaItem,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val scaleMode = LocalCardScaleMode.current
    val posterWidth = CardDimensions.verticalWidth(scaleMode)
    val posterHeight = posterWidth / Dimens.posterAspectRatio

    val isTwoDigit = rank >= 10
    val tabPeekWidth = if (isTwoDigit) 90.dp else 58.dp
    val totalItemWidth = posterWidth + tabPeekWidth

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) EuthopiarMotionTokens.PressScaleLarge else 1f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringPress,
        label = "topTenCardScale"
    )

    val tintColor = rememberPosterTint(
        itemId = item.id,
        imageUrl = item.posterUrl ?: item.backdropUrl,
        fallbackColor = Accent
    )

    val glowBrush = remember(tintColor) {
        Brush.radialGradient(
            colors = listOf(
                tintColor.copy(alpha = 0.44f),
                tintColor.copy(alpha = 0.22f),
                Color.Transparent
            )
        )
    }

    val numberBrush = remember(tintColor) {
        Brush.verticalGradient(
            colors = listOf(
                tintColor.copy(alpha = 0.96f),
                tintColor.copy(alpha = 0.22f)
            )
        )
    }

    Box(
        modifier = Modifier
            .width(totalItemWidth)
            .height(posterHeight)
            .semantics(mergeDescendants = true) {
                this.role = Role.Button
                this.contentDescription = "Rank $rank, ${item.title}"
            }
            .pressable(
                scaleDown = 1f,
                interactionSource = interactionSource,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .tvFocusable(shape = ShapeS)
    ) {
        // LAYER 1: GLOW (Luminous multi-stop radial diffusion centered behind numeral, radius ~140dp, BlendMode.Plus)
        val glowXOffset = if (isTwoDigit) (-18).dp else (-30).dp
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(280.dp)
                .offset(x = glowXOffset)
                .zIndex(0f)
                .drawBehind {
                    drawCircle(
                        brush = glowBrush,
                        radius = size.minDimension / 2f,
                        center = center,
                        blendMode = BlendMode.Plus
                    )
                }
        )

        // LAYER 2: RANK NUMBER (Flagship size, bold/black font weight, vertical brush 95% -> 4%, right 25-30% covered by card)
        val rankFontSize = if (isTwoDigit) 132.sp else 150.sp
        val rankLetterSpacing = if (isTwoDigit) (-0.06).em else (-0.04).em
        val rankXOffset = if (isTwoDigit) (-8).dp else (-4).dp

        Text(
            text = rank.toString(),
            style = AppTypography.numeralDisplay.copy(
                fontSize = rankFontSize,
                lineHeight = rankFontSize,
                fontWeight = FontWeight.Black,
                letterSpacing = rankLetterSpacing,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                brush = numberBrush
            ),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = rankXOffset)
                .clearAndSetSemantics { }
                .zIndex(1f)
        )

        // LAYER 3: POSTER CARD (Overlaps the right side of the numeral cleanly)
        Box(
            modifier = Modifier
                .width(posterWidth)
                .fillMaxHeight()
                .align(Alignment.CenterEnd)
                .zIndex(2f)
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                }
                .clip(ShapeS)
                .background(SurfaceLow)
                .border(0.5.dp, Color.White.copy(alpha = 0.03f), ShapeS)
        ) {
            AppAsyncImage(
                model = item.posterUrl ?: item.backdropUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                titleForFallback = item.title,
                modifier = Modifier.fillMaxSize()
            )

            ReleaseStatusBadge(
                status = item.releaseStatus,
                releaseDate = item.releaseDate,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(9.dp)
            )
        }
    }
}

@Composable
private fun TopTenRankCardGlassTab(
    rank: Int,
    item: MediaItem,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val scaleMode = LocalCardScaleMode.current
    val posterWidth = CardDimensions.verticalWidth(scaleMode)
    val posterHeight = posterWidth / Dimens.posterAspectRatio

    val isTwoDigit = rank >= 10
    val tabPeekWidth = if (isTwoDigit) 82.dp else 58.dp
    val totalItemWidth = posterWidth + tabPeekWidth
    val glassTabWidth = if (isTwoDigit) 108.dp else 84.dp

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) EuthopiarMotionTokens.PressScaleLarge else 1f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringPress,
        label = "topTenGlassCardScale"
    )

    val glassGlowBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Accent.copy(alpha = 0.55f),
                Accent.copy(alpha = 0.22f),
                Color.Transparent
            )
        )
    }

    val glassBorderBrush = remember {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.25f),
                Color.White.copy(alpha = 0.08f)
            )
        )
    }

    Box(
        modifier = Modifier
            .width(totalItemWidth)
            .height(posterHeight)
            .semantics(mergeDescendants = true) {
                this.role = Role.Button
                this.contentDescription = "Rank $rank, ${item.title}"
            }
            .pressable(
                scaleDown = 1f,
                interactionSource = interactionSource,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .tvFocusable(shape = ShapeS)
    ) {
        // LAYER 1: GLOW (Subtle radial gradient behind tab using Accent, radius ~90dp, alpha ~55% fading to 0%)
        val glowXOffset = if (isTwoDigit) 0.dp else (-10).dp
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(180.dp)
                .offset(x = glowXOffset)
                .zIndex(0f)
                .drawBehind {
                    drawCircle(
                        brush = glassGlowBrush,
                        radius = size.minDimension / 2f,
                        center = center,
                        blendMode = BlendMode.Screen
                    )
                }
        )

        // LAYER 2: GLASS TAB + RANK NUMBER (84dp/108dp width, 14dp radius, white 10% fill, 1dp 25% -> 8% border, 72sp bold 92% white)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(glassTabWidth)
                .fillMaxHeight()
                .zIndex(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .border(
                    width = 1.dp,
                    brush = glassBorderBrush,
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            val glassFontSize = 72.sp
            val glassLetterSpacing = if (isTwoDigit) (-0.04).em else 0.em
            val glassXOffset = if (isTwoDigit) (-14).dp else (-12).dp

            Text(
                text = rank.toString(),
                style = AppTypography.numeralDisplay.copy(
                    fontSize = glassFontSize,
                    lineHeight = glassFontSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = glassLetterSpacing,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    color = Color.White.copy(alpha = 0.92f)
                ),
                modifier = Modifier
                    .offset(x = glassXOffset)
                    .clearAndSetSemantics { }
            )
        }

        // LAYER 3: POSTER CARD (Overlaps the right 26dp of the 84dp tab)
        Box(
            modifier = Modifier
                .width(posterWidth)
                .fillMaxHeight()
                .align(Alignment.CenterEnd)
                .zIndex(2f)
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                }
                .clip(ShapeS)
                .background(SurfaceLow)
                .border(0.5.dp, Color.White.copy(alpha = 0.03f), ShapeS)
        ) {
            AppAsyncImage(
                model = item.posterUrl ?: item.backdropUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                titleForFallback = item.title,
                modifier = Modifier.fillMaxSize()
            )

            ReleaseStatusBadge(
                status = item.releaseStatus,
                releaseDate = item.releaseDate,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(9.dp)
            )
        }
    }
}

/**
 * Legacy Top 10 Rank Card preserved unused as requested.
 */
@Composable
@Suppress("unused")
private fun LegacyTopTenRankCard(
    rank: Int,
    item: MediaItem,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val scaleMode = LocalCardScaleMode.current
    val posterWidth = CardDimensions.verticalWidth(scaleMode)
    val posterHeight = posterWidth / Dimens.posterAspectRatio

    // Numeral height enlarged by 50% (from 40% to 60% of poster height) across all card settings
    val numeralHeight = posterHeight * 0.60f
    val numeralFontSize = (posterHeight.value * 0.60f).sp

    // Proportional visible width peeking out from behind the cards (~75% visible, ~25% tucked behind)
    val numeralVisibleWidth = when {
        rank >= 10 -> numeralHeight * 0.82f
        rank == 1 -> numeralHeight * 0.35f
        else -> numeralHeight * 0.48f
    }
    val totalCardWidth = posterWidth + numeralVisibleWidth

    val strokeWidthPx = (1.8f * scaleMode.verticalFactor).coerceIn(1.5f, 3.0f)
    val shadowStrokeWidthPx = strokeWidthPx * 2.2f

    // 5-degree forward italic slant: tan(5°) ≈ 0.08748866f
    val italicSkewFactor = -0.08749f

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) EuthopiarMotionTokens.PressScaleLarge else 1f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringPress,
        label = "legacyTopTenCardScale"
    )

    Box(
        modifier = Modifier
            .width(totalCardWidth)
            .height(posterHeight)
            .semantics(mergeDescendants = true) {
                this.role = Role.Button
                this.contentDescription = "Rank $rank, ${item.title}"
            }
            .pressable(
                scaleDown = 1f,
                interactionSource = interactionSource,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .tvFocusable(shape = ShapeS)
    ) {
        // LAYER 1: NUMERAL (Rendered behind the poster, anchored to bottom-left with 5° italic slant)
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .zIndex(0f)
                .drawWithContent {
                    drawIntoCanvas { canvas ->
                        val nativeCanvas = canvas.nativeCanvas
                        nativeCanvas.save()
                        nativeCanvas.translate(0f, size.height)
                        nativeCanvas.skew(italicSkewFactor, 0f)
                        nativeCanvas.translate(0f, -size.height)
                        drawContent()
                        nativeCanvas.restore()
                    }
                }
        ) {
            // Shadow / dark outer stroke for high contrast against any backdrop
            Text(
                text = rank.toString(),
                style = AppTypography.numeralDisplay.copy(
                    fontSize = numeralFontSize,
                    lineHeight = numeralFontSize,
                    fontWeight = FontWeight.Black,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    drawStyle = Stroke(width = shadowStrokeWidthPx, join = StrokeJoin.Round),
                    color = Background
                )
            )

            // Crisp silver / metallic hairline outline
            Text(
                text = rank.toString(),
                style = AppTypography.numeralDisplay.copy(
                    fontSize = numeralFontSize,
                    lineHeight = numeralFontSize,
                    fontWeight = FontWeight.Black,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    drawStyle = Stroke(width = strokeWidthPx, join = StrokeJoin.Round),
                    color = TextPrimary.copy(alpha = 0.85f)
                )
            )

            // Velvet dark charcoal interior fill
            Text(
                text = rank.toString(),
                style = AppTypography.numeralDisplay.copy(
                    fontSize = numeralFontSize,
                    lineHeight = numeralFontSize,
                    fontWeight = FontWeight.Black,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    color = SurfaceLow
                )
            )
        }

        // LAYER 2: 2:3 POSTER CARD (Rendered on top of the numeral's right side)
        Box(
            modifier = Modifier
                .width(posterWidth)
                .fillMaxHeight()
                .align(Alignment.CenterEnd)
                .zIndex(1f)
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                }
                .clip(ShapeS)
                .background(SurfaceLow)
                .border(0.5.dp, Color.White.copy(alpha = 0.03f), ShapeS)
        ) {
            AppAsyncImage(
                model = item.posterUrl ?: item.backdropUrl,
                contentDescription = null, // decorative - merged in parent semantics
                contentScale = ContentScale.Crop,
                titleForFallback = item.title,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
