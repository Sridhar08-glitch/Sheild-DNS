package com.holoraperformance.shielddns.service;

import com.holoraperformance.shielddns.data.repository.BlacklistRepository;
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
public final class NotificationActionReceiver_MembersInjector implements MembersInjector<NotificationActionReceiver> {
  private final Provider<BlacklistRepository> blacklistRepoProvider;

  private final Provider<WhitelistRepository> whitelistRepoProvider;

  public NotificationActionReceiver_MembersInjector(
      Provider<BlacklistRepository> blacklistRepoProvider,
      Provider<WhitelistRepository> whitelistRepoProvider) {
    this.blacklistRepoProvider = blacklistRepoProvider;
    this.whitelistRepoProvider = whitelistRepoProvider;
  }

  public static MembersInjector<NotificationActionReceiver> create(
      Provider<BlacklistRepository> blacklistRepoProvider,
      Provider<WhitelistRepository> whitelistRepoProvider) {
    return new NotificationActionReceiver_MembersInjector(blacklistRepoProvider, whitelistRepoProvider);
  }

  @Override
  public void injectMembers(NotificationActionReceiver instance) {
    injectBlacklistRepo(instance, blacklistRepoProvider.get());
    injectWhitelistRepo(instance, whitelistRepoProvider.get());
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.service.NotificationActionReceiver.blacklistRepo")
  public static void injectBlacklistRepo(NotificationActionReceiver instance,
      BlacklistRepository blacklistRepo) {
    instance.blacklistRepo = blacklistRepo;
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.service.NotificationActionReceiver.whitelistRepo")
  public static void injectWhitelistRepo(NotificationActionReceiver instance,
      WhitelistRepository whitelistRepo) {
    instance.whitelistRepo = whitelistRepo;
  }
}
