package com.holoraperformance.shielddns.data.repository;

import android.content.Context;
import com.holoraperformance.shielddns.data.db.dao.FirewallDao;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class FirewallRepository_Factory implements Factory<FirewallRepository> {
  private final Provider<Context> contextProvider;

  private final Provider<FirewallDao> daoProvider;

  public FirewallRepository_Factory(Provider<Context> contextProvider,
      Provider<FirewallDao> daoProvider) {
    this.contextProvider = contextProvider;
    this.daoProvider = daoProvider;
  }

  @Override
  public FirewallRepository get() {
    return newInstance(contextProvider.get(), daoProvider.get());
  }

  public static FirewallRepository_Factory create(Provider<Context> contextProvider,
      Provider<FirewallDao> daoProvider) {
    return new FirewallRepository_Factory(contextProvider, daoProvider);
  }

  public static FirewallRepository newInstance(Context context, FirewallDao dao) {
    return new FirewallRepository(context, dao);
  }
}
