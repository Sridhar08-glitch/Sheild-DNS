package com.sridhar.shielddns.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.sridhar.shielddns.util.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Enqueues the periodic background jobs with their constraints. */
@Singleton
class WorkScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun scheduleAll() {
        scheduleBlocklistUpdates()
        scheduleStatsAggregation()
    }

    fun scheduleBlocklistUpdates() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_ROAMING)
            .setRequiresBatteryNotLow(true)
            .setRequiresStorageNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<BlocklistUpdateWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            Constants.WORK_BLOCKLIST_UPDATE,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun scheduleStatsAggregation() {
        val request = PeriodicWorkRequestBuilder<StatisticsAggregateWorker>(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            Constants.WORK_STATS_AGGREGATE,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    /** Trigger an immediate one-off blocklist refresh (manual "Update now"). */
    fun runBlocklistUpdateNow() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = androidx.work.OneTimeWorkRequestBuilder<BlocklistUpdateWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            Constants.WORK_BLOCKLIST_UPDATE + "_oneshot",
            androidx.work.ExistingWorkPolicy.KEEP,
            request
        )
    }

    /**
     * Triggered at startup when bundled assets are missing or any enabled list has
     * 0 domains. Uses only CONNECTED (no battery/storage constraints) so lists load
     * on first launch regardless of battery state — blocking coverage is worthless
     * with an empty blocklist. The periodic job still runs under full constraints.
     */
    fun runFirstLaunchDownload() {
        android.util.Log.w("WorkScheduler",
            "SHIELD-DNS: Scheduling first-launch blocklist download — " +
            "lists are empty and the app has severely reduced blocking coverage.")
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = androidx.work.OneTimeWorkRequestBuilder<BlocklistUpdateWorker>()
            .setConstraints(constraints)
            .setExpedited(androidx.work.OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            Constants.WORK_BLOCKLIST_UPDATE + "_firstlaunch",
            androidx.work.ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
