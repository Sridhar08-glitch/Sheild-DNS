using ShieldDNS.Views.Pages;
using System.Windows;

namespace ShieldDNS.Views;

public partial class MainWindow : Window
{
    public MainWindow()
    {
        InitializeComponent();
        ContentFrame.Navigate(new DashboardPage { DataContext = DataContext });
    }

    private void NavDashboard_Click(object sender, RoutedEventArgs e) =>
        ContentFrame.Navigate(new DashboardPage { DataContext = DataContext });

    private void NavActivity_Click(object sender, RoutedEventArgs e) =>
        ContentFrame.Navigate(new ActivityPage { DataContext = DataContext });

    private void NavSettings_Click(object sender, RoutedEventArgs e) =>
        ContentFrame.Navigate(new SettingsPage { DataContext = DataContext });

    private void MinimizeClick(object sender, RoutedEventArgs e) => WindowState = WindowState.Minimized;
    private void MaximizeClick(object sender, RoutedEventArgs e) =>
        WindowState = WindowState == WindowState.Maximized ? WindowState.Normal : WindowState.Maximized;
    private void CloseClick(object sender, RoutedEventArgs e) => Close();
}
