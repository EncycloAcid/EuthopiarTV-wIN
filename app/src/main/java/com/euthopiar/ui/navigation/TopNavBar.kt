package com.euthopiar.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.R
import com.euthopiar.data.profile.ProfileManager
import com.euthopiar.ui.profile.ProfileAvatarImage
import com.euthopiar.ui.theme.Accent

/** State the home screen shares with the [TopNavBar]: its category links and the scroll position. */
object TopNavState {
    val homeCategories = mutableStateOf<List<String>>(emptyList())
    val selectedHomeCategory = mutableIntStateOf(0)
    @Volatile var onHomeCategorySelected: (Int) -> Unit = {}
    /** True once the home feed has scrolled past the top: the bar turns solid. */
    val contentScrolled = mutableStateOf(false)

    val height = 68.dp
    val sideMargin = 56.dp
}

/**
 * Streaming-style top navigation for desktop: brand on the left, then text links (Home, the home
 * categories, My List), search and the profile avatar on the right. Transparent over the hero,
 * solid once content scrolls underneath.
 */
@Composable
fun TopNavBar(
    currentRoute: String,
    onTabSelected: (NavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val route = normalizeNavTabRoute(currentRoute)
    val onHome = route == NavTab.HOME.route
    val categories by TopNavState.homeCategories
    val selectedCategory by TopNavState.selectedHomeCategory
    val scrolled by TopNavState.contentScrolled
    val solid = scrolled || !onHome
    val bg by animateColorAsState(
        if (solid) Color(0xFF141414) else Color.Transparent,
        animationSpec = tween(250), label = "topNavBg",
    )
    val context = LocalContext.current
    val profileManager = remember(context) { ProfileManager.getInstance(context) }
    val activeProfile by profileManager.activeProfile.collectAsState()

    Box(
        modifier
            .fillMaxWidth()
            .height(TopNavState.height)
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent)))
            .background(bg)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = TopNavState.sideMargin).align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.clip(RoundedCornerShape(4.dp)).clickable { onTabSelected(NavTab.HOME); TopNavState.onHomeCategorySelected(0) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(painterResource(R.drawable.euthopiar_logo_e), contentDescription = null, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "EUTHOPIAR", color = Accent, fontSize = 24.sp, fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp,
                )
            }
            Spacer(Modifier.width(40.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                // "Home" is the first home category ("All"); the rest are the remaining categories.
                NavLink("Home", selected = onHome && selectedCategory == 0) {
                    onTabSelected(NavTab.HOME); TopNavState.onHomeCategorySelected(0)
                }
                categories.drop(1).forEachIndexed { i, label ->
                    NavLink(label, selected = onHome && selectedCategory == i + 1) {
                        onTabSelected(NavTab.HOME); TopNavState.onHomeCategorySelected(i + 1)
                    }
                }
                NavLink("My List", selected = route == NavTab.LIBRARY.route) { onTabSelected(NavTab.LIBRARY) }
            }
            Spacer(Modifier.weight(1f))
            IconLink(selected = route == NavTab.SEARCH.route, onClick = { onTabSelected(NavTab.SEARCH) }) { tint ->
                Icon(NavTab.SEARCH.iconSet.forState(false), contentDescription = "Search", tint = tint, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(20.dp))
            IconLink(selected = route == NavTab.PROFILE.route, onClick = { onTabSelected(NavTab.PROFILE) }) { _ ->
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(4.dp))) {
                    ProfileAvatarImage(
                        avatarId = activeProfile.avatarId, size = 34.dp, borderWidth = 0.dp,
                        contentDescription = "Profile: ${activeProfile.name}",
                    )
                }
            }
        }
    }
}

@Composable
private fun NavLink(label: String, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val color by animateColorAsState(
        when {
            selected -> Color.White
            hovered || focused -> Color(0xFFB3B3B3)
            else -> Color(0xFFE5E5E5)
        },
        animationSpec = tween(150), label = "navLink",
    )
    Text(
        label,
        color = color,
        fontSize = 15.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
    )
}

@Composable
private fun IconLink(selected: Boolean, onClick: () -> Unit, content: @Composable (Color) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val tint = if (selected || hovered) Color.White else Color(0xFFE5E5E5)
    Box(
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) { content(tint) }
}
