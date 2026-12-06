package android.media

/** STREAM_MUSIC maps to the app's playback output volume (all libVLC players). */
class AudioManager {
    private fun push() { com.euthopiar.desktop.media.DesktopAudioDsp.masterVolume = if (muted) 0f else volume / 15f }
    fun getStreamVolume(stream: Int): Int = volume
    fun getStreamMaxVolume(stream: Int): Int = 15
    fun getStreamMinVolume(stream: Int): Int = 0
    fun setStreamVolume(stream: Int, v: Int, flags: Int) { volume = v.coerceIn(0, 15); push() }
    fun isStreamMute(stream: Int): Boolean = muted
    fun adjustStreamVolume(stream: Int, dir: Int, flags: Int) {
        when (dir) {
            ADJUST_TOGGLE_MUTE -> muted = !muted
            ADJUST_MUTE -> muted = true
            ADJUST_UNMUTE -> muted = false
            else -> { volume = (volume + dir).coerceIn(0, 15); if (dir != 0) muted = false }
        }
        push()
    }
    fun requestAudioFocus(req: Any?): Int = AUDIOFOCUS_REQUEST_GRANTED
    fun abandonAudioFocusRequest(req: Any?): Int = AUDIOFOCUS_REQUEST_GRANTED
    fun getDevices(flags: Int): Array<AudioDeviceInfo> = emptyArray()
    val isMusicActive: Boolean get() = false
    fun getProperty(key: String): String? = null
    companion object {
        @Volatile private var volume = 15
        @Volatile private var muted = false
        const val STREAM_MUSIC = 3; const val ADJUST_RAISE = 1; const val ADJUST_LOWER = -1; const val ADJUST_SAME = 0; const val ADJUST_TOGGLE_MUTE = 101; const val ADJUST_MUTE = -100; const val ADJUST_UNMUTE = 100; const val FLAG_SHOW_UI = 1
        const val AUDIOFOCUS_REQUEST_GRANTED = 1; const val AUDIOFOCUS_GAIN = 1; const val GET_DEVICES_OUTPUTS = 2
        const val PROPERTY_OUTPUT_SAMPLE_RATE = "android.media.property.OUTPUT_SAMPLE_RATE"
    }
}
class AudioDeviceInfo { val type: Int get() = 0; val channelCounts: IntArray get() = intArrayOf(2); val encodings: IntArray get() = intArrayOf()
    companion object { const val TYPE_HDMI = 9; const val TYPE_HDMI_ARC = 10; const val TYPE_HDMI_EARC = 29; const val TYPE_BLUETOOTH_A2DP = 8 } }
