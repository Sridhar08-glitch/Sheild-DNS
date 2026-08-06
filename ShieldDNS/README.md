<div align="center">

[← Back to All Projects](../README.md)

<br/>

# 📱 ShieldDNS — Android App

**System-wide ad blocker for Android. No root required. Blocks ads in every app.**

[![Version](https://img.shields.io/badge/version-1.0.0-F59E0B?style=for-the-badge)](.)
[![Android](https://img.shields.io/badge/Android_7+-required-F59E0B?style=for-the-badge&logo=android&logoColor=white)](.)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-F59E0B?style=for-the-badge&logo=kotlin&logoColor=white)](.)
[![Author](https://img.shields.io/badge/author-Sridhar-00D98B?style=for-the-badge&logo=github)](https://github.com/Sridhar08-glitch)

</div>

---

## Features

| Feature | Description |
|---------|-------------|
| 🌐 **VPN-Based DNS** | Creates a local VPN tunnel — all DNS queries pass through ShieldDNS before reaching the internet |
| 🚫 **No Root Needed** | Uses Android's built-in VPN API — works on any Android 7+ device |
| 📱 **System-Wide** | Blocks ads in YouTube, Instagram, games, browsers — every app on your phone |
| 📋 **Multiple Blocklists** | OISD Small, StevenBlack, Hagezi, URLhaus, AdGuard Popups |
| 🎭 **CNAME Uncloaking** | Walks *every* hop of the CNAME chain, catching first-party-disguised trackers that domain-only blockers miss |
| 🧠 **Reputation Scoring** | Live 0–100 domain score from entropy, risky TLDs, homoglyph look-alikes, and frequency — quarantines or auto-blocks suspicious domains, decays over time to avoid false positives |
| 🔗 **Redirect-Chain Detection** | Reconstructs multi-hop redirect chains from a rolling DNS buffer, scored by hop count, IP-block diversity, and timing |
| 🧱 **Per-App Firewall** | Block individual apps on Wi-Fi, mobile data, or roaming — enforced at the DNS layer |
| ⚡ **Fast Matching** | Bloom-filter prefilter + Patricia trie + LFU hot cache — millions of domains, microsecond lookups |
| 🎛️ **Shield Levels** | Normal / Aggressive / Nuclear — dial detection aggressiveness from near-zero-FP to burst-detecting |
| 📊 **Live Stats** | Real-time blocked request count and query log |
| 🔒 **Private** | No data leaves your device — all filtering is local |

---

## UI Overview

```
┌─────────────────────┐
│  ShieldDNS      ⚙️  │
├─────────────────────┤
│                     │
│         🛡          │
│    ● PROTECTED      │
│                     │
│  ┌─────────────┐    │
│  │ Stop Shield │    │
│  └─────────────┘    │
│                     │
│  1,234    5,678     │
│  Blocked  Queries   │
│                     │
│  Shield Level       │
│ ○ Normal ●Aggressive│
│                     │
│  Recent Activity    │
│  ✗ ads.google.com   │
│  ✓ api.github.com   │
│  ✗ track.ad.net     │
└─────────────────────┘
```

---

## Installation

### Build from Source

**Requirements:** Android Studio Hedgehog+, JDK 17+, Android SDK 34

```bash
# Clone the repo
git clone https://github.com/Sridhar08-glitch/adblocker.git
cd adblocker/ShieldDNS

# Build debug APK
./gradlew assembleDebug

# Install on connected device
./gradlew installDebug
```

### Install APK directly

1. Go to [Releases](https://github.com/Sridhar08-glitch/adblocker/releases)
2. Download `ShieldDNS.apk`
3. Enable **Install from unknown sources** in Android settings
4. Install the APK

---

## How It Works

```
Android device
      │
      ▼
   Any app makes a network request
      │
      ▼
   DNS Query  (e.g. ad.doubleclick.net)
      │
      ▼
   ShieldDNS local VPN tunnel
      │
      ├── In blocklist? → ❌ Return 0.0.0.0  (blocked)
      │
      └── Safe?         → ✅ Forward to 1.1.1.1 → return real IP
```

> The VPN only intercepts DNS queries — your actual internet traffic is unaffected.

---

## Blocklists

| List | Category | Enabled |
|------|----------|---------|
| OISD Small | Ads & Tracking | ✅ Yes |
| StevenBlack Hosts | Ads + Malware | ✅ Yes |
| Hagezi Threat Intel | Malware | ✅ Yes |
| URLhaus | Malware URLs | ✅ Yes |
| AdGuard Popups | Popup Domains | ✅ Yes |
| OISD Full | Everything | ❌ Optional |

---

## Project Structure

```
ShieldDNS/
├── app/src/main/java/com/sridhar/shielddns/
│   ├── MainActivity.kt               # Entry point
│   ├── ShieldApplication.kt          # Hilt app class
│   ├── core/
│   │   ├── dns/                      # Resolution engine, cache, CNAME uncloaking
│   │   ├── matcher/                  # Bloom filter, trie, LFU cache, parser
│   │   ├── firewall/                 # Per-app firewall enforcement
│   │   ├── redirectchain/            # Redirect-chain & burst detection
│   │   ├── reputation/               # Domain reputation scoring
│   │   ├── buffer/                   # Rolling DNS event buffer
│   │   └── vpn/                      # Packet utils, socket protection
│   ├── data/
│   │   ├── db/                       # Room database (entities + DAOs)
│   │   ├── datastore/                # Settings DataStore
│   │   ├── remote/                   # Blocklist download API
│   │   └── repository/               # Data layer
│   ├── domain/
│   │   ├── model/                    # Domain models
│   │   └── usecase/                  # VPN controller, backup, companion
│   ├── di/                           # Hilt modules
│   ├── service/
│   │   ├── ShieldVpnService.kt       # Local VPN DNS tunnel
│   │   └── aidl/                     # IPC parcels for VPN control
│   ├── ui/
│   │   ├── screens/                  # Compose screens + ViewModels
│   │   ├── components/               # Reusable UI components
│   │   ├── navigation/               # Nav graph + destinations
│   │   └── theme/                    # Colors, typography, theme
│   ├── worker/                       # Blocklist update + stats workers
│   └── util/                         # Constants, helpers, root detection
└── build.gradle.kts
```

---

## Tech Stack

| Layer | Technology |
|-------|------------|
| Language | Kotlin |
| UI | Jetpack Compose |
| Architecture | MVVM + Clean Architecture |
| DI | Hilt |
| Database | Room |
| VPN | Android VpnService API |
| Async | Kotlin Coroutines + Flow |

---

## Requirements

| | Minimum |
|--|---------|
| Android | 7.0 (API 24) |
| RAM | 2 GB |
| Storage | 50 MB |
| Root | Not required |

---

<div align="center">

[← Back to All Projects](../README.md) &nbsp;|&nbsp; [Browser Extension →](../ShieldDNS-Extension/README.md) &nbsp;|&nbsp; [Windows App →](../ShieldDNS-Windows/README.md)

<br/>

Made with ❤️ by **Sridhar**

</div>
