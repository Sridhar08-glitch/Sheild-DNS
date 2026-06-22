package com.holoraperformance.shielddns.data.repository;

import com.holoraperformance.shielddns.data.db.dao.BlacklistDao;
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
public final class BlacklistRepository_Factory implements Factory<BlacklistRepository> {
  private final Provider<BlacklistDao> daoProvider;

  public BlacklistRepository_Factory(Provider<BlacklistDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public BlacklistRepository get() {
    return newInstance(daoProvider.get());
  }

  public static BlacklistRepository_Factory create(Provider<BlacklistDao> daoProvider) {
    return new BlacklistRepository_Factory(daoProvider);
  }

  public static BlacklistRepository newInstance(BlacklistDao dao) {
    return new BlacklistRepository(dao);
  }
}
