package com.euthopiar.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import com.euthopiar.R
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Background
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.rememberWindowDimensions
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

// Fluid Decelerated Easing Curves (Emil Kowalski / Apple Deceleration)
private val SharedDockEasing = CubicBezierEasing(0.12f, 0.98f, 0.24f, 1.0f)
private val BreathingEasing = CubicBezierEasing(0.40f, 0.0f, 0.60f, 1.0f)

/**
 * Wordmark-Centric App Ignition & Shared Coordinate Docking Unfurl.
 *
 * Implements:
 * - Emil Kowalski: Shared geometry docking, velocity continuity, zero artificial latency, zero recomposition.
 * - Leonxlnx Taste-Skill v2: Luxury of calm, typography dignity, elimination of strikethrough/neon gimmicks.
 * - Peter Bakaus Impeccable: Zero CLS, RenderThread hardware acceleration, display color science.
 */
@Composable
fun AppIgnitionSequence(
    onIgnitionFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val isAmoled = LocalAmoledMode.current
    val isTv = rememberWindowDimensions().isTV
    val density = LocalDensity.current
    val ignitionFocusRequester = remember { FocusRequester() }

    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val statusBarTopPx = with(density) { statusBarTopPadding.toPx() }
    val targetLeftX = with(density) { (if (isTv) 42.dp else 16.dp).toPx() }
    val headerHeightPx = with(density) { 56.dp.toPx() }

    val destinationMode by AppLaunchCoordinator.destinationMode.collectAsState()
    val reportedTarget by AppLaunchCoordinator.wordmarkTargetOffset.collectAsState()

    LaunchedEffect(Unit) {
        runCatching { ignitionFocusRequester.requestFocus() }
    }

    // Reduced motion fast path
    if (reduceMotion) {
        LaunchedEffect(Unit) {
            delay(120L)
            AppLaunchCoordinator.notifyIgnitionFinished()
            onIgnitionFinished()
        }
        Box(
            modifier = modifier
                .fillMaxSize()
                .focusRequester(ignitionFocusRequester)
                .focusable()
                .onPreviewKeyEvent { true }
                .background(if (isAmoled) Color.Black else Background)
        )
        return
    }

    // Animation clocks (driven on frame pulse without causing recomposition)
    val breathingClock = remember { Animatable(0f) }
    val dockClock = remember { Animatable(0f) }

    // Dynamic Early Release Orchestrator
    LaunchedEffect(Unit) {
        val breathingJob = launch {
            breathingClock.animateTo(
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 950, easing = BreathingEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )
        }

        // Minimum fluid settling duration to establish visual anchor
        val minDelayJob = launch { delay(300L) }

        // Wait directly for Home catalog data to be 100% ready or Onboarding/PIN Lock fast path (safety ceiling of 8000ms for dead network)
        withTimeoutOrNull(8000L) {
            combine(
                AppLaunchCoordinator.isHomeDataReady,
                AppLaunchCoordinator.destinationMode
            ) { homeReady, mode ->
                homeReady || mode == LaunchDestinationMode.ONBOARDING || mode == LaunchDestinationMode.PIN_LOCK
            }.first { it }
        }

        // Ensure minimum visual anchor presence
        minDelayJob.join()

        breathingJob.cancel()

        // Phase 2: Shared Coordinate Docking with Apple/Emil spring physics (velocity continuity)
        dockClock.animateTo(
            targetValue = 1.0f,
            animationSpec = spring(
                dampingRatio = 0.90f,
                stiffness = 320f
            )
        )

        AppLaunchCoordinator.notifyIgnitionFinished()
        onIgnitionFinished()
    }

    var textWidthPx by remember { mutableFloatStateOf(with(density) { 136.dp.toPx() }) }
    var textHeightPx by remember { mutableFloatStateOf(with(density) { 22.dp.toPx() }) }

    val baseBg = if (isAmoled) Color.Black else Background

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(ignitionFocusRequester)
            .focusable()
            .onPreviewKeyEvent { true }
    ) {
        val screenWidthPx = constraints.maxWidth.toFloat()
        val screenHeightPx = constraints.maxHeight.toFloat()

        // Child backdrop Box with dark background & radial glow fading out (strict #000000 on AMOLED)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val dock = dockClock.value
                    alpha = if (dock <= 0.15f) 1f else (1f - ((dock - 0.15f) / 0.70f)).coerceIn(0f, 1f)
                }
                .background(baseBg)
                .drawWithCache {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseRadius = 220.dp.toPx()
                    val lcdColors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color(0xFFB0C0D8).copy(alpha = 0.12f),
                        Color(0xFF2A3444).copy(alpha = 0.05f),
                        Color(0xFF12151B).copy(alpha = 0.012f),
                        Color.Transparent
                    )

                    onDrawBehind {
                        if (!isAmoled) {
                            val breath = breathingClock.value
                            val dock = dockClock.value
                            val currentRadius = (baseRadius + 28.dp.toPx() * breath * (1f - dock)) * (1f - dock * 0.45f)
                            val currentAlpha = (1f - dock).coerceIn(0f, 1f)

                            if (currentAlpha > 0.01f) {
                                val brush = Brush.radialGradient(
                                    colors = lcdColors,
                                    center = center,
                                    radius = currentRadius.coerceAtLeast(10f)
                                )
                                drawCircle(brush = brush, center = center, radius = currentRadius, alpha = currentAlpha)
                            }
                        }
                    }
                }
        )

        // Shared Docking Wordmark ("EUTHOPIAR")
        // Starts centered with hero presence (1.35x scale) and glides smoothly into TopHeaderBar / TV Rail origin
        val isNonHome = destinationMode == LaunchDestinationMode.ONBOARDING || destinationMode == LaunchDestinationMode.PIN_LOCK

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .graphicsLayer {
                    val dock = dockClock.value
                    val breath = breathingClock.value
                    val liveMode = destinationMode
                    val liveTarget = reportedTarget
                    val nonHome = liveMode == LaunchDestinationMode.ONBOARDING || liveMode == LaunchDestinationMode.PIN_LOCK

                    val startScale = 1.35f
                    val startLeftX = (screenWidthPx - (textWidthPx * startScale)) / 2f
                    val startTopY = (screenHeightPx - textHeightPx) / 2f

                    if (nonHome) {
                        val currentScale = startScale + (0.07f * dock)
                        translationX = startLeftX
                        translationY = startTopY
                        scaleX = currentScale
                        scaleY = currentScale
                        alpha = (1f - dock).coerceIn(0f, 1f)
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    } else {
                        val targetScale = if (isTv) 0.90f else 1.00f
                        val currentScale = (startScale + (0.03f * breath * (1f - dock))) + (targetScale - startScale) * dock

                        val resolvedTargetLeftX = if (isTv) targetLeftX else (liveTarget?.x ?: targetLeftX)
                        val resolvedTargetTopY = if (isTv) {
                            (screenHeightPx * 0.34f).coerceAtLeast(statusBarTopPx + 24f)
                        } else {
                            liveTarget?.y ?: (statusBarTopPx + ((headerHeightPx - textHeightPx) / 2f).coerceAtLeast(0f))
                        }

                        val currentX = startLeftX + (resolvedTargetLeftX - startLeftX) * dock
                        val currentY = startTopY + (resolvedTargetTopY - startTopY) * dock

                        translationX = currentX
                        translationY = currentY
                        scaleX = currentScale
                        scaleY = currentScale
                        alpha = if (isTv && dock > 0.72f) (1f - ((dock - 0.72f) / 0.28f)).coerceIn(0f, 1f) else 1f
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                }
                .onSizeChanged { size ->
                    if (size.width > 0) {
                        textWidthPx = size.width.toFloat()
                        textHeightPx = size.height.toFloat()
                    }
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.euthopiar_logo_e),
                    contentDescription = "Euthopiar Logo",
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "EUTHOPIAR",
                    style = AppTypography.titleMedium.copy(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        letterSpacing = 0.20.em,
                        color = Color.White
                    )
                )
                if (isTv) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "TV",
                            style = TextStyle(
                                fontFamily = AppFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp,
                                color = Color.White,
                            ),
                        )
                    }
                }
            }
        }
    }
}
