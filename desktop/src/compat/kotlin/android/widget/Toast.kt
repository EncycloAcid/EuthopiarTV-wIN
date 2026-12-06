package android.widget

import android.content.Context

class Toast private constructor(private val text: CharSequence) {
    fun show() { com.euthopiar.desktop.compat.DesktopPlatform.toast(text.toString()) }
    fun cancel() {}
    companion object {
        const val LENGTH_SHORT = 0
        const val LENGTH_LONG = 1
        @JvmStatic fun makeText(context: Context?, text: CharSequence?, duration: Int) = Toast(text ?: "")
        @JvmStatic fun makeText(context: Context?, resId: Int, duration: Int) = Toast(context?.getString(resId) ?: "")
    }
}


