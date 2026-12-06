package android.util

object Log {
    const val VERBOSE = 2; const val DEBUG = 3; const val INFO = 4; const val WARN = 5; const val ERROR = 6; const val ASSERT = 7
    @Volatile var minLevel: Int = if (System.getProperty("euthopiar.debug") == "true") VERBOSE else INFO

    private fun out(level: Int, tag: String?, msg: String?, tr: Throwable? = null): Int {
        if (level < minLevel) return 0
        val l = when (level) { VERBOSE -> "V"; DEBUG -> "D"; INFO -> "I"; WARN -> "W"; ERROR -> "E"; else -> "A" }
        val stream = if (level >= WARN) System.err else System.out
        stream.println("$l/$tag: $msg")
        tr?.printStackTrace(stream)
        return 0
    }
    @JvmStatic fun v(tag: String?, msg: String) = out(VERBOSE, tag, msg)
    @JvmStatic fun v(tag: String?, msg: String?, tr: Throwable?) = out(VERBOSE, tag, msg, tr)
    @JvmStatic fun d(tag: String?, msg: String) = out(DEBUG, tag, msg)
    @JvmStatic fun d(tag: String?, msg: String?, tr: Throwable?) = out(DEBUG, tag, msg, tr)
    @JvmStatic fun i(tag: String?, msg: String) = out(INFO, tag, msg)
    @JvmStatic fun i(tag: String?, msg: String?, tr: Throwable?) = out(INFO, tag, msg, tr)
    @JvmStatic fun w(tag: String?, msg: String) = out(WARN, tag, msg)
    @JvmStatic fun w(tag: String?, msg: String?, tr: Throwable?) = out(WARN, tag, msg, tr)
    @JvmStatic fun w(tag: String?, tr: Throwable?) = out(WARN, tag, tr?.message, tr)
    @JvmStatic fun e(tag: String?, msg: String) = out(ERROR, tag, msg)
    @JvmStatic fun e(tag: String?, msg: String?, tr: Throwable?) = out(ERROR, tag, msg, tr)
    @JvmStatic fun wtf(tag: String?, msg: String?) = out(ASSERT, tag, msg)
    @JvmStatic fun isLoggable(tag: String?, level: Int) = level >= minLevel
    @JvmStatic fun getStackTraceString(tr: Throwable?): String = tr?.stackTraceToString().orEmpty()
}
