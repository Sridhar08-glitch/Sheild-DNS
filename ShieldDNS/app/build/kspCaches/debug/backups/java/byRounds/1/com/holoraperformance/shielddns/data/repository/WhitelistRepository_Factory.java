package com.holoraperformance.shielddns.data.repository;

import com.holoraperformance.shielddns.data.db.dao.WhitelistDao;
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
public final class WhitelistRepository_Factory implements Factory<WhitelistRepository> {
  private final Provider<WhitelistDao> daoProvider;

  public WhitelistRepository_Factory(Provider<WhitelistDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public WhitelistRepository get() {
    return newInstance(daoProvider.get());
  }

  public static WhitelistRepository_Factory create(Provider<WhitelistDao> daoProvider) {
    return new WhitelistRepository_Factory(daoProvider);
  }

  public static WhitelistRepository newInstance(WhitelistDao dao) {
    return new WhitelistRepository(dao);
  }
}
