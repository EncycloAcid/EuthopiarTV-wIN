package com.euthopiar.desktop

import androidx.compose.ui.window.WindowExceptionHandler
import androidx.compose.ui.window.WindowExceptionHandlerFactory
import com.euthopiar.desktop.compat.DesktopPaths
import com.euthopiar.desktop.compat.DesktopPlatform
import java.io.File
import java.time.LocalDateTime

/**
 * Keeps the window alive when a UI callback throws: the error is written to
 * %LOCALAPPDATA%\Euthopiar\logs\ui-errors.log instead of Compose's default modal dialog.
 */
object CrashHandler {
    private val logFile: File get() = File(DesktopPaths.root, "logs").apply { mkdirs() }.resolve("ui-errors.log")
    @Volatile private var lastToastAt = 0L

    val factory = WindowExceptionHandlerFactory { _ ->
        WindowExceptionHandler { t -> handle(t) }
    }

    fun handle(t: Throwable) {
        runCatching {
            logFile.appendText("---- ${LocalDateTime.now()}\n${t.stackTraceToString()}\n")
        }
        System.err.println("UI error: $t")
        if (isKnownHarmless(t)) return
        val now = System.currentTimeMillis()
        if (now - lastToastAt > 10_000) {
            lastToastAt = now
            DesktopPlatform.toast("Something went wrong. Details were saved to the log.")
        }
    }

    /**
     * Compose 1.7's focusRestorer releases a pinned lazy item twice when focus is entered by a
     * mouse click (fixed upstream in Compose 1.8). The first release already succeeded, so the
     * second one is safe to ignore.
     */
    private fun isKnownHarmless(t: Throwable): Boolean =
        t is IllegalStateException && t.message == "Release should only be called once" &&
            t.stackTrace.any { it.className.contains("FocusRestorer") }
}
