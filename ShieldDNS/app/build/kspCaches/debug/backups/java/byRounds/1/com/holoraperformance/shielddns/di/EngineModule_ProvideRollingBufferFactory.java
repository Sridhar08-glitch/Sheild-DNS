package com.holoraperformance.shielddns.di;

import com.holoraperformance.shielddns.core.buffer.RollingDnsBuffer;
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
public final class EngineModule_ProvideRollingBufferFactory implements Factory<RollingDnsBuffer> {
  @Override
  public RollingDnsBuffer get() {
    return provideRollingBuffer();
  }

  public static EngineModule_ProvideRollingBufferFactory create() {
    return InstanceHolder.INSTANCE;
  }

  public static RollingDnsBuffer provideRollingBuffer() {
    return Preconditions.checkNotNullFromProvides(EngineModule.INSTANCE.provideRollingBuffer());
  }

  private static final class InstanceHolder {
    private static final EngineModule_ProvideRollingBufferFactory INSTANCE = new EngineModule_ProvideRollingBufferFactory();
  }
}
