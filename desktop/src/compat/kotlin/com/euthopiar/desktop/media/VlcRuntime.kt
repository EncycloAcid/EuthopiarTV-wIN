package com.euthopiar.desktop.media

import android.util.Log
import com.sun.jna.NativeLibrary
import uk.co.caprica.vlcj.binding.support.runtime.RuntimeUtil
import uk.co.caprica.vlcj.factory.MediaPlayerFactory
import uk.co.caprica.vlcj.factory.discovery.NativeDiscovery
import java.io.File

/**
 * Locates libVLC (bundled with the Windows installer under `<app>/vlc`, or a system VLC) and
 * owns the shared [MediaPlayerFactory].
 */
object VlcRuntime {
    private const val TAG = "VlcRuntime"

    @Volatile var passthrough: Boolean = false
    // vmem RV32 callback surfaces do not reliably support D3D11VA/DXVA2 readback across Windows GPUs;
    // multi-threaded FFmpeg/dav1d decoding (--avcodec-hw=none) is stable and fast on desktop CPUs.
    @Volatile var hardwareDecoding: Boolean = false

    private fun candidateDirs(): List<File> {
        val dirs = mutableListOf<File>()
        System.getProperty("euthopiar.vlc.dir")?.let { dirs += File(it) }
        System.getenv("EUTHOPIAR_VLC_DIR")?.let { dirs += File(it) }
        System.getProperty("compose.application.resources.dir")?.let { dirs += File(it, "vlc") }
        // Portable Euthopiar.exe relative paths (works regardless of shortcut working directory)
        runCatching { ProcessHandle.current().info().command().orElse(null) }.getOrNull()?.let { exe ->
            File(exe).parentFile?.let { root ->
                dirs += File(root, "app/resources/vlc")
                dirs += File(root, "app/vlc")
                dirs += File(root, "vlc")
            }
        }
        System.getProperty("user.dir")?.let { dirs += File(it, "vlc"); dirs += File(it, "app/resources/vlc"); dirs += File(it, "appResources/windows/vlc") }
        if (com.euthopiar.desktop.compat.DesktopPaths.isWindows) {
            System.getenv("ProgramFiles")?.let { dirs += File(it, "VideoLAN\\VLC") }
            System.getenv("ProgramFiles(x86)")?.let { dirs += File(it, "VideoLAN\\VLC") }
        }
        return dirs.distinctBy { runCatching { it.canonicalPath }.getOrDefault(it.absolutePath) }.filter { it.isDirectory }
    }

    val factory: MediaPlayerFactory? by lazy {
        try {
            val libName = RuntimeUtil.getLibVlcLibraryName()
            val bundled = candidateDirs().firstOrNull { d -> d.listFiles()?.any { it.name.startsWith("libvlc") } == true }
            if (bundled != null) {
                NativeLibrary.addSearchPath(libName, bundled.absolutePath)
                NativeLibrary.addSearchPath(RuntimeUtil.getLibVlcCoreLibraryName(), bundled.absolutePath)
                if (System.getProperty("jna.library.path") == null) System.setProperty("jna.library.path", bundled.absolutePath)
                // Load libvlccore first so libvlc's dependency resolves from the bundle, not PATH.
                runCatching { NativeLibrary.getInstance(RuntimeUtil.getLibVlcCoreLibraryName()) }
                Log.i(TAG, "Using libVLC from ${bundled.absolutePath}")
            } else {
                NativeDiscovery().discover()
            }
            val args = mutableListOf(
                "--quiet",
                "--no-video-title-show",
                "--no-osd",
                "--no-snapshot-preview",
                "--no-sub-autodetect-file",
                "--http-reconnect",
                "--intf=dummy",
                "--no-stats",
                "--avcodec-hw=" + if (hardwareDecoding) "any" else "none",
                "--avcodec-threads=0",
                "--avcodec-fast",
                "--swscale-mode=1",
                "--drop-late-frames",
                "--skip-frames",
                "--audio-time-stretch",
            )
            if (passthrough) args += "--spdif"
            MediaPlayerFactory(args)
        } catch (t: Throwable) {
            Log.e(TAG, "libVLC is not available: ${t.message}", t)
            null
        }
    }

    val available: Boolean get() = factory != null
}
