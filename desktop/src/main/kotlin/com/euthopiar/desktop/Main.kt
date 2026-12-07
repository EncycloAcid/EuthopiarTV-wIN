package com.euthopiar.desktop

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.euthopiar.EuthopiarApp
import com.euthopiar.MainActivity
import com.euthopiar.desktop.compat.BackDispatcher
import com.euthopiar.desktop.compat.DesktopPlatform
import com.euthopiar.desktop.compat.RootViewModelStoreOwner
import com.euthopiar.desktop.compat.input.KeyRepeatTracker
import kotlinx.coroutines.delay
import java.awt.AWTEvent
import java.awt.Toolkit
import java.awt.event.MouseEvent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener
import javax.swing.SwingUtilities

fun main(args: Array<String>) {
    // Only one window: later launches (e.g. an euthopiar:// sign-in callback) are forwarded.
    val deepLink = args.firstOrNull { it.contains("://") }
    if (!SingleInstance.acquire(deepLink)) return

    DesktopShell.registerUrlProtocol()

    val app = EuthopiarApp()
    DesktopPlatform.install(app)
    if (deepLink != null) DesktopPlatform.launchIntent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink))
    app.onCreate()
    // Pre-warm libVLC off the Swing EDT so the first trailer/movie playback never stalls the UI thread.
    Thread({ runCatching { com.euthopiar.desktop.media.VlcRuntime.factory } }, "vlc-prewarm").apply { isDaemon = true }.start()
    // On JVM, Coil does not auto-discover Application.SingletonImageLoader.Factory; register it explicitly.
    coil3.SingletonImageLoader.setSafe(app)

    val activity = MainActivity()
    DesktopPlatform.activity = activity
    SingleInstance.onForward = { link ->
        SwingUtilities.invokeLater {
            DesktopShell.bringToFront()
            if (link.isNotBlank()) activity.onNewIntent(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
        }
    }
    activity.onCreate()

    application(exitProcessOnExit = true) {
        val windowState = rememberWindowState(
            size = DpSize(1440.dp, 860.dp),
            position = WindowPosition(Alignment.Center),
        )
        var toast by remember { mutableStateOf<String?>(null) }
        var toastSerial by remember { mutableStateOf(0) }
        var preFullscreenPlacement by remember { mutableStateOf(WindowPlacement.Floating) }
        var preFullscreenBounds by remember { mutableStateOf<java.awt.Rectangle?>(null) }
        var hostWindow by remember { mutableStateOf<java.awt.Frame?>(null) }

        var isFullscreen by remember { mutableStateOf(false) }

        // Borderless Fullscreen: sizes the undecorated window to exact monitor bounds instead of
        // AWT exclusive D3D fullscreen (which flickers / breaks Skiko swapchains on Windows).
        fun setFullscreen(on: Boolean) {
            if (on == isFullscreen) return
            val w = hostWindow
            if (on) {
                preFullscreenPlacement = windowState.placement.takeIf { it != WindowPlacement.Fullscreen } ?: WindowPlacement.Floating
                if (w != null) {
                    preFullscreenBounds = java.awt.Rectangle(w.bounds)
                    val screenBounds = w.graphicsConfiguration?.bounds
                    if (windowState.placement != WindowPlacement.Floating) {
                        windowState.placement = WindowPlacement.Floating
                    }
                    DesktopWindowChrome.applyWindowsCornerPreference(w, rounded = false)
                    if (screenBounds != null) {
                        SwingUtilities.invokeLater { w.bounds = screenBounds }
                    }
                } else {
                    windowState.placement = WindowPlacement.Fullscreen
                }
            } else {
                if (w != null) {
                    if (preFullscreenPlacement == WindowPlacement.Maximized) {
                        DesktopWindowChrome.updateMaximizedBounds(w)
                        windowState.placement = WindowPlacement.Maximized
                    } else {
                        windowState.placement = WindowPlacement.Floating
                        val restore = preFullscreenBounds
                        if (restore != null) {
                            SwingUtilities.invokeLater { w.bounds = restore }
                        }
                        DesktopWindowChrome.applyWindowsCornerPreference(w, rounded = true)
                    }
                } else {
                    windowState.placement = preFullscreenPlacement
                }
            }
            isFullscreen = on
            com.euthopiar.ui.navigation.NavChrome.isWindowFullscreen = on
        }

        fun requestClose() {
            activity.onPause(); activity.onStop(); activity.onDestroy()
            DesktopPlatform.lifecycleOwner.moveTo(Lifecycle.State.DESTROYED)
            exitApplication()
        }

        CompositionLocalProvider(
            androidx.compose.ui.window.LocalWindowExceptionHandlerFactory provides CrashHandler.factory,
        ) {
        Window(
            onCloseRequest = ::requestClose,
            state = windowState,
            title = "Euthopiar",
            icon = painterResource("euthopiar.png"),
            undecorated = true,
            resizable = true,
            onPreviewKeyEvent = { e ->
                when {
                    e.type == KeyEventType.KeyDown && (e.key == Key.F11 ||
                        (e.key == Key.Enter && e.isAltPressedCompat())) -> {
                        setFullscreen(!isFullscreen); true
                    }
                    else -> false
                }
            },
            onKeyEvent = { e ->
                // Keys nothing in the UI consumed: Esc / Backspace act as the remote's Back button.
                if (e.type == KeyEventType.KeyUp && (e.key == Key.Escape || e.key == Key.Backspace)) {
                    if (DesktopPlatform.isPictureInPicture) { DesktopShell.exitPictureInPicture(); true }
                    else if (isFullscreen && e.key == Key.Escape) { setFullscreen(false); true }
                    else BackDispatcher.dispatch()
                } else false
            },
        ) {
            val awtWindow = window
            LaunchedEffect(Unit) {
                hostWindow = awtWindow
                awtWindow.minimumSize = java.awt.Dimension(DesktopWindowChrome.MIN_WINDOW_WIDTH, DesktopWindowChrome.MIN_WINDOW_HEIGHT)
                DesktopWindowChrome.updateMaximizedBounds(awtWindow)
                DesktopWindowChrome.applyWindowsCornerPreference(awtWindow, rounded = true)
                DesktopShell.install(awtWindow, windowState, ::setFullscreen)
                com.euthopiar.ui.navigation.NavChrome.onToggleWindowFullscreen = {
                    SwingUtilities.invokeLater { setFullscreen(!isFullscreen) }
                }
                DesktopPlatform.onToast = { msg -> SwingUtilities.invokeLater { toast = msg; toastSerial++ } }
                DesktopPlatform.onRequestExit = {
                    SwingUtilities.invokeLater { requestClose() }
                }
                awtWindow.addWindowFocusListener(object : WindowFocusListener {
                    override fun windowGainedFocus(e: WindowEvent?) { DesktopPlatform.windowFocused = true }
                    override fun windowLostFocus(e: WindowEvent?) { DesktopPlatform.windowFocused = false; KeyRepeatTracker.reset() }
                })
                awtWindow.addWindowListener(object : WindowAdapter() {
                    override fun windowIconified(e: WindowEvent?) {
                        activity.onPause(); activity.onStop()
                        DesktopPlatform.lifecycleOwner.moveTo(Lifecycle.State.CREATED)
                    }
                    override fun windowDeiconified(e: WindowEvent?) {
                        DesktopPlatform.lifecycleOwner.moveTo(Lifecycle.State.RESUMED)
                        activity.onResume()
                    }
                })
                // Mouse "back" side button → Back
                Toolkit.getDefaultToolkit().addAWTEventListener({ ev ->
                    val me = ev as? MouseEvent ?: return@addAWTEventListener
                    if (me.id == MouseEvent.MOUSE_RELEASED && me.button == 4) SwingUtilities.invokeLater { BackDispatcher.dispatch() }
                }, AWTEvent.MOUSE_EVENT_MASK)
                activity.onResume()
            }
            LaunchedEffect(windowState.placement, isFullscreen) {
                DesktopWindowChrome.updateMaximizedBounds(awtWindow)
                DesktopWindowChrome.applyWindowsCornerPreference(
                    awtWindow,
                    rounded = windowState.placement == WindowPlacement.Floating && !isFullscreen
                )
            }
            LaunchedEffect(toastSerial) {
                if (toast != null) { delay(2_800); toast = null }
            }

            CompositionLocalProvider(
                LocalContext provides activity,
                LocalView provides DesktopPlatform.rootView,
                LocalLifecycleOwner provides DesktopPlatform.lifecycleOwner,
                LocalViewModelStoreOwner provides RootViewModelStoreOwner,
                // Haze 1.5 (the Compose 1.7 line) needs a backdrop colour for scaled blur input
                dev.chrisbanes.haze.LocalHazeStyle provides dev.chrisbanes.haze.HazeStyle(backgroundColor = Color(0xFF0B0B0F), tints = emptyList()),
            ) {
                Box(Modifier.fillMaxSize()) {
                    activity.Content()
                    DesktopWindowChromeOverlay(
                        awtWindow = awtWindow,
                        windowState = windowState,
                        isFullscreen = isFullscreen,
                        onMinimize = { windowState.isMinimized = true },
                        onToggleMaximize = {
                            DesktopWindowChrome.updateMaximizedBounds(awtWindow)
                            windowState.placement = if (windowState.placement == WindowPlacement.Maximized) {
                                WindowPlacement.Floating
                            } else {
                                WindowPlacement.Maximized
                            }
                        },
                        onClose = ::requestClose,
                    )
                    AnimatedVisibility(
                        visible = toast != null,
                        enter = fadeIn(), exit = fadeOut(),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 56.dp),
                    ) {
                        Box(
                            Modifier.widthIn(max = 640.dp)
                                .background(Color(0xE6202024), RoundedCornerShape(8.dp))
                                .padding(horizontal = 22.dp, vertical = 12.dp)
                        ) {
                            Text(toast.orEmpty(), color = Color.White, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
        }
    }
}

private fun androidx.compose.ui.input.key.KeyEvent.isAltPressedCompat(): Boolean =
    (nativeKeyEvent as? java.awt.event.KeyEvent)?.isAltDown == true
