package com.holoraperformance.shielddns.worker;

import android.content.Context;
import androidx.work.WorkerParameters;
import com.holoraperformance.shielddns.data.db.dao.BlocklistDao;
import com.holoraperformance.shielddns.data.remote.BlocklistApi;
import com.holoraperformance.shielddns.data.repository.BlocklistRepository;
import dagger.internal.DaggerGenerated;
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
public final class BlocklistUpdateWorker_Factory {
  private final Provider<BlocklistRepository> repositoryProvider;

  private final Provider<BlocklistDao> blocklistDaoProvider;

  private final Provider<BlocklistApi> apiProvider;

  public BlocklistUpdateWorker_Factory(Provider<BlocklistRepository> repositoryProvider,
      Provider<BlocklistDao> blocklistDaoProvider, Provider<BlocklistApi> apiProvider) {
    this.repositoryProvider = repositoryProvider;
    this.blocklistDaoProvider = blocklistDaoProvider;
    this.apiProvider = apiProvider;
  }

  public BlocklistUpdateWorker get(Context context, WorkerParameters params) {
    return newInstance(context, params, repositoryProvider.get(), blocklistDaoProvider.get(), apiProvider.get());
  }

  public static BlocklistUpdateWorker_Factory create(
      Provider<BlocklistRepository> repositoryProvider, Provider<BlocklistDao> blocklistDaoProvider,
      Provider<BlocklistApi> apiProvider) {
    return new BlocklistUpdateWorker_Factory(repositoryProvider, blocklistDaoProvider, apiProvider);
  }

  public static BlocklistUpdateWorker newInstance(Context context, WorkerParameters params,
      BlocklistRepository repository, BlocklistDao blocklistDao, BlocklistApi api) {
    return new BlocklistUpdateWorker(context, params, repository, blocklistDao, api);
  }
}
