package com.euthopiar.desktop

import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import com.euthopiar.desktop.compat.DesktopPaths
import com.euthopiar.desktop.compat.DesktopPlatform
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.event.KeyEvent as AwtKeyEvent
import javax.swing.SwingUtilities

/**
 * Windows shell integration for the main window: fullscreen, minimise, picture-in-picture,
 * keep-awake during playback, tray notifications, key injection and the `euthopiar://` protocol.
 */
object DesktopShell {
    private var window: ComposeWindow? = null
    private var state: WindowState? = null
    private var pipRestore: Triple<WindowPlacement, WindowPosition, DpSize>? = null
    private var trayIcon: TrayIcon? = null

    fun install(w: ComposeWindow, s: WindowState, setFullscreen: (Boolean) -> Unit) {
        window = w; state = s
        DesktopPlatform.onFullscreen = { on -> SwingUtilities.invokeLater { setFullscreen(on) } }
        DesktopPlatform.onMinimize = { SwingUtilities.invokeLater { s.isMinimized = true } }
        DesktopPlatform.onKeepScreenOn = { on -> SwingUtilities.invokeLater { keepAwake(on) } }
        DesktopPlatform.onEnterPictureInPicture = { SwingUtilities.invokeLater { enterPictureInPicture() } }
        DesktopPlatform.onNotification = { _, n -> if (!n.ongoing && n.title != null) notify(n.title.orEmpty(), n.text.orEmpty()) }
        DesktopPlatform.onDispatchKey = { e -> inject(e); true }
    }

    fun bringToFront() {
        val w = window ?: return
        state?.isMinimized = false
        w.toFront(); w.requestFocus()
    }

    // ---- Picture-in-picture: a small always-on-top window in the bottom-right corner ----------
    private fun enterPictureInPicture() {
        val s = state ?: return
        val w = window ?: return
        if (DesktopPlatform.isPictureInPicture) return
        pipRestore = Triple(s.placement, s.position, s.size)
        s.placement = WindowPlacement.Floating
        val screen = w.graphicsConfiguration.bounds
        val size = DpSize(480.dp, 270.dp)
        s.size = size
        s.position = WindowPosition((screen.x + screen.width - 500).dp, (screen.y + screen.height - 330).dp)
        w.isAlwaysOnTop = true
        DesktopPlatform.isPictureInPicture = true
    }

    fun exitPictureInPicture() {
        val s = state ?: return
        val (placement, pos, size) = pipRestore ?: return
        window?.isAlwaysOnTop = false
        s.size = size; s.position = pos; s.placement = placement
        DesktopPlatform.isPictureInPicture = false
        pipRestore = null
    }

    // ---- Keep the display awake (Android FLAG_KEEP_SCREEN_ON) ----------------------------------
    private const val ES_CONTINUOUS = 0x80000000.toInt()
    private const val ES_SYSTEM_REQUIRED = 0x00000001
    private const val ES_DISPLAY_REQUIRED = 0x00000002

    private fun keepAwake(on: Boolean) {
        if (!DesktopPaths.isWindows) return
        runCatching {
            val flags = if (on) ES_CONTINUOUS or ES_SYSTEM_REQUIRED or ES_DISPLAY_REQUIRED else ES_CONTINUOUS
            com.sun.jna.platform.win32.Kernel32.INSTANCE.SetThreadExecutionState(flags)
        }
    }

    // ---- Notifications (download finished, etc.) -----------------------------------------------
    private fun notify(title: String, text: String) {
        if (!SystemTray.isSupported()) { DesktopPlatform.toast(listOf(title, text).filter { it.isNotBlank() }.joinToString(" - ")); return }
        runCatching {
            val icon = trayIcon ?: run {
                val img = java.awt.Toolkit.getDefaultToolkit().getImage(DesktopShell::class.java.getResource("/euthopiar.png"))
                TrayIcon(img, "Lumi").apply {
                    isImageAutoSize = true
                    addActionListener { bringToFront() }
                    SystemTray.getSystemTray().add(this)
                }.also { trayIcon = it }
            }
            icon.displayMessage(title, text, TrayIcon.MessageType.NONE)
        }
    }

    // ---- Remote-control key injection (phone companion app) ------------------------------------
    private fun inject(e: android.view.KeyEvent) {
        val w = window ?: return
        val vk = android.view.KeyEvent.toAwt(e.keyCode)
        if (vk == AwtKeyEvent.VK_UNDEFINED) return
        SwingUtilities.invokeLater {
            val target = w.mostRecentFocusOwner ?: w.contentPane
            val id = if (e.action == android.view.KeyEvent.ACTION_UP) AwtKeyEvent.KEY_RELEASED else AwtKeyEvent.KEY_PRESSED
            target.dispatchEvent(AwtKeyEvent(target, id, System.currentTimeMillis(), 0, vk, AwtKeyEvent.CHAR_UNDEFINED))
        }
    }

    // ---- euthopiar:// URL protocol (Trakt / Simkl sign-in callbacks) ---------------------------
    /**
     * Registers `euthopiar://` for the current user so browser sign-in redirects reopen the app.
     * Only done for the installed app (a packaged Lumi.exe or legacy Euthopiar.exe), never when run from Gradle.
     */
    fun registerUrlProtocol() {
        if (!DesktopPaths.isWindows) return
        val exe = ProcessHandle.current().info().command().orElse(null) ?: return
        val isPackagedExe = exe.endsWith("Lumi.exe", ignoreCase = true) ||
            exe.endsWith("Euthopiar.exe", ignoreCase = true)
        if (!isPackagedExe) return
        Thread {
            runCatching {
                val base = "HKCU\\Software\\Classes\\euthopiar"
                fun reg(vararg a: String) = ProcessBuilder(listOf("reg", "add") + a.toList() + "/f").redirectErrorStream(true).start().waitFor()
                reg(base, "/ve", "/d", "URL:Lumi")
                reg(base, "/v", "URL Protocol", "/d", "")
                reg("$base\\DefaultIcon", "/ve", "/d", "\"$exe\",0")
                reg("$base\\shell\\open\\command", "/ve", "/d", "\"$exe\" \"%1\"")
            }
        }.apply { isDaemon = true }.start()
    }
}
