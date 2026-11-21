package com.euthopiar.ui.details.downloads

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.euthopiar.ui.components.rememberTvGlassFocusColors
import com.euthopiar.ui.components.tvClickable
import com.euthopiar.ui.theme.AppFontFamily
import com.euthopiar.ui.theme.rememberWindowDimensions
import kotlin.math.roundToInt

/**
 * Editorial text-only tabs row:
 * - Tabs: "All", "P2P", "Direct" (13sp Medium).
 * - Underline animates x-offset and width with spring(0.75f, 500f).
 * - Text color animates over 150ms.
 * - 0.5dp hairline under full tab row, 1.5dp white underline on top.
 * - Tab row is hidden entirely if tabs.size <= 1.
 */
@Composable
fun DownloadTabs(
    tabs: List<DownloadTab>,
    selectedTab: DownloadTab,
    onTabSelected: (DownloadTab) -> Unit,
    modifier: Modifier = Modifier,
    firstTabFocusRequester: androidx.compose.ui.focus.FocusRequester? = null
) {
    val reduceMotion = isReduceMotion()
    val isTv = rememberWindowDimensions().isTV
    val density = LocalDensity.current

    var tabBounds by remember { mutableStateOf(mapOf<DownloadTab, Pair<Float, Float>>()) }

    val currentBounds = tabBounds[selectedTab] ?: Pair(0f, 0f)

    val animatedIndicatorOffset by animateFloatAsState(
        targetValue = currentBounds.first,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.75f, stiffness = 500f),
        label = "tabIndicatorOffset"
    )

    val animatedIndicatorWidth by animateFloatAsState(
        targetValue = currentBounds.second,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.75f, stiffness = 500f),
        label = "tabIndicatorWidth"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = DownloadTokens.tabGapAbove, bottom = DownloadTokens.tabGapBelow)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DownloadTokens.tabSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = tab == selectedTab
                var isFocused by remember { mutableStateOf(false) }
                val tvColors = if (isTv) {
                    rememberTvGlassFocusColors(
                        isFocused = isFocused,
                        isSelected = isSelected,
                        unfocusedContainer = Color.White.copy(alpha = 0.06f),
                        selectedContainer = Color.White.copy(alpha = 0.16f),
                        focusedContainer = Color.White,
                        focusedContentColor = Color(0xFF0B0B0F),
                        unfocusedContentColor = Color.White,
                        unselectedContentColor = DownloadTokens.textMuted,
                        unfocusedBorderAlpha = 0.14f,
                        selectedBorderAlpha = 0.30f,
                        reduceMotion = reduceMotion
                    )
                } else null
                val textColor by animateColorAsState(
                    targetValue = when {
                        isTv && tvColors != null -> tvColors.contentColor
                        isSelected -> DownloadTokens.textPrimary
                        else -> DownloadTokens.textMuted
                    },
                    animationSpec = if (reduceMotion) snap() else tween(DownloadTokens.TAB_TEXT_COLOR_DURATION_MS),
                    label = "tabTextColor_${tab.name}"
                )

                Box(
                    modifier = Modifier
                        .zIndex(if (isTv && isFocused) 2f else 0f)
                        .then(
                            if (index == 0 && firstTabFocusRequester != null) {
                                Modifier.focusRequester(firstTabFocusRequester)
                            } else Modifier
                        )
                        .onGloballyPositioned { coordinates ->
                            val parent = coordinates.parentLayoutCoordinates
                            if (parent != null) {
                                val pos = coordinates.positionInParent()
                                val w = coordinates.size.width.toFloat()
                                val current = tabBounds[tab]
                                if (current == null || current.first != pos.x || current.second != w) {
                                    tabBounds = tabBounds + (tab to Pair(pos.x, w))
                                }
                            }
                        }
                        .then(
                            if (isTv && tvColors != null) {
                                Modifier
                                    .tvClickable(
                                        shape = CircleShape,
                                        focusedScale = 1.05f,
                                        pressScale = 0.965f,
                                        focusedBorderWidth = 0.dp,
                                        focusedElevation = 6.dp,
                                        onFocusChange = { isFocused = it },
                                        onClickLabel = "${tab.title} sources tab",
                                        onClick = { onTabSelected(tab) }
                                    )
                                    .clip(CircleShape)
                                    .background(tvColors.containerColor)
                                    .border(0.6.dp, tvColors.borderColor, CircleShape)
                                    .padding(horizontal = 16.dp, vertical = 7.dp)
                            } else {
                                Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onTabSelected(tab) }
                                    )
                                    .padding(bottom = DownloadTokens.tabPaddingBottom)
                            }
                        )
                        .semantics {
                            this.role = Role.Tab
                            this.selected = isSelected
                        }
                ) {
                    Text(
                        text = tab.title,
                        style = TextStyle(
                            fontFamily = AppFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = if (isTv) 16.sp else 13.sp,
                            color = textColor
                        )
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(DownloadTokens.tabUnderlineHeight)
        ) {
            // Full-width hairline divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DownloadTokens.hairlineHeight)
                    .align(Alignment.BottomStart)
                    .background(DownloadTokens.hairline)
            )

            // Animated active underline indicator
            if (animatedIndicatorWidth > 0f) {
                val widthDp = with(density) { animatedIndicatorWidth.toDp() }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x = animatedIndicatorOffset.roundToInt(), y = 0) }
                        .width(widthDp)
                        .height(DownloadTokens.tabUnderlineHeight)
                        .align(Alignment.BottomStart)
                        .background(Color.White)
                )
            }
        }
    }
}
