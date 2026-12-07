// Desktop override: identical to core/.../JsRuntime.kt except for the evaluation timeout.
package com.euthopiar.core.js

import android.os.Process
import com.dokar.quickjs.QuickJs
import com.dokar.quickjs.quickJs
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import java.util.concurrent.Executors
import kotlin.concurrent.Volatile
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.coroutineContext

val MAX_CONCURRENT_PLUGINS: Int =
    Runtime.getRuntime().availableProcessors().coerceIn(3, 5)
const val PLUGIN_TIMEOUT_MS = 25_000L

val pluginDispatcher: CoroutineDispatcher =
    Executors.newFixedThreadPool(MAX_CONCURRENT_PLUGINS) { runnable ->
        Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            runnable.run()
        }, "plugin-worker").apply {
            isDaemon = true
            priority = (Thread.MIN_PRIORITY + 1).coerceAtMost(Thread.NORM_PRIORITY)
        }
    }.asCoroutineDispatcher()

class JsRuntime {
    suspend fun <T> use(
        timeoutMs: Long = PLUGIN_TIMEOUT_MS,
        block: suspend QuickJs.() -> T
    ): T {
        val dispatcher = (coroutineContext[ContinuationInterceptor] as? CoroutineDispatcher)
            ?: pluginDispatcher
        // quickjs-kt's JVM artifact has no evaluation timeout; bound the whole call instead.
        return kotlinx.coroutines.withTimeout(timeoutMs) {
            quickJs(dispatcher) {
                block()
            }
        }
    }

    companion object {
        @Volatile
        private var cachedPolyfillBytecode: ByteArray? = null

        @Volatile
        private var cachedCallBytecode: ByteArray? = null

        @Volatile
        private var cachedSettingsCallBytecode: ByteArray? = null

        fun polyfillBytecode(runtime: QuickJs): ByteArray =
            cachedPolyfillBytecode ?: runtime.compile(JsBindings.staticPolyfillCode, "polyfill.js", false).also {
                cachedPolyfillBytecode = it
            }

        fun callBytecode(runtime: QuickJs): ByteArray =
            cachedCallBytecode ?: runtime.compile(JsBindings.staticCallCode, "call.js", false).also {
                cachedCallBytecode = it
            }

        fun settingsCallBytecode(runtime: QuickJs): ByteArray =
            cachedSettingsCallBytecode
                ?: runtime.compile(JsBindings.staticSettingsCallCode, "settings-call.js", false).also {
                    cachedSettingsCallBytecode = it
                }
    }
}
