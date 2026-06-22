package com.holoraperformance.shielddns.data.repository;

import android.content.Context;
import com.holoraperformance.shielddns.data.db.dao.BlockedDomainDao;
import com.holoraperformance.shielddns.data.db.dao.BlocklistDao;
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
public final class BlocklistRepository_Factory implements Factory<BlocklistRepository> {
  private final Provider<Context> contextProvider;

  private final Provider<BlocklistDao> blocklistDaoProvider;

  private final Provider<BlockedDomainDao> blockedDomainDaoProvider;

  public BlocklistRepository_Factory(Provider<Context> contextProvider,
      Provider<BlocklistDao> blocklistDaoProvider,
      Provider<BlockedDomainDao> blockedDomainDaoProvider) {
    this.contextProvider = contextProvider;
    this.blocklistDaoProvider = blocklistDaoProvider;
    this.blockedDomainDaoProvider = blockedDomainDaoProvider;
  }

  @Override
  public BlocklistRepository get() {
    return newInstance(contextProvider.get(), blocklistDaoProvider.get(), blockedDomainDaoProvider.get());
  }

  public static BlocklistRepository_Factory create(Provider<Context> contextProvider,
      Provider<BlocklistDao> blocklistDaoProvider,
      Provider<BlockedDomainDao> blockedDomainDaoProvider) {
    return new BlocklistRepository_Factory(contextProvider, blocklistDaoProvider, blockedDomainDaoProvider);
  }

  public static BlocklistRepository newInstance(Context context, BlocklistDao blocklistDao,
      BlockedDomainDao blockedDomainDao) {
    return new BlocklistRepository(context, blocklistDao, blockedDomainDao);
  }
}
