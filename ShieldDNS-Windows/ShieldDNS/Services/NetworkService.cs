using System.Diagnostics;
using System.Net.NetworkInformation;

namespace ShieldDNS.Services;

/// <summary>Changes Windows DNS adapter settings to point to our local server.</summary>
public class NetworkService
{
    private readonly List<(string adapter, string[] originalDns)> _saved = new();

    public async Task<bool> RedirectDnsAsync(string localIp = "127.0.0.1")
    {
        _saved.Clear();
        var adapters = GetActiveAdapters();
        bool anyOk = false;

        foreach (var adapter in adapters)
        {
            try
            {
                var props = adapter.GetIPProperties();
                var original = props.DnsAddresses
                    .Select(a => a.ToString())
                    .Where(a => a != localIp)
                    .ToArray();
                _saved.Add((adapter.Name, original));

                await RunNetshAsync($"interface ip set dns name=\"{adapter.Name}\" static {localIp} primary").ConfigureAwait(false);
                anyOk = true;
            }
            catch { /* skip adapter */ }
        }
        return anyOk;
    }

    public async Task RestoreAsync()
    {
        foreach (var (adapter, dns) in _saved)
        {
            try
            {
                if (dns.Length == 0)
                {
                    await RunNetshAsync($"interface ip set dns name=\"{adapter}\" dhcp").ConfigureAwait(false);
                }
                else
                {
                    await RunNetshAsync($"interface ip set dns name=\"{adapter}\" static {dns[0]} primary").ConfigureAwait(false);
                    for (int i = 1; i < dns.Length; i++)
                        await RunNetshAsync($"interface ip add dns name=\"{adapter}\" {dns[i]} index={i + 1}").ConfigureAwait(false);
                }
            }
            catch { /* best effort */ }
        }
        _saved.Clear();
    }

    private static IEnumerable<NetworkInterface> GetActiveAdapters() =>
        NetworkInterface.GetAllNetworkInterfaces()
            .Where(n => n.OperationalStatus == OperationalStatus.Up
                     && n.NetworkInterfaceType is not NetworkInterfaceType.Loopback
                                              and not NetworkInterfaceType.Tunnel);

    private static Task RunNetshAsync(string args) => Task.Run(() =>
    {
        var psi = new ProcessStartInfo("netsh", args)
        {
            UseShellExecute        = false,
            CreateNoWindow         = true,
            RedirectStandardOutput = true,
            RedirectStandardError  = true,
        };
        using var proc = Process.Start(psi);
        proc?.WaitForExit(5000);
    });
}
