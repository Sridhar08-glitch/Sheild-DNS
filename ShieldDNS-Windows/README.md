<div align="center">

[← Back to All Projects](../README.md)

<br/>

# 🖥️ ShieldDNS — Windows App

**System-wide DNS ad blocker for Windows. Blocks ads in every app, not just your browser.**

[![Version](https://img.shields.io/badge/version-1.0.0-3B82F6?style=for-the-badge)](.)
[![Platform](https://img.shields.io/badge/Windows_10+-required-3B82F6?style=for-the-badge&logo=windows&logoColor=white)](.)
[![.NET](https://img.shields.io/badge/.NET_10-WPF-8B5CF6?style=for-the-badge&logo=dotnet&logoColor=white)](.)
[![Author](https://img.shields.io/badge/author-Sridhar_Mahalingam-00D98B?style=for-the-badge&logo=github)](https://github.com/Sridhar08-glitch)

</div>

---

## ✨ Features

| Feature | Description |
|---------|-------------|
| 🌐 **DNS-Level Blocking** | Runs a local DNS server at `127.0.0.1:53` — blocks ads before any app can connect |
| 🛡️ **System-Wide** | Covers every app on your PC — browsers, Spotify, games, Windows telemetry |
| 📋 **Multiple Blocklists** | OISD Small, StevenBlack, Hagezi, URLhaus, AdGuard Popups — all loaded at startup |
| ✅ **Trusted Whitelist** | Google APIs, Cloudflare, Claude, Microsoft, GitHub — never blocked |
| ⚡ **Fast Cache** | DNS cache means repeated queries resolve instantly |
| 📊 **Live Dashboard** | See blocked count, total queries, and live activity log |
| 🎛️ **Shield Levels** | Normal / Strict / Nuclear — control how aggressive blocking is |
| 🔄 **Auto Redirect** | Automatically sets your system DNS to `127.0.0.1` on start, restores on stop |

---

## 🖼️ UI Overview

```
┌─────────────────────────────────────────────────────────┐
│  🛡 ShieldDNS         [DNS Filter]              − □ ×  │
├──────────┬──────────────────────────────────────────────┤
│          │                                              │
│  NAVIGATION              DASHBOARD                      │
│  ────────                                               │
│  ● Dashboard    │    ╔══════════════════╗               │
│  ○ Activity     │    ║   🛡             ║               │
│  ○ Settings     │    ║   PROTECTED      ║               │
│                 │    ╚══════════════════╝               │
│                 │    [  Stop Shield   ]                 │
│                 │                                       │
│                 │    Blocked  Queries  Domains          │
│                 │    1,234    5,678    28,000            │
│                 │                                       │
│  ● Active       │    Shield Level: Normal               │
└──────────┴──────────────────────────────────────────────┘
```

---

## 🚀 Installation

### Option A — Run from publish folder

```powershell
# Clone repo
git clone https://github.com/Sridhar08-glitch/Sheild-DNS.git
cd Sheild-DNS/ShieldDNS-Windows

# Publish (requires .NET 10 SDK)
dotnet publish ShieldDNS\ShieldDNS.csproj -c Release -o ShieldDNS\publish

# Run (requires Administrator)
.\ShieldDNS\publish\ShieldDNS.exe
```

> ⚠️ **Must run as Administrator** — redirecting system DNS requires elevated permissions

### Option B — Create Start Menu / Desktop shortcut

```powershell
# After publishing, run this to create shortcuts
.\create-shortcuts.ps1
```

### Option C — Build installer (requires Inno Setup 6)

```powershell
.\build-installer.ps1
# Output: ShieldDNS-Setup.exe
```

---

## 🧠 How It Works

```
All apps on your PC
        │
        ▼
  DNS Query (e.g. ads.doubleclick.net)
        │
        ▼
  ShieldDNS at 127.0.0.1:53
        │
        ├── In whitelist? (googleapis.com, cloudflare.com...) → ✅ Resolve normally
        │
        ├── In blocklist? (ads.doubleclick.net...) → ❌ Return 0.0.0.0 (blocked)
        │
        └── Not found → Forward to upstream DNS (Cloudflare 1.1.1.1)
                                │
                                └── CNAME uncloaking: if CNAME target is blocked → also block original
```

---

## 📋 Blocklists

| List | Category | Domains | Enabled by Default |
|------|----------|---------|-------------------|
| OISD Small | Ads | ~100K | ✅ Yes |
| StevenBlack Hosts | Ads + Tracking | ~60K | ✅ Yes |
| Hagezi Threat Intel | Malware | ~800K | ✅ Yes |
| URLhaus | Malware URLs | ~20K | ✅ Yes |
| AdGuard Popups | Popups | ~5K | ✅ Yes |
| OISD Full | Everything | ~1M+ | ❌ Optional |

---

## 🔒 Trusted Domains (Never Blocked)

These are always whitelisted regardless of which blocklist is enabled:

`googleapis.com` · `gstatic.com` · `google.com` · `youtube.com` · `cloudflare.com` · `anthropic.com` · `claude.ai` · `microsoft.com` · `github.com` · `jsdelivr.net` · `fastly.net` and more

---

## 📁 Project Structure

```
ShieldDNS-Windows/
├── ShieldDNS/
│   ├── App.xaml                    # Color theme & global styles (navy + teal)
│   ├── Views/
│   │   ├── MainWindow.xaml         # Main window with sidebar navigation
│   │   └── Pages/
│   │       ├── DashboardPage.xaml  # Hero shield + stats
│   │       ├── ActivityPage.xaml   # Live DNS query log
│   │       └── SettingsPage.xaml   # Blocklists + DNS upstream + shield level
│   ├── ViewModels/
│   │   └── MainViewModel.cs        # MVVM with CommunityToolkit
│   ├── Core/
│   │   ├── DnsServer.cs            # UDP DNS server on 127.0.0.1:53
│   │   ├── DnsResolutionEngine.cs  # Whitelist → Blocklist → Cache → Upstream
│   │   ├── DomainMatcher.cs        # Fast domain lookup with parent-domain walking
│   │   └── DnsCache.cs             # In-memory TTL cache
│   └── Services/
│       ├── BlocklistService.cs     # Download + parse filter lists
│       ├── DnsHostService.cs       # Orchestrates everything
│       └── NetworkService.cs       # Redirects system DNS
├── setup.iss                       # Inno Setup installer script
├── build-installer.ps1             # Build script → ShieldDNS-Setup.exe
└── create-shortcuts.ps1            # Creates desktop + start menu shortcuts
```

---

## 🔧 Requirements

| Requirement | Version |
|-------------|---------|
| OS | Windows 10 / 11 |
| .NET SDK (to build) | .NET 10 |
| Permissions | Administrator |

---

<div align="center">

[← Back to All Projects](../README.md) &nbsp;|&nbsp; [Browser Extension →](../ShieldDNS-Extension/README.md) &nbsp;|&nbsp; [Android App →](../ShieldDNS/README.md)

<br/>

Made with ❤️ by **Sridhar Mahalingam**

</div>
