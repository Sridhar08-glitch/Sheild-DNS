package com.holoraperformance.shielddns.service;

import com.holoraperformance.shielddns.core.buffer.RollingDnsBuffer;
import com.holoraperformance.shielddns.core.buffer.SeenBeforeCache;
import com.holoraperformance.shielddns.core.matcher.DomainMatcher;
import com.holoraperformance.shielddns.core.reputation.ReputationScorer;
import com.holoraperformance.shielddns.data.repository.BlacklistRepository;
import com.holoraperformance.shielddns.data.repository.BlocklistRepository;
import com.holoraperformance.shielddns.data.repository.FirewallRepository;
import com.holoraperformance.shielddns.data.repository.SettingsRepository;
import com.holoraperformance.shielddns.data.repository.StatisticsCollector;
import com.holoraperformance.shielddns.data.repository.StatisticsRepository;
import com.holoraperformance.shielddns.data.repository.WhitelistRepository;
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

  public ShieldVpnService_MembersInjector(Provider<DomainMatcher> matcherProvider,
      Provider<RollingDnsBuffer> bufferProvider, Provider<SeenBeforeCache> seenCacheProvider,
      Provider<ReputationScorer> scorerProvider, Provider<StatisticsCollector> statsProvider,
      Provider<BlocklistRepository> blocklistRepoProvider,
      Provider<WhitelistRepository> whitelistRepoProvider,
      Provider<BlacklistRepository> blacklistRepoProvider,
      Provider<FirewallRepository> firewallRepoProvider,
      Provider<SettingsRepository> settingsRepoProvider,
      Provider<StatisticsRepository> statsRepoProvider) {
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
  }

  public static MembersInjector<ShieldVpnService> create(Provider<DomainMatcher> matcherProvider,
      Provider<RollingDnsBuffer> bufferProvider, Provider<SeenBeforeCache> seenCacheProvider,
      Provider<ReputationScorer> scorerProvider, Provider<StatisticsCollector> statsProvider,
      Provider<BlocklistRepository> blocklistRepoProvider,
      Provider<WhitelistRepository> whitelistRepoProvider,
      Provider<BlacklistRepository> blacklistRepoProvider,
      Provider<FirewallRepository> firewallRepoProvider,
      Provider<SettingsRepository> settingsRepoProvider,
      Provider<StatisticsRepository> statsRepoProvider) {
    return new ShieldVpnService_MembersInjector(matcherProvider, bufferProvider, seenCacheProvider, scorerProvider, statsProvider, blocklistRepoProvider, whitelistRepoProvider, blacklistRepoProvider, firewallRepoProvider, settingsRepoProvider, statsRepoProvider);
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
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.service.ShieldVpnService.matcher")
  public static void injectMatcher(ShieldVpnService instance, DomainMatcher matcher) {
    instance.matcher = matcher;
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.service.ShieldVpnService.buffer")
  public static void injectBuffer(ShieldVpnService instance, RollingDnsBuffer buffer) {
    instance.buffer = buffer;
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.service.ShieldVpnService.seenCache")
  public static void injectSeenCache(ShieldVpnService instance, SeenBeforeCache seenCache) {
    instance.seenCache = seenCache;
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.service.ShieldVpnService.scorer")
  public static void injectScorer(ShieldVpnService instance, ReputationScorer scorer) {
    instance.scorer = scorer;
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.service.ShieldVpnService.stats")
  public static void injectStats(ShieldVpnService instance, StatisticsCollector stats) {
    instance.stats = stats;
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.service.ShieldVpnService.blocklistRepo")
  public static void injectBlocklistRepo(ShieldVpnService instance,
      BlocklistRepository blocklistRepo) {
    instance.blocklistRepo = blocklistRepo;
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.service.ShieldVpnService.whitelistRepo")
  public static void injectWhitelistRepo(ShieldVpnService instance,
      WhitelistRepository whitelistRepo) {
    instance.whitelistRepo = whitelistRepo;
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.service.ShieldVpnService.blacklistRepo")
  public static void injectBlacklistRepo(ShieldVpnService instance,
      BlacklistRepository blacklistRepo) {
    instance.blacklistRepo = blacklistRepo;
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.service.ShieldVpnService.firewallRepo")
  public static void injectFirewallRepo(ShieldVpnService instance,
      FirewallRepository firewallRepo) {
    instance.firewallRepo = firewallRepo;
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.service.ShieldVpnService.settingsRepo")
  public static void injectSettingsRepo(ShieldVpnService instance,
      SettingsRepository settingsRepo) {
    instance.settingsRepo = settingsRepo;
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.service.ShieldVpnService.statsRepo")
  public static void injectStatsRepo(ShieldVpnService instance, StatisticsRepository statsRepo) {
    instance.statsRepo = statsRepo;
  }
}
