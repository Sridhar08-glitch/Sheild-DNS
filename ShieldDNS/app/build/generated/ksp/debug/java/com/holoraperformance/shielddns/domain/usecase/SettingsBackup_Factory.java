package com.holoraperformance.shielddns.domain.usecase;

import com.holoraperformance.shielddns.data.repository.BlacklistRepository;
import com.holoraperformance.shielddns.data.repository.SettingsRepository;
import com.holoraperformance.shielddns.data.repository.WhitelistRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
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
public final class SettingsBackup_Factory implements Factory<SettingsBackup> {
  private final Provider<SettingsRepository> settingsRepoProvider;

  private final Provider<WhitelistRepository> whitelistRepoProvider;

  private final Provider<BlacklistRepository> blacklistRepoProvider;

  public SettingsBackup_Factory(Provider<SettingsRepository> settingsRepoProvider,
      Provider<WhitelistRepository> whitelistRepoProvider,
      Provider<BlacklistRepository> blacklistRepoProvider) {
    this.settingsRepoProvider = settingsRepoProvider;
    this.whitelistRepoProvider = whitelistRepoProvider;
    this.blacklistRepoProvider = blacklistRepoProvider;
  }

  @Override
  public SettingsBackup get() {
    return newInstance(settingsRepoProvider.get(), whitelistRepoProvider.get(), blacklistRepoProvider.get());
  }

  public static SettingsBackup_Factory create(Provider<SettingsRepository> settingsRepoProvider,
      Provider<WhitelistRepository> whitelistRepoProvider,
      Provider<BlacklistRepository> blacklistRepoProvider) {
    return new SettingsBackup_Factory(settingsRepoProvider, whitelistRepoProvider, blacklistRepoProvider);
  }

  public static SettingsBackup newInstance(SettingsRepository settingsRepo,
      WhitelistRepository whitelistRepo, BlacklistRepository blacklistRepo) {
    return new SettingsBackup(settingsRepo, whitelistRepo, blacklistRepo);
  }
}
