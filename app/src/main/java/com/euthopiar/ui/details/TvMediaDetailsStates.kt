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
internal fun TvMediaDetailsLoadingView(
    title: String?,
    posterUrl: String?,
    logoUrl: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = true
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isAmoled = LocalAmoledMode.current
    val reduceMotion = LocalReduceMotion.current
    val isLowEndDevice = LocalLowEndDevice.current
    val horizontalMargin = TV_DETAILS_HORIZONTAL_MARGIN
    val heroHeight = (configuration.screenHeightDp.dp * 0.77f).coerceIn(396.dp, 456.dp)
    val artworkUrl = posterUrl?.takeIf { it.isNotBlank() }
    val loadingHazeState = remember { HazeState() }
    val isLoadingHazeEnabled = com.euthopiar.ui.navigation.NavChrome.useLiveBlur &&
        !isLowEndDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val effectiveLoadingHazeState = if (isLoadingHazeEnabled) loadingHazeState else null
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
    val pulseAlpha = if (!reduceMotion && isLoading) {
        val pulseTransition = rememberInfiniteTransition(label = "tvDetailsLoadingPulse")
        val animatedAlpha by pulseTransition.animateFloat(
            initialValue = 0.08f,
            targetValue = 0.19f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "tvDetailsLoadingAlpha"
        )
        animatedAlpha
    } else {
        0.12f
    }
    val skeletonTint = Color.White.copy(alpha = pulseAlpha)
    val notchCornerRadius = 24.dp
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
                        .then(
                            if (isLoadingHazeEnabled) Modifier.hazeSource(state = loadingHazeState)
                            else Modifier
                        )
                ) {
                    if (artworkUrl != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(artworkUrl)
                                .size(1280, 720)
                                .precision(Precision.INEXACT)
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
                        .height(46.dp)
                        .tvCategoryDockGlassSurface(
                            shape = notchShape,
                            hazeState = effectiveLoadingHazeState,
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
                                .precision(Precision.INEXACT)
                                .bitmapConfig(Bitmap.Config.ARGB_8888)
                                .transformations(TrimTransparentTransformation.Default)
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
                    .padding(
                        start = horizontalMargin,
                        end = horizontalMargin,
                        top = 8.dp,
                        bottom = Dimens.TvOverscanPadding
                    ),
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
    val isLowEndDevice = LocalLowEndDevice.current
    val isErrorHazeEnabled = com.euthopiar.ui.navigation.NavChrome.useLiveBlur &&
        !isLowEndDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val effectiveErrorHazeState = if (isErrorHazeEnabled) heroHazeState else null
    val heroMoodColor = rememberHeroMoodGlassColor(label = "tv-details-error")
    val reduceMotion = LocalReduceMotion.current
    val retryFocusRequester = remember { FocusRequester() }
    val primaryGlass = rememberHeroFrostedGlassModifier(
        heroHazeState = effectiveErrorHazeState,
        shape = ShapeFull,
        heroMoodColor = heroMoodColor,
        isPrimaryGlass = true
    )
    val secondaryGlass = rememberHeroFrostedGlassModifier(
        heroHazeState = effectiveErrorHazeState,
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
        for (frame in 0 until 6) {
            withFrameNanos { }
            if (runCatching { retryFocusRequester.requestFocus(); true }.getOrDefault(false)) break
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
                .then(if (isErrorHazeEnabled) Modifier.hazeSource(state = heroHazeState) else Modifier)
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
                .padding(Dimens.TvOverscanPadding)
                .widthIn(max = 580.dp)
                .heroMoodGlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    moodColor = heroMoodColor,
                    isAmoled = isAmoled,
                    hazeState = effectiveErrorHazeState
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
                            imageVector = LucideIcons.Refresh,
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
                            imageVector = LucideIcons.ArrowBack,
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

