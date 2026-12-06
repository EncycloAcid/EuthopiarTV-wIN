package androidx.compose.foundation

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

/** Android's overscroll glow/stretch config; desktop has no overscroll effect, so it is inert. */
val LocalOverscrollConfiguration: ProvidableCompositionLocal<Any?> = staticCompositionLocalOf { null }
