package android.app.job

import android.content.ComponentName
import android.os.PersistableBundle

class JobInfo private constructor(val id: Int, val service: ComponentName, val extras: PersistableBundle) {
    class Builder(private val id: Int, private val service: ComponentName) {
        private var extras = PersistableBundle()
        fun setRequiredNetworkType(t: Int) = this
        fun setPersisted(b: Boolean) = this
        fun setExtras(e: PersistableBundle) = apply { extras = e }
        fun setUserInitiated(b: Boolean) = this
        fun setEstimatedNetworkBytes(a: Long, b: Long) = this
        fun setBackoffCriteria(ms: Long, policy: Int) = this
        fun setRequiresCharging(b: Boolean) = this
        fun setRequiresStorageNotLow(b: Boolean) = this
        fun setMinimumLatency(ms: Long) = this
        fun setOverrideDeadline(ms: Long) = this
        fun build() = JobInfo(id, service, extras)
    }
    companion object { const val NETWORK_TYPE_ANY = 1; const val NETWORK_TYPE_UNMETERED = 2; const val NETWORK_TYPE_NONE = 0; const val BACKOFF_POLICY_EXPONENTIAL = 1; const val BACKOFF_POLICY_LINEAR = 0; const val NETWORK_BYTES_UNKNOWN = -1 }
}

class JobParameters internal constructor(val jobId: Int, val extras: PersistableBundle) {
    /** Desktop jobs are only stopped by the user (pause / cancel) or app exit. */
    val stopReason: Int get() = STOP_REASON_USER
    companion object { const val STOP_REASON_UNDEFINED = 0; const val STOP_REASON_CANCELLED_BY_APP = 1; const val STOP_REASON_USER = 13 }
}

abstract class JobService : android.app.Service() {
    abstract fun onStartJob(params: JobParameters): Boolean
    abstract fun onStopJob(params: JobParameters): Boolean
    fun jobFinished(params: JobParameters, reschedule: Boolean) {}
    fun setNotification(params: JobParameters, id: Int, n: android.app.Notification, policy: Int) {
        com.euthopiar.desktop.compat.DesktopPlatform.onNotification(id, n)
    }
    companion object { const val JOB_END_NOTIFICATION_POLICY_DETACH = 0; const val JOB_END_NOTIFICATION_POLICY_REMOVE = 1 }
    open fun onNetworkChanged(params: JobParameters) {}
}

/** Jobs run immediately on a background thread on desktop. */
class JobScheduler {
    private val jobs = java.util.concurrent.ConcurrentHashMap<Int, JobInfo>()
    fun schedule(job: JobInfo): Int {
        jobs[job.id] = job
        Thread {
            runCatching {
                val svc = Class.forName(job.service.className).getDeclaredConstructor().newInstance() as JobService
                svc.onCreate()
                svc.onStartJob(JobParameters(job.id, job.extras))
            }.onFailure { it.printStackTrace() }
        }.apply { isDaemon = true; name = "job-${job.id}" }.start()
        return RESULT_SUCCESS
    }
    fun cancel(id: Int) { jobs.remove(id) }
    fun cancelAll() { jobs.clear() }
    fun getPendingJob(id: Int): JobInfo? = jobs[id]
    val allPendingJobs: List<JobInfo> get() = jobs.values.toList()
    companion object { const val RESULT_SUCCESS = 1; const val RESULT_FAILURE = 0 }
}
