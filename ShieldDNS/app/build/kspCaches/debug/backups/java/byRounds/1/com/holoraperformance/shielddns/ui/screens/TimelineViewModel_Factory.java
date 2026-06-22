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
public final class TimelineViewModel_Factory implements Factory<TimelineViewModel> {
  private final Provider<ShieldServiceConnection> connectionProvider;

  public TimelineViewModel_Factory(Provider<ShieldServiceConnection> connectionProvider) {
    this.connectionProvider = connectionProvider;
  }

  @Override
  public TimelineViewModel get() {
    return newInstance(connectionProvider.get());
  }

  public static TimelineViewModel_Factory create(
      Provider<ShieldServiceConnection> connectionProvider) {
    return new TimelineViewModel_Factory(connectionProvider);
  }

  public static TimelineViewModel newInstance(ShieldServiceConnection connection) {
    return new TimelineViewModel(connection);
  }
}
