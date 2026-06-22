package com.holoraperformance.shielddns.ui.screens;

import com.holoraperformance.shielddns.service.ShieldServiceConnection;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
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
public final class ChainsViewModel_Factory implements Factory<ChainsViewModel> {
  private final Provider<ShieldServiceConnection> connectionProvider;

  public ChainsViewModel_Factory(Provider<ShieldServiceConnection> connectionProvider) {
    this.connectionProvider = connectionProvider;
  }

  @Override
  public ChainsViewModel get() {
    return newInstance(connectionProvider.get());
  }

  public static ChainsViewModel_Factory create(
      Provider<ShieldServiceConnection> connectionProvider) {
    return new ChainsViewModel_Factory(connectionProvider);
  }

  public static ChainsViewModel newInstance(ShieldServiceConnection connection) {
    return new ChainsViewModel(connection);
  }
}
