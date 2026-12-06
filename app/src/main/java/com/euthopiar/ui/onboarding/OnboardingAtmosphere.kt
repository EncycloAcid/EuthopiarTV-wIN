package com.euthopiar.ui.onboarding

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalLowEndDevice
import com.euthopiar.ui.theme.LocalReduceMotion
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Onboarding Design Tokens & Atmosphere.
 * Bold, minimal, modern, cinematic design language.
 */
object OnboardingTokens {
    val DarkBackground = Color(0xFF0B0B0F)
    val AmoledBackground = Color(0xFF000000)

    val GlassFill = Color.White.copy(alpha = 0.07f)
    val GlassFillPressed = Color.White.copy(alpha = 0.10f)
    val GlassFallbackFill = Color.White.copy(alpha = 0.12f)
    val GlassHairlineBorder = Color.White.copy(alpha = 0.16f)
    val HairlineDivider = Color.White.copy(alpha = 0.14f)

    // Soft Haze Atmosphere Blobs (muted indigo, rose, teal at 20-30% opacity)
    val HazeIndigo = Color(0xFF262D4A)
    val HazeRose = Color(0xFF4A2635)
    val HazeTeal = Color(0xFF1E3A3A)

    val TextDarkButton = Color(0xFF0B0B0F)
    val TextMuted55 = Color.White.copy(alpha = 0.55f)
    val TextMuted50 = Color.White.copy(alpha = 0.50f)
    val TextMuted45 = Color.White.copy(alpha = 0.45f)
    val TextMuted70 = Color.White.copy(alpha = 0.70f)
    val TextWhite90 = Color.White.copy(alpha = 0.90f)
    val TextWhite18 = Color.White.copy(alpha = 0.18f)

    val HairlineWidth = 0.5.dp
}

/**
 * Draws the persistent background behind onboarding content.
 * Normal dark mode: near-black page background plus soft blurred haze blobs
 * (muted indigo, rose, teal at 20-30% opacity) that never scroll with content.
 * AMOLED mode: pure #000000 and haze is completely OFF.
 */
@Composable
fun Modifier.onboardingBackground(isAmoled: Boolean = LocalAmoledMode.current): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val shouldDrift = !isAmoled && !reduceMotion

    val drift1: Float
    val drift2: Float
    if (shouldDrift) {
        val infiniteTransition = rememberInfiniteTransition(label = "onboardingAmbientHaze")
        drift1 = infiniteTransition.animateFloat(
            initialValue = -16f,
            targetValue = 18f,
            animationSpec = infiniteRepeatable(
                animation = tween(26000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "hazeDrift1",
        ).value
        drift2 = infiniteTransition.animateFloat(
            initialValue = 14f,
            targetValue = -16f,
            animationSpec = infiniteRepeatable(
                animation = tween(30000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "hazeDrift2",
        ).value
    } else {
        drift1 = 0f
        drift2 = 0f
    }

    val baseColor = if (isAmoled) OnboardingTokens.AmoledBackground else OnboardingTokens.DarkBackground

    return this
        .background(baseColor)
        .drawWithCache {
            if (isAmoled) {
                onDrawBehind { }
            } else {
                val maxDim = maxOf(size.width, size.height).coerceAtLeast(1f)
                val indigoBaseX = size.width * 0.90f
                val indigoBaseY = size.height * 0.15f
                val roseBaseX = size.width * 0.10f
                val roseBaseY = size.height * 0.80f
                val tealBaseX = size.width * 0.20f
                val tealBaseY = size.height * 0.40f

                val indigoBrush = Brush.radialGradient(
                    0.00f to OnboardingTokens.HazeIndigo.copy(alpha = 0.25f),
                    0.25f to OnboardingTokens.HazeIndigo.copy(alpha = 0.15f),
                    0.55f to OnboardingTokens.HazeIndigo.copy(alpha = 0.06f),
                    0.80f to OnboardingTokens.HazeIndigo.copy(alpha = 0.015f),
                    1.00f to Color.Transparent,
                    center = Offset.Zero,
                    radius = maxDim * 1.10f,
                )
                val roseBrush = Brush.radialGradient(
                    0.00f to OnboardingTokens.HazeRose.copy(alpha = 0.20f),
                    0.28f to OnboardingTokens.HazeRose.copy(alpha = 0.12f),
                    0.55f to OnboardingTokens.HazeRose.copy(alpha = 0.045f),
                    0.80f to OnboardingTokens.HazeRose.copy(alpha = 0.01f),
                    1.00f to Color.Transparent,
                    center = Offset.Zero,
                    radius = maxDim * 1.05f,
                )
                val tealBrush = Brush.radialGradient(
                    0.00f to OnboardingTokens.HazeTeal.copy(alpha = 0.18f),
                    0.30f to OnboardingTokens.HazeTeal.copy(alpha = 0.09f),
                    0.60f to OnboardingTokens.HazeTeal.copy(alpha = 0.035f),
                    1.00f to Color.Transparent,
                    center = Offset.Zero,
                    radius = maxDim * 0.90f,
                )

                onDrawBehind {
                    val ix = indigoBaseX + drift1
                    val iy = indigoBaseY + drift2
                    translate(left = ix, top = iy) {
                        drawRect(brush = indigoBrush, topLeft = Offset(-ix, -iy), size = size)
                    }

                    val rx = roseBaseX + drift2
                    val ry = roseBaseY + drift1
                    translate(left = rx, top = ry) {
                        drawRect(brush = roseBrush, topLeft = Offset(-rx, -ry), size = size)
                    }

                    val tx = tealBaseX + drift1
                    val ty = tealBaseY - drift2
                    translate(left = tx, top = ty) {
                        drawRect(brush = tealBrush, topLeft = Offset(-tx, -ty), size = size)
                    }
                }
            }
        }
}

/**
 * Standard frosted glass surface helper for onboarding controls.
 * - White at ~7% fill with 0.35x Haze blur sampling on API 31+ (disabled on low-end devices)
 * - Pure #000000 @ 92% alpha in AMOLED mode with crisp hairline border
 */
fun Modifier.onboardingGlassSurface(
    shape: Shape,
    hazeState: HazeState? = null,
    isAmoled: Boolean = false,
    customFill: Color? = null,
    fallbackFill: Color? = null,
    borderAlpha: Float = 0.16f,
): Modifier = if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
    this
        .clip(shape)
        .background(com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground, shape)
        .border(1.dp, com.euthopiar.ui.theme.LauncherStyle.BorderSubtle, shape)
} else composed {
    val isLowEndDevice = LocalLowEndDevice.current
    val canBlur = com.euthopiar.ui.navigation.NavChrome.useLiveBlur &&
        !isLowEndDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hazeState != null && !isAmoled
    val resolvedCustomFill = customFill ?: OnboardingTokens.GlassFill
    val resolvedFallback = if (isAmoled) {
        Color.Black.copy(alpha = 0.92f)
    } else {
        fallbackFill ?: OnboardingTokens.GlassFallbackFill
    }
    val resolvedBorderAlpha = if (isAmoled) maxOf(borderAlpha, 0.22f) else borderAlpha

    this
        .clip(shape)
        .then(
            if (canBlur) {
                Modifier.hazeEffect(state = hazeState!!) {
                    blurRadius = 18.dp
                    inputScale = HazeInputScale.Fixed(0.35f)
                    noiseFactor = GlassDefaults.NoiseFactor
                    tints = listOf(HazeTint(resolvedCustomFill))
                    fallbackTint = HazeTint(resolvedFallback)
                }
            } else {
                Modifier.background(resolvedFallback, shape)
            },
        )
        .border(
            width = OnboardingTokens.HairlineWidth,
            color = Color.White.copy(alpha = resolvedBorderAlpha),
            shape = shape,
        )
}

/**
 * Backward compatibility extension for existing callers.
 */
fun Modifier.onboardingTwilightBackground(): Modifier = this.drawBehind {
    drawRect(
        color = if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
            com.euthopiar.ui.theme.LauncherStyle.PageBackground
        } else {
            OnboardingTokens.DarkBackground
        }
    )
}

/**
 * Directional vertical specular glass sheen border for floating cards.
 */
fun Modifier.onboardingCardBorder(
    cornerRadius: Dp = 16.dp,
    strokeWidth: Dp = OnboardingTokens.HairlineWidth,
): Modifier = border(
    width = strokeWidth,
    color = OnboardingTokens.GlassHairlineBorder,
    shape = RoundedCornerShape(cornerRadius),
)

/**
 * Widescreen 16:9 TV ambient canvas:
 * - Non-AMOLED: Deep #0B0B0F canvas sculpted with uneven diagonal chiaroscuro gradient lighting
 *   (soft indigo-slate plume over top-right poster showcase, deep warm charcoal wash bottom-left).
 * - AMOLED: Strict #000000 true black with all ambient plumes turned off.
 */
@Composable
fun Modifier.onboardingTvBackground(isAmoled: Boolean = LocalAmoledMode.current): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val plumeWeight by animateFloatAsState(
        targetValue = if (isAmoled) 0f else 1f,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 260, easing = LinearOutSlowInEasing),
        label = "tvOnboardingPlumeWeight",
    )

    return this.drawWithCache {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)

        val indigoBrush = Brush.radialGradient(
            0.00f to OnboardingTokens.HazeIndigo.copy(alpha = 0.25f),
            0.25f to OnboardingTokens.HazeIndigo.copy(alpha = 0.15f),
            0.55f to OnboardingTokens.HazeIndigo.copy(alpha = 0.055f),
            0.80f to OnboardingTokens.HazeIndigo.copy(alpha = 0.015f),
            1.00f to Color.Transparent,
            center = Offset(w * 0.78f, h * 0.18f),
            radius = w * 0.65f,
        )
        val tealBrush = Brush.radialGradient(
            0.00f to OnboardingTokens.HazeTeal.copy(alpha = 0.18f),
            0.28f to OnboardingTokens.HazeTeal.copy(alpha = 0.10f),
            0.56f to OnboardingTokens.HazeTeal.copy(alpha = 0.04f),
            0.82f to OnboardingTokens.HazeTeal.copy(alpha = 0.01f),
            1.00f to Color.Transparent,
            center = Offset(w * 0.90f, h * 0.88f),
            radius = w * 0.54f,
        )
        val roseBrush = Brush.radialGradient(
            0.00f to OnboardingTokens.HazeRose.copy(alpha = 0.16f),
            0.28f to OnboardingTokens.HazeRose.copy(alpha = 0.09f),
            0.56f to OnboardingTokens.HazeRose.copy(alpha = 0.035f),
            0.82f to OnboardingTokens.HazeRose.copy(alpha = 0.01f),
            1.00f to Color.Transparent,
            center = Offset(w * 0.14f, h * 0.84f),
            radius = w * 0.58f,
        )

        onDrawBehind {
            val weight = plumeWeight
            val bg = when {
                weight <= 0.01f -> OnboardingTokens.AmoledBackground
                weight >= 0.99f -> OnboardingTokens.DarkBackground
                else -> lerp(OnboardingTokens.AmoledBackground, OnboardingTokens.DarkBackground, weight)
            }
            drawRect(color = bg)
            if (weight > 0.01f) {
                drawRect(brush = indigoBrush, alpha = weight)
                drawRect(brush = tealBrush, alpha = weight)
                drawRect(brush = roseBrush, alpha = weight)
            }
        }
    }
}
