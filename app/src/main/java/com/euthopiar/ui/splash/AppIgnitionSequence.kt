package com.euthopiar.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.euthopiar.R
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Background
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.rememberWindowDimensions
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val BreathingEasing = CubicBezierEasing(0.40f, 0.0f, 0.60f, 1.0f)

private const val IGNITION_MIN_DELAY_MS = 200L
private const val IGNITION_DATA_TIMEOUT_MS = 450L
private const val IGNITION_DOCK_CAP_MS = 220L

/**
 * Wordmark-centric app ignition & shared coordinate docking unfurl.
 * Caps total boot hold to <= 700ms so Home's skeleton renders promptly even on slow networks.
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

    val isDesktop = com.euthopiar.ui.navigation.NavChrome.desktopChrome

    if (reduceMotion) {
        LaunchedEffect(reduceMotion) {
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
        ) {
            if (isDesktop) {
                Text(
                    text = "Port of Euthopiar",
                    style = AppTypography.labelMedium.copy(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 13.sp,
                        letterSpacing = 0.04.em,
                        color = Color.White.copy(alpha = 0.52f)
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 28.dp, bottom = 24.dp)
                )
            }
        }
        return
    }

    val breathingClock = remember { Animatable(0f) }
    val dockClock = remember { Animatable(0f) }

    LaunchedEffect(reduceMotion) {
        val breathingJob = if (!reduceMotion) {
            launch {
                breathingClock.animateTo(
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 950, easing = BreathingEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )
            }
        } else {
            null
        }

        val minDelayJob = launch { delay(IGNITION_MIN_DELAY_MS) }

        withTimeoutOrNull(IGNITION_DATA_TIMEOUT_MS) {
            combine(
                AppLaunchCoordinator.isHomeDataReady,
                AppLaunchCoordinator.destinationMode
            ) { homeReady, mode ->
                homeReady || mode == LaunchDestinationMode.ONBOARDING || mode == LaunchDestinationMode.PIN_LOCK
            }.first { it }
        }

        minDelayJob.join()
        breathingJob?.cancel()

        withTimeoutOrNull(IGNITION_DOCK_CAP_MS) {
            dockClock.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = 0.95f,
                    stiffness = 720f
                )
            )
        }
        dockClock.snapTo(1.0f)

        AppLaunchCoordinator.notifyIgnitionFinished()
        onIgnitionFinished()
    }

    var textWidthPx by remember { mutableFloatStateOf(with(density) { 148.dp.toPx() }) }
    var textHeightPx by remember { mutableFloatStateOf(with(density) { 24.dp.toPx() }) }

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
                    contentDescription = if (isDesktop) "Lumi Logo" else "Euthopiar Logo",
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (isDesktop) "LUMI" else "EUTHOPIAR",
                    style = AppTypography.titleMedium.copy(
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        letterSpacing = 0.20.em,
                        color = Color.White
                    )
                )
                if (isTv && !isDesktop) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(HairlineWidth, Color.White.copy(alpha = 0.34f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "TV",
                            style = AppTypography.badge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = Color.White,
                            ),
                        )
                    }
                }
            }
        }

        if (isDesktop) {
            Text(
                text = "Port of Euthopiar",
                style = AppTypography.labelMedium.copy(
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    letterSpacing = 0.04.em,
                    color = Color.White.copy(alpha = 0.52f)
                ),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 28.dp, bottom = 24.dp)
                    .graphicsLayer {
                        val dock = dockClock.value
                        alpha = if (dock <= 0.15f) 1f else (1f - ((dock - 0.15f) / 0.65f)).coerceIn(0f, 1f)
                    }
            )
        }
    }
}
