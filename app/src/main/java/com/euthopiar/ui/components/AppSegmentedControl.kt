package com.euthopiar.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.Motion
import com.euthopiar.ui.theme.Outline
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.SurfaceHigh
import com.euthopiar.ui.theme.SurfaceLow
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary

/**
 * Standard token-driven Segmented Control (pills in SurfaceLow track with SurfaceHigh selected indicator).
 * Provides 48dp minimum target height, 16sp typography, hairline borders, and unified TV focus.
 */
@Composable
fun AppSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current

    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .defaultMinSize(minHeight = Dimens.minTouchTarget)
            .background(SurfaceLow, ShapeFull)
            .border(HairlineWidth, Outline, ShapeFull)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, label ->
            val isSelected = selectedIndex == index
            val segmentBackground by animateColorAsState(
                targetValue = if (isSelected) SurfaceHigh else Color.Transparent,
                animationSpec = if (reduceMotion) snap() else tween(Motion.DurationMicro),
                label = "segmentedBackground_$index"
            )
            val labelColor by animateColorAsState(
                targetValue = if (isSelected) TextPrimary else TextSecondary,
                animationSpec = if (reduceMotion) snap() else tween(Motion.DurationMicro),
                label = "segmentedLabel_$index"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .defaultMinSize(minHeight = 44.dp)
                    .tvClickable(
                        shape = ShapeFull,
                        focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                        pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                        role = Role.Tab,
                        onClickLabel = label,
                        onClick = { onItemSelected(index) }
                    )
                    .clip(ShapeFull)
                    .background(segmentBackground)
                    .padding(horizontal = Dimens.spacing12, vertical = Dimens.spacing8)
                    .semantics {
                        this.selected = isSelected
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = if (isSelected) AppTypography.labelLarge else AppTypography.labelMedium,
                    color = labelColor,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0F)
@Composable
private fun AppSegmentedControlPreview() {
    AppSegmentedControl(
        items = listOf("All", "Movies", "Series", "Anime"),
        selectedIndex = 1,
        onItemSelected = {}
    )
}
