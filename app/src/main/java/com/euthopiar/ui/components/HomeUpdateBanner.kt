package com.euthopiar.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.euthopiar.data.preferences.PreferencesRepository
import com.euthopiar.data.update.AppUpdateManager
import com.euthopiar.data.update.ReleaseInfo
import com.euthopiar.data.update.UpdateCheckState
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.navigation.LocalTvRailFocusRequester
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.HudEnterEasing
import com.euthopiar.ui.theme.HudExitEasing
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalLowEndDevice
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.Motion
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.pressable
import com.euthopiar.ui.theme.rememberHeroMoodGlassColor
import com.euthopiar.ui.theme.rememberWindowDimensions
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Obsidian frosted glass banner notifying the user that a new version of Euthopiar is available.
 * On 10-foot Android TV, renders as a compact top-flush Liquid Glass U-notch with platform-neutral
 * update iconography and deterministic D-pad routing between the Home category notch and Hero CTA.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun HomeUpdateBanner(
    onOpenUpdatePopup: (ReleaseInfo, String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    entryFocusRequester: FocusRequester = remember { FocusRequester() },
    leftFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null
) {
    val context = LocalContext.current
    val updateManager = remember(context) { AppUpdateManager.getInstance(context) }
    val updateState by updateManager.updateState.collectAsState()
    val bannerDismissed by updateManager.bannerDismissedForSession.collectAsState()
    val preferencesRepository = remember(context) { PreferencesRepository.getInstance(context) }
    val skippedVersion by preferencesRepository.skippedUpdateVersion.collectAsState(initial = "")
    val isAmoled = LocalAmoledMode.current
    val isLowEndDevice = LocalLowEndDevice.current
    val isTv = rememberWindowDimensions().isTV
    val reduceMotion = LocalReduceMotion.current
    val heroMood = rememberHeroMoodGlassColor(label = "homeUpdateBannerMood")
    val bannerFill = if (isAmoled) Color.Black.copy(alpha = 0.85f) else Color(0xFF14151F).copy(alpha = 0.70f)
    val fallbackFill = if (isAmoled) Color.Black.copy(alpha = 0.92f) else Color(0xFF14151F).copy(alpha = 0.92f)

    val availableRelease = (updateState as? UpdateCheckState.UpdateAvailable)?.release
    val currentVersion = (updateState as? UpdateCheckState.UpdateAvailable)?.currentVersion.orEmpty()
    val isVisible = availableRelease != null && !bannerDismissed && availableRelease.versionName != skippedVersion

    AnimatedVisibility(
        visible = isVisible,
        enter = if (reduceMotion) {
            fadeIn(animationSpec = snap())
        } else {
            slideInVertically(
                animationSpec = tween(Motion.DurationStandard, easing = HudEnterEasing),
                initialOffsetY = { -it }
            ) + fadeIn(animationSpec = tween(Motion.DurationStandard, easing = HudEnterEasing))
        },
        exit = if (reduceMotion) {
            fadeOut(animationSpec = snap())
        } else {
            slideOutVertically(
                animationSpec = tween(Motion.DurationHudExit, easing = HudExitEasing),
                targetOffsetY = { -it }
            ) + fadeOut(animationSpec = tween(Motion.DurationHudExit, easing = HudExitEasing))
        },
        modifier = modifier.then(if (isTv) Modifier else Modifier.fillMaxWidth())
    ) {
        if (availableRelease != null) {
            if (isTv) {
                TvHomeUpdateNotch(
                    versionName = availableRelease.versionName,
                    moodColor = heroMood,
                    isAmoled = isAmoled,
                    hazeState = hazeState,
                    reduceMotion = reduceMotion,
                    entryFocusRequester = entryFocusRequester,
                    leftFocusRequester = leftFocusRequester,
                    downFocusRequester = downFocusRequester,
                    onOpenUpdatePopup = { onOpenUpdatePopup(availableRelease, currentVersion) },
                    onDismiss = onDismiss
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.spacing16, vertical = Dimens.spacing4),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(ShapeFull)
                            .then(
                                if (!isLowEndDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hazeState != null) {
                                    Modifier.hazeEffect(state = hazeState) {
                                        blurRadius = 16.dp
                                        inputScale = HazeInputScale.Fixed(0.35f)
                                        tints = listOf(HazeTint(bannerFill))
                                        noiseFactor = GlassDefaults.NoiseFactor
                                        fallbackTint = HazeTint(fallbackFill)
                                    }
                                } else {
                                    Modifier
                                        .background(fallbackFill)
                                        .background(Color.White.copy(alpha = if (isAmoled) 0.04f else 0.07f))
                                }
                            )
                            .border(HairlineWidth, GlassDefaults.BorderBrush, ShapeFull)
                            .pressable(
                                scaleDown = 0.98f,
                                onClick = {
                                    onOpenUpdatePopup(availableRelease, currentVersion)
                                }
                            )
                            .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Upgrade,
                            contentDescription = "Update available",
                            tint = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Update v${availableRelease.versionName} available",
                            style = AppTypography.labelMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(Dimens.minTouchTarget)
                        ) {
                            Icon(
                                imageVector = LucideIcons.Close,
                                contentDescription = "Dismiss",
                                tint = Color.White.copy(alpha = 0.60f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvHomeUpdateNotch(
    versionName: String,
    moodColor: Color,
    isAmoled: Boolean,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    entryFocusRequester: FocusRequester,
    leftFocusRequester: FocusRequester?,
    downFocusRequester: FocusRequester?,
    onOpenUpdatePopup: () -> Unit,
    onDismiss: () -> Unit
) {
    val notchBottomRadius = 24.dp
    val segmentBottomRadius = 18.dp
    val resolvedLeftFocusRequester = leftFocusRequester ?: LocalTvRailFocusRequester.current
    val dockShape = remember {
        RoundedCornerShape(
            topStart = 0.dp,
            topEnd = 0.dp,
            bottomStart = notchBottomRadius,
            bottomEnd = notchBottomRadius
        )
    }
    val segmentShape = remember {
        RoundedCornerShape(
            topStart = 0.dp,
            topEnd = 0.dp,
            bottomStart = segmentBottomRadius,
            bottomEnd = segmentBottomRadius
        )
    }
    val dismissFocusRequester = remember { FocusRequester() }

    Box(
        modifier = Modifier
            .height(46.dp)
            .wrapContentWidth()
            .testTag("tv_home_update_notch"),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .tvCategoryDockGlassSurface(
                    shape = dockShape,
                    hazeState = hazeState,
                    isAmoled = isAmoled,
                    isTopNotch = true,
                    notchBottomCornerRadius = notchBottomRadius,
                    moodColor = moodColor
                )
        )

        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 6.dp, end = 6.dp, top = 0.dp, bottom = 6.dp)
                .focusGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TvHomeUpdateNotchSegment(
                shape = segmentShape,
                bottomRadius = segmentBottomRadius,
                reduceMotion = reduceMotion,
                focusKey = "home:update:open",
                focusFallbackKey = "home:update:notch",
                focusRequester = entryFocusRequester,
                leftFocusRequester = resolvedLeftFocusRequester,
                rightFocusRequester = dismissFocusRequester,
                downFocusRequester = downFocusRequester,
                onClickLabel = "Open software update v$versionName",
                onClick = onOpenUpdatePopup,
                modifier = Modifier
                    .widthIn(min = Dimens.minTouchTarget)
                    .fillMaxHeight()
                    .testTag("tv_home_update_pill")
            ) { tint ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = LucideIcons.Upgrade,
                        contentDescription = "Update available",
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "v$versionName",
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                            color = tint,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(0.75.dp)
                    .height(14.dp)
                    .background(Color.White.copy(alpha = 0.16f))
            )

            TvHomeUpdateNotchSegment(
                shape = segmentShape,
                bottomRadius = segmentBottomRadius,
                reduceMotion = reduceMotion,
                focusKey = "home:update:dismiss",
                focusFallbackKey = "home:update:notch",
                focusRequester = dismissFocusRequester,
                leftFocusRequester = entryFocusRequester,
                rightFocusRequester = FocusRequester.Cancel,
                downFocusRequester = downFocusRequester,
                onClickLabel = "Dismiss update notice",
                onClick = onDismiss,
                modifier = Modifier
                    .width(Dimens.minTouchTarget)
                    .fillMaxHeight()
                    .testTag("tv_home_update_dismiss")
            ) { tint ->
                Icon(
                    imageVector = LucideIcons.Close,
                    contentDescription = "Dismiss",
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvHomeUpdateNotchSegment(
    shape: RoundedCornerShape,
    bottomRadius: Dp,
    reduceMotion: Boolean,
    focusKey: String,
    focusFallbackKey: String?,
    focusRequester: FocusRequester,
    leftFocusRequester: FocusRequester?,
    rightFocusRequester: FocusRequester,
    downFocusRequester: FocusRequester?,
    onClickLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (tint: Color) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val fillAlpha by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = if (reduceMotion || !isFocused) snap() else tween(115),
        label = "tvHomeUpdateFill"
    )
    val scale by animateFloatAsState(
        targetValue = if (isFocused) EuthopiarMotionTokens.ControlFocusScale else 1f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringFocus,
        label = "tvHomeUpdateScale"
    )
    val contentTint by animateColorAsState(
        targetValue = if (isFocused) Color(0xFF0B0B0F) else Color.White,
        animationSpec = if (reduceMotion) snap() else tween(115),
        label = "tvHomeUpdateTint"
    )

    Box(
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .focusRequester(focusRequester)
            .focusProperties {
                up = FocusRequester.Cancel
                if (leftFocusRequester != null) left = leftFocusRequester
                right = rightFocusRequester
                if (downFocusRequester != null) down = downFocusRequester
            }
            .tvClickable(
                shape = shape,
                focusedScale = 1.0f,
                pressScale = 0.965f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                focusKey = focusKey,
                focusFallbackKey = focusFallbackKey,
                onFocusChange = { isFocused = it },
                onClickLabel = onClickLabel,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    this.shape = shape
                    clip = false
                }
                .drawBehind {
                    if (fillAlpha > 0.01f) {
                        val path = buildBottomRoundedNotchPath(
                            left = 0f,
                            top = 0f,
                            width = size.width,
                            height = size.height,
                            bottomCornerRadiusPx = bottomRadius.toPx(),
                            closedTop = true
                        )
                        drawPath(path = path, color = Color.White.copy(alpha = fillAlpha))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            content(contentTint)
        }
    }
}
