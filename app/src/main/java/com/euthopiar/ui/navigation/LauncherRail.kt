package com.euthopiar.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.size.Size
import com.euthopiar.data.profile.ProfileManager
import com.euthopiar.ui.components.AppAsyncImage
import com.euthopiar.ui.profile.ProfileAvatarImage

private val RailBackground = Color(0xFF0A0A0A)
private val RailGroup = Color(0xFF161616)
private val RailDivider = Color.White.copy(alpha = 0.06f)
private val LauncherNavTabs = listOf(NavTab.HOME, NavTab.SEARCH, NavTab.LIBRARY)

private fun downscaleRailThumb(url: String?): String? {
    if (url.isNullOrBlank() || !url.contains("image.tmdb.org/t/p/")) return url
    return url
        .replace("/t/p/original/", "/t/p/w185/")
        .replace("/t/p/w1280/", "/t/p/w185/")
        .replace("/t/p/w780/", "/t/p/w185/")
        .replace("/t/p/w500/", "/t/p/w185/")
}

/**
 * Launcher-style desktop rail: the profile avatar at the top, recently watched titles as
 * thumbnails in the middle, then Home, Search and My List as square buttons.
 */
@Composable
fun LauncherRail(
    currentRoute: String,
    onTabSelected: (NavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val route = normalizeNavTabRoute(currentRoute)
    val context = LocalContext.current
    val profileManager = remember(context) { ProfileManager.getInstance(context) }
    val activeProfile by profileManager.activeProfile.collectAsState()
    val recents by DesktopChromeState.recents

    Box(
        modifier
            .width(DesktopChromeState.railWidth)
            .fillMaxHeight()
            .background(RailBackground)
    ) {
        Box(Modifier.align(Alignment.CenterEnd).width(1.dp).fillMaxHeight().background(RailDivider))

        // Profile
        RailButton(
            selected = route == NavTab.PROFILE.route,
            shape = CircleShape,
            onClick = { onTabSelected(NavTab.PROFILE) },
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp).size(56.dp),
        ) {
            ProfileAvatarImage(
                avatarId = activeProfile.avatarId, size = 44.dp, borderWidth = 0.dp,
                contentDescription = "Profile: ${activeProfile.name}",
            )
        }

        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (recents.isNotEmpty()) {
                Column(
                    Modifier.clip(RoundedCornerShape(10.dp)).background(RailGroup).padding(5.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    recents.take(4).forEach { item ->
                        RailButton(
                            selected = false,
                            shape = RoundedCornerShape(7.dp),
                            onClick = { DesktopChromeState.onRecentSelected(item) },
                            modifier = Modifier.size(54.dp),
                        ) {
                            val thumbUrl = remember(item.posterUrl, item.backdropUrl) {
                                downscaleRailThumb(item.posterUrl ?: item.backdropUrl)
                            }
                            AppAsyncImage(
                                model = thumbUrl,
                                contentDescription = "Resume ${item.title}",
                                titleForFallback = item.title,
                                targetSize = Size(128, 128),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
            Column(
                Modifier.clip(RoundedCornerShape(10.dp)).background(RailGroup).padding(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LauncherNavTabs.forEach { tab ->
                    val selected = route == tab.route
                    RailButton(
                        selected = selected,
                        shape = RoundedCornerShape(7.dp),
                        onClick = { onTabSelected(tab) },
                        modifier = Modifier.size(54.dp),
                    ) {
                        Icon(
                            tab.iconSet.forState(selected),
                            contentDescription = if (tab == NavTab.LIBRARY) "My List" else tab.title,
                            tint = if (selected) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.82f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RailButton(
    selected: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val bgState = animateColorAsState(
        when {
            selected -> Color.White
            hovered || focused -> Color.White.copy(alpha = 0.10f)
            else -> Color.Transparent
        },
        animationSpec = tween(140), label = "railButtonBg",
    )
    val border = if ((hovered || focused) && !selected) Color.White.copy(alpha = 0.55f) else Color.Transparent
    Box(
        modifier
            .clip(shape)
            .drawBehind { drawRect(bgState.value) }
            .border(1.dp, border, shape)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}
