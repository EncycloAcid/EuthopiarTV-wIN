package androidx.compose.foundation.layout

import androidx.compose.runtime.Composable

/** Desktop has no on-screen keyboard. */
val WindowInsets.Companion.isImeVisible: Boolean
    @Composable get() = false
