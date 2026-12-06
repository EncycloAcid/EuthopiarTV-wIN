package com.euthopiar.ui.longpress

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.euthopiar.ui.components.TvModalGlassContainer
import com.euthopiar.ui.components.formatImdbScoreValue
import com.euthopiar.ui.components.rememberTvCardMediaEnrichment
import com.euthopiar.ui.components.rememberTvGlassFocusColors
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.library.sanitizeTitle
import com.euthopiar.ui.theme.Accent
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.Error
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.util.TrimTransparentTransformation

/**
 * TV Obsidian Cinema quick-actions overlay triggered by D-pad long-press or Menu key.
 * Built on [TvModalGlassContainer] for unified window-blur gating, KeyDown-armed Back dismissal,
 * parent route focus restoration, 48dp CircleShape action pills, and >=16sp TV legibility.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvMediaQuickActionsDialog(
    item: SheetItem,
    actions: SheetActions,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isAmoled = LocalAmoledMode.current
    val cleanTitle = remember(item.title) { sanitizeTitle(item.title) }
    val primaryFocusRequester = remember { FocusRequester() }
    val detailsFocusRequester = remember { FocusRequester() }
    val watchlistFocusRequester = remember { FocusRequester() }
    val playlistFocusRequester = remember { FocusRequester() }
    val removeFocusRequester = remember { FocusRequester() }
    val clearAllFocusRequester = remember { FocusRequester() }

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
    val hasPlaylistAction = actions.onAddToPlaylist != null
    val hasRemoveCw = actions.onRemoveContinueWatching != null
    val hasClearCw = actions.onClearContinueWatching != null
    val hasCwActions = hasRemoveCw || hasClearCw

    val heroMoodColor = rememberHeroMoodGlassColor(label = "tvQuickActionsMood")
    val cardSurfacePalette = GlassDefaults.resolveHeroMoodSurfacePalette(
        moodColor = heroMoodColor,
        isAmoled = isAmoled,
        solidAlpha = if (isAmoled) 0.94f else 0.92f
    )
    val deckSurfaceColor = cardSurfacePalette.solidSurfaceColor
    val cardShape = RoundedCornerShape(26.dp)

    TvModalGlassContainer(
        onDismissRequest = onDismiss,
        maxWidth = 680.dp,
        horizontalMargin = 24.dp,
        verticalMargin = 16.dp,
        contentPadding = PaddingValues(0.dp),
        shape = cardShape,
        hazeState = null,
        disableWindowBlur = false,
        dismissOnBackPress = true,
        dismissOnClickOutside = true,
        initialFocusRequester = primaryFocusRequester,
        modifier = Modifier.widthIn(min = 560.dp)
    ) { _ ->
        Column(modifier = Modifier.fillMaxWidth()) {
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
                            .border(HairlineWidth, Color.White.copy(alpha = 0.24f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${item.progressPercent}% watched",
                            style = AppTypography.badge.copy(
                                color = TextPrimary,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            )
                        )
                    }
                }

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
                            text = cleanTitle,
                            style = AppTypography.titleLarge.copy(
                                color = TextPrimary,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val typeLabel = when (item.type) {
                            MediaType.TV_SERIES -> "Series"
                            MediaType.ANIME -> "Anime"
                            MediaType.LIVE_TV -> "Live TV"
                            else -> "Movie"
                        }
                        if (effectiveYear != null && effectiveYear > 0) {
                            Text(
                                text = effectiveYear.toString(),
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
                        Text(
                            text = typeLabel,
                            style = AppTypography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.86f),
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        val mins = item.runtimeMinutes
                        if (mins != null && mins > 0) {
                            Text(
                                text = "${mins}m left",
                                style = AppTypography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                    color = Color.White.copy(alpha = 0.80f),
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }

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
                                    .border(HairlineWidth, Color.White.copy(alpha = 0.18f), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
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
                                    style = AppTypography.badge.copy(
                                        color = TextPrimary,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 2. Editorial Context + Resume Progress + Two-Tier 48dp CircleShape Glass-to-White Deck
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 6.dp, bottom = 22.dp)
                    .focusRestorer()
                    .focusGroup(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (synopsisText.isNotEmpty()) {
                    Text(
                        text = synopsisText,
                        style = AppTypography.bodyMedium.copy(
                            color = Color.White.copy(alpha = 0.82f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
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

                val firstCwTarget = when {
                    hasRemoveCw -> removeFocusRequester
                    hasClearCw -> clearAllFocusRequester
                    else -> null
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
                            .weight(1.1f)
                            .focusRequester(primaryFocusRequester)
                            .focusProperties {
                                left = FocusRequester.Cancel
                                right = detailsFocusRequester
                                up = FocusRequester.Cancel
                                down = firstCwTarget ?: FocusRequester.Cancel
                            },
                        onClick = {
                            onDismiss()
                            if (hasResume) actions.onResume() else actions.onPlay()
                        }
                    )

                    TvQuickGlassPill(
                        label = "Details",
                        icon = LucideIcons.Info,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(detailsFocusRequester)
                            .focusProperties {
                                left = primaryFocusRequester
                                right = watchlistFocusRequester
                                up = FocusRequester.Cancel
                                down = firstCwTarget ?: FocusRequester.Cancel
                            },
                        onClick = {
                            onDismiss()
                            actions.onOpenDetails()
                        }
                    )

                    TvQuickGlassPill(
                        label = if (item.inWatchlist) "Saved" else "My List",
                        icon = if (item.inWatchlist) LucideIcons.Check else LucideIcons.Add,
                        isActiveTint = item.inWatchlist,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(watchlistFocusRequester)
                            .focusProperties {
                                left = detailsFocusRequester
                                right = if (hasPlaylistAction) playlistFocusRequester else FocusRequester.Cancel
                                up = FocusRequester.Cancel
                                down = (if (hasClearCw) clearAllFocusRequester else firstCwTarget) ?: FocusRequester.Cancel
                            }
                            .semantics {
                                contentDescription = if (item.inWatchlist) {
                                    "Saved in Watchlist"
                                } else {
                                    "Add to Watchlist"
                                }
                            },
                        onClick = {
                            actions.onToggleWatchlist()
                            onDismiss()
                        }
                    )

                    actions.onAddToPlaylist?.let { addToPlaylist ->
                        TvQuickGlassPill(
                            label = "Playlist",
                            icon = LucideIcons.PlaylistAdd,
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(playlistFocusRequester)
                                .focusProperties {
                                    left = watchlistFocusRequester
                                    right = FocusRequester.Cancel
                                    up = FocusRequester.Cancel
                                    down = (if (hasClearCw) clearAllFocusRequester else firstCwTarget) ?: FocusRequester.Cancel
                                }
                                .semantics {
                                    contentDescription = "Add to Playlist"
                                },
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
                            .height(HairlineWidth)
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
                                icon = LucideIcons.Delete,
                                isDestructive = true,
                                pillHeight = Dimens.buttonHeight,
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(removeFocusRequester)
                                    .focusProperties {
                                        left = FocusRequester.Cancel
                                        right = if (hasClearCw) clearAllFocusRequester else FocusRequester.Cancel
                                        up = primaryFocusRequester
                                        down = FocusRequester.Cancel
                                    },
                                onClick = {
                                    onDismiss()
                                    removeCw()
                                }
                            )
                        }

                        actions.onClearContinueWatching?.let { clearAllCw ->
                            TvQuickGlassPill(
                                label = "Clear All",
                                icon = LucideIcons.Delete,
                                isDestructive = true,
                                pillHeight = Dimens.buttonHeight,
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(clearAllFocusRequester)
                                    .focusProperties {
                                        left = if (hasRemoveCw) removeFocusRequester else FocusRequester.Cancel
                                        right = FocusRequester.Cancel
                                        up = if (hasPlaylistAction) playlistFocusRequester else watchlistFocusRequester
                                        down = FocusRequester.Cancel
                                    },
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

@Composable
private fun TvMetaGlassPill(text: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(HairlineWidth, Color.White.copy(alpha = 0.20f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = AppTypography.badge.copy(
                color = Color.White.copy(alpha = 0.92f),
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TvQuickGlassPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pillHeight: Dp = Dimens.buttonHeight,
    isPrimaryGlass: Boolean = false,
    isActiveTint: Boolean = false,
    isDestructive: Boolean = false
) {
    val reduceMotion = LocalReduceMotion.current
    var isFocused by remember { mutableStateOf(false) }

    val destructiveFocusedContainer = remember { lerp(Color.White, Error, 0.12f) }
    val destructiveFocusedContent = remember { Color(0xFF991B1B) }

    val glassColors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        isPrimary = isPrimaryGlass,
        unfocusedContainer = if (isDestructive) {
            Color.White.copy(alpha = 0.06f)
        } else {
            Color.White.copy(alpha = 0.08f)
        },
        primaryUnfocusedContainer = Color.White.copy(alpha = 0.22f),
        focusedContainer = if (isDestructive) destructiveFocusedContainer else Color.White,
        focusedContentColor = if (isDestructive) destructiveFocusedContent else EuthopiarGlassTokens.TextDark,
        unfocusedContentColor = if (isDestructive) {
            Color.White.copy(alpha = 0.84f)
        } else {
            TextPrimary
        },
        unfocusedBorderAlpha = when {
            isPrimaryGlass -> 0.28f
            isDestructive -> 0.14f
            else -> 0.18f
        },
        reduceMotion = reduceMotion
    )

    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val active = isFocused || (isDesktop && hovered)
    val buttonShape = if (isDesktop) com.euthopiar.ui.theme.LauncherStyle.ControlShape else CircleShape
    val desktopContainer = when {
        isPrimaryGlass -> if (active) com.euthopiar.ui.theme.LauncherStyle.PrimaryFillHover else com.euthopiar.ui.theme.LauncherStyle.PrimaryFill
        isDestructive -> if (active) Color(0xFF3A1616) else Color(0xFF231212)
        active -> com.euthopiar.ui.theme.LauncherStyle.SurfaceHover
        else -> com.euthopiar.ui.theme.LauncherStyle.SurfaceElevated
    }
    val desktopContent = when {
        isPrimaryGlass -> com.euthopiar.ui.theme.LauncherStyle.PrimaryInk
        isDestructive -> Color(0xFFFCA5A5)
        else -> Color.White
    }
    val desktopBorder = when {
        isPrimaryGlass -> Color.Transparent
        isDestructive -> if (active) Color(0xFFEF4444).copy(alpha = 0.55f) else Color(0xFFEF4444).copy(alpha = 0.28f)
        active -> com.euthopiar.ui.theme.LauncherStyle.BorderActive
        else -> com.euthopiar.ui.theme.LauncherStyle.BorderControl
    }

    val borderColor = if (isDestructive && isFocused) {
        Error.copy(alpha = 0.40f)
    } else {
        glassColors.borderColor
    }

    val iconTint = when {
        isDesktop -> desktopContent
        isFocused -> glassColors.contentColor
        isActiveTint -> lerp(glassColors.contentColor, Accent, 0.85f)
        isDestructive -> Color(0xFFFCA5A5)
        else -> glassColors.contentColor
    }

    Box(
        modifier = modifier
            .height(if (isDesktop) 42.dp else pillHeight)
            .zIndex(if (active) 2f else 0f)
            .then(if (isDesktop) Modifier.hoverable(interaction) else Modifier)
            .tvClickable(
                shape = buttonShape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClickLabel = label,
                onClick = onClick
            )
            .clip(buttonShape)
            .background(if (isDesktop) desktopContainer else glassColors.containerColor)
            .border(if (isDesktop) 1.dp else HairlineWidth, if (isDesktop) desktopBorder else borderColor, buttonShape)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = AppTypography.labelLarge.copy(
                    fontSize = if (isDesktop) 13.sp else 16.sp,
                    lineHeight = if (isDesktop) 18.sp else 20.sp,
                    fontWeight = if (isFocused || isPrimaryGlass) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isDesktop) desktopContent else glassColors.contentColor,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
