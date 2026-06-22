package com.holoraperformance.shielddns.ui.screens;

import com.holoraperformance.shielddns.data.repository.SettingsRepository;
import com.holoraperformance.shielddns.domain.usecase.BrowserCompanionManager;
import com.holoraperformance.shielddns.domain.usecase.VpnController;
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
public final class DashboardViewModel_Factory implements Factory<DashboardViewModel> {
  private final Provider<SettingsRepository> settingsRepoProvider;

  private final Provider<ShieldServiceConnection> connectionProvider;

  private final Provider<VpnController> vpnControllerProvider;

  private final Provider<BrowserCompanionManager> browserProvider;

  public DashboardViewModel_Factory(Provider<SettingsRepository> settingsRepoProvider,
      Provider<ShieldServiceConnection> connectionProvider,
      Provider<VpnController> vpnControllerProvider,
      Provider<BrowserCompanionManager> browserProvider) {
    this.settingsRepoProvider = settingsRepoProvider;
    this.connectionProvider = connectionProvider;
    this.vpnControllerProvider = vpnControllerProvider;
    this.browserProvider = browserProvider;
  }

  @Override
  public DashboardViewModel get() {
    return newInstance(settingsRepoProvider.get(), connectionProvider.get(), vpnControllerProvider.get(), browserProvider.get());
  }

  public static DashboardViewModel_Factory create(Provider<SettingsRepository> settingsRepoProvider,
      Provider<ShieldServiceConnection> connectionProvider,
      Provider<VpnController> vpnControllerProvider,
      Provider<BrowserCompanionManager> browserProvider) {
    return new DashboardViewModel_Factory(settingsRepoProvider, connectionProvider, vpnControllerProvider, browserProvider);
  }

  public static DashboardViewModel newInstance(SettingsRepository settingsRepo,
      ShieldServiceConnection connection, VpnController vpnController,
      BrowserCompanionManager browser) {
    return new DashboardViewModel(settingsRepo, connection, vpnController, browser);
  }
}
