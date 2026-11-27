package com.euthopiar.ui.theme

import android.os.SystemClock
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

/**
 * Standardized physics and motion tokens with critically damped springs and responsive D-pad curves.
 */
object EuthopiarMotionTokens {
    // 1. Tactile Press Feedback & Focus Scale
    const val MediaCardFocusScale = 1.07f
    const val ControlFocusScale = 1.04f
    const val KeyPressRecoilScale = 0.965f
    const val PressScaleLarge = 0.965f
    const val PressScaleCompact = 0.97f

    val SpringPress = spring<Float>(
        dampingRatio = 0.92f,
        stiffness = 560f
    )

    val SpringFocus = spring<Float>(
        dampingRatio = 0.90f,
        stiffness = 460f
    )

    // 2. Spatial Navigation & Screen Pushes (Organic screen travel with exit parallax)
    val SpringSpatial = spring<IntOffset>(
        dampingRatio = 0.90f,
        stiffness = 380f
    )
    const val ExitParallaxFraction = 0.25f

    // 3. Fluid Toggles & Stepper Snap
    val SpringToggleKnob = spring<Dp>(
        dampingRatio = 0.88f,
        stiffness = 480f
    )

    // 4. Dialog, Sheet & Popover Emergence
    val SpringDialogScale = spring<Float>(
        dampingRatio = 0.92f,
        stiffness = 480f
    )
    const val DialogInitialScale = 0.94f

    // 5. Expandable Content Accordions
    val SpringAccordion = spring<IntOffset>(
        dampingRatio = 0.90f,
        stiffness = 380f
    )

    // 6. Micro Interactions, Sheets & Snappy Sliders
    val SpringMicro = spring<Float>(
        dampingRatio = 0.90f,
        stiffness = 600f
    )
    val SpringSheet = spring<Float>(
        dampingRatio = 0.90f,
        stiffness = 450f
    )
    val SpringSnappy = spring<Float>(
        dampingRatio = 0.90f,
        stiffness = 500f
    )
}

object Motion {
    const val DurationMicro = 120
    const val DurationStandard = 220
    const val DurationEmphasized = 360
    const val DurationSharedElement = 500
    const val DurationHero = 500
    const val DurationHudExit = 160

    val StandardEasing = FastOutSlowInEasing
    val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EasingExit = CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)
}

val AppleDecelCurve = CubicBezierEasing(0.12f, 0.98f, 0.24f, 1.0f)
val HudEnterEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
val HudExitEasing = CubicBezierEasing(0.0f, 0.0f, 0.2f, 1.0f)

/**
 * Tactile spring press scale with asymmetric physics (damped squeeze on press, lively overshoot on release).
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = EuthopiarMotionTokens.PressScaleLarge
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) pressedScale else 1f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringPress,
        label = "pressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

val LocalReduceMotion = compositionLocalOf { false }
val LocalAmoledMode = compositionLocalOf { false }

/**
 * Standard pressable modifier supporting both pointer press and TV D-pad key recoil
 * (scale 0.965, critically damped spring, haptics, and Role.Button semantics).
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.pressable(
    enabled: Boolean = true,
    scaleDown: Float = EuthopiarMotionTokens.PressScaleLarge,
    pressedAlpha: Float = 1.0f,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    interactionSource: MutableInteractionSource? = null,
    debounceIntervalMs: Long = 300L,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    var isPointerPressed by remember { mutableStateOf(false) }
    var isKeyPressed by remember { mutableStateOf(false) }
    val isPressed = isPointerPressed || isKeyPressed

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reduceMotion) scaleDown else 1f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringPress,
        label = "pressScale"
    )

    val alpha by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reduceMotion) pressedAlpha else 1f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringPress,
        label = "pressAlpha"
    )

    val actualInteractionSource = interactionSource ?: remember { MutableInteractionSource() }

    val lastClickTime = remember { longArrayOf(-100000L) }
    val debouncedOnClick = remember(onClick, debounceIntervalMs) {
        {
            val now = SystemClock.elapsedRealtime()
            if (debounceIntervalMs <= 0L || now - lastClickTime[0] >= debounceIntervalMs) {
                lastClickTime[0] = now
                onClick()
            }
        }
    }

    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = actualInteractionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClickLabel = onClickLabel,
            onLongClick = onLongClick,
            onClick = debouncedOnClick
        )
    } else {
        Modifier.clickable(
            interactionSource = actualInteractionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClickLabel = onClickLabel,
            onClick = debouncedOnClick
        )
    }

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
        .onFocusChanged { focusState ->
            if (!focusState.hasFocus) {
                isKeyPressed = false
            }
        }
        .onPreviewKeyEvent { event ->
            if (!enabled) return@onPreviewKeyEvent false
            val isActivateKey = event.key == Key.DirectionCenter ||
                event.key == Key.Enter ||
                event.key == Key.NumPadEnter
            if (!isActivateKey) return@onPreviewKeyEvent false
            when (event.type) {
                KeyEventType.KeyDown -> {
                    if (!isKeyPressed) {
                        isKeyPressed = true
                        try {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        } catch (_: Throwable) {}
                    }
                    false
                }
                KeyEventType.KeyUp -> {
                    isKeyPressed = false
                    false
                }
                else -> false
            }
        }
        .then(clickModifier)
        .pointerInput(enabled) {
            if (!enabled) {
                isPointerPressed = false
                isKeyPressed = false
                return@pointerInput
            }
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                isPointerPressed = true
                try {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                } catch (_: Throwable) {}
                waitForUpOrCancellation()
                isPointerPressed = false
            }
        }
}

/**
 * Tactile spring physics dedicated to primary Play buttons, delegating to [pressable]
 * for unified pointer and TV D-pad recoil, haptics, and Role.Button semantics.
 */
fun Modifier.playButtonSpringPress(
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    debounceIntervalMs: Long = 300L,
    onClick: () -> Unit
): Modifier = pressable(
    enabled = enabled,
    scaleDown = EuthopiarMotionTokens.PressScaleLarge,
    role = role,
    onClickLabel = onClickLabel,
    debounceIntervalMs = debounceIntervalMs,
    onClick = onClick
)
