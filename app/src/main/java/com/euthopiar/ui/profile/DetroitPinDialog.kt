package com.euthopiar.ui.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import dev.chrisbanes.haze.HazeState

private enum class PinStep {
    ENTER_NEW,
    CONFIRM_NEW,
}

/**
 * 2-Step PIN Setup Dialog aligned with the Euthopiar frosted glass TV PIN studio.
 */
@Composable
fun DetroitPinDialog(
    onDismissRequest: () -> Unit,
    onPinConfirmed: (String) -> Unit,
    hazeState: HazeState? = null,
) {
    var step by remember { mutableStateOf(PinStep.ENTER_NEW) }
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val haptic = LocalHapticFeedback.current
    val currentEntered = if (step == PinStep.ENTER_NEW) firstPin else confirmPin

    fun onDigitPress(digit: String) {
        if (isError) {
            isError = false
            errorMessage = null
        }
        val activeInput = if (step == PinStep.ENTER_NEW) firstPin else confirmPin
        if (activeInput.length < 4) {
            val updated = activeInput + digit
            if (step == PinStep.ENTER_NEW) {
                firstPin = updated
                if (updated.length == 4) step = PinStep.CONFIRM_NEW
            } else {
                confirmPin = updated
                if (updated.length == 4) {
                    runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                    if (updated == firstPin) {
                        onPinConfirmed(updated)
                    } else {
                        isError = true
                        errorMessage = "PINs do not match. Try again."
                        firstPin = ""
                        confirmPin = ""
                        step = PinStep.ENTER_NEW
                    }
                }
            }
        }
    }

    fun onBackspacePress() {
        if (isError) {
            isError = false
            errorMessage = null
        }
        if (step == PinStep.ENTER_NEW) {
            if (firstPin.isNotEmpty()) firstPin = firstPin.dropLast(1)
        } else if (confirmPin.isNotEmpty()) {
            confirmPin = confirmPin.dropLast(1)
        } else {
            step = PinStep.ENTER_NEW
        }
    }

    PinGlassModalShell(
        onDismissRequest = onDismissRequest,
        onDigitInput = ::onDigitPress,
        onBackspaceInput = ::onBackspacePress,
        onClearAll = {
            if (step == PinStep.ENTER_NEW) firstPin = "" else confirmPin = ""
            isError = false
            errorMessage = null
        },
        enteredLength = currentEntered.length,
        isError = isError,
        errorMessage = errorMessage,
        hazeState = hazeState,
        headerContent = {
            PinSetupStepIndicator(currentStep = if (step == PinStep.ENTER_NEW) 1 else 2)
            Spacer(modifier = Modifier.height(10.dp))
            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn().togetherWith(fadeOut()) },
                label = "PinStepAnim",
            ) { currentStep ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (currentStep == PinStep.ENTER_NEW) "Set 4-Digit PIN" else "Confirm PIN",
                        style = EuthopiarGlassTokens.HeaderTitle,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (currentStep == PinStep.ENTER_NEW) {
                            "Create a PIN to protect this profile"
                        } else {
                            "Re-enter the 4-digit PIN to confirm"
                        },
                        style = EuthopiarGlassTokens.HeaderSubtitle,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    )
}
