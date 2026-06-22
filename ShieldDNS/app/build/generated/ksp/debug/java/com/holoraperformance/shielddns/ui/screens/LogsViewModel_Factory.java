package com.holoraperformance.shielddns.ui.screens;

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
public final class LogsViewModel_Factory implements Factory<LogsViewModel> {
  private final Provider<ShieldServiceConnection> connectionProvider;

  public LogsViewModel_Factory(Provider<ShieldServiceConnection> connectionProvider) {
    this.connectionProvider = connectionProvider;
  }

  @Override
  public LogsViewModel get() {
    return newInstance(connectionProvider.get());
  }

  public static LogsViewModel_Factory create(Provider<ShieldServiceConnection> connectionProvider) {
    return new LogsViewModel_Factory(connectionProvider);
  }

  public static LogsViewModel newInstance(ShieldServiceConnection connection) {
    return new LogsViewModel(connection);
  }
}
