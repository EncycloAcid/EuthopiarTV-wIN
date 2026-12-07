package com.euthopiar.ui.search

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.euthopiar.R
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.data.repository.LibraryRepository
import com.euthopiar.tv.companion.PortalSection
import com.euthopiar.tv.companion.TvCompanionQrDialog
import com.euthopiar.ui.components.CardDimensions
import com.euthopiar.ui.components.LocalCardScaleMode
import com.euthopiar.ui.components.LocalSnackbarController
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.LocalTvContentFocusRoute
import com.euthopiar.ui.components.LocalTvFocusRowScope
import com.euthopiar.ui.components.OfflineBanner
import com.euthopiar.ui.components.SectionHeader
import com.euthopiar.ui.components.TopTenRow
import com.euthopiar.ui.components.TvCardTopFlushNotchBadge
import com.euthopiar.ui.components.TvFocusRowScope
import com.euthopiar.ui.components.TvHeroGlassPillButton
import com.euthopiar.ui.components.TvHorizontalMediaCard
import com.euthopiar.ui.components.TvModalGlassContainer
import com.euthopiar.ui.components.TvModalPillButton
import com.euthopiar.ui.components.buildBottomRoundedNotchPath
import com.euthopiar.ui.components.deriveDefaultNotchTag
import com.euthopiar.ui.components.drawHorizontalCategoryLens
import com.euthopiar.ui.components.formatImdbScoreValue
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
import com.euthopiar.ui.library.sanitizeTitle
import com.euthopiar.ui.longpress.SheetActions
import com.euthopiar.ui.longpress.TvMediaQuickActionsDialog
import com.euthopiar.ui.longpress.UserReaction
import com.euthopiar.ui.longpress.toSheetItem
import com.euthopiar.ui.navigation.LocalTvRailFocusRequester
import com.euthopiar.ui.navigation.LocalTvRailFocused
import com.euthopiar.ui.navigation.NavTab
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
import com.euthopiar.ui.theme.SkeletonBase
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.euthopiarAmbientTvCanvas
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColorState
import com.euthopiar.ui.theme.rememberWindowDimensions
import com.euthopiar.ui.util.TrimTransparentTransformation
import com.euthopiar.ui.util.UserError
import com.euthopiar.ui.util.getHint
import com.euthopiar.ui.util.getTitle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun TvSearchBestMatchCard(
    item: MediaItem,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    startInset: Dp,
    endInset: Dp,
    playFocusRequester: FocusRequester,
    upFocusRequester: FocusRequester?,
    railFocusRequester: FocusRequester?,
    onFocused: (String) -> Unit,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    val cleanTitle = remember(item.title) { sanitizeTitle(item.title) }
    val enrichment = rememberTvCardMediaEnrichment(item = item)

    val artworkUrl = enrichment.backdropUrl
        ?: item.backdropUrl?.takeIf { it.isNotBlank() }
        ?: item.posterUrl?.takeIf { it.isNotBlank() }
    val effectiveLogoUrl = enrichment.logoUrl ?: item.logoUrl?.takeIf { it.isNotBlank() }
    val effectiveYear = enrichment.year ?: item.year
    val effectiveRating = remember(enrichment.rating, item.rating) {
        formatImdbScoreValue(enrichment.rating ?: item.rating)
    }
    val effectiveSynopsis = enrichment.synopsis?.takeIf { it.isNotBlank() }
        ?: item.description?.takeIf { it.isNotBlank() }

    val typeLabel = when (item.type) {
        MediaType.MOVIE -> "Movie"
        MediaType.TV_SERIES -> "Series"
        MediaType.ANIME -> "Anime"
        MediaType.LIVE_TV -> "Live TV"
    }

    var isPlayFocused by remember { mutableStateOf(false) }
    var isDetailsFocused by remember { mutableStateOf(false) }
    val isCardActive = isPlayFocused || isDetailsFocused

    val backdropScale by animateFloatAsState(
        targetValue = if (isCardActive && !reduceMotion) 1.035f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.88f, stiffness = 360f),
        label = "tvSearchBestMatchBackdropScale"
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
    val notchTag = remember(item) { deriveDefaultNotchTag(item) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startInset, end = endInset, bottom = 14.dp)
            .height(236.dp)
            .heroMoodGlassSurface(
                shape = cardShape,
                moodColor = moodColor,
                isAmoled = isAmoled,
                hazeState = null,
                borderWidth = if (isCardActive) 1.4.dp else HairlineWidth,
                topLightAlpha = if (isCardActive) 0.14f else 0.09f,
                catchlightAlpha = if (isCardActive) 0.62f else 0.36f
            )
            .testTag("tv_search_best_match_card")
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
                    .fillMaxWidth(0.62f)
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
                                        0.12f to Color(0x28000000),
                                        0.36f to Color(0xB8000000),
                                        0.70f to Color.Black,
                                        1.00f to Color.Black
                                    )
                                    val bottomMask = Brush.verticalGradient(
                                        0.00f to Color.Black,
                                        0.78f to Color.Black,
                                        1.00f to Color(0x70000000)
                                    )
                                    onDrawWithContent {
                                        drawContent()
                                        drawRect(brush = horizontalMask, blendMode = BlendMode.DstIn)
                                        drawRect(brush = bottomMask, blendMode = BlendMode.DstIn)
                                    }
                                }
                        }
                    )
            )
        }

        if (notchTag != null) {
            TvCardTopFlushNotchBadge(
                tag = notchTag,
                focusProgressProvider = { if (isCardActive) 1f else 0f },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 28.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.56f)
                .padding(start = 26.dp, top = 16.dp, bottom = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Best Match",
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
                        .heightIn(min = 24.dp, max = 52.dp)
                        .widthIn(max = 290.dp)
                )
            } else {
                Text(
                    text = cleanTitle,
                    style = AppTypography.titleLarge.copy(
                        fontSize = 28.sp,
                        letterSpacing = (-0.5).sp,
                        color = TextPrimary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = typeLabel,
                    style = AppTypography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.88f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false
                )

                effectiveYear?.let { year ->
                    Text(
                        text = year.toString(),
                        style = AppTypography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                            color = Color.White.copy(alpha = 0.88f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (!effectiveRating.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_imdb_logo_badge),
                            contentDescription = "IMDb",
                            modifier = Modifier
                                .height(13.dp)
                                .aspectRatio(256f / 129f),
                            contentScale = ContentScale.Fit
                        )
                        Text(
                            text = "$effectiveRating/10",
                            style = AppTypography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                                color = TextPrimary,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (!effectiveSynopsis.isNullOrBlank()) {
                Text(
                    text = effectiveSynopsis,
                    style = AppTypography.bodyMedium.copy(
                        lineHeight = 21.sp,
                        color = Color.White.copy(alpha = 0.82f)
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TvHeroGlassPillButton(
                    glassModifier = primaryGlass,
                    reduceMotion = reduceMotion,
                    onClickLabel = "Play $cleanTitle",
                    onClick = onPlay,
                    onLongClick = onLongClick,
                    solid = isDesktop,
                    onFocusChange = { focused ->
                        isPlayFocused = focused
                        if (focused) onFocused("search:best_match:play")
                    },
                    focusKey = "search:best_match:play",
                    focusFallbackKey = "search:best_match",
                    focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                    modifier = Modifier
                        .height(Dimens.buttonHeight)
                        .focusRequester(playFocusRequester)
                        .focusProperties {
                            if (upFocusRequester != null) up = upFocusRequester
                            if (railFocusRequester != null) left = railFocusRequester
                        }
                        .testTag("tv_search_best_match_play")
                ) { contentTint, _ ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.padding(horizontal = 20.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Play,
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Play",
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
                    onLongClick = onLongClick,
                    onFocusChange = { focused ->
                        isDetailsFocused = focused
                        if (focused) onFocused("search:best_match:details")
                    },
                    focusKey = "search:best_match:details",
                    focusFallbackKey = "search:best_match",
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
                        .testTag("tv_search_best_match_details")
                ) { contentTint, _ ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.padding(horizontal = 18.dp)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TvSearchThreeColumnGridRow(
    rowItems: List<MediaItem>,
    rowKey: String,
    lazyItemKey: String,
    startInset: Dp,
    endInset: Dp,
    gridGap: Dp,
    cardWidth: Dp,
    cardHeight: Dp,
    cornerRadius: Dp,
    upFocusRequester: FocusRequester? = null,
    onUpFromTopRow: (() -> Unit)? = null,
    onItemFocus: (MediaItem) -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onItemLongClick: (MediaItem) -> Unit
) {
    val railFocusRequester = LocalTvRailFocusRequester.current
    CompositionLocalProvider(
        LocalTvFocusRowScope provides TvFocusRowScope(
            rowKey = rowKey,
            lazyItemKey = lazyItemKey
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = startInset, end = endInset, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(gridGap),
            verticalAlignment = Alignment.Top
        ) {
            rowItems.forEachIndexed { colIndex, item ->
                key("${colIndex}_${item.id}_${item.provider ?: ""}") {
                    TvHorizontalMediaCard(
                        item = item,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        cornerRadius = cornerRadius,
                        focusedScale = EuthopiarMotionTokens.MediaCardFocusScale,
                        subtleBottomOutline = true,
                        focusKey = "$rowKey:${item.id}_${item.provider ?: ""}",
                        leftFocusRequester = if (colIndex == 0) railFocusRequester else null,
                        upFocusRequester = upFocusRequester,
                        onFocusChange = { focused ->
                            if (focused) onItemFocus(item)
                        },
                        onClick = { onItemClick(item) },
                        onLongClick = { onItemLongClick(item) },
                        modifier = Modifier
                            .then(
                                if (onUpFromTopRow != null) {
                                    Modifier.onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type == KeyEventType.KeyDown &&
                                            keyEvent.key == Key.DirectionUp
                                        ) {
                                            onUpFromTopRow()
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .testTag("tv_search_grid_card_${item.id}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvSearchMessageCard(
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
    lazyItemKey: String,
    primaryTestTag: String = "tv_search_message_primary",
    primaryFocusRequester: FocusRequester = remember { FocusRequester() },
    secondaryLabel: String? = null,
    secondaryIcon: ImageVector? = null,
    onSecondaryClick: (() -> Unit)? = null,
    secondaryTestTag: String = "tv_search_message_secondary",
    tertiaryLabel: String? = null,
    tertiaryIcon: ImageVector? = null,
    onTertiaryClick: (() -> Unit)? = null,
    tertiaryTestTag: String = "tv_search_message_tertiary",
    upFocusRequester: FocusRequester? = null,
    leftFocusRequester: FocusRequester? = null
) {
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
    val secondaryFocusRequester = remember { FocusRequester() }
    val tertiaryFocusRequester = remember { FocusRequester() }
    val hasSecondary = secondaryLabel != null && onSecondaryClick != null
    val hasTertiary = tertiaryLabel != null && onTertiaryClick != null

    CompositionLocalProvider(
        LocalTvFocusRowScope provides TvFocusRowScope(
            rowKey = "search:message:$lazyItemKey",
            lazyItemKey = lazyItemKey
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = startInset, end = endInset, top = 12.dp, bottom = 18.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .heroMoodGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        moodColor = moodColor,
                        isAmoled = isAmoled,
                        hazeState = null
                    )
                    .padding(horizontal = 26.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = title,
                    style = AppTypography.titleMedium.copy(
                        color = TextPrimary,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = AppTypography.bodyMedium.copy(
                        color = TextSecondary
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TvHeroGlassPillButton(
                        glassModifier = primaryGlass,
                        reduceMotion = reduceMotion,
                        onClickLabel = primaryLabel,
                        onClick = onPrimaryClick,
                        focusKey = "search:message:$lazyItemKey:primary",
                        focusFallbackKey = "search:message:action",
                        focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                        modifier = Modifier
                            .height(Dimens.buttonHeight)
                            .focusRequester(primaryFocusRequester)
                            .focusProperties {
                                if (leftFocusRequester != null) left = leftFocusRequester
                                if (upFocusRequester != null) up = upFocusRequester
                                right = if (hasSecondary) secondaryFocusRequester else FocusRequester.Cancel
                            }
                            .testTag(primaryTestTag)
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

                    if (hasSecondary) {
                        TvHeroGlassPillButton(
                            glassModifier = secondaryGlass,
                            reduceMotion = reduceMotion,
                            onClickLabel = secondaryLabel!!,
                            onClick = onSecondaryClick!!,
                            focusKey = "search:message:$lazyItemKey:secondary",
                            focusFallbackKey = "search:message:action",
                            focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                            modifier = Modifier
                                .height(Dimens.buttonHeight)
                                .focusRequester(secondaryFocusRequester)
                                .focusProperties {
                                    left = primaryFocusRequester
                                    if (upFocusRequester != null) up = upFocusRequester
                                    right = if (hasTertiary) tertiaryFocusRequester else FocusRequester.Cancel
                                }
                                .testTag(secondaryTestTag)
                        ) { contentTint, _ ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 18.dp)
                            ) {
                                if (secondaryIcon != null) {
                                    Icon(
                                        imageVector = secondaryIcon,
                                        contentDescription = null,
                                        tint = contentTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = secondaryLabel,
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

                    if (hasTertiary) {
                        TvHeroGlassPillButton(
                            glassModifier = secondaryGlass,
                            reduceMotion = reduceMotion,
                            onClickLabel = tertiaryLabel!!,
                            onClick = onTertiaryClick!!,
                            focusKey = "search:message:$lazyItemKey:tertiary",
                            focusFallbackKey = "search:message:action",
                            focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                            modifier = Modifier
                                .height(Dimens.buttonHeight)
                                .focusRequester(tertiaryFocusRequester)
                                .focusProperties {
                                    left = secondaryFocusRequester
                                    if (upFocusRequester != null) up = upFocusRequester
                                    right = FocusRequester.Cancel
                                }
                                .testTag(tertiaryTestTag)
                        ) { contentTint, _ ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 18.dp)
                            ) {
                                if (tertiaryIcon != null) {
                                    Icon(
                                        imageVector = tertiaryIcon,
                                        contentDescription = null,
                                        tint = contentTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = tertiaryLabel,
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
    }
}

@Composable
internal fun TvSearchGridSkeleton(
    startInset: Dp,
    endInset: Dp,
    gridGap: Dp,
    cardWidth: Dp,
    cardHeight: Dp,
    cornerRadius: Dp
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startInset, end = endInset),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        repeat(2) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(gridGap)
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .width(cardWidth)
                            .height(cardHeight)
                            .clip(RoundedCornerShape(cornerRadius))
                            .background(SkeletonBase)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
internal fun TvSearchFiltersDialog(
    selectedType: MediaType?,
    selectedSort: SearchSortOption,
    selectedYear: String?,
    selectedGenre: String?,
    activeConfigCount: Int,
    liveMatchCount: Int,
    moodColor: Color,
    isAmoled: Boolean,
    reduceMotion: Boolean,
    onSetTypeFilter: (MediaType?) -> Unit,
    onSetSort: (SearchSortOption) -> Unit,
    onSetYearFilter: (String?) -> Unit,
    onSetGenreFilter: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onDismiss: () -> Unit
) {
    val firstOptionFocusRequester = remember { FocusRequester() }
    val resetFocusRequester = remember { FocusRequester() }
    val doneFocusRequester = remember { FocusRequester() }

    val typeOptions = remember(selectedType) {
        listOf(
            null to "All",
            MediaType.MOVIE to "Movies",
            MediaType.TV_SERIES to "Series",
            MediaType.ANIME to "Anime",
            MediaType.LIVE_TV to "Live TV"
        ).map { (type, label) ->
            TvSearchSegmentedOption(
                id = "dialog_type_${label.lowercase()}",
                label = label,
                isSelected = selectedType == type,
                focusKey = "search:dialog:type:${label.lowercase()}",
                testTag = "tv_search_type_${label.lowercase().replace(' ', '_')}",
                onClickLabel = "Filter by $label",
                onClick = { onSetTypeFilter(type) }
            )
        }
    }

    val sortOptions = remember(selectedSort) {
        SearchSortOption.entries.map { opt ->
            TvSearchSegmentedOption(
                id = "dialog_sort_${opt.name.lowercase()}",
                label = opt.displayName,
                isSelected = selectedSort == opt,
                focusKey = "search:dialog:sort:${opt.name.lowercase()}",
                testTag = "tv_search_sort_${opt.name.lowercase()}",
                onClickLabel = "Sort by ${opt.displayName}",
                onClick = { onSetSort(opt) }
            )
        }
    }

    TvModalGlassContainer(
        onDismissRequest = onDismiss,
        maxWidth = 748.dp,
        horizontalMargin = Dimens.TvOverscanPadding,
        verticalMargin = 20.dp,
        contentPadding = PaddingValues(horizontal = 26.dp, vertical = 22.dp),
        shape = RoundedCornerShape(28.dp),
        hazeState = null,
        disableWindowBlur = isAmoled,
        dismissOnBackPress = true,
        dismissOnClickOutside = true,
        initialFocusRequester = firstOptionFocusRequester,
        modifier = Modifier.testTag("tv_search_filters_dialog")
    ) { dismissWithAnim ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Filters & Sort",
                style = AppTypography.titleLarge.copy(
                    fontSize = 22.sp,
                    letterSpacing = (-0.3).sp,
                    color = TextPrimary,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TvSearchSegmentedDockBar(
                    prefixLabel = "Type",
                    options = typeOptions,
                    hazeState = null,
                    moodColor = moodColor,
                    isAmoled = isAmoled,
                    reduceMotion = reduceMotion,
                    focusFallbackKey = "search:dialog:type:all",
                    onOptionFocused = {},
                    firstOptionFocusRequester = firstOptionFocusRequester
                )

                TvSearchSegmentedDockBar(
                    prefixLabel = "Sort",
                    options = sortOptions,
                    hazeState = null,
                    moodColor = moodColor,
                    isAmoled = isAmoled,
                    reduceMotion = reduceMotion,
                    focusFallbackKey = "search:dialog:sort:best_match",
                    onOptionFocused = {}
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Release Era",
                        style = AppTypography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.68f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TV_SEARCH_YEAR_CHIPS.forEach { yearOption ->
                            val isYearSelected = if (yearOption == "Any year") {
                                selectedYear.isNullOrBlank() || selectedYear.equals("Any year", ignoreCase = true)
                            } else {
                                selectedYear == yearOption
                            }
                            val normalizedTag = yearOption.lowercase().replace(' ', '_')
                            TvSearchFilterChip(
                                label = yearOption,
                                isSelected = isYearSelected,
                                reduceMotion = reduceMotion,
                                focusKey = null,
                                testTag = "tv_search_year_$normalizedTag",
                                onFocusChange = {},
                                onClick = { onSetYearFilter(yearOption) }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Genre",
                        style = AppTypography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.68f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TV_SEARCH_GENRE_CHIPS.forEach { genreOption ->
                            val isGenreSelected = if (genreOption == "All genres") {
                                selectedGenre.isNullOrBlank() || selectedGenre.equals("All genres", ignoreCase = true)
                            } else {
                                selectedGenre.equals(genreOption, ignoreCase = true)
                            }
                            val normalizedTag = genreOption.lowercase().replace(' ', '_')
                            TvSearchFilterChip(
                                label = genreOption,
                                isSelected = isGenreSelected,
                                reduceMotion = reduceMotion,
                                focusKey = null,
                                testTag = "tv_search_genre_$normalizedTag",
                                onFocusChange = {},
                                onClick = { onSetGenreFilter(genreOption) }
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HairlineWidth)
                    .background(Color.White.copy(alpha = 0.14f))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TvModalPillButton(
                    text = "Reset All",
                    icon = LucideIcons.Close,
                    isPrimary = false,
                    enabled = activeConfigCount > 0,
                    onClick = onClearFilters,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(resetFocusRequester)
                        .focusProperties {
                            left = FocusRequester.Cancel
                            right = doneFocusRequester
                        }
                        .testTag("tv_search_dialog_reset")
                )

                TvModalPillButton(
                    text = "Done",
                    isPrimary = true,
                    onClick = dismissWithAnim,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(doneFocusRequester)
                        .focusProperties {
                            left = resetFocusRequester
                            right = FocusRequester.Cancel
                        }
                        .testTag("tv_search_dialog_done")
                )
            }
        }
    }
}
