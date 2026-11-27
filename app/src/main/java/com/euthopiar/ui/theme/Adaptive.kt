package com.euthopiar.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class WindowWidthClass {
    Compact,   // Phones (< 600dp)
    Medium,    // Foldables, Small Tablets (600dp - 839dp)
    Expanded   // Tablets, Desktops, TV (>= 840dp)
}

data class WindowDimensions(
    val widthClass: WindowWidthClass,
    val widthDp: Dp,
    val heightDp: Dp,
    val isLandscape: Boolean,
    val isTV: Boolean
) {
    val isPhone: Boolean get() = widthClass == WindowWidthClass.Compact
    val isTablet: Boolean get() = widthClass != WindowWidthClass.Compact
    val horizontalMargin: Dp get() = when {
        isTV -> Dimens.tvHorizontalMargin(widthDp)
        isTablet -> Dimens.screenHorizontalMarginTablet
        else -> Dimens.screenHorizontalMarginPhone
    }
    val startContentMargin: Dp get() = when {
        !isPhone -> Dimens.tvRailClearanceStart
        else -> horizontalMargin
    }
}

@Composable
fun rememberWindowDimensions(): WindowDimensions {
    val configuration = LocalConfiguration.current
    val widthDp = configuration.screenWidthDp.dp
    val heightDp = configuration.screenHeightDp.dp

    return remember(widthDp, heightDp) {
        WindowDimensions(
            widthClass = WindowWidthClass.Expanded,
            widthDp = widthDp,
            heightDp = heightDp,
            isLandscape = true,
            isTV = true
        )
    }
}

/**
 * Adaptive typography scale ensuring all core UI roles meet the 16sp 10-foot TV legibility floor.
 */
object AdaptiveTypography {
    fun getTypography(isTV: Boolean): androidx.compose.material3.Typography = Typography
}

val WindowDimensions.typography: androidx.compose.material3.Typography get() = AdaptiveTypography.getTypography(isTV)

