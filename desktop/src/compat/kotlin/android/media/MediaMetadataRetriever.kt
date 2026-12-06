package android.media

import com.euthopiar.desktop.media.VlcRuntime
import uk.co.caprica.vlcj.media.MediaParsedStatus
import uk.co.caprica.vlcj.media.ParseFlag
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Media probing via libVLC's parser (duration and video size). */
class MediaMetadataRetriever : AutoCloseable {
    private var duration: Long = -1
    private var width = 0
    private var height = 0

    fun setDataSource(path: String) = setDataSource(path, emptyMap())

    fun setDataSource(path: String, headers: Map<String, String>) {
        val factory = VlcRuntime.factory ?: return
        val media = factory.media().newMedia(path) ?: return
        try {
            val latch = CountDownLatch(1)
            media.events().addMediaEventListener(object : uk.co.caprica.vlcj.media.MediaEventAdapter() {
                override fun mediaParsedChanged(m: uk.co.caprica.vlcj.media.Media, newStatus: MediaParsedStatus) { latch.countDown() }
            })
            if (media.parsing().parse(5000, ParseFlag.PARSE_LOCAL, ParseFlag.FETCH_LOCAL)) latch.await(6, TimeUnit.SECONDS)
            duration = media.info().duration()
            media.info().videoTracks().firstOrNull()?.let { width = it.width(); height = it.height() }
        } finally {
            media.release()
        }
    }

    fun extractMetadata(key: Int): String? = when (key) {
        METADATA_KEY_DURATION -> duration.takeIf { it > 0 }?.toString()
        METADATA_KEY_VIDEO_WIDTH -> width.takeIf { it > 0 }?.toString()
        METADATA_KEY_VIDEO_HEIGHT -> height.takeIf { it > 0 }?.toString()
        METADATA_KEY_HAS_VIDEO -> if (width > 0) "yes" else null
        else -> null
    }

    fun getFrameAtTime(timeUs: Long): android.graphics.Bitmap? = null
    fun getFrameAtTime(timeUs: Long, option: Int): android.graphics.Bitmap? = null
    fun release() {}
    override fun close() {}

    companion object {
        const val METADATA_KEY_DURATION = 9
        const val METADATA_KEY_VIDEO_WIDTH = 18
        const val METADATA_KEY_VIDEO_HEIGHT = 19
        const val METADATA_KEY_HAS_VIDEO = 17
        const val METADATA_KEY_BITRATE = 20
        const val OPTION_CLOSEST_SYNC = 2
    }
}
