package android.os

import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import javax.swing.SwingUtilities

/** A Looper is an executor: the main looper is the Swing/Compose UI thread. */
class Looper private constructor(internal val executor: ScheduledExecutorService?, val thread: Thread?) {
    fun quit() { executor?.shutdownNow() }
    fun quitSafely() { executor?.shutdown() }
    fun isCurrentThread(): Boolean = if (executor == null) SwingUtilities.isEventDispatchThread() else Thread.currentThread() == thread

    companion object {
        private val main = Looper(null, null)
        private val local = ThreadLocal<Looper?>()
        @JvmStatic fun getMainLooper(): Looper = main
        @JvmStatic fun myLooper(): Looper? = if (SwingUtilities.isEventDispatchThread()) main else local.get()
        @JvmStatic fun prepare() {}
        @JvmStatic fun loop() {}
        internal fun background(name: String): Looper {
            val holder = arrayOfNulls<Thread>(1)
            val ex = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, name).apply { isDaemon = true; holder[0] = this } }
            ex.submit {}.get()
            return Looper(ex, holder[0]).also { lp -> ex.execute { local.set(lp) } }
        }
        private val timer: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "main-looper-timer").apply { isDaemon = true } }
        internal fun schedule(looper: Looper, r: Runnable, delayMs: Long): ScheduledFuture<*>? {
            val ex = looper.executor
            return if (ex == null) {
                if (delayMs <= 0) { SwingUtilities.invokeLater(r); null }
                else timer.schedule({ SwingUtilities.invokeLater(r) }, delayMs, TimeUnit.MILLISECONDS)
            } else ex.schedule(r, delayMs.coerceAtLeast(0), TimeUnit.MILLISECONDS)
        }
    }
}

open class Handler @JvmOverloads constructor(val looper: Looper = Looper.myLooper() ?: Looper.getMainLooper(), private val callback: Callback? = null) {
    fun interface Callback { fun handleMessage(msg: Message): Boolean }
    private val pending = java.util.concurrent.ConcurrentHashMap<Any, MutableList<ScheduledFuture<*>?>>()
    private val tokenless = Any()

    fun post(r: Runnable): Boolean = postDelayed(r, 0)
    fun postDelayed(r: Runnable, delayMillis: Long): Boolean {
        val wrapped = Runnable { try { r.run() } finally { pending[r]?.clear() } }
        pending.getOrPut(r) { java.util.Collections.synchronizedList(mutableListOf()) }.add(Looper.schedule(looper, wrapped, delayMillis))
        return true
    }
    fun postAtFrontOfQueue(r: Runnable) = post(r)
    fun removeCallbacks(r: Runnable) { pending.remove(r)?.forEach { it?.cancel(false) } }
    fun removeCallbacksAndMessages(token: Any?) { pending.values.forEach { l -> l.forEach { it?.cancel(false) } }; pending.clear() }
    fun sendEmptyMessage(what: Int): Boolean = sendMessage(Message.obtain().also { it.what = what })
    fun sendEmptyMessageDelayed(what: Int, delay: Long): Boolean = postDelayed({ dispatch(Message.obtain().also { it.what = what }) }, delay)
    fun sendMessage(msg: Message): Boolean = post { dispatch(msg) }
    fun obtainMessage(what: Int): Message = Message.obtain().also { it.what = what; it.target = this }
    fun removeMessages(what: Int) {}
    fun hasMessages(what: Int): Boolean = false
    private fun dispatch(msg: Message) { if (callback?.handleMessage(msg) != true) handleMessage(msg) }
    open fun handleMessage(msg: Message) {}
}

class Message {
    @JvmField var what: Int = 0
    @JvmField var arg1: Int = 0
    @JvmField var arg2: Int = 0
    @JvmField var obj: Any? = null
    var target: Handler? = null
    fun sendToTarget() { target?.sendMessage(this) }
    companion object { @JvmStatic fun obtain(): Message = Message() }
}

open class HandlerThread(name: String, priority: Int = 0) : Thread(name) {
    private var lp: Looper? = null
    @Synchronized override fun start() { lp = Looper.background(name); }
    val looper: Looper get() = lp ?: Looper.background(name).also { lp = it }
    fun quit(): Boolean { lp?.quit(); return true }
    fun quitSafely(): Boolean { lp?.quitSafely(); return true }
}

object Process {
    const val THREAD_PRIORITY_BACKGROUND = 10
    const val THREAD_PRIORITY_DEFAULT = 0
    const val THREAD_PRIORITY_URGENT_AUDIO = -19
    const val THREAD_PRIORITY_DISPLAY = -4
    @JvmStatic fun myPid(): Int = ProcessHandle.current().pid().toInt()
    @JvmStatic fun setThreadPriority(p: Int) {}
    @JvmStatic fun setThreadPriority(tid: Int, p: Int) {}
    @JvmStatic fun myTid(): Int = Thread.currentThread().id.toInt()
    @JvmStatic fun killProcess(pid: Int) { kotlin.system.exitProcess(0) }
}
