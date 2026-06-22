package com.holoraperformance.shielddns.di;

import com.holoraperformance.shielddns.data.db.ShieldDatabase;
import com.holoraperformance.shielddns.data.db.dao.BlacklistDao;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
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
public final class DatabaseModule_BlacklistDaoFactory implements Factory<BlacklistDao> {
  private final Provider<ShieldDatabase> dbProvider;

  public DatabaseModule_BlacklistDaoFactory(Provider<ShieldDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public BlacklistDao get() {
    return blacklistDao(dbProvider.get());
  }

  public static DatabaseModule_BlacklistDaoFactory create(Provider<ShieldDatabase> dbProvider) {
    return new DatabaseModule_BlacklistDaoFactory(dbProvider);
  }

  public static BlacklistDao blacklistDao(ShieldDatabase db) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.blacklistDao(db));
  }
}
