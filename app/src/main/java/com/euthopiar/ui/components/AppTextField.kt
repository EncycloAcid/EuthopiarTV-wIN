package com.euthopiar.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.Error
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.Motion
import com.euthopiar.ui.theme.Outline
import com.euthopiar.ui.theme.ShapeM
import com.euthopiar.ui.theme.SurfaceMid
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.TextTertiary

/**
 * Standard text input field styled with SurfaceMid, ShapeM, hairline Outline border,
 * focus/error states driven by BasicTextField focus, monochrome cursor, and optional paste & clear actions.
 */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    isError: Boolean = false,
    errorMessage: String? = null,
    showPasteButton: Boolean = false,
    showClearButton: Boolean = true,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    var isFocused by remember { mutableStateOf(false) }
    val reduceMotion = LocalReduceMotion.current
    val clipboardManager = LocalClipboardManager.current

    val targetBorderColor = when {
        isError -> Error
        isFocused -> TextPrimary
        else -> Outline
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = if (reduceMotion) snap() else tween(Motion.DurationMicro),
        label = "appTextFieldBorderColor"
    )
    val borderWidth = if (isFocused || isError) 1.5.dp else HairlineWidth
    val focusScale = animateFloatAsState(
        targetValue = if (isFocused && enabled && !reduceMotion) 1.015f else 1f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringFocus,
        label = "appTextFieldFocusScale"
    )

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.buttonHeight)
                .graphicsLayer {
                    val scale = focusScale.value
                    scaleX = scale
                    scaleY = scale
                }
                .background(SurfaceMid, ShapeM)
                .border(borderWidth, borderColor, ShapeM)
                .padding(
                    horizontal = Dimens.spacing12,
                    vertical = if (singleLine) 0.dp else Dimens.spacing8
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier
                        .padding(end = Dimens.spacing8)
                        .size(Dimens.iconM)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = if (singleLine) Dimens.buttonHeight else 32.dp),
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = AppTypography.bodyMedium,
                        color = TextTertiary
                    )
                }

                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused },
                    enabled = enabled,
                    singleLine = singleLine,
                    visualTransformation = visualTransformation,
                    textStyle = AppTypography.bodyMedium.copy(
                        color = if (enabled) TextPrimary else TextTertiary
                    ),
                    cursorBrush = SolidColor(TextPrimary),
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions
                )
            }

            if (showClearButton && value.isNotEmpty()) {
                AppIconButton(
                    imageVector = LucideIcons.Clear,
                    contentDescription = "Clear text",
                    onClick = { onValueChange("") },
                    enabled = enabled,
                    tint = TextSecondary,
                    iconSize = Dimens.iconS
                )
            }

            if (showPasteButton) {
                AppIconButton(
                    imageVector = LucideIcons.Paste,
                    contentDescription = "Paste from clipboard",
                    onClick = {
                        val clipText = clipboardManager.getText()?.text
                        if (!clipText.isNullOrBlank()) {
                            onValueChange(clipText)
                        }
                    },
                    enabled = enabled,
                    tint = TextSecondary,
                    iconSize = Dimens.iconS
                )
            }
        }

        if (isError && !errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(Dimens.spacing4))
            Text(
                text = errorMessage,
                style = AppTypography.bodyMedium,
                color = Error,
                modifier = Modifier.padding(start = Dimens.spacing4)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0F)
@Composable
private fun AppTextFieldPreview() {
    AppTextField(
        value = "https://example.com/repo.json",
        onValueChange = {},
        placeholder = "Enter URL...",
        showPasteButton = true
    )
}
