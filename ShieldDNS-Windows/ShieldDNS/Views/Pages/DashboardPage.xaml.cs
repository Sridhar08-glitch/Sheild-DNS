using ShieldDNS.ViewModels;
using System.Windows;
using System.Windows.Media.Animation;

namespace ShieldDNS.Views.Pages;

public partial class DashboardPage : System.Windows.Controls.Page
{
    private Storyboard? _pulseStoryboard;
    private MainViewModel? _vm;

    public DashboardPage()
    {
        InitializeComponent();
        Loaded += OnLoaded;
    }

    private void OnLoaded(object sender, RoutedEventArgs e)
    {
        _vm = DataContext as MainViewModel;
        if (_vm == null) return;

        _pulseStoryboard = (Storyboard)Resources["PulseGlow"];
        _vm.PropertyChanged += (_, args) =>
        {
            if (args.PropertyName == nameof(_vm.IsRunning))
                UpdateShieldAnimation(_vm.IsRunning);
            if (args.PropertyName == nameof(_vm.BlockedToday))
                TriggerCountBump();
        };

        if (_vm.IsRunning) UpdateShieldAnimation(true);
    }

    private void UpdateShieldAnimation(bool running)
    {
        Dispatcher.InvokeAsync(() =>
        {
            if (running) _pulseStoryboard?.Begin(this, true);
            else         _pulseStoryboard?.Stop(this);
        });
    }

    private void TriggerCountBump()
    {
        Dispatcher.InvokeAsync(() =>
        {
            var sb = (Storyboard)Resources["ScaleBump"];
            sb.Begin(this, true);
        });
    }

    private void ShieldBtn_Click(object sender, RoutedEventArgs e)
    {
        // Button click handled by command; show spin ring while loading.
        var spinSb  = (Storyboard)Resources["Spin"];
        LoadingRing.Visibility = Visibility.Visible;
        spinSb.Begin(this, true);

        if (_vm != null && !_vm.IsLoading)
        {
            spinSb.Stop(this);
            LoadingRing.Visibility = Visibility.Collapsed;
        }
    }
}
