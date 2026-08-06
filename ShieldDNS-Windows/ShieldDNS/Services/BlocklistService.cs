using ShieldDNS.Core;
using ShieldDNS.Core.Models;
using System.IO;
using System.IO.Compression;
using System.Net.Http;
using System.Text;

namespace ShieldDNS.Services;

public class BlocklistService
{
    private readonly DomainMatcher _matcher;
    private readonly HttpClient    _http = new() { Timeout = TimeSpan.FromSeconds(120) };

    public static readonly List<BlocklistDef> DefaultLists =
    [
        new() { Id="oisd_small",    Name="OISD Small",           Url="https://small.oisd.nl/domainswild2",                                                   Enabled=true,  Category="AD"      },
        new() { Id="stevenblack",   Name="StevenBlack Hosts",    Url="https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts",                     Enabled=true,  Category="AD"      },
        new() { Id="hagezi_tif",    Name="Hagezi Threat Intel",  Url="https://raw.githubusercontent.com/hagezi/dns-blocklists/main/hosts/tif.txt",           Enabled=true,  Category="MALWARE" },
        new() { Id="urlhaus",       Name="URLhaus Malware",      Url="https://urlhaus.abuse.ch/downloads/hostfile/",                                         Enabled=true,  Category="MALWARE" },
        new() { Id="adguard_popup", Name="AdGuard Popups",       Url="https://filters.adtidy.org/extension/ublock/filters/19.txt",                           Enabled=true,  Category="POPUP"   },
        new() { Id="oisd_full",     Name="OISD Full (large)",    Url="https://big.oisd.nl/domainswild2",                                                     Enabled=false, Category="AD"      },
    ];

    // These domains are always whitelisted — they will never be blocked by any blocklist.
    // Covers all subdomains: whitelisting "googleapis.com" also allows "fonts.googleapis.com".
    public static readonly string[] TrustedDomains =
    [
        // Google core infrastructure
        "googleapis.com", "gstatic.com", "google.com", "googleusercontent.com",
        "googlevideo.com", "youtube.com", "ytimg.com", "ggpht.com",
        // Cloudflare infrastructure
        "cloudflare.com", "cloudflareinsights.com", "cloudflare-dns.com",
        // Anthropic / Claude
        "anthropic.com", "claude.ai",
        // Microsoft
        "microsoft.com", "microsoftonline.com", "live.com", "windows.net",
        "office.com", "outlook.com", "azure.com", "azureedge.net",
        // GitHub
        "github.com", "githubusercontent.com", "githubassets.com",
        // Common CDN / web infrastructure
        "jsdelivr.net", "unpkg.com", "bootstrapcdn.com", "fontawesome.com",
        "jquery.com", "akamaized.net", "fastly.net", "wp.com",
        // Apple
        "apple.com", "icloud.com",
        // Mozilla
        "mozilla.org", "firefox.com",
        // Common social APIs often embedded in legitimate sites
        "twitter.com", "x.com", "facebook.com", "instagram.com",
        "reddit.com", "imgur.com",
    ];

    public event Action<string>? StatusChanged;
    public event Action<int>?    ProgressChanged;

    public BlocklistService(DomainMatcher matcher) => _matcher = matcher;

    public async Task LoadAllAsync(IEnumerable<BlocklistDef> lists, IProgress<int>? progress = null, CancellationToken ct = default)
    {
        _matcher.Clear();
        var enabled = lists.Where(l => l.Enabled).ToList();
        int done = 0;

        // Load cached lists from disk first (instant).
        foreach (var list in enabled)
        {
            var cached = CachePath(list.Id);
            if (File.Exists(cached))
            {
                var domains = await ParseFileAsync(cached).ConfigureAwait(false);
                _matcher.LoadBlocked(domains);
                list.DomainCount = domains.Count;
                StatusChanged?.Invoke($"Loaded {list.Name} ({list.DomainCount:N0} domains)");
            }
        }

        // Then refresh in background.
        foreach (var list in enabled)
        {
            ct.ThrowIfCancellationRequested();
            await DownloadAndCacheAsync(list, ct).ConfigureAwait(false);
            progress?.Report((int)(++done * 100.0 / enabled.Count));
        }
    }

    public async Task DownloadAndCacheAsync(BlocklistDef list, CancellationToken ct = default)
    {
        try
        {
            StatusChanged?.Invoke($"Downloading {list.Name}…");
            var bytes = await _http.GetByteArrayAsync(list.Url, ct).ConfigureAwait(false);

            // Decompress if gzip.
            if (bytes.Length >= 2 && bytes[0] == 0x1F && bytes[1] == 0x8B)
            {
                using var ms = new MemoryStream(bytes);
                using var gz = new GZipStream(ms, CompressionMode.Decompress);
                using var out_ = new MemoryStream();
                await gz.CopyToAsync(out_, ct).ConfigureAwait(false);
                bytes = out_.ToArray();
            }

            Directory.CreateDirectory(CacheDir());
            await File.WriteAllBytesAsync(CachePath(list.Id), bytes, ct).ConfigureAwait(false);

            var domains = Parse(System.Text.Encoding.UTF8.GetString(bytes));
            _matcher.LoadBlocked(domains);
            list.DomainCount = domains.Count;
            StatusChanged?.Invoke($"Updated {list.Name} ({list.DomainCount:N0} domains)");
        }
        catch (Exception ex)
        {
            StatusChanged?.Invoke($"Failed {list.Name}: {ex.Message}");
        }
    }

    private async Task<List<string>> ParseFileAsync(string path)
    {
        var text = await File.ReadAllTextAsync(path).ConfigureAwait(false);
        return Parse(text);
    }

    private static List<string> Parse(string text)
    {
        var result = new List<string>(4096);
        foreach (var rawLine in text.AsSpan().EnumerateLines())
        {
            var line = rawLine.Trim();
            if (line.IsEmpty || line[0] == '#' || line[0] == '!') continue;

            // Hosts format: "0.0.0.0 ads.example.com"
            var space = line.IndexOf(' ');
            if (space > 0)
            {
                var ip   = line[..space];
                var rest = line[(space + 1)..].Trim();
                if ((ip.SequenceEqual("0.0.0.0") || ip.SequenceEqual("127.0.0.1")) && !rest.IsEmpty)
                {
                    var domain = rest.ToString().Split('#')[0].Trim();
                    if (IsValidDomain(domain)) result.Add(domain);
                    continue;
                }
            }

            // AdGuard / uBlock network rules: ||domain.com^ or ||domain.com^$popup
            // Skip @@||... (whitelist rules) and ||/path rules.
            if (line.StartsWith("||") && !line.StartsWith("@@") && !line.StartsWith("||/"))
            {
                var inner = line[2..]; // strip ||
                var end   = inner.IndexOfAny(['^', '$', '@']);
                var domSpan = end > 0 ? inner[..end] : inner;
                var dom = domSpan.ToString().Trim();
                if (IsValidDomain(dom)) result.Add(dom);
                continue;
            }

            // Skip other filter syntax lines (element hiding, etc.)
            if (line[0] == '@' || line[0] == '|' || line[0] == '[') continue;

            // Plain domain list.
            var d = line.ToString().Split('#')[0].Trim();
            if (IsValidDomain(d)) result.Add(d);
        }
        return result;
    }

    private static bool IsValidDomain(string d) =>
        d.Length is >= 3 and <= 253 && d.Contains('.') && !d.Contains(' ') &&
        !d.StartsWith("localhost") && !d.StartsWith("broadcasthost");

    private static string CacheDir() =>
        Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "ShieldDNS", "blocklists");

    private static string CachePath(string id) => Path.Combine(CacheDir(), $"{id}.txt");
}
