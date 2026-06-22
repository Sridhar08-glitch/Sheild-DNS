package com.holoraperformance.shielddns.di;

import com.holoraperformance.shielddns.data.db.ShieldDatabase;
import com.holoraperformance.shielddns.data.db.dao.BlockedDomainDao;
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
public final class DatabaseModule_BlockedDomainDaoFactory implements Factory<BlockedDomainDao> {
  private final Provider<ShieldDatabase> dbProvider;

  public DatabaseModule_BlockedDomainDaoFactory(Provider<ShieldDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public BlockedDomainDao get() {
    return blockedDomainDao(dbProvider.get());
  }

  public static DatabaseModule_BlockedDomainDaoFactory create(Provider<ShieldDatabase> dbProvider) {
    return new DatabaseModule_BlockedDomainDaoFactory(dbProvider);
  }

  public static BlockedDomainDao blockedDomainDao(ShieldDatabase db) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.blockedDomainDao(db));
  }
}
