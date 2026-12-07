package com.euthopiar.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared visual tokens for the Launcher-style desktop aesthetic (`NavChrome.desktopChrome` /
 * `NavChrome.useLauncherRail`). Matches `LauncherHome` and `LauncherRail` across every screen:
 * pure black canvas, flat `#121212` / `#191919` surfaces, crisp `1.dp` hairline borders,
 * squared `6.dp` controls/cards, `12.dp` panels/modals, and solid white primary actions.
 */
object LauncherStyle {
    val PageBackground: Color = Color.Black
    val RailBackground: Color = Color(0xFF0A0A0A)
    val SurfaceBackground: Color = Color(0xFF121212)
    val SurfaceElevated: Color = Color(0xFF191919)
    val SurfaceHover: Color = Color(0xFF262626)
    val SurfaceButtonSecondary: Color = Color(0xE6101010)

    val BorderSubtle: Color = Color.White.copy(alpha = 0.08f)
    val BorderControl: Color = Color.White.copy(alpha = 0.16f)
    val BorderActive: Color = Color.White.copy(alpha = 0.35f)
    val Divider: Color = Color.White.copy(alpha = 0.08f)

    val PrimaryFill: Color = Color(0xFFF2F4F8)
    val PrimaryFillHover: Color = Color.White
    val PrimaryInk: Color = Color(0xFF0B0B0F)

    val TextPrimary: Color = Color.White
    val TextMuted: Color = Color.White.copy(alpha = 0.60f)
    val LabelGrey: Color = Color.White.copy(alpha = 0.45f)

    val ControlRadius: Dp = 6.dp
    val InnerRadius: Dp = 4.dp
    val CardRadius: Dp = 6.dp
    val PanelRadius: Dp = 12.dp
    val DialogRadius: Dp = 12.dp
    val StatPanelRadius: Dp = 16.dp

    val ControlShape: RoundedCornerShape = RoundedCornerShape(ControlRadius)
    val InnerShape: RoundedCornerShape = RoundedCornerShape(InnerRadius)
    val CardShape: RoundedCornerShape = RoundedCornerShape(CardRadius)
    val PanelShape: RoundedCornerShape = RoundedCornerShape(PanelRadius)
    val DialogShape: RoundedCornerShape = RoundedCornerShape(DialogRadius)
}
