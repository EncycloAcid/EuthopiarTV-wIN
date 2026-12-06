package dev.chrisbanes.haze

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** `rememberHazeState()` from Haze 1.6+, for the Haze 1.5 line that matches Compose Multiplatform 1.7. */
@Composable
fun rememberHazeState(): HazeState = remember { HazeState() }
