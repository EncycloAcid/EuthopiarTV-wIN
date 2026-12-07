package androidx.compose.ui.viewinterop

import android.content.Context
import android.view.View
import android.view.VideoSinkView
import android.view.ViewGroup
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.media3.ui.AspectRatioFrameLayout
import com.euthopiar.desktop.media.VlcExoPlayer

val NoOpUpdate: View.() -> Unit = {}

private fun findSink(v: View): VideoSinkView? {
    if (v is VideoSinkView) return v
    if (v is ViewGroup) for (i in 0 until v.childCount) findSink(v.getChildAt(i))?.let { return it }
    return null
}

/**
 * Desktop AndroidView: hosts the compat View tree. Views that display video (PlayerView,
 * TextureView, SurfaceView) are rendered by drawing the attached player's frames, honouring the
 * PlayerView resize mode or the TextureView transform, as on Android.
 */
@Composable
fun <T : View> AndroidView(
    factory: (Context) -> T,
    modifier: Modifier = Modifier,
    onReset: ((T) -> Unit)? = null,
    onRelease: (T) -> Unit = NoOpUpdate,
    update: (T) -> Unit = NoOpUpdate,
) {
    val context = LocalContext.current
    val view = remember { factory(context) }
    var invalidations by remember { mutableIntStateOf(0) }
    DisposableEffect(view) {
        val listener = Runnable { invalidations++ }
        view.addInvalidationListener(listener)
        onDispose {
            view.removeInvalidationListener(listener)
            onRelease(view)
        }
    }
    SideEffect { update(view) }

    @Suppress("UNUSED_EXPRESSION") invalidations
    val sink = findSink(view)
    val bg = view.backgroundColorInt
    Box(
        modifier
            .onSizeChanged { view.layout(0, 0, it.width, it.height) }
            .drawBehind { if (bg != 0) drawRect(Color(bg)) }
    ) {
        val player = sink?.attachedPlayer as? VlcExoPlayer
        if (sink != null && player != null && (sink as View).visibility == View.VISIBLE) {
            val isTextureOrSurface = sink is android.view.TextureView || sink is android.view.SurfaceView
            val resizeMode = sink.resizeMode
            val sx = sink.videoScaleX
            val sy = sink.videoScaleY
            Canvas(Modifier.fillMaxSize()) {
                // Read frame and active video ColorFilter inside draw scope so 30-60fps video
                // and live brightness/filter adjustments never trigger recomposition.
                val img = player.frame.value ?: return@Canvas
                val activeColorFilter = com.euthopiar.ui.player.VideoPictureBridge.activeColorFilter.value
                val videoSize = player.videoSize
                val cw = size.width
                val ch = size.height
                if (cw <= 0f || ch <= 0f) return@Canvas
                val srcSize = IntSize(img.width, img.height)
                if (isTextureOrSurface) {
                    // TextureView stretches to the view; the app's transform restores the aspect ratio.
                    scale(sx, sy, pivot = Offset(cw / 2f, ch / 2f)) {
                        drawImage(
                            img, IntOffset.Zero, srcSize, IntOffset.Zero, IntSize(cw.toInt(), ch.toInt()),
                            filterQuality = FilterQuality.Low,
                            colorFilter = activeColorFilter,
                        )
                    }
                    return@Canvas
                }
                val videoAspect = if (videoSize.width > 0 && videoSize.height > 0) {
                    videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                } else img.width.toFloat() / img.height
                val viewAspect = cw / ch
                val (dw, dh) = when (resizeMode) {
                    AspectRatioFrameLayout.RESIZE_MODE_FILL -> cw to ch
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM ->
                        if (viewAspect > videoAspect) cw to cw / videoAspect else ch * videoAspect to ch
                    AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH -> cw to cw / videoAspect
                    AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT -> ch * videoAspect to ch
                    else -> if (viewAspect > videoAspect) ch * videoAspect to ch else cw to cw / videoAspect
                }
                val left = (cw - dw) / 2f
                val top = (ch - dh) / 2f
                drawImage(
                    img, IntOffset.Zero, srcSize,
                    IntOffset(left.toInt(), top.toInt()), IntSize(dw.toInt(), dh.toInt()),
                    filterQuality = FilterQuality.Low,
                    colorFilter = activeColorFilter,
                )
            }
        }
    }
}
