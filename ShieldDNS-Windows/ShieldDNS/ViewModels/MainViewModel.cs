using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using ShieldDNS.Core.Models;
using ShieldDNS.Services;
using System.Collections.ObjectModel;
using System.Windows.Threading;

namespace ShieldDNS.ViewModels;

public partial class MainViewModel : ObservableObject
{
    private readonly DnsHostService _service;
    private readonly Dispatcher     _dispatcher;

    [ObservableProperty] private bool         _isRunning;
    [ObservableProperty] private string       _statusText  = "Ready";
    [ObservableProperty] private string       _toggleLabel = "Enable Protection";
    [ObservableProperty] private int          _blockedToday;
    [ObservableProperty] private int          _queriesTotal;
    [ObservableProperty] private int          _blockedDomains;
    [ObservableProperty] private ShieldLevel  _shieldLevel = ShieldLevel.Normal;
    [ObservableProperty] private bool         _isLoading;

    public ObservableCollection<DnsEvent> RecentActivity { get; } = new();

    public MainViewModel()
    {
        _dispatcher = Dispatcher.CurrentDispatcher;
        _service    = new DnsHostService();

        _service.QueryResolved += ev => _dispatcher.InvokeAsync(() => AddActivity(ev));
        _service.StatusChanged += msg => _dispatcher.InvokeAsync(() => StatusText = msg);
        _service.StatsChanged  += () => _dispatcher.InvokeAsync(RefreshStats);
    }

    [RelayCommand]
    private async Task ToggleAsync()
    {
        IsLoading = true;
        try
        {
            if (IsRunning)
                await _service.StopAsync();
            else
                await _service.StartAsync();

            IsRunning    = _service.IsRunning;
            ToggleLabel  = IsRunning ? "Disable Protection" : "Enable Protection";
        }
        finally { IsLoading = false; }
    }

    partial void OnShieldLevelChanged(ShieldLevel value) => _service.Level = value;

    private void RefreshStats()
    {
        BlockedToday   = _service.BlockedToday;
        QueriesTotal   = _service.QueriesTotal;
        BlockedDomains = _service.TotalBlockedDomains;
    }

    private void AddActivity(DnsEvent ev)
    {
        RecentActivity.Insert(0, ev);
        while (RecentActivity.Count > 200)
            RecentActivity.RemoveAt(RecentActivity.Count - 1);
    }
}
