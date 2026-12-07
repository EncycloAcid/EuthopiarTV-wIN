package com.euthopiar.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.size.Precision
import com.euthopiar.core.model.CastMember
import com.euthopiar.core.model.MediaType
import com.euthopiar.core.network.DohDns
import com.euthopiar.core.util.TmdbBridge
import com.euthopiar.ui.components.formatImdbScoreValue
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.RottenTomatoesFresh
import com.euthopiar.ui.theme.RottenTomatoesRotten
import java.util.Locale
import kotlin.math.roundToInt

private enum class XRayTab(val label: String) {
    CAST("Cast"),
    INFO("Scene & Info"),
    STREAM("Stream")
}

private val XRayCyan = Color(0xFF56CCF2)
private val XRayGold = Color(0xFFF5C451)
private val XRayEmerald = Color(0xFF34D399)
private val XRayMuted = Color.White.copy(alpha = 0.62f)
private val XRayDim = Color.White.copy(alpha = 0.44f)
private val XRayCardBg = Color.White.copy(alpha = 0.055f)
private val XRayBorder = Color.White.copy(alpha = 0.10f)

/**
 * Prime Video–style X-Ray live in-player info drawer.
 * Lets users inspect starring cast & click any actor for full TMDB biography & known-for credits,
 * view current scene/episode info & plot overview, or inspect live stream technical telemetry
 * while the video continues playing behind the translucent glass drawer.
 */
@Composable
internal fun TvDrawerXRayContent(
    uiState: PlayerUiState,
    videoPictureSettings: VideoPictureSettings,
    closeFocusRequester: FocusRequester,
    onInteraction: () -> Unit
) {
    var activeTab by remember { mutableStateOf(XRayTab.CAST) }
    var selectedActor by remember { mutableStateOf<CastMember?>(null) }

    // Cold-launch TMDB fallback if playback started without preloaded cast/directors metadata.
    var fallbackCast by remember(uiState.mediaId) { mutableStateOf<List<CastMember>>(emptyList()) }
    var fallbackDirectors by remember(uiState.mediaId) { mutableStateOf<List<String>>(emptyList()) }
    var fallbackSynopsis by remember(uiState.mediaId) { mutableStateOf<String?>(null) }
    var isLoadingMeta by remember(uiState.mediaId) { mutableStateOf(false) }

    val effectiveCast = remember(uiState.cast, fallbackCast) {
        if (uiState.cast.isNotEmpty()) uiState.cast else fallbackCast
    }
    val effectiveDirectors = remember(uiState.directors, fallbackDirectors) {
        if (uiState.directors.isNotEmpty()) uiState.directors else fallbackDirectors
    }
    val effectiveSynopsis = uiState.synopsis?.takeIf { it.isNotBlank() } ?: fallbackSynopsis

    LaunchedEffect(uiState.mediaId, uiState.mediaType, uiState.cast.size) {
        if (uiState.cast.isEmpty() && uiState.mediaId.isNotBlank()) {
            isLoadingMeta = true
            try {
                val isTv = uiState.mediaType == MediaType.TV_SERIES || uiState.mediaType == MediaType.ANIME
                val enriched = TmdbBridge.fetchEnrichedDetails(
                    client = DohDns.metadataClient,
                    tmdbId = uiState.mediaId,
                    isTv = isTv,
                    providerName = uiState.providerName
                )
                if (enriched != null) {
                    fallbackCast = enriched.cast
                    fallbackDirectors = enriched.directors
                    fallbackSynopsis = enriched.synopsis
                }
            } catch (_: Throwable) {
            } finally {
                isLoadingMeta = false
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Segmented X-Ray Tabs (hidden when drilled into an actor bio spotlight)
        if (selectedActor == null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, XRayBorder, RoundedCornerShape(10.dp))
                    .padding(4.dp)
                    .focusProperties { up = closeFocusRequester }
            ) {
                XRayTab.entries.forEach { tab ->
                    val label = if (tab == XRayTab.CAST && effectiveCast.isNotEmpty()) {
                        "Cast (${effectiveCast.size.coerceAtMost(20)})"
                    } else {
                        tab.label
                    }
                    XRayTabPill(
                        label = label,
                        selected = activeTab == tab,
                        onClick = {
                            onInteraction()
                            activeTab = tab
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Main Animated Content Area
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val actor = selectedActor
            if (actor != null) {
                XRayActorSpotlightPane(
                    member = actor,
                    onBackToCast = {
                        onInteraction()
                        selectedActor = null
                    }
                )
            } else {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                    label = "xrayTabContent"
                ) { tab ->
                    when (tab) {
                        XRayTab.CAST -> XRayCastListPane(
                            cast = effectiveCast,
                            directors = effectiveDirectors,
                            isLoading = isLoadingMeta,
                            onSelectActor = { member ->
                                onInteraction()
                                selectedActor = member
                            }
                        )
                        XRayTab.INFO -> XRaySceneInfoPane(
                            uiState = uiState,
                            directors = effectiveDirectors,
                            synopsis = effectiveSynopsis
                        )
                        XRayTab.STREAM -> XRayStreamTelemetryPane(
                            uiState = uiState,
                            videoPictureSettings = videoPictureSettings
                        )
                    }
                }
            }
        }

        // Subtle shortcut footer
        Text(
            text = "Press X anytime to toggle X-Ray · Click any actor for bio & filmography",
            style = AppTypography.labelSmall.copy(fontSize = 11.sp),
            color = XRayDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun XRayTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = remember { RoundedCornerShape(7.dp) }
    val bg = when {
        selected -> Color.White
        hovered -> Color.White.copy(alpha = 0.08f)
        else -> Color.Transparent
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .background(bg, shape)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp)
    ) {
        Text(
            text = label,
            style = AppTypography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = if (selected) Color(0xFF0A0A0E) else Color.White.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun XRayCastListPane(
    cast: List<CastMember>,
    directors: List<String>,
    isLoading: Boolean,
    onSelectActor: (CastMember) -> Unit
) {
    val listState = rememberLazyListState()

    when {
        isLoading && cast.isEmpty() -> {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = XRayCyan,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "Loading cast & crew…",
                        style = AppTypography.labelMedium.copy(fontSize = 12.5.sp),
                        color = XRayMuted
                    )
                }
            }
        }
        cast.isEmpty() -> {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "Cast details aren't available for this title.",
                    style = AppTypography.bodySmall.copy(fontSize = 13.sp),
                    color = XRayMuted
                )
            }
        }
        else -> {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .tvVerticalScrollFeather(listState)
            ) {
                if (directors.isNotEmpty()) {
                    item(key = "xray_directors", contentType = "directors") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(XRayCardBg)
                                .border(1.dp, XRayBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = "DIRECTOR",
                                style = AppTypography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = XRayGold
                            )
                            Text(
                                text = directors.take(3).joinToString(" · "),
                                style = AppTypography.labelMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                items(
                    items = cast.take(20),
                    key = { "${it.id}_${it.name}" },
                    contentType = { "actor_row" }
                ) { member ->
                    XRayActorRow(member = member, onClick = { onSelectActor(member) })
                }
            }
        }
    }
}

@Composable
private fun XRayActorRow(
    member: CastMember,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val rowShape = remember { RoundedCornerShape(12.dp) }
    val bg = if (hovered) Color.White.copy(alpha = 0.11f) else XRayCardBg
    val borderColor = if (hovered) Color.White.copy(alpha = 0.24f) else XRayBorder

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(bg, rowShape)
            .border(1.dp, borderColor, rowShape)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        XRayActorAvatar(
            name = member.name,
            profileUrl = member.profileUrl,
            sizeDp = 48
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = member.name,
                style = AppTypography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val role = member.character?.trim()?.takeIf { it.isNotBlank() }
            if (role != null) {
                Text(
                    text = "as $role",
                    style = AppTypography.labelSmall.copy(fontSize = 12.sp),
                    color = XRayCyan.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = "Bio ›",
            style = AppTypography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = if (hovered) Color.White else XRayDim
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun XRayActorSpotlightPane(
    member: CastMember,
    onBackToCast: () -> Unit
) {
    var spotlight by remember(member.id, member.name) { mutableStateOf<TmdbBridge.PersonSpotlight?>(null) }
    var isLoading by remember(member.id, member.name) { mutableStateOf(true) }

    LaunchedEffect(member.id, member.name) {
        isLoading = true
        spotlight = try {
            val numericId = member.id.filter { it.isDigit() }.toIntOrNull() ?: -1
            TmdbBridge.fetchPersonSpotlight(
                personId = numericId,
                personName = member.name
            )
        } catch (_: Throwable) {
            null
        }
        isLoading = false
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Back to Cast button
        val backInteraction = remember { MutableInteractionSource() }
        val backHovered by backInteraction.collectIsHoveredAsState()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = if (backHovered) 0.14f else 0.07f))
                .border(1.dp, XRayBorder, RoundedCornerShape(8.dp))
                .pointerHoverIcon(PointerIcon.Hand)
                .hoverable(backInteraction)
                .clickable(interactionSource = backInteraction, indication = null, onClick = onBackToCast)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = LucideIcons.ArrowBack,
                contentDescription = "Back to Cast",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "All Cast",
                style = AppTypography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                color = Color.White
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            // Actor Header Card
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(XRayCardBg)
                    .border(1.dp, XRayBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                XRayActorAvatar(
                    name = member.name,
                    profileUrl = spotlight?.profileUrl ?: member.profileUrl,
                    sizeDp = 72
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = spotlight?.name ?: member.name,
                        style = AppTypography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    member.character?.takeIf { it.isNotBlank() }?.let { role ->
                        Text(
                            text = "Playing $role",
                            style = AppTypography.labelSmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                            color = XRayCyan,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val facts = listOfNotNull(
                        spotlight?.knownForDepartment?.takeIf { it.isNotBlank() },
                        spotlight?.birthday?.takeIf { it.isNotBlank() }?.let { "Born $it" }
                    ).joinToString(" · ")
                    if (facts.isNotBlank()) {
                        Text(
                            text = facts,
                            style = AppTypography.labelSmall.copy(fontSize = 11.5.sp),
                            color = XRayMuted,
                            maxLines = 2
                        )
                    }
                    spotlight?.placeOfBirth?.takeIf { it.isNotBlank() }?.let { place ->
                        Text(
                            text = place,
                            style = AppTypography.labelSmall.copy(fontSize = 11.sp),
                            color = XRayDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (isLoading) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp)
                ) {
                    CircularProgressIndicator(
                        color = XRayCyan,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(24.dp)
                    )
                }
            } else {
                val knownFor = spotlight?.knownForTitles.orEmpty()
                if (knownFor.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            text = "KNOWN FOR",
                            style = AppTypography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = XRayGold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            knownFor.take(6).forEach { credit ->
                                Text(
                                    text = credit,
                                    style = AppTypography.labelSmall.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                                    color = Color.White.copy(alpha = 0.88f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .border(1.dp, XRayBorder, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "BIOGRAPHY",
                        style = AppTypography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = XRayDim
                    )
                    Text(
                        text = spotlight?.biography?.takeIf { it.isNotBlank() }
                            ?: "No biography is available for ${member.name} yet.",
                        style = AppTypography.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.5.sp),
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun XRaySceneInfoPane(
    uiState: PlayerUiState,
    directors: List<String>,
    synopsis: String?
) {
    val imdb = remember(uiState.rating) { formatImdbScoreValue(uiState.rating) }
    val epSubtitle = remember(uiState.seasonNumber, uiState.episodeNumber, uiState.episodeTitle) {
        buildEpisodeSubtitleLine(uiState)
    }
    val progressFrac = if (uiState.durationMs > 0L) {
        (uiState.currentPositionMs.toFloat() / uiState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Title & Poster Card
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(XRayCardBg)
                .border(1.dp, XRayBorder, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            val poster = uiState.posterUrl?.takeIf { it.isNotBlank() } ?: uiState.backdropUrl
            if (!poster.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(poster)
                        .size(200, 300)
                        .precision(Precision.INEXACT)
                        .build(),
                    contentDescription = uiState.mediaTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(66.dp)
                        .height(98.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1A1A22))
                        .border(1.dp, XRayBorder, RoundedCornerShape(8.dp))
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = uiState.mediaTitle.ifBlank { "Now Playing" },
                    style = AppTypography.titleMedium.copy(
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (epSubtitle.isNotBlank()) {
                    Text(
                        text = epSubtitle,
                        style = AppTypography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = XRayCyan,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (!imdb.isNullOrBlank()) {
                        XRayBadge("★ $imdb", XRayGold, XRayGold.copy(alpha = 0.14f))
                    }
                    uiState.rottenTomatoesRating?.takeIf { it.isNotBlank() }?.let { rt ->
                        val score = rt.filter { it.isDigit() }.toIntOrNull()
                        val c = if (score != null && score < 60) RottenTomatoesRotten else RottenTomatoesFresh
                        XRayBadge("RT $rt", c, c.copy(alpha = 0.14f))
                    }
                    uiState.releaseYear?.let { XRayBadge(it.toString()) }
                    uiState.runtimeLabel?.takeIf { it.isNotBlank() }?.let { XRayBadge(it) }
                    uiState.contentRating?.takeIf { it.isNotBlank() }?.let { XRayBadge(it) }
                }
            }
        }

        // Live Scene Progress Card
        if (uiState.durationMs > 0L) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(XRayCardBg)
                    .border(1.dp, XRayBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (uiState.isPlaying) "IN THIS SCENE" else "PAUSED AT",
                        style = AppTypography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = XRayEmerald
                    )
                    Text(
                        text = "${formatXRayTime(uiState.currentPositionMs)} / ${formatXRayTime(uiState.durationMs)} (${(progressFrac * 100f).roundToInt()}%)",
                        style = AppTypography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFrac)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(XRayCyan)
                    )
                }
            }
        }

        // Directors & Genres
        if (directors.isNotEmpty() || uiState.genres.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                if (directors.isNotEmpty()) {
                    Text(
                        text = "Directed by ${directors.take(3).joinToString(", ")}",
                        style = AppTypography.labelMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                if (uiState.genres.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.genres.take(6).forEach { genre ->
                            XRayBadge(genre)
                        }
                    }
                }
            }
        }

        // Synopsis / Overview
        if (!synopsis.isNullOrBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (uiState.episodeTitle != null) "EPISODE OVERVIEW" else "STORYLINE",
                    style = AppTypography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = XRayDim
                )
                Text(
                    text = synopsis,
                    style = AppTypography.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.5.sp),
                    color = Color.White.copy(alpha = 0.84f)
                )
            }
        }

        // Up Next Episode Peek
        uiState.upNextEpisode?.let { next ->
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(XRayCardBg)
                    .border(1.dp, XRayBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = "UP NEXT · S${next.seasonNumber.toString().padStart(2, '0')}E${next.episodeNumber.toString().padStart(2, '0')}",
                    style = AppTypography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = XRayGold
                )
                Text(
                    text = next.title.ifBlank { "Episode ${next.episodeNumber}" },
                    style = AppTypography.labelLarge.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                next.description?.takeIf { it.isNotBlank() }?.let { desc ->
                    Text(
                        text = desc,
                        style = AppTypography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.5.sp),
                        color = XRayMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun XRayStreamTelemetryPane(
    uiState: PlayerUiState,
    videoPictureSettings: VideoPictureSettings
) {
    val server = uiState.selectedServer
    val fmt = uiState.mediaFormatInfo
    val transport = server?.let { resolveServerTransportBadge(it) } ?: "DIRECT"
    val resolution = fmt.resolutionBadge?.takeIf { it.isNotBlank() }
        ?: server?.let { formatResolutionBadge(it) }
        ?: uiState.selectedQuality.label
    val dynamicRange = fmt.dynamicRangeBadge?.takeIf { it.isNotBlank() }
        ?: server?.hdrType?.takeIf { it.isNotBlank() }?.uppercase(Locale.US)
        ?: "SDR"
    val audio = fmt.audioBadge?.takeIf { it.isNotBlank() }
        ?: server?.audioFormat?.takeIf { it.isNotBlank() }
        ?: uiState.selectedAudioTrack.displayName

    val rows = listOfNotNull(
        "Source" to (server?.let { formatTvServerPrimaryTitle(it) } ?: uiState.providerName),
        "Transport" to transport,
        "Resolution" to resolution,
        "Dynamic Range" to dynamicRange,
        "Audio" to audio,
        server?.codec?.takeIf { it.isNotBlank() }?.let { "Video Codec" to it.uppercase(Locale.US) },
        server?.size?.takeIf { it.isNotBlank() }?.let { "File Size" to it },
        server?.latencyMs?.takeIf { it > 0L }?.let { "Server Ping" to "${it} ms" },
        "Playback Speed" to "${uiState.playbackSpeed}x",
        "Video Filter" to videoPictureSettings.preset.label,
        "Ambient Glow" to if (videoPictureSettings.ambientGlowEnabled) {
            "On (${(videoPictureSettings.ambientGlowIntensity * 100f).roundToInt()}%)"
        } else {
            "Off"
        }
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        rows.forEach { (label, value) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(XRayCardBg)
                    .border(1.dp, XRayBorder, RoundedCornerShape(9.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = label,
                    style = AppTypography.labelSmall.copy(fontSize = 12.sp),
                    color = XRayMuted
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = value,
                    style = AppTypography.labelSmall.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun XRayActorAvatar(
    name: String,
    profileUrl: String?,
    sizeDp: Int
) {
    val initials = remember(name) {
        name.trim().split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "?" }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color(0xFF1D1D27))
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
    ) {
        if (!profileUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(profileUrl)
                    .size(sizeDp * 2, sizeDp * 2)
                    .precision(Precision.INEXACT)
                    .build(),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                style = AppTypography.labelMedium.copy(
                    fontSize = (sizeDp * 0.30f).sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun XRayBadge(
    text: String,
    textColor: Color = Color.White.copy(alpha = 0.80f),
    bgColor: Color = Color.White.copy(alpha = 0.08f)
) {
    Text(
        text = text,
        style = AppTypography.labelSmall.copy(
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum"
        ),
        color = textColor,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bgColor)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

private fun formatXRayTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) {
        "%d:%02d:%02d".format(Locale.US, h, m, s)
    } else {
        "%02d:%02d".format(Locale.US, m, s)
    }
}
