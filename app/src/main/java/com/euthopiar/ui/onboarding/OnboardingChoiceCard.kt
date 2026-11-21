package com.euthopiar.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.ui.components.rememberTvGlassFocusColors
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary

/**
 * Restyled monochrome glass choice card (kept for backward compatibility).
 * Uses outline-free glass-to-white focus on D-pad navigation.
 */
@Composable
fun OnboardingChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(14.dp)
    var isFocused by remember { mutableStateOf(false) }

    val focusColors = rememberTvGlassFocusColors(
        isFocused = isFocused,
        isSelected = isSelected,
        unfocusedContainer = OnboardingTokens.GlassFill,
        selectedContainer = Color.White.copy(alpha = 0.14f),
        unfocusedContentColor = TextPrimary,
        unselectedContentColor = TextPrimary,
        unfocusedBorderAlpha = 0.16f,
        selectedBorderAlpha = 0.36f
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .tvClickable(
                shape = shape,
                role = Role.RadioButton,
                focusedScale = 1.02f,
                focusedBorderWidth = 0.dp,
                focusedElevation = 0.dp,
                onFocusChange = { isFocused = it },
                onClick = {
                    runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                    onClick()
                },
            )
            .clip(shape)
            .background(focusColors.containerColor)
            .then(
                if (focusColors.hairlineBorderAlpha > 0.01f) {
                    Modifier.border(
                        OnboardingTokens.HairlineWidth,
                        Color.White.copy(alpha = focusColors.hairlineBorderAlpha),
                        shape
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    when {
                        isFocused && isSelected -> OnboardingTokens.TextDarkButton
                        isFocused -> OnboardingTokens.TextDarkButton.copy(alpha = 0.12f)
                        isSelected -> Color.White
                        else -> Color.White.copy(alpha = 0.07f)
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    isFocused && isSelected -> Color.White
                    isFocused || isSelected -> OnboardingTokens.TextDarkButton
                    else -> Color.White
                },
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = AppFontFamily,
                fontWeight = if (isFocused || isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 15.sp,
                color = focusColors.contentColor,
            )
            Text(
                text = subtitle,
                fontFamily = AppFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                color = if (isFocused) focusColors.secondaryContentColor else TextSecondary,
            )
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (isFocused) OnboardingTokens.TextDarkButton else Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = if (isFocused) Color.White else OnboardingTokens.TextDarkButton,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
