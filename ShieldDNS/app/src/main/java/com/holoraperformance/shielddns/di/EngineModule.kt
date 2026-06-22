package com.holoraperformance.shielddns.di

import com.holoraperformance.shielddns.core.buffer.RollingDnsBuffer
import com.holoraperformance.shielddns.core.buffer.SeenBeforeCache
import com.holoraperformance.shielddns.core.matcher.DomainMatcher
import com.holoraperformance.shielddns.core.reputation.ReputationScorer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Process-singletons that make up the live blocking engine. Within the `:vpn`
 * process these are the authoritative instances driving DNS decisions; the main
 * (UI) process also gets instances but interacts with the engine via AIDL.
 */
@Module
@InstallIn(SingletonComponent::class)
object EngineModule {

    @Provides @Singleton
    fun provideRollingBuffer(): RollingDnsBuffer = RollingDnsBuffer()

    @Provides @Singleton
    fun provideSeenBeforeCache(): SeenBeforeCache = SeenBeforeCache()

    @Provides @Singleton
    fun provideReputationScorer(): ReputationScorer = ReputationScorer()

    @Provides @Singleton
    fun provideDomainMatcher(): DomainMatcher = DomainMatcher()
}
