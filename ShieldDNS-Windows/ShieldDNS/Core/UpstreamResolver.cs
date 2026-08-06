using System.Net;
using System.Net.Http;
using System.Net.Http.Headers;

namespace ShieldDNS.Core;

/// <summary>DNS-over-HTTPS upstream resolver. Single HttpClient reused for connection pooling.</summary>
public class UpstreamResolver : IDisposable
{
    private static readonly MediaTypeHeaderValue DnsMessageType = new("application/dns-message");

    private readonly HttpClient _http;
    private readonly string _primaryUrl;
    private readonly string _fallbackUrl;

    public UpstreamResolver(
        string primaryUrl   = "https://cloudflare-dns.com/dns-query",
        string fallbackUrl  = "https://dns.google/dns-query",
        int timeoutMs       = 2000)
    {
        _primaryUrl  = primaryUrl;
        _fallbackUrl = fallbackUrl;

        var handler = new SocketsHttpHandler
        {
            // Preserve HTTP/2 connections across queries.
            PooledConnectionLifetime  = TimeSpan.FromMinutes(10),
            PooledConnectionIdleTimeout = TimeSpan.FromMinutes(2),
            EnableMultipleHttp2Connections = true,
        };
        _http = new HttpClient(handler)
        {
            Timeout = TimeSpan.FromMilliseconds(timeoutMs),
        };
        _http.DefaultRequestHeaders.Add("Accept", "application/dns-message");
    }

    public async Task<byte[]?> ResolveAsync(byte[] queryWire, CancellationToken ct = default)
    {
        var resp = await QueryDoH(_primaryUrl, queryWire, ct).ConfigureAwait(false);
        if (resp != null) return resp;
        return await QueryDoH(_fallbackUrl, queryWire, ct).ConfigureAwait(false);
    }

    private async Task<byte[]?> QueryDoH(string url, byte[] wire, CancellationToken ct)
    {
        try
        {
            using var content = new ByteArrayContent(wire);
            content.Headers.ContentType = DnsMessageType;
            using var resp = await _http.PostAsync(url, content, ct).ConfigureAwait(false);
            if (!resp.IsSuccessStatusCode) return null;
            return await resp.Content.ReadAsByteArrayAsync(ct).ConfigureAwait(false);
        }
        catch { return null; }
    }

    public void Dispose() => _http.Dispose();
}
