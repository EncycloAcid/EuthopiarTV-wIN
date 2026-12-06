package androidx.core.graphics

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ColorUtils {
    @JvmStatic fun colorToHSL(color: Int, outHsl: FloatArray) {
        val r = ((color shr 16) and 0xFF) / 255f; val g = ((color shr 8) and 0xFF) / 255f; val b = (color and 0xFF) / 255f
        val mx = max(r, max(g, b)); val mn = min(r, min(g, b)); val d = mx - mn
        val l = (mx + mn) / 2f
        val h: Float; val s: Float
        if (mx == mn) { h = 0f; s = 0f } else {
            h = when (mx) { r -> ((g - b) / d) % 6f; g -> (b - r) / d + 2f; else -> (r - g) / d + 4f } * 60f
            s = d / (1f - abs(2f * l - 1f))
        }
        outHsl[0] = (h + 360f) % 360f; outHsl[1] = s.coerceIn(0f, 1f); outHsl[2] = l.coerceIn(0f, 1f)
    }
    @JvmStatic fun HSLToColor(hsl: FloatArray): Int {
        val h = hsl[0]; val s = hsl[1]; val l = hsl[2]
        val c = (1f - abs(2 * l - 1f)) * s; val m = l - 0.5f * c; val x = c * (1f - abs((h / 60f % 2f) - 1f))
        val hi = (h.toInt() / 60) % 6
        val (r, g, b) = when (hi) { 0 -> Triple(c, x, 0f); 1 -> Triple(x, c, 0f); 2 -> Triple(0f, c, x); 3 -> Triple(0f, x, c); 4 -> Triple(x, 0f, c); else -> Triple(c, 0f, x) }
        fun ch(v: Float) = ((v + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ch(r) shl 16) or (ch(g) shl 8) or ch(b)
    }
    @JvmStatic fun calculateLuminance(color: Int): Double {
        fun lin(c: Int): Double { val v = c / 255.0; return if (v < 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4) }
        return 0.2126 * lin((color shr 16) and 0xFF) + 0.7152 * lin((color shr 8) and 0xFF) + 0.0722 * lin(color and 0xFF)
    }
    @JvmStatic fun blendARGB(c1: Int, c2: Int, ratio: Float): Int {
        val inv = 1f - ratio
        fun ch(sh: Int) = ((((c1 shr sh) and 0xFF) * inv) + (((c2 shr sh) and 0xFF) * ratio)).toInt()
        return (ch(24) shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
    @JvmStatic fun setAlphaComponent(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha shl 24)
}
