using System.IO;
using System.Windows;
using System.Windows.Threading;

namespace ShieldDNS;

public partial class App : Application
{
    protected override void OnStartup(StartupEventArgs e)
    {
        DispatcherUnhandledException += OnDispatcherException;
        AppDomain.CurrentDomain.UnhandledException += OnDomainException;
        TaskScheduler.UnobservedTaskException += OnTaskException;
        base.OnStartup(e);
    }

    private static void Log(string msg)
    {
        var path = Path.Combine(
            Environment.GetFolderPath(Environment.SpecialFolder.Desktop),
            "ShieldDNS_crash.txt");
        File.AppendAllText(path, $"[{DateTime.Now:HH:mm:ss}] {msg}\n");
    }

    private void OnDispatcherException(object s, DispatcherUnhandledExceptionEventArgs e)
    {
        Log("DISPATCHER: " + e.Exception);
        MessageBox.Show(e.Exception.ToString(), "ShieldDNS Error", MessageBoxButton.OK, MessageBoxImage.Error);
        e.Handled = true;
    }

    private static void OnDomainException(object s, UnhandledExceptionEventArgs e)
    {
        Log("DOMAIN: " + e.ExceptionObject);
    }

    private static void OnTaskException(object? s, UnobservedTaskExceptionEventArgs e)
    {
        Log("TASK: " + e.Exception);
        e.SetObserved();
    }
}
