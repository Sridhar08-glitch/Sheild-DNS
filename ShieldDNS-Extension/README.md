<div align="center">

[← Back to All Projects](../README.md)

<br/>

<img src="icons/icon128.png" width="88" height="88" alt="ShieldDNS"/>

# ShieldDNS — Browser Extension

**Full ad blocker. No tracking. No data collection. Just clean browsing.**

[![Version](https://img.shields.io/badge/version-2.0.0-00D98B?style=for-the-badge)](.)
[![Manifest](https://img.shields.io/badge/Manifest-V3-3B82F6?style=for-the-badge&logo=googlechrome&logoColor=white)](.)
[![Author](https://img.shields.io/badge/author-Sridhar_Mahalingam-8B5CF6?style=for-the-badge&logo=github)](https://github.com/Sridhar08-glitch)

[![Chrome](https://img.shields.io/badge/Chrome-✓_Supported-00D98B?style=flat-square&logo=googlechrome&logoColor=white)](.)
[![Edge](https://img.shields.io/badge/Edge-✓_Supported-00D98B?style=flat-square&logo=microsoftedge&logoColor=white)](.)
[![Firefox](https://img.shields.io/badge/Firefox-✓_Supported-00D98B?style=flat-square&logo=firefox&logoColor=white)](.)
[![Brave](https://img.shields.io/badge/Brave-✓_Supported-00D98B?style=flat-square&logo=brave&logoColor=white)](.)

</div>

---

## ✨ Features

| Feature | Description |
|---------|-------------|
| 🚫 **Network Blocking** | Cancels requests to ad servers before they even leave your browser — using `declarativeNetRequest` (same as uBlock Origin MV3) |
| 🎨 **Element Hiding** | Injects CSS to hide ad placeholders, banners and sponsored sections so pages look clean |
| 🪟 **Overlay Removal** | Detects and removes XXX/adult popup overlays on streaming sites using keyword + size heuristics |
| 🔀 **Redirect Tab Blocking** | Closes ad redirect tabs before they load — e.g. clicking Play on a drama site won't open noon.com ads |
| 🧠 **Smart Detection** | Knows the difference between a user clicking a link (allow) and a script opening an unrelated tab (block) |
| 📋 **30,000+ Rules** | Pulls from EasyList, EasyPrivacy, uBlock Filters, AdGuard Popups, and OISD Small |
| ⏸️ **Per-site Pause** | Pause blocking on any site without disabling the whole extension |
| ✏️ **Custom Block List** | Add your own domains to block through the popup |
| 🔄 **Auto Updates** | Filter lists refresh daily in the background |

---

## 🚀 Installation

### Option A — Load Unpacked (Developer Mode)

> Use this to install directly from this repository

**Chrome / Edge / Brave:**
1. Open `chrome://extensions` (or `edge://extensions` / `brave://extensions`)
2. Enable **Developer mode** (top-right toggle)
3. Click **Load unpacked**
4. Select the `ShieldDNS-Extension/` folder
5. Done — the shield icon appears in your toolbar

**Firefox:**
1. Open `about:debugging#/runtime/this-firefox`
2. Click **Load Temporary Add-on**
3. Select `ShieldDNS-Extension/manifest.json`

### Option B — Install from Store

| Store | Status |
|-------|--------|
| 🦊 Firefox Add-ons | Coming soon |
| 🔷 Edge Add-ons | Coming soon |
| 🟢 Chrome Web Store | Coming soon |

---

## 🧠 How It Works

```
User visits a page
       │
       ├── 1. declarativeNetRequest intercepts every outgoing request
       │        └── Ad server? → ❌ BLOCKED (request never leaves browser)
       │        └── Trusted site? → ✅ ALLOWED
       │
       ├── 2. content.js injects CSS on page load
       │        └── Hides: .ad-banner, #popup-overlay, sponsored sections...
       │        └── MutationObserver watches for late-injected ad elements
       │
       ├── 3. User clicks Play on drama site
       │        └── New tab tries to open noon.com
       │        └── noon.com not in page's visible links → ❌ CLOSED immediately
       │
       └── 4. XXX popup overlay appears
                └── Keyword match: "XXX", "Want to play >>>" → ❌ REMOVED from DOM
```

---

## 📁 File Structure

```
ShieldDNS-Extension/
├── manifest.json        # Extension config (MV3)
├── background.js        # Service worker — filter management, tab blocking
├── content.js           # Injected into every page — CSS + overlay removal
├── popup.html           # Extension popup UI
├── popup.js             # Popup logic
├── generate-icons.ps1   # Script to regenerate PNG icons (Windows)
└── icons/
    ├── icon16.png
    ├── icon48.png
    └── icon128.png
```

---

## 🔒 Permissions Explained

| Permission | Why It's Needed |
|-----------|----------------|
| `declarativeNetRequest` | Block ad network requests before they load |
| `storage` | Save filter lists, settings, and custom block list |
| `unlimitedStorage` | Store large filter lists (EasyList is 2MB+) |
| `tabs` | Detect and close redirect ad tabs |
| `webNavigation` | Know when a script opens a new tab (vs user clicking) |
| `scripting` | Inject CSS for element hiding |
| `alarms` | Schedule daily filter list updates |
| `<all_urls>` | Apply blocking rules on every website |

> **None of your data is collected or sent anywhere. Everything runs locally.**

---

## 🔧 Building From Source

```bash
# Clone the repo
git clone https://github.com/Sridhar08-glitch/adblocker.git
cd adblocker/ShieldDNS-Extension

# Generate icons (Windows PowerShell)
.\generate-icons.ps1

# Load in browser (no build step needed — pure JS)
# Open chrome://extensions → Developer mode → Load unpacked → select this folder
```

---

<div align="center">

[← Back to All Projects](../README.md) &nbsp;|&nbsp; [Windows App →](../ShieldDNS-Windows/README.md) &nbsp;|&nbsp; [Android App →](../ShieldDNS/README.md)

<br/>

Made with ❤️ by **Sridhar Mahalingam**

[![GitHub](https://img.shields.io/badge/GitHub-Sridhar08--glitch-181717?style=flat-square&logo=github)](https://github.com/Sridhar08-glitch)
[![Email](https://img.shields.io/badge/Email-softwareholoraperformance@gmail.com-EA4335?style=flat-square&logo=gmail&logoColor=white)](mailto:softwareholoraperformance@gmail.com)
[![Repo](https://img.shields.io/badge/⭐_Star_this_repo-F59E0B?style=flat-square)](https://github.com/Sridhar08-glitch/adblocker)

</div>
