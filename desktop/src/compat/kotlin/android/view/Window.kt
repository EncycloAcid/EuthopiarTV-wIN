package android.view

/** Window flags are no-ops on desktop except keep-screen-on (handled by the player) and fullscreen. */
class Window {
    var attributes: WindowManager.LayoutParams = WindowManager.LayoutParams()
    fun addFlags(flags: Int) { if (flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0) com.euthopiar.desktop.compat.DesktopPlatform.keepScreenOn(true) }
    fun clearFlags(flags: Int) { if (flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0) com.euthopiar.desktop.compat.DesktopPlatform.keepScreenOn(false) }
    fun setFlags(flags: Int, mask: Int) = addFlags(flags)
    val decorView: View = View()
    var statusBarColor: Int = 0
    var navigationBarColor: Int = 0
    fun setBackgroundDrawable(d: Any?) {}
    fun setSoftInputMode(m: Int) {}
    fun setDimAmount(a: Float) {}
    fun setLayout(w: Int, h: Int) {}
    fun setWindowAnimations(r: Int) {}
    companion object { val main = Window() }
}

object WindowManager {
    class LayoutParams {
        @JvmField var screenBrightness: Float = -1f
        @JvmField var preferredDisplayModeId: Int = 0
        @JvmField var layoutInDisplayCutoutMode: Int = 0
        @JvmField var flags: Int = 0
        @JvmField var blurBehindRadius: Int = 0
        @JvmField var dimAmount: Float = 0f
        companion object {
            const val FLAG_KEEP_SCREEN_ON = 0x00000080
            const val FLAG_BLUR_BEHIND = 0x00000004
            const val FLAG_DIM_BEHIND = 0x00000002
            const val FLAG_FULLSCREEN = 0x00000400
            const val FLAG_SECURE = 0x00002000
            const val FLAG_LAYOUT_NO_LIMITS = 0x00000200
            const val BRIGHTNESS_OVERRIDE_NONE = -1f
            const val LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES = 1
            const val SOFT_INPUT_ADJUST_RESIZE = 16
        }
    }
}

