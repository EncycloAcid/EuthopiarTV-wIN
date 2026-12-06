package androidx.compose.ui.text.font

import com.euthopiar.desktop.compat.GeneratedResourceTable

/** `Font(R.font.x, weight)` for the desktop build: loads the bundled TTF from the classpath. */
fun Font(resId: Int, weight: FontWeight = FontWeight.Normal, style: FontStyle = FontStyle.Normal): Font {
    val path = GeneratedResourceTable.entries[resId] ?: error("Unknown font id $resId")
    return androidx.compose.ui.text.platform.Font(resource = path, weight = weight, style = style)
}
