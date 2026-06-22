package com.holoraperformance.shielddns.ui.screens;

import com.holoraperformance.shielddns.data.repository.SettingsRepository;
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
public final class ProtectionViewModel_Factory implements Factory<ProtectionViewModel> {
  private final Provider<SettingsRepository> settingsRepoProvider;

  private final Provider<VpnController> vpnControllerProvider;

  public ProtectionViewModel_Factory(Provider<SettingsRepository> settingsRepoProvider,
      Provider<VpnController> vpnControllerProvider) {
    this.settingsRepoProvider = settingsRepoProvider;
    this.vpnControllerProvider = vpnControllerProvider;
  }

  @Override
  public ProtectionViewModel get() {
    return newInstance(settingsRepoProvider.get(), vpnControllerProvider.get());
  }

  public static ProtectionViewModel_Factory create(
      Provider<SettingsRepository> settingsRepoProvider,
      Provider<VpnController> vpnControllerProvider) {
    return new ProtectionViewModel_Factory(settingsRepoProvider, vpnControllerProvider);
  }

  public static ProtectionViewModel newInstance(SettingsRepository settingsRepo,
      VpnController vpnController) {
    return new ProtectionViewModel(settingsRepo, vpnController);
  }
}
