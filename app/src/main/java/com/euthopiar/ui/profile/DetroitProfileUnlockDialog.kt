package com.euthopiar.ui.profile

import androidx.compose.runtime.Composable
import com.euthopiar.data.profile.UserProfile
import com.euthopiar.ui.theme.LocalAmoledMode
import dev.chrisbanes.haze.HazeState

/**
 * Cold-start profile unlock modal delegating to the unified [PinChallengeDialog].
 */
@Composable
fun DetroitProfileUnlockDialog(
    profile: UserProfile,
    onDismissRequest: () -> Unit,
    onUnlocked: () -> Unit,
    onSwitchProfileClick: (() -> Unit)? = null,
    hazeState: HazeState? = null,
    isAmoled: Boolean = LocalAmoledMode.current,
) {
    PinChallengeDialog(
        profile = profile,
        onDismissRequest = onDismissRequest,
        onSuccess = onUnlocked,
        hazeState = hazeState,
        isAmoled = isAmoled,
        subtitle = "Enter 4-digit PIN to access",
        onSwitchProfileClick = onSwitchProfileClick,
    )
}
