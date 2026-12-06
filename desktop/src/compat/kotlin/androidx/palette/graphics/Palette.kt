package androidx.palette.graphics

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * AndroidX Palette on desktop: colour quantisation (5-bit histogram) followed by the same
 * target selection as AndroidX (vibrant / muted × light / normal / dark).
 */
class Palette private constructor(val swatches: List<Swatch>) {

    class Swatch(val rgb: Int, val population: Int) {
        val hsl: FloatArray by lazy { FloatArray(3).also { androidx.core.graphics.ColorUtils.colorToHSL(rgb, it) } }
        val titleTextColor: Int get() = if (hsl[2] > 0.5f) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        val bodyTextColor: Int get() = if (hsl[2] > 0.5f) 0xCC000000.toInt() else 0xCCFFFFFF.toInt()
    }

    private class Target(val minS: Float, val tS: Float, val maxS: Float, val minL: Float, val tL: Float, val maxL: Float)

    private val used = HashSet<Int>()
    private fun pick(t: Target): Swatch? {
        val maxPop = swatches.maxOfOrNull { it.population }?.toFloat() ?: return null
        return swatches.filter { s ->
            val (_, sat, l) = s.hsl.let { Triple(it[0], it[1], it[2]) }
            sat in t.minS..t.maxS && l in t.minL..t.maxL && s.rgb !in used
        }.maxByOrNull { s ->
            (1 - abs(s.hsl[1] - t.tS)) * 0.24f + (1 - abs(s.hsl[2] - t.tL)) * 0.52f + (s.population / maxPop) * 0.24f
        }?.also { used += it.rgb }
    }

    val vibrantSwatch: Swatch? = pick(Target(0.35f, 1f, 1f, 0.3f, 0.5f, 0.7f))
    val lightVibrantSwatch: Swatch? = pick(Target(0.35f, 1f, 1f, 0.55f, 0.74f, 1f))
    val darkVibrantSwatch: Swatch? = pick(Target(0.35f, 1f, 1f, 0f, 0.26f, 0.45f))
    val mutedSwatch: Swatch? = pick(Target(0f, 0.3f, 0.4f, 0.3f, 0.5f, 0.7f))
    val lightMutedSwatch: Swatch? = pick(Target(0f, 0.3f, 0.4f, 0.55f, 0.74f, 1f))
    val darkMutedSwatch: Swatch? = pick(Target(0f, 0.3f, 0.4f, 0f, 0.26f, 0.45f))
    val dominantSwatch: Swatch? = swatches.maxByOrNull { it.population }

    fun getVibrantColor(default: Int) = vibrantSwatch?.rgb ?: default
    fun getLightVibrantColor(default: Int) = lightVibrantSwatch?.rgb ?: default
    fun getDarkVibrantColor(default: Int) = darkVibrantSwatch?.rgb ?: default
    fun getMutedColor(default: Int) = mutedSwatch?.rgb ?: default
    fun getLightMutedColor(default: Int) = lightMutedSwatch?.rgb ?: default
    fun getDarkMutedColor(default: Int) = darkMutedSwatch?.rgb ?: default
    fun getDominantColor(default: Int) = dominantSwatch?.rgb ?: default

    class Builder(private val bitmap: Bitmap) {
        private var maxColors = 16
        fun maximumColorCount(n: Int) = apply { maxColors = n }
        fun resizeBitmapArea(area: Int) = this
        fun clearFilters() = this
        fun setRegion(l: Int, t: Int, r: Int, b: Int) = this
        fun generate(): Palette {
            val w = bitmap.width; val h = bitmap.height
            val step = max(1, (max(w, h) / 112))
            val hist = HashMap<Int, IntArray>() // key → [count, rSum, gSum, bSum]
            var y = 0
            while (y < h) {
                var x = 0
                while (x < w) {
                    val c = bitmap.getPixel(x, y)
                    if ((c ushr 24) >= 128) {
                        val r = (c shr 16) and 0xFF; val g = (c shr 8) and 0xFF; val b = c and 0xFF
                        val l = (max(r, max(g, b)) + min(r, min(g, b))) / 510f
                        if (l in 0.05f..0.95f) { // AndroidX default filter drops near black/white
                            val key = ((r shr 3) shl 10) or ((g shr 3) shl 5) or (b shr 3)
                            val a = hist.getOrPut(key) { IntArray(4) }
                            a[0]++; a[1] += r; a[2] += g; a[3] += b
                        }
                    }
                    x += step
                }
                y += step
            }
            val swatches = hist.values.sortedByDescending { it[0] }.take(maxColors.coerceAtLeast(1) * 4)
                .map { a -> Swatch((0xFF shl 24) or ((a[1] / a[0]) shl 16) or ((a[2] / a[0]) shl 8) or (a[3] / a[0]), a[0]) }
            return Palette(swatches)
        }
        fun generate(listener: PaletteAsyncListener) {
            paletteExecutor.execute {
                val result = runCatching { generate() }.getOrNull()
                javax.swing.SwingUtilities.invokeLater { listener.onGenerated(result) }
            }
        }
    }

    fun interface PaletteAsyncListener { fun onGenerated(palette: Palette?) }

    companion object {
        private val paletteExecutor = java.util.concurrent.Executors.newFixedThreadPool(2) { r ->
            Thread(r, "euthopiar-palette").apply { isDaemon = true }
        }
        @JvmStatic fun from(bitmap: Bitmap) = Builder(bitmap)
    }
}
