package com.euthopiar.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.ui.navigation.LocalNavbarHazeState
import com.euthopiar.ui.theme.*
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume

/**
 * Visual model for snackbar messages.
 */
data class AppSnackbarData(
    val message: String,
    val actionLabel: String? = null,
    val durationMillis: Long = 3000L,
    private val continuation: CancellableContinuation<AppSnackbarResult>? = null
) {
    fun performAction() {
        if (continuation?.isActive == true) {
            continuation.resume(AppSnackbarResult.ActionPerformed)
        }
    }

    fun dismiss() {
        if (continuation?.isActive == true) {
            continuation.resume(AppSnackbarResult.Dismissed)
        }
    }
}

enum class AppSnackbarResult {
    Dismissed,
    ActionPerformed
}

/**
 * Controller/host state managing queue and presentation of snackbars.
 */
@Stable
class AppSnackbarHostState {
    private val mutex = Mutex()

    var currentSnackbarData by mutableStateOf<AppSnackbarData?>(null)
        private set

    suspend fun showSnackbar(
        message: String,
        actionLabel: String? = null,
        durationMillis: Long = 3000L
    ): AppSnackbarResult {
        currentSnackbarData?.dismiss()
        return mutex.withLock {
            try {
                suspendCancellableCoroutine { continuation ->
                    currentSnackbarData = AppSnackbarData(
                        message = message,
                        actionLabel = actionLabel,
                        durationMillis = durationMillis,
                        continuation = continuation
                    )
                }
            } finally {
                currentSnackbarData = null
            }
        }
    }
}

/**
 * Controller interface for triggering snackbars across the app composition tree.
 */
interface SnackbarController {
    fun show(
        message: String,
        actionLabel: String? = null,
        durationMillis: Long = 3000L,
        onAction: (() -> Unit)? = null
    )
}

@Stable
class AppSnackbarController(
    val hostState: AppSnackbarHostState,
    private val coroutineScope: kotlinx.coroutines.CoroutineScope
) : SnackbarController {
    override fun show(
        message: String,
        actionLabel: String?,
        durationMillis: Long,
        onAction: (() -> Unit)?
    ) {
        coroutineScope.launch {
            val result = hostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                durationMillis = durationMillis
            )
            if (result == AppSnackbarResult.ActionPerformed) {
                onAction?.invoke()
            }
        }
    }
}

val LocalSnackbarController = staticCompositionLocalOf<SnackbarController> {
    object : SnackbarController {
        override fun show(
            message: String,
            actionLabel: String?,
            durationMillis: Long,
            onAction: (() -> Unit)?
        ) {
            // Fallback for previews and unattached hierarchies
        }
    }
}

/**
 * Standard token-based Snackbar presentation component (SurfaceMid, ShapeM, hairline border).
 */
@Composable
fun AppSnackbar(
    snackbarData: AppSnackbarData,
    modifier: Modifier = Modifier
) {
    val windowDimensions = rememberWindowDimensions()
    val isTv = windowDimensions.isTV
    val isAmoled = LocalAmoledMode.current
    val reduceMotion = LocalReduceMotion.current
    val isLowEndDevice = LocalLowEndDevice.current
    val heroMoodColor = LocalHeroMoodState.current.targetColor
    val navbarHazeState = LocalNavbarHazeState.current

    val containerModifier = if (isTv) {
        modifier
            .widthIn(min = 320.dp, max = 520.dp)
            .heroMoodGlassSurface(
                shape = ShapeM,
                moodColor = heroMoodColor,
                isAmoled = isAmoled,
                hazeState = if (isLowEndDevice) null else navbarHazeState,
                blurRadius = GlassDefaults.BlurRadius,
                borderWidth = HairlineWidth,
                topLightAlpha = 0.11f,
                catchlightAlpha = 0.36f
            )
            .padding(horizontal = 18.dp, vertical = 12.dp)
    } else {
        modifier
            .fillMaxWidth()
            .clip(ShapeM)
            .background(if (isAmoled) Color.Black.copy(alpha = 0.94f) else SurfaceMid)
            .border(HairlineWidth, Outline, ShapeM)
            .padding(horizontal = Dimens.spacing16, vertical = Dimens.spacing12)
    }

    Row(
        modifier = containerModifier
            .semantics {
                liveRegion = LiveRegionMode.Polite
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = snackbarData.message,
            style = if (isTv) {
                AppTypography.bodyMedium.copy(
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    color = Color.White.copy(alpha = 0.94f)
                )
            } else {
                AppTypography.bodyMedium.copy(color = TextPrimary)
            },
            modifier = Modifier.weight(1f, fill = !isTv)
        )

        if (snackbarData.actionLabel != null) {
            Spacer(modifier = Modifier.width(Dimens.spacing12))
            if (isTv) {
                var actionFocused by remember { mutableStateOf(false) }
                val focusColors = rememberTvGlassFocusColors(
                    isFocused = actionFocused,
                    isPrimary = true,
                    primaryUnfocusedContainer = Color.White.copy(alpha = 0.14f),
                    unfocusedBorderAlpha = 0.24f,
                    reduceMotion = reduceMotion
                )
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 64.dp, minHeight = Dimens.minTouchTarget)
                        .tvClickable(
                            shape = ShapeS,
                            role = Role.Button,
                            onClickLabel = snackbarData.actionLabel,
                            focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                            pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                            focusedBorderWidth = 0.dp,
                            focusedElevation = 0.dp,
                            onFocusChange = { actionFocused = it },
                            onClick = { snackbarData.performAction() }
                        )
                        .clip(ShapeS)
                        .background(focusColors.containerColor)
                        .then(
                            if (focusColors.hairlineBorderAlpha > 0.01f) {
                                Modifier.border(HairlineWidth, focusColors.borderColor, ShapeS)
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = snackbarData.actionLabel,
                        style = AppTypography.labelLarge.copy(
                            fontSize = 16.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = focusColors.contentColor
                        )
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(ShapeS)
                        .defaultMinSize(minWidth = 56.dp, minHeight = Dimens.minTouchTarget)
                        .pressable(
                            role = Role.Button,
                            onClickLabel = snackbarData.actionLabel
                        ) {
                            snackbarData.performAction()
                        }
                        .padding(horizontal = Dimens.spacing12, vertical = Dimens.spacing8),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = snackbarData.actionLabel,
                        style = AppTypography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * Host container for AppSnackbar that respects navigation bar insets and bottom navigation bar height.
 */
@Composable
fun AppSnackbarHost(
    hostState: AppSnackbarHostState,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = Dimens.spacing16
) {
    val windowDimensions = rememberWindowDimensions()
    val isTv = windowDimensions.isTV
    val reduceMotion = LocalReduceMotion.current
    val currentData = hostState.currentSnackbarData
    var displayedData by remember { mutableStateOf<AppSnackbarData?>(null) }
    if (currentData != null) {
        displayedData = currentData
    }

    LaunchedEffect(currentData) {
        if (currentData != null) {
            delay(currentData.durationMillis)
            currentData.dismiss()
        }
    }

    val enterSpec = if (reduceMotion) {
        fadeIn(snap())
    } else {
        fadeIn(tween(Motion.DurationStandard, easing = Motion.EmphasizedDecelerateEasing)) + slideInVertically(
            animationSpec = tween(Motion.DurationStandard, easing = Motion.EmphasizedDecelerateEasing),
            initialOffsetY = { it / 2 }
        )
    }
    val exitSpec = if (reduceMotion) {
        fadeOut(snap())
    } else {
        fadeOut(tween(Motion.DurationHudExit, easing = Motion.EasingExit)) + slideOutVertically(
            animationSpec = tween(Motion.DurationHudExit, easing = Motion.EasingExit),
            targetOffsetY = { it / 2 }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(
                bottom = if (isTv) maxOf(bottomPadding, Dimens.tvRailOuterMarginVertical) else bottomPadding,
                start = if (isTv) Dimens.tvRailClearanceStart else Dimens.spacing16,
                end = if (isTv) windowDimensions.horizontalMargin else Dimens.spacing16
            ),
        contentAlignment = if (isTv) Alignment.BottomEnd else Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = currentData != null,
            enter = enterSpec,
            exit = exitSpec
        ) {
            displayedData?.let { data ->
                AppSnackbar(snackbarData = data)
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0F)
@Composable
private fun AppSnackbarPreview() {
    AppSnackbar(
        snackbarData = AppSnackbarData(
            message = "Removed from Watchlist",
            actionLabel = "Undo"
        )
    )
}
