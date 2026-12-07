package com.euthopiar.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.size.Size
import com.euthopiar.core.model.CatalogRow
import com.euthopiar.core.model.MediaItem
import com.euthopiar.core.model.MediaType
import com.euthopiar.ui.components.AppAsyncImage
import com.euthopiar.ui.components.desktopHorizontalDragScroll
import com.euthopiar.ui.components.formatImdbScoreValue
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.LauncherStyle
import com.euthopiar.ui.theme.LocalReduceMotion
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Curated AI-free mood & source pools for the Home "Surprise Me" Roulette Wheel.
 */
enum class SurpriseMood(
    val label: String,
    val tagline: String,
    val accent: Color
) {
    ALL_TRENDING("All Trending", "Hot picks across Lumi right now", Color(0xFF56CCF2)),
    WATCHLIST("My Watchlist", "Spin through your saved titles", Color(0xFFF5C451)),
    HIGH_RATED("Top Rated", "Critically acclaimed 7.5+ standouts", Color(0xFF34D399)),
    SCI_FI("Sci-Fi & Mind-Benders", "Sci-Fi, Fantasy & Mystery trips", Color(0xFFA78BFA)),
    LATE_NIGHT("Late-Night Thrills", "Thriller, Horror & Crime picks", Color(0xFFF87171)),
    ACTION("Action & Adrenaline", "High-octane Action & Adventure", Color(0xFFFB923C)),
    FEEL_GOOD("Feel-Good & Comedy", "Comedy, Romance & Animation", Color(0xFFF472B6)),
    MOVIES_ONLY("Movies", "Feature films ready to watch", Color(0xFF60A5FA)),
    SERIES_ONLY("Series", "Bingeable shows & anime", Color(0xFF2DD4BF))
}

@Immutable
internal data class TaggedSurpriseCandidate(
    val item: MediaItem,
    val tagBlob: String,
    val numericRating: Double?
)

/**
 * Pure, deterministic-testable local candidate pool & reel builder for Surprise Me Roulette.
 */
internal object SurpriseRouletteEngine {

    private val SCI_FI_KEYWORDS = listOf("sci-fi", "science fiction", "scifi", "fantasy", "mystery", "cyber", "space", "dystop")
    private val THRILL_KEYWORDS = listOf("thriller", "horror", "crime", "noir", "suspense", "dark", "slasher", "psycho")
    private val ACTION_KEYWORDS = listOf("action", "adventure", "war", "martial", "superhero", "heist", "spy")
    private val FEEL_GOOD_KEYWORDS = listOf("comedy", "romance", "family", "animation", "rom-com", "musical", "feel-good", "sitcom")

    fun parseNumericRating(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.substringBefore('/').trim()
            .replace("IMDb", "", ignoreCase = true)
            .replace("★", "")
            .trim()
        return cleaned.toDoubleOrNull()?.takeIf { it in 0.1..10.0 }
    }

    fun buildCandidates(
        mood: SurpriseMood,
        watchlist: List<MediaItem>,
        heroItems: List<MediaItem>,
        topTen: List<MediaItem>,
        catalogRows: List<CatalogRow>
    ): List<MediaItem> {
        if (mood == SurpriseMood.WATCHLIST) {
            return watchlist
                .filter { it.title.isNotBlank() }
                .distinctBy { it.id }
        }

        val byId = LinkedHashMap<String, TaggedSurpriseCandidate>()

        fun register(item: MediaItem, rowHint: String = "") {
            if (item.title.isBlank()) return
            val existing = byId[item.id]
            val mergedItem = when {
                existing == null -> item
                existing.item.posterUrl.isNullOrBlank() && !item.posterUrl.isNullOrBlank() -> item
                existing.item.genres.isEmpty() && item.genres.isNotEmpty() -> existing.item.copy(
                    genres = item.genres,
                    rating = existing.item.rating ?: item.rating,
                    description = existing.item.description ?: item.description
                )
                else -> existing.item
            }
            val newTags = buildString {
                if (existing != null) {
                    append(existing.tagBlob)
                    append(' ')
                }
                append(rowHint)
                append(' ')
                mergedItem.genres.forEach { append(it).append(' ') }
                append(mergedItem.description.orEmpty())
            }.lowercase(Locale.US)
            byId[item.id] = TaggedSurpriseCandidate(
                item = mergedItem,
                tagBlob = newTags,
                numericRating = parseNumericRating(mergedItem.rating)
            )
        }

        topTen.forEach { register(it, "trending popular top 10") }
        heroItems.forEach { register(it, "trending featured") }
        catalogRows.forEach { row ->
            val hint = listOfNotNull(row.title, row.subtitle, row.eyebrow).joinToString(" ")
            row.items.forEach { register(it, hint) }
        }
        watchlist.forEach { register(it, "watchlist") }

        val all = byId.values.toList()
        return when (mood) {
            SurpriseMood.ALL_TRENDING -> all.map { it.item }
            SurpriseMood.WATCHLIST -> watchlist.distinctBy { it.id }
            SurpriseMood.HIGH_RATED -> all
                .filter { (it.numericRating ?: 0.0) >= 7.5 || it.tagBlob.contains("top rated") || it.tagBlob.contains("acclaimed") }
                .sortedByDescending { it.numericRating ?: 0.0 }
                .map { it.item }
            SurpriseMood.SCI_FI -> all
                .filter { c -> SCI_FI_KEYWORDS.any { c.tagBlob.contains(it) } }
                .map { it.item }
            SurpriseMood.LATE_NIGHT -> all
                .filter { c -> THRILL_KEYWORDS.any { c.tagBlob.contains(it) } }
                .map { it.item }
            SurpriseMood.ACTION -> all
                .filter { c -> ACTION_KEYWORDS.any { c.tagBlob.contains(it) } }
                .map { it.item }
            SurpriseMood.FEEL_GOOD -> all
                .filter { c -> FEEL_GOOD_KEYWORDS.any { c.tagBlob.contains(it) } }
                .map { it.item }
            SurpriseMood.MOVIES_ONLY -> all
                .filter { it.item.type == MediaType.MOVIE }
                .map { it.item }
            SurpriseMood.SERIES_ONLY -> all
                .filter { it.item.type == MediaType.TV_SERIES || it.item.type == MediaType.ANIME }
                .map { it.item }
        }
    }

    fun pickNextWinner(
        pool: List<MediaItem>,
        recentIds: Collection<String>,
        random: Random = Random.Default
    ): MediaItem? {
        if (pool.isEmpty()) return null
        val fresh = pool.filter { it.id !in recentIds }
        val source = if (fresh.isNotEmpty()) fresh else pool
        return source[random.nextInt(source.size)]
    }

    /**
     * Builds a smooth, non-adjacent-duplicate poster sequence of [totalSlots] items where
     * index [winnerSlotIndex] is guaranteed to be [winner].
     */
    fun buildReelSequence(
        pool: List<MediaItem>,
        winner: MediaItem,
        totalSlots: Int = 26,
        winnerSlotIndex: Int = totalSlots - 4,
        random: Random = Random.Default
    ): List<MediaItem> {
        if (pool.isEmpty()) return emptyList()
        val safeWinnerIdx = winnerSlotIndex.coerceIn(0, (totalSlots - 1).coerceAtLeast(0))
        val result = ArrayList<MediaItem>(totalSlots)
        for (i in 0 until totalSlots) {
            if (i == safeWinnerIdx) {
                result.add(winner)
            } else {
                val prevId = result.lastOrNull()?.id
                val avoidWinner = (i == safeWinnerIdx - 1 || i == safeWinnerIdx + 1) && pool.size > 2
                val candidates = pool.filter { cand ->
                    cand.id != prevId && (!avoidWinner || cand.id != winner.id)
                }
                val chosen = if (candidates.isNotEmpty()) {
                    candidates[random.nextInt(candidates.size)]
                } else {
                    pool[random.nextInt(pool.size)]
                }
                result.add(chosen)
            }
        }
        return result
    }
}

private val RoulettePanelBg = Color(0xFF111116)
private val RouletteStageBg = Color(0xFF0A0A0F)
private val RouletteBorder = Color.White.copy(alpha = 0.09f)
private val RouletteMuted = Color.White.copy(alpha = 0.60f)
private val RouletteDim = Color.White.copy(alpha = 0.42f)

/**
 * AI-Free Instant "Surprise Me" Roulette Wheel for Lumi Desktop Home.
 * Spins through Watchlist, Trending, or curated moods and drops you straight into Finding Sources.
 */
@Composable
fun LauncherSurpriseRoulette(
    watchlistItems: List<MediaItem>,
    heroItems: List<MediaItem>,
    topTenItems: List<MediaItem>,
    catalogRows: List<CatalogRow>,
    onPlayWinner: (MediaItem) -> Unit,
    onOpenDetails: (MediaItem) -> Unit,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current

    var selectedMood by remember { mutableStateOf(SurpriseMood.ALL_TRENDING) }
    val pool = remember(selectedMood, watchlistItems, heroItems, topTenItems, catalogRows) {
        SurpriseRouletteEngine.buildCandidates(
            mood = selectedMood,
            watchlist = watchlistItems,
            heroItems = heroItems,
            topTen = topTenItems,
            catalogRows = catalogRows
        )
    }

    val recentWinnerIds = remember { mutableStateListOf<String>() }
    var reelItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var winner by remember { mutableStateOf<MediaItem?>(null) }
    var isSpinning by remember { mutableStateOf(false) }
    var hasSpunOnce by remember { mutableStateOf(false) }

    val reelOffset = remember { Animatable(0f) }

    // Keep an attractive idle preview strip populated whenever mood or catalog loads.
    LaunchedEffect(pool, selectedMood) {
        if (!isSpinning) {
            if (pool.isEmpty()) {
                reelItems = emptyList()
                winner = null
                reelOffset.snapTo(0f)
            } else {
                val preview = pool.take(9)
                reelItems = preview
                val startIdx = (preview.size / 2).coerceIn(0, preview.lastIndex)
                reelOffset.snapTo(startIdx.toFloat())
                // Clear previous winner if user switched to a different mood.
                if (winner != null && pool.none { it.id == winner?.id }) {
                    winner = null
                    hasSpunOnce = false
                }
            }
        }
    }

    fun triggerSpin() {
        if (isSpinning || pool.isEmpty()) return
        val nextWinner = SurpriseRouletteEngine.pickNextWinner(pool, recentWinnerIds) ?: return
        recentWinnerIds.add(nextWinner.id)
        while (recentWinnerIds.size > 6) recentWinnerIds.removeAt(0)

        val totalSlots = if (reduceMotion) 7 else 26
        val targetSlot = if (reduceMotion) 3 else totalSlots - 4
        val seq = SurpriseRouletteEngine.buildReelSequence(
            pool = pool,
            winner = nextWinner,
            totalSlots = totalSlots,
            winnerSlotIndex = targetSlot
        )

        reelItems = seq
        winner = null
        isSpinning = true
        hasSpunOnce = true

        scope.launch {
            reelOffset.snapTo(2f.coerceAtMost(targetSlot.toFloat()))
            if (reduceMotion) {
                reelOffset.snapTo(targetSlot.toFloat())
            } else {
                reelOffset.animateTo(
                    targetValue = targetSlot.toFloat(),
                    animationSpec = tween(
                        durationMillis = 2250,
                        easing = CubicBezierEasing(0.10f, 0.90f, 0.14f, 1.0f)
                    )
                )
            }
            winner = nextWinner
            isSpinning = false
        }
    }

    val currentCenteredItem = remember(reelItems, reelOffset.value) {
        if (reelItems.isEmpty()) null
        else reelItems[reelOffset.value.roundToInt().coerceIn(0, reelItems.lastIndex)]
    }

    val moodListState = rememberLazyListState()
    val accentColor by animateColorAsState(
        targetValue = selectedMood.accent,
        animationSpec = tween(260),
        label = "rouletteAccent"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
    ) {
        // Section Header Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Surprise Me",
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(1.dp, accentColor.copy(alpha = 0.32f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (pool.isNotEmpty()) "${pool.size} picks · Instant" else "Roulette",
                        style = AppTypography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = accentColor
                    )
                }
            }

            Text(
                text = selectedMood.tagline,
                style = AppTypography.labelMedium.copy(fontSize = 12.5.sp),
                color = RouletteDim,
                maxLines = 1
            )
        }

        Spacer(Modifier.height(14.dp))

        // Main Obsidian Roulette Stage Panel
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(RoulettePanelBg)
                .border(1.dp, RouletteBorder, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            // Mood & Source Chips Strip (draggable on desktop!)
            LazyRow(
                state = moodListState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .desktopHorizontalDragScroll(moodListState)
            ) {
                items(SurpriseMood.entries, key = { it.name }) { mood ->
                    val label = if (mood == SurpriseMood.WATCHLIST) {
                        "My Watchlist (${watchlistItems.size})"
                    } else {
                        mood.label
                    }
                    RouletteMoodChip(
                        label = label,
                        accent = mood.accent,
                        selected = mood == selectedMood,
                        onClick = {
                            if (!isSpinning) {
                                selectedMood = mood
                            }
                        }
                    )
                }
            }

            // Reel + Winner Spotlight Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
            ) {
                // Left: Animated Cinema Slot Reel
                RouletteReelViewport(
                    items = reelItems,
                    reelOffset = reelOffset.value,
                    isSpinning = isSpinning,
                    hasLockedWinner = winner != null && !isSpinning,
                    accentColor = accentColor,
                    emptyHint = if (selectedMood == SurpriseMood.WATCHLIST) {
                        "Save a few titles to My List to spin your personal Watchlist."
                    } else {
                        "No titles in this mood right now — try All Trending."
                    },
                    onCenterCardClick = {
                        val locked = winner
                        if (locked != null && !isSpinning) {
                            onPlayWinner(locked)
                        } else if (!isSpinning && pool.isNotEmpty()) {
                            triggerSpin()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                // Right: Winner Details & Spin / Launch Controls
                RouletteControlColumn(
                    poolSize = pool.size,
                    mood = selectedMood,
                    isSpinning = isSpinning,
                    hasSpunOnce = hasSpunOnce,
                    liveTitle = currentCenteredItem?.title,
                    winner = winner,
                    accentColor = accentColor,
                    onSpin = ::triggerSpin,
                    onPlayWinner = onPlayWinner,
                    onOpenDetails = onOpenDetails,
                    modifier = Modifier
                        .width(316.dp)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun RouletteReelViewport(
    items: List<MediaItem>,
    reelOffset: Float,
    isSpinning: Boolean,
    hasLockedWinner: Boolean,
    accentColor: Color,
    emptyHint: String,
    onCenterCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val shape = remember { RoundedCornerShape(12.dp) }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(RouletteStageBg)
            .border(
                width = 1.dp,
                color = if (hasLockedWinner) accentColor.copy(alpha = 0.40f) else RouletteBorder,
                shape = shape
            )
            .clipToBounds()
    ) {
        if (items.isEmpty()) {
            Text(
                text = emptyHint,
                style = AppTypography.bodySmall.copy(fontSize = 13.sp),
                color = RouletteMuted,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            return@BoxWithConstraints
        }

        // Subtle glowing spotlight behind the center crosshair when locked on winner.
        if (hasLockedWinner) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            0.0f to accentColor.copy(alpha = 0.22f),
                            0.55f to accentColor.copy(alpha = 0.06f),
                            1.0f to Color.Transparent
                        )
                    )
            )
        }

        val cardWidth = 114.dp
        val cardHeight = 168.dp
        val stepPx = with(density) { (cardWidth + 16.dp).toPx() }
        val centerIdx = reelOffset.roundToInt()
        val firstVisible = (centerIdx - 4).coerceAtLeast(0)
        val lastVisible = (centerIdx + 4).coerceAtMost(items.lastIndex)

        for (i in firstVisible..lastVisible) {
            val item = items[i]
            val delta = i - reelOffset
            val dist = abs(delta)
            val cardScale = (1f - dist * 0.085f).coerceIn(0.76f, 1f)
            val cardAlpha = (1f - dist * 0.26f).coerceIn(0.24f, 1f)
            val isCenter = dist < 0.45f
            val cardShape = RoundedCornerShape(9.dp)
            val posterUrl = remember(item.posterUrl, item.backdropUrl) {
                val raw = item.posterUrl ?: item.backdropUrl
                if (raw != null && raw.contains("image.tmdb.org/t/p/original/")) {
                    raw.replace("/t/p/original/", "/t/p/w342/")
                } else {
                    raw
                }
            }

            Box(
                modifier = Modifier
                    .width(cardWidth)
                    .height(cardHeight)
                    .graphicsLayer {
                        translationX = delta * stepPx
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha = cardAlpha
                    }
                    .clip(cardShape)
                    .background(Color(0xFF1A1A22))
                    .border(
                        width = if (isCenter && hasLockedWinner) 2.dp else 1.dp,
                        color = when {
                            isCenter && hasLockedWinner -> accentColor
                            isCenter -> Color.White.copy(alpha = 0.45f)
                            else -> Color.White.copy(alpha = 0.10f)
                        },
                        shape = cardShape
                    )
                    .then(
                        if (isCenter) {
                            Modifier
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable(onClick = onCenterCardClick)
                        } else {
                            Modifier
                        }
                    )
            ) {
                AppAsyncImage(
                    model = posterUrl,
                    contentDescription = item.title,
                    titleForFallback = item.title,
                    targetSize = Size(228, 336),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Left & right velvet shadows fading the outer reel edges.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.00f to RouletteStageBg.copy(alpha = 0.96f),
                        0.16f to Color.Transparent,
                        0.84f to Color.Transparent,
                        1.00f to RouletteStageBg.copy(alpha = 0.96f)
                    )
                )
        )

        // Top & bottom center pointer triangles (the roulette tick markers).
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midX = size.width / 2f
            val triW = 7.dp.toPx()
            val triH = 7.dp.toPx()
            val tickColor = if (hasLockedWinner) accentColor else Color.White.copy(alpha = if (isSpinning) 0.90f else 0.55f)

            val topTri = Path().apply {
                moveTo(midX - triW, 4.dp.toPx())
                lineTo(midX + triW, 4.dp.toPx())
                lineTo(midX, 4.dp.toPx() + triH)
                close()
            }
            drawPath(topTri, color = tickColor)

            val botY = size.height - 4.dp.toPx()
            val botTri = Path().apply {
                moveTo(midX - triW, botY)
                lineTo(midX + triW, botY)
                lineTo(midX, botY - triH)
                close()
            }
            drawPath(botTri, color = tickColor)
        }
    }
}

@Composable
private fun RouletteControlColumn(
    poolSize: Int,
    mood: SurpriseMood,
    isSpinning: Boolean,
    hasSpunOnce: Boolean,
    liveTitle: String?,
    winner: MediaItem?,
    accentColor: Color,
    onSpin: () -> Unit,
    onPlayWinner: (MediaItem) -> Unit,
    onOpenDetails: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF16161D))
            .border(1.dp, RouletteBorder, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        when {
            isSpinning -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SPINNING THE REEL…",
                        style = AppTypography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp
                        ),
                        color = accentColor
                    )
                    Text(
                        text = liveTitle ?: "Shuffling picks…",
                        style = AppTypography.titleMedium.copy(
                            fontSize = 18.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Picking randomly from $poolSize ${mood.label.lowercase(Locale.US)} titles.",
                        style = AppTypography.bodySmall.copy(fontSize = 12.5.sp),
                        color = RouletteMuted,
                        maxLines = 2
                    )
                }

                RouletteActionButton(
                    label = "Rolling…",
                    icon = LucideIcons.Refresh,
                    primary = false,
                    enabled = false,
                    onClick = {},
                    modifier = Modifier.fillMaxWidth()
                )
            }

            winner != null -> {
                val imdb = remember(winner.rating) { formatImdbScoreValue(winner.rating) }
                val typeLabel = remember(winner.type) {
                    when (winner.type) {
                        MediaType.MOVIE -> "Movie"
                        MediaType.TV_SERIES -> "Series"
                        MediaType.ANIME -> "Anime"
                        MediaType.LIVE_TV -> "Live"
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "TONIGHT'S PICK",
                            style = AppTypography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            ),
                            color = accentColor
                        )
                        if (!imdb.isNullOrBlank()) {
                            Text(
                                text = "★ $imdb",
                                style = AppTypography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color(0xFFF5C451)
                            )
                        }
                        val meta = listOfNotNull(typeLabel, winner.year?.toString()).joinToString(" · ")
                        Text(
                            text = meta,
                            style = AppTypography.labelSmall.copy(fontSize = 11.sp),
                            color = RouletteDim
                        )
                    }

                    Text(
                        text = winner.title,
                        style = AppTypography.titleMedium.copy(
                            fontSize = 18.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    val desc = winner.description?.takeIf { it.isNotBlank() }
                        ?: winner.genres.take(3).joinToString(" · ").takeIf { it.isNotBlank() }
                        ?: "Ready to scan sources and jump straight into playback."
                    Text(
                        text = desc,
                        style = AppTypography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.5.sp),
                        color = RouletteMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RouletteActionButton(
                        label = "Find Sources & Play",
                        icon = LucideIcons.Play,
                        primary = true,
                        enabled = true,
                        onClick = { onPlayWinner(winner) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RouletteActionButton(
                            label = "Spin Again",
                            icon = LucideIcons.Refresh,
                            primary = false,
                            enabled = poolSize > 0,
                            onClick = onSpin,
                            modifier = Modifier.weight(1f)
                        )
                        RouletteActionButton(
                            label = "Details",
                            icon = LucideIcons.Info,
                            primary = false,
                            enabled = true,
                            onClick = { onOpenDetails(winner) },
                            modifier = Modifier.weight(0.82f)
                        )
                    }
                }
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (hasSpunOnce) "READY TO RE-SPIN" else "CAN'T DECIDE?",
                        style = AppTypography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp
                        ),
                        color = accentColor
                    )
                    Text(
                        text = "Spin for a movie night pick",
                        style = AppTypography.titleMedium.copy(
                            fontSize = 18.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White
                    )
                    Text(
                        text = if (poolSize > 0) {
                            "Pick a mood above and spin $poolSize instant titles — zero AI, straight to Finding Sources."
                        } else {
                            "Switch to All Trending or add titles to your Watchlist to spin."
                        },
                        style = AppTypography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.5.sp),
                        color = RouletteMuted,
                        maxLines = 3
                    )
                }

                RouletteActionButton(
                    label = "Spin the Wheel",
                    icon = LucideIcons.Refresh,
                    primary = true,
                    enabled = poolSize > 0,
                    onClick = onSpin,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun RouletteMoodChip(
    label: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg = when {
        selected -> accent.copy(alpha = 0.18f)
        hovered -> Color(0xFF23232E)
        else -> Color(0xFF171720)
    }
    val borderColor = when {
        selected -> accent.copy(alpha = 0.65f)
        hovered -> Color.White.copy(alpha = 0.25f)
        else -> RouletteBorder
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .height(31.dp)
            .clip(LauncherStyle.ControlShape)
            .background(bg, LauncherStyle.ControlShape)
            .border(1.dp, borderColor, LauncherStyle.ControlShape)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 11.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (selected) accent else accent.copy(alpha = 0.45f))
        )
        Text(
            text = label,
            style = AppTypography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
            maxLines = 1
        )
    }
}

@Composable
private fun RouletteActionButton(
    label: String,
    icon: ImageVector,
    primary: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg = when {
        !enabled -> Color.White.copy(alpha = 0.08f)
        primary && hovered -> LauncherStyle.PrimaryFillHover
        primary -> LauncherStyle.PrimaryFill
        hovered -> LauncherStyle.SurfaceHover
        else -> Color(0xFF20202A)
    }
    val contentColor = when {
        !enabled -> Color.White.copy(alpha = 0.40f)
        primary -> LauncherStyle.PrimaryInk
        else -> Color.White.copy(alpha = 0.92f)
    }
    val borderColor = when {
        primary -> Color.Transparent
        hovered && enabled -> LauncherStyle.BorderActive
        else -> RouletteBorder
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(if (primary) 38.dp else 34.dp)
            .clip(LauncherStyle.ControlShape)
            .background(bg, LauncherStyle.ControlShape)
            .border(1.dp, borderColor, LauncherStyle.ControlShape)
            .then(
                if (enabled) {
                    Modifier
                        .pointerHoverIcon(PointerIcon.Hand)
                        .hoverable(interaction)
                        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(if (primary) 15.dp else 13.dp)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = label,
            style = AppTypography.labelMedium.copy(
                fontSize = if (primary) 13.sp else 12.sp,
                fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
