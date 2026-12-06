package androidx.compose.ui.res

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.platform.LocalDensity
import com.euthopiar.desktop.compat.GeneratedResourceTable
import org.xml.sax.InputSource

/** Android-style `R` resource lookups for the desktop build. */
@Composable
fun stringResource(id: Int): String = GeneratedResourceTable.entries[id]?.removePrefix("string:") ?: ""

@Composable
fun stringResource(id: Int, vararg formatArgs: Any): String = String.format(stringResource(id), *formatArgs)

@Composable
fun painterResource(id: Int): Painter {
    val path = GeneratedResourceTable.entries[id] ?: error("Unknown resource id $id")
    val density = LocalDensity.current
    return if (path.endsWith(".xml")) {
        val vector = remember(path, density) { vectorResourceFromPath(path, density) }
        rememberVectorPainter(vector)
    } else {
        remember(path) { BitmapPainter(loadBitmap(path)) }
    }
}

@Composable
fun vectorResource(id: Int): ImageVector {
    val density = LocalDensity.current
    val path = GeneratedResourceTable.entries[id] ?: error("Unknown resource id $id")
    return remember(path, density) { vectorResourceFromPath(path, density) }
}

@Composable
fun imageResource(id: Int): androidx.compose.ui.graphics.ImageBitmap {
    val path = GeneratedResourceTable.entries[id] ?: error("Unknown resource id $id")
    return remember(path) { loadBitmap(path) }
}

@Composable
fun colorResource(id: Int): androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified

internal fun vectorResourceFromPath(path: String, density: androidx.compose.ui.unit.Density): ImageVector {
    val stream = Thread.currentThread().contextClassLoader.getResourceAsStream(path) ?: error("Missing $path")
    return stream.use { loadXmlImageVector(InputSource(it), density) }
}

internal fun loadBitmap(path: String): androidx.compose.ui.graphics.ImageBitmap {
    val stream = Thread.currentThread().contextClassLoader.getResourceAsStream(path) ?: error("Missing $path")
    return stream.use { org.jetbrains.skia.Image.makeFromEncoded(it.readBytes()).toComposeImageBitmap() }
}
