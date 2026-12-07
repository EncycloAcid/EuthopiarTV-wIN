package com.euthopiar.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.ShapeS
import com.euthopiar.ui.theme.TextPrimary
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.android.awaitFrame

private fun isActivateKey(event: KeyEvent): Boolean =
    event.key == Key.DirectionCenter ||
        event.key == Key.Enter ||
        event.key == Key.NumPadEnter

private fun Shape.createExpandedOutline(
    size: Size,
    expandPx: Float,
    layoutDirection: LayoutDirection,
    density: Density,
): Outline {
    val base = createOutline(size, layoutDirection, density)
    if (expandPx == 0f) return base
    return when (base) {
        is Outline.Rectangle -> Outline.Rectangle(
            Rect(
                left = -expandPx,
                top = -expandPx,
                right = size.width + expandPx,
                bottom = size.height + expandPx,
            )
        )
        is Outline.Rounded -> {
            val rr = base.roundRect
            fun expandCorner(cr: CornerRadius): CornerRadius = CornerRadius(
                x = if (cr.x > 0f) (cr.x + expandPx).coerceAtLeast(0f) else 0f,
                y = if (cr.y > 0f) (cr.y + expandPx).coerceAtLeast(0f) else 0f,
            )
            Outline.Rounded(
                RoundRect(
                    left = rr.left - expandPx,
                    top = rr.top - expandPx,
                    right = rr.right + expandPx,
                    bottom = rr.bottom + expandPx,
                    topLeftCornerRadius = expandCorner(rr.topLeftCornerRadius),
                    topRightCornerRadius = expandCorner(rr.topRightCornerRadius),
                    bottomRightCornerRadius = expandCorner(rr.bottomRightCornerRadius),
                    bottomLeftCornerRadius = expandCorner(rr.bottomLeftCornerRadius),
                )
            )
        }
        is Outline.Generic -> createOutline(
            Size(size.width + expandPx * 2f, size.height + expandPx * 2f),
            layoutDirection,
            density,
        )
    }
}

@Composable
private fun Modifier.applyTvFocusVisuals(
    isFocused: Boolean,
    isPressed: Boolean,
    enabled: Boolean,
    shape: Shape,
    focusedScale: Float,
    pressScale: Float,
    focusedBorderColor: Color,
    unfocusedBorderColor: Color,
    unfocusedBorderWidth: Dp,
    focusedBorderWidth: Dp,
    focusedElevation: Dp,
): Modifier {
    if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
        val targetScale = if (enabled && isPressed) 0.985f else 1f
        return this
            .then(
                if (targetScale != 1f) {
                    Modifier.graphicsLayer {
                        scaleX = targetScale
                        scaleY = targetScale
                    }
                } else {
                    Modifier
                }
            )
            .drawWithCache {
                val hasUnfocusedBorder = unfocusedBorderWidth > 0.dp && unfocusedBorderColor.alpha > 0f
                val unfocusedOutline = if (hasUnfocusedBorder) shape.createOutline(size, layoutDirection, this) else null
                val unfocusedStroke = if (hasUnfocusedBorder) Stroke(width = unfocusedBorderWidth.toPx()) else null
                val hasFocusBorder = focusedBorderWidth > 0.dp && focusedBorderColor.alpha > 0f
                val focusOutline = if (hasFocusBorder) shape.createOutline(size, layoutDirection, this) else null
                val focusStroke = if (hasFocusBorder) Stroke(width = 1.dp.toPx()) else null

                onDrawWithContent {
                    drawContent()
                    if (isFocused && enabled && focusOutline != null && focusStroke != null) {
                        drawOutline(
                            outline = focusOutline,
                            color = com.euthopiar.ui.theme.LauncherStyle.BorderActive,
                            style = focusStroke
                        )
                    } else if (unfocusedOutline != null && unfocusedStroke != null) {
                        drawOutline(
                            outline = unfocusedOutline,
                            color = unfocusedBorderColor,
                            style = unfocusedStroke
                        )
                    }
                }
            }
    }

    val reduceMotion = LocalReduceMotion.current
    var hasEverFocused by remember { mutableStateOf(false) }
    if (isFocused) {
        hasEverFocused = true
    }

    val targetScale = when {
        !enabled || reduceMotion -> 1f
        isFocused && isPressed -> focusedScale * pressScale
        isPressed -> pressScale
        isFocused -> focusedScale
        else -> 1f
    }

    val scaleState = animateFloatAsState(
        targetValue = targetScale,
        animationSpec = when {
            reduceMotion -> snap()
            isPressed -> EuthopiarMotionTokens.SpringPress
            else -> EuthopiarMotionTokens.SpringFocus
        },
        label = "tvFocusScale"
    )

    // Clear the outer halo immediately when losing focus so adjacent TV controls
    // never display two competing focus outlines at the same time during D-pad moves.
    val focusProgressState = animateFloatAsState(
        targetValue = if (isFocused && enabled) 1f else 0f,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(95, easing = LinearOutSlowInEasing),
        label = "tvFocusHaloProgress"
    )

    return this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        // NOTE: Do NOT apply Modifier.shadow(clip = true) here: Android's elevation shadow
        // bleeds dark/grey cutout boxes through translucent glass pills and its default
        // clip=true slices off the expanded outer focus halo drawn below.
        .drawWithCache {
            val hasUnfocusedBorder = unfocusedBorderWidth > 0.dp && unfocusedBorderColor.alpha > 0f
            val unfocusedOutline = if (hasUnfocusedBorder) {
                shape.createOutline(size, layoutDirection, this)
            } else null
            val unfocusedStroke = if (hasUnfocusedBorder) {
                Stroke(width = unfocusedBorderWidth.toPx())
            } else null

            val canDrawFocusRing = hasEverFocused && focusedBorderWidth > 0.dp && focusedBorderColor.alpha > 0f
            val ringWidthPx = if (canDrawFocusRing) focusedBorderWidth.coerceIn(1.25.dp, 2.25.dp).toPx() else 0f
            val outerGlow1Px = if (canDrawFocusRing) 3.5.dp.toPx() else 0f
            val outerGlow2Px = if (canDrawFocusRing) 7.dp.toPx() else 0f
            val innerSepPx = if (canDrawFocusRing) 0.75.dp.toPx() else 0f

            val specularRingBrush = if (canDrawFocusRing) {
                Brush.linearGradient(
                    colors = listOf(
                        focusedBorderColor.copy(alpha = 1.0f),
                        focusedBorderColor.copy(alpha = 0.78f),
                        focusedBorderColor.copy(alpha = 0.42f),
                        focusedBorderColor.copy(alpha = 0.82f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            } else null

            val outerBloomOutline = if (canDrawFocusRing) {
                shape.createExpandedOutline(size, ringWidthPx + outerGlow1Px * 0.6f, layoutDirection, this)
            } else null
            val innerHaloOutline = if (canDrawFocusRing) {
                shape.createExpandedOutline(size, ringWidthPx * 0.75f, layoutDirection, this)
            } else null
            val innerSepOutline = if (canDrawFocusRing) {
                shape.createExpandedOutline(size, 0f, layoutDirection, this)
            } else null
            val specularOutline = if (canDrawFocusRing) {
                shape.createExpandedOutline(size, ringWidthPx * 0.5f, layoutDirection, this)
            } else null

            val outerBloomStroke = if (canDrawFocusRing) Stroke(width = outerGlow2Px) else null
            val innerHaloStroke = if (canDrawFocusRing) Stroke(width = outerGlow1Px) else null
            val innerSepStroke = if (canDrawFocusRing) Stroke(width = innerSepPx) else null
            val specularStroke = if (canDrawFocusRing) Stroke(width = ringWidthPx) else null

            onDrawWithContent {
                drawContent()
                val fp = focusProgressState.value
                if (unfocusedOutline != null && unfocusedStroke != null && fp < 0.99f) {
                    drawOutline(
                        outline = unfocusedOutline,
                        color = unfocusedBorderColor,
                        alpha = (1f - fp).coerceIn(0f, 1f),
                        style = unfocusedStroke
                    )
                }
                if (canDrawFocusRing && fp > 0.01f && specularRingBrush != null) {
                    // 1. Wide diffused ambient bloom
                    drawOutline(
                        outline = outerBloomOutline!!,
                        color = focusedBorderColor.copy(alpha = 0.08f * fp),
                        style = outerBloomStroke!!
                    )
                    // 2. Tight soft luminous halo
                    drawOutline(
                        outline = innerHaloOutline!!,
                        color = focusedBorderColor.copy(alpha = 0.18f * fp),
                        style = innerHaloStroke!!
                    )
                    // 3. Subtle hairline contrast separation on inner edge (no thick black trench)
                    drawOutline(
                        outline = innerSepOutline!!,
                        color = Color.Black.copy(alpha = 0.35f * fp),
                        style = innerSepStroke!!
                    )
                    // 4. Crisp directional specular focus rim
                    drawOutline(
                        outline = specularOutline!!,
                        brush = specularRingBrush,
                        alpha = fp,
                        style = specularStroke!!
                    )
                }
            }
        }
}

/**
 * TV D-pad focus modifier preserving legacy single-focusable semantics while adding
 * tactile key-down recoil, spring depth scale, specular focus hairline, and optional long-press.
 */
fun Modifier.tvFocusable(
    shape: Shape = ShapeS,
    focusedScale: Float = EuthopiarMotionTokens.ControlFocusScale,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    focusedBorderColor: Color = TextPrimary,
    unfocusedBorderColor: Color = Color.Transparent,
    unfocusedBorderWidth: Dp = 0.dp,
    focusedBorderWidth: Dp = 2.dp,
    focusedElevation: Dp = 8.dp,
    pressScale: Float = EuthopiarMotionTokens.KeyPressRecoilScale,
    focusKey: String? = null,
    focusFallbackKey: String? = null,
    onFocusChange: ((Boolean) -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    var isKeyPressed by remember { mutableStateOf(false) }
    var longPressConsumed by remember { mutableStateOf(false) }

    this
        .zIndex(if (isFocused) 1f else 0f)
        .onFocusChanged { state ->
            val nowFocused = state.isFocused
            if (isFocused != nowFocused) {
                isFocused = nowFocused
                if (!nowFocused) {
                    isKeyPressed = false
                    longPressConsumed = false
                }
                onFocusChange?.invoke(nowFocused)
            }
        }
        .onKeyEvent { event ->
            if (!enabled) return@onKeyEvent false
            if (isActivateKey(event)) {
                when (event.nativeKeyEvent.action) {
                    android.view.KeyEvent.ACTION_DOWN -> {
                        if (longPressConsumed && event.nativeKeyEvent.repeatCount > 0) {
                            true
                        } else if (
                            onLongClick != null &&
                            !longPressConsumed &&
                            (event.nativeKeyEvent.isLongPress || event.nativeKeyEvent.repeatCount == 1)
                        ) {
                            longPressConsumed = true
                            isKeyPressed = false
                            onLongClick()
                            true
                        } else {
                            if (event.nativeKeyEvent.repeatCount == 0) {
                                longPressConsumed = false
                            }
                            isKeyPressed = true
                            false
                        }
                    }
                    android.view.KeyEvent.ACTION_UP -> {
                        val wasPressedHere = isKeyPressed
                        isKeyPressed = false
                        if (longPressConsumed) {
                            longPressConsumed = false
                            true
                        } else if (wasPressedHere && !event.nativeKeyEvent.isCanceled && onClick != null) {
                            onClick()
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            } else if (event.key == Key.Menu &&
                event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP &&
                event.nativeKeyEvent.repeatCount == 0 &&
                !event.nativeKeyEvent.isCanceled &&
                onLongClick != null
            ) {
                onLongClick()
                true
            } else {
                false
            }
        }
        .trackTvContentFocus(
            focusKey = focusKey,
            fallbackKey = focusFallbackKey
        )
        .focusable(enabled = enabled)
        .applyTvFocusVisuals(
            isFocused = isFocused,
            isPressed = isKeyPressed,
            enabled = enabled,
            shape = shape,
            focusedScale = focusedScale,
            pressScale = pressScale,
            focusedBorderColor = focusedBorderColor,
            unfocusedBorderColor = unfocusedBorderColor,
            unfocusedBorderWidth = unfocusedBorderWidth,
            focusedBorderWidth = focusedBorderWidth,
            focusedElevation = focusedElevation
        )
}

/**
 * Single-focus-target clickable TV modifier unifying D-pad focus, hardware KeyDown
 * tactile recoil, pointer/touch click, TalkBack semantics, and Robolectric `performClick()`.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.tvClickable(
    shape: Shape = ShapeS,
    enabled: Boolean = true,
    role: Role = Role.Button,
    onClickLabel: String? = null,
    focusedScale: Float = EuthopiarMotionTokens.ControlFocusScale,
    pressScale: Float = EuthopiarMotionTokens.KeyPressRecoilScale,
    focusedBorderColor: Color = TextPrimary,
    unfocusedBorderColor: Color = Color.Transparent,
    unfocusedBorderWidth: Dp = 0.dp,
    focusedBorderWidth: Dp = 2.dp,
    focusedElevation: Dp = 10.dp,
    focusKey: String? = null,
    focusFallbackKey: String? = null,
    onFocusChange: ((Boolean) -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPointerPressed by interactionSource.collectIsPressedAsState()
    var isFocused by remember { mutableStateOf(false) }
    var isKeyPressed by remember { mutableStateOf(false) }
    var longPressConsumed by remember { mutableStateOf(false) }

    this
        .zIndex(if (isFocused) 1f else 0f)
        .onFocusChanged { state ->
            val nowFocused = state.isFocused
            if (isFocused != nowFocused) {
                isFocused = nowFocused
                if (!nowFocused) {
                    isKeyPressed = false
                    longPressConsumed = false
                }
                onFocusChange?.invoke(nowFocused)
            }
        }
        .onPreviewKeyEvent { event ->
            if (!enabled) return@onPreviewKeyEvent false
            if (isActivateKey(event)) {
                when (event.nativeKeyEvent.action) {
                    android.view.KeyEvent.ACTION_DOWN -> {
                        if (longPressConsumed && event.nativeKeyEvent.repeatCount > 0) {
                            return@onPreviewKeyEvent true
                        } else if (
                            onLongClick != null &&
                            !longPressConsumed &&
                            (event.nativeKeyEvent.isLongPress || event.nativeKeyEvent.repeatCount == 1)
                        ) {
                            longPressConsumed = true
                            isKeyPressed = false
                            onLongClick()
                            return@onPreviewKeyEvent true
                        } else {
                            if (event.nativeKeyEvent.repeatCount == 0) {
                                longPressConsumed = false
                            }
                            isKeyPressed = true
                        }
                    }
                    android.view.KeyEvent.ACTION_UP -> {
                        isKeyPressed = false
                        if (longPressConsumed) {
                            longPressConsumed = false
                            return@onPreviewKeyEvent true
                        }
                    }
                }
            } else if (event.key == Key.Menu &&
                event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP &&
                event.nativeKeyEvent.repeatCount == 0 &&
                !event.nativeKeyEvent.isCanceled &&
                onLongClick != null
            ) {
                onLongClick()
                return@onPreviewKeyEvent true
            }
            false
        }
        .trackTvContentFocus(
            focusKey = focusKey,
            fallbackKey = focusFallbackKey
        )
        .combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClickLabel = onClickLabel,
            onLongClick = onLongClick,
            onClick = onClick
        )
        .applyTvFocusVisuals(
            isFocused = isFocused,
            isPressed = isPointerPressed || isKeyPressed,
            enabled = enabled,
            shape = shape,
            focusedScale = focusedScale,
            pressScale = pressScale,
            focusedBorderColor = focusedBorderColor,
            unfocusedBorderColor = unfocusedBorderColor,
            unfocusedBorderWidth = unfocusedBorderWidth,
            focusedBorderWidth = focusedBorderWidth,
            focusedElevation = focusedElevation
        )
}

/**
 * Single-focus-target toggleable TV modifier for switch rows & standalone switches.
 */
fun Modifier.tvToggleable(
    value: Boolean,
    onValueChange: (Boolean) -> Unit,
    shape: Shape = ShapeS,
    enabled: Boolean = true,
    focusedScale: Float = 1.035f,
    pressScale: Float = EuthopiarMotionTokens.KeyPressRecoilScale,
    focusedBorderColor: Color = TextPrimary,
    unfocusedBorderColor: Color = Color.Transparent,
    unfocusedBorderWidth: Dp = 0.dp,
    focusedBorderWidth: Dp = 2.dp,
    focusedElevation: Dp = 8.dp,
    focusKey: String? = null,
    focusFallbackKey: String? = null,
    onFocusChange: ((Boolean) -> Unit)? = null
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPointerPressed by interactionSource.collectIsPressedAsState()
    var isFocused by remember { mutableStateOf(false) }
    var isKeyPressed by remember { mutableStateOf(false) }

    this
        .zIndex(if (isFocused) 1f else 0f)
        .onFocusChanged { state ->
            val nowFocused = state.isFocused
            if (isFocused != nowFocused) {
                isFocused = nowFocused
                if (!nowFocused) isKeyPressed = false
                onFocusChange?.invoke(nowFocused)
            }
        }
        .onPreviewKeyEvent { event ->
            if (enabled && isActivateKey(event)) {
                when (event.nativeKeyEvent.action) {
                    android.view.KeyEvent.ACTION_DOWN -> isKeyPressed = true
                    android.view.KeyEvent.ACTION_UP -> isKeyPressed = false
                }
            }
            false
        }
        .trackTvContentFocus(
            focusKey = focusKey,
            fallbackKey = focusFallbackKey
        )
        .toggleable(
            value = value,
            interactionSource = interactionSource,
            indication = null,
            role = Role.Switch,
            enabled = enabled,
            onValueChange = onValueChange
        )
        .applyTvFocusVisuals(
            isFocused = isFocused,
            isPressed = isPointerPressed || isKeyPressed,
            enabled = enabled,
            shape = shape,
            focusedScale = focusedScale,
            pressScale = pressScale,
            focusedBorderColor = focusedBorderColor,
            unfocusedBorderColor = unfocusedBorderColor,
            unfocusedBorderWidth = unfocusedBorderWidth,
            focusedBorderWidth = focusedBorderWidth,
            focusedElevation = focusedElevation
        )
}

@Immutable
data class TvFocusRowScope(
    val rowKey: String,
    val lazyItemKey: String? = null
)

/**
 * Deterministic per-route D-pad focus memory so leaving any TV catalog row or hero control
 * (for the Left Navigation Rail, a Hold Pop-Up / sheet, Media Details, or Player) and
 * returning restores the exact semantic target instead of falling back onto the Navigation Rail.
 */
@Stable
class TvRouteFocusMemory {
    var activeRoute: String = "home"

    private class AttachedTarget(
        val requester: FocusRequester,
        val key: String?,
        val fallbackKey: String?,
        val lazyItemKey: String?,
        var isFocused: Boolean = false
    )

    private class RouteState {
        var lastFocusedRequester: FocusRequester? = null
        var lastFocusedKey: String? = null
        var lastFocusedFallbackKey: String? = null
        var lastFocusedLazyItemKey: String? = null
        var isCurrentlyFocused: Boolean = false
        val attachedByRequester = LinkedHashMap<FocusRequester, AttachedTarget>()
        val attachedByKey = LinkedHashMap<String, FocusRequester>()
        val attachedByFallbackKey = LinkedHashMap<String, MutableList<FocusRequester>>()
        var pendingRestore by mutableStateOf(false)
        var pendingRestoreVersion by mutableIntStateOf(0)
        var pendingRestoreTargetKey: String? = null
    }

    private val statesByRoute = LinkedHashMap<String, RouteState>()

    private fun stateFor(route: String): RouteState =
        statesByRoute.getOrPut(route) { RouteState() }

    fun attach(
        route: String,
        requester: FocusRequester,
        key: String? = null,
        fallbackKey: String? = null,
        lazyItemKey: String? = null
    ) {
        val state = stateFor(route)
        val previous = state.attachedByRequester[requester]
        if (previous != null &&
            previous.key == key &&
            previous.fallbackKey == fallbackKey &&
            previous.lazyItemKey == lazyItemKey
        ) {
            return
        }
        if (previous != null) {
            removeAttachedIndices(state, requester, previous)
        }
        val target = AttachedTarget(
            requester = requester,
            key = key,
            fallbackKey = fallbackKey,
            lazyItemKey = lazyItemKey
        )
        state.attachedByRequester[requester] = target
        if (key != null) {
            state.attachedByKey[key] = requester
        }
        if (fallbackKey != null) {
            val bucket = state.attachedByFallbackKey.getOrPut(fallbackKey) { ArrayList() }
            if (bucket.none { it === requester }) {
                bucket.add(requester)
            }
        }
    }

    private fun removeAttachedIndices(
        state: RouteState,
        requester: FocusRequester,
        target: AttachedTarget
    ) {
        if (target.key != null && state.attachedByKey[target.key] === requester) {
            state.attachedByKey.remove(target.key)
        }
        if (target.fallbackKey != null) {
            val bucket = state.attachedByFallbackKey[target.fallbackKey]
            if (bucket != null) {
                bucket.removeAll { it === requester }
                if (bucket.isEmpty()) {
                    state.attachedByFallbackKey.remove(target.fallbackKey)
                }
            }
        }
    }

    fun onFocusGained(
        route: String,
        requester: FocusRequester,
        key: String? = null,
        fallbackKey: String? = null,
        lazyItemKey: String? = null
    ) {
        val state = stateFor(route)
        attach(route, requester, key, fallbackKey, lazyItemKey)
        state.attachedByRequester.values.forEach { target ->
            target.isFocused = target.requester === requester
        }
        state.isCurrentlyFocused = true
        state.lastFocusedRequester = requester

        // While awaiting an async restore back to a specific key, don't let a transient
        // fallback focus event overwrite the target we are trying to reach.
        val awaitingSpecificKey = state.pendingRestore && state.pendingRestoreTargetKey != null
        if (awaitingSpecificKey) {
            if (key == state.pendingRestoreTargetKey) {
                state.lastFocusedKey = key
                if (fallbackKey != null) state.lastFocusedFallbackKey = fallbackKey
                if (lazyItemKey != null) state.lastFocusedLazyItemKey = lazyItemKey
                state.pendingRestore = false
                state.pendingRestoreTargetKey = null
            }
            return
        }

        if (key != null) {
            state.lastFocusedKey = key
            state.lastFocusedFallbackKey = fallbackKey
            state.lastFocusedLazyItemKey = lazyItemKey
        } else {
            if (fallbackKey != null) state.lastFocusedFallbackKey = fallbackKey
            if (lazyItemKey != null) state.lastFocusedLazyItemKey = lazyItemKey
        }
        if (state.pendingRestore) {
            state.pendingRestore = false
            state.pendingRestoreTargetKey = null
        }
    }

    fun onFocusLost(route: String, requester: FocusRequester) {
        val state = statesByRoute[route] ?: return
        state.attachedByRequester[requester]?.isFocused = false
        if (state.lastFocusedRequester === requester) {
            state.isCurrentlyFocused = false
        }
    }

    fun detach(route: String, requester: FocusRequester) {
        val state = statesByRoute[route] ?: return
        val existing = state.attachedByRequester.remove(requester)
        if (existing != null) {
            removeAttachedIndices(state, requester, existing)
        }
        if (state.lastFocusedRequester === requester) {
            state.lastFocusedRequester = null
            state.isCurrentlyFocused = false
        }
    }

    fun hasSavedFocusTarget(route: String = activeRoute): Boolean {
        val state = statesByRoute[route] ?: return false
        return state.lastFocusedKey != null ||
            state.lastFocusedFallbackKey != null ||
            state.lastFocusedRequester != null
    }

    fun savedKeyForRoute(route: String = activeRoute): String? =
        statesByRoute[route]?.lastFocusedKey

    fun isRouteCurrentlyFocused(route: String = activeRoute): Boolean =
        statesByRoute[route]?.isCurrentlyFocused == true

    fun savedLazyItemKeyForRoute(route: String = activeRoute): String? =
        statesByRoute[route]?.lastFocusedLazyItemKey

    fun isPendingRestore(route: String = activeRoute): Boolean =
        statesByRoute[route]?.pendingRestore == true

    fun pendingRestoreVersion(route: String = activeRoute): Int =
        statesByRoute[route]?.pendingRestoreVersion ?: 0

    fun markPendingRestore(route: String = activeRoute) {
        val state = stateFor(route)
        state.pendingRestoreTargetKey = state.lastFocusedKey
        state.pendingRestore = true
        state.pendingRestoreVersion++
    }

    fun clearPendingRestore(route: String = activeRoute) {
        val state = statesByRoute[route] ?: return
        state.pendingRestore = false
        state.pendingRestoreTargetKey = null
    }

    fun attachedRequesterForRoute(route: String = activeRoute): FocusRequester? {
        val state = statesByRoute[route] ?: return null
        val keyRequester = state.lastFocusedKey?.let { state.attachedByKey[it] }
        if (keyRequester != null && keyRequester in state.attachedByRequester) {
            return keyRequester
        }
        val activeReq = state.lastFocusedRequester
        if (activeReq != null && activeReq in state.attachedByRequester) {
            return activeReq
        }
        val fallbackReq = state.lastFocusedFallbackKey
            ?.let { state.attachedByFallbackKey[it] }
            ?.firstOrNull { it in state.attachedByRequester }
        return fallbackReq ?: state.attachedByRequester.keys.firstOrNull()
    }

    private fun tryRequestFocus(state: RouteState, requester: FocusRequester?): Boolean {
        val target = if (requester != null) state.attachedByRequester[requester] else null
        if (target == null) return false
        return try {
            requester!!.requestFocus()
            target.isFocused
        } catch (_: IllegalStateException) {
            false
        }
    }

    fun tryRestoreExactForRoute(route: String = activeRoute): Boolean {
        val state = statesByRoute[route] ?: return false
        val targetKey = state.pendingRestoreTargetKey ?: state.lastFocusedKey
        val candidate = if (targetKey != null) {
            state.attachedByKey[targetKey]
        } else {
            state.lastFocusedRequester
        }
        if (tryRequestFocus(state, candidate)) {
            state.pendingRestore = false
            state.pendingRestoreTargetKey = null
            return true
        }
        return false
    }

    fun restoreFallbackForRoute(route: String = activeRoute): Boolean {
        val state = statesByRoute[route] ?: return false
        state.pendingRestore = false
        state.pendingRestoreTargetKey = null

        if (tryRestoreExactForRoute(route)) return true

        val fallbackList = state.lastFocusedFallbackKey?.let { state.attachedByFallbackKey[it] }
        if (!fallbackList.isNullOrEmpty()) {
            for (candidate in fallbackList) {
                if (tryRequestFocus(state, candidate)) return true
            }
        }

        val heroPlay = state.attachedByKey["hero:play"]
        if (tryRequestFocus(state, heroPlay)) return true

        if (tryRequestFocus(state, state.lastFocusedRequester)) return true

        for (candidate in state.attachedByRequester.keys) {
            if (tryRequestFocus(state, candidate)) return true
        }
        return false
    }

    fun restoreFocusForRoute(route: String = activeRoute): Boolean {
        val state = statesByRoute[route] ?: return false
        val target = attachedRequesterForRoute(route) ?: return false
        val focused = tryRequestFocus(state, target)
        if (focused) {
            state.pendingRestore = false
            state.pendingRestoreTargetKey = null
        }
        return focused
    }
}

/**
 * Waits for the next composition/layout frame before attempting route focus restoration,
 * trying exact semantic key restoration first and falling back cleanly if unavailable.
 */
suspend fun TvRouteFocusMemory.restoreFocusAfterFrame(route: String = activeRoute): Boolean {
    if (coroutineContext[MonotonicFrameClock] != null) {
        withFrameNanos { }
    } else {
        awaitFrame()
    }
    return tryRestoreExactForRoute(route) || restoreFallbackForRoute(route)
}

val LocalTvContentFocusMemory = staticCompositionLocalOf<TvRouteFocusMemory?> { null }
val LocalTvContentFocusRoute = staticCompositionLocalOf<String?> { null }
val LocalTvFocusRowScope = compositionLocalOf<TvFocusRowScope?> { null }

/**
 * Attaches an isolated [FocusRequester] to a downstream leaf focus target and records both the live
 * requester and its semantic [focusKey] into [LocalTvContentFocusMemory] whenever focused, returning
 * `this` untouched inside overlays/rails where [LocalTvContentFocusMemory] is scoped to `null`.
 */
fun Modifier.trackTvContentFocus(
    focusKey: String? = null,
    fallbackKey: String? = null,
    lazyItemKey: String? = null
): Modifier = composed {
    val memory = LocalTvContentFocusMemory.current ?: return@composed this
    val requester = remember { FocusRequester() }
    val explicitRoute = LocalTvContentFocusRoute.current
    val route = remember(memory, explicitRoute) { explicitRoute ?: memory.activeRoute }
    val rowScope = LocalTvFocusRowScope.current
    val resolvedFallbackKey = fallbackKey ?: rowScope?.rowKey
    val resolvedLazyItemKey = lazyItemKey ?: rowScope?.lazyItemKey

    DisposableEffect(memory, route, requester, focusKey, resolvedFallbackKey, resolvedLazyItemKey) {
        memory.attach(route, requester, focusKey, resolvedFallbackKey, resolvedLazyItemKey)
        onDispose {
            memory.detach(route, requester)
        }
    }
    this
        .focusRequester(requester)
        .onFocusChanged { state ->
            if (state.isFocused) {
                memory.onFocusGained(
                    route = route,
                    requester = requester,
                    key = focusKey,
                    fallbackKey = resolvedFallbackKey,
                    lazyItemKey = resolvedLazyItemKey
                )
            } else {
                memory.onFocusLost(route, requester)
            }
        }
}

/**
 * Softly feathers the leading horizontal edge of TV scrolling rails using an offscreen alpha
 * mask (`BlendMode.DstIn`) — or a direct gradient scrim when [fadeColor] is supplied —
 * so horizontally scrolled cards dissolve before touching the Left Glass Navigation Rail.
 */
fun Modifier.tvHorizontalLeftFeatherFade(
    enabled: Boolean = true,
    fadeColor: Color? = null,
    fadeStart: Dp = Dimens.tvRailLeftFeatherStart,
    fadeEnd: Dp = Dimens.tvRailLeftFeatherEnd
): Modifier = if (!enabled) {
    this
} else if (fadeColor != null) {
    this.drawWithCache {
        val startPx = fadeStart.toPx().coerceIn(0f, size.width)
        val endPx = fadeEnd.toPx().coerceIn(startPx + 1f, size.width.coerceAtLeast(startPx + 1f))
        val hasRoom = size.width > 1f && size.height > 1f && size.width > endPx
        val fadeTransparent = fadeColor.copy(alpha = 0f)
        val ltrStop = if (hasRoom) (startPx / endPx).coerceIn(0f, 1f) else 0f
        val ltrBrush = if (hasRoom) {
            Brush.horizontalGradient(
                0.0f to fadeColor,
                ltrStop to fadeColor,
                1.0f to fadeTransparent,
                startX = 0f,
                endX = endPx
            )
        } else {
            null
        }
        val rtlStartX = if (hasRoom) (size.width - endPx).coerceAtLeast(0f) else 0f
        val rtlStop = if (hasRoom) ((endPx - startPx) / endPx).coerceIn(0f, 1f) else 1f
        val rtlBrush = if (hasRoom) {
            Brush.horizontalGradient(
                0.0f to fadeTransparent,
                rtlStop to fadeColor,
                1.0f to fadeColor,
                startX = rtlStartX,
                endX = size.width
            )
        } else {
            null
        }
        onDrawWithContent {
            drawContent()
            if (!hasRoom) return@onDrawWithContent
            if (layoutDirection == LayoutDirection.Rtl) {
                val brush = rtlBrush ?: return@onDrawWithContent
                drawRect(
                    brush = brush,
                    topLeft = Offset(rtlStartX, 0f),
                    size = Size(endPx, size.height)
                )
            } else {
                val brush = ltrBrush ?: return@onDrawWithContent
                drawRect(
                    brush = brush,
                    topLeft = Offset.Zero,
                    size = Size(endPx, size.height)
                )
            }
        }
    }
} else {
    this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithCache {
            val hasRoom = size.width > 1f && size.height > 1f
            val startPx = fadeStart.toPx().coerceIn(0f, size.width.coerceAtLeast(0f))
            val endPx = fadeEnd.toPx().coerceIn(startPx + 1f, size.width.coerceAtLeast(startPx + 1f))
            val valid = hasRoom && size.width > endPx
            val brush = if (valid) {
                val startFrac = (startPx / size.width).coerceIn(0f, 1f)
                val endFrac = (endPx / size.width).coerceIn(startFrac, 1f)
                if (layoutDirection == LayoutDirection.Rtl) {
                    val rtlStart = (1f - endFrac).coerceIn(0f, 1f)
                    val rtlEnd = (1f - startFrac).coerceIn(rtlStart, 1f)
                    Brush.horizontalGradient(
                        0.0f to Color.Black,
                        rtlStart to Color.Black,
                        rtlEnd to Color.Transparent,
                        1.0f to Color.Transparent
                    )
                } else {
                    Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        startFrac to Color.Transparent,
                        endFrac to Color.Black,
                        1.0f to Color.Black
                    )
                }
            } else {
                null
            }
            onDrawWithContent {
                drawContent()
                if (brush != null) {
                    drawRect(
                        brush = brush,
                        blendMode = BlendMode.DstIn
                    )
                }
            }
        }
}

/**
 * Resolved glass-to-white surface and ink colors matching Hero buttons, Category notch tabs,
 * and Quick Actions tiles: frosted/milky glass at rest, crisp solid white + dark ink on focus
 * with an instant `snap()` exit so adjacent controls never compete during rapid D-pad navigation.
 */
@Immutable
data class TvGlassFocusColors(
    val containerColor: Color,
    val contentColor: Color,
    val secondaryContentColor: Color,
    val hairlineBorderAlpha: Float,
    val focusProgress: Float = 0f,
) {
    val borderColor: Color get() = Color.White.copy(alpha = hairlineBorderAlpha)
}

@Composable
fun rememberTvGlassFocusColors(
    isFocused: Boolean,
    isSelected: Boolean = false,
    isPrimary: Boolean = false,
    unfocusedContainer: Color = Color.White.copy(alpha = 0.08f),
    selectedContainer: Color = Color.White.copy(alpha = 0.24f),
    primaryUnfocusedContainer: Color = Color.White.copy(alpha = 0.24f),
    focusedContainer: Color = Color.White,
    focusedContentColor: Color = Color(0xFF0B0B0F),
    unfocusedContentColor: Color = Color.White,
    unselectedContentColor: Color = Color.White.copy(alpha = 0.86f),
    unfocusedBorderAlpha: Float = 0.16f,
    selectedBorderAlpha: Float = 0.34f,
    reduceMotion: Boolean = LocalReduceMotion.current,
): TvGlassFocusColors {
    val targetContainer = when {
        isFocused -> focusedContainer
        isSelected -> selectedContainer
        isPrimary -> primaryUnfocusedContainer
        else -> unfocusedContainer
    }
    val targetContent = when {
        isFocused -> focusedContentColor
        isSelected || isPrimary -> unfocusedContentColor
        else -> unselectedContentColor
    }
    val targetBorderAlpha = when {
        isFocused -> 0f
        isSelected -> selectedBorderAlpha
        isPrimary -> 0.28f
        else -> unfocusedBorderAlpha
    }

    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(durationMillis = 110),
        label = "tvGlassFocusContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = targetContent,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(durationMillis = 100),
        label = "tvGlassFocusContent"
    )
    val hairlineBorderAlpha by animateFloatAsState(
        targetValue = targetBorderAlpha,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(durationMillis = 100),
        label = "tvGlassFocusBorderAlpha"
    )
    val focusProgress by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(durationMillis = 110),
        label = "tvGlassFocusProgress"
    )
    val secondaryContentColor = if (isFocused) {
        focusedContentColor.copy(alpha = 0.68f)
    } else {
        Color.White.copy(alpha = 0.60f)
    }

    return TvGlassFocusColors(
        containerColor = containerColor,
        contentColor = contentColor,
        secondaryContentColor = secondaryContentColor,
        hairlineBorderAlpha = hairlineBorderAlpha,
        focusProgress = focusProgress,
    )
}

/**
 * Horizontal D-pad BringIntoViewSpec preserving a leading inset clearance (e.g. TV rail feather)
 * and a subtle trailing margin without jarring viewport jumps.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun rememberTvHorizontalBringIntoViewSpec(
    leadingClearance: Dp,
    trailingClearance: Dp = 32.dp,
): BringIntoViewSpec {
    val defaultSpec = LocalBringIntoViewSpec.current
    val density = LocalDensity.current
    val leadingPx = with(density) { leadingClearance.toPx() }
    val trailingPx = with(density) { trailingClearance.toPx() }
    return remember(defaultSpec, leadingPx, trailingPx) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(
                offset: Float,
                size: Float,
                containerSize: Float,
            ): Float {
                if (containerSize <= 0f || size <= 0f) {
                    return defaultSpec.calculateScrollDistance(offset, size, containerSize)
                }
                val usableWidth = (containerSize - leadingPx - trailingPx).coerceAtLeast(1f)
                if (size >= usableWidth) {
                    return defaultSpec.calculateScrollDistance(offset, size, containerSize)
                }
                return when {
                    offset < leadingPx -> offset - leadingPx
                    offset + size > containerSize - trailingPx -> (offset + size) - (containerSize - trailingPx)
                    else -> 0f
                }
            }
        }
    }
}
