package com.euthopiar.desktop.media

import androidx.media3.common.audio.ChannelMixingMatrix
import uk.co.caprica.vlcj.player.base.Equalizer
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

/**
 * Bridges the app's AudioFX usage (keyed by audio session id) onto libVLC: equalizer curves
 * become a VLC 10-band equalizer and gain stages become extra output volume (VLC allows up to
 * +6 dB via 200 % volume).
 */
object DesktopAudioDsp {
    private val VLC_BANDS_HZ = floatArrayOf(60f, 170f, 310f, 600f, 1000f, 3000f, 6000f, 12000f, 14000f, 16000f)

    private class Session {
        var player: WeakReference<VlcExoPlayer>? = null
        val eqCurves = ConcurrentHashMap<String, Pair<FloatArray, FloatArray>>()
        val gains = ConcurrentHashMap<String, Float>()
    }

    private val sessions = ConcurrentHashMap<Int, Session>()

    fun register(sessionId: Int, player: VlcExoPlayer) {
        val s = sessions.getOrPut(sessionId) { Session() }
        if (s.player?.get() !== player) s.player = WeakReference(player)
    }

    fun onChannelMatrix(m: ChannelMixingMatrix?) { /* libVLC downmixes to the output device layout itself */ }

    fun setEq(sessionId: Int, key: String, centersHz: FloatArray, gainsDb: FloatArray) {
        val s = sessions.getOrPut(sessionId) { Session() }
        if (gainsDb.isEmpty() || gainsDb.all { it == 0f }) s.eqCurves.remove(key) else s.eqCurves[key] = centersHz to gainsDb
        apply(sessionId)
    }

    fun setGainDb(sessionId: Int, key: String, db: Float) {
        val s = sessions.getOrPut(sessionId) { Session() }
        if (db == 0f) s.gains.remove(key) else s.gains[key] = db
        apply(sessionId)
    }

    /** Linear volume multiplier contributed by gain stages for this session. */
    /** App-level output volume (Android's STREAM_MUSIC), 0..1; driven by AudioManager / remote. */
    @Volatile var masterVolume: Float = 1f
        set(v) { field = v.coerceIn(0f, 1f); sessions.values.forEach { it.player?.get()?.let { p -> javax.swing.SwingUtilities.invokeLater { p.reapplyVolume() } } } }

    fun gainFor(sessionId: Int): Float = masterVolume * sessionGain(sessionId)

    private fun sessionGain(sessionId: Int): Float {
        val db = sessions[sessionId]?.gains?.values?.sum() ?: 0f
        return 10f.pow(db.coerceIn(-20f, 6f) / 20f)
    }

    private fun interpolate(centers: FloatArray, gains: FloatArray, hz: Float): Float {
        if (centers.isEmpty()) return 0f
        val pts = centers.indices.filter { centers[it] > 0 }.sortedBy { centers[it] }
        if (pts.isEmpty()) return 0f
        val lx = ln(hz)
        if (hz <= centers[pts.first()]) return gains[pts.first()]
        if (hz >= centers[pts.last()]) return gains[pts.last()]
        for (i in 0 until pts.size - 1) {
            val a = pts[i]; val b = pts[i + 1]
            if (hz in centers[a]..centers[b]) {
                val t = (lx - ln(centers[a])) / (ln(centers[b]) - ln(centers[a]))
                return gains[a] + (gains[b] - gains[a]) * t
            }
        }
        return 0f
    }

    private fun apply(sessionId: Int) {
        val s = sessions[sessionId] ?: return
        val player = s.player?.get() ?: return
        val curves = s.eqCurves.values.toList()
        if (curves.isEmpty()) {
            player.applyEqualizer(null)
        } else {
            val factory = VlcRuntime.factory ?: return
            val eq: Equalizer = factory.equalizer().newEqualizer()
            VLC_BANDS_HZ.forEachIndexed { i, hz ->
                val g = curves.sumOf { (c, gains) -> interpolate(c, gains, hz).toDouble() }.toFloat()
                eq.setAmp(i, g.coerceIn(-20f, 20f))
            }
            val peak = (0 until VLC_BANDS_HZ.size).maxOf { abs(eq.amp(it)) }
            eq.setPreamp((-peak / 2f).coerceIn(-20f, 0f))
            player.applyEqualizer(eq)
        }
        player.reapplyVolume()
    }
}
