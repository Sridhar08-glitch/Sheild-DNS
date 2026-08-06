using ShieldDNS.Core.Models;

namespace ShieldDNS.Core;

public class DnsResolutionEngine
{
    public ShieldLevel Level { get; set; } = ShieldLevel.Normal;
    public bool        Paused { get; set; }

    public event Action<DnsEvent>? QueryResolved;

    private readonly DomainMatcher    _matcher;
    private readonly DnsCache         _cache;
    private readonly UpstreamResolver _resolver;

    public DnsResolutionEngine(DomainMatcher matcher, DnsCache cache, UpstreamResolver resolver)
    {
        _matcher  = matcher;
        _cache    = cache;
        _resolver = resolver;
    }

    public async Task<byte[]> HandleAsync(byte[] query, CancellationToken ct = default)
    {
        var startMs = Environment.TickCount64;
        DnsMessage? parsed;
        try { parsed = DnsMessage.Parse(query); }
        catch
        {
            var fb = await _resolver.ResolveAsync(query, ct).ConfigureAwait(false);
            return fb ?? DnsMessage.ServFail(query);
        }

        var name = parsed.PrimaryName;
        if (string.IsNullOrEmpty(name))
        {
            var fb = await _resolver.ResolveAsync(query, ct).ConfigureAwait(false);
            return fb ?? DnsMessage.ServFail(query);
        }

        var type = parsed.PrimaryType;

        if (Paused)
            return await ResolveAndRecord(query, parsed, name, type, startMs, DnsResult.Allowed, ct).ConfigureAwait(false);

        // 1. Cache hit.
        var cached = _cache.Get(name, type);
        if (cached != null)
        {
            if (cached.Decision == CacheDecision.Block)
            {
                Emit(name, DnsResult.Blocked, 0, startMs);
                return DnsMessage.NxDomain(query);
            }
            if (cached.ResponseBytes != null)
            {
                DnsMessage.RewriteId(cached.ResponseBytes, parsed.Id);
                Emit(name, DnsResult.Cached, 0, startMs);
                return cached.ResponseBytes;
            }
        }

        // 2. Whitelist.
        if (_matcher.IsWhitelisted(name))
            return await ResolveAndRecord(query, parsed, name, type, startMs, DnsResult.Allowed, ct).ConfigureAwait(false);

        // 3. Blocklist.
        if (_matcher.IsBlocked(name))
        {
            _cache.PutBlock(name, type);
            Emit(name, DnsResult.Blocked, 0, startMs);
            return DnsMessage.NxDomain(query);
        }

        // 4. Resolve upstream → CNAME uncloak.
        return await ResolveAndRecord(query, parsed, name, type, startMs, DnsResult.Allowed, ct).ConfigureAwait(false);
    }

    private async Task<byte[]> ResolveAndRecord(
        byte[] query, DnsMessage parsed, string name, ushort type,
        long startMs, DnsResult expectedResult, CancellationToken ct)
    {
        var responseWire = await _resolver.ResolveAsync(query, ct).ConfigureAwait(false);
        if (responseWire == null)
        {
            Emit(name, DnsResult.ServFail, 0, startMs);
            return DnsMessage.ServFail(query);
        }

        // CNAME uncloaking.
        var respMsg = DnsMessage.TryParse(responseWire);
        if (respMsg != null)
        {
            foreach (var hop in respMsg.CnameHops)
            {
                if (_matcher.IsBlocked(hop))
                {
                    _cache.PutBlock(name, type);
                    if (!_matcher.IsWhitelisted(name)) _matcher.AddBlocked(name);
                    Emit(name, DnsResult.Blocked, 0, startMs);
                    return DnsMessage.NxDomain(query);
                }
            }

            _cache.PutAllow(name, type, responseWire, respMsg.MinTtl);
        }

        DnsMessage.RewriteId(responseWire, parsed.Id);
        Emit(name, expectedResult, respMsg?.FirstIp, startMs);
        return responseWire;
    }

    private void Emit(string domain, DnsResult result, string? ip, long startMs) =>
        Emit(domain, result, (int)(Environment.TickCount64 - startMs), ip, 0, startMs);

    private void Emit(string domain, DnsResult result, int latency, long startMs) =>
        Emit(domain, result, latency, null, 0, startMs);

    private void Emit(string domain, DnsResult result, string? ip, long startMs, int risk = 0)
    {
        var ev = new DnsEvent(DateTime.Now, domain, result,
            (int)(Environment.TickCount64 - startMs), ip, risk);
        QueryResolved?.Invoke(ev);
    }

    private void Emit(string domain, DnsResult result, int latency, string? ip, int risk, long startMs)
    {
        var ev = new DnsEvent(DateTime.Now, domain, result,
            (int)(Environment.TickCount64 - startMs), ip, risk);
        QueryResolved?.Invoke(ev);
    }
}
