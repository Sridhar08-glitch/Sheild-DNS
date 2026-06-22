package com.holoraperformance.shielddns.di;

import com.holoraperformance.shielddns.core.matcher.DomainMatcher;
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
public final class EngineModule_ProvideDomainMatcherFactory implements Factory<DomainMatcher> {
  @Override
  public DomainMatcher get() {
    return provideDomainMatcher();
  }

  public static EngineModule_ProvideDomainMatcherFactory create() {
    return InstanceHolder.INSTANCE;
  }

  public static DomainMatcher provideDomainMatcher() {
    return Preconditions.checkNotNullFromProvides(EngineModule.INSTANCE.provideDomainMatcher());
  }

  private static final class InstanceHolder {
    private static final EngineModule_ProvideDomainMatcherFactory INSTANCE = new EngineModule_ProvideDomainMatcherFactory();
  }
}
