package com.holoraperformance.shielddns.di;

import com.holoraperformance.shielddns.core.buffer.SeenBeforeCache;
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
public final class EngineModule_ProvideSeenBeforeCacheFactory implements Factory<SeenBeforeCache> {
  @Override
  public SeenBeforeCache get() {
    return provideSeenBeforeCache();
  }

  public static EngineModule_ProvideSeenBeforeCacheFactory create() {
    return InstanceHolder.INSTANCE;
  }

  public static SeenBeforeCache provideSeenBeforeCache() {
    return Preconditions.checkNotNullFromProvides(EngineModule.INSTANCE.provideSeenBeforeCache());
  }

  private static final class InstanceHolder {
    private static final EngineModule_ProvideSeenBeforeCacheFactory INSTANCE = new EngineModule_ProvideSeenBeforeCacheFactory();
  }
}
