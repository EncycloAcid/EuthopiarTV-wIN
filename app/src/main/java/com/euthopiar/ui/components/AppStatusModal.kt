package com.euthopiar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import dev.chrisbanes.haze.HazeState

/**
 * Monochrome frosted-glass status modal supporting optional busy progress state,
 * >= 16sp typography, 48dp CircleShape pill actions, and blur-safe TV dismissal.
 */
@Composable
fun AppStatusModal(
    title: String,
    message: String,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    isBusy: Boolean = false,
    destructive: Boolean = false,
    confirmText: String = "OK",
    dismissText: String? = null,
    onConfirm: () -> Unit = {},
    onDismiss: () -> Unit = {},
    hazeState: HazeState? = null,
    disableWindowBlur: Boolean = false
) {
    if (!isVisible) return

    EuthopiarGlassDialog(
        title = title,
        message = message,
        confirmText = confirmText,
        dismissText = dismissText,
        isDestructive = destructive,
        itemPreview = if (isBusy) {
            {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Please wait...",
                        style = AppTypography.bodyMedium.copy(
                            color = EuthopiarGlassTokens.TextWhite82
                        )
                    )
                }
            }
        } else {
            null
        },
        modifier = modifier,
        hazeState = hazeState,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        onDismissRequest = onDismiss,
        disableWindowBlur = disableWindowBlur,
        dismissOnBackPress = !isBusy,
        dismissOnClickOutside = !isBusy,
        confirmEnabled = !isBusy
    )
}
