package com.holoraperformance.shielddns.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.holoraperformance.shielddns.data.repository.StatisticsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Nightly housekeeping for statistics. The live counters are flushed continuously
 * by the VPN service every 60s; this worker mainly purges very old daily rows so
 * the table stays small. No DNS log data is ever involved.
 */
@HiltWorker
class StatisticsAggregateWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val statsRepo: StatisticsRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            // Ensure the in-memory delta is committed.
            statsRepo.flush()
            // Keep ~400 days of aggregates.
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -400) }
            val cutoff = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
            statsRepo.purgeOlderThan(cutoff)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
