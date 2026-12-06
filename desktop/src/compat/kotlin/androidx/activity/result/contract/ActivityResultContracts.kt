package androidx.activity.result.contract

import android.net.Uri
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

abstract class ActivityResultContract<I, O> {
    /** Desktop implementation: runs the native dialog and reports the result on the UI thread. */
    abstract fun launchDesktop(input: I, onResult: (O) -> Unit)
}

object ActivityResultContracts {
    private fun pickFile(title: String, mimeTypes: List<String>, save: Boolean = false, suggested: String? = null): File? {
        val dialog = FileDialog(null as Frame?, title, if (save) FileDialog.SAVE else FileDialog.LOAD)
        suggested?.let { dialog.file = it }
        val exts = mimeTypes.flatMap { mime ->
            when {
                mime.startsWith("image/") -> listOf("png", "jpg", "jpeg", "webp", "gif", "bmp")
                mime.contains("json") -> listOf("json")
                mime.startsWith("video/") -> listOf("mp4", "mkv", "avi", "mov", "webm", "ts", "m4v")
                mime.contains("subrip") || mime.startsWith("text/") -> listOf("srt", "vtt", "ass", "ssa", "txt")
                else -> emptyList()
            }
        }
        if (exts.isNotEmpty() && !save) dialog.setFilenameFilter { _, name -> exts.any { name.endsWith(".$it", ignoreCase = true) } }
        if (exts.isNotEmpty() && !save) dialog.file = exts.joinToString(";") { "*.$it" }
        dialog.isVisible = true
        val dir = dialog.directory ?: return null
        val name = dialog.file ?: return null
        return File(dir, name)
    }
    private fun <T> async(block: () -> T, cb: (T) -> Unit) {
        Thread { val r = block(); javax.swing.SwingUtilities.invokeLater { cb(r) } }.apply { isDaemon = true }.start()
    }

    class GetContent : ActivityResultContract<String, Uri?>() {
        override fun launchDesktop(input: String, onResult: (Uri?) -> Unit) = async({ pickFile("Open", listOf(input))?.let { Uri.fromFile(it) } }, onResult)
    }
    class OpenDocument : ActivityResultContract<Array<String>, Uri?>() {
        override fun launchDesktop(input: Array<String>, onResult: (Uri?) -> Unit) = async({ pickFile("Open", input.toList())?.let { Uri.fromFile(it) } }, onResult)
    }
    class CreateDocument(private val mime: String = "*/*") : ActivityResultContract<String, Uri?>() {
        override fun launchDesktop(input: String, onResult: (Uri?) -> Unit) = async({ pickFile("Save", listOf(mime), save = true, suggested = input)?.let { Uri.fromFile(it) } }, onResult)
    }
    class OpenDocumentTree : ActivityResultContract<Uri?, Uri?>() {
        override fun launchDesktop(input: Uri?, onResult: (Uri?) -> Unit) = async({
            val chooser = javax.swing.JFileChooser().apply { fileSelectionMode = javax.swing.JFileChooser.DIRECTORIES_ONLY }
            if (chooser.showOpenDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) Uri.fromFile(chooser.selectedFile) else null
        }, onResult)
    }
    class PickVisualMedia : ActivityResultContract<PickVisualMediaRequest, Uri?>() {
        override fun launchDesktop(input: PickVisualMediaRequest, onResult: (Uri?) -> Unit) = async({ pickFile("Choose image", listOf("image/*"))?.let { Uri.fromFile(it) } }, onResult)
        object ImageOnly
    }
    class RequestPermission : ActivityResultContract<String, Boolean>() {
        override fun launchDesktop(input: String, onResult: (Boolean) -> Unit) = onResult(true)
    }
    class RequestMultiplePermissions : ActivityResultContract<Array<String>, Map<String, Boolean>>() {
        override fun launchDesktop(input: Array<String>, onResult: (Map<String, Boolean>) -> Unit) = onResult(input.associateWith { true })
    }
    class StartActivityForResult : ActivityResultContract<android.content.Intent, androidx.activity.result.ActivityResult>() {
        override fun launchDesktop(input: android.content.Intent, onResult: (androidx.activity.result.ActivityResult) -> Unit) {
            com.euthopiar.desktop.compat.DesktopPlatform.activityResultHandler(input) { onResult(it) }
        }
    }
}
class PickVisualMediaRequest
fun PickVisualMediaRequest(mediaType: Any? = null) = PickVisualMediaRequest()
