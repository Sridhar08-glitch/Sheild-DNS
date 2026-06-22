package com.holoraperformance.shielddns.worker;

import android.content.Context;
import androidx.work.WorkerParameters;
import dagger.internal.DaggerGenerated;
import dagger.internal.InstanceFactory;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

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
public final class StatisticsAggregateWorker_AssistedFactory_Impl implements StatisticsAggregateWorker_AssistedFactory {
  private final StatisticsAggregateWorker_Factory delegateFactory;

  StatisticsAggregateWorker_AssistedFactory_Impl(
      StatisticsAggregateWorker_Factory delegateFactory) {
    this.delegateFactory = delegateFactory;
  }

  @Override
  public StatisticsAggregateWorker create(Context p0, WorkerParameters p1) {
    return delegateFactory.get(p0, p1);
  }

  public static Provider<StatisticsAggregateWorker_AssistedFactory> create(
      StatisticsAggregateWorker_Factory delegateFactory) {
    return InstanceFactory.create(new StatisticsAggregateWorker_AssistedFactory_Impl(delegateFactory));
  }

  public static dagger.internal.Provider<StatisticsAggregateWorker_AssistedFactory> createFactoryProvider(
      StatisticsAggregateWorker_Factory delegateFactory) {
    return InstanceFactory.create(new StatisticsAggregateWorker_AssistedFactory_Impl(delegateFactory));
  }
}
