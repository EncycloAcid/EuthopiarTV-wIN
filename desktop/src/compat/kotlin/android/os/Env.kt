package android.os

import java.io.File

object Environment {
    const val DIRECTORY_DOWNLOADS = "Download"
    const val DIRECTORY_MOVIES = "Movies"
    const val DIRECTORY_PICTURES = "Pictures"
    const val MEDIA_MOUNTED = "mounted"
    @JvmStatic fun getExternalStorageDirectory(): File = File(System.getProperty("user.home"))
    @JvmStatic fun getExternalStoragePublicDirectory(type: String): File = when (type) {
        DIRECTORY_MOVIES -> com.euthopiar.desktop.compat.DesktopPaths.downloads
        DIRECTORY_DOWNLOADS -> File(System.getProperty("user.home"), "Downloads")
        DIRECTORY_PICTURES -> File(System.getProperty("user.home"), "Pictures")
        else -> File(System.getProperty("user.home"), type)
    }.apply { mkdirs() }
    @JvmStatic fun getExternalStorageState(): String = MEDIA_MOUNTED
    @JvmStatic fun getDataDirectory(): File = com.euthopiar.desktop.compat.DesktopPaths.root
    @JvmStatic fun isExternalStorageRemovable(): Boolean = false
}

class StatFs(path: String) {
    private val f = File(path).let { var c: File? = it; while (c != null && !c.exists()) c = c.parentFile; c ?: File(".") }
    val availableBytes: Long get() = f.usableSpace
    val freeBytes: Long get() = f.freeSpace
    val totalBytes: Long get() = f.totalSpace
    val blockSizeLong: Long get() = 4096
    val availableBlocksLong: Long get() = availableBytes / 4096
    val blockCountLong: Long get() = totalBytes / 4096
    fun restat(path: String) {}
}
