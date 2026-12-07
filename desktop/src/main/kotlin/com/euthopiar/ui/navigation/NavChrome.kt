package com.euthopiar.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Desktop: the launcher layout (slim rail with recents, right-aligned hero, featured grid). */
object NavChrome {
    const val desktopChrome: Boolean = true
    const val useTopBar: Boolean = false
    const val useLauncherRail: Boolean = true
    const val useLiveBlur: Boolean = false
    var isWindowFullscreen: Boolean by mutableStateOf(false)
    var onToggleWindowFullscreen: () -> Unit = {}
}
