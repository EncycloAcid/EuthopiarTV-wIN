package com.euthopiar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.rememberWindowDimensions
import dev.chrisbanes.haze.HazeState

/**
 * Universal frosted-glass alert and confirmation dialog built on [TvModalGlassContainer].
 *
 * Uses 0.75dp hairline borders, >= 16sp body and action typography, 48dp CircleShape buttons
 * with Cancel on the left and Confirm on the right, critically damped entrance motion, and
 * KeyDown-armed TV Back handling with safe parent focus restoration.
 */
@Composable
fun EuthopiarGlassDialog(
    title: String,
    message: String = "",
    confirmText: String = "Confirm",
    dismissText: String? = "Cancel",
    icon: ImageVector? = null,
    isDestructive: Boolean = false,
    itemPreview: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit = {},
    onDismissRequest: () -> Unit = onDismiss,
    disableWindowBlur: Boolean = false,
    initialFocusOnConfirm: Boolean = !isDestructive,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    confirmEnabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    val isTv = rememberWindowDimensions().isTV
    val cancelFocusRequester = remember { FocusRequester() }
    val confirmFocusRequester = remember { FocusRequester() }
    val hasDismiss = !dismissText.isNullOrBlank()
    val initialFocusRequester = when {
        !hasDismiss -> confirmFocusRequester
        isDestructive -> cancelFocusRequester
        initialFocusOnConfirm -> confirmFocusRequester
        else -> cancelFocusRequester
    }

    var pendingDismissAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var dismissTriggered by remember { mutableStateOf(false) }

    TvModalGlassContainer(
        onDismissRequest = {
            val pending = pendingDismissAction
            pendingDismissAction = null
            if (pending != null) {
                pending()
            } else {
                onDismissRequest()
            }
        },
        modifier = modifier,
        maxWidth = if (isTv) 440.dp else 380.dp,
        horizontalMargin = 16.dp,
        verticalMargin = 16.dp,
        contentPadding = PaddingValues(24.dp),
        hazeState = hazeState,
        disableWindowBlur = disableWindowBlur,
        dismissOnBackPress = dismissOnBackPress,
        dismissOnClickOutside = dismissOnClickOutside,
        initialFocusRequester = initialFocusRequester
    ) { dismiss ->
        Column(modifier = Modifier.fillMaxWidth()) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .border(
                            HairlineWidth,
                            EuthopiarGlassTokens.HairlineBorder,
                            RoundedCornerShape(13.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Text(
                text = title,
                style = EuthopiarGlassTokens.HeaderTitle,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (message.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    style = AppTypography.bodyMedium.copy(
                        color = EuthopiarGlassTokens.TextWhite72
                    )
                )
            }

            if (itemPreview != null) {
                Spacer(modifier = Modifier.height(16.dp))
                itemPreview()
                Spacer(modifier = Modifier.height(20.dp))
            } else {
                Spacer(modifier = Modifier.height(20.dp))
            }

            TvModalButtonRow(
                confirmText = confirmText,
                onConfirm = {
                    if (!dismissTriggered && confirmEnabled) {
                        try {
                            haptic.performHapticFeedback(
                                if (hasDismiss) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                            )
                        } catch (_: Exception) {}
                        onConfirm()
                    }
                },
                dismissText = dismissText,
                onDismiss = {
                    if (!dismissTriggered) {
                        dismissTriggered = true
                        try {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } catch (_: Exception) {}
                        pendingDismissAction = onDismiss
                        dismiss()
                    }
                },
                isDestructive = isDestructive,
                confirmEnabled = confirmEnabled,
                cancelFocusRequester = cancelFocusRequester,
                confirmFocusRequester = confirmFocusRequester
            )
        }
    }
}

/**
 * Item row bounded by two 0.75dp hairlines (white 10%) with 12dp vertical padding.
 * Displays a single poster preview (36x52dp, 6dp radius), title, and metadata.
 */
@Composable
fun EuthopiarDialogSingleItemRow(
    title: String,
    metadata: String? = null,
    posterUrl: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HairlineWidth)
                .background(EuthopiarGlassTokens.HairlineDivider)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!posterUrl.isNullOrBlank()) {
                AppAsyncImage(
                    model = posterUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 36.dp, height = 52.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 52.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(HairlineWidth, EuthopiarGlassTokens.HairlineBorder, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Movie,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = AppTypography.bodyMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 22.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!metadata.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = metadata,
                        style = AppTypography.bodySmall.copy(
                            color = EuthopiarGlassTokens.TextWhiteMuted
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HairlineWidth)
                .background(EuthopiarGlassTokens.HairlineDivider)
        )
    }
}

/**
 * Item row bounded by two 0.75dp hairlines (white 10%) with 12dp vertical padding.
 * Displays up to 3 overlapping posters (26x38dp, 6dp radius, 8dp overlap) and a summary label.
 */
@Composable
fun EuthopiarDialogMultiItemRow(
    posterUrls: List<String>,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HairlineWidth)
                .background(EuthopiarGlassTokens.HairlineDivider)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val displayPosters = posterUrls.take(3)
            val stackWidth = if (displayPosters.isNotEmpty()) {
                (26 + (displayPosters.size - 1) * 18).dp
            } else {
                26.dp
            }
            Box(
                modifier = Modifier.size(width = stackWidth, height = 38.dp)
            ) {
                displayPosters.forEachIndexed { index, url ->
                    Box(
                        modifier = Modifier
                            .padding(start = (index * 18).dp)
                            .size(width = 26.dp, height = 38.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(HairlineWidth, EuthopiarGlassTokens.HairlineBorder, RoundedCornerShape(6.dp))
                    ) {
                        AppAsyncImage(
                            model = url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = label,
                style = AppTypography.bodyMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 22.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HairlineWidth)
                .background(EuthopiarGlassTokens.HairlineDivider)
        )
    }
}
