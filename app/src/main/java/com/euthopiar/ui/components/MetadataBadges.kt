package com.euthopiar.ui.components

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.euthopiar.core.model.MediaType
import com.euthopiar.core.model.ReleaseStatus
import com.euthopiar.download.DownloadState
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Background
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.ImdbGold
import com.euthopiar.ui.theme.LocalLowEndDevice
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.Outline
import com.euthopiar.ui.theme.RottenTomatoesFresh
import com.euthopiar.ui.theme.RottenTomatoesRotten
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.ShapeS
import com.euthopiar.ui.theme.Success
import com.euthopiar.ui.theme.SurfaceHigh
import com.euthopiar.ui.theme.SurfaceLow
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.TextTertiary
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import java.util.Locale

/**
 * Calm, token-driven badge for metadata tags across Euthopiar.
 * Follows the design system rule: ShapeS, SurfaceHigh background, and AppTypography.badge in TextSecondary.
 */
@Composable
fun FrostedBadge(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = TextSecondary,
    textColor: Color = TextSecondary,
    backgroundColor: Color = SurfaceHigh,
    borderColor: Color = Color.Transparent
) {
    Box(
        modifier = modifier
            .clip(ShapeS)
            .background(backgroundColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(HairlineWidth, borderColor, ShapeS)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = Dimens.spacing8, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacing4)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null, // decorative - badge text conveys meaning
                    tint = iconTint,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = text,
                style = AppTypography.badge,
                color = textColor
            )
        }
    }
}

/**
 * Calm Media Type Badge (e.g. "MOVIE", "SERIES", "ANIME").
 */
@Composable
fun MediaTypeBadge(
    type: MediaType,
    modifier: Modifier = Modifier,
    isTvSerial: Boolean = false
) {
    val activePreset = com.euthopiar.core.util.TmdbBridge.activeRegionPreset
    val label = when (type) {
        MediaType.MOVIE -> "MOVIE"
        MediaType.TV_SERIES -> {
            if (activePreset.isIndianRegion) {
                if (isTvSerial) "TV SERIAL" else "WEB SERIES"
            } else {
                "SERIES"
            }
        }
        MediaType.ANIME -> "ANIME"
        MediaType.LIVE_TV -> "LIVE"
        else -> type.name.replace("_", " ")
    }
    FrostedBadge(
        text = label,
        modifier = modifier
    )
}

/**
 * Calm Star Rating Badge using standard text and TextSecondary icon.
 */
@Composable
fun RatingBadge(
    rating: String,
    modifier: Modifier = Modifier
) {
    val cleanRating = rating.take(3)
    FrostedBadge(
        text = cleanRating,
        icon = LucideIcons.Star,
        iconTint = TextSecondary,
        modifier = modifier
    )
}

/**
 * Quality Badge (e.g. "4K", "HD", "HDR").
 * Strictly text-only, ShapeS, SurfaceHigh, TextSecondary.
 */
@Composable
fun QualityBadge(
    quality: String,
    modifier: Modifier = Modifier
) {
    FrostedBadge(
        text = quality,
        modifier = modifier
    )
}

/**
 * Status Badge for Downloads (Ready / Downloading / Queued / Paused / Failed).
 * Always presents an icon + text, never colour alone.
 */
@Composable
fun StatusBadge(
    state: DownloadState,
    modifier: Modifier = Modifier
) {
    val isActive = state == DownloadState.DOWNLOADING
    val reduceMotion = LocalReduceMotion.current
    val activeAlpha = if (isActive && !reduceMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "download_status_pulse")
        val animatedAlpha by infiniteTransition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "download_status_alpha"
        )
        animatedAlpha
    } else {
        1.0f
    }

    val (label, icon) = when (state) {
        DownloadState.COMPLETED -> Pair("Ready", LucideIcons.Check)
        DownloadState.DOWNLOADING -> Pair("Downloading", LucideIcons.Download)
        DownloadState.QUEUED -> Pair("Queued", LucideIcons.Schedule)
        DownloadState.PAUSED -> Pair("Paused", LucideIcons.Pause)
        DownloadState.FAILED -> Pair("Failed", LucideIcons.Close)
    }
    FrostedBadge(
        text = label,
        icon = icon,
        iconTint = if (isActive) TextPrimary.copy(alpha = activeAlpha) else TextSecondary,
        textColor = if (isActive) TextPrimary else TextSecondary,
        modifier = modifier
    )
}

/**
 * Generic Status Badge with icon + text.
 */
@Composable
fun StatusBadge(
    label: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    FrostedBadge(
        text = label,
        icon = icon,
        iconTint = TextSecondary,
        textColor = TextSecondary,
        modifier = modifier
    )
}

/**
 * Content Rating Badge (e.g. "TV-MA", "PG-13", "18+").
 */
@Composable
fun ContentRatingBadge(
    contentRating: String,
    modifier: Modifier = Modifier
) {
    FrostedBadge(
        text = contentRating,
        modifier = modifier
    )
}

/**
 * Year Pill with token typography.
 */
@Composable
fun YearBadge(
    year: Int,
    modifier: Modifier = Modifier
) {
    Text(
        text = "$year",
        style = AppTypography.badge,
        color = TextSecondary,
        modifier = modifier
    )
}

/**
 * Below-card metadata line using tokens.
 */
@Composable
fun MediaCardMetadataLine(
    year: Int?,
    rating: String?,
    type: MediaType? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacing4),
        modifier = modifier.padding(top = Dimens.spacing4)
    ) {
        year?.let { y ->
            YearBadge(year = y)
        }

        if (year != null && rating != null) {
            Box(
                modifier = Modifier
                    .size(3.dp)
                    .clip(ShapeFull)
                    .background(TextTertiary)
            )
        }

        rating?.let { r ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = LucideIcons.Star,
                    contentDescription = "Rating",
                    tint = TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = r.take(3),
                    style = AppTypography.badge,
                    color = TextSecondary
                )
            }
        }

        if (type != null) {
            if (year != null || rating != null) {
                Box(
                    modifier = Modifier
                        .size(3.dp)
                        .clip(ShapeFull)
                        .background(TextTertiary)
                )
            }
            Text(
                text = if (type == MediaType.TV_SERIES) "Series" else "Movie",
                style = AppTypography.badge,
                color = TextTertiary
            )
        }
    }
}

/**
 * High-contrast, compact IMDb rating badge pill.
 */
@Composable
fun ImdbRatingPill(
    rating: String,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacing4),
        modifier = modifier
            .defaultMinSize(minHeight = Dimens.spacing24)
            .clip(ShapeFull)
            .background(SurfaceLow)
            .border(HairlineWidth, Outline, ShapeFull)
            .padding(horizontal = Dimens.spacing8, vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(ShapeS)
                .background(ImdbGold)
                .padding(horizontal = Dimens.spacing4),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "IMDb",
                style = AppTypography.badge.copy(fontWeight = FontWeight.Bold),
                color = Background
            )
        }
        Text(
            text = rating.take(3),
            style = AppTypography.badge.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
    }
}

/**
 * Compact Rotten Tomatoes score badge pill with custom painted tomato icon.
 */
@Composable
fun RottenTomatoesRatingPill(
    rating: String,
    modifier: Modifier = Modifier
) {
    val cleanScore = rating.replace("%", "").trim()
    val scoreInt = cleanScore.toIntOrNull() ?: 0
    val isFresh = scoreInt >= 60

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacing4),
        modifier = modifier
            .defaultMinSize(minHeight = Dimens.spacing24)
            .clip(ShapeFull)
            .background(SurfaceLow)
            .border(HairlineWidth, Outline, ShapeFull)
            .padding(horizontal = Dimens.spacing8, vertical = 2.dp)
    ) {
        Canvas(
            modifier = Modifier.size(Dimens.spacing12)
        ) {
            val tomatoColor = if (isFresh) RottenTomatoesFresh else RottenTomatoesRotten
            drawCircle(
                color = tomatoColor,
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.5f, size.height * 0.56f)
            )
            drawCircle(
                color = Success,
                radius = size.width * 0.16f,
                center = Offset(size.width * 0.5f, size.height * 0.18f)
            )
        }
        Text(
            text = "$cleanScore%",
            style = AppTypography.badge.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
    }
}

/**
 * Helper to format release dates into short uppercase format (e.g. "OCT 31").
 */
fun formatShortReleaseDate(rawDate: String?): String {
    if (rawDate.isNullOrBlank()) return "SOON"
    val clean = rawDate.trim()
    return try {
        val parsed = java.time.LocalDate.parse(clean)
        val month = parsed.month.name.take(3)
        val day = parsed.dayOfMonth
        "$month $day"
    } catch (_: Exception) {
        val parts = clean.split("-")
        if (parts.size >= 3) {
            val mNum = parts[1].toIntOrNull() ?: 1
            val day = parts[2].toIntOrNull() ?: 1
            val months = arrayOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
            val mStr = months.getOrElse(mNum - 1) { "SOON" }
            "$mStr $day"
        } else {
            clean.uppercase(Locale.ROOT)
        }
    }
}

/**
 * Neutral frosted-glass release status pill ("IN CINEMAS" or "UPCOMING").
 * Uses calm monochrome iconography and 14sp tabular badge typography.
 */
@Composable
fun ReleaseStatusBadge(
    status: ReleaseStatus?,
    modifier: Modifier = Modifier,
    releaseDate: String? = null,
    posterUrl: String? = null,
    itemId: String? = null,
    hazeState: HazeState? = null
) {
    if (status != ReleaseStatus.IN_CINEMAS && status != ReleaseStatus.UPCOMING) return

    val isCinemas = status == ReleaseStatus.IN_CINEMAS
    val pillShape = CircleShape
    val fallbackScrim = Color(0xCC0E0F14)
    val isLowEndDevice = LocalLowEndDevice.current

    val specularBorder = remember {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.08f)
            )
        )
    }

    val formattedDate = remember(releaseDate) {
        formatShortReleaseDate(releaseDate)
    }

    val isUsingHaze = !isLowEndDevice && hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val surfaceModifier = modifier
        .clip(pillShape)
        .then(
            if (isUsingHaze) {
                Modifier.hazeEffect(state = hazeState!!) {
                    blurRadius = 14.dp
                    inputScale = HazeInputScale.Fixed(0.35f)
                    noiseFactor = GlassDefaults.NoiseFactor
                    tints = listOf(HazeTint(fallbackScrim))
                    fallbackTint = HazeTint(fallbackScrim)
                }
            } else {
                Modifier.background(fallbackScrim)
            }
        )
        .border(
            width = HairlineWidth,
            brush = specularBorder,
            shape = pillShape
        )
        .padding(horizontal = Dimens.spacing8, vertical = 3.dp)

    Box(
        modifier = surfaceModifier,
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacing4)
        ) {
            if (isCinemas) {
                Icon(
                    imageVector = LucideIcons.Movie,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.90f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "IN CINEMAS",
                    style = AppTypography.badge,
                    color = Color.White,
                    maxLines = 1
                )
            } else {
                Icon(
                    imageVector = LucideIcons.Schedule,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.90f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (formattedDate == "SOON") "COMING SOON" else formattedDate,
                    style = AppTypography.badge,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Formats a concise primary -> subserver hierarchy title for source rows and player sheets.
 */
fun formatServerHierarchyTitle(
    primaryServer: String?,
    subServer: String?,
    fallbackName: String
): String {
    val primary = primaryServer?.trim()?.takeIf { it.isNotBlank() }
    val sub = subServer?.trim()?.takeIf { it.isNotBlank() && !it.equals(primary, ignoreCase = true) }
    return when {
        primary != null && sub != null -> "$primary › $sub"
        primary != null -> primary
        else -> fallbackName
    }
}

/**
 * Compact monochrome technical pill for stream metadata (container, codec, HDR, language).
 */
@Composable
fun StreamMetadataPill(
    text: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false
) {
    FrostedBadge(
        text = text,
        textColor = if (emphasized) TextPrimary else TextSecondary,
        backgroundColor = if (emphasized) Color.White.copy(alpha = 0.14f) else SurfaceHigh,
        borderColor = if (emphasized) Color.White.copy(alpha = 0.28f) else Outline,
        modifier = modifier
    )
}
