package com.holoraperformance.shielddns.service;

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
public final class ShieldServiceConnection_Factory implements Factory<ShieldServiceConnection> {
  private final Provider<Context> contextProvider;

  public ShieldServiceConnection_Factory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public ShieldServiceConnection get() {
    return newInstance(contextProvider.get());
  }

  public static ShieldServiceConnection_Factory create(Provider<Context> contextProvider) {
    return new ShieldServiceConnection_Factory(contextProvider);
  }

  public static ShieldServiceConnection newInstance(Context context) {
    return new ShieldServiceConnection(context);
  }
}
