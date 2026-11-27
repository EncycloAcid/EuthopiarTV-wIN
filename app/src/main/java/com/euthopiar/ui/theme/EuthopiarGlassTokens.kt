package com.euthopiar.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState

/**
 * Frosted glassmorphism tokens shared by modal dialogs and sheets.
 *
 * Characteristics:
 * 1. Blur Radius: 24dp Haze blur sampling the underlying screen.
 * 2. Tonal Depth: Obsidian dark 85% alpha (#0F1219) in Dark mode, 92% alpha (#000000) in AMOLED mode.
 * 3. Hairline Specular Border: 0.75dp at 16% white alpha.
 * 4. Hairline Divider: 0.75dp at 10% white alpha.
 * 5. Corner Geometry: 28dp radius for dialogs and sheets.
 * 6. Typography: 20sp Bold (96% white) title, >= 16sp subtitle/body/actions for 10-foot TV legibility.
 * 7. Action Button: 48dp solid white pill (#FFFFFF) with dark near-black text (#0B0B0F).
 */
object EuthopiarGlassTokens {
    val BlurRadius: Dp = 24.dp
    val RadiusDialog: Dp = 28.dp
    val RadiusSheet: Dp = 28.dp
    val RadiusPill: Dp = 24.dp

    val HairlineWidth: Dp = 0.75.dp
    val HairlineBorder: Color = Color.White.copy(alpha = 0.16f)
    val HairlineDivider: Color = Color.White.copy(alpha = 0.10f)

    const val ScrimAlpha: Float = 0.65f

    // Tonal fills
    val BaseDark: Color = Color(0xFF0F1219)
    val TextDark: Color = Color(0xFF0B0B0F)

    fun cardFill(isAmoled: Boolean): Color =
        if (isAmoled) Color.Black.copy(alpha = 0.92f) else BaseDark.copy(alpha = 0.85f)

    fun fallbackFill(isAmoled: Boolean): Color =
        if (isAmoled) Color.Black.copy(alpha = 0.96f) else BaseDark.copy(alpha = 0.96f)

    // Text colors
    val TextWhite96: Color = Color.White.copy(alpha = 0.96f)
    val TextWhite82: Color = Color.White.copy(alpha = 0.82f)
    val TextWhite72: Color = Color.White.copy(alpha = 0.72f)
    val TextWhiteMuted: Color = Color.White.copy(alpha = 0.64f)
    val TextWhite54: Color = Color.White.copy(alpha = 0.54f)
    val TextWhite42: Color = Color.White.copy(alpha = 0.42f)

    // Typography styles
    val HeaderTitle: TextStyle = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        color = TextWhite96
    )

    val HeaderSubtitle: TextStyle = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = TextWhiteMuted
    )

    val SectionHeader: TextStyle = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = TextWhite96
    )

    val BodyText: TextStyle = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = TextWhite72
    )

    val PrimaryButtonText: TextStyle = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        color = TextDark
    )

    val SecondaryButtonText: TextStyle = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        color = TextWhite72
    )
}

/**
 * Standard modifier for modal glass cards (Dialogs & Sheets) synced with the Hero mood palette
 * and unified lighting/catchlight bevel while preserving clean 0.35x Haze blur scaling.
 */
fun Modifier.euthopiarGlassCard(
    shape: Shape = RoundedCornerShape(EuthopiarGlassTokens.RadiusDialog),
    hazeState: HazeState? = null,
    isAmoled: Boolean = false,
    moodColor: Color = Color.Unspecified,
    borderWidth: Dp = EuthopiarGlassTokens.HairlineWidth,
    useWindowBlurTranslucentFill: Boolean = false,
): Modifier = heroMoodGlassSurface(
    shape = shape,
    moodColor = moodColor,
    isAmoled = isAmoled,
    hazeState = hazeState,
    blurRadius = EuthopiarGlassTokens.BlurRadius,
    borderWidth = borderWidth,
    topLightAlpha = 0.09f,
    catchlightAlpha = 0.36f,
    solidAlpha = if (isAmoled) 0.92f else 0.86f,
    useWindowBlurTranslucentFill = useWindowBlurTranslucentFill
)
