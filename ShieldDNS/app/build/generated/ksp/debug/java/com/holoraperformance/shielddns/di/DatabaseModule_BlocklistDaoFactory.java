package com.holoraperformance.shielddns.di;

import com.holoraperformance.shielddns.data.db.ShieldDatabase;
import com.holoraperformance.shielddns.data.db.dao.BlocklistDao;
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
public final class DatabaseModule_BlocklistDaoFactory implements Factory<BlocklistDao> {
  private final Provider<ShieldDatabase> dbProvider;

  public DatabaseModule_BlocklistDaoFactory(Provider<ShieldDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public BlocklistDao get() {
    return blocklistDao(dbProvider.get());
  }

  public static DatabaseModule_BlocklistDaoFactory create(Provider<ShieldDatabase> dbProvider) {
    return new DatabaseModule_BlocklistDaoFactory(dbProvider);
  }

  public static BlocklistDao blocklistDao(ShieldDatabase db) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.blocklistDao(db));
  }
}
