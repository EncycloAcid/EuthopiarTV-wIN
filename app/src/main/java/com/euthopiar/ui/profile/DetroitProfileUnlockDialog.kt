package com.euthopiar.ui.profile

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.euthopiar.data.profile.UserProfile
import com.euthopiar.data.profile.hashPin
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.LocalAmoledMode
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

/**
 * Profile Unlock PIN Dialog matching Euthopiar frosted glass TV design language.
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
    var enteredPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var pendingErrorClear by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(pendingErrorClear) {
        if (pendingErrorClear) {
            delay(260L)
            enteredPin = ""
            pendingErrorClear = false
        }
    }

    fun onDigitPress(digit: String) {
        if (pendingErrorClear) {
            pendingErrorClear = false
            enteredPin = ""
        }
        if (isError) {
            isError = false
            errorMessage = null
        }
        if (enteredPin.length < 4) {
            val updated = enteredPin + digit
            enteredPin = updated
            if (updated.length == 4) {
                val isValid = when {
                    !profile.pinHash.isNullOrBlank() -> hashPin(updated) == profile.pinHash
                    !profile.pin.isNullOrBlank() -> updated == profile.pin
                    else -> false
                }
                runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                if (isValid) {
                    onUnlocked()
                } else {
                    isError = true
                    errorMessage = "Wrong PIN. Try again."
                    pendingErrorClear = true
                }
            }
        }
    }

    fun onBackspacePress() {
        if (pendingErrorClear) {
            pendingErrorClear = false
            enteredPin = ""
        }
        if (isError) {
            isError = false
            errorMessage = null
        }
        if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
    }

    PinGlassModalShell(
        onDismissRequest = onDismissRequest,
        onDigitInput = ::onDigitPress,
        onBackspaceInput = ::onBackspacePress,
        onClearAll = {
            enteredPin = ""
            isError = false
            errorMessage = null
        },
        enteredLength = enteredPin.length,
        isError = isError,
        errorMessage = errorMessage,
        hazeState = hazeState,
        isAmoled = isAmoled,
        headerContent = {
            DetroitProfileUnlockHeader(profile = profile)
        },
        footerContent = { requestDismiss ->
            if (onSwitchProfileClick != null) {
                PinModalActionButton(
                    text = "Switch Profile",
                    onClick = onSwitchProfileClick,
                    blockLeftEdge = true
                )
            }
            PinModalActionButton(
                text = "Cancel",
                onClick = requestDismiss,
                isFooterFocusEntry = true,
                routeRightToKeypad = true,
                blockLeftEdge = onSwitchProfileClick == null
            )
        }
    )
}

@Composable
private fun DetroitProfileUnlockHeader(profile: UserProfile) {
    AvatarWithThinRing(
        avatarId = profile.avatarId,
        avatarSize = 56.dp,
        ringGap = 4.dp,
        ringBorderWidth = 0.5.dp,
        ringColor = Color.White.copy(alpha = 0.25f)
    )
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = profile.name,
        style = EuthopiarGlassTokens.HeaderTitle,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = "Enter 4-digit PIN to access",
        style = EuthopiarGlassTokens.HeaderSubtitle,
        textAlign = TextAlign.Center,
    )
}
