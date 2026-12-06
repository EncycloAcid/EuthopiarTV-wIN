package androidx.core.content

import android.content.Context
import android.content.pm.PackageManager

object ContextCompat {
    @JvmStatic fun checkSelfPermission(context: Context, permission: String): Int = PackageManager.PERMISSION_GRANTED
    @JvmStatic fun getColor(context: Context, id: Int): Int = context.resources.getColor(id)
    @JvmStatic fun getMainExecutor(context: Context): java.util.concurrent.Executor = java.util.concurrent.Executor { javax.swing.SwingUtilities.invokeLater(it) }
    @JvmStatic fun startForegroundService(context: Context, intent: android.content.Intent) { context.startService(intent) }
    @JvmStatic fun getExternalFilesDirs(context: Context, type: String?): Array<java.io.File?> = arrayOf(context.getExternalFilesDir(type))
    const val RECEIVER_EXPORTED = 2; const val RECEIVER_NOT_EXPORTED = 4
    @JvmStatic fun registerReceiver(context: Context, receiver: android.content.BroadcastReceiver?, filter: android.content.IntentFilter, flags: Int) = context.registerReceiver(receiver, filter)
}
