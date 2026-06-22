package com.holoraperformance.shielddns.ui.screens;

import com.holoraperformance.shielddns.data.repository.BlocklistRepository;
import com.holoraperformance.shielddns.worker.WorkScheduler;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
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
public final class BlocklistsViewModel_Factory implements Factory<BlocklistsViewModel> {
  private final Provider<BlocklistRepository> repoProvider;

  private final Provider<WorkScheduler> workSchedulerProvider;

  public BlocklistsViewModel_Factory(Provider<BlocklistRepository> repoProvider,
      Provider<WorkScheduler> workSchedulerProvider) {
    this.repoProvider = repoProvider;
    this.workSchedulerProvider = workSchedulerProvider;
  }

  @Override
  public BlocklistsViewModel get() {
    return newInstance(repoProvider.get(), workSchedulerProvider.get());
  }

  public static BlocklistsViewModel_Factory create(Provider<BlocklistRepository> repoProvider,
      Provider<WorkScheduler> workSchedulerProvider) {
    return new BlocklistsViewModel_Factory(repoProvider, workSchedulerProvider);
  }

  public static BlocklistsViewModel newInstance(BlocklistRepository repo,
      WorkScheduler workScheduler) {
    return new BlocklistsViewModel(repo, workScheduler);
  }
}
