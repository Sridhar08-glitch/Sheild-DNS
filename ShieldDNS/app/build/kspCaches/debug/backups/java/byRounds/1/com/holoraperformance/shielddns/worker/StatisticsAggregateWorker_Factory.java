package com.holoraperformance.shielddns.worker;

import android.content.Context;
import androidx.work.WorkerParameters;
import com.holoraperformance.shielddns.data.repository.StatisticsRepository;
import dagger.internal.DaggerGenerated;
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
public final class StatisticsAggregateWorker_Factory {
  private final Provider<StatisticsRepository> statsRepoProvider;

  public StatisticsAggregateWorker_Factory(Provider<StatisticsRepository> statsRepoProvider) {
    this.statsRepoProvider = statsRepoProvider;
  }

  public StatisticsAggregateWorker get(Context context, WorkerParameters params) {
    return newInstance(context, params, statsRepoProvider.get());
  }

  public static StatisticsAggregateWorker_Factory create(
      Provider<StatisticsRepository> statsRepoProvider) {
    return new StatisticsAggregateWorker_Factory(statsRepoProvider);
  }

  public static StatisticsAggregateWorker newInstance(Context context, WorkerParameters params,
      StatisticsRepository statsRepo) {
    return new StatisticsAggregateWorker(context, params, statsRepo);
  }
}
