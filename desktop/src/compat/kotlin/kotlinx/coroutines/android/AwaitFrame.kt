package kotlinx.coroutines.android

/** Desktop: waits roughly one display frame. */
suspend fun awaitFrame(): Long {
    kotlinx.coroutines.delay(16)
    return System.nanoTime()
}
