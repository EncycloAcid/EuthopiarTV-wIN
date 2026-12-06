package android.util

class DisplayMetrics {
    @JvmField var widthPixels: Int = 1920
    @JvmField var heightPixels: Int = 1080
    @JvmField var density: Float = 1f
    @JvmField var densityDpi: Int = 160
    @JvmField var scaledDensity: Float = 1f
    @JvmField var xdpi: Float = 96f
    @JvmField var ydpi: Float = 96f
    companion object { @Volatile var current = DisplayMetrics() }
}
