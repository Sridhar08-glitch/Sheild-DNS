package com.holoraperformance.shielddns.ui.screens;

import com.holoraperformance.shielddns.data.repository.WhitelistRepository;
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
public final class WhitelistViewModel_Factory implements Factory<WhitelistViewModel> {
  private final Provider<WhitelistRepository> repoProvider;

  private final Provider<ShieldServiceConnection> connectionProvider;

  public WhitelistViewModel_Factory(Provider<WhitelistRepository> repoProvider,
      Provider<ShieldServiceConnection> connectionProvider) {
    this.repoProvider = repoProvider;
    this.connectionProvider = connectionProvider;
  }

  @Override
  public WhitelistViewModel get() {
    return newInstance(repoProvider.get(), connectionProvider.get());
  }

  public static WhitelistViewModel_Factory create(Provider<WhitelistRepository> repoProvider,
      Provider<ShieldServiceConnection> connectionProvider) {
    return new WhitelistViewModel_Factory(repoProvider, connectionProvider);
  }

  public static WhitelistViewModel newInstance(WhitelistRepository repo,
      ShieldServiceConnection connection) {
    return new WhitelistViewModel(repo, connection);
  }
}
