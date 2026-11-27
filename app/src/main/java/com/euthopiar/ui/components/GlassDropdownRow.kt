package com.euthopiar.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import com.euthopiar.ui.icons.LucideIcons
import com.euthopiar.ui.theme.AppTypography
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarMotionTokens
import com.euthopiar.ui.theme.HairlineWidth
import com.euthopiar.ui.theme.LocalAmoledMode
import com.euthopiar.ui.theme.LocalReduceMotion
import com.euthopiar.ui.theme.TextPrimary
import com.euthopiar.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * Data model for an option in [GlassDropdownRow].
 */
data class DropdownOption<T>(
    val value: T,
    val title: String,
    val subtitle: String? = null,
    val dividerBefore: Boolean = false,
    val colorBadge: Color? = null,
)

/**
 * Shared reusable frosted glass dropdown row.
 * Displays a label + optional description on the start, and a glass pill trigger
 * that opens an aligned DropdownMenu on the end.
 */
@Composable
fun <T> GlassDropdownRow(
    label: String,
    description: String? = null,
    options: List<DropdownOption<T>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    showTopDivider: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    var triggerFocused by remember { mutableStateOf(false) }
    var triggerWidthDp by remember { mutableStateOf(0.dp) }

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val isAmoled = LocalAmoledMode.current
    val coroutineScope = rememberCoroutineScope()
    val triggerFocusRequester = remember { FocusRequester() }
    val currentExpanded by rememberUpdatedState(expanded)

    val selectedOption = remember(options, selected) {
        options.firstOrNull { it.value == selected }
    }
    val selectedTitle = selectedOption?.title.orEmpty()

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reduceMotion) snap() else EuthopiarMotionTokens.SpringFocus,
        label = "chevronRotation",
    )

    val focusColors = rememberTvGlassFocusColors(
        isFocused = triggerFocused,
        isSelected = expanded,
        unfocusedContainer = Color.White.copy(alpha = 0.08f),
        selectedContainer = Color.White.copy(alpha = 0.16f),
        unfocusedContentColor = Color.White,
        unselectedContentColor = Color.White,
        unfocusedBorderAlpha = 0.14f,
        selectedBorderAlpha = 0.28f,
        reduceMotion = reduceMotion,
    )

    val triggerShape = remember { RoundedCornerShape(20.dp) }
    val menuShape = remember { RoundedCornerShape(16.dp) }
    val badgeShape = remember { RoundedCornerShape(3.dp) }
    val menuBorderStroke = remember { BorderStroke(HairlineWidth, Color.White.copy(alpha = 0.14f)) }
    val menuContainerColor = remember(isAmoled) {
        if (isAmoled) Color(0xFF0A0C10) else Color(0xFF1F1F25)
    }
    val itemShape = remember { RoundedCornerShape(10.dp) }
    val dividerColor = remember { Color.White.copy(alpha = 0.08f) }
    val menuDividerColor = remember { Color.White.copy(alpha = 0.10f) }

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        if (showTopDivider) {
            HorizontalDivider(
                thickness = HairlineWidth,
                color = dividerColor,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            ) {
                Text(
                    text = label,
                    style = AppTypography.titleSmall.copy(
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = TextPrimary,
                )

                if (!description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = description,
                        style = AppTypography.bodyMedium.copy(
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = TextSecondary,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .wrapContentHeight(Alignment.CenterVertically)
                    .onGloballyPositioned { coordinates ->
                        triggerWidthDp = with(density) { coordinates.size.width.toDp() }
                    },
                contentAlignment = Alignment.CenterEnd,
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = Dimens.minTouchTarget)
                        .semantics {
                            role = Role.DropdownList
                            contentDescription = if (description != null) {
                                "$label, $description, $selectedTitle"
                            } else {
                                "$label, $selectedTitle"
                            }
                            stateDescription = if (expanded) "Expanded" else "Collapsed"
                        }
                        .focusRequester(triggerFocusRequester)
                        .tvClickable(
                            shape = triggerShape,
                            role = Role.DropdownList,
                            onClickLabel = if (expanded) "Collapse $label menu" else "Expand $label menu",
                            focusedScale = 1.035f,
                            pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                            focusedBorderWidth = 0.dp,
                            focusedElevation = 0.dp,
                            onFocusChange = { triggerFocused = it },
                            onClick = {
                                if (options.isNotEmpty()) {
                                    expanded = !expanded
                                }
                            },
                        )
                        .clip(triggerShape)
                        .background(focusColors.containerColor)
                        .then(
                            if (focusColors.hairlineBorderAlpha > 0.01f) {
                                Modifier.border(HairlineWidth, focusColors.borderColor, triggerShape)
                            } else {
                                Modifier
                            },
                        )
                        .padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (selectedOption?.colorBadge != null) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(badgeShape)
                                .background(selectedOption.colorBadge)
                                .border(HairlineWidth, Color.White.copy(alpha = 0.4f), badgeShape),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    Text(
                        text = selectedTitle,
                        style = AppTypography.labelLarge.copy(
                            fontSize = 16.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = focusColors.contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Icon(
                        imageVector = LucideIcons.ChevronDown,
                        contentDescription = null,
                        tint = focusColors.contentColor,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer {
                                rotationZ = chevronRotation
                            },
                    )
                }

                val menuWidth = 280.dp
                val xOffset = if (triggerWidthDp > 0.dp) triggerWidthDp - menuWidth else 0.dp
                val isMenuExpanded = expanded && options.isNotEmpty()

                MaterialTheme(
                    colorScheme = MaterialTheme.colorScheme.copy(
                        surface = menuContainerColor,
                    ),
                ) {
                    DropdownMenu(
                        expanded = isMenuExpanded,
                        onDismissRequest = { expanded = false },
                        offset = DpOffset(x = xOffset, y = 4.dp),
                        properties = PopupProperties(
                            focusable = true,
                            dismissOnBackPress = true,
                            dismissOnClickOutside = true,
                        ),
                        shape = menuShape,
                        containerColor = menuContainerColor,
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp,
                        border = menuBorderStroke,
                        modifier = Modifier.width(menuWidth),
                    ) {
                        val initialFocusIndex = remember(options, selected) {
                            options.indexOfFirst { it.value == selected }.coerceAtLeast(0)
                        }
                        val initialItemFocusRequester = remember { FocusRequester() }
                        var armedBackKeyDown by remember { mutableStateOf(false) }

                        LaunchedEffect(isMenuExpanded, initialFocusIndex) {
                            if (isMenuExpanded) {
                                armedBackKeyDown = false
                                withFrameNanos { }
                                withFrameNanos { }
                                runCatching { initialItemFocusRequester.requestFocus() }
                            }
                        }

                        DisposableEffect(Unit) {
                            onDispose {
                                coroutineScope.launch {
                                    withFrameNanos { }
                                    withFrameNanos { }
                                    if (!currentExpanded) {
                                        runCatching { triggerFocusRequester.requestFocus() }
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onPreviewKeyEvent { event ->
                                    if (event.key == Key.Back || event.key == Key.Escape) {
                                        when (event.type) {
                                            KeyEventType.KeyDown -> {
                                                if (event.nativeKeyEvent.repeatCount == 0) {
                                                    armedBackKeyDown = true
                                                }
                                                true
                                            }
                                            KeyEventType.KeyUp -> {
                                                if (armedBackKeyDown && !event.nativeKeyEvent.isCanceled) {
                                                    armedBackKeyDown = false
                                                    expanded = false
                                                }
                                                true
                                            }
                                            else -> true
                                        }
                                    } else {
                                        false
                                    }
                                }
                                .padding(6.dp),
                        ) {
                            options.forEachIndexed { index, option ->
                                if (option.dividerBefore) {
                                    HorizontalDivider(
                                        thickness = HairlineWidth,
                                        color = menuDividerColor,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }

                                val isSelected = option.value == selected
                                var itemFocused by remember { mutableStateOf(false) }
                                val itemColors = rememberTvGlassFocusColors(
                                    isFocused = itemFocused,
                                    isSelected = isSelected,
                                    unfocusedContainer = Color.Transparent,
                                    selectedContainer = Color.White.copy(alpha = 0.12f),
                                    unfocusedContentColor = Color.White,
                                    unselectedContentColor = Color.White.copy(alpha = 0.90f),
                                    unfocusedBorderAlpha = 0f,
                                    selectedBorderAlpha = 0.18f,
                                    reduceMotion = reduceMotion,
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = Dimens.minTouchTarget)
                                        .then(
                                            if (index == initialFocusIndex) {
                                                Modifier.focusRequester(initialItemFocusRequester)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .semantics { this.selected = isSelected }
                                        .tvClickable(
                                            shape = itemShape,
                                            role = Role.RadioButton,
                                            onClickLabel = option.title,
                                            focusedScale = 1.02f,
                                            pressScale = EuthopiarMotionTokens.KeyPressRecoilScale,
                                            focusedBorderWidth = 0.dp,
                                            focusedElevation = 0.dp,
                                            onFocusChange = { itemFocused = it },
                                            onClick = {
                                                try {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                } catch (_: Exception) {
                                                    try {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    } catch (_: Exception) {}
                                                }
                                                onSelected(option.value)
                                                expanded = false
                                            },
                                        )
                                        .clip(itemShape)
                                        .background(itemColors.containerColor)
                                        .then(
                                            if (itemColors.hairlineBorderAlpha > 0.01f) {
                                                Modifier.border(HairlineWidth, itemColors.borderColor, itemShape)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.size(18.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = LucideIcons.Check,
                                                contentDescription = "Selected",
                                                tint = itemColors.contentColor,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    if (option.colorBadge != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(badgeShape)
                                                .background(option.colorBadge)
                                                .border(HairlineWidth, Color.White.copy(alpha = 0.4f), badgeShape),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = option.title,
                                            style = AppTypography.bodyMedium.copy(
                                                fontSize = 16.sp,
                                                lineHeight = 22.sp,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            ),
                                            color = itemColors.contentColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )

                                        if (!option.subtitle.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = option.subtitle,
                                                style = AppTypography.bodySmall.copy(
                                                    fontSize = 16.sp,
                                                    lineHeight = 22.sp,
                                                    fontWeight = FontWeight.Normal,
                                                ),
                                                color = itemColors.secondaryContentColor,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0F)
@Composable
private fun GlassDropdownRowPreview() {
    var selectedNav by remember { mutableStateOf("floating") }
    var selectedPosters by remember { mutableStateOf("flagship") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0B0B0F))
            .padding(16.dp),
    ) {
        GlassDropdownRow(
            label = "Navigation",
            description = "How the bar sits",
            options = listOf(
                DropdownOption("floating", "Floating Glass Pill", "Frosted acrylic dock suspended above bottom with fluid motion"),
                DropdownOption("docked", "Docked Edge Bar", "Classic edge-to-edge docked navigation bar"),
            ),
            selected = selectedNav,
            onSelected = { selectedNav = it },
            showTopDivider = false,
        )

        GlassDropdownRow(
            label = "Posters",
            description = "Size and density",
            options = listOf(
                DropdownOption("flagship", "Flagship Cinema", "Cinematic 2.0x poster scale with rich breathing room"),
                DropdownOption("compact", "Compact Grid", "Balanced 1.0x layout for maximum catalog density"),
            ),
            selected = selectedPosters,
            onSelected = { selectedPosters = it },
            showTopDivider = true,
        )
    }
}
