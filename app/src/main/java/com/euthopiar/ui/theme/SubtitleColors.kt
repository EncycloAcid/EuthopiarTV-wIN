package com.euthopiar.ui.theme

import androidx.compose.ui.graphics.Color
import java.util.Locale

/**
 * Subtitle color presets shared across TV settings preview and player rendering.
 * Note: These are user content customization presets, NOT UI chrome tokens.
 */
object SubtitleColors {
    val White = Color(0xFFFFFFFF)
    val Yellow = Color(0xFFFFD60A)
    val Cyan = Color(0xFF64D2FF)
    val Green = Color(0xFF4CC38A)
    val Warm = Color(0xFFFFE5B4)

    fun resolve(name: String): Color = when (name.trim().uppercase(Locale.US)) {
        "YELLOW" -> Yellow
        "CYAN" -> Cyan
        "GREEN" -> Green
        "WARM" -> Warm
        else -> White
    }
}
