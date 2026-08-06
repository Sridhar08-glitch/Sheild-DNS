// ShieldDNS content script
// 1. Injects CSS to hide ad elements (like uBlock Origin)
// 2. Removes in-page popup overlays using DOM heuristics

(function () {
  'use strict';

  const HOST = location.hostname.toLowerCase().replace(/^www\./, '');

  // ── 1. CSS injection (element hiding) ───────────────────────────────────────
  // Request cosmetic CSS from background service worker and inject it.
  function injectCSS(css) {
    if (!css?.trim()) return;
    const el = document.createElement('style');
    el.id = 'shielddns-cosmetic';
    el.textContent = css;
    (document.head || document.documentElement).appendChild(el);
  }

  chrome.runtime.sendMessage({ type: 'GET_COSMETIC', hostname: HOST }, (res) => {
    if (chrome.runtime.lastError || !res?.css) return;
    injectCSS(res.css);
  });

  // ── 2. In-page popup / overlay blocker ─────────────────────────────────────
  // Detects full-screen overlay elements injected by ad scripts and removes them.

  const BLOCK_KEYWORDS = /\b(xxx|adult game|want to play\s*>>>|click here to continue|continue to site|free.*game|you('ve| have) won|congratulations.*winner|naked|nude|hot singles|dating.*near you|casino.*bonus|spin.*win|18\+.*play|play.*18\+)\b/i;

  function getComputedZ(el) {
    return parseInt(window.getComputedStyle(el).zIndex) || 0;
  }

  function coversViewport(el) {
    const r  = el.getBoundingClientRect();
    const vw = window.innerWidth, vh = window.innerHeight;
    return r.width >= vw * 0.28 && r.height >= vh * 0.28;
  }

  function hasExternalLink(el) {
    for (const a of el.querySelectorAll('a[href]')) {
      const href = a.getAttribute('href') || '';
      if (href.startsWith('http') || href.startsWith('//')) {
        try {
          if (new URL(href).hostname.replace(/^www\./, '') !== HOST) return true;
        } catch {}
      }
    }
    return false;
  }

  function isAdOverlay(el) {
    if (!el || el.nodeType !== 1) return false;
    if (['SCRIPT','STYLE','NOSCRIPT','HEAD','HTML','BODY'].includes(el.tagName)) return false;

    const style = window.getComputedStyle(el);
    const pos   = style.position;
    if (pos !== 'fixed' && pos !== 'absolute') return false;
    if (getComputedZ(el) < 50) return false;
    if (!coversViewport(el)) return false;

    const text = (el.innerText || el.textContent || '').slice(0, 2000);
    if (BLOCK_KEYWORDS.test(text)) return true;
    if (hasExternalLink(el)) return true;

    // Multiple stacked ad-card children
    const stacked = [...el.children].filter(c => {
      const cs = window.getComputedStyle(c);
      return cs.position === 'fixed' || cs.position === 'absolute';
    });
    if (stacked.length >= 2) return true;

    return false;
  }

  function killOverlay(el) {
    try {
      el.remove();
      document.body.style.overflow        = '';
      document.documentElement.style.overflow = '';
      chrome.runtime.sendMessage({ type: 'ELEMENT_HIDDEN' });
    } catch {}
  }

  const OVERLAY_SELECTORS = [
    '[class*="popup"i]:not([class*="cookie"i]):not([class*="consent"i])',
    '[class*="modal"i]:not([class*="cookie"i]):not([class*="login"i]):not([class*="auth"i])',
    '[class*="overlay"i]:not([class*="nav"i]):not([class*="menu"i]):not([class*="cookie"i])',
    '[id*="popup"i]:not([id*="cookie"i])',
    '[id*="advert"i]',
    '[class*="interstitial"i]',
    '[class*="advert"i]',
  ].join(',');

  function scan() {
    // Targeted scan using common ad selectors
    try {
      for (const el of document.querySelectorAll(OVERLAY_SELECTORS)) {
        if (isAdOverlay(el)) killOverlay(el);
      }
    } catch {}

    // Also scan direct children of body for high-z-index overlays
    if (document.body) {
      for (const el of document.body.children) {
        if (isAdOverlay(el)) killOverlay(el);
      }
    }
  }

  // MutationObserver: catch overlays injected after page load
  const observer = new MutationObserver((mutations) => {
    for (const m of mutations) {
      for (const node of m.addedNodes) {
        if (node.nodeType !== 1) continue;
        if (isAdOverlay(node)) { killOverlay(node); continue; }
        // Check subtree of added node
        if (node.querySelectorAll) {
          for (const child of node.querySelectorAll(OVERLAY_SELECTORS)) {
            if (isAdOverlay(child)) killOverlay(child);
          }
        }
      }
    }
  });

  function init() {
    scan();
    if (document.body) {
      observer.observe(document.body, { childList: true, subtree: true });
    } else {
      document.addEventListener('DOMContentLoaded', () => {
        scan();
        observer.observe(document.body, { childList: true, subtree: true });
      });
    }
  }

  init();

  // Re-scan after user interaction (many sites inject overlays on click)
  document.addEventListener('click',     () => setTimeout(scan, 400), { passive: true, capture: true });
  document.addEventListener('mousedown', () => setTimeout(scan, 700), { passive: true, capture: true });

  // ── 3. Report external link domains to background ───────────────────────────
  // Background uses this list to know which new tabs were opened by a real user
  // click (domain IS in links) vs. by a script/ad (domain NOT in links).
  // Example: drama site has no link to noon.com → Play button opening noon = ad → blocked.
  function collectAndReportLinks() {
    const domains = new Set();
    document.querySelectorAll('a[href]').forEach(a => {
      try {
        const url  = new URL(a.href, location.href);
        const host = url.hostname.toLowerCase().replace(/^www\./, '');
        if (host && host !== HOST) domains.add(host);
      } catch {}
    });
    chrome.runtime.sendMessage({ type: 'REPORT_LINKS', domains: [...domains] });
  }

  // Collect after DOM ready + 600ms (captures lazy-loaded / JS-rendered links)
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', () => setTimeout(collectAndReportLinks, 600));
  } else {
    setTimeout(collectAndReportLinks, 600);
  }

  // Re-collect when new links appear (infinite scroll, AJAX navigation)
  let linkTimer;
  const linkObserver = new MutationObserver(() => {
    clearTimeout(linkTimer);
    linkTimer = setTimeout(collectAndReportLinks, 900);
  });
  if (document.body) {
    linkObserver.observe(document.body, { childList: true, subtree: true });
  }
})();
