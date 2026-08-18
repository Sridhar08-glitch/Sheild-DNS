<div align="center">

[← Back to All Projects](../README.md)

<br/>

# 📱 ShieldDNS — Android App

**System-wide ad, tracker & malware blocker for Android. No root. Blocks in every app.**

[![Version](https://img.shields.io/badge/version-1.0.0-F59E0B?style=for-the-badge)](.)
[![Android](https://img.shields.io/badge/Android_8+-required-F59E0B?style=for-the-badge&logo=android&logoColor=white)](.)
[![Kotlin](https://img.shields.io/badge/Kotlin_2.0-Jetpack_Compose-F59E0B?style=for-the-badge&logo=kotlin&logoColor=white)](.)
[![Author](https://img.shields.io/badge/author-Sridhar_Mahalingam-00D98B?style=for-the-badge&logo=github)](https://github.com/Sridhar08-glitch)

</div>

---

## Table of Contents

- [What It Does](#what-it-does)
- [Features](#features)
- [UI Overview](#ui-overview)
- [How It Works](#how-it-works)
  - [The 5-Layer Blocking Pipeline](#the-5-layer-blocking-pipeline)
  - [Beyond Static Lists](#beyond-static-lists)
  - [Shield Levels](#shield-levels)
- [Upstream Resolvers (DoH / DoT)](#upstream-resolvers-doh--dot)
- [Blocklists](#blocklists)
- [Installation](#installation)
- [Build Variants](#build-variants)
- [Tech Stack & Versions](#tech-stack--versions)
- [Project Structure](#project-structure)
- [Testing](#testing)
- [Requirements](#requirements)

---

## What It Does

ShieldDNS runs a **local VPN tunnel** on your phone. It does not send your traffic anywhere — the "VPN" is a loopback that lets the app intercept **DNS queries** (the "what IP is `example.com`?" lookups every app makes). Each query is checked against blocklists and a behavioural scoring engine:

- **Ad / tracker / malware domain?** → the query is answered with `0.0.0.0` (blocked, the ad never loads).
- **Safe domain?** → forwarded to an encrypted upstream resolver (DoH/DoT) and the real IP is returned.

Because filtering happens at the DNS layer, it works in **every app** — YouTube, Instagram, games, browsers — with **no root** and **no per-app setup**.

---

## Features

| Feature | Description |
|---------|-------------|
| 🌐 **VPN-Based DNS** | Local VPN tunnel — all DNS queries pass through ShieldDNS before reaching the internet |
| 🚫 **No Root Needed** | Uses Android's built-in `VpnService` API — works on any Android 8+ device |
| 📱 **System-Wide** | Blocks ads in YouTube, Instagram, games, browsers — every app on your phone |
| 🔐 **Encrypted Upstream** | Forwards clean queries over DNS-over-HTTPS / DNS-over-TLS (Cloudflare, Quad9, AdGuard, Mullvad, Google) |
| 📋 **Multiple Blocklists** | OISD Small, StevenBlack, Hagezi Threat Intel, URLhaus, AdGuard Popups |
| 🎭 **CNAME Uncloaking** | Walks *every* hop of the CNAME chain, catching first-party-disguised trackers that domain-only blockers miss |
| 🧠 **Reputation Scoring** | Live 0–100 domain score from entropy, risky TLDs, homoglyph look-alikes & visit frequency — quarantines or auto-blocks suspicious domains, decays over time to avoid false positives |
| 🔗 **Redirect-Chain Detection** | Reconstructs multi-hop redirect chains from a rolling DNS buffer, scored by hop count, IP-block diversity & timing |
| 🧱 **Per-App Firewall** | Block individual apps on Wi-Fi, mobile data, or roaming — enforced at the DNS layer |
| ⚡ **Fast Matching** | Bloom-filter prefilter + Patricia trie + LFU hot cache — millions of domains, microsecond lookups |
| 🎛️ **Shield Levels** | Normal / Aggressive / Nuclear — dial detection aggressiveness from near-zero-FP to burst-detecting |
| 📊 **Live Stats** | Real-time blocked-request count, per-domain query log, active redirect chains |
| 🔄 **Auto-Update** | Blocklists refresh in the background via WorkManager; survives reboot via a boot receiver |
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
   ShieldDNS local VPN tunnel  ──►  5-layer blocking pipeline
      │
      ├── Blocked?  → ❌ Return 0.0.0.0                    (ad never loads)
      │
      └── Safe?     → 🔐 Forward over DoH/DoT to resolver → return real IP
```

> The VPN only intercepts DNS queries — your actual internet traffic is unaffected and never routed through a third party.

### The 5-Layer Blocking Pipeline

Every domain is resolved through `DomainMatcher`, ordered **fastest-first** so the common case is nearly free:

| # | Layer | Purpose |
|---|-------|---------|
| 1 | **Session whitelist** | User-allowed domains short-circuit to ALLOW immediately |
| 2 | **LFU hot cache** | Recently-seen decisions are returned from memory (no re-computation) |
| 3 | **Session blacklist** | Runtime "block this domain/chain" rules added while the shield runs |
| 4 | **Bloom prefilter** | If *no* suffix of the host is even possibly listed → definitely not blocked (cache & return) |
| 5 | **Patricia trie** | Authoritative exact / subtree / wildcard match against millions of blocklist entries |

### Beyond Static Lists

Static blocklists only catch *known* domains. ShieldDNS layers on behavioural detection to catch the rest:

- **🎭 CNAME Uncloaking** — trackers hide as `analytics.yoursite.com` → CNAME → `tracker.evil.com`. ShieldDNS inspects **every hop** of the CNAME chain, not just the queried name.
- **🧠 Reputation Scoring** — each domain earns a live 0–100 score from signals like high subdomain entropy, risky TLDs, homoglyph look-alikes (`g00gle.com`), and how often you actually visit it. Scores **decay over time** so a one-off spike never permanently blocks a legitimate site.
- **🔗 Redirect-Chain Detection** — reconstructs multi-hop redirect chains from a rolling DNS buffer, scoring them by hop count, IP-block (/24) diversity, and inter-hop timing to distinguish real ad-redirect chains from normal page loads.

### Shield Levels

| Level | Static list | Redirect chains | Reputation scoring | Burst detection |
|-------|:-----------:|:---------------:|:------------------:|:---------------:|
| **Normal** | ✅ | ✅ (detect only) | Conservative (auto-block ≥ 90, no quarantine) | ❌ |
| **Aggressive** | ✅ | ✅ + auto-block | Full (auto-block ≥ 80, quarantine ≥ 60) | ❌ |
| **Nuclear** | ✅ | ✅ + auto-block | Full + new-domain quarantine (multi-signal) | ✅ |

*Normal* is tuned for near-zero false positives; *Nuclear* is maximally aggressive and best for high-risk browsing.

---

## Upstream Resolvers (DoH / DoT)

Clean queries are forwarded over **encrypted** DNS. Bootstrap IPs are baked into the build so the resolver is reachable *before* the tunnel is up (avoiding a chicken-and-egg DNS loop):

| Provider | Protocol | Notes |
|----------|----------|-------|
| Cloudflare | DoH | `cloudflare-dns.com` |
| Cloudflare Family | DoH | Adult/malware filtering upstream |
| Quad9 | DoH + DoT | Malware-blocking resolver |
| AdGuard | DoH | Ad-blocking resolver |
| Mullvad | DoH | Privacy-focused, no logging |
| Google | DoH | `dns.google` |

---

## Blocklists

| List | Category | Enabled |
|------|----------|---------|
| OISD Small | Ads & Tracking | ✅ Yes |
| StevenBlack Hosts | Ads + Malware | ✅ Yes |
| Hagezi Threat Intel (TIF) | Malware | ✅ Yes |
| URLhaus | Malware URLs | ✅ Yes |
| AdGuard Popups | Popup Domains | ✅ Yes |
| OISD Full | Everything | ❌ Optional |

Blocklist assets are downloaded (gzip-compressed) via a Gradle task and bundled so the app works offline:

```bash
./gradlew downloadBlocklistAssets
```

At runtime, `BlocklistUpdateWorker` refreshes them periodically in the background via WorkManager.

---

## Installation

### Build from Source

**Requirements:** Android Studio Ladybug+, JDK 17, Android SDK 35

```bash
# Clone the repo
git clone https://github.com/Sridhar08-glitch/Sheild-DNS.git
cd Sheild-DNS/ShieldDNS

# (Optional) refresh blocklist assets
./gradlew downloadBlocklistAssets

# Build debug APK
./gradlew assembleDebug

# Install on a connected device
./gradlew installDebug
```

### Install APK directly

1. Go to [Releases](https://github.com/Sridhar08-glitch/Sheild-DNS/releases)
2. Download `ShieldDNS.apk`
3. Enable **Install from unknown sources** in Android settings
4. Install the APK, then grant the **VPN connection** prompt on first launch

---

## Build Variants

| | `debug` | `release` |
|--|---------|-----------|
| Application ID | `com.sridhar.shielddns.debug` | `com.sridhar.shielddns` |
| Code shrinking (R8) | ❌ off | ✅ minify + resource shrink |
| Certificate pinning | ❌ off | ✅ on |
| Logging (Timber) | ✅ verbose | ❌ off |
| Signing | debug key | release keystore (falls back to debug if absent — see `SIGNING.md`) |

---

## Tech Stack & Versions

| Layer | Technology | Version |
|-------|------------|---------|
| Language | Kotlin | 2.0.21 |
| Build | Android Gradle Plugin / KSP | 8.6.1 / 2.0.21-1.0.26 |
| JDK / JVM target | Java | 17 |
| SDK | compile / target / min | 35 / 35 / 26 |
| UI | Jetpack Compose (BOM) | 2024.09.03 |
| Design system | Material 3 | 1.3.0 |
| Navigation | Navigation Compose | 2.8.2 |
| Architecture | MVVM + Clean Architecture | — |
| DI | Hilt (Dagger) | 2.52 |
| Database | Room | 2.6.1 |
| Preferences | DataStore | 1.1.1 |
| Background work | WorkManager | 2.9.1 |
| VPN / IPC | Android `VpnService` + AIDL | — |
| Networking | OkHttp / Retrofit | 4.12.0 / 2.11.0 |
| Async | Coroutines + Flow | 1.9.0 |
| Serialization | kotlinx.serialization | 1.7.3 |
| Images / animation | Coil / Lottie | 2.7.0 / 6.5.2 |
| Logging (debug) | Timber / LeakCanary | 5.0.1 / 2.14 |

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
│   │   ├── model/                    # Domain models (ShieldLevel, providers…)
│   │   └── usecase/                  # VPN controller, backup, companion
│   ├── di/                           # Hilt modules
│   ├── service/
│   │   ├── ShieldVpnService.kt       # Local VPN DNS tunnel (foreground service)
│   │   ├── BootReceiver.kt           # Restart shield after reboot
│   │   └── aidl/                     # IPC parcels for VPN control
│   ├── ui/
│   │   ├── screens/                  # Compose screens + ViewModels
│   │   ├── components/               # Reusable UI components
│   │   ├── navigation/               # Nav graph + destinations
│   │   └── theme/                    # Colors, typography, theme
│   ├── worker/                       # Blocklist update + stats workers
│   └── util/                         # Constants, helpers, root detection
├── app/build.gradle.kts
└── gradle/libs.versions.toml         # Version catalog (all dependency versions)
```

---

## Testing

The project ships with unit, integration, and microbenchmark suites:

| Tool | Purpose |
|------|---------|
| JUnit 4 · MockK · Turbine | Unit tests for engine, matcher, scoring, ViewModels (Flow testing) |
| Room Testing · MockWebServer | DB migrations & network layer |
| Espresso · Compose UI Test | Instrumented UI tests |
| Jetpack Microbenchmark | Performance benchmarks for the matching hot path |

```bash
./gradlew test                 # unit tests
./gradlew connectedAndroidTest # instrumented tests (device/emulator required)
```

---

## Requirements

| | Minimum |
|--|---------|
| Android | 8.0 (API 26) |
| RAM | 2 GB |
| Storage | 50 MB |
| Root | Not required |
| Permission | VPN (`BIND_VPN_SERVICE`) — granted on first launch |

---

<div align="center">

[← Back to All Projects](../README.md) &nbsp;|&nbsp; [Browser Extension →](../ShieldDNS-Extension/README.md) &nbsp;|&nbsp; [Windows App →](../ShieldDNS-Windows/README.md)

<br/>

Made with ❤️ by **Sridhar Mahalingam**

</div>
