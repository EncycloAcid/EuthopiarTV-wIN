package android.os.storage

import java.io.File
import java.util.UUID

class StorageManager {
    fun getUuidForPath(f: File): UUID = UUID_DEFAULT
    fun getAllocatableBytes(uuid: UUID): Long = com.euthopiar.desktop.compat.DesktopPaths.root.usableSpace
    fun allocateBytes(uuid: UUID, bytes: Long) {}
    fun getCacheQuotaBytes(uuid: UUID): Long = 4L * 1024 * 1024 * 1024
    companion object { @JvmField val UUID_DEFAULT: UUID = UUID.fromString("41217664-9172-527a-b3d5-edabb50a7d69") }
}
