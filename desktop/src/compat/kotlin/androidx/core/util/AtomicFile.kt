package androidx.core.util

import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class AtomicFile(val baseFile: File) {
    private val newFile = File(baseFile.path + ".new")
    fun startWrite(): FileOutputStream { baseFile.parentFile?.mkdirs(); return FileOutputStream(newFile) }
    fun finishWrite(str: FileOutputStream?) {
        if (str == null) return
        runCatching { str.fd.sync() }
        str.close()
        Files.move(newFile.toPath(), baseFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }
    fun failWrite(str: FileOutputStream?) { runCatching { str?.close() }; newFile.delete() }
    fun readFully(): ByteArray = baseFile.readBytes()
    fun openRead() = baseFile.inputStream()
    fun delete() { baseFile.delete(); newFile.delete() }
    fun exists() = baseFile.exists()
}
