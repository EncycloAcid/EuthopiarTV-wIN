package android.os

import java.io.Closeable
import java.io.File

class ParcelFileDescriptor(val file: File) : Closeable {
    val statSize: Long get() = file.length()
    override fun close() {}
}
