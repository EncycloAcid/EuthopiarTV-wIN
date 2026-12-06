package androidx.core.view

import android.view.View
import android.view.Window
import com.euthopiar.desktop.compat.DesktopPlatform

/** System bars map onto the desktop window: hiding them makes the window fullscreen. */
object WindowCompat {
    @JvmStatic fun setDecorFitsSystemWindows(window: Window, fits: Boolean) {}
    @JvmStatic fun getInsetsController(window: Window, view: View): WindowInsetsControllerCompat = WindowInsetsControllerCompat()
}

class WindowInsetsCompat {
    object Type {
        @JvmStatic fun systemBars() = 7
        @JvmStatic fun statusBars() = 1
        @JvmStatic fun navigationBars() = 2
        @JvmStatic fun ime() = 8
    }
}

class WindowInsetsControllerCompat {
    var systemBarsBehavior: Int = 0
    var isAppearanceLightStatusBars: Boolean = false
    var isAppearanceLightNavigationBars: Boolean = false
    fun hide(types: Int) { if (types and 7 != 0) DesktopPlatform.setFullscreen(true) }
    fun show(types: Int) { if (types and 7 != 0) DesktopPlatform.setFullscreen(false) }
    companion object {
        const val BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE = 2
        const val BEHAVIOR_DEFAULT = 1
    }
}
