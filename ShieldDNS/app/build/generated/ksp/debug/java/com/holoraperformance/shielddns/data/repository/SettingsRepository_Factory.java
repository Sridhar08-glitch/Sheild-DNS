package com.holoraperformance.shielddns.data.repository;

import com.holoraperformance.shielddns.data.datastore.SettingsDataStore;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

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
public final class SettingsRepository_Factory implements Factory<SettingsRepository> {
  private final Provider<SettingsDataStore> storeProvider;

  public SettingsRepository_Factory(Provider<SettingsDataStore> storeProvider) {
    this.storeProvider = storeProvider;
  }

  @Override
  public SettingsRepository get() {
    return newInstance(storeProvider.get());
  }

  public static SettingsRepository_Factory create(Provider<SettingsDataStore> storeProvider) {
    return new SettingsRepository_Factory(storeProvider);
  }

  public static SettingsRepository newInstance(SettingsDataStore store) {
    return new SettingsRepository(store);
  }
}
