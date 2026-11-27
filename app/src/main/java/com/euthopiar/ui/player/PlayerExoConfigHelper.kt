package com.euthopiar.ui.player

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Handler
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioCapabilities
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import androidx.media3.extractor.ts.TsExtractor
import com.euthopiar.core.model.DrmConfig
import com.euthopiar.core.model.SubtitleTrack
import java.io.File
import java.io.FileInputStream

/**
 * Pure Media3 / ExoPlayer configuration factory helpers extracted from [PlayerViewModel]
 * to isolate audio channel mixing matrices, memory-capped buffering, track selector defaults,
 * and local file container sniffing.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal object PlayerExoConfigHelper {

    fun createAdaptiveLoadControl(context: Context, bufferMb: Int): DefaultLoadControl {
        val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actManager?.getMemoryInfo(memInfo)
        val totalRamMb = (memInfo.totalMem / (1024 * 1024)).toInt()
        val isHighRam = (actManager?.memoryClass ?: 192) >= 384 || totalRamMb > 4500
        val maxRamBytes = if (isHighRam) 128 * 1024 * 1024 else 64 * 1024 * 1024
        val requestedBytes = bufferMb.coerceIn(25, 100) * 1024 * 1024
        val targetBytes = requestedBytes.coerceAtMost(maxRamBytes)
        val bufferScale = bufferMb.coerceIn(25, 100) / 50f
        val minBufferMs = (20_000 * bufferScale).toInt().coerceIn(10_000, 45_000)
        val maxBufferMs = (50_000 * bufferScale).toInt().coerceIn(25_000, 100_000)

        return DefaultLoadControl.Builder()
            .setTargetBufferBytes(targetBytes)
            .setBufferDurationsMs(
                minBufferMs,
                maxBufferMs,
                1_500,
                3_000
            )
            .setPrioritizeTimeOverSizeThresholds(false)
            .setBackBuffer(15_000, true)
            .build()
    }

    fun createChannelMixingAudioProcessor(): ChannelMixingAudioProcessor {
        return ChannelMixingAudioProcessor().apply {
            putChannelMixingMatrix(ChannelMixingMatrix.create(1, 2))
            putChannelMixingMatrix(ChannelMixingMatrix.create(2, 2))
            putChannelMixingMatrix(
                ChannelMixingMatrix(
                    3, 2,
                    floatArrayOf(1.0f, 0.0f, 0.0f, 1.0f, 0.7071f, 0.7071f)
                )
            )
            putChannelMixingMatrix(
                ChannelMixingMatrix(
                    4, 2,
                    floatArrayOf(1.0f, 0.0f, 0.0f, 1.0f, 0.7071f, 0.0f, 0.0f, 0.7071f)
                )
            )
            putChannelMixingMatrix(
                ChannelMixingMatrix(
                    5, 2,
                    floatArrayOf(1.0f, 0.0f, 0.0f, 1.0f, 0.7071f, 0.7071f, 0.7071f, 0.0f, 0.0f, 0.7071f)
                )
            )
            putChannelMixingMatrix(
                ChannelMixingMatrix(
                    6, 2,
                    floatArrayOf(1.0f, 0.0f, 0.0f, 1.0f, 0.7071f, 0.7071f, 0.0f, 0.0f, 0.7071f, 0.0f, 0.0f, 0.7071f)
                )
            )
            putChannelMixingMatrix(
                ChannelMixingMatrix(
                    7, 2,
                    floatArrayOf(1.0f, 0.0f, 0.0f, 1.0f, 0.7071f, 0.7071f, 0.0f, 0.0f, 0.5f, 0.5f, 0.7071f, 0.0f, 0.0f, 0.7071f)
                )
            )
            putChannelMixingMatrix(
                ChannelMixingMatrix(
                    8, 2,
                    floatArrayOf(1.0f, 0.0f, 0.0f, 1.0f, 0.7071f, 0.7071f, 0.0f, 0.0f, 0.5f, 0.0f, 0.0f, 0.5f, 0.7071f, 0.0f, 0.0f, 0.7071f)
                )
            )
        }
    }

    fun createRenderersFactory(
        context: Context,
        audioPassthrough: Boolean,
        hwAccel: Boolean
    ): DefaultRenderersFactory {
        return object : DefaultRenderersFactory(context) {
            override fun buildAudioRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: MediaCodecSelector,
                enableDecoderFallback: Boolean,
                audioSink: AudioSink,
                eventHandler: Handler,
                eventListener: AudioRendererEventListener,
                out: ArrayList<Renderer>
            ) {
                super.buildAudioRenderers(
                    context,
                    extensionRendererMode,
                    mediaCodecSelector,
                    true,
                    audioSink,
                    eventHandler,
                    eventListener,
                    out
                )
                if (out.none { it.javaClass.name.contains("FfmpegAudioRenderer") }) {
                    try {
                        val ffmpegRenderer = androidx.media3.decoder.ffmpeg.FfmpegAudioRenderer(
                            eventHandler,
                            eventListener,
                            audioSink
                        )
                        out.add(ffmpegRenderer)
                    } catch (t: Throwable) {
                        android.util.Log.w("PlayerExoConfigHelper", "Could not instantiate FfmpegAudioRenderer: ${t.message}")
                    }
                }
            }

            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                val channelMixingAudioProcessor = createChannelMixingAudioProcessor()
                return DefaultAudioSink.Builder(context)
                    .setAudioCapabilities(
                        if (audioPassthrough) AudioCapabilities.getCapabilities(context)
                        else AudioCapabilities.DEFAULT_AUDIO_CAPABILITIES
                    )
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(false)
                    .setAudioProcessors(arrayOf(channelMixingAudioProcessor))
                    .build()
            }
        }.apply {
            setExtensionRendererMode(
                if (hwAccel) DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
                else DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
            )
            setEnableDecoderFallback(true)
            setEnableAudioTrackPlaybackParams(false)
        }
    }

    fun createTrackSelector(context: Context): DefaultTrackSelector {
        return DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setAllowInvalidateSelectionsOnRendererCapabilitiesChange(true)
                    .setAllowVideoMixedMimeTypeAdaptiveness(true)
                    .setAllowVideoNonSeamlessAdaptiveness(true)
                    .setAllowAudioMixedMimeTypeAdaptiveness(true)
                    .setAllowAudioMixedChannelCountAdaptiveness(true)
            )
        }
    }

    fun createDefaultExtractorsFactory(): DefaultExtractorsFactory {
        return DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
            .setConstantBitrateSeekingAlwaysEnabled(true)
            .setTsExtractorFlags(
                DefaultTsPayloadReaderFactory.FLAG_ENABLE_HDMV_DTS_AUDIO_STREAMS or
                    DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES or
                    DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS
            )
            .setTsExtractorTimestampSearchBytes(1500 * TsExtractor.TS_PACKET_SIZE)
    }

    fun buildSubtitleConfigurations(subtitles: List<SubtitleTrack>): List<MediaItem.SubtitleConfiguration> {
        return subtitles.map { sub ->
            val urlClean = sub.url.substringBefore('?').substringBefore('#').lowercase()
            val mimeType = when {
                urlClean.endsWith(".vtt") || sub.url.contains(".vtt", ignoreCase = true) -> MimeTypes.TEXT_VTT
                urlClean.endsWith(".ass") || sub.url.contains(".ass", ignoreCase = true) -> MimeTypes.TEXT_SSA
                urlClean.endsWith(".ssa") || sub.url.contains(".ssa", ignoreCase = true) -> MimeTypes.TEXT_SSA
                urlClean.endsWith(".ttml") || urlClean.endsWith(".xml") || sub.url.contains(".ttml", ignoreCase = true) -> MimeTypes.APPLICATION_TTML
                else -> MimeTypes.APPLICATION_SUBRIP
            }
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setMimeType(mimeType)
                .setLanguage(sub.language)
                .setLabel(sub.name ?: sub.language)
                .setSelectionFlags(0)
                .build()
        }
    }

    fun detectLocalMediaMimeType(cleanStreamUrl: String): String? {
        return try {
            val filePath = if (cleanStreamUrl.startsWith("file://")) {
                Uri.parse(cleanStreamUrl).path ?: cleanStreamUrl.removePrefix("file://")
            } else {
                cleanStreamUrl
            }
            val localFileOnDisk = File(filePath)
            if (localFileOnDisk.exists() && localFileOnDisk.length() >= 188) {
                val headerBytes = ByteArray(188)
                FileInputStream(localFileOnDisk).use { it.read(headerBytes) }
                val headerStr = String(headerBytes, Charsets.ISO_8859_1)
                when {
                    headerStr.contains("ftyp") || headerStr.contains("moov") || headerStr.contains("moof") -> MimeTypes.VIDEO_MP4
                    headerBytes[0] == 0x47.toByte() -> MimeTypes.VIDEO_MP2T
                    headerBytes[0] == 0x1A.toByte() && headerBytes[1] == 0x45.toByte() &&
                        headerBytes[2] == 0xDF.toByte() && headerBytes[3] == 0xA3.toByte() -> MimeTypes.VIDEO_MATROSKA
                    else -> null
                }
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun buildDrmConfiguration(drm: DrmConfig): MediaItem.DrmConfiguration {
        val schemeUuid = when (drm.scheme.lowercase()) {
            "widevine" -> C.WIDEVINE_UUID
            "playready" -> C.PLAYREADY_UUID
            else -> C.CLEARKEY_UUID
        }
        val drmBuilder = MediaItem.DrmConfiguration.Builder(schemeUuid)
        if (!drm.licenseUrl.isNullOrBlank()) {
            drmBuilder.setLicenseUri(drm.licenseUrl)
        }
        if (drm.headers.isNotEmpty()) {
            drmBuilder.setLicenseRequestHeaders(drm.headers)
        }
        return drmBuilder.build()
    }
}
