package com.holoraperformance.shielddns.ui.screens;

import com.holoraperformance.shielddns.data.repository.SettingsRepository;
import com.holoraperformance.shielddns.domain.usecase.BrowserCompanionManager;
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
public final class OnboardingViewModel_Factory implements Factory<OnboardingViewModel> {
  private final Provider<SettingsRepository> settingsRepoProvider;

  private final Provider<BrowserCompanionManager> browserProvider;

  public OnboardingViewModel_Factory(Provider<SettingsRepository> settingsRepoProvider,
      Provider<BrowserCompanionManager> browserProvider) {
    this.settingsRepoProvider = settingsRepoProvider;
    this.browserProvider = browserProvider;
  }

  @Override
  public OnboardingViewModel get() {
    return newInstance(settingsRepoProvider.get(), browserProvider.get());
  }

  public static OnboardingViewModel_Factory create(
      Provider<SettingsRepository> settingsRepoProvider,
      Provider<BrowserCompanionManager> browserProvider) {
    return new OnboardingViewModel_Factory(settingsRepoProvider, browserProvider);
  }

  public static OnboardingViewModel newInstance(SettingsRepository settingsRepo,
      BrowserCompanionManager browser) {
    return new OnboardingViewModel(settingsRepo, browser);
  }
}
