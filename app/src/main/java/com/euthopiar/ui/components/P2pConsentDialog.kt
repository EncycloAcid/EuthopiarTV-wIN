package com.euthopiar.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.euthopiar.ui.icons.LucideIcons
import dev.chrisbanes.haze.HazeState

/**
 * Frosted-glass Peer-to-Peer swarm notice dialog.
 * Wraps [EuthopiarGlassDialog] to inform users about decentralized torrent streaming.
 */
@Composable
fun P2pConsentDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    title: String = "P2P Swarm Notice",
    message: String = "Peer-to-peer streaming shares video segments directly with peers while playing.",
    confirmText: String = "Proceed",
    dismissText: String = "Cancel",
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    disableWindowBlur: Boolean = false
) {
    EuthopiarGlassDialog(
        title = title,
        message = message,
        confirmText = confirmText,
        dismissText = dismissText,
        icon = LucideIcons.Share,
        modifier = modifier,
        hazeState = hazeState,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        onDismissRequest = onDismiss,
        disableWindowBlur = disableWindowBlur
    )
}
