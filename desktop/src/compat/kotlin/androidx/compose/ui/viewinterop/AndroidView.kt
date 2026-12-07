package androidx.compose.ui.viewinterop

import android.content.Context
import android.view.View
import android.view.VideoSinkView
import android.view.ViewGroup
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.media3.ui.AspectRatioFrameLayout
import com.euthopiar.desktop.media.VlcExoPlayer
import com.euthopiar.ui.player.AmbientGlowColors
import com.euthopiar.ui.player.VideoPictureBridge
import kotlin.math.max

val NoOpUpdate: View.() -> Unit = {}

private fun findSink(v: View): VideoSinkView? {
    if (v is VideoSinkView) return v
    if (v is ViewGroup) for (i in 0 until v.childCount) findSink(v.getChildAt(i))?.let { return it }
    return null
}

/**
 * Desktop AndroidView: hosts the compat View tree. Views that display video (PlayerView,
 * TextureView, SurfaceView) are rendered by drawing the attached player's frames, honouring the
 * PlayerView resize mode or the TextureView transform, plus real-time Ambient Cinema Glow.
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
            val useCinemaFrame = !isTextureOrSurface &&
                resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT &&
                VideoPictureBridge.ambientEnabled.value &&
                VideoPictureBridge.ambientCinemaFrame.value
            val cinemaInsetFrac by animateFloatAsState(
                targetValue = if (useCinemaFrame) 0.046f else 0f,
                animationSpec = tween(340, easing = FastOutSlowInEasing),
                label = "ambientCinemaInset"
            )
            val clipVideoPath = remember { Path() }

            Canvas(Modifier.fillMaxSize()) {
                // Read frame, ColorFilter, and Ambient Glow colors inside draw scope so 30-60fps
                // video and real-time Ambilight updates never trigger recomposition.
                val img = player.frame.value ?: return@Canvas
                val activeColorFilter = VideoPictureBridge.activeColorFilter.value
                val ambientOn = VideoPictureBridge.ambientEnabled.value
                val ambientIntensity = VideoPictureBridge.ambientIntensity.value
                val glow = if (ambientOn) VideoPictureBridge.ambientColors.value else AmbientGlowColors.NONE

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

                val insetX = cw * cinemaInsetFrac
                val insetY = ch * cinemaInsetFrac
                val availW = (cw - insetX * 2f).coerceAtLeast(1f)
                val availH = (ch - insetY * 2f).coerceAtLeast(1f)
                val availAspect = availW / availH

                val (dw, dh) = when (resizeMode) {
                    AspectRatioFrameLayout.RESIZE_MODE_FILL -> cw to ch
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> {
                        val viewAspect = cw / ch
                        if (viewAspect > videoAspect) cw to cw / videoAspect else ch * videoAspect to ch
                    }
                    AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH -> cw to cw / videoAspect
                    AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT -> ch * videoAspect to ch
                    else -> if (availAspect > videoAspect) availH * videoAspect to availH else availW to availW / videoAspect
                }
                val left = (cw - dw) / 2f
                val top = (ch - dh) / 2f

                // 1. Project 8-zone Ambient Cinema Glow behind the video frame.
                if (ambientOn && !glow.isEmpty && ambientIntensity > 0.01f) {
                    drawAmbientCinemaGlow(
                        glow = glow,
                        intensity = ambientIntensity,
                        videoLeft = left,
                        videoTop = top,
                        videoWidth = dw,
                        videoHeight = dh
                    )
                }

                // 2. Draw the live video frame (softly rounded floating cinema screen when Cinema Frame is active).
                val cornerRadiusPx = if (cinemaInsetFrac > 0.002f) 11.dp.toPx() * (cinemaInsetFrac / 0.046f).coerceIn(0f, 1f) else 0f
                if (cornerRadiusPx > 0.5f) {
                    // Subtle elevation shadow separating the floating cinema screen from the Ambilight halo.
                    val shadowPad = 5.dp.toPx()
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.55f),
                        topLeft = Offset(left - shadowPad, top - shadowPad + 3.dp.toPx()),
                        size = Size(dw + shadowPad * 2f, dh + shadowPad * 2f),
                        cornerRadius = CornerRadius(cornerRadiusPx + shadowPad, cornerRadiusPx + shadowPad)
                    )

                    clipVideoPath.reset()
                    clipVideoPath.addRoundRect(
                        RoundRect(
                            rect = Rect(left, top, left + dw, top + dh),
                            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                        )
                    )
                    clipPath(clipVideoPath) {
                        drawImage(
                            img, IntOffset.Zero, srcSize,
                            IntOffset(left.toInt(), top.toInt()), IntSize(dw.toInt(), dh.toInt()),
                            filterQuality = FilterQuality.Low,
                            colorFilter = activeColorFilter,
                        )
                    }
                    // Crisp hairline glass rim around the floating video frame.
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.11f),
                        topLeft = Offset(left, top),
                        size = Size(dw, dh),
                        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                        style = Stroke(width = 1.dp.toPx())
                    )
                } else {
                    drawImage(
                        img, IntOffset.Zero, srcSize,
                        IntOffset(left.toInt(), top.toInt()), IntSize(dw.toInt(), dh.toInt()),
                        filterQuality = FilterQuality.Low,
                        colorFilter = activeColorFilter,
                    )
                    // In edge-to-edge mode, softly kiss the outer viewport rim with subtle ambient light
                    // so 16:9 full-bleed movies still breathe with the scene's palette.
                    if (ambientOn && !glow.isEmpty && ambientIntensity > 0.01f) {
                        drawEdgeAmbientKiss(glow = glow, intensity = ambientIntensity)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawAmbientCinemaGlow(
    glow: AmbientGlowColors,
    intensity: Float,
    videoLeft: Float,
    videoTop: Float,
    videoWidth: Float,
    videoHeight: Float
) {
    val span = max(videoWidth, videoHeight).coerceAtLeast(200f)
    val cornerRadius = span * 0.48f
    val edgeRadius = span * 0.56f

    val right = videoLeft + videoWidth
    val bottom = videoTop + videoHeight
    val midX = videoLeft + videoWidth * 0.5f
    val midY = videoTop + videoHeight * 0.5f

    drawGlowCloud(glow.topLeft, Offset(videoLeft + videoWidth * 0.12f, videoTop + videoHeight * 0.08f), cornerRadius, intensity)
    drawGlowCloud(glow.topCenter, Offset(midX, videoTop + videoHeight * 0.04f), edgeRadius, intensity)
    drawGlowCloud(glow.topRight, Offset(right - videoWidth * 0.12f, videoTop + videoHeight * 0.08f), cornerRadius, intensity)
    drawGlowCloud(glow.rightCenter, Offset(right - videoWidth * 0.04f, midY), edgeRadius, intensity)
    drawGlowCloud(glow.bottomRight, Offset(right - videoWidth * 0.12f, bottom - videoHeight * 0.08f), cornerRadius, intensity)
    drawGlowCloud(glow.bottomCenter, Offset(midX, bottom - videoHeight * 0.04f), edgeRadius, intensity)
    drawGlowCloud(glow.bottomLeft, Offset(videoLeft + videoWidth * 0.12f, bottom - videoHeight * 0.08f), cornerRadius, intensity)
    drawGlowCloud(glow.leftCenter, Offset(videoLeft + videoWidth * 0.04f, midY), edgeRadius, intensity)
}

private fun DrawScope.drawGlowCloud(
    color: Color,
    center: Offset,
    radius: Float,
    intensity: Float
) {
    if (color.alpha <= 0.01f || (color.red + color.green + color.blue) < 0.03f) return
    val coreAlpha = (0.70f * intensity).coerceIn(0f, 0.88f)
    val midAlpha = (0.38f * intensity).coerceIn(0f, 0.62f)
    val outerAlpha = (0.13f * intensity).coerceIn(0f, 0.28f)
    drawRect(
        brush = Brush.radialGradient(
            0.00f to color.copy(alpha = coreAlpha),
            0.32f to color.copy(alpha = midAlpha),
            0.66f to color.copy(alpha = outerAlpha),
            1.00f to Color.Transparent,
            center = center,
            radius = radius
        )
    )
}

private fun DrawScope.drawEdgeAmbientKiss(
    glow: AmbientGlowColors,
    intensity: Float
) {
    val rimAlpha = (0.14f * intensity).coerceIn(0f, 0.18f)
    if (glow.topCenter.alpha > 0.01f) {
        drawRect(
            brush = Brush.verticalGradient(
                0f to glow.topCenter.copy(alpha = rimAlpha),
                0.14f to Color.Transparent
            )
        )
    }
    if (glow.bottomCenter.alpha > 0.01f) {
        drawRect(
            brush = Brush.verticalGradient(
                0.86f to Color.Transparent,
                1f to glow.bottomCenter.copy(alpha = rimAlpha)
            )
        )
    }
}
