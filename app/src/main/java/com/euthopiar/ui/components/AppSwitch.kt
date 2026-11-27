package com.euthopiar.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.euthopiar.ui.theme.Background
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.Motion
import com.euthopiar.ui.theme.Outline
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.SurfaceHigh
import com.euthopiar.ui.theme.SurfaceLow
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.TextTertiary

/**
 * Unified monochrome TV/obsidian toggle switch with a 48dp minimum touch target,
 * GPU-translated knob via graphicsLayer, and single tvToggleable focus handling.
 */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    useWhiteStyle: Boolean = true
) {
    val reduceMotion = LocalReduceMotion.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val isInteractive = enabled && onCheckedChange != null

    val trackWidth = 52.dp
    val trackHeight = 30.dp
    val thumbSize = 22.dp
    val thumbInset = 4.dp
    val thumbTravel = trackWidth - thumbSize - (thumbInset * 2)

    val thumbOffset = animateDpAsState(
        targetValue = if (checked) thumbTravel else 0.dp,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringToggleKnob,
        label = "appSwitchThumbOffset"
    )

    val targetTrackColor = when {
        !enabled && checked -> Color.White.copy(alpha = 0.28f)
        !enabled -> SurfaceLow
        checked -> Color.White.copy(alpha = if (useWhiteStyle) 0.94f else 0.88f)
        else -> SurfaceHigh
    }
    val targetThumbColor = when {
        !enabled && checked -> Background.copy(alpha = 0.72f)
        !enabled -> TextTertiary
        checked -> Background
        else -> TextSecondary
    }
    val targetBorderColor = when {
        !enabled -> Outline.copy(alpha = 0.45f)
        checked -> Color.Transparent
        else -> Outline
    }

    val colorSpec = if (reduceMotion) snap<Color>() else tween<Color>(Motion.DurationMicro)
    val trackColor by animateColorAsState(
        targetValue = targetTrackColor,
        animationSpec = colorSpec,
        label = "appSwitchTrackColor"
    )
    val thumbColor by animateColorAsState(
        targetValue = targetThumbColor,
        animationSpec = colorSpec,
        label = "appSwitchThumbColor"
    )
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = colorSpec,
        label = "appSwitchBorderColor"
    )

    Box(
        modifier = modifier
            .sizeIn(minWidth = trackWidth, minHeight = Dimens.minTouchTarget)
            .tvToggleable(
                value = checked,
                onValueChange = { onCheckedChange?.invoke(it) },
                enabled = isInteractive,
                shape = ShapeFull,
                focusedScale = 1.035f,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale
            )
            .semantics {
                role = Role.Switch
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = trackWidth, height = trackHeight)
                .clip(ShapeFull)
                .background(trackColor)
                .border(HairlineWidth, borderColor, ShapeFull)
                .padding(thumbInset),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(thumbSize)
                    .graphicsLayer {
                        val offsetPx = thumbOffset.value.toPx()
                        translationX = if (isRtl) -offsetPx else offsetPx
                    }
                    .background(thumbColor, ShapeFull)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0F)
@Composable
private fun AppSwitchPreview() {
    AppSwitch(checked = true, onCheckedChange = {})
}
