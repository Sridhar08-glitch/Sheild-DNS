package com.holoraperformance.shielddns.ui.screens;

import com.holoraperformance.shielddns.data.repository.StatisticsRepository;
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
public final class StatisticsViewModel_Factory implements Factory<StatisticsViewModel> {
  private final Provider<StatisticsRepository> statsRepoProvider;

  private final Provider<ShieldServiceConnection> connectionProvider;

  public StatisticsViewModel_Factory(Provider<StatisticsRepository> statsRepoProvider,
      Provider<ShieldServiceConnection> connectionProvider) {
    this.statsRepoProvider = statsRepoProvider;
    this.connectionProvider = connectionProvider;
  }

  @Override
  public StatisticsViewModel get() {
    return newInstance(statsRepoProvider.get(), connectionProvider.get());
  }

  public static StatisticsViewModel_Factory create(Provider<StatisticsRepository> statsRepoProvider,
      Provider<ShieldServiceConnection> connectionProvider) {
    return new StatisticsViewModel_Factory(statsRepoProvider, connectionProvider);
  }

  public static StatisticsViewModel newInstance(StatisticsRepository statsRepo,
      ShieldServiceConnection connection) {
    return new StatisticsViewModel(statsRepo, connection);
  }
}
