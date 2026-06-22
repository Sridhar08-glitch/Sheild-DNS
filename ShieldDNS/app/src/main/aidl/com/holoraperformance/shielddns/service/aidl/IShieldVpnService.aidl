package com.holoraperformance.shielddns.service.aidl;

import com.holoraperformance.shielddns.service.aidl.VpnState;
import com.holoraperformance.shielddns.service.aidl.RealtimeStats;
import com.holoraperformance.shielddns.service.aidl.FirewallRuleParcel;
import com.holoraperformance.shielddns.service.aidl.DnsEventParcel;
import com.holoraperformance.shielddns.service.aidl.RedirectChainParcel;

/**
 * IPC surface between the UI process and the isolated :vpn process.
 */
interface IShieldVpnService {
    VpnState getVpnState();
    RealtimeStats getRealtimeStats();

    void updateWhitelist(String domain);
    void updateFirewallRule(int uid, in FirewallRuleParcel rule);
    void setProtectionLevel(int level);
    void blockDomain(String domain);
    void blockChain(String chainId);

    // Live (in-memory, session-only) data for the Logs / Timeline / Chains UI.
    List<DnsEventParcel> getRecentEvents(int max);
    List<DnsEventParcel> getTimeline(int windowSeconds);
    List<RedirectChainParcel> getChains();
    void clearBuffer();
    void blockDomains(in List<String> domains);
}
