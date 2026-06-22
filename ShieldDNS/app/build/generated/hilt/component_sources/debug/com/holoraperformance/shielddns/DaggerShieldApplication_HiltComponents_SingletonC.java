package com.holoraperformance.shielddns;

import android.app.Activity;
import android.app.Service;
import android.content.Context;
import android.view.View;
import androidx.fragment.app.Fragment;
import androidx.hilt.work.HiltWorkerFactory;
import androidx.hilt.work.WorkerAssistedFactory;
import androidx.hilt.work.WorkerFactoryModule_ProvideFactoryFactory;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;
import androidx.work.ListenableWorker;
import androidx.work.WorkerParameters;
import com.holoraperformance.shielddns.core.buffer.RollingDnsBuffer;
import com.holoraperformance.shielddns.core.buffer.SeenBeforeCache;
import com.holoraperformance.shielddns.core.matcher.DomainMatcher;
import com.holoraperformance.shielddns.core.reputation.ReputationScorer;
import com.holoraperformance.shielddns.data.datastore.SettingsDataStore;
import com.holoraperformance.shielddns.data.db.ShieldDatabase;
import com.holoraperformance.shielddns.data.db.dao.BlacklistDao;
import com.holoraperformance.shielddns.data.db.dao.BlockedDomainDao;
import com.holoraperformance.shielddns.data.db.dao.BlocklistDao;
import com.holoraperformance.shielddns.data.db.dao.FirewallDao;
import com.holoraperformance.shielddns.data.db.dao.StatisticsDao;
import com.holoraperformance.shielddns.data.db.dao.WhitelistDao;
import com.holoraperformance.shielddns.data.remote.BlocklistApi;
import com.holoraperformance.shielddns.data.repository.BlacklistRepository;
import com.holoraperformance.shielddns.data.repository.BlocklistRepository;
import com.holoraperformance.shielddns.data.repository.FirewallRepository;
import com.holoraperformance.shielddns.data.repository.SettingsRepository;
import com.holoraperformance.shielddns.data.repository.StatisticsCollector;
import com.holoraperformance.shielddns.data.repository.StatisticsRepository;
import com.holoraperformance.shielddns.data.repository.WhitelistRepository;
import com.holoraperformance.shielddns.di.DataStoreModule_ProvideSettingsDataStoreFactory;
import com.holoraperformance.shielddns.di.DatabaseModule_BlacklistDaoFactory;
import com.holoraperformance.shielddns.di.DatabaseModule_BlockedDomainDaoFactory;
import com.holoraperformance.shielddns.di.DatabaseModule_BlocklistDaoFactory;
import com.holoraperformance.shielddns.di.DatabaseModule_FirewallDaoFactory;
import com.holoraperformance.shielddns.di.DatabaseModule_ProvideDatabaseFactory;
import com.holoraperformance.shielddns.di.DatabaseModule_StatisticsDaoFactory;
import com.holoraperformance.shielddns.di.DatabaseModule_WhitelistDaoFactory;
import com.holoraperformance.shielddns.di.EngineModule_ProvideDomainMatcherFactory;
import com.holoraperformance.shielddns.di.EngineModule_ProvideReputationScorerFactory;
import com.holoraperformance.shielddns.di.EngineModule_ProvideRollingBufferFactory;
import com.holoraperformance.shielddns.di.EngineModule_ProvideSeenBeforeCacheFactory;
import com.holoraperformance.shielddns.di.NetworkModule_ProvideBlocklistApiFactory;
import com.holoraperformance.shielddns.di.NetworkModule_ProvideDownloadClientFactory;
import com.holoraperformance.shielddns.di.NetworkModule_ProvideRetrofitFactory;
import com.holoraperformance.shielddns.domain.usecase.BrowserCompanionManager;
import com.holoraperformance.shielddns.domain.usecase.SettingsBackup;
import com.holoraperformance.shielddns.domain.usecase.VpnController;
import com.holoraperformance.shielddns.service.BootReceiver;
import com.holoraperformance.shielddns.service.BootReceiver_MembersInjector;
import com.holoraperformance.shielddns.service.NotificationActionReceiver;
import com.holoraperformance.shielddns.service.NotificationActionReceiver_MembersInjector;
import com.holoraperformance.shielddns.service.ShieldServiceConnection;
import com.holoraperformance.shielddns.service.ShieldVpnService;
import com.holoraperformance.shielddns.service.ShieldVpnService_MembersInjector;
import com.holoraperformance.shielddns.ui.screens.BlocklistsViewModel;
import com.holoraperformance.shielddns.ui.screens.BlocklistsViewModel_HiltModules;
import com.holoraperformance.shielddns.ui.screens.ChainsViewModel;
import com.holoraperformance.shielddns.ui.screens.ChainsViewModel_HiltModules;
import com.holoraperformance.shielddns.ui.screens.DashboardViewModel;
import com.holoraperformance.shielddns.ui.screens.DashboardViewModel_HiltModules;
import com.holoraperformance.shielddns.ui.screens.DnsViewModel;
import com.holoraperformance.shielddns.ui.screens.DnsViewModel_HiltModules;
import com.holoraperformance.shielddns.ui.screens.FirewallViewModel;
import com.holoraperformance.shielddns.ui.screens.FirewallViewModel_HiltModules;
import com.holoraperformance.shielddns.ui.screens.LogsViewModel;
import com.holoraperformance.shielddns.ui.screens.LogsViewModel_HiltModules;
import com.holoraperformance.shielddns.ui.screens.OnboardingViewModel;
import com.holoraperformance.shielddns.ui.screens.OnboardingViewModel_HiltModules;
import com.holoraperformance.shielddns.ui.screens.ProtectionViewModel;
import com.holoraperformance.shielddns.ui.screens.ProtectionViewModel_HiltModules;
import com.holoraperformance.shielddns.ui.screens.SettingsViewModel;
import com.holoraperformance.shielddns.ui.screens.SettingsViewModel_HiltModules;
import com.holoraperformance.shielddns.ui.screens.StatisticsViewModel;
import com.holoraperformance.shielddns.ui.screens.StatisticsViewModel_HiltModules;
import com.holoraperformance.shielddns.ui.screens.TimelineViewModel;
import com.holoraperformance.shielddns.ui.screens.TimelineViewModel_HiltModules;
import com.holoraperformance.shielddns.ui.screens.WhitelistViewModel;
import com.holoraperformance.shielddns.ui.screens.WhitelistViewModel_HiltModules;
import com.holoraperformance.shielddns.worker.BlocklistUpdateWorker;
import com.holoraperformance.shielddns.worker.BlocklistUpdateWorker_AssistedFactory;
import com.holoraperformance.shielddns.worker.StatisticsAggregateWorker;
import com.holoraperformance.shielddns.worker.StatisticsAggregateWorker_AssistedFactory;
import com.holoraperformance.shielddns.worker.WorkScheduler;
import dagger.hilt.android.ActivityRetainedLifecycle;
import dagger.hilt.android.ViewModelLifecycle;
import dagger.hilt.android.internal.builders.ActivityComponentBuilder;
import dagger.hilt.android.internal.builders.ActivityRetainedComponentBuilder;
import dagger.hilt.android.internal.builders.FragmentComponentBuilder;
import dagger.hilt.android.internal.builders.ServiceComponentBuilder;
import dagger.hilt.android.internal.builders.ViewComponentBuilder;
import dagger.hilt.android.internal.builders.ViewModelComponentBuilder;
import dagger.hilt.android.internal.builders.ViewWithFragmentComponentBuilder;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories;
import dagger.hilt.android.internal.lifecycle.DefaultViewModelFactories_InternalFactoryFactory_Factory;
import dagger.hilt.android.internal.managers.ActivityRetainedComponentManager_LifecycleModule_ProvideActivityRetainedLifecycleFactory;
import dagger.hilt.android.internal.managers.SavedStateHandleHolder;
import dagger.hilt.android.internal.modules.ApplicationContextModule;
import dagger.hilt.android.internal.modules.ApplicationContextModule_ProvideContextFactory;
import dagger.internal.DaggerGenerated;
import dagger.internal.DoubleCheck;
import dagger.internal.IdentifierNameString;
import dagger.internal.KeepFieldType;
import dagger.internal.LazyClassKeyMap;
import dagger.internal.MapBuilder;
import dagger.internal.Preconditions;
import dagger.internal.Provider;
import dagger.internal.SingleCheck;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;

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
public final class DaggerShieldApplication_HiltComponents_SingletonC {
  private DaggerShieldApplication_HiltComponents_SingletonC() {
  }

  public static Builder builder() {
    return new Builder();
  }

  public static final class Builder {
    private ApplicationContextModule applicationContextModule;

    private Builder() {
    }

    public Builder applicationContextModule(ApplicationContextModule applicationContextModule) {
      this.applicationContextModule = Preconditions.checkNotNull(applicationContextModule);
      return this;
    }

    public ShieldApplication_HiltComponents.SingletonC build() {
      Preconditions.checkBuilderRequirement(applicationContextModule, ApplicationContextModule.class);
      return new SingletonCImpl(applicationContextModule);
    }
  }

  private static final class ActivityRetainedCBuilder implements ShieldApplication_HiltComponents.ActivityRetainedC.Builder {
    private final SingletonCImpl singletonCImpl;

    private SavedStateHandleHolder savedStateHandleHolder;

    private ActivityRetainedCBuilder(SingletonCImpl singletonCImpl) {
      this.singletonCImpl = singletonCImpl;
    }

    @Override
    public ActivityRetainedCBuilder savedStateHandleHolder(
        SavedStateHandleHolder savedStateHandleHolder) {
      this.savedStateHandleHolder = Preconditions.checkNotNull(savedStateHandleHolder);
      return this;
    }

    @Override
    public ShieldApplication_HiltComponents.ActivityRetainedC build() {
      Preconditions.checkBuilderRequirement(savedStateHandleHolder, SavedStateHandleHolder.class);
      return new ActivityRetainedCImpl(singletonCImpl, savedStateHandleHolder);
    }
  }

  private static final class ActivityCBuilder implements ShieldApplication_HiltComponents.ActivityC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private Activity activity;

    private ActivityCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
    }

    @Override
    public ActivityCBuilder activity(Activity activity) {
      this.activity = Preconditions.checkNotNull(activity);
      return this;
    }

    @Override
    public ShieldApplication_HiltComponents.ActivityC build() {
      Preconditions.checkBuilderRequirement(activity, Activity.class);
      return new ActivityCImpl(singletonCImpl, activityRetainedCImpl, activity);
    }
  }

  private static final class FragmentCBuilder implements ShieldApplication_HiltComponents.FragmentC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private Fragment fragment;

    private FragmentCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
    }

    @Override
    public FragmentCBuilder fragment(Fragment fragment) {
      this.fragment = Preconditions.checkNotNull(fragment);
      return this;
    }

    @Override
    public ShieldApplication_HiltComponents.FragmentC build() {
      Preconditions.checkBuilderRequirement(fragment, Fragment.class);
      return new FragmentCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, fragment);
    }
  }

  private static final class ViewWithFragmentCBuilder implements ShieldApplication_HiltComponents.ViewWithFragmentC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl;

    private View view;

    private ViewWithFragmentCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        FragmentCImpl fragmentCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
      this.fragmentCImpl = fragmentCImpl;
    }

    @Override
    public ViewWithFragmentCBuilder view(View view) {
      this.view = Preconditions.checkNotNull(view);
      return this;
    }

    @Override
    public ShieldApplication_HiltComponents.ViewWithFragmentC build() {
      Preconditions.checkBuilderRequirement(view, View.class);
      return new ViewWithFragmentCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, fragmentCImpl, view);
    }
  }

  private static final class ViewCBuilder implements ShieldApplication_HiltComponents.ViewC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private View view;

    private ViewCBuilder(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
    }

    @Override
    public ViewCBuilder view(View view) {
      this.view = Preconditions.checkNotNull(view);
      return this;
    }

    @Override
    public ShieldApplication_HiltComponents.ViewC build() {
      Preconditions.checkBuilderRequirement(view, View.class);
      return new ViewCImpl(singletonCImpl, activityRetainedCImpl, activityCImpl, view);
    }
  }

  private static final class ViewModelCBuilder implements ShieldApplication_HiltComponents.ViewModelC.Builder {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private SavedStateHandle savedStateHandle;

    private ViewModelLifecycle viewModelLifecycle;

    private ViewModelCBuilder(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
    }

    @Override
    public ViewModelCBuilder savedStateHandle(SavedStateHandle handle) {
      this.savedStateHandle = Preconditions.checkNotNull(handle);
      return this;
    }

    @Override
    public ViewModelCBuilder viewModelLifecycle(ViewModelLifecycle viewModelLifecycle) {
      this.viewModelLifecycle = Preconditions.checkNotNull(viewModelLifecycle);
      return this;
    }

    @Override
    public ShieldApplication_HiltComponents.ViewModelC build() {
      Preconditions.checkBuilderRequirement(savedStateHandle, SavedStateHandle.class);
      Preconditions.checkBuilderRequirement(viewModelLifecycle, ViewModelLifecycle.class);
      return new ViewModelCImpl(singletonCImpl, activityRetainedCImpl, savedStateHandle, viewModelLifecycle);
    }
  }

  private static final class ServiceCBuilder implements ShieldApplication_HiltComponents.ServiceC.Builder {
    private final SingletonCImpl singletonCImpl;

    private Service service;

    private ServiceCBuilder(SingletonCImpl singletonCImpl) {
      this.singletonCImpl = singletonCImpl;
    }

    @Override
    public ServiceCBuilder service(Service service) {
      this.service = Preconditions.checkNotNull(service);
      return this;
    }

    @Override
    public ShieldApplication_HiltComponents.ServiceC build() {
      Preconditions.checkBuilderRequirement(service, Service.class);
      return new ServiceCImpl(singletonCImpl, service);
    }
  }

  private static final class ViewWithFragmentCImpl extends ShieldApplication_HiltComponents.ViewWithFragmentC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl;

    private final ViewWithFragmentCImpl viewWithFragmentCImpl = this;

    private ViewWithFragmentCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        FragmentCImpl fragmentCImpl, View viewParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;
      this.fragmentCImpl = fragmentCImpl;


    }
  }

  private static final class FragmentCImpl extends ShieldApplication_HiltComponents.FragmentC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final FragmentCImpl fragmentCImpl = this;

    private FragmentCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, ActivityCImpl activityCImpl,
        Fragment fragmentParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;


    }

    @Override
    public DefaultViewModelFactories.InternalFactoryFactory getHiltInternalFactoryFactory() {
      return activityCImpl.getHiltInternalFactoryFactory();
    }

    @Override
    public ViewWithFragmentComponentBuilder viewWithFragmentComponentBuilder() {
      return new ViewWithFragmentCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl, fragmentCImpl);
    }
  }

  private static final class ViewCImpl extends ShieldApplication_HiltComponents.ViewC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl;

    private final ViewCImpl viewCImpl = this;

    private ViewCImpl(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
        ActivityCImpl activityCImpl, View viewParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;
      this.activityCImpl = activityCImpl;


    }
  }

  private static final class ActivityCImpl extends ShieldApplication_HiltComponents.ActivityC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ActivityCImpl activityCImpl = this;

    private ActivityCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, Activity activityParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;


    }

    @Override
    public void injectMainActivity(MainActivity mainActivity) {
      injectMainActivity2(mainActivity);
    }

    @Override
    public DefaultViewModelFactories.InternalFactoryFactory getHiltInternalFactoryFactory() {
      return DefaultViewModelFactories_InternalFactoryFactory_Factory.newInstance(getViewModelKeys(), new ViewModelCBuilder(singletonCImpl, activityRetainedCImpl));
    }

    @Override
    public Map<Class<?>, Boolean> getViewModelKeys() {
      return LazyClassKeyMap.<Boolean>of(MapBuilder.<String, Boolean>newMapBuilder(12).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_BlocklistsViewModel, BlocklistsViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_ChainsViewModel, ChainsViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_DashboardViewModel, DashboardViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_DnsViewModel, DnsViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_FirewallViewModel, FirewallViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_LogsViewModel, LogsViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_OnboardingViewModel, OnboardingViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_ProtectionViewModel, ProtectionViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_SettingsViewModel, SettingsViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_StatisticsViewModel, StatisticsViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_TimelineViewModel, TimelineViewModel_HiltModules.KeyModule.provide()).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_WhitelistViewModel, WhitelistViewModel_HiltModules.KeyModule.provide()).build());
    }

    @Override
    public ViewModelComponentBuilder getViewModelComponentBuilder() {
      return new ViewModelCBuilder(singletonCImpl, activityRetainedCImpl);
    }

    @Override
    public FragmentComponentBuilder fragmentComponentBuilder() {
      return new FragmentCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl);
    }

    @Override
    public ViewComponentBuilder viewComponentBuilder() {
      return new ViewCBuilder(singletonCImpl, activityRetainedCImpl, activityCImpl);
    }

    private MainActivity injectMainActivity2(MainActivity instance) {
      MainActivity_MembersInjector.injectVpnController(instance, singletonCImpl.vpnControllerProvider.get());
      MainActivity_MembersInjector.injectSettingsRepo(instance, singletonCImpl.settingsRepositoryProvider.get());
      return instance;
    }

    @IdentifierNameString
    private static final class LazyClassKeyProvider {
      static String com_holoraperformance_shielddns_ui_screens_StatisticsViewModel = "com.holoraperformance.shielddns.ui.screens.StatisticsViewModel";

      static String com_holoraperformance_shielddns_ui_screens_ChainsViewModel = "com.holoraperformance.shielddns.ui.screens.ChainsViewModel";

      static String com_holoraperformance_shielddns_ui_screens_DashboardViewModel = "com.holoraperformance.shielddns.ui.screens.DashboardViewModel";

      static String com_holoraperformance_shielddns_ui_screens_ProtectionViewModel = "com.holoraperformance.shielddns.ui.screens.ProtectionViewModel";

      static String com_holoraperformance_shielddns_ui_screens_BlocklistsViewModel = "com.holoraperformance.shielddns.ui.screens.BlocklistsViewModel";

      static String com_holoraperformance_shielddns_ui_screens_TimelineViewModel = "com.holoraperformance.shielddns.ui.screens.TimelineViewModel";

      static String com_holoraperformance_shielddns_ui_screens_LogsViewModel = "com.holoraperformance.shielddns.ui.screens.LogsViewModel";

      static String com_holoraperformance_shielddns_ui_screens_OnboardingViewModel = "com.holoraperformance.shielddns.ui.screens.OnboardingViewModel";

      static String com_holoraperformance_shielddns_ui_screens_SettingsViewModel = "com.holoraperformance.shielddns.ui.screens.SettingsViewModel";

      static String com_holoraperformance_shielddns_ui_screens_WhitelistViewModel = "com.holoraperformance.shielddns.ui.screens.WhitelistViewModel";

      static String com_holoraperformance_shielddns_ui_screens_DnsViewModel = "com.holoraperformance.shielddns.ui.screens.DnsViewModel";

      static String com_holoraperformance_shielddns_ui_screens_FirewallViewModel = "com.holoraperformance.shielddns.ui.screens.FirewallViewModel";

      @KeepFieldType
      StatisticsViewModel com_holoraperformance_shielddns_ui_screens_StatisticsViewModel2;

      @KeepFieldType
      ChainsViewModel com_holoraperformance_shielddns_ui_screens_ChainsViewModel2;

      @KeepFieldType
      DashboardViewModel com_holoraperformance_shielddns_ui_screens_DashboardViewModel2;

      @KeepFieldType
      ProtectionViewModel com_holoraperformance_shielddns_ui_screens_ProtectionViewModel2;

      @KeepFieldType
      BlocklistsViewModel com_holoraperformance_shielddns_ui_screens_BlocklistsViewModel2;

      @KeepFieldType
      TimelineViewModel com_holoraperformance_shielddns_ui_screens_TimelineViewModel2;

      @KeepFieldType
      LogsViewModel com_holoraperformance_shielddns_ui_screens_LogsViewModel2;

      @KeepFieldType
      OnboardingViewModel com_holoraperformance_shielddns_ui_screens_OnboardingViewModel2;

      @KeepFieldType
      SettingsViewModel com_holoraperformance_shielddns_ui_screens_SettingsViewModel2;

      @KeepFieldType
      WhitelistViewModel com_holoraperformance_shielddns_ui_screens_WhitelistViewModel2;

      @KeepFieldType
      DnsViewModel com_holoraperformance_shielddns_ui_screens_DnsViewModel2;

      @KeepFieldType
      FirewallViewModel com_holoraperformance_shielddns_ui_screens_FirewallViewModel2;
    }
  }

  private static final class ViewModelCImpl extends ShieldApplication_HiltComponents.ViewModelC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl;

    private final ViewModelCImpl viewModelCImpl = this;

    private Provider<BlocklistsViewModel> blocklistsViewModelProvider;

    private Provider<ChainsViewModel> chainsViewModelProvider;

    private Provider<DashboardViewModel> dashboardViewModelProvider;

    private Provider<DnsViewModel> dnsViewModelProvider;

    private Provider<FirewallViewModel> firewallViewModelProvider;

    private Provider<LogsViewModel> logsViewModelProvider;

    private Provider<OnboardingViewModel> onboardingViewModelProvider;

    private Provider<ProtectionViewModel> protectionViewModelProvider;

    private Provider<SettingsViewModel> settingsViewModelProvider;

    private Provider<StatisticsViewModel> statisticsViewModelProvider;

    private Provider<TimelineViewModel> timelineViewModelProvider;

    private Provider<WhitelistViewModel> whitelistViewModelProvider;

    private ViewModelCImpl(SingletonCImpl singletonCImpl,
        ActivityRetainedCImpl activityRetainedCImpl, SavedStateHandle savedStateHandleParam,
        ViewModelLifecycle viewModelLifecycleParam) {
      this.singletonCImpl = singletonCImpl;
      this.activityRetainedCImpl = activityRetainedCImpl;

      initialize(savedStateHandleParam, viewModelLifecycleParam);

    }

    @SuppressWarnings("unchecked")
    private void initialize(final SavedStateHandle savedStateHandleParam,
        final ViewModelLifecycle viewModelLifecycleParam) {
      this.blocklistsViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 0);
      this.chainsViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 1);
      this.dashboardViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 2);
      this.dnsViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 3);
      this.firewallViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 4);
      this.logsViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 5);
      this.onboardingViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 6);
      this.protectionViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 7);
      this.settingsViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 8);
      this.statisticsViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 9);
      this.timelineViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 10);
      this.whitelistViewModelProvider = new SwitchingProvider<>(singletonCImpl, activityRetainedCImpl, viewModelCImpl, 11);
    }

    @Override
    public Map<Class<?>, javax.inject.Provider<ViewModel>> getHiltViewModelMap() {
      return LazyClassKeyMap.<javax.inject.Provider<ViewModel>>of(MapBuilder.<String, javax.inject.Provider<ViewModel>>newMapBuilder(12).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_BlocklistsViewModel, ((Provider) blocklistsViewModelProvider)).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_ChainsViewModel, ((Provider) chainsViewModelProvider)).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_DashboardViewModel, ((Provider) dashboardViewModelProvider)).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_DnsViewModel, ((Provider) dnsViewModelProvider)).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_FirewallViewModel, ((Provider) firewallViewModelProvider)).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_LogsViewModel, ((Provider) logsViewModelProvider)).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_OnboardingViewModel, ((Provider) onboardingViewModelProvider)).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_ProtectionViewModel, ((Provider) protectionViewModelProvider)).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_SettingsViewModel, ((Provider) settingsViewModelProvider)).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_StatisticsViewModel, ((Provider) statisticsViewModelProvider)).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_TimelineViewModel, ((Provider) timelineViewModelProvider)).put(LazyClassKeyProvider.com_holoraperformance_shielddns_ui_screens_WhitelistViewModel, ((Provider) whitelistViewModelProvider)).build());
    }

    @Override
    public Map<Class<?>, Object> getHiltViewModelAssistedMap() {
      return Collections.<Class<?>, Object>emptyMap();
    }

    @IdentifierNameString
    private static final class LazyClassKeyProvider {
      static String com_holoraperformance_shielddns_ui_screens_BlocklistsViewModel = "com.holoraperformance.shielddns.ui.screens.BlocklistsViewModel";

      static String com_holoraperformance_shielddns_ui_screens_LogsViewModel = "com.holoraperformance.shielddns.ui.screens.LogsViewModel";

      static String com_holoraperformance_shielddns_ui_screens_ChainsViewModel = "com.holoraperformance.shielddns.ui.screens.ChainsViewModel";

      static String com_holoraperformance_shielddns_ui_screens_FirewallViewModel = "com.holoraperformance.shielddns.ui.screens.FirewallViewModel";

      static String com_holoraperformance_shielddns_ui_screens_OnboardingViewModel = "com.holoraperformance.shielddns.ui.screens.OnboardingViewModel";

      static String com_holoraperformance_shielddns_ui_screens_WhitelistViewModel = "com.holoraperformance.shielddns.ui.screens.WhitelistViewModel";

      static String com_holoraperformance_shielddns_ui_screens_DnsViewModel = "com.holoraperformance.shielddns.ui.screens.DnsViewModel";

      static String com_holoraperformance_shielddns_ui_screens_ProtectionViewModel = "com.holoraperformance.shielddns.ui.screens.ProtectionViewModel";

      static String com_holoraperformance_shielddns_ui_screens_SettingsViewModel = "com.holoraperformance.shielddns.ui.screens.SettingsViewModel";

      static String com_holoraperformance_shielddns_ui_screens_TimelineViewModel = "com.holoraperformance.shielddns.ui.screens.TimelineViewModel";

      static String com_holoraperformance_shielddns_ui_screens_StatisticsViewModel = "com.holoraperformance.shielddns.ui.screens.StatisticsViewModel";

      static String com_holoraperformance_shielddns_ui_screens_DashboardViewModel = "com.holoraperformance.shielddns.ui.screens.DashboardViewModel";

      @KeepFieldType
      BlocklistsViewModel com_holoraperformance_shielddns_ui_screens_BlocklistsViewModel2;

      @KeepFieldType
      LogsViewModel com_holoraperformance_shielddns_ui_screens_LogsViewModel2;

      @KeepFieldType
      ChainsViewModel com_holoraperformance_shielddns_ui_screens_ChainsViewModel2;

      @KeepFieldType
      FirewallViewModel com_holoraperformance_shielddns_ui_screens_FirewallViewModel2;

      @KeepFieldType
      OnboardingViewModel com_holoraperformance_shielddns_ui_screens_OnboardingViewModel2;

      @KeepFieldType
      WhitelistViewModel com_holoraperformance_shielddns_ui_screens_WhitelistViewModel2;

      @KeepFieldType
      DnsViewModel com_holoraperformance_shielddns_ui_screens_DnsViewModel2;

      @KeepFieldType
      ProtectionViewModel com_holoraperformance_shielddns_ui_screens_ProtectionViewModel2;

      @KeepFieldType
      SettingsViewModel com_holoraperformance_shielddns_ui_screens_SettingsViewModel2;

      @KeepFieldType
      TimelineViewModel com_holoraperformance_shielddns_ui_screens_TimelineViewModel2;

      @KeepFieldType
      StatisticsViewModel com_holoraperformance_shielddns_ui_screens_StatisticsViewModel2;

      @KeepFieldType
      DashboardViewModel com_holoraperformance_shielddns_ui_screens_DashboardViewModel2;
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final ActivityRetainedCImpl activityRetainedCImpl;

      private final ViewModelCImpl viewModelCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
          ViewModelCImpl viewModelCImpl, int id) {
        this.singletonCImpl = singletonCImpl;
        this.activityRetainedCImpl = activityRetainedCImpl;
        this.viewModelCImpl = viewModelCImpl;
        this.id = id;
      }

      @SuppressWarnings("unchecked")
      @Override
      public T get() {
        switch (id) {
          case 0: // com.holoraperformance.shielddns.ui.screens.BlocklistsViewModel 
          return (T) new BlocklistsViewModel(singletonCImpl.blocklistRepositoryProvider.get(), singletonCImpl.workSchedulerProvider.get());

          case 1: // com.holoraperformance.shielddns.ui.screens.ChainsViewModel 
          return (T) new ChainsViewModel(singletonCImpl.shieldServiceConnectionProvider.get());

          case 2: // com.holoraperformance.shielddns.ui.screens.DashboardViewModel 
          return (T) new DashboardViewModel(singletonCImpl.settingsRepositoryProvider.get(), singletonCImpl.shieldServiceConnectionProvider.get(), singletonCImpl.vpnControllerProvider.get(), singletonCImpl.browserCompanionManagerProvider.get());

          case 3: // com.holoraperformance.shielddns.ui.screens.DnsViewModel 
          return (T) new DnsViewModel(singletonCImpl.settingsRepositoryProvider.get());

          case 4: // com.holoraperformance.shielddns.ui.screens.FirewallViewModel 
          return (T) new FirewallViewModel(singletonCImpl.firewallRepositoryProvider.get(), singletonCImpl.settingsRepositoryProvider.get(), singletonCImpl.shieldServiceConnectionProvider.get());

          case 5: // com.holoraperformance.shielddns.ui.screens.LogsViewModel 
          return (T) new LogsViewModel(singletonCImpl.shieldServiceConnectionProvider.get());

          case 6: // com.holoraperformance.shielddns.ui.screens.OnboardingViewModel 
          return (T) new OnboardingViewModel(singletonCImpl.settingsRepositoryProvider.get(), singletonCImpl.browserCompanionManagerProvider.get());

          case 7: // com.holoraperformance.shielddns.ui.screens.ProtectionViewModel 
          return (T) new ProtectionViewModel(singletonCImpl.settingsRepositoryProvider.get(), singletonCImpl.vpnControllerProvider.get());

          case 8: // com.holoraperformance.shielddns.ui.screens.SettingsViewModel 
          return (T) new SettingsViewModel(singletonCImpl.settingsRepositoryProvider.get(), singletonCImpl.settingsBackupProvider.get(), singletonCImpl.vpnControllerProvider.get(), singletonCImpl.browserCompanionManagerProvider.get());

          case 9: // com.holoraperformance.shielddns.ui.screens.StatisticsViewModel 
          return (T) new StatisticsViewModel(singletonCImpl.statisticsRepositoryProvider.get(), singletonCImpl.shieldServiceConnectionProvider.get());

          case 10: // com.holoraperformance.shielddns.ui.screens.TimelineViewModel 
          return (T) new TimelineViewModel(singletonCImpl.shieldServiceConnectionProvider.get());

          case 11: // com.holoraperformance.shielddns.ui.screens.WhitelistViewModel 
          return (T) new WhitelistViewModel(singletonCImpl.whitelistRepositoryProvider.get(), singletonCImpl.shieldServiceConnectionProvider.get());

          default: throw new AssertionError(id);
        }
      }
    }
  }

  private static final class ActivityRetainedCImpl extends ShieldApplication_HiltComponents.ActivityRetainedC {
    private final SingletonCImpl singletonCImpl;

    private final ActivityRetainedCImpl activityRetainedCImpl = this;

    private Provider<ActivityRetainedLifecycle> provideActivityRetainedLifecycleProvider;

    private ActivityRetainedCImpl(SingletonCImpl singletonCImpl,
        SavedStateHandleHolder savedStateHandleHolderParam) {
      this.singletonCImpl = singletonCImpl;

      initialize(savedStateHandleHolderParam);

    }

    @SuppressWarnings("unchecked")
    private void initialize(final SavedStateHandleHolder savedStateHandleHolderParam) {
      this.provideActivityRetainedLifecycleProvider = DoubleCheck.provider(new SwitchingProvider<ActivityRetainedLifecycle>(singletonCImpl, activityRetainedCImpl, 0));
    }

    @Override
    public ActivityComponentBuilder activityComponentBuilder() {
      return new ActivityCBuilder(singletonCImpl, activityRetainedCImpl);
    }

    @Override
    public ActivityRetainedLifecycle getActivityRetainedLifecycle() {
      return provideActivityRetainedLifecycleProvider.get();
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final ActivityRetainedCImpl activityRetainedCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, ActivityRetainedCImpl activityRetainedCImpl,
          int id) {
        this.singletonCImpl = singletonCImpl;
        this.activityRetainedCImpl = activityRetainedCImpl;
        this.id = id;
      }

      @SuppressWarnings("unchecked")
      @Override
      public T get() {
        switch (id) {
          case 0: // dagger.hilt.android.ActivityRetainedLifecycle 
          return (T) ActivityRetainedComponentManager_LifecycleModule_ProvideActivityRetainedLifecycleFactory.provideActivityRetainedLifecycle();

          default: throw new AssertionError(id);
        }
      }
    }
  }

  private static final class ServiceCImpl extends ShieldApplication_HiltComponents.ServiceC {
    private final SingletonCImpl singletonCImpl;

    private final ServiceCImpl serviceCImpl = this;

    private ServiceCImpl(SingletonCImpl singletonCImpl, Service serviceParam) {
      this.singletonCImpl = singletonCImpl;


    }

    @Override
    public void injectShieldVpnService(ShieldVpnService shieldVpnService) {
      injectShieldVpnService2(shieldVpnService);
    }

    private ShieldVpnService injectShieldVpnService2(ShieldVpnService instance) {
      ShieldVpnService_MembersInjector.injectMatcher(instance, singletonCImpl.provideDomainMatcherProvider.get());
      ShieldVpnService_MembersInjector.injectBuffer(instance, singletonCImpl.provideRollingBufferProvider.get());
      ShieldVpnService_MembersInjector.injectSeenCache(instance, singletonCImpl.provideSeenBeforeCacheProvider.get());
      ShieldVpnService_MembersInjector.injectScorer(instance, singletonCImpl.provideReputationScorerProvider.get());
      ShieldVpnService_MembersInjector.injectStats(instance, singletonCImpl.statisticsCollectorProvider.get());
      ShieldVpnService_MembersInjector.injectBlocklistRepo(instance, singletonCImpl.blocklistRepositoryProvider.get());
      ShieldVpnService_MembersInjector.injectWhitelistRepo(instance, singletonCImpl.whitelistRepositoryProvider.get());
      ShieldVpnService_MembersInjector.injectBlacklistRepo(instance, singletonCImpl.blacklistRepositoryProvider.get());
      ShieldVpnService_MembersInjector.injectFirewallRepo(instance, singletonCImpl.firewallRepositoryProvider.get());
      ShieldVpnService_MembersInjector.injectSettingsRepo(instance, singletonCImpl.settingsRepositoryProvider.get());
      ShieldVpnService_MembersInjector.injectStatsRepo(instance, singletonCImpl.statisticsRepositoryProvider.get());
      return instance;
    }
  }

  private static final class SingletonCImpl extends ShieldApplication_HiltComponents.SingletonC {
    private final ApplicationContextModule applicationContextModule;

    private final SingletonCImpl singletonCImpl = this;

    private Provider<ShieldDatabase> provideDatabaseProvider;

    private Provider<BlocklistRepository> blocklistRepositoryProvider;

    private Provider<OkHttpClient> provideDownloadClientProvider;

    private Provider<Retrofit> provideRetrofitProvider;

    private Provider<BlocklistApi> provideBlocklistApiProvider;

    private Provider<BlocklistUpdateWorker_AssistedFactory> blocklistUpdateWorker_AssistedFactoryProvider;

    private Provider<StatisticsCollector> statisticsCollectorProvider;

    private Provider<StatisticsRepository> statisticsRepositoryProvider;

    private Provider<StatisticsAggregateWorker_AssistedFactory> statisticsAggregateWorker_AssistedFactoryProvider;

    private Provider<WorkScheduler> workSchedulerProvider;

    private Provider<SettingsDataStore> provideSettingsDataStoreProvider;

    private Provider<SettingsRepository> settingsRepositoryProvider;

    private Provider<BlacklistRepository> blacklistRepositoryProvider;

    private Provider<WhitelistRepository> whitelistRepositoryProvider;

    private Provider<ShieldServiceConnection> shieldServiceConnectionProvider;

    private Provider<VpnController> vpnControllerProvider;

    private Provider<BrowserCompanionManager> browserCompanionManagerProvider;

    private Provider<FirewallRepository> firewallRepositoryProvider;

    private Provider<SettingsBackup> settingsBackupProvider;

    private Provider<DomainMatcher> provideDomainMatcherProvider;

    private Provider<RollingDnsBuffer> provideRollingBufferProvider;

    private Provider<SeenBeforeCache> provideSeenBeforeCacheProvider;

    private Provider<ReputationScorer> provideReputationScorerProvider;

    private SingletonCImpl(ApplicationContextModule applicationContextModuleParam) {
      this.applicationContextModule = applicationContextModuleParam;
      initialize(applicationContextModuleParam);

    }

    private BlocklistDao blocklistDao() {
      return DatabaseModule_BlocklistDaoFactory.blocklistDao(provideDatabaseProvider.get());
    }

    private BlockedDomainDao blockedDomainDao() {
      return DatabaseModule_BlockedDomainDaoFactory.blockedDomainDao(provideDatabaseProvider.get());
    }

    private StatisticsDao statisticsDao() {
      return DatabaseModule_StatisticsDaoFactory.statisticsDao(provideDatabaseProvider.get());
    }

    private Map<String, javax.inject.Provider<WorkerAssistedFactory<? extends ListenableWorker>>> mapOfStringAndProviderOfWorkerAssistedFactoryOf(
        ) {
      return MapBuilder.<String, javax.inject.Provider<WorkerAssistedFactory<? extends ListenableWorker>>>newMapBuilder(2).put("com.holoraperformance.shielddns.worker.BlocklistUpdateWorker", ((Provider) blocklistUpdateWorker_AssistedFactoryProvider)).put("com.holoraperformance.shielddns.worker.StatisticsAggregateWorker", ((Provider) statisticsAggregateWorker_AssistedFactoryProvider)).build();
    }

    private HiltWorkerFactory hiltWorkerFactory() {
      return WorkerFactoryModule_ProvideFactoryFactory.provideFactory(mapOfStringAndProviderOfWorkerAssistedFactoryOf());
    }

    private BlacklistDao blacklistDao() {
      return DatabaseModule_BlacklistDaoFactory.blacklistDao(provideDatabaseProvider.get());
    }

    private WhitelistDao whitelistDao() {
      return DatabaseModule_WhitelistDaoFactory.whitelistDao(provideDatabaseProvider.get());
    }

    private FirewallDao firewallDao() {
      return DatabaseModule_FirewallDaoFactory.firewallDao(provideDatabaseProvider.get());
    }

    @SuppressWarnings("unchecked")
    private void initialize(final ApplicationContextModule applicationContextModuleParam) {
      this.provideDatabaseProvider = DoubleCheck.provider(new SwitchingProvider<ShieldDatabase>(singletonCImpl, 2));
      this.blocklistRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<BlocklistRepository>(singletonCImpl, 1));
      this.provideDownloadClientProvider = DoubleCheck.provider(new SwitchingProvider<OkHttpClient>(singletonCImpl, 5));
      this.provideRetrofitProvider = DoubleCheck.provider(new SwitchingProvider<Retrofit>(singletonCImpl, 4));
      this.provideBlocklistApiProvider = DoubleCheck.provider(new SwitchingProvider<BlocklistApi>(singletonCImpl, 3));
      this.blocklistUpdateWorker_AssistedFactoryProvider = SingleCheck.provider(new SwitchingProvider<BlocklistUpdateWorker_AssistedFactory>(singletonCImpl, 0));
      this.statisticsCollectorProvider = DoubleCheck.provider(new SwitchingProvider<StatisticsCollector>(singletonCImpl, 8));
      this.statisticsRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<StatisticsRepository>(singletonCImpl, 7));
      this.statisticsAggregateWorker_AssistedFactoryProvider = SingleCheck.provider(new SwitchingProvider<StatisticsAggregateWorker_AssistedFactory>(singletonCImpl, 6));
      this.workSchedulerProvider = DoubleCheck.provider(new SwitchingProvider<WorkScheduler>(singletonCImpl, 9));
      this.provideSettingsDataStoreProvider = DoubleCheck.provider(new SwitchingProvider<SettingsDataStore>(singletonCImpl, 11));
      this.settingsRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<SettingsRepository>(singletonCImpl, 10));
      this.blacklistRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<BlacklistRepository>(singletonCImpl, 12));
      this.whitelistRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<WhitelistRepository>(singletonCImpl, 13));
      this.shieldServiceConnectionProvider = DoubleCheck.provider(new SwitchingProvider<ShieldServiceConnection>(singletonCImpl, 15));
      this.vpnControllerProvider = DoubleCheck.provider(new SwitchingProvider<VpnController>(singletonCImpl, 14));
      this.browserCompanionManagerProvider = DoubleCheck.provider(new SwitchingProvider<BrowserCompanionManager>(singletonCImpl, 16));
      this.firewallRepositoryProvider = DoubleCheck.provider(new SwitchingProvider<FirewallRepository>(singletonCImpl, 17));
      this.settingsBackupProvider = DoubleCheck.provider(new SwitchingProvider<SettingsBackup>(singletonCImpl, 18));
      this.provideDomainMatcherProvider = DoubleCheck.provider(new SwitchingProvider<DomainMatcher>(singletonCImpl, 19));
      this.provideRollingBufferProvider = DoubleCheck.provider(new SwitchingProvider<RollingDnsBuffer>(singletonCImpl, 20));
      this.provideSeenBeforeCacheProvider = DoubleCheck.provider(new SwitchingProvider<SeenBeforeCache>(singletonCImpl, 21));
      this.provideReputationScorerProvider = DoubleCheck.provider(new SwitchingProvider<ReputationScorer>(singletonCImpl, 22));
    }

    @Override
    public void injectShieldApplication(ShieldApplication shieldApplication) {
      injectShieldApplication2(shieldApplication);
    }

    @Override
    public void injectBootReceiver(BootReceiver bootReceiver) {
      injectBootReceiver2(bootReceiver);
    }

    @Override
    public void injectNotificationActionReceiver(
        NotificationActionReceiver notificationActionReceiver) {
      injectNotificationActionReceiver2(notificationActionReceiver);
    }

    @Override
    public Set<Boolean> getDisableFragmentGetContextFix() {
      return Collections.<Boolean>emptySet();
    }

    @Override
    public ActivityRetainedComponentBuilder retainedComponentBuilder() {
      return new ActivityRetainedCBuilder(singletonCImpl);
    }

    @Override
    public ServiceComponentBuilder serviceComponentBuilder() {
      return new ServiceCBuilder(singletonCImpl);
    }

    private ShieldApplication injectShieldApplication2(ShieldApplication instance) {
      ShieldApplication_MembersInjector.injectWorkerFactory(instance, hiltWorkerFactory());
      ShieldApplication_MembersInjector.injectWorkScheduler(instance, workSchedulerProvider.get());
      ShieldApplication_MembersInjector.injectBlocklistRepo(instance, blocklistRepositoryProvider.get());
      return instance;
    }

    private BootReceiver injectBootReceiver2(BootReceiver instance2) {
      BootReceiver_MembersInjector.injectSettingsRepo(instance2, settingsRepositoryProvider.get());
      return instance2;
    }

    private NotificationActionReceiver injectNotificationActionReceiver2(
        NotificationActionReceiver instance3) {
      NotificationActionReceiver_MembersInjector.injectBlacklistRepo(instance3, blacklistRepositoryProvider.get());
      NotificationActionReceiver_MembersInjector.injectWhitelistRepo(instance3, whitelistRepositoryProvider.get());
      return instance3;
    }

    private static final class SwitchingProvider<T> implements Provider<T> {
      private final SingletonCImpl singletonCImpl;

      private final int id;

      SwitchingProvider(SingletonCImpl singletonCImpl, int id) {
        this.singletonCImpl = singletonCImpl;
        this.id = id;
      }

      @SuppressWarnings("unchecked")
      @Override
      public T get() {
        switch (id) {
          case 0: // com.holoraperformance.shielddns.worker.BlocklistUpdateWorker_AssistedFactory 
          return (T) new BlocklistUpdateWorker_AssistedFactory() {
            @Override
            public BlocklistUpdateWorker create(Context context, WorkerParameters params) {
              return new BlocklistUpdateWorker(context, params, singletonCImpl.blocklistRepositoryProvider.get(), singletonCImpl.blocklistDao(), singletonCImpl.provideBlocklistApiProvider.get());
            }
          };

          case 1: // com.holoraperformance.shielddns.data.repository.BlocklistRepository 
          return (T) new BlocklistRepository(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule), singletonCImpl.blocklistDao(), singletonCImpl.blockedDomainDao());

          case 2: // com.holoraperformance.shielddns.data.db.ShieldDatabase 
          return (T) DatabaseModule_ProvideDatabaseFactory.provideDatabase(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 3: // com.holoraperformance.shielddns.data.remote.BlocklistApi 
          return (T) NetworkModule_ProvideBlocklistApiFactory.provideBlocklistApi(singletonCImpl.provideRetrofitProvider.get());

          case 4: // retrofit2.Retrofit 
          return (T) NetworkModule_ProvideRetrofitFactory.provideRetrofit(singletonCImpl.provideDownloadClientProvider.get());

          case 5: // @com.holoraperformance.shielddns.di.DownloadClient okhttp3.OkHttpClient 
          return (T) NetworkModule_ProvideDownloadClientFactory.provideDownloadClient();

          case 6: // com.holoraperformance.shielddns.worker.StatisticsAggregateWorker_AssistedFactory 
          return (T) new StatisticsAggregateWorker_AssistedFactory() {
            @Override
            public StatisticsAggregateWorker create(Context context2, WorkerParameters params2) {
              return new StatisticsAggregateWorker(context2, params2, singletonCImpl.statisticsRepositoryProvider.get());
            }
          };

          case 7: // com.holoraperformance.shielddns.data.repository.StatisticsRepository 
          return (T) new StatisticsRepository(singletonCImpl.statisticsDao(), singletonCImpl.statisticsCollectorProvider.get());

          case 8: // com.holoraperformance.shielddns.data.repository.StatisticsCollector 
          return (T) new StatisticsCollector();

          case 9: // com.holoraperformance.shielddns.worker.WorkScheduler 
          return (T) new WorkScheduler(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 10: // com.holoraperformance.shielddns.data.repository.SettingsRepository 
          return (T) new SettingsRepository(singletonCImpl.provideSettingsDataStoreProvider.get());

          case 11: // com.holoraperformance.shielddns.data.datastore.SettingsDataStore 
          return (T) DataStoreModule_ProvideSettingsDataStoreFactory.provideSettingsDataStore(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 12: // com.holoraperformance.shielddns.data.repository.BlacklistRepository 
          return (T) new BlacklistRepository(singletonCImpl.blacklistDao());

          case 13: // com.holoraperformance.shielddns.data.repository.WhitelistRepository 
          return (T) new WhitelistRepository(singletonCImpl.whitelistDao());

          case 14: // com.holoraperformance.shielddns.domain.usecase.VpnController 
          return (T) new VpnController(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule), singletonCImpl.settingsRepositoryProvider.get(), singletonCImpl.workSchedulerProvider.get(), singletonCImpl.shieldServiceConnectionProvider.get());

          case 15: // com.holoraperformance.shielddns.service.ShieldServiceConnection 
          return (T) new ShieldServiceConnection(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 16: // com.holoraperformance.shielddns.domain.usecase.BrowserCompanionManager 
          return (T) new BrowserCompanionManager(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule));

          case 17: // com.holoraperformance.shielddns.data.repository.FirewallRepository 
          return (T) new FirewallRepository(ApplicationContextModule_ProvideContextFactory.provideContext(singletonCImpl.applicationContextModule), singletonCImpl.firewallDao());

          case 18: // com.holoraperformance.shielddns.domain.usecase.SettingsBackup 
          return (T) new SettingsBackup(singletonCImpl.settingsRepositoryProvider.get(), singletonCImpl.whitelistRepositoryProvider.get(), singletonCImpl.blacklistRepositoryProvider.get());

          case 19: // com.holoraperformance.shielddns.core.matcher.DomainMatcher 
          return (T) EngineModule_ProvideDomainMatcherFactory.provideDomainMatcher();

          case 20: // com.holoraperformance.shielddns.core.buffer.RollingDnsBuffer 
          return (T) EngineModule_ProvideRollingBufferFactory.provideRollingBuffer();

          case 21: // com.holoraperformance.shielddns.core.buffer.SeenBeforeCache 
          return (T) EngineModule_ProvideSeenBeforeCacheFactory.provideSeenBeforeCache();

          case 22: // com.holoraperformance.shielddns.core.reputation.ReputationScorer 
          return (T) EngineModule_ProvideReputationScorerFactory.provideReputationScorer();

          default: throw new AssertionError(id);
        }
      }
    }
  }
}
