using System.Collections.Concurrent;

namespace ShieldDNS.Core;

public enum CacheDecision { Allow, Block }

public class CacheEntry
{
    public CacheDecision Decision { get; init; }
    public byte[]? ResponseBytes  { get; init; }
    public DateTime ExpiresAt     { get; init; }
    public bool IsExpired         => DateTime.UtcNow > ExpiresAt;
}

/// <summary>Thread-safe LRU DNS response cache.</summary>
public class DnsCache
{
    private readonly int _maxEntries;
    private readonly ConcurrentDictionary<string, CacheEntry> _cache = new(StringComparer.OrdinalIgnoreCase);

    public DnsCache(int maxEntries = 4096) => _maxEntries = maxEntries;

    public CacheEntry? Get(string domain, ushort type)
    {
        var key = $"{domain}:{type}";
        if (_cache.TryGetValue(key, out var entry) && !entry.IsExpired)
            return entry;
        _cache.TryRemove(key, out _);
        return null;
    }

    public void PutBlock(string domain, ushort type, int ttlSeconds = 300)
    {
        Put(domain, type, new CacheEntry
        {
            Decision  = CacheDecision.Block,
            ExpiresAt = DateTime.UtcNow.AddSeconds(ttlSeconds),
        });
    }

    public void PutAllow(string domain, ushort type, byte[] response, uint ttlSeconds)
    {
        var ttl = Math.Clamp((int)ttlSeconds, 5, 86_400);
        Put(domain, type, new CacheEntry
        {
            Decision      = CacheDecision.Allow,
            ResponseBytes = response,
            ExpiresAt     = DateTime.UtcNow.AddSeconds(ttl),
        });
    }

    private void Put(string domain, ushort type, CacheEntry entry)
    {
        if (_cache.Count >= _maxEntries) Evict();
        _cache[$"{domain}:{type}"] = entry;
    }

    private void Evict()
    {
        // Remove expired entries first; then oldest if still over limit.
        var expired = _cache.Where(kv => kv.Value.IsExpired).Select(kv => kv.Key).Take(512).ToList();
        foreach (var k in expired) _cache.TryRemove(k, out _);
        if (_cache.Count >= _maxEntries)
        {
            var oldest = _cache.Keys.Take(256).ToList();
            foreach (var k in oldest) _cache.TryRemove(k, out _);
        }
    }

    public void Clear() => _cache.Clear();
}
