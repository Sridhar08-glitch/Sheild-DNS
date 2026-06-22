package com.holoraperformance.shielddns;

import androidx.hilt.work.HiltWorkerFactory;
import com.holoraperformance.shielddns.data.repository.BlocklistRepository;
import com.holoraperformance.shielddns.worker.WorkScheduler;
import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.QualifierMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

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
public final class ShieldApplication_MembersInjector implements MembersInjector<ShieldApplication> {
  private final Provider<HiltWorkerFactory> workerFactoryProvider;

  private final Provider<WorkScheduler> workSchedulerProvider;

  private final Provider<BlocklistRepository> blocklistRepoProvider;

  public ShieldApplication_MembersInjector(Provider<HiltWorkerFactory> workerFactoryProvider,
      Provider<WorkScheduler> workSchedulerProvider,
      Provider<BlocklistRepository> blocklistRepoProvider) {
    this.workerFactoryProvider = workerFactoryProvider;
    this.workSchedulerProvider = workSchedulerProvider;
    this.blocklistRepoProvider = blocklistRepoProvider;
  }

  public static MembersInjector<ShieldApplication> create(
      Provider<HiltWorkerFactory> workerFactoryProvider,
      Provider<WorkScheduler> workSchedulerProvider,
      Provider<BlocklistRepository> blocklistRepoProvider) {
    return new ShieldApplication_MembersInjector(workerFactoryProvider, workSchedulerProvider, blocklistRepoProvider);
  }

  @Override
  public void injectMembers(ShieldApplication instance) {
    injectWorkerFactory(instance, workerFactoryProvider.get());
    injectWorkScheduler(instance, workSchedulerProvider.get());
    injectBlocklistRepo(instance, blocklistRepoProvider.get());
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.ShieldApplication.workerFactory")
  public static void injectWorkerFactory(ShieldApplication instance,
      HiltWorkerFactory workerFactory) {
    instance.workerFactory = workerFactory;
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.ShieldApplication.workScheduler")
  public static void injectWorkScheduler(ShieldApplication instance, WorkScheduler workScheduler) {
    instance.workScheduler = workScheduler;
  }

  @InjectedFieldSignature("com.holoraperformance.shielddns.ShieldApplication.blocklistRepo")
  public static void injectBlocklistRepo(ShieldApplication instance,
      BlocklistRepository blocklistRepo) {
    instance.blocklistRepo = blocklistRepo;
  }
}
