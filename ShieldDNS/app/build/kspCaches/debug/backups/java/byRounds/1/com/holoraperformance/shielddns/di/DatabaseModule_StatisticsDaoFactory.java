package com.holoraperformance.shielddns.di;

import com.holoraperformance.shielddns.data.db.ShieldDatabase;
import com.holoraperformance.shielddns.data.db.dao.StatisticsDao;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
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
public final class DatabaseModule_StatisticsDaoFactory implements Factory<StatisticsDao> {
  private final Provider<ShieldDatabase> dbProvider;

  public DatabaseModule_StatisticsDaoFactory(Provider<ShieldDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public StatisticsDao get() {
    return statisticsDao(dbProvider.get());
  }

  public static DatabaseModule_StatisticsDaoFactory create(Provider<ShieldDatabase> dbProvider) {
    return new DatabaseModule_StatisticsDaoFactory(dbProvider);
  }

  public static StatisticsDao statisticsDao(ShieldDatabase db) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.statisticsDao(db));
  }
}
