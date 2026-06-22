package com.holoraperformance.shielddns.data.repository

import com.holoraperformance.shielddns.data.db.dao.StatisticsDao
import com.holoraperformance.shielddns.data.db.entity.StatisticsDailyEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bridges the in-memory [StatisticsCollector] to the Room daily-aggregate table.
 * The VPN engine calls [flush] on a 60s cadence and on stop; the UI observes
 * [observeRecent] for the Statistics screen charts.
 */
@Singleton
class StatisticsRepository @Inject constructor(
    private val dao: StatisticsDao,
    private val collector: StatisticsCollector,
) {
    fun observeRecent(days: Int): Flow<List<StatisticsDailyEntity>> = dao.observeRecent(days)

    suspend fun getRange(fromDate: String, toDate: String): List<StatisticsDailyEntity> =
        dao.getRange(fromDate, toDate)

    /** Accumulate the current in-memory delta into today's row. Idempotent-safe. */
    suspend fun flush() {
        val delta = collector.drainDelta()
        // Skip a no-op write when nothing happened since the last flush.
        if (delta.queriesTotal == 0L && delta.queriesBlocked == 0L && delta.threatsDetected == 0L) return
        dao.accumulate(delta)
    }

    suspend fun purgeOlderThan(date: String) = dao.purgeOlderThan(date)
}
