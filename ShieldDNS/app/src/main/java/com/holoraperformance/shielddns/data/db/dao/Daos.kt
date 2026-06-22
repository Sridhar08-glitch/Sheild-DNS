package com.holoraperformance.shielddns.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.holoraperformance.shielddns.data.db.entity.BlacklistEntity
import com.holoraperformance.shielddns.data.db.entity.BlockedDomainEntity
import com.holoraperformance.shielddns.data.db.entity.BlocklistEntity
import com.holoraperformance.shielddns.data.db.entity.FirewallRuleEntity
import com.holoraperformance.shielddns.data.db.entity.StatisticsDailyEntity
import com.holoraperformance.shielddns.data.db.entity.WhitelistEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BlocklistDao {
    @Query("SELECT * FROM blocklists ORDER BY isBuiltin DESC, name ASC")
    fun observeAll(): Flow<List<BlocklistEntity>>

    @Query("SELECT * FROM blocklists")
    suspend fun getAll(): List<BlocklistEntity>

    @Query("SELECT * FROM blocklists WHERE enabled = 1")
    suspend fun getEnabled(): List<BlocklistEntity>

    @Query("SELECT * FROM blocklists WHERE id = :id")
    suspend fun getById(id: String): BlocklistEntity?

    @Upsert
    suspend fun upsert(list: BlocklistEntity)

    @Upsert
    suspend fun upsertAll(lists: List<BlocklistEntity>)

    @Query("UPDATE blocklists SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("UPDATE blocklists SET lastUpdated = :ts, domainCount = :count, checksum = :checksum WHERE id = :id")
    suspend fun markUpdated(id: String, ts: Long, count: Int, checksum: String)

    @Query("DELETE FROM blocklists WHERE id = :id AND isBuiltin = 0")
    suspend fun deleteCustom(id: String)
}

@Dao
interface BlockedDomainDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(domains: List<BlockedDomainEntity>)

    @Query("DELETE FROM blocked_domains WHERE listId = :listId")
    suspend fun deleteForList(listId: String)

    @Query("SELECT domain FROM blocked_domains WHERE listId IN (:listIds)")
    suspend fun getDomainsForLists(listIds: List<String>): List<String>

    /** Stream domains for the enabled lists in pages to bound memory at rebuild. */
    @Query("SELECT domain FROM blocked_domains WHERE listId IN (:listIds) LIMIT :limit OFFSET :offset")
    suspend fun getDomainsPaged(listIds: List<String>, limit: Int, offset: Int): List<String>

    @Query("SELECT COUNT(*) FROM blocked_domains WHERE listId = :listId")
    suspend fun countForList(listId: String): Int

    @Query("SELECT COUNT(*) FROM blocked_domains")
    suspend fun countAll(): Int

    /** Replace a list's domains atomically. */
    @Transaction
    suspend fun replaceListDomains(listId: String, domains: List<BlockedDomainEntity>) {
        deleteForList(listId)
        // Chunk to keep individual statements within SQLite variable limits.
        domains.chunked(2000).forEach { insertAll(it) }
    }
}

@Dao
interface WhitelistDao {
    @Query("SELECT * FROM whitelist ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<WhitelistEntity>>

    @Query("SELECT * FROM whitelist")
    suspend fun getAll(): List<WhitelistEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: WhitelistEntity): Long

    @Query("DELETE FROM whitelist WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM whitelist WHERE domain = :domain")
    suspend fun deleteByDomain(domain: String)

    @Query("DELETE FROM whitelist WHERE expiresAt IS NOT NULL AND expiresAt < :now")
    suspend fun deleteExpired(now: Long): Int
}

@Dao
interface BlacklistDao {
    @Query("SELECT * FROM blacklist ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BlacklistEntity>>

    @Query("SELECT * FROM blacklist")
    suspend fun getAll(): List<BlacklistEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: BlacklistEntity): Long

    @Query("DELETE FROM blacklist WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM blacklist WHERE domain = :domain")
    suspend fun deleteByDomain(domain: String)
}

@Dao
interface StatisticsDao {
    @Query("SELECT * FROM statistics_daily ORDER BY date DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<StatisticsDailyEntity>>

    @Query("SELECT * FROM statistics_daily WHERE date BETWEEN :from AND :to ORDER BY date ASC")
    suspend fun getRange(from: String, to: String): List<StatisticsDailyEntity>

    @Query("SELECT * FROM statistics_daily WHERE date = :date")
    suspend fun getForDate(date: String): StatisticsDailyEntity?

    @Upsert
    suspend fun upsert(entity: StatisticsDailyEntity)

    /** Add deltas into an existing day row (or create it), in one transaction. */
    @Transaction
    suspend fun accumulate(delta: StatisticsDailyEntity) {
        val existing = getForDate(delta.date)
        if (existing == null) {
            upsert(delta)
        } else {
            upsert(
                existing.copy(
                    queriesTotal = existing.queriesTotal + delta.queriesTotal,
                    queriesBlocked = existing.queriesBlocked + delta.queriesBlocked,
                    adsBlocked = existing.adsBlocked + delta.adsBlocked,
                    trackersBlocked = existing.trackersBlocked + delta.trackersBlocked,
                    malwareBlocked = existing.malwareBlocked + delta.malwareBlocked,
                    popundersBlocked = existing.popundersBlocked + delta.popundersBlocked,
                    threatsDetected = existing.threatsDetected + delta.threatsDetected,
                    dataSavedKb = existing.dataSavedKb + delta.dataSavedKb,
                    // Weighted-ish average; good enough for a display metric.
                    avgLatencyMs = if (delta.avgLatencyMs > 0)
                        (existing.avgLatencyMs + delta.avgLatencyMs) / 2 else existing.avgLatencyMs
                )
            )
        }
    }

    @Query("DELETE FROM statistics_daily WHERE date < :olderThan")
    suspend fun purgeOlderThan(olderThan: String)
}

@Dao
interface FirewallDao {
    @Query("SELECT * FROM firewall_rules ORDER BY appName ASC")
    fun observeAll(): Flow<List<FirewallRuleEntity>>

    @Query("SELECT * FROM firewall_rules")
    suspend fun getAll(): List<FirewallRuleEntity>

    @Query("SELECT * FROM firewall_rules WHERE appUid = :uid")
    suspend fun getForUid(uid: Int): FirewallRuleEntity?

    @Upsert
    suspend fun upsert(rule: FirewallRuleEntity)

    @Update
    suspend fun update(rule: FirewallRuleEntity)

    @Query("DELETE FROM firewall_rules WHERE appUid = :uid")
    suspend fun delete(uid: Int)
}
