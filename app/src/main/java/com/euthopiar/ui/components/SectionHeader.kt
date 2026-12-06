package com.euthopiar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.euthopiar.data.preferences.SectionLabelStyle
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.ShapeS
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary
import com.euthopiar.ui.theme.rememberWindowDimensions

/**
 * Clean typographic section header for catalog rails and detail shelves.
 * Preserves [style] and [eyebrow] parameters for source compatibility while rendering
 * a unified, high-legibility 10-foot header without decorative flourishes.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun SectionHeader(
    title: String,
    style: SectionLabelStyle,
    subtitle: String? = null,
    eyebrow: String? = null,
    modifier: Modifier = Modifier,
    onSeeAll: (() -> Unit)? = null,
    actionLabel: String = "See all",
    startPaddingOverride: Dp? = null
) {
    val windowDimensions = rememberWindowDimensions()
    val scaleMode = LocalCardScaleMode.current

    val topSpacing = CardDimensions.railTopSpacing(scaleMode)
    val bottomSpacing = CardDimensions.headerToCardsSpacing(scaleMode)
    val titleFontSize = CardDimensions.sectionTitleFontSize(scaleMode)
    val subtitleFontSize = CardDimensions.sectionSubtitleFontSize(scaleMode)
    val hasSubtitle = !subtitle.isNullOrBlank()
    val titleStyle = remember(titleFontSize) {
        AppTypography.titleLarge.copy(
            fontSize = titleFontSize,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.015).em,
            shadow = if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) null else Shadow(
                color = Color.Black.copy(alpha = 0.45f),
                offset = Offset(0f, 2f),
                blurRadius = 10f
            )
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = startPaddingOverride ?: windowDimensions.startContentMargin,
                end = windowDimensions.horizontalMargin
            )
            .padding(top = topSpacing, bottom = bottomSpacing),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = titleStyle,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (hasSubtitle) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle.orEmpty(),
                    style = AppTypography.bodyMedium.copy(fontSize = subtitleFontSize),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onSeeAll != null) {
            Spacer(modifier = Modifier.width(12.dp))
            SectionHeaderSeeAllButton(actionLabel = actionLabel, title = title, onSeeAll = onSeeAll)
        }
    }
}

/**
 * Backward-compatible SectionHeader overload.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    onSeeAll: (() -> Unit)? = null,
    actionLabel: String = "See all"
) {
    SectionHeader(
        title = title,
        style = SectionLabelStyle.AccentBar,
        subtitle = null,
        eyebrow = null,
        modifier = modifier,
        onSeeAll = onSeeAll,
        actionLabel = actionLabel
    )
}

@Composable
private fun SectionHeaderSeeAllButton(
    actionLabel: String,
    title: String,
    onSeeAll: () -> Unit
) {
    val windowDimensions = rememberWindowDimensions()
    val seeAllFocusKey = LocalTvFocusRowScope.current?.let { "${it.rowKey}:see_all" }
    if (com.euthopiar.ui.navigation.NavChrome.desktopChrome) {
        val interaction = remember { MutableInteractionSource() }
        val hovered by interaction.collectIsHoveredAsState()
        var isFocused by remember { mutableStateOf(false) }
        val active = hovered || isFocused
        val shape = com.euthopiar.ui.theme.LauncherStyle.ControlShape
        Box(
            modifier = Modifier
                .clip(shape)
                .background(
                    if (active) com.euthopiar.ui.theme.LauncherStyle.SurfaceHover
                    else com.euthopiar.ui.theme.LauncherStyle.SurfaceBackground,
                    shape
                )
                .border(
                    1.dp,
                    if (active) com.euthopiar.ui.theme.LauncherStyle.BorderActive
                    else com.euthopiar.ui.theme.LauncherStyle.BorderSubtle,
                    shape
                )
                .hoverable(interaction)
                .tvClickable(
                    shape = shape,
                    focusedScale = 1f,
                    pressScale = 0.985f,
                    focusedBorderWidth = 0.dp,
                    focusedElevation = 0.dp,
                    focusKey = seeAllFocusKey,
                    onFocusChange = { isFocused = it },
                    onClickLabel = "$actionLabel $title",
                    onClick = onSeeAll
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = actionLabel,
                style = AppTypography.labelLarge.copy(fontSize = 13.sp),
                fontWeight = FontWeight.Medium,
                color = if (active) Color.White else com.euthopiar.ui.theme.LauncherStyle.TextMuted,
                maxLines = 1,
                softWrap = false
            )
        }
        return
    }
    if (windowDimensions.isTV) {
        var isFocused by remember { mutableStateOf(false) }
        val glassColors = rememberTvGlassFocusColors(
            isFocused = isFocused,
            unfocusedContainer = Color.White.copy(alpha = 0.08f),
            focusedContainer = Color.White,
            focusedContentColor = Color(0xFF0B0B0F),
            unfocusedContentColor = Color.White,
            unfocusedBorderAlpha = 0.20f,
            reduceMotion = LocalReduceMotion.current
        )
        Box(
            modifier = Modifier
                .sizeIn(minWidth = Dimens.minTouchTarget, minHeight = Dimens.minTouchTarget)
                .tvClickable(
                    shape = CircleShape,
                    focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                    pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                    focusedBorderWidth = 0.dp,
                    focusedElevation = 0.dp,
                    focusKey = seeAllFocusKey,
                    onFocusChange = { isFocused = it },
                    onClickLabel = "$actionLabel $title",
                    onClick = onSeeAll
                )
                .clip(CircleShape)
                .background(glassColors.containerColor)
                .border(HairlineWidth, glassColors.borderColor, CircleShape)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = actionLabel,
                style = AppTypography.labelLarge.copy(fontSize = 16.sp),
                fontWeight = FontWeight.SemiBold,
                color = glassColors.contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
        return
    }

    Box(
        modifier = Modifier
            .sizeIn(minWidth = Dimens.minTouchTarget, minHeight = Dimens.minTouchTarget)
            .tvClickable(
                shape = ShapeS,
                focusedScale = EuthopiarMotionTokens.ControlFocusScale,
                pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                focusKey = seeAllFocusKey,
                onClickLabel = "$actionLabel $title",
                onClick = onSeeAll
            )
            .clip(ShapeS),
        contentAlignment = Alignment.CenterEnd
    ) {
        Text(
            text = actionLabel,
            style = AppTypography.labelMedium.copy(fontSize = 16.sp),
            fontWeight = FontWeight.Medium,
            color = TextSecondary
        )
    }
}

/**
 * Legacy Section Header preserved for source compatibility.
 */
@Composable
@Suppress("unused", "UNUSED_PARAMETER")
fun LegacySectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    onSeeAll: (() -> Unit)? = null,
    actionLabel: String = "See all",
    showBar: Boolean = true,
    showShine: Boolean = true
) {
    SectionHeader(
        title = title,
        modifier = modifier,
        onSeeAll = onSeeAll,
        actionLabel = actionLabel
    )
}
