package com.euthopiar.ui.player

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Curated real-time video color grading presets applied on the GPU during playback.
 */
enum class VideoFilterPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val warmth: Float,
    val swatchStart: Color,
    val swatchEnd: Color
) {
    NONE(
        id = "none",
        label = "Original",
        subtitle = "Natural unmodified picture",
        brightness = 1.0f,
        contrast = 1.0f,
        saturation = 1.0f,
        warmth = 0.0f,
        swatchStart = Color(0xFF4B5563),
        swatchEnd = Color(0xFF9CA3AF)
    ),
    CINEMA(
        id = "cinema",
        label = "Cinema",
        subtitle = "Deep contrast & subtle warmth",
        brightness = 0.98f,
        contrast = 1.12f,
        saturation = 0.94f,
        warmth = 0.08f,
        swatchStart = Color(0xFF1F2937),
        swatchEnd = Color(0xFFD97706)
    ),
    VIVID(
        id = "vivid",
        label = "Vivid",
        subtitle = "Punchy colors & crisp contrast",
        brightness = 1.04f,
        contrast = 1.14f,
        saturation = 1.28f,
        warmth = 0.0f,
        swatchStart = Color(0xFFEC4899),
        swatchEnd = Color(0xFF38BDF8)
    ),
    WARM(
        id = "warm",
        label = "Warm",
        subtitle = "Golden cozy film look",
        brightness = 1.0f,
        contrast = 1.04f,
        saturation = 1.06f,
        warmth = 0.26f,
        swatchStart = Color(0xFFF59E0B),
        swatchEnd = Color(0xFFEF4444)
    ),
    COOL(
        id = "cool",
        label = "Cool",
        subtitle = "Crisp daylight blue tone",
        brightness = 1.02f,
        contrast = 1.05f,
        saturation = 1.04f,
        warmth = -0.24f,
        swatchStart = Color(0xFF0EA5E9),
        swatchEnd = Color(0xFF6366F1)
    ),
    NIGHT(
        id = "night",
        label = "Night",
        subtitle = "Low blue light & eye comfort",
        brightness = 0.84f,
        contrast = 0.96f,
        saturation = 0.90f,
        warmth = 0.32f,
        swatchStart = Color(0xFF312E81),
        swatchEnd = Color(0xFFD97706)
    ),
    ANIME(
        id = "anime",
        label = "Anime",
        subtitle = "Vibrant cel colors & bright mids",
        brightness = 1.06f,
        contrast = 1.08f,
        saturation = 1.36f,
        warmth = 0.02f,
        swatchStart = Color(0xFFA855F7),
        swatchEnd = Color(0xFF22D3EE)
    ),
    NOIR(
        id = "noir",
        label = "Noir",
        subtitle = "High-contrast black & white",
        brightness = 1.0f,
        contrast = 1.22f,
        saturation = 0.0f,
        warmth = 0.0f,
        swatchStart = Color(0xFF111827),
        swatchEnd = Color(0xFFF3F4F6)
    );

    companion object {
        fun fromId(id: String?): VideoFilterPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
    }
}

/**
 * Live 8-zone perimeter colors sampled from active video frames for Ambient Cinema Glow (Ambilight).
 */
@Immutable
data class AmbientGlowColors(
    val topLeft: Color = Color.Transparent,
    val topCenter: Color = Color.Transparent,
    val topRight: Color = Color.Transparent,
    val rightCenter: Color = Color.Transparent,
    val bottomRight: Color = Color.Transparent,
    val bottomCenter: Color = Color.Transparent,
    val bottomLeft: Color = Color.Transparent,
    val leftCenter: Color = Color.Transparent
) {
    val isEmpty: Boolean
        get() = topLeft == Color.Transparent &&
            topCenter == Color.Transparent &&
            topRight == Color.Transparent &&
            rightCenter == Color.Transparent &&
            bottomRight == Color.Transparent &&
            bottomCenter == Color.Transparent &&
            bottomLeft == Color.Transparent &&
            leftCenter == Color.Transparent

    companion object {
        val NONE = AmbientGlowColors()
    }
}

/**
 * Live picture adjustment & Ambient Cinema Glow state for the video player.
 * Fine-tuning sliders compose cleanly on top of the selected [VideoFilterPreset].
 */
@Immutable
data class VideoPictureSettings(
    val preset: VideoFilterPreset = VideoFilterPreset.NONE,
    val brightness: Float = DEFAULT_BRIGHTNESS,
    val contrast: Float = DEFAULT_CONTRAST,
    val saturation: Float = DEFAULT_SATURATION,
    val warmth: Float = DEFAULT_WARMTH,
    val ambientGlowEnabled: Boolean = DEFAULT_AMBIENT_GLOW_ENABLED,
    val ambientGlowIntensity: Float = DEFAULT_AMBIENT_GLOW_INTENSITY,
    val ambientGlowCinemaFrame: Boolean = DEFAULT_AMBIENT_CINEMA_FRAME
) {
    val hasColorAdjustments: Boolean
        get() = preset != VideoFilterPreset.NONE ||
            abs(brightness - DEFAULT_BRIGHTNESS) >= EPSILON ||
            abs(contrast - DEFAULT_CONTRAST) >= EPSILON ||
            abs(saturation - DEFAULT_SATURATION) >= EPSILON ||
            abs(warmth - DEFAULT_WARMTH) >= EPSILON

    val isDefault: Boolean
        get() = !hasColorAdjustments &&
            ambientGlowEnabled == DEFAULT_AMBIENT_GLOW_ENABLED &&
            abs(ambientGlowIntensity - DEFAULT_AMBIENT_GLOW_INTENSITY) < EPSILON &&
            ambientGlowCinemaFrame == DEFAULT_AMBIENT_CINEMA_FRAME

    val hasCustomSliders: Boolean
        get() = abs(brightness - DEFAULT_BRIGHTNESS) >= EPSILON ||
            abs(contrast - DEFAULT_CONTRAST) >= EPSILON ||
            abs(saturation - DEFAULT_SATURATION) >= EPSILON ||
            abs(warmth - DEFAULT_WARMTH) >= EPSILON

    fun clamped(): VideoPictureSettings = copy(
        brightness = brightness.coerceIn(MIN_BRIGHTNESS, MAX_BRIGHTNESS),
        contrast = contrast.coerceIn(MIN_CONTRAST, MAX_CONTRAST),
        saturation = saturation.coerceIn(MIN_SATURATION, MAX_SATURATION),
        warmth = warmth.coerceIn(MIN_WARMTH, MAX_WARMTH),
        ambientGlowIntensity = ambientGlowIntensity.coerceIn(MIN_AMBIENT_INTENSITY, MAX_AMBIENT_INTENSITY)
    )

    /**
     * Builds the combined 4x5 Skia/Compose [ColorMatrix] applying:
     * 1. Saturation
     * 2. Color temperature / warmth
     * 3. Contrast around mid-grey (128)
     * 4. Brightness (OLED-safe multiplicative dimming below 1.0; gentle lift + gain above 1.0)
     */
    fun buildColorMatrix(): ColorMatrix {
        val effSaturation = (preset.saturation * saturation).coerceIn(0f, 2.2f)
        val effWarmth = (preset.warmth + warmth).coerceIn(-0.65f, 0.65f)
        val effContrast = (preset.contrast * contrast).coerceIn(0.40f, 1.85f)
        val effBrightness = (preset.brightness * brightness).coerceIn(0.25f, 1.85f)

        val satMatrix = ColorMatrix().apply { setToSaturation(effSaturation) }

        val rTemp = (1f + effWarmth * 0.28f).coerceAtLeast(0.5f)
        val gTemp = (1f + effWarmth * 0.04f).coerceAtLeast(0.5f)
        val bTemp = (1f - effWarmth * 0.30f).coerceAtLeast(0.45f)
        val warmthMatrix = ColorMatrix(
            floatArrayOf(
                rTemp, 0f, 0f, 0f, 0f,
                0f, gTemp, 0f, 0f, 0f,
                0f, 0f, bTemp, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )

        val contrastOffset = (1f - effContrast) * 128f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                effContrast, 0f, 0f, 0f, contrastOffset,
                0f, effContrast, 0f, 0f, contrastOffset,
                0f, 0f, effContrast, 0f, contrastOffset,
                0f, 0f, 0f, 1f, 0f
            )
        )

        val brightScale: Float
        val brightOffset: Float
        if (effBrightness <= 1f) {
            brightScale = effBrightness
            brightOffset = 0f
        } else {
            val boost = effBrightness - 1f
            brightScale = 1f + boost * 0.60f
            brightOffset = boost * 36f
        }
        val brightnessMatrix = ColorMatrix(
            floatArrayOf(
                brightScale, 0f, 0f, 0f, brightOffset,
                0f, brightScale, 0f, 0f, brightOffset,
                0f, 0f, brightScale, 0f, brightOffset,
                0f, 0f, 0f, 1f, 0f
            )
        )

        val combined = ColorMatrix()
        combined *= brightnessMatrix
        combined *= contrastMatrix
        combined *= warmthMatrix
        combined *= satMatrix
        return combined
    }

    fun toColorFilterOrNull(): ColorFilter? =
        if (!hasColorAdjustments) null else ColorFilter.colorMatrix(buildColorMatrix())

    fun summaryBadge(): String? = when {
        isDefault -> null
        preset != VideoFilterPreset.NONE -> preset.label
        abs(brightness - DEFAULT_BRIGHTNESS) >= EPSILON -> "${(brightness * 100f).roundToInt()}%"
        hasColorAdjustments -> "Custom"
        ambientGlowEnabled -> "Glow"
        else -> null
    }

    companion object {
        const val DEFAULT_BRIGHTNESS = 1.0f
        const val MIN_BRIGHTNESS = 0.30f
        const val MAX_BRIGHTNESS = 1.70f

        const val DEFAULT_CONTRAST = 1.0f
        const val MIN_CONTRAST = 0.50f
        const val MAX_CONTRAST = 1.60f

        const val DEFAULT_SATURATION = 1.0f
        const val MIN_SATURATION = 0.0f
        const val MAX_SATURATION = 2.0f

        const val DEFAULT_WARMTH = 0.0f
        const val MIN_WARMTH = -0.50f
        const val MAX_WARMTH = 0.50f

        const val DEFAULT_AMBIENT_GLOW_ENABLED = true
        const val DEFAULT_AMBIENT_GLOW_INTENSITY = 0.65f
        const val MIN_AMBIENT_INTENSITY = 0.20f
        const val MAX_AMBIENT_INTENSITY = 1.00f
        const val DEFAULT_AMBIENT_CINEMA_FRAME = true

        private const val EPSILON = 0.005f

        val DEFAULT = VideoPictureSettings()
    }
}

/**
 * Lightweight live bridge read inside the desktop video Canvas draw scope so filter,
 * brightness, and real-time Ambient Cinema Glow changes render on the GPU at 60fps
 * without recomposing the video surface.
 */
object VideoPictureBridge {
    val activeColorFilter: MutableState<ColorFilter?> = mutableStateOf(null)
    val ambientEnabled: MutableState<Boolean> = mutableStateOf(VideoPictureSettings.DEFAULT_AMBIENT_GLOW_ENABLED)
    val ambientIntensity: MutableState<Float> = mutableStateOf(VideoPictureSettings.DEFAULT_AMBIENT_GLOW_INTENSITY)
    val ambientCinemaFrame: MutableState<Boolean> = mutableStateOf(VideoPictureSettings.DEFAULT_AMBIENT_CINEMA_FRAME)
    val ambientColors: MutableState<AmbientGlowColors> = mutableStateOf(AmbientGlowColors.NONE)

    fun set(settings: VideoPictureSettings) {
        val clean = settings.clamped()
        activeColorFilter.value = clean.toColorFilterOrNull()
        ambientEnabled.value = clean.ambientGlowEnabled
        ambientIntensity.value = clean.ambientGlowIntensity
        ambientCinemaFrame.value = clean.ambientGlowCinemaFrame
        if (!clean.ambientGlowEnabled) {
            ambientColors.value = AmbientGlowColors.NONE
        }
    }

    fun updateAmbientColors(colors: AmbientGlowColors) {
        ambientColors.value = colors
    }

    fun resetAmbient() {
        ambientColors.value = AmbientGlowColors.NONE
    }

    fun clear() {
        activeColorFilter.value = null
        ambientColors.value = AmbientGlowColors.NONE
    }
}

/**
 * Persists the user's video filter, picture adjustments, and Ambient Cinema Glow preferences locally.
 */
object VideoPictureStore {
    private const val PREFS_NAME = "lumi_video_picture"
    private const val KEY_PRESET = "preset"
    private const val KEY_BRIGHTNESS = "brightness"
    private const val KEY_CONTRAST = "contrast"
    private const val KEY_SATURATION = "saturation"
    private const val KEY_WARMTH = "warmth"
    private const val KEY_AMBIENT_ENABLED = "ambient_glow_enabled"
    private const val KEY_AMBIENT_INTENSITY = "ambient_glow_intensity"
    private const val KEY_AMBIENT_CINEMA_FRAME = "ambient_glow_cinema_frame"

    fun load(context: Context): VideoPictureSettings {
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            VideoPictureSettings(
                preset = VideoFilterPreset.fromId(prefs.getString(KEY_PRESET, VideoFilterPreset.NONE.id)),
                brightness = prefs.getFloat(KEY_BRIGHTNESS, VideoPictureSettings.DEFAULT_BRIGHTNESS),
                contrast = prefs.getFloat(KEY_CONTRAST, VideoPictureSettings.DEFAULT_CONTRAST),
                saturation = prefs.getFloat(KEY_SATURATION, VideoPictureSettings.DEFAULT_SATURATION),
                warmth = prefs.getFloat(KEY_WARMTH, VideoPictureSettings.DEFAULT_WARMTH),
                ambientGlowEnabled = prefs.getBoolean(KEY_AMBIENT_ENABLED, VideoPictureSettings.DEFAULT_AMBIENT_GLOW_ENABLED),
                ambientGlowIntensity = prefs.getFloat(KEY_AMBIENT_INTENSITY, VideoPictureSettings.DEFAULT_AMBIENT_GLOW_INTENSITY),
                ambientGlowCinemaFrame = prefs.getBoolean(KEY_AMBIENT_CINEMA_FRAME, VideoPictureSettings.DEFAULT_AMBIENT_CINEMA_FRAME)
            ).clamped()
        }.getOrDefault(VideoPictureSettings.DEFAULT)
    }

    fun save(context: Context, settings: VideoPictureSettings) {
        runCatching {
            val clean = settings.clamped()
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_PRESET, clean.preset.id)
                .putFloat(KEY_BRIGHTNESS, clean.brightness)
                .putFloat(KEY_CONTRAST, clean.contrast)
                .putFloat(KEY_SATURATION, clean.saturation)
                .putFloat(KEY_WARMTH, clean.warmth)
                .putBoolean(KEY_AMBIENT_ENABLED, clean.ambientGlowEnabled)
                .putFloat(KEY_AMBIENT_INTENSITY, clean.ambientGlowIntensity)
                .putBoolean(KEY_AMBIENT_CINEMA_FRAME, clean.ambientGlowCinemaFrame)
                .apply()
        }
    }
}
