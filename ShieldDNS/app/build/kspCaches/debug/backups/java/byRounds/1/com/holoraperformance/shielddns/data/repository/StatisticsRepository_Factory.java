package com.holoraperformance.shielddns.data.repository;

import com.holoraperformance.shielddns.data.db.dao.StatisticsDao;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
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
public final class StatisticsRepository_Factory implements Factory<StatisticsRepository> {
  private final Provider<StatisticsDao> daoProvider;

  private final Provider<StatisticsCollector> collectorProvider;

  public StatisticsRepository_Factory(Provider<StatisticsDao> daoProvider,
      Provider<StatisticsCollector> collectorProvider) {
    this.daoProvider = daoProvider;
    this.collectorProvider = collectorProvider;
  }

  @Override
  public StatisticsRepository get() {
    return newInstance(daoProvider.get(), collectorProvider.get());
  }

  public static StatisticsRepository_Factory create(Provider<StatisticsDao> daoProvider,
      Provider<StatisticsCollector> collectorProvider) {
    return new StatisticsRepository_Factory(daoProvider, collectorProvider);
  }

  public static StatisticsRepository newInstance(StatisticsDao dao, StatisticsCollector collector) {
    return new StatisticsRepository(dao, collector);
  }
}
