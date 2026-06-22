package com.holoraperformance.shielddns.di;

import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import okhttp3.OkHttpClient;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("com.holoraperformance.shielddns.di.DownloadClient")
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
public final class NetworkModule_ProvideDownloadClientFactory implements Factory<OkHttpClient> {
  @Override
  public OkHttpClient get() {
    return provideDownloadClient();
  }

  public static NetworkModule_ProvideDownloadClientFactory create() {
    return InstanceHolder.INSTANCE;
  }

  public static OkHttpClient provideDownloadClient() {
    return Preconditions.checkNotNullFromProvides(NetworkModule.INSTANCE.provideDownloadClient());
  }

  private static final class InstanceHolder {
    private static final NetworkModule_ProvideDownloadClientFactory INSTANCE = new NetworkModule_ProvideDownloadClientFactory();
  }
}
