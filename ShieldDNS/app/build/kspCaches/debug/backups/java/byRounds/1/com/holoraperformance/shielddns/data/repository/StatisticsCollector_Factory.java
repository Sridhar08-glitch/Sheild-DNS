package com.holoraperformance.shielddns.data.repository;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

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
public final class StatisticsCollector_Factory implements Factory<StatisticsCollector> {
  @Override
  public StatisticsCollector get() {
    return newInstance();
  }

  public static StatisticsCollector_Factory create() {
    return InstanceHolder.INSTANCE;
  }

  public static StatisticsCollector newInstance() {
    return new StatisticsCollector();
  }

  private static final class InstanceHolder {
    private static final StatisticsCollector_Factory INSTANCE = new StatisticsCollector_Factory();
  }
}
