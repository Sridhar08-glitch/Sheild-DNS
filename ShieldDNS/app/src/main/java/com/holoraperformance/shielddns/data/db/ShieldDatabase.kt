package com.holoraperformance.shielddns.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.holoraperformance.shielddns.data.db.dao.BlacklistDao
import com.holoraperformance.shielddns.data.db.dao.BlockedDomainDao
import com.holoraperformance.shielddns.data.db.dao.BlocklistDao
import com.holoraperformance.shielddns.data.db.dao.FirewallDao
import com.holoraperformance.shielddns.data.db.dao.StatisticsDao
import com.holoraperformance.shielddns.data.db.dao.WhitelistDao
import com.holoraperformance.shielddns.data.db.entity.BlacklistEntity
import com.holoraperformance.shielddns.data.db.entity.BlockedDomainEntity
import com.holoraperformance.shielddns.data.db.entity.BlocklistEntity
import com.holoraperformance.shielddns.data.db.entity.FirewallRuleEntity
import com.holoraperformance.shielddns.data.db.entity.StatisticsDailyEntity
import com.holoraperformance.shielddns.data.db.entity.WhitelistEntity

@Database(
    entities = [
        BlocklistEntity::class,
        BlockedDomainEntity::class,
        WhitelistEntity::class,
        BlacklistEntity::class,
        StatisticsDailyEntity::class,
        FirewallRuleEntity::class,
    ],
    version = 1,
    // Schema JSON export is disabled at v1 (no migrations yet). When the first
    // migration lands, flip this to true and add the Room schema directory via
    // `room { schemaDirectory("$projectDir/schemas") }` in app/build.gradle.kts.
    exportSchema = false,
)
abstract class ShieldDatabase : RoomDatabase() {
    abstract fun blocklistDao(): BlocklistDao
    abstract fun blockedDomainDao(): BlockedDomainDao
    abstract fun whitelistDao(): WhitelistDao
    abstract fun blacklistDao(): BlacklistDao
    abstract fun statisticsDao(): StatisticsDao
    abstract fun firewallDao(): FirewallDao

    companion object {
        const val DB_NAME = "shielddns.db"

        /**
         * Build the database in WAL journal mode so the main process and the
         * `:vpn` process can read/write concurrently and safely. We also enable
         * multi-instance invalidation so a write in one process invalidates
         * Room's cache in the other.
         *
         * Migrations are registered as they are added (none yet at v1). When a
         * v2 schema lands, add a `Migration(1, 2)` here — `fallbackToDestructive`
         * is intentionally NOT enabled, so a missing migration fails loudly in
         * development rather than silently dropping user rules.
         */
        fun build(context: Context): ShieldDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                ShieldDatabase::class.java,
                DB_NAME
            )
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .enableMultiInstanceInvalidation()
                .addCallback(object : Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        db.execSQL("PRAGMA foreign_keys = ON")
                        db.execSQL("PRAGMA synchronous = NORMAL")
                    }
                })
                .build()
        }
    }
}
