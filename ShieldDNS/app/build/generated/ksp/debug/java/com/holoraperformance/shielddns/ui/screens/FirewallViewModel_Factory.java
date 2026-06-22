package com.holoraperformance.shielddns.ui.screens;

import com.holoraperformance.shielddns.data.repository.FirewallRepository;
import com.holoraperformance.shielddns.data.repository.SettingsRepository;
import com.holoraperformance.shielddns.service.ShieldServiceConnection;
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
public final class FirewallViewModel_Factory implements Factory<FirewallViewModel> {
  private final Provider<FirewallRepository> firewallRepoProvider;

  private final Provider<SettingsRepository> settingsRepoProvider;

  private final Provider<ShieldServiceConnection> connectionProvider;

  public FirewallViewModel_Factory(Provider<FirewallRepository> firewallRepoProvider,
      Provider<SettingsRepository> settingsRepoProvider,
      Provider<ShieldServiceConnection> connectionProvider) {
    this.firewallRepoProvider = firewallRepoProvider;
    this.settingsRepoProvider = settingsRepoProvider;
    this.connectionProvider = connectionProvider;
  }

  @Override
  public FirewallViewModel get() {
    return newInstance(firewallRepoProvider.get(), settingsRepoProvider.get(), connectionProvider.get());
  }

  public static FirewallViewModel_Factory create(Provider<FirewallRepository> firewallRepoProvider,
      Provider<SettingsRepository> settingsRepoProvider,
      Provider<ShieldServiceConnection> connectionProvider) {
    return new FirewallViewModel_Factory(firewallRepoProvider, settingsRepoProvider, connectionProvider);
  }

  public static FirewallViewModel newInstance(FirewallRepository firewallRepo,
      SettingsRepository settingsRepo, ShieldServiceConnection connection) {
    return new FirewallViewModel(firewallRepo, settingsRepo, connection);
  }
}
