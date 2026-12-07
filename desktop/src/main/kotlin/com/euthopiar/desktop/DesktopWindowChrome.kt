package com.euthopiar.desktop

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import com.euthopiar.desktop.compat.DesktopPaths
import com.euthopiar.ui.theme.LauncherStyle
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import java.awt.Cursor
import java.awt.Insets
import java.awt.MouseInfo
import java.awt.Rectangle
import java.awt.Toolkit
import java.awt.Window as AwtWindow

/**
 * Frameless Windows chrome helpers and overlay:
 *  - Invisible top drag strip (double-click to maximize/restore, drag-to-unmaximize)
 *  - Minimal floating top-right `−  □  ×` controls matching [LauncherStyle]
 *  - Smooth 8-edge resize handles when floating
 *  - Taskbar-respecting maximized bounds & Windows 11 native rounded corners via DWM
 */
object DesktopWindowChrome {

    const val MIN_WINDOW_WIDTH = 960
    const val MIN_WINDOW_HEIGHT = 600

    enum class ResizeEdge(val awtCursor: Int) {
        N(Cursor.N_RESIZE_CURSOR),
        S(Cursor.S_RESIZE_CURSOR),
        E(Cursor.E_RESIZE_CURSOR),
        W(Cursor.W_RESIZE_CURSOR),
        NE(Cursor.NE_RESIZE_CURSOR),
        NW(Cursor.NW_RESIZE_CURSOR),
        SE(Cursor.SE_RESIZE_CURSOR),
        SW(Cursor.SW_RESIZE_CURSOR),
    }

    /** Computes the usable work area of a monitor excluding the Windows taskbar / docked bars. */
    fun computeWorkArea(screenBounds: Rectangle, insets: Insets): Rectangle {
        val width = (screenBounds.width - insets.left - insets.right).coerceAtLeast(MIN_WINDOW_WIDTH)
        val height = (screenBounds.height - insets.top - insets.bottom).coerceAtLeast(MIN_WINDOW_HEIGHT)
        return Rectangle(
            screenBounds.x + insets.left,
            screenBounds.y + insets.top,
            width,
            height
        )
    }

    /** Updates [window]'s `maximizedBounds` so maximizing an undecorated window never covers the taskbar. */
    fun updateMaximizedBounds(window: java.awt.Frame) {
        runCatching {
            val gc = window.graphicsConfiguration ?: return
            val insets = Toolkit.getDefaultToolkit().getScreenInsets(gc)
            window.maximizedBounds = computeWorkArea(gc.bounds, insets)
        }
    }

    /** Pure resize-bounds computation for all 8 window edges, respecting minimum dimensions. */
    fun computeResizedBounds(
        start: Rectangle,
        dx: Int,
        dy: Int,
        edge: ResizeEdge,
        minWidth: Int = MIN_WINDOW_WIDTH,
        minHeight: Int = MIN_WINDOW_HEIGHT
    ): Rectangle {
        var x = start.x
        var y = start.y
        var w = start.width
        var h = start.height

        if (edge == ResizeEdge.E || edge == ResizeEdge.NE || edge == ResizeEdge.SE) {
            w = (start.width + dx).coerceAtLeast(minWidth)
        }
        if (edge == ResizeEdge.S || edge == ResizeEdge.SE || edge == ResizeEdge.SW) {
            h = (start.height + dy).coerceAtLeast(minHeight)
        }
        if (edge == ResizeEdge.W || edge == ResizeEdge.NW || edge == ResizeEdge.SW) {
            val maxDx = start.width - minWidth
            val clampedDx = dx.coerceAtMost(maxDx)
            x = start.x + clampedDx
            w = start.width - clampedDx
        }
        if (edge == ResizeEdge.N || edge == ResizeEdge.NE || edge == ResizeEdge.NW) {
            val maxDy = start.height - minHeight
            val clampedDy = dy.coerceAtMost(maxDy)
            y = start.y + clampedDy
            h = start.height - clampedDy
        }

        return Rectangle(x, y, w, h)
    }

    private interface DwmApi : StdCallLibrary {
        fun DwmSetWindowAttribute(
            hwnd: Pointer,
            dwAttribute: Int,
            pvAttribute: IntByReference,
            cbAttribute: Int
        ): Int

        companion object {
            val INSTANCE: DwmApi? by lazy {
                runCatching { Native.load("dwmapi", DwmApi::class.java) }.getOrNull()
            }
        }
    }

    private const val DWMWA_WINDOW_CORNER_PREFERENCE = 33
    private const val DWMWCP_DONOTROUND = 1
    private const val DWMWCP_ROUND = 2

    /** Requests native Windows 11 rounded corners & drop shadow for an undecorated window. */
    fun applyWindowsCornerPreference(window: AwtWindow, rounded: Boolean) {
        if (!DesktopPaths.isWindows) return
        runCatching {
            val hwnd = Native.getWindowPointer(window) ?: return
            val pref = IntByReference(if (rounded) DWMWCP_ROUND else DWMWCP_DONOTROUND)
            DwmApi.INSTANCE?.DwmSetWindowAttribute(hwnd, DWMWA_WINDOW_CORNER_PREFERENCE, pref, 4)
        }
    }
}

/**
 * Borderless desktop chrome overlay rendered over the frameless window:
 *  - Hidden automatically in fullscreen.
 *  - Provides an invisible top drag zone (leaving the left rail avatar & right controls untouched).
 *  - Renders subtle floating `−  □  ×` controls in the top-right corner matching [LauncherStyle].
 *  - Provides invisible 6dp edge & 10dp corner resize handles when floating.
 */
@Composable
fun BoxScope.DesktopWindowChromeOverlay(
    awtWindow: java.awt.Frame,
    windowState: WindowState,
    isFullscreen: Boolean,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
) {
    if (isFullscreen) return

    val isFloating = windowState.placement == WindowPlacement.Floating
    val isMaximized = windowState.placement == WindowPlacement.Maximized

    // Subtle 1dp hairline border when floating so the pure-black window separates cleanly on dark desktops.
    if (isFloating) {
        Box(
            Modifier
                .fillMaxSize()
                .border(1.dp, Color.White.copy(alpha = 0.10f))
        )
    }

    // Invisible top drag strip: starts past the 72dp left rail (so Profile avatar is never blocked)
    // and ends before the top-right window controls.
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .padding(start = 84.dp, end = 132.dp)
            .height(24.dp)
            .pointerInput(isMaximized) {
                detectTapGestures(
                    onDoubleTap = { onToggleMaximize() }
                )
            }
            .pointerInput(awtWindow, windowState) {
                var startMouseX = 0
                var startMouseY = 0
                var startWinX = 0
                var startWinY = 0
                detectDragGestures(
                    onDragStart = {
                        val pt = MouseInfo.getPointerInfo()?.location ?: return@detectDragGestures
                        if (windowState.placement == WindowPlacement.Maximized) {
                            val relX = (pt.x - awtWindow.x).toFloat() / awtWindow.width.coerceAtLeast(1)
                            windowState.placement = WindowPlacement.Floating
                            val targetW = awtWindow.width.coerceAtLeast(DesktopWindowChrome.MIN_WINDOW_WIDTH)
                            val newX = (pt.x - (targetW * relX).toInt())
                            val newY = (pt.y - 12).coerceAtLeast(0)
                            awtWindow.setLocation(newX, newY)
                        }
                        startMouseX = pt.x
                        startMouseY = pt.y
                        startWinX = awtWindow.x
                        startWinY = awtWindow.y
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val pt = MouseInfo.getPointerInfo()?.location ?: return@detectDragGestures
                        awtWindow.setLocation(
                            startWinX + (pt.x - startMouseX),
                            startWinY + (pt.y - startMouseY)
                        )
                    }
                )
            }
    )

    // 8-edge invisible resize handles (only active when floating; placed beneath window buttons)
    if (isFloating) {
        val edgeThickness = 5.dp
        val cornerSize = 10.dp

        ResizeHandle(awtWindow, DesktopWindowChrome.ResizeEdge.N,
            Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = cornerSize).height(edgeThickness))
        ResizeHandle(awtWindow, DesktopWindowChrome.ResizeEdge.S,
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = cornerSize).height(edgeThickness))
        ResizeHandle(awtWindow, DesktopWindowChrome.ResizeEdge.W,
            Modifier.align(Alignment.CenterStart).fillMaxHeight().padding(vertical = cornerSize).width(edgeThickness))
        ResizeHandle(awtWindow, DesktopWindowChrome.ResizeEdge.E,
            Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = cornerSize).width(edgeThickness))

        ResizeHandle(awtWindow, DesktopWindowChrome.ResizeEdge.NW, Modifier.align(Alignment.TopStart).size(cornerSize))
        ResizeHandle(awtWindow, DesktopWindowChrome.ResizeEdge.NE, Modifier.align(Alignment.TopEnd).size(cornerSize))
        ResizeHandle(awtWindow, DesktopWindowChrome.ResizeEdge.SW, Modifier.align(Alignment.BottomStart).size(cornerSize))
        ResizeHandle(awtWindow, DesktopWindowChrome.ResizeEdge.SE, Modifier.align(Alignment.BottomEnd).size(cornerSize))
    }

    // Floating top-right window controls (−  □  ×)
    val clusterInteraction = remember { MutableInteractionSource() }
    val clusterHovered by clusterInteraction.collectIsHoveredAsState()
    val clusterAlpha by animateFloatAsState(
        targetValue = if (clusterHovered) 1f else 0.62f,
        animationSpec = tween(140),
        label = "windowControlsAlpha"
    )
    val clusterShape = RoundedCornerShape(6.dp)
    Row(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(top = 8.dp, end = 8.dp)
            .alpha(clusterAlpha)
            .clip(clusterShape)
            .background(Color(0xCC0C0C0C))
            .border(1.dp, LauncherStyle.BorderSubtle, clusterShape)
            .hoverable(clusterInteraction),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WindowCaptionButton(
            hoverColor = LauncherStyle.SurfaceHover,
            onClick = onMinimize
        ) { color ->
            Canvas(Modifier.size(10.dp)) {
                val y = size.height * 0.55f
                drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.35f, cap = StrokeCap.Square)
            }
        }
        WindowCaptionButton(
            hoverColor = LauncherStyle.SurfaceHover,
            onClick = onToggleMaximize
        ) { color ->
            Canvas(Modifier.size(10.dp)) {
                if (isMaximized) {
                    // Restore icon: two overlapping thin squares
                    drawRect(
                        color = color,
                        topLeft = Offset(2.2f, 0.5f),
                        size = Size(size.width - 2.7f, size.height - 2.7f),
                        style = Stroke(width = 1.25f)
                    )
                    drawRect(
                        color = Color(0xFF0C0C0C),
                        topLeft = Offset(0.5f, 2.5f),
                        size = Size(size.width - 3f, size.height - 3f)
                    )
                    drawRect(
                        color = color,
                        topLeft = Offset(0.5f, 2.5f),
                        size = Size(size.width - 3f, size.height - 3f),
                        style = Stroke(width = 1.25f)
                    )
                } else {
                    drawRect(
                        color = color,
                        topLeft = Offset(0.75f, 0.75f),
                        size = Size(size.width - 1.5f, size.height - 1.5f),
                        style = Stroke(width = 1.3f)
                    )
                }
            }
        }
        WindowCaptionButton(
            hoverColor = Color(0xFFE81123),
            onClick = onClose
        ) { color ->
            Canvas(Modifier.size(10.dp)) {
                drawLine(color, Offset(0.5f, 0.5f), Offset(size.width - 0.5f, size.height - 0.5f), strokeWidth = 1.35f, cap = StrokeCap.Round)
                drawLine(color, Offset(size.width - 0.5f, 0.5f), Offset(0.5f, size.height - 0.5f), strokeWidth = 1.35f, cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun WindowCaptionButton(
    hoverColor: Color,
    onClick: () -> Unit,
    width: Dp = 36.dp,
    height: Dp = 26.dp,
    icon: @Composable (Color) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(if (hovered) hoverColor else Color.Transparent)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        icon(if (hovered) Color.White else Color.White.copy(alpha = 0.85f))
    }
}

@Composable
private fun ResizeHandle(
    awtWindow: java.awt.Frame,
    edge: DesktopWindowChrome.ResizeEdge,
    modifier: Modifier
) {
    val cursorIcon = remember(edge) { PointerIcon(Cursor.getPredefinedCursor(edge.awtCursor)) }
    Box(
        modifier = modifier
            .pointerHoverIcon(cursorIcon)
            .pointerInput(awtWindow, edge) {
                var startBounds = Rectangle()
                var startMouseX = 0
                var startMouseY = 0
                detectDragGestures(
                    onDragStart = {
                        val pt = MouseInfo.getPointerInfo()?.location ?: return@detectDragGestures
                        startBounds = Rectangle(awtWindow.bounds)
                        startMouseX = pt.x
                        startMouseY = pt.y
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val pt = MouseInfo.getPointerInfo()?.location ?: return@detectDragGestures
                        val next = DesktopWindowChrome.computeResizedBounds(
                            start = startBounds,
                            dx = pt.x - startMouseX,
                            dy = pt.y - startMouseY,
                            edge = edge
                        )
                        awtWindow.bounds = next
                    }
                )
            }
    )
}
