package com.euthopiar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.ui.theme.Accent
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Background
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.pressable
import com.euthopiar.ui.theme.rememberWindowDimensions

/**
 * Flagship Primary Action Button (e.g. "Play", "Watch Now").
 * High-contrast solid pill with 48dp height, bold typography, and spring press feedback.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isAccentRed: Boolean = false,
    enabled: Boolean = true,
    isFaded: Boolean = false,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
    fontSize: TextUnit = 16.sp,
    fontWeight: FontWeight = FontWeight.Bold,
) {
    val isTv = rememberWindowDimensions().isTV
    if (isTv) {
        var isFocused by remember { mutableStateOf(false) }
        val focusColors = rememberTvGlassFocusColors(
            isFocused = isFocused,
            isPrimary = true,
            primaryUnfocusedContainer = if (isFaded) {
                Color.White.copy(alpha = 0.20f)
            } else {
                Color.White.copy(alpha = 0.24f)
            },
            unselectedContentColor = Color.White,
        )
        val effectiveFontSize = if (fontSize == TextUnit.Unspecified || fontSize.value < 16f) 16.sp else fontSize
        Row(
            modifier = modifier
                .heightIn(min = Dimens.buttonHeight)
                .defaultMinSize(minWidth = 140.dp)
                .tvClickable(
                    shape = ShapeFull,
                    enabled = enabled,
                    focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                    pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                    focusedBorderWidth = 0.dp,
                    focusedElevation = 0.dp,
                    onFocusChange = { isFocused = it },
                    onClickLabel = text,
                    onClick = onClick,
                )
                .clip(ShapeFull)
                .background(focusColors.containerColor)
                .then(
                    if (focusColors.hairlineBorderAlpha > 0.01f) {
                        Modifier.border(
                            HairlineWidth,
                            Color.White.copy(alpha = focusColors.hairlineBorderAlpha),
                            ShapeFull,
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = Dimens.spacing24),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = focusColors.contentColor,
                    modifier = Modifier
                        .padding(end = Dimens.spacing8)
                        .size(iconSize),
                )
            }
            Text(
                text = text,
                style = AppTypography.labelLarge.copy(fontSize = effectiveFontSize),
                fontWeight = fontWeight,
                color = focusColors.contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }

    val backgroundColor = when {
        isFaded -> androidx.compose.ui.graphics.Color.White.copy(alpha = 0.38f)
        isAccentRed -> Accent
        else -> TextPrimary
    }
    val contentColor = when {
        isFaded -> androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f)
        isAccentRed -> TextPrimary
        else -> Background
    }
    val borderModifier = if (isFaded) {
        Modifier.border(HairlineWidth, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f), ShapeFull)
    } else Modifier

    val interactionModifier = Modifier.pressable(
        enabled = enabled,
        scaleDown = EuthopiarMotionTokens.PressScaleLarge,
        onClickLabel = text,
        onClick = onClick
    )

    Row(
        modifier = modifier
            .then(interactionModifier)
            .heightIn(min = Dimens.buttonHeight)
            .defaultMinSize(minWidth = 120.dp)
            .clip(ShapeFull)
            .background(backgroundColor)
            .then(borderModifier)
            .padding(horizontal = Dimens.spacing24),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null, // decorative - button label provided by Text
                tint = contentColor,
                modifier = Modifier
                    .padding(end = Dimens.spacing8)
                    .size(iconSize)
            )
        }
        Text(
            text = text,
            style = AppTypography.labelLarge.copy(fontSize = fontSize),
            fontWeight = fontWeight,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
