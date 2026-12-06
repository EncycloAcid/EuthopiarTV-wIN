package androidx.core.app

import android.app.Notification
import android.app.PendingIntent
import android.content.Context

object NotificationCompat {
    const val PRIORITY_LOW = -1; const val PRIORITY_DEFAULT = 0; const val PRIORITY_HIGH = 1; const val PRIORITY_MIN = -2
    const val CATEGORY_PROGRESS = "progress"; const val CATEGORY_SERVICE = "service"; const val VISIBILITY_PUBLIC = 1
    const val FOREGROUND_SERVICE_IMMEDIATE = 1

    class Builder(private val context: Context?, private val channelId: String?) {
        private val n = Notification()
        fun setContentTitle(t: CharSequence?) = apply { n.title = t?.toString() }
        fun setContentText(t: CharSequence?) = apply { n.text = t?.toString() }
        fun setSubText(t: CharSequence?) = this
        fun setSmallIcon(i: Int) = this
        fun setLargeIcon(b: Any?) = this
        fun setOngoing(b: Boolean) = apply { n.ongoing = b }
        fun setOnlyAlertOnce(b: Boolean) = this
        fun setAutoCancel(b: Boolean) = this
        fun setSilent(b: Boolean) = this
        fun setShowWhen(b: Boolean) = this
        fun setPriority(p: Int) = this
        fun setCategory(c: String?) = this
        fun setVisibility(v: Int) = this
        fun setColor(c: Int) = this
        fun setForegroundServiceBehavior(b: Int) = this
        fun setContentIntent(p: PendingIntent?) = this
        fun setDeleteIntent(p: PendingIntent?) = this
        fun setProgress(max: Int, progress: Int, indeterminate: Boolean) = apply { n.progress = if (indeterminate || max <= 0) -1 else progress * 100 / max }
        fun addAction(icon: Int, title: CharSequence?, intent: PendingIntent?) = this
        fun setStyle(s: Any?) = this
        fun build(): Notification = n
    }
    class BigTextStyle { fun bigText(t: CharSequence?) = this }
}

object ServiceCompat {
    const val STOP_FOREGROUND_REMOVE = 1; const val STOP_FOREGROUND_DETACH = 2
    @JvmStatic fun startForeground(service: android.app.Service, id: Int, notification: Notification, type: Int) = service.startForeground(id, notification, type)
    @JvmStatic fun stopForeground(service: android.app.Service, flags: Int) = service.stopForeground(flags)
}

class NotificationManagerCompat private constructor() {
    fun areNotificationsEnabled() = true
    fun notify(id: Int, n: Notification) = com.euthopiar.desktop.compat.DesktopPlatform.onNotification(id, n)
    fun cancel(id: Int) = com.euthopiar.desktop.compat.DesktopPlatform.onNotificationCancel(id)
    companion object { @JvmStatic fun from(c: Context) = NotificationManagerCompat() }
}
