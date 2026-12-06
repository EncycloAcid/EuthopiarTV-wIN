package android.os

object SystemClock {
    private val start = System.nanoTime()
    @JvmStatic fun elapsedRealtime(): Long = (System.nanoTime() - start) / 1_000_000 + bootOffset
    @JvmStatic fun elapsedRealtimeNanos(): Long = System.nanoTime() - start + bootOffset * 1_000_000
    @JvmStatic fun uptimeMillis(): Long = elapsedRealtime()
    @JvmStatic fun currentThreadTimeMillis(): Long = elapsedRealtime()
    @JvmStatic fun sleep(ms: Long) = try { Thread.sleep(ms) } catch (_: InterruptedException) {}
    private const val bootOffset = 0L
}
