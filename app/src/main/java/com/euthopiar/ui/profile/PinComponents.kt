package com.euthopiar.ui.profile

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.euthopiar.data.profile.UserProfile
import com.euthopiar.data.profile.hashPin
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.ApplyDialogWindowBlur
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.heroMoodGlassSurface
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.theme.rememberWindowDimensions
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val PinFocusInk = Color(0xFF0B0B0F)
private val PinTileShape = RoundedCornerShape(12.dp)
private val PinActionShape = RoundedCornerShape(10.dp)

internal val LocalPinFooterFocusRequester = compositionLocalOf<FocusRequester?> { null }
internal val LocalPinKeypadFocusRequester = compositionLocalOf<FocusRequester?> { null }

/**
 * Reusable 4-slot PIN indicator with active-slot indicator and gentle shake animation
 * (8 dp, 3 oscillations, 240 ms). In reduced-motion mode: brief opacity pulse instead of shake.
 */
@Composable
fun PinDots(
    pinLength: Int,
    maxDigits: Int = 4,
    isError: Boolean = false,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val shakeOffset = remember { Animatable(0f) }
    val errorAlphaPulse = remember { Animatable(1f) }

    LaunchedEffect(isError) {
        if (isError) {
            if (reduceMotion) {
                errorAlphaPulse.animateTo(0.3f, tween(80))
                errorAlphaPulse.animateTo(1f, tween(80))
            } else {
                shakeOffset.animateTo(
                    targetValue = 0f,
                    animationSpec = keyframes {
                        durationMillis = 240
                        0f at 0
                        -8f at 40
                        8f at 80
                        -6f at 120
                        6f at 160
                        -3f at 200
                        0f at 240
                    }
                )
            }
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .graphicsLayer { alpha = errorAlphaPulse.value }
    ) {
        repeat(maxDigits) { index ->
            PinDotSlot(
                isFilled = index < pinLength,
                isActiveSlot = index == pinLength && !isError,
                isError = isError,
                reduceMotion = reduceMotion,
                slotIndex = index
            )
        }
    }
}

@Composable
private fun PinDotSlot(
    isFilled: Boolean,
    isActiveSlot: Boolean,
    isError: Boolean,
    reduceMotion: Boolean,
    slotIndex: Int
) {
    val dotScale by animateFloatAsState(
        targetValue = if (isFilled) 1f else 0.70f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 560f),
        label = "pinDotScale_$slotIndex"
    )
    val cellFill by animateColorAsState(
        targetValue = when {
            isFilled -> Color.White.copy(alpha = 0.14f)
            isActiveSlot -> Color.White.copy(alpha = 0.08f)
            else -> Color.White.copy(alpha = 0.04f)
        },
        animationSpec = if (reduceMotion) snap() else tween(140),
        label = "pinDotFill_$slotIndex"
    )
    val cellBorder = when {
        isError -> Color.White.copy(alpha = 0.68f)
        isActiveSlot -> Color.White.copy(alpha = 0.56f)
        isFilled -> Color.White.copy(alpha = 0.28f)
        else -> Color.White.copy(alpha = 0.12f)
    }

    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 52.dp)
            .clip(PinTileShape)
            .background(cellFill)
            .border(
                width = if (isActiveSlot || isError) 1.dp else 0.5.dp,
                color = cellBorder,
                shape = PinTileShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isFilled) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .graphicsLayer {
                        scaleX = dotScale
                        scaleY = dotScale
                    }
                    .clip(CircleShape)
                    .background(Color.White)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (isActiveSlot) 0.48f else 0.18f))
            )
        }
        if (isActiveSlot) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 7.dp)
                    .width(16.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.72f))
            )
        }
    }
}

/**
 * Architectural 3x4 glass numeric keypad with crisp 12 dp rounded tiles and strict single-white-focus.
 */
@Composable
fun PinKeypad(
    onDigitClick: (String) -> Unit,
    onBackspaceClick: () -> Unit,
    modifier: Modifier = Modifier,
    initialFocusRequester: FocusRequester? = null,
    buttonSize: Dp = 60.dp,
    rowSpacing: Dp = 8.dp,
    columnSpacing: Dp = 8.dp,
    buttonWidth: Dp = maxOf(buttonSize, 64.dp),
    buttonHeight: Dp = 52.dp,
    enteredLength: Int = 0,
    onClearAll: (() -> Unit)? = null,
    leftFocusRequester: FocusRequester? = null,
    onKeyFocused: ((FocusRequester) -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val fallbackFirstFocus = remember { FocusRequester() }
    val firstDigitFocus = initialFocusRequester ?: fallbackFirstFocus
    val keyFocusMap = remember(firstDigitFocus) {
        mapOf(
            "1" to firstDigitFocus,
            "4" to FocusRequester(),
            "7" to FocusRequester(),
            "0" to FocusRequester(),
        )
    }
    val zeroFocusRequester = keyFocusMap.getValue("0")
    val showClearAction = onClearAll != null && enteredLength > 0
    val keypadRows = remember {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("CLR", "0", "DEL")
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(rowSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(4.dp)
    ) {
        keypadRows.forEachIndexed { rowIndex, row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(columnSpacing, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEachIndexed { colIndex, key ->
                    val cellRequester = keyFocusMap[key]
                    val navModifier = Modifier.focusProperties {
                        if (rowIndex == 0) up = FocusRequester.Cancel
                        if (rowIndex == 3) down = FocusRequester.Cancel
                        if (colIndex == 2) right = FocusRequester.Cancel
                        if (colIndex == 0 || (key == "0" && !showClearAction)) {
                            left = leftFocusRequester ?: FocusRequester.Cancel
                        }
                        if (key == "7" && !showClearAction) down = zeroFocusRequester
                    }
                    PinKeypadCell(
                        key = key,
                        showClearAction = showClearAction,
                        width = buttonWidth,
                        height = buttonHeight,
                        cellRequester = cellRequester,
                        navModifier = navModifier,
                        onFocused = {
                            if (cellRequester != null) {
                                onKeyFocused?.invoke(cellRequester)
                            } else if (key == "CLR") {
                                onKeyFocused?.invoke(zeroFocusRequester)
                            }
                        },
                        onDigitClick = { digit ->
                            runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                            onDigitClick(digit)
                        },
                        onBackspaceClick = {
                            runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                            onBackspaceClick()
                        },
                        onClearAll = {
                            runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                            onClearAll?.invoke()
                            runCatching { firstDigitFocus.requestFocus() }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PinKeypadCell(
    key: String,
    showClearAction: Boolean,
    width: Dp,
    height: Dp,
    cellRequester: FocusRequester?,
    navModifier: Modifier,
    onFocused: () -> Unit,
    onDigitClick: (String) -> Unit,
    onBackspaceClick: () -> Unit,
    onClearAll: () -> Unit
) {
    when (key) {
        "CLR" -> {
            if (showClearAction) {
                KeypadTile(width = width, height = height, modifier = navModifier, onFocused = onFocused, onClick = onClearAll) { fg ->
                    Text(
                        text = "Clear",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp,
                            color = if (fg == Color.White) Color.White.copy(alpha = 0.78f) else fg
                        )
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(width = width, height = height))
            }
        }
        "DEL" -> {
            KeypadTile(width = width, height = height, modifier = navModifier, onFocused = onFocused, onClick = onBackspaceClick) { fg ->
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = "Backspace",
                    tint = if (fg == Color.White) Color.White.copy(alpha = 0.80f) else fg,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        else -> {
            val reqModifier = if (cellRequester != null) Modifier.focusRequester(cellRequester) else Modifier
            KeypadTile(
                width = width,
                height = height,
                modifier = reqModifier.then(navModifier),
                onFocused = onFocused,
                onClick = { onDigitClick(key) }
            ) { fg ->
                Text(
                    text = key,
                    style = TextStyle(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 20.sp,
                        fontFeatureSettings = "tnum",
                        color = fg
                    )
                )
            }
        }
    }
}

@Composable
private fun KeypadTile(
    width: Dp,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    content: @Composable (contentColor: Color) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val bg = if (isFocused) Color.White else Color.White.copy(alpha = 0.06f)
    val fg = if (isFocused) PinFocusInk else Color.White

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .tvClickable(
                shape = PinTileShape,
                focusedScale = 1.03f,
                pressScale = 0.96f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { focused ->
                    isFocused = focused
                    if (focused) onFocused()
                },
                onClick = onClick
            )
            .clip(PinTileShape)
            .background(bg)
            .then(
                if (!isFocused) {
                    Modifier.border(0.5.dp, Color.White.copy(alpha = 0.14f), PinTileShape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        content(fg)
    }
}

/**
 * Crisp 10 dp dialog action button for PIN modal footers (strict single-white-focus, zero ghost border).
 */
@Composable
internal fun PinModalActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    isFooterFocusEntry: Boolean = false,
    routeRightToKeypad: Boolean = false,
    blockLeftEdge: Boolean = false
) {
    var isFocused by remember { mutableStateOf(false) }
    val footerFocus = LocalPinFooterFocusRequester.current
    val keypadFocus = LocalPinKeypadFocusRequester.current
    val bg = when {
        isFocused -> Color.White
        isPrimary -> Color.White.copy(alpha = 0.16f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    val fg = if (isFocused) PinFocusInk else Color.White

    Box(
        modifier = modifier
            .height(42.dp)
            .then(
                if (isFooterFocusEntry && footerFocus != null) {
                    Modifier.focusRequester(footerFocus)
                } else {
                    Modifier
                }
            )
            .focusProperties {
                up = FocusRequester.Cancel
                down = FocusRequester.Cancel
                if (blockLeftEdge) left = FocusRequester.Cancel
                if (routeRightToKeypad && keypadFocus != null) {
                    right = keypadFocus
                }
            }
            .tvClickable(
                shape = PinActionShape,
                focusedScale = 1.02f,
                pressScale = 0.97f,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClick = onClick
            )
            .clip(PinActionShape)
            .background(bg)
            .then(
                if (!isFocused) {
                    Modifier.border(0.5.dp, Color.White.copy(alpha = if (isPrimary) 0.24f else 0.14f), PinActionShape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = if (isFocused || isPrimary) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 14.sp,
                color = fg
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Quiet 2-step progress badge for PIN setup modals ("Step 1 of 2" / "Step 2 of 2").
 */
@Composable
internal fun PinSetupStepIndicator(
    currentStep: Int,
    totalSteps: Int = 2,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Step $currentStep of $totalSteps",
            style = TextStyle(
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                fontFeatureSettings = "tnum",
                color = Color.White.copy(alpha = 0.64f)
            )
        )
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (step in 1..totalSteps) {
                val active = step <= currentStep
                val barWidth by animateDpAsState(
                    targetValue = if (step == currentStep) 26.dp else 16.dp,
                    animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.82f, stiffness = 460f),
                    label = "pinStepBar_$step"
                )
                Box(
                    modifier = Modifier
                        .width(barWidth)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (active) 0.92f else 0.18f))
                )
            }
        }
    }
}

private fun handlePinModalKeyEvent(
    event: KeyEvent,
    isDismissArmed: Boolean,
    sawBackOrEscapeDown: Boolean,
    onSawBackDownChange: (Boolean) -> Unit,
    onDigitInput: (String) -> Unit,
    onBackspaceInput: () -> Unit,
    onRequestDismiss: () -> Unit
): Boolean {
    val digit = when (event.key) {
        Key.Zero, Key.NumPad0 -> "0"
        Key.One, Key.NumPad1 -> "1"
        Key.Two, Key.NumPad2 -> "2"
        Key.Three, Key.NumPad3 -> "3"
        Key.Four, Key.NumPad4 -> "4"
        Key.Five, Key.NumPad5 -> "5"
        Key.Six, Key.NumPad6 -> "6"
        Key.Seven, Key.NumPad7 -> "7"
        Key.Eight, Key.NumPad8 -> "8"
        Key.Nine, Key.NumPad9 -> "9"
        else -> null
    }
    return when {
        digit != null -> {
            if (event.type == KeyEventType.KeyUp) onDigitInput(digit)
            true
        }
        event.key == Key.Backspace || event.key == Key.Delete -> {
            if (event.type == KeyEventType.KeyUp) onBackspaceInput()
            true
        }
        event.key == Key.Escape || event.key == Key.Back -> {
            if (event.type == KeyEventType.KeyDown) {
                onSawBackDownChange(true)
            } else if (event.type == KeyEventType.KeyUp && (sawBackOrEscapeDown || isDismissArmed)) {
                onSawBackDownChange(false)
                onRequestDismiss()
            }
            true
        }
        else -> false
    }
}

/**
 * Shared frosted-glass TV-first PIN modal shell used by PIN challenge, unlock, and creation flows.
 */
@Composable
internal fun PinGlassModalShell(
    onDismissRequest: () -> Unit,
    onDigitInput: (String) -> Unit,
    onBackspaceInput: () -> Unit,
    enteredLength: Int,
    isError: Boolean,
    errorMessage: String?,
    hazeState: HazeState? = null,
    isAmoled: Boolean = LocalAmoledMode.current,
    headerContent: @Composable ColumnScope.() -> Unit,
    footerContent: @Composable RowScope.(requestDismiss: () -> Unit) -> Unit = { requestDismiss ->
        PinModalActionButton(
            text = "Cancel",
            onClick = requestDismiss,
            isFooterFocusEntry = true,
            routeRightToKeypad = true,
            blockLeftEdge = true
        )
    },
    onClearAll: (() -> Unit)? = null
) {
    val reduceMotion = LocalReduceMotion.current
    val windowDims = rememberWindowDimensions()
    val useTvSplit = windowDims.isTV || windowDims.widthDp > windowDims.heightDp
    val moodColor = rememberHeroMoodGlassColor(label = "tvPinModalMood")
    val coroutineScope = rememberCoroutineScope()
    val dialogAnim = remember { Animatable(0f) }
    var isClosing by remember { mutableStateOf(false) }
    var isDismissArmed by remember { mutableStateOf(false) }
    var sawBackOrEscapeDown by remember { mutableStateOf(false) }
    val firstDigitFocus = remember { FocusRequester() }
    val footerFocus = remember { FocusRequester() }
    var lastKeypadFocus by remember { mutableStateOf(firstDigitFocus) }

    LaunchedEffect(Unit) {
        launch {
            withFrameNanos { }
            withFrameNanos { }
            runCatching { firstDigitFocus.requestFocus() }
        }
        launch {
            delay(180L)
            isDismissArmed = true
        }
        if (!reduceMotion) {
            dialogAnim.animateTo(1f, spring(dampingRatio = 0.80f, stiffness = 540f))
        } else {
            dialogAnim.snapTo(1f)
        }
    }

    fun animateDismiss() {
        if (isClosing) return
        isClosing = true
        coroutineScope.launch {
            if (!reduceMotion) dialogAnim.animateTo(0f, tween(150))
            onDismissRequest()
        }
    }

    Dialog(
        onDismissRequest = { if (isDismissArmed) animateDismiss() },
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false, usePlatformDefaultWidth = false)
    ) {
        ApplyDialogWindowBlur(enabled = true)
        BackHandler(enabled = isDismissArmed) { animateDismiss() }
        CompositionLocalProvider(
            LocalTvContentFocusMemory provides null,
            LocalPinFooterFocusRequester provides footerFocus,
            LocalPinKeypadFocusRequester provides lastKeypadFocus
        ) {
            PinGlassModalScrim(
                reduceMotion = reduceMotion,
                animValue = dialogAnim.value,
                isDismissArmed = isDismissArmed,
                sawBackOrEscapeDown = sawBackOrEscapeDown,
                onSawBackDownChange = { sawBackOrEscapeDown = it },
                onDigitInput = onDigitInput,
                onBackspaceInput = onBackspaceInput,
                onRequestDismiss = ::animateDismiss
            ) {
                PinGlassModalCard(
                    useTvSplit = useTvSplit,
                    reduceMotion = reduceMotion,
                    animValue = dialogAnim.value,
                    moodColor = moodColor,
                    isAmoled = isAmoled,
                    hazeState = hazeState,
                    enteredLength = enteredLength,
                    isError = isError,
                    errorMessage = errorMessage,
                    firstDigitFocus = firstDigitFocus,
                    footerFocus = footerFocus,
                    onKeypadKeyFocused = { lastKeypadFocus = it },
                    onDigitInput = onDigitInput,
                    onBackspaceInput = onBackspaceInput,
                    onClearAll = onClearAll,
                    onRequestDismiss = ::animateDismiss,
                    headerContent = headerContent,
                    footerContent = footerContent
                )
            }
        }
    }
}

@Composable
private fun PinGlassModalScrim(
    reduceMotion: Boolean,
    animValue: Float,
    isDismissArmed: Boolean,
    sawBackOrEscapeDown: Boolean,
    onSawBackDownChange: (Boolean) -> Unit,
    onDigitInput: (String) -> Unit,
    onBackspaceInput: () -> Unit,
    onRequestDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val v = if (reduceMotion) 1f else animValue
                drawRect(Color.Black.copy(alpha = (0.76f * v).coerceIn(0f, 0.76f)))
            }
            .onPreviewKeyEvent { ev ->
                handlePinModalKeyEvent(
                    event = ev,
                    isDismissArmed = isDismissArmed,
                    sawBackOrEscapeDown = sawBackOrEscapeDown,
                    onSawBackDownChange = onSawBackDownChange,
                    onDigitInput = onDigitInput,
                    onBackspaceInput = onBackspaceInput,
                    onRequestDismiss = onRequestDismiss
                )
            }
            .pointerInput(Unit) { detectTapGestures { onRequestDismiss() } },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun PinGlassModalCard(
    useTvSplit: Boolean,
    reduceMotion: Boolean,
    animValue: Float,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    enteredLength: Int,
    isError: Boolean,
    errorMessage: String?,
    firstDigitFocus: FocusRequester,
    footerFocus: FocusRequester,
    onKeypadKeyFocused: (FocusRequester) -> Unit,
    onDigitInput: (String) -> Unit,
    onBackspaceInput: () -> Unit,
    onClearAll: (() -> Unit)?,
    onRequestDismiss: () -> Unit,
    headerContent: @Composable ColumnScope.() -> Unit,
    footerContent: @Composable RowScope.(requestDismiss: () -> Unit) -> Unit
) {
    val cardShape = RoundedCornerShape(24.dp)
    val useWindowBlur = hazeState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = Modifier
            .fillMaxWidth(if (useTvSplit) 0.86f else 0.90f)
            .widthIn(max = if (useTvSplit) 716.dp else 420.dp)
            .graphicsLayer {
                val v = if (reduceMotion) 1f else animValue
                alpha = v
                scaleX = if (reduceMotion) 1f else 0.95f + 0.05f * v
                scaleY = if (reduceMotion) 1f else 0.95f + 0.05f * v
                translationY = if (reduceMotion) 0f else (1f - v) * 20f
            }
            .heroMoodGlassSurface(
                shape = cardShape,
                moodColor = moodColor,
                isAmoled = isAmoled,
                hazeState = hazeState,
                solidAlpha = 0.94f,
                useWindowBlurTranslucentFill = useWindowBlur
            )
            .border(1.dp, Color.White.copy(alpha = 0.18f), cardShape)
            .pointerInput(Unit) { detectTapGestures {} }
            .padding(horizontal = if (useTvSplit) 30.dp else 24.dp, vertical = if (useTvSplit) 26.dp else 22.dp)
    ) {
        if (useTvSplit) {
            PinTvSplitLayout(
                enteredLength = enteredLength,
                isError = isError,
                errorMessage = errorMessage,
                firstDigitFocus = firstDigitFocus,
                footerFocus = footerFocus,
                onKeypadKeyFocused = onKeypadKeyFocused,
                onDigitInput = onDigitInput,
                onBackspaceInput = onBackspaceInput,
                onClearAll = onClearAll,
                onRequestDismiss = onRequestDismiss,
                headerContent = headerContent,
                footerContent = footerContent
            )
        } else {
            PinMobileStackedLayout(
                enteredLength = enteredLength,
                isError = isError,
                errorMessage = errorMessage,
                firstDigitFocus = firstDigitFocus,
                onDigitInput = onDigitInput,
                onBackspaceInput = onBackspaceInput,
                onClearAll = onClearAll,
                onRequestDismiss = onRequestDismiss,
                headerContent = headerContent,
                footerContent = footerContent
            )
        }
    }
}

@Composable
private fun PinTvSplitLayout(
    enteredLength: Int,
    isError: Boolean,
    errorMessage: String?,
    firstDigitFocus: FocusRequester,
    footerFocus: FocusRequester,
    onKeypadKeyFocused: (FocusRequester) -> Unit,
    onDigitInput: (String) -> Unit,
    onBackspaceInput: () -> Unit,
    onClearAll: (() -> Unit)?,
    onRequestDismiss: () -> Unit,
    headerContent: @Composable ColumnScope.() -> Unit,
    footerContent: @Composable RowScope.(requestDismiss: () -> Unit) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .focusGroup(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(0.47f)
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            headerContent()
            Spacer(modifier = Modifier.height(18.dp))
            PinDots(pinLength = enteredLength, isError = isError)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorMessage ?: "Use D-pad or remote 0–9 keys",
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontWeight = if (errorMessage != null) FontWeight.Medium else FontWeight.Normal,
                    fontSize = 13.5.sp,
                    color = if (errorMessage != null) Color.White else Color.White.copy(alpha = 0.56f)
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                footerContent(onRequestDismiss)
            }
        }

        VerticalDivider(
            modifier = Modifier.height(228.dp),
            thickness = 0.5.dp,
            color = Color.White.copy(alpha = 0.10f)
        )

        Box(
            modifier = Modifier.weight(0.53f),
            contentAlignment = Alignment.Center
        ) {
            PinKeypad(
                onDigitClick = onDigitInput,
                onBackspaceClick = onBackspaceInput,
                initialFocusRequester = firstDigitFocus,
                buttonWidth = 66.dp,
                buttonHeight = 52.dp,
                rowSpacing = 8.dp,
                columnSpacing = 8.dp,
                enteredLength = enteredLength,
                onClearAll = onClearAll,
                leftFocusRequester = footerFocus,
                onKeyFocused = onKeypadKeyFocused
            )
        }
    }
}

@Composable
private fun PinMobileStackedLayout(
    enteredLength: Int,
    isError: Boolean,
    errorMessage: String?,
    firstDigitFocus: FocusRequester,
    onDigitInput: (String) -> Unit,
    onBackspaceInput: () -> Unit,
    onClearAll: (() -> Unit)?,
    onRequestDismiss: () -> Unit,
    headerContent: @Composable ColumnScope.() -> Unit,
    footerContent: @Composable RowScope.(requestDismiss: () -> Unit) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        headerContent()
        Spacer(modifier = Modifier.height(20.dp))
        PinDots(pinLength = enteredLength, isError = isError)
        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorMessage,
                style = TextStyle(
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                    color = Color.White
                ),
                textAlign = TextAlign.Center
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        PinKeypad(
            onDigitClick = onDigitInput,
            onBackspaceClick = onBackspaceInput,
            initialFocusRequester = firstDigitFocus,
            buttonWidth = 68.dp,
            buttonHeight = 54.dp,
            rowSpacing = 10.dp,
            columnSpacing = 10.dp,
            enteredLength = enteredLength,
            onClearAll = onClearAll
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            footerContent(onRequestDismiss)
        }
    }
}

/**
 * PIN Challenge Dialog shown when switching into a locked profile.
 */
@Composable
fun PinChallengeDialog(
    profile: UserProfile,
    onDismissRequest: () -> Unit,
    onSuccess: () -> Unit,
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
                    !profile.pin.isNullOrBlank() -> profile.pin == updated
                    else -> false
                }
                runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                if (isValid) {
                    onSuccess()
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
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Enter 4-digit PIN to switch in",
                style = EuthopiarGlassTokens.HeaderSubtitle,
                textAlign = TextAlign.Center
            )
        }
    )
}

private enum class SetupPinStep {
    ENTER_NEW,
    CONFIRM_NEW
}

/**
 * 2-Step PIN Creator Dialog: Enter PIN -> Confirm PIN -> Verified.
 */
@Composable
fun PinCreatorDialog(
    onDismissRequest: () -> Unit,
    onPinConfirmed: (String) -> Unit,
    hazeState: HazeState? = null,
    isAmoled: Boolean = LocalAmoledMode.current,
) {
    val reduceMotion = LocalReduceMotion.current
    var step by remember { mutableStateOf(SetupPinStep.ENTER_NEW) }
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var pendingErrorClear by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val haptic = LocalHapticFeedback.current
    val currentEntered = if (step == SetupPinStep.ENTER_NEW) firstPin else confirmPin

    LaunchedEffect(pendingErrorClear) {
        if (pendingErrorClear) {
            delay(260L)
            firstPin = ""
            confirmPin = ""
            step = SetupPinStep.ENTER_NEW
            pendingErrorClear = false
        }
    }

    fun resetEntry() {
        pendingErrorClear = false
        isError = false
        errorMessage = null
        if (step == SetupPinStep.ENTER_NEW) firstPin = "" else confirmPin = ""
    }

    fun onDigitPress(digit: String) {
        if (pendingErrorClear) {
            pendingErrorClear = false
            firstPin = ""
            confirmPin = ""
            step = SetupPinStep.ENTER_NEW
        }
        if (isError) {
            isError = false
            errorMessage = null
        }
        val activeInput = if (step == SetupPinStep.ENTER_NEW) firstPin else confirmPin
        if (activeInput.length < 4) {
            val updated = activeInput + digit
            if (step == SetupPinStep.ENTER_NEW) {
                firstPin = updated
                if (updated.length == 4) step = SetupPinStep.CONFIRM_NEW
            } else {
                confirmPin = updated
                if (updated.length == 4) {
                    runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                    if (updated == firstPin) {
                        onPinConfirmed(updated)
                    } else {
                        isError = true
                        errorMessage = "PINs do not match. Try again."
                        pendingErrorClear = true
                    }
                }
            }
        }
    }

    fun onBackspacePress() {
        if (pendingErrorClear) {
            pendingErrorClear = false
            firstPin = ""
            confirmPin = ""
            step = SetupPinStep.ENTER_NEW
            return
        }
        if (isError) {
            isError = false
            errorMessage = null
        }
        if (step == SetupPinStep.ENTER_NEW) {
            if (firstPin.isNotEmpty()) firstPin = firstPin.dropLast(1)
        } else if (confirmPin.isNotEmpty()) {
            confirmPin = confirmPin.dropLast(1)
        } else {
            step = SetupPinStep.ENTER_NEW
        }
    }

    PinGlassModalShell(
        onDismissRequest = onDismissRequest,
        onDigitInput = ::onDigitPress,
        onBackspaceInput = ::onBackspacePress,
        onClearAll = ::resetEntry,
        enteredLength = currentEntered.length,
        isError = isError,
        errorMessage = errorMessage,
        hazeState = hazeState,
        isAmoled = isAmoled,
        headerContent = {
            PinCreatorHeaderContent(
                isConfirmStep = step == SetupPinStep.CONFIRM_NEW,
                reduceMotion = reduceMotion
            )
        }
    )
}

@Composable
private fun PinCreatorHeaderContent(
    isConfirmStep: Boolean,
    reduceMotion: Boolean
) {
    PinSetupStepIndicator(currentStep = if (isConfirmStep) 2 else 1)
    Spacer(modifier = Modifier.height(10.dp))
    AnimatedContent(
        targetState = isConfirmStep,
        transitionSpec = {
            if (reduceMotion) fadeIn(snap()).togetherWith(fadeOut(snap()))
            else fadeIn(tween(180)).togetherWith(fadeOut(tween(120)))
        },
        label = "PinSetupStepAnim"
    ) { confirming ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (confirming) "Confirm PIN" else "Set 4-Digit PIN",
                style = EuthopiarGlassTokens.HeaderTitle,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (confirming) {
                    "Re-enter the 4-digit PIN to confirm"
                } else {
                    "Create a PIN to protect this profile"
                },
                style = EuthopiarGlassTokens.HeaderSubtitle,
                textAlign = TextAlign.Center
            )
        }
    }
}
