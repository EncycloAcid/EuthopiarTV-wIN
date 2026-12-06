package android

/** Permission names; desktop grants every permission (see ContextCompat.checkSelfPermission). */
object Manifest {
    object permission {
        const val POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"
        const val WAKE_LOCK = "android.permission.WAKE_LOCK"
        const val INTERNET = "android.permission.INTERNET"
        const val RECORD_AUDIO = "android.permission.RECORD_AUDIO"
        const val READ_EXTERNAL_STORAGE = "android.permission.READ_EXTERNAL_STORAGE"
        const val WRITE_EXTERNAL_STORAGE = "android.permission.WRITE_EXTERNAL_STORAGE"
    }
}
