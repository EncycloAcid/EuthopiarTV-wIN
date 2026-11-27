package com.euthopiar.ui.components

import android.os.Build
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
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.GlassDefaults
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalLowEndDevice
import com.euthopiar.ui.theme.Outline
import com.euthopiar.ui.theme.ShapeFull
import com.euthopiar.ui.theme.SurfaceMid
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.pressable
import com.euthopiar.ui.theme.rememberWindowDimensions
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Secondary Action Button (e.g. "Details", "Add to Watchlist", "Download").
 * Calm SurfaceMid background with hairline outline and 48dp height, or frosted glass when hazeState is provided.
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    iconSize: androidx.compose.ui.unit.Dp = 18.dp,
    fontSize: TextUnit = 16.sp,
    fontWeight: FontWeight = FontWeight.SemiBold,
    hazeState: HazeState? = null,
) {
    val isTv = rememberWindowDimensions().isTV
    if (isTv) {
        var isFocused by remember { mutableStateOf(false) }
        val focusColors = rememberTvGlassFocusColors(
            isFocused = isFocused,
            unfocusedContainer = Color.White.copy(alpha = 0.08f),
            unselectedContentColor = Color.White,
            unfocusedBorderAlpha = 0.18f,
        )
        val effectiveFontSize = if (fontSize == TextUnit.Unspecified || fontSize.value < 16f) 16.sp else fontSize
        Row(
            modifier = modifier
                .heightIn(min = Dimens.buttonHeight)
                .defaultMinSize(minWidth = 100.dp)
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
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = focusColors.contentColor,
                    modifier = Modifier
                        .padding(end = 6.dp)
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

    val isLowEndDevice = LocalLowEndDevice.current
    val backgroundModifier = if (hazeState != null) {
        if (!isLowEndDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.hazeEffect(state = hazeState) {
                blurRadius = GlassDefaults.BlurRadius
                tints = listOf(HazeTint(GlassDefaults.TintColor))
                fallbackTint = HazeTint(GlassDefaults.PillFallbackColor)
                noiseFactor = GlassDefaults.NoiseFactor
            }
        } else {
            Modifier.background(GlassDefaults.PillFallbackColor, ShapeFull)
        }
            .border(width = HairlineWidth, brush = GlassDefaults.BorderBrush, shape = ShapeFull)
    } else {
        Modifier
            .background(SurfaceMid)
            .border(HairlineWidth, Outline, ShapeFull)
    }

    Row(
        modifier = modifier
            .heightIn(min = Dimens.buttonHeight)
            .defaultMinSize(minWidth = 80.dp)
            .clip(ShapeFull)
            .then(backgroundModifier)
            .pressable(enabled = enabled, onClickLabel = text, onClick = onClick)
            .padding(horizontal = Dimens.spacing16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null, // decorative - button label provided by Text
                tint = TextPrimary,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(iconSize)
            )
        }
        Text(
            text = text,
            style = AppTypography.labelLarge.copy(fontSize = fontSize),
            fontWeight = fontWeight,
            color = TextPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
