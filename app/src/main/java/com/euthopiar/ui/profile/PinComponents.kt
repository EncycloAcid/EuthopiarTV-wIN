package com.euthopiar.ui.profile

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.data.profile.UserProfile
import com.euthopiar.data.profile.hashPin
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.TvModalGlassContainer
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.rememberWindowDimensions
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val PinFocusInk = Color(0xFF0B0B0F)
private val PinTileShape = RoundedCornerShape(12.dp)

private val PinBackspaceIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PinBackspace",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        val paths = listOf(
            "M 20 5 H 9 L 2 12 L 9 19 H 20 A 2 2 0 0 0 22 17 V 7 A 2 2 0 0 0 20 5 Z",
            "M 18 9 L 12 15",
            "M 12 9 L 18 15"
        )
        for (p in paths) {
            addPath(
                pathData = addPathNodes(p),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
    }.build()
}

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
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.90f, stiffness = 560f),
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
        else -> Color.White.copy(alpha = 0.14f)
    }

    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 52.dp)
            .clip(PinTileShape)
            .background(cellFill)
            .border(
                width = if (isActiveSlot || isError) 1.dp else HairlineWidth,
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
 * Architectural 3x4 glass numeric keypad with crisp 12 dp rounded tiles and single-white-focus.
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
    buttonWidth: Dp = maxOf(buttonSize, 74.dp),
    buttonHeight: Dp = 52.dp,
    enteredLength: Int = 0,
    onClearAll: (() -> Unit)? = null,
    leftFocusRequester: FocusRequester? = null,
    onKeyFocused: ((FocusRequester) -> Unit)? = null,
    allowBackspaceWhenEmpty: Boolean = false,
    onRegisterZeroBackspaceFallback: ((() -> Unit)?) -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val resolvedWidth = maxOf(buttonWidth, 72.dp)
    val resolvedHeight = maxOf(buttonHeight, Dimens.minTouchTarget)
    val fallbackFirstFocus = remember { FocusRequester() }
    val firstDigitFocus = initialFocusRequester ?: fallbackFirstFocus
    val keyFocusMap = remember(firstDigitFocus) {
        mapOf(
            "1" to firstDigitFocus,
            "4" to FocusRequester(),
            "7" to FocusRequester(),
            "0" to FocusRequester(),
            "CLR" to FocusRequester(),
            "DEL" to FocusRequester(),
        )
    }
    val zeroFocusRequester = keyFocusMap.getValue("0")
    val clearFocusRequester = keyFocusMap.getValue("CLR")
    val delFocusRequester = keyFocusMap.getValue("DEL")
    val showClearAction = onClearAll != null && enteredLength > 0
    val canBackspace = enteredLength > 0 || allowBackspaceWhenEmpty

    var focusedKey by remember { mutableStateOf("1") }
    var previousEnteredLength by remember { mutableIntStateOf(enteredLength) }

    val syncMoveFocusOffClearOrDel = remember(zeroFocusRequester, firstDigitFocus) {
        {
            when (focusedKey) {
                "DEL" -> runCatching { zeroFocusRequester.requestFocus() }
                "CLR" -> runCatching { firstDigitFocus.requestFocus() }
            }
        }
    }

    LaunchedEffect(onRegisterZeroBackspaceFallback, syncMoveFocusOffClearOrDel) {
        onRegisterZeroBackspaceFallback(syncMoveFocusOffClearOrDel)
    }

    LaunchedEffect(enteredLength, allowBackspaceWhenEmpty) {
        if (previousEnteredLength > 0 && enteredLength == 0) {
            if (focusedKey == "DEL" && !allowBackspaceWhenEmpty) {
                withFrameNanos { }
                runCatching { zeroFocusRequester.requestFocus() }
            } else if (focusedKey == "CLR") {
                withFrameNanos { }
                runCatching { firstDigitFocus.requestFocus() }
            }
        }
        previousEnteredLength = enteredLength
    }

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
                        when (key) {
                            "7" -> down = if (showClearAction) clearFocusRequester else zeroFocusRequester
                            "8" -> down = zeroFocusRequester
                            "9" -> down = if (canBackspace) delFocusRequester else zeroFocusRequester
                            "0" -> right = if (canBackspace) delFocusRequester else FocusRequester.Cancel
                            "DEL" -> {
                                canFocus = canBackspace
                                left = zeroFocusRequester
                            }
                        }
                    }
                    PinKeypadCell(
                        key = key,
                        showClearAction = showClearAction,
                        canBackspace = canBackspace,
                        width = resolvedWidth,
                        height = resolvedHeight,
                        cellRequester = cellRequester,
                        navModifier = navModifier,
                        onFocused = {
                            focusedKey = key
                            when (key) {
                                "CLR" -> onKeyFocused?.invoke(firstDigitFocus)
                                "DEL" -> onKeyFocused?.invoke(
                                    if (canBackspace) delFocusRequester else zeroFocusRequester
                                )
                                else -> if (cellRequester != null) onKeyFocused?.invoke(cellRequester)
                            }
                        },
                        onDigitClick = { digit ->
                            runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                            onDigitClick(digit)
                        },
                        onBackspaceClick = {
                            runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                            if (enteredLength <= 1 && !allowBackspaceWhenEmpty) {
                                runCatching { zeroFocusRequester.requestFocus() }
                            }
                            onBackspaceClick()
                        },
                        onClearAll = {
                            runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                            runCatching { firstDigitFocus.requestFocus() }
                            onClearAll?.invoke()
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
    canBackspace: Boolean,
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
                val reqMod = if (cellRequester != null) Modifier.focusRequester(cellRequester) else Modifier
                KeypadTile(
                    width = width,
                    height = height,
                    modifier = reqMod.then(navModifier),
                    onFocused = onFocused,
                    onClick = onClearAll
                ) { fg ->
                    Text(
                        text = "Clear",
                        style = AppTypography.labelLarge.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (fg == Color.White) Color.White.copy(alpha = 0.84f) else fg
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(width = width, height = height))
            }
        }
        "DEL" -> {
            val reqMod = if (cellRequester != null) Modifier.focusRequester(cellRequester) else Modifier
            KeypadTile(
                width = width,
                height = height,
                enabled = canBackspace,
                modifier = reqMod.then(navModifier).alpha(if (canBackspace) 1f else 0.38f),
                onFocused = onFocused,
                onClick = onBackspaceClick
            ) { fg ->
                Icon(
                    imageVector = PinBackspaceIcon,
                    contentDescription = "Backspace",
                    tint = if (fg == Color.White) Color.White.copy(alpha = 0.84f) else fg,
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
    enabled: Boolean = true,
    onFocused: () -> Unit = {},
    content: @Composable (contentColor: Color) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val bg = when {
        isFocused && enabled -> Color.White
        enabled -> Color.White.copy(alpha = 0.07f)
        else -> Color.White.copy(alpha = 0.04f)
    }
    val fg = if (isFocused && enabled) PinFocusInk else Color.White

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = Dimens.minTouchTarget, minHeight = Dimens.minTouchTarget)
            .size(width = width, height = height)
            .tvClickable(
                shape = PinTileShape,
                enabled = enabled,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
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
                    Modifier.border(HairlineWidth, Color.White.copy(alpha = 0.16f), PinTileShape)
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
 * Crisp 48 dp CircleShape action pill for PIN modal footers.
 */
@Composable
internal fun PinModalActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    isFooterFocusEntry: Boolean = false,
    routeRightToKeypad: Boolean = false,
    blockLeftEdge: Boolean = false,
    leftFocusTarget: FocusRequester? = null,
    rightFocusTarget: FocusRequester? = null,
) {
    var isFocused by remember { mutableStateOf(false) }
    val footerFocus = LocalPinFooterFocusRequester.current
    val keypadFocus = LocalPinKeypadFocusRequester.current
    val bg = when {
        isFocused -> Color.White
        isPrimary -> Color.White.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    val fg = if (isFocused) PinFocusInk else Color.White

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = Dimens.buttonHeight)
            .height(Dimens.buttonHeight)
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
                when {
                    leftFocusTarget != null -> left = leftFocusTarget
                    blockLeftEdge -> left = FocusRequester.Cancel
                }
                when {
                    rightFocusTarget != null -> right = rightFocusTarget
                    routeRightToKeypad && keypadFocus != null -> right = keypadFocus
                }
            }
            .tvClickable(
                shape = CircleShape,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                unfocusedBorderWidth = 0.dp,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClickLabel = text,
                onClick = onClick
            )
            .clip(CircleShape)
            .background(bg)
            .then(
                if (!isFocused) {
                    Modifier.border(
                        HairlineWidth,
                        Color.White.copy(alpha = if (isPrimary) 0.28f else 0.16f),
                        CircleShape
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = AppTypography.labelLarge.copy(
                fontWeight = if (isFocused || isPrimary) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                color = fg
            ),
            maxLines = 1,
            softWrap = false,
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
            style = AppTypography.labelMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                fontFeatureSettings = "tnum",
                color = EuthopiarGlassTokens.TextWhite72
            )
        )
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (step in 1..totalSteps) {
                val active = step <= currentStep
                val barWidth by animateDpAsState(
                    targetValue = if (step == currentStep) 26.dp else 16.dp,
                    animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.90f, stiffness = 460f),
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

private fun handlePinHardwareKeyEvent(
    event: KeyEvent,
    onDigitInput: (String) -> Unit,
    onBackspaceInput: () -> Unit,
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
        else -> false
    }
}

/**
 * Shared frosted-glass TV-first PIN modal shell built on [TvModalGlassContainer].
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
    onClearAll: (() -> Unit)? = null,
    allowBackspaceWhenEmpty: Boolean = false
) {
    val windowDims = rememberWindowDimensions()
    val useTvSplit = windowDims.isTV || windowDims.widthDp > windowDims.heightDp
    val firstDigitFocus = remember { FocusRequester() }
    val footerFocus = remember { FocusRequester() }
    var lastKeypadFocus by remember { mutableStateOf(firstDigitFocus) }
    var moveFocusOffClearOrDel by remember { mutableStateOf<(() -> Unit)?>(null) }

    CompositionLocalProvider(
        LocalAmoledMode provides isAmoled,
        LocalTvContentFocusMemory provides null,
        LocalPinFooterFocusRequester provides footerFocus,
        LocalPinKeypadFocusRequester provides lastKeypadFocus
    ) {
        TvModalGlassContainer(
            onDismissRequest = onDismissRequest,
            maxWidth = if (useTvSplit) 760.dp else 440.dp,
            horizontalMargin = 20.dp,
            verticalMargin = 16.dp,
            contentPadding = PaddingValues(
                horizontal = if (useTvSplit) 30.dp else 24.dp,
                vertical = if (useTvSplit) 26.dp else 22.dp
            ),
            hazeState = hazeState,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            initialFocusRequester = firstDigitFocus
        ) { dismiss ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onPreviewKeyEvent { ev ->
                        handlePinHardwareKeyEvent(
                            event = ev,
                            onDigitInput = onDigitInput,
                            onBackspaceInput = {
                                if (enteredLength <= 1 && !allowBackspaceWhenEmpty) {
                                    moveFocusOffClearOrDel?.invoke()
                                }
                                onBackspaceInput()
                            }
                        )
                    }
            ) {
                if (useTvSplit) {
                    PinTvSplitLayout(
                        enteredLength = enteredLength,
                        isError = isError,
                        errorMessage = errorMessage,
                        firstDigitFocus = firstDigitFocus,
                        footerFocus = footerFocus,
                        allowBackspaceWhenEmpty = allowBackspaceWhenEmpty,
                        onRegisterZeroBackspaceFallback = { moveFocusOffClearOrDel = it },
                        onKeypadKeyFocused = { lastKeypadFocus = it },
                        onDigitInput = onDigitInput,
                        onBackspaceInput = onBackspaceInput,
                        onClearAll = onClearAll,
                        onRequestDismiss = dismiss,
                        headerContent = headerContent,
                        footerContent = footerContent
                    )
                } else {
                    PinMobileStackedLayout(
                        enteredLength = enteredLength,
                        isError = isError,
                        errorMessage = errorMessage,
                        firstDigitFocus = firstDigitFocus,
                        allowBackspaceWhenEmpty = allowBackspaceWhenEmpty,
                        onRegisterZeroBackspaceFallback = { moveFocusOffClearOrDel = it },
                        onDigitInput = onDigitInput,
                        onBackspaceInput = onBackspaceInput,
                        onClearAll = onClearAll,
                        onRequestDismiss = dismiss,
                        headerContent = headerContent,
                        footerContent = footerContent
                    )
                }
            }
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
    allowBackspaceWhenEmpty: Boolean,
    onRegisterZeroBackspaceFallback: ((() -> Unit)?) -> Unit,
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
                .weight(0.46f)
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            headerContent()
            Spacer(modifier = Modifier.height(18.dp))
            PinDots(pinLength = enteredLength, isError = isError)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorMessage ?: "Use D-pad or remote 0–9 keys",
                style = AppTypography.bodyMedium.copy(
                    fontWeight = if (errorMessage != null) FontWeight.Medium else FontWeight.Normal,
                    fontSize = 16.sp,
                    color = if (errorMessage != null) Color.White else EuthopiarGlassTokens.TextWhite72
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                footerContent(onRequestDismiss)
            }
        }

        VerticalDivider(
            modifier = Modifier.height(236.dp),
            thickness = HairlineWidth,
            color = EuthopiarGlassTokens.HairlineDivider
        )

        Box(
            modifier = Modifier.weight(0.54f),
            contentAlignment = Alignment.Center
        ) {
            PinKeypad(
                onDigitClick = onDigitInput,
                onBackspaceClick = onBackspaceInput,
                initialFocusRequester = firstDigitFocus,
                buttonWidth = 74.dp,
                buttonHeight = 52.dp,
                rowSpacing = 8.dp,
                columnSpacing = 8.dp,
                enteredLength = enteredLength,
                onClearAll = onClearAll,
                leftFocusRequester = footerFocus,
                onKeyFocused = onKeypadKeyFocused,
                allowBackspaceWhenEmpty = allowBackspaceWhenEmpty,
                onRegisterZeroBackspaceFallback = onRegisterZeroBackspaceFallback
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
    allowBackspaceWhenEmpty: Boolean,
    onRegisterZeroBackspaceFallback: ((() -> Unit)?) -> Unit,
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
                style = AppTypography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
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
            buttonWidth = 74.dp,
            buttonHeight = 54.dp,
            rowSpacing = 10.dp,
            columnSpacing = 10.dp,
            enteredLength = enteredLength,
            onClearAll = onClearAll,
            allowBackspaceWhenEmpty = allowBackspaceWhenEmpty,
            onRegisterZeroBackspaceFallback = onRegisterZeroBackspaceFallback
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
 * Shared PIN verification dialog used for both in-app profile switching and cold-start unlock.
 */
@Composable
fun PinChallengeDialog(
    profile: UserProfile,
    onDismissRequest: () -> Unit,
    onSuccess: () -> Unit,
    hazeState: HazeState? = null,
    isAmoled: Boolean = LocalAmoledMode.current,
    subtitle: String = "Enter 4-digit PIN to switch in",
    onSwitchProfileClick: (() -> Unit)? = null,
) {
    var enteredPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var pendingErrorClear by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val haptic = LocalHapticFeedback.current
    val cancelFocus = remember { FocusRequester() }
    val switchProfileFocus = remember { FocusRequester() }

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
                ringBorderWidth = HairlineWidth,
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
                text = subtitle,
                style = EuthopiarGlassTokens.HeaderSubtitle,
                textAlign = TextAlign.Center
            )
        },
        footerContent = { requestDismiss ->
            if (onSwitchProfileClick != null) {
                PinModalActionButton(
                    text = "Cancel",
                    onClick = requestDismiss,
                    blockLeftEdge = true,
                    rightFocusTarget = switchProfileFocus,
                    modifier = Modifier.focusRequester(cancelFocus)
                )
                PinModalActionButton(
                    text = "Switch Profile",
                    onClick = onSwitchProfileClick,
                    isFooterFocusEntry = true,
                    routeRightToKeypad = true,
                    leftFocusTarget = cancelFocus,
                    modifier = Modifier.focusRequester(switchProfileFocus)
                )
            } else {
                PinModalActionButton(
                    text = "Cancel",
                    onClick = requestDismiss,
                    isFooterFocusEntry = true,
                    routeRightToKeypad = true,
                    blockLeftEdge = true
                )
            }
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
        allowBackspaceWhenEmpty = step == SetupPinStep.CONFIRM_NEW,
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
