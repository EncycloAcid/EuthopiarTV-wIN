package com.euthopiar.ui.longpress

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.navigation.LocalNavbarVisible

/**
 * TV entry point for content card quick actions, delegating directly to [TvMediaQuickActionsDialog]
 * while hiding the navigation rail and suspending background route focus restoration.
 */
@Composable
fun LongPressHost(
    item: SheetItem,
    @Suppress("UNUSED_PARAMETER") style: LongPressSheetStyle,
    actions: SheetActions,
    onDismiss: () -> Unit,
    @Suppress("UNUSED_PARAMETER") modifier: Modifier = Modifier
) {
    val navbarVisible = LocalNavbarVisible.current
    DisposableEffect(Unit) {
        navbarVisible.value = false
        onDispose {
            navbarVisible.value = true
        }
    }

    CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
        TvMediaQuickActionsDialog(
            item = item,
            actions = actions,
            onDismiss = onDismiss
        )
    }
}
