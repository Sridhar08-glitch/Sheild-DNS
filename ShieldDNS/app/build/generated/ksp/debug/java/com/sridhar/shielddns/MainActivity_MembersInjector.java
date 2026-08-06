package com.sridhar.shielddns;

import com.sridhar.shielddns.data.repository.SettingsRepository;
import com.sridhar.shielddns.domain.usecase.VpnController;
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
public final class MainActivity_MembersInjector implements MembersInjector<MainActivity> {
  private final Provider<VpnController> vpnControllerProvider;

  private final Provider<SettingsRepository> settingsRepoProvider;

  public MainActivity_MembersInjector(Provider<VpnController> vpnControllerProvider,
      Provider<SettingsRepository> settingsRepoProvider) {
    this.vpnControllerProvider = vpnControllerProvider;
    this.settingsRepoProvider = settingsRepoProvider;
  }

  public static MembersInjector<MainActivity> create(Provider<VpnController> vpnControllerProvider,
      Provider<SettingsRepository> settingsRepoProvider) {
    return new MainActivity_MembersInjector(vpnControllerProvider, settingsRepoProvider);
  }

  @Override
  public void injectMembers(MainActivity instance) {
    injectVpnController(instance, vpnControllerProvider.get());
    injectSettingsRepo(instance, settingsRepoProvider.get());
  }

  @InjectedFieldSignature("com.sridhar.shielddns.MainActivity.vpnController")
  public static void injectVpnController(MainActivity instance, VpnController vpnController) {
    instance.vpnController = vpnController;
  }

  @InjectedFieldSignature("com.sridhar.shielddns.MainActivity.settingsRepo")
  public static void injectSettingsRepo(MainActivity instance, SettingsRepository settingsRepo) {
    instance.settingsRepo = settingsRepo;
  }
}
