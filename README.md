<div align="center">

<img src="https://raw.githubusercontent.com/Sridhar08-glitch/adblocker/main/ShieldDNS-Extension/icons/icon128.png" width="96" height="96" alt="ShieldDNS Logo"/>

# ShieldDNS

**Block ads. Block trackers. Block redirects. Everywhere.**

[![Author](https://img.shields.io/badge/author-Sridhar_Mahalingam-00D98B?style=for-the-badge&logo=github)](https://github.com/Sridhar08-glitch)
[![License](https://img.shields.io/badge/license-MIT-3B82F6?style=for-the-badge)](LICENSE)
[![Version](https://img.shields.io/badge/version-2.0.0-8B5CF6?style=for-the-badge)](https://github.com/Sridhar08-glitch/adblocker/releases)
[![Stars](https://img.shields.io/github/stars/Sridhar08-glitch/adblocker?style=for-the-badge&color=F59E0B)](https://github.com/Sridhar08-glitch/adblocker/stargazers)

<br/>

> ShieldDNS is a complete ad-blocking ecosystem — a browser extension, a Windows desktop DNS blocker, and an Android VPN-based DNS filter. All built by one developer.

<br/>

---

## 📦 Projects

<br/>

</div>

<table>
<tr>
<td align="center" width="33%">

### 🌐 Browser Extension
![Extension](https://img.shields.io/badge/Chrome-✓-00D98B?style=flat-square&logo=googlechrome&logoColor=white)
![Extension](https://img.shields.io/badge/Edge-✓-00D98B?style=flat-square&logo=microsoftedge&logoColor=white)
![Extension](https://img.shields.io/badge/Firefox-✓-00D98B?style=flat-square&logo=firefox&logoColor=white)

Full ad blocker like uBlock Origin. Blocks network requests, hides ad elements, removes popup overlays, stops redirect tabs.

**[→ View Extension](./ShieldDNS-Extension/README.md)**

</td>
<td align="center" width="33%">

### 🖥️ Windows App
![Windows](https://img.shields.io/badge/Windows_10+-✓-3B82F6?style=flat-square&logo=windows&logoColor=white)
![.NET](https://img.shields.io/badge/.NET_10-WPF-3B82F6?style=flat-square&logo=dotnet&logoColor=white)

DNS-level ad blocking for all apps on your PC. No browser needed. Blocks ads in games, apps, and every browser simultaneously.

**[→ View Windows App](./ShieldDNS-Windows/README.md)**

</td>
<td align="center" width="33%">

### 📱 Android App
![Android](https://img.shields.io/badge/Android_7+-✓-F59E0B?style=flat-square&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-JetpackCompose-F59E0B?style=flat-square&logo=kotlin&logoColor=white)

VPN-based local DNS filter for Android. Blocks ads system-wide without root. Works on WiFi and mobile data.

**[→ View Android App](./ShieldDNS/README.md)**

</td>
</tr>
</table>

---

<div align="center">

## ⚡ How It Works

</div>

```
Your Device
    │
    ├── 🌐 Browser Extension  ──► Blocks ad requests before they leave the browser
    │                              Hides ad elements on pages (CSS injection)
    │                              Removes popup overlays from streaming sites
    │                              Stops redirect tabs from opening
    │
    ├── 🖥️ Windows App        ──► DNS server at 127.0.0.1:53
    │                              All apps route through it (browsers, games, Spotify)
    │                              30,000+ blocked domains from EasyList, OISD, uBlock
    │
    └── 📱 Android App        ──► Local VPN tunnel (no root needed)
                                   DNS queries filtered before reaching the internet
                                   Works on all apps system-wide
```

---

<div align="center">

## 🛡️ Blocklists Used

| List | Domains Blocked | Purpose |
|------|----------------|---------|
| EasyList | ~80,000 | General ads |
| EasyPrivacy | ~50,000 | Trackers |
| OISD Small | ~100,000 | Domains blocklist |
| uBlock Filters | ~30,000 | Extra filters |
| AdGuard Popups | ~5,000 | Popup overlays |
| URLhaus | ~20,000 | Malware domains |

<br/>

## 🗂️ Repository Structure

</div>

```
adblocker/
├── ShieldDNS-Extension/    # 🌐 Browser extension (Chrome/Edge/Firefox)
├── ShieldDNS-Windows/      # 🖥️ Windows WPF desktop app (.NET 10)
└── ShieldDNS/              # 📱 Android app (Kotlin + Jetpack Compose)
```

---

<div align="center">

Made with ❤️ by **Sridhar Mahalingam**

[![GitHub](https://img.shields.io/badge/GitHub-Sridhar08--glitch-181717?style=for-the-badge&logo=github)](https://github.com/Sridhar08-glitch)
[![Email](https://img.shields.io/badge/Email-softwareholoraperformance@gmail.com-EA4335?style=for-the-badge&logo=gmail&logoColor=white)](mailto:softwareholoraperformance@gmail.com)
[![Repo](https://img.shields.io/badge/Repository-adblocker-00D98B?style=for-the-badge&logo=github)](https://github.com/Sridhar08-glitch/adblocker)

---

### ⭐ Like this project?

If ShieldDNS helps you, consider giving it a **star on GitHub** — it helps others find it!

[![Star on GitHub](https://img.shields.io/github/stars/Sridhar08-glitch/adblocker?style=social)](https://github.com/Sridhar08-glitch/adblocker/stargazers)

</div>
