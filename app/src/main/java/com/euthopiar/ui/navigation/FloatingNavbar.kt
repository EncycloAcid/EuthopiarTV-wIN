package com.euthopiar.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import android.os.Build
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import com.euthopiar.data.profile.ProfileManager
import com.euthopiar.ui.profile.ProfileAvatarImage
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalHeroMoodState
import com.euthopiar.ui.theme.heroMoodGlassSurface
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import com.euthopiar.R
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.euthopiar.data.preferences.NavbarStyle
import com.euthopiar.ui.components.LocalTvContentFocusMemory
import com.euthopiar.ui.components.TvRouteFocusMemory
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.components.tvFocusable
import com.euthopiar.ui.icons.EuthopiarIcons
import com.euthopiar.ui.icons.NavIconSet
import com.euthopiar.ui.theme.Accent
import com.euthopiar.ui.theme.AppleDecelCurve
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.HudExitEasing
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.Motion
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextTertiary
import com.euthopiar.ui.theme.pressable

val LocalTvRailFocused = compositionLocalOf { mutableStateOf(false) }

/**
 * Provides a [FocusRequester] attached to the TV [AdaptiveNavigationRail] tab group so first-column
 * content cards whose geometry sits shifted right (e.g. Top 10 rank #1) or top notch controls can
 * route D-pad Left directly into the active rail tab without accidentally falling into a lower row.
 */
val LocalTvRailFocusRequester = compositionLocalOf<FocusRequester?> { null }

enum class NavTab(
    val route: String,
    val title: String,
    val iconSet: NavIconSet
) {
    HOME("home", "Home", EuthopiarIcons.Home),
    SEARCH("search", "Search", EuthopiarIcons.Search),
    LIBRARY("library", "Library", EuthopiarIcons.Library),
    PROFILE("profile", "Profile", EuthopiarIcons.Profile);

    val selectedIcon: ImageVector get() = iconSet.filled
    val unselectedIcon: ImageVector get() = iconSet.outlined
}

/**
 * Normalizes a navigation route for matching against [NavTab] items.
 * Strips query parameters from '?' onward, trims path slashes, and resolves route aliases & subpaths.
 */
fun normalizeNavTabRoute(route: String?): String {
    if (route.isNullOrBlank()) return NavTab.HOME.route
    val base = route.substringBefore('?').trim().trim('/')
    return when {
        base == "settings" || base.startsWith("settings/") || base == "profile" || base.startsWith("profile/") -> NavTab.PROFILE.route
        base == "downloads" || base.startsWith("downloads/") || base == "library" || base.startsWith("library/") -> NavTab.LIBRARY.route
        base == "search" || base.startsWith("search/") -> NavTab.SEARCH.route
        base == "home" || base.startsWith("home/") -> NavTab.HOME.route
        else -> base
    }
}

val LocalNavbarHazeState = compositionLocalOf<HazeState?> { null }

/**
 * Apple Liquid Glass Bottom Navigation Bar.
 * Features:
 * - 5-layer optical glass simulation (tint, diffuse ambient reflection, inner bevel, specular rim)
 * - Fluid sliding liquid lens selection indicator with asymmetric spring morphing
 * - Micro-compression touch scale (0.94x) + tactile haptic feedback
 * - Supports both Floating Pill and Edge-to-Edge Docked styles
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun FloatingNavbar(
    currentRoute: String,
    onTabSelected: (NavTab) -> Unit,
    onTabReselected: ((NavTab) -> Unit)? = null,
    style: NavbarStyle = NavbarStyle.FLOATING,
    modifier: Modifier = Modifier,
    isVisible: Boolean = true
) {
    val hazeState = LocalNavbarHazeState.current
    val reduceMotion = LocalReduceMotion.current
    val isImeVisible = WindowInsets.isImeVisible
    val effectivelyVisible = isVisible && !isImeVisible

    val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val hideDistance = maxOf(144.dp, 94.dp + navBarBottomInset + 16.dp)

    val navOffsetY by animateDpAsState(
        targetValue = if (effectivelyVisible) 0.dp else hideDistance,
        animationSpec = if (reduceMotion) {
            snap()
        } else if (effectivelyVisible) {
            spring(dampingRatio = 0.82f, stiffness = 380f)
        } else {
            spring(dampingRatio = 0.88f, stiffness = 420f)
        },
        label = "navbarScrollOffset"
    )

    val tabs = NavTab.entries
    val normalizedRoute = normalizeNavTabRoute(currentRoute)
    val selectedIndex = tabs.indexOfFirst { it.route == normalizedRoute }.coerceAtLeast(0)

    val shape = when (style) {
        NavbarStyle.FLOATING -> RoundedCornerShape(24.dp)
        NavbarStyle.DOCKED -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val hidePx = hideDistance.toPx()
                translationY = navOffsetY.toPx()
                alpha = if (hidePx > 0f) (1f - (navOffsetY.toPx() / hidePx)).coerceIn(0f, 1f) else 1f
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        val containerModifier = when (style) {
            NavbarStyle.FLOATING -> {
                Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = Dimens.spacing12)
                    .widthIn(min = 280.dp, max = 328.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.18f),
                        spotColor = Color.Black.copy(alpha = 0.22f)
                    )
                    .frostedGlassSurface(
                        shape = shape,
                        hazeState = hazeState
                    )
            }
            NavbarStyle.DOCKED -> {
                Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 8.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.18f),
                        spotColor = Color.Black.copy(alpha = 0.22f)
                    )
                    .frostedGlassSurface(
                        shape = shape,
                        hazeState = hazeState
                    )
                    .navigationBarsPadding()
                    .padding(vertical = Dimens.spacing8)
            }
        }

        Box(containerModifier) {
            NavbarRow(
                tabs = tabs,
                selectedIndex = selectedIndex,
                height = 70.dp,
                reduceMotion = reduceMotion,
                style = style,
                onTabSelected = onTabSelected,
                onTabReselected = onTabReselected
            )
        }
    }
}

@Composable
private fun NavbarRow(
    tabs: List<NavTab>,
    selectedIndex: Int,
    height: androidx.compose.ui.unit.Dp,
    reduceMotion: Boolean,
    style: NavbarStyle = NavbarStyle.FLOATING,
    onTabSelected: (NavTab) -> Unit,
    onTabReselected: ((NavTab) -> Unit)?
) {
    val haptic = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val count = tabs.size

    val indicatorIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = 0.76f,
                stiffness = 420f
            )
        },
        label = "pillIndicator"
    )

    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
    ) {
        // Liquid glass lens drawn entirely in draw phase (0 recompositions on animation)
        Box(
            Modifier
                .matchParentSize()
                .drawBehind {
                    if (count == 0 || size.width <= 0f) return@drawBehind
                    val tabW = size.width / count
                    var l = indicatorIndex * tabW
                    var r = l + tabW
                    if (rtl) {
                        val nl = size.width - r
                        val nr = size.width - l
                        l = nl
                        r = nr
                    }
                    drawGlassLens(l, 0f, r, size.height, style)
                }
        )

        Row(
            Modifier.matchParentSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { i, tab ->
                val isSelected = i == selectedIndex
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale = animateFloatAsState(
                    targetValue = if (pressed) EuthopiarMotionTokens.PressScaleCompact else 1f,
                    animationSpec = if (reduceMotion) {
                        snap()
                    } else {
                        EuthopiarMotionTokens.SpringPress
                    },
                    label = "press_${tab.name}"
                )
                val tint by animateColorAsState(
                    targetValue = if (isSelected) Color(0xFF0B0B0F) else Color.White.copy(alpha = 0.50f),
                    animationSpec = if (reduceMotion) snap() else tween(durationMillis = Motion.DurationMicro),
                    label = "tint_${tab.name}"
                )

                val tabOuterRadius = when (style) {
                    NavbarStyle.FLOATING -> 24.dp
                    NavbarStyle.DOCKED -> 16.dp
                }
                val tabInnerRadius = (tabOuterRadius - 4.dp).coerceAtLeast(0.dp)
                val tabFocusShape = RoundedCornerShape(tabInnerRadius)

                val isProfileTab = tab == NavTab.PROFILE
                val localDensity = androidx.compose.ui.platform.LocalDensity.current
                val profileWalkthroughModifier = if (isProfileTab) {
                    Modifier.onGloballyPositioned { coordinates ->
                        val cellBounds = coordinates.boundsInRoot()
                        val insetPx = with(localDensity) { 4.dp.toPx() }
                        val pillBounds = androidx.compose.ui.geometry.Rect(
                            left = cellBounds.left + insetPx,
                            top = cellBounds.top + insetPx,
                            right = cellBounds.right - insetPx,
                            bottom = cellBounds.bottom - insetPx
                        )
                        val cornerRadiusPx = with(localDensity) { tabInnerRadius.toPx() }
                        com.euthopiar.ui.walkthrough.WalkthroughCoordinator.instance.reportTarget(
                            step = com.euthopiar.ui.walkthrough.WalkthroughStep.STEP_1_PROFILE,
                            bounds = pillBounds,
                            cornerRadiusPx = cornerRadiusPx,
                            isInteractive = false
                        )
                    }
                } else Modifier

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(profileWalkthroughModifier)
                        .graphicsLayer {
                            scaleX = scale.value
                            scaleY = scale.value
                        }
                        .selectable(
                            selected = isSelected,
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (isSelected) {
                                    onTabReselected?.invoke(tab)
                                } else {
                                    try {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    } catch (_: Exception) {}
                                    if (tab == NavTab.PROFILE) {
                                        com.euthopiar.ui.walkthrough.WalkthroughCoordinator.instance.onTargetTapped(
                                            com.euthopiar.ui.walkthrough.WalkthroughStep.STEP_1_PROFILE
                                        )
                                    }
                                    onTabSelected(tab)
                                }
                            }
                        )
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .tvFocusable(
                            shape = tabFocusShape,
                            focusedScale = 1.0f,
                            onClick = {
                                if (isSelected) {
                                    onTabReselected?.invoke(tab)
                                } else {
                                    try {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    } catch (_: Exception) {}
                                    onTabSelected(tab)
                                }
                            }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier.size(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.iconSet.forState(isSelected),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
                    val effectiveFontSize = if (fontScale > 1.15f) {
                        (11f / fontScale.coerceAtMost(1.35f)).sp
                    } else {
                        11.sp
                    }

                    Text(
                        text = tab.title,
                        color = tint,
                        style = AppTypography.labelSmall,
                        fontSize = effectiveFontSize,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Draws the active liquid glass lens capsule with specular streak, luminous gradient, and refraction pool.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGlassLens(
    cell: Rect,
    style: NavbarStyle = NavbarStyle.FLOATING
) {
    drawGlassLens(cell.left, cell.top, cell.right, cell.bottom, style)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGlassLens(
    cellLeft: Float,
    cellTop: Float,
    cellRight: Float,
    cellBottom: Float,
    style: NavbarStyle = NavbarStyle.FLOATING
) {
    val insetX = 4.dp.toPx()
    val insetY = 4.dp.toPx()
    val hair = 1.dp.toPx()
    val w = (cellRight - cellLeft) - insetX * 2
    if (w <= 0f) return
    val top = cellTop + insetY
    val h = (cellBottom - cellTop) - insetY * 2
    val left = cellLeft + insetX

    // Emil Kowalski concentric corner geometry: R_inner = R_outer - inset
    // Outer container radius is 24dp for FLOATING (inset 4dp -> inner 20dp), 16dp for DOCKED (inset 4dp -> inner 12dp)
    val outerRadiusDp = when (style) {
        NavbarStyle.FLOATING -> 24.dp
        NavbarStyle.DOCKED -> 16.dp
    }
    val innerRadiusPx = (outerRadiusDp - 4.dp).coerceAtLeast(0.dp).toPx()
    val radius = CornerRadius(innerRadiusPx, innerRadiusPx)
    val tl = Offset(left, top)
    val sz = Size(w, h)

    // 0. Soft crystal optical aura around active mobile lens
    val haloExpand = 5.dp.toPx()
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.20f),
                Color.White.copy(alpha = 0.06f),
                Color.Transparent
            ),
            center = Offset(left + w / 2f, top + h / 2f),
            radius = (maxOf(w, h) * 0.68f).coerceAtLeast(1f)
        ),
        topLeft = Offset(left - haloExpand, top - haloExpand),
        size = Size(w + haloExpand * 2f, h + haloExpand * 2f),
        cornerRadius = CornerRadius(innerRadiusPx + haloExpand, innerRadiusPx + haloExpand)
    )

    // 1. Apple TV Liquid Glass Lens capsule fill with subtle vertical gradient
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                Color.White.copy(alpha = 0.89f)
            ),
            startY = top,
            endY = top + h
        ),
        topLeft = tl,
        size = sz,
        cornerRadius = radius
    )

    // 2. Crystal specular rim highlight
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White,
                Color.White.copy(alpha = 0.50f)
            ),
            startY = top,
            endY = top + h
        ),
        topLeft = tl,
        size = sz,
        cornerRadius = radius,
        style = Stroke(hair)
    )

    // 3. Subtle bottom drop shadow for 3D depth
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.08f),
                Color.Transparent
            ),
            center = Offset(left + w / 2f, top + h),
            radius = w * 0.55f
        ),
        topLeft = tl,
        size = sz,
        cornerRadius = radius
    )

    // 4. Specular streak near top curved edge
    val y = top + 2.dp.toPx()
    val xs = left + 12.dp.toPx()
    val xe = left + w - 12.dp.toPx()
    if (xe > xs) {
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.60f),
                    Color.Transparent
                ),
                startX = xs,
                endX = xe
            ),
            start = Offset(xs, y),
            end = Offset(xe, y),
            strokeWidth = hair,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Frosted-glass backdrop surface for navbar and floating rail containers.
 */
private fun Modifier.frostedGlassSurface(
    shape: Shape,
    hazeState: HazeState?,
    isAmoled: Boolean = false,
    useTvRailTint: Boolean = false,
    moodColor: Color = Color.Unspecified
): Modifier {
    if (useTvRailTint) {
        return this.heroMoodGlassSurface(
            shape = shape,
            moodColor = moodColor,
            isAmoled = isAmoled,
            hazeState = hazeState,
            blurRadius = 28.dp,
            borderWidth = 0.75.dp,
            topLightAlpha = 0.11f,
            catchlightAlpha = 0.45f
        )
    }

    val tintsList = listOf(HazeTint(GlassDefaults.TintColor))
    val fallbackColor = GlassDefaults.NavbarFallbackColor
    val effectiveBlurRadius = GlassDefaults.BlurRadius

    return this
        .clip(shape)
        .then(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hazeState != null) {
                Modifier.hazeEffect(state = hazeState) {
                    blurRadius = effectiveBlurRadius
                    inputScale = if (effectiveBlurRadius >= 7.dp) HazeInputScale.Fixed(0.5f) else HazeInputScale.None
                    tints = tintsList
                    noiseFactor = GlassDefaults.NoiseFactor
                    fallbackTint = HazeTint(fallbackColor)
                }
            } else {
                Modifier.background(fallbackColor, shape)
            }
        )
        .drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val path = Path().apply { addOutline(outline) }
            val topLightBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.02f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = size.height * 0.48f
            )
            val innerBevelBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.16f),
                    Color.White.copy(alpha = 0.04f)
                ),
                startY = 0f,
                endY = size.height
            )
            val hair = 1.dp.toPx()

            onDrawWithContent {
                clipPath(path) {
                    drawRect(brush = topLightBrush)
                    drawPath(
                        path = path,
                        brush = innerBevelBrush,
                        style = Stroke(width = hair)
                    )
                }
                drawContent()
            }
        }
        .border(
            width = 1.dp,
            brush = GlassDefaults.BorderBrush,
            shape = shape
        )
}

/**
 * Draws the active liquid glass lens capsule vertically for the TV Floating Glass Rail.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawVerticalGlassLens(
    cellLeft: Float,
    cellTop: Float,
    cellRight: Float,
    cellBottom: Float,
    cornerRadiusDp: Dp = 18.dp,
    isSelectedFocused: Boolean = false,
    moodColor: Color = Color.Unspecified
) {
    val hair = 1.dp.toPx()
    val w = cellRight - cellLeft
    val h = cellBottom - cellTop
    if (w <= 0f || h <= 0f) return

    val radiusPx = cornerRadiusDp.toPx()
    val radius = CornerRadius(radiusPx, radiusPx)
    val tl = Offset(cellLeft, cellTop)
    val sz = Size(w, h)

    // 1. Luminous pearl liquid-glass lens core fill synced subtly to Hero mood
    val bottomCoreTint = GlassDefaults.resolveHeroMoodSheenTint(moodColor = moodColor, blendAmount = 0.06f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isSelectedFocused) 1.00f else 0.96f),
                bottomCoreTint.copy(alpha = if (isSelectedFocused) 0.95f else 0.90f)
            ),
            startY = cellTop,
            endY = cellBottom
        ),
        topLeft = tl,
        size = sz,
        cornerRadius = radius
    )

    // 2. Crisp specular rim highlight
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White,
                Color.White.copy(alpha = if (isSelectedFocused) 0.84f else 0.58f)
            ),
            startY = cellTop,
            endY = cellBottom
        ),
        topLeft = tl,
        size = sz,
        cornerRadius = radius,
        style = Stroke(if (isSelectedFocused) 1.5.dp.toPx() else hair)
    )

    // 3. Subtle radial drop shadow for depth
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.08f),
                Color.Transparent
            ),
            center = Offset(cellLeft + w / 2f, cellBottom),
            radius = w * 0.55f
        ),
        topLeft = tl,
        size = sz,
        cornerRadius = radius
    )

    // 4. Specular highlight streak near top curved edge
    val streakInset = 12.dp.toPx().coerceAtMost(w * 0.25f)
    val y = cellTop + 2.dp.toPx()
    val xs = cellLeft + streakInset
    val xe = cellRight - streakInset
    if (xe > xs) {
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = if (isSelectedFocused) 0.82f else 0.68f),
                    Color.Transparent
                ),
                startX = xs,
                endX = xe
            ),
            start = Offset(xs, y),
            end = Offset(xe, y),
            strokeWidth = hair,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Floating Left Glass Capsule Navigation Rail for TV, Tablet, Foldable, and Desktop environments.
 * Features:
 * - Bounded floating capsule inset from screen edges over live blurred Haze content
 * - Spring width expansion (80dp collapsed -> 228dp focused) with stationary icon anchor
 * - Integrated top EUTHOPIAR brand zone + strictly 4 navigation tabs (Home, Search, Library, Profile)
 * - Sliding white liquid-glass active lens + active Profile avatar inside the Profile tab
 * - D-pad focus memory targeting the active tab on entry + unclipped triple-ring TV focus halo
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AdaptiveNavigationRail(
    currentRoute: String,
    onTabSelected: (NavTab) -> Unit,
    onTabReselected: ((NavTab) -> Unit)? = null,
    isVisible: Boolean = true,
    suppressFocus: Boolean = false,
    contentFocusRequester: FocusRequester? = null,
    contentFocusMemory: TvRouteFocusMemory? = null,
    modifier: Modifier = Modifier
) {
    val tabs = NavTab.entries
    val normalizedRoute = normalizeNavTabRoute(currentRoute)
    val selectedIndex = tabs.indexOfFirst { it.route == normalizedRoute }.coerceAtLeast(0)

    val hazeState = LocalNavbarHazeState.current
    val isAmoled = LocalAmoledMode.current
    val reduceMotion = LocalReduceMotion.current
    val heroMoodTarget = LocalHeroMoodState.current.targetColor
    val animatedMoodColor by animateColorAsState(
        targetValue = heroMoodTarget,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 600, easing = LinearOutSlowInEasing),
        label = "tvRailHeroMoodTint"
    )
    val railExpandScrimBrush = remember {
        Brush.horizontalGradient(
            0.0f to Color.Black.copy(alpha = 0.26f),
            0.65f to Color.Black.copy(alpha = 0.10f),
            1.0f to Color.Transparent
        )
    }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val context = LocalContext.current

    val profileManager = remember(context) { ProfileManager.getInstance(context) }
    val activeProfile by profileManager.activeProfile.collectAsState()

    val focusedStates = remember { mutableStateListOf(false, false, false, false) }
    val isRailFocused = focusedStates.any { it }
    val sharedRailFocusedState = LocalTvRailFocused.current
    LaunchedEffect(isRailFocused) {
        sharedRailFocusedState.value = isRailFocused
    }
    DisposableEffect(Unit) {
        onDispose {
            sharedRailFocusedState.value = false
        }
    }

    val tabFocusRequesters = remember { List(tabs.size) { FocusRequester() } }

    val railWidth by animateDpAsState(
        targetValue = if (isRailFocused) Dimens.tvRailExpandedWidth else Dimens.tvRailCollapsedWidth,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.86f, stiffness = 380f),
        label = "tvRailWidth"
    )

    val expandProgress by animateFloatAsState(
        targetValue = if (isRailFocused) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.88f, stiffness = 380f),
        label = "tvRailExpandProgress"
    )

    val railSlideX by animateDpAsState(
        targetValue = if (isVisible) 0.dp else -(Dimens.tvRailExpandedWidth + Dimens.tvRailOuterMarginStart + 24.dp),
        animationSpec = if (reduceMotion) {
            snap()
        } else if (isVisible) {
            spring(dampingRatio = 0.82f, stiffness = 380f)
        } else {
            spring(dampingRatio = 0.88f, stiffness = 420f)
        },
        label = "tvRailVisibilityOffset"
    )

    val indicatorIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "tvRailLensIndicator"
    )

    val railShape = RoundedCornerShape(28.dp)
    val tabShape = RoundedCornerShape(18.dp)
    val tabHeight = 56.dp
    val tabSpacing = 10.dp

    val isRestoringContentFocus = contentFocusMemory?.isPendingRestore(normalizedRoute) == true
    val allowTabFocus = isVisible && !suppressFocus && !isRestoringContentFocus

    CompositionLocalProvider(LocalTvContentFocusMemory provides null) {
        Box(
            modifier = modifier
                .fillMaxHeight()
                .onFocusChanged { focusState ->
                    if (!focusState.hasFocus) {
                        for (i in focusedStates.indices) {
                            focusedStates[i] = false
                        }
                    }
                }
            .graphicsLayer {
                translationX = railSlideX.toPx()
                alpha = if (isVisible) 1f else 0f
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Non-interactive ambient left vignette scrim when the rail spring-expands
        if (expandProgress > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(420.dp)
                    .graphicsLayer { alpha = expandProgress }
                    .background(railExpandScrimBrush)
            )
        }

        // Bounded floating glass capsule centered vertically with TV safe-zone outer margins
        Box(
            modifier = Modifier
                .padding(
                    start = Dimens.tvRailOuterMarginStart,
                    top = Dimens.tvRailOuterMarginVertical,
                    bottom = Dimens.tvRailOuterMarginVertical
                )
                .width(railWidth)
                .wrapContentHeight()
        ) {
            // Clipped frosted-glass backdrop layer (no filled RenderNode shadow to preserve Haze optical refraction)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .frostedGlassSurface(
                        shape = railShape,
                        hazeState = if (expandProgress > 0.05f) hazeState else null,
                        isAmoled = isAmoled,
                        useTvRailTint = true,
                        moodColor = animatedMoodColor
                    )
            )

            // Foreground 2-section dock content (Top Branding Zone + Center 4-Tab Zone)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.Start
            ) {
                // 1. Top Brand Zone (Non-Focusable) — subtly morphs from metallic "E" logo into "EUTHOPIAR [TV]" typography
                AdaptiveNavRailBrandZone(expandProgress = expandProgress)

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    thickness = 0.5.dp,
                    color = Color.White.copy(alpha = 0.12f)
                )
                Spacer(modifier = Modifier.height(12.dp))

                // 2. Center 4-Tab Zone (Strictly Home, Search, Library, Profile)
                val isSelectedTabFocused = focusedStates.getOrElse(selectedIndex) { false }
                val railGroupFocusRequester = LocalTvRailFocusRequester.current
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (railGroupFocusRequester != null) {
                                Modifier.focusRequester(railGroupFocusRequester)
                            } else {
                                Modifier
                            }
                        )
                        .focusProperties {
                            enter = { tabFocusRequesters[selectedIndex.coerceIn(0, tabs.lastIndex)] }
                        }
                        .focusGroup()
                ) {
                    // Sliding liquid-glass lens rendered behind the 4 focusable tabs
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .drawBehind {
                                if (size.width <= 0f) return@drawBehind
                                val tabHeightPx = tabHeight.toPx()
                                val spacingPx = tabSpacing.toPx()
                                val stepPx = tabHeightPx + spacingPx
                                val cellTop = indicatorIndex * stepPx
                                val cellBottom = cellTop + tabHeightPx
                                drawVerticalGlassLens(
                                    cellLeft = 0f,
                                    cellTop = cellTop,
                                    cellRight = size.width,
                                    cellBottom = cellBottom,
                                    cornerRadiusDp = 18.dp,
                                    isSelectedFocused = isSelectedTabFocused,
                                    moodColor = animatedMoodColor
                                )
                            }
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(tabSpacing)
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            AdaptiveNavRailTabItem(
                                tab = tab,
                                isSelected = index == selectedIndex,
                                isTabFocused = focusedStates.getOrElse(index) { false },
                                expandProgress = expandProgress,
                                tabHeight = tabHeight,
                                tabShape = tabShape,
                                reduceMotion = reduceMotion,
                                profileName = activeProfile.name,
                                profileAvatarId = activeProfile.avatarId,
                                focusRequester = tabFocusRequesters[index],
                                upFocusRequester = tabFocusRequesters.getOrNull(index - 1),
                                downFocusRequester = tabFocusRequesters.getOrNull(index + 1),
                                allowFocus = allowTabFocus,
                                contentFocusRequester = contentFocusRequester,
                                contentFocusMemory = contentFocusMemory,
                                onFocusChange = { focused ->
                                    if (index < focusedStates.size) {
                                        focusedStates[index] = focused
                                    }
                                },
                                onTabSelected = onTabSelected,
                                onTabReselected = onTabReselected
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun AdaptiveNavRailBrandZone(expandProgress: Float) {
    val logoAlpha = (1f - expandProgress * 2.15f).coerceIn(0f, 1f)
    val textAlpha = ((expandProgress - 0.20f) / 0.68f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (logoAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .width(60.dp)
                    .height(44.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .graphicsLayer {
                            alpha = logoAlpha
                            val s = 1f - 0.14f * expandProgress
                            scaleX = s
                            scaleY = s
                            translationX = expandProgress * 8.dp.toPx()
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.07f * logoAlpha))
                        .border(
                            width = 0.5.dp,
                            color = Color.White.copy(alpha = 0.18f * logoAlpha),
                            shape = RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.euthopiar_logo_e),
                        contentDescription = "Euthopiar",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        if (textAlpha > 0.01f) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .graphicsLayer {
                        alpha = textAlpha
                        val s = 0.92f + 0.08f * textAlpha
                        scaleX = s
                        scaleY = s
                        translationX = (1f - textAlpha) * -8.dp.toPx()
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "EUTHOPIAR",
                    fontFamily = AppFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 0.16.em,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(
                            width = 0.5.dp,
                            color = Color.White.copy(alpha = 0.34f),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "TV",
                        fontFamily = AppFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.10.em,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AdaptiveNavRailTabItem(
    tab: NavTab,
    isSelected: Boolean,
    isTabFocused: Boolean,
    expandProgress: Float,
    tabHeight: Dp,
    tabShape: Shape,
    reduceMotion: Boolean,
    profileName: String,
    profileAvatarId: String,
    focusRequester: FocusRequester,
    upFocusRequester: FocusRequester?,
    downFocusRequester: FocusRequester?,
    allowFocus: Boolean,
    contentFocusRequester: FocusRequester?,
    contentFocusMemory: TvRouteFocusMemory?,
    onFocusChange: (Boolean) -> Unit,
    onTabSelected: (NavTab) -> Unit,
    onTabReselected: ((NavTab) -> Unit)?
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val contentTint by animateColorAsState(
        targetValue = when {
            isSelected -> Color(0xFF0B0B0F)
            isTabFocused -> Color.White
            else -> Color.White.copy(alpha = 0.62f)
        },
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = Motion.DurationMicro),
        label = "tvRailContentTint_${tab.name}"
    )

    val focusHighlight by animateFloatAsState(
        targetValue = if (!isSelected && isTabFocused) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 140),
        label = "tvRailFocusBg_${tab.name}"
    )

    val profileWalkthroughModifier = if (tab == NavTab.PROFILE) {
        Modifier.onGloballyPositioned { coordinates ->
            val bounds = coordinates.boundsInRoot()
            val radiusPx = with(density) { 18.dp.toPx() }
            com.euthopiar.ui.walkthrough.WalkthroughCoordinator.instance.reportTarget(
                step = com.euthopiar.ui.walkthrough.WalkthroughStep.STEP_1_PROFILE,
                bounds = bounds,
                cornerRadiusPx = radiusPx,
                isInteractive = false
            )
        }
    } else {
        Modifier
    }

    val onTabActivate: () -> Unit = {
        if (isSelected) {
            onTabReselected?.invoke(tab)
        } else {
            try {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            } catch (_: Exception) {
            }
            if (tab == NavTab.PROFILE) {
                com.euthopiar.ui.walkthrough.WalkthroughCoordinator.instance.onTargetTapped(
                    com.euthopiar.ui.walkthrough.WalkthroughStep.STEP_1_PROFILE
                )
            }
            onTabSelected(tab)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(tabHeight)
            .then(profileWalkthroughModifier)
            .semantics {
                this.selected = isSelected
            }
            .drawBehind {
                if (focusHighlight > 0.01f) {
                    val cornerPx = 18.dp.toPx()
                    val cr = CornerRadius(cornerPx, cornerPx)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f * focusHighlight),
                                Color.White.copy(alpha = 0.10f * focusHighlight)
                            )
                        ),
                        cornerRadius = cr
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.34f * focusHighlight),
                        cornerRadius = cr,
                        style = Stroke(width = 0.75.dp.toPx())
                    )
                    val streakInset = 14.dp.toPx().coerceAtMost(size.width * 0.25f)
                    if (size.width > streakInset * 2f) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.55f * focusHighlight),
                                    Color.Transparent
                                ),
                                startX = streakInset,
                                endX = size.width - streakInset
                            ),
                            start = Offset(streakInset, 1.dp.toPx()),
                            end = Offset(size.width - streakInset, 1.dp.toPx()),
                            strokeWidth = 0.75.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight) {
                    contentFocusMemory?.restoreFocusForRoute() == true
                } else {
                    false
                }
            }
            .focusRequester(focusRequester)
            .focusProperties {
                canFocus = allowFocus
                left = FocusRequester.Cancel
                up = upFocusRequester ?: FocusRequester.Cancel
                down = downFocusRequester ?: FocusRequester.Cancel
                val resolvedRight = contentFocusMemory?.attachedRequesterForRoute() ?: contentFocusRequester
                if (resolvedRight != null) {
                    right = resolvedRight
                }
            }
            .tvClickable(
                shape = tabShape,
                role = Role.Tab,
                onClickLabel = if (tab == NavTab.PROFILE) {
                    "Profile ($profileName)"
                } else {
                    tab.title
                },
                focusedScale = 1.0f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = onFocusChange,
                onClick = onTabActivate
            )
            .padding(start = 14.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Fixed 32dp leading slot keeps icons/avatar locked horizontally during spring expansion
        Box(
            modifier = Modifier.size(32.dp),
            contentAlignment = Alignment.Center
        ) {
            if (tab == NavTab.PROFILE) {
                ProfileAvatarImage(
                    avatarId = profileAvatarId,
                    size = 28.dp,
                    borderColor = if (isSelected) {
                        Color(0xFF0B0B0F).copy(alpha = 0.28f)
                    } else {
                        Color.White.copy(alpha = 0.32f)
                    },
                    borderWidth = 1.dp,
                    contentDescription = "Profile: $profileName"
                )
            } else {
                Icon(
                    imageVector = tab.iconSet.forState(isSelected),
                    contentDescription = tab.title,
                    tint = contentTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        if (expandProgress > 0.12f) {
            val labelAlpha = ((expandProgress - 0.15f) / 0.72f).coerceIn(0f, 1f)
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        alpha = labelAlpha
                        translationX = (1f - labelAlpha) * -6.dp.toPx()
                    },
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = tab.title,
                    fontFamily = AppFontFamily,
                    fontSize = 15.sp,
                    fontWeight = if (isSelected || isTabFocused) FontWeight.SemiBold else FontWeight.Medium,
                    color = contentTint,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
                if (tab == NavTab.PROFILE) {
                    Text(
                        text = profileName,
                        fontFamily = AppFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = if (isSelected) contentTint.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}
