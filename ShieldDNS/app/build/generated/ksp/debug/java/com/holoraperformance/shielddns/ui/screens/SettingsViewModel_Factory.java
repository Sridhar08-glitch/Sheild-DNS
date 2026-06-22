package com.holoraperformance.shielddns.ui.screens;

import com.holoraperformance.shielddns.data.repository.SettingsRepository;
import com.holoraperformance.shielddns.domain.usecase.BrowserCompanionManager;
import com.holoraperformance.shielddns.domain.usecase.SettingsBackup;
import com.holoraperformance.shielddns.domain.usecase.VpnController;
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
public final class SettingsViewModel_Factory implements Factory<SettingsViewModel> {
  private final Provider<SettingsRepository> settingsRepoProvider;

  private final Provider<SettingsBackup> backupProvider;

  private final Provider<VpnController> vpnControllerProvider;

  private final Provider<BrowserCompanionManager> browserProvider;

  public SettingsViewModel_Factory(Provider<SettingsRepository> settingsRepoProvider,
      Provider<SettingsBackup> backupProvider, Provider<VpnController> vpnControllerProvider,
      Provider<BrowserCompanionManager> browserProvider) {
    this.settingsRepoProvider = settingsRepoProvider;
    this.backupProvider = backupProvider;
    this.vpnControllerProvider = vpnControllerProvider;
    this.browserProvider = browserProvider;
  }

  @Override
  public SettingsViewModel get() {
    return newInstance(settingsRepoProvider.get(), backupProvider.get(), vpnControllerProvider.get(), browserProvider.get());
  }

  public static SettingsViewModel_Factory create(Provider<SettingsRepository> settingsRepoProvider,
      Provider<SettingsBackup> backupProvider, Provider<VpnController> vpnControllerProvider,
      Provider<BrowserCompanionManager> browserProvider) {
    return new SettingsViewModel_Factory(settingsRepoProvider, backupProvider, vpnControllerProvider, browserProvider);
  }

  public static SettingsViewModel newInstance(SettingsRepository settingsRepo,
      SettingsBackup backup, VpnController vpnController, BrowserCompanionManager browser) {
    return new SettingsViewModel(settingsRepo, backup, vpnController, browser);
  }
}
