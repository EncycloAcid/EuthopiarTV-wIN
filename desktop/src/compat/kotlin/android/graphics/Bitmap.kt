package android.graphics

import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.OutputStream
import javax.imageio.ImageIO

/** android.graphics.Bitmap backed by a java.awt BufferedImage (ARGB). */
class Bitmap internal constructor(internal var image: BufferedImage, var config: Config = Config.ARGB_8888) {
    enum class Config { ALPHA_8, RGB_565, ARGB_4444, ARGB_8888, RGBA_F16, HARDWARE, RGBA_1010102 }
    enum class CompressFormat { JPEG, PNG, WEBP, WEBP_LOSSY, WEBP_LOSSLESS }

    val width: Int get() = image.width
    val height: Int get() = image.height
    var isRecycled: Boolean = false; private set
    val byteCount: Int get() = width * height * 4
    val allocationByteCount: Int get() = byteCount
    val hasAlpha: Boolean get() = true
    fun hasAlpha() = true
    var density: Int = 160
    fun recycle() { isRecycled = true }
    fun getPixel(x: Int, y: Int): Int = image.getRGB(x, y)
    fun setPixel(x: Int, y: Int, c: Int) = image.setRGB(x, y, c)
    fun getPixels(pixels: IntArray, offset: Int, stride: Int, x: Int, y: Int, w: Int, h: Int) { image.getRGB(x, y, w, h, pixels, offset, stride) }
    fun setPixels(pixels: IntArray, offset: Int, stride: Int, x: Int, y: Int, w: Int, h: Int) { image.setRGB(x, y, w, h, pixels, offset, stride) }
    fun eraseColor(c: Int) { val g = image.createGraphics(); g.composite = java.awt.AlphaComposite.Src; g.color = java.awt.Color(c, true); g.fillRect(0, 0, width, height); g.dispose() }
    fun copy(config: Config?, mutable: Boolean): Bitmap = Bitmap(deepCopy(image), config ?: this.config)
    fun compress(format: CompressFormat, quality: Int, out: OutputStream): Boolean {
        val fmt = if (format == CompressFormat.PNG) "png" else "jpg"
        val img = if (fmt == "jpg") BufferedImage(width, height, BufferedImage.TYPE_INT_RGB).also { it.createGraphics().apply { drawImage(image, 0, 0, null); dispose() } } else image
        return ImageIO.write(img, fmt, out)
    }
    fun extractAlpha(): Bitmap = copy(Config.ALPHA_8, true)
    fun prepareToDraw() {}
    val isMutable: Boolean get() = true

    companion object {
        @JvmStatic fun createBitmap(w: Int, h: Int, config: Config): Bitmap = Bitmap(BufferedImage(w.coerceAtLeast(1), h.coerceAtLeast(1), BufferedImage.TYPE_INT_ARGB), config)
        @JvmStatic fun createBitmap(src: Bitmap): Bitmap = src.copy(src.config, true)
        @JvmStatic fun createBitmap(src: Bitmap, x: Int, y: Int, w: Int, h: Int): Bitmap = Bitmap(deepCopy(src.image.getSubimage(x, y, w, h)), src.config)
        @JvmStatic fun createBitmap(src: Bitmap, x: Int, y: Int, w: Int, h: Int, m: Matrix?, filter: Boolean): Bitmap {
            val sub = createBitmap(src, x, y, w, h)
            if (m == null || m.isIdentity) return sub
            val sx = m.values[0]; val sy = m.values[4]
            return createScaledBitmap(sub, (w * sx).toInt().coerceAtLeast(1), (h * sy).toInt().coerceAtLeast(1), filter)
        }
        @JvmStatic fun createBitmap(colors: IntArray, w: Int, h: Int, config: Config): Bitmap =
            createBitmap(w, h, config).also { it.setPixels(colors, 0, w, 0, 0, w, h) }
        @JvmStatic fun createScaledBitmap(src: Bitmap, w: Int, h: Int, filter: Boolean): Bitmap {
            val out = BufferedImage(w.coerceAtLeast(1), h.coerceAtLeast(1), BufferedImage.TYPE_INT_ARGB)
            val g = out.createGraphics()
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, if (filter) RenderingHints.VALUE_INTERPOLATION_BILINEAR else RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR)
            g.drawImage(src.image, 0, 0, w, h, null); g.dispose()
            return Bitmap(out, src.config)
        }
        internal fun deepCopy(src: BufferedImage): BufferedImage {
            val out = BufferedImage(src.width, src.height, BufferedImage.TYPE_INT_ARGB)
            out.createGraphics().apply { drawImage(src, 0, 0, null); dispose() }
            return out
        }
        fun wrap(img: BufferedImage): Bitmap = Bitmap(if (img.type == BufferedImage.TYPE_INT_ARGB) img else deepCopy(img))
    }
}

object BitmapFactory {
    class Options {
        @JvmField var inJustDecodeBounds = false
        @JvmField var inSampleSize = 1
        @JvmField var outWidth = 0
        @JvmField var outHeight = 0
        @JvmField var inPreferredConfig: Bitmap.Config = Bitmap.Config.ARGB_8888
        @JvmField var inMutable = false
        @JvmField var outMimeType: String? = null
    }
    private fun decode(bytes: () -> java.io.InputStream?, opts: Options?): Bitmap? {
        val img = runCatching { bytes()?.use { ImageIO.read(it) } }.getOrNull() ?: return null
        if (opts != null) { opts.outWidth = img.width; opts.outHeight = img.height; opts.outMimeType = "image/*" }
        if (opts?.inJustDecodeBounds == true) return null
        val s = (opts?.inSampleSize ?: 1).coerceAtLeast(1)
        val bmp = Bitmap.wrap(img)
        return if (s > 1) Bitmap.createScaledBitmap(bmp, img.width / s, img.height / s, true) else bmp
    }
    @JvmStatic @JvmOverloads fun decodeByteArray(data: ByteArray, off: Int, len: Int, opts: Options? = null): Bitmap? = decode({ data.inputStream(off, len) }, opts)
    @JvmStatic @JvmOverloads fun decodeFile(path: String, opts: Options? = null): Bitmap? = decode({ java.io.File(path).takeIf { it.exists() }?.inputStream() }, opts)
    @JvmStatic @JvmOverloads fun decodeStream(input: java.io.InputStream?, outPadding: Rect? = null, opts: Options? = null): Bitmap? = decode({ input }, opts)
}

class Matrix {
    internal val values = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
    val isIdentity: Boolean get() = values.contentEquals(floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f))
    fun reset() { floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f).copyInto(values) }
    fun setScale(sx: Float, sy: Float) { reset(); values[0] = sx; values[4] = sy }
    fun setScale(sx: Float, sy: Float, px: Float, py: Float) { setScale(sx, sy); values[2] = px - sx * px; values[5] = py - sy * py }
    fun set(src: Matrix?) { if (src == null) reset() else src.values.copyInto(values) }
    fun getScaleX(): Float = values[0]
    fun getScaleY(): Float = values[4]
    fun postScale(sx: Float, sy: Float): Boolean { values[0] *= sx; values[1] *= sx; values[2] *= sx; values[3] *= sy; values[4] *= sy; values[5] *= sy; return true }
    fun preScale(sx: Float, sy: Float): Boolean { values[0] *= sx; values[3] *= sx; values[1] *= sy; values[4] *= sy; return true }
    fun postTranslate(dx: Float, dy: Float): Boolean { values[2] += dx; values[5] += dy; return true }
    fun setTranslate(dx: Float, dy: Float) { reset(); values[2] = dx; values[5] = dy }
    fun postRotate(deg: Float): Boolean = true
    fun postRotate(deg: Float, px: Float, py: Float): Boolean = true
    fun getValues(out: FloatArray) { values.copyInto(out) }
    fun setValues(v: FloatArray) { v.copyInto(values) }
    internal fun toAffine() = java.awt.geom.AffineTransform(values[0], values[3], values[1], values[4], values[2], values[5])
}

class Rect @JvmOverloads constructor(@JvmField var left: Int = 0, @JvmField var top: Int = 0, @JvmField var right: Int = 0, @JvmField var bottom: Int = 0) {
    fun width() = right - left
    fun height() = bottom - top
    fun set(l: Int, t: Int, r: Int, b: Int) { left = l; top = t; right = r; bottom = b }
    fun centerX() = (left + right) / 2
    fun centerY() = (top + bottom) / 2
    fun isEmpty() = left >= right || top >= bottom
}
class RectF @JvmOverloads constructor(@JvmField var left: Float = 0f, @JvmField var top: Float = 0f, @JvmField var right: Float = 0f, @JvmField var bottom: Float = 0f) {
    fun width() = right - left
    fun height() = bottom - top
}

enum class PorterDuffMode { CLEAR, SRC, DST, SRC_OVER, DST_OVER, SRC_IN, DST_IN, SRC_OUT, DST_OUT, SRC_ATOP, DST_ATOP, XOR, MULTIPLY, SCREEN }
object PorterDuff { enum class Mode { CLEAR, SRC, DST, SRC_OVER, DST_OVER, SRC_IN, DST_IN, SRC_OUT, DST_OUT, SRC_ATOP, DST_ATOP, XOR, MULTIPLY, SCREEN, ADD, OVERLAY, DARKEN, LIGHTEN } }
open class Xfermode
class PorterDuffXfermode(val mode: PorterDuff.Mode) : Xfermode()

class Paint @JvmOverloads constructor(flags: Int = 0) {
    var isAntiAlias: Boolean = flags and ANTI_ALIAS_FLAG != 0
    var isFilterBitmap: Boolean = flags and FILTER_BITMAP_FLAG != 0
    var isDither: Boolean = false
    var color: Int = 0xFF000000.toInt()
    var alpha: Int
        get() = color ushr 24
        set(v) { color = (color and 0x00FFFFFF) or (v.coerceIn(0, 255) shl 24) }
    var xfermode: Xfermode? = null
    var style: Style = Style.FILL
    var strokeWidth: Float = 0f
    enum class Style { FILL, STROKE, FILL_AND_STROKE }
    companion object { const val ANTI_ALIAS_FLAG = 1; const val FILTER_BITMAP_FLAG = 2; const val DITHER_FLAG = 4 }
}

class Canvas(private val bitmap: Bitmap) {
    private fun g(paint: Paint?): java.awt.Graphics2D {
        val g = bitmap.image.createGraphics()
        if (paint?.isAntiAlias == true) g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        if (paint?.isFilterBitmap == true) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        when ((paint?.xfermode as? PorterDuffXfermode)?.mode) {
            PorterDuff.Mode.SRC_IN -> g.composite = java.awt.AlphaComposite.SrcIn
            PorterDuff.Mode.DST_IN -> g.composite = java.awt.AlphaComposite.DstIn
            PorterDuff.Mode.CLEAR -> g.composite = java.awt.AlphaComposite.Clear
            PorterDuff.Mode.SRC -> g.composite = java.awt.AlphaComposite.Src
            PorterDuff.Mode.DST_OUT -> g.composite = java.awt.AlphaComposite.DstOut
            else -> {}
        }
        paint?.let { g.color = java.awt.Color(it.color, true) }
        return g
    }
    val width: Int get() = bitmap.width
    val height: Int get() = bitmap.height
    fun drawCircle(cx: Float, cy: Float, r: Float, paint: Paint) {
        val g = g(paint); g.fill(java.awt.geom.Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2)); g.dispose()
    }
    fun drawRect(l: Float, t: Float, r: Float, b: Float, paint: Paint) { val g = g(paint); g.fill(java.awt.geom.Rectangle2D.Float(l, t, r - l, b - t)); g.dispose() }
    fun drawColor(c: Int) { val g = g(null); g.color = java.awt.Color(c, true); g.fillRect(0, 0, width, height); g.dispose() }
    fun drawColor(c: Int, mode: PorterDuff.Mode) { if (mode == PorterDuff.Mode.CLEAR) bitmap.eraseColor(0) else drawColor(c) }
    fun drawBitmap(b: Bitmap, left: Float, top: Float, paint: Paint?) { val g = g(paint); g.drawImage(b.image, left.toInt(), top.toInt(), null); g.dispose() }
    fun drawBitmap(b: Bitmap, src: Rect?, dst: Rect, paint: Paint?) {
        val g = g(paint); val s = src ?: Rect(0, 0, b.width, b.height)
        g.drawImage(b.image, dst.left, dst.top, dst.right, dst.bottom, s.left, s.top, s.right, s.bottom, null); g.dispose()
    }
    fun drawBitmap(b: Bitmap, src: Rect?, dst: RectF, paint: Paint?) = drawBitmap(b, src, Rect(dst.left.toInt(), dst.top.toInt(), dst.right.toInt(), dst.bottom.toInt()), paint)
    fun drawBitmap(b: Bitmap, m: Matrix, paint: Paint?) { val g = g(paint); g.drawImage(b.image, m.toAffine(), null); g.dispose() }
    fun scale(sx: Float, sy: Float) {}
    fun translate(dx: Float, dy: Float) {}
    fun save(): Int = 1
    fun restore() {}
}

object Color {
    const val BLACK = 0xFF000000.toInt(); const val WHITE = 0xFFFFFFFF.toInt(); const val TRANSPARENT = 0
    const val RED = 0xFFFF0000.toInt(); const val GREEN = 0xFF00FF00.toInt(); const val BLUE = 0xFF0000FF.toInt(); const val GRAY = 0xFF888888.toInt()
    @JvmStatic fun rgb(r: Int, g: Int, b: Int): Int = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    @JvmStatic fun argb(a: Int, r: Int, g: Int, b: Int): Int = (a shl 24) or (r shl 16) or (g shl 8) or b
    @JvmStatic fun red(c: Int) = (c shr 16) and 0xFF
    @JvmStatic fun green(c: Int) = (c shr 8) and 0xFF
    @JvmStatic fun blue(c: Int) = c and 0xFF
    @JvmStatic fun alpha(c: Int) = c ushr 24
    @JvmStatic fun parseColor(s: String): Int {
        val h = s.removePrefix("#")
        return when (h.length) { 6 -> (0xFF000000 or h.toLong(16)).toInt(); 8 -> h.toLong(16).toInt(); else -> throw IllegalArgumentException("Unknown color") }
    }
    @JvmStatic fun RGBToHSV(r: Int, g: Int, b: Int, hsv: FloatArray) {
        val out = java.awt.Color.RGBtoHSB(r, g, b, null)
        hsv[0] = out[0] * 360f; hsv[1] = out[1]; hsv[2] = out[2]
    }
    @JvmStatic fun colorToHSV(c: Int, hsv: FloatArray) = RGBToHSV(red(c), green(c), blue(c), hsv)
    @JvmStatic fun HSVToColor(hsv: FloatArray): Int = HSVToColor(255, hsv)
    @JvmStatic fun HSVToColor(alpha: Int, hsv: FloatArray): Int =
        (java.awt.Color.HSBtoRGB(hsv[0] / 360f, hsv[1], hsv[2]) and 0x00FFFFFF) or (alpha shl 24)
}
