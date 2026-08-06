package com.sridhar.shielddns.service;

import com.sridhar.shielddns.core.buffer.RollingDnsBuffer;
import com.sridhar.shielddns.core.buffer.SeenBeforeCache;
import com.sridhar.shielddns.core.matcher.DomainMatcher;
import com.sridhar.shielddns.core.reputation.ReputationScorer;
import com.sridhar.shielddns.data.repository.BlacklistRepository;
import com.sridhar.shielddns.data.repository.BlocklistRepository;
import com.sridhar.shielddns.data.repository.FirewallRepository;
import com.sridhar.shielddns.data.repository.SettingsRepository;
import com.sridhar.shielddns.data.repository.StatisticsCollector;
import com.sridhar.shielddns.data.repository.StatisticsRepository;
import com.sridhar.shielddns.data.repository.WhitelistRepository;
import com.sridhar.shielddns.worker.WorkScheduler;
import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.QualifierMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@QualifierMetadata
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation"
})
public final class ShieldVpnService_MembersInjector implements MembersInjector<ShieldVpnService> {
  private final Provider<DomainMatcher> matcherProvider;

  private final Provider<RollingDnsBuffer> bufferProvider;

  private final Provider<SeenBeforeCache> seenCacheProvider;

  private final Provider<ReputationScorer> scorerProvider;

  private final Provider<StatisticsCollector> statsProvider;

  private final Provider<BlocklistRepository> blocklistRepoProvider;

  private final Provider<WhitelistRepository> whitelistRepoProvider;

  private final Provider<BlacklistRepository> blacklistRepoProvider;

  private final Provider<FirewallRepository> firewallRepoProvider;

  private final Provider<SettingsRepository> settingsRepoProvider;

  private final Provider<StatisticsRepository> statsRepoProvider;

  private final Provider<WorkScheduler> workSchedulerProvider;

  public ShieldVpnService_MembersInjector(Provider<DomainMatcher> matcherProvider,
      Provider<RollingDnsBuffer> bufferProvider, Provider<SeenBeforeCache> seenCacheProvider,
      Provider<ReputationScorer> scorerProvider, Provider<StatisticsCollector> statsProvider,
      Provider<BlocklistRepository> blocklistRepoProvider,
      Provider<WhitelistRepository> whitelistRepoProvider,
      Provider<BlacklistRepository> blacklistRepoProvider,
      Provider<FirewallRepository> firewallRepoProvider,
      Provider<SettingsRepository> settingsRepoProvider,
      Provider<StatisticsRepository> statsRepoProvider,
      Provider<WorkScheduler> workSchedulerProvider) {
    this.matcherProvider = matcherProvider;
    this.bufferProvider = bufferProvider;
    this.seenCacheProvider = seenCacheProvider;
    this.scorerProvider = scorerProvider;
    this.statsProvider = statsProvider;
    this.blocklistRepoProvider = blocklistRepoProvider;
    this.whitelistRepoProvider = whitelistRepoProvider;
    this.blacklistRepoProvider = blacklistRepoProvider;
    this.firewallRepoProvider = firewallRepoProvider;
    this.settingsRepoProvider = settingsRepoProvider;
    this.statsRepoProvider = statsRepoProvider;
    this.workSchedulerProvider = workSchedulerProvider;
  }

  public static MembersInjector<ShieldVpnService> create(Provider<DomainMatcher> matcherProvider,
      Provider<RollingDnsBuffer> bufferProvider, Provider<SeenBeforeCache> seenCacheProvider,
      Provider<ReputationScorer> scorerProvider, Provider<StatisticsCollector> statsProvider,
      Provider<BlocklistRepository> blocklistRepoProvider,
      Provider<WhitelistRepository> whitelistRepoProvider,
      Provider<BlacklistRepository> blacklistRepoProvider,
      Provider<FirewallRepository> firewallRepoProvider,
      Provider<SettingsRepository> settingsRepoProvider,
      Provider<StatisticsRepository> statsRepoProvider,
      Provider<WorkScheduler> workSchedulerProvider) {
    return new ShieldVpnService_MembersInjector(matcherProvider, bufferProvider, seenCacheProvider, scorerProvider, statsProvider, blocklistRepoProvider, whitelistRepoProvider, blacklistRepoProvider, firewallRepoProvider, settingsRepoProvider, statsRepoProvider, workSchedulerProvider);
  }

  @Override
  public void injectMembers(ShieldVpnService instance) {
    injectMatcher(instance, matcherProvider.get());
    injectBuffer(instance, bufferProvider.get());
    injectSeenCache(instance, seenCacheProvider.get());
    injectScorer(instance, scorerProvider.get());
    injectStats(instance, statsProvider.get());
    injectBlocklistRepo(instance, blocklistRepoProvider.get());
    injectWhitelistRepo(instance, whitelistRepoProvider.get());
    injectBlacklistRepo(instance, blacklistRepoProvider.get());
    injectFirewallRepo(instance, firewallRepoProvider.get());
    injectSettingsRepo(instance, settingsRepoProvider.get());
    injectStatsRepo(instance, statsRepoProvider.get());
    injectWorkScheduler(instance, workSchedulerProvider.get());
  }

  @InjectedFieldSignature("com.sridhar.shielddns.service.ShieldVpnService.matcher")
  public static void injectMatcher(ShieldVpnService instance, DomainMatcher matcher) {
    instance.matcher = matcher;
  }

  @InjectedFieldSignature("com.sridhar.shielddns.service.ShieldVpnService.buffer")
  public static void injectBuffer(ShieldVpnService instance, RollingDnsBuffer buffer) {
    instance.buffer = buffer;
  }

  @InjectedFieldSignature("com.sridhar.shielddns.service.ShieldVpnService.seenCache")
  public static void injectSeenCache(ShieldVpnService instance, SeenBeforeCache seenCache) {
    instance.seenCache = seenCache;
  }

  @InjectedFieldSignature("com.sridhar.shielddns.service.ShieldVpnService.scorer")
  public static void injectScorer(ShieldVpnService instance, ReputationScorer scorer) {
    instance.scorer = scorer;
  }

  @InjectedFieldSignature("com.sridhar.shielddns.service.ShieldVpnService.stats")
  public static void injectStats(ShieldVpnService instance, StatisticsCollector stats) {
    instance.stats = stats;
  }

  @InjectedFieldSignature("com.sridhar.shielddns.service.ShieldVpnService.blocklistRepo")
  public static void injectBlocklistRepo(ShieldVpnService instance,
      BlocklistRepository blocklistRepo) {
    instance.blocklistRepo = blocklistRepo;
  }

  @InjectedFieldSignature("com.sridhar.shielddns.service.ShieldVpnService.whitelistRepo")
  public static void injectWhitelistRepo(ShieldVpnService instance,
      WhitelistRepository whitelistRepo) {
    instance.whitelistRepo = whitelistRepo;
  }

  @InjectedFieldSignature("com.sridhar.shielddns.service.ShieldVpnService.blacklistRepo")
  public static void injectBlacklistRepo(ShieldVpnService instance,
      BlacklistRepository blacklistRepo) {
    instance.blacklistRepo = blacklistRepo;
  }

  @InjectedFieldSignature("com.sridhar.shielddns.service.ShieldVpnService.firewallRepo")
  public static void injectFirewallRepo(ShieldVpnService instance,
      FirewallRepository firewallRepo) {
    instance.firewallRepo = firewallRepo;
  }

  @InjectedFieldSignature("com.sridhar.shielddns.service.ShieldVpnService.settingsRepo")
  public static void injectSettingsRepo(ShieldVpnService instance,
      SettingsRepository settingsRepo) {
    instance.settingsRepo = settingsRepo;
  }

  @InjectedFieldSignature("com.sridhar.shielddns.service.ShieldVpnService.statsRepo")
  public static void injectStatsRepo(ShieldVpnService instance, StatisticsRepository statsRepo) {
    instance.statsRepo = statsRepo;
  }

  @InjectedFieldSignature("com.sridhar.shielddns.service.ShieldVpnService.workScheduler")
  public static void injectWorkScheduler(ShieldVpnService instance, WorkScheduler workScheduler) {
    instance.workScheduler = workScheduler;
  }
}
