package com.holoraperformance.shielddns.domain.usecase;

import android.content.Context;
import com.holoraperformance.shielddns.data.repository.SettingsRepository;
import com.holoraperformance.shielddns.service.ShieldServiceConnection;
import com.holoraperformance.shielddns.worker.WorkScheduler;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class VpnController_Factory implements Factory<VpnController> {
  private final Provider<Context> contextProvider;

  private final Provider<SettingsRepository> settingsRepoProvider;

  private final Provider<WorkScheduler> workSchedulerProvider;

  private final Provider<ShieldServiceConnection> connectionProvider;

  public VpnController_Factory(Provider<Context> contextProvider,
      Provider<SettingsRepository> settingsRepoProvider,
      Provider<WorkScheduler> workSchedulerProvider,
      Provider<ShieldServiceConnection> connectionProvider) {
    this.contextProvider = contextProvider;
    this.settingsRepoProvider = settingsRepoProvider;
    this.workSchedulerProvider = workSchedulerProvider;
    this.connectionProvider = connectionProvider;
  }

  @Override
  public VpnController get() {
    return newInstance(contextProvider.get(), settingsRepoProvider.get(), workSchedulerProvider.get(), connectionProvider.get());
  }

  public static VpnController_Factory create(Provider<Context> contextProvider,
      Provider<SettingsRepository> settingsRepoProvider,
      Provider<WorkScheduler> workSchedulerProvider,
      Provider<ShieldServiceConnection> connectionProvider) {
    return new VpnController_Factory(contextProvider, settingsRepoProvider, workSchedulerProvider, connectionProvider);
  }

  public static VpnController newInstance(Context context, SettingsRepository settingsRepo,
      WorkScheduler workScheduler, ShieldServiceConnection connection) {
    return new VpnController(context, settingsRepo, workScheduler, connection);
  }
}
