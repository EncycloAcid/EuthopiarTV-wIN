package com.euthopiar.ui.navigation

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.dp
import com.euthopiar.data.local.PlaybackHistoryEntity

/**
 * State the home screen shares with the desktop navigation chrome ([TopNavBar], [LauncherRail]):
 * its category links, scroll position and recently watched titles.
 */
object DesktopChromeState {
    val homeCategories = mutableStateOf<List<String>>(emptyList())
    val selectedHomeCategory = mutableIntStateOf(0)
    @Volatile var onHomeCategorySelected: (Int) -> Unit = {}
    /** True once the home feed has scrolled past the top. */
    val contentScrolled = mutableStateOf(false)

    /** Recently watched titles shown as thumbnails in the launcher rail. */
    val recents = mutableStateOf<List<PlaybackHistoryEntity>>(emptyList())
    @Volatile var onRecentSelected: (PlaybackHistoryEntity) -> Unit = {}

    val height = 68.dp
    val sideMargin = 56.dp
    val railWidth = 88.dp
}
