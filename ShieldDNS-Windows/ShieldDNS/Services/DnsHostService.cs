using ShieldDNS.Core;
using ShieldDNS.Core.Models;

namespace ShieldDNS.Services;

/// <summary>Owns and orchestrates the DNS server, engine, and blocklist loading.</summary>
public class DnsHostService : IDisposable
{
    public bool      IsRunning    { get; private set; }
    public int       BlockedToday { get; private set; }
    public int       QueriesTotal { get; private set; }
    public ShieldLevel Level
    {
        get => _engine.Level;
        set => _engine.Level = value;
    }

    public event Action<DnsEvent>?  QueryResolved;
    public event Action<string>?    StatusChanged;
    public event Action?            StatsChanged;

    private readonly DomainMatcher    _matcher  = new();
    private readonly DnsCache         _cache    = new();
    private readonly UpstreamResolver _resolver;
    private readonly DnsResolutionEngine _engine;
    private readonly DnsServer        _server;
    private readonly NetworkService   _network  = new();
    private readonly BlocklistService _blocklist;

    private DateTime _dayReset = DateTime.Today;

    public DnsHostService()
    {
        _resolver  = new UpstreamResolver();
        _engine    = new DnsResolutionEngine(_matcher, _cache, _resolver);
        _server    = new DnsServer(_engine);
        _blocklist = new BlocklistService(_matcher);

        _engine.QueryResolved += OnQuery;
        _blocklist.StatusChanged += s => StatusChanged?.Invoke(s);
        _server.OnError += ex => StatusChanged?.Invoke($"DNS error: {ex.Message}");
    }

    public async Task StartAsync()
    {
        if (IsRunning) return;
        StatusChanged?.Invoke("Starting DNS server…");
        _server.Start();

        var ok = await _network.RedirectDnsAsync().ConfigureAwait(false);
        IsRunning = true;
        StatusChanged?.Invoke(ok ? "Active — DNS redirected" : "Active — set DNS to 127.0.0.1 manually");

        // Load blocklists in background.
        _ = Task.Run(async () =>
        {
            // Always whitelist known-safe domains first so no blocklist can ever override them.
            foreach (var d in BlocklistService.TrustedDomains)
                _matcher.AddWhitelisted(d);

            await _blocklist.LoadAllAsync(BlocklistService.DefaultLists).ConfigureAwait(false);
            StatusChanged?.Invoke($"Blocking {_matcher.BlockedCount:N0} domains");
            StatsChanged?.Invoke();
        });
    }

    public async Task StopAsync()
    {
        if (!IsRunning) return;
        _server.Stop();
        await _network.RestoreAsync().ConfigureAwait(false);
        IsRunning = false;
        StatusChanged?.Invoke("Stopped — DNS restored");
    }

    public int TotalBlockedDomains => _matcher.BlockedCount;

    private void OnQuery(DnsEvent ev)
    {
        if (DateTime.Today != _dayReset) { BlockedToday = 0; _dayReset = DateTime.Today; }
        QueriesTotal++;
        if (ev.Result == DnsResult.Blocked) BlockedToday++;
        QueryResolved?.Invoke(ev);
        StatsChanged?.Invoke();
    }

    public void Dispose()
    {
        _server.Dispose();
        _resolver.Dispose();
    }
}
