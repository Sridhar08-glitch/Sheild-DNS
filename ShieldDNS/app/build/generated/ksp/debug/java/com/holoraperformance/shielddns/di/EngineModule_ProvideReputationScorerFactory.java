package com.holoraperformance.shielddns.di;

import com.holoraperformance.shielddns.core.reputation.ReputationScorer;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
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
public final class EngineModule_ProvideReputationScorerFactory implements Factory<ReputationScorer> {
  @Override
  public ReputationScorer get() {
    return provideReputationScorer();
  }

  public static EngineModule_ProvideReputationScorerFactory create() {
    return InstanceHolder.INSTANCE;
  }

  public static ReputationScorer provideReputationScorer() {
    return Preconditions.checkNotNullFromProvides(EngineModule.INSTANCE.provideReputationScorer());
  }

  private static final class InstanceHolder {
    private static final EngineModule_ProvideReputationScorerFactory INSTANCE = new EngineModule_ProvideReputationScorerFactory();
  }
}
