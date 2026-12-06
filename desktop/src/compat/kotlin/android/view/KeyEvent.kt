package android.view

import java.awt.event.KeyEvent as AwtKeyEvent

/**
 * android.view.KeyEvent built from a desktop key event. Key codes are translated so that the
 * shared TV code (D-pad, media keys, back) behaves the same with a keyboard or remote.
 */
class KeyEvent(val action: Int, val keyCode: Int, val repeatCount: Int = 0, val isCanceled: Boolean = false, val eventTime: Long = System.currentTimeMillis()) {
    /** Android's (downTime, eventTime, action, code, repeat) constructor. */
    constructor(downTime: Long, eventTime: Long, action: Int, code: Int, repeat: Int) : this(action, code, repeat, false, eventTime)
    constructor(action: Int, code: Int) : this(action, code, 0, false, System.currentTimeMillis())
    val isLongPress: Boolean get() = repeatCount > 0 && action == ACTION_DOWN
    val downTime: Long get() = eventTime
    val flags: Int get() = if (isCanceled) FLAG_CANCELED else 0
    val metaState: Int get() = 0
    val isShiftPressed: Boolean get() = false
    val isCtrlPressed: Boolean get() = false
    val unicodeChar: Int get() = 0
    fun startTracking() {}
    val isTracking: Boolean get() = true

    companion object {
        const val ACTION_DOWN = 0; const val ACTION_UP = 1; const val ACTION_MULTIPLE = 2
        const val FLAG_CANCELED = 32; const val FLAG_LONG_PRESS = 128
        const val KEYCODE_UNKNOWN = 0; const val KEYCODE_BACK = 4; const val KEYCODE_0 = 7; const val KEYCODE_9 = 16
        const val KEYCODE_DPAD_UP = 19; const val KEYCODE_DPAD_DOWN = 20; const val KEYCODE_DPAD_LEFT = 21; const val KEYCODE_DPAD_RIGHT = 22
        const val KEYCODE_DPAD_CENTER = 23; const val KEYCODE_VOLUME_UP = 24; const val KEYCODE_VOLUME_DOWN = 25
        const val KEYCODE_SPACE = 62; const val KEYCODE_ENTER = 66; const val KEYCODE_DEL = 67; const val KEYCODE_HEADSETHOOK = 79
        const val KEYCODE_MENU = 82; const val KEYCODE_SEARCH = 84; const val KEYCODE_MEDIA_PLAY_PAUSE = 85; const val KEYCODE_MEDIA_STOP = 86
        const val KEYCODE_MEDIA_NEXT = 87; const val KEYCODE_MEDIA_PREVIOUS = 88; const val KEYCODE_MEDIA_REWIND = 89
        const val KEYCODE_MEDIA_FAST_FORWARD = 90; const val KEYCODE_MUTE = 91; const val KEYCODE_PAGE_UP = 92; const val KEYCODE_PAGE_DOWN = 93
        const val KEYCODE_ESCAPE = 111; const val KEYCODE_FORWARD_DEL = 112; const val KEYCODE_MOVE_HOME = 122; const val KEYCODE_MOVE_END = 123
        const val KEYCODE_MEDIA_PLAY = 126; const val KEYCODE_MEDIA_PAUSE = 127; const val KEYCODE_VOLUME_MUTE = 164
        const val KEYCODE_INFO = 165; const val KEYCODE_CHANNEL_UP = 166; const val KEYCODE_CHANNEL_DOWN = 167; const val KEYCODE_GUIDE = 172
        const val KEYCODE_CAPTIONS = 175; const val KEYCODE_NUMPAD_ENTER = 160; const val KEYCODE_BUTTON_A = 96; const val KEYCODE_BUTTON_B = 97
        const val KEYCODE_MEDIA_AUDIO_TRACK = 222; const val KEYCODE_MEDIA_STEP_FORWARD = 274; const val KEYCODE_MEDIA_STEP_BACKWARD = 275
        const val KEYCODE_F = 34; const val KEYCODE_M = 41; const val KEYCODE_S = 47; const val KEYCODE_TAB = 61

        /** AWT virtual key → Android key code. */
        fun fromAwt(vk: Int, location: Int = AwtKeyEvent.KEY_LOCATION_STANDARD): Int = when (vk) {
            AwtKeyEvent.VK_UP, AwtKeyEvent.VK_KP_UP -> KEYCODE_DPAD_UP
            AwtKeyEvent.VK_DOWN, AwtKeyEvent.VK_KP_DOWN -> KEYCODE_DPAD_DOWN
            AwtKeyEvent.VK_LEFT, AwtKeyEvent.VK_KP_LEFT -> KEYCODE_DPAD_LEFT
            AwtKeyEvent.VK_RIGHT, AwtKeyEvent.VK_KP_RIGHT -> KEYCODE_DPAD_RIGHT
            AwtKeyEvent.VK_ENTER -> if (location == AwtKeyEvent.KEY_LOCATION_NUMPAD) KEYCODE_NUMPAD_ENTER else KEYCODE_ENTER
            AwtKeyEvent.VK_ACCEPT -> KEYCODE_DPAD_CENTER
            AwtKeyEvent.VK_ESCAPE -> KEYCODE_BACK
            AwtKeyEvent.VK_BACK_SPACE -> KEYCODE_DEL
            AwtKeyEvent.VK_SPACE -> KEYCODE_SPACE
            AwtKeyEvent.VK_CONTEXT_MENU -> KEYCODE_MENU
            AwtKeyEvent.VK_TAB -> KEYCODE_TAB
            AwtKeyEvent.VK_PAGE_UP -> KEYCODE_PAGE_UP
            AwtKeyEvent.VK_PAGE_DOWN -> KEYCODE_PAGE_DOWN
            AwtKeyEvent.VK_HOME -> KEYCODE_MOVE_HOME
            AwtKeyEvent.VK_END -> KEYCODE_MOVE_END
            AwtKeyEvent.VK_DELETE -> KEYCODE_FORWARD_DEL
            in AwtKeyEvent.VK_0..AwtKeyEvent.VK_9 -> KEYCODE_0 + (vk - AwtKeyEvent.VK_0)
            in AwtKeyEvent.VK_NUMPAD0..AwtKeyEvent.VK_NUMPAD9 -> KEYCODE_0 + (vk - AwtKeyEvent.VK_NUMPAD0)
            in AwtKeyEvent.VK_A..AwtKeyEvent.VK_Z -> 29 + (vk - AwtKeyEvent.VK_A)
            // Windows media keys arrive as VK codes 0xB0..0xB3 / 0xAD..0xAF through some drivers
            0xB3 -> KEYCODE_MEDIA_PLAY_PAUSE
            0xB2 -> KEYCODE_MEDIA_STOP
            0xB0 -> KEYCODE_MEDIA_NEXT
            0xB1 -> KEYCODE_MEDIA_PREVIOUS
            0xAD -> KEYCODE_VOLUME_MUTE
            0xAE -> KEYCODE_VOLUME_DOWN
            0xAF -> KEYCODE_VOLUME_UP
            else -> KEYCODE_UNKNOWN
        }

        /** Android key code → AWT virtual key (for keys injected by the phone-companion remote). */
        fun toAwt(code: Int): Int = when (code) {
            KEYCODE_DPAD_UP -> AwtKeyEvent.VK_UP
            KEYCODE_DPAD_DOWN -> AwtKeyEvent.VK_DOWN
            KEYCODE_DPAD_LEFT -> AwtKeyEvent.VK_LEFT
            KEYCODE_DPAD_RIGHT -> AwtKeyEvent.VK_RIGHT
            KEYCODE_DPAD_CENTER, KEYCODE_ENTER, KEYCODE_NUMPAD_ENTER, KEYCODE_BUTTON_A -> AwtKeyEvent.VK_ENTER
            KEYCODE_BACK, KEYCODE_ESCAPE, KEYCODE_BUTTON_B -> AwtKeyEvent.VK_ESCAPE
            KEYCODE_DEL -> AwtKeyEvent.VK_BACK_SPACE
            KEYCODE_SPACE -> AwtKeyEvent.VK_SPACE
            KEYCODE_MENU -> AwtKeyEvent.VK_CONTEXT_MENU
            KEYCODE_TAB -> AwtKeyEvent.VK_TAB
            KEYCODE_PAGE_UP -> AwtKeyEvent.VK_PAGE_UP
            KEYCODE_PAGE_DOWN -> AwtKeyEvent.VK_PAGE_DOWN
            KEYCODE_MOVE_HOME -> AwtKeyEvent.VK_HOME
            KEYCODE_MOVE_END -> AwtKeyEvent.VK_END
            KEYCODE_FORWARD_DEL -> AwtKeyEvent.VK_DELETE
            in KEYCODE_0..KEYCODE_9 -> AwtKeyEvent.VK_0 + (code - KEYCODE_0)
            in 29..54 -> AwtKeyEvent.VK_A + (code - 29)
            KEYCODE_MEDIA_PLAY_PAUSE, KEYCODE_HEADSETHOOK, KEYCODE_MEDIA_PLAY, KEYCODE_MEDIA_PAUSE -> 0xB3
            KEYCODE_MEDIA_STOP -> 0xB2
            KEYCODE_MEDIA_NEXT, KEYCODE_MEDIA_FAST_FORWARD -> 0xB0
            KEYCODE_MEDIA_PREVIOUS, KEYCODE_MEDIA_REWIND -> 0xB1
            KEYCODE_VOLUME_MUTE, KEYCODE_MUTE -> 0xAD
            KEYCODE_VOLUME_DOWN -> 0xAE
            KEYCODE_VOLUME_UP -> 0xAF
            else -> AwtKeyEvent.VK_UNDEFINED
        }
    }
}

object HapticFeedbackConstants {
    const val VIRTUAL_KEY = 1; const val KEYBOARD_TAP = 3; const val LONG_PRESS = 0; const val CLOCK_TICK = 4; const val CONFIRM = 16; const val REJECT = 17
    const val SEGMENT_TICK = 26; const val SEGMENT_FREQUENT_TICK = 27; const val CONTEXT_CLICK = 6; const val GESTURE_START = 12; const val GESTURE_END = 13
}
