package com.euthopiar.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.ShapeS

/**
 * Standard token-based Tab Row matching the approved visual language:
 * - Transparent background on the dark page.
 * - Left-aligned labels with 16sp typography (SemiBold active, Normal inactive) and >=48dp touch targets.
 * - GPU-composited sliding 1.5dp underline indicator and full-width HairlineWidth divider.
 */
@Composable
fun AppTabRow(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent,
    contentColor: Color = Color.White,
    indicatorColor: Color = Color.White
) {
    val tabOffsetsPx = remember { mutableStateMapOf<Int, Float>() }
    val tabWidthsPx = remember { mutableStateMapOf<Int, Float>() }

    LaunchedEffect(tabs.size) {
        tabOffsetsPx.keys.retainAll { it < tabs.size }
        tabWidthsPx.keys.retainAll { it < tabs.size }
    }

    val activeOffsetPx = tabOffsetsPx[selectedTabIndex] ?: 0f
    val activeWidthPx = tabWidthsPx[selectedTabIndex] ?: 0f
    var hasMeasured by remember { mutableStateOf(false) }

    LaunchedEffect(activeWidthPx) {
        if (activeWidthPx > 0f) {
            hasMeasured = true
        }
    }

    val reduceMotion = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current

    val indicatorSpec = if (reduceMotion || !hasMeasured) {
        snap()
    } else {
        EuthopiarMotionTokens.SpringFocus
    }
    val animatedOffsetPx = animateFloatAsState(
        targetValue = activeOffsetPx,
        animationSpec = indicatorSpec,
        label = "tabIndicatorOffset"
    )
    val animatedWidthPx = animateFloatAsState(
        targetValue = activeWidthPx,
        animationSpec = indicatorSpec,
        label = "tabIndicatorWidth"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.spacing8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacing8)
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedTabIndex == index
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) contentColor else contentColor.copy(alpha = 0.60f),
                    animationSpec = if (reduceMotion) snap() else tween(180),
                    label = "tabTextColor_$index"
                )

                Box(
                    modifier = Modifier
                        .heightIn(min = Dimens.minTouchTarget)
                        .onGloballyPositioned { coordinates ->
                            val posX = coordinates.positionInParent().x
                            val width = coordinates.size.width.toFloat()
                            if (tabOffsetsPx[index] != posX) tabOffsetsPx[index] = posX
                            if (tabWidthsPx[index] != width) tabWidthsPx[index] = width
                        }
                        .tvClickable(
                            shape = ShapeS,
                            focusedScale = 1.035f,
                            pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                            role = Role.Tab,
                            onClickLabel = title,
                            onClick = {
                                try {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                } catch (_: Throwable) {}
                                onTabSelected(index)
                            }
                        )
                        .padding(horizontal = Dimens.spacing8, vertical = Dimens.spacing12)
                        .semantics {
                            this.selected = isSelected
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = (if (isSelected) AppTypography.labelLarge else AppTypography.labelMedium).copy(
                            fontSize = 16.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = textColor
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp + HairlineWidth)
        ) {
            val indicatorHeightPx = 1.5.dp.toPx()
            val hairlineHeightPx = HairlineWidth.toPx()
            val horizontalInsetPx = Dimens.spacing8.toPx()

            drawRect(
                color = Color.White.copy(alpha = 0.14f),
                topLeft = Offset(0f, size.height - hairlineHeightPx),
                size = Size(size.width, hairlineHeightPx)
            )

            val widthPx = animatedWidthPx.value
            if (widthPx > 0f) {
                drawRect(
                    color = indicatorColor,
                    topLeft = Offset(horizontalInsetPx + animatedOffsetPx.value, 0f),
                    size = Size(widthPx, indicatorHeightPx)
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0F)
@Composable
private fun AppTabRowPreview() {
    AppTabRow(
        tabs = listOf("Episodes", "More Like This", "Details"),
        selectedTabIndex = 0,
        onTabSelected = {}
    )
}
