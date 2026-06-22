package com.holoraperformance.shielddns.ui.screens;

import com.holoraperformance.shielddns.data.repository.SettingsRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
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
public final class DnsViewModel_Factory implements Factory<DnsViewModel> {
  private final Provider<SettingsRepository> settingsRepoProvider;

  public DnsViewModel_Factory(Provider<SettingsRepository> settingsRepoProvider) {
    this.settingsRepoProvider = settingsRepoProvider;
  }

  @Override
  public DnsViewModel get() {
    return newInstance(settingsRepoProvider.get());
  }

  public static DnsViewModel_Factory create(Provider<SettingsRepository> settingsRepoProvider) {
    return new DnsViewModel_Factory(settingsRepoProvider);
  }

  public static DnsViewModel newInstance(SettingsRepository settingsRepo) {
    return new DnsViewModel(settingsRepo);
  }
}
