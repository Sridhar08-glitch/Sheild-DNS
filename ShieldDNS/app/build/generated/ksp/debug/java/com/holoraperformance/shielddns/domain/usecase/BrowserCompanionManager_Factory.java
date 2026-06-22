package com.holoraperformance.shielddns.domain.usecase;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class BrowserCompanionManager_Factory implements Factory<BrowserCompanionManager> {
  private final Provider<Context> contextProvider;

  public BrowserCompanionManager_Factory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public BrowserCompanionManager get() {
    return newInstance(contextProvider.get());
  }

  public static BrowserCompanionManager_Factory create(Provider<Context> contextProvider) {
    return new BrowserCompanionManager_Factory(contextProvider);
  }

  public static BrowserCompanionManager newInstance(Context context) {
    return new BrowserCompanionManager(context);
  }
}
