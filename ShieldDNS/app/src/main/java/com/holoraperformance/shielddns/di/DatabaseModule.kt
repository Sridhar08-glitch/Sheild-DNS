package com.holoraperformance.shielddns.di

import android.content.Context
import com.holoraperformance.shielddns.data.db.ShieldDatabase
import com.holoraperformance.shielddns.data.db.dao.BlacklistDao
import com.holoraperformance.shielddns.data.db.dao.BlockedDomainDao
import com.holoraperformance.shielddns.data.db.dao.BlocklistDao
import com.holoraperformance.shielddns.data.db.dao.FirewallDao
import com.holoraperformance.shielddns.data.db.dao.StatisticsDao
import com.holoraperformance.shielddns.data.db.dao.WhitelistDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Room wiring. The database is a singleton shared within a process; the `:vpn`
 * process gets its own instance, and WAL + multi-instance invalidation keep the
 * two consistent.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ShieldDatabase =
        ShieldDatabase.build(context)

    @Provides fun blocklistDao(db: ShieldDatabase): BlocklistDao = db.blocklistDao()
    @Provides fun blockedDomainDao(db: ShieldDatabase): BlockedDomainDao = db.blockedDomainDao()
    @Provides fun whitelistDao(db: ShieldDatabase): WhitelistDao = db.whitelistDao()
    @Provides fun blacklistDao(db: ShieldDatabase): BlacklistDao = db.blacklistDao()
    @Provides fun statisticsDao(db: ShieldDatabase): StatisticsDao = db.statisticsDao()
    @Provides fun firewallDao(db: ShieldDatabase): FirewallDao = db.firewallDao()
}
