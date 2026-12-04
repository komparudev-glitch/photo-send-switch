package app.photosendswitch

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.provider.MediaStore
import kotlin.concurrent.thread

/** 写真が増えたときと，15分ごと(取りこぼし対策と削除)に動く． */
class SyncJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        thread {
            Syncer.run(applicationContext)
            jobFinished(params, false)
            // 写真の追加を待つジョブは1回きりなので，予約し直す
            schedule(applicationContext, rearm = params.jobId == ON_CHANGE)
        }
        return true
    }

    override fun onStopJob(params: JobParameters) = true

    companion object {
        private const val ON_CHANGE = 1
        private const val PERIODIC = 2

        /** rearm: 実行し終えたばかりのジョブは「予約中」に見えることがあるので，強制的に予約し直す． */
        fun schedule(context: Context, rearm: Boolean = false) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            val service = ComponentName(context, SyncJob::class.java)

            if (rearm || scheduler.getPendingJob(ON_CHANGE) == null) {
                val trigger = JobInfo.TriggerContentUri(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS,
                )
                scheduler.schedule(
                    JobInfo.Builder(ON_CHANGE, service)
                        .addTriggerContentUri(trigger)
                        .setTriggerContentUpdateDelay(3_000)
                        .setTriggerContentMaxDelay(15_000)
                        .build()
                )
            }
            if (scheduler.getPendingJob(PERIODIC) == null) {
                scheduler.schedule(
                    JobInfo.Builder(PERIODIC, service)
                        .setPeriodic(15 * 60 * 1000L)
                        .setPersisted(true)
                        .build()
                )
            }
        }
    }
}
