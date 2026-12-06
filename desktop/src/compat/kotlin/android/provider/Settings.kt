package android.provider

import android.content.ContentResolver

object Settings {
    const val ACTION_SETTINGS = "android.settings.SETTINGS"
    const val ACTION_WIFI_SETTINGS = "android.settings.WIFI_SETTINGS"
    const val ACTION_MANAGE_UNKNOWN_APP_SOURCES = "android.settings.MANAGE_UNKNOWN_APP_SOURCES"
    const val ACTION_APPLICATION_DETAILS_SETTINGS = "android.settings.APPLICATION_DETAILS_SETTINGS"
    object Secure {
        const val ANDROID_ID = "android_id"
        @JvmStatic fun getString(cr: ContentResolver?, name: String): String? = when (name) {
            ANDROID_ID -> com.euthopiar.desktop.compat.DeviceId.value
            else -> null
        }
    }
    object Global {
        const val DEVICE_NAME = "device_name"
        const val ANIMATOR_DURATION_SCALE = "animator_duration_scale"
        const val TRANSITION_ANIMATION_SCALE = "transition_animation_scale"
        const val WINDOW_ANIMATION_SCALE = "window_animation_scale"
        @JvmStatic fun getUriFor(name: String): android.net.Uri = android.net.Uri.parse("content://settings/global/$name")
        @JvmStatic fun getString(cr: ContentResolver?, name: String): String? = when (name) {
            DEVICE_NAME -> runCatching { java.net.InetAddress.getLocalHost().hostName }.getOrNull()
            else -> null
        }
        @JvmStatic fun getFloat(cr: ContentResolver?, name: String, def: Float): Float = def
        @JvmStatic fun getInt(cr: ContentResolver?, name: String, def: Int): Int = def
    }
    object System {
        @JvmStatic fun getString(cr: ContentResolver?, name: String): String? = null
        @JvmStatic fun getInt(cr: ContentResolver?, name: String, def: Int): Int = def
        @JvmStatic fun getFloat(cr: ContentResolver?, name: String, def: Float): Float = def
    }
}

object DocumentsContract {
    @JvmStatic fun getTreeDocumentId(uri: android.net.Uri): String = uri.path ?: ""
    @JvmStatic fun buildDocumentUriUsingTree(tree: android.net.Uri, docId: String): android.net.Uri = android.net.Uri.fromFile(java.io.File(docId))
}
