package com.euthopiar.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Which main navigation chrome the app uses. Android TV keeps its side rail and look; the
 * desktop build replaces this file (desktop/src/main/kotlin, same path) to switch on its own.
 */
object NavChrome {
    /** Desktop look: dense rows, squared buttons, the desktop home layout. */
    const val desktopChrome: Boolean = false
    /** A top navigation bar ([TopNavBar]) instead of the side rail. */
    const val useTopBar: Boolean = false
    /** A slim launcher-style rail ([LauncherRail]) with recents, and the launcher home layout. */
    const val useLauncherRail: Boolean = false
    /** Live GPU backdrop blur via Haze. Disabled on desktop where Skia offscreen blur layers hurt frame pacing. */
    const val useLiveBlur: Boolean = true
    var isWindowFullscreen: Boolean by mutableStateOf(false)
    var onToggleWindowFullscreen: () -> Unit = {}
}
