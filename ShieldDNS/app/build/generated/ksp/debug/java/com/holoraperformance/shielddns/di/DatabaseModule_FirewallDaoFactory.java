package com.holoraperformance.shielddns.di;

import com.holoraperformance.shielddns.data.db.ShieldDatabase;
import com.holoraperformance.shielddns.data.db.dao.FirewallDao;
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
public final class DatabaseModule_FirewallDaoFactory implements Factory<FirewallDao> {
  private final Provider<ShieldDatabase> dbProvider;

  public DatabaseModule_FirewallDaoFactory(Provider<ShieldDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public FirewallDao get() {
    return firewallDao(dbProvider.get());
  }

  public static DatabaseModule_FirewallDaoFactory create(Provider<ShieldDatabase> dbProvider) {
    return new DatabaseModule_FirewallDaoFactory(dbProvider);
  }

  public static FirewallDao firewallDao(ShieldDatabase db) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.firewallDao(db));
  }
}
