<div align="center">

<img src="https://raw.githubusercontent.com/Sridhar08-glitch/Sheild-DNS/main/ShieldDNS-Extension/icons/icon128.png" width="96" height="96" alt="ShieldDNS Logo"/>

# ShieldDNS

**Block ads. Block trackers. Block redirects. Everywhere.**

[![Author](https://img.shields.io/badge/author-Sridhar_Mahalingam-00D98B?style=for-the-badge&logo=github)](https://github.com/Sridhar08-glitch)
[![License](https://img.shields.io/badge/license-MIT-3B82F6?style=for-the-badge)](LICENSE)
[![Version](https://img.shields.io/badge/version-2.0.0-8B5CF6?style=for-the-badge)](https://github.com/Sridhar08-glitch/Sheild-DNS/releases)
[![Stars](https://img.shields.io/github/stars/Sridhar08-glitch/Sheild-DNS?style=for-the-badge&color=F59E0B)](https://github.com/Sridhar08-glitch/Sheild-DNS/stargazers)

<br/>

> **ShieldDNS is a complete, self-hosted ad-blocking ecosystem** — a browser extension, a Windows desktop DNS blocker, and an Android VPN-based DNS filter. Three apps, one mission: stop ads, trackers, malware, and redirect scams on every device you own. No accounts, no telemetry, no data ever leaves your machine. Built end-to-end by a single developer.

<br/>

</div>

---

## 📑 Table of Contents

- [Why ShieldDNS?](#-why-shielddns)
- [The Three Projects](#-the-three-projects)
- [Which One Should I Use?](#-which-one-should-i-use)
- [Feature Comparison](#-feature-comparison)
- [How It Works](#-how-it-works)
- [Quick Start](#-quick-start)
- [Blocklists Used](#️-blocklists-used)
- [Tech Stack](#-tech-stack)
- [Privacy Promise](#-privacy-promise)
- [Repository Structure](#️-repository-structure)
- [Contributing](#-contributing)
- [License](#-license)

---

## 💡 Why ShieldDNS?

Most ad blockers only clean up **one browser** on **one device**. Ads, trackers, and telemetry still leak through games, mobile apps, smart-TV companions, and background services. ShieldDNS attacks the problem at three complementary layers so nothing slips through:

- **🌐 In the browser** — the extension cancels ad requests, hides ad elements, and kills redirect/popup scams that in-page filters miss.
- **🖥️ On the desktop** — the Windows app runs a local DNS server so *every* Windows app is filtered, not just the browser.
- **📱 On the phone** — the Android app runs a local VPN tunnel that filters DNS system-wide, with **no root** required.

All three are **free, open-source, and privacy-first** — filtering happens locally, and your browsing never touches a third-party server.

---

## 📦 The Three Projects

<table>
<tr>
<td align="center" width="33%">

### 🌐 Browser Extension
![Extension](https://img.shields.io/badge/Chrome-✓-00D98B?style=flat-square&logo=googlechrome&logoColor=white)
![Extension](https://img.shields.io/badge/Edge-✓-00D98B?style=flat-square&logo=microsoftedge&logoColor=white)
![Extension](https://img.shields.io/badge/Firefox-✓-00D98B?style=flat-square&logo=firefox&logoColor=white)
![Extension](https://img.shields.io/badge/Brave-✓-00D98B?style=flat-square&logo=brave&logoColor=white)

Full ad blocker like uBlock Origin. Blocks network requests, hides ad elements, removes popup overlays, and stops redirect tabs — all on Manifest V3.

**[→ View Extension](./ShieldDNS-Extension/README.md)**

</td>
<td align="center" width="33%">

### 🖥️ Windows App
![Windows](https://img.shields.io/badge/Windows_10+-✓-3B82F6?style=flat-square&logo=windows&logoColor=white)
![.NET](https://img.shields.io/badge/.NET_10-WPF-3B82F6?style=flat-square&logo=dotnet&logoColor=white)

DNS-level ad blocking for all apps on your PC. No browser needed. Blocks ads in games, apps, and every browser simultaneously via a local DNS server.

**[→ View Windows App](./ShieldDNS-Windows/README.md)**

</td>
<td align="center" width="33%">

### 📱 Android App
![Android](https://img.shields.io/badge/Android_8+-✓-F59E0B?style=flat-square&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-JetpackCompose-F59E0B?style=flat-square&logo=kotlin&logoColor=white)

VPN-based local DNS filter for Android. Blocks ads system-wide without root, with reputation scoring and encrypted DoH/DoT upstreams. Works on WiFi and mobile data.

**[→ View Android App](./ShieldDNS/README.md)**

</td>
</tr>
</table>

---

## 🤔 Which One Should I Use?

| Your situation | Use this |
|----------------|----------|
| I just want a clean browser on my laptop | 🌐 **Browser Extension** |
| I want ads gone in **every** Windows app (games, Spotify, telemetry) | 🖥️ **Windows App** |
| I want ads gone in **every** Android app, no root | 📱 **Android App** |
| I want maximum coverage on my PC | 🌐 **Extension + Windows App together** |

> 💡 **Best combo:** run the **Windows app** for system-wide DNS blocking *and* the **extension** for in-page element hiding + redirect/popup protection your browser can't get from DNS alone.

---

## 📊 Feature Comparison

| Capability | 🌐 Extension | 🖥️ Windows | 📱 Android |
|-----------|:-----------:|:----------:|:----------:|
| Network / DNS request blocking | ✅ | ✅ | ✅ |
| Works outside the browser | ❌ | ✅ | ✅ |
| Element hiding (CSS) | ✅ | ❌ | ❌ |
| Popup / overlay removal | ✅ | ❌ | ❌ |
| Redirect-tab / redirect-chain blocking | ✅ | ❌ | ✅ |
| Encrypted upstream (DoH / DoT) | ❌ | ❌ | ✅ |
| Reputation scoring & CNAME uncloaking | ❌ | ❌ | ✅ |
| Per-app / per-site control | ✅ (per-site) | ❌ | ✅ (per-app) |
| Shield levels (aggressiveness) | ❌ | ✅ | ✅ |
| Live dashboard / stats | ✅ | ✅ | ✅ |
| No root / no admin data collection | ✅ | ✅ | ✅ |

---

## ⚡ How It Works

Each product intercepts ads at a different point in the request lifecycle:

```
Your Device
    │
    ├── 🌐 Browser Extension  ──► Blocks ad requests before they leave the browser (declarativeNetRequest)
    │                              Hides ad elements on pages (CSS injection + MutationObserver)
    │                              Removes popup overlays from streaming sites
    │                              Closes redirect tabs before they load
    │
    ├── 🖥️ Windows App        ──► Local DNS server at 127.0.0.1:53
    │                              Auto-redirects system DNS on start, restores on stop
    │                              All apps route through it (browsers, games, Spotify, telemetry)
    │                              Blocked domain? → dropped. Safe domain? → resolved & cached
    │
    └── 📱 Android App        ──► Local VPN tunnel (no root needed)
                                   DNS queries pass a 5-layer pipeline before reaching the internet
                                   Clean queries forwarded over encrypted DoH/DoT
                                   Blocked → 0.0.0.0. Works on all apps system-wide
```

**The common idea:** an ad can't load if its domain never resolves. ShieldDNS makes sure ad, tracker, and malware domains resolve to nothing — while everything you actually want resolves normally.

---

## 🚀 Quick Start

<details>
<summary><b>🌐 Browser Extension</b></summary>

1. Open `chrome://extensions` (or `edge://extensions` / `brave://extensions`)
2. Enable **Developer mode**
3. Click **Load unpacked** → select the `ShieldDNS-Extension/` folder
4. The shield icon appears in your toolbar — done

_Firefox:_ open `about:debugging#/runtime/this-firefox` → **Load Temporary Add-on** → pick `ShieldDNS-Extension/manifest.json`. → [Full guide](./ShieldDNS-Extension/README.md)

</details>

<details>
<summary><b>🖥️ Windows App</b></summary>

```powershell
git clone https://github.com/Sridhar08-glitch/Sheild-DNS.git
cd Sheild-DNS/ShieldDNS-Windows
dotnet publish ShieldDNS\ShieldDNS.csproj -c Release -o ShieldDNS\publish
```

Run the published `ShieldDNS.exe`, press **Start Shield**, and every app on your PC is filtered. → [Full guide](./ShieldDNS-Windows/README.md)

</details>

<details>
<summary><b>📱 Android App</b></summary>

```bash
git clone https://github.com/Sridhar08-glitch/Sheild-DNS.git
cd Sheild-DNS/ShieldDNS
./gradlew installDebug
```

Launch the app, grant the **VPN connection** prompt, and tap **Start**. → [Full guide](./ShieldDNS/README.md)

</details>

---

## 🛡️ Blocklists Used

ShieldDNS pulls from industry-standard, community-maintained blocklists — millions of ad, tracker, and malware domains in total:

| List | Approx. Entries | Purpose | Used By |
|------|----------------|---------|---------|
| EasyList | ~80,000 | General ads | 🌐 |
| EasyPrivacy | ~50,000 | Trackers | 🌐 |
| uBlock Filters | ~30,000 | Extra ad filters | 🌐 |
| OISD Small | ~100,000 | Ads & tracking | 🌐 🖥️ 📱 |
| StevenBlack Hosts | ~150,000 | Ads + malware | 🖥️ 📱 |
| Hagezi Threat Intel | varies | Malware / phishing | 🖥️ 📱 |
| URLhaus | ~20,000 | Malware domains | 🌐 🖥️ 📱 |
| AdGuard Popups | ~5,000 | Popup overlays | 🌐 🖥️ 📱 |

> Lists refresh automatically in the background (daily in the extension; via WorkManager on Android).

---

## 🧰 Tech Stack

| Project | Language / Runtime | UI | Key Tech |
|---------|-------------------|----|----------|
| 🌐 Extension | JavaScript | HTML/CSS popup | Manifest V3, `declarativeNetRequest`, content scripts, `webNavigation` |
| 🖥️ Windows | C# / .NET 10 | WPF | Local DNS server (`127.0.0.1:53`), DNS cache, system DNS redirect |
| 📱 Android | Kotlin 2.0 | Jetpack Compose | `VpnService`, Hilt, Room, WorkManager, OkHttp/Retrofit, DoH/DoT |

---

## 🔒 Privacy Promise

- **No accounts.** Nothing to sign up for.
- **No telemetry.** ShieldDNS never phones home.
- **No data collection.** All filtering happens locally on your device.
- **No third-party routing.** The "VPN" on Android is a local loopback — your traffic is never sent to us or anyone else.
- **Open source.** Every line is here for you to read.

---

<div align="center">

## 🗂️ Repository Structure

</div>

```
Sheild-DNS/
├── ShieldDNS-Extension/    # 🌐 Browser extension (Chrome/Edge/Firefox/Brave) — Manifest V3
├── ShieldDNS-Windows/      # 🖥️ Windows desktop app — .NET 10 WPF, local DNS server
└── ShieldDNS/              # 📱 Android app — Kotlin + Jetpack Compose, VPN-based DNS filter
```

---

## 🤝 Contributing

Contributions, bug reports, and blocklist suggestions are welcome!

1. Fork the repo
2. Create a feature branch (`git checkout -b feature/my-improvement`)
3. Commit your changes
4. Open a Pull Request

Found a bug or an ad that slips through? [Open an issue](https://github.com/Sridhar08-glitch/Sheild-DNS/issues) with the site/app and what you saw.

---

## 📄 License

Released under the **MIT License** — free to use, modify, and distribute. See [LICENSE](LICENSE) for details.

---

<div align="center">

Made with ❤️ by **Sridhar Mahalingam**

[![GitHub](https://img.shields.io/badge/GitHub-Sridhar08--glitch-181717?style=for-the-badge&logo=github)](https://github.com/Sridhar08-glitch)
[![Email](https://img.shields.io/badge/Email-sridharansridhar22@gmail.com-EA4335?style=for-the-badge&logo=gmail&logoColor=white)](mailto:sridharansridhar22@gmail.com)
[![Repo](https://img.shields.io/badge/Repository-Sheild--DNS-00D98B?style=for-the-badge&logo=github)](https://github.com/Sridhar08-glitch/Sheild-DNS)

---

### ⭐ Like this project?

If ShieldDNS helps you, consider giving it a **star on GitHub** — it helps others find it!

[![Star on GitHub](https://img.shields.io/github/stars/Sridhar08-glitch/Sheild-DNS?style=social)](https://github.com/Sridhar08-glitch/Sheild-DNS/stargazers)

</div>
