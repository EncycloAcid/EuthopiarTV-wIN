package com.euthopiar.ui.longpress

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.bitmapConfig
import coil3.request.crossfade
import coil3.request.transformations
import com.euthopiar.R
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.ui.components.AppAsyncImage
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.formatImdbScoreValue
import com.euthopiar.ui.components.rememberTvCardMediaEnrichment
import com.euthopiar.ui.components.rememberTvGlassFocusColors
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.library.sanitizeTitle
import com.euthopiar.ui.theme.Accent
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.util.TrimTransparentTransformation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * TV Obsidian Cinema quick-actions overlay triggered by D-pad long-press or Menu key:
 * features a seamless 16:9 atmospheric backdrop melt, ClearLogo wordmark, frosted metadata
 * pills, crisp 2-line editorial synopsis, and two-tier horizontal CircleShape glass-to-white pills
 * using the unified TV focus mechanism.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvMediaQuickActionsDialog(
    item: SheetItem,
    actions: SheetActions,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current
    val hazeState = LocalLongPressHazeState.current
    val cleanTitle = remember(item.title) { sanitizeTitle(item.title) }
    val primaryFocusRequester = remember { FocusRequester() }

    val mediaItem = remember(item) {
        MediaItem(
            id = item.id,
            title = item.title,
            url = "",
            posterUrl = item.posterUrl,
            backdropUrl = item.backdropUrl,
            type = item.type,
            year = item.year,
            rating = item.rating,
            description = item.synopsis
        )
    }
    val enrichment = rememberTvCardMediaEnrichment(item = mediaItem)
    val backdropUrl = enrichment.backdropUrl ?: item.backdropUrl ?: item.posterUrl
    val logoUrl = enrichment.logoUrl
    val effectiveYear = enrichment.year ?: item.year
    val effectiveRating = remember(enrichment.rating, item.rating) {
        formatImdbScoreValue(enrichment.rating ?: item.rating)
    }

    val progressFraction = (item.progressPercent / 100f).coerceIn(0f, 1f)
    val hasResume = item.progressPercent > 0
    val synopsisText = remember(enrichment.synopsis, item.synopsis) {
        enrichment.synopsis?.takeIf { it.isNotBlank() } ?: item.synopsis?.trim().orEmpty()
    }
    val hasCwActions = actions.onRemoveContinueWatching != null || actions.onClearContinueWatching != null
    var isDismissArmed by remember { mutableStateOf(false) }
    var sawBackOrEscapeDown by remember { mutableStateOf(false) }

    val enterProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        launch {
            withFrameNanos { }
            withFrameNanos { }
            runCatching { primaryFocusRequester.requestFocus() }
        }
        launch {
            delay(180L)
            isDismissArmed = true
        }
        if (!reduceMotion) {
            enterProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f)
            )
        }
    }

    Dialog(
        onDismissRequest = { if (isDismissArmed) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        ApplyDialogWindowBlur(enabled = hazeState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        BackHandler(enabled = isDismissArmed) {
            onDismiss()
        }
        CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
        val isAmoled = LocalAmoledMode.current
        val heroMoodColor = rememberHeroMoodGlassColor(label = "tvQuickActionsMood")
        val useWindowBlur = hazeState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

        val cardSurfacePalette = GlassDefaults.resolveHeroMoodSurfacePalette(
            moodColor = heroMoodColor,
            isAmoled = isAmoled,
            solidAlpha = if (isAmoled) 0.94f else 0.92f
        )
        val deckSurfaceColor = cardSurfacePalette.solidSurfaceColor
        val cardShape = RoundedCornerShape(26.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val anim = enterProgress.value
                    drawRect(Color.Black.copy(alpha = 0.72f * anim))
                }
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Back || event.key == Key.Escape) {
                        if (event.type == KeyEventType.KeyDown) {
                            sawBackOrEscapeDown = true
                        } else if (event.type == KeyEventType.KeyUp) {
                            if (sawBackOrEscapeDown || isDismissArmed) {
                                sawBackOrEscapeDown = false
                                onDismiss()
                            }
                        }
                        true
                    } else {
                        false
                    }
                }
                .pointerInput(onDismiss) {
                    detectTapGestures { onDismiss() }
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 560.dp, max = 660.dp)
                    .fillMaxWidth(0.64f)
                    .graphicsLayer {
                        val anim = enterProgress.value
                        val s = 0.94f + 0.06f * anim
                        scaleX = s
                        scaleY = s
                        alpha = anim
                        shadowElevation = 24.dp.toPx() * anim
                        ambientShadowColor = Color.Black
                        spotShadowColor = Color.Black
                        shape = cardShape
                        clip = true
                    }
                    .pointerInput(Unit) {
                        detectTapGestures {}
                    }
                    .heroMoodGlassSurface(
                        shape = cardShape,
                        moodColor = heroMoodColor,
                        isAmoled = isAmoled,
                        hazeState = hazeState,
                        blurRadius = 26.dp,
                        borderWidth = 0.75.dp,
                        topLightAlpha = 0.11f,
                        catchlightAlpha = 0.40f,
                        solidAlpha = if (isAmoled) 0.92f else 0.88f,
                        useWindowBlurTranslucentFill = useWindowBlur
                    )
            ) {
                // 1. Seamless 16:9 Cinema Backdrop Melt + ClearLogo + Frosted Metadata Strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    AppAsyncImage(
                        model = backdropUrl,
                        contentDescription = cleanTitle,
                        titleForFallback = cleanTitle,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Seamless multi-stop atmospheric dissolve into Hero-mood Obsidian Glass lower deck
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.00f to Color(0x14080A10),
                                    0.36f to deckSurfaceColor.copy(alpha = 0.30f),
                                    0.72f to deckSurfaceColor.copy(alpha = 0.86f),
                                    1.00f to deckSurfaceColor
                                )
                            )
                            .background(
                                Brush.horizontalGradient(
                                    0.00f to deckSurfaceColor.copy(alpha = 0.72f),
                                    0.58f to deckSurfaceColor.copy(alpha = 0.24f),
                                    1.00f to Color.Transparent
                                )
                            )
                    )

                    if (hasResume) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 16.dp, end = 20.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.56f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${item.progressPercent}% watched",
                                fontFamily = AppFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                style = TextStyle(
                                    fontFeatureSettings = "tnum",
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }
                    }

                    // Bottom-left ClearLogo / display title + refined editorial metadata pills
                    var isLogoError by remember(logoUrl) { mutableStateOf(false) }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        if (!logoUrl.isNullOrBlank() && !isLogoError) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(logoUrl)
                                    .size(480, 140)
                                    .bitmapConfig(Bitmap.Config.ARGB_8888)
                                    .crossfade(true)
                                    .transformations(TrimTransparentTransformation.Default)
                                    .build(),
                                contentDescription = cleanTitle,
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.BottomStart,
                                onError = { isLogoError = true },
                                modifier = Modifier
                                    .heightIn(min = 26.dp, max = 50.dp)
                                    .widthIn(max = 280.dp)
                            )
                        } else {
                            Text(
                                text = cleanTitle.uppercase(),
                                fontFamily = AppFontFamily,
                                fontSize = 22.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.01.em,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val metaLabel = remember(effectiveYear, item.type, item.runtimeMinutes) {
                                buildString {
                                    if (effectiveYear != null && effectiveYear > 0) {
                                        append(effectiveYear)
                                        append("  •  ")
                                    }
                                    append(
                                        when (item.type) {
                                            MediaType.TV_SERIES -> "Series"
                                            MediaType.ANIME -> "Anime"
                                            MediaType.LIVE_TV -> "Live TV"
                                            else -> "Movie"
                                        }
                                    )
                                    val mins = item.runtimeMinutes
                                    if (mins != null && mins > 0) {
                                        append("  •  ")
                                        append("${mins}m left")
                                    }
                                }
                            }
                            Text(
                                text = metaLabel,
                                fontFamily = AppFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.86f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    fontFeatureSettings = "tnum",
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )

                            item.certificate?.takeIf { it.isNotBlank() }?.let { cert ->
                                TvMetaGlassPill(text = cert)
                            }
                            if (item.isHd) {
                                TvMetaGlassPill(text = "HD")
                            }

                            if (!effectiveRating.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .border(0.5.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_imdb_logo_badge),
                                        contentDescription = "IMDb",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .height(12.dp)
                                            .aspectRatio(256f / 129f)
                                    )
                                    Text(
                                        text = "$effectiveRating/10",
                                        fontFamily = AppFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        style = TextStyle(
                                            fontFeatureSettings = "tnum",
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Editorial Context + Resume Progress + Two-Tier CircleShape Glass-to-White Deck
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 22.dp)
                        .focusRestorer()
                        .focusGroup(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (synopsisText.isNotEmpty()) {
                        Text(
                            text = synopsisText,
                            fontFamily = AppFontFamily,
                            fontSize = 14.5.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.White.copy(alpha = 0.80f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                        )
                    }

                    if (hasResume && progressFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFraction)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(Accent)
                            )
                        }
                    }

                    // Primary Cinema Action Pills Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TvQuickGlassPill(
                            label = if (hasResume) "Resume" else "Play",
                            icon = LucideIcons.Play,
                            isPrimaryGlass = true,
                            modifier = Modifier
                                .weight(1.15f)
                                .focusRequester(primaryFocusRequester),
                            onClick = {
                                onDismiss()
                                if (hasResume) actions.onResume() else actions.onPlay()
                            }
                        )

                        TvQuickGlassPill(
                            label = "Details",
                            icon = Icons.Outlined.Info,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onDismiss()
                                actions.onOpenDetails()
                            }
                        )

                        TvQuickGlassPill(
                            label = if (item.inWatchlist) "Saved" else "My List",
                            icon = if (item.inWatchlist) Icons.Outlined.Check else Icons.Outlined.Add,
                            isActiveTint = item.inWatchlist,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                actions.onToggleWatchlist()
                                onDismiss()
                            }
                        )

                        actions.onAddToPlaylist?.let { addToPlaylist ->
                            TvQuickGlassPill(
                                label = "Playlist",
                                icon = Icons.AutoMirrored.Outlined.PlaylistAdd,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onDismiss()
                                    addToPlaylist()
                                }
                            )
                        }
                    }

                    // Secondary Continue Watching Management Strip
                    if (hasCwActions) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        0.00f to Color.Transparent,
                                        0.20f to Color.White.copy(alpha = 0.14f),
                                        0.80f to Color.White.copy(alpha = 0.14f),
                                        1.00f to Color.Transparent
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            actions.onRemoveContinueWatching?.let { removeCw ->
                                TvQuickGlassPill(
                                    label = "Remove",
                                    icon = Icons.Outlined.DeleteOutline,
                                    isDestructive = true,
                                    pillHeight = 40.dp,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        removeCw()
                                    }
                                )
                            }

                            actions.onClearContinueWatching?.let { clearAllCw ->
                                TvQuickGlassPill(
                                    label = "Clear All",
                                    icon = Icons.Outlined.DeleteSweep,
                                    isDestructive = true,
                                    pillHeight = 40.dp,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        clearAllCw()
                                    }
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

@Composable
private fun TvMetaGlassPill(text: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(0.5.dp, Color.White.copy(alpha = 0.20f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = AppFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 1,
            softWrap = false,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
        )
    }
}

@Composable
private fun TvQuickGlassPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pillHeight: Dp = 46.dp,
    isPrimaryGlass: Boolean = false,
    isActiveTint: Boolean = false,
    isDestructive: Boolean = false
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }

    val glassColors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        isPrimary = isPrimaryGlass,
        unfocusedContainer = if (isDestructive) {
            Color.White.copy(alpha = 0.06f)
        } else {
            Color.White.copy(alpha = 0.08f)
        },
        primaryUnfocusedContainer = Color.White.copy(alpha = 0.20f),
        focusedContainer = Color.White,
        focusedContentColor = if (isDestructive) Color(0xFFB91C1C) else Color(0xFF0B0B0F),
        unfocusedContentColor = if (isDestructive) {
            Color.White.copy(alpha = 0.84f)
        } else {
            TextPrimary
        },
        unfocusedBorderAlpha = when {
            isPrimaryGlass -> 0.30f
            isDestructive -> 0.14f
            else -> 0.18f
        },
        reduceMotion = reduceMotion
    )

    val iconTint = when {
        isFocused -> glassColors.contentColor
        isActiveTint -> lerp(glassColors.contentColor, Accent, 0.85f)
        isDestructive -> Color(0xFFFCA5A5)
        else -> glassColors.contentColor
    }

    Box(
        modifier = modifier
            .height(pillHeight)
            .zIndex(if (isFocused) 2f else 0f)
            .tvClickable(
                shape = CircleShape,
                focusedScale = 1.06f,
                pressScale = 0.965f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 6.dp,
                onFocusChange = { isFocused = it },
                onClickLabel = label,
                onClick = onClick
            )
            .clip(CircleShape)
            .background(glassColors.containerColor)
            .border(0.6.dp, glassColors.borderColor, CircleShape)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(if (pillHeight <= 42.dp) 16.dp else 18.dp)
            )
            Text(
                text = label,
                fontFamily = AppFontFamily,
                fontSize = 13.5.sp,
                fontWeight = if (isFocused || isPrimaryGlass) FontWeight.Bold else FontWeight.SemiBold,
                color = glassColors.contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
            )
        }
    }
}
