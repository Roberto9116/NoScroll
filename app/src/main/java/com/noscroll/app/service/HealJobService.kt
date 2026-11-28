package com.noscroll.app.service

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log

class HealJobService : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        Thread {
            runCatching { AccessibilityHealer.ensureAliveBlocking(this) }
            jobFinished(params, false)
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}

object HealScheduler {
    private const val JOB_ID = 20051
    private const val TAG = "NoScrollHeal"

    fun schedule(context: Context) {
        runCatching {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            if (scheduler.getPendingJob(JOB_ID) != null) return
            val job = JobInfo.Builder(
                JOB_ID,
                ComponentName(context, HealJobService::class.java)
            )
                .setPeriodic(15 * 60 * 1000L)
                .setPersisted(true)
                .build()
            scheduler.schedule(job)
        }.onFailure {
            Log.w(TAG, "schedule failed", it)
        }
    }
}
