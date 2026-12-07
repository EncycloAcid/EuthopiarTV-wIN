package com.euthopiar.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.size.Precision
import coil3.size.Size
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.data.local.PlaybackHistoryEntity
import com.euthopiar.ui.components.AppAsyncImage
import com.euthopiar.ui.icons.LucideIcons
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.concurrent.TimeUnit

// Launcher-style desktop home (NavChrome.useLauncherRail): a right-aligned hero with stat tiles,
// a featured "Popular" grid with category tabs, and weekly watch stats.

private val TileBackground = Color(0xFF121212)
private val TileInner = Color(0xFF191919)
private val TileBorder = Color.White.copy(alpha = 0.08f)
private val LabelGrey = Color.White.copy(alpha = 0.45f)

private val HeroHorizontalScrim = Brush.horizontalGradient(
    0f to Color.Black.copy(alpha = 0.15f),
    0.55f to Color.Black.copy(alpha = 0.05f),
    1f to Color.Black.copy(alpha = 0.78f),
)

private val HeroVerticalScrim = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.25f),
    0.18f to Color.Transparent,
    0.62f to Color.Transparent,
    1f to Color.Black, // the home feed's page colour
)

private val FeaturedCardScrimBrush = Brush.verticalGradient(
    0.35f to Color.Transparent,
    1f to Color.Black,
)

private fun downscaleTmdbImage(url: String?, targetSegment: String): String? {
    if (url.isNullOrBlank() || !url.contains("image.tmdb.org/t/p/")) return url
    return when {
        url.contains("/t/p/original/") -> url.replace("/t/p/original/", "/t/p/$targetSegment/")
        url.contains("/t/p/w1280/") && targetSegment != "w1280" -> url.replace("/t/p/w1280/", "/t/p/$targetSegment/")
        url.contains("/t/p/w780/") && (targetSegment == "w500" || targetSegment == "w342" || targetSegment == "w185") ->
            url.replace("/t/p/w780/", "/t/p/$targetSegment/")
        else -> url
    }
}

private fun MediaItem.typeLabel(): String = when (type) {
    MediaType.MOVIE -> "Movie"
    MediaType.TV_SERIES -> "Series"
    MediaType.ANIME -> "Anime"
    else -> type.name.lowercase().replaceFirstChar { it.uppercase() }.replace('_', ' ')
}

private fun MediaItem.ratingValue(): String? =
    rating?.substringBefore('/')?.trim()?.takeIf { it.isNotEmpty() && it != "0" && it != "0.0" }

// ---------------------------------------------------------------------------------------------
// Hero
// ---------------------------------------------------------------------------------------------

@Composable
fun LauncherHero(
    items: List<MediaItem>,
    playbackMap: Map<String, PlaybackHistoryEntity>,
    bookmarkedIds: Set<String>,
    onPlay: (MediaItem, PlaybackHistoryEntity?) -> Unit,
    onDetails: (MediaItem) -> Unit,
    onBookmark: (MediaItem) -> Unit,
    height: Dp,
    modifier: Modifier = Modifier,
    isOffScreen: Boolean = false,
) {
    if (items.isEmpty()) return
    val context = LocalContext.current
    val isWindowFocused = LocalWindowInfo.current.isWindowFocused
    var index by remember(items) { mutableIntStateOf(0) }
    val heroInteraction = remember { MutableInteractionSource() }
    val heroHovered by heroInteraction.collectIsHoveredAsState()
    // Auto-advance, paused while hovered, scrolled off-screen, or window unfocused.
    LaunchedEffect(items, index, heroHovered, isOffScreen, isWindowFocused) {
        if (heroHovered || isOffScreen || !isWindowFocused || items.size < 2) return@LaunchedEffect
        delay(9_000)
        index = (index + 1) % items.size
    }
    val item = items[index.coerceIn(0, items.lastIndex)]
    val history = playbackMap[item.id]

    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .hoverable(heroInteraction)
    ) {
        Crossfade(targetState = item, animationSpec = tween(500), label = "launcherHeroArt") { shown ->
            val heroArtUrl = remember(shown.backdropUrl, shown.posterUrl) {
                downscaleTmdbImage(shown.backdropUrl ?: shown.posterUrl, "w1280")
            }
            AppAsyncImage(
                model = heroArtUrl,
                contentDescription = null,
                titleForFallback = shown.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                targetSize = Size(1280, 720),
            )
        }
        // Darken towards the right (text side) and fade into the page at the bottom.
        Box(Modifier.fillMaxSize().background(HeroHorizontalScrim))
        Box(Modifier.fillMaxSize().background(HeroVerticalScrim))

        // Right column: badge, logo / title, overview, actions.
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 48.dp, bottom = 72.dp)
                .widthIn(max = 560.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(LucideIcons.Star, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (history != null && !history.isCompleted) "Continue watching" else "Trending this week",
                    color = Color.White, fontSize = 13.sp,
                )
            }
            Spacer(Modifier.height(20.dp))
            Crossfade(targetState = item, animationSpec = tween(350), label = "launcherHeroTitle") { shown ->
                Box(Modifier.heightIn(min = 120.dp).widthIn(max = 520.dp), contentAlignment = Alignment.BottomEnd) {
                    if (shown.logoUrl != null) {
                        val logoRequest = remember(context, shown.logoUrl) {
                            ImageRequest.Builder(context)
                                .data(downscaleTmdbImage(shown.logoUrl, "w500"))
                                .size(500, 150)
                                .precision(Precision.INEXACT)
                                .build()
                        }
                        // Plain AsyncImage: logos are transparent PNGs, AppAsyncImage paints a placeholder behind them.
                        AsyncImage(
                            model = logoRequest,
                            contentDescription = shown.title,
                            modifier = Modifier.height(150.dp).widthIn(max = 500.dp),
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.BottomEnd,
                        )
                    } else {
                        Text(
                            shown.title, color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Black,
                            lineHeight = 56.sp, textAlign = TextAlign.End, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            item.description?.takeIf { it.isNotBlank() }?.let { overview ->
                Spacer(Modifier.height(18.dp))
                Text(
                    overview, color = Color.White.copy(alpha = 0.90f), fontSize = 14.sp, lineHeight = 20.sp,
                    textAlign = TextAlign.End, maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(26.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                val bookmarked = item.id in bookmarkedIds
                LauncherButton(
                    label = if (bookmarked) "In My List" else "Add to My List",
                    icon = if (bookmarked) LucideIcons.Check else LucideIcons.Add,
                    primary = false,
                    onClick = { onBookmark(item) },
                )
                LauncherButton(
                    label = when {
                        history != null && !history.isCompleted && history.currentPositionMs > 0 -> "Resume"
                        else -> "Play"
                    },
                    icon = LucideIcons.Play,
                    primary = true,
                    onClick = { onPlay(item, history) },
                )
            }
            if (items.size > 1) {
                Spacer(Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items.indices.forEach { i ->
                        val active = i == index
                        Box(
                            Modifier
                                .width(if (active) 26.dp else 12.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = if (active) 0.9f else 0.3f))
                                .clickable { index = i }
                        )
                    }
                }
            }
        }

        // Left: stat tiles for the featured title.
        val tiles = remember(item.id, item.rating, item.year, item.type) {
            buildList {
                item.ratingValue()?.let { add(Triple(it, LucideIcons.Star, "IMDB RATING")) }
                item.year?.let { add(Triple(it.toString(), LucideIcons.Schedule, "RELEASED")) }
                if (size < 2) add(Triple(item.typeLabel(), LucideIcons.Movie, "TYPE"))
            }.take(2)
        }
        if (tiles.isNotEmpty()) {
            StatPanel(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 40.dp, bottom = 72.dp)
            ) {
                tiles.forEach { (value, icon, label) -> StatTile(value, icon, label, Modifier.width(150.dp)) }
            }
        }
        // Click anywhere on the art for details.
        Box(
            Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.4f)
                .fillMaxHeight(0.5f)
                .clickable(interactionSource = null, indication = null) { onDetails(item) }
        )
    }
}

@Composable
private fun LauncherButton(label: String, icon: ImageVector, primary: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val active = hovered || focused
    val shape = RoundedCornerShape(6.dp)
    val bgState = animateColorAsState(
        when {
            primary -> if (active) Color.White else Color(0xFFF2F4F8)
            active -> Color(0xFF262626)
            else -> Color(0xE6101010)
        },
        animationSpec = tween(140), label = "launcherButtonBg",
    )
    Row(
        Modifier
            .height(46.dp)
            .clip(shape)
            .drawBehind { drawRect(bgState.value) }
            .border(1.dp, if (primary) Color.Transparent else Color.White.copy(alpha = if (active) 0.35f else 0.16f), shape)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(start = 20.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = if (primary) Color(0xFF0B0B0F) else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.width(16.dp))
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (primary) Color(0xFF0B0B0F) else Color.Transparent)
                .border(1.dp, if (primary) Color.Transparent else Color.White.copy(alpha = 0.16f), RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Stat tiles (shared by the hero and the weekly stats)
// ---------------------------------------------------------------------------------------------

private val StatPanelHeight = 156.dp

@Composable
private fun StatPanel(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .height(StatPanelHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(TileBackground.copy(alpha = 0.92f))
            .border(1.dp, TileBorder, RoundedCornerShape(16.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun StatTile(
    value: String,
    icon: ImageVector?,
    label: String,
    modifier: Modifier = Modifier,
    body: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                .background(TileInner)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (body != null) body() else Row(verticalAlignment = Alignment.CenterVertically) {
                Text(value, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (icon != null) {
                    Spacer(Modifier.width(6.dp))
                    Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                .background(TileInner)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = LabelGrey,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Featured grid
// ---------------------------------------------------------------------------------------------

/**
 * Section header with category tabs on the right, then one wide featured card followed by
 * portrait posters. Hovering a card reveals its details and actions.
 */
@Composable
fun LauncherFeaturedGrid(
    title: String,
    items: List<MediaItem>,
    categories: List<String>,
    selectedCategory: Int,
    onCategorySelected: (Int) -> Unit,
    bookmarkedIds: Set<String>,
    onItemClick: (MediaItem) -> Unit,
    onBookmark: (MediaItem) -> Unit,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = horizontalPadding)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (categories.size > 1) SegmentedTabs(categories, selectedCategory, onCategorySelected)
        }
        Spacer(Modifier.height(18.dp))
        if (items.isEmpty()) return@Column
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gap = 16.dp
            val posters = items.drop(1).take(3)
            // One wide card worth 2.15 posters, then the posters, filling the width exactly.
            val posterWidth = (maxWidth - gap * posters.size) / (2.15f + posters.size)
            val cardHeight = (posterWidth * 1.5f).coerceIn(260.dp, 460.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                FeaturedCard(items[0], wide = true, bookmarked = items[0].id in bookmarkedIds, onClick = onItemClick, onBookmark = onBookmark,
                    modifier = Modifier.width(posterWidth * 2.15f).height(cardHeight))
                posters.forEach { item ->
                    FeaturedCard(item, wide = false, bookmarked = item.id in bookmarkedIds, onClick = onItemClick, onBookmark = onBookmark,
                        modifier = Modifier.width(posterWidth).height(cardHeight))
                }
            }
        }
    }
}

@Composable
private fun SegmentedTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(TileBackground)
            .border(1.dp, TileBorder, RoundedCornerShape(6.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        labels.forEachIndexed { i, label ->
            val interaction = remember { MutableInteractionSource() }
            val hovered by interaction.collectIsHoveredAsState()
            val isSelected = i == selected
            Box(
                Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isSelected) Color.White else Color.Transparent)
                    .hoverable(interaction)
                    .clickable(interactionSource = interaction, indication = null) { onSelect(i) }
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text(
                    label, fontSize = 13.sp,
                    color = when {
                        isSelected -> Color(0xFF0B0B0F)
                        hovered -> Color.White
                        else -> Color.White.copy(alpha = 0.5f)
                    },
                )
            }
        }
    }
}

@Composable
private fun FeaturedCard(
    item: MediaItem,
    wide: Boolean,
    bookmarked: Boolean,
    onClick: (MediaItem) -> Unit,
    onBookmark: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val active = hovered || focused
    val shape = RoundedCornerShape(6.dp)
    val dimState = animateFloatAsState(if (active) 0.72f else 0f, tween(180), label = "featuredDim")
    val artUrl = remember(item.backdropUrl, item.posterUrl, wide) {
        if (wide) downscaleTmdbImage(item.backdropUrl ?: item.posterUrl, "w780")
        else downscaleTmdbImage(item.posterUrl ?: item.backdropUrl, "w500")
    }
    val logoRequest = remember(context, item.logoUrl, wide) {
        if (wide && !item.logoUrl.isNullOrBlank()) {
            ImageRequest.Builder(context)
                .data(downscaleTmdbImage(item.logoUrl, "w500"))
                .size(360, 100)
                .precision(Precision.INEXACT)
                .build()
        } else {
            null
        }
    }
    Box(
        modifier
            .clip(shape)
            .background(TileBackground)
            .border(1.dp, if (active) Color.White.copy(alpha = 0.35f) else TileBorder, shape)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null) { onClick(item) }
    ) {
        AppAsyncImage(
            model = artUrl,
            contentDescription = item.title,
            titleForFallback = item.title,
            targetSize = if (wide) Size(780, 440) else Size(400, 600),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        if (logoRequest != null && !active) {
            AsyncImage(
                model = logoRequest,
                contentDescription = null,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 28.dp).fillMaxWidth(0.62f).height(90.dp),
                contentScale = ContentScale.Fit,
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = dimState.value }
                .background(FeaturedCardScrimBrush)
        )
        AnimatedVisibility(active, enter = fadeIn(tween(160)), exit = fadeOut(tween(120)), modifier = Modifier.align(Alignment.BottomStart)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(item.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(item.typeLabel(), item.genres.firstOrNull()).joinToString(" · "),
                        color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        item.ratingValue()?.let {
                            Icon(LucideIcons.Star, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(it, color = Color.White, fontSize = 12.sp)
                            Spacer(Modifier.width(14.dp))
                        }
                        item.year?.let {
                            Icon(LucideIcons.Schedule, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(it.toString(), color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardIconButton(if (bookmarked) LucideIcons.Check else LucideIcons.Add, "My List") { onBookmark(item) }
                    CardIconButton(LucideIcons.Info, "Details") { onClick(item) }
                }
            }
        }
    }
}

@Composable
private fun CardIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color.Black.copy(alpha = 0.55f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = Color.White, modifier = Modifier.size(18.dp)) }
}

// ---------------------------------------------------------------------------------------------
// Weekly stats
// ---------------------------------------------------------------------------------------------

/** This week's viewing, from playback history (progress reached in titles watched in the last 7 days). */
@Immutable
data class WeeklyWatchStats(
    val watchedMs: Long,
    val perDayMs: List<Long>, // last 7 days, oldest first
    val dayLabels: List<String>,
    val titles: Int,
    val finished: Int,
    val favourite: PlaybackHistoryEntity?,
) {
    val isEmpty: Boolean get() = titles == 0
}

fun weeklyWatchStats(history: Collection<PlaybackHistoryEntity>, now: Long = System.currentTimeMillis()): WeeklyWatchStats {
    val weekAgo = now - TimeUnit.DAYS.toMillis(7)
    val recent = history.filter { it.lastWatchedTimestamp in weekAgo..now && !it.isDeleted }
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val startOfToday = cal.apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val dayMs = TimeUnit.DAYS.toMillis(1)
    val perDay = LongArray(7)
    recent.forEach { h ->
        val ts = h.lastWatchedTimestamp
        val daysBack = if (ts >= startOfToday) 0 else ((startOfToday - ts - 1) / dayMs + 1).toInt()
        val slot = 6 - daysBack.coerceIn(0, 6)
        perDay[slot] += h.currentPositionMs.coerceAtLeast(0)
    }
    val names = arrayOf("S", "M", "T", "W", "T", "F", "S")
    val labels = (6 downTo 0).map { back ->
        val c = Calendar.getInstance().apply { timeInMillis = startOfToday - back * dayMs }
        names[c.get(Calendar.DAY_OF_WEEK) - 1]
    }
    return WeeklyWatchStats(
        watchedMs = perDay.sum(),
        perDayMs = perDay.toList(),
        dayLabels = labels,
        titles = recent.map { it.mediaId }.distinct().size,
        finished = recent.count { it.isCompleted },
        favourite = recent.maxByOrNull { it.currentPositionMs },
    )
}

private fun formatHours(ms: Long): String {
    val minutes = TimeUnit.MILLISECONDS.toMinutes(ms)
    return if (minutes < 60) "${minutes}m" else "${minutes / 60}h"
}

@Composable
fun LauncherWeeklyStats(
    stats: WeeklyWatchStats,
    onFavouriteClick: (PlaybackHistoryEntity) -> Unit,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    if (stats.isEmpty) return
    Column(modifier.fillMaxWidth().padding(horizontal = horizontalPadding)) {
        Text("Your Weekly Stats", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth().height(StatPanelHeight), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatPanel(Modifier.weight(1.2f)) {
                StatTile("", null, "WATCH TIME", Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(formatHours(stats.watchedMs), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(6.dp))
                        Icon(LucideIcons.Schedule, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(18.dp))
                        DayBars(stats.perDayMs, stats.dayLabels)
                    }
                }
            }
            StatPanel(Modifier.weight(1f)) {
                StatTile(stats.titles.toString(), LucideIcons.Movie, "TITLES", Modifier.weight(1f))
                StatTile(stats.finished.toString(), LucideIcons.CheckCircle, "FINISHED", Modifier.weight(1f))
            }
            stats.favourite?.let { fav ->
                StatPanel(Modifier.weight(1.1f)) {
                    Box(
                        Modifier
                            .width(94.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black)
                            .clickable { onFavouriteClick(fav) }
                    ) {
                        val favArtUrl = remember(fav.posterUrl, fav.backdropUrl) {
                            downscaleTmdbImage(fav.posterUrl ?: fav.backdropUrl, "w342")
                        }
                        AppAsyncImage(
                            model = favArtUrl,
                            contentDescription = fav.title,
                            titleForFallback = fav.title,
                            targetSize = Size(220, 330),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    StatTile("", null, "MOST WATCHED", Modifier.weight(1f)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = fav.title,
                                color = Color.White,
                                fontSize = 14.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "${formatHours(fav.currentPositionMs)} this week",
                                color = LabelGrey,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            StatPanel(Modifier.weight(1f)) {
                val avg = if (stats.titles > 0) stats.watchedMs / stats.titles else 0L
                StatTile(formatHours(avg), LucideIcons.Schedule, "AVG. PER TITLE", Modifier.weight(1f))
                val activeDays = stats.perDayMs.count { it > 0 }
                StatTile(activeDays.toString(), LucideIcons.Star, "ACTIVE DAYS", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DayBars(perDay: List<Long>, labels: List<String>) {
    val max = (perDay.maxOrNull() ?: 0L).coerceAtLeast(1L)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        perDay.forEachIndexed { i, ms ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.height(40.dp).width(8.dp), contentAlignment = Alignment.BottomCenter) {
                    val frac = (ms.toFloat() / max).coerceIn(0.18f, 1f)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(frac)
                            .clip(CircleShape)
                            .background(if (ms > 0) Color.White else Color.White.copy(alpha = 0.25f))
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(labels.getOrElse(i) { "" }, color = LabelGrey, fontSize = 10.sp)
            }
        }
    }
}
