package com.holoraperformance.shielddns.data.repository

import com.holoraperformance.shielddns.core.buffer.DnsResult
import com.holoraperformance.shielddns.data.db.entity.RuleCategory
import com.holoraperformance.shielddns.data.db.entity.StatisticsDailyEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-memory statistics accumulator. Individual DNS events are NEVER written to
 * Room; instead counters are incremented in memory and flushed as a daily delta
 * every 60s (and on service stop) by [StatisticsRepository].
 *
 * Top-blocked-domain tallies live only here (in memory) and feed the Statistics
 * screen — they are not persisted, consistent with the no-history policy.
 *
 * Lives in the `:vpn` process (the authority). The UI reads realtime values via
 * AIDL and historical aggregates from Room.
 */
@Singleton
class StatisticsCollector @Inject constructor() {

    private val queriesTotal = AtomicLong(0)
    private val queriesBlocked = AtomicLong(0)
    private val adsBlocked = AtomicLong(0)
    private val trackersBlocked = AtomicLong(0)
    private val malwareBlocked = AtomicLong(0)
    private val popundersBlocked = AtomicLong(0)
    private val threatsDetected = AtomicLong(0)
    private val dataSavedKb = AtomicLong(0)

    private val latencySum = AtomicLong(0)
    private val latencyCount = AtomicLong(0)

    // Live "today" totals for the dashboard (reset at local midnight rollover).
    private val blockedToday = AtomicLong(0)
    @Volatile private var todayDate = currentDate()

    private val topBlocked = ConcurrentHashMap<String, AtomicInteger>()

    /** Average bytes saved per blocked ad/tracker request (heuristic). */
    private val avgBlockedResponseKb = 4L

    fun record(domain: String, result: DnsResult, category: Int, latencyMs: Int) {
        rolloverIfNeeded()
        queriesTotal.incrementAndGet()
        if (latencyMs > 0) {
            latencySum.addAndGet(latencyMs.toLong())
            latencyCount.incrementAndGet()
        }
        when (result) {
            DnsResult.BLOCKED -> {
                queriesBlocked.incrementAndGet()
                blockedToday.incrementAndGet()
                dataSavedKb.addAndGet(avgBlockedResponseKb)
                when (category) {
                    RuleCategory.AD -> adsBlocked.incrementAndGet()
                    RuleCategory.TRACKER -> trackersBlocked.incrementAndGet()
                    RuleCategory.MALWARE, RuleCategory.PHISHING -> malwareBlocked.incrementAndGet()
                    RuleCategory.POPUNDER -> popundersBlocked.incrementAndGet()
                    RuleCategory.MINER -> threatsDetected.incrementAndGet()
                }
                topBlocked.computeIfAbsent(domain) { AtomicInteger(0) }.incrementAndGet()
            }
            DnsResult.QUARANTINED, DnsResult.SERVFAIL -> {
                threatsDetected.incrementAndGet()
                blockedToday.incrementAndGet()
                topBlocked.computeIfAbsent(domain) { AtomicInteger(0) }.incrementAndGet()
            }
            DnsResult.ALLOWED -> { /* counted in total only */ }
        }
    }

    fun blockedTodayCount(): Long {
        rolloverIfNeeded()
        return blockedToday.get()
    }

    fun totalQueries(): Long = queriesTotal.get()

    fun avgLatencyMs(): Int {
        val c = latencyCount.get()
        return if (c == 0L) 0 else (latencySum.get() / c).toInt()
    }

    /** Top blocked domains (in-memory), highest first. */
    fun topBlocked(limit: Int): List<Pair<String, Int>> =
        topBlocked.entries
            .map { it.key to it.value.get() }
            .sortedByDescending { it.second }
            .take(limit)

    /**
     * Drain accumulated counters into a daily delta and reset them. The
     * blockedToday live counter and topBlocked map are intentionally preserved
     * (they back the UI for the current session/day).
     */
    fun drainDelta(): StatisticsDailyEntity {
        val delta = StatisticsDailyEntity(
            date = currentDate(),
            queriesTotal = queriesTotal.getAndSet(0),
            queriesBlocked = queriesBlocked.getAndSet(0),
            adsBlocked = adsBlocked.getAndSet(0),
            trackersBlocked = trackersBlocked.getAndSet(0),
            malwareBlocked = malwareBlocked.getAndSet(0),
            popundersBlocked = popundersBlocked.getAndSet(0),
            threatsDetected = threatsDetected.getAndSet(0),
            dataSavedKb = dataSavedKb.getAndSet(0),
            avgLatencyMs = avgLatencyMs(),
        )
        latencySum.set(0)
        latencyCount.set(0)
        return delta
    }

    private fun rolloverIfNeeded() {
        val today = currentDate()
        if (today != todayDate) {
            synchronized(this) {
                if (today != todayDate) {
                    todayDate = today
                    blockedToday.set(0)
                    topBlocked.clear()
                }
            }
        }
    }

    fun reset() {
        queriesTotal.set(0); queriesBlocked.set(0); adsBlocked.set(0)
        trackersBlocked.set(0); malwareBlocked.set(0); popundersBlocked.set(0)
        threatsDetected.set(0); dataSavedKb.set(0)
        latencySum.set(0); latencyCount.set(0); blockedToday.set(0)
        topBlocked.clear()
    }

    companion object {
        private val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fun currentDate(): String = fmt.format(Date())
    }
}
