using System.Collections.Concurrent;

namespace ShieldDNS.Core;

/// <summary>Thread-safe domain matching with parent-domain coverage.</summary>
public class DomainMatcher
{
    private readonly ConcurrentDictionary<string, byte> _blocked    = new(StringComparer.OrdinalIgnoreCase);
    private readonly ConcurrentDictionary<string, byte> _whitelisted = new(StringComparer.OrdinalIgnoreCase);

    public int BlockedCount => _blocked.Count;

    public bool IsBlocked(string domain)
    {
        if (string.IsNullOrEmpty(domain)) return false;
        domain = domain.TrimEnd('.').ToLowerInvariant();

        // Exact match first.
        if (_blocked.ContainsKey(domain)) return true;

        // Walk parent domains: "ads.example.com" → "example.com" → "com"
        int dot = domain.IndexOf('.');
        while (dot >= 0 && dot < domain.Length - 1)
        {
            var parent = domain[(dot + 1)..];
            if (_blocked.ContainsKey(parent)) return true;
            dot = domain.IndexOf('.', dot + 1);
        }
        return false;
    }

    public bool IsWhitelisted(string domain)
    {
        domain = domain.TrimEnd('.').ToLowerInvariant();
        if (_whitelisted.ContainsKey(domain)) return true;

        // Walk parent domains: "fonts.googleapis.com" → "googleapis.com"
        int dot = domain.IndexOf('.');
        while (dot >= 0 && dot < domain.Length - 1)
        {
            var parent = domain[(dot + 1)..];
            if (_whitelisted.ContainsKey(parent)) return true;
            dot = domain.IndexOf('.', dot + 1);
        }
        return false;
    }

    public void AddBlocked(string domain)
    {
        domain = domain.TrimEnd('.').ToLowerInvariant();
        if (!string.IsNullOrEmpty(domain))
            _blocked.TryAdd(domain, 0);
    }

    public void AddWhitelisted(string domain) =>
        _whitelisted.TryAdd(domain.TrimEnd('.').ToLowerInvariant(), 0);

    public void LoadBlocked(IEnumerable<string> domains)
    {
        foreach (var d in domains)
            AddBlocked(d);
    }

    public void Clear() => _blocked.Clear();

    /// <summary>Registrable domain: "ads.example.co.uk" → "example.co.uk"</summary>
    public static string Registrable(string domain)
    {
        domain = domain.TrimEnd('.').ToLowerInvariant();
        var parts = domain.Split('.');
        return parts.Length >= 2 ? string.Join(".", parts[^2..]) : domain;
    }
}
