namespace ShieldDNS.Core.Models;

public enum DnsResult { Allowed, Blocked, Cached, ServFail }

public record DnsEvent(
    DateTime Timestamp,
    string Domain,
    DnsResult Result,
    int LatencyMs,
    string? ResolvedIp = null,
    int RiskScore = 0
)
{
    public string ResultIcon => Result switch
    {
        DnsResult.Blocked  => "✗",
        DnsResult.Allowed  => "✓",
        DnsResult.Cached   => "⚡",
        DnsResult.ServFail => "!",
        _ => "?"
    };
}

public class BlocklistDef
{
    public string Id      { get; init; } = "";
    public string Name    { get; init; } = "";
    public string Url     { get; init; } = "";
    public bool Enabled   { get; set; }  = true;
    public string Category { get; init; } = "AD";
    public int DomainCount { get; set; }
}
