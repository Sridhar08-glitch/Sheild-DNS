package com.holoraperformance.shielddns.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entities. Per the privacy policy, Room only ever stores: blocklist
 * metadata, the raw blocked-domain lists (for rebuilding the in-memory Trie),
 * the user's whitelist/blacklist, daily statistics AGGREGATES, and per-app
 * firewall rules. It NEVER stores DNS query logs, domain history, or any
 * browsing data.
 */

/** Rule category codes shared across entities. */
object RuleCategory {
    const val AD = 0
    const val TRACKER = 1
    const val MALWARE = 2
    const val PHISHING = 3
    const val MINER = 4
    const val POPUNDER = 5
}

@Entity(tableName = "blocklists")
data class BlocklistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val enabled: Boolean,
    val lastUpdated: Long,
    val domainCount: Int,
    val checksum: String,
    val updateIntervalHours: Int,
    val isBuiltin: Boolean,
)

@Entity(
    tableName = "blocked_domains",
    foreignKeys = [
        ForeignKey(
            entity = BlocklistEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["domain"], unique = true),
        Index(value = ["listId"]),
        Index(value = ["category"])
    ]
)
data class BlockedDomainEntity(
    @PrimaryKey val domainHash: Long,
    val domain: String,
    val listId: String,
    val ruleType: Int,
    val category: Int,
    val addedAt: Long,
)

@Entity(
    tableName = "whitelist",
    indices = [Index(value = ["domain"], unique = true)]
)
data class WhitelistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    val listType: Int,
    val notes: String?,
    val createdAt: Long,
    val expiresAt: Long?,
    val appUid: Int?,
)

@Entity(
    tableName = "blacklist",
    indices = [Index(value = ["domain"], unique = true)]
)
data class BlacklistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    val source: String,
    val notes: String?,
    val createdAt: Long,
    val riskScore: Int,
)

@Entity(tableName = "statistics_daily")
data class StatisticsDailyEntity(
    @PrimaryKey val date: String, // "YYYY-MM-DD"
    val queriesTotal: Long,
    val queriesBlocked: Long,
    val adsBlocked: Long,
    val trackersBlocked: Long,
    val malwareBlocked: Long,
    val popundersBlocked: Long,
    val threatsDetected: Long,
    val dataSavedKb: Long,
    val avgLatencyMs: Int,
)

@Entity(tableName = "firewall_rules")
data class FirewallRuleEntity(
    @PrimaryKey val appUid: Int,
    val packageName: String,
    val appName: String,
    val blockWifi: Boolean,
    val blockMobile: Boolean,
    val blockRoaming: Boolean,
    val blockBackground: Boolean,
    val updatedAt: Long,
)
