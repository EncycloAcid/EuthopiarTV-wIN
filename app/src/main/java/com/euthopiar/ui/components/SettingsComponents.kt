package com.euthopiar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.Outline
import com.euthopiar.ui.theme.ShapeM
import com.euthopiar.ui.theme.SurfaceLow
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.TextTertiary

/**
 * Standard grouped card container for settings items.
 * Optional category header title and leading icon.
 */
@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.spacing8),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.spacing4, vertical = Dimens.spacing8)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = TextTertiary,
                        modifier = Modifier.size(Dimens.iconS)
                    )
                }
                Text(
                    text = title.uppercase(),
                    style = AppTypography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                    modifier = Modifier.semantics { heading() }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceLow, ShapeM)
                .border(HairlineWidth, Outline, ShapeM),
            content = content
        )
    }
}

/**
 * Standard >=56dp settings row with title, optional subtitle,
 * and trailing switch, chevron, value label, or custom trailing content.
 */
@Composable
fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    showChevron: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true
) {
    val toggleHandler: ((Boolean) -> Unit)? = when {
        onClick != null -> { _ -> onClick() }
        onCheckedChange != null -> onCheckedChange
        else -> null
    }

    val interactionModifier = when {
        checked != null -> Modifier.tvToggleable(
            value = checked,
            onValueChange = { toggleHandler?.invoke(it) },
            shape = ShapeM,
            enabled = enabled && toggleHandler != null,
            focusedScale = 1.02f,
            pressScale = EuthopiarMotionTokens.KeyPressRecoilScale
        )
        onClick != null -> Modifier.tvClickable(
            shape = ShapeM,
            enabled = enabled,
            role = Role.Button,
            onClickLabel = title,
            focusedScale = 1.02f,
            pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
            onClick = onClick
        )
        else -> Modifier
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .then(interactionModifier)
            .padding(horizontal = Dimens.spacing16, vertical = Dimens.spacing12),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = AppTypography.bodyLarge,
                color = if (enabled) TextPrimary else TextTertiary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = AppTypography.bodyMedium,
                    color = if (enabled) TextSecondary else TextTertiary
                )
            }
        }

        if (trailingContent != null) {
            trailingContent()
            Spacer(modifier = Modifier.width(Dimens.spacing8))
        }

        if (value != null) {
            Text(
                text = value,
                style = AppTypography.bodyMedium,
                color = TextTertiary
            )
            if (showChevron || onClick != null) {
                Spacer(modifier = Modifier.width(Dimens.spacing8))
            }
        }

        if (checked != null) {
            AppSwitch(
                checked = checked,
                onCheckedChange = null,
                modifier = Modifier.clearAndSetSemantics {},
                enabled = enabled
            )
        } else if (showChevron || (onClick != null && trailingContent == null && value == null)) {
            Icon(
                imageVector = LucideIcons.ChevronRight,
                contentDescription = null,
                tint = TextTertiary,
                modifier = Modifier.size(Dimens.iconS)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0F)
@Composable
private fun SettingsComponentsPreview() {
    SettingsGroup(title = "General Settings") {
        SettingsRow(
            title = "Display Language",
            subtitle = "Select system audio and subtitle preferences",
            value = "English",
            onClick = {}
        )
        SettingsRow(
            title = "Auto-Play Next Episode",
            subtitle = "Automatically queue next chapter when credits roll",
            checked = true,
            onCheckedChange = {}
        )
    }
}
