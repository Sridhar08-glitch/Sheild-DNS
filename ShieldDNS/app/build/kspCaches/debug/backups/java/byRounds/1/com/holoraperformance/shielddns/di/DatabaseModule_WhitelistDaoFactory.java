package com.holoraperformance.shielddns.di;

import com.holoraperformance.shielddns.data.db.ShieldDatabase;
import com.holoraperformance.shielddns.data.db.dao.WhitelistDao;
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
public final class DatabaseModule_WhitelistDaoFactory implements Factory<WhitelistDao> {
  private final Provider<ShieldDatabase> dbProvider;

  public DatabaseModule_WhitelistDaoFactory(Provider<ShieldDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public WhitelistDao get() {
    return whitelistDao(dbProvider.get());
  }

  public static DatabaseModule_WhitelistDaoFactory create(Provider<ShieldDatabase> dbProvider) {
    return new DatabaseModule_WhitelistDaoFactory(dbProvider);
  }

  public static WhitelistDao whitelistDao(ShieldDatabase db) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.whitelistDao(db));
  }
}
