# ShieldDNS

<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" alt="ShieldDNS Logo" width="120" height="120"/>
</p>

<p align="center">
  On-device, encrypted-DNS ad / tracker / malware / redirect firewall for Android.
  <br/>
  Sideload-only. No Play Store. No Google. No cloud. No telemetry.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-26%2B-green?style=for-the-badge&logo=android" alt="Android 8.0+"/>
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin" alt="Kotlin"/>
  <img src="https://img.shields.io/badge/Jetpack_Compose-Material_3-6200EE?style=for-the-badge&logo=jetpackcompose" alt="Jetpack Compose"/>
  <img src="https://img.shields.io/badge/DNS-DoH_%2F_DoT_%2F_Plain-0078D4?style=for-the-badge" alt="Encrypted DNS"/>
  <img src="https://img.shields.io/badge/License-Proprietary-red?style=for-the-badge" alt="License"/>
</p>

---

## Table of Contents

- [About the Project](#about-the-project)
- [Key Features](#key-features)
- [Architecture Overview](#architecture-overview)
- [Operating Modes](#operating-modes)
- [Shield Levels](#shield-levels)
- [Tech Stack](#tech-stack)
- [DNS Decision Engine](#dns-decision-engine)
- [Domain Matching Engine](#domain-matching-engine)
- [Quick Start](#quick-start)
- [Project Structure](#project-structure)
- [DNS Providers](#dns-providers)
- [Per-App Firewall](#per-app-firewall)
- [Privacy](#privacy)
- [Build Status](#build-status)
- [Signing & Release](#signing--release)
- [Contributing](#contributing)

---

## About the Project

ShieldDNS is a fully on-device DNS firewall for Android. It intercepts every DNS query your phone makes by running a local VPN tunnel — **no traffic leaves your device through a third-party proxy.** Ads, trackers, malware domains, and redirect chains are blocked at the DNS layer before any connection is ever established.

- **Package:** `com.holoraperformance.shielddns`
- **Min SDK:** 26 (Android 8.0 Oreo) · **Target SDK:** 35
- **Process isolation:** VPN logic runs in a dedicated `:vpn` process, separated from the UI
- **No Play Services. No Firebase. No analytics. No telemetry.**
- The only outbound traffic ShieldDNS ever makes is (1) encrypted DNS resolution and (2) optional blocklist updates.

> **Platform note:** This is an Android-native app built on `VpnService`, a TUN packet loop, AIDL IPC, and a `:vpn` isolated process. An iOS port would require an entirely separate Swift / `NEDNSProxyProvider` codebase — nothing here is shared with iOS.

---

## Key Features

### 🛡️ Protection
- Static blocklist with Bloom prefilter + Patricia trie for sub-millisecond lookups
- CNAME uncloaking — every resolved hop is checked, not just the queried name
- Redirect-chain and burst-query detection (Aggressive / Nuclear modes)
- Multi-signal reputation scoring with automatic quarantine
- Kill switch — DNS leaks blocked when the VPN is down (Android 10+)

### ⚡ Performance
- Bloom filter + LFU hot-cache eliminates redundant trie lookups
- 32-coroutine bounded DNS dispatcher — upstream latency never blocks the TUN read loop
- All packet processing happens in-memory; zero disk I/O on the critical path
- Battery targets: **< 2 %/day** (Light Mode) · **< 5 %/day** (Full-VPN Mode)

### 🔐 Encrypted DNS
- DNS-over-HTTPS (DoH) · DNS-over-TLS (DoT) · Plain DNS (fallback)
- Primary + secondary provider auto-failover
- Certificate-pinned upstreams via `network_security_config.xml`
- Cloudflare, Google, Quad9, NextDNS, AdGuard, and custom provider support

### 🎨 UI / UX
- Pure Jetpack Compose — Material 3 dark theme, no XML layouts
- Type-safe navigation (Kotlin Serialization routes)
- Live DNS event log, chain visualiser, statistics dashboard
- Per-app firewall management, whitelist editor, blocklist manager

---

## Architecture Overview

```
┌─────────────────────────────────────────────┐
│                  UI Process                 │
│  Compose Screens ──► ViewModels ──► AIDL   │
└───────────────────────┬─────────────────────┘
                        │ IShieldVpnService (AIDL)
┌───────────────────────▼─────────────────────┐
│              :vpn Isolated Process          │
│                                             │
│  ShieldVpnService (VpnService)              │
│    │                                        │
│    ├── TUN Packet Loop (32 coroutines)      │
│    │     └── DnsResolutionEngine            │
│    │           ├── DomainMatcher            │
│    │           │    ├── BloomFilter         │
│    │           │    └── Patricia Trie       │
│    │           ├── ReputationScorer         │
│    │           ├── ChainDetector            │
│    │           ├── BurstDetector            │
│    │           ├── CnameUncloaker           │
│    │           └── UpstreamResolver         │
│    │                 (DoH / DoT / Plain)    │
│    ├── RollingDnsBuffer (event ring)        │
│    ├── FirewallEnforcer (Full-VPN only)     │
│    └── CpuMonitor + Maintenance loop        │
│                                             │
│  Room (WAL) · DataStore · WorkManager       │
└─────────────────────────────────────────────┘
```

---

## Operating Modes

| | Light Mode (default) | Full-VPN Mode (opt-in) |
|---|---|---|
| **What's tunnelled** | Port-53 DNS only | All IP traffic |
| **Per-app firewall** | ❌ | ✅ |
| **Battery target** | < 2 % / day | < 5 % / day |
| **CPU watchdog** | ❌ | ✅ |
| **Kill switch** | Best-effort | ✅ (Android 10+) |

Both modes route **only the virtual DNS addresses** through the TUN interface. In Light Mode, all non-DNS traffic uses your normal network path untouched. Full-VPN Mode adds the per-app firewall (enforced at the DNS layer — a blocked app's resolution is denied on the blocked transport).

---

## Shield Levels

| Feature | Normal | Aggressive | Nuclear |
|---|:---:|:---:|:---:|
| Static blocklist | ✅ | ✅ | ✅ |
| Risky-TLD scoring | ❌ | ✅ | ✅ |
| Redirect-chain detection | ❌ | ✅ | ✅ |
| Reputation score thresholds | ❌ | ✅ | ✅ |
| Behavioural detection | ❌ | ✅ | ✅ |
| Burst-query detection | ❌ | ❌ | ✅ |
| New-domain quarantine | ❌ | ❌ | ✅ |
| Frequency-trust learning | ❌ | ❌ | ✅ |

- **Normal** — static blocklist only. Zero-false-positive tuning. Safe for all users.
- **Aggressive** — bigger lists + risky-TLD scoring + redirect-chain detection + reputation thresholds.
- **Nuclear** — everything in Aggressive, plus burst detection and multi-signal quarantine with frequency-based trust learning. Shows a 30-minute "learning" notice on first launch.

---

## Tech Stack

| Layer | Technology |
|---|---|
| **Language** | Kotlin 2.0.21 |
| **UI** | Jetpack Compose · Material 3 · dark only |
| **Navigation** | Navigation Compose 2.8 · type-safe routes (KSerialization) |
| **DI** | Hilt 2.52 (KSP, not KAPT) |
| **Database** | Room 2.6 (WAL mode) |
| **Settings** | DataStore Preferences 1.1 |
| **Networking** | OkHttp 4.12 · Retrofit 2.11 |
| **Async** | Kotlin Coroutines 1.9 |
| **VPN** | `VpnService` · TUN packet loop · AIDL IPC |
| **Workers** | WorkManager 2.9 (blocklist updates, stats flush) |
| **Security** | ` androidx.security-crypto` · `network_security_config.xml` (cert pins) |
| **Build** | AGP 8.6.1 · Gradle Version Catalog · KSP 2.0.21 |
| **Testing** | JUnit 4 · MockK · Turbine · Jetpack Microbenchmarks |
| **Debug** | Timber · LeakCanary |

---

## DNS Decision Engine

Every DNS query passes through `DnsResolutionEngine` in strict priority order:

```
DNS query received
       │
       ▼
 1. Decision cache hit?  ──YES──► return cached NXDOMAIN / ALLOW
       │ NO
       ▼
 2. Whitelisted?  ──YES──► resolve upstream (skip all blocking)
       │ NO
       ▼
 3. Static blocklist match?  ──YES──► NXDOMAIN (synthetic)
       │ NO
       ▼
 4. Reputation score (Aggressive+)
       ├── AUTO_BLOCK ──► NXDOMAIN + add to session blacklist
       ├── QUARANTINE ──► SERVFAIL + notify UI
       └── ALLOW ──► continue
       │
       ▼
 5. Resolve upstream (DoH → DoT → Plain, primary → secondary)
       │
       ▼
 6. CNAME uncloak — check every hop against blocklist
       ├── hop blocked ──► NXDOMAIN (synthetic)
       └── clean ──► return real answer
       │
       ▼
 7. Cache result + record to RollingDnsBuffer
    Run chain / burst detection on buffer snapshot
```

---

## Domain Matching Engine

`DomainMatcher` uses a five-layer lookup optimised for worst-case O(log n) with typical O(1):

1. **Session whitelist** — allow immediately, no further checks
2. **LFU hot cache** — return cached `true/false` for recently seen domains
3. **Session blacklist** — runtime "block what just happened" rules (mutable Patricia trie)
4. **Bloom prefilter** — checks the queried host and all parent suffixes; a guaranteed miss exits early without hitting the trie
5. **Patricia trie** — authoritative exact / subtree / wildcard match against the static index

The static trie and Bloom filter are built once at startup (or after a blocklist update) and are read-only thereafter. Hot-swapping is lock-free via `@Volatile` reference replacement.

---

## Quick Start

### Prerequisites

- Android Studio Hedgehog (2023.1.1) or later
- Android SDK 35 (compile) / SDK 26 (min device)
- JDK 17+

### 1. Clone

```bash
git clone https://github.com/holoraperformance/shielddns.git
cd shielddns
```

### 2. Open in Android Studio

Open the root `ShieldDNS/` directory. Gradle sync will pull all dependencies from the version catalog.

### 3. Run debug build

```bash
./gradlew :app:assembleDebug
```

Or press **Run ▶** in Android Studio and select your device / emulator (API 26+).

### 4. Grant VPN permission

On first launch, Android will prompt for VPN permission. Approve it. ShieldDNS runs as a foreground `VpnService` — the persistent notification is mandatory.

### Default DNS Provider

Out of the box ShieldDNS uses **Cloudflare** (1.1.1.1) over DoH as the primary resolver, with **Quad9** as the automatic secondary fallback. You can change this in **Settings → DNS Provider**.

---

## Project Structure

```
ShieldDNS/
├── app/
│   └── src/main/java/com/holoraperformance/shielddns/
│       ├── core/
│       │   ├── buffer/          # RollingDnsBuffer, SeenBeforeCache, DnsEvent
│       │   ├── dns/             # DnsResolutionEngine, DnsMessage, DnsCache,
│       │   │                    #   CnameUncloaker, UpstreamResolver
│       │   ├── firewall/        # FirewallEnforcer
│       │   ├── matcher/         # DomainMatcher, DomainTrie, BloomFilter,
│       │   │                    #   LfuCache, SeedBlocklist
│       │   ├── redirectchain/   # ChainDetector, BurstDetector, RedirectChain
│       │   ├── reputation/      # ReputationScorer, ScoreAction
│       │   └── vpn/             # PacketUtils, CpuMonitor, SocketProtector
│       ├── data/
│       │   ├── db/              # Room database, entities, DAOs
│       │   └── repository/      # BlocklistRepository, WhitelistRepository,
│       │                        #   BlacklistRepository, FirewallRepository,
│       │                        #   SettingsRepository, StatisticsCollector
│       ├── domain/
│       │   ├── model/           # OperatingMode, ShieldLevel, DnsProvider,
│       │   │                    #   DnsProtocol, FirewallRule
│       │   └── usecase/         # VpnController, BrowserCompanion
│       ├── service/
│       │   ├── ShieldVpnService.kt   # Core VPN foreground service (:vpn process)
│       │   ├── NotificationHelper.kt
│       │   ├── BootReceiver.kt
│       │   └── aidl/            # IShieldVpnService, VpnState, RealtimeStats,
│       │                        #   DnsEventParcel, RedirectChainParcel, …
│       ├── ui/
│       │   ├── dashboard/       # Main shield toggle + stats at-a-glance
│       │   ├── onboarding/      # First-launch VPN permission flow
│       │   ├── protection/      # Mode / level selector
│       │   ├── dns/             # Provider picker + protocol settings
│       │   ├── blocklists/      # Blocklist manager + update trigger
│       │   ├── statistics/      # Charts + blocked-count history
│       │   ├── logs/            # Live DNS event log
│       │   ├── chains/          # Redirect-chain visualiser
│       │   ├── firewall/        # Per-app firewall rules
│       │   ├── whitelist/       # Whitelist editor
│       │   ├── settings/        # General settings + kill switch
│       │   └── about/           # Version + signing info
│       └── util/
│           ├── Constants.kt
│           ├── DomainUtils.kt   # eTLD+1, normalisation
│           └── SignatureVerifier.kt
├── app/src/main/assets/
│   └── blocklists/              # *.txt.gz seed lists (not committed; downloaded on first run)
├── app/src/main/res/
│   └── xml/
│       └── network_security_config.xml  # DoH/DoT SPKI certificate pins
├── keystore/                    # .jks release keystore (gitignored)
├── SIGNING.md                   # Release signing guide
├── gradle/
│   └── libs.versions.toml       # Version catalog (single source of truth)
└── settings.gradle.kts
```

---

## DNS Providers

| Provider | ID | DoH | DoT | Default |
|---|---|:---:|:---:|:---:|
| Cloudflare | `cloudflare` | ✅ | ✅ | ✅ (primary) |
| Quad9 | `quad9` | ✅ | ✅ | ✅ (fallback) |
| Google | `google` | ✅ | ✅ | — |
| AdGuard | `adguard` | ✅ | ✅ | — |
| NextDNS | `nextdns` | ✅ | — | — |
| Custom | `custom` | ✅ | — | — |

Cloudflare is always added as an automatic secondary/fallback when a non-Cloudflare provider is selected as primary (and vice versa for Quad9). Fallback triggers on any upstream error — no query is ever dropped.

---

## Per-App Firewall

Available in **Full-VPN Mode** only. Firewall decisions are enforced at the DNS layer — a blocked app's domain resolution is answered with `NXDOMAIN`, preventing the connection before it is attempted.

Rules are keyed by **UID** (per-app) and support four conditions:

| Condition | Description |
|---|---|
| `blockWifi` | Block DNS on Wi-Fi networks |
| `blockMobile` | Block DNS on mobile data |
| `blockRoaming` | Block DNS when roaming |
| `blockBackground` | Block DNS for background apps (UID-based) |

Firewall rules are persisted in Room and synced to the `:vpn` process via AIDL.

---

## Privacy

ShieldDNS is designed with privacy as a hard constraint:

- **Zero DNS query logs** — no domain history is ever written to disk
- **No timestamps or browsing sequences** are persisted
- **Frequency map** — the only on-disk popularity data is a `{domain: count}` map with a **24-hour TTL**, used exclusively to warm up Nuclear-mode trust learning. No times, no sequences.
- **No analytics SDK**, no crash reporter, no Firebase, no remote config
- The VPN service **protects its own sockets** from the tunnel — upstream DoH/DoT traffic can never loop back into the TUN
- Our own package is in the VPN's **disallowed apps** list by default

---

## Build Status

All 124 source files are implemented across the following layers:

- [x] **Build foundation** — version catalog, Gradle scripts, `AndroidManifest.xml`, pinned `network_security_config.xml`, R8 rules
- [x] **Core engine** — Bloom filter, reverse-label Patricia trie, `RollingDnsBuffer`, two-filter seen-before cache, DNS wire parser, CNAME uncloaker, reputation scorer, burst + redirect-chain detectors, eTLD+1 utilities
- [x] **Data + DI** — Room (WAL) entities / DAOs / database, DataStore settings, repositories, Hilt modules
- [x] **VPN service** — `ShieldVpnService` (`:vpn` process), TUN packet loop, UDP IPv4/IPv6 parse + checksums, resolvers (DoH / DoT / plain, network-bound), AIDL, per-app firewall, kill switch, auto-reconnect (exponential backoff), CPU watchdog, notifications, boot receiver
- [x] **Workers + use cases** — blocklist update worker (ETag + integrity + hot-reload), stats worker, `VpnController`, browser companion, settings backup
- [x] **Compose UI** — dark Material 3, type-safe navigation, all screens (dashboard, onboarding, chains, protection, DNS, blocklists, statistics, logs, firewall, whitelist, settings, about) + "Block what just happened" bottom sheet
- [x] **Tests + Microbenchmarks** — JUnit / MockK unit tests for every core algorithm, in-memory Room instrumented tests, Jetpack Microbenchmarks

> **Not yet verified by a compiler in this environment.** The project has not been `assemble`-built in this sandbox (no Android SDK / Kotlin toolchain available). Open in Android Studio or run `./gradlew :app:assembleDebug` to compile. Expect to fix a small number of import / API nits, and drop in the binary assets below.

### Assets required before production release

| Asset | Location | Notes |
|---|---|---|
| Blocklist data files | `app/src/main/assets/blocklists/*.txt.gz` | OISD / Hagezi / AdGuard bundles; downloaded on first run if absent |
| Certificate pins | `app/src/main/res/xml/network_security_config.xml` | Re-derive before every release (command in the file header) |
| Release keystore | `keystore/shielddns-release.jks` | See `SIGNING.md`; never commit this file |
| Self-signature digest | `util/SignatureVerifier.kt` | Paste SHA-256 from `apksigner verify --print-certs` after first real signing |

---

## Signing & Release

ShieldDNS is distributed as a self-contained sideloadable APK — no Play Store, no Play App Signing, no Google account.

```bash
# 1. Generate keystore (once)
keytool -genkeypair \
  -alias shielddns -keyalg RSA -keysize 4096 -validity 10000 \
  -keystore keystore/shielddns-release.jks \
  -dname "CN=Holora Performance, OU=ShieldDNS, O=Holora Performance, L=, ST=, C="

# 2. Create keystore.properties at the repo root
# storeFile=keystore/shielddns-release.jks
# storePassword=YOUR_PASSWORD
# keyAlias=shielddns
# keyPassword=YOUR_KEY_PASSWORD

# 3. Build signed release APK
./gradlew :app:assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk

# 4. Verify signature
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

See **[SIGNING.md](SIGNING.md)** for the full guide including certificate pinning reminders and reproducible-build instructions.

---

## Contributing

ShieldDNS is developed by **Holora Performance**. Contributions that improve privacy, performance, or battery efficiency are welcome.

1. Fork the repository
2. Create a feature branch: `git checkout -b feat/my-feature`
3. Commit with a clear message: `git commit -m "feat: describe what and why"`
4. Push and open a pull request against `main`

### Code style

- Kotlin only — no Java interop in new code
- KSP over KAPT
- Coroutines over RxJava / callbacks
- Room over raw SQL cursors
- All new functionality must include unit tests (`JUnit` + `MockK`)

---

## Author

**Holora Performance**
Built with care for users who want control over their own DNS.

- Website: [holoraperformance.com](https://holoraperformance.com)
- Email: [software@holoraperformance.com](mailto:software@holoraperformance.com)

---

## License

This project is proprietary software. All rights reserved by Holora Performance.
Redistribution, modification, or commercial use without written permission is prohibited.

---

<p align="center">
  If ShieldDNS is useful to you, consider ⭐ starring the repository.
</p>
